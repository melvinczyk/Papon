package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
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
        // ---- his photo, filling the frame: half turned away, smirking, a wink (TING); then the camera backs off, straight down the
        // middle, until the whole ofrenda is in it
        l.add(new Take(0, PORTRAIT_END, "portrait", Size.INSERT, (c, k, t) -> {
            float u = ramp(t, PULL, PORTRAIT_END);
            return Cam.look(new Vec3(4.56, 65.66, 8.42 - 0.12 * ramp(t, OPEN, PULL)).lerp(new Vec3(4.5, 66.3, 11.7), u),
                    PHOTO_MID.lerp(new Vec3(4.5, 65.35, 7.6), u), Mth.lerp(u, 46F, 56F));
        }, t -> List.of(photo()), Set.of()));
        // ---- the lot at night: wide, a slow push in; the five at the altar, the bearers walking in
        l.add(new Take(PORTRAIT_END, PLATE_PLACE - 10, "mourners", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(0.9, 66.3, 17.0), new Vec3(1.6, 66.1, 15.8),
                new Vec3(4.6, 65.0, 9.0), k, 50F), 0.03F, t),
                t -> List.of(altar(), mourner(Mourner.FLAG, t), mourner(Mourner.BIG, t)), Set.of()));
        // ---- the offerings laid down, from high off the altar's west corner (their faces, three-quarters): the plate, the marigold, the first taco taken back
        l.add(new Take(PLATE_PLACE - 10, SNACK + 9, "offerings", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(1.3, 66.2, 7.7), new Vec3(1.4, 66.15, 7.75),
                chest(Mourner.PLATE, t).lerp(chest(Mourner.FLOWER, t), 0.4), k, 40F), t -> List.of(face(Mourner.PLATE, t), mourner(Mourner.FLOWER, t)), Set.of()));
        // ---- the small one's HONK, the plate's one stuffing its face beside it (turned away from the altar to us, to eat in secret): both faces
        l.add(new Take(SNACK + 9, SNACK + SNACK_T + 1, "honk", Size.MEDIUM, (c, k, t) -> Cam.dolly(OfrendaBlocking.HONK_CAM.add(0, 1.35, 0), OfrendaBlocking.HONK_CAM.add(-0.1, 1.32, -0.15),
                chest(Mourner.SMALL, t).lerp(chest(Mourner.PLATE, t), 0.45), k, 46F), t -> List.of(face(Mourner.SMALL, t), face(Mourner.PLATE, t)), Set.of()));
        // ---- over the five's heads, down the road: the procession of candles coming out of the dark
        l.add(new Take(SNACK + SNACK_T + 1, W_FLOWER - 6, "procession", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(1.0, 66.6, 8.9), new Vec3(1.1, 66.5, 9.0),
                new Vec3(4.4, 64.6, 15.0).lerp(new Vec3(4.4, 64.7, 12.4), ramp(t, SNACK + SNACK_T, W_FLOWER - 6)), k, 52F),
                t -> List.of(mourner(Mourner.CANDLE1, t), mourner(Mourner.CANDLE4, t)), Set.of()));
        // ---- the one-upping: the marigold's throws itself across the altar's step...
        l.add(new Take(W_FLOWER - 6, W_BIG - 4, "drape", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.55, 64.95, 8.35),
                new Vec3(1.7, 64.92, 8.4), chest(Mourner.FLOWER, t).add(0, -0.1, -0.3), k, 46F), 0.04F, t),
                t -> List.of(mourner(Mourner.FLOWER, t)), Set.of()));
        // ...the big one howls on its knees, the small one windmills
        l.add(new Take(W_BIG - 4, W_BACK - 4, "outdo", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(5.3, 65.6, 8.35), new Vec3(5.15, 65.55, 8.4),
                chest(Mourner.BIG, t).lerp(chest(Mourner.SMALL, t), 0.45), k, 50F), 0.03F, t),
                t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- all twelve howling at the sky, the camera shaking with it; one after another they stop dead and look up
        l.add(new Take(W_BACK - 4, TRACK, "crescendo", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(0.6, 66.9, 8.4),
                new Vec3(0.75, 66.8, 8.5), new Vec3(4.9, 64.85, 10.6), k, 54F), 0.03F + 0.04F * Cam.window(t, CRESCENDO, CRESCENDO + 10, NOTICE - 10, NOTICE), t),
                t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.FLAG, t), mourner(Mourner.CANDLE1, t), mourner(Mourner.PLATE, t)), Set.of()));
        // ---- a ticket drifts down out of the night, like a leaf: from behind the candles, every head following it
        l.add(new Take(TRACK, INSERT, "leaf", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(5.2, 65.9, 13.4),
                OfrendaBlocking.ticket(t).at().lerp(FinaleSet.PHOTO.add(0, 0.4, 0), ramp(t, TICKET_LAND - 30, TICKET_LAND) * 0.5),
                Mth.lerp(ramp(t, TRACK, TICKET_LAND), 48F, 38F)), t -> List.of(ticket(t)), Set.of()));
        // ---- insert: FINALE. The candles flare blue, and the camera tilts up off the ticket to his photo: the shut eye opens; he
        // glances one way, the other, and winks
        l.add(new Take(INSERT, LEAN_IN, "insert", Size.INSERT, (c, k, t) -> {
            float u = ramp(t, GLOW + 1, GLOW + 13);
            Vec3 low = FinaleSet.TICKET.add(0, 0.85, 0.72).lerp(FinaleSet.TICKET.add(0, 0.72, 0.6), ramp(t, INSERT, GLOW));
            return Cam.look(low.lerp(new Vec3(4.56, 65.68, 8.42 - 0.14 * ramp(t, EYE_OPEN, LEAN_IN)), u), FinaleSet.TICKET.add(0, 0.02, -0.05).lerp(PHOTO_MID, u),
                    Mth.lerp(u, 38F, 46F));
        }, t -> List.of(t < GLOW + 7 ? ticket(t) : photo()), Set.of()));
        // ---- what the photo sees: all of them crowding in on it, closer, closer; the frame starts to rattle
        l.add(new Take(LEAN_IN, RISE, "lean", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.45, 65.95, 7.75), new Vec3(4.45, 65.9, 7.95),
                new Vec3(4.45, 64.95, 10.0), k, 66F), 0.02F + 0.05F * ramp(t, RATTLE, RATTLE + 6), t),
                t -> List.of(face(Mourner.CANDLE1, t), face(Mourner.BIG, t), face(Mourner.FLOWER, t)), Set.of()));
        // ---- his head comes out of the photo, his arms... and he sticks at the hips
        l.add(new Take(RISE, STUCK_LINE - 3, "rise", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(1.0, 66.9, 11.2), new Vec3(1.1, 66.85, 11.0),
                PHOTO_MID.add(0, 0.05, 0.4), k, 48F), t -> List.of(photo()), Set.of("ghost")));
        // ---- "One moment, please! ...I am making an ENTRANCE!", over their hats
        l.add(new Take(STUCK_LINE - 3, POP, "stuck", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.3, 66.05, 10.75), new Vec3(4.35, 66.0, 10.3),
                OfrendaBlocking.face(t).add(0, -0.15, 0), k, 42F), 0.02F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- POP: out like a cork in a blast of light, over their heads, up past the roof, round against the moon: one shot from the
        // road, the camera swinging after him
        l.add(new Take(POP, LAND - 3, "pop", Size.WIDE, (c, k, t) -> {
            Vec3 aim = OfrendaBlocking.middle(t).add(OfrendaBlocking.middle(t - 3)).add(OfrendaBlocking.middle(t - 6)).scale(1 / 3.0);
            aim = new Vec3(4.5, 65.6, 8.2).lerp(aim, ramp(t, POP + 3, POP + 14));
            return Cam.handheld(Cam.look(new Vec3(3.9, 65.0, 21.5), aim, Mth.lerp(ramp(t, POP, POP + 16), 42F, 52F)),
                    0.03F + 0.12F * (1 - ramp(t, POP, POP + 14)), t);
        }, t -> List.of(t < POP + 4 ? photo() : ghostMid(t)), Set.of("ghost")));
        // ---- TA-DA. Dead still, dead centre, low. He holds it. Crickets. Only his eyes move
        l.add(new Take(LAND - 3, HUSH + 32, "tada", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.5, 65.45, 15.0), new Vec3(4.5, 65.85, 10.4), 42F),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- them, from where he is: not one of them has moved
        l.add(new Take(HUSH + 32, TADA2 - 10, "gawk", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.7, 66.2, 9.8), new Vec3(4.95, 64.85, 12.4), 50F),
                t -> List.of(face(Mourner.CANDLE1, t), face(Mourner.CANDLE2, t), face(Mourner.CANDLE3, t)), Set.of("ghost")));
        // ---- ...the brows; a second, smaller "ta-da?"
        l.add(new Take(TADA2 - 10, SHOCK - 2, "tada2", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(4.5, 66.05, 13.95), new Vec3(4.5, 66.05, 13.75),
                OfrendaBlocking.face(t).add(0, -0.15, 0), k, 42F), t -> List.of(ghost(t)), Set.of()));
        // ---- all twelve scream at once; the small one into the big one's arms
        l.add(new Take(SHOCK - 2, APPLAUSE - 5, "shock", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.6, 67.1, 15.6), new Vec3(1.8, 66.95, 15.2),
                new Vec3(5.0, 65.1, 10.6), k, 52F), 0.02F + 0.09F * Cam.window(t, SHOCK, SHOCK + 2, SHOCK + 8, SHOCK + 22), t),
                t -> List.of(ghostMid(t), mourner(Mourner.SMALL, t), mourner(Mourner.FLAG, t), mourner(Mourner.CANDLE1, t)), Set.of()));
        // ---- the screaming is an ovation: "Oh, thank you! Thank you! Please... no applause."
        l.add(new Take(APPLAUSE - 5, BOW, "applause", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(4.1, 66.15, 13.95), new Vec3(4.15, 66.1, 13.6),
                OfrendaBlocking.face(t).add(0, -0.2, 0), k, 42F), t -> List.of(ghost(t)), Set.of()));
        // ---- the grand bow; the big one goes over backwards, the small one dropped
        l.add(new Take(BOW, SWOOP1 - 1, "bow", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(3.0, 66.9, 14.8), new Vec3(3.1, 66.85, 14.5),
                OfrendaBlocking.middle(t).lerp(chest(Mourner.BIG, BOW), 0.45), k, 50F), t -> List.of(ghostMid(t), mourner(Mourner.SMALL, t)), Set.of("ghost")));
        // ---- there, there: a pat on the small one's head... his hand goes clean through it. Twice
        l.add(new Take(SWOOP1 - 1, DEAD - 8, "pat", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(6.75, 65.6, 13.1), new Vec3(6.75, 65.55, 12.9),
                new Vec3(6.45, 65.3, 9.5), k, 46F),
                t -> t < SWOOP1 + 6 ? List.of(face(Mourner.SMALL, t)) : List.of(ghostMid(t), face(Mourner.SMALL, t)), Set.of("mourners")));
        // ---- "Huh... I am dead." A beat. "...And I STILL look fantastic!"
        l.add(new Take(DEAD - 8, SWOOP2 + 9, "dead", Size.CLOSE, (c, k, t) -> Cam.dolly(by(DEAD + 6, 3.3, -0.2, 2.15), by(DEAD + 6, 2.9, -0.15, 2.1),
                OfrendaBlocking.face(t).add(0, -0.15, 0), k, 42F), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- "A candle? For ME? Oh... you shouldn't have!": him and it, eye to eye
        l.add(new Take(SWOOP2 + 9, WISH - 2, "candle", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(8.75, 65.95, 10.35), new Vec3(8.55, 65.9, 10.45),
                OfrendaBlocking.CANDLE_SPOT.lerp(OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, CANDLE).at(), 0.45).add(0, 1.3, 0), k, 50F),
                t -> List.of(ghostMid(t), face(OfrendaBlocking.CANDLE_FAN, t)), Set.of("mourners")));
        // ---- the wish, the breath, out
        l.add(new Take(WISH - 2, BLOWN + 8, "wish", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(8.3, 65.95, 10.75), new Vec3(8.15, 65.95, 10.8),
                OfrendaBlocking.CANDLE_SPOT.add(0.35, 1.75, 0.2), k, 36F), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- it looks at the smoke. At him. And goes over
        l.add(new Take(BLOWN + 8, CFAINT_LANDS + 4, "smoke", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(7.75, 65.35, 10.95),
                OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, CANDLE).at().add(-0.1, 0.8, 0), 44F),
                t -> List.of(face(OfrendaBlocking.CANDLE_FAN, t)), Set.of("ghost")));
        // ---- "It happens. I have that effect on people." (and a wink to us)
        l.add(new Take(CFAINT_LANDS + 4, SPOT, "effect", Size.CLOSE, (c, k, t) -> Cam.dolly(by(EFFECT + 4, 3.3, -0.5, 2.2), by(EFFECT + 4, 3.0, -0.4, 2.12),
                OfrendaBlocking.face(t).add(0, -0.15, 0), k, 42F), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- the glint on the altar: "Oh? A ticket... for me?"; he glides over and calls it up out of itself
        l.add(new Take(SPOT, READ - 2, "spot", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(7.8, 66.2, 8.35), new Vec3(7.55, 66.1, 8.35),
                OfrendaBlocking.middle(t).add(-0.2, 0.1, -0.25), k, 46F), t -> List.of(ghostMid(t)), Set.of("mourners")));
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
        l.add(new Take(FLEE - 2, AUTOGRAPHS - 3, "scatter", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(5.6, 68.2, 19.4), new Vec3(5.6, 68.1, 19.0),
                new Vec3(4.55, 64.95, 11.2), k, 50F), t -> t < FLEE + 10 ? List.of(ghostMid(t), mourner(Mourner.PLATE, t), mourner(Mourner.CANDLE5, t)) : List.of(ghostMid(t)), Set.of()));
        // ---- "Wait! Come back! Autographs are FREE today!"... Crickets. He lets the hand drop. Behind him the big one sits up; he
        // hears it... One shot, dead still
        l.add(new Take(AUTOGRAPHS - 3, SWOOP3 + 12, "autographs", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.1, 65.75, 16.1),
                new Vec3(5.35, 65.55, 11.4), 44F), t -> List.of(t < SWOOP3 + 3 ? ghostMid(t) : mourner(Mourner.BIG, t)), Set.of("ghost")));
        // ---- nose to nose, upside down: "You stayed! ...A TRUE fan." It looks at him. Over it goes
        l.add(new Take(SWOOP3 + 12, UPRIGHT - 2, "fan", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(6.6, 65.45, 13.6),
                new Vec3(6.6, 65.5, 10.0), 50F), t -> t < SWOOP3 + 22 ? List.of(mourner(Mourner.BIG, t)) : List.of(mourner(Mourner.BIG, t), ghost(t)), Set.of("mourners")));
        // ---- the right way up; the wrist: "Wait... what time is it?", and he looks up for his moon...
        l.add(new Take(UPRIGHT - 2, MOON, "time", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(4.3, 65.3, 13.4), new Vec3(4.4, 65.2, 13.2),
                OfrendaBlocking.middle(t).add(0, 0.1 + 0.25 * ramp(t, LOOKUP, MOON), 0), k, 46F), t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ...and it is just the moon, high and plain
        l.add(new Take(MOON, BLANK, "moon", Size.SKY, (c, k, t) -> {
            Vec3 eye = OfrendaBlocking.face(MOON).add(0, 0.6, 0.3);
            return Cam.look(eye, eye.add(0, 40, 3.5), Mth.lerp(k, 34F, 28F));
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
        l.add(new Take(KEYS - 2, REMEMBER + 2, "keys", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.6, 65.5, 15.2), new Vec3(5.9, 65.45, 10.6), 44F),
                t -> List.of(ghostMid(t)), Set.of("mourners")));
        // ---- "...Ah. Right. So generous of me... So STUPID.": close on his face
        l.add(new Take(REMEMBER + 2, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.dolly(by(REMEMBER + 2, 3.3, -0.85, 2.15), by(REMEMBER + 2, 2.8, -0.65, 2.1),
                OfrendaBlocking.face(t).add(0, -0.15, 0), k, 42F), t -> List.of(ghost(t)), Set.of("mourners")));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(10.6, 65.8, 18.0),
                OfrendaBlocking.middle(t), 48F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. the empty lot where the van was, him at its edge: a look, the flourish, and its ghost squashes up out of soul fire
        l.add(new Take(VAN_LOOK, WALK + 16, "vanlook", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(19.2, 66.3, 12.2), new Vec3(18.8, 66.2, 11.6),
                new Vec3(12.9, 64.9, 6.2), k, 56F), t -> List.of(ghostMid(t), new Mark("van", OfrendaBlocking.van(VAN_LOOK).local(0, 0.9, 0))), Set.of()));
        // ---- 17. dead centre on the van's nose: round it to the driver's door, he opens it and climbs in behind the wheel
        // high over the driver's side (2026-12-17: level with him, he hid the door): from up here the door swings out clear of him and he drops in
        l.add(new Take(WALK + 16, BOARD + 8, "door", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(19.6, 70.2, 8.6), new Vec3(14.6, 64.6, 3.6), 56F),
                t -> List.of(ghostMid(t), van(t)), Set.of("ghost", "van")));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through his window
        l.add(new Take(BOARD + 8, START, "rental", Size.CLOSE, (c, k, t) -> {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            return Cam.dolly(v.local(2.9, 1.75, 2.75), v.local(2.75, 1.72, 2.6), OfrendaBlocking.face(t).add(0, -0.32, 0), k, 52F);
        }, t -> List.of(ghost(t)), Set.of("van")));
        // ---- 19. the engine turns over, the lamps come on
        l.add(new Take(START, DRIVE + 12, "lamps", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.9, 65.0, 12.9),
                OfrendaBlocking.van(t).local(0, 1.0, 0.4), 44F), t -> List.of(van(t)), Set.of()));
        // ---- the big one comes round, sits up, sees the van go by with him in it, and faints again
        l.add(new Take(DRIVE + 12, WAKE + 64, "wake", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(5.6, 64.75, 13.6), new Vec3(5.75, 64.72, 13.45),
                chest(Mourner.BIG, t).lerp(new Vec3(11.5, 64.9, 12.5), 0.3), k, 52F), t -> List.of(mourner(Mourner.BIG, t)), Set.of()));
        // ---- 20. off down the road into the night: it comes past and away
        l.add(new Take(WAKE + 64, END, "road", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.4, 65.5, 26.5),
                OfrendaBlocking.van(t).local(0, 0.9, 0), 50F), t -> List.of(van(t)), Set.of()));
        return l;
    }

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
