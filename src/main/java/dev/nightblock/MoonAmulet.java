package dev.nightblock;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A Moon Amulet: bought from some of the island peddlers, stacks to 16, and used (right-click) it brings the night
 * at once, in place of everyone agreeing to it. One is spent each time; using it when night is already here, or so
 * close to dawn that it would do nothing, spends nothing. See Game.raiseMoon, and settings.json nightfall.
 */
public final class MoonAmulet extends Item {
    MoonAmulet(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer p)) return InteractionResultHolder.success(st);
        if (!Game.raiseMoon(p)) return InteractionResultHolder.fail(st);
        if (!p.getAbilities().instabuild) st.shrink(1);
        p.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public boolean isFoil(ItemStack st) {
        return true;
    }
}
