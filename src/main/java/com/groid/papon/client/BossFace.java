package com.groid.papon.client;

import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.client.fight.FightFace;
import com.groid.papon.client.fight.FightFace.C;
import com.groid.papon.client.fight.FightFace.Look;
import com.groid.papon.entity.npc.TacoVendorEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

import java.util.HashMap;
import java.util.Map;

/**
 * Chef Papon's face (the rig is gen_vendor.face_rig), laid over his animations every frame by {@link BossModel} and, at his window, by
 * {@link CrowdModel}:
 *
 *   looks     in a cutscene the beat's ({@link FightFace}: a thought at a time); in the fight the line's mood or what he is doing (MOODS)
 *   talking   a line in his cloned voice (boss/VoiceLines): the lips follow its Rhubarb mouth shapes eased into one another, opened as wide
 *             as he is loud, both lips, over the look (he snarls, smirks and quivers through the words); his brows jump on the high notes and
 *             the stressed syllables, his head nods into them, and he breathes in before he speaks
 *   always    a blink every few seconds, and on every change of mind; the breath in his mouth when he pants
 *
 * Every channel is a spring of its own pace (the eyes first, then lids and brows, the mouth last), a little under-damped: a brow thrown up
 * runs past and settles. Angles are in the animation files' convention (rotation X and Y flipped as GeckoLib loads them, Z as is): a brow's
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

    /** The look a line's mood asks for, in the fight (the cutscenes have their own score: FightFace). */
    private static final Map<String, String> MOODS = Map.ofEntries(
            Map.entry("warm", "gracious"), Map.entry("smug", "smug"), Map.entry("sly", "sly"), Map.entry("angry", "insulted"), Map.entry("shout", "bellow"),
            Map.entry("pained", "stung"), Map.entry("surprised", "drops"), Map.entry("sad", "shame"), Map.entry("drunk", "woozy"), Map.entry("bliss", "basking"),
            Map.entry("smoulder", "smoulder"), Map.entry("croon", "croon"), Map.entry("cold", "cold"), Map.entry("evil", "evil"), Map.entry("menace", "god"),
            Map.entry("contempt", "contempt"), Map.entry("sincere", "tender"), Map.entry("prophet", "reverent"), Map.entry("scream", "scream"), Map.entry("wounded", "panting"),
            Map.entry("grave", "grave"), Map.entry("dry", "dry"), Map.entry("awe", "awe"), Map.entry("majestic", "majestic"), Map.entry("joy", "thrilled"),
            Map.entry("cry", "cry"), Map.entry("intense", "intense"), Map.entry("resolute", "resolute"), Map.entry("mortified", "covering"));

    private static Look mood(String m) { return FightFace.named(MOODS.getOrDefault(m, "neutral")); }

    /** Each channel's spring: how stiff (a share of the way a tick, squared), by what moves first in a real face. */
    private static final float[] STIFF = new float[FightFace.CHANNELS];

    static {
        for (C c : C.values()) STIFF[c.ordinal()] = switch (c) {
            case EYES, ASIDE -> 0.8F;
            case LID_R, LID_L -> 0.62F;
            case BROW_R, BROW_L, TILT -> 0.5F;
            case REST, LIFT, TEETH, OPEN -> 0.45F;
            case CORNER_R, CORNER_L, WIDTH, CROOK -> 0.36F;
            case QUIVER, TWITCH, SWEAT, TEARS -> 0.3F;
            case LEAN -> 0.2F;
        };
    }

    /** What his face is doing now, one per actor: every channel and its speed. */
    private static final class Face {
        final float[] x = FightFace.named("neutral").v.clone(), vel = new float[FightFace.CHANNELS];
        float eyeX, eyeY;                       // where they are now (px in the socket)
        int dartUntil, nextDart = 40;           // a glance away and back now and then
        float dartX, dartY;
        int asideSign = 1;
        double last = Double.NaN, minded = -99; // when he last changed his mind: he blinks on it
        Look was;
        float hand;                             // how far the last stressed word has got into his arms
        float mouth;                            // the eased opening, px (after the line ends it closes softly)
        /** Per bone channel: the value it was left at and what was added to get there (see {@link #add}). */
        final Map<String, float[]> added = new HashMap<>();

        float get(C c) { return x[c.ordinal()]; }

        void to(Look want, float dt) {
            int n = Math.max(1, (int) Math.ceil(dt / 0.25F));
            float h = dt / n;
            for (int i = 0; i < x.length; i++) {
                float w = STIFF[i], k = w * w * 1.6F, c = 1.55F * (float) Math.sqrt(k);      // damping ratio ~0.78
                for (int s = 0; s < n; s++) {
                    vel[i] += ((want.v[i] - x[i]) * k - vel[i] * c) * h;
                    x[i] += vel[i] * h;
                }
            }
        }
    }

    /** What drives a face this frame, whoever's it is. */
    private record Cue(int id, double now, VoiceLines.Line line, double t, Look want, float yaw, Vec3 eyes, @Nullable Vec3 you, @Nullable Vec3 band, boolean apron,
                       @Nullable float[] song, boolean gape, float hands, Vec3 lens) {}

    private enum Ch { POS_Y, ROT_X, ROT_Z }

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
            case ROT_Z -> b.getRotZ();
        };
        float[] was = f.added.get(key);
        float base = was != null && Math.abs(cur - was[0]) < 1e-5F ? cur - was[1] : cur;
        float v = base + amount;
        switch (ch) {
            case POS_Y -> b.setPosY(v);
            case ROT_X -> b.setRotX(v);
            case ROT_Z -> b.setRotZ(v);
        }
        f.added.put(key, new float[]{v, amount});
    }

    private static final Map<Integer, Face> FACES = new HashMap<>();

    public static void apply(AnimationProcessor<PaponBossEntity> anim, PaponBossEntity boss, float partial) {
        BossState st = boss.getBossState();
        VoiceLines.Line line = boss.talking();
        double t = line == null ? -1 : boss.talkTime(partial);
        boolean saying = line != null && t >= 0 && t <= line.length() + 0.1;
        Look scored = st == BossState.DEATH && !boss.isPhaseFour() ? null : FightFace.at(st == BossState.P4_RAGE && boss.p4StageShown() >= 3 ? "P4_RAGE_END" : st.name(), boss.ticksInState() + partial);
        Look want = scored != null ? scored : saying ? mood(line.mood()) : silentLook(boss);
        // phase three's serenade: he sings the song's opening (the record's own voice), on the song's mouth shapes
        float[] sung = saying ? null : sung(boss.serenadeTime(partial));
        Vec3 at = new Vec3(Mth.lerp(partial, boss.xo, boss.getX()), Mth.lerp(partial, boss.yo, boss.getY()), Mth.lerp(partial, boss.zo, boss.getZ()));
        // the apron: torn off in P2_TALK (its animation flings it), gone for good
        boolean apron = !boss.isPhaseTwo() || st == BossState.P2_KNEEL || st == BossState.P2_TALK;
        if (!apron) scale(anim.getBone("apron"), 0);
        draw(anim, new Cue(boss.getId(), boss.tickCount + partial, saying ? line : null, t, want, Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot), at.add(0, boss.getBbHeight() * 0.75, 0),
                challenger(boss), band(boss), apron, sung, st == BossState.P2_SCREAM && boss.ticksInState() < 62, hands(st), lens()));
    }

    private static Vec3 lens() { return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); }

    /**
     * His face with no game: the simulator's pictures (src/test: fight/FightSim). {@code score}: the look's key and its clock; {@code line} he is
     * {@code said} seconds into, or null; {@code serenade} seconds into the song, or NaN.
     */
    public static void offline(AnimationProcessor<?> rig, double now, String score, float at, @Nullable String line, double said, double serenade, float yaw, Vec3 eyes, Vec3 you,
                               @Nullable Vec3 band, boolean apron, Vec3 lens) {
        VoiceLines.Line l = line == null ? null : VoiceLines.line(line);
        boolean saying = l != null && said >= 0 && said <= l.length() + 0.1;
        Look scored = FightFace.at(score, at);
        BossState st = score.startsWith("V_") ? null : BossState.valueOf(score.equals("P4_RAGE_END") ? "P4_RAGE" : score);
        if (!apron) scale(rig.getBone("apron"), 0);
        draw(rig, new Cue(0, now, saying ? l : null, said, scored != null ? scored : saying ? mood(l.mood()) : FightFace.named("neutral"), yaw, eyes, you, band, apron,
                saying ? null : sung(serenade), st == BossState.P2_SCREAM && at < 62, st == null ? -1 : hands(st), lens));
    }

    /** A new scene: nothing left over on his face. */
    public static void offlineReset() { FACES.clear(); }

    /** His mouth on the serenade {@code song} seconds in (the record's own voice, on its mouth shapes), or null. */
    @Nullable
    private static float[] sung(double song) {
        com.groid.papon.boss.Song ps = Double.isNaN(song) ? null : com.groid.papon.boss.Song.get(com.groid.papon.boss.Song.PARA_SIEMPRE);
        if (ps == null || song < 0 || ps.voiceAt(song) <= 0.02F) return null;
        float[] sung = shape(ps.mouthAt(song), ps.mouthBefore(song), ps.mouthSince(song), ps.voiceAt(song));
        sung[4] = ps.pitchAt(song);
        sung[5] = Math.max(0, ps.voiceAt(song) - 0.6F);
        return sung;
    }

    /** How much of a line goes into his hands: a showman's arms, less as he turns serious, hardly any as the guardian; -1 not a scene of his to breathe in. */
    private static float hands(BossState s) {
        return switch (s) {
            case P2_NOTICE, P2_APOLOGY, P2_RESUME, P2_HYPE -> 1;
            case P3_GLARE, P3_STALK, P3_RETURN, P3_DANCE, P4_GOODTIME, P4_TALKING -> 0.6F;
            case P4_IGNIS, P4_PROPHECY, P4_THRONE, P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_HONOR -> 0.22F;
            default -> s.cutscene() ? 0 : -1;
        };
    }

    /** At his window: Chef Papon before the fight, on the same rig (his model is every vendor's: set whole each frame). */
    public static void vendor(AnimationProcessor<?> anim, TacoVendorEntity v, float partial) {
        String sp = v.getSpeech(), voice = "speech.papon.boss2.";
        VoiceLines.Line line = sp.startsWith(voice) ? VoiceLines.line(sp.substring(voice.length())) : null;
        double t = (v.speechAge() + partial) / 20.0;
        boolean saying = line != null && t <= line.length() + 0.1;
        Look scored = v.isFriendly() ? null : FightFace.at("V_" + v.getVendorState().name(), v.ticksInState() + partial);
        Look want = scored != null ? scored : saying ? mood(line.mood()) : FightFace.named(switch (v.getVendorState()) {
            case INSPECTING -> "hears";
            case FRAUD -> "furious";
            default -> v.isFriendly() ? "gracious" : "neutral";
        });
        Vec3 at = new Vec3(Mth.lerp(partial, v.xo, v.getX()), Mth.lerp(partial, v.yo, v.getY()) + v.getBbHeight() * 0.75, Mth.lerp(partial, v.zo, v.getZ()));
        draw(anim, new Cue(v.getId(), v.tickCount + partial, saying ? line : null, t, want, Mth.rotLerp(partial, v.yBodyRotO, v.yBodyRot), at, challenger(v), null, true, null, false, -1, lens()));
    }

    @Nullable
    private static Vec3 challenger(Entity of) {
        Player p = of.level().getNearestPlayer(of, 64);
        return p == null ? null : p.getEyePosition();
    }

    /** The band stand's middle: where the singer is. */
    @Nullable
    private static Vec3 band(PaponBossEntity boss) {
        for (var e : boss.level().getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, boss.getBoundingBox().inflate(70, 30, 70)))
            if (e.getRole() == com.groid.papon.boss.BandRole.SINGER && !e.hired()) return e.getEyePosition();
        return null;
    }

    /** {open px, width, teeth, tongue, pitch, accent, loud} of a sung or spoken moment. */
    private static float[] shape(char now, char before, double since, float loud) {
        Shape a = SHAPES.getOrDefault(before, SHAPES.get('X')), b = SHAPES.getOrDefault(now, SHAPES.get('X'));
        float e = (float) Mth.clamp(since / 0.065, 0, 1);
        e = e * e * (3 - 2 * e);
        float open = Mth.lerp(e, a.open, b.open) * (0.6F + 0.95F * loud);
        if (loud < 0.05F) open *= loud / 0.05F;
        return new float[]{open, Mth.lerp(e, a.width, b.width), Mth.lerp(e, a.teeth, b.teeth), Mth.lerp(e, a.tongue, b.tongue), 0, 0, loud};
    }

    private static void draw(AnimationProcessor<?> anim, Cue q) {
        Face f = FACES.computeIfAbsent(q.id, k -> new Face());
        if (FACES.size() > 24) FACES.keySet().removeIf(id -> id != q.id);
        double now = q.now;
        float dt = Double.isNaN(f.last) ? 1F : (float) Mth.clamp(now - f.last, 0, 4);
        f.last = now;
        if (q.want != f.was) {
            f.was = q.want;
            f.minded = now;
        }
        f.to(q.want, dt);

        // ---- the mouth: the words over the look, both lips
        boolean saying = q.line != null;
        float[] m = saying ? shape(q.line.mouthAt(q.t), q.line.mouthBefore(q.t), q.line.mouthSince(q.t), q.line.envAt(q.t)) : q.song;
        float pitch = saying ? q.line.pitchAt(q.t) : m != null ? m[4] : 0, accent = saying ? q.line.accentAt(q.t) : m != null ? m[5] : 0, loud = m == null ? 0 : m[6];
        float rest = Math.max(0, f.get(C.REST)), width = f.get(C.WIDTH), teeth = f.get(C.TEETH), tongue = 0, open;
        float quiver = f.get(C.QUIVER) * Mth.sin((float) now * 2.1F) + 0.4F * f.get(C.QUIVER) * Mth.sin((float) now * 3.7F);
        if (m != null) {
            // between words the lips meet; on them the look widens, bares and slants the shape
            open = m[0] * f.get(C.OPEN) + Math.min(rest, 0.5F) * Math.min(1, loud * 3);
            width = m[1] * (1 + (width - 1) * 0.8F);
            teeth = Math.max(m[2], teeth * Math.min(1, open));
            tongue = m[3];
        } else open = rest + (rest > 0.6F ? 0.18F * Mth.sin((float) now * 0.42F) : 0) + 0.12F * quiver;         // his breath goes in and out of it
        if (q.gape) open *= 0.93F + 0.07F * Mth.sin((float) now * 2.3F);
        // past 2.6 px the lower lip would sink behind his apron: without it he can open right up
        open = Mth.clamp(open, 0, q.apron ? 2.6F : 4.2F);
        f.mouth += (open - f.mouth) * (open > f.mouth ? 1F - (float) Math.exp(-dt * 2.6F) : 1F - (float) Math.exp(-dt * 1.7F));
        open = f.mouth;
        teeth *= Mth.clamp(open * 1.6F, 0, 1);
        tongue *= Mth.clamp(open - 0.5F, 0, 1);
        float lift = Math.max(0, f.get(C.LIFT)) * (m != null ? 0.4F + 0.6F * Math.min(1, loud * 2) : 1), up = lift + open * 0.26F, gap = open + lift * 0.8F;

        CoreGeoBone mouth = anim.getBone("mouth");
        if (mouth != null) {
            mouth.setPosY(up);
            mouth.setPosZ(-Math.max(0, 1 - width) * 0.9F);          // an "oo" comes forward
            mouth.setRotZ(f.get(C.CROOK) * Mth.DEG_TO_RAD);
            mouth.setScaleX(Mth.clamp(width, 0.45F, 1.35F));
        }
        CoreGeoBone low = anim.getBone("lip_low");
        if (low != null) {
            low.setPosY(-gap);
            low.setRotZ(quiver * 2.5F * Mth.DEG_TO_RAD);
        }
        CoreGeoBone in = anim.getBone("mouth_in");
        if (in != null) in.setScaleY(Math.max(0.001F, gap - 0.1F));
        CoreGeoBone tooth = anim.getBone("teeth");
        scale(tooth, Math.min(1, teeth));
        scale(anim.getBone("tongue"), tongue);
        // a smile lifts the corners off the line (and a little out); a scowl drops them, more as he opens up
        corner(anim.getBone("mouth_corner_r"), f.get(C.CORNER_R) + 0.25F * quiver, gap, -1);
        corner(anim.getBone("mouth_corner_l"), f.get(C.CORNER_L) - 0.25F * quiver, gap, 1);

        // ---- the eyes: the look's lids, a blink now and then and on every change of mind, a nerve jumping under the right one
        float blink = Math.max(blink(q.id, now), minded((float) (now - f.minded))), nerve = f.get(C.TWITCH) * twitch(q.id, now);
        lid(anim.getBone("lid_r"), Math.max(f.get(C.LID_R) + nerve * 0.55F, blink));
        lid(anim.getBone("lid_l"), Math.max(f.get(C.LID_L), blink));
        eyes(anim, f, q, saying, accent);

        // ---- the brows: the look, up on the high notes, a pop on the stressed syllables
        float jump = Mth.clamp(pitch / 6F, -0.3F, 1F) * Math.min(1F, loud * 2) * 0.8F + accent * 0.6F;
        brow(f, anim.getBone("brow_r"), f.get(C.BROW_R) + jump + nerve * 0.4F, f.get(C.TILT));
        brow(f, anim.getBone("brow_l"), f.get(C.BROW_L) + jump * 0.85F, -f.get(C.TILT));

        // ---- the head (his whole body): leaning into the line, a nod on each stress, tilted by the look
        CoreGeoBone body = anim.getBone("body");
        add(f, body, Ch.ROT_X, -(accent * 4.5F + loud * 1.8F) * Mth.DEG_TO_RAD);          // + nod in the files' convention: forward
        add(f, body, Ch.ROT_Z, (f.get(C.LEAN) + (m != null ? 1.4F * Mth.sin((float) now * 0.16F) : 0) + 0.5F * quiver) * Mth.DEG_TO_RAD);
        // ---- and the rest of him: he breathes, his weight goes from one foot to the other, and a stressed word gets into his hands
        if (q.hands >= 0) {
            float breath = Mth.sin((float) now * 0.105F), shift = Mth.sin((float) now * 0.031F + q.id) + 0.5F * Mth.sin((float) now * 0.053F);
            add(f, anim.getBone("torso"), Ch.ROT_X, 0.7F * breath * Mth.DEG_TO_RAD);
            add(f, anim.getBone("torso"), Ch.ROT_Z, 1.0F * shift * Mth.DEG_TO_RAD);
            f.hand += (accent * q.hands - f.hand) * (1F - (float) Math.exp(-dt * (accent * q.hands > f.hand ? 0.55F : 0.16F)));
            float out = (1.1F * breath + 15F * f.hand) * Mth.DEG_TO_RAD, fore = 9F * f.hand * Mth.DEG_TO_RAD;
            CoreGeoBone r = anim.getBone("arm_r"), l = anim.getBone("arm_l");
            add(f, r, Ch.ROT_Z, out);
            add(f, l, Ch.ROT_Z, -out * 0.8F);
            add(f, r, Ch.ROT_X, fore);
            add(f, l, Ch.ROT_X, fore * 0.7F);
        }
        if (f.get(C.SWEAT) > 0.5F) scale(anim.getBone("sweat"), 1);
        CoreGeoBone tears = anim.getBone("tears");
        if (tears != null && f.get(C.TEARS) > 0.05F) {
            float k = Mth.clamp(f.get(C.TEARS), 0, 1);
            tears.setScaleX(1);
            tears.setScaleY(k);
            tears.setScaleZ(1);
        }
    }

    /**
     * The eyes move about in their sockets (1 px either way, 0.6 up or down): onto what the look is about (whoever he is fighting, the band,
     * the lens he plays to, the sky, his hands), and every 2-4 s a quick dart somewhere else and back. Wide or narrowed by the look, wider for
     * a moment on a stressed word.
     */
    private static void eyes(AnimationProcessor<?> anim, Face f, Cue q, boolean saying, float accent) {
        Vec3 cam = q.lens, at = switch (q.want.gaze) {
            case YOU -> q.you == null ? cam : q.you;
            case BAND -> q.band == null ? cam : q.band;
            default -> cam;
        };
        float yaw = q.yaw * Mth.DEG_TO_RAD;
        double dx = at.x - q.eyes.x, dy = at.y - q.eyes.y, dz = at.z - q.eyes.z;
        double fwd = -dx * Mth.sin(yaw) + dz * Mth.cos(yaw), left = dx * Mth.cos(yaw) + dz * Mth.sin(yaw);          // toward his left (the model's +x)
        float tx = (float) Mth.clamp(Math.atan2(left, Math.max(0.3, fwd)) / 0.9, -1, 1) * EYE_SIDE;
        float ty = (float) Mth.clamp(Math.atan2(dy, Math.max(0.5, Math.hypot(fwd, left))) / 0.8, -0.6, 0.6);
        if (fwd < 0) tx = q.want.gaze == FightFace.Gaze.BAND ? Math.signum((float) left) : 0;                       // behind him: out of the corner of his eye, or front
        switch (q.want.gaze) {
            case UP -> { tx *= 0.3F; ty = 1; }
            case DOWN -> { tx *= 0.4F; ty = -1; }
            case AWAY -> { tx = 0; ty = 0.1F; }
            default -> {}
        }
        int now = (int) q.now;
        if (now >= f.nextDart) {
            f.dartUntil = now + 4 + Math.floorMod(now * 7 + q.id, 7);
            f.dartX = ((now * 13 + q.id) % 3 - 1) * 1.0F;
            f.dartY = ((now * 5) % 3 - 1) * 0.4F;
            f.nextDart = now + (saying ? 70 : 44) + Math.floorMod(now * 31 + q.id * 17, 50);
            if (f.get(C.ASIDE) > 0.2F) {
                f.asideSign = -f.asideSign;                  // shifty: one side, then the other
                f.nextDart = now + 9 + Math.floorMod(now * 31, 9);
                f.dartUntil = 0;
            }
        }
        float wantX = tx + f.get(C.ASIDE) * f.asideSign, wantY = ty * 0.6F;
        if (now < f.dartUntil) {
            wantX = f.dartX;
            wantY = f.dartY;
        }
        float k = now < f.dartUntil || Math.abs(wantX - f.eyeX) > 0.6F ? 0.7F : 0.25F;   // a saccade snaps, pursuit glides
        f.eyeX += (Mth.clamp(wantX, -1, 1) - f.eyeX) * k;
        f.eyeY += (Mth.clamp(wantY, -0.6F, 0.6F) - f.eyeY) * k;
        float open = f.get(C.EYES) * (1 + 0.25F * accent);
        for (String n : new String[]{"eye_r", "eye_l"}) {
            CoreGeoBone e = anim.getBone(n);
            if (e == null) continue;
            e.setPosX(f.eyeX);
            e.setPosY(f.eyeY);
            e.setScaleY(Mth.clamp(open, 0.4F, 2.3F));
            e.setScaleX(open > 1.4F ? 1.12F : 1F);
        }
    }

    /** +1 if a bone moved +x lands on his left (the model's +x as authored), set from the calibration shots. */
    private static final float EYE_SIDE = 1F;

    /** The look he wears in the fight when he is not talking. */
    private static Look silentLook(PaponBossEntity boss) {
        BossState s = boss.getBossState();
        return FightFace.named(s == BossState.DEATH ? "shame" : s == BossState.EXIT_STUMBLE || s == BossState.STAGGER ? "woozy" : s == BossState.WINDED ? "winded"
                : !boss.isPhaseTwo() ? s == BossState.IDLE ? "neutral" : "defiant" : s == BossState.IDLE ? boss.muertosFight() ? "intense" : boss.isPhaseThree() ? "cold" : "sly" : "boil");
    }

    /** 0..1: a blink every 3-5 s (a quick close, a slower open). */
    private static float blink(int id, double now) {
        int period = 64 + Math.floorMod(id * 37, 40);
        return closing((now + Math.floorMod(id * 13, period)) % period);
    }

    /** ...and as his mind changes. */
    private static float minded(float since) { return since < 0 ? 0 : closing(since); }

    private static float closing(double ph) { return ph < 1.5 ? (float) (ph / 1.5) : ph < 4.5 ? (float) (1 - (ph - 1.5) / 3.0) : 0; }

    /** 0..1: a nerve that jumps two or three times, then leaves him alone a while. */
    private static float twitch(int id, double now) {
        double ph = (now + id * 7) % 31;
        return ph > 9 ? 0 : (float) Math.max(0, Math.sin(ph * 2.1));
    }

    private static void lid(CoreGeoBone b, float amount) {
        if (b == null) return;
        // the lid hinges 1 px over the eye: 1/3 of its height reaches the top of the eye, 2/3 covers it
        float s = amount <= 0.001F ? 0 : 0.2F + 0.47F * Mth.clamp(amount, 0, 1);
        b.setScaleX(s > 0 ? 1 : 0);
        b.setScaleY(s);
        b.setScaleZ(s > 0 ? 1 : 0);
    }

    private static void corner(CoreGeoBone b, float up, float open, float side) {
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

    private static void scale(CoreGeoBone b, float k) {
        if (b == null) return;
        b.setScaleX(k);
        b.setScaleY(k);
        b.setScaleZ(k);
    }
}
