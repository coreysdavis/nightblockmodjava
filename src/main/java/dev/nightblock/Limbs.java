package dev.nightblock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Dismemberment (0.154.0): where a night monster is hit matters. Every hit wears on the limb it lands on, by its share
 * of the monster's health; worn through, the limb comes off and the fight changes. No damage number is touched.
 * <ul>
 * <li>A leg: it falls and crawls on, low and slow, and bleeds out (limbBleedSeconds).
 * <li>An arm: weaker blows, and what that hand held is gone.
 * <li>The head: it drops - but now and then (limbHeadlessChance) one stays up, blind, and strikes at whatever it
 * walks into, its own kind too, until it bleeds out.
 * </ul>
 * Shotguns and the knife's heavy swing take limbs off easily; armour keeps the limbs under it on. Which monsters:
 * limbMobs. An archer without both arms cannot draw a bow: it throws itself at you and bites. A Rotgut leaks acid where it
 * is torn, a Brute's plates have to go first, and a Bomber that bleeds out goes off (0.165.0). LimbsClient draws it: the missing parts, the crawl, the limb flying off.
 */
public final class Limbs {
    private Limbs() {}

    static final int ARM_R = 1, ARM_L = 2, LEG_R = 4, LEG_L = 8, HEAD = 16, ARMS = 3, LEGS = 12;
    private static final String MASK = "nb_limbs", END = "nb_limbs_end", BY = "nb_limbs_by", WEAR = "nb_limb_wear";
    private static final String LEAK = "nb_leak_at";
    private static final UUID SLOW = UUID.fromString("5b5e8e0e-3f43-4c4f-9a80-6d1d1ce0a154"), WEAK = UUID.fromString("5b5e8e0e-3f43-4c4f-9a80-6d1d1ce0a155");

    /** Where the blow about to land will land. */
    private record Aim(int limb, double weight, Vec3 dir, long at) {}

    private static final Map<Mob, Aim> aims = new WeakHashMap<>();
    private static final Set<Mob> bleeding = Collections.newSetFromMap(new WeakHashMap<>());
    /** How much each gun wears on a limb, by its id. */
    private static final Map<String, Double> guns = new HashMap<>();
    /** The client's copy, by entity (LimbsClient fills it). */
    static final Map<Entity, Integer> SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    static final List<String> NAMES = List.of("right_arm", "left_arm", "right_leg", "left_leg", "head");

    static int named(String name) {
        int i = NAMES.indexOf(name);
        return i < 0 ? 0 : 1 << i;
    }

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class, Limbs::damaged);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, LivingDeathEvent.class, Limbs::died);
        MinecraftForge.EVENT_BUS.addListener(Limbs::size);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof Mob m && mask(m) != 0) Net.limbsTo(p, m, mask(m));
        });
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m && mask(m) != 0) {
                m.refreshDimensions();
                if (m.getPersistentData().contains(END)) bleeding.add(m);
                if ((mask(m) & HEAD) != 0) blind(m);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.LevelTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel l) tick(l);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            aims.clear();
            bleeding.clear();
        });
        if (!ModList.get().isLoaded("tacz")) return;
        try {
            listen();
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: this TaCZ does not tell where a bullet hits; only the knife and blasts take limbs off", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void listen() throws ReflectiveOperationException {
        Class<Event> c = (Class<Event>) Class.forName("com.tacz.guns.api.event.common.EntityHurtByGunEvent$Pre");
        Method ammo = c.getMethod("getBullet"), hurt = c.getMethod("getHurtEntity"), by = c.getMethod("getAttacker"), side = c.getMethod("getLogicalSide"),
                gun = c.getMethod("getGunId"), head = c.getMethod("isHeadShot");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, c, e -> {
            try {
                if (side.invoke(e) != LogicalSide.SERVER || !(by.invoke(e) instanceof ServerPlayer) || !(hurt.invoke(e) instanceof Mob m) || !loses(m)
                        || !(ammo.invoke(e) instanceof Projectile b)) return;
                Vec3 dir = b.getDeltaMovement().normalize();
                int limb = (boolean) head.invoke(e) ? HEAD : limbAt(m, b.position(), dir);
                aims.put(m, new Aim(limb, gunWeight((ResourceLocation) gun.invoke(e)), dir, m.level().getGameTime()));
            } catch (ReflectiveOperationException ignored) { }
        });
    }

    /** Pellets tear, and a sniper's round takes what it hits; small rounds need a second in the same place. */
    private static double gunWeight(ResourceLocation id) {
        if (id == null) return 1;
        return guns.computeIfAbsent(id.toString(), k -> {
            try {
                Object o = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class).invoke(null, id);
                if (o instanceof Optional<?> i && i.isPresent()) return switch (String.valueOf(i.get().getClass().getMethod("getType").invoke(i.get()))) {
                    case "shotgun" -> 2.2;
                    case "sniper" -> 1.6;
                    case "pistol", "smg" -> 0.7;
                    default -> 1.0;
                };
            } catch (ReflectiveOperationException | LinkageError ignored) { }
            return 1.0;
        });
    }

    /** The knife is about to hit this one. */
    static void knife(ServerPlayer p, LivingEntity t, boolean heavy) {
        if (t instanceof Mob m && loses(m)) aims.put(m, new Aim(limbAt(m, p.getEyePosition(), p.getLookAngle()), heavy ? 2.5 : 0.8, p.getLookAngle(), m.level().getGameTime()));
    }

    // ------------------------------------------------------------------ what is where

    static int mask(Entity e) {
        if (e.level() != null && e.level().isClientSide) return SEEN.getOrDefault(e, 0);
        return e instanceof Mob ? e.getPersistentData().getInt(MASK) : 0;
    }

    /** On the ground, or walking blind: it dies by itself, and the night's housekeeping leaves it be. */
    static boolean spent(Mob m) {
        return (mask(m) & (LEGS | HEAD)) != 0;
    }

    static boolean headless(Mob m) {
        return (mask(m) & HEAD) != 0;
    }

    /** How big it is beside a plain zombie. */
    static float build(LivingEntity m) {
        return Math.max(0.9F, Math.min(1.4F, m.getType().getHeight() / 1.95F));
    }

    /** All bones: no meat and no blood on it. */
    static boolean bony(Entity m) {
        return m instanceof AbstractSkeleton;
    }

    static boolean rotgut(Entity m) {
        return m.getType() == ModMobs.ROTGUT.get();
    }

    /** One of the monsters that come apart, and dismemberment is on. */
    static boolean loses(Mob m) {
        NbConfig.Settings s = NbConfig.settings;
        CompoundTag d = m.getPersistentData();
        if (m.level().isClientSide || "off".equalsIgnoreCase(s.gore) || !d.getBoolean(Game.WAVE) || d.getBoolean(Game.BOSS) || s.limbMobs == null) return false;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
        return id != null && s.limbMobs.contains(id.toString());
    }

    /** The limb a line through the monster meets; 0 for the trunk. */
    static int limbAt(Mob m, Vec3 from, Vec3 dir) {
        AABB box = m.getBoundingBox().inflate(0.15);
        Vec3 in = box.contains(from) ? from : box.clip(from, from.add(dir.scale(80))).orElse(null);
        Vec3 mid = m.position();
        double flat = dir.x * dir.x + dir.z * dir.z;
        // Where the line passes nearest to its spine, no nearer than where it goes in.
        double t = flat < 1.0E-6 ? 0 : Math.max(0, ((mid.x - from.x) * dir.x + (mid.z - from.z) * dir.z) / flat);
        Vec3 near = from.add(dir.scale(t));
        if (in == null) in = near;
        float yaw = m.yBodyRot * RAD;
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), front = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        // From the side, the near arm is in the way of everything behind it.
        boolean flank = Math.abs(dir.dot(right)) > 0.75 * Math.sqrt(Math.max(flat, 1.0E-6));
        double side = (flank ? in : near).subtract(mid).dot(right);
        int mask = mask(m);
        int arm = side > 0 ? ARM_R : ARM_L, leg = side > 0 ? LEG_R : LEG_L;
        if ((mask & LEGS) != 0) {
            // Lying down, head to the front.
            double along = in.subtract(mid).dot(front);
            if (near.y - m.getY() > m.getBbHeight() * 0.85 && along > 0.1) return left(mask, HEAD);
            if (along < -0.2) return left(mask, leg);
            return Math.abs(side) > 0.2 ? left(mask, arm) : 0;
        }
        double h = ((near.y + in.y) / 2 - m.getY()) / m.getBbHeight();
        if (h > 0.78) return left(mask, HEAD);
        if (h < 0.40) return left(mask, leg);
        return Math.abs(side) > 0.17 * m.getScale() * build(m) ? left(mask, arm) : 0;
    }

    private static final float RAD = (float) (Math.PI / 180.0);

    private static int left(int mask, int limb) {
        return (mask & limb) == 0 ? limb : 0;
    }

    /** Metal, mail or leather over it: that limb stays on. */
    private static boolean covered(Mob m, int limb) {
        if (m instanceof ModMobs.SpecialZombie z && z.isPlated()) return true;
        EquipmentSlot slot = limb == HEAD ? EquipmentSlot.HEAD : (limb & ARMS) != 0 ? EquipmentSlot.CHEST : EquipmentSlot.LEGS;
        return m.getItemBySlot(slot).getItem() instanceof ArmorItem
                || (limb & LEGS) != 0 && m.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem;
    }

    // ------------------------------------------------------------------ the blow

    private static void damaged(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.level().isClientSide || !(e.getSource().getEntity() instanceof ServerPlayer p) || !loses(m)) return;
        if (rotgut(m) && e.getAmount() >= m.getMaxHealth() * 0.08F) leak(m, 0.8, 30);
        Aim a = aims.get(m);
        if (a == null || a.at != m.level().getGameTime()) return;
        float amount = e.getAmount();
        int limb = left(mask(m), a.limb);
        if (limb == 0 || amount <= 0 || covered(m, limb)) return;
        NbConfig.Settings s = NbConfig.settings;
        boolean lethal = amount >= m.getHealth() + m.getAbsorptionAmount();
        double share = amount * a.weight / Math.max(1.0F, m.getMaxHealth());
        if (limb == HEAD) {
            // A head only comes off with the blow that kills.
            if (!lethal || share < 0.12) return;
            boolean stays = amount < m.getMaxHealth() * 5 && (mask(m) & LEGS) == 0 && m.getRandom().nextDouble() < s.limbHeadlessChance;
            if (stays) {
                e.setAmount(0);
                m.setHealth(Math.max(m.getHealth(), m.getMaxHealth() * 0.3F));
            }
            sever(m, HEAD, a.dir, stays ? p : null);
            return;
        }
        CompoundTag wear = m.getPersistentData().getCompound(WEAR);
        String key = Integer.toString(limb);
        double worn = wear.getDouble(key) + share;
        wear.putDouble(key, worn);
        m.getPersistentData().put(WEAR, wear);
        double tough = (limb & ARMS) != 0 ? s.limbArmShare : s.limbLegShare;
        if (worn >= (lethal ? tough * 0.6 : tough)) sever(m, limb, a.dir, lethal ? null : p);
    }

    /** A blast takes a limb or two with the life. */
    private static void died(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof Mob m) || m.level().isClientSide || !loses(m) || !e.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        List<Integer> l = new ArrayList<>(List.of(ARM_R, ARM_L, LEG_R, LEG_L, HEAD));
        l.removeIf(x -> (mask(m) & x) != 0 || covered(m, x));
        Collections.shuffle(l);
        Vec3 from = e.getSource().getSourcePosition();
        Vec3 dir = from == null ? new Vec3(0, 1, 0) : m.position().add(0, 1, 0).subtract(from).normalize();
        for (int i = 0; i < Math.min(l.size(), 1 + m.getRandom().nextInt(3)); i++) sever(m, l.get(i), dir, null);
    }

    /** Off it comes. by: who did it, or null when the monster is dying of it anyway and nothing is left to change. */
    static void sever(Mob m, int limb, Vec3 dir, ServerPlayer by) {
        if (!(m.level() instanceof ServerLevel level) || (mask(m) & limb) != 0) return;
        CompoundTag d = m.getPersistentData();
        int mask = mask(m) | limb;
        d.putInt(MASK, mask);
        Net.limbs(m, mask, limb, dir);
        level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, (bony(m) ? 0.9F : 0.6F) + m.getRandom().nextFloat() * 0.15F);
        if (!bony(m)) level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 0.8F, 0.6F);
        if (limb == ARM_R) m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (limb == ARM_L) m.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        if (limb == HEAD) m.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (rotgut(m)) leak(m, 1.5, 0);
        if (by == null) return;
        NbConfig.Settings s = NbConfig.settings;
        if ((limb & ARMS) != 0) {
            if (m instanceof AbstractSkeleton) {
                // It takes two arms to draw a bow. Without one it has only its teeth, and it comes running to use them
                // (the game gives a skeleton with empty hands a run of its own): as hard a bite as a zombie's blow.
                if (m.getMainHandItem().getItem() instanceof ProjectileWeaponItem) m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                if (m.getMainHandItem().isEmpty()) {
                    modify(m, Attributes.ATTACK_DAMAGE, WEAK, 0.5);
                    if ((mask & LEGS) == 0) modify(m, Attributes.MOVEMENT_SPEED, SLOW, -0.13);     // fast, but a sprint gets away from it
                    return;
                }
            }
            modify(m, Attributes.ATTACK_DAMAGE, WEAK, -Math.min(0.95, s.limbArmWeakens * Integer.bitCount(mask & ARMS)));
            return;
        }
        d.putUUID(BY, by.getUUID());
        if (!d.contains(END)) d.putLong(END, level.getGameTime() + Math.max(1, s.limbBleedSeconds) * 20L);
        bleeding.add(m);
        if ((limb & LEGS) != 0) {
            modify(m, Attributes.MOVEMENT_SPEED, SLOW, -Math.max(0, Math.min(0.9, s.limbCrawlSlow)));
            // The rest of this shot's pellets still find it standing.
            WonderMore.after(level, 1, () -> {
                if (m.isAlive()) m.refreshDimensions();
            });
        } else blind(m);
    }

    private static void modify(Mob m, Attribute what, UUID id, double by) {
        AttributeInstance a = m.getAttribute(what);
        if (a == null) return;
        a.removeModifier(id);
        a.addPermanentModifier(new AttributeModifier(id, "Nightblock limbs", by, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void size(EntityEvent.Size e) {
        // Fired from an entity's own constructor too, before it has anything of ours.
        if (!(e.getEntity() instanceof Mob m) || m.tickCount == 0 && !m.isAddedToWorld() || (mask(m) & LEGS) == 0) return;
        float k = (m.isBaby() ? 0.5F : 1.0F) * build(m);
        e.setNewSize(EntityDimensions.scalable(0.9F * k, 0.65F * k));
        e.setNewEyeHeight(0.8F * k);       // TaCZ counts a quarter block either side of the eyes as the head: the top of it
    }

    // ------------------------------------------------------------------ afterwards

    /** It sees nobody now: no one to go for, only what it bumps into. */
    private static void blind(Mob m) {
        m.targetSelector.removeAllGoals(g -> true);
        m.goalSelector.removeAllGoals(g -> true);
        m.setTarget(null);
        m.setAggressive(true);
        m.getNavigation().stop();
    }

    private static void tick(ServerLevel level) {
        if (bleeding.isEmpty()) return;
        long now = level.getGameTime();
        for (Mob m : new ArrayList<>(bleeding)) {
            if (m.level() != level) continue;
            if (!m.isAlive() || m.isRemoved()) {
                bleeding.remove(m);
                continue;
            }
            CompoundTag d = m.getPersistentData();
            if (now >= d.getLong(END)) {
                bleeding.remove(m);
                // Whoever took the limb is paid for it.
                ServerPlayer p = d.hasUUID(BY) ? level.getServer().getPlayerList().getPlayer(d.getUUID(BY)) : null;
                if (p != null) {
                    m.setLastHurtByPlayer(p);
                    Wares.bounty(p);
                }
                m.invulnerableTime = 0;
                m.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                continue;
            }
            if (headless(m)) grope(level, m, now);
            if (rotgut(m)) leak(m, 0.9, 25);                // it drags a trail of it behind it
        }
    }

    /** What is in a Rotgut runs out of it: a small pool of acid where it is, no oftener than every so many ticks. */
    private static void leak(Mob m, double radius, int every) {
        CompoundTag d = m.getPersistentData();
        long now = m.level().getGameTime(), last = d.getLong(LEAK);
        double wide = radius * NbConfig.settings.rotgutLeak;
        if (wide <= 0 || last > 0 && now >= last && now - last < every || !(m.level() instanceof ServerLevel level)) return;
        d.putLong(LEAK, now);
        Goo.leak(level, m.position(), wide);
    }

    private static void grope(ServerLevel level, Mob m, long now) {
        if (m.getTarget() != null) m.setTarget(null);
        if (m instanceof PathfinderMob pm && now % 15 == m.getId() % 15 && (m.getNavigation().isDone() || m.getRandom().nextInt(3) == 0)) {
            Vec3 to = DefaultRandomPos.getPos(pm, 7, 3);
            if (to != null) m.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
        }
        if (now % 20 != m.getId() % 20) return;
        LivingEntity hit = level.getNearestEntity(level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(0.8, 0.2, 0.8),
                        x -> x != m && x.isAlive() && (x.getPersistentData().getBoolean(Game.WAVE) || x instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator())),
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), m, m.getX(), m.getY(), m.getZ());
        if (hit == null) return;
        m.getLookControl().setLookAt(hit);
        m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        m.doHurtTarget(hit);
    }
}
