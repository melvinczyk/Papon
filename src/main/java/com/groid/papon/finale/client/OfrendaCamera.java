package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.finale.OfrendaBlocking;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.Road;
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
        l.add(new Take(WALK + 16, BOARD + 8, "door", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(21.6, 70.0, 11.8), new Vec3(15.3, 64.7, 4.6), 58F),
                t -> List.of(ghostMid(t), van(t)), Set.of("ghost", "van")));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through his window
        l.add(new Take(BOARD + 8, START, "rental", Size.CLOSE, (c, k, t) -> {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            double q = 1 / v.scale();
            return Cam.dolly(v.local(2.9 * q, 1.75 * q, 2.75 * q), v.local(2.75 * q, 1.72 * q, 2.6 * q), OfrendaBlocking.face(t).add(0, -0.32, 0), k, 52F);
        }, t -> List.of(ghost(t)), Set.of("van")));
        // ---- 19. the engine turns over, the lamps come on
        l.add(new Take(START, DRIVE + 12, "lamps", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.9, 65.0, 12.9),
                OfrendaBlocking.van(t).local(0, 1.0, 0.4), 44F), t -> List.of(van(t)), Set.of()));
        // ---- the big one comes round, sits up, sees the van go by with him in it, and faints again
        l.add(new Take(DRIVE + 12, WAKE + 64, "wake", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(5.6, 64.75, 13.6), new Vec3(5.75, 64.72, 13.45),
                chest(Mourner.BIG, t).lerp(new Vec3(11.5, 64.9, 12.5), 0.3), k, 52F), t -> List.of(mourner(Mourner.BIG, t)), Set.of()));
        // ---- 20. off down the road into the night: it comes past and away
        l.add(new Take(WAKE + 64, ROAD, "road", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.4, 65.5, 26.5),
                OfrendaBlocking.van(t).local(0, 0.9, 0), 50F), t -> List.of(van(t)), Set.of()));
        actTwo(l);
        actThree(l);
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
        l.add(new Take(ROAD, ROAD + 90, "moonroad", Size.WIDE, (c, k, t) -> Cam.look(vn(t).local(-2.4, 4.6, -12.5 - 2 * k),
                vn(t).local(0, 1.0, 4).lerp(new Vec3(13.5, 92, 470), 0.12), 50F), t -> List.of(van(t)), Set.of()));
        // ---- 2. through the windscreen: grooving to the radio
        l.add(new Take(ROAD + 90, SINGALONG + 10, "groove", Size.CLOSE, (c, k, t) -> rideFace(t, 0.15, 1.62, 3.5 - 0.2 * k, 46F),
                t -> List.of(ghost(t)), inVan));
        // ---- 3. off the passenger side, in front: singing along, eyes shut, the van drifting
        l.add(new Take(SINGALONG + 10, PIG_SEEN, "singalong", Size.MEDIUM, (c, k, t) -> ride(t, -1.7, 1.95, 3.6 + 0.3 * k, 0.4, 1.35, 0.5, 54F),
                t -> List.of(ghostMid(t)), both));
        // ---- 4. behind the pig, low: frozen in the road, the van coming at it with him eyes shut; the horn
        l.add(new Take(PIG_SEEN, THROUGH - 4, "pig", Size.MEDIUM, (c, k, t) -> Cam.look(FinaleSet.PIG.add(0.9, 0.62, 2.9),
                FinaleSet.PIG.add(0, 0.55, 0).lerp(vn(t).local(0, 1.2, 0), 0.45), 52F), t -> List.of(pig(t), van(t)), inVan));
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
        l.add(new Take(OINK - 6, IKNOW - 2, "oink", Size.MEDIUM, (c, k, t) -> Cam.look(cab(vn(t), -2.0, 1.7, 1.25), pigFace(t), 50F),
                t -> List.of(pigGhost(t)), both));
        // ---- 15. "...I know."
        l.add(new Take(IKNOW - 2, IKNOW + 34, "iknow", Size.CLOSE, (c, k, t) -> rideFace(t, -0.5, 1.68, 3.0, 46F), t -> List.of(ghost(t)), both));
        // ---- 16. the two of them grooving to the radio: off the front quarter (the pig sits up between him and the passenger side)
        l.add(new Take(IKNOW + 34, HILL, "drive", Size.MEDIUM, (c, k, t) -> ride(t, -1.3, 2.3, 4.3 - 0.3 * k, -0.1, 1.45, 0.6, 54F),
                t -> List.of(ghostMid(t), pigGhost(t)), inVan));
        // ---- 20. the hill from its foot: the van crawling up it toward the venue's glow and searchlights over the crest
        l.add(new Take(HILL, ECTO - 4, "hill", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(8.0, 67.0, 352.0), vn(t).local(0, 1.0, 0).lerp(new Vec3(13.5, 90, 480), 0.3), 52F),
                t -> List.of(van(t)), Set.of()));
        // ---- 21. "Running a little low on ectoplasm...": patting the dash, the exhaust coughing green
        l.add(new Take(ECTO - 4, COMEON - 4, "ecto", Size.MEDIUM, (c, k, t) -> ride(t, 2.3, 2.0, -2.6, 0.4, 1.5, 0.6, 50F), t -> List.of(ghostMid(t)), both));
        // ---- 22. from the side, downhill: dead, rolling back; "Come on, come on..."
        l.add(new Take(COMEON - 4, RUMBLE + 8, "stall", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(3.0, 73.0, 414.5), vn(t).local(0, 1.0, 0), 48F),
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
            return Cam.look(new Vec3(v.x - 11, FinaleSet.ground(v.z - 6) + 1.6, v.z - 6), vn(t).local(0, 1.4, 0).add(0, 1.5, 0), 58F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 27. carried up over the hill, wide from the west: the arm wading through the hill, the venue's lights ahead
        l.add(new Take(GRAB + LIFT_T, SET, "carry", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(-17.0, 86.5, 428.0 + 30.0 * k), vn(t).local(0, 1.0, 0).lerp(FinaleSet.VENUE_DOORS.add(0, 8, 0), 0.15), 54F),
                t -> List.of(van(t), hand(t)), all));
        // ---- 28. set down on the crest; the hand lines up behind it, a finger cocked
        l.add(new Take(SET, FLING + 4, "aim", Size.WIDE, (c, k, t) -> {
            Vec3 v = vn(SET).at();
            return Cam.look(new Vec3(v.x - 13, v.y + 3.2, v.z - 6), v.add(0, 1.6, -3.5), 52F);
        }, t -> List.of(van(t), hand(t)), all));
        // ---- 29. flicked: it shoots over the top at us and stops dead in front of the venue
        l.add(new Take(FLING + 4, STOP2 + 6, "fling", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(FinaleSet.ROAD_X + 4.5, FinaleSet.TOP + 1.4, FinaleSet.Z_STOP2 + 8), vn(t).local(0, 1.0, 0), 54F),
                t -> List.of(van(t)), Set.of()));
        // ---- 30. pressed flat, hair everywhere: "...Gracias, gordo."
        l.add(new Take(STOP2 + 6, REVEAL, "gracias", Size.CLOSE, (c, k, t) -> rideFace(t, 0.15, 1.6, 3.2, 44F), t -> List.of(ghost(t)), both));
        // ---- 31. he looks up: behind the van, the camera rising over it to the venue. "Now THAT... is a venue."
        l.add(new Take(REVEAL, COAST, "reveal", Size.WIDE, (c, k, t) -> {
            float u = ramp(t, REVEAL, REVEAL + 70);
            OfrendaBlocking.Van v = vn(REVEAL);
            return Cam.look(cab(v, -1.4, 2.0 + 3.0 * u, -6.0 - 6.0 * u), cab(v, 0, 1.6, 2).lerp(FinaleSet.VENUE_DOORS.add(0, 7, 0), 0.3 + 0.35 * u), 52F);
        }, t -> List.of(venue(), van(t), ghost(t)), both));
        // ---- 32. into its lot, under the marquee's lights
        l.add(new Take(COAST, KEY_OFF + 4, "coast", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(-4.0, 84.5, 552.0), vn(t).local(0, 1.0, 0).lerp(FinaleSet.VENUE_DOORS.add(0, 6, 0), 0.25), 50F),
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
        // ---- 2. between the two cars, low: the door opens and out he comes
        l.add(new Take(KEY_OFF + 4, LOOKS, "getout", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(16.5, y + 1.5, 545.2), new Vec3(16.4, y + 1.45, 544.9),
                mid(t), k, 52F), t -> List.of(ghostMid(t), van(t)), Set.of("van")));
        // ---- 3. over his shoulder: the Skyline, gleaming; he turns back to his van
        l.add(new Take(LOOKS, PAT_ROOF - 8, "skyline", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(15.4, y + 2.3, 543.0),
                mid(t).lerp(Rope.SKYLINE.add(0, 0.7, 0), 0.45), 54F), t -> List.of(ghostMid(t), skyline()), Set.of()));
        // ---- 4. from over the van's roof: a pat on it. "Hm. It looks good on them."
        l.add(new Take(PAT_ROOF - 8, THUMP, "roofpat", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(10.6, y + 3.9, 543.6), new Vec3(10.8, y + 3.8, 543.3),
                him(t).add(0, -0.4, 0).lerp(new Vec3(13.9, y + 2.6, 540.2), 0.3), k, 46F), t -> List.of(ghost(t)), Set.of("van")));
        // ---- 5. the wide: the line round the block, the band thumping through the walls; he floats over to its back
        l.add(new Take(THUMP, SMOOTH, "thump", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(3.0, y + 9.5, 536.0), new Vec3(4.5, y + 9.0, 537.5),
                new Vec3(23.5, y + 1.2, 556.0).lerp(mid(t), 0.25), k, 56F), t -> List.of(ghostMid(t), rope("bouncerE", t), rope("slime", t)), Set.of("van")));
        // ---- 6. at its back, the huge slime over him: he smooths his mustache
        l.add(new Take(SMOOTH, DOWNLINE, "mustache", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(30.32, y + 1.42, 549.57), new Vec3(30.42, y + 1.42, 549.37),
                him(t).add(0, -0.12, 0), k, 46F), t -> List.of(ghost(t)), Set.of()));
        // ---- 7. up the line past them all, their heads turning: "Excuse me. Pardon. Final boss, coming through."
        l.add(new Take(DOWNLINE, CARPET, "vip", Size.MEDIUM, (c, k, t) -> Cam.look(mid(t).add(-3.2, 0.7, 2.6), mid(t).add(0.6, 0, 0.6), 52F),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- 8. low over the carpet: tiptoeing through, arms up. "Permiso... permiso... ay, ay..."
        l.add(new Take(CARPET, NEHEMOTH_AT, "carpet", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(26.3, y + 0.95, 558.9), new Vec3(26.6, y + 0.95, 558.8),
                mid(t).add(0, -0.3, 0), k, 54F), t -> List.of(ghostMid(t), rope("spider5", t, 0.5)), Set.of()));
        // ---- 9. the Nehemoth roars in his face: the two of them side on
        l.add(new Take(NEHEMOTH_AT, SCARY - 6, "roar", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(22.4, y + 2.4, 556.9),
                mid(t).lerp(at("nehemoth", t, 0.65), 0.5), 56F), t -> List.of(ghostMid(t), rope("nehemoth", t, 0.65)), Set.of()));
        // ---- 10. "Yes, yes. Very scary." a pat on its snout; it deflates, and shuffles aside
        l.add(new Take(SCARY - 6, DEFLATE_N + 24, "scary", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(24.20, y + 2.90, 555.40),
                him(t).lerp(at("nehemoth", t, 0.75), 0.6), 50F), t -> List.of(ghost(t), rope("nehemoth", t, 0.75)), Set.of()));
        // ---- 11. on to the old Creeper on its cane: "Kid... I was blowing up houses before you were even CODE."
        l.add(new Take(DEFLATE_N + 24, INLINE - 4, "creeper", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(18.80, y + 1.85, 558.22),
                at("creeper", t, 0.8).lerp(him(t), 0.45), 50F), t -> List.of(rope("creeper", t, 0.8), ghost(t)), Set.of()));
        // ---- 12. "...And yet, here you are. In LINE." over the Creeper's shoulder
        l.add(new Take(INLINE - 4, FLASH, "inline", Size.CLOSE, (c, k, t) -> Cam.look(new Vec3(20.77, y + 1.94, 563.57), him(t).add(0, -0.12, 0), 44F),
                t -> List.of(ghost(t)), Set.of("rope:creeper")));
        // ---- 13. it flashes and swells, the whole front of the line flinches; and it fizzles out
        l.add(new Take(FLASH, FIZZLE + 20, "flash", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.look(new Vec3(21.0, y + 3.4, 556.4),
                new Vec3(22.8, y + 1.2, 561.4), 52F), 0.02F * Cam.window(t, FLASH + 16, FLASH + 20, FIZZLE, FIZZLE + 4), t),
                t -> List.of(rope("creeper", t), ghostMid(t)), Set.of()));
        // ---- 14. on to the rope: the bouncers, the doors, the marquee over them
        l.add(new Take(FIZZLE + 20, SKYVERN, "torope", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(9.5, y + 3.4, 556.5), new Vec3(9.8, y + 3.3, 557.2),
                new Vec3(14.5, y + 2.2, 563.0).lerp(mid(t), 0.45), k, 56F), t -> List.of(ghostMid(t), rope("bouncerE", t)), Set.of()));
        // ---- 15. a Skyvern out of the sky, swooping at the rope
        l.add(new Take(SKYVERN, SWAT - 6, "skyvern", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(13.8, y + 1.1, 555.6),
                at("skyvern", t, 0.5).lerp(new Vec3(9.0, y + 3.2, 562.6), 0.55), 62F), t -> List.of(rope("skyvern", t, 0.5)), Set.of()));
        // ---- 16. the west bouncer swats it out of the sky without looking
        l.add(new Take(SWAT - 6, HEAP + 18, "swat", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.6, y + 1.9, 557.4),
                new Vec3(8.4, y + 1.6, 561.0).lerp(at("skyvern", t, 0.5), 0.5 * (1 - Cam.ramp(t, SWAT, HEAP))), 56F), t -> List.of(rope("bouncerW", t), rope("skyvern", t, 0.5)), Set.of()));
        // ---- 17. he holds up the FINALE ticket to them
        l.add(new Take(HEAP + 18, GULL - 4, "ticket", Size.CLOSE, (c, k, t) -> Cam.look(new Vec3(12.53, y + 1.79, 563.94),
                him(t).lerp(Rope.ticketHeld(t), 0.3), 48F), t -> List.of(ghost(t), held(t)), Set.of()));
        // ---- 18. a seagull: snatched, off with it. "...No. No, no, no-"
        l.add(new Take(GULL - 4, saidEnd(NONO) + 4, "gull", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(11.0, y + 5.2, 556.0),
                mid(t).lerp(at("gull", t, 0.5), 0.45), 56F), t -> List.of(ghostMid(t), rope("gull", t, 0.5)), Set.of()));
        // ---- 19. up on the marquee, chewing it
        l.add(new Take(saidEnd(NONO) + 4, GENTLEMEN - 4, "perch", Size.MEDIUM, (c, k, t) -> Cam.look(Rope.PERCH.add(-1.1, 0.35, -1.2),
                Rope.PERCH.add(0, 0.3, 0), 44F), t -> List.of(rope("gull", t, 0.5)), Set.of()));
        // ---- 20. "Gentlemen. Papon. The FINAL boss."
        l.add(new Take(GENTLEMEN - 4, LOOKAT + 2, "gentlemen", Size.CLOSE, (c, k, t) -> Cam.look(new Vec3(14.77, y + 1.47, 563.88), him(t).add(0, -0.1, 0), 46F),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 21. from behind him, low: the two of them look at each other, down at him, and to the back of the line
        l.add(new Take(LOOKAT + 2, FINALBOSS - 4, "bouncers", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(13.6, y + 1.1, 556.4),
                new Vec3(13.5, y + 2.4, 563.3), 64F), t -> List.of(rope("bouncerW", t, 0.85), rope("bouncerE", t, 0.85), ghostMid(t)), Set.of("ghost")));
        // ---- 22. "I am the FINAL. BOSS..." "Do you know who I AM?!"
        l.add(new Take(FINALBOSS - 4, SCRUFF, "ego", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(16.5, y + 1.6, 555.5), new Vec3(16.4, y + 1.6, 555.9),
                mid(t).lerp(at("bouncerE", t, 0.8), 0.4), k, 46F), t -> List.of(ghost(t), rope("bouncerE", t, 0.85)), Set.of()));
        // ---- 23. up by the scruff, over its head
        l.add(new Take(SCRUFF, CARRY + 18, "scruff", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(20.4, y + 2.2, 554.6),
                at("bouncerE", t, 0.8).lerp(mid(t), 0.5), 56F), t -> List.of(rope("bouncerE", t), ghostMid(t)), Set.of()));
        // ---- 25. the Creeper: "Back of the line, kid."
        l.add(new Take(CARRY + 18, saidEnd(BACKKID) + 6, "backkid", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(22.4, y + 3.4, 552.5),
                at("creeper", t, 0.8).lerp(mid(t), 0.5), 64F), t -> List.of(rope("creeper", t, 0.8), ghostMid(t)), Set.of()));
        // ---- 26. on down the line, every head following
        l.add(new Take(saidEnd(BACKKID) + 6, DROP + 10, "carry2", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(22.0, y + 8.0, 549.0),
                at("bouncerE", t, 0.8), 56F), t -> List.of(rope("bouncerE", t), ghostMid(t)), Set.of()));
        // ---- 27. set down behind the huge slime: "Hey, big guy. I can't see the stage."
        l.add(new Take(DROP + 10, POKE - 4, "bigguy", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(29.61, y + 1.19, 546.61),
                mid(t).lerp(at("slime", t, 0.6), 0.45), 58F), t -> List.of(rope("slime", t, 0.6), ghost(t)), Set.of()));
        // ---- 28. a poke: it splits in four, every one a place ahead of him
        l.add(new Take(POKE - 4, PERFECTO - 6, "poke", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(29.0, y + 3.4, 547.2),
                new Vec3(34.5, y + 0.9, 548.4), 56F), t -> List.of(ghostMid(t), rope("slime1", t, 0.5)), Set.of()));
        // ---- 29. "...Perfecto."
        l.add(new Take(PERFECTO - 6, GLANCE - 4, "perfecto", Size.CLOSE, (c, k, t) -> Cam.look(new Vec3(31.96, y + 1.88, 548.30), him(t).add(0, -0.1, 0), 46F),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 30. the doors: one opens a crack, a trumpeter peeks out; looks again
        l.add(new Take(GLANCE - 4, BANG - 2, "glance", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(12.0, y + 1.7, 561.0),
                at("trumpeter", t, 0.75), 50F), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 31. the doors bang open: "¿JEFE?! What are you doing out there? Get in here!"
        l.add(new Take(BANG - 2, saidEnd(JEFE) + 2, "jefe", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(14.2, y + 1.3, 559.4),
                at("trumpeter", t, 0.75), 54F), t -> List.of(rope("trumpeter", t, 0.75)), Set.of()));
        // ---- 32. up he goes, over all of them
        l.add(new Take(saidEnd(JEFE) + 2, GULL_LOOK - 6, "rise", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(27.0, y + 2.5, 541.0), mid(t), 58F),
                t -> List.of(ghostMid(t)), Set.of()));
        // ---- 33. eye to eye with the gull, his ticket in its beak
        l.add(new Take(GULL_LOOK - 6, GULL_LOOK + 30, "glare", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(19.18, y + 5.54, 560.19),
                him(t).lerp(at("gull", t, 0.5), 0.5), 50F), t -> List.of(ghost(t), rope("gull", t, 0.5)), Set.of()));
        // ---- 34. down by the bouncers: "See? I told you."
        l.add(new Take(GULL_LOOK + 30, ENTER + 4, "told", Size.CLOSE, (c, k, t) -> Cam.look(new Vec3(16.56, y + 1.85, 559.44),
                him(t).add(0, -0.12, 0), 46F), t -> List.of(ghost(t)), Set.of()));
        // ---- 35. in he goes; the doors swing shut on the line
        l.add(new Take(ENTER + 4, END, "enter", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(13.5, y + 3.0, 550.5), new Vec3(13.5, y + 2.6, 552.5),
                new Vec3(13.5, y + 2.0, 565.0), k, 56F), t -> List.of(ghostMid(t), rope("bouncerW", t), rope("bouncerE", t)), Set.of()));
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
