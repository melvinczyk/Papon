package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act IV's text bubbles (the user, 2026-12-21: "if the mob doesnt have a voice, just make it text and play their say.ogg"): who says what and when, up at least two and a half
 * seconds wherever the picture is not only passing, with their own sound once a bubble. A Wisp's is in its own colours as Groid World draws it; anyone else's the truck line's
 * (client/SpeechBubble); a name tag is a plain black strip. Text: {@code speech.papon.finale4.<id>}. Drawn by client/FinaleBubbles and the animatic.
 */
public final class Bubbles {
    private Bubbles() {}

    /** {@code up}: over their head, blocks. {@code tag}: a name tag. */
    public record Say(int at, int ticks, String who, String id, String sound, float volume, float pitch, double up, boolean tag) {
        public boolean wisp() { return who.startsWith("wisp:"); }
        public String key() { return "speech.papon.finale4." + id; }
        /** Its colours, 0xRRGGBB: rim, fill, text. */
        public int[] colors() {
            // the four players talk in their own Wisps' colours
            if (who.startsWith("player:") && !tag) { Wisps.W p = Wisps.W.values()[Band.P.valueOf(who.substring(7)).ordinal()]; return new int[]{p.rim, p.fill, 0xFFFFFF}; }
            if (!wisp()) return tag ? new int[]{0x000000, 0x000000, 0xFFFFFF} : new int[]{0x6E5A3C, 0xFFF8E6, 0x1E1E1E};
            Wisps.W w = Wisps.W.valueOf(who.substring(5));
            return new int[]{w.rim, w.fill, 0xFFFFFF};
        }
    }

    public static final List<Say> ALL = new ArrayList<>();

    private static void wisp(int at, int ticks, Wisps.W w, String id) { ALL.add(new Say(at, ticks, "wisp:" + w, id, "minecraft:entity.allay.ambient_without_item", 0.8F, w.pitch, 0.46, false)); }

    private static void mob(int at, int ticks, String who, String id, String sound, float volume, float pitch) { ALL.add(new Say(at, ticks, "rope:" + who, id, sound, volume, pitch, 0.35, false)); }

    private static void tag(int at, int ticks, String who, String id) { ALL.add(new Say(at, ticks, "rope:" + who, id, "", 0, 1, 0.3, true)); }

    private static void player(int at, int ticks, Band.P p, String id) { ALL.add(new Say(at, ticks, "player:" + p, id, "", 0, 1, 0.62, false)); }

    static {
        Wisps.W green = Wisps.W.GREEN, purple = Wisps.W.PURPLE, red = Wisps.W.RED, blue = Wisps.W.BLUE;
        wisp(THEYALL + 2, WTALK - 2, blue, "theyall");
        wisp(THEYALL + 2 + WTALK, WTALK - 2, purple, "eventhe");
        wisp(THEYALL + 2 + 2 * WTALK, WTALK + 4, red, "especially");
        tag(TAG - 4, GROUP - TAG + 4, "franklin", "franklin");
        mob(FARMED, 60, "wither", "farmed", "minecraft:entity.wither.ambient", 0.4F, 1.3F);
        mob(YEAH1, 32, "golem", "yeah1", "legendary_monsters:cloud_golem_ambient", 0.7F, 0.9F);
        mob(YEAH2, 34, "minoshroom", "yeah2", "minecraft:entity.cow.ambient", 0.7F, 0.6F);
        mob(SECS, 56, "wither", "secs", "minecraft:entity.wither.hurt", 0.3F, 1.2F);
        mob(NETHERITE, 88, "demonlord", "netherite", "minecraft:entity.ravager.ambient", 0.7F, 0.7F);
        mob(WENT, 58, "demonlord", "went", "minecraft:entity.ravager.ambient", 0.7F, 0.8F);
        wisp(FLAMINGO, 52, purple, "flamingo");
        wisp(ISAWIT, 50, green, "isawit");
        mob(BENEATH, 58, "chariot", "beneath", "minecraft:block.grindstone.use", 0.5F, 0.6F);
        wisp(JUNK + 2, 46, green, "junk1");
        wisp(JUNK + 50, 40, red, "junk2");
        wisp(JUNK + 92, 40, purple, "junk3");
        wisp(JUNK + 134, 16, green, "junk4");
        for (Wisps.W w : Wisps.W.values()) wisp(JUNK + 151 + w.ordinal(), 40, w, "junkall");
        mob(STRIKE + 20, 42, "bowlder", "again", "minecraft:entity.iron_golem.repair", 0.8F, 0.7F);
        wisp(CHICKEN4 + 36, 52, green, "junk");
        wisp(BACK4 + 8, 60, green, "cameback");
        wisp(REMEMBER4 + 2, 44, blue, "firstnight");
        wisp(REMEMBER4 + 46, 44, green, "bestnight");
        // the ones from the start, by name; and what the four have to say to them
        for (Ghosts.G g : Ghosts.G.values()) { ALL.add(new Say(BACK4, CHICKEN4 - BACK4, "ghost:" + g, "name." + g.skin, "", 0, 1, 0.95, true)); ALL.add(new Say(MISSED + MISS_T, MISS_T, "ghost:" + g, "name." + g.skin, "", 0, 1, 0.95, true)); }
        player(MISSED, MISS_T - 2, Band.P.MELVIN, "missed1");
        player(MISSED + MISS_T, MISS_T - 2, Band.P.ZERO, "missed2");
        player(MISSED + 2 * MISS_T, MISS_T, Band.P.BLIND, "missed3");
        wisp(FOUND, 40, purple, "found");
        mob(HI, 34, "gerbin", "hi", "realmrpg_demons:chort_idle", 0.5F, 1.2F);
        ALL.add(new Say(JUNKTOO - 16, 34, "player:MELVIN", "wispjunk", "", 0, 1, 0.75, true));
        wisp(JUNKTOO, 56, green, "junktoo");
        wisp(WHERE4, 52, green, "whereare");
        wisp(WHERE4 + 58, 60, red, "blinked");
    }

    /** Up at a time (a Wisp's fades eight ticks after its last). */
    public static List<Say> now(float t) {
        List<Say> out = new ArrayList<>();
        for (Say s : ALL) if (t >= s.at && t < s.at + s.ticks) out.add(s);
        return out;
    }

    /** Whether one of them is speaking it now: the mouth goes only as long as the words last. */
    static boolean talking(String who, float t) {
        for (Say s : ALL) if (s.who.equals(who) && t >= s.at && t < s.at + Math.min(s.ticks - 8, 38)) return true;
        return false;
    }

    /** 0..1, popping open an eighth over its size and settling; gone in six ticks. */
    public static float alpha(Say s, float t) { return s.tag ? 1 : Mth.clamp(Math.min((t - s.at + 1) / 4F, (s.at + s.ticks - t) / 6F), 0, 1); }

    public static float pop(Say s, float t) {
        float u = (t - s.at) / 6F;
        return s.tag || u >= 1 ? 1 : (float) (0.55 + 0.45 * u + 0.35 * Math.sin(Math.PI * Mth.clamp(u, 0, 1)) * (1 - u * 0.4));
    }

    /** What it hangs over: the top of whoever says it. */
    public static Vec3 anchor(Say s, float t) {
        if (s.wisp()) return Wisps.at(Wisps.W.valueOf(s.who.substring(5)), t).add(0, s.up, 0);
        if (s.who.startsWith("player:")) return Band.face(Band.P.valueOf(s.who.substring(7)), t).add(0, s.up, 0);
        if (s.who.startsWith("ghost:")) return Ghosts.mid(Ghosts.G.valueOf(s.who.substring(6)), t).add(0, s.up, 0);
        Rope.Who w = Rope.who(s.who.substring(5));
        Rope.Act a = w.act(t);
        Vec3 top = Bosses.top(w.name(), t);
        return top != null ? top.add(0, s.up, 0) : a.at().add(0, w.h() * w.scale() * a.size() + s.up, 0);
    }

    static void cues(List<Cue> l) {
        for (Say s : ALL) if (!s.sound.isEmpty()) l.add(new Cue(s.at, s.sound, s.who, s.volume * (s.id.equals("junkall") ? 0.6F : 1), s.pitch));
    }
}
