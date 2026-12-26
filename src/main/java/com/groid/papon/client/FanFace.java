package com.groid.papon.client;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.client.ColiseumCrowdRenderer.Pose;
import net.minecraft.util.Mth;

import static com.groid.papon.client.ColiseumCrowdRenderer.rnd;

/**
 * The faces in the stands (tools/fan_face.py: the mariachi's own mouth, Papon's corners and lids, eyes that look about, tears): how each bone stands for a {@link Pose}, and what
 * they feel, always moving, no two of them alike. Pure: the simulator draws them by the same numbers.
 */
public final class FanFace {
    private FanFace() {}

    /** What a whole house of them is going through; which of the faces below each one has is his own dice. */
    public static final int STUNNED = 0, GRIEF = 1, STORM = 2, SHOUT = 3, LAUGH = 4, FAREWELL = 5, PANIC = 6, CALLS = 7;

    private static final int SHOCK = 0, SOB = 1, PLEAD = 2, DOWN = 3, BRAVE = 4, FEAR = 5, CHANT = 6, SMILE = 7, SCREAM = 8, CALL = 9;
    private static final int[][] MIX = {{SHOCK, SHOCK, SHOCK, SHOCK, SHOCK, SHOCK, SHOCK, PLEAD, PLEAD, FEAR}, {SOB, SOB, SOB, SOB, PLEAD, PLEAD, PLEAD, PLEAD, DOWN, DOWN, DOWN, BRAVE},
            {FEAR, FEAR, FEAR, FEAR, FEAR, PLEAD, PLEAD, SOB, SOB, SHOCK}, {CHANT, CHANT, CHANT, CHANT, CHANT, CHANT, CHANT, PLEAD, SOB, SOB}, {SMILE, SMILE, SMILE, SMILE, SOB, PLEAD}, {DOWN, DOWN, DOWN, DOWN, BRAVE, BRAVE, SOB, SOB, PLEAD, PLEAD}, {SCREAM, SCREAM, SCREAM, SCREAM, SCREAM, SCREAM, FEAR, FEAR, FEAR, PLEAD}, {CALL}};

    /** From one "PA-PÓN!" to the next (tools/gen_end_sounds.py names: every fourth beat of the song). */
    public static final float NAME = 50.1F;

    /** Into what the house feels, by {@code k}; {@code t} any clock (it standing still, so do they), {@code name} how far they are through his name (0..1). */
    public static void feel(Pose p, int seed, float t, int act, float k, float name) {
        if (k <= 0) return;
        float r = rnd(seed, 51), r2 = rnd(seed, 52), r3 = rnd(seed, 53), a = r * 40;
        int[] mix = MIX[act];
        Pose q = new Pose();
        q.set(p, p, 1);
        float shake = Mth.sin(t * 2.3F + a), slow = Mth.sin(t * 0.11F + a), sob = Math.max(0, Mth.sin(t * (0.30F + 0.08F * r2) + a)), fit = 0.5F + 0.5F * Mth.sin(t * 0.047F + a * 3);
        q.wide = 1;
        q.lookX = 0.25F * Mth.sin(t * 0.05F + a);
        switch (mix[(int) (rnd(seed * 7 + act, 54) * 0.9999F * mix.length)]) {
            case SHOCK -> {
                // it has not gone in
                q.brow = 1.9F;
                q.tilt = -6;
                q.eye = 0.72F;
                q.mouth = 2.5F + 0.9F * r2 + 0.15F * slow;
                q.wide = 0.82F;
                q.smile = -0.5F;
                q.torsoX = -5;
                if (r3 < 0.45F) hands(q);
            }
            case SOB -> {
                // all the way down and up again, in fits
                float h = sob * (0.45F + 0.55F * fit);
                q.lid = 0.62F + 0.3F * h;
                q.brow = 0.9F + 0.5F * h;
                q.tilt = -17;
                q.mouth = 0.7F + 2.7F * h;
                q.wide = 1.02F;
                q.smile = -1.35F;
                q.tears = 1;
                q.torsoX = 7 + 7 * h;
                q.bodyS = 1 - 0.035F * h;
                q.torsoZ = 2 * slow;
            }
            case PLEAD -> {
                // his lip goes
                q.brow = 1.4F;
                q.tilt = -19;
                q.lid = 0.12F;
                q.lookY = -0.35F;
                q.eye = 1.1F;
                q.mouth = 0.6F + 0.8F * Math.abs(Mth.sin(t * 0.9F + a)) * (0.4F + 0.6F * fit);
                q.smile = -1.45F + 0.2F * shake * fit;
                q.tears = 0.55F + 0.4F * r2;
                q.armRX = q.armLX = -64 + 2 * slow;
                q.armRY = -34;
                q.armLY = 34;
                q.slide = 3;
                q.torsoX = 3;
            }
            case DOWN -> {
                q.lid = 0.52F;
                q.lookY = 0.75F;
                q.brow = 0.3F;
                q.tilt = -13;
                q.mouth = 0.12F + 0.35F * sob * fit;
                q.smile = -1.0F;
                q.tears = 0.4F + 0.3F * r2;
                q.torsoX = 15 + 3 * sob * fit;
            }
            case BRAVE -> {
                // not in front of everybody
                q.lid = 0.22F;
                q.brow = -0.1F;
                q.tilt = 6;
                q.mouth = 0.1F;
                q.smile = -0.45F - 0.6F * fit + 0.12F * shake * fit;
                q.wide = 0.86F;
                q.tears = 0.3F * r3;
                q.torsoX = -4;
                q.armRX = -62;
                q.armRY = -40;
                q.slide = 3;
                q.armLZ = -8;
            }
            case FEAR -> {
                float dart = rnd(seed * 13 + (int) Math.floor(t / 9 + r * 9), 55) * 2 - 1;
                q.brow = 1.7F;
                q.tilt = -12;
                q.eye = 0.7F;
                q.lookX = dart;
                q.lookY = -0.5F * r2;
                q.mouth = 1.7F + 0.5F * shake;
                q.wide = 1.08F;
                q.smile = -1.1F;
                q.torsoX = 6;
                q.torsoZ = 1.4F * shake + 5 * dart * r3;
                q.yaw = 14 * dart;
                if (r3 < 0.35F) hands(q);
            }
            case SCREAM -> {
                // it is the end of the world: up on his feet, his hands to his head or over it, round at this and at that
                float dart = rnd(seed * 11 + (int) Math.floor(t / 13 + r * 13), 55) * 2 - 1, yell = 0.5F + 0.5F * Mth.sin(t * (0.21F + 0.09F * r2) + a), beat = Mth.sin(t * 0.75F + a);
                q.brow = 2.1F;
                q.tilt = -15;
                q.eye = 0.66F;
                q.lookX = dart;
                q.lookY = -0.7F * r2;
                q.mouth = 1.3F + 2.4F * yell + 0.25F * shake;
                q.wide = 1.06F - 0.12F * yell;
                q.smile = -1.25F;
                q.tears = r3 < 0.5F ? 0.8F : 0;
                q.torsoX = -5 + 5 * beat * r2;
                q.torsoZ = 7 * Mth.sin(t * 0.34F + a);
                q.yaw = 30 * dart;
                q.rootY = 1.3F * Math.abs(beat);
                if (r3 < 0.42F) hands(q);
                else {
                    q.armRX = -148 + 24 * beat;
                    q.armLX = -148 - 24 * beat;
                    q.armRZ = 18;
                    q.armLZ = -18;
                }
            }
            case CALL -> {
                // up on his feet, on his own, out of all of them sitting there: his hands up round his mouth, and his whole chest in it
                float n = (name + 0.02F * r2) % 1, pa = bump(n, 0.0F, 0.10F), pon = bump(n, 0.12F, 0.46F);
                q.rootY = 5.5F + 1.2F * pon;
                q.leg = 0;
                q.mouth = 0.15F + 2.2F * pa + 3.6F * pon;
                q.wide = 1.02F - 0.30F * pon;
                q.smile = -0.9F;
                q.lid = 0.12F + 0.5F * pon;
                q.brow = 1.2F + 0.6F * pon;
                q.tilt = -18;
                q.tears = 1;
                q.torsoX = 7 - 15 * pon;
                q.torsoZ = 1.5F * slow;
                q.armRX = -118 - 14 * pon;
                q.armLX = -118 - 14 * pon;
                q.armRY = -14;
                q.armLY = 14;
                q.armRZ = 15;
                q.armLZ = -15;
                q.slide = 2;
            }
            case CHANT -> {
                // "PA-PÓN!": shut, wide, shut, round; and they are crying
                float n = (name + 0.05F * r2) % 1, pa = bump(n, 0.0F, 0.10F), pon = bump(n, 0.12F, 0.42F), rest = n > 0.45F ? sob * fit : 0;
                q.mouth = 0.2F + 2.3F * pa + 3.5F * pon + 1.6F * rest;
                q.wide = 1.04F - 0.32F * pon;
                q.smile = -0.75F - 0.5F * rest;
                q.lid = 0.18F + 0.45F * pon;
                q.brow = 1.0F + 0.5F * pon;
                q.tilt = -15;
                q.tears = 0.6F + 0.4F * r3;
                q.torsoX = 6 - 10 * pon;
                q.leg = 0;
                q.rootY = 1.6F * pon;
                q.armRX = r3 < 0.6F ? -112 - 50 * pon : -40;
                q.armRZ = 16;
                if (r2 < 0.3F) { q.armLX = -112 - 50 * pon; q.armLZ = -16; }
            }
            default -> {
                // laughing, with it still running down his face
                float ha = Math.abs(Mth.sin(t * 0.62F + a));
                q.mouth = 0.8F + 1.7F * ha;
                q.smile = 1.15F;
                q.lid = 0.42F;
                q.brow = 1.0F;
                q.tilt = -14;
                q.tears = 0.85F;
                q.torsoX = 4 + 3 * ha;
                q.bodyS = 1 - 0.02F * ha;
            }
        }
        q.cried = t + r * 300;
        p.set(p, q, Math.min(1, k));
    }

    private static float bump(float n, float from, float to) { return n <= from || n >= to ? 0 : Math.min(1, Mth.sin((n - from) / (to - from) * Mth.PI) * 1.35F); }

    /** Both to the sides of his head. */
    private static void hands(Pose q) {
        q.armRX = q.armLX = -166;
        q.armRY = -24;
        q.armLY = 24;
        q.armRZ = 16;
        q.armLZ = -16;
    }

    /** Nobody's face is ever still: whoever is shouting shuts his mouth between, and they blink. */
    static void alive(Pose p, int seed, float t) {
        float r = rnd(seed, 56) * 90, fear = p.fear;
        p.fear = 0;
        if (fear > 0) {
            // screaming: his whole face goes into it, and it does not shut, only gets wider; his eyes on him, and then anywhere but
            float cry = 0.5F + 0.5F * Mth.sin(t * (0.42F + 0.3F * rnd(seed, 57)) + r), dart = Mth.sin(t * 0.23F + r) > 0.2F ? 1 : -1;
            p.mouth = Mth.lerp(fear, p.mouth, 3.0F + 1.7F * cry);
            p.wide = Mth.lerp(fear, p.wide, 0.80F + 0.1F * cry);
            p.smile = Mth.lerp(fear, p.smile, -1.0F);
            p.brow = Mth.lerp(fear, p.brow, 2.1F);
            p.tilt = Mth.lerp(fear, p.tilt, -13);
            p.eye = Mth.lerp(fear, p.eye, 0.7F);
            p.lookX = Mth.lerp(fear, p.lookX, 0.6F * dart);
            p.lid = Mth.lerp(fear, p.lid, 0);
            if (fear > 0.5F) return;
        }
        if (p.mouth > 0.9F) {
            float m = 0.5F + 0.5F * Mth.sin(t * (0.55F + 0.2F * rnd(seed, 57)) + r);
            p.mouth *= 0.45F + 0.55F * m;
            p.wide = 1.06F - 0.2F * m;
            p.smile = Math.max(p.smile, 0.5F);
        }
        if (p.lid < 0.6F && (t + r * 3) % 78 < 3) p.lid = 1;
    }

    /** What {@link #bones} says, in order. */
    public static final int BROW_Y = 0, BROW_TILT = 1, LIP = 2, IN = 3, TEETH = 4, TONGUE = 5, WIDE = 6, CORNER_Y = 7, CORNER_X = 8, CORNER_TURN = 9, LID = 10, EYE_X = 11, EYE_Y = 12, EYE = 13, TEAR = 14, COUNT = 22;

    /** How his face's bones stand (px and degrees, the right side's; the left is its mirror; as BossFace.mouth, corner, lid). */
    public static float[] bones(Pose p) {
        float[] f = new float[COUNT];
        float open = Math.max(0, p.mouth), up = p.smile;
        f[BROW_Y] = Math.max(-0.3F, p.brow) + 3 * Math.abs(Mth.sin(p.tilt * Mth.DEG_TO_RAD));
        f[BROW_TILT] = p.tilt;
        f[LIP] = -open;
        f[IN] = Math.max(0.001F, open - 0.1F);
        f[TEETH] = Mth.clamp(open * 1.4F - 0.2F, 0, 1);
        f[TONGUE] = Mth.clamp(open - 0.7F, 0, 1);
        f[WIDE] = p.wide;
        f[CORNER_Y] = up > 0 ? up * (1 - 0.25F * Math.min(open, 2)) : up * (1 + 0.3F * Math.min(open, 2));
        f[CORNER_X] = Math.max(0, up) * 0.4F;
        f[CORNER_TURN] = up * 22;
        f[LID] = p.lid <= 0.01F ? 0 : 0.2F + 0.47F * Math.min(1, p.lid);
        f[EYE_X] = Mth.clamp(p.lookX, -1, 1) * 0.8F;
        f[EYE_Y] = -Mth.clamp(p.lookY, -1, 1) * 0.6F;
        f[EYE] = p.eye;
        // two down either cheek (client/Tears): {how far down, how long}; the less he cries, the fewer
        for (int i = 0; i < 4; i++) {
            float go = p.cried / (46 + 9 * i) + i * 0.37F, u = go - Mth.floor(go);
            boolean runs = p.tears > 0.02F && (i < 2 || p.tears > 0.45F) && u < 0.90F;
            f[TEAR + 2 * i] = -13.2F * Tears.down(u);
            f[TEAR + 2 * i + 1] = runs ? 0.25F * Tears.full(u) + 0.75F * Math.min(1, Tears.down(u) * 5) : 0;
        }
        return f;
    }

    /** How far they are through his name; {@code from}: the tick the first one starts on. */
    public static float name(float t, float from) { return t < from ? 0 : (t - from) % NAME / NAME; }

    static float ease(float t, float from, float to) { return AuraScene.ramp(t, from, to); }
}
