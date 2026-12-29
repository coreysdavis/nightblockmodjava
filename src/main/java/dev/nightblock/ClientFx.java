package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * What a player sees of the game beyond the blocks: the stars-and-emeralds tracker in the corner, and the show when a
 * power-up goes off (a ring of light rolling outward, a brief wash of colour over the screen, sparks around you).
 * Never loaded on a dedicated server.
 */
public final class ClientFx {
    private ClientFx() {}

    /** One look per power-up, in Powerups.Type order. */
    private enum Look {
        FULL_AMMO(0.40F, 0.92F, 1.00F, 9.0, 0.55, 0.16F, 0),
        DOUBLE(0.35F, 1.00F, 0.50F, 9.0, 0.55, 0.16F, 1),
        ONE_SHOT(1.00F, 0.22F, 0.20F, 12.0, 0.7, 0.20F, 2),
        SHOCKWAVE(1.00F, 0.78F, 0.30F, 34.0, Powerups.WAVE_SPEED, 0.42F, 3),
        MEDIC(1.00F, 0.55F, 0.75F, 9.0, 0.5, 0.18F, 4);

        final float r, g, b, flash;
        final double reach, speed;
        final int aura;

        Look(float r, float g, float b, double reach, double speed, float flash, int aura) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.reach = reach;
            this.speed = speed;
            this.flash = flash;
            this.aura = aura;
        }
    }

    private static final class Burst {
        final Look look;
        final Vec3 at;
        int age;

        Burst(Look look, Vec3 at) {
            this.look = look;
            this.at = at;
        }

        double radius(float partial) {
            return (age + partial) * look.speed;
        }

        boolean done() {
            return age * look.speed > look.reach;
        }
    }

    private static final List<Burst> bursts = new ArrayList<>();
    private static int stars = -1;
    private static int keys = -1;
    private static int emeralds;
    /** The wash of colour over the screen: how strong it started, its colour, and how many ticks of it are left. */
    private static float flashStart;
    private static float flashR, flashG, flashB;
    private static int flashLeft;
    private static final int FLASH_TICKS = 14;
    private static Look aura;
    private static int auraLeft;
    private static int shown;

    static void init() {
        MinecraftForge.EVENT_BUS.register(ClientFx.class);
    }

    static void setStars(int value, int keyCount) {
        stars = value;
        keys = keyCount;
    }

    public static String debugState() {
        return "stars=" + stars + " emeralds=" + emeralds + " bursts=" + bursts.size() + " flashLeft=" + flashLeft + " fxShown=" + shown;
    }

    /** A power-up went off at that spot. */
    static void start(int kind, double x, double y, double z) {
        Look[] looks = Look.values();
        if (kind < 0 || kind >= looks.length) return;
        Look look = looks[kind];
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        shown++;
        Vec3 at = new Vec3(x, y, z);
        bursts.add(new Burst(look, at));
        if (NbConfig.settings.screenFlash) {
            flashStart = look.flash;
            flashR = look == Look.SHOCKWAVE ? 1.0F : look.r;
            flashG = look == Look.SHOCKWAVE ? 0.97F : look.g;
            flashB = look == Look.SHOCKWAVE ? 0.88F : look.b;
            flashLeft = FLASH_TICKS;
        }
        aura = look;
        auraLeft = 24;
        if (look == Look.SHOCKWAVE) {
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.5, z, 0, 0, 0);
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                level.addParticle(ParticleTypes.FLAME, x, y + 0.3, z, Math.cos(a) * 0.45, 0.02, Math.sin(a) * 0.45);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        stars = -1;
        keys = -1;
        bursts.clear();
        flashLeft = 0;
        auraLeft = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null) {
            bursts.clear();
            return;
        }
        if (mc.isPaused()) return;
        if (p.tickCount % 5 == 0) emeralds = p.getInventory().countItem(Items.EMERALD) + 9 * p.getInventory().countItem(Items.EMERALD_BLOCK) + GearClient.purse();
        if (flashLeft > 0) flashLeft--;
        for (Iterator<Burst> it = bursts.iterator(); it.hasNext(); ) {
            Burst b = it.next();
            b.age++;
            if (b.done()) {
                it.remove();
                continue;
            }
            // Sparks riding the front of the ring.
            double r = b.radius(0);
            int n = b.look == Look.SHOCKWAVE ? (int) Mth.clamp(r * 5, 14, 90) : (int) Mth.clamp(r * 3, 6, 24);
            for (int i = 0; i < n; i++) {
                double a = level.random.nextDouble() * Math.PI * 2;
                double px = b.at.x + Math.cos(a) * r, pz = b.at.z + Math.sin(a) * r;
                level.addParticle(spark(b.look, i), px, b.at.y + 0.2 + level.random.nextDouble() * 0.5, pz, Math.cos(a) * 0.06, 0.03, Math.sin(a) * 0.06);
            }
        }
        if (auraLeft > 0 && aura != null) {
            auraLeft--;
            aura(level, p, aura, 24 - auraLeft);
        }
    }

    /** Sparks in the power-up's colour. Only kinds that give their own light: these go off at night. */
    private static ParticleOptions spark(Look look, int i) {
        return switch (look) {
            case FULL_AMMO -> i % 2 == 0 ? ParticleTypes.SCRAPE : ParticleTypes.GLOW;
            case DOUBLE -> ParticleTypes.TOTEM_OF_UNDYING;
            case ONE_SHOT -> i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.LAVA;
            case SHOCKWAVE -> i % 3 == 0 ? ParticleTypes.FLAME : i % 3 == 1 ? ParticleTypes.WAX_ON : ParticleTypes.ELECTRIC_SPARK;
            case MEDIC -> i % 2 == 0 ? ParticleTypes.WAX_OFF : ParticleTypes.END_ROD;
        };
    }

    /** A spiral of sparks rising around you: the power-up reached you too. */
    private static void aura(ClientLevel level, LocalPlayer p, Look look, int t) {
        for (int k = 0; k < 2; k++) {
            double a = t * 0.55 + k * Math.PI;
            double x = p.getX() + Math.cos(a) * 0.75, z = p.getZ() + Math.sin(a) * 0.75, y = p.getY() + 0.1 + t * 0.085;
            level.addParticle(spark(look, t + k), x, y, z, 0, 0.02, 0);
            if (look == Look.MEDIC && t % 5 == 0) level.addParticle(ParticleTypes.HEART, x, y + 0.2, z, 0, 0.05, 0);
        }
    }

    /** The rings: a flat band of light on the ground, and a low wall of light at its front edge. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || bursts.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float partial = mc.isPaused() ? 0 : e.getPartialTick();
        for (Burst b : bursts) {
            double r = b.radius(partial);
            float life = (float) Mth.clamp(1.0 - r / b.look.reach, 0, 1);
            float alpha = Math.min(1.0F, 1.25F * life);
            double width = b.look == Look.SHOCKWAVE ? 4.5 : 1.8;
            double inner = Math.max(0, r - width);
            double wall = b.look == Look.SHOCKWAVE ? 2.8 : 1.0;
            pose.pushPose();
            pose.translate(b.at.x - cam.x, b.at.y + 0.08 - cam.y, b.at.z - cam.z);
            Matrix4f m = pose.last().pose();
            int seg = 64;
            for (int i = 0; i < seg; i++) {
                double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float ri = (float) inner, ro = (float) r;
                // ground band, fading to nothing behind the front
                quad(vc, m, c0 * ri, 0, s0 * ri, 0, c1 * ri, 0, s1 * ri, 0, c1 * ro, 0, s1 * ro, alpha, c0 * ro, 0, s0 * ro, alpha, b.look);
                // the front itself, fading upward
                quad(vc, m, c0 * ro, 0, s0 * ro, alpha, c1 * ro, 0, s1 * ro, alpha, c1 * ro, (float) wall, s1 * ro, 0, c0 * ro, (float) wall, s0 * ro, 0, b.look);
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.lightning());
    }

    /** One four-cornered piece, drawn facing both ways. */
    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float a0, float x1, float y1, float z1, float a1,
                             float x2, float y2, float z2, float a2, float x3, float y3, float z3, float a3, Look k) {
        vc.vertex(m, x0, y0, z0).color(k.r, k.g, k.b, a0).endVertex();
        vc.vertex(m, x1, y1, z1).color(k.r, k.g, k.b, a1).endVertex();
        vc.vertex(m, x2, y2, z2).color(k.r, k.g, k.b, a2).endVertex();
        vc.vertex(m, x3, y3, z3).color(k.r, k.g, k.b, a3).endVertex();
        vc.vertex(m, x3, y3, z3).color(k.r, k.g, k.b, a3).endVertex();
        vc.vertex(m, x2, y2, z2).color(k.r, k.g, k.b, a2).endVertex();
        vc.vertex(m, x1, y1, z1).color(k.r, k.g, k.b, a1).endVertex();
        vc.vertex(m, x0, y0, z0).color(k.r, k.g, k.b, a0).endVertex();
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        if (flashLeft > 0 && NbConfig.settings.screenFlash) {
            float left = (flashLeft - (mc.isPaused() ? 0 : e.getPartialTick())) / FLASH_TICKS;
            float a = flashStart * Mth.clamp(left, 0, 1) * Mth.clamp(left, 0, 1);
            int argb = ((int) (a * 255) << 24) | ((int) (flashR * 255) << 16) | ((int) (flashG * 255) << 8) | (int) (flashB * 255);
            if ((argb >>> 24) > 0) g.fill(0, 0, w, h, argb);
        }
        if (stars < 0 || !NbConfig.settings.hudTracker || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        if (mc.options.renderDebug) return;
        // Bottom left, under the chat: the mirror of the weapon and ammunition display on the right.
        Font font = mc.font;
        int x = 4, y = h - 37;
        g.renderItem(new ItemStack(Items.EMERALD), x, y);
        g.drawString(font, String.valueOf(emeralds), x + 19, y + 5, 0x55FF7F, true);
        g.renderItem(new ItemStack(Items.NETHER_STAR), x, y + 17);
        g.drawString(font, String.valueOf(stars), x + 19, y + 22, 0xFFE066, true);
        // The team's keys, beside the emeralds once the run has gates to open (above them they would sit under the chat).
        if (keys >= 0) {
            int kx = x + 19 + Math.max(font.width(String.valueOf(emeralds)), font.width(String.valueOf(stars))) + 10;
            g.renderItem(new ItemStack(ModContent.OLD_KEY.get()), kx, y);
            g.drawString(font, String.valueOf(keys), kx + 19, y + 5, keys > 0 ? 0xD8D8E0 : 0x8A8A96, true);
        }
    }
}
