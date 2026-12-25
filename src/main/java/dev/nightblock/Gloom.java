package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The feel of the place, on each player's own computer: a sickly haze by day that closes in and turns violet at night
 * (blood red when a boss or a pack is out), motes drifting on the air, eyes out in the dark, a bell at nightfall, wind
 * and whispers, and the mod's own music - one piece for building by day, one for the fight at night.
 * All of it follows what the server says the hour is, and all of it can be turned down or off in settings.json.
 * Never loaded on a dedicated server.
 */
public final class Gloom {
    private Gloom() {}

    /** What the server last said: -1 nothing yet (not a Nightblock game), 0 day, 1 night, 2 a night with a boss or a pack out, 3 a blood moon. */
    private static int phase = -1;
    /** 0 by day, 1 at night, sliding between the two over a few seconds. */
    private static float dark, darkBefore;
    /** The same for the red of a boss night. */
    private static float blood, bloodBefore;
    /** And for a blood moon (0.105.0): the sky redder still, and the moon itself huge and red. */
    private static float moon, moonBefore;
    private static int nextAmbient = 200;
    private static final RandomSource RNG = RandomSource.create();

    // The haze, as red, green, blue.
    private static final float[] DAY = {0.50F, 0.54F, 0.46F};
    private static final float[] DUSK = {0.72F, 0.40F, 0.15F};
    private static final float[] NIGHT = {0.085F, 0.03F, 0.125F};
    private static final float[] BLOOD = {0.17F, 0.015F, 0.03F};
    private static final float[] RED = {0.34F, 0.02F, 0.025F};
    /**
     * The day haze where the camera is (0.41.0): a zone's own biome (ZoneBiomes) gives its fog colour, anywhere else the
     * Old Road's DAY. Slides to a new zone's over a few seconds; at night a little of it tints the dark.
     */
    private static final float[] zoneDay = DAY.clone();

    static void init() {
        MinecraftForge.EVENT_BUS.register(Gloom.class);
    }

    static void setMood(int p) {
        Minecraft mc = Minecraft.getInstance();
        boolean nightfall = phase == 0 && p >= 1;
        if (phase < 0) {
            // Just joined: no slow fade from a bright day that never was.
            dark = darkBefore = p >= 1 ? 1 : 0;
            blood = bloodBefore = p >= 2 ? 1 : 0;
        }
        phase = p;
        if (nightfall && strength() > 0 && mc.player != null && mc.level != null) {
            SoundEvent bell = Sfx.event("night_bell");
            if (bell != null) mc.level.playLocalSound(mc.player.getX(), mc.player.getY() + 6, mc.player.getZ(), bell, SoundSource.AMBIENT, 0.9F, 1.0F, false);
            nextAmbient = 260;
        }
    }

    /** 0 by day, 1 at night, for this frame. */
    static float darkness(float partial) {
        return Mth.lerp(partial, darkBefore, dark);
    }

    private static float strength() {
        return (float) Mth.clamp(NbConfig.settings.gloom, 0.0, 1.0);
    }

    static String debugState() {
        return "mood=" + phase + " dark=" + String.format(java.util.Locale.ROOT, "%.2f", dark) + " music=" + (playing == null ? "none" : playing)
                + " musicVolume=" + (track == null ? "0" : String.format(java.util.Locale.ROOT, "%.2f", track.level())) + " musicFile=" + (track == null || track.getSound() == null ? "none" : track.getSound().getLocation().getPath()) + " eyes=" + eyes.size()
                + (eyes.isEmpty() ? "" : " eye0=" + String.format(java.util.Locale.ROOT, "%.1f,%.1f,%.1f", eyes.get(0).at.x, eyes.get(0).at.y, eyes.get(0).at.z));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        phase = -1;
        dark = darkBefore = blood = bloodBefore = moon = moonBefore = 0;
        eyes.clear();
        if (track != null) track.fadeOut();
        track = null;
        playing = null;
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        music(mc);
        if (p == null || level == null || phase < 0 || mc.isPaused()) return;
        darkBefore = dark;
        bloodBefore = blood;
        dark = approach(dark, phase >= 1 ? 1 : 0, 0.012F);
        blood = approach(blood, phase >= 2 ? 1 : 0, 0.012F);
        moonBefore = moon;
        moon = approach(moon, phase == 3 ? 1 : 0, 0.02F);
        zoneHaze(mc, level);
        float g = strength();
        if (g <= 0) {
            eyes.clear();
            return;
        }
        motes(level, p, g);
        watchers(level, p, g);
        if (--nextAmbient <= 0) {
            boolean night = phase >= 1;
            String key = !night ? "ambient_wind" : RNG.nextInt(3) == 0 ? "ambient_moan" : "ambient_whisper";
            SoundEvent se = Sfx.event(key);
            double a = RNG.nextDouble() * Math.PI * 2;
            if (se != null) {
                level.playLocalSound(p.getX() + Math.cos(a) * 7, p.getY() + (key.equals("ambient_moan") ? -6 : 1.5), p.getZ() + Math.sin(a) * 7,
                        se, SoundSource.AMBIENT, (night ? 0.5F : 0.3F) * g, 0.9F + RNG.nextFloat() * 0.2F, false);
            }
            nextAmbient = night ? 360 + RNG.nextInt(500) : 700 + RNG.nextInt(900);
        }
    }

    private static float approach(float v, float goal, float step) {
        return goal > v ? Math.min(goal, v + step) : Math.max(goal, v - step);
    }

    /** Things drifting on the air: pale flakes by day, violet sparks at night, red spores on a boss night. */
    private static void motes(ClientLevel level, LocalPlayer p, float g) {
        int n = dark > 0.5F ? 2 : 1;
        for (int i = 0; i < n; i++) {
            if (RNG.nextFloat() > g) continue;
            ParticleOptions kind = dark < 0.5F ? ParticleTypes.WHITE_ASH
                    : blood > 0.5F ? ParticleTypes.CRIMSON_SPORE
                    : i == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WHITE_ASH;
            double x = p.getX() + (RNG.nextDouble() - 0.5) * 22, y = p.getY() + (RNG.nextDouble() - 0.3) * 10, z = p.getZ() + (RNG.nextDouble() - 0.5) * 22;
            if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            level.addParticle(kind, x, y, z, (RNG.nextDouble() - 0.5) * 0.02, kind == ParticleTypes.REVERSE_PORTAL ? 0.01 : -0.01, (RNG.nextDouble() - 0.5) * 0.02);
        }
    }

    // ---------------------------------------------------------------- the haze

    private static void zoneHaze(Minecraft mc, ClientLevel level) {
        float[] want = DAY;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        var biome = level.getBiome(BlockPos.containing(eye));
        if (biome.unwrapKey().map(k -> k.location().getNamespace().equals(Nightblock.MODID)).orElse(false)) {
            int c = biome.value().getFogColor();
            want = new float[]{((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F};
        }
        for (int i = 0; i < 3; i++) zoneDay[i] = approach(zoneDay[i], want[i], 0.0025F);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        float g = strength();
        if (phase < 0 || g <= 0 || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float pt = (float) e.getPartialTick();
        float d = Mth.lerp(pt, darkBefore, dark), b = Mth.lerp(pt, bloodBefore, blood);
        float k = (0.78F + 0.14F * d) * g;
        float[] c = new float[3];
        // The afternoon turns the colour of a pumpkin as nightfall comes on.
        Minecraft mc = Minecraft.getInstance();
        float hour = mc.level == null ? 0 : (mc.level.getDayTime() % 24000L) / (float) Math.max(1000, NbConfig.settings.nightStartTime);
        float dusk = hour > 1.05F ? 0 : Mth.clamp((hour - 0.5F) / 0.45F, 0, 1);
        dusk = dusk * dusk * (3 - 2 * dusk);
        for (int i = 0; i < 3; i++) {
            float night = Mth.lerp(Mth.lerp(pt, moonBefore, moon), Mth.lerp(b, NIGHT[i] + (zoneDay[i] - DAY[i]) * 0.10F, BLOOD[i]), RED[i]);
            c[i] = Mth.lerp(d, Mth.lerp(dusk, zoneDay[i], DUSK[i]), Math.max(0, night));
        }
        // By day keep the hour in it: the haze dims and warms with the real sky at dawn and dusk.
        float sky = Mth.clamp((e.getRed() + e.getGreen() + e.getBlue()) / 1.9F, 0.12F, 1.0F);
        float keep = Mth.lerp(d, sky, 1.0F);
        e.setRed(Mth.lerp(k, e.getRed(), c[0] * keep));
        e.setGreen(Mth.lerp(k, e.getGreen(), c[1] * keep));
        e.setBlue(Mth.lerp(k, e.getBlue(), c[2] * keep));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog e) {
        float g = strength();
        if (phase < 0 || g <= 0 || e.getType() != FogType.NONE) return;
        float d = Mth.lerp((float) e.getPartialTick(), darkBefore, dark);
        float far = e.getFarPlaneDistance(), near = e.getNearPlaneDistance();
        if (e.getMode() == FogRenderer.FogMode.FOG_SKY) {
            // The sky is a flat sheet a little way overhead: fog that thick over it paints the whole sky in the haze's
            // colour and leaves the sun, the moon and the stars showing through.
            e.setNearPlaneDistance(0);
            e.setFarPlaneDistance(Math.min(far, Mth.lerp(g, far, Mth.lerp(d, 52.0F, 19.0F))));
        } else {
            float want = Mth.lerp(d, 132.0F, (float) NbConfig.settings.gloomNightSight);
            float f = Math.min(far, Mth.lerp(g, far, want));
            if (f >= far) return; // something else (blindness, a short view distance) already has it closer
            e.setFarPlaneDistance(f);
            e.setNearPlaneDistance(Math.min(near, f * Mth.lerp(d, 0.30F, 0.10F)));
        }
        e.setCanceled(true);
    }

    // ---------------------------------------------------------------- eyes in the dark

    private static final class Eyes {
        Vec3 at;
        int age, life, blink;
        float r, g, b, size;
    }

    private static final List<Eyes> eyes = new ArrayList<>();

    /** Now and then at night, a pair of eyes opens out in the dark, watches for a while, and is gone. */
    private static void watchers(ClientLevel level, LocalPlayer p, float g) {
        for (Iterator<Eyes> it = eyes.iterator(); it.hasNext(); ) {
            Eyes w = it.next();
            w.age++;
            // Come too close, or let day break, and they shut.
            if (w.age < w.life - 12 && (dark < 0.6F || p.getEyePosition().distanceToSqr(w.at) < 81)) w.life = w.age + 12;
            if (w.age >= w.life) it.remove();
        }
        if (!NbConfig.settings.eyesInTheDark || dark < 0.9F || eyes.size() >= (phase >= 2 ? 4 : 2)) return;
        if (RNG.nextInt(phase >= 2 ? 70 : 140) != 0) return;
        double a = RNG.nextDouble() * Math.PI * 2, dist = 13 + RNG.nextDouble() * 9;
        Vec3 at = p.getEyePosition().add(Math.cos(a) * dist, -2.5 + RNG.nextDouble() * 6.5, Math.sin(a) * dist);
        BlockPos bp = BlockPos.containing(at);
        if (!level.getBlockState(bp).isAir() || !level.getBlockState(bp.above()).isAir()) return;
        Eyes w = new Eyes();
        w.at = at;
        w.life = 70 + RNG.nextInt(90);
        w.blink = 25 + RNG.nextInt(30);
        w.size = 0.75F + RNG.nextFloat() * 0.9F;
        int kind = phase >= 2 ? 0 : RNG.nextInt(3);
        w.r = kind == 2 ? 0.75F : 1.0F;
        w.g = kind == 0 ? 0.12F : kind == 1 ? 0.62F : 1.0F;
        w.b = kind == 0 ? 0.08F : kind == 1 ? 0.10F : 0.55F;
        eyes.add(w);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) redMoon(e);
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || eyes.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        Vector3f left = e.getCamera().getLeftVector(), up = e.getCamera().getUpVector();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float partial = mc.isPaused() ? 0 : e.getPartialTick();
        Matrix4f m = pose.last().pose();
        for (Eyes w : eyes) {
            float t = w.age + partial;
            float alpha = Mth.clamp(Math.min(t / 14.0F, (w.life - t) / 12.0F), 0, 1);
            // A blink: shut for a moment, twice in a long stare.
            float since = (t - w.blink) % 60.0F;
            float open = t > w.blink && since < 5 ? Math.abs(since - 2.5F) / 2.5F : 1.0F;
            if (alpha <= 0.01F || open <= 0.05F) continue;
            float cx = (float) (w.at.x - cam.x), cy = (float) (w.at.y - cam.y), cz = (float) (w.at.z - cam.z);
            float hw = 0.19F * w.size, hh = 0.10F * w.size * open, gap = 0.37F * w.size;
            for (int side = -1; side <= 1; side += 2) {
                float ox = cx + left.x() * gap * side, oy = cy + left.y() * gap * side, oz = cz + left.z() * gap * side;
                // A soft glow, then the eye itself brighter in the middle of it.
                eye(vc, m, ox, oy, oz, left, up, hw * 2.2F, hh * 2.6F, w, alpha * 0.2F);
                eye(vc, m, ox, oy, oz, left, up, hw, hh, w, alpha);
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    /** The moon of a blood moon: a great red disc over the real one, with a glow round it and a few darker seas on it. */
    private static void redMoon(RenderLevelStageEvent e) {
        float a = Mth.lerp(e.getPartialTick(), moonBefore, moon);
        Minecraft mc = Minecraft.getInstance();
        if (a <= 0.01F || mc.level == null) return;
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90));
        // Right over the real moon, wherever that is in the sky just now.
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(mc.level.getTimeOfDay(e.getPartialTick()) * 360 + 180));
        Matrix4f m = pose.last().pose();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        disc(m, 0, 0, 52, 0.9F, 0.06F, 0.04F, 0.34F * a, 0);
        disc(m, 0, 0, 19, 0.86F, 0.13F, 0.07F, a, a);
        for (float[] s : new float[][]{{-5, 4, 5}, {4, 6, 3.4F}, {3, -5, 5.6F}, {-7, -5, 3}, {9, 0, 2.6F}}) disc(m, s[0], s[1], s[2], 0.50F, 0.04F, 0.04F, 0.6F * a, 0.25F * a);
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void disc(Matrix4f m, float x, float z, float r, float red, float green, float blue, float in, float out) {
        var t = com.mojang.blaze3d.vertex.Tesselator.getInstance();
        var b = t.getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_FAN, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        b.vertex(m, x, 100, z).color(red, green, blue, in).endVertex();
        for (int i = 0; i <= 40; i++) {
            double k = i * Math.PI * 2 / 40;
            b.vertex(m, x + (float) Math.cos(k) * r, 100, z + (float) Math.sin(k) * r).color(red, green, blue, out).endVertex();
        }
        t.end();
    }

    private static void eye(VertexConsumer vc, Matrix4f m, float x, float y, float z, Vector3f l, Vector3f u, float hw, float hh, Eyes w, float a) {
        float[][] c = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int pass = 0; pass < 2; pass++) { // both faces, whichever way the camera's "left" happens to wind
            for (int i = 0; i < 4; i++) {
                float[] k = c[pass == 0 ? i : 3 - i];
                vc.vertex(m, x + l.x() * hw * k[0] + u.x() * hh * k[1], y + l.y() * hw * k[0] + u.y() * hh * k[1], z + l.z() * hw * k[0] + u.z() * hh * k[1])
                        .color(w.r, w.g, w.b, a).endVertex();
            }
        }
    }

    // ---------------------------------------------------------------- music

    /** One piece playing: it fades in, and fades out when told to rather than stopping dead. */
    private static final class Track extends AbstractTickableSoundInstance {
        private float goal;

        Track(SoundEvent event, boolean loop, float goal) {
            super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = loop;
            this.delay = 0;
            this.volume = 0.02F;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.goal = goal;
        }

        @Override
        public void tick() {
            volume = approach(volume, goal, 0.012F);
            if (goal <= 0 && volume <= 0.001F) stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        void fadeOut() {
            goal = 0;
        }

        void aim(float g) {
            if (goal > 0) goal = g;
        }

        float level() {
            return volume;
        }
    }

    private static Track track;
    private static String playing;
    private static int rest;

    private static void music(Minecraft mc) {
        NbConfig.Settings s = NbConfig.settings;
        float vol = (float) Mth.clamp(s.musicVolume, 0.0, 1.0);
        String want = !s.soundtrack || vol <= 0 || phase < 0 || mc.level == null ? null : phase == 0 ? "music_day"
                : phase >= 2 && OwnAudio.has("music_boss") ? "music_boss" : "music_night";
        if (want == null ? playing != null : !want.equals(playing)) {
            if (track != null) track.fadeOut();
            track = null;
            playing = want;
            // Day music waits a little before it starts; the night's comes straight in under the bell.
            rest = "music_day".equals(want) ? 100 : 30;
        }
        if (want == null) return;
        if (track != null) track.aim(vol);
        if (track != null && mc.getSoundManager().isActive(track)) return;
        if (track != null) {
            // The piece ended (or the game dropped it): by day leave a stretch of quiet before it comes round again.
            track = null;
            rest = want.equals("music_day") ? 900 + RNG.nextInt(900) : 0;
        }
        if (mc.isPaused() || --rest > 0) return;
        if (mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0 || mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) {
            rest = 40;
            return;
        }
        SoundEvent se = Sfx.event(want);
        if (se == null) {
            rest = 200;
            return;
        }
        mc.getMusicManager().stopPlaying();
        // At night one piece loops, unless the player has given several: then one follows another.
        track = new Track(se, !want.equals("music_day") && !OwnAudio.has(want), vol);
        mc.getSoundManager().play(track);
        rest = 40;
    }

    /** While our music has the floor, the game's own does not start. Records in a jukebox are not music to the game. */
    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent e) {
        if (playing == null || e.getSound() == null || e.getSound() instanceof Track) return;
        if (e.getSound().getSource() == SoundSource.MUSIC) e.setSound(null);
    }
}
