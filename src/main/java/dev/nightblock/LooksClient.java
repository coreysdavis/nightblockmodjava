package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.nightblock.Looks.Look;
import dev.nightblock.Looks.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Client: what players wear from their prestiges (Looks): on the head, on the back, behind the heels, around the gun. */
public final class LooksClient {
    private LooksClient() {}

    private static final Map<UUID, List<String>> WORN = new HashMap<>();
    /** In the shrine's picture I wear this as well. */
    private static Look preview;

    static void init() {
        MinecraftForge.EVENT_BUS.register(LooksClient.class);
        MinecraftForge.EVENT_BUS.register(OutfitsClient.class);
        MinecraftForge.EVENT_BUS.register(OutfitLife.class);
    }

    static void all(Net.LooksAll m) {
        WORN.clear();
        for (Net.LooksOf l : m.all()) WORN.put(l.who(), l.worn());
    }

    /** Whether this player's outfit wears over the night: their own choice, and this computer's settings.json. */
    static boolean wears(Player p) {
        List<String> l = WORN.get(p.getUUID());
        return NbConfig.settings.outfitWear && l != null && l.size() > Slot.values().length && "wear".equals(l.get(Slot.values().length));
    }

    static Look worn(Player p, Slot s) {
        if (preview != null && p == Minecraft.getInstance().player && preview.slot == s) return preview;
        if (!NbConfig.settings.looks) return null;
        List<String> l = WORN.get(p.getUUID());
        return l == null || l.size() <= s.ordinal() ? null : Look.of(l.get(s.ordinal()));
    }

    static void layers(EntityRenderersEvent.AddLayers e) {
        OutfitsClient.load();
        for (String skin : e.getSkins()) if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new Layer(r, skin.equals("slim")));
    }

    private static void item(PoseStack pose, MultiBufferSource buf, int light, Player p, ItemLike i) {
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(i), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buf, p.level(), 0);
    }

    private static int colour(Look glow) {
        return glow == Look.GHOSTLIGHT ? 0x7CFFB0 : glow == Look.EMBERLIGHT ? 0xFF8A3C : 0xB48CFF;
    }

    /** A soft round light at this place of the pose, seen from both sides (the shrine's picture is a mirror image). */
    static void halo(PoseStack pose, MultiBufferSource buf, float x, float y, float z, float size, int rgb, float strength) {
        Matrix4f m = pose.last().pose();
        Vector3f c = m.transformPosition(new Vector3f(x, y, z));
        float r = size * m.transformDirection(new Vector3f(0, 1, 0)).length();
        float re = (rgb >> 16 & 255) / 255F * strength, g = (rgb >> 8 & 255) / 255F * strength, b = (rgb & 255) / 255F * strength;
        VertexConsumer v = buf.getBuffer(WonderParts.GLOW);
        for (int turn = 0; turn < 2; turn++) for (int k = 0; k < 4; k++) {
            int i = turn == 0 ? k : 3 - k, u = i == 1 || i == 2 ? 1 : 0, w = i >= 2 ? 1 : 0;
            v.vertex(c.x + (u * 2 - 1) * r, c.y + (w * 2 - 1) * r, c.z).color(re, g, b, 1F).uv(u, 1 - w)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private final boolean slim;

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r, boolean slim) {
            super(r);
            this.slim = slim;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p, float limb, float amount, float part, float age, float yaw, float pitch) {
            if (p.isInvisible() || p.isSpectator()) return;
            Look hat = worn(p, Slot.HAT), cape = worn(p, Slot.CAPE), glow = worn(p, Slot.GLOW), outfit = worn(p, Slot.OUTFIT);
            float t = p.tickCount + part;
            if (outfit != null) OutfitsClient.draw(outfit, getParentModel(), slim, pose, buf, light, p, amount, t);
            if (hat != null) hat(hat, pose, buf, light, p, t);
            if (cape != null && !p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) cape(cape, pose, buf, light, p, part, t);
            if (glow != null && (!p.getMainHandItem().isEmpty() || GearClient.inHand(p))) {
                pose.pushPose();
                getParentModel().translateToHand(p.getMainArm(), pose);
                float k = 0.36F + 0.06F * Mth.sin(t * 0.13F);
                for (int i = 0; i < 4; i++) halo(pose, buf, 0, 0.62F + 0.2F * i, -0.12F, 0.42F - 0.05F * i, colour(glow), k);
                pose.popPose();
            }
        }

        private void hat(Look l, PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p, float t) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            // The top of the head, or of the helmet, where the model has y = 8.
            boolean helmet = OutfitsClient.seen(p, EquipmentSlot.HEAD);
            pose.translate(0, helmet ? -0.565 : -0.505, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            if (helmet && l != Look.MOON) pose.scale(1.14F, 1.14F, 1.14F);
            if (l == Look.MOON) {
                pose.translate(0, 0.05 * Mth.sin(t * 0.06F), 0);
                pose.mulPose(Axis.YP.rotationDegrees(t * 1.4F % 360));
            } else if (l == Look.HEN) pose.mulPose(Axis.YP.rotationDegrees(6 * Mth.sin(t * 0.05F)));
            item(pose, buf, l == Look.MOON ? LightTexture.FULL_BRIGHT : light, p, ModContent.LOOKS.get(l).get());
            if (l == Look.MOON) halo(pose, buf, 0, 0.62F, 0, 0.6F, 0xFFE9A8, 0.3F);
            if (l == Look.CANDLES) for (float[] c : CANDLES)
                halo(pose, buf, (c[0] - 8) / 16F, (c[2] + 1.6F) / 16F, (c[1] - 8) / 16F, 0.17F, 0xFFB050, 0.5F + 0.12F * Mth.sin(t * 0.5F + c[0] * 3));
            pose.popPose();
        }

        /** Each candle's x, z and height, as in tools/make_looks.py. */
        private static final float[][] CANDLES = {{8, 3.5F, 4}, {3.5F, 6, 3}, {12.5F, 6, 3}, {4.5F, 12, 2}, {11.5F, 12, 2}};

        private void cape(Look l, PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p, float part, float t) {
            boolean plate = !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || worn(p, Slot.OUTFIT) != null;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, l == Look.MOTH ? 0.24 : 0.01, plate ? 0.2 : 0.145);
            if (l == Look.MOTH) {
                boolean busy = !p.onGround() || p.walkAnimation.speed() > 0.3F;
                float beat = 24 + (busy ? 20 : 7) * Mth.sin(t * (busy ? 0.75F : 0.1F));
                pose.mulPose(Axis.ZP.rotationDegrees(180));
                pose.scale(1.3F, 1.3F, 1F);
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(-side * beat));
                    item(pose, buf, light, p, ModContent.LOOK_WINGS.get(side > 0 ? 0 : 1).get());
                    pose.popPose();
                }
            } else {
                // How a cape swings: with the walk, the turn and the fall, as the game does its own.
                double dx = Mth.lerp(part, p.xCloakO, p.xCloak) - Mth.lerp(part, p.xo, p.getX());
                double dy = Mth.lerp(part, p.yCloakO, p.yCloak) - Mth.lerp(part, p.yo, p.getY());
                double dz = Mth.lerp(part, p.zCloakO, p.zCloak) - Mth.lerp(part, p.zo, p.getZ());
                float turn = Mth.rotLerp(part, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
                double sx = Mth.sin(turn), cz = -Mth.cos(turn);
                float lift = Mth.clamp((float) dy * 10, -6, 32);
                float back = Mth.clamp((float) (dx * sx + dz * cz) * 100, 0, 150), side = Mth.clamp((float) (dx * cz - dz * sx) * 100, -20, 20);
                float bob = Mth.lerp(part, p.oBob, p.bob);
                lift += Mth.sin(Mth.lerp(part, p.walkDistO, p.walkDist) * 6) * 32 * bob;
                pose.mulPose(Axis.XP.rotationDegrees(6 + back / 2 + lift + 1.5F * Mth.sin(t * 0.07F)));
                pose.mulPose(Axis.ZP.rotationDegrees(180 + side / 2));
                item(pose, buf, light, p, ModContent.LOOKS.get(l).get());
                if (l == Look.EMBER) for (int i = -1; i <= 1; i++)
                    halo(pose, buf, i * 0.2F, -0.93F, 0.06F, 0.24F, 0xFF7A28, 0.28F + 0.08F * Mth.sin(t * 0.3F + i * 2));
            }
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ names, above the hats

    private static java.lang.reflect.Method shows, name;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onName(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || e.getResult() == Event.Result.DENY) return;
        Look hat = worn(p, Slot.HAT);
        if (hat == null || p.isInvisible()) return;
        try {
            if (name == null) {
                shows = ObfuscationReflectionHelper.findMethod(EntityRenderer.class, "m_6512_", Entity.class);
                name = ObfuscationReflectionHelper.findMethod(EntityRenderer.class, "m_7649_", Entity.class, Component.class, PoseStack.class, MultiBufferSource.class, int.class);
            }
            if (e.getResult() == Event.Result.DEFAULT && !(boolean) shows.invoke(e.getEntityRenderer(), p)) return;
            e.setResult(Event.Result.DENY);
            e.getPoseStack().pushPose();
            e.getPoseStack().translate(0, hat == Look.MOON ? 0.75 : hat == Look.DEER_SKULL ? 0.7 : hat == Look.HEN ? 0.45 : hat == Look.NAIL_CROWN ? 0.3 : Looks.mask(hat) ? 0.12 : 0.38, 0);
            name.invoke(e.getEntityRenderer(), p, e.getContent(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
            e.getPoseStack().popPose();
        } catch (ReflectiveOperationException | RuntimeException ex) {
            if (!warned) Nightblock.LOG.warn("Nightblock: names stay where they are, under the hats", ex);
            warned = true;
        }
    }

    private static boolean warned;

    // ------------------------------------------------------------------ my own hands

    /** Behind the gun, before it is drawn, and never through the sights. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHand(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || p.isScoping()) return;
        // 0.189.0: the glows are particles now (glow() below), which drift past the edge of the view instead of a
        // light stuck in front of the camera. Nothing is drawn on the hand itself.
    }

    // ------------------------------------------------------------------ behind the heels

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        if (mc.level.getGameTime() % 2 != 0) return;
        for (AbstractClientPlayer p : mc.level.players()) glow(mc, p);
        for (AbstractClientPlayer p : mc.level.players()) {
            Look l = worn(p, Slot.TRAIL);
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo, v = Math.sqrt(dx * dx + dz * dz);
            if (l == null || v < 0.05 || p.isInvisible() || p.isSpectator() || p.isShiftKeyDown()) continue;
            RandomSource r = p.getRandom();
            double x = p.getX() - dx / v * 0.45 + (r.nextDouble() - 0.5) * 0.45, y = p.getY() + 0.08 + r.nextDouble() * 0.12, z = p.getZ() - dz / v * 0.45 + (r.nextDouble() - 0.5) * 0.45;
            switch (l) {
                case STARDUST -> {
                    for (int i = 0; i < 3; i++) mc.level.addParticle(new DustColorTransitionOptions(new Vector3f(1F, 0.84F, 0.36F), new Vector3f(0.7F, 0.4F, 1F), 0.9F), x + (r.nextDouble() - 0.5) * 0.3, y + i * 0.12, z + (r.nextDouble() - 0.5) * 0.3, 0, 0.02, 0);
                }
                case PETALS -> mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, x, y + 0.55, z, 0, 0, 0);
                case NOTES -> {
                    if (mc.level.getGameTime() % 6 == 0) mc.level.addParticle(ParticleTypes.NOTE, x, y + 0.15, z, r.nextInt(25) / 24.0, 0, 0);
                }
                default -> mc.level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, -dx * 0.15, 0.02 + r.nextDouble() * 0.03, -dz * 0.15);
            }
        }
    }

    // ------------------------------------------------------------------ round what you hold

    /**
     * Emberlight, Ghostlight and Starlight (0.189.0): a few particles off whatever the player holds, every other tick.
     * Embers drift up, green wisps curl off, violet motes twinkle. Other players see them at the hand; in my own first
     * person they rise beside the held item at the edge of the view, and stop while I aim down the sights.
     */
    private static void glow(Minecraft mc, AbstractClientPlayer p) {
        Look l = worn(p, Slot.GLOW);
        if (l == null || p.isInvisible() || p.isSpectator() || p.getMainHandItem().isEmpty() && !GearClient.inHand(p)) return;
        boolean mine = p == mc.player && mc.options.getCameraType().isFirstPerson();
        if (mine && (p.isScoping() || WonderActs.aims(p, 0.05F))) return;
        RandomSource r = p.getRandom();
        int side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        double x, y, z;
        if (mine) {
            net.minecraft.world.phys.Vec3 eye = p.getEyePosition(), look = p.getViewVector(1F);
            double yaw = Math.toRadians(p.getYRot());
            double rx = -Math.cos(yaw) * side, rz = -Math.sin(yaw) * side;
            x = eye.x + look.x * 1.2 + rx * 0.82;
            y = eye.y + look.y * 1.2 - 0.62;
            z = eye.z + look.z * 1.2 + rz * 0.82;
        } else {
            double yaw = Math.toRadians(p.yBodyRot);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw) * side, rz = -Math.sin(yaw) * side;
            x = p.getX() + fx * 0.45 + rx * 0.36;
            y = p.getY() + (p.isCrouching() ? 0.75 : 1.0);
            z = p.getZ() + fz * 0.45 + rz * 0.36;
        }
        double spread = mine ? 0.15 : 0.25;
        x += (r.nextDouble() - 0.5) * spread;
        y += (r.nextDouble() - 0.5) * spread;
        z += (r.nextDouble() - 0.5) * spread;
        // Mostly particles that carry their own light (flames, glow, sparks), so they still glow at night; a little
        // coloured dust between them. Smaller in my own first person, where they are close to the eye.
        float d = mine ? 0.35F : 0.6F;
        switch (l) {
            case EMBERLIGHT -> {
                if (r.nextInt(2) == 0) mc.level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, (r.nextDouble() - 0.5) * 0.01, 0.02 + r.nextDouble() * 0.015, (r.nextDouble() - 0.5) * 0.01);
                if (r.nextInt(3) == 0) mc.level.addParticle(new DustColorTransitionOptions(new Vector3f(1F, 0.75F, 0.3F), new Vector3f(1F, 0.35F, 0.05F), d), x, y, z, 0, 0.04, 0);
            }
            case GHOSTLIGHT -> {
                if (r.nextInt(2) == 0) mc.level.addParticle(ParticleTypes.GLOW, x, y, z, (r.nextDouble() - 0.5) * 0.02, 0.012, (r.nextDouble() - 0.5) * 0.02);
                if (r.nextInt(3) == 0) mc.level.addParticle(new DustColorTransitionOptions(new Vector3f(0.75F, 1F, 0.8F), new Vector3f(0.4F, 1F, 0.55F), d), x, y, z, 0, 0.02, 0);
            }
            default -> {
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.005, 0);
                if (r.nextInt(7) == 0) mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, (r.nextDouble() - 0.5) * 0.01, 0.01, (r.nextDouble() - 0.5) * 0.01);
                if (r.nextInt(3) == 0) mc.level.addParticle(new DustColorTransitionOptions(new Vector3f(0.85F, 0.7F, 1F), new Vector3f(1F, 1F, 1F), d * 0.8F), x, y, z, 0, 0.01, 0);
            }
        }
    }

    // ------------------------------------------------------------------ the shrine's picture

    static boolean hasFigure(String id) {
        Look l = Look.of(id);
        return l != null && l.slot != Slot.TRAIL;
    }

    /** Me with this on, turning a little; capes are seen from behind. */
    static void figure(GuiGraphics g, int x, int y, int scale, String id) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float body = p.yBodyRot, bodyO = p.yBodyRotO, head = p.yHeadRot, headO = p.yHeadRotO, yaw = p.getYRot(), pitch = p.getXRot();
        preview = Look.of(id);
        float swing = 38 * Mth.sin(net.minecraft.Util.getMillis() / 1100F), to = preview == null ? 180 : preview.slot == Slot.CAPE ? swing
                : preview.slot == Slot.OUTFIT ? net.minecraft.Util.getMillis() / 22F % 360 : 180 + swing;   // an outfit is seen from all sides
        try {
            p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = to;
            p.setYRot(to);
            p.setXRot(0);
            InventoryScreen.renderEntityInInventory(g, x, y, scale, new Quaternionf().rotateZ(Mth.PI).rotateX(-0.12F), null, p);
        } finally {
            preview = null;
            p.yBodyRot = body;
            p.yBodyRotO = bodyO;
            p.yHeadRot = head;
            p.yHeadRotO = headO;
            p.setYRot(yaw);
            p.setXRot(pitch);
        }
    }

    /** For the test driver. */
    public static String debugState() {
        return "looks=" + WORN.values();
    }
}
