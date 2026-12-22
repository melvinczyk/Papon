package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import com.groid.papon.finale.Band;
import com.groid.papon.finale.Band.P;
import com.groid.papon.finale.Ofrenda;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.Room;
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
        Vec3 h = home(p);
        add(to, name, size, (c, k, t) -> Cam.look(round(h, lerp(k, a0, a1), lerp(k, d0, d1), lerp(k, u0, u1)), aim(p, t, up), fov), t -> List.of(on(p, t)));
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

    private static List<Mark> all(float t) { return List.of(on(P.MELVIN, t), on(P.BLIND, t), on(P.ZERO, t)); }

    static void takes(List<Take> l) {
        out = l;
        last = ROOM;
        hello();
        announce();
        first();
        bar();
        blackout();
        second();
        out = null;
    }

    // ================================================================== he works the room

    private static void hello() {
        // inside the doors, the roar: "Listen to them. They LOVE me."
        add(ROADIE, "love", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(13.6, 1.9, 574.2), him(t).add(0, -0.15, 0), 50F), 0.6 * Cam.ease(k)), t -> List.of(ghost(t)));
        // what they are cheering: a roadie has set down the mic stand. It bows
        add(GREET1 - 10, "backs", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(10.5, 3.6, 593.0), Room.MIC.add(0.2, 0.9, 0.6), 22F), 0.5 * Cam.ease(k)), t -> List.of(rope("roadie", t, 0.6)));
        // "Buenas noches! Please, do not get up!": nobody has
        add(GREET2 - 36, "greet", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(12.4, 2.1, 575.6).add((him(u).x - 12.5) * 0.6, 0, 0), mid(u).add(0, 0.2, 0), 50F), t, 1.2F, 0.7F), t -> List.of(ghostMid(t)));
        // the arm wrestle, him between the two of them
        add(GREET3 - 30, "wrestlers", Size.MEDIUM, (c, k, t) -> live(4.6, 2.5 + Y, 578.4, v(4.5, 1.7, 572.6), 54F, k, t), t -> List.of(ghostMid(t), rope("helvar", t, 0.6), rope("enforcer", t, 0.6)));
        // "And YOU!": over one very small kobold
        add(MICCALL - 6, "fan", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(10.5, 1.1, 577.0), v(9.5, 1.35, 572.6), 48F), 0.5 * Cam.ease(k)), t -> List.of(ghostMid(t), rope("fan", t, 0.6)));
        // "¡Jefe! They want you at the microphone!"
        add(HAPPY, "mic", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(12.6, 3.3, 597.2), v(13.6, 3.3, 603.0), 34F), 0.4 * Cam.ease(k)), t -> List.of(rope("trumpeter", t, 0.6)));
        // him: of course they do
        add(WIDE4 + 2, "ofcourse", Size.CLOSE, (c, k, t) -> Cam.look(v(8.9, 1.9, 574.6), him(t).add(0, -0.1, 0), 40F), t -> List.of(ghost(t)));
        // the whole party at once, and him over the top of it, down to the microphone
        add(ANN_OPEN - 14, "flight", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(v(23.5, 7.6, 606.5).lerp(v(20.5, 5.4, 607.5), Cam.ease(k)), v(12.5, 2.0, 585.0).lerp(mid(u), 0.8), 58F), t, 1.0F, 0.75F), t -> List.of(ghostMid(t)));
    }

    // ================================================================== the introductions

    private static void announce() {
        // "Ladies! Gentlemen! Things with too many heads!"
        add(ANN_ONE - 6, "ladies", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(13.0, 3.5, 594.4), v(13.4, 3.4, 596.4), v(13.5, 3.5, 603.1), Cam.ease(k), 34F), t -> List.of(ghostMid(t)));
        // "...for ONE reason."
        add(CARD4 - 2, "reason", Size.CLOSE, (c, k, t) -> live(16.4, 3.5 + Y, 599.4, him(t).add(0, -0.25, 0), 34F, k, t), t -> List.of(ghost(t)));
        // the card: "...It is not me?"
        add(ANN_FOUR - 4, "card", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(14.7, 3.7, 599.2), v(13.4, 3.45, 603.1), 40F), 0.5 * Cam.ease(k)), t -> List.of(ghost(t)));
        // "FOUR of them!": over his shoulder at everyone they beat
        add(ANN_ME - 5, "four", Size.WIDE, (c, k, t) -> Cam.dolly(v(18.2, 5.4, 608.6), v(16.6, 4.8, 608.8), v(12.4, 2.6, 596.0), Cam.ease(k), 60F), t -> List.of(ghostMid(t)));
        // "They even beat ME. ...Once."
        add(DIM + 2, "once", Size.CLOSE, (c, k, t) -> live(12.2, 3.5 + Y, 599.7, him(t).add(0, -0.2, 0), 36F, k, t), t -> List.of(ghost(t)));
        // the house goes down, breaker by breaker
        add(ANN_MEX - 6, "dim", Size.WIDE, (c, k, t) -> Cam.dolly(v(13.5, 7.4, 581.0), v(13.5, 6.8, 583.0), v(14.0, 3.0, 603.0), Cam.ease(k), 58F), t -> List.of(ghostMid(t)));
        // on the drums: him, then up out of the floor
        add(IN_MEX - 12, "ann_mex", Size.MEDIUM, (c, k, t) -> live(21.4, 3.3 + Y, 598.3, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_ZERO - 5, "in_mex", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(10.6, 3.7, 601.6), v(12.0, 4.5, 602.2), v(13.5, 4.3, 606.4), Cam.ease(k), 46F), t, IN_MEX, 6F), t -> t < IN_MEX ? List.of() : List.of(on(P.MEX, t)));
        // on the bass: him, and down out of the roof
        add(IN_ZERO - 12, "ann_zero", Size.MEDIUM, (c, k, t) -> live(25.6, 3.0 + Y, 598.4, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_BLIND - 5, "in_zero", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(6.4, 2.8, 598.4), v(7.6, 2.9, 598.8), v(8.4, 3.3, 603.4), Cam.ease(k), 44F), t, IN_ZERO, 7F), t -> t < IN_ZERO + 2 ? List.of() : List.of(on(P.ZERO, t)));
        // on lead guitar: him, and in on their knees
        add(IN_BLIND - 25, "ann_blind", Size.MEDIUM, (c, k, t) -> live(21.0, 2.7 + Y, 598.6, mid(t).add(0, 0.2, 0), 42F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_MELVIN - 5, "in_blind", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(17.0, 2.7, 598.8), v(18.6, 3.0, 599.2), aim(P.BLIND, t, 0.4), Cam.ease(k), 50F), t -> t < IN_BLIND ? List.of() : List.of(on(P.BLIND, t)));
        // and on the microphone
        add(IN_MELVIN - 20, "ann_melvin", Size.CLOSE, (c, k, t) -> live(22.0, 3.6 + Y, 599.9, him(t).add(0, -0.25, 0), 38F, k, t), t -> List.of(ghost(t)));
        add(ANN_GO - 6, "in_melvin", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(14.6, 2.6, 597.4), v(13.9, 3.2, 598.6), aim(P.MELVIN, t, 0.5), Cam.ease(k), 40F), t, IN_MELVIN, 5F), t -> t < IN_MELVIN ? List.of() : List.of(on(P.MELVIN, t)));
        // "The ones who beat EVERYTHING! Make some NOISE!": all four, over the crowd's heads
        move(CLICKS - 5, "noise", Size.WIDE, v(7.0, 4.0, 588.5), v(10.0, 4.6, 590.5), v(14.5, 3.4, 603.5), v(14.5, 3.4, 603.5), 52F, 0, ShowCamera::all);
        // one, two, three, four
        player(SONG, "clicks", Size.CLOSE, P.MEX, 24, 14, 3.1, 2.6, 1.5, 1.7, 0.8, 42F);
    }

    // ================================================================== the song, to the bar

    private static void first() {
        // the riff alone: the strings, then who is playing them
        add(beat(2.7), "strings", Size.INSERT, (c, k, t) -> Cam.look(home(P.BLIND).add(lerp(k, -0.5, 0.5), 1.0, -1.5), Band.strings(P.BLIND, t), 40F), t -> List.of(new Mark("band:BLIND", Band.strings(P.BLIND, t))));
        player(beat(5.41), "riff", Size.CLOSE, P.BLIND, -40, -14, 2.7, 2.3, 0.35, 0.7, 0.45, 46F);
        // everyone in
        move(beat(8.0), "hit", Size.WIDE, v(13.5, 3.7, 592.4), v(13.5, 3.2, 595.4), v(13.7, 4.0, 604.0), v(13.7, 3.8, 604.0), 66F, beat(5.41), ShowCamera::all);
        player(beat(10.77), "stabs", Size.MEDIUM, P.MEX, -58, -30, 3.6, 3.1, 2.6, 2.2, 0.5, 50F);
        // the whole hall: over their heads and in
        move(beat(13.4), "full", Size.WIDE, v(22.0, 7.4, 579.0), v(18.0, 5.6, 585.0), v(12.6, 2.8, 602.0), v(13.4, 3.2, 603.0), 62F, 0, ShowCamera::all);
        add(beat(16.0), "horns1", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(5.6, 3.0, 601.6), v(3.8, 3.4, 602.2), v(3.1, 3.4, 606.3), Cam.ease(k), 50F), t -> List.of(rope("trumpeter", t, 0.6), rope("trumpet2", t, 0.6)));
        player(beat(18.6), "spin", Size.MEDIUM, P.ZERO, 34, -20, 4.2, 3.6, 0.5, 1.1, 0.4, 48F);
        // round behind the singer: the hall they are about to sing to
        add(beat(21.2), "tomic", Size.WIDE, (c, k, t) -> Cam.look(round(home(P.MELVIN), lerp(k, 152, 205), 3.6, lerp(k, 2.0, 2.4)), aim(P.MELVIN, t, 0.6).add(0, -0.2, -2.6), 62F), t -> List.of(on(P.MELVIN, t)));
        // verse one
        player(beat(26.0), "verse1", Size.CLOSE, P.MELVIN, 24, 6, 2.9, 2.3, 1.45, 1.6, 0.9, 38F);
        // GAG: it is decided. "...Noted."
        add(beat(31.4), "wrestle", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.push(Cam.look(v(6.2, 2.7, 578.4), v(4.6, 1.5, 574.0), 50F), 0.5 * Cam.ease(k)), t, SLAM, 6F), t -> List.of(rope("helvar", t, 0.6)));
        player(beat(34.0), "bass1", Size.CLOSE, P.ZERO, -36, -14, 2.8, 2.5, 1.0, 1.3, 0.6, 42F);
        // the front rows, off the lip of the stage
        move(CHICKEN - 14, "rows", Size.SKY, v(16.4, 4.4, 600.7), v(12.4, 4.0, 600.7), v(13.6, 1.6, 592.0), v(10.6, 1.5, 592.0), 60F, 0, t -> List.of());
        // GAG: the roast chicken leaves the buffet
        add(CHICKEN + 66, "chicken", Size.SKY, (c, k, t) -> Cam.settle(u -> Cam.look(v(-2.6, 1.5, 587.2), u < CHICKEN + 6 ? v(-7.2, 1.6, 591.0) : at("chicken", Math.min(u, CHICKEN + 60), 0.5), 52F), t, 1.6F, 0.8F), t -> t < CHICKEN + 40 ? List.of(rope("chicken", t, 0.5)) : List.of());
        // the two guitars
        move(beat(44.0), "pair", Size.MEDIUM, v(18.6, 3.2, 597.6), v(16.6, 3.4, 598.0), v(16.6, 3.3, 603.2), v(16.2, 3.4, 603.2), 48F, 0, t -> List.of(on(P.BLIND, t), on(P.MELVIN, t)));
        player(beat(46.4), "drums1", Size.CLOSE, P.MEX, 20, -16, 2.9, 2.6, 1.9, 1.6, 0.7, 44F);
        move(KNOCK - 24, "chorus1", Size.WIDE, v(8.4, 3.5, 591.6), v(11.0, 3.8, 593.0), v(13.8, 3.8, 603.6), v(13.8, 3.8, 603.6), 62F, beat(48.12), ShowCamera::all);
        // GAG: they all knock on wood; so does he
        add(beat(53.2), "knock", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(19.6, 2.5, 567.9), v(21.5, 1.45, 571.8), 54F), 0.4 * Cam.ease(k)), t -> List.of(ghostMid(t)));
        player(LIMBO - 10, "fill", Size.INSERT, P.MEX, -34, -20, 2.4, 2.2, 1.7, 1.7, 0.4, 40F);
        // GAG: how low can he go
        add(beat(58.4), "limbo", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(18.4, 2.0, 590.0), v(18.6, 1.7, 591.8), v(24.0, 1.3, 593.6), Cam.ease(k), 54F), t -> t > LIMBO + 14 && t < LIMBO + 60 ? List.of() : List.of(ghostMid(t)));
        add(HOLA - 10, "horns2", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(1.4, 2.7, 602.2), v(2.6, 2.7, 602.0), v(3.2, 3.5, 606.3), Cam.ease(k), 50F), t -> List.of(rope("trumpeter", t, 0.6)));
    }

    // ================================================================== the bar

    private static void bar() {
        double y = Y;
        add(PAT_HAND + 4, "hola", Size.MEDIUM, (c, k, t) -> live(26.8, y + 2.2, 568.3, new Vec3(26.4, y + 1.6, 571.8), 54F, k, t), t -> List.of(ghost(t), rope("girl1", t, 0.6)));
        add(ONEDANCE - 4, "taken", Size.MEDIUM, (c, k, t) -> Cam.look(v(23.2, 3.2, 568.0), v(26.8, 1.3, 572.8), 58F), t -> List.of(ghostMid(t), rope("girl1", t, 0.6)));
        add(CLAP - 4, "onedance", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(27.0, 1.4, 569.6), v(25.3, 1.35, 572.0), 48F), 0.2 * Cam.ease(k)), t -> List.of(new Mark("ghost", him(t).add(0, -0.4, 0))));
        // a clap on the back that does not go through: Ignis. Two fingers up; two drinks
        add(SOULFIRE - 4, "ignis", Size.MEDIUM, (c, k, t) -> Cam.punch(live(24.3, y + 2.5, 567.9, new Vec3(24.2, y + 1.95, 572.0), 58F, k, t), t, CLAP, 6F), t -> List.of(ghost(t), rope("ignis", t, 0.7)));
        add(CHANGED - 4, "soulfire", Size.CLOSE, (c, k, t) -> live(24.4, y + 1.8, 569.4, Room.HIS_SPOT.add(0, 0.4, 0).lerp(him(t), 0.3), 44F, k, t), t -> List.of(ghost(t)));
        add(WHYSTART - 4, "changed", Size.CLOSE, (c, k, t) -> live(22.4, y + 2.3, 568.9, Show.ignisHead(t).add(0, -0.35, 0), 40F, k, t), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        int why = WHYSTART + 84;
        add(why, "whystart", Size.CLOSE, (c, k, t) -> live(26.6, y + 2.1, 568.8, him(t).add(0, -0.1, 0), 44F, k, t), t -> List.of(ghost(t)));
        // verse two, over by the stage
        int cut = Ofrenda.at(com.groid.papon.finale.Beat.snap(85.0));
        player(cut, "verse2", Size.CLOSE, P.MELVIN, -28, -10, 2.8, 2.5, 1.2, 1.5, 0.85, 40F);
        player(NOTABLE - 13, "riff2", Size.MEDIUM, P.BLIND, 40, 16, 3.6, 3.2, 0.5, 0.9, 0.4, 46F);
        // "For the record... you were VERY notable." The laugh
        add(LAUGH - 4, "notable", Size.MEDIUM, (c, k, t) -> live(23.6, y + 2.6, 567.7, new Vec3(24.4, y + 1.9, 572.0), 52F, k, t), t -> List.of(ghost(t), rope("ignis", t, 0.8)));
        add(CLINK - 10, "laugh", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(22.0, 1.9, 568.6), Show.ignisHead(LAUGH + 10F).add(0, -0.3, 0), 48F), 0.3 * Cam.ease(k)), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t))));
        // the clink, on the chorus
        add(beat(96.6), "clink", Size.CLOSE, (c, k, t) -> Cam.punch(Cam.look(v(25.9, 1.6, 568.9), v(24.3, 1.85, 571.9), 48F), t, CLINK, 5F), t -> List.of(ghost(t), rope("ignis", t, 0.7)));
        move(beat(98.6), "chorus2", Size.WIDE, v(17.6, 3.4, 592.6), v(15.0, 3.6, 594.6), v(13.4, 3.9, 604.0), v(13.4, 3.8, 604.0), 64F, 0, ShowCamera::all);
        player(HOLDDRINK - 4, "bass2", Size.MEDIUM, P.ZERO, 30, 6, 3.4, 3.0, 0.8, 1.2, 0.5, 48F);
        // "Hold my drink."
        add(beat(103.4), "holddrink", Size.MEDIUM, (c, k, t) -> live(25.6, y + 2.5, 567.8, new Vec3(24.6, y + 1.7, 572.2), 58F, k, t), t -> t < GOES + 4 ? List.of(ghost(t), rope("ignis", t, 0.7)) : List.of(rope("ignis", t, 0.7)));
        // GAG: behind the singer, somebody else has a microphone
        add(beat(107.35), "backup", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(20.8, 3.2, 598.6), v(21.6, 3.3, 598.9), v(22.5, 3.5, 603.2), Cam.ease(k), 44F), t -> List.of(ghostMid(t)));
        // the solo, on their knees
        player(beat(110.0), "solo", Size.MEDIUM, P.BLIND, -50, 10, 3.4, 2.8, 0.7, 0.5, 0.4, 48F);
        add(beat(112.6), "solo2", Size.CLOSE, (c, k, t) -> Cam.look(round(home(P.BLIND), lerp(k, 30, 10), 2.4, 1.2), aim(P.BLIND, t, 0.6), 46F), t -> List.of(on(P.BLIND, t)));
        // behind them all: somebody has found the breaker
        add(POWEROFF + 12, "breaker", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(25.6, 3.6, 602.6), v(26.0, 3.7, 602.9), v(29.6, 3.5, 605.0), Cam.ease(k), 50F), t -> List.of(new Mark("dweller", Show.dweller(t))));
    }

    // ================================================================== no power

    private static void blackout() {
        move(READY - 6, "dark", Size.WIDE, v(6.0, 3.8, 592.0), v(6.4, 3.8, 592.4), v(15.0, 3.4, 603.5), v(15.0, 3.4, 603.5), 54F, 0, t -> List.of(on(P.MELVIN, t)));
        // "Ready or not. Here I come.": somebody is still playing
        add(SCREECH - 5, "ready", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(2.9, 2.1, 574.6), v(2.0, 1.8, 568.6), 42F), 0.6 * Cam.ease(k)), t -> List.of(rope("obliterator", t, 0.6)));
        // the two who used to be frightening
        add(AGAIN - 9, "screech", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.look(v(24.3, 3.3, 601.0), v(28.8, 3.4, 604.9), 46F), t, SCREECH, 9F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // "...Not these two again."
        add(SAG - 4, "again", Size.CLOSE, (c, k, t) -> live(3.4, Y + 2.2, 576.6, at("helvar", t, 0.8), 40F, k, t), t -> List.of(rope("helvar", t, 0.75)));
        add(CLAPNOW - 8, "sag", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(25.6, 3.5, 602.4), v(28.7, 3.3, 604.8), 46F), 0.4 * Cam.ease(k)), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // "No power? No PROBLEM! Everybody... CLAP!"
        add(CLAPPING + 2, "clapnow", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(12.6, 2.9, 595.4), v(12.0, 3.1, 596.8), v(11.6, 3.3, 601.1), Cam.ease(k), 40F), t -> List.of(ghostMid(t)));
        // and they do: all of them; Mex's sticks
        move(CLAPPING + 34, "claps", Size.SKY, v(16.8, 4.6, 601.0), v(14.4, 5.0, 601.2), v(12.0, 1.5, 588.0), v(12.0, 1.5, 588.0), 62F, 0, t -> List.of());
        player(OFFER - 16, "sticks", Size.CLOSE, P.MEX, -26, -12, 2.9, 2.6, 1.4, 1.6, 0.7, 42F);
        // a hand held out to the two of them
        add(OFFER + 26, "offer", Size.WIDE, (c, k, t) -> Cam.dolly(v(11.2, 4.0, 600.6), v(11.8, 3.9, 600.5), v(19.4, 3.4, 603.8), Cam.ease(k), 56F), t -> List.of(on(P.MELVIN, t)));
        add(THROW + 10, "throw", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(26.0, 3.7, 602.0), v(29.7, 3.5, 605.0), 50F), 0.5 * Cam.ease(k)), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // bank by bank
        move(RESUME, "lights", Size.WIDE, v(12.6, 4.6, 586.0), v(12.8, 4.5, 586.6), v(13.5, 3.8, 603.0), v(13.5, 3.8, 603.0), 58F, 0, t -> List.of(on(P.MELVIN, t)));
    }

    // ================================================================== and the rest of it, bigger

    private static void second() {
        // one voice in one light
        player(beat(119.6), "quiet", Size.CLOSE, P.MELVIN, 18, -6, 3.0, 2.2, 1.7, 1.6, 0.9, 40F);
        add(beat(123.6), "quiet2", Size.WIDE, (c, k, t) -> Cam.look(round(home(P.MELVIN), lerp(k, 205, 160), 3.8, lerp(k, 2.6, 2.1)), aim(P.MELVIN, t, 0.6).add(0, -0.2, -2.6), 60F), t -> List.of(on(P.MELVIN, t)));
        player(beat(127.4), "quiet3", Size.CLOSE, P.ZERO, 26, 4, 2.8, 2.5, 1.2, 1.4, 0.7, 42F);
        // the two of them, trying out dancing
        add(beat(131.3), "friends", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(25.0, 3.4, 600.8), v(25.6, 3.5, 601.2), v(28.8, 3.5, 605.0), Cam.ease(k), 50F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        player(beat(134.41), "build", Size.CLOSE, P.MEX, 30, 10, 3.2, 2.5, 2.3, 1.7, 0.6, 44F);
        move(beat(137.0), "burst", Size.WIDE, v(13.5, 3.6, 591.6), v(13.5, 3.3, 594.0), v(13.6, 4.2, 604.0), v(13.6, 4.0, 604.0), 68F, beat(134.41), ShowCamera::all);
        player(beat(139.6), "blind3", Size.MEDIUM, P.BLIND, 34, -20, 3.4, 3.0, 0.4, 0.8, 0.4, 48F);
        move(beat(142.4), "pair2", Size.MEDIUM, v(8.6, 3.0, 597.4), v(10.8, 3.4, 597.6), v(11.0, 3.4, 603.0), v(11.2, 3.4, 603.0), 50F, 0, t -> List.of(on(P.ZERO, t), on(P.MELVIN, t)));
        // the floor from above: every one of them off it
        move(beat(145.2), "hop", Size.SKY, v(18.0, 9.0, 596.0), v(9.0, 8.4, 595.0), v(13.4, 0.8, 587.0), v(13.4, 0.8, 587.0), 62F, 0, t -> List.of());
        player(beat(148.0), "drums2", Size.MEDIUM, P.MEX, 40, 64, 3.4, 3.4, 2.4, 1.9, 0.5, 48F);
        // GAG: who is on the fire and the fog now
        add(beat(152.17), "pyro", Size.WIDE, (c, k, t) -> Cam.dolly(v(30.2, 4.8, 601.0), v(29.6, 4.6, 600.8), v(22.0, 3.3, 605.0), Cam.ease(k), 60F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        move(beat(155.0), "wide2", Size.WIDE, v(5.4, 6.2, 584.0), v(9.4, 4.8, 588.0), v(13.8, 3.4, 603.4), v(13.8, 3.6, 603.4), 60F, beat(152.17), ShowCamera::all);
        add(beat(158.0), "horns3", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(5.8, 2.6, 602.2), v(4.8, 2.8, 602.0), v(3.2, 3.5, 606.3), Cam.ease(k), 50F), t -> List.of(rope("trumpeter", t, 0.6), rope("trumpet2", t, 0.6)));
        player(TAP - 24, "melvin3", Size.CLOSE, P.MELVIN, -24, 0, 2.7, 2.4, 1.0, 1.5, 0.8, 42F);
        // him on his own on the floor, clapping along; a tap on the shoulder. "...For me?"
        add(DANCE4 - 2, "forme", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(12.2, 2.1, 580.6), v(12.3, 1.5, 585.2), 50F), 0.7 * Cam.ease(k)), t -> t < TAP - 2 ? List.of(ghostMid(t)) : List.of(ghostMid(t), rope("girl1", t, 0.6)));
        move(beat(170.2), "chorus3", Size.WIDE, v(20.4, 3.6, 590.4), v(17.0, 4.2, 592.6), v(13.4, 4.0, 604.0), v(13.4, 3.9, 604.0), 64F, beat(167.6), ShowCamera::all);
        add(beat(173.4), "dance", Size.MEDIUM, (c, k, t) -> Cam.look(round(v(12.4, 0, 585.2), lerp(k, -22, 24), 4.6, lerp(k, 1.4, 2.1)), v(12.5, 1.4, 585.2), 54F), t -> List.of(ghostMid(t)));
        add(beat(176.0), "dance2", Size.MEDIUM, (c, k, t) -> Cam.look(round(v(15.4, 0, 585.2), lerp(k, 26, -10), 5.0, lerp(k, 1.3, 1.9)), v(15.4, 1.6, 585.2), 54F), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t).add(0, -0.6, 0))));
        // "...Paid in full."
        add(beat(178.8), "paid", Size.CLOSE, (c, k, t) -> live(3.6, Y + 2.3, 577.0, at("helvar", t, 0.75), 40F, k, t), t -> List.of(rope("helvar", t, 0.75)));
        player(beat(181.0), "bass3", Size.MEDIUM, P.ZERO, -30, 14, 3.4, 3.0, 0.5, 1.0, 0.4, 50F);
        move(beat(183.6), "pair3", Size.MEDIUM, v(15.0, 2.7, 597.6), v(17.2, 3.2, 597.8), v(16.4, 3.4, 603.1), v(16.4, 3.4, 603.1), 50F, 0, t -> List.of(on(P.MELVIN, t), on(P.BLIND, t)));
        // the whole floor: him and her, Ignis and her, everyone
        move(beat(186.2), "floor", Size.WIDE, v(13.4, 5.6, 597.4), v(13.4, 4.4, 594.8), v(13.4, 1.0, 585.4), v(13.4, 1.2, 585.4), 62F, 0, t -> List.of(ghostMid(t)));
        player(LASTHIT, "drums3", Size.CLOSE, P.MEX, 0, 0, 3.3, 2.7, 2.2, 1.8, 0.7, 44F);
        // the last hit
        move(SMILE4 - 6, "lasthit", Size.WIDE, v(13.5, 3.4, 592.8), v(13.5, 3.9, 591.6), v(13.5, 4.2, 604.0), v(13.5, 4.2, 604.0), 66F, LASTHIT, ShowCamera::all);
        // "Hold still. Smile."
        add(FLASH4, "smile", Size.MEDIUM, (c, k, t) -> live(-4.4, Y + 1.9, 578.4, at("harbinger", t, 0.6), 42F, k, t), t -> List.of(rope("harbinger", t, 0.6)));
        // and the picture he takes
        add(END, "picture", Size.WIDE, (c, k, t) -> Cam.look(v(13.4, 3.9, 591.8), v(13.4, 3.7, 603.6), 58F), t -> List.of(on(P.MELVIN, t), ghost(t), rope("girl1", t, 0.6)));
    }
}
