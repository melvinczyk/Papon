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
        // (2026-12-24, the user of scene 5: "way too many unnecessary sfx which diminishes the value of the scene") What happens is heard, once: nothing under a line that is not the
        // thing the line is about, no swoosh for an arm, no heartbeat but the one in the dark.
        List<Cue> l = of(m, BossState.P4_BRETHREN);
        him(l, "", 6, "papon:god.step", here, 0.5F, 0.9F);
        him(l, "", 18, "papon:god.step", here, 0.5F, 0.96F);
        far(l, "p4.turn", 0, "papon:boss.cine_moon", 1.0F, 0.8F);
        l = of(m, BossState.P4_SOULS);
        // he means it: they take a breath, all of them
        far(l, "", 6, "papon:guardian.breath", 0.35F, 0.95F);
        // theirs, out of every row; and in
        far(l, "", GuardianScene.STANDS, "papon:boss.cine_souls", 0.5F, 1.0F);
        for (int i = 0; i < 24; i += 4) {
            double a = i * 2.4;
            add(l, "", GuardianScene.STANDS + 6 + i * 4, "papon:boss.cine_soul", new Vec3(Math.cos(a) * 31, 6 + i % 5, Math.sin(a) * 23), 0.4F, 0.8F + 0.05F * (i * 7 % 11));
        }
        him(l, "", GuardianScene.STANDS + 60, "papon:boss.cine_absorb", up, 0.7F, 0.85F);
        // his band's, higher and higher (every other one of the wave of them: they go five ticks apart)
        int[] order = {1, 4, 5, 6, 9, 2, 7, 10, 12};
        for (int i = 0; i < order.length; i++) add(l, "", GuardianScene.soulAt(order[i]), "papon:boss.cine_soul", stage.add((i % 5 - 2) * 2, 0, 0), 0.6F, 0.88F + 0.055F * i);
        // and what they let out: afraid, under their breath, and as it goes
        for (GuardianScene.Cry c : GuardianScene.CRIES) add(l, "p4.band", c.at(), "papon:voice.band." + c.line(), stage.add(0, 0, 0.6), c.volume(), c.pitch());
        // and there is one left: the wind, and the two of them
        far(l, "p4.singer", 12, "papon:tale.air", 0.7F, 0.8F);
        add(l, "p4.last", 0, "papon:guardian.leave", singer, 1.0F, 1.0F);
        him(l, "p4.last", 20, "papon:boss.cine_absorb", GuardianScene.FACE, 0.9F, 0.7F);
        far(l, "p4.zoom", 0, "papon:guardian.dark", 1.0F, 1.0F);
        l = of(m, BossState.P4_HALFBAKED);
        // his heart, and there is nothing else (the user: "we hear his HEARTBEAT")
        int[] heart = GuardianScene.heart();
        for (int i = 0; i < heart.length; i++) {
            // (the last three of it, after he has shut his eyes: further apart, and less and less in them)
            int left = heart.length - 1 - i;
            far(l, "", heart[i], "papon:guardian.heart", left > 2 ? 1.0F : 0.64F + 0.13F * left, left > 2 ? 1.0F : 0.84F + 0.05F * left);
        }
        far(l, "p4.streaks", 0, "papon:guardian.gather", 1.0F, 1.0F);
        him(l, "p4.eyes", 0, "papon:guardian.eyes", here, 1.0F, 1.0F);
        // fire (the user: "make it like flames and crackling like fire"): the flowers catching, one after another, and burning on under him; and up, as his eyes open
        him(l, "p4.petals", 0, "papon:boss.cine_petals", here, 1.0F, 1.0F);
        him(l, "p4.eyes2", 0, "papon:boss.cine_flare", here, 1.0F, 1.0F);
        // the second of nothing is his; and then all of it
        far(l, "p4.flash", 0, "papon:guardian.lights", 1.0F, 1.0F);
        far(l, "p4.flash", 1, "papon:boss.cine_awaken", 1.0F, 1.0F);
        far(l, "p4.flash", 14, "papon:guardian.house", 1.0F, 1.0F);
        far(l, "p4.crowd", 4, "papon:guardian.house", 1.0F, 0.95F);
        far(l, "p4.rises", 34, "papon:guardian.house", 1.0F, 1.0F);
        for (int i = 0; i < GuardianScene.ROCKETS.length; i += 3) add(l, "p4.flash", (int) GuardianScene.ROCKETS[i][0], "minecraft:entity.firework_rocket.large_blast", new Vec3(GuardianScene.ROCKETS[i][1] * 0.4, 9, GuardianScene.ROCKETS[i][3] * 0.4), 1.0F, 0.7F + 0.03F * (i % 9));
        him(l, "p4.wings", 4, "papon:god.wing", here, 1.0F, 0.9F);
        him(l, "p4.rises", 26, "papon:god.step", here, 0.7F, 0.8F);
        l = of(m, BossState.P4_BOW);
        him(l, "", GuardianScene.BOW_FORM, "papon:guardian.bow", here, 1.0F, 1.0F);
        him(l, "", 31, "papon:guardian.draw", here, 1.0F, 1.0F);
        him(l, "", GuardianScene.BOW_LOOSE, "papon:guardian.loose", here, 1.0F, 1.0F);
        far(l, "", GuardianScene.BOW_HIT, "papon:guardian.struck", 1.0F, 1.0F);
        far(l, "", GuardianScene.BOW_SMOKE, "papon:guardian.tear", 1.0F, 1.0F);
        l = of(m, BossState.P4_SERPENTS);
        far(l, "", GuardianScene.ROARS[0][0], "papon:guardian.roar1", 1.0F, 1.0F);
        far(l, "", 60, "papon:guardian.over", 1.0F, 1.0F);
        far(l, "", GuardianScene.ROARS[1][0], "papon:guardian.roar2", 0.9F, 0.9F);
        l = of(m, BossState.P4_TOBAND);
        for (int i = 1; i <= 6; i++) add(l, "", i * 13, "papon:god.step", GuardianScene.stand(BossState.P4_TOBAND, i * 13), 0.5F, 1.0F + 0.06F * (i % 2));
        l = of(m, BossState.P4_MUCHACHAS);
        Vec3 floor = GuardianScene.FLOOR, with = GuardianScene.WITH;
        him(l, "p4.clap", 0, "papon:guardian.clap", floor, 1.0F, 1.0F);
        add(l, "p4.rise", 0, "papon:guardian.girls", GuardianScene.GIRLS[GuardianScene.HER].add(0, 1, 0), 1.0F, 1.0F);
        for (int i = 1; i <= 3; i++) add(l, "p4.rise", 4 + i * 12, "papon:god.step", GuardianScene.stand(BossState.P4_MUCHACHAS, GuardianScene.at("rise") + 4 + i * 12), 0.5F, 1.04F);
        him(l, "p4.twirl", 2, "papon:guardian.spin", with, 0.9F, 1.0F);
        l = of(m, BossState.P4_GOODTIME);
        him(l, "p4.erupt", 0, "papon:god.burst", with, 0.6F, 0.9F);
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
