package com.groid.papon.client;

import com.groid.papon.boss.BossState;
import com.groid.papon.boss.DeathScene;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

import static com.groid.papon.boss.DeathScene.ramp;

/**
 * What is in the air of scene 7 (boss/DeathScene): his blood; rain, snow, and the two of them hanging where they were while time stands; and the smoke he sees where you stand.
 * Pieces of client/AuraFx, a pure function of the state, its tick and where it is looked at from: the simulator draws the same ones. The weather is only ever a little of it, and
 * never close to the eye (the user: "it's too much and we can't see").
 */
public final class DeathAir {
    private DeathAir() {}

    private static final float[][] RED = {{0.54F, 0.04F, 0.06F}, {0.75F, 0.09F, 0.09F}, {0.28F, 0.02F, 0.03F}};
    private static final float[] RAIN = {0.50F, 0.60F, 0.80F}, SNOW = {0.95F, 0.97F, 1F}, BEAD = {0.72F, 0.86F, 1F};
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static int at(String beat) { return DeathScene.at(beat); }

    private static float rnd(int i, int k) { return AuraFx.rnd(i, k); }

    public static AuraFx.Frame at(BossState s, float t, Vec3 eye, DeathFx.Hold his) {
        AuraFx.Frame f = new AuraFx.Frame(new ArrayList<>(2048), new ArrayList<>(), new ArrayList<>(), 1);
        if (!DeathScene.on(s)) return f;
        if (DeathScene.warrior(s, t)) {
            smoke(f, s, t, DeathScene.you(s, t).at(), eye);
            return f;
        }
        blood(f, s, t, eye, his);
        weather(f, s, t, eye);
        rubble(f, s, t, eye);
        ruin(f, s, t, eye);
        fallen(f, s, t, eye);
        funnel(f, s, t, eye);
        return f;
    }

    /** A square, turned to the eye. */
    private static void dot(AuraFx.Frame f, Vec3 p, double r, double high, float[] c, float lit, Vec3 eye) {
        Vec3 n = p.subtract(eye), side = n.cross(UP).normalize();
        AuraFx.sheet(f, p.x, p.y, p.z, side.scale(r), high > r * 1.5 ? UP.scale(high) : side.cross(n).normalize().scale(high), c, lit);
    }

    // ------------------------------------------------------------------ his blood

    /** {@code n} of it thrown from {@code from} along {@code way} (blocks a tick), {@code d} ticks ago; what lands is gone (it is the mark there). */
    private static void burst(AuraFx.Frame f, int seed, Vec3 from, Vec3 way, double spread, int n, double size, float d, Vec3 eye) {
        if (d < 0 || d > 60) return;
        for (int i = 0; i < n; i++) {
            double k = 0.35 + 0.9 * rnd(i, seed + 1);
            Vec3 v = way.scale(k).add((rnd(i, seed + 2) - 0.5) * spread, (rnd(i, seed + 3) - 0.35) * spread, (rnd(i, seed + 4) - 0.5) * spread), p = from.add(v.scale(d)).add(0, -0.011 * d * d, 0);
            if (p.y < 0.03) continue;
            double r = size * (0.6 + 0.9 * rnd(i, seed + 5));
            dot(f, p, r, r, RED[i % 3], 1, eye);
        }
    }

    /** One drop after another, off the end of that arm. */
    private static void drip(AuraFx.Frame f, Vec3 from, float t, int every, Vec3 eye) {
        for (int i = 0; i < 3; i++) {
            float d = (t + i * 7) % every;
            Vec3 p = from.add(0.05 * i - 0.05, -0.10 - 0.012 * d * d, 0.03 * i);
            if (p.y > 0.04) dot(f, p, 0.026, 0.026 + 0.0035 * d, RED[i], 1, eye);
        }
    }

    private static void blood(AuraFx.Frame f, BossState s, float t, Vec3 eye, DeathFx.Hold his) {
        Vec3 wrist = his.right();
        if (s == BossState.P5_FALL) {
            float d = Math.max(0, t) * (t < 44 ? 0.45F : 1) + (t < 44 ? 0 : -24.2F);          // (slowed right down)
            burst(f, 10, new Vec3(-3.2, 1.0, -5.4), new Vec3(-0.05, 0.05, 0.13), 0.10, 170, 0.036, d, eye);
            burst(f, 20, new Vec3(-1.5, 1.1, -5.4), new Vec3(0.06, 0.05, 0.12), 0.10, 170, 0.036, d, eye);
            burst(f, 30, new Vec3(-4.0, 3.0, -5.4), new Vec3(-0.11, 0.09, 0.08), 0.09, 130, 0.033, d, eye);
            burst(f, 40, new Vec3(DeathScene.X, 0.3, -11.8), new Vec3(0, 0.10, 0.05), 0.16, 90, 0.034, t - at("land"), eye);
            burst(f, 50, new Vec3(-4.4, 0.2, -14.2), new Vec3(0, 0.07, 0), 0.06, 26, 0.028, t - DeathScene.HAND_LANDS, eye);
            if (wrist != null) for (String b : new String[]{"wrist1", "slides"}) burst(f, 60, new Vec3(wrist.x, 0.12, wrist.z), new Vec3(0, 0.05, -0.02), 0.08, 34, 0.024, t - at(b), eye);
            // his face goes into it
            burst(f, 70, new Vec3(DeathScene.X - 0.1, 0.15, -21.9), new Vec3(-0.03, 0.09, -0.05), 0.13, 120, 0.034, t - at("flat"), eye);
            burst(f, 80, new Vec3(DeathScene.X - 0.7, 0.12, -21.2), new Vec3(-0.09, 0.06, 0.01), 0.10, 70, 0.030, t - at("flat"), eye);
        }
        if (wrist == null || s == BossState.P5_FAREWELL && t > at("turns") - 10 || s == BossState.P5_FALL && t < at("slid") || DeathScene.eyes(s, t) == 1) return;
        // (one on its way down as everything stops, and it does not get there)
        drip(f, wrist, DeathScene.clock(DeathScene.END, s, t), s == BossState.P5_FALL || s == BossState.P5_YOU ? 21 : 34, eye);
    }

    // ------------------------------------------------------------------ the weather

    private static void weather(AuraFx.Frame f, BossState s, float t, Vec3 eye) {
        float rain = DeathScene.rain(s, t), snow = DeathScene.snow(s, t), all = DeathScene.clock(s, t);
        if (rain <= 0.02F && snow <= 0.02F) return;
        boolean stood = s == BossState.P5_THRONE && t >= at("still");
        for (int i = 0; i < 1500; i++) {
            double x = eye.x + Mth.positiveModulo(rnd(i, 81) * 44 - eye.x, 44) - 22, z = eye.z + Mth.positiveModulo(rnd(i, 82) * 44 - eye.z, 44) - 22, tall = 26, y0 = eye.y - 10;
            double far = Math.hypot(x - eye.x, z - eye.z);
            if (far < 5) continue;
            // (it hangs where it was, every drop of it, until the morning has been over it)
            boolean still = stood && DeathScene.still(new Vec3(x, 0, z), s, t);
            float now = stood ? DeathScene.clock(new Vec3(x, 0, z), s, t) : all;
            if (rnd(i, 83) < 0.62F * rain) {
                double y = y0 + Mth.positiveModulo(rnd(i, 84) * tall - now * 0.95 - y0, tall);
                if (y < 0.05) continue;
                Vec3 p = new Vec3(x, y, z);
                if (still) dot(f, p, 0.022, 0.05, BEAD, 1, eye);
                else dot(f, p, 0.009 + far * 0.0002, 0.05 + 0.25 * DeathScene.pace(s, t), RAIN, 0.6F, eye);
            }
            if (i < 620 && rnd(i, 85) < 0.62F * snow) {
                double y = y0 + Mth.positiveModulo(rnd(i, 86) * tall - now * (0.10 + 0.07 * rnd(i, 87)) - y0, tall);
                if (y < 0.05) continue;
                double sway = 0.3 * Math.sin(now * 0.05 + i);
                dot(f, new Vec3(x + sway, y, z), 0.040, 0.040, SNOW, 1, eye);
            }
        }
    }

    /** It is coming apart: bits of the top of the house, and their dust, all over the bowl. */
    private static void rubble(AuraFx.Frame f, BossState s, float t, Vec3 eye) {
        if (s != BossState.P5_LOOSE && s != BossState.P5_THRONE || s == BossState.P5_LOOSE && t < at("dark")) return;
        float much = s == BossState.P5_LOOSE ? Math.max(0.3F * ramp(t, at("dark"), at("begun")), ramp(t, at("quake") - 20, at("wild"))) : 1;
        for (int i = 0; i < 90; i++) {
            if (rnd(i, 101) > much) continue;
            double q = rnd(i, 102) * 6.283, r = 6 + 30 * Math.sqrt(rnd(i, 103)), x = Math.cos(q) * r, z = -4 + Math.sin(q) * r * 1.15, high = 22 + 14 * rnd(i, 104);
            Vec3 foot = new Vec3(x, 0, z);
            float over = 52 + 70 * rnd(i, 105), now = DeathScene.clock(foot, s, t), k = Mth.positiveModulo(now + over * rnd(i, 106), over);
            // (none begins to fall once it is over)
            if (s == BossState.P5_THRONE && t >= at("dawn") && DeathScene.passed(foot, s, t) && now - k > DeathScene.clock(BossState.P5_THRONE, at("still"))) continue;
            double y = high - 0.030 * k * k, size = 0.07 + 0.15 * rnd(i, 107);
            float g = 0.42F + 0.22F * rnd(i, 108);
            if (y > 0) {
                Vec3 p = new Vec3(x, y, z), side = new Vec3(Math.cos(k * 0.2 + i), Math.sin(k * 0.27 + i), 0).normalize(), up = new Vec3(-side.y, side.x, 0.4 * Math.sin(k * 0.13 + i));
                if (p.distanceTo(eye) > 3) AuraFx.sheet(f, p.x, p.y, p.z, side.scale(size), up.scale(size), new float[]{g * 1.08F, g * 0.96F, g * 0.82F}, 0.8F);
                continue;
            }
            float gone = k - (float) Math.sqrt(high / 0.030);
            for (int j = 0; j < 3; j++) {
                Vec3 p = new Vec3(x + (j - 1) * 0.35 * (1 + gone * 0.06), 0.25 + gone * 0.035, z + 0.2 * (j - 1));
                if (gone < 30 && p.distanceTo(eye) > 4) puff(f, p, new Vec3(1, 0, 0), UP, 0.25 + 0.035 * gone, i + j, 0.5F, 0.34F * (1 - gone / 30));
            }
        }
    }

    // ------------------------------------------------------------------ the warrior

    /**
     * Behind you, and under you, from his eyes: nothing but grey, on every side, and two of them up out of it over your shoulders (DeathScene.vision, with no light on them but their own);
     * your own edge coming away upward. You are drawn as you are, with no light on you at all (client/EndPose).
     */
    private static void smoke(AuraFx.Frame f, BossState s, float t, Vec3 you, Vec3 eye) {
        Vec3 mid = you.add(0, 1.1, 0), ahead = mid.subtract(eye).normalize(), side = ahead.cross(UP).normalize(), up = side.cross(ahead);
        double d = 7;
        Vec3 c = eye.add(ahead.scale(d));
        int w = 44, h = 28;
        double wide = d * 4.6 / w, high = d * 2.9 / h;
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) {
            double u = (i + 0.5 - w / 2.0) * wide, v = (j + 0.5 - h / 2.0) * high;
            float g = grey(u, v, t);
            Vec3 p = c.add(side.scale(u)).add(up.scale(v));
            AuraFx.sheet(f, p.x, p.y, p.z, side.scale(wide / 2 + 0.01), up.scale(high / 2 + 0.01), new float[]{g, g * 0.985F, g * 0.96F}, 1);
        }
        // the ground is not there: over it, out from under his eyes, the same grey as is behind that place (so there is no edge to it)
        Vec3 flat = new Vec3(ahead.x, 0, ahead.z).normalize(), across = new Vec3(-flat.z, 0, flat.x);
        double far = 0.25;
        for (int j = 0; j < 30; j++) {
            double next = far * 1.135, r = (far + next) / 2;
            for (int i = 0; i < 34; i++) {
                double q = Math.toRadians(-85 + 5 * (i + 0.5));
                Vec3 out = flat.scale(Math.cos(q)).add(across.scale(Math.sin(q))), along = new Vec3(-out.z, 0, out.x), p = new Vec3(eye.x, 0.075 + 0.0006 * j, eye.z).add(out.scale(r)), to = p.subtract(eye);
                double k = d / Math.max(0.2, to.dot(ahead));
                float g = grey(to.dot(side) * k, to.dot(up) * k, t);
                AuraFx.sheet(f, p.x, p.y, p.z, out.scale((next - far) / 2 + 0.01), along.scale(r * 0.0445 + 0.01), new float[]{g, g * 0.985F, g * 0.96F}, 1);
            }
            far = next;
        }
        // softer than its own squares, and it rolls; deepest about your feet
        for (int i = 0; i < 260; i++) {
            double u = (rnd(i, 1) - 0.5) * w * wide, v = Mth.positiveModulo(rnd(i, 2) * h * high + t * (0.012 + 0.02 * rnd(i, 3)), h * high) - h * high / 2;
            puff(f, c.add(side.scale(u)).add(up.scale(v)).subtract(ahead.scale(0.1 + 0.6 * rnd(i, 6))), side, up, 0.5 + 0.9 * rnd(i, 4), i + t * 0.01, grey(u, v, t) + 0.10F * (rnd(i, 5) - 0.5F), 0.16F);
        }
        for (int i = 0; i < 120; i++) {
            double q = rnd(i, 21) * 6.283 + t * 0.006 * (i % 2 == 0 ? 1 : -1), r = 0.3 + 2.6 * rnd(i, 22);
            Vec3 p = you.add(Math.cos(q) * r, 0.10 + 0.34 * rnd(i, 23) + 0.05 * Math.sin(t * 0.05 + i), Math.sin(q) * r);
            if (p.distanceTo(eye) > 1.1) puff(f, p, side, up, 0.30 + 0.35 * rnd(i, 24), i + t * 0.012, 0.30F + 0.16F * rnd(i, 25), 0.26F);
        }
        // off the two of them: they are only smoke themselves
        for (int k = 0; k < 2; k++) for (int i = 0; i < 90; i++) {
            float life = Mth.positiveModulo(rnd(i, 31 + k) + t * (0.012F + 0.012F * rnd(i, 33)), 1);
            Vec3 p = DeathScene.serpent(k, s, t, 1.9 + 6 * rnd(i, 34)).add(0, 0.12 + 0.9 * life, 0).add(side.scale(0.22 * Math.sin(life * 6 + i)));
            puff(f, p, side, up, 0.10 + 0.24 * life, i + life, 0.08F + 0.16F * life, 0.42F * (1 - life));
        }
        // and what there is in them: it is behind their teeth, and in the eyes of the one that has any
        float burns = 0.75F + 0.25F * Mth.sin(t * 0.31F);
        for (int k = 0; k < 2; k++) {
            Vec3 nose = DeathScene.serpent(k, s, t, 0), neck = DeathScene.serpent(k, s, t, 1.58), along = nose.subtract(neck).normalize();
            Vec3 aside = along.cross(UP).normalize(), over = aside.cross(along);
            AuraFx.glow(f, neck.lerp(nose, 0.62).subtract(over.scale(0.16)), 0.50, SPIRIT, 0.55F * burns);
            AuraFx.glow(f, neck.lerp(nose, 0.45).subtract(over.scale(0.12)), 0.24, new float[]{0.8F, 1, 0.8F}, 0.8F * burns);
            if (k == 0) for (int g = -1; g <= 1; g += 2) AuraFx.glow(f, neck.lerp(nose, 0.52).add(over.scale(0.26)).add(aside.scale(0.30 * g)), 0.13, SPIRIT, 1);
        }
        // your edge, coming away
        for (int i = 0; i < 260; i++) {
            float life = Mth.positiveModulo(rnd(i, 11) + t * (0.010F + 0.012F * rnd(i, 12)), 1);
            double y = 0.1 + 1.75 * rnd(i, 13), half = y > 1.38 ? 0.25 : y > 0.68 ? 0.48 : 0.24, x = (rnd(i, 14) < 0.5F ? -1 : 1) * half * (0.7 + 0.4 * rnd(i, 15)), curl = Math.sin(life * 5 + i) * 0.16 * life;
            puff(f, you.add(x + curl + x * 0.5 * life, y + 1.0 * life, 0.05), side, up, 0.07 + 0.20 * life, i + life, 0.07F + 0.10F * life, 0.75F * (1 - life));
        }
    }

    /** That grey, that far across and up the picture ({@link #smoke}: blocks, seven off). */
    private static final float[] SPIRIT = {0.25F, 1.0F, 0.45F};

    private static float grey(double u, double v, float t) {
        float drift = t * 0.012F;
        return (float) (0.62 + 0.30 * (cloud((float) (u / 0.673 + 12.5) * 0.31F + drift, (float) (v / 0.661 + 8.5) * 0.34F - drift * 1.7F) - 0.5) - 0.62 * Math.hypot(u / 28, v / 17));
    }

    // ------------------------------------------------------------------ what they go through

    private static final float[] STONE = {0.25F, 0.22F, 0.30F}, OCHRE = {0.62F, 0.36F, 0.12F};
    private static final float[] FACE = {0.72F, 0.72F, 1.12F, 0.5F, 0.92F, 0.86F};

    /** A block of it, its three half ways. */
    private static void block(AuraFx.Frame f, Vec3 p, Vec3 a, Vec3 b, Vec3 c, float[] rgb, float lit) {
        Vec3[] n = {a, a.scale(-1), b, b.scale(-1), c, c.scale(-1)}, u = {b, b, a, a, a, a}, v = {c, c, c, c, b, b};
        for (int i = 0; i < 6; i++) AuraFx.sheet(f, p.x + n[i].x, p.y + n[i].y, p.z + n[i].z, u[i], v[i], rgb, lit * FACE[i]);
    }

    /** The same, tumbling. */
    private static void tumbling(AuraFx.Frame f, Vec3 p, double size, double turn, int i, float[] rgb, float lit) {
        double q = turn + i, w = turn * 0.7 + i * 2.3;
        Vec3 a = new Vec3(Math.cos(q), Math.sin(q) * Math.cos(w), Math.sin(q) * Math.sin(w)), b = new Vec3(0, -Math.sin(w), Math.cos(w)), c = a.cross(b).normalize();
        b = c.cross(a).normalize();
        block(f, p, a.scale(size), b.scale(size * (0.6 + 0.4 * rnd(i, 141))), c.scale(size * (0.5 + 0.5 * rnd(i, 142))), rgb, lit);
    }

    /** How long ago, of the world's time, there; and how far it has been put back since the morning went over (0..1). */
    static float[] since(DeathScene.Strike k, BossState s, float t) {
        float now = DeathScene.clock(k.at(), s, t), back = s == BossState.P5_THRONE && DeathScene.passed(k.at(), s, t) ? ramp(now - DeathScene.clock(BossState.P5_THRONE, at("still")), 0, 46) : 0;
        return new float[]{now - DeathScene.clock(BossState.P5_LOOSE, k.when()), back};
    }

    private static boolean falling(BossState s) { return s == BossState.P5_LOOSE || s == BossState.P5_THRONE; }

    /** Every place one of them has gone through the bowl: the hole, the sand stood up round it, the pieces of it in the air and where they come down, its dust; and all of it back again. */
    private static void ruin(AuraFx.Frame f, BossState s, float t, Vec3 eye) {
        if (!falling(s)) return;
        int n = 0;
        for (DeathScene.Strike k : DeathScene.strikes()) {
            n++;
            float[] q = since(k, s, t);
            float age = q[0], here = 1 - q[1];
            if (age < 0 || here <= 0) continue;
            Vec3 c = k.at();
            if (k.floor()) {
                float open = Math.min(1, age / 3) * here;
                for (int i = 0; i < 6; i++) {
                    double a = i * 0.262;
                    AuraFx.sheet(f, c.x, 0.085 + 0.001 * i, c.z, new Vec3(Math.cos(a), 0, Math.sin(a)).scale(3.7 * open), new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(3.7 * open), new float[]{0.03F, 0.02F, 0.035F}, 1);
                }
                float up = ramp(age, 0, 5) * here;
                for (int i = 0; i < 15; i++) {
                    double a = i * 0.4189 + n, tilt = 0.5 + 0.6 * rnd(i, 111 + n), r = 4.6 + 0.9 * rnd(i, 112 + n);
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-out.z, 0, out.x), lie = out.scale(Math.cos(tilt)).add(0, -Math.sin(tilt), 0), top = side.cross(lie).scale(-1);
                    if (top.y < 0) top = top.scale(-1);
                    float shake = age < k.passing() ? 0.05F * Mth.sin(age * 1.9F + i * 2) : 0;
                    block(f, c.add(out.scale(r)).add(0, -1.0 + 1.75 * up + shake, 0), lie.scale(1.3 + 0.7 * rnd(i, 114 + n)), top.scale(0.38), side.scale(0.95 + 0.4 * rnd(i, 113 + n)), i % 4 == 0 ? OCHRE : STONE, 1);
                }
            }
            if (k.floor()) split(f, c, n, Math.min(1, age / 9) * here);
            for (int i = 0; i < 54; i++) {
                double a = rnd(i, 121 + n) * 6.283, size = 0.15 + 0.62 * Math.pow(rnd(i, 122 + n), 2), fast = 0.10 + 0.30 * rnd(i, 123 + n);
                Vec3 in = new Vec3(-c.x, 0, -8 - c.z).normalize(), from = k.floor() ? c.add(Math.cos(a) * 2 * rnd(i, 124), 0, Math.sin(a) * 2 * rnd(i, 124)) : c.add(Math.cos(a) * 3, -2 + 3 * rnd(i, 124), Math.sin(a) * 3),
                        v = k.floor() ? new Vec3(Math.cos(a) * fast, 0.45 + 0.65 * rnd(i, 125 + n), Math.sin(a) * fast) : in.scale(0.10 + 0.5 * rnd(i, 126 + n)).add(Math.cos(a) * 0.16, 0.05 + 0.40 * rnd(i, 125 + n), Math.sin(a) * 0.16);
                double g = 0.030, floor = size * 0.6, land = (v.y + Math.sqrt(v.y * v.y + 4 * g * Math.max(0, from.y - floor))) / (2 * g), m = Math.min(age, land);
                Vec3 p = from.add(v.x * m, v.y * m - g * m * m, v.z * m);
                double x = p.x / 52, z = (p.z + 2) / 38;
                if (age >= land && x * x + z * z > 1) continue;
                if (here < 1) p = from.lerp(p, here).add(0, 2.2 * here * (1 - here), 0);
                if (p.distanceTo(eye) > 2.2 + size) tumbling(f, p, size * Math.min(1, here * 3), m * 0.16 * here, i, i % 5 == 0 ? OCHRE : STONE, 1);
            }
            // its dust; and as long as there is any of it still going through
            for (int w = 0; w < (k.passing() > 40 ? 3 : 2); w++) {
                float d = age - w * Math.min(26, k.passing() / 3);
                if (d < 0 || d > 62) continue;
                for (int i = 0; i < 34; i++) {
                    double a = i * 0.1848 + rnd(i, 131 + n), r = 1.6 + d * (0.11 + 0.09 * rnd(i, 132));
                    Vec3 p = c.add(Math.cos(a) * r, (k.floor() ? 0.5 : -1) + d * 0.07 * rnd(i, 133) * (i % 3 == 0 ? 2.4 : 1), Math.sin(a) * r);
                    Vec3 to = p.subtract(eye);
                    if (to.length() < 5) continue;
                    Vec3 side = to.cross(UP).normalize();
                    puff(f, p, side, side.cross(to).normalize(), 0.7 + 0.055 * d, i + d * 0.01, 0.40F + 0.12F * rnd(i, 134), 0.46F * (1 - d / 62) * here);
                }
            }
        }
    }

    /** The sand torn open from there, five ways, and stood up on one side of it. */
    private static void split(AuraFx.Frame f, Vec3 c, int n, float k) {
        for (int j = 0; j < 5; j++) {
            double a = j * 1.2566 + n * 0.9;
            Vec3 p = c.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4);
            for (int i = 0; i < 7 && i < 7 * k; i++) {
                a += (rnd(i + j * 9, 161 + n) - 0.5) * 1.1;
                Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-way.z, 0, way.x), to = p.add(way.scale(1.7));
                double wide = 0.55 * (1 - i / 7.5), e = Math.hypot(to.x / 57, to.z / 41);
                // (not under him, nor up the steps, nor through his band)
                if (e > 1 || to.distanceTo(DeathScene.END) < 4 || Math.abs(to.x) < 11 && to.z < -26) break;
                Vec3 m = p.lerp(to, 0.5);
                AuraFx.sheet(f, m.x, 0.092, m.z, way.scale(1.0), side.scale(wide), new float[]{0.03F, 0.02F, 0.035F}, 1);
                if (i < 5) block(f, m.add(side.scale(wide + 0.45)).add(0, 0.10, 0), way.scale(0.80), new Vec3(-side.x * 0.45, 0.9, -side.z * 0.45).normalize().scale(0.16), side.scale(0.62).add(0, 0.30, 0), i % 3 == 0 ? OCHRE : STONE, 1);
                p = to;
            }
        }
    }

    private static final float[] SOOT = {0.10F, 0.09F, 0.11F};

    /** What Ruin has taken out of the stands and the wall, on the sand under where it was; and it burns up there, theirs, and the smoke of it stands over the bowl. */
    private static void fallen(AuraFx.Frame f, BossState s, float t, Vec3 eye) {
        if (!falling(s)) return;
        int n = 0;
        for (com.groid.papon.boss.Ruin.Bite b : com.groid.papon.boss.Ruin.BITES) {
            n++;
            float[] q = since(new DeathScene.Strike(b.at(), b.when(), 1, false, false, 0), s, t);
            float age = q[0], here = 1 - q[1];
            if (age < 0 || here <= 0) continue;
            double a = Math.atan2(b.at().z / 42, b.at().x / 58);
            Vec3 foot = new Vec3(56.5 * Math.cos(a), 0, 40.5 * Math.sin(a)), in = new Vec3(-foot.x / (58 * 58), 0, -foot.z / (42 * 42)).normalize(), side = new Vec3(-in.z, 0, in.x);
            for (int i = 0; i < (foot.distanceTo(eye) > 60 ? 24 : 46); i++) {
                double r = rnd(i, 171 + n), size = 0.40 + 1.75 * r * r, off = 2 * rnd(i, 172 + n) - 1, out = 10 * Math.pow(rnd(i, 173 + n), 1.7) * (1 - 0.4 * Math.abs(off)), over = 20 + 26 * rnd(i, 174 + n);
                Vec3 to = foot.add(side.scale(b.wide() * 0.95 * off)).add(in.scale(out)).add(0, 0.5 * size + 0.55 * Math.max(0, 3.5 - out) * rnd(i, 175 + n), 0);
                if (Math.abs(to.x) < 13 && to.z < -26) continue;
                Vec3 from = b.at().add(side.scale(b.wide() * 0.8 * off)).add(0, 7 * rnd(i, 176 + n) - 2, 0);
                float k = Mth.clamp((age - 5 * rnd(i, 177 + n)) / (float) over, 0, 1);
                if (k <= 0) continue;
                Vec3 p = new Vec3(Mth.lerp(k, from.x, to.x), Mth.lerp(k * k, from.y, to.y) + 3 * Math.sin(Math.PI * k), Mth.lerp(k, from.z, to.z));
                if (here < 1) p = from.lerp(p, here).add(0, 2.5 * here * (1 - here), 0);
                if (p.distanceTo(eye) > (here < 1 ? 14 : 2.5) + size) tumbling(f, p, size * Math.min(1, here * 3), k * over * 0.13 * here, i, i % 6 == 0 ? OCHRE : i % 4 == 0 ? SOOT : STONE, 1);
            }
            float burns = ramp(age, 8, 40) * here;
            if (burns <= 0) continue;
            float now = DeathScene.clock(b.at(), s, t);                     // (it stands, too, when everything does)
            for (int j = 0; j < 12; j++) {
                double off = (j + 0.5) / 6 - 1, big = (0.7 + 1.1 * rnd(j, 181 + n)) * burns;
                Vec3 at = j % 2 == 0 ? foot.add(in.scale(1 + 3 * rnd(j, 182 + n))).add(side.scale(b.wide() * 0.7 * off)).add(0, 0.8, 0)
                        : b.at().add(side.scale(b.wide() * 0.95 * off)).add(in.scale(-1.5)).add(0, -b.down() * (0.95 - 0.7 * Math.abs(off)), 0);
                Vec3 look = at.subtract(eye);
                if (look.length() < 6) continue;
                Vec3 across = look.cross(UP).normalize();
                AuraFx.glow(f, at.add(0, big, 0), 4.6 * big, new float[]{1F, 0.42F, 0.10F}, 0.30F * burns);
                for (int i = 0; i < 16; i++) {
                    float life = Mth.positiveModulo(rnd(i, 183 + j) + now * (0.045F + 0.03F * rnd(i, 184 + j)), 1);
                    double w = 0.46 * big * (1.1 - life) * (0.6 + 0.7 * rnd(i, 185)), sway = 0.35 * big * Math.sin(now * 0.16 + i * 2.1 + j);
                    float[] c = life < 0.22F ? new float[]{1F, 0.94F, 0.60F} : life < 0.5F ? new float[]{1F, 0.66F, 0.16F} : i % 2 == 0 ? new float[]{0.98F, 0.36F, 0.08F} : new float[]{0.72F, 0.16F, 0.06F};
                    AuraFx.flame(f, at.add(across.scale((rnd(i, 186 + j) - 0.5) * 2.6 * big * (1 - 0.7 * life) + sway * life)).add(0, 3.9 * big * life, 0), across.scale(w), UP.scale(w * 1.5), c, 1, 0.92F * (1 - life * life));
                }
            }
            // (it leans the way the two of them are going round)
            for (int i = 0; i < 17; i++) {
                float life = Mth.positiveModulo(i / 17F + now * 0.0055F, 1);
                if (life * 34 > age * 0.45) continue;
                Vec3 p = b.at().add(side.scale((rnd(i, 191 + n) - 0.5) * b.wide() + 9 * life * life)).add(in.scale(3 * life)).add(0, 2 + 36 * life, 0), to = p.subtract(eye);
                if (to.length() < 9) continue;
                Vec3 across = to.cross(UP).normalize();
                puff(f, p, across, across.cross(to).normalize(), 1.6 + 4.6 * life, i + now * 0.004, 0.07F + 0.11F * life, 0.62F * burns * (1 - life) * Math.min(1, life * 8));
            }
        }
    }

    /** What is loose, up round the throne behind them: stone, and snow, and gold off the walls, faster and higher; and let go of when they are. */
    private static void funnel(AuraFx.Frame f, BossState s, float t, Vec3 eye) {
        if (s != BossState.P5_THRONE || t < at("rise") || t > at("dawn") + 30) return;
        float go = t - at("rise"), let = ramp(t, at("dawn"), at("dawn") + 30);
        for (int i = 0; i < 520; i++) {
            float over = 84 - 30 * rnd(i, 151), late = 6 + 60 * rnd(i, 152), k = (go - late) / over;
            if (k < 0) continue;
            int round = (int) k;
            k -= round;
            if (go - (k * over) > at("dawn") - at("rise")) continue;
            double a = rnd(i, 153) * 6.283 + 7.5 * k * k + go * 0.012, r = Mth.lerp(ramp(k, 0, 0.45F), 26 + 16 * rnd(i, 154), 8 + 7 * rnd(i, 155)) + 13 * k * k, y = 0.3 + 78 * Math.pow(k, 2.1);
            Vec3 p = new Vec3(Math.cos(a) * r, y, -44 + Math.sin(a) * r);
            if (p.distanceTo(eye) < 3.5) continue;
            double size = (0.10 + 0.24 * rnd(i, 156)) * Math.min(1, k * 8) * (1 - let);
            if (i % 5 == 0) tumbling(f, p, size * 1.7, go * 0.2, i, i % 3 == 0 ? OCHRE : STONE, 1);
            else dot(f, p, size * 0.55, size * 0.55, i % 5 == 1 ? new float[]{1F, 0.62F, 0.14F} : i % 5 == 2 ? new float[]{0.95F, 0.36F, 0.60F} : SNOW, 1, eye);
        }
        // and the morning throws up the sand as it goes
        float w = DeathScene.wave(s, t);
        if (w > 3 && w < 60) for (int i = 0; i < 60; i++) {
            double a = i * 0.1047, r = w - 0.5 - 1.5 * rnd(i, 157);
            Vec3 p = new Vec3(DeathScene.SEAT.x + Math.cos(a) * r, 0.6 + 1.4 * rnd(i, 158), DeathScene.SEAT.z + Math.sin(a) * r), to = p.subtract(eye);
            if (p.z < -33 || to.length() < 5) continue;
            Vec3 side = to.cross(UP).normalize();
            puff(f, p, side, side.cross(to).normalize(), 1.1, i, 0.75F, 0.20F * (1 - w / 60));
        }
    }

    private static void puff(AuraFx.Frame f, Vec3 p, Vec3 side, Vec3 up, double r, double turn, float g, float alpha) {
        double x = Math.cos(turn) * r, y = Math.sin(turn) * r;
        g = Math.max(0.03F, g);
        AuraFx.flame(f, p, side.scale(x).add(up.scale(y)), side.scale(-y).add(up.scale(x)), new float[]{g, g * 0.985F, g * 0.96F}, 1, alpha);
    }

    private static float cloud(float x, float y) { return 0.55F * lump(x, y, 91) + 0.30F * lump(x * 2.3F, y * 2.3F, 92) + 0.15F * lump(x * 5, y * 5, 93); }

    private static float lump(float x, float y, int k) {
        int i = Mth.floor(x), j = Mth.floor(y);
        float a = x - i, b = y - j;
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        return Mth.lerp(b, Mth.lerp(a, rnd(i + j * 57, k), rnd(i + 1 + j * 57, k)), Mth.lerp(a, rnd(i + j * 57 + 57, k), rnd(i + j * 57 + 58, k)));
    }
}
