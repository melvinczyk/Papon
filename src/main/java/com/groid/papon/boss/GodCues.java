package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Every sound of scene 4 (BossState.P3_RETURN .. P3_GO, {@link GodScene}) but the lines and his song, by state, on that state's beats, in the bowl's own blocks. For
 *  the game (PaponBossEntity.godScene), the drawn clip and the critic. */
public final class GodCues {
    private GodCues() {}

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        List<Cue> l = of(m, BossState.P3_RETURN);
        // round to the stands; one hand; and there is nothing left of the noise but the bowl's own echo
        add(l, "", 6, "minecraft:block.sand.step", 0, 0.2, -12.8, 1.2F, 0.6F);
        him(l, "quiet.hand", -4, "papon:finale.swoosh", -12.8, 0.7F, 0.7F);
        far(l, "quiet.still", 0, "papon:god.hush", 1.0F, 1.0F);
        him(l, "quiet.still", 14, "minecraft:item.armor.equip_leather", -12.8, 0.6F, 0.8F);
        for (int i = 1; i <= GodScene.STEPS; i++) {
            double z = GodScene.FROM * (1 - i / (double) GodScene.STEPS);
            add(l, "quiet.walk", i * GodScene.STEP, "papon:god.step", 0, 0.2, z, 1.0F, 1.0F - 0.03F * i);
            far(l, "quiet.walk", i * GodScene.STEP, "papon:god.out", 0.9F, 1.0F - 0.045F * i);
        }
        l = of(m, BossState.P3_BLACKOUT);
        far(l, "gold.spot", 0, "papon:god.clunk", 1.0F, 1.0F);
        far(l, "gold.spot", 4, "papon:god.wind", 0.8F, 1.0F);
        for (int i = 0; i < 6; i++) add(l, "gold.weed", 2 + Math.round(i * 11.6F), "papon:god.weed", -8 + i * 2.6, 0.5, 3, 0.9F, 0.85F + 0.06F * (i * 7 % 5));
        him(l, "gold.note1", -9, "minecraft:item.armor.equip_leather", 0, 0.6F, 0.9F);
        for (int i = 1; i <= 3; i++) {
            him(l, "gold.note" + i, 0, "papon:god.note" + i, 0, 1.0F, 1.0F);
            him(l, "gold.note" + i, 1, "papon:god.gold", 0, 0.55F + 0.15F * i, 0.9F + 0.12F * i);
        }
        him(l, "gold.eyes", 0, "papon:god.eyes", 0, 1.0F, 1.0F);
        far(l, "gold.eyes", 20, "papon:god.wind", 0.4F, 0.7F);
        l = of(m, BossState.P3_SERENADE);
        him(l, "serenade.last", 0, "papon:god.burst", 0, 1.0F, 1.0F);
        far(l, "serenade.last", 1, "papon:finale.thud", 1.0F, 0.5F);
        far(l, "serenade.last", 9, "papon:crowd.gasp", 1.0F, 0.9F);
        him(l, "serenade.last", 20, "papon:god.wing", 0, 0.8F, 0.8F);
        l = of(m, BossState.P3_ASCEND);
        far(l, "ascend.crowd", 0, "papon:crowd.roar", 1.0F, 1.0F);
        far(l, "ascend.crowd", 24, "papon:crowd.roar", 0.7F, 0.88F);
        far(l, "ascend.band", 10, "papon:crowd.chant", 0.45F, 1.0F);
        far(l, "ascend.crowd", 14, "papon:finale.thud", 0.7F, 0.7F);
        him(l, "ascend.god", -6, "papon:god.wing", 0, 0.9F, 0.7F);
        him(l, "ascend.god", 50, "papon:god.wing", 0, 1.0F, 0.62F);
        l = of(m, BossState.P3_VERDICT);
        him(l, "verdict.line", 5, "minecraft:item.armor.equip_leather", 0, 0.7F, 0.8F);
        him(l, "verdict.line", 40, "minecraft:item.armor.equip_leather", 0, 0.6F, 1.0F);
        l = of(m, BossState.P3_TOSS);
        him(l, "toss.throw", -14, "papon:god.note1", 0, 0.4F, 1.3F);
        him(l, "toss.throw", 0, "papon:finale.swoosh", 0, 1.0F, 0.9F);
        add(l, "toss.throw", 10, "papon:finale.swoosh", 0, 4, -8, 0.8F, 1.3F);
        add(l, "toss.catch", 0, "minecraft:block.wood.hit", 0, 2, -15, 1.0F, 1.1F);
        add(l, "toss.catch", 1, "papon:god.note2", 0, 2, -15, 0.7F, 1.4F);
        l = of(m, BossState.P3_TO_CAR);
        him(l, "car.whistle", 0, "papon:god.whistle", 0, 1.0F, 1.0F);
        add(l, "car.cough", 0, "papon:caravan.crank", -34, 1, 0, 1.0F, 0.9F);
        add(l, "car.in", 2, "papon:god.sputter", -20, 1, 1, 1.0F, 1.0F);
        add(l, "car.in", 22, "papon:god.creak", -16, 0.8, 3, 0.8F, 0.8F);
        add(l, "car.in", 44, "papon:skyline.backfire", -12, 0.6, 3, 0.7F, 0.6F);
        add(l, "car.stop", -8, "papon:caravan.screech", -5, 0.4, 2, 0.6F, 0.8F);
        add(l, "car.stop", 2, "papon:god.creak", -3.5, 1, 1.5, 0.8F, 1.0F);
        add(l, "car.bumper", 0, "papon:god.creak", -1.5, 0.5, 3, 0.7F, 1.4F);
        add(l, "car.bumper", 5, "papon:god.bumper", -1.2, 0.2, 3, 1.0F, 1.0F);
        him(l, "car.look", 4, "minecraft:item.armor.equip_leather", 0, 0.5F, 0.9F);
        l = of(m, BossState.P3_CRUSH);
        add(l, "crush.upgrade", 11, "papon:god.pat", -2.6, 1.6, 1.2, 0.8F, 1.0F);
        add(l, "crush.upgrade", 27, "papon:god.pat", -2.6, 1.6, 1.2, 0.9F, 0.92F);
        add(l, "crush.lift", 0, "papon:god.lift", -2.4, 2, 0.6, 1.0F, 1.0F);
        far(l, "crush.lifted", 0, "papon:finale.thud", 0.5F, 0.6F);
        for (int i = 1; i <= 5; i++) {
            add(l, "crush.fold" + i, 0, "papon:god.fold", -2.2, 3.6, 0.3, 1.0F, 0.86F + 0.09F * i);
            if (i % 2 == 1) add(l, "crush.fold" + i, 0, "minecraft:block.glass.break", -2.2, 3.6, 0.3, 0.8F, 0.7F + 0.1F * i);
        }
        add(l, "crush.palm", 7, "papon:finale.swoosh", -1.4, 2.2, 1.8, 0.3F, 1.8F);
        add(l, "crush.palm", 16, "papon:god.ball", -1.4, 2, 1.8, 0.8F, 1.0F);
        him(l, "crush.flick", 0, "papon:finale.swoosh", 0, 1.0F, 1.3F);
        far(l, "crush.unfold", -2, "papon:god.unfold", 1.0F, 1.0F);
        add(l, "crush.unfold", 20, "papon:finale.swoosh", 0, 6, -6, 0.9F, 0.4F);
        add(l, "crush.open", 0, "papon:finale.swoosh", 0, 5, -7, 1.0F, 0.5F);
        l = of(m, BossState.P3_SHOWCAR);
        add(l, "", 0, "papon:god.slam", 0, 0.3, -6.4, 1.0F, 1.0F);
        add(l, "", 1, "papon:skyline.rev", 0, 0.8, 0, 0.8F, 1.0F);
        for (int i = 0; i < 3; i++) add(l, "", 4 + i * 25, "papon:skyline.screech", i == 1 ? -5 : 5, 0.3, i == 1 ? 3 : -3, 0.7F, 0.92F + 0.06F * i);
        add(l, "showcar.stop", -6, "papon:skyline.screech", -2.7, 0.3, 3.5, 0.7F, 1.15F);
        add(l, "showcar.stop", 1, "papon:god.creak", -2.7, 0.6, 3.5, 0.35F, 1.6F);
        add(l, "showcar.stop", 3, "papon:god.pat", -2.2, 1.0, 1.6, 0.4F, 1.5F);
        add(l, "showcar.glow", 0, "papon:skyline.glow", -2.7, 0.3, 3.5, 1.0F, 1.0F);
        far(l, "showcar.glow", 6, "papon:crowd.swoon", 0.7F, 0.9F);
        add(l, "showcar.smudge", 8, "papon:god.wipe", -2.2, 1.0, 1.4, 0.9F, 1.0F);
        add(l, "showcar.smudge", 16, "papon:god.wipe", -2.2, 1.0, 1.4, 0.9F, 1.15F);
        add(l, "showcar.smudge", 26, "papon:finale.ting", -2.2, 1.1, 1.4, 0.8F, 1.2F);
        l = of(m, BossState.P3_GO);
        add(l, "", 2, "papon:skyline.pop", -2.7, 0.5, 5.5, 0.4F, 0.8F);
        him(l, "go.turn", 0, "minecraft:item.armor.equip_leather", 0, 0.6F, 0.7F);
        him(l, "go.go", 0, "papon:god.wing", 0, 1.0F, 1.0F);
        him(l, "go.go", 0, "papon:god.fold", 0, 1.0F, 0.7F);
        add(l, "go.go", 3, "papon:god.gust", 0, 2, -14, 1.0F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, double x, double y, double z, float volume, float pitch) {
        if (volume > 0) l.add(new Cue(beat, after, sound, x, y, z, volume, pitch));
    }

    private static void him(List<Cue> l, String beat, int after, String sound, double z, float volume, float pitch) { add(l, beat, after, sound, 0, 2, z, volume, pitch); }

    /** The whole bowl of it. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, 0, 5, 3, volume, pitch); }
}
