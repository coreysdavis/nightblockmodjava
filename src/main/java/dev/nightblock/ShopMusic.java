package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The tune a shop plays while it is open, on each player's own computer: it comes from the keeper, quieter with distance,
 * goes round without a gap, and stops as the shutter comes down. Only the nearest shop is heard, so two never play over
 * each other and however many are loaded, one sound is all there is. The zone's music goes down while it is near
 * (Soundtrack). It has the Jukebox/Note Blocks slider, and settings.json shopMusicVolume. Never loaded on a dedicated server.
 */
final class ShopMusic extends AbstractTickableSoundInstance {
    /** Blocks: how far it carries (sounds.json has the same), where it starts, and where it is given up. */
    private static final double CARRY = 16, START = 15, DROP = 22;
    /** Another shop has to be this much nearer than the one playing before it takes over. */
    private static final double NEARER = 2;

    private static ShopMusic now;
    private static int look;

    private final Keepers.Keeper keeper;
    /** The loudest it may be now, what it is on its way to, and how fast it goes there each tick. */
    private float goal = 1, step = 0.05F;

    private ShopMusic(SoundEvent event, Keepers.Keeper keeper) {
        super(event, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.keeper = keeper;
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
            now = null;
            return;
        }
        if (mc.isPaused()) return;
        if (now != null && (now.goal <= 0 || now.isStopped() || now.age > 20 && !mc.getSoundManager().isActive(now))) now = null;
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
            if (d > DROP || best != null && best != now.keeper && near < d - NEARER) now.away(0.05F);
            return;                                        // the next one waits until this one is gone
        }
        SoundEvent tune = best == null ? null : Soundtrack.shopTune(steady(best));
        if (tune == null) return;
        now = new ShopMusic(tune, best);
        mc.getSoundManager().play(now);
    }

    private static boolean allowed() {
        // Not over the end of a run: the camera of the look back flies past the shops.
        return NbConfig.settings.shopMusicVolume > 0 && slider() > 0 && !PostRunClient.active && !Soundtrack.ending();
    }

    /** The same number for the same shop, always: its keeper's, or where it stands if it is nobody in particular. */
    private static int steady(Keepers.Keeper k) {
        return k.look().isEmpty() ? k.blockPosition().hashCode() : k.look().hashCode();
    }

    private static Vec3 ear(Minecraft mc) {
        return mc.gameRenderer.getMainCamera().getPosition();
    }

    /** How much the music makes way: 0 out of earshot of a shop's tune, 1 at its counter. */
    static float near() {
        if (now == null) return 0;
        double d = now.at().distanceTo(ear(Minecraft.getInstance()));
        return (float) Mth.clamp(1 - (d - 4) / (CARRY - 4), 0, 1) * Math.min(1, now.volume / Math.max(0.01F, full())) * slider();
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
