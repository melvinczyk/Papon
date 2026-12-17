package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Act I's blocking: where every actor is, which way it faces, what it plays and holds, at any scene time, worked out from the
 * clock ({@link Ofrenda}) alone. Pure: no world, no entities, no randomness. The client draws its actors from it (client-only copies,
 * client/OfrendaScript), the camera aims from it (client/OfrendaCamera), and the offline simulator (src/test: OfrendaSimTest) checks
 * and films it without the game. Nothing here is ever sent over the network or ticked by the server, so what the camera aims at is
 * exactly what is drawn, on every screen.
 *
 * <p>World coordinates in {@code papon:finale} ({@link FinaleSet}): the altar's back at z 7 against the truck's shutters, its front
 * to the south (+z), the lot and the road south of it, the old van parked beside the cab at x 13.5. Yaw as Minecraft's: 0 faces
 * south (+z), 90 west, 180 north, -90 east.
 */
public final class OfrendaBlocking {
    private OfrendaBlocking() {}

    // ------------------------------------------------------------------ bodies

    /** His ghost's size (the Ascended rig, papon_ascended: 1.5 blocks to the top of his head at 1). */
    public static final float GHOST_SCALE = 1.3F;
    /** His eyes above his feet, and how far in front of his middle (the rig's face is at z -8 px). */
    public static final double GHOST_EYE = 19.5 / 16 * GHOST_SCALE, GHOST_FACE = 8.5 / 16 * GHOST_SCALE;
    /** The top of his head above his feet. */
    public static final double GHOST_TOP = 24.0 / 16 * GHOST_SCALE;
    /** He hovers this far off the ground. */
    public static final double HOVER = 0.15;

    /** A pose: feet at {@code at}, facing {@code yaw}, playing {@code clip} since scene time {@code clipFrom}, holding {@code hold}. */
    public record Pose(Vec3 at, float yaw, String clip, float clipFrom, String hold, boolean shown) {
        public Pose { if (clip == null) clip = ""; if (hold == null) hold = ""; }
        /** {@code f} in front, {@code r} to its right, {@code u} up, on its own facing. */
        public Vec3 local(double f, double r, double u) {
            Vec3 fw = Vec3.directionFromRotation(0, yaw);
            return at.add(fw.x * f - fw.z * r, u, fw.z * f + fw.x * r);
        }
    }

    // (his marks first: the mourners face them)
    /** Where he hovers in front of the altar, where he turns in to take the ticket, the truck's corner, the van's driver door. */
    public static final Vec3 HOVER_MARK = new Vec3(4.5, 64 + HOVER, 9.3), TAKE_MARK = new Vec3(4.5, 64 + HOVER, 8.86),
            CORNER_MARK = new Vec3(11.9, 64 + HOVER, 9.9), NOSE_MARK = new Vec3(16.0, 64 + HOVER, 8.2), DOOR_MARK = new Vec3(15.85, 64 + HOVER, 4.3);
    /** Out of the photo: his middle in the frame's. */
    public static final Vec3 OUT_OF_PHOTO = new Vec3(4.5, 64.3, 7.3);

    // ------------------------------------------------------------------ the mourners

    public enum Mourner {
        /** His fan from the stands, sobbing, the little flag waving limply. Drops it when he comes out. */
        FLAG(1, 66, "flag"),
        /** Brings him a plate of tacos. */
        PLATE(2, 62, "plate"),
        /** Brings him a marigold, then throws itself across the altar's step. */
        FLOWER(0, 64, "flower"),
        /** The big one, on its knees, wailing at the sky. Faints when he comes out (twice). */
        BIG(1, 78, ""),
        /** ...and the small one, honking into its hanky, crying into the big one; hides behind it. */
        SMALL(0, 48, "hanky");

        /** Hat (0 none, 1 sombrero, 2 cap), size (percent), what it carries in. */
        public final int hat, size;
        public final String prop;

        Mourner(int hat, int size, String prop) {
            this.hat = hat;
            this.size = size;
            this.prop = prop;
        }

        /** Its height standing, in blocks (the rig is 31 px to the hat's top). */
        public double height() { return size / 100.0 * 31 / 16; }
    }

    /** Where the bearers stand to lay their offerings down, and the mourners' marks round the altar. */
    public static final Vec3 PLATE_MARK = new Vec3(4.85, 64, 9.0), FLOWER_MARK = new Vec3(3.7, 64, 9.05);
    public static final Vec3 FLAG_MARK = new Vec3(2.45, 64, 9.45), BIG_MARK = new Vec3(6.55, 64, 9.75), SMALL_MARK = new Vec3(5.75, 64, 9.55);
    /** Where each lands when it jumps back from him (out of his way and his wings', clear of the cameras on him). */
    public static final Vec3 FLAG_BACK = new Vec3(1.2, 64, 11.0), FLOWER_BACK = new Vec3(2.6, 64, 11.0), PLATE_BACK = new Vec3(6.05, 64, 10.6),
            BIG_BACK = new Vec3(7.6, 64, 11.6);
    /** Where the flag lands when the one holding it jumps back. */
    public static final Vec3 DROPPED_FLAG = new Vec3(2.2, 64.03, 10.0);
    /** Where the altar's top is (what they look at as the ticket lands). */
    private static final Vec3 ALTAR_TOP = FinaleSet.PHOTO;

    private static final Path[] M_PATH = new Path[5];
    private static final Keys<String>[] M_CLIP = newKeys(5), M_HOLD = newKeys(5);
    /** After this time a mourner has run off (out of the light): not drawn. */
    private static final float[] M_GONE = new float[5];
    /** The big one's falls: when it goes down (it lies from FAINT_LANDS on), when it sits up, when it goes down again. */
    private static final float BIG_SITS = Ofrenda.WAKE + 8, BIG_SAT = Ofrenda.WAKE + 24, BIG_FALLS = Ofrenda.FAINT_AGAIN - 6;

    @SuppressWarnings("unchecked")
    private static Keys<String>[] newKeys(int n) {
        Keys<String>[] k = new Keys[n];
        for (int i = 0; i < n; i++) k[i] = new Keys<>();
        return k;
    }

    /** Walking in with the offerings, and running away screaming (blocks a tick). */
    private static final double BRING_SPEED = 0.06, RUN = 0.2;

    static {
        int flag = Mourner.FLAG.ordinal(), plate = Mourner.PLATE.ordinal(), flower = Mourner.FLOWER.ordinal(),
                big = Mourner.BIG.ordinal(), small = Mourner.SMALL.ordinal();
        float N = 180F;
        // --- the bearers walk in out of the dark and lay their offerings down; the flower's then throws itself across the altar
        Path pp = Path.at(Ofrenda.BRING, new Vec3(4.6, 64, 16.5), N).walk(PLATE_MARK, BRING_SPEED);
        float plateIn = pp.end();
        M_PATH[plate] = pp.turnTo(N, 8);
        Path fp = Path.at(Ofrenda.BRING + 12, new Vec3(3.3, 64, 16.9), N).walk(FLOWER_MARK, BRING_SPEED);
        float flowerIn = fp.end();
        M_PATH[flower] = fp.turnTo(N, 8);
        M_CLIP[plate].put(0, "mourn_walk").put(plateIn, "mourn_idle").put(Ofrenda.PLATE_PLACE, "mourn_place")
                .put(Ofrenda.PLATE_PLACE + 60, "mourn_sob").put(Ofrenda.CRESCENDO + 14, "mourn_wail");
        M_CLIP[flower].put(0, "mourn_walk").put(flowerIn, "mourn_idle").put(Ofrenda.FLOWER_PLACE, "mourn_place")
                .put(Ofrenda.DRAPE, "mourn_drape");
        M_HOLD[plate].put(0, "plate").put(Ofrenda.PLATE_DOWN, "");
        M_HOLD[flower].put(0, "flower").put(Ofrenda.FLOWER_DOWN, "");
        // --- the three already there: the flag sobbing, the big one on its knees wailing at the sky, the small one into its hanky
        M_PATH[flag] = Path.at(0, FLAG_MARK, N + 8);
        M_PATH[big] = Path.at(0, BIG_MARK, 128F);
        M_PATH[small] = Path.at(0, SMALL_MARK, -62F);
        M_CLIP[flag].put(0, "mourn_flagsob").put(Ofrenda.CRESCENDO + 5, "mourn_wail");
        M_CLIP[big].put(0, "mourn_wail").put(Ofrenda.HUG, "mourn_bawl").put(Ofrenda.CRESCENDO, "mourn_wail");
        M_CLIP[small].put(0, "mourn_sob").put(Ofrenda.HONK, "mourn_blow").put(Ofrenda.HONK + 40, "mourn_sob").put(Ofrenda.HUG, "mourn_hug")
                .put(Ofrenda.CRESCENDO + 9, "mourn_wail");
        M_HOLD[flag].put(0, "flag").put(Ofrenda.SHOCK + 5, "");
        M_HOLD[small].put(0, "hanky");
        // --- the ticket: one after another they stop dead and look up (turning to the altar), then all follow it down together
        Mourner[] order = {Mourner.FLAG, Mourner.PLATE, Mourner.FLOWER, Mourner.BIG, Mourner.SMALL};
        for (int k = 0; k < order.length; k++) {
            int i = order[k].ordinal();
            float at = Ofrenda.NOTICE + k * Ofrenda.NOTICE_GAP;
            Path p = M_PATH[i].hold(at);
            float face = yawTo(p.last(), ALTAR_TOP);
            p.turnTo(p.lastYaw() + Mth.wrapDegrees(face - p.lastYaw()), 6);
            M_CLIP[i].put(at, "mourn_notice").put(Ofrenda.TRACK, "mourn_track").put(Ofrenda.GLOW, "mourn_lean");
        }
        // --- he comes out of the photo: they jump back as one (the flag drops), and freeze, shaking; the small one behind the big one
        back(flag, FLAG_BACK);
        back(flower, FLOWER_BACK);
        back(plate, PLATE_BACK);
        back(big, BIG_BACK);
        Pose bigBack = new Pose(BIG_BACK, yawTo(BIG_BACK, HOVER_MARK), "", 0, "", true);
        Vec3 hide = bigBack.local(-0.75, 0.85, 0);
        // round the big one's front (it is jumping back across the small one's way) and in behind it
        Vec3 round = new Vec3(8.2, 64, 10.3);
        M_PATH[small].hold(Ofrenda.SHOCK).move(Ofrenda.SHOCK + Ofrenda.HOP_T, round, yawTo(round, HOVER_MARK), Ease.OUT)
                .move(Ofrenda.SHOCK + Ofrenda.HOP_T + 6, hide, yawTo(hide, HOVER_MARK), Ease.INOUT);
        for (int i = 0; i < 5; i++) {
            M_CLIP[i].put(Ofrenda.SHOCK, "mourn_shock").put(Ofrenda.SHOCK + 12, i == small ? "mourn_cower" : "mourn_tremble");
        }
        // --- the big one faints mid-bow, flat on its back; the rest run for their lives when he screams
        M_CLIP[big].put(Ofrenda.FAINT, "mourn_faint");
        run(flag, new Vec3(-1.6, 64, 11.9), new Vec3(-3.4, 64, 30));
        run(flower, new Vec3(2.9, 64, 13.2), new Vec3(3.8, 64, 30));
        run(plate, new Vec3(6.2, 64, 13.2), new Vec3(6.9, 64, 30));
        run(small, new Vec3(11.2, 64, 12.1), new Vec3(12.2, 64, 30));
        // --- the end: the engine wakes the big one, it sits up, sees the van go by with him in it, and faints again
        M_CLIP[big].put(Ofrenda.WAKE, "mourn_wake");
        M_GONE[big] = Float.MAX_VALUE;
    }

    private static void back(int i, Vec3 to) {
        Path p = M_PATH[i].hold(Ofrenda.SHOCK);
        p.move(Ofrenda.SHOCK + Ofrenda.HOP_T, to, p.lastYaw() + Mth.wrapDegrees(yawTo(to, HOVER_MARK) - p.lastYaw()), Ease.OUT);
    }

    private static void run(int i, Vec3 via, Vec3 to) {
        Path p = M_PATH[i].hold(Ofrenda.FLEE + i * 2);
        float from = p.end();
        p.walk(via, RUN).walk(to, RUN);
        M_CLIP[i].put(from, "mourn_flee");
        M_GONE[i] = p.end();
    }

    public static Pose mourner(Mourner m, float t) {
        int i = m.ordinal();
        Path p = M_PATH[i];
        return new Pose(p.at(t), p.yaw(t), M_CLIP[i].at(t), M_CLIP[i].since(t), M_HOLD[i].at(t), t < M_GONE[i]);
    }

    /** How far over the big one is, 0 standing (or kneeling) to 1 flat on its back (mourn_faint, mourn_wake: keep in step). */
    public static double down(Mourner m, float t) {
        if (m != Mourner.BIG || t < Ofrenda.FAINT) return 0;
        if (t < Ofrenda.FAINT_LANDS) return smooth((t - Ofrenda.FAINT - 8) / (Ofrenda.FAINT_LANDS - Ofrenda.FAINT - 8));
        if (t < BIG_SITS) return 1;
        if (t < BIG_SAT) return 1 - smooth((t - BIG_SITS) / (BIG_SAT - BIG_SITS));
        if (t < BIG_FALLS) return 0;
        return smooth((t - BIG_FALLS) / (Ofrenda.FAINT_AGAIN - BIG_FALLS));
    }

    private static double smooth(double u) {
        u = Mth.clamp(u, 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** The middle of a mourner's body (standing, or lying where it fell): what the camera aims at. */
    public static Vec3 chest(Mourner m, float t) {
        Pose p = mourner(m, t);
        double h = m.height(), d = down(m, t);
        return p.at().add(0, h * 0.55 * (1 - d) + 0.2 * d, 0).add(Vec3.directionFromRotation(0, p.yaw()).scale(-h * 0.45 * d));
    }

    /** The dropped flag lies on the ground. */
    public static boolean flagDropped(float t) { return t >= Ofrenda.SHOCK + 5; }

    // ------------------------------------------------------------------ him

    private static final Path G_PATH;
    private static final Keys<String> G_CLIP = new Keys<>();

    static {
        float S = 0F, N = 180F;
        Path p = Path.at(Ofrenda.RISE, OUT_OF_PHOTO, S).move(Ofrenda.RISE + 40, HOVER_MARK, S, Ease.INOUT)
                // turns in to the altar, takes the ticket's ghost, turns back out to read it
                .hold(Ofrenda.TURN_IN).move(Ofrenda.PICKUP, TAKE_MARK, N, Ease.INOUT).hold(Ofrenda.TURN_OUT)
                .move(Ofrenda.TURN_OUT + 18, HOVER_MARK, 360F, Ease.INOUT).hold(Ofrenda.CORNER);
        // along the truck's front to its corner, then turned to the van
        float atVan = yawTo(CORNER_MARK, FinaleSet.PARKING);
        p.move(Ofrenda.CORNER + Ofrenda.CORNER_T - 10, CORNER_MARK, 270F, Ease.INOUT).turnTo(atVan + 360F, 10).hold(Ofrenda.WALK);
        // round the van's nose to the driver's door, turned to it
        p.move(Ofrenda.WALK + Ofrenda.WALK_T * 0.55F, NOSE_MARK, 360F + yawTo(CORNER_MARK, NOSE_MARK), Ease.IN)
                .move(Ofrenda.WALK + Ofrenda.WALK_T - 6, DOOR_MARK, 180F, Ease.OUT).turnTo(90F, 6);
        G_PATH = p;
        G_CLIP.put(Ofrenda.RISE, "ghost_rise").put(Ofrenda.BOW, "ghost_bow").put(Ofrenda.FAINT_LANDS + 4, "ghost_hover").put(Ofrenda.PICKUP, "ghost_pickup")
                .put(Ofrenda.READ, "ghost_read").put(Ofrenda.CREDITS, "ghost_shock").put(Ofrenda.SCREAM, "ghost_scream")
                .put(Ofrenda.CALL, "ghost_call").put(Ofrenda.LOOKUP, "ghost_lookup").put(Ofrenda.FRET, "ghost_fret").put(Ofrenda.POCKETS, "ghost_pockets")
                .put(Ofrenda.REMEMBER, "ghost_remember").put(Ofrenda.CORNER, "ghost_hover").put(Ofrenda.VAN_LOOK, "ghost_sigh")
                .put(Ofrenda.WALK, "ghost_hover").put(Ofrenda.BOARD, "ghost_drive");
    }

    /** He is there (from the moment he starts to push out of the photo to the end). */
    public static boolean ghostShown(float t) { return t >= Ofrenda.RISE; }

    /** He holds the ticket's ghost. */
    public static boolean ghostHasTicket(float t) { return t >= Ofrenda.PICKUP + Ofrenda.TAKE && t < Ofrenda.POCKETS; }

    /** He sits in the van from {@link Ofrenda#BOARD}. */
    public static boolean inVan(float t) { return t >= Ofrenda.BOARD; }

    /** The driver's seat (van space: x to its left, z forward) and how high his feet are in it. */
    public static final double SEAT_X = 0.5, SEAT_Z = 0.62, SEAT_Y = 0.05;

    public static Pose ghost(float t) {
        String clip = G_CLIP.at(t);
        float since = G_CLIP.since(t);
        String hold = ghostHasTicket(t) ? "ticket" : "";
        if (inVan(t)) {
            Van v = van(t);
            return new Pose(v.local(SEAT_X, SEAT_Y, SEAT_Z), v.yaw, clip, since, hold, true);
        }
        return new Pose(G_PATH.at(t), G_PATH.yaw(t), clip, since, hold, ghostShown(t));
    }

    /** His eyes. */
    public static Vec3 face(float t) {
        Pose g = ghost(t);
        return g.local(GHOST_FACE, 0, GHOST_EYE);
    }

    /** His middle (chest height), for wider framings. */
    public static Vec3 middle(float t) {
        return ghost(t).at.add(0, GHOST_TOP * 0.55, 0);
    }

    // ------------------------------------------------------------------ the van

    /** The old van: where its base is, which way it faces, how far it has rolled (the wheels), the engine and how long it has run. */
    public record Van(Vec3 at, float yaw, double rolled, boolean engine, float engineFor, double speed) {
        /** A point in van space (x to its left, z forward, as CaravanEntity.local) in the world. */
        public Vec3 local(double x, double y, double z) {
            float r = yaw * Mth.DEG_TO_RAD;
            Vec3 f = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), l = new Vec3(Mth.cos(r), 0, Mth.sin(r));
            return at.add(f.x * z + l.x * x, y, f.z * z + l.z * x);
        }
    }

    /** It pulls away at ACCEL a tick² up to CRUISE, straight down the road (south). */
    public static final double ACCEL = 0.008, CRUISE = 0.45;

    /** How far down the road it is {@code dt} ticks after it moves off. */
    public static double rolled(float dt) {
        if (dt <= 0) return 0;
        double tTop = CRUISE / ACCEL;
        if (dt <= tTop) return 0.5 * ACCEL * dt * dt;
        return 0.5 * ACCEL * tTop * tTop + CRUISE * (dt - tTop);
    }

    public static Van van(float t) {
        float dt = t - Ofrenda.DRIVE;
        double s = rolled(dt), v = rolled(dt + 0.5F) - rolled(dt - 0.5F);
        return new Van(FinaleSet.PARKING.add(0, 0, s), 0F, s, t >= Ofrenda.START, Math.max(0, t - Ofrenda.START), v);
    }

    // ------------------------------------------------------------------ the ticket

    /** The FINALE ticket: where it is, its yaw, pitch and roll (degrees), drawn while {@code shown}. */
    public record Ticket(Vec3 at, float yaw, float pitch, float roll, boolean shown) {}

    /** Where it starts falling: out of the night south of the awning, so it drifts in under it. */
    public static final Vec3 TICKET_FROM = new Vec3(3.7, 71.6, 11.6);
    /** How it rests: standing on the top tier, leaning back on the photo's frame (the tier has no room for it lying flat). */
    public static final float TICKET_YAW = -5F, TICKET_PITCH = -15F;

    public static Ticket ticket(float t) {
        if (t < Ofrenda.TICKET_FALL) return new Ticket(TICKET_FROM, 0, 0, 0, false);
        if (t >= Ofrenda.TICKET_LAND) return new Ticket(FinaleSet.TICKET, TICKET_YAW, TICKET_PITCH, 0F, true);
        float k = (t - Ofrenda.TICKET_FALL) / (Ofrenda.TICKET_LAND - Ofrenda.TICKET_FALL);
        // a leaf: rocking side to side, less and less, drifting in under the awning, slowing as it settles
        double down = 1 - (1 - k) * (1 - k) * (1 - 0.25 * k);
        double in = k < 0.15 ? 0 : Math.min(1, (k - 0.15) / 0.85);   // in under the awning all the way down, upright before the photo
        in = in * in * (3 - 2 * in);
        double swing = Math.sin(k * Math.PI * 3.5) * (1 - k) * 0.9;
        Vec3 base = TICKET_FROM.add(FinaleSet.TICKET.subtract(TICKET_FROM).multiply(0, down, 0));
        double x = Mth.lerp(in, TICKET_FROM.x, FinaleSet.TICKET.x) + swing;
        double z = Mth.lerp(in, TICKET_FROM.z, FinaleSet.TICKET.z);
        float roll = (float) (Math.sin(k * Math.PI * 3.5) * (1 - k) * 38);
        // two turns, slowing, ending on its resting yaw (no snap when it lands)
        float yaw = (float) (TICKET_YAW + 720 * (1 - (1 - k) * (1 - k)));
        // flat as it flutters down, tipped up before it reaches the photo, settling against it
        double up = Mth.clamp((k - 0.6) / 0.2, 0, 1);
        float pitch = (float) (k < 0.6 ? Mth.lerp(k / 0.6, -10, -70) : Mth.lerp(up * up * (3 - 2 * up), -70, TICKET_PITCH));
        return new Ticket(new Vec3(x, base.y, z), yaw, pitch, roll, true);
    }

    // ------------------------------------------------------------------ helpers

    /** Yaw (Minecraft's) to face from {@code from} toward {@code to}. */
    public static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Math.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90F;
    }

    public enum Ease {
        LINEAR, IN, OUT, INOUT;

        double shape(double u) {
            return switch (this) {
                case LINEAR -> u;
                case IN -> u * u;
                case OUT -> 1 - (1 - u) * (1 - u);
                case INOUT -> u * u * (3 - 2 * u);
            };
        }
    }

    /**
     * A path: keys of (time, place, yaw) in order, each reached from the last by its ease; held before the first and after the last.
     * Yaw is unwrapped (write 360 for a full turn the long way round) so a turn goes the way it is written.
     */
    static final class Path {
        private final List<float[]> keys = new ArrayList<>();
        private final List<Ease> eases = new ArrayList<>();

        static Path at(float t, Vec3 p, float yaw) {
            Path path = new Path();
            path.key(t, p, yaw, Ease.LINEAR);
            return path;
        }

        private Path key(float t, Vec3 p, float yaw, Ease e) {
            if (!keys.isEmpty() && t < end()) throw new IllegalStateException("path keys out of order at " + t + " (last " + end() + ")");
            keys.add(new float[]{t, (float) p.x, (float) p.y, (float) p.z, yaw});
            eases.add(e);
            return this;
        }

        float end() { return keys.get(keys.size() - 1)[0]; }

        Vec3 last() {
            float[] k = keys.get(keys.size() - 1);
            return new Vec3(k[1], k[2], k[3]);
        }

        float lastYaw() { return keys.get(keys.size() - 1)[4]; }

        /** Stays where it is until {@code t}. */
        Path hold(float t) { return key(Math.max(t, end()), last(), lastYaw(), Ease.LINEAR); }

        /** Moves to {@code p}, turned to {@code yaw}, arriving at {@code t}. */
        Path move(float t, Vec3 p, float yaw, Ease e) { return key(t, p, yaw, e); }

        /** Turns on the spot to {@code yaw} over {@code ticks}. */
        Path turnTo(float yaw, float ticks) { return key(end() + ticks, last(), yaw, Ease.INOUT); }

        /** Walks to {@code p} at {@code speed} blocks a tick, facing the way it goes (turned there in its first few ticks). */
        Path walk(Vec3 p, double speed) {
            Vec3 from = last();
            float yaw = yawTo(from, p);
            float cur = lastYaw();
            yaw = cur + Mth.wrapDegrees(yaw - cur);
            float turn = Math.min(10F, Math.abs(yaw - cur) / 12F);
            if (turn >= 1F) key(end() + turn, from, yaw, Ease.INOUT);
            return key(end() + (float) (p.distanceTo(from) / speed), p, yaw, Ease.LINEAR);
        }

        /** The time the {@code n}th key from the end is reached (1 = the last). */
        float arrived(int n) { return keys.get(keys.size() - n)[0]; }

        private int seg(float t) {
            int i = 0;
            while (i < keys.size() - 1 && keys.get(i + 1)[0] <= t) i++;
            return i;
        }

        Vec3 at(float t) {
            float[] a = keys.get(seg(t));
            int i = seg(t);
            if (t <= keys.get(0)[0] || i >= keys.size() - 1) return new Vec3(a[1], a[2], a[3]);
            float[] b = keys.get(i + 1);
            double u = eases.get(i + 1).shape(Mth.clamp((t - a[0]) / Math.max(1e-4F, b[0] - a[0]), 0F, 1F));
            return new Vec3(Mth.lerp(u, a[1], b[1]), Mth.lerp(u, a[2], b[2]), Mth.lerp(u, a[3], b[3]));
        }

        float yaw(float t) {
            int i = seg(t);
            float[] a = keys.get(i);
            if (t <= keys.get(0)[0] || i >= keys.size() - 1) return Mth.wrapDegrees(a[4]);
            float[] b = keys.get(i + 1);
            double u = eases.get(i + 1).shape(Mth.clamp((t - a[0]) / Math.max(1e-4F, b[0] - a[0]), 0F, 1F));
            return Mth.wrapDegrees((float) Mth.lerp(u, a[4], b[4]));
        }
    }

    /** Values that change at given times (a clip, a prop), held until the next. */
    static final class Keys<T> {
        private final List<Float> times = new ArrayList<>();
        private final List<T> values = new ArrayList<>();

        Keys<T> put(float t, T v) {
            int i = 0;
            while (i < times.size() && times.get(i) <= t) i++;
            times.add(i, t);
            values.add(i, v);
            return this;
        }

        private int idx(float t) {
            int i = -1;
            while (i + 1 < times.size() && times.get(i + 1) <= t) i++;
            return i;
        }

        T at(float t) {
            int i = idx(t);
            return i < 0 ? (values.isEmpty() ? null : values.get(0)) : values.get(i);
        }

        /** When the value now began (the first key's time before it). */
        float since(float t) {
            int i = idx(t);
            return i < 0 ? (times.isEmpty() ? 0 : times.get(0)) : times.get(i);
        }
    }
}
