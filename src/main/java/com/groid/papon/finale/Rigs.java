package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Placed;
import com.groid.papon.finale.Puppet.Turn;
import com.groid.papon.finale.Rope.Act;
import com.groid.papon.finale.Rope.Who;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The bosses who act (2026-12-22, the user's notes 3, 7, 14, 15, 19), limb by limb on their own mods' rigs ({@link Body}): Orion the Possessed Paladin and the Hadean Enforcer
 * ({@link #man}), the Hydra with its three heads, the Naga, Azazel's Chariot, and the arm wrestle ({@link Bout}). What each does is the name and start of its {@link Act}
 * (Room's {@code new S(from, at, yaw, "talk")}), eased from what it did before unless it changed place; where it is, Room's. Pure functions of time.
 */
public final class Rigs {
    private Rigs() {}

    // ------------------------------------------------------------------ curves

    static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    /** 0 before {@code a}, 1 from {@code b}. */
    static double ramp(double t, double a, double b) { return smooth((t - a) / Math.max(1e-3, b - a)); }

    static double window(double t, double a, double b, double c, double d) { return Math.min(ramp(t, a, b), 1 - ramp(t, c, d)); }

    /** To 1 from {@code a} to {@code b}, a little past it and back. */
    static double settle(double t, double a, double b) {
        double u = (t - a) / Math.max(1e-3, b - a);
        return u <= 0 ? 0 : 1 - Math.exp(-4 * u) * (Math.cos(4.2 * u) + 0.95 * Math.sin(4.2 * u));
    }

    private static double hash(int seed, int n) {
        long h = seed * 0x9E3779B97F4A7C15L + n * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Somewhere in -1..1, held for about {@code len} ticks, then on to somewhere else in {@code move}: how a creature looks about. */
    static double glance(int seed, double t, double len, double move) {
        double u = t / len + hash(seed, 0) * 7;
        int n = Mth.floor(u);
        double in = (u - n) * len, late = hash(seed + 5, n) * Math.max(0, len - move) * 0.5, a = hash(seed, n - 1) * 2 - 1, b = hash(seed, n) * 2 - 1;
        return Mth.lerp(ramp(in, late, late + move), a, b);
    }

    /** 1 for the moment of a blink, every {@code len} ticks or so. */
    static double blink(int seed, double t, double len) {
        double u = t / len + hash(seed, 3) * 5;
        int n = Mth.floor(u);
        double in = (u - n) * len - 4 - hash(seed, n) * (len - 12);
        return in < 0 || in > 6 ? 0 : Math.min(1, Math.min(in / 1.5, (6 - in) / 2.5));
    }

    /** What hangs follows late and swings past: {@code f} as it was over the last second, on a spring of {@code hz}. */
    private static double late(Function<Float, Double> f, float t, double hz) {
        double sum = 0, all = 0;
        for (int j = 0; j < 14; j++) {
            double s = j * 1.5 / 20, h = Math.exp(-4.5 * hz * s) * Math.sin(2 * Math.PI * hz * s + 0.25);
            sum += h * f.apply((float) (t - j * 1.5)); all += h;
        }
        return sum / all;
    }

    /** How much one of the cast is saying at a time, by their lines (Ofrenda.SAID): nods and jaws. */
    static double speaks(String who, float t) {
        double k = 0;
        for (Ofrenda.Said l : Ofrenda.SAID) if (l.who().equals(who)) k += talk(t, l.at(), l.ticks());
        return k;
    }

    static double talk(float t, double at, double len) {
        if (t < at || t >= at + len) return 0;
        double u = (t - at) / len;
        return Math.max(0, Math.sin((t - at) * 0.95) * 0.7 + Math.sin((t - at) * 0.53 + 1) * 0.5) * Math.min(1, Math.min(u * 12, (1 - u) * 8));
    }

    // ------------------------------------------------------------------ what one is doing, and was

    private static final float BLEND = 9;

    /** One thing one does: its name, how long already, how much of it. */
    private record Doing(String does, double ticks, double k) {}

    private static List<Doing> doing(Who w, float t) {
        Act a = w.act(t);
        double in = t - a.since();
        float since = a.since();
        // along a path (Room.along) every moment says it has just begun: since when it really is
        if (in < 0.01 || since <= 0) for (int j = 1; j <= BLEND; j++) { if (!w.act(t - j).anim().equals(a.anim())) { since = t - j + 1; in = j - 1; break; } if (j == (int) BLEND) { since = -1; in = 200; } }
        if (in >= 0 && in < BLEND && since > 0) {
            Act b = w.act(since - 0.05F);
            if (b.anim().equals(a.anim())) b = w.act(since - 1);
            if (b.shown() && !b.anim().equals(a.anim()) && b.at().distanceTo(w.act(since).at()) < 1.2) {
                double k = smooth(in / BLEND), was = t - b.since() < 0.01 || b.since() >= since - 1.01 ? 200 + in : t - b.since();
                return List.of(new Doing(b.anim(), was, 1 - k), new Doing(a.anim(), in, k));
            }
        }
        return List.of(new Doing(a.anim(), Math.max(0, in), 1));
    }

    private static final Map<String, float[]> WALKED = new HashMap<>();
    private static final int WSTEP = 4;

    /** How far somebody has walked by then, blocks: what their legs go by (a jump across a cut is no walk). */
    private static double walked(Who w, float t) {
        float[] d;
        synchronized (WALKED) {
            d = WALKED.computeIfAbsent(w.name(), n -> {
                float[] x = new float[(Ofrenda.END - Ofrenda.SHUT) / WSTEP + 3];
                Vec3 was = w.act(Ofrenda.SHUT).at();
                for (int i = 1; i < x.length; i++) {
                    Vec3 now = w.act(Ofrenda.SHUT + i * WSTEP).at();
                    double v = Math.hypot(now.x - was.x, now.z - was.z);
                    x[i] = x[i - 1] + (v > 2 ? 0 : (float) v);
                    was = now;
                }
                return x;
            });
        }
        double u = Mth.clamp((t - Ofrenda.SHUT) / WSTEP, 0, d.length - 1.001);
        int i = (int) u;
        return Mth.lerp(u - i, d[i], d[i + 1]);
    }

    // ------------------------------------------------------------------ men in armour

    /** A rig with two arms and two legs: its bones, where a hand and a sole are in the lower ones, how big its own mod draws it (times Room's scale for him), and how high the seats it gets are
     *  (a chair, a bar stool: blocks off the floor). */
    private record Man(String rig, float native_, String chest, String head, String[] arm, String[] fore, Vector3f palm, String[] leg, String[] shin, float seat, float stool) {
        float k(Who w) { return native_ * w.scale(); }
    }

    /** The seat of finale/chair and the top of finale/stool and finale/table, at their scale 1, blocks. */
    private static final float CHAIR = 9.4F / 16, STOOL = 8.75F / 16;

    private static final Man ORION = new Man("paladin", 1.61F, "lowerbody", "head", new String[]{"rightArm", "leftArm"}, new String[]{"lowerarm2", "lowerarm"}, new Vector3f(0, 7.4F, 0), new String[]{"rightLeg", "leftLeg"}, new String[]{"middleright", "middle"}, 1.4F * CHAIR, STOOL),
            ENFORCER = new Man("enforcer", 1.25F, "body", "head", new String[]{"right_arm", "left_arm"}, new String[]{"right_fore", "left_fore"}, new Vector3f(0, 5.6F, 0), new String[]{"right_leg", "left_leg"}, new String[]{"right_shin", "left_shin"}, 1.15F * CHAIR, STOOL);

    /** What a pose is made of, so that two of them can be mixed: his hips down, ahead, aside (pixels; DOWN also by SIT: how much he is on his chair); his chest's and head's turns (degrees);
     *  his shoulders up; each hand from its shoulder, in arm's lengths: out to its side, down, ahead, and how far out the elbow is; each foot from where he stands, pixels: out, up, ahead; his wings. */
    private static final int DOWN = 0, AHEAD = 1, ASIDE = 2, SIT = 3, PITCH = 4, YAW = 5, ROLL = 6, HP = 7, HY = 8, HR = 9, UPR = 10, UPL = 11, RO = 12, RD = 13, RA = 14, RE = 15, LO = 16, LD = 17, LA = 18, LE = 19, FRO = 20, FRU = 21, FRA = 22, FLO = 23, FLU = 24, FLA = 25, WINGS = 26, KNEEL = 27, HIGH = 28, N = 29;

    private static void hand(double[] p, boolean right, double out, double down, double ahead, double elbow) { int i = right ? RO : LO; p[i] = out; p[i + 1] = down; p[i + 2] = ahead; p[i + 3] = elbow; }

    private static void feet(double[] p, double ro, double ra, double lo, double la) { p[FRO] = ro; p[FRA] = ra; p[FLO] = lo; p[FLA] = la; }

    /** Something he does, {@code u} ticks in. */
    private static double[] stance(Who w, Man m, String does, double u, float t) {
        double[] p = new double[N];
        boolean orion = m == ORION;
        int seed = orion ? 11 : 23;
        double breath = Math.sin(t * 0.075 + seed), slow = Math.sin(t * 0.026 + seed), says = speaks(w.name(), t);
        // at rest: his weight on one leg and then the other, never quite still, looking about
        double lean = Math.tanh(2.2 * slow);
        p[ASIDE] = 0.9 * lean; p[ROLL] = -1.8 * lean; p[PITCH] = 1.5 + 1.1 * breath; p[YAW] = 3 * Math.sin(t * 0.017 + 1);
        p[HY] = 16 * glance(seed, t, 58, 9); p[HP] = 3 + 5 * glance(seed + 1, t, 74, 11) + 5 * says; p[HR] = 3 * lean + 3 * says;
        p[UPR] = p[UPL] = 0.25 * breath;
        hand(p, true, 0.2, 0.9, 0.16 + 0.03 * breath, 0.35);
        hand(p, false, 0.2, 0.92, 0.1 - 0.03 * breath, 0.35);
        feet(p, 0.9, 0.2, 0.9, 0.9);
        Act me = w.act(t);
        double aside = facing(w, t)[1];
        if (Math.abs(aside) > 0.5 || me.headPitch() != 0) { p[HY] = 0.25 * p[HY] - aside; p[HP] = 0.4 * p[HP] + me.headPitch(); p[YAW] -= 0.18 * aside; }
        switch (does) {
            case "walk" -> {
                // a foot down is still on the floor under him as he goes over it: 0.62 of a stride down, the rest in the air
                double v = pace(w, t) * 16 / m.k(w), stride = 15, d = (t >= Ofrenda.LENS ? 0.5 : 1) * walked(w, t) * 16 / m.k(w) / stride, go = Math.min(1, v / 1.2);
                for (int i = 0; i < 2; i++) {
                    double c = d / 2 + i * 0.5, f = c - Math.floor(c), half = stride * 0.62;
                    double z = f < 0.62 ? Mth.lerp(f / 0.62, half, -half) : Mth.lerp(smooth((f - 0.62) / 0.38), -half, half);
                    p[i == 0 ? FRA : FLA] = z * go; p[i == 0 ? FRU : FLU] = f < 0.62 ? 0 : 3.2 * Math.sin(Math.PI * (f - 0.62) / 0.38) * go; p[i == 0 ? FRO : FLO] = 0.3;
                }
                double c = d * Math.PI;                       // both legs once: a turn
                p[DOWN] = (0.9 - 0.8 * Math.cos(2 * c)) * go; p[AHEAD] = 0.8; p[ASIDE] = -0.8 * Math.sin(c - 0.6) * go; p[PITCH] = 6; p[YAW] = 7 * Math.cos(c) * go; p[ROLL] = 2 * Math.sin(c) * go; p[HY] = -5 * Math.cos(c) * go; p[HP] = -2; p[HR] = 0;
                double s = Math.cos(c - 0.25) * go;
                hand(p, true, 0.2, 0.84 - 0.05 * s, 0.12 - 0.42 * s, 0.3);
                hand(p, false, 0.2, 0.84 + 0.05 * s, 0.12 + 0.42 * s, 0.3);
            }
            case "sit", "sittalk", "sitlisten", "sad", "sitpat" -> {
                // down onto it: a look back, the weight goes, and the chair takes it
                double down = ramp(u, 2, 13), hit = u > 11 ? Math.exp(-(u - 11) * 0.28) * Math.sin((u - 11) * 0.8) : 0;
                p[SIT] = down; p[DOWN] = 0.9 * hit; p[AHEAD] = 1.5 * down; p[ASIDE] = 0; p[ROLL] = 1.4 * slow; p[YAW] = 2.5 * slow;
                p[PITCH] = 20 * window(u, 0, 6, 9, 17) + 5 * ramp(u, 9, 17) + 1.2 * breath + 4 * hit;
                feet(p, 1.6, 6.5, 1.2, 9);
                hand(p, true, 0.05, 0.62, 0.6, 0.55);           // on his knees
                hand(p, false, 0.05, 0.62, 0.62, 0.55);
                if (does.equals("sittalk")) gesture(p, u, t);
                if (does.equals("sitlisten")) { p[PITCH] += 6; p[HR] = 9 + 2 * slow; p[HY] = 4 * slow; p[HP] = 2 + 6 * Math.max(0, Math.sin(u * 0.16)) * ramp(Math.sin(u * 0.045 + 1), 0.2, 0.6); }
                if (does.equals("sad") || does.equals("sitpat")) {
                    // his head in what happened to him, both arms on his knees; a sigh now and then goes through all of it
                    double k = ramp(u, 4, 24), sigh = Math.pow(Math.max(0, Math.sin(t * 0.045)), 6);
                    p[PITCH] = Mth.lerp(k, p[PITCH], 21 - 6 * sigh + breath); p[HP] = Mth.lerp(k, p[HP], 27 - 8 * sigh + 7 * says); p[HY] = 3 * slow; p[UPR] = p[UPL] = 1.1 * sigh;
                    hand(p, true, -0.12, 0.72, 0.5, 0.8); hand(p, false, -0.12, 0.72, 0.52, 0.8);
                    if (does.equals("sitpat")) {
                        // a hand over to whoever is beside him, and it does not know what to do there: three small pats, a pause
                        double r = ramp(u, 3, 14), c = u % 46, pat = c > 14 && c < 35 ? Math.max(0, Math.sin((c - 14) * Math.PI / 7)) : 0;
                        p[YAW] = Mth.lerp(r, p[YAW], 13); p[HY] = Mth.lerp(r, p[HY], 24); p[HP] = Mth.lerp(r, p[HP], 9); p[ROLL] = 4 * r;
                        hand(p, true, Mth.lerp(r, -0.12, 0.72), Mth.lerp(r, 0.72, 0.1 + 0.13 * pat), Mth.lerp(r, 0.5, 0.58), 0.6);
                    }
                }
            }
            case "stool" -> {
                // at a bar, on a high one: his feet off the floor, his arms on the counter; when it is moved along with him on it, he goes after it
                double go = late(x -> { Vec3 a = w.act(x - 1).at(), b = w.act(x + 1).at(); return Math.abs(b.x - a.x) + Math.abs(b.z - a.z) > 1 ? 0 : (b.x - a.x) * 0.5 * Math.cos(Math.toRadians(me.yaw())) + (b.z - a.z) * 0.5 * Math.sin(Math.toRadians(me.yaw())); }, t, 1.6);
                p[SIT] = 1; p[HIGH] = 1; p[ASIDE] = 0; p[PITCH] = 11 + breath; p[ROLL] = 1.2 * slow + 150 * go; p[HR] = 3 * slow - 90 * go;
                feet(p, 1.4, 5.2, 1.4, 5.8);
                p[FRU] = 5.2; p[FLU] = 5.6;
                hand(p, true, -0.05, 0.42, 0.72, 0.9); hand(p, false, -0.05, 0.42, 0.72, 0.9);
            }
            case "flinch" -> {
                // back from something swung over the front row, an arm up before his face; and down again when it has gone by
                double k = settle(u, 0, 7) * (1 - ramp(u, 26, 44));
                p[PITCH] = -17 * k + breath; p[HP] = 9 * k; p[HY] *= 1 - k; p[HR] = 8 * k; p[AHEAD] = -2.2 * k; p[DOWN] = 1.2 * k; p[UPR] = p[UPL] = 1.6 * k; feet(p, 1.4, 1.5 * k, 1.4, -5 * k);
                hand(p, true, Mth.lerp(k, 0.2, -0.3), Mth.lerp(k, 0.9, -0.4), Mth.lerp(k, 0.16, 0.6), 0.9); hand(p, false, Mth.lerp(k, 0.2, 0.5), Mth.lerp(k, 0.92, 0.35), Mth.lerp(k, 0.1, 0.45), 0.6);
            }
            case "talk" -> gesture(p, u, t);
            case "listen" -> {
                // in toward who speaks, hands together before him, head on one side; a slow nod when it lands
                double nod = Math.max(0, Math.sin(u * 0.15)) * ramp(Math.sin(u * 0.045 + 1), 0.2, 0.6);
                p[PITCH] = 7 + breath; p[YAW] = 1.5 * slow; p[HR] = 8 + 2 * slow; p[HY] = 4 * slow; p[HP] = 3 + 7 * nod;
                hand(p, true, -0.3, 0.72, 0.42, 0.7); hand(p, false, -0.34, 0.74, 0.44, 0.7);
            }
            case "moved" -> {
                // it goes in slowly: his head comes down, a breath, his hand to his heart; and up again, straighter than before
                double hear = ramp(u, 0, 12), heart = ramp(u, 9, 24), up = ramp(u, 34, 54), in = window(u, 26, 38, 42, 58);
                p[HP] = 24 * hear * (1 - 1.15 * up) + 2; p[HR] = 7 * hear - 3 * up; p[HY] = 3 * slow; p[PITCH] = 8 * hear - 9 * up - 3 * in + breath; p[YAW] = 0;
                p[UPR] = p[UPL] = 1.3 * in + 0.25 * breath;
                hand(p, true, Mth.lerp(heart, 0.2, -0.52), Mth.lerp(heart, 0.9, 0.42) - 0.03 * in, Mth.lerp(heart, 0.16, 0.5), Mth.lerp(heart, 0.35, 0.9));
            }
            case "raise", "drink" -> {
                // a cup: down first, then up past his face, and held there; his eyes go up after it
                double dip = window(u, 0, 5, 6, 12), lift = settle(u, 6, 17), look = ramp(u, 9, 18), d = does.equals("drink") ? window(u, 24, 32, 46, 56) : 0;
                p[PITCH] = 5 * dip - 6 * lift - 7 * d + breath; p[ROLL] = -4 * lift; p[YAW] = 4 * dip - 9 * lift; p[HP] = -13 * look - 16 * d; p[HY] = -10 * look * (1 - d); p[HR] = -3 * look;
                p[DOWN] = 1.0 * dip; p[UPR] = 1.8 * lift * (1 - d);
                double held = 0.02 * Math.sin(t * 0.19);
                hand(p, true, Mth.lerp(lift, 0.1, 0.22), Mth.lerp(lift, 0.62 + 0.1 * dip, -0.62 + held), Mth.lerp(lift, 0.45, 0.62), 0.5);
                if (d > 0) hand(p, true, Mth.lerp(d, p[RO], -0.4), Mth.lerp(d, p[RD], -0.22), Mth.lerp(d, p[RA], 0.62), Mth.lerp(d, 0.5, 1.1));
                hand(p, false, 0.02, 0.62, 0.08, 1.3);                                                                    // a fist on his hip
            }
            case "cheer" -> {
                // down into his knees, up with both fists, his wings out of him before he can help it; a second, smaller one; and he remembers himself
                double dip = window(u, 0, 5, 5, 9), one = settle(u, 5, 13), two = window(u, 26, 30, 30, 36), end = ramp(u, 60, 80), k = one * (1 - end), pump = window(u, 30, 34, 38, 46);
                p[DOWN] = 3.4 * dip + 2.2 * two; p[PITCH] = 9 * dip - 9 * k + 5 * two + breath; p[HP] = -20 * k + 8 * dip; p[HY] = 6 * slow; p[ROLL] = 3 * k * Math.sin(u * 0.21); p[YAW] = 0;
                p[UPR] = p[UPL] = 2 * k; p[WINGS] = settle(u, 7, 18) * (1 - end);
                double y = Mth.lerp(k, 0.8, -0.86) + 0.55 * two - 0.08 * pump;
                hand(p, true, Mth.lerp(k, 0.3, 0.3), y, Mth.lerp(k, 0.3, 0.16), 0.6);
                hand(p, false, Mth.lerp(k, 0.3, 0.36), y + 0.1 * Math.sin(u * 0.23), Mth.lerp(k, 0.3, 0.1), 0.6);
                feet(p, 2.2, 0, 2.2, 0.8);
            }
            case "bow" -> {
                double k = window(u, 3, 18, 34, 50);
                p[PITCH] = 2 - 4 * window(u, 0, 4, 5, 10) + 38 * k; p[HP] = 14 * k; p[HY] = 0; p[ROLL] = 0; p[YAW] = 4 * k; p[AHEAD] = -2.4 * k; p[DOWN] = 1.6 * k;
                feet(p, 0.8, 5.5 * k, 1.2, -1.5 * k);
                hand(p, true, Mth.lerp(k, 0.2, -0.5), Mth.lerp(k, 0.9, 0.55), Mth.lerp(k, 0.16, 0.5), Mth.lerp(k, 0.35, 0.9));
                hand(p, false, Mth.lerp(k, 0.2, 0.85), Mth.lerp(k, 0.92, 0.32), Mth.lerp(k, 0.1, -0.3), 0.3);
            }
            case "kneel", "kneelglad" -> {
                // on one knee before his king, a fist to his chest; and his face comes up
                double k = ramp(u, 0, 14), glad = does.equals("kneelglad") ? ramp(u, 4, 20) : 0;
                if (does.equals("kneelglad")) k = 1;
                p[KNEEL] = k; p[ASIDE] = 0; p[ROLL] = 0; p[YAW] = 0; p[PITCH] = 14 * k - 10 * glad + breath; p[HP] = 26 * k - 42 * glad + 4 * says; p[HY] = 0; p[HR] = 5 * glad;
                hand(p, true, Mth.lerp(k, 0.2, -0.5), Mth.lerp(k, 0.9, 0.42), Mth.lerp(k, 0.16, 0.5), Mth.lerp(k, 0.35, 0.9));
                hand(p, false, Mth.lerp(k, 0.2, -0.02), Mth.lerp(k, 0.92, 0.55), Mth.lerp(k, 0.1, 0.62), 0.5);
            }
            case "photo" -> {
                double in = settle(u, 0, 10);
                p[YAW] = 0; p[HY] = 0; p[ASIDE] = 0;
                if (orion) {
                    // the cover of his own album: a boot forward, a fist on his hip, the other at the ceiling, wings wide, chin up
                    p[PITCH] = -7 * in; p[ROLL] = -6 * in; p[YAW] = -8 * in; p[HP] = -12 * in; p[HR] = -5 * in; p[WINGS] = in; p[ASIDE] = 1.4 * in; p[UPR] = 1.6 * in;
                    hand(p, true, 0.42, Mth.lerp(in, 0.9, -0.86), 0.12, 0.6); hand(p, false, 0.04, 0.6, 0.06, 1.5); feet(p, 1.4, -1.5, 2.4, 5.5);
                } else {
                    // both arms up and in, flexing: the arm that lost shown off first
                    p[PITCH] = -6 * in; p[ROLL] = 7 * in; p[YAW] = 9 * in; p[HP] = 4 * in; p[HR] = 6 * in; p[ASIDE] = -1.6 * in; p[UPR] = p[UPL] = 1.4 * in; p[DOWN] = 1.2 * in;
                    hand(p, true, Mth.lerp(in, 0.2, 0.42), Mth.lerp(in, 0.9, -0.4), 0.18, 3.2); hand(p, false, Mth.lerp(in, 0.2, 0.42), Mth.lerp(in, 0.92, -0.36), 0.18, 3.2); feet(p, 3, 0.5, 3, 1.5);
                }
            }
            case "pat" -> {
                double r = ramp(u, 0, 10), c = u % 46, pat = c > 14 && c < 35 ? Math.max(0, Math.sin((c - 14) * Math.PI / 7)) : 0;
                p[HP] = 9 * r; p[YAW] = -8 * r; hand(p, true, 0.1, Mth.lerp(r, 0.9, 0.12 + 0.13 * pat), Mth.lerp(r, 0.16, 0.86), 0.5);
            }
            default -> {}
        }
        return p;
    }

    /** He talks with one hand, the other left out of it: up on the word, down after it, open to who he speaks to. */
    private static void gesture(double[] p, double u, float t) {
        double in = ramp(u, 0, 8), beat = Math.pow(Math.max(0, Math.sin(u * 0.29)), 2), small = Math.sin(u * 0.13 + 0.6);
        hand(p, true, Mth.lerp(in, p[RO], 0.04 + 0.1 * small), Mth.lerp(in, p[RD], 0.5 - 0.2 * beat), Mth.lerp(in, p[RA], 0.66 + 0.1 * beat), 0.6);
        p[PITCH] += in * (4 + 2.5 * beat); p[YAW] = in * (-6 + 4 * small); p[HY] = 5 * small * in; p[HP] = 3 + 6 * beat * in; p[HR] = 5 * small * in; p[UPR] += 0.5 * beat * in;
    }

    private static double[] stance(Who w, Man m, float t) {
        List<Doing> d = doing(w, t);
        if (d.size() == 1) return stance(w, m, d.get(0).does, d.get(0).ticks, t);
        double[] out = new double[N];
        for (Doing x : d) { double[] p = stance(w, m, x.does, x.ticks, t); for (int i = 0; i < N; i++) out[i] += x.k * p[i]; }
        return out;
    }

    /** Where a sole is on the lower leg, once a rig. */
    private static final Map<String, Vector3f[]> SOLES = new HashMap<>();

    private static synchronized Vector3f[] soles(Man m) {
        return SOLES.computeIfAbsent(m.rig, k -> {
            Body b = new Body(m.rig);
            Vector3f[] out = new Vector3f[2];
            for (int i = 0; i < 2; i++) {
                Vector3f hip = b.at(m.leg[i], 0, 0, 0), knee = b.at(m.shin[i], 0, 0, 0);
                out[i] = b.turned(m.shin[i]).transformInverse(new Vector3f(hip.x, 24, hip.z).sub(knee));
            }
            return out;
        });
    }

    /** His whole body in a pose. */
    private static Body man(Man m, double[] p, Who w, float t) {
        Body b = new Body(m.rig);
        Vector3f[] hips = {b.at(m.leg[0], 0, 0, 0), b.at(m.leg[1], 0, 0, 0)}, sole = soles(m);
        // sat, his hips are a thigh's thickness over the seat
        double seat = 24 - Mth.lerp(p[HIGH], m.seat, m.stool) * 16 / m.k(w) - 2.6 - hips[0].y, low = p[DOWN] + p[SIT] * seat + p[KNEEL] * 4.6;
        b.shift(p[ASIDE], low, -p[AHEAD]);
        if (m == ORION) b.act(n -> cloak(n, m, p, w, t)); else b.act(n -> plain(n, m, p, w, t));
        for (int i = 0; i < 2; i++) {
            double side = i == 0 ? -1 : 1;
            int f = i == 0 ? FRO : FLO, h = i == 0 ? RO : LO;
            // a kneeling one: his right knee on the floor, that foot behind him
            Vector3f foot = new Vector3f((float) (hips[i].x + side * p[f]), (float) (24 - p[f + 1]), (float) (hips[i].z - p[f + 2]));
            if (p[KNEEL] > 0) foot.lerp(new Vector3f(hips[i].x, i == 0 ? 23.2F : 24, i == 0 ? 10 : -6.5F), (float) p[KNEEL]);
            // the knee ahead of the leg, wherever the leg points: down, or straight out on the floor
            Vector3f n = new Vector3f(foot).sub(b.at(m.leg[i], 0, 0, 0)).normalize();
            b.reach(m.leg[i], m.shin[i], sole[i], foot, new Vector3f((float) (side * (0.12 + 0.03 * p[f])), n.z, -n.y), true, 1);
            Vector3f from = b.at(m.arm[i], 0, 0, 0);
            float len = b.at(m.fore[i], 0, 0, 0).distance(from) + m.palm.length();
            Quaternionf chest = b.turned(m.chest);
            Vector3f to = chest.transform(new Vector3f((float) (side * p[h]), (float) p[h + 1], (float) -p[h + 2]).mul(len)).add(from);
            b.reach(m.arm[i], m.fore[i], m.palm, to, chest.transform(new Vector3f((float) (side * p[h + 3]), 0.55F, 0.9F)), false, 1);
        }
        return b;
    }

    private static Turn plain(String n, Man m, double[] p, Who w, float t) {
        if (n.equals(m.chest)) return Turn.of(p[PITCH], p[YAW], p[ROLL]);
        if (n.equals(m.head)) return Turn.of(p[HP], p[HY], p[HR]);
        if (n.equals(m.arm[0])) return new Turn(0, 0, 0, 0, (float) -p[UPR], 0, 1);
        if (n.equals(m.arm[1])) return new Turn(0, 0, 0, 0, (float) -p[UPL], 0, 1);
        if (n.equals("cape")) return Turn.of(hangs(w, m, p, t, 1.0), 0, 0);
        return null;
    }

    /** What hangs down his back, degrees off it: down whatever way he leans, behind him when he goes, never through him; late, and past, and back. */
    private static double hangs(Who w, Man m, double[] p, float t, double hz) {
        double way = late(x -> stance(w, m, x)[PITCH] * 0.8 - 190 * w.act(x).walk(), t, hz) + 1.6 * Math.sin(t * 0.09) + 0.8 * Math.sin(t * 0.23);
        return Math.max(-2 + 3 * p[SIT], -way + (p[PITCH] < 0 ? p[PITCH] * 0.2 : 0));
    }

    private static Turn cloak(String n, Man m, double[] p, Who w, float t) {
        double fold = 1 - p[WINGS], beat = p[WINGS] * Math.sin(t * 0.16);
        return switch (n) {
            // folded they are not there at all, but for the moment of opening
            case "LeftWing" -> p[WINGS] < 0.02 ? Puppet.HIDE : Turn.of(0, 62 * fold - 8 - 9 * beat, -14 * p[WINGS]);
            case "RightWing" -> p[WINGS] < 0.02 ? Puppet.HIDE : Turn.of(0, -62 * fold + 8 + 9 * beat, 14 * p[WINGS]);
            case "LeftWingEdge" -> Turn.of(0, 70 * fold - 14 * late(x -> stance(w, m, x)[WINGS] * Math.sin(x * 0.16), t, 1.6), 0);
            case "RightWingEdge" -> Turn.of(0, -70 * fold + 14 * late(x -> stance(w, m, x)[WINGS] * Math.sin(x * 0.16), t, 1.6), 0);
            case "sword" -> Puppet.HIDE;                                                                                       // off duty
            case "cape" -> Turn.of(hangs(w, m, p, t, 1.1), 0, 1.2 * Math.sin(t * 0.07));
            case "lower" -> Turn.of(0.7 * hangs(w, m, p, t, 0.8) - 14, 0, 0);
            default -> plain(n, m, p, w, t);
        };
    }

    // ------------------------------------------------------------------ the one table everybody asks

    /** Somebody posed: his body and where it is. */
    record Posed(Body body, Matrix4f root, Vec3 at, float t) {
        Vec3 world(Vector3f m) { Vector3f o = root.transformPosition(new Vector3f(m)); return at.add(o.x, o.y, o.z); }
        Vec3 world(String bone, double x, double y, double z) { return world(body.at(bone, x, y, z)); }
        Vector3f model(Vec3 w) { return new Matrix4f(root).invert().transformPosition(new Vector3f((float) (w.x - at.x), (float) (w.y - at.y), (float) (w.z - at.z))); }
    }

    private static final Map<String, Posed> LAST = new HashMap<>();

    static final List<String> ACTING = List.of("orion", "enforcer", "hydra", "naga", "chariot");

    /** Somebody of the cast's, the last one kept: hands, mouths and bubbles ask for him again. */
    static Posed posed(String who, float t) {
        synchronized (LAST) { Posed l = LAST.get(who); if (l != null && l.t == t) return l; }
        Posed p = posed(Rope.who(who), bout(), t);
        synchronized (LAST) { LAST.put(who, p); }
        return p;
    }

    /** How fast he goes, over the last six ticks: he starts and stops walking in a step, not in a tick. */
    private static double pace(Who w, float t) { double v = 0; for (int i = 0; i < 6; i++) v += w.act(t - i).walk(); return v / 6; }

    /** Which way he faces, {his yaw, his head's against it}: he comes round over eight ticks, never all at once (a change of place starts afresh). */
    private static float[] facing(Who w, float t) {
        Act a = w.act(t), was = a;
        double yaw = 0, head = 0, all = 0;
        for (int i = 0; i <= 8; i++) {
            Act b = i == 0 ? a : w.act(t - i);
            if (!b.shown() || b.at().distanceTo(was.at()) > 1) break;
            double k = 1 - Math.abs(i - 3.5) / 5;
            yaw += k * Mth.wrapDegrees(b.yaw() - a.yaw()); head += k * b.headYaw(); all += k;
            was = b;
        }
        return new float[]{(float) (a.yaw() + yaw / all), (float) (head / all)};
    }

    static Posed posed(Who w, Bout b, float t) {
        Act a = w.act(t);
        return switch (w.name()) {
            case "orion" -> pictured(new Posed(man(ORION, stance(w, ORION, t), w, t), Puppet.root(faces(w, t), ORION.k(w) * a.size()), a.at(), t), a, 0.5, -6);
            case "enforcer" -> a.anim().equals("wrestle") ? loser(w, b, t) : pictured(new Posed(man(ENFORCER, stance(w, ENFORCER, t), w, t), Puppet.root(faces(w, t), ENFORCER.k(w) * a.size()), a.at(), t), a, 0, 10);
            case "helvar" -> helvar(w, b, t);
            case "hydra" -> hydra(w, a, t);
            case "naga" -> naga(w, a, t);
            default -> chariot(w, a, t);
        };
    }

    /** How much he is in the last picture by now, 0..1. */
    static double posing(Act a, float t) { return a.anim().equals("photo") ? smooth((t - a.since()) / 10) : 0; }

    /** The way from somewhere to the last picture's lens: a yaw. */
    static float toLens(Vec3 at) { Vec3 d = Ofrenda.LENS_EYE.subtract(at); return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }

    /** Which way he faces; round to the lens for the picture, wherever he stands. */
    static float faces(Who w, float t) { Act a = w.act(t); float yaw = facing(w, t)[0]; return yaw + (float) posing(a, t) * Mth.wrapDegrees(toLens(a.at()) - yaw); }

    /** In the picture his eyes are on the lens ({@code up} over it: a chin held high), his head on one side by {@code tilt}. */
    private static Posed pictured(Posed me, Act a, double up, double tilt) {
        double k = posing(a, me.t);
        if (k > 0) gaze(me, "head", Ofrenda.LENS_EYE.add(0, up, 0), k, tilt);
        return me;
    }

    /** Ignis in the picture: leant in to it, roaring with laughter, a fist on his hip and the other arm out round whoever is at that side of him. */
    static Posed ignisPhoto(Who w, float k, float t) {
        Act a = w.act(t);
        double u = t - a.since(), in = settle(u, 0, 10);
        Posed me = new Posed(new Body("ignis").act(b -> ignisPhoto(b, (float) u, in)), Puppet.root(faces(w, t), k), a.at(), t);
        return pictured(me, a, 0, 9);
    }

    /** Where and when it is tonight: at it already when the picture comes to them. */
    static Bout bout() { return new Bout(Room.TABLE.add(0, 1.425, 0.1), Ofrenda.WRESTLE4 - 16, Ofrenda.SLAM, Ofrenda.THREE); }

    static void draw(float t, List<Drawn> out) {
        page(bout(), t, out);
        tab(t, out);
        for (String who : ACTING) {
            if (!Rope.who(who).act(t).shown()) continue;
            Posed p = posed(who, t);
            List<Placed> parts = p.body.place(p.root);
            if (who.equals("hydra")) straws(p, Rope.who(who).act(t), parts);
            if (who.equals("enforcer")) finger(p, bout(), t, parts);
            float light = Show.level(p.at.add(0, 1.4, 0), t);
            out.add(new Drawn(who, p.at, parts, light, 0xFFFFFF, 1));
            if (who.equals("hydra") && Rope.who(who).act(t).anim().equals("drink")) out.add(cup(p, Rope.who(who).act(t), light));
        }
    }

    /** What is in a hand of Orion's or the Enforcer's: where. */
    static Vec3 hand(String who, float t, boolean right) {
        Man m = who.equals("orion") ? ORION : ENFORCER;
        return posed(who, t).world(m.fore[right ? 0 : 1], m.palm.x, m.palm.y + 1, m.palm.z - 1);
    }

    /** Over somebody's head, for a bubble. */
    static Vec3 top(String who, float t) {
        Posed p = posed(who, t);
        return switch (who) {
            case "orion" -> p.world("head", 0, -16, 0).add(0, 0.45, 0);
            case "enforcer" -> p.world("head", 0, -9, 0).add(0, 0.5, 0);
            case "hydra" -> p.world("head2", 0, -40, 0).add(0, 0.4, 0);
            case "naga" -> p.world("head", 0, -8, 0).add(0, 0.5, 0);
            default -> p.world("body", 0, -30, 0).add(0, 0.5, 0);
        };
    }

    // ------------------------------------------------------------------ the arm wrestle

    /**
     * Helvar and his Enforcer at a table: the middle of its top, their hands locked from {@code lock}, his arm put down at {@code slam}, "Best of three?" at {@code asks}. Helvar sits at {@code -z} of it, his ledger
     * open on it by his other hand; the other stands at {@code +z} (2026-12-22, the user: "the enforcer is clipping and you cant even tell whats going on ... have the Enforcer stand on like a chair or stool").
     * Seen from {@code +x}: the locked hands between the two of them, his arm the near one, and it goes down toward the picture.
     */
    public record Bout(Vec3 top, float lock, float slam, float asks) {
        /** He turns a page. */
        float page() { return slam - 0.56F * (slam - lock); }
        /** His hand is under his ledger, and takes it up: the table is not going to be there. */
        float lifts() { return slam - 1; }
        /** Where he stands at it: upright, so that nothing of him is over their hands. */
        Vec3 stands() { return new Vec3(top.x - 0.32, Room.Y, top.z + 1.02); }
        /** Where he sits when it is over: beside what is left of the table, half round to the picture. */
        public Vec3 lands() { return new Vec3(top.x + 1.62, Room.Y, top.z + 1.06); }
        /** The table goes, as he goes round the edge of it. */
        public float cracks() { return slam + 8; }
        /** Sat on the floor. */
        public float sat() { return slam + 15; }
        /** Shakes his head, two and a half times, like a wet dog; then a hand to it. */
        public float shakes() { return slam + 25; }
        /** Up at Helvar, one finger. */
        public float looks() { return asks - 7; }
    }

    /** How far over the arms are, degrees from upright, + down on the Enforcer's side. */
    private static double over(Bout b, float t) {
        double len = b.slam - b.lock, u = (t - b.lock) / len, in = ramp(t, b.lock + 4, b.lock + 12);
        // nothing; nothing; two inches, and he believes it; they are taken back; and down as a drawer shuts
        double creep = 5 * Math.exp(-Math.pow((u - 0.36) / 0.06, 2)) - 21 * window(u, 0.42, 0.62, 0.74, 0.83);
        double shake = (0.8 * Math.sin(t * 2.3) + 0.6 * Math.sin(t * 3.7 + 1)) * in * (1 - ramp(t, b.slam - 11, b.slam - 6)) * (0.6 + 0.9 * ramp(u, 0.4, 0.65));
        double d = Mth.clamp((t - (b.slam - 11)) / 11, 0, 1);
        return creep * in + shake + 80 * d * d;
    }

    /** His elbow, planted on the table. */
    private static Vec3 elbow(Bout b) { return b.top.add(-0.1, 0.24, 0.2); }

    private static final double FOREARM = 5.6 * 1.25 / 16;

    /** The palm of his hand. */
    static Vec3 grip(Bout b, float t) {
        double a = Math.toRadians(over(b, t));
        return elbow(b).add(FOREARM * Math.sin(a) * 0.86, FOREARM * Math.cos(a) * 0.86, -0.46 * FOREARM);
    }

    /** The middle of Helvar's fist: palm to palm with it from his own right, so over it when it is down. */
    static Vec3 across(Bout b, float t) { double a = Math.toRadians(over(b, t)); return grip(b, t).add(-0.27 * Math.cos(a), 0.27 * Math.sin(a) + 0.08, -0.16); }

    /** How much Helvar's hand is in it: there from before, until he lets go. */
    static double held(Bout b, float t) { return window(t, b.lock - 8, b.lock, b.slam + 5, b.slam + 16); }

    /** How long he is in the air, 0..1. */
    private static double flung(Bout b, float t) { return Mth.clamp((t - b.slam - 1) / (b.sat() - b.slam - 1), 0, 1); }

    /** The Enforcer in it: on his feet, all of him behind his arm; then round the table's edge after that arm, and sat on the floor. */
    private static Posed loser(Who w, Bout b, float t) {
        double len = b.slam - b.lock, u = (t - b.lock) / len, in = ramp(t, b.lock - 10, b.lock + 6), hope = window(u, 0.5, 0.62, 0.72, 0.8), dread = window(u, 0.76, 0.83, 0.97, 1.05);
        double strain = in * (0.55 + 0.45 * ramp(u, 0.2, 0.55)) * (1 - ramp(t, b.slam - 2, b.slam + 3)), shiver = strain * (0.6 * Math.sin(t * 2.3 + 0.7) + 0.45 * Math.sin(t * 3.1)), heave = strain * Math.sin(t * 0.33);
        double f = flung(b, t), go = smooth(f), bump = t < b.sat() ? 0 : Math.exp(-(t - b.sat()) * 0.3) * Math.abs(Math.sin((t - b.sat()) * 0.45)), k = ENFORCER.k(w), hipsAt = (24 - 0.3 * 16 / k) - 12;
        double sits = ramp(t, b.slam + 6, b.sat() + 1), breath = Math.sin(t * 0.13), look = ramp(t, b.looks() - 5, b.looks() + 4), daze = ramp(t, b.sat() - 2, b.sat() + 3) * (1 - ramp(t, b.shakes() - 2, b.shakes() + 2));
        double su = t - b.shakes(), dog = su < 0 || su > 19 ? 0 : Math.sin(su * 2 * Math.PI / 7.6) * Math.min(1, su / 2) * Math.min(1, (19 - su) / 6), rub = window(t, b.shakes() + 17, b.shakes() + 23, b.asks + 60, b.asks + 80);
        double over = Math.toRadians(Mth.clamp(over(b, t), -40, 90));
        double[] p = new double[N];
        // at it: bent over his arm, his weight thrown the way he wants it to go, his head down into his shoulders
        p[PITCH] = Mth.lerp(sits, 5 * in - 4 * heave - 5 * hope + 9 * dread, 10 + 7 * daze + 2 * breath - 5 * look + 5 * Math.abs(dog));
        p[YAW] = Mth.lerp(sits, -12 * in + 3 * heave - 6 * hope, 12 * dog * -1 - 14 * look);
        p[ROLL] = Mth.lerp(sits, 9 * hope - 9 * dread + 2 * shiver - 14 * Math.max(0, Math.sin(over)), 8 * daze * Math.sin(t * 0.3) + 4 * dog);
        p[HP] = Mth.lerp(sits, -14 * in + 8 * strain - 12 * hope, 15 * daze + 9 * rub * (1 - look) + 4 * Math.abs(dog)); p[HY] = Mth.lerp(sits, 46 * in - 40 * hope + 14 * dread, 54 * dog + 12 * daze * Math.sin(t * 0.3 + 1)); p[HR] = Mth.lerp(sits, 7 * shiver + 8 * hope, 16 * daze * Math.sin(t * 0.3) - 9 * dog);
        p[UPR] = 1.6 * strain; p[UPL] = 2.2 * strain + 0.8 * heave;
        // the left one: on the edge of the table, pulling; flung up; behind him on the floor; to his head
        double fling = window(t, b.slam + 1, b.slam + 8, b.sat() - 3, b.sat() + 2), prop = ramp(t, b.sat() - 3, b.sat() + 2);
        hand(p, false, Mth.lerp(fling, 0.45, 0.85), Mth.lerp(fling, 0.75, -0.4), Mth.lerp(fling, 0.2, 0.3), 0.6);
        if (prop > 0) hand(p, false, Mth.lerp(prop, p[LO], 0.5), Mth.lerp(prop, p[LD], 0.84), Mth.lerp(prop, p[LA], -0.22), 0.6);
        // the right one: in his lap; one finger
        hand(p, true, Mth.lerp(look, 0.12, 0.42), Mth.lerp(look, 0.74, -0.42), Mth.lerp(look, 0.42, 0.6), Mth.lerp(look, 0.7, 0.9));
        if (fling > 0 && t < b.sat()) hand(p, true, Mth.lerp(fling, p[RO], 0.75), Mth.lerp(fling, p[RD], 0.2), Mth.lerp(fling, p[RA], 0.5), 0.6);
        // his feet: braced on the stool, one behind the other; off it; out before him on the floor
        double air = window(f, 0.02, 0.35, 0.75, 1), out = ramp(f, 0, 0.7);
        p[FRO] = Mth.lerp(out, 0.1, 3.2); p[FLO] = Mth.lerp(out, 0.1, 2.6); p[FRA] = Mth.lerp(out, 2.2 * in, 12.4) - 1.5 * air; p[FLA] = Mth.lerp(out, 1.4 * in, 11.8) + 0.5 * air; p[FRU] = 1.4 * in * (1 - out) + 3.5 * air + 2.4 * sits + 1.4 * bump; p[FLU] = 2.2 * in * (1 - out) + 5.5 * air + 2.4 * sits + 2.2 * bump;
        p[DOWN] = Mth.lerp(go, 1.5, hipsAt) - 2.6 * bump; p[ASIDE] = 0; p[AHEAD] = 0;
        // round the edge of the table, never over it: the way a hammer goes
        Vec3 from = b.stands(), to = b.lands();
        double a0 = Math.atan2(from.z - b.top.z, from.x - b.top.x), a1 = Math.atan2(to.z - b.top.z, to.x - b.top.x), r0 = Math.hypot(from.z - b.top.z, from.x - b.top.x), r1 = Math.hypot(to.z - b.top.z, to.x - b.top.x);
        double a = Mth.lerp(go, a0, a1), r = Mth.lerp(go, r0, r1) + 0.3 * Math.sin(Math.PI * go), skid = 0.16 * (1 - ramp(t, b.sat(), b.sat() + 7));
        Vec3 at = new Vec3(b.top.x + (r - skid * f) * Math.cos(a), Mth.lerp(f * f, from.y, to.y) + 0.34 * Math.sin(Math.PI * f), b.top.z + (r - skid * f) * Math.sin(a));
        Matrix4f root = Puppet.root((float) (180 + 60 * go), (float) k);
        // the arm goes first: that side of him down, his legs up behind it
        double tip = 62 * window(f, 0, 0.42, 0.5, 1);
        if (tip > 0) root = new Matrix4f().translate(0, 0.9F, 0).rotate(new Quaternionf().rotationAxis(Turn.rad(-tip), (float) Math.sin(Math.toRadians(-60 * go)), 0, (float) -Math.cos(Math.toRadians(60 * go)))).translate(0, -0.9F, 0).mul(root);
        double on = in * (1 - ramp(t, b.slam + 2, b.slam + 9));
        Posed me = new Posed(man(ENFORCER, p, w, t), root, at, t);
        if (on > 0) {
            // his elbow is where it was put: all the rest of him goes by that
            for (int i = 0; i < 2; i++) {
                Vector3f off = me.model(elbow(b).add(0.06, 0.27, 0.27)).sub(me.body.at("right_arm", 0, 0, 0)).mul((float) on);
                p[ASIDE] += off.x; p[DOWN] += off.y; p[AHEAD] -= off.z;
                me = new Posed(man(ENFORCER, p, w, t), root, at, t);
            }
            me.body.reach("right_arm", "right_fore", ENFORCER.palm, me.model(grip(b, t)), me.model(elbow(b)).sub(me.body.at("right_arm", 0, 0, 0)), false, on);
            // and the free one has the table by its edge
            me.body.reach("left_arm", "left_fore", ENFORCER.palm, me.model(b.top.add(-0.62, 0.2, 0.52)), new Vector3f(0.9F, 0.2F, 0.5F), false, on);
        }
        // in the air his legs and the free arm go from how he stood to how he sits: a foot reached for on the way goes through his own hips, and the leg turns over
        if (f > 0 && f < 1) {
            Posed was = loser(w, b, b.slam + 1), will = loser(w, b, b.sat());
            for (String n : new String[]{"right_leg", "right_shin", "left_leg", "left_shin", "left_arm", "left_fore"}) me.body.face(n, was.body.turned(n).slerp(will.body.turned(n), (float) go), 1);
        }
        if (rub > 0) me.body.reach("left_arm", "left_fore", ENFORCER.palm, me.body.at("head", 5.5, -4 + 0.5 * Math.sin(t * 0.7), -1), new Vector3f(1, 0.1F, -0.2F), false, rub);
        // up at him, and round enough to the picture to be seen asking
        if (look > 0) gaze(me, "head", b.top.add(2.6, 2.3 - 0.5 * speaks("enforcer", t), -1.9), look, 9);
        return me;
    }

    /** One finger: his model has a fist. */
    private static final Puppet.Part FINGER = Puppet.plain("enforcer/finger", 0xA79C94, false, -1.1F, -6.2F, -1.1F, 1.1F, 0, 1.1F);

    static void finger(Posed me, Bout b, float t, List<Placed> out) {
        double k = ramp(t, b.looks() - 2, b.looks() + 4);
        if (k <= 0 || !Rope.who("enforcer").act(t).anim().equals("wrestle")) return;
        out.add(new Placed(FINGER, new Matrix4f(me.root).translate(me.body.at("right_fore", 0, 5.6, 0).add(0, -1.5F, 0)).rotateZ((float) (0.12 + 0.16 * speaks("enforcer", t))).scale(1, (float) k, 1)));
    }

    /** His head turned until he looks at something in the world: by {@code k}, on one side by {@code tilt} degrees. */
    private static void gaze(Posed me, String head, Vec3 what, double k, double tilt) {
        Quaternionf rest = new Body(me.body.rig()).turned(head);
        Vector3f way = me.model(what).sub(me.body.at(head, 0, 0, 0));
        me.body.face(head, look(way, new Vector3f((float) Math.sin(Math.toRadians(tilt)), -1, 0)).mul(rest), k);
    }

    /** What he was sitting on until now: pushed back from the table (he is upright at it on his own feet: over it from a stool, his back was in front of their hands). */
    public static Rope.Prop stool(Bout b, float t) { return new Rope.Prop("stool", b.stands().add(-0.15, 0, 0.95), 25F, 0F, 0F, 1F); }

    /** His ledger: open flat on the table at his left; on the palm of that hand as the table goes, and he reads on. */
    public static Rope.Prop ledger(Bout b, float t) {
        double up = ramp(t, b.lifts(), b.lifts() + 9);
        Vec3 at = b.top.add(0.37, 0, -0.46).lerp(b.top.add(1.02, 0.5 + 0.012 * Math.sin(t * 0.055), -0.42), up).add(0, 0.12 * Math.sin(Math.PI * up), 0);
        return new Rope.Prop("ledger", at, (float) (14 * up), (float) (-24 * up), 0F, 1.05F);
    }

    private static Matrix4f book(Bout b, float t) {
        Rope.Prop p = ledger(b, t);
        return new Matrix4f().rotateY(Turn.rad(p.yaw())).rotateX(Turn.rad(p.pitch())).rotateZ(Turn.rad(p.roll())).scale(p.scale() / 16F);
    }

    /** The page he turns, 0..1. */
    private static double turning(Bout b, float t) { return ramp(t, b.page(), b.page() + 13); }

    private static Matrix4f leaf(Bout b, float t) { double u = turning(b, t); return book(b, t).translate(0, 1.5F, 0).rotateZ((float) (Math.PI * (0.03 + 0.94 * u))); }

    private static final Puppet.Part LEAF = Puppet.plain("ledger/leaf", 0xE8DDBE, false, 0, -0.05F, -3.5F, 5.2F, 0.05F, 3.5F);

    static void page(Bout b, float t, List<Drawn> out) {
        double u = turning(b, t);
        if (u > 0 && u < 1) { Vec3 at = ledger(b, t).at(); out.add(new Drawn("page", at, List.of(new Placed(LEAF, leaf(b, t))), Show.level(at.add(0, 0.4, 0), t), 0xFFFFFF, 1)); }
    }

    /** The end of his arms: the middle of a fist, along the forearm. */
    private static final Vector3f FIST = new Vector3f(0, 0, 36);

    /** Helvar: as {@link Bosses#helvar} acts him, and his hands where they really are: the Enforcer's, and the ledger's page. */
    private static Posed helvar(Who w, Bout b, float t) {
        Act a = w.act(t);
        Posed me = new Posed(new Body("helvar").pose("sit", 1).pose("stand", Bosses.stands(t)).act(n -> Bosses.helvar(n, b, t)), Puppet.root(faces(w, t), Bosses.HELVAR_K), a.at(), t);
        double sat = a.anim().equals("photo") ? 0 : 1 - Bosses.stands(t);
        if (sat > 0) {
            // his own mod sits him with one leg out of its hip (nobody sees it on his throne): both of them where they belong, knees apart, his feet on the floor
            Vector3f hip = me.body.at("hips", 8.5, -4, -2.4);
            me.body.put("leg_L", hip, me.body.turned("leg_L"));
            for (int i = 0; i < 2; i++) {
                double side = i == 0 ? -1 : 1;
                Vector3f from = me.body.at(i == 0 ? "leg_R" : "leg_L", 0, 0, 0);
                me.body.reach(i == 0 ? "leg_R" : "leg_L", i == 0 ? "shin_R" : "shin_L", new Vector3f(0, 0, i == 0 ? 31 : 28.5F), new Vector3f((float) (from.x + side * 9), 24, from.z - 40), new Vector3f((float) (side * 0.35), -1, -0.6F), true, sat);
            }
        }
        double on = held(b, t);
        if (on > 0) me.body.reach("arm_R", "fore_R", FIST, me.model(across(b, t)), new Vector3f(-0.9F, (float) (0.5 - 1.1 * ramp(t, b.slam - 10, b.slam - 2)), 0.2F), false, on);
        double free = window(t, b.lock - 14, b.lock - 4, b.asks + 90, b.asks + 110);
        if (free > 0) {
            // on his knee; to the page's corner, over with it, and back; and under the book when the table is going
            double go = window(t, b.page() - 10, b.page() - 1, b.page() + 12, b.page() + 22), up = ramp(t, b.lifts() - 9, b.lifts());
            Vec3 at = ledger(b, t).at();
            Vector3f edge = leaf(b, t).transformPosition(new Vector3f(4.8F, 0, -1)), under = book(b, t).transformPosition(new Vector3f(0.5F, -5F, -1.5F));
            double off = 1 - ramp(t, b.lifts(), b.lifts() + 8);
            Vec3 to = b.top.add(0.95, -0.5, -1.2).lerp(at.add(edge.x + 0.12, edge.y + 0.3, edge.z - 0.22), go).lerp(at.add(under.x + 0.62 * off, under.y, under.z - 0.12 * off), up);
            me.body.reach("arm_L", "fore_L", FIST, me.model(to), new Vector3f(0.7F, 0.6F, 0.1F), false, free);
            // his eyes on it; one look at who it is, and at him on the floor when he asks
            double him = Math.max(window(t, b.lock + 2, b.lock + 10, b.lock + 17, b.lock + 26) * 0, window(t, b.asks + 4, b.asks + 13, b.asks + 90, b.asks + 110));
            gaze(me, "head", ledger(b, t).at().add(0, 0.05, 0).lerp(b.lands().add(0, 1.2, 0), him), free, 0);
        }
        turnledger(me, t);
        iou(me, t);
        double pic = a.anim().equals("photo") ? smooth((t - a.since()) / 10) : 0;
        if (pic > 0) {
            // a thumb up; and that is all anybody is getting
            Vector3f sh = me.body.at("arm_R", 0, 0, 0), sl = me.body.at("arm_L", 0, 0, 0);
            me.body.reach("arm_R", "fore_R", FIST, new Vector3f(sh).add(-6, 4, -40), new Vector3f(-0.8F, 0.9F, 0.2F), false, pic);
            Quaternionf fore = me.body.turned("fore_R");
            me.body.reach("arm_L", "fore_L", FIST, new Vector3f(sl).add(8, 46, 4), new Vector3f(0.8F, 0, 0.6F), false, pic);
        }
        return pictured(me, a, 0, 0);
    }

    /**
     * Somebody bends over his ledger to see what he owes (DEBT): Helvar reads on; his right hand pushes the open book round (TURNED: Room moves it) so that the other one can read it, his eyes
     * still down; and he folds his hands, and waits. He never looks up.
     */
    private static void turnledger(Posed me, float t) {
        double on = window(t, Ofrenda.DEBT - 20, Ofrenda.DEBT - 8, Ofrenda.DAP - 2, Ofrenda.DAP);
        if (on <= 0) return;
        double push = ramp(t, Ofrenda.TURNED - 4, Ofrenda.TURNED), round = smooth(ramp(t, Ofrenda.TURNED, Ofrenda.TURNED + 14)), fold = ramp(t, Ofrenda.TURNED + 11, Ofrenda.TURNED + 25), a = Math.toRadians(-100 * Math.min(round, 0.8)), breath = 0.012 * Math.sin(t * 0.055);
        Vec3 table = Room.TABLE.add(0, 1.425, 0), book = table.add(-0.1 + 0.75 * round, 0, -0.25 + 0.3 * round);
        // outside its near edge, going round with it
        double x = -0.7, z = -0.1;
        Vec3 edge = book.add(x * Math.cos(a) + z * Math.sin(a), 0.3, -x * Math.sin(a) + z * Math.cos(a)), rest = table.add(-0.84, 0.3, -0.42);
        me.body.reach("arm_R", "fore_R", FIST, me.model(rest.lerp(edge, push).lerp(table.add(-0.27, 0.32 + breath, -0.6), fold)), new Vector3f(-1, 0.7F, 0.3F), false, on);
        me.body.reach("arm_L", "fore_L", FIST, me.model(table.add(1.15, -0.2, -0.95).lerp(table.add(0.33, 0.33 + breath, -0.58), fold)), new Vector3f(1, 0.7F, 0.3F), false, on);
        gaze(me, "head", table.add(-0.1, 0, -0.2).lerp(table.add(0.05, 0.1, -0.35), fold), on, 0);
    }

    /** The bar's end (PAID4), who he asks, and when: behind his back; out and round with a flourish, and open; a lick of the finger; one page; and he looks up over it. */
    private static final int OUT = 6, OPENS = 15, LICK = 21, PAGE = 32, HOPES = 42;

    private static boolean atBar(float t) { return t >= Room.cut(Ofrenda.PAID4) && t < Room.cut(Ofrenda.LAST4); }

    /** Where the book in his hand is, in his own space: its spine's middle. */
    private static Vector3f tab(Posed me, double u) {
        double k = smooth(ramp(u, OUT - 4, OUT + 11)), v = 1 - k;
        Vector3f neck = me.body.at("head", 0, 0, 0), behind = new Vector3f(42, 50, 8), side = new Vector3f(72, 4, -22), front = new Vector3f(7, 21, -37);
        return behind.mul((float) (v * v)).add(side.mul((float) (2 * v * k))).add(front.mul((float) (k * k))).add(neck).add(0, (float) (0.5 * Math.sin(u * 0.12)), 0);
    }

    private static Matrix4f tabAt(Posed me, double u) {
        double k = ramp(u, OUT, OUT + 9), up = ramp(u, HOPES - 4, HOPES + 6);
        return new Matrix4f().translate(tab(me, u)).rotateY(Turn.rad(-70 * (1 - k))).rotateZ(Turn.rad(-60 * (1 - k))).rotateX(Turn.rad(-52 + 14 * up));
    }

    private static void iou(Posed me, float t) {
        if (!atBar(t)) return;
        double u = t - Ofrenda.PAID4, lick = window(u, LICK - 9, LICK, LICK + 4, LICK + 9), wet = lick * Math.sin(u * 1.1), turn = window(u, PAGE - 5, PAGE, PAGE + 9, PAGE + 14), holds = ramp(u, PAGE + 9, HOPES + 2), hope = ramp(u, HOPES, HOPES + 8);
        Matrix4f book = tabAt(me, u);
        me.body.reach("arm_L", "fore_L", FIST, book.transformPosition(new Vector3f(8, 8.6F, 11)), new Vector3f(1, 0.8F, 0.2F), false, 1);
        double over = ramp(u, PAGE, PAGE + 9) * Math.PI;
        Vector3f corner = book.transformPosition(new Vector3f((float) (15 * Math.cos(over)), (float) (-9 - 15 * Math.sin(over)), 6)), mouth = me.body.at("head", 0, 0, 0).add(-4, -2 + (float) wet, -19), under = book.transformPosition(new Vector3f(-8, 8.6F, 11)), down = me.body.at("arm_R", 0, 0, 0).add(-8, 44, -8);
        me.body.reach("arm_R", "fore_R", FIST, down.lerp(mouth, (float) lick).lerp(corner, (float) turn).lerp(under, (float) holds), new Vector3f(-1, 0.8F, 0.2F), false, 1);
        // down into it; and up over it, hoping
        Vec3 what = me.world(book.transformPosition(new Vector3f(0, -2, 0))), who = new Vec3(32.3, Room.Y + 1.5, 569.0);
        gaze(me, "head", what.lerp(who, hope), ramp(u, OUT + 4, OUT + 12), 11 * hope);
    }

    private static Puppet.Part leather(String id, int rgb, float x0, float y0, float z0, float x1, float y1, float z1) { return Puppet.plain("iou/" + id, rgb, false, x0, y0, z0, x1, y1, z1); }

    private static final int RED = 0x8E1F2C, GOLD = 0xE2B84A, PAPER = 0xEFE4C4, INK = 0x5A4636;
    /** Each half of the book, spine at x 0, its pages up (-y), its head away from who reads it (-z): of Helvar's own pixels. */
    private static final List<Puppet.Part> HALF_L = half(1), HALF_R = half(-1);
    private static final Puppet.Part SPINE = leather("spine", 0x6E1722, -3F, 0.2F, -11.4F, 3F, 1.7F, 11.4F), TURNING = leather("leaf", PAPER, 0, -0.15F, -10, 14.6F, 0.15F, 10);

    private static List<Puppet.Part> half(int s) {
        String n = s > 0 ? "l" : "r";
        List<Puppet.Part> out = new java.util.ArrayList<>();
        out.add(box(n + "cover", RED, s, 0, 0, -11.4F, 16.4F, 1.6F, 11.4F));
        out.add(box(n + "pages", PAPER, s, 0.2F, -2.6F, -10.3F, 15.2F, 0, 10.3F));
        // gold at its corners and in the middle of its back, for who sits across from him
        out.add(box(n + "corner1", GOLD, s, 13.2F, -0.2F, -11.7F, 16.8F, 2, -8.2F));
        out.add(box(n + "corner2", GOLD, s, 13.2F, -0.2F, 8.2F, 16.8F, 2, 11.7F));
        if (s < 0) out.add(box(n + "title", GOLD, s, 4, 1.4F, -6, 12.4F, 2.1F, -1.4F));
        for (int i = 0; i < 6; i++) { out.add(box(n + "ink" + i, i == 5 ? 0xB02A2A : INK, s, 2, -2.75F, -8 + 3 * i, i % 3 == 1 ? 7.5F : 9.4F, -2.55F, -7 + 3 * i)); out.add(box(n + "sum" + i, i == 5 ? 0xB02A2A : INK, s, 11, -2.75F, -8 + 3 * i, 13.6F, -2.55F, -7 + 3 * i)); }
        return out;
    }

    private static Puppet.Part box(String id, int rgb, int s, float x0, float y0, float z0, float x1, float y1, float z1) { return leather(id, rgb, s > 0 ? x0 : -x1, y0, z0, s > 0 ? x1 : -x0, y1, z1); }

    /** The book itself, while he has it out. */
    static void tab(float t, List<Drawn> out) {
        if (!atBar(t) || !Rope.who("helvar").act(t).shown()) return;
        double u = t - Ofrenda.PAID4;
        if (u < OUT) return;
        Posed me = posed("helvar", t);
        Matrix4f m = new Matrix4f(me.root).mul(tabAt(me, u));
        double shut = 86 * (1 - settle(u, OPENS, OPENS + 7)), over = ramp(u, PAGE, PAGE + 9);
        List<Placed> parts = new java.util.ArrayList<>();
        parts.add(new Placed(SPINE, m));
        float gap = (float) (0.4 + 2.4 * shut / 86);
        Matrix4f l = new Matrix4f(m).translate(gap, 0, 0).rotateZ(Turn.rad(-7 - shut)), r = new Matrix4f(m).translate(-gap, 0, 0).rotateZ(Turn.rad(7 + shut));
        for (Puppet.Part p : HALF_L) parts.add(new Placed(p, l));
        for (Puppet.Part p : HALF_R) parts.add(new Placed(p, r));
        if (over > 0 && over < 1) parts.add(new Placed(TURNING, new Matrix4f(m).translate(0, -2.8F, 0).rotateZ((float) (-Math.PI * (0.05 + 0.9 * over)))));
        out.add(new Drawn("page", me.at, parts, Show.level(me.at.add(0, 2, 0), t), 0xFFFFFF, 1));
    }

    /** The middle of Helvar's thumb in the picture is nothing his model has: one of its colour, stood on his fist. */
    static void thumb(Posed me, List<Placed> out) {
        out.add(new Placed(THUMB, new Matrix4f(me.root).translate(me.body.at("fore_R", 0, 0, 36)).rotate(new Quaternionf())));
    }

    private static final Puppet.Part THUMB = Puppet.plain("helvar/thumb", 0xB4C8CC, false, -4F, -25, -4F, 4F, -5, 4F);

    /** What each of Ignis's joints does in the picture, about his upright axes. */
    private static Turn ignisPhoto(String b, float u, double k) {
        return switch (b) {
            case "sword", "shield_root" -> Puppet.HIDE;
            case "upperbody" -> Turn.of(6 * k, 0, -8 * k);
            case "right_arm" -> Turn.of(-10 * k, 0, 6 + 70 * k);
            case "right_hand" -> Turn.of(-30 * k, 0, 6 * k);
            case "left_arm" -> Turn.of(14 * k, 0, -6 - 44 * k);
            case "left_hand" -> Turn.of(-12 - 6 * k, 0, 74 * k);
            default -> b.startsWith("fire") ? new Turn(0, 0, 0, 0, 0, 0, (float) (1.15 + 0.12 * Math.sin(u * 0.5 + b.hashCode()))) : null;
        };
    }

    /** The table's own part in it: whole until it cracks, then what is left of it, dropping the last of the way. */
    public static void table(Bout b, float t, double k, List<Rope.Prop> out) {
        Vec3 floor = new Vec3(b.top.x, Room.Y, b.top.z);
        if (t < b.cracks()) { out.add(new Rope.Prop("table", floor.add(0, t > b.slam ? -0.02 : 0, 0), 0F, 0F, t > b.slam ? (float) (-1.5 * Math.sin((t - b.slam) * 1.6)) : 0F, (float) k)); return; }
        double u = Mth.clamp((t - b.cracks()) / 5, 0, 1), left = 1 - u * u;
        out.add(new Rope.Prop("table_broken", floor.add(0, 0.12 + 0.85 * left, 0), 90F, (float) (9 * left), (float) (-13 * left), (float) k));
    }

    // ------------------------------------------------------------------ the Hydra

    /** Heads at three blocks and a half, its back at a man's height; its tail another four and a half behind it. */
    static final float HYDRA_K = 0.42F;
    /** Where its necks come out of it, and what its heads are doing there: 1 its right, 2 the middle, 3 its left. */
    private static final float[][] NECKS = {{-40, -44, 2}, {0, -50, 0}, {40, -44, 2}}, HEADS = {{-84, -96, -50}, {0, -128, -42}, {84, -96, -50}};

    /** The shared drink (approved 2026-12-22): one glass, three straws, from the tick its act "drink" starts: all sip; the middle one faster (FASTER); an eye each on it (NOTICE); the tug
     *  (TUG); the snap (SNAP); all three stare at what is left (STARE); 100 ticks, and it holds. */
    public static final int FASTER = 34, NOTICE = 46, TUG = 58, SNAP = 78, STARE = 86;

    /** A head: where it is, its turns (degrees: + nose down, + to its right, + its right side down), jaw open, eyes shut 0..1 (right, left), its pupils aside -1..1 (+ to its left), brows. */
    private static final class Head {
        final Vector3f at = new Vector3f();
        double rx, ry, rz, jaw, slew, shutR, shutL, lookR, lookL, frown, frill;
        static Head mix(Head a, Head b, double k) {
            Head h = new Head();
            float f = (float) k;
            h.at.set(a.at).lerp(b.at, f);
            h.rx = Mth.lerp(k, a.rx, b.rx); h.ry = Mth.lerp(k, a.ry, b.ry); h.rz = Mth.lerp(k, a.rz, b.rz); h.jaw = Mth.lerp(k, a.jaw, b.jaw); h.slew = Mth.lerp(k, a.slew, b.slew);
            h.shutR = Mth.lerp(k, a.shutR, b.shutR); h.shutL = Mth.lerp(k, a.shutL, b.shutL); h.lookR = Mth.lerp(k, a.lookR, b.lookR); h.lookL = Mth.lerp(k, a.lookL, b.lookL); h.frown = Mth.lerp(k, a.frown, b.frown); h.frill = Mth.lerp(k, a.frill, b.frill);
            return h;
        }
        Quaternionf turn() { return new Quaternionf().rotationZYX(Turn.rad(rz), Turn.rad(ry), Turn.rad(rx)); }
    }

    /** By itself: each looks about in its own time, breathes, blinks, and now and then snaps at nothing. */
    private static Head idle(int h, float t) {
        Head d = new Head();
        int s = 40 + 17 * h;
        double side = h - 1, yaw = glance(s, t, 52 + 9 * h, 10), nod = glance(s + 1, t, 64 + 7 * h, 12), slow = Math.sin(t * (0.041 + 0.006 * h) + h * 2.1), c = (t + hash(s, 9) * 200) % (150 + 37 * h);
        // back, and shut again on it
        double draw = window(c, 0, 9, 10, 13), snap = window(c, 10, 13, 15, 30), bite = c >= 11 && c < 14 ? 1 : 0;
        d.at.set(HEADS[h][0] + (float) (7 * slow - 10 * yaw), HEADS[h][1] + (float) (6 * Math.sin(t * 0.055 + h * 1.3) + 5 * nod - 9 * draw), HEADS[h][2] + (float) (4 * slow + 12 * draw - 24 * snap));
        d.ry = 32 * yaw - 9 * side; d.rx = 6 + 13 * nod - 14 * draw + 6 * snap; d.rz = 7 * glance(s + 2, t, 81, 14) + 3 * slow;
        d.jaw = 3 + 2 * Math.sin(t * 0.06 + h) + 30 * draw * (1 - bite) * (1 - snap);
        d.shutR = d.shutL = Math.max(0.12, blink(s, t, 66 + 8 * h)); d.lookR = d.lookL = -0.9 * yaw; d.frill = 5 * slow - 12 * draw;
        return d;
    }

    /** Three grins: the first with everything it has, the second with its teeth and a wink, the third not quite sure where its eyes go. */
    private static Head grin(int h, float t) {
        Head d = new Head();
        d.at.set(HEADS[h][0] * 0.84F, HEADS[h][1] + (h == 1 ? 4 : 0), HEADS[h][2] - (h == 1 ? 8 : 4));
        double live = Math.sin(t * 0.08 + h);
        switch (h) {
            case 0 -> { d.ry = -10; d.rx = -13; d.rz = -15; d.jaw = 36 + 2 * live; d.shutR = d.shutL = 0.86; d.frill = -14; }
            case 1 -> { d.ry = 3; d.rx = 9; d.rz = 9; d.jaw = 13; d.shutR = 1; d.shutL = 0; d.lookL = 0; d.frown = -0.6; d.frill = -8; }
            default -> { d.ry = 12; d.rx = 2; d.rz = 23; d.jaw = 21; d.slew = 11; d.shutR = d.shutL = 0; d.lookR = 1; d.lookL = -1; d.frown = -1; d.frill = 10; }
        }
        return d;
    }

    /** Where the shared glass stands, before it and at a table's height, in the model. */
    private static final Vector3f GLASS = new Vector3f(0, -13, -132);

    private static final double[] SHARE_YAW = {-64, 0, 64};

    /** How the glass goes in the tug, model pixels: aside and up; and how it leans. */
    private static double[] tug(double u) {
        double k = window(u, TUG, TUG + 5, SNAP - 1, SNAP + 5), pull = Math.sin((u - TUG) * 0.62) * k, done = u > SNAP + 3 ? Math.exp(-(u - SNAP - 3) * 0.3) * Math.sin((u - SNAP - 3) * 1.5) : 0;
        return new double[]{15 * pull, 5 * k, 15 * pull + 12 * done};
    }

    private static Head share(int h, double u, float t) {
        Head d = new Head();
        double fast = ramp(u, FASTER, FASTER + 6) * (1 - ramp(u, SNAP - 2, SNAP)), sees = ramp(u, NOTICE + 3 * h, NOTICE + 5 + 3 * h), fight = window(u, TUG, TUG + 5, SNAP - 5, SNAP - 2), stare = ramp(u, STARE - 4, STARE + 6);
        double back = window(u, SNAP - 5, SNAP - 2, SNAP - 2, SNAP + 0.5), bites = window(u, SNAP - 1.5, SNAP, SNAP + 1, SNAP + 9), happy = (1 - ramp(u, NOTICE, NOTICE + 5)), sway = Math.sin(t * 0.05 + 2 * h);
        double[] g = tug(u);
        boolean mid = h == 1;
        double gulp = gulp(h, u, 0), away = 86 + 1.5 * gulp + (mid ? -2 * fast : 0) + 20 * back - 8 * bites + 24 * ramp(u, SNAP, STARE) - 10 * stare;
        d.ry = SHARE_YAW[h] + 2 * sway + (mid ? 6 * Math.sin((u - TUG) * 0.62) * fight : 0);
        if (!mid) d.ry += (h == 0 ? -1 : 1) * 9 * bites;
        // the way it faces, away from the glass along it
        double a = Math.toRadians(d.ry);
        d.at.set((float) (GLASS.x + g[0] * (mid ? 0.55 : 0.9) + Math.sin(a) * away), (float) (GLASS.y - 54 - g[1] - 2 * sway * (1 - fight) - 9 * back - 12 * ramp(u, SNAP, STARE) + (mid ? -4 : 0)), (float) (GLASS.z + Math.cos(a) * away));
        d.rx = 13 + 2.5 * gulp + (mid ? 5 * fast : 0) - 16 * back + 6 * bites + 15 * stare; d.rz = (mid ? 3 * sway : (h == 0 ? -5 : 5) + 13 * Math.sin((u - TUG) * 0.62) * fight) + (stare * (h == 0 ? 7 : h == 2 ? -7 : 0));
        d.jaw = 4 + 1.5 * gulp + 34 * back * (mid ? 0.4 : 1) * (1 - bites) + 9 * stare;
        // content: eyes shut on it. The middle one's come wide open; the outer two open one each, the one on its side, and it slides over
        double shut = 0.82 * happy * ramp(u, 0, 6);
        if (mid) { d.shutR = d.shutL = shut * (1 - fast); d.lookR = d.lookL = 0.8 * Math.sin((u - TUG) * 0.31) * fight; d.frown = 0.5 * fight - 0.8 * stare; }
        else {
            boolean r = h == 2;                       // the third is on its left: its right eye is the near one
            double near = shut * (1 - sees), far = Math.max(shut, 0.82 * window(u, NOTICE, NOTICE + 5, TUG - 2, TUG + 2));
            d.shutR = r ? near : far; d.shutL = r ? far : near;
            d.lookR = d.lookL = (r ? -1 : 1) * sees * (1 - ramp(u, TUG, TUG + 5)); d.frown = 0.9 * ramp(u, NOTICE + 6, TUG) * (1 - stare) - 0.8 * stare;
        }
        // and then one slow blink each, not together
        double b = window(u, STARE + 5 + 4 * h, STARE + 7 + 4 * h, STARE + 9 + 4 * h, STARE + 11 + 4 * h);
        d.shutR = Math.max(d.shutR, b); d.shutL = Math.max(d.shutL, b);
        d.frill = -16 * fight - 20 * back + 16 * stare;
        return d;
    }

    /** A swallow on its way down a neck: {@code down} 0 the head .. 1 the body. */
    private static double gulp(int h, double u, double down) {
        if (u < 2 || u > SNAP - 3) return 0;
        double every = h == 1 && u > FASTER ? 5.5 : 13, c = ((u - (h == 1 && u > FASTER ? FASTER : 3 * h) - 9 * down) / every) % 1;
        if (c < 0) c += 1;
        return Math.pow(Math.max(0, Math.sin(Math.PI * Math.min(1, c * 2.2))), 2) * (u > TUG && h != 1 ? 0.3 : 1);
    }

    /** All three back from it, each its own way, eyes wide; and forward again, the middle one last. */
    private static Head flinch(int h, double u, float t) {
        Head d = idle(h, t), b = new Head();
        double k = settle(u, h * 1.5, 8 + h * 1.5) * (1 - ramp(u, 26 + (h == 1 ? 9 : 3 * h), 42 + (h == 1 ? 6 : 0)));
        b.at.set(HEADS[h][0] * 1.12F, HEADS[h][1] - 6 + (h == 1 ? -8 : 0), HEADS[h][2] + 34);
        b.ry = 14 * (h - 1); b.rx = 4; b.rz = 10 * (h - 1) + (h == 1 ? 8 : 0); b.jaw = 17; b.frown = -1; b.frill = -22;
        return Head.mix(d, b, Mth.clamp(k, 0, 1.1));
    }

    private static Head head(int h, String does, double u, float t) { return switch (does) { case "flinch" -> flinch(h, u, t); case "drink" -> share(h, u, t); case "photo" -> grin(h, t); default -> idle(h, t); }; }

    private static Posed hydra(Who w, Act a, float t) {
        Body b = new Body("hydra");
        List<Doing> d = doing(w, t);
        Doing now = d.get(d.size() - 1);
        double breath = Math.sin(t * 0.045), wag = now.does.equals("drink") ? 0.5 : 1;
        b.act(n -> switch (n) {
            case "body" -> Turn.of(1.2 * breath, 0, 0);
            case "tail_1" -> Turn.of(2 * breath, 11 * wag * Math.sin(t * 0.05), 0);
            case "tail_2", "tail_3", "tail_4" -> Turn.of(-2 * breath, 13 * wag * Math.sin(t * 0.05 - 0.75 * (n.charAt(5) - '1')), 0);
            default -> null;
        });
        for (int h = 0; h < 3; h++) {
            Head x = head(h, now.does, now.ticks, t);
            if (now.does.isEmpty() || now.does.equals("idle")) x.ry -= 0.45 * a.headYaw();
            // into sharing it: they are there already when the picture starts on them
            if (d.size() > 1) x = Head.mix(head(h, d.get(0).does, d.get(0).ticks, t), x, now.k);
            String n = "" + (h + 1);
            Quaternionf q = x.turn();
            b.put("head" + n, x.at, q);
            face(b, n, x);
            // its neck: out of the body the way it leans, into the back of the head the way that looks
            Vector3f from = new Vector3f(NECKS[h][0], NECKS[h][1] + (float) (1.5 * breath), NECKS[h][2]), to = q.transform(new Vector3f(0, -2, 6)).add(x.at);
            float far = from.distance(to), side = h - 1;
            Vector3f out = new Vector3f(side * 0.55F, -1, -0.35F).normalize().mul(Math.max(26, far * 0.5F)).add(from), in = q.transform(new Vector3f(0, -0.25F, 1).normalize()).mul(Math.max(24, far * 0.42F)).add(to);
            for (int i = 0; i < 5; i++) {
                float s = (i + 0.35F) / 5;
                Vector3f p = bezier(from, out, in, to, s), e = bezier(from, out, in, to, Math.min(1, s + 0.06F)).sub(bezier(from, out, in, to, Math.max(0, s - 0.06F)));
                // its way is -z, its spines on top: x square to both
                Quaternionf r = look(e, new Vector3f(side * 0.35F, -1, 0.45F));
                b.put("neck" + n + i, p, r);
                double g = now.does.equals("drink") ? 1 + 0.13 * now.k * gulp(h, now.ticks, 1 - s) : 1, thin = Mth.lerp(s, 1.0, 0.86);
                b.stretch("neck" + n + i, thin * g, thin * g, 1);
            }
        }
        return new Posed(b, Puppet.root(a.yaw(), HYDRA_K), a.at(), t);
    }

    /** The turn that points a thing's -z along {@code way}, its -y as near {@code up} as that allows. */
    private static Quaternionf look(Vector3f way, Vector3f up) {
        Vector3f z = new Vector3f(way).normalize().negate(), y = new Vector3f(up).negate(), x = new Vector3f(y).cross(z).normalize();
        y = new Vector3f(z).cross(x);
        return new org.joml.Matrix3f(x, y, z).getNormalizedRotation(new Quaternionf());
    }

    private static Vector3f bezier(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float s) {
        float r = 1 - s;
        return new Vector3f(a).mul(r * r * r).add(new Vector3f(b).mul(3 * r * r * s)).add(new Vector3f(c).mul(3 * r * s * s)).add(new Vector3f(d).mul(s * s * s));
    }

    /** What a head's own parts do: its jaw, frill and eyes. */
    private static void face(Body b, String n, Head x) {
        b.bend("jaw" + n, x.jaw, x.slew, 0, 0, 0, 0).bend("frill" + n, x.frill, 0, 0, 0, 0, 0);
        for (int i = 0; i < 2; i++) {
            String e = n + (i == 0 ? "r" : "l");
            double shut = i == 0 ? x.shutR : x.shutL, look = i == 0 ? x.lookR : x.lookL, side = i == 0 ? 1 : -1, open = Math.max(0.06, 1 - shut);
            // its lower edge stays, the lid comes down to it; a frown is the lid's inner end down
            b.bend("eye" + e, 0, 0, 0, 0, 2 * (1 - open), 0).stretch("eye" + e, 1, open, 1);
            b.bend("pupil" + e, 0, 0, 0, 2.2 * look, 2 * (1 - open), 0);
            if (open < 0.3) b.hide("pupil" + e); else b.stretch("pupil" + e, 1, Math.min(1, open * 1.15), 1);
            b.bend("lid" + e, 0, 0, side * 17 * x.frown * open, 0, 4 * (1 - open) - 1.2 * Math.max(0, -x.frown) * open, 0);
        }
    }

    /** The middle of a mouth, at the front of it: where its straw goes in. {@code head} 1 its right, 2 the middle, 3 its left. */
    public static Vec3 hydraMouth(int head, float t) { return posed("hydra", t).world("head" + head, 0, MOUTH_Y, MOUTH_Z); }

    private static final double MOUTH_Y = 11, MOUTH_Z = -55;

    /** The shared glass at a time: where its foot is, how it leans (degrees, + to the Hydra's left), and what is left in it (1 full). */
    public record Glass(Vec3 at, float lean, float left) {}

    public static Glass hydraGlass(float t) { return glass(posed("hydra", t), Rope.who("hydra").act(t)); }

    private static Glass glass(Posed me, Act a) {
        double u = a.anim().equals("drink") ? me.t - a.since() : 0;
        double[] g = tug(u);
        return new Glass(me.world(new Vector3f(GLASS).add((float) g[0], (float) -g[1], 0)), (float) g[2], (float) (1 - 0.45 * Mth.clamp(u / FASTER, 0, 1) - 0.55 * Mth.clamp((u - FASTER) / (SNAP - 6 - FASTER), 0, 1)));
    }

    /** The table under the glass, while they share it ({@link Room}'s props). */
    public static void hydraProps(float t, List<Rope.Prop> out) {
        Act a = Rope.who("hydra").act(t);
        if (a.shown() && a.anim().equals("drink")) hydraProps(posed("hydra", t), a, out);
    }

    static void hydraProps(Posed me, Act a, List<Rope.Prop> out) {
        Vec3 foot = me.world(GLASS);
        out.add(new Rope.Prop("table", new Vec3(foot.x, a.at().y, foot.z), a.yaw(), 0F, 0F, (float) ((foot.y - a.at().y) * 16 / 12)));
    }

    private static final float GLASS_K = 2.8F;
    private static final Puppet.Part CUP = Puppet.plain("hydra/glass", 0xCFE8F0, false, -1.7F, 0, -1.7F, 1.7F, 5.4F, 1.7F), SOLE = Puppet.plain("hydra/glassfoot", 0xCFE8F0, false, -1.8F, 0, -1.8F, 1.8F, 0.5F, 1.8F);
    private static final Puppet.Part JUICE = Puppet.plain("hydra/juice", 0xF08A24, true, -1, 0, -1, 1, 1, 1);
    private static final Puppet.Part[] STRAWS = {Puppet.plain("hydra/straw1", 0xF4F0E6, true, -0.5F, 0, -0.5F, 0.5F, 1, 0.5F), Puppet.plain("hydra/straw2", 0xE8325A, true, -0.5F, 0, -0.5F, 0.5F, 1, 0.5F), Puppet.plain("hydra/straw3", 0xF2C530, true, -0.5F, 0, -0.5F, 0.5F, 1, 0.5F)};

    /** What is in the glass, and the three straws: each with its bend, from the bottom of the glass into its mouth; when they tear at it the outer two let go, and the middle one is left with its own
     *  between its teeth. */
    static void straws(Posed me, Act a, List<Placed> out) {
        if (!a.anim().equals("drink")) return;
        double u = me.t - a.since(), let = ramp(u, SNAP - 5, SNAP - 1), slack = ramp(u, SNAP - 11, SNAP - 2);
        Glass g = glass(me, a);
        Vector3f foot = new Vector3f((float) (g.at.x - me.at.x), (float) (g.at.y - me.at.y), (float) (g.at.z - me.at.z));
        Matrix4f glass = new Matrix4f().translate(foot).rotateY(Turn.rad(-a.yaw())).rotateZ(Turn.rad(-g.lean)).scale(GLASS_K / 16);
        if (g.left > 0.01) out.add(new Placed(JUICE, new Matrix4f(glass).translate(0, 0.45F, 0).scale(1.45F, 4.3F * g.left, 1.45F)));
        for (int h = 0; h < 3; h++) {
            float side = h - 1;
            Vector3f mouth = me.root.transformPosition(me.body.at("head" + (h + 1), 0, MOUTH_Y, MOUTH_Z)), low = glass.transformPosition(new Vector3f(0.35F * side, 0.5F, h == 1 ? 0.3F : -0.2F));
            Vector3f rim = glass.transformPosition(new Vector3f(0.9F * side, 6.6F, h == 1 ? -1.0F : 0.3F)), rest = glass.transformPosition(new Vector3f(1.9F * side, 7.6F, h == 1 ? -1.8F : 0.6F));
            if (h == 1 && let > 0) {
                // hanging out of its mouth, as long as it was
                Vector3f bend = me.root.transformPosition(me.body.at("head2", 0, MOUTH_Y + 2, MOUTH_Z - 16)), knee = new Vector3f(mouth).add(swung(new Vector3f(rim).sub(mouth), new Vector3f(bend).sub(mouth), slack));
                rod(STRAWS[h], mouth, knee, out);
                rod(STRAWS[h], knee, new Vector3f(knee).add(swung(new Vector3f(low).sub(rim), new Vector3f(0.05F * (float) Math.sin(u * 0.3), -0.75F, 0), slack)), out);
                continue;
            }
            rod(STRAWS[h], low, rim, out);
            rod(STRAWS[h], rim, new Vector3f(mouth).lerp(rest, (float) let), out);
        }
    }

    /** The glass itself, to be seen through. */
    static Drawn cup(Posed me, Act a, float light) {
        Glass g = glass(me, a);
        Matrix4f m = new Matrix4f().rotateY(Turn.rad(-a.yaw())).rotateZ(Turn.rad(-g.lean)).scale(GLASS_K / 16);
        return new Drawn("hydraglass", g.at, List.of(new Placed(SOLE, m), new Placed(CUP, m)), light, 0xFFFFFF, 0.38F);
    }

    /** From one way to another by turning, its length going along with it. */
    private static Vector3f swung(Vector3f a, Vector3f b, double k) {
        float la = a.length(), lb = b.length();
        return new Quaternionf().slerp(new Quaternionf().rotationTo(a, b), (float) k).transform(new Vector3f(a)).mul(Mth.lerp((float) k, la, lb) / la);
    }

    /** A straw's length from one point to another, half a pixel or so thick. */
    private static void rod(Puppet.Part p, Vector3f a, Vector3f b, List<Placed> out) {
        Vector3f d = new Vector3f(b).sub(a);
        out.add(new Placed(p, new Matrix4f().translate(a).rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(d).normalize())).scale(0.055F, d.length(), 0.055F)));
    }

    // ------------------------------------------------------------------ the Naga

    /** Its head a block and a fifth; two blocks and a half up. */
    static final float NAGA_K = 1.2F;

    /** Lying in its own coil, its head up out of the middle of it, swaying as they do; the coil never quite stops running. Going somewhere, it goes after its head, from side to side. */
    private static Posed naga(Who w, Act a, float t) {
        Body b = new Body("naga");
        double go = t >= Ofrenda.LENS ? 0 : Mth.clamp(late(x -> (double) w.act(x).walk(), t, 1) * 14, 0, 1), sway = Math.sin(t * 0.06), up = 1 - 0.75 * go, gone = walked(w, t) * 16 / NAGA_K;
        double back = a.anim().equals("flinch") ? settle(t - a.since(), 0, 8) * (1 - ramp(t - a.since(), 26, 44)) : 0;
        double yaw = 26 * glance(71, t, 63, 14) * (1 - back) - 0.5 * a.headYaw(), nod = 9 * glance(72, t, 77, 14);
        // the line it lies along, by the length from its head back
        Function<Double, Vector3f> line = s -> {
            double lift = 27 * up, rise = 34;
            Vector3f coil;
            if (s < rise) { double u = s / rise; coil = new Vector3f((float) (7 * sway * (1 - u) * (1 - u) + 3 * Math.sin(t * 0.06 - 1.3) * u * (1 - u)), (float) (16 - (lift + 5 * back) * (1 - smooth(u))), (float) ((-9 + 4 * back) * (1 - u) * (1 - u) + 9 * u * u + 5 * back * u * (1 - u))); }
            else {
                double c = (s - rise) / 20.5, r = 18 + 9 * ramp(c, 3.2, 5.4), crawl = 0.05 * Math.sin(t * 0.03) + 0.1 * ramp(c, 3, 5.4) * Math.sin(t * 0.11);
                coil = new Vector3f((float) (r * Math.sin(c + crawl) * ramp(c, 0, 0.9)), 16, (float) (9 + (r - 9) * ramp(c, 0, 0.9) * Math.cos(c + crawl) * 1 - 9 * ramp(c, 0, 0.9)));
            }
            Vector3f run = new Vector3f((float) (9 * Math.sin((s - gone) * 0.075) * Math.min(1, s / 26 + 0.15)), 16 - (float) (7 * Math.max(0, 1 - s / 20)), (float) (-10 + s * 0.94));
            return coil.lerp(run, (float) go);
        };
        Vector3f h = line.apply(0.0);
        b.put("head", h, new Quaternionf().rotationZYX(Turn.rad(4 * sway * up), Turn.rad(yaw * up + 14 * go * Math.sin(-gone * 0.075)), Turn.rad(4 + nod + 10 * back - 6 * Math.max(0, sway) * up)));
        if (blink(73, t, 88) < 0.35 || back > 0.2) b.hide("lids");
        for (int i = 0; i < 12; i++) {
            double s = 12.5 + i * 11.5;
            Vector3f e = line.apply(s - 5).sub(line.apply(s + 5));
            b.put("seg" + i, line.apply(s), look(e, new Vector3f(0, -1, 0.02F)));
            double thin = i < 6 ? 0.98 - 0.004 * i : 0.96 - 0.075 * (i - 5), swell = 1 + 0.025 * Math.sin(t * 0.05 - i * 0.7);
            b.stretch("seg" + i, thin * swell, thin * swell, 1);
        }
        return new Posed(b, Puppet.root(a.yaw(), NAGA_K), a.at(), t);
    }

    // ------------------------------------------------------------------ Azazel's Chariot

    /** Five blocks to the top of his wings, his face three up: over everybody (note 14: "in the middle of the crowd and bigger"). */
    static final float CHARIOT_K = 1.0F;

    /** In the crowd, his wings up behind him, hardly moving; "talk": his mouth, and nothing else; "spin": his face goes right round, and then on as in his own idle, for as long as it lasts. */
    private static Posed chariot(Who w, Act a, float t) {
        Body b = new Body("chariot");
        double own = 0, turn = 0, open = 0, k = 0;
        for (Doing x : doing(w, t)) {
            if (x.does.equals("spin")) { own += x.k * ramp(x.ticks, 26, 60); turn += x.k * (-14 * window(x.ticks, 0, 5, 5, 9) + 360 * ramp(x.ticks, 4, 30)); }
            if (x.does.equals("photo")) { open += x.k; k += x.k; }
        }
        double says = speaks(w.name(), t), mine = own, spun = turn + 38 * settle(k * 10, 0, 10), wide = 0.12 + 0.5 * open, flap = Math.sin(t * 0.085), lag = Math.sin(t * 0.085 - 0.9);
        b.clip("idle", t, n -> n.equals("ring") || n.equals("mask") ? mine : 0);
        b.act(n -> {
            if (n.equals("main")) return Turn.of(3 * Math.sin(t * 0.05), 5 * glance(81, t, 90, 20) - 0.4 * a.headYaw(), 0).move(0, 1.6 * Math.sin(t * 0.07) - 2 * says, 0);
            if (n.equals("mask")) return Turn.of(0, 0, spun).move(0, 0, -1.2 * says);
            // drawn in behind him and up: the crowd stands right beside him
            if (n.startsWith("wing_")) { double s = n.startsWith("wing_left") ? 1 : -1; return Turn.of(0, -s * (1 - wide) * 74, -s * ((1 - wide) * 26 + 5 * flap)); }
            if (n.startsWith("wingp")) return Turn.of(0, 0, (n.contains("left") || b.at(n, 0, 0, 0).x > 0 ? -1 : 1) * 4 * lag);
            return null;
        });
        b.stretch("mouth", 1, 1 + 0.75 * says, 1);
        return new Posed(b, Puppet.root(a.yaw(), CHARIOT_K), a.at(), t);
    }

    /** For tools/rig_strip.py: how far the two fists of the arm wrestle are from where they hold each other, blocks; how far each foot is off the floor, pixels. */
    static String probe(Who w, Bout b, float t) {
        Posed p = posed(w, b, t);
        if (w.name().equals("helvar")) return "helvar's fist off by " + String.format("%.2f", p.world("fore_R", 0, 0, 36).distanceTo(across(b, t)));
        if (!w.name().equals("orion") && !w.name().equals("enforcer")) return "";
        Man m = w.name().equals("orion") ? ORION : ENFORCER;
        Vector3f[] s = soles(m);
        return (w.act(t).anim().equals("wrestle") ? "his off by " + String.format("%.2f ", p.world(m.fore[0], m.palm.x, m.palm.y, m.palm.z).distanceTo(grip(b, t))) : "")
                + String.format("soles %.1f %.1f", 24 - p.body.at(m.shin[0], s[0].x, s[0].y, s[0].z).y, 24 - p.body.at(m.shin[1], s[1].x, s[1].y, s[1].z).y);
    }
}
