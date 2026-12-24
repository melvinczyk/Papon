package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.List;

/** Every sound of the aura farm (BossState.P2_APOLOGY) but the lines and the band, as {@link TruckCues}: on the beats aura.*, in the bowl's own blocks
 *  ({@link AuraScene}). For the game (PaponBossEntity.tickApology), the drawn clip and the critic. */
public final class AuraCues {
    private AuraCues() {}

    public static final List<Cue> CUES = cues();

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // over to you across the sand
        for (int i = 1; i <= AuraScene.STEPS; i++) him(l, "", i * AuraScene.STEP, "minecraft:block.sand.step", 1.0F, i % 2 == 0 ? 0.7F : 0.78F);
        him(l, "line", -2, "minecraft:item.armor.equip_leather", 0.7F, 0.9F);
        him(l, "line", 5, "minecraft:block.wool.hit", 0.8F, 0.8F);              // his hand on his heart
        him(l, "line", 32, "minecraft:item.armor.equip_leather", 0.6F, 1.1F);
        him(l, "line", 43, "papon:finale.swoosh", 0.7F, 0.9F);                   // both arms to heaven
        him(l, "line", 73, "minecraft:block.wool.hit", 0.7F, 1.0F);
        // round to the stands; a rose out of nowhere; he smells it
        him(l, "over", 1, "minecraft:item.armor.equip_leather", 0.9F, 0.8F);
        him(l, "over", 5, "minecraft:block.sand.step", 1.0F, 0.6F);
        him(l, "rose", -5, "minecraft:item.bundle.remove_one", 0.9F, 0.8F);
        him(l, "rose", 0, "papon:finale.pop", 1.0F, 1.0F);
        him(l, "rose", 3, "papon:finale.ting", 0.8F, 1.35F);
        him(l, "rose", 14, "papon:finale.sniff", 0.7F, 0.8F);
        // tok, tok, tok
        for (int i = 1; i < 4; i++) {
            him(l, "tap" + i, 0, "minecraft:block.note_block.hat", 1.0F, 0.9F);
            him(l, "tap" + i, 0, "minecraft:block.bamboo_wood.hit", 1.0F, 1.7F);
        }
        stands(l, "tap1", 4, 0, "minecraft:item.armor.equip_leather", 1.0F, 0.6F);
        him(l, "tap3", 5, "papon:finale.gasp", 0.35F, 0.6F);
        // left! right! left! right!
        for (int i = 1; i < 5; i++) {
            him(l, "hit" + i, -1, "papon:finale.swoosh", 0.8F, 1.0F + 0.12F * i);
            stands(l, "hit" + i, 0, i % 2 == 1 ? 9 : -9, "papon:crowd.chant", 1.0F, i % 2 == 1 ? 1.0F : 1.14F);
            stands(l, "hit" + i, 0, i % 2 == 1 ? 9 : -9, "papon:finale.thud", 0.55F, 1.3F);
        }
        // the wave after his hand; everybody; and that will do
        him(l, "wave", 0, "papon:finale.swoosh", 1.0F, 0.6F);
        stands(l, "wave", 2, 0, "papon:crowd.roar", 0.6F, 1.12F);
        him(l, "wave", 28, "papon:finale.swoosh", 0.8F, 0.7F);
        stands(l, "all", 0, 0, "papon:crowd.roar", 1.0F, 0.96F);
        him(l, "all", 0, "papon:finale.swoosh", 0.9F, 0.8F);
        for (int i = 0; i < 4; i++) stands(l, "all", 6 + i * 8, i % 2 == 0 ? 6 : -6, "papon:finale.thud", 0.5F, 0.9F + 0.06F * i);
        him(l, "hush", 0, "minecraft:entity.player.attack.strong", 1.0F, 0.6F);
        stands(l, "hush", 2, 0, "papon:finale.thud", 1.0F, 0.6F);
        him(l, "hush", 13, "minecraft:block.wool.step", 0.4F, 0.8F);
        // she has not sat down
        her(l, "girl", 1, "minecraft:block.wool.step", 0.7F, 1.4F);
        her(l, "sigh", 0, "papon:crowd.swoon", 0.75F, 1.35F);
        // the row looks round at her
        for (int i = 0; i < 3; i++) her(l, "sigh", 6 + i * 6, "minecraft:block.wool.step", 0.6F, 1.0F + 0.15F * i);
        him(l, "peek", 3, "minecraft:item.armor.equip_leather", 0.4F, 1.4F);
        him(l, "peek", 8, "papon:finale.ting", 0.35F, 0.8F);
        // round to her; the rose in his teeth
        him(l, "bite", 3, "minecraft:block.sand.step", 1.0F, 0.7F);
        him(l, "bite", 5, "papon:finale.swoosh", 0.5F, 1.5F);
        him(l, "chomp", 0, "papon:aura.chomp", 1.0F, 1.0F);
        him(l, "ole", -3, "papon:finale.swoosh", 0.7F, 0.9F);
        // two claps, three of his heels, round, and THERE: nobody else in the place makes a sound
        for (int i = 1; i < 3; i++) him(l, "clap" + i, 0, "papon:aura.palma", 1.0F, i == 1 ? 0.95F : 1.05F);
        for (int i = 1; i < 4; i++) him(l, "heel" + i, 0, "papon:aura.heel", 1.0F, 0.9F + 0.08F * i);
        him(l, "spin", 1, "papon:finale.swoosh", 1.0F, 0.75F);
        him(l, "spin", 9, "minecraft:block.sand.step", 1.0F, 0.9F);
        him(l, "pose", 0, "papon:aura.heel", 1.0F, 0.75F);
        him(l, "pose", 0, "papon:aura.palma", 0.8F, 0.7F);
        him(l, "brow1", 0, "papon:finale.ting", 0.4F, 1.5F);
        him(l, "brow2", 0, "papon:finale.ting", 0.4F, 1.8F);
        // out of his teeth; a kiss on it; up to her, end over end
        him(l, "pull", 0, "papon:finale.pop", 0.7F, 1.4F);
        him(l, "kiss", -4, "papon:aura.smack", 1.0F, 1.0F);
        him(l, "toss", -7, "minecraft:item.armor.equip_leather", 0.7F, 0.8F);
        him(l, "toss", 0, "papon:finale.swoosh", 1.0F, 1.2F);
        her(l, "fly", 2, "papon:finale.gasp", 0.9F, 1.5F);
        her(l, "fly", 11, "papon:finale.swoosh", 1.0F, 1.5F);
        her(l, "near", 4, "papon:finale.swoosh", 0.7F, 1.8F);
        her(l, "catch", -6, "minecraft:block.wood.step", 0.8F, 1.3F);
        her(l, "catch", 0, "papon:aura.palma", 0.9F, 1.35F);
        her(l, "catch", 1, "minecraft:block.wool.hit", 1.0F, 1.5F);
        her(l, "catch", 8, "minecraft:item.armor.equip_leather", 0.8F, 1.4F);
        her(l, "catch", 17, "papon:finale.sniff", 0.7F, 1.5F);
        her(l, "catch", 27, "papon:crowd.swoon", 0.8F, 1.5F);
        // the wink
        him(l, "wink", 2, "papon:finale.swoosh", 0.5F, 1.8F);
        him(l, "ting", 0, "papon:finale.ting", 1.0F, 1.0F);
        // she goes; the bench goes with her
        her(l, "faint", 0, "papon:crowd.swoon", 0.9F, 1.55F);
        her(l, "faint", 9, "papon:finale.gasp", 0.5F, 1.8F);
        int n = 8;
        for (int i = 0; i < n; i++) {
            float at = AuraScene.falls(i, n) + 8 - AuraScene.at("fall");
            double x = -4.9 + i * 1.4;
            l.add(new Cue("aura.fall", (int) at, "papon:finale.thud", x, 7.5, 23, 1.0F, i == n - 1 ? 0.55F : 0.9F + 0.07F * i));
            l.add(new Cue("aura.fall", (int) at, "minecraft:block.wood.hit", x, 7.5, 23, 1.0F, 0.8F + 0.07F * i));
        }
        l.add(new Cue("aura.last", 0, "minecraft:block.wool.hit", 4.9, 8, 23, 1.0F, 1.2F));
        l.add(new Cue("aura.last", 2, "papon:finale.ting", 4.9, 8, 23, 0.6F, 1.6F));
        l.add(new Cue("aura.last", 8, "minecraft:block.wood.step", 4.9, 7.5, 23, 0.9F, 0.6F));
        // what can he do
        him(l, "shrug", 2, "minecraft:item.armor.equip_leather", 0.9F, 1.0F);
        him(l, "shrug", 12, "minecraft:block.sand.step", 1.0F, 0.7F);
        stands(l, "shrug", 8, 0, "papon:crowd.roar", 0.7F, 1.0F);
        him(l, "turn", 4, "minecraft:block.sand.step", 1.0F, 0.75F);
        return List.copyOf(l);
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, 0, 2, 0.4, volume, pitch)); }

    /** (heard all over the bowl: a sound carries 16 blocks a volume) */
    private static void stands(List<Cue> l, String beat, int after, double x, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, x, 6, 13, volume * 3, pitch)); }

    private static void her(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(name(beat), after, sound, -4.9, 8, 23, volume, pitch)); }

    private static String name(String beat) { return beat.isEmpty() ? "" : beat.equals("line") ? "apology.line" : beat.equals("over") ? "apology.aura" : "aura." + beat; }
}
