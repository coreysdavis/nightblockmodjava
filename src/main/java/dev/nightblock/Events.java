package dev.nightblock;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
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
        Profiles.clearCache();
    }

    @SubscribeEvent
    public void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        Balance.autoImport(e.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent e) {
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
        if (e.phase == TickEvent.Phase.END) Game.tick(e.getServer());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Game.onLogin(p);
            noShoving(p);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Game.onLogout(p);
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
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (Game.isInvulnerable(p)) {
            e.setCanceled(true);
            return;
        }
        if (!NbConfig.settings.friendlyFire && e.getSource().getEntity() instanceof Player other && other != p) {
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
            amount = Movement.capHit(e.getSource(), amount, GameState.get(p.server).round + 1);
            amount *= Game.damageTakenMult(p);
        }
        if (e.getSource().getEntity() instanceof ServerPlayer attacker && attacker != target) {
            float m = Game.damageDealtMult(attacker, target);
            amount = m < 0 ? target.getMaxHealth() * 20F : amount * m;
        }
        if (target instanceof Mob mob && mob.getPersistentData().getBoolean(Game.WAVE)) {
            amount = Specials.onHurt(mob, e.getSource(), amount);
            if (e.getSource().getEntity() instanceof ServerPlayer attacker) GunMods.onHit(attacker, mob, amount);
        }
        e.setAmount(amount);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Game.handleDeath(p)) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onMobDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Mob mob && !mob.level().isClientSide && mob.getPersistentData().getBoolean(Game.WAVE)) {
            Game.onWaveMobDeath(mob, e.getSource());
            Specials.onDeath(mob, e.getSource());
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
        if (e.getState().getBlock() instanceof Props.PropBlock) {
            Props.broken(p.serverLevel(), e.getPos(), p);
            return;
        }
        GameState.Tile t = Grid.gate(GameState.get(p.server), e.getPos());
        if (t == null) return;
        e.setCanceled(true);
        Grid.rattle(p, t);
    }

    @SubscribeEvent
    public void onUseBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        GameState.Tile t = Grid.gate(GameState.get(p.server), e.getPos());
        if (t != null) Grid.use(p, t);
        else Structures.use(p, e.getPos());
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
        if (e.loadedFromDisk() || !(e.getEntity() instanceof ItemEntity item) || !(e.getLevel() instanceof ServerLevel level)) return;
        if (level != level.getServer().overworld()) return;
        GameState gs = GameState.get(level);
        if (!gs.initialized || !item.blockPosition().equals(gs.origin)) return;
        Vec3 v = item.getDeltaMovement();
        item.setDeltaMovement(Math.max(-0.04, Math.min(0.04, v.x)), v.y, Math.max(-0.04, Math.min(0.04, v.z)));
    }

    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Powerups.onPickup(p, e.getItem())) e.setCanceled(true);
    }
}
