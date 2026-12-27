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

    /** Each line's length before it is recorded (the timeline lays out new lines from these until their takes exist). */
    private static final java.util.Map<String, Integer> FALLBACK = new java.util.HashMap<>();

    /** A boss's line, a band member's (voice/cast.json, voice/band.json), in ticks. */
    private static int castLen(String line, int fallback) { return len("cast_" + line, fallback); }

    private static int bandLen(String line, int fallback) { return len(line, fallback); }

    private static int len(String line, int fallback) {
        FALLBACK.putIfAbsent(line, fallback);
        return VoiceLines.ticks(line, fallback);
    }

    // ------------------------------------------------------------------ the black, the card, the night coming in
    /** "3 Days Later": in, held, out (white on black). */
    public static final int CARD_IN = 30, CARD_OUT = 100;
    /** The crickets come in before the picture. */
    public static final int CRICKETS = 112;
    /** The picture fades up (over FADE_UP ticks)... */
    public static final int OPEN = 140, FADE_UP = 26;
    /** ...on his photo: smirking off to the side, winking (a glint at TING); from PULL the camera backs off until the whole
     *  ofrenda is in it. Over to the wide at PORTRAIT_END. */
    public static final int TING = OPEN + 40, PULL = OPEN + 54, PORTRAIT_END = OPEN + 136;

    // ------------------------------------------------------------------ the wake
    /** The two with offerings come in from the dark, lay them down. */
    public static final int PLATE_PLACE = OPEN + 206, PLATE_DOWN = PLATE_PLACE + 26, BRING = PLATE_PLACE - 112;
    public static final int FLOWER_PLACE = PLATE_PLACE + 42, FLOWER_DOWN = FLOWER_PLACE + 26;
    /** The plate's bearer can't help it: takes a taco back off his plate and eats it, sobbing (three bites, SNACK_T). */
    public static final int SNACK = PLATE_PLACE + 72, SNACK_T = 70;
    /** The seven with candles come down the road in a line, heads bowed, and gather behind the five. */
    public static final int PROCESSION = PLATE_PLACE - 24;
    /** The small one blows its nose into its hanky: the honk 16 ticks in. */
    public static final int HONK = SNACK + 21;
    /** Then they try to out-grieve each other: the marigold's bearer over the altar's step, the big one to the sky (fountains),
     *  the small one (fountains sideways), the back row. */
    public static final int W_FLOWER = PLATE_PLACE + 236, W_BIG = W_FLOWER + 44, W_SMALL = W_BIG + 34, W_BACK = W_SMALL + 30;
    /** All twelve at once. */
    public static final int CRESCENDO = W_BACK + 26;

    // ------------------------------------------------------------------ the ticket
    /** Mid-wail a ticket drifts down out of the night; they stop dead one after another, mouths still open. */
    public static final int TICKET_FALL = CRESCENDO + 54, TICKET_LAND = TICKET_FALL + 90;
    /** Each mourner stops this long after the last (the order: OfrendaBlocking.NOTICE_ORDER). */
    public static final int NOTICE = TICKET_FALL + 8, NOTICE_GAP = 3;
    /** From here all of them follow it down together (m_track: the ticket's sway and fall from this far into it). */
    public static final int TRACK = TICKET_FALL + 46;
    /** The insert: FINALE. */
    public static final int INSERT = TICKET_LAND + 8;

    // ------------------------------------------------------------------ the photo comes alive
    /** The candles flare blue, the crickets stop; in the photo his shut eye opens, he glances one way, the other, and winks again. */
    public static final int GLOW = INSERT + 44, EYE_OPEN = GLOW + 14, LOOK_B = GLOW + 31, SMIRK = GLOW + 46;
    /** They crowd in on it, closer, closer (LEAN_IN: cut to their faces), and the frame rattles. */
    public static final int LEAN_IN = GLOW + 60, RATTLE = LEAN_IN + 12;
    /** His head comes out of the photo and sticks at the shoulders. He says so himself: "One moment, please!" */
    public static final int RISE = LEAN_IN + 30, STUCK_LINE = RISE + 32;
    /** POP, on "ENTRANCE!": out like a cork in a blast of blue light, petals and paper (they are blown back off their feet), up past
     *  the truck's roof, once round against the moon (from SKY), and down into a TA-DA in front of the altar. */
    /** (2026-12-23, the user: "really stale") He pushes from "I'm... making..." on (HEAVE1), and it is "an ENTRANCE!" itself that he comes out on. */
    public static final int HEAVE1 = STUCK_LINE + (int) (len("finale_entrance", 80) * 0.29F);
    public static final int POP = STUCK_LINE + (int) (len("finale_entrance", 80) * 0.775F), SKY = POP + 20, LAND = POP + 58;
    /** Dead silence, crickets; he holds it. Holds it. A second, smaller ta-da (TADA2)... */
    public static final int HUSH = LAND + 18, TADA2 = LAND + 86;
    /** ...and all twelve scream at once. The small one leaps into the big one's arms. */
    public static final int SHOCK = TADA2 + 34, HOP_T = 7;

    // ------------------------------------------------------------------ his public
    /** He takes the screaming for an ovation: a hand on his heart, waving it away. */
    public static final int PREEN = SHOCK + 22, APPLAUSE = PREEN + 8;
    /** ...and a deep bow. Mid-bow the big one goes over backward, stiff as a board (the small one drops out of its arms). */
    public static final int BOW = APPLAUSE + len("finale_applause", 70) + 2;
    public static final int FAINT = BOW + 22, FAINT_LANDS = FAINT + 20;
    /** He floats over to the small one to comfort it, a pat on the head (PAT): his hand goes clean through it. Twice. */
    public static final int SWOOP1 = FAINT_LANDS + 14, PAT = SWOOP1 + 20, PAT_T = 42;
    /** He looks at the hand. "Huh... I am dead." A beat. "...And I STILL look fantastic!" */
    public static final int DEAD = PAT + PAT_T, FANTASTIC = DEAD + len("finale_dead", 48) + 12;
    /** A candle-bearer, too scared to run, holds up its candle: "A candle? For ME?" He shuts his eyes, makes a wish, blows it out... */
    public static final int SWOOP2 = FANTASTIC + len("finale_fantastic", 46) + 6, CANDLE = SWOOP2 + 18;
    public static final int WISH = CANDLE + len("finale_candle", 83) + 2, BLOW = WISH + 26, BLOWN = BLOW + 7;
    /** ...and it looks at the smoke, at him, and goes over too. */
    public static final int CFAINT = BLOWN + 30, CFAINT_LANDS = CFAINT + 20;
    /** A shrug, to us, with a wink (WINK_AT). */
    public static final int EFFECT = CFAINT_LANDS + 10, WINK_AT = EFFECT + len("finale_effect", 63) - 12;

    // ------------------------------------------------------------------ the ticket is for him
    /** His eyes go to the altar: a ticket. He glides over to it and beckons; its ghost comes up out of it (TAKE), tumbling. */
    public static final int SPOT = EFFECT + len("finale_effect", 63) + 6, TICKET_LINE = SPOT + 12;
    public static final int STRUT = TICKET_LINE + 12, STRUT_T = 24, TAKE = STRUT + STRUT_T + 10, TURN_OUT = TAKE + 16;
    /** It hangs in front of him, upside down; he tips his head; a flick of the finger rights it (FLICK). He reads. */
    public static final int READ = TURN_OUT + 12, FLICK = READ + 18;
    /** "The FINALE?! ...Without ME?!" (one take; the scream from SCREAM_AT of it). */
    public static final int WITHOUT = READ + 70;
    public static final int SCREAM_AT = WITHOUT + (int) (len("finale_without", 70) * 0.58F);
    /** The scream blows the ticket away. A beat: they look at him... and everyone still standing runs screaming into the night. */
    public static final int FLEE = WITHOUT + len("finale_without", 70) + 8;
    /** He flies a little way after them: "Wait! Come back! Autographs are FREE today!" */
    public static final int CHASE = FLEE + 22, CHASE_T = 22;
    public static final int AUTOGRAPHS = CHASE + CHASE_T + 2;
    /** Nobody. Crickets again; his pen hand still up (ALONE), and then he lets it drop. */
    public static final int ALONE = AUTOGRAPHS + len("finale_autographs", 82), DEFLATE = ALONE + 36;
    /** Behind him the big one comes round and sits up. He hears it (PERK)... */
    public static final int BIG_WAKES = DEFLATE + 6, PERK = BIG_WAKES + 20;
    /** ...and comes down in front of it head first, hanging upside down, nose to nose: "You stayed! ...A TRUE fan." */
    public static final int SWOOP3 = PERK + 12, FAN = SWOOP3 + 34;
    /** It looks at him. He looks at it. Over it goes. */
    public static final int FFAINT = FAN + len("finale_fan", 50) + 20, FFAINT_LANDS = FFAINT + 9;

    // ------------------------------------------------------------------ late
    /** The right way up again; he looks at his bare wrist: "Wait... what time is it?", then up: just the moon. */
    public static final int UPRIGHT = FFAINT_LANDS + 12, TIME = UPRIGHT + 16;
    public static final int LOOKUP = TIME + len("finale_time", 34) - 4, MOON = LOOKUP + 20, MOON_T = 36;
    /** It lands on him: a blank stare, the camera crashing into his face (CRASH), and then the panic. */
    public static final int BLANK = MOON + MOON_T, CRASH = BLANK + 12, LATE = CRASH + 12;
    /** "The keys, the keys...": patting himself down, darting about. */
    public static final int KEYS = LATE + len("finale_late", 66) + 4;
    /** He stops dead. A long beat. "...Ah. Right." */
    public static final int REMEMBER = KEYS + len("finale_keys", 66) + 4, RIGHT = REMEMBER + 26;
    public static final int GENEROUS = RIGHT + len("finale_right", 42) + 8;

    // ------------------------------------------------------------------ the old van
    /** Along the truck's front to its corner, where the van was: he gave it away (2026-12-17, the user: "make it so that its not there
     *  and he summons the ghost version of it instead"). A look at the empty lot (VAN_LOOK), then the showman's flourish (SUMMON): the
     *  van's ghost squashes up out of a ball of soul fire, overshooting and settling (FORM_T, as the Skyline's fob makes it). */
    public static final int CORNER = GENEROUS + len("finale_generous", 64) + 6, CORNER_T = 46;
    public static final int VAN_LOOK = CORNER + CORNER_T, SUMMON = VAN_LOOK + 24, FORM_T = 22;
    /** Round the van's nose to the driver's door; he opens it (DOOR_OPEN: the door swings out), climbs in behind the wheel (CLIMB,
     *  CLIMB_T) and is sat at BOARD, the door shut after him (2026-12-17, the user: "look at how he does it in the fight in phase 1 so
     *  he actually opens the door and gets inside of it"; the walk through the van is gone). */
    public static final int WALK = SUMMON + FORM_T + 16, WALK_T = 46, DOOR_OPEN = WALK + WALK_T + 8, CLIMB = DOOR_OPEN + 12, CLIMB_T = 18;
    public static final int BOARD = CLIMB + CLIMB_T, DOOR_SHUT = BOARD + 3;
    public static final int RENTAL = BOARD + 24;
    /** The engine turns over, the lamps come on. */
    public static final int START = RENTAL + len("finale_rental", 46) + 14;
    public static final int DRIVE = START + 34;
    /** Back at the altar the big one comes round, sits up, sees the ghost van going, and faints again (m_wake: down at 2.9 s). */
    public static final int WAKE = DRIVE + 14, FAINT_AGAIN = WAKE + 58;

    // ================================================================== Act II: the road (docs/FINALE.md §6; the set: FinaleSet's road,
    // the blocking: Road). One scene with Act I, no fade between: a cut from the van leaving the lot to the road under the moon.
    /** The van small on the moonlit road, crawling along (the establishing shot). */
    public static final int ROAD = WAKE + 110;
    /** (2026-12-18, the user: Act II "too long", the jockey "too much", the pig beat shorter; "have him have a song on the radio, one of
     *  the arena songs, and have him sing along before he hits the pig") The radio plays Canción del Mariachi's intro over the road
     *  (from ROAD) and its first verse (SINGALONG), and he sings along with it, eyes shut, the van drifting. A pig in the road, in the
     *  lamps (PIG_SEEN): he honks (HONK_PIG) and runs it over (THROUGH: the radio cut dead), a puff and a porkchop (POOF), stopped
     *  (STOP). (THROWN_T: the pig's flight onto the verge, Road.pig.) */
    public static final int SONG_INTRO = 154, SINGALONG = ROAD + SONG_INTRO, PIG_SEEN = SINGALONG + 150, HONK_PIG = PIG_SEEN + 10,
            THROUGH = PIG_SEEN + 18, STOP = THROUGH + 34, THROWN_T = 16, POOF = THROUGH + THROWN_T + 3;
    /** Out of his window, looking back: "Ay. ...Lo siento, amigo." / "He was so young." / "...Smelled delicious, though." */
    public static final int SORRY = STOP + 10, YOUNG = SORRY + len("finale_sorry", 62) + 10, DELICIOUS = YOUNG + len("finale_young", 40) + 18;
    /** The pig's ghost comes up out of the porkchop, floats to the van and in through the passenger door (PIG_SIT): it comes with him.
     *  He has not noticed. Off again (GO), the radio back on (its second verse, until the engine dies at STALL). */
    public static final int PIG_RISE = DELICIOUS + len("finale_delicious", 52) + 6, PIG_SIT = PIG_RISE + 72, GO = PIG_SIT + 10;
    /** The mirror: he tips it to himself and leans in; no reflection (the pig's is there). "...Still gorgeous." To the pig: "Tell me
     *  honestly." It looks at him; an oink. "...I know." */
    public static final int MIRROR = GO + 30, GORGEOUS = MIRROR + 74, HONESTLY = GORGEOUS + len("finale_gorgeous", 40) + 18,
            OINK = HONESTLY + len("finale_honestly", 36) + 12, IKNOW = OINK + 30;
    /** The hill, the venue's searchlights over its crest (HILL); the engine coughs (ECTO) and dies (STALL), the van rolls back a
     *  little; he cranks it (COMEON). */
    public static final int HILL = IKNOW + len("finale_iknow", 26) + 24, ECTO = HILL + 70, STALL = ECTO + len("finale_ectoplasm", 60) + 8,
            COMEON = STALL + 26;
    /** Chin on the wheel: "...I should have asked El Gigante for a ride." (RIDE). The ground rumbles (RUMBLE): "...Gigante?" */
    public static final int RIDE = COMEON + len("finale_comeon", 52) + 30, RUMBLE = RIDE + len("finale_ride", 66) + 22, GIGANTE = RUMBLE + 26;
    /** La Mano, out of the field beside the road in a shower of earth (HAND, up over HAND_T): "NO NO NO, it was a JOKE!" (JOKE). It
     *  takes the van (GRAB), lifts it (LIFT_T), carries it up to the crest and sets it down (SET), lines up and flicks it like a
     *  marble (FLING): over the top it shoots, him pressed flat, and stops dead at the venue (STOP2). A thumbs up, and the hand sinks
     *  back into the hill (SINK). */
    public static final int HAND = GIGANTE + len("finale_gigante", 30) + 8, HAND_T = 40, JOKE = HAND + 18, GRAB = JOKE + len("finale_joke", 52) + 6;
    public static final int LIFT_T = 36, CARRY_T = 96, SET = GRAB + LIFT_T + CARRY_T, FLING = SET + 44, STOP2 = FLING + 56, SINK = FLING + 30;
    /** Pressed into his seat, hair everywhere: "...Gracias, gordo." He looks up (REVEAL): the venue. "Now THAT... is a venue." And
     *  the van coasts into its lot (COAST). */
    public static final int GRACIAS = STOP2 + 30, REVEAL = GRACIAS + len("finale_gracias", 44) + 14, VENUE = REVEAL + 50,
            COAST = VENUE + len("finale_venue", 58) + 10;

    // ================================================================== Act III: the line (Rope; docs/FINALE.md §7)
    // (2026-12-18, the user) "Papon is late to the finale... he IS the FINAL boss so he thinks he can get in but the mutants dont let
    // him... has to get set to the back of the line, and then a mariachi member gets noted that Papon is in line... 'JEFE??? Get in
    // here'... papon gets in and smirks at the mutants like 'see I told you'". Second pass (the same day): only he and the trumpeter
    // speak, every line answers what is in front of him, nobody stands still, the band plays once.
    /** The van coasts in and stops beside the Skyline (PARKED); the engine dies with a shudder (KEY_OFF); he gets out (OUT, over OUT_T,
     *  the driver's door open), looks from the Skyline to his van and pats its roof (LOOKS, PAT_ROOF): "Hm. It looks good on them." */
    public static final int PARKED = COAST + 70, KEY_OFF = PARKED + 8, OUT = KEY_OFF + 16, OUT_T = 26, LOOKS = OUT + OUT_T + 8,
            PAT_ROOF = LOOKS + 40, LOOKSGOOD = PAT_ROOF + 10;
    /** A cheer inside (CHEER): he turns to the venue, straightens up and floats off past the line to the doors (THUMP, over STROLL_T):
     *  "Excuse me. Pardon. Final boss, coming through." (EXCUSE); at the rope (ARRIVE). The whole line goes up: roaring, jumping up and down (UPROAR).
     *  He turns to them, touched: "Yes, yes, I love you TOO! ...Autographs AFTER the show." (AUTOGRAPH) Louder still (BOO2). He holds up the FINALE ticket (TICKET); a seagull
     *  snatches it (GULL): "HEY! That's MY ticket! ...You don't even LIKE music!" (NONO; WAIL: the second half of it, up at the bird). */
    public static final int CHEER = LOOKSGOOD + len("finale_looksgood", 40) + 8, THUMP = CHEER + 26, STROLL_T = 166, EXCUSE = THUMP + 91,
            ARRIVE = THUMP + STROLL_T, UPROAR = ARRIVE + 14, AUTOGRAPH = UPROAR + 54, BOO2 = AUTOGRAPH + len("finale_autograph", 84) + 2, TICKET = BOO2 + 50, GULL = TICKET + 28, NONO = GULL + 4, WAIL = NONO + (int) (len("finale_nono", 68) * 0.53F);
    /** "Gentlemen. Papon. The FINAL boss." (GENTLEMEN). The bouncers look at each other (LOOKAT). Down goes the rope, open goes the door (NEXT): he is
     *  touched, he steps up... a flat hand (PALM). It is for whoever is next in line: a Mutant Hoglin, over the top of him (HOGGO). It gets as far as its
     *  shoulders (JAM). They put theirs to it: "HIM?! He doesn't even FIT!" (FIT); in it goes like a cork (UNJAM). The two of them dust their hands off and
     *  point: the back of the line (BACK_LOOK). "I am the FINAL. BOSS. Without me, there IS no finale!" (FINALBOSS) "Do you know who I AM?!" (WHOAMI) */
    public static final int GENTLEMEN = NONO + len("finale_nono", 40) + 30, LOOKAT = GENTLEMEN + len("finale_gentlemen", 64) + 4,
            NEXT = LOOKAT + 30, PALM = NEXT + 22, HOGGO = PALM + 14, HOG_T = 58, JAM = HOGGO + HOG_T, HEAVE = JAM + 12, FIT = JAM + 30,
            UNJAM = HEAVE + 6 + 13 * (int) Math.ceil((FIT + len("finale_fit", 50) + 2 - HEAVE - 6) / 13.0), BACK_LOOK = UNJAM + 30,
            FINALBOSS = BACK_LOOK + 30, WHOAMI = FINALBOSS + len("finale_finalboss", 84) + 8;
    /** The east bouncer picks him up (SCRUFF) and walks him down the line, him hanging from its fist (CARRY, over HAUL_T), and sets him
     *  down at the very back, behind a huge Slime (DROP). The whole line cheers (HOORAY). */
    public static final int SCRUFF = WHOAMI + len("finale_whoami", 40) + 6, CARRY = SCRUFF + 16, HAUL_T = 106, DROP = CARRY + HAUL_T, HOORAY = DROP + 4;
    /** "Fine. I will WAIT." (WAIT_LINE), arms crossed. Two seconds; he leans to slip past it on the left, it hops into his way (SIDLE);
     *  on the right, it hops again (SIDLE2); he slaps it (SLAP): it splits in four (SPLIT), each a place ahead of him. "...Perfecto."
     *  At least he is not last any more: something very small hops into line behind him (TINY; Act IV's Mimicube: it gets in too). */
    public static final int WAIT_LINE = DROP + 72, SIDLE = WAIT_LINE + len("finale_wait", 36) + 22, SIDLE2 = SIDLE + 30, SLAP = SIDLE2 + 34,
            SPLIT = SLAP + 5, PERFECTO = SPLIT + 32;
    /** The crowd inside cheers (CLAPS). A door opens: the trumpeter steps out for air (OUTSIDE), mops his brow (MOP), looks down the line
     *  and back again (DOUBLE): "¿JEFE?! What are you doing out there? Get in here!" (JEFE, his own voice, waving him in). */
    public static final int TINY = PERFECTO + len("finale_perfecto", 28) + 2, CLAPS = TINY + 46, OUTSIDE = CLAPS + 24, MOP = OUTSIDE + 22,
            DOUBLE = MOP + 26, JEFE = DOUBLE + 14;
    /** He brightens (BACKUP) and floats back up the line past them all (over UP_T), between the bouncers (TOLD_AT). Two fingers to his eyes and up at the gull
     *  on the marquee (GULL_LOOK): it drops the ticket (LETFALL), which comes down over the west bouncer's face (ONFACE): "See? I told you." (TOLD) In he goes (ENTER). */
    public static final int BACKUP = JEFE + len("finale_jefe", 72) + 16, UP_T = 92, TOLD_AT = BACKUP + UP_T, GULL_LOOK = TOLD_AT + 2, LETFALL = GULL_LOOK + 21, ONFACE = LETFALL + 26,
            TOLD = ONFACE + 6, ENTER = TOLD + len("finale_told", 34) + 10;
    /** At the sill the trumpeter holds the door for him. "Wait, wait. Close it. ...I'm making an ENTRANCE." (CLOSEIT). It is closed (DOORSHUT). He shakes himself out (PREP), and
     *  winds up (SHUT: Act IV's people are in their places from here). */
    public static final int CLOSEIT = ENTER + 30, DOORSHUT = CLOSEIT + len("finale_closeit", 74) + 16, PREP = DOORSHUT + 2, SHUT = PREP + 50;

    // ------------------------------------------------------------------ Act IV: the show (docs/FINALE_ACT4.md; finale/Room, Show, Band, Wisps, Texts)
    // (2026-12-21, the user: "its the final wrap up of the whole modpack", "just the theme of that like its chill and happy and goofy"): he walks in on
    // everyone who ever tried to kill everyone, off work; reads whose night it is and introduces them; the whole song, the gags and the bar cut into it.
    /** He bursts in (ROOM): "BUENAS NOCHES!" (GREET1), the roar, "Listen to them. They LOVE me." (LOVE). Reverse: the cheer was for the roadie's mic stand (ROADIE). The four Wisps,
     *  (MAESTRO, 2026-12-25: all of them looking at a microphone stand, and one who is not: his singer, who held him three days ago. The hat off, running, arms out; straight through him.)
     *  in over his shoulder (WISPS), stopped dead before the whole party (THEYALL: three lines, WTALK apart). */
    public static final int MISSED_T = len("finale_missed", 119);
    public static final int ROOM = SHUT + 14, GREET1 = ROOM + 25, MISSME = GREET1 + (int) (len("finale_greet1", 50) * 0.54F), LOVE = GREET1 + len("finale_greet1", 50) + 26, ROADIE = LOVE + len("finale_love", 64) + 8, MAESTRO = ROADIE + 44, MISSED = MAESTRO + 104, WISPS = MISSED + MISSED_T + 33, THEYALL = WISPS + 62, WTALK = 48;
    /** The coat check (COAT): the Beheaded Knight hands in his sword; the kobold sees that he has no head, and has just the thing under the counter (HANDED); in the mirror (MIRROR4) he is very happy with it.
     *  Helvar at a table for two, by himself (SEAT). Orion walks up to the empty chair: "Is this seat taken?" (SEATQ) "I owe you an apology." (APOLOGY) "You owe me a drink."
     *  (OWEME), and Helvar pushes him his own (SLIDE). */
    public static final int COAT = THEYALL + 3 * WTALK + 14, HANDED = COAT + 154, MIRROR4 = COAT + 196;
    /** (TAKESEAT, 2026-12-22, the user: "The Paladin just slides into sitting in the chair rather than taking a seat in it"): he walks round to it, pulls it out, steps in front of it, sits. And he drinks what he is given. */
    public static final int SEAT = MIRROR4 + 74, SEATQ = SEAT + 44, APOLOGY = SEATQ + castLen("orion_seat", 32) + 36, TAKESEAT = APOLOGY + castLen("helvar_apology", 40) + 8, OWEME = TAKESEAT + 62,
            SLIDE = OWEME + castLen("orion_drink", 34) + 8;
    /** The support group (GROUP): "Did you guys get farmed too?" (FARMED) "Yeah." (YEAH1) "Yeah." (YEAH2) "...Yeah." (YEAH3) "I lasted twenty-four seconds." (SECS); the
     *  Enforcer pats his back (PATS). */
    public static final int GROUP = SLIDE + 98, FARMED = GROUP + 14, YEAH1 = FARMED + 66, YEAH2 = YEAH1 + 36, YEAH3 = YEAH2 + 40,
            SECS = YEAH3 + castLen("enforcer_yeah", 27) + 8, PATS = SECS + 28;
    /** Papon among them all, and the one boss nobody ever fought, the Sun Spirit (SUN): "And YOU! ...I have no idea who you are. Thank you for coming!" (GREET3) He is delighted. */
    public static final int SUN = PATS + 72, GREET3 = SUN + 24;
    /** The scariest thing in the room. Laughing (SLIME); behind the doors, explosions, things breaking, mutant zombies groaning (BOOM); nothing (QUIET4); the doors open and in hops one
     *  small slime (SLIME_IN), over what is left of them, up to the bar for a drink (SLIME_SIP). The Enforcer, on the next stool: a look (LOOKS4), and he moves his stool along (SCOOT), and again (SCOOT2). */
    public static final int SLIME = GREET3 + len("finale_greet3", 100) + 34, BOOM = SLIME + 34, BOOM_T = 96, QUIET4 = BOOM + BOOM_T, SLIME_IN = QUIET4 + 16, SLIME_SIP = SLIME_IN + 108, LOOKS4 = SLIME_SIP + 26,
            SCOOT = LOOKS4 + 26, SCOOT2 = SCOOT + 34, PHEW = SCOOT2 + 36;
    /** The machines' table (SCAN): "...Nice laser." (LASER) "Thank you. Cool bombs." (BOMBS) "I have a cup holder." (CUP) "...That IS impressive." (CUPNICE) Aptrgangr,
     *  who was his guard in the Frosted Prison, still is, a step behind him: no drink (GUARD4), no dinner (PUNCH4), no dancing (FLOOR4); the axe comes down between him and each (AXE1..3). "The prison is GONE." (PRISON) "...You don't even get PAID." (UNPAID) He thinks (THINKS4).
     *  At the bar together, and it is somebody else he keeps off (ATBAR4). Two mutant
     *  skeletons, about to kill each other (DAP); they crack up (DAPLAUGH), and the hands meet (DAPS, the clasp CLASP). */
    public static final int SCAN = PHEW + 6, LASER = SCAN + 40, BOMBS = LASER + castLen("harbinger_laser", 34) + 18, CUP = BOMBS + castLen("obliterator_bombs", 50) + 26, CUPNICE = CUP + 62,
            GUARD4 = CUPNICE + castLen("harbinger_cup", 44) + 20, AXE1 = GUARD4 + 46, PUNCH4 = GUARD4 + 82, AXE2 = PUNCH4 + 16, FLOOR4 = PUNCH4 + 42, AXE3 = FLOOR4 + 22, PRISON = FLOOR4 + 50, UNPAID = PRISON + castLen("maledictus_gone", 31) + 22, THINKS4 = UNPAID + castLen("maledictus_unpaid", 36) + 6, ATBAR4 = THINKS4 + 68, AXE4 = ATBAR4 + 26,
            DAP = ATBAR4 + 78, DAPLAUGH = DAP + 72, DAPS = DAPLAUGH + 34, CLASP = DAPS + 18;
    /** The cake (2026-12-22, the user's pick): the Roaring Knight takes up his sword over it (SWORD4) and everybody backs away; the dark, and one stroke (SLASH4); nothing; it falls into even slices (FALLS4);
     *  polite applause; and he serves (SERVE4). */
    public static final int CAKE4 = DAPS + 60, SWORD4 = CAKE4 + 26, SLASH4 = SWORD4 + 62, FALLS4 = SLASH4 + 34, SERVE4 = FALLS4 + 62;
    /** The trumpeter from the stage (MICCALL); he beams (HAPPY); up over everyone's heads to the stage, the whole party under him (WIDE4). */
    public static final int MICCALL = SERVE4 + 62, HAPPY = MICCALL + bandLen("finale_mic", 49) + 6, WIDE4 = HAPPY + 26;
    /** At the mic: "You all came back from the dead tonight... for ONE reason." (ANN_ONE); the card (CARD4), read, and read again, closer: "...It's not ME?" (ANN_NOT). He cannot have
     *  it: over, shaken, up to the light (CRAZY). Then he sees who is waiting (SOFT): "...Well. It IS their night." (ANN_NIGHT). "Ladies and gentlemen... and other things with too many
     *  heads..." (GROIDS; HEADS: some of them look up) "THE GROIDS!" (NAMED) Dark (DIM), and four small lights (LIGHTS4). */
    public static final int ANN_ONE = WIDE4 + 92, CARD4 = ANN_ONE + len("finale_ann_one", 100) + 4, ANN_NOT = CARD4 + 106, CRAZY = ANN_NOT + len("finale_ann_not", 30) + 14, SOFT = CRAZY + 66,
            ANN_NIGHT = SOFT + 28, GROIDS = ANN_NIGHT + len("finale_ann_night", 70) + 22,
            HEADS = GROIDS + 38, NAMED = GROIDS + Math.round(len("finale_groids", 100) * 0.68F), DIM = GROIDS + len("finale_groids", 100) + 10, LIGHTS4 = DIM + 26;
    /** The four, one at a time: the line (ANN_X), and them in their own Wisp's light (IN_X). mex, the Tempest up, and the front rows lean back from it (FLINCH). Zero, and five small
     *  ones who look up at him, and down (TRIO); "That Zero guy mined a lot of netherite. I wonder where that all went." (NETHERITE), and the chest beside him. blindhustler. melvin, who was too busy
     *  building to do anything notable; but he's got a NICE basement (RENT4). */
    public static final int ANN_MEX = LIGHTS4 + 56, IN_MEX = ANN_MEX + len("finale_ann_mex", 130) + 12, FLINCH = IN_MEX + 74, ANN_ZERO = FLINCH + 46, IN_ZERO = ANN_ZERO + len("finale_ann_zero", 110) + 14,
            TRIO = IN_ZERO + 54, NETHERITE = TRIO + 84, ANN_BLIND = NETHERITE + 96, IN_BLIND = ANN_BLIND + len("finale_ann_blind", 142) + 26,
            ANN_MELVIN = IN_BLIND + 56, RENT4 = ANN_MELVIN + Math.round(len("finale_ann_melvin", 150) * 0.52F), IN_MELVIN = ANN_MELVIN + len("finale_ann_melvin", 150) + 10;
    /** The doors open again: the five who were there at the start (BACK4), up through the middle of the room. "Amigos! What are you waiting for? Get UP here!" (GETUP) and up they go (UP4), for the
     *  whole night. "Make some NOISE!" (ANN_GO). */
    public static final int BACK4 = IN_MELVIN + 56, WALK5 = 104, GETUP = BACK4 + 96, UP4 = Math.max(BACK4 + WALK5 + 4, GETUP + len("finale_getup", 70) + 2), ANN_GO = UP4 + 84, CLICKS = ANN_GO + len("finale_ann_go", 70) + 26;
    /** A click of the sticks: the song's half-time beat, in ticks. */
    public static final float CLICK_T = 13.0F;
    public static final int SONG = CLICKS + 52;

    /** When the record is {@code s} seconds in, in scene ticks (it never stops: the power goes in its own quiet part). */
    public static int at(double s) { return SONG + (int) Math.round(s * 20); }

    /** The same, on the nearest foot-tap: where the picture is cut. */
    public static int beat(double s) { return at(Beat.snap(s)); }

    /** The record's second file takes over from its first. */
    static final int SPLIT_T = at(Beat.SPLIT);
    /** And is over: a held sound goes round and round, so it is let go of here (2026-12-22, the user: "the music loops over"). */
    static final int RECORD_END = at(193.5);

    /** The Chariot in the middle of the crowd (BOOTH4): "I actually like this song." (ILIKE), his face goes round (FACE4); "Yeah. It's not too bad." (NOTBAD) Paimon, beside him. The horns
     *  (HORNS4). Junk (JUNK, four lines from it). The arm wrestle decided (SLAM): "Best of three?" (THREE). Bowling (BOWL4, the strike STRIKE). Somebody too big for the door (EYE4): the
     *  straw reaches him (STRAW4), and he drinks (GULP). Three heads and one drink (HYDRA4). Junk, the greeting (CHICKEN4). */
    public static final int BOOTH4 = beat(8.0), ILIKE = BOOTH4 + 16, FACE4 = ILIKE + castLen("azazel_like", 40) + 2, NOTBAD = FACE4 + 30, HORNS4 = Math.max(beat(15.6), NOTBAD + castLen("paimon_notbad", 40) + 10), JUNK = beat(19.4), WRESTLE4 = beat(28.6), SLAM = beat(31.0), THREE = SLAM + 52,
            BOWL4 = beat(35.5), STRIKE = beat(38.2), HEADOFF = STRIKE - 25, EYE4 = beat(41.4), STRAW4 = EYE4 + 46, GULP = EYE4 + 66, CHORUS1 = beat(47.4), HYDRA4 = beat(49.6), CHICKEN4 = beat(54.6), PATS4 = CHICKEN4 + 48, HURL4 = PATS4 + 22, GLUM4 = HURL4 + 40;
    /** The horns: the muchachas at the bar: "Hola, muchachas..." (HOLA); a pat (PAT_HAND); off to dance with somebody alive (TAKEN); he slumps
     *  (SLUMP): "...and I can't get ONE dance." (ONEDANCE) */
    public static final int HOLA = beat(61.6), PAT_HAND = HOLA + len("finale_hola", 40) + 24, TAKEN = PAT_HAND + 26, SLUMP = TAKEN + 24, ONEDANCE = SLUMP + 8;
    /** Ignis: the clap on the back (CLAP), two fingers (TWO), the drinks (DRINKS), through (THROUGH4), the soul fire (SOULFIRE), lifted
     *  (LIFT): "You haven't changed, have you?" (CHANGED) "Ten thousand years, amigo..." (WHYSTART); the band; "...you were VERY notable."
     *  (NOTABLE) The laugh (LAUGH), the clink on chorus two (CLINK). */
    public static final int CLAP = ONEDANCE + len("finale_onedance", 110) + 12, TWO = CLAP + 14, DRINKS = TWO + 12, THROUGH4 = DRINKS + 12,
            SOULFIRE = THROUGH4 + 14, LIFT = SOULFIRE + 16, CHANGED = LIFT + 10, WHYSTART = CHANGED + castLen("ignis_changed", 36) + 8,
            NOTABLE = Math.max(WHYSTART + len("finale_whystart", 80) + 54, beat(94.65) - len("finale_notable", 96) - 46), LAUGH = NOTABLE + len("finale_notable", 96) + 6, CLINK = LAUGH + 40;
    /** The mutant creeper, trying to hold it in (HOLDIN, and he does not: LETGO; Papon has left the bar meanwhile, HOLDDRINK..GOES, unseen). Papon beside blindhustler, back to back, on a guitar
     *  that is not there (AIR4); a wolf goes by with a mutant skeleton's arm (ARM4); Gerbin says hi (HI). While he talks to Ignis, four machines do the robot (ROBOT4), and do not know why everybody is clapping (PUZZLED4). */
    public static final int HOLDIN = beat(98.6) + 8, LETGO = HOLDIN + 40, HOLDDRINK = HOLDIN, GOES = HOLDDRINK + 40, AIR4 = beat(103.9), ARM4 = beat(106.2), HI4 = beat(110.0), HI = HI4 + 10, ROBOT4 = WHYSTART + 84, PUZZLED4 = ROBOT4 + 58;
    /** Outside, Tremorzilla dances to it (OUT4), and his tail takes the power pole with it (DARK4: the drums drop out of the record there). He freezes; something very big stands up
     *  behind him (RISE4), and he hangs his head (SHAME). In the dark: two eyes (CAVE), everybody frightened; a torch (TORCH), held up so the band can see. The four Wisps are lanterns
     *  over everyone (LANTERNS); "Remember the first night?" "Best night ever." (REMEMBER4). His father stands the pole back up (POLE_UP). Everything back on (BURST4). */
    public static final int OUT4 = beat(112.9), DARK4 = at(115.1), RISE4 = at(116.2), SHAME = at(117.9), CAVE = at(120.0), TORCH = CAVE + 48, REMEMBER4 = at(125.0), LANTERNS = REMEMBER4 - 26, POLE_UP = at(131.7), BURST4 = at(134.41);
    /** The Enforcer goes down on one knee to his king (GATE4): "My king. The gate held." (HELD) "I never doubted it, old friend." (DOUBT) And to Helvar: "And YOU. You locked me in a box."
     *  (YOU) "And your throne is VERY uncomfortable." (BOX4), and the two of them laugh (MIRTH). The horns again
     *  (HORNS5). The Ur-Ghast has something in all of its eyes (SOB). The Skyvern has passengers (SKYV). Three dancers, one of them very small (BIGS). All of them (RIDE4). */
    public static final int GATE4 = beat(136.6), HELD = GATE4 + 8, DOUBT = HELD + castLen("enforcer_gate", 53) + 6, YOU = DOUBT + castLen("ignis_doubt", 48) + 10, BOX4 = YOU + castLen("ignis_box", 70) + 6,
            MIRTH = BOX4 + castLen("helvar_box", 48) + 2, HORNS5 = Math.max(beat(149.2), MIRTH + 34), SOB = beat(153.6), SKYV = beat(155.6), BIGS = beat(158.4), RIDE4 = beat(160.6), CHORUS3 = beat(167.6);
    /** The last chorus (CHORUS3): he surfs over everyone in a flamingo (SURF). Then what everything was for: her tap (TAP), "...For me?" (FORME), "...Banger." (BANGER), the horns once more
     *  (HORNS6), two at the window with a straw each (STRAWS), "How much per drink?" (PAID, Helvar, to the kobold behind the bar) "Do you take soul pay?" (SOULPAY), and out with the ledger (LEDGER4). The last hit (LAST4, LASTHIT); and while it rings out, "Junk to you too!" (JUNKTOO). */
    public static final int SURF = CHORUS3 + 30, TAP = beat(172.0), FORME = TAP + 16, BANGER4 = beat(174.7), BANGER = BANGER4 + 14, HORNS6 = beat(177.0) + 3, THROWN = 20, STRAWS = beat(180.1),
            PAID4 = beat(181.6), PAID = PAID4 + 8, SOULPAY = PAID + castLen("helvar_howmuch", 33) + 22, LEDGER4 = SOULPAY + 10, LAST4 = beat(187.4), LASTHIT = beat(188.47), JUNKTOO = LASTHIT + 74;
    /** The Harbinger with the camera: something red, warming up (CHARGE4), fired over everybody (ZAP): "Whoops. Wrong setting." (WHOOPS) "Hold still. Smile." (SMILE4); everybody piles in for it (LENS), and the picture (FLASH4): from there to the end the whole room is that one instant ({@link #held}). */
    public static final int SQUEEZE = JUNKTOO + 62, CHARGE4 = SQUEEZE + 4, ZAP = CHARGE4 + 26, WHOOPS = ZAP + 22, SMILE4 = WHOOPS + castLen("harbinger_whoops", 46) + 12, LENS = SMILE4 + castLen("harbinger_smile", 47) + 6, FLASH4 = LENS + 40;
    /** Where the picture is taken from: close, a little over their heads, on the middle of the stage. */
    public static final net.minecraft.world.phys.Vec3 LENS_EYE = new net.minecraft.world.phys.Vec3(13.5, FinaleSet.TOP + 4.4, 594.7);
    /** Over the still picture the pack's own title comes up, slowly (LOGO, over LOGO_T), and stays a while; then all of it goes to black (FADE_OUT), and on the black the last words
     *  (THANKS .. THANKS_OUT): "Thank you for playing, I love all you guys" (the user, 2026-12-22). */
    public static final int LOGO = FLASH4 + 100, LOGO_T = 80, FADE_OUT = LOGO + LOGO_T + 140, FADE_T = 60;
    public static final int THANKS = FADE_OUT + FADE_T + 14, THANKS_T = 30, THANKS_OUT = THANKS + THANKS_T + 180;
    public static final int END = THANKS_OUT + THANKS_T + 30;

    /** The time everybody in the scene is at: the clock's, until the picture; then the instant it was taken, for good (the user, 2026-12-22: "the cheesy 80s freeze frame"). The camera, the
     *  sounds, the flash and the fade go on. */
    public static float held(float t) { return t >= FLASH4 && t < END ? FLASH4 : t; }

    /** GeckoLib blends this long into a new clip and only then starts it: clips are asked for this early (OfrendaScript.dress). */
    public static final float BLEND = 3;

    /** One of his lines: when it starts and its id (sound voice.boss2.ID, subtitle speech.papon.boss2.ID). */
    public record Line(int at, String id) {
        public int ticks() { return VoiceLines.ticks(id, FALLBACK.getOrDefault(id, 40)); }
        public boolean on(float t) { return t >= at && t < at + ticks(); }
    }

    /** Every line in Act I, in order: all of them his own, made for the finale (tools/gen_boss_voice.py, finale_master, ACT). */
    public static final java.util.List<Line> LINES = java.util.List.of(new Line(STUCK_LINE, "finale_entrance"), new Line(APPLAUSE, "finale_applause"),
            new Line(DEAD, "finale_dead"), new Line(FANTASTIC, "finale_fantastic"), new Line(CANDLE, "finale_candle"), new Line(EFFECT, "finale_effect"),
            new Line(TICKET_LINE, "finale_ticket"), new Line(WITHOUT, "finale_without"), new Line(AUTOGRAPHS, "finale_autographs"),
            new Line(FAN, "finale_fan"), new Line(TIME, "finale_time"), new Line(LATE, "finale_late"), new Line(KEYS, "finale_keys"),
            new Line(RIGHT, "finale_right"), new Line(GENEROUS, "finale_generous"), new Line(RENTAL, "finale_rental"),
            // Act II
            new Line(SORRY, "finale_sorry"), new Line(YOUNG, "finale_young"), new Line(DELICIOUS, "finale_delicious"), new Line(GORGEOUS, "finale_gorgeous"),
            new Line(HONESTLY, "finale_honestly"), new Line(IKNOW, "finale_iknow"),
            new Line(ECTO, "finale_ectoplasm"), new Line(COMEON, "finale_comeon"), new Line(RIDE, "finale_ride"),
            new Line(GIGANTE, "finale_gigante"), new Line(JOKE, "finale_joke"), new Line(GRACIAS, "finale_gracias"), new Line(VENUE, "finale_venue"),
            // Act III
            new Line(LOOKSGOOD, "finale_looksgood"), new Line(EXCUSE, "finale_excuse"),
            new Line(AUTOGRAPH, "finale_autograph"), new Line(NONO, "finale_nono"), new Line(GENTLEMEN, "finale_gentlemen"), new Line(FIT, "finale_fit"), new Line(FINALBOSS, "finale_finalboss"),
            new Line(WHOAMI, "finale_whoami"), new Line(WAIT_LINE, "finale_wait"), new Line(PERFECTO, "finale_perfecto"), new Line(TOLD, "finale_told"),
            new Line(CLOSEIT, "finale_closeit"),
            // Act IV
            new Line(GREET1, "finale_greet1"), new Line(LOVE, "finale_love"), new Line(GREET3, "finale_greet3"),
            new Line(ANN_ONE, "finale_ann_one"), new Line(ANN_NOT, "finale_ann_not"), new Line(ANN_NIGHT, "finale_ann_night"), new Line(GROIDS, "finale_groids"),
            new Line(ANN_MEX, "finale_ann_mex"), new Line(ANN_ZERO, "finale_ann_zero"), new Line(ANN_BLIND, "finale_ann_blind"),
            new Line(ANN_MELVIN, "finale_ann_melvin"), new Line(GETUP, "finale_getup"), new Line(ANN_GO, "finale_ann_go"), new Line(HOLA, "finale_hola"),
            new Line(ONEDANCE, "finale_onedance"), new Line(WHYSTART, "finale_whystart"), new Line(NOTABLE, "finale_notable"),
            new Line(FORME, "finale_forme"));

    /** A line from someone else, from {@code who} (a {@link Rope} actor's name): Act III's trumpeter (a band member: sound voice.band.ID,
     *  subtitle speech.papon.band.ID); Act IV's bosses, "cast_X" (sound voice.cast.X, subtitle speech.papon.cast.X: Groid World's own
     *  recorded lines and new ones cloned there in their voices, shipped here so Papon never needs Groid World). */
    public record Said(int at, String id, String who, String name, int color) {
        public int ticks() { return VoiceLines.ticks(id, FALLBACK.getOrDefault(id, 40)); }
        public boolean on(float t) { return t >= at && t < at + ticks(); }
        public boolean cast() { return id.startsWith("cast_"); }
        /** Its sound event's path (papon:...) and subtitle key. */
        public String sound() { return cast() ? "voice.cast." + id.substring(5) : "voice.band." + id; }
        public String subtitle() { return cast() ? "speech.papon.cast." + id.substring(5) : "speech.papon.band." + id; }
    }

    public static final java.util.List<Said> SAID = java.util.List.of(new Said(JEFE, "finale_jefe", "trumpeter", "Mariachi", 0xE05A4E),
            new Said(MISSED, "finale_missed", "maestro", "Maestro", 0xE05A4E),
            // Act IV: the bosses in their own voices (new lines, cloned: no fight line is reused)
            new Said(SEATQ, "cast_orion_seat", "orion", "Orion", 0xC8D0D8), new Said(APOLOGY, "cast_helvar_apology", "helvar", "Helvar", 0xB0A8C8), new Said(OWEME, "cast_orion_drink", "orion", "Orion", 0xC8D0D8),
            new Said(YEAH3, "cast_enforcer_yeah", "enforcer", "Hadean Enforcer", 0xD05A3C),
            new Said(LASER, "cast_harbinger_laser", "harbinger", "The Harbinger", 0xFF4040), new Said(BOMBS, "cast_obliterator_bombs", "obliterator", "The Obliterator", 0xC05030), new Said(CUPNICE, "cast_harbinger_cup", "harbinger", "The Harbinger", 0xFF4040),
            new Said(PRISON, "cast_maledictus_gone", "maledictus", "Maledictus", 0x40D8B0), new Said(UNPAID, "cast_maledictus_unpaid", "maledictus", "Maledictus", 0x40D8B0), new Said(MICCALL, "finale_mic", "trumpeter", "Mariachi", 0xE05A4E),
            new Said(ILIKE, "cast_azazel_like", "chariot", "Azazel", 0xFF9A3C), new Said(NOTBAD, "cast_paimon_notbad", "paimon", "Paimon", 0xE0C070), new Said(THREE, "cast_enforcer_three", "enforcer", "Hadean Enforcer", 0xD05A3C),
            new Said(CHANGED, "cast_ignis_changed", "ignis", "Ignis", 0x4FA8FF), new Said(LAUGH, "cast_ignis_laugh", "ignis", "Ignis", 0x4FA8FF),
            new Said(HELD, "cast_enforcer_gate", "enforcer", "Hadean Enforcer", 0xD05A3C), new Said(DOUBT, "cast_ignis_doubt", "ignis", "Ignis", 0x4FA8FF),
            new Said(YOU, "cast_ignis_box", "ignis", "Ignis", 0x4FA8FF), new Said(BOX4, "cast_helvar_box", "helvar", "Helvar", 0xB0A8C8),
            new Said(BANGER, "cast_maledictus_banger", "maledictus", "Maledictus", 0x40D8B0), new Said(PAID, "cast_helvar_howmuch", "helvar", "Helvar", 0xB0A8C8), new Said(SOULPAY, "cast_helvar_soulpay", "helvar", "Helvar", 0xB0A8C8), new Said(WHOOPS, "cast_harbinger_whoops", "harbinger", "The Harbinger", 0xFF4040), new Said(SMILE4, "cast_harbinger_smile", "harbinger", "The Harbinger", 0xFF4040));

    static {
        len("finale_excuse", 70);
        castLen("enforcer_three", 30);
        castLen("helvar_howmuch", 33);
        castLen("helvar_soulpay", 42);
        castLen("ignis_laugh", 34);
        castLen("azazel_like", 37);
        castLen("maledictus_banger", 27);
        len("finale_getup", 60);
        len("finale_forme", 26);
    }

    /** The line he is saying at {@code t}, or null. */
    public static Line saying(float t) {
        for (Line l : LINES) if (l.on(t)) return l;
        return null;
    }

    private static float ducked(float t, int at, int ticks) {
        float in = Math.min(1F, Math.max(0F, (t - at + 4) / 4F)), out = Math.min(1F, Math.max(0F, (at + ticks + 6 - t) / 6F));
        return 1F - (1F - DUCK) * Math.min(in, out);
    }

    /** Everything else ducks under his voice (VoiceDuck's rule for the fight): 1, or DUCK while he talks (eased over 4 ticks). */
    public static final float DUCK = 0.45F;

    public static float duck(float t) {
        float d = 1F;
        for (Line l : LINES) d = Math.min(d, ducked(t, l.at(), l.ticks()));
        for (Said l : SAID) d = Math.min(d, ducked(t, l.at(), l.ticks()));
        return d;
    }

    /** What is always there (a crowd, a street, crickets) under the talk: a little down, slowly, and it stays down from one line to the next, so that it never seems to stop and start
     *  (2026-12-22, the user: "you would think the background sound for crowds and stuff would continue to play"). */
    public static float bed(float t) {
        float d = 0;
        for (Line l : LINES) d = Math.max(d, near(t, l.at(), l.ticks()));
        for (Said l : SAID) d = Math.max(d, near(t, l.at(), l.ticks()));
        return 1F - 0.35F * d;
    }

    private static float near(float t, int at, int ticks) { return window(t, at - 14, at, at + ticks + 16, at + ticks + 50); }

    /**
     * A sound at a time, from someone (a mourner's name, "ghost", "altar", "van"): the mourners never speak, they wail, sob, honk,
     * gasp, scream and faint (sounds/finale: tools/gen_finale_sounds.py). OfrendaScript plays them where that one is; the animatic
     * mixes them; the simulator checks they exist.
     */
    public record Cue(int at, String sound, String who, float volume, float pitch) {}

    public static final java.util.List<Cue> CUES = cues();

    private static java.util.List<Cue> cues() {
        java.util.List<Cue> l = new java.util.ArrayList<>();
        // his photo, the glint on his tooth; quiet weeping behind us as the camera backs off
        l.add(new Cue(TING, "papon:finale.ting", "altar", 0.8F, 1.0F));
        l.add(new Cue(PULL + 4, "papon:finale.sniff", "FLAG", 0.8F, 1.1F));
        l.add(new Cue(PULL + 26, "papon:finale.sob", "BIG", 0.7F, 0.82F));
        l.add(new Cue(PULL + 56, "papon:finale.sob", "SMALL", 0.6F, 1.3F));
        l.add(new Cue(PORTRAIT_END + 24, "papon:finale.sob", "FLAG", 0.7F, 1.05F));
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
        for (int i = 0; i < 4; i++) l.add(new Cue(W_FLOWER + 8 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.6F, 0.8F + (i % 2) * 0.1F));
        l.add(new Cue(W_BIG, "papon:finale.wail1", "BIG", 1.0F, 0.84F));
        l.add(new Cue(W_SMALL, "papon:finale.wail2", "SMALL", 0.9F, 1.38F));
        l.add(new Cue(W_BACK, "papon:finale.wail3", "CANDLE2", 0.7F, 1.12F));
        l.add(new Cue(W_BACK + 6, "papon:finale.wail1", "CANDLE5", 0.7F, 0.96F));
        l.add(new Cue(W_BACK + 12, "papon:finale.wail2", "CANDLE6", 0.7F, 1.22F));
        // the crescendo: all twelve
        String[] who = {"BIG", "FLAG", "SMALL", "PLATE", "FLOWER", "CANDLE1", "CANDLE3", "CANDLE4", "CANDLE7", "CANDLE2", "CANDLE5", "CANDLE6"};
        for (int i = 0; i < who.length; i++)
            l.add(new Cue(CRESCENDO + i * 3, "papon:finale.wail" + (1 + i % 3), who[i], i < 5 ? 0.8F : 0.5F, 0.86F + 0.045F * ((i * 5) % 11)));
        for (int i = 0; i < 3; i++) l.add(new Cue(CRESCENDO + 24 + i * 9, "minecraft:block.wood.hit", "FLOWER", 0.5F, 0.85F + (i % 2) * 0.1F));
        // ...cut short: sniffs, the ticket
        l.add(new Cue(NOTICE, "papon:finale.sniff", "FLAG", 0.9F, 1.1F));
        l.add(new Cue(NOTICE + 4 * NOTICE_GAP, "papon:finale.sniff", "SMALL", 0.7F, 1.3F));
        l.add(new Cue(NOTICE + 9 * NOTICE_GAP, "papon:finale.sniff", "CANDLE4", 0.6F, 1.0F));
        // the photo comes alive: the candles go blue, the glint again, the frame rattles, he sticks in it (squeaks, every heave)
        l.add(new Cue(GLOW, "papon:finale.shimmer", "altar", 1.0F, 1.0F));
        l.add(new Cue(SMIRK + 3, "papon:finale.ting", "altar", 0.8F, 1.12F));
        for (int i = 0; i < 6; i++) l.add(new Cue(RATTLE + i * 3, "minecraft:block.wood.hit", "altar", 0.5F + 0.04F * i, 1.5F + i * 0.06F));
        l.add(new Cue(RATTLE + 4, "papon:finale.gasp", "CANDLE1", 0.6F, 1.1F));
        for (int i = 0; i < 2; i++) l.add(new Cue(RISE + 8 + i * 11, "minecraft:entity.slime.squish", "altar", 0.6F, 1.4F + i * 0.1F));
        for (int i = 0; i < 3; i++) {
            l.add(new Cue(HEAVE1 + i * 12, "minecraft:entity.slime.squish", "altar", 0.45F, 1.3F + i * 0.18F));
            l.add(new Cue(HEAVE1 + 6 + i * 12, "minecraft:block.wood.hit", "altar", 0.6F, 0.8F + i * 0.15F));
        }
        // POP, the blast, his flight, the dive, the landing
        l.add(new Cue(POP, "papon:finale.pop", "altar", 1.0F, 0.9F));
        l.add(new Cue(POP + 1, "papon:finale.burst", "altar", 1.0F, 1.0F));
        l.add(new Cue(POP + 5, "minecraft:block.bamboo.fall", "FLAG", 0.8F, 1.2F));
        l.add(new Cue(POP + 8, "papon:finale.thud", "PLATE", 0.4F, 1.5F));
        l.add(new Cue(SKY, "papon:finale.swoosh", "ghost", 1.0F, 1.0F));
        l.add(new Cue(LAND - 16, "papon:finale.swoosh", "ghost", 1.0F, 0.8F));
        l.add(new Cue(LAND, "papon:finale.burst", "ghost", 0.7F, 1.4F));
        // dead silence. Crickets
        l.add(new Cue(HUSH, "papon:finale.crickets", "altar", 0.9F, 1.0F));
        l.add(new Cue(TADA2 + 2, "papon:finale.ting", "ghost", 0.35F, 0.7F));
        // ...and they scream
        l.add(new Cue(SHOCK, "papon:finale.scream", "altar", 1.0F, 1.0F));
        l.add(new Cue(SHOCK + 2, "papon:finale.scream", "SMALL", 0.7F, 1.4F));
        l.add(new Cue(SHOCK + 4, "papon:finale.gasp", "CANDLE4", 0.7F, 0.9F));
        // the faint, the small one dropped
        l.add(new Cue(FAINT + 4, "papon:finale.sob", "BIG", 0.5F, 0.7F));
        l.add(new Cue(FAINT_LANDS, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        l.add(new Cue(FAINT + 12, "papon:finale.thud", "SMALL", 0.5F, 1.7F));
        // the pat that goes through
        l.add(new Cue(SWOOP1, "papon:finale.swoosh", "ghost", 0.4F, 1.3F));
        l.add(new Cue(PAT + 13, "papon:finale.phase", "SMALL", 0.8F, 1.0F));
        l.add(new Cue(PAT + 26, "papon:finale.phase", "SMALL", 0.8F, 1.12F));
        // the candle: the wish, the breath, out
        l.add(new Cue(SWOOP2, "papon:finale.swoosh", "ghost", 0.4F, 1.4F));
        l.add(new Cue(BLOW, "papon:finale.blow", "ghost", 0.9F, 1.0F));
        l.add(new Cue(BLOWN, "minecraft:block.candle.extinguish", "CANDLE3", 1.0F, 1.0F));
        l.add(new Cue(BLOWN + 18, "papon:finale.sniff", "CANDLE3", 0.8F, 1.35F));
        l.add(new Cue(CFAINT_LANDS, "papon:finale.thud", "CANDLE3", 0.9F, 1.35F));
        l.add(new Cue(WINK_AT + 3, "papon:finale.ting", "ghost", 0.6F, 1.0F));
        // the glint on the ticket; its ghost comes up out of it; the flick
        l.add(new Cue(SPOT, "minecraft:block.amethyst_block.chime", "altar", 1.0F, 1.5F));
        l.add(new Cue(STRUT, "papon:finale.swoosh", "ghost", 0.35F, 1.2F));
        l.add(new Cue(TAKE, "papon:finale.phase", "altar", 0.9F, 1.4F));
        l.add(new Cue(FLICK, "minecraft:item.book.page_turn", "ghost", 1.0F, 1.3F));
        // the scream sends them running
        l.add(new Cue(SCREAM_AT, "papon:finale.burst", "ghost", 0.5F, 0.7F));
        l.add(new Cue(FLEE, "papon:finale.scream", "altar", 1.0F, 1.0F));
        l.add(new Cue(FLEE + 6, "papon:finale.scream", "CANDLE5", 0.6F, 1.3F));
        l.add(new Cue(FLEE + 11, "papon:finale.scream", "PLATE", 0.6F, 0.9F));
        l.add(new Cue(CHASE, "papon:finale.swoosh", "ghost", 0.5F, 1.1F));
        // nobody. Crickets
        l.add(new Cue(ALONE + 2, "papon:finale.crickets", "altar", 0.8F, 1.0F));
        // the true fan
        l.add(new Cue(BIG_WAKES + 10, "papon:finale.sniff", "BIG", 0.8F, 0.75F));
        l.add(new Cue(SWOOP3, "papon:finale.swoosh", "ghost", 0.5F, 1.2F));
        l.add(new Cue(FFAINT - 6, "papon:finale.gasp", "BIG", 0.6F, 0.8F));
        l.add(new Cue(FFAINT_LANDS, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        // late: the crash into his face; patting himself down
        l.add(new Cue(CRASH, "papon:finale.swoosh", "ghost", 0.7F, 0.6F));
        l.add(new Cue(SUMMON - 2, "papon:skyline.summon", "van", 0.9F, 0.75F));
        l.add(new Cue(SUMMON + FORM_T - 4, "papon:finale.pop", "van", 0.6F, 0.8F));
        for (int i = 0; i < 4; i++) l.add(new Cue(KEYS + 6 + i * 12, "papon:finale.phase", "ghost", 0.45F, 1.1F + 0.1F * (i % 3)));
        // in behind the wheel: the seat takes him (the door's own sounds are the van's: its animation)
        l.add(new Cue(BOARD - 6, "papon:finale.thud", "van", 0.35F, 1.3F));
        // the end: up, the van, down again
        l.add(new Cue(WAKE + 40, "papon:finale.gasp", "BIG", 0.6F, 0.85F));
        l.add(new Cue(FAINT_AGAIN, "papon:finale.thud", "BIG", 1.0F, 1.0F));
        // ---- Act II (2026-12-18, the user: "it feels dead... look for sound effects, I would rather you not make your own"): found
        // sounds only: vanilla's, the van's recordings, the crowd's stadium recordings, AmbientSounds' field recordings (finale/road)
        l.add(new Cue(ROAD + 30, "papon:finale.owl", "field", 0.9F, 1.0F));
        // (2026-12-18, the user: "add more sound effects to make it more lively") the radio's dial found, and turned up
        l.add(new Cue(ROAD + 2, "minecraft:block.comparator.click", "radio", 0.5F, 1.4F));
        l.add(new Cue(ROAD + 7, "minecraft:block.comparator.click", "radio", 0.5F, 1.2F));
        l.add(new Cue(SINGALONG - 10, "minecraft:block.lever.click", "radio", 0.6F, 1.3F));          // he turns it up
        // the night going on round them: frogs in the ditches, a bat, a fox far off, a wolf further (quiet, never on a line's start)
        String[][] night = {{"minecraft:entity.frog.ambient", "0.45", "1.0"}, {"minecraft:entity.bat.ambient", "0.25", "1.1"},
                {"minecraft:entity.frog.ambient", "0.4", "1.25"}, {"minecraft:entity.fox.screech", "0.22", "0.8"},
                {"minecraft:entity.frog.ambient", "0.4", "0.9"}, {"minecraft:entity.wolf.howl", "0.18", "0.95"}};
        int n = 0;
        for (int at = ROAD + 70; at < HILL; at += 64 + 23 * (n % 3)) {
            String[] s = night[n++ % night.length];
            l.add(new Cue(at, s[0], "field", Float.parseFloat(s[1]), Float.parseFloat(s[2])));
        }
        // the old van rattling over the road while it drives
        for (int at = ROAD + 40; at < PIG_SEEN; at += 52) l.add(new Cue(at, "minecraft:block.chain.step", "van", 0.3F, 0.75F));
        for (int at = GO + 30; at < HILL; at += 48) l.add(new Cue(at, "minecraft:block.chain.step", "van", 0.3F, 0.8F));
        // the pig wandering in off the verge, snuffling, trotting
        l.add(new Cue(PIG_SEEN - 140, "minecraft:entity.pig.ambient", "pig", 0.7F, 1.0F));
        for (int i = 0; i < 6; i++) l.add(new Cue(PIG_SEEN - 130 + i * 15, "minecraft:entity.pig.step", "pig", 0.5F, 1.0F));
        l.add(new Cue(PIG_SEEN - 70, "minecraft:entity.pig.ambient", "pig", 0.7F, 1.1F));
        // the pig: an oink in the lamps, the horn, its squeal, the brakes, the hit, its last squeal, poof, a porkchop and its XP
        l.add(new Cue(PIG_SEEN + 2, "minecraft:entity.pig.ambient", "pig", 0.9F, 1.0F));
        l.add(new Cue(HONK_PIG, "papon:caravan.horn", "van", 1.0F, 1.0F));
        l.add(new Cue(HONK_PIG + 2, "minecraft:entity.pig.hurt", "pig", 1.0F, 1.3F));
        l.add(new Cue(HONK_PIG + 3, "papon:caravan.screech", "van", 0.9F, 1.0F));
        l.add(new Cue(THROUGH, "papon:caravan.hit", "pig", 1.0F, 1.0F));
        l.add(new Cue(THROUGH, "minecraft:entity.player.attack.strong", "pig", 1.0F, 0.7F));
        l.add(new Cue(THROUGH + 1, "minecraft:entity.pig.death", "pig", 1.0F, 1.0F));
        // thrown head over heels onto the verge: the thump of it landing on its back
        l.add(new Cue(THROUGH + THROWN_T, "minecraft:entity.generic.big_fall", "pig", 0.9F, 1.0F));
        l.add(new Cue(THROUGH + THROWN_T, "minecraft:block.grass.break", "pig", 0.8F, 0.9F));
        l.add(new Cue(POOF, "minecraft:entity.generic.extinguish_fire", "porkchop", 0.7F, 1.4F));
        l.add(new Cue(POOF + 3, "minecraft:entity.item.pickup", "porkchop", 0.5F, 0.8F));
        l.add(new Cue(POOF + 8, "minecraft:entity.experience_orb.pickup", "porkchop", 0.6F, 1.0F));
        l.add(new Cue(STOP - 2, "minecraft:block.chain.step", "van", 0.6F, 0.7F));                    // the van rocking to a stop
        // its ghost: up out of the porkchop, a happy oink, in through the door, sat (its saddle)
        l.add(new Cue(PIG_RISE, "papon:finale.shimmer", "porkchop", 0.5F, 1.5F));
        l.add(new Cue(PIG_RISE + 8, "minecraft:block.amethyst_block.chime", "porkchop", 0.8F, 1.2F));
        l.add(new Cue(PIG_RISE + 4, "minecraft:entity.allay.ambient_without_item", "pigGhost", 0.6F, 0.9F));
        l.add(new Cue(PIG_RISE + 22, "minecraft:entity.pig.ambient", "pigGhost", 0.7F, 1.3F));
        l.add(new Cue(PIG_RISE + 44, "minecraft:entity.allay.ambient_without_item", "pigGhost", 0.5F, 1.1F));
        l.add(new Cue(PIG_SIT - 4, "papon:finale.phase", "pigGhost", 0.6F, 1.3F));
        l.add(new Cue(PIG_SIT + 1, "minecraft:entity.pig.saddle", "pigGhost", 0.7F, 1.0F));
        l.add(new Cue(GO - 4, "minecraft:block.lever.click", "radio", 0.6F, 1.3F));                  // the radio back on
        l.add(new Cue(GO, "papon:caravan.rev", "van", 0.6F, 1.0F));
        // the mirror: tipped, two pats of his hair, a sparkle on "gorgeous"; the pig's answer
        l.add(new Cue(MIRROR + 6, "minecraft:block.wooden_trapdoor.close", "van", 0.4F, 1.6F));
        for (int i = 0; i < 2; i++) l.add(new Cue(MIRROR + 30 + i * 12, "minecraft:item.armor.equip_leather", "ghost", 0.7F, 1.5F + 0.1F * i));
        l.add(new Cue(GORGEOUS + 16, "minecraft:block.amethyst_block.chime", "ghost", 0.9F, 1.6F));
        l.add(new Cue(OINK, "minecraft:entity.pig.ambient", "pigGhost", 0.9F, 1.15F));
        l.add(new Cue(IKNOW + 30, "papon:finale.owl", "field", 0.7F, 0.9F));
        // the hill: the engine labouring, the ectoplasm spluttering out of it (squelches, coughs), dying, the crank that will not catch
        for (int i = 0; i < 2; i++) l.add(new Cue(HILL + 20 + i * 30, "papon:caravan.rev", "van", 0.5F, 0.7F - 0.06F * i));
        for (int i = 0; i < 3; i++) {
            l.add(new Cue(ECTO + 14 + i * 16, "minecraft:entity.generic.extinguish_fire", "van", 0.5F, 0.7F + i * 0.1F));
            l.add(new Cue(ECTO + 16 + i * 16, "minecraft:entity.slime.squish_small", "van", 0.8F, 0.8F + i * 0.1F));
        }
        for (int i = 0; i < 3; i++) l.add(new Cue(ECTO + 22 + i * 16, "minecraft:block.lava.pop", "van", 0.7F, 0.6F + i * 0.1F));
        l.add(new Cue(STALL - 2, "minecraft:block.piston.contract", "van", 0.5F, 0.6F));
        l.add(new Cue(STALL, "minecraft:block.fire.extinguish", "van", 0.6F, 0.6F));
        l.add(new Cue(STALL + 2, "minecraft:entity.slime.squish", "van", 0.8F, 0.6F));
        for (int i = 0; i < 3; i++) {
            l.add(new Cue(COMEON + 2 + i * 15, "minecraft:block.dispenser.fail", "van", 0.5F, 1.2F));    // the key, turned dry
            l.add(new Cue(COMEON + 6 + i * 15, "papon:caravan.crank", "van", 0.8F, 1F - i * 0.08F));      // a dying battery: it never catches
        }
        // La Mano: the ground grumbling, the birds off, the field bursting, the grip, the wind of the carry (a bed), down, the flick,
        // the landing, the hand sinking back
        l.add(new Cue(RUMBLE, "minecraft:entity.warden.dig", "field", 1.0F, 0.6F));
        l.add(new Cue(RUMBLE + 8, "papon:finale.crow", "field", 0.9F, 1.0F));
        l.add(new Cue(HAND - 12, "minecraft:entity.warden.emerge", "field", 1.0F, 0.7F));
        l.add(new Cue(HAND, "minecraft:entity.generic.explode", "hand", 0.8F, 0.6F));
        l.add(new Cue(HAND + 2, "minecraft:block.rooted_dirt.break", "hand", 1.0F, 0.6F));
        l.add(new Cue(HAND + 5, "minecraft:block.gravel.break", "hand", 1.0F, 0.5F));
        l.add(new Cue(GRAB, "minecraft:block.bone_block.break", "hand", 1.0F, 0.6F));
        l.add(new Cue(GRAB + 1, "papon:caravan.hit", "van", 0.8F, 0.8F));
        for (int i = 0; i < 3; i++) l.add(new Cue(GRAB + 14 + i * 18, "minecraft:block.chain.step", "van", 0.6F, 0.6F + 0.1F * i));  // the van creaking in its grip
        l.add(new Cue(SET, "papon:finale.thud", "van", 0.8F, 0.8F));
        l.add(new Cue(SET + 1, "minecraft:block.anvil.land", "van", 0.35F, 0.5F));
        l.add(new Cue(FLING, "papon:finale.swoosh", "hand", 1.0F, 0.7F));
        l.add(new Cue(FLING, "minecraft:entity.arrow.shoot", "hand", 1.0F, 0.5F));
        l.add(new Cue(FLING + 1, "minecraft:entity.player.attack.knockback", "hand", 1.0F, 0.6F));
        l.add(new Cue(FLING + 2, "minecraft:entity.player.attack.sweep", "van", 1.0F, 0.6F));
        l.add(new Cue(STOP2 - 20, "papon:caravan.screech", "van", 1.0F, 1.0F));
        l.add(new Cue(STOP2, "papon:caravan.hit", "van", 0.8F, 1.1F));
        l.add(new Cue(SINK, "minecraft:block.rooted_dirt.break", "hand", 0.7F, 0.5F));
        l.add(new Cue(SINK + 4, "minecraft:entity.warden.dig", "hand", 0.7F, 0.8F));
        // the venue: its crowd (a bed) and a cheer as he pulls in
        l.add(new Cue(VENUE + 20, "papon:finale.cheer", "venue", 0.6F, 1.0F));
        l.add(new Cue(REVEAL + 10, "papon:finale.cheer_small", "venue", 0.6F, 1.0F));
        actThree(l);
        actFour(l);
        l.sort(java.util.Comparator.comparingInt(Cue::at));
        return java.util.List.copyOf(l);
    }

    /** Act III's sounds (docs/FINALE.md §7): found ones only, from whoever makes them (rope:NAME is one of the line: Rope.CAST). */
    private static void actThree(java.util.List<Cue> l) {
        // the engine off: a cough and a shudder; out of the door; three pats on the roof
        l.add(new Cue(KEY_OFF, "minecraft:block.fire.extinguish", "van", 0.5F, 0.7F));
        l.add(new Cue(KEY_OFF + 3, "minecraft:block.chain.step", "van", 0.5F, 0.6F));
        l.add(new Cue(OUT - 2, "papon:caravan.door_open", "van", 0.8F, 1.0F));
        l.add(new Cue(OUT + OUT_T - 4, "papon:caravan.door_close", "van", 0.7F, 1.0F));
        for (int i = 0; i < 3; i++) l.add(new Cue(PAT_ROOF + 4 + i * 4, "minecraft:block.metal.hit", "van", 0.45F, 1.25F - 0.05F * i));
        // a cheer inside: the crowd waiting for the show (theirs: the four players' concert)
        l.add(new Cue(CHEER, "papon:finale.cheer", "venue", 0.6F, 1.0F));
        // the line as he goes by: a hiss, a groan, a cackle
        l.add(new Cue(THUMP + 30, "minecraft:entity.witch.ambient", "rope:witch", 0.4F, 1.0F));
        l.add(new Cue(EXCUSE + 2, "minecraft:entity.spider.ambient", "rope:spider0", 0.35F, 1.5F));
        // (one of them nearly goes up with indignation)
        l.add(new Cue(Rope.passes("creeper") + 2, "minecraft:entity.creeper.primed", "rope:creeper", 0.7F, 1.0F));
        l.add(new Cue(Rope.passes("nehemoth") + 4, "minecraft:entity.ravager.ambient", "rope:nehemoth", 0.5F, 1.2F));
        l.add(new Cue(Rope.passes("hoglin") + 4, "minecraft:entity.hoglin.ambient", "rope:hoglin", 0.7F, 0.7F));
        // he has gone in front of all of them: every one in its own voice; a hush for his answer; and again, louder. And every one of them again, delighted, as he is set down at the back
        String[][] mad = {{"nehemoth", "minecraft:entity.ravager.roar", "0.9", "0.8"}, {"hoglin", "minecraft:entity.hoglin.angry", "1.0", "0.7"}, {"witch", "minecraft:entity.witch.hurt", "0.8", "0.9"}, {"kobold1", "minecraft:entity.piglin.angry", "0.8", "1.5"},
                {"froglin", "minecraft:entity.frog.hurt", "0.9", "0.6"}, {"enderman", "minecraft:entity.enderman.scream", "0.7", "0.9"}, {"creeper", "minecraft:entity.creeper.primed", "0.6", "1.1"}, {"spiderpig", "minecraft:entity.pig.hurt", "0.8", "0.8"},
                {"spider0", "minecraft:entity.spider.hurt", "0.6", "1.4"}, {"volt", "minecraft:entity.blaze.hurt", "0.6", "0.9"}, {"kobold3", "minecraft:entity.piglin.angry", "0.7", "1.7"}};
        for (int i = 0; i < mad.length; i++) for (int at : new int[]{UPROAR + i * 2 % 7, UPROAR + 24 + i * 3 % 11, BOO2 + i % 5, BOO2 + 20 + i * 3 % 13})
            l.add(new Cue(at, mad[i][1], "rope:" + mad[i][0], Float.parseFloat(mad[i][2]), Float.parseFloat(mad[i][3])));
        String[][] glad = {{"witch", "minecraft:entity.witch.celebrate", "1.0", "1.0"}, {"nehemoth", "minecraft:entity.ravager.celebrate", "1.0", "0.9"}, {"kobold1", "minecraft:entity.piglin.celebrate", "0.9", "1.5"}, {"kobold3", "minecraft:entity.piglin.celebrate", "0.8", "1.7"},
                {"volt", "minecraft:entity.vindicator.celebrate", "0.9", "1.1"}, {"enderman", "minecraft:entity.pillager.celebrate", "0.9", "0.8"}, {"slime", "minecraft:entity.slime.jump", "0.8", "0.8"}, {"raccoon", "minecraft:entity.fox.ambient", "0.8", "1.2"}};
        for (int i = 0; i < glad.length; i++) for (int at : new int[]{HOORAY + i * 3 % 8, HOORAY + 30 + i * 3 % 11}) l.add(new Cue(at, glad[i][1], "rope:" + glad[i][0], Float.parseFloat(glad[i][2]), Float.parseFloat(glad[i][3])));
        l.add(new Cue(HOORAY, "papon:finale.cheer_small", "rope:raccoon", 1.0F, 1.1F));
        // the ticket, the gull, its pecking up on the marquee
        l.add(new Cue(TICKET, "minecraft:item.book.page_turn", "ghost", 0.6F, 1.2F));
        l.add(new Cue(GULL - 14, "minecraft:entity.parrot.fly", "rope:gull", 0.8F, 0.8F));
        l.add(new Cue(GULL, "minecraft:entity.parrot.ambient", "rope:gull", 1.0F, 0.7F));
        for (int at : new int[]{GENTLEMEN - 6, LOOKAT + 20, BACK_LOOK + 12}) l.add(new Cue(at, "minecraft:entity.generic.eat", "rope:gull", 0.3F, 1.4F));
        // the rope unhooked, the door; the next in line, every step of it; as far as its shoulders
        l.add(new Cue(LOOKAT + 6, "minecraft:entity.zombie.ambient", "rope:bouncerW", 0.5F, 0.6F));
        l.add(new Cue(NEXT + 1, "minecraft:block.chain.break", "rope:bouncerE", 0.7F, 0.9F));
        l.add(new Cue(NEXT + 4, "minecraft:block.wooden_door.open", "doors", 0.9F, 0.8F));
        l.add(new Cue(PALM - 1, "minecraft:entity.player.attack.sweep", "rope:bouncerW", 0.5F, 0.7F));
        for (int at = HOGGO + 2; at < JAM - 4; at += 8) l.add(new Cue(at, "minecraft:entity.ravager.step", "rope:hoglin", 0.9F, 0.6F));
        l.add(new Cue(HOGGO, "minecraft:entity.hoglin.angry", "rope:hoglin", 0.9F, 0.6F));
        l.add(new Cue(JAM, "papon:finale.thud", "doors", 1.0F, 0.8F));
        l.add(new Cue(JAM + 3, "minecraft:entity.hoglin.hurt", "rope:hoglin", 0.9F, 0.7F));
        for (int at = HEAVE + 6; at < UNJAM - 4; at += 13) {
            l.add(new Cue(at, "minecraft:block.wood.hit", "doors", 0.9F, 0.6F));
            l.add(new Cue(at - 2, "minecraft:entity.zombie.hurt", at / 13 % 2 == 0 ? "rope:bouncerW" : "rope:bouncerE", 0.45F, 0.6F));
        }
        l.add(new Cue(UNJAM, "papon:finale.pop", "doors", 1.0F, 0.6F));
        l.add(new Cue(UNJAM + 9, "minecraft:block.glass.break", "doors", 0.8F, 0.7F));
        l.add(new Cue(UNJAM + 12, "papon:finale.thud", "doors", 0.9F, 0.7F));
        l.add(new Cue(UNJAM + 20, "minecraft:block.wooden_door.close", "doors", 0.8F, 0.8F));
        // the back of the line: nothing but crickets
        l.add(new Cue(BACK_LOOK + 10, "papon:finale.crickets", "ghost", 0.5F, 1.0F));
        // picked up, walked off (its heavy steps) past everybody he pushed in front of, set down
        l.add(new Cue(SCRUFF + 2, "minecraft:entity.zombie.ambient", "rope:bouncerE", 0.7F, 0.6F));
        for (int at = CARRY + 4; at < DROP; at += 10) l.add(new Cue(at, "minecraft:entity.ravager.step", "rope:bouncerE", 0.45F, 0.8F));
        l.add(new Cue(CARRY + 40, "minecraft:entity.witch.celebrate", "rope:witch", 0.7F, 1.0F));
        l.add(new Cue(CARRY + 30, "minecraft:entity.piglin.celebrate", "rope:kobold1", 0.5F, 1.5F));
        l.add(new Cue(CARRY + 56, "minecraft:entity.witch.ambient", "rope:witch", 0.6F, 1.2F));
        l.add(new Cue(DROP + 6, "papon:finale.thud", "ghost", 0.4F, 1.3F));
        // the slime's hops into his way, the slap, the split, four little hops
        l.add(new Cue(SIDLE + 10, "minecraft:entity.slime.jump", "rope:slime", 0.6F, 0.8F));
        l.add(new Cue(SIDLE + 18, "minecraft:entity.slime.squish", "rope:slime", 0.5F, 0.8F));
        l.add(new Cue(SIDLE2 + 10, "minecraft:entity.slime.jump", "rope:slime", 0.6F, 0.8F));
        l.add(new Cue(SIDLE2 + 18, "minecraft:entity.slime.squish", "rope:slime", 0.5F, 0.8F));
        l.add(new Cue(SLAP, "minecraft:entity.player.attack.weak", "rope:slime", 0.8F, 1.0F));
        l.add(new Cue(SPLIT - 1, "minecraft:entity.slime.death", "rope:slime", 0.9F, 0.8F));
        for (int i = 0; i < 4; i++) l.add(new Cue(SPLIT + 6 + i * 4, "minecraft:entity.slime.jump", "rope:slime" + i, 0.5F, 1.0F + 0.08F * i));
        // the crowd inside cheers (the warm-up); the door, the trumpeter out for air; a roar as he goes in; shut behind him
        l.add(new Cue(CLAPS, "papon:finale.cheer_small", "doors", 0.8F, 1.0F));
        l.add(new Cue(OUTSIDE - 4, "minecraft:block.wooden_door.open", "doors", 0.8F, 0.9F));
        l.add(new Cue(BACKUP + 10, "papon:finale.cheer", "doors", 0.6F, 1.0F));
        // three small hops, behind him; the ticket let go; onto a face
        for (int i = 0; i < 3; i++) l.add(new Cue(TINY + 4 + i * 9, "minecraft:entity.slime.jump_small", "rope:tiny", 0.7F, 1.3F));
        l.add(new Cue(LETFALL, "minecraft:entity.parrot.hurt", "rope:gull", 0.8F, 0.7F));
        l.add(new Cue(ONFACE, "minecraft:item.book.page_turn", "rope:bouncerW", 1.0F, 0.8F));
        l.add(new Cue(ONFACE + 12, "minecraft:entity.zombie.ambient", "rope:bouncerW", 0.6F, 0.8F));
        l.add(new Cue(DOORSHUT - 2, "minecraft:block.wooden_door.close", "doors", 1.0F, 0.7F));
        l.add(new Cue(DOORSHUT, "papon:finale.thud", "doors", 0.8F, 0.7F));
    }

    /** Inside (the crowd itself is a bed; every roar the user's own recordings). What is touched, dropped, lit and cheered; what the ones with no voice say is
     *  their own sound, once a line (Texts.cues). */
    private static void actFour(java.util.List<Cue> l) {
        // both doors, hard; and they go wild
        l.add(new Cue(ROOM, "minecraft:block.wooden_door.open", "doors", 1.0F, 0.7F));
        l.add(new Cue(ROOM + 1, "papon:finale.thud", "doors", 1.0F, 1.2F));
        l.add(new Cue(MISSME - 9, "papon:finale.cheer_small", "stage", 0.7F, 1.0F));
        l.add(new Cue(GREET1 + len("finale_greet1", 50) - 4, "papon:finale.cheer_big", "stage", 0.9F, 1.0F));
        l.add(new Cue(ROADIE - 2, "minecraft:block.metal.place", "rope:roadie", 1.0F, 0.8F));
        l.add(new Cue(ROADIE + 2, "papon:finale.cheer_small", "rope:roadie", 0.8F, 1.0F));
        // the four of them past his ear and round the room
        for (int i = 0; i < 4; i++) l.add(new Cue(WISPS + 2 + i * 4, "minecraft:entity.allay.item_given", "wisp:" + Wisps.W.values()[i], 0.7F, 1.5F + 0.1F * i));
        l.add(new Cue(WISPS + 6, "papon:finale.swoosh", "ghost", 0.4F, 1.6F));
        for (int i = 0; i < 6; i++) l.add(new Cue(MAESTRO + 41 + i * 3, "minecraft:block.wood.step", "rope:maestro", 0.7F, 1.0F + 0.08F * (i % 2)));
        l.add(new Cue(MAESTRO + 53, "papon:finale.phase", "ghost", 0.8F, 0.8F));
        l.add(new Cue(MAESTRO + 96, "papon:end.sniff", "rope:maestro", 1.0F, 1.0F));
        l.add(new Cue(MISSED + MISSED_T + 2, "papon:end.sniff", "rope:maestro", 1.0F, 0.93F));
        // a chair, and a drink pushed along the table; the support group: a chair pulled up
        l.add(new Cue(APOLOGY - 22, "minecraft:block.wood.step", "rope:orion", 1.0F, 0.7F));
        l.add(new Cue(SLIDE + 2, "minecraft:block.glass.step", "rope:helvar", 0.9F, 0.7F));
        l.add(new Cue(YEAH2 + 10, "minecraft:block.wood.step", "rope:enforcer", 1.0F, 0.6F));
        // somebody nobody knows, delighted
        l.add(new Cue(GREET3 + 78, "minecraft:entity.blaze.ambient", "rope:sunspirit", 0.8F, 1.5F));
        // laughter; and then what is going on out there? Three blasts, glass, a wall, and mutant zombies having a very bad time; nothing; the doors; one slime hopping
        l.add(new Cue(SLIME + 2, "minecraft:entity.ravager.celebrate", "rope:harbinger", 0.5F, 0.8F));
        int[] blast = {0, 26, 38, 66};
        for (int i = 0; i < blast.length; i++) { l.add(new Cue(BOOM + blast[i], "minecraft:entity.generic.explode", "doors", 1.0F, 0.7F + 0.12F * i)); l.add(new Cue(BOOM + blast[i] + 3, i % 2 == 0 ? "minecraft:block.glass.break" : "minecraft:entity.zombie.break_wooden_door", "doors", 0.8F, 0.8F + 0.1F * i)); }
        for (int i = 0; i < 5; i++) l.add(new Cue(BOOM + 10 + i * 16, "mutantmonsters:entity.mutant_zombie." + (i == 4 ? "death" : i % 2 == 0 ? "ambient" : "hurt"), "doors", 1.0F, 0.85F + 0.07F * i));
        l.add(new Cue(SLIME_IN, "minecraft:block.wooden_door.open", "doors", 0.9F, 0.5F));
        for (int i = 0; i < 8; i++) l.add(new Cue(SLIME_IN + 24 + i * 10, "minecraft:entity.slime.jump_small", "rope:mimicube", 1.0F, 1.1F));
        l.add(new Cue(SLIME_SIP + 4, "minecraft:entity.generic.drink", "rope:mimicube", 0.9F, 1.5F));
        // a stool, moved along a very quiet bar. Twice
        l.add(new Cue(SCOOT, "minecraft:block.wood.step", "rope:enforcer", 1.0F, 0.5F));
        l.add(new Cue(SCOOT + 5, "minecraft:block.grindstone.use", "rope:enforcer", 0.35F, 0.6F));
        l.add(new Cue(SCOOT2, "minecraft:block.wood.step", "rope:enforcer", 1.0F, 0.55F));
        l.add(new Cue(SCOOT2 + 5, "minecraft:block.grindstone.use", "rope:enforcer", 0.35F, 0.65F));
        // the machines; the ledger; a pop, and a lantern
        for (int i = 0; i < 4; i++) l.add(new Cue(SCAN + 10 + i * 6, "minecraft:block.note_block.bit", "rope:harbinger", 0.3F, 1.2F + 0.1F * (i % 2)));
        l.add(new Cue(CUP + 4, "minecraft:block.piston.extend", "rope:nameless", 0.6F, 1.5F));
        // an axe, put down in front of him; three times; and in front of somebody else
        for (int i = 0; i < 4; i++) l.add(new Cue(GUARD4 + 2 + i * 8, "minecraft:item.armor.equip_netherite", "rope:aptrgangr", 0.6F, 0.6F + 0.08F * (i % 2)));
        for (int at : new int[]{AXE1, AXE2, AXE3, AXE4}) { l.add(new Cue(at, "minecraft:block.anvil.land", "rope:aptrgangr", 0.55F, 0.7F)); l.add(new Cue(at, "papon:finale.thud", "rope:aptrgangr", 0.9F, 0.9F)); l.add(new Cue(at - 5, "papon:finale.swoosh", "rope:aptrgangr", 0.6F, 0.8F)); }
        l.add(new Cue(THINKS4 + 26, "minecraft:item.armor.equip_chain", "rope:aptrgangr", 0.8F, 0.6F));
        // the coats: a counter's bell, a helmet put down on wood, a pumpkin; and very pleased with it
        l.add(new Cue(COAT + 3, "minecraft:block.bell.use", "rope:coatkobold", 0.35F, 2.0F));
        l.add(new Cue(COAT + 16, "minecraft:item.trident.hit_ground", "rope:beheaded", 0.8F, 0.7F));
        l.add(new Cue(COAT + 58, "twilightforest:entity.twilightforest.kobold.ambient", "rope:coatkobold", 0.6F, 1.1F));
        l.add(new Cue(COAT + 140, "minecraft:block.wood.place", "rope:coatkobold", 0.9F, 0.7F));
        l.add(new Cue(COAT + 28, "minecraft:block.grindstone.use", "rope:coatkobold", 0.3F, 1.5F));
        l.add(new Cue(COAT + 38, "minecraft:block.anvil.land", "rope:coatkobold", 0.35F, 1.4F));
        for (int i = 0; i < 2; i++) l.add(new Cue(COAT + 91 + i * 5, "minecraft:item.armor.equip_chain", "rope:beheaded", 0.6F, 0.8F));
        l.add(new Cue(COAT + 110, "minecraft:block.note_block.bell", "rope:coatkobold", 0.4F, 1.6F));
        for (int i = 0; i < 3; i++) l.add(new Cue(COAT + 122 + i * 4, "minecraft:block.wood.hit", "rope:coatkobold", 0.7F, 0.8F + 0.15F * i));
        l.add(new Cue(HANDED + 16, "minecraft:block.pumpkin.carve", "rope:beheaded", 0.6F, 0.9F));
        l.add(new Cue(HANDED + 24, "minecraft:item.armor.equip_leather", "rope:beheaded", 0.9F, 0.8F));
        l.add(new Cue(MIRROR4 + 50, "minecraft:entity.player.levelup", "rope:beheaded", 0.3F, 1.5F));
        // his chair: pulled out, sat on; the drink
        l.add(new Cue(TAKESEAT + 17, "minecraft:block.grindstone.use", "rope:orion", 0.35F, 0.7F));
        l.add(new Cue(TAKESEAT + 52, "minecraft:block.wood.step", "rope:orion", 1.0F, 0.6F));
        for (int i = 0; i < 3; i++) l.add(new Cue(SLIDE + 46 + i * 7, "minecraft:entity.generic.drink", "rope:orion", 0.6F, 0.8F));
        l.add(new Cue(SLIDE + 79, "minecraft:block.wood.place", "rope:orion", 0.8F, 1.1F));
        // the cake: the blade, up; everybody out of the way; the dark, one stroke; a second and a half of nothing; eight slices; manners
        // (all his own mod's, when it plays them: his breath, the sword, what gathers in it; the line laid; the stroke, and the lower one under it that the line itself has)
        l.add(new Cue(CAKE4 + 4, "roaring:entity.knight.breath", "rope:knight", 0.6F, 1.0F));
        l.add(new Cue(SWORD4, "roaring:entity.knight.draw_sword", "rope:knight", 0.9F, 1.0F));
        l.add(new Cue(SWORD4 + 12, "roaring:entity.knight.draw_power", "rope:knight", 0.8F, 1.0F));
        l.add(new Cue(SLASH4 - 20, "roaring:entity.knight.prepare_slash", "rope:knight", 1.0F, 1.0F));
        l.add(new Cue(SLASH4, "roaring:entity.knight.slash", "rope:knight", 1.0F, 1.0F));
        l.add(new Cue(SLASH4, "roaring:entity.knight.slash", "rope:knight", 0.7F, 0.65F));
        for (int i = 0; i < 7; i++) l.add(new Cue(FALLS4 + i * 2, "minecraft:block.honey_block.place", "rope:knight", 0.6F, 1.0F + 0.08F * i));
        for (int i = 0; i < 24; i++) l.add(new Cue(FALLS4 + 22 + i * 2, "minecraft:entity.player.attack.weak", i % 2 == 0 ? "rope:guest0" : "rope:guest3", 0.35F, 1.5F + 0.13F * (i * 7 % 5)));
        l.add(new Cue(SERVE4 + 28, "minecraft:entity.experience_orb.pickup", "rope:guest5", 0.4F, 1.4F));
        // two very big skeletons: teeth, bones; and a hand that could break a wall, into another
        for (int i = 0; i < 4; i++) l.add(new Cue(DAP + 6 + i * 16, "minecraft:entity.skeleton.ambient", i % 2 == 0 ? "rope:dapper0" : "rope:dapper1", 0.9F, i % 2 == 0 ? 0.55F : 0.7F));
        for (int i = 0; i < 6; i++) l.add(new Cue(DAPLAUGH + i * 5, i % 2 == 0 ? "minecraft:entity.wither_skeleton.ambient" : "minecraft:entity.skeleton.ambient", i % 2 == 0 ? "rope:dapper1" : "rope:dapper0", 0.7F, 1.0F + 0.06F * i));
        l.add(new Cue(CLASP, "papon:finale.thud", "rope:dapper0", 1.0F, 1.25F));
        l.add(new Cue(CLASP, "minecraft:entity.player.attack.strong", "rope:dapper0", 1.0F, 0.7F));
        l.add(new Cue(DAPS + 30, "minecraft:entity.skeleton.hurt", "rope:dapper0", 0.6F, 0.6F));
        // up over their heads; the mic: a thump and a breath of feedback; the card
        l.add(new Cue(WIDE4 + 8, "papon:finale.swoosh", "ghost", 0.7F, 0.9F));
        l.add(new Cue(WIDE4 + 20, "papon:finale.cheer", "stage", 0.8F, 1.0F));
        l.add(new Cue(ANN_ONE - 10, "minecraft:block.note_block.bit", "stage", 0.25F, 2.0F));
        l.add(new Cue(CARD4 + 8, "minecraft:item.book.page_turn", "ghost", 0.9F, 1.1F));
        for (int i = 0; i < 3; i++) l.add(new Cue(CRAZY + 2 + i * 8, "minecraft:item.book.page_turn", "ghost", 0.9F, 1.3F + 0.08F * i));
        l.add(new Cue(NAMED + 14, "papon:finale.cheer", "stage", 0.8F, 1.0F));
        // the house lights, breaker by breaker; four small ones
        for (int i = 0; i < 4; i++) l.add(new Cue(DIM + i * 6, "minecraft:block.lever.click", "stage", 1.0F, 0.6F));
        for (int i = 0; i < 4; i++) l.add(new Cue(LIGHTS4 + i * 5, "minecraft:block.amethyst_block.chime", "stage", 1.0F, 1.0F + 0.15F * i));
        // each of them: what they come in with
        for (int at : new int[]{IN_MEX, IN_ZERO, IN_BLIND, IN_MELVIN}) l.add(new Cue(at + 5, "papon:finale.cheer", "stage", 0.9F, 1.0F));
        l.add(new Cue(IN_MEX, "papon:finale.thud", "stage", 1.0F, 1.1F));
        l.add(new Cue(IN_MEX, "minecraft:block.anvil.land", "stage", 0.35F, 1.8F));
        l.add(new Cue(IN_ZERO, "papon:finale.thud", "stage", 1.0F, 0.6F));
        l.add(new Cue(IN_ZERO + 2, "minecraft:item.armor.equip_netherite", "stage", 1.0F, 0.8F));
        l.add(new Cue(IN_ZERO + 14, "minecraft:block.note_block.bass", "stage", 1.0F, 0.75F));
        l.add(new Cue(IN_BLIND - 20, "minecraft:entity.player.attack.sweep", "stage", 0.8F, 0.6F));
        for (int i = 0; i < 9; i++) l.add(new Cue(IN_BLIND - 18 + i * 5, "minecraft:block.note_block.guitar", "stage", 0.8F, new float[]{1.0F, 1.19F, 1.33F, 1.5F, 1.78F, 2.0F, 1.78F, 1.5F, 2.0F}[i]));
        // the Tempest, up; three small ones; a chest full of his; the doors, and five sets of steps
        l.add(new Cue(IN_MEX + 14, "minecraft:item.trident.thunder", "stage", 0.35F, 1.7F));
        l.add(new Cue(FLINCH, "minecraft:item.armor.equip_netherite", "stage", 0.8F, 0.8F));
        for (int i = 0; i < 3; i++) l.add(new Cue(TRIO + 24 + i * 11, i == 1 ? "minecraft:entity.fox.screech" : "minecraft:entity.spider.ambient", "rope:scared" + i, 0.7F, 1.4F + 0.2F * i));
        l.add(new Cue(IN_ZERO + 30, "minecraft:block.chest.open", "stage", 0.9F, 0.9F));
        l.add(new Cue(BACK4, "minecraft:block.wooden_door.open", "doors", 1.0F, 0.8F));
        l.add(new Cue(BACK4 + 26, "papon:finale.cheer", "stage", 0.9F, 1.0F));
        for (int i = 0; i < 5; i++) l.add(new Cue(UP4 + i * 7, "papon:finale.swoosh", "stage", 0.5F, 1.2F + 0.05F * i));
        l.add(new Cue(ANN_GO + 44, "papon:finale.cheer_big", "stage", 0.9F, 1.0F));
        for (int i = 0; i < 4; i++) l.add(new Cue(CLICKS + Math.round(i * CLICK_T), "minecraft:block.wooden_button.click_on", "stage", 1.0F, 1.6F));
        // his face, round and round; the table; the bowling
        for (int i = 0; i < 3; i++) l.add(new Cue(FACE4 + i * 9, "minecraft:block.grindstone.use", "rope:chariot", 0.16F, 1.2F + 0.1F * i));
        l.add(new Cue(SLAM, "papon:finale.thud", "rope:enforcer", 1.0F, 0.8F));
        l.add(new Cue(SLAM + 8, "minecraft:entity.zombie.break_wooden_door", "rope:enforcer", 0.6F, 0.8F));
        l.add(new Cue(HEADOFF, "minecraft:entity.iron_golem.damage", "rope:bowlder", 1.0F, 0.7F));
        l.add(new Cue(HEADOFF, "minecraft:entity.player.attack.knockback", "rope:bowlder", 1.0F, 0.6F));
        for (int i = 0; i < 4; i++) l.add(new Cue(HEADOFF + 5 + i * 5, "minecraft:block.stone.hit", "rope:bowlhead", 1.0F, 0.5F + 0.05F * i));
        l.add(new Cue(STRIKE, "papon:finale.thud", "rope:bowlhead", 1.0F, 1.2F));
        for (int i = 0; i < 5; i++) l.add(new Cue(STRIKE + 1 + i * 2, "minecraft:block.bamboo_wood.break", "rope:bowlhead", 0.8F, 0.8F + 0.12F * i));
        // filled; the straw through the window; four long gulps
        l.add(new Cue(EYE4 + 6, "minecraft:item.bucket.empty", "window", 0.9F, 0.8F));
        for (int i = 0; i < 4; i++) l.add(new Cue(GULP + i * 10, "minecraft:entity.generic.drink", "window", 1.0F, 0.5F - 0.03F * i));
        // three straws, one of them faster; a snap; and an empty glass
        for (int i = 0; i < 4; i++) l.add(new Cue(HYDRA4 + 10 + i * 12, "minecraft:entity.generic.drink", "rope:hydra", 0.8F, 0.7F + 0.05F * i));
        l.add(new Cue(HYDRA4 + 66, "twilightforest:entity.twilightforest.hydra.warn", "rope:hydra", 0.6F, 1.4F));
        l.add(new Cue(CHICKEN4 + 16, "minecraft:entity.ravager.attack", "rope:sirok", 0.8F, 0.7F));
        l.add(new Cue(CHICKEN4 + 24, "minecraft:entity.generic.eat", "rope:sirok", 1.0F, 0.5F));
        l.add(new Cue(CHICKEN4 + 38, "minecraft:entity.player.burp", "rope:sirok", 0.9F, 0.6F));
        l.add(new Cue(HURL4 - 9, "block_factorys_bosses:entity.yeti.handswipe", "rope:sirokyeti", 0.8F, 1.0F));
        l.add(new Cue(HURL4, "block_factorys_bosses:entity.yeti.punch", "rope:sirokyeti", 1.0F, 1.0F));
        for (int i = 0; i < 3; i++) l.add(new Cue(HURL4 + 34 + i * 14, "block_factorys_bosses:entity.yeti.footstep", "rope:sirokyeti", 0.7F, 0.9F));
        l.add(new Cue(HURL4 + 8, "minecraft:entity.llama.spit", "rope:sirok", 1.0F, 0.5F));
        for (int i = 0; i < 4; i++) l.add(new Cue(HURL4 + 12 + i * 5, "minecraft:entity.slime.squish", "rope:sirok", 0.9F, 0.7F + 0.08F * i));
        for (int i = 0; i < 3; i++) l.add(new Cue(HURL4 + 26 + i * 9, "minecraft:entity.ravager.celebrate", "rope:sirokyeti", 0.6F, 1.1F + 0.1F * i));
        // the bar: her pat goes through his hand; the clap that does not
        l.add(new Cue(PAT_HAND + 6, "papon:finale.phase", "ghost", 0.4F, 1.2F));
        l.add(new Cue(CLAP, "papon:finale.thud", "ghost", 0.9F, 0.9F));
        l.add(new Cue(CLAP, "minecraft:item.armor.equip_netherite", "rope:ignis", 0.8F, 0.7F));
        // two glasses along the bar; his hand through his; the soul fire takes it
        l.add(new Cue(DRINKS - 4, "minecraft:block.glass.step", "ghost", 0.8F, 0.8F));
        l.add(new Cue(DRINKS + 3, "minecraft:block.glass.place", "ghost", 0.6F, 1.3F));
        l.add(new Cue(THROUGH4 + 1, "papon:finale.phase", "ghost", 0.5F, 1.0F));
        l.add(new Cue(SOULFIRE - 1, "minecraft:item.firecharge.use", "rope:ignis", 0.5F, 1.4F));
        l.add(new Cue(SOULFIRE + 2, "papon:finale.shimmer", "ghost", 0.5F, 1.0F));
        // the clink
        l.add(new Cue(CLINK, "minecraft:block.glass.hit", "ghost", 0.9F, 1.6F));
        l.add(new Cue(CLINK, "minecraft:block.amethyst_block.chime", "ghost", 1.0F, 1.5F));
        l.add(new Cue(CLINK + 1, "minecraft:item.firecharge.use", "ghost", 0.3F, 1.7F));
        // a fuse; and it was only that; a xylophone, more or less
        l.add(new Cue(HOLDIN + 4, "minecraft:entity.creeper.primed", "rope:mcreeper", 1.0F, 0.6F));
        l.add(new Cue(LETGO, "minecraft:entity.player.burp", "rope:mcreeper", 1.0F, 0.5F));
        l.add(new Cue(LETGO + 2, "minecraft:block.fire.extinguish", "rope:mcreeper", 0.5F, 0.8F));
        for (int i = 0; i < 3; i++) l.add(new Cue(HOLDIN + 14 + i * 7, "minecraft:entity.fox.screech", "rope:near" + i * 3, 0.5F, 1.2F + 0.15F * i));
        for (int i = 0; i < 4; i++) l.add(new Cue(LETGO + 16 + i * 5, "minecraft:entity.villager.no", "rope:near" + i, 0.7F, 1.3F + 0.1F * i));
        // the machines: a joint a beat; and the room goes wild for it
        for (int i = 0; i < 9; i++) l.add(new Cue(ROBOT4 + i * 7, i % 2 == 0 ? "minecraft:block.piston.extend" : "minecraft:block.piston.contract", i % 3 == 0 ? "rope:monstrosity" : i % 3 == 1 ? "rope:annihilator" : i % 2 == 0 ? "rope:warden" : "rope:harbinger", 0.7F, 1.0F + 0.12F * (i % 4)));
        l.add(new Cue(ROBOT4 + 22, "papon:finale.cheer", "rope:monstrosity", 0.8F, 1.1F));
        l.add(new Cue(PUZZLED4 + 14, "cataclysm:harbinger_idle", "rope:harbinger", 0.6F, 1.0F));
        // somebody's arm, going by; by again, with somebody after it; thrown, and fetched
        l.add(new Cue(ARM4 + 12, "minecraft:entity.skeleton.ambient", "rope:dapper0", 1.0F, 0.6F));
        for (int i = 0; i < 6; i++) l.add(new Cue(ARM4 + 14 + i * 5, "minecraft:entity.wolf.step", "rope:wolf", 0.9F, 1.0F));
        l.add(new Cue(ARM4 + 20, "minecraft:entity.wolf.pant", "rope:wolf", 1.0F, 0.8F));
        l.add(new Cue(ARM4 + 48, "minecraft:entity.skeleton.hurt", "rope:dapper0", 1.0F, 0.6F));
        for (int i = 0; i < 7; i++) l.add(new Cue(HORNS5 + 2 + i * 7, "minecraft:entity.skeleton.step", "rope:dapper0", 1.0F, 0.7F));
        l.add(new Cue(HORNS5 + 6, "minecraft:entity.wolf.pant", "rope:wolf", 1.0F, 0.9F));
        l.add(new Cue(HORNS6 + 4, "minecraft:entity.wolf.whine", "rope:wolf", 0.9F, 0.9F));
        l.add(new Cue(HORNS6 + THROWN, "minecraft:entity.player.attack.sweep", "rope:troll", 1.0F, 0.7F));
        l.add(new Cue(HORNS6 + THROWN + 4, "minecraft:entity.wolf.ambient", "rope:wolf", 1.0F, 0.8F));
        for (int i = 0; i < 6; i++) l.add(new Cue(HORNS6 + 6 + i * 8, "minecraft:entity.skeleton.step", "rope:dapper0", 0.9F, 0.7F));
        // left, right, left, kick
        for (int i = 0; i < 5; i++) l.add(new Cue(RIDE4 + 26 * i + 20, "papon:finale.cheer_small", "rope:congamino", 0.6F, 1.0F));
        // the tail, the pole, everything winding down; something very big standing up; and nothing
        for (int i = 0; i < 4; i++) l.add(new Cue(OUT4 + 4 + i * 13, "minecraft:entity.ravager.step", "window", 1.0F, 0.5F));
        l.add(new Cue(DARK4 - 4, "papon:finale.swoosh", "window", 1.0F, 0.6F));
        l.add(new Cue(DARK4 - 1, "minecraft:entity.zombie.break_wooden_door", "window", 1.0F, 0.6F));
        l.add(new Cue(DARK4, "minecraft:entity.lightning_bolt.impact", "window", 0.7F, 1.4F));
        l.add(new Cue(DARK4 + 1, "minecraft:block.beacon.deactivate", "stage", 1.0F, 0.7F));
        for (int i = 0; i < 3; i++) l.add(new Cue(RISE4 + 2 + i * 12, "minecraft:entity.warden.step", "window", 1.0F, 0.5F));
        l.add(new Cue(RISE4 + 20, "minecraft:entity.ravager.roar", "window", 0.7F, 0.5F));
        l.add(new Cue(SHAME + 10, "minecraft:entity.fox.sleep", "window", 0.9F, 0.5F));
        // two eyes; everybody; a torch
        l.add(new Cue(CAVE + 6, "minecraft:ambient.cave", "rope:dweller", 0.9F, 1.0F));
        l.add(new Cue(CAVE + 24, "minecraft:entity.fox.screech", "rope:fright0", 0.8F, 1.5F));
        l.add(new Cue(CAVE + 27, "minecraft:entity.fox.screech", "rope:fright2", 0.7F, 1.3F));
        l.add(new Cue(TORCH, "minecraft:item.flintandsteel.use", "rope:dweller", 1.0F, 1.0F));
        l.add(new Cue(TORCH + 26, "papon:finale.cheer_small", "stage", 0.7F, 1.0F));
        for (int i = 0; i < 4; i++) l.add(new Cue(LANTERNS + i * 7, "minecraft:block.amethyst_block.chime", "wisp:" + Wisps.W.values()[i], 0.9F, 1.0F + 0.15F * i));
        l.add(new Cue(POLE_UP + 16, "minecraft:block.wood.place", "window", 1.0F, 0.5F));
        l.add(new Cue(POLE_UP + 46, "papon:finale.thud", "window", 0.9F, 0.6F));
        l.add(new Cue(BURST4 - 3, "minecraft:block.beacon.activate", "stage", 0.8F, 1.0F));
        l.add(new Cue(BURST4 + 2, "papon:finale.cheer", "stage", 0.9F, 1.0F));
        // down on one knee; his hand on the shoulder; somebody with no breath laughing
        l.add(new Cue(GATE4 + 6, "minecraft:item.armor.equip_netherite", "rope:enforcer", 1.0F, 0.6F));
        l.add(new Cue(DOUBT + 14, "minecraft:item.armor.equip_netherite", "rope:ignis", 0.6F, 0.9F));
        // all of its eyes; passengers
        for (int i = 0; i < 2; i++) l.add(new Cue(SOB + 2 + i * 26, "minecraft:entity.ghast.hurt", "rope:urghast", 0.45F, 0.6F + 0.06F * i));
        for (int i = 0; i < 4; i++) l.add(new Cue(SKYV + 4 + i * 12, i % 2 == 0 ? "minecraft:entity.ender_dragon.flap" : "minecraft:entity.fox.screech", "rope:skyvern", 0.7F, i % 2 == 0 ? 0.9F : 1.7F));
        l.add(new Cue(STRAWS + 8, "minecraft:entity.generic.drink", "window", 1.0F, 0.5F));
        l.add(new Cue(STRAWS + 14, "minecraft:entity.generic.drink", "window", 1.0F, 0.35F));
        for (int i = 0; i < 4; i++) l.add(new Cue(PAID4 + 44 + i * 4, "minecraft:block.wool.step", "rope:helvar", 0.8F, 1.4F));
        l.add(new Cue(LEDGER4, "minecraft:item.book.page_turn", "rope:helvar", 1.0F, 0.7F));
        l.add(new Cue(LEDGER4 + 2, "minecraft:block.enchantment_table.use", "rope:helvar", 0.8F, 0.8F));
        for (int i = 0; i < 5; i++) l.add(new Cue(JUNKTOO - 14 + i * 3, "minecraft:block.stone_button.click_on", "stage", 0.5F, 1.7F));
        for (int at : Show.BLASTS) l.add(new Cue(at, "minecraft:entity.firework_rocket.large_blast", "stage", 0.7F, 0.8F));
        l.add(new Cue(LASTHIT + 4, "papon:finale.cheer_big", "stage", 1.0F, 1.0F));
        // a laser, by mistake; everybody in; the flash
        l.add(new Cue(CHARGE4, "cataclysm:harbinger_deathlaser_prepare", "rope:harbinger", 1.0F, 1.0F));
        l.add(new Cue(ZAP, "cataclysm:death_laser", "rope:harbinger", 1.0F, 1.0F));
        l.add(new Cue(ZAP + 6, "minecraft:block.glass.break", "stage", 1.0F, 0.8F));
        l.add(new Cue(SMILE4 - 8, "minecraft:block.lever.click", "rope:harbinger", 1.0F, 1.4F));
        l.add(new Cue(FLASH4, "minecraft:entity.firework_rocket.twinkle", "stage", 1.0F, 1.6F));
        l.add(new Cue(FLASH4, "minecraft:block.dispenser.dispense", "stage", 1.0F, 1.6F));
        // the title coming up, and the last words
        l.add(new Cue(LOGO + 10, "minecraft:block.bell.resonate", "stage", 0.5F, 0.8F));
        l.add(new Cue(LOGO + LOGO_T - 20, "minecraft:block.amethyst_block.chime", "stage", 0.9F, 0.7F));
        l.add(new Cue(THANKS + 6, "minecraft:block.amethyst_block.chime", "stage", 0.7F, 0.6F));
        Texts.cues(l);
    }

    /** How open the doors are (0..1): from the trumpeter stepping out until they shut behind the two of them. */
    private static float doorsOpen(float t) { return window(t, OUTSIDE - 4, OUTSIDE + 4, SHUT - 14, SHUT); }

    /** A sound held under a stretch of the scene (CineSound.ramp in game, a loop in the animatic): from {@code from}, its volume
     *  and pitch by the scene's time; {@code at} null: heard in your head, else from that source (Cue's who). */
    public record Bed(String sound, int from, String at, Curve volume, Curve pitch) {}

    @FunctionalInterface
    public interface Curve { float at(float t); }

    /** The radio, the road's wind and fields, La Mano's gale, the venue's crowd (Act II). */
    public static final java.util.List<Bed> BEDS = beds(
            // the radio: Canción del Mariachi's intro, then its first verse (he sings along), cut dead when he hits the pig
            new Bed("papon:music.song.intro", ROAD, null, t -> 0.5F * window(t, ROAD, ROAD + 10, SINGALONG - 2, SINGALONG) * duck(t), t -> 1F),
            new Bed("papon:music.song.verse1", SINGALONG, null, t -> 0.55F * window(t, SINGALONG, SINGALONG + 2, THROUGH - 1, THROUGH), t -> 1F),
            // back on as they drive off, under his lines; it dies with the engine (a tape running down)
            new Bed("papon:music.song.verse2", GO - 2, null, t -> 0.35F * window(t, GO - 2, GO + 10, STALL + 4, STALL + 18) * duck(t),
                    t -> 1F - 0.45F * ramp(t, STALL, STALL + 18)),
            // its engine: the van's own recordings, the drive loop climbing with its speed over the idle, labouring up the hill and
            // spluttering out at the stall; ticking over again as it coasts in to the venue
            // (a held sound stops for good once it falls silent: CineSound.ramp; so the loops by speed keep a floor while it stands)
            new Bed("papon:caravan.drive", ROAD, null, t -> 0.4F * Math.max(0.06F, pace(t)) * (1 - ramp(t, STALL - 6, STALL)), t -> 0.75F + 0.35F * pace(t) - 0.2F * ramp(t, HILL, ECTO)),
            new Bed("papon:caravan.idle", ROAD, null, t -> 0.3F * window(t, ROAD, ROAD + 4, STALL - 6, STALL), t -> 1F - 0.25F * ramp(t, ECTO, STALL)),
            new Bed("papon:caravan.idle", COAST - 10, null, t -> 0.3F * window(t, COAST - 10, COAST, KEY_OFF - 2, KEY_OFF + 4), t -> 0.9F),
            // the road: wind past the van by its speed, the fields' crickets
            new Bed("papon:finale.road_wind", ROAD, null, t -> 0.35F * Math.max(0.05F, pace(t)) * (1 - ramp(t, ROOM - 12, ROOM)), t -> 1F),
            new Bed("papon:finale.road_crickets", ROAD, null, t -> 0.3F * window(t, ROAD, ROAD + 40, ROOM - 12, ROOM) * bed(t), t -> 1F),
            // La Mano's carry and flick: the gale
            new Bed("papon:finale.road_gale", GRAB, null, t -> 0.8F * window(t, GRAB, GRAB + 12, STOP2 - 6, STOP2 + 6), t -> 1F),
            // the venue from outside, over the crest (the user's recordings, 2026-12-21: tools/gen_finale_sounds.py --real); the room itself
            // spills out while the doors are open
            new Bed("papon:finale.outside", REVEAL - 40, null, t -> (0.7F - 0.25F * doorsOpen(t)) * window(t, REVEAL - 40, REVEAL + 20, ROOM - 2, ROOM) * bed(t), t -> 1F),
            new Bed("papon:finale.inside", REVEAL - 40, null, t -> (0.02F + 0.5F * doorsOpen(t)) * window(t, REVEAL - 40, REVEAL + 20, ROOM - 2, ROOM) * bed(t), t -> 1F),
            // Act IV, the user's recordings: a full room before a concert; the same room once it has begun; and after it
            new Bed("papon:finale.hubbub", ROOM - 2, null, t -> 0.8F * window(t, ROOM - 2, ROOM, DIM + 10, DIM + 50) * hushed(t) * bed(t), t -> 1F),
            new Bed("papon:finale.inside", DIM - 10, null, t -> 0.6F * window(t, DIM - 10, DIM + 30, LASTHIT + 30, LASTHIT + 90) * hushed(t) * bed(t), t -> 1F),
            new Bed("papon:finale.after", LASTHIT + 20, null, t -> 0.8F * window(t, LASTHIT + 20, LASTHIT + 80, FADE_OUT, FADE_OUT + FADE_T) * bed(t), t -> 1F),
            // the show: the record, whole, in its two files, under anyone who speaks
            new Bed("papon:music.impression.a", SONG, null, t -> window(t, SONG - 1, SONG, SPLIT_T, SPLIT_T + 1) * under(t), t -> 1F),
            new Bed("papon:music.impression.b", SPLIT_T, null, t -> window(t, SPLIT_T - 1, SPLIT_T, RECORD_END - 6, RECORD_END - 1) * under(t), t -> 1F));

    /** The room's noise: down for the slime, the card and in the dark, and under the record; never gone. */
    public static float hushed(float t) {
        float slime = 1F - 0.7F * window(t, BOOM + 6, QUIET4, PHEW - 6, PHEW + 14), card = 1F - 0.6F * window(t, CARD4 + 10, CARD4 + 30, GROIDS - 4, GROIDS + 20);
        slime *= 1F - 0.65F * window(t, MAESTRO - 4, MAESTRO + 24, WISPS - 6, WISPS + 14);
        float dim = 1F - 0.35F * window(t, DIM, DIM + 40, SONG - 4, SONG), song = 1F - 0.7F * window(t, SONG - 4, SONG, LASTHIT, LASTHIT + 10), dark = 1F - 0.45F * window(t, DARK4 + 10, DARK4 + 40, BURST4 - 10, BURST4);
        return slime * card * dim * song * dark;
    }

    /** The record under a line in the room (never as far down as the rest: it is the show). */
    public static float under(float t) { return 1F - 0.62F * (1F - duck(t)) / (1F - DUCK); }

    private static java.util.List<Bed> beds(Bed... road) {
        // (2026-12-18, the user: "stop with the music now because papon ISNT the finale, hes going TO the finale": the finale is the
        // four players' concert) no music in Act III: the crowd inside only
        return java.util.List.of(road);
    }

    /** The van's speed against its cruise, 0..1. */
    private static float pace(float t) { return (float) Math.min(1, OfrendaBlocking.van(t).speed() / OfrendaBlocking.CRUISE); }

    private static float window(float t, float a, float b, float c, float d) { return Math.min(ramp(t, a, b), 1 - ramp(t, c, d)); }

    /** How loud the night's crickets are: gone while the photo comes alive (they all hold their breath) until they have
     *  screamed, and out of the way of the comic ones ("finale.crickets") in both silences. */
    public static float night(float t) {
        float gone = Math.min(ramp(t, GLOW + 2, GLOW + 8), 1 - ramp(t, SHOCK + 10, SHOCK + 70));
        float alone = Math.min(ramp(t, ALONE - 10, ALONE), 1 - ramp(t, DEFLATE, DEFLATE + 20));
        return ramp(t, CRICKETS, CRICKETS + 60) * (1 - ramp(t, ROOM - 12, ROOM)) * (1 - Math.max(gone, alone));
    }

    private static float ramp(float t, float a, float b) {
        float u = Math.min(1F, Math.max(0F, (t - a) / Math.max(1e-3F, b - a)));
        return u * u * (3 - 2 * u);
    }

    /** The scene can play: the engine is loaded (and the finale's level exists: OfrendaScene checks). */
    public static boolean available() {
        return net.minecraftforge.fml.ModList.get().isLoaded("cinematicengine");
    }
}
