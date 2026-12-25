package com.groid.papon.boss;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The fight is at dusk, whatever the world's clock says (2026-12-24, the user: "the fight should be at dusk regardless of the time, so the sky should be dusk"): from his
 * roar on; his own night (PaponBossEntity.night) goes over it, and the moon's. What the sky of it is made of, on a ball one block round; client/DuskSky draws it and so
 * does tools/fight_draw.py (FightDraw writes it down).
 */
public final class Dusk {
    private Dusk() {}

    /** The clock the world is drawn by. */
    public static final long TIME = 12000;
    /** What the daylight of {@link #TIME} is turned into, on everything the sky lights. */
    public static final float[] LIGHT = {1.17F, 0.98F, 0.83F};
    /** The same, as a share of noon's (the drawing's light has no clock). */
    public static final float[] NOON = {0.92F, 0.76F, 0.72F};
    /** Where it went down, degrees round from +x, and how far up it still is. */
    public static final float SUN = 180, SUN_UP = 7;

    /** Whether it is the fight. The year going round over his throne has days of its own (DeathScene). */
    public static boolean on(BossState s) { return !s.intro() && !(s.theEnd() && s.ordinal() >= BossState.P5_LOOSE.ordinal()); }

    /**
     * And from his moon on it is night, whatever happens (2026-12-24, the user of the last fight: "this fight needs to be at night regardless of what's happening"): 0 still dusk .. 1 night. It comes
     * down with the moon (TaleScene.moonrise), and stays till there is no guardian any more (DeathScene has days and nights of its own). {@code last}: he is in his last form, whatever he is doing.
     */
    public static float dark(BossState s, float t, boolean last) {
        if (!on(s)) return 0;
        if (s == BossState.P4_THRONE) return TaleScene.moonrise(s, t);
        if (TaleScene.on(s) && s != BossState.P4_BRETHREN) return 0;
        return last || s.phaseFour() || s.theEnd() ? 1 : 0;
    }

    /** What the moon makes of everything the sky lights, as {@link #LIGHT} and {@link #NOON} are the dusk's. */
    public static final float[] MOONLIGHT = {0.70F, 0.84F, 1.10F}, MOON_NOON = {0.60F, 0.74F, 1.02F};

    private static final float[] UP = {-90, -12, 0, 4, 9, 16, 26, 40, 62, 90};
    /** Up from under the ground, on the sun's side and away from it. */
    private static final float[][] WARM = {{0.36F, 0.20F, 0.22F}, {0.62F, 0.32F, 0.24F}, {1.00F, 0.62F, 0.30F}, {1.00F, 0.54F, 0.30F}, {0.96F, 0.43F, 0.35F}, {0.82F, 0.35F, 0.43F}, {0.72F, 0.34F, 0.47F}, {0.56F, 0.29F, 0.49F}, {0.35F, 0.22F, 0.45F}, {0.15F, 0.13F, 0.34F}},
            COOL = {{0.24F, 0.17F, 0.24F}, {0.40F, 0.26F, 0.32F}, {0.74F, 0.44F, 0.46F}, {0.70F, 0.40F, 0.48F}, {0.61F, 0.35F, 0.50F}, {0.50F, 0.31F, 0.51F}, {0.52F, 0.30F, 0.50F}, {0.42F, 0.25F, 0.48F}, {0.29F, 0.20F, 0.43F}, {0.15F, 0.13F, 0.34F}};

    /** Its colour {@code k} rows up, {@code round} degrees from +x. */
    private static float[] colour(int k, float round) {
        float w = (float) Math.pow(0.5 + 0.5 * Mth.cos((round - SUN) * Mth.DEG_TO_RAD), 1.4);
        return new float[]{Mth.lerp(w, COOL[k][0], WARM[k][0]), Mth.lerp(w, COOL[k][1], WARM[k][1]), Mth.lerp(w, COOL[k][2], WARM[k][2])};
    }

    /** What is far away goes into this, looking {@code round} degrees from +x. */
    public static float[] haze(float round) { return colour(2, round); }

    private static void corner(float[] q, int i, float round, float up, float[] c, float a) {
        float r = round * Mth.DEG_TO_RAD, e = up * Mth.DEG_TO_RAD;
        q[i * 7] = Mth.cos(e) * Mth.cos(r);
        q[i * 7 + 1] = Mth.sin(e);
        q[i * 7 + 2] = Mth.cos(e) * Mth.sin(r);
        System.arraycopy(c, 0, q, i * 7 + 3, 3);
        q[i * 7 + 6] = a;
    }

    private static void patch(List<float[]> l, float round, float up, float wide, float high, float[] c, float a) {
        float[] q = new float[28];
        float w = wide / Math.max(0.2F, Mth.cos(up * Mth.DEG_TO_RAD));
        corner(q, 0, round - w, up - high, c, a);
        corner(q, 1, round - w, up + high, c, a);
        corner(q, 2, round + w, up + high, c, a);
        corner(q, 3, round + w, up - high, c, a);
        l.add(q);
    }

    private static float rnd(int i, int k) {
        int h = i * 0x9E3779B1 ^ k * 0x5BD1E995;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        return ((h ^ h >>> 13) & 0xFFFFFF) / (float) 0x1000000;
    }

    private static List<float[]> made, nights;

    /** The night's: up from under the ground. A blue that is nearly black, and paler down where the land would be. */
    private static final float[][] NIGHT = {{0.02F, 0.03F, 0.07F}, {0.04F, 0.06F, 0.13F}, {0.09F, 0.14F, 0.27F}, {0.08F, 0.12F, 0.25F}, {0.065F, 0.10F, 0.22F}, {0.05F, 0.08F, 0.19F}, {0.04F, 0.06F, 0.16F}, {0.03F, 0.045F, 0.13F}, {0.022F, 0.032F, 0.10F}, {0.018F, 0.025F, 0.085F}};

    /** What is far away goes into this at night. */
    public static float[] deep() { return NIGHT[2]; }

    /** The night over it, in the order it is laid down ({@link #sky} is under it, and shows through while it comes). */
    public static List<float[]> stars() {
        if (nights != null) return nights;
        List<float[]> l = new ArrayList<>();
        for (int k = 0; k + 1 < UP.length; k++) for (int i = 0; i < 24; i++) {
            float a = i * 15, b = a + 15;
            float[] q = new float[28];
            corner(q, 0, a, UP[k], NIGHT[k], 1);
            corner(q, 1, a, UP[k + 1], NIGHT[k + 1], 1);
            corner(q, 2, b, UP[k + 1], NIGHT[k + 1], 1);
            corner(q, 3, b, UP[k], NIGHT[k], 1);
            l.add(q);
        }
        // the road of them across the top, from one side of the bowl to the other: soft blocks of light, and the thick of the stars in it
        for (int i = 0; i < 54; i++) {
            float k = i / 53F, round = 30 + 180 * k + 10 * (rnd(i, 41) - 0.5F), up = 12 + 58 * Mth.sin(k * Mth.PI) + 9 * (rnd(i, 42) - 0.5F), w = 5 + 5 * rnd(i, 43);
            patch(l, round, up, w, w * 0.7F, i % 3 == 0 ? new float[]{0.42F, 0.34F, 0.66F} : new float[]{0.26F, 0.40F, 0.66F}, 0.075F);
        }
        for (int i = 0; i < 520; i++) {
            boolean road = i % 5 < 2;
            float k = rnd(i, 51), round = road ? 30 + 180 * k + 16 * (rnd(i, 52) - 0.5F) : 360 * k, up = road ? 12 + 58 * Mth.sin(k * Mth.PI) + 15 * (rnd(i, 53) - 0.5F) : 4 + 82 * (float) Math.pow(rnd(i, 53), 0.8);
            float big = rnd(i, 54), size = big > 0.965F ? 0.34F : big > 0.8F ? 0.21F : 0.12F + 0.05F * rnd(i, 55), hue = rnd(i, 56);
            patch(l, round, up, size, size, hue < 0.18F ? new float[]{1, 0.86F, 0.68F} : hue < 0.5F ? new float[]{0.70F, 0.84F, 1} : new float[]{1, 1, 1}, big > 0.8F ? 1 : 0.45F + 0.4F * rnd(i, 57));
            if (big > 0.965F) patch(l, round, up, size * 2.6F, size * 2.6F, new float[]{0.6F, 0.78F, 1}, 0.16F);
        }
        // a few long clouds low down, dark, their tops cold with the moon
        for (int i = 0; i < 26; i++) {
            float round = 360 * rnd(i, 61), up = 5 + 24 * (float) Math.pow(rnd(i, 62), 1.4), wide = 6 + 12 * rnd(i, 63), high = 0.6F + 0.03F * up;
            for (int j = 0; j < 3; j++) patch(l, round + (rnd(i * 3 + j, 64) - 0.5F) * wide * 1.3F, up + j * high * 1.2F, wide * (1 - 0.27F * j), high, j == 2 ? new float[]{0.24F, 0.33F, 0.50F} : new float[]{0.06F, 0.09F, 0.18F}, 0.5F - 0.08F * j);
        }
        return nights = l;
    }

    /** All of it, in the order it is laid down: four corners of {x y z r g b a} to a piece. */
    public static List<float[]> sky() {
        if (made != null) return made;
        List<float[]> l = new ArrayList<>();
        for (int k = 0; k + 1 < UP.length; k++) for (int i = 0; i < 24; i++) {
            float a = i * 15, b = a + 15;
            float[] q = new float[28];
            corner(q, 0, a, UP[k], colour(k, a), 1);
            corner(q, 1, a, UP[k + 1], colour(k + 1, a), 1);
            corner(q, 2, b, UP[k + 1], colour(k + 1, b), 1);
            corner(q, 3, b, UP[k], colour(k, b), 1);
            l.add(q);
        }
        // the first of them out, high up
        for (int i = 0; i < 90; i++) patch(l, 360 * rnd(i, 1), 44 + 44 * rnd(i, 2), 0.16F + 0.12F * rnd(i, 3), 0.16F + 0.12F * rnd(i, 3), new float[]{1, 0.96F, 0.90F}, 0.35F + 0.5F * rnd(i, 4));
        // it, going, and the light round it
        patch(l, SUN, SUN_UP, 17, 13, new float[]{1, 0.60F, 0.28F}, 0.16F);
        patch(l, SUN, SUN_UP, 10, 8.5F, new float[]{1, 0.70F, 0.32F}, 0.24F);
        patch(l, SUN, SUN_UP, 5, 5, new float[]{1, 0.88F, 0.55F}, 1);
        // long flat clouds, lit from under, a block at a time
        for (int i = 0; i < 46; i++) {
            float round = 360 * rnd(i, 11), up = 7 + 44 * (float) Math.pow(rnd(i, 12), 1.3), wide = 4 + 11 * rnd(i, 13), high = 0.5F + 0.03F * up;
            float w = 0.5F + 0.5F * Mth.cos((round - SUN) * Mth.DEG_TO_RAD);
            float[] lit = {Mth.lerp(w, 0.80F, 1.00F), Mth.lerp(w, 0.47F, 0.62F), Mth.lerp(w, 0.58F, 0.46F)}, top = {lit[0] * 0.66F, lit[1] * 0.62F, lit[2] * 0.86F};
            for (int j = 0; j < 3; j++) patch(l, round + (rnd(i * 3 + j, 14) - 0.5F) * wide * 1.3F, up + j * high * 1.2F, wide * (1 - 0.27F * j), high, j == 0 ? lit : top, 0.46F - 0.08F * j);
        }
        return made = l;
    }
}
