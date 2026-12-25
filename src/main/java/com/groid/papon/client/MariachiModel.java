package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.boss.Song;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

import java.util.HashMap;
import java.util.Map;

/**
 * The band's model (gen_band.py) and the music laid over its animations while they play, all from
 * the song's own data at the moment SongPlayer is at ({@link Song}; tools/gen_song.py) and the hand
 * poses solved on the rig ({@link BandPoses}; tools/band_ik.py):
 *
 *   the singer   lip sync: Rhubarb's mouth shapes (A-H, X) eased into one another, opened wider the
 *                louder he sings; brows up on the high notes, leaning back into the long ones;
 *                strumming the requinto on the guitars' real attacks, his fretting hand moving
 *                between chords; in the guitar solos and breaks he takes the lead: the fretting hand
 *                runs up and down the neck with the melody line, picking every note, leaning back
 *                with his mouth open for the high ones
 *   trumpets     the horns come up to the lips half a second before each of the trumpets' parts
 *                (the data's horn track) with a breath in, and go down after; playing, the lips are
 *                pressed into the mouthpiece, the cheeks puff out with each note (a push on its
 *                attack: the tonguing), the valves go down in the real Bb fingering of the melody's
 *                notes, and the bells lift for the high ones
 *   violins      bowing stroke by stroke from the data's bow track (his syllables while he sings, the
 *                melody line around him): the arm moves the bow along its length from frog to tip and
 *                back, square across the strings; the left hand slides with the melody and shakes a
 *                vibrato on the long notes; they lower their fiddles under the intro, the first solo
 *                and the breakdown
 *   the coro     the backing vocals: where the song has its harmonies the hand mics come up and they
 *                sing his words with him (his mouth shapes); the maracas shake on the eighths
 *   the loop     while only the guitar is heard (SongPlayer.guitarLoop: all of scene 3) nobody stands about: the
 *                singer picks its very notes, his mouth shut; the rest strum, bow and blow along with it
 *   everyone     a foot tapping and a bounce on the beat; a blink now and then
 *
 * Angles here are in the animation files' convention (GeckoLib loads keyframe rotations as -x, -y,
 * z in radians, so that is how they are added). Arms are set outright from the blended poses; the
 * play loops key every bone touched here, so each frame starts from the animation.
 */
public class MariachiModel extends GeoModel<MariachiEntity> {
    private static final ResourceLocation GEO = PaponMod.id("geo/entity/mariachi.geo.json");
    private static final ResourceLocation TEX = PaponMod.id("textures/entity/mariachi.png");
    /** Phase four: the band of the dead (tools/gen_muertos.py: bone faces painted as sugar skulls, black and silver charro suits). */
    private static final ResourceLocation TEX_DEAD = PaponMod.id("textures/entity/mariachi_muertos.png");
    private static final ResourceLocation ANIM = PaponMod.id("animations/entity/mariachi.animation.json");

    /** Rhubarb's shapes: how open (px), how wide, teeth showing, tongue showing. */
    private record Shape(float open, float width, float teeth, float tongue) {}

    private static final Map<Character, Shape> SHAPES = new HashMap<>();

    static {
        SHAPES.put('X', new Shape(0F, 1.0F, 0, 0));        // rest
        SHAPES.put('A', new Shape(0F, 0.92F, 0, 0));       // M, B, P: lips pressed
        SHAPES.put('B', new Shape(1.0F, 1.06F, 1, 0));     // most consonants: a little open, teeth
        SHAPES.put('C', new Shape(1.9F, 1.0F, 1, 0));      // EH, AE
        SHAPES.put('D', new Shape(3.0F, 1.12F, 1, 0.4F));  // AA: wide open
        SHAPES.put('E', new Shape(2.1F, 0.78F, 0, 0));     // AO, ER: rounded
        SHAPES.put('F', new Shape(1.3F, 0.58F, 0, 0));     // UW, OW, W: puckered
        SHAPES.put('G', new Shape(0.9F, 1.0F, 1, 0));      // F, V: teeth on the lip
        SHAPES.put('H', new Shape(2.0F, 0.95F, 1, 1));     // L: the tongue up
    }

    /**
     * Valves down for each written note of a Bb trumpet (C = 0): open, 1-2-3, 1-3, 2-3, 1-2, 1, 2,
     * open, 2-3, 1-2, 1, 2 (bit 0 = first valve).
     */
    private static final int[] FINGERING = {0, 7, 5, 6, 3, 1, 2, 0, 6, 3, 1, 2};

    /** ...and what they play along with the guitar's loop: a new note every half beat. */
    private static final int[] LOOP_KEYS = {1, 0, 3, 6, 0, 5, 2, 7};

    /** What each member eases between frames (the horn coming up, the mic, the hand on the neck). */
    private static final class Mem {
        float horn = 0, mic = 0, neck = 0, fiddle = 1, solo = 0, breath = 0, lowered = 0, eyeX = 0, eyeY = 0, held = 0;
        BandState state;
        final BandHands.Mem hands = new BandHands.Mem();
        final float[] valves = new float[3];
        double last = Double.NaN;
    }

    private final Map<Integer, Mem> mem = new HashMap<>();

    @Override
    public ResourceLocation getModelResource(MariachiEntity m) { return GEO; }

    @Override
    public ResourceLocation getTextureResource(MariachiEntity m) { return m.isDead() ? TEX_DEAD : TEX; }

    @Override
    public ResourceLocation getAnimationResource(MariachiEntity m) { return ANIM; }

    @Override
    public void setCustomAnimations(MariachiEntity m, long instanceId, AnimationState<MariachiEntity> state) {
        float partial = state.getPartialTick();
        BandState s = m.getBandState();
        BandHands.undo(this::bone);
        Mem mm = mem.computeIfAbsent(m.getId(), k -> new Mem());
        double now = clock(m, partial);
        float dt = Double.isNaN(mm.last) ? 1F : (float) Mth.clamp(now - mm.last, 0, 4);
        mm.last = now;
        bareheaded(m);
        if (mem.size() > 64) mem.keySet().removeIf(id -> Minecraft.getInstance().level == null || Minecraft.getInstance().level.getEntity(id) == null);
        if (!m.actor()) gaze(m, mm, partial, dt, s);
        // (the finale's: straight ahead, as painted; the model is the fight's band's too, and kept the last look of theirs)
        else for (String e : new String[]{"eye_r", "eye_l"}) if (bone(e) != null) {
            rest(bone(e));
        }
        blink(m, partial, s);
        if (s != BandState.PLAY && s != BandState.COUNT) talk(m, partial);
        if (s == BandState.DREAD || s == BandState.TAKEN) cry(m, partial);
        mm.lowered = m.getRole().kind.equals("trumpet") && speaks(m) ? 1 : 0;       // (with no music to go by)
        if (s == BandState.PLAY) play(m, mm, partial, dt);
        // (his last: he has nothing in his hands, and only sings it)
        else if (s == BandState.END_PLAY && SongPlayer.song() != null && !Double.isNaN(SongPlayer.songTime(partial))) sing(SongPlayer.song(), SongPlayer.songTime(partial), 1F);
        if ((s == BandState.PLAY || s == BandState.END_BARE) && !m.getRole().singer() && DeathFx.boss() != null) weeps(m, now);
        // (one of them with something to say in the middle of the tune; the singer's mouth is the song's)
        if (s == BandState.PLAY && speaks(m)) talk(m, partial);
        // (the finale's trumpeter is as he was)
        if (!m.actor()) BandHands.pose(this::bone, m, mm.hands, now, dt, mm.lowered);
    }

    /** How far his time is behind (DeathFx.lag); and his own ticks, less that. */
    static float behind(MariachiEntity m) { return behind(m, Minecraft.getInstance().getFrameTime()); }

    private static float behind(MariachiEntity m, float partial) { return m.isActor() || m.hired() ? 0 : DeathFx.lag(m.position(), partial); }

    private static double clock(MariachiEntity m, float partial) { return m.tickCount + partial - behind(m, partial); }

    /** His hat is on the boards beside him, while they play the last of it (boss/DeathCues.bareheaded). */
    private void bareheaded(MariachiEntity m) {
        com.groid.papon.boss.PaponBossEntity b = m.isActor() || m.hired() ? null : DeathFx.boss();
        if (b == null || !com.groid.papon.boss.DeathCues.bareheaded(m.getRole(), b.getBossState(), b.ticksInState())) return;
        scale(bone("sombrero"), 0);
        scale(bone("sombrero_floor"), 1);
    }

    /** He plays, or stands there with his hat in his hand, and it does not stop: his shoulders, his brows, and what his mouth does when there is nothing at it (scene 7). */
    private void weeps(MariachiEntity m, double now) {
        double own = now + m.getId() * 23 % 71, in = own % 46;
        float fit = in < 20 ? (float) (Math.sin(Math.PI * in / 20) * Math.abs(Math.sin(in * 1.15))) : 0;
        rot(bone("torso"), 4 * fit, 0, 0);
        for (int i = 0; i < 2; i++) {
            CoreGeoBone b = bone(i == 0 ? "brow_r" : "brow_l");
            if (b == null) continue;
            b.setPosY(b.getPosY() + 1.1F + 0.5F * fit);
            b.setRotZ((i == 0 ? -1 : 1) * 24 * Mth.DEG_TO_RAD);
        }
        if (!m.getRole().kind.equals("trumpet") || m.getBandState() == BandState.END_BARE) mouthOpen(0.35F + 1.1F * fit, 0.96F);
    }

    /** The music, over the play loops. */
    private void play(MariachiEntity m, Mem mm, float partial, float dt) {
        Song song = SongPlayer.song();
        BandPoses poses = BandPoses.get();
        double t = SongPlayer.songTime(partial);
        if (song == null || poses == null || Double.isNaN(t)) return;
        BandRole role = m.getRole();
        double beat = Math.max(0, song.beatAt(t));
        int b = (int) Math.floor(beat);
        float ph = (float) (beat - b);
        float energy = SongPlayer.energy();
        // the beat: a bounce, the right foot tapping (the dead: a real hop on every beat, a sway of the bony hips)
        float bounce = (1 - ph) * (1 - ph) * (0.35F + 0.5F * energy) * (m.isDead() ? 2.6F : 1F);
        add(bone("root"), 0, 0, m.isDead() ? 9F * Mth.sin((float) (beat * Math.PI)) : 0, 0, bounce, 0);
        rot(bone("leg_r"), b % 2 == 0 ? -14 * (float) Math.pow(1 - ph, 4) : 0, 0, 0);
        switch (role.kind) {
            case "singer" -> singer(mm, song, poses, t, beat, dt);
            case "guitar" -> strum(song.strumAt(t), beat);
            case "violin" -> violin(mm, song, poses, t, beat, dt);
            case "trumpet" -> trumpet(mm, song, poses, t, beat, dt, speaks(m));
            case "coro" -> coro(mm, song, poses, t, beat, dt);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ the singer

    /** The guitar solos and breaks are his. */
    private static boolean guitarFeature() {
        Song.Segment seg = SongPlayer.segment();
        return seg != null && (seg.id().startsWith("solo") || seg.id().equals("break1") || seg.id().equals("break") || SongPlayer.guitarLoop());
    }

    private void singer(Mem mm, Song song, BandPoses poses, double t, double beat, float dt) {
        boolean solo = guitarFeature();
        mm.solo = approach(mm.solo, solo ? 1 : 0, 0.12F, dt);
        int lead = song.leadAt(t);
        // the fretting hand: up and down the neck with the melody in a solo; between two chord
        // shapes a bar apart otherwise
        float chord = ((int) Math.floor(beat / 4) % 2 == 0) ? 0.1F : 0.35F;
        float melody = lead > 0 ? Mth.clamp((lead - 57) / 18F, 0, 1) : mm.neck;
        float want = Mth.lerp(mm.solo, chord, melody);
        mm.neck = approach(mm.neck, want, solo ? 0.6F : 0.25F, dt);
        BandPoses.apply(this::bone, "l", poses.fretLow.lerp(poses.fretHigh, mm.neck));
        // the picking hand: the strums, or every note of the line, harder in the solo
        float pick;
        if (mm.solo > 0.5F) {
            int n = song.noteIndex(t);
            double since = t - song.noteTime(n);
            pick = (n % 2 == 0 ? 1 : -1) * (float) Math.exp(-since / 0.06) * 14F;
            if (SongPlayer.guitarLoop()) pick += 9 * (float) Math.sin(Math.PI * 2 * beat);         // (his hand never leaves the strings, whatever it is not picking)
        } else {
            float amp = 5 + 15 * Mth.clamp(song.strumAt(t), 0, 1);
            pick = amp * (float) Math.sin(Math.PI * 2 * 2 * beat);
        }
        BandPoses.apply(this::bone, "r", poses.strum.plus(pick, 0, 0));
        // into it: leaning back in the solo, the requinto lifted a little
        rot(bone("torso"), -7 * mm.solo, 0, 3 * mm.solo * (float) Math.sin(Math.PI * beat / 2));
        if (SongPlayer.guitarLoop() || mm.solo > 0.05F && !singing(song, t)) {
            // the guitar face: mouth open on the high notes
            // (not in the intro: his mouth is shut until there is something to sing)
            float open = SongPlayer.guitarLoop() ? 0 : mm.solo * (lead > 66 ? 1.6F : 0.7F);
            mouthOpen(open, SongPlayer.guitarLoop() ? 1.05F : 0.9F);
            for (String brow : new String[]{"brow_r", "brow_l"}) {
                CoreGeoBone br = bone(brow);
                if (br != null) br.setPosY(br.getPosY() + mm.solo * 0.6F);
            }
        } else { sing(song, t, 1F); }
    }

    private static boolean singing(Song song, double t) {
        return song.voiceAt(t) > 0.06F;
    }

    /** The strumming hand, down and up on the eighths, as hard as the guitars are hitting. */
    private void strum(float strum, double beat) {
        boolean loop = SongPlayer.guitarLoop();
        float amp = (loop ? 15 : 9) + (loop ? 11 : 15) * Mth.clamp(strum, 0, 1);       // the hand stays over the soundhole, under his mouth
        float swing = (float) Math.sin(Math.PI * 2 * 2 * beat);
        // (the other hand from one chord to the next, a bar apart)
        if (loop) rot(bone("arm_l"), 0, 0, 5 * (float) Math.tanh(4 * Math.sin(Math.PI * beat / 4)));
        rot(bone("arm_r"), amp * swing, 0, 0);
        rot(bone("torso"), 0, 0, 3.5F * (float) Math.sin(Math.PI * beat / 2));
    }

    /** The lips to the song's mouth shapes, {@code gain} 0..1 of the way (the coro fades in and out). */
    private void sing(Song song, double t, float gain) {
        char sh = song.mouthAt(t);
        Shape now = SHAPES.getOrDefault(sh, SHAPES.get('X'));
        Shape was = SHAPES.getOrDefault(song.mouthBefore(t), SHAPES.get('X'));
        float k = (float) Mth.clamp(song.mouthSince(t) / 0.07, 0, 1);
        k = k * k * (3 - 2 * k);
        float v = song.voiceAt(t);
        float open = Mth.lerp(k, was.open, now.open) * (0.6F + 0.75F * v) * gain;
        if (v < 0.03F) open *= v / 0.03F;
        float width = Mth.lerp(gain, 1, Mth.lerp(k, was.width, now.width));
        float teeth = Mth.lerp(k, was.teeth, now.teeth) * Mth.clamp(open, 0, 1);
        float tongue = Mth.lerp(k, was.tongue, now.tongue) * Mth.clamp(open - 0.5F, 0, 1);
        mouthOpen(open, width);
        scale(bone("teeth"), teeth);
        scale(bone("tongue"), tongue);
        // the high notes: brows up, head (all of him) back into the long loud ones
        float pitch = song.pitchAt(t);
        float lift = Mth.clamp(pitch / 7F, -0.3F, 1F) * Math.min(1F, v * 2) * gain;
        for (String brow : new String[]{"brow_r", "brow_l"}) {
            CoreGeoBone br = bone(brow);
            if (br != null) br.setPosY(br.getPosY() + lift * 0.9F);
        }
        rot(bone("torso"), -9 * v * Math.max(0, lift), 0, 0);
    }

    private void mouthOpen(float open, float width) {
        CoreGeoBone lip = bone("lip_low");
        if (lip != null) lip.setPosY(lip.getPosY() - open);
        CoreGeoBone in = bone("mouth_in");
        if (in != null) in.setScaleY(Math.max(0.001F, open - 0.2F));
        CoreGeoBone mouth = bone("mouth");
        if (mouth != null) mouth.setScaleX(width);
    }

    // ------------------------------------------------------------------ the trumpets

    /** A recorded line of his running, and he is not the one who sings. */
    private static boolean speaks(MariachiEntity m) { return !m.getRole().singer() && m.getSpeech().startsWith("speech.papon.band."); }

    private void trumpet(Mem mm, Song song, BandPoses poses, double t, double beat, float dt, boolean speaks) {
        // up half a second before their part (on the lips for its first note), down a moment after
        // (under the guitar's loop they play with it: the horns stay up, a breath every other bar)
        boolean loop = SongPlayer.guitarLoop(), gasp = loop && beat % 8 > 7.35;
        // (nor with his mouth full: he takes it down to say something)
        boolean part = !speaks && (loop && !gasp || song.hornAt(t + 0.45) > 0.5F || song.hornAt(t - 0.2) > 0.5F);
        mm.horn = approach(mm.horn, part ? 1 : 0, speaks ? 0.4F : part ? 0.16F : 0.08F, dt);
        // (between their parts they are in it as much as the rest: the horns go up and down with the bar)
        float sway = (float) Math.sin(Math.PI * beat / 2), up = Math.max(smooth(mm.horn), 0.07F * (1 + (float) Math.sin(Math.PI * beat)) * (1 - smooth(mm.horn)));
        mm.lowered = 1 - up;                                                       // (and away from his face: BandHands)
        boolean blowing = (loop ? !gasp : song.hornAt(t) > 0.5F) && up > (loop ? 0.5F : 0.85F);
        int lead = song.leadAt(t);
        int n = song.noteIndex(t);
        double since = t - song.noteTime(n);
        // the high notes: the bell comes up
        float lift = loop ? 0.5F + 0.5F * (float) Math.sin(Math.PI * beat / 2) : blowing && lead > 0 ? Mth.clamp((lead - 67) / 9F, 0, 1) : 0;
        BandPoses.Arm r = poses.trumpetPlayR.lerp(poses.trumpetLiftR, lift * up);
        BandPoses.Arm l = poses.trumpetPlayL.lerp(poses.trumpetLiftL, lift * up);
        BandPoses.apply(this::bone, "r", r);
        BandPoses.apply(this::bone, "l", l);
        float horn = poses.trumpetPlay + (poses.trumpetLift - poses.trumpetPlay) * lift * up;
        CoreGeoBone tr = bone("trumpet");
        if (tr != null) BandPoses.set(tr, horn, 0, 0);
        // the valves: the note's fingering (written pitch = concert + 2), each going down fast
        int fingers = blowing && lead > 0 ? FINGERING[Math.floorMod(lead + 2, 12)] : 0;
        for (int v = 0; v < 3; v++) {
            boolean down = loop && blowing ? (LOOP_KEYS[(int) Math.floor(beat * 2) % LOOP_KEYS.length] & (1 << v)) != 0 : (fingers & (1 << v)) != 0;
            mm.valves[v] = approach(mm.valves[v], down ? 1 : 0, 0.9F, dt);
            CoreGeoBone vb = bone("valve_" + (v + 1));
            if (vb != null) vb.setPosY(vb.getPosY() - 0.6F * mm.valves[v]);
        }
        // the breath before they come in: mouth open, a lean back
        boolean before = loop ? gasp : song.hornAt(t + 0.45) > 0.5F && song.hornAt(t) < 0.5F;
        mm.breath = approach(mm.breath, before ? 1 : 0, 0.3F, dt);
        if (blowing) {
            // lips pressed into the mouthpiece, the tonguing on each attack, the cheeks puffing
            float attack = (float) Math.exp(-since / 0.07);
            float body = 0.55F + 0.45F * (float) Math.exp(-since / 0.6);
            float loud = Mth.clamp(0.45F + 0.55F * song.strumAt(t) + 0.3F * lift, 0, 1);
            float puff = up * (0.35F + 0.65F * loud * body);
            CoreGeoBone mouth = bone("mouth");
            if (mouth != null) mouth.setScaleX(0.55F);
            CoreGeoBone lip = bone("lip_low");
            if (lip != null) lip.setPosY(lip.getPosY() + 0.25F - 0.3F * attack);
            for (String c : new String[]{"cheek_r", "cheek_l"}) {
                CoreGeoBone cb = bone(c);
                if (cb == null) continue;
                cb.setScaleX(0.85F + 0.3F * puff);
                cb.setScaleY(0.85F + 0.3F * puff);
                cb.setScaleZ(0.4F + 2.2F * puff + 0.4F * attack);
            }
            rot(bone("torso"), -5 * lift - 2 * attack, 0, loop ? 8 * sway : 0);
        } else {
            mouthOpen(1.6F * mm.breath, 1F);
            rot(bone("torso"), -4 * mm.breath, 0, 0);
            // resting: swinging along, a nod on the beat
            rot(bone("torso"), 0, 0, 7 * sway * (1 - smooth(mm.horn)));
            rot(bone("body"), 4 * (float) Math.pow(1 - (beat - Math.floor(beat)), 2), 0, 0);
        }
    }

    // ------------------------------------------------------------------ the violins

    private void violin(Mem mm, Song song, BandPoses poses, double t, double beat, float dt) {
        // (under the guitar's loop: two long strokes and four short ones, the hand walking up and down the neck)
        boolean loop = SongPlayer.guitarLoop();
        double bar = beat % 4;
        mm.fiddle = approach(mm.fiddle, loop || song.fiddleAt(t + 0.3) > 0.5F || song.fiddleAt(t - 0.2) > 0.5F ? 1 : 0, 0.1F, dt);
        float f = smooth(mm.fiddle);
        float p = !loop ? song.bowAt(t) : bar < 2 ? 0.5F - 0.42F * (float) Math.cos(Math.PI * bar) : 0.36F - 0.3F * (float) Math.cos(Math.PI * 2 * bar);
        BandPoses.Arm bowArm = poses.bowAt(p);
        // (between their parts: the bow beats time, down on every beat, and they swing with the bar)
        float tap = (float) Math.pow(1 - (beat - Math.floor(beat)), 2), sway = (float) Math.sin(Math.PI * beat / 2);
        BandPoses.Arm restR = new BandPoses.Arm(-44 + 26 * tap, -20, 10, 1.2F, 0, 0, 0);
        BandPoses.Arm r = restR.lerp(bowArm, f);
        BandPoses.apply(this::bone, "r", r);
        CoreGeoBone bowBone = bone("bow");
        if (bowBone != null) BandPoses.set(bowBone, r.px(), r.py(), r.pz());
        // the left hand with the melody, a vibrato on the long notes
        int lead = song.leadAt(t);
        if (loop) mm.neck = approach(mm.neck, new float[]{0.1F, 0.45F, 0.8F, 0.45F}[(int) (beat / 2) % 4], 0.3F, dt);
        else if (lead > 0) mm.neck = approach(mm.neck, Mth.clamp((lead - 62) / 14F, 0, 1), 0.35F, dt);
        int n = song.noteIndex(t);
        double since = t - song.noteTime(n);
        // (before the first note there is none to have been since: the sine of that is no number, and his arm was gone)
        float vib = n >= 0 && since > 0.25 ? 1.6F * (float) Math.sin((t - song.noteTime(n)) * Math.PI * 2 * 6) * Mth.clamp((float) (since - 0.25) * 4, 0, 1) : 0;
        BandPoses.apply(this::bone, "l", poses.violinLow.lerp(poses.violinHigh, mm.neck).plus(0, vib * f, 0));
        CoreGeoBone vio = bone("violin");
        if (vio != null) BandPoses.set(vio, 0, 0, 0);
        mm.lowered = 1 - f;
        // into the strokes: leaning with the bow, the head tilted over the fiddle
        int dir = !loop ? song.bowDirection(t) : bar < 2 ? (bar < 1 ? 1 : -1) : bar % 1 < 0.5 ? 1 : -1;
        rot(bone("torso"), 0, 0, 7 * sway * (1 - f));
        rot(bone("torso"), 0, 0, f * (3 + 1.5F * dir * (float) Math.sin(Math.PI * Mth.clamp(p, 0, 1))));
    }

    // ------------------------------------------------------------------ the coro

    private void coro(Mem mm, Song song, BandPoses poses, double t, double beat, float dt) {
        float h = song.harmonyAt(t + 0.15);
        mm.mic = approach(mm.mic, h > 0.3F ? 1 : 0, 0.18F, dt);
        float up = smooth(mm.mic);
        BandPoses.apply(this::bone, "l", poses.micDown.lerp(poses.micUp, up));
        // the maraca on the eighths
        float shake = (float) Math.sin(Math.PI * 2 * 2 * beat);
        CoreGeoBone ar = bone("arm_r");
        if (ar != null) BandPoses.set(ar, -40 + 14 * shake, -10, 12 + 4 * (float) Math.sin(Math.PI * beat));
        float sing = Mth.clamp(song.harmonyAt(t) * up, 0, 1);
        if (sing > 0.02F) sing(song, t, sing);
        // swaying together, a step on each half bar
        rot(bone("torso"), 0, 0, 4 * (float) Math.sin(Math.PI * beat / 2));
    }

    // ------------------------------------------------------------------ helpers

    /**
     * His eyes on somebody (MariachiEntity.glance), and off him and back now and then, as eyes are; darting about when he is frightened, and hardly leaving
     * him while he listens. The living have a speck of white in a slit, the dead a light in a deep socket.
     */
    private void gaze(MariachiEntity m, Mem mm, float partial, float dt, BandState s) {
        CoreGeoBone r = bone("eye_r"), l = bone("eye_l");
        if (r == null || l == null) return;
        if (mm.state != s) { mm.state = s; mm.held = 0; }
        mm.held += dt;
        boolean fear = s == BandState.SCARED || s == BandState.DREAD || s == BandState.TAKEN || s == BandState.QUAKE || s == BandState.NERVOUS || s == BandState.ROBBED;
        boolean fixed = s == BandState.SHOCKED || s == BandState.AGAPE || s == BandState.GAZE || s == BandState.STOIC || s == BandState.GIVE || s == BandState.TIP;
        int every = fear ? 13 : 47;
        double at = (clock(m, partial) + m.getId() * 29 % 97) / every;
        int n = (int) Math.floor(at);
        float dice = roll(n, m.getId()), way = roll(n, m.getId() + 71) * 2 - 1;
        boolean off = !fixed && dice < (fear ? 0.6F : s == BandState.LISTEN || s == BandState.AWED ? 0.12F : 0.3F);
        float[] to = m.glance(m.hired() ? null : him(), partial);
        boolean dead = m.isDead();
        float x = Mth.clamp(to[0] / 32, -1, 1), y = Mth.clamp(to[1] / 26, -1, 1);
        if (off) {
            x = Math.abs(way) < 0.45F ? Math.copySign(0.8F, way) : way;
            y = roll(n, m.getId() + 13) * 0.9F - 0.45F;
        }
        // (eyes jump: two ticks and they are there)
        mm.eyeX = approach(mm.eyeX, x, 0.62F, dt);
        mm.eyeY = approach(mm.eyeY, y, 0.62F, dt);
        for (CoreGeoBone e : new CoreGeoBone[]{r, l}) {
            e.setPosX(mm.eyeX * (dead ? 1.35F : 1));
            e.setPosY(mm.eyeY * (dead ? 0.95F : 0.3F));
            float k = !dead ? 1 : fear || s == BandState.SHOCKED ? 0.78F : 1;
            e.setScaleX(k);
            e.setScaleY(k);
        }
        // in each other's arms: shut
        if (s == BandState.HUG && mm.held > 14) scale(bone("eyelids"), 1);
    }

    private static void rest(CoreGeoBone e) {
        e.setPosX(0);
        e.setPosY(0);
        e.setScaleX(1);
        e.setScaleY(1);
    }

    private static com.groid.papon.boss.PaponBossEntity him;
    private static long asked = Long.MIN_VALUE;

    /** Papon, looked for once a tick. */
    private static com.groid.papon.boss.PaponBossEntity him() {
        Minecraft mc = Minecraft.getInstance();
        long now = mc == null || mc.level == null ? Long.MIN_VALUE : mc.level.getGameTime();
        if (now == asked) return him;
        asked = now;
        return him = MuertosSky.boss();
    }

    private static float roll(int n, int seed) {
        long h = n * 0x9E3779B97F4A7C15L ^ seed * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        return ((h ^ h >>> 32) & 0xFFFF) / 65535F;
    }

    private void blink(MariachiEntity m, float partial, BandState s) {
        if (s.asleep()) return;
        int period = 70 + Math.floorMod(m.getId() * 31, 60);
        float phase = (float) ((clock(m, partial) + Math.floorMod(m.getId() * 17, period)) % period);
        if (phase < 3) scale(bone("eyelids"), 1);
    }

    // ------------------------------------------------------------------ talking

    /** ...and the shapes his mouth makes of it (Rhubarb's, as the singer's in a song and as Papon's: when, which). */
    private record Said(float[] when, char[] shape) {}
    private static final Map<String, Said> SAID = new HashMap<>();

    /** voice/band.json (tools/gen_band_voice.py): each recorded line's loudness, {@link #talkRate} a second. */
    @org.jetbrains.annotations.Nullable private static java.util.Map<String, float[]> talkEnv;
    private static float talkRate = 25;

    private static java.util.Map<String, float[]> talkEnv() {
        if (talkEnv != null) return talkEnv;
        talkEnv = new java.util.HashMap<>();
        try (java.io.InputStream in = MariachiModel.class.getResourceAsStream("/assets/papon/voice/band.json")) {
            if (in != null) {
                com.google.gson.JsonObject j = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                talkRate = j.get("rate").getAsFloat();
                for (var e : j.getAsJsonObject("lines").entrySet()) {
                    com.google.gson.JsonArray a = e.getValue().getAsJsonArray();
                    float[] env = new float[a.size()];
                    for (int i = 0; i < env.length; i++) env[i] = a.get(i).getAsFloat();
                    talkEnv.put(e.getKey(), env);
                }
                for (var e : j.getAsJsonObject("mouth").entrySet()) {
                    com.google.gson.JsonArray a = e.getValue().getAsJsonArray();
                    Said said = new Said(new float[a.size()], new char[a.size()]);
                    for (int i = 0; i < a.size(); i++) {
                        said.when[i] = a.get(i).getAsJsonArray().get(0).getAsFloat();
                        said.shape[i] = a.get(i).getAsJsonArray().get(1).getAsString().charAt(0);
                    }
                    SAID.put(e.getKey(), said);
                }
            }
        } catch (Exception ignored) {}
        return talkEnv;
    }

    /** A recorded line of his: the mouth opens with its loudness (the clip runs faster at a higher pitch), on top of the pose's. */
    private void talk(MariachiEntity m, float partial) {
        String sp = m.getSpeech();
        if (sp.isEmpty()) return;
        int sep = sp.indexOf('\u001f');
        String key = sep < 0 ? sp : sp.substring(0, sep);
        if (!key.startsWith("speech.papon.band.")) return;
        lips(key.substring("speech.papon.band.".length()), (m.speechAge() + partial) / 20F * m.voicePitch());
    }

    /** What he lets out as his soul is asked for, and as it goes (GuardianScene.CRIES): a sound of the scene's and not a line of his, so there is no bubble to go by. */
    private void cry(MariachiEntity m, float partial) {
        com.groid.papon.boss.PaponBossEntity b = m.hired() ? null : GuardianFx.boss();
        if (b == null || b.getBossState() != com.groid.papon.boss.BossState.P4_SOULS) return;
        float t = b.ticksInState() + partial - com.groid.papon.boss.GuardianScene.at("band");
        for (com.groid.papon.boss.GuardianScene.Cry c : com.groid.papon.boss.GuardianScene.CRIES)
            if (c.who() == m.getRole().ordinal() && t >= c.at()) lips(c.line(), (t - c.at()) / 20F * c.pitch());
    }

    /** His mouth, {@code sec} into a recorded line. */
    private void lips(String line, float sec) {
        float[] env = talkEnv().get(line);
        if (env == null) return;
        float at = sec * talkRate;
        int i = (int) at;
        if (i >= env.length - 1) return;
        float v = Mth.lerp(at - i, env[i], env[i + 1]);
        Said said = SAID.get(line);
        if (said == null || said.when.length == 0) {
            mouthOpen(2.2F * v, 1F - 0.12F * v);
            return;
        }
        int n = 0;
        while (n + 1 < said.when.length && said.when[n + 1] <= sec + 0.03F) n++;
        Shape now = SHAPES.getOrDefault(said.shape[n], SHAPES.get('X')), was = n == 0 ? SHAPES.get('X') : SHAPES.getOrDefault(said.shape[n - 1], SHAPES.get('X'));
        float k = smooth((sec + 0.03F - said.when[n]) / 0.07F), loud = Mth.clamp(v / 0.12F, 0, 1);
        float open = Mth.lerp(k, was.open, now.open) * (1.1F + 1.0F * v) * loud;           // (wide: it is all anybody sees of a small mouth under a big hat)
        // (what the pose has his mouth doing gives way to what he is saying)
        CoreGeoBone lip = bone("lip_low");
        if (lip != null) lip.setPosY(0);
        mouthOpen(open, Mth.lerp(k, was.width, now.width));
        scale(bone("teeth"), Mth.lerp(k, was.teeth, now.teeth) * Mth.clamp(open, 0, 1));
        scale(bone("tongue"), Mth.lerp(k, was.tongue, now.tongue) * Mth.clamp(open - 0.5F, 0, 1));
        for (String brow : new String[]{"brow_r", "brow_l"}) {
            CoreGeoBone br = bone(brow);
            if (br != null) br.setPosY(br.getPosY() + 0.7F * v);
        }
        rot(bone("body"), -3.5F * v, 0, 0);
    }

    /** Eases {@code v} toward {@code to} at {@code rate} per tick, frame-rate independent. */
    private static float approach(float v, float to, float rate, float dt) {
        return v + (to - v) * (1 - (float) Math.pow(1 - rate, dt));
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    private CoreGeoBone bone(String name) { return getAnimationProcessor().getBone(name); }

    private static void rot(CoreGeoBone b, float x, float y, float z) {
        if (b == null) return;
        b.setRotX(b.getRotX() - x * Mth.DEG_TO_RAD);
        b.setRotY(b.getRotY() - y * Mth.DEG_TO_RAD);
        b.setRotZ(b.getRotZ() + z * Mth.DEG_TO_RAD);
    }

    private static void add(CoreGeoBone b, float rx, float ry, float rz, float px, float py, float pz) {
        if (b == null) return;
        rot(b, rx, ry, rz);
        b.setPosX(b.getPosX() + px);
        b.setPosY(b.getPosY() + py);
        b.setPosZ(b.getPosZ() + pz);
    }

    private static void scale(CoreGeoBone b, float k) {
        if (b == null) return;
        b.setScaleX(k);
        b.setScaleY(k);
        b.setScaleZ(k);
    }
}
