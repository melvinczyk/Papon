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
        blood(f, s, t, eye, his);
        weather(f, s, t, eye);
        rubble(f, s, t, eye);
        if (DeathScene.warrior(s, t)) smoke(f, t, DeathScene.you(s, t).at(), eye);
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
            if (wrist != null) for (String b : new String[]{"wrist1", "slides", "wrist2"}) burst(f, 60, new Vec3(wrist.x, 0.12, wrist.z), new Vec3(0, 0.05, -0.02), 0.08, 34, 0.024, t - at(b), eye);
        }
        if (wrist == null || s == BossState.P5_FAREWELL && t > at("word") - 10 || s == BossState.P5_FALL && t < at("slid") || DeathScene.eyes(s, t) == 1) return;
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
        if (s != BossState.P5_LOOSE && s != BossState.P5_THRONE || s == BossState.P5_LOOSE && t < at("quake")) return;
        float much = s == BossState.P5_LOOSE ? ramp(t, at("quake"), at("wild")) : 1;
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
     * Behind you, from his eyes: nothing but grey, a throne that is hardly there and two long necks over it; and your own edge coming away upward. You are drawn as you are, with
     * no light on you at all (client/EndPose).
     */
    private static void smoke(AuraFx.Frame f, float t, Vec3 you, Vec3 eye) {
        Vec3 mid = you.add(0, 1.1, 0), ahead = mid.subtract(eye).normalize(), side = ahead.cross(UP).normalize(), up = side.cross(ahead);
        double d = 7;
        Vec3 c = eye.add(ahead.scale(d));
        float drift = t * 0.012F;
        int w = 26, h = 18;
        double wide = d * 2.5 / w, high = d * 1.7 / h;
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) {
            double u = (i + 0.5 - w / 2.0) * wide, v = (j + 0.5 - h / 2.0) * high, away = Math.hypot(u / (w * wide), v / (h * high));
            float n = cloud(i * 0.31F + drift, j * 0.34F - drift * 1.7F), g = (float) (0.62 + 0.30 * (n - 0.5) - 0.62 * away);
            Vec3 p = c.add(side.scale(u)).add(up.scale(v));
            AuraFx.sheet(f, p.x, p.y, p.z, side.scale(wide / 2 + 0.01), up.scale(high / 2 + 0.01), new float[]{g, g * 0.985F, g * 0.96F}, 1);
        }
        // softer than its own squares; two of them rising either side of you, and the seat between
        for (int i = 0; i < 150; i++) {
            double u = (rnd(i, 1) - 0.5) * w * wide, v = Mth.positiveModulo(rnd(i, 2) * h * high + t * (0.012 + 0.02 * rnd(i, 3)), h * high) - h * high / 2, r = 0.5 + 0.9 * rnd(i, 4);
            float g = (float) (0.60 - 0.62 * Math.hypot(u / (w * wide), v / (h * high)) + 0.16 * (rnd(i, 5) - 0.5));
            puff(f, c.add(side.scale(u)).add(up.scale(v)).subtract(ahead.scale(0.1 + 0.6 * rnd(i, 6))), side, up, r, i + t * 0.01, g, 0.16F);
        }
        for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 46; i++) {
            double q = i / 45.0, u = k * (1.35 + 1.25 * q - 0.55 * q * q * q + 0.42 * Math.sin(q * 6.5 + t * 0.02)), v = -2.6 + 5.9 * q, r = i > 41 ? 0.62 : 0.42 - 0.12 * q;
            puff(f, c.subtract(ahead.scale(0.8)).add(side.scale(u)).add(up.scale(v)), side, up, r, i * 0.7, 0.17F, 0.20F);
        }
        for (int i = 0; i < 40; i++) puff(f, c.subtract(ahead.scale(0.7)).add(side.scale((rnd(i, 7) - 0.5) * 1.9)).add(up.scale(0.6 + 2.3 * rnd(i, 8))), side, up, 0.4, i, 0.22F, 0.10F);
        // your edge, coming away
        for (int i = 0; i < 260; i++) {
            float life = Mth.positiveModulo(rnd(i, 11) + t * (0.010F + 0.012F * rnd(i, 12)), 1);
            double y = 0.1 + 1.75 * rnd(i, 13), half = y > 1.38 ? 0.25 : y > 0.68 ? 0.48 : 0.24, x = (rnd(i, 14) < 0.5F ? -1 : 1) * half * (0.7 + 0.4 * rnd(i, 15)), curl = Math.sin(life * 5 + i) * 0.16 * life;
            puff(f, you.add(x + curl + x * 0.5 * life, y + 1.0 * life, 0.05), side, up, 0.07 + 0.20 * life, i + life, 0.07F + 0.10F * life, 0.75F * (1 - life));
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
