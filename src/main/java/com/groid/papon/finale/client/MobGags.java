package com.groid.papon.finale.client;

import com.groid.papon.finale.client.MobActs.Clip;
import com.groid.papon.finale.client.MobActs.Pose;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.client.MobMoves.*;

/** The acts of the party's gags, third round (docs/FINALE_HANDOFF.md, the user's 28 notes): what the script asks for by name. */
final class MobGags {
    private MobGags() {}

    // ------------------------------------------------------------------ back from the Tempest

    /** How far back (9 ticks), one foot after the rest (11..19), a look at whoever is beside (28..49), and the shiver that wears off. */
    private static float back(float t) { return snap(t, 0, 9); }

    private static float step(float t) { return ease(t, 11, 19); }

    private static float aside(float t) { return ease(t, 28, 33) * (1 - ease(t, 42, 48)); }

    private static float shiver(float t) { return 0.7F * sin(t, 5, 0) * (1 - 0.75F * ease(t, 10, 40)); }

    /** Back from something bright: the weight on the heels, the chin in, the eyes on it; hands low and half open; a small step; a look aside. (60) */
    static Pose recoil(float s) {
        return (r, t) -> {
            float k = back(t), st = step(t), l = aside(t), j = shiver(t);
            String b = s > 0 ? "L" : "R";
            r.sway(0.004F * j, -0.022F * k, -0.045F * k - 0.02F * st);
            r.lean(-10 * k - 2 * st + j, 5 * s * k + 6 * s * l, 2 * s * k);
            hands(r, k, j);
            r.lift("leg" + b);
            r.aim("leg" + b, 0.12F, -1, -0.30F * st, st);
            r.aim("shin" + b, 0.06F, -1, -0.42F * st, st);
            r.lift(null);
            r.shift("head", 0, -0.006F * k, -0.014F * k);
            r.turn("head", 3 * k + j + 4 * l, -4 * s * k + 34 * s * l, 2 * s * k);
            r.turn("jaw", 9 * k, 0, 0);
        };
    }

    /** Low, away from the body, the palms toward it. */
    private static void hands(MobRig r, float k, float j) {
        for (String a : new String[]{"R", "L"}) {
            r.aim("arm" + a, 0.55F, -0.95F, 0.18F, 0.9F * k);
            r.aim("fore" + a, 0.45F, -0.55F, 0.75F, 0.9F * k);
            r.turn("arm" + a, 2 * j, 0, 0);
        }
    }

    // ------------------------------------------------------------------ up at Zero

    /** Up at somebody very tall; not a breath; then it starts to shake, and looks at the floor instead. {@code late}: ticks already gone. (80, and on in 20s) */
    static Pose scared(boolean paws, float late) {
        return (r, at) -> {
            float t = at + late, d = ease(t, 28, 44), u = snap(t, 0, 10) * (1 - d), a = ease(t, 24, 64);
            float j = a * sin(t, 4, 0), q = a * sin(t, 5, 0.3F);
            if (paws) {
                r.sway(0.010F * j, 0.03F * u - 0.13F * d + 0.006F * q, -0.05F * u - 0.03F * d);
                r.lean(-13 * u + 5 * d + 1.2F * q, 1.8F * j, 1.6F * q);
                r.turn("head", -24 * u + 24 * d + 2 * q, 3 * j, 0);
                r.turn("jaw", 12 * u + 5 * d, 0, 0);
                return;
            }
            r.sway(0.007F * j, -0.035F * d, -0.025F * u - 0.02F * d);
            r.lean(-7 * u + 10 * d + 1.2F * q, 1.8F * j, 1.4F * q);
            for (String s : new String[]{"R", "L"}) {
                float o = s.equals("R") ? 1 : -1;
                r.shift("arm" + s, 0, 0.015F * u + 0.035F * d, 0);
                r.aim("arm" + s, 0.25F, -1, -0.12F, u);
                r.aim("arm" + s, -0.12F, -0.45F, 0.8F, 0.9F * d);
                r.turn("arm" + s, 3.5F * (o > 0 ? j : q), 0, 3 * (o > 0 ? q : j));
                r.aim("leg" + s, -0.10F, -1, 0.05F, 0.9F * d);
                r.turn("leg" + s, 1.5F * q * o, 0, 2.5F * j);
            }
            r.turn("head", -30 * u + 32 * d + 2 * q, 2.5F * j, 1.5F * q);
            r.turn("jaw", 14 * u + 4 * d + 2 * q, 0, 0);
        };
    }

    // ------------------------------------------------------------------ the two skeletons

    /** Squaring up, a good way apart: chest out, arms wide of the body, fists; rolls its shoulders, its head over on one side, the other; and at {@code feint} a step at the other one, as if. (72) */
    static Pose loom(float feint) {
        return (r, t) -> {
            float s = sin(t, 60, 0), h = swap(t, 60, 0.1F), b = sin(t, 30, 0), f = snap(t, feint, feint + 5) * (1 - ease(t, feint + 9, feint + 17));
            r.go(0, 0, 0.09F * f);
            r.sway(0.02F * s, 0.012F * b - 0.02F * f, 0.02F * f);
            r.lean(-4 + 2 * b + 15 * f, 11 * s, 4 * s);
            for (String a : new String[]{"R", "L"}) {
                float w = a.equals("R") ? hill(t, 60, 0) : hill(t, 60, 0.5F);
                r.shift("arm" + a, 0, 0.022F * w, 0.006F * w);
                r.aim("arm" + a, 0.8F, -0.75F, -0.10F + 0.15F * w - 0.5F * f, 0.95F);
                r.aim("fore" + a, 0.35F, -0.8F, 0.5F + 0.5F * f, 0.95F);
            }
            r.turn("head", 8 + 3 * b - 14 * f, -6 * s, 17 * h * (1 - f));
            r.turn("jaw", 5 + 5 * hill(t, 30, 0.2F) + 24 * f, 0, 0);
        };
    }

    /** All of it at once, thrown back, a hand on its belly, the other on its knee, and off it. (40) */
    static Pose laugh() {
        return (r, t) -> {
            float ha = hill(t, 8, 0), s = sin(t, 40, 0), b = hill(t, 40, 0);
            r.sway(0.01F * s, -0.02F + 0.014F * ha, -0.02F);
            r.lean(-15 + 6 * b - 4 * ha, 9 * s, 5 * s);
            r.aim("armR", 0.55F, -0.7F, 0.45F, 1);
            r.aim("foreR", -1, -0.15F, 0.75F, 1);
            float up = hill(t, 20, 0);
            r.aim("armL", 0.7F, -0.55F + 0.6F * up, 0.45F, 1);
            r.aim("foreL", 0.15F, -0.6F + 1.2F * up, 0.8F, 1);
            for (String a : new String[]{"R", "L"}) r.shift("arm" + a, 0, 0.012F * ha, 0);
            r.turn("neck", -8, 0, 0);
            r.turn("head", -18 + 9 * b - 5 * ha, 7 * s, 9 * s);
            r.turn("jaw", 22 + 12 * ha, 0, 0);
        };
    }

    /** Where the two right hands meet, in blocks as drawn at scale 1: the floor to there, half the way between the two where they stand (Room.DAP_APART), and how far they step up. */
    static final float DAP_UP = 2.55F, DAP_HALF = 2.2F, DAP_STEP = 0.58F;

    /** The firm one, at arm's length: wound up, a stride in, clasped at 18; it holds, two arms that could break walls; pumped twice (26..38), a nod; and off. (60) {@code size}: a block of its
     *  rig as drawn, in parts of its height. */
    static Pose dap(float size, String hand) {
        return (r, t) -> {
            float w = ease(t, 0, 10) * (1 - ease(t, 12, 17)), c = ease(t, 12, 18), walk = ease(t, 4, 18), hit = Math.max(0, 1 - Math.abs(t - 19.5F) / 2.5F);
            float pump = hill(t - 26, 6, 0) * (t > 26 && t < 38 ? 1 : 0), n = hill(t - 40, 10, 0) * (t > 40 && t < 50 ? 1 : 0), st = hill(t - 4, 14, 0) * (t > 4 && t < 18 ? 1 : 0);
            r.lift("legR"); r.turn("legR", -26 * st, 0, 0); r.turn("shinR", 30 * st, 0, 0); r.lift(null);
            r.go(0, 0.012F * st, DAP_STEP * size * walk);
            r.sway(0, -0.02F * w - 0.012F * hit, -0.02F * w + 0.03F * c);
            r.lean(-6 * w + 2 * c + 2 * hit, -26 * w + 26 * c, -4 * w);
            r.aim("armR", 1, 0.15F, -0.65F, w);
            r.aim("foreR", 0.6F, 0.7F, 0.15F, w);
            r.reach("R", 0, (DAP_UP - 0.10F * hit - 0.20F * pump) * size, DAP_HALF * size, 0.5F, -1, -0.1F, c, hand);
            // the other one a fist, low
            r.aim("armL", 0.55F, -0.85F, -0.2F, 0.95F); r.aim("foreL", 0.2F, -0.5F, 0.85F, 0.95F);
            r.turn("head", -4 * w + 4 * hit + 13 * n - 3 * c, 14 * w - 12 * c, 7 * c * (1 - n));
            r.turn("jaw", 12 * c + 8 * pump, 0, 0);
        };
    }

    /** Without its crossbow. */
    private static Pose unarmed(Pose p) { return (r, t) -> { p.at(r, t); r.drop("crossbow"); }; }

    /** His ribs lent to the band: arms out of the way, stock still, only the head keeps time. (32) */
    static Pose ribs() {
        return (r, t) -> {
            r.lean(-7, 0, 0);
            for (String a : new String[]{"R", "L"}) { r.aim("arm" + a, 1, 0.12F, -0.28F, 1); r.aim("fore" + a, 0.75F, 0.75F, 0.1F, 1); }
            r.turn("head", 11 * hill(t, 16, 0) - 9, 6 * sin(t, 32, 0), 5 * sin(t, 32, 0.1F));
            r.turn("jaw", 8 * hill(t, 16, 0.3F), 0, 0);
        };
    }

    // ------------------------------------------------------------------ the worm

    private static final String[] MOUTH = {"mouth_bottom_left", "mouth_bottom_right", "mouth_top_left", "mouth_top_right"};
    private static final String[] WORM = {"body5", "body4", "body3", "body2", "body1", "head"};
    /** Its spine (degrees forward, body5 to the head): reared up; down on the table; what it throws up over; ashamed. */
    private static final float[] REAR = {-15, -12, -10, -7, -6, -6}, TABLE = {27, -1, -8, -17, -7, 11}, OVER = {4, 0, -3, -6, -7, -7}, GLUM = {-3, -1, 3, 8, 11, 10};

    private static float[] mix(Object... of) {
        float[] m = new float[6];
        for (int i = 0; i < of.length; i += 2) for (int n = 0; n < 6; n++) m[n] += ((float[]) of[i])[n] * (float) of[i + 1];
        return m;
    }

    /** All of it at a moment: its spine's bends (body5 to the head), rolls and yaws, degrees; and how far its mouth is open. */
    private interface Worm { float[] at(float t); }

    private static float[] worm(float[] bend, float open, float roll, float yaw) {
        float[] w = new float[19];
        for (int i = 0; i < 6; i++) { w[i] = bend[i]; w[6 + i] = roll; w[12 + i] = yaw; }
        w[18] = open;
        return w;
    }

    /** A motion of it as a pose: what is further up it comes later, like a rope's end; and out of the motion before ({@code was}, from its tick {@code left} on) over {@code in} ticks, so that nothing jumps where one ends and the next begins. */
    private static Pose flows(Worm now, Worm was, float left, float in) {
        return (r, t) -> {
            float[] w = new float[19];
            for (int i = 0; i < 6; i++) {
                float u = t - 0.4F * i, k = was == null ? 1 : ease(t, 0, in);
                float[] a = now.at(u), b = k < 1 ? was.at(left + u) : a;
                for (int n = i; n < 18; n += 6) w[n] = b[n] + k * (a[n] - b[n]);
                if (i == 0) { a = now.at(t); b = k < 1 ? was.at(left + t) : a; w[18] = b[18] + k * (a[18] - b[18]); }
            }
            r.petals("body1", "head", w[18], MOUTH);
            for (int i = 5; i >= 0; i--) r.turn(WORM[i], w[i], w[12 + i], w[6 + i]);
        };
    }

    private static Pose[] sirok() {
        Worm gulp = t -> {
            // up; down on the table with its whole weight, there at 20, and a little further than it meant to
            float up = ease(t, 0, 12), down = ease(t, 12, 20.5F), out = ease(t, 27, 39), u = up * (1 - down), d = down * (1 - out) + 0.07F * ease(t, 18, 21) * (1 - ease(t, 21, 26));
            // what it has taken goes down it: a shudder from the head to the floor
            float open = 58 * ease(t, 3, 14) * (1 - ease(t, 21.5F, 26)) + 10 * hill(t, 6, 0) * ease(t, 26, 29) * (1 - ease(t, 35, 40));
            float[] w = worm(mix(REAR, u + 0.35F * out, TABLE, d), open, 0, 0);
            for (int i = 0; i < 6; i++) { float g = Math.max(0, 1 - Math.abs(t - 28 - 3 * (5 - i)) / 4.5F); g = g * g * (3 - 2 * g); w[i] += 7 * g; w[6 + i] += 6 * g * (i % 2 == 0 ? 1 : -1); }
            return w;
        }, stuffed = t -> {
            float s = sin(t, 40, 0), b = sin(t, 40, 0.2F);
            float[] w = worm(mix(REAR, 0.35F + 0.12F * b, GLUM, 0.15F), 5 + 5 * hill(t, 20, 0), 2.6F * s, 1.2F * b);
            w[5] += 4 * hill(t, 20, 0.2F); w[11] += 12 * sin(t, 40, -0.12F);
            return w;
        }, hurl = t -> {
            // (the blow: over with it and away from him, at once)
            float hit = ease(t, -1, 2) * (1 - ease(t, 3, 9)), heave = ease(t, 3, 8.5F) * (1 - ease(t, 8, 14)), v = ease(t, 7, 14) * (1 - ease(t, 29, 40)), sag = ease(t, 31, 46), j = v * sin(t, 6, 0);
            return worm(mix(REAR, 0.75F * heave, TABLE, 0.35F * hit, OVER, v * (1 + 0.2F * sin(t, 8, 0)), GLUM, sag), 62 * ease(t, 4, 10) * (1 - ease(t, 30, 39)) + 24 * hit + 4 * j + 6 * sag, 1.4F * j + 5 * hit, 1.2F * v * sin(t, 8, 0.3F));
        }, glum = t -> {
            float s = sin(t, 60, 0), b = sin(t, 30, 0);
            float[] w = worm(mix(GLUM, 1 + 0.08F * b), 6 + 3 * b, 1.2F * s, 0.8F * s);
            w[5] += 3 * b; w[11] += 7 * sin(t, 60, 0.1F);
            return w;
        };
        return new Pose[]{flows(gulp, null, 0, 0), flows(stuffed, gulp, 48, 12), flows(hurl, stuffed, 24, 3), flows(glum, hurl, 44, 14)};
    }

    // ------------------------------------------------------------------

    static void acts(Map<String, Map<String, Clip>> to) {
        recoils(to);
        // up at Zero
        for (String id : new String[]{"twilightforest:kobold", "twilightforest:redcap", "twilightforest:skeleton_druid", "minecraft:spider", "twilightforest:swarm_spider"}) {
            boolean paws = id.contains("spider");
            put(to, id, "scared", once(80, scared(paws, 0)), "tremble", loop(20, scared(paws, 80)));
        }
        // after the slime: on its back, its arms and legs wherever they fell; and one on its face. Its own idle is out of it.
        put(to, "mutantmonsters:mutant_zombie",
                "dead", once(2, (r, t) -> {
                    r.turn("waist", -14, 0, 0); r.turn("chest", -16, 0, 5); r.turn("head", -40, 14, 18);
                    r.tilt(-90, 0, 0);
                    r.settle();
                    r.drop("armR", "foreR", 1, -0.55F); r.drop("armL", "foreL", 1, 0.25F);
                    r.aim("foreL", 0.35F, 0, -1, 1);
                    r.drop("legR", "shinR", 0.45F, 1); r.drop("legL", "shinL", 0.75F, 0.75F);
                    r.go(0, 0, 0.45F);
                    r.settle();
                }),
                "dead2", once(2, (r, t) -> {
                    r.turn("waist", -8, 0, 0); r.turn("chest", -22, 0, 0); r.turn("head", -34, 42, 0);
                    r.tilt(90, 0, 0);
                    r.settle();
                    r.drop("armR", "foreR", 0.55F, 1); r.drop("armL", "foreL", 1, -0.35F);
                    r.aim("foreR", -0.35F, 0, 1, 1);
                    r.drop("legR", "shinR", 0.55F, -1); r.drop("legL", "shinL", 0.3F, -1);
                    r.go(0, 0, -0.5F);
                    r.settle();
                }));
        put(to, "mutantmonsters:mutant_skeleton", "loom", once(72, unarmed(loom(40))), "laugh", loop(40, unarmed(laugh())), "dap", once(60, unarmed(dap(1 / (0.954F * 3.5727F), null))), "ribs", loop(32, ribs()));
        put(to, "mutantmore:mutant_wither_skeleton", "loom", once(72, loom(56)), "laugh", loop(40, laugh()), "dap", once(60, dap(1 / (0.916F * 1.2F * 3.5949F), "rightHand")));
        // one stick, the other stick, on whatever is in front of its face (MobActs.dress puts them in its hands)
        put(to, "twilightforest:kobold",
                "mallets", loop(16, (r, t) -> {
                    float a = (float) Math.pow(hill(t, 16, 0), 0.7), b = (float) Math.pow(hill(t, 16, 0.5F), 0.7);
                    r.sway(0.02F * (a - b), 0.02F * hill(t, 8, 0.25F), 0.01F);
                    r.lean(3, 12 * (b - a), 3 * (a - b));
                    r.aim("armR", 0.15F, 0.15F + 1.1F * a, 1, 1);
                    r.aim("armL", 0.15F, 0.15F + 1.1F * b, 1, 1);
                    r.turn("head", -4 + 8 * hill(t, 8, 0), 9 * (b - a), 4 * (a - b));
                    r.turn("jaw", 12, 0, 0);
                }),
                "ride", loop(20, (r, t) -> {
                    float u = Math.max(0, sin(t, 10, 0)), s = sin(t, 20, 0);
                    r.lean(-8 + 5 * u, 6 * s, 7 * s);
                    r.go(0, -0.31F + 0.06F * u, 0);
                    r.aim("legR", 0.45F, -0.12F + 0.25F * u, 1, 1); r.aim("legL", 0.45F, -0.12F + 0.25F * u, 1, 1);
                    r.aim("armR", 1, 0.75F + 0.35F * hill(t, 10, 0.1F), 0.1F, 1); r.aim("armL", 1, 0.75F + 0.35F * hill(t, 10, 0.35F), 0.1F, 1);
                    r.turn("head", -10 + 5 * u, 6 * s, 6 * s);
                    r.turn("jaw", 24 + 8 * u, 0, 0);
                }));
        // out of a barrel, by a straw: the lips never close on it; two gulps go down
        put(to, "alexscaves:tremorzilla", "sip", loop(40, (r, t) -> {
            float g = hill(t, 20, 0), s = sin(t, 40, 0);
            r.lean(4 + 0.8F * g, 0, 0.6F * s);
            r.turn("neck", 17 + 1.5F * g, 1.5F * s, 0);
            r.shift("neckSlope", 0, -0.010F * hill(t, 20, -0.1F), 0.010F * hill(t, 20, -0.1F));
            r.shift("neckSpikes", 0, 0.006F * hill(t, 20, -0.3F), -0.008F * hill(t, 20, -0.3F));
            r.turn("head", 2 - 5 * g, 0, 1.5F * s);
            r.turn("jaw", 14 - 3 * g, 0, 0);
            tail(r, t, 14, 40);
        }));
        Pose[] w = sirok();
        put(to, "block_factorys_bosses:sandworm", "gulp", once(52, w[0]), "stuffed", once(30, w[1]), "hurl", once(48, w[2]), "glum", once(34, w[3]));
        // there, there; and then he cannot help it
        put(to, "twilightforest:alpha_yeti",
                "patback", loop(20, (r, t) -> {
                    float u = (float) Math.pow(hill(t, 10, 0.5F), 0.8), s = sin(t, 20, 0);
                    r.lean(9 - 5 * u, 7 - 4 * u, 2 * s);
                    r.aim("armR", -0.12F, -0.12F + 0.62F * u, 1, 1);
                    r.aim("armL", 0.35F, -1, 0.05F, 0.8F);
                    r.turn("mouth", 6 + 5 * u, 0, 0);
                }),
                "laugh", loop(40, (r, t) -> {
                    float ha = hill(t, 8, 0), s = sin(t, 40, 0), b = hill(t, 40, 0);
                    r.sway(0.03F * s, 0.03F * ha - 0.02F, 0);
                    r.lean(-13 + 9 * b - 3 * ha, 7 * s, 5 * s);
                    r.aim("armR", -0.42F, -0.62F + 0.05F * ha, 0.72F, 1); r.aim("armL", -0.42F, -0.62F + 0.05F * ha, 0.72F, 1);
                    r.turn("mouth", 14 + 16 * ha, 0, 0);
                }));
        // over what is written there, a line, the next line; and straight again: did anybody see?
        put(to, "cataclysm:maledictus",
                "readover", loop(60, (r, t) -> readover(r, t, 1)),
                "gulpdown", once(40, (r, t) -> {
                    float k = 1 - ease(t, 1, 15), l = ease(t, 15, 20) * (1 - ease(t, 23, 28)), m = ease(t, 24, 29) * (1 - ease(t, 36, 40)), g = hill(t - 32, 6, 0) * (t > 32 && t < 38 ? 1 : 0);
                    readover(r, 0, k);
                    weapons(r, 1 - k);
                    r.lean(-3 * (1 - k), 10 * l - 10 * m, 0);
                    r.turn("head", 9 * g - 3 * (1 - k), 38 * l - 38 * m, 0);
                }));
        // it is not going to; it is not going to; it has
        put(to, "mutantmonsters:mutant_creeper", "holdin", once(60, (r, t) -> {
            float k = ease(t, 0, 40), go = snap(t, 44, 49), h = k * (1 - go), a = h * h, j = a * sin(t, 3, 0), q = a * sin(t, 4, 0.3F), slump = ease(t, 48, 58), puff = Math.max(0, 1 - Math.abs(t - 46) / 3);
            r.sway(0.018F * j, -0.11F * h + 0.05F * puff - 0.07F * slump, 0.012F * q - 0.04F * h);
            r.lean(9 * h - 13 * puff - 4 * slump, 5 * j, 4 * q);
            r.turn("neck", 14 * h - 12 * puff - 6 * slump, 0, 3 * j);
            r.turn("head", 12 * h - 16 * puff - 9 * slump, 7 * j, 5 * q + 11 * slump);
        }));
        // the Father in his own colours is a mob of his own (dagonzillaevolved: dark purple, pink where it glows): all he does here, there too
        Map<String, Clip> his = new HashMap<>(to.get("benstitans:dagonzilla"));
        his.forEach((n, c) -> put(to, "benstitans:dagonzillaevolved", n, c));
        // the Skyvern: its body is hung on it by {@link Skyvern}; here its head goes with it
        put(to, Skyvern.ID, "idle", loop(80, head(5, 80)), "walk", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, head(8, 40)), "fly", loop(40, head(8, 40)), "glide", loop(80, head(3, 80)), "party", loop(64, head(14, 64)),
                "photo", once(16, (r, t) -> { float k = into(t); r.turn("head", -10 * k, 0, 17 * k); r.turn("jaw", 30 * k, 0, 0); }));
    }

    private static Pose head(float deg, float len) { return (r, t) -> { r.turn("head", 0.6F * deg * sin(t, len, 0.3F), deg * sin(t, len, 0.25F), deg * sin(t, len, 0.1F)); r.turn("jaw", 6 + 5 * sin(t, len / 2, 0), 0, 0); }; }

    /** Both his weapons out of everybody's way, and off the floor. */
    private static void weapons(MobRig r, float k) { r.aimBy("halberd", "halberd2", 0.75F, 0.45F, 0.35F, k); r.aimBy("left_mace", "cube_r19", 0.85F, 0.35F, 0.35F, k); }

    private static void readover(MobRig r, float t, float k) {
        float u = (t % 30) / 30, line = 1 - 2 * ease(u, 0.02F, 0.80F) + 2 * ease(u, 0.82F, 0.99F), n = Math.floorMod((int) (t / 30), 2) + ease(u, 0.82F, 0.99F), low = n > 1 ? 2 - n : n;
        if (n > 1) low = 1 - (n - 1);
        r.sway(0, 0, 0.02F * k);
        r.lean((23 + 1.5F * low) * k, 4 * line * k, 0);
        for (String s : new String[]{"R", "L"}) { r.aim("arm" + s, 0.85F, -0.55F, 0.05F, k); r.aim("fore" + s, 0.55F, -0.45F, 0.6F, k); }
        weapons(r, k);
        r.turn("head", (10 + 6 * low) * k, 15 * line * k, 4 * line * k);
    }

    private static void recoils(Map<String, Map<String, Clip>> to) {
        String[] front = {"cataclysm:maledictus", "hadean_breathe:hadean_enforcer", "legendary_monsters:posessed_paladin", "groidcinematics:paimon", "cataclysm:scylla", "cataclysm:netherite_monstrosity",
                "cataclysm:ender_guardian", "aether:valkyrie_queen", "twilightforest:lich", "realmrpg_demons:ancient_demon_lord", "cataclysm:ignis", "aether:sun_spirit", "mutantmonsters:mutant_zombie", "twilightforest:alpha_yeti",
                "twilightforest:knight_phantom", "legendary_monsters:the_obliterator", "mutantmonsters:mutant_skeleton", "mutantmore:mutant_wither_skeleton"};
        for (int i = 0; i < front.length; i++) put(to, front[i], "recoil", once(60, recoil(i % 2 == 0 ? 1 : -1)));
        put(to, "cataclysm:maledictus", "recoil", once(60, (r, t) -> { recoil(1).at(r, t); weapons(r, back(t)); }));
        put(to, "legendary_monsters:posessed_paladin", "recoil", once(60, (r, t) -> { recoil(1).at(r, t); r.aimBy("sword", "bone", 0.75F, 0.05F, 0.65F, back(t)); }));
        // he hangs in the air: all of him goes back
        put(to, "cataclysm:the_harbinger", "recoil", once(60, (r, t) -> {
            float k = back(t), l = aside(t), j = shiver(t);
            r.go(0, 0.015F * k, -0.05F * k - 0.02F * step(t));
            r.tilt(-10 * k + j, 4 * k + 8 * l, 0);
            r.turn("head", 4 * k + j, 30 * l, 3 * k);
            r.turn("armR", 7 * k + 2 * j, 10 * k, 0);
            r.turn("armL", 7 * k - 2 * j, -10 * k + 18 * l, 0);
            r.turn("jaw", 10 * k, 0, 0);
        }));
        // three heads: two keep their eyes on it, one looks at who else has seen it
        put(to, "minecraft:wither", "recoil", once(60, (r, t) -> {
            float k = back(t), l = aside(t), j = shiver(t);
            r.go(0, 0.015F * k, -0.06F * k - 0.02F * step(t));
            r.tilt(-10 * k + j, 6 * k, 2 * k);
            r.turn("head", 3 * k + j, 5 * l, 0);
            r.turn("right_head", 5 * k - j, 34 * l, 4 * k);
            r.turn("left_head", 7 * k + j, -30 * ease(t, 34, 38) * (1 - ease(t, 46, 51)), -4 * k);
        }));
        // the axe stays on his shoulder
        put(to, "eeeabsmobs:nameless_guardian", "recoil", once(60, (r, t) -> {
            float k = back(t), st = step(t), l = aside(t), j = shiver(t);
            r.sway(0, -0.02F * k, -0.045F * k - 0.015F * st);
            r.lean(-9 * k - 2 * st + j, -5 * k - 6 * l, 0);
            r.aim("armL", 0.6F, -0.9F, 0.2F, k);
            r.aim("foreL", 0.45F, -0.45F, 0.8F, k);
            r.turn("head", 4 * k + j + 4 * l, 4 * k - 34 * l, 0);
        }));
        // a man to the waist: he goes back, and the cow a step
        put(to, "twilightforest:minoshroom", "recoil", once(60, (r, t) -> {
            float k = back(t), l = aside(t), j = shiver(t);
            r.sway(0, -0.01F * k, -0.02F * k - 0.02F * step(t));
            r.bust(-11 * k + j, 5 * k + 6 * l, 2 * k, 0.53F, 0.26F, "body", "head", "hat", "armR", "armL");
            r.aim("armR", 0.7F, -0.35F, 0.6F, k);
            r.aim("armL", 0.6F, -0.75F, 0.35F, k);
            r.turn("head", 3 * k + j + 4 * l, 34 * l, 2 * k);
        }));
        // her gown does not bend: all of her goes back in it
        put(to, "twilightforest:snow_queen", "recoil", once(60, gown((r, t) -> {
            float k = back(t), l = aside(t), j = shiver(t);
            r.go(0, 0, -0.03F * k - 0.03F * step(t));
            r.tilt(-6 * k + 0.7F * j, 5 * k + 5 * l, 1.5F * k);
            r.aim("armR", 0.5F, -0.75F, 0.5F, k);
            r.aim("armL", 0.5F, -0.75F, 0.5F, k);
            r.turn("head", k + j + 4 * l, 32 * l, 2 * k);
        })));
    }
}
