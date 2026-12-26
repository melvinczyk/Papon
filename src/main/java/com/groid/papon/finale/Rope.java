package com.groid.papon.finale;

import com.groid.papon.finale.OfrendaBlocking.Ease;
import com.groid.papon.finale.OfrendaBlocking.Path;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act III's blocking, "the line" (docs/FINALE.md §7): pure functions of scene time, as {@link OfrendaBlocking} and {@link Road}. He is late:
 * the line goes round the block, two Mutant Zombies keep the door, and every boss is already inside. The line is the pack's mobs, drawn
 * client-side by id from whichever mods are loaded (a vanilla stand-in otherwise: {@link Who#fallback}); none is ever spawned.
 *
 * <p>The forecourt (FinaleSet: paved at {@link #Y}): the doors in the venue's front (x 10..17, z 566) under the marquee; the rope across
 * them at {@link #ROPE_Z}; the line from the door east along the front ({@link #LINE_Z}) and round the corner back toward the road along
 * {@link #TAIL_X}. Mobs face the way the line goes (west along the front, +z along the tail).
 */
public final class Rope {
    private Rope() {}

    /** The forecourt's floor. */
    public static final double Y = FinaleSet.TOP;
    private static final double HOV = OfrendaBlocking.HOVER;

    // ------------------------------------------------------------------ the set

    /** The Skyline (the players' now: his old car from phase three), parked east of where the van stops, nose to the venue. */
    public static final Vec3 SKYLINE = new Vec3(FinaleSet.ROAD_X + 5.1, Y, FinaleSet.Z_PARK + 0.4);
    /** The velvet rope across the doors: its two brass posts (the prop "rope" spans ROPE_LEN = 6.25 blocks). */
    public static final double ROPE_Z = 562.2, POST_W = 10.35, POST_E = POST_W + 6.25;
    /** The line along the front, and its tail back toward the road. */
    public static final double LINE_Z = 562.3, TAIL_X = 34.5;
    /** The two doors' hinges (each leaf 3.5 wide: the "door" prop) and how far open they are (degrees). */
    public static final Vec3 HINGE_W = new Vec3(10.0, Y, 566.2), HINGE_E = new Vec3(17.0, Y, 566.2);
    /** Where the seagull sits on the marquee's lit edge, pecking at his ticket. */
    public static final Vec3 PERCH = new Vec3(12.4, Y + 5.5, 562.2);

    /** The west door's swing (0 shut .. 90 wide open, toward the street): pushed open by the trumpeter coming out for air, held open,
     *  swung shut behind the two of them. */
    public static float doorW(float t) { return (float) (80 * (OfrendaBlocking.Cam01.window(t, NEXT + 4, NEXT + 14, UNJAM + 12, UNJAM + 22) + smooth(ramp(t, OUTSIDE - 6, OUTSIDE + 4)) * (1 - smooth(ramp(t, DOORSHUT - 12, DOORSHUT)))) + inward(t)); }

    /** The east door: shut, till he bursts through both. */
    public static float doorE(float t) { return (float) (jolt(t) + inward(t)); }

    /** What the door that is not open does about somebody being pushed through the one that is. */
    private static double jolt(float t) {
        if (t < JAM || t > UNJAM + 16) return 0;
        double k = Math.exp(-(t - JAM) / 4);
        for (int at = HEAVE + 6; at <= UNJAM; at += 13) if (t >= at) k = Math.max(k, (at == UNJAM ? 1.6 : 1) * Math.exp(-(t - at) / 4));
        return 7 * k * Math.abs(Math.cos(t * 1.3));
    }

    /** From inside (Act IV): burst open for him; rattled by whatever is going on out there; open, very slowly, for a slime; and for the five from the start. */
    private static double inward(float t) {
        double open = OfrendaBlocking.Cam01.window(t, ROOM - 1, ROOM + 4, ROOM + 60, ROOM + 84) + OfrendaBlocking.Cam01.window(t, SLIME_IN, SLIME_IN + 16, SLIME_IN + 74, SLIME_IN + 98) + OfrendaBlocking.Cam01.window(t, BACK4 - 2, BACK4 + 6, BACK4 + 60, BACK4 + 90), shake = 0;
        for (int b : new int[]{0, 26, 38, 66}) if (t >= BOOM + b && t < BOOM + b + 22) shake += 17 * Math.exp(-(t - BOOM - b) / 7) * Math.min(1, (t - BOOM - b) / 1.5) * (0.62 + 0.38 * Math.cos((t - BOOM - b) * 1.25));
        return -84 * open - shake;
    }

    /** A prop of the forecourt's (meshes/finale_MESH.json, drawn by client/OfrendaScript and the animatic alike). */
    public record Prop(String mesh, Vec3 at, float yaw, float pitch, float roll, float scale) {}

    /** On the altar, what his death left behind him in the sand (2026-12-25): the flowers he turned into, and the coupon, "To my champion, thank you". */
    public static final List<Prop> KEEPS = List.of(new Prop("end_flowers_0", FinaleSet.spot(-17, 0.6, 22), 20F, 0F, 0F, 0.4F), new Prop("end_flowers_1", FinaleSet.spot(16, 0.6, 22.5), 200F, 0F, 0F, 0.4F),
            new Prop("end_flowers_2", FinaleSet.spot(1, 0.4, 24), 90F, 0F, 0F, 0.3F), new Prop("end_coupon", FinaleSet.spot(11, 9.4, 14.2), -10F, -16F, 0F, 0.105F));

    /** The forecourt's props at a time: the rope on its two posts, the doors (hinged at their outer edges, opening to the street). */
    public static List<Prop> props(float t) {
        List<Prop> out = new ArrayList<>();
        if (t < COAST) out.addAll(KEEPS);
        if (t >= ROAD) Room.pole(t, out);
        if (!on(t)) return out;
        // the rope: gone with everything else out there once the slime has been
        if (t < BOOM) {
            out.add(new Prop("stanchion", new Vec3(POST_W, Y, ROPE_Z), 0F, 0F, 0F, 1F));
            out.add(new Prop("stanchion", new Vec3(POST_E, Y, ROPE_Z), 0F, 0F, 0F, 1F));
            out.add(new Prop("rope", new Vec3(POST_W, Y - 0.78 * OfrendaBlocking.Cam01.window(t, NEXT, NEXT + 5, UNJAM + 16, UNJAM + 22), ROPE_Z), 0F, 0F, 0F, 1F));
        }
        out.add(new Prop("door", HINGE_W, doorW(t), 0F, 0F, 1F));
        out.add(new Prop("door", HINGE_E, 180F - doorE(t), 0F, 0F, 1F));
        Room.props(t, out);
        return out;
    }

    // ------------------------------------------------------------------ the cast

    /**
     * Someone in the scene: their name (marks, cues), the entity they are drawn as and the vanilla stand-in when that mod is missing, the
     * size they are drawn at, their body for the simulator (half width, half depth, height, in blocks at that size), {@code variant} (a
     * slime's size, a mariachi's role) and where they are.
     */
    public record Who(String name, String id, String fallback, float scale, double hx, double hz, double h, int variant, Function<Float, Act> at) {
        public Act act(float t) {
            Act a = at.apply(t);
            if (Room.dances(name, id, a, t)) a = a.doing(Room.dance(name, t), Room.danceFrom(name, t));
            else a = Room.about(name, id, a, t);
            // the queue makes way for whoever is too big for the door (Room.looksIn)
            return a.shown() && (Room.cleared(name, a.at(), t) || a.at().y > Y - 4 && a.at().z < FinaleSet.VENUE_Z0 && a.at().z > 556 && a.at().x > 21 && a.at().x < 31 && Room.looksIn(t))
                    ? new Act(a.at(), a.yaw(), a.headYaw(), a.headPitch(), false, a.anim(), a.since(), a.walk(), a.pitch(), a.roll(), a.size(), a.k()) : a;
        }
    }

    /**
     * Where one is at a time: feet, body yaw, head turned (degrees, + to its left) and pitched (+ down), shown, its act ("" idle,
     * "walk", "roar", "slam", "fly", "perch", "squish", the trumpeter's "out", "mop", "double", "wave", "hyped", "in") since when,
     * how fast it walks (blocks a tick: the legs), its tilt (pitch + nose down, roll), a size factor and {@code k} (the gull's flight,
     * the slime's squish).
     */
    public record Act(Vec3 at, float yaw, float headYaw, float headPitch, boolean shown, String anim, float since, float walk, float pitch,
                      float roll, float size, float k) {
        static Act still(Vec3 at, float yaw, boolean shown) { return new Act(at, yaw, 0F, 0F, shown, "", 0F, 0F, 0F, 0F, 1F, 0F); }

        Act head(float yaw, float pitch) { return new Act(at, this.yaw, yaw, pitch, shown, anim, since, walk, this.pitch, roll, size, k); }

        Act doing(String a, float from) { return new Act(at, yaw, headYaw, headPitch, shown, a, from, walk, pitch, roll, size, k); }
    }

    /** When the act begins: everyone at their places from PARKED, gone at the fade. */
    private static boolean on(float t) { return t >= COAST && t < END; }

    public static final List<Who> CAST = new ArrayList<>();

    // ------------------------------------------------------------------ him

    /** His marks: the rope; set down at the back; bumped back by the split; between the bouncers; inside. */
    public static final Vec3 ROPE_MARK = new Vec3(13.6, Y + HOV, 560.7),
            SET_MARK = new Vec3(TAIL_X, Y + HOV, 547.4), BUMP_MARK = new Vec3(TAIL_X, Y + HOV, 545.8),
            TOLD_MARK = new Vec3(13.6, Y + HOV, 560.9), SILL = new Vec3(12.0, Y + HOV, 564.2), READY_MARK = new Vec3(13.6, Y + HOV, 563.8);

    /** Round the cars on his way to the line: out in front of them, then across the lot. */
    private static final Vec3 W1 = new Vec3(16.0, Y + HOV, 544.8), W3 = new Vec3(29.4, Y + HOV, 558.6), W4 = new Vec3(26.0, Y + HOV, 559.1);
    /** A step up to the open door; out from under what comes through it; back, to watch it stick. */
    public static final Vec3 STEP_MARK = new Vec3(13.1, Y + HOV, 561.2), BACK_MARK = new Vec3(8.4, Y + HOV, 558.7), SIDE_MARK = new Vec3(8.6, Y + HOV, 559.4), EGO_MARK = new Vec3(13.2, Y + HOV, 558.7);

    private static final Path PATH, UP;
    /** The bouncer (east) who carries him: its route; the west one stands. */
    private static final Path CARRIER, WEST, HOG;
    private static final Vec3 HOG_AT = new Vec3(23.4, Y, 562.5), HOG1 = new Vec3(18.6, Y, 559.6), HOG2 = new Vec3(13.6, Y, 559.5), HOG3 = new Vec3(11.8, Y, 562.4), HOG_JAM = new Vec3(11.8, Y, 564.9);
    private static final double CARRY_V = 0.32;
    public static final Vec3 BOUNCER_W = new Vec3(8.7, Y, 563.3), BOUNCER_E = new Vec3(18.3, Y, 563.3), GRAB_AT = new Vec3(14.1, Y, 560.8), PUSH_W = new Vec3(10.0, Y, 562.1), PUSH_E = new Vec3(13.7, Y, 562.1),
            DROP_AT = new Vec3(TAIL_X - 2.4, Y, 545.6);

    static {
        OfrendaBlocking.Van v = OfrendaBlocking.van(OUT);
        Vec3 seat = v.local(OfrendaBlocking.SEAT_X, OfrendaBlocking.SEAT_Y, OfrendaBlocking.SEAT_Z),
                doorway = v.local(OfrendaBlocking.SEAT_X + 1.05, OfrendaBlocking.SEAT_Y + 0.15, OfrendaBlocking.SEAT_Z),
                out = v.local(2.2, 0, -0.35).add(0, HOV, 0), pat = v.local(1.78, 0, -0.1).add(0, HOV, 0);
        float vy = v.yaw();
        Path p = Path.at(OUT, seat, vy).move(OUT + OUT_T * 0.45F, doorway, vy - 90F, Ease.IN).move(OUT + OUT_T, out, vy - 90F, Ease.OUT)
                // the Skyline gleaming beside his van (to his right as he gets out); back to the van, in to it, a pat on its roof
                .hold(LOOKS).turnTo(-90F, 10).hold(LOOKS + 22).turnTo(90F, 12).hold(PAT_ROOF - 10).move(PAT_ROOF - 2, pat, 90F, Ease.INOUT)
                // the cheer inside: he turns to the venue
                .hold(CHEER + 2).turnTo(-20F, 14)
                // off past the line, chin up: out between the two cars, across the lot to the line, along its front to the rope
                // (even pace, 0.3 a tick: each eased end twice as long as the same distance at speed)
                .hold(THUMP).move(THUMP + 32, W1, OfrendaBlocking.yawTo(pat, W1), Ease.IN).move(THUMP + 80, W3, OfrendaBlocking.yawTo(W1, W3), Ease.LINEAR)
                .move(THUMP + 88, W4, 80F, Ease.LINEAR).move(ARRIVE, ROPE_MARK, 90F, Ease.OUT).turnTo(0F, 8)
                // what a noise! For him? Round to them; and, much moved, back to the door
                .hold(UPROAR + 20).turnTo(-84F, 14).hold(BOO2 - 2).turnTo(-118F, 8).hold(BOO2 + 40).turnTo(0F, 10)
                // the ticket held up, then the gull
                .hold(TICKET - 4).move(TICKET + 6, ROPE_MARK.add(0, 0.1, 0.2), 0F, Ease.INOUT)
                // the gull: up on his toes after it; down again, hurt
                .hold(NONO + 4).move(NONO + 14, ROPE_MARK.add(-0.2, 0.45, 0.1), -6F, Ease.OUT).hold(WAIL - 8).move(WAIL + 6, ROPE_MARK.add(-0.2, 0, 0), 0F, Ease.INOUT).hold(GENTLEMEN - 22).move(GENTLEMEN - 4, ROPE_MARK, 0F, Ease.INOUT)
                // for him! A step up; no. Out of its way; back, to see it try
                .hold(NEXT + 10).move(PALM - 2, STEP_MARK, 6F, Ease.INOUT).hold(HOGGO + 12).move(HOGGO + 27, BACK_MARK, -80F, Ease.INOUT)
                .hold(HOGGO + 30).move(JAM - 6, SIDE_MARK, OfrendaBlocking.yawTo(SIDE_MARK, new Vec3(11.9, Y, 563.4)), Ease.INOUT)
                .hold(FIT - 12).move(FIT - 3, SIDE_MARK, OfrendaBlocking.yawTo(SIDE_MARK, new Vec3(12.6, Y, 560.6)), Ease.INOUT)
                .hold(BACK_LOOK + 12).move(FINALBOSS - 3, EGO_MARK, 0F, Ease.INOUT).hold(SCRUFF);
        PATH = p;

        // back up the line, chin up: from the back along its tail, round the corner, along the front to the rope
        Vec3 c1 = new Vec3(TAIL_X - 2.4, Y + HOV, 545.8), c2 = new Vec3(TAIL_X - 2.4, Y + HOV, 559.6), c3 = new Vec3(17.4, Y + HOV, 560.4);
        double d0 = BUMP_MARK.distanceTo(c1), d1 = c1.distanceTo(c2), d2 = c2.distanceTo(c3), d3 = c3.distanceTo(TOLD_MARK), d = d0 + d1 + d2 + d3;
        float go = BACKUP + 10, span = TOLD_AT - go;
        UP = Path.at(BACKUP, BUMP_MARK, 0F).hold(go).move(go + (float) (span * d0 / d), c1, -30F, Ease.IN)
                .move(go + (float) (span * (d0 + d1) / d), c2, 0F, Ease.LINEAR).move(go + (float) (span * (d0 + d1 + d2) / d), c3, 90F, Ease.LINEAR)
                .move(TOLD_AT, TOLD_MARK, 0F, Ease.OUT);

        // the east bouncer: steps over to him as he shouts, walks him back down the line, and walks back to its post
        Path c = Path.at(COAST, BOUNCER_E, 180F).hold(JAM - 20);
        c.walk(PUSH_E, 0.19).turnTo(0F, 5).hold(UNJAM + 12).turnTo(OfrendaBlocking.yawTo(PUSH_E, EGO_MARK), 10).hold(WHOAMI + 8);
        c.walk(GRAB_AT, 0.12).turnTo(OfrendaBlocking.yawTo(GRAB_AT, EGO_MARK), 6).hold(CARRY);
        c.walk(new Vec3(18.6, Y, 559.2), CARRY_V).walk(new Vec3(30.4, Y, 559.0), CARRY_V).walk(new Vec3(31.6, Y, 548.4), CARRY_V).walk(DROP_AT, CARRY_V);
        float drop = c.end();
        c.turnTo(OfrendaBlocking.yawTo(DROP_AT, SET_MARK), 4).hold(DROP + 30);
        c.walk(new Vec3(26.6, Y, 546.2), 0.2).walk(new Vec3(26.6, Y, 558.8), 0.2).walk(new Vec3(18.6, Y, 559.2), 0.2).walk(BOUNCER_E, 0.2).turnTo(180F, 10);
        CARRIER = c;
        // the west one: over to him with its hand up, out of the way, a shoulder to it, and home
        WEST = Path.at(COAST, BOUNCER_W, 180F).hold(NEXT + 6);
        WEST.walk(new Vec3(12.5, Y, 563.9), 0.26).turnTo(OfrendaBlocking.yawTo(new Vec3(12.5, Y, 563.9), STEP_MARK), 4).hold(HOGGO + 14);
        WEST.walk(new Vec3(8.9, Y, 562.6), 0.2).turnTo(-120F, 6).hold(JAM - 6);
        WEST.walk(PUSH_W, 0.15).turnTo(0F, 5).hold(UNJAM + 12).turnTo(OfrendaBlocking.yawTo(PUSH_W, EGO_MARK), 10).hold(CARRY + 6);
        WEST.walk(BOUNCER_W, 0.12).turnTo(180F, 10);
        // and whoever it was for: out of the line, round, and through the door as far as it goes
        HOG = Path.at(COAST, HOG_AT, 90F).hold(HOGGO);
        Vec3[] way = {HOG_AT, HOG1, HOG2, HOG3, HOG_JAM};
        double all = 0, gone = 0;
        for (int i = 1; i < way.length; i++) all += way[i].distanceTo(way[i - 1]);
        for (int i = 1; i < way.length; i++) {
            gone += way[i].distanceTo(way[i - 1]);
            float yaw = HOG.lastYaw(), next = i == way.length - 1 ? 0F : OfrendaBlocking.yawTo(way[i], way[i + 1]);
            HOG.move((float) (HOGGO + (HOG_T - 1) * gone / all), way[i], yaw + Mth.wrapDegrees(next - yaw), Ease.LINEAR);
        }
        if (Math.abs(drop - DROP) > 6) throw new IllegalStateException("the carry reaches the drop at " + drop + ", DROP is " + DROP);
    }

    /** He is in the act's hands from OUT (Act III) on. */
    public static boolean act3(float t) { return t >= OUT; }

    /** In the bouncer's hand. */
    public static boolean held(float t) { return t >= SCRUFF + 6 && t < DROP + 4; }

    /** Where he is: the path; the bouncer's grip, set down, the sidles and the slap, bumped back; up the line again; in. */
    public static Vec3 ghostAt(float t) {
        if (t < SCRUFF) return bob(PATH.at(t), t);
        Vec3 grip = hands(Math.max(t, SCRUFF + 10));
        if (t < SCRUFF + 10) return PATH.at(SCRUFF).lerp(grip, smooth(ramp(t, SCRUFF + 2, SCRUFF + 10)));
        if (t < DROP) return grip.add(0, 0.05 * Math.sin(t * 0.5), 0);
        if (t < DROP + 12) return hands(DROP).lerp(SET_MARK, smooth(ramp(t, DROP, DROP + 12)));
        if (t < BACKUP) {
            // leans left round the slime (+x, facing up the line), back; right, back; a lunge for the slap; bumped back by the last half
            double left = OfrendaBlocking.Cam01.window(t, SIDLE, SIDLE + 8, SIDLE + 16, SIDLE + 24);
            double right = OfrendaBlocking.Cam01.window(t, SIDLE2, SIDLE2 + 8, SIDLE2 + 16, SIDLE2 + 24);
            double lunge = OfrendaBlocking.Cam01.window(t, SLAP - 5, SLAP, SLAP + 2, SLAP + 8);
            Vec3 at = SET_MARK.lerp(BUMP_MARK, smooth(ramp(t, SPLIT + 10, SPLIT + 18)));
            return bob(at.add(0.7 * left - 0.7 * right, 0, 0.35 * (left + right) + 0.4 * lunge), t);
        }
        if (t < ENTER) return bob(UP.at(t), t);
        // up over the rope to the sill; the door shut in front of him; over to the middle of the two of them
        double u = smooth(ramp(t, ENTER, ENTER + 24));
        Vec3 in = TOLD_MARK.lerp(SILL, u).add(0, 1.1 * Math.sin(Math.PI * u), 0).lerp(READY_MARK, smooth(ramp(t, DOORSHUT - 6, PREP + 10)));
        return bob(in, t);
    }

    private static Vec3 bob(Vec3 p, float t) { return p.add(0, 0.05 * Math.sin(t * 0.11), 0); }

    public static float ghostYaw(float t) {
        if (t < SCRUFF) return PATH.yaw(t);
        if (t < DROP) return Mth.rotLerp((float) smooth(ramp(t, SCRUFF + 2, SCRUFF + 12)), PATH.yaw(SCRUFF), carrier(t).yaw());
        if (t < DROP + 12) return Mth.rotLerp((float) smooth(ramp(t, DROP, DROP + 12)), carrier(DROP).yaw(), 0F);
        if (t < BACKUP) {
            // a look over the line's heads to the trumpeter
            // (his face to us while they cheer: he will not look at them)
            return (float) (58 * OfrendaBlocking.Cam01.window(t, HOORAY + 30, HOORAY + 44, SIDLE - 16, SIDLE - 5) + 40 * OfrendaBlocking.Cam01.window(t, JEFE + 2, JEFE + 12, BACKUP - 10, BACKUP));
        }
        if (t < TOLD_AT) return UP.yaw(t);
        // the smirk to the east bouncer, then the west, then in
        double east = OfrendaBlocking.Cam01.window(t, TOLD - 4, TOLD + 4, TOLD + 18, TOLD + 26);
        double west = OfrendaBlocking.Cam01.window(t, TOLD + 20, TOLD + 28, ENTER - 4, ENTER + 4);
        // round to us with the door shut behind him, to get himself ready; and back to it
        double us = OfrendaBlocking.Cam01.window(t, DOORSHUT - 4, PREP + 8, PREP + 38, SHUT - 2);
        return (float) (-55 * east + 55 * west + 165 * us);
    }

    /** Shown from the act on until the doors have shut behind him. */
    public static boolean ghostShown(float t) { return t < SHUT + 2; }

    // ------------------------------------------------------------------ the bouncers

    /** The carrying bouncer's route (its feet, its facing, its legs: blocks a tick). */
    private static Act carrier(float t) { return walker(CARRIER, t); }

    private static Act walker(Path p, float t) {
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(p.at(t), p.yaw(t), 0F, 0F, on(t), walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** Next in line, and as wide as it is tall: waits, goes where it is waved, sticks (JAM), and is pushed through (UNJAM). */
    private static Act hoglin(float t) {
        if (t < HOGGO) return liner("hoglin", HOG_AT, 90F, t);
        boolean shown = on(t) && t < UNJAM + 20;
        if (t < JAM) return walker(HOG, t);
        // a little further in at every heave, and back out
        double in = 0;
        for (int at = HEAVE + 6; at < UNJAM - 4; at += 13) in += OfrendaBlocking.Cam01.window(t, at - 4, at, at + 1, at + 6);
        double bump = Math.exp(-(t - JAM) / 3) * Math.sin((t - JAM) * 0.9), out = t < UNJAM ? 0 : 1 - Math.pow(1 - Math.min(1, (t - UNJAM) / 14.0), 2);
        Vec3 at = HOG_JAM.add(0, t < UNJAM ? 0 : 0.7 * Math.sin(Math.PI * Math.min(1, (t - UNJAM) / 9.0)), 0.22 * in - 0.3 * bump + 6.5 * out);
        return new Act(at, HOG.yaw(JAM - 1), 0F, 0F, shown, "jammed", JAM, 0F, 0F, (float) (5 * in * Math.sin(t * 2.1)), 1F, 0F);
    }

    /** Where he hangs from its fist: held out at arm's length in front of its chest, feet off the ground. */
    private static Vec3 hands(float t) {
        Act a = carrier(t);
        double r = Math.toRadians(a.yaw());
        double sway = 0.06 * Math.sin(t * 0.55) * Math.min(1, a.walk() * 5);
        return a.at().add(-Math.sin(r) * 1.55 + Math.cos(r) * sway, 1.45, Math.cos(r) * 1.55 + Math.sin(r) * sway);
    }

    /** The bouncers' heads: they look at each other, down at him, then (both at once, deadpan) to the back of the line. */
    private static Act bouncer(boolean east, float t) {
        // whatever hopped in at SLIME_IN had to get past them first
        if (t >= Room.cut(BOOM + 20)) return Act.still(east ? new Vec3(16.0, Y, 563.5) : new Vec3(11.3, Y, 563.7), east ? -48F : 28F, t < GUARD4).doing(east ? "dead2" : "dead", BOOM);
        Act a = east ? carrier(t) : walker(WEST, t);
        float side = east ? 1F : -1F;
        double each = OfrendaBlocking.Cam01.window(t, LOOKAT, LOOKAT + 6, LOOKAT + 16, LOOKAT + 22);
        double down = OfrendaBlocking.Cam01.window(t, LOOKAT + 20, LOOKAT + 26, NEXT, NEXT + 4);
        // when he smirks at them, a look down at him; after the doors shut, at each other
        double told = OfrendaBlocking.Cam01.window(t, TOLD + 2, TOLD + 8, ENTER + 10, ENTER + 20);
        double after = OfrendaBlocking.Cam01.window(t, SHUT + 2, SHUT + 8, END, END + 1);
        float yaw = (float) (60 * side * each + (east ? 40 : -30) * told + 70 * side * after);
        float pitch = (float) (40 * down + 34 * told);
        String look = east ? "lookleft" : "lookright";
        // what the rest of it is doing about him (client/MobLine)
        Object[][] does = east
                ? new Object[][]{{COAST, "guard"}, {LOOKAT, look}, {LOOKAT + 18, "lookdown"}, {NEXT - 2, "usher"}, {JAM - 20, ""}, {JAM + 6, "heave"}, {UNJAM + 2, "dust"}, {BACK_LOOK - 4, "point2"}, {FINALBOSS - 3, "guard"}, {WHOAMI + 8, ""}, {SCRUFF - 4, "hold"},
                        {CARRY, "carry"}, {DROP + 2, "dust"}, {DROP + 30, ""}, {JEFE - 30, "guard"}, {TOLD - 8, "lookdown"}, {ENTER + 6, "guard"}, {PREP + 6, look}, {SHUT + 4, "guard"}}
                : new Object[][]{{COAST, "guard"}, {LOOKAT, look}, {LOOKAT + 18, "lookdown"}, {NEXT + 6, ""}, {PALM - 6, "palm"}, {HOGGO + 14, ""}, {HOGGO + 37, "usher"}, {JAM - 6, ""}, {JAM + 8, "heave2"}, {UNJAM + 2, "dust"}, {BACK_LOOK - 4, "point"},
                        {FINALBOSS, "guard"}, {CARRY + 6, ""}, {CARRY + 24, "guard"}, {ONFACE, "blind"}};
        for (int i = does.length - 1; i >= 0; i--) if (t >= (int) does[i][0]) return a.head(yaw, pitch).doing((String) does[i][1], (int) does[i][0]);
        return a.head(yaw, pitch);
    }

    // ------------------------------------------------------------------ the line

    private static final java.util.Map<String, Vec3> SPOTS = new java.util.HashMap<>();
    private static final java.util.Map<String, Integer> PASSES = new java.util.HashMap<>(), AGAIN = new java.util.HashMap<>();

    /** When he pushes past somebody on his way to the front (his nearest to them); and when he goes by again on his way in. */
    public static int passes(String who) { return PASSES.computeIfAbsent(who, k -> nearest(SPOTS.get(k), THUMP + 60, ARRIVE)); }

    private static int again(String who) { return AGAIN.computeIfAbsent(who, k -> nearest(SPOTS.get(k), BACKUP + 10, TOLD_AT)); }

    private static int nearest(Vec3 of, int from, int to) {
        int best = from;
        for (int t = from; t < to; t++) if (ghostAt(t).distanceToSqr(of) < ghostAt(best).distanceToSqr(of)) best = t;
        return best;
    }

    /** Who has a laugh, who has a huff, who only turns round (client/MobLine, and the party's own). */
    private static String laughs(String who) {
        return who.startsWith("kobold") ? "wave" : switch (who) { case "froglin", "witch", "enderman", "nehemoth", "volt" -> "laugh"; case "emu", "raccoon", "spiderpig", "hoglin" -> "party"; default -> ""; };
    }

    private static String huffs(String who) {
        return who.startsWith("kobold") ? "offended" : switch (who) { case "froglin", "witch", "enderman" -> "huff"; case "nehemoth" -> "growl"; case "creeper" -> "fuse"; default -> ""; };
    }

    /** Beside themselves: he has gone in front of all of them, and again once they have heard what he makes of it. */
    static boolean mad(float t) { return t >= UPROAR && t < AUTOGRAPH - 6 || t >= BOO2 && t < TICKET + 10; }

    /** And delighted: he is at the back. */
    static boolean glad(float t) { return t >= HOORAY && t < WAIT_LINE - 8; }

    /** Up and down on the spot, each at its own pace, whole hops only: how high. */
    private static double hops(String name, float t) {
        int from = !mad(t) && !glad(t) ? -1 : t < BOO2 ? UPROAR : t < HOORAY ? BOO2 : HOORAY, to = from == UPROAR ? AUTOGRAPH - 6 : from == BOO2 ? TICKET + 10 : WAIT_LINE - 8;
        if (from < 0) return 0;
        int id = Math.floorMod(name.hashCode() * 31, 997), every = 9 + id % 4, late = id / 4 % 6;
        double n = (t - from - late) / every;
        if (n < 0 || n >= (to - from - late) / every) return 0;
        double h = switch (name) { case "hoglin", "nehemoth" -> 0.3; case "enderman" -> 0.4; case "spiderpig", "raccoon" -> 0.7; default -> 0.55; };
        return h * (0.75 + 0.25 * Math.sin(Math.floor(n) * 2.3 + id)) * Math.sin(Math.PI * (n - Math.floor(n)));
    }

    /** What it does with the rest of itself meanwhile (client/MobLine; the four-legged ones cheer as they dance). */
    private static String shout(String who, boolean glad) {
        return glad ? switch (who) { case "froglin", "witch", "enderman", "nehemoth", "volt" -> "cheer"; case "creeper" -> ""; default -> who.startsWith("kobold") ? "cheer" : "party"; } : who.equals("creeper") ? "fuse" : "rage";
    }

    private static final java.util.Map<String, float[]> TURNS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * How far it has turned to what it looks at: body, head, nod. The mean of {@link #turned} over the last nine ticks and the next, so nobody is ever facing another way from one tick to
     * the next (2026-12-22, the user: "smoother animations": what it looked at went round behind it, or it was somewhere else it looked).
     */
    private static float[] eased(String name, Vec3 at, float yaw, float t) {
        float[] o = new float[3];
        int n = 10, i0 = Mth.floor(t) - n + 1;
        float f = t - Mth.floor(t);
        for (int j = 0; j <= n; j++) {
            float[] r = TURNS.computeIfAbsent(name + '|' + (i0 + j), k -> turned(name, at, yaw, Integer.parseInt(k.substring(k.indexOf('|') + 1))));
            float w = (j == 0 ? 1 - f : j == n ? f : 1) / n;
            for (int i = 0; i < 3; i++) o[i] += w * r[i];
        }
        return o;
    }

    private static float[] turned(String name, Vec3 at, float yaw, float t) {
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        double d = him.distanceTo(at);
        int first = passes(name), second = again(name);
        double huff = OfrendaBlocking.Cam01.window(t, first - 8, first, first + 30, first + 42), carried = OfrendaBlocking.Cam01.window(t, CARRY + 4, CARRY + 14, DROP + 16, DROP + 34) * (d < 13 ? 1 : 0.5),
                call = OfrendaBlocking.Cam01.window(t, JEFE + 2, JEFE + 10, BACKUP + 6, BACKUP + 18), by = OfrendaBlocking.Cam01.window(t, second - 10, second, second + 20, second + 34),
                hog = OfrendaBlocking.Cam01.window(t, JAM, JAM + 8, UNJAM + 14, UNJAM + 30),
                loud = Math.max(OfrendaBlocking.Cam01.window(t, UPROAR - 3, UPROAR + 5, GULL + 30, GULL + 50), OfrendaBlocking.Cam01.window(t, HOORAY - 4, HOORAY + 6, WAIT_LINE - 4, WAIT_LINE + 12));
        double near = Math.min(1, Math.max(loud, Math.max(Math.max(huff, carried), Math.max(Math.max(call, by), hog))));
        Vec3 look = loud < 0.3 && (call > 0.3 || hog > 0.3) ? FinaleSet.VENUE_DOORS.add(0, 2, 0) : him;
        float toward = Mth.wrapDegrees(OfrendaBlocking.yawTo(at, look) - yaw), body = (float) (Mth.clamp(toward, -150F, 150F) * (0.62 + 0.3 * loud) * near), rest = toward - body;
        float hy = (float) (Mth.clamp(rest, -60F, 60F) * near);
        double flat = Math.hypot(look.x - at.x, look.z - at.z);
        float hp = (float) (Mth.clamp(-Math.toDegrees(Math.atan2(look.y - at.y - 1.2, flat)), -50, 40) * near);
        return new float[]{body, hy, hp};
    }

    /** Somebody who has been waiting longer than he has: a look round at him as he pushes past (their whole body, and what they think of it), at him being carried off again (everybody's favourite bit),
     *  at the door when his name is called, and at him, going by a second time. */
    private static Act liner(String name, Vec3 at, float yaw, float t) {
        SPOTS.putIfAbsent(name, at);
        int first = passes(name), second = again(name);
        float[] turn = eased(name, at, yaw, t);
        float body = turn[0], hy = turn[1], hp = turn[2];
        String act = "";
        float since = 0;
        if (mad(t) || glad(t)) { act = shout(name, glad(t)); since = (mad(t) ? t < BOO2 ? UPROAR : BOO2 : HOORAY) - Math.floorMod(name.hashCode(), 7); }
        else if (t >= first && t < first + 40 && !huffs(name).isEmpty()) { act = huffs(name); since = first; }
        else if (t >= CARRY + 8 && t < DROP + 24 && !laughs(name).isEmpty()) { act = laughs(name); since = CARRY + 8 - Math.floorMod(name.hashCode(), 17); }
        else if (t >= second && t < second + 40 && !huffs(name).isEmpty()) { act = huffs(name); since = second; }
        // the creeper takes it hardest
        float swell = !name.equals("creeper") ? 1 : 1 + 0.24F * (float) (Math.pow(OfrendaBlocking.Cam01.window(t, first + 2, first + 26, first + 28, first + 40), 2) + 0.6 * OfrendaBlocking.Cam01.window(t, second + 2, second + 20, second + 22, second + 34));
        return new Act(at.add(0, hops(name, t), 0), yaw + body, -hy, hp, on(t), act, since, 0F, 0F, 0F, swell, 0F);
    }

    private static Who liner(String name, String id, String fallback, float scale, double hx, double h, Vec3 at, float yaw) {
        SPOTS.put(name, at);
        return new Who(name, id, fallback, scale, hx, hx, h, 0, t -> liner(name, at, yaw, t));
    }

    /** The front along the venue, facing west to the door: x for each. */
    private static Vec3 front(double x) { return new Vec3(x, Y, LINE_Z); }

    /** The tail back toward the road, facing +z to the corner: z for each. */
    private static Vec3 tail(double z) { return new Vec3(TAIL_X, Y, z); }

    public static final Vec3 NEHEMOTH = front(27.5);
    /** The big Slime at the back, and where its four halves hop to ahead of him. */
    public static final Vec3 SLIME = tail(550.0);
    public static final double[] SLIMES = {552.6, 551.0, 549.4, 547.8};


    /** A knot of swarm spiders and kobolds in the line (one place, milling about). */
    private static final double[][] KNOT = {{29.6, 561.9, 0}, {30.2, 562.9, 1}, {30.8, 561.8, 0}, {31.4, 562.8, 1}, {32.0, 561.7, 0}};

    static {
        // the bouncers
        CAST.add(new Who("bouncerW", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, 0, t -> bouncer(false, t)));
        CAST.add(new Who("bouncerE", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, 0, t -> bouncer(true, t)));
        // the front of the line
        SPOTS.put("hoglin", HOG_AT);
        CAST.add(new Who("hoglin", "mutantmore:mutant_hoglin", "minecraft:hoglin", 1F, 1.4, 1.7, 3.95, 0, Rope::hoglin));
        CAST.add(liner("froglin", "fromtheshadows:froglin", "minecraft:frog", 1F, 0.5, 2.0, front(25.95), 90F));
        CAST.add(liner("nehemoth", "fromtheshadows:nehemoth", "minecraft:ravager", 1F, 0.63, 3.65, NEHEMOTH, 90F));
        CAST.add(liner("creeper", "minecraft:creeper", "minecraft:creeper", 1F, 0.3, 1.7, front(28.75), 90F));
        for (int i = 0; i < KNOT.length; i++) {
            double[] c = KNOT[i];
            boolean kobold = c[2] > 0;
            int n = i;
            CAST.add(new Who((kobold ? "kobold" : "spider") + i, kobold ? "twilightforest:kobold" : "twilightforest:swarm_spider", kobold ? "minecraft:piglin" : "minecraft:cave_spider",
                    1F, 0.4, 0.4, kobold ? 1.1 : 0.4, 0, t -> critter(n, t)));
        }
        CAST.add(liner("spiderpig", "mutantmonsters:spider_pig", "minecraft:pig", 1F, 0.7, 0.9, front(33.5), 90F));
        CAST.add(liner("witch", "minecraft:witch", "minecraft:witch", 1F, 0.3, 1.95, front(35.0), 90F));
        // the tail
        CAST.add(liner("volt", "opposing_force:volt", "minecraft:blaze", 1F, 0.55, 1.8, tail(560.2), 0F));
        CAST.add(liner("enderman", "minecraft:enderman", "minecraft:enderman", 1F, 0.3, 2.9, tail(558.5), 0F));
        CAST.add(liner("raccoon", "alexsmobs:raccoon", "minecraft:fox", 1F, 0.4, 0.9, tail(556.9), 0F));
        CAST.add(liner("emu", "alexsmobs:emu", "minecraft:chicken", 1F, 0.55, 1.8, tail(555.3), 0F));
        CAST.add(new Who("slime", "minecraft:slime", "minecraft:slime", 1F, 1.56, 1.56, 3.12, 6, Rope::bigSlime));
        for (int i = 0; i < SLIMES.length; i++) {
            int n = i;
            CAST.add(new Who("slime" + i, "minecraft:slime", "minecraft:slime", 1F, 0.78, 0.78, 1.56, 3, t -> halfSlime(n, t)));
        }
        // the last one in
        CAST.add(new Who("tiny", "alexsmobs:mimicube", "minecraft:slime", 1.15F, 0.45, 0.45, 0.9, 1, Rope::tiny));
        // the gull
        CAST.add(new Who("gull", "alexsmobs:seagull", "minecraft:parrot", 1F, 0.25, 0.25, 0.6, 0, Rope::gull));
        // the trumpeter (a mariachi: BandRole.TRUMPET_1)
        CAST.add(new Who("trumpeter", "papon:mariachi", "papon:mariachi", 1F, 0.3, 0.3, 1.9, 1, Rope::trumpeter));
        // Act IV: the party inside
        Room.cast(CAST);
    }

    public static Who who(String name) {
        for (Who w : CAST) if (w.name().equals(name)) return w;
        throw new IllegalArgumentException(name);
    }

    // ------------------------------------------------------------------ the Nehemoth

    /** In line; steps out into his way (STEP_OUT), turned to him, and roars in his face (ROAR); stares after him as he goes round, and
     *  steps back into line (DEFLATE_N). */
    // ------------------------------------------------------------------ the knot

    /** Swarm spiders and kobolds milling about in their place in line. */
    private static Act critter(int i, float t) {
        double[] c = KNOT[i];
        Vec3 home = new Vec3(c[0], Y, c[1]);
        double ph = i * 1.7, r = 0.08;
        Vec3 at = home.add(r * Math.sin(t * 0.09 + ph), 0, r * Math.cos(t * 0.07 + ph));
        // shifting from foot to foot, looking about; and at him, for as long as there is anything to look at (turning to it, and back)
        String name = (c[2] > 0 ? "kobold" : "spider") + i;
        SPOTS.putIfAbsent(name, home);
        Act a = liner(name, home, 90F, t);
        float yaw = 90F + (float) (38 * Math.sin(t * 0.031 + ph) + 14 * Math.sin(t * 0.083 + 2 * ph)), k = 0;
        for (int j = 0; j < 8; j++) k += excited(name, t - j) / 8;
        k = k * k * (3 - 2 * k);
        yaw = Mth.rotLerp(k, yaw, a.yaw());
        at = at.lerp(a.at(), k);
        return a.anim().isEmpty() ? new Act(at, yaw, a.headYaw(), a.headPitch(), on(t), "walk", 0F, 0.03F, 0F, 0F, 1F, 0F)
                : new Act(new Vec3(at.x, a.at().y, at.z), yaw, a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), 0F, 0F, 0F, a.size(), 0F);
    }

    /** 1 while it is at something ({@link #liner}), easing over the tick it starts or stops in. */
    private static float excited(String name, float t) {
        int i = Mth.floor(t);
        return Mth.lerp(t - i, does(name, i) ? 1F : 0F, does(name, i + 1) ? 1F : 0F);
    }

    private static boolean does(String who, float t) {
        return mad(t) || glad(t) || !huffs(who).isEmpty() && (t >= passes(who) && t < passes(who) + 40 || t >= again(who) && t < again(who) + 40) || !laughs(who).isEmpty() && t >= CARRY + 8 && t < DROP + 24;
    }

    // ------------------------------------------------------------------ the slimes

    /** One hop from {@code a} to {@code b} between ticks {@code from} and {@code to}: where it is, how high, how squished. */
    private static double hop(float t, float from, float to) { return smooth(ramp(t, from, to)); }

    /** The huge Slime at the back: breathing; hops into his way as he leans left (SIDLE) and right (SIDLE2); squished by the slap, splits. */
    private static Act bigSlime(float t) {
        double l = hop(t, SIDLE + 6, SIDLE + 16), back1 = hop(t, SIDLE + 26, SIDLE2 + 2), r = hop(t, SIDLE2 + 6, SIDLE2 + 16);
        double x = 0.75 * l - 0.75 * back1 - 0.75 * r;
        double air = hopArc(t, UPROAR + 4, UPROAR + 18) + hopArc(t, UPROAR + 24, UPROAR + 38) + hopArc(t, BOO2 + 4, BOO2 + 18) + hopArc(t, HOORAY + 4, HOORAY + 18) + hopArc(t, HOORAY + 24, HOORAY + 38) + hopArc(t, HOORAY + 44, HOORAY + 58)
                + hopArc(t, SIDLE + 6, SIDLE + 16) + hopArc(t, SIDLE + 26, SIDLE2 + 2) + hopArc(t, SIDLE2 + 6, SIDLE2 + 16);
        float squish = (float) (0.12 * Math.sin(t * 0.13) - 0.5 * air + 0.6 * OfrendaBlocking.Cam01.window(t, SLAP, SLAP + 1, SLAP + 3, SPLIT));
        return new Act(SLIME.add(x, 0.9 * air, 0), 0F, 0F, 0F, on(t) && t < SPLIT, "squish", 0F, 0F, 0F, 0F, 1F, squish);
    }

    private static double hopArc(float t, float from, float to) { return t < from || t > to ? 0 : Math.sin(Math.PI * (t - from) / (to - from)); }

    /** Where the big one is when it splits (where it last hopped to). */
    private static Vec3 splitAt() { return SLIME.add(-0.75, 0, 0); }

    /** Its four halves: out of where it was, a hop each to a place in the line ahead of him, a last squish. */
    private static Act halfSlime(int i, float t) {
        Vec3 to = tail(SLIMES[i]);
        double u = smooth(ramp(t, SPLIT + 2 + 4 * i, SPLIT + 12 + 4 * i));
        Vec3 at = splitAt().add((i - 1.5) * 0.4, 0, 0).lerp(to, u).add(0, 1.1 * Math.sin(Math.PI * u), 0);
        float squish = (float) (u < 1 ? -0.4 * Math.sin(Math.PI * u) : 0.5 * Math.exp(-(t - SPLIT - 12 - 4 * i) / 4.0)) + (float) (0.08 * Math.sin(t * 0.15 + i));
        return new Act(at, 0F, 0F, 0F, on(t) && t >= SPLIT, "squish", 0F, 0F, 0F, 0F, 1F, squish);
    }

    /** Three hops out of the dark into line behind him, and it waits, like everybody. */
    private static Act tiny(float t) {
        Vec3 from = new Vec3(TAIL_X - 1.6, Y, 540.4), to = new Vec3(TAIL_X, Y, 543.9);
        double n = Mth.clamp((t - TINY - 2) / 9.0, 0, 3), u = n - Math.floor(n);
        Vec3 at = from.lerp(to, (Math.floor(n) + smooth(u)) / 3).add(0, 0.7 * Math.sin(Math.PI * u), 0);
        return new Act(at, n < 3 ? OfrendaBlocking.yawTo(from, to) : 0F, 0F, n < 3 ? 0F : -35F, on(t) && t >= TINY && t < BOOM, "", 0F, 0F, 0F, 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ the seagull

    /** Where it comes from: out of the sky over the street. */
    private static final Vec3 GULL_FROM = new Vec3(5.0, Y + 11, 549.0);

    private static Vec3 gullRaw(float t) {
        Vec3 grab = ticketHeld(GULL).add(0, 0.2, -0.15);
        if (t < GULL) {
            double u = smooth(ramp(t, GULL - 30, GULL));
            return GULL_FROM.lerp(grab, u).add(0, 1.4 * Math.sin(Math.PI * u), 0);
        }
        double u = smooth(ramp(t, GULL, GULL + 28));
        return grab.lerp(PERCH, u).add(0, 1.8 * Math.sin(Math.PI * u), 0);
    }

    /** Down out of the sky at his ticket (GULL), flapping; off with it in its beak up onto the marquee; sat there, pecking at it. k: how
     *  much it is flying (wings), its anim "fly" or "perch". */
    private static Act gull(float t) {
        Vec3 at = gullRaw(t);
        boolean flying = t >= GULL - 30 && t < GULL + 28;
        // (round in a turn at the ticket, not on the spot; and round to the street as it lands)
        Vec3 ahead = gullRaw(t + 6), behind = gullRaw(t - 6);
        float sat = 180F + (float) (20 * Math.sin(t * 0.05)), yaw = Mth.rotLerp((float) smooth(ramp(t, GULL + 20, GULL + 32)), flying || t < GULL + 32 ? OfrendaBlocking.yawTo(behind, ahead) : sat, sat);
        behind = gullRaw(t - 1);
        float k = (float) (flying ? 1 : 1 - smooth(ramp(t, GULL + 28, GULL + 34)));
        // sat: its head down to the ticket and up, pecking; a look at him as he goes by under it
        float pitch = t >= GULL + 32 ? 20F + 22F * (float) Math.max(0, Math.sin(t * 0.6)) : 0F;
        Act a = new Act(at, yaw, 0F, pitch, t >= GULL - 30 && t < END, k > 0.5F ? "fly" : "perch", GULL - 30, (float) (flying ? at.distanceTo(behind) * 0.5 : 0), 0F, 0F, 1F, k);
        float at4 = (float) OfrendaBlocking.Cam01.window(t, GULL_LOOK - 12, GULL_LOOK - 4, ENTER - 8, ENTER);
        if (at4 > 0) a = a.head(Mth.wrapDegrees(OfrendaBlocking.yawTo(PERCH, OfrendaBlocking.ghost(t).at()) - yaw) * -at4, Mth.lerp(at4, pitch, 30F));
        return a;
    }

    /** His ticket's ghost as he holds it up (TICKET..GULL), in the gull's beak after. */
    public static Vec3 ticketHeld(float t) {
        Vec3 at = PATH.at(Math.min(t, GULL));
        return at.add(0.25, 2.15, -0.55);
    }

    /** The ticket: out of him and up in his hand (TICKET), snatched (GULL), in the gull's beak (and on the marquee, pecked at) after. */
    public static OfrendaBlocking.Ticket ticket(float t) {
        if (t < TICKET || t >= END) return new OfrendaBlocking.Ticket(Vec3.ZERO, 0, 0, 0, false);
        if (t < GULL) {
            double u = smooth(ramp(t, TICKET, TICKET + 14));
            Vec3 at = PATH.at(t).add(0, 0.9, 0).lerp(ticketHeld(t), u);
            return new OfrendaBlocking.Ticket(at, 180F, -10F, 3F * (float) Math.sin(t * 0.2), true);
        }
        if (t >= LETFALL) {
            // let go, side to side all the way down, flat over a face; and there it stays
            Act w = bouncer(false, t);
            double a = Math.toRadians(w.yaw()), u = ramp(t, LETFALL, ONFACE), wave = Math.sin(u * Math.PI * 3) * (1 - u);
            Vec3 face = w.at().add(-Math.sin(a) * 0.95, 2.62, Math.cos(a) * 0.95), at = PERCH.add(0, 0.1, -0.35).lerp(face, u * u * 0.4 + u * 0.6).add(0.5 * wave, 0.25 * Math.sin(u * Math.PI), -0.3 * Math.sin(u * Math.PI));
            return new OfrendaBlocking.Ticket(at, (float) (w.yaw() + 220 * (1 - u)), (float) (-10 + 80 * wave), (float) (35 * wave + 6), t < ROOM);
        }
        Act g = gull(t);
        double r = Math.toRadians(g.yaw());
        if (t >= GULL + 34) {
            // set down under its feet on the marquee's edge, pecked at
            return new OfrendaBlocking.Ticket(PERCH.add(-Math.sin(r) * 0.2, 0.03, Math.cos(r) * 0.2), g.yaw() + 90F, 90F, 0F, true);
        }
        Vec3 beak = g.at().add(-Math.sin(r) * 0.32, 0.42, Math.cos(r) * 0.32);
        return new OfrendaBlocking.Ticket(beak, g.yaw() + 90F, 0F, 70F, true);
    }

    // ------------------------------------------------------------------ the trumpeter

    /** Inside the west door until it opens; out for air (OUTSIDE), mops his brow (MOP), looks down the line and back again (DOUBLE), waves
     *  him in (JEFE), cheers him up the line, and walks in ahead of him (ENTER). */
    public static final Vec3 TRUMPET_IN = new Vec3(12.2, Y, 568.0), TRUMPET_OUT = new Vec3(12.3, Y, 564.8), TRUMPET_BACK = new Vec3(12.6, Y, 568.2);

    private static Act trumpeter(float t) {
        if (t >= SHUT) return Room.trumpeter(t);
        Vec3 at;
        float walk = 0;
        if (t < ENTER - 4) {
            double u = smooth(ramp(t, OUTSIDE - 4, OUTSIDE + 18));
            at = TRUMPET_IN.lerp(TRUMPET_OUT, u);
            walk = t >= OUTSIDE - 4 && t < OUTSIDE + 18 ? 0.17F : 0F;
        } else {
            at = TRUMPET_OUT.lerp(TRUMPET_BACK, smooth(ramp(t, ENTER - 4, ENTER + 22)));
            walk = t < ENTER + 22 ? 0.17F : 0F;
        }
        Vec3 him = OfrendaBlocking.ghost(t).at();
        // out facing the street; turned toward him from the double take on; back in, facing the doors
        float toHim = OfrendaBlocking.yawTo(at, him);
        double turned = OfrendaBlocking.Cam01.window(t, DOUBLE + 8, DOUBLE + 16, ENTER - 6, ENTER);
        float out = Mth.rotLerp((float) turned, 180F, toHim), back = Mth.rotLerp((float) smooth(ramp(t, ENTER + 18, ENTER + 26)), 0F, toHim);
        // (always the same way round: it is half a turn, near enough)
        float yaw = out + (float) smooth(ramp(t, ENTER - 7, ENTER + 5)) * (Mth.wrapDegrees(back - out - 90F) + 90F);
        boolean shown = t >= OUTSIDE - 6 && t < DOORSHUT + 2;
        String act;
        float since;
        if (t < OUTSIDE + 18) { act = "out"; since = OUTSIDE - 4; }
        else if (t < MOP) { act = ""; since = OUTSIDE + 18; }
        else if (t < DOUBLE) { act = "mop"; since = MOP; }
        else if (t < JEFE) { act = "double"; since = DOUBLE; }
        else if (t < BACKUP + 20) { act = "wave"; since = JEFE; }
        else if (t < ENTER - 4) { act = "hyped"; since = BACKUP + 20; }
        else if (t < ENTER + 22) { act = "in"; since = ENTER - 4; }
        else { act = ""; since = ENTER + 22; }
        // his head: down the line at the double take (a look, away, and back), on him after
        float look = Mth.wrapDegrees(toHim - yaw);
        double glance = OfrendaBlocking.Cam01.window(t, DOUBLE, DOUBLE + 4, DOUBLE + 7, DOUBLE + 9) + smooth(ramp(t, DOUBLE + 11, DOUBLE + 14));
        // (off him while he turns his back on him: he would look over the one shoulder and then, at once, over the other)
        glance = Math.min(1, glance) * (1 - OfrendaBlocking.Cam01.window(t, ENTER - 14, ENTER - 7, ENTER + 16, ENTER + 24));
        float hy = (float) -Mth.clamp(look * glance, -70, 70);
        return new Act(at, yaw, hy, -8F, shown, act, since, walk, 0F, 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    private static Vec3 spline(Vec3[] k, double u) {
        double s = Mth.clamp(u, 0, 1) * (k.length - 1);
        int i = Mth.clamp((int) s, 0, k.length - 2);
        double f = s - i;
        Vec3 a = k[Math.max(0, i - 1)], b = k[i], c = k[i + 1], d = k[Math.min(k.length - 1, i + 2)];
        return new Vec3(cr(a.x, b.x, c.x, d.x, f), cr(a.y, b.y, c.y, d.y, f), cr(a.z, b.z, c.z, d.z, f));
    }

    private static double cr(double a, double b, double c, double d, double f) {
        return 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f);
    }
}
