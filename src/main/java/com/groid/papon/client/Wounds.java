package com.groid.papon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.PaponMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the last blow did to him, and his blood on the man who holds him (tools/gen_wounds.py -> meshes/wounds.json; boss/DeathScene): flat boxes of one colour drawn over a
 * bone's own, in its own space, so that no rig is any different for it. The simulator reads the same file.
 */
public final class Wounds {
    private Wounds() {}

    /** x, y, z, wide, high, deep (px, the geo files' way round), u, v. */
    private static Map<String, Map<String, List<float[]>>> all;

    private static Map<String, Map<String, List<float[]>>> all() {
        if (all != null) return all;
        Map<String, Map<String, List<float[]>>> m = new HashMap<>();
        try (InputStreamReader in = new InputStreamReader(Wounds.class.getResourceAsStream("/assets/papon/meshes/wounds.json"), StandardCharsets.UTF_8)) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
            for (String set : o.keySet()) {
                Map<String, List<float[]>> bones = new HashMap<>();
                for (JsonElement e : o.getAsJsonArray(set)) {
                    JsonArray a = e.getAsJsonArray();
                    float[] f = new float[8];
                    for (int i = 0; i < 8; i++) f[i] = a.get(i + 1).getAsFloat();
                    bones.computeIfAbsent(a.get(0).getAsString(), k -> new ArrayList<>()).add(f);
                }
                m.put(set, bones);
            }
        } catch (Exception e) {
            PaponMod.LOG.warn("[papon] no wounds: {}", e.toString());
        }
        return all = m;
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final float[][] NORMALS = {{1, 0, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};

    /** What {@code set} (him, red) has on {@code bone}, under the bone's own pose (GeckoLib's: x the other way about). */
    static void draw(PoseStack pose, String set, String bone, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        List<float[]> l = all().getOrDefault(set, Map.of()).get(bone);
        if (l != null) boxes(pose, l, vc, light, overlay, r, g, b, a);
    }

    /** What is running down his face just now ({@link Tears#face}), on {@code body}. */
    static void tears(PoseStack pose, float t, int seed, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        List<float[]> l = new ArrayList<>();
        for (float[] c : Tears.face(t, seed)) {
            List<float[]> ink = all().getOrDefault(Tears.INK[(int) c[6]], Map.of()).get("body");
            if (ink != null) l.add(new float[]{c[0], c[1], c[2], c[3], c[4], c[5], ink.get(0)[6], ink.get(0)[7]});
        }
        boxes(pose, l, vc, light, overlay, r, g, b, a);
    }

    private static void boxes(PoseStack pose, List<float[]> l, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        Vector3f n = new Vector3f();
        for (float[] c : l) for (int f = 0; f < 6; f++) {
            nm.transform(n.set(NORMALS[f]));
            for (int i : FACES[f]) {
                // (corner i: 4 its far x, 2 its top, 1 its back)
                float x = -(c[0] + ((i & 4) != 0 ? c[3] : 0)) / 16, y = (c[1] + ((i & 2) != 0 ? c[4] : 0)) / 16, z = (c[2] + ((i & 1) != 0 ? c[5] : 0)) / 16;
                vc.vertex(m, x, y, z).color(r, g, b, a).uv(c[6], c[7]).overlayCoords(overlay).uv2(light).normal(n.x, n.y, n.z).endVertex();
            }
        }
    }
}
