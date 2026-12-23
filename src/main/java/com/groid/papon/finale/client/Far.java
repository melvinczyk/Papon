package com.groid.papon.finale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One of the crowd as it was last drawn (2026-12-22): on a machine that cannot keep up with the whole room, those at the back are posed anew every second to fourth picture and in between put
 * down again as they were, turned to the camera of now. A quarter of the work, and nobody up close is ever treated so. {@link #slow} says whether this machine needs it.
 */
final class Far extends MultiBufferSource.BufferSource {
    private static final com.mojang.blaze3d.vertex.BufferBuilder NONE = new com.mojang.blaze3d.vertex.BufferBuilder(256);
    /** Pictures come slower than this many milliseconds: help. Faster than the second: none needed. */
    private static final float HELP = 21, FINE = 13;
    private static float mean = 16;
    private static long last;
    private static boolean slow;
    static int picture;

    /** Once a picture. */
    static void picture() {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - last) / 1e6F);
        if (last != 0) mean += (ms - mean) * 0.08F;
        last = now;
        picture++;
        if (mean > HELP) slow = true;
        else if (mean < FINE) slow = false;
    }

    /** How many pictures one so far off keeps, itself included: 1 is every one its own. */
    static int keeps(double blocks) { return !slow || blocks < 12 ? 1 : blocks < 18 ? 2 : blocks < 26 ? 3 : 4; }

    private final List<Layer> layers = new ArrayList<>();
    private MultiBufferSource.BufferSource to;
    private Vec3 at = Vec3.ZERO;
    private int light, drawn = -100;
    private float time;
    /** Something of it goes its own way to the screen (a line, a strip): it cannot be kept. */
    private boolean never;

    Far() { super(NONE, java.util.Map.of()); }

    /** Whether it can be put down again as it was. */
    boolean good(int keeps, Vec3 at, float time) { return !never && picture - drawn < keeps && time >= this.time && time - this.time < 6 && at.equals(this.at); }

    /** To draw it into, instead of the batch. */
    Far record(MultiBufferSource.BufferSource to, Vec3 at, int light, float time) {
        this.to = to;
        this.at = at;
        this.light = light;
        this.time = time;
        drawn = picture;
        for (Layer l : layers) l.n = 0;
        return this;
    }

    boolean never() { return never; }

    /** What it holds is not to be shown. */
    void forget() { drawn = -100; }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (!type.canConsolidateConsecutiveGeometry()) { never = true; return to.getBuffer(type); }
        for (Layer l : layers) if (l.type == type) return l;
        Layer l = new Layer(type);
        layers.add(l);
        return l;
    }

    @Override public void endLastBatch() {}

    @Override public void endBatch() {}

    @Override public void endBatch(RenderType type) {}

    /** What was just drawn into it, from the camera's place and turn into the room's. */
    void keep(PoseStack pose, Vec3 cam) {
        Matrix4f back = new Matrix4f(pose.last().pose()).invert();
        Matrix3f turn = new Matrix3f(pose.last().normal()).invert();
        Vector3f v = new Vector3f();
        float ox = (float) (at.x - cam.x), oy = (float) (at.y - cam.y), oz = (float) (at.z - cam.z);
        for (Layer l : layers) for (int i = 0, k = 0; i < l.n; i++, k += Layer.F) {
            float[] f = l.f;
            back.transformPosition(v.set(f[k], f[k + 1], f[k + 2]));
            f[k] = v.x - ox; f[k + 1] = v.y - oy; f[k + 2] = v.z - oz;
            turn.transform(v.set(f[k + 5], f[k + 6], f[k + 7]));
            f[k + 5] = v.x; f[k + 6] = v.y; f[k + 7] = v.z;
        }
    }

    /** Put down where the camera sees it now, in the light of now. */
    void again(MultiBufferSource.BufferSource to, PoseStack pose, Vec3 cam, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float ox = (float) (at.x - cam.x), oy = (float) (at.y - cam.y), oz = (float) (at.z - cam.z);
        for (Layer l : layers) {
            if (l.n == 0) continue;
            VertexConsumer out = to.getBuffer(l.type);
            float[] f = l.f;
            for (int i = 0, k = 0, j = 0; i < l.n; i++, k += Layer.F, j += Layer.I) {
                float x = f[k] + ox, y = f[k + 1] + oy, z = f[k + 2] + oz, a = f[k + 5], b = f[k + 6], c = f[k + 7];
                int rgba = l.i[j], lit = l.i[j + 2];
                out.vertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
                        (rgba & 255) / 255F, (rgba >> 8 & 255) / 255F, (rgba >> 16 & 255) / 255F, (rgba >>> 24) / 255F, f[k + 3], f[k + 4], l.i[j + 1], lit == this.light ? light : lit,
                        n.m00 * a + n.m10 * b + n.m20 * c, n.m01 * a + n.m11 * b + n.m21 * c, n.m02 * a + n.m12 * b + n.m22 * c);
            }
        }
    }

    /** The corners of one picture of it. */
    private static final class Layer implements VertexConsumer {
        static final int F = 8, I = 3;
        final RenderType type;
        float[] f = new float[F * 256];
        int[] i = new int[I * 256];
        int n;
        private int fixed;
        private boolean one;

        Layer(RenderType type) { this.type = type; }

        private void room() {
            if ((n + 1) * F > f.length) { f = Arrays.copyOf(f, f.length * 2); i = Arrays.copyOf(i, i.length * 2); }
        }

        @Override
        public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            room();
            int k = n * F, j = n * I;
            f[k] = x; f[k + 1] = y; f[k + 2] = z; f[k + 3] = u; f[k + 4] = v; f[k + 5] = nx; f[k + 6] = ny; f[k + 7] = nz;
            i[j] = (int) (r * 255) & 255 | ((int) (g * 255) & 255) << 8 | ((int) (b * 255) & 255) << 16 | ((int) (a * 255) & 255) << 24;
            i[j + 1] = overlay;
            i[j + 2] = light;
            n++;
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            room();
            int k = n * F;
            f[k] = (float) x; f[k + 1] = (float) y; f[k + 2] = (float) z;
            i[n * I] = one ? fixed : -1;
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) { i[n * I] = r & 255 | (g & 255) << 8 | (b & 255) << 16 | (a & 255) << 24; return this; }

        @Override public VertexConsumer uv(float u, float v) { f[n * F + 3] = u; f[n * F + 4] = v; return this; }

        @Override public VertexConsumer overlayCoords(int u, int v) { i[n * I + 1] = u & 65535 | v << 16; return this; }

        @Override public VertexConsumer uv2(int u, int v) { i[n * I + 2] = u & 65535 | v << 16; return this; }

        @Override public VertexConsumer normal(float x, float y, float z) { f[n * F + 5] = x; f[n * F + 6] = y; f[n * F + 7] = z; return this; }

        @Override public void endVertex() { n++; }

        @Override public void defaultColor(int r, int g, int b, int a) { one = true; fixed = r & 255 | (g & 255) << 8 | (b & 255) << 16 | (a & 255) << 24; }

        @Override public void unsetDefaultColor() { one = false; }
    }
}
