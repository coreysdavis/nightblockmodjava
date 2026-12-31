package dev.nightblock;

import dev.nightblock.Looks.Look;
import dev.nightblock.Looks.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client: what makes an outfit more than paint (0.188.0). Each has one small thing of its own that it keeps doing (the
 * Butcher's cleaver drips, the Hazmat mask hisses and fogs, the Hanged's rope creaks when you stand still), and it
 * answers a moment or two of the night: nightfall, a boss or a pack coming out, a kill close by, a fall, or running low
 * on health. An answer is a sound, a puff of something, and a "stir": for a few seconds what glows in the outfit flares
 * and the pieces made for that moment show (OutfitsClient's "stir" condition).
 * All of it is seen and heard on each computer from what that computer already knows, so it needs no packets, and none
 * of it tells anybody more than they could see for themselves: the motion tracker does not track anything.
 */
public final class OutfitLife {
    private OutfitLife() {}

    enum Moment { NIGHT, HORDE, DAWN, KILL, LOW, FALL }

    private static final class State {
        float stir, stirBefore;
        int phase = Integer.MIN_VALUE;
        boolean low, falling;
        int still, quiet, hurt;
        /** How much of the night is on the outfit, 0 to 1 (only for those who turned wear on); forced: the dev driver's. */
        float wear;
        boolean forced;
    }

    // How fast wear comes: a little with every minute of the night (twice as fast with a boss or a pack out), more
    // with every hurt and every kill close by. Gone at dawn. About a minute of night for the first spatters, the worst
    // only late in a long night or a bad fight.
    private static final float WEAR_TICK = 0.00008F, WEAR_HURT = 0.04F, WEAR_KILL = 0.02F;

    /** Which of the outfit's worn paints to draw: 0 clean, 1 to 3. */
    static int wearStage(AbstractClientPlayer p) {
        State s = STATES.get(p);
        if (s == null || !(s.forced || LooksClient.wears(p))) return 0;
        return s.wear < 0.12F ? 0 : s.wear < 0.4F ? 1 : s.wear < 0.75F ? 2 : 3;
    }

    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    /** How stirred an outfit is now, 0 to 1, smooth between ticks. */
    static float stir(AbstractClientPlayer p, float part) {
        State s = STATES.get(p);
        return s == null ? 0 : Mth.lerp(part, s.stirBefore, s.stir);
    }

    static boolean low(LivingEntity p) {
        return p.isAlive() && p.getHealth() <= p.getMaxHealth() * 0.3F;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        ClientLevel level = mc.level;
        int phase = Gloom.phase();
        for (AbstractClientPlayer p : level.players()) {
            Look l = LooksClient.worn(p, Slot.OUTFIT);
            State s = STATES.computeIfAbsent(p, k -> new State());
            s.stirBefore = s.stir;
            s.stir = Math.max(0, s.stir - 0.012F);
            if (l == null || p.isInvisible() || p.isSpectator()) {
                s.phase = phase;
                continue;
            }
            At at = new At(mc, level, p, s, l);
            if (s.phase != Integer.MIN_VALUE && phase >= 0 && s.phase >= 0 && phase != s.phase) {
                if (s.phase == 0 && phase >= 1) react(at, Moment.NIGHT, null);
                if (s.phase < 2 && phase >= 2) react(at, Moment.HORDE, null);
                if (s.phase >= 1 && phase == 0) react(at, Moment.DAWN, null);
            }
            s.phase = phase;
            // Wear: the night, the hurts, the kills (below); dawn takes it all away.
            if (phase >= 1) s.wear += WEAR_TICK * (phase >= 2 ? 2 : 1);
            if (p.hurtTime > 0 && s.hurt == 0) s.wear += WEAR_HURT;
            s.hurt = p.hurtTime;
            if (phase == 0 && !s.forced) s.wear = 0;
            s.wear = Math.min(s.wear, 1);
            boolean low = low(p);
            if (low && !s.low) react(at, Moment.LOW, null);
            s.low = low;
            boolean falling = p.fallDistance > 3 && !p.onGround() && !p.isFallFlying();
            if (falling && !s.falling) react(at, Moment.FALL, null);
            s.falling = falling;
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
            s.still = dx * dx + dz * dz < 1e-5 ? s.still + 1 : 0;
            if (s.quiet > 0) s.quiet--;
            idle(at);
        }
        // A kill close by: whatever of the dark has just started to die, for the player nearest it.
        for (Entity en : level.entitiesForRendering()) {
            if (!(en instanceof LivingEntity d) || !(en instanceof Enemy) || d.deathTime != 1) continue;
            AbstractClientPlayer near = null;
            double best = 12 * 12;
            for (AbstractClientPlayer p : level.players()) {
                double dd = p.distanceToSqr(d);
                if (dd < best) {
                    best = dd;
                    near = p;
                }
            }
            Look l = near == null ? null : LooksClient.worn(near, Slot.OUTFIT);
            if (near != null) {
                State ns = STATES.get(near);
                if (ns != null) ns.wear = Math.min(1, ns.wear + WEAR_KILL);
            }
            if (l != null && !near.isInvisible() && !near.isSpectator()) react(new At(mc, level, near, STATES.computeIfAbsent(near, k -> new State()), l), Moment.KILL, d.position().add(0, d.getBbHeight() * 0.6, 0));
        }
    }

    /** For the dev driver: my own outfit answers a moment now. */
    public static void test(String moment) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        Look l = LooksClient.worn(mc.player, Slot.OUTFIT);
        if (l == null) return;
        if (moment.startsWith("wear")) {
            // "wear 0.5": my outfit that worn, whatever the hour and my own choice; "wear off": back to the night's.
            State s = STATES.computeIfAbsent(mc.player, k -> new State());
            String v = moment.substring(4).trim();
            s.forced = !v.equals("off");
            s.wear = s.forced ? Float.parseFloat(v) : 0;
            return;
        }
        Moment m = Moment.valueOf(moment.trim().toUpperCase());
        react(new At(mc, mc.level, mc.player, STATES.computeIfAbsent(mc.player, k -> new State()), l), m, mc.player.position().add(mc.player.getLookAngle().scale(2)).add(0, 1, 0));
    }

    // ------------------------------------------------------------------ the little things each keeps doing

    private static final DustParticleOptions BREATH = new DustParticleOptions(new Vector3f(0.86F, 0.88F, 0.9F), 0.7F);
    private static final DustParticleOptions FLY = new DustParticleOptions(new Vector3f(0.06F, 0.06F, 0.05F), 0.45F);
    private static final DustParticleOptions FOG = new DustParticleOptions(new Vector3f(0.78F, 0.8F, 0.76F), 0.9F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.42F, 0.62F, 0.2F), 0.7F);
    private static final DustParticleOptions BANDAGE = new DustParticleOptions(new Vector3f(0.92F, 0.9F, 0.84F), 0.6F);
    private static final BlockParticleOption BLOOD = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.REDSTONE_BLOCK.defaultBlockState());
    private static final BlockParticleOption OIL = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.COAL_BLOCK.defaultBlockState());
    private static final BlockParticleOption SOIL = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
    private static final BlockParticleOption MUD = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
    private static final BlockParticleOption ROT = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BROWN_TERRACOTTA.defaultBlockState());
    private static final ItemParticleOption STRAW = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHEAT));
    private static final ItemParticleOption RAG = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER));

    private static void idle(At a) {
        RandomSource r = a.r;
        boolean moving = a.s.still == 0, still = a.s.still > 40, sprint = a.p.isSprinting();
        switch (a.look) {
            case GRAVEKEEPER -> {
                if (a.chance(14)) a.puff(ParticleTypes.SMOKE, 0.75, 0.2, -0.2, 1, 0.02, 0.02);
                if (moving && a.chance(10)) a.puff(SOIL, 0.1, 0, 0, 1, 0.15, 0);
            }
            case STARGAZER -> {
                if (a.chance(30)) a.puff(ParticleTypes.END_ROD, 1.2 + r.nextDouble() * 0.3, -0.1, r.nextDouble() - 0.5, 1, 0.1, 0.01);
            }
            case PUMPKIN -> {
                if (a.chance(moving ? 4 : 9)) a.puff(ParticleTypes.SMOKE, 2.05, 0, 0, 1, 0.04, 0.03);
            }
            case WEREWOLF -> {
                if ((sprint || Gloom.phase() >= 1) && a.chance(sprint ? 8 : 30)) a.face(BREATH, 1.45, 0.5, 2, 0.04);
                if (sprint) a.sound(SoundEvents.WOLF_PANT, 0.18F, 1.1F, 160);
            }
            case DRAGON -> {
                if (a.chance(60)) a.face(ParticleTypes.SMOKE, 1.5, 0.45, 2, 0.02);
            }
            case SKELETON -> {
                if (moving) a.sound(SoundEvents.SKELETON_STEP, 0.08F, 1.4F, 90);
            }
            case FAIRY -> {
                if (a.chance(moving ? 3 : 10)) a.puff(ParticleTypes.WHITE_ASH, 1.1 + r.nextDouble() * 0.5, -0.35, (r.nextDouble() - 0.5) * 1.4, 1, 0.05, -0.01);
            }
            case KNIGHT -> {
                if (moving) a.sound(SoundEvents.ARMOR_EQUIP_IRON, 0.06F, 0.8F, 120);
            }
            case BUTCHER -> {
                if (a.chance(moving ? 12 : 26)) a.puff(BLOOD, 0.55, 0.3, 0.12, 1, 0.03, 0);
            }
            case HANGED -> {
                if (still) a.sound(SoundEvents.LADDER_STEP, 0.22F, 0.5F, 160);
            }
            case DROWNED -> {
                if (a.chance(moving ? 3 : 9)) a.puff(ParticleTypes.DRIPPING_WATER, 0.45 + r.nextDouble() * 1.1, (r.nextDouble() - 0.5) * 0.3, (r.nextDouble() - 0.5) * 0.7, 1, 0, 0);
                if (still) a.sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.12F, 0.7F, 220);
            }
            case FLAYED -> {
                if (a.chance(moving ? 20 : 40)) a.puff(BLOOD, 0.6 + r.nextDouble() * 0.9, (r.nextDouble() - 0.5) * 0.3, (r.nextDouble() - 0.5) * 0.6, 1, 0, 0);
                if (still && a.chance(25)) a.puff(FLY, 1.0 + r.nextDouble() * 0.6, 0.3, (r.nextDouble() - 0.5) * 0.6, 1, 0.1, 0);
            }
            case CULTIST -> {
                if (a.chance(12)) a.puff(ParticleTypes.SMOKE, 1.15, 0.35, 0, 1, 0.02, 0.02);
                if (still) a.sound(Sfx.event("ambient_whisper"), 0.1F, 0.8F, 400);
            }
            case SCARECROW -> {
                if (moving && a.chance(8)) a.puff(STRAW, 0.7, 0, (r.nextDouble() - 0.5) * 0.8, 1, 0.05, 0);
                if (still) a.sound(SoundEvents.PARROT_FLY, 0.12F, 0.7F, 400);
            }
            case RIFLEMAN -> {
                if (moving && a.chance(6)) a.puff(MUD, 0.1, 0, 0, 1, 0.2, 0);
            }
            case RAIDER -> {
                if (a.chance(100)) a.puff(ParticleTypes.WAX_OFF, 1.15, 0.2, 0.08, 1, 0, 0);
            }
            case SAPPER -> {
                if (still) a.sound(SoundEvents.SHEEP_SHEAR, 0.08F, 1.6F, 300);
            }
            case MEDIC -> {
                if (moving && a.chance(160)) a.puff(RAG, 0.75, 0, 0.3, 1, 0.05, 0);
            }
            case RANGER -> {
                if (a.chance(sprint ? 10 : 40)) a.face(BREATH, 1.45, 0.4, 2, 0.04);
            }
            case PARATROOPER -> {
                if (moving) a.sound(SoundEvents.CHAIN_STEP, 0.06F, 1.6F, 120);
            }
            case TANKER -> {
                if (a.chance(50)) a.puff(OIL, 0.7, 0.05, r.nextBoolean() ? 0.35 : -0.35, 1, 0, 0);
            }
            case OFFICER -> {
                if (moving) a.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.06F, 0.7F, 160);
            }
            case RIOT -> {
                if (a.chance(120)) a.puff(ParticleTypes.WAX_OFF, 1.62, 0.3, 0.05, 1, 0, 0);
            }
            case HAZMAT -> {
                int every = sprint ? 30 : a.s.low ? 22 : 80;
                if (a.p.tickCount % every == 0) {
                    a.sound(SoundEvents.FIRE_EXTINGUISH, 0.05F, 1.9F, 0);
                    a.face(FOG, 1.4, 0.35, 3, 0.03);
                }
            }
            case BITTEN -> {
                if (Gloom.phase() >= 1 && a.chance(200)) a.stir(0.45F);
                if (a.s.low) a.sound(SoundEvents.WARDEN_HEARTBEAT, 0.25F, 1.1F, 26);
            }
            case GARBAGE -> {
                if (moving) a.sound(SoundEvents.CHAIN_STEP, 0.12F, 0.6F, 40);
            }
            case PARAMEDIC -> {
                if (a.chance(500)) {
                    a.sound(SoundEvents.SCULK_CLICKING, 0.15F, 1.7F, 0);
                    a.stir(0.3F);
                }
                if (a.s.low && a.p.tickCount % 20 == 0) a.sound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.15F, 2F, 0);
            }
            case MALLCOP -> {
                if (moving) a.sound(SoundEvents.CHAIN_STEP, 0.08F, 1.9F, 70);
            }
            case PREPPER -> {
                if (moving) a.sound(SoundEvents.BUCKET_FILL, 0.04F, 1.6F, 300);
            }
            case WALKER -> {
                if (a.chance(6)) a.puff(FLY, 0.9 + r.nextDouble() * 1.0, (r.nextDouble() - 0.5) * 0.8, (r.nextDouble() - 0.5) * 0.9, 1, 0.05, 0);
                a.sound(SoundEvents.ZOMBIE_AMBIENT, 0.08F, 0.8F, 600);
            }
            case FINAL_GIRL -> {
                if (sprint && a.chance(10)) a.face(BREATH, 1.45, 0.4, 1, 0.03);
                if (a.s.low) a.sound(SoundEvents.WARDEN_HEARTBEAT, 0.25F, 1.25F, 22);
            }
            case WARRANT -> {
                if (a.chance(8)) a.puff(ParticleTypes.SMALL_FLAME, 0.7, 0.45, -0.3, 1, 0, 0);
                if (a.p.tickCount % (Gloom.phase() >= 2 ? 30 : 60) == 0) a.sound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.06F, 1.5F, 0);
            }
            case CHAINSAW -> {
                if (a.chance(16)) a.puff(ParticleTypes.SMOKE, 0.55, 0.35, -0.4, 1, 0.02, 0.02);
            }
            case GHOST_RIG -> {
                if (a.chance(70)) a.puff(ParticleTypes.ELECTRIC_SPARK, 1.0, -0.4, (r.nextDouble() - 0.5) * 0.4, 1, 0.05, 0);
            }
            case HUNTER -> {
                if (a.chance(140)) a.puff(ParticleTypes.WAX_OFF, 1.15, 0.2, 0, 1, 0, 0);
            }
            case SHERIFF -> {
                if (a.chance(140)) a.puff(ParticleTypes.WAX_OFF, 1.25, 0.2, -0.12, 1, 0, 0);
            }
            case PRIEST -> {
                if (a.chance(60)) a.puff(ParticleTypes.DRIPPING_WATER, 0.7, 0.2, 0.25, 1, 0, 0);
                if (still) a.sound(SoundEvents.BOOK_PAGE_TURN, 0.15F, 0.9F, 300);
            }
            case KEEPER -> {
                if (a.chance(14)) a.puff(ParticleTypes.SMOKE, 0.95, 0.2, -0.2, 1, 0.02, 0.02);
                if (a.chance(60)) a.puff(ParticleTypes.DRIPPING_WATER, 0.5 + r.nextDouble() * 0.7, -0.1, (r.nextDouble() - 0.5) * 0.7, 1, 0, 0);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ the moments each answers

    private static void react(At a, Moment m, Vec3 kill) {
        switch (a.look) {
            case GRAVEKEEPER -> {
                if (m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.LANTERN_HIT, 0.35F, 0.7F, 0);
                } else if (m == Moment.KILL) a.puff(SOIL, 0.1, 0, 0, 8, 0.3, 0.05);
            }
            case STARGAZER -> {
                if (m == Moment.NIGHT || m == Moment.HORDE) {
                    a.stir(1);
                    a.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 0.8F, 0);
                }
            }
            case PUMPKIN -> {
                if (m == Moment.KILL) {
                    a.stir(1);
                    a.puff(ParticleTypes.SMALL_FLAME, 2.0, 0, 0, 3, 0.08, 0.04);
                    a.sound(SoundEvents.FIRE_AMBIENT, 0.35F, 1.2F, 30);
                } else if (m == Moment.LOW) {
                    a.puff(ParticleTypes.LARGE_SMOKE, 2.0, 0, 0, 2, 0.06, 0.03);
                    a.sound(SoundEvents.CANDLE_EXTINGUISH, 0.5F, 0.8F, 0);
                }
            }
            case WEREWOLF -> {
                if (m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.WOLF_HOWL, 0.3F, 0.85F, 0);
                } else if (m == Moment.KILL) {
                    a.stir(0.6F);
                    a.sound(SoundEvents.WOLF_GROWL, 0.35F, 0.8F, 50);
                }
            }
            case DRAGON -> {
                if (m == Moment.KILL) {
                    a.face(ParticleTypes.FLAME, 1.5, 0.5, 5, 0.06);
                    a.sound(SoundEvents.FIRECHARGE_USE, 0.2F, 1.5F, 30);
                } else if (m == Moment.NIGHT) a.stir(1);
            }
            case SKELETON -> {
                if (m == Moment.HORDE || m == Moment.LOW) {
                    a.stir(1);
                    a.sound(SoundEvents.SKELETON_STEP, 0.35F, 0.7F, 0);
                }
            }
            case FAIRY -> {
                if (m == Moment.NIGHT) a.stir(1);
                else if (m == Moment.KILL) a.puff(ParticleTypes.WHITE_ASH, 1.3, -0.3, 0, 12, 0.4, 0.02);
            }
            case KNIGHT -> {
                if (m == Moment.HORDE) {
                    a.stir(1);
                    a.sound(SoundEvents.ARMOR_EQUIP_NETHERITE, 0.4F, 0.7F, 0);
                }
            }
            case BUTCHER -> {
                if (m == Moment.KILL) {
                    a.puff(BLOOD, 0.9, 0.3, 0.1, 6, 0.2, 0);
                    a.sound(SoundEvents.SLIME_SQUISH_SMALL, 0.3F, 0.6F, 30);
                }
            }
            case HANGED -> {
                if (m == Moment.NIGHT || m == Moment.LOW) {
                    a.stir(1);
                    a.sound(SoundEvents.LADDER_STEP, 0.4F, 0.45F, 0);
                }
            }
            case DROWNED -> {
                if (m == Moment.LOW) {
                    a.face(ParticleTypes.SPLASH, 1.45, 0.4, 8, 0.1);
                    a.sound(SoundEvents.DROWNED_AMBIENT_WATER, 0.35F, 1.1F, 0);
                } else if (m == Moment.KILL) a.sound(SoundEvents.DROWNED_AMBIENT_WATER, 0.2F, 0.7F, 60);
            }
            case FLAYED -> {
                if (m == Moment.LOW) {
                    a.stir(1);
                    a.puff(ParticleTypes.CRIT, 1.1, 0.2, 0, 4, 0.2, 0);
                    a.puff(BLOOD, 1.0, 0.2, 0, 6, 0.3, 0);
                    a.sound(SoundEvents.CHAIN_STEP, 0.3F, 1.8F, 0);
                } else if (m == Moment.HORDE) a.stir(1);
            }
            case CULTIST -> {
                if (m == Moment.NIGHT || m == Moment.HORDE) {
                    a.stir(1);
                    a.puff(ParticleTypes.SOUL, 1.2, 0.2, 0, 4, 0.3, 0.03);
                    a.sound(SoundEvents.EVOKER_PREPARE_SUMMON, 0.2F, 0.7F, 0);
                }
            }
            case SCARECROW -> {
                if (m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.CROP_BREAK, 0.4F, 0.6F, 0);
                } else if (m == Moment.KILL) a.puff(STRAW, 1.0, 0, 0, 6, 0.3, 0.05);
            }
            case RIFLEMAN -> {
                if (m == Moment.HORDE) a.sound(SoundEvents.ARMOR_EQUIP_CHAIN, 0.4F, 0.8F, 0);
                else if (m == Moment.LOW) a.face(BREATH, 1.45, 0.4, 4, 0.05);
            }
            case RAIDER -> {
                if (m == Moment.KILL) {
                    a.puff(ParticleTypes.WAX_OFF, 1.15, 0.25, 0.08, 2, 0.05, 0);
                    a.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.25F, 1.4F, 40);
                }
            }
            case SAPPER -> {
                if (m == Moment.HORDE) a.sound(SoundEvents.TRIPWIRE_CLICK_ON, 0.4F, 0.8F, 0);
                else if (m == Moment.LOW) a.puff(ParticleTypes.ELECTRIC_SPARK, 1.0, 0.25, 0, 6, 0.25, 0);
            }
            case MEDIC -> {
                if (m == Moment.LOW) {
                    a.puff(BANDAGE, 0.9, 0.2, 0.35, 8, 0.15, 0.02);
                    a.sound(SoundEvents.WOOL_PLACE, 0.4F, 1.2F, 0);
                }
            }
            case RANGER -> {
                if (m == Moment.HORDE || m == Moment.NIGHT) {
                    a.face(BREATH, 1.45, 0.4, 5, 0.05);
                    a.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.35F, 1.1F, 0);
                }
            }
            case PARATROOPER -> {
                if (m == Moment.FALL) {
                    a.puff(ParticleTypes.CLOUD, 1.6, -0.3, 0, 3, 0.2, 0.02);
                    a.sound(SoundEvents.WOOL_PLACE, 0.5F, 0.6F, 0);
                }
            }
            case TANKER -> {
                if (m == Moment.HORDE) a.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.3F, 0.7F, 0);
            }
            case OFFICER -> {
                if (m == Moment.HORDE || m == Moment.NIGHT) {
                    a.sound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.4F, 0.6F, 0);
                }
            }
            case RIOT -> {
                if (m == Moment.LOW) a.sound(SoundEvents.GLASS_HIT, 0.5F, 1.2F, 0);
                else if (m == Moment.KILL) a.sound(SoundEvents.ARMOR_EQUIP_CHAIN, 0.25F, 1.2F, 40);
            }
            case HAZMAT -> {
                if (m == Moment.LOW) a.sound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.3F, 0.7F, 0);
            }
            case BITTEN -> {
                if (m == Moment.LOW || m == Moment.NIGHT) {
                    a.stir(1);
                    a.face(GREEN, 1.45, 0.35, 4, 0.03);
                    a.sound(SoundEvents.ZOMBIE_AMBIENT, 0.25F, 1.3F, 0);
                }
            }
            case GARBAGE -> {
                if (m == Moment.KILL) a.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.3F, 1.1F, 40);
            }
            case PARAMEDIC -> {
                if (m == Moment.LOW || m == Moment.HORDE) {
                    a.stir(1);
                    a.sound(SoundEvents.SCULK_CLICKING, 0.35F, 1.5F, 0);
                }
            }
            case MALLCOP -> {
                if (m == Moment.HORDE || m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.LEVER_CLICK, 0.3F, 1.6F, 0);
                }
            }
            case PREPPER -> {
                if (m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.LEVER_CLICK, 0.3F, 0.8F, 0);
                }
            }
            case WALKER -> {
                if (m == Moment.LOW) {
                    a.puff(ROT, 1.0, 0, 0, 6, 0.3, 0);
                    a.sound(SoundEvents.ZOMBIE_AMBIENT, 0.3F, 0.7F, 0);
                }
            }
            case FINAL_GIRL -> {
                if (m == Moment.KILL) {
                    a.puff(ParticleTypes.WAX_OFF, 0.9, 0.2, 0.3, 2, 0.05, 0);
                    a.puff(BLOOD, 1.1, 0.2, 0, 3, 0.2, 0);
                } else if (m == Moment.LOW) a.face(BREATH, 1.45, 0.35, 4, 0.04);
            }
            case WARRANT -> {
                if (m == Moment.KILL) a.puff(ParticleTypes.FLAME, 0.7, 0.5, -0.3, 3, 0.05, 0.02);
                else if (m == Moment.HORDE) a.stir(1);
            }
            case CHAINSAW -> {
                if (m == Moment.KILL) {
                    a.puff(BLOOD, 0.7, 0.4, -0.4, 6, 0.2, 0);
                    a.puff(ParticleTypes.LARGE_SMOKE, 0.55, 0.35, -0.4, 2, 0.05, 0.03);
                    a.sound(SoundEvents.FIRE_EXTINGUISH, 0.2F, 0.6F, 40);
                }
            }
            case GHOST_RIG -> {
                if (m == Moment.NIGHT || m == Moment.HORDE) {
                    a.stir(1);
                    a.sound(SoundEvents.SCULK_CLICKING, 0.4F, 1.2F, 0);
                } else if (m == Moment.KILL && kill != null) {
                    a.stir(0.6F);
                    for (int i = 0; i < 4; i++) a.level.addParticle(ParticleTypes.SOUL, kill.x + (a.r.nextDouble() - 0.5) * 0.5, kill.y, kill.z + (a.r.nextDouble() - 0.5) * 0.5, 0, 0.04, 0);
                    a.sound(SoundEvents.SOUL_ESCAPE, 0.4F, 1F, 40);
                }
            }
            case HUNTER -> {
                if (m == Moment.HORDE) a.sound(SoundEvents.CROSSBOW_LOADING_END, 0.35F, 0.9F, 0);
                else if (m == Moment.KILL) a.puff(ParticleTypes.WAX_OFF, 1.15, 0.2, 0, 2, 0.05, 0);
            }
            case SHERIFF -> {
                if (m == Moment.HORDE) a.sound(SoundEvents.PISTON_CONTRACT, 0.2F, 1.7F, 0);
            }
            case PRIEST -> {
                if (m == Moment.NIGHT) {
                    a.puff(ParticleTypes.ENCHANT, 1.2, 0.3, 0, 10, 0.3, 0.05);
                    a.sound(SoundEvents.BOOK_PAGE_TURN, 0.4F, 0.7F, 0);
                } else if (m == Moment.KILL) a.puff(ParticleTypes.SPLASH, 0.8, 0.3, 0.25, 6, 0.1, 0.05);
            }
            case KEEPER -> {
                if (m == Moment.NIGHT) {
                    a.stir(1);
                    a.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.35F, 0.5F, 0);
                } else if (m == Moment.HORDE) a.sound(SoundEvents.SPYGLASS_USE, 0.4F, 0.8F, 0);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ helpers

    /** One player in one tick, with what is needed to put things on their body. */
    private static final class At {
        final Minecraft mc;
        final ClientLevel level;
        final AbstractClientPlayer p;
        final State s;
        final Look look;
        final RandomSource r;
        final double sin, cos, drop;

        At(Minecraft mc, ClientLevel level, AbstractClientPlayer p, State s, Look look) {
            this.mc = mc;
            this.level = level;
            this.p = p;
            this.s = s;
            this.look = look;
            this.r = p.getRandom();
            float turn = p.yBodyRot * Mth.DEG_TO_RAD;
            sin = Mth.sin(turn);
            cos = Mth.cos(turn);
            drop = p.isCrouching() ? 0.3 : 0;
        }

        boolean chance(int in) {
            return r.nextInt(in) == 0;
        }

        void stir(float k) {
            s.stir = Math.max(s.stir, k);
        }

        /** Up from the feet, forward, and to the right, in blocks. */
        void puff(ParticleOptions what, double up, double fwd, double side, int n, double spread, double vy) {
            double y = p.getY() + up - (up > 0.8 ? drop : 0);
            for (int i = 0; i < n; i++) {
                double f = fwd + (r.nextDouble() - 0.5) * spread, sd = side + (r.nextDouble() - 0.5) * spread;
                level.addParticle(what, p.getX() - sin * f - cos * sd, y + (r.nextDouble() - 0.5) * spread, p.getZ() + cos * f - sin * sd,
                        (r.nextDouble() - 0.5) * spread * 0.1, vy, (r.nextDouble() - 0.5) * spread * 0.1);
            }
        }

        /** From the face, the way it looks; not in my own eyes in first person. */
        void face(ParticleOptions what, double up, double fwd, int n, double speed) {
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) return;
            Vec3 look = Vec3.directionFromRotation(p.getXRot(), p.getYHeadRot());
            double y = p.getY() + up - drop;
            for (int i = 0; i < n; i++)
                level.addParticle(what, p.getX() + look.x * fwd, y + look.y * fwd, p.getZ() + look.z * fwd,
                        look.x * speed + (r.nextDouble() - 0.5) * 0.02, look.y * speed + 0.01, look.z * speed + (r.nextDouble() - 0.5) * 0.02);
        }

        /** Quietly, from the body; rest: at most once in that many ticks, by chance (0: now). */
        boolean sound(SoundEvent se, float volume, float pitch, int rest) {
            if (se == null) return false;
            if (rest > 0 && (s.quiet > 0 || !chance(rest))) return false;
            if (rest > 0) s.quiet = rest / 2;
            level.playLocalSound(p.getX(), p.getY() + 1, p.getZ(), se, SoundSource.PLAYERS, volume, pitch * (0.95F + r.nextFloat() * 0.1F), false);
            return true;
        }
    }
}
