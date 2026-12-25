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
    /** The two outside on his first clap, the two inside on his second. */
    public static int rises(int girl) { return at("rise") + (girl == 0 || girl == 3 ? 0 : 6); }
    public static final int HER = 1;
    public static final Vec3 WITH = new Vec3(3.0, 0, 20.1 - B);
    /** On his way to her; at her side, and open to the house; and over her. */
    private static final float TO_HER = -381, BESIDE = -374, OVER_HER = -408;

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

    /** He is the Final Guardian from here: his heart has stopped, and nobody can see it. */
    public static boolean risen(BossState s, float t) { return s == BossState.P4_HALFBAKED ? t >= at("stop") : turned(s, t); }

    /** Off the ground before the man who leads his band, eye to eye with him. */
    public static final Vec3 FACE = new Vec3(0, 0.7, -9.2);

    public static Vec3 stand(BossState s, float t) {
        return switch (s) {
            case P4_SOULS -> MARK.add(0, LIFT * ramp(t, STANDS + 6, STANDS_END), 0).lerp(FACE, ramp(t, at("band") + 40, at("singer") - 16));
            case P4_TOBAND -> BAND.add(0, 0, 10.2 * (1 - walked(t, 0, at("toband_end") - 4)));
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
            case P4_SOULS -> -360 + 180 * ramp(t, at("band") + 20, at("band") + 70);         // to his band, for the last of them
            case P4_HALFBAKED -> 0;
            case P4_BOW -> -180 * ramp(t, 0, 16);
            case P4_SERPENTS, P4_TOBAND, P4_HONOR -> -180;
            case P4_TALKING -> -180 - 180 * ramp(t, 0, 10);
            case P4_MUCHACHAS -> t < at("twirl") - 14 ? Mth.lerp(ramp(t, at("rise") + 2, at("rise") + 16), -290 - 70 * ramp(t, 0, 14), TO_HER)
                    : Mth.lerp(ramp(t, at("dip") - 8, at("dip") + 4), Mth.lerp(ramp(t, at("twirl") - 14, at("twirl")), TO_HER, BESIDE), OVER_HER);
            case P4_GOODTIME -> Mth.lerp(ramp(t, 0, 14), OVER_HER, -360);
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ the souls

    /** The stands give theirs between these; one takes this long to get to him. */
    public static final int STANDS = 58, STANDS_END = 168;
    public static final float FLIGHT = 22, SPAN = 0.2F;

    /** His band's (p4.band), in five shots (the user: not one for every single one of them): a trumpet; the violins, one after another; Gordo; everybody left, a wave of them round
     *  the singer; and the last, with nobody but bones beside him. How long each is. */
    public static final int[] CUTS = {34, 46, 30, 48, 34};
    /** When each one's goes, by his place in BandRole, after p4.band. */
    private static final int[] GOES = {0, 23, 121, 127, 50, 58, 66, 133, 139, 99, 145, 150, 181};
    /** He looks at the man beside him, and back, for this long before it goes; the bones show this long after. */
    public static final int LEAD = 22, BARE = 4;

    /** How long after p4.band the {@code n}th of those shots (from 0) starts. */
    public static int shotAt(int n) {
        int t = 0;
        for (int k = 0; k < n; k++) t += CUTS[k];
        return t;
    }

    /** The tick in P4_SOULS band member {@code i}'s soul is torn out of him; the singer gives his, last. */
    public static int soulAt(int i) { return i == 0 ? at("last") : at("band") + GOES[i]; }

    /** The tick the fan with that place in the order of them (ColiseumCrowdRenderer.threshold) gives his. */
    public static float fanAt(float threshold) { return STANDS + threshold * (STANDS_END - STANDS); }

    /** How much of the stands is bones (0..1): a moment after it has left them. */
    public static float given(float t) { return Mth.clamp((t - BARE - STANDS) / (STANDS_END - STANDS), 0, 1); }

    /** How brightly they burn in him. */
    public static float glow(BossState s, float t) { return s != BossState.P4_SOULS ? 0 : 0.40F * ramp(t, STANDS + 20, STANDS_END) - 0.12F * ramp(t, at("singer") - 40, at("singer")) + 0.4F * ramp(t, at("last") + FLIGHT - 4, at("zoom")); }

    /** How far it has sunk in, in the stands, what he is asking of them (client/AuraCrowd.guardian). */
    public static float dread(BossState s, float t) { return s == BossState.P4_BRETHREN ? ramp(t, at("people") + 14, at("alone")) : s == BossState.P4_SOULS ? 1 : 0; }

    /** And how many of them are out of their minds, once he is what he is. */
    public static float wild(BossState s, float t) { return s == BossState.P4_HALFBAKED && t >= at("flash") ? 1 : s == BossState.P4_BOW ? 1 - ramp(t, 0, 50) : 0; }

    // ------------------------------------------------------------------ the dark

    /** How much of the world there is: none, from one frame to the next (p4.dark, out of a rush at his face), and all of it back the same way (p4.flash). */
    public static float dark(BossState s, float t) { return s == BossState.P4_SOULS && t >= at("dark") || s == BossState.P4_HALFBAKED && t < at("flash") ? 1 : 0; }

    public static boolean black(BossState s, float t) { return dark(s, t) >= 0.999F; }

    /** What there is to see of him in it: nothing. He is where the light that comes to him is not (client/GuardianFx). */
    public static float lit(BossState s, float t) { return 1 - dark(s, t); }

    /** How open his eyes are in the dark: white ones, and shut again (p4.close). */
    public static float eyes(BossState s, float t) { return s != BossState.P4_HALFBAKED ? 0 : ramp(t, at("eyes"), at("eyes") + 11) * (1 - ramp(t, at("close"), at("close") + 8)); }

    /** And the Final Guardian's: a line of light, and they open. */
    public static float eyes2(BossState s, float t) { return s != BossState.P4_HALFBAKED || t >= at("flash") ? 0 : 0.22F * ramp(t, at("eyes2"), at("eyes2") + 2) + 0.78F * ramp(t, at("eyes2") + 5, at("eyes2") + 12); }

    /** Before them the flowers round them, burnt into the dark by a spark that goes round (the user: "it draws the flowers, and then his eyes awaken and then he says it"): the tick it gets
     *  to the {@code i}th petal of {@code n}. */
    public static float petal(float i, int n) { return at("petals") + 3 + 41 * (float) Math.pow(i / n, 0.85); }

    /** His heart (P4_HALFBAKED): on its own; not a beat of it under the line; faster as it comes to him; and slower, and slower, and not (p4.stop). */
    public static int[] heart() {
        List<Integer> l = new java.util.ArrayList<>();
        for (int t = 12; t < at("halfbaked") - 8; t += 23) l.add(t);
        float gap = 23;
        for (float t = at("streaks") - 2; t < at("eyes") + 8; t += gap) { l.add((int) t); gap = Math.max(12, gap * 0.9F); }
        for (int k : new int[]{12, 38, 74}) l.add(at("close") + k);
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    // ------------------------------------------------------------------ all of it

    /** The rockets over the house from p4.flash on: {ticks after it, x, y, z, how wide, which colour}. */
    public static final float[][] ROCKETS = rockets();

    private static float[][] rockets() {
        java.util.Random r = new java.util.Random(77);
        float[][] out = new float[72][];
        float t = 4;
        for (int i = 0; i < out.length; i++) {
            // (round the bowl by the golden angle: there is always one wherever anybody looks)
            // (but the first volley goes up over his band: what the camera is looking at)
            double a = i < 22 ? -Math.PI / 2 + 1.15 * Math.sin(i * 2.39996) : i * 2.39996, far = 0.55 + 0.5 * r.nextDouble();
            out[i] = new float[]{t, (float) (Math.cos(a) * A * far), 21 + r.nextFloat() * 17, (float) (Math.sin(a) * B * far), 11 + r.nextFloat() * 8, i % 5};
            t += i < 22 ? 2 + r.nextInt(2) : 7 + r.nextInt(7);
        }
        return out;
    }

    // ------------------------------------------------------------------ the bow, and what it calls down

    public static final int BOW_FORM = 8, BOW_NOCK = 30, BOW_LOOSE = 66, BOW_HIT = 76, BOW_SMOKE = 86;

    /** Its spot in the sky, how wide and high it goes round, which way. */
    public static Vec3 portal(int kind) {
        double a = -Math.PI / 2 + (kind == 0 ? -0.6 : 0.6), big = A;
        return new Vec3(Math.cos(a) * (big + 95), big * 0.6 + 62, Math.sin(a) * (big + 95));
    }

    public static double radius(int kind) { return A + 62 + kind * 16; }

    public static double height(int kind) { return A * 0.6 + 34 + kind * 14; }

    public static int way(int kind) { return kind == 0 ? 1 : -1; }

    /** Off its round at {@code s0} (blocks from the smoke), down at him, and on to a ring over the sand, in between the stands: half its length ({@code ra}, {@code rb}) and how high,
     *  where on it ({@code angle}, degrees) and how many times round. They go by in front of the moon as he says the second name; by the end of P4_SERPENTS each is as long as its
     *  ring is; and their heads pass each other behind his fist ("Now we're TALKING!"). */
    public record Loop(double s0, double ra, double rb, double y, double angle, double laps) {}
    public static final Loop[] LOOPS = {new Loop(133, 47, 33, 15, 180, 1.75), new Loop(136, 48, 34.5, 25, -20, 1.75)};

    /** When each of them opens its mouth (P4_SERPENTS): the one in the faces of the people it comes down past; and, in turn, over him. */
    public static final int[][] ROARS = {{8}, {104}};

    private static final SerpentPath[] PATHS = new SerpentPath[2];

    public static SerpentPath path(int kind) {
        if (PATHS[kind] == null) PATHS[kind] = new SerpentPath(portal(kind), Vec3.ZERO, radius(kind), height(kind), way(kind), List.of(),
                List.of(new SerpentPath.Ring(LOOPS[kind].s0, Vec3.ZERO, LOOPS[kind].ra, LOOPS[kind].rb, LOOPS[kind].y, Math.toRadians(LOOPS[kind].angle), way(kind), LOOPS[kind].laps)));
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

    /** The night of it. Never so dark that nobody can see what it does to them; and the lamps of the dead's house are lit. */
    public static float night(BossState s, float t) { return s == BossState.P4_BRETHREN ? Mth.lerp(ramp(t, 0, 40), 0.92F, 0.52F) : s == BossState.P4_SOULS ? 0.52F : s == BossState.P4_HALFBAKED ? t < at("flash") ? 0.92F : 0.34F : s == BossState.P4_BOW ? Mth.lerp(ramp(t, 0, 60), 0.34F, 0.55F) : 0.55F - 0.24F * lamps(s, t); }

    /** The lamps of the house, all of them at once, on the first of the brass: his last song has colour in it. Out while everything stops, and back on the first word. */
    public static float lamps(BossState s, float t) { return s == BossState.P4_HONOR ? ramp(t, at("song"), at("song") + 3) : s == BossState.P4_MUCHACHAS ? 1 : s == BossState.P4_GOODTIME ? 1 - still(s, t) : 0; }

    /** Until then there is one, over the two of them and nobody else. */
    public static float lamp(BossState s, float t) { return s == BossState.P4_TOBAND ? ramp(t, 30, 60) : s == BossState.P4_HONOR ? 1 - lamps(s, t) : 0; }

    /** They stand in the light of them from here: {@link com.groid.papon.client.MariachiRenderer}, SalsaDancerRenderer. */
    public static boolean lit(BossState s) { return s == BossState.P4_TOBAND || s == BossState.P4_HONOR || s == BossState.P4_MUCHACHAS || s == BossState.P4_GOODTIME; }

    /** "It has been an honor": all thirteen of them bow to him, from here till here (P4_HONOR). */
    public static int bows() { return at("honor") + 38; }

    public static int up() { return at("honor") + 90; }

    /** "¡Vámonos!": all of them. */
    public static int vamonos() { return at("farewell_c") + 58; }

    /** How loud the house is (client/CrowdSounds), 0..1, -1 where its mood has it. Not a sound out of them (2026-12-24, the user, after hearing them all the way through: "silent throughout
     *  except when we cut to them but it should be quiet"): a murmur in the shots that are of them, "my sisters" and the four they give theirs in, gone with the cut; nothing in the dark
     *  but his heart; and then all of it, a little under him on one knee, and up again with him. */
    public static float noise(BossState s, float t) {
        if (s == BossState.P4_BRETHREN) return MURMUR * shown(t, at("sisters") - 4, at("people") - 5);
        if (s == BossState.P4_SOULS) return MURMUR * shown(t, 0, GIVEN);
        if (s != BossState.P4_HALFBAKED) return -1;
        if (t < at("flash")) return 0;
        return 1 - 0.35F * ramp(t, at("kneel") - 10, at("kneel") + 30) + 0.35F * ramp(t, at("rises"), at("rises") + 40);
    }

    /** How loud his last song may be (1: as it is; VoiceDuck.music): well down under his lines once it has begun, all but gone while everything stands still, back for the first sung word. */
    public static float song(BossState s, float t, boolean talking) {
        float held = s == BossState.P4_GOODTIME ? 1 - 0.88F * ramp(t, at("freeze") - 4, at("freeze") + 2) * (1 - ramp(t, at("glint"), at("go") - 8)) : 1;
        return Math.min(held, talking && (s == BossState.P4_MUCHACHAS || s == BossState.P4_GOODTIME) ? 0.4F : 1);
    }

    /** That murmur; and where the last shot of the stands ends in P4_SOULS (client/Cinematic.GUARDIAN). */
    private static final float MURMUR = 0.045F;
    public static final int GIVEN = 142;

    /** 1 in a shot from {@code a} to {@code b}, down before its last cut (the bed takes some ticks to follow). */
    private static float shown(float t, int a, int b) { return t < a ? 0 : ramp(t, a, a + 4) * (1 - ramp(t, b - 7, b - 1)); }

    /** What his band lets out in those five shots ("when we pan to the mariachi scared they make no sounds"): {who (BandRole), ticks after p4.band}, and what (voice.band.*), under their
     *  breath until it goes, and as it goes; how loud, how high. Their mouths go by it (client/MariachiModel). */
    public record Cry(int who, int at, String line, float volume, float pitch) {}
    public static final Cry[] CRIES = {new Cry(1, 2, "fear_a", 0.8F, 1.0F), new Cry(1, GOES[1], "torn_a", 0.9F, 1.0F),
            new Cry(5, 34, "fear_d", 0.8F, 1.0F), new Cry(4, GOES[4], "torn_c", 0.8F, 1.06F), new Cry(6, GOES[6], "torn_b", 0.85F, 0.94F),
            new Cry(9, 82, "fear_c", 0.95F, 0.86F), new Cry(9, GOES[9], "torn_a", 0.95F, 0.8F),
            new Cry(10, 112, "fear_b", 0.7F, 1.05F), new Cry(2, GOES[2], "torn_c", 0.7F, 0.95F), new Cry(8, GOES[8], "torn_b", 0.7F, 1.05F),
            new Cry(12, 158, "fear_e", 0.85F, 1.0F), new Cry(12, GOES[12], "torn_b", 0.9F, 1.0F)};

    /** The mist draws off while he calls them: every one of them is to be seen, and what leaves them. */
    public static float fog(BossState s, float t) { return s == BossState.P4_BRETHREN ? Mth.lerp(ramp(t, 40, 200), 1, 0.12F) : s == BossState.P4_SOULS ? 0.12F : 0; }
}
