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
        // inside the doors, the roar: "Listen to them. They LOVE me."
        add(ROADIE, "love", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(13.6, 1.9, 574.2), him(t).add(0, -0.15, 0), 50F), 0.6 * Cam.ease(k)), t -> List.of(ghost(t)));
        // what they are cheering: a roadie has set down the mic stand. It bows
        add(WISPS, "backs", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(10.5, 3.6, 593.0), Room.MIC.add(0.2, 0.9, 0.6), 22F), 0.5 * Cam.ease(k)), t -> List.of(one("roadie", t, 0.6)));
        // past his ear and round the whole hall, the camera turning after them
        add(THEYALL - 4, "wisps", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(15.2, 2.9, 566.9), v(13.2, 2.6, 580).lerp(Wisps.at(Wisps.W.PURPLE, u), 0.35 * Cam.ease(k) + 0.1), 64F), t, 1.4F, 0.8F), t -> List.of());
        // stopped dead in a row before everybody
        add(CHART, "theyall", Size.FULL, (c, k, t) -> live(13.9, 2.75 + Y, 576.6, v(13.55, 2.95, 572.7), 28F, k, t), t -> t < CHART - 8 ? wisps(t) : List.of());
        // you must be this strong
        on(TAG - 4, "chart", Size.MEDIUM, "enforcer", 0.55, v(6.4, 1.7, 574.6), 46F);
        // one very small zombie, one very long name
        add(GROUP, "franklin", Size.MEDIUM, (c, k, t) -> live(10.1, 1.75 + Y, 576.4, v(9.85, 1.45, 571.6), 46F, k, t), t -> List.of(ghost(t), one("franklin", t, 0.6)));
        // the support group
        add(YEAH1 - 28, "farmed", Size.FULL, (c, k, t) -> live(4.6, 2.3 + Y, 586.2, v(4.3, 1.95, 579.2), 50F, k, t), t -> List.of(one("wither", t, 0.7), one("golem", t, 0.7), one("minoshroom", t, 0.7)));
        on(YEAH2 - 3, "yeah1", Size.MEDIUM, "golem", 0.72, v(2.1, 1.9, 583.4), 46F);
        add(YEAH3 - 8, "yeah2", Size.MEDIUM, (c, k, t) -> live(5.6, 1.8 + Y, 584.4, v(7.0, 1.55, 579.6), 42F, k, t), t -> List.of(one("minoshroom", t, 0.7)));
        on(SECS - 4, "yeah3", Size.MEDIUM, "enforcer", 0.74, v(3.2, 1.85, 581.8), 46F);
        add(TALLY - 6, "secs", Size.MEDIUM, (c, k, t) -> live(3.0, 2.5 + Y, 586.0, v(3.9, 1.8, 579.2), 46F, k, t), t -> List.of(one("wither", t, 0.7), one("golem", t, 0.7), one("enforcer", t, 0.7)));
        // its back
        add(BETTER - 8, "tally", Size.MEDIUM, (c, k, t) -> live(0.3, 1.9 + Y, 586.0, v(-0.6, 1.6, 581.0), 44F, k, t), t -> List.of(one("tallied", t, 0.6)));
        // the other one
        add(SLIME - 2, "better", Size.MEDIUM, (c, k, t) -> live(8.6, 2.0 + Y, 586.8, v(8.8, 1.55, 580.4), 46F, k, t), t -> t < BETTER + 4 ? List.of(one("minoshroom", t, 0.7)) : t < BETTER_GO + 14 ? List.of(one("minoshroom", t, 0.7), one("better", t, 0.7)) : List.of(one("better", t, 0.7)));
        // the scariest thing in the room
        add(SLIME_IN + 2, "laughing", Size.MEDIUM, (c, k, t) -> live(10.6, 1.8 + Y, 577.6, v(8.6, 1.7, 571.6), 48F, k, t), t -> List.of(one("harbinger", t, 0.6), one("mutant", t, 0.7)));
        add(SLIME_IN + 28, "silence", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(12.2, 1.5, 580.4), v(9.4, 1.5, 568.6), 58F), 0.5 * Cam.ease(k)), t -> List.of(one("harbinger", t, 0.6), one("mimicube", t, 0.5)));
        add(SLIME_SIP - 2, "hop", Size.FULL, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(who("mimicube", u, 0).x - 0.2, Y + 0.75, 577.2), new Vec3(who("mimicube", u, 0).x, Y + 0.85, who("mimicube", u, 0).z), 30F), t, 1.6F, 0.8F), t -> List.of(new Mark("rope:mimicube", new Vec3(who("mimicube", t, 0).x, Y + 0.5, who("mimicube", t, 0).z))));
        on(SLIME_OUT + 2, "sip", Size.FULL, "mimicube", 0.6, v(17.7, 1.9, 568.9), 34F);
        add(CHESTS - 2, "phew", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(14.4, 1.7, 580.0), v(9.6, 1.6, 568.6), 56F), 0.5 * Cam.ease(k)), t -> List.of(one("harbinger", t, 0.6)));
        // Zero's chests
        add(QUEUE - 2, "chests", Size.MEDIUM, (c, k, t) -> live(35.6, 2.5 + Y, 569.8, v(33.9, 1.7, 575.0), 52F, k, t), t -> t < CHESTS + 92 ? List.of(one("demonlord", t, 0.6), one("monstrosity", t, 0.7)) : List.of(one("demonlord", t, 0.6)));
        // the queue
        add(LAMP - 2, "queue", Size.FULL, (c, k, t) -> Cam.dolly(v(15.6, 2.6, 578.4), v(16.4, 2.4, 577.8), v(22.2, 1.5, 574.6), Cam.ease(k), 54F), t -> List.of(one("naga", t, 0.5), one("lich", t, 0.7)));
        // "...Was that lamp always there?"
        add(GREET1 - 10, "lamp", Size.MEDIUM, (c, k, t) -> live(5.0, 2.1 + Y, 578.4, v(4.25, 1.75, 573.4), 42F, k, t), t -> t < LAMP_UP - 2 ? List.of(one("helvar", t, 0.7)) : List.of(one("helvar", t, 0.7), wisp(Wisps.W.BLUE, t)));
        // "Buenas noches! Please, do not get up!": nobody has
        add(GREET3 - 24, "greet", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(13.0, 2.1, 575.9).add((him(Math.max(u, GREET1 - 10)).x - 13.0) * 0.6, 0, 0), mid(Math.max(u, GREET1 - 10)).add(0, 0.2, 0), 50F), t, 1.2F, 0.7F), t -> List.of(ghostMid(t)));
        // "And YOU!": over one very small kobold
        add(MICCALL - 6, "kobold", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(7.3, 1.15, 576.9), v(9.4, 1.35, 572.6), 48F), 0.5 * Cam.ease(k)), t -> t < GREET3 - 14 ? List.of(one("fan", t, 0.6)) : List.of(ghostMid(t), one("fan", t, 0.6)));
        // "¡Jefe! They want you at the microphone!"
        add(HAPPY, "mic", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(12.3, 3.3, 597.2), v(12.7, 3.3, 603.0), 34F), 0.4 * Cam.ease(k)), t -> List.of(one("trumpeter", t, 0.6)));
        // him: of course they do
        add(WIDE4 + 2, "ofcourse", Size.CLOSE, (c, k, t) -> Cam.look(v(8.9, 1.9, 574.6), him(t).add(0, -0.1, 0), 40F), t -> List.of(ghost(t)));
        // the whole party at once, and him over the top of it, down to the microphone
        add(ANN_ONE - 6, "flight", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(4.5, 7.6, 606.5).lerp(v(13.2, 5.4, 608.2), Cam.ease(k)), v(12.5, 2.0, 585.0).lerp(mid(u), 0.8), 58F), t, 1.0F, 0.75F), t -> List.of(ghostMid(t)));
    }

    // ================================================================== the introduction

    private static void announce() {
        // "...for ONE reason."
        add(CARD4 - 2, "reason", Size.CLOSE, (c, k, t) -> live(15.9, 3.5 + Y, 598.6, him(t).add(0, -0.25, 0), 34F, k, t), t -> List.of(ghost(t)));
        // the card: "...It is not me?"
        add(GROIDS - 6, "card", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(13.0, 3.7, 598.4), v(13.4, 3.45, 603.1), 40F), 0.5 * Cam.ease(k)), t -> List.of(ghost(t)));
        // "Ladies and gentlemen... and other things with too many heads... THE GROIDS!": from the front, and from behind all those heads
        add(DIM + 2, "groids", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(13.0, 3.3, 593.6), v(13.4, 3.4, 596.6), v(13.5, 3.5, 603.1), Cam.ease(k), 36F), t -> List.of(ghostMid(t)));
        // dark; four small lights over everybody, and away to the stage
        add(ANN_MEX - 6, "lights4", Size.WIDE, (c, k, t) -> Cam.dolly(v(13.9, 6.4, 580.6), v(13.9, 5.8, 583.4), v(14.2, 3.9, 599.0), Cam.ease(k), 56F), t -> t < LIGHTS4 + 18 ? List.of() : wisps(t));
        // on the drums: him, then up out of the floor
        add(IN_MEX - 12, "ann_mex", Size.MEDIUM, (c, k, t) -> live(24.6, 3.3 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(EIGHT - 6, "in_mex", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(13.0, 5.2, 601.2), v(13.3, 5.7, 602.6), v(13.5, 4.6, 606.6), Cam.ease(k), 44F), t, IN_MEX, 6F), t -> t < IN_MEX ? List.of() : List.of(on(P.MEX, t)));
        // "I got him eight times."
        on(ANN_ZERO - 8, "eight", Size.CLOSE, "helvar", 0.84, v(5.8, 2.35, 576.9), 34F);
        // on the bass: him, and down out of the roof, at five frames a second
        add(IN_ZERO - 12, "ann_zero", Size.MEDIUM, (c, k, t) -> live(28.0, 3.0 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(SLAPPED - 14, "in_zero", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(6.4, 2.8, 598.4), v(7.2, 3.0, 598.4), v(8.2, 3.3, 603.4), Cam.ease(k), 44F), t, IN_ZERO, 7F), t -> t < IN_ZERO + 6 ? List.of() : List.of(on(P.ZERO, t)));
        add(PRESENT - 6, "slap", Size.MEDIUM, (c, k, t) -> live(9.6, 3.2 + Y, 598.6, v(7.3, 3.1, 603.4), 46F, k, t), t -> List.of(on(P.ZERO, t), one("roadie", t, 0.6)));
        add(ANN_BLIND - 6, "present", Size.MEDIUM, (c, k, t) -> live(6.0, 3.6 + Y, 598.9, v(7.6, 3.85, 602.9), 35F, k, t), t -> t < PRESENT + 12 ? List.of(face(P.ZERO, t)) : List.of(face(P.ZERO, t), wisp(Wisps.W.RED, t)));
        // on lead guitar: him, and in on their knees
        add(IN_BLIND - 25, "ann_blind", Size.MEDIUM, (c, k, t) -> live(24.0, 2.7 + Y, 597.6, mid(t).add(0, 0.2, 0), 42F, k, t), t -> List.of(ghostMid(t)));
        add(SWORD - 14, "in_blind", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(17.0, 2.7, 598.8), v(18.6, 3.0, 599.2), aim(P.BLIND, t, 0.4), Cam.ease(k), 50F), t -> t < IN_BLIND ? List.of() : List.of(on(P.BLIND, t)));
        // a better sword; and the flamingo
        add(ANN_MELVIN - 6, "sword", Size.MEDIUM, (c, k, t) -> live(21.5, 3.7 + Y, 598.8, v(19.7, 3.75, 603.0), 34F, k, t), t -> t < SWORD || t > FLAMINGO + 34 ? List.of(on(P.BLIND, t)) : List.of(on(P.BLIND, t), wisp(Wisps.W.PURPLE, t)));
        // and on the microphone
        add(IN_MELVIN - 12, "ann_melvin", Size.CLOSE, (c, k, t) -> live(24.8, 3.6 + Y, 598.8, him(t).add(0, -0.25, 0), 38F, k, t), t -> List.of(ghost(t)));
        add(ZOMBIEBOW - 6, "in_melvin", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(14.6, 2.6, 597.4), v(13.9, 3.2, 598.6), aim(P.MELVIN, t, 0.5), Cam.ease(k), 40F), t, IN_MELVIN, 5F), t -> t < IN_MELVIN ? List.of() : List.of(on(P.MELVIN, t)));
        // it was that one
        on(ISAWIT - 4, "zombiebow", Size.MEDIUM, "franklin", 0.6, v(29.6, 1.1, 577.6), 34F);
        add(ANN_GO - 6, "isawit", Size.MEDIUM, (c, k, t) -> live(15.6, 3.7 + Y, 598.8, v(14.0, 3.9, 602.4), 38F, k, t), t -> List.of(face(P.MELVIN, t), wisp(Wisps.W.GREEN, t)));
        // "The ones who beat EVERYTHING! Make some NOISE!": all four, over the crowd's heads
        move(LEAVES - 4, "noise", Size.WIDE, v(7.0, 4.0, 588.5), v(10.0, 4.6, 590.5), v(15.5, 3.4, 603.5), v(16.0, 3.4, 603.5), 58F, 0, t -> { List<Mark> l = new ArrayList<>(all(t)); l.add(ghostMid(t)); return l; });
        // somebody has seen enough of them already
        add(CLICKS - 4, "leaves", Size.MEDIUM, (c, k, t) -> live(12.4, 1.9 + Y, 570.6, who("warden", t, 0.6), 46F, k, t), t -> List.of(one("warden", t, 0.6)));
        // one, two, three, four
        player(SONG, "clicks", Size.MEDIUM, P.MEX, 38, 26, 3.0, 2.7, 2.6, 2.4, 0.9, 42F);
    }

    // ================================================================== the song, to the bar

    private static void first() {
        // the riff alone: the strings, then who is playing them; everyone in
        add(beat(2.7), "strings", Size.INSERT, (c, k, t) -> Cam.look(home(P.BLIND).add(lerp(k, -0.5, 0.5), 1.0, -1.5), Band.strings(P.BLIND, t), 40F), t -> List.of(new Mark("band:BLIND", Band.strings(P.BLIND, t))));
        player(beat(5.41), "riff", Size.CLOSE, P.BLIND, -40, -14, 2.7, 2.3, 0.35, 0.7, 0.45, 46F);
        move(BOOTH4, "hit", Size.WIDE, v(13.7, 3.7, 593.6), v(13.7, 3.2, 596.6), v(13.8, 4.2, 604.0), v(13.8, 3.8, 604.0), 68F, beat(5.41), ShowCamera::all);
        // "This is beneath us." A foot. "...I actually like this song."
        add(FOOT, "booth", Size.MEDIUM, (c, k, t) -> live(-5.4, 2.0 + Y, 575.6, v(-6.2, 1.65, 569.6), 44F, k, t), t -> List.of(one("chariot", t, 0.6), one("azazel", t, 0.6)));
        add(ILIKE - 8, "foot", Size.INSERT, (c, k, t) -> Cam.push(Cam.look(v(-6.3, 0.95, 573.0), v(-5.1, 0.6, 569.8), 44F), 0.35 * Cam.ease(k)), t -> List.of());
        add(ILIKE + 40, "ilike", Size.MEDIUM, (c, k, t) -> live(-3.5, 2.45 + Y, 573.0, v(-4.95, 2.35, 569.8), 40F, k, t), t -> List.of(one("azazel", t, 0.78)));
        add(JUNK, "wheels", Size.MEDIUM, (c, k, t) -> live(-7.0, 1.6 + Y, 575.0, v(-6.7, 1.5, 569.6), 44F, k, t), t -> List.of(one("chariot", t, 0.5)));
        // what is junk?
        add(JUNK + 48, "junk1", Size.FULL, (c, k, t) -> live(30.5, 1.75 + Y, 573.9, v(30.75, 1.7, 570.5), 33F, k, t), ShowCamera::wisps);
        add(JUNK + 130, "junk2", Size.FULL, (c, k, t) -> live(32.0, 1.65 + Y, 572.9, v(30.8, 1.7, 570.6), 36F, k, t), t -> List.of(wisp(Wisps.W.RED, t), wisp(Wisps.W.PURPLE, t)));
        add(WRESTLE4 - 2, "junk3", Size.FULL, (c, k, t) -> live(29.9, 1.8 + Y, 573.9, v(30.7, 1.7, 570.5), 34F, k, t), ShowCamera::wisps);
        // the arm wrestle; decided, and written down
        add(NOTED - 5, "wrestle", Size.MEDIUM, (c, k, t) -> Cam.punch(live(10.2, 2.0 + Y, 574.6, v(4.6, 1.5, 574.2), 44F, k, t), t, SLAM, 6F), t -> t < SLAM ? List.of(one("helvar", t, 0.6), one("enforcer", t, 0.6)) : List.of(one("helvar", t, 0.6)));
        add(BOWL4, "noted", Size.MEDIUM, (c, k, t) -> live(5.9, 2.7 + Y, 577.4, v(4.3, 1.9, 573.4), 38F, k, t), t -> t < NOTED ? List.of(one("helvar", t, 0.78)) : List.of(one("helvar", t, 0.78), wisp(Wisps.W.BLUE, t)));
        // bowling
        add(STRIKE - 16, "troll", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(19.6, 1.7, 590.4), v(22.6 - 1.2 * Cam.ease(k), 1.3, 585.2), 48F), t, 1.5F, 0.8F), t -> List.of(one("troll", t, 0.6)));
        add(STRIKE + 18, "strike", Size.WIDE, (c, k, t) -> Cam.punch(Cam.look(v(5.6, 1.25, 587.4), v(12.4, 1.5, 585.0), 52F), t, STRIKE, 7F), t -> t < STRIKE - 6 ? List.of() : List.of());
        on(EYE4, "again", Size.FULL, "bowlder", 0.55, v(11.8, 1.6, 590.2), 40F);
        // somebody who did not fit
        add(CHORUS1, "window", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(27.0, 2.0, 575.2), v(25.2, 2.45, 567.5), 46F), 0.8 * Cam.ease(k)), t -> List.of(one("strawkobold", t, 0.6)));
        move(BUFFET4, "chorus1", Size.WIDE, v(8.4, 3.5, 591.6), v(11.0, 3.8, 593.0), v(13.8, 3.8, 603.6), v(13.8, 3.8, 603.6), 62F, beat(48.12), ShowCamera::all);
        // a fork; salad
        add(CHICKEN4, "buffet", Size.MEDIUM, (c, k, t) -> live(-1.9, 2.3 + Y, 589.4, v(-6.2, 1.5, 591.2), 48F, k, t), t -> t < BUFFET4 + 14 ? List.of(one("meature", t, 0.5)) : List.of(one("gorger", t, 0.6), one("meature", t, 0.5)));
        // "Junk!"
        add(HOLA - 10, "sirok", Size.MEDIUM, (c, k, t) -> live(-0.9, 2.5 + Y, 580.4, v(-2.9, 2.0, 586.2), 48F, k, t), t -> t < CHICKEN4 + 36 ? List.of(one("sirok", t, 0.6)) : List.of(one("sirok", t, 0.6), wisp(Wisps.W.GREEN, t)));
    }

    // ================================================================== the bar

    private static void bar() {
        double y = Y;
        add(PAT_HAND + 4, "hola", Size.MEDIUM, (c, k, t) -> live(26.8, y + 2.2, 568.3, new Vec3(26.4, y + 1.6, 571.8), 54F, k, t), t -> List.of(ghost(t), one("girl1", t, 0.6)));
        add(ONEDANCE - 4, "taken", Size.MEDIUM, (c, k, t) -> Cam.look(v(23.2, 3.2, 568.0), v(26.8, 1.3, 572.8), 58F), t -> List.of(ghostMid(t), one("girl1", t, 0.6)));
        add(CLAP - 4, "onedance", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(27.0, 1.4, 569.6), v(25.3, 1.35, 572.0), 48F), 0.2 * Cam.ease(k)), t -> List.of(new Mark("ghost", him(t).add(0, -0.4, 0))));
        // a clap on the back that does not go through: Ignis. Two fingers up; two drinks
        add(SOULFIRE - 4, "ignis", Size.MEDIUM, (c, k, t) -> Cam.punch(live(24.0, y + 2.5, 567.7, new Vec3(23.8, y + 1.95, 572.0), 58F, k, t), t, CLAP, 6F), t -> List.of(ghost(t), one("ignis", t, 0.7)));
        add(CHANGED - 4, "soulfire", Size.CLOSE, (c, k, t) -> live(24.4, y + 1.8, 569.4, Room.HIS_SPOT.add(0, 0.4, 0).lerp(him(t), 0.3), 44F, k, t), t -> List.of(ghost(t)));
        add(WHYSTART - 4, "changed", Size.CLOSE, (c, k, t) -> live(24.5, y + 2.7, 568.2, Show.ignisHead(t).add(0, -0.35, 0), 36F, k, t), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        int why = WHYSTART + 84;
        add(why, "whystart", Size.CLOSE, (c, k, t) -> live(23.2, y + 2.0, 568.3, him(t).add(0, -0.1, 0), 31F, k, t), t -> List.of(ghost(t)));
        // verse two, over by the stage
        int cut = Ofrenda.at(com.groid.papon.finale.Beat.snap(85.0));
        player(cut, "verse2", Size.CLOSE, P.MELVIN, -28, -10, 2.8, 2.5, 1.2, 1.5, 0.85, 40F);
        player(NOTABLE - 13, "riff2", Size.MEDIUM, P.BLIND, 40, 16, 4.0, 3.6, 0.5, 0.9, 0.4, 46F);
        // "For the record... you were VERY notable." The laugh
        add(LAUGH - 4, "notable", Size.MEDIUM, (c, k, t) -> live(23.6, y + 2.6, 567.7, new Vec3(23.9, y + 1.9, 572.0), 56F, k, t), t -> List.of(ghost(t), one("ignis", t, 0.8)));
        add(CLINK - 3, "laugh", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(25.0, 2.6, 568.0), Show.ignisHead(LAUGH + 10F).add(0.2, -0.45, 0), 40F), 0.3 * Cam.ease(k)), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        // the clink, on the chorus
        add(beat(96.6), "clink", Size.INSERT, (c, k, t) -> Cam.punch(Cam.look(v(23.1, 2.7, 568.9), v(23.9, 1.95, 572.2), 40F), t, CLINK, 5F), t -> List.of());
        move(beat(98.6), "chorus2", Size.WIDE, v(17.6, 3.4, 592.6), v(15.0, 3.6, 594.6), v(13.4, 3.9, 604.0), v(13.4, 3.8, 604.0), 64F, 0, ShowCamera::all);
        player(HOLDDRINK - 4, "bass2", Size.MEDIUM, P.ZERO, 30, 6, 4.0, 3.6, 0.8, 1.2, 0.5, 48F);
        // "Hold my drink."
        add(beat(103.4), "holddrink", Size.MEDIUM, (c, k, t) -> live(25.6, y + 2.5, 567.8, new Vec3(24.1, y + 1.7, 572.2), 60F, k, t), t -> t < GOES + 4 ? List.of(ghost(t), one("ignis", t, 0.7)) : List.of(one("ignis", t, 0.7)));
        // behind the singer, somebody else has a microphone
        add(beat(107.35), "backup", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(20.8, 3.2, 598.6), v(21.6, 3.3, 598.9), v(22.5, 3.5, 603.2), Cam.ease(k), 44F), t -> List.of(ghostMid(t)));
    }

    // ================================================================== the solo, and no power

    private static void dark() {
        player(beat(109.0), "solo", Size.MEDIUM, P.BLIND, -56, -10, 3.7, 3.3, 0.7, 0.5, 0.4, 48F);
        on(AURA - 2, "knight", Size.MEDIUM, "knight", 0.6, v(24.8, 3.3, 597.4), 42F);
        // its pose; his; the verdict
        add(TAIL4, "aura", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(25.7, 3.1, 595.4), v(24.6, 3.85, 602.8), 44F), 0.7 * Cam.ease(k)), t -> List.of(ghostMid(t), one("knight", t, 0.6)));
        // outside, somebody has been keeping time
        add(DARK4 + 10, "tail", Size.SKY, (c, k, t) -> Cam.look(v(10.6, 5.2, 518.0), v(31.6, 6.4, 535.0), 56F), t -> List.of());
        // nothing at all; then green over melvin
        add(LANTERNS - 6, "greenlit", Size.FULL, (c, k, t) -> Cam.push(Cam.look(v(12.0, 3.4, 595.8), v(13.5, 4.4, 602.7), 46F), 0.8 * Cam.ease(k)), t -> t < GREENLIT + 4 ? List.of() : List.of(on(P.MELVIN, t)));
        // up over the whole of them
        add(REMEMBER4 + 88, "lanterns", Size.WIDE, (c, k, t) -> Cam.drift(Cam.between(Cam.look(v(13.6, 3.2, 581.6), v(14.2, 4.4, 592.0), 56F), Cam.look(v(14.2, 4.3, 583.2), v(14.3, 4.9, 589.6), 50F), Cam.ease(k)), 0.012F, t), t -> t < LANTERNS + 40 ? List.of() : wisps(t));
        add(READY - 2, "bestnight", Size.WIDE, (c, k, t) -> live(17.6, 5.3 + Y, 585.0, v(13.6, 5.1, 589.2), 52F, k, t), t -> t >= READY - 8 ? List.of() : List.of(wisp(Wisps.W.GREEN, t), wisp(Wisps.W.BLUE, t), wisp(Wisps.W.RED, t)));
        // "Ready or not. Here I come."
        add(BURST4, "ready", Size.MEDIUM, (c, k, t) -> live(4.6, 2.3 + Y, 574.2, v(2.2, 1.9, 568.9), 50F, k, t), t -> List.of(one("obliterator", t, 0.6)));
    }

    // ================================================================== and everybody else

    private static void party() {
        move(SCREAM4 - 8, "burst", Size.WIDE, v(13.5, 3.6, 592.6), v(13.5, 3.3, 595.8), v(13.6, 4.4, 604.0), v(13.6, 4.0, 604.0), 70F, BURST4, ShowCamera::all);
        // nose to nose
        add(PAIMON4, "found", Size.MEDIUM, (c, k, t) -> Cam.punch(live(6.6, 1.5 + Y, 571.6, v(2.0, 1.35, 570.4), 48F, k, t), t, SCREAM4 + 8, 8F), t -> List.of(one("obliterator", t, 0.6), one("hider", t, 0.6)));
        // "...None shall pass."
        add(NONE - 10, "cork", Size.MEDIUM, (c, k, t) -> live(26.4, 2.0 + Y, 580.8, v(26.4, 1.55, 587.4), 46F, k, t), t -> t < CORK ? List.of(one("paimon", t, 0.6), one("queen", t, 0.6)) : List.of());
        add(BESTPART, "none", Size.MEDIUM, (c, k, t) -> live(23.2, 2.1 + Y, 583.6, v(25.5, 2.0, 587.8), 42F, k, t), t -> List.of(one("paimon", t, 0.86)));
        // "I liked the part where we all died."
        add(SCYLLA4, "bestpart", Size.FULL, (c, k, t) -> live(19.9, 6.0 + Y, 578.4, v(19.5, 6.45, 582.5), 26F, k, t), t -> List.of(wisp(Wisps.W.BLUE, t), wisp(Wisps.W.PURPLE, t)));
        // "Shh."
        add(GHOSTS4, "shh", Size.MEDIUM, (c, k, t) -> live(28.6, 1.8 + Y, 574.6, v(31.6, 1.6, 580.0), 46F, k, t), t -> List.of(one("scylla", t, 0.7)));
        // the ones from the start
        add(CARDS - 2, "cameback", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(16.4, 4.3, 602.0), v(14.0, 1.95, 596.0), 66F), 0.5 * Cam.ease(k)), t -> { List<Mark> l = new ArrayList<>(); for (Ghosts.G g : Ghosts.G.values()) l.add(ghostly(g, t)); return l; });
        for (Ghosts.G g : Ghosts.G.values()) {
            Vec3 at = Ghosts.mid(g, CARDS - 6F);
            double side = g.ordinal() % 2 == 0 ? 0.9 : -0.9;
            add(Ghosts.card(g) + CARD_T - 2, "card_" + g.name().toLowerCase(java.util.Locale.ROOT), Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(at.add(side, 1.3, 3.75), at.add(0.0, 0.12, 0), 40F), 0.3 * Cam.ease(k)), t -> g == Ghosts.G.FAST ? List.of() : List.of(ghostly(g, t)));
        }
        // "You were here at the START?" ... "Then you are in the FRONT, amigos!"
        add(INFRONT - 3, "atstart", Size.MEDIUM, (c, k, t) -> live(13.6, 2.6 + Y, 594.2, v(15.9, 3.4, 600.6), 42F, k, t), t -> List.of(ghostMid(t)));
        add(CHORUS3 + 22, "infront", Size.CLOSE, (c, k, t) -> live(17.8, 3.3 + Y, 596.9, him(t).add(0, -0.2, 0), 37F, k, t), t -> List.of(ghost(t)));
        // FOUND IT; and he surfs in it
        add(SURF, "foundit", Size.WIDE, (c, k, t) -> live(13.0, 4.1 + Y, 591.4, v(17.0, 3.9, 596.0), 48F, k, t), t -> t < FOUND ? List.of() : List.of(wisp(Wisps.W.PURPLE, t)));
        add(TAP - 4, "surf", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(Wisps.flamingo(u).add(-2.4, 1.7, -7.4), Wisps.flamingo(u).add(0, 0.75, 1.2), 56F), t, 1.2F, 0.8F), t -> List.of(on(P.BLIND, t)));
    }

    // ================================================================== what everything was for

    private static void end() {
        // a tap on the shoulder. "...For me?"
        add(BANGER4, "forme", Size.MEDIUM, (c, k, t) -> live(14.4, 2.1 + Y, 580.6, v(12.2, 1.35, 585.2), 48F, k, t), t -> t < TAP ? List.of(ghostMid(t)) : List.of(ghostMid(t), one("girl1", t, 0.6)));
        on(WHEELS + 2, "banger", Size.MEDIUM, "maledictus", 0.72, v(25.8, 2.1, 598.4), 38F);
        add(HUG4, "flatout", Size.FULL, (c, k, t) -> live(20.8, 2.4 + Y, 591.4, v(16.6, 2.6, 585.4), 54F, k, t), t -> List.of(one("chariot", t, 0.6)));
        add(FULL, "hug", Size.MEDIUM, (c, k, t) -> live(4.4, 2.2 + Y, 585.8, v(3.6, 1.75, 579.6), 46F, k, t), t -> List.of(one("wither", t, 0.6), one("golem", t, 0.6)));
        add(HI4, "full", Size.MEDIUM, (c, k, t) -> live(31.8, 2.6 + Y, 578.8, v(35.0, 1.8, 574.2), 46F, k, t), t -> List.of(one("demonlord", t, 0.6)));
        // "hi :)"
        add(PAID4, "hi", Size.FULL, (c, k, t) -> live(-2.6, 1.6 + Y, 573.0, v(-2.85, 1.15, 568.2), 44F, k, t), t -> List.of(one("gerbin", t, 0.6), one("makima", t, 0.6)));
        // "...Paid in full." And the lamp
        add(LAST4, "paid", Size.MEDIUM, (c, k, t) -> live(31.0, 2.4 + Y, 567.7, v(32.2, 2.0, 571.6), 41F, k, t), t -> t >= LAST4 - 4 ? List.of(one("helvar", t, 0.76)) : List.of(one("helvar", t, 0.76), wisp(Wisps.W.BLUE, t)));
        // the last hit
        move(KEPT - 6, "lasthit", Size.WIDE, v(13.5, 3.4, 592.8), v(13.5, 3.9, 591.6), v(13.5, 4.2, 604.0), v(13.5, 4.2, 604.0), 66F, LASTHIT, ShowCamera::all);
        // the last of the end stone, put away carefully
        add(JUNKTOO - 24, "kept", Size.MEDIUM, (c, k, t) -> live(9.4, 3.6 + Y, 598.6, v(8.0, 3.4, 602.8), 42F, k, t), t -> List.of(on(P.ZERO, t), wisp(Wisps.W.RED, t)));
        // "Junk to you too!"
        add(SQUEEZE - 2, "junktoo", Size.MEDIUM, (c, k, t) -> live(12.7, 3.7 + Y, 598.9, v(14.0, 3.9, 602.4), 38F, k, t), t -> t < JUNKTOO - 1 ? List.of(face(P.MELVIN, t)) : List.of(face(P.MELVIN, t), wisp(Wisps.W.GREEN, t)));
        // "Hold still. Smile."
        on(LENS, "smile", Size.CLOSE, "harbinger", 0.68, v(15.0, 2.6, 591.2), 40F);
        // everybody; the four of them, right up to the lens; and the picture he takes
        add(END, "lens", Size.WIDE, (c, k, t) -> Cam.look(LENS_EYE, LENS_EYE.add(0, -0.35, 15), 57F), t -> List.of(on(P.MELVIN, t), ghost(t)));
    }
}
