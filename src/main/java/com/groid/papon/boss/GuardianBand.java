package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What his band does in the second half of scene 6 (BossState.P4_BOW .. P4_HONOR; {@link GuardianScene}), by the tick, for the game and the drawn clip (2026-12-24, the user: "a lot better
 * animations for when they are hyping each other up ... better cuts like them hugging each other too and saying goodbye and then the main leader in the front is still stoic ... and then starts
 * playing and all of the other members follow and bow to him"). They stare at what comes out of the moon; they get each other ready for it, two by two; they bow to Papon; they say goodbye,
 * and hold on to each other; and the one who leads them has not moved. He says it; they let go, stand up straight, and take off their hats to him; and he plays, and they are all in it.
 */
public final class GuardianBand {
    private GuardianBand() {}

    /** What one of them is doing, how far that is off his own place, which way he is turned (degrees over his own way), and the tick of the scene's state it began. */
    public record Act(BandState state, Vec3 off, float turn, int from) {}

    private static final Vec3 HERE = Vec3.ZERO;

    private static int at(String beat) { return GuardianScene.at(beat); }

    private static float ramp(float t, float a, float b) { return GuardianScene.ramp(t, a, b); }

    /** Bow to him: from here till here (P4_HONOR). */
    private static int bows() { return at("been") + 10; }

    private static int up() { return at("need") + 4; }

    /** A tick or two after the man beside him: nobody does anything at once but his leader's bow. */
    private static int late(BandRole r) { return r.ordinal() * 5 % 7; }

    public static boolean on(BossState s) { return s == BossState.P4_BOW || s == BossState.P4_SERPENTS || s == BossState.P4_TALKING || s == BossState.P4_TOBAND || s == BossState.P4_HONOR; }

    public static Act act(BandRole r, BossState s, float t) {
        int hit = GuardianScene.BOW_HIT + 6 + late(r), round = at("over") - 8 + late(r);
        // (it is behind them: round they go, over whichever shoulder, and back again after what has just gone over their heads)
        float about = r.ordinal() % 2 == 0 ? 180 : -180;
        return switch (s) {
            case P4_BOW -> r.singer() ? new Act(BandState.STOIC, HERE, 0, 0) : t < hit ? new Act(BandState.HYPED, HERE, 0, 0) : new Act(BandState.GAZE, HERE, about * ramp(t, hit, hit + 12), hit);
            case P4_SERPENTS -> r.singer() ? new Act(BandState.STOIC, HERE, 0, 0) : t < round + 16 ? new Act(BandState.GAZE, HERE, about * (1 - ramp(t, round, round + 14)), 0) : new Act(BandState.HYPED, HERE, 0, round + 16);
            case P4_TALKING -> new Act(r.singer() ? BandState.STOIC : BandState.HYPED, HERE, 0, 0);
            case P4_TOBAND -> ready(r, t);
            case P4_HONOR -> goodbye(r, t);
            default -> new Act(BandState.PLAY, HERE, 0, 0);
        };
    }

    /** The clip each of them has for it (tools/gen_band_anims.py: the goodbye); null for any other state. */
    public static String clip(BandRole r, BandState s) {
        String me = r.name().toLowerCase(java.util.Locale.ROOT);
        return switch (s) {
            case GAZE -> "gaze_" + "abc".charAt(r.ordinal() % 3);
            case STOIC -> "stoic";
            case SOLO -> "solo";
            case TIP -> "tip_" + r.animKind();
            case GATHER -> (r.coro() ? "grab_" : "gather_") + r.animKind();                         // (the coro never took their hats off)
            case HUG -> "hug_" + me;
            case PUMP -> "pump_" + me;
            default -> null;
        };
    }

    public static boolean loops(BandRole r, BandState s) { return s == BandState.GAZE || s == BandState.STOIC || (s == BandState.HUG || s == BandState.PUMP) && r.coro() || s == BandState.PUMP && r.kind.equals("violin"); }

    /** Two of the trumpets have each other by the fists; the fiddles clap hands; the coro are a wall, all three, up and down; and they see who is coming. */
    private static Act ready(BandRole r, float t) {
        if (r.singer()) return new Act(BandState.STOIC, HERE, 0, 0);
        int comes = at("comes") + 10 + 2 * late(r);
        boolean pair = switch (r) { case TRUMPET_1, TRUMPET_2, VIOLIN_1, VIOLIN_2, CORO_1, CORO_2, CORO_3 -> true; default -> false; };
        if (!pair) return t < comes ? new Act(BandState.HYPED, HERE, 0, 0) : new Act(BandState.READY, HERE, 0, comes);
        if (t < comes) return new Act(BandState.PUMP, near(r, 1), face(r, false), 0);
        return new Act(t < comes + BandState.GRAB.duration ? BandState.GRAB : BandState.READY, near(r, 1 - ramp(t, comes, comes + 10)), face(r, false) * (1 - ramp(t, comes, comes + 10)), t < comes + BandState.GRAB.duration ? comes : comes + BandState.GRAB.duration);
    }

    /**
     * Two of them together: the middle of them (x, z, off the middle of the bowl), which way they are turned between them (degrees over their own), how far apart they stand, how far each is turned
     * in on the other. Side by side, with their faces to whoever is out in front: a head as wide as he is has no face from the side (tools/gen_band_anims.py: PAIRS, the same numbers).
     */
    private record Pair(double x, double z, float way, double apart, float in) {}
    private static final Pair FISTS = new Pair(-4.5, -41, 0, 1.8, 18), CLAPS = new Pair(-5.8, -38, 37, 1.8, 26), BROTHERS = new Pair(-5.8, -38, 37, 1.20, 10), HERMANOS = new Pair(-4.5, -41, 0, 1.38, 10), COMPADRES = new Pair(5.75, -38, 15, 1.46, 8);

    private static Pair pair(BandRole r, boolean held) {
        return switch (r) {
            case TRUMPET_1, TRUMPET_2 -> held ? HERMANOS : FISTS;
            case VIOLIN_1, VIOLIN_2 -> held ? BROTHERS : CLAPS;
            case VIHUELA, GUITARRON -> COMPADRES;
            default -> null;
        };
    }

    /** Which of the two: the one on the right hand of the other, or on his left. */
    private static int side(BandRole r) { return r == BandRole.TRUMPET_1 || r == BandRole.VIOLIN_1 || r == BandRole.VIHUELA ? -1 : 1; }

    private static Vec3 home(BandRole r) {
        return switch (r) {
            case TRUMPET_1 -> new Vec3(-5.6, 0, -41);
            case TRUMPET_2 -> new Vec3(-3.4, 0, -41);
            case VIOLIN_1 -> new Vec3(-6.6, 0, -38.6);
            case VIOLIN_2 -> new Vec3(-5.0, 0, -37.4);
            case VIHUELA -> new Vec3(5, 0, -37.4);
            default -> new Vec3(6.8, 0, -38.7);
        };
    }

    /** How far that is from his own place. */
    private static Vec3 with(BandRole r, boolean held) {
        Pair p = pair(r, held);
        double a = Math.toRadians(p.way), k = side(r) * p.apart / 2;
        return new Vec3(p.x + Math.cos(a) * k, 0, p.z + Math.sin(a) * k).subtract(home(r));
    }

    private static Vec3 near(BandRole r, float k) {
        return (switch (r) {
            case CORO_1 -> new Vec3(0.55, 0, 0);
            case CORO_3 -> new Vec3(-0.55, 0, 0);
            default -> pair(r, false) == null ? HERE : with(r, false);
        }).scale(k);
    }

    /** Over his own way (which is out to the house: +z), in on the man he is with. */
    private static float face(BandRole r, boolean held) {
        Pair p = pair(r, held);
        return p == null ? 0 : p.way + side(r) * p.in;
    }

    private static final Vec3[] STAND = {new Vec3(0, 0, -36.4), new Vec3(-5.6, 0, -41), new Vec3(-3.4, 0, -41), new Vec3(-1.2, 0, -41), new Vec3(-6.6, 0, -38.6), new Vec3(-5, 0, -37.4), new Vec3(-3.3, 0, -38.2),
            new Vec3(3.4, 0, -38.2), new Vec3(5, 0, -37.4), new Vec3(6.8, 0, -38.7), new Vec3(1.2, 0, -41), new Vec3(3.4, 0, -41), new Vec3(5.6, 0, -41)};

    /** Where his eyes are: {degrees to his left, degrees up}. On the moon while they have their backs to the house; on the man he is with; on the one who leads them, once he has spoken; on Papon. */
    public static float[] glance(BandRole r, BossState s, float t) {
        Act a = act(r, s, t);
        Vec3 me = STAND[r.ordinal()].add(a.off);
        BandRole other = switch (r) {
            case TRUMPET_1 -> BandRole.TRUMPET_2; case TRUMPET_2 -> BandRole.TRUMPET_1; case VIOLIN_1 -> BandRole.VIOLIN_2; case VIOLIN_2 -> BandRole.VIOLIN_1;
            case VIHUELA -> BandRole.GUITARRON; case GUITARRON -> BandRole.VIHUELA; case CORO_1, CORO_3 -> BandRole.CORO_2; case CORO_2 -> t % 90 < 45 ? BandRole.CORO_1 : BandRole.CORO_3;
            case GUITAR -> BandRole.VIHUELA; default -> BandRole.SINGER;
        };
        if (s == BossState.P4_BOW || s == BossState.P4_SERPENTS) return a.state == BandState.GAZE ? new float[]{0, 24} : new float[]{0, r.singer() ? 0 : 10};
        boolean them = s == BossState.P4_TOBAND && a.state == BandState.PUMP || s == BossState.P4_HONOR && t >= up() + 14 && t < at("orgullo");
        if (!r.singer() && s == BossState.P4_HONOR && t >= at("orgullo")) other = BandRole.SINGER;
        else if (r.singer() || !them) return glance(new Vec3(0, 0.6, -31.2).subtract(me), a.turn);
        return glance(STAND[other.ordinal()].add(act(other, s, t).off).subtract(me), a.turn);
    }

    public static float[] glance(Vec3 to, float yaw) {
        double a = Math.toRadians(yaw), left = to.x * Math.cos(a) + to.z * Math.sin(a), on = -to.x * Math.sin(a) + to.z * Math.cos(a);
        return new float[]{(float) Math.toDegrees(Math.atan2(left, on)), (float) Math.toDegrees(Math.atan2(to.y, Math.max(0.5, Math.hypot(left, on))))};
    }

    /** Into each other's arms, from how he stood. */
    private static Act hold(BandRole r, float t, int at, float from) {
        float k = ramp(t, at + 2, at + 14);
        return new Act(BandState.HUG, with(r, true).scale(k), Mth.lerp(k, from, face(r, true)), at);
    }

    private static Act goodbye(BandRole r, float t) {
        int fa = at("farewell_a"), hug = at("hug"), ven = at("ven"), dear = at("quiero"), order = at("orgullo"), yes = at("maestro"), solo = at("solo"), song = at("song");
        if (r.singer()) return t < at("nod") - 2 ? new Act(BandState.STOIC, HERE, 0, 0) : t < song ? new Act(BandState.SOLO, HERE, 0, at("nod") - 2) : new Act(BandState.PLAY, HERE, 0, song);
        if (t >= song) return new Act(BandState.PLAY, HERE, 0, song);
        // it is his; and one after another they are with him
        if (t >= yes + 46) return new Act(BandState.READY, HERE, 0, yes + 46);
        if (t >= yes - 8) return new Act(BandState.TIP, HERE, 0, yes - 8);
        // he has said it: they let go of each other, his hat on again, what he plays with off the floor; the one who had nobody had never put his down
        int lets = order + 24 + late(r);
        if (t >= lets && r != BandRole.GUITAR) {
            Act was = goodbye(r, lets - 1);
            float back = 1 - ramp(t, lets, lets + 12);
            return new Act(t < lets + 30 ? BandState.GATHER : BandState.READY, was.off.scale(back), was.turn * back, t < lets + 30 ? lets : lets + 30);
        }
        if (t < bows()) return new Act(BandState.READY, HERE, 0, 0);
        if (t < up()) return new Act(BandState.BOW, HERE, 0, bows());
        return switch (r) {
            // "it has been an honor to be a mariachi in this life": to his brother; who says it back; and that is all either of them can say
            case VIOLIN_1, VIOLIN_2 -> {
                float to = (r == BandRole.VIOLIN_1 ? -34 : 88) * ramp(t, fa - 6, fa + 6);
                yield t < hug - 6 ? new Act(BandState.READY, HERE, to, up()) : hold(r, t, hug - 6, to);
            }
            // Gordo has him off the ground
            case GUITARRON, VIHUELA -> t < ven - 6 ? new Act(BandState.LISTEN, HERE, 0, up()) : hold(r, t, ven - 6, 0);
            case TRUMPET_1, TRUMPET_2 -> t < dear - 24 ? new Act(BandState.LISTEN, HERE, 0, up()) : hold(r, t, dear - 24, 0);
            case CORO_1, CORO_2, CORO_3 -> t < hug ? new Act(BandState.LISTEN, HERE, 0, up()) : new Act(BandState.HUG, near(r, ramp(t, hug, hug + 12)), 0, hug);
            // the one at the end of the row has nobody: at the one, at the other
            default -> new Act(BandState.LISTEN, HERE, 0, up());
        };
    }

    /** Everything his band says after the smirk: {where, on which beat, after it, who, what (voice.band.*), for how long it is up over him}. */
    public record Said(BossState in, String beat, int after, BandRole who, String line, int ticks) {}
    public static final Said[] SAID = {
            new Said(BossState.P4_BOW, "miren", 0, BandRole.VIOLIN_1, "p4_miren", 40),
            new Said(BossState.P4_SERPENTS, "around", -36, BandRole.CORO_1, "p4_hype_serp", 58),
            new Said(BossState.P4_TOBAND, "nacimos", 0, BandRole.TRUMPET_2, "p4_nacimos", 58),
            new Said(BossState.P4_TOBAND, "huesos", 0, BandRole.TRUMPET_1, "p4_huesos", 40),
            new Said(BossState.P4_TOBAND, "ultima", 0, BandRole.CORO_2, "p4_hype_last", 58),
            new Said(BossState.P4_HONOR, "farewell_a", 0, BandRole.VIOLIN_2, "p4_honor_a", 80),
            new Said(BossState.P4_HONOR, "farewell_b", 0, BandRole.VIOLIN_1, "p4_honor_b", 72),
            new Said(BossState.P4_HONOR, "ven", 0, BandRole.GUITARRON, "p4_ven", 46),
            new Said(BossState.P4_HONOR, "quiero", 0, BandRole.TRUMPET_2, "p4_quiero", 44),
            new Said(BossState.P4_HONOR, "orgullo", 0, BandRole.SINGER, "p4_orgullo", 80),
            // (three of them on the one take, each in his own voice: all of them)
            new Said(BossState.P4_HONOR, "maestro", 0, BandRole.VIOLIN_2, "p4_maestro", 36),
            new Said(BossState.P4_HONOR, "maestro", 1, BandRole.TRUMPET_2, "p4_maestro", 36),
            new Said(BossState.P4_HONOR, "maestro", 2, BandRole.CORO_1, "p4_maestro", 36)};

    /** Where what his band say is the scene's as much as what he says (2026-12-24, the user: "the mariachi are too quiet or the crowd is too loud. We can't hear them"): at your ear wherever the
     *  camera is (client/SoundMix; tools/fight_sound.py). */
    public static boolean heard(BossState s) { return yields(s) || s == BossState.P4_HALFBAKED; }

    /** ...and where the stands and the song go down under it (VoiceDuck, CrowdSounds). Not in the roar he rises to: that is locked as it is. */
    public static boolean yields(BossState s) { return s.theEnd() || GuardianScene.party(s) || GodScene.on(s) || WakeScene.on(s); }

    /** His place, and how he stands on it, from how the coliseum has him. */
    public static Vec3 place(Vec3 spot, Act a) { return spot.add(a.off); }

    public static float yaw(float home, Act a) { return Mth.wrapDegrees(a.turn) + home; }
}
