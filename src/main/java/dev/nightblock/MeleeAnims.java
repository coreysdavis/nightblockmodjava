package dev.nightblock;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The knife's moves on the player's body, seen by everyone (and by yourself in third person), with PlayerAnimator
 * (0.54.0). The keyframes are in assets/nightblock/player_animation/knife.json.
 *
 * Two layers: the guard underneath (held while a player blocks with the knife, which every client can see from the
 * synced use-item state) and the moves on top (light slashes, the heavy wind-up and sweep, the shove), which the
 * server sends to everyone who can see the player. In first person nothing changes: MeleeClient draws the knife.
 */
public final class MeleeAnims {
    private MeleeAnims() {}

    static final ResourceLocation MOVES = new ResourceLocation(Nightblock.MODID, "knife_moves");
    static final ResourceLocation GUARD = new ResourceLocation(Nightblock.MODID, "knife_guard");

    /** What the server sends: which move a player just made. */
    static final int LIGHT_RIGHT = 0, LIGHT_LEFT = 1, CHARGE = 2, HEAVY = 3, SHOVE = 4, STOP = 5;
    private static final String[] NAMES = {"knife_light_r", "knife_light_l", "knife_charge", "knife_heavy", "knife_shove"};

    static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(GUARD, 41, p -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(MOVES, 42, p -> new ModifierLayer<>());
        MinecraftForge.EVENT_BUS.register(MeleeAnims.class);
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> layer(AbstractClientPlayer p, ResourceLocation id) {
        IAnimation a = PlayerAnimationAccess.getPlayerAssociatedData(p).get(id);
        return a instanceof ModifierLayer<?> m ? (ModifierLayer<IAnimation>) m : null;
    }

    private static KeyframeAnimation anim(String name) {
        return PlayerAnimationRegistry.getAnimation(new ResourceLocation(Nightblock.MODID, name));
    }

    /** From the server: the player with this entity id made a move. */
    static void play(int entityId, int move) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        if (!(e instanceof AbstractClientPlayer p)) return;
        ModifierLayer<IAnimation> layer = layer(p, MOVES);
        if (layer == null) return;
        if (move == STOP) {
            if (layer.isActive()) layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            return;
        }
        if (move < 0 || move >= NAMES.length) return;
        KeyframeAnimation a = anim(NAMES[move]);
        if (a == null) return;
        // The heavy goes straight on from the wind-up; everything else blends in over a couple of ticks.
        SWIPING.put(p, move == LIGHT_LEFT || move == LIGHT_RIGHT);
        int fade = move == HEAVY ? 1 : 2;
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fade, Ease.INOUTSINE), new KeyframeAnimationPlayer(a));
    }

    private static final java.util.Map<Player, Boolean> SWIPING = new java.util.WeakHashMap<>();
    private static final java.util.Map<Player, Boolean> GUARDING = new java.util.WeakHashMap<>();

    /** The guard: on while a player is blocking with the knife, for every player this client can see. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        for (Player pl : mc.level.players()) {
            if (!(pl instanceof AbstractClientPlayer p)) continue;
            ModifierLayer<IAnimation> layer = layer(p, GUARD);
            if (layer == null) continue;
            boolean guarding = p.isUsingItem() && p.getUseItem().getItem() instanceof Melee.Knife;
            boolean shown = GUARDING.containsKey(p);
            if (guarding && !shown) {
                KeyframeAnimation a = anim("knife_guard");
                if (a != null) layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), new KeyframeAnimationPlayer(a));
                GUARDING.put(p, Boolean.TRUE);
            } else if (!guarding && shown) {
                GUARDING.remove(p);
                layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
            }
            // Put the knife away (or pick up a gun) mid-wind-up and the wind-up stops: TaCZ animates the arms then.
            // The swipe on V (0.98.0) is made with anything in hand, so that one is left to finish.
            if (!(p.getMainHandItem().getItem() instanceof Melee.Knife) && !SWIPING.getOrDefault(p, false)) {
                ModifierLayer<IAnimation> moves = layer(p, MOVES);
                if (moves != null && moves.isActive()) moves.setAnimation(null);
            }
        }
    }
}
