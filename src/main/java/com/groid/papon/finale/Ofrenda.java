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

    // ------------------------------------------------------------------ the mourners, inconsolable
    /** The two with offerings come in from the dark (before the picture is up: they are already walking). */
    public static final int BRING = OPEN - 80;
    public static final int PLATE_PLACE = 235, PLATE_DOWN = PLATE_PLACE + 26;
    public static final int FLOWER_PLACE = 280, FLOWER_DOWN = FLOWER_PLACE + 26;
    /** The small one blows its nose (mourn_honk: the honk 16 ticks in). */
    public static final int HONK = 250;
    /** The small one runs into the big one's arms; the big one wails louder. */
    public static final int HUG = 320;
    /** The flower's bearer throws itself across the altar's step, pounding it. */
    public static final int DRAPE = FLOWER_PLACE + 85;
    /** All five at once: the wail. */
    public static final int CRESCENDO = 420;

    // ------------------------------------------------------------------ the ticket
    /** Mid-wail a ticket drifts down out of the night; the one with the flag sees it first, the others turn after it one by one. */
    public static final int TICKET_FALL = 480, TICKET_LAND = TICKET_FALL + 90;
    /** Each mourner stops crying and turns to follow it this long after the last (flag, plate, flower, big, small). */
    public static final int NOTICE = TICKET_FALL + 8, NOTICE_GAP = 5;
    /** From here all five follow it down together (mourn_track: its sway and fall are the ticket's, from this far into the fall). */
    public static final int TRACK = TICKET_FALL + 40;
    /** The insert: FINALE. */
    public static final int INSERT = TICKET_LAND + 10;

    // ------------------------------------------------------------------ him
    /** The photo glows (they lean in), he pushes out through it (ghost_rise: 60 ticks), and drifts out to hover in front of the altar. */
    public static final int GLOW = INSERT + 60, RISE = GLOW + 16, RISE_T = 60;
    /** As he comes out: all five jump back (6 ticks) and freeze, trembling; the flag drops. */
    public static final int SHOCK = RISE + 14, HOP_T = 6;
    /** Out of habit he takes his bow: "Gracias, gracias. You are TOO kind." */
    public static final int BOW = RISE + RISE_T + 2, GRACIAS = BOW + 14;
    /** Mid-bow, the big one faints (mourn_faint: it lands 20 ticks in). */
    public static final int FAINT = GRACIAS + len("landed0", 53) + 4, FAINT_LANDS = FAINT + 20;
    /** He turns to the altar, bends for the ticket's ghost (ghost_pickup), has it TAKE ticks in, turns back to read. */
    public static final int TURN_IN = FAINT + 46, PICKUP = TURN_IN + 14, TAKE = 26, TURN_OUT = PICKUP + 34;
    public static final int READ = TURN_OUT + 18;
    public static final int CREDITS = READ + 44;
    public static final int SCREAM = CREDITS + len("finale_credits", 28) + 14;
    public static final int WITHOUT = SCREAM + 8;
    /** His scream sends the four still standing screaming into the night, every way at once. */
    public static final int FLEE = WITHOUT + len("finale_without", 48) + 4;
    /** "Where are you GOING? The show is HERE!" */
    public static final int CALL = FLEE + 30;
    public static final int LOOKUP = CALL + len("kite0", 49) + 14;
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
    /** Back at the altar the big one comes round, sits up, sees the ghost van going, and faints again (mourn_wake: 3.4 s, down at 2.9). */
    public static final int WAKE = DRIVE + 14, FAINT_AGAIN = WAKE + 58;
    public static final int FADE_OUT = WAKE + 84, FADE_T = 46;
    public static final int END = FADE_OUT + FADE_T + 10;

    /** One of his lines: when it starts and its id (sound voice.boss2.ID, subtitle speech.papon.boss2.ID). */
    public record Line(int at, String id) {
        public int ticks() { return len(id, 40); }
    }

    /** Every line in Act I, in order: the six new ones, and two of his own from the fight in a new place. */
    public static final java.util.List<Line> LINES = java.util.List.of(new Line(GRACIAS, "landed0"), new Line(CREDITS, "finale_credits"),
            new Line(WITHOUT, "finale_without"), new Line(CALL, "kite0"), new Line(LATE, "finale_late"), new Line(KEYS, "finale_keys"),
            new Line(RIGHT, "finale_right"), new Line(RENTAL, "finale_rental"));

    /**
     * A sound at a time, from someone (a mourner's name, "ghost", "altar", "van"): the mourners never speak, they wail, sob, honk,
     * gasp, scream and faint (sounds/finale: tools/gen_finale_sounds.py). OfrendaScript plays them where that one is; the animatic
     * mixes them; the simulator checks they exist.
     */
    public record Cue(int at, String sound, String who, float volume, float pitch) {}

    public static final java.util.List<Cue> CUES = cues();

    private static java.util.List<Cue> cues() {
        java.util.List<Cue> l = new java.util.ArrayList<>();
        // the picture comes up on a wail
        l.add(new Cue(OPEN - 6, "papon:finale.wail1", "BIG", 0.9F, 0.95F));
        l.add(new Cue(OPEN + 34, "papon:finale.sob", "SMALL", 0.8F, 1.25F));
        l.add(new Cue(OPEN + 58, "papon:finale.wail2", "FLAG", 0.8F, 1.1F));
        l.add(new Cue(PLATE_PLACE + 20, "papon:finale.sob", "PLATE", 0.7F, 1.05F));
        l.add(new Cue(HONK + 16, "papon:finale.honk", "SMALL", 1.0F, 1.0F));
        l.add(new Cue(FLOWER_PLACE + 24, "papon:finale.sob", "FLOWER", 0.7F, 1.15F));
        l.add(new Cue(HUG + 6, "papon:finale.wail3", "BIG", 1.0F, 0.9F));
        l.add(new Cue(HUG + 40, "papon:finale.sob", "SMALL", 0.8F, 1.3F));
        for (int i = 0; i < 5; i++) l.add(new Cue(DRAPE + 6 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.7F, 0.8F + (i % 2) * 0.1F));
        l.add(new Cue(DRAPE + 4, "papon:finale.wail2", "FLOWER", 0.9F, 1.15F));
        // the crescendo: all five
        l.add(new Cue(CRESCENDO, "papon:finale.wail1", "BIG", 1.0F, 0.88F));
        l.add(new Cue(CRESCENDO + 5, "papon:finale.wail3", "FLAG", 0.9F, 1.08F));
        l.add(new Cue(CRESCENDO + 9, "papon:finale.wail2", "SMALL", 0.9F, 1.3F));
        l.add(new Cue(CRESCENDO + 14, "papon:finale.wail1", "PLATE", 0.9F, 1.02F));
        l.add(new Cue(CRESCENDO + 20, "papon:finale.wail3", "FLOWER", 0.9F, 1.18F));
        for (int i = 0; i < 4; i++) l.add(new Cue(CRESCENDO + 30 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.6F, 0.85F + (i % 2) * 0.1F));
        // ...cut short: a sniff, the ticket
        l.add(new Cue(NOTICE, "papon:finale.sniff", "FLAG", 1.0F, 1.1F));
        l.add(new Cue(NOTICE + 2 * NOTICE_GAP, "papon:finale.sniff", "FLOWER", 0.7F, 1.2F));
        // he comes out of the photo: the gasp, the flag hits the ground, the bow, the faint
        l.add(new Cue(SHOCK, "papon:finale.gasp", "altar", 1.0F, 1.0F));
        l.add(new Cue(SHOCK + 5, "minecraft:block.bamboo.fall", "FLAG", 0.8F, 1.2F));
        l.add(new Cue(FAINT + 4, "papon:finale.sob", "BIG", 0.5F, 0.7F));
        l.add(new Cue(FAINT_LANDS, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        // the scream sends them running
        l.add(new Cue(FLEE, "papon:finale.scream", "altar", 1.0F, 1.0F));
        // the end: up, the van, down again
        l.add(new Cue(WAKE + 40, "papon:finale.gasp", "BIG", 0.6F, 0.85F));
        l.add(new Cue(FAINT_AGAIN, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        l.sort(java.util.Comparator.comparingInt(Cue::at));
        return java.util.List.copyOf(l);
    }

    /** The scene can play: the engine is loaded (and the finale's level exists: OfrendaScene checks). */
    public static boolean available() {
        return net.minecraftforge.fml.ModList.get().isLoaded("cinematicengine");
    }
}
