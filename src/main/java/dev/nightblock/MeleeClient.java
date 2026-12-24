package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Client side of melee (0.53.0, see Melee): reads the attack button while the knife is out - a tap is a light slash,
 * a hold winds up a heavy, a press while blocking is a shove - draws the knife's moves in first person, the stamina
 * pips under the crosshair, and the jolt of a blow landing (the hand stops dead for the hit-stop, the camera kicks).
 * Looking at a block in reach, the knife mines like anything else.
 */
public final class MeleeClient {
    private MeleeClient() {}

    private static float stamina = -1, max = 100;
    /** The knife's own clock: it stands still during a hit-stop, so the swing freezes on the hit. */
    private static float anim;
    private static int stop;
    private static float kick, kickFull;
    private static long ticks;
    private static long pressAt = -1;
    private static boolean consumed, rawPress, rawRelease, queuedLight;
    private static long lastSwing = -100;
    /** The move being drawn: 0 none, 1 light, 2 heavy, 3 shove; and when it began on the knife's clock. */
    private static int move;
    private static float moveAt;
    private static int side = 1;

    static void init() {
        MinecraftForge.EVENT_BUS.register(MeleeClient.class);
    }

    static void stamina(float now, int m) {
        stamina = now;
        max = Math.max(1, m);
    }

    static void hitStop(int t, float strength) {
        stop = Math.max(stop, t);
        kick = kickFull = Math.max(kick, strength);
    }

    private static boolean knife(LocalPlayer p) {
        return p != null && p.getMainHandItem().getItem() instanceof Melee.Knife;
    }

    private static boolean atBlock(Minecraft mc) {
        return mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
    }

    /** The game's own attack with the knife: only for mining. Swings are ours. */
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isAttack() || !knife(mc.player) || atBlock(mc)) return;
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || !knife(mc.player) || !mc.options.keyAttack.matchesMouse(e.getButton())) return;
        if (e.getAction() == GLFW.GLFW_PRESS) rawPress = true;
        else if (e.getAction() == GLFW.GLFW_RELEASE) rawRelease = true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;
        ticks++;
        if (stop > 0) stop--;
        else anim++;
        if (move == 4 && anim - moveAt >= SWIPE) move = 0;
        kick *= 0.6F;
        NbConfig.Settings s = NbConfig.settings;
        quickKey(mc, p, s);
        if (!knife(p) || mc.screen != null) {
            chargeShown(false);
            pressAt = -1;
            consumed = rawPress = rawRelease = queuedLight = false;
            return;
        }
        boolean down = mc.options.keyAttack.isDown();
        if ((rawPress || (down && pressAt < 0 && !consumed)) && pressAt < 0 && !consumed) {
            if (atBlock(mc)) {
                consumed = true;
            } else if (p.isUsingItem()) {
                send(2, 0);
                begin(3);
                consumed = true;
            } else {
                pressAt = ticks;
            }
        }
        rawPress = false;
        if (charging()) chargeShown(true);
        if (rawRelease || !down) {
            if (pressAt >= 0) {
                long held = ticks - pressAt;
                if (held < s.heavyHoldTicks) queuedLight = true;
                else {
                    send(1, charge());
                    chargeOut = false;
                    begin(2);
                    lastSwing = ticks;
                }
            }
            pressAt = -1;
            consumed = false;
            rawRelease = false;
        }
        if (queuedLight && ticks - lastSwing >= s.knifeLightCooldown) {
            queuedLight = false;
            if (!p.isUsingItem()) {
                send(0, 0);
                side = -side;
                begin(1);
                lastSwing = ticks;
            }
        }
    }

    /** Whether the server has been told the heavy wind-up is showing on this player's body (MeleeAnims). */
    private static boolean chargeOut;

    private static void chargeShown(boolean on) {
        if (on == chargeOut) return;
        chargeOut = on;
        Net.CHANNEL.sendToServer(new Net.MeleeCharge(on));
    }

    private static float charge() {
        NbConfig.Settings s = NbConfig.settings;
        if (pressAt < 0) return 0;
        return Mth.clamp((ticks - pressAt - s.heavyHoldTicks) / (float) Math.max(1, s.heavyChargeTicks), 0F, 1F);
    }

    private static boolean charging() {
        return pressAt >= 0 && ticks - pressAt >= NbConfig.settings.heavyHoldTicks;
    }

    /** TaCZ's Melee key (V): a swipe with the knife, whatever is in hand. TaCZ's own bash is held back (TaczMelee), but for a bayonet's stab. */
    private static net.minecraft.client.KeyMapping meleeKey;
    private static boolean meleeLooked, meleeWas;
    /** How long the swipe on V is drawn, on the knife's clock. */
    private static final float SWIPE = 8F;

    private static void quickKey(Minecraft mc, LocalPlayer p, NbConfig.Settings s) {
        if (!meleeLooked) {
            meleeLooked = true;
            for (net.minecraft.client.KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.tacz.melee.desc")) meleeKey = k;
        }
        boolean down = meleeKey != null && !meleeKey.isUnbound() && meleeKey.isDown() && mc.screen == null;
        boolean pressed = down && !meleeWas;
        meleeWas = down;
        if (!pressed || p.isSpectator() || FKey.gunInHand(mc) && TaczMelee.bayonet(p.getMainHandItem())) return;
        if (knife(p)) {
            if (!p.isUsingItem()) queuedLight = true;
            return;
        }
        if (p.isUsingItem() || ticks - lastSwing < s.meleeCooldown || move != 0) return;
        side = -side;
        Net.CHANNEL.sendToServer(new Net.MeleeSwing((byte) 3, 0F));
        begin(4);
        lastSwing = ticks;
    }

    /** The swipe on V is under way: the knife is drawn in place of what is in hand, and guns hold their fire. */
    static boolean quick() {
        return move == 4;
    }

    private static net.minecraft.world.item.ItemStack knifeStack;

    private static void send(int kind, float charge) {
        Net.CHANNEL.sendToServer(new Net.MeleeSwing((byte) kind, charge));
        Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND, false);
    }

    private static void begin(int m) {
        move = m;
        moveAt = anim;
    }

    // ---------------------------------------------------------------- first person

    /** The knife in the fist: x, y, z of the hand, turns about the grip (x, y, z, degrees), size; mirrored for the left hand. */
    public static final float[] REST = {-0.169F, 0.141F, -0.331F, 0F, 110.28F, -49.44F, 1.094F};   // the user's /knifepose tuning, 0.62.0
    /** The middle of the knife's grip on its 16 x 16 picture, from the picture's centre (x right, y up), in blocks. */
    static final float[] GRIP = {-0.22F, -0.28F};
    /** Where the arm sits under the knife's grip: x, y, z, and turns about y, x and z. */
    public static final float[] ARM = {0.014F, 0.1F, 0F, 21.55F, -15.21F, 17.75F, 1F};

    /** Your own arm holding the knife, as the empty hand is drawn, moved so the fist closes on the grip. */
    private static void arm(Minecraft mc, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light, boolean right, float i) {
        if (mc.player.isInvisible()) return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r)) return;
        ps.pushPose();
        ps.translate(i * ARM[0], ARM[1], ARM[2]);
        ps.mulPose(Axis.YP.rotationDegrees(i * ARM[3]));
        ps.mulPose(Axis.XP.rotationDegrees(ARM[4]));
        ps.mulPose(Axis.ZP.rotationDegrees(i * ARM[5]));
        // Vanilla's empty-hand arm, from ItemInHandRenderer.renderPlayerArm with no swing.
        ps.mulPose(Axis.YP.rotationDegrees(i * 45F));
        ps.translate(i * -1.0F, 3.6F, 3.5F);
        ps.mulPose(Axis.ZP.rotationDegrees(i * 120F));
        ps.mulPose(Axis.XP.rotationDegrees(200F));
        ps.mulPose(Axis.YP.rotationDegrees(i * -135F));
        ps.translate(i * 5.6F, 0F, 0F);
        if (right) r.renderRightHand(ps, buf, light, mc.player);
        else r.renderLeftHand(ps, buf, light, mc.player);
        ps.popPose();
    }

    /** Before TaCZ draws its gun: the swipe takes the gun's place for a moment. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (e.getHand() != InteractionHand.MAIN_HAND) {
            if (quick()) e.setCanceled(true);
            return;
        }
        net.minecraft.world.item.ItemStack stack = e.getItemStack();
        if (!(stack.getItem() instanceof Melee.Knife)) {
            // The quick slash on V: the knife comes out for the swing over whatever is held.
            if (!quick()) return;
            if (knifeStack == null) knifeStack = new net.minecraft.world.item.ItemStack(ModContent.NIGHT_KNIFE.get());
            stack = knifeStack;
        }
        e.setCanceled(true);
        boolean right = mc.player.getMainArm() == HumanoidArm.RIGHT;
        float i = right ? 1 : -1;
        float pt = stop > 0 ? 0 : e.getPartialTick();
        float now = anim + pt;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(i * 0.56F, -0.52F + (quick() ? 0F : e.getEquipProgress() * -0.6F), -0.72F);
        if (mc.player.isUsingItem() && mc.player.getUseItem().getItem() instanceof Melee.Knife) {
            // Guard: the blade turned flat across the body.
            float up = Math.min(1F, (mc.player.getTicksUsingItem() + pt) / 3F);
            ps.translate(-i * 0.3F * up, 0.34F * up, 0.02F * up);
            ps.mulPose(Axis.ZP.rotationDegrees(i * 72F * up));
            ps.mulPose(Axis.YP.rotationDegrees(i * -20F * up));
            ps.mulPose(Axis.XP.rotationDegrees(-12F * up));
        } else if (charging()) {
            float c = Mth.clamp((ticks - pressAt - NbConfig.settings.heavyHoldTicks + e.getPartialTick()) / (float) Math.max(1, NbConfig.settings.heavyChargeTicks), 0F, 1F);
            float shake = c >= 1F ? Mth.sin((ticks + e.getPartialTick()) * 2.7F) * 1.2F : 0F;
            ps.translate(i * 0.16F * c, 0.1F * c, 0.18F * c);
            ps.mulPose(Axis.YP.rotationDegrees(i * (40F * c)));
            ps.mulPose(Axis.ZP.rotationDegrees(i * (30F * c + shake)));
            ps.mulPose(Axis.XP.rotationDegrees(-25F * c));
        } else if (move != 0) {
            float len = move == 2 ? 8F : move == 4 ? SWIPE : 6F;
            float t = (now - moveAt) / len;
            if (t >= 1F) move = 0;
            else if (move == 2) {
                // Heavy: a wide sweep from the right across to the left.
                float k = 1F - (1F - t) * (1F - t);
                ps.translate(i * (0.2F - 0.55F * k), 0.05F - 0.08F * k, -0.1F * Mth.sin(t * Mth.PI));
                ps.mulPose(Axis.YP.rotationDegrees(i * (60F - 140F * k)));
                ps.mulPose(Axis.ZP.rotationDegrees(i * -70F));
            } else if (move == 4) {
                // The swipe on V: up from the belt, hard across the middle of the screen, and down out of sight. Every
                // other one comes back the other way.
                float out = Mth.clamp(t / 0.22F, 0F, 1F), away = Mth.clamp((t - 0.72F) / 0.28F, 0F, 1F);
                float k = Mth.clamp((t - 0.12F) / 0.55F, 0F, 1F);
                k = k * k * (3F - 2F * k);
                float from = side < 0 ? 0.28F : -0.78F, to = side < 0 ? -0.78F : 0.28F;
                ps.translate(i * (from + (to - from) * k), -0.55F * (1F - out) - 0.6F * away * away + 0.16F, -0.3F * Mth.sin(k * Mth.PI) - 0.05F);
                ps.mulPose(Axis.YP.rotationDegrees(i * (side < 0 ? 35F - 75F * k : -40F + 75F * k)));
                ps.mulPose(Axis.ZP.rotationDegrees(i * (side < 0 ? -12F + 34F * k : 22F - 34F * k)));
            } else if (move == 3) {
                // Shove: the guard punched forward.
                float f = Mth.sin(t * Mth.PI);
                ps.translate(-i * 0.3F, 0.34F, -0.3F * f);
                ps.mulPose(Axis.ZP.rotationDegrees(i * 70F));
            } else {
                // Light (0.57.0): the fist swipes forward and across to the left, the reverse-gripped blade trailing
                // out to the right; the next one comes back the other way.
                float k = 1F - (1F - t) * (1F - t);
                float f = Mth.sin(t * Mth.PI);
                // side flips just before each swing, so the first one (side -1) goes to the left.
                float x = side < 0 ? 0.1F - 0.5F * k : -0.4F + 0.5F * k;
                ps.translate(i * x * f, 0.07F * f, -0.32F * f);
                ps.mulPose(Axis.ZP.rotationDegrees(i * (side < 0 ? 10F : -10F) * f));
            }
        }
        arm(mc, ps, e.getMultiBufferSource(), e.getPackedLight(), right, i);
        // In the fist (0.57.0): a reverse grip, the blade out of the bottom of the fist, as in the concept art. Vanilla's
        // handheld first-person placement is done here rather than by the model, so the knife can be turned about
        // its own grip (GRIP, in the item's centred space) and stay in the hand.
        ps.pushPose();
        ps.translate(i * REST[0], REST[1], REST[2]);
        ps.translate(i * 1.13F / 16F, 3.2F / 16F, 1.13F / 16F);
        ps.mulPose(new org.joml.Quaternionf().rotationXYZ(0F, i * -90F * Mth.DEG_TO_RAD, i * 25F * Mth.DEG_TO_RAD));
        ps.scale(0.68F * REST[6], 0.68F * REST[6], 0.68F * REST[6]);
        ps.translate(GRIP[0], GRIP[1], 0F);
        ps.mulPose(Axis.XP.rotationDegrees(REST[3]));
        ps.mulPose(Axis.YP.rotationDegrees(i * REST[4]));
        ps.mulPose(Axis.ZP.rotationDegrees(i * REST[5]));
        ps.translate(-GRIP[0], -GRIP[1], 0F);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(mc.player, stack, ItemDisplayContext.NONE, !right, ps,
                e.getMultiBufferSource(), e.getPackedLight());
        ps.popPose();
        ps.popPose();
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        if (kick < 0.02F) return;
        float t = (float) ((ticks + e.getPartialTick()) * 3.1);
        e.setPitch(e.getPitch() + Mth.sin(t) * kick * 0.9F);
        e.setRoll(e.getRoll() + Mth.cos(t * 1.3F) * kick * 0.7F);
    }

    // ---------------------------------------------------------------- stamina pips

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (!knife(mc.player) || stamina < 0 || mc.options.hideGui) return;
        boolean blocking = mc.player.isUsingItem();
        if (stamina >= max - 0.5F && !blocking) return;
        GuiGraphics g = e.getGuiGraphics();
        int pips = 5, w = 8, gap = 2;
        int total = pips * w + (pips - 1) * gap;
        int x0 = e.getWindow().getGuiScaledWidth() / 2 - total / 2;
        int y = e.getWindow().getGuiScaledHeight() / 2 + 10;
        float per = max / pips;
        for (int k = 0; k < pips; k++) {
            int x = x0 + k * (w + gap);
            float fill = Mth.clamp((stamina - k * per) / per, 0F, 1F);
            g.fill(x - 1, y - 1, x + w + 1, y + 4, 0x90000000);
            if (fill > 0) g.fill(x, y, x + Math.max(1, Math.round(w * fill)), y + 3, fill >= 1F ? 0xFFE8E2D0 : 0xFFA09A88);
        }
    }
}
