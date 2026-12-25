package com.groid.papon.client;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Tears that run (2026-12-25, the user of two blue lines that did not move: "look bad"): they well up along the lid, one breaks, goes down his cheek in fits, with its wet way behind it,
 * hangs off his chin, and drops; and the next. Pure: the band's (client/MariachiRenderer, over their own bones) and the simulator's; the stands' have the same way down
 * (client/FanFace).
 */
public final class Tears {
    private Tears() {}

    /** Which of the sheet's colours (tools/gen_wounds.py: ink_film, ink_tear, ink_glint). */
    public static final int FILM = 0, TEAR = 1, GLINT = 2;
    public static final String[] INK = {"ink_film", "ink_tear", "ink_glint"};

    /** From his lid to his chin (px). */
    private static final float LID = 17.5F, CHIN = 4.1F;

    static float rnd(int i, int k) { return ColiseumCrowdRenderer.rnd(i * 31 + 5, k + 90); }

    /** How far down his face one of them is, {@code u} of its life gone (0..1; the last tenth it is off his chin): it goes, sticks, and goes. */
    static float down(float u) {
        if (u < 0.26F) return 0;
        float v = (u - 0.26F) / 0.64F;
        return v < 0.34F ? 0.30F * smooth(v / 0.34F) : v < 0.50F ? 0.30F + 0.03F * (v - 0.34F) / 0.16F : 0.33F + 0.67F * (float) Math.pow((v - 0.50F) / 0.50F, 1.5);
    }

    /** How full it is: it grows on the lid until it is too heavy. */
    static float full(float u) { return u < 0.26F ? smooth(u / 0.26F) : 1; }

    private static float smooth(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    /** {x, y, z, wide, high, deep, ink}: boxes on the front of his body (px, the geo files' way round), {@code t} his own clock. */
    public static List<float[]> face(float t, int seed) {
        List<float[]> l = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            float eye = side == 0 ? -4.6F : 4.6F;
            // it stands along the lid, and never still
            float wet = 0.42F + 0.14F * Mth.sin(t * 0.23F + side * 2 + seed);
            box(l, eye - 2.1F, LID - 0.55F, -8.19F, 4.2F, wet, 0.1F, TEAR);
            box(l, eye - 1.0F + 0.9F * Mth.sin(t * 0.09F + seed), LID - 0.55F + wet * 0.45F, -8.24F, 0.45F, 0.22F, 0.1F, GLINT);
            for (int i = 0; i < 3; i++) {
                int k = seed * 6 + side * 3 + i;
                float life = 52 + 30 * rnd(k, 1), go = t / life + rnd(k, 2) + i / 3F, u = go - Mth.floor(go);
                int nth = Mth.floor(go) * 7 + k;
                float at = eye + (rnd(nth, 3) - 0.5F) * 3.0F, y = LID - 0.3F - (LID - 0.3F - CHIN) * down(u), fat = (0.5F + 0.5F * full(u)) * (0.95F + 0.35F * rnd(nth, 4));
                float x = at + bend(y, nth);
                if (u > 0.90F) {
                    // off his chin, and gone
                    float q = (u - 0.90F) * life;
                    box(l, x - 0.35F, CHIN - 0.8F - 0.30F * q - 0.16F * q * q, -8.7F, 0.7F, 0.95F, 0.6F, TEAR);
                    continue;
                }
                // its way down, narrower the further back
                float back = Math.min(LID - 0.3F - y, 6.5F);
                for (int j = 0; j < 5 && back > 0.4F; j++) {
                    float a = y + 0.5F + back * j / 5, wide = 0.62F - 0.09F * j;
                    box(l, at + bend(a, nth) - wide / 2, a, -8.17F, wide, back / 5 + 0.05F, 0.08F, j < 2 ? TEAR : FILM);
                }
                box(l, x - fat / 2, y - 0.55F * fat, -8.36F, fat, 1.25F * fat, 0.3F, TEAR);
                box(l, x - fat * 0.30F, y + 0.12F * fat, -8.42F, fat * 0.34F, fat * 0.40F, 0.1F, GLINT);
            }
        }
        return l;
    }

    private static float bend(float y, int seed) { return 0.38F * Mth.sin(y * 0.75F + seed * 1.7F) + 0.16F * Mth.sin(y * 1.9F + seed); }

    private static void box(List<float[]> l, float x, float y, float z, float w, float h, float d, int ink) { l.add(new float[]{x, y, z, w, h, d, ink}); }
}
