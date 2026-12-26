package dev.nightblock;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.RegistryObject;

import java.util.UUID;

/**
 * The moon's own things (0.140.0): two cheap blocks, Moon Rock and Regolith, that break into Moon Dust (kept for
 * amulets and the like later), and the moon's low gravity. Textures painted by tools/make_moon.py.
 */
final class Moon {
    private Moon() {}

    static RegistryObject<Block> ROCK, REGOLITH;
    static RegistryObject<Item> DUST;
    static final UUID LOW_GRAVITY = UUID.fromString("6b1d3c1e-4f0a-4b8e-9a51-6d3f2c7e9a10");

    static void register() {
        ROCK = block("moon_rock", BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F, 3.0F).sound(SoundType.TUFF));
        REGOLITH = block("moon_regolith", BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.5F).sound(SoundType.SAND));
        DUST = ModContent.ITEMS.register("moon_dust", () -> new Item(new Item.Properties()));
    }

    private static RegistryObject<Block> block(String name, BlockBehaviour.Properties props) {
        RegistryObject<Block> r = ModContent.BLOCKS.register(name, () -> new Block(props));
        ModContent.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties()));
        return r;
    }

    /** On the moon everything weighs less: jumps go higher, falls are slow. */
    static void lighten(LivingEntity e, boolean on) {
        AttributeInstance g = e.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (g == null) return;
        boolean has = g.getModifier(LOW_GRAVITY) != null;
        if (on && !has) g.addTransientModifier(new AttributeModifier(LOW_GRAVITY, "Nightblock moon gravity",
                -Math.max(0.0, Math.min(0.9, NbConfig.settings.moonGravityLoss)), AttributeModifier.Operation.MULTIPLY_TOTAL));
        else if (!on && has) g.removeModifier(LOW_GRAVITY);
    }
}
