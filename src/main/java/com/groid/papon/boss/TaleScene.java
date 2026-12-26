package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 5 of docs/FIGHT_CUTSCENES_HANDOFF.md, from the blow that opens his scar (BossState.P4_FALL) to the moon (P4_THRONE), as a function of its tick, for the game's two
 * sides, the drawn clip and the critic: where he is and which way he is turned. Down; up; whose head it is; and then he walks over to the band's stage, sits down on the
 * edge of it, under a throne he has never sat on, and says it (2026-12-24, the user: "He could just say it"; nothing stands in for his story any more). Places are the
 * bowl's own (blocks from the middle of the sand, the band at -z), beats gen_boss_voice's (p4.*).
 */
public final class TaleScene {
    private TaleScene() {}

    /** Where he comes down and gets up; the sand before the stage; the edge of the stage; on his feet again; where he stops, his say said; under the moon. */
    public static final Vec3 DOWN = new Vec3(4, 0, 2), EDGE = new Vec3(0, 0, -10.6), SEAT = new Vec3(0, 1, -12.8), FEET = new Vec3(0, 0, -10.8), CLOSER = new Vec3(0, 0, -5.4), MOON = new Vec3(0, 0, 1);
    /** The way over to it goes round what he threw away. */
    private static final Vec3 ROUND = new Vec3(6.0, 0, -4.0);

    public static int at(String beat) { return VoiceLines.beat("p4." + beat, 100000); }

    public static float ramp(float t, float from, float to) { return AuraScene.ramp(t, from, to); }

    public static boolean on(BossState s) { return s == BossState.P4_FALL || s == BossState.P4_RISEUP || s == BossState.P4_IGNIS || s == BossState.P4_PROPHECY || s == BossState.P4_THRONE; }

    /** A walk from beat to beat: into it and out of it over half a second, one pace between. */
    private static double walked(float t, String go, String stop) {
        double a = at(go), n = at(stop) - a, e = 10, k = Mth.clamp(t - a, 0, n), v = 1 / (n - e);
        return k < e ? v * k * k / (2 * e) : k > n - e ? 1 - v * (n - k) * (n - k) / (2 * e) : v * (k - e / 2);
    }

    /** The bend of his way to the stage, {@code u} 0..1 of its parameter. */
    private static Vec3 bend(double u) { return DOWN.scale((1 - u) * (1 - u)).add(ROUND.scale(2 * u * (1 - u))).add(EDGE.scale(u * u)); }

    /** How far along the bend (its parameter) {@code k} of its length is: one pace all the way round. */
    private static double along(double k) {
        int i = 1;
        double want = k * FAR[FAR.length - 1];
        while (i < FAR.length - 1 && FAR[i] < want) i++;
        return (i - 1 + (want - FAR[i - 1]) / (FAR[i] - FAR[i - 1])) / (FAR.length - 1);
    }

    private static final double[] FAR = new double[41];
    static { for (int i = 1; i < FAR.length; i++) FAR[i] = FAR[i - 1] + bend(i / 40.0).distanceTo(bend((i - 1) / 40.0)); }

    /** He is on the edge of the stage (or getting up on it, or off it). */
    public static boolean seated(BossState s, float t) { return s == BossState.P4_PROPHECY ? t >= at("hop") : s == BossState.P4_THRONE && t < at("landed"); }

    public static Vec3 stand(BossState s, float t) {
        switch (s) {
            case P4_FALL -> {
                // thrown flat, away from us and across; down, and a skid
                float land = at("land"), k = Mth.clamp(t / land, 0, 1), q = Mth.clamp((t - land) / 10, 0, 1);
                Vec3 from = new Vec3(-3.5, 0, 6.5), hit = DOWN.add(-1.9, 0, 1.15);
                return t <= land ? from.lerp(hit, 1 - (1 - k) * (1 - k)).add(0, Math.sin(k * Math.PI) * 3.2, 0) : hit.lerp(DOWN, 1 - (1 - q) * (1 - q));
            }
            case P4_PROPHECY -> {
                if (t < at("hop")) return bend(along(walked(t, "go1", "stop1")));
                // back and up onto it, off both hands
                double k = Mth.clamp((t - at("hop")) / (at("sat") - at("hop")), 0, 1);
                return new Vec3(EDGE.x, k * (2 - k) + 0.35 * Math.sin(Math.PI * k), Mth.lerp(k, EDGE.z, SEAT.z));
            }
            case P4_THRONE -> {
                if (t >= at("moon")) return MOON;                                     // (a cut away from him: the moon)
                if (t < at("landed")) {
                    double k = Mth.clamp((t - at("up")) / (at("landed") - at("up")), 0, 1);
                    return new Vec3(SEAT.x, 1 - k * k * k, Mth.lerp(1 - (1 - k) * (1 - k), SEAT.z, FEET.z));
                }
                return FEET.lerp(CLOSER, walked(t, "go2", "stop2"));
            }
            default -> { return DOWN; }
        }
    }

    /** Which way he faces (a yaw; 0 is the stands across from the band): he never walks but the way he looks. */
    public static float yaw(BossState s, float t) {
        switch (s) {
            case P4_PROPHECY -> {
                double u = along(walked(t, "go1", "stop1"));
                Vec3 d = ROUND.subtract(DOWN).scale(1 - u).add(EDGE.subtract(ROUND).scale(u));
                float way = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                float a = Mth.lerp(ramp(t, at("go1") - 4, at("go1") + 14), 0, way < 0 ? way + 360 : way);
                return Mth.lerp(ramp(t, at("stop1") - 2, at("hop") - 4), a, 0);        // round, his back to it
            }
            case P4_THRONE -> { return -180 * ramp(t, at("lunaknows") + 3, at("lunaknows") + 19); }      // "Ha...": and he turns round to it
            default -> { return 0; }
        }
    }

    /** The mist (0..1), the moon's: in under it while it is dark, thinned when it lights, and closed again for his brothers and sisters. */
    public static float fog(BossState s, float t) { return s == BossState.P4_THRONE ? ramp(t, at("moon"), at("moon") + 100) - 0.55F * (ramp(t, at("moonlit"), at("moonlit") + 26) - ramp(t, at("throne_end") - 10, at("throne_end"))) : 0; }

    /** How far the moon has the light (0..1): from when it comes up, dark, to when it is lit; and until his own are the dead. */
    public static float moonrise(BossState s, float t) { return s == BossState.P4_BRETHREN ? 1 : s == BossState.P4_THRONE ? ramp(t, at("moon"), at("moonlit") - 20) : 0; }

    /** How dark: the dusk the last scene left it in (GodScene.night), and a little later with everything he says; and then the moon's. */
    public static float night(BossState s, float t) {
        return switch (s) {
            case P4_FALL -> Mth.lerp(ramp(t, 0, 200), 0.24F, 0.30F);
            case P4_RISEUP -> 0.30F;
            case P4_IGNIS -> Mth.lerp(ramp(t, 0, 300), 0.30F, 0.35F);
            case P4_PROPHECY -> Mth.lerp(ramp(t, 0, at("prophecy_end")), 0.35F, 0.40F);
            case P4_THRONE -> t >= at("moonlit") ? Mth.lerp(ramp(t, at("throne_end") - 10, at("throne_end")), 0.86F, 0.92F) : t < at("moon") ? Mth.lerp(ramp(t, 0, at("mistake") + 100), 0.40F, 0.48F) : Mth.lerp(ramp(t, at("moon") + 16, at("moonlit")), 0.48F, 0.80F);
            default -> 0;
        };
    }

    /** Where Ignis's head comes down: over his shoulder, behind him. It lies there till the moon is up. */
    public static final Vec3 LANDS = DOWN.add(-1.7, 0, -3.2);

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
}
