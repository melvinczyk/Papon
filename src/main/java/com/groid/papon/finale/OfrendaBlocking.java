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
    /** (2026-12-17, the user: "have no legs because he floats now") How high he floats over his mark (his tail hangs under him: the
     *  rig, finale_ghost), bobbing a little. */
    public static final double HOVER = 0.55;
    /** The driver's seat (van space: x to its left, z forward) and how high his feet are in it. */
    public static final double SEAT_X = 0.5, SEAT_Z = 0.62, SEAT_Y = 0.32;
    /** Hanging upside down (g_hang): the rig turned over about its feet and lifted this far (px), so his face is level with the one
     *  sitting in front of him. */
    private static final double HANG_LIFT = 25;
    /** The actors' clips are asked for this many ticks before they start: GeckoLib blends into a clip's first key for its
     *  controller's transition length, and only then starts it (FinaleActorEntity: the same BLEND; tools/finale_animatic.py). */
    public static final int BLEND = 3;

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
    /** Out of the photo: his middle in the frame's. Where he lands (and stands for the bow), where he calls the ticket to him, where he
     *  reads it, how far he chases them, the truck's corner, the van's nose, its driver's door and out of its other side. */
    public static final Vec3 OUT_OF_PHOTO = new Vec3(4.5, 64.3, 7.3), LAND_MARK = new Vec3(4.5, 64, 10.4),
            TAKE_MARK = new Vec3(4.5, 64, 9.55), READ_MARK = new Vec3(4.5, 64, 9.9), CHASE_MARK = new Vec3(4.7, 64, 12.2),
            CORNER_MARK = new Vec3(11.9, 64, 9.9), NOSE_MARK = byVan(2.5, 4.7), DOOR_MARK = byVan(2.2, -0.5);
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
    /** Three ways to shake (2026-12-25: ten of them shook as one). */
    private static final String[] QUAKES = {"m_quake", "m_quake2", "m_quake3"};

    /** Where the bearers stand to lay their offerings down, and the five's marks round the altar. */
    public static final Vec3 PLATE_MARK = new Vec3(4.85, 64, 9.0), FLOWER_MARK = new Vec3(3.7, 64, 9.05);
    public static final Vec3 FLAG_MARK = new Vec3(2.45, 64, 9.45), BIG_MARK = new Vec3(6.55, 64, 9.75), SMALL_MARK = new Vec3(5.6, 64, 9.95);
    /** Where the seven gather behind the five, in a crescent facing the altar. */
    public static final Vec3[] CANDLE_MARK = {new Vec3(0.9, 64, 10.9), new Vec3(1.9, 64, 11.75), new Vec3(3.15, 64, 12.25),
            new Vec3(4.5, 64, 12.45), new Vec3(5.85, 64, 12.25), new Vec3(7.1, 64, 11.75), new Vec3(8.2, 64, 10.95)};
    /** Where each of the five lands when it jumps back from him (the small one: in the big one's arms). */
    public static final Vec3 SMALL_BACK = new Vec3(6.0, 64, 10.95), FLAG_BACK = new Vec3(1.75, 64, 9.85), FLOWER_BACK = new Vec3(2.9, 64, 10.35), PLATE_BACK = new Vec3(3.7, 64, 11.45),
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
    /** How long the small one takes to drop out of the big one's arms. */
    private static final int DROP_T = 4;
    /** The big one's ups and downs: {from, to, how far down it is at the end} (m_faint, m_situp, m_refaint, m_wake: keep in step). */
    private static final float[][] BIG_DOWN = {{Ofrenda.FAINT + 8, Ofrenda.FAINT_LANDS, 1}, {Ofrenda.BIG_WAKES + 6, Ofrenda.BIG_WAKES + 22, 0},
            {Ofrenda.FFAINT, Ofrenda.FFAINT_LANDS, 1}, {Ofrenda.WAKE + 8, Ofrenda.WAKE + 24, 0}, {Ofrenda.FAINT_AGAIN - 6, Ofrenda.FAINT_AGAIN, 1}};
    /** The candle-bearer whose candle he blows out (it falls the other way from him). */
    public static final Mourner CANDLE_FAN = Mourner.CANDLE3;
    private static final float[][] CANDLE_DOWN = {{Ofrenda.CFAINT + 8, Ofrenda.CFAINT_LANDS, 1}};

    @SuppressWarnings("unchecked")
    private static Keys<String>[] newKeys(int n) {
        Keys<String>[] k = new Keys[n];
        for (int i = 0; i < n; i++) k[i] = new Keys<>();
        return k;
    }

    /** Walking in with the offerings, the procession's shuffle, running away screaming (blocks a tick). */
    private static final double BRING_SPEED = 0.076, SHUFFLE = 0.075, RUN = 0.22;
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
        M_HOLD[flag].put(0, "flag").put(Ofrenda.POP + 5, "");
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
            M_CLIP[i].put(at, "m_freeze").put(Ofrenda.TRACK, "m_track").put(Ofrenda.GLOW + 10, "m_lean").put(Ofrenda.RATTLE + 2 + k % 4, "m_cower");
        }
        // the marigold's bearer gets up off the altar's step as it looks
        M_PATH[flower].move(Ofrenda.TRACK + 20, FLOWER_MARK.add(0, 0, 0.25), N, Ease.INOUT);
        // --- POP: the blast blows them back off their feet (the flag drops); they gawk up after him, follow him down, and stare
        back(flag, FLAG_BACK);
        back(flower, FLOWER_BACK);
        back(plate, PLATE_BACK);
        back(big, BIG_BACK);
        back(small, SMALL_BACK);
        for (int k = 0; k < 7; k++) {
            int i = Mourner.CANDLE1.ordinal() + k;
            Vec3 at = M_PATH[i].last();
            Vec3 away = new Vec3(at.x - LAND_MARK.x, 0, at.z - LAND_MARK.z).normalize().scale(0.55);
            back(i, at.add(away));
        }
        // ...and after the longest silence in the world they jump out of their skins and scream, all at once, and shake; the small one
        // leaps into the big one's arms
        for (int i = 0; i < N_M; i++) M_CLIP[i].put(Ofrenda.POP + 1, "m_blown").put(Ofrenda.POP + 17, "m_gawk").put(Ofrenda.SHOCK, i == small ? "m_leap" : "m_jump")
                .put(Ofrenda.SHOCK + 12, i == small ? "m_held" : i == big ? "m_hold" : QUAKES[i % 3]);
        // --- the big one faints mid-bow, flat on its back; the small one drops out of its arms onto its bottom
        M_CLIP[big].put(Ofrenda.FAINT, "m_faint");
        M_CLIP[small].put(Ofrenda.FAINT + 8, "m_plop").put(Ofrenda.FAINT + 34, "m_quake").put(Ofrenda.PAT + 4, "m_patted").put(Ofrenda.DEAD + 20, "m_quake2");
        Pose bf = place(Mourner.BIG, Ofrenda.FAINT);
        M_PATH[small].hold(Ofrenda.FAINT + 8).move(Ofrenda.FAINT + 8 + DROP_T, bf.local(0.75, 0.1, 0), bf.yaw(), Ease.IN)
                // sits there turned out to us; he comes up behind it
                .hold(Ofrenda.FAINT + 26).turnTo(6F, 8);
        // the one with the candle, and the big one sitting up in front of him: turned out to us as well (and the big one back, in the dark)
        turn(CANDLE_FAN.ordinal(), Ofrenda.SWOOP2 + 4, 60F);
        turn(big, Ofrenda.BIG_WAKES + 6, -40F);
        turn(big, Ofrenda.START, 40F);
        // --- he blows the candle out; it looks at the smoke, at him, and over it goes
        M_CLIP[CANDLE_FAN.ordinal()].put(Ofrenda.BLOWN + 4, "m_peer").put(Ofrenda.CFAINT, "m_faint");
        M_HOLD[CANDLE_FAN.ordinal()].put(Ofrenda.BLOWN, "candle_out");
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
                null,                                                          // CANDLE3 (out cold)
                {2, new Vec3(-0.6, 64, 13.0), new Vec3(-6.0, 64, 15.5)},     // CANDLE4
                {2, new Vec3(9.0, 64, 15.4), new Vec3(12.5, 64, 26)},        // CANDLE5
                {3, new Vec3(-2.0, 64, 10.8), new Vec3(-8.0, 64, 10.5)},     // CANDLE6
                {3, new Vec3(12.0, 64, 11.3), new Vec3(18.0, 64, 11.8)},     // CANDLE7
        };
        for (int i = 0; i < N_M; i++) if (runs[i] != null) run(i, (Integer) runs[i][0], (Vec3) runs[i][1], (Vec3) runs[i][2], i == small);
        M_HOLD[small].put(Ofrenda.FLEE, "");
        // --- it comes round, finds him hanging in front of its face, and goes over again; and once more at
        // --- the end: the engine wakes the big one, it sits up, sees the van go by with him in it, and faints again
        M_CLIP[big].put(Ofrenda.BIG_WAKES, "m_situp").put(Ofrenda.FFAINT, "m_refaint").put(Ofrenda.WAKE, "m_wake");
    }

    private static void turn(int i, float at, float by) {
        Path p = M_PATH[i].hold(at);
        p.turnTo(p.lastYaw() + by, 12);
    }

    private static void back(int i, Vec3 to) {
        Path p = M_PATH[i].hold(Ofrenda.POP + 1);
        p.move(Ofrenda.POP + 1 + Ofrenda.HOP_T, to, p.lastYaw() + Mth.wrapDegrees(yawTo(to, LAND_MARK) - p.lastYaw()), Ease.OUT);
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

    /** How far over one of them is, 0 standing (or kneeling, or sitting) to 1 flat on its back. */
    public static double down(Mourner m, float t) {
        float[][] falls = m == Mourner.BIG ? BIG_DOWN : m == CANDLE_FAN ? CANDLE_DOWN : null;
        double d = 0;
        if (falls != null) for (float[] f : falls) if (t >= f[0]) d = Mth.lerp(smooth((t - f[0]) / (f[1] - f[0])), d, f[2]);
        return d;
    }

    /** The big one sits on the ground (it sat up, m_situp and m_wake: 3.5 px down). */
    public static boolean sits(Mourner m, float t) {
        return m == Mourner.BIG && (t >= Ofrenda.BIG_WAKES + 14 && t < Ofrenda.FFAINT || t >= Ofrenda.WAKE + 16 && t < Ofrenda.FAINT_AGAIN - 4);
    }

    private static double smooth(double u) {
        u = Mth.clamp(u, 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** The middle of a mourner's body (standing, or lying where it fell): what the camera aims at. */
    public static Vec3 chest(Mourner m, float t) {
        Pose p = mourner(m, t);
        double h = m.height(), d = down(m, t);
        return p.at().add(0, (h * 0.55 - (sits(m, t) ? 3.5 / 16 * m.size / 100 : 0)) * (1 - d) + 0.2 * d, 0).add(Vec3.directionFromRotation(0, p.yaw()).scale(-h * 0.45 * d));
    }

    /** A mourner's eyes (the rig's eyes at y 19.5 of 31 px, on its face at z -8). */
    public static Vec3 eyes(Mourner m, float t) {
        Pose p = mourner(m, t);
        double s = m.size / 100.0, d = down(m, t);
        if (d > 0.5) return chest(m, t).add(0, 0.1, 0);
        return p.local(8.5 / 16 * s, 0, (sits(m, t) ? 16.0 : 19.5) / 16 * s);
    }

    /** The dropped flag lies on the ground. */
    public static boolean flagDropped(float t) { return t >= Ofrenda.POP + 5; }

    // ------------------------------------------------------------------ him

    private static final Path G_PATH;
    private static final Keys<String> G_CLIP = new Keys<>();
    /** Beside the small one where it sat down (a pat's reach away), in front of the candle, in front of the big one (nose to nose). */
    public static final Vec3 PAT_MARK, CANDLE_SPOT, FAN_MARK;
    /** His flight: out from under the awning, up past the roof, round against the moon, and down. Evenly timed, SKY-POP ticks to the
     *  first two, the rest on to LAND. */
    private static final Vec3[] FLIGHT = {OUT_OF_PHOTO, new Vec3(4.5, 65.0, 9.9), new Vec3(5.3, 67.4, 13.4), new Vec3(8.4, 70.6, 14.6),
            new Vec3(6.2, 73.0, 12.6), new Vec3(1.4, 72.4, 12.4), new Vec3(1.0, 69.4, 15.0), new Vec3(4.0, 66.2, 13.6), LAND_MARK.add(0, HOVER, 0)};

    private static Vec3 toward(Vec3 from, Vec3 to, double d) { return from.add(to.subtract(from).normalize().scale(d)); }

    static {
        float S = 0F, N = 180F;
        Vec3 small = place(Mourner.SMALL, Ofrenda.PAT).at(), candle = place(CANDLE_FAN, Ofrenda.CANDLE).at(), big = BIG_BACK;
        // two faces as flat as theirs show nothing in profile: in their scenes together both stand turned out to the camera, as on a stage
        PAT_MARK = small.add(-0.74, -0.45, -0.86);    // (down behind it, its head under his left hand)
        CANDLE_SPOT = toward(candle, LAND_MARK, 1.5);
        FAN_MARK = toward(big, LAND_MARK, 1.45);
        float atBig = yawTo(LAND_MARK, BIG_BACK), atSmall = -8F, atCandle = yawTo(CANDLE_SPOT, candle) - 40F, atFan = yawTo(FAN_MARK, big) + 42F;
        // stuck in the photo; POP: his flight (FLIGHT, ghost()); down in front of the altar
        Path p = Path.at(Ofrenda.RISE, OUT_OF_PHOTO, S).hold(Ofrenda.POP).move(Ofrenda.LAND, LAND_MARK, S, Ease.LINEAR)
                // a look down at the big one out cold; over to the small one; his hand goes through it: out to us with it
                .hold(Ofrenda.FAINT_LANDS + 2).turnTo(atBig * 0.55F, 8).hold(Ofrenda.SWOOP1).move(Ofrenda.SWOOP1 + 16, PAT_MARK, atSmall, Ease.INOUT)
                .hold(Ofrenda.PAT + 34).move(Ofrenda.PAT + 46, PAT_MARK.add(-0.1, 0.6, 0), -24F, Ease.INOUT)
                // over to the candle, and back out to us for the aside
                .hold(Ofrenda.SWOOP2).move(Ofrenda.SWOOP2 + 16, CANDLE_SPOT, atCandle, Ease.INOUT).hold(Ofrenda.CFAINT_LANDS + 2).turnTo(8F, 10)
                // the glint: he turns round to the altar and glides over to it, calls the ticket up, turns back out with it and reads
                .hold(Ofrenda.SPOT + 4).turnTo(-N, 8);
        p.hold(Ofrenda.STRUT).move(Ofrenda.STRUT + Ofrenda.STRUT_T, TAKE_MARK, -N, Ease.INOUT).hold(Ofrenda.TURN_OUT)
                .move(Ofrenda.TURN_OUT + 12, READ_MARK, S, Ease.INOUT).hold(Ofrenda.CHASE)
                // after them
                .move(Ofrenda.CHASE + Ofrenda.CHASE_T, CHASE_MARK, S, Ease.OUT)
                // behind him... he looks round; up out of the picture, and down in front of it, head first
                .hold(Ofrenda.PERK).turnTo(-50F, 5).hold(Ofrenda.SWOOP3).move(Ofrenda.SWOOP3 + 12, new Vec3(5.4, 68.6, 11.6), atFan, Ease.IN)
                .move(Ofrenda.SWOOP3 + 12, FAN_MARK.add(0, 3.2, 0), atFan, Ease.LINEAR)
                .move(Ofrenda.FAN - 5, FAN_MARK, atFan, Ease.OUT)
                // the right way up, out to us
                .hold(Ofrenda.UPRIGHT).turnTo(S, 10);
        // the keys: here, there, everywhere
        double[][] dart = {{4, -0.75, 0.5}, {15, 0.45, 0.7}, {27, -0.95, 0.35}, {40, 0.35, 0.6}, {52, -0.2, 0.5}};
        p.hold(Ofrenda.KEYS);
        for (double[] d : dart) p.move((float) (Ofrenda.KEYS + d[0] + 5), FAN_MARK.add(d[1], 0, d[2]), S, Ease.INOUT).hold((float) (Ofrenda.KEYS + d[0] + 8));
        Vec3 from = p.last();
        // along the truck's front to its corner, then turned to the van
        float atVan = yawTo(CORNER_MARK, FinaleSet.PARKING);
        Vec3 round = new Vec3(9.3, 64, 11.4);
        p.hold(Ofrenda.CORNER).move(Ofrenda.CORNER + (Ofrenda.CORNER_T - 10) * 0.6F, round, yawTo(from, round), Ease.IN)
                .move(Ofrenda.CORNER + Ofrenda.CORNER_T - 10, CORNER_MARK, yawTo(round, CORNER_MARK), Ease.OUT)
                .turnTo(atVan, 10).hold(Ofrenda.SUMMON - 6).turnTo(atVan - 25F, 6).hold(Ofrenda.SUMMON + 4).turnTo(atVan, 8).hold(Ofrenda.WALK);
        // round the van's nose to the driver's door; he opens it (stepping back as it swings out), then in behind the wheel: ducked
        // into the doorway, then over to the seat, turned to face the road
        Vec3 seat = van(Ofrenda.BOARD).local(SEAT_X, SEAT_Y - HOVER, SEAT_Z), doorway = van(Ofrenda.BOARD).local(SEAT_X + 1.05, SEAT_Y - HOVER + 0.15, SEAT_Z);
        p.move(Ofrenda.WALK + Ofrenda.WALK_T * 0.55F, NOSE_MARK, yawTo(CORNER_MARK, NOSE_MARK), Ease.IN)
                .move(Ofrenda.WALK + Ofrenda.WALK_T - 6, DOOR_MARK, -180F, Ease.OUT).turnTo(-270F, 6).hold(Ofrenda.DOOR_OPEN - 2)
                .move(Ofrenda.DOOR_OPEN + 8, DOOR_MARK.add(0.3, 0, 0), -270F, Ease.OUT).hold(Ofrenda.CLIMB)
                .move(Ofrenda.CLIMB + Ofrenda.CLIMB_T * 0.5F, doorway, -270F, Ease.IN)
                .move(Ofrenda.BOARD, seat, -360F, Ease.OUT);
        G_PATH = p;
        G_CLIP.put(Ofrenda.RISE, "g_stuck").put(Ofrenda.STUCK_LINE, "g_polite").put(Ofrenda.HEAVE1, "g_heave").put(Ofrenda.POP, "g_pop").put(Ofrenda.POP + 12, "g_fly").put(Ofrenda.LAND - 2, "g_tada")
                .put(Ofrenda.SHOCK + 4, "g_preen").put(Ofrenda.BOW, "g_bow").put(Ofrenda.FAINT_LANDS + 2, "g_glance").put(Ofrenda.SWOOP1, "g_glide")
                .put(Ofrenda.PAT - 2, "g_pat").put(Ofrenda.DEAD - 8, "g_dead").put(Ofrenda.FANTASTIC - 4, "g_vain").put(Ofrenda.SWOOP2, "g_glide")
                .put(Ofrenda.CANDLE - 2, "g_candle").put(Ofrenda.WISH, "g_wish").put(Ofrenda.BLOW - 8, "g_blow").put(Ofrenda.BLOWN + 14, "g_proud")
                .put(Ofrenda.CFAINT + 10, "g_glance").put(Ofrenda.EFFECT, "g_aside").put(Ofrenda.SPOT, "g_spot").put(Ofrenda.STRUT, "g_glide")
                .put(Ofrenda.STRUT + Ofrenda.STRUT_T, "g_beckon").put(Ofrenda.READ, "g_read").put(Ofrenda.WITHOUT - 2, "g_outrage")
                .put(Ofrenda.CHASE, "g_rush").put(Ofrenda.AUTOGRAPHS, "g_call").put(Ofrenda.DEFLATE, "g_slump").put(Ofrenda.PERK, "g_perk")
                .put(Ofrenda.SWOOP3, "g_rush").put(Ofrenda.SWOOP3 + 12, "g_hang").put(Ofrenda.UPRIGHT, "g_unflip").put(Ofrenda.TIME - 4, "g_time")
                .put(Ofrenda.LOOKUP, "g_lookup").put(Ofrenda.BLANK, "g_blank").put(Ofrenda.LATE - 2, "g_fret").put(Ofrenda.KEYS, "g_pockets")
                .put(Ofrenda.REMEMBER, "g_remember").put(Ofrenda.GENEROUS, "g_generous").put(Ofrenda.CORNER, "g_walk").put(Ofrenda.CORNER + Ofrenda.CORNER_T - 8, "g_stand")
                .put(Ofrenda.VAN_LOOK, "g_sigh").put(Ofrenda.SUMMON - 10, "g_tada").put(Ofrenda.SUMMON + Ofrenda.FORM_T, "g_proud").put(Ofrenda.WALK, "g_walk").put(Ofrenda.WALK + Ofrenda.WALK_T - 6, "g_stand").put(Ofrenda.DOOR_OPEN - 6, "g_door")
                .put(Ofrenda.CLIMB, "g_climb").put(Ofrenda.BOARD, "g_drive");
        // Act II, at the wheel (Road)
        G_CLIP.put(Ofrenda.ROAD + 20, "g_groove").put(Ofrenda.SINGALONG - 2, "g_singalong")
                .put(Ofrenda.PIG_SEEN + 6, "g_startle").put(Ofrenda.THROUGH + 2, "g_brake").put(Ofrenda.SORRY - 8, "g_lookback")
                .put(Ofrenda.DELICIOUS - 4, "g_sniff").put(Ofrenda.PIG_RISE, "g_wheel").put(Ofrenda.MIRROR, "g_mirror").put(Ofrenda.GORGEOUS - 4, "g_admire")
                .put(Ofrenda.HONESTLY - 4, "g_honest").put(Ofrenda.IKNOW - 4, "g_smug")
                .put(Ofrenda.IKNOW + 40, "g_groove").put(Ofrenda.ECTO - 4, "g_coax")
                .put(Ofrenda.COMEON - 4, "g_crank").put(Ofrenda.RIDE - 6, "g_chin").put(Ofrenda.GIGANTE - 4, "g_alarm").put(Ofrenda.JOKE - 4, "g_panic")
                .put(Ofrenda.GRAB - 2, "g_hold").put(Ofrenda.FLING, "g_flat").put(Ofrenda.GRACIAS - 6, "g_dazed").put(Ofrenda.REVEAL, "g_awe")
                .put(Ofrenda.COAST, "g_wheel");
        // Act III, the line (Rope)
        G_CLIP.put(Ofrenda.OUT - 2, "g_getout").put(Ofrenda.LOOKS, "g_cars").put(Ofrenda.PAT_ROOF - 6, "g_roofpat").put(Ofrenda.CHEER, "g_stand")
                .put(Ofrenda.THUMP, "g_vip").put(Ofrenda.ARRIVE - 6, "g_stand")
                .put(Ofrenda.AUTOGRAPH - 18, "g_adored").put(Ofrenda.BOO2 + 2, "g_royal").put(Ofrenda.TICKET, "g_present")
                .put(Ofrenda.GULL, "g_snatched").put(Ofrenda.GENTLEMEN - 4, "g_gentlemen").put(Ofrenda.LOOKAT + 4, "g_wait").put(Ofrenda.NEXT + 3, "g_thanks").put(Ofrenda.PALM - 2, "g_palmed").put(Ofrenda.HOGGO + 11, "g_duck")
                .put(Ofrenda.JAM - 6, "g_stand").put(Ofrenda.FIT - 4, "g_fit").put(Ofrenda.BACK_LOOK + 6, "g_huh").put(Ofrenda.FINALBOSS - 2, "g_ego")
                .put(Ofrenda.WHOAMI - 2, "g_whoami").put(Ofrenda.SCRUFF, "g_dangle").put(Ofrenda.DROP, "g_plonk").put(Ofrenda.WAIT_LINE - 4, "g_crossed")
                .put(Ofrenda.SIDLE - 2, "g_sidle").put(Ofrenda.SPLIT - 12, "g_poke").put(Ofrenda.PERFECTO - 4, "g_perfecto").put(Ofrenda.TINY + 14, "g_notlast").put(Ofrenda.JEFE + 4, "g_perk")
                .put(Ofrenda.JEFE + 16, "g_stand").put(Ofrenda.BACKUP + 6, "g_royal").put(Ofrenda.TOLD_AT - 6, "g_stand").put(Ofrenda.GULL_LOOK, "g_glare")
                .put(Ofrenda.TOLD - 4, "g_told").put(Ofrenda.ENTER, "g_glide").put(Ofrenda.CLOSEIT - 3, "g_closeit").put(Ofrenda.PREP, "g_ready");
        // Act IV, the show (Room)
        G_CLIP.put(Ofrenda.ROOM - 8, "g_charge").put(Ofrenda.GREET1 - 5, "g_buenas").put(Ofrenda.MISSME - 3, "g_missme").put(Ofrenda.LOVE - 6, "g_love").put(Ofrenda.ROADIE + 4, "g_huh")
                .put(Ofrenda.MAESTRO + 30, "g_stand").put(Ofrenda.MAESTRO + 53, "g_patted").put(Ofrenda.MAESTRO + 92, "g_pat").put(Ofrenda.WISPS, "g_stand")
                .put(Ofrenda.SUN - 2, "g_vip").put(Ofrenda.GREET3 - 4, "g_fling").put(Ofrenda.GREET3 + 34, "g_huh").put(Ofrenda.GREET3 + 66, "g_vip")
                .put(Ofrenda.MICCALL + 6, "g_perk").put(Ofrenda.HAPPY, "g_love").put(Ofrenda.WIDE4, "g_vip")
                .put(Ofrenda.ANN_ONE - 6, "g_ego").put(Ofrenda.CARD4 + 2, "g_card").put(Ofrenda.CARD4 + 50, "g_card_near").put(Ofrenda.CARD4 + 82, "g_card_over").put(Ofrenda.CARD4 + 112, "g_card_huh")
                .put(Ofrenda.CRAZY - 2, "g_card_shake").put(Ofrenda.CRAZY + 28, "g_card_laugh").put(Ofrenda.SOFT, "g_card_lower").put(Ofrenda.GROIDS - 8, "g_groids")
                .put(Ofrenda.DIM + 4, "g_vip").put(Ofrenda.ANN_MEX - 4, "g_mc_mex").put(Ofrenda.IN_MEX - 4, "g_fling_mex").put(Ofrenda.ANN_ZERO - 4, "g_mc_zero").put(Ofrenda.IN_ZERO - 4, "g_fling_zero")
                .put(Ofrenda.ANN_BLIND - 4, "g_mc_blind").put(Ofrenda.IN_BLIND - 4, "g_fling_blind").put(Ofrenda.ANN_MELVIN - 4, "g_mc_melvin").put(Ofrenda.IN_MELVIN - 4, "g_fling_melvin").put(Ofrenda.BACK4 + 8, "g_host").put(Ofrenda.GETUP - 8, "g_getup").put(Ofrenda.ANN_GO - 8, "g_noise")
                .put(Ofrenda.HOLA - 22, "g_bar").put(Ofrenda.HOLA - 4, "g_hola").put(Ofrenda.PAT_HAND, "g_patted").put(Ofrenda.TAKEN + 8, "g_bar").put(Ofrenda.SLUMP, "g_fold")
                .put(Ofrenda.CLAP, "g_jolt").put(Ofrenda.DRINKS, "g_reach").put(Ofrenda.SOULFIRE, "g_amazed").put(Ofrenda.WHYSTART - 4, "g_grin")
                .put(Ofrenda.NOTABLE - 24, "g_notable").put(Ofrenda.CLINK - 30, "g_clink").put(Ofrenda.GOES, "g_vip")
                .put(Ofrenda.AIR4 - 4, "g_airguitar").put(Ofrenda.RIDE4 - 4, "g_conga")
                .put(Ofrenda.DARK4 + 12, "g_listen").put(Ofrenda.TAP - 6, "g_listen").put(Ofrenda.TAP + 2, "g_huh").put(Ofrenda.FORME - 2, "g_little")
                .put(Ofrenda.FORME + 26, "g_salsa").put(Ofrenda.LASTHIT, "g_hurrah").put(Ofrenda.LENS - 2, "g_photobomb");
    }

    /** How far through his flight he is: the points of FLIGHT (0 .. its last), slow out of the photo, easing into the landing. */
    private static double flown(float t) {
        double k = Mth.clamp((t - Ofrenda.POP) / (Ofrenda.LAND - Ofrenda.POP), 0, 1);
        return (FLIGHT.length - 1) * (k < 0.85 ? k * 1.04 : 0.884 + 0.116 * (1 - Math.pow(Math.max(0, 1 - (k - 0.85) / 0.15), 1.6)));
    }

    /** Along his flight, a smooth curve through FLIGHT. */
    private static Vec3 flight(double u) {
        int i = Mth.clamp((int) u, 0, FLIGHT.length - 2);
        double f = Mth.clamp(u - i, 0, 1);
        Vec3 a = FLIGHT[Math.max(0, i - 1)], b = FLIGHT[i], c = FLIGHT[i + 1], d = FLIGHT[Math.min(FLIGHT.length - 1, i + 2)];
        return new Vec3(spline(a.x, b.x, c.x, d.x, f), spline(a.y, b.y, c.y, d.y, f), spline(a.z, b.z, c.z, d.z, f));
    }

    private static double spline(double a, double b, double c, double d, double f) {
        return 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f);
    }

    /** In the air between the photo and the altar. */
    public static boolean flying(float t) { return t >= Ofrenda.POP && t < Ofrenda.LAND; }

    /** Hanging upside down, 0..1 (g_hang is over already when he comes down into the picture; g_unflip turns him back). */
    public static double flip(float t) {
        if (t < Ofrenda.SWOOP3 + 12 || t >= Ofrenda.UPRIGHT + 12) return 0;
        return t < Ofrenda.UPRIGHT ? 1 : 1 - smooth((t - Ofrenda.UPRIGHT) / 12);
    }

    /** He is there (from the moment he starts to push out of the photo to the end). */
    public static boolean ghostShown(float t) { return t >= Ofrenda.RISE && !pov(t); }

    /** We look out of his own eyes at them (OfrendaCamera's "gawk"), or at the ticket in front of him ("ticket"): he is not in the
     *  picture. (Act II's mirror shot looks back at him from the mirror: what it shows him.) */
    public static boolean pov(float t) {
        return t >= Ofrenda.HUSH + 32 && t < Ofrenda.TADA2 - 10 || t >= Ofrenda.READ - 2 && t < Ofrenda.FLICK + 26;
    }

    /** The driver's door: open from when he pulls it until he is sat. */
    /** A mark beside the parked van (blocks east, north of where it parks, as framed at a plain van's size), moved out with its size. */
    private static Vec3 byVan(double x, double z) { return FinaleSet.PARKING.add(x * Road.VAN_SCALE, 0, z * Road.VAN_SCALE); }

    public static boolean doorOpen(float t) {
        return t >= Ofrenda.DOOR_OPEN && t < Ofrenda.DOOR_SHUT || t >= Ofrenda.OUT - 4 && t < Ofrenda.OUT + Ofrenda.OUT_T + 6;
    }

    /** He sits in the van from {@link Ofrenda#BOARD} until he gets out at the venue (Act III: {@link Ofrenda#OUT}). */
    public static boolean inVan(float t) { return t >= Ofrenda.BOARD && t < Ofrenda.OUT; }

    /** How far open his wings are, 0 tucked to 1 spread (the g_* clips: keep in step): spread for the ta-da, the bow and the scream. */
    public static double wings(float t) {
        if (t >= Ofrenda.POP && t < Ofrenda.PREEN) return Cam01.window(t, Ofrenda.POP + 10, Ofrenda.POP + 16, Ofrenda.SHOCK + 4, Ofrenda.SHOCK + 14);
        if (t >= Ofrenda.BOW && t < Ofrenda.FAINT_LANDS + 2) return Cam01.window(t, Ofrenda.BOW + 4, Ofrenda.BOW + 12, Ofrenda.FAINT_LANDS - 6, Ofrenda.FAINT_LANDS + 2);
        if (t >= Ofrenda.SCREAM_AT && t < Ofrenda.CHASE + 6) return Cam01.window(t, Ofrenda.SCREAM_AT, Ofrenda.SCREAM_AT + 6, Ofrenda.CHASE - 8, Ofrenda.CHASE);
        // Act III: flung open at "Do you know who I AM?!"
        if (t >= Ofrenda.WHOAMI - 2 && t < Ofrenda.SCRUFF + 6) return Cam01.window(t, Ofrenda.WHOAMI - 2, Ofrenda.WHOAMI + 4, Ofrenda.SCRUFF - 6, Ofrenda.SCRUFF);
        return 0;
    }

    /** Small easing helpers shared with the camera (pure). */
    public static final class Cam01 {
        private Cam01() {}
        public static double ramp(float t, float a, float b) { return smooth((t - a) / Math.max(1e-3F, b - a)); }
        public static double window(float t, float a, float b, float c, float d) { return Math.min(ramp(t, a, b), 1 - ramp(t, c, d)); }
    }

    public static Pose ghost(float t) {
        String clip = G_CLIP.at(t);
        float since = G_CLIP.since(t);
        if (t >= Ofrenda.SHUT) return new Pose(Room.ghostAt(t), Room.ghostYaw(t), clip, since, "", Room.ghostShown(t));
        if (t >= Ofrenda.OUT) return new Pose(Rope.ghostAt(t), Rope.ghostYaw(t), clip, since, "", Rope.ghostShown(t));
        if (inVan(t)) {
            Van v = van(t);
            // turned to the window as he says it (the dash would hide his mouth)
            float out = -50F * (float) Cam01.window(t, Ofrenda.BOARD + 6, Ofrenda.BOARD + 16, Ofrenda.START - 8, Ofrenda.START + 4);
            return new Pose(v.local(SEAT_X + Road.lean(t), SEAT_Y, SEAT_Z), v.yaw + out + Road.turn(t), clip, since, "", ghostShown(t));
        }
        if (flying(t)) {
            Vec3 at = flight(flown(t)), way = flight(flown(t + 0.6F)).subtract(flight(flown(t - 0.6F)));
            // facing the way he flies, out to us as he comes out of the photo and as he lands
            float yaw = way.horizontalDistanceSqr() < 1e-5 ? 0F : yawTo(Vec3.ZERO, way);
            float turn = (float) Cam01.window(t, Ofrenda.POP + 8, Ofrenda.POP + 16, Ofrenda.LAND - 12, Ofrenda.LAND - 3);
            return new Pose(at, Mth.wrapDegrees(yaw) * turn, clip, since, "", true);
        }
        double up = t < Ofrenda.POP ? 0 : HOVER + 0.05 * Math.sin(t * 0.11);
        return new Pose(G_PATH.at(t).add(0, up, 0), G_PATH.yaw(t), clip, since, "", ghostShown(t));
    }

    /** His eyes. */
    public static Vec3 face(float t) {
        Pose g = ghost(t);
        double f = flip(t);
        return g.local(GHOST_FACE, 0, Mth.lerp(f, GHOST_EYE, HANG_LIFT / 16 * GHOST_SCALE - GHOST_EYE));
    }

    /** His middle (chest height), for wider framings. */
    public static Vec3 middle(float t) {
        return ghost(t).at.add(0, GHOST_TOP * 0.55, 0);
    }

    // ------------------------------------------------------------------ the van

    /** The old van: where its base is, which way it faces, how far it has rolled (the wheels), the engine and how long it has run. */
    /** {@code form}: how much of it there is (0 before he summons it, a little over 1 as it overshoots, then 1). */
    /** {@code pitch}: its nose up (degrees: up a hill, swinging from La Mano's grip), {@code roll}: over to its left (Act II: Road). */
    public record Van(Vec3 at, float yaw, double rolled, boolean engine, float engineFor, double speed, float form, float pitch, float roll,
                      float scale) {
        public Van(Vec3 at, float yaw, double rolled, boolean engine, float engineFor, double speed, float form) {
            this(at, yaw, rolled, engine, engineFor, speed, form, 0F, 0F, Road.VAN_SCALE);
        }

        /** A point in van space (x to its left, z forward, as CaravanEntity.local; tipped with its pitch; times its scale) in the
         *  world. */
        public Vec3 local(double x, double y, double z) {
            x *= scale;
            y *= scale;
            z *= scale;
            float r = yaw * Mth.DEG_TO_RAD, p = pitch * Mth.DEG_TO_RAD;
            Vec3 f = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), l = new Vec3(Mth.cos(r), 0, Mth.sin(r));
            double fz = z * Mth.cos(p) - y * Mth.sin(p), uy = z * Mth.sin(p) + y * Mth.cos(p);
            return at.add(f.x * fz + l.x * x, uy, f.z * fz + l.z * x);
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
        if (t >= Ofrenda.ROAD) return Road.van(t);
        float dt = t - Ofrenda.DRIVE;
        double s = rolled(dt), v = rolled(dt + 0.5F) - rolled(dt - 0.5F);
        return new Van(FinaleSet.PARKING.add(0, 0, s), 0F, s, t >= Ofrenda.START, Math.max(0, t - Ofrenda.START), v, vanForm(t));
    }

    /** The van's ghost coming out of nothing: eased out with a little overshoot (1.07 at its peak), the curve of CaravanEntity.form. */
    public static float vanForm(float t) {
        if (t < Ofrenda.SUMMON) return 0F;
        float k = Math.min(1F, (t - Ofrenda.SUMMON) / Ofrenda.FORM_T), c = 1.9F;
        return k >= 1 ? 1F : Math.max(0.04F, 1 + (c + 1) * (float) Math.pow(k - 1, 3) + c * (float) Math.pow(k - 1, 2));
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

    /**
     * The ticket's ghost (2026-12-17, the user: "when he holds the ticket make sure that its in front of him and not in his hand"): up
     * out of the real one (TAKE), tumbling, and it hangs in the air in front of him at his chest, facing him, upside down until he
     * flicks it round; his scream blows it away over the road. The real one stays on the altar.
     */
    public static Ticket ghostTicket(float t) {
        if (t >= Ofrenda.TICKET) return Rope.ticket(t);
        if (t < Ofrenda.TAKE || t >= Ofrenda.SCREAM_AT + 26) return new Ticket(FinaleSet.TICKET, 0, 0, 0, false);
        Pose g = ghost(Math.min(t, Ofrenda.SCREAM_AT));
        float bob = (float) Math.sin(t * 0.17);
        Vec3 held = g.local(1.12, 0, 0.5 + 0.04 * bob);
        double k = smooth((t - Ofrenda.TAKE) / 16);
        Vec3 at = FinaleSet.TICKET.lerp(held, k).add(0, Math.sin(k * Math.PI) * 0.45, 0);
        float yaw = TICKET_YAW + Mth.wrapDegrees(180F - g.yaw() - TICKET_YAW) * (float) k;
        // tumbling up out of the altar, upside down by the time it is in front of him; the flick turns it the right way up
        float roll = 540F * (float) k + 180F * (float) smooth((t - Ofrenda.FLICK) / 7) + 3F * bob;
        float pitch = Mth.lerp((float) k, TICKET_PITCH, -24F);
        if (t >= Ofrenda.SCREAM_AT) {
            float d = t - Ofrenda.SCREAM_AT;
            at = at.add(0.05 * d, 0.02 * d + 0.004 * d * d, 0.28 * d);
            roll += 34F * d;
            pitch += 27F * d;
        }
        return new Ticket(at, yaw, pitch, roll, true);
    }

    /** The ticket's ghost's size. */
    public static final float GHOST_TICKET = 0.72F;

    // ------------------------------------------------------------------ the photo

    /**
     * His photo: half turned away, smirking, winking ("" as it was taken: tools/finale_props/src/portrait.py; never staring out of it).
     * At EYE_OPEN the shut eye opens and he glances one way ("left"), the other ("right"), and winks again; once he is out of it the picture is empty ("empty"). It rattles before he
     * comes, shakes with him stuck in it, and rocks when he is out.
     */
    public record Photo(Vec3 at, float yaw, float pitch, float roll, String skin) {}

    public static final String[] PHOTOS = {"left", "right", "empty"};

    public static Photo photo(float t) {
        String skin = t < Ofrenda.EYE_OPEN ? "" : t < Ofrenda.LOOK_B ? "left" : t < Ofrenda.SMIRK ? "right" : t < Ofrenda.RISE ? "" : "empty";
        float pitch = -6, roll = 0, yaw = 0;
        if (t >= Ofrenda.RATTLE && t < Ofrenda.POP) {
            float how = t < Ofrenda.RISE ? 0.4F + 0.6F * (t - Ofrenda.RATTLE) / (Ofrenda.RISE - Ofrenda.RATTLE) : 0.55F;
            roll = 4.5F * how * Mth.sin(t * 2.3F);
            yaw = 5F * how * Mth.sin(t * 1.7F + 1);
        } else if (t >= Ofrenda.POP && t < Ofrenda.POP + 60) {
            float d = t - Ofrenda.POP, e = (float) Math.exp(-d / 14F);
            pitch -= 12F * e * Math.abs(Mth.cos(d * 0.5F));
            roll = 9F * e * Mth.sin(d * 0.6F);
        }
        return new Photo(FinaleSet.PHOTO, yaw, pitch, roll, skin);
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
