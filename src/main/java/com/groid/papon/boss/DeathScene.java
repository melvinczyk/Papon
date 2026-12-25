package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Scene 7 of docs/FIGHT_CUTSCENES_HANDOFF.md (made again 2026-12-25 from the user's own beats), from the last blow (BossState.P5_FALL) to the coupon (P5_FAREWELL), as a function
 * of its tick, for the server that stands everybody, the client that draws it and the simulator (src/test, fight/Story). In the dead's bowl, about its middle, the band and the
 * throne at -z. P5_FALL: the last blow, and his way to the throne; P5_YOU: who you are; P5_GOODBYE: what he leaves; P5_LOOSE: the world without him; P5_THRONE: everything stops,
 * and the morning; P5_FAREWELL: goodbye.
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
        double k = Math.pow(Mth.clamp(t / land, 0, 1), 1.35), q = Mth.clamp((t - land) / (slid - land), 0, 1);
        if (t < at("crawl")) return new Vec3(X, 1.7 * 4 * k * (1 - k) * (1 - 0.25 * k), -5.4 - 6.4 * k - 4.6 * (1 - (1 - q) * (1 - q)));
        // on one hand, a pull at a time
        double z = FELL.z - 1.0 * pull(t, "drag1") - 1.0 * pull(t, "drag2") - 0.8 * pull(t, "drag3") - 0.4 * pull(t, "wrist2") - 0.3 * ramp(t, at("pov") + 6, at("catch"));
        return new Vec3(X, 0.10 * ramp(t, at("catch") - 1, at("catch")), z);
    }

    private static float pull(float t, String beat) { return ramp(t, at(beat) + 1, at(beat) + 14); }

    /** The fight's way of facing (0: the stands across from the band). He is only ever turned while the picture is on something else: there is nothing left of him to turn on. */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> t < at("above") ? 0 : t < at("look") ? 150 : 180;
            case P5_YOU, P5_GOODBYE -> 0;
            case P5_LOOSE -> t < at("day") || t >= at("fear") && t < at("steps") ? 0 : t < at("fear") ? 200 : 180;
            default -> 180;
        };
    }

    /** His own skin again, once the morning has been over him. */
    public static boolean skull(BossState s, float t) { return !passed(END, s, t); }

    /** How far the flowers have got over him, from that wrist (0..1; his face is the last of it); how much of that the wind has taken; nothing there. */
    public static float flowers(BossState s, float t) { return s == BossState.P5_FAREWELL ? Mth.clamp((t - at("word")) / (float) (at("faces") + 44 - at("word")), 0, 1) : 0; }

    public static float taken(BossState s, float t) { return s == BossState.P5_FAREWELL ? Mth.clamp((t - at("faces") - 46) / (float) (at("gone") + 40 - at("faces") - 46), 0, 1) : 0; }

    /** The flowers are all of him there is to draw. */
    public static boolean gone(BossState s, float t) { return s == BossState.P5_FAREWELL && t >= at("faces") + 46; }

    /** How the scar burns: less and less; and out. */
    public static float scar(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> 0.8F - 0.3F * ramp(t, 0, at("crawl"));
            case P5_YOU, P5_GOODBYE -> 0.45F + 0.08F * Mth.sin(t * 0.21F);
            case P5_LOOSE -> 0.4F + 0.3F * Mth.sin(t * 0.9F) * Mth.sin(t * 0.37F);
            case P5_THRONE -> 0.4F * (1 - ramp(t, at("dawn"), at("dawn") + 30));
            default -> 0;
        };
    }

    public static float black(BossState s, float t) { return s == BossState.P5_FAREWELL ? ramp(t, at("black"), at("black") + 50) : 0; }

    /** Out of his eyes: 0 not; 1 his arm out to it; 2 going over. */
    public static int eyes(BossState s, float t) { return s != BossState.P5_FALL || t < at("pov") || t >= at("catch") ? 0 : t < at("tip") ? 1 : 2; }

    // ------------------------------------------------------------------ his singer

    private static final Vec3 HIS_PLACE = new Vec3(0, 1, 5.6 - GuardianScene.B), CAUGHT = new Vec3(-2.6, 0, -22.7), LOOKS = new Vec3(-4.0, 0, -21.6), HOLDS = END.add(-1.55, 0, -1.35), BEHIND = END.add(1.5, 0, 1.35), PLAYS = new Vec3(-5.0, 0, -21.7);

    public static Vec3 singer(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> {
                if (t >= at("hands")) yield LOOKS;
                float a = ramp(t, at("slides"), at("pov")), k = Mth.clamp((t - at("slides")) / (float) (at("catch") - at("slides")), 0, 1);
                double z = Mth.lerp(k, HIS_PLACE.z, CAUGHT.z) + 1.6 * Math.sin(k * Math.PI) * a;
                yield new Vec3(Mth.lerp(k, HIS_PLACE.x, CAUGHT.x), Mth.clamp((-32.6 - z) / 2, 0, 1), z);          // (off the stage's edge)
            }
            case P5_YOU, P5_GOODBYE -> HOLDS;
            case P5_LOOSE -> t < at("steps") ? HOLDS : BEHIND;
            case P5_THRONE -> BEHIND;
            default -> PLAYS;
        };
    }

    public static float singerYaw(BossState s, float t) {
        if (s == BossState.P5_FALL) return t < at("hands") ? 0 : -20;
        if (s != BossState.P5_FAREWELL) return s == BossState.P5_THRONE || s == BossState.P5_LOOSE && t >= at("steps") ? 130 : -52;
        Vec3 to = END.add(0.8, 0, -3.2), at = singer(s, t);
        return (float) (Mth.atan2(to.z - at.z, to.x - at.x) * Mth.RAD_TO_DEG) - 90F;
    }

    /** What of him is on the man who tried to hold it shut. */
    public static boolean red(BossState s, float t) { return s != BossState.P5_FALL ? on(s) : t >= at("catch") + 8; }

    // ------------------------------------------------------------------ you

    /** How you are drawn: where, turned, your head off that (degrees, down is more), sunk by, leaning on; the arms (x, y, z) and legs as the player's model turns them. */
    public record You(Vec3 at, float yaw, float head, float pitch, float drop, float lean, float[] right, float[] left, float legR, float legL) {}

    /** The warrior's stance, exactly (tools/tale_props: warrior): the sword let down. */
    private static final float[] SWORD = {4, 0, 7}, FREE = {-10, 0, -7};

    private static float[] arm(float k, float[] a, float... b) { return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])}; }

    @Nullable
    public static You you(BossState s, float t) {
        switch (s) {
            case P5_FALL -> {
                // the end of the swing; and after him, slowly, for as long as he crawls
                if (t < at("stands")) { float k = ramp(t, 0, 16); return new You(new Vec3(X + 0.2, 0, -3.6), 180, 0, -8 + 8 * k, 0, 8 * (1 - k), arm(k, new float[]{-120, -20, 10}, 4, 0, 7), arm(k, new float[]{20, 0, -14}, -10, 0, -7), 34 * (1 - k), -30 * (1 - k)); }
                return new You(new Vec3(X + 2.6, 0, -11.0), 180, 0, 6, 0, 0, SWORD, FREE, 0, 0);
            }
            case P5_YOU -> { return t >= at("it") ? null : new You(t < at("see") ? END.add(1.75, 0, 3.4) : END.add(0, 0, 3.0), 180, 0, t < at("see") ? 26 : 14, 0, 0, SWORD, FREE, 0, 0); }
            case P5_GOODBYE -> {
                Vec3 knee = END.add(1.95, 0, 1.15);
                float key = ramp(t, at("given") - 14, at("given") - 2) * (1 - ramp(t, at("lets") + 10, at("bow"))), nod = Mth.sin(Mth.clamp((t - at("nod")) / 12F, 0, 1) * Mth.PI);
                return new You(knee, (float) (Mth.atan2(END.z - knee.z, END.x - knee.x) * Mth.RAD_TO_DEG) - 90F, 0, 8 + 16 * nod, 0.28F, 0, arm(key, new float[]{-26, 0, 4}, -74, -8, 0), new float[]{-34, 6, -6}, 58, -52);
            }
            case P5_LOOSE -> {
                Vec3 from = END.add(1.5, 0, 1.5), foot = new Vec3(0, 0, -22.4);
                float up = ramp(t, at("roar") + 4, at("roar") + 18), a = at("steps") + 2, b = at("climb") + 2;
                if (t < a) return new You(from, 190, 0, -20 * up, 0.28F * (1 - up), 0, arm(1 - up, new float[]{10, 0, 7}, -26, 0, 4), arm(1 - up, FREE, -34, 6, -6), 58 * (1 - up), -52 * (1 - up));
                double q = t < b ? (t - a) / (b - a) : (t - b) / (at("loose_end") - 4 - b);
                Vec3 p = t < b ? from.lerp(foot, q) : foot.lerp(TOP, Math.min(1, q));
                p = new Vec3(p.x, climbed(p.z), p.z);
                float g = t >= at("loose_end") - 4 ? 0 : Mth.sin((float) ((from.z - p.z) * 1.9)), run = ramp(t, a, a + 4) * (1 - ramp(t, at("loose_end") - 8, at("loose_end")));
                return new You(p, 180, 0, -12, 0, 12 * run, new float[]{50 * g * run, 0, 6}, new float[]{-50 * g * run, 0, -6}, -46 * g * run, 46 * g * run);
            }
            case P5_THRONE, P5_FAREWELL -> {
                boolean later = s == BossState.P5_FAREWELL;
                float turn = later ? 1 : ramp(t, at("turn"), at("turn") + 20), sit = later ? 1 : ramp(t, at("sit") - 2, at("sit") + 10);
                float down = later ? ramp(t, 20, 60) : ramp(t, at("dawn"), at("dawn") + 30);
                return new You(TOP.lerp(new Vec3(SEAT.x, TOP.y, SEAT.z), sit).add(0, sit, 0), 180 + 180 * turn, 5 * down, 4 + 12 * down, 0.62F * sit, 0, arm(sit, SWORD, -40, 0, 13), arm(sit, FREE, -40, 0, -13), -86 * sit, -86 * sit);
            }
            default -> { return null; }
        }
    }

    /** What he sees where you stand: the warrior of the prophecy, in exactly your shape, made of smoke. Four cuts, and it is you, and it is him. */
    public static boolean warrior(BossState s, float t) { return s == BossState.P5_YOU && (t >= at("flash") && t < at("flash1") || t >= at("flash2") && t < at("flash3") || t >= at("flash4") && t < at("it")); }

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

    /** How far step {@code i} has come up out of the ground (0..1). */
    public static float risen(int i, BossState s, float t) { return s == BossState.P5_LOOSE ? ramp(t, at("steps") + i * 1.7F, at("steps") + i * 1.7F + 9) : till(s, BossState.P5_GOODBYE) ? 0 : 1; }

    /** How high you are over the sand there, going up them. */
    private static double climbed(double z) { return Mth.clamp((FOOT + TREAD / 2 - z) / TREAD * RISE + 0.1, 0, TOP.y); }

    /** The throne he kept warm: it goes cold without him, and it is warm again under you. */
    public static float steam(BossState s, float t) { return s == BossState.P5_LOOSE ? 1 - ramp(t, at("day"), at("frost")) : s == BossState.P5_THRONE ? ramp(t, at("dawn"), at("dawn") + 40) : 1; }

    // ------------------------------------------------------------------ the world without a guardian

    /** Whether time has stopped: you sat down. */
    public static boolean still(BossState s, float t) { return s == BossState.P5_THRONE && t >= at("still") && t < at("rise"); }

    /** The clock everything loose runs by (rain, snow, everybody's breath): it stands while time does. */
    public static float loose(BossState s, float t) { return s == BossState.P5_THRONE ? length(BossState.P5_LOOSE) + Math.min(t, at("still")) + Math.max(0, t - at("rise")) : t; }

    /** The house's own clock, on through all of it; it stands with everything else. */
    public static float clock(BossState s, float t) {
        float n = 0;
        for (BossState q = BossState.P5_FALL; q != s && q != BossState.P5_FAREWELL; q = BossState.values()[q.ordinal() + 1]) n += length(q);
        if (s == BossState.P5_FAREWELL) return n + t - at("rise") + at("still");
        return n + (s == BossState.P5_THRONE ? Math.min(t, at("still")) + Math.max(0, t - at("rise")) : t);
    }

    /** The ticks it turns on, day first. Never two within seven of each other: more than three a second is not safe to look at. */
    private static final int[] TURNS = {0, 26, 48, 66, 81, 93, 104, 114, 124, 134, 158, 170, 180, 194, 204, 224, 246, 262, 274, 286, 298, 306, 322, 334, 346, 358};

    @Nullable private static int[] turns;

    /** On {@link #loose}'s clock (P5_LOOSE and P5_THRONE): slow, faster, as fast as it can be borne, and it stops at night. */
    private static int[] turns() {
        if (turns != null) return turns;
        List<Integer> l = new ArrayList<>();
        int end = length(BossState.P5_LOOSE), still = end + at("still"), stop = still + at("stop") - at("rise");
        for (int k : TURNS) l.add(at("day") + k);
        for (int t = l.get(l.size() - 1) + 12; t < still - 6; t += 12) l.add(t);
        if (l.size() % 2 == 0) l.remove(l.size() - 1);                       // (day, when everything stops)
        double step = 9;
        List<Integer> up = new ArrayList<>();
        for (double t = still; t < stop - 6; t += step, step = Math.max(7, step - 0.3)) up.add((int) t);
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
        return turning(s, t) ? 0.92F * dark(loose(s, t)) * (s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn"), at("dawn") + 24) : 1) : 0;
    }

    /** How hard it rains (at night), how hard it snows (by day), of what the picture can take. */
    public static float rain(BossState s, float t) { return !turning(s, t) || s == BossState.P5_LOOSE && t < at("day") + 20 ? 0 : still(s, t) ? 0.45F : dark(loose(s, t)) * dry(s, t); }

    public static float snow(BossState s, float t) { return !turning(s, t) || s == BossState.P5_LOOSE && t < at("day") + 44 ? 0 : still(s, t) ? 0.6F : (1 - dark(loose(s, t))) * dry(s, t); }

    private static float dry(BossState s, float t) { return s == BossState.P5_THRONE ? 1 - ramp(t, at("stop") - 4, at("dawn")) : 1; }

    /** Behind where the morning has got to, in blocks from the throne: nothing before it breaks, everywhere after. */
    public static float wave(BossState s, float t) { return s == BossState.P5_FAREWELL ? 400 : s != BossState.P5_THRONE || t < at("dawn") ? -1 : 1 + (t - at("dawn")) * 1.7F; }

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
            case P5_LOOSE -> new Year(0, 0.42F * snow(s, t), 0, -1, 0);
            case P5_THRONE -> new Year(0, 0.42F * snow(s, t), 0, wave(s, t), ramp(t, at("dawn"), at("dawn") + 40));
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

    /** Each time it comes round it is somewhere else. */
    private static Vec3 round(float loose, boolean day) {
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

    private static final SerpentPath[] ROUNDS = new SerpentPath[2];

    /** Their round in the sky, high over the stands, for as long as he has them. */
    private static SerpentPath over(int kind) {
        double a = -Math.PI / 2 + (kind == 0 ? -0.6 : 0.6), far = GuardianScene.A + 95;
        if (ROUNDS[kind] == null) ROUNDS[kind] = new SerpentPath(new Vec3(Math.cos(a) * far, GuardianScene.A * 0.6 + 62, Math.sin(a) * far), Vec3.ZERO, GuardianScene.radius(kind), GuardianScene.height(kind), GuardianScene.way(kind), List.of());
        return ROUNDS[kind];
    }

    private static Vec3 spline(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double t2 = t * t, t3 = t2 * t;
        return b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t2)).add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t3)).scale(0.5);
    }

    /** A way through the air, a point a block, tail end first; and how far along it the head is where the picture was drawn for it (tools/death_snakes.py). */
    private record Line(List<Vec3> way, double head) {
        Vec3 at(double q) {
            q = Mth.clamp(q, 0, way.size() - 1.001);
            int i = (int) q;
            return way.get(i).lerp(way.get(i + 1), q - i);
        }
    }

    /** {@code ahead}: where it goes on to (nearest first); {@code body}: from its head back. Three numbers a knot. */
    private static Line line(double[] ahead, double... body) {
        List<Vec3> knots = new ArrayList<>();
        for (int i = body.length - 3; i >= 0; i -= 3) knots.add(new Vec3(body[i], body[i + 1], body[i + 2]));
        int head = knots.size() - 1;
        for (int i = 0; i < ahead.length; i += 3) knots.add(new Vec3(ahead[i], ahead[i + 1], ahead[i + 2]));
        return spun(knots, head);
    }

    private static Line spun(List<Vec3> knots, int head) {
        List<Vec3> out = new ArrayList<>();
        double left = 0, there = 0;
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
            if (i + 1 == head) there = out.size() - 1;
        }
        return new Line(out, there);
    }

    // each at the other's throat, over the whole bowl; one of them low over the steps; caught as they were when you sat down
    private static final Line[] WILD = {line(new double[]{10, 34, -26, 26, 28, -12, 34, 32, 14, 14, 44, 32, -14, 50, 30}, -6, 40, -22, -22, 47, -14, -44, 36, 4, -38, 26, 34, -6, 34, 46, 24, 48, 30, 46, 58, 4, 50, 60, -40, 20, 66, -70, -30, 66, -80),
            line(new double[]{-8, 40, -30, -24, 48, -34, -40, 48, -20, -44, 40, 8, -26, 34, 30}, 4, 38, -23, 20, 32, -20, 40, 40, -30, 54, 50, -6, 36, 60, 26, 0, 62, 24, -30, 58, 4, -58, 56, -20, -60, 60, -70, -20, 64, -100)};
    private static final Line[] LOW = {line(new double[]{4, 9.5, -31, 16, 13, -30, 30, 22, -18, 38, 32, 4, 26, 40, 30, -6, 44, 44}, -7, 11, -28, -20, 15, -18, -34, 24, 2, -30, 38, 28, 2, 46, 44, 38, 46, 28, 52, 50, -8, 40, 58, -50, 0, 66, -80, -50, 66, -90),
            line(new double[]{40, 34, -76, 46, 32, -92, 40, 36, -110, 20, 44, -120}, 34, 40, -60, 24, 46, -40, 4, 52, -18, -26, 54, -4, -50, 50, -26, -56, 48, -60, -40, 50, -100, 0, 54, -140, 40, 60, -160)};
    private static final Line[] TURNED = {line(new double[]{-8, 20, -27}, -15, 22, -19, -25, 26, -9, -38, 32, 6, -34, 38, 34, -4, 44, 48, 34, 46, 40, 60, 52, 10, 60, 60, -40, 20, 64, -80), line(new double[]{8, 22, -27}, 15, 24, -19, 25, 28, -9, 38, 35, 8, 52, 44, -14, 40, 52, -44, 6, 58, -50, -34, 60, -36, -60, 60, 0, -60, 60, 50, -20, 64, 90)};
    private static final Line[] GUARD = {post(-1), post(1)};

    /** Down out of the canopy's corner, round its post, and the head leaning in beside you. */
    private static Line post(int s) {
        List<Vec3> l = new ArrayList<>(List.of(new Vec3(s * 2.5, 11.7, -43.3), new Vec3(s * 2.9, 12.3, -44.6), new Vec3(s * 3.9, 13.0, -45.2), new Vec3(s * 5.4, 13.4, -44.7)));
        for (int i = 0; i < 34; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 4;
            l.add(new Vec3(s * (5.5 + 1.55 * Math.cos(a + Math.PI)), 13.3 - i * 0.34, -42.5 + 1.55 * Math.sin(a)));
        }
        Vec3 e = l.get(l.size() - 1);
        for (double[] d : new double[][]{{3, .2, 3}, {8, .4, 5}, {14, .5, 6}, {22, .5, 5}}) l.add(e.add(s * d[0], -d[1], d[2]));
        java.util.Collections.reverse(l);
        return spun(l, l.size() - 1);
    }

    /** Up, round each other, taking the weather with them; tighter; faster; and it stops. */
    private static Vec3 spiral(int kind, float t, double u) {
        float k = ramp(t, at("rise"), at("stop")), tight = ramp(t, at("tight") - 10, at("stop"));
        float d = Math.min(t, at("stop")) - at("rise");
        double r = Mth.lerp(tight, 21, 12), y = 58 + 66 * k - u * 0.22, a = (kind == 0 ? 1 : -1) * Math.PI / 2 + d * 0.055 + d * d * 0.0011 - u * 0.975 / r;
        return new Vec3(r * Math.sin(a), y, -20 + r * Math.cos(a));
    }

    /** Where it is, {@code u} blocks behind its snout; its body as big as {@link #coil}. */
    public static Vec3 serpent(int kind, BossState s, float t, double u) {
        if (guards(s, t)) return GUARD[kind].at(GUARD[kind].head - u).add(0, 0.05 * Math.sin((s == BossState.P5_THRONE ? t : t + length(BossState.P5_THRONE)) * 0.05 + kind) * Math.max(0, 1 - u / 3), 0);
        if (s == BossState.P5_LOOSE) {
            Line l = t < at("day") ? WILD[kind] : LOW[kind];
            double q = t < at("day") ? 1.25 * (t - at("roar") - 40) : t < at("fear") ? -96 + 0.72 * (t - at("day")) : 1.35 * (t - at("low") - 12);
            // (by over the steps, and over your head)
            return l.at(l.head + q - u).add(0, t < at("fear") ? 0 : 17, t < at("fear") ? 0 : -4);
        }
        if (s == BossState.P5_THRONE) return t >= at("rise") ? spiral(kind, t, u) : TURNED[kind].at(TURNED[kind].head - Math.max(0, at("still") - t) * 1.1 - u);
        return over(kind).at(3200 + 1.2 * (t + (s.ordinal() - BossState.P5_FALL.ordinal()) * 700) - u);
    }

    /** How big it is, of the size it goes round the sky at. */
    public static float coil(int kind, BossState s, float t) { return guards(s, t) ? 0.15F : 1; }

    /** They can be seen: not once they are only light, nor again until it is morning. */
    public static boolean seen(BossState s, float t) { return s != BossState.P5_THRONE || t < at("dawn") + 2 || guards(s, t); }

    /** How much of each is light: they go into the morning. */
    public static float light(BossState s, float t) { return s == BossState.P5_THRONE ? ramp(t, at("stop") - 2, at("dawn")) * (1 - ramp(t, at("dawn") + 4, at("dawn") + 26)) : 0; }

    /** Its head turned to you, over the stands (0..1). */
    public static float looks(BossState s, float t) { return s == BossState.P5_THRONE && t < at("rise") ? ramp(t, at("heads") + 4, at("heads") + 26) : 0; }

    public static float jaw(int kind, BossState s, float t) {
        if (s == BossState.P5_LOOSE) return t < at("day") ? 1 : 0.55F + 0.45F * Mth.sin(t * 0.13F + kind * 2);
        if (s == BossState.P5_THRONE && !guards(s, t)) return t < at("rise") ? 0.5F * (1 - ramp(t, at("heads") + 6, at("heads") + 26)) : 0.4F * ramp(t, at("rise"), at("rise") + 14);
        return 0.04F;
    }

    /** One down each post of your throne. */
    public static boolean guards(BossState s, float t) { return s == BossState.P5_FAREWELL || s == BossState.P5_THRONE && t >= at("guard") - 2; }

    // ------------------------------------------------------------------ the house

    /** {beat it starts on, ticks after, what they feel (client/FanFace)}, in order; the state's first is what they came in with. */
    private static final java.util.Map<BossState, Object[][]> FEELS = java.util.Map.of(
            BossState.P5_FALL, new Object[][]{{"", 0, 0}, {"catch", 0, 1}}, BossState.P5_YOU, new Object[][]{{"", 0, 1}, {"flash", 0, 0}, {"goes", 0, 1}}, BossState.P5_GOODBYE, new Object[][]{{"", 0, 1}},
            BossState.P5_LOOSE, new Object[][]{{"", 0, 1}, {"roar", 6, 2}}, BossState.P5_THRONE, new Object[][]{{"", 0, 2}, {"still", -30, 1}, {"rise", 0, 2}, {"dawn", 20, 1}},
            BossState.P5_FAREWELL, new Object[][]{{"", 0, 1}, {"all", -14, 3}, {"shrug", 8, 4}, {"fine", -24, 1}});

    /** What the one in that seat is going through: from which to which (client/FanFace.feel), how far, and how far they are through his name. */
    public static float[] house(int seed, BossState s, float t) {
        Object[][] l = FEELS.get(s);
        float late = (seed >>> 6 & 15) * 0.9F, k = 1;
        int now = (int) l[0][2], was = now;
        for (Object[] o : l) {
            if (((String) o[0]).isEmpty()) continue;
            float d = t - at((String) o[0]) - (int) o[1] - late;
            if (d <= 0) break;
            was = now;
            now = (int) o[2];
            k = ramp(d, 0, 10);
        }
        if (s == BossState.P5_FALL && t < 40) k = Math.min(k, ramp(t, 2 + late * 0.4F, 9 + late * 0.4F));
        float d = s == BossState.P5_FAREWELL ? t - at("all") : -1;
        return new float[]{was, now, k, d < 0 ? 0 : d % 50.1F / 50.1F};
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
        l.add(new Mark("0", -2.2, -11.4, 0, 1, land, 2));
        for (int i = 0; i < 4; i++) l.add(new Mark("" + (1 + i), X, -11.9 - 1.2 * i, 0, 1, when(-11.9 - 1.2 * i), 1));
        l.add(new Mark("5", X, -16.4, 0, 1, at("slid") - 4, 90));
        l.add(new Mark("6", -4.4, -14.2, 0, 1, HAND_LANDS, 40));
        for (int i = 0; i < 3; i++) l.add(new Mark("" + (7 + i), X, -17.0 - 1.2 * i, 0, 1, when(-17.0 - 1.2 * i), 1));
        String[] w = {"drag1", "drag2", "wrist1", "wrist2", "catch"};
        for (int i = 0; i < 5; i++) l.add(new Mark("" + (10 + i % 3), -1.12 + 0.1 * (i % 2), -17.4 - i * 0.78, i * 1.3F, 1, at(w[i]) + (i < 2 ? 6 : 1), 3));
        l.add(new Mark("13", X, -19.9, 0, 1, at("catch"), 320));
        return marks = l;
    }

    /** When he goes over that place. */
    private static int when(double z) {
        for (int t = at("land"); t < at("fall_end"); t++) if (stand(BossState.P5_FALL, t).z <= z + 0.3) return t;
        return at("fall_end") - 1;
    }

    public static final int HAND_LANDS = 92;

    /** What came off him: 0 and 1 his legs, 2 his hand. {x, y, z, over, round, on its side} (degrees), about its own middle. */
    public static double[] piece(int i, BossState s, float t) {
        double[][] to = {{-3.9, 0.34, -10.6, 84, 30, 0}, {-0.7, 0.34, -9.6, 96, 200, 0}, {-4.4, 0.27, -14.2, 180, 60, 0}}, from = {{X - 0.8, 0.8, -5.0}, {X + 0.8, 0.8, -4.9}, {X - 1.6, 3.4, -5.0}};
        float k = s != BossState.P5_FALL ? 1 : Mth.clamp(t / (i == 0 ? 34 : i == 1 ? 30 : HAND_LANDS), 0, 1), left = 1 - k, high = i == 2 ? 3.6F : 1.5F, spin = i == 2 ? 700 : 420;
        double bounce = s == BossState.P5_FALL && i == 2 ? 0.35 * Math.max(0, Math.sin(Mth.clamp((t - HAND_LANDS) / 9F, 0, 1) * Math.PI)) : 0;
        return new double[]{Mth.lerp(k, from[i][0], to[i][0]), Mth.lerp(k, from[i][1], to[i][1]) + high * 4 * k * left + bounce, Mth.lerp(k, from[i][2], to[i][2]), to[i][3] + spin * left, to[i][4] + 200 * left, to[i][5] + 90 * left};
    }

    /** What he leaves, where he lay. */
    public static final Vec3 COUPON = END.add(0.1, 0.035, 0.2);
}
