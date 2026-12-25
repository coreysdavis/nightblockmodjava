package dev.nightblock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * What a Disco Hen dances to (0.115.0), on each player's own computer: it comes from her, goes round for as long as she
 * dances (eight seconds is once through), and stops when she does. Never loaded on a dedicated server.
 */
final class HenMusic extends AbstractTickableSoundInstance {
    private final Grenades.DiscoHen hen;

    private HenMusic(SoundEvent event, Grenades.DiscoHen hen) {
        super(event, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.hen = hen;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0F;
        this.x = hen.getX();
        this.y = hen.getY();
        this.z = hen.getZ();
    }

    static void start(Grenades.DiscoHen hen) {
        SoundEvent se = Sfx.event("hen_dance");
        if (se != null) Minecraft.getInstance().getSoundManager().play(new HenMusic(se, hen));
    }

    @Override
    public void tick() {
        if (hen.isRemoved() || !hen.isAlive()) {
            stop();
            return;
        }
        x = hen.getX();
        y = hen.getY();
        z = hen.getZ();
        var p = Minecraft.getInstance().player;
        if (p != null && p.distanceToSqr(hen) < 20 * 20) Soundtrack.henDances();
    }
}
