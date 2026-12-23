package com.groid.papon.client.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.PaponMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A triangle mesh skinned onto named GeckoLib bones, loaded from assets/papon/meshes/<name>.json
 * (written by tools/gen_edp_mesh.py and tools/gen_chugs_mesh.py). Positions are in rig pixels exactly
 * as a .geo.json would place a cube (right at -X, front at -Z, feet at y=0); each vertex follows up to
 * two bones.
 *
 * Loaded lazily on first render and dropped on resource reload.
 */
public final class SkinnedMesh {
    private static final Map<String, Optional<SkinnedMesh>> CACHE = new HashMap<>();

    public final ResourceLocation texture;
    public final String[] bones;
    /** GeckoLib model space, in blocks: x already mirrored the way GeckoLib bakes cubes. */
    public final float[] positions;
    public final float[] normals;
    public final float[] uvs;
    public final int[] indices;
    public final int[] joints;
    public final float[] weights;
    /** Corners per polygon in {@link #indices}: 4 (quads; a triangle repeats its last corner) or 3. */
    public final int corners;
    /** Bones per vertex in {@link #joints} and {@link #weights} (2 unless the mesh says: Makima's has 4). */
    public final int influences;
    /**
     * Named runs of {@link #indices} (start, count) a renderer draws in passes of their own (the Skyline's glass, lamps,
     * gauges, paint); empty for a mesh drawn whole. A run may repeat polygons another one has.
     */
    public final Map<String, int[]> groups = new HashMap<>();
    /** Sections a renderer reads for itself (Makima's "face" and "hands": client/MakimaFace), as the file has them. */
    public final Map<String, JsonObject> extras = new HashMap<>();

    private SkinnedMesh(JsonObject json) {
        texture = new ResourceLocation(json.get("texture").getAsString());
        JsonArray b = json.getAsJsonArray("bones");
        bones = new String[b.size()];
        for (int i = 0; i < bones.length; i++) bones[i] = b.get(i).getAsString();
        positions = floats(json.getAsJsonArray("positions"));
        normals = floats(json.getAsJsonArray("normals"));
        uvs = floats(json.getAsJsonArray("uvs"));
        indices = ints(json.getAsJsonArray("indices"));
        joints = ints(json.getAsJsonArray("joints"));
        weights = floats(json.getAsJsonArray("weights"));
        corners = json.has("corners") ? json.get("corners").getAsInt() : 3;
        influences = json.has("influences") ? json.get("influences").getAsInt() : 2;
        if (json.has("groups")) {
            for (var e : json.getAsJsonObject("groups").entrySet()) {
                JsonArray r = e.getValue().getAsJsonArray();
                groups.put(e.getKey(), new int[]{r.get(0).getAsInt(), r.get(1).getAsInt()});
            }
        }
        for (String k : new String[]{"face", "hands"}) if (json.has(k)) extras.put(k, json.getAsJsonObject(k));
        for (int i = 0; i < positions.length; i += 3) {
            positions[i] = -positions[i] / 16F;
            positions[i + 1] /= 16F;
            positions[i + 2] /= 16F;
            normals[i] = -normals[i];
        }
        for (int i = 1; i < uvs.length; i += 2) uvs[i] = 1F - uvs[i];   // OBJ-style v -> texture v
    }

    public int vertexCount() { return positions.length / 3; }

    /** A mesh as seen from across a hall: corners like {@link #indices}, and which polygon of the whole each polygon was. */
    public record Far(int[] indices, int[] of) {}

    private final Map<Integer, Far> far = new HashMap<>();

    /**
     * The polygons from index {@code start} on ({@code count} indices) with the corners closer together than a sixtieth of the mesh made one, and what that leaves without a face left out:
     * about 40% of them, the same skinned vertices. For whoever is far enough for that to be a pixel or two.
     */
    public synchronized Far far(int start, int count) {
        return far.computeIfAbsent(start * 31 + count, k -> {
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            float size = 0;
            for (int c = 0; c < 3; c++, lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE) {
                for (int i = c; i < positions.length; i += 3) { lo = Math.min(lo, positions[i]); hi = Math.max(hi, positions[i]); }
                size = Math.max(size, hi - lo);
            }
            float cell = size / 60;
            // one of each: the same bone, place, side and part of the picture
            Map<List<Integer>, Integer> first = new HashMap<>();
            int[] rep = new int[vertexCount()];
            for (int v = 0; v < rep.length; v++) {
                Integer one = first.putIfAbsent(List.of(joints[v * influences], net.minecraft.util.Mth.floor(positions[v * 3] / cell), net.minecraft.util.Mth.floor(positions[v * 3 + 1] / cell), net.minecraft.util.Mth.floor(positions[v * 3 + 2] / cell),
                        Math.round(normals[v * 3] * 1.2F), Math.round(normals[v * 3 + 1] * 1.2F), Math.round(normals[v * 3 + 2] * 1.2F), net.minecraft.util.Mth.floor(uvs[v * 2] * 16), net.minecraft.util.Mth.floor(uvs[v * 2 + 1] * 16)), v);
                rep[v] = one == null ? v : one;
            }
            List<Integer> out = new java.util.ArrayList<>(), of = new java.util.ArrayList<>();
            java.util.Set<java.util.Set<Integer>> seen = new java.util.HashSet<>();
            for (int i = start; i + corners <= start + count; i += corners) {
                java.util.Set<Integer> q = new java.util.HashSet<>();
                for (int c = 0; c < corners; c++) q.add(rep[indices[i + c]]);
                if (q.size() < 3 || !seen.add(q)) continue;
                for (int c = 0; c < corners; c++) out.add(rep[indices[i + c]]);
                of.add(i / corners);
            }
            return new Far(out.stream().mapToInt(i -> i).toArray(), of.stream().mapToInt(i -> i).toArray());
        });
    }

    /** The finale is being drawn (OfrendaScript): the only place {@link #far} is used. */
    public static boolean scene;

    /** Whether what this pose puts down (from the camera) is far enough off for {@link #far}. */
    public static boolean isFar(org.joml.Matrix4f pose) {
        return scene && pose.m30() * pose.m30() + pose.m31() * pose.m31() + pose.m32() * pose.m32() > 15 * 15;
    }

    @Nullable
    public static synchronized SkinnedMesh get(String name) {
        return CACHE.computeIfAbsent(name, SkinnedMesh::load).orElse(null);
    }

    public static synchronized void clear() {
        CACHE.clear();
    }

    private static Optional<SkinnedMesh> load(String name) {
        ResourceLocation id = PaponMod.id("meshes/" + name + ".json");
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) {
            PaponMod.LOG.error("Mesh {} is missing", id);
            return Optional.empty();
        }
        try (Reader r = res.get().openAsReader()) {
            return Optional.of(new SkinnedMesh(JsonParser.parseReader(r).getAsJsonObject()));
        } catch (Exception e) {
            PaponMod.LOG.error("Mesh {} could not be read", id, e);
            return Optional.empty();
        }
    }

    private static float[] floats(JsonArray a) {
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
        return out;
    }

    private static int[] ints(JsonArray a) {
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsInt();
        return out;
    }
}
