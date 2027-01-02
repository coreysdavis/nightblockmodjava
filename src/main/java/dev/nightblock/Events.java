package dev.nightblock;

import net.minecraft.core.BlockPos;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Thin glue between Forge events and the game logic. */
public class Events {

    @SubscribeEvent
    public void onServerStarting(ServerAboutToStartEvent e) {
        NbConfig.load();
        Game.reset();
        Gear.reset();
        Pets.reset();
        Lamplighter.reset();
        Stevedore.reset();
        Tarot.forget();
        Looks.reset();
        Carrier.reset();
        Profiles.clearCache();
    }

    @SubscribeEvent
    public void onSwapHands(net.minecraftforge.event.entity.living.LivingSwapItemsEvent.Hands e) {
        Gear.onSwap(e);
    }

    @SubscribeEvent
    public void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        Balance.autoImport(e.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
        Pets.stopping(e.getServer());
        TestMap.forget();
        HeldLight.clearAll();
        GunLight.clearAll();
        MobLight.clearAll();
        Profiles.saveAll();
        Game.reset();
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        Commands.register(e.getDispatcher());
        Areas.register(e.getDispatcher());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            Game.tick(e.getServer());
            Trials.tick(e.getServer());
            HeldLight.tick(e.getServer());
            GunLight.tick(e.getServer());
            MobLight.tick(e.getServer());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Game.onLogin(p);
            GunLight.resend();
            Trials.onLogin(p);
            Arena.onLogin(p);
            ZoneBiomes.sendGround(p);
            Net.sendAutoReload(p);
            noShoving(p);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Game.onLogout(p);
            Trials.onLogout(p);
            Arena.onLogout(p);
            Pets.forget(p);
            Hold.forget(p);
            HeldLight.forget(p);
            GunLight.forget(p);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isEndConquered()) return;
        GameState gs = GameState.get(p.server);
        if (!gs.initialized || !gs.players.containsKey(p.getUUID())) return;
        Game.applyAttributes(p, gs);
        Game.toIsland(p, p.server.overworld(), gs);
    }

    /** The scoreboard team every player is put in so that players do not push each other off the block. */
    static final String TEAM = "nightblock";

    /**
     * Players on the one block stand in each other, and the game shoves overlapping players apart: off their aim, and
     * off the edge. Members of a team with this rule do not shove each other; monsters and animals still do.
     * A player an operator has put in another team is left there.
     */
    static void noShoving(ServerPlayer p) {
        if (!NbConfig.settings.teammatesDontPush) return;
        net.minecraft.world.scores.Scoreboard sb = p.server.getScoreboard();
        net.minecraft.world.scores.PlayerTeam team = sb.getPlayerTeam(TEAM);
        if (team == null) team = sb.addPlayerTeam(TEAM);
        if (team.getCollisionRule() != net.minecraft.world.scores.Team.CollisionRule.PUSH_OWN_TEAM) {
            team.setCollisionRule(net.minecraft.world.scores.Team.CollisionRule.PUSH_OWN_TEAM);
        }
        if (sb.getPlayersTeam(p.getScoreboardName()) == null) sb.addPlayerToTeam(p.getScoreboardName(), team);
    }

    // ---------------------------------------------------------------- combat

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof net.minecraft.world.entity.Mob mob && !mob.level().isClientSide && mob.getPersistentData().getBoolean(Game.WAVE)
                && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL) && !(mob.getKillCredit() instanceof Player)) {
            // A night monster that fell on its own (a trapdoor pit, a ledge) lands unhurt: a pit is no way out of a night (0.140.0).
            // One a player threw or blew off something still takes the fall.
            e.setCanceled(true);
            return;
        }
        if (e.getEntity().level().dimension() == Trials.MOON && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            e.setCanceled(true);     // 0.140.0: nothing is hurt by a fall on the moon
            return;
        }
        if (e.getEntity() instanceof ServerPlayer fp && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL) && Arena.softLanding(fp)) {
            e.setCanceled(true);     // 0.140.0: nor in a guardian's arena (the stair is open down the middle)
            return;
        }
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (Game.isInvulnerable(p)) {
            e.setCanceled(true);
            return;
        }
        if (!NbConfig.settings.friendlyFire && e.getSource().getEntity() instanceof Player other && other != p) {
            e.setCanceled(true);
            return;
        }
        if (WonderTricks.turned(e.getSource().getEntity())) {
            e.setCanceled(true);
            return;
        }
        // A night monster's hit starts as a swing: it lands a moment later, if the player is still there.
        if (Movement.windUp(p, e.getSource(), e.getAmount())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide) return;
        float amount = e.getAmount();
        if (target instanceof ServerPlayer p) {
            // 0.181.0: a guardian's hits are his own (they were capped like a common night monster's).
            if (e.getSource().getEntity() instanceof Guardians.Guardian g) amount *= Arena.hitMult(g);
            else amount = Movement.capHit(e.getSource(), amount, GameState.get(p.server).round + 1);
            amount *= Game.damageTakenMult(p);
        }
        // 0.189.0: a player's arrow does Archery's damage, and then the multipliers below, like a bullet.
        amount = Archery.hit(e.getSource(), target, amount);
        if (e.getSource().getEntity() instanceof ServerPlayer attacker && attacker != target) {
            float m = Game.damageDealtMult(attacker, target);
            amount = m < 0 ? target.getMaxHealth() * 20F : amount * m;
        }
        if (target instanceof Mob mob && mob.getPersistentData().getBoolean(Game.WAVE)) {
            amount = Specials.onHurt(mob, e.getSource(), amount);
            amount *= WonderWorks.soft(mob);
            if (mob instanceof Choir.Boss c) amount = c.struck(e.getSource(), amount);
            if (!Melee.swiping && e.getSource().getEntity() instanceof ServerPlayer attacker) {
                GunMods.onHit(attacker, mob, amount);
                Wonders.onHit(attacker, mob, amount);
            }
        }
        e.setAmount(amount);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && (Trials.absorb(p) || Game.handleDeath(p))) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onMobDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Mob mob && !mob.level().isClientSide && mob.getPersistentData().getBoolean(Game.WAVE)) {
            if (mob.getPersistentData().getBoolean(Trials.MOB)) return;   // a moon echo: no pay, no drops
            Choir.fallen(mob, e.getSource());
            if (Choir.sung(mob)) {
                Specials.onDeath(mob, e.getSource());       // paid for the first time it fell
                return;
            }
            Game.onWaveMobDeath(mob, e.getSource());
            if (mob.level() instanceof ServerLevel sl) Tarot.fallen(sl, GameState.get(sl.getServer()), mob, e.getSource());
            Specials.onDeath(mob, e.getSource());
            HallowLamp.bossDrop(mob);
            if (e.getSource().getEntity() instanceof ServerPlayer by) {
                WonderForms.onKill(by, mob);
                Wares.bounty(by);
                Tarot.killed(by);
            }
            NightBone.maybeDrop(mob, e.getSource());
        }
    }

    @SubscribeEvent
    public void onDrops(LivingDropsEvent e) {
        if (!NbConfig.settings.waveMobsDropLoot && e.getEntity().getPersistentData().getBoolean(Game.WAVE)) e.setCanceled(true);
    }

    /** A locked gate cannot be dug out, and says so when tried. */
    @SubscribeEvent
    public void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || p.isCreative()) return;
        if (Structures.lightCandle(p, e.getPos())) {
            e.setCanceled(true);
            return;
        }
        if (e.getState().getBlock() instanceof Props.PropBlock pb && !Props.furniture(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(pb).getPath())) {
            Props.broken(p.serverLevel(), e.getPos(), p);
            return;
        }
        if (e.getState().getBlock() instanceof Props.Part part) {
            // A cell of one of the big props: it is the prop that breaks.
            BlockPos m = part.master(e.getPos(), e.getState());
            if (p.serverLevel().getBlockState(m).getBlock() instanceof Props.BigProp) Props.broken(p.serverLevel(), m, p);
            return;
        }
        if (Structures.sealedHatch(GameState.get(p.server), e.getPos())) {
            e.setCanceled(true);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("It will not budge. Something else here must open it...").withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), true);
            return;
        }
        GameState.Tile t = Grid.gate(GameState.get(p.server), e.getPos());
        if (t == null && p.level() == p.server.overworld() && !e.isCanceled()) Sources.broken(p, p.serverLevel(), GameState.get(p.server), e.getPos(), e.getState());
        if (t == null) return;
        e.setCanceled(true);
        Grid.rattle(p, t);
    }

    /** 0.182.0: a click on a shop's unseen counter barrier is for the keeper behind it. Before the area's protection turns it down. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public void onUseCounter(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !Talk.through(p, e.getPos())) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public void onUseBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (!e.getLevel().isClientSide) Arena.onRightClick(e);     // 0.140.0: a toll bell rung in a guardian's fight
        if (!e.getLevel().isClientSide) Gullet.onRightClick(e);    // 0.157.0: a bell rung in the Coil's fight
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (OneBlock.menu(p, e.getPos())) {
            e.setCanceled(true);
            return;
        }
        GameState.Tile t = Grid.gate(GameState.get(p.server), e.getPos());
        if (t != null) Grid.use(p, t);
        else if (Structures.use(p, e.getPos())) {
            e.setCanceled(true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    /** 0.185.0: an arrow rings the bells that count, as a gun's bullet does (WonderShots hears those). */
    @SubscribeEvent
    public void onArrowBell(net.minecraftforge.event.entity.ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof net.minecraft.world.entity.projectile.AbstractArrow a) || !(a.getOwner() instanceof ServerPlayer p) || a.level() != p.level()
                || !(e.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult r) || !a.level().getBlockState(r.getBlockPos()).is(net.minecraft.world.level.block.Blocks.BELL)) return;
        Arena.shot(p, r.getBlockPos());
        Structures.shot(p, r.getBlockPos());
        Gullet.shot(p, r.getBlockPos());
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate e) {
        if (!e.getLevel().isClientSide && !NbConfig.settings.explosionsBreakBlocks) e.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    public void onNaturalSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (NbConfig.settings.blockNaturalMonsterSpawns && e.getSpawnType() == MobSpawnType.NATURAL && e.getEntity() instanceof Enemy) {
            e.setSpawnCancelled(true);
        }
    }

    // ---------------------------------------------------------------- world

    @SubscribeEvent
    public void onSleep(PlayerSleepInBedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        GameState gs = GameState.get(p.server);
        if (!gs.initialized) return;
        e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        Game.voteReady(p);
    }

    /** Drops from the one block pop gently, so they settle on it or hang just off its edge, within reach. */
    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && Grid.leftoverKey(e.getEntity())) {
            e.setCanceled(true);
            return;
        }
        if (e.loadedFromDisk() && e.getLevel() instanceof ServerLevel sl) {
            GunBoards.relabel(sl, e.getEntity());
            Sources.relabel(sl, e.getEntity());
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.Mob mob && e.getLevel() instanceof ServerLevel && mob.getPersistentData().getBoolean(Game.WAVE)) Wary.fit(mob);
        if (e.getLevel() instanceof ServerLevel sl && sl.dimension() == net.minecraft.world.level.Level.OVERWORLD && Workshop.leftOver(sl, e.getEntity(), e.loadedFromDisk())) {
            e.setCanceled(true);
            return;
        }
        if (e.getEntity() instanceof ExperienceOrb orb) {
            if (e.getLevel() instanceof ServerLevel sl && !"vanilla".equals(NbConfig.settings.xpOrbs)) {
                e.setCanceled(true);
                if (!"off".equals(NbConfig.settings.xpOrbs)) giveXp(sl, orb);
            }
            return;
        }
        if (e.loadedFromDisk() || !(e.getEntity() instanceof ItemEntity item) || !(e.getLevel() instanceof ServerLevel level)) return;
        if (level != level.getServer().overworld()) return;
        GameState gs = GameState.get(level);
        if (!gs.initialized || !item.blockPosition().equals(gs.origin)) return;
        Vec3 v = item.getDeltaMovement();
        item.setDeltaMovement(Math.max(-0.04, Math.min(0.04, v.x)), v.y, Math.max(-0.04, Math.min(0.04, v.z)));
    }

    /** Fractions of a point each player is still owed, so a split of small orbs loses nothing. */
    private static final java.util.Map<java.util.UUID, Float> XP_OWED = new java.util.HashMap<>();

    /**
     * An orb that never appears: its points go to the players who are up - an equal share each ("split"), all of it
     * to each ("full"), or all of it to whoever is nearest ("nearest") - through Mending first as an orb's would.
     */
    private static void giveXp(ServerLevel level, ExperienceOrb orb) {
        int value = orb.getValue();
        if (value <= 0) return;
        String mode = NbConfig.settings.xpSharing;
        java.util.List<ServerPlayer> to = new java.util.ArrayList<>();
        if ("nearest".equals(mode)) {
            if (level.getNearestPlayer(orb, 64) instanceof ServerPlayer near) to.add(near);
        } else {
            for (ServerPlayer p : level.players())
                if (p.isAlive() && !p.isSpectator() && !p.getPersistentData().getBoolean(Game.DOWNED)) to.add(p);
        }
        if (to.isEmpty()) return;
        float each = "split".equals(mode) ? (float) value / to.size() : value;
        for (ServerPlayer p : to) {
            float owed = XP_OWED.getOrDefault(p.getUUID(), 0F) + each;
            int whole = (int) owed;
            XP_OWED.put(p.getUUID(), owed - whole);
            if (whole <= 0) continue;
            var mend = EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, p, ItemStack::isDamaged);
            if (mend != null) {
                ItemStack st = mend.getValue();
                int repair = Math.min((int) (whole * st.getXpRepairRatio()), st.getDamageValue());
                st.setDamageValue(st.getDamageValue() - repair);
                whole -= repair / 2;
            }
            if (whole > 0) p.giveExperiencePoints(whole);
            if (p.takeXpDelay == 0) { // one quiet chime however many orbs a kill would have been
                p.takeXpDelay = 4;
                p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.1F, 0.9F + level.random.nextFloat() * 0.4F);
            }
        }
    }

    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Powerups.onPickup(p, e.getItem())) e.setCanceled(true);
    }
}
