package com.groid.papon.finale;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * What the ones with no voice of their own say in Act IV (the user, 2026-12-21: "if the mob doesnt have a voice, just make it text and play their say.ogg"): who and when, each with a
 * sound of theirs, their words in the bar under the picture like everyone's (2026-12-22, the user: "cut the text boxes for the mobs when they talk, just use the normal text bar
 * underneath"). Text: {@code speech.papon.finale4.<id>}.
 */
public final class Texts {
    private Texts() {}

    /** {@code name}, {@code color}: as the bar has them. */
    public record Say(int at, int ticks, String who, String name, int color, String id, String sound, float volume, float pitch) {
        public String key() { return "speech.papon.finale4." + id; }
    }

    public static final List<Say> ALL = new ArrayList<>();

    private static void wisp(int at, int ticks, Wisps.W w, String id) { ALL.add(new Say(at, ticks, "wisp:" + w, "Wisp", w.rim, id, "minecraft:entity.allay.ambient_without_item", 0.8F, w.pitch)); }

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
        for (Wisps.W w : Wisps.W.values()) l.add(new Cue(JUNK + 151 + w.ordinal(), "minecraft:entity.allay.ambient_without_item", "wisp:" + w, 0.5F, w.pitch));
    }
}
