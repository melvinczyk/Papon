package com.groid.papon.finale.client;

import com.groid.papon.finale.client.MobActs.Clip;
import com.groid.papon.finale.client.MobActs.Pose;
import net.minecraft.util.Mth;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How the party's mobs move (2026-12-22, the user: "a lot of bosses dont even have animations", "theres no good poses, and bosses are kinda just
 * standing there"): idles that breathe and shift their weight, one way of dancing or cheering each ("party"; nobody bounces to the beat), one
 * pose each for the group photo ("photo"), and the acts of whoever has a bit. Written on a skeleton ({@link MobRig}: hands and feet to places,
 * in parts of the body's height), so one move suits many models; laid over the mob's own animation, or over one of its mod's by name.
 */
final class MobMoves {
    private MobMoves() {}

    // ------------------------------------------------------------------ time

    static float sin(float t, float period, float phase) { return Mth.sin((t / period + phase) * Mth.TWO_PI); }

    /** 0 .. 1 .. 0, once a period. */
    static float hill(float t, float period, float phase) { return 0.5F - 0.5F * Mth.cos((t / period + phase) * Mth.TWO_PI); }

    static float ease(float t, float a, float b) { float u = Mth.clamp((t - a) / (b - a), 0, 1); return u * u * (3 - 2 * u); }

    /** Into a pose: a little back first, there with a swing past it, settled. */
    static float snap(float t, float a, float b) {
        float u = Mth.clamp((t - a) / (b - a), 0, 1.6F);
        if (u < 0.28F) return -0.10F * Mth.sin(u / 0.28F * Mth.PI);
        float v = (u - 0.28F) / 0.72F;
        return 1 - (float) Math.exp(-5.2 * v) * Mth.cos(v * 5.5F);
    }

    /** Held at each end, quick between: a square wave with soft corners, -1 .. 1. */
    static float swap(float t, float period, float phase) { return (float) Math.tanh(3.2 * sin(t, period, phase)); }

    // ------------------------------------------------------------------ standing about: "idle" (loops of 80)

    /** On its feet: the weight from one leg to the other, the shoulders after it, breath, a look round, the arms hanging late. {@code k}: how much. */
    static Pose stand(float k, float phase) {
        return (r, t) -> {
            float w = sin(t, 80, phase), b = sin(t, 40, phase + 0.1F), look = swap(t, 80, phase + 0.3F);
            r.sway(0.024F * k * w, 0, 0.006F * k * b);
            r.lean(1.6F * k * b, 3.5F * k * sin(t, 80, phase - 0.12F), 2.6F * k * w);
            r.turn("armR", -5 * k * sin(t, 80, phase - 0.2F) - 2 * k * b, 0, 1.5F * k * b + 2 * k * w);
            r.turn("armL", 5 * k * sin(t, 80, phase - 0.2F) - 2 * k * b, 0, -1.5F * k * b + 2 * k * w);
            r.turn("head", 3 * k * b, 15 * k * look, -2.5F * k * w);
            tail(r, t, 12 * k, 80);
        };
    }

    /** On four feet or more: the body over its feet, the head up and about, the tail. */
    static Pose paws(float k, float phase) {
        return (r, t) -> {
            float w = sin(t, 80, phase), b = sin(t, 40, phase + 0.1F);
            r.sway(0.03F * k * w, 0.012F * k * b, 0.012F * k * sin(t, 80, phase + 0.25F));
            r.lean(1.8F * k * b, 3 * k * sin(t, 80, phase - 0.1F), 2.2F * k * w);
            r.turn("head", 6 * k * sin(t, 80, phase + 0.4F), 14 * k * swap(t, 80, phase + 0.3F), 5 * k * w);
            r.turn("jaw", 4 * k * (1 + b), 0, 0);
            tail(r, t, 14 * k, 80);
        };
    }

    /** Without feet: hung in the air. */
    static Pose hover(float k, float phase) {
        return (r, t) -> {
            r.go(0.014F * k * sin(t, 80, phase + 0.2F), 0.026F * k * sin(t, 80, phase), 0);
            r.tilt(2.2F * k * sin(t, 40, phase), 5 * k * sin(t, 80, phase + 0.1F), 3 * k * sin(t, 80, phase - 0.1F));
            r.turn("head", 4 * k * sin(t, 40, phase + 0.3F), 12 * k * swap(t, 80, phase + 0.3F), 0);
            r.turn("armR", -6 * k * sin(t, 80, phase - 0.2F), 0, 3 * k * sin(t, 40, phase));
            r.turn("armL", 6 * k * sin(t, 80, phase - 0.2F), 0, -3 * k * sin(t, 40, phase));
            tail(r, t, 10 * k, 80);
        };
    }

    static void tail(MobRig r, float t, float deg, float period) {
        List<MobRig.Node> c = r.chain("tail");
        for (int i = 0; i < Math.min(8, c.size()); i++) r.turn(c.get(i).name, 0, deg * (0.5F + 0.12F * i) * sin(t, period, -0.09F * i), 0);
    }

    // ------------------------------------------------------------------ "walk" (loops of 40), for those whose own never starts

    static Pose walk(float k) {
        return (r, t) -> {
            float a = sin(t, 20, 0), b = sin(t, 10, 0.1F);
            r.lift(null);
            r.lean(4 * k, 4 * k * a, 2 * k * sin(t, 20, 0.25F));
            r.turn("legR", -30 * k * a, 0, 0);
            r.turn("legL", 30 * k * a, 0, 0);
            r.turn("shinR", 26 * k * Math.max(0, sin(t, 20, 0.25F)), 0, 0);
            r.turn("shinL", 26 * k * Math.max(0, -sin(t, 20, 0.25F)), 0, 0);
            r.turn("armR", 22 * k * a, 0, 0);
            r.turn("armL", -22 * k * a, 0, 0);
            r.turn("head", 2 * b, -4 * k * a, 0);
            r.go(0, 0.012F * k * Math.abs(sin(t, 20, 0.25F)), 0);
            tail(r, t, 14 * k, 20);
        };
    }

    /** A body that slides along: side to side from the head back. */
    static Pose slither(float k) {
        return (r, t) -> { r.tilt(2 * sin(t, 20, 0), 10 * k * sin(t, 20, 0), 5 * k * sin(t, 20, 0.2F)); r.go(0.03F * k * sin(t, 20, 0.25F), 0.012F * k * hill(t, 20, 0), 0); r.turn("head", 0, -14 * k * sin(t, 20, 0.1F), 0); tail(r, t, 26 * k, 20); };
    }

    // ------------------------------------------------------------------ "party" (loops of 64): each its own way

    /** Arms up and wide, waving over the crowd, rocking back. */
    static Pose cheer(float p) {
        return (r, t) -> {
            float w = sin(t, 64, p);
            r.sway(0.03F * w, 0, 0);
            r.lean(-7, 6 * sin(t, 64, p + 0.1F), 4 * w);
            r.aim("armR", 0.55F + 0.35F * sin(t, 32, p), 1, 0.25F, 1);
            r.aim("armL", 0.55F + 0.35F * sin(t, 32, p + 0.4F), 1, 0.25F, 1);
            r.aim("foreR", 0.25F + 0.5F * sin(t, 32, p - 0.1F), 1, 0.1F, 1);
            r.aim("foreL", 0.25F + 0.5F * sin(t, 32, p + 0.3F), 1, 0.1F, 1);
            r.turn("head", -10, 14 * sin(t, 64, p + 0.2F), 7 * w);
            r.turn("jaw", 14 + 8 * sin(t, 32, p), 0, 0);
            tail(r, t, 20, 32);
        };
    }

    /** One fist going up over everybody, the other hand on the hip. */
    static Pose fist(float p) {
        return (r, t) -> {
            float u = hill(t, 32, p), s = 1 - 2 * hill(t, 32, p);
            r.sway(-0.035F + 0.02F * s, 0, 0);
            r.lean(-3 - 5 * u, 16 * u - 6, 5 - 8 * u);
            r.aim("armR", 0.42F - 0.2F * u, 0.45F + 0.7F * u, 0.75F - 0.6F * u, 1);
            r.aim("foreR", -0.1F, 1, 0.3F - 0.3F * u, 1);
            r.hand("L", "legL", 0.10F, 0.05F, 0.02F, 1, 0.1F, -0.4F, 1);
            r.turn("head", -12 * u, -10 + 12 * u, 5);
            r.turn("jaw", 20 * u, 0, 0);
            tail(r, t, 16, 32);
        };
    }

    /** Clapping, up and in front, from side to side. */
    static Pose clap(float p) {
        return (r, t) -> {
            float side = sin(t, 64, p), o = (float) Math.pow(hill(t, 16, p), 0.7);
            r.sway(0.035F * side, 0, 0);
            r.lean(2, 13 * side, 5 * side);
            float out = 0.10F + 0.75F * o;
            r.aim("armR", out, 0.35F, 1, 1);
            r.aim("armL", out, 0.35F, 1, 1);
            r.aim("foreR", -0.55F + 0.9F * o, 0.45F, 0.8F, 1);
            r.aim("foreL", -0.55F + 0.9F * o, 0.45F, 0.8F, 1);
            r.turn("head", -3, 8 * side, -8 * side);
            tail(r, t, 16, 32);
        };
    }

    /** The twist: hips one way, shoulders the other, elbows in. */
    static Pose twist(float p) {
        return (r, t) -> {
            float a = sin(t, 32, p), low = hill(t, 64, p);
            r.sway(0.03F * a, -0.035F * low, 0);
            r.lean(5 + 5 * low, 26 * a, 4 * a);
            r.aim("armR", 0.45F, -0.75F, 0.55F + 0.6F * a, 1);
            r.aim("armL", 0.45F, -0.75F, 0.55F - 0.6F * a, 1);
            r.aim("foreR", 0.25F - 0.5F * a, 0.15F, 1, 1);
            r.aim("foreL", 0.25F + 0.5F * a, 0.15F, 1, 1);
            r.turn("head", 4, -20 * a, 6 * sin(t, 64, p));
            tail(r, t, 24, 32);
        };
    }

    /** Both arms overhead, slowly from side to side, as at the end of a concert. */
    static Pose wave(float p) {
        return (r, t) -> {
            float a = sin(t, 64, p), l = sin(t, 64, p - 0.07F);
            r.sway(0.045F * a, 0, 0);
            r.lean(-2, 0, -9 * a);
            for (String s : new String[]{"R", "L"}) {
                float o = s.equals("R") ? -1 : 1;
                r.aim("arm" + s, 0.22F + 0.62F * o * l, 1, 0.12F, 1);
                r.aim("fore" + s, 0.05F + 0.8F * o * sin(t, 64, p - 0.12F), 1, 0.05F, 1);
            }
            r.turn("head", -9, 0, -10 * l);
            r.turn("jaw", 8 + 6 * a, 0, 0);
            tail(r, t, 18, 64);
        };
    }

    /** Saturday night: the finger up and out, down across; the hip out the other way. */
    static Pose disco(float p) {
        return (r, t) -> {
            float a = 0.5F + 0.5F * swap(t, 32, p);
            r.sway(0.05F * (2 * a - 1), 0, 0);
            r.lean(0, -20 + 34 * a, 5 - 13 * a);
            r.aim("armR", -0.45F + 1.35F * a, -0.55F + 1.55F * a, 0.75F - 0.4F * a, 1);
            r.aim("foreR", -0.65F + 1.5F * a, -0.6F + 1.6F * a, 0.6F - 0.4F * a, 1);
            r.hand("L", "legL", 0.10F, 0.05F, 0.02F, 1, 0.1F, -0.5F, 1);
            r.turn("head", 9 - 20 * a, 14 - 38 * a, 0);
            tail(r, t, 20, 32);
        };
    }

    /** Like a machine: one joint at a time, stop, the next. */
    static Pose robot(float p) {
        return (r, t) -> {
            float a = 0.5F + 0.5F * swap(t, 64, p), b = 0.5F + 0.5F * swap(t, 64, p + 0.25F), c = swap(t, 32, p + 0.1F);
            r.lean(0, 18 * (2 * b - 1), 0);
            r.aim("armR", 1, -0.1F, 0.1F, 1);
            r.aim("armL", 1, -0.1F, 0.1F, 1);
            r.aim("foreR", 0.12F, 2 * a - 1, 0.25F, 1);
            r.aim("foreL", 0.12F, 1 - 2 * a, 0.25F, 1);
            if (r.node("foreR") == null) { r.aim("armR", 1, 1.2F * (2 * a - 1), 0.4F, 1); r.aim("armL", 1, -1.2F * (2 * a - 1), 0.4F, 1); }
            r.turn("head", 0, 32 * (1 - 2 * a), 6 * c);
        };
    }

    /** The head going, hair or none, the knees after it. */
    static Pose bang(float p) {
        return (r, t) -> {
            float d = hill(t, 21.333F, p), l = hill(t, 21.333F, p - 0.1F);
            r.sway(0, -0.02F * d, -0.02F * d);
            r.lean(8 + 16 * d, 5 * sin(t, 64, p), 0);
            r.turn("neck", 10 * l, 0, 0);
            r.turn("head", -14 + 40 * l, 8 * sin(t, 64, p + 0.1F), 0);
            r.aim("armR", 0.5F, 0.75F - 0.4F * d, 0.55F, 1);
            r.aim("foreR", 0.15F, 1, 0.3F * d, 1);
            r.aim("armL", 0.55F, -0.8F, 0.3F - 0.5F * d, 1);
            tail(r, t, 14, 32);
        };
    }

    /** Stirring the pot: two fists round and round in front. */
    static Pose stir(float p) {
        return (r, t) -> {
            float c = sin(t, 32, p + 0.25F), s = sin(t, 32, p);
            r.sway(0.035F * s, 0, 0.01F * c);
            r.lean(6 + 3 * c, 14 * s, 5 * s);
            for (String h : new String[]{"R", "L"}) {
                float o = h.equals("R") ? -1 : 1;
                r.aim("arm" + h, 0.35F + 0.45F * o * s, -0.35F + 0.3F * c, 0.9F, 1);
                r.aim("fore" + h, -0.4F + 0.7F * o * s, 0.15F + 0.35F * c, 1, 1);
            }
            r.turn("head", 5 * c, 6 * s, -10 * s);
            tail(r, t, 20, 32);
        };
    }

    /** Elbows out and flapping. It has seen this done at a wedding. */
    static Pose chicken(float p) {
        return (r, t) -> {
            float f = hill(t, 16, p), s = sin(t, 64, p);
            r.sway(0.03F * s, -0.03F, 0);
            r.lean(12, 16 * s, 3 * s);
            r.aim("armR", 0.9F, -0.75F + 1.0F * f, -0.15F, 1);
            r.aim("armL", 0.9F, -0.75F + 1.0F * f, -0.15F, 1);
            r.aim("foreR", -0.75F, -0.15F - 0.4F * f, 0.45F, 1);
            r.aim("foreL", -0.75F, -0.15F - 0.4F * f, 0.45F, 1);
            r.turn("head", 10 * sin(t, 16, p) - 8, 0, 0);
            tail(r, t, 26, 16);
        };
    }

    /** Pushing the roof up, palms flat, once to each side. */
    static Pose roof(float p) {
        return (r, t) -> {
            float u = hill(t, 32, p), s = sin(t, 64, p + 0.25F);
            r.sway(0.03F * s, -0.03F * (1 - u), 0);
            r.lean(4 - 8 * u, 9 * s, 4 * s);
            for (String h : new String[]{"R", "L"}) {
                r.aim("arm" + h, 0.95F - 0.55F * u, -0.05F + 1.05F * u, 0.35F, 1);
                r.aim("fore" + h, 0.12F, 1, 0.12F, 1);
            }
            r.turn("head", -14 * u, 8 * s, 0);
            r.turn("jaw", 12 * u, 0, 0);
            tail(r, t, 18, 32);
        };
    }

    /** Step and together, step and together, the arms swung across after the feet. */
    static Pose shuffle(float p) {
        return (r, t) -> {
            float s = sin(t, 64, p), l = sin(t, 64, p - 0.08F), up = hill(t, 32, p + 0.25F);
            r.lift(null);
            r.lean(4, 10 * l, 5 * s);
            r.turn("legR", -9 * up, 0, 11 * Math.max(0, -s));
            r.turn("legL", -9 * up, 0, -11 * Math.max(0, s));
            r.go(0.05F * s, 0.012F * up, 0);
            for (String h : new String[]{"R", "L"}) {
                float o = h.equals("R") ? -1 : 1;
                r.aim("arm" + h, 0.4F + 0.5F * o * l, -0.65F, 0.45F + 0.2F * up, 1);
                r.aim("fore" + h, 0.1F + 0.8F * o * l, -0.05F + 0.25F * up, 0.8F, 1);
            }
            r.turn("head", -3, 12 * s, 8 * l);
            tail(r, t, 20, 32);
        };
    }

    /** Knows all the words: a hand on the heart, the other out to the stage, the head back for the long notes. */
    static Pose sing(float p) {
        return (r, t) -> {
            float o = 0.5F + 0.5F * swap(t, 64, p), n = hill(t, 64, p - 0.05F), w = sin(t, 64, p + 0.25F);
            r.sway(0.03F * w, 0, 0.02F * n);
            r.lean(3 - 9 * n, 6 * w, 3 * w);
            r.aim("armR", 0.25F + 0.55F * o, -0.35F + 0.75F * o, 0.85F, 1);
            r.aim("foreR", -0.2F + 0.5F * o, 0.1F + 0.45F * o, 1, 1);
            r.aim("armL", 0.45F, -0.65F, 0.5F, 1);
            r.aim("foreL", -0.75F, 0.35F, 0.5F, 1);
            r.turn("head", 5 - 20 * n, 7 * w, 9 * w);
            r.turn("jaw", 6 + 20 * hill(t, 16, p) * (0.4F + 0.6F * n), 0, 0);
            tail(r, t, 14, 64);
        };
    }

    /** The guitar that is not there: strummed low, the neck of it up on the high ones. */
    static Pose air(float p) {
        return (r, t) -> {
            float s = sin(t, 8, p), h = 0.5F + 0.5F * swap(t, 64, p), w = sin(t, 32, p);
            r.sway(0.02F * w, -0.03F, -0.02F * h);
            r.lean(6 - 13 * h, -12 + 5 * w, 6 * h);
            r.aim("armR", 0.45F, -0.85F, 0.3F, 1);
            r.aim("foreR", -0.55F, -0.25F + 0.4F * s, 0.75F, 1);
            r.aim("armL", 0.75F, -0.4F + 0.5F * h, 0.6F, 1);
            r.aim("foreL", 0.35F + 0.1F * w, 0.45F + 0.4F * h, 0.6F, 1);
            r.turn("head", 12 - 26 * h, -10 * h, 7 * w);
            tail(r, t, 16, 32);
        };
    }

    /** On four feet: round and round after its own tail, a stop to think about it, and round again. */
    static Pose chase(float p) {
        return (r, t) -> {
            float u = round(((t / 64 + p) % 1 + 1) % 1), s = sin(t, 8, 0) * Mth.sin(u * Mth.PI);
            r.lean(5, 0, 4 * s);
            r.turn("neck", 0, 22, 0);
            r.turn("head", 8, 34, 10 * s);
            r.turn("legR", 16 * s, 0, 0);
            r.turn("legL", -16 * s, 0, 0);
            r.tilt(0, 360 * u, 0);
            tail(r, t, 30, 16);
        };
    }

    /** 0 to 1, and stood there at both ends of it. */
    private static float round(float u) { return ease(u, 0.12F, 0.88F); }

    /** On four feet: down in front, the tail up and going, and up out of it with a shake. */
    static Pose bow(float p) {
        return (r, t) -> {
            float d = ease(t, 4, 14) * (1 - ease(t, 34, 42)), k = ease(t, 38, 44) * (1 - ease(t, 54, 62)), s = sin(t, 6, p);
            r.lean(20 * d, 5 * sin(t, 32, p), 7 * k * s);
            r.sway(0, -0.05F * d, 0.02F * d);
            r.turn("neck", -10 * d, 0, 0);
            r.turn("head", -20 * d, 12 * d * sin(t, 32, p) + 10 * k * s, 16 * k * s);
            r.turn("jaw", 14 * d, 0, 0);
            tail(r, t, 14 + 24 * d, 8);
        };
    }

    /** In the air: down, and up over the top of it. */
    static Pose bob(float p) {
        return (r, t) -> {
            float s = sin(t, 32, p), c = sin(t, 32, p + 0.25F), w = sin(t, 64, p);
            r.go(0.03F * w, 0.09F * s, 0.03F * c);
            r.tilt(-14 * c, 12 * w, 7 * w);
            r.aim("armR", 0.6F, 0.2F - 0.7F * c, 0.35F, 0.8F);
            r.aim("armL", 0.6F, 0.2F - 0.7F * c, 0.35F, 0.8F);
            r.turn("head", 10 * c, 10 * w, 0);
            r.turn("jaw", 9 + 9 * s, 0, 0);
            tail(r, t, 18, 32);
        };
    }

    /** Telling somebody something: a hand that explains it, a shrug, a look round to see who else heard. */
    static Pose chat(float p) {
        return (r, t) -> {
            float a = sin(t, 27, p), b = sin(t, 40, p + 0.3F), k = 0.5F + 0.5F * swap(t, 80, p), g = ease(t, 58, 63) * (1 - ease(t, 70, 77)), w = sin(t, 80, p);
            r.sway(0.022F * w, 0.01F * g, 0);
            r.lean(2 + 2 * b, 6 * w, 2.5F * w);
            r.aim("armR", 0.35F + 0.3F * g, -0.75F + 0.15F * a * k, 0.45F + 0.25F * k, 0.9F);
            r.aim("foreR", 0.1F + 0.5F * g + 0.25F * a * k, 0.15F + 0.35F * k + 0.2F * b * k, 0.85F, 0.9F);
            r.aim("armL", 0.35F + 0.3F * g, -0.85F, 0.25F + 0.2F * g, 0.9F);
            r.aim("foreL", 0.1F + 0.6F * g, -0.45F + 0.7F * g, 0.6F, 0.9F);
            // (an arm all in one piece does the talking itself)
            if (r.node("foreR") == null) {
                r.aim("armR", 0.3F + 0.25F * a * k + 0.4F * g, -0.7F + 0.75F * k + 0.22F * b * k, 0.8F, 1);
                r.aim("armL", 0.3F + 0.5F * g, -1 + 0.9F * g, 0.3F + 0.3F * g, 1);
            }
            r.turn("head", 5 * a * k - 3, 12 * swap(t, 80, p + 0.3F), 6 * b - 5 * g);
            r.turn("jaw", 9 * hill(t, 10, p) * k, 0, 0);
            tail(r, t, 12, 80);
        };
    }

    /** All ears: a hand to the chin, nodding; then that is a good one, and it shakes. */
    static Pose listen(float p) {
        return (r, t) -> {
            float u = ((t / 80 + p) % 1 + 1) % 1 * 80, l = ease(u, 46, 52) * (1 - ease(u, 68, 76)), j = l * sin(t, 5, 0), n = hill(t, 20, p) * (1 - l), w = sin(t, 80, p);
            r.sway(0.018F * w, -0.012F * l, 0);
            r.lean(3 + 7 * l + 1.5F * j, 4 * w, -2 * w);
            r.aim("armR", 0.3F, -0.6F, 0.65F, 0.9F);
            r.aim("foreR", -0.35F, 0.85F - 0.5F * l, 0.45F, 0.9F);
            r.aim("armL", 0.3F, -0.8F, 0.35F, 0.9F);
            r.aim("foreL", -0.8F, 0.05F, 0.55F, 0.9F);
            if (r.node("foreR") == null) {
                r.aim("armR", -0.35F + 0.5F * l, 0.35F - 0.6F * l + 0.06F * j, 0.85F, 1);
                r.aim("armL", -0.5F, -0.4F + 0.06F * j, 0.7F, 1);
            }
            r.turn("head", 7 * n - 12 * l + 3 * j, 6 * w, 7);
            r.turn("jaw", 16 * l, 0, 0);
            tail(r, t, 12, 80);
        };
    }

    /** No hands to talk with: it looks from one of its neighbours to the other, and nods at what it hears. */
    static Pose peek(float p) {
        return (r, t) -> r.turn("head", 6 * hill(t, 16, p) * (0.5F + 0.5F * swap(t, 80, p + 0.2F)) - 2, 20 * swap(t, 80, p), 5 * sin(t, 40, p));
    }

    /** On four feet: sat back a little, a good scratch behind the ear, a look at who saw. */
    static Pose sniff(float p) {
        return (r, t) -> {
            float u = ((t / 80 + p) % 1 + 1) % 1 * 80, d = ease(u, 6, 16) * (1 - ease(u, 40, 50)), s = sin(t, 7, 0) * d, up = ease(u, 48, 56) * (1 - ease(u, 72, 80));
            r.lean(8 * d - 5 * up, 6 * sin(t, 80, p), 2 * sin(t, 80, p + 0.2F));
            r.turn("neck", 12 * d - 6 * up, 0, 0);
            r.turn("head", 20 * d + 3 * s - 14 * up, 24 * sin(t, 40, p) * d + 16 * up, 9 * up);
            tail(r, t, 12 + 14 * up, 40);
        };
    }

    /** Too important to dance: a slow sway, arms crossed, the head giving it away. */
    static Pose cool(float p) {
        return (r, t) -> {
            float w = sin(t, 64, p), n = hill(t, 32, p);
            r.sway(0.03F * w, 0, 0);
            r.lean(-3, 5 * w, 4 * w);
            crossed(r, 1);
            r.turn("head", -6 + 15 * n, 9 * w, 4 * w);
            tail(r, t, 16, 64);
        };
    }

    static void crossed(MobRig r, float k) {
        if (r.node("foreR") != null) {
            r.hand("R", "armL", 0.02F, -0.15F, 0.13F, 1, -0.6F, 0.5F, k);
            r.hand("L", "armR", 0.02F, -0.19F, 0.16F, 1, -0.6F, 0.6F, k);
        } else {
            r.aim("armR", -0.62F, -0.35F, 0.75F, k);
            r.aim("armL", -0.62F, -0.18F, 0.8F, k);
        }
    }

    /** On four feet: front end down, tail end round, up and over. */
    static Pose romp(float p) {
        return (r, t) -> {
            float s = sin(t, 32, p), u = hill(t, 64, p);
            r.sway(0.05F * s, -0.035F * hill(t, 32, p), 0);
            r.lean(9 - 16 * u, 12 * s, 7 * s);
            r.turn("neck", -6 * u, 8 * s, 0);
            r.turn("head", -14 * u + 6, 14 * sin(t, 32, p + 0.15F), 15 * sin(t, 32, p + 0.1F));
            r.turn("jaw", 12 + 10 * s, 0, 0);
            tail(r, t, 30, 16);
        };
    }

    /** On four feet: the head thrown up, a howl along with the song. */
    static Pose howl(float p) {
        return (r, t) -> {
            float u = ease(t, 4, 18) * (1 - ease(t, 46, 60)), s = sin(t, 32, p);
            r.sway(0.03F * sin(t, 64, p), -0.02F * u, -0.02F * u);
            r.lean(-9 * u + 3, 4 * s, 4 * sin(t, 64, p));
            r.turn("neck", -14 * u, 0, 0);
            r.turn("head", -30 * u + 6, 10 * s, 6 * s);
            r.turn("jaw", 28 * u + 3 * u * sin(t, 8, 0), 0, 0);
            tail(r, t, 22, 32);
        };
    }

    /** In the air: round in a figure of eight, tipping into it. */
    static Pose drift(float p) {
        return (r, t) -> {
            float s = sin(t, 64, p), c = sin(t, 32, p);
            r.go(0.07F * s, 0.05F * c, 0);
            r.tilt(7 * c, 16 * sin(t, 64, p + 0.2F), -12 * sin(t, 64, p + 0.25F));
            r.aim("armR", 0.9F, 0.35F + 0.6F * s, 0.3F, 0.8F);
            r.aim("armL", 0.9F, 0.35F - 0.6F * s, 0.3F, 0.8F);
            r.turn("head", -6, 14 * s, 8 * s);
            r.turn("jaw", 12 + 8 * c, 0, 0);
            tail(r, t, 22, 32);
        };
    }

    /** In the air: a slow spin with a dip. */
    static Pose spin(float p) {
        return (r, t) -> { r.go(0, 0.06F * sin(t, 32, p), 0); r.tilt(8 * sin(t, 32, p + 0.2F), 360 * t / 64, 8 * sin(t, 64, p)); r.turn("jaw", 12, 0, 0); };
    }

    // ------------------------------------------------------------------ "photo": one pose, struck in half a second and held (16 ticks)

    static float into(float t) { return snap(t, 0, 10); }

    /** Both arms up and bent: look at these. */
    static Pose biceps() {
        return (r, t) -> {
            float k = into(t);
            r.lean(-6 * k, 0, 0);
            for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 1, r.node("fore" + s) == null ? 0.75F : 0.18F, 0.1F, k); r.aim("fore" + s, -0.28F, 1, 0.12F, k); }
            r.turn("head", -8 * k, 24 * k, -6 * k);
            r.turn("jaw", 16 * k, 0, 0);
        };
    }

    /** One arm up and bent, the other left with the great thing it carries on its shoulder. */
    static Pose flex() {
        return (r, t) -> {
            float k = into(t);
            r.sway(-0.03F * k, 0, 0);
            r.lean(-5 * k, -14 * k, 3 * k);
            r.aim("armL", 1, 0.18F, 0.1F, k);
            r.aim("foreL", -0.28F, 1, 0.12F, k);
            r.turn("head", -8 * k, 34 * k, -7 * k);
            r.turn("jaw", 14 * k, 0, 0);
        };
    }

    /** A pose, and nothing of it through the floor. */
    static Pose off(Pose p) { return (r, t) -> { p.at(r, t); r.clear(); }; }

    /** Fists together low, shoulders up, everything tensed. */
    static Pose crab() {
        return (r, t) -> {
            float k = into(t);
            r.sway(0, -0.03F * k, 0);
            r.lean(15 * k, -10 * k, 0);
            for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 0.85F, -0.5F, 0.55F, k); r.aim("fore" + s, -0.95F, -0.3F, 0.5F, k); }
            r.turn("head", -22 * k, 8 * k, 6 * k);
            r.turn("jaw", 24 * k, 0, 0);
        };
    }

    /** Back to back with whoever is there: side on, arms crossed, the chin round to the lens. {@code s}: which way it stands. */
    static Pose crossedArms(float s) {
        return (r, t) -> {
            float k = into(t);
            r.sway(-0.03F * s * k, 0, 0);
            r.lean(-8 * k, 38 * s * k, 0);
            crossed(r, k);
            r.turn("head", -9 * k, -30 * s * k, 7 * s * k);
        };
    }

    /** Two fingers up by the face, the hip out, the head on one side. */
    static Pose peace(float s) {
        return (r, t) -> {
            float k = into(t);
            String a = s > 0 ? "R" : "L", b = s > 0 ? "L" : "R";
            r.sway(0.05F * s * k, 0, 0);
            r.lean(0, 8 * s * k, 9 * s * k);
            r.aim("arm" + a, 0.8F, r.node("fore" + a) == null ? 0.9F : -0.05F, 0.5F, k);
            r.aim("fore" + a, -0.12F, 1, 0.3F, k);
            r.hand(b, "leg" + b, 0.10F, 0.05F, 0.02F, 1, 0.1F, -0.4F, k);
            r.turn("head", -4 * k, 0, -20 * s * k);
            r.turn("jaw", 10 * k, 0, 0);
        };
    }

    /** The finger at the ceiling, the hip out: the poster of the film. */
    static Pose fever(float s) {
        return (r, t) -> {
            float k = into(t);
            String a = s > 0 ? "R" : "L", b = s > 0 ? "L" : "R";
            r.sway(0.055F * s * k, 0, 0);
            r.lean(0, 12 * s * k, 10 * -s * k);
            r.aim("arm" + a, 0.75F, 1, 0.1F, k);
            r.aim("fore" + a, 0.75F, 1, 0.1F, k);
            r.hand(b, "leg" + b, 0.10F, 0.05F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", -14 * k, 26 * s * k, 0);
        };
    }

    /** Both hands at the lens: you. Leaning back from it. */
    static Pose guns() {
        return (r, t) -> {
            float k = into(t);
            r.lean(-13 * k, 0, 4 * k);
            r.aim("armR", 0.32F, 0.02F, 1, k);
            r.aim("armL", 0.45F, -0.18F, 1, k);
            r.aim("foreR", 0.02F, 0.12F, 1, k);
            r.aim("foreL", 0.05F, 0.05F, 1, k);
            r.turn("head", 9 * k, 0, 14 * k);
            r.turn("jaw", 8 * k, 0, 0);
        };
    }

    /** Ta-da: down low, arms out wide, palms to you. */
    static Pose tada() {
        return (r, t) -> {
            float k = into(t);
            r.sway(0, -0.05F * k, 0);
            r.lean(10 * k, 0, 0);
            for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 1, 0.12F, 0.35F, k); r.aim("fore" + s, 0.75F, 0.7F, 0.35F, k); }
            r.turn("head", -16 * k, 0, 16 * k);
            r.turn("jaw", 22 * k, 0, 0);
        };
    }

    /** Fists on the hips, chest out, looking over the horizon. */
    static Pose hero() {
        return (r, t) -> {
            float k = into(t);
            r.lean(-9 * k, 12 * k, 0);
            r.hand("R", "legR", 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, k);
            r.hand("L", "legL", 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", -13 * k, 20 * k, 0);
        };
    }

    /** One hand behind the head, the other on the hip: the calendar. */
    static Pose model(float s) {
        return (r, t) -> {
            float k = into(t);
            String a = s > 0 ? "R" : "L", b = s > 0 ? "L" : "R";
            r.sway(-0.06F * s * k, 0, 0);
            r.lean(-5 * k, 16 * s * k, 11 * -s * k);
            r.aim("arm" + a, 0.85F, 0.75F, 0, k);
            r.aim("fore" + a, -0.9F, 0.42F, -0.35F, k);
            r.hand(b, "leg" + b, 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", -7 * k, -14 * s * k, 17 * s * k);
        };
    }

    /** The chin on a fist: deep in thought, for the camera. */
    static Pose thinker() {
        return (r, t) -> {
            float k = into(t);
            r.lean(7 * k, -14 * k, 0);
            r.hand("R", "head", -0.02F, -0.01F, 0.12F, 0.5F, -1, 0.4F, k);
            r.aim("armL", -0.35F, -0.45F, 0.75F, k);
            r.aim("foreL", -0.9F, 0.05F, 0.4F, k);
            r.turn("head", 5 * k, 20 * k, -11 * k);
        };
    }

    /** An arm round whoever is on each side. */
    static Pose pals() {
        return (r, t) -> {
            float k = into(t);
            r.lean(-3 * k, 0, 6 * k);
            for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 1, 0.08F, 0.12F, k); r.aim("fore" + s, 1, -0.12F, 0.3F, k); }
            r.turn("head", -6 * k, 0, 15 * k);
            r.turn("jaw", 18 * k, 0, 0);
        };
    }

    /** Both arms straight up: we won. */
    static Pose hooray() {
        return (r, t) -> {
            float k = into(t);
            r.lean(-8 * k, 0, 3 * k);
            for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, r.node("fore" + s) == null ? 0.95F : 0.55F, r.node("fore" + s) == null ? 0.85F : 1, 0.15F, k); r.aim("fore" + s, 0.35F, 1, 0.1F, k); }
            r.turn("head", -12 * k, 0, 10 * k);
            r.turn("jaw", 24 * k, 0, 0);
        };
    }

    /** On four feet or more: up at the front, the head on one side, all its teeth. */
    static Pose grin(float s) {
        return (r, t) -> {
            float k = into(t);
            r.sway(0.03F * s * k, 0, 0);
            r.lean(-9 * k, 20 * s * k, 6 * s * k);
            r.turn("neck", -5 * k, 0, 0);
            r.turn("head", -8 * k, -16 * s * k, 20 * s * k);
            r.turn("jaw", 26 * k, 0, 0);
            List<MobRig.Node> c = r.chain("tail");
            for (int i = 0; i < Math.min(6, c.size()); i++) r.turn(c.get(i).name, (i < 2 ? 10 : 3) * k, 12 * s * k, 0);
        };
    }

    /** In the air: tipped over at the lens, arms or whatever it has thrown wide. */
    static Pose swoop(float s) {
        return (r, t) -> {
            float k = into(t);
            r.go(0, 0.04F * k, 0);
            r.tilt(8 * k, 22 * s * k, 18 * s * k);
            r.aim("armR", 0.9F, 0.75F, 0.35F, k);
            r.aim("armL", 0.9F, 0.25F, 0.5F, k);
            r.turn("head", -8 * k, -18 * s * k, -8 * s * k);
            r.turn("jaw", 26 * k, 0, 0);
        };
    }

    // ------------------------------------------------------------------ acts

    /** A gown to the floor: the legs straight down in it, whatever its own walk does with them. */
    static Pose gown(Pose p) { return (r, t) -> { r.aim("legR", 0, -1, 0, 1); r.aim("legL", 0, -1, 0, 1); p.at(r, t); }; }

    static void put(Map<String, Map<String, Clip>> to, String id, Object... c) {
        Map<String, Clip> m = to.computeIfAbsent(id, k -> new LinkedHashMap<>());
        for (int i = 0; i < c.length; i += 2) m.put((String) c[i], (Clip) c[i + 1]);
    }

    /** A clip it has already, with the rest of its body in it. */
    static void over(Map<String, Map<String, Clip>> to, String id, String clip, Pose p) { Map<String, Clip> m = to.get(id); m.put(clip, m.get(clip).with(p)); }

    static Clip loop(int len, Pose p) { return new Clip(null, null, List.of(), len, true, 0, p); }

    static Clip once(int len, Pose p) { return new Clip(null, null, List.of(), len, false, 0, p); }

    /** In hops: down, up, over. */
    static Pose hop(float k) {
        return (r, t) -> { float u = Math.max(0, sin(t, 16, 0)); r.go(0.04F * k * sin(t, 32, 0), 0.10F * k * u, 0); r.tilt(6 * k * sin(t, 16, 0.2F), 14 * k * sin(t, 64, 0), 7 * k * sin(t, 32, 0)); };
    }

    /** What can only nod, nods along, and looks round at who else is. */
    static Pose nod(float p) {
        return (r, t) -> { r.sway(0.03F * sin(t, 64, p), 0, 0); r.tilt(3 * sin(t, 32, p), 18 * sin(t, 64, p), 6 * sin(t, 64, p + 0.2F)); r.turn("head", 16 * hill(t, 32, p) - 6, 10 * sin(t, 64, p + 0.2F), 0); };
    }

    /** One, two, and the other one: on its toes. */
    static Pose box(float p) {
        return (r, t) -> {
            float a = Math.max(0, sin(t, 16, p)), b = Math.max(0, -sin(t, 16, p)), s = sin(t, 64, p);
            r.sway(0.04F * s, -0.015F * hill(t, 16, p), 0);
            r.lean(6, 14 * (a - b), 4 * s);
            r.aim("armR", 0.2F, -0.1F + 0.2F * a, 0.6F + a, 1);
            r.aim("armL", 0.2F, -0.1F + 0.2F * b, 0.6F + b, 1);
            r.turn("head", 4, -10 * (a - b), 6 * s);
            tail(r, t, 14, 32);
        };
    }

    /** The acts of whoever has a bit (docs/FINALE_ACT4.md), over the table of {@link MobCastMoves}. */
    static void acts(Map<String, Map<String, Clip>> to) {
        // both his weapons out of everybody's way, and off the floor
        put(to, "cataclysm:maledictus", "party", loop(64, (r, t) -> {
                    float u = hill(t, 32, 0.1F), v = 1 - u, s = sin(t, 64, 0);
                    r.sway(0.03F * s, -0.02F * Math.abs(s), 0);
                    r.lean(4 - 5 * u, 12 * (u - v), 5 * s);
                    r.aim("armR", 0.75F, -0.35F + 0.9F * u, 0.55F, 1);
                    r.aim("foreR", 0.45F, 0.35F + 0.65F * u, 0.45F, 1);
                    r.aimBy("halberd", "halberd2", 0.55F, 0.9F, 0.25F - 0.2F * u, 1);
                    r.aim("armL", 0.75F, -0.35F + 0.9F * v, 0.55F, 1);
                    r.aim("foreL", 0.45F, 0.35F + 0.65F * v, 0.45F, 1);
                    r.aimBy("left_mace", "cube_r19", 0.55F, 0.9F, 0.25F - 0.2F * v, 1);
                    r.turn("head", 14 * hill(t, 32, 0.35F) - 6, 9 * s, 5 * s);
                }),
                "photo", once(16, (r, t) -> {
                    float k = into(t);
                    r.lean(-7 * k, 10 * k, 0);
                    for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 0.85F, 0.45F, 0.3F, k); r.aim("fore" + s, 0.35F, 1, 0.25F, k); }
                    r.aimBy("halberd", "halberd2", 0.45F, 1, 0, k);
                    r.aimBy("left_mace", "cube_r19", 0.45F, 1, 0, k);
                    r.turn("head", -10 * k, -10 * k, 6 * k);
                }));
        over(to, "cataclysm:maledictus", "headbang", (r, t) -> { float d = 0.5F - 0.5F * Mth.cos((t / 80 * 2 - 0.04F) * Mth.TWO_PI), s = sin(t, 80, 0); r.sway(0.02F * s, -0.012F * d, 0); r.lean(9 * d - 1, 6 * s, 3 * s); r.aimBy("halberd", "halberd2", 0.75F, 0.55F, 0.6F, 1); r.aimBy("left_mace", "cube_r19", 0.75F, 0.55F, 0.6F, 1); r.turn("head", 8 * d, 0, 0); });
        // her gown goes to the floor and does not bend: all of her sways, her legs inside it
        put(to, "twilightforest:snow_queen",
                "idle", loop(80, gown((r, t) -> { float w = sin(t, 80, 0), b = sin(t, 40, 0.1F); r.tilt(0.8F * b, 6 * sin(t, 80, -0.12F), 2.4F * w); r.turn("armR", -6 * sin(t, 80, -0.2F) - 2 * b, 0, 2 + 2 * b); r.turn("armL", 6 * sin(t, 80, -0.2F) - 2 * b, 0, -2 - 2 * b); r.turn("head", 3 * b, 15 * swap(t, 80, 0.3F), -2.5F * w); })),
                "walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, gown((r, t) -> { float s = sin(t, 20, 0); r.go(0, 0.008F * hill(t, 10, 0), 0); r.tilt(2, 5 * s, 2 * s); r.turn("head", 0, -4 * s, 0); })),
                "party", loop(64, gown((r, t) -> { float a = sin(t, 64, 0), l = sin(t, 64, -0.07F); r.tilt(-1, 10 * sin(t, 64, 0.2F), -7 * a); r.aim("armR", 0.4F - 0.6F * l, 1, 0.12F, 1); r.aim("armL", 0.4F + 0.6F * l, 1, 0.12F, 1); r.turn("head", -7, 0, -9 * l); })),
                "photo", once(16, gown((r, t) -> { float k = into(t); r.tilt(-2 * k, -16 * k, 5 * k); r.aim("armL", 0.75F, 0.85F, 0, k); r.hand("R", "body", 0.2F, -0.3F, 0.1F, 1, 0.1F, -0.4F, k); r.turn("head", -8 * k, 12 * k, 15 * k); })));
        // (its head is as wide as it is: arms go up beside it or before it, never through)
        put(to, "twilightforest:kobold",
                "cheer", loop(40, (r, t) -> { float s = sin(t, 40, 0), u = hill(t, 20, 0); r.sway(0.03F * s, -0.03F * (1 - u), 0); r.lean(-6, 9 * s, 6 * s); r.aim("armR", 1, 0.35F + 0.75F * u, 0.2F, 1); r.aim("armL", 1, 0.35F + 0.75F * hill(t, 20, 0.3F), 0.2F, 1); r.turn("head", -6, 8 * s, 6 * s); r.turn("jaw", 16 + 8 * s, 0, 0); }),
                "scream", loop(20, (r, t) -> { float j = sin(t, 5, 0), q = sin(t, 4, 0.2F); r.sway(0.012F * j, -0.02F, -0.03F); r.lean(-10 + 2 * q, 5 * j, 2 * q); r.aim("armR", 1, 0.75F + 0.12F * j, 0.25F, 1); r.aim("armL", 1, 0.75F + 0.12F * q, 0.25F, 1); r.turn("head", -8, 7 * j, 0); r.turn("jaw", 40, 0, 0); }),
                "hold", loop(60, (r, t) -> { float s = sin(t, 60, 0), b = sin(t, 30, 0); r.sway(0.012F * s, 0.008F * b, 0); r.lean(-6 + 1.5F * b, 2 * s, 2 * s); r.aim("armR", 0.2F, 0.75F, 0.8F, 1); r.aim("armL", 0.2F, 0.75F, 0.8F, 1); r.turn("head", -26, 4 * s, 3 * s); r.turn("jaw", 8 + 4 * b, 0, 0); }));
        // the frozen dead: set down as a heap or caught in mid-step; here stood up straight, stiff in the joints
        for (int i = 0; i < 4; i++) {
            int n = i;
            Pose own = i < 2 ? stand(1.1F, 0.4F) : i == 2 ? bang(0.4F) : biceps();
            put(to, "block_factorys_bosses:frozen_skeleton", new String[]{"idle", "walk", "party", "photo"}[i], new Clip(null, null, List.of(), new int[]{80, 40, 64, 16}[i], i < 3, i == 1 ? MobActs.STROLL : 0, (r, t) -> {
                float s = n == 1 ? 0.45F * sin(t, 20, 0) : 0;
                r.rest();
                r.aim("legR", 0.02F, -1, s, 1); r.aim("legL", 0.02F, -1, -s, 1); r.aim("armR", 0.15F, -1, 0.12F - s, 1); r.aim("armL", 0.15F, -1, 0.12F + s, 1);
                if (n != 1) own.at(r, t);
            }));
        }
        put(to, "groidcinematics:charred_knight", "photo", once(16, (r, t) -> { float k = into(t); biceps().at(r, t); r.aimBy("broken_sword", "cube_r10", 0.5F, 1, 0.15F, Math.max(0.01F, k)); }));
        put(to, "legendary_monsters:resurrected_knight", "photo", once(16, (r, t) -> { float k = into(t); r.go(0, 0.03F * k, 0); r.lean(-9 * k, -14 * k, 5 * k); r.turn("armL", -14 * k, 0, -16 * k); r.turn("head", -6 * k, 18 * k, -10 * k); }));
        // very pleased, whoever he is
        put(to, "aether:sun_spirit", "cheer", loop(64, cheer(0.2F)));
        // the drinks at the bar: on a stool, his arms on the counter
        put(to, "hadean_breathe:hadean_enforcer", "sit", new Clip(null, null, List.of(new MobActs.Bend("right_leg", -84, 9, 0, t -> 1), new MobActs.Bend("left_leg", -84, -9, 0, t -> 1)), 80, true, 0, (r, t) -> { float b = sin(t, 40, 0), w = sin(t, 80, 0); r.lean(7 + 2 * b, 5 * w, 3 * w); r.aim("armR", 0.15F, -0.45F, 0.9F, 1); r.aim("armL", 0.15F, -0.45F, 0.9F, 1); r.turn("head", 4 * b, 12 * swap(t, 80, 0.2F), 0); }));
        // the seagull (the game moves its own: LineCast): wings out and beating; sat and pecking
        put(to, "alexsmobs:seagull", "fly", loop(8, (r, t) -> { float u = sin(t, 8, 0), l = sin(t, 8, -0.15F); r.go(0, -0.04F * u, 0); for (String w : new String[]{"right", "left"}) { r.aim(w + "_wing", 1, 0.75F * u + 0.1F, -0.1F, 1); r.aim(w + "_wingtip", 1, 0.75F * l, -0.25F, 1); } r.aim("legR", 0, -0.3F, -1, 1); r.aim("legL", 0, -0.3F, -1, 1); }),
                "perch", loop(21, (r, t) -> { float p = Math.max(0, sin(t, 10.5F, 0)), s = sin(t, 21, 0); r.lean(16 * p, 0, 2 * s); r.turn("head", 20 + 34 * p, 0, 5 * s); }));
        // a swimmer in the air: held up off the floor
        for (String c : new String[]{"idle", "walk", "party", "photo"}) {
            Pose p = c.equals("party") ? drift(0.3F) : c.equals("photo") ? swoop(1) : hover(1, 0.3F);
            put(to, "opposing_force:terror", c, new Clip(null, null, List.of(), c.equals("idle") ? 80 : c.equals("walk") ? 40 : c.equals("party") ? 64 : 16, !c.equals("photo"), c.equals("walk") ? MobActs.STROLL : 0, (r, t) -> { p.at(r, t); r.go(0, c.equals("walk") ? 0.9F : 0.6F, 0); }));
        }
        // these two carry their blades down through the floor: held out ahead of them, level
        for (String w : new String[]{"legendary_monsters:beheaded_knight", "groidcinematics:charred_knight"}) {
            Map<String, Clip> has = to.get(w);
            Pose blade = (r, t) -> r.aimBy("broken_sword", "cube_r10", 0.35F, 0.3F, 1, 1);
            put(to, w, "idle", loop(80, (r, t) -> { stand(0.6F, 0.2F).at(r, t); blade.at(r, t); }), "walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, blade));
            Pose photo = has.get("photo").pose();
            put(to, w, "photo", once(16, (r, t) -> { blade.at(r, t); photo.at(r, t); }));
        }
        // the machines' table. He holds his cup holder out: there is a drink in it
        put(to, "eeeabsmobs:nameless_guardian", "cup", once(60, (r, t) -> {
            float k = ease(t, 0, 5) * 0.12F * (1 - ease(t, 5, 12)), g = snap(t, 6, 20), n = 0.4F * hill(t, 18, 0) * ease(t, 26, 32) * (1 - ease(t, 46, 56));
            r.lean(8 * k - 7 * g, -16 * g, -3 * g);
            r.aim("armL", 0.30F, -0.42F + 0.2F * k, 0.9F, g);
            r.aim("foreL", 0.05F, 0.16F, 1, g);
            r.turn("head", 9 * g - 4 * n, 22 * g - 34 * ease(t, 30, 38) * (1 - ease(t, 48, 56)), -9 * g);
        }));
        // each looks over what the other has bolted on; a slow nod; in for a closer look
        put(to, "cataclysm:the_harbinger",
                "lookover", loop(80, (r, t) -> { float a = swap(t, 80, 0), d = swap(t, 40, 0.1F); r.go(0.02F * a, 0.012F * sin(t, 40, 0), 0.05F); r.tilt(9 + 3 * d, 5 * a, 7 * a); r.turn("head", 9 + 12 * d, 24 * a, 9 * a); r.turn("armR", 8 * d, 20 * a, 0); r.turn("armL", 8 * d, 20 * sin(t, 80, -0.08F), 0); }),
                "nodslow", once(50, (r, t) -> { float n = hill(t, 25, 0) * (1 - 0.4F * ease(t, 25, 26)) * (1 - ease(t, 49, 50)); r.go(0, 0.012F * sin(t, 40, 0), 0.02F); r.tilt(3 * n, 0, 3 * ease(t, 2, 16)); r.turn("head", 24 * n - 4, 0, 5 * ease(t, 2, 16)); r.turn("armR", 12 * hill(t, 25, -0.1F), 0, 0); r.turn("armL", 12 * hill(t, 25, -0.1F), 0, 0); }),
                "leanin", once(40, (r, t) -> { float k = snap(t, 2, 22), s = 0.5F * sin(t, 40, 0); r.go(0, -0.02F * k + 0.008F * s, 0.10F * k); r.tilt(20 * k, 0, 9 * k); r.turn("head", 6 * k, 10 * k * s, 13 * k); r.turn("armR", 10 * k, -20 * k, 0); r.turn("armL", 10 * k, 20 * k, 0); r.turn("jaw", 14 * ease(t, 18, 26), 0, 0); }));
        put(to, "legendary_monsters:the_obliterator",
                "lookover", loop(80, (r, t) -> { float a = swap(t, 80, 0.2F), d = swap(t, 40, 0.3F); r.lean(8 + 4 * d, 14 * a, 5 * a); r.aim("armR", 0.45F, -0.45F + 0.1F * d, 0.7F, 0.8F); r.aim("foreR", -0.2F, 0.45F + 0.25F * d, 0.9F, 0.8F); r.turn("the_eye", 0, 16 * a, 0); }),
                "nodslow", once(50, (r, t) -> { float n = hill(t, 25, 0); r.lean(13 * n - 2, 0, 3 * ease(t, 2, 16)); r.turn("armR", -6 * hill(t, 25, -0.12F), 0, 0); r.turn("armL", -6 * hill(t, 25, -0.12F), 0, 0); }),
                "leanin", once(40, (r, t) -> { float k = snap(t, 2, 24); r.go(0, 0, 0.03F * k); r.lean(19 * k + sin(t, 40, 0), 10 * k, 8 * k); r.turn("armR", 14 * k, 0, 6 * k); r.turn("armL", 14 * k, 0, -6 * k); }));
        // crying at the song: in heaves, everything that hangs from it shaking
        put(to, "twilightforest:ur_ghast", "sob", loop(60, (r, t) -> {
            float in = ease(t % 30, 0, 9), out = ease(t % 30, 10, 28), h = in * (1 - out), j = sin(t, 5, 0) * out * (1 - ease(t % 30, 24, 30));
            r.go(0.006F * j, 0.05F * h - 0.02F, 0);
            r.tilt(-9 * h + 13 * out * (1 - ease(t % 30, 26, 30)) + 1.5F * j, 0, 3 * sin(t, 60, 0));
            int i = 0;
            for (MobRig.Node n : r.nodes) if (n.name.toLowerCase(java.util.Locale.ROOT).contains("tentacle")) { r.turn(n.name, 7 * sin(t, 6, i * 0.23F) - 10 * h, 0, 7 * sin(t, 7.5F, i * 0.31F)); i++; }
        }));
        // a handkerchief, frozen stiff, at arm's length; not looking
        put(to, "twilightforest:snow_queen", "offer", once(50, (r, t) -> {
            float k = snap(t, 4, 18), away = snap(t, 10, 26);
            r.lean(-3 * k, -12 * k, 0);
            r.aim("armR", 0.12F, 0.06F, 1, k);
            r.aim("armL", 0.3F, -1, 0.05F, k);
            r.turn("head", -13 * away, 52 * away, 3 * away);
            r.turn("armR", -3 * sin(t, 12, 0) * ease(t, 26, 30) * (1 - ease(t, 42, 48)), 0, 0);
        }));
        // it is not too bad
        put(to, "groidcinematics:paimon", "notbad", once(60, (r, t) -> {
            float k = snap(t, 0, 14), n = hill(t, 20, 0) * ease(t, 20, 21) * (1 - ease(t, 39, 40));
            r.lean(-5 * k + 2 * n, 6 * k, 0);
            crossed(r, k);
            r.turn("head", -7 * k + 17 * n, 14 * k * (1 - ease(t, 16, 24)) - 10 * ease(t, 42, 54), 5 * k);
        }));
        // those of the last draft that hardly moved: the same acts, the rest of the body in them
        over(to, "hadean_breathe:hadean_enforcer", "sitpat", (r, t) -> { float s = sin(t, 40, 0), h = Math.max(0, sin(t, 40, 0.1F)); r.lean(5 * s, 7 * sin(t, 40, 0.1F), 4 * s); r.turn("armR", 24 * Math.max(0, sin(t, 13.333F, 0)) - 8, 8 * s, 0); r.turn("head", 8 * h, 8 * s, 7); });
        over(to, "hadean_breathe:hadean_enforcer", "kneel", (r, t) -> { float b = sin(t, 40, 0); r.lean(7 + 4.5F * b, 4 * sin(t, 80, 0), 3 * sin(t, 80, 0.1F)); r.turn("armL", -6 * b, 0, 0); r.turn("head", 5 * sin(t, 40, -0.1F), 0, 4 * sin(t, 80, 0.2F)); });
        over(to, "hadean_breathe:hadean_enforcer", "pat", (r, t) -> { float s = sin(t, 40, 0); r.sway(0.025F * s, 0, 0.02F); r.lean(7 + 3 * s, 9 * s - 6, 4 * s); r.turn("armR", 26 * Math.max(0, sin(t, 20, 0)) - 9, 0, 0); r.turn("head", 7 * Math.max(0, sin(t, 20, 0.1F)), 0, 8); });
        over(to, "twilightforest:minoshroom", "hug", (r, t) -> { float s = sin(t, 40, 0); r.sway(0.05F * s, 0, 0); r.lean(6, 9 * s, 7 * s); r.turn("armR", 9 * hill(t, 20, 0), 0, 0); r.turn("armL", 9 * hill(t, 20, 0.2F), 0, 0); r.turn("head", 0, 0, 8 * sin(t, 40, -0.1F)); });
        put(to, "legendary_monsters:the_obliterator", "scream", loop(20, (r, t) -> { float j = sin(t, 5, 0), s = sin(t, 20, 0), q = sin(t, 4, 0.3F); r.go(0.008F * j, 0.03F * hill(t, 10, 0), 0); r.lean(-9 + 3 * sin(t, 10, 0), 9 * s, 4 * s + 2 * j); r.aim("armR", 1, 0.55F + 0.15F * j, 0.25F, 1); r.aim("armL", 1, 0.55F + 0.15F * q, 0.25F, 1); r.aim("foreR", 0.35F + 0.2F * q, 1, 0.15F, 1); r.aim("foreL", 0.35F + 0.2F * j, 1, 0.15F, 1); }));
        over(to, "legendary_monsters:the_obliterator", "peek", (r, t) -> { float k = snap(t, 0, 12); r.lean(16 * k, 14 * k, 9 * k); r.go(0, 0, 0.03F * k); });
        over(to, "cataclysm:the_harbinger", "hugged", (r, t) -> { float s = sin(t, 40, 0), b = Math.max(0, sin(t, 20, 0)); r.go(0.02F * s, 0.012F * b, 0); r.tilt(4 + 4 * b, 8 * s, 8 * s); r.turn("armR", 9 * b, 0, 0); r.turn("armL", 9 * hill(t, 20, 0.4F), 0, 0); });
        over(to, "cataclysm:scylla", "stroke", (r, t) -> { float s = sin(t, 40, 0); r.sway(0.02F * sin(t, 80, 0), 0, 0.01F); r.lean(9 + 4 * s, 7 * s, 3 * s); r.turn("armR", 8 * s, 13 * sin(t, 40, 0.1F), 0); r.turn("head", 3 * s, 6 * s, 5 * sin(t, 80, 0)); });
        over(to, "legendary_monsters:posessed_paladin", "sit", (r, t) -> { float b = sin(t, 40, 0); r.lean(4 + 2.5F * b, 6 * sin(t, 80, 0), 4 * sin(t, 80, 0.2F)); r.turn("head", 0, 14 * swap(t, 80, 0.1F), 0); });
        over(to, "legendary_monsters:posessed_paladin", "sittalk", (r, t) -> { float s = sin(t, 60, 0); r.lean(3 + 4 * sin(t, 30, 0), 9 * s, 4 * s); r.turn("armL", 16 * sin(t, 30, 0.2F), 10 * s, 0); });
        over(to, "legendary_monsters:posessed_paladin", "talk", (r, t) -> { float s = sin(t, 60, 0); r.sway(0.025F * s, 0, 0); r.lean(3 * sin(t, 30, 0), 9 * s, 4 * s); r.turn("armL", 20 * sin(t, 30, 0.2F), 10 * s, 0); });
        // his greatsword up to somebody
        put(to, "legendary_monsters:posessed_paladin", "raise", once(60, (r, t) -> {
            float w = 0.15F * ease(t, 0, 5) * (1 - ease(t, 5, 12)), k = snap(t, 4, 20), b = sin(t, 60, 0) * ease(t, 24, 34);
            r.lean(8 * w * 6 - 8 * k + b, -8 * k, -3 * k);
            r.aim("armR", 0.45F, 0.75F, 0.55F, k);
            r.aim("foreR", 0.12F, 1, 0.3F, k);
            r.aimBy("sword", "bone", 0.12F, 1, 0.12F, k);
            r.hand("L", "legL", 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", -14 * k + b, 6 * k, 0);
        }));
        // to the song: the same sword going up and down over everybody; and for the photo, up for good
        put(to, "legendary_monsters:posessed_paladin", "party", loop(64, (r, t) -> {
            float u = hill(t, 32, 0.4F), s = sin(t, 64, 0);
            r.sway(0.035F * s, -0.02F * (1 - u), 0);
            r.lean(5 - 12 * u, 10 * s, 5 * s);
            r.aim("armR", 0.65F, 0.1F + 0.8F * u, 0.7F, 1);
            r.aim("foreR", 0.15F, 1, 0.5F - 0.3F * u, 1);
            r.aimBy("sword", "bone", 0.15F + 0.35F * s, 1, 0.45F - 0.4F * u, 1);
            r.hand("L", "legL", 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, 1);
            r.turn("head", 6 - 18 * u, 8 * s, 5 * s);
        }), "photo", once(16, (r, t) -> {
            float k = into(t);
            r.sway(-0.04F * k, 0, 0);
            r.lean(-9 * k, 20 * k, 6 * k);
            r.aim("armR", 0.55F, 0.8F, 0.4F, k);
            r.aim("foreR", 0.2F, 1, 0.2F, k);
            r.aimBy("sword", "bone", 0.35F, 1, 0, k);
            r.hand("L", "legL", 0.10F, 0.06F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", -12 * k, -22 * k, 8 * k);
        }));
        over(to, "legendary_monsters:posessed_paladin", "listen", stand(0.9F, 0.3F));
        over(to, "twilightforest:alpha_yeti", "wait", stand(1, 0.2F));
        over(to, "benstitans:dagonzilla", "stern", (r, t) -> { r.lean(3 * sin(t, 40, 0), 5 * sin(t, 80, 0), 2.5F * sin(t, 80, 0.2F)); tail(r, t, 20, 80); });
        over(to, "alexscaves:tremorzilla", "peek", (r, t) -> { r.lean(3 * sin(t, 40, 0), 3 * sin(t, 80, 0), 2 * sin(t, 80, 0.2F)); tail(r, t, 9, 80); });
        over(to, "groidcinematics:paimon", "talk", (r, t) -> { float s = sin(t, 80, 0), g = 0.5F + 0.5F * swap(t, 40, 0); r.lean(-3 + 3 * sin(t, 40, 0), 9 * s, 3 * s); r.aim("armR", 0.45F, -0.55F + 0.35F * g, 0.8F, 0.9F); r.aim("foreR", 0.35F - 0.5F * g, 0.25F + 0.4F * g, 0.9F, 0.9F); r.turn("head", 6 * sin(t, 20, 0), 10 * s, 5 * s); });
        put(to, "roaring:roaring_knight", "point", once(60, (r, t) -> {
            float w = ease(t, 0, 10) * (1 - ease(t, 10, 17)), k = snap(t, 9, 22);
            r.sway(0, -0.02F * k, 0.03F * k);
            r.lean(-12 * w + 9 * k, 24 * w - 26 * k, 0);
            r.aim("armR", 0.6F - 0.5F * k, 0.6F * w + 0.05F, 0.9F * k + 0.1F, Math.max(w, k));
            r.aim("foreR", -0.3F + 0.3F * k, 0.7F * w + 0.04F, 1, Math.max(w, k));
            r.aim("armL", 0.7F, -0.55F, -0.5F, k);
            r.turn("head", -8 * k + 5 * hill(t, 14, 0) * ease(t, 26, 30) * (1 - ease(t, 40, 44)), 24 * k, 0);
        }));
        // his blade over his shoulder: his own rest runs it through the floor
        Pose carry = (r, t) -> { r.aim("armR", 0.62F, -0.62F, 0.45F, 1); r.aim("foreR", 0.05F, 0.75F, 0.5F, 1); r.aim("armL", 0.5F, -0.9F, 0.15F, 1); r.aim("foreL", 0.15F, -0.9F, 0.45F, 1); r.aim("golden_greatsword", 0.25F, 0.8F, -0.6F, 1); };
        put(to, "cataclysm:kobolediator", "idle", loop(80, (r, t) -> { carry.at(r, t); stand(1, 0.3F).at(r, t); }), "walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, (r, t) -> { carry.at(r, t); walk(0.8F).at(r, t); }));
        put(to, "cataclysm:kobolediator", "photo", once(16, (r, t) -> { carry.at(r, t); biceps().at(r, t); r.aim("golden_greatsword", 0.55F, 1, 0, into(t)); }));
        // the mods' own dances, where they have one
        put(to, "mutantmore:mutant_hoglin", "party", new Clip(null, "danceAnimationState", List.of(), 64, true, 0, romp(0.2F)));
        put(to, "fromtheshadows:cleric", "party", new Clip("animation.cultist.celebrate", null, List.of(), 60, true, 0));
        put(to, "fdbosses:chesed", "idle", new Clip("chesed_idle", null, List.of(), 80, true, 0), "walk", new Clip("chesed_roll_roll", null, List.of(), 60, true, MobActs.STROLL), "party", new Clip("chesed_roll_roll", null, List.of(), 64, true, 0), "photo", new Clip("chesed_cast", null, List.of(), 24, false, 0));
        put(to, "fdbosses:malkuth", "idle", new Clip("malkuth_idle", null, List.of(), 60, true, 0), "party", new Clip("malkuth_carousel_slash_1", null, List.of(), 55, true, 0), "photo", new Clip("malkuth_sword_forward", null, List.of(), 20, false, 0));
        for (String w : new String[]{"fdbosses:fire_malkuth_warrior", "fdbosses:ice_malkuth_warrior"})
            put(to, w, "idle", new Clip("malkuth_warrior_idle", null, List.of(), 40, true, 0), "walk", new Clip("malkuth_warrior_walk", null, List.of(), 40, true, MobActs.STROLL), "party", new Clip("malkuth_warrior_attack", null, List.of(), 30, true, 0),
                    "photo", new Clip("malkuth_warrior_slam_earth", null, List.of(), 20, false, 0));
        // Sirok: a worm out of the floor, swaying from the root up
        for (String c : new String[]{"idle", "walk", "party", "photo"}) {
            float k = c.equals("idle") ? 3 : c.equals("walk") ? 5 : 8;
            Pose worm = (r, t) -> {
                float len = c.equals("walk") ? 40 : c.equals("idle") ? 80 : 64;
                for (int i = 7; i >= 1; i--) r.turn("body" + i, 0.6F * k * sin(t, len, 0.25F - 0.07F * (7 - i)), 0.5F * k * sin(t, len, -0.06F * (7 - i)), k * sin(t, len, -0.06F * (7 - i)));
                r.turn("head", 3 * k * hill(t, len / 2, 0), 2 * k * sin(t, len, 0.3F), 0);
            };
            Pose rear = (r, t) -> { float u = into(t); for (int i = 7; i >= 1; i--) r.turn("body" + i, -4 * u, 3 * u, 6 * u); r.turn("head", -12 * u, 0, 22 * u); };
            put(to, "block_factorys_bosses:sandworm", c, c.equals("photo") ? once(16, rear) : loop(c.equals("walk") ? 40 : c.equals("idle") ? 80 : 64, worm));
        }
        MobGags.acts(to);
        MobParty.acts(to);
        MobLine.acts(to);
        // the Harbinger's own way: he hangs in the air, the two smaller heads are his hands
        put(to, "cataclysm:the_harbinger", "idle", loop(80, hover(0.9F, 0.2F)), "walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, slither(0.9F)),
                "party", loop(64, (r, t) -> { float d = hill(t, 21.333F, 0), s = sin(t, 64, 0); r.go(0.04F * s, 0.03F * sin(t, 32, 0), 0); r.tilt(5 + 9 * d, 10 * s, 6 * s); r.turn("head", 26 * hill(t, 21.333F, -0.1F) - 8, 0, 0); r.turn("armR", 22 * d, 12 * s, 0); r.turn("armL", 22 * hill(t, 21.333F, 0.5F), 12 * s, 0); r.turn("jaw", 18 * d, 0, 0); }),
                "photo", once(16, (r, t) -> { float k = into(t); r.go(0, 0.03F * k, 0.05F * k); r.tilt(6 * k, 14 * k, 15 * k); r.turn("head", -6 * k, -12 * k, 12 * k); r.turn("armR", -10 * k, 24 * k, 10 * k); r.turn("armL", -10 * k, -34 * k, 10 * k); r.turn("jaw", 30 * k, 0, 0); }));
    }

    static void fill(Map<String, Map<String, Clip>> to) { MobCastMoves.fill(to); }
}
