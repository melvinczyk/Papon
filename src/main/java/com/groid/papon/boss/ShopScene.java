package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 8 of docs/FIGHT_CUTSCENES_HANDOFF.md, after the finale (BossState.P6_OPEN): his ghost at his own window, hat and apron on, open for business. A pure timeline, as
 * DeathScene: who is where, what is lit, where the two coupons and the taco are. In the truck's own blocks (the window 0 0 0, out +z, x to the left of the line looking out).
 */
public final class ShopScene {
    private ShopScene() {}

    /** Where he cooks; you, at the head of the line for once; the little one, up beside you. */
    public static final Vec3 COOK = new Vec3(0, 1, -2.6), YOU = new Vec3(1.0, 0, 1.75), SPOT = new Vec3(-0.75, 0, 1.0), FROM = new Vec3(-4.2, 0, 5.4);
    /** The griddle, behind him; the counter; where a coupon hangs for him to read it. */
    public static final Vec3 GRIDDLE = new Vec3(-1, 1.56, -6.0), COUNTER = new Vec3(0.35, 1.62, -0.75), READ = new Vec3(0.66, 2.0, -0.5), BAD = new Vec3(-0.92, 2.08, -0.42);

    public static boolean on(BossState s) { return s == BossState.P6_OPEN; }

    public static int at(String beat) { return VoiceLines.beat("open." + beat, 0); }

    /** "Tonight": how dark it is out there, whatever the hour (client/NightLight). */
    public static final float NIGHT = 0.62F;

    public static int length() { return VoiceLines.beat("open.end", BossState.P6_OPEN.duration); }

    public static float ramp(float t, float a, float b) { return DeathScene.ramp(t, a, b); }

    /** How far the lights of the place are up: all at once, when the flower lands. */
    public static float lit(float t) { return ramp(t, at("light"), at("light") + 5); }

    /** The marigold that comes down on his counter: side to side, as they do; nothing once it has gone up in the light. */
    public static Vec3 petal(float t) {
        float k = Mth.clamp(t / at("touch"), 0, 1);
        double y = Mth.lerp(k, 6.4, COUNTER.y + 0.02), a = t * 0.13;
        return new Vec3(COUNTER.x + (1.5 * Math.sin(a) + 0.8) * (1 - k * k), y, COUNTER.z + (1.4 + 0.7 * Math.cos(a * 0.8)) * (1 - k * k * k));
    }

    // ------------------------------------------------------------------ the little one

    private static final int HOPS = 4;

    /** Four hops, from behind you to beside you. */
    public static Vec3 little(float t) {
        float k = Mth.clamp((t - at("little")) / 30F, 0, 1);
        return FROM.lerp(SPOT, k).add(0, k > 0 && k < 1 ? 0.42 * Math.abs(Math.sin(Math.PI * HOPS * k)) : 0, 0);
    }

    public static boolean littleThere(float t) { return t >= at("little"); }

    /** The way he faces (0 is out, 180 the window). */
    public static float littleYaw(float t) { return Mth.lerp(ramp(t, at("little") + 22, at("little") + 32), 218, 180); }

    // ------------------------------------------------------------------ yours

    /** Your coupon: where, turned about up and over, how big; null when it is nowhere. It is the one he left you. */
    public static double[] coupon(float t) {
        float a = at("coupon"), read = at("read"), took = at("took");
        if (t < a || t >= took + 9) return null;
        double k = ramp(t, a, read), up = 0.7 * Math.sin(Math.PI * k), gone = ramp(t, took, took + 9);
        Vec3 from = YOU.add(0.33, 1.05, -0.6), p = from.lerp(READ, k).add(0, up + 0.03 * Math.sin(t * 0.16) * k, 0);
        // read, and in under his apron
        p = p.lerp(COOK.add(0.1, 1.15, 0.9), gone);
        // its words to him, then half a turn: to you
        double turn = 180 - 360 * (1 - k) * 0.5;
        return new double[]{p.x, p.y, p.z, turn, -14 * (1 - gone), ramp(t, a, a + 6) * (1 - 0.8 * gone)};
    }

    /** What you came for: up off the griddle behind him and round his side, into his hand ({@code hand}; he does not look); over the counter; into yours. */
    public static double[] taco(float t, Vec3 hand) {
        float up = at("cook") + 5, caught = at("flip"), out = at("give"), given = at("given");
        if (t < up) return null;
        Vec3 palm = hand.add(0, 0.24, 0), yours = YOU.add(0.33, 1.14, -0.66);
        if (t < caught) {
            double k = (t - up) / (caught - up);
            Vec3 p = GRIDDLE.add(0, 0.25, 0).lerp(palm, k).add(-0.5 * Math.sin(Math.PI * k), 0.72 * 4 * k * (1 - k), 0);
            return new double[]{p.x, p.y, p.z, 90, 540 * k, Math.min(1, 0.3 + k * 2)};
        }
        if (t < out) return new double[]{palm.x, palm.y - 0.05 * Math.max(0, 1 - Math.abs(t - caught - 3) / 3), palm.z, 90 - 70 * ramp(t, out - 7, out), 0, 1};
        double k = Mth.clamp((t - out) / (given - out), 0, 1);
        Vec3 p = palm.lerp(yours, k).add(0, 0.42 * 4 * k * (1 - k), 0);
        return new double[]{p.x, p.y, p.z, 20 + 340 * k * k * (3 - 2 * k), 0, 1};
    }

    /** The little one's, the same as ever: out of his pack, over the counter, up in front of him to read; and when it has been read, flat on its face on the wood. As {@link #coupon}. */
    public static double[] voucher(float t) {
        float out = at("out"), fake = at("fake"), said = at("fraud") + 9;
        if (t < out) return null;
        double pop = ramp(t, out, out + 5), k = ramp(t, out + 10, fake), down = ramp(t, said, said + 7);
        Vec3 p = SPOT.add(0, 0.95 + 0.5 * pop, -0.6).lerp(BAD, k).add(0, 0.35 * Math.sin(Math.PI * k) + 0.02 * Math.sin(t * 0.18) * k * (1 - down), 0);
        p = p.lerp(new Vec3(BAD.x, 1.53, -0.72), down * down);
        return new double[]{p.x, p.y, p.z, 180 + 360 * (1 - pop) + 14 * down, Mth.lerp(down * down, -14, -90), 0.3 + 0.7 * pop};
    }

    /** You: at the counter; your hand up for it; and you look round at who is beside you. */
    public static DeathScene.You you(float t) {
        float give = ramp(t, at("coupon") - 8, at("coupon")) * (1 - ramp(t, at("read") - 14, at("read"))), take = ramp(t, at("given") - 14, at("given") - 4);
        float look = ramp(t, at("little") + 26, at("little") + 38) * (1 - ramp(t, at("out") + 6, at("fake"))) + ramp(t, at("tremble") + 6, at("tremble") + 16) * (1 - ramp(t, at("back") - 4, at("back") + 6));
        float[] r = {-8 - 66 * Math.max(give, take), -6 * Math.max(give, take), 4}, l = {-4, 0, -4};
        return new DeathScene.You(YOU, 180, 52 * look, -12 + 16 * look, 0, 0, r, l, 0, 0);
    }
}
