package dev.nightblock;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

/**
 * Client side of hold-to-revive. Never loaded on a dedicated server.
 * The revive key is TaCZ's interact key (F by default; the inventory key only if TaCZ is missing). It was the
 * inventory key (E) until 0.153.0, which opened the inventory too. While you stand at a downed teammate, holding it
 * revives them; everywhere else the key does what it always does.
 */
public final class ClientHooks {
    private ClientHooks() {}

    private static boolean near;
    private static boolean sentHeld;
    private static int hintTick;
    /** Set by a reach-around placement and kept while the use key stays held: holding right-click keeps bridging. */
    private static boolean bridging;
    /** The block behind the teammate in the crosshair that this tick's digging goes to, or null. */
    private static BlockHitResult digThrough;
    /** Minecraft.missTime: while above zero the game leaves the attack key alone for that tick. */
    private static Field missTime;
    private static boolean missTimeFailed;
    private static int throughDigTicks;
    private static int throughUses;

    static void init() {
        MinecraftForge.EVENT_BUS.register(ClientHooks.class);
    }

    private static boolean keysFreed;

    /**
     * Oculus (in the mod pack) binds R to "reload shaders" and O to the shader pack screen: the same keys as TaCZ's
     * reload and interact. Holding R to reload a gun reloaded the shader pack over and over, which crashes some
     * computers. Once per start, any shader key that shares its key with a TaCZ key is unbound and the options saved;
     * a shader key moved to a free key in Options > Controls stays where it was put.
     */
    private static void freeGunKeys(Minecraft mc) {
        keysFreed = true;
        if (mc.options == null) return;
        java.util.Set<InputConstants.Key> gunKeys = new java.util.HashSet<>();
        for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) {
            if (!k.isUnbound() && (k.getName().contains("tacz") || k.getCategory().contains("tacz"))) gunKeys.add(k.getKey());
        }
        boolean changed = false;
        for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) {
            String n = k.getName();
            if (!(n.startsWith("iris.") || n.startsWith("oculus.")) || k.isUnbound() || !gunKeys.contains(k.getKey())) continue;
            Nightblock.LOG.info("Nightblock: unbound the shader key {} ({}): TaCZ uses that key", n, k.getKey().getName());
            k.setKey(InputConstants.UNKNOWN);
            changed = true;
        }
        // Vanilla's achievements screen (nothing in Nightblock uses it) gives way to any of Nightblock's own keys put on
        // the same key, the flashlight above all (0.176.0: both were on L for someone).
        java.util.Set<InputConstants.Key> ours = new java.util.HashSet<>();
        for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) if (!k.isUnbound() && k.getName().startsWith("key.nightblock.")) ours.add(k.getKey());
        if (!mc.options.keyAdvancements.isUnbound() && ours.contains(mc.options.keyAdvancements.getKey())) {
            Nightblock.LOG.info("Nightblock: unbound the achievements key ({}): a Nightblock key uses it", mc.options.keyAdvancements.getKey().getName());
            mc.options.keyAdvancements.setKey(InputConstants.UNKNOWN);
            changed = true;
        }
        if (interactToF(mc)) changed = true;
        // 0.184.0: B throws a grenade (since 0.183.0); swap to off-hand (on B since 0.36) moves to Y, once, if it is still on B and the
        // grenade key is too, so somebody who chose their own keys keeps them.
        java.nio.file.Path bMarker = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("nightblock-keys-b.done");
        if (!java.nio.file.Files.exists(bMarker)) {
            InputConstants.Key b = InputConstants.getKey("key.keyboard.b");
            if (mc.options.keySwapOffhand.getKey().equals(b) && GrenadeClient.KEY.getKey().equals(b)) {
                mc.options.keySwapOffhand.setKey(InputConstants.getKey("key.keyboard.y"));
                Nightblock.LOG.info("Nightblock: swap to off-hand moved from B to Y; B throws a grenade");
                changed = true;
            }
            try {
                java.nio.file.Files.writeString(bMarker, "Swap to off-hand moved off B once for the grenade key; delete this file to let Nightblock do it again.\n");
            } catch (java.io.IOException e) {
                Nightblock.LOG.warn("Nightblock: could not write {}", bMarker, e);
            }
        }
        if (changed) {
            net.minecraft.client.KeyMapping.resetMapping();
            mc.options.save();
        }
    }

    /**
     * Nightblock 0.36: TaCZ's interact key moves from O to F (next to the movement keys) and vanilla's swap-to-off-hand
     * from F to B. Done once per install (a marker file in config/ says so), and only to keys still on their old
     * defaults, so anyone who chose their own keys keeps them, and anyone who moves them back later is left alone.
     */
    private static boolean interactToF(Minecraft mc) {
        java.nio.file.Path marker = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("nightblock-keys-f.done");
        if (java.nio.file.Files.exists(marker)) return false;
        net.minecraft.client.KeyMapping interact = null;
        for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.tacz.interact.desc")) interact = k;
        net.minecraft.client.KeyMapping swap = mc.options.keySwapOffhand;
        InputConstants.Key o = InputConstants.getKey("key.keyboard.o"), f = InputConstants.getKey("key.keyboard.f"), b = InputConstants.getKey("key.keyboard.b");
        boolean changed = false;
        if (interact != null && interact.getKey().equals(o)) {
            if (swap.getKey().equals(f)) swap.setKey(b);
            if (!swap.getKey().equals(f)) {
                interact.setKey(f);
                changed = true;
                Nightblock.LOG.info("Nightblock: TaCZ's interact key moved from O to F, swap to off-hand to {}", swap.getKey().getName());
            }
        }
        try {
            java.nio.file.Files.writeString(marker, "TaCZ interact moved to F once; delete this file to let Nightblock do it again.\n");
        } catch (java.io.IOException e) {
            Nightblock.LOG.warn("Nightblock: could not write {}", marker, e);
        }
        return changed;
    }

    static void setNear(boolean value) {
        near = value;
    }

    public static String debugState() {
        return "reviveNear=" + near + " reviveKeySent=" + sentHeld + " throughDigTicks=" + throughDigTicks + " throughUses=" + throughUses + " " + GearClient.debugState() + " " + LooksClient.debugState() + " " + ClientFx.debugState() + " " + Gloom.debugState() + " " + Colossus.debugState() + " " + Banner.debugState() + " " + NoticeHud.debugState() + " " + OwnAudio.debugState() + " " + GroundMist.debugState();
    }

    /** What the interact key is called, short, for the ring (HoldRing). */
    static String interactName(Minecraft mc) {
        reviveKey(mc);
        return interactKey == null || interactKey.isUnbound() ? "RMB" : interactKey.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
    }

    /** TaCZ's interact key (F), or the inventory key if TaCZ is not there. */
    private static KeyMapping reviveKey(Minecraft mc) {
        if (!interactLooked) {
            interactLooked = true;
            for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.tacz.interact.desc")) interactKey = k;
        }
        return interactKey != null ? interactKey : mc.options.keyInventory;
    }

    private static boolean keyDown(Minecraft mc) {
        KeyMapping revive = reviveKey(mc);
        if (revive.isDown()) return true;
        InputConstants.Key key = revive.getKey();
        if (key.getType() != InputConstants.Type.KEYSYM || key.getValue() < 0) return false;
        return InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END) {
            digStart(mc);
            return;
        }
        digEnd(mc);
        holdInteract(mc);
        if (!keysFreed) freeGunKeys(mc);
        if (!mc.options.keyUse.isDown()) bridging = false;
        if (mc.player == null || mc.getConnection() == null) {
            near = false;
            sentHeld = false;
            return;
        }
        boolean held = near && mc.screen == null && keyDown(mc);
        if (held != sentHeld) {
            sentHeld = held;
            Net.CHANNEL.sendToServer(new Net.ReviveKey(held));
        }
        if (near && !held && mc.screen == null && ++hintTick % 20 == 0) {
            String key = reviveKey(mc).getTranslatedKeyMessage().getString().toUpperCase();
            mc.gui.setOverlayMessage(Component.literal("Hold [" + key + "] to revive").withStyle(ChatFormatting.YELLOW), false);
        }
    }

    /**
     * Reach-around placement (see Building): with a block in hand, aiming past the edge you stand at into empty air,
     * right-click asks the server to put the block against the side of the block under your feet.
     */
    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered e) {
        if (!e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        BlockPos support = reachSupport(mc);
        boolean continuing = support != null && continuing(mc, support);
        if (support == null || (!missing(mc) && !continuing)) {
            useThrough(mc, e);
            return;
        }
        Direction dir = p.getDirection();
        BlockPos target = support.relative(dir);
        if (mc.level.getBlockState(target).canBeReplaced()) {
            Net.CHANNEL.sendToServer(new Net.ReachPlace(target, dir));
            bridging = true;
            e.setSwingHand(true);
        } else if (!continuing) {
            return;
        }
        // Walking onto the block just laid: do nothing this click rather than stack a block in your way.
        e.setCanceled(true);
    }

    // ---------------------------------------------------------------- teammates in the crosshair

    /**
     * The block you would be aiming at if the other players were not there, when one of them is in the way; else null.
     * On the one block everyone stands in each other, so a teammate is in the crosshair most of the time.
     */
    private static BlockHitResult behindPlayer(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.getCameraEntity() != p) return null;
        HitResult hit = p.pick(mc.gameMode.getPickRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult b) || hit.getType() != HitResult.Type.BLOCK) return null;
        Vec3 eye = p.getEyePosition(1.0F);
        Vec3 to = b.getLocation();
        double far = eye.distanceToSqr(to);
        AABB box = p.getBoundingBox().expandTowards(to.subtract(eye)).inflate(1.0);
        // An animal or a monster in the way is still in the way: that one you mean to hit.
        if (ProjectileUtil.getEntityHitResult(p, eye, to, box, x -> !x.isSpectator() && x.isPickable() && !(x instanceof Player), far) != null) {
            return null;
        }
        return ProjectileUtil.getEntityHitResult(p, eye, to, box, x -> !x.isSpectator() && x.isPickable() && x instanceof Player, far) != null ? b : null;
    }

    /**
     * Start of a tick, before the game looks at the attack key. With a teammate in the crosshair the game would stop
     * the dig and throw its progress away (a slow block never breaks with two players on it). Instead the game is told
     * to leave the attack key alone for this tick, and digEnd carries the dig on at the block behind the teammate.
     */
    private static void digStart(Minecraft mc) {
        digThrough = null;
        if (missTimeFailed || !NbConfig.settings.throughTeammates) return;
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null || mc.getOverlay() != null || mc.gameMode == null) return;
        if (!mc.options.keyAttack.isDown() || !mc.mouseHandler.isMouseGrabbed() || p.isUsingItem() || p.isHandsBusy()) return;
        BlockHitResult b = behindPlayer(mc);
        if (b == null) return;
        try {
            if (missTime == null) missTime = ObfuscationReflectionHelper.findField(Minecraft.class, "f_91078_");
            if (missTime.getInt(mc) > 0) return; // the game is ignoring the attack key just now anyway
            missTime.setInt(mc, 1);
            digThrough = b;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            missTimeFailed = true;
            Nightblock.LOG.warn("Digging through teammates is off: {}", ex.toString());
        }
    }

    /** End of the tick: what the game itself does for a held attack key over a block, at the block behind the teammate. */
    private static void digEnd(Minecraft mc) {
        BlockHitResult b = digThrough;
        digThrough = null;
        LocalPlayer p = mc.player;
        if (b == null || p == null || mc.level == null || mc.gameMode == null || mc.screen != null) return;
        if (!mc.options.keyAttack.isDown() || p.isUsingItem()) return;
        BlockPos pos = b.getBlockPos();
        if (mc.level.getBlockState(pos).isAir()) return;
        InputEvent.InteractionKeyMappingTriggered in = ForgeHooksClient.onClickInput(0, mc.options.keyAttack, InteractionHand.MAIN_HAND);
        if (in.isCanceled()) return; // a gun in hand, for one
        if (mc.gameMode.continueDestroyBlock(pos, b.getDirection())) {
            throughDigTicks++;
            if (in.shouldSwingHand()) {
                mc.particleEngine.addBlockHitEffects(pos, b);
                p.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private static KeyMapping interactKey;
    private static boolean interactLooked;
    private static int interactHeld;

    /**
     * Hold to buy (Hold): a held right-click uses the block again every 4 ticks by itself, TaCZ's F (interact) key does
     * not. So while F is held on a machine or wall gun, use it again every 4 ticks, as right-click would.
     */
    private static void holdInteract(Minecraft mc) {
        reviveKey(mc);
        pressInteract(mc);
        // at a downed teammate F revives: never buy from a machine behind them
        if (interactKey == null || near || !interactKey.isDown() || mc.player == null || mc.screen != null || mc.gameMode == null
                || !(mc.hitResult instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK
                || !Hold.buys(mc.level.getBlockState(b.getBlockPos()))) {
            interactHeld = 0;
            return;
        }
        // the first use is TaCZ's own, on the press
        if (++interactHeld % 4 == 0) mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, b);
    }

    private static boolean interactWas;
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> USABLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, new net.minecraft.resources.ResourceLocation("tacz", "interact_key/whitelist"));
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> USABLE_ENTITY =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, new net.minecraft.resources.ResourceLocation("tacz", "interact_key/whitelist"));

    /** 0.178.0: TaCZ's F only works with a gun in hand. With anything else, or nothing, it does the same here: one use a press. */
    private static void pressInteract(Minecraft mc) {
        boolean down = interactKey != null && interactKey.isDown(), pressed = down && !interactWas;
        interactWas = down;
        if (!pressed || near || mc.player == null || mc.level == null || mc.screen != null || mc.gameMode == null || mc.player.isSpectator()
                || Wonders.isTaczGun(mc.player.getMainHandItem())) return;
        InteractionResult r = InteractionResult.PASS;
        if (mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
            var st = mc.level.getBlockState(b.getBlockPos());
            if (!st.is(USABLE) || Hold.buys(st)) return;                          // those are used while it is held (below)
            r = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, b);
        } else if (mc.hitResult instanceof EntityHitResult eh && eh.getEntity().getType().is(USABLE_ENTITY)) {
            r = mc.gameMode.interact(mc.player, eh.getEntity(), InteractionHand.MAIN_HAND);
        }
        if (r.shouldSwing()) mc.player.swing(InteractionHand.MAIN_HAND);
    }

    /** Right-click with a teammate in the crosshair goes to the block behind them: the chest, a shop board, a normal placement. */
    private static void useThrough(Minecraft mc, InputEvent.InteractionKeyMappingTriggered e) {
        if (!NbConfig.settings.throughTeammates || mc.gameMode == null) return;
        if (!(mc.hitResult instanceof EntityHitResult eh) || !(eh.getEntity() instanceof Player)) return;
        LocalPlayer p = mc.player;
        BlockHitResult b = behindPlayer(mc);
        if (p == null || b == null) return;
        ItemStack held = p.getMainHandItem();
        if (!held.isItemEnabled(mc.level.enabledFeatures())) return;
        int count = held.getCount();
        InteractionResult r = mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, b);
        if (!r.consumesAction() && r != InteractionResult.FAIL) return; // nothing to do at that block: the click goes on as usual
        throughUses++;
        if (r.shouldSwing()) {
            p.swing(InteractionHand.MAIN_HAND);
            if (!held.isEmpty() && (held.getCount() != count || mc.gameMode.hasInfiniteItems())) {
                mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
            }
        }
        e.setSwingHand(false);
        e.setCanceled(true);
    }

    /** The block a reach-around placement would be put against (the one under your feet), or null when none is possible. */
    private static BlockPos reachSupport(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || p.isSpectator() || mc.getConnection() == null) return null;
        if (!(p.getMainHandItem().getItem() instanceof BlockItem)) return null;
        if (p.getXRot() < 10.0F) return null; // aiming down past the edge, not at the sky
        BlockPos support = p.getOnPos();
        return mc.level.getBlockState(support).getCollisionShape(mc.level, support).isEmpty() ? null : support;
    }

    /**
     * What the crosshair is on, looking through other players (null: nothing). On the one block everyone stands in
     * each other, and the first block of a run could not be laid if a teammate in the way counted.
     */
    private static HitResult aim(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult eh && eh.getEntity() instanceof Player) {
            return NbConfig.settings.throughTeammates ? behindPlayer(mc) : null;
        }
        return mc.hitResult;
    }

    /** Aiming at nothing. */
    private static boolean missing(Minecraft mc) {
        HitResult h = aim(mc);
        return h == null || h.getType() == HitResult.Type.MISS;
    }

    /**
     * While bridging, aiming at the top of a block at your own level (the one just laid) continues the bridge
     * instead of stacking a block on it.
     */
    private static boolean continuing(Minecraft mc, BlockPos support) {
        return bridging && aim(mc) instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK
                && bh.getDirection() == Direction.UP && bh.getBlockPos().getY() == support.getY();
    }

    /** Where a right-click would put a reach-around block right now, or null. */
    static BlockPos reachTarget(Minecraft mc) {
        BlockPos support = reachSupport(mc);
        if (support == null || (!missing(mc) && !continuing(mc, support))) return null;
        BlockPos target = support.relative(mc.player.getDirection());
        return mc.level.getBlockState(target).canBeReplaced() ? target : null;
    }

    /** The outline of the block a reach-around placement would lay: dark and bright lines, to show on any sky. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null) return;
        if (!NbConfig.settings.reachAroundPreview || !NbConfig.settings.reachAroundPlacement) return;
        BlockPos target = reachTarget(mc);
        if (target == null) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        AABB box = new AABB(target).move(-cam.x, -cam.y, -cam.z);
        LevelRenderer.renderLineBox(pose, lines, box.inflate(0.004), 0.05F, 0.05F, 0.05F, 0.9F);
        LevelRenderer.renderLineBox(pose, lines, box.deflate(0.02), 1.0F, 0.9F, 0.25F, 1.0F);
        buffers.endBatch(RenderType.lines());
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening e) {
        // Only when the revive key is the inventory key (TaCZ missing): don't open the inventory at a downed teammate.
        if (near && interactKey == null && e.getNewScreen() instanceof EffectRenderingInventoryScreen<?>) e.setCanceled(true);
    }
}
