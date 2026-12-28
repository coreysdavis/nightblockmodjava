package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** What the players see of the tarot cards (Tarot): the card hanging at home, its page, and the small ones by the night bar. */
public final class TarotClient {
    private TarotClient() {}

    /** Each picture, in pixels of its texture. */
    private static final int PW = 64, PH = 104;
    private static final ResourceLocation BACK = art("back");
    private static final ResourceLocation[][] ART = new ResourceLocation[Tarot.ALL.length][];

    static {
        for (Tarot.Card c : Tarot.ALL) ART[c.ordinal()] = new ResourceLocation[]{art(c.id() + "_reversed"), art(c.id())};
    }

    private static ResourceLocation art(String name) {
        return new ResourceLocation(Nightblock.MODID, "textures/tarot/" + name + ".png");
    }

    private static Tarot.View view = new Tarot.View(false, false, false, (short) 0, (short) 0, List.of());
    private static boolean registered;

    static void receive(Tarot.View v) {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(TarotClient.class);
        }
        view = v;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof Page p) p.fresh();
        else if (v.open() && !v.cards().isEmpty()) mc.setScreen(new Page());
    }

    // ------------------------------------------------------------------ by the night bar

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
        view = new Tarot.View(false, false, false, (short) 0, (short) 0, List.of());
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id()) || view.cards().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        GuiGraphics g = e.getGuiGraphics();
        int x = g.guiWidth() / 2 - 91 - 8;
        int n = view.cards().size(), step = Math.max(4, Math.min(15, (x - 15) / Math.max(1, n - 1)));     // closer together when there is no room
        for (int i = 0; i < n; i++) small(g, view.cards().get(i), x - 13 - step * (n - 1 - i), 3, 13, 21);
    }

    /** A little card: a red edge while it is a curse, gold once it is a blessing. */
    private static void small(GuiGraphics g, Tarot.Entry c, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, c.upright() ? 0xFFD9A63A : 0xFFB3161C);
        picture(g, c.card(), c.upright(), x, y, w, h, c.upright() ? 0 : 180);
    }

    private static void picture(GuiGraphics g, int card, boolean upright, float x, float y, float w, float h, float turned) {
        g.pose().pushPose();
        g.pose().translate(x + w / 2, y + h / 2, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turned));
        g.pose().scale(w / PW, h / PH, 1);
        g.pose().translate(-PW / 2F, -PH / 2F, 0);
        g.blit(ART[card][upright ? 1 : 0], 0, 0, 0, 0, PW, PH, PW, PH);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ its page

    private static final class Page extends Screen {
        private static final int INK = 0xFFE4DCCB, DIM = 0xFF8F8778, RED = 0xFFE8604E, GOLD = 0xFFE2B65A, CW = 96, CH = 156;
        private int pick, x0, y0, w, h;
        private long turnedAt = -10_000;
        private net.minecraft.world.phys.Vec3 from;

        Page() {
            super(Component.literal("Tarot"));
            // The one hanging in front: the newest that still wants turning, else the newest.
            for (int i = 0; i < view.cards().size(); i++) if (!view.cards().get(i).upright()) pick = i;
            if (view.cards().get(pick).upright()) pick = view.cards().size() - 1;
        }

        private boolean was;

        void fresh() {
            if (view.cards().isEmpty()) {
                onClose();
                return;
            }
            pick = Math.min(pick, view.cards().size() - 1);
            boolean up = card().upright();
            if (up && !was) turnedAt = Util.getMillis();
            was = up;
        }

        private Tarot.Entry card() {
            return view.cards().get(pick);
        }

        @Override
        protected void init() {
            w = Math.min(width - 8, 372);
            h = Math.min(height - 6, 212);
            x0 = (width - w) / 2;
            y0 = (height - h) / 2;
            was = card().upright();
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void tick() {
            if (minecraft.player == null) return;
            if (from == null) from = minecraft.player.position();
            else if (from.distanceToSqr(minecraft.player.position()) > 60) onClose();
        }

        private int textX() {
            return x0 + 14 + CW + 16;
        }

        private int textW() {
            return x0 + w - 12 - textX();
        }

        private int buttonY() {
            return y0 + h - 52;
        }

        private int thumbX(int i) {
            return textX() + i * 19;
        }

        private boolean over(double mx, double my, int x, int y, int ww, int hh) {
            return mx >= x && my >= y && mx < x + ww && my < y + hh;
        }

        private boolean canGive() {
            return !card().upright() && !view.night() && minecraft.player != null && (minecraft.player.isCreative() || Tarot.points(minecraft.player) > 0);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            if (view.cards().isEmpty()) return;
            renderBackground(g);
            Tarot.Entry c = card();
            Tarot.Card k = Tarot.ALL[c.card()];
            boolean up = c.upright();
            g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, up ? 0xFF8A6A2C : 0xFF6E1216);
            g.fill(x0, y0, x0 + w, y0 + h, 0xF5120D10);
            // The card itself, turning over when it has just been paid for.
            float t = Mth.clamp((Util.getMillis() - turnedAt) / 1100F, 0, 1);
            t = t * t * (3 - 2 * t);
            boolean done = up && t >= 0.5F;
            int cy = y0 + (h - CH) / 2;
            float roll = up ? 180 * (1 - t) : 180;
            g.pose().pushPose();
            float shake = up || c.price() <= 0 ? 0 : (float) Math.sin(Util.getMillis() / 90.0) * 0.8F * c.paid() / c.price();
            g.pose().translate(x0 + 14 + CW / 2F, cy + CH / 2F, 0);
            float s = 1 - 0.36F * (float) Math.sin(Math.PI * t) * (up ? 1 : 0);        // drawn in, so as not to sweep over the words
            g.pose().scale(s, s, 1);
            picture(g, c.card(), done, -CW / 2F + shake, -CH / 2F, CW, CH, roll);
            g.pose().popPose();

            int x = textX(), tw = textW(), y = y0 + 12;
            g.pose().pushPose();
            g.pose().translate(x, y - 4, 0);
            g.pose().scale(1.9F, 1.9F, 1);
            g.drawString(font, Fonts.title(k.title, up ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.RED), 0, 0, 0xFFFFFF, true);
            g.pose().popPose();
            y += 20;
            y = block(g, up ? "Upright, for the rest of the run" : "Reversed: the curse on you all", up ? k.blessing : k.curse, x, y, tw, up ? GOLD : RED, INK);
            if (!up) y = block(g, "Turned upright", k.blessing, x, y + 5, tw, 0xFF9A7F42, DIM);
            if (!up) {
                String when = view.stays() ? "On Hard it stays until you turn it, and the next card comes on top."
                        : "Unturned, it burns up after night " + view.next() + ", and its blessing with it.";
                for (FormattedCharSequence l : font.split(Component.literal(when), tw)) {
                    g.drawString(font, l, x, y + 5, DIM, false);
                    y += 10;
                }
                int by = buttonY() - 18;
                g.fill(x, by, x + tw, by + 11, 0xFF2B0B0D);
                g.fill(x, by, x + (int) ((long) tw * c.paid() / Math.max(1, c.price())), by + 11, 0xFFA3161C);
                String n = c.paid() + " / " + c.price() + " XP";
                g.drawString(font, n, x + (tw - font.width(n)) / 2, by + 2, INK, true);
                if (view.night()) g.drawString(font, "By day only: it hangs out of reach at night.", x, buttonY() + 5, DIM, false);
                else {
                    int half = (tw - 6) / 2;
                    boolean can = canGive();
                    int one = minecraft.player == null ? 0 : Math.min(c.price() - c.paid(), Tarot.oneLevel(minecraft.player));
                    int all = minecraft.player == null ? 0 : Math.min(c.price() - c.paid(), Tarot.points(minecraft.player));
                    button(g, "Give a level (" + one + ")", x, half, can, mx, my);
                    button(g, all >= c.price() - c.paid() ? "Turn it (" + all + ")" : "Give all (" + all + ")", x + half + 6, half, can, mx, my);
                }
            }
            for (int i = 0; i < view.cards().size(); i++) {
                int tx = thumbX(i), ty = y0 + h - 27;
                if (i == pick) g.fill(tx - 2, ty - 2, tx + 15, ty + 23, 0xFFFFFFFF);
                small(g, view.cards().get(i), tx, ty, 13, 21);
            }
            if (minecraft.player != null) {
                String you = "Your level: " + minecraft.player.experienceLevel;
                g.drawString(font, you, x0 + w - 12 - font.width(you), y0 + h - 18, 0xFF80FF20, true);
            }
        }

        private int block(GuiGraphics g, String head, String text, int x, int y, int tw, int headColour, int colour) {
            g.drawString(font, head, x, y, headColour, false);
            y += 11;
            for (FormattedCharSequence l : font.split(Component.literal(text), tw)) {
                g.drawString(font, l, x, y, colour, false);
                y += 10;
            }
            return y;
        }

        private void button(GuiGraphics g, String s, int x, int bw, boolean on, int mx, int my) {
            int y = buttonY();
            boolean hot = on && over(mx, my, x, y, bw, 18);
            g.fill(x, y, x + bw, y + 18, on ? hot ? 0xFFD24A3E : 0xFF7C1A1E : 0xFF2A2224);
            g.fill(x + 1, y + 1, x + bw - 1, y + 17, on ? hot ? 0xFF9C2226 : 0xFF4C1014 : 0xFF1C1618);
            g.drawString(font, s, x + (bw - font.width(s)) / 2, y + 5, on ? 0xFFFFFFFF : DIM, false);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int b) {
            for (int i = 0; i < view.cards().size(); i++) if (over(mx, my, thumbX(i) - 2, y0 + h - 29, 17, 25)) {
                pick = i;
                was = card().upright();
                turnedAt = -10_000;
                return true;
            }
            int half = (textW() - 6) / 2;
            if (canGive()) {
                if (over(mx, my, textX(), buttonY(), half, 18)) Net.CHANNEL.sendToServer(new Tarot.Give(card().card(), false));
                else if (over(mx, my, textX() + half + 6, buttonY(), half, 18)) Net.CHANNEL.sendToServer(new Tarot.Give(card().card(), true));
            }
            return super.mouseClicked(mx, my, b);
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (minecraft.options.keyInventory.matches(key, scan)) {
                onClose();
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }
    }

    // ------------------------------------------------------------------ at home

    static final class Renderer extends EntityRenderer<Tarot.Spread> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(Tarot.Spread s) {
            return BACK;
        }

        @Override
        public void render(Tarot.Spread s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            int f = s.shown;
            if (f < 0 || s.state(f) == 0) return;
            float t = s.tickCount + partial, in = Mth.lerp(partial, s.inO, s.in), roll = Mth.lerp(partial, s.rollO, s.roll);
            in = in * in * (3 - 2 * in);
            roll = roll * roll * (3 - 2 * roll);
            // It always looks at you.
            var cam = entityRenderDispatcher.camera.getPosition();
            float face = (float) (Mth.atan2(cam.x - s.getX(), cam.z - s.getZ()) * Mth.RAD_TO_DEG);
            int glow = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
            pose.pushPose();
            pose.translate(0, 0.95 + Mth.lerp(partial, s.liftO, s.lift) * 4.5 + Math.sin(t * 0.05) * 0.05, 0);
            pose.mulPose(Axis.YP.rotationDegrees(face));
            // The ones already turned, in a bow above it.
            List<Integer> kept = new ArrayList<>();
            for (int i = 0; i < Tarot.ALL.length; i++) if (i != f && s.state(i) != 0) kept.add(i);
            for (int i = 0; i < kept.size(); i++) {
                float a = (i - (kept.size() - 1) / 2F) * 22;
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(-a));
                pose.translate(0, 1.42 + Math.sin(t * 0.06 + i) * 0.02, -0.05);
                int c = kept.get(i);
                boolean up = s.state(c) == 2;
                if (!up) pose.mulPose(Axis.ZP.rotationDegrees(180));
                quad(pose, buffers, ART[c][up ? 1 : 0], 0.17F, glow, false);
                pose.popPose();
            }
            // Drawn: it swings round from its back. Turned: it rolls over, and is another picture on the way.
            pose.mulPose(Axis.YP.rotationDegrees((1 - in) * 540 + (float) Math.sin(t * 0.035) * 7));
            pose.mulPose(Axis.ZP.rotationDegrees(180 * roll + (float) Math.sin(t * 0.028) * 1.5F));
            pose.scale(0.4F + 0.6F * in, 0.4F + 0.6F * in, 1);
            quad(pose, buffers, ART[f][s.state(f) == 2 && roll < 0.5F ? 1 : 0], 0.55F, glow, true);
            pose.popPose();
        }

        /** half: half its width. */
        private static void quad(PoseStack pose, MultiBufferSource buffers, ResourceLocation tex, float half, int light, boolean back) {
            float hh = half * PH / PW;
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            VertexConsumer v = buffers.getBuffer(RenderType.entityCutout(tex));
            put(v, m, n, -half, -hh, 0.01F, 0, 1, 1, light);
            put(v, m, n, half, -hh, 0.01F, 1, 1, 1, light);
            put(v, m, n, half, hh, 0.01F, 1, 0, 1, light);
            put(v, m, n, -half, hh, 0.01F, 0, 0, 1, light);
            if (!back) return;
            v = buffers.getBuffer(RenderType.entityCutout(BACK));
            put(v, m, n, half, -hh, -0.01F, 0, 1, -1, light);
            put(v, m, n, -half, -hh, -0.01F, 1, 1, -1, light);
            put(v, m, n, -half, hh, -0.01F, 1, 0, -1, light);
            put(v, m, n, half, hh, -0.01F, 0, 0, -1, light);
        }

        private static void put(VertexConsumer v, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float w, int nz, int light) {
            v.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 1, 0).endVertex();
        }
    }
}
