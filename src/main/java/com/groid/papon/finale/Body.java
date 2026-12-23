package com.groid.papon.finale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.finale.Puppet.Bone;
import com.groid.papon.finale.Puppet.Placed;
import com.groid.papon.finale.Puppet.Turn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A {@link Puppet} rig being posed in steps (2026-12-22, the user: the bosses "dont even have animations"): its rest, or its own mod's animation ({@link #clip}), or a frame of one
 * ({@link #pose}); then acted about the body's upright axes ({@link #act}, as {@link Puppet#acted}); then its limbs reached to where they really hold on or stand ({@link #reach}).
 * Everything in the model's space: pixels, y down, facing -z, its left +x, its feet at y 24; {@link Puppet#root} puts it in the world. Used and thrown away: a function of nothing but
 * what it was told.
 */
final class Body {
    private final String rig;
    private final List<Bone> bones;
    private final Map<String, Integer> at;
    /** Each joint in its parent: turn, place; its own shape's stretch; not there. */
    private final Quaternionf[] q;
    private final Vector3f[] p, s;
    private final boolean[] off;
    /** Each joint in the model. */
    private final Quaternionf[] gq;
    private final Vector3f[] gp;

    private record Index(Map<String, Integer> at, Quaternionf[] rest) {}

    private static final Map<String, Index> INDEX = new HashMap<>();

    private static synchronized Index index(String rig, List<Bone> bones) {
        return INDEX.computeIfAbsent(rig, k -> {
            Map<String, Integer> m = new HashMap<>();
            Quaternionf[] g = new Quaternionf[bones.size()];
            for (int i = 0; i < g.length; i++) {
                Bone b = bones.get(i);
                m.put(b.name(), i);
                g[i] = b.parent() < 0 ? euler(b.rot(), 0, 0, 0) : new Quaternionf(g[b.parent()]).mul(euler(b.rot(), 0, 0, 0));
            }
            return new Index(m, g);
        });
    }

    private static Quaternionf euler(float[] r, double x, double y, double z) { return new Quaternionf().rotationZYX((float) (r[2] + z), (float) (r[1] + y), (float) (r[0] + x)); }

    Body(String rig) {
        this.rig = rig;
        synchronized (Body.class) { bones = Puppet.rig(rig); }
        at = index(rig, bones).at;
        int n = bones.size();
        q = new Quaternionf[n]; p = new Vector3f[n]; s = new Vector3f[n]; off = new boolean[n]; gq = new Quaternionf[n]; gp = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            Bone b = bones.get(i);
            q[i] = euler(b.rot(), 0, 0, 0); p[i] = new Vector3f(b.pivot()[0], b.pivot()[1], b.pivot()[2]); s[i] = new Vector3f(1); gq[i] = new Quaternionf(); gp[i] = new Vector3f();
        }
        solve(0);
    }

    private int i(String bone) {
        Integer k = at.get(bone);
        if (k == null) throw new IllegalArgumentException(rig + " has no bone " + bone);
        return k;
    }

    private void solve(int from) {
        for (int i = from; i < gq.length; i++) {
            int up = bones.get(i).parent();
            if (up < 0) { gq[i].set(q[i]); gp[i].set(p[i]); }
            else { gq[i].set(gq[up]).mul(q[i]); gq[up].transform(p[i], gp[i]).add(gp[up]); }
        }
    }

    // ------------------------------------------------------------------ what it does by itself

    /** One of its mod's own animations: bone, channel (0 turn, 1 move, 2 scale), its keys {t, x, y, z, smooth}. */
    private record Clip(float length, boolean loop, Map<String, float[][][]> bones) {}

    private static final Map<String, Map<String, Clip>> CLIPS = new HashMap<>();

    private static synchronized Clip clip(String rig, String name) {
        Clip c = CLIPS.computeIfAbsent(rig, k -> {
            try (var in = Body.class.getResourceAsStream("/assets/papon/puppets/" + k + "_clips.json")) {
                Map<String, Clip> all = new HashMap<>();
                for (var e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                    JsonObject o = e.getValue().getAsJsonObject();
                    Map<String, float[][][]> bs = new HashMap<>();
                    for (var b : o.getAsJsonObject("bones").entrySet()) {
                        float[][][] ch = new float[3][][];
                        for (var d : b.getValue().getAsJsonObject().entrySet()) ch[d.getKey().equals("rot") ? 0 : d.getKey().equals("pos") ? 1 : 2] = keys(d.getValue().getAsJsonArray());
                        bs.put(b.getKey(), ch);
                    }
                    all.put(e.getKey(), new Clip(o.get("length").getAsFloat(), o.get("loop").getAsBoolean(), bs));
                }
                return all;
            } catch (Exception e) {
                throw new IllegalStateException("puppets/" + k + "_clips", e);
            }
        }).get(name);
        if (c == null) throw new IllegalArgumentException(rig + " has no clip " + name);
        return c;
    }

    private static float[][] keys(JsonArray a) {
        float[][] k = new float[a.size()][5];
        for (int i = 0; i < k.length; i++) { int j = 0; for (JsonElement v : a.get(i).getAsJsonArray()) k[i][j++] = v.getAsFloat(); }
        return k;
    }

    /** As the game samples it (KeyframeAnimations): straight from key to key, or through them (catmull-rom). */
    private static float[] key(float[][] k, float t) {
        int i = 0;
        while (i < k.length && k[i][0] <= t) i++;
        int a = Math.max(0, i - 1), b = Math.min(k.length - 1, a + 1);
        float u = b == a ? 0 : Math.max(0, Math.min(1, (t - k[a][0]) / (k[b][0] - k[a][0])));
        float[] out = new float[3], w = k[Math.max(0, a - 1)], z = k[Math.min(k.length - 1, b + 1)];
        for (int c = 0; c < 3; c++) {
            float x = k[a][c + 1], y = k[b][c + 1];
            out[c] = k[b][4] > 0 ? 0.5F * (2 * x + (y - w[c + 1]) * u + (2 * w[c + 1] - 5 * x + 4 * y - z[c + 1]) * u * u + (3 * x - w[c + 1] - 3 * y + z[c + 1]) * u * u * u) : x + (y - x) * u;
        }
        return out;
    }

    /** {@code k} of the way from how it is to its mod's animation {@code name} at {@code ticks} in (round and round if it is a loop, else held at its end). */
    Body clip(String name, double ticks, double k) { return k <= 0 ? this : clip(name, ticks, b -> k); }

    /** So much of it a bone. */
    Body clip(String name, double ticks, java.util.function.ToDoubleFunction<String> how) {
        Clip c = clip(rig, name);
        float t = (float) (ticks / 20);
        if (c.loop && c.length > 0) t = ((t % c.length) + c.length) % c.length;
        for (int i = 0; i < q.length; i++) {
            Bone b = bones.get(i);
            double k = how.applyAsDouble(b.name());
            if (k <= 0) continue;
            float[][][] ch = c.bones.get(b.name());
            float[] r = ch == null || ch[0] == null ? new float[3] : key(ch[0], t), m = ch == null || ch[1] == null ? new float[3] : key(ch[1], t);
            q[i].slerp(euler(b.rot(), r[0], r[1], r[2]), (float) k);
            p[i].lerp(new Vector3f(b.pivot()[0] + m[0], b.pivot()[1] + m[1], b.pivot()[2] + m[2]), (float) k);
            if (ch != null && ch[2] != null) { float[] z = key(ch[2], t); s[i].lerp(new Vector3f(z[0], z[1], z[2]), (float) k); }
        }
        solve(0);
        return this;
    }

    /** {@code k} of the way to a frame of its mod's animation kept by tools/gen_puppets.py ({@code poses}). */
    Body pose(String name, double k) {
        if (k <= 0) return this;
        Map<String, float[]> f = Puppet.base(rig, name);
        for (int i = 0; i < q.length; i++) {
            float[] v = f.get(bones.get(i).name());
            if (v == null) continue;
            q[i].slerp(new Quaternionf(v[0], v[1], v[2], v[3]), (float) k);
            p[i].lerp(new Vector3f(v[4], v[5], v[6]), (float) k);
        }
        solve(0);
        return this;
    }

    // ------------------------------------------------------------------ what we have it do

    /** Every bone turned about the body's upright axes at its joint, and moved along them, with all it carries: rx - swings a limb forward and up, + drops a head; ry + turns to its
     *  right; the right arm's rz + is out to its side. ({@link Turn}'s scale is the bone's own shape's.) */
    Body act(Function<String, Turn> f) {
        for (int i = 0; i < q.length; i++) {
            Bone b = bones.get(i);
            int up = b.parent();
            if (up < 0) { gq[i].set(q[i]); gp[i].set(p[i]); }
            else { gq[i].set(gq[up]).mul(q[i]); gq[up].transform(p[i], gp[i]).add(gp[up]); }
            Turn t = f.apply(b.name());
            if (t == null) continue;
            if (t == Puppet.HIDE) { off[i] = true; continue; }
            gq[i].premul(new Quaternionf().rotationZYX(t.rz(), t.ry(), t.rx()));
            gp[i].add(t.x(), t.y(), t.z());
            if (t.s() != 1) s[i].mul(t.s());
            local(i);
        }
        return this;
    }

    /** The joint's own numbers from where it is in the model. */
    private void local(int i) {
        int up = bones.get(i).parent();
        if (up < 0) { q[i].set(gq[i]); p[i].set(gp[i]); return; }
        Quaternionf inv = new Quaternionf(gq[up]).conjugate();
        inv.mul(gq[i], q[i]);
        inv.transform(new Vector3f(gp[i]).sub(gp[up]), p[i]);
    }

    /** Moved whole. */
    Body shift(double x, double y, double z) {
        for (int i = 0; i < q.length; i++) if (bones.get(i).parent() < 0) p[i].add((float) x, (float) y, (float) z);
        solve(0);
        return this;
    }

    /** Turned whole about a point, degrees. */
    Body swing(double rx, double ry, double rz, Vector3f about) {
        Quaternionf r = new Quaternionf().rotationZYX(Turn.rad(rz), Turn.rad(ry), Turn.rad(rx));
        for (int i = 0; i < q.length; i++) if (bones.get(i).parent() < 0) { q[i].premul(r); r.transform(p[i].sub(about)).add(about); }
        solve(0);
        return this;
    }

    /** A bone put somewhere in the model, turned so (its shape's own axes). */
    Body put(String bone, Vector3f to, Quaternionf turn) {
        int i = i(bone);
        gp[i].set(to); gq[i].set(turn);
        local(i);
        solve(i);
        return this;
    }

    /** A bone turned (degrees) and moved in its own space, with all it carries: a jaw, an eyelid. */
    Body bend(String bone, double rx, double ry, double rz, double x, double y, double z) {
        int i = i(bone);
        p[i].add((float) x, (float) y, (float) z);
        q[i].mul(new Quaternionf().rotationZYX(Turn.rad(rz), Turn.rad(ry), Turn.rad(rx)));
        solve(i);
        return this;
    }

    Body stretch(String bone, double x, double y, double z) { s[i(bone)].mul((float) x, (float) y, (float) z); return this; }

    Body hide(String... names) { for (String n : names) off[i(n)] = true; return this; }

    /** A point of a bone's, in the model. */
    Vector3f at(String bone, double x, double y, double z) {
        int i = i(bone);
        return gq[i].transform(new Vector3f((float) x, (float) y, (float) z)).add(gp[i]);
    }

    String rig() { return rig; }

    Quaternionf turned(String bone) { return new Quaternionf(gq[i(bone)]); }

    /**
     * A limb of two bones reached until {@code tip} (in the lower bone's space) is at {@code to}, or as near as it is long, its joint out toward {@code pole} (a direction); {@code knee}: it
     * bends the other way from an elbow. By {@code k} from how it was. Lengths are kept: it never stretches.
     */
    Body reach(String upper, String lower, Vector3f tip, Vector3f to, Vector3f pole, boolean knee, double k) {
        if (k <= 0) return this;
        int u = i(upper), l = i(lower);
        Quaternionf[] rest = index(rig, bones).rest;
        Vector3f arm = new Vector3f(p[l]), from = gp[u], n = new Vector3f(to).sub(from);
        float a = arm.length(), b = tip.length(), d = Math.max(Math.abs(a - b) + 1e-3F, Math.min(n.length(), (a + b) * 0.9995F));
        if (n.lengthSquared() < 1e-6F) return this;
        n.normalize();
        Vector3f out = new Vector3f(pole).sub(new Vector3f(n).mul(n.dot(pole)));
        if (out.lengthSquared() < 1e-6F) out.set(0, 0, 1).sub(new Vector3f(n).mul(n.z));
        out.normalize();
        float cos = Math.max(-1, Math.min(1, (a * a + d * d - b * b) / (2 * a * d))), sin = (float) Math.sqrt(1 - cos * cos);
        Vector3f bend = new Vector3f(n).mul(a * cos).add(new Vector3f(out).mul(a * sin)), fore = new Vector3f(n).mul(d).sub(bend), hinge = new Vector3f(out).cross(n).normalize();
        float side = knee ? 1 : -1;
        Quaternionf wasU = new Quaternionf(gq[u]), wasL = new Quaternionf(gq[l]);
        Quaternionf toU = frame(bend, hinge).mul(frame(arm, rest[u].transformInverse(new Vector3f(side, 0, 0))).conjugate()), toL = frame(fore, hinge).mul(frame(tip, rest[l].transformInverse(new Vector3f(side, 0, 0))).conjugate());
        gq[u].set(wasU.slerp(toU, (float) k));
        local(u);
        solve(u);
        gq[l].set(wasL.slerp(toL, (float) k));
        local(l);
        solve(l);
        return this;
    }

    /** The turn whose x is along {@code x} and whose y is as near {@code y} as square to it allows. */
    static Quaternionf frame(Vector3f x, Vector3f y) {
        Vector3f a = new Vector3f(x).normalize(), b = new Vector3f(y).sub(new Vector3f(a).mul(a.dot(y)));
        if (b.lengthSquared() < 1e-8F) b.set(Math.abs(a.x) < 0.9F ? 1 : 0, Math.abs(a.x) < 0.9F ? 0 : 1, 0).sub(new Vector3f(a).mul(Math.abs(a.x) < 0.9F ? a.x : a.y));
        b.normalize();
        Vector3f c = new Vector3f(a).cross(b);
        return new Matrix3f(a, b, c).getNormalizedRotation(new Quaternionf());
    }

    /** A bone turned in the model to {@code turn}, by {@code k}. */
    Body face(String bone, Quaternionf turn, double k) {
        if (k <= 0) return this;
        int i = i(bone);
        gq[i].slerp(turn, (float) k);
        local(i);
        solve(i);
        return this;
    }

    // ------------------------------------------------------------------ out

    /** Its parts in the world. */
    List<Placed> place(Matrix4f root) {
        List<Placed> out = new ArrayList<>();
        boolean[] gone = new boolean[q.length];
        for (int i = 0; i < q.length; i++) {
            Bone b = bones.get(i);
            gone[i] = off[i] || b.parent() >= 0 && gone[b.parent()] || s[i].x * s[i].y * s[i].z == 0;
            if (gone[i] || b.part().quads().isEmpty()) continue;
            // a glowing layer has its bone's stretch
            Vector3f z = b.parent() >= 0 && b.name().indexOf('~') > 0 ? s[b.parent()] : s[i];
            out.add(new Placed(b.part(), new Matrix4f(root).translate(gp[i]).rotate(gq[i]).scale(z)));
        }
        return out;
    }
}
