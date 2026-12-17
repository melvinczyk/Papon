package com.groid.papon.finale.client;

import com.groid.cine.client.Cam;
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
    public enum Size { WIDE, MEDIUM, CLOSE, INSERT, SKY }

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

    private static Mark ticket(float t) { return new Mark("ticket", OfrendaBlocking.ticket(t).at()); }

    private static Mark van(float t) { return new Mark("van", OfrendaBlocking.van(t).local(0, 1.05, 0)); }

    private static float ramp(float t, float a, float b) { return Cam.ramp(t, a, b); }

    public static List<Take> takes() {
        List<Take> l = new ArrayList<>();
        // ---- the lot at night: wide, a slow push in (held still under the black, moving once the picture comes up); the bearers walk in
        l.add(new Take(0, PLATE_PLACE - 10, "mourners", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.2, 66.3, 17.2), new Vec3(2.2, 65.9, 15.2),
                new Vec3(4.6, 65.0, 9.0), ramp(t, OPEN, PLATE_PLACE - 10), 50F), 0.03F, t),
                t -> List.of(altar(), mourner(Mourner.FLAG, t), mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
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
        // ---- insert: FINALE
        l.add(new Take(INSERT, GLOW, "insert", Size.INSERT, (c, k, t) -> Cam.dolly(FinaleSet.TICKET.add(0, 0.85, 0.72),
                FinaleSet.TICKET.add(0, 0.72, 0.6), FinaleSet.TICKET.add(0, 0.02, -0.05), k, 38F), t -> List.of(ticket(t)), Set.of()));
        // ---- the photo glows, they lean in, and he squeezes out of it and sticks: low between the rows, looking up
        l.add(new Take(GLOW, POP, "rise", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(3.7, 64.95, 11.35), new Vec3(3.8, 64.97, 11.1),
                FinaleSet.PHOTO.add(0, 0.5, 0).lerp(OfrendaBlocking.middle(t), ramp(t, RISE, POP) * 0.4), k, 50F),
                t -> List.of(photo()), Set.of("ghost")));
        // ---- POP: out like a cork, a pirouette, TA-DA; the twelve leap back as one: wide, from the road
        l.add(new Take(POP, APPLAUSE - 4, "pop", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.4, 66.7, 15.6), new Vec3(3.6, 66.5, 15.0),
                OfrendaBlocking.middle(t).lerp(new Vec3(4.5, 65.0, 10.4), 0.4), k, 56F), 0.03F + 0.06F * Cam.window(t, SHOCK, SHOCK + 2, SHOCK + 8, SHOCK + 20), t),
                t -> List.of(ghostMid(t), mourner(Mourner.FLAG, t), mourner(Mourner.PLATE, t)), Set.of()));
        // ---- the screaming is an ovation: "Please, please... no applause."
        l.add(new Take(APPLAUSE - 4, BOW, "applause", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(3.4, 66.1, 13.7), new Vec3(3.5, 66.05, 13.45),
                OfrendaBlocking.face(t).add(0, -0.25, 0), k, 40F), t -> List.of(ghost(t)), Set.of()));
        // ---- the grand bow; the big one goes over backwards, the small one dropped (it is held up in front of the big one's chest: the mark;
        // seen through the tip of his spread wing, which is a ghost's)
        l.add(new Take(BOW, FAINT_LANDS + 4, "bow", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(2.6, 66.8, 14.2), new Vec3(2.75, 66.75, 13.85),
                OfrendaBlocking.middle(t).lerp(chest(Mourner.BIG, t), 0.42), k, 54F), t -> List.of(ghostMid(t), mourner(Mourner.SMALL, t)), Set.of("ghost")));
        // ---- "It happens. I have that effect on people." (and a wink to us)
        l.add(new Take(FAINT_LANDS + 4, SPOT, "effect", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(3.2, 66.1, 13.9), new Vec3(3.3, 66.05, 13.7),
                OfrendaBlocking.face(t).add(0, -0.25, 0), k, 36F), t -> List.of(ghost(t)), Set.of()));
        // ---- the glint: "Oh? A ticket... for me?", the strut to the altar, the ticket's ghost taken: from the altar's side
        l.add(new Take(SPOT, READ, "spot", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(0.9, 66.0, 8.3), new Vec3(0.75, 65.95, 8.9),
                OfrendaBlocking.middle(t).add(0, 0.15, 0), k, 50F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- he reads it
        l.add(new Take(READ, CREDITS - 2, "read", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.3, 66.0, 12.95),
                new Vec3(3.4, 65.95, 12.7), OfrendaBlocking.face(t).add(0, -0.2, 0), k, 40F), 0.03F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- "The ending credits?! ...Without ME?!": a push into his face, shaking
        l.add(new Take(CREDITS - 2, CHASE + 1, "scream", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.6, 66.0, 13.3),
                new Vec3(4.55, 65.9, 12.55), OfrendaBlocking.face(t).add(0, -0.1, 0), ramp(t, CREDITS - 2, SCREAM_AT + 6), Mth.lerp(ramp(t, SCREAM_AT, SCREAM_AT + 8), 42F, 36F)),
                0.03F + 0.1F * Cam.window(t, SCREAM_AT, SCREAM_AT + 3, SCREAM_AT + 24, SCREAM_AT + 40), t), t -> List.of(ghost(t)), Set.of()));
        // ---- they run for their lives every way at once, and he runs after them
        l.add(new Take(CHASE + 1, AUTOGRAPHS - 3, "scatter", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(4.6, 67.4, 17.8), new Vec3(4.6, 67.2, 17.3),
                new Vec3(4.55, 64.95, 11.4), k, 52F), t -> t < CHASE + 10 ? List.of(ghostMid(t), mourner(Mourner.PLATE, t), mourner(Mourner.FLOWER, t)) : List.of(ghostMid(t)), Set.of()));
        // ---- "¡Oigan! Come back! Autographs are FREE today!"... nobody
        l.add(new Take(AUTOGRAPHS - 3, DEFLATE + 14, "autographs", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.2, 65.6, 15.4),
                new Vec3(3.3, 65.6, 15.1), OfrendaBlocking.middle(t).add(0, 0.2, 0), k, 50F), 0.03F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- low angle: he looks up for his moon...
        l.add(new Take(DEFLATE + 14, MOON, "lookup", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.0, 64.3, 14.6),
                OfrendaBlocking.face(t).add(0, 0.2 + 0.9 * ramp(t, LOOKUP, MOON), 0), 56F), t -> List.of(ghost(t)), Set.of()));
        // ...and it is just the moon, high and plain
        l.add(new Take(MOON, LATE - 4, "moon", Size.SKY, (c, k, t) -> {
            Vec3 eye = OfrendaBlocking.face(MOON).add(0, 0.6, 0.3);
            return Cam.look(eye, eye.add(0, 40, 3.5), Mth.lerp(k, 34F, 26F));
        }, t -> List.of(), Set.of("ghost")));
        // ---- "Ay, Dios mío, I am going to be late... Where did I leave the keys?"
        l.add(new Take(LATE - 4, REMEMBER - 4, "late", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.1, 65.4, 14.6),
                new Vec3(3.2, 65.42, 14.4), OfrendaBlocking.middle(t).add(0, 0.1, 0), k, 46F), 0.05F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- "...Ah. Right.": close on his face
        l.add(new Take(REMEMBER - 4, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(4.75, 66.05, 15.45), new Vec3(4.75, 66.0, 15.3),
                OfrendaBlocking.face(t).add(0, -0.2, 0), k, 44F), t -> List.of(ghost(t)), Set.of()));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(10.6, 65.8, 18.0),
                OfrendaBlocking.middle(t), 48F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. beside him (out past his wings), looking with him at the old see-through van
        l.add(new Take(VAN_LOOK, WALK, "vanlook", Size.WIDE, (c, k, t) -> {
            OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
            Vec3 aim = OfrendaBlocking.middle(t).lerp(OfrendaBlocking.van(t).local(0, 1.0, 0), 0.35);
            return Cam.dolly(g.local(-0.6, 4.8, 1.9), g.local(-0.45, 4.65, 1.88), aim, k, 52F);
        }, t -> List.of(van(t), ghostMid(t)), Set.of()));
        // ---- 17. round the van's nose to the driver's door
        l.add(new Take(WALK, BOARD, "door", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(19.8, 66.2, 13.6),
                OfrendaBlocking.middle(t).lerp(OfrendaBlocking.van(t).local(0, 1, 0), 0.25), 46F), t -> List.of(ghostMid(t), van(t)), Set.of("ghost")));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through the windshield
        l.add(new Take(BOARD, START, "rental", Size.CLOSE, (c, k, t) -> {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            return Cam.dolly(v.local(-0.2, 1.6, 3.45), v.local(-0.1, 1.58, 3.3), OfrendaBlocking.face(t).add(0, -0.1, 0), k, 48F);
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
    public static Storyboard board() {
        Storyboard sb = Storyboard.of();
        for (Take t : takes()) sb.shot(t.from(), t.to(), t.name(), t.fn());
        return sb;
    }
}
