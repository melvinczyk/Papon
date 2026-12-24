package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Scene 6 of docs/FIGHT_CUTSCENES_HANDOFF.md, from "My brothers, my sisters" (BossState.P4_BRETHREN) to "One last dance, amigo." (P4_GOODTIME), as a function of its tick,
 * for the game's two sides, the drawn clip and the critic: where he is and which way he is turned, whose soul goes when, how black it is and how much of him there is to
 * see, his serpents' flight, his dancers. Places are the bowl's own (blocks from the middle of the sand, the band at -z; from {@link #turned} on the bowl is the dead's,
 * twice the size: {@link #B}), beats gen_boss_voice's (p4.*).
 */
public final class GuardianScene {
    private GuardianScene() {}

    /** Where he tells it, is lifted from, and comes down to; before the band; and before his dancers. */
    public static final Vec3 MARK = TaleScene.MOON, BAND = new Vec3(0, 0, 10.8 - Coliseum.B * Coliseum.DEAD_SCALE), FLOOR = new Vec3(1.0, 0, 14.8 - Coliseum.B * Coliseum.DEAD_SCALE);
    /** Half the dead's bowl, along and across. */
    public static final double A = Coliseum.A * Coliseum.DEAD_SCALE, B = Coliseum.B * Coliseum.DEAD_SCALE;
    /** How high the souls lift him. */
    public static final double LIFT = 3;
    /** The dancers, and the one he goes to; where he stands with her. */
    public static final Vec3[] GIRLS = {new Vec3(12, 0, 22.2 - B), new Vec3(6, 0, 21.0 - B), new Vec3(-6, 0, 21.0 - B), new Vec3(-12, 0, 22.2 - B)};
    public static final int HER = 1;
    public static final Vec3 WITH = new Vec3(4.55, 0, 19.1 - B);
    private static final float TO_HER = -397.2F;

    public static int at(String beat) { return VoiceLines.beat("p4." + beat, 100000); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    public static boolean on(BossState s) {
        return switch (s) {
            case P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS, P4_GOODTIME -> true;
            default -> false;
        };
    }

    /** The bowl is the dead's by now (as anybody can see it: it is built while it is black). */
    public static boolean turned(BossState s, float t) { return s == BossState.P4_HALFBAKED ? t >= at("flash") : on(s) && s != BossState.P4_BRETHREN && s != BossState.P4_SOULS; }

    /** He is the Final Guardian under it from here. */
    public static boolean risen(BossState s, float t) { return s == BossState.P4_HALFBAKED ? t >= at("blow") + 14 : turned(s, t); }

    public static Vec3 stand(BossState s, float t) {
        return switch (s) {
            case P4_SOULS -> MARK.add(0, LIFT * ramp(t, STANDS + 6, STANDS_END + 10), 0);
            case P4_HALFBAKED -> MARK.add(0, LIFT * (1 - ramp(t, at("down"), at("down") + 34)), 0);
            case P4_TOBAND -> BAND.add(0, 0, 12.6 * (1 - walked(t, 0, at("toband_end") - 4)));
            case P4_HONOR -> BAND;
            case P4_MUCHACHAS -> FLOOR.lerp(WITH, walked(t, at("rise") + 4, at("twirl") - 3));
            case P4_GOODTIME -> WITH;
            default -> MARK;
        };
    }

    /** From tick to tick: into it and out of it over half a second, one pace between. */
    private static double walked(float t, float from, float to) {
        double n = to - from, e = 10, k = Mth.clamp(t - from, 0, n), v = 1 / (n - e);
        return k < e ? v * k * k / (2 * e) : k > n - e ? 1 - v * (n - k) * (n - k) / (2 * e) : v * (k - e / 2);
    }

    /** Which way he faces (a yaw; 0 is the stands across from the band). */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P4_BRETHREN -> -180 - 180 * ramp(t, 4, 26);
            case P4_SOULS -> -360 + 180 * ramp(t, 186, 230);         // to his band, for the last of them
            case P4_HALFBAKED -> 0;
            case P4_BOW -> -180 * ramp(t, 0, 16);
            case P4_SERPENTS, P4_TOBAND, P4_HONOR -> -180;
            case P4_TALKING -> -180 - 180 * ramp(t, 0, 10);
            case P4_MUCHACHAS -> Mth.lerp(ramp(t, at("rise") - 4, at("rise") + 12), -290 - 70 * ramp(t, 0, 14), TO_HER);
            case P4_GOODTIME -> Mth.lerp(ramp(t, 0, 14), TO_HER, -360);
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ the souls

    /** The stands give theirs between these; one takes this long to get to him. */
    public static final int STANDS = 10, STANDS_END = 110;
    public static final float FLIGHT = 22, SPAN = 0.2F;

    /** The tick in P4_SOULS band member {@code i}'s soul leaves him: along the stage, and the singer's last. */
    public static int soulAt(int i) { return i == 0 ? at("last") : 112 + i * 6; }

    /** How much of the stands has given (0..1). */
    public static float given(float t) { return Mth.clamp((t - STANDS) / (STANDS_END - STANDS), 0, 1); }

    /** How brightly they burn in him. */
    public static float glow(BossState s, float t) { return s != BossState.P4_SOULS ? 0 : 0.55F * ramp(t, 30, 200) + 0.45F * ramp(t, at("last") + FLIGHT, at("dark")); }

    // ------------------------------------------------------------------ the dark

    /** How much of the world there is: it goes into him with what he feels, and comes back all at once. */
    public static float dark(BossState s, float t) { return s == BossState.P4_SOULS ? ramp(t, at("dark"), at("souls_end") - 2) : s == BossState.P4_HALFBAKED && t < at("flash") ? 1 : 0; }

    public static boolean black(BossState s, float t) { return dark(s, t) >= 0.999F; }

    /** What there is to see of him in it (0..1): what comes out of the cracks, and the burst; {@code blue}: how cold. Only his eyes after that. */
    public static float lit(BossState s, float t) {
        if (s == BossState.P4_SOULS) return 1 - ramp(t, at("dark") + 4, at("souls_end"));
        if (s != BossState.P4_HALFBAKED || t >= at("flash")) return 1;
        float k = 0;
        float[] more = {0.10F, 0.13F, 0.12F, 0.14F, 0.16F};
        for (int i = 0; i < 5; i++) k += more[i] * ramp(t, at("crack" + (i + 1)), at("crack" + (i + 1)) + 7);
        float blow = at("blow");
        k *= 0.94F + 0.06F * Mth.sin(t * 0.5F);
        return t < blow ? k : Math.max(0, Math.max(k, 1) * (1 - ramp(t, blow + 4, blow + 20)));
    }

    /** Its colour. */
    public static final float[] EMBER = {1F, 0.74F, 0.42F};

    /** How open his eyes are in the dark, under the last of the crust. */
    public static float eyes(BossState s, float t) { return s != BossState.P4_HALFBAKED || t >= at("flash") ? 0 : ramp(t, at("eyes"), at("eyes") + 9); }

    /** The cracks, a texel at a time down the front of him ({x, y} on his rig, x to his left), each from {@code p4.crack1..5}. The third runs under his smile. */
    public static final int[][][] CRACKS = {
            {{-6, 23}, {-5, 23}, {-4, 22}, {-4, 21}, {-3, 20}, {-2, 20}, {-2, 19}, {-1, 18}, {-1, 17}},
            {{7, 21}, {6, 20}, {6, 19}, {5, 18}, {5, 17}, {4, 16}, {4, 15}, {5, 14}, {5, 13}, {4, 12}, {4, 11}},
            {{-8, 12}, {-7, 11}, {-6, 11}, {-5, 10}, {-5, 9}, {-4, 8}, {-3, 8}, {-2, 7}, {-1, 7}, {0, 6}, {1, 6}, {2, 7}},
            {{-1, 17}, {-1, 16}, {-2, 15}, {-3, 15}, {-4, 14}, {-5, 14}, {-6, 15}, {-7, 15}},
            {{2, 7}, {3, 7}, {4, 8}, {5, 8}, {6, 9}, {7, 9}, {1, 5}, {0, 4}, {2, 23}, {2, 22}, {3, 21}, {3, 20}, {7, 14}, {6, 14}}};

    // ------------------------------------------------------------------ the bow, and what it calls down

    public static final int BOW_FORM = 8, BOW_LOOSE = 66, BOW_HIT = 76, BOW_SMOKE = 86;

    /** Its spot in the sky, how wide and high it goes round, which way. */
    public static Vec3 portal(int kind) {
        double a = -Math.PI / 2 + (kind == 0 ? -0.6 : 0.6), big = A;
        return new Vec3(Math.cos(a) * (big + 95), big * 0.6 + 62, Math.sin(a) * (big + 95));
    }

    public static double radius(int kind) { return A + 62 + kind * 16; }

    public static double height(int kind) { return A * 0.6 + 34 + kind * 14; }

    public static int way(int kind) { return kind == 0 ? 1 : -1; }

    /** The one pass over his head: off its round at {@code s0}, in low over the stands. */
    public static final double OVER = 96;
    public static final Vec3 OVER_FROM = new Vec3(-34, 15, -20), OVER_TO = new Vec3(38, 15, 24);

    private static final SerpentPath[] PATHS = new SerpentPath[2];

    public static SerpentPath path(int kind) {
        if (PATHS[kind] == null) PATHS[kind] = new SerpentPath(portal(kind), Vec3.ZERO, radius(kind), height(kind), way(kind), kind == 0 ? List.of(new SerpentPath.Dive(OVER, OVER_FROM, OVER_TO)) : List.of());
        return PATHS[kind];
    }

    /** Ticks since they came out of the smoke, or less than nothing. */
    public static float flown(BossState s, float t) {
        float n = -BOW_SMOKE;
        for (BossState q : new BossState[]{BossState.P4_BOW, BossState.P4_SERPENTS, BossState.P4_TALKING, BossState.P4_TOBAND, BossState.P4_HONOR, BossState.P4_MUCHACHAS, BossState.P4_GOODTIME}) {
            if (q == s) return n + t;
            n += length(q);
        }
        return -1;
    }

    public static int length(BossState s) {
        return at(switch (s) {
            case P4_BRETHREN -> "brethren_end";
            case P4_SOULS -> "souls_end";
            case P4_HALFBAKED -> "halfbaked_end";
            case P4_BOW -> "bow_end";
            case P4_SERPENTS -> "serpents_end";
            case P4_TALKING -> "talking_end";
            case P4_TOBAND -> "toband_end";
            case P4_HONOR -> "honor_end";
            case P4_MUCHACHAS -> "muchachas_end";
            default -> "go";
        });
    }

    // ------------------------------------------------------------------ the last of it

    /** Everything stops but his eyes (p4.freeze): the song goes under water, and comes back on the first word. */
    public static float still(BossState s, float t) { return s == BossState.P4_GOODTIME ? ramp(t, at("freeze") - 1, at("freeze") + 3) * (1 - ramp(t, at("go") - 4, at("go"))) : 0; }

    /** The night of it, the same all through. */
    public static float night(BossState s) { return 0.92F; }

    /** The mist goes with what it hid. */
    public static float fog(BossState s, float t) { return s == BossState.P4_BRETHREN || s == BossState.P4_SOULS || s == BossState.P4_HALFBAKED && t < at("flash") ? 1 : 0; }
}
