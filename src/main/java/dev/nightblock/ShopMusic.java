package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

/**
 * The tune a shop plays while it is open, on each player's own computer: it comes from the keeper, quieter with distance,
 * goes round without a gap, and stops as the shutter comes down. Only the nearest shop is heard, however many are loaded.
 * The keepers of a zone play versions of one tune: from one to the next it changes in step, without starting again (ShopStream). The zone's music goes down while it is near
 * (Soundtrack). It has the Jukebox/Note Blocks slider, and settings.json shopMusicVolume. Never loaded on a dedicated server.
 */
final class ShopMusic extends AbstractTickableSoundInstance {
    /** Blocks: how far it carries (sounds.json has the same), where it starts, and where it is given up. */
    private static final double CARRY = 16, START = 15, DROP = 22;
    /** Another shop has to be this much nearer than the one playing before it takes over. */
    private static final double NEARER = 2;

    private static ShopMusic now;
    /** The one before it, while it goes out under a version of the same tune. */
    private static ShopMusic last;
    /** How fast one version makes way for the next, each tick. */
    private static final float BLEND = 0.04F;
    private static int look;

    private final Keepers.Keeper keeper;
    private final String tune;
    private final boolean join;
    /** The loudest it may be now, what it is on its way to, and how fast it goes there each tick. */
    private float goal = 1, step = 0.05F;

    private ShopMusic(Soundtrack.ShopTune play, Keepers.Keeper keeper, boolean join) {
        super(play.event(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.keeper = keeper;
        this.tune = play.tune();
        this.join = join;
        if (join) this.step = BLEND;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.x = keeper.getX();
        this.y = keeper.getEyeY();
        this.z = keeper.getZ();
    }

    /** Every client tick. The search is only through what is near the camera, twice a second. */
    static void tick(Minecraft mc) {
        if (mc.level == null) {
            now = last = null;
            return;
        }
        if (mc.isPaused()) return;
        if (now != null && (now.goal <= 0 || now.isStopped() || now.age > 20 && !mc.getSoundManager().isActive(now))) now = null;
        if (last != null && last.isStopped()) last = null;
        if (now != null && !now.open()) now.away(0.08F);
        if (--look > 0) return;
        look = 10;
        if (!allowed()) {
            if (now != null) now.away(0.05F);
            return;
        }
        Vec3 ear = ear(mc);
        Keepers.Keeper best = null;
        double near = START;
        for (Keepers.Keeper k : mc.level.getEntitiesOfClass(Keepers.Keeper.class, net.minecraft.world.phys.AABB.ofSize(ear, 2 * START, 2 * START, 2 * START))) {
            double d = k.getEyePosition().distanceTo(ear);
            if (d < near && k.isAlive() && k.shut() != Shutters.SHUT) {
                best = k;
                near = d;
            }
        }
        if (now != null) {
            double d = now.at().distanceTo(ear);
            boolean next = best != null && best != now.keeper && near < d - NEARER;
            if (next && last == null && now.age > 20) {
                Soundtrack.ShopTune tune = tune(mc, best);
                if (tune != null && tune.tune().equals(now.tune)) {
                    last = now;
                    last.away(BLEND);
                    now = new ShopMusic(tune, best, true);
                    mc.getSoundManager().play(now);
                    return;
                }
            }
            if (d > DROP || next && last == null && now.age > 20) now.away(0.05F);
            return;                                        // another tune waits until this one is gone
        }
        Soundtrack.ShopTune tune = best == null ? null : tune(mc, best);
        if (tune == null) return;
        now = new ShopMusic(tune, best, false);
        mc.getSoundManager().play(now);
    }

    private static Soundtrack.ShopTune tune(Minecraft mc, Keepers.Keeper k) {
        return Soundtrack.shopTune(k.look(), zone(mc, k), steady(k));
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        var files = Minecraft.getInstance().getResourceManager();
        return CompletableFuture.supplyAsync(() -> {
            try (var in = files.open(sound.getPath())) {
                return (AudioStream) new ShopStream(in, join);
            } catch (java.io.IOException ex) {
                throw new java.util.concurrent.CompletionException(ex);
            }
        }, net.minecraft.Util.backgroundExecutor());
    }

    private static boolean allowed() {
        // Not over the end of a run: the camera of the look back flies past the shops.
        return NbConfig.settings.shopMusicVolume > 0 && slider() > 0 && !PostRunClient.active && !Soundtrack.ending();
    }

    /** The same number for the same shop, always: its keeper's, or where it stands if it is nobody in particular. */
    private static int steady(Keepers.Keeper k) {
        return k.look().isEmpty() ? k.blockPosition().hashCode() : k.look().hashCode();
    }

    /** The zone the shop stands in, by its biome, or empty. */
    private static String zone(Minecraft mc, Keepers.Keeper k) {
        return mc.level.getBiome(k.blockPosition()).unwrapKey().map(b -> b.location()).filter(b -> b.getNamespace().equals(Nightblock.MODID)).map(b -> b.getPath()).orElse("");
    }

    private static Vec3 ear(Minecraft mc) {
        return mc.gameRenderer.getMainCamera().getPosition();
    }

    /** How much the music makes way: 0 out of earshot of a shop's tune, 1 at its counter. */
    static float near() {
        return Math.min(1, near(now) + near(last)) * slider();
    }

    private static float near(ShopMusic m) {
        if (m == null) return 0;
        double d = m.at().distanceTo(ear(Minecraft.getInstance()));
        return (float) Mth.clamp(1 - (d - 4) / (CARRY - 4), 0, 1) * Math.min(1, m.volume / Math.max(0.01F, full()));
    }

    static String debugState() {
        return now == null ? "none" : now.getSound() == null ? "?" : now.getSound().getLocation().getPath() + "@" + now.keeper.look() + "," + String.format(java.util.Locale.ROOT, "%.1f,vol%.2f,near%.2f",
                now.at().distanceTo(ear(Minecraft.getInstance())), now.volume, near());
    }

    /** The player's Jukebox/Note Blocks slider: what they do not hear, the music does not make way for. */
    private static float slider() {
        var o = Minecraft.getInstance().options;
        return o.getSoundSourceVolume(SoundSource.RECORDS) * (o.getSoundSourceVolume(SoundSource.MASTER) > 0 ? 1 : 0);
    }

    private static float full() {
        return (float) Mth.clamp(NbConfig.settings.shopMusicVolume, 0.0, 1.0);
    }

    private Vec3 at() {
        return new Vec3(x, y, z);
    }

    private boolean open() {
        return !keeper.isRemoved() && keeper.isAlive() && keeper.shut() != Shutters.SHUT;
    }

    private void away(float step) {
        if (goal <= 0) return;
        goal = 0;
        this.step = step;
    }

    private int age;

    @Override
    public void tick() {
        age++;
        float to = Soundtrack.henDancing() ? 0 : goal * full();
        volume = to > volume ? Math.min(to, volume + step) : Math.max(to, volume - step);
        if (goal <= 0 && volume <= 0.001F) stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
