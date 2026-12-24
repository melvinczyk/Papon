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
        List<Cue> l = of(m, BossState.P4_FALL);
        // the blow, and a stadium that stops breathing; down, a skid; and nothing but him
        add(l, "", 0, "papon:tale.blow", new Vec3(-3, 2, 6), 1.0F, 1.0F);
        far(l, "", 2, "papon:god.hush", 1.0F, 0.9F);
        add(l, "p4.land", 0, "papon:god.slam", TaleScene.DOWN, 0.9F, 0.8F);
        add(l, "p4.land", 3, "papon:tale.skid", TaleScene.DOWN, 0.9F, 1.0F);
        far(l, "p4.land", 16, "papon:tale.air", 0.7F, 1.0F);
        for (int i = 0; i < 4; i++) him(l, "p4.land", 12 + i * 14, "papon:boss.pant", TaleScene.DOWN, 0.8F, 0.92F - 0.02F * i);
        him(l, "p4.elbow", 2, "minecraft:item.armor.equip_leather", TaleScene.DOWN, 0.8F, 0.6F);
        him(l, "p4.look", 2, "papon:tale.scar", TaleScene.DOWN, 0.9F, 1.0F);
        him(l, "p4.scar", 44, "papon:boss.pant", TaleScene.DOWN, 0.6F, 0.86F);
        far(l, "p4.fall_end", -26, "papon:finale.gasp", 0.6F, 0.9F);
        l = of(m, BossState.P4_RISEUP);
        him(l, "p4.knee", -8, "minecraft:item.armor.equip_leather", TaleScene.DOWN, 0.8F, 0.6F);
        him(l, "p4.knee", 0, "papon:god.step", TaleScene.DOWN, 0.8F, 0.8F);
        him(l, "p4.cough", 0, "papon:tale.cough", TaleScene.DOWN, 1.0F, 1.0F);
        him(l, "p4.howgot", -10, "papon:god.step", TaleScene.DOWN, 0.6F, 0.9F);
        far(l, "p4.howgot", 10, "papon:tale.air", 0.5F, 0.85F);
        him(l, "p4.howgot", 74, "papon:boss.pant", TaleScene.DOWN, 0.5F, 0.86F);
        l = of(m, BossState.P4_IGNIS);
        him(l, "", 6, "minecraft:item.armor.equip_leather", TaleScene.DOWN, 0.8F, 0.7F);
        him(l, "p4.head_out", 0, "papon:finale.swoosh", TaleScene.DOWN, 0.6F, 0.7F);
        him(l, "p4.head_out", 3, "papon:tale.ember", TaleScene.DOWN, 0.8F, 1.0F);
        him(l, "p4.burn", -4, "papon:tale.burn", TaleScene.DOWN, 1.0F, 1.0F);
        far(l, "p4.burn", -4, "papon:tale.smoke", 0.7F, 1.0F);
        him(l, "p4.blade", -12, "papon:tale.fly", TaleScene.DOWN, 0.9F, 1.0F);
        add(l, "p4.blade", 0, "papon:tale.ignis", TaleScene.IGNIS.add(0, 3, 0), 1.0F, 1.0F);
        add(l, "p4.swing", 0, "papon:tale.swing", TaleScene.IGNIS.add(0, 3, 1), 1.0F, 1.0F);
        him(l, "p4.swing", 9, "papon:tale.burst", TaleScene.DOWN, 0.8F, 1.0F);
        him(l, "p4.throw", 0, "papon:finale.swoosh", TaleScene.DOWN, 0.8F, 0.9F);
        add(l, "p4.thud", 0, "papon:tale.helm", TaleScene.LANDS, 1.0F, 1.0F);
        him(l, "p4.askme", -12, "minecraft:item.armor.equip_leather", TaleScene.DOWN, 0.6F, 0.8F);
        far(l, "p4.askme", 60, "papon:tale.air", 0.35F, 0.9F);
        l = of(m, BossState.P4_PROPHECY);
        far(l, "", 0, "papon:tale.air", 0.6F, 1.0F);
        steps(l, BossState.P4_PROPHECY, "p4.go1", "p4.stop1");
        him(l, "p4.throne", 2, "minecraft:item.armor.equip_leather", TaleScene.HEAD, 0.6F, 0.8F);
        far(l, "p4.throne", 26, "papon:tale.throne", 0.8F, 1.0F);
        him(l, "p4.throne", 68, "papon:god.pat", TaleScene.HEAD, 0.25F, 0.7F);
        far(l, "p4.carved", -14, "papon:tale.smoke", 0.8F, 0.9F);
        steps(l, BossState.P4_PROPHECY, "p4.go2", "p4.stop2");
        Vec3 stela = TaleScene.along(TaleScene.STELA[0], TaleScene.STELA[1]), hero = TaleScene.along(TaleScene.HERO[0], TaleScene.HERO[1]);
        for (int i = 0; i < 4; i++) add(l, "p4.carved", -6 + 8 * i, "papon:tale.stone", stela, 0.9F, 0.9F + 0.05F * i);
        add(l, "p4.carved", 34, "papon:tale.glyph", stela, 0.9F, 0.84F);
        add(l, "p4.warrior", 8, "papon:tale.glyph", stela, 0.9F, 1.0F);
        add(l, "p4.warrior", 22, "papon:tale.glyph", stela, 0.9F, 1.26F);
        steps(l, BossState.P4_PROPHECY, "p4.go3", "p4.stop3");
        far(l, "p4.warrior", 26, "papon:tale.smoke", 0.6F, 1.1F);
        add(l, "p4.warrior", 44, "papon:tale.sword", hero, 0.9F, 1.0F);
        far(l, "p4.warrior", 100, "papon:tale.throne", 1.0F, 1.12F);
        Vec3 stop = TaleScene.stand(BossState.P4_PROPHECY, TaleScene.at("coupon_out"));
        him(l, "p4.coupon_out", -2, "minecraft:item.armor.equip_leather", stop, 0.6F, 0.9F);
        him(l, "p4.coupon_out", 12, "papon:tale.paper", stop, 1.0F, 1.0F);
        him(l, "p4.coupon_away", -4, "papon:tale.paper", stop, 0.7F, 0.85F);
        l = of(m, BossState.P4_THRONE);
        far(l, "", 0, "papon:tale.smoke", 0.8F, 0.8F);
        steps(l, BossState.P4_THRONE, "p4.go4", "p4.stop4");
        for (int i = 0; i < 17; i++) hoof(l, 30 + i * 7, i % 3);
        float g = TaleScene.at("gates");
        Vec3 friend = TaleScene.along(TaleScene.FRIEND[0], TaleScene.FRIEND[1]), gate = TaleScene.along(TaleScene.GATE[0], TaleScene.GATE[1]);
        add(l, "p4.moctezuma", 130, "papon:tale.jade", TaleScene.along(20, 5), 1.0F, 1.0F);
        add(l, "p4.moctezuma", 150, "papon:god.step", friend, 0.5F, 1.1F);
        steps(l, BossState.P4_THRONE, "p4.go5", "p4.stop5");
        add(l, "p4.gates", 6, "papon:tale.gate", gate, 1.0F, 1.0F);
        for (int i = 0; i < 13; i++) hoof(l, (int) g + 38 + i * 6, i % 3);
        for (int i = 0; i < TaleScene.WINDOWS.length - 1; i += 3) add(l, "p4.took", Math.round(TaleScene.dark(i)) - TaleScene.at("took"), "papon:tale.out", TaleScene.along(17, 12), 0.55F + 0.01F * i, 1.25F - 0.012F * i);
        add(l, "p4.took", 38, "papon:tale.last", TaleScene.along(17, 10), 1.0F, 1.0F);
        him(l, "p4.mistake", -10, "papon:god.step", TaleScene.stand(BossState.P4_THRONE, TaleScene.at("mistake")), 0.8F, 0.8F);
        far(l, "p4.mistake", 28, "papon:tale.heart", 0.9F, 1.0F);
        far(l, "p4.mistake", 70, "papon:tale.heart", 0.9F, 1.0F);
        far(l, "p4.mistake", 119, "papon:tale.heart", 1.0F, 0.94F);
        far(l, "p4.moon", 0, "papon:tale.dread", 1.0F, 1.0F);
        far(l, "p4.moon", 40, "papon:tale.air", 0.8F, 0.75F);
        far(l, "p4.moon", 70, "papon:tale.smoke", 0.8F, 0.6F);
        far(l, "p4.moon", 98, "papon:tale.heart", 0.9F, 0.8F);
        far(l, "p4.moonlit", 0, "papon:boss.cine_moon", 1.0F, 1.0F);
        far(l, "p4.moonlit", 40, "papon:finale.shimmer", 0.6F, 0.7F);
        him(l, "p4.lunaknows", -14, "minecraft:item.armor.equip_leather", TaleScene.MOON, 0.6F, 0.9F);
        far(l, "p4.lunaknows", 46, "papon:finale.shimmer", 0.5F, 0.9F);
        far(l, "p4.lunaknows", 66, "papon:tale.air", 0.5F, 0.7F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { if (volume > 0) l.add(new Cue(beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 1.7, 0), volume, pitch); }

    /** The whole bowl of it. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, 3), volume, pitch); }

    /** A stroll: a foot down every {@link #PACE} ticks (gen_boss_anims stroll()). */
    public static final int PACE = 13;

    private static void steps(List<Cue> l, BossState s, String go, String stop) {
        int a = VoiceLines.beat(go, 0), n = VoiceLines.beat(stop, 0) - a;
        for (int i = 1; i * PACE <= n; i++) add(l, go, i * PACE, "papon:god.step", TaleScene.stand(s, a + i * PACE), 0.42F, 1.12F + 0.06F * (i % 2));
    }

    private static void hoof(List<Cue> l, int t, int who) {
        double[] r = TaleScene.rider(who, t);
        l.add(new Cue("p4.moctezuma", t - VoiceLines.beat("p4.moctezuma", 0), "papon:tale.hoof", TaleScene.along(r[0], r[1]).x, 0.3, TaleScene.along(r[0], r[1]).z, who == 0 ? 0.8F : 0.55F, 0.86F + 0.09F * who));
    }
}
