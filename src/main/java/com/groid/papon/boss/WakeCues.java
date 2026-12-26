package com.groid.papon.boss;

import com.groid.papon.boss.TruckCues.Cue;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Every sound of the arrival but the lines and the stands' own bed ({@link WakeScene#noise}), as {@link TruckCues}: on the beats call.* of the scene's clock, in the
 *  bowl's own blocks. He makes no sound walking (the user). */
public final class WakeCues {
    private WakeCues() {}

    private static final double[][] NOSES = {{0, -15.4}, {-5, -16.4}, {3.4, -17.2}, {-1.2, -20}, {6.8, -17.7}};

    public static final List<Cue> CUES = cues();

    private static List<Cue> cues() {
        List<Cue> l = new java.util.ArrayList<>();
        // down out of the sky
        him(l, "", 1, "papon:salt.dive", 1.0F, 1.0F);
        stands(l, "", 2, 0, "papon:aura.roar", 1.0F, 1.0F);
        him(l, "land", 0, "papon:finale.thud", 1.0F, 0.45F);
        him(l, "land", 0, "papon:salt.land", 1.0F, 1.0F);
        for (int i = 0; i < 2; i++) stands(l, "land", 3 + i * 5, i == 0 ? 8 : -8, "papon:aura.roar", 1.3F, 0.96F + 0.07F * i);
        him(l, "welcome", 5, "papon:finale.swoosh", 0.8F, 0.8F);
        him(l, "welcome", 13, "papon:finale.swoosh", 0.8F, 0.95F);
        him(l, "mine", 4, "papon:finale.swoosh", 1.0F, 0.6F);
        for (int i = 0; i < 3; i++) stands(l, "roar1", i * 3 - 1, new int[]{0, 10, -10}[i], "papon:aura.roar", 1.4F, 0.94F + 0.07F * i);
        him(l, "ready", 12, "papon:finale.swoosh", 0.9F, 0.9F);
        for (int i = 0; i < 3; i++) stands(l, "roar2", i * 2, new int[]{0, -10, 10}[i], "papon:aura.roar", 1.5F, 0.96F + 0.08F * i);
        him(l, "roar2", 3, "papon:finale.thud", 0.8F, 0.7F);
        him(l, "spin", 0, "papon:finale.swoosh", 1.0F, 1.1F);
        him(l, "snap", 0, "papon:salt.snap", 1.0F, 1.0F);
        // nothing
        for (int i = 0; i < 6; i++) him(l, "hush", 14 + i * 26, "papon:salt.cricket", 0.8F, i % 2 == 0 ? 1.0F : 1.06F);
        l.add(new Cue("", WakeScene.at("peek") - 6, "papon:salt.ahem", 22, 9, 14, 1.0F, 1.0F));
        // the thirteen of them
        for (int i = 0; i < 5; i++) snore(l, "arrive_end", 2 + i * 40, i);
        l.add(new Cue("", WakeScene.at("far") + 9, "papon:salt.echo", 0, 6, 10, 1.0F, 1.0F));
        him(l, "fume", 0, "papon:salt.steam", 1.0F, 1.0F);
        him(l, "notice_end", 7, "papon:salt.draw", 1.0F, 1.0F);
        him(l, "there", 4, "minecraft:item.armor.equip_leather", 0.7F, 0.7F);
        // BONK
        him(l, "whack", -9, "papon:finale.swoosh", 0.7F, 0.6F);
        him(l, "whack", -2, "papon:finale.swoosh", 1.0F, 1.3F);
        l.add(new Cue("", WakeScene.at("whack"), "papon:salt.bonk", 0, 2.6, -15.2, 1.0F, 1.0F));
        l.add(new Cue("", WakeScene.at("whack") + 6, "papon:salt.bonk", 0, 2.6, -15.2, 0.4F, 1.25F));
        stands(l, "whack", 3, 0, "papon:aura.gasp", 1.2F, 1.0F);
        l.add(new Cue("", WakeScene.at("whack") + 19, "papon:finale.thud", 0, 1, -15.4, 0.9F, 1.1F));
        for (int i = 0; i < 4; i++) l.add(new Cue("", WakeScene.at("whack") + 9 + i * 4, "papon:salt.clatter", -5 + i * 3.4, 1.4, -17.4, 0.8F, 0.9F + 0.12F * i));
        him(l, "house", 2, "papon:finale.swoosh", 0.9F, 0.8F);
        for (int i = 0; i < 2; i++) stands(l, "house", 10 + i * 6, i == 0 ? 8 : -8, "papon:aura.roar", 1.2F, 1.0F + 0.06F * i);
        // hats, horns, shades
        for (int i = 0; i < 5; i++) l.add(new Cue("", WakeScene.at("moment") + 6 + i * 11, "papon:salt.clatter", -4 + 2.2 * i, 1.4, -17, 0.45F, 0.95F + 0.1F * (i % 3)));
        l.add(new Cue("", WakeScene.at("hats") + 6, "papon:salt.hat", -5, 2.5, -16.4, 1.0F, 1.0F));
        l.add(new Cue("", WakeScene.at("horns") + 5, "papon:salt.valves", -3, 3, -20, 1.0F, 1.0F));
        l.add(new Cue("", WakeScene.at("shades") + 9, "papon:finale.ting", 0, 2.4, -15.4, 0.9F, 1.3F));
        for (int i = 0; i < 6; i++) if (-7 + i * 8 < 18) him(l, "tap", -6 + i * 8, "papon:aura.heel", 0.5F, 1.2F);
        // one of them
        l.add(new Cue("", WakeScene.at("snore"), "papon:salt.snore_big", 6.8, 1.6, -17.7, 1.0F, 1.0F));
        l.add(new Cue("", WakeScene.at("gordo") + 14, "papon:salt.snore_big", 6.8, 1.6, -17.7, 1.0F, 0.94F));
        him(l, "oh", 16, "papon:finale.swoosh", 0.6F, 0.7F);
        him(l, "boot", -7, "papon:finale.swoosh", 1.0F, 1.0F);
        l.add(new Cue("", WakeScene.at("boot"), "papon:salt.boot", 6.9, 1.5, -17, 1.0F, 1.0F));
        l.add(new Cue("", WakeScene.at("boot") + 5, "papon:salt.clatter", 6.8, 1.4, -17.7, 1.0F, 0.7F));
        for (int i = 0; i < 2; i++) stands(l, "boot", 5 + i * 5, i == 0 ? 8 : -8, "papon:aura.roar", 1.1F, 1.05F);
        for (int i = 0; i < 2; i++) him(l, "boot", 15 + i * 6, "papon:aura.palma", 0.5F, 1.1F);
        // thirteen, ready
        for (int i = 0; i < 6; i++) l.add(new Cue("", WakeScene.at("set") + 2 + i * 4, i % 2 == 0 ? "papon:salt.valves" : "papon:salt.hat", -6 + 2.4 * i, 1.8, -17, 0.8F, 1.0F + 0.06F * i));
        stands(l, "set", 10, 0, "papon:aura.swoon", 0.8F, 1.0F);
        // and the house claps them in
        for (int i = 0; i < 9; i++) stands(l, "kick_end", 8 + i * 9, i % 2 == 0 ? 8 : -8, "papon:crowd.clap", 0.9F, 1.0F);
        stands(l, "kick_end", 100, 0, "papon:aura.roar", 1.2F, 1.0F);
        for (AuraScene.Shell s : WakeScene.shells()) {
            Vec3 p = s.place();
            l.add(new Cue("", Math.max(0, s.at() - AuraScene.CLIMB), "papon:aura.launch", p.x * 0.6, 12, p.z * 0.6, 0.35F, 1.0F));
            l.add(new Cue("", s.at() + 1, s.size() > 8 ? "papon:aura.burst" : "papon:aura.burst_small", p.x * 0.6, p.y * 0.7, p.z * 0.6, 0.6F, 0.95F + 0.02F * (s.at() % 5)));
        }
        return List.copyOf(l);
    }


    private static void snore(List<Cue> l, String beat, int after, int i) {
        double[] n = NOSES[i % NOSES.length];
        l.add(new Cue("", WakeScene.at(beat) + after, i % 2 == 0 ? "papon:salt.snore" : "papon:salt.snore_big", n[0], 1.6, n[1], 0.9F, 0.95F + 0.05F * (i % 3)));
    }

    private static void him(List<Cue> l, String beat, int after, String sound, float volume, float pitch) {
        int at = (beat.isEmpty() ? 0 : WakeScene.at(beat)) + after;
        if (at > 50000) return;
        Vec3 p = WakeScene.stand(at);
        l.add(new Cue("", at, sound, p.x, p.y + 1.6, p.z, volume, pitch));
    }

    private static void stands(List<Cue> l, String beat, int after, double x, String sound, float volume, float pitch) {
        int at = (beat.isEmpty() ? 0 : WakeScene.at(beat)) + after;
        if (at < 50000) l.add(new Cue("", at, sound, x, 8, 12, volume, pitch));
    }

}
