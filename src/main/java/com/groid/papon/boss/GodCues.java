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
        far(l, "gold.push", 0, "papon:god.wind", 0.7F, 0.8F);
        him(l, "gold.hand", -8, "minecraft:item.armor.equip_leather", 0, 0.6F, 0.9F);
        far(l, "gold.hand", 6, "papon:god.hush", 0.4F, 1.3F);
        // his song: what each strum of it lights, on him and on the sand
        l = of(m, BossState.P3_SERENADE);
        him(l, "serenade.hit1", 0, "papon:god.ember", 0, 1.0F, 1.0F);
        for (int i = 1; i <= GodScene.HITS; i++) {
            add(l, "serenade.hit" + i, 0, "papon:god.ring", 0, 0.2, 0, 0.55F + 0.05F * i, 0.94F + 0.02F * i);
            him(l, "serenade.hit" + i, 2, "papon:god.gold", 0, 0.4F + 0.05F * i, 0.9F + 0.05F * i);
        }
        far(l, "serenade.sing", 0, "papon:aura.swoon", 0.9F, 1.0F);
        far(l, "serenade.hit7", 2, "papon:aura.swoon", 0.8F, 1.1F);
        far(l, "serenade.pick", 0, "papon:god.charge", 1.0F, 1.0F);
        far(l, "serenade.pick", 6, "papon:aura.gasp", 0.8F, 0.9F);
        // the downbeat
        him(l, "serenade.last", 0, "papon:god.burst", 0, 1.0F, 1.0F);
        him(l, "serenade.last", 1, "papon:god.wing", 0, 1.0F, 0.6F);
        far(l, "serenade.last", 2, "papon:aura.roar", 1.0F, 1.0F);
        far(l, "serenade.last", 2, "papon:aura.cannon", 1.0F, 0.9F);
        for (int i = 0; i < 4; i++) add(l, "serenade.last", 2 + 4 * i, "papon:god.column", (i % 2 == 0 ? 1 : -1) * (8 + 5 * i), 3, -14 + 9 * i, 0.9F, 0.92F + 0.05F * i);
        for (int i = 0; i < 4; i++) add(l, "serenade.last", 3 + 3 * i, "papon:god.boom", (i % 2 == 0 ? -1 : 1) * 26, 18, -12 + 8 * i, 0.9F, 0.85F + 0.07F * i);
        // and on every beat of it from there: fire, something on the walls, a rocket
        int end = GodScene.at("serenade.end"), fist = GodScene.at("ascend.fist"), last = GodScene.at("serenade.last");
        for (int n = 1; n < 40; n++) {
            int t = last + Math.round(n * 11.6F);
            if (t >= end + fist - 5) break;
            List<Cue> on = of(m, t < end ? BossState.P3_SERENADE : BossState.P3_ASCEND);
            int k = t < end ? t : t - end, side = n % 2 == 0 ? 1 : -1;
            add(on, "", k, "papon:god.column", side * 17, 3, n * 7 % 24 - 12, n % 4 == 0 ? 0.9F : 0.6F, 0.95F + 0.04F * (n * 3 % 5));
            if (n % 2 == 1) add(on, "", k, "papon:god.boom", -side * 28, 20, n * 5 % 22 - 11, 0.7F, 0.9F + 0.05F * (n % 4));
            add(on, "", k + 1, n % 3 == 0 ? "papon:aura.burst" : "papon:aura.burst_small", side * 24, 30, n * 11 % 26 - 13, 0.8F, 0.9F + 0.06F * (n % 4));
        }
        l = of(m, BossState.P3_ASCEND);
        far(l, "ascend.crowd", 0, "papon:crowd.roar", 1.0F, 1.0F);
        far(l, "ascend.horns", 0, "papon:aura.cannon", 1.0F, 1.0F);
        far(l, "ascend.horns", 0, "papon:god.boom", 1.0F, 0.75F);
        far(l, "ascend.horns", 1, "papon:aura.roar", 1.0F, 1.0F);
        him(l, "ascend.round", -12, "papon:god.dragons", 0, 1.0F, 1.0F);
        far(l, "ascend.round", 0, "papon:aura.cannon", 0.9F, 1.1F);
        far(l, "ascend.round", 4, "papon:aura.roar", 0.9F, 0.94F);
        for (int i = 0; i < 6; i++) him(l, "ascend.crowd", 8 + i * 16, "papon:god.wing", 0, 0.6F, 0.8F + 0.04F * (i % 3));
        // he shuts his hand
        him(l, "ascend.fist", 0, "papon:god.quench", 0, 1.0F, 1.0F);
        far(l, "ascend.fist", 2, "papon:god.hush", 0.9F, 1.0F);
        him(l, "ascend.down", 0, "papon:finale.thud", 0, 1.0F, 0.6F);
        him(l, "ascend.god", 32, "papon:god.wing", 0, 0.7F, 0.7F);
        // his name
        him(l, "ascend.word", 0, "papon:god.burst", 0, 1.0F, 0.94F);
        him(l, "ascend.word", 0, "papon:god.wing", 0, 1.0F, 0.62F);
        far(l, "ascend.word", 1, "papon:aura.roar", 1.0F, 1.0F);
        far(l, "ascend.word", 1, "papon:aura.cannon", 1.0F, 1.0F);
        far(l, "ascend.word", 16, "papon:aura.cannon", 0.9F, 1.1F);
        far(l, "ascend.word", 20, "papon:crowd.roar", 0.9F, 0.94F);
        for (int i = 0; i < 9; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            add(l, "ascend.word", 2 + i * 5, i % 3 == 0 ? "papon:god.boom" : "papon:aura.burst", side * 25, 26, i * 13 % 26 - 13, 0.85F, 0.86F + 0.05F * (i % 5));
            if (i % 2 == 0) add(l, "ascend.word", 1 + i * 5, "papon:god.column", -side * 16, 3, i * 9 % 24 - 12, 0.8F, 0.95F + 0.03F * i);
        }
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
        // purple, between his fingers; and up
        him(l, "crush.fist", 0, "papon:god.purple", 0.8, 1.0F, 1.0F);
        far(l, "crush.fist", 8, "papon:aura.gasp", 0.7F, 0.9F);
        him(l, "crush.flick", 0, "papon:finale.swoosh", 0, 1.0F, 1.3F);
        him(l, "crush.flick", 1, "papon:god.lift", 0, 0.9F, 1.4F);
        for (int i = 1; i <= 4; i++) {
            add(l, "crush.bolt" + i, 0, "papon:god.bolt", i % 2 == 0 ? 5 : -5, 14, -6, 0.86F + 0.03F * i, 0.88F + 0.05F * i);
            add(l, "crush.bolt" + i, 2, "papon:god.fold", 0, 12, -5.5, 0.9F, 0.7F + 0.08F * i);
        }
        add(l, "crush.open", 0, "papon:god.opened", 0, 10, -5.5, 1.0F, 1.0F);
        far(l, "crush.open", 3, "papon:aura.roar", 0.9F, 1.0F);
        add(l, "crush.lamps", 0, "papon:god.clunk", 0, 11, -5, 1.0F, 1.5F);
        add(l, "crush.lamps", 1, "papon:skyline.rev", 0, 11, -5, 1.0F, 1.0F);
        add(l, "crush.lamps", 18, "papon:skyline.backfire", 0, 11, -7, 0.9F, 0.9F);
        add(l, "crush.drop", 0, "papon:god.fall", 0, 8, -6, 1.0F, 1.0F);
        l = of(m, BossState.P3_SHOWCAR);
        add(l, "", 0, "papon:god.slam", 0, 0.3, -6.4, 1.0F, 1.0F);
        add(l, "", 1, "papon:god.boom", 0, 1, -8, 1.0F, 0.8F);
        far(l, "", 2, "papon:aura.roar", 1.0F, 1.0F);
        for (int i = 0; i < 4; i++) add(l, "", 3 + i * 3, "papon:god.column", (i % 2 == 0 ? 1 : -1) * (6 + 5 * i), 3, -14 + 6 * i, 0.7F, 0.9F + 0.05F * i);
        // its own whole song, from its tyres to its mark (tools/gen_god_sounds.drift)
        add(l, "showcar.burn", 0, "papon:god.drift", 0, 1, 1, 1.0F, 1.0F);
        far(l, "showcar.launch", 6, "papon:crowd.roar", 0.9F, 1.0F);
        add(l, "showcar.launch", 14, "papon:finale.swoosh", -8, 1, 3, 0.9F, 0.7F);
        far(l, "showcar.launch", 28, "papon:crowd.chant", 0.6F, 1.0F);
        add(l, "showcar.launch", 50, "papon:skyline.backfire", 8, 0.5, 6, 0.8F, 0.9F);
        add(l, "showcar.launch", 68, "papon:finale.swoosh", 8, 1, 3, 0.9F, 0.75F);
        far(l, "showcar.launch", 48, "papon:aura.roar", 0.9F, 1.05F);
        add(l, "showcar.spin", 2, "papon:finale.swoosh", -4, 1, 4, 0.9F, 0.6F);
        far(l, "showcar.spin", 4, "papon:crowd.roar", 0.9F, 1.05F);
        far(l, "showcar.stop", 0, "papon:aura.roar", 1.0F, 1.0F);
        for (int i = 0; i < 5; i++) add(l, "showcar.stop", -3 + i * 4, i % 2 == 0 ? "papon:aura.burst" : "papon:aura.burst_small", (i % 2 == 0 ? 1 : -1) * 22, 28, i * 9 % 20 - 10, 0.7F, 0.9F + 0.05F * i);
        add(l, "showcar.stop", 16, "papon:god.creak", -2.7, 0.6, 3.5, 0.35F, 1.6F);
        // the purple, out to the walls; and everything they have, in purple
        add(l, "showcar.glow", 0, "papon:skyline.glow", -2.7, 0.3, 3.5, 1.0F, 1.0F);
        far(l, "showcar.glow", 0, "papon:god.wave", 1.0F, 1.0F);
        far(l, "showcar.glow", 3, "papon:aura.roar", 1.0F, 1.0F);
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            add(l, "showcar.glow", 2 + i * 5, i % 3 == 0 ? "papon:aura.burst" : "papon:aura.burst_small", side * 24, 28, i * 11 % 26 - 13, 0.75F, 0.88F + 0.05F * (i % 5));
            if (i % 2 == 0) add(l, "showcar.glow", 1 + i * 4, "papon:god.column", -side * 15, 3, i * 7 % 22 - 11, 0.7F, 0.9F + 0.03F * i);
        }
        add(l, "showcar.smudge", 8, "papon:god.wipe", -2.2, 1.0, 1.4, 0.9F, 1.0F);
        add(l, "showcar.smudge", 16, "papon:god.wipe", -2.2, 1.0, 1.4, 0.9F, 1.15F);
        add(l, "showcar.smudge", 26, "papon:finale.ting", -2.2, 1.1, 1.4, 0.8F, 1.2F);
        l = of(m, BossState.P3_GO);
        add(l, "", 2, "papon:skyline.pop", -2.7, 0.5, 5.5, 0.4F, 0.8F);
        him(l, "go.turn", 0, "minecraft:item.armor.equip_leather", 0, 0.6F, 0.7F);
        him(l, "go.go", 0, "papon:god.wing", 0, 1.0F, 1.0F);
        him(l, "go.go", 0, "papon:god.boom", 0, 1.0F, 0.8F);
        far(l, "go.go", 2, "papon:aura.roar", 1.0F, 1.0F);
        far(l, "go.go", 1, "papon:aura.cannon", 0.8F, 1.0F);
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
