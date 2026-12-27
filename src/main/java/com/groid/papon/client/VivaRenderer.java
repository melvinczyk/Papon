package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.boss.VivaEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;

/** The two serpents one (boss/VivaEntity): one hide from its neck to its tail along the very road you run up, the first one's head on it; and the fire coming up inside. */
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
        SerpentModel head = SerpentModel.get("ouros_head");
        if (head == null) return;
        float t = e.time(partial), scale = (float) SkySerpentEntity.SCALE;
        double snout = VivaEntity.snout(t);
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
        hide(e, t, snout, pose, own);
        own.endBatch();
        RenderSystem.setShaderFogStart(fog[0]);
        RenderSystem.setShaderFogEnd(fog[1]);
        light(e, t, pose, ignored);
        fire(e, t, pose, ignored);
    }

    // ------------------------------------------------------------------ its body

    /** Texels to a block, as on the rest of it; a length of the pattern on its hide, in texels, and the rings of corners in one. */
    private static final float TEXEL = 16 / (float) SkySerpentEntity.SCALE, TILE = 47;
    private static final int RINGS = 9;
    private static final double STEP = TILE / TEXEL / RINGS;
    /** Round it from the middle of its back out over one side and under: {out, up} from its back; and where on its picture (u0, u1) each face between two of them is. */
    private static final float[][] SKIN = {{0, 0}, {2.75F, 0}, {3.55F, -0.75F}, {3.55F, -4.1F}, {2.5F, -5.3F}, {0, -5.3F}};
    private static final float[][] PAINT = {{65, 74.5F}, {74.5F, 78.5F}, {64, 76}, {83, 88}, {88, 97}};

    /**
     * One hide from its neck to its tail, bent the way the road under your feet is bent (2026-12-27: it was the sky serpents' straight lengths laid end to end, corners sticking out of the curve and gaps
     * between them, and you ran through the inside of every one). What you see of its back is what you stand on.
     */
    private static void hide(VivaEntity e, float t, double snout, PoseStack pose, MultiBufferSource buffers) {
        double neck = snout - SkySerpentEntity.HEAD + 1.6;
        int n = (int) Math.ceil((neck + 14) / STEP);
        if (n < 1) return;
        VertexConsumer v = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(tex("boros", "body")));
        Ring[] rings = new Ring[n + 1];
        for (int i = 0; i <= n; i++) rings[i] = new Ring(e, Math.max(-14, neck - i * STEP), t);
        for (int i = 0; i < n; i++) {
            Ring a = rings[i], b = rings[i + 1];
            float v0 = i % RINGS * TILE / RINGS, v1 = v0 + (float) ((a.u - b.u) * TEXEL);
            for (int side = -1; side <= 1; side += 2) for (int k = 0; k + 1 < SKIN.length; k++) {
                float[] p = PAINT[k];
                float u0 = k == 0 && side < 0 ? 130 - p[0] : p[0], u1 = k == 0 && side < 0 ? 130 - p[1] : p[1];
                Vec3 a0 = a.at(side * SKIN[k][0], SKIN[k][1]), a1 = a.at(side * SKIN[k + 1][0], SKIN[k + 1][1]), b0 = b.at(side * SKIN[k][0], SKIN[k][1]), b1 = b.at(side * SKIN[k + 1][0], SKIN[k + 1][1]);
                Vec3 normal = a.turn(side * (SKIN[k][1] - SKIN[k + 1][1]), SKIN[k + 1][0] - SKIN[k][0]).normalize();
                quad(v, pose, normal, 255 - 14 * k, a0, u0, v0, a1, u1, v0, b1, u1, v1, b0, u0, v1);
            }
            // a mane of feathers down either edge of the road: leaning out, never in front of you
            if (a.u > 1) for (int side = -1; side <= 1; side += 2) {
                float stir = 0.12F * Mth.sin(t * 0.23F + i * 1.3F + side), tall = 1.9F + 0.3F * Mth.sin(i * 2.1F);
                Vec3 lean = a.turn(side * (0.85 + stir), 0.75).scale(tall * a.girth), r0 = a.at(side * 3.2F, -0.35F), r1 = b.at(side * 3.2F, -0.35F);
                float f0 = 10.5F * ((i * 7 + (side > 0 ? 3 : 0)) % 30);
                quad(v, pose, a.turn(side, 1).normalize(), 255, r0, f0, 414, r1, f0 + 10, 414, r1.add(lean), f0 + 10, 384, r0.add(lean), f0, 384);
            }
        }
    }

    /** A cut through it, {@code u} along. */
    private static final class Ring {
        final double u, girth, cos, sin;
        final Vec3 top, out;

        Ring(VivaEntity e, double u, float t) {
            this.u = u;
            girth = VivaEntity.girth(u);
            double a = VivaEntity.lean(t) * Mth.clamp(u / 12, 0, 1);
            cos = Math.cos(a);
            sin = -Math.sin(a);
            top = e.top(u, t).subtract(e.position());
            out = e.out(u);
        }

        /** (over it goes toward the side it rolls to: that side goes down) */
        Vec3 turn(double x, double y) { return out.scale(x * cos - y * sin).add(0, x * sin + y * cos, 0); }

        Vec3 at(float x, float y) { return top.add(turn(x * girth, y * girth)); }
    }

    private static void quad(VertexConsumer v, PoseStack pose, Vec3 n, int lit, Vec3 a, float au, float av, Vec3 b, float bu, float bv, Vec3 c, float cu, float cv, Vec3 d, float du, float dv) {
        corner(v, pose, n, lit, a, au, av);
        corner(v, pose, n, lit, b, bu, bv);
        corner(v, pose, n, lit, c, cu, cv);
        corner(v, pose, n, lit, d, du, dv);
    }

    private static void corner(VertexConsumer v, PoseStack pose, Vec3 n, int lit, Vec3 p, float u, float w) {
        v.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z).color(lit, lit, lit, 255).uv(u / 512, w / 768).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), (float) n.x, (float) n.y, (float) n.z).endVertex();
    }

    /** What its back tells you: light running up the middle of it (that way); a buck coming down it, burning; the edge it is about to roll you off. */
    private static void light(VivaEntity e, float t, PoseStack pose, MultiBufferSource buffers) {
        if (t < VivaEntity.ROAD) return;
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        float in = Mth.clamp((t - VivaEntity.ROAD) / 14, 0, 1);
        double step = 0.9;
        float tip = 0;
        for (int[] r : VivaEntity.ROLLS) if (t >= r[0] - 14 && t < r[0] + VivaEntity.ROLL) tip = r[1] * Mth.clamp((t - r[0] + 14) / 8, 0, 1) * Mth.clamp((r[0] + VivaEntity.ROLL - t) / 8, 0, 1);
        for (double u = 0.5; u < VivaEntity.LONG - 6; u += step) {
            Ring a = new Ring(e, u, t), b = new Ring(e, u + step, t);
            float run = (float) Math.pow(0.5 + 0.5 * Math.sin(u * 0.42 - t * 0.38), 6), buck = (float) VivaEntity.buck(u + step / 2, t);
            strip(g, pose, a, b, -0.8F, 0.8F, 0.05F, 0.3F, 1, 0.72F, 0.55F * run * in);
            if (buck > 0.05F) strip(g, pose, a, b, -3.1F, 3.1F, 0.07F, 1, 0.62F, 0.15F, 0.75F * buck);
            if (tip != 0) strip(g, pose, a, b, tip > 0 ? 1.7F : -3.3F, tip > 0 ? 3.3F : -1.7F, 0.06F, 1, 0.24F, 0.16F, 0.5F * Math.abs(tip) * (0.7F + 0.3F * Mth.sin(t * 0.9F)));
        }
    }

    private static void strip(VertexConsumer g, PoseStack pose, Ring a, Ring b, float x0, float x1, float up, float cr, float cg, float cb, float al) {
        var m = pose.last().pose();
        Vec3[] c = {a.at(x0, up), a.at(x1, up), b.at(x1, up), b.at(x0, up)};
        for (int i = 0; i < 8; i++) {
            Vec3 p = c[i < 4 ? i : 7 - i];
            g.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(cr, cg, cb, al).endVertex();
        }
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
