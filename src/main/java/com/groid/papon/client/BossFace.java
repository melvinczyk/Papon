package com.groid.papon.client;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.GodScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

import java.util.HashMap;
import java.util.Map;

/**
 * Chef Papon's face (the rig is gen_vendor.face_rig), laid over his animations every frame by
 * {@link BossModel}:
 *
 *   talking   phase two, a line in his cloned voice (boss/VoiceLines): the lips follow its Rhubarb mouth
 *             shapes (the mariachi singer's, MariachiModel) eased into one another and opened as wide as
 *             he is loud; his brows jump on the high notes and the stressed syllables, and he nods into
 *             them; the line's mood sets his eyes, brows and the corners of his mouth
 *   silent    in phase two a mood from what he is doing (pained on his knee, blissful under the salt,
 *             smouldering through the aura farm, with a wink, fuming at the band); in phase one only
 *             the drunk eyelids
 *   always    a blink every few seconds
 *
 * Expressions are eased (a fraction a frame, by real time), so moods melt into each other. Angles are in
 * the animation files' convention (rotation X and Y flipped as GeckoLib loads them, Z as is): a brow's
 * tilt is + for a scowl (inner end down), - for worry (inner end up).
 */
public final class BossFace {
    private BossFace() {}

    /** Rhubarb's shapes: how open (px), how wide, teeth, tongue (as MariachiModel). */
    private record Shape(float open, float width, float teeth, float tongue) {}

    private static final Map<Character, Shape> SHAPES = new HashMap<>();

    static {
        SHAPES.put('X', new Shape(0F, 1.0F, 0, 0));
        SHAPES.put('A', new Shape(0F, 0.9F, 0, 0));
        SHAPES.put('B', new Shape(0.9F, 1.06F, 1, 0));
        SHAPES.put('C', new Shape(1.6F, 1.04F, 1, 0));
        SHAPES.put('D', new Shape(2.3F, 1.12F, 1, 0.4F));
        SHAPES.put('E', new Shape(1.7F, 0.78F, 0, 0));
        SHAPES.put('F', new Shape(1.1F, 0.6F, 0, 0));
        SHAPES.put('G', new Shape(0.8F, 1.0F, 1, 0));
        SHAPES.put('H', new Shape(1.6F, 0.95F, 1, 1));
    }

    /** The lips at one moment of a recorded line: how open (px), how wide, teeth, tongue. */
    record Lips(float open, float width, float teeth, float tongue) {}

    static Lips lips(VoiceLines.Line line, double t) {
        Shape sh = SHAPES.getOrDefault(line.mouthAt(t), SHAPES.get('X')), was = SHAPES.getOrDefault(line.mouthBefore(t), SHAPES.get('X'));
        float e = (float) Mth.clamp(line.mouthSince(t) / 0.06, 0, 1);
        e = e * e * (3 - 2 * e);
        float loud = line.envAt(t), open = Mth.lerp(e, was.open, sh.open) * (0.55F + 0.7F * loud);
        if (loud < 0.04F) open *= loud / 0.04F;
        return new Lips(open, Mth.lerp(e, was.width, sh.width), Mth.lerp(e, was.teeth, sh.teeth), Mth.lerp(e, was.tongue, sh.tongue));
    }

    /** The mouth's bones (gen_vendor.face_rig, gen_band.mouth_rig: the same names), {@code open} px. */
    static void mouth(AnimationProcessor<?> anim, float open, float width, float teeth, float tongue) {
        CoreGeoBone lip = anim.getBone("lip_low");
        if (lip != null) lip.setPosY(-open);
        CoreGeoBone in = anim.getBone("mouth_in");
        if (in != null) in.setScaleY(Math.max(0.001F, open - 0.2F));
        scale(anim.getBone("teeth"), teeth * Mth.clamp(open, 0, 1));
        scale(anim.getBone("tongue"), tongue * Mth.clamp(open - 0.5F, 0, 1));
        CoreGeoBone mouth = anim.getBone("mouth");
        if (mouth != null) mouth.setScaleX(width);
    }

    /**
     * A look: eyelids (0 open .. 1 the eye covered) right / left; the corners of the mouth (px, + up);
     * brows lifted (px) right / left and tilted (deg); how wide the mouth opens and how wide it stretches;
     * his whole head (body) tilted to one side (deg); a bead of sweat.
     */
    private record Look(float lidR, float lidL, float cornerR, float cornerL, float browR, float browL, float tilt,
                        float open, float width, float lean, float sweat, float eyes, float aside, float down) {
        Look(float lidR, float lidL, float cornerR, float cornerL, float browR, float browL, float tilt, float open, float width,
             float lean, float sweat) {
            this(lidR, lidL, cornerR, cornerL, browR, browL, tilt, open, width, lean, sweat, 1, 0, 0);
        }

        /** The same look with its eyes: how open (1 as painted, 2 wide with shock, 0.6 narrowed), a glance aside (px), down (px). */
        Look eyes(float eyes, float aside, float down) {
            return new Look(lidR, lidL, cornerR, cornerL, browR, browL, tilt, open, width, lean, sweat, eyes, aside, down);
        }
    }

    private static final Look NEUTRAL = new Look(0, 0, 0, 0, 0, 0, 0, 1, 1, 0, 0);
    private static final Map<String, Look> MOODS = new HashMap<>();

    static {
        MOODS.put("warm", new Look(0.2F, 0.2F, 0.6F, 0.6F, 0.5F, 0.5F, -5, 1, 1.04F, 3, 0).eyes(1.15F, 0, 0));
        MOODS.put("smug", new Look(0.45F, 0.35F, 0.9F, 0.15F, 0F, 1.0F, 0, 0.95F, 1, -4, 0).eyes(0.8F, 0.6F, 0));
        MOODS.put("sly", new Look(0.4F, 0.4F, 0.7F, 0.3F, 0.2F, 0.4F, 6, 1, 1, 4, 0).eyes(0.75F, 0.9F, 0));
        MOODS.put("angry", new Look(0.05F, 0.05F, -0.6F, -0.6F, 0, 0, 14, 1.15F, 1.05F, 0, 0).eyes(0.7F, 0, 0));
        MOODS.put("shout", new Look(0, 0, -0.2F, -0.2F, 1.2F, 1.2F, 6, 1.3F, 1.1F, 0, 0).eyes(1.8F, 0, 0));
        MOODS.put("pained", new Look(0.5F, 0.6F, -0.6F, -0.4F, 0.6F, 0.6F, -14, 0.9F, 1, -3, 1).eyes(0.8F, 0, 0.5F));
        MOODS.put("surprised", new Look(0, 0, -0.3F, -0.3F, 1.4F, 1.4F, -6, 1.1F, 0.95F, 0, 0).eyes(2.0F, 0, 0));
        MOODS.put("sad", new Look(0.55F, 0.55F, -0.8F, -0.8F, 0.4F, 0.4F, -16, 0.8F, 0.95F, 2, 0).eyes(0.9F, 0, 0.8F));
        MOODS.put("drunk", new Look(0.6F, 0.35F, 0.4F, -0.3F, 0.3F, 0.8F, 0, 1.05F, 1, 0, 0).eyes(0.9F, 0, 0.3F));
        MOODS.put("bliss", new Look(1.0F, 1.0F, 0.7F, 0.7F, 0.8F, 0.8F, -6, 1, 1, 2, 0));
        MOODS.put("smoulder", new Look(0.5F, 0.45F, 0.8F, 0.2F, 0.1F, 0.9F, 2, 1, 1, -5, 0).eyes(0.85F, 0.7F, 0));
        // phase three: singing his heart out in the spotlight (lids low, brows up and pleading, eyes to the sky)
        MOODS.put("croon", new Look(0.55F, 0.55F, 0.25F, 0.25F, 1.0F, 1.0F, -10, 1.25F, 1, 3, 0).eyes(0.9F, 0, -0.4F));
        // ...and cold fury: still, narrow, the mouth a flat line
        MOODS.put("cold", new Look(0.3F, 0.3F, -0.3F, -0.3F, -0.2F, -0.2F, 10, 0.8F, 1, 0, 0).eyes(0.6F, 0, 0));
        // the evil smile (Ascended Papon): a wide grin, the corners right up, brows down hard in a V, eyes narrowed
        MOODS.put("evil", new Look(0.45F, 0.45F, 1.4F, 1.4F, -0.7F, -0.7F, 12, 0.7F, 1.12F, 0, 0).eyes(0.65F, 0, 0.2F));
        MOODS.put("contempt", new Look(0.35F, 0.15F, -0.2F, 0.4F, -0.4F, 0.6F, 6, 0.9F, 1, -2, 0).eyes(0.7F, 0.4F, 0));
    }

    static {
        // the truck (tools/fight_board.py LOOKS, approved as they are)
        MOODS.put("smile", new Look(0.35F, 0.35F, 0.9F, 0.9F, 0.8F, 0.8F, -6, 1, 1, 0, 0));
        MOODS.put("halfdrop", new Look(0.1F, 0.1F, -0.5F, 0.9F, 0.2F, 0.8F, 0, 1, 1, 0, 0).eyes(1.1F, 0, 0));
        MOODS.put("blank", new Look(0.15F, 0.15F, -0.4F, -0.4F, -0.2F, -0.2F, 4, 1, 1, 0, 0).eyes(0.9F, 0, 0));
        MOODS.put("sweet", new Look(0.45F, 0.45F, 1.3F, 1.3F, 1.3F, 1.3F, -12, 1, 1, 0, 0).eyes(0.9F, 0, 0));
        MOODS.put("glare", new Look(0.4F, 0.4F, -0.8F, -0.8F, -0.3F, -0.3F, 18, 1, 1, 0, 0).eyes(0.6F, 0, 0));
        MOODS.put("furious", new Look(0, 0, -0.4F, -0.4F, 0.6F, 0.6F, 20, 1.3F, 1.25F, 0, 0).eyes(1.5F, 0, 0));
        MOODS.put("proud", new Look(0.3F, 0.3F, 1.2F, 1.2F, 0.2F, 1.4F, 6, 1.2F, 1.15F, 0, 0));
        MOODS.put("frozen", new Look(0, 0, 1.2F, 1.2F, 0.2F, 1.4F, 6, 1, 1.15F, 0, 1).eyes(1.2F, 0, 0));
        MOODS.put("well", new Look(0.45F, 0.2F, -0.2F, 0.3F, -0.2F, 1.3F, 0, 0.8F, 0.85F, 0, 1).eyes(0.9F, 0, 0));
        // the tequila: eyes out on stalks as it goes down; one eye shut on the empty bottle; shouting with half his face
        MOODS.put("gulp", new Look(0, 0, 0, 0, 1.4F, 1.4F, -8, 1, 0.8F, 0, 1).eyes(2.0F, 0, -0.3F));
        MOODS.put("puzzled", new Look(0.95F, 0.05F, -0.3F, 0.2F, -0.4F, 1.4F, 0, 0.9F, 0.9F, 3, 0).eyes(1.1F, 0, 0));
        // scene 3 (2026-12-24). He owns the place, and he knows it: his lids low, one brow up, half a smile. One eye open; the rose in his teeth; the look that does it
        MOODS.put("aura", new Look(0.48F, 0.42F, 0.95F, 0.35F, 0F, 0.95F, 3, 1, 1.02F, -4, 0).eyes(0.85F, 0, 0));
        MOODS.put("tut", new Look(0.5F, 0.3F, -0.35F, 0.45F, -0.3F, 0.8F, 6, 1.1F, 1.05F, 0, 0).eyes(0.8F, 0, 0));
        MOODS.put("serene", new Look(1, 1, 0.6F, 0.6F, 0.3F, 0.3F, -2, 1, 1, 0, 0));
        MOODS.put("peek", new Look(1.0F, 0.2F, 0.2F, 0.9F, 0, 1.3F, 0, 1, 1, 2, 0).eyes(0.95F, 0, 0));
        MOODS.put("teeth", new Look(0.5F, 0.4F, 1.2F, 1.3F, 0F, 1.0F, 5, 1, 1.22F, 0, 0).eyes(0.85F, 0, 0));
        MOODS.put("charm", new Look(0.4F, 0.35F, 0.3F, 1.5F, 0.1F, 1.3F, 0, 1, 1.05F, -4, 0).eyes(0.85F, 0, 0));
        MOODS.put("adored", new Look(0.75F, 0.75F, 1.2F, 1.2F, 0.5F, 0.5F, 0, 1.1F, 1.08F, 0, 0).eyes(0.8F, 0, 0));
        MOODS.put("you", new Look(0.3F, 0.3F, 0.8F, 1.3F, -0.8F, 0.4F, 18, 1, 1.05F, 0, 0).eyes(0.8F, 0, 0));
        // the knockdown (2026-12-24): nothing in it at all, and it is looking at you
        MOODS.put("stare", new Look(0.1F, 0.1F, -0.25F, -0.25F, -0.6F, -0.6F, 13, 0.95F, 1, 0, 0).eyes(0.95F, 0, 0));
        // the arrival (2026-12-24): the smile he asked them with, still on, and nobody behind it
        MOODS.put("frozen_smile", new Look(0.12F, 0.12F, 1.3F, 1.3F, 0.5F, 0.5F, -2, 1, 1.1F, 0, 0).eyes(1.05F, 0, 0));
        // scene 5 (2026-12-24): getting up off the sand with his teeth together; a light on his face he has waited ten thousand years for
        MOODS.put("strain", new Look(0.6F, 0.5F, -0.3F, -0.3F, -0.4F, -0.4F, 10, 1.1F, 1.08F, 0, 0).eyes(0.7F, 0, 0));
        // scene 3 (2026-12-24, the user: "he looks bored, his eyes are not open"): the time of his life; all of it; and what he thinks of her
        MOODS.put("thrill", new Look(0.04F, 0.04F, 1.35F, 1.35F, 1.4F, 1.6F, -3, 1.2F, 1.2F, 0, 0).eyes(1.55F, 0, 0));
        MOODS.put("wild", new Look(0, 0, 1.5F, 1.5F, 2.2F, 2.2F, -5, 1.45F, 1.3F, 0, 0).eyes(2.1F, 0, 0));
        MOODS.put("smirk", new Look(0.36F, 0.08F, 0.15F, 1.5F, 0F, 1.7F, 2, 1, 1.02F, -5, 0).eyes(1.05F, 0, 0));
        MOODS.put("wonder", new Look(0.12F, 0.12F, 0.5F, 0.5F, 0.9F, 0.9F, -10, 1, 0.98F, 0, 0).eyes(1.25F, 0, 0));
        MOODS.put("tipsy", new Look(0.5F, 0.1F, -0.6F, 0.1F, -0.2F, 1.0F, 16, 1.3F, 1.2F, 0, 0).eyes(1.2F, 0, 0));
        MOODS.put("outraged", new Look(0, 0, -1.0F, -1.0F, -0.2F, -0.2F, 24, 1.3F, 1.35F, 0, 0).eyes(1.7F, 0, 0));      // "Do you even know who I AM?!": nothing in it smiles
        // his death (2026-12-25; tools/death_board.py LOOKS)
        MOODS.put("hurt", new Look(0.6F, 0.3F, -0.3F, -0.3F, 0.4F, 0.4F, -10F, 1.0F, 0.8F, 0F, 0F).eyes(0.8F, 0F, 0.5F));
        MOODS.put("knows", new Look(0.35F, 0F, -0.9F, -0.9F, 1.0F, 1.0F, -18F, 1.0F, 0.9F, 0F, 0F).eyes(1.0F, 0F, 0.3F));
        MOODS.put("terror", new Look(0.2F, 0F, -1.2F, -1.2F, 1.6F, 1.6F, -22F, 1.25F, 1.0F, 0F, 0F).eyes(1.7F, 0F, 0F));
        MOODS.put("over", new Look(0.5F, 0.4F, -0.45F, -0.45F, 1.0F, 1.0F, -20F, 1.0F, 0.85F, 0F, 0F).eyes(0.85F, 0F, 0.4F));
        MOODS.put("dear", new Look(0.42F, 0.3F, 0.8F, 1.1F, 1.1F, 1.1F, -14F, 1.0F, 1.0F, 0F, 0F).eyes(0.95F, 0F, 0F));
        // (it is true, and he smiles: the whole width of him)
        MOODS.put("itis", new Look(0.36F, 0.22F, 2.1F, 2.1F, 1.1F, 1.1F, -12F, 1.0F, 1.28F, 0F, 0F).eyes(1.0F, 0F, 0F));
        MOODS.put("proudest", new Look(0.45F, 0.28F, 1.3F, 1.3F, 1.2F, 1.2F, -12F, 1.0F, 1.1F, 0F, 0F).eyes(0.95F, 0F, 0F));
        MOODS.put("wink_you", new Look(1F, 0.1F, 0.6F, 1.6F, -0.1F, 1.7F, -4F, 1.0F, 1.1F, 0F, 0F).eyes(1.0F, 0F, 0F));
        MOODS.put("hears", new Look(1F, 1F, 1.0F, 1.0F, 1.1F, 1.1F, -12F, 1.0F, 1.0F, 0F, 0F).eyes(0.9F, 0F, 0F));
        MOODS.put("huh", new Look(0.5F, 0F, 0.2F, 1.2F, 0.1F, 1.8F, 0F, 1.0F, 0.85F, 0F, 0F).eyes(1.0F, 0F, 0F));
        MOODS.put("manager", new Look(0, 0, 0.2F, 0.2F, 0.3F, 0.3F, 20, 1.35F, 1.35F, 0, 0).eyes(1.6F, 0, 0));
    }

    /** What his face is doing now, per boss (eased toward the look he should have). */
    private static final class Face {
        float lidR, lidL, cornerR, cornerL, browR, browL, tilt, open = 1, width = 1, lean, sweat;
        float eyes = 1, aside, down;            // the mood's eyes, eased
        float eyeX, eyeY;                       // where they are now (px in the socket)
        int dartUntil, nextDart = 40;           // a glance away and back now and then
        float dartX, dartY;
        int asideSign = 1;
        double last = Double.NaN;
        float mouth;            // the eased mouth opening, px (after the line ends it closes softly)
        /** Per bone channel: the value it was left at and what was added to get there (see {@link #add}). */
        final Map<String, float[]> added = new HashMap<>();
    }

    private enum Ch { POS_Y, ROT_X, ROT_Y, ROT_Z }

    /**
     * Adds {@code amount} to a channel of a bone the animations also move. GeckoLib only resets a bone
     * that no animation keys when nothing touched it that frame, and setting it counts as touching it, so
     * a plain addition would pile up frame after frame: if the bone still holds what it was left at, the
     * last addition is taken off first; if the animation wrote it since, it is added to that.
     */
    private static void add(Face f, CoreGeoBone b, Ch ch, float amount) {
        if (b == null) return;
        String key = b.getName() + ch;
        float cur = switch (ch) {
            case POS_Y -> b.getPosY();
            case ROT_X -> b.getRotX();
            case ROT_Y -> b.getRotY();
            case ROT_Z -> b.getRotZ();
        };
        float[] was = f.added.get(key);
        float base = was != null && Math.abs(cur - was[0]) < 1e-5F ? cur - was[1] : cur;
        float v = base + amount;
        switch (ch) {
            case POS_Y -> b.setPosY(v);
            case ROT_X -> b.setRotX(v);
            case ROT_Y -> b.setRotY(v);
            case ROT_Z -> b.setRotZ(v);
        }
        f.added.put(key, new float[]{v, amount});
    }

    private static final Map<Integer, Face> FACES = new HashMap<>();

    public static void apply(AnimationProcessor<PaponBossEntity> anim, PaponBossEntity boss, float partial) {
        Face f = FACES.computeIfAbsent(boss.getId(), k -> new Face());
        if (FACES.size() > 16) FACES.keySet().removeIf(id -> id != boss.getId());
        // (everything stops, his eyelids too: boss/DeathScene)
        double now = boss.tickCount + partial - (boss.getBossState().theEnd() ? DeathFx.lag(boss.position(), partial) : 0);
        float dt = Double.isNaN(f.last) ? 1F : (float) Mth.clamp(now - f.last, 0, 4);
        f.last = now;

        VoiceLines.Line line = boss.talking();
        double t = line == null ? -1 : boss.talkTime(partial);
        boolean saying = line != null && t >= 0 && t <= line.length() + 0.1;

        String truck = truckLook(boss);
        Look want = truck != null ? MOODS.get(truck) : saying ? MOODS.getOrDefault(line.mood(), NEUTRAL) : silentLook(boss);
        // at the truck his smile goes slowly, half at a time; everything else there snaps
        float k = 1F - (float) Math.exp(-dt * ("halfdrop".equals(truck) || "blank".equals(truck) ? 0.22F : truck != null ? 0.9F : 0.45F));
        f.lidR += (want.lidR - f.lidR) * k;
        f.lidL += (want.lidL - f.lidL) * k;
        f.cornerR += (want.cornerR - f.cornerR) * k;
        f.cornerL += (want.cornerL - f.cornerL) * k;
        f.browR += (want.browR - f.browR) * k;
        f.browL += (want.browL - f.browL) * k;
        f.tilt += (want.tilt - f.tilt) * k;
        f.open += (want.open - f.open) * k;
        f.width += (want.width - f.width) * k;
        f.lean += (want.lean - f.lean) * k;
        f.sweat += (want.sweat - f.sweat) * k;
        f.eyes += (want.eyes - f.eyes) * k;
        f.aside += (want.aside - f.aside) * k * 0.5F;
        f.down += (want.down - f.down) * k;

        // ---- the mouth
        float open = 0, width = 1, teeth = 0, tongue = 0, pitch = 0, accent = 0, loud = 0;
        if (saying) {
            Lips l = lips(line, t);
            loud = line.envAt(t);
            open = l.open * f.open;
            width = l.width;
            teeth = l.teeth;
            tongue = l.tongue;
            pitch = line.pitchAt(t);
            accent = line.accentAt(t);
        }
        // phase three's serenade: he sings the song's opening (the record's own voice), on the song's mouth shapes
        double song = boss.serenadeTime(partial);
        com.groid.papon.boss.Song ps = Double.isNaN(song) ? null : com.groid.papon.boss.Song.get(com.groid.papon.boss.Song.PARA_SIEMPRE);
        if (!saying && ps != null && song >= 0 && ps.voiceAt(song) > 0.02F) {
            Shape sh = SHAPES.getOrDefault(ps.mouthAt(song), SHAPES.get('X'));
            Shape was = SHAPES.getOrDefault(ps.mouthBefore(song), SHAPES.get('X'));
            float e = (float) Mth.clamp(ps.mouthSince(song) / 0.07, 0, 1);
            e = e * e * (3 - 2 * e);
            loud = ps.voiceAt(song);
            open = Mth.lerp(e, was.open, sh.open) * (0.6F + 0.8F * loud) * f.open;
            if (loud < 0.05F) open *= loud / 0.05F;
            width = Mth.lerp(e, was.width, sh.width);
            teeth = Mth.lerp(e, was.teeth, sh.teeth);
            tongue = Mth.lerp(e, was.tongue, sh.tongue);
            pitch = ps.pitchAt(song);
            accent = Math.max(0, loud - 0.6F);
        }
        float ajar = truck == null ? 0 : REST.getOrDefault(truck, REST_3.getOrDefault(truck, 0F));
        if (open < ajar) {
            open = ajar;
            teeth = 1;
            tongue = 0.5F;
        }
        // never more than 2.6 px (past that the lower lip would sink behind his apron)
        open = Math.min(open, 2.6F);
        f.mouth += (open - f.mouth) * (open > f.mouth ? 1F : 1F - (float) Math.exp(-dt * 1.4F));
        open = f.mouth;
        width *= f.width;
        mouth(anim, open, width, teeth, tongue);
        // a smile lifts the corners off the line (and a little out); a scowl drops them, more as he opens up
        corner(anim.getBone("mouth_corner_r"), f.cornerR, open, -1);
        corner(anim.getBone("mouth_corner_l"), f.cornerL, open, 1);

        // ---- the eyes: the mood's lids, a blink now and then (a wink in the aura farm)
        float blink = "glare".equals(truck) || "frozen".equals(truck) || "blank".equals(truck) || "bedroom".equals(truck) || "charm".equals(truck) || "peek".equals(truck) || "wild".equals(truck) || "smirk".equals(truck) ? 0 : blink(boss, now);     // he does not blink
        float wink = wink(boss, partial);
        lid(anim.getBone("lid_r"), Math.max(f.lidR, blink));
        lid(anim.getBone("lid_l"), Math.max(f.lidL, Math.max(blink, wink)));

        // ---- where he looks: at you (the camera), with a glance aside for a sly look, a dart away now and then
        eyes(anim, f, boss, partial, saying, accent);

        // ---- the brows: the mood, up on the high notes, a pop on the stressed syllables
        float lift = (Mth.clamp(pitch / 6F, -0.3F, 1F) * Math.min(1F, loud * 2) + accent * 0.5F) + waggle(boss, partial);
        brow(f, anim.getBone("brow_r"), f.browR + lift, f.tilt);
        brow(f, anim.getBone("brow_l"), f.browL + lift, -f.tilt);

        // ---- the head (his whole body): leaning into the line, a nod on each stress, tilted by the mood
        CoreGeoBone body = anim.getBone("body");
        float nod = accent * 4F + (saying ? loud * 1.5F : 0);
        add(f, body, Ch.ROT_X, -nod * Mth.DEG_TO_RAD);          // + nod in the files' convention: forward
        add(f, body, Ch.ROT_Z, f.lean * Mth.DEG_TO_RAD);
        if (boss.getBossState().host() || boss.getBossState().stall()) add(f, body, Ch.ROT_Y, HostPapon.turn(boss, dt) * Mth.DEG_TO_RAD);
        if (truck != null) disguise(anim, f, boss, open);
        if (f.sweat > 0.5F && !boss.getBossState().theEnd()) scale(anim.getBone("sweat"), 1);
        // the apron: torn off in P2_TALK (its animation flings it), gone for the rest of phase two
        BossState st = boss.getBossState();
        if (st != BossState.P2_TALK) apron(anim, !boss.isPhaseTwo() || st == BossState.P2_KNEEL);
    }

    /**
     * On him, where it belongs, or gone. Said every frame: only P2_TALK's animation keys this bone, and every Papon of this model shares it,
     * so one who had torn his off left the next fight's (and his own echoes) without.
     */
    static void apron(AnimationProcessor<?> anim, boolean worn) {
        CoreGeoBone b = anim.getBone("apron");
        if (b == null) return;
        var rest = b.getInitialSnapshot();
        b.setPosX(rest.getOffsetX());
        b.setPosY(rest.getOffsetY());
        b.setPosZ(rest.getOffsetZ());
        b.setRotX(rest.getRotX());
        b.setRotY(rest.getRotY());
        b.setRotZ(rest.getRotZ());
        scale(b, worn ? 1 : 0);
    }

    /**
     * The eyes move about in their sockets (1 px either way, 0.6 up or down): onto whoever is looking at him
     * (the camera, so in a cutscene he plays to it), plus the mood's glance aside (a side-eye, alternating
     * sides) or down, and every 2-4 s a quick dart somewhere else and back. Wide or narrowed by the mood,
     * wider for a moment on a stressed word.
     */
    private static void eyes(AnimationProcessor<PaponBossEntity> anim, Face f, PaponBossEntity boss, float partial, boolean saying,
                             float accent) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.world.phys.Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        float yaw = Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot) * Mth.DEG_TO_RAD;
        double dx = cam.x - Mth.lerp(partial, boss.xo, boss.getX()), dz = cam.z - Mth.lerp(partial, boss.zo, boss.getZ());
        double dy = cam.y - (Mth.lerp(partial, boss.yo, boss.getY()) + boss.getBbHeight() * 0.75);
        double fwd = -dx * Mth.sin(yaw) + dz * Mth.cos(yaw);
        double left = dx * Mth.cos(yaw) + dz * Mth.sin(yaw);          // toward his left (the model's +x)
        float tx = (float) Mth.clamp(Math.atan2(left, Math.max(0.3, fwd)) / 0.9, -1, 1) * EYE_SIDE;
        float ty = (float) Mth.clamp(Math.atan2(dy, Math.max(0.5, Math.hypot(fwd, left))) / 0.8, -0.6, 0.6);
        if (fwd < 0) tx = 0;                                           // behind him: eyes front
        int now = boss.tickCount;
        if (now >= f.nextDart) {
            f.dartUntil = now + 5 + Math.floorMod(now * 7 + boss.getId(), 9);
            f.dartX = ((now * 13 + boss.getId()) % 3 - 1) * 1.0F;
            f.dartY = ((now * 5) % 3 - 1) * 0.4F;
            f.nextDart = now + (saying ? 70 : 40) + Math.floorMod(now * 31 + boss.getId() * 17, 50);
            if (f.aside > 0.2F && Math.floorMod(now, 2) == 0) f.asideSign = -f.asideSign;
        }
        float wantX = tx + f.aside * f.asideSign, wantY = ty * 0.6F - f.down;
        if (now < f.dartUntil) {
            wantX = f.dartX;
            wantY = f.dartY;
        }
        boolean farm = boss.inColiseum() && (AuraScene.on(boss.getBossState()) || GodScene.on(boss.getBossState()) || TALE.containsKey(boss.getBossState()) || GUARDIAN.containsKey(boss.getBossState()) || END.containsKey(boss.getBossState()));
        farm |= boss.getBossState() == BossState.P6_OPEN || com.groid.papon.boss.SaltScene.on(boss.getBossState()) || boss.inColiseum() && com.groid.papon.boss.WakeScene.on(boss.getBossState());
        if (farm || boss.getBossState() == BossState.TRUCK || boss.getBossState() == BossState.CHUG) {
            float[] at = farm ? auraEyes(boss, tx, ty) : boss.getBossState() == BossState.TRUCK ? truckEyes(boss, tx, ty) : tequilaEyes(boss);
            wantX = at[0];
            wantY = at[1];
            f.dartUntil = now;
        }
        if (boss.getBossState().host() || boss.getBossState().stall()) {
            float[] at = HostPapon.eyes(boss);
            if (at != null) {
                wantX = at[0];
                wantY = at[1];
                f.dartUntil = now;
            }
        }
        float k = now < f.dartUntil || Math.abs(wantX - f.eyeX) > 0.6F ? 0.7F : 0.25F;   // a saccade snaps, pursuit glides
        f.eyeX += (Mth.clamp(wantX, -1, 1) - f.eyeX) * k;
        f.eyeY += (Mth.clamp(wantY, -0.6F, 0.6F) - f.eyeY) * k;
        float open = f.eyes * (1 + 0.25F * accent);
        for (String n : new String[]{"eye_r", "eye_l"}) {
            CoreGeoBone e = anim.getBone(n);
            if (e == null) continue;
            float cross = boss.getBossState() == BossState.CHUG ? drunkEyes(boss, partial, n.equals("eye_r")) : 0;
            e.setPosX(Mth.clamp(f.eyeX + cross, -1, 1));
            e.setPosY(f.eyeY);
            e.setScaleY(Mth.clamp(open, 0.4F, 2.2F));
            e.setScaleX(open > 1.4F ? 1.12F : 1F);
        }
    }

    // ------------------------------------------------------------------ the unmasking at the truck (BossState.TRUCK)

    /** How far his mouth stays open in a look, words or not (px). */
    private static final Map<String, Float> REST = Map.of("sweet", 0.5F, "furious", 2.6F, "proud", 1.2F, "frozen", 0.6F, "manager", 1.3F);
    /** ...and in scene 3. */
    private static final Map<String, Float> REST_3 = Map.of("teeth", 0.85F, "thrill", 1.0F, "wild", 2.0F, "hurt", 0.9F, "knows", 0.7F, "terror", 2.2F, "over", 0.35F, "dear", 0.4F, "proudest", 0.7F, "huh", 0.4F);

    /** His face in every shot of it, as approved on the storyboard (tools/fight_board.py LOOKS), or null anywhere else. */
    private static String truckLook(PaponBossEntity boss) {
        int t = boss.ticksInState();
        if (boss.getBossState() == BossState.ROAR) return t < 34 ? "furious" : null;
        if (boss.getBossState() == BossState.WEAK) return t < 5 ? "glare" : t < 15 ? "smug" : "smirk";
        if (boss.getBossState() == BossState.REMATCH) return t < 26 ? "glare" : "proud";
        if (boss.getBossState() == BossState.CHUG) {
            // rage; manners; and gone again; the bottle; whatever is left of him
            String look = "glare";
            for (String[] at : new String[][]{{"reach", "blank"}, {"out", "proud"}, {"offer", "sweet"}, {"eyes", "halfdrop"}, {"wide", "furious"}, {"bottle", "manager"}, {"up", "gulp"}, {"empty", "puzzled"}, {"toss", "drunk"},
                    {"lives", "tipsy"}, {"look", "puzzled"}}) if (t >= VoiceLines.beat("tequila." + at[0], Integer.MAX_VALUE)) look = at[1];
            return look;
        }
        if (boss.getBossState() == BossState.P6_OPEN) return look(SHOP.miens, SHOP.clock, null, t);
        if (boss.getBossState().host() || boss.getBossState().stall()) return HostPapon.look(boss, t);
        if (com.groid.papon.boss.SaltScene.on(boss.getBossState())) return look(SALT, "salt.", null, (int) com.groid.papon.boss.SaltScene.clock(boss.getBossState(), t));
        if (boss.inColiseum()) {
            if (com.groid.papon.boss.WakeScene.on(boss.getBossState())) return look(CALL, "call.", null, (int) com.groid.papon.boss.WakeScene.clock(boss.getBossState(), t));
            if (AuraScene.on(boss.getBossState())) {
                t = (int) AuraScene.clock(boss.getBossState(), t);
                return look(SORRY, "apology.", look(FARM, "aura.", null, t), t);
            }
            God g = scene(boss.getBossState());
            if (g != null) return look(g.miens, g.clock, null, t);
        }
        if (boss.getBossState() != BossState.TRUCK) return null;
        String look = "smile";
        for (String[] at : new String[][]{{"half", "halfdrop"}, {"blank", "blank"}, {"lean", "sweet"}, {"line", "blank"}, {"eyes", "glare"}, {"fraud", "furious"},
                {"counter", "outraged"}, {"frozen", "frozen"}, {"down", "well"}, {"up", "manager"}}) {
            if (t >= VoiceLines.beat("truck." + at[0], Integer.MAX_VALUE)) look = at[1];
        }
        return look;
    }

    /** Scene 3's faces: {the beat, a few ticks on from it, the look, where his eyes are: side (+ his left) and up, or neither: on us}. */
    private record Mien(String beat, int after, String look, float side, float up) {
        Mien(String beat, int after, String look) { this(beat, after, look, Float.NaN, 0); }
    }

    private static final Mien[] SORRY = {new Mien("line", -46, "aura"), new Mien("line", 0, "warm"), new Mien("poor", 2, "tut", 1, 0.1F), new Mien("poor", 20, "tut"), new Mien("guest", 0, "warm"), new Mien("guest", 26, "smug")};
    private static final Mien[] FARM = {new Mien("drop", -20, "smirk", 0, 0.5F), new Mien("drop", -2, "wild", 0, 0.5F), new Mien("drop", 26, "thrill", 0, 0.4F), new Mien("ear", -4, "thrill", 0.9F, 0.4F), new Mien("listen", 20, "thrill"),
            new Mien("circle", -2, "thrill", 0, 0.4F), new Mien("circle", 26, "wild", 0, 0.4F), new Mien("sea", 14, "thrill", 0, 0.3F), new Mien("ole", -2, "wild", 0, 0.4F), new Mien("ole", 18, "thrill", 0, 0.4F),
            new Mien("gather", -2, "thrill"), new Mien("gather", 10, "thrill", 0, 0.3F), new Mien("wild", 0, "thrill"), new Mien("boom", -5, "wild", 0, 0.5F), new Mien("sky", 6, "thrill", 0, 0.5F),
            new Mien("solo", 4, "thrill", 0, 0.4F), new Mien("smirk", -4, "wonder", 0, 0.5F), new Mien("smirk", 7, "smirk", 0, 0.4F), new Mien("land", -9, "teeth", 0, 0.4F), new Mien("take", 1, "smirk", 0, 0.4F),
            new Mien("toss", 2, "charm", 0, 0.5F), new Mien("catch", 6, "smug", 0, 0.4F), new Mien("where", -2, "aura"), new Mien("where", 3, "charm"), new Mien("where", 29, "evil")};

    /** The knockdown's (boss/SaltScene): it hurts for as long as it takes to look at his own hand. Then he likes it; and when he has had his joke, there is nothing in his face at all. */
    private static final Mien[] SALT = {new Mien("knee", -18, "surprised", 0, 0.3F), new Mien("knee", -7, "strain", 0, 0.1F), new Mien("knee", 0, "strain", 0, -0.6F), new Mien("kneel_end", -3, "blank", 0.7F, -0.5F), new Mien("bleed", -5, "smirk", 0.6F, -0.3F),
            new Mien("bleed", 9, "smirk"), new Mien("bled", 0, "thrill"), new Mien("bled", 20, "charm"), new Mien("wipe", -1, "smug", 0.4F, -0.2F), new Mien("enough", -4, "smirk"), new Mien("enough", 8, "proud"), new Mien("cold", 0, "stare"),
            new Mien("rip", 3, "glare"), new Mien("rip", 14, "smirk"), new Mien("crack1", -4, "serene"), new Mien("crack2", 5, "smirk"), new Mien("talk_end", 5, "warm", 0, 0.6F), new Mien("salt", 0, "warm", 0, 0.6F), new Mien("salt", 14, "smirk"),
            new Mien("snap", 0, "smug"), new Mien("stop", -3, "wonder", 0, 0.6F), new Mien("pour", 5, "bliss"), new Mien("burst", -4, "wonder", 0, 0.6F), new Mien("burst", 2, "wild", 0, 0.6F), new Mien("bake", 0, "furious", 0, 0.4F), new Mien("golden", -5, "wonder", 0, -0.3F),
            new Mien("golden", 8, "proud"), new Mien("golden", 20, "thrill"), new Mien("golden", 27, "wild"), new Mien("kiss", -7, "serene"), new Mien("kiss", 3, "thrill"), new Mien("gone", 0, "blank"), new Mien("gone", 5, "stare"), new Mien("season_end", 2, "serene"),
            new Mien("scream", 0, "aura"), new Mien("wide", 4, "smug"), new Mien("mouth", -4, "aura")};

    /** The arrival's (boss/WakeScene): the best day of his life; then patience; then not. */
    private static final Mien[] CALL = {new Mien("land", -34, "smirk", 0, -0.5F), new Mien("land", -3, "serene"), new Mien("rise", 4, "aura"), new Mien("welcome", -4, "thrill"), new Mien("welcome", 10, "proud", 0, 0.3F), new Mien("mine", -2, "thrill", 0, 0.4F),
            new Mien("mine", 10, "wild", 0, 0.4F), new Mien("fans", 4, "adored"), new Mien("ready", -5, "smirk"), new Mien("ready", 9, "wild"), new Mien("ready", 24, "thrill"), new Mien("roar2", 2, "wild", 0, 0.5F), new Mien("spin", -4, "thrill"), new Mien("music", 0, "proud"),
            new Mien("snap", -2, "wild"), new Mien("hush", -4, "bliss"), new Mien("peek", 0, "peek"), new Mien("ask", -8, "blank"), new Mien("ask", 3, "sweet"), new Mien("far", -1, "outraged"), new Mien("turn", -6, "sweet"), new Mien("turn", 4, "frozen_smile"), new Mien("fume", -3, "blank"),
            new Mien("fume", 4, "glare"), new Mien("notice_end", 0, "cold"), new Mien("over", 0, "glare", 0, -0.4F), new Mien("there", 0, "blank", 0, -0.6F), new Mien("march_end", 2, "tut", 0, -0.6F), new Mien("whack", -15, "evil", 0, -0.5F), new Mien("whack", -2, "furious", 0, -0.5F),
            new Mien("whack", 9, "smug", 0, -0.3F), new Mien("jolt", 6, "aura"), new Mien("yell", -2, "furious"), new Mien("yell", 9, "outraged"), new Mien("yell", 42, "blank"), new Mien("house", 1, "thrill", 0, 0.2F), new Mien("sore", -2, "tut", 0, -0.4F), new Mien("moment", -7, "charm"),
            new Mien("moment", 25, "smirk"), new Mien("moment", 46, "charm"), new Mien("hats", 0, "aura"), new Mien("tap", -12, "blank"), new Mien("tap", 4, "tut", 0.6F, -0.6F), new Mien("snore", 0, "blank", 0.6F, -0.6F), new Mien("snore", 5, "blank", 0, 0), new Mien("oh", 0, "manager"),
            new Mien("oh", 20, "glare"), new Mien("too", 2, "glare", 0, 0.4F), new Mien("too", 11, "outraged", 0, 0.4F), new Mien("boot", -10, "furious", 0, 0.2F), new Mien("boot", 4, "smug"), new Mien("boot", 14, "smirk"), new Mien("set", 4, "aura"), new Mien("kick_end", 8, "serene"),
            new Mien("kick_end", 88, "peek"), new Mien("kick_end", 100, "thrill")};

    /** Scene 4's (boss/GodScene), a list to a state on that state's clock. He is never in doubt: most of it is his lids low and half a smile. */
    private record God(String clock, Mien... miens) {}

    private static final Map<BossState, God> GOD = Map.of(
            BossState.P3_RETURN, new God("quiet.", new Mien("hand", -20, "aura", 0, 0.4F), new Mien("still", -2, "cold", 0, 0.3F), new Mien("still", 14, "aura", 0, 0.2F), new Mien("walk", 4, "aura")),
            BossState.P3_BLACKOUT, new God("gold.", new Mien("spot", -40, "serene")),
            // his eyes shut over the strings while it goes over him; open on his first word, and on us; shut on the breath; and wide
            BossState.P3_SERENADE, new God("serenade.", new Mien("start", -10, "serene"), new Mien("hit5", 0, "smug", 0, -0.6F), new Mien("hit6", 0, "serene"), new Mien("sing", -2, "you"), new Mien("sing", 26, "croon", 0, 0.5F), new Mien("sing", 66, "charm"), new Mien("hit7", 0, "aura", 0, 0.3F),
                    new Mien("pick", -2, "serene"), new Mien("last", -9, "you"), new Mien("last", -1, "wild", 0, 0.4F), new Mien("last", 26, "thrill", 0, 0.4F)),
            BossState.P3_ASCEND, new God("ascend.", new Mien("crowd", -5, "thrill", 0, 0.4F), new Mien("round", -6, "wild", 0, 0.4F), new Mien("round", 26, "thrill", 0, 0.2F), new Mien("fist", -4, "aura"), new Mien("god", -4, "aura"), new Mien("god", 5, "tut"), new Mien("god", 32, "you"),
                    new Mien("word", -2, "wild", 0, 0.3F), new Mien("word", 22, "proud")),
            BossState.P3_VERDICT, new God("verdict.", new Mien("line", -20, "aura"), new Mien("line", 2, "smug"), new Mien("line", 40, "aura", -1, 0.1F)),
            BossState.P3_TOSS, new God("toss.", new Mien("throw", -30, "aura"), new Mien("throw", 2, "serene"), new Mien("catch", 3, "peek"), new Mien("catch", 13, "smug")),
            BossState.P3_TO_CAR, new God("car.", new Mien("whistle", -20, "aura"), new Mien("whistle", 13, "aura", -1, 0.1F), new Mien("in", 14, "aura", -0.6F, 0), new Mien("stop", 0, "blank", 0, 0), new Mien("bumper", 4, "blank", 0, -0.6F), new Mien("look", 3, "tut")),
            BossState.P3_CRUSH, new God("crush.", new Mien("upgrade", -10, "warm", 0, -0.5F), new Mien("upgrade", 30, "charm"), new Mien("lift", -8, "aura", 0, -0.4F), new Mien("lifted", -4, "aura"), new Mien("out", 2, "evil"), new Mien("fold1", -3, "cold"), new Mien("palm", -2, "aura", -0.4F, -0.6F),
                    new Mien("fist", -4, "smug", -0.4F, -0.4F), new Mien("fist", 12, "evil"), new Mien("flick", 2, "aura", 0, 0.5F), new Mien("bolt1", 0, "serene")),
            BossState.P3_SHOWCAR, new God("showcar.", new Mien("stop", -200, "serene"), new Mien("launch", 40, "smug"), new Mien("launch", 58, "serene"), new Mien("stop", -4, "peek", -0.8F, 0), new Mien("line", 0, "smug"), new Mien("glow", -2, "proud"), new Mien("glow", 6, "thrill"),
                    new Mien("smudge", -4, "blank", -0.8F, -0.6F), new Mien("smudge", 26, "aura")),
            BossState.P3_GO, new God("go.", new Mien("turn", -10, "aura"), new Mien("turn", 4, "glare"), new Mien("line", 12, "outraged"), new Mien("all", 6, "glare"), new Mien("go", -2, "furious")));

    /** Scene 5's (boss/TaleScene): hurt until he is on his feet and never after; tired, sat down; cold and level for "I will not make his mistake"; and up. */
    private static final Map<BossState, God> TALE = Map.of(
            BossState.P4_FALL, new God("p4.", new Mien("land", -20, "pained"), new Mien("elbow", 0, "pained", 0, 0.2F), new Mien("look", 2, "blank", 0, -0.6F), new Mien("rip", -1, "surprised", 0, -0.7F), new Mien("rip", 12, "blank", 0, -0.7F), new Mien("scar", 2, "tut", 0, -0.5F),
                    new Mien("scar", 24, "aura")),
            BossState.P4_RISEUP, new God("p4.", new Mien("knee", -30, "strain", 0, -0.4F), new Mien("cough", -4, "pained", 0, -0.5F), new Mien("cough", 22, "blank", 0, -0.4F), new Mien("howgot", -8, "aura"), new Mien("howgot", 8, "you"), new Mien("howgot", 52, "smirk")),
            // whose head it is, and what he thinks of him; the one thing he wants to know; he knows
            BossState.P4_IGNIS, new God("p4.", new Mien("head_out", -30, "aura", -0.5F, 0), new Mien("head_out", 8, "smug", -0.8F, 0.1F), new Mien("ignis", 22, "aura", -0.7F, 0.1F), new Mien("ignis", 50, "tut"), new Mien("toss", -4, "smug", -0.5F, 0.6F), new Mien("catch", 3, "aura"),
                    new Mien("askme", -6, "charm"), new Mien("askme", 26, "you"), new Mien("smirk", -1, "smirk"), new Mien("ofcourse", -2, "proud"), new Mien("ofcourse", 32, "smug", -0.7F, 0.1F), new Mien("ofcourse", 70, "smirk"), new Mien("throw", -4, "aura")),
            // worn out, and glad to be off his feet; not a look at it; nothing at all on "Not one time."; and the coupon
            BossState.P4_PROPHECY, new God("p4.", new Mien("go1", -12, "serene"), new Mien("go1", 14, "cold", 0, 0.1F), new Mien("stop1", 0, "aura", 0, -0.1F), new Mien("sat", 1, "serene"), new Mien("sat", 30, "cold", 0, -0.5F), new Mien("throne", -8, "aura", 0, -0.2F), new Mien("throne", 6, "warm"),
                    new Mien("throne", 34, "aura", 0, -0.3F), new Mien("once", 24, "sad", 0, -0.4F), new Mien("coupon_out", -4, "aura", -0.5F, -0.4F), new Mien("coupon_out", 14, "warm", -0.7F, 0.1F), new Mien("coupon", 40, "aura", -0.5F, 0),
                    new Mien("coupon", 58, "warm"), new Mien("you", -14, "aura"), new Mien("you", -1, "you"), new Mien("you", 24, "smirk"), new Mien("coupon_away", 0, "aura")),
            // an old friend, seen as he was; the sand between his boots; level, and cold; his eyes
            BossState.P4_THRONE, new God("p4.", new Mien("moctezuma", -30, "aura", 0.4F, 0.1F), new Mien("moctezuma", 40, "cold", 0.6F, 0.2F), new Mien("moctezuma", 78, "warm", 0.4F, 0.2F), new Mien("moctezuma", 158, "sad", 0, 0.2F), new Mien("took", 0, "sad", 0, -0.6F), new Mien("up", -16, "aura", 0, -0.7F),
                    new Mien("up", -4, "cold"), new Mien("mistake", 74, "aura"), new Mien("mistake", 122, "you"), new Mien("moon", 6, "blank"), new Mien("moon", 60, "blank", 0.6F, 0.5F), new Mien("moon", 82, "aura", -0.5F, 0.5F), new Mien("moonlit", 2, "serene"), new Mien("prophecy", 0, "aura"), new Mien("prophecy", 28, "warm"), new Mien("lunaknows", -6, "charm", 0, 0.3F),
                    new Mien("lunaknows", 14, "wonder", 0, 0.6F), new Mien("lunaknows", 40, "serene", 0, 0.5F)));

    /** Scene 8 (boss/ShopScene): what he looked like at that window the first time, and nothing behind it any more. */
    private static final God SHOP = new God("open.", new Mien("rise", -80, "serene"), new Mien("see", -2, "warm"), new Mien("see", 12, "aura"), new Mien("late", -2, "charm"), new Mien("coupon", 4, "aura", 0.6F, -0.4F), new Mien("read", -4, "blank", 0.4F, -0.5F),
            new Mien("read", 16, "wonder", 0.4F, -0.4F), new Mien("real", -4, "warm", 0.4F, -0.3F), new Mien("real", 26, "charm"), new Mien("took", 4, "smug"), new Mien("cook", 6, "serene"), new Mien("flip", 2, "smug"), new Mien("give", -8, "aura"), new Mien("given", 0, "proud"),
            new Mien("little", 20, "aura", -0.6F, -0.4F), new Mien("out", 0, "peek", -0.7F, -0.4F), new Mien("out", 10, "smile", -0.5F, -0.3F), new Mien("fake", 0, "smile", -0.4F, -0.4F), new Mien("half", 0, "halfdrop", -0.4F, -0.4F), new Mien("blank", 0, "blank", -0.4F, -0.4F),
            new Mien("fraud", 0, "blank", -0.5F, -0.5F), new Mien("back", 0, "halfdrop", -0.5F, -0.5F), new Mien("back", 12, "smile", -0.4F, -0.4F), new Mien("house", 0, "warm", -0.4F, 0.1F), new Mien("house", 40, "charm"), new Mien("wide", -4, "proud"));

    private static God scene(BossState s) { return s == BossState.P6_OPEN ? SHOP : GOD.containsKey(s) ? GOD.get(s) : TALE.containsKey(s) ? TALE.get(s) : GUARDIAN.containsKey(s) ? GUARDIAN.get(s) : END.get(s); }

    /** Scene 6 (boss/GuardianScene): serious, and wounded, and theirs; then what he was all along, and very pleased with it. */
    private static final Map<BossState, God> GUARDIAN = Map.of(
            // it hurts to say; and then he means every word of it; wide-eyed at the moon that has heard him
            BossState.P4_BRETHREN, new God("p4.", new Mien("call", -30, "serene"), new Mien("call", -6, "warm", 0, 0.4F), new Mien("sisters", 0, "sad", 0.4F, 0.4F), new Mien("people", -6, "sad", 0, 0.3F), new Mien("people", 22, "cold", 0, 0.3F),
                    new Mien("alone", 6, "sad", 0, -0.4F), new Mien("alone", 28, "serene"), new Mien("ask", -4, "sad", 0, 0.2F), new Mien("ask", 26, "glare", 0, 0.5F), new Mien("hearts", -3, "outraged", 0, 0.4F), new Mien("yours", -3, "furious", 0, 0.4F),
                    new Mien("strength", -4, "wild", 0, 0.8F), new Mien("turn", 0, "wonder", 0, 0.7F), new Mien("turn", 30, "cold", 0, 0.5F)),
            // every one of them hurts; level with the singer; and gone, behind his eyes, until he looks up
            BossState.P4_SOULS, new God("p4.", new Mien("band", -342, "sad", 0, 0.3F), new Mien("band", -276, "sad", 0, 0.5F), new Mien("band", -210, "strain", 0, 0.8F), new Mien("band", -110, "strain", 0, 1F), new Mien("band", -46, "sad", 0, 0.4F), new Mien("band", 10, "serene"), new Mien("singer", -30, "cold"), new Mien("nod2", 34, "sad"),
                    new Mien("last", 19, "strain"), new Mien("shut", 6, "sad", 0, -0.5F), new Mien("shut", 16, "serene"), new Mien("zoom", 6, "stare")),
            BossState.P4_HALFBAKED, new God("p4.", new Mien("halfbaked", -156, "serene"), new Mien("rises", 6, "cold", 0, -0.2F), new Mien("rises", 34, "aura", 0, 0.3F), new Mien("smirk6", -4, "aura"), new Mien("smirk6", 6, "smirk")),
            BossState.P4_BOW, new God("p4.", new Mien("jaw6", -104, "aura", 0, 0.4F), new Mien("jaw6", -70, "cold", 0, 0.6F), new Mien("jaw6", -34, "aura", 0, 0.6F), new Mien("gape", 2, "wonder", 0, 0.6F), new Mien("inside", 24, "adored", 0, 0.6F)),
            BossState.P4_SERPENTS, new God("p4.", new Mien("quetzal", -8, "adored", 0, 0.6F), new Mien("quetzal", -1, "wild", 0, 0.8F), new Mien("rumble", -2, "adored", 0, 0.7F), new Mien("kukul", -2, "wild", 0, 0.8F), new Mien("out2", 0, "teeth", 0, 0.6F), new Mien("around", 0, "adored", 0, 0.6F),
                    new Mien("meet", -4, "charm", 0, 0.5F), new Mien("meet", 20, "you"), new Mien("meet", 32, "outraged"), new Mien("plunge", -8, "smirk"), new Mien("plunge", 6, "teeth", 0, 0.4F)),
            BossState.P4_TALKING, new God("p4.", new Mien("talking", -6, "teeth")),
            BossState.P4_TOBAND, new God("p4.", new Mien("comes", -201, "aura"), new Mien("comes", 44, "warm")),
            BossState.P4_HONOR, new God("p4.", new Mien("honor", -14, "warm"), new Mien("honor", 6, "serene"), new Mien("been", 6, "sad", 0, -0.2F), new Mien("need", -6, "warm"), new Mien("need", 34, "charm"), new Mien("farewell_a", 10, "warm", -0.5F, 0), new Mien("hug", 0, "sad", 0, -0.2F),
                    new Mien("leads", 0, "warm"), new Mien("orgullo", 0, "serene"), new Mien("nod", 14, "warm"), new Mien("song", 2, "adored")),
            BossState.P4_MUCHACHAS, new God("p4.", new Mien("muchachas", -4, "charm"), new Mien("muchachas", 24, "wonder", 0.8F, 0), new Mien("muchachas", 44, "wonder", -0.8F, 0), new Mien("clap", -4, "teeth"), new Mien("rise", 8, "adored"), new Mien("half", 0, "charm"), new Mien("middle", 0, "warm", 0, -0.6F),
                    new Mien("her", 24, "charm"), new Mien("step", 8, "teeth"), new Mien("twirl", 2, "adored"), new Mien("never", -6, "smug"), new Mien("lead", 42, "teeth"), new Mien("dip", -2, "smug", 0, -0.4F), new Mien("falls", 4, "cold", 0, -0.5F), new Mien("falls", 16, "you")),
            BossState.P4_GOODTIME, new God("p4.", new Mien("goodtime", -14, "charm"), new Mien("goodtime", 0, "teeth"), new Mien("goodtime", 12, "wild"), new Mien("erupt", 14, "teeth", 0, 0.3F), new Mien("show", -4, "you"), new Mien("show", 14, "wild"), new Mien("glint", -3, "you"), new Mien("go", -2, "cold")));

    /** Scene 7 (boss/DeathScene): the pain of it, once; then he sees who you are, and there is none. */
    private static final Map<BossState, God> END = Map.of(
            BossState.P5_FALL, new God("end.", new Mien("land", -46, "terror", 0F, 0.3F), new Mien("land", -2, "pained"), new Mien("slid", 10, "hurt", 0F, 0.2F), new Mien("face", 0, "hurt"), new Mien("lift", 10, "hurt", -0.7F, 0.3F), new Mien("knows", 0, "knows", -0.7F, 0.3F), new Mien("above", 20, "strain", -0.5F, 0.4F), new Mien("look", 0, "knows", 0F, 0.7F), new Mien("roll", 0, "strain", 0F, 0.4F), new Mien("crawl", -4, "strain", 0F, 0.6F), new Mien("slides", 0, "pained", 0F, -0.5F), new Mien("catch", 0, "strain", 0F, 0.4F), new Mien("no", 0, "hurt", 0.6F, 0.2F)),
            BossState.P5_YOU, new God("end.", new Mien("step1", 4, "hurt", 0F, -0.2F), new Mien("up", 0, "knows", 0.3F, 0.5F), new Mien("flash", 0, "wonder", 0.3F, 0.5F), new Mien("it", 0, "wonder", 0.3F, 0.5F), new Mien("it", 12, "itis", 0.3F, 0.5F), new Mien("face_you", -8, "knows", 0.3F, 0.5F), new Mien("goes", 14, "over", 0F, -0.3F), new Mien("what", 4, "over", 0.7F, 0.1F), new Mien("warrior", -4, "knows", 0F, 0.1F), new Mien("lookyou", 0, "over", 0.3F, 0.5F)),
            BossState.P5_GOODBYE, new God("end.", new Mien("waited", -8, "dear", 0.2F, 0.3F), new Mien("weep", 0, "hurt", 0.3F, 0.2F), new Mien("time", -4, "over", 0F, -0.2F), new Mien("nods", 0, "dear", 0.3F, 0.3F), new Mien("worry", 0, "knows", 0F, 0.7F), new Mien("guardian", 2, "knows", 0.2F, 0.5F), new Mien("noteven", 0, "hurt", 0F, 0.6F)),
            BossState.P5_LOOSE, new God("end.", new Mien("day", 6, "wonder", 0F, 0.7F), new Mien("begun", -8, "terror", 0.2F, 0.7F), new Mien("begun", 7, "terror", 0.9F, 0.5F), new Mien("begun", 13, "terror", -0.9F, 0.6F), new Mien("begun", 19, "terror", 0.2F, 0.2F), new Mien("begun", 27, "terror", 0.9F, 0.7F), new Mien("begun", 34, "terror", -0.8F, 0.3F), new Mien("begun", 40, "terror", 0.3F, 0.6F), new Mien("quake", 0, "terror", 0F, 0.6F), new Mien("hurry", -8, "shout", 0.2F, 0.4F), new Mien("wild", 4, "strain", 0F, 0.6F), new Mien("take", -4, "shout", 0.2F, 0.4F), new Mien("go", -2, "wild", 0.2F, 0.5F), new Mien("steps", 0, "strain", 0.2F, 0.5F), new Mien("turnhim", 0, "knows", 0.0F, 0.5F), new Mien("heave1", 0, "strain", 0.0F, 0.0F), new Mien("heave1", 30, "hurt", 0.0F, 0.3F), new Mien("heave2", 2, "strain", 0.0F, 0.0F), new Mien("heave2", 30, "hurt", 0.0F, 0.3F), new Mien("heave3", 2, "strain", 0.0F, 0.2F), new Mien("beside", 6, "wonder", 0.0F, 0.7F)),
            BossState.P5_THRONE, new God("end.", new Mien("turn", -6, "knows", 0F, 0.7F), new Mien("turn", 34, "wonder", 0F, 0.7F), new Mien("himback", 22, "proudest", 0F, 0.6F)),
            BossState.P5_FAREWELL, new God("end.", new Mien("suits", -6, "proudest", 0.0F, 0.7F), new Mien("asks", 0, "dear", -0.8F, 0.0F), new Mien("play", -4, "dear", -0.8F, 0.1F), new Mien("round_", 24, "dear", -0.4F, 0.0F), new Mien("round_", 46, "dear", -0.15F, 0.05F), new Mien("smile", 4, "proudest", -0.15F, 0.05F), new Mien("breaks", 6, "over", -0.15F, 0.0F), new Mien("cant", 30, "dear", -0.15F, 0.0F), new Mien("name", 10, "wonder", 0.7F, 0.3F), new Mien("all", 10, "dear", 0.0F, 0.4F), new Mien("lifts", -8, "proudest", 0.0F, 0.4F), new Mien("fine", -16, "dear", -0.15F, 0.05F), new Mien("stands_up", 16, "over", 0.5F, 0.1F), new Mien("song", 0, "over", 0.6F, 0.1F), new Mien("listen", 4, "hears"), new Mien("petal", 10, "wonder", -0.7F, -0.2F), new Mien("petal", 50, "dear", -0.7F, -0.2F), new Mien("wide", 0, "hears"), new Mien("warm", -14, "dear", 0F, 0.8F), new Mien("amigo", -20, "proudest", 0F, 0.8F), new Mien("amigo", 0, "dear", 0F, 0.75F), new Mien("amigo", 26, "proudest", 0F, 0.7F), new Mien("word", 4, "hears")));

    /** The look on the clock {@code t}, or {@code later} once this list's last is past and there is one. */
    private static String look(Mien[] of, String clock, String later, int t) {
        if (later != null) return later;
        Mien m = mien(of, clock, t);
        return m == null ? null : m.look;
    }

    private static Mien mien(Mien[] of, String clock, int t) {
        Mien on = null;
        for (Mien m : of) if (t >= VoiceLines.beat(clock + m.beat, 100000) + m.after) on = m;
        return on;
    }

    /** Scene 3's eyes: where its faces look; round the house and up for "where were we"; at the side he plays to. */
    private static float[] auraEyes(PaponBossEntity boss, float tx, float ty) {
        int t = boss.ticksInState();
        float[] us = {tx, ty * 0.6F};
        God g = scene(boss.getBossState());
        if (g == null) t = (int) AuraScene.clock(boss.getBossState(), t);
        Mien m;
        if (com.groid.papon.boss.SaltScene.on(boss.getBossState())) m = mien(SALT, "salt.", (int) com.groid.papon.boss.SaltScene.clock(boss.getBossState(), boss.ticksInState()));
        else if (com.groid.papon.boss.WakeScene.on(boss.getBossState())) m = mien(CALL, "call.", (int) com.groid.papon.boss.WakeScene.clock(boss.getBossState(), boss.ticksInState()));
        else {
            m = g != null ? mien(g.miens, g.clock, t) : mien(FARM, "aura.", t);
            if (m == null && g == null) m = mien(SORRY, "apology.", t);
        }
        return m == null || Float.isNaN(m.side) ? us : new float[]{m.side, m.up};
    }

    /** His brows go up at her, once and slowly, over the rose in his teeth. */
    private static float waggle(PaponBossEntity boss, float partial) {
        if (boss.getBossState() != BossState.P2_ROSE) return 0;
        float d = AuraScene.clock(BossState.P2_ROSE, boss.ticksInState() + partial) - AuraScene.at("land") - 5, up = 0;
        if (d > 0 && d < 12) up = Mth.sin(d / 12 * Mth.PI);
        return 1.2F * up;
    }

    /** Where he looks: down at the coupon, at the little one, at you; caught in his pose only the eyes move, for the way out. */
    /** The tequila: at his hands as they come out, at you, up the bottle, into it, after nobody. */
    private static float[] tequilaEyes(PaponBossEntity boss) {
        int t = boss.ticksInState();
        float[][] to = {{0, 0}, {0, 0}, {0.9F, -0.6F}, {0, 0}, {0, 0}, {0, 0.6F}, {-0.9F, -0.4F}, {0, 0}, {0, 0}};
        String[] at = {"", "reach", "hold", "you", "bottle", "up", "empty", "toss", "look"};
        float[] e = to[0];
        for (int i = 1; i < at.length; i++) if (t >= VoiceLines.beat("tequila." + at[i], Integer.MAX_VALUE)) e = to[i];
        return e;
    }

    /** Each eye off on its own business once the bottle is in him; one of them finds you at the last. */
    private static float drunkEyes(PaponBossEntity boss, float partial, boolean right) {
        float t = boss.ticksInState() + partial, toss = VoiceLines.beat("tequila.toss", 350), look = VoiceLines.beat("tequila.look", 490);
        if (t < toss) return 0;
        float w = Mth.clamp((t - toss) / 8F, 0, 1) * (t > look + 14 ? Math.max(0, 1 - (t - look - 14) / 5F) : 1);
        return w * (right ? 0.9F * Mth.sin(t * 0.16F) : -0.9F * Mth.sin(t * 0.11F + 1.2F));
    }

    private static float[] truckEyes(PaponBossEntity boss, float tx, float ty) {
        int t = boss.ticksInState(), frozen = VoiceLines.beat("truck.frozen", 600), down = VoiceLines.beat("truck.down", 640);
        int give = VoiceLines.beat("truck.give", 68), take = VoiceLines.beat("truck.take", 104), look = VoiceLines.beat("truck.look", 130), blank = VoiceLines.beat("truck.blank", 190);
        if (t < give + 6) return new float[]{0, -0.6F};                                     // the little one, digging
        if (t < take) return new float[]{0.2F, 0.4F - (t - give - 6F) / (take - give - 6F)};   // the coupon, up and over to him
        if (t >= look && t < blank) return new float[]{-0.9F + 1.8F * ((t - look) % 13) / 12F, -0.6F};   // reads it, line by line
        if (t < VoiceLines.beat("truck.lean", 200)) return new float[]{0, t < blank + 10 ? -0.6F : 0};
        if (t < VoiceLines.beat("truck.line", 340)) return new float[]{0, -0.6F};
        if (t < frozen) return new float[]{tx, ty * 0.6F};
        if (t < down) {
            int k = t - frozen;
            return k < 9 ? new float[]{0, 0} : k < 19 ? new float[]{1, -0.6F} : k < 29 ? new float[]{-1, -0.2F} : k < 35 ? new float[]{1, 0.3F} : new float[]{0, 0};
        }
        return t < VoiceLines.beat("truck.up", 700) ? new float[]{-1, 0} : new float[]{tx, ty * 0.6F};
    }

    /** The false mustache goes with his lip: down on the side the smile leaves, up out of the way of a shout. Once it is off, it only flies. */
    private static void disguise(AnimationProcessor<?> anim, Face f, PaponBossEntity boss, float open) {
        boolean on = boss.getBossState().stall() || boss.getBossState() == BossState.TRUCK && boss.ticksInState() < VoiceLines.beat("truck.rip", 465);
        add(f, anim.getBone("mustache"), Ch.POS_Y, on ? 0.7F * open + 0.2F * (f.cornerR + f.cornerL) : 0);
        add(f, anim.getBone("mustache"), Ch.ROT_Z, on ? 7 * (f.cornerR - f.cornerL) * Mth.DEG_TO_RAD : 0);
    }

    /** +1 if a bone moved +x lands on his left (the model's +x as authored), set from the calibration shots. */
    private static final float EYE_SIDE = 1F;

    /** The look he wears when he is not talking. */
    private static Look silentLook(PaponBossEntity boss) {
        BossState s = boss.getBossState();
        int t = boss.ticksInState();
        if (s == BossState.DEATH) return MOODS.get("sad");
        if (s == BossState.EXIT_STUMBLE || s == BossState.STAGGER) return MOODS.get("drunk");
        if (!boss.isPhaseTwo()) return NEUTRAL;
        return switch (s) {
            case P2_KNEEL -> MOODS.get("pained");
            case P2_TALK -> t < VoiceLines.beat("talk.enough", 20) ? MOODS.get("pained") : MOODS.get("smug");
            case P2_SEASON -> t >= 20 && t < 70 ? MOODS.get("bliss") : MOODS.get("warm");
            case P2_SCREAM -> MOODS.get("shout");
            case P2_ARRIVE, P2_RESUME -> MOODS.get("sly");
            case P2_NOTICE -> t < VoiceLines.beat("notice.fume", 40) ? MOODS.get("surprised") : MOODS.get("angry");
            case P2_MARCH, P2_WAKE, P2_KICK -> MOODS.get("angry");
            case P2_WAIT -> MOODS.get("sly");
            case P2_COUNT, P2_SHOWTIME -> MOODS.get("bliss");
            case P2_APOLOGY -> MOODS.get("warm");
            case IDLE -> MOODS.get(boss.isPhaseThree() ? "cold" : "sly");
            case P3_KNOCKBACK -> MOODS.get("pained");
            case P3_GLARE -> t < 30 ? MOODS.get("pained") : MOODS.get("contempt");
            case P3_STALK, P3_SNATCH -> MOODS.get("cold");
            case P3_DANCE -> MOODS.get("cold");
            default -> MOODS.get("angry");                // fighting
        };
    }

    /** 0..1: a blink every 3-5 s (a quick close, a slower open). */
    private static float blink(PaponBossEntity boss, double now) {
        int period = 64 + Math.floorMod(boss.getId() * 37, 40);
        double ph = (now + Math.floorMod(boss.getId() * 13, period)) % period;
        if (ph < 1.5) return (float) (ph / 1.5);
        if (ph < 4.5) return (float) (1 - (ph - 1.5) / 3.0);
        return 0;
    }

    /** The wink, over the rose (P2_ROSE, beat aura.wink): his left eye. */
    private static float wink(PaponBossEntity boss, float partial) {
        if (boss.getBossState() != BossState.P2_ROSE) return 0;
        int at = AuraScene.at("wink");
        float t = AuraScene.clock(BossState.P2_ROSE, boss.ticksInState() + partial);
        if (t < at || t > at + 16) return 0;
        float u = (t - at) / 16F;
        return u < 0.25F ? u / 0.25F : u < 0.7F ? 1 : 1 - (u - 0.7F) / 0.3F;
    }

    static void lid(CoreGeoBone b, float amount) {
        if (b == null) return;
        // the lid hinges 1 px over the eye: 1/3 of its height reaches the top of the eye, 2/3 covers it
        float s = amount <= 0.001F ? 0 : 0.2F + 0.47F * Mth.clamp(amount, 0, 1);
        b.setScaleX(s > 0 ? 1 : 0);
        b.setScaleY(s);
        b.setScaleZ(s > 0 ? 1 : 0);
    }

    static void corner(CoreGeoBone b, float up, float open, float side) {
        if (b == null) return;
        float y = up > 0 ? up * (1 - 0.25F * Math.min(open, 2F)) : up * (1 + 0.3F * Math.min(open, 2F));
        b.setPosY(y);
        b.setPosX(side * Math.max(0, up) * 0.4F);
        b.setRotZ(-side * up * 22F * Mth.DEG_TO_RAD);
    }

    private static void brow(Face f, CoreGeoBone b, float lift, float tilt) {
        // a scowl brings the inner end down onto the eye: lifted as much (gen_anims.guard_brows' rule)
        float guard = 3F * (float) Math.sin(Math.abs(tilt) * Mth.DEG_TO_RAD);
        add(f, b, Ch.POS_Y, Math.max(-0.3F, lift) + guard);
        add(f, b, Ch.ROT_Z, tilt * Mth.DEG_TO_RAD);
    }

    static void scale(CoreGeoBone b, float k) {
        if (b == null) return;
        b.setScaleX(k);
        b.setScaleY(k);
        b.setScaleZ(k);
    }
}
