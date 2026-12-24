package com.groid.papon.client;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.Song;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The band plays "Canción del Mariachi" through the whole of phase two, and it follows the fight.
 *
 * The song is cut into bar-aligned segments (tools/gen_song.py, {@link Song}), each tagged low, mid
 * or high. It starts on the downbeat the server set when the singer counted in
 * ({@link MariachiEntity#songStart()}), plays the guitar intro three times (the close-up, his apology, the
 * crowd worked up), and
 * from then on, at the end of every segment, picks the next: the next one in the song while that
 * suits the fight, otherwise the nearest one that does: the climax when he is on his last legs or
 * doing his worst, the breakdown or a guitar break while he is staggered, and so on round and
 * round, as long as the fight lasts. His fall gets the song's own ending. Each segment carries a
 * short lead-in and tail, so the joins overlap and crossfade.
 *
 * {@link #songTime} (where in the recording we are) drives the singer's lips and the band's hands
 * (MariachiModel) and the crowd's clapping and chanting.
 */
public final class SongPlayer {
    private static final double RANGE = 96;
    /** How near El Requinto's band you must be to hear its song. */
    private static final double HIRED_RANGE = 40;

    @Nullable private static Song.Segment current;
    /** The song playing (phase two's or phase three's). */
    @Nullable private static Song song;
    private static int songId = -1;
    /** Client game tick (fractional) the current segment's first beat falls on. */
    private static double currentAt;
    /** This is the same segment round again. */
    private static boolean again;
    @Nullable private static Segment playing;
    private static int introPasses;
    private static int runStart;
    private static boolean ending;
    private static boolean active;

    private SongPlayer() {}

    public static boolean isActive() {
        return active && current != null;
    }

    /** The song now playing (its lip sync, beats, the band's parts); phase two's when nothing plays. */
    @Nullable
    public static Song song() {
        if (DeathFx.song(0) >= 0) return Song.get(Song.AMOR_ETERNO);
        return isActive() && song != null ? song : Song.get();
    }

    /** Seconds into the recording now (NaN when the song is not playing). */
    public static double songTime(float partial) {
        float end = DeathFx.song(partial);
        if (end >= 0) return end;
        Minecraft mc = Minecraft.getInstance();
        if (!isActive() || mc.level == null) return Double.NaN;
        double e = (mc.level.getGameTime() + partial - currentAt) / 20.0;
        if (e < -current.pre()) return Double.NaN;
        if (e < 0 && again) return current.end() + e;                         // (its pickup is the end of the pass before: the beat goes on)
        return current.start() + Math.min(e, current.length() + 0.2);
    }

    /** The guitar's intro is going round (before the first verse): all thirteen of them are at it, whatever the record has them do (client/MariachiModel). */
    public static boolean guitarLoop() { return isActive() && current != null && song == Song.get() && current.id().equals("intro"); }

    /** How hard the music hits right now, 0..1 (0 when it is not playing). */
    public static float energy() {
        return DeathFx.song(0) >= 0 ? 0.35F : isActive() ? current.energy() : 0F;
    }

    @Nullable
    public static Song.Segment segment() {
        return isActive() ? current : null;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || Song.get() == null || !PaponConfig.BOSS_MUSIC.get()) {
            stop();
            return;
        }
        PaponBossEntity boss = boss(mc);
        boolean dazed = boss != null && dazed(boss);
        // knocked flat, the band plays on, muffled in his ears (it stops dead when they see him staring at them)
        muffleWant = dazed ? 0.3F : 1F;
        if (boss != null && (boss.getBossState().bandStopped() || ritual(boss)) && !dazed) {
            phaseThree(mc, boss);
            return;
        }
        MariachiEntity singer = singer(mc);
        if (singer == null) {
            stop();
            return;
        }
        long now = mc.level.getGameTime();
        if (singer.songStart() != runStart || singer.songId() != songId) {
            stop();
            runStart = singer.songStart();
            songId = singer.songId();
        }
        Song song = Song.get(songId);
        if (song == null) {
            stop();
            return;
        }
        SongPlayer.song = song;
        active = true;
        mc.getMusicManager().stopPlaying();
        if (boss != null && boss.getBossState() == BossState.DEATH && !ending) {
            // his fall: the song's own last line and final hit, right now
            Song.Segment end = song.byLevel("end");
            if (end != null) {
                if (playing != null) playing.fadeOut();
                ending = true;
                begin(mc, end, now + end.pre() * 20);
            }
            return;
        }
        // phase two's opening is laid out to the beat under scene 3 (Song.OPENING); after its last part the song goes its own way
        if (boss != null && song == Song.get() && !ending && opening(mc, song, unwrap(runStart, now), now)) return;
        if (current == null) {
            long first = unwrap(runStart, now);
            Song.Segment intro = song.intro();
            double late = (now - first) / 20.0;
            if (late < -intro.pre() - 0.05) return;                       // still counting in
            if (late > intro.length() * passes(song)) {
                // joined (or came back) mid-song: straight in with a segment that suits the fight
                introPasses = passes(song);
                Song.Segment s = choose(song, intro, boss);
                begin(mc, s, now + s.pre() * 20);
            } else {
                int pass = (int) Math.max(0, Math.floor(late / intro.length()));
                introPasses = pass;
                begin(mc, intro, first + pass * intro.length() * 20);
            }
            return;
        }
        if (ending) return;
        listen(mc, song, boss);
        double endAt = currentAt + current.length() * 20;
        Song.Segment next = choose(song, current, boss);
        if (now >= endAt - next.pre() * 20 - 0.5) begin(mc, next, endAt);
    }

    /** The part of the opening that is on, and whether there is one: each comes in on its beat, whatever is left of the one before. */
    private static boolean opening(Minecraft mc, Song song, long first, long now) {
        java.util.List<Song.Part> parts = song.opening();
        Song.Part last = parts.get(parts.size() - 1);
        if (now - first < -parts.get(0).segment().pre() * 20 - 1) return current == null;
        if (current == null && now - first > last.at()) return false;                                      // (joined mid-fight)
        for (int i = parts.size() - 1; i >= 0; i--) {
            Song.Part p = parts.get(i);
            if (now - first < p.at() - p.segment().pre() * 20 - 0.5) continue;
            double at = first + p.at();
            if (current == p.segment() && Math.abs(currentAt - at) < 1 || currentAt > at && current != null) return i < parts.size() - 1;
            Song.Part was = i > 0 ? parts.get(i - 1) : p;
            if (playing != null && was.length() < was.segment().length() * 20 - 1) playing.fadeOut();       // (cut short; else it rings out under the next)
            introPasses = passes(song);
            begin(mc, p.segment(), at);
            return true;
        }
        return true;
    }

    private static float muffleWant = 1F, muffle = 1F;

    /** Phase three's knockback, and his swimming vision after it until the band sees him staring. */
    private static boolean dazed(PaponBossEntity boss) {
        BossState st = boss.getBossState();
        return st == BossState.P3_KNOCKBACK
                || st == BossState.P3_GLARE && boss.ticksInState() < com.groid.papon.boss.VoiceLines.beat("glare.scare", 114);
    }

    /** Phase four's awakening: the band stopped dead from the fall until he asks them for one last song (P4_HONOR's downbeat). */
    private static boolean ritual(PaponBossEntity boss) {
        BossState st = boss.getBossState();
        if (st == BossState.P4_HONOR) return boss.ticksInState() < com.groid.papon.boss.VoiceLines.beat("p4.song", 128);
        return st.p4Silent() || st.theEnd();                                     // (his farewell is DeathFx's)
    }

    /** Passes of the intro before the song moves on: twice for El Requinto's band (phase two has Song.OPENING); phase three's pickup plays once. */
    private static int passes(Song song) {
        if (song == Song.get(Song.PERSONA_IDEAL)) return com.groid.papon.boss.VoiceLines.beat("p4.passes", 2);
        return song == Song.get() ? 2 : 1;
    }

    /**
     * Phase three's cutscene: the band's song grinds to a halt as he is knocked out of the air (the record
     * slowing down under it), then silence; in the spotlight his own serenade (the song's opening, his guitar
     * and his voice), and on into its first verse with the wings, till his fist shuts (boss/GodScene); the band takes the song back from the pickup.
     */
    private static void phaseThree(Minecraft mc, PaponBossEntity boss) {
        BossState st = boss.getBossState();
        mc.getMusicManager().stopPlaying();
        double his = boss.serenadeTime(0);
        if (!Double.isNaN(his)) {
            Song ps = Song.get(Song.PARA_SIEMPRE);
            if (ps == null) return;
            Song.Segment now = null;
            for (String id : new String[]{"serenade", "pickup", "verse1"}) { Song.Segment x = ps.byId(id); if (x != null && his >= x.start() - x.pre() - 0.001) now = x; }
            if (now != null && current != now) {
                if (playing != null && song != ps) playing.fadeOut();
                song = ps;
                songId = Song.PARA_SIEMPRE;
                active = true;
                ending = false;
                begin(mc, now, mc.level.getGameTime() - (his - now.start()) * 20);
                again = false;
            }
            return;
        }
        // his fist: dead, in a tick
        if (st == BossState.P3_ASCEND && playing != null && !playing.fading) playing.cut();
        if (playing != null && !playing.fading) {
            if (st == BossState.P3_KNOCKBACK || st == BossState.P3_GLARE) playing.windDown();
            else if (st == BossState.P4_FALL) {
                // the band stops dead: the needle dragged off the record
                playing.cut();
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        com.groid.papon.registry.ModSounds.SCRATCH.get(), 1.0F, 0.9F));
            } else if (st == BossState.P5_FALL) playing.cut();                    // the last blow takes everything with it
            else playing.fadeOut();
        }
        playing = null;
        current = null;
        introPasses = 0;
        ending = false;
        active = false;
        runStart = 0;
    }

    /** The horn and harmony tracks a tick ago (to hear them come in). */
    private static float hornWas, harmonyWas;
    private static long askedAt = Long.MIN_VALUE;

    /**
     * The moments in the music worth a cut to the band (PaponBossEntity.Cutaway): the trumpets coming in, the coro's
     * harmonies; and (begin) the violins' big sections, Gordo's breakdown, the strings driving the second verse. The
     * server decides whether the fight can spare it; this only asks, at most every 8 s.
     */
    private static void listen(Minecraft mc, Song song, @Nullable PaponBossEntity boss) {
        double t = songTime(0);
        if (Double.isNaN(t)) return;
        float horn = song.hornAt(t), harmony = song.harmonyAt(t);
        if (horn >= 0.5F && hornWas < 0.5F) ask(mc, boss, PaponBossEntity.Cutaway.TRUMPETS);
        else if (harmony >= 0.5F && harmonyWas < 0.3F) ask(mc, boss, PaponBossEntity.Cutaway.CORO);
        hornWas = horn;
        harmonyWas = harmony;
    }

    private static void ask(Minecraft mc, @Nullable PaponBossEntity boss, PaponBossEntity.Cutaway c) {
        if (boss == null || !boss.inColiseum() || mc.level == null || ending) return;
        long now = mc.level.getGameTime();
        if (now - askedAt < 160) return;
        askedAt = now;
        com.groid.papon.network.PaponNetwork.cutaway(boss.getId(), c.id());
    }

    private static void begin(Minecraft mc, Song.Segment s, double at) {
        boolean loops = active && current == s && playing != null;
        if (s.level().equals("intro")) introPasses++;
        if (!ending && current != null) {
            String id = s.id();
            PaponBossEntity.Cutaway c = id.startsWith("climax") || id.startsWith("chorus") ? PaponBossEntity.Cutaway.VIOLINS
                    : id.startsWith("breakdown") || id.equals("break") ? PaponBossEntity.Cutaway.GUITARRON
                    : id.equals("verse2") ? PaponBossEntity.Cutaway.STRINGS : null;
            if (c != null) ask(mc, boss(mc), c);
        }
        if (s.id().startsWith("solo") && !ending) {
            // the singer's guitar solo: the server may cut to him for a moment (P2_SOLO)
            PaponBossEntity boss = boss(mc);
            if (boss != null && boss.inColiseum()) com.groid.papon.network.PaponNetwork.solo(boss.getId());
        }
        current = s;
        currentAt = at;
        again = loops;
        playing = new Segment(s);
        mc.getSoundManager().play(playing);
    }

    /** The next segment after {@code cur} for how the fight is going. */
    private static Song.Segment choose(Song song, Song.Segment cur, @Nullable PaponBossEntity boss) {
        if (cur.level().equals("intro") && introPasses < passes(song)) return cur;
        int n = song.segments.size();
        Song.Segment natural = null;
        for (int k = 1; k <= n; k++) {
            Song.Segment s = song.segments.get((cur.index() + k) % n);
            if (Song.pickable(s)) {
                natural = s;
                break;
            }
        }
        if (natural == null) return cur;
        String want = wanted(boss);
        // mid: just let the song run (its breaks and its build are part of it)
        if (want.equals("mid") || natural.level().equals(want)) return natural;
        Song.Segment best = null;
        int bestD = Integer.MAX_VALUE;
        for (Song.Segment s : song.segments) {
            if (!s.level().equals(want) || s == cur) continue;
            int d = Math.floorMod(s.index() - cur.index(), n);
            if (d < bestD) {
                bestD = d;
                best = s;
            }
        }
        return best != null ? best : natural;
    }

    /** How hard the music should hit for the fight as it is. */
    private static String wanted(@Nullable PaponBossEntity boss) {
        if (boss == null) return "mid";              // no fight (El Requinto's band): the song just runs
        BossState s = boss.getBossState();
        float hp = boss.getHealth() / boss.getMaxHealth();
        if (s == BossState.STAGGER || s == BossState.EXIT_STUMBLE || s == BossState.QTE_BROKEN || s == BossState.GUARD) return "low";
        if (hp < 0.35F || s.unstoppable() || s == BossState.DRIVING || s == BossState.P2_METEOR || s == BossState.P2_GRAVITY
                || s == BossState.VAN_THROW || s == BossState.P2_DIVE || s.qte()) return "high";
        return "mid";
    }

    private static void stop() {
        if (playing != null) playing.fadeOut();
        playing = null;
        current = null;
        introPasses = 0;
        ending = false;
        active = false;
    }

    private static long unwrap(int tick31, long now) {
        long base = now & ~0x7FFFFFFFL;
        long t = base | (tick31 & 0x7FFFFFFFL);
        if (t > now + (1L << 30)) t -= 1L << 31;
        else if (t < now - (1L << 30)) t += 1L << 31;
        return t;
    }

    @Nullable
    private static MariachiEntity singer(Minecraft mc) {
        AABB box = mc.player.getBoundingBox().inflate(RANGE);
        // El Requinto's band (HiredMariachiEntity) plays on as it marches, heard only near it, and not at all with requintoMusic off
        return mc.level.getEntitiesOfClass(MariachiEntity.class, box, m -> m.getRole().singer() && m.songStart() != 0
                        && (m.getBandState() == BandState.COUNT || m.getBandState() == BandState.PLAY || m.getBandState() == BandState.BOW
                            || m.hired() && m.getBandState() == BandState.FOLLOW)
                        && (!m.hired() || PaponConfig.REQUINTO_MUSIC.get() && m.distanceToSqr(mc.player) < HIRED_RANGE * HIRED_RANGE)).stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(mc.player))).orElse(null);
    }

    @Nullable
    private static PaponBossEntity boss(Minecraft mc) {
        AABB box = mc.player.getBoundingBox().inflate(RANGE);
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, box, e -> true).stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(mc.player))).orElse(null);
    }

    /** One segment, played once through, from wherever you are (the band is on a PA). */
    private static final class Segment extends AbstractTickableSoundInstance {
        private boolean fading;
        private float level = 1F;

        private int winding = -1;
        private int winding0;

        Segment(Song.Segment s) {
            super(SoundEvent.createVariableRangeEvent(PaponMod.id((song != null ? song.sounds : "music.song.") + s.id())), SoundSource.RECORDS,
                    SoundInstance.createUnseededRandom());
            looping = false;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 1.0F;
            x = y = z = 0;
        }

        void fadeOut() { fading = true; }

        /** Stopped dead (gone in a couple of ticks). */
        void cut() {
            fading = true;
            level = Math.min(level, 0.3F);
        }

        /** The record grinding to a halt: down in pitch as it fades (a second). */
        void windDown() {
            fading = true;
            winding = 0;
        }

        @Override
        public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            if (winding >= 0) {
                winding++;
                pitch = Math.max(0.5F, 1F - winding * 0.035F);
                level = Math.max(0, 1F - (winding / 22F) * (winding / 22F));
                if (level <= 0) {
                    stop();
                    return;
                }
            } else if (fading) {
                level -= 0.08F;
                if (level <= 0) {
                    stop();
                    return;
                }
            }
            muffle += (muffleWant - muffle) * 0.08F;
            if (winding < 0) {
                // muffled: down, and a slow wobble in the pitch, as if through his ringing ears
                pitch = 1F - (1F - muffle) * (0.04F + 0.03F * net.minecraft.util.Mth.sin(winding0++ * 0.12F));
            }
            volume = Math.max(0.001F, level * VoiceDuck.music() * muffle);     // a little under him while he talks
        }
    }
}
