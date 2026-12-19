package dev.nightblock;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Client: where the green ghost-flames go (0.50.0). It knows every coffin board and piece of board furniture in the
 * loaded chunks (scanned when a chunk arrives, and again now and then), and keeps a ceiling on how many flames are alive:
 * boardWispMax, fewer with fewer boards (boardWispPerBlock), a third of it on Decreased particles, none on Minimal. New
 * flames go to a random patch of ground (8 x 8 columns) that has boards, not to a random board - so a 100 x 100 deck
 * gets them spread evenly out to boardWispRange, not bunched where it is thickest - and they are made directly, so they
 * show past the game's usual 32-block particle limit.
 */
public final class WispField {
    private WispField() {}

    /** Board positions by patch (x >> 3, z >> 3). */
    private static final Long2ObjectOpenHashMap<LongArrayList> PATCHES = new Long2ObjectOpenHashMap<>();
    private static final List<Long> KEYS = new ArrayList<>();
    private static boolean keysDirty;
    private static int count;
    private static ClientLevel seen;
    private static int sweep;
    private static final RandomSource RNG = RandomSource.create();

    static void init() {
        MinecraftForge.EVENT_BUS.register(WispField.class);
    }

    static boolean wispy(BlockState st) {
        Block b = st.getBlock();
        if (b instanceof Coffinwright.Board) return true;
        return b instanceof Props.PropBlock && Props.FURNITURE.contains(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b).getPath());
    }

    private static long patch(int x, int z) {
        return ChunkPos.asLong(x >> 3, z >> 3);
    }

    @SubscribeEvent
    public static void onLoad(ChunkEvent.Load e) {
        if (e.getLevel().isClientSide() && e.getChunk() instanceof LevelChunk c) scan(c);
    }

    @SubscribeEvent
    public static void onUnload(ChunkEvent.Unload e) {
        if (e.getLevel().isClientSide()) forget(e.getChunk().getPos());
    }

    private static void forget(ChunkPos cp) {
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                LongArrayList l = PATCHES.remove(ChunkPos.asLong(cp.x * 2 + i, cp.z * 2 + j));
                if (l != null) {
                    count -= l.size();
                    keysDirty = true;
                }
            }
        }
    }

    /** (Re)reads one chunk's boards. Sections without any are skipped at a glance (their palette). */
    private static void scan(ChunkAccess c) {
        forget(c.getPos());
        LevelChunkSection[] secs = c.getSections();
        int bx = c.getPos().getMinBlockX(), bz = c.getPos().getMinBlockZ();
        for (int s = 0; s < secs.length; s++) {
            LevelChunkSection sec = secs[s];
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(WispField::wispy)) continue;
            int by = c.getSectionYFromSectionIndex(s) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (!wispy(sec.getBlockState(x, y, z))) continue;
                        long k = patch(bx + x, bz + z);
                        PATCHES.computeIfAbsent(k, q -> new LongArrayList()).add(BlockPos.asLong(bx + x, by + y, bz + z));
                        count++;
                        keysDirty = true;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != seen) {
            PATCHES.clear();
            KEYS.clear();
            BoardWisp.LIVE.clear();
            count = 0;
            seen = level;
            if (level == null) return;
        }
        if (level == null || mc.player == null || mc.isPaused()) return;
        BoardWisp.LIVE.removeIf(w -> !w.isAlive());
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        int range = Math.max(8, Math.min(NbConfig.settings.boardWispRange, (mc.options.getEffectiveRenderDistance() - 1) * 16));
        rescan(level, BlockPos.containing(eye), range);

        ParticleStatus ps = mc.options.particles().get();
        double scale = ps == ParticleStatus.ALL ? 1.0 : ps == ParticleStatus.DECREASED ? 0.35 : 0.0;
        if (scale <= 0 || count == 0) return;
        if (keysDirty) {
            KEYS.clear();
            KEYS.addAll(PATCHES.keySet());
            keysDirty = false;
        }
        int inRange = 0;
        long r2 = (long) range * range;
        List<Long> near = new ArrayList<>();
        for (long k : KEYS) {
            double cx = (ChunkPos.getX(k) << 3) + 4 - eye.x, cz = (ChunkPos.getZ(k) << 3) + 4 - eye.z;
            if (cx * cx + cz * cz > r2) continue;
            near.add(k);
            inRange += PATCHES.get(k).size();
        }
        if (near.isEmpty()) return;
        int ceiling = (int) (Math.min(NbConfig.settings.boardWispMax, inRange * NbConfig.settings.boardWispPerBlock) * scale);
        if (ceiling <= 0 && RNG.nextFloat() < inRange * NbConfig.settings.boardWispPerBlock * scale) ceiling = 1;
        if (DebugBot.enabled() && level.getGameTime() % 100 == 0)
            Nightblock.LOG.info("wisps: boards {} in range {} patches {} ceiling {} live {}", count, inRange, near.size(), ceiling, BoardWisp.LIVE.size());
        // Top up gently: a flame lives about 75 ticks, so this many a tick holds the ceiling.
        int room = ceiling - BoardWisp.LIVE.size();
        int now = Math.min(room, Math.max(1, ceiling / 60));
        for (int i = 0; i < now; i++) {
            long k = near.get(RNG.nextInt(near.size()));
            LongArrayList l = PATCHES.get(k);
            if (l == null || l.isEmpty()) continue;
            int idx = RNG.nextInt(l.size());
            BlockPos p = BlockPos.of(l.getLong(idx));
            BlockState st = level.getBlockState(p);
            if (!wispy(st)) {
                // Gone since it was seen: forget it.
                l.removeLong(idx);
                count--;
                continue;
            }
            boolean board = st.getBlock() instanceof Coffinwright.Board;
            double x = p.getX() + 0.5 + (RNG.nextDouble() - 0.5) * 1.3;
            double z = p.getZ() + 0.5 + (RNG.nextDouble() - 0.5) * 1.3;
            double y = p.getY() + (board ? (RNG.nextBoolean() ? 1.05 : RNG.nextDouble()) : 0.3 + RNG.nextDouble() * 0.8);
            net.minecraft.client.particle.Particle w = mc.particleEngine.createParticle(ModContent.BOARD_WISP.get(), x, y, z,
                    (RNG.nextDouble() - 0.5) * 0.02, 0.008 + RNG.nextDouble() * 0.012, (RNG.nextDouble() - 0.5) * 0.02);
            // The far ones are drawn bigger, so a field of them still reads as flames and not as dust.
            double dist = Math.sqrt(eye.distanceToSqr(x, y, z));
            if (w != null && dist > 12) w.scale((float) Math.min(3.5, 1 + (dist - 12) / 16));
        }
    }

    /** New boards show up: the chunks round the player every second, the rest in range one at a time. */
    private static void rescan(ClientLevel level, BlockPos at, int range) {
        sweep++;
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        if (sweep % 20 == 0) {
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) rescanChunk(level, cx + i, cz + j);
        }
        if (sweep % 4 == 0) {
            int r = range >> 4, side = 2 * r + 1;
            int n = (sweep / 4) % (side * side);
            rescanChunk(level, cx - r + n % side, cz - r + n / side);
        }
    }

    private static void rescanChunk(ClientLevel level, int x, int z) {
        LevelChunk c = level.getChunkSource().getChunk(x, z, false);
        if (c != null) scan(c);
    }
}
