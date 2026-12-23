package com.groid.papon.finale;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * What the ones with no voice of their own say in Act IV (the user, 2026-12-21: "if the mob doesnt have a voice, just make it text and play their say.ogg"): who and when, each with a
 * sound of theirs, their words in the bar under the picture like everyone's (2026-12-22, the user: "cut the text boxes for the mobs when they talk, just use the normal text bar
 * underneath"). But the Wisps, whose words are over their heads as in the game ({@link Say#over}: client/WispWords; 2026-12-23). Text: {@code speech.papon.finale4.<id>}.
 */
public final class Texts {
    private Texts() {}

    /** {@code name}, {@code color}: as the bar has them. */
    public record Say(int at, int ticks, String who, String name, int color, String id, String sound, float volume, float pitch) {
        public String key() { return "speech.papon.finale4." + id; }

        /** A Wisp's (or all of theirs): in the bubble over its head, not in the bar. */
        public boolean over() { return who.startsWith("wisp"); }

        public boolean by(Wisps.W w) { return who.equals("wisps") || who.equals("wisp:" + w); }

        /** When the bubble has gone. */
        public float until() { return at + ticks + 6; }

        /** All four at once, side by side: every other one's bubble over the next one's. */
        public double lift(Wisps.W w) { return who.equals("wisps") && w.ordinal() >= 2 ? 0.5 : 0; }
    }

    /** A bubble's pixels are the game's, but never smaller on the screen than those of one six blocks off in the game, nor bigger than four blocks off (parts of half the picture's height). */
    public static final double PIXEL = 0.022, LEAST = 0.0053, MOST = 0.0080, TOP = 0.75;

    /** How many times the game's size, {@code deep} blocks in front of the lens. */
    public static double grown(double deep, float fov) { double half = deep * Math.tan(Math.toRadians(fov / 2)) / PIXEL; return Math.max(half * LEAST, Math.min(1, half * MOST)); }

    public static final List<Say> ALL = new ArrayList<>();

    /** The allay's, as in the game, but at its full level: vanilla has it at a quarter, and in the game it is right beside you (2026-12-23, the user: "too quiet"). */
    private static final String WISP = "papon:finale.wisp";

    private static void wisp(int at, int ticks, Wisps.W w, String id) { ALL.add(new Say(at, ticks, "wisp:" + w, "Wisp", w.rim, id, WISP, 3F, w.pitch)); }

    private static void mob(int at, int ticks, String who, String name, int color, String id, String sound, float volume, float pitch) { ALL.add(new Say(at, ticks, "rope:" + who, name, color, id, sound, volume, pitch)); }

    static {
        Wisps.W green = Wisps.W.GREEN, purple = Wisps.W.PURPLE, red = Wisps.W.RED, blue = Wisps.W.BLUE;
        wisp(THEYALL + 2, WTALK - 2, blue, "theyall");
        wisp(THEYALL + 2 + WTALK, WTALK - 2, purple, "eventhe");
        wisp(THEYALL + 2 + 2 * WTALK, WTALK + 4, red, "especially");
        mob(FARMED, 60, "wither", "Wither", 0x9A9AA8, "farmed", "minecraft:entity.wither.ambient", 0.4F, 1.3F);
        mob(YEAH1, 32, "golem", "Cloud Golem", 0xBFD8F0, "yeah1", "legendary_monsters:cloud_golem_ambient", 0.7F, 0.9F);
        mob(YEAH2, 34, "minoshroom", "Minoshroom", 0xD0584A, "yeah2", "minecraft:entity.cow.ambient", 0.7F, 0.6F);
        mob(SECS, 56, "wither", "Wither", 0x9A9AA8, "secs", "minecraft:entity.wither.hurt", 0.3F, 1.2F);
        mob(CUP, 60, "nameless", "Nameless Guardian", 0xE0A84A, "cup", "minecraft:entity.iron_golem.repair", 0.5F, 1.4F);
        mob(NETHERITE, 88, "demonlord", "Demon Lord", 0xE0503C, "netherite", "minecraft:entity.ravager.ambient", 0.7F, 0.7F);
        wisp(JUNK + 2, 46, green, "junk1");
        wisp(JUNK + 50, 40, red, "junk2");
        wisp(JUNK + 92, 40, purple, "junk3");
        wisp(JUNK + 134, 16, green, "junk4");
        ALL.add(new Say(JUNK + 151, 24, "wisps", "Wisps", 0xFFFFFF, "junkall", "", 0, 1));
        mob(STRIKE + 20, 38, "bowlhead", "Bowlder", 0xB8A890, "again", "minecraft:entity.iron_golem.repair", 0.8F, 0.7F);
        wisp(REMEMBER4 + 2, 44, blue, "firstnight");
        wisp(REMEMBER4 + 46, 44, green, "bestnight");
        mob(HI, 34, "gerbin", "Gerbin", 0x9CCB5A, "hi", "realmrpg_demons:chort_idle", 0.5F, 1.2F);
        ALL.add(new Say(JUNKTOO - 28, 26, "player:MELVIN", "melvin0czyk", 0xFFFFFF, "wispjunk", "", 0, 1));
        wisp(JUNKTOO, 56, green, "junktoo");
    }

    /** Whether one of them is speaking it now: the mouth goes only as long as the words last. */
    static boolean talking(String who, float t) {
        for (Say s : ALL) if ((s.who.equals(who) || s.who.equals("wisps") && who.startsWith("wisp:")) && t >= s.at && t < s.at + Math.min(s.ticks - 8, 38)) return true;
        return false;
    }

    static void cues(List<Cue> l) {
        for (Say s : ALL) if (!s.sound.isEmpty()) l.add(new Cue(s.at, s.sound, s.who, s.volume, s.pitch));
        for (Wisps.W w : Wisps.W.values()) l.add(new Cue(JUNK + 151 + w.ordinal(), WISP, "wisp:" + w, 1F, w.pitch));
    }
}
