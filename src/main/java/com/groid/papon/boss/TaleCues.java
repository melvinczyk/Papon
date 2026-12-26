package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Every sound of scene 5 (BossState.P4_FALL .. P4_THRONE, {@link TaleScene}) but the lines, by state, on that state's beats, in the bowl's own blocks. For the game
 *  (PaponBossEntity.taleScene), the drawn clip and the critic. Made by tools/gen_tale_sounds.py unless they were there. */
public final class TaleCues {
    private TaleCues() {}

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        // (2026-12-24, the user: "you also add way too many unnecessary sfx which diminishes the value of the scene": it was a hundred and eighty, every step and hoof. What
        // is left is what the scene turns on; the rest is his voice, and a stadium holding its breath.) (The same day, the user of ten of them: "you didnt include some sound effects, like
        // when he gets off of the stage and hits the ground, or when the moon appears": what is seen to touch something is heard, his feet quietly; still nothing under his words that
        // is not on the screen.)
        List<Cue> l = of(m, BossState.P4_FALL);
        add(l, "p4.land", 0, "papon:god.slam", TaleScene.DOWN, 1.0F, 0.8F);
        add(l, "p4.land", 3, "papon:tale.skid", TaleScene.DOWN, 0.7F, 0.8F);
        far(l, "p4.land", 16, "papon:tale.air", 0.7F, 1.0F);
        him(l, "p4.rip", 4, "papon:tale.scar", TaleScene.DOWN, 0.7F, 1.0F);
        add(l, "p4.tink", 0, "papon:tale.shades", new Vec3(0, 2.0, -15.0), 1.0F, 1.0F);
        l = of(m, BossState.P4_RISEUP);
        add(l, "p4.knee", 0, "papon:god.step", TaleScene.DOWN, 0.6F, 0.85F);
        him(l, "p4.cough", 0, "papon:tale.cough", TaleScene.DOWN, 0.9F, 1.0F);
        add(l, "p4.rise", 6, "papon:god.step", TaleScene.DOWN, 0.7F, 0.8F);
        l = of(m, BossState.P4_IGNIS);
        him(l, "p4.catch", 0, "papon:god.pat", TaleScene.DOWN, 0.8F, 0.9F);
        add(l, "p4.thud", 0, "papon:tale.helm", TaleScene.LANDS, 1.0F, 1.0F);
        l = of(m, BossState.P4_PROPHECY);
        walk(l, BossState.P4_PROPHECY, "go1", "stop1");
        add(l, "p4.hop", 0, "papon:god.step", TaleScene.EDGE, 0.8F, 1.1F);
        add(l, "p4.sat", 0, "papon:end.sit", TaleScene.SEAT, 1.0F, 0.9F);
        him(l, "p4.coupon_out", 4, "minecraft:item.book.page_turn", TaleScene.SEAT, 0.8F, 0.9F);
        l = of(m, BossState.P4_THRONE);
        // down off the edge, and the ground takes it
        add(l, "p4.up", 0, "papon:god.step", TaleScene.SEAT, 0.6F, 1.1F);
        add(l, "p4.landed", 0, "papon:god.slam", TaleScene.FEET, 0.85F, 1.0F);
        walk(l, BossState.P4_THRONE, "go2", "stop2");
        far(l, "p4.moon", 0, "papon:tale.dread", 1.0F, 1.0F);
        far(l, "p4.moonlit", -30, "papon:boss.cine_moonlit", 1.0F, 1.0F);                 // (it strikes thirty ticks in: the breath before it is the sky's)
        him(l, "p4.moonlit", 6, "papon:god.wing", TaleScene.MOON, 0.9F, 0.9F);
        return m;
    }

    /** His feet, one every {@link #PACE} ticks (gen_boss_anims.stroll puts them down as often), under everything. */
    private static void walk(List<Cue> l, BossState s, String from, String to) {
        for (int t = PACE, i = 0; t <= TaleScene.at(to) - TaleScene.at(from); t += PACE, i++) add(l, "p4." + from, t, "papon:god.step", TaleScene.stand(s, TaleScene.at(from) + t), 0.5F, 0.9F + 0.06F * (i % 2));
    }

    private static final int PACE = 13;

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { if (volume > 0) l.add(new Cue(beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 1.7, 0), volume, pitch); }

    /** The whole bowl of it. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, 3), volume, pitch); }
}
