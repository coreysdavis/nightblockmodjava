package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Client: the gear's key (X), the moving on lines and ropes, and all that is seen of it - the lines, the ropes, the tool
 * on the belt and in the hand, its icon beside the hotbar (0.140.0, see Gear).
 */
public final class GearClient {
    private GearClient() {}

    static final KeyMapping KEY = new KeyMapping("key.nightblock.gear", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.nightblock");
    private static final ResourceLocation HANG = new ResourceLocation(Nightblock.MODID, "gear_hang");
    private static final int ROPE = 0x6B5A3E, WIRE = 0x3A4046, GREEN = 0x7CFFB0, TEAL = 0x59E0D0;

    /** A rope that is out: thrown, holding, and coming back. */
    private static final class Rope {
        Vec3 at;
        /** Pulls; does not pull and comes straight back; is only the kick of a launcher. */
        boolean pulls, kick;
        int age, back = -1;
    }

    private static final class Ride {
        Vec3 from, to;
        float speed;
        /** Blocks along the line, now and a tick ago; for riders who are not me, read off where they are. */
        double s, was, v = 0.12;
        int age;
    }

    private static final Map<Integer, Rope> ROPES = new HashMap<>();
    private static final Map<Integer, Ride> RIDES = new HashMap<>();
    private static Map<UUID, Integer> worn = Map.of();
    private static List<Net.GearLine> lines = List.of();

    // what I wear: the active slot's tool and its clock; the passive slot's gear and its one number (Gear.tick)
    private static int kind, charges = -1, most, total = 1;
    private static int pkind, pUsed, pTotal;
    private static float left;
    private static int flash;
    /** Counts down from 14 after the tool was used: the kick. */
    private static int shown;
    /** In hand for so many ticks; the slot to go back to; Use or Attack was pressed, and was down a tick ago; how often it was drawn. */
    private static int out, had, draws;
    private static boolean pressed, downWas;

    // my own rope
    private static Vec3 pullTo;
    private static float pullSpeed;
    private static int pullAge, stuck, climb;
    private static Vec3 climbWay = Vec3.ZERO;
    private static boolean jumpWas;

    static void init() {
        MinecraftForge.EVENT_BUS.register(GearClient.class);
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(HANG, 40, p -> new ModifierLayer<>());
    }

    static void keys(RegisterKeyMappingsEvent e) {
        e.register(KEY);
    }

    // ------------------------------------------------------------------ from the server

    static void all(Net.GearAll m) {
        Map<UUID, Integer> w = new HashMap<>();
        for (Net.GearWorn x : m.worn()) w.put(x.who(), x.kind());
        worn = w;
        lines = m.lines();
    }

    static void state(Net.GearState m) {
        boolean waiting = left > 0 && charges < 0 || charges == 0;
        kind = m.kind();
        boolean more = m.charges() > charges && charges >= 0 && m.charges() >= 0;
        charges = m.charges();
        most = m.most();
        left = m.left();
        total = Math.max(1, m.total());
        pkind = m.passive();
        pUsed = m.pUsed();
        pTotal = m.pTotal();
        if (pkind == Gear.Kind.FRAME.ordinal() + 1) GearSlots.clientFrame = pTotal;
        if (more || waiting && left <= 0) ready();
    }

    private static void ready() {
        flash = 10;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) sound(p, "gear_ready", 0.35F, 1F);
    }

    private static void sound(LocalPlayer p, String key, float volume, float pitch) {
        SoundEvent e = Sfx.event(key);
        if (e != null) p.playSound(e, volume, pitch);
    }

    static void hook(Net.GearHook m) {
        Minecraft mc = Minecraft.getInstance();
        boolean me = mc.player != null && mc.player.getId() == m.who();
        Rope r = new Rope();
        r.at = new Vec3(m.at());
        r.pulls = m.speed() > 0;
        r.kick = m.speed() < 0;
        ROPES.put(m.who(), r);
        if (!me) return;
        shown = 14;
        if (!r.pulls) return;
        RIDES.remove(m.who());
        pullTo = new Vec3(m.to());
        pullSpeed = m.speed();
        pullAge = stuck = climb = 0;
        jumpWas = true;
        loop(mc.player, "gear_hook_reel", () -> pullTo != null);
    }

    static void ride(Net.GearRide m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean me = mc.player != null && mc.player.getId() == m.who();
        Entity who = mc.level.getEntity(m.who());
        if (m.speed() <= 0) {
            // Mine has ended here already, unless the server cut it short.
            if (RIDES.remove(m.who()) != null && who instanceof AbstractClientPlayer p) hang(p, false);
            Rope r = ROPES.get(m.who());
            if (r != null && r.back < 0) r.back = 0;
            if (me) pullTo = null;
            return;
        }
        Ride r = new Ride();
        r.from = new Vec3(m.from());
        r.to = new Vec3(m.to());
        r.speed = m.speed();
        RIDES.put(m.who(), r);
        if (me) {
            pullTo = null;
            jumpWas = true;
        }
        if (who instanceof AbstractClientPlayer p) {
            hang(p, true);
            loop(p, "gear_zip_ride", () -> RIDES.get(m.who()) == r);
        }
    }

    @SuppressWarnings("unchecked")
    private static void hang(AbstractClientPlayer p, boolean on) {
        IAnimation a = PlayerAnimationAccess.getPlayerAssociatedData(p).get(HANG);
        if (!(a instanceof ModifierLayer<?> l)) return;
        KeyframeAnimation k = on ? PlayerAnimationRegistry.getAnimation(HANG) : null;
        ((ModifierLayer<IAnimation>) l).setAnimation(k == null ? null : new KeyframeAnimationPlayer(k));
    }

    // ------------------------------------------------------------------ sounds that last as long as the ride

    private static void loop(Player p, String key, java.util.function.BooleanSupplier on) {
        SoundEvent e = Sfx.event(key);
        if (e != null) Minecraft.getInstance().getSoundManager().play(new Loop(p, e, on));
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final Player p;
        private final java.util.function.BooleanSupplier on;
        private Vec3 was;

        Loop(Player p, SoundEvent e, java.util.function.BooleanSupplier on) {
            super(e, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.p = p;
            this.on = on;
            looping = true;
            delay = 0;
            volume = 0.3F;
            pitch = 0.8F;
            was = p.position();
            x = p.getX();
            y = p.getY();
            z = p.getZ();
        }

        @Override
        public void tick() {
            if (p.isRemoved() || !on.getAsBoolean()) {
                volume -= 0.25F;
                if (volume <= 0 || p.isRemoved()) stop();
                return;
            }
            // The faster, the louder and the higher.
            float v = (float) Math.min(1.2, p.position().distanceTo(was));
            was = p.position();
            x = p.getX();
            y = p.getY() + 2;
            z = p.getZ();
            volume = Mth.lerp(0.3F, volume, 0.35F + 0.55F * v);
            pitch = Mth.lerp(0.2F, pitch, 0.75F + 0.45F * v);
        }
    }

    // ------------------------------------------------------------------ moving

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            if (e.phase == TickEvent.Phase.END && (!ROPES.isEmpty() || !RIDES.isEmpty() || kind != 0 || pkind != 0 || !lines.isEmpty())) {
                ROPES.clear();
                RIDES.clear();
                pullTo = null;
                kind = pkind = 0;
                WornHook.mine = false;
                RopeHook.clientOn = false;
                worn = Map.of();
                lines = List.of();
            }
            return;
        }
        if (mc.isPaused()) return;
        WornHook.mine = pkind == Gear.Kind.BOOTS.ordinal() + 1;
        if (e.phase == TickEvent.Phase.START) {
            // Before the player's own tick: this is how far the coming step goes.
            boolean jump = mc.screen == null && mc.options.keyJump.isDown(), off = jump && !jumpWas || mc.screen == null && mc.options.keyShift.isDown();
            jumpWas = jump;
            Ride r = RIDES.get(p.getId());
            if (r != null) slide(p, r, off, jump);
            else if (pullTo != null) reel(p, off, jump);
            else if (climb > 0) climb(p);
            RopeHook.clientOn = RIDES.containsKey(p.getId()) || pullTo != null;
            return;
        }
        while (KEY.consumeClick()) if (mc.screen == null && !p.isSpectator()) {
            if (Gear.drawn(p)) p.getInventory().selected = had;
            else if (kind != 0) draw(mc, p);
            else p.displayClientMessage(net.minecraft.network.chat.Component.literal("Nothing in your active slot: put a tool there in your inventory"), true);
        }
        boolean down = mc.options.keyUse.isDown() || mc.options.keyAttack.isDown();
        if (Gear.drawn(p)) {
            out++;
            if (pressed && !downWas && mc.screen == null) Net.CHANNEL.sendToServer(new Net.GearKey((byte) 1));
        } else out = 0;
        pressed = false;
        downWas = down;
        if (left > 0) {
            left--;
            if (left <= 0 && charges < 0) ready();
        }
        if (flash > 0) flash--;
        BellClient.tick(mc, p, pkind == Gear.Kind.BELL.ordinal() + 1 ? pTotal : 0);
        if (shown > 0 && pullTo == null) shown--;
        ROPES.entrySet().removeIf(x -> {
            Rope o = x.getValue();
            o.age++;
            if (o.kick) return o.age > 6;
            if (!o.pulls && o.back < 0 && o.age > 5) o.back = 0;
            if (o.back >= 0) o.back++;
            return o.back > 5 || o.age > 200;
        });
        RIDES.entrySet().removeIf(x -> {
            Ride r = x.getValue();
            r.age++;
            if (x.getKey() == p.getId()) return false;
            Entity who = mc.level.getEntity(x.getKey());
            if (who == null) return r.age > 600;
            r.was = r.s;
            r.s = along(r, who.position().add(0, Gear.HANG, 0));
            return false;
        });
    }

    // ------------------------------------------------------------------ taking it in hand

    private static java.lang.reflect.Field carried;

    private static void draw(Minecraft mc, LocalPlayer p) {
        if (p.getInventory().selected < Gear.SLOT) had = p.getInventory().selected;
        Net.CHANNEL.sendToServer(new Net.GearKey((byte) 2));
        p.stopUsingItem();
        p.getInventory().selected = Gear.SLOT;
        out = 0;
        try {
            // The server has just been told in our own way; the game's own message is refused for a slot past the hotbar.
            if (carried == null) carried = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.client.multiplayer.MultiPlayerGameMode.class, "f_105200_");
            carried.setInt(mc.gameMode, Gear.SLOT);
        } catch (Exception e) {
            Nightblock.LOG.warn("Nightblock: gear slot: {}", e.toString());
        }
        if (draws++ < 3) p.displayClientMessage(net.minecraft.network.chat.Component.literal("Click to use it. Mouse wheel or a number key puts it away."), true);
    }

    /** The wheel leads back to what was in hand before. */
    @SubscribeEvent
    public static void onWheel(net.minecraftforge.client.event.InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !Gear.drawn(mc.player) || e.getScrollDelta() == 0) return;
        mc.player.getInventory().selected = had;
        e.setCanceled(true);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> USABLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, new ResourceLocation("tacz", "interact_key/whitelist"));

    /** Either button uses the tool, but Use at a stand, a post, a chest or a door is meant for that. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onClick(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !Gear.drawn(mc.player)) return;
        if (e.isUseItem() && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b && b.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var st = mc.level.getBlockState(b.getBlockPos());
            if (st.is(USABLE) || st.getMenuProvider(mc.level, b.getBlockPos()) != null) return;
        }
        e.setCanceled(true);
        e.setSwingHand(false);
        if (!e.isPickBlock() && !FKey.holding()) pressed = true;
    }

    private static double along(Ride r, Vec3 at) {
        Vec3 d = r.to.subtract(r.from);
        double len = d.length();
        return Mth.clamp(at.subtract(r.from).dot(d) / len, 0, len);
    }

    private static void letGo(LocalPlayer p) {
        Net.CHANNEL.sendToServer(new Net.GearKey((byte) 0));
        Rope r = ROPES.get(p.getId());
        if (r != null && r.back < 0) r.back = 0;
        pullTo = null;
        if (RIDES.remove(p.getId()) != null) hang(p, false);
    }

    /** One tick on the line: hanging under where the wheel is now. */
    private static void slide(LocalPlayer p, Ride r, boolean off, boolean jump) {
        Vec3 d = r.to.subtract(r.from), way = d.normalize();
        double len = d.length();
        if (off) {
            letGo(p);
            p.setDeltaMovement(way.scale(r.v * 0.8).add(0, jump ? 0.42 : 0, 0));
            return;
        }
        r.v = Math.min(r.speed, r.v + 0.05);
        // The brakes, over the last blocks.
        double v = Math.min(r.v, 0.16 + (len - r.s) * 0.14);
        r.was = r.s;
        r.s += v;
        if (r.s >= len - 0.1) {
            // Right over the post, so that they stand on its ground however near the edge it is.
            letGo(p);
            p.setDeltaMovement(way.x * 0.07, 0, way.z * 0.07);
            return;
        }
        Vec3 step = r.from.add(way.scale(r.s)).add(0, -Gear.HANG, 0).subtract(p.position());
        if (step.lengthSqr() > 25) {                 // something holds them back
            letGo(p);
            return;
        }
        double n = step.length();
        p.setDeltaMovement(n > 1.4 ? step.scale(1.4 / n) : step);
    }

    /** One tick on the rope: faster and faster to where it bit, then up over the edge. */
    private static void reel(LocalPlayer p, boolean off, boolean jump) {
        pullAge++;
        Vec3 to = pullTo.subtract(p.position());
        double n = to.length();
        if (off) {
            letGo(p);
            if (jump) p.setDeltaMovement(p.getDeltaMovement().add(0, 0.35, 0));
            return;
        }
        if (pullAge < 3) return;                     // the claw is on its way
        double moved = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo).length();
        stuck = pullAge > 6 && moved < 0.08 ? stuck + 1 : 0;
        if (n < 1.0 || stuck > 3) {
            boolean wall = p.horizontalCollision || pullTo.y < ropeEnd(p).y - 0.5;
            climbWay = new Vec3(to.x, 0, to.z).normalize();
            Vec3 end = ropeEnd(p).subtract(p.position());
            if (end.x * end.x + end.z * end.z > 0.01) climbWay = new Vec3(end.x, 0, end.z).normalize();
            letGo(p);
            if (wall) climb = 16;
            else p.setDeltaMovement(p.getDeltaMovement().scale(0.35));
            return;
        }
        double v = Math.min(Math.min(pullSpeed, 0.3 + (pullAge - 3) * 0.14), Math.max(0.3, n));
        p.setDeltaMovement(to.scale(v / n));
    }

    private static Vec3 ropeEnd(LocalPlayer p) {
        Rope r = ROPES.get(p.getId());
        return r == null ? p.position() : r.at;
    }

    /** At a wall: up it for as long as it is there (sixteen ticks at most), then a step in over the edge. */
    private static void climb(LocalPlayer p) {
        climb--;
        Vec3 ahead = climbWay.scale(0.45);
        boolean wall = !p.level().noCollision(p, p.getBoundingBox().move(ahead.x, 0, ahead.z));
        boolean roof = !p.level().noCollision(p, p.getBoundingBox().move(0, 0.4, 0));
        if (roof && wall) {
            climb = 0;
            return;
        }
        if (wall) p.setDeltaMovement(climbWay.x * 0.05, 0.36, climbWay.z * 0.05);
        else {
            p.setDeltaMovement(climbWay.x * 0.26, 0.12, climbWay.z * 0.26);
            climb = 0;
        }
    }

    // ------------------------------------------------------------------ what is seen in the world

    static ItemStack stack(int kind) {
        return kind <= 0 || kind > ModContent.GEAR.size() ? ItemStack.EMPTY : new ItemStack(ModContent.GEAR.get(kind - 1).get());
    }

    private static int light(Minecraft mc, Vec3 at) {
        return LevelRenderer.getLightColor(mc.level, BlockPos.containing(at));
    }

    /** A cord of this colour in the light of the place, from a to b, hanging through a little. */
    static void cord(MultiBufferSource.BufferSource buf, Matrix4f m, Minecraft mc, Vec3 a, Vec3 b, float w, int rgb, double sag, int parts) {
        Vec3 way = b.subtract(a).normalize(), side = Math.abs(way.y) > 0.98 ? new Vec3(1, 0, 0) : way.cross(new Vec3(0, 1, 0)).normalize(), over = side.cross(way);
        for (Vec3 x : new Vec3[]{side.add(over).scale(w * 0.71), side.subtract(over).scale(w * 0.71)}) {
            VertexConsumer v = buf.getBuffer(RenderType.leash());
            for (int i = 0; i <= parts; i++) {
                double t = i / (double) parts;
                Vec3 at = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
                float k = i % 2 == 0 ? 1F : 0.72F;
                int l = light(mc, at);
                float re = (rgb >> 16 & 255) / 255F * k, g = (rgb >> 8 & 255) / 255F * k, bl = (rgb & 255) / 255F * k;
                v.vertex(m, (float) (at.x - x.x), (float) (at.y - x.y), (float) (at.z - x.z)).color(re, g, bl, 1F).uv2(l).endVertex();
                v.vertex(m, (float) (at.x + x.x), (float) (at.y + x.y), (float) (at.z + x.z)).color(re, g, bl, 1F).uv2(l).endVertex();
            }
            buf.endBatch(RenderType.leash());
        }
    }

    private static void item(PoseStack pose, MultiBufferSource buf, Minecraft mc, ItemStack st, Vec3 at, Vec3 way, float size) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(-way.x, -way.z))));
        pose.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.asin(Mth.clamp(way.y, -1, 1)))));
        pose.scale(size, size, size);
        mc.getItemRenderer().renderStatic(st, ItemDisplayContext.NONE, light(mc, at), OverlayTexture.NO_OVERLAY, pose, buf, mc.level, 0);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || lines.isEmpty() && ROPES.isEmpty() && RIDES.isEmpty()) return;
        Vec3 eye = e.getCamera().getPosition();
        float part = e.getPartialTick();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        Matrix4f m = pose.last().pose();
        double far = 192 * 192;
        for (Net.GearLine l : lines) {
            Vec3 a = new Vec3(l.a()), b = new Vec3(l.b());
            if (Math.min(a.distanceToSqr(eye), b.distanceToSqr(eye)) > far) continue;
            cord(buf, m, mc, a, b, 0.035F, WIRE, 0, (int) Math.max(4, a.distanceTo(b)));
        }
        for (Map.Entry<Integer, Rope> x : ROPES.entrySet()) {
            Rope r = x.getValue();
            if (r.kick || !(mc.level.getEntity(x.getKey()) instanceof Player p)) continue;
            Vec3 hand = hand(mc, e, p, part);
            float out = r.back >= 0 ? 1 - Math.min(1, (r.back + part) / 5F) : Math.min(1, (r.age + part) / 3F);
            Vec3 tip = hand.lerp(r.at, out);
            double len = tip.distanceTo(hand);
            if (len < 0.3) continue;
            cord(buf, m, mc, hand, tip, 0.022F, ROPE, r.pulls && r.back < 0 && r.age > 3 ? 0 : len * 0.04, 12);
            item(pose, buf, mc, new ItemStack(ModContent.GEAR_CLAW.get()), tip, r.at.subtract(hand).normalize(), 0.7F);
        }
        for (Map.Entry<Integer, Ride> x : RIDES.entrySet()) {
            Ride r = x.getValue();
            Vec3 way = r.to.subtract(r.from).normalize();
            item(pose, buf, mc, new ItemStack(ModContent.GEAR_TROLLEY.get()), r.from.add(way.scale(Mth.lerp(part, r.was, r.s))), way, 0.8F);
        }
        buf.endBatch();
        // A bead of light runs along every line, both ways, so it can be found in the dark.
        VertexConsumer g = buf.getBuffer(RenderType.lightning());
        for (Net.GearLine l : lines) {
            Vec3 a = new Vec3(l.a()), b = new Vec3(l.b());
            if (Math.min(a.distanceToSqr(eye), b.distanceToSqr(eye)) > far) continue;
            double len = a.distanceTo(b), t = ((mc.level.getGameTime() % 1200 + part) * 0.35 % (2 * len)) / len;
            if (t > 1) t = 2 - t;
            Vec3 w = b.subtract(a).scale(0.45 / len), c = a.lerp(b, t);
            ShotFx.line(g, m, a, b, 0.03F, TEAL, 0.16F, 0.16F);
            ShotFx.line(g, m, c.subtract(w), c.add(w), 0.055F, TEAL, 0.9F, 0.9F);
        }
        buf.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /** Where the rope comes out: beside my view, or at the right side of someone else. */
    private static Vec3 hand(Minecraft mc, RenderLevelStageEvent e, Player p, float part) {
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) {
            double side = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? -0.36 : 0.36;
            Vec3 left = new Vec3(e.getCamera().getLeftVector()), up = new Vec3(e.getCamera().getUpVector()), on = new Vec3(e.getCamera().getLookVector());
            return e.getCamera().getPosition().add(left.scale(side)).add(up.scale(-0.27)).add(on.scale(0.75));
        }
        float yaw = Mth.lerp(part, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
        return p.getPosition(part).add(-Math.cos(yaw) * 0.38, p.getBbHeight() * 0.62, -Math.sin(yaw) * 0.38);
    }

    // ------------------------------------------------------------------ on the belt, in the hand

    static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new Belt(r));
    }

    static boolean inHand(Player p) {
        if (p == Minecraft.getInstance().player) return Gear.drawn(p);
        Integer k = worn.get(p.getUUID());
        return k != null && (k & 64) != 0;
    }

    /** Held out in both hands, like a crossbow. */
    @SubscribeEvent
    public static void onPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
        if (!inHand(e.getEntity()) || e.getEntity().isSpectator()) return;
        var pose = net.minecraft.client.model.HumanoidModel.ArmPose.CROSSBOW_HOLD;
        if (e.getEntity().getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT) e.getRenderer().getModel().rightArmPose = pose;
        else e.getRenderer().getModel().leftArmPose = pose;
    }

    /** The tool in the hand that holds it out, or across the small of the back, for everyone to see who has which. */
    private static final class Belt extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Belt(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r) {
            super(r);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p, float a, float b, float part, float c, float d, float f) {
            Integer k = worn.get(p.getUUID());
            if (k == null || k == 0 || p.isInvisible() || p.isSpectator()) return;
            int pk = (k >> 8) & 31;
            if (pk > 0 && pk <= Gear.Kind.values().length) {              // the passive slot's gear, where it is worn
                pose.pushPose();
                worn(Gear.Kind.values()[pk - 1], pose, buf, light, p);
                pose.popPose();
            }
            if ((k & 32) != 0) {                                      // a Death Mask, over their own face
                pose.pushPose();
                getParentModel().head.translateAndRotate(pose);
                pose.translate(0, -0.25, -0.3);
                pose.mulPose(Axis.ZP.rotationDegrees(180));
                pose.scale(0.62F, 0.62F, 0.9F);
                Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(Wares.DEATH_MASK.get()), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buf, p.level(), 0);
                pose.popPose();
            }
            if ((k & 31) == 0) return;
            pose.pushPose();
            if (inHand(p)) {
                boolean right = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
                getParentModel().translateToHand(p.getMainArm(), pose);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate(right ? 0.0625 : -0.0625, 0.1, -0.7);
                pose.scale(0.75F, 0.75F, 0.75F);
                Minecraft.getInstance().getItemRenderer().renderStatic(stack(k & 31), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buf, p.level(), 0);
                pose.popPose();
                return;
            }
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, 0.52, pk == Gear.Kind.FRAME.ordinal() + 1 ? 0.5 : 0.24);          // over the frame, if one is worn
            pose.mulPose(Axis.ZP.rotationDegrees(180 + 14));
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.scale(0.62F, 0.62F, 0.62F);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack(k & 31), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buf, p.level(), 0);
            pose.popPose();
        }

        /** Boots on the feet, the frame on the back, the bell at the hip. */
        private void worn(Gear.Kind k, PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p) {
            if (k == Gear.Kind.BOOTS) {
                for (var leg : new net.minecraft.client.model.geom.ModelPart[]{getParentModel().rightLeg, getParentModel().leftLeg}) {
                    pose.pushPose();
                    leg.translateAndRotate(pose);
                    pose.translate(0, 0.5, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(180));
                    pose.mulPose(Axis.YP.rotationDegrees(180));
                    pose.scale(0.5F, 0.5F, 0.5F);
                    show(new ItemStack(ModContent.GEAR_BOOT.get()), pose, buf, light, p);
                    pose.popPose();
                }
                return;
            }
            getParentModel().body.translateAndRotate(pose);
            if (k == Gear.Kind.FRAME) pose.translate(0, 0.36, 0.33);
            else {
                pose.translate(-0.3, 0.82, 0);
                pose.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(getParentModel().rightLeg.xRot) * 0.35F));
            }
            pose.mulPose(Axis.XP.rotationDegrees(180));
            float size = k == Gear.Kind.FRAME ? 0.78F : 0.4F;
            pose.scale(size, size, size);
            show(stack(k.ordinal() + 1), pose, buf, light, p);
        }
    }

    private static void show(ItemStack st, PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p) {
        Minecraft.getInstance().getItemRenderer().renderStatic(st, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buf, p.level(), 0);
    }

    /** The launcher in the main hand, in place of the empty hand the game sees there. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onHand(RenderHandEvent e) {
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || kind == 0) return;
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || !Gear.drawn(me) || MeleeClient.quick()) return;
        e.setCanceled(true);
        int side = me.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
        float f = e.getPartialTick(), since = 14 - shown + f, up = Math.min(1, (out + f) / 5F);
        float kick = pullTo != null ? 0.02F * Mth.sin((pullAge + f) * 2.1F) : shown <= 0 ? 0 : Math.max(0, 1 - since / 5F) * 0.12F;
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(0.34 * side, -0.235 - 0.5 * (1 - up) * (1 - up), -0.72 + kick);
        pose.mulPose(Axis.YP.rotationDegrees(6 * side));
        pose.mulPose(Axis.XP.rotationDegrees(4 + kick * 90));
        pose.scale(0.42F, 0.42F, 0.42F);
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(stack(kind), ItemDisplayContext.NONE, e.getPackedLight(), OverlayTexture.NO_OVERLAY, pose, e.getMultiBufferSource(), mc.level, 0);
        pose.popPose();
    }

    // ------------------------------------------------------------------ beside the hotbar

    /** While the tool is in hand the frame of the chosen slot is around its box: the hotbar draws its own out of sight. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onHotbar(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && Gear.drawn(p) && e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id())) p.getInventory().selected = FAR;
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onHotbarDone(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getInventory().selected == FAR) p.getInventory().selected = Gear.SLOT;
    }

    private static final int FAR = 1000;

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == 0 && pkind == 0 || mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        GuiGraphics g = e.getGuiGraphics();
        // Left of the hotbar, clear of the off-hand's slot: the active tool, and left of it the passive gear.
        int x = g.guiWidth() / 2 - 91 - 26 - (mc.player.getOffhandItem().isEmpty() ? 0 : 29), y = g.guiHeight() - 25;
        if (pkind != 0) passiveBox(g, mc, kind == 0 ? x : x - 25, y, e.getPartialTick());
        if (kind == 0) return;
        int foam = kind == Gear.Kind.PADS.ordinal() + 1 ? Gear.softShots(mc.player) : 0;      // 0.181.1: shots of soft blocks carried
        boolean ready = foam > 0 || (charges < 0 ? left <= 0 : charges > 0);
        g.fill(x, y, x + 22, y + 22, 0x90101418);
        int edge = flash > 0 ? 0xFFFFFFFF : ready ? 0xFF59E0D0 : 0xFF4A5056;
        g.renderOutline(x, y, 22, 22, edge);
        if (Gear.drawn(mc.player)) {
            g.renderOutline(x - 1, y - 1, 24, 24, 0xFFFFFFFF);
            g.renderOutline(x - 2, y - 2, 26, 26, 0xFF202428);
        }
        g.renderItem(stack(kind), x + 3, y + 3);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (left > 0) {
            int h = Mth.clamp(Math.round(20F * left / total), 0, 20);
            g.fill(x + 1, y + 21 - h, x + 21, y + 21, ready ? 0x50000000 : 0xA0000000);
            if (!ready) g.drawCenteredString(mc.font, Integer.toString((int) Math.ceil(left / 20F)), x + 11, y + 7, 0xFFFFFF);
        }
        if (foam > 0) {
            // fed with soft blocks: how many shots they make, instead of the charges
            String n = foam > 99 ? "99+" : Integer.toString(foam);
            g.drawString(mc.font, n, x + 21 - mc.font.width(n), y + 13, 0xFFD8DC9C, true);
        } else if (charges >= 0) for (int i = 0; i < most; i++) g.fill(x + 3 + i * 6, y + 18, x + 7 + i * 6, y + 20, i < charges ? 0xFF7CFFB0 : 0xFF30383C);
        String key = KEY.getTranslatedKeyMessage().getString().toUpperCase();
        g.pose().translate(x + 11, y - 9, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.drawCenteredString(mc.font, key, 0, 0, ready ? 0xFFFFFF : 0x909498);
        g.pose().popPose();
    }

    /** The passive slot's gear: a quieter box with no key over it, as it needs none. The frame shows how full it is. */
    private static void passiveBox(GuiGraphics g, Minecraft mc, int x, int y, float part) {
        g.fill(x, y, x + 22, y + 22, 0x70101418);
        g.renderOutline(x, y, 22, 22, 0xFF3A4046);
        if (pkind == Gear.Kind.BELL.ordinal() + 1) BellClient.icon(g, stack(pkind), x, y, part);
        else g.renderItem(stack(pkind), x + 3, y + 3);
        if (pkind == Gear.Kind.FRAME.ordinal() + 1) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            int fill = Mth.clamp(Math.round(18F * pUsed / Math.max(1, pTotal)), pUsed > 0 ? 1 : 0, 18);
            g.fill(x + 2, y + 18, x + 20, y + 20, 0xFF30383C);
            g.fill(x + 2, y + 18, x + 2 + fill, y + 20, pUsed >= pTotal ? 0xFFFF6A4A : 0xFF7CFFB0);
            g.pose().popPose();
        }
    }

    /** Emeralds in the purse this player wears, for the count in the corner. */
    static int purse() {
        return pkind == Gear.Kind.PURSE.ordinal() + 1 ? pTotal : 0;
    }

    /** For the test driver. */
    public static String debugState() {
        return "drawn=" + (Minecraft.getInstance().player != null && Gear.drawn(Minecraft.getInstance().player)) + " gear=" + kind + " passive=" + pkind + "/" + pUsed + "/" + pTotal + " left=" + (int) left + " charges=" + charges + " lines=" + lines.size() + " ropes=" + ROPES.size() + " rides=" + RIDES.size() + " pull=" + (pullTo != null) + " worn=" + worn.size() + " " + BellClient.state();
    }
}
