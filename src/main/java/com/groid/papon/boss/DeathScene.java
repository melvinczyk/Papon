package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Scene 7 of docs/FIGHT_CUTSCENES_HANDOFF.md (its fourth version, 2026-12-25, from the user's own beats), from the last blow (BossState.P5_FALL) to the coupon (P5_FAREWELL), as a function
 * of its tick, for the server that stands everybody, the client that draws it and the simulator (src/test, fight/Story). In the dead's bowl, about its middle, the band and the
 * throne at -z. P5_FALL: the last blow, and his way to the throne; P5_YOU: who you are; P5_GOODBYE: what that means; P5_LOOSE: the world without him; P5_THRONE: everything stops,
 * and the morning; P5_FAREWELL: goodbye. He is turned four times in it and every one of them is seen: over onto his front (roll), round into his singer's arms (catch), round to
 * the throne to see you on it (turnhim); from there he does not move.
 */
public final class DeathScene {
    private DeathScene() {}

    /** Where he falls, where he is held to the end, your seat on the throne (Coliseum.throne). */
    public static final double X = -2.4;
    public static final Vec3 FELL = new Vec3(X, 0, -16.4), END = new Vec3(X, 0, -19.9), SEAT = new Vec3(0, 11, -46.6), TOP = new Vec3(0, 10, -45.3);
    /** What they lent him goes out of him: the Final Guardian's size, and his own. */
    public static final float GREAT = 2.25F, HIS = 1.7F;

    public static int at(String beat) { return VoiceLines.beat("end." + beat, 100000); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    public static boolean on(BossState s) { return s.theEnd(); }

    public static int length(BossState s) {
        return at(switch (s) {
            case P5_FALL -> "fall_end";
            case P5_YOU -> "you_end";
            case P5_GOODBYE -> "goodbye_end";
            case P5_LOOSE -> "loose_end";
            case P5_THRONE -> "throne_end";
            default -> "farewell_end";
        });
    }

    private static boolean till(BossState s, BossState last) { return s.ordinal() <= last.ordinal(); }

    // ------------------------------------------------------------------ him

    /** How much of what he was given has gone out of him: feathers, wings, size. */
    public static float spent(BossState s, float t) { return s == BossState.P5_FALL ? ramp(t, at("land") + 4, at("stands") + 20) : 1; }

    public static float size(BossState s, float t) { return Mth.lerp(spent(s, t), GREAT, HIS); }

    public static Vec3 stand(BossState s, float t) {
        if (s != BossState.P5_FALL) return END.add(0, 0.10, 0);
        float land = at("land"), slid = at("slid");
        double k = Math.pow(Mth.clamp(t / land, 0, 1), 1.25), q = Mth.clamp((t - land) / (slid - land), 0, 1);
        if (t < at("crawl")) return new Vec3(X, 2.1 * 4 * k * (1 - k) * (1 - 0.2 * k), -5.4 - 6.4 * k - 4.6 * (1 - (1 - q) * (1 - q)));
        // on one hand, a pull at a time
        double z = FELL.z - 1.0 * pull(t, "drag1") - 1.0 * pull(t, "drag2") - 0.8 * pull(t, "drag3") - 0.7 * pull(t, "slides");
        return new Vec3(X, 0.10 * ramp(t, at("catch") - 1, at("catch")), z);
    }

    private static float pull(float t, String beat) { return ramp(t, at(beat) + 1, at(beat) + 20); }

    /**
     * The fight's way of facing (0: you, and the stands across from the band; 180: the throne). On his back his head is to the throne; over on his front (the clip rolls him) that is
     * the same as lying the other way, and the two are swapped on the cut (crawl). Every other turn is his singer's doing, and slow.
     */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> t < at("crawl") ? 0 : 180 + 180 * ramp(t, at("catch") + 10, at("catch") + 48);
            case P5_YOU, P5_GOODBYE -> 0;
            case P5_LOOSE -> 180 * round(t);
            default -> 180;
        };
    }

    /** Round to the throne (0..1), and it takes the two of them three goes: his maestro lifts, he pushes, and they are down again a little further round (heave1, 2, 3). */
    public static float round(float t) {
        float n = 0;
        for (int i = 1; i <= 3; i++) n += (i == 2 ? 0.38F : 0.31F) * ramp(t, at("heave" + i) + 7, at("heave" + i) + 25);
        return Math.min(1, n);
    }

    /** His own skin again, once the morning has been over him. */
    public static boolean skull(BossState s, float t) { return !passed(END, s, t); }

    /** How far the flowers have got over him, from that wrist (0..1; his arm is a third of it, his face the last); how much of that the wind has taken; nothing there but them. */
    public static float flowers(BossState s, float t) {
        if (s != BossState.P5_FAREWELL) return 0;
        float w = at("word");
        return t < w ? 0.30F * Mth.clamp((t - at("petal")) / (w - at("petal")), 0, 1) : 0.30F + 0.70F * Mth.clamp((t - w) / (at("faces") + 20 - w), 0, 1);
    }

    public static float taken(BossState s, float t) { return s == BossState.P5_FAREWELL ? Mth.clamp((t - at("faces") - 30) / (float) (at("gone") - at("faces") - 30), 0, 1) : 0; }

    /** The flowers are all of him there is to draw (every bit of him is under them by then). */
    public static boolean gone(BossState s, float t) { return s == BossState.P5_FAREWELL && t >= at("faces") + 28; }

    /** How the scar burns: less and less; and out. */
    public static float scar(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> 0.8F - 0.3F * ramp(t, 0, at("crawl"));
            case P5_YOU, P5_GOODBYE -> 0.45F + 0.08F * Mth.sin(t * 0.21F);
            case P5_LOOSE -> 0.4F + 0.3F * Mth.sin(clock(s, t) * 0.9F) * Mth.sin(clock(s, t) * 0.37F);
            case P5_THRONE -> 0.4F * (1 - ramp(t, at("himback"), at("himback") + 20));
            default -> 0;
        };
    }

    public static float black(BossState s, float t) { return s == BossState.P5_FAREWELL ? ramp(t, at("black"), at("black") + 50) : 0; }

    /** His own blood on them (tools/gen_wounds.py lens), whenever the picture is out of his eyes. */
    public static float lens(BossState s, float t) { return s != BossState.P5_FALL || t < at("look") || t >= at("notyet") - 4 && t < at("pov") || t >= at("catch") ? 0 : t < at("pov") ? 0.45F : Mth.lerp(ramp(t, at("tip"), at("tip") + 40), 0.55F, 0.9F); }

    /** And his lids over it (0..1): they come down, and he gets them up again, and every time it takes longer. */
    public static float shut(BossState s, float t) {
        if (s != BossState.P5_FALL || t < at("pov") || t >= at("catch")) return 0;
        float n = 1 - ramp(t, at("pov"), at("pov") + 14);
        for (float[] q : new float[][]{{at("pov") + 24, 6, 14}, {at("run1") - 14, 5, 12}, {at("run2") - 4, 9, 18}, {at("tip") + 30, 12, 20}}) n = Math.max(n, ramp(t, q[0], q[0] + q[1]) * (1 - ramp(t, q[0] + q[1] + 3, q[0] + q[1] + 3 + q[2])));
        return Math.max(n, ramp(t, at("catch") - 12, at("catch") - 2));
    }

    /** Out of his eyes: 0 not; 1 his arm out to it; 2 going over. (On his back, up at his own arm, is somebody else's eyes: the camera over his head.) */
    public static int eyes(BossState s, float t) { return s != BossState.P5_FALL || t < at("pov") || t >= at("catch") ? 0 : t < at("tip") ? 1 : 2; }

    // ------------------------------------------------------------------ his singer

    private static final Vec3 HIS_PLACE = new Vec3(0, 1, 5.6 - GuardianScene.B), CAUGHT = new Vec3(-2.6, 0, -22.7), HOLDS = new Vec3(-1.95, 0, -0.75), PLAYS = new Vec3(-4.75, 0, -21.0);
    /** On his knees before him, his face to his; and on his feet, before his own twelve. */
    public static final Vec3 BEFORE_HIM = END.add(0.62, 0, -2.75), TELLS = new Vec3(-4.9, 0, -26.2);
    /** How many of his steps to a block: he walks, wherever he goes (tools/gen_band_anims.py: walk has the same way of getting there). */
    private static float gets(float t, float from, float to) { return Mth.clamp((t - from) / (to - from), 0, 1); }

    /** Behind him, with an arm round him, whichever way the two of them are turned. */
    private static Vec3 holding(float yaw) { return END.add(HOLDS.yRot(-yaw * Mth.DEG_TO_RAD)); }

    public static Vec3 singer(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> {
                if (t >= at("catch")) yield CAUGHT.lerp(holding(0), ramp(t, at("catch") + 12, at("catch") + 48));
                // off the stage and over the sand to him, for as long as it takes: seconds, and he sees every one of them
                float from = at("pov") + 12;
                double k = Mth.clamp((t - from) / (at("catch") - from), 0, 1);
                k = k * (0.75 + 0.25 * k);
                double z = Mth.lerp(k, HIS_PLACE.z, CAUGHT.z);
                yield new Vec3(Mth.lerp(k, HIS_PLACE.x, CAUGHT.x), Mth.clamp((-32.6 - z) / 2, 0, 1), z);          // (off the stage's edge)
            }
            case P5_YOU, P5_GOODBYE, P5_LOOSE, P5_THRONE -> holding(yaw(s, t));
            // back with it, from the stage
            // round in front of him, on his knees (round_); up, and over to the others (stands_up); and
            default -> {
                if (t < at("round_") + 6) yield holding(180);
                if (t < at("stands_up")) {
                    float k = gets(t, at("round_") + 8, at("round_") + 50);
                    Vec3 a = holding(180), c = END.add(2.7, 0, -1.6);
                    yield a.lerp(c, k).lerp(c.lerp(BEFORE_HIM, k), k);
                }
                if (t < at("leaves")) yield BEFORE_HIM.lerp(TELLS, gets(t, at("stands_up") + 12, at("men") - 6));
                yield TELLS.lerp(PLAYS, gets(t, at("leaves") + 8, at("kneels") - 8));
            }
        };
    }

    public static float singerYaw(BossState s, float t) {
        if (s == BossState.P5_FALL) return -14 * ramp(t, at("catch") + 12, at("catch") + 48);
        if (s != BossState.P5_FAREWELL || t < at("round_") + 6) return -14 + yaw(s, t);
        if (t < at("leaves")) {
            // to his face; and then to theirs
            Vec3 p = singer(s, t);
            float him = facing(p, END.add(0.1, 0, 0)), from = Mth.lerp(ramp(t, at("round_") + 6, at("round_") + 30), 0, 1), them = facing(TELLS, new Vec3(-2.6, 0, -39));
            float a = 166 + Mth.wrapDegrees(him - 166) * from;
            return a + Mth.wrapDegrees(them - a) * ramp(t, at("stands_up") + 8, at("stands_up") + 34);
        }
        // round to him, and that way all the way there; and down beside him, a little out to you
        float them = facing(TELLS, new Vec3(-2.6, 0, -39)), way = facing(TELLS, PLAYS), there = facing(PLAYS, END.add(0.6, 0, -1.9));
        float a = them + Mth.wrapDegrees(way - them) * ramp(t, at("leaves"), at("leaves") + 14);
        return a + Mth.wrapDegrees(there - a) * ramp(t, at("kneels") - 14, at("kneels") + 8);
    }

    private static float facing(Vec3 from, Vec3 to) { return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90F; }

    /** What of him is on the man who tried to hold it shut. */
    public static boolean red(BossState s, float t) { return s != BossState.P5_FALL ? on(s) : t >= at("catch") + 8; }

    // ------------------------------------------------------------------ you

    /** How you are drawn: where, turned, your head off that (degrees, down is more), sunk by, leaning on; the arms (x, y, z) and legs as the player's model turns them. */
    public record You(Vec3 at, float yaw, float head, float pitch, float drop, float lean, float[] right, float[] left, float legR, float legL) {}

    /** The warrior's stance, exactly (tools/tale_props: warrior): the sword let down. */
    private static final float[] SWORD = {4, 0, 7}, FREE = {-10, 0, -7};

    private static float[] arm(float k, float[] a, float... b) { return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])}; }

    /** Where you stop, in front of him and a little to one side; you do not move from there until he sends you. */
    private static final Vec3 BEFORE = END.add(1.35, 0, 3.4);

    @Nullable
    public static You you(BossState s, float t) {
        switch (s) {
            case P5_FALL -> {
                // the end of the swing; and there you stay, for as long as he crawls
                float k = ramp(t, 0, 26);
                return new You(new Vec3(X + 0.2, 0, -3.6), 180, 0, -8 + 14 * k, 0, 8 * (1 - k), arm(k, new float[]{-120, -20, 10}, 4, 0, 7), arm(k, new float[]{20, 0, -14}, -10, 0, -7), 34 * (1 - k), -30 * (1 - k));
            }
            case P5_YOU, P5_GOODBYE -> {
                Vec3 from = BEFORE.add(0.3, 0, 4.6);
                double k = s == BossState.P5_GOODBYE ? 1 : ramp(t, at("step1") - 16, at("step3") + 6);
                Vec3 at = from.lerp(BEFORE, k);
                float g = Mth.sin((float) (k * 9.4)) * 26 * (float) Math.sin(Math.PI * k);
                return new You(at, toHim(at), 0, 16, 0, 0, SWORD, FREE, -g, g);
            }
            case P5_LOOSE -> {
                Vec3 foot = new Vec3(0, 0, -22.4);
                float a = at("steps") + 10, b = at("climb") + 4, up = ramp(t, at("quake") + 6, at("quake") + 20);
                if (t < a) return new You(BEFORE, toHim(BEFORE), 0, 16 - 30 * up * (1 - ramp(t, at("happening"), at("happening") + 14)), 0, 0, SWORD, FREE, 0, 0);
                double q = t < b ? (t - a) / (b - a) : (t - b) / (at("loose_end") - 6 - b);
                Vec3 mid = new Vec3(0.3, 0, -19.6), p = t < b ? BEFORE.lerp(mid, q).lerp(mid.lerp(foot, q), q) : foot.lerp(TOP, Math.min(1, q));
                p = new Vec3(p.x, climbed(p.z), p.z);
                float g = Mth.sin((float) ((BEFORE.z - p.z) * 1.9)), run = ramp(t, a, a + 5) * (1 - ramp(t, at("loose_end") - 26, at("loose_end") - 6)), slow = t < b ? 1 : 0.8F;
                return new You(p, t < b ? 180 + 20 * (1 - ramp(t, a, b)) : 180, 0, -12, 0, 10 * run * slow, new float[]{50 * g * run * slow, 0, 6}, new float[]{-50 * g * run * slow, 0, -6}, -46 * g * run * slow, 46 * g * run * slow);
            }
            case P5_THRONE, P5_FAREWELL -> {
                boolean later = s == BossState.P5_FAREWELL;
                float turn = later ? 1 : ramp(t, at("turn"), at("turn") + 32), sit = later ? 1 : ramp(t, at("sit") - 16, at("sit") + 3), nod = later ? Mth.sin(Mth.clamp((t - at("yousit") - 18) / 22F, 0, 1) * Mth.PI) : 0;
                float down = later ? 1 : ramp(t, at("guard") + 20, at("guard") + 60);
                return new You(TOP.lerp(new Vec3(SEAT.x, TOP.y, SEAT.z), sit).add(0, sit, 0), 180 + 180 * turn, 5 * down, 4 + 12 * down + 14 * nod, 0.62F * sit, 0, arm(sit, SWORD, -40, 0, 13), arm(sit, FREE, -40, 0, -13), -86 * sit, -86 * sit);
            }
            default -> { return null; }
        }
    }

    private static float toHim(Vec3 at) { return (float) (Mth.atan2(END.z - at.z, END.x - at.x) * Mth.RAD_TO_DEG) - 90F; }

    /** What he sees where you stand: the warrior of the prophecy, in exactly your shape, made of smoke; on the drum, and the picture does not move for it. */
    public static boolean warrior(BossState s, float t) { return s == BossState.P5_YOU && (t >= at("flash") && t < at("flash1") || t >= at("flash2") && t < at("it")); }

    /** Your fist, in the bowl. */
    public static Vec3 hand(You y, boolean right) {
        double g = right ? 1 : -1, px = 0.9375 / 16;
        float[] a = right ? y.right : y.left;
        Vec3 f = Vec3.directionFromRotation(0, y.yaw), r = new Vec3(-f.z, 0, f.x), up = new Vec3(0, 1, 0);
        double lean = Math.toRadians(y.lean), x = Math.toRadians(-a[0]), in = Math.toRadians(a[1]), out = Math.toRadians(a[2]);
        Vec3 fw = f.scale(Math.cos(in)).add(r.scale(Math.sin(in))), arm = up.scale(-Math.cos(x) * Math.cos(out)).add(fw.scale(Math.sin(x))).add(r.scale(Math.sin(out) * Math.cos(x)));
        Vec3 shoulder = up.scale(22 * Math.cos(lean)).add(f.scale(22 * Math.sin(lean))).add(r.scale(6 * g));
        return y.at.add(0, -y.drop, 0).add(shoulder.add(arm.scale(9.5)).scale(px));
    }

    // ------------------------------------------------------------------ the steps to it

    public static final int STEPS = 20;
    public static final double RISE = 0.5, TREAD = 1.1, FOOT = -23.6;

    /** The top of step {@code i}, its middle. */
    public static Vec3 step(int i) { return new Vec3(0, RISE * (i + 1), FOOT - TREAD * i); }

    /** How far step {@code i} has come up out of the ground (0..1); and back into it, the top one first, as his serpents come home (the user: "the stairs need to go away"). */
    public static float risen(int i, BossState s, float t) { return s == BossState.P5_LOOSE ? ramp(t, at("steps") + i * 2.4F, at("steps") + i * 2.4F + 12) : till(s, BossState.P5_GOODBYE) ? 0 : s == BossState.P5_FAREWELL ? 0 : 1 - ramp(t, at("sky") + (STEPS - 1 - i) * 1.9F, at("sky") + (STEPS - 1 - i) * 1.9F + 16); }

    /** How high you are over the sand there, going up them. */
    private static double climbed(double z) { return Mth.clamp((FOOT + TREAD / 2 - z) / TREAD * RISE + 0.1, 0, TOP.y); }

    /** The throne he kept warm: it goes cold without him, and it is warm again under you. */
    public static float steam(BossState s, float t) { return s == BossState.P5_LOOSE ? 1 - ramp(t, at("day"), at("quake")) : s == BossState.P5_THRONE ? ramp(t, at("guard"), at("guard") + 40) : 1; }

    // ------------------------------------------------------------------ the world without a guardian

    /** Whether time has stopped: you sat down. It goes on again, for each of them, as the morning comes over him ({@link #passed}); his serpents are the only ones it does not hold. */
    public static boolean still(BossState s, float t) { return s == BossState.P5_THRONE && t >= at("still") && t < at("dawn"); }

    /** Whether it has stopped for whoever is there. */
    public static boolean still(Vec3 p, BossState s, float t) { return s == BossState.P5_THRONE && t >= at("still") && !passed(p, s, t); }

    /** How slowly everything goes while you climb (P5_LOOSE climb, to P5_THRONE pulse). */
    public static final float SLOW = 0.3F;

    /** How fast time is going (1; SLOW; and it is only {@link #still} that is nothing). */
    public static float pace(BossState s, float t) { return s == BossState.P5_LOOSE && t >= at("climb") || s == BossState.P5_THRONE && t < at("pulse") ? SLOW : 1; }

    /** The clock the whole world goes by, on through all of it: slowly while you climb, and it stands while everything does. */
    public static float clock(BossState s, float t) {
        float n = 0;
        for (BossState q = BossState.P5_FALL; q != s && q != BossState.P5_FAREWELL; q = BossState.values()[q.ordinal() + 1]) n += gone(q);
        return n + ticked(s, t);
    }

    /** ...and by whoever is there: from the moment the morning has been over him. */
    public static float clock(Vec3 p, BossState s, float t) {
        if (s.ordinal() < BossState.P5_THRONE.ordinal() || s == BossState.P5_THRONE && t < at("still")) return clock(s, t);
        float since = s == BossState.P5_FAREWELL ? t + at("throne_end") - over(p) : t - over(p);
        return clock(BossState.P5_THRONE, at("still")) + Math.max(0, since);
    }

    /** How far whoever is there has fallen behind the ticks there have been since the last blow: what everything that has a clock of its own takes off it. */
    public static float lag(Vec3 p, BossState s, float t) {
        float n = t;
        for (BossState q = BossState.P5_FALL; q != s; q = BossState.values()[q.ordinal() + 1]) n += length(q);
        return n - clock(p, s, t);
    }

    /** The tick of P5_THRONE the morning gets to that place on. */
    private static float over(Vec3 p) { return at("dawn") + (Mth.sqrt(WAVE * WAVE + 4 * GAINS * Math.max(0, (float) Math.hypot(p.x - SEAT.x, p.z - SEAT.z) - 1)) - WAVE) / (2 * GAINS); }

    /** World ticks in all of {@code s}. */
    private static float gone(BossState s) { return ticked(s, length(s)); }

    private static float ticked(BossState s, float t) {
        if (s == BossState.P5_LOOSE) return Math.min(t, at("climb")) + SLOW * Math.max(0, t - at("climb"));
        if (s == BossState.P5_THRONE) return SLOW * Math.min(t, at("pulse")) + Mth.clamp(t - at("pulse"), 0, at("still") - at("pulse"));
        return t;
    }

    /** What the sky goes by: the same, and on again as his serpents go up. From 0 as the first day breaks. */
    public static float loose(BossState s, float t) {
        float n = s == BossState.P5_THRONE ? gone(BossState.P5_LOOSE) + ticked(s, t) : ticked(s, t);
        return s == BossState.P5_THRONE ? n + Math.max(0, t - at("rise")) : n;
    }

    @Nullable private static int[] turns;

    /**
     * The ticks it turns on, on {@link #loose}'s clock, day first. Once, for a second, and back: it could have been nothing. Then again, for longer; and sooner, and sooner, as fast as it
     * can be borne (never two within seven of each other: more than three a second is not safe to look at); and it is day when everything stops. As they go up it goes on; it stops at night.
     */
    private static int[] turns() {
        if (turns != null) return turns;
        List<Integer> l = new ArrayList<>(List.of(0, at("dark"), at("begun") + (at("quake") - at("begun")) * 2 / 5, at("begun") + (at("quake") - at("begun")) * 7 / 10));       // (and over his face, as he says it)
        float still = loose(BossState.P5_THRONE, at("still")), stop = loose(BossState.P5_THRONE, at("stop"));
        double t = at("quake") + 4, step = 52;
        for (; t < still - 7; t += step, step = Math.max(11, step * 0.84)) l.add((int) t);
        if (l.size() % 2 == 0) l.remove(l.size() - 1);                       // (day, when everything stops)
        List<Integer> up = new ArrayList<>();
        step = 13;
        for (t = still + 6; t < stop - 6; t += step, step = Math.max(7, step - 0.3)) up.add((int) t);
        if (up.size() % 2 == 0) up.remove(up.size() - 1);
        l.addAll(up);
        return turns = l.stream().mapToInt(i -> i).toArray();
    }

    /** How much of it is night (0..1), of those two. */
    private static float dark(float loose) {
        float n = 1;
        int[] l = turns();
        for (int i = 0; i < l.length && l[i] <= loose; i++) n = Mth.lerp(ramp(loose, l[i], l[i] + 3), n, i % 2 == 0 ? 0 : 1);
        return n;
    }

    private static boolean turning(BossState s, float t) { return s == BossState.P5_LOOSE || s == BossState.P5_THRONE; }

    public static float night(BossState s, float t) {
        if (till(s, BossState.P5_GOODBYE)) return 0.92F;
        return turning(s, t) ? 0.92F * dark(loose(s, t)) * (s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn"), at("dawn") + 40) : 1) : 0;
    }

    /** How hard it rains, how hard it snows, of what the picture can take: the one by night and the other by day, and before long the two of them at once. */
    public static float rain(BossState s, float t) { return !turning(s, t) || s == BossState.P5_LOOSE && t < at("quake") + 40 ? 0 : still(s, t) ? 0.8F : Math.max(both(s, t), dark(loose(s, t))) * dry(s, t); }

    public static float snow(BossState s, float t) { return !turning(s, t) || s == BossState.P5_LOOSE && t < at("quake") + 76 ? 0 : still(s, t) ? 0.8F : Math.max(both(s, t), 1 - dark(loose(s, t))) * dry(s, t); }

    private static float both(BossState s, float t) { return s == BossState.P5_LOOSE ? 0.8F * ramp(t, at("frost"), at("wild")) : 0.8F; }

    private static float dry(BossState s, float t) { return s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn"), at("dawn") + 90) : 1; }

    /** How hard all of it is shaking (0..1). */
    public static float quake(BossState s, float t) {
        if (s == BossState.P5_LOOSE) return t < at("climb") ? Math.max(0.3F * ramp(t, at("dark"), at("quake")), ramp(t, at("quake"), at("quake") + 8) * (0.7F + 0.5F * ramp(t, at("hurrying"), at("wild")))) + Math.max(jolt(t), lurch(t)) : 0.12F;
        if (s == BossState.P5_THRONE && t >= at("rise") && t < at("back")) return t < at("dawn") ? 0.15F + 0.85F * ramp(t, at("rise"), at("stop")) : 1.6F * (1 - ramp(t, at("dawn"), at("back") - 10));
        return s != BossState.P5_THRONE || t >= at("still") ? 0 : t < at("pulse") ? 0.10F : 1;
    }

    /** One of them has just gone through something. */
    private static float jolt(float t) {
        float n = 0;
        for (Strike k : strikes()) if (t >= k.when && t < k.when + 26) n = Math.max(n, 1.7F * k.size * (1 - (t - k.when) / 26));
        return n;
    }

    /** What you sitting down sends out over the sand, in blocks from the throne; nothing before, or once everything has stopped where it was: it hangs there. */
    public static float pulse(BossState s, float t) { return s != BossState.P5_THRONE || t < at("pulse") || t > at("dawn") ? -1 : 1 + 2.3F * Math.min(t - at("pulse"), at("still") - at("pulse")); }

    /** Blocks a tick, over the heads of a stadium; and what it gains on that every tick. */
    static final float WAVE = 0.45F, GAINS = 0.0054F;

    /** Behind where the morning has got to, in blocks from the throne: nothing before it breaks, everywhere after. */
    public static float wave(BossState s, float t) { return s == BossState.P5_FAREWELL ? 400 : s != BossState.P5_THRONE || t < at("dawn") ? -1 : 1 + (t - at("dawn")) * (WAVE + GAINS * (t - at("dawn"))); }

    /** The morning has been over that place. */
    public static boolean passed(Vec3 p, BossState s, float t) { return wave(s, t) > Math.hypot(p.x - SEAT.x, p.z - SEAT.z); }

    /**
     * What it does to the picture (client/YearFx): how far it is in halves, all of it hot or cold (-1..1), how much the light has gone out of it, how far the morning has come from
     * the throne, how much of it there is.
     */
    public record Year(float halves, float cold, float dusk, float wave, float dawn) {
        public boolean nothing() { return halves <= 0 && cold == 0 && dusk <= 0 && wave < 0 && dawn <= 0; }
    }

    public static Year year(BossState s, float t) {
        return switch (s) {
            case P5_LOOSE -> new Year(0, 0.34F * snow(s, t) * (1 - 0.6F * dark(loose(s, t))), 0, -1, 0);
            case P5_THRONE -> new Year(0, 0.42F * snow(s, t) * (1 - ramp(t, at("dawn"), at("dawn") + 20)), 0, wave(s, t), ramp(t, at("dawn"), at("dawn") + 60));
            case P5_FAREWELL -> new Year(0, 0, 0, -1, 1);
            default -> new Year(0, 0, 0, -1, 0);
        };
    }

    // ------------------------------------------------------------------ the sun and the moon

    /** One of them in the sky: which way (a unit from anybody's eye), how big (blocks at a hundred), how much of it. */
    public record Orb(Vec3 way, float size, float alpha) {}

    /** {@code az} off the throne's way, to the right of it as you look at it; {@code el} up. */
    private static Vec3 way(double az, double el) {
        double a = Math.toRadians(az), e = Math.toRadians(el);
        return new Vec3(Math.sin(a) * Math.cos(e), Math.sin(e), -Math.cos(a) * Math.cos(e));
    }

    /** What the sky does to all of it as it goes (2026-12-27, the user: "make it even more intense when it starts because it's quiet and bland"): the beat, ticks after, how hard. */
    public record Lurch(String beat, int after, float hard) {
        public int when() { return at(beat) + after; }
    }

    public static final List<Lurch> LURCHES = List.of(new Lurch("day", 0, 2.4F), new Lurch("dark", 0, 1.9F), new Lurch("quake", 0, 3.0F));

    /** Lightning out of the crack in it, onto the top of the house: {beat, ticks after, x, z}. */
    public record Bolt(String beat, int after, double x, double z) {
        public int when() { return at(beat) + after; }
    }

    public static final List<Bolt> BOLTS = List.of(new Bolt("dark", 4, -26, -50), new Bolt("dark", 19, 30, -48), new Bolt("begun", 58, 14, -58), new Bolt("quake", 3, -14, -57), new Bolt("quake", 22, 46, -34),
            new Bolt("fear", 9, 34, 50), new Bolt("bandfear", 8, 44, -38), new Bolt("wild", 14, -48, 26));

    /** How far the sky is torn (0..1): a rent, then more of it with everything that goes; and it shuts as you set foot on the steps, and all of that goes out from under it. */
    public static float torn(BossState s, float t) {
        return s != BossState.P5_LOOSE ? 0 : (0.36F * ramp(t, 0, 9) + 0.20F * ramp(t, at("dark"), at("dark") + 7) + 0.44F * ramp(t, at("quake"), at("quake") + 16)) * (1 - ramp(t, at("steps"), at("climb") - 4));
    }

    private static float lurch(float t) {
        float n = 0;
        for (Lurch l : LURCHES) if (t >= l.when() && t < l.when() + 24) n = Math.max(n, l.hard * (1 - (t - l.when()) / 24) * (1 - (t - l.when()) / 24));
        return n;
    }

    /** Each time it comes round it is somewhere else; and till you are on the steps it does not stand there either: up over the wall and across, as if it was thrown. */
    private static Vec3 round(float loose, boolean day) {
        int[] all = turns();
        int last = -1;
        for (int i = day ? 0 : 1; i < all.length && all[i] <= loose; i += 2) last = i;
        Vec3 there = stands(loose, day);
        if (last < 0 || all[last] >= at("steps")) return there;
        double q = loose - all[last], u = Math.min(1.3, q / Math.max(16, (last + 1 < all.length ? all[last + 1] : all[last] + 16) - all[last])), up = Math.toDegrees(Math.asin(there.y)), az = Math.toDegrees(Math.atan2(there.x, -there.z));
        return way(az + (last % 4 < 2 ? 1 : -1) * (-34 + 60 * u), -8 + (up + 12) * (1 - Math.pow(1 - Math.min(1, u * 1.5), 3)));
    }

    private static Vec3 stands(float loose, boolean day) {
        int[] l = turns();
        int n = 0;
        while (n < l.length && l[n] <= loose) n++;
        n = day ? (n - 1) / 2 : n / 2;
        return way((day ? -34 : 30) + 26 * Math.sin(n * 2.4), 34 + 12 * Math.sin(n * 1.7 + 1));
    }

    public static Orb sun(BossState s, float t) {
        if (s == BossState.P5_FAREWELL) return new Orb(way(-31, 25 + t * 0.0022), 21, 1);
        if (!turning(s, t) || s == BossState.P5_LOOSE && t < at("day")) return new Orb(way(-60, -20), 15, 0);
        float after = s == BossState.P5_THRONE ? ramp(t, at("dawn") - 4, at("dawn") + 30) : 0;
        return after > 0 ? new Orb(way(-31, -4 + 29 * after), 21, 1) : new Orb(round(loose(s, t), true), 15, 1 - dark(loose(s, t)));
    }

    public static Orb moon(BossState s, float t) {
        if (till(s, BossState.P5_GOODBYE) || s == BossState.P5_LOOSE && t < at("day")) return new Orb(way(0, 38), 16, 1);
        if (s == BossState.P5_FAREWELL) return new Orb(way(60, 20), 12, 0);
        return new Orb(round(loose(s, t), false), 16, dark(loose(s, t)) * (s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn") - 6, at("dawn") + 4) : 1));
    }

    // ------------------------------------------------------------------ his serpents: yours

    // One way through the air each, from the last blow to your throne, and where each of them is on it is only ever how far it has gone: nothing about them is ever put anywhere.

    private static Vec3 spline(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double t2 = t * t, t3 = t2 * t;
        return b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t2)).add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t3)).scale(0.5);
    }

    /** A way through the air, a point a block; and how far along it each of its knots is. */
    private record Line(List<Vec3> way, double[] knots) {
        Vec3 at(double q) {
            q = Mth.clamp(q, 0, way.size() - 1.001);
            int i = (int) q;
            return way.get(i).lerp(way.get(i + 1), q - i);
        }
    }

    private static Line spun(List<Vec3> knots) {
        List<Vec3> out = new ArrayList<>();
        double[] at = new double[knots.size()];
        double left = 0;
        Vec3 was = knots.get(0);
        out.add(was);
        for (int i = 0; i + 1 < knots.size(); i++) {
            Vec3 a = i == 0 ? knots.get(0).scale(2).subtract(knots.get(1)) : knots.get(i - 1), d = i + 2 < knots.size() ? knots.get(i + 2) : knots.get(i + 1).scale(2).subtract(knots.get(i));
            for (int j = 1; j <= 60; j++) {
                Vec3 p = spline(a, knots.get(i), knots.get(i + 1), d, j / 60.0);
                double far = p.distanceTo(was);
                while (far > 1e-9 && left + far >= 1) {
                    was = was.lerp(p, (1 - left) / far);
                    far = p.distanceTo(was);
                    left = 0;
                    out.add(was);
                }
                left += far;
                was = p;
            }
            at[i + 1] = out.size() - 1;
        }
        return new Line(out, at);
    }

    private static final Line[] FLIES = new Line[2];
    /** Which of its knots it comes to a stop on; which it is at the top of all of it on; and which is your seat. */
    private static final int[] STOPS = new int[2], TOPS = new int[2], GROUNDS = new int[2];
    /** The world's ticks since the first day broke, and how far along its way it is by then: it is wherever that has it, smoothly from the one to the next. */
    private static final double[][] WHEN = new double[2][], WHERE = new double[2][];

    /** One of them has gone through the bowl: where, on which tick of P5_LOOSE, how big a hole (1 the biggest), into the sand, up out of it or along the stands; and how long it is going through it. */
    public record Strike(Vec3 at, float when, float size, boolean floor, boolean out, float passing) {
        /** Only coming down (Ruin), and none of them in it. */
        public boolean falls() { return !floor && passing < 0; }
    }

    private static List<Strike> strikes;

    public static List<Strike> strikes() {
        if (strikes != null) return strikes;
        flies(0);
        flies(1);
        for (Ruin.Bite b : Ruin.BITES) if (!b.struck()) HITS.add(new Strike(b.at(), b.when(), 0.6F, false, false, -1));
        return strikes = List.copyOf(HITS);
    }

    private static final List<Strike> HITS = new ArrayList<>();

    /** Before the world goes wrong, a tick of it. */
    private static final double CALM = 0.9, LONG = 210;

    /** What it goes for, once it is nobody's: {x, y, z}, or {x, y, z, what (0 only on time, 1 into the sand, 2 out of it, 3 the stands)} and the beat it is there on, and ticks after. */
    private static final Object[][][] HUNTS = {{
            {34, 50, 12, 0, "quake", -8}, {22, 40, 12}, {11, 0, 4, 1, "strike1", 0}, {5, -15, -4}, {9, -15, -22}, {17, 0, -31, 2, "burst", 0}, {19, 26, -35}, {4, 37, -16, 0, "hurrying", 0}, {-24, 28, 10}, {-46, 18, 20, 3, "wild", 8}, {-50, 22, -8},
            {-24, 32, -4}, {6, 24, 10}, {20, 0, 18, 1, "ruin", 26}, {26, -15, 8}, {22, -15, -8}, {17, 0, -14, 2, "go", 4}, {14, 20, -10}, {-8, 27, -6}, {-22, 22, -20, 0, "climb2", 0}, {-9, 13.5, -31}, {3, 12.0, -33, 0, "slow2", 30}, {17, 15, -29}, {34, 26, -8}, {28, 34, 22}, {0, 38, 32}},
            {{-24, 46, 20, 0, "quake", 0}, {-14, 28, 44}, {8, 18.5, 50}, {27, 17.5, 49, 3, "rake", 0}, {47, 21, 38}, {58, 28, 6}, {36, 36, -22}, {4, 34, 0, 0, "hurrying", 0}, {-10, 20, 12}, {-17, 0, 6, 1, "strike2", 0}, {-20, -15, -4}, {-32, -15, -12},
            {-37, 0, -8, 2, "ruin", 6}, {-40, 24, 2}, {-22, 36, 20}, {8, 34, 14}, {4, 30, -14}, {-18, 20, -34}, {-33, 16, -41, 3, "take", 14}, {-52, 22, -22}, {-46, 32, 10, 0, "climb", 0}, {-16, 36, 28}}};

    /** The two of them: round the sky, high; down through the bowl of it, and through it again; caught at the throne; up round it, one on either side of the other; and down onto it. */
    private static Line flies(int kind) {
        if (FLIES[kind] != null) return FLIES[kind];
        int g = kind == 0 ? 1 : -1;
        List<Vec3> l = new ArrayList<>();
        // round and round, and it comes down lower: 1.2 turns of it are more than they need from the last blow
        for (int i = -34; i < 0; i++) {
            double a = Math.PI / 2 * (1 - g) + g * i * 0.42, k = Math.min(1, -i / 8.0);
            l.add(new Vec3(Math.cos(a) * (46 + 34 * k), 44 + 26 * k + 5 * Math.sin(i * 1.3 + kind), Math.sin(a) * (40 + 32 * k)));
        }
        List<int[]> on = new ArrayList<>();                                    // (knot, tick, what)
        for (Object[] h : HUNTS[kind]) {
            if (h.length > 3) on.add(new int[]{l.size(), at((String) h[4]) + (int) h[5], (int) h[3]});
            l.add(new Vec3(((Number) h[0]).doubleValue(), ((Number) h[1]).doubleValue(), ((Number) h[2]).doubleValue()));
        }
        // the last of it: round behind the far stands, over his head, and at the throne from either side
        for (double[] p : new double[][]{{-30, 34, 26}, {-40, 34, -2}, {-27, 27, -14}, {-9.5, 20.5, -26}}) l.add(new Vec3(p[0] * g, p[1] + kind * 2, p[2]));
        STOPS[kind] = l.size() - 1;
        // round his canopy, close, and up: the one always across from the other, wider the higher they are
        double from = Math.toRadians(kind == 0 ? 117.8 : 62.2), turn = Math.toRadians(2340 - (kind == 0 ? 0 : 124.4));
        for (int i = 1; i <= 48; i++) {
            double k = i / 48.0, a = from + turn * k, r = k < 0.10 ? Mth.lerp(k / 0.10, 20.4, 12.5) : 12.5 + 17 * Math.pow((k - 0.10) / 0.90, 1.2);
            l.add(new Vec3(Math.cos(a) * r, 21 + kind + 82 * Math.pow(k, 1.12), -44 + Math.sin(a) * r));
        }
        Vec3 top = l.get(l.size() - 1);
        TOPS[kind] = l.size() - 1;
        l.add(new Vec3(top.x * 0.55 - (top.z + 44) * 0.4, 113, -44 + (top.z + 44) * 0.55 + top.x * 0.4));
        GROUNDS[kind] = l.size() + 4;
        for (double[] p : new double[][]{{3, 104, -44}, {3, 84, -45.5}, {2.4, 56, -46.4}, {1.6, 30, -46.6}, {1.2, 13, -46.6}, {1.2, -20, -46.6}, {1.2, -60, -46.6}, {1.2, -120, -46.6}, {1.2, -260, -46.6}}) l.add(new Vec3(p[0] * g, p[1], p[2]));
        FLIES[kind] = spun(l);
        int n = on.size() + 1;
        WHEN[kind] = new double[n];
        WHERE[kind] = new double[n];
        for (int i = 0; i < n; i++) {
            WHEN[kind][i] = i + 1 < n ? ticked(BossState.P5_LOOSE, on.get(i)[1]) : gone(BossState.P5_LOOSE) + ticked(BossState.P5_THRONE, at("still"));
            WHERE[kind][i] = FLIES[kind].knots[i + 1 < n ? on.get(i)[0] : STOPS[kind]];
        }
        for (int[] o : on) if (o[2] > 0) {
            Vec3 p = l.get(o[0]);
            float gone = 0;
            while (gone < 160 && along(kind, ticked(BossState.P5_LOOSE, o[1]) + gone) < FLIES[kind].knots[o[0]] + LONG) gone += 2;
            HITS.add(new Strike(p, o[1], o[2] == 3 ? 0.85F : o[2] == 2 ? 0.9F : 1, o[2] != 3, o[2] == 2, gone));
        }
        return FLIES[kind];
    }

    /** How far along its way it is, {@code c} of the world's ticks after the first day broke: through every key, never back. */
    private static double along(int kind, double c) {
        double[] x = WHEN[kind], y = WHERE[kind];
        if (c <= x[0]) return y[0] - CALM * (x[0] - c);
        int n = x.length, i = 0;
        while (i + 2 < n && c >= x[i + 1]) i++;
        double h = x[i + 1] - x[i], d = (y[i + 1] - y[i]) / h, a = i == 0 ? d : slope(x, y, i), b = i + 2 == n ? d : slope(x, y, i + 1), u = Mth.clamp((c - x[i]) / h, 0, 1), u2 = u * u, u3 = u2 * u;
        return y[i] * (2 * u3 - 3 * u2 + 1) + h * a * (u3 - 2 * u2 + u) + y[i + 1] * (3 * u2 - 2 * u3) + h * b * (u3 - u2);
    }

    /** Between what it was doing and what it is going to (harmonic: never past either). */
    private static double slope(double[] x, double[] y, int i) {
        double a = (y[i] - y[i - 1]) / (x[i] - x[i - 1]), b = (y[i + 1] - y[i]) / (x[i + 1] - x[i]);
        return a <= 0 || b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    /** How far along its way its snout is. */
    private static double flown(int kind, BossState s, float t) {
        Line l = flies(kind);
        double stop = l.knots[STOPS[kind]], top = l.knots[TOPS[kind]], ground = l.knots[GROUNDS[kind]];
        if (s == BossState.P5_THRONE && t >= at("rise")) {
            // from nothing to as fast as they can; and off the top of it, straight down
            float up = at("stop") - at("rise"), d = Math.min(t, at("stop")) - at("rise"), k = d / up;
            double q = stop + (top - stop) * (0.55 * k * k + 0.45 * k * k * k);
            float f = Mth.clamp((t - at("stop")) / (at("dawn") - at("stop")), 0, 1.6F);
            return q + (ground - top) * f * (0.7 + 0.3 * f);
        }
        return along(kind, clock(s, t) - clock(BossState.P5_LOOSE, 0));
    }

    private static final Line[] GUARD = new Line[2];

    /** Down out of the morning, round its post of the canopy, up it, and the head leaning in beside you. */
    private static Line post(int kind) {
        if (GUARD[kind] != null) return GUARD[kind];
        int g = kind == 0 ? -1 : 1;
        List<Vec3> l = new ArrayList<>();
        for (double[] p : new double[][]{{26, 58, 8}, {24, 44, -8}, {19, 30, -22}, {14, 17, -31}, {11, 9, -36}, {8.6, 3.4, -39.5}}) l.add(new Vec3(g * p[0], p[1], p[2]));
        for (int i = 33; i >= 0; i--) {
            double a = -Math.PI / 2 + i * Math.PI / 4;
            l.add(new Vec3(g * (5.5 + 1.55 * Math.cos(a + Math.PI)), 13.3 - i * 0.31, -42.5 + 1.55 * Math.sin(a)));
        }
        for (double[] p : new double[][]{{5.4, 13.4, -44.7}, {3.9, 13.0, -45.2}, {2.9, 12.3, -44.6}, {2.5, 11.7, -43.3}}) l.add(new Vec3(g * p[0], p[1], p[2]));
        return GUARD[kind] = spun(l);
    }

    /** Where it is, {@code u} blocks behind its snout; its body as big as {@link #coil}. */
    public static Vec3 serpent(int kind, BossState s, float t, double u) {
        if (warrior(s, t)) return vision(kind, t, u);
        if (!guards(s, t)) return flies(kind).at(flown(kind, s, t) - u);
        Line l = post(kind);
        double end = l.way.size() - 1.001, k = s == BossState.P5_FAREWELL ? 1 : Mth.clamp((t - at("sky")) / (at("guard") + 34 - at("sky")), 0, 1);
        return l.at(end * (0.12 + 0.88 * (1 - (1 - k) * (1 - k))) - u).add(0, 0.05 * Math.sin((s == BossState.P5_THRONE ? t : t + length(BossState.P5_THRONE)) * 0.05 + kind) * Math.max(0, 1 - u / 3) * ramp((float) k, 0.95F, 1), 0);
    }

    /** What their feathers go by: they are out of it before anybody. */
    public static float ruffled(BossState s, float t) { return s == BossState.P5_THRONE ? clock(s, Math.min(t, at("still"))) + Math.max(0, t - at("heads")) : s == BossState.P5_FAREWELL ? clock(BossState.P5_THRONE, at("still")) + t + length(BossState.P5_THRONE) - at("heads") : clock(s, t); }

    /** How big it is, of the size it goes round the sky at. */
    public static float coil(int kind, BossState s, float t) { return guards(s, t) ? 0.15F : warrior(s, t) ? 0.125F : 1; }

    /** How much light there is on them: none, in what he sees behind you. */
    public static float shade(BossState s, float t) { return warrior(s, t) ? 0.16F : 1; }

    private static final Line[] VISION = new Line[2];

    /** What he sees behind you: one of them up out of the smoke at either side, over your shoulders, and its head down at him. */
    private static Vec3 vision(int kind, float t, double u) {
        Vec3 f = END.subtract(BEFORE).multiply(1, 0, 1).normalize(), r = new Vec3(-f.z, 0, f.x);
        if (VISION[kind] == null) {
            int g = kind == 0 ? -1 : 1;
            List<Vec3> l = new ArrayList<>();
            // {to the side, up, toward him}
            for (double[] p : new double[][]{{5.2, -14, -4}, {3.6, -5, -3.4}, {1.7, -1.4, -2.6}, {1.2, 0.2, -2.3}, {2.1, 1.0, -2.2}, {2.7, 1.8, -2.5}, {2.6, 2.7, -2.7}, {2.2, 3.05, -2.2}, {1.85, 2.8, -1.3}, {1.6, 2.35, -0.5}, {1.35, 1.95, 0.25}}) l.add(BEFORE.add(r.scale(p[0] * g)).add(f.scale(p[2])).add(0, p[1], 0));
            VISION[kind] = spun(l.stream().map(q -> q.scale(8)).toList());          // (a point an eighth of a block)
        }
        Line l = VISION[kind];
        double k = Math.max(0, 1 - u / 5), sway = t * 0.045 + kind * 2.1;
        return l.at(l.way.size() - 1.001 - u * 8).scale(0.125).add(r.scale(0.16 * k * Math.sin(sway))).add(0, 0.12 * k * Math.sin(sway * 1.7 + 1), 0);
    }

    /** They can be seen: not once they are only light, nor again until they come down out of the morning, yours. */
    public static boolean seen(BossState s, float t) { return s != BossState.P5_THRONE || t < at("dawn") + 6 || guards(s, t); }

    /** How much of each is light: as they come down, all of them. */
    public static float light(BossState s, float t) { return s == BossState.P5_THRONE ? ramp(t, at("stop") - 12, at("stop") + 14) * (1 - ramp(t, at("dawn") + 4, at("dawn") + 26)) : 0; }

    /** Its head round to you, slowly, with nothing else in the world moving (0..1); and away. */
    public static float looks(BossState s, float t) { return s == BossState.P5_THRONE && t < at("rise") + 10 ? ramp(t, at("heads"), at("heads") + 48) * (1 - ramp(t, at("rise"), at("rise") + 10)) : 0; }

    public static float jaw(int kind, BossState s, float t) {
        float r = ruffled(s, t);
        if (warrior(s, t)) return 0.62F + 0.20F * Mth.sin(t * 0.09F + kind * 2);
        if (s == BossState.P5_LOOSE) return ramp(t, at("quake"), at("quake") + 10) * (0.55F + 0.45F * Mth.sin(r * 0.13F + kind * 2));
        if (s == BossState.P5_THRONE && !guards(s, t)) {
            float held = 0.55F + 0.45F * Mth.sin(clock(s, Math.min(t, at("still"))) * 0.13F + kind * 2);
            return t < at("rise") - 8 ? held * (1 - ramp(t, at("heads") + 10, at("heads") + 40)) : ramp(t, at("rise") - 8, at("rise") + 6);
        }
        return 0.04F;
    }

    /** One down each post of your throne. */
    public static boolean guards(BossState s, float t) { return s == BossState.P5_FAREWELL || s == BossState.P5_THRONE && t >= at("sky"); }

    // ------------------------------------------------------------------ the house

    /** {beat it starts on, ticks after, what they feel (client/FanFace)}, in order; the state's first is what they came in with. */
    private static final java.util.Map<BossState, Object[][]> FEELS = java.util.Map.of(
            BossState.P5_FALL, new Object[][]{{"", 0, 0}, {"catch", 0, 1}}, BossState.P5_YOU, new Object[][]{{"", 0, 1}, {"it", 0, 0}, {"goes", 0, 1}}, BossState.P5_GOODBYE, new Object[][]{{"", 0, 1}},
            BossState.P5_LOOSE, new Object[][]{{"", 0, 1}, {"day", 2, 0}, {"quake", 10, 6}}, BossState.P5_THRONE, new Object[][]{{"", 0, 6}, {"dawn", 0, 0}, {"dawn", 34, 1}},
            BossState.P5_FAREWELL, new Object[][]{{"", 0, 1}, {"all", -14, 3}, {"fine", -30, 1}, {"hats", 30, 5}});

    /** Ticks from one time they call him to the next (tools/gen_end_sounds.py names). */
    public static final float CHANT = 36;

    /** What the one in that seat is going through: from which to which (client/FanFace.feel), how far, and how far they are through his name. */
    public static float[] house(int seed, @Nullable Vec3 p, BossState s, float t) {
        Object[][] l = FEELS.get(s);
        float late = (seed >>> 6 & 15) * 0.9F, k = 1, since = s == BossState.P5_THRONE && p != null && t >= at("still") ? over(p) - at("dawn") : 0;
        int now = (int) l[0][2], was = now;
        // one of them, on his feet, on his own; and then the ones about him (the user: "maybe have one say it and stand up and then the others do it, and then all of them")
        int nth = p == null ? -1 : calls(p);
        if (nth >= 0 && s == BossState.P5_FAREWELL && t < at("all") - 14 + late) {
            float from = nth == 0 ? at("name") + CALLS - 8 : at("few") + CALLS - 10 + nth % 4 * 2;
            return new float[]{1, 7, ramp(t, from - 8, from + 4), Math.max(0, t - (nth == 0 ? at("name") : at("few")) - CALLS) % CHANT / CHANT};
        }
        for (Object[] o : l) {
            if (((String) o[0]).isEmpty()) continue;
            float d = t - at((String) o[0]) - (int) o[1] - late - since;
            if (d <= 0) break;
            was = now;
            now = (int) o[2];
            k = ramp(d, 0, 10);
        }
        if (s == BossState.P5_FALL && t < 40) k = Math.min(k, ramp(t, 2 + late * 0.4F, 9 + late * 0.4F));
        float d = s == BossState.P5_FAREWELL ? t - at("all") : -1;
        return new float[]{was, now, k, d < 0 ? 0 : d % CHANT / CHANT};
    }

    /** Where the first one to say his name sits (in the stands, in the bowl); and how long into the beat he says it. */
    public static final Vec3 CALLER = new Vec3(24.05, 9.0, 42.92);
    public static final int CALLS = 22;

    /** The one who calls him first: 0; the ones about him, who are next: 1 and on; anybody else: -1. */
    private static int calls(Vec3 p) {
        double d = Math.hypot(p.x - CALLER.x, p.z - CALLER.z);
        return d < 0.5 ? 0 : d < 3.1 && Math.floorMod((int) Math.round(p.x * 5 + p.z * 3), 5) < 2 ? 1 + Math.floorMod((int) Math.round(p.x * 7 + p.z * 11), 8) : -1;
    }

    /** Whether a fan in that seat has his hat off by now. */
    public static float bare(int seed, BossState s, float t) { return s != BossState.P5_FAREWELL ? 0 : ramp(t, at("hats") + 4 + (seed & 63) * 0.62F, at("hats") + 4 + (seed & 63) * 0.62F + 12); }

    // ------------------------------------------------------------------ his blood: it stays

    /** Something of his on the sand: its mesh (tools/end_props), where, turned, how big; when it is there, and how fast it comes. */
    public record Mark(String mesh, double x, double z, float turn, float size, int from, float grows) {}

    private static List<Mark> marks;

    /** In the order he left them, on P5_FALL's clock (everything later than that: its length and on). */
    public static List<Mark> marks() {
        if (marks != null) return marks;
        List<Mark> l = new ArrayList<>();
        int land = at("land"), end = at("fall_end");
        l.add(new Mark("0", -2.2, -11.6, 0, 1, land, 2));
        for (int i = 0; i < 4; i++) l.add(new Mark("" + (1 + i), X, -11.9 - 1.2 * i, 0, 1, when(-11.9 - 1.2 * i), 1));
        l.add(new Mark("5", X, -16.4, 0, 1, at("slid") - 4, 90));
        l.add(new Mark("6", -4.4, -14.2, 0, 1, HAND_LANDS, 40));
        for (int i = 0; i < 3; i++) l.add(new Mark("" + (7 + i), X, -17.0 - 1.2 * i, 0, 1, when(-17.0 - 1.2 * i), 1));
        String[] w = {"drag1", "drag2", "wrist1", "slides", "catch"};
        for (int i = 0; i < 5; i++) l.add(new Mark("" + (10 + i % 3), -1.12 + 0.1 * (i % 2), -17.4 - i * 0.78, i * 1.3F, 1, at(w[i]) + (i < 2 ? 6 : 1), 3));
        // his face, on the sand: it comes out from under him, all the way round
        l.add(new Mark("5", X + 0.1, -21.6, 2.5F, 1.7F, at("flat") + 1, 60));
        l.add(new Mark("6", X - 0.5, -22.3, 0.7F, 1.5F, at("flat") + 1, 16));
        l.add(new Mark("13", X, -19.9, 0, 1, at("catch"), 320));
        return marks = l;
    }

    /** When he goes over that place. */
    private static int when(double z) {
        for (int t = at("land"); t < at("fall_end"); t++) if (stand(BossState.P5_FALL, t).z <= z + 0.3) return t;
        return at("fall_end") - 1;
    }

    public static final int HAND_LANDS = 112;

    /** What came off him: 0 and 1 his legs, 2 his hand. {x, y, z, over, round, on its side} (degrees), about its own middle. */
    public static double[] piece(int i, BossState s, float t) {
        double[][] to = {{-3.9, 0.34, -10.6, 84, 30, 0}, {-0.7, 0.34, -9.6, 96, 200, 0}, {-4.4, 0.27, -14.2, 180, 60, 0}}, from = {{X - 0.8, 0.8, -5.0}, {X + 0.8, 0.8, -4.9}, {X - 1.6, 3.4, -5.0}};
        float k = s != BossState.P5_FALL ? 1 : Mth.clamp(t / (i == 0 ? 54 : i == 1 ? 48 : HAND_LANDS), 0, 1), left = 1 - k, high = i == 2 ? 3.6F : 1.5F, spin = i == 2 ? 700 : 420;
        double bounce = s == BossState.P5_FALL && i == 2 ? 0.35 * Math.max(0, Math.sin(Mth.clamp((t - HAND_LANDS) / 9F, 0, 1) * Math.PI)) : 0;
        return new double[]{Mth.lerp(k, from[i][0], to[i][0]), Mth.lerp(k, from[i][1], to[i][1]) + high * 4 * k * left + bounce, Mth.lerp(k, from[i][2], to[i][2]), to[i][3] + spin * left, to[i][4] + 200 * left, to[i][5] + 90 * left};
    }

    /** What he leaves, where he lay. */
    public static final Vec3 COUPON = END.add(0.1, 0.10, 0.2), KEY = COUPON.add(-0.92, 0.01, -0.06);
}
