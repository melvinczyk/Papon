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
 * bar's end; Azazel with his foot tapping; the Demon Lord up to the waist in a chest. Where they stand is {@link Room}'s; Ignis is {@link Show}'s.
 */
public final class Bosses {
    private Bosses() {}

    static final float HELVAR_K = 0.32F, AZAZEL_K = 0.235F, LORD_K = 0.97F;

    private static double w(float t, float a, float b, float c, float d) { return OfrendaBlocking.Cam01.window(t, a, b, c, d); }

    private static double r(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    /** Whether the scene draws this one itself (client/LineCast and the animatic leave the mob out). */
    public static boolean rig(String name) { return name.equals("ignis") || name.equals("helvar") || name.equals("azazel") || name.equals("demonlord"); }

    static void draw(float t, List<Drawn> out) {
        one("helvar", "helvar", HELVAR_K, t, out);
        one("azazel", "azazel", AZAZEL_K, t, out);
        one("demonlord", "demon_lord", LORD_K, t, out);
    }

    private static void one(String who, String rig, float k, float t, List<Drawn> out) {
        Rope.Act a = Rope.who(who).act(t);
        if (!a.shown()) return;
        Matrix4f root = Puppet.root(a.yaw(), k);
        if (a.pitch() != 0 || a.roll() != 0) root = new Matrix4f().rotateY((float) Math.toRadians(-a.yaw())).rotateX((float) Math.toRadians(a.pitch())).rotateZ((float) Math.toRadians(a.roll())).scale(k / 16F).translate(0, 24, 0).rotateX((float) Math.PI);
        out.add(new Drawn(who, a.at(), Puppet.pose(rig, root, b -> who.equals("helvar") ? helvar(b, t) : who.equals("azazel") ? azazel(b, t) : lord(b, t), null), Show.level(a.at().add(0, 1.4, 0), t), 0xFFFFFF, 1));
    }

    /** A bone of one of them in the world: for whatever is in a hand. */
    static Vec3 bone(String who, String bone, float t, double x, double y, double z) {
        Rope.Act a = Rope.who(who).act(t);
        Map<String, Matrix4f> m = new HashMap<>();
        String rig = who.equals("demonlord") ? "demon_lord" : who;
        Puppet.pose(rig, Puppet.root(a.yaw(), who.equals("helvar") ? HELVAR_K : who.equals("azazel") ? AZAZEL_K : LORD_K), b -> who.equals("helvar") ? helvar(b, t) : who.equals("azazel") ? azazel(b, t) : lord(b, t), m);
        Vector3f o = m.get(bone).transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return a.at().add(o.x, o.y, o.z);
    }

    /** Over the head of one of these, for a bubble (null: not one of them). */
    static Vec3 top(String who, float t) {
        if (who.equals("ignis")) return Show.ignisHead(t).add(0, 0.7, 0);
        return rig(who) ? bone(who, "head", t, 0, 0, 0).add(0, who.equals("azazel") ? 0.75 : 0.95, 0) : null;
    }

    /** Words in his jaw: {@code at} the line's start, {@code len} its length. */
    private static double talk(float t, int at, int len) {
        if (t < at || t >= at + len) return 0;
        double u = (t - at) / len;
        return Math.max(0, Math.sin((t - at) * 0.95) * 0.7 + Math.sin((t - at) * 0.53 + 1) * 0.5) * Math.min(1, Math.min(u * 12, (1 - u) * 8));
    }

    private static final java.util.Set<String> OFF_WORK = java.util.Set.of("sword", "dagger", "root_skeleton", "p", "p2", "p3", "particle", "particle2", "particle3", "particle4", "particle5", "sword2", "sword7", "sword9", "dagger2",
            "head_pieces", "camera", "IK_Sword", "bone9", "bone10", "bone12");

    private static Turn helvar(String b, float t) {
        if (OFF_WORK.contains(b)) return Puppet.HIDE;
        double breath = Math.sin(t * 0.07), idle = Math.sin(t * 0.031 + 2);
        double talk = talk(t, WASLAMP, 46) + talk(t, EIGHT, 97) + talk(t, NOTED, 29) + talk(t, PAID, 34);
        // writing: in his ledger before the lamp, after the arm wrestle; the book shut at the end
        double write = Math.max(w(t, QUEUE, QUEUE + 2, LAMP_UP - 7, LAMP_UP + 1), Math.max(w(t, GREET1 - 40, GREET1 - 20, EIGHT - 30, EIGHT - 14), w(t, NOTED - 10, NOTED, BOWL4 + 60, BOWL4 + 80)));
        double up = w(t, LAMP_UP - 5, LAMP_UP + 2, GREET1 - 40, GREET1 - 22), proud = w(t, EIGHT - 8, EIGHT + 6, ANN_ZERO, ANN_ZERO + 12);
        double push = t >= WRESTLE4 - 4 && t < SLAM ? Math.sin((t - WRESTLE4) * 0.29) * 0.6 + 0.3 * Math.sin((t - WRESTLE4) * 0.11) : 0, grip = w(t, WRESTLE4 - 16, WRESTLE4 - 4, SLAM + 4, SLAM + 14), down = w(t, SLAM - 4, SLAM, SLAM + 5, SLAM + 14);
        double shut = w(t, PAID4 - 1, PAID4 + 4, PAID + 14, PAID + 20), off = w(t, PAID + 20, PAID + 27, PAID + 32, PAID + 38), away = w(t, PAID + 34, PAID + 38, END, END + 1);
        double scratch = write * (Math.sin(t * 1.3) * 3 + Math.sin(t * 0.77) * 2);
        return switch (b) {
            case "body" -> Turn.of(3 + 1.0 * breath + 14 * write - 3 * proud + 12 * grip + 10 * down, 5 * idle * (1 - write - grip * 0.8) - 16 * down, 7 * push);
            case "chest" -> Turn.of(1.2 * breath + 5 * write - 4 * proud, 0, 3 * push);
            case "head" -> Turn.of(4 + 20 * write - 8 * proud - 5 * up + 7 * talk + 14 * shut - 6 * grip, 10 * idle * (1 - Math.min(1, write + up + proud + grip + off)) - 38 * up + 14 * off - 34 * away, 9 * up - 4 * proud + 5 * push + 2 * talk);
            case "jaw" -> Turn.of(17 * talk + 6 * down, 0, 0);
            case "arm_R" -> Turn.of(-6 - breath - 46 * write + scratch - 74 * grip + 34 * down - 58 * shut - 52 * proud, 0.6 * scratch, 4 - 26 * grip + 22 * push + 40 * down - 34 * proud - 18 * write);
            case "arm_L" -> Turn.of(-4 + breath - 34 * write - 30 * grip - 44 * shut - 78 * off, 0, -5 + 14 * write + 10 * off);
            case "left_hand" -> Turn.of(-10 * write, 0, 0);
            case "cape", "cape_dampen" -> Turn.of(3 + 2 * breath + 6 * down, 0, 2 * idle);
            default -> null;
        };
    }

    private static Turn azazel(String b, float t) {
        // off work: no spear, no shield
        if (b.startsWith("spear") || b.startsWith("splash") || b.startsWith("shield") || b.startsWith("teat")) return Puppet.HIDE;
        double breath = Math.sin(t * 0.06), like = r(t, ILIKE - 6, ILIKE + 4) * (1 - r(t, JUNK, JUNK + 1)), talk = talk(t, ILIKE, 37), ride = t >= Room.cut(WHEELS - 2) && t < Room.cut(HUG4) ? 1 : 0;
        // the foot, on the half-note, in the drums' own time; he has not noticed
        double c = Show.playing(t) ? Beat.count(Show.sec(t)) : 0, tap = t >= BOOTH4 && t < JUNK ? Math.pow(Math.max(0, Math.sin(Math.PI * c)), 0.6) : 0;
        double shame = w(t, FOOT + 20, FOOT + 32, ILIKE + 40, ILIKE + 60);
        return switch (b) {
            case "body" -> Turn.of(1.2 * breath - 6 * ride, 4 * Math.sin(t * 0.027), 0);
            case "up_p" -> Turn.of(1.5 * breath, 3 * Math.sin(t * 0.041), 4 * ride * Math.sin(t * 0.6));
            case "head" -> Turn.of(6 * shame + 6 * talk - 4 * like - 14 * ride, 22 * shame - 24 * like * (1 - r(t, ILIKE + 40, ILIKE + 60)), 5 * Math.sin(t * 0.05) + 6 * like);
            case "leg_p_left" -> Turn.of(-13 * tap, 0, 0);
            case "as_left" -> Turn.of(-3 * breath, 0, 6 - 34 * ride);
            case "as_right" -> Turn.of(3 * breath, 0, -6 + 34 * ride);
            case "arm_right1", "arm_left" -> Turn.of(-12 * like * Math.max(0, talk) - 60 * ride, 0, 0);
            case "heart" -> new Turn(0, 0, 0, 0, 0, 0, (float) (1 + 0.07 * Math.pow(Math.max(0, Math.sin(t * 0.21)), 6)));
            default -> null;
        };
    }

    private static Turn lord(String b, float t) {
        double breath = Math.sin(t * 0.08), in = w(t, CHESTS - 40, CHESTS - 28, NETHERITE - 8, NETHERITE + 6), dig = in * Math.sin(t * 0.55), talk = talk(t, NETHERITE, 74), wonder = w(t, NETHERITE + 34, NETHERITE + 48, QUEUE, QUEUE + 16);
        double found = w(t, FULL + 6, FULL + 13, HI4 + 2, HI4 + 16), shake = found * Math.sin((t - FULL) * 0.9);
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
