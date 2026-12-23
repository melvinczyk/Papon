package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Frame;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.Road;
import com.groid.papon.finale.Room;
import com.groid.papon.finale.Rope;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I's camera: every shot as a pure function of scene time, aimed from the blocking ({@link OfrendaBlocking}), never from an entity.
 * Each take also says what it must show ({@link Mark}s: in frame, not blocked) and how big ({@link Size}): the offline simulator
 * (src/test: OfrendaSimTest) samples every take at every half tick and fails the build on a camera inside something, a subject out of
 * frame or hidden, a jump cut, a line over a cut, a gap in the coverage. The client films the same takes (client/OfrendaScript).
 */
public final class OfrendaCamera {
    private OfrendaCamera() {}

    /** How much of the frame the take's first mark is meant to fill (the simulator checks the projected height of its body). */
    public enum Size { WIDE, FULL, MEDIUM, CLOSE, EXTREME, INSERT, SKY }

    /** Something a take must show: who it is (the simulator knows their bodies: ghost, van, ticket, altar, photo, mourner:NAME) and where. */
    public record Mark(String who, Vec3 at) {}

    /** A shot: when, its name, its framing, the camera, what it must show at a time, and whose bodies the camera may see through. */
    public record Take(int from, int to, String name, Size size, Storyboard.ShotFn fn, Function<Float, List<Mark>> marks, Set<String> seeThrough) {
        public Shot at(float time) {
            float k = Mth.clamp((time - from) / Math.max(1F, to - from), 0F, 1F);
            return fn.at(null, k, time);
        }
    }

    static Mark ghost(float t) { return new Mark("ghost", OfrendaBlocking.face(t)); }

    static Mark ghostMid(float t) { return new Mark("ghost", OfrendaBlocking.middle(t)); }

    private static Mark mourner(Mourner m, float t) { return new Mark("mourner:" + m.name(), OfrendaBlocking.chest(m, t)); }

    private static Vec3 chest(Mourner m, float t) { return OfrendaBlocking.chest(m, t); }

    /** A mourner by its face (its eyes), where a shot is about the face. */
    private static Mark face(Mourner m, float t) { return new Mark("mourner:" + m.name(), OfrendaBlocking.eyes(m, t)); }

    private static final Vec3 ALTAR_MID = FinaleSet.ALTAR.add(0, 1.1, 0.6);

    private static Mark altar() { return new Mark("altar", ALTAR_MID); }

    private static Mark photo() { return new Mark("photo", FinaleSet.PHOTO.add(0, 0.5, 0)); }

    private static Mark held(float t) { return new Mark("ghostTicket", OfrendaBlocking.ghostTicket(t).at()); }

    private static Mark ticket(float t) { return new Mark("ticket", OfrendaBlocking.ticket(t).at()); }

    private static Mark van(float t) { return new Mark("van", OfrendaBlocking.van(t).local(0, 1.05, 0)); }

    private static float ramp(float t, float a, float b) { return Cam.ramp(t, a, b); }

    private static final Vec3 PHOTO_MID = FinaleSet.PHOTO.add(0, 0.5, 0);

    /** A place by him as he is at {@code at}: f in front, r to his right, u over his mark (a camera that keeps to his eyeline). */
    private static Vec3 by(float at, double f, double r, double u) {
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(at);
        Vec3 p = g.local(f, r, 0);
        return new Vec3(p.x, 64 + u, p.z);
    }

    /**
     * (2026-12-22, Acts I-III shot again with the engine's 1.6 tools) A camera placed round his face as it is at {@code at}: {@code dist}
     * away, {@code deg} from straight ahead of him (+ to his left), {@code up} over his eyes; aimed {@code aimUp} over them and
     * {@code aside} to the frame's right, following him as he moves with an operator's weight (Cam.settle). tools/finale_try.py's "r".
     */
    private static Shot on(float at, float t, double dist, double deg, double up, double aimUp, double aside, float fov) {
        double a = Math.toRadians(OfrendaBlocking.ghost(at).yaw() - deg);
        Vec3 d = new Vec3(-Math.sin(a), 0, Math.cos(a)), eye = OfrendaBlocking.face(at).add(d.scale(dist)).add(0, up, 0), off = new Vec3(d.z * aside, aimUp, -d.x * aside);
        return Cam.settle(u -> Cam.look(eye, OfrendaBlocking.face(u).add(off), fov), t, 1.6F, 0.6F);
    }

    /** The same fixed to the van (its yaw, its pitch), round where his face is in it at {@code at}: the car carries the camera, he moves in the frame. "v". */
    private static Shot cabin(float at, float t, double dist, double deg, double up, double aimUp, double aside, float fov) {
        OfrendaBlocking.Van a = vn(at), v = vn(t);
        Vec3 o = OfrendaBlocking.face(at).subtract(a.at()), f = axis(a, 0), l = axis(a, 1), h = axis(a, 2);
        Vec3 seat = v.at().add(axis(v, 0).scale(o.dot(f))).add(axis(v, 1).scale(o.dot(l))).add(axis(v, 2).scale(o.dot(h)));
        f = axis(v, 0);
        l = axis(v, 1);
        h = axis(v, 2);
        double r = Math.toRadians(deg);
        Vec3 d = f.scale(Math.cos(r)).add(l.scale(Math.sin(r))), side = new Vec3(d.z, 0, -d.x);
        // half with him, half with the seat: he bobs in the frame instead of the world bobbing round him
        Vec3 aim = seat.lerp(OfrendaBlocking.face(t), 0.5).add(h.scale(aimUp)).add(side.scale(aside));
        return Cam.look(seat.add(d.scale(dist)).add(h.scale(up)), aim, fov);
    }

    /** Fixed to the van where it stands but level with the ground (on the hill), round his face: ahead is where he faces. */
    private static Shot onVan(float at, float t, double dist, double deg, double up, double aimUp, double aside, float fov) {
        double a = Math.toRadians(OfrendaBlocking.ghost(at).yaw() - deg);
        Vec3 d = new Vec3(-Math.sin(a), 0, Math.cos(a)), move = vn(t).at().subtract(vn(at).at()), base = OfrendaBlocking.face(at).add(move);
        return Cam.look(base.add(d.scale(dist)).add(0, up, 0), base.lerp(OfrendaBlocking.face(t), 0.5).add(d.z * aside, aimUp, -d.x * aside), fov);
    }

    /** The van's own forward (0), left (1) and up (2). */
    private static Vec3 axis(OfrendaBlocking.Van v, int i) {
        double y = Math.toRadians(v.yaw()), p = Math.toRadians(v.pitch());
        Vec3 f = new Vec3(-Math.sin(y), 0, Math.cos(y));
        return i == 1 ? new Vec3(Math.cos(y), 0, Math.sin(y)) : i == 0 ? f.scale(Math.cos(p)).add(0, Math.sin(p), 0) : f.scale(-Math.sin(p)).add(0, Math.cos(p), 0);
    }

    /** A place by the van, along the world's axes. */
    private static Vec3 off(float t, double x, double y, double z) { return vn(t).at().add(x, y, z); }

    /**
     * Every shot a little wider than it was composed (2026-12-22, the user, having seen it in the game: "a lot is cut off from the black lines, like the final photo and other things"):
     * the shots were composed on the whole picture, and the black bars take an eleventh of it above and as much below. This much of it is given back.
     */
    public static final double ROOM_FOR_BARS = 1.2;

    private static Take roomy(Take k) { return new Take(k.from(), k.to(), k.name(), k.size(), (c, u, t) -> lens(k.fn().at(c, u, t), ROOM_FOR_BARS), k.marks(), k.seeThrough()); }

    /** The shot as it was composed: about what is left of it between the bars (the simulator's rules on size and place are for that). */
    public static Shot composed(Shot s) { return lens(s, 1 / ROOM_FOR_BARS); }

    private static Shot lens(Shot s, double by) {
        return new Shot(s.eye(), s.lookAt(), (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(s.fov() / 2)) * by)), s.roll(), s.cut(), s.free(), s.exact());
    }

    public static List<Take> takes() {
        List<Take> l = new ArrayList<>();
        // (2026-12-19, the revamp: the user found the cinematics "stiff, bland": every shot here is composed by intent (Frame: who, how
        // big, from which side, how low, where on screen), every camera breathes (drift) and every move eases (between, follow), and
        // the heads in them turn to what matters (finale/Acting))
        // ---- his photo, filling the frame, the camera breathing on it; a wink (TING); then it eases back and drifts round and up
        // until the whole ofrenda is in it, the lot opening out behind
        l.add(new Take(0, PORTRAIT_END, "portrait", Size.INSERT, (c, k, t) -> {
            Shot near = Cam.look(new Vec3(4.56, 65.66, 8.42 - 0.16 * ramp(t, OPEN, PULL)), PHOTO_MID, 46F);
            Shot far = Cam.look(new Vec3(3.4, 66.7, 12.2), new Vec3(4.6, 65.3, 7.6), 54F);
            return Cam.drift(Cam.between(near, far, Cam.k(t, PULL, PORTRAIT_END)), 0.012F + 0.03F * ramp(t, PULL, PORTRAIT_END), t);
        }, t -> List.of(photo()), Set.of()));
        // ---- the lot at night: wide and low over the marigolds, craning down and round as the bearers walk in from the dark
        l.add(new Take(PORTRAIT_END, PLATE_PLACE - 10, "mourners", Size.WIDE, (c, k, t) -> Cam.drift(Cam.arc(Cam.look(new Vec3(6.9, 67.2, 17.0), new Vec3(4.5, 65.2, 8.8), 54F), Cam.look(new Vec3(7.4, 64.95, 14.4), new Vec3(4.4, 65.3, 8.6), 50F), new Vec3(4.5, 65, 8.6), k), 0.015F, t),
                t -> List.of(mourner(Mourner.BIG, t)), Set.of()));
        // ---- the offerings laid down: low, the plate's bearer on the right third, the marigold coming into the left of frame
        l.add(new Take(PLATE_PLACE - 10, SNACK + 9, "offerings", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(1.4, 65.05, 7.35), new Vec3(1.7, 65.0, 7.45), new Vec3(4.3, 64.8, 9.1), Cam.ease(k), 46F), 0.015F, t),
                t -> List.of(face(Mourner.FLOWER, t), mourner(Mourner.PLATE, t)), Set.of()));
        // ---- the small one's HONK, the plate's one stuffing its face beside it: a two-shot from their level, the lens punching in on
        // the honk
        l.add(new Take(SNACK + 9, SNACK + SNACK_T + 1, "honk", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(Cam.dolly(new Vec3(4.35, 65.05, 12.2), new Vec3(4.4, 65.0, 11.9), new Vec3(5.3, 64.8, 9.6), Cam.ease(k), 46F), t, HONK + 16, 6F), 0.015F, t),
                t -> List.of(face(Mourner.SMALL, t), face(Mourner.PLATE, t)), Set.of()));
        // ---- over the five's heads, down the road: the candles coming out of the dark, the camera following them in, a little late
        l.add(new Take(SNACK + SNACK_T + 1, W_FLOWER - 6, "procession", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(6.7, 65.15, 10.7).lerp(new Vec3(6.4, 65.0, 10.9), Cam.ease(Cam.k(u, SNACK + SNACK_T, W_FLOWER))), chest(Mourner.CANDLE4, u).lerp(chest(Mourner.CANDLE1, u), 0.5).add(0, 0.05, 0), 50F), t, 1.4F, 0.6F), 0.02F, t),
                t -> List.of(mourner(Mourner.CANDLE1, t)), Set.of()));
        // ---- the one-upping: the marigold's throws itself across the altar's step (low, tilted with it)...
        l.add(new Take(W_FLOWER - 6, W_BIG - 4, "drape", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dutch(Cam.dolly(new Vec3(1.75, 64.8, 7.5), new Vec3(1.95, 64.75, 7.6), new Vec3(3.8, 64.45, 8.95), Cam.ease(k), 50F), -4F), 0.015F, t),
                t -> List.of(mourner(Mourner.FLOWER, t)), Set.of()));
        // ...the big one howls on its knees, the small one windmills: from down low, looking up at the big one's despair
        l.add(new Take(W_BIG - 4, W_BACK - 4, "outdo", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(5.5, 64.95, 8.2), new Vec3(5.6, 64.9, 8.4),
                chest(Mourner.BIG, t).lerp(chest(Mourner.SMALL, t), 0.4).add(0, 0.25, 0), Cam.ease(k), 55F), 0.012F, t),
                t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- all twelve howling at the sky (the middle one leads the frame: the big one has had its shot): high, the camera arcing round them, shaking with it; one after another they stop dead
        l.add(new Take(W_BACK - 4, TRACK, "crescendo", Size.WIDE, (c, k, t) -> Cam.shake(Cam.drift(Cam.arc(Cam.look(new Vec3(6.2, 67.2, 8.7), new Vec3(4.7, 64.7, 11.4), 62F), Cam.look(new Vec3(4.3, 67.3, 8.6), new Vec3(4.6, 64.6, 11.8), 68F), new Vec3(4.6, 64.6, 11.8), k), 0.02F, t), t, CRESCENDO, 0.6F, 16F),
                t -> List.of(mourner(Mourner.CANDLE1, t), mourner(Mourner.CANDLE2, t), mourner(Mourner.CANDLE3, t)), Set.of()));
        // ---- a ticket drifts down out of the night, like a leaf: from behind the candles, the camera catching it up a beat late
        l.add(new Take(TRACK, INSERT, "leaf", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(5.2, 65.9, 13.4),
                OfrendaBlocking.ticket(u).at().lerp(FinaleSet.PHOTO.add(0, 0.4, 0), ramp(u, TICKET_LAND - 30, TICKET_LAND) * 0.5),
                Mth.lerp(ramp(u, TRACK, TICKET_LAND), 48F, 38F)), t, 0F, 5F), 0.03F, t), t -> List.of(ticket(t)), Set.of()));
        // ---- insert: FINALE. The candles flare blue; the camera eases up off the ticket to his photo: the shut eye opens; he glances
        // one way, the other, and winks
        l.add(new Take(INSERT, LEAN_IN, "insert", Size.INSERT, (c, k, t) -> {
            Vec3 low = FinaleSet.TICKET.add(0, 0.85, 0.72).lerp(FinaleSet.TICKET.add(0, 0.72, 0.6), Cam.ease(Cam.k(t, INSERT, GLOW)));
            Shot a = Cam.look(low, FinaleSet.TICKET.add(0, 0.02, -0.05), 38F);
            Shot b = Cam.look(new Vec3(4.56, 65.68, 8.42 - 0.16 * ramp(t, EYE_OPEN, LEAN_IN)), PHOTO_MID, 46F);
            return Cam.drift(Cam.between(a, b, Cam.k(t, GLOW + 1, GLOW + 15)), 0.01F, t);
        }, t -> List.of(t < GLOW + 7 ? ticket(t) : photo()), Set.of()));
        // ---- what the photo sees: all of them crowding in on it, closer, closer; the frame starts to rattle
        l.add(new Take(LEAN_IN, RISE, "lean", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.45, 65.95, 7.67), new Vec3(4.45, 65.9, 7.92),
                new Vec3(4.45, 64.95, 10.0), 0.4F + 0.6F * Cam.ease(k), 66F), 0.02F + 0.05F * ramp(t, RATTLE, RATTLE + 6), t),
                t -> List.of(face(Mourner.CANDLE1, t), face(Mourner.BIG, t), face(Mourner.FLOWER, t)), Set.of()));
        // ---- his head comes out of the photo, his arms... and he sticks at the hips: low and from the side, pushing in
        l.add(new Take(RISE, STUCK_LINE - 3, "rise", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(1.9, 66.35, 9.7), new Vec3(2.4, 66.4, 9.55), new Vec3(4.4, 66.05, 7.6), Cam.ease(k), 46F), 0.015F, t), t -> List.of(photo()), Set.of("ghost")));
        // ---- "One moment, please!": a close-up from a little below, him on the left third looking into the room he is talking to, their hats soft in the foreground
        l.add(new Take(STUCK_LINE - 3, HEAVE1 - 3, "stuck", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(on(STUCK_LINE + 12, t, 3.1, 20, -0.35, -0.25, 0.36, 42F), 0.3 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- "I'm... making...": side on: all of him that is out, and the frame that has the rest; the whole altar jumps at every heave
        l.add(new Take(HEAVE1 - 3, POP, "heave", Size.MEDIUM, (c, k, t) -> {
            Shot s = Cam.push(on(STUCK_LINE + 12, t, 4.6, -38, 0.7, -0.25, 0.1, 40F), 0.7 * Cam.ease(k));
            for (int i = 0; i < 3; i++) s = Cam.shake(s, t, HEAVE1 + 6 + i * 12, 0.5F + 0.35F * i, 4F);
            return s;
        }, t -> List.of(ghostMid(t)), Set.of()));
        // ---- POP: out like a cork in a blast of light, over their heads, up past the roof, round against the moon: one shot from the
        // road, the camera whipping after him, lagging, leaning into the turn
        l.add(new Take(POP, LAND - 3, "pop", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.bank(u -> {
            Vec3 aim = new Vec3(4.5, 65.6, 8.2).lerp(OfrendaBlocking.middle(u), ramp(u, POP + 2, POP + 10));
            return Cam.look(new Vec3(3.9, 65.0, 21.5).lerp(new Vec3(4.6, 64.8, 19.0), Cam.ease(Cam.k(u, POP, LAND))), aim,
                    Mth.lerp(ramp(u, POP, POP + 16), 42F, 54F));
        }, t, 6F).withCut(false), 0.02F + 0.12F * (1 - ramp(t, POP, POP + 14)), t), t -> List.of(t < POP + 4 ? photo() : ghostMid(t)), Set.of("ghost")));
        // ---- TA-DA. Low, heroic, dead centre; the camera creeps in on him while he holds it. Crickets. Only his eyes move
        l.add(new Take(LAND - 3, HUSH + 32, "tada", Size.MEDIUM, (c, k, t) -> Cam.shake(Cam.punch(Cam.drift(Cam.push(
                Frame.on(OfrendaBlocking.face(LAND), 0F).height(3.7).angle(0).tilt(14).place(0F, 0.02F).fov(42).shot(), 0.9 * Cam.ease(k)), 0.015F, t), t, LAND, -7F), t, LAND, 1.4F, 6F),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- them, from where he is, over his shoulder: not one of them has moved
        l.add(new Take(HUSH + 32, TADA2 - 10, "gawk", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(3.2, 65.2, 9.8), new Vec3(3.35, 65.2, 9.95), new Vec3(6.2, 64.9, 13.0), Cam.ease(k), 56F), 0.015F, t),
                t -> List.of(face(Mourner.CANDLE3, t), face(Mourner.PLATE, t)), Set.of("ghost")));
        // ---- ...the brows; a second, smaller "ta-da?": closer, on the right third now, a little from above (smaller)
        l.add(new Take(TADA2 - 10, SHOCK - 2, "tada2", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(
                Frame.on(OfrendaBlocking.face(TADA2), 0F).height(2.5).angle(18).tilt(-6).place(0.25F, 0.02F).fov(42).shot(), 0.25 * Cam.ease(k)), 0.015F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- all twelve scream at once; the small one into the big one's arms: the camera jolted back with them
        l.add(new Take(SHOCK - 2, APPLAUSE - 5, "shock", Size.FULL, (c, k, t) -> Cam.shake(Cam.punch(Cam.look(new Vec3(4.5, 67.35, 8.4), new Vec3(4.5, 64.95, 11.8), 70F), t, SHOCK, -6F), t, SHOCK, 1.6F, 7F),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- the screaming is an ovation: "Oh, thank you! Thank you! Please... no applause.": the camera arcs round him as he basks
        l.add(new Take(APPLAUSE - 5, BOW, "applause", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.arc(on(APPLAUSE + 16, t, 3.7, 35, -0.4, -0.3, 0.3, 42F), on(APPLAUSE + 16, t, 3.4, 10, -0.35, -0.3, 0.3, 42F), OfrendaBlocking.face(APPLAUSE + 16), k), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- the grand bow, side on, from a little above: behind him the big one goes over backwards, the small one dropped
        l.add(new Take(BOW, SWOOP1 - 1, "bow", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(1.2, 66.6, 12.6), new Vec3(1.35, 66.5, 12.3),
                OfrendaBlocking.middle(BOW).lerp(chest(Mourner.BIG, BOW), 0.45), Cam.ease(k), 52F), 0.02F, t),
                t -> List.of(ghostMid(t), mourner(Mourner.SMALL, t)), Set.of("ghost")));
        // ---- there, there: a pat on the small one's head... his hand goes clean through it. Twice. The camera eases after him
        l.add(new Take(SWOOP1 - 1, DEAD - 8, "pat", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(
                new Vec3(6.75, 65.6, 13.1).lerp(new Vec3(6.75, 65.5, 12.85), Cam.ease(Cam.k(u, SWOOP1, DEAD))),
                new Vec3(6.45, 65.3, 9.5).lerp(OfrendaBlocking.middle(u).lerp(chest(Mourner.SMALL, u), 0.5), 0.35), 46F), t, 4F, 6F), 0.02F, t),
                t -> t < SWOOP1 + 6 ? List.of(face(Mourner.SMALL, t)) : List.of(ghostMid(t), face(Mourner.SMALL, t)), Set.of("mourners")));
        // ---- "Huh... I am dead.": a slow push into his face. A beat. "...And I STILL look fantastic!": the lens punches in
        l.add(new Take(DEAD - 8, SWOOP2 + 9, "dead", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(Cam.between(on(DEAD + 6, t, 3.7, 14, -0.1, -0.3, 0.25, 42F), on(DEAD + 6, t, 3.2, 14, -0.2, -0.3, 0.2, 42F), Cam.k(t, DEAD - 8, FANTASTIC)), t, FANTASTIC + 2, 4F), 0.012F, t),
                t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- "A candle? For ME? Oh... you shouldn't have!": the two of them nose to nose, side on
        l.add(new Take(SWOOP2 + 9, WISH - 2, "candle", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(9.4, 66.7, 14.0), new Vec3(9.0, 66.5, 13.6), new Vec3(6.2, 65.45, 12.0), Cam.ease(k), 48F), 0.015F, t),
                t -> List.of(ghostMid(t), mourner(OfrendaBlocking.CANDLE_FAN, t)), Set.of("mourners")));
        // ---- the wish, the breath, out: an extreme close-up, creeping in
        l.add(new Take(WISH - 2, BLOWN + 8, "wish", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.between(on(WISH + 8, t, 3.2, 25, -0.2, -0.35, 0.25, 40F), on(WISH + 8, t, 2.85, 25, -0.25, -0.35, 0.25, 40F), k), 0.01F, t), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- it looks at the smoke. At him. And goes over: from down low with it, the camera dropping with the fall
        l.add(new Take(BLOWN + 8, CFAINT_LANDS + 4, "smoke", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(7.35, 64.85, 11.25), new Vec3(7.2, 64.75, 11.4), new Vec3(6.2, 64.72, 12.8), Cam.ease(k), 54F), 0.015F, t),
                t -> List.of(face(OfrendaBlocking.CANDLE_FAN, t)), Set.of("ghost")));
        // ---- "It happens. I have that effect on people." To us: straight down the lens, the wink punched
        l.add(new Take(CFAINT_LANDS + 4, SPOT, "effect", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(Cam.between(on(EFFECT + 4, t, 3.7, -15, -0.1, -0.3, -0.25, 42F), on(EFFECT + 4, t, 3.3, -15, -0.12, -0.3, -0.25, 42F), k), t, WINK_AT, 4F), 0.012F, t),
                t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- the glint on the altar: "Oh? A ticket... for me?"; he glides over and calls it up out of itself
        l.add(new Take(SPOT, READ - 2, "spot", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(6.6, 65.7, 7.75), OfrendaBlocking.face(u).add(0.2, -0.3, 0.1), 50F), t, 1.5F, 0.6F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ---- out of his own eyes: it hangs in the air in front of him, upside down; he tips his head over, further, further; a flick:
        // FINALE, and his head comes back up
        l.add(new Take(READ - 2, FLICK + 26, "ticket", Size.INSERT, (c, k, t) -> Cam.dutch(Cam.look(new Vec3(4.5, 65.85, 9.75),
                held(READ + 2).at().add(0, 0.16, 0), 44F), 62F * Cam.window(t, READ + 2, FLICK - 2, FLICK + 3, FLICK + 10)),
                t -> List.of(held(t)), Set.of("ghost", "mourners")));
        // ---- his eyes going along the line. Stopping. "The FINALE?! ...Without ME?!": a push into his face, shaking
        l.add(new Take(FLICK + 26, FLEE - 2, "scream", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.5, 66.05, 13.35),
                new Vec3(4.5, 66.0, 12.75), OfrendaBlocking.face(t).add(0, -0.1 + 0.42 * Cam.window(t, SCREAM_AT, SCREAM_AT + 3, SCREAM_AT + 24, SCREAM_AT + 30), 0),
                ramp(t, WITHOUT - 4, SCREAM_AT + 6), Mth.lerp(ramp(t, SCREAM_AT, SCREAM_AT + 5), 40F, 60F)),
                0.02F + 0.1F * Cam.window(t, SCREAM_AT, SCREAM_AT + 3, SCREAM_AT + 22, SCREAM_AT + 34), t), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- they run for their lives every way at once, and he flies after them
        l.add(new Take(FLEE - 2, AUTOGRAPHS - 3, "scatter", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(5.6, 68.2, 19.4), new Vec3(5.6, 68.0, 18.8),
                new Vec3(4.55, 64.95, 11.2), Cam.ease(k), 50F), 0.02F + 0.04F * (1 - ramp(t, FLEE, FLEE + 20)), t), t -> t < FLEE + 10 ? List.of(ghostMid(t), mourner(Mourner.PLATE, t), mourner(Mourner.CANDLE5, t)) : List.of(ghostMid(t)), Set.of()));
        // ---- "Wait! Come back! Autographs are FREE today!"... Crickets. He lets the hand drop. Behind him the big one sits up; he
        // hears it... One shot, dead still
        l.add(new Take(AUTOGRAPHS - 3, SWOOP3 + 12, "autographs", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(4.1, 65.75, 16.1),
                new Vec3(5.35, 65.55, 11.4), 44F), 0.012F, t), t -> List.of(t < SWOOP3 + 3 ? ghostMid(t) : mourner(Mourner.BIG, t)), Set.of("ghost")));
        // ---- nose to nose, upside down: "You stayed! ...A TRUE fan." It looks at him. Over it goes
        l.add(new Take(SWOOP3 + 12, UPRIGHT - 2, "fan", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(6.6, 65.45, 13.6),
                new Vec3(6.6, 65.5, 10.0), 50F), 0.4 * Cam.ease(k)), 0.015F, t), t -> t < SWOOP3 + 22 ? List.of(mourner(Mourner.BIG, t)) : List.of(mourner(Mourner.BIG, t), ghost(t)), Set.of("mourners")));
        // ---- the right way up; the wrist: "Wait... what time is it?", and he looks up for his moon...
        l.add(new Take(UPRIGHT - 2, MOON, "time", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(4.3, 65.3, 13.4), new Vec3(4.4, 65.15, 13.1),
                OfrendaBlocking.middle(t).add(0, 0.1 + 0.25 * ramp(t, LOOKUP, MOON), 0), Cam.ease(k), 46F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ...and it is just the moon, high and plain
        l.add(new Take(MOON, BLANK, "moon", Size.SKY, (c, k, t) -> {
            Vec3 eye = OfrendaBlocking.face(MOON).add(0, 0.6, 0.3);
            return Cam.drift(Cam.look(eye, eye.add(0, 40, 3.5), Mth.lerp(Cam.ease(k), 34F, 28F)), 0.01F, t);
        }, t -> List.of(), Set.of("ghost")));
        // ---- it lands on him. Nothing in his face at all... the camera crashes into it... "Ay, Dios mío! I'm going to be LATE!"
        l.add(new Take(BLANK, KEYS - 2, "late", Size.EXTREME, (c, k, t) -> {
            float u = ramp(t, CRASH, LATE - 3), v = ramp(t, LATE + 34, LATE + 42);
            Shot s = Cam.look(by(BLANK, 3.7, 0, 2.12).lerp(by(BLANK, 2.75, 0, 2.08), u),
                    OfrendaBlocking.face(t).add(0, -0.18 - 0.12 * u + 0.42 * Cam.window(t, LATE + 6, LATE + 10, LATE + 29, LATE + 36), 0),
                    Mth.lerp(v, Mth.lerp(u, 46F, 40F), 36F));
            return Cam.shake(Cam.dutch(s, -7F * u), t, LATE, 1.1F, 14F);
        }, t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- "The keys, the keys... where are the KEYS?!": dead still, him darting about in it
        l.add(new Take(KEYS - 2, REMEMBER + 2, "keys", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(4.6, 65.5, 15.2), new Vec3(5.9, 65.45, 10.6), 44F), 0.012F, t),
                t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ---- "...Ah. Right. So generous of me... So STUPID.": close on his face
        l.add(new Take(REMEMBER + 2, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.between(on(REMEMBER + 20, t, 3.6, 20, -0.2, -0.3, 0.35, 42F), on(REMEMBER + 20, t, 3.1, 25, -0.3, -0.3, 0.3, 42F), k), 0.012F, t), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.lead(Cam.look(new Vec3(14.4, 65.2, 13.6), OfrendaBlocking.middle(u), 50F), w -> Cam.look(Vec3.ZERO, OfrendaBlocking.middle(w), 50F), u, 6F, 0.3F), t, 1.6F, 0.6F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. the empty lot where the van was, him at its edge: a look, the flourish, and its ghost squashes up out of soul fire
        l.add(new Take(VAN_LOOK, WALK + 16, "vanlook", Size.FULL, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(17.2, 65.0, 14.0), new Vec3(16.6, 64.9, 13.5), new Vec3(12.9, 65.4, 6.0), Cam.ease(k), 54F), 0.015F, t), t -> List.of(ghostMid(t), new Mark("van", OfrendaBlocking.van(VAN_LOOK).local(0, 0.9, 0))), Set.of()));
        // ---- 17. dead centre on the van's nose: round it to the driver's door, he opens it and climbs in behind the wheel
        // high over the driver's side (2026-12-17: level with him, he hid the door): from up here the door swings out clear of him and he drops in
        l.add(new Take(WALK + 16, BOARD + 8, "door", Size.FULL, (c, k, t) -> Cam.drift(Cam.between(Cam.look(new Vec3(20.0, 66.9, 10.2), new Vec3(13.9, 65.3, 5.8), 58F), Cam.look(new Vec3(19.2, 66.6, 8.7), new Vec3(14.8, 65.2, 4.4), 54F), Cam.k(t, WALK + 16, WALK + 50)), 0.015F, t),
                t -> List.of(ghostMid(t), van(t)), Set.of("ghost", "van")));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through his window
        l.add(new Take(BOARD + 8, START, "rental", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.between(cabin(BOARD + 30, t, 3.6, 60, 0.8, -0.4, 0, 46F), cabin(BOARD + 30, t, 3.2, 60, 0.7, -0.35, 0, 46F), k), 0.01F, t), t -> List.of(ghost(t)), Set.of("van")));
        // ---- 19. the engine turns over, the lamps come on
        l.add(new Take(START, DRIVE + 12, "lamps", Size.WIDE, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(11.6, 64.6, 12.6), OfrendaBlocking.van(u).local(0, 0.9, 1), 50F), t, 1.4F, 0.6F), 0.015F, t), t -> List.of(van(t)), Set.of()));
        // ---- the big one comes round, sits up, sees the van go by with him in it, and faints again
        l.add(new Take(DRIVE + 12, WAKE + 64, "wake", Size.FULL, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(5.2, 64.85, 12.4), new Vec3(5.45, 64.8, 12.2), new Vec3(8.6, 65.0, 9.6), Cam.ease(k), 54F), 0.015F, t), t -> List.of(mourner(Mourner.BIG, t)), Set.of()));
        // ---- 20. off down the road into the night: it comes past and away
        l.add(new Take(WAKE + 64, ROAD, "road", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(10.4, 64.6, 24.0), OfrendaBlocking.van(u).local(0, 0.9, 0), 46F), t, 1.5F, 0.6F), t -> List.of(van(t)), Set.of()));
        actTwo(l);
        actThree(l);
        ShowCamera.takes(l);
        l.replaceAll(OfrendaCamera::roomy);
        return l;
    }

    // ================================================================== Act II: the road (Road; docs/FINALE.md §6)

    private static OfrendaBlocking.Van vn(float t) { return OfrendaBlocking.van(t); }

    private static Mark pig(float t) { return new Mark("pig", Road.pig(t).at().add(0, 0.5, 0)); }

    /** The middle of the pig's ghost: over its feet while it floats, its chest once it sits up about its rump. */
    private static Mark pigGhost(float t) {
        Road.Critter c = Road.pigGhost(t);
        double u = Math.sin(Math.toRadians(c.pitch()));
        return new Mark("pigGhost", c.at().add(Vec3.directionFromRotation(0, c.yaw()).scale(-0.4 * u)).add(0, 0.5 + 0.35 * u, 0));
    }


    private static Mark hand(float t) { return new Mark("hand", Road.hand(t).wrist()); }

    private static Mark porkchop(float t) { return new Mark("porkchop", Road.porkchop(t).at().add(0, 0.05, 0)); }

    /** The van's rear-view mirror, at the top of its windscreen (van space). */
    public static final Vec3 MIRROR_AT = new Vec3(0, 1.72, 1.55);

    /** On his face from straight ahead, level with it (the van's pitch on the hill tipped every camera in the cab up over his head):
     *  {@code dist} in front, {@code up}, {@code side} to his left. */
    private static Shot level(float t, double dist, double up, double side, float fov) {
        Vec3 face = OfrendaBlocking.face(t);
        double yaw = Math.toRadians(vn(t).yaw());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        return Cam.look(face.add(fwd.scale(dist)).add(left.scale(side)).add(0, up, 0), face, fov);
    }

    private static Mark mirror(float t) { return new Mark("mirror", vn(t).local(MIRROR_AT.x, MIRROR_AT.y, MIRROR_AT.z)); }

    private static Mark venue() { return new Mark("venue", FinaleSet.VENUE_DOORS.add(0, 7, -1)); }

    /** (2026-12-18) The cab's cameras were framed on him in a van his size (1.3): the van is Act I's again, and he is still 1.3, so they
     *  keep their distances (his size, not the van's). */
    private static final double CAB = OfrendaBlocking.GHOST_SCALE / Road.VAN_SCALE;

    private static Vec3 cab(OfrendaBlocking.Van v, double x, double y, double z) { return v.local(x * CAB, y * CAB, z * CAB); }

    /** A camera riding with the van (van space), aimed at a point in van space. */
    private static Shot ride(float t, double x, double y, double z, double ax, double ay, double az, float fov) {
        OfrendaBlocking.Van v = vn(t);
        return Cam.look(cab(v, x, y, z), cab(v, ax, ay, az), fov);
    }

    /** Riding with the van, aimed at his face. */
    private static Shot rideFace(float t, double x, double y, double z, float fov) {
        OfrendaBlocking.Van v = vn(t);
        return Cam.look(cab(v, x, y, z), OfrendaBlocking.face(t).add(0, -0.12, 0), fov);
    }

    /** The pig's ghost's face (sat up on its seat, nose up), for the shot of its oink. */
    private static Vec3 pigFace(float t) {
        Road.Critter c = Road.pigGhost(t);
        // its head sits up with it about its rump (Road.RUMP_*): 1.125 in front of the rump and 0.375 up on a pig standing, then turned
        // up by its pitch; its snout a quarter further on, level
        Vec3 f = Vec3.directionFromRotation(0, c.yaw());
        double p = Math.toRadians(c.pitch()), fw = 1.125 * Math.cos(p) - 0.375 * Math.sin(p) + 0.25, up = 1.125 * Math.sin(p) + 0.375 * Math.cos(p);
        return c.at().add(f.scale(fw - Road.RUMP_BACK)).add(0, Road.RUMP_UP + up, 0);
    }

    /** Where the rear-view mirror's picture is seen from (the mirror itself: what it shows is the cab behind it). */
    private static Vec3 mirrorEye(float t) {
        // the mirror's own place, a hair behind its glass: what it shows him is the cab behind it, seen from there
        return vn(t).local(MIRROR_AT.x - 0.15, MIRROR_AT.y - 0.12, MIRROR_AT.z + 0.75);
    }

    /** 1 while the screen is his rear-view mirror (the HUD frames it: OfrendaScript.hud, the animatic's overlay). */
    public static float mirrorShot(float t) { return t >= MIRROR + 4 && t < GORGEOUS - 4 ? 1F : 0F; }

    /**
     * (2026-12-18, the user: Act II "awful, it doesnt even fit together coherently") Shot again for one road: the van always goes left
     * to right when seen from off the road (the cameras keep to its west, the pig's side), the venue's searchlights in the first shot
     * and over the hill (where he is going), the pig seeing him coming (eyes shut, arms up), a mirror that is a mirror, the pig's
     * oink on its face, the hand big beside the van, the flick toward us.
     */
    private static void actTwo(List<Take> l) {
        int first = l.size();
        actTwoTakes(l);
        // (2026-12-18, the user: "awkward... no flow") no locked-off shot on the road: each take creeps in on what it looks at (6% of
        // the way over the take), so the cut lands on a moving frame (no handheld drift: "the camera shake is way too much")
        for (int i = first; i < l.size(); i++) {
            Take k = l.get(i);
            Storyboard.ShotFn fn = k.fn();
            l.set(i, new Take(k.from(), k.to(), k.name(), k.size(), (c, u, t) -> {
                Shot s = fn.at(c, u, t);
                if (s == null) return null;
                Vec3 eye = s.eye().lerp(s.lookAt(), 0.06 * u);
                return new Shot(eye, s.lookAt(), s.fov(), s.roll(), s.cut(), s.free(), s.exact());
            }, k.marks(), k.seeThrough()));
        }
    }

    private static void actTwoTakes(List<Take> l) {
        Set<String> inVan = Set.of("van"), both = Set.of("van", "pigGhost"), all = Set.of("van", "pigGhost", "ghost");
        // ---- 1. high behind the van: the road under the moon, its lamps, the searchlights far off over the hill; the radio on
        l.add(new Take(ROAD, ROAD + 90, "moonroad", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(off(u, -2.0, 3.6 - 1.0 * Cam.ease(Cam.k(u, ROAD, ROAD + 90)), -11 + 2 * Cam.k(u, ROAD, ROAD + 90)), off(u, 0, 1.5, 6), 52F), t, 1.8F, 0.8F), t -> List.of(van(t)), Set.of()));
        // ---- 2. through the windscreen: grooving to the radio
        l.add(new Take(ROAD + 90, SINGALONG + 10, "groove", Size.CLOSE, (c, k, t) -> cabin(ROAD + 120, t, 3.6 - 0.2 * k, 4, 0.5, -0.3, 0, 41F),
                t -> List.of(ghost(t)), inVan));
        // ---- 3. off the passenger side, in front: singing along, eyes shut, the van drifting
        l.add(new Take(SINGALONG + 10, PIG_SEEN - 26, "singalong", Size.MEDIUM, (c, k, t) -> cabin(ROAD + 120, t, 4.0, -38 + 14 * Cam.ease(k), 0.4, -0.35, 0.3, 48F),
                t -> List.of(ghost(t)), both));
        // ---- 4. behind the pig, low: it wanders into the lamps and freezes there, the van coming at it with him eyes shut; the horn
        // (a wide: the pig and the van both; 2 s, the singalong's last second)
        l.add(new Take(PIG_SEEN - 26, THROUGH - 4, "pig", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(FinaleSet.PIG.add(1.0, 0.7, 3.4),
                Road.pig(u).at().add(0, 0.55, 0).lerp(vn(u).local(0, 1.2, 0), 0.45), 52F), t, 0F, 3F), t -> List.of(pig(t), van(t)), inVan));
        // ---- 5. from the verge: through it; stopped past it; the pig stands there... over it goes; a puff, a porkchop
        l.add(new Take(THROUGH - 4, SORRY - 4, "through", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(5.5, 65.6, FinaleSet.Z_PIG - 4), new Vec3(12.2, 64.6, FinaleSet.Z_PIG + 4), 50F),
                t -> t < THROUGH + 16 ? List.of(van(t)) : List.of(t < POOF ? pig(t) : porkchop(t), van(t)), Set.of()));
        // ---- 6. out of his window, looking back: "Ay. ...Lo siento, amigo." "He was so young."
        l.add(new Take(SORRY - 4, YOUNG + LINES.stream().filter(x -> x.at() == YOUNG).findFirst().get().ticks() + 2, "sorry", Size.CLOSE,
                (c, k, t) -> Cam.look(SORRY_CAM, OfrendaBlocking.face(t).add(0, -0.1, 0), 44F), t -> List.of(ghost(t)), inVan));
        // ---- 7. the porkchop on the road
        l.add(new Take(l.get(l.size() - 1).to(), DELICIOUS - 2, "porkchop", Size.INSERT, (c, k, t) -> Cam.look(Road.porkchop(POOF).at().add(-0.75, 0.38, -0.85),
                Road.porkchop(POOF).at().add(0, 0.06, 0), 40F), t -> List.of(porkchop(t)), Set.of()));
        // ---- 8. "...Smelled delicious, though."
        l.add(new Take(DELICIOUS - 2, PIG_RISE + 4, "delicious", Size.MEDIUM, (c, k, t) -> Cam.look(OfrendaBlocking.face(DELICIOUS + 10).add(3.2, -0.3, -2.2), OfrendaBlocking.face(t).add(0, -0.3, 0), 44F),
                t -> List.of(ghost(t)), inVan));
        // ---- 9. the pig's ghost up out of the porkchop, over to the van and in through its passenger door
        l.add(new Take(PIG_RISE + 4, PIG_SIT + 4, "pigrise", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(6.0, 66.0, FinaleSet.Z_PIG - 0.5), Road.pigGhost(t).at().add(0, 0.4, 0)
                .lerp(vn(t).local(-0.5, 1.0, 0.6), 0.3), 50F), t -> List.of(pigGhost(t)), inVan));
        // ---- 10. through the windscreen, the two of them, the pig sat up beside him; he has not noticed. Off again
        l.add(new Take(PIG_SIT + 4, MIRROR + 4, "oblivious", Size.MEDIUM, (c, k, t) -> cabin(PIG_SIT + 20, t, 4.1, -22, 0.4, -0.35, -0.4, 48F),
                t -> List.of(ghost(t), pigGhost(t)), inVan));
        // ---- 11. his rear-view mirror (framed as one): his seat empty, the pig's ghost beside it looking back at him
        l.add(new Take(MIRROR + 4, GORGEOUS - 4, "mirror", Size.MEDIUM, (c, k, t) -> Cam.look(cab(vn(t), -0.1, 1.6, 2.35),
                OfrendaBlocking.face(t).lerp(pigFace(t), 0.42), 72F), t -> List.of(ghost(t), pigGhost(t)), all));
        // ---- 12. "...Still gorgeous.": on him from the passenger side, through the glass
        l.add(new Take(GORGEOUS - 4, HONESTLY - 4, "gorgeous", Size.CLOSE, (c, k, t) -> cabin(GORGEOUS + 20, t, 3.4 - 0.15 * k, 25, 0.2, -0.35, 0, 41F), t -> List.of(ghost(t)), both));
        // ---- 13. "Tell me honestly.": the two of them
        l.add(new Take(HONESTLY - 4, OINK - 6, "honestly", Size.MEDIUM, (c, k, t) -> cabin(HONESTLY + 20, t, 4.0, -18, 0.35, -0.4, -0.5, 46F),
                t -> List.of(ghost(t), pigGhost(t)), inVan));
        // ---- 14. its answer: an oink
        l.add(new Take(OINK - 6, IKNOW - 2, "oink", Size.FULL, (c, k, t) -> Cam.push(cabin(OINK + 6, t, 2.8, 14, 0.2, -0.35, -1.0, 40F), 0.25 * Cam.ease(k)),
                t -> List.of(pigGhost(t)), both));
        // ---- 15. "...I know."
        l.add(new Take(IKNOW - 2, HILL, "iknow", Size.CLOSE, (c, k, t) -> cabin(IKNOW + 14, t, 3.6 + 0.8 * Cam.ease(Cam.k(t, IKNOW + 28, HILL)), -20, 0.25, -0.35, 0.2 - 0.4 * Cam.ease(Cam.k(t, IKNOW + 28, HILL)), 40F), t -> List.of(ghost(t)), both));
        // ---- 20. the hill from its foot: the van crawling up it toward the venue's glow and searchlights over the crest
        l.add(new Take(HILL, ECTO - 4, "hill", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(9.0, 65.7, 363.0), vn(u).local(0, 1.0, 0).add(0.6, 1.2, 0), 48F), t, 1.4F, 0.6F),
                t -> List.of(van(t)), Set.of()));
        // ---- 21. "Running a little low on ectoplasm...": patting the dash, the exhaust coughing green
        l.add(new Take(ECTO - 4, COMEON - 4, "ecto", Size.CLOSE, (c, k, t) -> onVan(ECTO + 20, t, 3.5 - 0.2 * k, -30, 0.6, -0.2, 0, 42F), t -> List.of(ghost(t)), both));
        // ---- 22. from the side, downhill: dead, rolling back; "Come on, come on..."
        l.add(new Take(COMEON - 4, RIDE - 10, "stall", Size.FULL, (c, k, t) -> Cam.settle(u -> onVan(COMEON + 20, u, 6.4, 70, 0.6, -0.3, 0, 50F), t, 1.4F, 0.6F),
                t -> List.of(van(t), ghost(t)), both));
        // ---- 23. "...I should have asked El Gigante for a ride.": close, his chin on the wheel
        l.add(new Take(RIDE - 10, RUMBLE + 8, "ride", Size.CLOSE, (c, k, t) -> onVan(RIDE + 40, t, 3.4 - 0.2 * k, 50, 0.6, -0.3, 0, 46F), t -> List.of(ghost(t)), both));
        // ---- 24. the ground rumbles; the camera with it: "...Gigante?"
        l.add(new Take(RUMBLE + 8, HAND, "rumble", Size.CLOSE, (c, k, t) -> Cam.shake(cabin(RUMBLE + 30, t, 3.6, 0, 0.5, -0.2, 0, 42F), t, RUMBLE + 12, 0.7F, 14F),
                t -> List.of(ghost(t)), both));
        // ---- 25. La Mano: out of the field behind the van, up over it: "NO NO NO, it was a JOKE!"
        l.add(new Take(HAND, GRAB - 4, "hand", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(17.3, 76.4, 428.6), new Vec3(18.4, 75.6 + 0.8 * Cam.ramp(u, HAND + 16, HAND + 44), 419.0), 64F), t, 1.5F, 0.6F), t -> t < HAND + 24 ? List.of(ghostMid(t), van(t)) : List.of(ghostMid(t), van(t), hand(t)), both));
        // ---- 26. it takes the van and lifts it
        l.add(new Take(GRAB - 4, GRAB + LIFT_T, "grab", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(GRAB - 4).at();
            return Cam.settle(u -> Cam.look(new Vec3(v.x - 8.5, FinaleSet.ground(v.z + 5) + 1.3, v.z + 5), vn(u).at().add(0, 2.2, 0), 60F), t, 1.5F, 0.6F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 27. carried up over the hill, wide from the west: the arm wading through the hill, the venue's lights ahead
        l.add(new Take(GRAB + LIFT_T, SET, "carry", Size.WIDE, (c, k, t) -> Cam.settle(u -> {
            float q = Cam.k(u, GRAB + LIFT_T, SET - 22);
            Vec3 v = vn(u).at(), high = v.add(0, 0.6 * Math.max(0, 90.4 - v.y) * Cam.ramp(u, SET - 26, SET - 18), 0);
            return Cam.arc(Cam.look(v.add(-7.5, 1.2, 8), v.add(0, 0.5, -1), 60F), Cam.look(high.add(-9, 2.4, -8), v.add(1, 1.2, 4), 58F), v, q);
        }, t, 2F, 0.8F),
                t -> t < SET - 6 ? List.of(van(t), hand(t)) : List.of(hand(t)), all));
        // ---- 28. set down on the crest; the hand lines up behind it, a finger cocked
        l.add(new Take(SET, FLING + 4, "aim", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(SET).at();
            return Cam.look(new Vec3(v.x - 13, v.y + 3.2, v.z - 6), v.add(0, 1.6, -3.5), 52F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 29. flicked: it shoots over the top at us and stops dead in front of the venue
        l.add(new Take(FLING + 4, STOP2 + 6, "fling", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(FinaleSet.ROAD_X + 4.5, FinaleSet.TOP + 1.4, FinaleSet.Z_STOP2 + 8), vn(u).local(0, 1.0, 0), Mth.lerp(Cam.ramp(u, FLING + 6, STOP2 - 6), 32F, 54F)), t, 0F, 2F),
                t -> List.of(van(t)), Set.of()));
        // ---- 30. pressed flat, hair everywhere: "...Gracias, gordo."
        l.add(new Take(STOP2 + 6, REVEAL, "gracias", Size.CLOSE, (c, k, t) -> cabin(STOP2 + 40, t, 3.7, -28, 0.2, -0.35, 0.2, 41F), t -> List.of(ghost(t)), both));
        // ---- 31. he looks up: behind the van, the camera rising over it to the venue. "Now THAT... is a venue."
        l.add(new Take(REVEAL, COAST, "reveal", Size.WIDE, (c, k, t) -> {
            float u = Cam.ease(Cam.k(t, REVEAL, REVEAL + 80));
            Vec3 v = vn(REVEAL).at();
            return Cam.look(v.add(-2.4 - 0.8 * u, 1.5 + 1.9 * u, -6 - 5 * u), v.add(1 + u, 1.8 + 2.6 * u, 12), 56F);
        }, t -> List.of(venue(), van(t), ghost(t)), both));
        // ---- 32. into its lot, under the marquee's lights
        l.add(new Take(COAST, KEY_OFF + 4, "coast", Size.WIDE, (c, k, t) -> Cam.settle(u -> Cam.look(off(u, -6, 1.3, -9), off(u, 2, 3.5, 8), 56F), t, 1.6F, 0.8F),
                t -> List.of(van(t)), Set.of()));
    }

    // ================================================================== Act III: the line (Rope; docs/FINALE.md §7)

    /** One of the line's cast, at its chest (or {@code up} of its height). */
    static Mark rope(String name, float t, double up) {
        Rope.Who w = Rope.who(name);
        Rope.Act a = w.act(t);
        return new Mark("rope:" + name, a.at().add(0, w.h() * a.size() * up, 0));
    }

    static Mark rope(String name, float t) { return rope(name, t, 0.6); }

    private static Mark skyline() { return new Mark("skyline", Rope.SKYLINE.add(0, 0.8, 0)); }

    static Vec3 him(float t) { return OfrendaBlocking.face(t); }

    static Vec3 mid(float t) { return OfrendaBlocking.middle(t); }

    static Vec3 at(String name, float t, double up) { return rope(name, t, up).at(); }

    private static int saidEnd(int at) {
        for (Said s : SAID) if (s.at() == at) return at + s.ticks();
        for (Line l : LINES) if (l.at() == at) return at + l.ticks();
        throw new IllegalArgumentException("no line at " + at);
    }

    private static void actThree(List<Take> l) {
        double y = Rope.Y;
        // ---- 1. between the two cars, low: the door opens and out he comes
        l.add(new Take(KEY_OFF + 4, LOOKS, "getout", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(17.7, y + 1.8, 544.1), mid(u).add(-0.2, 0.15, 0), 54F), t, 1.6F, 0.6F), 0.015F, t), t -> List.of(ghostMid(t), van(t)), Set.of("van")));
        // ---- 2. from beyond the Skyline: his face over it, gleaming; he turns back to his van
        l.add(new Take(LOOKS, PAT_ROOF - 8, "skyline", Size.WIDE, (c, k, t) -> Cam.drift(Cam.push(Cam.follow(u -> Cam.look(new Vec3(21.6, y + 1.7, 544.6),
                mid(u).lerp(Rope.SKYLINE.add(0, 0.7, 0), 0.35), 54F), t, 0F, 4F), 0.5 * Cam.ease(k)), 0.02F, t), t -> List.of(ghostMid(t), skyline()), Set.of()));
        // ---- 3. from over the van's roof: a pat on it. "Hm. It looks good on them."
        l.add(new Take(PAT_ROOF - 8, CHEER + 16, "roofpat", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(12.4, y + 2.9, 544.3), new Vec3(12.5, y + 2.75, 543.9), him(PAT_ROOF + 20).add(-0.4, -0.35, 0), Cam.ease(k), 46F), 0.012F, t), t -> List.of(ghost(t)), Set.of("van")));
        // ---- 4. the wide: a cheer inside, the line round the block; he turns to it and sets off
        l.add(new Take(CHEER + 16, THUMP + 88, "cheer", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(8.6, y + 5.0, 532.8), new Vec3(9.2, y + 4.7, 534.0), new Vec3(16.6, y + 3.6, 556.0), Cam.ease(k), 58F), 0.015F, t), t -> List.of(ghostMid(t), rope("bouncerE", t)), Set.of("van")));
        // ---- 5. in at the corner and all the way up the front of the line, the camera going backwards before him: "Excuse me. Pardon. Final boss, coming through." Every one of them has been waiting longer than he has
        l.add(new Take(THUMP + 88, UPROAR - 2, "vip", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(Math.max(8.9, him(u).x - 4.8), y + 2.0, him(u).z - 0.8), him(u).add(0.4, -0.1, 0.55), 58F), t, 2.4F, 0.8F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 6. from the bouncers' side of the rope: the FINALE ticket held up to them
        // ---- he has gone in front of all of them: side on, the whole line going up like one
        l.add(new Take(UPROAR - 2, AUTOGRAPH - 14, "uproar", Size.WIDE, (c, k, t) -> Cam.shake(Cam.push(Cam.look(new Vec3(25.0, y + 2.2, 552.3), new Vec3(27.5, y + 1.6, 562.0), 60F), 0.7 * Cam.ease(k)), t, UPROAR, 0.5F, 12F), t -> List.of(rope("hoglin", t, 0.5), rope("nehemoth", t, 0.5)), Set.of()));
        // ---- "Yes, yes, I love you TOO! ...Autographs AFTER the show."
        l.add(new Take(AUTOGRAPH - 14, BOO2 + 1, "adored", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(on(AUTOGRAPH + 10, t, 3.5, 24, 0.35, -0.2, 0.2, 50F), 0.3 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- and that does it: over all their heads, him waving at the far end
        l.add(new Take(BOO2 + 1, TICKET - 8, "boo", Size.WIDE, (c, k, t) -> Cam.shake(Cam.push(Cam.look(new Vec3(31.0, y + 5.0, 556.0), new Vec3(21.0, y + 1.2, 561.5), 58F), 0.5 * Cam.ease(k)), t, BOO2 + 1, 0.6F, 14F), t -> List.of(ghostMid(t), rope("hoglin", t, 0.5)), Set.of()));
        l.add(new Take(TICKET - 8, GULL - 4, "showticket", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(on(TICKET + 10, t, 3.6, -30, 0.8, 0.3, 0.3, 50F), t, TICKET, 4F), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 7. a seagull: snatched, off with it. "HEY! That's MY ticket!"
        l.add(new Take(GULL - 4, WAIL - 2, "gull", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(on(GULL + 8, GULL + 8, 4.4, -20, -0.5, 0, 0, 62F).eye(), him(GULL + 8).lerp(him(u), 0.6).add(0, 0.55 - 0.45 * Cam.ramp(u, GULL + 24, GULL + 44), 0), Mth.lerp(Cam.ramp(u, GULL + 24, GULL + 48), 62F, 50F)), t, 1.8F, 0.6F), 0.01F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- "...You don't even LIKE music!": from up where it is, down at him
        l.add(new Take(WAIL - 2, saidEnd(NONO) + 4, "music", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(13.0, y + 3.0 + 0.6 * Cam.ease(k), 563.3 + 1.7 * Cam.ease(k)), him(WAIL + 12).add(0, -0.35, 0), 52F), t -> List.of(ghost(t)), Set.of()));
        // ---- 8. up on the marquee, pecking at it
        l.add(new Take(saidEnd(NONO) + 4, GENTLEMEN - 4, "perch", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(Rope.PERCH.add(-1.1, 0.35, -1.2),
                Rope.PERCH.add(0, 0.3, 0), 44F), 0.015F, t), t -> List.of(rope("gull", t, 0.5)), Set.of()));
        // ---- 9. "Gentlemen. Papon. The FINAL boss."
        l.add(new Take(GENTLEMEN - 4, LOOKAT + 2, "gentlemen", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(14.77, y + 1.47, 563.88), him(t).add(0, -0.1, 0), 46F), 0.25 * Cam.ease(k)), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 10. the two of them, from low over his shoulder: arms folded. At each other; down at him
        l.add(new Take(LOOKAT + 2, NEXT - 2, "bouncers", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(new Vec3(13.5, y + 1.5, 554.9), new Vec3(13.5, y + 2.5, 563.0), 64F), 0.5 * Cam.ease(k)), t -> List.of(rope("bouncerW", t, 0.85), rope("bouncerE", t, 0.85)), Set.of("ghost")));
        // ---- 11. down goes the rope, open goes the door. For him! A nod to each, a step... a hand
        l.add(new Take(NEXT - 2, HOGGO + 10, "forhim", Size.MEDIUM, (c, k, t) -> Cam.punch(Cam.drift(Cam.push(Cam.look(new Vec3(15.2, y + 1.4, 564.9), new Vec3(12.7, y + 1.75, 560.4), 52F), 0.4 * Cam.ease(k)), 0.012F, t), t, PALM, -4F), t -> List.of(ghost(t)), Set.of()));
        // ---- 12. who it was for: over the top of him. Wide, and still: all of it at once
        l.add(new Take(HOGGO + 10, JAM - 12, "hoglin", Size.WIDE, (c, k, t) -> Cam.shake(Cam.look(new Vec3(13.4, y + 2.4, 551.0), new Vec3(14.2, y + 2.3, 561.0), 64F), t, HOGGO + 10 + 8 * (int) ((t - HOGGO - 10) / 8), 0.35F, 4F), t -> List.of(ghostMid(t), rope("hoglin", t, 0.5)), Set.of()));
        // ---- 13. as far as its shoulders; the two of them on the back of it; "HIM?! He doesn't even FIT!"; and in
        l.add(new Take(JAM - 12, FIT - 5, "jam", Size.WIDE, (c, k, t) -> Cam.shake(Cam.look(new Vec3(15.4, y + 2.5, 556.0), new Vec3(11.3, y + 2.2, 563.4), 58F), t, JAM, 1.1F, 6F), t -> List.of(rope("hoglin", t, 0.6)), Set.of("ghost:wings", "rope:bouncerE")));
        l.add(new Take(FIT - 5, saidEnd(FIT) + 2, "himfit", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(12.1, y + 1.7, 558.9), him(FIT + 8).add(0.25, -0.15, 0.1), 50F), 0.3 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        l.add(new Take(saidEnd(FIT) + 2, BACK_LOOK - 6, "unjam", Size.WIDE, (c, k, t) -> Cam.shake(Cam.look(new Vec3(12.0, y + 1.7, 555.4), new Vec3(11.8, y + 2.1, 563.4), 50F), t, UNJAM, 1.0F, 6F), t -> List.of(rope("bouncerE", t, 0.7)), Set.of("ghost", "ghost:wings")));
        // ---- 14. their hands dusted off, both of them, both arms, one direction: back there
        l.add(new Take(BACK_LOOK - 6, FINALBOSS - 4, "backthere", Size.WIDE, (c, k, t) -> Cam.punch(Cam.look(new Vec3(15.9, y + 2.2, 555.2), new Vec3(11.4, y + 2.0, 561.4), 56F), t, BACK_LOOK + 6, 4F), t -> List.of(rope("bouncerE", t, 0.7), rope("bouncerW", t, 0.7)), Set.of("ghost", "ghost:wings")));
        // ---- 11. "I am the FINAL. BOSS. Without me, there IS no finale!" "Do you know who I AM?!"
        l.add(new Take(FINALBOSS - 4, WHOAMI - 4, "ego", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(11.85, y + 1.75, 562.9), him(FINALBOSS + 20).add(0, -0.12, 0), 48F), 0.8 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of("rope:bouncerE", "rope:bouncerW")));
        // ---- 16. "Do you know who I AM?!": over their heads: how small he is
        l.add(new Take(WHOAMI - 4, SCRUFF + 2, "whoami", Size.MEDIUM, (c, k, t) -> Cam.push(Cam.look(new Vec3(10.8, y + 3.75, 561.9), him(WHOAMI + 6).add(0, -0.25, 0), 52F), 0.3 * Cam.ease(k)), t -> List.of(ghost(t)), Set.of("rope:bouncerE", "rope:bouncerW")));
        // ---- 17. up by the scruff, hanging from its fist
        l.add(new Take(SCRUFF + 2, CARRY + 12, "scruff", Size.FULL, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(10.6, y + 1.3, 555.2), at("bouncerE", u, 0.65).lerp(mid(u), 0.5), 56F), t, 1.8F, 0.6F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of("rope:bouncerE")));
        // ---- 18. alongside: carried past everybody he pushed in front of, and it is the best thing that has happened all night
        l.add(new Take(CARRY + 12, CARRY + 58, "haul", Size.FULL, (c, k, t) -> Cam.settle(u -> Cam.look(new Vec3(mid(u).x + 1.6, y + 1.9, 553.2), mid(u).add(0.9, 0.5, 1.6), 54F), t, 2.2F, 0.8F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 19. high and wide: round the corner and all the way to the end of it
        l.add(new Take(CARRY + 58, HOORAY + 2, "totheback", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(22.6, y + 5.4, 533.4),
                at("bouncerE", u, 0.8).add(1.6, 0.6, 0), 50F), t, 0F, 5F), 0.02F, t), t -> List.of(ghostMid(t)), Set.of("rope:bouncerE")));
        // ---- 14. set down at the very back, behind the huge slime: "Fine. I will WAIT."
        // ---- and all the way up the line, every one of them: hooray!
        l.add(new Take(HOORAY + 2, HOORAY + 48, "hooray", Size.WIDE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(28.0, y + 1.8, 551.5), new Vec3(33.5, y + 1.5, 561.0), 60F), 0.7 * Cam.ease(k)), 0.015F, t), t -> List.of(rope("witch", t, 0.5), rope("nehemoth", t, 0.5)), Set.of()));
        // ---- him, listening to it. "Fine. I'll WAIT."
        l.add(new Take(HOORAY + 48, SIDLE - 4, "wait", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(30.2, y + 1.9, 548.3),
                mid(t).lerp(at("slime", t, 0.6), 0.16), 58F), 0.015F, t), t -> List.of(ghost(t), rope("slime", t, 0.6)), Set.of()));
        // ---- 15. three quarters behind him: a lean round it one way, it hops into his way; the other, it hops again; he pokes it
        l.add(new Take(SIDLE - 4, SPLIT + 4, "sidle", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(30.6, y + 2.8, 540.6),
                new Vec3(34.4, y + 1.4, 548.6), 56F), 0.02F, t), t -> List.of(ghostMid(t), rope("slime", t, 0.5)), Set.of()));
        // ---- 16. it splits in four, every one a place ahead of him
        l.add(new Take(SPLIT + 4, PERFECTO - 6, "split", Size.MEDIUM, (c, k, t) -> Cam.shake(Cam.look(new Vec3(31.4, y + 2.6, 543.8), new Vec3(34.5, y + 1.2, 549.0), 58F), t, SPLIT + 4, 0.6F, 6F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- "...Perfecto."
        l.add(new Take(PERFECTO - 6, TINY - 2, "perfecto", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(31.7, y + 2.6, 548.5), new Vec3(34.5, y + 1.9, 546.6), 44F), 0.3 * Cam.ease(k)), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- somebody very small gets in line behind him; and he is not last any more
        l.add(new Take(TINY - 2, CLAPS, "notlast", Size.FULL, (c, k, t) -> Cam.drift(Cam.look(new Vec3(29.9, y + 1.5, 542.9), new Vec3(34.3, y + 1.25, 545.2), 52F), 0.012F, t), t -> List.of(ghostMid(t), rope("tiny", Math.max(t, TINY + 18), 0.5)), Set.of()));
        // ---- 18. the doors: the number ends in applause; a trumpeter out for air, mopping his brow; a double take
        l.add(new Take(CLAPS, DOUBLE + 8, "doors", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(16.4, y + 2.2, 558.6),
                at("trumpeter", u, 0.6).lerp(new Vec3(13.5, y + 2.4, 566.0), 0.25), 54F), t, 0F, 4F), 0.02F, t), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 19. "¿JEFE?! What are you doing out there? Get in here!"
        l.add(new Take(DOUBLE + 8, saidEnd(JEFE) + 2, "jefe", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(13.6, y + 1.5, 560.6),
                at("trumpeter", u, 0.7), 46F), t, 0F, 3F), 0.015F, t), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 20. at the back of the line, he perks up
        l.add(new Take(saidEnd(JEFE) + 2, BACKUP + 14, "perk", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(on(BACKUP, t, 3.4, -20, 0.6, -0.3, 0.3, 43F), t, saidEnd(JEFE) + 8, 5F), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 21. back up the line past every single one of them: a royal wave
        l.add(new Take(BACKUP + 14, BACKUP + 58, "upline", Size.MEDIUM, (c, k, t) -> Cam.settle(u -> {
            Vec3 a = OfrendaBlocking.ghost(u + 10).at().subtract(OfrendaBlocking.ghost(u - 2).at()).multiply(1, 0, 1).normalize();
            return Cam.look(him(u).add(a.scale(4.9)).add(-0.9, 0.15, -0.9), him(u).add(0.3, -0.15, 0), 56F);
        }, t, 1.4F, 0.9F), t -> List.of(ghostMid(t)), Set.of()));
        l.add(new Take(BACKUP + 58, GULL_LOOK - 6, "upfront", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(8.8, y + 1.2, 560.3), mid(u).add(0, 0.5, 0.5), 52F), t, 0F, 4F), 0.02F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 22. two fingers to his eyes, and up at it; and it lets go
        l.add(new Take(GULL_LOOK - 6, LETFALL + 3, "glare", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(9.3, y + 2.9, 557.0), new Vec3(13.0, y + 3.7, 561.6), 58F), 0.015F, t), t -> List.of(ghost(t), rope("gull", t, 0.5)), Set.of()));
        // ---- 23. down it comes, side to side, onto a face
        l.add(new Take(LETFALL + 3, TOLD - 4, "ontheface", Size.WIDE, (c, k, t) -> Cam.punch(Cam.settle(u -> Cam.look(new Vec3(9.9, y + 2.4, 557.2), Rope.ticket(Math.min(u, ONFACE)).at().lerp(new Vec3(8.9, y + 2.3, 563.0), 0.5), 50F), t, 1.6F, 0.6F), t, ONFACE, 6F), t -> List.of(rope("bouncerW", t, 0.75)), Set.of()));
        // ---- 24. at the rope, from the doors' side: "See? I told you."
        l.add(new Take(TOLD - 4, ENTER + 2, "told", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(14.0, y + 2.1, 564.95), him(t).add(0, -0.2, 0), 54F), 0.2 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 25. over the rope to the open door
        l.add(new Take(ENTER + 2, CLOSEIT - 5, "sill", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(15.2, y + 2.3, 556.2), new Vec3(12.6, y + 1.9, 564.2), 52F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 26. from inside the door, over the trumpeter's hat: "Wait, wait. Close it. ...I'm making an ENTRANCE."
        l.add(new Take(CLOSEIT - 5, DOORSHUT - 9, "closeit", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(11.2, y + 2.05, 567.9), him(CLOSEIT + 20).add(0.05, -0.3, 0), 46F), 0.3 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of("rope:trumpeter")));
        // ---- 27. shut. Out front, by himself, between the two of them: he gets ready. Still, and symmetrical
        l.add(new Take(DOORSHUT - 9, ROOM, "ready", Size.WIDE, (c, k, t) -> Cam.push(Cam.look(new Vec3(13.55, y + 1.9, 555.2), new Vec3(13.55, y + 1.9, 564.0), 54F), 0.6 * Cam.ease(k)), t -> List.of(ghostMid(t), rope("bouncerW", t, 0.8), rope("bouncerE", t, 0.8)), Set.of()));
    }

    // ================================================================== Act IV: the party (Room; docs/FINALE.md §9)

    /** A shot's grade (the engine's Grade, eased by Envelopes): how much vignette and wash, and their colours. */
    public record Grading(float vignette, int vignetteColor, float wash, int washColor) {}

    /**
     * (2026-12-21, after BBS2's per-shot grading) the bar: turned down by the lady Papons, the room goes cold round him (a blue vignette
     * closing in, a cold wash) until Ignis's hand lands on his back; from "You haven't changed" to the clink, warm.
     */
    public static Grading grade(float t) {
        float cold = com.groid.cine.perform.Envelope.of(SLUMP - 6, CLAP + 6, 24, 8).at(t);
        float warm = com.groid.cine.perform.Envelope.of(CHANGED - 10, CLINK + 30, 30, 30).at(t);
        if (t < ROOM) return early(t);
        if (cold > 0) return new Grading(0.55F * cold, 0x0A1428, 0.10F * cold, 0x3050A0);
        if (warm > 0) return new Grading(0.25F * warm, 0x2A1004, 0.07F * warm, 0xFFA040);
        return new Grading(0, 0, 0, 0);
    }

    /**
     * (2026-12-22) Acts I to III graded beat by beat, lightly: candle warmth at the wake; cold as the photo wakes, until he is out; a
     * dark edge closing in on "I'm dead", on the ticket he was not sent and in the van; the night road blue; the venue's bulbs warm.
     */
    private static Grading early(float t) {
        float wake = com.groid.cine.perform.Envelope.of(OPEN, GLOW, 60, 14).at(t), haunt = com.groid.cine.perform.Envelope.of(GLOW, POP + 6, 14, 10).at(t);
        float low = Math.max(Math.max(com.groid.cine.perform.Envelope.of(DEAD - 8, FANTASTIC, 16, 8).at(t), com.groid.cine.perform.Envelope.of(FLICK + 26, FLEE, 12, 8).at(t)),
                com.groid.cine.perform.Envelope.of(BOARD + 8, START, 20, 14).at(t));
        float road = com.groid.cine.perform.Envelope.of(ROAD, REVEAL, 40, 40).at(t), venue = com.groid.cine.perform.Envelope.of(REVEAL + 10, ROOM, 50, 1).at(t);
        float edge = 0.22F * wake + 0.42F * haunt + 0.45F * low + 0.25F * road + 0.2F * venue;
        if (haunt > 0.5F || low > 0.05F) return new Grading(edge, 0x061024, 0.05F * Math.max(haunt, low), 0x3868B8);
        if (wake > 0) return new Grading(edge, 0x1C0C04, 0.05F * wake, 0xFFA048);
        if (road > venue) return new Grading(edge, 0x060C20, 0.04F * road, 0x4060B0);
        return new Grading(edge, 0x140A06, 0.04F * venue, 0xFFB060);
    }

    static Shot look(double x, double y, double z, Vec3 at, float fov, float t) { return Cam.drift(Cam.look(new Vec3(x, y, z), at, fov), 0.012F, t); }

    /**
     * (2026-12-21, the user: "very very flat and stiff") an operated shot, never locked off: over the take the eye travels a few degrees
     * round its subject on a curved track and in a little, eased, centred on the take's middle (where the critic measures, so the framing
     * there is the one written), its side picked by where the camera stands.
     */
    static Shot live(double x, double y, double z, Vec3 at, float fov, float k, float t) {
        Vec3 d = new Vec3(x, y, z).subtract(at);
        double side = (((int) Math.floor(x * 7 + z * 3)) & 1) == 0 ? 1 : -1;
        double e = Cam.ease(k) - 0.5, ang = Math.toRadians(7.0 * side * e), c = Math.cos(ang), sn = Math.sin(ang);
        Vec3 r = new Vec3(d.x * c - d.z * sn, d.y, d.x * sn + d.z * c).scale(1.0 - 0.07 * e);
        return Cam.drift(Cam.look(at.add(r), at, fov), 0.012F, t);
    }

    /** Where "sorry" and "delicious" are filmed from: in front of his face as he leans out of his window, looking back at the porkchop. */
    private static final Vec3 SORRY_CAM = new Vec3(15.3, 65.8, FinaleSet.Z_PIG + 8.6);

    private static List<Take> all;

    private static synchronized List<Take> all() { return all == null ? all = takes() : all; }

    /** What the camera sees at {@code t}. */
    static Shot shot(float t) {
        Take k = all().get(index(t));
        return k.fn().at(null, (t - k.from()) / (k.to() - k.from()), t);
    }

    /** Which take films {@code t}. */
    public static int index(float t) {
        List<Take> l = all();
        int lo = 0, hi = l.size() - 1;
        while (lo < hi) { int mid = (lo + hi + 1) >>> 1; if (l.get(mid).from() <= t) lo = mid; else hi = mid - 1; }
        return lo;
    }

    /** The take on at a time. */
    public static String name(float t) { return all().get(index(t)).name(); }

    /** The cut nearest to {@code t}, within {@code reach} ticks of it; else {@code t}. */
    public static float nearest(float t, float reach) {
        int i = index(t);
        float a = all().get(i).from(), b = all().get(i).to(), n = t - a < b - t ? a : b;
        return Math.abs(n - t) <= reach ? n : t;
    }

    /** A take's lines of sight, {eye, subject} a few times over it, and last {(first tick, last tick, 0)}: {@link com.groid.papon.finale.Room} keeps the crowd out of them. */
    public static List<Vec3[]> lines(int n) {
        Take k = all().get(n);
        List<Vec3[]> out = new java.util.ArrayList<>();
        for (int s = 0; s <= 4; s++) {
            float t = k.from() + (k.to() - 0.5F - k.from()) * s / 4F;
            Vec3 eye = k.fn().at(null, (t - k.from()) / (k.to() - k.from()), t).eye();
            List<Mark> m = k.marks().apply(t);
            if (m.isEmpty()) out.add(new Vec3[]{eye, eye});
            for (Mark q : m) out.add(new Vec3[]{eye, q.at()});
        }
        out.add(new Vec3[]{new Vec3(k.from(), k.to() - 0.5, 0)});
        return out;
    }

    /** How black the screen is at {@code time} (the opening's black and the fade out at the end), 0..1. */
    public static float black(float time) {
        return Math.max(1F - Cam.ramp(time, OPEN, OPEN + FADE_UP), Cam.ramp(time, FADE_OUT, FADE_OUT + FADE_T));
    }

    /** How much of the "3 Days Later" card shows, 0..1. */
    public static float card(float time) {
        return Cam.window(time, CARD_IN, CARD_IN + 18, CARD_OUT - 18, CARD_OUT);
    }

    /** How much of the pack's title shows over the still picture, 0..1 (it goes with the picture, to black). */
    public static float logo(float time) {
        float k = Cam.ramp(time, LOGO, LOGO + LOGO_T);
        return time < FADE_OUT + FADE_T ? k * k * (3 - 2 * k) : 0;
    }

    /** How much of the last words shows, on the black, 0..1. */
    public static float thanks(float time) { return Cam.window(time, THANKS, THANKS + THANKS_T, THANKS_OUT, THANKS_OUT + THANKS_T); }

    /** The takes as the engine's storyboard (the client adds the cues, the card and the props: OfrendaScript). */
    /**
     * The takes as the engine's board, every shot exact and free: the camera is placed where the take says on every frame, never eased
     * after it, moved round a wall or nearer (the engine's defaults for scripted shots: in game they tightened and swung the framings the
     * simulator had checked).
     */
    public static Storyboard board() {
        Storyboard sb = new Storyboard() {
            @Override
            public Shot shot(SceneCtx c) {
                Shot s = super.shot(c);
                return s == null ? null : s.asExact();
            }

            @Override
            public Shot frameShot(SceneCtx c, float partial) {
                Shot s = preview(c, c.time(partial));
                return s == null ? null : s.asExact();
            }
        };
        for (Take t : takes()) sb.shot(t.from(), t.to(), t.name(), t.fn());
        return sb;
    }
}
