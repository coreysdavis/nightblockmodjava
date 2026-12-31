package dev.nightblock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightblock.Looks.Look;
import dev.nightblock.Looks.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Client: the outfits of a prestige (0.184.0, Looks), hung on the player's own body piece by piece. The boxes and paint
 * are assets/nightblock/outfits, made by tools/make_outfits.py; where nothing is painted the player's own skin shows.
 * Arms are there twice, for wide and slim bodies, and the one that fits is drawn.
 */
public final class OutfitsClient {
    private OutfitsClient() {}

    private static final class Piece {
        ModelPart part;
        String on, build, move;
        String[] when;
        boolean skin;
        float x, y, z, xRot, yRot, zRot;
        /** A light in it: x, y, z in pixels, size in blocks; and its colour. */
        float[] halo;
        int rgb;
        /** What shines in it comes and goes: speed and phase (0.188.0, the Stargazer's stars twinkle). */
        float[] pulse;
        /** Shown only for a moment of the night ("stir" in when), and its light fades with it. */
        boolean stirs;
        /** Never on my own arms in first person: a big thing there would hide the gun. */
        boolean third;
        /** The piece this one hangs from, a tail's next joint; null: straight from the body. */
        Piece of;
    }

    private static final Map<Look, List<Piece>> ALL = new EnumMap<>(Look.class);

    /** With every (re)load of the game's resources. */
    static void load() {
        ALL.clear();
        for (Look l : Look.values()) {
            if (l.slot != Slot.OUTFIT) continue;
            try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(new ResourceLocation(Nightblock.MODID, "outfits/" + l.id() + ".json"))) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                List<Piece> pieces = new ArrayList<>();
                for (JsonElement e : o.getAsJsonArray("pieces")) {
                    Piece p = piece(e.getAsJsonObject(), o.get("size").getAsInt());
                    if (e.getAsJsonObject().has("of")) p.of = pieces.get(e.getAsJsonObject().get("of").getAsInt());
                    pieces.add(p);
                }
                ALL.put(l, pieces);
            } catch (Exception e) {
                Nightblock.LOG.warn("Nightblock: no outfit {}", l.id(), e);
            }
        }
    }

    private static Piece piece(JsonObject o, int size) {
        Piece p = new Piece();
        p.on = o.get("on").getAsString();
        p.build = o.get("build").getAsString();
        p.move = o.get("move").getAsString();
        p.skin = o.get("skin").getAsBoolean();
        float[] at = floats(o.getAsJsonArray("pivot")), rot = floats(o.getAsJsonArray("rot"));
        p.x = at[0];
        p.y = at[1];
        p.z = at[2];
        p.xRot = rot[0];
        p.yRot = rot[1];
        p.zRot = rot[2];
        JsonArray w = o.getAsJsonArray("when");
        p.when = new String[w.size()];
        for (int i = 0; i < p.when.length; i++) p.when[i] = w.get(i).getAsString();
        p.stirs = java.util.Arrays.asList(p.when).contains("stir");
        p.third = o.has("third") && o.get("third").getAsBoolean();
        if (o.has("pulse")) p.pulse = floats(o.getAsJsonArray("pulse"));
        if (o.has("halo")) {
            p.halo = floats(o.getAsJsonArray("halo"));
            p.rgb = o.getAsJsonArray("halo").get(4).getAsInt();
        }
        CubeListBuilder b = CubeListBuilder.create();
        for (JsonElement e : o.getAsJsonArray("cubes")) {
            float[] c = floats(e.getAsJsonArray());
            b.mirror(c[11] > 0).texOffs((int) c[0], (int) c[1]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], new CubeDeformation(c[8], c[9], c[10]));
        }
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("piece", b, PartPose.ZERO);
        p.part = LayerDefinition.create(mesh, p.skin ? 64 : size, p.skin ? 64 : size).bakeRoot().getChild("piece");
        return p;
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    // ------------------------------------------------------------------ what shows

    private static boolean shown(Piece piece, AbstractClientPlayer p, boolean slim) {
        if (!piece.build.isEmpty() && slim != piece.build.equals("slim")) return false;
        for (String w : piece.when) {
            boolean not = w.startsWith("!");
            if (has(p, not ? w.substring(1) : w) == not) return false;
        }
        return true;
    }

    /** An outfit is seen instead of the armor under it, which protects as ever. On somebody invisible there is no outfit, and the armor shows. */
    public static boolean hidesArmor(LivingEntity e) {
        if (!(e instanceof AbstractClientPlayer p) || p.isInvisible()) return false;
        Look l = LooksClient.worn(p, Slot.OUTFIT);
        return l != null && ALL.containsKey(l);
    }

    /** Something there that is drawn: armor that is not hidden, or a thing that is no armor (a skull on the head). */
    static boolean seen(AbstractClientPlayer p, EquipmentSlot slot) {
        ItemStack s = p.getItemBySlot(slot);
        return !s.isEmpty() && !(s.getItem() instanceof ArmorItem && hidesArmor(p));
    }

    private static boolean has(AbstractClientPlayer p, String what) {
        return switch (what) {
            case "head" -> seen(p, EquipmentSlot.HEAD);
            case "chest" -> seen(p, EquipmentSlot.CHEST) && !p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
            case "legs" -> seen(p, EquipmentSlot.LEGS);
            case "feet" -> seen(p, EquipmentSlot.FEET);
            case "hat" -> LooksClient.worn(p, Slot.HAT) != null;
            // A hat that sits on the head; the moon floats.
            case "cap" -> LooksClient.worn(p, Slot.HAT) != null && LooksClient.worn(p, Slot.HAT) != Look.MOON;
            case "cape" -> LooksClient.worn(p, Slot.CAPE) != null || p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
            // The moments of the night (OutfitLife): stirred by one just now, low on health, night, a boss or a pack out.
            case "stir" -> OutfitLife.stir(p, 1) > 0.02F;
            case "hurt" -> OutfitLife.low(p);
            case "night" -> Gloom.phase() >= 1;
            case "horde" -> Gloom.phase() >= 2;
            // With its own hat on, an outfit is finished off: "hat=gas_mask".
            default -> what.startsWith("hat=") && LooksClient.worn(p, Slot.HAT) != null && LooksClient.worn(p, Slot.HAT).id().equals(what.substring(4));
        };
    }

    /** Legs of its own shape: the player's own are not drawn. With armour on them they are. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayer(RenderPlayerEvent.Pre e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || p.isSpectator() || LooksClient.worn(p, Slot.OUTFIT) != Look.WEREWOLF || !ALL.containsKey(Look.WEREWOLF)) return;
        if (has(p, "legs") || has(p, "feet")) return;
        // The game makes every part visible again before each player it draws.
        PlayerModel<AbstractClientPlayer> m = e.getRenderer().getModel();
        m.rightLeg.visible = m.leftLeg.visible = m.rightPants.visible = m.leftPants.visible = false;
    }

    // ------------------------------------------------------------------ drawing

    private static ModelPart part(PlayerModel<?> m, String on) {
        return switch (on) {
            case "head" -> m.head;
            case "right_arm" -> m.rightArm;
            case "left_arm" -> m.leftArm;
            case "right_leg" -> m.rightLeg;
            case "left_leg" -> m.leftLeg;
            default -> m.body;
        };
    }

    static void draw(Look l, PlayerModel<AbstractClientPlayer> m, boolean slim, PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer p, float amount, float t) {
        List<Piece> pieces = ALL.get(l);
        if (pieces == null) return;
        boolean busy = !p.onGround() || amount > 0.3F;
        int overlay = LivingEntityRenderer.getOverlayCoords(p, 0);
        for (int layer = 0; layer < 3; layer++) for (Piece piece : pieces) {
            if (!shown(piece, p, slim) || layer == 2 && piece.halo == null) continue;
            pose.pushPose();
            part(m, piece.on).translateAndRotate(pose);
            hang(piece.of, pose, m, amount, t, busy);
            place(piece, m, amount, t, busy);
            if (layer < 2) paint(l, piece, layer == 1, pose, buf, light, overlay, p, t);
            else {
                piece.part.translateAndRotate(pose);
                float stir = OutfitLife.stir(p, t - (int) t);
                LooksClient.halo(pose, buf, piece.halo[0] / 16, piece.halo[1] / 16, piece.halo[2] / 16, piece.halo[3] * (1 + 0.6F * stir), piece.rgb, 0.5F + 0.08F * Mth.sin(t * 0.35F) + 0.35F * stir);
            }
            pose.popPose();
        }
    }

    private static void paint(Look l, Piece piece, boolean glow, PoseStack pose, MultiBufferSource buf, int light, int overlay, AbstractClientPlayer p, float t) {
        if (piece.skin) {
            if (!glow) piece.part.render(pose, buf.getBuffer(RenderType.entityTranslucent(p.getSkinTextureLocation())), light, overlay);
            return;
        }
        int worn = glow ? 0 : OutfitLife.wearStage(p);
        ResourceLocation tex = new ResourceLocation(Nightblock.MODID, "textures/entity/outfit/" + l.id() + (glow ? "_glow.png" : worn > 0 ? "_wear" + worn + ".png" : ".png"));
        float stir = OutfitLife.stir(p, Minecraft.getInstance().getFrameTime());
        if (glow && piece.stirs) {
            // Made for the moment: it lights with the stir and fades with it.
            piece.part.render(pose, buf.getBuffer(RenderType.eyes(tex)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stir, stir, stir, 1);
            return;
        }
        if (glow && stir > 0.02F) {
            // Stirred: what glows in it flares, the light drawn a second time over the first.
            piece.part.render(pose, buf.getBuffer(RenderType.eyes(tex)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stir, stir, stir, 1);
        }
        if (glow && piece.pulse != null) {
            // Light that is added: dimmed, it fades away. Sharp at the top, so a star flares and is gone again.
            float k = Mth.sin(t * piece.pulse[0] + piece.pulse[1]);
            k = Math.max(stir, 0.08F + 0.92F * k * k * k * k * (k > 0 ? 1 : 0.15F));
            piece.part.render(pose, buf.getBuffer(RenderType.eyes(tex)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, k, k, k, 1);
            return;
        }
        piece.part.render(pose, buf.getBuffer(glow ? RenderType.eyes(tex) : RenderType.entityCutoutNoCull(tex)), glow ? LightTexture.FULL_BRIGHT : light, glow ? OverlayTexture.NO_OVERLAY : overlay);
    }

    /** To the end of the joints before this one. */
    private static void hang(Piece on, PoseStack pose, PlayerModel<?> m, float amount, float t, boolean busy) {
        if (on == null) return;
        hang(on.of, pose, m, amount, t, busy);
        place(on, m, amount, t, busy);
        on.part.translateAndRotate(pose);
    }

    /** Where a piece hangs: coat tails go with the legs, a tail wags, a lantern swings, wings beat (busy: running or in the air). */
    private static void place(Piece piece, PlayerModel<?> m, float amount, float t, boolean busy) {
        ModelPart q = piece.part;
        q.setPos(piece.x, piece.y, piece.z);
        q.setRotation(piece.xRot, piece.yRot, piece.zRot);
        if (piece.move.isEmpty()) return;
        float lean = m.body.xRot, r = m.rightLeg.xRot, l = m.leftLeg.xRot, stir = 0.02F * Mth.sin(t * 0.08F);
        switch (piece.move) {
            case "front", "front_r", "front_l" -> {
                float leg = piece.move.equals("front") ? Math.min(r, l) : piece.move.endsWith("r") ? r : l;
                q.xRot = Math.min(leg, 0) - lean - 0.05F - Math.abs(stir);
                if (lean > 0.1F) q.z -= 1;                             // crouched, the knees are out in front of the coat
            }
            case "back", "back_r", "back_l" -> {
                float leg = piece.move.equals("back") ? Math.max(r, l) : piece.move.endsWith("r") ? r : l;
                q.xRot = Math.max(leg, 0) - lean + 0.05F + Math.abs(stir);
            }
            case "hang" -> {
                q.xRot = Math.min(Math.min(r, l) * 0.8F, 0) - lean - 0.06F;
                q.zRot += 0.05F * Mth.sin(t * 0.11F) + 0.12F * amount * Mth.sin(t * 0.6F);
            }
            case "tail" -> {
                q.xRot += 0.35F * Math.min(amount, 1) - lean * 0.5F + 0.05F * Mth.sin(t * 0.07F);
                q.yRot = 0.28F * Mth.sin(t * (amount > 0.1F ? 0.5F : 0.16F));
                q.zRot = 0.3F * q.yRot;
            }
            case "joint" -> {
                // Each joint a little later than the one before it, so a wave runs down the tail.
                int n = 1;
                for (Piece o = piece.of; o != null; o = o.of) n++;
                float s = t * (amount > 0.1F ? 0.5F : 0.16F) - 0.7F * n;
                q.zRot = 0.2F * Mth.sin(s);
                q.xRot += 0.05F * Mth.sin(t * 0.07F - 0.6F * n);
            }
            case "wing", "wing_low" -> {
                float s = t * (busy ? 0.8F : 0.1F) - (piece.move.equals("wing") ? 0 : 0.5F);
                float beat = (busy ? 0.42F : 0.14F) * Mth.sin(s) + (busy ? 0.1F : 0);
                q.yRot += piece.x < 0 ? beat : -beat;
            }
            case "mantle" -> {
                q.xRot = 0.07F + 0.55F * Math.min(amount, 1) + 0.03F * Mth.sin(t * 0.07F) + 0.08F * amount * Mth.sin(t * 0.55F) - lean * 0.6F;
                q.zRot = 0.03F * Mth.sin(t * 0.05F);
            }
            case "ear" -> {
                // A twitch now and then.
                float k = t % 97;
                if (k < 6) q.zRot += (piece.x < 0 ? -0.25F : 0.25F) * Mth.sin(k / 6 * Mth.PI);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ my own arms

    /** Before the game draws the bare arm: the empty hand, the knife's, and those on a TaCZ gun all come through here. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onArm(RenderArmEvent e) {
        AbstractClientPlayer p = e.getPlayer();
        Look l = LooksClient.worn(p, Slot.OUTFIT);
        List<Piece> pieces = l == null ? null : ALL.get(l);
        if (pieces == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r)) return;
        // The same pose the game is about to give the arm (PlayerRenderer.renderHand).
        PlayerModel<AbstractClientPlayer> m = r.getModel();
        m.attackTime = 0;
        m.crouching = false;
        m.swimAmount = 0;
        m.rightArmPose = m.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        m.setupAnim(p, 0, 0, 0, 0, 0);
        boolean right = e.getArm() == HumanoidArm.RIGHT, slim = slim(p);
        ModelPart arm = right ? m.rightArm : m.leftArm;
        arm.xRot = 0;
        String on = right ? "right_arm" : "left_arm";
        for (int layer = 0; layer < 2; layer++) for (Piece piece : pieces) {
            if (!piece.on.equals(on) || piece.third || !shown(piece, p, slim)) continue;
            e.getPoseStack().pushPose();
            arm.translateAndRotate(e.getPoseStack());
            place(piece, m, 0, 0, false);
            paint(l, piece, layer == 1, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, p, p.tickCount + Minecraft.getInstance().getFrameTime());
            e.getPoseStack().popPose();
        }
    }

    static boolean slim(AbstractClientPlayer p) {
        return "slim".equals(p.getModelName());
    }
}
