package com.groid.papon.finale.client;

import com.groid.papon.client.PaponRenderTypes;
import com.groid.papon.finale.OfrendaFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws Act I's light and paper as {@link OfrendaFx} works them out: solid paint first, then everything that only adds light. */
final class FinaleFx {
    private FinaleFx() {}

    /** A glow's shape: how bright it is at each ring out from its middle (as tools/finale_render.py's: soft, gone at the edge). */
    private static final float[] RINGS = {0F, 0.2F, 0.4F, 0.65F, 1F}, BRIGHT = {1F, 0.64F, 0.36F, 0.12F, 0F};
    private static final int SIDES = 14;

    static void draw(float time, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        OfrendaFx.Frame f = OfrendaFx.at(time, cam);
        if (f.quads().isEmpty() && f.glows().isEmpty()) return;
        Matrix4f mat = pose.last().pose();
        VertexConsumer paint = buffers.getBuffer(RenderType.debugQuads());
        for (float[] q : f.quads()) if (q[17] == 0) quad(mat, paint, q, cam);
        buffers.endBatch(RenderType.debugQuads());
        VertexConsumer light = buffers.getBuffer(PaponRenderTypes.glow());
        // rays and rings face any way: both windings, so whichever side is seen is drawn (the glow type culls back faces)
        for (float[] q : f.quads()) if (q[17] != 0) { quad(mat, light, q, cam); back(mat, light, q, cam); }
        for (float[] g : f.glows()) glow(mat, light, g, cam);
        buffers.endBatch(PaponRenderTypes.glow());
    }

    private static void quad(Matrix4f mat, VertexConsumer vc, float[] q, Vec3 cam) {
        for (int i = 0; i < 4; i++) {
            vc.vertex(mat, (float) (q[i * 3] - cam.x), (float) (q[i * 3 + 1] - cam.y), (float) (q[i * 3 + 2] - cam.z))
                    .color(unit(q[12]), unit(q[13]), unit(q[14]), unit(q[i < 2 ? 15 : 16])).endVertex();
        }
    }

    private static void back(Matrix4f mat, VertexConsumer vc, float[] q, Vec3 cam) {
        for (int i = 3; i >= 0; i--) {
            vc.vertex(mat, (float) (q[i * 3] - cam.x), (float) (q[i * 3 + 1] - cam.y), (float) (q[i * 3 + 2] - cam.z))
                    .color(unit(q[12]), unit(q[13]), unit(q[14]), unit(q[i < 2 ? 15 : 16])).endVertex();
        }
    }

    private static void glow(Matrix4f mat, VertexConsumer vc, float[] g, Vec3 cam) {
        Vec3 at = new Vec3(g[0], g[1], g[2]).subtract(cam), to = at.normalize();
        Vec3 side = to.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(to);
        for (int s = 0; s < SIDES; s++) {
            float a = Mth.TWO_PI * s / SIDES, b = Mth.TWO_PI * (s + 1) / SIDES;
            for (int r = 0; r + 1 < RINGS.length; r++) {
                // wound to face the eye: the glow type culls back faces (the other way round every glow went unseen in game)
                point(mat, vc, g, at, side, up, a, r);
                point(mat, vc, g, at, side, up, a, r + 1);
                point(mat, vc, g, at, side, up, b, r + 1);
                point(mat, vc, g, at, side, up, b, r);
            }
        }
    }

    private static void point(Matrix4f mat, VertexConsumer vc, float[] g, Vec3 at, Vec3 side, Vec3 up, float angle, int ring) {
        Vec3 p = at.add(side.scale(Mth.cos(angle) * RINGS[ring] * g[3])).add(up.scale(Mth.sin(angle) * RINGS[ring] * g[3]));
        vc.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(unit(g[4]), unit(g[5]), unit(g[6]), unit(g[7] * BRIGHT[ring])).endVertex();
    }

    private static float unit(float v) { return Mth.clamp(v, 0F, 1F); }
}
