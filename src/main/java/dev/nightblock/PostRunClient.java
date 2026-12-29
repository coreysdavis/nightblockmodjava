package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of the look back after a run (0.49.0): keeps the numbers the server sends, keeps PostRunScreen up, and flies
 * a camera of its own slowly around the places the run reached, one shot at a time, while the player sits it out.
 */
public final class PostRunClient {
    private PostRunClient() {}

    static final int SHOT = 220;
    /** Ticks after the run ends before the screen comes up: the Game Over title has the stage first. */
    private static final int DELAY = 50;

    static Net.PostRun data;
    static boolean active, ready;
    static int ticks;
    private static ArmorStand cam;
    private static boolean hidGui;
    private static float lastYaw;

    static void init() {
        MinecraftForge.EVENT_BUS.register(PostRunClient.class);
    }

    static void receive(Net.PostRun m) {
        Minecraft mc = Minecraft.getInstance();
        if (!m.open()) {
            Soundtrack.moveOn();
            stop(mc);
            return;
        }
        data = m;
        if (!active) {
            active = true;
            ready = false;
            ticks = 0;
        }
    }

    static void setReady(boolean r) {
        ready = r;
        Net.CHANNEL.sendToServer(new Net.PostRunReady(r));
    }

    private static void stop(Minecraft mc) {
        active = false;
        data = null;
        if (mc.screen instanceof PostRunScreen) mc.setScreen(null);
        if (cam != null && mc.player != null) mc.setCameraEntity(mc.player);
        cam = null;
        if (hidGui) mc.options.hideGui = false;
        hidGui = false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            if (active) {
                active = false;
                data = null;
                cam = null;
                hidGui = false;
            }
            return;
        }
        if (!active || data == null) return;
        if (mc.isPaused()) return;
        ticks++;
        if (ticks < DELAY) return;
        if (!hidGui && !mc.options.hideGui) {
            mc.options.hideGui = true;
            hidGui = true;
        }
        if (mc.screen == null) mc.setScreen(new PostRunScreen());
        fly(mc);
    }

    /** The chat stays out of the picture while the screen is up (T still opens it). */
    @SubscribeEvent
    public static void onOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        if (active && Minecraft.getInstance().screen instanceof PostRunScreen
                && e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id())) e.setCanceled(true);
    }

    /** The places worth a look that this client actually has loaded. */
    private static List<BlockPos> sights(Minecraft mc) {
        List<BlockPos> out = new ArrayList<>();
        double reach = Math.max(2, mc.options.getEffectiveRenderDistance() - 2) * 16.0;
        for (BlockPos b : data.sights()) {
            double dx = b.getX() - mc.player.getX(), dz = b.getZ() - mc.player.getZ();
            if (dx * dx + dz * dz <= reach * reach) out.add(b);
        }
        if (out.isEmpty()) out.add(mc.player.blockPosition().below(45));
        return out;
    }

    private static void fly(Minecraft mc) {
        List<BlockPos> s = sights(mc);
        int t = ticks - DELAY;
        int shot = t / SHOT;
        float u = (t % SHOT) / (float) SHOT;
        BlockPos at = s.get(shot % s.size());
        Vec3 c = new Vec3(at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5);
        // A slow orbit, easing in a little as it goes.
        double a = shot * 2.3 + u * 0.95;
        double r = 22 - 5 * u, h = 13 - 3 * u;
        Vec3 pos = c.add(Math.sin(a) * r, h, Math.cos(a) * r);
        if (cam == null) {
            cam = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            cam.setInvisible(true);
            cam.setPos(pos);
            mc.setCameraEntity(cam);
        }
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
        // Aim a little below it, so it sits in the upper half of the screen, clear of the numbers.
        double dx = c.x - pos.x, dy = c.y - 7 - pos.y, dz = c.z - pos.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) Math.toDegrees(Math.atan2(-dy, Math.sqrt(dx * dx + dz * dz)));
        boolean cut = t % SHOT == 0;
        if (!cut) yaw = lastYaw + Mth.wrapDegrees(yaw - lastYaw);
        lastYaw = yaw;
        double eye = cam.getEyeHeight();
        if (cut) {
            cam.setPos(pos.x, pos.y - eye, pos.z);
            cam.xo = cam.getX();
            cam.yo = cam.getY();
            cam.zo = cam.getZ();
            cam.yRotO = yaw;
            cam.xRotO = pitch;
        } else {
            cam.xo = cam.getX();
            cam.yo = cam.getY();
            cam.zo = cam.getZ();
            cam.yRotO = cam.getYRot();
            cam.xRotO = cam.getXRot();
            cam.setPos(pos.x, pos.y - eye, pos.z);
        }
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        cam.setYHeadRot(yaw);
    }

    /** How dark the fade between shots is now, 0..1. */
    static float fade(float partial) {
        float t = ticks - DELAY + partial;
        if (t < 0) return 1F;
        float in = t % SHOT;
        float edge = Math.min(in, SHOT - in);
        return edge >= 14 ? 0F : 1F - edge / 14F;
    }

    static void pause(Minecraft mc) {
        mc.setScreen(new PauseScreen(true));
    }
}
