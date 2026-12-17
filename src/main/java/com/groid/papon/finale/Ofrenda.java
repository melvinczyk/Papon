package com.groid.papon.finale;

import com.groid.papon.boss.VoiceLines;

/**
 * Act I of the finale, "Last Call" (docs/FINALE.md): his ofrenda, three days after the fight. The one clock everything reads: the
 * blocking ({@link OfrendaBlocking}: where everyone is), the camera (client/OfrendaCamera), the sound and the props
 * (client/OfrendaScript), and the offline simulator (src/test: finale/OfrendaSimTest). Laid out from his recorded lines' lengths
 * (VoiceLines, from the jar), so a retaken line moves everything after it everywhere.
 *
 * <p>No class here touches the Cinematic Engine: the boss's death asks {@link #available} before it hands over to the scene.
 */
public final class Ofrenda {
    private Ofrenda() {}

    public static final String KEY = "papon_ofrenda";

    private static int len(String line, int fallback) { return VoiceLines.ticks(line, fallback); }

    // ------------------------------------------------------------------ the black, the card, the night coming in
    /** "3 Days Later": in, held, out (white on black). */
    public static final int CARD_IN = 40, CARD_OUT = 116;
    /** The crickets come in before the picture. */
    public static final int CRICKETS = 140;
    /** The picture fades up (over FADE_UP ticks). */
    public static final int OPEN = 165, FADE_UP = 40;

    // ------------------------------------------------------------------ the mourners
    /** The two with offerings come in from the dark (before the picture is up: they are already walking). */
    public static final int BRING = OPEN - 80;
    public static final int PLATE_PLACE = 235, PLATE_DOWN = PLATE_PLACE + 26;
    public static final int FLOWER_PLACE = 280, FLOWER_DOWN = FLOWER_PLACE + 26;
    public static final int HUG = 320;
    /** They go home: the bearers first, then the pair, the one with the flag last (a look back at him). */
    public static final int LEAVE = 420, LEAVE_GAP = 24;
    /** The one with the flag sets off, stops a few steps out to look back at him, and goes. */
    public static final int FLAG_GOES = LEAVE + 3 * LEAVE_GAP + 16, LAST_GOES = FLAG_GOES + 84;

    // ------------------------------------------------------------------ the ticket
    /** The lot empty a moment, then a ticket drifts down out of the night. */
    public static final int TICKET_FALL = LAST_GOES + 90, TICKET_LAND = TICKET_FALL + 90;
    /** The insert: FINALE. */
    public static final int INSERT = TICKET_LAND + 10;

    // ------------------------------------------------------------------ him
    /** The photo glows, he pushes out through it (ghost_rise: 60 ticks), and drifts out to hover in front of the altar. */
    public static final int GLOW = INSERT + 60, RISE = GLOW + 16, RISE_T = 60;
    /** He turns to the altar, bends for the ticket's ghost (ghost_pickup), has it TAKE ticks in, turns back to read. */
    public static final int TURN_IN = RISE + RISE_T + 2, PICKUP = TURN_IN + 14, TAKE = 26, TURN_OUT = PICKUP + 34;
    public static final int READ = TURN_OUT + 18;
    public static final int CREDITS = READ + 44;
    public static final int SCREAM = CREDITS + len("finale_credits", 28) + 14;
    public static final int WITHOUT = SCREAM + 8;
    public static final int LOOKUP = WITHOUT + len("finale_without", 48) + 14;
    /** Straight up at the sky: just the moon. */
    public static final int MOON = LOOKUP + 30, MOON_T = 50;
    public static final int FRET = MOON + MOON_T;
    public static final int LATE = FRET + 8;
    public static final int POCKETS = LATE + len("finale_late", 48) + 10;
    public static final int KEYS = POCKETS + 14;
    public static final int REMEMBER = KEYS + len("finale_keys", 42) + 12;
    public static final int RIGHT = REMEMBER + 24;
    /** He floats along the truck's front to its corner, where he can see the van. */
    public static final int CORNER = RIGHT + len("finale_right", 30) + 14, CORNER_T = 44;
    public static final int VAN_LOOK = CORNER + CORNER_T;
    /** Round the van's nose to the driver's door. */
    public static final int WALK = VAN_LOOK + 56, WALK_T = 50;
    public static final int BOARD = WALK + WALK_T + 6;
    public static final int RENTAL = BOARD + 30;
    /** The engine turns over, the lamps come on. */
    public static final int START = RENTAL + len("finale_rental", 38) + 16;
    public static final int DRIVE = START + 34;
    public static final int FADE_OUT = DRIVE + 112, FADE_T = 46;
    public static final int END = FADE_OUT + FADE_T + 10;

    /** One of his lines: when it starts and its id (sound voice.boss2.ID, subtitle speech.papon.boss2.ID). */
    public record Line(int at, String id) {
        public int ticks() { return len(id, 40); }
    }

    /** Every line in Act I, in order. */
    public static final java.util.List<Line> LINES = java.util.List.of(new Line(CREDITS, "finale_credits"), new Line(WITHOUT, "finale_without"),
            new Line(LATE, "finale_late"), new Line(KEYS, "finale_keys"), new Line(RIGHT, "finale_right"), new Line(RENTAL, "finale_rental"));

    /** The scene can play: the engine is loaded (and the finale's level exists: OfrendaScene checks). */
    public static boolean available() {
        return net.minecraftforge.fml.ModList.get().isLoaded("cinematicengine");
    }
}
