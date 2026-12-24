package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * What a wonder weapon wears over the gun it was. TaCZ's model stays as it is: our own shapes (tools/make_wonder_parts.py)
 * hang on its bones and so follow the slide, the hammer and the magazine, in first person, third person and on the ground.
 *
 * Each gun display has a model of its own, so what hangs on Last Rites is never seen on an ordinary M1911.
 */
final class WonderParts {
    private WonderParts() {}

    /** Draws one bone's parts. The pose is that bone's, turned so that the parts' own measures fit the gun's. */
    interface Look {
        void draw(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where);
    }

    /** gun id -> bone -> what it wears */
    private static final Map<String, Map<String, Look>> LOOKS = new HashMap<>();
    private static final String[] LAST_RITES = {"slide", "frame", "bell", "skull", "eyes", "eyes_last", "mag", "flame", "flame_last"};

    static void init() {
        if (!ModList.get().isLoaded("tacz")) return;
        LOOKS.put("last_rites", Map.of(
                "slide", LastRites::slide,
                "lower", LastRites::frame,
                "hammer", LastRites::skull,
                "magazine", LastRites::magazine));
        try {
            Hooks.find();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ lets nothing hang on its guns; the wonder weapons go without their parts", e);
            return;
        }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && mc.level != null && mc.level.getGameTime() % 10 == 0) Hooks.dress();
        });
    }

    static void models(ModelEvent.RegisterAdditional e) {
        for (String p : LAST_RITES) e.register(id("last_rites/" + p));
    }

    private static ResourceLocation id(String part) {
        return new ResourceLocation(Nightblock.MODID, "block/wonder/" + part);
    }

    static void part(String part, PoseStack pose, MultiBufferSource buf, int light, boolean glows) {
        Minecraft mc = Minecraft.getInstance();
        RenderType type = glows ? RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS) : RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buf.getBuffer(type), null, mc.getModelManager().getModel(id(part)),
                1, 1, 1, glows ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }

    private static final ResourceLocation HALO = new ResourceLocation(Nightblock.MODID, "textures/misc/wonder_glow.png");
    /** Added to what is behind it, so it only ever brightens. */
    static final RenderType GLOW = RenderType.eyes(HALO);
    static final RenderType SMOKE = RenderType.entityTranslucent(new ResourceLocation(Nightblock.MODID, "textures/misc/wonder_smoke.png"));

    /** A soft round spot that always faces the one looking; `size` is its radius in the gun's measure. */
    static void puff(RenderType type, PoseStack pose, MultiBufferSource buf, float size, int color, float strength) {
        Matrix4f at = pose.last().pose();
        Vector3f c = at.transformPosition(new Vector3f());
        float unit = at.transformDirection(new Vector3f(0, 1, 0)).length() / 16, r = size * unit;
        float z = c.z + 0.12F * unit;       // just before the flame
        // an added colour is dimmed by its colour, the smoke by its alpha
        float dim = type == GLOW ? strength : 1, alpha = type == GLOW ? 1 : strength;
        float red = (color >> 16 & 255) / 255F * dim, green = (color >> 8 & 255) / 255F * dim, blue = (color & 255) / 255F * dim;
        VertexConsumer v = buf.getBuffer(type);
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0, w = i >= 2 ? 1 : 0;
            v.vertex(c.x + (u * 2 - 1) * r, c.y + (w * 2 - 1) * r, z).color(red, green, blue, alpha).uv(u, 1 - w)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
    }

    /** Rounds in the gun, the one in the barrel too. */
    private static int rounds(ItemStack gun) {
        return gun.hasTag() ? gun.getTag().getInt("GunCurrentAmmoCount") + (gun.getTag().getBoolean("HasBulletInBarrel") ? 1 : 0) : 0;
    }

    private static float time() {
        Minecraft mc = Minecraft.getInstance();
        return (mc.level == null ? 0 : mc.level.getGameTime() % 24000) + mc.getFrameTime();
    }

    /** M1911. A candle for each round of the magazine; when only the last round is left they all burn again, cold. */
    private static final class LastRites {
        private static final int WARM = 0xFF9A3C, COLD = 0x58B4FF;
        private static int had = -1, before;
        private static float rang = -1000, relit = -1000;

        private static boolean burns(int candle, int rounds) {
            return rounds == 1 || rounds > 7 - candle;      // the candle at the muzzle goes out first
        }

        /** What the one holding it did last: a shot rings the bell and puts a candle out, a reload lights them again. */
        private static void watch(int n) {
            if (n == had) return;
            if (n < had) rang = time();
            if (n > had || n == 1) relit = time();
            before = had;
            had = n;
        }

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            int n = rounds(gun);
            boolean last = n == 1, mine = where.firstPerson();
            if (mine) watch(n);
            float shot = mine ? time() - rang : 1000, lit = mine ? time() - relit : 1000;
            if (shot < 0) shot = 1000;
            if (lit < 0) lit = 1000;
            part("last_rites/slide", pose, buf, candlelight(light, last ? 7 : Math.min(n, 7)), false);
            float lean = 38 * (float) Math.exp(-shot / 3);      // the flames are blown back by a shot
            float[] size = new float[7];
            for (int i = 0; i < 7; i++) {
                if (!burns(i, n)) continue;
                float t = time() * 0.55F + i * 2.1F, since = lit - (last ? 0 : i * 1.6F);
                if (since <= 0) continue;
                float grow = Math.min(1, since / 3) * (1 + 0.9F * (float) Math.exp(-since / 3));
                size[i] = (last ? 1.5F : 1.15F) * grow * (1 + 0.16F * Mth.sin(t) + 0.08F * Mth.sin(t * 2.7F));
                pose.pushPose();
                stand(pose, i);
                pose.mulPose(Axis.XP.rotationDegrees(lean + 5 * Mth.sin(t * 0.7F)));
                pose.scale(1.1F, size[i], 1.1F);
                part(last ? "last_rites/flame_last" : "last_rites/flame", pose, buf, light, true);
                pose.popPose();
            }
            // smoke from those the last shot put out
            if (shot < 26) for (int i = 0; i < 7; i++) {
                if (burns(i, n) || !burns(i, before)) continue;
                for (int k = 0; k < 4; k++) {
                    float age = (shot - k * 2.5F) / 16;
                    if (age <= 0 || age >= 1) continue;
                    pose.pushPose();
                    stand(pose, i);
                    pose.translate(0.12F * Mth.sin(age * 7 + k * 2) / 16, 1.9F * age / 16, 0.5F * age / 16);
                    puff(SMOKE, pose, buf, 0.16F + 0.4F * age, 0xC8C8D2, 0.6F * (1 - age));
                    pose.popPose();
                }
            }
            for (int i = 0; i < 7; i++) {
                if (size[i] == 0) continue;
                pose.pushPose();
                stand(pose, i);
                pose.translate(0, 0.2F * size[i] / 16, 0);
                puff(GLOW, pose, buf, (last ? 1.05F : 1) * size[i], last ? COLD : WARM, last ? 0.36F : 0.45F);
                pose.popPose();
            }
        }

        /** At the wick of a candle. */
        private static void stand(PoseStack pose, int i) {
            pose.translate(-0.95F / 16, (5.42F - (i * 5 % 7) * 0.075F + 0.05F) / 16, (-5.45F + i * 1.12F) / 16);
        }

        private static int candlelight(int light, int candles) {
            return candles <= 0 ? light : LightTexture.pack(Math.max(LightTexture.block(light), 5 + candles), LightTexture.sky(light));
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("last_rites/frame", pose, buf, light, false);
            float swing = 4 * Mth.sin(time() * 0.12F);
            if (where.firstPerson()) {
                watch(rounds(gun));
                float since = time() - rang;
                if (since >= 0 && since < 40) swing += 38 * Mth.sin(since * 0.75F) * (float) Math.exp(-since / 11);
            }
            pose.pushPose();
            pose.translate(0, 3.25F / 16, -4.1F / 16);
            pose.mulPose(Axis.XP.rotationDegrees(swing));
            pose.translate(0, -3.25F / 16, 4.1F / 16);
            part("last_rites/bell", pose, buf, light, false);
            pose.popPose();
        }

        static void magazine(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            pose.pushPose();
            pose.translate(0, 0, 2.9F / 16);
            pose.mulPose(Axis.XP.rotationDegrees(-10));     // the foot of the grip slants
            pose.translate(0, 0, -2.9F / 16);
            part("last_rites/mag", pose, buf, light, false);
            pose.popPose();
        }

        static void skull(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("last_rites/skull", pose, buf, light, false);
            int n = rounds(gun);
            if (n > 0) part(n == 1 ? "last_rites/eyes_last" : "last_rites/eyes", pose, buf, light, true);
            if (n > 0) for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * 0.21F / 16, 5.25F / 16, 4.36F / 16);
                puff(GLOW, pose, buf, n == 1 ? 0.5F : 0.36F, n == 1 ? COLD : WARM, 0.55F);
                pose.popPose();
            }
        }
    }

    /** By reflection, like the rest of what Nightblock asks of TaCZ: it is not needed to build or to start the mod. */
    private static final class Hooks {
        private static final String OURS = "nightblock_parts";
        private static Method display, gunModel, node, gunItem, addChild, parent, later;
        private static Constructor<?> functional;
        private static Class<?> renderer;
        private static Field children, name, x, y, z;
        private static boolean failed;

        static void find() throws ReflectiveOperationException {
            Class<?> model = Class.forName("com.tacz.guns.client.model.BedrockGunModel");
            Class<?> part = Class.forName("com.tacz.guns.client.model.bedrock.BedrockPart");
            Class<?> shown = Class.forName("com.tacz.guns.client.resource.GunDisplayInstance");
            renderer = Class.forName("com.tacz.guns.client.model.IFunctionalRenderer");
            display = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getGunDisplay", ResourceLocation.class, ResourceLocation.class);
            gunModel = shown.getMethod("getGunModel");
            node = model.getMethod("getNode", String.class);
            gunItem = model.getMethod("getCurrentGunItem");
            later = model.getMethod("delegateRender", renderer);
            addChild = part.getMethod("addChild", part);
            parent = part.getMethod("getParent");
            children = part.getField("children");
            name = part.getField("name");
            x = part.getField("x");
            y = part.getField("y");
            z = part.getField("z");
            functional = Class.forName("com.tacz.guns.client.model.FunctionalBedrockPart").getConstructor(Function.class, String.class);
        }

        /** Hangs the parts on every wonder weapon's model that has none yet: TaCZ makes new ones when resources reload. */
        static void dress() {
            if (failed) return;
            try {
                for (Map.Entry<String, Map<String, Look>> gun : LOOKS.entrySet()) {
                    ResourceLocation id = new ResourceLocation(Nightblock.MODID, gun.getKey());
                    // no display named: the gun's own. The one kept under the display's name is a second copy, which is not drawn
                    Object shown = ((Optional<?>) display.invoke(null, null, id)).orElse(null);
                    if (shown == null) continue;
                    Object model = gunModel.invoke(shown);
                    if (model != null) for (Map.Entry<String, Look> l : gun.getValue().entrySet()) hang(model, l.getKey(), l.getValue());
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                failed = true;
                Nightblock.LOG.warn("Nightblock: could not hang the parts on a wonder weapon", e);
            }
        }

        private static void hang(Object model, String bone, Look look) throws ReflectiveOperationException {
            Object on = node.invoke(model, bone);
            if (on == null) return;
            for (Object c : (List<?>) children.get(on)) if (OURS.equals(name.get(c))) return;
            // where the bone turns, in the gun's own measure: each bone is placed from the one above it, the first from 24 up
            float px = 0, py = 24, pz = 0;
            for (Object p = on; p != null; p = parent.invoke(p)) {
                px += x.getFloat(p);
                py -= y.getFloat(p);
                pz += z.getFloat(p);
            }
            float ox = px / 16, oy = py / 16, oz = pz / 16;
            Object draw = proxy(a -> {
                // TaCZ is in the middle of drawing the gun here: keep the place and draw when it is done
                PoseStack.Pose at = ((PoseStack) a[0]).last();
                PoseStack pose = new PoseStack();
                pose.last().pose().set(at.pose());
                pose.last().normal().set(at.normal());
                pose.translate(-ox, oy, -oz);
                pose.mulPose(Axis.ZP.rotationDegrees(180));
                ItemStack gun = (ItemStack) gunItem.invoke(model);
                ItemDisplayContext where = (ItemDisplayContext) a[2];
                int light = (Integer) a[3];
                later.invoke(model, proxy(b -> {
                    MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();
                    look.draw(gun == null ? ItemStack.EMPTY : gun, pose, buf, light, where);
                    buf.endBatch(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
                    buf.endBatch(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
                    buf.endBatch(SMOKE);
                    buf.endBatch(GLOW);
                }));
            });
            Function<Object, Object> always = p -> draw;
            addChild.invoke(on, functional.newInstance(always, OURS));
            Nightblock.LOG.debug("Nightblock: dressed {}", bone);
        }

        private interface Body {
            void run(Object[] args) throws ReflectiveOperationException;
        }

        private static Object proxy(Body body) {
            return Proxy.newProxyInstance(renderer.getClassLoader(), new Class<?>[] {renderer}, (self, m, args) -> {
                if (m.getDeclaringClass() == Object.class) {
                    return switch (m.getName()) {
                        case "equals" -> self == args[0];
                        case "hashCode" -> System.identityHashCode(self);
                        default -> "Nightblock's parts";
                    };
                }
                try {
                    body.run(args);
                } catch (InvocationTargetException e) {
                    throw e.getCause();
                }
                return null;
            });
        }
    }
}
