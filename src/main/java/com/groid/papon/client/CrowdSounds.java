package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.ColiseumCrowdEntity;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.Song;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The noise of the stands (tools/gen_crowd.py): a murmur that swells and drops with the mood, and
 * on every change the reaction itself (the roar, the boos, the gasp, the swoon); while they chant,
 * "PA-PÓN!" on every other beat of the song, and while they clap, a clap on every beat. You hear
 * them all round you (no position): you are standing in the middle of them.
 */
public final class CrowdSounds {
    private static final double RANGE = 110;
    /** The whole crowd, bed and one-shots: the stands under the band and him, not over them. */
    private static final float LOUDNESS = 0.55F;
    @Nullable private static Bed bed;
    /** The whole house screaming (tools/gen_crowd_samples.py), over the murmur: scene 3, and every big roar. */
    @Nullable private static Bed frenzy;
    private static int lastPulse = -1;
    /** A loud roar swelling the murmur under it for a couple of seconds, 1 .. 0. */
    private static float roarSwell;
    private static int lastCrowd = -1;
    private static long lastBeat = Long.MIN_VALUE;
    private static int finaleRoar = 120;
    /** Whether you have sat down on his throne: nothing is heard of the stands from then on. */
    private static boolean seated;

    private CrowdSounds() {}

    private static SoundEvent ev(String name) {
        return SoundEvent.createVariableRangeEvent(PaponMod.id(name));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ColiseumCrowdEntity crowd = mc.level == null || mc.player == null ? null
                : mc.level.getEntitiesOfClass(ColiseumCrowdEntity.class, mc.player.getBoundingBox().inflate(RANGE), e -> true).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mc.player))).orElse(null);
        if (crowd == null) {
            if (bed != null) { bed.want = 0; bed.scene = false; }
            if (frenzy != null) { frenzy.want = 0; frenzy.scene = false; }
            lastCrowd = -1;
            return;
        }
        float near = (float) Math.max(0, 1 - Math.max(0, Math.sqrt(crowd.distanceToSqr(mc.player)) - 50) / 60);
        if (bed == null || bed.isStopped()) {
            bed = new Bed("crowd.ambience");
            mc.getSoundManager().play(bed);
        }
        if (frenzy == null || frenzy.isStopped()) {
            frenzy = new Bed("crowd.frenzy");
            mc.getSoundManager().play(frenzy);
        }
        CrowdMood mood = crowd.mood();
        bed.want = near * LOUDNESS * switch (mood) {
            case HUSH, MOURN -> 0.18F;
            case LIGHTERS -> 0.05F;                 // his serenade: you could hear a pin drop
            case ROAR, FIESTA -> 0.9F;
            case GASP -> 0.75F;
            case CHANT, CLAP, WAVE -> 0.5F;
            default -> 0.55F;
        };
        // phase four's fall to the souls: the stands dead silent (the user: "the crowd needs to be silent")
        boolean hushed = !mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160),
                b -> b.getBossState().p4Hushed()).isEmpty();
        if (hushed) bed.want = 0;
        // his death: a full house, holding its breath; his name is tools/gen_end_sounds.py's
        boolean end = !mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160), b -> b.getBossState().theEnd() || b.isAfterEnd()).isEmpty();
        if (end) bed.want = near * 0.03F;
        // from the throne on (the user: "it's serious"; and time stops there): no murmur, no roar, and what was still ringing is cut
        boolean sat = !mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160),
                b -> b.getBossState() == com.groid.papon.boss.BossState.P5_THRONE || b.getBossState() == com.groid.papon.boss.BossState.P5_FAREWELL || b.isAfterEnd()).isEmpty();
        if (sat && !seated) for (String s : new String[]{"end.panic", "end.ascent", "crowd.roar", "crowd.frenzy", "crowd.gasp", "crowd.ambience", "aura.roar"}) mc.getSoundManager().stop(PaponMod.id(s), null);
        seated = sat;
        if (sat) {
            bed = frenzy = null;
            roarSwell = 0;
            lastPulse = crowd.pulseData();
            return;
        }
        // the finale (phase four's fight, and its cutscene once the souls are given): the dead stands are the loudest
        // they have been all night, a bed that never drops low and a roar now and then of their own
        boolean finale = !hushed && !end && !mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160),
                b -> (b.isPhaseFour() || b.getBossState().phaseFour()) && com.groid.papon.boss.GuardianScene.noise(b.getBossState(), b.ticksInState()) < 0).isEmpty();
        if (finale) {
            bed.want = Math.min(1F, Math.max(bed.want * 1.6F, near * 0.7F));
            if (--finaleRoar <= 0) {
                finaleRoar = 200 + mc.level.random.nextInt(160);
                play(mc, "crowd.roar", near * 1.3F, 0.9F + mc.level.random.nextFloat() * 0.1F, true);
                roarSwell = Math.max(roarSwell, 0.7F);
            }
        }
        // the reactions: one for every pulse the boss sends (a roar over a roar too), the loud ones over his voice
        int pulse = crowd.pulseData();
        if (hushed) lastPulse = pulse;
        if (crowd.getId() != lastCrowd) {
            lastCrowd = crowd.getId();
            // a fresh crowd (you just arrived): its last reaction still plays if it is the one going on now
            lastPulse = pulse >= 0 && CrowdMood.byId(pulse & 31) == mood && crowd.moodTicks() < 20 ? -1 : pulse;
        }
        if (pulse != lastPulse) {
            lastPulse = pulse;
            if (pulse >= 0) {
                CrowdMood m = CrowdMood.byId(pulse & 31);
                boolean loud = (pulse & 32) != 0;
                String one = switch (m) {
                    case ROAR, CHEER, FIESTA -> "crowd.roar";
                    case BOO -> "crowd.boo";
                    case GASP, MOURN -> "crowd.gasp";
                    case SWOON -> "crowd.swoon";
                    default -> null;
                };
                // (scene 4 has every roar of its own on its list, GodCues: these came on top, half as loud again as he is)
                boolean listed = !mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160), b -> com.groid.papon.boss.GodScene.on(b.getBossState()) || com.groid.papon.boss.GuardianScene.noise(b.getBossState(), b.ticksInState()) >= 0).isEmpty();
                if (one != null && !listed) {
                    float v = near * (m == CrowdMood.CHEER ? 0.7F : 1.0F) * (loud ? 1.5F : 1.0F) * (finale ? 1.5F : 1F);
                    play(mc, one, v, 0.94F + mc.level.random.nextFloat() * 0.12F, loud);
                    if (loud && m == CrowdMood.ROAR) roarSwell = 1F;          // the whole bowl: the bed swells with it
                }
            }
        }
        roarSwell = Math.max(0, roarSwell - 0.02F);
        bed.want = Math.min(1F, bed.want + roarSwell * 0.35F);
        frenzy.want = hushed || end ? 0 : near * LOUDNESS * 0.7F * roarSwell;
        // scene 3 (boss/AuraScene.noise): a full stadium from his first step to the singer's first word, and it never drops away under him
        bed.scene = frenzy.scene = false;
        com.groid.papon.boss.PaponBossEntity star = mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, crowd.getBoundingBox().inflate(160), b -> b.inColiseum()).stream().findFirst().orElse(null);
        float noise = star == null ? -1 : com.groid.papon.boss.AuraScene.noise(star.getBossState(), star.ticksInState());
        if (noise >= 0) {
            bed.scene = frenzy.scene = true;
            float duck = net.minecraft.util.Mth.clamp((VoiceDuck.get() - 0.22F) / 0.78F, 0, 1);
            float under = VoiceDuck.theirs() ? THEIRS : under(star.getBossState());
            bed.want = near * stadium(0, noise, duck, under);
            frenzy.want = near * stadium(1, noise, duck, under);
        }
        // on the beat: the chant and the claps
        Song song = SongPlayer.song();
        double t = SongPlayer.songTime(0);
        double beat = song != null && !Double.isNaN(t) ? song.beatAt(t) : mc.level.getGameTime() / 9.4;
        long b = (long) Math.floor(beat);
        if (b != lastBeat && !end) {
            boolean first = lastBeat == Long.MIN_VALUE;
            lastBeat = b;
            if (!first && mood == CrowdMood.CHANT && b % 2 == 0) play(mc, "crowd.chant", near * (finale ? 1.4F : 0.9F), 1.0F, finale);
            if (!first && mood == CrowdMood.FIESTA && b % 2 == 1) play(mc, "crowd.clap", near * 0.6F, 1.05F, false);
            if (!first && mood == CrowdMood.CLAP) play(mc, "crowd.clap", near * 0.7F, 0.95F + mc.level.random.nextFloat() * 0.1F, false);
        }
    }

    /** How loud each of the two is in scene 3 (0 the murmur, 1 the screaming), {@code noise} 0..1 of a full house, {@code free} 0 while he talks: under him, and still there. The drawn clip's too. */
    public static float stadium(int which, float noise, float free, float under) {
        if (noise <= 0) return 0;
        return (which == 0 ? 0.35F * Math.min(1, noise / 0.05F) + 0.4F * noise : 0.95F * (float) Math.pow(noise, 1.3)) * net.minecraft.util.Mth.lerp(free, under, 1F);
    }

    /** ...and under one of his band's in his last scene, who have small voices next to his. */
    public static final float THEIRS = 0.27F;

    /** What is left of them under a line of his: little (the user, of scene 4: "the crowd is too loud for some things"; of his arrival: "the crowd is too loud and we can't hear papon"). */
    public static float under(com.groid.papon.boss.BossState s) { return com.groid.papon.boss.WakeScene.on(s) ? 0.2F : com.groid.papon.boss.GodScene.on(s) ? 0.34F : com.groid.papon.boss.GuardianScene.party(s) ? 0.42F : 0.24F; }

    /** {@code loud}: the whole bowl on its feet, ducked less under him (but under him: it masked his lines at 0.75). */
    private static void play(Minecraft mc, String name, float volume, float pitch, boolean loud) {
        volume *= (loud && !VoiceDuck.theirs() ? Math.max(0.42F, VoiceDuck.get()) : VoiceDuck.get()) * LOUDNESS;
        if (volume <= 0.01F) return;
        mc.getSoundManager().play(new SimpleSoundInstance(ev(name).getLocation(), SoundSource.AMBIENT, volume, pitch,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** The murmur of the stands, looping, its level following {@link #want}. */
    private static final class Bed extends AbstractTickableSoundInstance {
        float want = 0;
        /** Its level is the scene's, ducking and all. */
        boolean scene;
        private float level = 0.0F;

        Bed(String sound) {
            super(ev(sound), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.001F;
            x = y = z = 0;
        }

        @Override
        public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            level += (want - level) * (scene ? 0.16F : 0.08F);
            if (want <= 0 && level < 0.01F && this == bed && !scene) {          // (a scene's silence is not the end of it: let go, it was started again every tick)
                stop();
                return;
            }
            volume = Math.max(0.001F, scene ? level : level * Math.max(VoiceDuck.get(), roarSwell));          // under him while he talks
        }
    }
}
