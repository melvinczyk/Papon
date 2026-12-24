package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Scene 3 of docs/FIGHT_CUTSCENES_HANDOFF.md (BossState.P2_APOLOGY, P2_RESUME, P2_HYPE) as a function of its tick, for the game's two sides, the drawn clip and
 * the critic: where he stands, which way he is turned, who has to be up. Places are the bowl's own (blocks from the middle of the sand, the band at -z). He comes
 * over and is sorry; then a rose out of nowhere, tapped like a baton; he conducts the stands with it and shuts them up with a fist. One girl in the front row has
 * not sat down. The rose goes in his teeth and he dances for her; a kiss on it, and it is hers; the wink; she faints, and her row goes down after her. (Where the
 * rose is once it has left him, and what the stands do: client/AuraCrowd.)
 */
public final class AuraScene {
    private AuraScene() {}

    /** His mark, and where he takes you to be: he looks there, nobody is drawn there (the camera stands in for you). */
    public static final Vec3 HIM = Vec3.ZERO, YOU = new Vec3(1.3, 0, 4.6);
    /** The front row between two aisles, across from the band: nobody misses this seat (Coliseum.seats). */
    public static final double ROW = 5.9;

    /** He sets out from here: {@link #STEPS} steps of {@link #STEP} ticks, each as long as his legs are, so his feet stay where he puts them. */
    public static final double FROM = -3.2;
    public static final int STEP = 5, STEPS = 8;

    /** A beat of the scene on P2_APOLOGY's clock; far off when there is no voice data (then there is only the old apology). */
    public static int at(String beat) { return VoiceLines.beat("aura." + beat, 100000); }

    public static float ramp(float t, float from, float to) {
        float k = Mth.clamp((t - from) / Math.max(0.01F, to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static float toward(Vec3 p) { return (float) (Mth.atan2(p.z - HIM.z, p.x - HIM.x) * Mth.RAD_TO_DEG) - 90F; }

    /** Where he is on P2_APOLOGY's clock: straight at us from in front of the band, and on his mark. */
    public static Vec3 stand(float t) { return new Vec3(0, 0, FROM * (1 - Mth.clamp(t / (STEP * STEPS), 0, 1))); }

    /** Which way he faces (degrees, a yaw; 0 is the stands across from the band). */
    public static float yaw(float t) {
        float you = toward(YOU);
        int aura = VoiceLines.beat("apology.aura", 162);
        if (t < aura) return you * ramp(t, STEP * STEPS - 6, STEP * STEPS + 4);
        if (t < at("wave")) return Mth.lerp(ramp(t, aura, at("rose")), you, 0);
        if (t < at("all")) return -180 + 180 * (t - at("wave")) / (at("all") - at("wave"));
        if (t < at("bite")) return 0;
        if (t < at("shrug")) return HER * ramp(t, at("bite"), at("bite") + 10);
        return Mth.lerp(ramp(t, at("shrug"), at("shrug") + 9), HER, you);
    }

    /** ...and through P2_HYPE: one side of the house, round the front of him to the other, and back to you. */
    public static float hypeYaw(float t) {
        float you = toward(YOU);
        if (t < 37) return Mth.lerp(ramp(t, 0, 12), you, -78);
        if (t < 108) return Mth.lerp(ramp(t, 37, 50), -78, 78);
        return Mth.lerp(ramp(t, 108, 122), 78, you);
    }

    /** The way to her seat from his mark. */
    private static final float HER = 11.6F;

    /** How far round from where he faces his pointing hand is in the wave: out to his right and back (degrees). */
    public static final float POINT = 194;

    /** Which way from the middle a place in the stands is (a yaw). */
    public static float bearing(double x, double z) { return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90F; }

    // ------------------------------------------------------------------ her row

    /** The seats of the front row that go down, from hers (0) along to the aisle: where in {@code seats}. */
    public static int[] row(List<Coliseum.Seat> seats) {
        return java.util.stream.IntStream.range(0, seats.size()).filter(i -> inRow(seats.get(i))).boxed()
                .sorted(java.util.Comparator.comparingDouble(i -> seats.get(i).x())).mapToInt(Integer::intValue).toArray();
    }

    public static boolean inRow(Coliseum.Seat s) { return s.row() == 0 && s.z() > 0 && Math.abs(s.x()) < ROW; }

    /** When the {@code i}th of a row of {@code n} goes over: one after the other; the last not until he has had a good look at what is coming. */
    public static float falls(int i, int n) {
        return i == 0 ? at("fall") : i == n - 1 ? at("topple") : at("fall") + 6 + (at("last") - 4F - at("fall") - 6) * (i - 1) / Math.max(1, n - 2);
    }

    /** How far over (0..1) somebody is {@code d} ticks after they began to go: slowly, then all at once, and a bounce. */
    public static float over(float d) {
        if (d <= 0) return 0;
        if (d < 9) return (d / 9) * (d / 9);
        return 1 - 0.09F * Math.abs(Mth.sin((d - 9) * 0.6F)) * Math.max(0, 1 - (d - 9) / 10);
    }
}
