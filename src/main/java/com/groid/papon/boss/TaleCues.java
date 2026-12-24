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
        // is left is what the scene turns on; the rest is his voice, and a stadium holding its breath)
        List<Cue> l = of(m, BossState.P4_FALL);
        add(l, "p4.land", 0, "papon:god.slam", TaleScene.DOWN, 1.0F, 0.8F);
        far(l, "p4.land", 16, "papon:tale.air", 0.7F, 1.0F);
        him(l, "p4.rip", 4, "papon:tale.scar", TaleScene.DOWN, 0.7F, 1.0F);
        add(l, "p4.tink", 0, "papon:tale.shades", new Vec3(0, 2.0, -15.0), 1.0F, 1.0F);
        l = of(m, BossState.P4_RISEUP);
        him(l, "p4.cough", 0, "papon:tale.cough", TaleScene.DOWN, 0.9F, 1.0F);
        l = of(m, BossState.P4_IGNIS);
        add(l, "p4.thud", 0, "papon:tale.helm", TaleScene.LANDS, 1.0F, 1.0F);
        l = of(m, BossState.P4_PROPHECY);
        far(l, "p4.carved", -14, "papon:tale.smoke", 0.6F, 0.9F);
        l = of(m, BossState.P4_THRONE);
        far(l, "p4.took", 38, "papon:tale.last", 0.9F, 1.0F);
        far(l, "p4.moon", 0, "papon:tale.dread", 1.0F, 1.0F);
        far(l, "p4.moonlit", 0, "papon:boss.cine_moon", 1.0F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { if (volume > 0) l.add(new Cue(beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 1.7, 0), volume, pitch); }

    /** The whole bowl of it. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, 3), volume, pitch); }
}
