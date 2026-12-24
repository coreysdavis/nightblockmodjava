package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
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
        private static int had = -1;
        private static float rang = -1000;

        static void slide(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("last_rites/slide", pose, buf, light, false);
            int n = rounds(gun);
            boolean last = n == 1;
            for (int i = 0; i < 7; i++) {
                // the candle at the muzzle goes out first
                if (!last && 7 - i > n - 1) continue;
                float t = time() * 0.55F + i * 2.1F, size = (last ? 1.5F : 1.15F) * (1 + 0.16F * Mth.sin(t) + 0.08F * Mth.sin(t * 2.7F));
                pose.pushPose();
                pose.translate(-0.95F / 16, (5.42F - (i * 5 % 7) * 0.075F + 0.05F) / 16, (-5.45F + i * 1.12F) / 16);
                pose.scale(1.1F, size, 1.1F);
                pose.mulPose(Axis.XP.rotationDegrees(5 * Mth.sin(t * 0.7F)));
                part(last ? "last_rites/flame_last" : "last_rites/flame", pose, buf, light, true);
                pose.popPose();
            }
        }

        static void frame(ItemStack gun, PoseStack pose, MultiBufferSource buf, int light, ItemDisplayContext where) {
            part("last_rites/frame", pose, buf, light, false);
            float swing = 4 * Mth.sin(time() * 0.12F);
            if (where.firstPerson()) {
                int n = rounds(gun);
                if (n < had) rang = time();
                had = n;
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
