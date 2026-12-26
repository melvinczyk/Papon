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
        // (2026-12-25, the user: "its just not good enough here for such a huge moment") The house screaming, and it stops as the last of them goes; what tears them out and turns them, one sound
        // from the first of them to the last; and in him
        far(l, "", GuardianScene.STANDS - 20, "papon:boss.cine_torn_crowd", 1.0F, 1.0F);
        far(l, "", GuardianScene.STANDS, "papon:boss.cine_torn", 1.0F, 1.0F);
        him(l, "", GuardianScene.STANDS_END + 6, "papon:boss.cine_absorb", up, 0.9F, 0.7F);
        // and nobody left to make a sound: the wind over them
        far(l, "", GuardianScene.STANDS_END + 26, "papon:tale.air", 0.6F, 0.9F);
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
        // its teeth come apart; and its jaw, all the way down
        far(l, "p4.jaw6", 0, "papon:guardian.teeth", 1.0F, 1.0F);
        far(l, "p4.jaw6", 24, "papon:guardian.jaw", 0.75F, 1.0F);
        // and it stands open: the whole sky blows through it
        far(l, "p4.gape", 0, "papon:boss.cine_serpent_sky", 0.8F, 1.0F);
        far(l, "p4.inside", 12, "papon:guardian.growl", 1.0F, 1.0F);
        l = of(m, BossState.P4_SERPENTS);
        // (2026-12-24, the user: "whenever the serpents come out they should rumble ... a feeling of something huge and powerful") The ground; it, over the moon's teeth; what it has to say; and
        // it goes. The other one, all at once. A sound to each, and nothing under his two names
        // (the same day: "make sure to add more sound effects to make their entrance more grand") Drums and voices as it climbs out, and a breath of nothing; what the sky does when a god
        // opens its mouth; what they broke off, landing; the other one drawing breath behind the teeth. boss.cine_serpent_: as loud as they are made, and heard up at the moon, where the camera is with them
        far(l, "p4.rumble", 0, "papon:guardian.rumble", 1.0F, 1.0F);
        far(l, "p4.out1", 0, "papon:boss.cine_serpent_emerge", 0.8F, 1.0F);
        far(l, "p4.out1", 0, "papon:boss.cine_serpent_climb", 0.7F, 1.0F);
        // (it looks at you with its teeth bared: what is in its throat all that while, till it shuts them, for the roar)
        far(l, "p4.out1", 7, "papon:boss.cine_serpent_snarl", 1.0F, 1.0F);
        far(l, "", GuardianScene.roars(0)[0], "papon:boss.cine_serpent_roar1", 1.0F, 1.0F);
        far(l, "", GuardianScene.roars(0)[0] + 1, "papon:boss.cine_serpent_call1", 0.45F, 1.0F);
        far(l, "p4.out1", GuardianScene.HOLD[0] + 2, "papon:boss.cine_serpent_launch", 0.8F, 1.0F);
        far(l, "p4.out1", GuardianScene.HOLD[0] + 6, "papon:boss.cine_serpent_debris", 1.0F, 1.0F);
        far(l, "p4.out2", GuardianScene.HOLD[1] - 22, "papon:boss.cine_serpent_drawn", 0.8F, 1.0F);
        far(l, "p4.out2", GuardianScene.HOLD[1] - 4, "papon:boss.cine_serpent_burst", 1.0F, 1.0F);
        far(l, "", GuardianScene.roars(1)[0] + 1, "papon:boss.cine_serpent_roar2", 1.0F, 1.0F);
        far(l, "", GuardianScene.roars(1)[0] + 3, "papon:boss.cine_serpent_call2", 0.45F, 1.0F);
        far(l, "p4.over", 0, "papon:boss.cine_serpent_over", 0.8F, 1.0F);
        far(l, "", GuardianScene.roars(0)[1], "papon:boss.cine_serpent_roar1", 0.8F, 1.06F);
        far(l, "", GuardianScene.roars(1)[1], "papon:boss.cine_serpent_roar2", 0.8F, 1.06F);
        far(l, "", GuardianScene.roars(0)[1] + 1, "papon:boss.cine_serpent_call1", 0.35F, 1.12F);
        far(l, "p4.meet", 42, "papon:guardian.teeth", 0.8F, 0.8F);
        // their jaws, on nothing, going over the house; and at each other
        for (int at : new int[]{GuardianScene.SNAPS[0][0], GuardianScene.SNAPS[0][1], GuardianScene.SNAPS[0][2]}) far(l, "p4.out1", at, "papon:boss.cine_serpent_snap", 0.8F, 0.94F + 0.05F * (at % 3));
        far(l, "p4.plunge", 6, "papon:boss.cine_serpent_launch", 0.8F, 1.1F);
        // and them: not a breath, until it has said so; and then up on their feet, all of them; as the other goes over; and when the two of them meet
        house(l, "", GuardianScene.roars(0)[0] + 16, "roar", 1.0F, 1.0F);
        house(l, "p4.out2", 40, "roar", 1.0F, 1.06F);
        house(l, "", GuardianScene.roars(0)[1] + 10, "roar", 1.0F, 0.96F);
        l = of(m, BossState.P4_TALKING);
        house(l, "p4.talking", 24, "roar", 1.0F, 1.04F);
        l = of(m, BossState.P4_TOBAND);
        house(l, "p4.nacimos", 20, "chant", 0.8F, 1.0F);
        house(l, "p4.bump", 2, "roar", 0.9F, 1.08F);
        for (int i = 1; i <= 5; i++) add(l, "p4.comes", i * 14, "papon:god.step", GuardianScene.stand(BossState.P4_TOBAND, GuardianScene.at("comes") + i * 14), 0.5F, 1.0F + 0.06F * (i % 2));
        l = of(m, BossState.P4_HONOR);
        // (all either of them has left; and his heel, for himself: two, and he plays)
        add(l, "p4.quiero", 36, "papon:voice.band.sigh", GuardianScene.BAND.add(-4.5, 1.6, -9.8), 0.8F, 1.0F);
        him(l, "p4.solo", -Math.round(2 * GuardianScene.BEAT), "papon:aura.heel", GuardianScene.BAND.add(0, 0, -5), 0.8F, 1.0F);
        him(l, "p4.solo", -Math.round(GuardianScene.BEAT), "papon:aura.heel", GuardianScene.BAND.add(0, 0, -5), 0.8F, 1.0F);
        him(l, "p4.solo", 0, "papon:guardian.solo", GuardianScene.BAND.add(0, 0, -5), 1.0F, 1.0F);
        house(l, "p4.song", 0, "roar", 1.0F, 1.0F);
        far(l, "p4.song", 6, "papon:guardian.house", 1.0F, 1.0F);
        l = of(m, BossState.P4_MUCHACHAS);
        him(l, "p4.clap", 0, "papon:guardian.clap", GuardianScene.FLOOR, 1.0F, 1.0F);
        for (int i = 0; i < 6; i += 2) add(l, "", GuardianScene.rises(i), "papon:guardian.girls", GuardianScene.DANCERS[i].multiply(0, 0, 1).add(0, 1, 0), 0.8F, 1.0F + 0.08F * i);
        add(l, "p4.her", 0, "papon:guardian.girls", GuardianScene.MARK.add(0, 1, 0), 1.0F, 0.9F);
        for (int i = 1; i <= 9; i++) add(l, "p4.rise", i * 12, "papon:god.step", GuardianScene.stand(BossState.P4_MUCHACHAS, GuardianScene.at("rise") + i * 12), 0.5F, 1.0F + 0.05F * (i % 2));
        him(l, "p4.twirl", 2, "papon:guardian.spin", GuardianScene.MARK, 0.9F, 1.0F);
        him(l, "p4.falls", 6, "papon:guardian.girls", GuardianScene.MARK, 0.8F, 0.8F);
        house(l, "p4.rise", 6, "swoon", 1.0F, 1.0F);
        house(l, "p4.her", 10, "roar", 0.9F, 1.05F);
        house(l, "p4.twirl", 40, "swoon", 1.0F, 1.06F);
        house(l, "p4.lead", 70, "roar", 1.0F, 1.0F);
        l = of(m, BossState.P4_GOODTIME);
        him(l, "p4.erupt", 0, "papon:god.burst", GuardianScene.MARK, 0.6F, 0.9F);
        house(l, "p4.erupt", 4, "roar", 1.0F, 1.0F);
        him(l, "p4.glint", 0, "papon:guardian.glint", GuardianScene.MARK, 0.9F, 1.0F);
        return m;
    }

    private static List<Cue> of(Map<BossState, List<Cue>> m, BossState s) { return m.computeIfAbsent(s, k -> new ArrayList<>()); }

    private static void add(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { l.add(new Cue(beat, after, sound, at.x, at.y + 0.3, at.z, volume, pitch)); }

    private static void him(List<Cue> l, String beat, int after, String sound, Vec3 at, float volume, float pitch) { add(l, beat, after, sound, at.add(0, 1.9, 0), volume, pitch); }

    /** Them, all of them at once ({@code aura.roar}, {@code swoon}, {@code chant}: scene 3's). */
    private static void house(List<Cue> l, String beat, int after, String what, float volume, float pitch) { far(l, beat, after, "papon:aura." + what, volume, pitch); }

    /** The whole bowl of it: from over him, wherever he is. */
    private static void far(List<Cue> l, String beat, int after, String sound, float volume, float pitch) { add(l, beat, after, sound, new Vec3(0, 5, 3), volume, pitch); }
}
