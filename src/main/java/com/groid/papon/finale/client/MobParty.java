package com.groid.papon.finale.client;

import com.groid.papon.finale.client.MobActs.Clip;
import com.groid.papon.finale.client.MobActs.Pose;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.client.MobMoves.*;

/** The acts of the fifth draft's gags (docs/FINALE_HANDOFF.md §0, the user's 20 notes and their picks): the axe in everybody's way, the cake, the stolen arm, the conga line, the coat check, the robot. */
public final class MobParty {
    private MobParty() {}

    /** Who comes to look at a cake or a creeper: on two legs; and on four. */
    public static final String[] GUESTS = {"twilightforest:kobold", "twilightforest:redcap", "enemyexpansion:goblin", "realmrpg_demons:chort", "alexscaves:underzealot", "twilightforest:skeleton_druid", "alexscaves:gingerbread_man", "realmrpg_demons:imp_guard"},
            BEASTS = {"enemyexpansion:meature", "alexsmobs:raccoon", "alexsmobs:capuchin_monkey", "twilightforest:helmet_crab", "alexsmobs:roadrunner"};

    // ------------------------------------------------------------------ in the way

    /** The axe upright beside him ({@code k} 0), a guard's. */
    private static void bar(MobRig r, float k, float bounce) {
        r.aim("armR", Mth.lerp(k, 0.35F, 0.75F), Mth.lerp(k, -0.25F, -0.12F) + 0.1F * bounce, Mth.lerp(k, 0.45F, 0.8F), 1);
        r.aim("foreR", Mth.lerp(k, 0.1F, 0.6F), Mth.lerp(k, 0.35F, -0.05F) + 0.1F * bounce, 0.8F, 1);
        r.aimBy("axe", "axe_head", Mth.lerp(k, 0.05F, 1), Mth.lerp(k, 1, 0.02F) + 0.16F * bounce, Mth.lerp(k, 0.05F, 0.12F), 1);
        r.aim("armL", 0.25F, -1, 0.05F, 0.9F);
        r.aim("foreL", 0.12F, -1, 0.15F, 0.9F);
    }

    /** The axe up over his shoulder and straight down in front of whoever is ahead of him, blade to the floor: a wall. Down at 12; {@code k}: 0 upright, 1 down and there. */
    private static void chop(MobRig r, float wind, float k, float bounce) {
        r.sway(0, 0.02F * wind - 0.05F * k, 0.05F * k - 0.03F * wind);
        r.lean(-9 * wind + 13 * k - 3 * bounce, 10 * wind - 6 * k, 0);
        bar(r, 0, 0);
        float w = Math.max(wind, k);
        r.reach("R", Mth.lerp(k, -0.20F, -0.06F), Mth.lerp(k, 0.98F, 0.56F) + 0.03F * bounce, Mth.lerp(k, 0.12F, 0.40F), 0.8F, -0.5F, 0, w, null);
        // (over the top: up and back, up, ahead, and down)
        float a = (Mth.lerp(k, 90 + 28 * wind, -4) + 9 * bounce) * Mth.DEG_TO_RAD;
        r.aimBy("axe", "axe_head", 0.02F, Mth.sin(a), Mth.cos(a), 1);
    }

    /** A guard doing his job: 12 ticks to down; and stands there. */
    private static Pose chops() {
        return (r, t) -> {
            float w = ease(t, 0, 7), k = ease(t, 8, 12), b = t > 12 ? (float) Math.exp(-(t - 12) * 0.4F) * Mth.sin((t - 12) * 1.4F) : 0, br = sin(t, 60, 0) * ease(t, 20, 30);
            chop(r, w * (1 - k), k * k, b);
            r.lean(0.7F * br, 0, 0);
            r.turn("head", 6 - 8 * ease(t, 18, 26), 0, 0);
        };
    }

    // ------------------------------------------------------------------ whoever is standing round it

    /** Away from it, quick small steps, and there, an arm up before the face, shaking a little. {@code by}: how far, in parts of its height. */
    private static Pose backoff(float by, boolean paws) {
        return (r, t) -> {
            float k = ease(t, 0, 16), step = k > 0 && k < 1 ? sin(t, 5, 0) : 0, j = ease(t, 8, 18) * sin(t, 4, 0), q = ease(t, 8, 18) * sin(t, 5, 0.3F);
            r.go(0, 0.03F * Math.abs(step), -by * k);
            if (paws) { r.sway(0.006F * j, -0.05F * k, -0.04F * k); r.lean(-8 * k, 2 * j, 2 * q); r.turn("head", -8 * k + 2 * q, 3 * j, 0); return; }
            r.sway(0.006F * j, -0.05F * k, -0.04F * k);
            r.lean(-10 * k + q, 3 * j, 1.5F * q + 4 * step);
            r.turn("legR", 24 * step, 0, 0); r.turn("legL", -24 * step, 0, 0);
            r.aim("armR", 0.3F, 0.3F + 0.04F * j, 0.9F, 0.95F * k); r.aim("armL", 0.45F, 0.05F + 0.04F * q, 0.9F, 0.95F * k);
            r.turn("head", -4 * k, 14 * k + 2 * j, 6 * k);
            r.turn("jaw", 16 * k, 0, 0);
        };
    }

    /** It is going to go up: down behind both arms, eyes on it over them, shaking harder as it does. (60) */
    private static Pose cower(boolean paws) {
        return (r, t) -> {
            float k = snap(t, 0, 9), a = 0.4F + 0.6F * ease(t, 10, 44), j = a * sin(t, 3, 0), q = a * sin(t, 4, 0.3F);
            r.go(0, 0, -0.10F * k);
            if (paws) { r.sway(0.012F * j, -0.10F * k, -0.05F * k); r.lean(-6 * k, 3 * j, 3 * q); r.turn("head", 12 * k + 3 * q, 4 * j, 0); r.turn("jaw", 14 * k, 0, 0); return; }
            r.sway(0.012F * j, -0.12F * k, -0.05F * k);
            r.lean(-6 * k + 2 * q, 3 * j, 2 * q);
            r.aim("armR", 0.35F, 0.85F, 0.55F, 0.95F * k); r.aim("armL", 0.35F, 0.85F + 0.05F * q, 0.55F, 0.95F * k);
            r.turn("armR", 4 * j, 0, 4 * q); r.turn("armL", 4 * q, 0, 4 * j);
            r.turn("head", 6 * k + 2 * q, 4 * j, 3 * q);
            r.turn("jaw", 20 * k, 0, 0);
        };
    }

    /** Oh. Up straight, that is all it was; then it gets there: the face away from it, a hand waved before it, a step off. {@code s}: which way. (60) */
    private static Pose disgust(boolean paws, float s) {
        return (r, t) -> {
            float up = ease(t, 0, 8), d = snap(t, 11, 20), w = ease(t, 20, 25) * sin(t, 7, 0);
            r.go(0.06F * s * d, 0, -0.10F - 0.10F * d);
            if (paws) { r.sway(0, -0.10F * (1 - up) - 0.03F * d, -0.04F * d); r.lean(-6 * d, 16 * s * d, 0); r.turn("head", -14 * d, 48 * s * d, 12 * s * d); return; }
            r.sway(0.02F * s * d, -0.12F * (1 - up), -0.03F * d);
            r.lean(-9 * d, 14 * s * d, 6 * s * d);
            String near = s > 0 ? "R" : "L", far = s > 0 ? "L" : "R";
            r.aim("arm" + near, 0.15F + 0.35F * w, 0.45F, 0.85F, 0.95F * d);
            r.aim("arm" + far, 0.3F, -0.9F, 0.1F, 0.9F * d);
            r.turn("head", -12 * d, 46 * s * d, 12 * s * d);
            r.turn("jaw", 8 * d, 0, 0);
        };
    }

    /** Polite applause, small and quick, in front of the chest. (32) */
    private static Pose applause(float p) {
        return (r, t) -> {
            float c = hill(t, 8, p), s = sin(t, 32, p);
            r.lean(3, 3 * s, 2 * s);
            r.aim("armR", -0.18F + 0.34F * c, -0.12F, 1, 1); r.aim("armL", -0.18F + 0.34F * c, -0.12F, 1, 1);
            r.turn("head", 4 * hill(t, 16, p), 6 * s, 4 * s);
        };
    }

    // ------------------------------------------------------------------ in a line

    /** How far the Yeti's leg goes to either side of straight down in the conga, degrees: as far as he is carried on while it stands. */
    private static final float STRIDE = 36;

    /** Both hands on whoever is ahead: one, two, three, kick, all of it swung to that side. A bar is 52 ticks (four of the song's slow beats). */
    private static Pose conga(float arms) {
        return (r, t) -> {
            float s = sin(t, 26, 0), k = (float) Math.pow(Math.max(0, s), 2), l = (float) Math.pow(Math.max(0, -s), 2), b = hill(t, 13, 0);
            r.lift(null);
            r.lean(5, 9 * s, 7 * s);
            r.turn("legR", -34 * k + 14 * l, 0, 14 * k); r.turn("legL", -34 * l + 14 * k, 0, -14 * l);
            r.turn("shinR", 18 * l, 0, 0); r.turn("shinL", 18 * k, 0, 0);
            r.aim("armR", 0.14F, arms, 1, 1); r.aim("armL", 0.14F, arms, 1, 1);
            r.aim("foreR", 0.02F, arms, 1, 1); r.aim("foreL", 0.02F, arms, 1, 1);
            r.go(0.035F * s, 0.03F * b, 0);
            r.turn("head", -4, -9 * s, -10 * s);
            r.turn("jaw", 12 * b, 0, 0);
        };
    }

    // ------------------------------------------------------------------ the robot

    /** From one place to the next in two ticks, and stock still there: eight of them in 104 ticks, each a slow beat of the song. */
    private static float jerk(float t, float... at) {
        float u = t / 13;
        int i = Math.floorMod((int) Math.floor(u), at.length), n = (i + 1) % at.length;
        float k = Mth.clamp((u - (float) Math.floor(u)) * 13 / 2, 0, 1), over = (u - (float) Math.floor(u)) * 13;
        float ring = over > 2 ? 0.05F * (float) Math.exp(-(over - 2) * 0.9F) * Mth.cos((over - 2) * 2.6F) : 0;
        return Mth.lerp(k, at[i], at[n]) + ring * (at[n] - at[i]);
    }

    /** What is this about? One of the others; back at the crowd. (52) {@code s}: which way the others are. */
    private static float whom(float t, float s) { return s * (ease(t, 4, 9) - 1.7F * ease(t, 24, 29) + 0.7F * ease(t, 42, 47)); }

    // ------------------------------------------------------------------

    /** The headless knight's fists either side of something a pumpkin's size, its middle that high and that far in front of him (the model's blocks), turned round it by {@code turn} degrees. */
    private static void grip(MobRig r, float y, float z, float turn, float k) {
        float a = turn * Mth.DEG_TO_RAD, x = 0.72F * Mth.cos(a) / 4.759F, d = 0.72F * Mth.sin(a) / 4.759F;
        r.reach("R", -x, y / 4.759F, z / 4.759F + d, 1, -0.35F, -0.2F, k, "fist"); r.reach("L", x, y / 4.759F, z / 4.759F - d, 1, -0.35F, -0.2F, k, "fist7");
    }

    static void acts(Map<String, Map<String, Clip>> to) {
        for (int i = 0; i < GUESTS.length; i++) put(to, GUESTS[i], "backoff", once(40, backoff(0.55F, false)), "cower", once(60, cower(false)), "disgust", once(60, disgust(false, i % 2 == 0 ? 1 : -1)), "applause", loop(32, applause(i * 0.13F)));
        for (int i = 0; i < BEASTS.length; i++) put(to, BEASTS[i], "backoff", once(40, backoff(0.45F, true)), "cower", once(60, cower(true)), "disgust", once(60, disgust(true, i % 2 == 0 ? 1 : -1)));

        // ---- the guard of an empty prison: axe up; across; and, asked what for, down to the floor with it, and he thinks
        put(to, "cataclysm:aptrgangr",
                "guard", loop(80, (r, t) -> { float b = sin(t, 80, 0); r.lean(1 + 1.2F * b, 0, 0); bar(r, 0, 0.12F * b); r.turn("head", 3, 0, 0); }),
                "march", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, (r, t) -> { float b = hill(t, 10, 0); r.go(0, 0.012F * b, 0); r.lean(1, 0, 1.5F * sin(t, 20, 0)); bar(r, 0, 0.1F * b); r.turn("head", 5, 0, 0); }),
                "chop", once(46, chops()),
                // nobody has ever put it like that. Up with it, down on its head beside him; his own head over on one side; and he looks at the ceiling
                "thinks", once(70, (r, t) -> {
                    float d = ease(t, 8, 34), c = ease(t, 36, 48), look = ease(t, 42, 54);
                    chop(r, 0, 1 - d, 0);
                    r.lean(-3 * look, 5 * look, 3 * c);
                    r.reach("R", -0.34F, 0.60F, 0.20F, 0.9F, -0.4F, -0.2F, d, null);
                    // (from ahead of him, round to his side, its head to the floor)
                    r.aimBy("axe", "axe_head", 0.10F + 0.45F * hill(d, 1, 0), Mth.lerp(d, -0.07F, -1), Mth.lerp(d, 1, 0.12F), 1);
                    r.turn("head", -2 * (1 - look) - 18 * look, 16 * look, 14 * c);
                }),
                "nodding", loop(52, (r, t) -> { float n = hill(t, 26, 0), s = sin(t, 52, 0); r.lean(5 * n, 5 * s, 3 * s); bar(r, 0, 0.2F * n); r.turn("head", 12 * n, 0, 4 * s); }));
        put(to, "cataclysm:maledictus",
                // off duty: nothing in his hands, his wings folded; that hand out for it, nearly there (18); and back with it. He looks at what is in the way; and round at whose it is
                "stroll", new Clip(null, null, List.of(), 40, true, MobActs.STROLL, (r, t) -> { float a = sin(t, 20, 0); offduty(r); r.lean(3, 4 * a, 0); r.aim("armR", 0.2F, -1, 0.25F * a, 0.9F); r.aim("armL", 0.2F, -1, -0.25F * a, 0.9F); r.aim("foreR", 0.1F, -1, 0.3F + 0.2F * a, 0.9F); r.aim("foreL", 0.1F, -1, 0.3F - 0.2F * a, 0.9F); r.turn("head", 2 * hill(t, 10, 0), 0, 3 * a); }),
                "reach", once(56, (r, t) -> {
                    float g = ease(t, 2, 15), off = snap(t, 18, 23), k = g * (1 - ease(t, 18, 22)), drop = ease(t, 34, 42), round = ease(t, 30, 38), see = ease(t, 21, 25) * (1 - round);
                    offduty(r);
                    r.sway(0, 0, 0.05F * k - 0.05F * off * (1 - 0.6F * drop)); r.lean(15 * k - 9 * off * (1 - 0.7F * drop), -14 * k + 10 * round, 0);
                    r.aim("armR", 0.25F, -1, 0.1F, 0.9F); r.aim("foreR", 0.1F, -1, 0.35F, 0.9F);
                    r.aim("armL", 0.25F, -1, 0.1F, 0.9F); r.aim("foreL", 0.1F, -1, 0.35F, 0.9F);
                    r.aim("armL", 0.08F, -0.12F, 1, k); r.aim("foreL", 0, 0.05F, 1, k);
                    float up = off * (1 - drop);
                    r.aim("armL", 0.35F, -0.35F, 0.6F, up); r.aim("foreL", 0.35F, 0.95F, 0.25F, up);
                    r.turn("head", 9 * k + 14 * see - 5 * round, 74 * round, 5 * round);
                }),
                // he has said this before: both arms thrown at it, let drop, the other way
                "fedup", loop(60, (r, t) -> {
                    float u = ease(t, 2, 9) * (1 - ease(t, 24, 34)), v = ease(t, 34, 41) * (1 - ease(t, 50, 58)), b = hill(t, 10, 0) * Math.max(u, v);
                    offduty(r);
                    r.lean(5 * v - 7 * u + 2 * b, 8 * u - 8 * v, 3 * u);
                    r.aim("armR", 0.6F, -0.65F + 0.75F * u + 0.1F * b, 0.6F, 1); r.aim("foreR", 0.55F, -0.3F + 0.8F * u, 0.7F, 1);
                    r.aim("armL", 0.6F, -0.65F + 0.75F * Math.max(u, v) + 0.1F * b, 0.6F, 1); r.aim("foreL", 0.55F, -0.3F + 0.8F * Math.max(u, v), 0.7F, 1);
                    r.turn("head", 7 * b - 6 * u - 6, 0, 9 * u - 7 * v);
                }),
                // well? Hands on his hips
                "waits", loop(80, (r, t) -> { float s = sin(t, 80, 0); offduty(r); r.lean(-3, 3 * s, 2); for (String a : new String[]{"R", "L"}) { r.aim("arm" + a, 0.8F, -0.8F, -0.25F, 1); r.aim("fore" + a, -0.75F, -0.5F, 0.45F, 1); } r.turn("head", -8 + 2 * s, 0, 10); }),
                // very much enjoying himself; (24) one foot in the air
                "dancein", once(60, (r, at) -> {
                    float t = Math.min(at, 24), off = snap(at, 24, 29), drop = ease(at, 40, 48), s = sin(t, 16, 0), b = hill(t, 8, 0), k = 1 - ease(at, 24, 28);
                    offduty(r);
                    r.go(0, 0.05F * b * k, -0.10F * off);
                    r.sway(0.05F * s * k, -0.03F * (1 - b) * k, 0); r.lean(5 * k - 9 * off * (1 - drop), 16 * s * k, 9 * s * k);
                    for (String a : new String[]{"R", "L"}) {
                        float o = a.equals("R") ? s : -s, up = off * (1 - drop);
                        r.aim("arm" + a, 0.7F, 0.45F + 0.45F * o, 0.45F, k); r.aim("fore" + a, 0.1F, 1, 0.45F, k);
                        r.aim("arm" + a, 0.55F, -0.2F, 0.6F, up); r.aim("fore" + a, 0.35F, 1, 0.2F, up);
                        r.aim("arm" + a, 0.25F, -1, 0.1F, drop); r.aim("fore" + a, 0.1F, -1, 0.35F, drop);
                    }
                    r.turn("head", 10 * b * k + 14 * ease(at, 27, 31) * (1 - drop), 70 * ease(at, 36, 43), -10 * s * k);
                }),
                // at last: his elbow on the bar, his hand round it. (28) He does not even look; a nod
                "atbar", once(78, (r, t) -> {
                    float s = sin(t, 80, 0), n = hill(t - 44, 12, 0) * (t > 44 && t < 56 ? 1 : 0), j = t > 28 ? (float) Math.exp(-(t - 28) * 0.3F) * Mth.sin((t - 28) * 1.5F) : 0;
                    offduty(r);
                    r.lean(12 + 2 * s - 2 * j, -8, 0);
                    r.aim("armL", 0.2F, -0.42F, 0.9F, 1); r.aim("foreL", -0.05F, 0.05F, 1, 1);
                    r.aim("armR", 0.35F, -0.7F, 0.55F, 1); r.aim("foreR", -0.3F, -0.1F, 0.9F, 1);
                    r.turn("head", 2 + 15 * n, 30 * ease(t, 34, 42) * (1 - ease(t, 60, 68)), 5 * s);
                }));
        put(to, "twilightforest:kobold",
                // up on its toes for somebody's drink; and it thinks better of it
                "sneakdrink", once(50, (r, t) -> { float g = ease(t, 0, 16), off = snap(t, 20, 25), k = g * (1 - off), j = off * sin(t, 4, 0); r.lean(12 * k - 13 * off, 0, 0); r.sway(0.01F * j, 0.03F * k - 0.05F * off, 0); r.go(0, 0, -0.2F * off); r.aim("armR", 0.1F, 0.25F, 1, k); r.aim("armR", 0.8F, 0.9F, 0.1F, off); r.aim("armL", 0.8F, 0.9F, 0.1F, off); r.turn("head", -6 * k, 0, 0); r.turn("jaw", 26 * off, 0, 0); }),
                // over a counter: drags off it what is much too big for it, and down with it; up; looks for his face, further up, on one side: no; one finger, it has the very thing; down; up with it
                "coats", once(182, (r, t) -> {
                    float n = t - 92, take = ease(t, 14, 21) * (1 - ease(t, 33, 38)), duck = ease(t, 30, 37) * (1 - ease(t, 43, 50)) + ease(t, 118, 124) * (1 - ease(n, 42, 49)), give = snap(n, 46, 54);
                    float look = ease(t, 48, 54) * (1 - ease(t, 115, 119)), side = ease(t, 57, 62) - 2 * ease(t, 66, 71) + ease(t, 100, 104), idea = snap(t, 108, 113) * (1 - ease(t, 117, 121)), pull = take * ease(t, 24, 33);
                    r.go(0, -0.55F * duck + 0.09F * idea * (t < 114 ? hill(t - 108, 6, 0) : 0), 0);
                    r.lean(9 * take - 16 * pull + 5 * give - 5 * look, 0, 8 * side);
                    float a = Math.max(take, give);
                    r.aim("armR", 0.05F, 0.2F, 1, a); r.aim("armL", 0.05F, 0.2F, 1, a);
                    r.aim("armR", 0.15F, 1, 0.15F, idea);
                    r.turn("head", -6 * a - 22 * look, 0, 20 * side + 7 * give * sin(t, 40, 0)); r.turn("jaw", 14 * give + 20 * idea + 8 * Math.abs(side), 0, 0);
                }),
                // a slice as big as it is
                "plate", once(40, (r, t) -> { float g = snap(t, 6, 14), h = g * hill(t, 8, 0); r.go(0, 0.06F * h, 0); r.lean(-6 * g, 0, 4 * g * sin(t, 16, 0)); r.aim("armR", 0.05F, 0.3F, 1, g); r.aim("armL", 0.05F, 0.3F, 1, g); r.turn("head", -14 * g, 0, 0); r.turn("jaw", 24 * g, 0, 0); }),
                "conga", new Clip(null, null, List.of(), 52, true, 0, conga(0.15F)));

        // ---- the cake: up over his head with it, slow, all the way; and down; and then the manners of a waiter
        put(to, "roaring:roaring_knight",
                // its own mod's: the sword drawn back low, and held there, humming; and the stroke
                "coil", new MobActs.Clip("animation.roaring_knight.slash_prepare", null, List.of(), 62, false, 0).with((r, t) -> r.go(0, 0.004F * ease(t, 20, 60) * sin(t, 3, 0), 0)),
                "cut", new MobActs.Clip("animation.roaring_knight.slash", null, List.of(), 20, false, 0),
                "serve", once(70, (r, t) -> {
                    float g = ease(t, 4, 26), n = hill(t - 34, 14, 0) * (t > 34 && t < 48 ? 1 : 0);
                    r.sway(0, -0.06F * g, 0.03F * g); r.lean(34 * g + 6 * n, -8 * g, 0);
                    r.reach("L", 0.16F, 0.42F, 0.50F, 0.8F, -0.4F, -0.2F, g, null);
                    r.aim("armR", 0.45F, -0.7F, -0.55F, g); r.aim("foreR", -0.5F, -0.4F, -0.5F, g); r.aimBy("Weapom2", "Weapom2", 0.6F, 0.35F, -1, g); r.aimBy("Weapom", "Weapom", 1, 0.3F, -0.6F, g);
                    r.turn("head", -12 * g + 12 * n, -10 * g, 7 * g);
                }));

        // ---- an arm short of two
        put(to, "mutantmonsters:mutant_skeleton",
                "arm", once(2, (r, t) -> { r.rest(); r.aim("armR", 1, 0, 0, 1); r.aim("foreR", 1, 0.25F, 0.25F, 1); r.only("armR", "foreR"); r.drop("crossbow"); }),
                // something is missing. It looks; it looks at who has just gone by; it looks again
                "missing", once(60, (r, t) -> {
                    float a = ease(t, 6, 13) * (1 - ease(t, 26, 31)), b = ease(t, 27, 32) * (1 - ease(t, 42, 46)), jaw = snap(t, 40, 47);
                    r.lean(9 * a - 8 * jaw, -14 * a + 20 * b, 6 * a);
                    r.aim("armL", 0.3F + 0.4F * jaw, -0.9F + 1.0F * jaw, 0.35F, 0.9F);
                    r.turn("head", 20 * a - 8 * jaw, -52 * a + 56 * b, 0); r.turn("jaw", 6 + 28 * jaw, 0, 0);
                    r.hide("armR"); r.shift("armR", 0, -20, 0);
                }),
                "chase", new Clip(null, null, List.of(), 20, true, MobActs.STROLL, (r, t) -> {
                    float a = sin(t, 10, 0), j = sin(t, 5, 0);
                    r.lift(null);
                    r.lean(24, 7 * a, 4 * a);
                    r.turn("legR", -48 * a - 12, 0, 0); r.turn("legL", 48 * a - 12, 0, 0); r.turn("shinR", 52 * Math.max(0, sin(t, 10, 0.25F)), 0, 0); r.turn("shinL", 52 * Math.max(0, -sin(t, 10, 0.25F)), 0, 0);
                    r.aim("armL", 0.2F, -0.25F + 0.08F * j, 1, 1); r.aim("foreL", 0.05F, -0.05F, 1, 1);
                    r.go(0, 0.03F * Math.abs(sin(t, 10, 0.25F)), 0);
                    r.turn("head", -26, 0, 5 * a); r.turn("jaw", 24 + 6 * j, 0, 0);
                    // (the crossbow on it is drawn by itself, wherever the arm is: a long way down)
                    r.hide("armR"); r.shift("armR", 0, -20, 0);
                }));
        // very pleased with itself: head high, its tail going
        put(to, "twilightforest:winter_wolf",
                "trot", new Clip(null, null, List.of(), 20, true, MobActs.STROLL, (r, t) -> { float a = sin(t, 10, 0); r.go(0, 0.05F * Math.abs(a), 0); r.turn("head", -16 + 4 * a, 0, 5 * sin(t, 20, 0)); wag(r, t, 1); }),
                "wag", loop(40, (r, t) -> { float b = hill(t, 10, 0); r.lean(0, 4 * sin(t, 5, 0), 0); r.go(0, 0.03F * b, 0); r.turn("head", -14, 0, 14 * swap(t, 40, 0)); wag(r, t, 1.4F); }));

        // ---- the conga line, by size
        put(to, "enemyexpansion:goblin", "conga", new Clip(null, null, List.of(), 52, true, 0, conga(0.35F)));
        put(to, "twilightforest:minotaur", "conga", new Clip(null, null, List.of(), 52, true, 0, conga(-0.05F)));
        put(to, "block_factorys_bosses:yeti", 
                // up off his knuckles for it: heavy steps that stay where they land (he goes 0.072 a tick), a kick to that side with each, the fist of ice on the shoulder ahead, the other in the air on the beat
                "conga", new Clip("animation.idle", null, List.of(), 156, false, 0, (r, t) -> {
                    float s = sin(t, 26, 0), b = hill(t, 13, 0);
                    // (the hip goes forward with its leg: a longer step on short legs)
                    r.lean(-17 + 5 * b, -11 * Mth.cos(t / 26 * Mth.TWO_PI), 8 * s);
                    for (int i = 0; i < 2; i++) {
                        float p = Mth.positiveModulo(t / 26 + 0.5F * i, 1), kick = p < 0.5F ? (float) Math.pow(Mth.sin(p * Mth.TWO_PI), 2) : 0;
                        float deg = p < 0.5F ? Mth.lerp(ease(p, 0, 0.5F), -STRIDE, STRIDE) + 46 * kick : (float) Math.asin(Mth.lerp(2 * p - 1, 1, -1) * Mth.sin(STRIDE * Mth.DEG_TO_RAD)) * Mth.RAD_TO_DEG;
                        float a = deg * Mth.DEG_TO_RAD;
                        r.leg(i == 0 ? "CTR_leg_right" : "CTR_leg_left", (i == 0 ? -1 : 1) * (0.05F + 0.35F * kick), -Mth.cos(a), Mth.sin(a));
                    }
                    r.stand("CTR_leg_right", "CTR_leg_left");
                    r.reach("L", 0.13F, 0.6F + 0.015F * b, 0.6F, 0.9F, 0.2F, -0.4F, 1, null);
                    r.reach("R", -0.36F, 0.92F + 0.3F * b, 0.16F + 0.06F * b, 1, -0.4F, -0.2F, 1, null);
                    r.turn("head", -10 + 12 * b, -6 * s, -12 * s);
                }),
                // on his knuckles, as his own mod has him: looks up at it, worried
                "watch", new Clip("animation.idle", null, List.of(), 139, true, 0, (r, t) -> r.turn("head", -14 + 3 * sin(t, 46, 0), 0, 9 * swap(t, 64, 0.1F))),
                // his own overhead blow with the fist of ice (up at 20, down at 25): into its side, and it stays there, not through it to the floor
                "smack", new Clip("animation.hand_punch_1", null, List.of(), 40, false, 0, (r, t) -> {
                    float k = ease(t, 23.5F, 25) * (1 - ease(t, 32, 38)), rub = ease(t, 26, 28) * sin(t, 3, 0) * (1 - ease(t, 28, 32));
                    r.reach("L", 0.05F, 0.86F + 0.012F * rub, 0.74F, 0.5F, 1, -0.2F, k, null);
                    r.turn("head", -20 * k, 0, 0);
                }),
                // and cannot help it: turned to us, thrown back, shaking with it, the fist of ice pointing at it and then down to hold him up, the other beating the floor
                "laugh", new Clip("animation.idle", null, List.of(), 60, false, 0, (r, t) -> {
                    float g = ease(t, 0, 7), ha = hill(t, 6, 0), p = t < 9 ? 0 : (t - 9) % 14 / 14, up = p < 0.6F ? ease(p, 0, 0.5F) : 1 - ease(p, 0.6F, 0.78F), at = ease(t, 5, 11) * (1 - ease(t, 27, 32));
                    r.sway(0, 0.022F * g * ha, -0.03F * g);
                    r.lean(g * (-24 + 7 * ha + 9 * (1 - up)), g * 6 * sin(t, 28, 0), g * 5 * sin(t, 28, 0.2F));
                    r.reach("L", 0.5F + 0.14F * at, 0.075F + (0.6F + 0.04F * ha) * at, 0.3F + 0.06F * at, 0.8F, 0.4F, -0.5F, g, null);
                    r.reach("R", -0.42F, 0.075F + 0.5F * up, 0.36F + 0.1F * up, 0.8F, 0.4F, -0.5F, g, null);
                    r.turn("head", g * (-27 + 13 * ha), g * 7 * sin(t, 14, 0), g * 10 * sin(t, 28, 0));
                }));
        put(to, "legendary_monsters:cloud_golem", "conga", new Clip(null, null, List.of(), 52, true, 0, conga(-0.3F)));

        // ---- a knight who takes his head off with his coat, and what he is given for it
        put(to, "legendary_monsters:beheaded_knight",
                // his own broken sword, the only thing he has to hand in: laid across the counter, let go, and dragged off it and under. He waits. What is it looking at? A hand up to where
                // his face would be: nothing there, twice. And then it is his turn to take: up off the wood, to his chest
                "handover", once(156, (r, t) -> {
                    float lay = ease(t, 4, 15), off = ease(t, 19, 27), feel = ease(t, 80, 87) * (1 - ease(t, 98, 106)), pat = Math.abs(sin(t - 87, 10, 0)) * (t > 87 && t < 97 ? 1 : 0), n = t - 92;
                    float take = ease(n, 45, 52), out = 1 - ease(n, 53, 61), drag = ease(t, 27, 33), down = ease(t, 31, 38);
                    r.lean(9 * lay * (1 - off) + 9 * ease(n, 44, 51) * (1 - ease(n, 54, 62)) - 3 * feel, 0, 0);
                    float k = lay * (1 - off);
                    r.reach("R", Mth.lerp(lay, -1.2F, -1.05F) / 4.759F, Mth.lerp(lay, 1.4F, 1.72F) / 4.759F, Mth.lerp(lay, 1.0F, 2.0F) / 4.759F, 1, -0.2F, -0.3F, k, "fist");
                    r.reach("R", -0.12F / 4.759F, (3.95F - 0.22F * pat) / 4.759F, 0.95F / 4.759F, 1, 0.1F, 0, feel, "fist");
                    if (t < 38) {
                        // (flat, its point along the counter to his left)
                        r.aimBy("broken_sword", "cube_r10", -1, 0, 0.02F, lay); r.turn("broken_sword", 90 * lay, 0, 0);
                        r.bring("broken_sword", -1.05F / 4.759F, (1.63F - 1.9F * down) / 4.759F, (2.05F + 0.75F * drag) / 4.759F, ease(t, 13, 16));
                    } else r.hide("broken_sword");
                    if (n > 40) grip(r, Mth.lerp(out, 2.55F, 2.2F), Mth.lerp(out, 1.45F, 2.05F), 0, take);
                }),
                // up in front of him, over, down on his neck (Room: the wrong way round); a flick of both hands, and it is the right way round
                "puton", once(42, (r, t) -> {
                    float up = ease(t, 0, 8), over = ease(t, 6, 11), down = ease(t, 10, 14), y = Mth.lerp(down, Mth.lerp(up, 2.55F, 4.5F), 3.87F), z = Mth.lerp(over, 1.45F, 0.79F);
                    r.hide("broken_sword");
                    r.sway(0, -0.014F * hill(t - 13, 8, 0) * (t > 13 && t < 21 ? 1 : 0), 0);
                    grip(r, y, z, -25 * ease(t, 17, 20) + 80 * ease(t, 21, 25), 1 - ease(t, 28, 37));
                }),
                // this side; that side; fists on his hips: oh, yes
                "mirror", once(80, (r, t) -> {
                    float a = ease(t, 4, 12) - 2 * ease(t, 22, 31) + ease(t, 40, 46), yes = ease(t, 44, 53);
                    r.hide("broken_sword");
                    r.lean(2 * Math.abs(a) - 5 * yes, 24 * a, 0);
                    r.reach("R", -0.125F, 0.435F, 0.10F, 1, -0.1F, -0.35F, yes, "fist"); r.reach("L", 0.125F, 0.435F, 0.10F, 1, -0.1F, -0.35F, yes, "fist7");
                }));

        // ---- the robot: four of them, who do not know that is what it is
        put(to, "cataclysm:netherite_monstrosity",
                "robot", loop(104, (r, t) -> { float y = jerk(t, -16, 0, 16, 16, 0, -16, 0, 0), a = jerk(t, 0, 1, 1, 0, 0, 0, 1, 0), b = jerk(t, 0, 0, 1, 1, 0, 1, 1, 0); r.lean(jerk(t, 0, 6, 0, 0, 6, 0, 0, 6), y, 0); r.turn("armR", -58 * a, 0, 0); r.turn("armL", -58 * b, 0, 0); r.turn("foreR", -24 * a, 0, 0); r.turn("foreL", -24 * b, 0, 0); r.turn("head", 0, jerk(t, 0, 24, 24, -24, -24, 0, 24, -24), 0); r.turn("jaw", 14 * jerk(t, 0, 1, 0, 1, 0, 1, 0, 1), 0, 0); }),
                "puzzled", once(52, (r, t) -> { float w = whom(t, 1); r.lean(0, 8 * w, 0); r.turn("head", 0, 38 * w, 9 * Math.abs(w)); }));
        put(to, "eeeabsmobs:relic_annihilator",
                "robot", loop(104, (r, t) -> { float a = jerk(t, 1, 1, -1, -1, 1, -1, 1, -1), b = jerk(t, -1, 1, 1, -1, -1, 1, -1, 1); r.lean(0, jerk(t, 0, 24, 24, 0, -24, -24, 0, 0), 0); r.aim("armR", 1, -0.08F, 0.1F, 1); r.aim("armL", 1, -0.08F, 0.1F, 1); r.aim("foreR", 0.12F, a, 0.2F, 1); r.aim("foreL", 0.12F, b, 0.2F, 1); r.turn("head", 0, jerk(t, 0, -30, 30, 30, 0, 30, -30, 0), 0); }),
                "puzzled", once(52, (r, t) -> { float w = whom(t, -1), d = ease(t, 0, 5); r.lean(0, 8 * w, 0); r.aim("armR", 0.6F, -0.8F, 0.3F, d); r.aim("armL", 0.6F, -0.8F, 0.3F, d); r.aim("foreR", 0.5F, -0.4F, 0.8F, d); r.aim("foreL", 0.5F, -0.4F, 0.8F, d); r.turn("head", 0, 38 * w, 8 * Math.abs(w)); }));
        // (2026-12-23, the user: "have the Realm Warden as a robot doing the dance") the one of them who is good at it: elbows out, a forearm up and the other down, a fist at a time, bowing from the waist between
        put(to, "eeeabsmobs:realm_warden",
                "robot", loop(104, (r, t) -> { float a = jerk(t, 1, -1, -1, 1, 1, -1, 1, -1), b = jerk(t, -1, -1, 1, 1, -1, 1, 1, -1); r.lean(jerk(t, 0, 0, 14, 0, 0, 0, 14, 0), jerk(t, -20, 0, 0, 20, 20, 0, 0, -20), 0); r.aim("armR", 1, -0.12F, 0.12F, 1); r.aim("armL", 1, -0.12F, 0.12F, 1); r.aim("foreR", 0.15F, a, 0.3F, 1); r.aim("foreL", 0.15F, b, 0.3F, 1); r.turn("head", 0, jerk(t, 32, 0, 0, -32, 0, 32, 0, -32), 0); }),
                "puzzled", once(52, (r, t) -> { float w = whom(t, 1), d = ease(t, 0, 5); r.lean(0, 8 * w, 0); r.aim("armR", 0.55F, -0.8F, 0.25F, d); r.aim("armL", 0.55F, -0.8F, 0.25F, d); r.aim("foreR", 0.4F, -0.3F, 0.85F, d); r.aim("foreL", 0.4F, -0.3F, 0.85F, d); r.turn("head", 0, 36 * w, 9 * Math.abs(w)); }));
        put(to, "cataclysm:the_harbinger",
                "robot", loop(104, (r, t) -> { r.go(0, 0.03F * jerk(t, 0, 1, 0, 1, 0, 1, 0, 1), 0); r.tilt(0, jerk(t, 0, 28, 28, 0, -28, -28, 0, 0), jerk(t, 0, 0, 8, 8, 0, 0, -8, 0)); r.turn("head", jerk(t, 0, 12, 0, 0, 12, 0, -8, 0), jerk(t, 0, -34, 34, 0, 34, -34, 0, 0), 0); r.turn("armR", jerk(t, 0, -40, 0, 40, 0, -40, 40, 0), 0, 0); r.turn("armL", jerk(t, 0, 40, 0, -40, -40, 0, 40, 0), 0, 0); r.turn("jaw", 13 * jerk(t, 0, 1, 1, 0, 1, 0, 1, 0), 0, 0); }),
                "puzzled", once(52, (r, t) -> { float w = whom(t, 1); r.go(0, 0.01F * sin(t, 40, 0), 0); r.tilt(0, 9 * w, 0); r.turn("head", 0, 40 * w, 10 * w); }));

        // ---- bowling: the Bowlder, his head, and who knocks it off him
        put(to, "skarrier_mobs:bowlder",
                "head", once(2, (r, t) -> { r.rest(); r.only("head", null); }),
                // wherever it has gone, he goes on standing there; feels for it; and sits down
                "headless", once(70, (r, t) -> { float w = (float) Math.exp(-t * 0.12F) * sin(t, 9, 0), f = ease(t, 16, 26), p = f * hill(t, 12, 0); r.tilt(6 * w, 0, 9 * w); r.aim("rod_Big_1", 0.35F, 0.9F, 0.1F + 0.3F * p, f); r.aim("rod_Big_2", 0.35F, 0.9F, 0.1F + 0.3F * p, f); r.hide("head"); }));
        put(to, "enemyexpansion:troll",
                "whack", once(44, (r, t) -> {
                    // round behind him with both fists, his whole back in it; through; and he looks after it
                    float w = ease(t, 0, 13) * (1 - ease(t, 15, 19)), s = snap(t, 15, 20) * (1 - ease(t, 34, 44)), l = ease(t, 26, 33);
                    r.sway(0, -0.05F * w, 0.03F * s); r.lean(4 * w + 9 * s, -52 * w + 46 * s, -8 * w);
                    r.aim("armR", 1 - 1.3F * s, 0.1F + 0.15F * w, 0.25F + 0.75F * s, Math.max(w, s)); r.aim("armL", -0.5F + 1.2F * s, 0.1F + 0.15F * w, 0.7F, Math.max(w, s));
                    r.turn("head", -4, 34 * w - 30 * s + 6 * l, 0); r.turn("jaw", 18 * s, 0, 0);
                }));

        // ---- a straw each: wide open for it, it goes in, shut on it; and they drink
        for (String id : new String[]{"alexscaves:tremorzilla", "benstitans:dagonzillaevolved"}) {
            boolean son = id.startsWith("alex");
            put(to, id, "sip", once(100, (r, t) -> {
                float open = ease(t, 2, 14) * (1 - ease(t, 24, 30)), at = ease(t, 12, 25), g = hill(t - 32, 17, 0) * ease(t, 32, 33), s = sin(t, 50, 0);
                r.lean((son ? 4 : 2) * at + 0.8F * g, 0, 0.6F * s);
                r.turn("neck", (son ? 17 : 11) * at - 5 * open + 1.6F * g, 1.2F * s, 0);
                r.turn("head", (son ? 2 : 4) * at - 15 * open - 4 * g, 0, 1.2F * s);
                // (its lips close round the straw, not to: a straw's width is left)
                r.turn("jaw", 40 * open + (son ? 9 : 8) * at * (1 - open) - 3 * g, 0, 0);
                r.shift("neckSpikes", 0, 0.006F * g, -0.008F * g);
                tail(r, t, 14, 50);
            }));
        }

        // ---- the Skyvern: its head; and the pieces of it that follow (client/Skyvern dresses them by these names, finale/Sky puts them there)
        for (String part : new String[]{"body", "arms", "arms2", "tail"}) put(to, Skyvern.SEGMENT, part, new Clip(null, null, List.of(), 40, true, 0));
    }

    private static void wag(MobRig r, float t, float k) { r.turn("tail", -30 * k, 42 * k * sin(t, 5, 0), 0); }

    /** Maledictus with the evening off: his weapons left at the door, his wings folded: only their near halves show, up behind him. */
    private static void offduty(MobRig r) {
        r.hide("halberd", "left_mace", "right_mace", "bow", "right_wing2", "left_wing2");
        for (String w : new String[]{"right_wing", "left_wing"}) r.aimBy(w, w + "2", 0.30F, 0.45F, -0.85F, 1);
    }

    /** Both his weapons out of everybody's way, and off the floor. */
    private static void weapons(MobRig r, float k) { r.aimBy("halberd", "halberd2", 0.75F, 0.45F, -0.55F, k); r.aimBy("left_mace", "cube_r19", 0.85F, 0.35F, -0.45F, k); }
}
