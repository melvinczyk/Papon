package com.groid.papon.client;

import com.groid.papon.finale.client.Quick;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * A bone's boxes as plain numbers (2026-12-28): GeckoLib works out each box's own turn again every frame and makes a new object for each of its corners, for boxes that never move on their
 * bone. Here that is done once, and the corners go straight to memory ({@link Quick}). The same corners in the same order as GeckoLib's own (client/BoxesTest).
 */
public final class Boxes {
    // (by the bone itself: two rigs' bones of one name are equal to each other)
    private static final Map<GeoBone, Boxes> ALL = new IdentityHashMap<>();

    /** The models are read again. */
    public static void clear() { ALL.clear(); }

    /** Five numbers a corner: where it is on the bone, and on the picture; four corners a side. */
    private final float[] corners;
    private final float[] normals;
    /** Which of a side's normal's directions are never negative: a flat box is lit alike from both sides (RenderUtils.fixInvertedFlatCube). */
    private final byte[] flat;

    /** {@code turned}: each box turned about itself as the model has it (the stands never did). */
    Boxes(List<GeoCube> cubes, boolean turned) {
        int n = 0;
        for (GeoCube c : cubes) for (GeoQuad q : c.quads()) if (q != null) n++;
        corners = new float[n * 20];
        normals = new float[n * 3];
        flat = new byte[n];
        int f = 0;
        for (GeoCube c : cubes) {
            PoseStack own = new PoseStack();
            if (turned) {
                RenderUtils.translateToPivotPoint(own, c);
                RenderUtils.rotateMatrixAroundCube(own, c);
                RenderUtils.translateAwayFromPivotPoint(own, c);
            }
            boolean x = c.size().x() == 0, y = c.size().y() == 0, z = c.size().z() == 0;
            for (GeoQuad q : c.quads()) {
                if (q == null) continue;
                Vector3f side = own.last().normal().transform(new Vector3f(q.normal()));
                normals[f * 3] = side.x;
                normals[f * 3 + 1] = side.y;
                normals[f * 3 + 2] = side.z;
                flat[f] = (byte) ((y || z ? 1 : 0) | (x || z ? 2 : 0) | (x || y ? 4 : 0));
                for (int k = 0; k < 4; k++) {
                    GeoVertex v = q.vertices()[k];
                    Vector4f p = own.last().pose().transform(new Vector4f(v.position().x(), v.position().y(), v.position().z(), 1));
                    int i = f * 20 + k * 5;
                    corners[i] = p.x;
                    corners[i + 1] = p.y;
                    corners[i + 2] = p.z;
                    corners[i + 3] = v.texU();
                    corners[i + 4] = v.texV();
                }
                f++;
            }
        }
    }

    /** In place of GeckoLib's renderCubesOfBone. False: not into a buffer of this kind, let it do it. */
    public static boolean draw(PoseStack pose, GeoBone bone, VertexConsumer to, int light, int overlay, float r, float g, float b, float a) {
        if (bone.isHidden() || bone.getCubes().isEmpty()) return true;
        Quick quick = Quick.on(to);
        if (quick == null) return false;
        Boxes one = ALL.get(bone);
        if (one == null) ALL.put(bone, one = new Boxes(bone.getCubes(), true));
        one.put(pose.last().pose(), pose.last().normal(), quick, light, overlay, r, g, b, a, false);
        quick.send();
        return true;
    }

    /** {@code seen}: only the sides turned to the camera (which is where the pose's own numbers start from). */
    void put(Matrix4f m, Matrix3f w, VertexConsumer to, int light, int overlay, float r, float g, float b, float a, boolean seen) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        float w00 = w.m00(), w01 = w.m01(), w02 = w.m02(), w10 = w.m10(), w11 = w.m11(), w12 = w.m12(), w20 = w.m20(), w21 = w.m21(), w22 = w.m22();
        float[] c = corners, n = normals;
        for (int f = 0, i = 0; f < flat.length; f++, i += 20) {
            float ax = n[f * 3], ay = n[f * 3 + 1], az = n[f * 3 + 2];
            float nx = w00 * ax + w10 * ay + w20 * az, ny = w01 * ax + w11 * ay + w21 * az, nz = w02 * ax + w12 * ay + w22 * az;
            if (seen) {
                float x = c[i], y = c[i + 1], z = c[i + 2];
                if (nx * (m00 * x + m10 * y + m20 * z + m30) + ny * (m01 * x + m11 * y + m21 * z + m31) + nz * (m02 * x + m12 * y + m22 * z + m32) > 0) continue;
            } else if (flat[f] != 0) {
                if (nx < 0 && (flat[f] & 1) != 0) nx = -nx;
                if (ny < 0 && (flat[f] & 2) != 0) ny = -ny;
                if (nz < 0 && (flat[f] & 4) != 0) nz = -nz;
            }
            for (int k = i; k < i + 20; k += 5) {
                float x = c[k], y = c[k + 1], z = c[k + 2];
                to.vertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32, r, g, b, a, c[k + 3], c[k + 4], overlay, light, nx, ny, nz);
            }
        }
    }
}
