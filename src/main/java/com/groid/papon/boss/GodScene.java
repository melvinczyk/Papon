package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;


/**
 * Scene 4 of docs/FIGHT_CUTSCENES_HANDOFF.md, from the guitar in his fist (BossState.P3_RETURN) to "GO!!!" (P3_GO), as a function of its tick, for the game's two
 * sides, the drawn clip and the critic: where he is, which way he is turned, how far the gold has got over him, and where his car is and what shape it is in.
 * Places are the bowl's own (blocks from the middle of the sand, the band at -z), beats gen_boss_voice's (quiet.*, gold.*, serenade.*, car.*, crush.*, showcar.*, go.*).
 */
public final class GodScene {
    private GodScene() {}

    /** Where he takes the guitar off the singer (PaponBossEntity.wakeSpot), and the eight steps back from there. */
    public static final double FROM = -12.8;
    public static final int STEP = 12, STEPS = 8;

    public static int at(String beat) { return VoiceLines.beat(beat, 100000); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    public static boolean on(BossState s) {
        return switch (s) {
            case P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_VERDICT, P3_TOSS, P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO -> true;
            default -> false;
        };
    }

    // ------------------------------------------------------------------ him

    public static Vec3 stand(BossState s, float t) {
        if (s != BossState.P3_RETURN) return Vec3.ZERO;
        float k = Mth.clamp((t - at("quiet.walk")) / (STEP * STEPS), 0, 1) * STEPS;
        // a step at a time: his weight comes down on each
        int i = (int) k;
        float f = k - i;
        return new Vec3(0, 0, FROM * (1 - (i + 0.35F * f + 0.65F * f * f * (3 - 2 * f)) / STEPS));
    }

    /** Which way he faces (a yaw; 0 is the stands across from the band). */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P3_RETURN -> 180 * (1 - ramp(t, 0, 12));
            case P3_TO_CAR -> 58 * ramp(t, at("car.in") + 12, at("car.stop")) - 40 * ramp(t, at("car.look"), at("car.look") + 12);
            case P3_CRUSH -> (18 + 16 * ramp(t, 0, 8)) * (1 - ramp(t, at("crush.lift") - 4, at("crush.lifted")));
            case P3_GO -> 180 * ramp(t, at("go.go") - 2, at("go.go") + 4);
            case P3_DANCE -> 180;
            default -> 0;
        };
    }

    /** How many of the eight banks of lights his steps have put out. */
    public static int out(float t) { return Mth.clamp((int) Math.floor((t - at("quiet.walk")) / STEP), 0, STEPS); }

    /** How dark it is: with his steps, then altogether; the stage lights come up a little for the car. */
    public static float night(BossState s, float t) {
        return switch (s) {
            case P3_RETURN -> 0.62F * out(t) / STEPS;
            case P3_BLACKOUT -> 0.62F + 0.38F * ramp(t, 0, 10);
            case P3_SERENADE -> Math.max(0.85F, 1 - t / 120 * 0.15F);
            case P3_ASCEND, P3_VERDICT, P3_TOSS -> 0.82F;
            case P3_TO_CAR -> Mth.lerp(ramp(t, 20, 60), 0.82F, 0.5F);
            case P3_CRUSH, P3_SHOWCAR -> 0.5F;
            case P3_GO -> Mth.lerp(ramp(t, 0, 10), 0.5F, 0.72F);
            default -> 0;
        };
    }

    /** How far the gold has got on a bone: the first note his hand, the second up the arm and across him, the third his face. */
    public static float gold(BossState s, float t, String bone) {
        if (s != BossState.P3_BLACKOUT) return 1;
        float n1 = at("gold.note1"), n2 = at("gold.note2"), n3 = at("gold.note3");
        boolean right = bone.endsWith("_r") || bone.contains("_r_");
        if (bone.startsWith("hand_r")) return ramp(t, n1, n1 + 8);
        if (bone.startsWith("fore_r")) return 0.45F * ramp(t, n1 + 3, n1 + 14) + 0.55F * ramp(t, n2, n2 + 5);
        if (bone.startsWith("arm_r")) return ramp(t, n2 + 2, n2 + 10);
        if (bone.startsWith("arm_l") || bone.startsWith("fore_l") || bone.startsWith("hand_l")) return ramp(t, n2 + 14, n2 + 24);
        if (bone.startsWith("leg")) return ramp(t, n2 + (right ? 10 : 16), n2 + (right ? 20 : 26));
        if (bone.startsWith("p3_guitar")) return 1;
        return 0.5F * ramp(t, n2 + 8, n2 + 24) + 0.5F * ramp(t, n3, n3 + 12);
    }

    /** The light that runs over him on each note, 1 on it and gone in a second. */
    public static float ring(BossState s, float t) {
        if (s != BossState.P3_BLACKOUT) return 0;
        float r = 0;
        for (String n : new String[]{"gold.note1", "gold.note2", "gold.note3"}) if (t >= at(n)) r = Math.max(r, 1 - (t - at(n)) / 22);
        return Math.max(0, r);
    }

    // ------------------------------------------------------------------ his car

    /** The middle of it (the van's is .85 over its wheels), its turns, its three sizes, and whether it is the Skyline. */
    public record Car(Vec3 mid, float yaw, float pitch, float roll, float wide, float high, float deep, boolean sky) {
        /** Its wheels are on the sand. */
        public Vec3 foot() { return mid.add(0, -MID, 0); }
    }

    public static final double MID = 0.85;
    /** Where the old van gives up, and where the Skyline stops: its nose to the band, at his right hand. */
    public static final Vec3 PARKED = new Vec3(-3.5, 0, 1.5), STOP = new Vec3(-2.75, 0, 3.5);
    private static final float CROOKED = -58;
    /** Over his head in one hand; in his palm; the top of the way over his shoulder; where it comes down (tools/fight_body.py prints where his fist is). */
    public static final Vec3 HELD = new Vec3(-1.7, 3.88, 0.35), BALL = new Vec3(-1.5, 3.2, 0.36), PALM = new Vec3(-1.15, 1.86, 1.8);
    private static final Vec3 TOP = new Vec3(0.6, 7.4, -7.5), DOWN = new Vec3(0, MID, -6.4);
    private static final Vec3[] ROAD = {new Vec3(-37, 0, 0), new Vec3(-32, 0, 0), new Vec3(-22, 0, 0.3), new Vec3(-13, 0, 3.6), new Vec3(-7.6, 0, 3.1), PARKED, new Vec3(0.5, 0, 0)};
    /** What each drum leaves of it: across, up, along. */
    private static final float[][] FOLDS = {{1, 1, 1}, {1, 0.92F, 0.62F}, {0.95F, 0.58F, 0.55F}, {0.56F, 0.56F, 0.36F}, {0.36F, 0.4F, 0.2F}, {0.23F, 0.28F, 0.1F}};
    /** How far it rolls over in his fist with each. */
    private static final float[] TURNED = {0, 16, 42, 80, 118, 160};

    private static Vec3 road(double u) {
        double x = Mth.clamp(u, 0, 0.99999) * (ROAD.length - 3);
        int i = (int) x;
        double f = x - i;
        Vec3 a = ROAD[i], b = ROAD[i + 1], c = ROAD[i + 2], d = ROAD[i + 3];
        return new Vec3(Mth.catmullrom((float) f, (float) a.x, (float) b.x, (float) c.x, (float) d.x), 0, Mth.catmullrom((float) f, (float) a.z, (float) b.z, (float) c.z, (float) d.z));
    }

    /** How far along the old van has got: it runs on three cylinders and nearly dies twice. */
    private static double driven(float t) {
        double u = Mth.clamp((t - at("car.in")) / (double) (at("car.stop") - at("car.in")), 0, 1);
        return Mth.clamp(1 - Math.pow(1 - u, 1.55) + 0.016 * Math.sin(u * 25) * (1 - u) * Math.min(1, u * 6), 0, 1);
    }

    private static float heading(Vec3 d) { return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90; }

    private static float back(float k) { float v = k - 1; return 1 + 2.2F * v * v * v + 1.2F * v * v; }

    /** The car at tick {@code t}, or null while there is none to see. */
    public static Car car(BossState s, float t) {
        switch (s) {
            case P3_TO_CAR -> {
                int in = at("car.in"), stop = at("car.stop");
                if (t < in) return null;
                Vec3 p = road(driven(t)), q = road(Math.min(1, driven(t) + 0.004));
                float yaw = q.distanceToSqr(p) < 1e-8 ? CROOKED : heading(q.subtract(p)), end = t - stop;
                yaw = Mth.rotLerp(ramp(t, stop - 14, stop), yaw, CROOKED);
                float rattle = t < stop ? 1.1F * Mth.sin(t * 2.6F) : 1.4F * Mth.sin(end * 2.4F) * Math.max(0, 1 - end / 26);
                // it stands on its nose as it stops, and rocks
                float dive = end < -4 ? -2.2F * Mth.sin((t - in) * 0.36F) : end < 0 ? 5F * (end + 4) / 4 : 5F * Mth.cos(end * 0.55F) * (float) Math.exp(-end * 0.11);
                return new Car(p.add(0, MID, 0), yaw, dive, rattle, 1, 1, 1, false);
            }
            case P3_CRUSH -> { return crush(t); }
            case P3_SHOWCAR -> { return drift(t); }
            case P3_GO, P3_DANCE -> { return drift(10000); }
            default -> { return null; }
        }
    }

    private static Car crush(float t) {
        int lift = at("crush.lift"), lifted = at("crush.lifted"), palm = at("crush.palm"), flick = at("crush.flick"), unfold = at("crush.unfold"), open = at("crush.open"), end = at("crush.end");
        if (t < lift) {
            // under each pat of his hand it goes down on its springs
            float low = 0;
            for (String b : new String[]{"crush.upgrade"}) for (int d : new int[]{11, 27}) { float q = t - at(b) - d; if (q >= 0) low = Math.max(low, (float) Math.exp(-q * 0.3) * Mth.cos(q * 0.9F)); }
            return new Car(PARKED.add(0, MID - 0.06 * low, 0), CROOKED, 1.5F * low, -2.5F * low, 1, 1, 1, false);
        }
        if (t < palm - 8) {
            float k = ramp(t, lift, lifted);
            int f = 0;
            for (int i = 1; i <= 5; i++) if (t >= at("crush.fold" + i)) f = i;
            float in = f == 0 ? 1 : Mth.clamp((t - at("crush.fold" + f) + 1) / 3F, 0, 1);
            float[] a = FOLDS[Math.max(0, f - 1)], b = FOLDS[f];
            float w = Mth.lerp(in, a[0], b[0]), h = Mth.lerp(in, a[1], b[1]), d = Mth.lerp(in, a[2], b[2]), turn = Mth.lerp(in, TURNED[Math.max(0, f - 1)], TURNED[f]);
            // it sits on his fist: the smaller it is, the lower its middle
            Vec3 held = BALL.lerp(HELD, Mth.clamp((h - 0.28) / 0.72, 0, 1));
            Vec3 at = PARKED.add(0, MID, 0).lerp(held, k).add(0, 0, -Math.sin(Math.PI * k) * 0.3);
            return new Car(at, Mth.rotLerp(k, CROOKED, -90), 12 * (float) Math.sin(Math.PI * k) + turn, -7 * k + (f == 0 ? 0 : 5 * Mth.sin(f * 2.2F)), w, h, d, false);
        }
        float[] z = FOLDS[5];
        if (t < flick) {
            Vec3 at = BALL.lerp(PALM, ramp(t, palm - 8, palm));
            float up = t > palm + 6 && t < palm + 16 ? Mth.sin((t - palm - 6) / 10 * Mth.PI) * 0.35F : 0;         // it weighs nothing: he tosses it once
            return new Car(at.add(0, up, 0), -90, TURNED[5] + ramp(t, palm + 6, palm + 16) * 180, 0, z[0], z[1], z[2], false);
        }
        // over his shoulder: quick, then the whole bowl slows down with it
        float w = t < unfold ? 0.55F * Mth.clamp((t - flick) / (unfold - flick), 0, 1) : t < open ? 0.55F + 0.45F * (t - unfold) / (open - unfold) : 1;
        double u = w;
        Vec3 over = PALM.scale((1 - u) * (1 - u)).add(new Vec3(-0.6, 8.6, -2.4).scale(2 * u * (1 - u))).add(TOP.scale(u * u));
        float spin = TURNED[5] + 180 + 620 * Math.min(1, (t - flick) / (unfold - flick));
        if (t < unfold) return new Car(over, -90, spin, 0, z[0], z[1], z[2], false);
        float k = Mth.clamp((t - unfold) / (open - unfold), 0, 1), slow = 1 - (1 - k) * (1 - k);
        // the last of the turns, always onto its wheels
        float left = Mth.wrapDegrees(spin);
        float pitch = left * (1 - slow) - 360 * (1 - slow);
        float wide = Mth.lerp(back(Mth.clamp((k - 0.28F) / 0.42F, 0, 1)), z[0], 1), high = Mth.lerp(back(Mth.clamp((k - 0.5F) / 0.5F, 0, 1)), z[1], 1), deep = Mth.lerp(back(Mth.clamp(k / 0.55F, 0, 1)), z[2], 1);
        Car first = drift(0);
        float turn = Mth.lerp(slow, -90, first.yaw);
        if (t < open) return new Car(over, turn, pitch, 14 * Mth.sin(k * Mth.PI), wide, high, deep, true);
        float fall = Mth.clamp((t - open) / (end - open), 0, 1);
        return new Car(TOP.lerp(DOWN, fall * fall), first.yaw, 0, first.roll * fall, 1, 1, 1, true);
    }

    /** Down sideways behind him, and round him once and a bit, its tail out, onto its mark. */
    private static Car drift(float t) {
        int stop = at("showcar.stop");
        float k = Mth.clamp(t / stop, 0, 1), go = k < 0.75F ? k * 1.142F : 1 - (1 - k) * (1 - k) * 2.29F;
        double a = Math.toRadians(180 + go * (360 + 180 - 38.2)), r = Mth.lerp(ramp(go, 0.35F, 1), 6.4F, 4.45F);
        Vec3 at = new Vec3(Math.sin(a) * r, 0, Math.cos(a) * r), way = new Vec3(Math.cos(a), 0, -Math.sin(a));
        if (k >= 1) at = STOP;
        else at = at.lerp(STOP, ramp(k, 0.9F, 1));
        // its nose in toward him by this much more than the way it goes; at the end all the way round, to the band
        float yaw = heading(way) + 46;
        yaw = Mth.rotLerp(ramp(k, 0.8F, 1), yaw, 180);
        float bump = t < 14 ? (float) Math.exp(-t * 0.22) * Mth.cos(t * 0.9F) : 0, settle = t >= stop ? (float) Math.exp(-(t - stop) * 0.16) * Mth.cos((t - stop) * 0.6F) : 0;
        return new Car(at.add(0, MID - 0.1 * Math.max(0, bump), 0), yaw, 2.5F * bump, t > stop ? -5.5F * settle : -5.5F * ramp(k, 0, 0.1F), 1, 1, 1, true);
    }

    /** The Skyline's purple is on. */
    public static boolean glows(BossState s, float t) { return s == BossState.P3_SHOWCAR && t >= at("showcar.glow") || s == BossState.P3_GO || s == BossState.P3_DANCE; }

    /** What is left of the old van on the sand: {x, y, z, yaw, tip}, or null. */
    public static double[] bumper(BossState s, float t) {
        int off = at("car.bumper");
        if (s != BossState.P3_CRUSH && s != BossState.P3_SHOWCAR && s != BossState.P3_GO && (s != BossState.P3_TO_CAR || t < off)) return null;
        double yaw = Math.toRadians(CROOKED);
        Vec3 nose = PARKED.add(new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).scale(2.78));
        float d = s == BossState.P3_TO_CAR ? t - off : 1000;
        // one end lets go, then the other; it lands on its edge, thinks about it, and lies down
        double fall = Math.min(1, d * d / 30.0), tip = d < 6 ? -34 * fall : d < 12 ? -34 * (1 - (d - 6) / 6) : 0;
        double lie = 90 * ramp(d, 16, 22);
        return new double[]{nose.x, 0.42 * (1 - fall) + 0.06, nose.z, CROOKED, tip, lie};
    }

    /** The requinto on its way back to the singer (BossProp.toss flies it the same arc): {x, y, z, its turn}, or null. */
    public static double[] guitar(float t) {
        int from = at("toss.throw"), n = at("toss.catch") - from;
        double k = t - from;
        if (k < 0 || k > n) return null;
        Vec3 a = new Vec3(-0.6, 3.1, -0.6), b = new Vec3(0, 2.1, -15.4);
        return new double[]{Mth.lerp(k / n, a.x, b.x), a.y + (b.y - a.y) * k / n + 0.025 * k * (n - k), Mth.lerp(k / n, a.z, b.z), k * 38};
    }

    /** The bowl's own lights are out (the stands are only shapes); 1 with his spotlight, less as the lighters come up. */
    public static float dark(BossState s, float t) {
        return s == BossState.P3_RETURN ? out(t) / (float) STEPS : s == BossState.P3_BLACKOUT ? 1 : s == BossState.P3_SERENADE ? 1 - ramp(t, 40, 200) : 0;
    }

    /** The tumbleweed: from one gate across the light to the other. {x, y, z, turn} or null. */
    public static double[] weed(BossState s, float t) {
        int from = at("gold.weed");
        if (s != BossState.P3_BLACKOUT || t < from - 14 || t > from + 92) return null;
        double k = (t - from) / 70.0, x = -9.5 + 15.5 * k, hop = Math.abs(Math.sin(k * 9.2)) * 0.55 * (0.6 + 0.4 * Math.sin(k * 21));
        return new double[]{x, 0.42 + Math.max(0, hop), 3.4 - 0.9 * k + 0.25 * Math.sin(k * 7), Math.toDegrees(x / 0.42)};
    }
}
