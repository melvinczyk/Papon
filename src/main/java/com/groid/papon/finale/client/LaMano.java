package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.finale.Road;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * El Gigante's hand in Act II (Road.hand): the forearm's two bones out of the hill, its black sleeve, the shirt cuff and a gold link,
 * the palm's four bones and three joints a finger curling with the grip (or a fist with the middle finger cocked for the flick), the
 * thumb (up for the thumbs up). The same shapes as the animatic's (tools/finale_mobs.hand): keep them in step.
 */
final class LaMano {
    private LaMano() {}

    private static final ResourceLocation WHITE = PaponMod.id("textures/misc/white.png");
    private static final float[] BONE = {0.93F, 0.90F, 0.80F}, SLEEVE = {0.08F, 0.07F, 0.09F}, SHIRT = {0.95F, 0.95F, 0.93F}, GOLD = {0.95F, 0.75F, 0.25F};

    static void draw(Road.Hand h, PoseStack pose, MultiBufferSource buffers, Vec3 cam) {
        if (!h.shown()) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        Matrix4f m = pose.last().pose();
        double yaw = Math.toRadians(h.yaw());
        Vec3 f = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), u = new Vec3(0, 1, 0), x = u.cross(f);
        Vec3 wrist = h.wrist().subtract(cam), root = h.root().subtract(cam);
        boolean flicking = h.yaw() < 45;
        double g = h.grip(), fl = h.flick(), th = h.thumb();
        // the forearm
        Vec3 arm = wrist.subtract(root), d = arm.normalize();
        Vec3 side = d.cross(u);
        side = side.length() < 1e-6 ? x : side.normalize();
        for (double s : new double[]{-0.5, 0.5})
            prism(vc, m, root.add(side.scale(s * 1.1)), wrist.add(side.scale(s * 0.8)).subtract(d.scale(0.6)), 0.75, 0.64, BONE);
        prism(vc, m, wrist.subtract(d.scale(3.4)), wrist.subtract(d.scale(1.0)), 2.5, 2.5, SLEEVE);
        prism(vc, m, wrist.subtract(d.scale(1.25)), wrist.subtract(d.scale(0.55)), 2.8, 2.8, SHIRT);
        prism(vc, m, wrist.subtract(d.scale(0.95)).add(0, 1.4, 0), wrist.subtract(d.scale(0.75)).add(0, 1.4, 0), 0.35, 0.3, GOLD);
        // the palm and the fingers
        prism(vc, m, at(wrist, x, u, f, 0, 0, -0.2), at(wrist, x, u, f, 0, 0, 1.3), 2.4, 0.9, BONE);
        double[] xs = {-1.65, -0.55, 0.55, 1.65};
        for (int i = 0; i < 4; i++) {
            Vec3 base = at(wrist, x, u, f, xs[i] * 0.55, 0, 1.1), knuckle = at(wrist, x, u, f, xs[i], -0.05, 4.1);
            prism(vc, m, base, knuckle, 0.6, 0.51, BONE);
            prism(vc, m, knuckle.subtract(f.scale(0.35)), knuckle.add(f.scale(0.35)), 0.8, 0.7, BONE);
            double c = flicking ? Math.max(i != 1 ? 1.0 : 1.15 * (1 - fl), th * 1.2) : 0.15 + 0.95 * g;
            Vec3 p = knuckle;
            double ang = 0;
            double[] lengths = {1.7, 1.25, 0.95};
            for (int k = 0; k < 3; k++) {
                ang += c * Math.toRadians(62);
                Vec3 q = p.add(f.scale(Math.cos(ang) * lengths[k])).subtract(u.scale(Math.sin(ang) * lengths[k]));
                double w = 0.52 - 0.06 * k;
                prism(vc, m, p, q, w, w * 0.85, BONE);
                p = q;
            }
        }
        // the thumb
        Vec3 t0 = at(wrist, x, u, f, 2.2, -0.1, 0.6);
        Vec3 tdir = f.scale(0.75).add(x.scale(0.55)).scale(1 - th).add(u.scale(th)).normalize();
        if (!flicking) tdir = tdir.scale(1 - g).add(f.scale(0.4).subtract(u.scale(0.9)).scale(g)).normalize();
        Vec3 p = t0;
        for (double length : new double[]{1.4, 1.1, 0.85}) {
            Vec3 q = p.add(tdir.scale(length));
            prism(vc, m, p, q, 0.58, 0.49, BONE);
            p = q;
        }
    }

    private static Vec3 at(Vec3 wrist, Vec3 x, Vec3 u, Vec3 f, double a, double b, double c) {
        return wrist.add(x.scale(a)).add(u.scale(b)).add(f.scale(c));
    }

    /** A box from a to b, w across and h up: six faces, shaded by which way they face (it is full bright: the bone glows). */
    private static void prism(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, double w, double h, float[] col) {
        Vec3 fw = b.subtract(a);
        Vec3 dir = fw.length() < 1e-6 ? new Vec3(0, 0, 1) : fw.normalize();
        Vec3 r = dir.cross(new Vec3(0, 1, 0));
        if (r.length() < 1e-4) r = dir.cross(new Vec3(1, 0, 0));
        r = r.normalize();
        Vec3 up = r.cross(dir);
        Vec3[] c = new Vec3[8];
        int[][] sg = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            c[i] = a.add(r.scale(sg[i][0] * w / 2)).add(up.scale(sg[i][1] * h / 2));
            c[i + 4] = c[i].add(fw);
        }
        int[][] faces = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {3, 7, 6, 2}, {0, 1, 5, 4}};
        for (int[] q : faces) {
            Vec3 n = c[q[1]].subtract(c[q[0]]).cross(c[q[2]].subtract(c[q[0]]));
            n = n.length() < 1e-9 ? new Vec3(0, 1, 0) : n.normalize();
            float shade = (float) (0.62 + 0.38 * Math.max(0, n.y) + 0.12 * Math.abs(n.x));
            for (int k : q) vc.vertex(m, (float) c[k].x, (float) c[k].y, (float) c[k].z)
                    .color(Math.min(1F, col[0] * shade), Math.min(1F, col[1] * shade), Math.min(1F, col[2] * shade), 1F)
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal((float) n.x, (float) n.y, (float) n.z).endVertex();
        }
    }
}
