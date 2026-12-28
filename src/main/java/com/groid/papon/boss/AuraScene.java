package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Scene 3 of docs/FIGHT_CUTSCENES_HANDOFF.md (BossState.P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME) as a function of one clock that runs through all four, for the game's
 * two sides, the drawn clip and the critic: where he stands, which way he is turned, how loud they are. Places are the bowl's own (blocks from the middle of the sand,
 * the band at -z). He strolls over and is sorry, a little, to the guitar's intro, which goes round under all of it ({@link Song#opening}); then the whole house goes off: he lets them,
 * a hand to his ear; once round the house, waving; down, and up with all of them. Then one girl. A smirk, a spin, a rose in his teeth; a wink; it is hers. (Where the
 * rose is once it has left him, and what the stands do: client/AuraCrowd. The paper, the rockets, the light on him: client/AuraFx.)
 */
public final class AuraScene {
    private AuraScene() {}

    /** His mark, and where he takes you to be: he looks there, and there you are, in the shots that have room for you (boss/Audience). */
    public static final Vec3 HIM = Vec3.ZERO, YOU = new Vec3(1.3, 0, 4.6);
    /** The front row between two aisles, across from the band: nobody misses this seat (Coliseum.seats). */
    public static final double ROW = 5.9;

    /** He sets out from here, and strolls: this many ticks, slowing into his mark. */
    public static final double FROM = -6.2;
    public static final int OVER = 42;

    /** A beat of the scene on its clock; far off when there is no voice data (then there is only the old apology). */
    public static int at(String beat) { return VoiceLines.beat("aura." + beat, 100000); }

    /** The rose is out of his hand: the beat, and the three ticks GeckoLib takes to blend into the clip that has his arm in it (until then it is still in his fist: there were two of them). */
    public static int released() { return at("toss") + 3; }

    public static boolean on(BossState s) { return s == BossState.P2_APOLOGY || s == BossState.P2_HYPE || s == BossState.P2_ROSE || s == BossState.P2_RESUME; }

    /** The scene's clock {@code t} ticks into one of its states. */
    public static float clock(BossState s, float t) {
        return t + (s == BossState.P2_HYPE ? at("drop") : s == BossState.P2_ROSE ? at("solo") : s == BossState.P2_RESUME ? at("where") : 0);
    }

    public static float ramp(float t, float from, float to) {
        float k = Mth.clamp((t - from) / Math.max(0.01F, to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static float toward(Vec3 p) { return (float) (Mth.atan2(p.z - HIM.z, p.x - HIM.x) * Mth.RAD_TO_DEG) - 90F; }

    /** Where he is: straight at us from in front of the band, and on his mark. */
    public static Vec3 stand(float t) {
        float k = Mth.clamp(t / OVER, 0, 1);
        return new Vec3(0, 0, FROM * (1 - (k < 0.7F ? k / 0.85F : 1 - (1 - k) * (1 - k) / 0.51F)));
    }

    /** Which way he faces (degrees, a yaw; 0 is the stands across from the band). */
    public static float yaw(float t) {
        float you = toward(YOU);
        int drop = at("drop"), solo = at("solo"), where = at("where");
        if (t < drop) return you * ramp(t, OVER - 6, OVER + 4) * (1 - ramp(t, drop - 15, drop - 3));
        if (t < solo) return Mth.wrapDegrees(360 * round(t));
        if (t < where) return Mth.wrapDegrees(HER * ramp(t, solo + 3, solo + 15) + 360 * spun(t));
        return Mth.lerp(ramp(t, where, where + 9), HER, you);
    }

    /** How far round the house he is (0..1): he does not hurry it, and he does not stop dead at the end of it. */
    public static float round(float t) {
        float k = Mth.clamp((t - at("circle")) / (at("gather") + 4F - at("circle")), 0, 1);
        return 0.72F * k + 0.28F * k * k * (3 - 2 * k);
    }

    /** ...and how far round the spin: all of it at once, and stopped. */
    public static float spun(float t) {
        float k = Mth.clamp((t - at("spin") - 3F) / (at("land") - at("spin") - 3F), 0, 1);
        return k < 0.35F ? k * k / 0.35F * 0.74F : 1 - (1 - k) * (1 - k) * (1 - 0.35F * 0.74F) / 0.4225F;
    }

    /** The way to her seat from his mark. */
    public static final float HER = 11.6F;

    /** Which way from the middle a place in the stands is (a yaw). */
    public static float bearing(double x, double z) { return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90F; }

    /**
     * How loud a full house is, 0..1 (client/CrowdSounds, and the drawn clip): never quiet. Up for him as he crosses the sand; holding on for his excuses; all there is
     * from the moment his arms go up, and more when he asks; and still a stadium while he picks out one girl in it.
     */
    public static float noise(BossState s, float t) {
        if (WakeScene.on(s)) return WakeScene.noise(WakeScene.clock(s, t));
        if (GodScene.on(s)) return GodScene.noise(s, t);
        if (GuardianScene.on(s)) return GuardianScene.noise(s, t);
        if (!on(s)) return s == BossState.P2_SHOWTIME ? 0.8F : -1;
        t = clock(s, t);
        int drop = at("drop"), gather = at("gather"), boom = at("boom"), solo = at("solo");
        float v = 0.8F - 0.1F * ramp(t, at0("apology.line") - 6, at0("apology.line") + 6);
        v += (1 - v) * ramp(t, drop - 22, drop + 2);
        v -= 0.24F * ramp(t, gather, gather + 14) * (1 - ramp(t, boom - 16, boom));                // they hold their breath with him; they are not good at it
        v -= 0.22F * ramp(t, solo - 6, solo + 18);
        for (String b : new String[]{"land", "toss", "catch"}) v += 0.17F * ramp(t, at(b), at(b) + 4) * (1 - ramp(t, at(b) + 10, at(b) + 24));
        return Math.min(1, v + 0.25F * ramp(t, at("where") + 26, at("fight")));
    }

    private static int at0(String beat) { return VoiceLines.beat(beat, 0); }

    // ------------------------------------------------------------------ the rockets

    /** A rocket over the walls: when it bursts, where, how wide, and which of the flag's colours (0 green, 1 white, 2 red, 3 gold). */
    public record Shell(int at, Vec3 place, float size, int colour) {}

    /** How long one takes to climb. */
    public static final int CLIMB = 13;

    @org.jetbrains.annotations.Nullable private static List<Shell> shells;

    /** Every rocket of the scene: a wall of them as his arms go up; one a beat over whoever he is waving at; everything they have on WILD; and his first word. */
    public static List<Shell> shells() {
        if (shells != null) return shells;
        List<Shell> l = new java.util.ArrayList<>();
        int drop = at("drop"), circle = at("circle"), gather = at("gather"), boom = at("boom");
        if (drop > 50000) return shells = l;
        for (int i = 0; i < 11; i++) l.add(over(drop + 1 + i * 3 / 2 + (i % 3) * 3, 180 + (i - 5) * 21, 24 + 5 * (i % 3), i % 2 == 0 ? 6.5F : 5, i % 4));
        double beat = (at("ole") - circle) / 7.0;
        for (int i = 1; circle + i * beat < gather; i++) {
            int t = (int) Math.round(circle + i * beat);
            // (out ahead of him, where the camera that goes round with him has them behind his head)
            l.add(over(t, yaw(t) + 180 + (i % 2 == 0 ? 24 : -20), 25 + 4 * (i % 3), 5.5F, i % 4));
            if (i % 3 == 0) l.add(over(t + 3, yaw(t) + 180 + (i % 2 == 0 ? -34 : 38), 29, 4.5F, (i + 2) % 4));
        }
        for (int i = 0; i < 30; i++) l.add(over(boom + i * 34 / 30 + (i % 3), i * 137.5F, 23 + 4.5 * (i % 4), i % 5 == 0 ? 8 : 6, i % 4));
        l.add(new Shell(boom + 2, new Vec3(0, 27, -6), 12, 3));
        for (int i = 0; i < 4; i++) l.add(over(at("land") + i * 2, 192 + (i % 2 == 0 ? 30 + 9 * i : -26 - 9 * i), 26, 5, i));
        for (int i = 0; i < 3; i++) l.add(over(at("catch") + 1 + i * 4, (i - 1) * 24, 27, 5, i));
        for (int i = 0; i < 9; i++) l.add(over(at("fight") - 16 + i * 2, 180 + (i - 4) * 26, 25 + 4 * (i % 3), 6, i % 4));
        return shells = List.copyOf(l);
    }

    static Shell over(int at, double yaw, double y, float size, int colour) {
        double a = Math.toRadians(yaw + 90);
        return new Shell(at, new Vec3(Math.cos(a) * (Coliseum.A + 9), y, Math.sin(a) * (Coliseum.B + 9)), size * 1.4F, colour);
    }

    // ------------------------------------------------------------------ her row

    /** The seats of the front row she is in, from hers (0) along to the aisle: where in {@code seats}. */
    public static int[] row(List<Coliseum.Seat> seats) {
        return java.util.stream.IntStream.range(0, seats.size()).filter(i -> inRow(seats.get(i))).boxed()
                .sorted(java.util.Comparator.comparingDouble(i -> seats.get(i).x())).mapToInt(Integer::intValue).toArray();
    }

    public static boolean inRow(Coliseum.Seat s) { return s.row() == 0 && s.z() > 0 && Math.abs(s.x()) < ROW; }

    /** How far over (0..1) somebody is {@code d} ticks after they began to go: slowly, then all at once, and a bounce. */
    public static float over(float d) {
        if (d <= 0) return 0;
        if (d < 9) return (d / 9) * (d / 9);
        return 1 - 0.09F * Math.abs(Mth.sin((d - 9) * 0.6F)) * Math.max(0, 1 - (d - 9) / 10);
    }
}
