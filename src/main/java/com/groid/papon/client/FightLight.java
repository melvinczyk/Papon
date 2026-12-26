package com.groid.papon.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The fight's scenes' light (sheets and round glows), as bright as tools/fight_draw.py draws it, which is the picture the user says yes to
 * (2026-12-25: in the game it was about half that). There a sheet is seen from both its sides at once, a glow fades evenly from its middle
 * to its rim, and neither stops at 1. The finale has its own (finale/client/FinaleFx).
 */
final class FightLight {
    private static final int SIDES = 18;

    private FightLight() {}

    static void draw(Matrix4f m, VertexConsumer vc, Iterable<float[]> quads, Iterable<float[]> glows, Vec3 cam) {
        for (float[] q : quads) sheet(m, vc, q, cam);
        for (float[] g : glows) glow(m, vc, g, cam);
    }

    private static void sheet(Matrix4f m, VertexConsumer vc, float[] q, Vec3 cam) {
        float top = Math.max(1, Math.max(q[12], Math.max(q[13], q[14]))), a = 2 * q[15] * top, b = 2 * q[16] * top;
        int layers = Mth.ceil(Math.min(4, Math.max(a, b)));
        for (int k = 0; k < layers; k++) for (int side = 0; side < 2; side++) for (int j = 0; j < 4; j++) {
            int i = side == 0 ? j : 3 - j;
            vc.vertex(m, (float) (q[i * 3] - cam.x), (float) (q[i * 3 + 1] - cam.y), (float) (q[i * 3 + 2] - cam.z))
                    .color(unit(q[12] / top), unit(q[13] / top), unit(q[14] / top), unit((i < 2 ? a : b) / layers)).endVertex();
        }
    }

    private static void glow(Matrix4f m, VertexConsumer vc, float[] g, Vec3 cam) {
        Vec3 at = new Vec3(g[0], g[1], g[2]).subtract(cam), to = at.normalize(), side = to.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(to);
        float top = Math.max(1, Math.max(g[4], Math.max(g[5], g[6]))), a = g[7] * top;
        int layers = Mth.ceil(Math.min(4, a));
        for (int k = 0; k < layers; k++) for (int s = 0; s < SIDES; s++) {
            // (wound to face the eye: the glow type leaves out what faces away)
            point(m, vc, g, at, top, a / layers);
            point(m, vc, g, rim(at, side, up, g[3], s), top, 0);
            point(m, vc, g, rim(at, side, up, g[3], s + 1), top, 0);
            point(m, vc, g, at, top, a / layers);
        }
    }

    private static Vec3 rim(Vec3 at, Vec3 side, Vec3 up, float r, int s) {
        float a = Mth.TWO_PI * s / SIDES;
        return at.add(side.scale(Mth.cos(a) * r)).add(up.scale(Mth.sin(a) * r));
    }

    private static void point(Matrix4f m, VertexConsumer vc, float[] g, Vec3 p, float top, float alpha) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(unit(g[4] / top), unit(g[5] / top), unit(g[6] / top), unit(alpha)).endVertex();
    }

    private static float unit(float v) { return Mth.clamp(v, 0F, 1F); }
}
