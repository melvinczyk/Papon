package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * His coliseum, and his band asleep in it (BossState.P2_ARRIVE, P2_NOTICE, P2_MARCH, P2_WAKE, P2_WAIT, P2_KICK, P2_COUNT) as a function of one clock that runs through all
 * seven, for the game's two sides, the drawn clip and the critic: where he is and which way he is turned, what each of the thirteen is doing, how loud they are. Places
 * are the bowl's own (blocks from the middle of the sand, the band at -z, the singer at 0 1 -15.4). He never stands on top of them to talk (the user): arm's length and
 * the big spatula's for the whack, and two steps back from that for everything he has to say.
 */
public final class WakeScene {
    private WakeScene() {}

    public static int at(String beat) { return VoiceLines.beat("call." + beat, 100000); }

    public static boolean on(BossState s) {
        return s == BossState.P2_ARRIVE || s == BossState.P2_NOTICE || s == BossState.P2_MARCH || s == BossState.P2_WAKE || s == BossState.P2_WAIT || s == BossState.P2_KICK || s == BossState.P2_COUNT;
    }

    public static int from(BossState s) {
        return switch (s) {
            case P2_NOTICE -> at("arrive_end");
            case P2_MARCH -> at("notice_end");
            case P2_WAKE -> at("march_end");
            case P2_WAIT -> at("wake_end");
            case P2_KICK -> at("wait_end");
            case P2_COUNT -> at("kick_end");
            default -> 0;
        };
    }

    public static float clock(BossState s, float t) { return t + from(s); }

    /** How long a state of it is. */
    public static int length(BossState s) {
        return switch (s) {
            case P2_ARRIVE -> at("arrive_end");
            case P2_NOTICE -> at("notice_end") - at("arrive_end");
            case P2_MARCH -> at("march_end") - at("notice_end");
            case P2_WAKE -> at("wake_end") - at("march_end");
            case P2_WAIT -> at("wait_end") - at("wake_end");
            case P2_KICK -> at("kick_end") - at("wait_end");
            default -> BossState.P2_COUNT.duration;
        };
    }

    private static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    // ------------------------------------------------------------------ him

    /** How high he comes from; an arm and a spatula off the singer; where he does his talking; under Gordo, and at his chair. */
    public static final double HIGH = 36, REACH = -11.1, BACK = -9.2;
    public static final Vec3 UNDER = new Vec3(8.7, 0, -12.6), CHAIR = new Vec3(7.45, 1, -15.45), GORDO = new Vec3(6.8, 1, -17.7);

    public static Vec3 stand(float t) {
        int land = at("land");
        if (t < land) { double k = Mth.clamp(t / land, 0, 1); return new Vec3(0, HIGH * (1 - k * k), 0); }
        int go = at("notice_end"), there = at("there"), jolt = at("jolt"), oh = at("oh"), boot = at("boot"), set = at("set");
        if (t < jolt) {
            // at a walk, a step to set off and one to stop
            float k = Mth.clamp((t - go - 3) / (there - go - 3F), 0, 1);
            return new Vec3(0, 0, REACH * (0.6F * k + 0.4F * k * k * (3 - 2 * k)));
        }
        if (t < oh + 9) return new Vec3(0, 0, Mth.lerp(ramp(t, jolt + 4, jolt + 20), (float) REACH, (float) BACK));
        if (t < boot - 7) return new Vec3(0, 0, BACK).lerp(UNDER, ramp(t, oh + 9, at("wait_end")));
        if (t < set) {
            float k = Mth.clamp((t - boot + 7) / 7F, 0, 1);
            return UNDER.lerp(CHAIR, k).add(0, 0.9 * Mth.sin(k * Mth.PI), 0);
        }
        // off the stage behind our back; he has the count to turn his back on
        Vec3 out = AuraScene.stand(0);
        float k = ramp(t, set, set + 8), q = ramp(t, set + 6, set + 26);
        return CHAIR.lerp(UNDER, k).lerp(out, q);
    }

    private static float toward(Vec3 from, Vec3 p) { return (float) (Mth.atan2(p.z - from.z, p.x - from.x) * Mth.RAD_TO_DEG) - 90F; }

    /** Which way he faces (degrees; 0 the stands across from the band, 180 the band). */
    public static float yaw(float t) {
        int spin = at("spin"), turn = at("turn"), go = at("notice_end"), house = at("house"), sore = at("sore"), wake = at("wake_end"), hats = at("hats"), gordo = at("gordo"), oh = at("oh"), wait = at("wait_end"), set = at("set");
        // over them, slowly, side to side; round on his heel to the band; to us; and back
        float v = 13 * Mth.sin((t - at("rise")) * 0.045F) * ramp(t, at("rise"), at("welcome") + 10) * (1 - ramp(t, spin - 10, spin));
        v += 180 * ramp(t, spin, spin + 9);
        v += 172 * ramp(t, turn - 2, turn + 9) - 172 * ramp(t, go - 9, go + 2);
        v += 26 * ramp(t, house - 2, house + 6) * (1 - ramp(t, sore, sore + 8));
        v += 180 * ramp(t, wake - 6, wake + 3) - 146 * ramp(t, hats, hats + 12);
        if (t < oh + 8) return Mth.wrapDegrees(v);
        // to Gordo, and home
        float over = toward(new Vec3(0, 0, BACK), UNDER), at = toward(UNDER, GORDO);
        if (t < wait) return turned(turned(Mth.wrapDegrees(v), over, ramp(t, oh + 8, oh + 14)), at, ramp(t, wait - 6, wait));
        return turned(at, 0, ramp(t, set, set + 12));
    }

    private static float turned(float a, float b, float k) { return a + Mth.wrapDegrees(b - a) * k; }

    // ------------------------------------------------------------------ the thirteen

    private static final double[][] SPOTS = {{0, 1, 5.6}, {-5.6, 2, 1.4}, {-3.4, 2, 1.0}, {-1.2, 2, 1.0}, {-6.6, 1, 3.4}, {-5.0, 1, 4.6}, {-3.3, 1, 3.8}, {3.4, 1, 3.8}, {5.0, 1, 4.6}, {6.8, 1, 3.3}, {1.2, 2, 1.0}, {3.4, 2, 1.0}, {5.6, 2, 1.4}};

    /** Where he sits (Coliseum.bandSpot, in the bowl). */
    public static Vec3 place(BandRole r) { double[] s = SPOTS[r.ordinal()]; return new Vec3(s[0], s[1], -Coliseum.B + s[2]); }

    /** The singer's aviators, once they are on. */
    public static final Vec3 SHADES = new Vec3(0.5, 2.95, -15.4);

    /** What one of them is doing, and the clock at which he began. */
    public record Doing(BandState state, int since) {}

    /** How long after the whack each of them is awake: it goes through them from the front. */
    private static int jolt(BandRole r) { return at("whack") + new int[]{0, 15, 13, 12, 10, 8, 6, 6, 8, 11, 13, 15, 17}[r.ordinal()]; }

    public static Doing band(BandRole r, float t) {
        int whack = at("whack"), hats = at("hats"), horns = at("horns"), shades = at("shades"), boot = at("boot"), set = at("set"), count = at("kick_end");
        if (t >= count) return new Doing(r.singer() ? BandState.COUNT : BandState.READY, r.singer() ? count : set);
        Object[][] of;
        if (r.singer()) {
            of = new Object[][]{{BandState.WHACKED, whack}, {BandState.JACKET_SLOW, whack + 50}, {BandState.HAT_SLOW, shades - 50}, {BandState.SHADES, shades}, {BandState.GRAB, shades + 22}, {BandState.READY, shades + 52}};
        } else if (r.dozer()) {
            int j = jolt(r);
            of = new Object[][]{{BandState.STARTLE, j}, {BandState.GETUP, j + 20}, {BandState.RESLEEP, j + 80}, {BandState.SLEEP, j + 120}, {BandState.STARTLE, boot}, {BandState.GRAB, set - 5}, {BandState.READY, set + 22}};
        } else {
            // the violins' hats and the horns' horns are for the camera
            int j = jolt(r), hat = r.kind.equals("violin") ? hats - 6 : r.kind.equals("trumpet") ? horns - 48 : j + 130, grab = hat + 30;
            of = new Object[][]{{BandState.STARTLE, j}, {BandState.GETUP, j + 20}, {BandState.JACKET, hat - 50}, {BandState.HAT, hat}, {BandState.GRAB, grab}, {BandState.READY, grab + 30}};
        }
        Doing d = new Doing(BandState.SLEEP, 0);
        for (Object[] o : of) if (t >= (Integer) o[1]) d = new Doing((BandState) o[0], (Integer) o[1]);
        return d;
    }

    /** Whoever is up and dressed cannot help looking at Gordo (0..1). */
    public static float stare(BandRole r, float t) { return r.dozer() || band(r, t).state() != BandState.READY && band(r, t).state() != BandState.GRAB ? 0 : ramp(t, at("gordo") - 4, at("gordo") + 6) * (1 - ramp(t, at("boot") + 14, at("set") - 2)); }

    /** What the band says, and which of them: {beat, ticks after, line, role}. */
    public static final Object[][] SAID = {{"whack", 5, "ouch", BandRole.SINGER}, {"sore", 2, "ya_voy", BandRole.SINGER}, {"jolt", 34, "yawn", BandRole.VIOLIN_2}, {"boot", 2, "kicked", BandRole.GUITARRON}};

    // ------------------------------------------------------------------ the stands

    /** {beat, ticks after, what they do}. */
    private static final Object[][] MOODS = {{"", 0, CrowdMood.CHEER}, {"land", -2, CrowdMood.ROAR}, {"welcome", -2, CrowdMood.CHEER}, {"roar1", -6, CrowdMood.ROAR}, {"ready", 4, CrowdMood.CHEER}, {"roar2", -2, CrowdMood.ROAR}, {"music", 0, CrowdMood.CHEER},
            {"hush", 8, CrowdMood.HUSH}, {"whack", 1, CrowdMood.GASP}, {"jolt", 2, CrowdMood.HUSH}, {"house", 8, CrowdMood.ROAR}, {"moment", 0, CrowdMood.CHEER}, {"snore", -6, CrowdMood.HUSH}, {"boot", 1, CrowdMood.ROAR}, {"set", 14, CrowdMood.CLAP}};

    /** What they are doing, and the clock at which they began. */
    public static Object[] mood(float t) {
        Object[] on = {CrowdMood.CHEER, 0};
        for (Object[] m : MOODS) { int from = (((String) m[0]).isEmpty() ? 0 : at((String) m[0])) + (Integer) m[1]; if (t >= from) on = new Object[]{m[2], from}; }
        return on;
    }

    /** How loud a full house is, 0..1 ({@link AuraScene#noise}): all of it for him; and then you could hear a cricket. */
    public static float noise(float t) {
        int hush = at("hush"), whack = at("whack"), jolt = at("jolt"), house = at("house"), moment = at("moment"), snore = at("snore"), boot = at("boot"), set = at("set"), count = at("kick_end");
        float v = 0.82F + 0.18F * ramp(t, at("land") - 8, at("land"));
        v -= 0.3F * ramp(t, at("welcome") - 10, at("welcome")) * (1 - ramp(t, at("roar1") - 8, at("roar1") + 2));
        v -= 0.25F * ramp(t, at("ready"), at("ready") + 8) * (1 - ramp(t, at("roar2") - 4, at("roar2") + 3));
        v = Mth.lerp(ramp(t, hush - 2, hush + 20), v, 0.05F);
        v = Mth.lerp(ramp(t, whack, whack + 3), v, 0.4F);
        v = Mth.lerp(ramp(t, jolt, jolt + 16), v, 0.22F);
        v = Mth.lerp(ramp(t, house + 4, house + 12), v, 0.95F);
        v = Mth.lerp(ramp(t, moment - 6, moment + 10), v, 0.5F);
        v = Mth.lerp(ramp(t, snore - 8, snore), v, 0.12F);
        v = Mth.lerp(ramp(t, boot, boot + 3), v, 0.9F);
        v = Mth.lerp(ramp(t, set, set + 18), v, 0.7F);
        return Mth.lerp(ramp(t, count + 40, count + 112), v, 1);
    }

    /** Rockets over the walls: on his landing, on each of their answers, and one for the count. */
    private static java.util.List<AuraScene.Shell> shells;

    public static java.util.List<AuraScene.Shell> shells() {
        if (shells != null) return shells;
        java.util.List<AuraScene.Shell> l = new java.util.ArrayList<>();
        if (at("land") > 50000) return shells = l;
        for (int i = 0; i < 7; i++) l.add(AuraScene.over(at("land") + 4 + i * 2, 180 + (i - 3) * 30, 25 + 4 * (i % 3), 5.5F, i % 4));
        for (int i = 0; i < 14; i++) l.add(AuraScene.over(at("mine") + 8 + i * 2 + i % 3, i * 137.5F, 24 + 4.5 * (i % 4), i % 4 == 0 ? 7.5F : 5.5F, i % 4));
        for (int i = 0; i < 12; i++) l.add(AuraScene.over(at("roar2") + i * 2, i * 97F + 40, 24 + 4 * (i % 4), i % 3 == 0 ? 7 : 5.5F, (i + 1) % 4));
        for (int i = 0; i < 9; i++) l.add(AuraScene.over(at("kick_end") + 104 + i, 180 + (i - 4) * 24, 25 + 4 * (i % 3), 6, i % 4));
        return shells = java.util.List.copyOf(l);
    }
}
