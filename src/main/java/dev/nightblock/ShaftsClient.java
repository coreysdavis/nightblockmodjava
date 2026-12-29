package dev.nightblock;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The fletchers' arrows and what they leave: a rope up into nothing, chains to a staple, a line to the shooter's hand. */
final class ShaftsClient {
    private ShaftsClient() {}

    static final class Arrows extends ArrowRenderer<Shafts.Shaft> {
        private static final ResourceLocation[] SKINS = {skin("noose"), skin("chain"), skin("hook")};

        Arrows(EntityRendererProvider.Context c) {
            super(c);
        }

        private static ResourceLocation skin(String s) {
            return new ResourceLocation(Nightblock.MODID, "textures/entity/" + s + "_arrow.png");
        }

        @Override
        public ResourceLocation getTextureLocation(Shafts.Shaft s) {
            return SKINS[Math.floorMod(s.kind(), 3)];
        }
    }

    static final class Ropes extends EntityRenderer<Shafts.Bind> {
        Ropes(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public ResourceLocation getTextureLocation(Shafts.Bind b) {
            return Arrows.SKINS[0];
        }

        @Override
        public boolean shouldRender(Shafts.Bind b, Frustum f, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(Shafts.Bind b, float yaw, float part, PoseStack pose, MultiBufferSource src, int light) {
            Minecraft mc = Minecraft.getInstance();
            if (!(src instanceof MultiBufferSource.BufferSource buf)) return;
            Vec3 here = b.getPosition(part);
            Entity[] who = new Entity[4];
            for (int i = 0; i < 4; i++) who[i] = b.getEntityData().get(Shafts.Bind.WHO.get(i)) == 0 ? null : b.level().getEntity(b.getEntityData().get(Shafts.Bind.WHO.get(i)));
            pose.pushPose();
            pose.translate(-here.x, -here.y, -here.z);             // the cords are given in places of the world
            var m = pose.last().pose();
            if (b.kind() == Shafts.HOOK) {
                if (who[0] != null && who[1] != null) {
                    Vec3 hand = who[1].getPosition(part).add(new Vec3(-0.35, who[1].getBbHeight() * 0.62, 0.4).yRot((float) Math.toRadians(-who[1].getViewYRot(part))));
                    GearClient.cord(buf, m, mc, hand, middle(who[0], part), 0.035F, 0xB8A888, 0, 12);
                }
            } else for (Entity e : who) if (e != null) {
                if (b.kind() == Shafts.NOOSE) {
                    Vec3 neck = e.getPosition(part).add(0, e.getBbHeight() * 0.8, 0);
                    double w = Math.min(0.34, e.getBbWidth() * 0.42);
                    // Round the neck, and up to nothing at all.
                    for (int i = 0; i < 6; i++) GearClient.cord(buf, m, mc, round(neck, w, i), round(neck, w, i + 1), 0.05F, 0x9A7C4E, 0, 1);
                    GearClient.cord(buf, m, mc, neck.add(0, 0, w), new Vec3(here.x, here.y + 10, here.z), 0.045F, 0x9A7C4E, 0, 20);
                } else {
                    // A collar, and links from it to the staple in the floor: broad ones and narrow ones by turns.
                    Vec3 neck = e.getPosition(part).add(0, e.getBbHeight() * 0.78, 0), from = here.add(0, 0.08, 0);
                    double w = Math.min(0.36, e.getBbWidth() * 0.45);
                    for (int i = 0; i < 6; i++) GearClient.cord(buf, m, mc, round(neck, w, i), round(neck, w, i + 1), 0.09F, 0x3A3436, 0, 1);
                    Vec3 to = neck.add(from.subtract(neck).multiply(1, 0, 1).normalize().scale(w));
                    int n = Math.max(4, (int) (from.distanceTo(to) / 0.2));
                    for (int i = 0; i < n; i++) GearClient.cord(buf, m, mc, from.lerp(to, i / (double) n), from.lerp(to, (i + 1.0) / n), i % 2 == 0 ? 0.075F : 0.03F, i % 2 == 0 ? 0x4A4448 : 0x8A5A3C, 0, 1);
                }
            }
            pose.popPose();
        }

        private static Vec3 round(Vec3 c, double r, int i) {
            double a = i * Math.PI / 3;
            return c.add(Math.sin(a) * r, 0, Math.cos(a) * r);
        }

        private static Vec3 middle(Entity e, float part) {
            return e.getPosition(part).add(0, e.getBbHeight() * 0.55, 0);
        }
    }
}
