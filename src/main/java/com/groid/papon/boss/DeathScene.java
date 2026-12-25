package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Scene 7 of docs/FIGHT_CUTSCENES_HANDOFF.md, from the last blow (BossState.P5_FALL) to the coupon (P5_FAREWELL), as a function of its tick, for the server that
 * stands everybody, the client that draws it and the simulator (src/test, fight/Story). In the dead's bowl, about its middle, the band and the throne at -z. Where he
 * is and what is left of him, where you are and how you hold yourself, the singer, the steps, his serpents without him and round you, the sun and the moon, the year.
 */
public final class DeathScene {
    private DeathScene() {}

    /** Where the last blow finds him, where he comes to lie, what he was dragging himself to: your seat on the throne (Coliseum.throne). */
    public static final double X = -2.4;
    public static final Vec3 END = new Vec3(X, 0, -19.9), SEAT = new Vec3(0, 11, -46.6), TOP = new Vec3(0, 10, -45.3);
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
    public static float spent(BossState s, float t) { return s == BossState.P5_FALL ? ramp(t, at("slid") - 18, at("look") - 2) : 1; }

    public static float size(BossState s, float t) { return Mth.lerp(spent(s, t), GREAT, HIS); }

    public static Vec3 stand(BossState s, float t) {
        if (s != BossState.P5_FALL) return END.add(0, s == BossState.P5_GOODBYE ? 0.10 * ramp(t, at("lift") + 6, at("lift") + 34) : s == BossState.P5_YOU ? 0 : 0.10, 0);
        float land = at("land"), slid = at("slid");
        double k = Mth.clamp(t / land, 0, 1), q = Mth.clamp((t - land) / (slid - land), 0, 1);
        double z = -3.4 - 9.4 * k - 3.6 * (1 - (1 - q) * (1 - q));
        return new Vec3(X, 2.0 * 4 * k * (1 - k), z - 1.5 * pull(t, "drag1") - 1.5 * pull(t, "drag2") - 0.5 * pull(t, "drag3"));
    }

    private static float pull(float t, String beat) { return ramp(t, at(beat) + 2, at(beat) + 13); }

    /** The fight's way of facing (0: the stands across from the band). He turns on the cuts: there is nothing left of him to turn on. */
    public static float yaw(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> t < at("drag1") - 10 ? 0 : 180;
            case P5_YOU -> 180 + 180 * ramp(t, at("over"), at("up"));
            case P5_GOODBYE -> t >= at("lift") ? 360 - 180 * ramp(t, at("lift") + 4, at("lift") + 36) : t >= at("toband") && t < at("tostands") ? 158 : 0;
            default -> 180;
        };
    }

    /** His own skin again, once the year has gone over him. */
    public static boolean skull(BossState s, float t) { return !passed(END, s, t); }

    /** How far the flowers have got over him, from the hand up (0..1); how much of that the wind has taken; nothing there. */
    public static float flowers(BossState s, float t) { return s == BossState.P5_FAREWELL ? Mth.clamp((t - at("word")) / 56F, 0, 1) : 0; }

    public static float taken(BossState s, float t) { return s == BossState.P5_FAREWELL ? Mth.clamp((t - at("word") - 40) / (float) (at("gone") - at("word") - 40), 0, 1) : 0; }

    /** The flowers are all of him there is to draw. */
    public static boolean gone(BossState s, float t) { return s == BossState.P5_FAREWELL && t >= at("word") + 60; }

    /** How the scar burns: in fits, at what the world is doing; quieter; and out. */
    public static float scar(BossState s, float t) {
        return switch (s) {
            case P5_FALL, P5_YOU -> 0.9F;
            case P5_GOODBYE -> 0.7F + 0.12F * Mth.sin(t * 0.21F);
            case P5_LOOSE -> 0.55F + 0.4F * Mth.sin(t * 0.9F) * Mth.sin(t * 0.37F);
            case P5_THRONE -> 0.55F;
            default -> 0.55F * (1 - ramp(t, at("scar"), at("scar") + 26));
        };
    }

    public static float black(BossState s, float t) { return s == BossState.P5_FAREWELL ? ramp(t, at("black"), at("black") + 50) : 0; }

    // ------------------------------------------------------------------ the singer

    private static final Vec3 HIS_PLACE = new Vec3(0, 1, 5.6 - GuardianScene.B), STOPPED = new Vec3(-4.5, 0, -22.5), HOLDS = new Vec3(-4.15, 0, -20.6), PLAYS = new Vec3(-5.0, 0, -21.7);

    public static Vec3 singer(BossState s, float t) {
        return switch (s) {
            case P5_FALL -> {
                float k = Mth.clamp((t - at("run")) / (float) (at("stop") + 2 - at("run")), 0, 1);
                double e = k < 0.75 ? k * 1.12 : 0.84 + 0.16 * (1 - Math.pow(1 - (k - 0.75) / 0.25, 2));
                Vec3 p = HIS_PLACE.lerp(STOPPED, e);
                yield new Vec3(p.x, Math.max(0, 1 - Math.max(0, e - 0.12) * 9), p.z);          // off the stage's edge
            }
            case P5_YOU, P5_GOODBYE -> STOPPED;
            case P5_LOOSE -> STOPPED.lerp(HOLDS, ramp(t, at("take"), at("take") + 18));
            case P5_THRONE -> HOLDS;
            default -> PLAYS;
        };
    }

    public static float singerYaw(BossState s, float t) {
        Vec3 to = s == BossState.P5_FAREWELL ? END.add(0.8, 0, -3.2) : END, at = singer(s, t);
        return (float) (Mth.atan2(to.z - at.z, to.x - at.x) * Mth.RAD_TO_DEG) - 90F;
    }

    // ------------------------------------------------------------------ you

    /** How you are drawn: where, turned, your head off that (degrees, down is more), sunk by, leaning on; the arms (x, y, z) and legs as the player's model turns them. */
    public record You(Vec3 at, float yaw, float head, float pitch, float drop, float lean, float[] right, float[] left, float legR, float legL) {}

    /** The warrior's stance, exactly (tools/tale_props: warrior): the sword let down. */
    private static final float[] SWORD = {4, 0, 7}, FREE = {-10, 0, -7};

    private static float[] arm(float k, float[] a, float... b) { return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])}; }

    @Nullable
    public static You you(BossState s, float t) {
        switch (s) {
            case P5_YOU -> { return new You(END.add(0, 0, 3.0), 180, 0, t < at("wide") ? 0 : 26, 0, 0, SWORD, FREE, 0, 0); }
            case P5_GOODBYE -> {
                float up = ramp(t, at("lift") - 6, at("lift") + 14), key = ramp(t, at("given") - 14, at("given") - 2) * (1 - ramp(t, at("scratch") + 24, at("scratch") + 40));
                Vec3 knee = END.add(1.95, 0, 1.15), hold = END.add(1.38, 0, 0.10);
                float turn = (float) (Mth.atan2(END.z - knee.z, END.x - knee.x) * Mth.RAD_TO_DEG) - 90F;          // to him
                float[] r = arm(key, new float[]{-26, 0, 4}, -74, -8, 0), l = new float[]{-34, 6, -6};
                return new You(knee.lerp(hold, up), Mth.rotLerp(up, turn, 158), Mth.lerp(up, 0, -10), Mth.lerp(up, 8, -14), 0.28F - 0.06F * up, 6 * up, arm(up, r, -64, 4, 10), arm(up, l, -78, 34, 0), 58, -52);
            }
            case P5_LOOSE -> {
                float up = ramp(t, at("take") + 12, at("take") + 30);
                float k = Mth.clamp((t - at("climb")) / (float) (at("loose_end") - 4 - at("climb")), 0, 1);
                Vec3 from = END.add(1.38, 0, 0.10), foot = new Vec3(0, 0, -22.4), p = k < 0.13 ? from.lerp(foot, k / 0.13) : foot.lerp(TOP, (k - 0.13) / 0.87);
                p = new Vec3(p.x, climbed(p.z), p.z);
                boolean goes = k > 0 && k < 1;
                float g = goes ? Mth.sin((float) ((from.z - p.z) * 1.9)) : 0, sky = ramp(t, at("take") + 24, at("take") + 34) * (1 - ramp(t, at("climb") - 10, at("climb")));
                float[] hang = {24 * g, 0, 5}, other = {-24 * g, 0, -5};
                return new You(p, 180, 0, -14 - 14 * sky, 0.22F * (1 - up), goes ? 9 : 6 * (1 - up), arm(1 - up, hang, -64, 4, 10), arm(1 - up, other, -78, 34, 0), 58 * (1 - up) - 36 * g, -52 * (1 - up) + 36 * g);
            }
            case P5_THRONE, P5_FAREWELL -> {
                boolean later = s == BossState.P5_FAREWELL;
                float turn = later ? 1 : ramp(t, at("turn"), at("turn") + 20), sit = later ? 1 : ramp(t, at("sit") - 2, at("sit") + 10);
                float down = later ? ramp(t, 20, 60) : 0;
                return new You(TOP.lerp(new Vec3(SEAT.x, TOP.y, SEAT.z), sit).add(0, sit, 0), 180 + 180 * turn, 5 * down, 4 + 16 * down, 0.62F * sit, 0, arm(sit, SWORD, -40, 0, 13), arm(sit, FREE, -40, 0, -13), -86 * sit, -86 * sit);
            }
            default -> { return null; }
        }
    }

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

    /** How far step {@code i} has come up out of the air (0..1). */
    public static float risen(int i, BossState s, float t) { return s == BossState.P5_LOOSE ? ramp(t, at("steps") + i * 2.2F, at("steps") + i * 2.2F + 12) : till(s, BossState.P5_GOODBYE) ? 0 : 1; }

    /** How high you are over the sand there, going up them. */
    private static double climbed(double z) { return Mth.clamp((FOOT + TREAD / 2 - z) / TREAD * RISE + 0.1, 0, TOP.y); }

    /** How warm the throne is: he kept it so; it goes cold without him; and it is yours. */
    public static float steam(BossState s, float t) {
        return switch (s) {
            case P5_FALL, P5_YOU, P5_GOODBYE -> 1;
            case P5_LOOSE -> 1 - ramp(t, at("steam") - 20, at("steam") + 34);
            case P5_THRONE -> ramp(t, at("dawn"), at("dawn") + 40);
            default -> 1;
        };
    }

    // ------------------------------------------------------------------ the world without a guardian

    public static float night(BossState s, float t) {
        if (till(s, BossState.P5_GOODBYE)) return 0.92F;
        if (s != BossState.P5_LOOSE) return 0;
        // day, night, day: three slow ones, and then as fast as it can be borne
        int[] turns = {at("lurch"), at("lurch") + 20, at("lurch") + 34, at("snow") + 8, at("snow") + 22, at("steam") + 6, at("take") + 8, at("steps"), at("steps") + 20, at("climb") + 6, at("climb") + 22, at("climb") + 38, at("climb") + 54, at("climb") + 70, at("climb") + 86};
        float n = 0.92F;
        for (int i = 0; i < turns.length; i++) n = Mth.lerp(ramp(t, turns[i], turns[i] + 4), n, i % 2 == 0 ? 0 : 0.92F);
        return n;
    }

    /** Whether time has stopped (you sat down). */
    public static boolean still(BossState s, float t) { return s == BossState.P5_THRONE && t >= at("still") && t < at("dive1"); }

    /** The clock everything loose runs by: it stands while you sit down. */
    public static float loose(BossState s, float t) { return s == BossState.P5_LOOSE ? t : s == BossState.P5_THRONE ? length(BossState.P5_LOOSE) + Math.min(t, at("still")) : 0; }

    /** Behind where the year has got to, in blocks from the throne: nothing before it breaks, everywhere after. */
    public static float wave(BossState s, float t) { return s == BossState.P5_FAREWELL ? 400 : s != BossState.P5_THRONE || t < at("break") ? -1 : 1 + (t - at("break")) * 1.55F; }

    /** The year has gone over that place. */
    public static boolean passed(Vec3 p, BossState s, float t) { return wave(s, t) > Math.hypot(p.x - SEAT.x, p.z - SEAT.z); }

    /**
     * What the season does to the picture (client/YearFx): how far it is in halves (noon and summer at -x, midnight and winter at +x), all of it hot or cold (-1..1), how much
     * the light has gone out of it, how far the year has come from the throne, how much of the morning there is.
     */
    public record Year(float halves, float cold, float dusk, float wave, float dawn) {
        public boolean nothing() { return halves <= 0 && cold == 0 && dusk <= 0 && wave < 0 && dawn <= 0; }
    }

    public static Year year(BossState s, float t) {
        return switch (s) {
            case P5_LOOSE -> {
                float k = ramp(t, at("snow") - 6, at("snow") + 6);
                yield new Year(0, k * (night(s, t) > 0.45F ? 0.7F : -0.7F), 0, -1, 0);
            }
            case P5_THRONE -> new Year(ramp(t, at("split"), at("split") + 9) * (1 - ramp(t, at("eclipse") - 14, at("eclipse"))), t < at("split") + 9 ? -0.35F * (1 - ramp(t, at("split"), at("split") + 9)) : 0,
                    0.86F * ramp(t, at("eclipse") - 14, at("eclipse")) * (1 - ramp(t, at("break") - 2, at("break") + 12)), wave(s, t), ramp(t, at("break") + 60, at("dawn")));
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

    /** Over the throne, where they meet. */
    public static final double MEET = 41;

    public static Orb sun(BossState s, float t) {
        if (s == BossState.P5_FAREWELL) return new Orb(way(-31, 25 + t * 0.0022), 21, 1);
        if (s == BossState.P5_LOOSE) {
            float k = loose(s, t) - at("lurch");
            return new Orb(way(-62 + 34 * Math.sin(k * 0.061), 36 + 22 * Math.sin(k * 0.083 + 1)), 15, 1 - night(s, t) * 0.75F);
        }
        if (s != BossState.P5_THRONE) return new Orb(way(-60, -20), 15, 0);
        float k = loose(s, t) - at("lurch"), noon = ramp(t, at("split") - 4, at("split") + 10), meet = ramp(t, at("lifts"), at("eclipse")), after = ramp(t, at("break") + 4, at("dawn") + 10);
        Vec3 w = way(-62 + 34 * Math.sin(k * 0.061), 36 + 22 * Math.sin(k * 0.083 + 1)).lerp(way(-44, 50), noon).lerp(way(0, MEET), meet).lerp(way(-31, 25), after);
        return new Orb(w.normalize(), Mth.lerp(after, 15, 21), 1);
    }

    public static Orb moon(BossState s, float t) {
        if (till(s, BossState.P5_GOODBYE)) return new Orb(way(0, 38), 16, 1);
        if (s == BossState.P5_FAREWELL) return new Orb(way(60, 20), 12, 0);
        float k = Math.max(0, loose(s, t) - at("lurch"));
        Vec3 w = way(48 * Math.sin(k * 0.052), 38 + 20 * Math.sin(k * 0.077));
        if (s == BossState.P5_LOOSE) return new Orb(w, 16, 0.35F + 0.65F * night(s, t) / 0.92F);
        float mid = ramp(t, at("split") - 4, at("split") + 10), meet = ramp(t, at("lifts"), at("eclipse")), after = ramp(t, at("break") + 4, at("dawn") + 10);
        return new Orb(w.lerp(way(44, 50), mid).lerp(way(0.4, MEET), meet).lerp(way(70, 12), after).normalize(), 16, Mth.lerp(mid, 0.35F, 1) * (1 - after));
    }

    // ------------------------------------------------------------------ his serpents: yours

    private static final double LONG = SkySerpentEntity.HEAD + SkySerpentEntity.SEGMENT * (SkySerpentEntity.SEGMENTS + 1);
    /** The ring they make of themselves in front of the throne: its middle, how wide; half of it each. */
    public static final Vec3 HEART = new Vec3(0, 13, -42.4);
    public static final double RING = 8.5;
    private static final double[] BASE = {-1, -1};
    private static final List<List<Vec3>> WAYS = new ArrayList<>(List.of(List.of(), List.of()));
    private static final double[] TO_HEART = new double[2];

    private static final SerpentPath[] ROUNDS = new SerpentPath[2];

    /** Their round in the sky, high over the stands. */
    private static SerpentPath over(int kind) {
        double a = -Math.PI / 2 + (kind == 0 ? -0.6 : 0.6), far = GuardianScene.A + 95;
        if (ROUNDS[kind] == null) ROUNDS[kind] = new SerpentPath(new Vec3(Math.cos(a) * far, GuardianScene.A * 0.6 + 62, Math.sin(a) * far), Vec3.ZERO, GuardianScene.radius(kind), GuardianScene.height(kind), GuardianScene.way(kind), List.of());
        return ROUNDS[kind];
    }

    /** Where the head is along its round in the sky, on that clock: slow over the goodbye, faster as they lose each other. */
    private static double round(int kind, float loose) {
        if (BASE[kind] < 0) {
            // so that when time stops each hangs over its own half of the bowl
            double best = 1e9, last = at("loose_end") + at("still"), run = 1.2 * last + 0.0022 * last * last;
            for (double q = 3000; q < 3900; q += 3) {                      // (behind that: the whole of the goodbye, and the length of them)
                Vec3 p = over(kind).at(q + run);
                double d = p.distanceTo(new Vec3(kind == 0 ? -96 : 96, p.y, 52));
                if (d < best) { best = d; BASE[kind] = q; }
            }
        }
        return BASE[kind] + 1.2 * loose + 0.0022 * Math.max(0, loose) * loose;
    }

    private static Vec3 astray(int kind, BossState s, float t, double u) {
        float now = s == BossState.P5_LOOSE || s == BossState.P5_THRONE ? loose(s, t) : t - length(s);
        for (BossState q = s; q.ordinal() < BossState.P5_GOODBYE.ordinal(); ) now -= length(q = BossState.values()[q.ordinal() + 1]);
        double q = round(kind, now) - u, k = 13 * ramp(Math.max(0, now), at("lost") - 6, at("lost") + 70);
        return over(kind).at(q).add(k * Math.sin(q / 41 + kind * 2), k * 0.8 * Math.sin(q / 34 + kind), k * Math.cos(q / 53));
    }

    /** Down from where it hangs, low over its own stands, through the heart, half round, and on round and round (a point a block). */
    private static List<Vec3> way(int kind) {
        if (WAYS.get(kind).isEmpty()) {
            int side = kind == 0 ? -1 : 1;
            float then = at("still");
            Vec3 from = astray(kind, BossState.P5_THRONE, then, 0), dir = from.subtract(astray(kind, BossState.P5_THRONE, then, 6)).normalize();
            List<Vec3> knots = new ArrayList<>(List.of(from.subtract(dir.scale(20)), from, from.add(dir.scale(24)).add(-side * 8, -6, 0), new Vec3(side * 62, 34, 14), new Vec3(side * 32, 18, -14), new Vec3(side * 13, 13.6, -35), HEART));
            for (int i = 1; i <= 8; i++) {
                double a = Math.PI * i / 8;                                 // half the size, on its own side of the middle: a yin and a yang
                knots.add(HEART.add(-side * RING / 2 * (1 - Math.cos(a)), side * RING / 2 * Math.sin(a), 0));
            }
            for (int i = 1; i <= 16 * 18; i++) {
                double a = (kind == 0 ? 0 : Math.PI) + Math.PI * 2 * i / 16;
                knots.add(HEART.add(Math.cos(a) * RING, Math.sin(a) * RING, 0));
            }
            List<Vec3> out = new ArrayList<>();
            double left = 0;
            Vec3 was = knots.get(1);
            out.add(was);
            for (int i = 1; i + 2 < knots.size(); i++) for (int j = 1; j <= 24; j++) {
                Vec3 p = spline(knots.get(i - 1), knots.get(i), knots.get(i + 1), knots.get(i + 2), j / 24.0);
                double d = p.distanceTo(was);
                while (d > 1e-9 && left + d >= 1) {
                    double k = (1 - left) / d;
                    was = was.lerp(p, k);
                    d = p.distanceTo(was);
                    left = 0;
                    out.add(was);
                }
                left += d;
                was = p;
                if (i == 5 && j == 24) TO_HEART[kind] = out.size();
            }
            WAYS.set(kind, out);
        }
        return WAYS.get(kind);
    }

    private static Vec3 spline(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double t2 = t * t, t3 = t2 * t;
        return b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t2)).add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t3)).scale(0.5);
    }

    /** How far along it the snout is. */
    private static double dived(int kind, float t) {
        way(kind);
        float from = at(kind == 0 ? "dive1" : "dive2"), cross = at("cross"), k = (t - from) / (cross - from);
        if (k <= 0) return 0;
        if (k <= 1) return TO_HEART[kind] * Math.pow(k, 1.35);
        double x = t - cross;
        return TO_HEART[kind] * (1 + 1.35 * x / (cross - from)) + 0.036 * x * x;
    }

    /** Where it is, {@code u} blocks behind its snout; its body as big as {@link #coil}. */
    public static Vec3 serpent(int kind, BossState s, float t, double u) {
        if (asleep(s, t)) return sleeping(kind, t, u);
        if (s != BossState.P5_THRONE || t < at("dive1")) return astray(kind, s, t, u);
        double q = dived(kind, t) - u;
        if (q <= 0) return astray(kind, s, at("still"), -q);
        List<Vec3> way = way(kind);
        int i = Math.min((int) q, way.size() - 2);
        return way.get(i).lerp(way.get(i + 1), q - i);
    }

    /** How big it is, of the size it goes round the sky at: as it comes to you it is no longer than half the ring. */
    public static float coil(int kind, BossState s, float t) {
        if (asleep(s, t)) return 0.085F;
        float ring = (float) (Math.PI * RING / LONG);
        return s != BossState.P5_THRONE ? 1 : Mth.lerp(ramp(t, at("cross") - 64, at("cross") - 4), 1, ring);
    }

    /** They can be seen: not once they are only light, nor again until it is morning. */
    public static boolean seen(BossState s, float t) { return s != BossState.P5_THRONE || t < at("lifts") - 4 || asleep(s, t); }

    /** How much of each is light by now. */
    public static float light(BossState s, float t) { return s == BossState.P5_THRONE ? ramp(t, at("ring") + 4, at("lifts") - 6) * (1 - ramp(t, at("eclipse") + 4, at("break") + 8)) : 0; }

    /** Where that ring of light has got to: about the throne, up, round the two of them (a point, how wide). */
    public static double[] halo(float t) {
        float k = ramp(t, at("lifts") - 4, at("eclipse"));
        Vec3 up = SEAT.add(way(0, MEET).scale(110)), p = HEART.lerp(up, k);
        return new double[]{p.x, p.y, p.z, Mth.lerp(k, RING, 19)};
    }

    /** Its head turned to you, over the stands (0..1). */
    public static float looks(BossState s, float t) { return s == BossState.P5_THRONE ? ramp(t, at("heads"), at("heads") + 16) * (1 - ramp(t, at("dive1") + 4, at("dive1") + 24)) : 0; }

    public static float jaw(int kind, BossState s, float t) {
        if (s == BossState.P5_LOOSE) return 0.5F + 0.5F * Mth.sin(t * 0.23F + kind * 2);
        return s != BossState.P5_THRONE || asleep(s, t) ? 0.05F : Mth.clamp(ramp(t, at(kind == 0 ? "dive1" : "dive2"), at(kind == 0 ? "dive1" : "dive2") + 14), 0, 1) * (1 - 0.7F * ramp(t, at("cross"), at("ring")));
    }

    public static boolean asleep(BossState s, float t) { return s == BossState.P5_FAREWELL || s == BossState.P5_THRONE && t >= at("dawn"); }

    /** Along an arm of the throne, its chin on the end of it, the rest of it down the side and over the top step. */
    private static final double[][] BED = {{1.42, 11.86, -45.55}, {1.42, 11.87, -46.2}, {1.44, 11.87, -46.9}, {1.72, 11.8, -47.5}, {2.05, 11.3, -47.7}, {2.2, 10.6, -47.2}, {2.3, 10.24, -46.3}, {2.2, 10.2, -45.3}, {2.9, 10.2, -44.9}, {3.5, 10.2, -45.6}, {3.6, 10.2, -46.6}, {4.4, 10.2, -47.0}, {5.0, 10.2, -46.0}, {5.2, 10.2, -45.0}};

    private static Vec3 sleeping(int kind, float t, double u) {
        int side = kind == 0 ? -1 : 1;
        double left = u;
        for (int i = 0; i + 1 < BED.length; i++) {
            Vec3 a = bed(i, side), b = bed(i + 1, side);
            double d = a.distanceTo(b);
            if (left <= d || i + 2 == BED.length) {
                Vec3 p = spline(bed(i - 1, side), a, b, bed(i + 2, side), left / d);
                return p.add(0, 0.015 * Math.sin(t * 0.05 + kind) * Math.max(0, 1 - u / 4), 0);
            }
            left -= d;
        }
        return bed(BED.length - 1, side);
    }

    private static Vec3 bed(int i, int side) {
        double[] p = BED[Mth.clamp(i, 0, BED.length - 1)];
        return new Vec3(p[0] * side, p[1], p[2]);
    }

    // ------------------------------------------------------------------ the farewell

    /** Whether a fan in that seat has his hat off by now. */
    public static float bare(int seed, BossState s, float t) { return s != BossState.P5_FAREWELL ? 0 : ramp(t, at("hats") + (seed & 63) * 1.1F, at("hats") + (seed & 63) * 1.1F + 14); }

    /** What he leaves, where he lay. */
    public static final Vec3 COUPON = END.add(0.1, 0.035, 0.2);
}
