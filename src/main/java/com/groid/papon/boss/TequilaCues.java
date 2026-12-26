package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.List;

/** Every sound of the tequila (BossState.CHUG, then ROAR) but the lines, as {@link TruckCues}: on the beats tequila.*, in the same blocks (he stands at 1.2 0 5.6,
 *  you at 1.2 0 2.4). For the game (PaponBossEntity.tickChug), the drawn clip and the critic. */
public final class TequilaCues {
    private TequilaCues() {}

    public static final List<Cue> CUES = cues();

    /** How far round he still is from you (degrees): he comes down with his back to you and turns. The entity turns, not the clip: clips blend into one another. */
    public static float turn(int t) {
        float k = Math.max(0, Math.min(1, (t - 2) / 10F));
        return 180 * (1 - k * k * (3 - 2 * k));
    }

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // (the landing is the leap's own, TruckCues) round he comes to you, breathing; behind his back; two glasses out of nowhere
        him(l, "", 3, "minecraft:block.gravel.step", 1.0F, 0.6F);
        him(l, "", 5, "papon:finale.swoosh", 0.6F, 0.7F);
        him(l, "", 12, "minecraft:block.gravel.step", 1.0F, 0.8F);
        him(l, "", 15, "papon:finale.gasp", 0.35F, 0.6F);
        him(l, "reach", 0, "minecraft:item.armor.equip_leather", 0.9F, 0.9F);
        him(l, "reach", 6, "minecraft:item.bundle.remove_one", 0.9F, 0.8F);
        him(l, "out", -1, "papon:finale.pop", 1.0F, 0.95F);
        him(l, "out", 1, "papon:finale.pop", 1.0F, 1.2F);
        him(l, "out", 3, "papon:finale.ting", 0.8F, 1.3F);
        him(l, "out", 6, "papon:finale.ting", 0.7F, 1.6F);
        // one for you
        him(l, "offer", 2, "minecraft:item.armor.equip_leather", 0.5F, 1.1F);
        him(l, "hold", 0, "papon:finale.swoosh", 0.45F, 1.4F);
        him(l, "hold", 4, "papon:finale.ting", 0.5F, 1.9F);
        him(l, "hold", 18, "minecraft:block.glass.hit", 0.4F, 1.8F);
        you(l, "you", 6, "minecraft:block.wool.step", 0.8F, 1.2F);
        you(l, "you", 20, "minecraft:block.wool.step", 0.8F, 1.0F);
        for (int i = 0; i < 2; i++) him(l, "eyes", 2 + i * 12, "minecraft:entity.warden.heartbeat", 0.9F, 0.9F + 0.06F * i);
        // open wide; CLAP
        him(l, "wide", 0, "papon:finale.swoosh", 0.9F, 0.7F);
        him(l, "salud", 0, "minecraft:block.glass.break", 1.0F, 0.8F);
        him(l, "salud", 0, "minecraft:block.glass.break", 1.0F, 1.2F);
        him(l, "salud", 0, "papon:finale.thud", 1.0F, 1.2F);
        for (int i = 0; i < 4; i++) him(l, "salud", 7 + i * 3, "minecraft:block.amethyst_block.hit", 0.8F - 0.12F * i, 1.5F + 0.15F * i);
        // the same nowhere: a bottle
        him(l, "bottle", 3, "minecraft:item.armor.equip_leather", 0.8F, 0.8F);
        him(l, "bottle", 8, "papon:finale.pop", 1.0F, 0.75F);
        him(l, "bottle", 11, "papon:finale.ting", 0.8F, 0.9F);
        him(l, "up", -4, "minecraft:item.bottle.fill", 0.8F, 0.7F);
        int gulps = 9, up = VoiceLines.beat("tequila.up", 220), n = VoiceLines.beat("tequila.drained", 306) - up;
        for (int i = 0; i < gulps; i++) him(l, "up", (int) (n * (i + 0.45) / gulps), "minecraft:entity.generic.drink", 1.3F, 0.95F - 0.04F * i);
        him(l, "drained", 0, "papon:finale.gasp", 1.0F, 0.75F);
        // turned over; shaken; one drop; gone
        for (int i = 0; i < 4; i++) him(l, "drip", -10 + i * 2, "minecraft:block.glass.hit", 0.5F, 1.3F + 0.1F * (i % 2));
        him(l, "drip", 7, "minecraft:block.pointed_dripstone.drip_water", 1.6F, 1.2F);
        him(l, "toss", 0, "minecraft:entity.player.burp", 1.0F, 0.6F);
        him(l, "toss", 2, "papon:finale.swoosh", 0.9F, 0.8F);
        // three of you; a long way off, the bottle
        for (int i = 0; i < 3; i++) him(l, "dizzy", 3 + i * 15, "papon:finale.swoosh", 0.5F, 0.45F + 0.05F * (i % 2));
        l.add(new Cue("tequila.crash", 0, "minecraft:block.glass.break", -6, 1, 22, 1.4F, 0.9F));
        l.add(new Cue("tequila.crash", 4, "minecraft:entity.cat.hiss", -6, 1, 22, 1.4F, 1.0F));
        him(l, "dizzy", 26, "papon:finale.gasp", 0.4F, 0.55F);
        // his fist comes round at nobody; you look; so does he
        him(l, "wrong", 2, "minecraft:block.gravel.step", 0.9F, 0.8F);
        him(l, "lives", 0, "papon:finale.swoosh", 0.8F, 0.9F);
        you(l, "look", 1, "minecraft:block.wool.step", 0.8F, 1.1F);
        him(l, "look", 6, "minecraft:block.gravel.step", 0.8F, 0.8F);
        him(l, "look", 14, "minecraft:block.wooden_button.click_off", 0.5F, 1.7F);
        him(l, "look", 19, "papon:finale.gasp", 0.9F, 0.6F);
        // the roar: past the scene's end, so the game never plays it from here (tickRoar does, on its tick 6): for the clip and the critic
        him(l, "end", 6, "minecraft:entity.ravager.roar", 3.0F, 0.75F);
        return List.copyOf(l);
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(beat.isEmpty() ? "" : "tequila." + beat, after, sound, 1.2, 1.4, 5.2, volume, pitch)); }

    private static void you(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue("tequila." + beat, after, sound, 1.2, 1, 2.4, volume, pitch)); }
}
