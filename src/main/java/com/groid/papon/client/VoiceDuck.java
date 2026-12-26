package com.groid.papon.client;

import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.entity.Speech;
import net.minecraft.client.Minecraft;

/**
 * The fight's mix, in order of who must be heard (2026-10-05, the user: "Papon loudest, then the music, then the
 * mariachi's voices, then the sound effects"; the music had got too quiet):
 *
 *   1. Chef Papon's voice      never ducked, full level (Speech: the Voice slider)
 *   2. the music               {@link #music}: only a little under him (it sat at 18% through every speech of his, and
 *                              phase four's cutscene is mostly speech); the band talking does not touch it
 *   3. the band's voices       played under the music (Speech.BAND), and ducked a little under him
 *   4. the crowd, every effect {@link #get}: well down under him, a little under the band
 *
 * Eased: quick down, slower back up.
 */
public final class VoiceDuck {
    /** Effects and the crowd under his voice, and under the band's. */
    private static final float UNDER = 0.22F, UNDER_BAND = 0.6F;
    /** The music under his voice (2026-10-06: 0.5 lost the excitement through his cutscenes; his lines still read over it). */
    private static final float MUSIC_UNDER = 0.8F;
    /** ...and with a full stadium screaming over the two of them (scene 3). */
    private static final float MUSIC_UNDER_HOUSE = 0.6F;
    /** ...and under his apology (the user: "we can't hear papon"), and under the last things he says. */
    private static final float MUSIC_UNDER_APOLOGY = 0.45F;
    /** ...and under one of the band's with the floor to himself (theirs). */
    private static final float MUSIC_UNDER_BAND = 0.5F;
    private static final double RANGE = 64;

    private static boolean theirs;
    private static float level = 1F, musicLevel = 1F, bandLevel = 1F;
    private static long ticked = Long.MIN_VALUE;

    private VoiceDuck() {}

    /** The effects and the crowd: 1 normally, down to {@link #UNDER} while he talks, {@link #UNDER_BAND} while the band does. */
    public static float get() {
        update();
        return level;
    }

    /** The music: 1 normally, down to {@link #MUSIC_UNDER} while he talks. */
    public static float music() {
        update();
        return musicLevel;
    }

    /** The band's voices: down a little while he talks over them. */
    public static float band() {
        update();
        return bandLevel;
    }

    /** One of the band has the floor in a cutscene, and he has not (GuardianBand.heard): the stands go all the way down. */
    public static boolean theirs() {
        update();
        return theirs;
    }

    private static void update() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        if (now == ticked) return;
        ticked = now;
        boolean talking = false, band = false, house = false, heard = false;
        float song = 1F;
        boolean aura = false;
        for (PaponBossEntity b : mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(RANGE), e -> true)) {
            VoiceLines.Line l = b.talking();
            boolean him = l != null && b.talkTime(0) >= -0.1 && b.talkTime(0) <= l.length() + 0.3;
            talking |= him;
            song = Math.min(song, com.groid.papon.boss.GuardianScene.song(b.getBossState(), b.ticksInState(), him));
            heard |= Cinematic.isActive() && com.groid.papon.boss.GuardianBand.yields(b.getBossState());
            aura |= com.groid.papon.boss.AuraScene.on(b.getBossState()) || com.groid.papon.boss.DeathScene.on(b.getBossState());
            house |= com.groid.papon.boss.GodScene.on(b.getBossState()) || com.groid.papon.boss.AuraScene.on(b.getBossState()) || com.groid.papon.boss.WakeScene.on(b.getBossState());
        }
        for (MariachiEntity m : mc.level.getEntitiesOfClass(MariachiEntity.class, mc.player.getBoundingBox().inflate(RANGE), e -> true)) {
            if (Speech.voiced(m.getSpeech())) band = true;
        }
        theirs = heard && band && !talking;
        float want = talking || theirs ? UNDER : band ? UNDER_BAND : 1F;
        level += (want - level) * (want < level ? 0.6F : 0.1F);
        float mw = Math.min(song, theirs ? MUSIC_UNDER_BAND : !talking ? 1F : aura ? MUSIC_UNDER_APOLOGY : house ? MUSIC_UNDER_HOUSE : MUSIC_UNDER);
        musicLevel += (mw - musicLevel) * (mw < musicLevel ? 0.3F : 0.12F);
        float bw = talking ? 0.6F : 1F;
        bandLevel += (bw - bandLevel) * (bw < bandLevel ? 0.5F : 0.1F);
    }
}
