package com.groid.papon.finale;

import com.groid.papon.finale.OfrendaBlocking.Van;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act II's blocking, "the road" (docs/FINALE.md §6): pure functions of scene time, as {@link OfrendaBlocking} (which hands the van over
 * to {@link #van} from {@link Ofrenda#ROAD}). The van's drive is a speed profile per stretch, each solved so the van is exactly at the
 * set's marks ({@link FinaleSet}: the pig, the stall, the crest, the venue) when the clock says, however long his recorded lines are;
 * La Mano carries it between the stall and the crest. The pig, its ghost and the hand are here too.
 */
public final class Road {
    /** (2026-12-18, the user: Act II "doesnt even fit together") On the road the ghost van is his size (his ghost is x1.3: in the
     *  plain van his head stood out of its roof); Act I's van is the plain one, and the cut to the road hides the change. */
    // (2026-12-18, the user: "Papon's size isn't the same in act 1 and 2", then, at Act I's van size, "he's clipping through the car
    // and the pig too") one van, his size, in both acts (OfrendaBlocking.Van's default)
    public static final float VAN_SCALE = OfrendaBlocking.GHOST_SCALE;

    private Road() {}

    private static final int T0 = ROAD, N = END - ROAD + 2;
    /** Distance down the road (z) and speed (blocks a tick), a tick at a time from ROAD. */
    private static final double[] S = new double[N], V = new double[N];

    /** Where the van is set down by the hand, on the crest, a little off the middle of the road (as it came). */
    private static final double SET_X = FinaleSet.ROAD_X;
    /** How high the hand carries it over the hill. */
    private static final double LIFT = 11;

    private static final double S0 = FinaleSet.PARKING.z + OfrendaBlocking.rolled(ROAD - DRIVE);

    static {
        // down to the pig: the van slows from the lot's cruise and crawls on, through the pig (THROUGH) without braking: then the brake
        double x = stretch(ROAD, THROUGH, FinaleSet.Z_PIG - S0, new double[][]{{ROAD, OfrendaBlocking.CRUISE, 0}, {ROAD + 30, 0, 1}, {THROUGH, 0, 1}});
        stretch(THROUGH, STOP, Double.NaN, new double[][]{{THROUGH, x, 0}, {THROUGH + 8, x, 0}, {STOP, 0, 0}});
        integrate();
        // off again with the pig's ghost aboard, from wherever it stopped; up the hill the engine coughs, and dies at the stall
        stretch(GO, STALL, FinaleSet.Z_STALL - S[GO - T0], new double[][]{{GO, 0, 0}, {GO + 40, 0, 1}, {ECTO, 0, 1}, {ECTO + 14, 0, 0.55},
                {ECTO + 20, 0, 0.8}, {ECTO + 30, 0, 0.4}, {ECTO + 36, 0, 0.6}, {ECTO + 48, 0, 0.25}, {STALL, 0, 0}});
        // it rolls back a little
        stretch(STALL, STALL + 30, Double.NaN, new double[][]{{STALL, 0, 0}, {STALL + 14, -0.05, 0}, {STALL + 30, 0, 0}});
        // flicked from the crest: off like a shot, slowing to a stop at the venue
        stretch(FLING, STOP2, FinaleSet.Z_STOP2 - FinaleSet.Z_SET, new double[][]{{FLING, 0, 1}, {FLING + 4, 0, 0.96}, {STOP2, 0, 0}});
        // and it coasts into the lot, to a stop beside the Skyline (Act III)
        stretch(COAST, PARKED, FinaleSet.Z_PARK - FinaleSet.Z_STOP2, new double[][]{{COAST, 0, 0}, {COAST + 24, 0, 1}, {PARKED - 30, 0, 1}, {PARKED, 0, 0}});
        integrate();
    }

    /** S from V; it is on the crest where the hand set it (SET), and coasts from where the flick stopped it. */
    private static void integrate() {
        S[0] = S0;
        for (int i = 1; i < N; i++) {
            int t = T0 + i;
            S[i] = S[i - 1] + 0.5 * (V[i - 1] + V[i]);
            if (t == SET) S[i] = FinaleSet.Z_SET;
            if (t == COAST) S[i] = FinaleSet.Z_STOP2;
        }
    }

    /** Fills V over [t0, t1] from keys {t, a, b} (a + b * X blocks a tick, linear between), X solved so the van covers {@code dist}
     *  (NaN: X = 0, the keys' a only). Returns X. */
    private static double stretch(int t0, int t1, double dist, double[][] keys) {
        double a = 0, b = 0;
        double[] va = new double[t1 - t0 + 1], vb = new double[t1 - t0 + 1];
        for (int t = t0; t <= t1; t++) {
            int j = 0;
            while (j < keys.length - 2 && keys[j + 1][0] <= t) j++;
            double[] p = keys[j], q = keys[Math.min(j + 1, keys.length - 1)];
            double u = q[0] > p[0] ? Mth.clamp((t - p[0]) / (q[0] - p[0]), 0, 1) : 0;
            va[t - t0] = Mth.lerp(u, p[1], q[1]);
            vb[t - t0] = Mth.lerp(u, p[2], q[2]);
        }
        for (int i = 0; i < va.length - 1; i++) {
            a += 0.5 * (va[i] + va[i + 1]);
            b += 0.5 * (vb[i] + vb[i + 1]);
        }
        double x = Double.isNaN(dist) || b == 0 ? 0 : (dist - a) / b;
        for (int t = t0; t <= t1; t++) V[t - T0] = va[t - t0] + vb[t - t0] * x;
        return x;
    }

    private static double table(double[] a, float t) {
        float u = Mth.clamp(t - T0, 0, N - 1.001F);
        int i = (int) u;
        return Mth.lerp(u - i, a[i], a[i + 1]);
    }

    /** How far down the road the van is driven (z), and its speed. */
    public static double along(float t) { return table(S, t); }

    public static double speed(float t) { return table(V, t); }

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    /** Off the road's middle: eyes shut for the big finish, the van drifts right onto the pig; he straightens it once he is off again. */
    public static double drift(float t) {
        return -0.9 * ramp(t, SINGALONG + 40, PIG_SEEN + 6) * (1 - ramp(t, GO + 10, GO + 70));
    }

    /** Carried by La Mano: 0 before it lifts, 1 up at the top, back to 0 as it is set down; and how far along the carry it is. */
    public static boolean carried(float t) { return t >= GRAB && t < SET; }

    /** The van flung by the flick (the simulator lets it move twice as fast as anything else). */
    public static boolean flung(float t) { return t >= FLING && t < STOP2; }

    /** Where it was when the hand took it. */
    private static Vec3 grabbedAt() { return drive(GRAB); }

    /** The van driven (not carried): on the ground, on the road, nose down it. */
    private static Vec3 drive(float t) {
        double z = along(t);
        double x = (t >= SET ? SET_X : FinaleSet.ROAD_X + drift(t));
        return new Vec3(x, FinaleSet.ground(z), z);
    }

    public static Van van(float t) {
        Vec3 at;
        float yaw = 0F, pitch, roll = 0F;
        double sp = speed(t);
        if (carried(t)) {
            Vec3 a = grabbedAt(), b = new Vec3(SET_X, FinaleSet.ground(FinaleSet.Z_SET), FinaleSet.Z_SET);
            double up = ramp(t, GRAB, GRAB + LIFT_T) * (1 - ramp(t, SET - 20, SET));
            double along = ramp(t, GRAB + LIFT_T - 8, SET - 14);
            Vec3 flat = a.lerp(b, along);
            // swinging from the hand's grip as it goes: nose down, rocking side to side
            at = new Vec3(flat.x, Mth.lerp(along, a.y, b.y) + LIFT * up + 0.3 * Math.sin((t - GRAB) * 0.21) * up, flat.z);
            double hill = Math.atan(FinaleSet.slope(at.z)) * Mth.RAD_TO_DEG;
            pitch = (float) (hill * (1 - up) - 9 * up + 4 * Math.sin((t - GRAB) * 0.17) * up);
            roll = (float) (7 * Math.sin((t - GRAB) * 0.13) * up);
            yaw = (float) (6 * Math.sin((t - GRAB) * 0.09) * up);
            sp = 0;
        } else {
            at = drive(t);
            Vec3 ahead = drive(t + 1), behind = drive(t - 1);
            double dz = ahead.z - behind.z, dx = ahead.x - behind.x;
            if (Math.abs(dz) > 0.02) yaw = (float) (Math.atan2(-dx, Math.abs(dz)) * Mth.RAD_TO_DEG);
            pitch = (float) (Math.atan(FinaleSet.slope(at.z)) * Mth.RAD_TO_DEG);
            // the stall: it shudders as it dies; the set-down: a bounce
            if (t >= ECTO && t < STALL + 4) pitch += (float) (0.35 * Math.sin(t * 0.9) * (1 - ramp(t, STALL, STALL + 4)));
            if (t >= SET && t < SET + 10) at = at.add(0, 0.18 * Math.sin((t - SET) / 10.0 * Math.PI) * (1 - (t - SET) / 10.0), 0);
            // parked: it rocks to a stop, and shudders as the engine dies
            if (t >= PARKED && t < PARKED + 14) pitch -= (float) (1.6 * Math.sin((t - PARKED) / 14.0 * Math.PI * 2) * (1 - (t - PARKED) / 14.0));
            if (t >= KEY_OFF && t < KEY_OFF + 12) roll += (float) (1.2 * Math.sin((t - KEY_OFF) * 2.1) * (1 - (t - KEY_OFF) / 12.0));
            // the flick lifts its nose, the stop dips it
            if (flung(t)) pitch += (float) (6 * (1 - ramp(t, FLING, FLING + 14)) - 5 * OfrendaBlocking.Cam01.window(t, STOP2 - 16, STOP2 - 8, STOP2 - 2, STOP2 + 8));
        }
        double rolled = OfrendaBlocking.rolled(ROAD - DRIVE) + (along(t) - along(T0));
        boolean engine = !(t >= STALL && t < GRAB) && !(t >= STOP2 + 20 && t < COAST) && t < KEY_OFF;
        return new Van(at, yaw, rolled, engine, Math.max(0, t - START), sp, 1F, pitch, roll, VAN_SCALE);
    }

    // ------------------------------------------------------------------ him at the wheel

    /** His turn in his seat (degrees, + to his right): out of his window to look back at the pig, to the mirror, to the pig's ghost,
     *  out at the rumble, at the hand. */
    public static float turn(float t) {
        if (t < ROAD) return 0F;
        double y = 0;
        y += -140 * OfrendaBlocking.Cam01.window(t, SORRY - 8, SORRY + 4, DELICIOUS + len2("finale_delicious", 52), DELICIOUS + len2("finale_delicious", 52) + 12);
        y += 22 * OfrendaBlocking.Cam01.window(t, MIRROR + 2, MIRROR + 12, HONESTLY - 10, HONESTLY - 2);
        y += 70 * OfrendaBlocking.Cam01.window(t, HONESTLY - 2, HONESTLY + 6, IKNOW + 4, IKNOW + 14);
        y += -55 * OfrendaBlocking.Cam01.window(t, GIGANTE - 4, GIGANTE + 4, HAND - 2, HAND + 4);
        y += -80 * OfrendaBlocking.Cam01.window(t, HAND - 2, HAND + 6, GRAB - 4, GRAB + 6);
        return (float) y;
    }

    /** How far he leans out of his window (blocks, toward it). */
    public static double lean(float t) {
        if (t < ROAD) return 0;
        return 0.3 * OfrendaBlocking.Cam01.window(t, SORRY - 8, SORRY + 4, DELICIOUS - 6, DELICIOUS + 4);
    }

    private static int len2(String id, int fallback) { return com.groid.papon.boss.VoiceLines.ticks(id, fallback); }

    // ------------------------------------------------------------------ the pig and its ghost

    /** A small actor: feet at {@code at}, facing {@code yaw}, over on its side by {@code roll} degrees, there or not. */
    public record Critter(Vec3 at, float yaw, float roll, boolean shown, float pitch, float headYaw, float headPitch) {
        /** pitch: + is nose up, about its rump ({@link #RUMP_BACK}, {@link #RUMP_UP}): the pig's ghost sits up on its seat like a passenger.
         *  headYaw: its head turned (+ to its left, toward him), headPitch: + nods its snout down (as a mob's head pitch). */
        public Critter(Vec3 at, float yaw, float roll, boolean shown, float pitch) { this(at, yaw, roll, shown, pitch, 0F, 0F); }

        public Critter(Vec3 at, float yaw, float roll, boolean shown) { this(at, yaw, roll, shown, 0F); }
    }

    /** A pig's rump (the bottom back edge of its body) behind and above its feet: what it sits on when it pitches up. */
    public static final double RUMP_BACK = 0.5, RUMP_UP = 0.375;
    /** How far up it sits: its back against the seat's back, its head level over the dash. */
    private static final float SIT_UP = 68F;

    /** Where the pig is thrown to: the west verge, a little up the road. */
    public static final Vec3 PIG_LAND = FinaleSet.PIG.add(-4.6, 0, 3.4);
    /** Where it wanders in from (the west verge, behind where it stops). */
    private static final Vec3 PIG_FROM = FinaleSet.PIG.add(-6.0, 0, -1.6);

    /**
     * The pig (2026-12-18, the user: "the pig is awkward"): it wanders in off the west verge and into the road, stops, turns to the
     * van's lamps (PIG_SEEN - 36..16) and freezes in them, trembling; the van hits it (THROUGH): thrown up and over onto the verge
     * (THROWN_T), tumbling a turn and a quarter onto its side, and gone in a puff where it lands (POOF).
     */
    public static Critter pig(float t) {
        boolean shown = t >= ROAD && t < POOF;
        if (t < THROUGH) {
            double w = smooth(ramp(t, PIG_SEEN - 150, PIG_SEEN - 40));
            Vec3 at = PIG_FROM.lerp(FinaleSet.PIG, w);
            float walk = OfrendaBlocking.yawTo(PIG_FROM, FinaleSet.PIG);
            float yaw = Mth.rotLerp((float) smooth(ramp(t, PIG_SEEN - 36, PIG_SEEN - 14)), walk, 180F);
            double tremble = 0.018 * Math.sin(t * 2.7) * ramp(t, PIG_SEEN + 2, PIG_SEEN + 8);
            return new Critter(at.add(tremble, 0, 0), yaw, 0F, shown);
        }
        double u = Mth.clamp((t - THROUGH) / (double) THROWN_T, 0, 1);
        // head over heels once and a half (the tilt is round its feet: lifted so its middle stays where the arc puts it), on its back
        double over = Math.PI * 3 * u;
        Vec3 at = FinaleSet.PIG.lerp(PIG_LAND, u).add(0, 2.6 * 4 * u * (1 - u) + 0.45 * (1 - Math.cos(over)), 0);
        return new Critter(at, 180F + 50F * (float) u, 0F, shown, (float) Math.toDegrees(over));
    }

    /** How far the pig has walked (its legs' phase in the animatic). */
    public static double pigWalked(float t) { return t >= THROUGH ? 0 : PIG_FROM.distanceTo(pig(t).at()); }

    /** How fast the pig moves (blocks a tick): its legs go with it. */
    public static double pigPace(float t) { return pig(t + 0.5F).at().distanceTo(pig(t - 0.5F).at()); }

    private static double smooth(double u) { return u * u * (3 - 2 * u); }

    /** The porkchop it leaves, on the verge where it landed (until the van is long gone). */
    public static Critter porkchop(float t) {
        return new Critter(PIG_LAND.add(0.2, 0.02, 0), 40F, 0F, t >= POOF && t < HILL);
    }

    /** The pig's ghost in the passenger seat: its feet this far over his seat's height, so that, sat up, its rump is on the cushion. */
    private static final double PIG_X = OfrendaBlocking.SEAT_X, PIG_UP = -0.07;

    private static final OfrendaBlocking.Path PIG_GHOST;

    static {
        Van v = van(STOP + 2);
        Vec3 chop = PIG_LAND.add(0.2, 0, 0), door = v.local(-1.75, 0.35, SEAT_Z()), seat = v.local(-PIG_X, OfrendaBlocking.SEAT_Y + PIG_UP, SEAT_Z() + 0.1);
        float toDoor = OfrendaBlocking.yawTo(chop, door);
        PIG_GHOST = OfrendaBlocking.Path.at(PIG_RISE, chop, 180F).move(PIG_RISE + 20, chop.add(0, 1.1, 0), 180F, OfrendaBlocking.Ease.OUT)
                .turnTo(toDoor, 8).move(PIG_SIT - 18, door.add(0, 0.4, 0), toDoor, OfrendaBlocking.Ease.INOUT).turnTo(90F, 6)
                .move(PIG_SIT, seat, 0F, OfrendaBlocking.Ease.OUT);
    }

    private static double SEAT_Z() { return OfrendaBlocking.SEAT_Z; }

    /** The pig's ghost: up out of the porkchop, over to the van, in through the passenger door, and sat beside him from PIG_SIT (it
     *  sinks through its seat while he sings, and comes back up). */
    public static Critter pigGhost(float t) {
        if (t < PIG_RISE) return new Critter(FinaleSet.PIG, 0F, 0F, false);
        // its bob: floating, it rides a slow swell; sat, it breathes (and the swell eases out as it settles, so nothing snaps)
        double swell = 0.06 * Math.sin(t * 0.2) * ramp(t, PIG_RISE + 16, PIG_RISE + 26) * (1 - ramp(t, PIG_SIT - 10, PIG_SIT + 8));
        // sitting up: the nose comes up as it settles in its seat (not a snap at PIG_SIT)
        float sit = (float) smooth(ramp(t, PIG_SIT - 10, PIG_SIT + 6));
        // its head stays level as it sits up (it looks where it is going, then out of the windscreen)
        if (t < PIG_SIT) return new Critter(PIG_GHOST.at(t).add(0, swell, 0), PIG_GHOST.yaw(t), 0F, true, SIT_UP * sit, 0F, SIT_UP * sit);
        Van v = OfrendaBlocking.van(t);
        double hide = 0;
        // flung: pressed back flat into its seat with him
        double back = flung(t) ? 0.15 * (1 - ramp(t, FLING, STOP2)) : 0;
        // (2026-12-18) sat up like a dog in a car, front hooves on the dash, so it shows over it in every shot of the two of them
        double up = 1 - hide / 0.75;
        // the road's bumps under it: a little jolt with the van's speed
        double bump = 0.012 * Math.sin(t * 0.6) * Math.min(1, v.speed() / OfrendaBlocking.CRUISE);
        // (2026-12-18, the user: "it's just laying down... a static object") sat up like a passenger, rump on the seat, its back to the
        // seat's back, head level and out of the windscreen; alive: it breathes, glances about, bobs to the radio, turns to him when
        // he talks to it, and puts its head up for its oink
        float toHim = (float) smooth(OfrendaBlocking.Cam01.window(t, HONESTLY - 2, HONESTLY + 8, IKNOW + 10, IKNOW + 24));
        float radio = (float) (OfrendaBlocking.Cam01.window(t, GO, GO + 20, STALL - 20, STALL) * (1 - toHim));
        float oink = (float) OfrendaBlocking.Cam01.window(t, OINK - 4, OINK, OINK + 8, OINK + 16);
        float glance = (float) (16 * Math.sin(t * 0.045) + 7 * Math.sin(t * 0.11 + 1.3)) * (1 - toHim) * (1 - oink);
        float bob = (float) (7 * Math.max(0, Math.sin(t * 0.55))) * radio;
        float lean = (float) (1.6 * Math.sin(t * 0.3)) - (flung(t) ? 20F * (float) (1 - ramp(t, FLING, STOP2)) : 0F);
        float body = (SIT_UP + lean) * (float) up * sit;
        return new Critter(v.local(-PIG_X, OfrendaBlocking.SEAT_Y + PIG_UP * up - hide + swell + bump, SEAT_Z() + 0.1 - back),
                v.yaw() + 6F * toHim, 0F, true, body, 34F * toHim + glance, body - 6F + bob - 22F * oink + 8F * toHim);
    }

    // ------------------------------------------------------------------ La Mano

    /**
     * El Gigante's hand: its wrist, the way its fingers point (yaw; palm down), how closed it is (grip 0 open .. 1 round the van), the
     * flick (0 cocked .. 1 flicked), the thumb up, and where its forearm comes up out of the ground (it wades through the hill, as in
     * the fight). Shown from HAND until it has sunk.
     */
    public record Hand(Vec3 wrist, float yaw, double grip, double flick, double thumb, Vec3 root, boolean shown) {}

    /** Where it bursts out of the field: east of the road, beside the stalled van. */
    public static final double OUT_X = FinaleSet.ROAD_X + 11;

    public static Hand hand(float t) {
        boolean shown = t >= HAND && t < SINK + 44;
        Van v = OfrendaBlocking.van(Math.max(t, GRAB - 12));
        Vec3 stall = drive(GRAB - 12);
        double g0 = FinaleSet.ground(stall.z);
        // out of the field (overshooting), up over it; across over the van; down round it; with it; off it, round behind it; the flick
        // (2026-12-18) sized to the van it lifts (his size on the road): the palm across its roof, the fingers over its far side
        Vec3 out = new Vec3(OUT_X, g0 + 9.5, stall.z - 1), over = stall.add(4.4, 7.4, 0), round = v.local(1.6, 2.55, 0);
        Vec3 w;
        float yaw = 90F;
        if (t < HAND + HAND_T) {
            double u = ramp(t, HAND, HAND + HAND_T);
            double kick = Math.sin(Math.min(1, (t - HAND) / HAND_T) * Math.PI) * 1.4;
            w = new Vec3(OUT_X, g0 - 7 + (16.5 + kick) * u, stall.z - 1);
        } else if (t < GRAB - 10) w = out.lerp(over, ramp(t, HAND + HAND_T, GRAB - 12));
        else if (t < GRAB) w = over.lerp(round, ramp(t, GRAB - 10, GRAB));
        else if (t < SET) w = round;
        else {
            Van set = OfrendaBlocking.van(SET);
            Vec3 lift = set.local(1.6, 4.6, 0), behind = set.at().add(0.3, 1.4, -10.4), after = behind.add(0, 1.4, 1.2);
            if (t < SET + 10) w = round.lerp(lift, ramp(t, SET, SET + 10));
            else if (t < FLING - 4) { w = lift.lerp(behind, ramp(t, SET + 10, FLING - 4)); yaw = (float) Mth.lerp(ramp(t, SET + 10, FLING - 4), 90, 0); }
            else if (t < SINK) { w = behind.lerp(after, ramp(t, FLING, FLING + 12)); yaw = 0F; }
            else { w = after.add(0, -(after.y - FinaleSet.ground(after.z) + 9) * ramp(t, SINK, SINK + 40), 0); yaw = 0F; }
        }
        double grip = t < GRAB - 10 ? 0 : t < SET ? ramp(t, GRAB - 4, GRAB) : 1 - ramp(t, SET, SET + 6);
        double flick = ramp(t, FLING - 1, FLING + 2);
        double thumb = OfrendaBlocking.Cam01.window(t, FLING + 10, FLING + 16, SINK - 4, SINK + 4);
        // its forearm out of the ground, a way back from the wrist (away from where its fingers point)
        Vec3 back = Vec3.directionFromRotation(0, yaw).scale(-9.0);
        Vec3 root = new Vec3(w.x + back.x, 0, w.z + back.z);
        root = new Vec3(root.x, FinaleSet.ground(root.z), root.z);
        return new Hand(w, yaw, grip, flick, thumb, root, shown);
    }
}
