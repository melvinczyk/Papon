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
    /** Where four of the dancers stay, by the band, once it is a fight. */
    public static final Vec3[] GIRLS = {new Vec3(12, 0, 22.2 - B), new Vec3(6, 0, 21.0 - B), new Vec3(-6, 0, 21.0 - B), new Vec3(-12, 0, 22.2 - B)};
    /** And where they come up: two and two, either side of his way out to the middle; and the last of them there, for him. */
    public static final Vec3[] DANCERS = {new Vec3(-5.4, 0, -21.5), new Vec3(5.4, 0, -21.5), new Vec3(-6, 0, -13.5), new Vec3(6, 0, -13.5), new Vec3(-6.8, 0, -5), new Vec3(6.8, 0, -5), new Vec3(1.5, 0, 1)};
    public static final int HER = 6;
    /** A beat of his last song, in ticks (P4_MUCHACHAS starts on one of them). */
    public static final float BEAT = 11.3778F * 20 / 24;

    /** The first two on his second clap, the next two two beats after, and two; and her, out of the floor before him with her hand already in his. */
    public static int rises(int girl) { return girl == HER ? at("her") : at("rise") + Math.round(girl / 2 * 2 * BEAT); }

    /** Where she is dancing (P4_MUCHACHAS; {@link #DANCERS}): the six of them in to the two in the middle, and round them. */
    public static Vec3 girl(int i, BossState s, float t) {
        if (i == HER) return s == BossState.P4_MUCHACHAS ? his(t).add(hers(t)) : MARK;
        double turn = s == BossState.P4_MUCHACHAS ? Math.max(0, t - at("step")) : at("muchachas_end") - at("step") + t, a = Math.toRadians(new double[]{205, 335, 150, 30, 262, 278}[i] + (i > 3 ? (i == 4 ? -14 : 14) : 0)) + turn * 0.0045;
        Vec3 round = MARK.add(Math.cos(a) * 9.5, 0, Math.sin(a) * 9.5);
        return s == BossState.P4_MUCHACHAS ? DANCERS[i].lerp(round, walked(t, at("half") + 6, at("step") + 8)) : round;
    }

    /**
     * The two of them (p4.her .. p4.muchachas_end), side by side and out to the house, for a head as wide as his has no face from the side (tools/duo.py: the same sums, for their hands): she is at
     * his left; to and fro together, six beats; round before him under his arm to his right ("I still got it!"); close, his arm round her ("never a fight, amigo"); out along it and back on "It is a
     * DANCE"; and over it.
     */
    private static Vec3 his(float t) {
        float k = ramp(t, at("step"), at("step") + 6) * (1 - ramp(t, at("twirl") - 8, at("twirl")));
        return MARK.add(-1.5 + 0.6 * k * Math.sin((t - at("step")) / BEAT * Math.PI / 2) + 2.1 * ramp(t, at("twirl"), at("holds")), 0, 0);
    }

    /** Where she is, of him. */
    private static Vec3 hers(float t) {
        float w = ramp(t, at("twirl") + 4, at("holds") - 4), down = ramp(t, at("dip") - 5, at("dip") + 3);
        double r = Mth.lerp(w, 3.0, 2.0) + 1.9 * (ramp(t, at("lead") + 50, at("lead") + 59) - ramp(t, at("lead") + 63, at("lead") + 74)) + 0.1 * down;
        return new Vec3(Math.cos(Math.PI * w) * r, 0, Math.sin(Math.PI * w) * 2.3 + 0.25 * down);
    }

    /** Each turned in on the other, and out, on the beat: how far (degrees; his right hand's side is more). */
    private static float turned(float t, boolean he) {
        float k = ramp(t, at("step"), at("step") + 6) * (1 - ramp(t, at("twirl") - 8, at("twirl"))), w = ramp(t, at("twirl") + 4, at("holds") - 4), down = ramp(t, at("dip") - 5, at("dip") + 3), n = (float) Math.sin((t - at("step")) / BEAT * Math.PI);
        return he ? Mth.lerp(w, -20 * ramp(t, at("her") - 6, at("her") + 6) + 13 * k * n, 9) + 14 * down : Mth.lerp(w, 20 - 13 * k * n, -11) - 5 * down;
    }

    /** Which way one of the dancers faces: over his way out; at him; at the two of them. */
    public static float faces(int i, BossState s, float t) {
        if (i == HER) return s == BossState.P4_MUCHACHAS ? turned(t, false) : 0;
        Vec3 g = girl(i, s, t), to = s == BossState.P4_MUCHACHAS ? new Vec3(0, 0, Mth.lerp(ramp(t, at("half"), at("middle")), (float) g.z, 1)) : MARK;
        return (float) Math.toDegrees(Math.atan2(to.z - g.z, to.x - g.x)) - 90;
    }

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
            case P4_TOBAND -> BAND.add(0, 0, 10.2 * (1 - walked(t, at("comes"), at("toband_end") - 4)));
            case P4_HONOR -> BAND;
            // out from under them, between the dancers; (a cut) out to the middle of it; and her
            case P4_MUCHACHAS -> t < at("half") ? FLOOR.lerp(new Vec3(0, 0, -17.5), walked(t, at("rise") - 2, at("half") + 6)) : t < at("her") ? new Vec3(0, 0, -11).lerp(MARK.add(-1.5, 0, 0), walked(t, at("half") - 6, at("middle")))
                    : his(t);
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
            // across the line to the moon, as an archer stands (the arm that draws comes round as it goes back: b_p4_bow); and square to it again, to see what it does
            case P4_BOW -> -106 * ramp(t, 0, 16) - 15 * ramp(t, 35, 59) - 59 * ramp(t, BOW_HIT + 4, at("jaw6") - 2);
            case P4_SERPENTS, P4_TOBAND, P4_HONOR -> -180;
            case P4_TALKING -> -180 - 90 * ramp(t, 0, 10);              // (the two of them cross over the stands behind him: +x)
            // round from his band to the house; to her, and with her, wherever she is; and at you
            case P4_MUCHACHAS -> t < at("her") - 6 ? -290 - 70 * ramp(t, 0, 14) : -360 + turned(t, true) * (1 - ramp(t, at("falls") + 1, at("falls") + 13));
            case P4_GOODTIME -> 0;
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ the souls

    /** The stands give theirs between these; one takes this long to get to him. (2026-12-25, the user: "theres not enough of them, they arent frantic, and its just not good enough here
     *  for such a huge moment": it was five seconds of it, a wisp each.) */
    public static final int STANDS = 58, STANDS_END = 250;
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

    /** Panic in the stands (0..1): the first of them has gone, and nobody is waiting to be asked. */
    public static float panic(BossState s, float t) { return s != BossState.P4_SOULS ? 0 : ramp(t, 22, STANDS + 6) * (1 - ramp(t, STANDS_END + 6, STANDS_END + 30)); }

    /** How hard the storm of them round him turns (0..1). */
    public static float storm(BossState s, float t) { return s != BossState.P4_SOULS ? 0 : ramp(t, STANDS + 8, STANDS + 70) * (1 - ramp(t, STANDS_END + 14, STANDS_END + 44)); }

    /** How brightly they burn in him. */
    public static float glow(BossState s, float t) { return s != BossState.P4_SOULS ? 0 : 0.40F * ramp(t, STANDS + 20, STANDS_END) - 0.12F * ramp(t, at("singer") - 40, at("singer")) + 0.4F * ramp(t, at("last") + FLIGHT - 4, at("zoom")); }

    /** How far it has sunk in, in the stands, what he is asking of them (client/AuraCrowd.guardian). */
    public static float dread(BossState s, float t) { return s == BossState.P4_BRETHREN ? ramp(t, at("people") + 14, at("alone")) : s == BossState.P4_SOULS ? 1 : 0; }

    /** And how many of them are out of their minds, once he is what he is. */
    public static float wild(BossState s, float t) {
        return switch (s) {
            case P4_HALFBAKED -> t >= at("flash") ? 1 : 0;
            // (still, with their heads back, while it opens; and from when the first of them has said so, not again)
            case P4_BOW -> 1 - 0.75F * ramp(t, BOW_HIT, BOW_HIT + 14);
            case P4_SERPENTS -> 0.25F + 0.75F * ramp(t, roars(0)[0] + 10, roars(0)[0] + 24);
            case P4_TALKING, P4_TOBAND, P4_MUCHACHAS -> 1;
            case P4_HONOR -> 1 - 0.6F * ramp(t, 0, 24) + 0.6F * ramp(t, at("solo"), at("song"));
            case P4_GOODTIME -> 1;
            default -> 0;
        };
    }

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

    // ------------------------------------------------------------------ the bow, the moon, and what comes out of it

    public static final int BOW_FORM = 8, BOW_NOCK = 30, BOW_LOOSE = 66, BOW_HIT = 76;

    /** The moon, from the middle of the sand; and its mouth, when that is open (client/MoonFace: under its middle). */
    public static final Vec3 MOON = new Vec3(0, Math.sin(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST, -Math.cos(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST);
    public static final Vec3 MOUTH = MOON.add(new Vec3(0, -Math.cos(PaponBossEntity.MOON_ELEV), -Math.sin(PaponBossEntity.MOON_ELEV)).scale(PaponBossEntity.MOON_DIST * 15 / 90 * 0.67));

    /** Whether the moon is where it is and as big as it is (client/MuertosSky, tools/fight_draw.py), and not a picture as far from the camera wherever that goes: what comes out of its mouth comes out of
     *  its mouth from anywhere, and up there it fills the sky. */
    public static boolean moonStands(BossState s) { return s == BossState.P4_BOW || s == BossState.P4_SERPENTS; }

    /** Ticks from the bow (P4_BOW) on, over all the states after it; or less than nothing. */
    public static float since(BossState s, float t) {
        float n = 0;
        for (BossState q : new BossState[]{BossState.P4_BOW, BossState.P4_SERPENTS, BossState.P4_TALKING, BossState.P4_TOBAND, BossState.P4_HONOR, BossState.P4_MUCHACHAS, BossState.P4_GOODTIME}) {
            if (q == s) return n + t;
            n += length(q);
        }
        return -1;
    }

    /** How far the moon's mouth is open. Its teeth part, and stick; and then all the way, slowly; shut again behind the last of them. */
    public static float jaw(BossState s, float t) {
        if (s == BossState.P4_BOW) return 0.09F * ramp(t, at("jaw6"), at("jaw6") + 3) + 0.91F * ramp(t, at("jaw6") + 24, at("gape")) - 0.03F * Mth.sin(t * 2.2F) * ramp(t, at("jaw6") + 24, at("jaw6") + 34) * (1 - ramp(t, at("gape") - 12, at("gape")));
        return s == BossState.P4_SERPENTS ? 1 - ramp(t, at("meet") + 4, at("meet") + 42) : 0;
    }

    /** Two eyes in there, the first one's, and how open: it looks at them, and shuts them. (The other, all gold, has none: the user.) */
    public static float inside(BossState s, float t) {
        return s != BossState.P4_BOW ? 0 : ramp(t, at("inside") + 12, at("inside") + 20) * (1 - ramp(t, at("bow_end") - 9, at("bow_end") - 3));
    }

    /** Out of the mouth and round the whole arena, over the rim of it (the one of them one way, the other the other: from over it there is nothing that is not inside the two of them); and
     *  down, to a ring over the sand in between the stands: half its length ({@code ra}, {@code rb}), how high, where on it ({@code angle}, degrees), and how many times round. */
    public record Loop(double ra, double rb, double y, double angle, double laps) {}
    public static final Loop[][] LOOPS = {{new Loop(88, 72, 47, -52, 0.770), new Loop(47, 33, 15, 258, 3.2)}, {new Loop(94, 78, 59, 232, 0.628), new Loop(48, 34.5, 25, -30, 3.2)}};

    public static double radius(int kind) { return A + 62 + kind * 16; }

    public static double height(int kind) { return A * 0.6 + 34 + kind * 14; }

    public static int way(int kind) { return kind == 0 ? 1 : -1; }

    /**
     * How they come out of it (2026-12-24, the user: "a lot more cinematic and suspenseful and a feeling of something huge and powerful"): slowly, as far as {@link #LIP} blocks, and there it stops,
     * and looks at them; {@link #HOLD} ticks after it began it goes. The first takes its time; the second does not.
     */
    public static final int[] HOLD = {72, 20};
    private static final double[] LIP = {34, 12}, LEFT = {7.06, 2.15}, BACK = {9, 3.5};
    /** How far the first of them strikes at you as it roars, before it is held back by its own neck again. */
    private static final double STRIKE = 10;

    /** Its teeth (0..1), {@code flown} ticks out, whatever else its jaws do (SkySerpentEntity.jaw): the first comes with them bared, shuts them, and that is the breath before it roars; the second does not shut
     *  them at all; and both of them bite at whatever is under them all the way round ({@link #SNAPS}). */
    public static float bares(int kind, float flown) {
        if (flown < 0) return 0;
        float shiver = 0.05F * Mth.sin(flown * 2.1F) + 0.03F * Mth.sin(flown * 3.7F);
        float k = kind == 0 ? (0.40F + shiver) * ramp(flown, 6, 14) * (1 - ramp(flown, 37, 40)) + (0.85F + shiver) * ramp(flown, 66, 71) * (1 - ramp(flown, 104, 116)) : (0.45F + shiver) * ramp(flown, 0, 5) * (1 - ramp(flown, 60, 66));
        for (int at : SNAPS[kind]) k = Math.max(k, 0.8F * ramp(flown, at - 12, at - 3) * (1 - ramp(flown, at - 1.6F, at)));
        return k;
    }

    /** When their jaws shut on nothing, ticks out: over the stands (p4.over); at each other, before they roar. */
    public static final int[][] SNAPS = {{212, 230, 299}, {92, 158}};

    /** When each of them opens its mouth (P4_SERPENTS): the first at them all, from there; the second as it comes; and both of them, when they meet. */
    public static int[] roars(int kind) { return kind == 0 ? new int[]{at("out1") + 45, at("around") + 30} : new int[]{at("out2") + 17, at("around") + 34}; }

    /** Which side of the moon's mouth each of them comes out at, the side it turns to: the second comes while the first is still on its way out, and out of the same spot it had the other's body in its jaws. */
    private static final double[] LANE = {5, -9};

    private static final SerpentPath[] PATHS = new SerpentPath[2];

    /** The way it takes, about the middle of the bowl. */
    public static SerpentPath path(int kind) {
        if (PATHS[kind] == null) PATHS[kind] = path(kind, Vec3.ZERO, List.of(), List.of());
        return PATHS[kind];
    }

    /** ...and about {@code middle}, with what the fight adds to it. */
    public static SerpentPath path(int kind, Vec3 middle, List<SerpentPath.Dive> dives, List<SerpentPath.Ring> rings) {
        List<SerpentPath.Ring> out = new java.util.ArrayList<>();
        for (Loop l : LOOPS[kind]) out.add(new SerpentPath.Ring(0, middle, l.ra, l.rb, l.y, Math.toRadians(l.angle), way(kind), l.laps));
        return new SerpentPath(middle.add(MOUTH).add(LANE[kind], 0, 0), middle, radius(kind), height(kind), way(kind), dives, rings, out);
    }

    /** Ticks since {@code kind} came out of it, or less than nothing. */
    public static float flown(int kind, BossState s, float t) { float n = since(s, t); return n < 0 ? -1 : n - length(BossState.P4_BOW) - at(kind == 0 ? "out1" : "out2"); }

    /** How far along its way it is, {@code ticks} after: to the lip of it, and a breath in and out there; and then like a shot, and as fast as they go. */
    public static double run(int kind, double ticks) {
        if (ticks <= 0) return 0;
        double n = ticks - HOLD[kind];
        if (n < 0) return LIP[kind] * ramp((float) ticks, 0, HOLD[kind] * 0.62F) + (kind == 0 ? STRIKE * (ramp((float) ticks, 45, 50) - ramp((float) ticks, 55, 65)) : 0) - BACK[kind] * ramp((float) n, -9, 0);          // (it draws its head back, and goes)
        n += LEFT[kind];
        return SkySerpentEntity.SPEED * (n + BURST * (1 - Math.exp(-n / 11))) - BACK[kind] * Math.exp(-(ticks - HOLD[kind]) / 3);
    }

    /** How hard the ground shakes, 0..1 (client/Cinematic: the camera; client/GuardianFx: what lies on the sand, and what hangs over it). */
    public static float quake(BossState s, float t) {
        switch (s) {
            case P4_BOW: return Math.max(Math.max(fades(t, BOW_HIT, 34), 0.6F * fades(t, at("jaw6"), 14)), Math.max(0.42F * ramp(t, at("jaw6") + 24, at("jaw6") + 40) * (1 - ramp(t, at("gape") - 4, at("gape") + 6)), 0.75F * fades(t, at("gape") - 3, 16)));
            case P4_SERPENTS: {
                float a = at("out1"), b = at("out2"), up = 0.5F * ramp(t, at("rumble"), at("rumble") + 16) * (1 - 0.5F * ramp(t, a + 20, a + 40)) * (1 - ramp(t, a + 80, a + 110));
                float says = 0.95F * ramp(t, roars(0)[0], roars(0)[0] + 5) * (1 - ramp(t, roars(0)[0] + 15, roars(0)[0] + 27)), goes = fades(t, a + HOLD[0], 34);
                float again = Math.max(0.5F * ramp(t, b - 6, b + HOLD[1]) * (t < b + HOLD[1] ? 1 : 0), fades(t, b + HOLD[1] - 2, 36)), by = 0.4F * ramp(t, at("over") + 14, at("over") + 24) * (1 - ramp(t, at("over") + 34, at("over") + 60));
                float both = 0.7F * fades(t, roars(0)[1], 40), down = 0.5F * ramp(t, at("plunge"), at("plunge") + 12) * (1 - ramp(t, at("serpents_end") - 14, at("serpents_end")));
                return Math.max(Math.max(Math.max(up, says), Math.max(goes, again)), Math.max(by, Math.max(both, down)));
            }
            case P4_SOULS: return 0.55F * ramp(t, STANDS, STANDS + 60) * (1 - ramp(t, STANDS_END - 4, STANDS_END + 14));
            case P4_GOODTIME: return 0.65F * fades(t, at("erupt"), 22);
            default: return 0;
        }
    }

    /** All at once, and dying away over {@code n} ticks. */
    private static float fades(float t, float from, float n) { float k = (t - from) / n; return k < 0 || k >= 1 ? 0 : (1 - k) * (1 - k); }

    private static final double BURST = 30;

    /** How big, and how much light on it, {@code a} blocks along its way: it comes from a long way in. */
    public static float deep(double a) { return 0.38F + 0.62F * ramp((float) a, 0, 26); }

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

    /** The night of it. Never so dark that nobody can see what it does to them; and the lamps of the dead's house are lit. */
    public static float night(BossState s, float t) { return s == BossState.P4_BRETHREN ? Mth.lerp(ramp(t, 0, 40), 0.92F, 0.52F) : s == BossState.P4_SOULS ? 0.52F : s == BossState.P4_HALFBAKED ? t < at("flash") ? 0.92F : 0.34F : s == BossState.P4_BOW ? Mth.lerp(ramp(t, 0, 60), 0.34F, 0.55F) : 0.55F - 0.24F * lamps(s, t); }

    /** The lamps of the house, all of them at once, on the first of the brass: his last song has colour in it. Out while everything stops, and back on the first word. */
    public static float lamps(BossState s, float t) { return s == BossState.P4_HONOR ? ramp(t, at("song"), at("song") + 3) : s == BossState.P4_MUCHACHAS ? 1 : s == BossState.P4_GOODTIME ? 1 : 0; }

    /** Until then there is one, over the two of them and nobody else. */
    public static float lamp(BossState s, float t) { return s == BossState.P4_TOBAND ? 1 : s == BossState.P4_HONOR ? 1 - lamps(s, t) : 0; }

    /** They stand in the light of them from here: {@link com.groid.papon.client.MariachiRenderer}, SalsaDancerRenderer. */
    public static boolean lit(BossState s) { return s == BossState.P4_TOBAND || s == BossState.P4_HONOR || s == BossState.P4_MUCHACHAS || s == BossState.P4_GOODTIME; }

    /** From the bow on: the last of it, and all of them know it. They are never far under anybody (client/CrowdSounds.under). */
    public static boolean party(BossState s) { return GuardianBand.on(s) || s == BossState.P4_MUCHACHAS || s == BossState.P4_GOODTIME; }

    /** How loud the house is (client/CrowdSounds), 0..1, -1 where its mood has it. Not a sound out of them (2026-12-24, the user, after hearing them all the way through: "silent throughout
     *  except when we cut to them but it should be quiet"): a murmur in the shots that are of them, "my sisters" and the four they give theirs in, gone with the cut; nothing in the dark
     *  but his heart; and then all of it, a little under him on one knee, and up again with him. */
    public static float noise(BossState s, float t) {
        if (s == BossState.P4_BRETHREN) return MURMUR * shown(t, at("sisters") - 4, at("people") - 5);
        if (s == BossState.P4_SOULS) return MURMUR * 2 * shown(t, 0, GIVEN);
        // his last song, from the bow on (the user: "this is the final final fight, it needs to feel alive and crazy ... we can't even hear them roar"): everything they have, but for the
        // breath the moon takes from them, and for what his band have to say to one another
        switch (s) {
            case P4_BOW: return 0.75F + 0.25F * ramp(t, BOW_NOCK, BOW_LOOSE) - 0.97F * ramp(t, BOW_HIT + 2, BOW_HIT + 16);
            // (not a breath, until the first of them has said so)
            case P4_SERPENTS: return 0.03F + 0.97F * ramp(t, roars(0)[0] + 12, roars(0)[0] + 26);
            case P4_TALKING: return 1;
            case P4_TOBAND: return 1 - 0.25F * ramp(t, 0, 30);
            case P4_HONOR: return 0.75F - 0.45F * ramp(t, 0, 26) + 0.2F * ramp(t, at("hug") + 4, at("hug") + 24) - 0.36F * ramp(t, at("leads"), at("orgullo")) + 0.4F * ramp(t, at("maestro") + 24, at("nod")) + 0.46F * ramp(t, at("solo") + 10, at("song"));
            case P4_MUCHACHAS: return 0.9F;
            case P4_GOODTIME: return 0.9F + 0.1F * ramp(t, at("erupt") - 4, at("erupt"));
            default: break;
        }
        if (s != BossState.P4_HALFBAKED) return -1;
        if (t < at("flash")) return 0;
        return 1 - 0.35F * ramp(t, at("kneel") - 10, at("kneel") + 30) + 0.35F * ramp(t, at("rises"), at("rises") + 40);
    }

    /** How loud his last song may be (1: as it is; VoiceDuck.music): well down under his lines once it has begun, and never gone (the user: "keep the music playing and all other sounds"). */
    public static float song(BossState s, float t, boolean talking) {
        return talking && (s == BossState.P4_MUCHACHAS || s == BossState.P4_GOODTIME) ? 0.4F : 1;
    }

    /** That murmur; and where the last shot of the stands ends in P4_SOULS (client/Cinematic.GUARDIAN). */
    private static final float MURMUR = 0.045F;
    public static final int GIVEN = 294;

    /** 1 in a shot from {@code a} to {@code b}, down before its last cut (the bed takes some ticks to follow). */
    private static float shown(float t, int a, int b) { return t < a ? 0 : ramp(t, a, a + 4) * (1 - ramp(t, b - 7, b - 1)); }

    /** What his band lets out in those five shots ("when we pan to the mariachi scared they make no sounds"): {who (BandRole), ticks after p4.band}, and what (voice.band.*), under their
     *  breath until it goes, and as it goes; how loud, how high. Their mouths go by it (client/MariachiModel). */
    public record Cry(int who, int at, String line, float volume, float pitch) {}
    // (2026-12-28, the user: "when the mariachi are getting their souls taken, some of them are quiet": five of the twelve had nothing as theirs went. Every one of them now, each a voice of his own)
    public static final Cry[] CRIES = {new Cry(1, 2, "fear_a", 1.0F, 1.0F), new Cry(1, GOES[1], "torn_a", 1.0F, 1.0F),
            new Cry(5, 32, "fear_d", 1.0F, 1.0F), new Cry(4, GOES[4], "torn_c", 1.0F, 1.06F), new Cry(5, GOES[5], "torn_a", 1.0F, 1.12F), new Cry(6, GOES[6], "torn_b", 1.0F, 0.94F),
            new Cry(9, 76, "fear_c", 1.0F, 0.86F), new Cry(9, GOES[9], "torn_a", 1.0F, 0.8F),
            new Cry(10, 108, "fear_b", 1.0F, 1.05F), new Cry(2, GOES[2], "torn_c", 0.95F, 0.95F), new Cry(3, GOES[3], "torn_a", 0.95F, 1.06F), new Cry(7, GOES[7], "torn_b", 0.95F, 0.88F),
            new Cry(8, GOES[8], "torn_c", 0.95F, 1.12F), new Cry(10, GOES[10], "torn_a", 1.0F, 0.94F), new Cry(11, GOES[11], "torn_b", 1.0F, 1.08F),
            new Cry(12, 160, "fear_e", 1.0F, 1.0F), new Cry(12, GOES[12], "torn_b", 1.0F, 1.0F)};

    /** The mist draws off while he calls them: every one of them is to be seen, and what leaves them. */
    public static float fog(BossState s, float t) { return s == BossState.P4_BRETHREN ? Mth.lerp(ramp(t, 40, 200), 1, 0.12F) : s == BossState.P4_SOULS ? 0.12F : 0; }
}
