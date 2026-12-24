package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 5 of docs/FIGHT_CUTSCENES_HANDOFF.md, from the blow that opens his scar (BossState.P4_FALL) to the moon (P4_THRONE), as a function of its tick, for the game's two
 * sides, the drawn clip and the critic: where he is and which way he is turned. What he remembers stands in smoke along a line beside the way he walks ({@link #along};
 * client/TaleFx has who, and when). Places are the bowl's own (blocks from the middle of the sand, the band at -z), beats gen_boss_voice's (p4.*).
 */
public final class TaleScene {
    private TaleScene() {}

    /** Where he comes down and gets up; where he looks at his throne from, and the walk along his memories starts; under the moon. */
    public static final Vec3 DOWN = new Vec3(4, 0, 2), HEAD = new Vec3(10, 0, -2.5), MOON = new Vec3(0, 0, 1);
    /** The way he walks past them, and the side of it they stand on (away from us). */
    private static final double UX = -0.912, UZ = 0.410;
    /** How far along it he has got at each stop: past the stone, by the warrior, by the gates, before the city. */
    private static final double STONE = 4.6, WARRIOR = 9.2, SEA = 13.4, GATES = 16.4;
    /** Which way that is (a yaw), and which way they face to face us. */
    public static final float WALK = 65.8F, FRONT = -24.2F;

    public static int at(String beat) { return VoiceLines.beat("p4." + beat, 100000); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    public static boolean on(BossState s) { return s == BossState.P4_FALL || s == BossState.P4_RISEUP || s == BossState.P4_IGNIS || s == BossState.P4_PROPHECY || s == BossState.P4_THRONE; }

    /** A place by his walk: {@code s} blocks along it, {@code off} beyond it (into the smoke). */
    public static Vec3 along(double s, double off) { return new Vec3(HEAD.x + UX * s - UZ * off, 0, HEAD.z + UZ * s + UX * off); }

    /** A walk from beat to beat: into it and out of it over half a second, one pace between. */
    private static double walked(float t, String go, String stop) {
        double a = at(go), n = at(stop) - a, e = 10, k = Mth.clamp(t - a, 0, n), v = 1 / (n - e);
        return k < e ? v * k * k / (2 * e) : k > n - e ? 1 - v * (n - k) * (n - k) / (2 * e) : v * (k - e / 2);
    }

    public static boolean walking(BossState s, float t) {
        return s == BossState.P4_PROPHECY ? in(t, "go1", "stop1") || in(t, "go2", "stop2") || in(t, "go3", "stop3") : s == BossState.P4_THRONE && (in(t, "go4", "stop4") || in(t, "go5", "stop5"));
    }

    private static boolean in(float t, String a, String b) { return t >= at(a) && t < at(b); }

    public static Vec3 stand(BossState s, float t) {
        switch (s) {
            case P4_FALL -> {
                // thrown flat, away from us and across; down, and a skid
                float land = at("land"), k = Mth.clamp(t / land, 0, 1), q = Mth.clamp((t - land) / 10, 0, 1);
                Vec3 from = new Vec3(-3.5, 0, 6.5), hit = DOWN.add(-1.9, 0, 1.15);
                return t <= land ? from.lerp(hit, 1 - (1 - k) * (1 - k)).add(0, Math.sin(k * Math.PI) * 3.2, 0) : hit.lerp(DOWN, 1 - (1 - q) * (1 - q));
            }
            case P4_PROPHECY -> {
                if (t < at("go2")) return DOWN.lerp(HEAD, walked(t, "go1", "stop1"));
                return along(t < at("go3") ? STONE * walked(t, "go2", "stop2") : Mth.lerp(walked(t, "go3", "stop3"), STONE, WARRIOR), 0);
            }
            case P4_THRONE -> {
                if (t >= at("moon")) return MOON;                                     // (a cut away from him: the moon)
                return along(t < at("go5") ? Mth.lerp(walked(t, "go4", "stop4"), WARRIOR, SEA) : Mth.lerp(walked(t, "go5", "stop5"), SEA, GATES), 0);
            }
            default -> { return DOWN; }
        }
    }

    /** Which way he faces (a yaw; 0 is the stands across from the band): he always goes round the same way, and never walks but the way he looks. */
    public static float yaw(BossState s, float t) {
        switch (s) {
            case P4_PROPHECY -> {
                float a = turn(t, at("go1") - 6, 0, -126.9F), throne = -204;
                a = then(a, t, at("throne_look") - 4, 18, throne);
                a = then(a, t, at("carved") - 12, 18, WALK - 360);
                return then(a, t, at("coupon_out") - 18, 18, -338);
            }
            case P4_THRONE -> {
                if (t >= at("moon")) return -360 + 180 * ramp(t, at("moon") + 6, at("moon") + 34);
                float a = turn(t, at("go4") - 8, -338, WALK - 360);
                a = then(a, t, at("stop5") - 4, 24, -238);                             // the city: most of his back to us
                return then(a, t, at("mistake") - 14, 20, -360);
            }
            default -> { return 0; }
        }
    }

    private static float turn(float t, float at, float from, float to) { return Mth.lerp(ramp(t, at, at + 16), from, to); }

    private static float then(float a, float t, float at, float ticks, float to) { return Mth.lerp(ramp(t, at, at + ticks), a, to); }

    /** The mist (0..1) and the night, both the moon's: until it is up he tells it in daylight. */
    public static float fog(BossState s, float t) { return s == BossState.P4_THRONE ? ramp(t, at("moon"), at("moon") + 100) : 0; }

    public static float night(BossState s, float t) { return s != BossState.P4_THRONE ? 0 : t >= at("moonlit") ? 0.92F : 0.7F * ramp(t, at("moon") + 16, at("moonlit")); }

    /** Where Ignis's head comes down. */
    public static final Vec3 LANDS = DOWN.add(-1.2, 0, 4.5);

    /** The coupon is in his hand. */
    public static boolean coupon(BossState s, float t) { return s == BossState.P4_PROPHECY && t >= at("coupon_out") + 12 && t < at("coupon_away") + 8; }

    // ------------------------------------------------------------------ the figures (client/TaleFx draws them; the sounds go by them)

    /** Ignis: behind him, over him. */
    public static final Vec3 IGNIS = DOWN.add(3.5, 0, -4.6);
    public static final float IGNIS_SIZE = 1.7F, IGNIS_YAW = 24;
    /** On the walk: how far along each stands, and how far into the smoke. */
    public static final double[] STELA = {3.2, 4.2}, HERO = {12.2, 3.6}, SEAT = {14.0, 9.0}, FRIEND = {15.6, 4.2}, GATE = {17.2, 7.0}, CITY = {17.4, 14.5};

    /** The captain (0) and the two behind him: up out of the smoke to his friend; then in through the gates. {along, into, yaw} */
    public static double[] rider(int i, float t) {
        float g = at("gates");
        if (t < g - 6) {
            double k = Mth.clamp((t - 24 - i * 7) / 118.0, 0, 1);
            return new double[]{30 + i * 3.4 - 9.4 * (1 - (1 - k) * (1 - k)), 4.4 + (i == 0 ? 0 : i == 1 ? 1.9 : -0.7), FRONT - 90};
        }
        double in = Math.max(0, t - g - 34 - i * 11) * 0.105;
        return new double[]{17.2 + (i == 0 ? 0 : i == 1 ? 1.1 : -1.1) * Math.max(0, 1 - in / 5), 2.6 + in, 180 + FRONT};
    }

    /** How open the gates are (0..1). */
    public static float gates(float t) { return ramp(t, at("gates") + 8, at("gates") + 40); }

    /** The city's windows (tools/tale_props city(), its texels), in the order they go out: the houses first, his friend's house last. */
    public static final float[][] WINDOWS = {{101.4F, 4.5F, 21.5F}, {-109.5F, 8.5F, 21.5F}, {93.5F, 8F, 23.5F}, {-48F, 6.5F, 26.5F}, {35.6F, 5.5F, 24.5F}, {-90.6F, 9F, 22.5F}, {47.5F, 6.5F, 22.5F}, {-26.5F, 5.5F, 30.5F}, {106.6F, 4.5F, 21.5F},
            {-102.5F, 8.5F, 21.5F}, {30.4F, 5.5F, 24.5F}, {-85.4F, 9F, 22.5F}, {86.5F, 8F, 23.5F}, {-33.5F, 5.5F, 30.5F}, {40.5F, 6.5F, 22.5F}, {-40F, 6.5F, 26.5F}, {52.8F, 5.5F, 14.1F}, {-91.1F, 5F, 13.9F}, {87.2F, 5.5F, 14.1F}, {-52.9F, 5F, 13.9F},
            {57F, 15.5F, 10.3F}, {-86.3F, 13.9F, 9.5F}, {83F, 15.5F, 10.3F}, {-57.7F, 13.9F, 9.5F}, {61.2F, 25.5F, 6.5F}, {-81.5F, 22.9F, 5.1F}, {78.8F, 25.5F, 6.5F}, {-62.5F, 22.9F, 5.1F}, {70F, 44F, 2.5F}, {-72F, 40F, 0.5F},
            {-31.7F, 6.1F, 19.3F}, {31.7F, 6.1F, 19.3F}, {26.3F, 17.1F, 14.4F}, {-26.3F, 17.1F, 14.4F}, {-20.9F, 28.1F, 9.5F}, {20.9F, 28.1F, 9.5F}, {15.4F, 39F, 4.5F}, {-15.4F, 39F, 4.5F}, {-10F, 50F, -0.4F}, {10F, 50F, -0.4F}, {0F, 70F, -5.5F}};

    /** The tick window {@code i} goes dark: one, then a few, then all of them at once; and the last one, by itself, when there is nothing left to say. */
    public static float dark(int i) {
        int n = WINDOWS.length - 1;
        return i == n ? at("took") + 38 : at("took") + 24 * (float) Math.sqrt(i / (double) n);
    }
}
