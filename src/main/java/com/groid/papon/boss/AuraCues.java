package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.List;

/** Every sound of scene 3 but the lines, the band and the stands' own bed ({@link AuraScene#noise}), as {@link TruckCues}: on the beats aura.* of the scene's clock,
 *  in the bowl's own blocks ({@link AuraScene}). For the game (PaponBossEntity.tickAura), the drawn clip and the critic. He makes no sound walking (the user). */
public final class AuraCues {
    private AuraCues() {}

    public static final List<Cue> CUES = cues();

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // they have him; and he is so sorry
        stands(l, "", 1, 0, "papon:aura.roar", 0.8F, 1.0F);
        him(l, "line", 2, "minecraft:item.armor.equip_leather", 0.7F, 0.9F);
        him(l, "poor", 0, "papon:finale.swoosh", 0.6F, 0.8F);
        him(l, "guest", 1, "papon:finale.swoosh", 0.5F, 1.0F);
        stands(l, "guest", 6, 0, "papon:aura.swoon", 0.7F, 1.0F);
        // here it comes
        stands(l, "drop", -20, 8, "papon:aura.roar", 0.7F, 1.1F);
        him(l, "drop", -12, "papon:finale.swoosh", 0.7F, 0.6F);
        stands(l, "drop", 0, -8, "papon:aura.roar", 1.3F, 0.96F);
        stands(l, "drop", 2, 9, "papon:aura.roar", 1.2F, 1.05F);
        him(l, "drop", 0, "papon:finale.thud", 1.0F, 0.6F);
        guns(l, "drop");
        // a hand to his ear
        him(l, "ear", -3, "papon:finale.swoosh", 0.7F, 1.0F);
        stands(l, "ear", 38, 9, "papon:aura.roar", 1.1F, 1.08F);
        // once round the house; his name, on every other beat; and whoever he is looking at
        double beat = (AuraScene.at("ole") - AuraScene.at("circle")) / 7.0;
        for (int i = 0; i < 7; i++) stands(l, "circle", (int) Math.round(i * 2 * beat), i % 2 == 0 ? 8 : -8, "papon:aura.chant", 1.1F, 1.0F);
        for (int i = 0; i < 4; i++) him(l, "circle", 2 + i * 30, "papon:finale.swoosh", 0.7F, 0.8F + 0.1F * i);
        stands(l, "sea", 2, 8, "papon:aura.swoon", 1.0F, 1.1F);
        stands(l, "sea", 6, -6, "papon:aura.roar", 1.1F, 1.0F);
        stands(l, "ole", 0, 0, "papon:aura.roar", 1.2F, 1.12F);
        him(l, "ole", 0, "papon:finale.thud", 0.8F, 0.8F);
        stands(l, "play", 4, -8, "papon:aura.roar", 0.9F, 0.94F);
        // down; and up; and WILD
        him(l, "gather", 2, "papon:finale.swoosh", 0.8F, 0.55F);
        stands(l, "gather", 6, 0, "papon:aura.gasp", 0.9F, 0.8F);
        him(l, "boom", -10, "papon:finale.swoosh", 1.0F, 0.7F);
        for (int i = 0; i < 3; i++) stands(l, "boom", i * 2, i == 0 ? 0 : i == 1 ? 10 : -10, "papon:aura.roar", 1.5F, 0.92F + 0.08F * i);
        him(l, "boom", 0, "papon:finale.thud", 1.0F, 0.5F);
        him(l, "boom", 0, "minecraft:entity.lightning_bolt.impact", 0.8F, 0.7F);
        guns(l, "boom");
        stands(l, "boom", 24, 6, "papon:aura.roar", 1.2F, 1.06F);
        // one girl
        her(l, "solo", 6, "papon:aura.swoon", 0.32F, 1.45F);
        him(l, "smirk", 4, "papon:finale.ting", 0.4F, 0.8F);
        // round, all at once; and what has he got there
        him(l, "spin", 1, "papon:finale.swoosh", 0.9F, 1.0F);
        him(l, "spin", 7, "papon:finale.swoosh", 1.0F, 1.35F);
        him(l, "land", 0, "papon:aura.heel", 1.0F, 1.0F);
        him(l, "land", 0, "papon:aura.chomp", 0.8F, 1.0F);
        him(l, "land", 2, "papon:finale.ting", 0.8F, 1.35F);
        stands(l, "land", 3, 0, "papon:aura.swoon", 1.3F, 1.0F);
        him(l, "wink", 2, "papon:finale.swoosh", 0.4F, 1.8F);
        him(l, "ting", 0, "papon:finale.ting", 1.0F, 1.0F);
        her(l, "ting", 3, "papon:finale.gasp", 1.0F, 1.5F);
        // and it is hers
        him(l, "take", 0, "papon:finale.pop", 0.7F, 1.4F);
        him(l, "toss", 0, "papon:finale.swoosh", 1.0F, 1.2F);
        stands(l, "toss", 3, 0, "papon:aura.roar", 0.8F, 1.15F);
        her(l, "near", 2, "papon:finale.swoosh", 0.8F, 1.7F);
        her(l, "catch", 0, "papon:aura.palma", 1.0F, 1.35F);
        her(l, "catch", 2, "papon:aura.swoon", 0.38F, 1.5F);
        stands(l, "catch", 4, 0, "papon:aura.roar", 1.1F, 1.0F);
        her(l, "faint", 0, "papon:aura.swoon", 0.29F, 1.7F);
        her(l, "faint", 8, "papon:finale.thud", 0.9F, 1.1F);
        // where were we
        him(l, "where", 3, "minecraft:item.armor.equip_leather", 0.7F, 0.8F);
        him(l, "where", 33, "papon:finale.swoosh", 0.7F, 0.7F);
        stands(l, "where", 34, 0, "papon:aura.roar", 1.1F, 1.0F);
        stands(l, "fight", -6, 0, "papon:aura.roar", 1.3F, 0.95F);
        rockets(l);
        return List.copyOf(l);
    }

    /** The paper guns: all round, not quite together. */
    private static void guns(List<Cue> l, String beat) {
        for (int i = 0; i < 5; i++) stands(l, beat, i, 10 - 5 * i, "papon:aura.cannon", 0.6F, 0.55F + 0.07F * i);
        for (int i = 0; i < 3; i++) him(l, beat, 2 + i * 9, "minecraft:block.fire.extinguish", 0.4F, 0.7F + 0.1F * i);
    }

    /** Up, and the bang of it: no more than one of each every few ticks (there are dozens: AuraScene.shells). */
    private static void rockets(List<Cue> l) {
        int up = -99, bang = -99;
        List<AuraScene.Shell> all = new java.util.ArrayList<>(AuraScene.shells());
        all.sort(java.util.Comparator.comparingInt(AuraScene.Shell::at));
        for (AuraScene.Shell s : all) {
            net.minecraft.world.phys.Vec3 p = new net.minecraft.world.phys.Vec3(s.place().x * 0.4, 12, s.place().z * 0.4);
            // (behind his words while he has something to say)
            float loud = s.at() > AuraScene.at("listen") - 4 && s.at() < AuraScene.at("listen") + 40 || s.at() > AuraScene.at("wild") && s.at() < AuraScene.at("boom") ? 0.5F : 1;
            if (s.at() - AuraScene.CLIMB - up >= 5) { up = s.at() - AuraScene.CLIMB; l.add(new Cue("", up, "papon:aura.launch", p.x, p.y, p.z, 0.32F * loud, 0.9F + 0.05F * (up % 5))); }
            if (s.at() - bang < 3) continue;
            bang = s.at();
            l.add(new Cue("", bang, s.size() > 8.1F ? "papon:aura.burst" : "papon:aura.burst_small", p.x, p.y, p.z, 0.5F * loud, 0.8F + 0.06F * (bang % 6)));
            if (bang % 4 == 0) l.add(new Cue("", bang + 9, "papon:aura.twinkle", p.x, p.y, p.z, 0.3F * loud, 1));
        }
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, 0, 2, 0.4, volume, pitch)); }

    /** (heard all over the bowl, and as loud as it is asked to be: aura.* carry 96 blocks, sounds.json; the bed under them is the stadium) */
    private static void stands(List<Cue> l, String beat, int after, double x, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, x, 6, 13, 0.55F * volume, pitch)); }

    private static void her(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, -4.9, 8, 23, volume * 2, pitch)); }

    private static String name(String beat) { return beat.isEmpty() ? "" : beat.equals("line") || beat.equals("poor") || beat.equals("guest") ? "apology." + beat : "aura." + beat; }
}
