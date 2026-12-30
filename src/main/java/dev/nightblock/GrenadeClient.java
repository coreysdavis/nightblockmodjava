package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Client: the grenade key (0.182.0, B by default). Held, it shows where the grenade would go: the arc, every bounce, and a
 * ring where it will lie when it goes off (the Disco Hen's where she lands and dances). Let go, and it is thrown, without
 * putting the gun away: the one in hand if it is a grenade, else the first one carried. Every hand grenade is thrown and
 * falls alike (Grenades.Thrown), so one sum serves them all; only the end differs.
 */
public final class GrenadeClient {
    private GrenadeClient() {}

    static final KeyMapping KEY = new KeyMapping("key.nightblock.grenade", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.nightblock");

    /** The throw, as Grenades.Thrown is shot: speed, the lift above the look, gravity, drag. */
    private static final float SPEED = 0.95F, LIFT = -10.0F;
    private static final double GRAVITY = 0.05, DRAG = 0.99;
    /** Grenades.Thrown's fuses. */
    private static final int FUSE = 40, HEN_FUSE = 100;

    private static boolean held;

    static void init() {
        MinecraftForge.EVENT_BUS.register(GrenadeClient.class);
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
    }

    static boolean grenade(ItemStack st) {
        Item i = st.getItem();
        return i instanceof Grenades.GrenadeItem || i instanceof EclipseGrenades.Nade;
    }

    /** The inventory slot the key throws from: the selected one if it holds a grenade, else the first that does; -1: none. */
    static int slot(LocalPlayer p) {
        var inv = p.getInventory();
        if (grenade(inv.getSelected())) return inv.selected;
        for (int i = 0; i < inv.items.size(); i++) if (grenade(inv.items.get(i))) return i;
        return -1;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            held = false;
            return;
        }
        boolean down = KEY.isDown() && mc.screen == null && !p.isSpectator();
        if (held && !down && mc.screen == null) {
            int slot = slot(p);
            if (slot >= 0 && !p.getCooldowns().isOnCooldown(p.getInventory().getItem(slot).getItem())) Net.CHANNEL.sendToServer(new Net.GrenadeThrow(slot));
            else if (slot < 0) p.displayClientMessage(net.minecraft.network.chat.Component.literal("No grenades.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
        }
        held = down;
        while (KEY.consumeClick()) { /* the hold is what counts */ }
    }

    /** One point of the path, and whether the grenade has come to rest there. */
    private record Step(Vec3 at, boolean bounce) {}

    /** Where a grenade thrown now would go, tick by tick, to the moment it goes off (or the Hen lands). */
    static List<Step> path(LocalPlayer p, float part, boolean hen) {
        List<Step> l = new ArrayList<>();
        Vec3 at = p.getEyePosition(part).subtract(0, 0.1, 0);
        float xr = p.getViewXRot(part), yr = p.getViewYRot(part);
        double vx = -Mth.sin(yr * Mth.DEG_TO_RAD) * Mth.cos(xr * Mth.DEG_TO_RAD);
        double vy = -Mth.sin((xr + LIFT) * Mth.DEG_TO_RAD);
        double vz = Mth.cos(yr * Mth.DEG_TO_RAD) * Mth.cos(xr * Mth.DEG_TO_RAD);
        Vec3 v = new Vec3(vx, vy, vz).normalize().scale(SPEED);
        Vec3 own = p.getDeltaMovement();
        v = v.add(own.x, p.onGround() ? 0 : own.y, own.z);
        l.add(new Step(at, false));
        for (int t = 0, end = hen ? HEN_FUSE : FUSE; t < end; t++) {
            Vec3 to = at.add(v);
            BlockHitResult hit = p.level().clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            boolean bounce = false;
            if (hit.getType() != HitResult.Type.MISS) {
                Direction side = hit.getDirection();
                if (hen && side == Direction.UP) {
                    l.add(new Step(hit.getLocation(), true));
                    return l;
                }
                double k = 0.35, s = 0.6;
                Vec3 out = switch (side.getAxis()) {
                    case X -> new Vec3(-v.x * k, v.y * s, v.z * s);
                    case Y -> new Vec3(v.x * s, -v.y * k, v.z * s);
                    case Z -> new Vec3(v.x * s, v.y * s, -v.z * k);
                };
                if (side == Direction.UP && out.y < 0.08) out = new Vec3(out.x * 0.5, 0, out.z * 0.5);
                at = hit.getLocation().add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.06));
                v = out;
                bounce = true;
                l.add(new Step(at, true));
            }
            at = at.add(v);
            v = v.scale(p.isInWater() ? 0.8 : DRAG).subtract(0, GRAVITY, 0);
            if (!bounce || v.lengthSqr() > 1.0E-4) l.add(new Step(at, false));
        }
        return l;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !held) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        int slot = slot(p);
        if (slot < 0) return;
        ItemStack st = p.getInventory().getItem(slot);
        boolean hen = st.is(Grenades.HEN.get());
        float part = e.getPartialTick();
        List<Step> path = path(p, part, hen);
        if (path.size() < 2) return;
        // The colour of what is thrown, dulled: the Hen pink, the Frag ember, an Eclipse grenade its pale gold.
        int rgb = hen ? 0xE07AC0 : st.getItem() instanceof EclipseGrenades.Nade ? 0xD8C890 : 0xE08A4A;
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        double radius = hen ? NbConfig.settings.henBlastRadius : st.getItem() instanceof EclipseGrenades.Nade ? 4 : NbConfig.settings.fragRadius;

        PoseStack ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lines());
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        // Dashes along the way, fading towards the end; skip the first metre so it does not sit in the face.
        double walked = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).at(), c = path.get(i).at();
            double len = a.distanceTo(c);
            walked += len;
            if (walked < 1.0 || len < 1.0E-4 || i % 2 == 0) continue;
            float alpha = (float) Mth.clamp(1.0 - (double) i / path.size() * 0.5, 0.4, 1.0);
            line(vc, m, n, a, c, r, g, b, alpha);
        }
        for (Step s : path) if (s.bounce()) ring(vc, m, n, s.at(), 0.25, r, g, b, 0.9F);
        Vec3 end = path.get(path.size() - 1).at();
        ring(vc, m, n, end, radius, r, g, b, 0.8F);
        ring(vc, m, n, end, 0.4, 1F, 1F, 1F, 0.9F);
        buf.endBatch(RenderType.lines());
        ps.popPose();
    }

    private static void line(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 a, Vec3 c, float r, float g, float b, float alpha) {
        Vec3 d = c.subtract(a).normalize();
        vc.vertex(m, (float) a.x, (float) a.y, (float) a.z).color(r, g, b, alpha).normal(n, (float) d.x, (float) d.y, (float) d.z).endVertex();
        vc.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(r, g, b, alpha).normal(n, (float) d.x, (float) d.y, (float) d.z).endVertex();
    }

    /** A flat ring on the ground about a point. */
    private static void ring(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 at, double radius, float r, float g, float b, float alpha) {
        int seg = Math.max(12, (int) (radius * 10));
        double y = at.y + 0.05;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            line(vc, m, n, new Vec3(at.x + Math.cos(a0) * radius, y, at.z + Math.sin(a0) * radius),
                    new Vec3(at.x + Math.cos(a1) * radius, y, at.z + Math.sin(a1) * radius), r, g, b, alpha);
        }
    }
}
