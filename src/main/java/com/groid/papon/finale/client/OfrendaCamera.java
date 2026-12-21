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
    public enum Size { WIDE, MEDIUM, CLOSE, EXTREME, INSERT, SKY }

    /** Something a take must show: who it is (the simulator knows their bodies: ghost, van, ticket, altar, photo, mourner:NAME) and where. */
    public record Mark(String who, Vec3 at) {}

    /** A shot: when, its name, its framing, the camera, what it must show at a time, and whose bodies the camera may see through. */
    public record Take(int from, int to, String name, Size size, Storyboard.ShotFn fn, Function<Float, List<Mark>> marks, Set<String> seeThrough) {
        public Shot at(float time) {
            float k = Mth.clamp((time - from) / Math.max(1F, to - from), 0F, 1F);
            return fn.at(null, k, time);
        }
    }

    private static Mark ghost(float t) { return new Mark("ghost", OfrendaBlocking.face(t)); }

    private static Mark ghostMid(float t) { return new Mark("ghost", OfrendaBlocking.middle(t)); }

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
        l.add(new Take(PORTRAIT_END, PLATE_PLACE - 10, "mourners", Size.WIDE, (c, k, t) -> Cam.drift(Cam.between(
                Cam.look(new Vec3(-0.6, 67.4, 17.6), new Vec3(4.4, 64.9, 9.4), 52F),
                Cam.look(new Vec3(1.7, 65.6, 15.9), new Vec3(4.7, 65.0, 9.0), 48F), k), 0.06F, t),
                t -> List.of(altar(), mourner(Mourner.FLAG, t), mourner(Mourner.BIG, t)), Set.of()));
        // ---- the offerings laid down: low, the plate's bearer on the right third, the marigold coming into the left of frame
        l.add(new Take(PLATE_PLACE - 10, SNACK + 9, "offerings", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(1.15, 66.35, 7.6),
                new Vec3(1.45, 66.05, 7.85), chest(Mourner.PLATE, t).lerp(chest(Mourner.FLOWER, t), 0.4).add(0, 0.1, 0), Cam.ease(k), 42F), 0.025F, t),
                t -> List.of(face(Mourner.PLATE, t), mourner(Mourner.FLOWER, t)), Set.of()));
        // ---- the small one's HONK, the plate's one stuffing its face beside it: a two-shot from their level, the lens punching in on
        // the honk
        l.add(new Take(SNACK + 9, SNACK + SNACK_T + 1, "honk", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(Cam.dolly(
                OfrendaBlocking.HONK_CAM.add(0, 1.2, 0), OfrendaBlocking.HONK_CAM.add(-0.15, 1.15, -0.25),
                chest(Mourner.SMALL, t).lerp(chest(Mourner.PLATE, t), 0.45).add(0, 0.15, 0), Cam.ease(k), 46F), t, HONK + 16, 7F), 0.025F, t),
                t -> List.of(face(Mourner.SMALL, t), face(Mourner.PLATE, t)), Set.of()));
        // ---- over the five's heads, down the road: the candles coming out of the dark, the camera following them in, a little late
        l.add(new Take(SNACK + SNACK_T + 1, W_FLOWER - 6, "procession", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(
                new Vec3(0.8, 66.75, 8.7).lerp(new Vec3(1.3, 66.45, 9.3), Cam.ease(Cam.k(u, SNACK + SNACK_T, W_FLOWER))),
                chest(Mourner.CANDLE4, u).lerp(chest(Mourner.CANDLE1, u), 0.5).add(0, -0.3, 0), 50F), t, 3F, 9F), 0.05F, t),
                t -> List.of(mourner(Mourner.CANDLE1, t), mourner(Mourner.CANDLE4, t)), Set.of()));
        // ---- the one-upping: the marigold's throws itself across the altar's step (low, tilted with it)...
        l.add(new Take(W_FLOWER - 6, W_BIG - 4, "drape", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dutch(Cam.dolly(new Vec3(1.55, 64.85, 8.35),
                new Vec3(1.8, 64.8, 8.45), chest(Mourner.FLOWER, t).add(0, -0.1, -0.3), Cam.ease(k), 46F), -6F), 0.04F, t),
                t -> List.of(mourner(Mourner.FLOWER, t)), Set.of()));
        // ...the big one howls on its knees, the small one windmills: from down low, looking up at the big one's despair
        l.add(new Take(W_BIG - 4, W_BACK - 4, "outdo", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(5.35, 64.95, 8.25), new Vec3(5.2, 64.9, 8.45),
                chest(Mourner.BIG, t).lerp(chest(Mourner.SMALL, t), 0.4).add(0, 0.25, 0), Cam.ease(k), 52F), 0.03F, t),
                t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- all twelve howling at the sky (the middle one leads the frame: the big one has had its shot): high, the camera arcing round them, shaking with it; one after another they stop dead
        l.add(new Take(W_BACK - 4, TRACK, "crescendo", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.bank(u -> Cam.look(
                new Vec3(0.2, 67.2, 9.2).lerp(new Vec3(0.9, 66.8, 7.4), Cam.ease(Cam.k(u, W_BACK - 4, TRACK))), new Vec3(4.9, 64.85, 10.6), 54F), t, 5F),
                0.03F + 0.05F * Cam.window(t, CRESCENDO, CRESCENDO + 10, NOTICE - 10, NOTICE), t),
                t -> List.of(mourner(Mourner.CANDLE1, t), mourner(Mourner.BIG, t), mourner(Mourner.FLAG, t), mourner(Mourner.PLATE, t)), Set.of()));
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
        l.add(new Take(RISE, STUCK_LINE - 3, "rise", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(1.2, 65.2, 11.0), new Vec3(1.7, 65.25, 10.3),
                PHOTO_MID.add(0, 0.35, 0.4), Cam.ease(k), 50F), 0.02F, t), t -> List.of(photo()), Set.of("ghost")));
        // ---- "One moment, please! ...I am making an ENTRANCE!": a close-up from a little below, him on the left third looking into
        // the room he is talking to, their hats soft in the foreground
        l.add(new Take(STUCK_LINE - 3, POP, "stuck", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.push(
                Frame.on(OfrendaBlocking.face(u), 0F).height(1.55).angle(-24).tilt(9).place(-0.3F, 0.12F).fov(42).shot(),
                0.35 * Cam.ease(Cam.k(u, STUCK_LINE, POP))), t, 5F, 3F), 0.02F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- POP: out like a cork in a blast of light, over their heads, up past the roof, round against the moon: one shot from the
        // road, the camera whipping after him, lagging, leaning into the turn
        l.add(new Take(POP, LAND - 3, "pop", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.bank(u -> {
            Vec3 aim = new Vec3(4.5, 65.6, 8.2).lerp(OfrendaBlocking.middle(u), ramp(u, POP + 2, POP + 10));
            return Cam.look(new Vec3(3.9, 65.0, 21.5).lerp(new Vec3(4.6, 64.8, 19.0), Cam.ease(Cam.k(u, POP, LAND))), aim,
                    Mth.lerp(ramp(u, POP, POP + 16), 42F, 54F));
        }, t, 6F).withCut(false), 0.02F + 0.12F * (1 - ramp(t, POP, POP + 14)), t), t -> List.of(t < POP + 4 ? photo() : ghostMid(t)), Set.of("ghost")));
        // ---- TA-DA. Low, heroic, dead centre; the camera creeps in on him while he holds it. Crickets. Only his eyes move
        l.add(new Take(LAND - 3, HUSH + 32, "tada", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(
                Frame.on(OfrendaBlocking.face(LAND), 0F).height(3.7).angle(0).tilt(14).place(0F, 0.02F).fov(42).shot(), 0.7 * Cam.ease(k)), 0.015F, t),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- them, from where he is, over his shoulder: not one of them has moved
        l.add(new Take(HUSH + 32, TADA2 - 10, "gawk", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(4.7, 66.2, 9.8),
                new Vec3(4.95, 64.85, 12.4), 50F), 0.02F, t),
                t -> List.of(face(Mourner.CANDLE1, t), face(Mourner.CANDLE2, t), face(Mourner.CANDLE3, t)), Set.of("ghost")));
        // ---- ...the brows; a second, smaller "ta-da?": closer, on the right third now, a little from above (smaller)
        l.add(new Take(TADA2 - 10, SHOCK - 2, "tada2", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(
                Frame.on(OfrendaBlocking.face(TADA2), 0F).height(2.5).angle(18).tilt(-6).place(0.25F, 0.02F).fov(42).shot(), 0.25 * Cam.ease(k)), 0.015F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- all twelve scream at once; the small one into the big one's arms: the camera jolted back with them
        l.add(new Take(SHOCK - 2, APPLAUSE - 5, "shock", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.punch(Cam.push(Cam.look(new Vec3(1.6, 67.1, 15.6),
                new Vec3(5.0, 65.1, 10.6), 62F), -0.8 * Cam.ease(Cam.k(t, SHOCK, SHOCK + 10))), t, SHOCK, -8F),
                0.02F + 0.1F * Cam.window(t, SHOCK, SHOCK + 2, SHOCK + 8, SHOCK + 22), t),
                t -> List.of(ghostMid(t), mourner(Mourner.SMALL, t), mourner(Mourner.FLAG, t), mourner(Mourner.CANDLE1, t)), Set.of()));
        // ---- the screaming is an ovation: "Oh, thank you! Thank you! Please... no applause.": the camera arcs round him as he basks
        l.add(new Take(APPLAUSE - 5, BOW, "applause", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.follow(u -> Frame.on(OfrendaBlocking.face(u), 0F)
                .height(2.5).angle(Mth.lerp(Cam.ease(Cam.k(u, APPLAUSE - 5, BOW)), 30F, 8F)).tilt(7).place(-0.22F, 0.0F).fov(42).shot(), t, 4F, 2F),
                0.015F, t), t -> List.of(ghost(t)), Set.of()));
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
        l.add(new Take(DEAD - 8, SWOOP2 + 9, "dead", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(Cam.dolly(by(DEAD + 6, 3.4, -0.35, 2.05),
                by(DEAD + 6, 2.85, -0.25, 2.1), OfrendaBlocking.face(t).add(0, -0.12, 0), Cam.ease(Cam.k(t, DEAD - 8, FANTASTIC)), 42F), t, FANTASTIC + 2, 5F), 0.015F, t),
                t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- "A candle? For ME? Oh... you shouldn't have!": the two of them nose to nose, side on
        l.add(new Take(SWOOP2 + 9, WISH - 2, "candle", Size.MEDIUM, (c, k, t) -> {
            Vec3 him = OfrendaBlocking.face(CANDLE + 4), fan = OfrendaBlocking.eyes(OfrendaBlocking.CANDLE_FAN, CANDLE + 4);
            Vec3 mid = him.lerp(fan, 0.5).add(0, -0.15, 0);
            return Cam.drift(Cam.dolly(new Vec3(9.9, 66.2, 9.7), new Vec3(9.45, 66.05, 9.95), mid, Cam.ease(k), 50F), 0.02F, t);
        },
                t -> List.of(ghostMid(t), face(OfrendaBlocking.CANDLE_FAN, t)), Set.of("mourners")));
        // ---- the wish, the breath, out: an extreme close-up, creeping in
        l.add(new Take(WISH - 2, BLOWN + 8, "wish", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(8.3, 65.95, 10.75), new Vec3(8.05, 65.95, 10.82),
                OfrendaBlocking.CANDLE_SPOT.add(0.35, 1.75, 0.2), Cam.ease(k), 36F), 0.01F, t), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- it looks at the smoke. At him. And goes over: from down low with it, the camera dropping with the fall
        l.add(new Take(BLOWN + 8, CFAINT_LANDS + 4, "smoke", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(7.75, 65.35, 10.95),
                OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, CANDLE).at().add(-0.1, 0.8 - 0.3 * Cam.ease(Cam.k(t, CFAINT, CFAINT_LANDS)), 0), 44F), 0.015F, t),
                t -> List.of(face(OfrendaBlocking.CANDLE_FAN, t)), Set.of("ghost")));
        // ---- "It happens. I have that effect on people." To us: straight down the lens, the wink punched
        l.add(new Take(CFAINT_LANDS + 4, SPOT, "effect", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(Cam.dolly(by(EFFECT + 4, 3.3, -0.5, 2.2),
                by(EFFECT + 4, 2.95, -0.4, 2.12), OfrendaBlocking.face(t).add(0, -0.15, 0), Cam.ease(k), 42F), t, WINK_AT, 4F), 0.015F, t),
                t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- the glint on the altar: "Oh? A ticket... for me?"; he glides over and calls it up out of itself
        l.add(new Take(SPOT, READ - 2, "spot", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.dolly(new Vec3(7.8, 66.2, 8.35), new Vec3(7.5, 66.1, 8.35),
                OfrendaBlocking.middle(u).add(-0.2, 0.1, -0.25), Cam.ease(Cam.k(u, SPOT, READ - 2)), 46F), t, 0F, 4F), 0.02F, t), t -> List.of(ghostMid(t)), Set.of("mourners")));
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
                    OfrendaBlocking.face(t).add(0, -0.1 - 0.12 * u + 0.42 * Cam.window(t, LATE + 6, LATE + 10, LATE + 29, LATE + 36), 0),
                    Mth.lerp(v, Mth.lerp(u, 46F, 38F), 34F));
            return Cam.handheld(Cam.dutch(s, -7F * u), 0.005F + 0.05F * ramp(t, LATE, LATE + 4), t);
        }, t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- "The keys, the keys... where are the KEYS?!": dead still, him darting about in it
        l.add(new Take(KEYS - 2, REMEMBER + 2, "keys", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(4.6, 65.5, 15.2), new Vec3(5.9, 65.45, 10.6), 44F), 0.012F, t),
                t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ---- "...Ah. Right. So generous of me... So STUPID.": close on his face
        l.add(new Take(REMEMBER + 2, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.dolly(by(REMEMBER + 2, 3.3, -0.85, 2.15), by(REMEMBER + 2, 2.8, -0.65, 2.1),
                OfrendaBlocking.face(t).add(0, -0.15, 0), Cam.ease(k), 42F), 0.015F, t), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(10.6, 65.8, 18.0),
                OfrendaBlocking.middle(u), 48F), t, 0F, 4F), 0.03F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. the empty lot where the van was, him at its edge: a look, the flourish, and its ghost squashes up out of soul fire
        l.add(new Take(VAN_LOOK, WALK + 16, "vanlook", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(19.2, 66.3, 12.2), new Vec3(18.8, 66.2, 11.6),
                new Vec3(12.9, 64.9, 6.2), Cam.ease(k), 56F), 0.03F, t), t -> List.of(ghostMid(t), new Mark("van", OfrendaBlocking.van(VAN_LOOK).local(0, 0.9, 0))), Set.of()));
        // ---- 17. dead centre on the van's nose: round it to the driver's door, he opens it and climbs in behind the wheel
        // high over the driver's side (2026-12-17: level with him, he hid the door): from up here the door swings out clear of him and he drops in
        l.add(new Take(WALK + 16, BOARD + 8, "door", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(21.6, 70.0, 11.8), new Vec3(15.3, 64.7, 4.6), 58F), 0.03F, t),
                t -> List.of(ghostMid(t), van(t)), Set.of("ghost", "van")));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through his window
        l.add(new Take(BOARD + 8, START, "rental", Size.CLOSE, (c, k, t) -> {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            double q = 1 / v.scale();
            return Cam.drift(Cam.dolly(v.local(2.9 * q, 1.75 * q, 2.75 * q), v.local(2.75 * q, 1.72 * q, 2.6 * q), OfrendaBlocking.face(t).add(0, -0.32, 0), Cam.ease(k), 52F), 0.01F, t);
        }, t -> List.of(ghost(t)), Set.of("van")));
        // ---- 19. the engine turns over, the lamps come on
        l.add(new Take(START, DRIVE + 12, "lamps", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(9.9, 65.0, 12.9),
                OfrendaBlocking.van(u).local(0, 1.0, 0.4), 44F), t, 0F, 3F), 0.02F, t), t -> List.of(van(t)), Set.of()));
        // ---- the big one comes round, sits up, sees the van go by with him in it, and faints again
        l.add(new Take(DRIVE + 12, WAKE + 64, "wake", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(5.6, 64.75, 13.6), new Vec3(5.75, 64.72, 13.45),
                chest(Mourner.BIG, t).lerp(new Vec3(11.5, 64.9, 12.5), 0.3), Cam.ease(k), 52F), 0.015F, t), t -> List.of(mourner(Mourner.BIG, t)), Set.of()));
        // ---- 20. off down the road into the night: it comes past and away
        l.add(new Take(WAKE + 64, ROAD, "road", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(9.4, 65.5, 26.5),
                OfrendaBlocking.van(u).local(0, 0.9, 0), 50F), t, 0F, 4F), t -> List.of(van(t)), Set.of()));
        actTwo(l);
        actThree(l);
        actFour(l);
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
        l.add(new Take(ROAD, ROAD + 90, "moonroad", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(vn(u).local(-2.4, 4.6, -12.5 - 2 * Cam.k(u, ROAD, ROAD + 90)),
                vn(u).local(0, 1.0, 4).lerp(new Vec3(13.5, 92, 470), 0.12), 50F), t, 2F, 5F), t -> List.of(van(t)), Set.of()));
        // ---- 2. through the windscreen: grooving to the radio
        l.add(new Take(ROAD + 90, SINGALONG + 10, "groove", Size.CLOSE, (c, k, t) -> rideFace(t, 0.15, 1.62, 3.5 - 0.2 * k, 46F),
                t -> List.of(ghost(t)), inVan));
        // ---- 3. off the passenger side, in front: singing along, eyes shut, the van drifting
        l.add(new Take(SINGALONG + 10, PIG_SEEN - 26, "singalong", Size.MEDIUM, (c, k, t) -> ride(t, -1.7, 1.95, 3.6 + 0.3 * Cam.ease(k), 0.4, 1.35, 0.5, 54F),
                t -> List.of(ghostMid(t)), both));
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
        l.add(new Take(DELICIOUS - 2, PIG_RISE + 4, "delicious", Size.CLOSE, (c, k, t) -> Cam.look(SORRY_CAM, OfrendaBlocking.face(t).add(0, -0.1, 0), 44F),
                t -> List.of(ghost(t)), inVan));
        // ---- 9. the pig's ghost up out of the porkchop, over to the van and in through its passenger door
        l.add(new Take(PIG_RISE + 4, PIG_SIT + 4, "pigrise", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(6.0, 66.0, FinaleSet.Z_PIG - 0.5), Road.pigGhost(t).at().add(0, 0.4, 0)
                .lerp(vn(t).local(-0.5, 1.0, 0.6), 0.3), 50F), t -> List.of(pigGhost(t)), inVan));
        // ---- 10. through the windscreen, the two of them, the pig sat up beside him; he has not noticed. Off again
        l.add(new Take(PIG_SIT + 4, MIRROR + 4, "oblivious", Size.MEDIUM, (c, k, t) -> ride(t, -1.7, 1.95, 3.7, 0.1, 1.45, 0.5, 50F),
                t -> List.of(ghost(t), pigGhost(t)), inVan));
        // ---- 11. his rear-view mirror (framed as one): his seat empty, the pig's ghost beside it looking back at him
        l.add(new Take(MIRROR + 4, GORGEOUS - 4, "mirror", Size.MEDIUM, (c, k, t) -> Cam.look(cab(vn(t), -0.1, 1.6, 2.35),
                OfrendaBlocking.face(t).lerp(pigFace(t), 0.42), 72F), t -> List.of(ghost(t), pigGhost(t)), all));
        // ---- 12. "...Still gorgeous.": on him from the passenger side, through the glass
        l.add(new Take(GORGEOUS - 4, HONESTLY - 4, "gorgeous", Size.CLOSE, (c, k, t) -> rideFace(t, 2.3, 1.75, 2.15, 46F), t -> List.of(ghost(t)), both));
        // ---- 13. "Tell me honestly.": the two of them
        l.add(new Take(HONESTLY - 4, OINK - 6, "honestly", Size.MEDIUM, (c, k, t) -> ride(t, -0.1, 2.0, 4.0, -0.05, 1.5, 0.55, 50F),
                t -> List.of(ghost(t), pigGhost(t)), inVan));
        // ---- 14. its answer: an oink
        l.add(new Take(OINK - 6, IKNOW - 2, "oink", Size.MEDIUM, (c, k, t) -> {
            Shot s = Cam.look(cab(vn(t), -2.0, 1.7, 1.25), pigFace(t).lerp(pigGhost(t).at(), 0.3), 46F);
            return Cam.push(s, 0.15 * s.eye().distanceTo(s.lookAt()));
        },
                t -> List.of(pigGhost(t)), both));
        // ---- 15. "...I know."
        l.add(new Take(IKNOW - 2, IKNOW + 34, "iknow", Size.CLOSE, (c, k, t) -> rideFace(t, -0.5, 1.68, 3.0, 46F), t -> List.of(ghost(t)), both));
        // ---- 16. the two of them grooving to the radio: off the front quarter (the pig sits up between him and the passenger side)
        l.add(new Take(IKNOW + 34, HILL, "drive", Size.MEDIUM, (c, k, t) -> ride(t, -1.3, 2.3, 4.3 - 0.3 * k, -0.1, 1.45, 0.6, 54F),
                t -> List.of(ghostMid(t), pigGhost(t)), inVan));
        // ---- 20. the hill from its foot: the van crawling up it toward the venue's glow and searchlights over the crest
        l.add(new Take(HILL, ECTO - 4, "hill", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(8.0, 67.0, 352.0), vn(u).local(0, 1.0, 0).lerp(new Vec3(13.5, 90, 480), 0.3), 52F), t, 0F, 4F),
                t -> List.of(van(t)), Set.of()));
        // ---- 21. "Running a little low on ectoplasm...": patting the dash, the exhaust coughing green
        l.add(new Take(ECTO - 4, COMEON - 4, "ecto", Size.MEDIUM, (c, k, t) -> ride(t, 2.3, 2.0, -2.6, 0.4, 1.5, 0.6, 50F), t -> List.of(ghostMid(t)), both));
        // ---- 22. from the side, downhill: dead, rolling back; "Come on, come on..."
        l.add(new Take(COMEON - 4, RUMBLE + 8, "stall", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(3.0, 73.0, 414.5), vn(u).local(0, 1.0, 0), 48F), t, 0F, 5F),
                t -> List.of(van(t), ghost(t)), both));
        // ---- 23. (the stall shot held: "...I should have asked El Gigante for a ride.", his chin on the wheel)
        // ---- 24. the ground rumbles; the camera with it: "...Gigante?"
        l.add(new Take(RUMBLE + 8, HAND, "rumble", Size.CLOSE, (c, k, t) -> Cam.handheld(level(t, 2.2, -0.2, 1.5, 54F), 0.012F + 0.02F * ramp(t, RUMBLE + 8, HAND), t),
                t -> List.of(ghost(t)), both));
        // ---- 25. La Mano: out of the field behind the van, up over it: "NO NO NO, it was a JOKE!"
        l.add(new Take(HAND, GRAB - 4, "hand", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(t).at();
            return Cam.handheld(Cam.look(new Vec3(-3.0, FinaleSet.ground(v.z - 14) + 1.7, v.z - 14), v.add(6, 6.5, 0), 64F), 0.015F * (1 - ramp(t, HAND, HAND + 30)), t);
        }, t -> t < HAND + 14 ? List.of(van(t), ghost(t)) : List.of(van(t), ghost(t), hand(t)), both));
        // ---- 26. it takes the van and lifts it
        l.add(new Take(GRAB - 4, GRAB + LIFT_T, "grab", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(GRAB - 4).at();
            return Cam.follow(u -> Cam.look(new Vec3(v.x - 11, FinaleSet.ground(v.z - 6) + 1.6, v.z - 6), vn(u).local(0, 1.4, 0).add(0, 1.5, 0), 58F), t, 0F, 4F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 27. carried up over the hill, wide from the west: the arm wading through the hill, the venue's lights ahead
        l.add(new Take(GRAB + LIFT_T, SET, "carry", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(-17.0, 86.5, 428.0 + 30.0 * Cam.k(u, GRAB + LIFT_T, SET)),
                vn(u).local(0, 1.0, 0).lerp(FinaleSet.VENUE_DOORS.add(0, 8, 0), 0.15), 54F), t, 3F, 5F),
                t -> List.of(van(t), hand(t)), all));
        // ---- 28. set down on the crest; the hand lines up behind it, a finger cocked
        l.add(new Take(SET, FLING + 4, "aim", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(SET).at();
            return Cam.look(new Vec3(v.x - 13, v.y + 3.2, v.z - 6), v.add(0, 1.6, -3.5), 52F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 29. flicked: it shoots over the top at us and stops dead in front of the venue
        l.add(new Take(FLING + 4, STOP2 + 6, "fling", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(FinaleSet.ROAD_X + 4.5, FinaleSet.TOP + 1.4, FinaleSet.Z_STOP2 + 8), vn(u).local(0, 1.0, 0), 54F), t, 0F, 2F),
                t -> List.of(van(t)), Set.of()));
        // ---- 30. pressed flat, hair everywhere: "...Gracias, gordo."
        l.add(new Take(STOP2 + 6, REVEAL, "gracias", Size.CLOSE, (c, k, t) -> rideFace(t, 0.15, 1.6, 3.2, 44F), t -> List.of(ghost(t)), both));
        // ---- 31. he looks up: behind the van, the camera rising over it to the venue. "Now THAT... is a venue."
        l.add(new Take(REVEAL, COAST, "reveal", Size.WIDE, (c, k, t) -> {
            float u = Cam.ease(Cam.k(t, REVEAL, REVEAL + 70));
            OfrendaBlocking.Van v = vn(REVEAL);
            return Cam.look(cab(v, -1.4, 2.0 + 3.0 * u, -6.0 - 6.0 * u), cab(v, 0, 1.6, 2).lerp(FinaleSet.VENUE_DOORS.add(0, 7, 0), 0.3 + 0.35 * u), 52F);
        }, t -> List.of(venue(), van(t), ghost(t)), both));
        // ---- 32. into its lot, under the marquee's lights
        l.add(new Take(COAST, KEY_OFF + 4, "coast", Size.WIDE, (c, k, t) -> Cam.follow(u -> Cam.look(new Vec3(-4.0, 84.5, 552.0), vn(u).local(0, 1.0, 0).lerp(FinaleSet.VENUE_DOORS.add(0, 6, 0), 0.25), 50F), t, 0F, 4F),
                t -> List.of(van(t)), Set.of()));
    }

    // ================================================================== Act III: the line (Rope; docs/FINALE.md §7)

    /** One of the line's cast, at its chest (or {@code up} of its height). */
    private static Mark rope(String name, float t, double up) {
        Rope.Who w = Rope.who(name);
        Rope.Act a = w.act(t);
        return new Mark("rope:" + name, a.at().add(0, w.h() * a.size() * up, 0));
    }

    private static Mark rope(String name, float t) { return rope(name, t, 0.6); }

    private static Mark skyline() { return new Mark("skyline", Rope.SKYLINE.add(0, 0.8, 0)); }

    private static Vec3 him(float t) { return OfrendaBlocking.face(t); }

    private static Vec3 mid(float t) { return OfrendaBlocking.middle(t); }

    private static Vec3 at(String name, float t, double up) { return rope(name, t, up).at(); }

    private static int saidEnd(int at) {
        for (Said s : SAID) if (s.at() == at) return at + s.ticks();
        for (Line l : LINES) if (l.at() == at) return at + l.ticks();
        throw new IllegalArgumentException("no line at " + at);
    }

    private static void actThree(List<Take> l) {
        double y = Rope.Y;
        // ---- 1. between the two cars, low: the door opens and out he comes
        l.add(new Take(KEY_OFF + 4, LOOKS, "getout", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.dolly(new Vec3(16.5, y + 1.5, 545.2), new Vec3(16.35, y + 1.42, 544.8),
                mid(u), Cam.ease(Cam.k(u, KEY_OFF + 4, LOOKS)), 52F), t, 0F, 4F), 0.015F, t), t -> List.of(ghostMid(t), van(t)), Set.of("van")));
        // ---- 2. from beyond the Skyline: his face over it, gleaming; he turns back to his van
        l.add(new Take(LOOKS, PAT_ROOF - 8, "skyline", Size.WIDE, (c, k, t) -> Cam.drift(Cam.push(Cam.follow(u -> Cam.look(new Vec3(21.6, y + 1.7, 544.6),
                mid(u).lerp(Rope.SKYLINE.add(0, 0.7, 0), 0.35), 54F), t, 0F, 4F), 0.5 * Cam.ease(k)), 0.02F, t), t -> List.of(ghostMid(t), skyline()), Set.of()));
        // ---- 3. from over the van's roof: a pat on it. "Hm. It looks good on them."
        l.add(new Take(PAT_ROOF - 8, CHEER + 16, "roofpat", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(10.6, y + 3.9, 543.6), new Vec3(10.8, y + 3.8, 543.3),
                him(t).add(0, -0.4, 0).lerp(new Vec3(13.9, y + 2.6, 540.2), 0.3), Cam.ease(k), 46F), 0.015F, t), t -> List.of(ghost(t)), Set.of("van")));
        // ---- 4. the wide: a cheer inside, the line round the block; he turns to it and sets off
        l.add(new Take(CHEER + 16, THUMP + 80, "cheer", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.dolly(new Vec3(3.0, y + 9.5, 536.0), new Vec3(4.5, y + 9.0, 537.5),
                new Vec3(23.5, y + 1.2, 556.0).lerp(mid(u), 0.25), Cam.ease(Cam.k(u, CHEER + 16, THUMP + 80)), 56F), t, 0F, 5F), 0.04F, t), t -> List.of(ghostMid(t), rope("bouncerE", t), rope("slime", t)), Set.of("van")));
        // ---- 5. across the lot and along the front of the line to the rope, heads turning: "Excuse me. Pardon. Final boss, coming through."
        l.add(new Take(THUMP + 80, ARRIVE + 30, "vip", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.bank(u -> Cam.follow(v -> Cam.look(new Vec3(9.6, y + 2.3, 558.4), mid(v).add(0, -0.2, 0), 42F), u, 0F, 4F), t, 3F), 0.015F, t),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- 6. from the bouncers' side of the rope: the FINALE ticket held up to them
        l.add(new Take(ARRIVE + 30, GULL - 4, "showticket", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(Cam.look(new Vec3(12.8, y + 2.0, 565.4),
                him(t).lerp(Rope.ticketHeld(t), 0.3 * Cam.ramp(t, TICKET, TICKET + 10)), 48F), t, TICKET, 5F), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 7. a seagull: snatched, off with it. "...No. No, no, no..."
        l.add(new Take(GULL - 4, saidEnd(NONO) + 4, "gull", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(11.0, y + 5.2, 556.0),
                mid(u).lerp(at("gull", u, 0.5), 0.45), 56F), t, 0F, 1.5F), 0.01F, t), t -> List.of(ghostMid(t), rope("gull", t, 0.5)), Set.of()));
        // ---- 8. up on the marquee, pecking at it
        l.add(new Take(saidEnd(NONO) + 4, GENTLEMEN - 4, "perch", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(Rope.PERCH.add(-1.1, 0.35, -1.2),
                Rope.PERCH.add(0, 0.3, 0), 44F), 0.015F, t), t -> List.of(rope("gull", t, 0.5)), Set.of()));
        // ---- 9. "Gentlemen. Papon. The FINAL boss."
        l.add(new Take(GENTLEMEN - 4, LOOKAT + 2, "gentlemen", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(14.77, y + 1.47, 563.88), him(t).add(0, -0.1, 0), 46F), 0.25 * Cam.ease(k)), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 10. from behind him, low: the two of them look at each other, down at him, and to the back of the line
        l.add(new Take(LOOKAT + 2, FINALBOSS - 4, "bouncers", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(13.6, y + 1.1, 556.4),
                new Vec3(13.5, y + 2.4, 563.3), 64F), 0.015F, t), t -> List.of(rope("bouncerW", t, 0.85), rope("bouncerE", t, 0.85), ghostMid(t)), Set.of("ghost")));
        // ---- 11. "I am the FINAL. BOSS. Without me, there IS no finale!" "Do you know who I AM?!"
        l.add(new Take(FINALBOSS - 4, SCRUFF, "ego", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(11.0, y + 1.5, 563.8), new Vec3(11.25, y + 1.5, 563.4),
                mid(t).lerp(at("bouncerE", t, 0.9), 0.4), Cam.ease(k), 50F), 0.015F, t), t -> List.of(ghost(t), rope("bouncerE", t, 0.85)), Set.of()));
        // ---- 12. up by the scruff, hanging from its fist
        l.add(new Take(SCRUFF, CARRY + 22, "scruff", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(15.0, y + 3.0, 553.0),
                at("bouncerE", u, 0.8).lerp(mid(u), 0.5), 56F), t, 0F, 3F), 0.02F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 13. high and wide: walked down the whole line, every head following
        l.add(new Take(CARRY + 22, DROP + 10, "haul", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(27.0, y + 8.0, 545.0),
                at("bouncerE", u, 0.8), 56F), t, 0F, 5F), 0.03F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 14. set down at the very back, behind the huge slime: "Fine. I will WAIT."
        l.add(new Take(DROP + 10, SIDLE - 4, "wait", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.look(new Vec3(29.6, y + 2.0, 548.9),
                mid(t).lerp(at("slime", t, 0.6), 0.2), 56F), 0.015F, t), t -> List.of(ghost(t), rope("slime", t, 0.6)), Set.of()));
        // ---- 15. three quarters behind him: a lean round it one way, it hops into his way; the other, it hops again; he pokes it
        l.add(new Take(SIDLE - 4, SPLIT + 4, "sidle", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(30.6, y + 2.8, 540.6),
                new Vec3(34.4, y + 1.4, 548.6), 56F), 0.02F, t), t -> List.of(ghostMid(t), rope("slime", t, 0.5)), Set.of()));
        // ---- 16. it splits in four, every one a place ahead of him
        l.add(new Take(SPLIT + 4, PERFECTO - 6, "split", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(Cam.look(new Vec3(29.2, y + 3.0, 546.4),
                new Vec3(33.8, y + 0.9, 549.0), 60F), t, SPLIT + 6, 6F), 0.015F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 17. "...Perfecto."
        l.add(new Take(PERFECTO - 6, CLAPS, "perfecto", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(31.0, y + 1.9, 549.0), him(t).add(0, -0.1, 0), 46F), 0.3 * Cam.ease(k)), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 18. the doors: the number ends in applause; a trumpeter out for air, mopping his brow; a double take
        l.add(new Take(CLAPS, DOUBLE + 8, "doors", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(16.4, y + 2.2, 558.6),
                at("trumpeter", u, 0.6).lerp(new Vec3(13.5, y + 2.4, 566.0), 0.25), 54F), t, 0F, 4F), 0.02F, t), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 19. "¿JEFE?! What are you doing out there? Get in here!"
        l.add(new Take(DOUBLE + 8, saidEnd(JEFE) + 2, "jefe", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(13.6, y + 1.5, 560.6),
                at("trumpeter", u, 0.7), 46F), t, 0F, 3F), 0.015F, t), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 20. at the back of the line, he perks up
        l.add(new Take(saidEnd(JEFE) + 2, BACKUP + 14, "perk", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.punch(Cam.look(new Vec3(31.2, y + 2.9, 549.4), him(t).add(0, -0.1, 0), 48F), t, saidEnd(JEFE) + 8, 5F), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 21. high and wide: back up the line past all of them, chin up
        l.add(new Take(BACKUP + 14, GULL_LOOK - 6, "upline", Size.WIDE, (c, k, t) -> Cam.drift(Cam.follow(u -> Cam.look(new Vec3(24.0, y + 7.5, 549.0),
                mid(u).lerp(FinaleSet.VENUE_DOORS.add(0, 1, 0), 0.2), 58F), t, 0F, 5F), 0.03F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 22. low, the two of them: a look up at the gull on the marquee, his ticket under its feet
        l.add(new Take(GULL_LOOK - 6, TOLD - 6, "glare", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(16.6, y + 5.0, 556.6),
                him(t).lerp(at("gull", t, 0.5), 0.4), 60F), 0.02F, t), t -> List.of(ghost(t), rope("gull", t, 0.5)), Set.of()));
        // ---- 23. at the rope, from the doors' side: "See? I told you."
        l.add(new Take(TOLD - 6, ENTER + 4, "told", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(15.4, y + 2.0, 565.3),
                him(t).add(0, -0.12, 0), 50F), 0.3 * Cam.ease(k)), 0.012F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 24. in he goes with the trumpeter; the doors swing shut on the line; the bouncers look at each other
        l.add(new Take(ENTER + 4, ROOM, "enter", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(13.5, y + 3.0, 550.5), new Vec3(13.5, y + 2.6, 552.5),
                new Vec3(13.5, y + 2.0, 565.0), Cam.ease(k), 56F), 0.02F, t), t -> List.of(ghostMid(t), rope("bouncerW", t), rope("bouncerE", t)), Set.of()));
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
        if (cold > 0) return new Grading(0.55F * cold, 0x0A1428, 0.10F * cold, 0x3050A0);
        if (warm > 0) return new Grading(0.25F * warm, 0x2A1004, 0.07F * warm, 0xFFA040);
        return new Grading(0, 0, 0, 0);
    }

    private static Shot look(double x, double y, double z, Vec3 at, float fov, float t) { return Cam.drift(Cam.look(new Vec3(x, y, z), at, fov), 0.012F, t); }

    /**
     * (2026-12-21, the user: "very very flat and stiff") an operated shot, never locked off: over the take the eye travels a few degrees
     * round its subject on a curved track and in a little, eased, centred on the take's middle (where the critic measures, so the framing
     * there is the one written), its side picked by where the camera stands.
     */
    private static Shot live(double x, double y, double z, Vec3 at, float fov, float k, float t) {
        Vec3 d = new Vec3(x, y, z).subtract(at);
        double side = (((int) Math.floor(x * 7 + z * 3)) & 1) == 0 ? 1 : -1;
        double e = Cam.ease(k) - 0.5, ang = Math.toRadians(7.0 * side * e), c = Math.cos(ang), sn = Math.sin(ang);
        Vec3 r = new Vec3(d.x * c - d.z * sn, d.y, d.x * sn + d.z * c).scale(1.0 - 0.07 * e);
        return Cam.drift(Cam.look(at.add(r), at, fov), 0.012F, t);
    }

    private static void actFour(List<Take> l) {
        double y = Room.Y;
        // ---- 1. inside the doors, the roar: "Listen to them. They LOVE me."
        l.add(new Take(ROOM, ROADIE, "love", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(13.6, y + 1.9, 574.2), him(t).add(0, -0.15, 0), 50F), 0.6 * Cam.ease(k)), 0.012F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 2. the reverse, over his shoulder: every back to him; on the stage a roadie has set down the mic stand. It bows.
        l.add(new Take(ROADIE, T_PAT - 6, "backs", Size.WIDE, (c, k, t) -> Cam.drift(Cam.look(new Vec3(12.6, y + 2.5, 567.3), Room.MIC.add(0, 0.6, 0), 60F), 0.012F, t),
                t -> List.of(rope("roadie", t, 0.6), ghostMid(t)), Set.of("ghost")));
        // ---- 3. the trumpeter pats his shoulder and jogs off backstage
        l.add(new Take(T_PAT - 6, WIDE4, "trumpat", Size.MEDIUM, (c, k, t) -> live(13.0, y + 2.0, 574.0, new Vec3(13.0, y + 1.4, 569.6), 56F, k, t),
                t -> t < T_PAT + 14 ? List.of(ghostMid(t), rope("trumpeter", t, 0.7)) : List.of(ghostMid(t)), Set.of()));
        // ---- 4. THE WIDE: the whole party at once, craning in from over the stage
        l.add(new Take(WIDE4, WRESTLE - 10, "wide", Size.WIDE, (c, k, t) -> Cam.drift(Cam.dolly(new Vec3(9.0, y + 12.5, 607.0), new Vec3(9.5, y + 10.0, 601.0),
                new Vec3(12.0, y + 0.5, 581.0), Cam.ease(k), 64F), 0.02F, t), t -> List.of(rope("enforcer", t, 0.5)), Set.of()));
        // ---- 5. the arm wrestle: a ring of the dead, coins down. "Ten on the big one!"
        l.add(new Take(WRESTLE - 10, KING - 4, "wrestle", Size.MEDIUM, (c, k, t) -> live(5.6, y + 2.5, 579.8, new Vec3(5.2, y + 1.7, 573.8), 58F, k, t),
                t -> List.of(rope("enforcer", t, 0.6), rope("helvar", t, 0.6), ghostMid(t)), Set.of("rope:knight1", "rope:knight2")));
        // ---- 6. the Enforcer looks across the room: "My king. Is it time?"
        l.add(new Take(KING - 4, FINGER - 2, "king", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(5.6, y + 3.1, 575.4), at("enforcer", t, 0.88), 50F), 0.3 * Cam.ease(k)), 0.012F, t),
                t -> List.of(rope("enforcer", t, 0.85)), Set.of()));
        // ---- 7. Ignis at the bar, his back to it all: one finger up
        l.add(new Take(FINGER - 2, SLAM - 2, "finger", Size.MEDIUM, (c, k, t) -> live(18.4, y + 3.0, 576.4, at("ignis", t, 0.7), 50F, k, t),
                t -> List.of(rope("ignis", t, 0.7)), Set.of()));
        // ---- 8. SLAM: Helvar's arm through the table
        l.add(new Take(SLAM - 2, ENTERED1 - 4, "slam", Size.WIDE, (c, k, t) -> Cam.shake(Cam.drift(Cam.punch(Cam.look(new Vec3(7.4, y + 2.2, 579.2), new Vec3(4.6, y + 1.2, 574.0), 60F), t, SLAM, 6F), 0.012F, t), t, SLAM, 0.55F, 7F),
                t -> List.of(rope("helvar", t, 0.5), rope("enforcer", t, 0.5)), Set.of("rope:knight2")));
        // ---- 9. on the wreck, Helvar takes out his ledger: "...Entered."
        l.add(new Take(ENTERED1 - 4, REBORN - 4, "entered", Size.CLOSE, (c, k, t) -> live(8.4, y + 1.9, 576.2, at("helvar", t, 0.75), 46F, k, t),
                t -> List.of(rope("helvar", t, 0.75)), Set.of()));
        // ---- 10. the tankard raised to him: "Hope you can be reborn in fire."
        l.add(new Take(REBORN - 4, PHOTO - 36, "toast", Size.MEDIUM, (c, k, t) -> live(4.0, y + 3.8, 579.0, new Vec3(4.2, y + 1.8, 574.0), 56F, k, t),
                t -> List.of(rope("enforcer", t, 0.8), rope("helvar", t, 0.75)), Set.of("rope:knight1")));
        // ---- 11. on round to the photo booth
        l.add(new Take(PHOTO - 36, SCAN - 4, "tobooth", Size.WIDE, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(4.2, y + 4.2, 578.6), mid(u), 56F), t, 1.4F, 0.62F), 0.02F, t),
                t -> List.of(ghostMid(t)), Set.of("rope:helvar")));
        // ---- 12. the Harbinger is the camera; everyone squeezes in front of its red eye: "Scanning."
        l.add(new Take(SCAN - 4, FLASH - 8, "scan", Size.WIDE, (c, k, t) -> live(-1.0, y + 2.6, 574.6, new Vec3(-6.0, y + 1.4, 570.4), 56F, k, t),
                t -> List.of(rope("harbinger", t, 0.6), rope("lich", t, 0.6)), Set.of()));
        // ---- 13. its eye's view: the flash, and him in the corner of the frame
        l.add(new Take(FLASH - 8, STRIP + 4, "flash", Size.MEDIUM, (c, k, t) -> Cam.shake(Cam.look(new Vec3(-6.2, y + 2.2, 573.2), new Vec3(-5.4, y + 1.1, 569.3), 52F), t, FLASH, 0.25F, 7F),
                t -> t < FLASH - 4 ? List.of(rope("lich", t, 0.6)) : List.of(rope("lich", t, 0.6), ghost(t)), Set.of("rope:harbinger")));
        // ---- 14. the strip of photos comes out: him in every frame
        l.add(new Take(STRIP + 4, SEEK - 8, "strip", Size.INSERT, (c, k, t) -> live(-3.0, y + 1.3, 567.4, Room.BOOTH.add(1.75, 0.8, 0.1), 34F, k, t),
                t -> List.of(), Set.of()));
        // ---- 15. hide and seek: the Obliterator counting at the wall; every kobold under the Twilight table
        l.add(new Take(SEEK - 8, TURN - 2, "count", Size.WIDE, (c, k, t) -> live(-2.6, y + 4.4, 588.6, new Vec3(-0.6, y + 1.0, 576.0), 60F, k, t),
                t -> List.of(rope("obliterator", t, 0.6)), Set.of()));
        // ---- 16. it turns round slowly: "I see all."
        l.add(new Take(TURN - 2, PASS, "seeall", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(2.9, y + 2.4, 572.4), at("obliterator", t, 0.8), 50F), 0.4 * Cam.ease(k)), 0.012F, t),
                t -> List.of(rope("obliterator", t, 0.8)), Set.of()));
        // ---- 17. under the table: four kobolds holding very still
        l.add(new Take(PASS, MARK - 4, "under", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(-3.3, y + 0.6, 580.2), new Vec3(-3.3, y + 0.45, 584.5), 60F),
                t -> List.of(rope("tkobold0", t, 0.5), rope("tkobold1", t, 0.5)), Set.of()));
        // ---- 18. it walks right past: "Marked. You will be found."
        l.add(new Take(MARK - 4, saidEnd(MARK) + 4, "marked", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(0.8, y + 2.4, 584.6), at("obliterator", u, 0.7), 32F), t, 1.4F, 0.62F), 0.015F, t),
                t -> List.of(rope("obliterator", t, 0.7)), Set.of()));
        // ---- 19. the fireplace: Maledictus hunched at the hearth: "So many winters... so cold."
        l.add(new Take(saidEnd(MARK) + 4, SHOUT - 4, "hearth", Size.MEDIUM, (c, k, t) -> live(-8.6, y + 2.1, 582.2, at("maledictus", t, 0.6).lerp(at("helvar", t, 0.6), 0.3), 54F, k, t),
                t -> List.of(rope("maledictus", t, 0.6)), Set.of()));
        // ---- 20. "Helvar!" and the cloak
        l.add(new Take(SHOUT - 4, QUEEN - 6, "cloak", Size.MEDIUM, (c, k, t) -> live(-3.2, y + 2.3, 580.4, at("maledictus", t, 0.7).lerp(at("helvar", t, 0.7), 0.5), 54F, k, t),
                t -> t < CLOAK + 24 ? List.of(rope("maledictus", t, 0.7), rope("helvar", t, 0.7)) : List.of(rope("maledictus", t, 0.7)), Set.of()));
        // ---- 21. the Snow Queen sits down beside him, and he gets up and moves to the other side of the fire
        l.add(new Take(QUEEN - 6, SCOOT + 34, "queen", Size.WIDE, (c, k, t) -> live(-3.0, y + 3.0, 583.8, new Vec3(-7.6, y + 1.3, 578.0), 58F, k, t),
                t -> List.of(rope("maledictus", t, 0.6), rope("queen", t, 0.6)), Set.of()));
        // ---- 22. the buffet: the Corpse Warlock reading two books, raising the roast chicken off its dish. It runs.
        l.add(new Take(SCOOT + 34, RUN + 30, "buffet", Size.WIDE, (c, k, t) -> live(-2.4, y + 2.6, 592.6, new Vec3(-7.4, y + 1.3, 590.2), 56F, k, t),
                t -> List.of(rope("warlock", t, 0.6)), Set.of()));
        // ---- 23. the barbecue on the Monstrosity's back: it shifts; every imp jumps; his skewer
        l.add(new Take(RUN + 30, SKEWER + 44, "barbecue", Size.WIDE, (c, k, t) -> live(-5.6, y + 2.4, 597.8, mid(t).lerp(Room.MONSTROSITY.add(0, 1.2, 0), 0.45), 56F, k, t),
                t -> List.of(ghostMid(t), rope("monstrosity", t, 0.5)), Set.of()));
        // ---- 24. the limbo: a broom across two Mutant Zombies' fists, the line going under
        l.add(new Take(SKEWER + 44, KNEEL - 4, "limbo", Size.WIDE, (c, k, t) -> live(16.0, y + 3.0, 588.0, new Vec3(13.0, y + 1.2, 595.6), 58F, k, t),
                t -> List.of(rope("limboW", t, 0.5), rope("limboE", t, 0.5)), Set.of()));
        // ---- 25. Azazel, arms folded, to Helvar: "They kneel. You stand."
        l.add(new Take(KNEEL - 4, LOWER - 4, "kneel", Size.MEDIUM, (c, k, t) -> live(17.2, y + 2.0, 589.0, at("azazel", t, 0.8).lerp(at("helvar", t, 0.8), 0.4), 48F, k, t),
                t -> List.of(rope("azazel", t, 0.8), rope("helvar", t, 0.8)), Set.of()));
        // ---- 26. the broom to the floor. He floats up, lies flat in the air, and drifts under it at ankle height
        l.add(new Take(LOWER - 4, ERUPT + 6, "underbroom", Size.MEDIUM, (c, k, t) -> Cam.shake(Cam.drift(Cam.settle(u -> Cam.look(new Vec3(13.4, y + 0.8, 588.4), mid(u).lerp(new Vec3(13.0, y + 0.4, 595.0), 0.5), 54F), t, 1.7F, 0.62F), 0.01F, t), t, ERUPT, 0.6F, 7F),
                t -> List.of(ghostMid(t), rope("limboW", t, 0.4)), Set.of()));
        // ---- 27. the room erupts; his bow. The only thing he wins all night.
        l.add(new Take(ERUPT + 6, ERUPT + 32, "limbobow", Size.MEDIUM, (c, k, t) -> live(11.4, y + 2.6, 594.0, him(t).add(0, -0.3, 0), 52F, k, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 28. Orion's conga, wings out, him clapping along: "..Am Free.."
        l.add(new Take(ERUPT + 32, SIROK2 - 6, "conga", Size.WIDE, (c, k, t) -> look(4.2, y + 3.2, 590.0, new Vec3(13.0, y + 1.2, 595.4), 60F, t),
                t -> List.of(rope("orion", t, 0.6), ghostMid(t)), Set.of()));
        // ---- 29. Sirok up in the middle of it; everyone steps over it
        l.add(new Take(SIROK2 - 6, PUNCH - 10, "sirok", Size.MEDIUM, (c, k, t) -> live(15.6, y + 3.0, 588.0, Room.sirok2().add(0, 1.4, 0), 44F, k, t),
                t -> List.of(new Mark("rope:sirok", Room.sirok2().add(0, 1.2, 0))), Set.of("rope:knight1", "rope:knight2", "rope:orion")));
        // ---- 30. the punch bowl: Paimon guards it as he guards a door. "None pass. Not while one grain of me remains!"
        l.add(new Take(PUNCH - 10, CORK - 2, "punch", Size.MEDIUM, (c, k, t) -> live(25.8, y + 2.2, 592.6, at("paimon", t, 0.7), 50F, k, t),
                t -> List.of(rope("paimon", t, 0.7)), Set.of()));
        // ---- 31. the cork; he bursts: "The dust... it will not hold! I am coming... apart!"
        l.add(new Take(CORK - 2, STONES - 4, "cork", Size.WIDE, (c, k, t) -> Cam.shake(Cam.drift(Cam.punch(Cam.look(new Vec3(21.6, y + 2.6, 584.2), new Vec3(25.6, y + 1.4, 587.0), 56F), t, CORK, 5F), 0.012F, t), t, CORK, 0.35F, 7F),
                t -> List.of(rope("paimon", t, 0.4)), Set.of()));
        // ---- 32. Azazel looks at the dust at his feet, then up at the stage: "Every stone in this room is mine..."
        l.add(new Take(STONES - 4, PAID - 4, "stones", Size.MEDIUM, (c, k, t) -> live(20.4, y + 2.2, 588.6, at("azazel", t, 0.8), 46F, k, t),
                t -> List.of(rope("azazel", t, 0.8)), Set.of()));
        // ---- 33. the Leviathan's eye is open; Scylla turns to the whole room: "It sleeps because I paid."
        l.add(new Take(PAID - 4, SHUSH + 10, "paid", Size.MEDIUM, (c, k, t) -> live(26.4, y + 2.4, 579.0, at("scylla", t, 0.75), 50F, k, t),
                t -> List.of(rope("scylla", t, 0.75)), Set.of()));
        // ---- 34. the whole party in whispers; the Warden in earmuffs, a thumbs up; him floating on tiptoe
        l.add(new Take(SHUSH + 10, TIPTOE + 60, "hush", Size.WIDE, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(22.6, y + 4.0, 594.6), mid(u).lerp(at("warden", u, 0.6), 0.4), 58F), t, 1.4F, 0.62F), 0.015F, t),
                t -> List.of(rope("warden", t, 0.6), ghostMid(t)), Set.of("ghost", "ghost:wings")));
        // ---- 35. to the bar
        l.add(new Take(TIPTOE + 60, BAR + 6, "tobar", Size.WIDE, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(21.2, y + 2.8, 579.0), mid(u), 56F), t, 1.4F, 0.62F), 0.015F, t),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- 36. from behind the bar: "Something STRONG."
        l.add(new Take(BAR + 6, ICE - 4, "strong", Size.MEDIUM, (c, k, t) -> live(23.6, y + 2.3, 568.1, him(t).add(0, -0.2, 0), 50F, k, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 37. the ice out of the Yeti's fur; a Kraken's tentacle out of the sink with a bottle
        l.add(new Take(ICE - 4, JARRITO - 8, "ice", Size.WIDE, (c, k, t) -> live(21.6, y + 2.8, 574.6, new Vec3(22.4, y + 1.4, 568.8), 62F, k, t),
                t -> List.of(rope("bartender", t, 0.6), new Mark("rope:kraken", new Vec3(20.6, y + 1.2, 568.6))), Set.of()));
        // ---- 38. the yellow Jarrito: the twitch, the slaps, the blow
        l.add(new Take(JARRITO - 8, ENTERED2 - 4, "jarrito", Size.CLOSE, (c, k, t) -> live(23.6, y + 1.8, 569.4, him(t).add(0, -0.35, 0).lerp(Room.HIS_SPOT, 0.35), 48F, k, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 39. at the end of the bar, the pen moves: "...Entered."
        l.add(new Take(ENTERED2 - 4, HOLA - 8, "tab", Size.MEDIUM, (c, k, t) -> live(30.2, y + 2.0, 574.9, at("helvar", t, 0.7), 46F, k, t),
                t -> List.of(rope("helvar", t, 0.7)), Set.of()));
        // ---- 40. the muchachas: "Hola, muchachas..."
        l.add(new Take(HOLA - 8, PAT_HAND + 30, "hola", Size.MEDIUM, (c, k, t) -> live(26.8, y + 2.2, 568.3, new Vec3(26.4, y + 1.6, 571.8), 54F, k, t),
                t -> List.of(ghost(t), rope("girl1", t, 0.6)), Set.of()));
        // ---- 41. the conga comes past; Orion holds out an arm to each, and off they go
        l.add(new Take(PAT_HAND + 30, CHOMP - 12, "taken", Size.MEDIUM, (c, k, t) -> look(24.0, y + 3.4, 568.6, new Vec3(26.4, y + 1.2, 573.0), 58F, t),
                t -> List.of(ghostMid(t), rope("orion", t, 0.6)), Set.of()));
        // ---- 42. behind him, Sirok swallows the chicken in one bite
        l.add(new Take(CHOMP - 12, ONEDANCE - 4, "chomp", Size.WIDE, (c, k, t) -> look(26.2, y + 2.6, 569.2, new Vec3(20.5, y + 1.4, 577.4), 58F, t),
                t -> List.of(new Mark("rope:sirok", Room.SIROK3.add(0, 1.2, 0)), ghostMid(t)), Set.of()));
        // ---- 43. folded onto the bar: "...and I cannot get ONE dance."
        l.add(new Take(ONEDANCE - 4, CLAP - 4, "onedance", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.push(Cam.look(new Vec3(25.6, y + 1.3, 569.6), him(t).add(0, -0.3, 0), 46F), 0.3 * Cam.ease(k)), 0.01F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 44. a clap on the back that does not go through: Ignis. Two fingers up; two drinks
        l.add(new Take(CLAP - 4, SOULFIRE - 4, "ignis", Size.MEDIUM, (c, k, t) -> Cam.shake(live(24.3, y + 2.6, 568.2, new Vec3(24.3, y + 2.0, 572.0), 56F, k, t), t, CLAP, 0.3F, 7F),
                t -> List.of(ghost(t), rope("ignis", t, 0.7)), Set.of()));
        // ---- 45. his hand through his glass; the blue soul fire round it; it holds
        l.add(new Take(SOULFIRE - 4, CHANGED - 4, "soulfire", Size.CLOSE, (c, k, t) -> live(24.4, y + 1.8, 569.4, Room.HIS_SPOT.add(0, 0.4, 0).lerp(him(t), 0.3), 44F, k, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 46. "You haven't changed, have you?"
        l.add(new Take(CHANGED - 4, WHYSTART - 6, "changed", Size.CLOSE, (c, k, t) -> live(22.2, y + 2.9, 568.6, at("ignis", t, 0.86), 44F, k, t),
                t -> List.of(rope("ignis", t, 0.86)), Set.of()));
        // ---- 47. "Ten thousand years, amigo. Why start now?"
        l.add(new Take(WHYSTART - 6, NOTABLE - 20, "whystart", Size.CLOSE, (c, k, t) -> live(26.6, y + 2.1, 568.8, him(t).add(0, -0.1, 0), 44F, k, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 48. the two of them and their drinks: "For the record... you were VERY notable." Ignis laughs
        l.add(new Take(NOTABLE - 20, CLINK - 8, "notable", Size.MEDIUM, (c, k, t) -> live(23.6, y + 2.6, 567.6, new Vec3(24.4, y + 1.9, 572.0), 50F, k, t),
                t -> List.of(ghost(t), rope("ignis", t, 0.8)), Set.of()));
        // ---- 49. the clink: a puff of blue fire off the glasses
        l.add(new Take(CLINK - 8, ENTERED3 - 4, "clink", Size.CLOSE, (c, k, t) -> Cam.drift(Cam.punch(Cam.look(new Vec3(24.0, y + 2.1, 569.2), new Vec3(24.4, y + 1.9, 571.6), 34F), t, CLINK, 3F), 0.01F, t),
                t -> List.of(ghost(t), rope("ignis", t, 0.7)), Set.of()));
        // ---- 50. the bar cheers; at the end of it, the pen moves: "...Entered."
        l.add(new Take(ENTERED3 - 4, WINDOW4 - 6, "round", Size.MEDIUM, (c, k, t) -> live(30.2, y + 2.4, 575.4, at("helvar", t, 0.7).lerp(him(t), 0.25), 52F, k, t),
                t -> List.of(rope("helvar", t, 0.7)), Set.of()));
        // ---- 51. the window behind the bar: two faces at the glass, the has-beens, not let in. A scream nobody turns round for
        l.add(new Take(WINDOW4 - 6, BECKON - 4, "window", Size.MEDIUM, (c, k, t) -> live(25.0, y + 2.1, 568.9, new Vec3(25.6, y + 1.9, 565.0), 58F, k, t),
                t -> List.of(rope("cavedweller", t, 0.7), rope("fogman", t, 0.7)), Set.of()));
        // ---- 52. outside: they beckon to Nehemoth, and it steps out of the line to go with them
        l.add(new Take(BECKON - 4, BANDONLY - 4, "beckon", Size.WIDE, (c, k, t) -> live(31.0, y + 3.4, 559.0, new Vec3(25.4, y + 1.6, 564.4), 56F, k, t),
                t -> t < NEH_OUT - 30 ? List.of(rope("cavedweller", t, 0.6), rope("nehemoth", t, 0.6)) : List.of(rope("nehemoth", t, 0.6)), Set.of()));
        // ---- 53. the BAND ONLY door across the room; nervous voices behind it. Him and Ignis look at it, then at each other
        l.add(new Take(BANDONLY - 4, HOLDDRINK - 4, "bandonly", Size.MEDIUM, (c, k, t) -> look(23.0, y + 2.4, 569.0, Room.DOOR_BAND.add(0, 1.5, 0), 60F, t),
                t -> List.of(ghostMid(t), rope("ignis", t, 0.6)), Set.of()));
        // ---- 54. "Hold my drink."
        l.add(new Take(HOLDDRINK - 4, GOES + 30, "holddrink", Size.MEDIUM, (c, k, t) -> live(25.6, y + 2.5, 567.8, mid(t).lerp(at("ignis", t, 0.7), 0.4), 58F, k, t),
                t -> List.of(ghost(t), rope("ignis", t, 0.7)), Set.of()));
        // ---- 55. and off he goes, through the BAND ONLY door
        l.add(new Take(GOES + 30, END, "goes", Size.MEDIUM, (c, k, t) -> Cam.drift(Cam.settle(u -> Cam.look(new Vec3(25.8, y + 3.4, 584.4), mid(Math.min(u, GOES + 108)), 56F), t, 1.4F, 0.62F), 0.015F, t),
                t -> t < GOES + 108 ? List.of(ghostMid(t)) : List.of(), Set.of()));
    }

    /** Where "sorry" and "delicious" are filmed from: in front of his face as he leans out of his window, looking back at the porkchop. */
    private static final Vec3 SORRY_CAM = new Vec3(15.3, 65.8, FinaleSet.Z_PIG + 8.6);

    /** How black the screen is at {@code time} (the opening's black and the fade out at the end), 0..1. */
    public static float black(float time) {
        return Math.max(1F - Cam.ramp(time, OPEN, OPEN + FADE_UP), Cam.ramp(time, FADE_OUT, FADE_OUT + FADE_T));
    }

    /** How much of the "3 Days Later" card shows, 0..1. */
    public static float card(float time) {
        return Cam.window(time, CARD_IN, CARD_IN + 18, CARD_OUT - 18, CARD_OUT);
    }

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
