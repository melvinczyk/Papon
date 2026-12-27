package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import com.groid.papon.finale.Band;
import com.groid.papon.finale.Ghosts;
import com.groid.papon.finale.Wisps;
import com.groid.papon.finale.Band.P;
import com.groid.papon.finale.Ofrenda;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.Room;
import com.groid.papon.finale.Rope;
import com.groid.papon.finale.Show;
import com.groid.papon.finale.client.OfrendaCamera.Mark;
import com.groid.papon.finale.client.OfrendaCamera.Size;
import com.groid.papon.finale.client.OfrendaCamera.Take;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;
import static com.groid.papon.finale.client.OfrendaCamera.*;

/**
 * Act IV's camera (the user, 2026-12-21: "make it like a music video of them playing and epic cinematic"): he greets the room, announces the
 * four, and then the song, cut on its beats ({@link Ofrenda#beat}), the gags and the bar between the players' shots. The camera is always going
 * somewhere (round, in, up) but never shakes; the hits get a punch of the lens.
 */
final class ShowCamera {
    private ShowCamera() {}

    private static final double Y = Room.Y;

    private static List<Take> out;
    private static int last;

    /** A take up to {@code to}, from wherever the one before it ended. */
    private static void add(int to, String name, Size size, com.groid.cine.client.Storyboard.ShotFn fn, Function<Float, List<Mark>> marks) {
        out.add(new Take(last, to, name, size, fn, marks, Set.of()));
        last = to;
    }

    // ------------------------------------------------------------------ the players

    static Mark on(P p, float t) { return new Mark("band:" + p.name(), Band.mid(p, t)); }

    static Mark face(P p, float t) { return new Mark("band:" + p.name(), Band.face(p, t)); }

    /** Where a player is, to aim at: between the chest (0) and the face (1), smoothed (the camera does not hop with them). */
    private static Vec3 aim(P p, float t, double up) {
        Vec3 sum = Vec3.ZERO;
        for (int i = -2; i <= 2; i++) sum = sum.add(Band.mid(p, t + i * 3F).lerp(Band.face(p, t + i * 3F), up));
        return sum.scale(0.2);
    }

    /** A player's place on the stage, at home. */
    private static Vec3 home(P p) {
        return switch (p) {
            case MELVIN -> new Vec3(13.5, Y + 2, 602.75);
            case BLIND -> new Vec3(19.3, Y + 2, 603.4);
            case ZERO -> new Vec3(8.4, Y + 2, 603.4);
            case MEX -> new Vec3(13.5, Y + 3, 606.55);
        };
    }

    /**
     * One player: the camera on a circle round their place ({@code a} degrees from straight in front, + to the east, over {@code a0..a1};
     * {@code d} blocks out; {@code u} over their feet), aimed at them.
     */
    private static void player(int to, String name, Size size, P p, double a0, double a1, double d0, double d1, double u0, double u1, double up, float fov) {
        add(to, name, size, (c, k, t) -> Cam.look(round(stand(p, t), lerp(k, a0, a1), lerp(k, d0, d1), lerp(k, u0, u1)), aim(p, t, up), fov), t -> List.of(on(p, t)));
    }

    /** Where they stand, smoothed over three seconds: the camera keeps with a walk, not a step. */
    private static Vec3 stand(P p, float t) {
        if (p == P.MEX || !Show.playing(t)) return home(p);
        Vec3 sum = Vec3.ZERO;
        for (int i = -4; i <= 4; i++) sum = sum.add(Band.feet(p, Math.max(SONG, t + i * 7F)));
        return new Vec3(sum.x / 9, home(p).y, sum.z / 9);
    }

    private static double lerp(float k, double a, double b) { return a + (b - a) * k; }

    private static Vec3 round(Vec3 h, double deg, double d, double u) {
        double a = Math.toRadians(deg);
        return h.add(Math.sin(a) * d, u, -Math.cos(a) * d);
    }

    /** From one place to another, eased, aimed at one point moving to another; a punch of the lens at {@code hit}. */
    private static void move(int to, String name, Size size, Vec3 e0, Vec3 e1, Vec3 a0, Vec3 a1, float fov, int hit, Function<Float, List<Mark>> marks) {
        add(to, name, size, (c, k, t) -> {
            Shot s = Cam.look(e0.lerp(e1, Cam.ease(k)), a0.lerp(a1, Cam.ease(k)), fov);
            return hit > 0 && t >= hit ? Cam.punch(s, t, hit, 5F) : s;
        }, marks);
    }

    private static Vec3 v(double x, double up, double z) { return new Vec3(x, Y + up, z); }

    /** Someone of the cast at a height of the body as it is drawn. */
    private static Vec3 who(String name, float t, double up) {
        Rope.Who w = Rope.who(name);
        Rope.Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * up, 0);
    }

    private static Mark one(String name, float t, double up) { return new Mark("rope:" + name, who(name, t, up)); }

    private static List<Mark> all(float t) { return List.of(on(P.MELVIN, t), on(P.BLIND, t), on(P.ZERO, t)); }

    /** One of the cast, side on or face on: an operated shot on a point of theirs. {@code d} is the eye. */
    private static void on(int to, String name, Size size, String who, double up, Vec3 d, float fov) {
        add(to, name, size, (c, k, t) -> live(d.x, d.y, d.z, who(who, t, up), fov, k, t), t -> List.of(one(who, t, up)));
    }

    private static Mark wisp(Wisps.W w, float t) { return new Mark("wisp:" + w, Wisps.at(w, t)); }

    private static List<Mark> wisps(float t) {
        List<Mark> l = new ArrayList<>();
        for (Wisps.W w : Wisps.W.values()) if (Wisps.shown(w, t)) l.add(wisp(w, t));
        return l;
    }

    private static Mark ghostly(Ghosts.G g, float t) { return new Mark("spirit:" + g, Ghosts.mid(g, t)); }

    /** The two horns, at the front of their side of the stage. */
    private static void horns(int to, String name, double a0, double a1, double d0, double d1, float fov) {
        Vec3 h = v(3.6, 2, 603.1);
        add(to, name, Size.FULL, (c, k, t) -> Cam.look(round(h, lerp(k, a0, a1), lerp(k, d0, d1), 1.5), h.add(0, 1.25, 0), fov), t -> List.of(one("trumpeter", t, 0.6), one("trombone", t, 0.6)));
    }

    private static List<Mark> early(float t) {
        List<Mark> l = new ArrayList<>();
        for (Ghosts.G g : Ghosts.G.values()) l.add(ghostly(g, t));
        return l;
    }

    static void takes(List<Take> l) {
        out = l;
        last = ROOM;
        hello();
        announce();
        first();
        bar();
        dark();
        party();
        end();
        out = null;
    }

    // ================================================================== he walks in

    private static void hello() {
        // both doors off the wall, and him out of the dust of them, seen over the whole party: every head comes round
        add(GREET1 - 3, "burst", Size.WIDE, (c, k, t) -> Cam.shake(Cam.look(v(13.6, 3.0, 581.5), v(13.6, 2.1, 568.0), 46F), t, ROOM + 1, 1.3F, 7F), t -> t < ROOM + 7 ? List.of() : List.of(new Mark("ghost", him(t))));
        // "¡BUENAS NOCHES!": from the floor, all of him, the camera thrown at him and stopped dead
        add(MISSME - 4, "buenas", Size.FULL, (c, k, t) -> Cam.shake(Cam.push(Cam.look(v(13.2, 0.8, 577.4), him(GREET1 + 12).add(0, 0.0, 0), 44F), 1.5 * (1 - Math.pow(1 - Math.min(1, k * 2.6), 3))), t, GREET1 + 6, 0.8F, 7F), t -> List.of(ghost(t)));
        // "Did you MISS me?!": round the front of him, close
        add(LOVE - 7, "missme", Size.MEDIUM, (c, k, t) -> Cam.arc(Cam.look(v(11.0, 1.7, 573.6), him(MISSME + 12).add(0, -0.1, 0), 44F), Cam.look(v(12.3, 1.55, 574.3), him(MISSME + 12).add(0, -0.1, 0), 44F), him(MISSME + 12), Cam.ease(k)), t -> List.of(ghost(t)));
        // "Listen to them. They LOVE me."
        add(ROADIE, "love", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(10.5, 1.9, 573.4), him(t).add(0, -0.15, 0), 50F), 0.6 * Cam.ease(k)), t -> List.of(ghost(t)));
        // what they are cheering: a roadie has set down the mic stand. It bows
        add(MAESTRO, "backs", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(9.6, 4.7, 588.6), Room.MIC.add(0.1, 0.2, 0.6), 30F), 0.7 * Cam.ease(k)), t -> List.of(one("roadie", t, 0.6)));
        // one who is not cheering for a microphone: his singer. Past his shoulder; the hat off; and he runs
        add(MAESTRO + 38, "maestro", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(13.0, 2.0, 571.4), who("maestro", MAESTRO, 0.62), 34F), 0.5 * Cam.ease(k)), t -> List.of(one("maestro", t, 0.7)));
        // both arms out; straight through him; nobody in them
        add(MAESTRO + 76, "through4", Size.FULL, (c, k, t) -> Cam.look(v(19.3, 1.9, 569.4), v(13.7, 1.55, lerp(Cam.ease(k), 571.0, 568.9)), 48F), t -> List.of(ghost(t)));
        // round, and he looks up at him
        add(MAESTRO + 102, "jefe4", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(15.7, 2.2, 571.9), who("maestro", WISPS - 1, 0.58), 30F), 0.35 * Cam.ease(k)), t -> List.of(one("maestro", t, 0.7)));
        // (2026-12-26, the user: "they should reunite ... start crying saying how much he missed him") both of them, close, while he says it
        add(MISSED + Ofrenda.MISSED_T + 4, "missed4", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(16.6, 2.2, 570.4), v(13.7, 1.75, 569.4), 40F), 0.45 * Cam.ease(k)), t -> List.of(ghost(t), one("maestro", t, 0.7)));
        // and over his head: him, who for once has nothing to say; a hand on that head, or as near as it gets
        add(WISPS, "jefe5", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(16.1, 2.3, 566.9), v(13.6, 1.8, 570.4), 42F), 0.25 * Cam.ease(k)), t -> List.of(ghost(t)));
        // past his ear and round the whole hall, the camera turning after them
        add(THEYALL - 4, "wisps", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(15.2, 2.9, 566.9), v(13.2, 2.6, 580).lerp(Wisps.at(Wisps.W.PURPLE, u), 0.35 * Cam.ease(k) + 0.1), 64F), t, 1.4F, 0.8F), t -> List.of());
        // stopped dead in a row before everybody
        add(COAT, "theyall", Size.FULL, (c, k, t) -> live(13.9, 2.75 + Y, 576.6, v(13.55, 2.95, 572.7), 28F, k, t), t -> t < COAT - 8 ? wisps(t) : List.of());
        // the coat check: he hands in what he has; it looks for his face; it has the very thing. And in the mirror
        add(COAT + 42, "coats", Size.FULL, (c, k, t) -> live(5.6, 2.3 + Y, 569.7, v(0.8, 1.75, 569.35), 41F, k, t), t -> List.of(one("coatkobold", t, 0.7)));
        // (out of the eyes he has not got)
        add(COAT + 76, "whatface4", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(1.0, 2.7, 569.2), v(0.8, 1.42, 568.05), 43F), 0.1 * Cam.ease(k)), t -> List.of(one("coatkobold", t, 0.8)));
        add(COAT + 106, "nohead4", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(2.6, 2.3, 567.7), v(0.8, 2.3, 570.4), 58F), 0.15 * Cam.ease(k)), t -> List.of(one("beheaded", t, 0.75)));
        add(HANDED - 10, "lost4", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(2.75, 2.15, 570.0), v(0.75, 1.6, 568.55), 46F), 0.15 * Cam.ease(k)), t -> List.of(one("coatkobold", t, 0.8)));
        // (over the counter, from beside the kobold: from the side his own shoulder is in front of all of it)
        add(MIRROR4, "puton4", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(2.6, 2.9, 567.7), v(0.8, 2.25, 570.4), 60F), 0.15 * Cam.ease(k)), t -> List.of(one("beheaded", t, 0.75)));
        add(SEAT, "mirror4", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(7.9, 2.75, 569.7), v(3.1, 2.55, 569.7), 50F), 0.25 * Cam.ease(k)), t -> List.of(one("beheaded", t, 0.75)));
        // a table for two, and one at it: "Is this seat taken?"
        add(APOLOGY - 6, "seat", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(1.5, 2.8, 577.2), v(6.5, 1.95, 574.1), 54F), 0.5 * Cam.ease(k)), t -> t < SEAT + 34 ? List.of(one("helvar", t, 0.6)) : List.of(one("helvar", t, 0.6), one("orion", t, 0.42)));
        on(TAKESEAT - 3, "apology", Size.CLOSE, "helvar", 0.8, v(6.9, 2.7, 577.8), 36F);
        // round to it, out with it, and down
        add(OWEME - 4, "takeseat", Size.FULL, (c, k, t) -> live(7.4, 2.5 + Y, 580.0, v(6.3, 1.35, 574.2), 46F, k, t), t -> List.of(one("orion", t, 0.5)));
        add(SLIDE - 5, "oweme", Size.FULL, (c, k, t) -> live(1.3, 2.9 + Y, 577.1, v(6.2, 2.0, 574.0), 48F, k, t), t -> List.of(one("orion", t, 0.47)));
        add(GROUP, "slide", Size.MEDIUM, (c, k, t) -> live(5.0, 2.8 + Y, 577.5, v(5.3, 1.9, 573.6), 46F, k, t), t -> List.of(one("helvar", t, 0.6), one("orion", t, 0.42)));
        // the support group
        add(YEAH1 - 28, "farmed", Size.FULL, (c, k, t) -> live(4.6, 2.3 + Y, 586.2, v(4.3, 1.95, 579.2), 50F, k, t), t -> List.of(one("wither", t, 0.7), one("golem", t, 0.7), one("minoshroom", t, 0.7)));
        on(YEAH2 - 3, "yeah1", Size.MEDIUM, "golem", 0.72, v(2.1, 1.9, 583.4), 46F);
        add(YEAH3 - 8, "yeah2", Size.MEDIUM, (c, k, t) -> live(5.6, 1.8 + Y, 584.4, v(7.0, 1.55, 579.6), 42F, k, t), t -> List.of(one("minoshroom", t, 0.7)));
        on(SECS - 4, "yeah3", Size.MEDIUM, "enforcer", 0.74, v(3.2, 1.85, 581.8), 46F);
        add(SUN - 2, "secs", Size.MEDIUM, (c, k, t) -> live(3.0, 2.5 + Y, 586.0, v(3.9, 1.8, 579.2), 46F, k, t), t -> List.of(one("wither", t, 0.7), one("golem", t, 0.7), one("enforcer", t, 0.7)));
        // "And YOU! ...I have no idea who you are. Thank you for coming!"
        add(SLIME - 30, "you4", Size.MEDIUM, (c, k, t) -> live(5.2, 2.3 + Y, 575.2, v(9.6, 1.9, 572.8), 48F, k, t), t -> t < GREET3 - 14 ? List.of(one("sunspirit", t, 0.6)) : List.of(ghostMid(t), one("sunspirit", t, 0.6)));
        add(SLIME - 2, "noidea", Size.MEDIUM, (c, k, t) -> live(12.1, 2.3 + Y, 570.7, v(9.7, 1.95, 574.4), 44F, k, t), t -> List.of(one("sunspirit", t, 0.6)));
        // laughing; and then whatever that is, on the other side of the doors
        add(BOOM + 20, "laughing", Size.MEDIUM, (c, k, t) -> live(10.6, 1.8 + Y, 577.6, v(8.6, 1.7, 571.6), 48F, k, t), t -> List.of(one("harbinger", t, 0.6), one("mutant", t, 0.7)));
        add(SLIME_IN - 4, "hush", Size.WIDE, (c, k, t) -> { var s = Cam.push(Cam.look(v(13.2, 3.2, 578.6), v(13.6, 2.0, 567.0), 44F), 1.6 * Cam.ease(k)); for (int b : new int[]{26, 38, 66}) s = Cam.punch(s, t, BOOM + b, 5F); return s; }, t -> List.of());
        add(SLIME_IN + 54, "small", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(13.3, 1.75, 572.6), v(13.6, 0.75, 564.4), 48F), 0.6 * Cam.ease(k)), t -> t < SLIME_IN + 28 ? List.of() : List.of(one("mimicube", t, 0.5)));
        add(SLIME_SIP - 2, "hop", Size.FULL, (c, k, t) -> Cam.settle(u -> Cam.look(v(17.3, 1.9, 578.2), new Vec3(who("mimicube", u, 0).x, Y + 0.9, who("mimicube", u, 0).z), 34F), t, 1.4F, 0.8F), t -> List.of(new Mark("rope:mimicube", new Vec3(who("mimicube", t, 0).x, Y + 0.5, who("mimicube", t, 0).z))));
        // a drink. And whoever has the stool beside it
        on(LOOKS4 - 6, "sip", Size.FULL, "mimicube", 0.6, v(17.7, 1.9, 568.9), 34F);
        add(SCAN - 2, "scoot", Size.FULL, (c, k, t) -> live(20.5, 2.45 + Y, 568.05, v(20.9, 1.45, 572.0), 46F, k, t), t -> List.of(one("mimicube", t, 0.5), one("enforcer", t, 0.6)));
        // the machines' table: "...Nice laser." "Thank you. Cool bombs."
        add(BOMBS - 4, "laser", Size.MEDIUM, (c, k, t) -> live(14.9, 2.4 + Y, 584.6, v(14.5, 1.85, 576.4), 46F, k, t), t -> List.of(one("harbinger", t, 0.6), one("obliterator", t, 0.6), one("nameless", t, 0.7)));
        on(CUP - 8, "bombs", Size.MEDIUM, "obliterator", 0.7, v(12.6, 2.3, 580.6), 44F);
        // "I have a cup holder." "...That IS impressive."
        on(CUPNICE - 4, "cup", Size.CLOSE, "nameless", 0.62, v(15.2, 2.3, 581.4), 35F);
        on(GUARD4 - 4, "cupnice", Size.MEDIUM, "harbinger", 0.7, v(16.2, 2.2, 580.6), 42F);
        // a drink. No. Dinner. No. A dance? (side on, the same picture three times: him, what he wants, and what comes down between the two)
        add(PUNCH4 - 2, "guard1", Size.FULL, (c, k, t) -> Cam.punch(Cam.push(Cam.look(v(18.6, 2.3, 572.6).add(0, 0, 0.6 * (Room.walked(t).z - Room.AT_BAR.z)), v(25.2, 2.0, 573.9).add(0, 0, 0.6 * (Room.walked(t).z - Room.AT_BAR.z)), 44F), 0.3 * Cam.ease(k)), t, AXE1, 4F), t -> List.of(one("maledictus", t, 0.6), one("aptrgangr", t, 0.3)));
        add(FLOOR4 - 2, "guard2", Size.FULL, (c, k, t) -> Cam.punch(live(15.6, 2.2 + Y, 581.0, v(14.6, 2.0, 587.7), 46F, k, t), t, AXE2, 4F), t -> List.of(one("maledictus", t, 0.6), one("aptrgangr", t, 0.3)));
        add(PRISON - 6, "guard3", Size.FULL, (c, k, t) -> Cam.punch(live(11.8, 2.2 + Y, 591.4, v(13.2, 2.0, 584.8), 46F, k, t), t, AXE3, 4F), t -> List.of(one("maledictus", t, 0.6), one("aptrgangr", t, 0.3)));
        // "The prison is GONE." "...You don't even get PAID."
        add(UNPAID - 5, "prison", Size.MEDIUM, (c, k, t) -> live(15.6, 2.0 + Y, 590.4, v(12.95, 1.8, 585.0), 39F, k, t), t -> List.of(one("maledictus", t, 0.7)));
        add(ATBAR4 - 2, "unpaid", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(13.4, 2.2, 591.8), v(13.2, 2.1, 584.9), 41F), 0.4 * Cam.ease(k)), t -> List.of(one("maledictus", t, 0.6), one("aptrgangr", t, 0.3)));
        // the two of them, at the bar; and somebody else who does not get one: that picture again
        add(DAP - 2, "atbar", Size.FULL, (c, k, t) -> Cam.punch(live(18.4, 2.3 + Y, 571.8, v(25.0, 2.0, 572.4), 45F, k, t), t, AXE4, 4F), t -> List.of(one("maledictus", t, 0.6), one("sneak", t, 0.6)));
        // two of them, about to kill each other
        add(DAP + 36, "loom", Size.FULL, (c, k, t) -> live(14.6, 1.7 + Y, 570.5, v(14.6, 1.95, 577.6), 42F, k, t), t -> List.of(one("dapper0", t, 0.7), one("dapper1", t, 0.7)));
        add(DAPLAUGH - 4, "faceoff", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(19.0, 2.5, 574.6), v(13.9, 2.45, 577.5), 44F), 0.6 * Cam.ease(k)), t -> List.of(one("dapper0", t, 0.8), one("dapper1", t, 0.8)));
        // no they are not
        add(CAKE4 - 2, "dap", Size.MEDIUM, (c, k, t) -> Cam.punch(live(14.9, 1.9 + Y, 571.2, v(14.6, 2.1, 577.6), 42F, k, t), t, CLASP, 9F), t -> List.of(one("dapper0", t, 0.7), one("dapper1", t, 0.7)));
        // the cake; who is cutting it; and that is how it is cut
        add(FALLS4 - 6, "cake", Size.FULL, (c, k, t) -> Cam.punch(Cam.push(Cam.look(v(16.1, 3.9, 581.7), v(14.7, 2.0, 575.4), 48F), 0.7 * Cam.ease(k)), t, SLASH4, 6F), t -> List.of(one("knight", t, 0.6)));
        add(SERVE4 - 2, "slices", Size.CLOSE, (c, k, t) -> live(12.5, 2.9 + Y, 580.6, v(14.7, 1.6, 576.4), 44F, k, t), t -> List.of());
        add(MICCALL - 6, "serve", Size.MEDIUM, (c, k, t) -> live(17.3, 1.9 + Y, 580.6, v(15.7, 1.55, 575.6), 44F, k, t), t -> List.of(one("knight", t, 0.6)));
        // "¡Jefe! They want you at the microphone!"
        add(HAPPY, "mic", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(12.3, 3.3, 597.2), v(12.7, 3.3, 603.0), 34F), 0.4 * Cam.ease(k)), t -> List.of(one("trumpeter", t, 0.6)));
        // him: of course they do
        add(WIDE4 + 2, "ofcourse", Size.CLOSE, (c, k, t) -> Cam.look(v(8.9, 1.9, 574.6), him(t).add(0, -0.1, 0), 40F), t -> List.of(ghost(t)));
        // the whole party at once, and him over the top of it, down to the microphone
        add(ANN_ONE - 6, "flight", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(4.5, 7.6, 606.5).lerp(v(13.2, 5.4, 608.2), Cam.ease(k)), v(12.5, 2.0, 585.0).lerp(mid(u), 0.8), 58F), t, 1.0F, 0.75F), t -> List.of(ghostMid(t)));
    }

    // ================================================================== the introduction

    private static void announce() {
        // "...for ONE reason."; and here it is, on a card
        add(CARD4 + 21, "reason", Size.CLOSE, (c, k, t) -> live(15.9, 4.05 + Y, 599.1, him(t).add(-0.1, -0.4, 0), 37F, k, t), t -> List.of(ghost(t)));
                // out of his eyes: what it says
        add(CARD4 + 50, "reads", Size.INSERT, (c, k, t) -> Cam.look(v(13.5, 4.62, 602.18), v(13.5, 3.15, 602.02), 52F), t -> List.of());
        // he stops. Again, closer
        add(CARD4 + 104, "again4", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(15.0, 4.2, 599.0), v(13.4, 3.4, 602.7), 38F), 0.5 * Cam.ease(k)), t -> List.of(ghost(t)));
        // turned over; and is there somebody behind him? "...It's not ME?"
        add(CRAZY - 2, "notme", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(16.3, 4.0, 596.7), v(13.5, 3.3, 602.9), 37F), 0.9 * Cam.ease(k)), t -> List.of(ghost(t)));
        // it cannot say that
        add(SOFT - 8, "crazy", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(16.4, 4.1, 599.4), mid(u).add(0, 0.1, 0), 49F), t, 0.8F, 0.6F), t -> List.of(ghostMid(t)));
        // who is waiting for him to say it
        add(ANN_NIGHT - 4, "waiting", Size.FULL, (c, k, t) -> live(10.4, 4.1 + Y, 602.5, v(13.3, 3.75, 600.2), 42F, k, t), ShowCamera::wisps);
        // "...Well. It IS their night."
        add(GROIDS - 6, "theirs", Size.CLOSE, (c, k, t) -> live(15.7, 3.7 + Y, 601.35, v(13.5, 3.4, 603.0), 52F, k, t), t -> List.of(ghost(t)));
        // "Ladies and gentlemen... and other things with too many heads...": over all those heads, and up to him: "THE GROIDS!"
        add(DIM + 2, "groids", Size.WIDE, (c, k, t) -> Cam.punch(Cam.dolly(v(12.4, 5.0, 587.4), v(13.2, 4.0, 592.6), v(13.5, 3.4, 603.0), Cam.ease(Math.min(1F, k * 1.25F)), 40F), t, NAMED, 6F), t -> List.of(ghostMid(t)));
        // dark; four small lights over everybody, and away to the stage
        add(ANN_MEX - 6, "lights4", Size.WIDE, (c, k, t) -> Cam.dolly(v(13.9, 6.4, 580.6), v(13.9, 5.8, 583.4), v(14.2, 3.9, 599.0), Cam.ease(k), 56F), t -> t < LIGHTS4 + 18 ? List.of() : wisps(t));
        // on the drums: him, then up out of the floor
        add(IN_MEX - 12, "ann_mex", Size.MEDIUM, (c, k, t) -> live(24.6, 3.3 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(IN_MEX + 34, "in_mex", Size.WIDE, (c, k, t) -> Cam.punch(Cam.dolly(v(12.0, 7.6, 600.4), v(12.0, 8.4, 601.6), v(13.5, 5.5, 606.4), Cam.ease(k), 46F), t, IN_MEX, 6F), t -> t < IN_MEX ? List.of() : List.of(on(P.MEX, t)));
        // what he has brought with him
        add(FLINCH - 4, "tempest", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(14.6, 8.2, 603.0), v(13.6, 5.9, 606.5), 38F), 0.3 * Cam.ease(k)), t -> List.of(on(P.MEX, t)));
        // the front rows
        add(ANN_ZERO - 8, "flinch", Size.WIDE, (c, k, t) -> live(12.9, 4.1 + Y, 601.2, v(16.6, 2.0, 592.8), 50F, k, t), t -> List.of(one("queen", t, 0.7), one("wither", t, 0.7), one("lich", t, 0.7)));
        // on the bass: him, and down out of the roof, with his chest
        add(IN_ZERO - 12, "ann_zero", Size.MEDIUM, (c, k, t) -> live(28.0, 3.0 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(TRIO - 4, "in_zero", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(6.4, 2.8, 598.4), v(7.2, 3.0, 598.4), v(8.2, 3.3, 603.4), Cam.ease(k), 44F), t, IN_ZERO, 7F), t -> t < IN_ZERO + 6 ? List.of() : List.of(on(P.ZERO, t)));
        // five small ones: up at him; and down
        add(NETHERITE - 6, "trio", Size.FULL, (c, k, t) -> live(9.3, 3.35 + Y, 600.4, v(9.45, 0.7, 598.3), 50F, k, t), t -> List.of(one("scared1", t, 0.6), one("scared3", t, 0.6)));
        // "That Zero guy mined a lot of netherite. I wonder where that all went."
        add(ANN_BLIND - 6, "netherite", Size.MEDIUM, (c, k, t) -> live(10.6, 3.9 + Y, 598.1, v(5.9, 2.6, 599.3), 46F, k, t), t -> List.of(one("demonlord", t, 0.7)));
        // on lead guitar: him, and in on their knees
        add(IN_BLIND - 25, "ann_blind", Size.MEDIUM, (c, k, t) -> live(24.0, 2.7 + Y, 597.6, mid(t).add(0, 0.2, 0), 42F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_MELVIN - 6, "in_blind", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(17.0, 2.7, 598.8), v(18.6, 3.0, 599.2), aim(P.BLIND, t, 0.4), Cam.ease(k), 50F), t -> t < IN_BLIND ? List.of() : List.of(on(P.BLIND, t)));
        // and on the microphone
        add(RENT4 - 2, "ann_melvin", Size.CLOSE, (c, k, t) -> live(24.8, 3.6 + Y, 598.8, him(t).add(0, -0.25, 0), 38F, k, t), t -> List.of(ghost(t)));
        // "...but he's got a NICE basement!": between us
        add(IN_MELVIN - 14, "basement", Size.MEDIUM, (c, k, t) -> live(28.4, 3.5 + Y, 597.2, him(t).add(0, -0.2, 0), 34F, k, t), t -> List.of(ghost(t)));
        add(BACK4 - 4, "in_melvin", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(14.6, 2.6, 597.4), v(13.9, 3.2, 598.6), aim(P.MELVIN, t, 0.5), Cam.ease(k), 40F), t, IN_MELVIN, 5F), t -> t < IN_MELVIN ? List.of() : List.of(on(P.MELVIN, t)));
        // the doors again: the ones who were there at the start
        add(Ghosts.CUT5, "five", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(13.9, 2.3, 578.0), v(13.6, 1.5, 567.2), 40F), 0.8 * Cam.ease(k)), t -> t < BACK4 + 24 ? List.of() : early(t));
        add(GETUP - 4, "walkin", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(15.4, 4.6, 602.6), Ghosts.mid(Ghosts.G.FAST, u).add(0, 0.2, 0), 52F), t, 1.2F, 0.8F), t -> early(t));
        // "Amigos! What are you waiting for? Get UP here!"
        add(UP4, "getup", Size.CLOSE, (c, k, t) -> live(27.0, 4.3 + Y, 597.1, him(t).add(0, -0.1, 0), 31F, k, t), t -> List.of(ghost(t)));
        // and up they come
        add(ANN_GO - 8, "up", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(13.0, 5.0, 588.2), v(13.6, 2.8, 601.0), 52F), 0.8 * Cam.ease(k)), t -> List.of(ghostly(Ghosts.G.FAST, t), on(P.MELVIN, t)));
        // "They beat every single one of you... Make some NOISE!": all four, over the crowd's heads
        move(CLICKS - 4, "noise", Size.WIDE, v(7.0, 5.0, 587.8), v(10.0, 5.2, 589.4), v(15.0, 2.9, 603.5), v(15.2, 2.9, 603.5), 52F, 0, t -> { List<Mark> l = new ArrayList<>(all(t)); l.add(ghostMid(t)); return l; });
        // one, two, three, four
        player(SONG, "clicks", Size.MEDIUM, P.MEX, 38, 26, 3.0, 2.7, 2.6, 2.4, 0.9, 42F);
    }

    // ================================================================== the song, to the bar

    private static void first() {
        // the riff alone: the strings, then who is playing them; everyone in
        add(beat(2.7), "strings", Size.INSERT, (c, k, t) -> Cam.look(home(P.BLIND).add(lerp(k, -0.5, 0.5), 1.0, -1.5), Band.strings(P.BLIND, t), 40F), t -> List.of(new Mark("band:BLIND", Band.strings(P.BLIND, t))));
        player(beat(5.41), "riff", Size.CLOSE, P.BLIND, -40, -14, 2.7, 2.3, 0.35, 0.7, 0.45, 46F);
        move(BOOTH4, "hit", Size.WIDE, v(13.7, 5.0, 589.4), v(13.7, 4.6, 592.0), v(13.8, 3.2, 604.0), v(13.8, 3.1, 604.0), 52F, beat(5.41), ShowCamera::all);
        // in the middle of everybody: "I actually like this song."
        add(FACE4 - 2, "ilike", Size.MEDIUM, (c, k, t) -> live(13.6, 4.2 + Y, 595.6, v(16.0, 3.0, 584.8), 38F, k, t), t -> List.of(one("chariot", t, 0.7), one("paimon", t, 0.8)));
        add(NOTBAD - 4, "face4", Size.CLOSE, (c, k, t) -> live(14.6, 4.0 + Y, 592.4, v(15.2, 2.9, 584.8), 32F, k, t), t -> List.of(one("chariot", t, 0.58)));
        // "Yeah. It's not too bad."
        on(HORNS4, "notbad", Size.CLOSE, "paimon", 0.62, v(17.8, 2.8, 591.9), 29F);
        horns(JUNK, "horns1", -16, 14, 6.0, 5.2, 44F);
        // what is junk?
        add(JUNK + 48, "junk1", Size.FULL, (c, k, t) -> live(30.5, 1.75 + Y, 573.9, v(30.75, 1.7, 570.5), 33F, k, t), ShowCamera::wisps);
        add(JUNK + 130, "junk2", Size.FULL, (c, k, t) -> live(32.0, 1.65 + Y, 572.9, v(30.8, 1.7, 570.6), 36F, k, t), t -> List.of(wisp(Wisps.W.RED, t), wisp(Wisps.W.PURPLE, t)));
        add(WRESTLE4 - 2, "junk3", Size.FULL, (c, k, t) -> live(29.9, 1.8 + Y, 573.9, v(30.7, 1.7, 570.5), 34F, k, t), ShowCamera::wisps);
        // the arm wrestle; decided. "Best of three?"
        add(SLAM + 10, "wrestle", Size.MEDIUM, (c, k, t) -> Cam.punch(live(8.7, 3.05 + Y, 576.9, v(4.75, 2.12, 573.7), 37F, k, t), t, SLAM, 6F), t -> t < SLAM ? List.of(one("helvar", t, 0.6), one("enforcer", t, 0.6)) : List.of(one("helvar", t, 0.6)));
        add(BOWL4, "three", Size.MEDIUM, (c, k, t) -> live(11.7, 2.1 + Y, 575.8, v(5.3, 1.65, 573.9), 36F, k, t), t -> List.of(one("helvar", t, 0.6), one("enforcer", t, 0.3)));
        // bowling
        add(STRIKE - 16, "troll", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(19.6, 1.7, 590.4), v(22.6 - 1.2 * Cam.ease(k), 1.3, 585.2), 48F), t, 1.5F, 0.8F), t -> List.of(one("troll", t, 0.6)));
        add(STRIKE + 18, "strike", Size.WIDE, (c, k, t) -> Cam.punch(Cam.look(v(5.4, 3.3, 585.9), v(14.0, 1.0, 585.3), 50F), t, STRIKE, 7F), t -> t < STRIKE - 2 ? List.of() : List.of());
        // his head, very happy; the rest of him, a long way behind it, feeling for it
        add(EYE4, "again", Size.CLOSE, (c, k, t) -> live(6.3, 1.35 + Y, 586.6, v(16.0, 0.75, 584.4), 36F, k, t), t -> List.of(one("bowlhead", t, 0.3)));
        // somebody who did not fit
        add(CHORUS1, "window", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(22.4, 2.7, 573.6), v(25.6, 2.7, 566.8), 44F), 0.5 * Cam.ease(k)), t -> List.of(one("strawkobold", t, 0.6)));
        move(HYDRA4, "chorus1", Size.WIDE, v(8.4, 5.0, 588.4), v(11.0, 5.1, 590.0), v(13.8, 3.1, 603.6), v(13.8, 3.1, 603.6), 50F, beat(48.12), ShowCamera::all);
        // three heads, one drink
        add(CHICKEN4, "hydra", Size.FULL, (c, k, t) -> live(14.0, 2.3 + Y, 585.4, v(14.5, 1.9, 578.4), 50F, k, t), t -> List.of(one("hydra", t, 0.6)));
        // "Junk!"
        add(HOLA - 10, "sirok", Size.MEDIUM, (c, k, t) -> live(-0.2, 3.2 + Y, 577.6, v(-1.35, 4.25, 589.0), 48F, k, t), t -> List.of(one("sirok", t, 0.6)));
    }

    // ================================================================== the bar

    private static void bar() {
        double y = Y;
        add(PAT_HAND + 4, "hola", Size.MEDIUM, (c, k, t) -> live(26.8, y + 2.2, 567.9, new Vec3(26.4, y + 1.6, 571.0), 54F, k, t), t -> List.of(ghost(t), one("girl1", t, 0.6)));
        add(ONEDANCE - 4, "taken", Size.MEDIUM, (c, k, t) -> Cam.look(v(24.8, 3.7, 567.3), v(27.0, 1.3, 571.8), 60F), t -> List.of(ghostMid(t), one("girl1", t, 0.6)));
        add(CLAP - 4, "onedance", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(27.0, 1.4, 569.0), v(25.3, 1.35, 571.25), 57F), 0.2 * Cam.ease(k)), t -> List.of(new Mark("ghost", him(t).add(0, -0.4, 0))));
        // a clap on the back that does not go through: Ignis. Two fingers up; two drinks
        add(SOULFIRE - 4, "ignis", Size.MEDIUM, (c, k, t) -> Cam.punch(live(24.0, y + 2.5, 567.45, new Vec3(23.8, y + 1.95, 571.25), 58F, k, t), t, CLAP, 6F), t -> List.of(ghost(t), one("ignis", t, 0.7)));
        add(CHANGED - 4, "soulfire", Size.CLOSE, (c, k, t) -> live(24.4, y + 1.8, 568.8, Room.HIS_SPOT.add(0, 0.4, 0).lerp(him(t), 0.3), 44F, k, t), t -> List.of(ghost(t)));
        add(WHYSTART - 4, "changed", Size.CLOSE, (c, k, t) -> live(24.5, y + 2.7, 567.5, Show.ignisHead(t).add(0, -0.35, 0), 36F, k, t), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        add(ROBOT4, "whystart", Size.CLOSE, (c, k, t) -> live(23.3, y + 2.0, 568.15, him(t).add(0, -0.1, 0), 31F, k, t), t -> List.of(ghost(t)));
        // three machines do the robot; the room loses its mind; they do not know why
        add(PUZZLED4, "robot", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(14.1, 3.0, 594.0), v(14.0, 1.8, 584.4), 57F), 0.7 * Cam.ease(k)), t -> List.of(one("monstrosity", t, 0.6)));
        add(NOTABLE - 13, "puzzled", Size.FULL, (c, k, t) -> live(10.4, 2.4 + Y, 593.0, v(14.4, 1.9, 584.4), 58F, k, t), t -> List.of(one("monstrosity", t, 0.6)));
        // "For the record... you were VERY notable." The laugh
        add(LAUGH - 4, "notable", Size.MEDIUM, (c, k, t) -> live(23.6, y + 2.6, 567.45, new Vec3(23.9, y + 1.9, 571.25), 56F, k, t), t -> List.of(ghost(t), one("ignis", t, 0.8)));
        add(CLINK - 3, "laugh", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(25.0, 2.6, 567.6), Show.ignisHead(LAUGH + 10F).add(0.2, -0.45, 0), 47F), 0.3 * Cam.ease(k)), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        // the clink, on the chorus
        add(beat(96.6), "clink", Size.INSERT, (c, k, t) -> Cam.punch(Cam.look(v(23.1, 2.7, 568.3), v(23.9, 1.95, 571.45), 40F), t, CLINK, 5F), t -> List.of());
        move(beat(98.6), "chorus2", Size.WIDE, v(18.8, 5.0, 588.8), v(16.2, 5.1, 590.6), v(13.4, 3.1, 604.0), v(13.4, 3.1, 604.0), 51F, 0, ShowCamera::all);
        // somebody is trying very hard to hold it in
        add(LETGO + 17, "holdin", Size.FULL, (c, k, t) -> Cam.punch(Cam.push(Cam.look(v(14.3, 2.1, 584.7), v(14.4, 1.15, 577.2), 58F), 0.8 * Cam.ease(k)), t, LETGO, 7F), t -> List.of(one("mcreeper", t, 0.6)));
        add(AIR4, "disgust", Size.FULL, (c, k, t) -> live(16.6, 1.8 + Y, 583.2, v(12.6, 1.05, 577.6), 46F, k, t), t -> List.of(one("near2", t, 0.5)));
        // the solo; and beside it, somebody else's, on nothing
        add(ARM4, "airguitar", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(14.4, 2.5, 596.4), v(15.4, 2.2, 595.8), mid(t), Cam.ease(k), 52F), t -> List.of(ghostMid(t)));
        // something is missing; something goes by
        add(HI4, "missing", Size.FULL, (c, k, t) -> live(14.2, 2.7 + Y, 584.0, v(14.6, 1.65, 577.2), 52F, k, t), t -> List.of(one("dapper0", t, 0.7)));
    }

    // ================================================================== the solo, and no power

    private static void dark() {
        // "hi :)"
        add(OUT4, "hi", Size.FULL, (c, k, t) -> live(-2.6, 1.6 + Y, 573.0, v(-2.85, 1.15, 568.2), 44F, k, t), t -> List.of(one("gerbin", t, 0.6), one("makima", t, 0.6)));
        // outside, somebody is having a very good time; and that was the power
        add(DARK4 + 7, "dancing", Size.SKY, (c, k, t) -> Cam.look(v(1.5, 4.2, 560.5), v(31.0, 9.0, 543.0), 50F), t -> List.of());
        // the whole hall, with nothing on
        add(RISE4 - 2, "nothing", Size.INSERT, (c, k, t) -> Cam.push(Cam.look(v(13.5, 3.8, 588.6), v(13.5, 4.0, 603.0), 62F), 0.3 * Cam.ease(k)), t -> List.of());
        // he has not moved. Something stands up behind him
        add(CAVE - 2, "father", Size.SKY, (c, k, t) -> Cam.between(Cam.look(v(3.5, 3.6, 557.6), v(33.0, 10.5, 543.0), 50F), Cam.look(v(2.0, 3.2, 558.4), v(33.0, 17.0, 535.0), 62F), Cam.ease(Math.min(1, k * 1.5F))), t -> List.of());
        // two eyes; everybody; and a small light
        add(TORCH - 6, "eyes", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(13.7, 3.5, 601.0), v(13.8, 1.75, 594.4), 44F), 0.6 * Cam.ease(k)), t -> List.of());
        add(LANTERNS - 6, "light", Size.MEDIUM, (c, k, t) -> live(17.2, 2.6 + Y, 598.6, v(13.4, 2.0, 594.4), 38F, k, t), t -> List.of(one("dweller", t, 0.7)));
        // up over the whole of them: "Remember the first night?" "Best night ever."
        add(REMEMBER4 + 44, "lanterns", Size.WIDE, (c, k, t) -> Cam.drift(Cam.between(Cam.look(v(13.6, 3.2, 581.6), v(14.2, 4.4, 592.0), 56F), Cam.look(v(14.2, 4.3, 583.2), v(14.3, 4.9, 589.6), 50F), Cam.ease(k)), 0.012F, t), t -> t < LANTERNS + 40 ? List.of() : wisps(t));
        add(POLE_UP - 2, "bestnight", Size.WIDE, (c, k, t) -> live(17.6, 5.3 + Y, 585.0, v(13.6, 5.1, 589.2), 52F, k, t), t -> List.of(wisp(Wisps.W.GREEN, t), wisp(Wisps.W.BLUE, t)));
        // putting it back, with his father watching
        add(BURST4, "putback", Size.SKY, (c, k, t) -> Cam.look(v(4.0, 4.0, 556.0), v(31.5, 12.5, 532.0), 60F), t -> List.of());
    }

    // ================================================================== and everybody else

    private static void party() {
        move(GATE4 - 1, "blast", Size.WIDE, v(13.5, 5.0, 589.4), v(13.5, 4.6, 592.2), v(13.6, 3.3, 604.0), v(13.6, 3.2, 604.0), 54F, BURST4, ShowCamera::all);
        // "My king. The gate held." "I never doubted it, old friend."
        add(DOUBT - 3, "held", Size.MEDIUM, (c, k, t) -> live(14.9, 2.0 + Y, 582.6, v(14.4, 1.7, 576.2), 44F, k, t), t -> List.of(one("enforcer", t, 0.6), one("ignis", t, 0.6)));
        add(YOU - 4, "doubt", Size.MEDIUM, (c, k, t) -> live(16.6, 2.3 + Y, 581.0, v(13.8, 2.0, 576.4), 40F, k, t), t -> List.of(one("ignis", t, 0.7)));
        // "And YOU. You locked me in a box." "It was a very good box."
        add(BOX4 - 3, "you", Size.MEDIUM, (c, k, t) -> live(19.2, 4.3 + Y, 578.4, v(13.9, 2.4, 574.9), 42F, k, t), t -> List.of(one("ignis", t, 0.7), one("helvar", t, 0.6)));
        add(HORNS5, "box", Size.MEDIUM, (c, k, t) -> live(17.0, 3.2 + Y, 579.9, v(14.2, 2.7, 573.8), 46F, k, t), t -> List.of(one("helvar", t, 0.7), one("ignis", t, 0.7)));
        // round again, and he has seen who has it
        add(SOB - 2, "chase", Size.FULL, (c, k, t) -> Cam.look(v(12.4, 2.2, 594.2), v(4.4 + 0.27 * (t - HORNS5), 1.35, 587.4), 43F), t -> List.of(one("wolf", t, 0.6)));
        // something in all of its eyes
        add(SKYV, "sob", Size.MEDIUM, (c, k, t) -> live(16.6, 3.6 + Y, 596.0, v(20.0, 2.7, 588.6), 46F, k, t), t -> List.of(one("urghast", t, 0.6)));
        // the Skyvern has passengers
        add(BIGS, "skyvern", Size.FULL, (c, k, t) -> Cam.settle(u -> Cam.look(v(12.5, 3.2, 592.6), one("skyvern", Math.max(u, com.groid.papon.finale.Room.cut(SKYV)), 0.6).at().add(0, 0.3, 0), 38F), t, 1.0F, 0.9F), t -> List.of(one("skyvern", t, 0.6)));
        // three dancers
        add(RIDE4, "bigs", Size.FULL, (c, k, t) -> live(13.0, 1.9 + Y, 585.6, v(13.4, 1.65, 578.6), 41F, k, t), t -> List.of(one("dancer1", t, 0.6)));
        // the whole room, from the back of it; and him, bent over the solo
        // him; and who is behind him; and who is behind them
        add(RIDE4 + 66, "conga", Size.WIDE, (c, k, t) -> Cam.look(v(16.2 - 0.072 * (t - RIDE4), 2.5, 594.8), v(19.5 - 0.072 * (t - RIDE4), 2.0, 585.3), 60F), t -> List.of(ghostMid(t)));
        add(CHORUS3, "conga2", Size.WIDE, (c, k, t) -> Cam.look(v(24.7 - 0.072 * (t - RIDE4), 3.0, 596.1), v(27.5 - 0.072 * (t - RIDE4), 2.1, 585.3), 60F), t -> List.of(one("congayeti", t, 0.6)));
        move(SURF, "chorus3", Size.WIDE, v(13.4, 4.9, 588.8), v(13.4, 5.0, 591.0), v(13.6, 3.2, 604.0), v(13.6, 3.2, 604.0), 52F, CHORUS3, ShowCamera::all);
        // over all of their heads
        add(TAP, "surf", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(Wisps.flamingo(u).add(-3.4, 3.2, -7.0), Wisps.flamingo(u).add(0, 0.75, 1.2), 56F), t, 1.2F, 0.8F), t -> List.of(on(P.BLIND, t)));
    }

    // ================================================================== what everything was for

    private static void end() {
        // a tap on the shoulder. "...For me?"
        add(BANGER4, "forme", Size.MEDIUM, (c, k, t) -> live(14.4, 2.1 + Y, 580.6, v(12.2, 1.35, 585.2), 48F, k, t), t -> t < TAP ? List.of(ghostMid(t)) : List.of(ghostMid(t), one("girl1", t, 0.6)));
        on(HORNS6, "banger", Size.MEDIUM, "maledictus", 0.72, v(25.8, 2.1, 598.4), 38F);
        // fetch
        add(STRAWS, "throw", Size.WIDE, (c, k, t) -> Cam.look(v(13.6, 2.2, 594.8), v(16.6 - 8.3 * Cam.ease(Math.max(0, (t - HORNS6 - THROWN) / 34)), 1.7, 586.4), 50F), t -> List.of(one("wolf", t, 0.6)));
        // a drink each
        add(PAID4, "straws", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(25.6, 2.95, 572.0), v(25.15, 2.75, 565.6), 44F), 0.4 * Cam.ease(k)), t -> List.of());
        // "How much per drink?" ... "Do you take soul pay?"
        add(LAST4, "paid", Size.MEDIUM, (c, k, t) -> Cam.look(v(29.9, 2.9, 568.3), v(31.9, 2.3, 571.2), 63F), t -> List.of(one("helvar", t, 0.76), one("barkobold", t, 0.6)));
        // the last hit
        move(JUNKTOO - 30, "lasthit", Size.WIDE, v(13.5, 4.8, 590.2), v(13.5, 5.3, 588.4), v(13.5, 3.2, 604.0), v(13.5, 3.2, 604.0), 52F, LASTHIT, ShowCamera::all);
        // "Junk to you too!"
        add(SQUEEZE - 2, "junktoo", Size.MEDIUM, (c, k, t) -> live(12.7, 3.7 + Y, 598.9, v(14.0, 3.9, 602.4), 38F, k, t), t -> t < JUNKTOO - 1 ? List.of(face(P.MELVIN, t)) : List.of(face(P.MELVIN, t), wisp(Wisps.W.GREEN, t)));
        // the camera, up. That is not the camera. "Whoops. Wrong setting."
        add(SMILE4 - 6, "wrongone", Size.MEDIUM, (c, k, t) -> Cam.punch(live(14.5, 2.75 + Y, 598.0, v(13.5, 2.25, 593.2), 42F, k, t), t, ZAP, 8F), t -> List.of(one("harbinger", t, 0.7)));
        // "Hold still. Smile."
        on(LENS, "smile", Size.CLOSE, "harbinger", 0.68, v(15.4, 3.2, 598.2), 32F);
        // everybody; and the picture
        add(END, "lens", Size.WIDE, (c, k, t) -> Cam.look(LENS_EYE, LENS_EYE.add(0, -0.2, 8.8), 52F), t -> List.of(on(P.MELVIN, t), on(P.ZERO, t), on(P.BLIND, t), on(P.MEX, t)));
    }
}
