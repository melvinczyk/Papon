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
    /** (2026-12-17) He walks now, on his own legs: feet on the ground. */
    public static final double HOVER = 0.0;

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
    /** Out of the photo: his middle in the frame's. Where he lands (and stands for the bow), where he takes the ticket, where he reads
     *  it, how far he chases them, the truck's corner, the van's nose and its driver's door. */
    public static final Vec3 OUT_OF_PHOTO = new Vec3(4.5, 64.3, 7.3), LAND_MARK = new Vec3(4.5, 64, 10.4),
            TAKE_MARK = new Vec3(4.5, 64, 8.86), READ_MARK = new Vec3(4.5, 64, 9.7), CHASE_MARK = new Vec3(4.7, 64, 12.2),
            CORNER_MARK = new Vec3(11.9, 64, 9.9), NOSE_MARK = new Vec3(16.0, 64, 8.2), DOOR_MARK = new Vec3(15.85, 64, 4.3);
    /** (the old name: where he stands in front of the altar) */
    public static final Vec3 HOVER_MARK = LAND_MARK;

    // ------------------------------------------------------------------ the mourners

    public enum Mourner {
        /** His fan from the stands, sobbing, the little flag waving limply. Drops it when he comes out. */
        FLAG(1, 66, "flag"),
        /** Brings him a plate of tacos... and eats one, sobbing. */
        PLATE(2, 62, "plate"),
        /** Brings him a marigold, then throws itself across the altar's step. */
        FLOWER(0, 64, "flower"),
        /** The big one, on its knees, wailing at the sky. Catches the small one when he comes out, then faints (twice). */
        BIG(1, 78, ""),
        /** ...and the small one, honking into its hanky; leaps into the big one's arms. */
        SMALL(0, 48, "hanky"),
        // (2026-12-17) the procession: seven more down the road with candles
        CANDLE1(2, 58, "candle"), CANDLE2(1, 70, "candle"), CANDLE3(0, 52, "candle"), CANDLE4(1, 74, "candle"),
        CANDLE5(0, 60, "candle"), CANDLE6(2, 56, "candle"), CANDLE7(1, 66, "candle");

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

        /** One of the seven with candles. */
        public boolean candle() { return prop.equals("candle"); }
    }

    private static final int N_M = Mourner.values().length;

    /** Where the bearers stand to lay their offerings down, and the five's marks round the altar. */
    public static final Vec3 PLATE_MARK = new Vec3(4.85, 64, 9.0), FLOWER_MARK = new Vec3(3.7, 64, 9.05);
    public static final Vec3 FLAG_MARK = new Vec3(2.45, 64, 9.45), BIG_MARK = new Vec3(6.55, 64, 9.75), SMALL_MARK = new Vec3(5.6, 64, 9.95);
    /** Where the seven gather behind the five, in a crescent facing the altar. */
    public static final Vec3[] CANDLE_MARK = {new Vec3(0.9, 64, 10.9), new Vec3(1.9, 64, 11.75), new Vec3(3.15, 64, 12.25),
            new Vec3(4.5, 64, 12.45), new Vec3(5.85, 64, 12.25), new Vec3(7.1, 64, 11.75), new Vec3(8.2, 64, 10.95)};
    /** Where each of the five lands when it jumps back from him (the small one: in the big one's arms). */
    public static final Vec3 FLAG_BACK = new Vec3(1.75, 64, 9.85), FLOWER_BACK = new Vec3(2.9, 64, 10.35), PLATE_BACK = new Vec3(3.7, 64, 11.45),
            BIG_BACK = new Vec3(7.45, 64, 9.95);
    /** Where the flag lands when the one holding it jumps back. */
    public static final Vec3 DROPPED_FLAG = new Vec3(2.2, 64.03, 10.0);
    /** Where the altar's top is (what they look at as the ticket lands). */
    private static final Vec3 ALTAR_TOP = FinaleSet.PHOTO;
    /** The order they stop crying in when the ticket falls. */
    public static final Mourner[] NOTICE_ORDER = {Mourner.FLAG, Mourner.CANDLE4, Mourner.PLATE, Mourner.CANDLE2, Mourner.FLOWER, Mourner.CANDLE6,
            Mourner.BIG, Mourner.CANDLE1, Mourner.CANDLE5, Mourner.SMALL, Mourner.CANDLE3, Mourner.CANDLE7};

    private static final Path[] M_PATH = new Path[N_M];
    private static final Keys<String>[] M_CLIP = newKeys(N_M), M_HOLD = newKeys(N_M);
    /** Before this a mourner has not come into the light yet, after M_GONE it has run off: not drawn. */
    private static final float[] M_FROM = new float[N_M], M_GONE = new float[N_M];
    /** The big one's falls: when it goes down (it lies from FAINT_LANDS on), when it sits up, when it goes down again. */
    /** How long the small one takes to drop out of the big one's arms. */
    private static final int DROP_T = 4;
    private static final float BIG_SITS = Ofrenda.WAKE + 8, BIG_SAT = Ofrenda.WAKE + 24, BIG_FALLS = Ofrenda.FAINT_AGAIN - 6;

    @SuppressWarnings("unchecked")
    private static Keys<String>[] newKeys(int n) {
        Keys<String>[] k = new Keys[n];
        for (int i = 0; i < n; i++) k[i] = new Keys<>();
        return k;
    }

    /** Walking in with the offerings, the procession's shuffle, running away screaming (blocks a tick). */
    private static final double BRING_SPEED = 0.06, SHUFFLE = 0.075, RUN = 0.22;
    /** Where the honk is filmed from (OfrendaCamera: keep in step): the plate's bearer turns its back on the altar to it to eat. */
    public static final Vec3 HONK_CAM = new Vec3(6.3, 64, 12.0);
    /** Where the procession comes from: down the road out of the dark, in single file. */
    private static final Vec3 ROAD = new Vec3(4.4, 64, 24.0);

    static {
        int flag = Mourner.FLAG.ordinal(), plate = Mourner.PLATE.ordinal(), flower = Mourner.FLOWER.ordinal(),
                big = Mourner.BIG.ordinal(), small = Mourner.SMALL.ordinal();
        float N = 180F;
        java.util.Arrays.fill(M_GONE, Float.MAX_VALUE);
        // --- the bearers walk in out of the dark and lay their offerings down; the plate's then eats a taco off it
        Path pp = Path.at(Ofrenda.BRING, new Vec3(4.6, 64, 16.5), N).walk(PLATE_MARK, BRING_SPEED);
        float plateIn = pp.end();
        M_PATH[plate] = pp.turnTo(N, 8);
        Path fp = Path.at(Ofrenda.BRING + 12, new Vec3(3.3, 64, 16.9), N).walk(FLOWER_MARK, BRING_SPEED);
        float flowerIn = fp.end();
        M_PATH[flower] = fp.turnTo(N, 8);
        M_CLIP[plate].put(0, "m_walk").put(plateIn, "m_weep").put(Ofrenda.PLATE_PLACE, "m_place").put(Ofrenda.PLATE_PLACE + 40, "m_weep")
                .put(Ofrenda.SNACK, "m_snack").put(Ofrenda.SNACK + Ofrenda.SNACK_T, "m_weep");
        M_CLIP[flower].put(0, "m_walk").put(flowerIn, "m_weep").put(Ofrenda.FLOWER_PLACE, "m_place").put(Ofrenda.FLOWER_PLACE + 40, "m_weep")
                .put(Ofrenda.W_FLOWER, "m_drape");
        M_HOLD[plate].put(0, "plate").put(Ofrenda.PLATE_DOWN, "").put(Ofrenda.SNACK + 12, "taco").put(Ofrenda.SNACK + Ofrenda.SNACK_T - 8, "");
        M_HOLD[flower].put(0, "flower").put(Ofrenda.FLOWER_DOWN, "");
        // the snack: it turns its back on the altar to eat in secret (to us: OfrendaCamera's honk), and back again
        M_PATH[plate].hold(Ofrenda.SNACK + 4).turnTo(N + Mth.wrapDegrees(yawTo(PLATE_MARK, HONK_CAM) - N), 10)
                .hold(Ofrenda.SNACK + Ofrenda.SNACK_T - 12).turnTo(N, 10);
        // --- the three already there: the flag sobbing, the big one on its knees rocking, the small one into its hanky
        M_PATH[flag] = Path.at(0, FLAG_MARK, N + 8);
        M_PATH[big] = Path.at(0, BIG_MARK, 128F);
        M_PATH[small] = Path.at(0, SMALL_MARK, -62F);
        // the honk, to us
        M_PATH[small].hold(Ofrenda.HONK - 8).turnTo(yawTo(SMALL_MARK, HONK_CAM), 6).hold(Ofrenda.HONK + 50).turnTo(-62F, 10);
        M_CLIP[flag].put(0, "m_flagsob");
        M_CLIP[big].put(0, "m_rock").put(Ofrenda.W_BIG, "m_kneelhowl");
        M_CLIP[small].put(0, "m_dab").put(Ofrenda.HONK, "m_honk").put(Ofrenda.HONK + 46, "m_dab").put(Ofrenda.W_SMALL, "m_flail");
        M_HOLD[flag].put(0, "flag").put(Ofrenda.SHOCK + 5, "");
        M_HOLD[small].put(0, "hanky").put(Ofrenda.W_SMALL, "");
        // --- the procession: single file down the road, each a little behind the last, then each to its place in the crescent
        for (int k = 0; k < 7; k++) {
            int i = Mourner.CANDLE1.ordinal() + k;
            // the line enters in the order of how far round the crescent each goes (the middle ones last)
            int slot = new int[]{3, 2, 4, 1, 5, 0, 6}[k];
            float start = Ofrenda.PROCESSION + k * 24;
            Vec3 from = ROAD.add(0, 0, k * 0.0);
            Vec3 behind = new Vec3(CANDLE_MARK[slot].x * 0.9 + 0.44, 64, 13.2);
            Path p = Path.at(start, from, N).walk(new Vec3(4.4, 64, 14.6), SHUFFLE).walk(behind, SHUFFLE).walk(CANDLE_MARK[slot], SHUFFLE);
            float in = p.end();
            p.turnTo(p.lastYaw() + Mth.wrapDegrees(yawTo(CANDLE_MARK[slot], ALTAR_TOP) - p.lastYaw()), 10);
            M_PATH[i] = p;
            M_FROM[i] = start;
            M_CLIP[i].put(0, "m_procession").put(in, "m_vigil");
            M_HOLD[i].put(0, "candle");
        }
        // the back row joins the wailing, then everyone
        for (Mourner m : new Mourner[]{Mourner.CANDLE2, Mourner.CANDLE5, Mourner.CANDLE6})
            M_CLIP[m.ordinal()].put(Ofrenda.W_BACK + 6 * (m.ordinal() % 3), "m_howl");
        for (Mourner m : Mourner.values()) {
            int i = m.ordinal();
            if (m == Mourner.FLOWER || m == Mourner.BIG || m == Mourner.SMALL) continue;   // already at it, their own way
            M_CLIP[i].put(Ofrenda.CRESCENDO + 3 * (i % 5), "m_howl");
        }
        // --- the ticket: one after another they stop dead (mouths still open) and look up, then all follow it down together
        for (int k = 0; k < NOTICE_ORDER.length; k++) {
            int i = NOTICE_ORDER[k].ordinal();
            float at = Ofrenda.NOTICE + k * Ofrenda.NOTICE_GAP;
            Path p = M_PATH[i].hold(at);
            if (i != flower) {
                float face = yawTo(p.last(), ALTAR_TOP);
                p.turnTo(p.lastYaw() + Mth.wrapDegrees(face - p.lastYaw()), 6);
            }
            M_CLIP[i].put(at, "m_freeze").put(Ofrenda.TRACK, "m_track").put(Ofrenda.GLOW, "m_lean");
        }
        // the marigold's bearer gets up off the altar's step as it looks
        M_PATH[flower].move(Ofrenda.TRACK + 20, FLOWER_MARK.add(0, 0, 0.25), N, Ease.INOUT);
        // --- POP: they jump out of their skins (the flag drops), back from the altar, and freeze, shaking; the small one leaps into
        // the big one's arms and the big one catches it
        back(flag, FLAG_BACK);
        back(flower, FLOWER_BACK);
        back(plate, PLATE_BACK);
        back(big, BIG_BACK);
        for (int k = 0; k < 7; k++) {
            int i = Mourner.CANDLE1.ordinal() + k;
            Vec3 at = M_PATH[i].last();
            Vec3 away = new Vec3(at.x - LAND_MARK.x, 0, at.z - LAND_MARK.z).normalize().scale(0.55);
            back(i, at.add(away));
        }
        for (int i = 0; i < N_M; i++) M_CLIP[i].put(Ofrenda.SHOCK, "m_jump").put(Ofrenda.SHOCK + 12, i == small || i == big ? "m_hold" : "m_quake");
        M_CLIP[small].put(Ofrenda.SHOCK, "m_leap").put(Ofrenda.SHOCK + 12, "m_held");
        // --- the big one faints mid-bow, flat on its back; the small one drops out of its arms onto its bottom
        M_CLIP[big].put(Ofrenda.FAINT, "m_faint");
        M_CLIP[small].put(Ofrenda.FAINT + 8, "m_plop").put(Ofrenda.FAINT + 34, "m_quake");
        Pose bf = place(Mourner.BIG, Ofrenda.FAINT);
        M_PATH[small].hold(Ofrenda.FAINT + 8).move(Ofrenda.FAINT + 8 + DROP_T, bf.local(0.75, 0.1, 0), bf.yaw(), Ease.IN);
        // --- his scream: everyone still standing runs for their life, every way at once (the small one round in a circle first)
        // (each straight out from him, away from the others and the fence posts; the ones further out go first, so no one runs into
        // someone still standing)
        Object[][] runs = {
                {4, new Vec3(0.6, 64, 9.6), new Vec3(-7.0, 64, 8.8)},        // FLAG
                {5, new Vec3(3.9, 64, 14.5), new Vec3(3.6, 64, 28)},         // PLATE
                {5, new Vec3(2.75, 64, 14.0), new Vec3(2.5, 64, 28)},        // FLOWER
                null,                                                          // BIG (out cold)
                {0, new Vec3(10.5, 64, 12.2), new Vec3(17.0, 64, 13.5)},     // SMALL (round in a circle first)
                {0, new Vec3(4.6, 64, 16.0), new Vec3(4.8, 64, 30)},         // CANDLE1
                {1, new Vec3(1.9, 64, 16.0), new Vec3(0.5, 64, 28)},         // CANDLE2
                {1, new Vec3(6.9, 64, 16.0), new Vec3(8.0, 64, 30)},         // CANDLE3
                {2, new Vec3(-0.6, 64, 13.0), new Vec3(-6.0, 64, 15.5)},     // CANDLE4
                {2, new Vec3(9.0, 64, 15.4), new Vec3(12.5, 64, 26)},        // CANDLE5
                {3, new Vec3(-2.0, 64, 10.8), new Vec3(-8.0, 64, 10.5)},     // CANDLE6
                {3, new Vec3(12.0, 64, 11.3), new Vec3(18.0, 64, 11.8)},     // CANDLE7
        };
        for (int i = 0; i < N_M; i++) if (runs[i] != null) run(i, (Integer) runs[i][0], (Vec3) runs[i][1], (Vec3) runs[i][2], i == small);
        M_HOLD[small].put(Ofrenda.FLEE, "");
        // --- the end: the engine wakes the big one, it sits up, sees the van go by with him in it, and faints again
        M_CLIP[big].put(Ofrenda.WAKE, "m_wake");
    }

    private static void back(int i, Vec3 to) {
        Path p = M_PATH[i].hold(Ofrenda.SHOCK);
        p.move(Ofrenda.SHOCK + Ofrenda.HOP_T, to, p.lastYaw() + Mth.wrapDegrees(yawTo(to, LAND_MARK) - p.lastYaw()), Ease.OUT);
    }

    private static void run(int i, int late, Vec3 via, Vec3 to, boolean circle) {
        Path p = M_PATH[i].hold(Ofrenda.FLEE + late);
        float from = p.end();
        if (circle) {
            // round and round on the spot, then off
            Vec3 c = p.last();
            float y = p.lastYaw();
            for (int k = 1; k <= 6; k++) {
                double a = k * Math.PI / 3;
                Vec3 q = c.add(Math.sin(a) * 0.55, 0, (1 - Math.cos(a)) * 0.55);
                p.move(p.end() + 4, q, y - 60F * k, Ease.LINEAR);
            }
            // (out past the big one's feet, not over it)
            p.walk(c.add(0.3, 0, 1.5), RUN);
        }
        p.walk(via, RUN).walk(to, RUN);
        M_CLIP[i].put(from, "m_flee");
        M_GONE[i] = p.end();
    }

    public static Pose mourner(Mourner m, float t) {
        Pose p = place(m, t);
        // the seven keep both hands round their candles whatever they do (the clip's candle version, tools/gen_finale_anims.candle)
        if (m.candle() && !p.clip().isEmpty()) return new Pose(p.at(), p.yaw(), p.clip() + "_c", p.clipFrom(), p.hold(), p.shown());
        return p;
    }

    private static Pose place(Mourner m, float t) {
        int i = m.ordinal();
        Path p = M_PATH[i];
        boolean shown = t >= M_FROM[i] && t < M_GONE[i];
        // the small one in the big one's arms: carried, held up against its chest, from the leap until it is dropped
        if (m == Mourner.SMALL && t >= Ofrenda.SHOCK && t < Ofrenda.FAINT + 8) {
            Pose b = mourner(Mourner.BIG, t);
            Vec3 arms = b.local(0.42, 0.0, 0.55);
            float u = (float) smooth((t - Ofrenda.SHOCK) / Ofrenda.HOP_T);
            Vec3 at = p.at(Ofrenda.SHOCK).lerp(arms, u).add(0, Math.sin(Math.min(1, u) * Math.PI) * 0.5, 0);
            return new Pose(at, b.yaw(), M_CLIP[i].at(t), M_CLIP[i].since(t), M_HOLD[i].at(t), true);
        }
        // ...and dropped at its feet when it goes over (its path from there on)
        if (m == Mourner.SMALL && t >= Ofrenda.FAINT + 8 && t < Ofrenda.FAINT + 8 + DROP_T) {
            Pose b = mourner(Mourner.BIG, Ofrenda.FAINT + 8);
            float u = (t - Ofrenda.FAINT - 8) / DROP_T;
            Vec3 at = b.local(0.42, 0.0, 0.55).lerp(p.at(Ofrenda.FAINT + 8 + DROP_T), u * u);
            return new Pose(at, b.yaw(), M_CLIP[i].at(t), M_CLIP[i].since(t), M_HOLD[i].at(t), true);
        }
        return new Pose(p.at(t), p.yaw(t), M_CLIP[i].at(t), M_CLIP[i].since(t), M_HOLD[i].at(t), shown);
    }

    /** How far over the big one is, 0 standing (or kneeling) to 1 flat on its back (m_faint, m_wake: keep in step). */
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

    /** A mourner's eyes (the rig's eyes at y 19.5 of 31 px, on its face at z -8). */
    public static Vec3 eyes(Mourner m, float t) {
        Pose p = mourner(m, t);
        double s = m.size / 100.0, d = down(m, t);
        if (d > 0.5) return chest(m, t).add(0, 0.1, 0);
        return p.local(8.5 / 16 * s, 0, 19.5 / 16 * s);
    }

    /** The dropped flag lies on the ground. */
    public static boolean flagDropped(float t) { return t >= Ofrenda.SHOCK + 5; }

    // ------------------------------------------------------------------ him

    private static final Path G_PATH;
    private static final Keys<String> G_CLIP = new Keys<>();

    static {
        float S = 0F, N = 180F;
        float atBig = yawTo(LAND_MARK, BIG_BACK);
        // stuck in the photo, POP, a tumble through the air (up and over the front row), down on his feet
        Path p = Path.at(Ofrenda.RISE, OUT_OF_PHOTO, S).hold(Ofrenda.POP)
                .move(Ofrenda.POP + 6, new Vec3(4.5, 65.7, 8.3), S, Ease.OUT).move(Ofrenda.POP + 12, new Vec3(4.5, 65.5, 9.6), S, Ease.LINEAR)
                .move(Ofrenda.LAND, LAND_MARK, S, Ease.IN)
                // a look down at the big one out cold, back out to us for the aside
                .hold(Ofrenda.FAINT_LANDS + 2).turnTo(atBig * 0.55F, 8).hold(Ofrenda.EFFECT + 6).turnTo(S, 10)
                // the glint: he turns round to the altar and struts over to it, takes the ticket, turns back out and steps forward to read
                .hold(Ofrenda.TICKET_LINE).turnTo(-N, 8);
        p.move(Ofrenda.STRUT + Ofrenda.STRUT_T, TAKE_MARK, -N, Ease.INOUT).hold(Ofrenda.TURN_OUT)
                .move(Ofrenda.TURN_OUT + 7, TAKE_MARK.add(0, 0, 0.45), -N, Ease.INOUT).move(Ofrenda.TURN_OUT + 16, READ_MARK, S, Ease.INOUT).hold(Ofrenda.CHASE)
                // after them, a few running steps
                .move(Ofrenda.CHASE + Ofrenda.CHASE_T, CHASE_MARK, S, Ease.OUT).hold(Ofrenda.CORNER);
        // along the truck's front to its corner, then turned to the van
        float atVan = yawTo(CORNER_MARK, FinaleSet.PARKING);
        Vec3 round = new Vec3(9.3, 64, 11.4);
        p.move(Ofrenda.CORNER + (Ofrenda.CORNER_T - 10) * 0.6F, round, yawTo(CHASE_MARK, round), Ease.IN)
                .move(Ofrenda.CORNER + Ofrenda.CORNER_T - 10, CORNER_MARK, yawTo(round, CORNER_MARK), Ease.OUT)
                .turnTo(atVan, 10).hold(Ofrenda.WALK);
        // round the van's nose to the driver's door, turned to it
        p.move(Ofrenda.WALK + Ofrenda.WALK_T * 0.55F, NOSE_MARK, yawTo(CORNER_MARK, NOSE_MARK), Ease.IN)
                .move(Ofrenda.WALK + Ofrenda.WALK_T - 6, DOOR_MARK, -180F, Ease.OUT).turnTo(-270F, 6);
        G_PATH = p;
        G_CLIP.put(Ofrenda.RISE, "g_stuck").put(Ofrenda.POP, "g_pop").put(Ofrenda.LAND, "g_tada").put(Ofrenda.PREEN, "g_preen")
                .put(Ofrenda.BOW, "g_bow").put(Ofrenda.FAINT_LANDS + 2, "g_glance").put(Ofrenda.EFFECT, "g_aside")
                .put(Ofrenda.SPOT, "g_spot").put(Ofrenda.STRUT, "g_strut").put(Ofrenda.STRUT + Ofrenda.STRUT_T, "g_stand")
                .put(Ofrenda.PICKUP, "g_pickup").put(Ofrenda.TURN_OUT, "g_hold").put(Ofrenda.READ, "g_read")
                .put(Ofrenda.CREDITS, "g_outrage").put(Ofrenda.CHASE, "g_run").put(Ofrenda.CHASE + Ofrenda.CHASE_T, "g_stand").put(Ofrenda.AUTOGRAPHS, "g_call")
                .put(Ofrenda.DEFLATE, "g_slump").put(Ofrenda.LOOKUP, "g_lookup").put(Ofrenda.LATE, "g_fret").put(Ofrenda.POCKETS, "g_pockets")
                .put(Ofrenda.REMEMBER, "g_remember").put(Ofrenda.CORNER, "g_walk").put(Ofrenda.CORNER + Ofrenda.CORNER_T - 8, "g_stand")
                .put(Ofrenda.VAN_LOOK, "g_sigh").put(Ofrenda.WALK, "g_walk").put(Ofrenda.BOARD, "g_drive");
    }

    /** He is there (from the moment he starts to push out of the photo to the end). */
    public static boolean ghostShown(float t) { return t >= Ofrenda.RISE; }

    /** He holds the ticket's ghost. */
    public static boolean ghostHasTicket(float t) { return t >= Ofrenda.PICKUP + Ofrenda.TAKE && t < Ofrenda.CHASE; }

    /** He sits in the van from {@link Ofrenda#BOARD}. */
    public static boolean inVan(float t) { return t >= Ofrenda.BOARD; }

    /** How far open his wings are, 0 tucked to 1 spread (the g_* clips: keep in step): spread for the ta-da, the bow and the scream. */
    public static double wings(float t) {
        if (t >= Ofrenda.POP && t < Ofrenda.PREEN) return Cam01.window(t, Ofrenda.POP + 10, Ofrenda.LAND, Ofrenda.PREEN - 10, Ofrenda.PREEN);
        if (t >= Ofrenda.BOW && t < Ofrenda.FAINT_LANDS + 2) return Cam01.window(t, Ofrenda.BOW + 4, Ofrenda.BOW + 12, Ofrenda.FAINT_LANDS - 6, Ofrenda.FAINT_LANDS + 2);
        if (t >= Ofrenda.SCREAM_AT && t < Ofrenda.CHASE) return Cam01.window(t, Ofrenda.SCREAM_AT, Ofrenda.SCREAM_AT + 6, Ofrenda.CHASE - 8, Ofrenda.CHASE);
        return 0;
    }

    /** Small easing helpers shared with the camera (pure). */
    public static final class Cam01 {
        private Cam01() {}
        public static double ramp(float t, float a, float b) { return smooth((t - a) / Math.max(1e-3F, b - a)); }
        public static double window(float t, float a, float b, float c, float d) { return Math.min(ramp(t, a, b), 1 - ramp(t, c, d)); }
    }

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
