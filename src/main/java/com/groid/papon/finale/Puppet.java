package com.groid.papon.finale;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A rig the scene poses itself, every joint by the clock (the four players, Ignis at the bar, the has-beens): no entity, no animation file.
 * A {@link Part} is a handful of textured quads round its own joint in Minecraft's model space (y down, -z forward, 16 to a block); a
 * {@link Placed} is one put in the world by a matrix. The client draws them (client/PuppetRenderer) and the simulator writes the same
 * matrices out for the animatic, so both show the same pose.
 */
public final class Puppet {
    private Puppet() {}

    /** The picture of a part that is plain colour. */
    public static final String WHITE = "papon:textures/misc/white.png";

    /** Four corners (12), their uvs (8), the normal (3). */
    public record Quad(float[] p, float[] uv, float[] n) {}

    /** {@code glow}: lights itself. {@code rgb}: its colour over the picture. */
    public record Part(String id, String texture, List<Quad> quads, int rgb, boolean glow) {}

    /** {@code at}: from the part's space (pixels) to the world, relative to {@code Drawn.origin}. */
    public record Placed(Part part, Matrix4f at) {}

    /** One puppet at a time: who, its place, its parts relative to it, how lit (0..1) and by what colour, how solid. */
    public record Drawn(String who, net.minecraft.world.phys.Vec3 at, List<Placed> parts, float light, int tint, float alpha) {}

    // ------------------------------------------------------------------ boxes

    /** ModelPart.Cube's six quads: box corner x y z, size w h d (whole pixels of the picture), its uv corner; grown by {@code inf}; the
     *  sides' picture starting {@code skip} rows down (a limb cut at its joint) of a box {@code full} high. */
    public static void box(List<Quad> out, float x, float y, float z, float w, float h, float d, int u, int v, float tw, float th, float inf, boolean mirror, float skip, float full) {
        float x0 = x - inf, y0 = y - inf, z0 = z - inf, x1 = x + w + inf, y1 = y + h + inf, z1 = z + d + inf;
        if (mirror) { float s = x0; x0 = x1; x1 = s; }
        int m = mirror ? -1 : 1;
        float u0 = u, u1 = u + d, u2 = u + d + w, u3 = u + d + w + w, u4 = u + d + w + d, u5 = u + d + w + d + w, v0 = v, v1 = v + d, a = v1 + skip, b = v1 + skip + h;
        face(out, tw, th, u2, a, u4, b, m, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(out, tw, th, u0, a, u1, b, -m, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(out, tw, th, u1, v0, u2, v1, 0, -1, 0, x1, y0, z1, x0, y0, z1, x0, y0, z0, x1, y0, z0);
        face(out, tw, th, u2, v1, u3, v0, 0, 1, 0, x1, y1, z0, x0, y1, z0, x0, y1, z1, x1, y1, z1);
        face(out, tw, th, u1, a, u2, b, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(out, tw, th, u4, a, u5, b, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void face(List<Quad> out, float tw, float th, float ua, float va, float ub, float vb, float nx, float ny, float nz, float... p) {
        out.add(new Quad(p, new float[]{ub / tw, va / th, ua / tw, va / th, ua / tw, vb / th, ub / tw, vb / th}, new float[]{nx, ny, nz}));
    }

    /** A plain box from corner to corner. */
    public static Part plain(String id, int rgb, boolean glow, float x0, float y0, float z0, float x1, float y1, float z1) {
        List<Quad> q = new ArrayList<>();
        box(q, x0, y0, z0, x1 - x0, y1 - y0, z1 - z0, 0, 0, 1e6F, 1e6F, 0, false, 0, y1 - y0);
        return new Part(id, WHITE, q, rgb, glow);
    }

    /** A piece of a skin's own face, where it is painted (head space: column, row, size in pixels), standing out to {@code z}: its edges in
     *  the colour of the pixels beside them. */
    public static Part pixels(String id, String texture, boolean glow, int col, int row, int w, int h, float z) {
        List<Quad> q = new ArrayList<>();
        float x0 = col - 4, y0 = row - 8, x1 = x0 + w, y1 = y0 + h, b = -3.98F, u0 = 8 + col, v0 = 8 + row, u1 = u0 + w, v1 = v0 + h;
        face(q, 64, 64, u0, v0, u1, v1, 0, 0, -1, x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z);
        face(q, 64, 64, u0, v0 + 0.3F, u1, v0 + 0.6F, 0, -1, 0, x1, y0, b, x0, y0, b, x0, y0, z, x1, y0, z);
        face(q, 64, 64, u0, v1 - 0.6F, u1, v1 - 0.3F, 0, 1, 0, x1, y1, z, x0, y1, z, x0, y1, b, x1, y1, b);
        face(q, 64, 64, u0 + 0.3F, v0, u0 + 0.6F, v1, -1, 0, 0, x0, y0, z, x0, y0, b, x0, y1, b, x0, y1, z);
        face(q, 64, 64, u1 - 0.6F, v0, u1 - 0.3F, v1, 1, 0, 0, x1, y0, b, x1, y0, z, x1, y1, z, x1, y1, b);
        return new Part(id, texture, q, 0xFFFFFF, glow);
    }

    // ------------------------------------------------------------------ rigs from files (tools/gen_puppets.py)

    public record Bone(String name, int parent, float[] pivot, float[] rot, Part part) {}

    /** What the scene adds to a bone: a rotation (radians, on top of the rest's), a move, a scale; hidden with all it carries at scale 0. */
    public record Turn(float rx, float ry, float rz, float x, float y, float z, float s) {
        public static Turn of(double rx, double ry, double rz) { return new Turn(rad(rx), rad(ry), rad(rz), 0, 0, 0, 1); }

        public Turn move(double x, double y, double z) { return new Turn(rx, ry, rz, (float) x, (float) y, (float) z, s); }

        static float rad(double d) { return (float) Math.toRadians(d); }
    }

    public static final Turn HIDE = new Turn(0, 0, 0, 0, 0, 0, 0);

    private static final Map<String, List<Bone>> RIGS = new HashMap<>();

    public static List<Bone> rig(String name) {
        return RIGS.computeIfAbsent(name, k -> {
            try (var in = Puppet.class.getResourceAsStream("/assets/papon/puppets/" + k + ".json")) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonArray tex = o.getAsJsonArray("textures"), parts = o.getAsJsonArray("parts");
                List<Bone> out = new ArrayList<>();
                for (int i = 0; i < parts.size(); i++) {
                    JsonObject p = parts.get(i).getAsJsonObject();
                    List<Quad> q = new ArrayList<>();
                    for (var e : p.getAsJsonArray("quads")) {
                        float[] f = floats(e.getAsJsonArray());
                        q.add(new Quad(java.util.Arrays.copyOfRange(f, 0, 12), java.util.Arrays.copyOfRange(f, 12, 20), java.util.Arrays.copyOfRange(f, 20, 23)));
                    }
                    String n = p.get("name").getAsString();
                    out.add(new Bone(n, p.get("parent").getAsInt(), floats(p.getAsJsonArray("pivot")), floats(p.getAsJsonArray("rot")),
                            new Part(k + "/" + n, tex.get(p.get("tex").getAsInt()).getAsString(), q, 0xFFFFFF, p.has("glow"))));
                }
                return out;
            } catch (Exception e) {
                throw new IllegalStateException("puppets/" + k, e);
            }
        });
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    /** From model space (y down, its feet at 24, facing -z) to the world about its feet, facing {@code yaw}, {@code k} times its size. */
    public static Matrix4f root(float yaw, float k) {
        return new Matrix4f().rotateY(Turn.rad(-yaw)).scale(k / 16F).translate(0, 24, 0).rotateX((float) Math.PI);
    }

    /** A rig posed: every bone's matrix by name ({@code bones}), its parts placed. */
    public static List<Placed> pose(String rig, Matrix4f root, Function<String, Turn> pose, Map<String, Matrix4f> bones) {
        List<Bone> bs = rig(rig);
        Matrix4f[] m = new Matrix4f[bs.size()];
        List<Placed> out = new ArrayList<>();
        for (int i = 0; i < m.length; i++) {
            Bone b = bs.get(i);
            Matrix4f up = b.parent < 0 ? root : m[b.parent];
            Turn t = pose.apply(b.name);
            if (up == null || t == HIDE) continue;
            float rx = b.rot[0], ry = b.rot[1], rz = b.rot[2], x = b.pivot[0], y = b.pivot[1], z = b.pivot[2], s = 1;
            if (t != null) { rx += t.rx; ry += t.ry; rz += t.rz; x += t.x; y += t.y; z += t.z; s = t.s; }
            m[i] = new Matrix4f(up).translate(x, y, z).rotateZ(rz).rotateY(ry).rotateX(rx).scale(s);
            if (bones != null) bones.put(b.name, m[i]);
            if (!b.part.quads.isEmpty()) out.add(new Placed(b.part, m[i]));
        }
        return out;
    }
}
