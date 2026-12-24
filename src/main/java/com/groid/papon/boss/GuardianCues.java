package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Every sound of scene 6 (BossState.P4_BRETHREN .. P4_GOODTIME, {@link GuardianScene}) but the lines and the song, by state, on that state's beats, in the bowl's own
 *  blocks. For the game (PaponBossEntity.guardianScene), the drawn clip and the critic. Made by tools/gen_guardian_sounds.py unless they were there. */
public final class GuardianCues {
    private GuardianCues() {}

    public static final Map<BossState, List<Cue>> CUES = cues();

    private static Map<BossState, List<Cue>> cues() {
        Map<BossState, List<Cue>> m = new EnumMap<>(BossState.class);
        Vec3 here = GuardianScene.MARK, up = here.add(0, GuardianScene.LIFT, 0), stage = new Vec3(0, 2.4, -17), singer = new Vec3(0, 2.2, -15.4);
        List<Cue> l = of(m, BossState.P4_BRETHREN);
        // round to his own; the moon
        him(l, "", 6, "papon:god.step", here, 0.7F, 0.9F);
        him(l, "", 18, "papon:god.step", here, 0.7F, 0.96F);
        him(l, "p4.brethren", -2, "papon:finale.swoosh", here, 0.5F, 0.6F);
        far(l, "p4.brethren", 40, "papon:tale.air", 0.5F, 0.8F);
        far(l, "p4.brethren", 66, "papon:tale.heart", 0.8F, 0.9F);
        him(l, "p4.grant", -2, "papon:finale.swoosh", here, 0.6F, 0.55F);
        far(l, "p4.grant", 18, "papon:boss.cine_swell", 0.7F, 1.0F);
        far(l, "p4.turn", 0, "papon:boss.cine_moon", 1.0F, 0.8F);
        far(l, "p4.turn", 2, "papon:guardian.struck", 0.8F, 0.8F);
        far(l, "p4.turn", 10, "papon:finale.gasp", 0.7F, 0.9F);
        far(l, "p4.turn", 40, "papon:tale.heart", 0.9F, 0.8F);
        l = of(m, BossState.P4_SOULS);
        // theirs, out of every row; and in
        far(l, "", GuardianScene.STANDS, "papon:boss.cine_souls", 1.0F, 1.0F);
        for (int i = 0; i < 24; i++) {
            double a = i * 2.4;
            int t = GuardianScene.STANDS + i * 4;
            add(l, "", t, "papon:boss.cine_soul", new Vec3(Math.cos(a) * 31, 6 + i % 5, Math.sin(a) * 23), 0.8F, 0.8F + 0.05F * (i * 7 % 11));
            if (i % 2 == 0) him(l, "", t + 18, "papon:boss.cine_absorb", up, 0.7F, 0.75F + 0.02F * i);
        }
        // his band's: one after the other along the stage
        for (int i = 1; i <= 12; i++) {
            int t = GuardianScene.soulAt(i);
            add(l, "", t, "papon:boss.cine_soul", stage.add((i % 5 - 2) * 2, 0, 0), 0.9F, 1.1F + 0.03F * i);
            if (i % 2 == 1) add(l, "", t + 8, "minecraft:entity.skeleton.ambient", stage.add((i % 5 - 2) * 2, 0, 0), 0.6F, 0.8F);
            if (i % 2 == 0) him(l, "", t + 16, "papon:boss.cine_absorb", up, 0.8F, 1.0F + 0.04F * i);
        }
        // and there is one left, and he knows it
        far(l, "p4.singer", -8, "papon:god.hush", 0.6F, 0.8F);
        add(l, "p4.nod1", -6, "papon:guardian.nod", singer, 0.9F, 1.0F);
        far(l, "p4.nod1", 10, "papon:tale.heart", 0.8F, 0.9F);
        him(l, "p4.nod2", 0, "minecraft:item.armor.equip_leather", up, 0.8F, 0.6F);
        far(l, "p4.nod2", 12, "papon:tale.heart", 0.8F, 0.85F);
        add(l, "p4.last", 0, "papon:guardian.leave", singer, 1.0F, 1.0F);
        him(l, "p4.last", 22, "papon:guardian.struck", up, 0.5F, 1.4F);
        him(l, "p4.feel", 44, "papon:god.burst", up, 0.35F, 0.6F);
        far(l, "p4.feel", 60, "papon:boss.cine_swell", 0.9F, 0.9F);
        far(l, "p4.dark", -2, "papon:guardian.dark", 1.0F, 1.0F);
        l = of(m, BossState.P4_HALFBAKED);
        // nothing; a heart
        for (int t : new int[]{4, 26, 48}) far(l, "", t, "papon:tale.heart", 1.0F, 0.9F);
        String[] crack = {"crack1", "crack2", "crack1", "crack2", "crack3"};
        for (int i = 0; i < 5; i++) him(l, "p4.crack" + (i + 1), 0, "papon:guardian." + crack[i], up, 0.8F + 0.05F * i, 1.12F - 0.07F * i);
        him(l, "p4.crack5", 8, "papon:tale.ember", up, 0.8F, 0.8F);
        him(l, "p4.blow", 0, "papon:guardian.blow", up, 1.0F, 1.0F);
        far(l, "p4.blow", 18, "papon:guardian.dark", 0.5F, 0.7F);
        far(l, "p4.blow", 32, "papon:tale.heart", 1.0F, 0.8F);
        him(l, "p4.eyes", 0, "papon:guardian.eyes", up, 1.0F, 1.0F);
        // the second of nothing is his; and then all of it
        far(l, "p4.flash", 0, "papon:guardian.lights", 1.0F, 1.0F);
        far(l, "p4.flash", 1, "papon:boss.cine_awaken", 0.9F, 1.0F);
        far(l, "p4.flash", 6, "papon:guardian.petals", 0.9F, 1.0F);
        far(l, "p4.down", 0, "papon:finale.swoosh", 0.7F, 0.6F);
        him(l, "p4.down", 33, "papon:god.slam", here, 0.8F, 0.9F);
        far(l, "p4.hyped", 4, "papon:guardian.petals", 0.6F, 1.1F);
        l = of(m, BossState.P4_BOW);
        him(l, "", 4, "papon:god.step", here, 0.7F, 0.9F);
        him(l, "", GuardianScene.BOW_FORM, "papon:guardian.bow", here, 1.0F, 1.0F);
        him(l, "", 31, "papon:guardian.draw", here, 1.0F, 1.0F);
        him(l, "", GuardianScene.BOW_LOOSE, "papon:guardian.loose", here, 1.0F, 1.0F);
        far(l, "", GuardianScene.BOW_HIT, "papon:guardian.struck", 1.0F, 1.0F);
        far(l, "", GuardianScene.BOW_SMOKE, "papon:guardian.tear", 1.0F, 1.0F);
        him(l, "p4.bowline", 8, "papon:finale.swoosh", here, 0.6F, 0.6F);
        him(l, "p4.bowline", 72, "papon:finale.swoosh", here, 0.7F, 0.5F);
        far(l, "p4.bowline", 84, "papon:guardian.tear", 0.5F, 0.7F);
        l = of(m, BossState.P4_SERPENTS);
        far(l, "", 6, "papon:guardian.roar1", 1.0F, 1.0F);
        far(l, "", 34, "papon:guardian.roar2", 0.9F, 1.0F);
        far(l, "", 60, "papon:guardian.over", 1.0F, 1.0F);
        far(l, "", 100, "papon:guardian.roar1", 0.8F, 0.92F);
        far(l, "", 118, "papon:finale.gasp", 0.8F, 1.0F);
        far(l, "", 150, "papon:guardian.over", 0.6F, 0.7F);
        far(l, "", 172, "papon:guardian.roar2", 0.9F, 0.9F);
        l = of(m, BossState.P4_TALKING);
        him(l, "p4.talking", 2, "papon:finale.swoosh", here, 0.7F, 0.9F);
        far(l, "p4.talking", 22, "papon:guardian.over", 0.4F, 0.9F);
        l = of(m, BossState.P4_TOBAND);
        for (int i = 1; i <= 8; i++) add(l, "", i * 12, "papon:god.step", GuardianScene.stand(BossState.P4_TOBAND, i * 12), 0.5F, 1.0F + 0.06F * (i % 2));
        l = of(m, BossState.P4_HONOR);
        Vec3 band = GuardianScene.BAND;
        him(l, "p4.honor", -8, "minecraft:item.armor.equip_leather", band, 0.6F, 0.7F);
        him(l, "p4.honor", 64, "minecraft:item.armor.equip_leather", band, 0.5F, 0.85F);
        add(l, "p4.farewell_a", -5, "papon:guardian.nod", band.add(-6, 1.4, -5), 0.6F, 0.95F);
        add(l, "p4.farewell_b", -4, "papon:guardian.nod", band.add(0, 1.4, -2.7), 0.6F, 1.05F);
        add(l, "p4.farewell_c", -4, "papon:guardian.nod", band.add(-5, 2.4, -7), 0.6F, 0.9F);
        add(l, "p4.nod", -4, "papon:guardian.nod", band.add(0, 1.4, -2.7), 0.6F, 1.0F);
        him(l, "p4.song", -14, "minecraft:item.armor.equip_leather", band, 0.6F, 0.6F);
        l = of(m, BossState.P4_MUCHACHAS);
        Vec3 floor = GuardianScene.FLOOR, with = GuardianScene.WITH;
        him(l, "", 4, "papon:god.step", floor, 0.6F, 1.0F);
        him(l, "p4.clap", 0, "papon:guardian.clap", floor, 1.0F, 1.0F);
        add(l, "p4.rise", 0, "papon:guardian.girls", GuardianScene.GIRLS[GuardianScene.HER].add(0, 1, 0), 1.0F, 1.0F);
        for (int i = 1; i <= 3; i++) add(l, "p4.rise", 4 + i * 12, "papon:god.step", GuardianScene.stand(BossState.P4_MUCHACHAS, GuardianScene.at("rise") + 4 + i * 12), 0.5F, 1.04F);
        him(l, "p4.twirl", 2, "papon:guardian.spin", with, 0.9F, 1.0F);
        him(l, "p4.dip", -4, "papon:finale.swoosh", with, 0.7F, 0.7F);
        l = of(m, BossState.P4_GOODTIME);
        him(l, "", 4, "papon:god.step", with, 0.6F, 1.0F);
        him(l, "p4.erupt", 0, "papon:god.burst", with, 0.6F, 0.9F);
        him(l, "p4.erupt", 6, "papon:guardian.petals", with, 0.7F, 1.0F);
        him(l, "p4.freeze", -4, "papon:guardian.stop", with, 1.0F, 1.0F);
        him(l, "p4.glint", 0, "papon:guardian.glint", with, 0.9F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { l.add(new Cue(beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 1.9, 0), volume, pitch); }

    /** The whole bowl of it: from over him, wherever he is. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, 3), volume, pitch); }
}
