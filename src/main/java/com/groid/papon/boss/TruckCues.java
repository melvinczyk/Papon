package com.groid.papon.boss;

import java.util.List;

/**
 * Every sound of the unmasking at the truck (BossState.TRUCK) but the lines: what, when (ticks after a beat of truck.*), where (the truck's own blocks:
 * the window 0 0 0, out +z, x to the left of the line looking out; he cooks at 0 1 -2.6), how loud. One list for the game (PaponBossEntity.tickTruck), for
 * the drawn clip's sound and for the critic (nothing big moves in silence: test fight/TruckCritic), as the finale's Ofrenda.CUES.
 */
public final class TruckCues {
    private TruckCues() {}

    public record Cue(String beat, int after, String sound, double x, double y, double z, float volume, float pitch) {
        public int at() { return (beat.isEmpty() ? 0 : VoiceLines.beat(beat.contains(".") ? beat : "truck." + beat, -1000)) + after; }
    }

    public static final List<Cue> CUES = cues();

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // the griddle, until half his smile goes
        int quiet = VoiceLines.beat("truck.half", 170);
        for (int t = 1, i = 0; t < quiet - 6; t += 9 + i * 5 % 7, i++) grill(l, t, "minecraft:block.campfire.crackle", 1.8F, 0.9F + i % 4 * 0.08F);
        for (int t = 0; t < quiet - 30; t += 46) grill(l, t, "minecraft:entity.generic.burn", 0.22F, 1.5F);
        grill(l, 9, "minecraft:item.flintandsteel.use", 0.25F, 0.6F);
        // up on his toes, twice; the pack; there it is
        small(l, "", 6, "minecraft:entity.slime.jump_small", 0.35F, 1.5F);
        small(l, "", 10, "minecraft:block.grass.step", 0.6F, 1.2F);
        small(l, "", 16, "minecraft:entity.slime.jump_small", 0.4F, 1.6F);
        small(l, "", 20, "minecraft:block.grass.step", 0.6F, 1.25F);
        small(l, "dig", 3, "minecraft:item.armor.equip_leather", 0.8F, 1.3F);
        small(l, "dig", 9, "minecraft:item.bundle.remove_one", 1.0F, 0.9F);
        small(l, "dig", 14, "minecraft:item.bundle.insert", 1.0F, 1.1F);
        small(l, "out", 0, "papon:finale.pop", 0.8F, 1.15F);
        small(l, "out", 5, "papon:finale.ting", 0.55F, 1.25F);
        // over the counter, end over end; it stops in front of him; the flick
        small(l, "give", 5, "minecraft:entity.slime.jump_small", 0.4F, 1.3F);
        l.add(new Cue("give", 7, "papon:finale.swoosh", 0, 2.2, 0.2, 0.55F, 1.35F));
        for (int i = 0; i < 4; i++) l.add(new Cue("give", 10 + i * 6, "minecraft:item.book.page_turn", 0, 2.4, -0.2 - i * 0.1, 0.6F, 1.2F + i * 0.1F));
        l.add(new Cue("take", 0, "papon:finale.shimmer", 0, 2.1, -0.5, 0.3F, 1.5F));
        him(l, "take", 9, "papon:finale.swoosh", 0.4F, 1.8F);
        l.add(new Cue("take", 10, "minecraft:item.book.page_turn", 0, 2.1, -0.5, 0.9F, 0.9F));
        // reads; it goes quiet; one half of the smile, the other
        l.add(new Cue("stop", 2, "minecraft:item.book.page_turn", 0, 2.1, -0.5, 0.45F, 1.45F));
        grill(l, quiet - 3, "minecraft:block.fire.extinguish", 0.35F, 1.1F);
        him(l, "half", 0, "minecraft:entity.slime.squish", 0.9F, 0.6F);
        him(l, "blank", 0, "minecraft:entity.slime.squish", 1.0F, 0.5F);
        // down on his elbows; the counter takes it
        him(l, "lean", 0, "minecraft:item.armor.equip_leather", 0.6F, 0.7F);
        l.add(new Cue("lean", 8, "minecraft:block.wooden_door.open", 0, 1.5, -1.2, 0.35F, 0.55F));
        l.add(new Cue("lean", 11, "minecraft:item.book.page_turn", -0.4, 2, -0.1, 0.6F, 1.1F));
        // he jumps, turns, points; his knees
        small(l, "turn", 1, "papon:finale.gasp", 0.8F, 1.35F);
        small(l, "turn", 5, "minecraft:block.grass.step", 0.7F, 1.2F);
        small(l, "turn", 9, "minecraft:block.grass.step", 0.7F, 1.1F);
        small(l, "point", -3, "papon:finale.swoosh", 0.45F, 1.7F);
        for (int i = 0; i < 9; i++) small(l, "turn", 16 + i * 3, "minecraft:block.bone_block.hit", 0.22F + 0.03F * (i % 3), 1.7F + 0.1F * (i % 2));
        // his head comes round: a neck like a door; then only a heart
        him(l, "line", 0, "minecraft:block.barrel.open", 0.4F, 0.5F);
        for (int i = 0; i < 4; i++) him(l, "line", 12 + i * 15, "minecraft:entity.warden.heartbeat", 0.7F + 0.12F * i, 0.9F + 0.04F * i);
        him(l, "fraud", -8, "papon:finale.gasp", 0.8F, 0.62F);
        // on the word: the counter, the pans, everyone who had an order
        him(l, "fraud", 0, "minecraft:entity.zombie.attack_wooden_door", 0.7F, 0.6F);
        him(l, "fraud", 0, "minecraft:entity.generic.explode", 0.45F, 1.5F);
        grill(l, "fraud", 2, "minecraft:block.chain.break", 0.9F, 0.8F);
        grill(l, "fraud", 5, "minecraft:block.lantern.hit", 0.9F, 0.9F);
        grill(l, "fraud", 9, "minecraft:block.chain.hit", 0.8F, 1.1F);
        l.add(new Cue("fraud", 3, "papon:finale.swoosh", -0.7, 2, 0.6, 0.7F, 1.1F));
        l.add(new Cue("fraud", 8, "minecraft:item.book.page_turn", -1.3, 1.9, 2.2, 0.8F, 1.3F));
        l.add(new Cue("fraud", 6, "papon:crowd.gasp", 0, 1.5, 7, 0.55F, 1.1F));
        // both hands; off; at the lens
        him(l, "rip", 0, "minecraft:item.armor.equip_leather", 0.8F, 0.8F);
        him(l, "rip", 6, "minecraft:entity.sheep.shear", 1.0F, 0.75F);
        him(l, "rip", 6, "minecraft:block.wool.break", 1.0F, 0.7F);
        him(l, "rip", 8, "papon:finale.swoosh", 0.9F, 0.85F);
        l.add(new Cue("rip", 17, "minecraft:block.wool.fall", -1, 1, 1.5, 0.9F, 0.8F));
        l.add(new Cue("rip", 20, "minecraft:block.lantern.hit", 1.4, 1.2, 1.2, 0.5F, 1.5F));
        // up on the counter; the pose
        him(l, "counter", -2, "papon:finale.swoosh", 0.7F, 0.7F);
        l.add(new Cue("counter", 4, "papon:finale.thud", 0, 1.5, -0.8, 0.9F, 0.95F));
        l.add(new Cue("counter", 4, "minecraft:block.wood.fall", 0, 1.5, -0.8, 1.0F, 0.6F));
        l.add(new Cue("counter", 7, "minecraft:block.glass.hit", 1.2, 1.5, -1.4, 0.8F, 1.3F));
        // his fist down at you; the stamp on "I AM"
        him(l, "who", 0, "papon:finale.swoosh", 0.6F, 1.2F);
        l.add(new Cue("who", (int) (VoiceLines.beat("truck.tilt", 547) - 14 - VoiceLines.beat("truck.who", 500)) * 62 / 100, "papon:finale.thud", 0, 1.5, -0.8, 0.9F, 1.1F));
        // the little one's head goes over
        small(l, "tilt", 4, "minecraft:block.bamboo_wood_door.open", 0.35F, 1.6F);
        // caught: nothing but his eyes
        for (int t : new int[]{9, 19, 29, 35}) him(l, "frozen", t, "minecraft:block.wooden_button.click_off", 0.35F, 1.9F);
        him(l, "frozen", 24, "minecraft:block.pointed_dripstone.drip_water", 1.0F, 1.1F);
        // the arms come down; he draws himself up; the other foot
        him(l, "down", 1, "minecraft:item.armor.equip_leather", 0.7F, 0.6F);
        him(l, "down", 8, "minecraft:entity.slime.squish", 0.35F, 0.7F);
        him(l, "up", 0, "minecraft:item.armor.equip_leather", 0.7F, 0.8F);
        l.add(new Cue("manager", 7, "papon:finale.thud", 0, 1.5, -0.8, 1.0F, 0.9F));
        him(l, "manager", 8, "papon:finale.ting", 0.8F, 1.0F);
        l.add(new Cue("end", 4, "minecraft:block.wood.hit", 0, 1.5, -0.8, 0.9F, 0.6F));
        l.add(new Cue("end", 7, "papon:finale.swoosh", 0, 2.5, 0.5, 1.0F, 0.75F));
        return List.copyOf(l);
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(beat, after, sound, 0, 2.6, -1.6, volume, pitch)); }

    private static void small(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(beat, after, sound, 0, 1, 0.9, volume, pitch)); }

    private static void grill(List<Cue> l, int at, String sound, float volume, float pitch) { grill(l, "", at, sound, volume, pitch); }

    private static void grill(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { l.add(new Cue(beat, after, sound, -1, 1.5, -5.5, volume, pitch)); }
}
