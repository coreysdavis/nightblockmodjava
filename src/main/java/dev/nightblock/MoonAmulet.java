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
 * close to dawn that it would do nothing, spends nothing. Used during a night (0.105.0) it makes it a blood moon, and
 * under a blood moon it calls the Coil to where its user stands (Devour.summon). See Game.raiseMoon, and settings.json nightfall.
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
        // Long enough that a second click by mistake does not turn the moon red.
        p.getCooldowns().addCooldown(this, 160);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void appendHoverText(ItemStack st, @javax.annotation.Nullable Level level, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        String[] says = {"By day: brings the night.", "At night: a blood moon.", "Under a blood moon: calls the Coil to", "the ground you stand on."};
        for (int i = 0; i < says.length; i++)
            lines.add(net.minecraft.network.chat.Component.literal(says[i]).withStyle(i == 0 ? net.minecraft.ChatFormatting.LIGHT_PURPLE : net.minecraft.ChatFormatting.RED));
    }

    @Override
    public boolean isFoil(ItemStack st) {
        return true;
    }
}
