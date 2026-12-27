package dev.nightblock;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;

/**
 * The guardians' realm's sky (0.141.0, client only): forever the last of the light, the sun just gone under, a red
 * smear low on the horizon and the first stars out, and a rusty haze in the distance. No clouds, no rain.
 */
final class GuardianSky extends DimensionSpecialEffects {
    static final ResourceLocation ID = new ResourceLocation(Nightblock.MODID, "guardians");

    private GuardianSky() {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    static void register(RegisterDimensionSpecialEffectsEvent e) {
        e.register(ID, new GuardianSky());
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        // A rusty haze where the sun went down, not the overworld's blue.
        return new Vec3(0.30, 0.14, 0.11);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return new float[]{0.55F, 0.08F, 0.05F, 0.55F};
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, net.minecraft.client.renderer.LightTexture light, double x, double y, double z) {
        return true;
    }
}
