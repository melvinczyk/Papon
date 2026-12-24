package com.groid.papon.client;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.GodScene;
import com.groid.papon.boss.Song;
import com.groid.papon.client.AuraFx.Frame;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.client.AuraFx.glow;
import static com.groid.papon.client.AuraFx.rnd;
import static com.groid.papon.client.AuraFx.sheet;
import static com.groid.papon.client.AuraFx.streak;
import static com.groid.papon.client.AuraFx.thrown;

/**
 * What his song does to a stadium, and what the sky does to a car (scene 4; boss/GodScene has when). The staves of it going up round him with the notes on them; a sun on
 * the sand, a ring of it lit on each of the record's own strums; everything loose drawn in to him; and on the downbeat, fire: out of the sand all the way round, on every
 * beat; explosions on the walls, rockets, paper, two dragons of it round him; his fist shuts and it is out; his name, and all of it again. Then purple: between his
 * fingers; four bolts and a car; down behind him; its tyres, and the ring of burning sand it leaves round him. No particles: worked out from the scene's clock, in the
 * pieces AuraFx is made of, so the game and the drawn clip show the same. Places are the bowl's own.
 */
public final class GodShow {
    private GodShow() {}

    private static final float[] GOLD = {1F, 0.72F, 0.22F}, PALE = {1F, 0.92F, 0.68F}, WHITE = {1, 1, 1}, EMBER = {1F, 0.45F, 0.12F}, VIOLET = {0.62F, 0.25F, 1F}, LILAC = {0.93F, 0.72F, 1F};
    /** What a flame goes through as it goes: white at the root, and soot at the end of it. */
    private static final float[][] FLAME = {{1F, 0.97F, 0.80F}, {1F, 0.86F, 0.36F}, {1F, 0.58F, 0.13F}, {0.86F, 0.24F, 0.07F}, {0.27F, 0.15F, 0.13F}},
            PURPLE = {{1F, 0.95F, 1F}, {0.95F, 0.70F, 1F}, {0.70F, 0.32F, 1F}, {0.38F, 0.10F, 0.80F}, {0.14F, 0.09F, 0.22F}},
            SMOKE = {{0.92F, 0.88F, 0.98F}, {0.80F, 0.76F, 0.88F}, {0.66F, 0.62F, 0.76F}, {0.52F, 0.48F, 0.62F}, {0.42F, 0.39F, 0.50F}};

    /** Everything of it at tick {@code t} of {@code s}, seen from {@code eye}. */
    public static Frame at(BossState s, float t, Vec3 eye) {
        float c = GodScene.clock(s, t);
        Frame f = new Frame(new ArrayList<>(4096), new ArrayList<>(2048), new ArrayList<>(256), 1 - GodScene.ramp(c, GodScene.when("car.whistle"), GodScene.when("car.cough") + 20));
        if (c < GodScene.when("serenade.start") || c > GodScene.when("go.end") + 400) return f;
        AuraFx.from(eye);
        Vec3 heart = GodScene.stand(s, t).add(0, 1.6, 0);
        if (c < GodScene.when("toss.end")) {
            crown(f, c - GodScene.when("serenade.hit1"), eye);
            suns(f, s, t, c);
            staves(f, c, heart, eye);
            drawn(f, c, heart, eye);
            erupt(f, c, heart, eye);
        }
        if (s == BossState.P3_CRUSH || s == BossState.P3_SHOWCAR) car(f, s, t, eye);
        fires(f, c, eye);
        if (GodScene.wild(s, t) > 0.3F) AuraFx.flashes(f, t, eye, 0.8F * GodScene.wild(s, t));
        for (AuraScene.Shell x : shells()) AuraFx.rocket(f, x, c - x.at(), eye);
        return f;
    }

    // ------------------------------------------------------------------ the pieces

    private static float[] of(float[][] palette, float age) {
        float x = Mth.clamp(age, 0, 0.999F) * (palette.length - 1);
        int i = (int) x;
        float[] a = palette[i], b = palette[i + 1];
        return new float[]{Mth.lerp(x - i, a[0], b[0]), Mth.lerp(x - i, a[1], b[1]), Mth.lerp(x - i, a[2], b[2])};
    }

    /** How much of what is behind one square of fire it takes away: a good fire is many of them deep, its edges are one. */
    private static final float THIN = 0.42F;

    /** A block of it, turned to be seen and to be seen through, brighter in the middle. */
    private static void puff(Frame f, Vec3 p, double r, float[] c, Vec3 eye, int seed) { puff(f, p, r, c, eye, seed, 0.13F); }

    private static void puff(Frame f, Vec3 p, double r, float[] c, Vec3 eye, int seed, float edge) {
        if (r < 0.03) return;
        Vec3 to = p.subtract(eye);
        double far = to.length();
        if (far < 3.4) return;
        r = Math.min(r, 0.042 * far);                    // (never a wall of it against the lens)
        to = to.scale(1 / far);
        Vec3 right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        double a = seed % 4 * Math.PI / 8, x = Math.cos(a) * r, y = Math.sin(a) * r;
        AuraFx.flame(f, p, right.scale(x).add(up.scale(y)), up.scale(x).subtract(right.scale(y)), c, 1 - edge, THIN);
        Vec3 q = p.subtract(to.scale(0.05));
        AuraFx.flame(f, q, right.scale(x * 0.55).add(up.scale(y * 0.55)), up.scale(x * 0.55).subtract(right.scale(y * 0.55)), c, 1 + 0.9F * edge, THIN);
    }

    /** A place on a flat thing: {@code r} out from its middle at {@code w}, across {@code u} and {@code v}. */
    private static Vec3 on(Vec3 c, Vec3 u, Vec3 v, double r, double w) { return c.add(u.scale(Math.cos(w) * r)).add(v.scale(Math.sin(w) * r)); }

    private static void plate(Frame f, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] rgb, float near, float far) {
        if (near <= 0.004F && far <= 0.004F) return;
        f.quads().add(new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z, (float) d.x, (float) d.y, (float) d.z, rgb[0], rgb[1], rgb[2], near, far, 1});
    }

    private static void hoop(Frame f, Vec3 c, double r, double wide, float[] rgb, float a) {
        if (a <= 0.004F || r <= 0) return;
        Vec3 u = new Vec3(1, 0, 0), v = new Vec3(0, 0, 1);
        for (int i = 0; i < 40; i++) {
            double p = i * Math.PI / 20, q = p + Math.PI / 20, in = Math.max(0, r - wide);
            plate(f, on(c, u, v, r, p), on(c, u, v, r, q), on(c, u, v, in, q), on(c, u, v, in, p), rgb, a, 0);
        }
    }

    /** The sun of the old stones, as far out as {@code lit} says each ring of it is lit (eight of them), lying on {@code u} and {@code v}. */
    private static void sun(Frame f, Vec3 c, Vec3 u, Vec3 v, double size, float[] lit, double turn, float[] one, float[] two) {
        ringOf(f, c, u, v, size, 1.75, 1.95, 32, 1, turn, one, lit[0]);
        rays(f, c, u, v, size, 2.1, 3.15, 12, 0.72, turn, two, lit[1]);
        ringOf(f, c, u, v, size, 3.4, 3.85, 20, 0.62, -turn * 1.3, one, lit[2]);
        ringOf(f, c, u, v, size, 4.2, 4.38, 40, 1, turn, two, lit[3]);
        rays(f, c, u, v, size, 4.5, 7.0, 8, 0.6, turn, one, lit[3]);
        rays(f, c, u, v, size, 4.5, 5.6, 8, 0.4, turn + Math.PI / 8, two, lit[3]);
        ringOf(f, c, u, v, size, 7.3, 7.75, 36, 0.5, -turn * 0.8, two, lit[4]);
        ringOf(f, c, u, v, size, 8.2, 8.45, 48, 1, turn, one, lit[5]);
        rays(f, c, u, v, size, 8.6, 11.6, 16, 0.66, turn * 0.7, one, lit[5]);
        ringOf(f, c, u, v, size, 12.1, 12.6, 64, 0.55, -turn * 0.5, two, lit[6]);
        ringOf(f, c, u, v, size, 13.1, 13.3, 64, 1, turn, one, lit[6]);
        rays(f, c, u, v, size, 13.6, 20.5, 24, 0.5, turn * 0.5, one, lit[7]);
    }

    private static void ringOf(Frame f, Vec3 c, Vec3 u, Vec3 v, double size, double in, double out, int n, double full, double turn, float[] rgb, float a) {
        if (a <= 0.01F) return;
        for (int i = 0; i < n; i++) {
            double p = turn + i * Math.PI * 2 / n, q = p + Math.PI * 2 / n * full;
            plate(f, on(c, u, v, in * size, p), on(c, u, v, in * size, q), on(c, u, v, out * size, q), on(c, u, v, out * size, p), rgb, a, a * 0.75F);
        }
    }

    private static void rays(Frame f, Vec3 c, Vec3 u, Vec3 v, double size, double in, double out, int n, double wide, double turn, float[] rgb, float a) {
        if (a <= 0.01F) return;
        double half = Math.PI / n * wide;
        for (int i = 0; i < n; i++) {
            double w = turn + i * Math.PI * 2 / n;
            Vec3 tip = on(c, u, v, out * size, w);
            plate(f, on(c, u, v, in * size, w - half), on(c, u, v, in * size, w + half), tip, tip, rgb, a, a * 0.45F);
        }
    }

    // ------------------------------------------------------------------ his song

    /** On his first strum what he was wearing goes: a crown of fries, up in sparks. */
    private static void crown(Frame f, float d, Vec3 eye) {
        if (d < 0 || d > 60) return;
        if (d < 7) glow(f, new Vec3(0, 3.0, 0), 2.6, PALE, 0.7F * (1 - d / 7));
        for (int i = 0; i < 46; i++) {
            float life = 34 + 24 * rnd(i, 301), k = d / life;
            if (k >= 1) continue;
            double w = rnd(i, 302) * Math.PI * 2, s = 0.05 + 0.13 * rnd(i, 303);
            Vec3 p = thrown(new Vec3(Math.cos(w) * 0.5, 2.7 + 0.8 * rnd(i, 304), Math.sin(w) * 0.4 - (i % 3 == 0 ? 0.8 : 0)), new Vec3(Math.cos(w) * s, 0.16 + 0.2 * rnd(i, 305), Math.sin(w) * s), d, 0.06, 0.03);
            if (p.y < 0.05) continue;
            double a = i + d * 0.25;
            Vec3 along = new Vec3(Math.cos(a) * Math.sin(a * 0.4), Math.cos(a * 0.4), Math.sin(a) * Math.sin(a * 0.4)).scale(0.13 * (1 - k * k));
            streak(f, p.subtract(along), p.add(along), eye, 0.075 * (1 - k * k), of(FLAME, k * 0.8F), 1, 1, false);
            if (i % 3 == 0) glow(f, p, 0.16, EMBER, 0.7F * (1 - k));
        }
    }

    /** How hard he is hitting the strings (or, after, the whole band is). */
    private static float pulse(float c) {
        Song song = Song.get(Song.PARA_SIEMPRE);
        double at = (c - GodScene.when("serenade.start")) / 20.0;
        if (song == null || c >= GodScene.when("ascend.fist")) return 0;
        if (c < GodScene.when("serenade.last")) return song.strumAt(at);
        double b = song.beatAt(at);
        return (float) Math.pow(1 - (b - Math.floor(b)), 2);
    }

    private static void suns(Frame f, BossState s, float t, float c) {
        if (c < GodScene.when("serenade.hit1")) return;
        int last = GodScene.when("serenade.last"), fist = GodScene.when("ascend.fist"), word = GodScene.when("ascend.word"), pick = GodScene.when("serenade.pick"), end = GodScene.when("toss.end");
        float[] lit = new float[8];
        float up = c < last ? 1 : Mth.lerp(GodScene.ramp(c, fist, fist + 5), 1, 0.10F), again = c < word ? 0 : (float) Math.exp(-(c - word) / 30);
        if (c >= word) up = 0.45F + 0.55F * again;
        up *= 1 - GodScene.ramp(c, end - 60, end - 4);
        float beat = pulse(c);
        for (int i = 0; i < 8; i++) {
            float d = c - GodScene.when("serenade.hit" + (i + 1));
            if (d < 0) break;
            lit[i] = up * Math.min(1, d / 2) * (0.26F + 0.6F * (float) Math.exp(-d / 9) + 0.22F * beat + 0.5F * again);
        }
        // everything comes in: it shrinks to him; and goes out through the walls
        double in = GodScene.ramp(c, pick, last - 2), size = c < last ? 1 - 0.45 * in : 1;
        Vec3 u = new Vec3(1, 0, 0), v = new Vec3(0, 0, 1);
        sun(f, new Vec3(0, 0.05, 0), u, v, size, lit, c * 0.006 + 2.2 * in * in, GOLD, PALE);
        for (int j = 0; j < 2; j++) {
            float d = c - (j == 0 ? last : word), k = d / 26;
            if (d < 0 || k >= 1) continue;
            float[] all = new float[8];
            java.util.Arrays.fill(all, 0.7F * (1 - k));
            sun(f, new Vec3(0, 0.08, 0), u, v, 1 + 3.2 * (1 - (1 - k) * (1 - k)), all, 0.5 + d * 0.03, PALE, EMBER);
        }
    }

    /** The record's notes, in seconds of it, that go up on the staves. */
    private static final double[] NOTES = {0.32, 0.6, 1.08, 1.53, 2.09, 2.67, 3.25, 3.81, 4.36, 4.92, 5.44, 5.78, 6.2, 6.81, 7.16, 7.75, 8.34, 8.92, 9.68, 10.03, 10.64, 11.24, 11.84, 12.4, 12.98, 13.54, 14.14, 14.72, 15.3, 15.96, 16.56, 16.92, 17.4, 17.84, 18.2};

    /** Up out of the guitar and round and round him: five lines, and what he is playing on them. */
    private static void staves(Frame f, float c, Vec3 heart, Vec3 eye) {
        int from = GodScene.when("serenade.hit2"), pick = GodScene.when("serenade.pick"), last = GodScene.when("serenade.last");
        if (c < from || c > last + 4) return;
        float out = GodScene.ramp(c, from, from + 110), in = GodScene.ramp(c, pick, last - 3), a = (0.42F + 0.4F * pulse(c)) * (1 - 0.6F * GodScene.ramp(c, last - 6, last + 3));
        for (int l = 0; l < 5; l++) {
            Vec3 was = null;
            for (int i = 0; i <= 54; i++) {
                double k = i / 54.0;
                if (k > out) break;
                Vec3 p = staff(k, (l - 2) * 0.15, c, in, heart);
                float b = a * (float) (Math.min(1, k * 7) * Math.min(1, (1 - k) * 4)) * clear(p, heart, eye);
                if (was != null) streak(f, was, p, eye, 0.045, l % 2 == 0 ? GOLD : PALE, b, b, true);
                was = p;
            }
        }
        for (int i = 0; i < NOTES.length; i++) {
            float d = c - GodScene.when("serenade.start") - (float) NOTES[i] * 20, k = d / 128;
            if (d < 0 || k >= 1 || k > out) continue;
            Vec3 p = staff(k, (i * 7 % 5 - 2) * 0.15, c, in, heart);
            float b = clear(p, heart, eye) * Math.min(1, (1 - k) * 5);
            if (b < 0.3F || p.distanceTo(eye) < 2.5) continue;
            Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
            double z = 0.95 * Math.min(1, d / 4) * b;
            Vec3 h = right.scale(0.13 * z).add(up.scale(0.035 * z)), g = up.scale(0.095 * z);              // (light, all of it: it hides nothing)
            plate(f, p.subtract(h).subtract(g), p.add(h).subtract(g), p.add(h).add(g), p.subtract(h).add(g), PALE, 0.95F, 0.95F);
            Vec3 stem = p.add(right.scale(0.115 * z));
            streak(f, stem, stem.add(up.scale(0.52 * z)), eye, 0.05, PALE, 0.95F, 0.95F, true);
            if (i % 2 == 0) streak(f, stem.add(up.scale(0.5 * z)), stem.add(up.scale(0.3 * z)).add(right.scale(0.2 * z)), eye, 0.07, PALE, 0.95F, 0.95F, true);
            glow(f, p, 0.42, GOLD, 0.55F * b);
        }
    }

    private static Vec3 staff(double k, double line, float c, float in, Vec3 heart) {
        double w = 2.2 + k * Math.PI * 3.9 + c * 0.021 + in * 3, r = Mth.lerp(in, 1.5 + 2.3 * Math.sqrt(k), 0.7);
        return new Vec3(Math.cos(w) * r, Mth.lerp(in, heart.y - 0.9 + 3.9 * k + 0.16 * Math.sin(k * 14 + c * 0.05) + line, heart.y + line * 0.4), Math.sin(w) * r);
    }

    /** Nothing of it across his face: 1 behind him and at his sides, none in front. */
    private static float clear(Vec3 p, Vec3 heart, Vec3 eye) {
        Vec3 a = new Vec3(p.x, 0, p.z).normalize(), b = new Vec3(eye.x - heart.x, 0, eye.z - heart.z).normalize();
        double far = Math.hypot(eye.x - heart.x, eye.z - heart.z);
        return (float) (1 - (1 - Mth.clamp((far - 9) / 6, 0, 0.8)) * Mth.clamp((a.dot(b) - 0.05) / 0.3, 0, 1));
    }

    /** Everything loose in the bowl is on its way to him: light, sand, paper, breath. */
    private static void drawn(Frame f, float c, Vec3 heart, Vec3 eye) {
        int pick = GodScene.when("serenade.pick"), last = GodScene.when("serenade.last");
        if (c < pick || c >= last) return;
        float k = GodScene.ramp(c, pick, last - 4);
        for (int i = 0; i < 120; i++) {
            float span = 15 - 6 * k, at = c + rnd(i, 310) * span, d = 1 - at % span / span;
            int n = (int) (at / span);
            double w = rnd(i + n * 131, 311) * Math.PI * 2 + (1 - d) * 1.6, r = 0.8 + (4 + 15 * rnd(i, 312)) * d * d, y = heart.y + (rnd(i + n * 131, 313) * 9 - 3) * d * d;
            Vec3 p = new Vec3(Math.cos(w) * r, Math.max(0.05, y), Math.sin(w) * r), q = p.add(p.subtract(heart).normalize().scale(0.4 + 2.2 * d));
            streak(f, p, q, eye, 0.06, i % 3 == 0 ? WHITE : GOLD, 0.85F * k * clear(p, heart, eye), 0, true);
        }
        for (int i = 0; i < 70; i++) {
            float span = 22, d = (c + rnd(i, 314) * span) % span / span;
            double w = rnd(i, 315) * Math.PI * 2 + d * 2, r = 1.4 + (2 + 8 * rnd(i, 316)) * (1 - d);
            Vec3 p = new Vec3(Math.cos(w) * r, 0.05 + d * d * (heart.y + 1.2 * rnd(i, 317)), Math.sin(w) * r);
            puff(f, p, 0.09 * (1 - d) * k, new float[]{0.86F, 0.72F, 0.46F}, eye, i);
        }
        glow(f, heart.add(0, 0, -0.9), 1.4 + 2.2 * k, PALE, 0.42F * k);
        for (int j = 0; j < 3; j++) { double d = 1 - (c * 0.06 + j / 3.0) % 1; hoop(f, new Vec3(0, 0.07, 0), 1.2 + 17 * d, 1.1, GOLD, 0.5F * k * (float) (1 - d)); }
    }

    // ------------------------------------------------------------------ the stadium goes up

    /** One of them out of the sand: when, where, how high, and of what. */
    private record Fire(int at, double x, double z, float high, float[][] of) {}

    /** One in the air, or on a wall. */
    private record Blast(int at, Vec3 place, float size, float[][] of) {}

    @org.jetbrains.annotations.Nullable private static List<Fire> fires;
    @org.jetbrains.annotations.Nullable private static List<Blast> blasts;
    @org.jetbrains.annotations.Nullable private static List<AuraScene.Shell> shells;

    private static final int COLUMNS = 22;

    private static Vec3 column(int i, double in) {
        double w = (i + 0.5) * Math.PI * 2 / COLUMNS;
        return new Vec3(Math.sin(w) * (Coliseum.A - in), 0, -Math.cos(w) * (Coliseum.B - in));
    }

    /** Thirteen of them are standing there. */
    private static boolean stage(Vec3 p) { return p.z < -11 && Math.abs(p.x) < 13; }

    private static Vec3 wall(double yaw, double out, double y) {
        double a = Math.toRadians(yaw + 90);
        return new Vec3(Math.cos(a) * (Coliseum.A + out), y, Math.sin(a) * (Coliseum.B + out));
    }

    private static List<Double> beats() {
        List<Double> l = new ArrayList<>();
        Song song = Song.get(Song.PARA_SIEMPRE);
        int last = GodScene.when("serenade.last"), fist = GodScene.when("ascend.fist");
        for (int i = 1; last + i * 11.6 < fist - 6; i++) l.add(last + i * 11.6);
        if (song == null) return l;
        l.clear();
        for (double b : song.beats) { double c = GodScene.when("serenade.start") + b * 20; if (c > last + 5 && c < fist - 5) l.add(c); }
        return l;
    }

    private static void plan() {
        if (fires != null) return;
        List<Fire> l = new ArrayList<>();
        List<Blast> b = new ArrayList<>();
        List<AuraScene.Shell> r = new ArrayList<>();
        int last = GodScene.when("serenade.last"), horns = GodScene.when("ascend.horns"), word = GodScene.when("ascend.word"), hit = GodScene.when("crush.end"), glow = GodScene.when("showcar.glow"), stop = GodScene.when("showcar.stop"), go = GodScene.when("go.go");
        if (last > 50000) { fires = l; blasts = b; shells = r; return; }
        // from behind him round both ways, and they meet in front; then on every beat, every other one; all of them with the trumpets
        for (int i = 0; i < COLUMNS; i++) {
            Vec3 p = column(i, 4.5);
            if (stage(p)) continue;
            int way = Math.min(i, COLUMNS - 1 - i);
            l.add(new Fire(last + 1 + (int) (way * 1.25), p.x, p.z, 17, FLAME));
            l.add(new Fire(horns + i % 2, p.x, p.z, 22, FLAME));
            l.add(new Fire(word + i % 3, p.x, p.z, 21, FLAME));
            l.add(new Fire(word + 19 + way, p.x, p.z, 13, FLAME));
            l.add(new Fire(hit + 2 + way, p.x, p.z, 11, PURPLE));
            l.add(new Fire(glow + way, p.x, p.z, 15, PURPLE));
            l.add(new Fire(glow + 20 + i % 2 * 4, p.x, p.z, 10, PURPLE));
            if (i % 2 == 0) l.add(new Fire(go + way / 2, p.x, p.z, 12, FLAME));
        }
        for (int i = 0; i < 10; i++) {
            double w = (i + 0.5) * Math.PI / 5;
            l.add(new Fire(word + 2, Math.sin(w) * 11, Math.cos(w) * 9, 12, FLAME));
            if (i > 2 && i < 7) l.add(new Fire(horns + 2, Math.sin(w) * 11, Math.cos(w) * 9, 13, FLAME));
        }
        int n = 0;
        for (double q : beats()) {
            int t = (int) Math.round(q);
            for (int i = n % 2; i < COLUMNS; i += 2) { Vec3 p = column(i, 4.5); if (!stage(p)) l.add(new Fire(t, p.x, p.z, n % 4 == 0 ? 15 : 10, FLAME)); }
            for (int i = 0; i < 2; i++) b.add(new Blast(t + i * 3, wall(n * 97 + i * 171, 9, 19 + 5 * (n * 3 + i) % 9), 4.6F + (n + i) % 3, FLAME));
            for (int i = 0; i < 3; i++) r.add(shell(t + i * 2, n * 67 + i * 118, 27 + 4 * ((n + i) % 3), 6.5F, (n + i) % 4));
            n++;
        }
        for (int i = 0; i < 9; i++) {
            b.add(new Blast(last + 2 + i, wall(180 + (i - 4) * 40, 8, 17 + 4 * (i % 3)), 6.5F, FLAME));
            b.add(new Blast(horns + i, wall(180 + (i - 4) * 38, 8, 20 + 4 * (i % 3)), 6.5F, FLAME));
            b.add(new Blast(word + i, wall(180 + (i - 4) * 38, 8, 18 + 5 * (i % 3)), 7F, FLAME));
            r.add(shell(last + 3 + i, 180 + (i - 4) * 27, 25 + 5 * (i % 3), 8, i % 4));
        }
        for (int i = 0; i < 26; i++) r.add(shell(word + i * 3 / 2, i * 137.5, 25 + 4.5 * (i % 4), i % 5 == 0 ? 9 : 7, i % 4));
        for (int i = 0; i < 20; i++) r.add(shell(glow + 1 + i * 2, i * 137.5, 25 + 4.5 * (i % 4), i % 4 == 0 ? 9 : 7, i % 3 == 2 ? 3 : 4 + i % 2));
        for (int i = 0; i < 10; i++) r.add(shell(stop - 4 + i * 2, 180 + (i - 5) * 24, 25 + 4 * (i % 3), 6.5F, 4 + i % 2));
        for (int i = 0; i < 10; i++) r.add(shell(go + i, i * 36, 26 + 4 * (i % 3), 7, i % 4));
        b.add(new Blast(hit, new Vec3(0, 1.4, -7.6), 7.5F, PURPLE));
        for (int i = 0; i < 6; i++) b.add(new Blast(hit + 2 + i, new Vec3((i % 2 == 0 ? 1 : -1) * (3 + 1.6 * i), 1 + 0.5 * i, -9 + 0.3 * i), 3.4F, PURPLE));
        blasts = b;
        shells = r;
        fires = l;
    }

    private static AuraScene.Shell shell(int at, double yaw, double y, float size, int colour) { return new AuraScene.Shell(at, wall(yaw, 9, y), size * 1.35F, colour); }

    static List<AuraScene.Shell> shells() { plan(); return shells; }

    /** His fist: whatever was burning is not. */
    private static float quenched(int born, float c) {
        int fist = GodScene.when("ascend.fist");
        return born < fist && c >= fist ? 1 - GodScene.ramp(c, fist, fist + 6) : 1;
    }

    private static void fires(Frame f, float c, Vec3 eye) {
        plan();
        for (int n = 0; n < fires.size(); n++) {
            Fire x = fires.get(n);
            float d = c - x.at, full = quenched(x.at, c);
            if (d < 0 || d > 32 || full <= 0 || Math.hypot(x.x - eye.x, x.z - eye.z) < 9) continue;
            for (int i = 0; i < 46; i++) {
                float born = i * 0.33F, age = (d - born) / (11 + 6 * rnd(i, 320));
                if (age < 0 || age >= 1) continue;
                int q = i + n * 37;
                double y = x.high * (1 - Math.pow(1 - age, 1.9)) * (0.62 + 0.38 * rnd(q, 321)), wide = 0.3 + 1.7 * age;
                Vec3 p = new Vec3(x.x + (rnd(q, 322) - 0.5) * 2 * wide, 0.2 + y, x.z + (rnd(q, 323) - 0.5) * 2 * wide);
                puff(f, p, (0.30 + 0.042 * x.high) * (1 - 0.72 * age * age) * full, of(x.of, age * (0.7F + 0.45F * rnd(q, 324))), eye, q);
            }
            float hot = Math.max(0, 1 - d / 22) * full;
            Vec3 foot = new Vec3(x.x, 0.1, x.z);
            streak(f, foot, foot.add(0, x.high * Math.min(1, d / 5) * 0.8, 0), eye, 2.6 * hot, x.of[1], 0.55F * hot, 0, true);
            glow(f, foot.add(0, 1.8, 0), 4.2, x.of[2], 0.42F * hot);
        }
        for (int n = 0; n < blasts.size(); n++) {
            Blast x = blasts.get(n);
            float d = c - x.at, full = quenched(x.at, c);
            if (d < 0 || d > 34 || full <= 0) continue;
            if (d < 5) glow(f, x.place, x.size * (1.1 + 0.2 * d), x.of[0], 0.8F * (1 - d / 5) * full);
            for (int i = 0; i < 60; i++) {
                float age = d / (17 + 15 * rnd(i + n, 330));
                if (age >= 1) continue;
                double y = 1 - 2 * (i + 0.5) / 60, r = Math.sqrt(1 - y * y), w = i * 2.39996 + n, far = x.size * (1 - Math.exp(-d / 3.4)) * (0.35 + 0.65 * rnd(i + n, 331));
                Vec3 p = x.place.add(Math.cos(w) * r * far, y * far * 0.9 + 0.07 * d, Math.sin(w) * r * far);
                puff(f, p.y < 0.3 ? new Vec3(p.x, 0.3, p.z) : p, x.size * 0.17 * (1 - age * age) * full, of(x.of, age * 0.85F + 0.25F * rnd(i, 332)), eye, i + n);
            }
            for (int i = 0; i < 16; i++) {
                float age = d / (12 + 10 * rnd(i + n, 333));
                if (age >= 1) continue;
                double y = 1.6 * rnd(i + n, 334) - 0.5, w = rnd(i + n, 335) * Math.PI * 2, v = x.size * 0.24 * (0.6 + 0.6 * rnd(i, 336));
                Vec3 go = new Vec3(Math.cos(w), y, Math.sin(w)).normalize().scale(v), a = thrown(x.place, go, d, 0.07, 0.12), e = thrown(x.place, go, Math.max(0, d - 2.4F), 0.07, 0.12);
                if (a.y > 0) streak(f, a, e, eye, 0.24 * (1 - age), x.of[1], (1 - age) * full, 0, true);
            }
        }
    }

    /** The downbeat, and his name: the light straight up out of him, the sand, the paper, the two that go round him. */
    private static void erupt(Frame f, float c, Vec3 heart, Vec3 eye) {
        int last = GodScene.when("serenade.last"), horns = GodScene.when("ascend.horns"), round = GodScene.when("ascend.round"), fist = GodScene.when("ascend.fist"), down = GodScene.when("ascend.down"), word = GodScene.when("ascend.word");
        if (c < last) return;
        Vec3 to = heart.subtract(eye).multiply(1, 0, 1).normalize(), foot = new Vec3(0, 0, 0).add(to.scale(1.4));
        for (int j = 0; j < 2; j++) {
            float d = c - (j == 0 ? last : word), full = j == 0 ? quenched(last, c) : 1;
            if (d < 0 || d > 170 || full <= 0) continue;
            // straight up
            double wide = (1.6 + 4.6 * Math.exp(-d / 12)) * Math.min(1, (d + 1) / 3);
            float a = full * (0.2F + 0.5F * (float) Math.exp(-d / 22)) * (1 - GodScene.ramp(d, j == 0 ? 120 : 44, j == 0 ? 165 : 70)) * (0.9F + 0.1F * Mth.sin(d * 1.7F));
            Vec3 neck = foot.add(0, 6.5, 0), sky = foot.add(0, 72, 0);
            for (float[] c3 : new float[][]{{2.6F, 0.09F, 0}, {2.1F, 0.12F, 0}, {1.65F, 0.18F, 0}, {1.2F, 0.3F, 1}, {0.8F, 0.4F, 1}, {0.42F, 0.8F, 2}}) {
                float[] rgb = c3[2] == 0 ? EMBER : c3[2] == 1 ? GOLD : PALE;
                streak(f, foot, neck, eye, wide * c3[0], rgb, 0.12F * a, c3[1] * a, true);
                streak(f, neck, sky, eye, wide * c3[0], rgb, c3[1] * a, 0.08F * a, true);
            }
            if (d < 8) glow(f, heart.add(to.scale(1.2)), 6 + d, PALE, 0.75F * (1 - d / 8));
            for (int i = 0; i < 4; i++) { float k = (d - i * 5) / 24; if (k > 0 && k < 1) hoop(f, new Vec3(0, 0.07 + 0.03 * i, 0), 34 * (1 - (1 - k) * (1 - k)), 3.4, i % 2 == 0 ? PALE : EMBER, 0.8F * (1 - k)); }
            // a wall of the sand
            for (int i = 0; i < 130 && d < 46; i++) {
                double w = rnd(i, 340) * Math.PI * 2, v = 0.6 + 1.1 * rnd(i, 341);
                Vec3 p = thrown(new Vec3(Math.cos(w) * 1.4, 0.1, Math.sin(w) * 1.4), new Vec3(Math.cos(w) * v, 0.25 + 0.65 * rnd(i, 342), Math.sin(w) * v), d, 0.07, 0.2);
                if (p.y > 0 && clear(p, heart, eye) > 0.6F) puff(f, p, (0.12 + 0.2 * rnd(i, 343)) * (1 - d / 46), i % 3 == 0 ? new float[]{0.62F, 0.48F, 0.28F} : new float[]{0.88F, 0.74F, 0.46F}, eye, i);
            }
            // out of the light, all ways
            for (int i = 0; i < 60 && d < 40; i++) {
                float span = 8 + 5 * rnd(i, 344), q = ((d + rnd(i, 345) * span) % span) / span;
                double y = 1.5 * rnd(i, 346) - 0.3, w = rnd(i, 347) * Math.PI * 2;
                Vec3 way = new Vec3(Math.cos(w), y, Math.sin(w)).normalize();
                if (-(way.x * to.x + way.z * to.z) > 0.5) continue;
                streak(f, heart.add(way.scale(2 + 12 * q)), heart.add(way.scale(12 * q - 0.6 + 2)), eye, 0.14, i % 3 == 0 ? WHITE : GOLD, 0.9F * (1 - q) * (1 - d / 40), 0, true);
            }
        }
        // paper, out of every gun they have
        int[] guns = {last + 2, horns, round, word + 1, word + 16};
        for (int g = 0; g < guns.length; g++) if (c >= guns[g]) for (int i = 0; i < 20; i++) for (int j = 0; j < 15; j++) AuraFx.gun(f, c - guns[g] - i % 4, 500000 + g * 20000 + i * 100 + j, i * 18 + 6 * rnd(i, 348));
        // embers on the air
        float hot = GodScene.ramp(c, last + 6, last + 30) * (1 - 0.7F * GodScene.ramp(c, GodScene.when("verdict.line"), GodScene.when("toss.end")));
        for (int i = 0; i < 110; i++) {
            float span = 60 + 50 * rnd(i, 350), k = (c + rnd(i, 351) * span) % span / span;
            double w = rnd(i, 352) * Math.PI * 2 + k * 0.6, r = 2.5 + 17 * rnd(i, 353);
            glow(f, new Vec3(Math.cos(w) * r, 13 * k, Math.sin(w) * r), 0.09, rnd(i, 354) > 0.5F ? EMBER : GOLD, 0.9F * hot * Mth.sin(k * Mth.PI) * (0.6F + 0.4F * Mth.sin(c * 0.5F + i)));
        }
        // two of them, nose to tail, up round him; and his fist shuts
        if (c > round - 14 && c < fist + 7) for (int j = 0; j < 2; j++) dragon(f, c - round + 14, j * Math.PI, eye, quenched(last, c), heart);
        // he comes down
        float d = c - down;
        if (d >= 0 && d < 24) {
            hoop(f, new Vec3(0, 0.07, 0), 9 * (1 - Math.pow(1 - d / 24, 2)), 1.6, GOLD, 0.6F * (1 - d / 24));
            for (int i = 0; i < 36; i++) { double w = i * 0.1745, v = 0.22 + 0.2 * rnd(i, 360); Vec3 p = thrown(new Vec3(Math.cos(w) * 0.8, 0.08, Math.sin(w) * 0.8), new Vec3(Math.cos(w) * v, 0.1 + 0.16 * rnd(i, 361), Math.sin(w) * v), d, 0.08, 0.12); if (p.y > 0 && clear(p, heart, eye) > 0.6F) puff(f, p, 0.13 * (1 - d / 24), new float[]{0.86F, 0.72F, 0.46F}, eye, i); }
        }
    }

    /** One of the two: a long one, all fire, its head up. */
    private static void dragon(Frame f, float d, double from, Vec3 eye, float full, Vec3 heart) {
        if (full <= 0) return;
        for (int i = 0; i < 74; i++) {
            double k = d * 0.021 - i * 0.0125;
            if (k < 0) break;
            double w = from + k * Math.PI * 3.6, r = 6.4 - 2.0 * Math.min(1, k / 1.3) + 0.35 * Math.sin(k * 21), y = 0.5 + 7.6 * Math.min(1.25, k) + 0.4 * Math.sin(k * 16);
            Vec3 p = new Vec3(Math.cos(w) * r, y, Math.sin(w) * r);
            if (clear(p, heart, eye) < 0.5F) continue;          // (behind him and at his sides: never over him)
            double fat = i < 5 ? 0.62 + 0.11 * i : 1.05 * (1 - i / 74.0) + 0.12;
            float age = Math.min(0.92F, i / 80F + 0.18F * rnd(i + (int) d, 370));
            puff(f, p.add((rnd(i, 371) - 0.5) * 0.5, (rnd(i, 372) - 0.5) * 0.5, (rnd(i, 373) - 0.5) * 0.5), fat * full, of(FLAME, age), eye, i);
            if (i % 5 == 0) glow(f, p, 1.9, EMBER, 0.34F * full * (1 - i / 90F));
            if (i == 0) glow(f, p, 1.3, PALE, 0.8F * full);
        }
    }

    // ------------------------------------------------------------------ his car

    private static void car(Frame f, BossState s, float t, Vec3 eye) {
        GodScene.Car c = GodScene.car(s, t);
        if (c == null) return;
        if (s == BossState.P3_CRUSH) { made(f, t, c, eye); return; }
        int burn = GodScene.at("showcar.burn"), go = GodScene.at("showcar.launch"), stop = GodScene.at("showcar.stop"), glow = GodScene.at("showcar.glow");
        // down: the sand leaves, and it is purple
        if (t < 40) {
            for (int i = 0; i < 4; i++) { float k = (t - i * 4) / 22; if (k > 0 && k < 1) hoop(f, new Vec3(0, 0.07 + 0.03 * i, -6.4), 22 * (1 - (1 - k) * (1 - k)), 2.8, i % 2 == 0 ? LILAC : VIOLET, 0.8F * (1 - k)); }
            for (int i = 0; i < 90; i++) {
                double w = rnd(i, 380) * Math.PI * 2, v = 0.4 + 0.8 * rnd(i, 381);
                Vec3 p = thrown(new Vec3(Math.cos(w) * 2, 0.1, -6.4 + Math.sin(w) * 1.4), new Vec3(Math.cos(w) * v, 0.25 + 0.7 * rnd(i, 382), Math.sin(w) * v), t, 0.07, 0.2);
                if (p.y > 0 && p.z < 0.5) puff(f, p, (0.14 + 0.2 * rnd(i, 383)) * (1 - t / 40), i % 2 == 0 ? new float[]{0.88F, 0.74F, 0.46F} : new float[]{0.55F, 0.42F, 0.40F}, eye, i);
            }
        }
        lamps(f, c, 1, eye);
        // rubber
        Vec3[] was = null;
        for (float q = go; q <= Math.min(t, stop); q += 1) {
            Vec3[] w = back(GodScene.car(s, q));
            if (was != null) for (int i = 0; i < 2; i++) {
                Vec3 side = w[i].subtract(was[i]).cross(new Vec3(0, 1, 0)).normalize().scale(0.15);
                Vec3 m = was[i].add(w[i]).scale(0.5), half = w[i].subtract(was[i]).scale(0.5);
                sheet(f, m.x, 0.03, m.z, half, side, new float[]{0.13F, 0.09F, 0.13F}, 1);
                // and it is alight, and stays alight till he has said it
                int n = (int) q * 2 + i;
                float age = t - q, out = 1 - GodScene.ramp(t, glow + 6, glow + 44);
                double high = (0.55 + 1.5 * Math.exp(-age / 11)) * Math.min(1, age / 2) * (0.72 + 0.28 * Math.sin(t * 0.9 + n * 1.7)) * out;
                Vec3 p = m.add(0.18 * Math.sin(n * 3.1), 0, 0.18 * Math.cos(n * 2.3));
                sheet(f, m.x, 0.035, m.z, half, side.scale(3.2), PURPLE[3], out > 0.05 ? 1 : 0);
                sheet(f, m.x, 0.045, m.z, half, side.scale(1.5), PURPLE[2], out > 0.05 ? 1.1F : 0);
                if (high > 0.05 && p.distanceTo(eye) > 2.4) {
                    for (int j = 0; j < 4; j++) {
                        float k = (t / (7 + 4 * rnd(n * 5 + j, 394)) + rnd(n * 5 + j, 395)) % 1;
                        puff(f, p.add((rnd(n * 5 + j, 396) - 0.5) * 0.4, 0.08 + high * 1.25 * k, (rnd(n * 5 + j, 397) - 0.5) * 0.4), (0.17 + 0.09 * Math.min(1.6, high)) * (1 - 0.75 * k), of(PURPLE, 0.12F + 0.68F * k), eye, n + j);
                    }
                    if (n % 4 == 0) glow(f, p.add(0, 0.3, 0), 1.0 + high, VIOLET, 0.24F * out);
                }
            }
            was = w;
        }
        // tyre smoke
        for (int i = 0; i < 4 * (stop + 6 - burn); i++) {
            float born = burn + i * 0.25F, span = 20 + 12 * rnd(i, 390), age = (t - born) / span;
            if (age < 0 || age >= 1) continue;
            Vec3 w = back(GodScene.car(s, born))[i % 2], out = w.multiply(1, 0, 1).normalize();
            if (born < go) out = new Vec3(1, 0, 0.3 * (rnd(i, 391) - 0.5));
            Vec3 p = w.add(out.x * 2.6 * age + 0.5 * (rnd(i, 392) - 0.5), 0.25 + 1.9 * age, out.z * 2.6 * age + 0.5 * (rnd(i, 393) - 0.5));
            puff(f, p, (0.34 + 0.85 * Math.sqrt(age)) * (1 - age * age * age), of(SMOKE, age), eye, i, 0.035F);
        }
        // out of the back of it
        double y = Math.toRadians(c.yaw());
        Vec3 tail = c.foot().add(Math.sin(y) * 2.35, 0.32, -Math.cos(y) * 2.35), out = new Vec3(Math.sin(y), 0.08, -Math.cos(y));
        for (float at : new float[]{burn, burn + 7, burn + 13, go, go + 6, go + 15, go + 31, go + 47, go + 62, go + 77, stop - 3, stop + 4, stop + 9}) {
            float d = t - at;
            if (d < 0 || d > 7) continue;
            for (int i = 0; i < 8; i++) puff(f, tail.add(out.scale(0.25 * i * Math.min(1, (d + 1) / 2))), (0.34 - 0.03 * i) * (1 - d / 7), of(PURPLE, i / 9F + d / 18), eye, i);
            glow(f, tail.add(out.scale(0.5)), 1.3, LILAC, 0.75F * (1 - d / 7));
        }
        // its purple: under it, and out over the sand to the walls
        float g = t - glow;
        if (g >= 0) {
            float[] lit = new float[8];
            for (int i = 0; i < 8; i++) lit[i] = GodScene.ramp(g, i * 2, i * 2 + 2) * (0.2F + 0.55F * (float) Math.exp(-(g - i * 2) / 16)) * (1 - 0.6F * GodScene.ramp(g, 40, 70));
            sun(f, new Vec3(GodScene.STOP.x, 0.05, GodScene.STOP.z), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1.35, lit, g * 0.008, VIOLET, LILAC);
            for (int i = 0; i < 3; i++) { float k = (g - i * 6) / 24; if (k > 0 && k < 1) hoop(f, new Vec3(GodScene.STOP.x, 0.09, GodScene.STOP.z), 1.5 + 28 * (1 - (1 - k) * (1 - k)), 3, i == 1 ? LILAC : VIOLET, 0.75F * (1 - k)); }
        }
    }

    /** Where its back wheels touch. */
    private static Vec3[] back(GodScene.Car c) {
        double y = Math.toRadians(c.yaw());
        Vec3 m = c.foot().add(Math.sin(y) * 1.35, 0, -Math.cos(y) * 1.35), side = new Vec3(Math.cos(y), 0, Math.sin(y)).scale(0.76);
        return new Vec3[]{new Vec3(m.x + side.x, 0, m.z + side.z), new Vec3(m.x - side.x, 0, m.z - side.z)};
    }

    /** Its lamps, and what is in front of them. */
    private static void lamps(Frame f, GodScene.Car c, float a, Vec3 eye) {
        if (a <= 0) return;
        org.joml.Matrix4f m = new org.joml.Matrix4f().rotateY((float) Math.toRadians(-c.yaw())).rotateX((float) Math.toRadians(c.pitch())).rotateZ((float) Math.toRadians(c.roll()));
        for (int i = -1; i <= 1; i += 2) {
            org.joml.Vector3f o = m.transformPosition(new org.joml.Vector3f(0.62F * i, -0.18F, 2.28F)), w = m.transformDirection(new org.joml.Vector3f(0.03F * i, -0.05F, 1));
            Vec3 p = c.mid().add(o.x, o.y, o.z), way = new Vec3(w.x, w.y, w.z), side = way.cross(eye.subtract(p)).normalize(), end = p.add(way.scale(11));
            plate(f, p.add(side.scale(0.1)), p.subtract(side.scale(0.1)), end.subtract(side.scale(1.5)), end.add(side.scale(1.5)), LILAC, 0.075F * a, 0);
            plate(f, p.add(side.scale(0.05)), p.subtract(side.scale(0.05)), end.subtract(side.scale(0.6)), end.add(side.scale(0.6)), WHITE, 0.06F * a, 0);
            // straight down them: they fill the picture
            float on = (float) Mth.clamp((way.dot(eye.subtract(p).normalize()) - 0.55) / 0.42, 0, 1);
            Vec3 q = p.add(eye.subtract(p).normalize().scale(0.45));           // (clear of the glass, or half of it is inside the car)
            glow(f, q, 0.24 + 0.55 * on, WHITE, a * (0.5F + 0.5F * on));
            glow(f, q, 0.5 + 1.5 * on, LILAC, 0.36F * a * (0.3F + on));
        }
    }

    /** Between his fingers; up; what the sky does; and down. */
    private static void made(Frame f, float t, GodScene.Car c, Vec3 eye) {
        int fist = GodScene.at("crush.fist"), flick = GodScene.at("crush.flick"), hang = GodScene.at("crush.hang"), open = GodScene.at("crush.open"), lamps = GodScene.at("crush.lamps"), drop = GodScene.at("crush.drop");
        if (t < fist) return;
        Vec3 m = c.mid();
        if (t < flick) {
            // his hand is shut, and it is coming out anyway
            float k = GodScene.ramp(t, fist, flick - 4);
            glow(f, m, 0.5 + 0.7 * k, VIOLET, 0.42F * k);
            glow(f, m, 0.2 + 0.2 * k, LILAC, 0.5F * k * (0.8F + 0.2F * Mth.sin(t * 2.7F)));
            for (int i = 0; i < 22; i++) {
                double w = i * 2.39996 + Math.floor(t / 3) * 0.7, y = 1.7 * rnd(i, 400) - 0.7, far = (0.4 + 1.9 * k * rnd(i + (int) (t / 3), 401));
                Vec3 way = new Vec3(Math.cos(w), y, Math.sin(w)).normalize();
                if (rnd(i, 402) < k) streak(f, m.add(way.scale(0.3)), m.add(way.scale(far)), eye, 0.055, i % 5 == 0 ? LILAC : VIOLET, 0.8F, 0, true);
            }
            for (int i = 0; i < 3; i++) if ((int) t / 2 % 3 == i) bolt(f, m, m.add(new Vec3(Math.cos(i * 2.1 + t), 0.6 + 0.5 * Math.sin(t), Math.sin(i * 2.1 + t)).scale(0.8 + 1.1 * k)), eye, 0.035, 0.8F * k, i + (int) t);
            for (int j = 0; j < 2; j++) { double d = 1 - (t * 0.07 + j * 0.5) % 1; hoop(f, new Vec3(0, 0.06, 0.4), 1 + 9 * d, 0.8, VIOLET, 0.45F * k * (float) (1 - d)); }
            return;
        }
        if (t < hang + 4) {
            Vec3 was = null;
            for (int i = 0; i < 12; i++) {
                Vec3 p = GodScene.car(BossState.P3_CRUSH, Math.max(flick, t - i)).mid();
                if (was != null) streak(f, was, p, eye, 0.9 * (1 - i / 12.0), i % 2 == 0 ? VIOLET : LILAC, 0.85F * (1 - i / 12F), 0.85F * (1 - (i + 1) / 12F), true);
                was = p;
            }
            glow(f, m, 1.7, LILAC, 0.8F);
            float d = t - flick;
            if (d < 14) hoop(f, new Vec3(-1.1, 0.07, 1.6), 8 * (1 - Math.pow(1 - d / 14, 2)), 1.4, VIOLET, 0.7F * (1 - d / 14));
        }
        // a sun of it behind it, facing whoever is looking
        float up = GodScene.ramp(t, hang - 2, hang + 10) * (1 - GodScene.ramp(t, drop, drop + 5));
        Vec3 to = m.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), high = right.cross(to), behind = GodScene.TOP.add(to.scale(3.2));
        float[] lit = new float[8];
        int bolts = 0;
        for (int i = 1; i <= 4; i++) {
            float d = t - GodScene.at("crush.bolt" + i);
            if (d < 0) break;
            bolts = i;
            lit[2 * i - 2] = lit[2 * i - 1] = up * (0.2F + 0.65F * (float) Math.exp(-d / 9));
            // out of the sky, and from all round; and the bowl is white with it
            if (d < 9) {
                float a = d < 2 ? 1 : d < 3.4F ? 0.3F : Math.max(0, 1 - (d - 3.4F) / 5.6F);
                double w = i * 1.9;
                bolt(f, m.add(Math.cos(w) * 9, 34, -6 + Math.sin(w) * 6), m, eye, 0.55, a, i * 7 + (d < 3 ? 0 : 1));
                for (int j = 0; j < 4; j++) bolt(f, wall(j * 90 + i * 33, 6, 22), m, eye, 0.26, 0.8F * a, i * 31 + j + (d < 3 ? 0 : 5));
                glow(f, m, 7 + d, i == 4 ? WHITE : LILAC, 0.62F * a);
            }
        }
        if (up > 0) sun(f, behind, right, high, 0.42, lit, t * 0.02, VIOLET, LILAC);
        // everything it is going to need, on its way in
        for (int i = 0; i < 88; i++) {
            float at = GodScene.at("crush.bolt" + (1 + i % 4)) + 1, d = at - t;
            if (d < 0 || d > 20 || t < hang) continue;
            double y = 1 - 2 * (i + 0.5) / 88, r = Math.sqrt(1 - y * y), w = i * 2.39996 + d * 0.09, far = 0.6 + 0.026 * d * d;
            Vec3 p = m.add(Math.cos(w) * r * far, y * far * 0.8, Math.sin(w) * r * far);
            double a = i + t * 0.3;
            sheet(f, p.x, p.y, p.z, new Vec3(Math.cos(a), 0.5 * Math.sin(a), Math.sin(a)).scale(0.34), new Vec3(-Math.sin(a) * 0.4, Math.cos(a * 0.7), 0.4).scale(0.17), i % 3 == 0 ? PURPLE[2] : i % 3 == 1 ? new float[]{0.16F, 0.14F, 0.2F} : new float[]{0.34F, 0.32F, 0.40F}, 1);
            if (i % 3 == 0) streak(f, p, p.add(p.subtract(m).scale(0.25)), eye, 0.08, VIOLET, 0.8F, 0, true);
        }
        float wrap = t < open ? GodScene.ramp(t, hang, hang + 8) : 1 - GodScene.ramp(t, open, open + 10);
        glow(f, m, 2.6 + 0.5 * bolts, VIOLET, 0.5F * wrap);
        float d = t - open;
        if (d >= 0 && d < 26) {
            float k = d / 26, a = 1 - k;
            for (int j = 0; j < 2; j++) for (int i = 0; i < 40; i++) {
                double p = i * Math.PI / 20, q = p + Math.PI / 20, r = (20 - 7 * j) * (1 - (1 - k) * (1 - k)), in = Math.max(0, r - 2.2);
                plate(f, on(m, right, high, r, p), on(m, right, high, r, q), on(m, right, high, in, q), on(m, right, high, in, p), j == 0 ? LILAC : VIOLET, 0.75F * a, 0);
            }
            if (d < 6) glow(f, m, 9, WHITE, 0.7F * (1 - d / 6));
            for (int i = 0; i < 48; i++) {
                double y = 1 - 2 * (i + 0.5) / 48, r = Math.sqrt(1 - y * y), w = i * 2.39996;
                Vec3 way = new Vec3(Math.cos(w) * r, y, Math.sin(w) * r);
                streak(f, m.add(way.scale(3 + 13 * k)), m.add(way.scale(1.5 + 11 * k)), eye, 0.2 * a, i % 3 == 0 ? WHITE : VIOLET, a, 0, true);
            }
        }
        if (t >= lamps) lamps(f, c, (t - lamps < 6 && ((int) (t - lamps) == 1 || (int) (t - lamps) == 3) ? 0.15F : 1), eye);
        // and down, on fire
        if (t >= drop) for (int i = 0; i < 46; i++) {
            float q = i * 0.17F;
            Vec3 p = GodScene.car(BossState.P3_CRUSH, Math.max(drop, t - q)).mid().add((rnd(i, 410) - 0.5) * 1.8, 0.5 + 0.09 * i + (rnd(i, 411) - 0.5), (rnd(i, 412) - 0.5) * 1.8);
            puff(f, p, 0.85 * (1 - i / 50.0), of(PURPLE, 0.15F + i / 60F), eye, i);
            if (i % 6 == 0) glow(f, p, 1.8, VIOLET, 0.4F);
        }
    }

    /** From here to there, and not straight. */
    private static void bolt(Frame f, Vec3 a, Vec3 b, Vec3 eye, double wide, float lit, int seed) {
        if (lit <= 0.02F) return;
        int n = 9;
        double jag = a.distanceTo(b) * 0.055;
        Vec3 was = a;
        for (int i = 1; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n);
            if (i < n) p = p.add((rnd(i + seed * 13, 420) - 0.5) * 2 * jag, (rnd(i + seed * 13, 421) - 0.5) * jag, (rnd(i + seed * 13, 422) - 0.5) * 2 * jag);
            streak(f, was, p, eye, wide * 4, VIOLET, 0.4F * lit, 0.4F * lit, true);
            streak(f, was, p, eye, wide, WHITE, lit, lit, true);
            if (i % 3 == 0 && i < n) streak(f, p, p.add((rnd(i + seed, 423) - 0.5) * 6 * jag, -2.2 * jag, (rnd(i + seed, 424) - 0.5) * 6 * jag), eye, wide * 0.5, LILAC, 0.8F * lit, 0, true);
            was = p;
        }
    }
}
