package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Every sound of scene 8 but the lines (boss/ShopScene), as TruckCues: for the game, the drawn clip and the critic. */
public final class ShopCues {
    private ShopCues() {}

    /** His lines: the beat, the line. */
    public static final String[][] LINES = {{"late", "open_late"}, {"real", "open_real"}, {"fraud", "open_fraud"}, {"house", "open_house"}};

    public static final Map<BossState, List<Cue>> CUES = Map.of(BossState.P6_OPEN, cues());

    private static void add(List<Cue> l, String beat, int after, String sound, double x, double y, double z, float volume, float pitch) {
        l.add(new Cue(beat.isEmpty() ? "" : "open." + beat, after, sound, x, y, z, volume, pitch));
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, 0, 2.6, -1.6, volume, pitch); }

    private static void small(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, -0.75, 1, 1, volume, pitch); }

    private static List<Cue> cues() {
        List<Cue> l = new ArrayList<>();
        // nobody there: a sign on a chain, a wind that has petals in it
        add(l, "", 2, "papon:end.away", 0, 4, 2, 0.55F, 1.25F);
        add(l, "", 12, "minecraft:block.chain.step", 1.5, 3.2, 0.2, 0.7F, 0.6F);
        add(l, "", 34, "minecraft:block.chain.step", 1.5, 3.2, 0.2, 0.5F, 0.7F);
        // it lands; every light in the place
        add(l, "touch", 0, "papon:finale.ting", 0.3, 1.6, -0.7, 0.6F, 1.5F);
        add(l, "light", 0, "minecraft:block.lever.click", 0, 2, -2, 0.9F, 0.7F);
        add(l, "light", 0, "papon:finale.shimmer", 0, 2, -1, 0.6F, 0.9F);
        add(l, "light", 2, "minecraft:item.firecharge.use", -1, 1.5, -5.5, 0.6F, 0.8F);
        for (int i = 0; i < 6; i++) add(l, "light", 12 + 11 * i, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.2F, 1.0F + 0.07F * (i % 3));
        // the hat first
        him(l, "rise", 0, "papon:end.lift", 0.6F, 1.15F);
        him(l, "rise", 13, "papon:finale.swoosh", 0.45F, 0.8F);
        add(l, "rise", 21, "minecraft:block.wood.hit", -0.5, 1.5, -0.8, 0.8F, 0.8F);
        add(l, "rise", 24, "minecraft:block.wood.hit", 0.5, 1.5, -0.8, 0.8F, 0.9F);
        him(l, "see", 0, "minecraft:item.armor.equip_leather", 0.4F, 0.8F);
        // yours, over the counter; read; under the apron
        add(l, "coupon", 0, "minecraft:item.book.page_turn", 0.7, 1.2, 1.2, 0.9F, 1.1F);
        add(l, "coupon", 4, "papon:finale.shimmer", 0.6, 1.8, 0.4, 0.4F, 1.4F);
        add(l, "read", 0, "minecraft:item.book.page_turn", 0.4, 2.2, -0.4, 0.8F, 0.9F);
        add(l, "read", 16, "papon:finale.ting", 0.4, 2.2, -0.4, 0.4F, 1.7F);
        him(l, "took", 0, "minecraft:item.book.put", 0.8F, 1.0F);
        him(l, "took", 7, "minecraft:item.armor.equip_leather", 0.5F, 1.1F);
        // one, with everything
        add(l, "cook", 0, "minecraft:entity.generic.burn", -0.6, 1.5, -3, 0.3F, 1.4F);
        add(l, "cook", 6, "papon:finale.swoosh", -0.4, 2, -1.6, 0.4F, 1.4F);
        add(l, "cook", 14, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.4F, 1.1F);
        him(l, "flip", 0, "papon:finale.pop", 0.8F, 1.1F);
        add(l, "flip", 2, "papon:finale.swoosh", 0, 2.6, -0.4, 0.5F, 1.6F);
        add(l, "given", 0, "minecraft:entity.item.pickup", 0.7, 1.1, 1.1, 0.8F, 0.9F);
        add(l, "given", 2, "papon:finale.ting", 0.7, 1.1, 1.1, 0.6F, 1.2F);
        // and here he comes
        for (int i = 0; i < 4; i++) {
            add(l, "little", 1 + (int) (7.5 * i), "minecraft:entity.slime.jump_small", -4 + 0.8 * i, 0.5, 5 - i, 0.5F, 1.5F + 0.05F * i);
            add(l, "little", 7 + (int) (7.5 * i), "minecraft:block.grass.step", -3.4 + 0.8 * i, 0, 4.3 - i, 0.7F, 1.2F);
        }
        small(l, "out", -10, "minecraft:item.bundle.remove_one", 1.0F, 0.9F);
        small(l, "out", 0, "papon:finale.pop", 0.8F, 1.15F);
        small(l, "out", 5, "papon:finale.ting", 0.55F, 1.25F);
        for (int i = 0; i < 3; i++) add(l, "out", 14 + 6 * i, "minecraft:item.book.page_turn", -0.4, 2.2, 0.2 - 0.2 * i, 0.6F, 1.2F + 0.1F * i);
        add(l, "fake", 0, "papon:finale.shimmer", -0.3, 2.1, -0.5, 0.3F, 1.5F);
        // it all goes quiet, as it did the first time
        add(l, "half", -3, "minecraft:block.fire.extinguish", -1, 1.5, -5.5, 0.35F, 1.1F);
        him(l, "half", 0, "minecraft:entity.slime.squish", 0.9F, 0.6F);
        him(l, "blank", 0, "minecraft:entity.slime.squish", 1.0F, 0.5F);
        him(l, "blank", 14, "minecraft:entity.warden.heartbeat", 0.7F, 0.9F);
        him(l, "fraud", -10, "minecraft:block.barrel.open", 0.35F, 0.5F);
        // his knees
        for (int i = 0; i < 12; i++) small(l, "tremble", 2 + i * 3, "minecraft:block.bone_block.hit", 0.3F + 0.03F * (i % 3), 1.7F + 0.1F * (i % 2));
        small(l, "tremble", 0, "papon:finale.gasp", 0.7F, 1.35F);
        small(l, "tremble", 24, "minecraft:block.pointed_dripstone.drip_water", 1.0F, 1.1F);
        // and back it comes, one side and then the other
        him(l, "back", 0, "minecraft:entity.slime.squish", 0.8F, 0.9F);
        him(l, "back", 12, "minecraft:entity.slime.squish", 0.8F, 1.15F);
        add(l, "back", 14, "minecraft:item.firecharge.use", -1, 1.5, -5.5, 0.35F, 1.0F);
        him(l, "house", 6, "papon:finale.swoosh", 0.4F, 0.9F);
        // everybody
        small(l, "wide", 0, "minecraft:entity.slime.jump_small", 0.6F, 1.6F);
        small(l, "wide", 14, "minecraft:entity.slime.jump_small", 0.6F, 1.7F);
        add(l, "wide", 4, "papon:finale.shimmer", 0, 3, 0, 0.6F, 1.1F);
        for (int i = 0; i < 5; i++) add(l, "wide", 6 + 13 * i, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.6F, 1.0F + 0.06F * (i % 3));
        add(l, "wide", 26, "minecraft:block.bell.use", 1.2, 2, -0.6, 0.5F, 1.6F);
        return List.copyOf(l);
    }
}
