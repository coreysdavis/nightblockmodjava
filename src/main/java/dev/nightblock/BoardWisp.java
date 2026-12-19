package dev.nightblock;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/**
 * Client: the green ghost-flames that drift about coffin boards now and then (0.49.0). The soul-fire flame's sprite
 * (the game's own, used by name, not copied), tinted a sickly green, glowing in the dark, wandering slowly and fading.
 */
public final class BoardWisp extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final double wobble;
    /** The ones alive now (WispField keeps count against its ceiling). */
    static final java.util.List<BoardWisp> LIVE = new java.util.ArrayList<>();

    private BoardWisp(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        xd = dx;
        yd = dy;
        zd = dz;
        friction = 0.96F;
        gravity = -0.002F;
        hasPhysics = false;
        lifetime = 50 + random.nextInt(50);
        quadSize *= 0.55F + random.nextFloat() * 0.35F;
        float g = 0.85F + random.nextFloat() * 0.15F;
        setColor(0.45F, g, 0.4F);
        alpha = 0F;
        wobble = random.nextDouble() * Math.PI * 2;
        setSpriteFromAge(sprites);
        LIVE.add(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) return;
        setSpriteFromAge(sprites);
        // A slow wander, never in a straight line.
        double t = age * 0.12 + wobble;
        xd += Math.cos(t) * 0.0018;
        zd += Math.sin(t * 1.3) * 0.0018;
        float f = (float) age / lifetime;
        alpha = f < 0.2F ? f / 0.2F * 0.85F : f > 0.7F ? (1F - f) / 0.3F * 0.85F : 0.85F;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partial) {
        return 0xF000F0;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new BoardWisp(level, x, y, z, dx, dy, dz, sprites);
        }
    }

    static void providers(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModContent.BOARD_WISP.get(), Provider::new);
    }
}
