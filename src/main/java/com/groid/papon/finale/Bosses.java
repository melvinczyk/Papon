package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Turn;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * The bosses with a close-up and lines of their own, on their mods' own rigs (tools/gen_puppets.py), every joint by the clock: Helvar at his table, over the arm wrestle and at the
 * bar's end; the Demon Lord up to the waist in a chest. Where they stand is {@link Room}'s; Ignis is {@link Show}'s.
 */
public final class Bosses {
    private Bosses() {}

    /** Helvar stands four and a half blocks (six at home): over everybody else in the room. */
    static final float HELVAR_K = 0.57F, LORD_K = 0.97F, DWELLER_K = 1.12F;

    private static double w(float t, float a, float b, float c, float d) { return OfrendaBlocking.Cam01.window(t, a, b, c, d); }

    private static double r(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    /** Whether the scene draws this one itself (client/LineCast and the animatic leave the mob out). */
    public static boolean rig(String name) { return name.equals("ignis") || name.equals("helvar") || name.equals("demonlord") || name.equals("dweller") || Rigs.ACTING.contains(name); }

    static void draw(float t, List<Drawn> out) {
        one("helvar", "helvar", HELVAR_K, t, out);
        one("demonlord", "demon_lord", LORD_K, t, out);
        one("dweller", "cave_dweller", DWELLER_K, t, out);
        Rigs.draw(t, out);
    }

    private static void one(String who, String rig, float k, float t, List<Drawn> out) {
        Rope.Act a = Rope.who(who).act(t);
        if (!a.shown()) return;
        if (who.equals("helvar")) {
            Rigs.Posed me = Rigs.posed("helvar", t);
            List<Puppet.Placed> parts = me.body().place(me.root());
            if (a.anim().equals("photo")) Rigs.thumb(me, parts);
            out.add(new Drawn(who, me.at(), parts, Show.level(a.at().add(0, 1.4, 0), t), 0xFFFFFF, 1));
            return;
        }
        Matrix4f root = Puppet.root(a.yaw(), k);
        if (a.pitch() != 0 || a.roll() != 0) root = new Matrix4f().rotateY((float) Math.toRadians(-a.yaw())).rotateX((float) Math.toRadians(a.pitch())).rotateZ((float) Math.toRadians(a.roll())).scale(k / 16F).translate(0, 24, 0).rotateX((float) Math.PI);
        out.add(new Drawn(who, a.at(), posed(who, rig, root, t, null), Show.level(a.at().add(0, 1.4, 0), t), 0xFFFFFF, 1));
    }

    private static List<Puppet.Placed> posed(String who, String rig, Matrix4f root, float t, Map<String, Matrix4f> bones) {
        if (who.equals("dweller")) return Puppet.acted(rig, root, null, null, 0, b -> dweller(b, t), bones);
        return Puppet.pose(rig, root, b -> lord(b, t), bones);
    }

    /** A bone of one of them in the world: for whatever is in a hand. */
    static Vec3 bone(String who, String bone, float t, double x, double y, double z) {
        if (who.equals("helvar")) return Rigs.posed("helvar", t).world(bone, x, y, z);
        Rope.Act a = Rope.who(who).act(t);
        Map<String, Matrix4f> m = new HashMap<>();
        String rig = who.equals("demonlord") ? "demon_lord" : who.equals("dweller") ? "cave_dweller" : who;
        posed(who, rig, Puppet.root(a.yaw(), who.equals("dweller") ? DWELLER_K : LORD_K), t, m);
        Vector3f o = m.get(bone).transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return a.at().add(o.x, o.y, o.z);
    }

    /** What is in somebody's right hand: where. */
    static Vec3 hand(String who, float t) { return who.equals("orion") || who.equals("enforcer") ? Rigs.hand(who, t, true) : who.equals("dweller") ? bone(who, "righthand", t, 0, 3, 0) : bone(who, "right_hand", t, 0, 2, 0); }

    /** The cave dweller's eyes, for their light. */
    static Vec3[] eyes(float t) { return new Vec3[]{bone("dweller", "head", t, 3.4, -4.6, -1.5), bone("dweller", "head", t, 3.4, -4.6, 1.5)}; }

    /**
     * The thing out of the caves (docs/FINALE_ACT4.md): stooped in the dark, its head on one side, two eyes; everybody screams, and it is more frightened than they are; and then it holds up a small
     * light, so that the four can see what they are playing.
     */
    private static Turn dweller(String b, float t) {
        double breath = Math.sin(t * 0.07), stoop = t < BURST4 ? 1 - r(t, TORCH - 8, TORCH + 10) : 0, start = w(t, CAVE + 26, CAVE + 29, TORCH - 8, TORCH + 4), hold = r(t, TORCH - 10, TORCH + 4), shy = hold * (1 - 0.6 * r(t, TORCH + 24, TORCH + 40)), sway = Math.sin(t * 0.05);
        return switch (b) {
            case "upperbody" -> Turn.of(22 * stoop + 2 * breath - 16 * start, 3 * sway, 0);
            case "neck" -> Turn.of(14 * stoop - 10 * start, 0, 0);
            case "head" -> Turn.of(-24 * stoop + 14 * shy + 2 * breath, 10 * Math.sin(t * 0.09) * stoop * (1 - start) + 16 * shy, 20 * stoop * (1 - start) + 11 * shy);
            case "jaw" -> Turn.of(6 * start, 0, 0);
            case "rightupperarm" -> Turn.of(-14 * stoop - 40 * start - 104 * hold + 2 * sway, 0, 6 + 8 * start);
            case "rightlowerarm" -> Turn.of(-20 * stoop - 60 * start - 26 * hold, 0, 0);
            case "leftupperarm" -> Turn.of(-10 * stoop - 40 * start - 26 * shy, 0, -6 - 8 * start);
            case "leftlowerarm" -> Turn.of(-16 * stoop - 60 * start - 58 * shy, 0, 14 * shy);
            default -> null;
        };
    }

    /** Over the head of one of these, for a bubble (null: not one of them). */
    static Vec3 top(String who, float t) {
        if (who.equals("ignis")) return Show.ignisHead(t).add(0, 0.7, 0);
        if (Rigs.ACTING.contains(who)) return Rigs.top(who, t);
        return rig(who) ? bone(who, "head", t, 0, 0, 0).add(0, who.equals("helvar") ? 0.75 : 0.95, 0) : null;
    }

    /** Words in his jaw: {@code at} the line's start, {@code len} its length. */
    private static double talk(float t, int at, int len) {
        if (t < at || t >= at + len) return 0;
        double u = (t - at) / len;
        return Math.max(0, Math.sin((t - at) * 0.95) * 0.7 + Math.sin((t - at) * 0.53 + 1) * 0.5) * Math.min(1, Math.min(u * 12, (1 - u) * 8));
    }

    private static final java.util.Set<String> OFF_WORK = java.util.Set.of("sword", "dagger", "root_skeleton", "p", "p2", "p3", "particle", "particle2", "particle3", "particle4", "particle5", "sword2", "sword7", "sword9", "dagger2",
            "head_pieces", "camera", "IK_Sword", "bone9", "bone10", "bone12");

    /** On his feet, 0..1: sat until his table is broken; standing for the rest of the night. */
    static float stands(float t) { return t >= Room.cut(BOWL4) ? 1 : 0; }

    /**
     * Helvar (2026-12-22, the user: "you dont animate Helvar correctly and hes too small"): sat as his own mod sits him on his throne, or stood as he stands at the end of his entrance
     * ({@link Body}), and acted about his own upright: rx - swings an arm forward and up, + drops the head; ry + turns to his right; the right arm's rz + is out.
     * He is a king off duty: slow, heavy, hardly moving; one thing at a time.
     */
    static Turn helvar(String b, Rigs.Bout bout, float t) {
        if (OFF_WORK.contains(b)) return Puppet.HIDE;
        double breath = Math.sin(t * 0.055), idle = Math.sin(t * 0.021 + 2), up = stands(t);
        double talk = 0;
        for (Said l : SAID) if (l.who().equals("helvar")) talk += talk(t, l.at(), l.ticks());
        // Orion at his table: he sees who it is; looks down for the apology; his own drink pushed over with one finger; they drink
        double sees = w(t, SEAT + 22, SEAT + 40, TAG - 4, TAG), sorry = w(t, APOLOGY - 14, APOLOGY + 6, OWEME - 4, OWEME + 14), slide = w(t, SLIDE - 6, SLIDE + 8, SLIDE + 20, SLIDE + 34);
        // the ledger, until the lamp; the lamp on his table
        double write = w(t, LAMP - 20, LAMP - 10, LAMP_UP - 7, LAMP_UP + 3), scratch = write * Math.sin(t * 0.9), lamp = w(t, LAMP_UP - 5, LAMP_UP + 5, GREET1 - 20, GREET1);
        // his glass to mex
        double raise = w(t, NINE - 16, NINE - 2, ANN_ZERO, ANN_ZERO + 14);
        // the arm wrestle (his hands are Rigs'): a shoulder into it, his eyes on his ledger; one look up at who it is, and back; and down at him on the floor, when he asks
        double grip = w(t, bout.lock() - 16, bout.lock() - 4, bout.slam() + 2, bout.slam() + 12), glance = w(t, bout.page() - 26, bout.page() - 20, bout.page() - 13, bout.page() - 7), reads = w(t, bout.lock() - 14, bout.lock() - 2, bout.asks() + 1, bout.asks() + 8) * (1 - glance), him = Math.max(glance, w(t, bout.asks() + 2, bout.asks() + 11, bout.asks() + 90, bout.asks() + 110)), down = w(t, bout.slam() - 9, bout.slam(), bout.slam() + 6, bout.slam() + 20);
        // told off by Ignis: his head comes round; and he laughs with him, once, without a sound
        double told = w(t, BOX4 - 6, BOX4 + 10, SCYLLA4 + 40, SCYLLA4 + 60), ha = w(t, MIRTH, MIRTH + 8, MIRTH + 34, MIRTH + 48);
        // the end of the night: the ledger shut, a look down at the lamp, away, and back
        double shut = w(t, PAID4 - 1, PAID4 + 6, PAID + 14, PAID + 22), off = w(t, PAID + 20, PAID + 28, PAID + 32, PAID + 40), away = w(t, PAID + 34, PAID + 42, SQUEEZE - 6, SQUEEZE - 2);
        double pic = t >= SQUEEZE - 2 ? 1 : 0;
        return switch (b) {
            case "chest" -> Turn.of(1.1 * breath + 4 * sorry + 7 * write + 13 * grip + 3 * down + 5 * shut - 4 * ha, 2.5 * idle * (1 - grip) - 7 * grip + 6 * down, 2 * down);
            case "head" -> Turn.of(2 + 0.8 * breath + 17 * sorry + 20 * write + 13 * lamp - 5 * raise + 4 * talk + 12 * shut + 9 * off - 13 * grip + 24 * reads + 10 * him + 9 * w(t, bout.asks() + 2, bout.asks() + 11, bout.asks() + 90, bout.asks() + 110) - 9 * ha + 3 * ha * Math.sin(t * 0.8),
                    5 * idle * (1 - Math.min(1, sees + write + lamp + raise + grip + him + told + shut)) - 14 * sees * (1 - 0.6 * sorry) - 26 * lamp - 24 * reads + 30 * told - 22 * off + 30 * away, 3 * lamp + 2 * talk + 5 * him);
            case "jaw" -> Turn.of(15 * talk + 9 * ha, 0, 0);
            case "arm_R" -> Turn.of(-1.5 * breath - 34 * write + 3 * scratch - 74 * raise - 40 * shut - 24 * slide * 0, 6 * write + 2 * scratch, 3 - 8 * write);
            case "arm_L" -> Turn.of(1.5 * breath - 46 * slide - 22 * write - 30 * shut - 58 * off + 4 * ha, -8 * slide, -4 + 9 * write - 6 * pic);
            case "cape", "cape_dampen" -> Turn.of(1.5 + 1.2 * breath + 5 * up, 0, 0.8 * idle);
            default -> null;
        };
    }

    private static Turn lord(String b, float t) {
        double breath = Math.sin(t * 0.08), in = w(t, CHESTS - 40, CHESTS - 28, NETHERITE - 8, NETHERITE + 6), dig = in * Math.sin(t * 0.55), talk = talk(t, NETHERITE, 74), wonder = w(t, NETHERITE + 34, NETHERITE + 48, SCAN - 8, SCAN);
        double found = w(t, WENT - 4, WENT + 6, WENT + 60, WENT + 74), shake = found * Math.sin((t - WENT) * 0.9);
        double idle = Math.sin(t * 0.037);
        return switch (b) {
            case "torso" -> Turn.of(4 + 1.5 * breath + 52 * in + 3 * dig - 8 * found + 8 * wonder * 0, 9 * dig + 4 * idle, 2 * shake);
            case "head" -> Turn.of(-6 * found + 16 * in + 7 * talk - 9 * wonder, 26 * wonder + 6 * idle, 13 * wonder + 5 * shake);
            case "right_arm" -> Turn.of(-8 - 2 * breath - 66 * in - 30 * dig - 78 * wonder - 118 * found + 12 * shake, 0, 6 - 28 * wonder + 26 * found);
            case "left_arm" -> Turn.of(-8 + 2 * breath - 66 * in + 30 * dig - 22 * talk * (1 - wonder) - 118 * found - 12 * shake, 0, -6 - 26 * found);
            case "wing_right" -> Turn.of(0, -8 + 7 * Math.sin(t * 0.11) - 24 * found, 0);
            case "wing_left" -> Turn.of(0, 8 - 7 * Math.sin(t * 0.11) + 24 * found, 0);
            case "left_leg" -> Turn.of(-6 * in * Math.max(0, dig), 0, 0);
            case "right_leg" -> Turn.of(6 * in * Math.max(0, -dig), 0, 0);
            default -> null;
        };
    }

    static float clamp(double v) { return (float) Mth.clamp(v, 0, 1); }
}
