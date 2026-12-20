package dev.nightblock;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Ground mist (0.44.0): pale, wispy patches lying on the floor around the player, about knee high, thinning out with
 * distance, drifting slowly and coming and going. Each zone chooses its ground effect in zones.json ("groundEffect":
 * mist, sand or none); the server sends the choice for each zone's biome (see ZoneBiomes), and each patch takes the
 * effect of the biome under it, so the mist lies on the zone's own islands and nowhere else. "sand" is drifting sand,
 * low and fast, for a desert zone to come.
 * <p>
 * It is drawn by the mod (soft textured sheets), so it shows with or without a shader. settings.json "groundMist" on a
 * player's own computer: 1 full, 0.5 thinner, 0 off. A few hundred flat quads at most: cheap.
 */
public final class GroundMist {
    private GroundMist() {}

    private static final int NONE = Net.GroundEffect.NONE, SAND = Net.GroundEffect.SAND;

    private static final Map<ResourceLocation, Net.GroundEffect> effects = new HashMap<>();
    private static final List<Patch> patches = new ArrayList<>();
    private static final RandomSource rnd = RandomSource.create();
    private static final float RANGE = 26;
    private static final int MAX = 110;
    private static ResourceLocation tex;
    private static float windAngle = rnd.nextFloat() * Mth.TWO_PI;
    private static int age;

    private static final class Patch {
        double x, y, z;
        float size, rot, spin, vx, vz, r, g, b, sky, blk, alpha;
        int kind, variant, life, t, seed;
        double floor;
        /** How much ground lies under it, on a 3 x 3 grid across it (world axes, half a size apart), 0..1, eased. */
        final float[] mask = new float[9], maskTo = new float[9];
    }

    static void init() {
        MinecraftForge.EVENT_BUS.register(GroundMist.class);
    }

    /** From the server: the ground effect of each zone's biome. */
    static void set(Map<ResourceLocation, Net.GroundEffect> m) {
        effects.clear();
        effects.putAll(m);
        patches.clear();
    }

    public static String debugState() {
        return "mist=" + patches.size() + "/" + effects.size();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        effects.clear();
        patches.clear();
    }

    private static float setting() {
        return (float) Mth.clamp(NbConfig.settings.groundMist, 0, 1);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer p = mc.player;
        if (level == null || p == null || mc.isPaused()) return;
        float s = setting();
        if (s <= 0 || effects.isEmpty()) {
            patches.clear();
            return;
        }
        age++;
        windAngle += (rnd.nextFloat() - 0.5F) * 0.004F;
        Iterator<Patch> it = patches.iterator();
        while (it.hasNext()) {
            Patch q = it.next();
            q.t++;
            q.x += q.vx;
            q.z += q.vz;
            q.rot += q.spin;
            double dx = q.x - p.getX(), dz = q.z - p.getZ();
            if (q.t >= q.life || dx * dx + dz * dz > (RANGE + 8) * (RANGE + 8) || Math.abs(q.y - p.getY()) > 20) it.remove();
            else {
                if ((q.t + q.seed) % 40 == 0) light(level, q);
                if ((q.t + q.seed) % 10 == 0) ground(level, q);
                for (int i = 0; i < 9; i++) q.mask[i] += (q.maskTo[i] - q.mask[i]) * 0.08F;
            }
        }
        int want = (int) (MAX * s);
        for (int n = 0; n < 4 && patches.size() < want; n++) spawn(level, p, s);
    }

    private static void spawn(ClientLevel level, LocalPlayer p, float s) {
        double ang = rnd.nextDouble() * Math.PI * 2, dist = Math.sqrt(rnd.nextDouble()) * RANGE;
        double x = p.getX() + Math.cos(ang) * dist, z = p.getZ() + Math.sin(ang) * dist;
        // Only the ground (0.55.0): the first solid block down from the player's own feet, so never a roof, a pillar or
        // anything standing higher than them; and only open ground - a full block under the sky, not a chest, a
        // machine, a slab or the treetops.
        double feet = p.getY();
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(feet + 0.5);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = top; y > top - 14; y--) {
            at.set(bx, y, bz);
            BlockState st = level.getBlockState(at);
            if (st.isAir() || !st.getFluidState().isEmpty()) continue;
            VoxelShape sh = st.getCollisionShape(level, at);
            if (sh.isEmpty()) continue;
            if (y + sh.max(net.minecraft.core.Direction.Axis.Y) > feet + 0.6) return;
            if (sh.max(net.minecraft.core.Direction.Axis.Y) < 0.99 || st.hasBlockEntity() || st.is(net.minecraft.tags.BlockTags.LEAVES)
                    || !level.canSeeSky(at.above())) return;
            BlockState above = level.getBlockState(at.above());
            if (!above.getCollisionShape(level, at.above()).isEmpty() && above.getCollisionShape(level, at.above()).max(net.minecraft.core.Direction.Axis.Y) > 0.2) return;
            var biome = level.getBiome(at.above());
            ResourceLocation key = biome.unwrapKey().map(k -> k.location()).orElse(null);
            Net.GroundEffect ef = key == null ? null : effects.get(key);
            if (ef == null || ef.kind() == NONE || ef.density() <= 0) return;
            // A patch is only made as often as the zone's density says: thin zones have fewer patches.
            if (rnd.nextFloat() > Math.min(1, ef.density())) return;
            Patch q = new Patch();
            q.kind = ef.kind();
            q.x = x;
            q.z = z;
            q.y = y + sh.max(net.minecraft.core.Direction.Axis.Y);
            q.seed = rnd.nextInt(1000);
            q.variant = rnd.nextInt(4);
            q.rot = rnd.nextFloat() * Mth.TWO_PI;
            q.spin = (rnd.nextFloat() - 0.5F) * 0.0012F;
            float wind = windAngle + (rnd.nextFloat() - 0.5F) * 0.8F;
            float speed = q.kind == SAND ? 0.035F + rnd.nextFloat() * 0.03F : 0.004F + rnd.nextFloat() * 0.008F;
            q.vx = Mth.cos(wind) * speed;
            q.vz = Mth.sin(wind) * speed;
            q.size = q.kind == SAND ? 2.5F + rnd.nextFloat() * 3 : 3 + rnd.nextFloat() * 4.5F;
            // Over the edge of an island it thins away (ground() below) rather than hanging out over the void.
            q.floor = y + sh.max(net.minecraft.core.Direction.Axis.Y);
            ground(level, q);
            System.arraycopy(q.maskTo, 0, q.mask, 0, 9);
            q.life = q.kind == SAND ? 160 + rnd.nextInt(160) : 500 + rnd.nextInt(700);
            q.alpha = Mth.clamp(ef.density(), 0.3F, 1.6F) * (q.kind == SAND ? 0.80F : 0.85F);
            int c = ef.rgb();
            if (c < 0) {
                // From the biome's haze, much paler.
                int f = biome.value().getFogColor();
                c = mixWhite(f, q.kind == SAND ? 0.25F : 0.5F);
            }
            q.r = ((c >> 16) & 255) / 255F;
            q.g = ((c >> 8) & 255) / 255F;
            q.b = (c & 255) / 255F;
            light(level, q);
            patches.add(q);
            return;
        }
    }

    /** Looks for ground under the patch's grid: a block within a step of its floor. */
    private static void ground(ClientLevel level, Patch q) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        float h = q.size / 2;
        int fy = Mth.floor(q.floor);
        for (int gz = 0; gz < 3; gz++) {
            for (int gx = 0; gx < 3; gx++) {
                int bx = Mth.floor(q.x + (gx - 1) * h * 0.9), bz = Mth.floor(q.z + (gz - 1) * h * 0.9);
                boolean any = false;
                for (int y = fy + 1; y >= fy - 2 && !any; y--) any = !level.getBlockState(at.set(bx, y, bz)).getCollisionShape(level, at).isEmpty();
                q.maskTo[gz * 3 + gx] = any ? 1 : 0;
            }
        }
    }

    /** The ground under a point of the patch, dx and dz from its middle in halves of its size (-1..1). */
    private static float maskAt(Patch q, float dx, float dz) {
        float fx = Mth.clamp(dx + 1, 0, 1.999F), fz = Mth.clamp(dz + 1, 0, 1.999F);
        int ix = (int) fx, iz = (int) fz;
        float tx = fx - ix, tz = fz - iz;
        float a = q.mask[iz * 3 + ix], b = q.mask[iz * 3 + ix + 1], c = q.mask[iz * 3 + 3 + ix], d = q.mask[iz * 3 + 3 + ix + 1];
        return Mth.lerp(tz, Mth.lerp(tx, a, b), Mth.lerp(tx, c, d));
    }

    private static int mixWhite(int c, float k) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        r = (int) (r + (255 - r) * k);
        g = (int) (g + (255 - g) * k);
        b = (int) (b + (255 - b) * k);
        return (r << 16) | (g << 8) | b;
    }

    /** How lit the patch is: daylight by day, lamps and torches always, a faint glow of its own in the dark. */
    private static void light(ClientLevel level, Patch q) {
        BlockPos pos = BlockPos.containing(q.x, q.y + 0.3, q.z);
        q.blk = level.getBrightness(LightLayer.BLOCK, pos) / 15F;
        q.sky = level.getBrightness(LightLayer.SKY, pos) / 15F;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || patches.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float pt = mc.isPaused() ? 0 : e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        // Daylight: the vanilla sky's (0.2 at night .. 1 by day), darker still on the mod's nights.
        float day = mc.level.getSkyDarken(pt);
        float dark = Gloom.darkness(pt);
        float dayLight = Mth.clamp((day - 0.2F) / 0.8F, 0, 1) * (1 - 0.75F * dark);
        float s = setting();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture(mc));
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        // position_tex_color: no alpha cut-off, so the thin edges of the mist stay (the lightmapped shaders drop alpha under 0.1).
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = e.getPoseStack().last().pose();
        for (Patch q : patches) {
            float t = q.t + pt;
            float env = Mth.clamp(Math.min(t / 90F, (q.life - t) / 90F), 0, 1);
            if (q.kind == SAND) env = Mth.clamp(Math.min(t / 30F, (q.life - t) / 40F), 0, 1);
            env = env * env * (3 - 2 * env);
            double x = q.x + q.vx * pt, z = q.z + q.vz * pt;
            double dx = x - cam.x, dz = z - cam.z;
            float dist = (float) Math.sqrt(dx * dx + dz * dz);
            float far = Mth.clamp(1 - (dist - RANGE * 0.55F) / (RANGE * 0.45F), 0, 1);
            float a = q.alpha * env * far * (0.55F + 0.45F * s);
            if (a < 0.005F) continue;
            // Lit by the day, by lamps near it, and never quite black: pale mist still shows a little at night.
            float lit = Math.max(0.5F, Math.max(dayLight * (0.55F + 0.45F * q.sky), q.blk * q.blk * 0.85F));
            float r = q.r * lit, g = q.g * lit, b = q.b * lit;
            if (q.kind == SAND) {
                sheet(bb, m, cam, x, q.y + 0.04, z, q.size, q.rot, q.variant + 4, r, g, b, a, q);
                sheet(bb, m, cam, x, q.y + 0.22, z, q.size * 0.8F, q.rot + 0.3F, (q.variant + 1) % 4 + 4, r, g, b, a * 0.6F, q);
            } else {
                float sway = 0.04F * Mth.sin(t * 0.02F + q.seed);
                // Two or three sheets, a little apart, so it has some depth and does not look like a decal on the floor.
                sheet(bb, m, cam, x, q.y + 0.12, z, q.size, q.rot, q.variant, r, g, b, a * 0.6F, q);
                sheet(bb, m, cam, x + sway, q.y + 0.45, z - sway, q.size * 0.9F, -q.rot * 0.7F + 1.3F, (q.variant + 1) % 4, r, g, b, a * 0.8F, q);
                // The top sheet only near the player: far off it adds little but costs as much to draw.
                if (dist < RANGE * 0.55F)
                    sheet(bb, m, cam, x - sway, q.y + 0.85, z + sway, q.size * 0.7F, q.rot * 1.4F + 2.1F, (q.variant + 2) % 4, r, g, b, a * 0.5F, q);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** One flat sheet of mist, square, turned by rot, as 2 x 2 pieces so it can thin away where the ground ends. variant 0..3 mist, 4..7 sand. */
    private static void sheet(BufferBuilder bb, Matrix4f m, Vec3 cam, double x, double y, double z, float size, float rot, int variant,
                              float r, float g, float b, float a, Patch q) {
        float h = size / 2, c = Mth.cos(rot), s = Mth.sin(rot), ph = q.size / 2;
        float ox = (float) (x - cam.x), oy = (float) (y - cam.y), oz = (float) (z - cam.z);
        // Fade a sheet out when the eye comes down close to it (lying flat, or standing in a dip).
        a *= Mth.clamp(Math.abs(oy) / 0.6F, 0, 1);
        if (a < 0.004F) return;
        float u0 = (variant % 4) * 0.25F, v0 = variant < 4 ? 0 : 0.5F;
        float[] px = new float[9], pz = new float[9], al = new float[9];
        for (int gz = 0; gz < 3; gz++) {
            for (int gx = 0; gx < 3; gx++) {
                int i = gz * 3 + gx;
                float lx = (gx - 1) * h, lz = (gz - 1) * h;
                px[i] = lx * c - lz * s;
                pz[i] = lx * s + lz * c;
                float wx = (float) (x + px[i] - q.x), wz = (float) (z + pz[i] - q.z);
                al[i] = a * maskAt(q, wx / ph, wz / ph);
            }
        }
        for (int gz = 0; gz < 2; gz++) {
            for (int gx = 0; gx < 2; gx++) {
                int[] k = {gz * 3 + gx, gz * 3 + gx + 1, gz * 3 + 3 + gx + 1, gz * 3 + 3 + gx};
                if (al[k[0]] + al[k[1]] + al[k[2]] + al[k[3]] < 0.004F) continue;
                for (int i : k) {
                    float u = u0 + (i % 3) * 0.125F, v = v0 + (i / 3) * 0.25F;
                    bb.vertex(m, ox + px[i], oy, oz + pz[i]).uv(u, v).color(r, g, b, al[i]).endVertex();
                }
            }
        }
    }

    /** The mist and sand pictures, made once: four soft clouds over four streaky drifts, 256 x 128. */
    private static ResourceLocation texture(Minecraft mc) {
        if (tex != null) return tex;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, 256, 128, false);
        RandomSource r = RandomSource.create(9071);
        for (int v = 0; v < 8; v++) {
            boolean sand = v >= 4;
            int ox = (v % 4) * 64, oy = sand ? 64 : 0;
            float[] blobs = new float[sand ? 36 : 30];
            for (int i = 0; i < blobs.length; i += 3) {
                double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * 0.30;
                blobs[i] = (float) (0.5 + Math.cos(a) * d * (sand ? 1.4 : 1));
                blobs[i + 1] = (float) (0.5 + Math.sin(a) * d * (sand ? 0.45 : 1));
                blobs[i + 2] = sand ? 0.05F + r.nextFloat() * 0.05F : 0.10F + r.nextFloat() * 0.10F;
            }
            for (int py = 0; py < 64; py++) {
                for (int px = 0; px < 64; px++) {
                    float u = (px + 0.5F) / 64, w = (py + 0.5F) / 64, sum = 0;
                    for (int i = 0; i < blobs.length; i += 3) {
                        float dx = (u - blobs[i]) / (sand ? 2.2F : 1), dy = w - blobs[i + 1], rr = blobs[i + 2];
                        sum += (float) Math.exp(-(dx * dx + dy * dy) / (rr * rr));
                    }
                    // Fine noise breaks it into wisps.
                    float n = noise(ox + px * (sand ? 0.6F : 1), oy + py * (sand ? 3F : 1), 0.11F) * 0.6F + noise(px + 300, py + 300 + v * 64, 0.31F) * 0.4F;
                    float edge = Mth.clamp((0.5F - (float) Math.sqrt((u - 0.5) * (u - 0.5) + (w - 0.5) * (w - 0.5))) / 0.38F, 0, 1);
                    float wisp = Mth.clamp((n - 0.30F) * 1.7F, 0, 1);
                    float alpha = Mth.clamp(sum * 0.75F * wisp, 0, 1) * edge * edge * (3 - 2 * edge);
                    int al = (int) (Mth.clamp(alpha, 0, 1) * 255);
                    img.setPixelRGBA(ox + px, oy + py, (al << 24) | 0xFFFFFF);
                }
            }
        }
        tex = mc.getTextureManager().register("nightblock_ground_mist", new DynamicTexture(img));
        return tex;
    }

    /** Smooth value noise, 0..1. */
    private static float noise(float x, float y, float f) {
        x *= f;
        y *= f;
        int ix = Mth.floor(x), iy = Mth.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        float a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
        return Mth.lerp(fy, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535F;
    }
}
