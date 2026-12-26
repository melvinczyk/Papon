package com.groid.papon.finale;

import com.groid.papon.finale.OfrendaBlocking.Ease;
import com.groid.papon.finale.OfrendaBlocking.Path;
import com.groid.papon.finale.Rope.Act;
import com.groid.papon.finale.Rope.Prop;
import com.groid.papon.finale.Rope.Who;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act IV's blocking (docs/FINALE_ACT4.md): the hall he walks into and everyone in it, by scene time. Every boss off work at a gag of their own ({@link #S}: where, how turned,
 * doing what, from when; moved only across cuts, or walked), the crowd packed round them ({@link #crowd}: in each shot only those who are not in its way), him ({@link #PATH}), the
 * bar and its drinks, the room's furniture. Nobody bounces to the beat (the user, 2026-12-21). Pure functions of scene time, read by the game, the simulator and the animatic alike.
 */
public final class Room {
    private Room() {}

    public static final double Y = FinaleSet.TOP;
    private static final double HOV = OfrendaBlocking.HOVER;

    private static Vec3 g(double x, double z) { return new Vec3(x, Y + HOV, z); }

    private static Vec3 f(double x, double z) { return new Vec3(x, Y, z); }

    /** In the room: from the doors shutting behind him to the end. */
    private static boolean on(float t) { return t >= SHUT && t < END; }

    // ------------------------------------------------------------------ the room's things

    /** Helvar's table; the support group's; Azazel's booth; Sirok's long one; the buffet; the punch; the Leviathan over three booths; the mics; the band's door. */
    public static final Vec3 TABLE = f(4.5, 574.0), GROUP_AT = f(3.5, 580.5), BOOTH = f(-6.5, 568.0), TWILIGHT = f(-3.5, 584.5), BUFFET_AT = f(-7.5, 591.0), BOWL = f(25.5, 586.0), LEVIATHAN = f(34.0, 581.6),
            MIC = new Vec3(13.5, Y + 2, 601.9), BACKUP_MIC = new Vec3(22.8, Y + 2, 602.2), HIS_MIC = new Vec3(25.6, Y + 2, 600.5), DOOR_BAND = f(34.9, 590.0), CHEST_AT = f(35.7, 574.2);
    /** The bar: his stool, the girls', Ignis's beside him, the end of it (Helvar's tab, and his lamp). */
    public static final Vec3 STOOL = g(25.3, 571.4).add(0, 0.07, 0), GIRL1 = new Vec3(27.0, Y + 0.56, 571.7), GIRL2 = new Vec3(28.3, Y + 0.56, 571.7), IGNIS_BY = f(22.2, 571.65), HELVAR_BAR = f(32.6, 572.0);
    /** On the counter in front of him, in front of Ignis. */
    public static final Vec3 HIS_SPOT = new Vec3(24.75, Y + 1, 570.5), IGNIS_SPOT = new Vec3(23.0, Y + 1, 570.45);
    /** The table's top: table_long at this scale. */
    static final float TABLE_K = 0.65F;
    static final double TABLE_UP = 0.75;
    /** Helvar's: a table and chairs his size (2026-12-22, the user: "hes too small"), and Orion's place at it. */
    private static final double BIG_K = 1.9, BIG_UP = 1.425;
    private static final Vec3 HELVAR_SEAT = f(4.5, 572.45), ORION_SEAT = f(6.55, 574.05), ORION_BY = f(8.2, 575.3), ORION_SIDE = f(7.35, 575.2), ORION_FRONT = f(6.3, 574.05), ORION_ROUND = f(6.2, 575.25);
    /** The coat check, by the doors: its counter, who hands in what, the kobold behind it, the mirror. */
    private static final Vec3 COATS = f(0.8, 568.8), COAT_BY = f(0.8, 570.4), MIRROR_AT = f(5.2, 569.7), PLEASED = f(3.1, 569.7);
    /** The cake's table; who cuts it. */
    static final Vec3 CAKE_AT = f(14.7, 576.9), CUTS_AT = f(14.7, 574.3);
    private static final Vec3 THROWS = f(18.4, 587.2);
    private static final float BOWLDER_K = fit("skarrier_mobs:bowlder", 2.4);
    static final double CAKE_UP = 0.92, CAKE_K = 0.85;
    /** Where the two machines meet; Ignis, the Enforcer and Helvar; the thing out of the caves, before the stage. */
    private static final Vec3 SCAN_AT = f(12.2, 576.9), BOMBS_AT = f(17.2, 576.9), YETI_AT = f(0.8, 592.8), WORM_AT = f(-3.2, 589.2).add(0, -0.35, 0), CUP_AT = f(14.7, 574.3), MACHINES = f(14.7, 576.9), KING = f(13.2, 576.4), KNEEL = f(15.5, 576.4), THIRD = f(14.5, 572.9), CAVE_AT = f(13.5, 594.3);

    /** Down the bar from beyond the picture, stopping dead at its place at {@code there}. */
    private static Vec3 slid(Vec3 spot, float t, float there) { double u = 1 - ramp(t, DRINKS - 14, there); return spot.add((31 - spot.x) * u * u, 0, 0); }

    /** Papon's drink: slid along the bar to him, in his left hand (Ignis's side) from the lift until it is drunk, back on the bar, and at "Hold my
     *  drink." pushed along to Ignis. */
    static Vec3 glass(float t) {
        double lift = smooth(ramp(t, LIFT - 4, LIFT + 6)) * (1 - smooth(ramp(t, HOLDDRINK - 14, HOLDDRINK - 4)));
        Vec3 at = slid(HIS_SPOT, t, DRINKS + 4);
        if (lift > 0) at = at.lerp(hand(t), lift);
        return at.lerp(IGNIS_SPOT.add(0.45, 0, 0), smooth(ramp(t, HOLDDRINK + 2, HOLDDRINK + 10)));
    }

    /** Ignis's: on the bar until he picks it up; in his right fist (Show.ignisHand) from then on. */
    static Vec3 ignisGlass(float t) {
        Vec3 at = slid(IGNIS_SPOT, t, DRINKS + 7);
        double up = smooth(ramp(t, LIFT - 5, LIFT + 1)) * (1 - smooth(ramp(t, HOLDDRINK + 34, HOLDDRINK + 42)));
        return up > 0 ? at.lerp(Show.ignisHand(t).add(0, -0.2, 0), up) : at;
    }

    /** The end of his left fist (HeldAt, blended from clip to clip as GeckoLib does), where he holds his glass. */
    private static Vec3 hand(float t) {
        OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t), next = OfrendaBlocking.ghost(t + BLEND);
        double[] a = HeldAt.at(p.clip(), t - p.clipFrom()), b = next.clip().equals(p.clip()) ? null : HeldAt.at(next.clip(), 0);
        if (a == null) a = b != null ? b : HeldAt.at("g_clink", 60);
        Vec3 at = p.local(a[0], a[1], a[2]);
        return b == null ? at : at.lerp(p.local(b[0], b[1], b[2]), ramp(t, next.clipFrom() - BLEND, next.clipFrom()));
    }

    /** Whether somebody too big for the door is at the window. */
    static boolean looksIn(float t) { return t > EYE4 - 20 && t >= cut(EYE4 - 2) && t < cut(CHORUS1) || t > STRAWS - 20 && t >= cut(STRAWS) && t < cut(PAID4); }

    /** Whoever has nothing else to do while the band plays dances (MobMoves' "party"): not in the blackout, not our own people or the ones the scene poses itself. */
    static boolean dances(String name, String id, Act a, float t) {
        return (t >= SONG + 8 && t < DARK4 - 1 || t >= BURST4 && t < cut(LENS)) && a.shown() && a.walk() < 0.02 && (a.anim().isEmpty() || a.anim().equals("idle"))
                && a.at().z > FinaleSet.VENUE_Z0 && !id.startsWith("papon:") && !Bosses.rig(name);
    }

    /** The second chorus. */
    private static final int SECOND = beat(98.6);

    /** When they change what they dance, each at a cut of the song's: its choruses, and the lights coming back. */
    private static float verse(float t) { return t >= cut(CHORUS3) ? cut(CHORUS3) : t >= BURST4 ? BURST4 : t >= cut(SECOND) ? cut(SECOND) : t >= cut(CHORUS1) ? cut(CHORUS1) : SONG + 8; }

    /** Which of its kind's three dances (client/MobCastMoves): not the one it did before, and not all of a kind the same. */
    static String dance(String name, float t) {
        float v = verse(t);
        int n = v >= cut(CHORUS3) ? 4 : v >= BURST4 ? 3 : v >= cut(SECOND) ? 2 : v >= cut(CHORUS1) ? 1 : 0, h = name.hashCode() * 0x9E3779B1 >>> 8;
        int k = Math.floorMod(h + n * (1 + (h >>> 4 & 1)), 3);
        return k == 0 ? "party" : "party" + (k + 1);
    }

    /** From when: not all on the same foot. */
    static float danceFrom(String name, float t) { return verse(t) - Math.floorMod(name.hashCode() * 0x9E3779B1 >>> 11, 16) * 4; }

    /** Between 0 and 1, by who it is and what it is for. */
    private static double of(String name, int salt) { return rnd(name.hashCode(), salt); }

    /**
     * What whoever has nothing else to do does with itself until the band plays (2026-12-22, the user: "more unique things"; before, half of the night was one idle round and round for each
     * of them): talks a while, listens a while, only stands there, each by its own clock; listens once he is at the mic, and keeps still while he reads the card; and for each of the four as
     * they are called on, most of them make themselves heard, each in its own time and way. Whoever a shot is about is left alone: a gag is not talked over with the hands.
     */
    static Act about(String name, String id, Act a, float t) {
        if (t < SHUT || t >= SONG + 8 || !a.shown() || a.walk() > 0.02 || !(a.anim().isEmpty() || a.anim().equals("idle")) || a.at().z < FinaleSet.VENUE_Z0 || id.startsWith("papon:") || Bosses.rig(name)) return a;
        for (int[] c : CHEERED) {
            float from = c[0] + (float) (12 * of(name, 21)), to = c[1] - (float) (26 * of(name, 22));
            if (t >= from && t < to && of(name, 23 + c[0]) < 0.8) return a.doing(dance(name, t), from - (float) (64 * of(name, 25)));
        }
        if (t >= CARD4 - 10 && t < GROIDS || subject(a.at(), t)) return a;
        // turns of nine seconds or so, begun at its own moment
        float turn = 150 + (float) (70 * of(name, 26)), from = SHUT - turn * (float) of(name, 27);
        int n = (int) ((t - from) / turn);
        double k = of(name, 100 + n);
        if (t >= WIDE4 + 60) return k < 0.4 ? a.doing("idle3", from + n * turn) : a;
        return k < 0.4 ? a.doing("idle2", from + n * turn) : k < 0.7 ? a.doing("idle3", from + n * turn) : a;
    }

    private static final java.util.Map<Integer, List<Vec3>> SUBJECTS = new java.util.concurrent.ConcurrentHashMap<>();

    private static final ThreadLocal<Boolean> ASKING = new ThreadLocal<>();

    /** Whether the shot on at {@code t} is of what is there. */
    private static boolean subject(Vec3 at, float t) {
        int k = com.groid.papon.finale.client.OfrendaCamera.index(t);
        List<Vec3> l = SUBJECTS.get(k);
        if (l == null) {
            // (what a shot is of is asked of whoever it is of, who ask this)
            if (ASKING.get() != null) return false;
            ASKING.set(true);
            l = new ArrayList<>();
            try {
                List<Vec3[]> q = com.groid.papon.finale.client.OfrendaCamera.lines(k);
                for (int i = 0; i < q.size() - 1; i++) l.add(q.get(i)[1]);
            } finally {
                ASKING.remove();
            }
            SUBJECTS.put(k, l);
        }
        for (Vec3 q : l) if (Math.hypot(q.x - at.x, q.z - at.z) < 3.2) return true;
        return false;
    }

    /** From when to when the crowd is loud, before the song and after it. */
    private static final int[][] CHEERED = {{IN_MEX, IN_MEX + 70}, {IN_ZERO, IN_ZERO + 60}, {IN_BLIND, IN_BLIND + 58}, {IN_MELVIN, IN_MELVIN + 60}, {ANN_GO + 40, CLICKS - 4}};

    /** Where the light on somebody is taken: just over their feet; the giants looking in at the window stand sunk in the ground, so at the window (the animatic's lit_from is this). */
    public static Vec3 litFrom(Vec3 at) { return at.y < Y - 4 && at.z < FinaleSet.VENUE_Z0 && at.z > FinaleSet.VENUE_Z0 - 12 ? new Vec3(at.x, Y + 2.5, FinaleSet.VENUE_Z0 - 0.5) : at.add(0, 0.5, 0); }

    private static void prop(List<Prop> out, String mesh, Vec3 at, double yaw, double pitch, double roll, double k) { out.add(new Prop(mesh, at, (float) yaw, (float) pitch, (float) roll, (float) k)); }

    /** The power pole out front: snapped by a tail, and stood back up by its owner. (2026-12-23, the user: "there is no power pole in there yet it's in there in the act 4 scenes") It has stood
     *  there since before he drove up, whenever outside is seen. */
    public static void pole(float t, List<Prop> out) {
        if (t < SHUT + 20 || t >= OUT4 - 4 && t < CAVE || t >= POLE_UP - 4 && t < BURST4 + 4) {
            double down = t < DARK4 - 4 ? 0 : t < CAVE ? ramp(t, DARK4 - 3, DARK4 + 9) : 1 - smooth(ramp(t, POLE_UP + 12, POLE_UP + 46));
            prop(out, "pole", POLE, 90, 0, 80 * (t < CAVE ? down * down : down), 1.5);
        }
    }

    /** The props at a time (added to {@link Rope#props}): the room's furniture, and what each gag needs. */
    public static void props(float t, List<Prop> out) {
        if (!on(t)) return;
        // (while he reads: let down to his mouth, the stand off to one side and its boom in from there: the card is before his chest, and neither goes through the other)
        if (t >= cut(ANN_ONE - 6) && t < cut(DIM + 2)) {
            boolean both = t >= cut(CARD4 + 21) && t < cut(ANN_NIGHT - 4);                          // out of the way of his arms while both of them have the card
            prop(out, "mic", new Vec3(both ? 12.66 : 12.88, Y + 2, both ? 602.06 : 602.0), -114, 0, 0, both ? 0.8 : 0.76);
        }
        else prop(out, "mic", MIC, 180, 0, 0, 1);
        // his own, for the introductions
        if (t >= DIM + 2 && t < SONG) prop(out, "mic", HIS_MIC, 160, 0, 0, 1);
        Band.props(t, out);
        Show.props(t, out);
        prop(out, "table_long", TWILIGHT, 0, 0, 0, 1);
        prop(out, "booth", BOOTH, 0, 0, 0, 1.4);
        // (out of the conga's way)
        if (t < cut(RIDE4) || t >= cut(CHORUS3)) prop(out, "bowl", BOWL, 0, 0, 0, 1);
        prop(out, "buffet", BUFFET_AT, 0, 0, 0, 1);
        prop(out, "bandonly", DOOR_BAND.add(0, 4.35, -0.08), 180, 0, 0, 0.9);
        // (the slime's as well: it sat on nothing)
        for (Vec3 s : new Vec3[]{GIRL1, GIRL2, new Vec3(STOOL.x, Y, STOOL.z), f(19.2, 572.1)}) prop(out, "stool", new Vec3(s.x, Y, s.z + 0.1), 0, 0, 0, 1);
        // the support group: the table, one small candle, a chair for the Enforcer once he has pulled it up; the Wither's drink
        prop(out, "table_long", GROUP_AT, 0, 0, 0, TABLE_K);
        prop(out, "groupcandle", GROUP_AT.add(0.1, TABLE_UP, 0.1), 0, 0, 0, 1);
        prop(out, "tankard", GROUP_AT.add(-0.6, TABLE_UP, -0.15), 30, 0, 0, 1.2);
        double chair = smooth(ramp(t, YEAH2 - 2, YEAH2 + 24));
        prop(out, "chair", f(10.2, 577.0).lerp(CHAIR, chair), 0, 0, 0, 1.15);
        // Helvar's table, his chair and the empty one; the drink he pushes over; his ledger, his glass; and what is left of it all
        Rigs.table(Rigs.bout(), t, BIG_K, out);
        if (t >= WRESTLE4 - 2 && t < BOWL4) out.add(Rigs.stool(Rigs.bout(), t));
        if (t < BOWL4) {
            prop(out, "chair", HELVAR_SEAT.add(0, 0, -0.1), 0, 0, 0, 1.75);
            // (in under the table; pulled out for him; and up to it again with him on it)
            double x = Mth.lerp(smooth(ramp(t, TAKESEAT + 18, TAKESEAT + 27)), -0.25, 0.75) - 0.65 * smooth(ramp(t, TAKESEAT + 44, TAKESEAT + 56));
            if (t < WRESTLE4 - 2) prop(out, "chair", ORION_SEAT.add(x, 0, 0), -90, 0, 0, 1.25);
        }
        double over = smooth(ramp(t, SLIDE, SLIDE + 14));
        if (t < cut(GUARD4 - 4)) {
            // pushed over to him; in his hand from when it is round it; put down empty
            Vec3 slid = new Vec3(Mth.lerp(over, 4.1, 5.45), Y + BIG_UP, Mth.lerp(over, 573.75, 573.85));
            double held = smooth(ramp(t, SLIDE + 24, SLIDE + 32)) * (1 - smooth(ramp(t, SLIDE + 76, SLIDE + 82))), tip = OfrendaBlocking.Cam01.window(t, SLIDE + 40, SLIDE + 48, SLIDE + 64, SLIDE + 72);
            prop(out, "tankard", held > 0 ? slid.lerp(Rigs.hand("orion", t, true).add(-0.05, -0.2, 0), held) : slid, 200 - 110 * held, 62 * tip, 0, 1.3);
        }
        if (t >= cut(GUARD4 - 4) && t < cut(WRESTLE4 - 2)) prop(out, "tankard", new Vec3(3.95, Y + BIG_UP, 574.4), 200, 0, 0, 1.3);
        coats(t, out);
        guarded(t, out);
        cake(t, out);
        // the machines' table, and what is on it
        if (t < cut(GUARD4 - 3)) {
            prop(out, "table", MACHINES, 0, 0, 0, BIG_K * 0.8);
            for (double[] c : new double[][]{{-0.55, 0.1}, {0.6, 0.15}}) prop(out, "tankard", MACHINES.add(c[0], BIG_UP * 0.8, c[1]), 60 * c[0], 0, 0, 1.2);
        }
        // the stool the Enforcer moves along on
        if (t < cut(GUARD4)) prop(out, "stool", scooted(t).add(0, 0, 0.1), 0, 0, 0, 1);
        // the slime's drink, on the bar
        double sip = OfrendaBlocking.Cam01.window(t, SLIME_SIP + 2, SLIME_SIP + 8, SLIME_SIP + 16, SLIME_SIP + 22);
        if (t >= SLIME_IN - 4) prop(out, "glass", new Vec3(19.2, Y + 1 + 0.35 * sip, 570.9 + 0.5 * sip), 0, -40 * sip, 0, 1);
        // the straw, to the glass
        if (t >= cut(EYE4 - 2) && t < cut(CHORUS1)) {
            // out through the open pane, and into his mouth (both ends in one picture)
            double fed = smooth(ramp(t, SIP4 + 20, SIP4 + 28));
            prop(out, "keg", KEG_AT, 0, 0, 0, KEG_K);
            prop(out, "straw_big", KEG_AT.add(0, 0.5, 0), 180, Mth.lerp(fed, 4, 28), 0, STRAW_K);
        }
        if (t >= cut(STRAWS) && t < cut(PAID4)) {
            prop(out, "keg", KEG_AT, 0, 0, 0, KEG_K);
            prop(out, "straw_big", KEG_AT.add(0.2, 0.5, 0), 166, Mth.lerp(smooth(ramp(t, STRAWS + 12, STRAWS + 20)), 8, 28), 0, STRAW_K);
            prop(out, "straw_big", KEG_AT.add(-0.2, 0.5, 0), 203, Mth.lerp(smooth(ramp(t, STRAWS + 16, STRAWS + 24)), 8, 28), 0, STRAW_K);
        }
        // the buffet
        prop(out, "salad", BUFFET_AT.add(0.05, 17.0 / 16, 1.7), 0, 0, 0, 1);
        prop(out, "roast", BUFFET_AT.add(0, 17.0 / 16, -2.1), 20, 0, 0, 0.9);
        // Sirok's dinner: all of it; in one; and all of it again
        if (t < CHICKEN4 + 26 || t >= HOLA) for (int i = 0; i < DINNER.length; i++) {
            // (its mouth is down on the table from CHICKEN4 + 18: up into it, one after the other)
            double in = t >= HOLA ? 0 : ramp(t, CHICKEN4 + 18 + i, CHICKEN4 + 23 + i);
            if (in < 1) prop(out, DINNER[i], TWILIGHT.add(-1.5 + i, 18.5 / 16, 0.12 * (i % 2)).lerp(new Vec3(-3.75, Y + 2.3, 584.8), in * in), 40 * i + 90 * in, 40 * in, 0, (i == 1 ? 1.15 : 0.85) * (1 - 0.45 * in));
        }
        else {
            prop(out, "bigplate_empty", TWILIGHT.add(0, 18.5 / 16, 0), 0, 0, 0, 1);
            for (int i = 0; i < 7; i++) {
                double u = ramp(t, HURL4 + 10 + 2.2F * i, HURL4 + 24 + 2.2F * i);
                if (u <= 0 || u >= 1) continue;
                Vec3 from = new Vec3(-3.75, Y + 4.2, 585.8), to = TWILIGHT.add(-0.9 + 0.3 * i, 18.5 / 16, 0.1 * (i % 3) - 0.1);
                prop(out, DINNER[i % DINNER.length], from.lerp(to, u).add(0, 1.2 * u * (1 - u), 0), 200 * u + 50 * i, 260 * u, 0, 0.7);
            }
            double heap = smooth(ramp(t, HURL4 + 22, HURL4 + 40));
            if (heap > 0) prop(out, "splat", TWILIGHT.add(0, 18.5 / 16, 0.05), 0, 0, 0, 0.3 + 1.0 * heap);
        }
        // the sweat on five small ones
        if (t >= TRIO + 30 && t < NETHERITE - 4) for (int i = 0; i < SCARED.length; i++) for (int k = 0; k < 2; k++) {
            double u = ((t - TRIO - 30) / 17.0 + i * 0.31 + k * 0.5) % 1;
            prop(out, "sweat", scared(i).add((k == 0 ? -0.3 : 0.3) * (1 + 0.5 * u), SCARED_UP[i] + 0.25 - 0.55 * u * u, 0.18), 0, 0, 0, 0.9 * Math.min(1, 6 * u) * Math.min(1, 5 * (1 - u)));
        }
        // the two chairs by the wall
        for (double x : new double[]{-2.9, -1.9}) prop(out, "chair", f(x, 568.0), 0, 0, 0, 1);
        // a small light, held up
        if (t >= TORCH - 2) prop(out, "groupcandle", Bosses.hand("dweller", t), 0, 0, 0, 1.5);
        // the bar: the two drinks, his lit by Ignis's fire, lifted, clinked, pushed along to Ignis
        if (t >= DRINKS - 14 && t < OUT4) {
            prop(out, t >= SOULFIRE ? "glass_blue" : "glass", glass(t), 0, 0, 0, 1);
            prop(out, t >= LIFT ? "glass_blue" : "glass", ignisGlass(t), 0, 0, 0, 1);
        }
    }

    /** The coat check: a pumpkin, up from under the counter and over; and on. The mirror. (What he hands in is his own sword: client/MobParty's "handover".) */
    private static void coats(float t, List<Prop> out) {
        if (t < cut(COAT - 4) || t >= cut(SEAT)) return;
        prop(out, "coats", COATS, 0, 0, 0, 1);
        boolean mirror = t >= MIRROR4;
        double u = t - COAT - 92, v = t - HANDED - 2, m = t - MIRROR4;
        double[] n = mirror ? NeckAt.at("mirror", (float) m) : v >= 0 ? NeckAt.at("puton", (float) v) : NeckAt.at("handover", (float) u + 92);
        Vec3 on = mirror ? PLEASED : COAT_BY, under = COATS.add(0, 0.7, -0.35), wood = COATS.add(0, 1.19, 0.05), held = ofKnight(on, mirror ? -90 : 180, n[7], n[8], n[9]);
        if (u >= 40) {
            // up onto the counter, its face to him; between his fists; over and on, so the wrong way round; and round. After that it is his head: on his neck wherever that goes, and quicker than the rest of him
            double worn = mirror ? 1 : smooth((v - 12) / 3), round = mirror ? 1 : smooth((v - 21) / 5) + 0.09 * OfrendaBlocking.Cam01.window((float) v, 23, 26, 26, 30);
            double a = smooth((m - 2) / 8) - 2 * smooth((m - 20) / 9) + smooth((m - 38) / 6), nod = 9 * OfrendaBlocking.Cam01.window(t, MIRROR4 + 50, MIRROR4 + 54, MIRROR4 + 64, MIRROR4 + 72) * Math.sin((m - 50) * 0.6);
            Vec3 at = under.lerp(wood, smooth((u - 40) / 8)).lerp(held.add(0, -0.475, 0), smooth((u - 51) / 3)).lerp(ofKnight(on, mirror ? -90 : 180, n[0], n[1] - NECK_IN, n[2]), worn);
            org.joml.Vector3f e = new org.joml.Quaternionf().rotationY((float) Math.toRadians(mirror ? 90 : -180)).mul(new org.joml.Quaternionf().slerp(new org.joml.Quaternionf((float) n[3], (float) n[4], (float) n[5], (float) n[6]).normalize(), (float) worn))
                    .rotateY((float) Math.toRadians(180 * round + (mirror ? 12 * a : 0))).rotateX((float) Math.toRadians(mirror ? -nod : 0)).getEulerAnglesYXZ(new org.joml.Vector3f());
            prop(out, "block:minecraft:carved_pumpkin", at, Math.toDegrees(e.y), Math.toDegrees(e.x), Math.toDegrees(e.z), 0.95);
        }
        if (mirror) prop(out, "mirrorframe", MIRROR_AT, -90, 0, 0, 1);
    }

    /** How far a pumpkin goes down over his neck (the model's blocks). */
    private static final double NECK_IN = 0.26, KNIGHT_K = fit("legendary_monsters:beheaded_knight", 3.0);

    /** A place on the headless knight (NeckAt: his model's blocks, facing +z), standing there, turned that way. */
    private static Vec3 ofKnight(Vec3 at, float yaw, double x, double y, double z) {
        double a = Math.toRadians(yaw), s = Math.sin(a), c = Math.cos(a);
        return at.add(KNIGHT_K * (x * c - z * s), KNIGHT_K * y, KNIGHT_K * (x * s + z * c));
    }

    /** Maledictus, everywhere he goes in it, always side on to the lens and to its left: up to the bar; at somebody's dinner; dancing; at the bar again. */
    public static final Vec3 AT_BAR = f(24.8, 573.75), AT_DINNER = f(15.2, 587.5), AT_DANCE = f(12.6, 585.0), HIS_DRINK = f(24.8, 572.55);

    /** A step behind a prisoner turned that way, to his right, so that what comes down over his shoulder comes down in front of him. */
    private static Vec3 behind(Vec3 at, float yaw, double by) { double a = Math.toRadians(yaw), s = Math.sin(a), c = Math.cos(a); return at.add(s * by - c * 0.45, 0, -c * by - s * 0.45); }

    /** Up to the bar, the one; and the other, at the same pace, stopping when he stops. */
    public static Vec3 walked(float t) { return AT_BAR.add(0, 0, 0.08 * Mth.clamp(GUARD4 + 28 - t, 0, 32)); }

    private static Act prisoner(float t, Act else_) { return t >= cut(GUARD4 - 2) && t < GUARD4 + 28 ? new Act(walked(t), 180F, 0F, 0F, true, "stroll", GUARD4 - 2, 0.12F, 0F, 0F, 1F, 0F) : else_; }

    private static Act warder(float t, Act else_) {
        if (t < cut(GUARD4 - 2) || t >= cut(PUNCH4 - 2)) return else_;
        double up = smooth(ramp(t, GUARD4 + 28, GUARD4 + 36));
        Vec3 at = behind(walked(t), 180F, Mth.lerp(up, 2.7, 2.0));
        float yaw = 180F - 14F * (float) up;
        return t < GUARD4 + 34 ? new Act(at, yaw, 0F, 0F, true, "march", GUARD4 - 2, 0.12F, 0F, 0F, 1F, 0F) : Act.still(at, yaw, true).doing("chop", AXE1 - 12);
    }

    /** What Maledictus does not get: a drink, a dinner; and his own, at last. */
    private static void guarded(float t, List<Prop> out) {
        if (t >= cut(GUARD4 - 4) && t < cut(PUNCH4)) prop(out, "glass_blue", new Vec3(24.8, Y + 1 + hop(t, AXE1), 570.8), 0, 0, 0, 1.5);
        if (t >= cut(PUNCH4 - 4) && t < cut(FLOOR4)) { prop(out, "table", f(17.95, 587.5), 0, 0, 0, 1.2); prop(out, "roast", f(17.95, 587.5).add(0, 0.9 + hop(t, AXE2), 0), 90, 0, 0, 1.25); }
        if (t >= cut(ATBAR4 - 2) && t < cut(DAP)) { prop(out, "glass_blue", new Vec3(24.8, Y + 1 + hop(t, AXE4), 571.2), 0, 0, 0, 1.5); prop(out, "tankard", new Vec3(25.7, Y + 1 + hop(t, AXE4), 571.1), 20, 0, 0, 1.3); prop(out, "stool", f(24.8, 569.3), 0, 0, 0, 1); }
    }

    /** Off the table for a moment, when something very heavy comes down next to it. */
    private static double hop(float t, float when) { double u = (t - when) / 7; return u <= 0 || u >= 1 ? 0 : 0.5 * u * (1 - u); }

    /** The cake: whole; and, a moment after it has been cut, not. */
    private static void cake(float t, List<Prop> out) {
        if (t < cut(CAKE4 - 4) || t >= cut(MICCALL)) return;
        prop(out, "table", CAKE_AT, 0, 0, 0, CAKE_UP / 0.75);
        Vec3 top = CAKE_AT.add(0, CAKE_UP, 0);
        if (t < FALLS4) { prop(out, "cake", top, 0, 0, 0, CAKE_K); return; }
        for (int i = 0; i < 8; i++) {
            // from the middle out: each leans on the next one, and lies down
            double side = i - 3.5, late = Math.abs(side) * 2.2, u = Mth.clamp((t - FALLS4 - 10 + late) / 9, 0, 1), k = u * u, w = 3.75 / 16 * CAKE_K;
            double open = smooth(ramp(t, FALLS4, FALLS4 + 12));
            if (i == 6 && t >= SERVE4 + 6) continue;
            prop(out, Math.abs(side) < 2 ? "cake_slice_top" : "cake_slice", top.add(side * w * (1 + 0.42 * open) , 0.06 + 0.05 * k, 0), 0, 0, -Math.signum(side) * (3 * open + (8 + 3.2 * Math.abs(side)) * k), CAKE_K);
        }
        if (t >= SERVE4 + 4) {
            double give = smooth(ramp(t, SERVE4 + 26, SERVE4 + 36)), take = smooth(ramp(t, SERVE4 + 4, SERVE4 + 16));
            prop(out, "cake_plate", top.add(0.9, 0.3, 0).lerp(new Vec3(16.0, Y + 1.35, 576.0), take).lerp(new Vec3(16.55, Y + 0.92, 576.35), give), 60, 0, 0, 1.0);
        }
    }

    /** Sirok's dinner, along his table. */
    private static final String[] DINNER = {"salad", "roast", "roast", "salad"};
    /** The drink for those who do not fit through the door: on the floor behind the bar, under the window. */
    static final Vec3 KEG_AT = f(25.6, 568.5);
    static final double KEG_K = 1.2, STRAW_K = 0.95;
    /** When he opens his mouth for it at the window (MobParty's "sip": open by 14, shut on it by 30, and gulps from 32: GULP). */
    private static final int SIP4 = GULP - 32;
    /** The two mutant skeletons, and where their hands meet; the mutant creeper; the ribs. */
    static final double DAP_APART = 4.4;
    static final Vec3 DAP_AT = f(14.6, 577.6), CLASP_AT = f(14.6, 577.6).add(0, 2.5, 0), CREEPER_AT = f(14.6, 577.0);
    /** Who looks up at Zero: where, how tall. */
    private static final String[] SCARED = {"twilightforest:swarm_spider", "twilightforest:kobold", "minecraft:spider", "twilightforest:redcap", "twilightforest:skeleton_druid"};
    private static final double[] SCARED_UP = {0.6, 1.1, 0.7, 1.35, 1.1};
    private static Vec3 scared(int i) { return f(7.5 + 0.98 * i, 598.35 + (i % 2 == 1 ? 0.3 : 0)); }
    /** The laser in the Harbinger's face, when he raises the wrong thing. */
    static final Vec3 LASER_EYE = f(13.5, 593.7).add(0, 2.45, 0);

    /** The Enforcer's stool, next to the slime's: along the bar a little, and a little more. */
    private static Vec3 scooted(float t) { return f(20.75 + 0.95 * smooth(ramp(t, SCOOT, SCOOT + 9)) + 0.95 * smooth(ramp(t, SCOOT2, SCOOT2 + 9)), 571.75); }

    private static final Vec3 CHAIR = f(6.0, 578.5), CHARIOT_AT = f(15.2, 584.6), PAIMON_AT = f(18.6, 585.6), HYDRA_AT = f(14.6, 576.4), HYDRA_HOME = f(5.2, 592.4);

    /** The power pole outside, behind where Tremorzilla dances. */
    static final Vec3 POLE = f(27.5, 536.5);

    /** A point on somebody: {@code r} to their right, {@code up}, {@code ahead}. */
    private static Vec3 local(Act a, double r, double up, double ahead) {
        double y = Math.toRadians(a.yaw()), fx = -Math.sin(y), fz = Math.cos(y);
        return a.at().add(fx * ahead - fz * r, up, fz * ahead + fx * r);
    }

    private static Vec3 back(Act a, double behind, double up) { return local(a, 0, up, -behind); }

    // ------------------------------------------------------------------ him

    private static final Path PATH;
    private static final Vec3 LOVE_MARK = g(13.6, 569.8), FAN_MARK4 = g(9.6, 571.6), FAN_AT = f(9.6, 574.4);
    /** At the mic; aside for the introductions; back to back with blindhustler; at the edge of the stage over the ones from the start; on the dance floor; in the corner of the picture. */
    private static final Vec3 AT_MIC = stage(13.5, 603.1), ASIDE = stage(26.0, 601.6), FLOOR = g(11.4, 585.2), HOST = stage(13.55, 603.4).add(0, 1.6, 0);
    /** His way through the room on the floor (the crowd keeps off it). */
    private static final Vec3[] SLIMES_WAY = {f(13.6, 562.9), f(13.6, 567.4), f(15.0, 570.4), f(19.0, 573.2)};
    private static final Vec3[] HIS_WAY = {g(13.6, 566.5), LOVE_MARK, g(15.4, 570.2), FAN_MARK4};

    private static Vec3 stage(double x, double z) { return new Vec3(x, Y + 2 + HOV, z); }

    /** Moved on to {@code at} by {@code t}, turned the short way round to {@code yaw}. */
    private static Path go(Path p, float t, Vec3 at, float yaw, Ease e) { return p.move(t, at, p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), e); }

    private static Path turn(Path p, float yaw, float ticks) { return p.turnTo(p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), ticks); }

    private static float yaw(Vec3 from, Vec3 to) { return OfrendaBlocking.yawTo(from, to); }

    /** Somewhere else from {@code t} on: only ever across a cut. */
    private static Path put(Path p, float t, Vec3 at, float yaw) { return p.hold(t - 0.5F).move(t - 0.01F, at, yaw, Ease.LINEAR); }

    static {
        // both doors, and in, arms out
        Path p = Path.at(SHUT, Rope.READY_MARK, 0F).hold(ROOM - 8).move(ROOM - 1, Rope.READY_MARK.add(0, 0, -1.1), 0F, Ease.INOUT);
        p = put(p, ROOM, new Vec3(13.6, Y + HOV, 563.6), 0F).hold(ROOM + 1);
        p = go(p, ROOM + 13, LOVE_MARK, 0F, Ease.OUT);
        // round, after who has just run through him
        p = go(p.hold(MAESTRO + 60), MAESTRO + 80, g(13.3, 571.8), 180F, Ease.OUT);
        p = go(p.hold(MAESTRO + 98), MAESTRO + 116, g(13.3, 570.9), 180F, Ease.INOUT);
        p = put(p, WISPS, LOVE_MARK, 0F);
        // off among them, while the Wisps look
        p = put(p, THEYALL - 4, g(24.0, 580.5), -60F);
        // and the one nobody knows
        p = put(p, SUN - 2, g(15.4, 570.2), -100F);
        p = go(p, GREET3 - 4, FAN_MARK4, 0F, Ease.INOUT);
        // the slime's scene and the machines' are theirs; then the trumpeter calls
        p = put(p, SLIME - 2, g(1.5, 571.0), 0F);
        p = put(p, MICCALL - 6, FAN_MARK4, 0F);
        p = turn(p.hold(MICCALL + 8), -2F, 8);
        // up over everyone's heads, a turn in the air, down at the mic, and round to face them all
        p = go(p.hold(WIDE4), WIDE4 + 20, g(9.8, 573.0).add(0, 4.2, 0), 0F, Ease.IN);
        p = go(p, WIDE4 + 52, g(13.2, 594.0).add(0, 6.4, 0), 90F, Ease.LINEAR);
        p = go(p, WIDE4 + 76, AT_MIC, 145F, Ease.OUT);
        p = turn(p, 180F, 7);
        // (he stays at the microphone with the card, 2026-12-22, the user: "its not centered on him ... He also doesnt even speak into the microphone")
        // out of the light: theirs now
        p = go(p.hold(DIM + 2), DIM + 26, ASIDE, 150F, Ease.INOUT);
        // the five at the doors: round to them
        p = turn(p.hold(GETUP - 20), 140F, 12);
        p = turn(p.hold(UP4 + 30), 160F, 12);
        // his stool: the girls (to his right, east), after them, slumped at the bar, to Ignis (left, west)
        p = put(p, HOLA - 22, STOOL, 180F);
        p = turn(p.hold(HOLA - 6), -135F, 10);
        p = turn(p.hold(TAKEN + 8), -80F, 14);
        p = turn(p.hold(SLUMP - 4), 180F, 10);
        p = turn(p.hold(CLAP + 4), 135F, 10);
        p = turn(p.hold(DRINKS - 4), 180F, 8);
        p = turn(p.hold(CHANGED - 4), 150F, 10);
        p = turn(p.hold(NOTABLE - 16), 180F, 12);
        p = turn(p.hold(NOTABLE + 20), 145F, 12);
        // the solo, on a guitar that is not there: down among them, in front of the stage (2026-12-22, the user: "just keep him off the stage")
        p = put(p, AIR4, g(16.5, 591.0), 0F);
        // the front of the conga line
        p = put(p, RIDE4, led(RIDE4), 90F);
        for (float k = RIDE4 + 4; k < CHORUS3; k += 4) p = p.move(k, led(k), 90F, Ease.LINEAR);
        // on the floor at the end: a tap on the shoulder, and he dances
        p = put(p, TAP, FLOOR, 180F);
        p = turn(p.hold(TAP + 6), -90F, 8);
        // the picture
        p = put(p, LENS, stage(17.6, 604.6).add(0, 2.6, 0), 180F);
        PATH = go(p.hold(LENS + 4), LENS + 26, HOST, 180F, Ease.OUT);
    }

    public static Vec3 ghostAt(float t) { return PATH.at(t).add(0, 0.05 * Math.sin(t * 0.11), 0); }

    public static float ghostYaw(float t) { return PATH.yaw(t); }

    /** Not in the song but at the bar, in the solo, with the ones from the start, and on the floor for the end of it. */
    public static boolean ghostShown(float t) { return t < SLIME - 2 || t >= MICCALL - 6 && t < SONG || t >= HOLA - 22 && t < cut(HOLDIN - 2) || t >= AIR4 && t < ARM4 || t >= RIDE4 && t < CHORUS3 || t >= TAP - 40 && !(t >= HORNS6 && t < STRAWS); }

    // ------------------------------------------------------------------ the cast

    private static final List<Who> CAST = new ArrayList<>();

    /** How far down each has to go for his hips to be on the seat (their "sit" clips bend at the hip). */

    private static Who who(String name) {
        for (Who w : CAST) if (w.name().equals(name)) return w;
        throw new IllegalArgumentException(name);
    }

    /** The scale that makes a mob stand this tall as the game draws it (the bosses come to the party at about three blocks). */
    private static float fit(String id, double height) {
        double[] b = MobSizes.DRAWN.get(id);
        return b == null ? 1F : (float) (height / b[2]);
    }

    /** One of the cast, its body as the game draws it (MobSizes, from the captures) when it was captured: the hitbox otherwise. */
    private static void add(String name, String id, String fallback, float scale, double hx, double hz, double h, Function<Float, Act> at) {
        double[] b = Bosses.rig(name) && !name.equals("ignis") ? new double[]{hx / scale, hz / scale, h / scale} : MobSizes.of(id, hx, hz, h);        // posed by us: not in its fighting crouch
        CAST.add(new Who(name, id, fallback, scale, b[0], b[1], b[2], 0, t -> { Act p = pictured(name, t); return p != null ? p : at.apply(t); }));
    }

    /** A Papon (the mourners' rig): hat (0 none, 1 sombrero, 2 cap, 3 the lady Papons' skirt and marigolds) and size (percent). */
    private static void papon(String name, int hat, int size, Function<Float, Act> at) {
        double s = size / 100.0;
        CAST.add(new Who(name, "papon:finale_mourner", "", 1F, 0.62 * s, 0.5 * s, (hat == 1 || hat == 2 ? 1.875 : 1.5) * s, hat * 1000 + size, t -> { Act p = pictured(name, t); return p != null ? p.doing("m_pity", LENS) : at.apply(t); }));
    }

    /** Shots nobody else walks into: a take, the floor it needs to itself (x0, z0, x1, z1), who may be on it. (2026-12-23, the user: "a huge gap with no mobs even though the venue is
     *  packed") Of that floor only what the gag uses is emptied: round whoever is in it, wherever they go while the take lasts, and between them and the lens ({@link #needed}). */
    private record Clear(String take, double x0, double z0, double x1, double z1, java.util.Set<String> keep) {}

    private static final java.util.Map<String, Clear> CLEAR = new java.util.HashMap<>();

    private static void clear(String takes, double x0, double z0, double x1, double z1, String... keep) { for (String k : takes.split(",")) CLEAR.put(k, new Clear(k, x0, z0, x1, z1, java.util.Set.of(keep))); }

    static {
        clear("coats,whatface4,nohead4,lost4,puton4", -4, 566, 6.5, 573.6, "beheaded", "coatkobold");
        clear("maestro,through4,jefe4,jefe5", 7, 566, 21, 578, "maestro");
        clear("mirror4", 0.9, 567, 9, 573.4, "beheaded", "coatkobold");
        clear("guard1,atbar", 19.7, 567, 29.5, 580, "maledictus", "aptrgangr", "sneak");
        clear("guard2", 9.5, 580, 21.5, 591.5, "maledictus", "aptrgangr");
        clear("guard3", 5.5, 581.5, 19.4, 594, "maledictus", "aptrgangr", "partner0", "partner1");
        clear("prison,unpaid", 7.5, 581.5, 19.4, 594, "maledictus", "aptrgangr");
        clear("loom,faceoff,dap", 8, 570, 21.2, 583.4, "dapper0", "dapper1");
        clear("robot,puzzled", 3, 578.4, 34, 596, "monstrosity", "annihilator", "harbinger", "warden", "fan0", "fan1", "fan2", "fan3", "fan4", "fan5");
        clear("holdin,disgust", 8, 573.6, 21, 585.5, "mcreeper", "near0", "near1", "near2", "near3", "near4", "near5", "near6", "near7", "near8", "near9", "near10");
        clear("missing", 6, 574.6, 23, 586, "dapper0", "wolf", "arm");
        clear("chase", 0, 583.6, 36, 596.4, "dapper0", "wolf", "arm");
        clear("throw", -4, 582, 36, 597, "dapper0", "wolf", "arm", "troll");
        clear("airguitar", 13.6, 588.6, 19.4, 597.5);
        clear("troll,strike,again", 2, 580.4, 26, 590.6, "troll", "bowlder", "bowlhead", "pin0", "pin1", "pin2", "pin3", "pin4", "pin5", "pin6", "pin7", "pin8", "pin9");
        clear("sirok", -12, 573.5, 8, 595.5, "sirok", "sirokyeti");
        clear("wrongone,smile", 12, 586, 15.2, 595, "harbinger");
        clear("paid", 28.2, 566.4, 34.4, 576, "helvar", "barkobold");
        clear("hi", -6, 566, 3.5, 574, "gerbin", "makima", "makimapillow");
        clear("conga,conga2", -4, 582, 40, 597, "congakobold", "congagoblin", "congamino", "congayeti", "golem");
        clear("reason,again4,notme,crazy,theirs", 8, 600.5, 20, 608);
        clear("getup", 20.8, 595.4, 25.2, 600);
        clear("cake,slices,serve", 9.2, 570, 20.3, 584.8, "knight", "guest0", "guest1", "guest2", "guest3", "guest4", "guest5");
    }

    static boolean cleared(String name, Vec3 at, float t) {
        if (at.y < Y - 4 || t < SHUT || t >= LENS) return false;
        Clear c = CLEAR.get(com.groid.papon.finale.client.OfrendaCamera.name(t));
        return c != null && !name.startsWith("sky") && !name.startsWith("rider") && at.x > c.x0 && at.x < c.x1 && at.z > c.z0 && at.z < c.z1 && !c.keep.contains(name) && need(c, t).who.computeIfAbsent(name, k -> needed(need(c, t), k));
    }

    /** What a take of {@link #CLEAR} uses, worked out once (client/Ahead: before it is on). */
    private record Need(List<Vec3[]> lines, Vec3 span, List<Spot> used, java.util.Map<String, Boolean> who) {}

    private static final java.util.Map<String, Need> NEEDS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Who> BY_NAME = new java.util.concurrent.ConcurrentHashMap<>();

    private static Need need(Clear c, float t) {
        Need n = NEEDS.get(c.take);
        if (n != null) return n;
        List<Vec3[]> lines = com.groid.papon.finale.client.OfrendaCamera.lines(com.groid.papon.finale.client.OfrendaCamera.index(t));
        Vec3 span = lines.get(lines.size() - 1)[0];
        NEEDS.put(c.take, n = new Need(lines, span, used(c, span), new java.util.concurrent.ConcurrentHashMap<>()));
        return n;
    }

    /** Whether somebody stands where a take's own people are at any time in it, or before one of them: all of it or none, nobody goes in the middle of a shot. */
    private static boolean needed(Need need, String name) {
        List<Vec3[]> lines = need.lines;
        Vec3 span = need.span;
        List<Spot> used = need.used;
        if (BY_NAME.isEmpty()) for (Who w : CAST) BY_NAME.put(w.name(), w);
        Who me = BY_NAME.get(name);
        if (me == null) return true;
        // (the crowd never move from where they stand)
        boolean still = name.startsWith("crowd");
        for (int s = still ? 8 : 0; s <= 8; s++) {
            float u = (float) (span.x + (span.y - span.x) * s / 8.0);
            Act a = me.at().apply(u);
            if (!a.shown() && !still) continue;
            double k = me.scale() * a.size(), r = Math.max(me.hx(), me.hz()) * k, top = a.at().y + me.h() * k;
            double[] off = MobSizes.offset(me.id(), a.yaw(), k);
            Vec3 p = a.at().add(off[0], 0, off[1]);
            for (Spot q : used) if (Math.hypot(q.at.x - p.x, q.at.z - p.z) < r + q.r + 0.7) return true;
            for (int n = 0; n < lines.size() - 1; n++) {
                Vec3 e = lines.get(n)[0];
                if (before(e, lines.get(n)[1], p, r, top, 0.5)) return true;
                for (Spot q : used) if (before(e, q.at.add(0, 1.0, 0), p, r, top, 0.5 + 0.5 * q.r)) return true;
            }
        }
        return false;
    }

    /** Where a take's own people are while it lasts: those it is kept for, him, the four. */
    private static List<Spot> used(Clear c, Vec3 span) {
        List<Spot> out = new ArrayList<>();
        for (int s = 0; s <= 16; s++) {
            float u = (float) (span.x + (span.y - span.x) * s / 16.0);
            for (Who w : CAST) {
                if (!c.keep.contains(w.name()) && !w.name().startsWith("sky")) continue;     // (and the Skyvern, wherever it flies)
                Act a = w.at().apply(u);
                if (!a.shown() || a.at().x < c.x0 - 2 || a.at().x > c.x1 + 2 || a.at().z < c.z0 - 2 || a.at().z > c.z1 + 2) continue;
                double[] off = MobSizes.offset(w.id(), a.yaw(), w.scale() * a.size());
                out.add(new Spot(a.at().add(off[0], 0, off[1]), Math.max(w.hx(), w.hz()) * w.scale() * a.size()));
            }
            OfrendaBlocking.Pose g = OfrendaBlocking.ghost(u);
            if (g.shown() && g.at().y < Y + 1.6) out.add(new Spot(g.at(), 1.0));
            for (Ghosts.G h : Ghosts.G.values()) if (Ghosts.shown(h, u) && Ghosts.feet(h, u).y < Y + 1.5) out.add(new Spot(Ghosts.feet(h, u), 0.55));
        }
        // those who stand still, once
        List<Spot> once = new ArrayList<>();
        for (Spot q : out) if (once.stream().noneMatch(o -> o.r == q.r && o.at.distanceToSqr(q.at) < 0.01)) once.add(q);
        return once;
    }

    /** Whether somebody that wide, up to {@code top}, stands at the lens {@code e}, or hides {@code m} from it (its legs may be covered). */
    private static boolean before(Vec3 e, Vec3 m, Vec3 p, double r, double top, double wide) {
        if (Math.hypot(e.x - p.x, e.z - p.z) < r + 1.3 && e.y < top + 1.2) return true;
        double dx = m.x - e.x, dz = m.z - e.z, l = dx * dx + dz * dz, u = l < 1e-6 ? 0 : Mth.clamp(((p.x - e.x) * dx + (p.z - e.z) * dz) / l, 0, 1);
        return u < 0.97 && Math.hypot(p.x - e.x - u * dx, p.z - e.z - u * dz) < r + wide * u + 0.1 && e.y + (m.y - e.y) * u - 0.3 * u < top;
    }

    /** One of those at the cake: waiting for it; well back; clapping; and one of them is served. */
    private static Act i5(float t, Vec3 q, float to, boolean first) {
        if (first && t >= cut(SERVE4)) return by(t, new S(SERVE4 - 1, f(16.9, 576.5), 120, "stand"), new S(SERVE4 + 24, f(16.9, 576.5), 120, "plate"), new S(MICCALL - 6));
        Vec3 off = q.subtract(CUTS_AT).multiply(1, 0, 1).normalize().scale(1.1 * smooth(ramp(t, SWORD4 + 14, SWORD4 + 44)));
        Act a = by(t, new S(SHUT), new S(CAKE4 - 2, q, to, ""), new S(SWORD4 + 12, q, to, "backoff"), new S(FALLS4 + 20, q, to, "applause"), new S(MICCALL - 6));
        return a.shown() ? moved(a, q.add(off), a.yaw()) : a;
    }

    /** Puts every one of the room's cast into the scene (from Rope's own list: client/LineCast, the simulator and the animatic read it). */
    static void cast(List<Who> into) { into.addAll(CAST); }

    /** One of Act IV's cast, sized as the game draws it (MobSizes): the simulator puts its body where the model is. */
    public static boolean drawn(Who w) { return !Bosses.rig(w.name()) && CAST.contains(w); }

    /** Somebody from a time on: where, turned how, doing what ({@link com.groid.papon.finale.client MobActs}' names; "" its own idle), since when; gone ({@code at} null); its head on the room's focus. */
    private record S(float from, Vec3 at, float yaw, String anim, float since, boolean look) {
        S(float from, Vec3 at, double yaw, String anim) { this(from, at, (float) yaw, anim, from, false); }
        S(float from, Vec3 at, double yaw) { this(from, at, (float) yaw, "", from, true); }
        /** Not in the room. */
        S(float from) { this(from, null, 0F, "", from, false); }
        /** The same place, doing something else. */
        S(float from, S as, String anim) { this(from, as.at, as.yaw, anim, from, false); }
        S moved(float when) { return new S(when, at, yaw, anim, when, look); }
        /** There from its own time on, doing it from then. */
        S since(float when) { return new S(from, at, yaw, anim, when, look); }
    }

    /** Moved, come or gone from one to the next: across the nearest cut then. */
    private static boolean jump(S a, S b) { return (a.at == null) != (b.at == null) || a.at != null && a.at.distanceTo(b.at) > 0.5; }

    private static Act by(float t, S... s) {
        S now = s[0], was = null;
        float from = now.from;
        for (int i = 1; i < s.length; i++) {
            float f = jump(s[i - 1], s[i]) ? cut(s[i].from) : s[i].from;
            if (f <= t) { was = now; now = s[i]; from = f; }
        }
        if (now.at == null) return Act.still(f(13.5, 590), 0F, false);
        // the same place turned another way: over eight ticks
        double k = was == null || was.at == null || jump(was, now) ? 1 : smooth(ramp(t, from, from + 8));
        Act a = k >= 1 ? Act.still(now.at, now.yaw, on(t)) : Act.still(was.at.lerp(now.at, k), Mth.rotLerp((float) k, was.yaw, now.yaw), on(t));
        a = a.doing(now.anim, now.since);
        return now.look ? look(a, t, 6.5) : a;
    }

    /** One of them in the picture: where on the stage ({@code up} over it), how turned. */
    record Pic(double x, double up, double z, float yaw) {}

    /** The picture (2026-12-22, the user: "the cheesy 80s freeze frame"): the four in front ({@link Band}), the five from the start either side of them ({@link Ghosts}), him over the
     *  middle, the small ones at their feet, everybody else in rows by how tall they are. */
    static final java.util.Map<String, Pic> PICTURE = new java.util.HashMap<>();

    static {
        Object[][] p = {
                // (the back rows stand higher, as on steps: nobody sees their feet from the lens)
                // at their feet
                {"gerbin", 9.7, 0, 600.6, 172}, {"mimicube", 15.1, 0, 600.6, 184}, {"scared0", 15.05, 0.98, 600.6, 184}, {"kobold", 12.2, 0, 600.35, 176}, {"scared3", 13.4, 0, 600.3, 180}, {"scared4", 16.8, 0, 600.8, 180}, {"makima", 8.6, 0, 601.0, 170},
                // either side of the four (2026-12-22, the user: "make sure to include Azazel, cloud golem, ignis, possessed paladin, and the enforcer, and the twilight bosses"; "we don't want
                // the players that weren't there as the main focus": they are in the last row, Ghosts)
                {"ignis", 8.9, 0.1, 602.9, 172}, {"enforcer", 17.4, 0, 602.0, 186}, {"orion", 19.1, 0.1, 602.7, 190},
                {"golem", 9.4, 2.9, 607.4, 174}, {"minoshroom", 10.7, 1.3, 604.4, 176}, {"lich", 18.35, 1.3, 604.6, 183}, {"naga", 20.7, 0.5, 604.4, 184}, {"alphayeti", 20.9, 2.0, 606.6, 190}, {"queen", 6.7, 0.3, 602.6, 168}, {"helvar", 16.9, 1.25, 604.6, 180},
                {"hydra", 4.6, 1.4, 606.0, 170}, {"chariot", 18.0, 2.9, 607.7, 184}, {"urghast", 8.2, 4.9, 609.0, 175}, {"phantom", 15.6, 3.8, 609.2, 182},
                {"wither", 10.9, 4.2, 608.2, 178}, {"obliterator", 26.6, 2.0, 608.4, 196}, {"dweller", 11.4, 1.8, 609.6, 178}, {"dapper0", 21.3, 3.3, 608.4, 190}, {"dapper1", 8.9, 3.1, 605.5, 172},
                // and whoever still fits
                {"girl1", 21.1, 0, 601.6, 192}, {"girl2", 22.0, 0, 601.9, 194}, {"trumpeter", 5.4, 0, 602.4, 162}, {"trombone", 23.0, 0, 602.3, 196}, {"knight", 23.4, 0.8, 604.0, 196}, {"scylla", 3.2, 0.8, 603.4, 160}, {"maledictus", 0.0, 0.8, 605.4, 160},
                {"demonlord", 26.2, 1.7, 606.7, 196}, {"nameless", 25.0, 0.8, 604.6, 197}, {"annihilator", 26.9, 0.8, 604.6, 200}, {"immortal", 1.0, 0.8, 603.0, 158}, {"mutant", -2.2, 0.8, 603.0, 158}, {"paimon", 24.2, 1.7, 608.6, 192}};
        for (Object[] o : p) PICTURE.put((String) o[0], new Pic(((Number) o[1]).doubleValue(), ((Number) o[2]).doubleValue(), ((Number) o[3]).doubleValue(), ((Number) o[4]).floatValue()));
    }

    /** Everybody piles in for it: from outside and behind, each a moment after the last, and holds still. Null before, or if they are not in it. */
    private static Act pictured(String name, float t) {
        Pic p = PICTURE.get(name);
        if (p == null || t < LENS || !on(t)) return null;
        int h = (int) Math.min(9, Math.abs(p.x - 13.5) * 0.9);
        double u = smooth(ramp(t, LENS + 1 + h, LENS + 15 + h));
        Vec3 at = new Vec3(p.x + Math.signum(p.x - 13.5) * 2.4 * (1 - u), Y + 2 + p.up, p.z);
        return new Act(at, OfrendaBlocking.yawTo(at, LENS_EYE), 0F, 0F, true, u < 1 ? "walk" : "photo", u < 1 ? LENS : LENS + 15 + h, u > 0 && u < 1 ? 0.16F : 0F, 0F, 0F, 1F, 0F);
    }

    private static final java.util.Map<Float, Float> CUTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The cut nearest to a time (within fourteen ticks of it, else the time itself): whoever changes place does it there, never in the picture. */
    public static float cut(float t) { return t <= SHUT || t >= END ? t : CUTS.computeIfAbsent(t, q -> com.groid.papon.finale.client.OfrendaCamera.nearest(q, 14)); }

    /** A walk from {@code from}, at an even pace, arriving at {@code to}: over the schedule for as long as it lasts. */
    private static Act walks(float t, float from, float to, Vec3 a, Vec3 b, Act rest) {
        if (t < from || t >= to) return rest;
        float u = (t - from) / (to - from), yaw = OfrendaBlocking.yawTo(a, b);
        double v = a.distanceTo(b) / (to - from);
        return new Act(a.lerp(b, u), yaw, 0F, 0F, rest.shown() || on(t), "walk", from, (float) v, 0F, 0F, 1F, 0F);
    }

    /** Along a path, its legs going by how fast. */
    private static Act along(Path p, float t, boolean shown) {
        Vec3 at = p.at(t);
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(at, p.yaw(t), 0F, 0F, shown, walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** The hall's doors, from inside. */
    private static final Vec3 DOORS = f(13.6, 566.4).add(0, 1.2, 0);

    private static final java.util.Map<Integer, Vec3> SEEN = new java.util.concurrent.ConcurrentHashMap<>();

    /** What the room looks at: the mic stand on the stage, him when he is near; the stage from the introductions on. */
    private static Vec3 focus(Vec3 at, int t, double reach) {
        if (t >= BOOM + 6 && t < SLIME_IN + 8) return DOORS;
        if (t >= ROOM && t < WISPS || t >= WIDE4 + 60 && !(t >= BACK4 && t < UP4)) return MIC.add(0, 1.4, 0);
        // (six hundred of them ask, about the same few ticks)
        Vec3 him = SEEN.computeIfAbsent(t, k -> k >= BACK4 && k < UP4 ? Ghosts.mid(Ghosts.G.FAST, k) : OfrendaBlocking.ghost(k).at().add(0, 1.2, 0));
        if (t >= BACK4 && t < UP4) return him;
        if (t >= WIDE4) return him;
        return him.distanceTo(at) < reach ? him : null;
    }

    /** Its head round to that, over nine ticks when it is suddenly something else (or behind its other shoulder): the mean of where it would have looked in them. */
    private static Act look(Act a, float t, double reach) {
        int n = 9, i0 = Mth.floor(t) - n + 1;
        float f = t - Mth.floor(t), yaw = 0, pitch = 0;
        for (int j = 0; j <= n; j++) {
            Vec3 to = focus(a.at(), i0 + j, reach);
            if (to == null) continue;
            float w = (j == 0 ? 1 - f : j == n ? f : 1) / n, toward = Mth.wrapDegrees(OfrendaBlocking.yawTo(a.at(), to) - a.yaw());
            double flat = Math.hypot(to.x - a.at().x, to.z - a.at().z);
            yaw -= w * Mth.clamp(toward, -70F, 70F);
            pitch += w * (float) Mth.clamp(-Math.toDegrees(Math.atan2(to.y - a.at().y - 1.4, flat)), -40, 40);
        }
        return a.head(yaw, pitch);
    }

    private static Act lean(Act a, float pitch, float roll) {
        return new Act(a.at(), a.yaw(), a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), a.walk(), pitch, roll, a.size(), a.k());
    }

    private static Act anim(Act a, String clip, float since) { return a.doing(clip, since); }

    private static Act moved(Act a, Vec3 at, float yaw) { return new Act(at, yaw, a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), a.walk(), a.pitch(), a.roll(), a.size(), a.k()); }

    /** On the stage, for the picture. */
    private static Vec3 up(double x, double z) { return new Vec3(x, Y + 2, z); }

    /**
     * The party-goers (2026-12-21, the user: "packed, mixed ... 90% non vanilla"): mobs from the pack's own mods, every one captured from
     * its own renderer for the animatic (client/dev/MobCapture). Their id, the vanilla stand-in, half width and height (the game's box).
     */
    private record Kind(String id, String fallback, double hw, double h) {}

    public static final List<String> CROWD = new ArrayList<>();
    private static final Kind[] KINDS = {
            new Kind("cataclysm:ignited_revenant", "minecraft:blaze", 0.8, 2.8), new Kind("cataclysm:ignited_berserker", "minecraft:zombie", 0.5, 2.4),
            new Kind("cataclysm:deepling", "minecraft:drowned", 0.3, 2.3), new Kind("cataclysm:deepling_brute", "minecraft:drowned", 0.35, 2.6),
            new Kind("cataclysm:deepling_angler", "minecraft:drowned", 0.33, 2.45), new Kind("legendary_monsters:haunted_guard", "minecraft:skeleton", 0.5, 2.5),
            new Kind("legendary_monsters:flameborn_warrior", "minecraft:zombie", 0.5, 3.0), new Kind("legendary_monsters:resurrected_knight", "minecraft:skeleton", 0.62, 3.0),
            new Kind("block_factorys_bosses:crossbow_pirate", "minecraft:pillager", 0.3, 2.3), new Kind("block_factorys_bosses:pirate_rook", "minecraft:vindicator", 0.3, 2.3),
            new Kind("block_factorys_bosses:pirate_captain", "minecraft:vindicator", 0.3, 2.3), new Kind("block_factorys_bosses:soul_skeleton", "minecraft:skeleton", 0.3, 2.0),
            new Kind("block_factorys_bosses:frozen_skeleton", "minecraft:stray", 0.3, 2.0), new Kind("block_factorys_bosses:soul_knight_wither_skeleton", "minecraft:wither_skeleton", 0.3, 2.5),
            new Kind("twilightforest:redcap", "minecraft:piglin", 0.45, 1.4), new Kind("twilightforest:minotaur", "minecraft:zombie", 0.3, 2.1),
            new Kind("twilightforest:lower_goblin_knight", "minecraft:piglin", 0.35, 1.1), new Kind("twilightforest:skeleton_druid", "minecraft:skeleton", 0.3, 2.0),
            new Kind("mutantmonsters:mutant_snow_golem", "minecraft:snow_golem", 0.58, 2.3), new Kind("fromtheshadows:cleric", "minecraft:evoker", 0.3, 1.95),
            new Kind("opposing_force:terror", "minecraft:spider", 0.65, 1.1), new Kind("opposing_force:rambler", "minecraft:ravager", 1.0, 2.25),
            new Kind("realmrpg_demons:imp_guard", "minecraft:piglin", 0.45, 1.4), new Kind("realmrpg_demons:demon", "minecraft:piglin_brute", 0.45, 1.9),
            new Kind("realmrpg_demons:chort", "minecraft:piglin", 0.4, 1.4), new Kind("eeeabsmobs:immortal_skeleton", "minecraft:skeleton", 0.3, 2.2),
            new Kind("eeeabsmobs:immortal_knight", "minecraft:skeleton", 0.3, 2.2), new Kind("eeeabsmobs:immortal_warrior", "minecraft:skeleton", 0.3, 2.2),
            new Kind("eeeabsmobs:corpse", "minecraft:zombie", 0.3, 1.95), new Kind("hadean_breathe:flamed_husk", "minecraft:husk", 0.3, 1.8),
            new Kind("hadean_breathe:flame_guardian", "minecraft:blaze", 0.7, 2.7), new Kind("netherman:believer", "minecraft:villager", 0.3, 1.95),
            new Kind("netherman:welcomer", "minecraft:villager", 0.31, 2.25), new Kind("netherman:blacksmith", "minecraft:villager", 0.3, 1.95),
            new Kind("mutantmore:mutant_husk", "minecraft:husk", 0.95, 3.4), new Kind("mutantmore:mutant_blaze", "minecraft:blaze", 0.95, 4.5),
            new Kind("alexsmobs:raccoon", "minecraft:fox", 0.4, 0.9), new Kind("alexsmobs:gorilla", "minecraft:panda", 0.58, 1.35),
            new Kind("alexsmobs:capuchin_monkey", "minecraft:fox", 0.33, 0.75), new Kind("legendary_monsters:beheaded_knight", "minecraft:skeleton", 0.75, 4.0),
            // (2026-12-21, the user: "more mobs, like skarrier, opposing force, enemy expansion")
            new Kind("enemyexpansion:huntsman", "minecraft:spider", 0.7, 1.4), new Kind("enemyexpansion:vampire", "minecraft:evoker", 0.35, 2.0), new Kind("enemyexpansion:goblin", "minecraft:piglin", 0.35, 1.3),
            new Kind("enemyexpansion:silverqueen", "minecraft:silverfish", 0.6, 1.9), new Kind("enemyexpansion:slugger", "minecraft:zombie", 0.5, 2.0), new Kind("skarrier_mobs:carnager", "minecraft:ravager", 0.6, 2.2),
            new Kind("skarrier_mobs:rager", "minecraft:zombie", 0.5, 2.1), new Kind("skarrier_mobs:sorcerer", "minecraft:evoker", 0.4, 2.0), new Kind("skarrier_mobs:trawler", "minecraft:drowned", 0.5, 2.0),
            new Kind("skarrier_mobs:stone_golem", "minecraft:iron_golem", 0.8, 2.4), new Kind("opposing_force:trembler", "minecraft:zombie", 0.5, 2.0), new Kind("opposing_force:umber_spider", "minecraft:spider", 0.7, 1.0),
            new Kind("opposing_force:dicer", "minecraft:enderman", 0.5, 2.6), new Kind("opposing_force:slug", "minecraft:slime", 0.5, 0.8), new Kind("opposing_force:whizz", "minecraft:bee", 0.3, 0.6),
            // (2026-12-22, the user: "You need to add more mobs too, like a lot of them ... more mutants ... just more variety")
            new Kind("mutantmore:mutant_jungle_zombie", "minecraft:zombie", 1.0, 3.2), new Kind("mutantmore:mutant_frozen_zombie", "minecraft:zombie", 1.0, 3.4), new Kind("mutantmore:mutant_shulker", "minecraft:shulker", 1.0, 3.4),
            new Kind("mutantmonsters:spider_pig", "minecraft:pig", 0.7, 1.4), new Kind("cataclysm:royal_draugr", "minecraft:drowned", 0.35, 2.5), new Kind("cataclysm:koboleton", "minecraft:skeleton", 0.4, 1.6),
            new Kind("cataclysm:the_watcher", "minecraft:vex", 0.45, 1.4), new Kind("alexscaves:gingerbread_man", "minecraft:piglin", 0.2, 1.0), new Kind("alexscaves:caniac", "minecraft:zombie", 0.55, 2.5), new Kind("alexscaves:candicorn", "minecraft:horse", 0.6, 2.4),
            new Kind("alexscaves:vallumraptor", "minecraft:fox", 0.5, 1.8), new Kind("alexscaves:underzealot", "minecraft:piglin", 0.4, 1.5), new Kind("alexscaves:brainiac", "minecraft:zombie", 0.8, 2.6), new Kind("alexscaves:gummy_bear", "minecraft:polar_bear", 0.6, 1.4),
            new Kind("alexsmobs:tiger", "minecraft:ocelot", 0.6, 1.4), new Kind("alexsmobs:froststalker", "minecraft:fox", 0.5, 1.5), new Kind("alexsmobs:bunfungus", "minecraft:rabbit", 0.6, 2.7), new Kind("alexsmobs:warped_mosco", "minecraft:hoglin", 1.0, 3.8),
            new Kind("alexsmobs:kangaroo", "minecraft:rabbit", 0.5, 2.0), new Kind("alexsmobs:emu", "minecraft:chicken", 0.4, 2.0), new Kind("alexsmobs:roadrunner", "minecraft:chicken", 0.3, 1.0),
            new Kind("twilightforest:king_spider", "minecraft:spider", 1.0, 1.7), new Kind("twilightforest:upper_goblin_knight", "minecraft:piglin", 0.4, 1.9), new Kind("twilightforest:helmet_crab", "minecraft:spider", 0.4, 0.7), new Kind("twilightforest:quest_ram", "minecraft:sheep", 0.7, 3.0),
            new Kind("twilightforest:penguin", "minecraft:chicken", 0.25, 0.9), new Kind("twilightforest:winter_wolf", "minecraft:wolf", 0.6, 1.8), new Kind("twilightforest:carminite_golem", "minecraft:iron_golem", 0.7, 2.8),
            new Kind("aether:moa", "minecraft:chicken", 0.4, 2.3), new Kind("aether:cockatrice", "minecraft:chicken", 0.4, 2.3), new Kind("aether:valkyrie", "minecraft:pillager", 0.3, 2.0), new Kind("legendary_monsters:mossy_golem", "minecraft:iron_golem", 0.5, 1.6),
            new Kind("legendary_monsters:chorusling", "minecraft:enderman", 0.5, 2.8), new Kind("groidcinematics:kept_legionary", "minecraft:skeleton", 0.4, 2.4), new Kind("skarrier_mobs:hellamander", "minecraft:strider", 0.8, 1.4)};

    /** Ten of them, stood up like pins; where they land. */
    private static final Vec3[] PINS = new Vec3[10];
    private static final Path ROADIE_P, SLIME_P, ORION_P;
    private static final Path[] GIRL_P = new Path[2];
    /** The second girl gets up this long after the first. */
    private static final int AFTER = 15;

    /** Walks a list of points at a speed from {@code t}. */
    private static Path walk(Path p, double v, Vec3... to) {
        for (Vec3 q : to) p = p.walk(q, v);
        return p;
    }

    /** Along the floor in hops of {@code len} ticks from {@code from}, {@code n} of them. */
    private static double hop(float t, float from, float len, int n) {
        if (t < from || t >= from + len * n) return 0;
        double u = ((t - from) / len) % 1;
        return 0.55 * 4 * u * (1 - u);
    }

    static {
        // the roadie: the mic stand
        ROADIE_P = Path.at(SHUT, up(13.5, 603.4), 180F).hold(SEAT).move(SEAT + 0.01F, up(-0.6, 604.2), -90F, Ease.LINEAR);
        // six hops to the bar, and there it stays
        Path p = Path.at(SHUT, f(13.6, 562.9), 0F).hold(SLIME_IN + 24);
        SLIME_P = p.move(SLIME_IN + 44, f(13.6, 567.4), 0F, Ease.LINEAR).move(SLIME_IN + 64, f(15.0, 570.4), -40F, Ease.LINEAR).move(SLIME_IN + 94, f(19.0, 573.2), -70F, Ease.LINEAR).move(SLIME_IN + 104, f(19.2, 572.2).add(0, 0.56, 0), -178F, Ease.LINEAR);
        // Orion: takes the girls dancing, out past the bar
        ORION_P = walk(Path.at(SHUT, f(34.4, 577.4), 90F).hold(TAKEN - 46), 0.14, f(29.4, 574.0)).turnTo(150F, 6).hold(TAKEN + 4);
        walk(ORION_P, 0.12, f(29.0, 578.6), f(20.5, 581.0));
        for (int i = 0; i < 2; i++) {
            Vec3 seat = i == 0 ? GIRL1 : GIRL2;
            GIRL_P[i] = walk(Path.at(SHUT, seat, 180F).hold(TAKEN - 4 + i * AFTER).move(TAKEN + 8 + i * AFTER, f(seat.x + 0.5, 573.4), 330F, Ease.INOUT), 0.12, f(28.9 + 0.3 * i, 577.2 - 0.6 * i), f(21.95 + 1.45 * i, 580.6 - 0.4 * i));
        }
        for (int i = 0, row = 0; row < 4; row++) for (int k = 0; k <= row; k++, i++) PINS[i] = f(12.4 - 1.05 * row, 585.2 + (k - row / 2.0) * 1.0);

        // ---- the Hadean Enforcer: one of the group; through the table; on one knee to his king
        // (2026-12-22, the user: "why dont you just use his real size in the game from the mod": its renderer draws him 1.25 times his model, 2.6 blocks to the top of his hood: Rigs.ENFORCER)
        float big = 1F;
        S group = new S(YEAH2 + 26, CHAIR.add(0, 0, 0.05), 0, "sad"), arm = new S(GREET1, f(4.18, 575.16), 180, "wrestle"), knee = new S(GATE4 - 2, KNEEL, 90, "kneel");
        add("enforcer", "hadean_breathe:hadean_enforcer", "minecraft:vindicator", big, 0.6, 0.45, 2.6, t -> {
            Act e = by(t, new S(SHUT, f(0.4, 592.6), 0), new S(YEAH2 - 6, group.at, 0, "sad"), group, new S(PATS, group, "sitpat"), new S(SUN, f(0.4, 592.6), 0), new S(SLIME - 2, f(20.75, 571.75), 180, "stool"), new S(GUARD4, f(0.4, 592.6), 0), new S(WRESTLE4 - 2, arm, "wrestle").moved(WRESTLE4 - 2), new S(BOWL4, f(0.4, 592.6), 0),
                    knee, new S(DOUBT + 10, knee, "kneelglad"), new S(HORNS5, f(0.4, 592.6), 0));
            if (t >= SCOOT && t < cut(GUARD4)) { Vec3 s = scooted(t); return new Act(new Vec3(s.x, e.at().y, s.z), 180F, 70F, 12F, e.shown(), "stool", e.since(), 0F, 0F, 0F, 1F, 0F); }
            e = walks(t, cut(YEAH2 - 6), YEAH2 + 26, f(10.0, 577.95), CHAIR.add(0, 0, 0.85), e);
            if (t >= YEAH2 + 26 && t < YEAH2 + 36) e = moved(e, CHAIR.add(0, 0, 0.85).lerp(group.at, smooth(ramp(t, YEAH2 + 26, YEAH2 + 36))), 0F);
            if (t < SLAM || t >= BOWL4) return e;
            // over his arm, through the table, and sat in what is left of it (Rigs.loser)
            return moved(e, arm.at.lerp(f(6.12, 575.16), smooth(ramp(t, SLAM, SLAM + 15))), 180F);
        });
        // ---- Helvar: at his table with his ledger; over the arm wrestle; his tab at the bar's end (posed by Bosses)
        add("helvar", "block_factorys_bosses:underworld_knight", "minecraft:wither_skeleton", fit("block_factorys_bosses:underworld_knight", 2.72), 0.6, 0.6, 3.5, t -> by(t, new S(SHUT, HELVAR_SEAT, 0, "x"), new S(BOWL4, f(-1.0, 589.6), 0, "x"),
                new S(GATE4 - 2, THIRD, 0, "x"), new S(HORNS5, f(-1.0, 589.6), 0, "x"),
                new S(PAID4 - 4, HELVAR_BAR, 180, "x")));
        // Ignis (posed by Show): nobody sees him until his hand lands on Papon's back
        add("ignis", "cataclysm:ignis", "minecraft:blaze", fit("cataclysm:ignis", 2.8), 0.75, 0.75, 3.3, t -> by(t, new S(SHUT), new S(CLAP - 4, IGNIS_BY, 180, "x"), new S(DARK4), new S(GATE4 - 2, KING, -90, "x"), new S(HORNS5)));
        // ---- Azazel's Chariot, all there is of him tonight (the user), over everybody's heads in the middle of the crowd; and Paimon by him
        S corner = new S(SHUT, f(32.5, 585.6), 0, ""), mid = new S(BOOTH4 - 2, CHARIOT_AT, 0, "");
        add("chariot", "netherman:azazel", "minecraft:ravager", fit("netherman:azazel", 5.0), 1.5, 1.5, 5.0, t -> by(t, corner, mid, new S(ILIKE - 2, mid, "talk"), new S(FACE4, mid, ""), new S(WRESTLE4 - 2, corner, "")));
        // ---- the support group
        S wither = new S(SHUT, f(3.4, 578.7).add(0, 0.1, 0), 0, "");
        add("wither", "minecraft:wither", "minecraft:wither", fit("minecraft:wither", 3.0), 0.75, 0.5, 3.4, t -> by(t, wither, new S(FARMED - 2, wither, "talk"), new S(FARMED + 58, wither, "sad"), new S(SECS - 2, wither, "talk"), new S(SECS + 54, wither, "sad"),
                new S(SUN, wither, ""), new S(WIDE4, f(17.6, 594.0).add(0, 0.1, 0), 0, ""), new S(HEADS, f(17.6, 594.0).add(0, 0.1, 0), 0, "up"), new S(FLINCH, f(17.6, 594.0).add(0, 0.1, 0), 0, "recoil"), new S(ANN_ZERO, f(17.6, 594.0).add(0, 0.1, 0), 0, ""), new S(SONG, wither, "")));
        S golem = new S(SHUT, f(0.5, 579.3), -24, "");
        add("golem", "legendary_monsters:cloud_golem", "minecraft:iron_golem", fit("legendary_monsters:cloud_golem", 2.7), 0.8, 0.5, 2.8, t -> congas(t) ? kicks(t, 5, 1.6F) : by(t, golem, new S(YEAH1 - 26, golem, "sad"), new S(YEAH1, golem, "yeah"), new S(SUN, golem, "")));
        S mino = new S(SHUT, f(8.0, 580.4), 62, "");
        add("minoshroom", "twilightforest:minoshroom", "minecraft:zombie", fit("twilightforest:minoshroom", 2.5), 0.5, 0.5, 2.5, t -> by(t, mino, new S(YEAH2 - 24, mino, "sad"), new S(YEAH2, mino, "yeah"), new S(SUN, f(2.2, 589.4), 0, "")));
        // ---- the scariest thing in the room, and who is scared of it
        S laughing = new S(SHUT, f(10.2, 571.4), 30, "laugh"), hushed = new S(BOOM + 8, f(10.2, 571.4), -140, "");
        S scan = new S(SCAN - 2, SCAN_AT, -90, "scan");
        S lens = new S(SQUEEZE, f(13.5, 592.9), 0, "");
        add("harbinger", "cataclysm:the_harbinger", "minecraft:iron_golem", fit("cataclysm:the_harbinger", 3.1), 1.0, 1.0, 3.0, t -> robot(t, by(t, new S(SHUT, f(-6.4, 583.0), -20), laughing.moved(SLIME - 2), hushed, scan, new S(LASER - 2, scan, "leanin"), new S(BOMBS, scan, "nodslow"), new S(CUP + 14, scan, "lookover"), new S(CUPNICE, scan, "nodslow"), new S(GUARD4, f(-1.6, 595.8), 0), lens), f(20.4, 585.4)));
        add("mutant", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 2.9), 0.9, 0.9, 3.0, t -> by(t, new S(SHUT, f(20.6, 594.6), 0), new S(SLIME - 2, f(7.0, 572.2), -58, "laugh"), new S(BOOM + 12, f(7.0, 572.2), -130, ""), new S(SCAN, f(20.6, 594.6), 0), new S(FLINCH, f(20.6, 594.6), 0, "recoil"), new S(ANN_ZERO, f(20.6, 594.6), 0)));
        add("mimicube", "alexsmobs:mimicube", "minecraft:slime", 1.15F, 0.45, 0.45, 0.9, t -> {
            Act m = along(SLIME_P, t, t >= SLIME_IN + 6 && t < END);
            double h = hop(t, SLIME_IN + 24, 10, 8);
            return anim(moved(m, m.at().add(0, h, 0), m.yaw()), "", SHUT);
        });
        // ---- "That Zero guy mined a lot of netherite.", and Zero's chest right there
        add("demonlord", "realmrpg_demons:ancient_demon_lord", "minecraft:ravager", 0.97F, 0.7, 0.7, 3.2, t -> by(t, new S(SHUT, f(29.6, 596.4), 0, "x"), new S(NETHERITE - 6, f(5.0, 598.2), -28, "x"), new S(SONG, f(29.6, 596.4), 0, "x")));
        add("monstrosity", "cataclysm:netherite_monstrosity", "minecraft:ravager", fit("cataclysm:netherite_monstrosity", 3.2), 1.6, 1.6, 3.4, t -> robot(t, by(t, new S(SHUT, f(-6.2, 591.6), 0, "")), f(11.4, 583.6)));
        // (2026-12-23, the user: "have the Realm Warden as a robot doing the dance")
        add("warden", "eeeabsmobs:realm_warden", "minecraft:iron_golem", fit("eeeabsmobs:realm_warden", 3.4), 1.1, 0.5, 3.4, t -> robot(t, by(t, new S(SHUT, f(-7.4, 598.0), 0, "")), f(16.4, 583.6)));
        // ---- the Twilight Forest's table and others at the party
        add("naga", "twilightforest:naga", "minecraft:silverfish", fit("twilightforest:naga", 1.9), 0.8, 0.8, 1.6, t -> by(t, new S(SHUT, f(13.4, 593.4), 0, ""), new S(FLINCH, f(13.4, 593.4), 0, "recoil"), new S(ANN_ZERO, f(13.4, 593.4), 0, ""), new S(BACK4, f(2.6, 596.0), -20)));
        add("lich", "twilightforest:lich", "minecraft:skeleton", 1.05F, 0.4, 0.4, 2.4, t -> by(t, new S(SHUT, f(16.0, 591.6), 0), new S(FLINCH, f(16.0, 591.6), 0, "recoil"), new S(ANN_ZERO, f(16.0, 591.6), 0)));
        add("phantom", "twilightforest:knight_phantom", "minecraft:skeleton", fit("twilightforest:knight_phantom", 2.9), 0.4, 0.4, 2.6, t -> by(t, new S(SHUT, f(5.4, 595.2), 0), new S(FLINCH, f(5.4, 595.2), 0, "recoil"), new S(ANN_ZERO, f(1.6, 591.4), 0)));
        add("urghast", "twilightforest:ur_ghast", "minecraft:ghast", fit("twilightforest:ur_ghast", 3.4), 1.4, 1.0, 3.4, t -> { Act a = by(t, new S(SHUT, f(20.2, 588.4), 0, ""), new S(SONG), new S(SOB - 4, f(20.2, 588.4), 0, "sob"), new S(SKYV, f(20.2, 588.4), 0, "")); return moved(a, a.at().add(0, 1.15 + 0.08 * Math.sin(t * 0.07), 0), a.yaw()); });
        add("alphayeti", "twilightforest:alpha_yeti", "minecraft:polar_bear", fit("twilightforest:alpha_yeti", 3.0), 0.9, 0.6, 3.0, t -> by(t, new S(SHUT, f(23.4, 591.6), 0), new S(FLINCH, f(23.4, 591.6), 0, "recoil"), new S(ANN_ZERO, f(23.4, 591.6), 0), new S(CHICKEN4 - 2, f(23.4, 591.6), 0)));
        add("queen", "twilightforest:snow_queen", "minecraft:stray", 1.05F, 0.35, 0.35, 2.4, t -> by(t, new S(SHUT, f(18.4, 595.4), 0), new S(FLINCH, f(18.4, 595.4), 0, "recoil"), new S(ANN_ZERO, f(18.4, 595.4), 0), new S(HORNS5 - 2, f(18.4, 595.4), 0)));
        add("hydra", "twilightforest:hydra", "minecraft:ravager", fit("twilightforest:hydra", 2.9), 1.6, 2.4, 3.0, t -> by(t, new S(SHUT, HYDRA_HOME, 0, ""), new S(FLINCH, HYDRA_HOME, 0, "recoil"), new S(ANN_ZERO, HYDRA_HOME, 0, ""), new S(HYDRA4, HYDRA_AT, 0, "drink"), new S(CHICKEN4, HYDRA_HOME, 0, "")));
        // ---- the one boss nobody ever fought
        S sun = new S(SUN - 2, FAN_AT.add(0, 0.15, 0), 180, ""), away = new S(SHUT, f(18.8, 581.0).add(0, 0.15, 0), 0, "");
        add("sunspirit", "aether:sun_spirit", "minecraft:blaze", fit("aether:sun_spirit", 2.7), 0.7, 0.7, 2.7, t -> by(t, away, sun, new S(GREET3 + 74, sun, "cheer"), new S(SLIME, away, "")));
        // ---- the machines' table: one with a cup holder; two who are only there for the evening
        S guard = new S(SCAN - 2, CUP_AT, 0, "");
        add("nameless", "eeeabsmobs:nameless_guardian", "minecraft:iron_golem", fit("eeeabsmobs:nameless_guardian", 4.4), 0.8, 0.8, 3.0, t -> by(t, new S(SHUT, f(24.4, 578.0), 20), guard, new S(CUP - 2, guard, "cup"), new S(GUARD4, f(24.4, 578.0), 0)));
        add("immortal", "eeeabsmobs:immortal", "minecraft:wither_skeleton", fit("eeeabsmobs:immortal", 3.1), 0.7, 0.7, 3.0, t -> by(t, new S(SHUT, f(28.2, 582.4), 20), new S(SCAN - 2, f(11.4, 573.8), -20, ""), new S(GUARD4, f(28.2, 582.4), 0)));
        add("annihilator", "eeeabsmobs:relic_annihilator", "minecraft:iron_golem", fit("eeeabsmobs:relic_annihilator", 2.8), 0.8, 0.8, 2.8, t -> robot(t, by(t, new S(SHUT, f(31.0, 578.4), 20), new S(SCAN - 2, f(17.8, 573.6), 20, ""), new S(GUARD4, f(31.0, 578.4), 0)), f(7.4, 585.4)));
        // ---- three small ones, holding on to each other
        for (int i = 0; i < SCARED.length; i++) {
            Vec3 q = scared(i);
            add("scared" + i, SCARED[i], new String[]{"minecraft:spider", "minecraft:piglin", "minecraft:spider", "minecraft:piglin", "minecraft:skeleton"}[i], i == 2 ? 0.8F : i == 4 ? 0.55F : 1F, 0.4, 0.4, SCARED_UP[i],
                    t -> by(t, new S(SHUT), new S(TRIO - 4, q, 0, "scared"), new S(NETHERITE - 6)));
        }
        add("kobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT, f(9.6, 597.4), 0)));
        // ---- bowling
        add("troll", "enemyexpansion:troll", "minecraft:ravager", fit("enemyexpansion:troll", 2.6), 0.6, 0.6, 2.3, t -> by(t, new S(SHUT, f(24.9, 581.6), 40), new S(BOWL4 - 4, f(23.6, 585.2), 90, ""), new S(HEADOFF - 17, f(23.6, 585.2), 90, "whack"), new S(STRIKE + 4, f(23.6, 585.2), 90, "roar"), new S(EYE4, f(24.9, 581.6), 40), new S(HORNS6, THROWS, 90, "").moved(cut(HORNS6 - 43)), new S(HORNS6 + THROWN - 7, THROWS, 90, "bowl"), new S(HORNS6 + THROWN + 8, THROWS, 90, "roar"), new S(STRAWS, f(24.9, 581.6), 40)));
        add("bowlder", "skarrier_mobs:bowlder", "minecraft:iron_golem", BOWLDER_K, 0.8, 0.5, 2.3, Room::bowlder);
        add("bowlhead", "skarrier_mobs:bowlder", "minecraft:iron_golem", BOWLDER_K, 0.5, 0.5, 1.0, Room::bowlhead);
        for (int i = 0; i < 10; i++) { int n = i; add("pin" + i, "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> pin(n, t)); }
        // ---- outside: Tremorzilla did not fit. He dances, and there goes the power; and his father, who has seen it
        add("tremorzilla", "alexscaves:tremorzilla", "minecraft:ravager", 1F, 1.5, 4, 11, t -> {
            // at the window: a look in; wide open; down over the straw, and shut on it (Room.SIP4: the clip's lean brings its mouth down to the straw's end, so it comes up to meet it)
            if (t >= cut(EYE4 - 2) && t < cut(CHORUS1)) return new Act(new Vec3(25.6, Y - 8.7 + 1.6 * smooth(ramp(t, SIP4 + 13, SIP4 + 29)), 559.25), 0F, 0F, 0F, true, t < SIP4 ? "peek" : "sip", t < SIP4 ? EYE4 : SIP4, 0F, 0F, 0F, 1.3F, 0F);
            if (t >= cut(STRAWS) && t < cut(PAID4)) return new Act(new Vec3(26.38, Y - 5.5 + 1.1 * smooth(ramp(t, STRAWS + 5, STRAWS + 21)), 560.95), 0F, 0F, 0F, true, "sip", STRAWS - 8, 0F, 0F, 0F, 0.95F, 0F);
            boolean out = t >= OUT4 - 4 && t < CAVE || t >= POLE_UP - 4 && t < BURST4 + 4;
            String does = t < DARK4 - 1 ? "dance" : t < SHAME ? "caught" : t < CAVE ? "shame" : "push";
            return new Act(t < CAVE ? f(33.0, 548.0) : f(34.5, 536.5), t < CAVE ? 0F : 90F, 0F, 0F, out, does, t < DARK4 - 1 ? OUT4 - 9 : t < SHAME ? DARK4 - 1 : t < CAVE ? SHAME : POLE_UP, 0F, 0F, 0F, 1.5F, 0F);
        });
        add("dagonzilla", "benstitans:dagonzillaevolved", "minecraft:ravager", 1F, 5, 16, 47, t -> {
            if (t >= cut(STRAWS) && t < cut(PAID4)) return new Act(new Vec3(24.38, Y - 6.0 + 1.1 * smooth(ramp(t, STRAWS + 9, STRAWS + 25)), 559.95), 0F, 0F, 0F, true, "sip", STRAWS - 4, 0F, 0F, 0F, 0.26F, 0F);
            double up = t < CAVE ? smooth(ramp(t, RISE4 + 2, RISE4 + 66)) : 1;
            return new Act(f(37.0, 498.0).add(0, -40 * (1 - up), 0), 8F, 0F, 0F, t >= RISE4 - 2 && t < CAVE || t >= POLE_UP - 4 && t < BURST4 + 4, t < SHAME + 20 ? "stern" : t < CAVE ? "sigh" : "stern", t < SHAME + 20 ? RISE4 : t < CAVE ? SHAME + 20 : POLE_UP, 0F, 0F, 0F, 1F, 0F);
        });
        // ---- no lights; two eyes; and everybody near them
        S cave = new S(CAVE - 2, CAVE_AT, 0, "x");
        add("dweller", "cave_dweller:cave_dweller", "minecraft:enderman", 1F, 0.5, 0.5, 2.6, t -> by(t, new S(SHUT), cave, new S(BURST4, f(9.0, 590.6), 0, "x")));
        double[][] near = {{11.3, 596.0, 24, 0}, {15.4, 596.3, 27, 0}, {12.4, 597.2, 30, 0}, {16.4, 594.2, 26, 0}};
        for (int i = 0; i < near.length; i++) {
            Vec3 q = f(near[i][0], near[i][1]);
            float seen = CAVE + (float) near[i][2], back = OfrendaBlocking.yawTo(q, CAVE_AT);
            add("fright" + i, "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(CAVE - 2, q, 0, "stand"), new S(seen, q, back, "scream"), new S(TORCH + 14, q, back, "stand"), new S(TORCH + 26, q, 0, "cheer"), new S(BURST4)));
        }
        add("strawkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(EYE4 - 2, new Vec3(26.4, Y + 1, 570.45), 190, "hold"), new S(CHORUS1), new S(STRAWS, new Vec3(26.4, Y + 1, 570.45), 190, "hold"), new S(PAID4)));
        // ---- two very big skeletons, about to kill each other
        for (int i = 0; i < 2; i++) {
            Vec3 q = DAP_AT.add((i == 0 ? -0.5 : 0.5) * DAP_APART, 0, 0);
            float to = i == 0 ? -90 : 90;
            S l = new S(DAP - 2, q, to, "loom");
            String id = i == 0 ? "mutantmonsters:mutant_skeleton" : "mutantmore:mutant_wither_skeleton";
            Vec3 off = i == 0 ? f(21.6, 579.4) : f(8.0, 588.6);
            add("dapper" + i, id, "minecraft:wither_skeleton", fit(id, i == 0 ? 3.5 : 3.8), 0.6, 0.4, 3.5, id.contains("wither") ? t -> by(t, new S(SHUT, off, 0), l, new S(DAPLAUGH, l, "laugh"), new S(DAPS, l, "dap"), new S(CAKE4 - 2, off, 0)) : t -> robbed(t, by(t, new S(SHUT, off, 0), l, new S(DAPLAUGH, l, "laugh"), new S(DAPS, l, "dap"), new S(CAKE4 - 2, off, 0))));
        }
        // ---- somebody very pleased with what it has found; and what that is
        add("wolf", "twilightforest:winter_wolf", "minecraft:wolf", 0.9F, 0.4, 0.75, 1.6, Room::wolf);
        add("arm", "mutantmonsters:mutant_skeleton", "minecraft:skeleton", fit("mutantmonsters:mutant_skeleton", 3.5), 0.4, 0.4, 0.4, Room::arm);
        // ---- the conga line
        add("congakobold", "twilightforest:kobold", "minecraft:piglin", 1.1F, 0.3, 0.3, 1.2, t -> congas(t) ? kicks(t, 1, 1) : Act.still(f(9, 585), 0F, false));
        add("congagoblin", "enemyexpansion:goblin", "minecraft:piglin", fit("enemyexpansion:goblin", 1.6), 0.35, 0.35, 1.6, t -> congas(t) ? kicks(t, 2, 1) : Act.still(f(9, 585), 0F, false));
        add("congamino", "twilightforest:minotaur", "minecraft:zombie", fit("twilightforest:minotaur", 2.5), 0.4, 0.4, 2.5, t -> congas(t) ? kicks(t, 3, 1) : Act.still(f(9, 585), 0F, false));
        add("congayeti", "block_factorys_bosses:yeti", "minecraft:polar_bear", fit("block_factorys_bosses:yeti", 4.9), 0.9, 0.7, 3.7, t -> congas(t) ? kicks(t, 4, 1) : Act.still(f(9, 585), 0F, false));
        // ---- who thinks they are the best dancers they have ever seen
        for (int i = 0; i < 6; i++) {
            Vec3 q = f(new double[]{10.5, 11.9, 16.1, 17.5, 11.9, 16.2}[i], new double[]{588.0, 588.9, 588.9, 588.0, 581.4, 581.4}[i]);
            String id = com.groid.papon.finale.client.MobParty.GUESTS[i];
            float to = OfrendaBlocking.yawTo(q, f(14, 584.6));
            add("fan" + i, id, "minecraft:piglin", 1F, 0.35, 0.35, 1.2, t -> by(t, new S(SHUT), new S(ROBOT4, q, to, "applause"), new S(PUZZLED4)));
        }
        // ---- a mutant creeper, trying very hard; and who is beside it when it stops trying
        S tries = new S(HOLDIN - 2, CREEPER_AT, 0, "holdin");
        add("mcreeper", "mutantmonsters:mutant_creeper", "minecraft:creeper", fit("mutantmonsters:mutant_creeper", 2.6), 0.8, 1.1, 2.6, t -> by(t, new S(SHUT, f(29.6, 591.8), 0), tries, new S(AIR4, f(29.6, 591.8), 0)));
        // (2026-12-22, the user: "make the mobs around it scared like it might blow up, but then it farts and they are just disgusted ... Add more mobs too for this like smaller ones")
        for (int i = 0; i < 11; i++) {
            Vec3 off = new Vec3(new double[]{-2.3, 2.3, -3.5, 3.4, -1.7, 1.8, -2.9, 3.0, -4.4, 4.4, 0.2}[i], 0, new double[]{0.7, 0.9, 1.9, 2.0, -1.0, -0.9, -0.6, -0.4, 0.8, 0.6, -2.0}[i]), q = CREEPER_AT.add(off);
            String[] g = com.groid.papon.finale.client.MobParty.GUESTS, m = com.groid.papon.finale.client.MobParty.BEASTS;
            String id = i % 2 == 0 ? g[i / 2 % g.length] : m[i / 2 % m.length];
            float to = OfrendaBlocking.yawTo(q, CREEPER_AT);
            Vec3 way = off.normalize();
            add("near" + i, id, "minecraft:piglin", 1F, 0.35, 0.35, 1.1, t -> {
                Act a = by(t, new S(SHUT), new S(HOLDIN - 6, q, to, ""), new S(HOLDIN + 8, q, to, "backoff"), new S(HOLDIN + 26, q, to, "cower"), new S(LETGO + 13, q, to, "disgust"), new S(AIR4));
                return a.shown() ? moved(a, q.add(way.scale(0.7 * smooth(ramp(t, HOLDIN + 10, HOLDIN + 30)) + 0.5 * smooth(ramp(t, LETGO + 14, LETGO + 40)))), a.yaw()) : a;
            });
        }
        // ---- the kobold behind the bar, who has never been offered that
        add("barkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(PAID4 - 2, new Vec3(32.3, Y + 0.7, 569.0), 0, "stand"), new S(LEDGER4 + 12, new Vec3(32.3, Y + 0.7, 569.0), 0, "scream"), new S(LAST4)));
        // ---- three dancers
        for (int i = 0; i < 3; i++) {
            Vec3 q = f(13.4 + 2.3 * (i - 1), 579.0 - 0.8 * (i % 2 == 0 ? 1 : 0)), off = f(new double[]{-7.6, 29.6, 33.4}[i], new double[]{587.2, 575.2, 574.2}[i]);
            String id = new String[]{"mutantmore:mutant_husk", "twilightforest:redcap", "mutantmore:mutant_hoglin"}[i];
            add("dancer" + i, id, "minecraft:husk", i == 1 ? 1F : fit(id, 3.1), 0.8, 0.8, 2.8, t -> by(t, off.x == 29.6 ? new S(SHUT) : new S(SHUT, off, 0), new S(BIGS - 2, q, 0F, "party", BIGS - 24, false), off.x == 29.6 ? new S(RIDE4) : new S(RIDE4, off, 0)));
        }
        // ---- the Skyvern, over everybody all night; and with passengers
        skyvern();
        // ---- Sirok's dinner
        // (2026-12-22, the user: "I meant the yeti from Block Factory's Boses, and also the sandworm is too small")
        add("sirokyeti", "block_factorys_bosses:yeti", "minecraft:polar_bear", fit("block_factorys_bosses:yeti", 5.6), 1.4, 1.2, 4.0, t -> by(t, new S(SHUT), new S(CHICKEN4 - 2, YETI_AT, 115, "watch"), new S(HURL4 - 25, YETI_AT, 115, "smack"), new S(HURL4 + 15, YETI_AT, 160, "laugh"), new S(HOLA)));
        add("sirok", "block_factorys_bosses:sandworm", "minecraft:ravager", fit("block_factorys_bosses:sandworm", 6.6), 0.6, 1.1, 6.6, t -> by(t, new S(SHUT, WORM_AT, 180, ""), new S(CHICKEN4 - 2, WORM_AT, 180, "gulp"), new S(CHICKEN4 + 46, WORM_AT, 180, "stuffed"), new S(HURL4, WORM_AT, 180, "hurl"), new S(HURL4 + 44, WORM_AT, 180, "glum"), new S(HOLA, WORM_AT, 180, "")));
        add("knight", "roaring:roaring_knight", "minecraft:wither_skeleton", fit("roaring:roaring_knight", 3.0), 0.5, 0.5, 2.8, t -> by(t, new S(SHUT, f(22.8, 597.2), 0), new S(CAKE4 - 2, CUTS_AT, 0, ""), new S(SWORD4, CUTS_AT, 0, "coil"), new S(SLASH4, CUTS_AT, 0, "cut"), new S(SLASH4 + 20, CUTS_AT, 0, ""), new S(SERVE4, CUTS_AT, 0, "serve"), new S(MICCALL - 6, f(22.8, 597.2), 0)));
        // ---- a very big machine, at the table; as frightened as anybody in the dark
        S home = new S(DAP, f(27.2, 585.6), 20), at = new S(SCAN - 2, BOMBS_AT, 90, ""), scared = new S(CAVE - 2, f(17.6, 591.6), 0, "");
        add("obliterator", "legendary_monsters:the_obliterator", "minecraft:iron_golem", fit("legendary_monsters:the_obliterator", 3.2), 0.9, 0.6, 3.0, t -> by(t, new S(SHUT, f(27.2, 585.6), 20), at, new S(LASER + 6, at, "lookover"), new S(BOMBS - 2, at, "leanin"),
                new S(CUP + 14, at, "lookover"), home, scared, new S(CAVE + 25, scared, "scream"), new S(TORCH + 10, scared, ""), new S(BURST4, f(22.4, 576.4), 20)));
        add("paimon", "groidcinematics:paimon", "minecraft:wither_skeleton", fit("groidcinematics:paimon", 3.0), 0.5, 0.5, 2.6, t -> by(t, new S(SHUT, f(27.4, 588.8), 0, ""), new S(BOOTH4 - 2, PAIMON_AT, 0, ""), new S(NOTBAD - 6, PAIMON_AT, 0, "notbad"), new S(HORNS4 + 10, PAIMON_AT, 0, ""), new S(WRESTLE4 - 2, f(27.4, 588.8), 0, "")));
        // ---- big, and in the way
        add("leviathan", "cataclysm:the_leviathan", "minecraft:guardian", fit("cataclysm:the_leviathan", 2.3), 1.6, 1.6, 2.2, t -> Act.still(LEVIATHAN, 90F, on(t)));
        add("scylla", "cataclysm:scylla", "minecraft:drowned", fit("cataclysm:scylla", 2.8), 0.45, 0.45, 2.6, t -> by(t, new S(SHUT, f(30.6, 583.4), 0, "")));
        // ---- "...Banger."
        S pit = new S(SHUT, f(27.6, 594.0), 0), bar = new S(GUARD4 + 28, AT_BAR, 180, "reach"), dinner = new S(PUNCH4 - 2, AT_DINNER, -90, "reach").since(AXE2 - 18), floor = new S(FLOOR4 - 2, AT_DANCE, 90, "dancein").since(AXE3 - 24), tells = new S(PRISON - 6, f(11.9, 585.5), -58, "fedup"), asks = new S(UNPAID - 5, f(12.35, 586.0), -120, "fedup");
        add("maledictus", "cataclysm:maledictus", "minecraft:stray", fit("cataclysm:maledictus", 2.7), 0.6, 0.6, 2.6, t -> prisoner(t, by(t, pit, bar, dinner, floor, tells, asks, new S(THINKS4, asks, "waits"),
                new S(ATBAR4 - 2, HIS_DRINK, 180, "atbar").since(AXE4 - 28), new S(DAP - 2, pit, ""), new S(SONG, pit, "headbang"))));
        // ---- who was his guard in there, and has not been told: a step behind him, and his axe comes down in front of him
        S post = new S(SHUT, f(25.0, 593.9), 0, "guard"), stands = new S(FLOOR4 - 2, behind(AT_DANCE, 90, 2.0), 76, "chop").since(AXE3 - 12), asked = new S(UNPAID - 5, f(14.4, 584.6), 48, "chop").since(AXE3 - 12);
        add("aptrgangr", "cataclysm:aptrgangr", "minecraft:iron_golem", fit("cataclysm:aptrgangr", 6.2), 0.9, 0.7, 3.3, t -> warder(t, by(t, post, new S(PUNCH4 - 2, behind(AT_DINNER, -90, 2.0), -104, "chop").since(AXE2 - 12), stands, asked, new S(THINKS4, asked, "thinks"),
                new S(ATBAR4 - 2, behind(HIS_DRINK, 180, 1.9), 166, "chop").since(AXE4 - 12), new S(DAP - 2, post, "guard"), new S(BANGER4 - 2, post, "nodding"), new S(HORNS6, post, "guard"))));
        // (somebody he would have liked to dance with)
        for (int i = 0; i < 2; i++) { Vec3 q = f(i == 0 ? 9.3 : 9.2, i == 0 ? 583.2 : 585.9); add("partner" + i, i == 0 ? "enemyexpansion:goblin" : "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.2, t -> by(t, new S(SHUT), new S(FLOOR4 - 2, q, -70, "party"), new S(PRISON - 6))); }
        add("sneak", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(ATBAR4 - 2, new Vec3(24.8, Y + 0.56, 569.35), 0, "sneakdrink").since(AXE4 - 20), new S(DAP - 2)));
        // ---- his head, please, with the coat
        add("beheaded", "legendary_monsters:beheaded_knight", "minecraft:skeleton", fit("legendary_monsters:beheaded_knight", 3.0), 0.6, 0.45, 2.7, t -> by(t, new S(SHUT), new S(COAT - 2, COAT_BY, 180, "handover").moved(COAT), new S(HANDED + 2, COAT_BY, 180, "puton"), new S(MIRROR4 - 2, PLEASED, -90, "mirror").moved(MIRROR4), new S(SEAT)));
        add("coatkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(COAT - 2, new Vec3(COATS.x, Y + 0.5, 568.1), 0, "coats").moved(COAT), new S(SEAT)));
        // ---- the cake: everybody who would like some of it, a long way back from it
        for (int i = 0; i < 6; i++) {
            Vec3 q = f(new double[]{11.9, 11.3, 12.5, 17.6, 18.2, 16.9}[i], new double[]{576.4, 577.8, 578.8, 577.9, 576.6, 576.6}[i]);
            String id = com.groid.papon.finale.client.MobParty.GUESTS[i];
            float to = OfrendaBlocking.yawTo(q, CUTS_AT);
            add("guest" + i, id, "minecraft:piglin", 1F, 0.35, 0.35, 1.2, t -> i5(t, q, to, id.endsWith("kobold")));
        }
        // ---- the wall: Gerbin, his pillow on the chair beside him, and the real one
        add("gerbin", "papon:gerbin", "minecraft:piglin", 1F, 0.35, 0.35, 1.5, t -> by(t, new S(SHUT, f(-3.95, 568.2), 0, "")));
        add("makimapillow", "papon:body_pillow", "minecraft:armor_stand", 1F, 0.3, 0.3, 1.5, t -> Act.still(f(-2.9, 568.0).add(0, 0.6, 0), 0F, on(t) && t < LENS));
        add("makima", "papon:makima", "minecraft:witch", 1F, 0.35, 0.35, 2.0, t -> {
            if (t < HI4 - 30) return Act.still(up(9.9, 600.9), 180F, false);
            // down beside it; at it; the head on one side
            double look = smooth(ramp(t, HI4 + 6, HI4 + 16)), tilt = smooth(ramp(t, HI4 + 18, HI4 + 28));
            return lean(Act.still(f(-1.8, 568.9), (float) (52 * look), true), 0F, (float) (-9 * tilt));
        });
        // ---- the horn section, the roadie, the bartender, the muchachas, Orion
        CAST.add(new Who("trombone", "papon:mariachi", "", 1F, 0.5, 0.45, 2.0, 2, t -> { Act q = pictured("trombone", t); return q != null ? q.doing("horn", LENS) : horn(4.7, 602.9, t); }));
        CAST.add(new Who("maestro", "papon:mariachi", "papon:mariachi", 1F, 0.35, 0.35, 2.2, 0, Room::maestro));
        papon("roadie", 2, 60, t -> anim(along(ROADIE_P, t, on(t) && t < SEAT), t >= ROADIE - 4 && t < ROADIE + 40 ? "m_bow" : "m_idle", ROADIE - 4));
        papon("bartender", 0, 66, t -> anim(Act.still(new Vec3(t >= cut(EYE4 - 2) && t < CHORUS1 || t >= cut(STRAWS) && t < cut(PAID4) ? 30.4 : t >= cut(PAID4) ? 28.0 : 25.2, Y + 0.5, 568.5), 0F, on(t)), "m_tend", SHUT));
        // (2.5 blocks to the top of his helm: 3, his own, was "still a little too big", the user, 2026-12-22)
        add("orion", "legendary_monsters:posessed_paladin", "minecraft:vindicator", 0.84F, 0.42, 0.42, 2.5, t -> {
            // the empty chair at Helvar's table; then the bar, and the girls; and the picture
            if (t < cut(GROUP)) {
                S stand = new S(SEATQ - 6, ORION_BY, 90, "talk");
                Act a = by(t, new S(SHUT, f(20.4, 584.6), 0), new S(SEAT + 38, ORION_BY, 90, ""), stand, new S(APOLOGY - 8, stand, "listen"));
                a = walks(t, cut(SEAT), SEAT + 38, f(12.9, 575.0), ORION_BY, a);
                if (t < TAKESEAT) return a;
                // round to the chair; out with it; in front of it; and down
                if (t < TAKESEAT + 12) return walks(t, TAKESEAT, TAKESEAT + 12, ORION_BY, ORION_SIDE, a);
                if (t < TAKESEAT + 29) return Act.still(ORION_SIDE, 118F, on(t)).doing("pull", TAKESEAT + 12);
                if (t < TAKESEAT + 36) return walks(t, TAKESEAT + 29, TAKESEAT + 36, ORION_SIDE, ORION_ROUND, a);
                if (t < TAKESEAT + 43) return walks(t, TAKESEAT + 36, TAKESEAT + 43, ORION_ROUND, ORION_FRONT, a);
                Vec3 down = ORION_FRONT.lerp(ORION_SEAT, smooth(ramp(t, TAKESEAT + 45, TAKESEAT + 55)));
                return Act.still(down, 90F, on(t)).doing(t < OWEME ? "sit" : t < SLIDE ? "sittalk" : "sitdrink", t < OWEME ? TAKESEAT + 43 : t < SLIDE ? OWEME : SLIDE);
            }
            return t < cut(DARK4) ? along(ORION_P, t, on(t)) : by(t, new S(SHUT, f(20.4, 582.6), 0));
        });
        papon("girl1", 3, 100, t -> girl(0, t));
        papon("girl2", 3, 100, t -> girl(1, t));
        crowd();
    }

    static final String SKYVERN = "opposing_force:skyvern";

    /** The shots it keeps out of: its feet hung into them, or it was over what they are of. */
    private static final java.util.Set<String> NOT_IN = java.util.Set.of("bombs", "ilike", "backs", "oweme", "yeah3", "noidea", "laughing", "hush", "small", "hop", "scoot", "cup", "cupnice", "leaves", "loom", "faceoff", "dap", "waiting", "sob", "missing", "chase", "throw", "holdin", "disgust", "robot", "puzzled", "airguitar", "paid", "hi", "hydra", "sirok",
            "three", "troll", "whystart", "laugh", "lanterns", "bestnight", "box", "surf", "straws", "forme", "wrongone", "onedance", "coats", "whatface4", "nohead4", "lost4", "puton4", "mirror4", "takeseat", "guard1", "guard2", "guard3", "prison", "unpaid", "atbar", "cake", "slices", "serve");

    /** The conga line (RIDE4, 2026-12-22, the user's pick): how far behind the front of it each of them is, him first; the Skyvern last, and a whole line by itself. */
    private static final String[] LINE = {"", "congakobold", "congagoblin", "congamino", "congayeti", "golem"};
    private static final double[] BEHIND = {0, 2.7, 3.9, 5.4, 8.7, 13.0};

    /** Somebody in it, {@code by} blocks back: over the floor before the stage, each kick swinging the lot of them to one side, a moment later the further back. */
    private static Vec3 inLine(float t, double by) {
        double at = t - RIDE4 - by * 1.2;
        return new Vec3(13.6 - 0.072 * (t - RIDE4) + by, Y, 585.3 + 0.22 * Math.sin(at / 26 * 2 * Math.PI));
    }

    private static Vec3 led(float t) { return inLine(t, 0).add(0, HOV, 0); }

    /** One of them, kicking. */
    private static Act kicks(float t, int i, float size) { return new Act(inLine(t, BEHIND[i]), 90F, 0F, 0F, true, "conga", RIDE4, 0F, 0F, 0F, size, 0F); }

    /** What the wolf has had since ARM4, and who would like it back: by; round again with him after it (HORNS5); and thrown for it (HORNS6). */
    private static Act wolf(float t) {
        Act no = Act.still(f(14.6, 580), 0F, false);
        if (t >= cut(ARM4) && t < cut(HI4)) return runs(t, f(6.4, 579.9), 0.2, t - ARM4 - 4, "trot");
        if (t >= cut(HORNS5) && t < cut(SOB - 2)) return runs(t, f(6.5, 587.6), 0.27, t - HORNS5, "trot");
        if (t >= cut(HORNS6) && t < cut(STRAWS)) {
            float u = t - HORNS6 - THROWN - 3;
            Vec3 waits = f(14.2, 588.0);
            if (u < 0) return Act.still(waits, -100F, true).doing("wag", HORNS6 - 10);
            return new Act(waits.add(-0.3 * u, 0, 0.02 * u), 88F, 0F, 0F, true, "trot", HORNS6 + THROWN + 3, 0.3F, 0F, 0F, 1F, 0F);
        }
        return no;
    }

    private static Act runs(float t, Vec3 from, double v, float u, String how) { return new Act(from.add(v * Math.max(0, u), 0, 0), -90F, 0F, 0F, true, how, t - u, (float) v, 0F, 0F, 1F, 0F); }


    /** The arm: across the wolf's mouth; in the troll's hand, and through the air. */
    private static Act arm(float t) {
        if (t < cut(HORNS6)) { Act w = wolf(t); return new Act(local(w, 0, 0.94 + 0.03 * Math.sin(t * 1.26), 1.12), w.yaw() + 38, 0F, 0F, w.shown(), "arm", 0F, 0F, 0F, (float) (6 * Math.sin(t * 0.63)), 1F, 0F); }
        float u = t - HORNS6 - THROWN;
        Vec3 held = THROWS.add(-0.2, 2.3 + 0.12 * Math.sin(Math.min(t, HORNS6 + THROWN) * 0.5), 0.75);
        if (u < 0) return new Act(held, 20F, 0F, 0F, t < cut(STRAWS), "arm", 0F, 0F, (float) (14 * Math.sin(t * 0.5)), 60F, 1F, 0F);
        Act w = wolf(t);
        // it has it
        float has = u < 26 ? 0 : (float) Mth.clamp((6.6 - w.at().x) / 2.4, 0, 1);
        if (has > 0) return new Act(f(4.5, 588.4).add(0, 0.25, 0).lerp(local(w, 0, 0.94 + 0.03 * Math.sin(t * 1.26), 1.12), has), Mth.rotLerp(has, 20F, w.yaw() + 38), 0F, 0F, w.shown(), "arm", 0F, 0F, 0F, (1 - has) * 60 + (float) (6 * Math.sin(t * 0.63)), 1F, 0F);
        double k = Math.min(1, u / 26.0);
        return new Act(held.lerp(f(4.5, 588.4).add(0, 0.25, 0), k).add(0, 9 * k * (1 - k), 0), 20F, 0F, 0F, t < cut(STRAWS), "arm", 0F, 0F, (float) (720 * k), 60F, 1F, 0F);
    }

    /** Its owner. */
    private static Act robbed(float t, Act else_) {
        if (t >= cut(ARM4) && t < cut(HI4)) return Act.still(f(14.6, 576.9), 0F, true).doing("missing", ARM4 + 8);
        if (t >= cut(HORNS5) && t < cut(SOB - 2)) return runs(t, f(1.4, 587.3), 0.27, t - HORNS5, "chase");
        if (t >= cut(HORNS6) && t < cut(STRAWS)) return new Act(f(27.5 - 0.3 * (t - HORNS6), 585.2), 90F, 0F, 0F, true, "chase", HORNS6, 0.3F, 0F, 0F, 1F, 0F);
        return else_;
    }

    static Vec3 lastInLine(float t) { double by = 16.7; 
        // round the corner of the hall into it
        double x = inLine(t, by).x, over = x - 33, a = Math.min(over / 3, Math.PI / 2);
        return over <= 0 ? new Vec3(x, Y + 1.45, 585.3) : new Vec3(33 + 3 * Math.sin(a), Y + 1.45, 582.3 + 3 * Math.cos(a) - Math.max(0, over - 1.5 * Math.PI));
    }

    /** Its head and the fourteen pieces that follow it, each a mob of its own as in the game ({@link Sky}); and three on its back. */
    private static void skyvern() {
        for (int i = 0; i <= Sky.LINKS; i++) {
            int n = i;
            String id = i == 0 ? SKYVERN : com.groid.papon.finale.client.Skyvern.SEGMENT;
            add(i == 0 ? "skyvern" : "sky" + (i - 1), id, "minecraft:phantom", Sky.K, 0.9, 0.9, 1.5, t -> {
                Sky.At a = Sky.at(t, n);
                boolean photo = t >= LENS;
                return new Act(a.at(), a.yaw(), 0F, 0F, on(t) && !NOT_IN.contains(com.groid.papon.finale.client.OfrendaCamera.name(t)), n == 0 ? photo ? "photo" : "fly" : Sky.part(n - 1), n == 0 && photo ? LENS + 15 : SHUT - 3 * n, 0F, a.pitch(), 0F, 1F, 0F);
            });
        }
        for (int i = 0; i < 3; i++) {
            int n = i;
            add("rider" + i, i == 1 ? "twilightforest:redcap" : "twilightforest:kobold", "minecraft:piglin", 0.9F, 0.3, 0.3, 1.1, t -> { Sky.At s = Sky.at(t, n + 1); return Act.still(s.at().add(0, 1.35, 0), s.yaw(), t >= cut(SKYV) && t < cut(BIGS)).doing("ride", SHUT - n * 7); });
        }
    }

    private static boolean congas(float t) { return t >= RIDE4 && t < CHORUS3; }

    /** One of four machines, at a party, moving the way they move (ROBOT4): the best robot anybody has ever seen; they look at each other. */
    private static Act robot(float t, Act else_, Vec3 at) {
        if (t < cut(ROBOT4) || t >= cut(NOTABLE - 13)) return else_;
        return Act.still(at, 0F, true).doing(t < PUZZLED4 ? "robot" : "puzzled", t < PUZZLED4 ? ROBOT4 : PUZZLED4);
    }

    /** His head, knocked off him (HEADOFF; 2026-12-22, the user: "have the Troll knock off its head and thats the thing that rolls, not the entire mob"): over in an arc, down the room at ten of them, straight through. */
    private static Act bowlhead(float t) {
        float u = t - HEADOFF;
        boolean here = u >= 0 && t < cut(EYE4);
        double r = 0.58 * BOWLDER_K, v = Mth.clamp((u - 25) / 20, 0, 1), x = 21.0 - 0.36 * Math.min(u, 25) - 2.0 * v * (2 - v), y = u < 7 ? Mth.lerp(u / 7, 1.95, r) + 0.9 * (u / 7) * (1 - u / 7) : r + 0.35 * Math.max(0, Math.sin(Math.PI * (u - 7) / 5)) * (u < 12 ? 1 : 0);
        return new Act(new Vec3(x, Y + y, 585.2), 90F, 0F, 0F, here, "head", HEADOFF, 0F, (float) ((21.0 - x) / 11 * 1440), 0F, 1F, 0F);
    }

    /** What is left of him: stood there; feeling for it. */
    private static Act bowlder(float t) {
        S rest = new S(SHUT, f(30.4, 588.0), 60);
        if (t < BOWL4 - 4 || t >= cut(EYE4)) return by(t, rest);
        if (t >= cut(STRIKE + 18)) return Act.still(f(17.4, 587.3), (float) (90 + 35 * smooth(ramp(t, STRIKE + 18, STRIKE + 50))), true).doing("headless", HEADOFF); // (gone looking, the wrong way)
        return Act.still(f(21.4, 585.2), 90F, true).doing(t < HEADOFF ? "" : "headless", HEADOFF);
    }

    /** One of the ten: stood there; knocked up and away; sat where it lands. */
    private static Act pin(int i, float t) {
        boolean here = t >= BOWL4 - 4 && t < EYE4;
        Vec3 at = PINS[i];
        float hit = STRIKE + (float) ((12.4 - at.x) / 0.36 * 0.6);
        if (!here || t < hit) return Act.still(at, -90F, here).doing("cheer", BOWL4 + i * 3);
        double d = Math.min(t - hit, 22), dz = at.z - 585.2, side = 0.15 * dz + (dz > 0.1 || dz > -0.1 && i == 0 ? 1.15 : -1.15) + 0.2 * (rnd(i, 90) - 0.5), away = 0.05 + 0.05 * rnd(i, 91); // (out of the lane, either side)
        Vec3 p = at.add(-away * d, Math.max(0, 0.36 * d - 0.0164 * d * d), side * 0.085 * d);
        return new Act(p, -90F, 0F, 0F, true, "scream", hit, 0F, (float) (d < 22 ? -330 * d / 22 : -330 - 30), 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ the crowd

    /** A hash in [0, 1) of a number and a salt. */
    private static double rnd(int i, int salt) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Distance from a point to a segment, on the floor. */
    private static double toSegment(Vec3 p, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, l = dx * dx + dz * dz;
        double u = l < 1e-9 ? 0 : Mth.clamp(((p.x - a.x) * dx + (p.z - a.z) * dz) / l, 0, 1);
        return Math.hypot(p.x - (a.x + u * dx), p.z - (a.z + u * dz));
    }

    /** Clear of a way across the floor by this much. */
    private static double clearOf(Vec3 p, Vec3[] way) {
        double d = 1e9;
        for (int i = 1; i < way.length; i++) d = Math.min(d, toSegment(p, way[i - 1], way[i]));
        return d;
    }

    /** Free floor: in the room, off the bar, the stage, backstage, the fireplace and the furniture. */
    private static boolean floor(double x, double z, double r) { return open(x, z, r) && off(x, z, r, 11.7, 566.0, 15.9, 574.4) && off(x, z, r, 11.4, 574.4, 17.8, 582.8); }

    private static boolean off(double x, double z, double r, double x0, double z0, double x1, double z1) { return !(x + r > x0 && x - r < x1 && z + r > z0 && z - r < z1); }

    /** The same, with nothing kept free from the doors to the middle of the room but the mat and the table there: that floor is somebody's only now and then. */
    private static boolean open(double x, double z, double r) {
        if (x - r < -9.4 || x + r > 36.6 || z - r < 567.4 || z + r > 599.7) return false;
        if (z - r < 573.2 && x + r > 17.0) return false;                         // the bar and the stools in front of it
        if (x + r > 30.4 && z + r > 589.4) return false;                         // backstage
        if (x - r < -6.8 && z + r > 575.0 && z - r < 581.4) return false;        // the hearth
        double[][] boxes = {{9.4, 566.0, 10.6, 570.0}, {16.4, 566.0, 17.6, 570.0}, {-2.8, 587.9, 0.8, 591.3}, {3.4, 589.8, 7.0, 595.0}, {11.4, 566.0, 16.0, 569.2}, {13.2, 575.4, 16.2, 578.4}, {2.4, 571.4, 9.8, 579.2}, {-9.4, 566.0, -4.0, 570.6}, {-8.2, 583.2, 1.2, 585.8}, {-8.6, 587.8, -6.6, 594.2}, {0.5, 579.7, 6.6, 581.3}, {30.4, 578.0, 37.0, 585.2}, {24.8, 585.4, 26.2, 586.6}, {-4.6, 567.0, -1.0, 569.0}};
        for (double[] b : boxes) if (x + r > b[0] && x - r < b[2] && z + r > b[1] && z - r < b[3]) return false;
        return true;
    }

    private record Spot(Vec3 at, double r) {}

    /** Packs the floor: a jittered grid, each spot kept if the floor is free there and clear of everybody else in it. Who of them is in a shot is decided shot by shot ({@link #inShot}). */
    private static void crowd() {
        List<Spot> taken = new ArrayList<>();
        int n = 0;
        // right up against the stage, shoulder to shoulder, the small ones (2026-12-22, the user: "add more mobs closer to the stage"): nobody the back rows cannot see over
        List<Kind> small = new ArrayList<>();
        for (Kind k : KINDS) { double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h); if (b[2] < 1.62 && Math.max(b[0], b[1]) < 0.75) small.add(k); }
        for (double z = 599.2; z > 587.4; z -= z > 595.6 ? 0.82 : 0.98)
            for (double x = -8.8; x < 30.2; x += z > 595.6 ? 0.8 : 0.98, n++)
                // (whoever fits there: the first of a few it is offered)
                for (int k = 0; k < (z > 595.6 ? 7 : 2); k++) {
                    Kind kind = small.get((int) (rnd(n * 7 + k, 1) * small.size()));
                    double[] b = MobSizes.of(kind.id, kind.hw, kind.hw, kind.h);
                    double r = Math.max(b[0], b[1]);
                    Vec3 p = f(x + (rnd(n, 2) - 0.5) * 0.3, Math.min(z, 599.65 - r) + (rnd(n, 3) - 0.5) * 0.2);
                    boolean ok = floor(p.x, p.z, r - 0.1);
                    for (Spot s : taken) if (Math.max(Math.abs(s.at.x - p.x), Math.abs(s.at.z - p.z)) < (r + s.r) * 0.92) { ok = false; break; }
                    if (!ok) continue;
                    taken.add(new Spot(p, r));
                    extra(CROWD.size(), kind, p, r, b[2]);
                    break;
                }
        // then his own way through them, and from the doors to the middle of the room: they make way shot by shot for whoever is there, and stand there the rest of the evening
        for (int pass = 0; pass < 2; pass++) for (double z = 568.4; z < 599; z += 1.22)
            for (double x = -8.6; x < 36.4; x += 1.22, n++) {
                Kind k = KINDS[(int) (rnd(n, 1) * KINDS.length)];
                Vec3 p = f(x + (rnd(n, 2) - 0.5) * 0.7, z + (rnd(n, 3) - 0.5) * 0.7);
                double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
                double r = Math.max(b[0], b[1]);
                // the pit before the stage: nobody the back rows cannot see over
                if (p.z > 587 && b[2] > 2.5) continue;
                if (!(pass == 0 ? floor(p.x, p.z, r) : open(p.x, p.z, r)) || pass == 0 && clearOf(p, HIS_WAY) < r + 1.0 || clearOf(p, SLIMES_WAY) < r + 0.6) continue;
                boolean ok = true;
                // bodies are boxes: kept apart along both axes, not only by distance
                for (Spot s : taken) if (Math.max(Math.abs(s.at.x - p.x), Math.abs(s.at.z - p.z)) < r + s.r + 0.12) { ok = false; break; }
                if (!ok) continue;
                taken.add(new Spot(p, r));
                extra(CROWD.size(), k, p, r, b[2]);
            }
    }

    /** One of the crowd: turned to whoever is nearest (talking), looking at him as he goes by; to the stage once it begins; pressed up against the walls for the slime. */
    private static void extra(int i, Kind k, Vec3 at, double r, double h) {
        String name = "crowd" + i;
        CROWD.add(name);
        float yaw = (float) (rnd(i, 6) * 360 - 180);
        double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
        // out of the bowling lane while there is bowling
        boolean lane = Math.abs(at.z - 585.2) < r + 2.2 && at.x > 3 && at.x < 25;
        float bowl = cut(BOWL4), bowled = cut(EYE4);
        // and out of the place Helvar stands from then on
        boolean his = Math.abs(at.x + 1.0) < r + 0.75 && Math.abs(at.z - 589.6) < r + 0.75;
        CAST.add(new Who(name, k.id, k.fallback, 1F, b[0], b[1], b[2], 0, t -> {
            double turn = smooth(ramp(t, (float) (WIDE4 + 40 + 14 * rnd(i, 9)), (float) (WIDE4 + 60 + 14 * rnd(i, 9))));
            float front = OfrendaBlocking.yawTo(at, MIC) + (float) (14 * rnd(i, 10) - 7);
            // the roadie's mic stand; then what is behind the doors: every head in the room goes round
            double mic = 1 - ramp(t, (float) (WISPS - 6 + 20 * rnd(i, 11)), (float) (WISPS + 6 + 20 * rnd(i, 11))), door = OfrendaBlocking.Cam01.window(t, (float) (BOOM + 4 + 14 * rnd(i, 12)), (float) (BOOM + 14 + 14 * rnd(i, 12)), (float) (SLIME_SIP + 20 * rnd(i, 13)), (float) (SLIME_SIP + 14 + 20 * rnd(i, 13)));
            float way = Mth.rotLerp((float) Math.max(turn, t < WISPS + 26 ? smooth(mic) : 0), yaw, front);
            return look(Act.still(at, Mth.rotLerp((float) door, way, OfrendaBlocking.yawTo(at, DOORS)), on(t) && !(lane && t >= bowl && t < bowled) && !(his && t >= bowl) && inShot(i, at, r, h, t)), t, 4.5);
        }));
    }

    /** Which of the crowd each shot leaves out, worked out from the shots themselves the first time it is asked: whoever stands at the lens, between it and what it is of, or where
     *  one of the cast is for as long as it lasts. They are never seen to go: only across a cut. */
    private static java.util.Map<Integer, java.util.BitSet> hidden;

    private static boolean inShot(int i, Vec3 at, double r, double h, float t) {
        int k = com.groid.papon.finale.client.OfrendaCamera.index(t);
        java.util.BitSet b;
        synchronized (CROWD) {
            if (hidden == null) hidden = new java.util.HashMap<>();
            b = hidden.computeIfAbsent(k, n -> clear(com.groid.papon.finale.client.OfrendaCamera.lines(n)));
        }
        return !b.get(i);
    }

    /** A shot's, worked out before it is on (client/Ahead). */
    public static void ready(int take) {
        var k = com.groid.papon.finale.client.OfrendaCamera.all().get(take);
        inShot(0, Vec3.ZERO, 0, 0, k.from() + 0.5F);
        if (CLEAR.containsKey(k.name())) for (Who w : CAST) for (float t : new float[]{k.from() + 0.5F, k.to() - 0.5F}) { Act a = w.at().apply(t); if (a.shown()) cleared(w.name(), a.at(), t); }
    }

    /** {@code lines}: eye and subject pairs of a shot, then its first and last tick (x, y of the last entry). */
    private static java.util.BitSet clear(List<Vec3[]> lines) {
        java.util.BitSet out = new java.util.BitSet();
        Vec3 span = lines.get(lines.size() - 1)[0];
        List<Spot> cast = new ArrayList<>();
        for (Who w : CAST) {
            if (w.name().startsWith("crowd")) break;
            for (int s = 0; s <= 16; s++) {
                Act a = w.act((float) (span.x + (span.y - span.x) * s / 16.0));
                if (!a.shown() || a.at().y > Y + 1.5 || a.size() > 3) continue;
                double[] off = MobSizes.offset(w.id(), a.yaw(), w.scale() * a.size());
                cast.add(new Spot(a.at().add(off[0], 0, off[1]), Math.max(w.hx(), w.hz()) * w.scale() * a.size()));
            }
        }
        for (float s = (float) span.x; s <= span.y; s += 2) { OfrendaBlocking.Pose g = OfrendaBlocking.ghost(s); if (g.shown() && g.at().y < Y + 1.6) cast.add(new Spot(g.at(), 1.0)); }
        for (Ghosts.G g : Ghosts.G.values()) for (int s = 0; s <= 8; s++) { float t = (float) (span.x + (span.y - span.x) * s / 8.0); if (Ghosts.shown(g, t) && Ghosts.feet(g, t).y < Y + 1.5) cast.add(new Spot(Ghosts.feet(g, t), 0.55)); }
        int i = 0;
        for (Who w : CAST) {
            if (!w.name().startsWith("crowd")) continue;
            Vec3 p = w.at().apply(-1F).at();
            double r = Math.max(w.hx(), w.hz());
            boolean gone = false;
            for (Spot q : cast) if (Math.max(Math.abs(q.at.x - p.x), Math.abs(q.at.z - p.z)) < r + q.r + 0.35) { gone = true; break; }
            for (int n = 0; n < lines.size() - 1 && !gone; n++) {
                Vec3 e = lines.get(n)[0], m = lines.get(n)[1];
                // (arms up while the band plays: over their heads in a near shot)
                double top = Y + w.h() + (span.x >= SONG && e.distanceTo(m) < 10 ? 0.9 : 0);
                if (Math.hypot(e.x - p.x, e.z - p.z) < r + 1.3 && e.y < top + 1.2) { gone = true; break; }
                // over their head? how high the line is where it passes them
                double dx = m.x - e.x, dz = m.z - e.z, l = dx * dx + dz * dz, u = l < 1e-6 ? 0 : Mth.clamp(((p.x - e.x) * dx + (p.z - e.z) * dz) / l, 0, 1);
                // (legs may be covered: a crowd is in front of people; faces and chests may not)
                if (u < 0.97 && Math.hypot(p.x - e.x - u * dx, p.z - e.z - u * dz) < r + 0.5 * u + 0.1 && e.y + (m.y - e.y) * u - 0.45 * u < top) gone = true;
            }
            if (gone) out.set(i);
            i++;
        }
        return out;
    }

    // ------------------------------------------------------------------ the rest of them

    /** The girls: on their stools, chatting; turned to him; a look at each other, the pat; off with Orion. The first of them comes back for him. */
    private static Act girl(int i, float t) {
        Vec3 seat = i == 0 ? GIRL1 : GIRL2;
        if (t >= TAP - 40) {
            // to his left hand side, from behind: a tap on his shoulder, a hand held out, and they dance
            if (i == 1) return Act.still(seat, 180F, false);
            double in = smooth(ramp(t, TAP - 30, TAP - 2));
            Vec3 at = f(14.8, 587.6).lerp(f(13.35, 585.2), in);
            if (t < FORME + 26) return anim(new Act(at, (float) Mth.lerp(in, 150, 90), 0F, 0F, on(t), "", 0F, in > 0 && in < 1 ? 0.1F : 0F, 0F, 0F, 1F, 0F), t < TAP - 2 ? "m_walk" : "m_pity", t < TAP - 2 ? TAP - 40 : TAP - 2);
            return anim(Act.still(at, 90F, on(t)), "m_conga", FORME + 26);
        }
        if (t >= TAKEN - 4 + i * AFTER) {
            Act w = along(GIRL_P[i], t, on(t) && t < DARK4);
            return anim(w, w.walk() > 0.02 ? "m_walk" : "m_idle", w.walk() > 0.02 ? TAKEN - 4 + i * AFTER : TAKEN + 100);
        }
        Act a = Act.still(seat, 180F, on(t));
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(seat, him) - 180F);
        double turned = OfrendaBlocking.Cam01.window(t, HOLA + 20, HOLA + 30, TAKEN - 14, TAKEN - 8), each = OfrendaBlocking.Cam01.window(t, PAT_HAND - 30, PAT_HAND - 24, PAT_HAND - 12, PAT_HAND - 6);
        // before him: turned to each other, chatting
        double chat = 1 - smooth(ramp(t, HOLA - 10, HOLA + 10));
        a = a.head((float) (-Mth.clamp(to, -70, 70) * turned + (i == 0 ? -50 : 50) * Math.max(each, chat)), 0F);
        return anim(a, i == 0 && t >= PAT_HAND - 6 && t < PAT_HAND + 30 ? "m_pity" : "m_perch", i == 0 && t >= PAT_HAND - 6 ? PAT_HAND - 6 : SHUT);
    }

    /** One of the horn section: where he stands. "horn": he is finale/Horns' own rig, not the band's (client/LineCast and the animatic leave him out). */
    private static Act horn(double x, double z, float t) {
        Act a = Act.still(new Vec3(x, Y + 2, z), 180F, t >= ANN_MEX - 6 && t < END);
        return new Act(a.at(), a.yaw(), 0F, 0F, a.shown(), "horn", 0F, 0F, 0F, 0F, 1F, 0F);
    }

    /** The maestro (MAESTRO): a few steps off in the crowd, the only one with his back to the stage; at him, through him, and round before the doors. (Everything his body does is his clip's.) */
    private static final Vec3 MAESTRO_BY = f(11.6, 576.0), MAESTRO_TO = f(14.0, 567.75);

    private static Act maestro(float t) {
        double u = ramp(t, MAESTRO + 38, MAESTRO + 58), run = u < 0.8 ? u / 0.9 : 1 - Math.pow((1 - u) / 0.2, 2) / 9;
        Vec3 at = MAESTRO_BY.lerp(MAESTRO_TO, Mth.clamp(run, 0, 1));
        float north = yaw(MAESTRO_BY, MAESTRO_TO), him = north + Mth.wrapDegrees(yaw(MAESTRO_TO, LOVE_MARK) - north);
        return new Act(at, Mth.lerp((float) smooth(ramp(t, MAESTRO + 72, MAESTRO + 86)), north, him), 0F, 0F, t >= MAESTRO - 2 && t < WISPS, "maestro", MAESTRO, u > 0 && u < 1 ? 0.4F : 0F, 0F, 0F, 1F, 0F);
    }

    /** The band member who fetched him, inside (Rope's from SHUT on): at the mic calling for him, the card handed over, then up with his saxophone. */
    static Act trumpeter(float t) {
        Vec3 by = new Vec3(12.3, Y + 2, 603.0), side = new Vec3(11.2, Y + 2, 603.6);
        if (t < MICCALL - 20) return Act.still(side, 180F, false);
        if (t < ANN_MEX - 6) {
            double off = smooth(ramp(t, WIDE4 + 10, WIDE4 + 34));
            Vec3 at = by.lerp(side, off);
            double in = OfrendaBlocking.Cam01.window(t, CARD4 - 6, CARD4 + 6, CARD4 + 22, CARD4 + 34);
            Act a = Act.still(at.add(0.35 * in, 0, 0), 180F - 70F * (float) in, on(t));
            return anim(a, t < MICCALL + 50 ? "wave" : "", t < MICCALL + 50 ? MICCALL - 2 : WIDE4);
        }
        Act p = pictured("trumpeter", t);
        return p != null ? p.doing("horn", LENS) : horn(2.5, 603.3, t);
    }

    // ------------------------------------------------------------------ his eyes

    private static Vec3 at(String name, float t, double up) {
        Who w = Rope.who(name);
        Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * up, 0);
    }

    /** Where he looks (OfrendaFace): the mic, whoever he greets, the room, the card, the four, the girls, Ignis. */
    static Vec3 eyes(float t, Vec3 camera) {
        if (t >= MAESTRO + 30 && t < WISPS) return Rope.who("maestro").act(t).at().add(0, 1.7, 0);
        if (t >= ROADIE && t < WISPS) return MIC.add(0, 1.2, 0);
        if (t >= SUN && t < MICCALL + 6) return FAN_AT.add(0, 2.2, 0);
        if (t >= MICCALL + 6 && t < WIDE4 + 70) return MIC.add(0, 1.2, 0);
        if (t >= SOFT - 6 && t < GROIDS - 4) return Wisps.at(Wisps.W.PURPLE, t).lerp(Wisps.at(Wisps.W.RED, t), 0.5);
        if (t >= CARD4 && t < SOFT) return Card.at(t) != null ? Card.at(t).at() : OfrendaBlocking.ghost(t).local(1.05, 0.42, 1.12);
        if (t >= GROIDS && t < DIM) return new Vec3(13.5 + 7 * Math.sin(t * 0.05), Y + 1.6, 590);
        if (t >= BACK4 + 10 && t < ANN_GO - 10) return Ghosts.mid(Ghosts.G.FAST, t);
        if (t >= DIM && t < SONG) return t >= ANN_MELVIN ? MIC.add(0, 1.4, 0.8) : t >= ANN_BLIND ? Band.feet(Band.P.BLIND, IN_BLIND).add(0, 1.4, 0) : t >= ANN_ZERO ? Band.feet(Band.P.ZERO, IN_ZERO).add(0, 1.4, 0) : Band.KIT.add(0, 1.6, 0);
        if (t >= HOLA - 24 && t < TAKEN + 30) return at(t < TAKEN ? "girl1" : "orion", t, 0.8);
        if (t >= TAKEN + 30 && t < CLAP) return HIS_SPOT.add(0, -0.2, 0);
        if (t >= DRINKS - 4 && t < LIFT) return HIS_SPOT.add(0, 0.2, 0);
        if (t >= NOTABLE - 24 && t < NOTABLE) return hand(t).add(0, 0.2, 0);
        if (t >= CLAP && t < GOES) return Show.ignisHead(t);
        if (t >= AIR4 && t < DARK4) return Band.mid(Band.P.BLIND, t);
        if (t >= RIDE4 && t < CHORUS3) return camera;
        if (t >= TAP && t < SQUEEZE - 2) return at("girl1", t, 0.75);
        return camera;
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
}
