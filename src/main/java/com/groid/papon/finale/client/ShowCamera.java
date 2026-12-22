package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import com.groid.papon.finale.Band;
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
        add(GREET1 - 10, "backs", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(v(10.5, 3.6, 593.0), Room.MIC.add(0.2, 0.9, 0.6), 22F), 0.5 * Cam.ease(k)), t -> List.of(one("roadie", t, 0.6)));
        // "Buenas noches! Please, do not get up!": nobody has
        add(GREET2 - 36, "greet", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(v(12.4, 2.1, 575.6).add((him(u).x - 12.5) * 0.6, 0, 0), mid(u).add(0, 0.2, 0), 50F), t, 1.2F, 0.7F), t -> List.of(ghostMid(t)));
        // the arm wrestle, him between the two of them
        add(GREET3 - 30, "wrestlers", Size.MEDIUM, (c, k, t) -> live(4.4, 3.5 + Y, 577.6, v(4.5, 1.5, 572.4), 50F, k, t), t -> t < GREET2 - 4 ? List.of(one("helvar", t, 0.6), one("enforcer", t, 0.6)) : List.of(ghostMid(t), one("helvar", t, 0.6), one("enforcer", t, 0.6)));
        // "And YOU!": over one very small kobold
        add(MICCALL - 6, "kobold", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(10.5, 1.1, 577.0), v(9.5, 1.35, 572.6), 48F), 0.5 * Cam.ease(k)), t -> t < GREET3 - 18 ? List.of(one("fan", t, 0.6)) : List.of(ghostMid(t), one("fan", t, 0.6)));
        // "¡Jefe! They want you at the microphone!"
        add(HAPPY, "mic", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(12.6, 3.3, 597.2), v(13.6, 3.3, 603.0), 34F), 0.4 * Cam.ease(k)), t -> List.of(one("trumpeter", t, 0.6)));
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
        add(DIM + 2, "once", Size.CLOSE, (c, k, t) -> live(15.4, 3.4 + Y, 599.9, him(t).add(0, -0.2, 0), 36F, k, t), t -> List.of(ghost(t)));
        // the house goes down, breaker by breaker
        add(ANN_MEX - 6, "dim", Size.WIDE, (c, k, t) -> Cam.dolly(v(13.5, 7.4, 581.0), v(13.5, 6.8, 583.0), v(14.0, 3.0, 603.0), Cam.ease(k), 58F), t -> List.of(ghostMid(t)));
        // on the drums: him, then up out of the floor
        add(IN_MEX - 12, "ann_mex", Size.MEDIUM, (c, k, t) -> live(24.6, 3.3 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_ZERO - 5, "in_mex", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(10.6, 3.7, 601.6), v(12.0, 4.5, 602.2), v(13.5, 4.3, 606.4), Cam.ease(k), 46F), t, IN_MEX, 6F), t -> t < IN_MEX ? List.of() : List.of(on(P.MEX, t)));
        // on the bass: him, and down out of the roof
        add(IN_ZERO - 12, "ann_zero", Size.MEDIUM, (c, k, t) -> live(28.0, 3.0 + Y, 597.6, mid(t).add(0, 0.2, 0), 40F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_BLIND - 5, "in_zero", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(6.4, 2.8, 598.4), v(7.6, 2.9, 598.8), v(8.4, 3.3, 603.4), Cam.ease(k), 44F), t, IN_ZERO, 7F), t -> t < IN_ZERO + 2 ? List.of() : List.of(on(P.ZERO, t)));
        // on lead guitar: him, and in on their knees
        add(IN_BLIND - 25, "ann_blind", Size.MEDIUM, (c, k, t) -> live(24.0, 2.7 + Y, 597.6, mid(t).add(0, 0.2, 0), 42F, k, t), t -> List.of(ghostMid(t)));
        add(ANN_MELVIN - 5, "in_blind", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(17.0, 2.7, 598.8), v(18.6, 3.0, 599.2), aim(P.BLIND, t, 0.4), Cam.ease(k), 50F), t -> t < IN_BLIND ? List.of() : List.of(on(P.BLIND, t)));
        // and on the microphone
        add(IN_MELVIN - 12, "ann_melvin", Size.CLOSE, (c, k, t) -> live(24.8, 3.6 + Y, 598.8, him(t).add(0, -0.25, 0), 38F, k, t), t -> List.of(ghost(t)));
        add(ANN_GO - 6, "in_melvin", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.dolly(v(14.6, 2.6, 597.4), v(13.9, 3.2, 598.6), aim(P.MELVIN, t, 0.5), Cam.ease(k), 40F), t, IN_MELVIN, 5F), t -> t < IN_MELVIN ? List.of() : List.of(on(P.MELVIN, t)));
        // "The ones who beat EVERYTHING! Make some NOISE!": all four, over the crowd's heads
        move(CLICKS - 5, "noise", Size.WIDE, v(7.0, 4.0, 588.5), v(10.0, 4.6, 590.5), v(15.5, 3.4, 603.5), v(16.0, 3.4, 603.5), 58F, 0, t -> { List<Mark> l = new ArrayList<>(all(t)); l.add(ghostMid(t)); return l; });
        // one, two, three, four
        player(SONG, "clicks", Size.MEDIUM, P.MEX, 38, 26, 3.0, 2.7, 2.6, 2.4, 0.9, 42F);
    }

    // ================================================================== the song, to the bar

    private static void first() {
        // the riff alone: the strings, then who is playing them
        add(beat(2.7), "strings", Size.INSERT, (c, k, t) -> Cam.look(home(P.BLIND).add(lerp(k, -0.5, 0.5), 1.0, -1.5), Band.strings(P.BLIND, t), 40F), t -> List.of(new Mark("band:BLIND", Band.strings(P.BLIND, t))));
        player(beat(5.41), "riff", Size.CLOSE, P.BLIND, -40, -14, 2.7, 2.3, 0.35, 0.7, 0.45, 46F);
        // everyone in
        move(beat(8.0), "hit", Size.WIDE, v(13.7, 3.7, 593.6), v(13.7, 3.2, 596.6), v(13.8, 4.2, 604.0), v(13.8, 3.8, 604.0), 68F, beat(5.41), ShowCamera::all);
        // over his shoulder and his cymbals: what he sees
        add(beat(10.77), "stabs", Size.WIDE, (c, k, t) -> Cam.look(v(lerp(k, 15.6, 14.6), 5.9, 609.7), v(13.2, lerp(k, 3.4, 3.7), 602.0), 66F), t -> List.of(on(P.MEX, t)));
        // the whole hall: over their heads and in
        move(beat(13.4), "full", Size.WIDE, v(22.0, 7.4, 579.0), v(18.0, 5.6, 585.0), v(12.6, 2.8, 602.0), v(13.4, 3.2, 603.0), 62F, 0, ShowCamera::all);
        add(beat(16.0), "horns1", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(5.6, 3.0, 601.6), v(3.8, 3.4, 602.2), v(3.1, 3.4, 606.3), Cam.ease(k), 40F), t -> List.of(one("trumpeter", t, 0.6), one("trumpet2", t, 0.6)));
        player(beat(18.6), "spin", Size.MEDIUM, P.ZERO, 34, -20, 4.4, 4.0, 0.5, 1.1, 0.4, 48F);
        // round behind the singer: the hall they are about to sing to
        add(beat(21.2), "tomic", Size.WIDE, (c, k, t) -> Cam.look(round(home(P.MELVIN), lerp(k, 118, 138), 3.0, lerp(k, 2.0, 2.5)), aim(P.MELVIN, t, 0.6).add(-0.6, -0.1, -2.0), 64F), t -> List.of(on(P.MELVIN, t)));
        // verse one
        player(beat(26.0), "verse1", Size.CLOSE, P.MELVIN, 24, 6, 2.9, 2.3, 1.45, 1.6, 0.9, 38F);
        // GAG: it is decided. "...Noted."
        add(beat(31.4), "wrestle", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.push(Cam.look(v(5.0, 3.4, 578.6), v(4.5, 1.5, 574.0), 52F), 0.5 * Cam.ease(k)), t, SLAM, 6F), t -> List.of(one("helvar", t, 0.6)));
        player(beat(34.0), "bass1", Size.CLOSE, P.ZERO, -36, -14, 2.8, 2.5, 1.0, 1.3, 0.6, 42F);
        // the front rows, off the lip of the stage
        move(CHICKEN - 14, "rows", Size.SKY, v(16.4, 4.4, 600.7), v(12.4, 4.0, 600.7), v(13.6, 1.6, 592.0), v(10.6, 1.5, 592.0), 60F, 0, t -> List.of());
        // GAG: the roast chicken leaves the buffet
        add(CHICKEN + 66, "chicken", Size.SKY, (c, k, t) -> Cam.settle(u -> Cam.look(v(-3.2, 1.6, 591.6), u < CHICKEN + 6 ? v(-7.4, 1.5, 590.9) : who("chicken", Math.min(u, CHICKEN + 60), 0.5), 52F), t, 1.6F, 0.8F), t -> t < CHICKEN + 40 ? List.of(one("chicken", t, 0.5)) : List.of());
        // the two guitars
        move(beat(44.0), "pair", Size.MEDIUM, v(18.6, 3.2, 597.6), v(16.6, 3.4, 598.0), v(16.6, 3.3, 603.2), v(16.2, 3.4, 603.2), 48F, 0, t -> List.of(on(P.BLIND, t), on(P.MELVIN, t)));
        player(beat(46.4), "drums1", Size.MEDIUM, P.MEX, 44, 26, 2.9, 2.6, 2.7, 2.4, 0.8, 44F);
        move(KNOCK - 24, "chorus1", Size.WIDE, v(8.4, 3.5, 591.6), v(11.0, 3.8, 593.0), v(13.8, 3.8, 603.6), v(13.8, 3.8, 603.6), 62F, beat(48.12), ShowCamera::all);
        // GAG: they all knock on wood; so does he
        add(beat(53.2), "knock", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(23.6, 2.3, 567.9), v(22.2, 1.45, 571.8), 52F), 0.4 * Cam.ease(k)), t -> List.of(ghostMid(t)));
        player(LIMBO - 10, "fill", Size.MEDIUM, P.MEX, -44, -30, 2.7, 2.4, 2.6, 2.4, 0.7, 42F);
        // GAG: how low can he go
        add(beat(58.4), "limbo", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(24.6, 1.8, 599.4), v(24.4, 2.3, 599.4), v(24.0, 1.4, 593.0), Cam.ease(k), 56F), t -> t > LIMBO + 14 && t < LIMBO + 60 ? List.of() : List.of(ghostMid(t)));
        add(HOLA - 10, "horns2", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(1.4, 2.7, 602.2), v(2.6, 2.7, 602.0), v(3.2, 3.5, 606.3), Cam.ease(k), 50F), t -> List.of(one("trumpeter", t, 0.6)));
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
        // GAG: behind the singer, somebody else has a microphone
        add(beat(107.35), "backup", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(20.8, 3.2, 598.6), v(21.6, 3.3, 598.9), v(22.5, 3.5, 603.2), Cam.ease(k), 44F), t -> List.of(ghostMid(t)));
        // the solo, on their knees
        player(beat(110.0), "solo", Size.MEDIUM, P.BLIND, -56, -10, 3.7, 3.3, 0.7, 0.5, 0.4, 48F);
        add(beat(112.6), "solo2", Size.CLOSE, (c, k, t) -> Cam.look(round(stand(P.BLIND, t), lerp(k, 44, 24), 2.7, 1.9), aim(P.BLIND, t, 0.5), 42F), t -> List.of(on(P.BLIND, t)));
        // behind them all: somebody has found the breaker
        add(POWEROFF + 8, "breaker", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(24.4, 3.6, 602.0), v(24.9, 3.7, 602.3), v(29.4, 3.4, 605.0), Cam.ease(k), 50F), t -> List.of(new Mark("dweller", Show.dweller(t))));
    }

    // ================================================================== no power

    private static void blackout() {
        move(READY - 6, "dark", Size.WIDE, v(6.0, 3.8, 592.0), v(6.4, 3.8, 592.4), v(15.0, 3.4, 603.5), v(15.0, 3.4, 603.5), 54F, 0, t -> List.of(on(P.MELVIN, t)));
        // "Ready or not. Here I come.": somebody is still playing
        add(SCREECH - 5, "ready", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(3.7, 2.2, 572.7), v(2.0, 1.8, 568.6), 54F), 0.4 * Cam.ease(k)), t -> List.of(one("obliterator", t, 0.6)));
        // the two who used to be frightening
        add(AGAIN - 9, "screech", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.look(v(24.3, 3.3, 601.0), v(28.8, 3.4, 604.9), 46F), t, SCREECH, 9F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // "...Not these two again."
        add(SAG - 4, "again", Size.CLOSE, (c, k, t) -> live(3.6, Y + 2.6, 576.8, who("helvar", t, 0.85), 33F, k, t), t -> List.of(one("helvar", t, 0.75)));
        add(CLAPNOW - 8, "sag", Size.CLOSE, (c, k, t) -> Cam.push(Cam.look(v(25.6, 3.5, 602.4), v(28.7, 3.3, 604.8), 46F), 0.4 * Cam.ease(k)), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // "No power? No PROBLEM! Everybody... CLAP!"
        add(CLAPPING + 2, "clapnow", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(8.6, 2.9, 595.2), v(7.9, 3.1, 596.4), v(7.4, 3.3, 601.1), Cam.ease(k), 40F), t -> List.of(ghostMid(t)));
        // and they do: all of them; Mex's sticks
        move(CLAPPING + 34, "claps", Size.SKY, v(16.8, 4.6, 601.0), v(14.4, 5.0, 601.2), v(12.0, 1.5, 588.0), v(12.0, 1.5, 588.0), 62F, 0, t -> List.of());
        player(OFFER - 16, "sticks", Size.MEDIUM, P.MEX, -40, -24, 2.9, 2.6, 2.6, 2.4, 0.8, 42F);
        // a hand held out to the two of them
        add(OFFER + 26, "offer", Size.WIDE, (c, k, t) -> Cam.dolly(v(10.4, 4.3, 601.2), v(11.0, 4.2, 601.1), v(19.4, 3.3, 603.7), Cam.ease(k), 58F), t -> List.of(on(P.MELVIN, t)));
        add(THROW + 10, "throw", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(25.0, 3.7, 601.6), v(29.6, 3.4, 605.0), 50F), 0.5 * Cam.ease(k)), t -> List.of(new Mark("dweller", Show.dweller(t))));
        // bank by bank
        move(RESUME, "lights", Size.WIDE, v(12.6, 4.6, 586.0), v(12.8, 4.5, 586.6), v(13.5, 3.8, 603.0), v(13.5, 3.8, 603.0), 58F, 0, t -> List.of(on(P.MELVIN, t)));
    }

    // ================================================================== and the rest of it, bigger

    private static void second() {
        // one voice in one light
        player(beat(119.6), "quiet", Size.CLOSE, P.MELVIN, 18, -6, 3.0, 2.2, 1.7, 1.6, 0.9, 40F);
        add(beat(123.6), "quiet2", Size.WIDE, (c, k, t) -> Cam.look(round(home(P.MELVIN), lerp(k, -136, -116), 3.1, lerp(k, 2.6, 2.1)), aim(P.MELVIN, t, 0.6).add(0.6, -0.1, -2.0), 64F), t -> List.of(on(P.MELVIN, t)));
        player(beat(127.4), "quiet3", Size.CLOSE, P.ZERO, 26, 4, 2.8, 2.5, 1.2, 1.4, 0.7, 42F);
        // the two of them, trying out dancing
        add(beat(131.3), "friends", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(25.0, 3.4, 600.8), v(25.6, 3.5, 601.2), v(28.8, 3.5, 605.0), Cam.ease(k), 50F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        player(beat(134.41), "build", Size.MEDIUM, P.MEX, 40, 24, 3.2, 2.5, 2.8, 2.3, 0.7, 44F);
        move(beat(137.0), "burst", Size.WIDE, v(13.5, 3.6, 592.6), v(13.5, 3.3, 595.8), v(13.6, 4.4, 604.0), v(13.6, 4.0, 604.0), 70F, beat(134.41), ShowCamera::all);
        player(beat(139.6), "blind3", Size.MEDIUM, P.BLIND, 34, -20, 4.0, 3.6, 0.4, 0.8, 0.4, 48F);
        move(beat(142.4), "pair2", Size.MEDIUM, v(8.6, 3.0, 597.4), v(10.8, 3.4, 597.6), v(11.0, 3.4, 603.0), v(11.2, 3.4, 603.0), 50F, 0, t -> List.of(on(P.ZERO, t), on(P.MELVIN, t)));
        // the floor from above: every one of them off it
        move(beat(145.2), "hop", Size.SKY, v(17.0, 5.4, 599.0), v(10.4, 5.0, 599.0), v(13.4, 1.2, 588.0), v(13.4, 1.2, 588.0), 62F, 0, t -> List.of());
        add(beat(148.0), "drums2", Size.WIDE, (c, k, t) -> Cam.look(v(lerp(k, 11.4, 12.6), 5.9, 609.7), v(13.8, lerp(k, 3.8, 3.5), 602.0), 66F), t -> List.of(on(P.MEX, t)));
        // GAG: who is on the fire and the fog now
        add(beat(152.17), "pyro", Size.WIDE, (c, k, t) -> Cam.dolly(v(22.4, 4.2, 607.4), v(23.0, 4.1, 607.0), v(27.6, 3.5, 602.8), Cam.ease(k), 60F), t -> List.of(new Mark("dweller", Show.dweller(t))));
        move(beat(155.0), "wide2", Size.WIDE, v(5.4, 6.2, 584.0), v(9.4, 4.8, 588.0), v(13.8, 3.4, 603.4), v(13.8, 3.6, 603.4), 60F, beat(152.17), ShowCamera::all);
        add(beat(158.0), "horns3", Size.MEDIUM, (c, k, t) -> Cam.dolly(v(5.8, 2.6, 602.2), v(4.8, 2.8, 602.0), v(3.2, 3.5, 606.3), Cam.ease(k), 40F), t -> List.of(one("trumpeter", t, 0.6), one("trumpet2", t, 0.6)));
        player(TAP - 24, "melvin3", Size.CLOSE, P.MELVIN, -24, 0, 2.7, 2.4, 1.0, 1.5, 0.8, 42F);
        // him on his own on the floor, clapping along; a tap on the shoulder. "...For me?"
        add(DANCE4 - 2, "forme", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(v(14.2, 1.9, 582.9), v(12.1, 1.35, 585.2), 60F), 0.35 * Cam.ease(k)), t -> t < TAP - 2 ? List.of(ghostMid(t)) : List.of(ghostMid(t), one("girl1", t, 0.6)));
        move(beat(170.2), "chorus3", Size.WIDE, v(20.4, 3.6, 590.4), v(17.0, 4.2, 592.6), v(13.4, 4.0, 604.0), v(13.4, 3.9, 604.0), 64F, beat(167.6), ShowCamera::all);
        add(beat(173.4), "dance", Size.MEDIUM, (c, k, t) -> Cam.look(round(v(12.4, 0, 585.2), lerp(k, 28, 66), 3.8, lerp(k, 1.7, 2.3)), v(12.0, 1.3, 585.2), 54F), t -> List.of(ghostMid(t)));
        add(beat(176.0), "dance2", Size.MEDIUM, (c, k, t) -> Cam.look(round(v(17.3, 0, 585.6), lerp(k, 46, -40), 3.9, lerp(k, 2.4, 1.7)), v(17.3, 1.6, 585.6), 62F), t -> List.of(new Mark("rope:ignis", Show.ignisHead(t).add(0, -0.6, 0))));
        // "...Paid in full."
        add(beat(178.8), "paid", Size.CLOSE, (c, k, t) -> live(3.8, Y + 2.7, 577.2, who("helvar", t, 0.78).add(0.6, 0, 0), 36F, k, t), t -> List.of(one("helvar", t, 0.75)));
        player(beat(181.0), "bass3", Size.MEDIUM, P.ZERO, -20, 14, 3.5, 3.3, 0.6, 1.0, 0.4, 56F);
        move(beat(183.6), "pair3", Size.MEDIUM, v(15.0, 2.7, 597.6), v(17.2, 3.2, 597.8), v(16.4, 3.4, 603.1), v(16.4, 3.4, 603.1), 50F, 0, t -> List.of(on(P.MELVIN, t), on(P.BLIND, t)));
        // the whole floor: him and her, Ignis and her, everyone
        move(beat(186.2), "floor", Size.WIDE, v(13.4, 5.6, 597.4), v(13.4, 4.4, 594.8), v(13.4, 1.0, 585.4), v(13.4, 1.2, 585.4), 62F, 0, t -> List.of(ghostMid(t)));
        player(LASTHIT, "drums3", Size.MEDIUM, P.MEX, -34, -14, 3.0, 2.5, 2.8, 2.3, 0.8, 44F);
        // the last hit
        move(SMILE4 - 6, "lasthit", Size.WIDE, v(13.5, 3.4, 592.8), v(13.5, 3.9, 591.6), v(13.5, 4.2, 604.0), v(13.5, 4.2, 604.0), 66F, LASTHIT, ShowCamera::all);
        // "Hold still. Smile."
        add(FLASH4, "smile", Size.MEDIUM, (c, k, t) -> live(-4.0, Y + 2.4, 579.6, who("harbinger", t, 0.55), 44F, k, t), t -> List.of(one("harbinger", t, 0.6)));
        // and the picture he takes
        add(END, "picture", Size.WIDE, (c, k, t) -> Cam.look(v(13.4, 3.9, 591.8), v(13.4, 3.7, 603.6), 58F), t -> List.of(on(P.MELVIN, t), ghost(t), one("girl1", t, 0.6)));
    }
}
