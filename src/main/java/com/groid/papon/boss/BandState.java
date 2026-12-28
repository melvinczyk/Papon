package com.groid.papon.boss;

/**
 * A mariachi in Chef Papon's band. Synced as its ordinal (append new states at the end); each
 * timed state lasts as long as its animation in mariachi.animation.json (gen_band_anims.py).
 *
 * <pre>
 * SLEEP --(the boss's clang)--> STARTLE --> GETUP --> JACKET --> HAT [--> SHADES] --> GRAB --> READY
 *                                             \--> RESLEEP --> SLEEP (the dozer, until he is kicked)
 * SLEEP --(the boss's spatula: the singer)--> WHACKED --> JACKET_SLOW --> HAT_SLOW --> SHADES --> GRAB --> READY
 * READY --(the singer)--> COUNT --> PLAY (everyone, the song) --> BOW (the fight is over)
 * PLAY --(nightfall, or dawn: the lamplighter, the third of the coro)--> LAMP_GO --> LAMP_SWITCH --> LAMP_BACK --> PLAY
 * PLAY --(phase three: the boss knocked down)--> READY --(his snatch)--> SCARED (the singer: ROBBED --> SCARED)
 *      --(the spotlight)--> AWED --(the guitar thrown back: the singer)--> CATCH --> READY --> PLAY (Para Siempre)
 * PLAY --(phase four: the scar reopened)--> SHOCKED --(his story begins)--> LISTEN --(the souls)--> AWED
 *      --(he has risen: the serpents)--> HYPED --(his "one last song")--> READY --> PLAY
 * </pre>
 */
public enum BandState {
    SLEEP(0),
    STARTLE(20),
    GETUP(60),
    RESLEEP(40),
    JACKET(50),
    HAT(30),
    SHADES(20),
    GRAB(30),
    READY(0),
    COUNT(112),
    PLAY(0),
    BOW(50),
    /** The singer, hit on the head and up into the air out of his chair. */
    WHACKED(50),
    /** ...and dressing under protest. */
    JACKET_SLOW(90),
    HAT_SLOW(50),
    /** Over to the floodlight at the back corner of the stage (it has got dark, or light). */
    LAMP_GO(0),
    /** A tug on its chain: on (or off). */
    LAMP_SWITCH(40),
    /** ...and back to his place, still singing. */
    LAMP_BACK(0),
    /** Phase three: cowering from the boss, instrument hugged. */
    SCARED(0),
    /** The singer, his requinto ripped out of his hands: spun round, a look at his empty hands, and down he cowers. */
    ROBBED(40),
    /** Watching the boss play in the spotlight, swaying, hands clasped. */
    AWED(0),
    /** The singer: the requinto thrown back at him, juggled twice and caught. */
    CATCH(30),
    /** The guitar is back, the boss has his back to them: they look at each other, nobody dares start. */
    NERVOUS(0),
    /** Phase four: the scar open again. The jaw drops and stays there, staring. */
    SHOCKED(0),
    /** Phase four: he has risen and the band is up on its toes, hyping each other up (no fear left in them; nothing played). */
    HYPED(0),
    /** Phase four, his story (2026-10-06, the user: "listening intently to what papon is saying"): still, leaning in, mouths shut. */
    LISTEN(0),
    /** The hired band (HiredMariachiEntity): walking behind El Requinto's owner, his instrument carried ready (march_<kind>). */
    FOLLOW(0),
    /** The finale's trumpeter (finale/Rope, client/LineCast), out of the venue's doors: mopping his brow, the double take, waving him in. */
    FIN_MOP(0),
    FIN_DOUBLE(0),
    FIN_WAVE(0),
    /** Phase four, the singer, last of them all: he looks up at him, nods, and lets his soul go (boss/GuardianScene). */
    GIVE(0),
    /** His death (boss/DeathScene). The singer: running to him; stopped by a hand; on his knees with him in his arms; the last song. */
    END_RUN(0),
    END_STOP(0),
    END_HOLD(0),
    END_PLAY(0),
    /** ...the others: the hat off, in both hands. */
    END_BARE(0),
    /** Phase three, the singer: the POTATO GOD has turned round and is looking at him (boss/GodScene, P3_GO). */
    QUAKE(0),
    /** Phase four, the singer: the scar; his jaw, and then his shades (boss/TaleScene, P4_FALL). */
    AGAPE(0),
    /** Phase four: he has asked for their souls (boss/GuardianScene). They look at each other. */
    DREAD(0),
    /** ...and it is torn out of this one: at the man beside him, back at him, and there it goes. */
    TAKEN(0),
    /** Phase four, the last song (boss/GuardianBand): round, and up, at what has opened its mouth; the singer, who has not moved; and his eight beats on his own. */
    GAZE(0),
    STOIC(0),
    SOLO(0),
    /** ...the rest of them: to him, a hand to the hat; picking up what they play, the hat back on; in each other's arms; getting each other ready. */
    TIP(0),
    GATHER(0),
    HUG(0),
    PUMP(0),
    /** His death: down in a bow, and staying down; caught half way into one when everything stops; the singer, stopped with him in his arms. */
    END_BOW(0),
    END_CAUGHT(0),
    END_STILL(0),
    /** The singer: round in front of him on his knees, and he cannot keep it in; then on his feet, before the others. The others: they cannot either. */
    END_FRONT(0),
    END_TELLS(0),
    END_CRY(0),
    /** The finale (finale/Room): the maestro, across a room that is looking the other way, sees who has come in. */
    FIN_MAESTRO(0),
    /** Phase three: he has told them to GO (boss/GodScene, P3_GO): the hat, the jacket, the instrument; the singer's glasses; and they are a band again. */
    SCRAMBLE(0);

    public final int duration;

    BandState(int duration) { this.duration = duration; }

    public static BandState byId(int id) {
        BandState[] all = values();
        return id >= 0 && id < all.length ? all[id] : SLEEP;
    }

    /** His death's own. */
    public boolean end() { return ordinal() >= END_RUN.ordinal() && ordinal() <= END_BARE.ordinal() || ordinal() >= END_BOW.ordinal() && ordinal() <= END_CRY.ordinal(); }

    /** The last song's own (boss/GuardianBand.clip). */
    public boolean last() { return ordinal() >= GAZE.ordinal() && ordinal() <= PUMP.ordinal(); }

    public boolean asleep() { return this == SLEEP || this == RESLEEP; }

    public boolean lamp() { return this == LAMP_GO || this == LAMP_SWITCH || this == LAMP_BACK; }

    /** Up, dressed and holding his instrument. */
    public boolean ready() {
        return this == READY || this == COUNT || this == PLAY || this == BOW || this == SCARED || this == AWED || this == CATCH || this == NERVOUS
                || this == SHOCKED || this == HYPED || this == LISTEN || this == FOLLOW || this == GIVE || this == QUAKE || this == SCRAMBLE || this == AGAPE || this == DREAD || this == TAKEN || last() || end();
    }
}
