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

    private static Mark mourner(Mourner m, float t) {
        return new Mark("mourner:" + m.name(), OfrendaBlocking.mourner(m, t).at().add(0, 0.75 * m.size / 100.0 * 1.4, 0));
    }

    private static final Vec3 ALTAR_MID = FinaleSet.ALTAR.add(0, 1.1, 0.6);

    private static Mark altar() { return new Mark("altar", ALTAR_MID); }

    private static Mark photo() { return new Mark("photo", FinaleSet.PHOTO.add(0, 0.5, 0)); }

    private static Mark ticket(float t) { return new Mark("ticket", OfrendaBlocking.ticket(t).at()); }

    private static Mark van(float t) { return new Mark("van", OfrendaBlocking.van(t).local(0, 1.05, 0)); }

    private static float ramp(float t, float a, float b) { return Cam.ramp(t, a, b); }

    public static List<Take> takes() {
        List<Take> l = new ArrayList<>();
        // ---- 1. the mourners: wide, a slow push in over the lot (held still under the black, moving once the picture comes up)
        l.add(new Take(0, HUG - 10, "mourners", Size.WIDE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.2, 66.3, 17.2), new Vec3(2.2, 65.9, 15.2),
                new Vec3(4.6, 65.0, 9.0), ramp(t, OPEN, HUG - 10), 50F), 0.03F, t),
                t -> List.of(altar(), mourner(Mourner.FLAG, t), mourner(Mourner.BIG, t), mourner(Mourner.SMALL, t)), Set.of()));
        // ---- the small one cries into the big one
        l.add(new Take(HUG - 10, LEAVE, "pair", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(3.9, 65.3, 11.9), new Vec3(4.1, 65.25, 11.6),
                new Vec3(6.15, 64.75, 9.65), k, 40F), t -> List.of(mourner(Mourner.SMALL, t), mourner(Mourner.BIG, t)), Set.of()));
        // ---- 2. home, one by one: high and wide, the candles stay
        float flagStops = FLAG_GOES + 44;
        l.add(new Take(LEAVE, (int) flagStops, "home", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(10.6, 67.6, 17.6),
                new Vec3(4.6, 64.8, 10.4), 48F), t -> List.of(altar()), Set.of()));
        // ---- 3. the one with the flag stops and looks back at him: from the altar, the dark lot behind him
        l.add(new Take((int) flagStops, LAST_GOES + 12, "lookback", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(3.75, 65.25, 9.6),
                new Vec3(3.65, 65.2, 9.9), OfrendaBlocking.mourner(Mourner.FLAG, t).at().add(0, 0.75, 0), k, 40F),
                t -> List.of(mourner(Mourner.FLAG, t)), Set.of()));
        // ---- 4. the empty lot: he walks out of the light, the candles burn on
        l.add(new Take(LAST_GOES + 12, TICKET_FALL, "empty", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(5.6, 64.95, 16.8),
                new Vec3(4.5, 65.3, 7.9), 42F), t -> List.of(altar()), Set.of()));
        // ---- 5. a ticket drifts down out of the night, like a leaf
        l.add(new Take(TICKET_FALL, INSERT, "leaf", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(5.9, 65.3, 12.6),
                OfrendaBlocking.ticket(t).at().lerp(FinaleSet.PHOTO.add(0, 0.4, 0), ramp(t, TICKET_LAND - 30, TICKET_LAND) * 0.5),
                Mth.lerp(ramp(t, TICKET_FALL, TICKET_LAND), 46F, 36F)), t -> List.of(ticket(t)), Set.of()));
        // ---- 6. insert: FINALE
        l.add(new Take(INSERT, GLOW, "insert", Size.INSERT, (c, k, t) -> Cam.dolly(FinaleSet.TICKET.add(0, 0.85, 0.72),
                FinaleSet.TICKET.add(0, 0.72, 0.6), FinaleSet.TICKET.add(0, 0.02, -0.05), k, 38F), t -> List.of(ticket(t)), Set.of()));
        // ---- 7. the photo glows and he pushes out through it: low, looking up
        l.add(new Take(GLOW, TURN_IN, "rise", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(3.2, 64.9, 12.4), new Vec3(3.4, 64.95, 11.8),
                FinaleSet.PHOTO.add(0, 0.5, 0).lerp(OfrendaBlocking.middle(t), ramp(t, RISE, RISE + 40)), k, 50F),
                t -> List.of(t < RISE + 20 ? photo() : ghostMid(t)), Set.of("ghost")));
        // ---- 8. he turns in to the altar and takes the ticket's ghost: in profile from the west
        l.add(new Take(TURN_IN, READ, "take", Size.MEDIUM, (c, k, t) -> Cam.dolly(new Vec3(1.7, 65.7, 9.6), new Vec3(1.9, 65.65, 9.5),
                new Vec3(4.5, 65.3, 8.4), k, 46F), t -> List.of(ghostMid(t), new Mark("ticket", FinaleSet.TICKET)), Set.of()));
        // ---- 9. he reads it: "The ending credits?!"
        l.add(new Take(READ, SCREAM, "read", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(3.3, 65.85, 11.8),
                new Vec3(3.5, 65.82, 11.45), OfrendaBlocking.face(t).add(0, -0.15, 0), k, 40F), 0.03F, t),
                t -> List.of(ghost(t)), Set.of()));
        // ---- 10. "...WITHOUT ME?!": a push into his face, shaking
        l.add(new Take(SCREAM, LOOKUP, "scream", Size.CLOSE, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(4.15, 65.85, 12.0),
                new Vec3(4.3, 65.8, 11.15), OfrendaBlocking.face(t).add(0, -0.12, 0), ramp(t, SCREAM, SCREAM + 18), Mth.lerp(ramp(t, WITHOUT, WITHOUT + 10), 40F, 32F)),
                0.03F + 0.1F * Cam.window(t, WITHOUT, WITHOUT + 4, WITHOUT + 30, WITHOUT + 48), t), t -> List.of(ghost(t)), Set.of()));
        // ---- 11. low angle: he looks up for his moon...
        l.add(new Take(LOOKUP, MOON, "lookup", Size.MEDIUM, (c, k, t) -> Cam.look(new Vec3(4.15, 64.45, 11.2),
                OfrendaBlocking.face(t).add(0, 0.2 + 0.9 * ramp(t, LOOKUP, MOON), 0), 56F), t -> List.of(ghost(t)), Set.of()));
        // ...and it is just the moon, high and plain
        l.add(new Take(MOON, FRET, "moon", Size.SKY, (c, k, t) -> {
            Vec3 eye = HOVER_EYE.add(0, 0.6, 0.3);
            return Cam.look(eye, eye.add(0, 40, 3.5), Mth.lerp(k, 34F, 26F));
        }, t -> List.of(), Set.of("ghost")));
        // ---- 12. "Ay, Dios mío... I am going to be late..."
        l.add(new Take(FRET, POCKETS, "late", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.look(new Vec3(2.95, 65.55, 11.85),
                OfrendaBlocking.face(t).add(0, -0.3, 0), 44F), 0.05F, t), t -> List.of(ghost(t)), Set.of()));
        // ---- 13. the pockets: "Where did I leave the keys...?"
        l.add(new Take(POCKETS, REMEMBER, "keys", Size.MEDIUM, (c, k, t) -> Cam.handheld(Cam.dolly(new Vec3(1.9, 64.95, 10.6),
                new Vec3(2.1, 64.95, 10.4), OfrendaBlocking.middle(t), k, 42F), 0.04F, t), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 14. "...Ah. Right.": close on his face
        l.add(new Take(REMEMBER, CORNER, "right", Size.CLOSE, (c, k, t) -> Cam.dolly(new Vec3(4.2, 65.75, 11.35), new Vec3(4.25, 65.75, 11.05),
                OfrendaBlocking.face(t), k, 30F), t -> List.of(ghost(t)), Set.of()));
        // ---- 15. along the truck's front to its corner: wide from the lot, panning with him
        l.add(new Take(CORNER, VAN_LOOK, "corner", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(10.6, 65.8, 18.0),
                OfrendaBlocking.middle(t), 48F), t -> List.of(ghostMid(t)), Set.of()));
        // ---- 16. over his shoulder at the old see-through van
        l.add(new Take(VAN_LOOK, WALK, "vanlook", Size.MEDIUM, (c, k, t) -> {
            OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
            return Cam.dolly(g.local(-2.1, 0.75, 1.95), g.local(-1.85, 0.7, 1.9), OfrendaBlocking.van(t).local(0, 1.0, 0), k, 48F);
        }, t -> List.of(van(t)), Set.of("ghost")));
        // ---- 17. round the van's nose to the driver's door
        l.add(new Take(WALK, BOARD, "door", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(19.8, 66.2, 13.6),
                OfrendaBlocking.middle(t).lerp(OfrendaBlocking.van(t).local(0, 1, 0), 0.25), 46F), t -> List.of(ghostMid(t), van(t)), Set.of()));
        // ---- 18. in the van, slumped: "...I should have given them a rental." Through the windshield
        l.add(new Take(BOARD, START, "rental", Size.CLOSE, (c, k, t) -> {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            return Cam.dolly(v.local(-0.2, 1.6, 3.45), v.local(-0.1, 1.58, 3.3), OfrendaBlocking.face(t).add(0, -0.1, 0), k, 48F);
        }, t -> List.of(ghost(t)), Set.of("van")));
        // ---- 19. the engine turns over, the lamps come on
        l.add(new Take(START, DRIVE + 12, "lamps", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.9, 65.0, 12.9),
                OfrendaBlocking.van(t).local(0, 1.0, 0.4), 44F), t -> List.of(van(t)), Set.of()));
        // ---- 20. off down the road into the night: it comes past and away
        l.add(new Take(DRIVE + 12, END, "road", Size.WIDE, (c, k, t) -> Cam.look(new Vec3(9.4, 65.5, 26.5),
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
