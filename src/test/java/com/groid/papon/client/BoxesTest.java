package com.groid.papon.client;

import com.groid.cine.sim.geo.GeoSim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link Boxes} puts down what GeckoLib and the stands' old loop did: the same corners, in the same order. */
class BoxesTest {
    /** Keeps what it is given. */
    private static final class Kept implements VertexConsumer {
        float[] all = new float[1 << 20];
        int n;

        @Override public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            if (n + 14 > all.length) all = Arrays.copyOf(all, all.length * 2);
            for (float k : new float[]{x, y, z, r, g, b, a, u, v, overlay, light, nx, ny, nz}) all[n++] = k;
        }
        float[] got() { return Arrays.copyOf(all, n); }
        @Override public VertexConsumer vertex(double x, double y, double z) { throw new IllegalStateException(); }
        @Override public VertexConsumer color(int r, int g, int b, int a) { throw new IllegalStateException(); }
        @Override public VertexConsumer uv(float u, float v) { throw new IllegalStateException(); }
        @Override public VertexConsumer overlayCoords(int u, int v) { throw new IllegalStateException(); }
        @Override public VertexConsumer uv2(int u, int v) { throw new IllegalStateException(); }
        @Override public VertexConsumer normal(float x, float y, float z) { throw new IllegalStateException(); }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }

    private static void gecko(PoseStack ps, GeoCube cube, VertexConsumer to) {
        ps.pushPose();
        RenderUtils.translateToPivotPoint(ps, cube);
        RenderUtils.rotateMatrixAroundCube(ps, cube);
        RenderUtils.translateAwayFromPivotPoint(ps, cube);
        for (GeoQuad q : cube.quads()) {
            if (q == null) continue;
            Vector3f n = ps.last().normal().transform(new Vector3f(q.normal()));
            RenderUtils.fixInvertedFlatCube(cube, n);
            for (GeoVertex v : q.vertices()) {
                Vector4f p = ps.last().pose().transform(new Vector4f(v.position().x(), v.position().y(), v.position().z(), 1));
                to.vertex(p.x, p.y, p.z, 0.9F, 0.8F, 0.7F, 1, v.texU(), v.texV(), 3, 5, n.x, n.y, n.z);
            }
        }
        ps.popPose();
    }

    private static void stands(PoseStack ps, GeoBone bone, VertexConsumer to) {
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        Vector3f n3 = new Vector3f();
        Vector4f v4 = new Vector4f();
        for (GeoCube cube : bone.getCubes()) for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            nm.transform(n3.set(quad.normal()));
            GeoVertex first = quad.vertices()[0];
            m.transform(v4.set(first.position().x(), first.position().y(), first.position().z(), 1));
            if (n3.x() * v4.x() + n3.y() * v4.y() + n3.z() * v4.z() > 0) continue;
            for (GeoVertex vert : quad.vertices()) {
                m.transform(v4.set(vert.position().x(), vert.position().y(), vert.position().z(), 1));
                to.vertex(v4.x(), v4.y(), v4.z(), 0.9F, 0.8F, 0.7F, 1, vert.texU(), vert.texV(), 3, 5, n3.x(), n3.y(), n3.z());
            }
        }
    }

    private static PoseStack somewhere(int i) {
        PoseStack ps = new PoseStack();
        ps.translate(3 - i, 0.4 * i - 2, -6 - i);
        ps.mulPose(Axis.YP.rotationDegrees(37 * i));
        ps.mulPose(Axis.XP.rotationDegrees(23 * i));
        ps.scale(0.8F, 0.8F + 0.1F * (i % 3), 0.8F);
        return ps;
    }

    private static void bones(List<GeoBone> in, List<GeoBone> out) { for (GeoBone b : in) { out.add(b); bones(b.getChildBones(), out); } }

    @Test
    void theSameCorners() throws Exception {
        for (String rig : new String[]{"papon_boss", "papon_ascended", "papon_muertos", "mariachi", "salsa_dancer", "arena_fan", "wandering_papon"}) {
            List<GeoBone> all = new java.util.ArrayList<>();
            bones(GeoSim.model("assets/papon/geo/entity/" + rig + ".geo.json").topLevelBones(), all);
            int put = 0;
            for (int i = 0; i < 10; i++) for (GeoBone b : all) {
                if (b.getCubes().isEmpty()) continue;
                PoseStack ps = somewhere(i);
                Kept was = new Kept(), now = new Kept();
                for (GeoCube c : b.getCubes()) gecko(ps, c, was);
                new Boxes(b.getCubes(), true).put(ps.last().pose(), ps.last().normal(), now, 5, 3, 0.9F, 0.8F, 0.7F, 1, false);
                assertEquals(was.n, now.n, rig + " " + b.getName());
                assertArrayEquals(was.got(), now.got(), 2e-4F, rig + " " + b.getName());
                put += now.n;
                if (!rig.equals("arena_fan")) continue;
                was.n = now.n = 0;
                stands(ps, b, was);
                new Boxes(b.getCubes(), false).put(ps.last().pose(), ps.last().normal(), now, 5, 3, 0.9F, 0.8F, 0.7F, 1, true);
                assertEquals(was.n, now.n, "seen " + b.getName());
                assertArrayEquals(was.got(), now.got(), 2e-4F, "seen " + b.getName());
            }
            assertTrue(put > 0);
        }
    }
}
