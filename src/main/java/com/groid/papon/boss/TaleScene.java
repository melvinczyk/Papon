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

    /** The mist (0..1), the moon's. */
    public static float fog(BossState s, float t) { return s == BossState.P4_THRONE ? ramp(t, at("moon"), at("moon") + 100) : 0; }

    /** How dark: the dusk the last scene left it in (GodScene.night), a little later all the time he is telling it; and then the moon's. */
    public static float night(BossState s, float t) {
        return switch (s) {
            case P4_FALL, P4_RISEUP -> 0.24F;
            case P4_IGNIS -> Mth.lerp(ramp(t, 0, 200), 0.24F, 0.28F);
            case P4_PROPHECY -> Mth.lerp(ramp(t, at("throne"), at("warrior")), 0.28F, 0.40F);
            case P4_THRONE -> t >= at("moonlit") ? 0.92F : Mth.lerp(ramp(t, at("moon") + 16, at("moonlit")), 0.40F, 0.72F);
            default -> 0;
        };
    }

    /** Where Ignis's head comes down: over his shoulder, behind him. */
    public static final Vec3 LANDS = DOWN.add(-2.2, 0, -2.4);

    /** Off his hand, over his shoulder, down: {along the way of it 0..1}. A toss under BossProp's own pull. */
    public static Vec3 thrown(float t) {
        int n = at("thud") - at("throw");
        double k = Mth.clamp(t - at("throw"), 0, n), g = 0.05, vy = (LANDS.y - HAND.y + g * n * (n - 1) / 2.0) / n;
        return new Vec3(Mth.lerp(k / n, HAND.x, LANDS.x), HAND.y + vy * k - g * k * (k - 1) / 2, Mth.lerp(k / n, HAND.z, LANDS.z));
    }

    /** Where it leaves his hand. */
    public static final Vec3 HAND = DOWN.add(-1.35, 3.0, 0.2);

    /** Tossed up out of his hand on "nothing notable", and caught: how far up (blocks) and how far round (degrees). */
    public static float[] toss(BossState s, float t) {
        float k = s == BossState.P4_IGNIS ? Mth.clamp((t - at("toss")) / (at("catch") - at("toss")), 0, 1) : 0;
        return new float[]{4 * k * (1 - k) * 1.5F, k * 360};
    }

    /** The scar, an end at a time from his shoulder down ({@code part} 0..2): torn open (0..1, and a little over as it goes). */
    public static float torn(BossState s, float t, int part) {
        if (s != BossState.P4_FALL) return 1;
        float k = (t - at("rip") - part * 9) / 4F;
        return k <= 0 ? 0 : k < 1 ? k * 1.25F : 1 + 0.25F * Math.max(0, 1 - (k - 1) / 1.5F);
    }

    /** The coupon is in his hand. */
    public static boolean coupon(BossState s, float t) { return s == BossState.P4_PROPHECY && t >= at("coupon_out") + 12 && t < at("coupon_away") + 8; }

    // ------------------------------------------------------------------ the figures (client/TaleFx draws them; the sounds go by them)

    /** On the walk: how far along each stands, and how far into the smoke. */
    public static final double[] STELA = {3.2, 4.2}, SEAT = {14.0, 7.6}, FRIEND = {15.6, 4.2}, GATE = {17.2, 7.0}, CITY = {17.4, 14.5};
    /** Two of the oldest potatoes at the stone, one each side; a hammer comes down every {@link #BLOW} ticks, turn about. */
    public static final double[][] ELDERS = {{1.35, 2.9}, {5.05, 3.0}};
    public static final int BLOW = 14;

    public static boolean blow(int elder, int t) { return t > at("carved") + 16 && t < at("warrior") && Math.floorMod(t - at("carved") - 20 - elder * BLOW / 2, BLOW) == 0; }

    /** The warrior: from beside his way up to the empty chair, at a walk (blocks he has gone; where that is). */
    public static double strode(float t) {
        float a = at("warrior") + 20, k = Mth.clamp((t - a) / 112F, 0, 1);
        return 4.5 * (k < 0.86F ? k / 0.93F : 1 - (1 - k) * (1 - k) / (2 * 0.14F * 0.93F));
    }

    private static final double[] SETS_OUT = {11.2, 1.5}, STOPS = {13.7, 5.24};

    public static Vec3 warrior(float t) { double k = strode(t) / 4.5; return along(Mth.lerp(k, SETS_OUT[0], STOPS[0]), Mth.lerp(k, SETS_OUT[1], STOPS[1])); }

    public static float heading() {
        Vec3 d = along(STOPS[0], STOPS[1]).subtract(along(SETS_OUT[0], SETS_OUT[1]));
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    /** The captain (0) and the two behind him: up out of the smoke to his friend; then in through the gates. {along, into, yaw, how far it has gone} */
    public static double[] rider(int i, float t) {
        float g = at("gates");
        if (t < g - 6) {
            double go = rode(i, t), rest = rode(i, 100000) - go;
            return new double[]{20.4 + (i == 0 ? 0 : i == 1 ? 3.0 : 4.6) + rest, 4.4 + (i == 0 ? 0 : i == 1 ? 2.4 : -1.5), FRONT - 90, go};
        }
        double in = Math.max(0, t - g - 26 - i * 19) * 0.085;
        return new double[]{17.2 + (i == 0 ? 0 : i == 1 ? 0.5 : -0.5) * Math.max(0, 1 - in / 5), 1.4 + in, 180 + FRONT, in};
    }

    /** At a walk, and each draws up by himself. */
    private static double rode(int i, float t) {
        double v = 0.088, T = 112 + i * 9, e = 30, x = Mth.clamp(t - 16, 0, T);
        return v * (x <= T - e ? x : T - e + (x - T + e) * (1 - (x - T + e) / (2 * e)));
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
