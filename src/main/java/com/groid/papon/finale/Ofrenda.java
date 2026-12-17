package com.groid.papon.finale;

import com.groid.papon.boss.VoiceLines;

/**
 * Act I of the finale, "Last Call" (docs/FINALE.md): his ofrenda, three days after the fight. One clock for both sides: the director
 * (OfrendaScene, server: the actors) and the camera (client/OfrendaScript) read these ticks, laid out from his recorded lines'
 * lengths (VoiceLines, from the jar on both sides), so a retaken line moves everything after it everywhere.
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
    public static final int PLATE_PLACE = 235, PLATE_DOWN = PLATE_PLACE + 26;
    public static final int FLOWER_PLACE = 290, FLOWER_DOWN = FLOWER_PLACE + 26;
    public static final int HUG = 330;
    /** They go home one by one, LEAVE_GAP apart. */
    public static final int LEAVE = 420, LEAVE_GAP = 24;

    // ------------------------------------------------------------------ the ticket
    public static final int TICKET_FALL = 560, TICKET_LAND = 650;
    public static final int INSERT = 650;

    // ------------------------------------------------------------------ him
    /** The photo glows, he pushes out through it (ghost_rise: 60 ticks). */
    public static final int GLOW = 708, RISE = 722, RISE_T = 60;
    /** He bends for the ticket's ghost (ghost_pickup), has it TAKE ticks in. */
    public static final int PICKUP = RISE + RISE_T + 4, TAKE = 26;
    public static final int READ = PICKUP + 50;
    public static final int CREDITS = READ + 22;
    public static final int SCREAM = CREDITS + len("finale_credits", 28) + 16;
    public static final int WITHOUT = SCREAM + 6;
    public static final int LOOKUP = WITHOUT + len("finale_without", 48) + 12;
    /** Straight up at the sky: just the moon. */
    public static final int MOON = LOOKUP + 24, MOON_T = 44;
    public static final int FRET = MOON + MOON_T;
    public static final int LATE = FRET + 6;
    public static final int POCKETS = LATE + len("finale_late", 48) + 8;
    public static final int KEYS = POCKETS + 14;
    public static final int REMEMBER = KEYS + len("finale_keys", 42) + 10;
    public static final int RIGHT = REMEMBER + 22;
    public static final int VAN_LOOK = RIGHT + len("finale_right", 30) + 12;
    public static final int WALK = VAN_LOOK + 46, WALK_T = 40;
    public static final int BOARD = WALK + WALK_T;
    public static final int RENTAL = BOARD + 34;
    public static final int START = RENTAL + len("finale_rental", 38) + 12;
    public static final int DRIVE = START + 30;
    public static final int FADE_OUT = DRIVE + 104, FADE_T = 46;
    public static final int END = FADE_OUT + FADE_T + 10;

    /** The scene can play: the engine is loaded (and the finale's level exists: OfrendaScene checks). */
    public static boolean available() {
        return net.minecraftforge.fml.ModList.get().isLoaded("cinematicengine");
    }
}
