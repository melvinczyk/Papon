package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I's light and paper, worked out from the clock alone like everything else (no particles: the same on every screen and in the
 * animatic): the glint on his tooth, the rays out of the photo, the blast he comes out in (flash, rings, marigold petals and papel
 * picado thrown over the mourners and settling on the grass), the light he leaves behind him in the air, his landing, the smoke off
 * the candle, the glint on the ticket. Drawn by client/FinaleFx, exported by the simulator for tools/finale_animatic.py.
 */
public final class OfrendaFx {
    private OfrendaFx() {}

    /**
     * Quads: four corners (x y z), r g b, the alpha at the first two corners and at the last two, 1 for added light (0: solid paint).
     * Glows: round soft lights facing the eye: x y z, radius, r g b, alpha.
     */
    public record Frame(List<float[]> quads, List<float[]> glows) {}

    private static final float[] BLUE = {0.45F, 0.78F, 1.0F}, PALE = {0.82F, 0.94F, 1.0F}, GOLD = {1.0F, 0.93F, 0.7F};
    /** Marigold petals (two in three), and scraps of papel picado. */
    private static final float[][] PAPER = {{1.0F, 0.56F, 0.06F}, {1.0F, 0.68F, 0.12F}, {0.95F, 0.46F, 0.04F}, {0.95F, 0.18F, 0.55F}, {0.15F, 0.75F, 0.72F}, {0.55F, 0.3F, 0.85F}};
    private static final Vec3 PHOTO = FinaleSet.PHOTO.add(0, 0.52, 0.08);
    /** Where his teeth are in the photo (tools/finale_props/src/portrait.py). */
    private static final Vec3 TOOTH = FinaleSet.PHOTO.add(-0.04, 0.36, 0.09);
    private static final int PETALS = 110;

    /** The white of the blast over the whole picture, 0..1 (0xC8EBFF). */
    public static float flash(float t) {
        return Math.max(hit(t, POP, 14) * 0.85F, hit(t, LAND, 8) * 0.22F);
    }

    /** How blue the altar's candles burn: while the photo is alive, until he has gone from the altar. */
    public static float flames(float t) { return Math.min(ramp(t, GLOW, GLOW + 8), 1 - ramp(t, SPOT, SPOT + 60)); }

    /** The light he gives the ones round him, 0..1 (blazing as he comes out). */
    public static float light(float t) {
        if (t < RISE) return 0;
        return Math.max(0.55F, Math.max(hit(t, POP, 30), hit(t, LAND, 24)));
    }

    public static Frame at(float t, Vec3 eye) {
        List<float[]> q = new ArrayList<>(), g = new ArrayList<>();
        // the glint on his tooth, and again as he winks in the photo
        glint(q, g, t - TING, TOOTH, 0.2F, GOLD, eye);
        glint(q, g, t - SMIRK - 3, TOOTH, 0.2F, PALE, eye);
        rays(q, g, t);
        blast(q, g, t, eye);
        petals(q, t);
        trail(g, t);
        landing(q, g, t);
        smoke(g, t);
        // the glint on the ticket; his own, on the wink to us
        glint(q, g, t - SPOT, FinaleSet.TICKET.add(0.1, 0.3, 0.06), 0.42F, GOLD, eye);
        if (t >= WINK_AT) {
            OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t);
            glint(q, g, t - WINK_AT - 3, p.local(OfrendaBlocking.GHOST_FACE + 0.06, -0.3, OfrendaBlocking.GHOST_EYE), 0.3F, PALE, eye);
        }
        // the ticket's ghost shines a little
        OfrendaBlocking.Ticket k = OfrendaBlocking.ghostTicket(t);
        if (k.shown()) g.add(glow(k.at().add(0, 0.12, 0), 0.75F, BLUE, 0.22F));
        return new Frame(q, g);
    }

    // ------------------------------------------------------------------ the pieces

    /** A four-pointed star that swells, turns and is gone in 14 ticks. */
    private static void glint(List<float[]> q, List<float[]> g, float d, Vec3 at, float size, float[] c, Vec3 eye) {
        if (d < 0 || d > 14) return;
        float a = Math.min(1, d / 3F) * (1 - ramp(d, 6, 14)), s = size * (0.5F + 0.5F * a);
        Vec3 f = eye.subtract(at).normalize(), r = f.cross(new Vec3(0, 1, 0)).normalize(), u = r.cross(f);
        Vec3 p = at.add(f.scale(0.06));
        double turn = d * 0.05;
        for (int i = 0; i < 4; i++) {
            double w = turn + i * Math.PI / 2;
            Vec3 out = r.scale(Math.cos(w)).add(u.scale(Math.sin(w))), side = r.scale(-Math.sin(w)).add(u.scale(Math.cos(w))).scale(s * 0.1);
            q.add(quad(p.add(side), p.subtract(side), p.add(out.scale(s)), p.add(out.scale(s)), c, a, 0, true));
        }
        g.add(glow(p, s * 0.75F, c, 0.55F * a));
    }

    /** Light out of the photo: from the moment the candles flare until he is out of it. */
    private static void rays(List<float[]> q, List<float[]> g, float t) {
        float a = Math.min(ramp(t, GLOW + 4, RISE), 1 - ramp(t, POP, POP + 12));
        if (a <= 0) return;
        a *= 0.85F + 0.15F * Mth.sin(t * 0.9F);
        g.add(glow(PHOTO, 0.9F + 0.5F * a, BLUE, 0.35F * a));
        for (int i = 0; i < 9; i++) {
            double w = i * Math.PI * 2 / 9 + t * 0.012 + Math.sin(t * 0.03 + i) * 0.12;
            float len = (1.1F + 0.5F * rnd(i, 1) + 0.15F * Mth.sin(t * 0.13F + i * 2)) * (0.5F + 0.5F * a), half = 0.1F + 0.06F * rnd(i, 2);
            q.add(ray(PHOTO, w, 0.28, len, half, 0.5F, BLUE, 0.2F * a));
        }
    }

    /** POP: rays thrown wide, a ring of light out of the frame, another across the grass, a great glow. */
    private static void blast(List<float[]> q, List<float[]> g, float t, Vec3 eye) {
        float d = t - POP;
        if (d < 0 || d > 26) return;
        float a = 1 - ramp(d, 2, 26);
        g.add(glow(PHOTO.add(0, 0, 0.5), 1.5F + d * 0.14F, PALE, 0.8F * a * a));
        for (int i = 0; i < 14; i++) {
            double w = i * Math.PI * 2 / 14 + rnd(i, 3) * 0.3;
            q.add(ray(PHOTO, w, 0.2, 2.2F + 2.6F * rnd(i, 4) + d * 0.12F, 0.2F + 0.14F * rnd(i, 5), 1.6F, i % 2 == 0 ? BLUE : PALE, 0.5F * a * a));
        }
        ring(q, PHOTO.add(0, 0, 0.25 + d * 0.09), 0.4 + d * 0.26, 0.5, false, BLUE, 0.75F * a);
        ring(q, new Vec3(PHOTO.x, 64.06, 8.6), 0.6 + d * 0.34, 0.8, true, BLUE, 0.6F * a);
    }

    /** Marigold petals and paper: thrown out of the photo, up and over the mourners, fluttering down, lying in the grass until he
     *  has gone from the altar. */
    private static void petals(List<float[]> q, float t) {
        float d = t - POP;
        if (d < 0 || t > SPOT + 40) return;
        float alpha = 1 - ramp(t, SPOT, SPOT + 40);
        for (int i = 0; i < PETALS; i++) {
            double w = (rnd(i, 6) - 0.5) * 2.5, up = 0.12 + 0.3 * rnd(i, 7), out = 0.14 + 0.34 * rnd(i, 8);
            double drag = 0.06 + 0.04 * rnd(i, 9), gravity = 0.0035 + 0.002 * rnd(i, 10), e = 1 - Math.exp(-drag * d);
            double x = PHOTO.x + Math.sin(w) * out / drag * e, z = PHOTO.z + 0.2 + Math.cos(w) * out / drag * e;
            double y = PHOTO.y + (up + gravity / drag) / drag * e - gravity / drag * d;
            double flutter = Math.min(1, d / 20) * 0.12;
            boolean down = y <= 64.04 + 0.0004 * i;
            float land = down ? landed(up, drag, gravity, 64.04 + 0.0004 * i) : d;
            x += Math.sin(land * 0.16 + i) * flutter;
            z += Math.cos(land * 0.13 + i * 2) * flutter;
            y = Math.max(y, 64.04 + 0.0004 * i);
            float s = i % 3 == 2 ? 0.085F : 0.055F + 0.03F * rnd(i, 11);
            double ax = down ? Math.PI / 2 : d * (0.13 + 0.12 * rnd(i, 12)) + i, ay = land * 0.09 * (rnd(i, 13) - 0.5) + i * 1.7;
            Vec3 r = new Vec3(Math.cos(ay), 0, Math.sin(ay)).scale(s);
            Vec3 u = new Vec3(-Math.sin(ay) * Math.sin(ax), Math.cos(ax), Math.cos(ay) * Math.sin(ax)).scale(s * 0.8);
            Vec3 c = new Vec3(x, y, z);
            float[] col = i % 3 == 2 ? PAPER[3 + i / 3 % 3] : PAPER[i % 3];
            // the night on them, the blast's light for a moment
            float lit = Math.min(1, 0.55F + 0.45F * (1 - Math.min(1, d / 40F)) + (float) Math.max(0, 0.2 - 0.05 * (z - 8)));
            q.add(quad(c.add(r).add(u), c.add(r).subtract(u), c.subtract(r).subtract(u), c.subtract(r).add(u),
                    new float[]{col[0] * lit, col[1] * lit, col[2] * lit}, alpha, alpha, false));
        }
    }

    /** When a petal reaches {@code floor} (ticks after POP), by halving. */
    private static float landed(double up, double drag, double gravity, double floor) {
        float lo = 0, hi = 600;
        for (int i = 0; i < 16; i++) {
            float m = (lo + hi) / 2;
            double y = PHOTO.y + (up + gravity / drag) / drag * (1 - Math.exp(-drag * m)) - gravity / drag * m;
            if (y > floor || m < 4) lo = m;
            else hi = m;
        }
        return hi;
    }

    /** The light he leaves in the air behind him, fading. */
    private static void trail(List<float[]> g, float t) {
        if (t < POP + 2 || t > LAND + 22) return;
        for (int i = 1; i <= 44; i++) {
            float s = t - i * 0.5F;
            if (s < POP + 1 || s >= LAND) continue;
            float a = 1 - i / 45F;
            if (OfrendaBlocking.middle(s).distanceTo(OfrendaBlocking.middle(t)) < 1.5) continue;      // behind him, never over his face
            Vec3 p = OfrendaBlocking.middle(s).add(Math.sin(s * 1.9) * 0.12, Math.cos(s * 1.4) * 0.12, 0);
            g.add(glow(p, 0.22F + 0.5F * a, i % 5 == 0 ? PALE : BLUE, 0.3F * a * a));
        }
    }

    /** He lands: a ring over the grass, and two fountains of light either side of him, like a stage's. */
    private static void landing(List<float[]> q, List<float[]> g, float t) {
        float d = t - LAND;
        if (d < 0 || d > 30) return;
        Vec3 at = OfrendaBlocking.LAND_MARK;
        float a = 1 - ramp(d, 4, 22);
        if (d <= 22) ring(q, at.add(0, 0.07, 0), 0.5 + d * 0.16, 0.5, true, BLUE, 0.7F * a);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 16; i++) {
            float s = d - rnd(i, 20) * 8;
            if (s < 0 || s > 22) continue;
            double vx = side * (0.02 + 0.05 * rnd(i, 21)), vy = 0.15 + 0.11 * rnd(i, 22);
            Vec3 p = at.add(side * 1.25 + vx * s, 0.1 + vy * s - 0.006 * s * s, -0.2 + 0.4 * rnd(i, 23));
            g.add(glow(p, 0.09F + 0.08F * rnd(i, 24), i % 3 == 0 ? GOLD : PALE, 0.8F * (1 - s / 22F)));
        }
    }

    /** The candle blown out: its smoke, a thread going up. */
    private static void smoke(List<float[]> g, float t) {
        float d = t - BLOWN;
        if (d < 0 || d > 70) return;
        Vec3 wick = OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, Math.min(t, CFAINT)).local(0.42, 0, 0.5);
        for (int i = 0; i < 14; i++) {
            float s = d - i * 3F;
            if (s < 0 || s > 32 || BLOWN + i * 3 > CFAINT) continue;
            g.add(glow(wick.add(Math.sin(s * 0.2 + i) * 0.004 * s, s * 0.03, Math.cos(s * 0.17 + i) * 0.003 * s), 0.05F + s * 0.005F, PALE, 0.22F * (1 - s / 32F)));
        }
    }

    // ------------------------------------------------------------------ shapes

    private static float[] quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] rgb, float near, float far, boolean add) {
        return new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z,
                (float) d.x, (float) d.y, (float) d.z, rgb[0], rgb[1], rgb[2], near, far, add ? 1 : 0};
    }

    private static float[] glow(Vec3 p, float r, float[] rgb, float a) {
        return new float[]{(float) p.x, (float) p.y, (float) p.z, r, rgb[0], rgb[1], rgb[2], a};
    }

    /** A ray from {@code from} at angle {@code w} in the photo's plane, leaning {@code out} a block toward us, fading to its end. */
    private static float[] ray(Vec3 from, double w, double start, double len, double half, double out, float[] c, float a) {
        Vec3 dir = new Vec3(Math.cos(w), Math.sin(w), 0), side = new Vec3(-Math.sin(w), Math.cos(w), 0);
        Vec3 s = from.add(dir.scale(start)), e = from.add(dir.scale(len)).add(0, 0, out);
        return quad(s.add(side.scale(half * 0.3)), s.subtract(side.scale(half * 0.3)), e.subtract(side.scale(half)), e.add(side.scale(half)), c, a, 0, true);
    }

    /** A ring of light (flat on the ground, or facing us), brightest at its outer edge. */
    private static void ring(List<float[]> q, Vec3 c, double r, double wide, boolean flat, float[] rgb, float a) {
        int n = 28;
        double in = Math.max(0, r - wide);
        for (int i = 0; i < n; i++) {
            double w0 = i * Math.PI * 2 / n, w1 = (i + 1) * Math.PI * 2 / n;
            q.add(quad(on(c, w0, r, flat), on(c, w1, r, flat), on(c, w1, in, flat), on(c, w0, in, flat), rgb, a, 0, true));
        }
    }

    private static Vec3 on(Vec3 c, double w, double r, boolean flat) {
        return flat ? c.add(Math.cos(w) * r, 0, Math.sin(w) * r) : c.add(Math.cos(w) * r, Math.sin(w) * r, 0);
    }

    /** 0..1, the same every time for the same two numbers. */
    private static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float hit(float t, float at, float len) { return t < at || t > at + len ? 0 : (float) Math.pow(1 - (t - at) / len, 1.7); }

    private static float ramp(float t, float a, float b) { return (float) OfrendaBlocking.Cam01.ramp(t, a, b); }
}
