package dev.nightblock.mixin.tacz;

import dev.nightblock.Quickhands;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Quickhands (0.190.0): most magazine guns' reload sound is one clip, played when the reload starts and not keyed to
 * the animation. For our own reload it plays at the gun's Quickhands speed as pitch (Minecraft stops at 2), which is also that
 * much faster, so the magazine's click comes as the hands seat it. Other players' reloads sound as usual here: their
 * perks are not sent to us.
 */
@Mixin(targets = "com.tacz.guns.client.sound.SoundPlayManager", remap = false)
public abstract class ReloadSoundMixin {
    @ModifyArg(method = "playReloadSound", remap = false, index = 3, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/tacz/guns/client/sound/SoundPlayManager;playClientSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/resources/ResourceLocation;FFI)Lcom/tacz/guns/client/sound/GunSoundInstance;"))
    private static float nightblock$quickhands(Entity entity, ResourceLocation name, float volume, float pitch, int distance) {
        if (entity != Minecraft.getInstance().player || !(entity instanceof net.minecraft.world.entity.LivingEntity le)) return pitch;
        float k = Quickhands.clientSpeed(le.getMainHandItem());
        if (k == 1F) return pitch;
        return Math.min(2F, pitch * k);
    }
}
