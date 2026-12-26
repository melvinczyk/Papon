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
        // (2026-12-24, as GuardianCues: one sound a thing, and nothing for a sleeve.) Nobody there: a sign on a chain, a wind that has petals in it
        add(l, "", 2, "papon:end.away", 0, 4, 2, 0.55F, 1.25F);
        add(l, "", 12, "minecraft:block.chain.step", 1.5, 3.2, 0.2, 0.7F, 0.6F);
        // it lands; every light in the place
        add(l, "light", 0, "minecraft:block.lever.click", 0, 2, -2, 0.9F, 0.7F);
        add(l, "light", 2, "minecraft:item.firecharge.use", -1, 1.5, -5.5, 0.6F, 0.8F);
        for (int i = 0; i < 6; i += 2) add(l, "light", 12 + 11 * i, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.2F, 1.0F + 0.07F * (i % 3));
        // the hat first; his hands on the counter
        him(l, "rise", 0, "papon:end.lift", 0.6F, 1.15F);
        add(l, "rise", 21, "minecraft:block.wood.hit", 0, 1.5, -0.8, 0.8F, 0.8F);
        // yours, over the counter; read; under the apron
        add(l, "coupon", 0, "minecraft:item.book.page_turn", 0.7, 1.2, 1.2, 0.9F, 1.1F);
        for (String b : new String[]{"read", "real", "fake"}) add(l, b, 0, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.2F, 1.05F);          // (his grill is on)
        him(l, "took", 0, "minecraft:item.book.put", 0.8F, 1.0F);
        // one, with everything
        add(l, "cook", 14, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.4F, 1.1F);
        him(l, "flip", 0, "papon:finale.pop", 0.8F, 1.1F);
        add(l, "given", 2, "papon:finale.ting", 0.7, 1.1, 1.1, 0.6F, 1.2F);
        // and here he comes
        for (int i = 0; i < 4; i++) add(l, "little", 1 + (int) (7.5 * i), "minecraft:entity.slime.jump_small", -4 + 0.8 * i, 0.5, 5 - i, 0.5F, 1.5F + 0.05F * i);
        small(l, "out", 0, "papon:finale.pop", 0.8F, 1.15F);
        add(l, "out", 14, "minecraft:item.book.page_turn", -0.4, 2.2, 0.2, 0.6F, 1.2F);
        // it all goes quiet, as it did the first time
        add(l, "half", -3, "minecraft:block.fire.extinguish", -1, 1.5, -5.5, 0.35F, 1.1F);
        him(l, "blank", 14, "minecraft:entity.warden.heartbeat", 0.7F, 0.9F);
        // his knees
        for (int i = 0; i < 12; i += 2) small(l, "tremble", 2 + i * 3, "minecraft:block.bone_block.hit", 0.3F + 0.03F * (i % 3), 1.7F + 0.1F * (i % 4 / 2));
        small(l, "tremble", 0, "papon:finale.gasp", 0.7F, 1.35F);
        // and back it comes
        him(l, "back", 0, "minecraft:entity.slime.squish", 0.8F, 0.9F);
        add(l, "back", 14, "minecraft:item.firecharge.use", -1, 1.5, -5.5, 0.35F, 1.0F);
        // everybody
        for (int i = 0; i < 5; i += 2) add(l, "wide", 6 + 13 * i, "minecraft:block.campfire.crackle", -1, 1.5, -5.5, 1.6F, 1.0F + 0.06F * (i % 3));
        add(l, "wide", 26, "minecraft:block.bell.use", 1.2, 2, -0.6, 0.5F, 1.6F);
        return List.copyOf(l);
    }
}
