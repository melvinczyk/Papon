package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.List;

/** Every sound of the knockdown but his lines, as {@link TruckCues}: on the beats salt.* of the scene's clock, in the blocks of {@link SaltScene}. There is no music and no
 *  crowd: what is heard is him. */
public final class SaltCues {
    private SaltCues() {}

    public static final List<Cue> CUES = cues();

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // everything stops
        put(l, "", 0, "papon:salt.blow", 1.0F, 1.0F);
        put(l, "", 1, "papon:salt.ring", 0.8F, 1.0F);
        put(l, "knee", 0, "papon:finale.thud", 1.0F, 0.55F);
        put(l, "knee", 0, "minecraft:block.gravel.break", 1.0F, 0.6F);
        // his heart, and it is not slowing down
        for (int t : new int[]{26, 38, 50, 61, 70, 78, 86}) put(l, "", t, "papon:salt.heart", 0.9F, 1.0F);
        for (int t : SaltScene.DROPS) { put(l, "", t, "papon:salt.cough", 0.8F, 1.0F); put(l, "", t + 7, "papon:salt.drip", 0.9F, 1.0F); }
        put(l, "hand", 2, "minecraft:item.armor.equip_leather", 0.7F, 0.8F);
        put(l, "hand", 22, "minecraft:item.armor.equip_leather", 0.6F, 1.0F);
        put(l, "kneel_end", 1, "minecraft:item.armor.equip_leather", 0.6F, 0.7F);
        // the back of his hand; and up
        put(l, "wipe", 4, "minecraft:item.armor.equip_leather", 1.0F, 0.6F);
        put(l, "up", 0, "minecraft:block.gravel.step", 1.0F, 0.7F);
        put(l, "up", 4, "papon:finale.swoosh", 0.6F, 0.6F);
        put(l, "up", 14, "papon:finale.thud", 0.6F, 0.9F);
        // the apron, past our ear
        put(l, "rip", 0, "papon:salt.rip", 1.0F, 1.0F);
        put(l, "rip", 4, "papon:finale.swoosh", 1.0F, 0.8F);
        put(l, "crack1", 0, "papon:salt.crack", 1.0F, 1.0F);
        put(l, "crack2", 0, "papon:salt.crack", 1.0F, 0.85F);
        // out of the sky
        put(l, "talk_end", 4, "papon:finale.swoosh", 0.5F, 0.9F);
        put(l, "snap", 0, "papon:salt.snap", 1.0F, 1.0F);
        put(l, "snap", 1, "papon:salt.fall", 0.9F, 1.0F);
        put(l, "stop", 0, "papon:salt.stop", 1.0F, 1.0F);
        put(l, "pour", 0, "papon:salt.pour", 1.0F, 1.0F);
        put(l, "pour", 4, "papon:salt.glow", 0.8F, 1.0F);
        put(l, "bliss", 0, "minecraft:block.sand.fall", 1.0F, 0.8F);
        put(l, "bliss", 12, "papon:salt.glow", 0.8F, 1.25F);
        put(l, "burst", 0, "minecraft:block.glass.break", 1.0F, 0.6F);
        put(l, "burst", 0, "papon:finale.pop", 1.0F, 0.6F);
        put(l, "burst", 2, "papon:salt.in", 1.0F, 1.0F);
        put(l, "bake", 0, "papon:salt.bake", 1.0F, 1.0F);
        put(l, "bake", 0, "papon:finale.thud", 1.0F, 0.45F);
        put(l, "kiss", 2, "papon:aura.smack", 0.9F, 1.0F);
        put(l, "kiss", 6, "papon:finale.ting", 1.0F, 1.1F);
        put(l, "gone", 4, "papon:salt.heart", 1.0F, 0.8F);
        // and all of it
        put(l, "season_end", 1, "papon:salt.rumble", 1.0F, 1.0F);
        put(l, "scream", 0, "papon:salt.scream", 1.0F, 1.0F);
        put(l, "scream", 0, "minecraft:entity.lightning_bolt.impact", 1.0F, 0.6F);
        for (int i = 0; i < 4; i++) put(l, "scream", 7 + i * 9, "minecraft:entity.lightning_bolt.thunder", 0.8F, 0.9F + 0.1F * i);
        put(l, "mouth", 0, "papon:finale.swoosh", 1.0F, 0.5F);
        return List.copyOf(l);
    }

    private static void put(List<Cue> l, String beat, int after, String sound, float volume, float pitch) {
        int at = (beat.isEmpty() ? 0 : SaltScene.at(beat)) + after;
        if (at < 50000) l.add(new Cue("", at, sound, 0, 1.2, 0.4, volume, pitch));
    }
}
