package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.boss.VivaEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;

/** The two serpents one (boss/VivaEntity): a length of the one, a length of the other, gold and green by turns, the first one's head on it; and the fire coming up inside. */
public class VivaRenderer extends EntityRenderer<VivaEntity> {
    public VivaRenderer(EntityRendererProvider.Context c) { super(c); }

    /** The one there is: while it is, they are not in the sky. */
    static VivaEntity it() {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        for (VivaEntity e : mc.level.getEntitiesOfClass(VivaEntity.class, mc.player.getBoundingBox().inflate(140))) return e;
        return null;
    }

    @Override
    public boolean shouldRender(VivaEntity e, Frustum f, double x, double y, double z) { return true; }

    private static ResourceLocation tex(String kind, String part) { return PaponMod.id("textures/entity/serpent_" + kind + "_" + part + ".png"); }

    @Override
    public void render(VivaEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource ignored, int light) {
        SerpentModel[] body = {SerpentModel.get("ouros_body"), SerpentModel.get("boros_body")};
        SerpentModel head = SerpentModel.get("ouros_head");
        if (head == null || body[0] == null || body[1] == null) return;
        float t = e.time(partial), scale = (float) SkySerpentEntity.SCALE;
        double snout = VivaEntity.snout(t), roll = VivaEntity.roll(t);
        Vec3 o = e.getPosition(partial);
        float[] fog = {RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd()};
        RenderSystem.setShaderFogStart(Math.max(fog[0], 600F));
        RenderSystem.setShaderFogEnd(Math.max(fog[1], 900F));
        var own = SkySerpentRenderer.OWN;
        float open = 0.35F + 0.25F * Mth.sin(t * 0.21F);
        for (int b : VivaEntity.BUCKS) open = Math.max(open, Mth.clamp(1 - Math.abs(t - b - 4) / 16, 0, 1));
        head.gape(open, t);
        SkySerpentRenderer.ruffle(head, "crest_", t);
        SkySerpentRenderer.place(pose, e.at(snout, t).subtract(o), e.at(snout - SkySerpentEntity.HEAD, t).subtract(o), () -> SkySerpentRenderer.draw(head.root, pose, own, tex("ouros", "head"), LightTexture.FULL_BRIGHT, scale));
        int i = 0;
        for (double u = snout - SkySerpentEntity.HEAD; u > -14; u -= SkySerpentEntity.SEGMENT, i++) {
            int k = i % 2;
            String kind = k == 0 ? "ouros" : "boros";
            SerpentModel m = body[k];
            ModelPart main = m.part("body"), tail = m.part("tail"), collar = m.part("collar"), seg = m.part(kind + "_segment");
            if (main != null) main.visible = true;
            if (tail != null) tail.visible = false;
            // (the ruff at its neck only: anywhere else it is feathers in your face all the way up)
            if (collar != null) collar.visible = i == 0;
            if (seg != null) seg.zRot = 0;
            float twist = (float) (-0.3 * roll) + 0.03F * Mth.sin(t * 0.07F - i * 0.5F);
            SkySerpentRenderer.place(pose, e.at(u, t).subtract(o), e.at(u - SkySerpentEntity.SEGMENT, t).subtract(o), () -> {
                pose.mulPose(Axis.ZP.rotation(twist));
                SkySerpentRenderer.draw(m.root, pose, own, tex(kind, "body"), LightTexture.FULL_BRIGHT, scale);
            });
        }
        own.endBatch();
        RenderSystem.setShaderFogStart(fog[0]);
        RenderSystem.setShaderFogEnd(fog[1]);
        fire(e, t, pose, ignored);
    }

    /** What is coming up: a green sea of it, its light licking up in sheets. */
    private static void fire(VivaEntity e, float t, PoseStack pose, MultiBufferSource buffers) {
        double h = VivaEntity.fire(t);
        if (h < 0) return;
        float in = Mth.clamp((t - VivaEntity.FIRE) / 16, 0, 1);
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        var m = pose.last().pose();
        int cuts = 40;
        float[] rings = {0, 4, 8, 12, 17, 23, 30};
        for (int layer = 0; layer < 2; layer++) for (int r = 0; r + 1 < rings.length; r++) for (int i = 0; i < cuts; i++) {
            // (from above and from under it: one side of a glow is all there is)
            float[][] c = {{rings[r], i}, {rings[r + 1], i}, {rings[r + 1], i + 1}, {rings[r], i + 1}, {rings[r], i + 1}, {rings[r + 1], i + 1}, {rings[r + 1], i}, {rings[r], i}};
            for (float[] p : c) {
                float a = Mth.TWO_PI * (p[1] % cuts) / cuts, x = Mth.cos(a) * p[0], z = Mth.sin(a) * p[0];
                float wave = Mth.sin(x * 0.6F + t * 0.13F + layer * 2) + Mth.sin(z * 0.7F - t * 0.17F + layer), lit = 0.5F + 0.22F * wave;
                float al = in * (p[0] >= 30 ? 0 : 0.62F * lit) * (layer == 0 ? 1 : 0.6F);
                g.vertex(m, x, (float) h + 0.22F * wave - 0.5F * layer, z).color(0.14F + 0.35F * Math.max(0, lit - 0.6F), 0.95F, 0.42F, al).endVertex();
            }
        }
        for (int i = 0; i < 46; i++) {
            float a = i * 2.39996F, r = 14.5F * Mth.sqrt((i + 0.5F) / 46), x = Mth.cos(a) * r, z = Mth.sin(a) * r, f = 0.5F + 0.5F * Mth.sin(t * 0.4F + i * 1.7F), up = 1.1F + 2.1F * f, w = 0.5F;
            float dx = Mth.cos(i * 1.3F) * w, dz = Mth.sin(i * 1.3F) * w, y = (float) h - 0.1F;
            g.vertex(m, x - dx, y, z - dz).color(0.2F, 1, 0.45F, 0.6F * in).endVertex();
            g.vertex(m, x + dx, y, z + dz).color(0.2F, 1, 0.45F, 0.6F * in).endVertex();
            g.vertex(m, x + dx * 0.2F, y + up, z + dz * 0.2F).color(0.5F, 1, 0.5F, 0).endVertex();
            g.vertex(m, x - dx * 0.2F, y + up, z - dz * 0.2F).color(0.5F, 1, 0.5F, 0).endVertex();
            g.vertex(m, x - dx * 0.2F, y + up, z - dz * 0.2F).color(0.5F, 1, 0.5F, 0).endVertex();
            g.vertex(m, x + dx * 0.2F, y + up, z + dz * 0.2F).color(0.5F, 1, 0.5F, 0).endVertex();
            g.vertex(m, x + dx, y, z + dz).color(0.2F, 1, 0.45F, 0.6F * in).endVertex();
            g.vertex(m, x - dx, y, z - dz).color(0.2F, 1, 0.45F, 0.6F * in).endVertex();
        }
    }

    // ------------------------------------------------------------------ you on it

    static void slide() {
        var p = Minecraft.getInstance().player;
        VivaEntity e = p == null || p.isSpectator() ? null : it();
        if (e == null || !p.onGround() || !e.carries(p.position(), e.time(0))) return;
        double k = VivaEntity.roll(e.time(0));
        p.setDeltaMovement(p.getDeltaMovement().add(new Vec3(p.getX() - e.getX(), 0, p.getZ() - e.getZ()).normalize().scale(0.055 * k)));
    }

    static void camera(ViewportEvent.ComputeCameraAngles event) {
        var p = Minecraft.getInstance().player;
        VivaEntity e = Cinematic.isActive() || p == null ? null : it();
        if (e == null) return;
        float t = e.time((float) event.getPartialTick());
        if (!e.carries(p.position(), t)) return;
        Vec3 out = new Vec3(p.getX() - e.getX(), 0, p.getZ() - e.getZ()).normalize(), look = Vec3.directionFromRotation(0, event.getYaw());
        event.setRoll(event.getRoll() + (float) (15 * VivaEntity.roll(t) * out.dot(new Vec3(-look.z, 0, look.x))));
    }

    @Override
    public ResourceLocation getTextureLocation(VivaEntity e) { return tex("ouros", "body"); }
}
