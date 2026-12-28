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

    /** How long after "GO!!!" this one has heard it (the singer on the clip's own beats). */
    public static int scramble(BandRole r) { return r.singer() ? 5 : 3 + r.ordinal() * 5 % 9; }

    private static final BossState[] ORDER = {BossState.P3_RETURN, BossState.P3_BLACKOUT, BossState.P3_SERENADE, BossState.P3_ASCEND, BossState.P3_VERDICT, BossState.P3_TOSS, BossState.P3_TO_CAR, BossState.P3_CRUSH, BossState.P3_SHOWCAR, BossState.P3_GO};
    private static final String[] OF = {"quiet", "gold", "serenade", "ascend", "verdict", "toss", "car", "crush", "showcar", "go"};

    /** One clock for all of it, from his turning round on. */
    public static float clock(BossState s, float t) {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i] == s) return t;
            t += at(OF[i] + ".end");
        }
        return -1;
    }

    /** A beat on that clock. */
    public static int when(String beat) {
        int c = at(beat);
        for (int i = 0; i < OF.length && !beat.startsWith(OF[i] + "."); i++) c += at(OF[i] + ".end");
        return c;
    }

    // ------------------------------------------------------------------ him

    public static Vec3 stand(BossState s, float t) {
        if (s == BossState.P3_SERENADE || s == BossState.P3_ASCEND) return new Vec3(0, high(clock(s, t)), 0);
        if (s != BossState.P3_RETURN) return Vec3.ZERO;
        float k = Mth.clamp((t - at("quiet.walk")) / (STEP * STEPS), 0, 1) * STEPS;
        // a step at a time: his weight comes down on each
        int i = (int) k;
        float f = k - i;
        return new Vec3(0, 0, FROM * (1 - (i + 0.35F * f + 0.65F * f * f * (3 - 2 * f)) / STEPS));
    }

    /** How far off the sand his own song has him: from his first word; a little down again as everything comes in to him; right up on the wings; and his fist shuts, and down. */
    private static double high(float c) {
        int sing = when("serenade.sing"), pick = when("serenade.pick"), last = when("serenade.last"), fist = when("ascend.fist"), down = when("ascend.down");
        if (c < sing || c >= down) return 0;
        double y = 0.8 * ramp(c, sing, sing + 60) + 0.7 * ramp(c, sing + 70, pick), up = Mth.clamp((c - last) / 11, 0, 1);
        y = Mth.lerp(ramp(c, pick + 4, last - 3), y, 0.9);
        y = Mth.lerp(1 - Math.pow(1 - up, 3), y, 3.1) + 0.11 * Math.sin((c - sing) * 0.12) * ramp(c, sing, sing + 40);
        double k = Mth.clamp((c - fist) / (double) (down - fist), 0, 1);
        return Math.max(0, y * (1 - k * k));
    }

    /** Which way he faces (a yaw; 0 is the stands across from the band). */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P3_RETURN -> 180 * (1 - ramp(t, 0, 12));
            case P3_TO_CAR -> 58 * ramp(t, at("car.in") + 12, at("car.stop")) - 40 * ramp(t, at("car.look"), at("car.look") + 12);
            case P3_CRUSH -> (18 + 16 * ramp(t, 0, 8)) * (1 - ramp(t, at("crush.lift") - 4, at("crush.lifted")));
            // (on "What are you WAITING for", not on the GO: he is asking THEM)
            case P3_GO -> 180 * ramp(t, at("go.turn"), at("go.turn") + 10);
            case P3_DANCE -> 180;
            default -> 0;
        };
    }

    /** How many of the eight banks of lights his steps have put out. */
    public static int out(float t) { return Mth.clamp((int) Math.floor((t - at("quiet.walk")) / STEP), 0, STEPS); }

    /** How dark it is: with his steps, then altogether; the fire lights it; his fist puts it out; and darker again for what the sky does to a car. */
    public static float night(BossState s, float t) {
        return switch (s) {
            case P3_RETURN -> 0.62F * out(t) / STEPS;
            case P3_BLACKOUT -> 0.62F + 0.38F * ramp(t, 0, 10);
            case P3_SERENADE -> Mth.lerp(ramp(t, at("serenade.last") - 1, at("serenade.last") + 3), Mth.lerp(ramp(t, at("serenade.pick"), at("serenade.last") - 6), Math.max(0.85F, 1 - t / 120 * 0.15F), 1), 0.22F);
            case P3_ASCEND -> t < at("ascend.word") - 4 ? Mth.lerp(ramp(t, at("ascend.fist"), at("ascend.fist") + 5), 0.22F, 0.85F) : Mth.lerp(ramp(t, at("ascend.word"), at("ascend.word") + 4), 0.85F, 0.26F);
            case P3_VERDICT -> Mth.lerp(ramp(t, 0, 30), 0.26F, 0.32F);
            case P3_TOSS -> 0.32F;
            case P3_TO_CAR -> Mth.lerp(ramp(t, 20, 60), 0.32F, 0.22F);
            case P3_CRUSH -> Mth.lerp(ramp(t, at("crush.fist") - 6, at("crush.fist") + 14), 0.22F, 0.6F);
            case P3_SHOWCAR -> Mth.lerp(ramp(t, 0, 8), 0.6F, 0.3F) + 0.14F * ramp(t, at("showcar.glow") - 8, at("showcar.glow"));
            case P3_GO -> Mth.lerp(ramp(t, 0, 10), 0.44F, 0.24F);
            default -> 0;
        };
    }

    /** The record's own strums (serenade.hit1 ..): how many of them, and the one the gold is all over him on. */
    public static final int HITS = 8;
    public static int hit(int i) { return at("serenade.hit" + i); }

    /** How far his song has got the gold over a bone: his hand on the first strum; up that arm; the other; his legs; his chest; and his face, before it opens its mouth. */
    public static float gold(BossState s, float t, String bone) {
        if (s == BossState.P3_BLACKOUT || s == BossState.P3_RETURN) return 0;
        if (s != BossState.P3_SERENADE) return 1;
        if (bone.startsWith("p3_guitar")) return 1;
        boolean right = bone.endsWith("_r") || bone.contains("_r_");
        if (bone.startsWith("hand_r")) return ramp(t, hit(1), hit(1) + 6);
        if (bone.startsWith("fore_r")) return 0.4F * ramp(t, hit(1) + 3, hit(1) + 14) + 0.6F * ramp(t, hit(2), hit(2) + 6);
        if (bone.startsWith("arm_r")) return ramp(t, hit(2) + 2, hit(2) + 12);
        if (bone.startsWith("arm_l") || bone.startsWith("fore_l") || bone.startsWith("hand_l")) return ramp(t, hit(3), hit(3) + 10);
        if (bone.startsWith("leg")) return ramp(t, hit(4) + (right ? 0 : 5), hit(4) + (right ? 10 : 15));
        return 0.25F * ramp(t, hit(3) + 4, hit(3) + 16) + 0.35F * ramp(t, hit(5), hit(5) + 10) + 0.4F * ramp(t, hit(6), hit(6) + 16);
    }

    /** The light that runs over him on each strum, 1 on it and gone in a second. */
    public static float ring(BossState s, float t) {
        if (s != BossState.P3_SERENADE) return 0;
        float r = 0;
        for (int i = 1; i <= HITS; i++) if (t >= hit(i)) r = Math.max(r, 1 - (t - hit(i)) / 18);
        return Math.max(0, r);
    }

    // ------------------------------------------------------------------ the house

    /**
     * How loud they are (0..1; AuraScene.noise). (2026-12-24, the user: "when he is playing, the whole crowd should be silent", "too loud for some things"): shut up with
     * one hand, and not a sound out of them while he plays; one roar for the wings, gone under his first line; and after that a house you can talk over.
     */
    public static float noise(BossState s, float t) {
        float c = clock(s, t);
        if (c < 0) return -1;
        float v = s == BossState.P3_RETURN ? 0.7F * (1 - ramp(t, at("quiet.still") - 3, at("quiet.still"))) : 0;
        v = to(c, "serenade.last", 2, 6, v, 0.85F);
        v = to(c, "serenade.last", 26, 62, v, 0);
        v = to(c, "ascend.word", 13, 19, v, 0.85F);
        v = to(c, "ascend.end", -10, 12, v, 0.34F);
        v = to(c, "crush.palm", 0, 20, v, 0.12F);
        v = to(c, "crush.bolt1", 0, 40, v, 0.4F);
        v = to(c, "crush.end", 4, 10, v, 0.8F);
        v = to(c, "showcar.burn", 0, 16, v, 0.42F);
        v = to(c, "showcar.stop", 2, 7, v, 0.8F);
        v = to(c, "showcar.line", -12, -1, v, 0.24F);
        v = to(c, "showcar.glow", 2, 8, v, 0.8F);
        v = to(c, "showcar.smudge", -10, 14, v, 0.3F);
        v = to(c, "go.turn", -4, 6, v, 0.05F);
        return to(c, "go.go", 12, 18, v, 0.85F);
    }

    /** From {@code v} to {@code want}, between {@code from} and {@code till} ticks after a beat. */
    private static float to(float c, String beat, int from, int till, float v, float want) { return Mth.lerp(ramp(c, when(beat) + from, when(beat) + till), v, want); }

    /** How far out of their minds they are, by the look of them (AuraCrowd.wild): how many of them are up at any one time, and never none while he is being cheered. */
    public static float wild(BossState s, float t) {
        if (!on(s)) return 0;
        float c = clock(s, t), v = to(c, "serenade.last", 0, 4, 0, 1);
        v = to(c, "ascend.band", -14, 16, v, 0);
        v = to(c, "ascend.word", 0, 4, v, 1);
        v = to(c, "ascend.end", 4, 30, v, 0.5F);
        v = to(c, "crush.palm", 0, 16, v, 0);
        v = to(c, "crush.bolt1", 0, 30, v, 0.55F);
        v = to(c, "crush.open", 0, 6, v, 0.9F);
        v = to(c, "crush.end", 0, 4, v, 1);
        v = to(c, "showcar.launch", 0, 14, v, 0.6F);
        v = to(c, "showcar.stop", 0, 4, v, 1);
        v = to(c, "showcar.smudge", -10, 20, v, 0.6F);
        v = to(c, "go.turn", -2, 8, v, 0);
        return to(c, "go.go", 0, 5, v, 1);
    }

    /** How much of a song it is to them: side to side with it, all of them together (AuraCrowd.sway); their arms up in it once the wings are out. */
    public static float sway(BossState s, float t) {
        if (!on(s)) return 0;
        float c = clock(s, t), v = to(c, "serenade.hit3", 0, 40, 0, 0.5F);
        v = to(c, "serenade.pick", 0, 12, v, 0);
        v = to(c, "ascend.band", -12, 18, v, 1);
        return to(c, "ascend.fist", 0, 5, v, 0);
    }

    /** Where in the stands they are on their feet with their arms in the air as it goes by (radians, atan2(z, x)): after his car; or none of them (NaN). */
    public static float crest(BossState s, float t) {
        if (s != BossState.P3_SHOWCAR || t < at("showcar.launch") || t > at("showcar.stop")) return Float.NaN;
        Car car = car(s, t);
        return car == null ? Float.NaN : (float) Math.atan2(car.mid().z, car.mid().x);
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
    public static final Vec3 HELD = new Vec3(-1.7, 3.88, 0.35), BALL = new Vec3(-1.5, 3.2, 0.36), PALM = new Vec3(-1.15, 1.86, 1.8), TOP = new Vec3(0.2, 12.5, -5.5);
    public static final Vec3 DOWN = new Vec3(0, MID, -6.4);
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
            // and his hand shuts, and there is nothing to see but what is coming out of it
            float in = 1 - 0.95F * ramp(t, at("crush.fist") - 1, at("crush.fist") + 4);
            return new Car(at.add(0, up - 0.28 * (1 - in), 0), -90, TURNED[5] + ramp(t, palm + 6, palm + 16) * 180, 0, z[0] * in, z[1] * in, z[2] * in, false);
        }
        // straight up out of his hand, and there it stays; and every bolt puts something on it: its length, its width, its height, and all of it
        int hang = at("crush.hang"), drop = at("crush.drop");
        double u = 1 - Math.pow(1 - Mth.clamp((t - flick) / (double) (hang - flick), 0, 1), 2.2);
        Vec3 over = PALM.lerp(TOP, u).add(0, t > hang ? 0.16 * Math.sin((t - hang) * 0.17) : 0, 0);
        float turn = 1080 * (1 - (float) Math.pow(1 - Mth.clamp((t - flick) / (open + 4F - flick), 0, 1), 2)), spin = TURNED[5] + 180;
        float in = 0.05F + 0.95F * ramp(t, flick, flick + 5);
        if (t < unfold) return new Car(over, turn, spin + 26 * (t - flick), 0, z[0] * in, z[1] * in, z[2] * in, false);
        float k = ramp(t, unfold, open);
        float[] on = new float[4];
        for (int i = 0; i < 4; i++) on[i] = back(Mth.clamp((t - at("crush.bolt" + (i + 1))) / 5, 0, 1));
        float deep = Mth.lerp(on[0], z[2], 1), wide = Mth.lerp(on[1], z[0], 1), high = Mth.lerp(on[3], Mth.lerp(on[2], z[1], 0.62F), 1), jump = t < open ? 0 : 0.16F * (float) Math.exp(-(t - open) * 0.3);
        float left = Mth.wrapDegrees(spin + 26 * (unfold - flick)) * (1 - ramp(t, unfold, unfold + 12));
        // its nose down at us; a dip as its engine takes
        float nose = 17 * k + (t >= at("crush.lamps") ? 5 * Mth.sin((t - at("crush.lamps")) * 0.55F) * (float) Math.exp(-(t - at("crush.lamps")) * 0.1) : 0), roll = 6 * Mth.sin((t - open) * 0.12F) * k;
        if (t < drop) return new Car(over, turn, nose + left, roll, wide + jump, high + jump, deep + jump, true);
        float fall = Mth.clamp((t - drop) / (end - drop), 0, 1), f2 = fall * fall;
        return new Car(over.lerp(DOWN, f2), 90 * ramp(fall, 0.1F, 0.9F), nose + 24 * Mth.sin(fall * Mth.PI) - nose * f2, roll * (1 - fall), 1, 1, 1, true);
    }

    /** How far out from him it goes, from where it lands to his hand. */
    private static final double[] WIDE = {6.4, 6.4, 9.2, 11.6, 11.8, 10.4, 7.6, 4.45, 3.4};

    private static Vec3 track(double g) {
        double x = Mth.clamp(g, 0, 0.99999) * (WIDE.length - 3), a = Math.toRadians(180 + g * 501.8);
        int i = (int) x;
        double r = Mth.catmullrom((float) (x - i), (float) WIDE[i], (float) WIDE[i + 1], (float) WIDE[i + 2], (float) WIDE[i + 3]);
        return new Vec3(Math.sin(a) * r, 0, Math.cos(a) * r);
    }

    /** How far round it is: a standing start, flat out, and all of it scrubbed off sideways. */
    private static double round(float t) {
        int go = at("showcar.launch"), stop = at("showcar.stop");
        double k = Mth.clamp((t - go) / (stop - go), 0, 1), up = 0.2, off = 0.3, all = 1 - up / 2 - off / 2;
        return (k < up ? k * k / (2 * up) : k < 1 - off ? k - up / 2 : all - (1 - k) * (1 - k) / (2 * off)) / all;
    }

    /** How far out its tail hangs (degrees), at tick {@code t} of P3_SHOWCAR. */
    private static float slip(float t) { return 52 * ramp(t, at("showcar.launch") + 3, at("showcar.launch") + 17) + 5 * Mth.sin(t * 0.31F) * ramp(t, at("showcar.launch") + 10, at("showcar.launch") + 26); }

    /** Down behind him; its tyres lit where it stands, its tail wagging; round him sideways, its nose in and its tail out, once and nearly a half; round itself, and its mark. */
    private static Car drift(float t) {
        int go = at("showcar.launch"), spin = at("showcar.spin"), stop = at("showcar.stop");
        float bump = t < 14 ? (float) Math.exp(-t * 0.22) * Mth.cos(t * 0.9F) : 0;
        if (t < go) {
            float hot = ramp(t, at("showcar.burn"), at("showcar.burn") + 4);
            return new Car(DOWN.add(0.12 * hot * Math.sin(t * 2.3), -0.16 * Math.max(0, bump) + 0.02 * hot * Math.sin(t * 5), 0), 90 + 9 * hot * Mth.sin((t - at("showcar.burn")) * 0.55F), 3F * bump - 2.6F * hot, 1.5F * hot * Mth.sin(t * 1.9F), 1, 1, 1, true);
        }
        float settle = t >= stop ? (float) Math.exp(-(t - stop) * 0.14) * Mth.cos((t - stop) * 0.55F) : 0;
        if (t >= stop) return new Car(STOP.add(0, MID, 0), 180 + 3 * settle, 1.5F * settle, 7F * settle, 1, 1, 1, true);
        Vec3 at = travelled(t);
        float yaw = heading(travelled(t + 0.2F).subtract(travelled(t - 0.2F))) - slip(t), squat = -3.4F * (1 - ramp(t, go + 8, go + 26));
        if (t > spin) {
            float from = heading(travelled(spin + 0.2F).subtract(travelled(spin - 0.2F))) - slip(spin), left = Mth.positiveModulo(from - 180, 360) + 360, q = (t - spin) / (stop - spin);
            yaw = from - left * (1 - (float) Math.pow(1 - q, 1.7));
        }
        return new Car(at.add(0, MID, 0), yaw, squat, (6.5F + 1.2F * Mth.sin(t * 0.9F)) * ramp(t, go + 3, go + 14), 1, 1, 1, true);
    }

    /** Where on the sand it is at tick {@code t} of P3_SHOWCAR. */
    private static Vec3 travelled(float t) {
        double g = round(t);
        return track(g).lerp(STOP, ramp((float) g, 0.9F, 1));
    }

    /** Its front wheels (degrees, + left) and how far its back ones have turned (radians): held against the slide, and spinning a great deal faster than it is going. */
    public static float steer(BossState s, float t) {
        if (s != BossState.P3_SHOWCAR) return s == BossState.P3_GO || s == BossState.P3_DANCE ? -24 : 0;
        int stop = at("showcar.stop");
        return t >= stop ? -24 : -0.62F * slip(t) + 24 * Mth.sin(t * 0.8F) * ramp(t, at("showcar.burn"), at("showcar.burn") + 4) * (1 - ramp(t, at("showcar.launch"), at("showcar.launch") + 6));
    }

    public static float spun(BossState s, float t, boolean back) {
        if (s != BossState.P3_SHOWCAR) return 0;
        int on = at(back ? "showcar.burn" : "showcar.launch"), stop = at("showcar.stop");
        float d = Mth.clamp(t, on, stop) - on, v = back ? 2.6F : 1.7F;
        return v * (d < 8 ? d * d / 16 : d - 4);
    }

    /** Its lamps are lit, its engine is running. */
    public static boolean runs(BossState s, float t) { return s == BossState.P3_CRUSH && t >= at("crush.lamps") || s == BossState.P3_SHOWCAR || s == BossState.P3_GO; }

    /** The Skyline's purple is on. */
    public static boolean glows(BossState s, float t) { return s == BossState.P3_SHOWCAR && t >= at("showcar.glow") || s == BossState.P3_GO || s == BossState.P3_DANCE; }

    /** What is left of the old van on the sand: {x, y, z, yaw, tip}, or null. */
    public static double[] bumper(BossState s, float t) {
        int off = at("car.bumper");
        if (s != BossState.P3_CRUSH && (s != BossState.P3_SHOWCAR || t > 34) && (s != BossState.P3_TO_CAR || t < off)) return null;
        double yaw = Math.toRadians(CROOKED);
        Vec3 nose = PARKED.add(new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).scale(2.78));
        float d = s == BossState.P3_TO_CAR ? t - off : 1000;
        // one end lets go, then the other; it lands on its edge, thinks about it, and lies down
        double fall = Math.min(1, d * d / 30.0), tip = d < 6 ? -34 * fall : d < 12 ? -34 * (1 - (d - 6) / 6) : 0;
        double lie = 90 * ramp(d, 16, 22);
        // (and the new one comes down, and that is the last anybody sees of it)
        if (s == BossState.P3_SHOWCAR && t > 1) { double q = t - 1; return new double[]{nose.x - 0.5 * q, 0.06 + Math.max(0, 0.82 * q - 0.03 * q * q), nose.z + 0.34 * q, CROOKED + 23 * q, 31 * q, 90 + 17 * q}; }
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
