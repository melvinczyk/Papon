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

    private static final Vec3 ALTAR_MID = FinaleSet.ALTAR.add(0, 1.1, 0.6);

    private static Mark altar() { return new Mark("altar", ALTAR_MID); }

    private static Mark photo() { return new Mark("photo", FinaleSet.PHOTO.add(0, 0.5, 0)); }

    private static Mark ticket(float t) { return new Mark("ticket", OfrendaBlocking.ticket(t).at()); }

    private static Mark van(float t) { return new Mark("van", OfrendaBlocking.van(t).local(0, 1.05, 0)); }

    private static float ramp(float t, float a, float b) { return Cam.ramp(t, a, b); }

    public static List<Take> takes() {
        List<Take> l = new ArrayList<>();
        // ---- 1. the mourners, inconsolable: wide, a slow push in over the lot (held still under the black, moving once the picture comes up)
        l.add(new Take(0, HONK - 4, "mourners", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.2, 66.3, 17.2), new Vec3(2.2, 65.9, 15.2),
                new Vec3(4.6, 65.0, 9.0), ramp(t, OPEN, HONK - 4), 50F), 0.03F, t),
                t -> List.of(altar(), mourner(Mourner.FLAG, t), mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- the small one blows its nose: a honk
        l.add(new Take(HONK - 4, HUG - 10, "honk", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(5.15, 64.8, 11.75), new Vec3(5.2, 64.78, 11.55),
                chest(Mourner.SMALL, t).add(0, 0.12, 0), k, 40F), t -> List.of(mourner(Mourner.SMALL, t)), Set.of()));
        // ---- it runs into the big one's arms, the big one wails louder
        l.add(new Take(HUG - 10, DRAPE - 4, "pair", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(3.6, 65.6, 12.1), new Vec3(3.75, 65.55, 11.85),
                new Vec3(6.15, 64.75, 9.65), k, 44F), t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- the one with the flower throws itself across the altar
        l.add(new Take(DRAPE - 4, CRESCENDO - 4, "drape", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.55, 64.95, 8.35),
                new Vec3(1.7, 64.92, 8.4), chest(Mourner.FLOWER, t).add(0, -0.1, -0.3), k, 46F), 0.04F, t),
                t -> List.of(mourner(Mourner.FLOWER, t)), Set.of()));
        // ---- all five on their knees, wailing at the sky; one after another they stop dead and look up
        l.add(new Take(CRESCENDO - 4, TRACK, "crescendo", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.45, 66.4, 15.6),
                new Vec3(4.45, 66.3, 14.9), new Vec3(4.4, 64.95, 9.6), k, 50F), 0.03F + 0.03F * Cam.window(t, CRESCENDO, CRESCENDO + 10, NOTICE - 10, NOTICE), t),
                t -> List.of(mourner(Mourner.BIG, t), altar(), mourner(Mourner.FLAG, t), mourner(Mourner.PLATE, t)), Set.of()));
        // ---- 5. a ticket drifts down out of the night, like a leaf, every head following it
        l.add(new Take(TRACK, INSERT, "leaf", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(5.9, 65.3, 12.6),
                OfrendaBlocking.ticket(t).at().lerp(FinaleSet.PHOTO.add(0, 0.4, 0), ramp(t, TICKET_LAND - 30, TICKET_LAND) * 0.5),
                Mth.lerp(ramp(t, TRACK, TICKET_LAND), 46F, 36F)), t -> List.of(ticket(t)), Set.of()));
        // ---- 6. insert: FINALE
        l.add(new Take(INSERT, GLOW, "insert", Size.INSERT, (c, k, t) -> Cam.dolly(FinaleSet.TICKET.add(0, 0.85, 0.72),
                FinaleSet.TICKET.add(0, 0.72, 0.6), FinaleSet.TICKET.add(0, 0.02, -0.05), k, 38F), t -> List.of(ticket(t)), Set.of()));
        // ---- 7. the photo glows, they lean in, and he pushes out through it: low, looking up
        l.add(new Take(GLOW, SHOCK, "rise", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(3.2, 64.9, 12.4), new Vec3(3.3, 64.92, 12.1),
                FinaleSet.PHOTO.add(0, 0.5, 0).lerp(OfrendaBlocking.middle(t), ramp(t, RISE, SHOCK) * 0.5), k, 50F),
                t -> List.of(photo()), Set.of("ghost")));
        // ---- they jump back as one and freeze: from over his shoulder, looking down on them
        l.add(new Take(SHOCK, BOW, "shock", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(8.6, 66.4, 8.9), new Vec3(8.65, 66.35, 9.05),
                new Vec3(4.9, 64.8, 11.3), k, 60F), 0.03F + 0.07F * Cam.window(t, SHOCK, SHOCK + 2, SHOCK + 10, SHOCK + 24), t),
                t -> List.of(mourner(Mourner.BIG, t), mourner(Mourner.PLATE, t), mourner(Mourner.FLOWER, t)), Set.of("ghost")));
        // ---- out of habit, he takes his bow: "Gracias, gracias. You are TOO kind." The big one faints
        l.add(new Take(BOW, TURN_IN, "bow", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(2.75, 65.4, 14.6), new Vec3(2.9, 65.35, 14.2),
                OfrendaBlocking.middle(t).lerp(chest(Mourner.BIG, t), 0.42), k, 50F), t -> List.of(ghostMid(t), mourner(Mourner.BIG, t)), Set.of()));
        // ---- 8. he turns in to the altar and takes the ticket's ghost: in profile from the west
        l.add(new Take(TURN_IN, READ, "take", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(0.8, 65.85, 10.6), new Vec3(1.0, 65.8, 10.45),
                new Vec3(4.5, 65.3, 8.6), k, 46F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 9. he reads it: "The ending credits?!"
        l.add(new Take(READ, SCREAM, "read", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.3, 65.85, 11.8),
                new Vec3(3.5, 65.82, 11.45), OfrendaBlocking.face(t).add(0, -0.15, 0), k, 40F), 0.03F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 10. "...WITHOUT ME?!": a push into his face, shaking
        l.add(new Take(SCREAM, FLEE, "scream", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.85, 65.9, 12.85),
                new Vec3(4.05, 65.85, 12.2), OfrendaBlocking.face(t).add(0, 0.02, 0), ramp(t, SCREAM, SCREAM + 18), Mth.lerp(ramp(t, WITHOUT, WITHOUT + 10), 40F, 32F)),
                0.03F + 0.1F * Cam.window(t, WITHOUT, WITHOUT + 4, WITHOUT + 30, WITHOUT + 48), t), t -> List.of(ghost(t)), Set.of()));
        // ---- they run for their lives, screaming, every way at once (not the big one): "Where are you GOING? The show is HERE!"
        l.add(new Take(FLEE, LOOKUP, "scatter", Size.WIDE, (c, k, t) -> Cam.dolly(new Vec3(4.6, 67.4, 17.8), new Vec3(4.6, 67.2, 17.3),
                new Vec3(4.5, 64.95, 10.9), k, 52F), t -> t < FLEE + 26 ? List.of(ghostMid(t), mourner(Mourner.PLATE, t), mourner(Mourner.FLOWER, t)) : List.of(ghostMid(t)), Set.of()));
        // ---- 11. low angle: he looks up for his moon...
        l.add(new Take(LOOKUP, MOON, "lookup", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.0, 64.3, 12.0),
                OfrendaBlocking.face(t).add(0, 0.2 + 0.9 * ramp(t, LOOKUP, MOON), 0), 56F), t -> List.of(ghost(t)), Set.of()));
        // ...and it is just the moon, high and plain
        l.add(new Take(MOON, FRET, "moon", Size.SKY, (c, k, t) -> {
            Vec3 eye = HOVER_EYE.add(0, 0.6, 0.3);
            return Cam.look(eye, eye.add(0, 40, 3.5), Mth.lerp(k, 34F, 26F));
        }, t -> List.of(), Set.of("ghost")));
        // ---- 12. "Ay, Dios mío... I am going to be late..."
        l.add(new Take(FRET, POCKETS, "late", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.look(new Vec3(2.45, 65.6, 12.4),
                OfrendaBlocking.face(t).add(0, -0.3, 0), 44F), 0.05F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 13. the pockets: "Where did I leave the keys...?"
        l.add(new Take(POCKETS, REMEMBER, "keys", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.2, 64.95, 10.95),
                new Vec3(1.45, 64.95, 10.75), OfrendaBlocking.middle(t), k, 42F), 0.04F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 14. "...Ah. Right.": close on his face
        l.add(new Take(REMEMBER, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(3.95, 65.75, 12.75), new Vec3(4.0, 65.75, 12.5),
                OfrendaBlocking.face(t), k, 30F), t -> List.of(ghost(t)), Set.of()));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(10.6, 65.8, 18.0),
                OfrendaBlocking.middle(t), 48F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. beside him (out past his wings), looking with him at the old see-through van
        l.add(new Take(VAN_LOOK, WALK, "vanlook", Size.WIDE, (c, k, t) -> {
            OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
            Vec3 aim = OfrendaBlocking.middle(t).lerp(OfrendaBlocking.van(t).local(0, 1.0, 0), 0.35);
            return Cam.dolly(g.local(-0.4, 3.8, 1.7), g.local(-0.25, 3.65, 1.68), aim, k, 52F);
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

    /** His eyes where he hovers (the moon shot looks up from just over his head). */
    private static final Vec3 HOVER_EYE = OfrendaBlocking.HOVER_MARK.add(0, OfrendaBlocking.GHOST_EYE, OfrendaBlocking.GHOST_FACE);

    /** The takes as the engine's storyboard (the client adds the cues, the card and the props: OfrendaScript). */
    public static Storyboard board() {
        Storyboard sb = Storyboard.of();
        for (Take t : takes()) sb.shot(t.from(), t.to(), t.name(), t.fn());
        return sb;
    }
}
