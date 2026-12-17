package dev.nightblock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Nightblock's own monsters. Each is a vanilla mob underneath (zombie, wolf, spider) with its own entity id so it can
 * have its own model and skin; what it does at night still comes from its "ability" in mobs.json (see Specials).
 */
public final class ModMobs {
    private ModMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Nightblock.MODID);
    private static final List<RegistryObject<Item>> EGGS = new ArrayList<>();

    public static final RegistryObject<EntityType<SpecialZombie>> BOMBER = zombie("bomber", 0.6F, 1.95F, 0xB02C24, 0xDECA7C);
    public static final RegistryObject<EntityType<SpecialZombie>> ROTGUT = zombie("rotgut", 0.7F, 1.95F, 0x76A848, 0xE2D65C);
    public static final RegistryObject<EntityType<SpecialZombie>> WAILER = zombie("wailer", 0.6F, 2.15F, 0xC4C8CC, 0x1C1A22);
    public static final RegistryObject<EntityType<SpecialZombie>> BRUTE = zombie("brute", 0.75F, 2.4F, 0x56684A, 0x7A7E84);
    public static final RegistryObject<EntityType<SpecialZombie>> GRAVECALLER = zombie("gravecaller", 0.6F, 1.95F, 0x482864, 0xD4AC40);
    public static final RegistryObject<EntityType<SpecialZombie>> RISEN = zombie("risen", 0.6F, 1.85F, 0x96C4BE, 0x608080);
    public static final RegistryObject<EntityType<NightHound>> NIGHT_HOUND = ENTITIES.register("night_hound",
            () -> EntityType.Builder.<NightHound>of(NightHound::new, MobCategory.MONSTER).sized(0.75F, 1.0F).clientTrackingRange(10).build("nightblock:night_hound"));
    public static final RegistryObject<EntityType<Leaper>> LEAPER = ENTITIES.register("leaper",
            () -> EntityType.Builder.<Leaper>of(Leaper::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8).build("nightblock:leaper"));

    static {
        egg("night_hound", NIGHT_HOUND, 0x28262C, 0xCE541E);
        egg("leaper", LEAPER, 0xCEC4AA, 0x8C1E1E);
    }

    private static RegistryObject<EntityType<SpecialZombie>> zombie(String name, float w, float h, int eggA, int eggB) {
        RegistryObject<EntityType<SpecialZombie>> type = ENTITIES.register(name,
                () -> EntityType.Builder.<SpecialZombie>of(SpecialZombie::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(8).build("nightblock:" + name));
        egg(name, type, eggA, eggB);
        return type;
    }

    private static void egg(String name, RegistryObject<? extends EntityType<? extends Mob>> type, int a, int b) {
        EGGS.add(ModContent.ITEMS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, a, b, new Item.Properties())));
    }

    static void attributes(EntityAttributeCreationEvent e) {
        for (RegistryObject<EntityType<SpecialZombie>> z : List.of(BOMBER, ROTGUT, WAILER, BRUTE, GRAVECALLER, RISEN)) {
            e.put(z.get(), Zombie.createAttributes().build());
        }
        e.put(NIGHT_HOUND.get(), Wolf.createAttributes().build());
        e.put(LEAPER.get(), Spider.createAttributes().build());
    }

    static void creativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            for (RegistryObject<Item> egg : EGGS) e.accept(egg);
        }
    }

    /** A zombie that keeps its hands empty, ignores daylight and water, and can wear plates that the client draws. */
    public static class SpecialZombie extends Zombie {
        private static final EntityDataAccessor<Boolean> PLATED = SynchedEntityData.defineId(SpecialZombie.class, EntityDataSerializers.BOOLEAN);

        public SpecialZombie(EntityType<? extends Zombie> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            this.entityData.define(PLATED, false);
        }

        public boolean isPlated() {
            return this.entityData.get(PLATED);
        }

        public void setPlated(boolean plated) {
            this.entityData.set(PLATED, plated);
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putBoolean("NbPlated", isPlated());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            setPlated(tag.getBoolean("NbPlated"));
        }

        @Override
        protected boolean isSunSensitive() {
            return false;
        }

        @Override
        protected boolean convertsInWater() {
            return false;
        }

        @Override
        protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        }

        @Override
        public float getVoicePitch() {
            EntityType<?> t = getType();
            float base = t == BRUTE.get() ? 0.6F : t == WAILER.get() ? 1.5F : t == RISEN.get() ? 0.8F : t == GRAVECALLER.get() ? 0.7F : 1.0F;
            return base + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }

    /** A wolf that was never anyone's pet: hostile to players, cannot be tamed, fed or bred. */
    public static class NightHound extends Wolf implements Enemy {
        public NightHound(EntityType<? extends Wolf> type, Level level) {
            super(type, level);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        @Override
        public InteractionResult mobInteract(Player player, InteractionHand hand) {
            return InteractionResult.PASS;
        }

        @Override
        public boolean isFood(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canMate(Animal other) {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double distance) {
            return false;
        }

        @Override
        public float getVoicePitch() {
            return 0.7F + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
        }
    }

    /** A spider that never arrives with a rider. */
    public static class Leaper extends Spider {
        public Leaper(EntityType<? extends Spider> type, Level level) {
            super(type, level);
        }

        @Nullable
        @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                            @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
            SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data, tag);
            for (Entity rider : new ArrayList<>(getPassengers())) {
                rider.stopRiding();
                rider.discard();
            }
            return out;
        }
    }
}
