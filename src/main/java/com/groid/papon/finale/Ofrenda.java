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

    // ------------------------------------------------------------------ the wake (2026-12-17: more of them, more grief, more buildup)
    /** The two with offerings come in from the dark (before the picture is up: they are already walking). */
    public static final int BRING = OPEN - 80;
    public static final int PLATE_PLACE = 235, PLATE_DOWN = PLATE_PLACE + 26;
    public static final int FLOWER_PLACE = 280, FLOWER_DOWN = FLOWER_PLACE + 26;
    /** The plate's bearer can't help it: takes a taco back off his plate and eats it, sobbing (three bites, SNACK_T). */
    public static final int SNACK = PLATE_PLACE + 74, SNACK_T = 70;
    /** The seven with candles come down the road in a line, heads bowed, and gather behind the five. */
    public static final int PROCESSION = 215;
    /** The small one blows its nose into its hanky: the honk 16 ticks in. */
    public static final int HONK = 330;
    /** Everyone is here. */
    public static final int GATHERED = 470;
    /** Then they try to out-grieve each other: the marigold's bearer over the altar's step, the big one to the sky (fountains),
     *  the small one (fountains sideways), the back row. */
    public static final int W_FLOWER = 480, W_BIG = 528, W_SMALL = 566, W_BACK = 600;
    /** All twelve at once. */
    public static final int CRESCENDO = 630;

    // ------------------------------------------------------------------ the ticket
    /** Mid-wail a ticket drifts down out of the night; they stop dead one after another, mouths still open. */
    public static final int TICKET_FALL = 690, TICKET_LAND = TICKET_FALL + 90;
    /** Each mourner stops this long after the last (the order: OfrendaBlocking.NOTICE_ORDER). */
    public static final int NOTICE = TICKET_FALL + 8, NOTICE_GAP = 3;
    /** From here all of them follow it down together (mourn_track: the ticket's sway and fall from this far into it). */
    public static final int TRACK = TICKET_FALL + 46;
    /** The insert: FINALE. */
    public static final int INSERT = TICKET_LAND + 10;

    // ------------------------------------------------------------------ him
    /** The photo glows and they lean in, closer, closer; the crickets stop; the frame rattles. */
    public static final int GLOW = INSERT + 60, RATTLE = GLOW + 24;
    /** His head comes out of the photo and sticks at the shoulders (ghost_stuck: wriggling, legs kicking behind the frame). */
    public static final int RISE = GLOW + 44;
    /** POP: he shoots out, tumbles once in the air, lands on his feet in front of the altar (ghost_tada), arms up. */
    public static final int POP = RISE + 46, LAND = POP + 18;
    /** They jump out of their skins (the pop): back, eyes like plates; the flag drops; the small one leaps into the big one's arms. */
    public static final int SHOCK = POP + 2, HOP_T = 7;
    /** He takes the screaming for an ovation: a hand on his heart, waving it away. */
    public static final int PREEN = LAND + 24;
    public static final int APPLAUSE = PREEN + 10;
    /** ...and a deep bow. Mid-bow the big one goes over backward, stiff as a board (the small one drops out of its arms). */
    public static final int BOW = APPLAUSE + len("finale_applause", 50) + 2;
    public static final int FAINT = BOW + 22, FAINT_LANDS = FAINT + 20;
    /** He looks down at it, shrugs, and to us, with a wink. */
    public static final int EFFECT = FAINT_LANDS + 18;
    /** His eyes go to the altar: a ticket. He struts over to it. */
    public static final int SPOT = EFFECT + len("finale_effect", 50) + 8;
    public static final int TICKET_LINE = SPOT + 14;
    public static final int STRUT = TICKET_LINE + 6, STRUT_T = 26;
    /** He bends for the ticket's ghost (ghost_pickup), has it TAKE ticks in, turns back out to read. */
    public static final int PICKUP = STRUT + STRUT_T + 2, TAKE = 22, TURN_OUT = PICKUP + 32;
    public static final int READ = TURN_OUT + 16;
    /** "The ending credits?! ...Without ME?!" (one take; the scream from SCREAM_AT of it). */
    public static final int CREDITS = READ + 44;
    public static final int SCREAM_AT = CREDITS + (int) (len("finale_credits", 70) * 0.5F);
    /** The scream sends everyone still standing screaming into the night, every way at once. */
    public static final int FLEE = SCREAM_AT + 10;
    /** He runs a few steps after them, arms out: "Oigan! Come back! Autographs are FREE today!" */
    public static final int CHASE = FLEE + 18, CHASE_T = 24;
    public static final int AUTOGRAPHS = CHASE + CHASE_T + 4;
    public static final int DEFLATE = AUTOGRAPHS + len("finale_autographs", 60) + 6;
    /** Alone. Straight up at the sky: just the moon. */
    public static final int LOOKUP = DEFLATE + 26;
    public static final int MOON = LOOKUP + 30, MOON_T = 50;
    /** "Ay, Dios mío, I am going to be late... Where did I leave the keys?": fretting, patting his pockets from POCKETS. */
    public static final int LATE = MOON + MOON_T + 6;
    public static final int POCKETS = LATE + (int) (len("finale_late", 76) * 0.55F);
    public static final int REMEMBER = LATE + len("finale_late", 76) + 10;
    public static final int RIGHT = REMEMBER + 24;
    /** He walks along the truck's front to its corner, where he can see the van. */
    public static final int CORNER = RIGHT + len("finale_right", 30) + 14, CORNER_T = 70;
    public static final int VAN_LOOK = CORNER + CORNER_T;
    /** Round the van's nose to the driver's door. */
    public static final int WALK = VAN_LOOK + 56, WALK_T = 50;
    public static final int BOARD = WALK + WALK_T + 6;
    public static final int RENTAL = BOARD + 30;
    /** The engine turns over, the lamps come on. */
    public static final int START = RENTAL + len("finale_rental", 38) + 16;
    public static final int DRIVE = START + 34;
    /** Back at the altar the big one comes round, sits up, sees the ghost van going, and faints again (mourn_wake: down at 2.9 s). */
    public static final int WAKE = DRIVE + 14, FAINT_AGAIN = WAKE + 58;
    public static final int FADE_OUT = WAKE + 84, FADE_T = 46;
    public static final int END = FADE_OUT + FADE_T + 10;

    /** One of his lines: when it starts and its id (sound voice.boss2.ID, subtitle speech.papon.boss2.ID). */
    public record Line(int at, String id) {
        public int ticks() { return len(id, 40); }
        public boolean on(float t) { return t >= at && t < at + ticks(); }
    }

    /** Every line in Act I, in order: all of them his own, new for the finale (tools/gen_boss_voice.py, finale_master). */
    public static final java.util.List<Line> LINES = java.util.List.of(new Line(APPLAUSE, "finale_applause"), new Line(EFFECT, "finale_effect"),
            new Line(TICKET_LINE, "finale_ticket"), new Line(CREDITS, "finale_credits"), new Line(AUTOGRAPHS, "finale_autographs"),
            new Line(LATE, "finale_late"), new Line(RIGHT, "finale_right"), new Line(RENTAL, "finale_rental"));

    /** The line he is saying at {@code t}, or null. */
    public static Line saying(float t) {
        for (Line l : LINES) if (l.on(t)) return l;
        return null;
    }

    /** Everything else ducks under his voice (VoiceDuck's rule for the fight): 1, or DUCK while he talks (eased over 4 ticks). */
    public static final float DUCK = 0.45F;

    public static float duck(float t) {
        float d = 1F;
        for (Line l : LINES) {
            float in = Math.min(1F, Math.max(0F, (t - l.at() + 4) / 4F)), out = Math.min(1F, Math.max(0F, (l.at() + l.ticks() + 6 - t) / 6F));
            d = Math.min(d, 1F - (1F - DUCK) * Math.min(in, out));
        }
        return d;
    }

    /**
     * A sound at a time, from someone (a mourner's name, "ghost", "altar", "van"): the mourners never speak, they wail, sob, honk,
     * gasp, scream and faint (sounds/finale: tools/gen_finale_sounds.py). OfrendaScript plays them where that one is; the animatic
     * mixes them; the simulator checks they exist.
     */
    public record Cue(int at, String sound, String who, float volume, float pitch) {}

    public static final java.util.List<Cue> CUES = cues();

    private static java.util.List<Cue> cues() {
        java.util.List<Cue> l = new java.util.ArrayList<>();
        // the picture comes up on quiet weeping: it builds from here
        l.add(new Cue(OPEN - 6, "papon:finale.sob", "BIG", 0.7F, 0.82F));
        l.add(new Cue(OPEN + 28, "papon:finale.sniff", "FLAG", 0.8F, 1.1F));
        l.add(new Cue(OPEN + 52, "papon:finale.sob", "SMALL", 0.6F, 1.3F));
        l.add(new Cue(PLATE_PLACE + 20, "papon:finale.sob", "PLATE", 0.7F, 1.05F));
        // the taco: three bites between the sobs
        for (int i = 0; i < 3; i++) l.add(new Cue(SNACK + 16 + i * 18, "minecraft:entity.generic.eat", "PLATE", 0.7F, 1.1F + i * 0.05F));
        l.add(new Cue(SNACK + 24, "papon:finale.sob", "PLATE", 0.6F, 1.1F));
        l.add(new Cue(FLOWER_PLACE + 24, "papon:finale.sob", "FLOWER", 0.7F, 1.15F));
        // the procession sniffles its way in
        for (int i = 0; i < 7; i++) l.add(new Cue(PROCESSION + 60 + i * 23, i % 3 == 1 ? "papon:finale.sob" : "papon:finale.sniff", "CANDLE" + (i + 1),
                0.5F, 0.95F + 0.06F * (i % 4)));
        l.add(new Cue(HONK + 16, "papon:finale.honk", "SMALL", 1.0F, 1.0F));
        l.add(new Cue(HONK + 40, "papon:finale.sob", "SMALL", 0.7F, 1.3F));
        // the one-upping
        l.add(new Cue(W_FLOWER + 4, "papon:finale.wail2", "FLOWER", 0.85F, 1.15F));
        for (int i = 0; i < 5; i++) l.add(new Cue(W_FLOWER + 8 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.6F, 0.8F + (i % 2) * 0.1F));
        l.add(new Cue(W_BIG, "papon:finale.wail1", "BIG", 1.0F, 0.84F));
        l.add(new Cue(W_SMALL, "papon:finale.wail2", "SMALL", 0.9F, 1.38F));
        l.add(new Cue(W_BACK, "papon:finale.wail3", "CANDLE2", 0.7F, 1.12F));
        l.add(new Cue(W_BACK + 6, "papon:finale.wail1", "CANDLE5", 0.7F, 0.96F));
        l.add(new Cue(W_BACK + 12, "papon:finale.wail2", "CANDLE6", 0.7F, 1.22F));
        // the crescendo: all twelve
        String[] who = {"BIG", "FLAG", "SMALL", "PLATE", "FLOWER", "CANDLE1", "CANDLE3", "CANDLE4", "CANDLE7", "CANDLE2", "CANDLE5", "CANDLE6"};
        for (int i = 0; i < who.length; i++)
            l.add(new Cue(CRESCENDO + i * 3, "papon:finale.wail" + (1 + i % 3), who[i], i < 5 ? 0.8F : 0.5F, 0.86F + 0.045F * ((i * 5) % 11)));
        for (int i = 0; i < 4; i++) l.add(new Cue(CRESCENDO + 26 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.5F, 0.85F + (i % 2) * 0.1F));
        // ...cut short: sniffs, the ticket
        l.add(new Cue(NOTICE, "papon:finale.sniff", "FLAG", 0.9F, 1.1F));
        l.add(new Cue(NOTICE + 4 * NOTICE_GAP, "papon:finale.sniff", "SMALL", 0.7F, 1.3F));
        l.add(new Cue(NOTICE + 9 * NOTICE_GAP, "papon:finale.sniff", "CANDLE4", 0.6F, 1.0F));
        // the frame rattles, he sticks in it (squeaks), POP, the gasp, the flag, his landing
        for (int i = 0; i < 4; i++) l.add(new Cue(RATTLE + i * 3, "minecraft:block.wood.hit", "altar", 0.5F, 1.6F + i * 0.05F));
        for (int i = 0; i < 3; i++) l.add(new Cue(RISE + 12 + i * 11, "minecraft:entity.slime.squish", "altar", 0.6F, 1.4F + i * 0.1F));
        l.add(new Cue(POP, "papon:finale.pop", "altar", 1.0F, 1.0F));
        l.add(new Cue(SHOCK, "papon:finale.gasp", "altar", 1.0F, 1.0F));
        l.add(new Cue(SHOCK + 5, "minecraft:block.bamboo.fall", "FLAG", 0.8F, 1.2F));
        l.add(new Cue(LAND, "minecraft:block.wool.fall", "ghost", 0.8F, 0.8F));
        // the faint, the small one dropped
        l.add(new Cue(FAINT + 4, "papon:finale.sob", "BIG", 0.5F, 0.7F));
        l.add(new Cue(FAINT_LANDS, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        l.add(new Cue(FAINT + 12, "papon:finale.thud", "SMALL", 0.5F, 1.7F));
        // the glint on the ticket
        l.add(new Cue(SPOT, "minecraft:block.amethyst_block.chime", "altar", 1.0F, 1.5F));
        // the scream sends them running
        l.add(new Cue(FLEE, "papon:finale.scream", "altar", 1.0F, 1.0F));
        l.add(new Cue(FLEE + 6, "papon:finale.scream", "CANDLE3", 0.6F, 1.3F));
        l.add(new Cue(FLEE + 11, "papon:finale.scream", "PLATE", 0.6F, 0.9F));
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
