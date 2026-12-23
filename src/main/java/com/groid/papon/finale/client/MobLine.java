package com.groid.papon.finale.client;

import com.groid.papon.finale.client.MobActs.Clip;
import com.groid.papon.finale.client.MobActs.Pose;

import java.util.Map;

import static com.groid.papon.finale.client.MobMoves.*;

/** What the line outside does (Act III, finale/Rope): the two on the door, who they let in, and everybody who has been waiting longer than he has. */
final class MobLine {
    private MobLine() {}

    /** Arms folded, feet apart: nobody comes in. {@code to}: the head round to its right (+), how far; {@code down}: its chin. */
    private static Pose guard(float to, float down) {
        return (r, t) -> {
            float b = sin(t, 40, 0), k = to == 0 && down == 0 ? 0 : snap(t, 0, 7);
            r.sway(0.006F * sin(t, 80, 0), 0, 0);
            r.lean(-4 + 1.4F * b, 0.35F * to * k * -1, 0);
            crossed(r, 1);
            r.turn("head", 2 + b + down * k, -to * k, 0);
        };
    }

    /** One great flat hand up in front of somebody's face (in by 6): not you. */
    private static Pose palm() {
        return (r, t) -> {
            float k = snap(t, 0, 7), b = sin(t, 40, 0);
            r.lean(3 * k + b, 10 * k, 0);
            r.aim("armR", 0.16F, -0.22F, 1, k); r.aim("foreR", 0.02F, 0.12F, 1, k);
            r.hand("L", "legL", 0.12F, 0.10F, 0.02F, 1, 0.1F, -0.5F, k);
            r.turn("head", 10 * k, -4 * k, 3 * k);
        };
    }

    /** Come in, come in: one arm swept round to the door behind it, over and over. (32) */
    private static Pose usher() {
        return (r, t) -> {
            float u = hill(t, 16, 0), s = sin(t, 32, 0);
            r.lean(4 - 4 * u, 22 - 34 * u, 3 * s);
            r.aim("armL", 0.75F, 0.05F + 0.25F * u, 0.8F - 1.1F * u, 1); r.aim("foreL", 0.75F - 0.9F * u, 0.45F + 0.2F * u, 0.7F - 0.9F * u, 1);
            r.aim("armR", 0.4F, -1, 0.1F, 0.8F);
            r.turn("head", 6 - 8 * u, 12 - 20 * u, 4 * s);
        };
    }

    /** Both hands and a shoulder on something far too big, heel by heel: a heave every 13 ticks. (26) */
    private static Pose heave(float s) {
        return (r, t) -> {
            float u = (float) Math.pow(hill(t, 13, 0), 1.6), q = u * sin(t, 3, 0);
            r.sway(0.008F * q, -0.05F - 0.02F * u, 0.02F + 0.10F * u);
            r.lean(22 + 14 * u, 6 * s + 2 * q, 0);
            for (String a : new String[]{"R", "L"}) { r.aim("arm" + a, 0.18F, 0.35F - 0.1F * u, 1, 1); r.aim("fore" + a, 0.02F, 0.45F - 0.25F * u, 1, 1); }
            r.turn("head", 16 - 34 * u, 18 * s, 6 * q);
        };
    }

    /** That is that: the hands dusted off, one down the other. (16) */
    private static Pose dust() {
        return (r, t) -> {
            float a = sin(t, 8, 0);
            r.lean(6, 3 * a, 0);
            r.aim("armR", -0.10F, -0.45F, 0.9F, 1); r.aim("armL", -0.10F, -0.45F, 0.9F, 1);
            r.aim("foreR", -0.55F, 0.35F + 0.28F * a, 0.8F, 1); r.aim("foreL", -0.55F, 0.35F - 0.28F * a, 0.8F, 1);
            r.turn("head", 12, 4 * a, 0);
        };
    }

    /** All the way out to its right, one finger, its face not moving at all: back there. */
    private static Pose point(float late) {
        return (r, at) -> {
            float t = at - late, w = ease(t, 0, 5) * (1 - ease(t, 5, 9)), k = snap(t, 5, 13), jab = k * hill(t - 24, 7, 0) * (t > 24 && t < 38 ? 1 : 0);
            r.lean(2 * k, 10 * w - 14 * k, -3 * k);
            r.aim("armR", 1, 0.10F + 0.10F * jab, 0.25F, Math.max(0.5F * w, k)); r.aim("foreR", 1, 0.14F + 0.14F * jab, 0.12F, Math.max(0.5F * w, k));
            r.aim("armL", 0.35F, -1, 0.05F, 0.8F);
            r.turn("head", 4 * k, 0, 4 * k);
        };
    }

    /** Somebody by the scruff at the end of its arm, walked (or stood: {@code k} 0). (20) */
    private static Pose carry(float k) {
        return (r, t) -> {
            float u = Math.abs(sin(t, 20, 0.25F));
            walk(k).at(r, t);
            r.aim("armR", -0.10F, 0.18F + 0.05F * u * k, 1, 1); r.aim("foreR", -0.22F, 0.42F + 0.05F * u * k, 1, 1);
            r.turn("head", 3, 0, 2 * sin(t, 20, 0) * k);
        };
    }

    /** A piece of paper over its eyes: hands out in front, feeling for the wall. (40) */
    private static Pose blind() {
        return (r, t) -> {
            float a = sin(t, 40, 0), b = sin(t, 20, 0.2F);
            r.lean(-5 + 2 * b, 12 * a, 3 * a);
            r.aim("armR", 0.35F + 0.35F * a, 0.12F + 0.2F * b, 1, 1); r.aim("foreR", 0.1F + 0.4F * a, 0.35F - 0.2F * b, 1, 1);
            r.aim("armL", 0.35F - 0.35F * a, 0.12F - 0.2F * b, 1, 1); r.aim("foreL", 0.1F - 0.4F * a, 0.35F + 0.2F * b, 1, 1);
            r.turn("head", -10 + 4 * b, 20 * a, 6 * a);
        };
    }

    /** Its head and shoulders in and the rest of it out: the back end from side to side, one back foot after the other off the floor. (16) */
    private static Pose jammed() {
        return (r, t) -> {
            float a = sin(t, 16, 0), b = hill(t, 8, 0);
            r.lean(4 * b, 5 * a, 7 * a);
            r.turn("leftBackLeg", 34 * Math.max(0, a), 0, -10 * Math.max(0, a)); r.turn("rightBackLeg", 34 * Math.max(0, -a), 0, 10 * Math.max(0, -a));
            r.turn("legR", -8 * a, 0, 0); r.turn("legL", 8 * a, 0, 0);
            r.turn("head", 8 * b, 12 * a, 6 * a);
            tail(r, t, 26, 8);
        };
    }

    /** Who does he think he is: a hand flung out at him, the chin after it, and the arms folded. (once, 40) */
    private static Pose huff() {
        return (r, t) -> {
            float k = snap(t, 0, 7), f = ease(t, 18, 28), j = k * (1 - f) * hill(t, 6, 0);
            r.lean(5 * k * (1 - f) - 5 * f, -8 * k * (1 - f), 0);
            r.aim("armR", 0.3F, 0.15F + 0.3F * j, 1, k * (1 - f)); r.aim("foreR", 0.1F, 0.35F + 0.5F * j, 1, k * (1 - f));
            crossed(r, f);
            r.turn("head", -6 * k, 18 * f, 6 * k);
            r.turn("jaw", 18 * k * (1 - f), 0, 0);
        };
    }

    /** It is about to: all of it shaking, more and more. (40) */
    private static Pose fuse() {
        return (r, t) -> {
            float a = ease(t, 0, 30), j = a * sin(t, 3, 0), q = a * sin(t, 4, 0.3F);
            r.sway(0.02F * j, 0, 0.012F * q);
            r.lean(0, 5 * j, 4 * q);
            r.turn("head", -10 * a, 8 * j, 6 * q);
        };
    }

    /** Both fists shaken over its head at him, one and then the other, its whole body behind each. (20) */
    private static Pose rage() {
        return (r, t) -> {
            float a = hill(t, 10, 0), b = hill(t, 10, 0.5F), s = sin(t, 20, 0);
            r.lean(6 + 10 * a, 7 * s, 4 * s);
            r.aim("armR", 0.42F, 0.45F + 0.55F * a, 0.75F, 1); r.aim("foreR", 0.12F, 1, 0.45F - 0.5F * a, 1);
            r.aim("armL", 0.42F, 0.45F + 0.55F * b, 0.75F, 1); r.aim("foreL", 0.12F, 1, 0.45F - 0.5F * b, 1);
            r.turn("head", -10 + 12 * a, 9 * sin(t, 10, 0.2F), 5 * s);
            r.turn("jaw", 16 + 14 * a, 0, 0);
        };
    }

    /** On all fours: its head thrown at him, and back. (20) */
    private static Pose bark() {
        return (r, t) -> {
            float a = (float) Math.pow(hill(t, 10, 0), 1.5), s = sin(t, 20, 0);
            r.sway(0, 0, 0.03F * a);
            r.lean(-5 + 12 * a, 5 * s, 0);
            r.turn("neck", 12 * a, 0, 0);
            r.turn("head", -16 + 26 * a, 8 * s, 7 * s);
            r.turn("jaw", 6 + 24 * a, 0, 0);
            tail(r, t, 24, 10);
        };
    }

    /** Both arms straight up, waved from side to side: at last, some justice. (24) */
    private static Pose cheer() {
        return (r, t) -> {
            float s = sin(t, 24, 0), u = hill(t, 12, 0);
            r.lean(-7 - 3 * u, 5 * s, 7 * s);
            r.aim("armR", 0.38F + 0.22F * s, 1, 0.15F, 1); r.aim("foreR", 0.12F + 0.3F * s, 1, 0.1F, 1);
            r.aim("armL", 0.38F - 0.22F * s, 1, 0.15F, 1); r.aim("foreL", 0.12F - 0.3F * s, 1, 0.1F, 1);
            r.turn("head", -15 + 5 * u, 8 * s, 9 * s);
            r.turn("jaw", 18 + 10 * u, 0, 0);
        };
    }

    static void acts(Map<String, Map<String, Clip>> to) {
        put(to, "mutantmonsters:mutant_zombie", "guard", loop(80, guard(0, 0)), "lookright", once(40, guard(62, 4)), "lookleft", once(40, guard(-62, 4)), "lookdown", once(40, guard(0, 26)),
                "palm", once(40, palm()), "usher", loop(32, usher()), "heave", loop(26, heave(1)), "heave2", loop(26, heave(-1)), "dust", loop(16, dust()), "point", once(50, point(0)), "point2", once(50, point(5)),
                "carry", loop(20, carry(1)), "hold", loop(20, carry(0)), "blind", loop(40, blind()));
        put(to, "mutantmore:mutant_hoglin", "jammed", loop(16, jammed()));
        put(to, "fromtheshadows:froglin", "laugh", loop(40, MobGags.laugh()), "huff", once(40, huff()));
        put(to, "minecraft:witch", "laugh", loop(40, MobGags.laugh()), "huff", once(40, huff()));
        put(to, "minecraft:enderman", "laugh", loop(40, MobGags.laugh()), "huff", once(40, huff()));
        put(to, "fromtheshadows:nehemoth", "laugh", loop(40, MobGags.laugh()), "huff", once(40, huff()));
        put(to, "opposing_force:volt", "laugh", loop(40, MobGags.laugh()));
        put(to, "minecraft:creeper", "fuse", loop(40, fuse()));
        for (String id : new String[]{"fromtheshadows:froglin", "minecraft:witch", "minecraft:enderman", "fromtheshadows:nehemoth", "opposing_force:volt", "twilightforest:kobold"}) put(to, id, "rage", loop(20, rage()), "cheer", loop(24, cheer()));
        for (String id : new String[]{"mutantmore:mutant_hoglin", "mutantmonsters:spider_pig", "alexsmobs:raccoon", "alexsmobs:emu", "twilightforest:swarm_spider"}) put(to, id, "rage", loop(20, bark()));
    }
}
