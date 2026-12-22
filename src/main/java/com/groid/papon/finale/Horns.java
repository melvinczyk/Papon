package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Placed;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * The show's horn section (2026-12-21, the user: "there is a sax and trombone for the song so make it so that it's a papon mariachi
 * member"): two of Papon's band, one with a tenor saxophone (the one who fetched him at the doors), one with a slide trombone
 * (puppets/horn_sax, horn_trombone: tools/gen_puppets.py). They play what the record's horns play ({@link Beat#LINES}, {@link Beat#HORN}): up
 * on their lips a breath before each line, the cheeks blown out as loud as it is, the slide in a new place on every note, the horn thrown up
 * on the hard ones; between the lines they are the band's biggest fans.
 */
public final class Horns {
    private Horns() {}

    private static final float SCALE = 1.12F / 16F;
    private static final Matrix4f HIDE = new Matrix4f().zero();

    static void draw(float t, List<Drawn> out) {
        one("trumpeter", "horn_sax", false, 1.0F, 1.02F, t, out);
        one("trombone", "horn_trombone", true, 1.24F, 0.93F, t, out);
    }

    private static double ramp(double t, double a, double b) { return Mth.clamp((t - a) / (b - a), 0, 1); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    private static double win(double t, double a, double b, double c, double d) { return smooth(ramp(t, a, b)) * (1 - smooth(ramp(t, c, d))); }

    /** The horn on his lips: up half a second before a line of the record's, down once it is over. */
    private static double up(float t) {
        if (t >= LASTHIT - 8) return smooth(ramp(t, LASTHIT - 8, LASTHIT)) * (1 - smooth(ramp(t, LASTHIT + 34, LASTHIT + 46)));
        if (!Show.playing(t)) return t > SONG ? 1 - smooth(ramp(t, POWEROFF + 10, POWEROFF + 24)) : 0;
        double s = Show.sec(t), k = 0;
        for (double[] l : Beat.LINES) k = Math.max(k, win(s, l[0] - 0.5, l[0] - 0.12, l[1] + 0.15, l[1] + 0.55));
        return k;
    }

    /** How hard he blows, 0..1. */
    private static float blow(float t) {
        if (t >= LASTHIT) return (float) (1 - ramp(t, LASTHIT + 24, LASTHIT + 34));
        return Show.playing(t) ? Mth.clamp(Beat.horns(Show.sec(t)) * 1.6F, 0, 1) : 0;
    }

    /** The slide (0 in .. 1 out): a place for every note, there in a twelfth of a second. */
    private static double slide(double s) {
        int i = Beat.last(Beat.HORN, s);
        if (i < 0) return 0.1;
        return Mth.lerp(smooth((s - Beat.HORN[i]) / 0.08), place(i - 1), place(i));
    }

    private static double place(int i) { return new double[]{0, 0.55, 0.2, 0.85, 0.35, 1, 0.1, 0.65}[Math.floorMod(i * 5 + i / 7, 8)]; }

    private static float rad(double d) { return (float) Math.toRadians(d); }

    private static Vector3f tf(Matrix4f m, double x, double y, double z) { return m.transformPosition((float) x, (float) y, (float) z, new Vector3f()); }

    private static void one(String who, String rig, boolean bone, float wide, float high, float t, List<Drawn> out) {
        Rope.Act a = Rope.who(who).act(t);
        if (!a.shown() || !a.anim().equals("horn")) return;
        boolean on = Show.playing(t);
        double s = Show.sec(t), c = on ? Beat.count(s) : 0, up = up(t), rest = 1 - up, side = bone ? -1 : 1;
        float p = on ? Beat.pulse(s) : 0, blow = (float) (blow(t) * up), hit = on ? Beat.ring(Beat.HORN, s, 0.22) * blow : 0;
        double hard = on ? Band.heat(s) : 0, sway = on ? Math.sin(Math.PI * c / 2) : 0, step = on ? Math.sin(Math.PI * c) : 0;
        // on the last hit, and holding it: the horns to the roof
        double roof = win(t, LASTHIT - 4, LASTHIT + 2, LASTHIT + 34, LASTHIT + 48), idle = Math.sin(t * 0.09 + side);
        // off the horn in the loud parts he is a fan: a fist going on every beat
        double fan = rest * smooth((hard - 0.55) * 4), clap = t >= CLAPPING && t < RESUME ? 1 : 0;
        Map<String, Matrix4f> pose = new HashMap<>();
        // the knees go on the beat, both together: he drops into it and leans back out of it
        pose.put("root", new Matrix4f().translate(0, (float) (0.5 * p * hard * up - (0.9 + 1.3 * fan) * Math.abs(step) * hard), 0));
        pose.put("torso", turn(-5 * up + 9 * p * hard - 10 * hit - 13 * roof + 3 * rest + 1.2 * idle, 16 * sway * (0.4 + 0.6 * up) * side, 6 * step * hard));
        pose.put("body", turn(-3 * hit + 5 * p * hard, 5 * sway * side, 0));
        pose.put("leg_r", turn(-16 * Math.max(0, step) * hard, 0, 3));
        pose.put("leg_l", turn(-16 * Math.max(0, -step) * hard, 0, -3));
        // the horn, turned about his lips (+ tips it down); lowered between the lines
        Matrix4f horn;
        if (bone) horn = new Matrix4f().translate((float) (-1.5 * rest), (float) (2.2 * rest), (float) (-0.6 * rest)).rotateY(rad(9 * sway * up - 14 * rest)).rotateX(rad(-7 + 6 * sway * up - 13 * hit - 26 * roof + 30 * rest)).rotateZ(rad(6 * step * up)).scale(0.9F);
        else horn = new Matrix4f().translate((float) (-2.4 * rest), (float) (1.6 * rest), (float) (-1.2 * rest)).rotateY(rad(8 * step * up + 10 * rest)).rotateX(rad(-20 - 10 * sway * up - 17 * hit - 34 * roof + 6 * rest)).rotateZ(rad(-9 * up - 24 * rest)).scale(0.78F);
        pose.put("horn", horn);
        double out1 = bone ? slide(s) * (on ? 1 : 0.2) * (0.25 + 0.75 * up) : 0;
        pose.put("slide", new Matrix4f().translate(0, 0, (float) (-5.2 * out1)));
        face(pose, who, t, up, blow, hit, fan, on ? Beat.pulse(s) : 0);
        // ---- the bones, and the hands to what they hold
        Matrix4f base = Puppet.root(a.yaw() + (float) (bone ? 8 : -14), 1F).scale(wide * 1.12F, high * 1.12F, wide * 1.12F);
        List<Puppet.Bone> bones = Puppet.rig(rig);
        Matrix4f[] m = new Matrix4f[bones.size()];
        Map<String, Matrix4f> at = new HashMap<>();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < m.length; i++) {
                Puppet.Bone b = bones.get(i);
                if (pass == 0 && b.name().startsWith("arm_")) continue;
                if (m[i] != null || b.parent() >= 0 && m[b.parent()] == null) continue;
                if (b.name().equals("arm_r") || b.name().equals("arm_l")) {
                    boolean r = b.name().equals("arm_r");
                    m[i] = arm(at, bone, r, up, fan * (r ? 1 : 0), clap, p, t);
                } else {
                    Matrix4f q = pose.get(b.name());
                    m[i] = new Matrix4f(b.parent() < 0 ? base : m[b.parent()]).translate(b.pivot()[0], b.pivot()[1], b.pivot()[2]);
                    if (q != null) m[i].mul(q);
                }
                at.put(b.name(), m[i]);
            }
        }
        List<Placed> parts = new ArrayList<>();
        for (int i = 0; i < m.length; i++) {
            Puppet.Bone b = bones.get(i);
            if (m[i] != null && !b.part().quads().isEmpty() && pose.get(b.name()) != HIDE) parts.add(new Placed(b.part(), m[i]));
        }
        Vec3 chest = a.at().add(0, 1, 0);
        float[] l = Show.light(chest, t), g = Show.glow(chest, t);
        float level = Mth.clamp((l[0] + l[1] + l[2] + g[0] + g[1] + g[2]) / 3F + 0.25F * blow, t < SONG ? 0.3F : 0.42F, 1F);
        out.add(new Drawn(bone ? "trombone" : "sax", a.at(), parts, level, 0xFFFFFF, 1F));
    }

    private static Matrix4f turn(double rx, double ry, double rz) { return new Matrix4f().rotateZ(rad(rz)).rotateY(rad(ry)).rotateX(rad(rx)); }

    /** Blowing: the lips on the mouthpiece, the cheeks out, the brows up on the hard notes; off it, singing along with his mouth wide open. */
    private static void face(Map<String, Matrix4f> pose, String who, float t, double up, float blow, float hit, double fan, float pulse) {
        float[] l = Show.playing(t) && fan > 0.05 ? Beat.sing(Show.sec(t)) : new float[]{0, 1, 0, 0};
        float open = (float) Math.min(2.4, (l[0] + 0.7 * fan * pulse) * Math.min(1, fan * 2)) * (float) (1 - up), width = Mth.lerp((float) up, l[1], 0.62F);
        pose.put("mouth", new Matrix4f().scale(width, 1, 1));
        pose.put("lip_low", new Matrix4f().translate(0, open, 0));
        pose.put("mouth_in", open < 0.22F ? HIDE : new Matrix4f().scale(1, open - 0.2F, 1));
        float teeth = l[2] * Mth.clamp(open, 0, 1), tongue = l[3] * Mth.clamp(open - 0.5F, 0, 1);
        pose.put("teeth", teeth < 0.05F ? HIDE : new Matrix4f().scale(teeth));
        pose.put("tongue", tongue < 0.05F ? HIDE : new Matrix4f().scale(tongue));
        Matrix4f puff = blow < 0.05F ? HIDE : new Matrix4f().scale(0.6F + 0.5F * blow, 0.6F + 0.5F * blow, 0.8F + 1.5F * blow);
        pose.put("cheek_r", puff);
        pose.put("cheek_l", puff);
        double u = (t / 20.0 + who.length() * 0.7) % 3.1;
        pose.put("eyelids", u < 0.13 || hit > 0.72F ? new Matrix4f() : HIDE);
        float brow = -1.1F * hit - 0.8F * (float) fan * pulse - 0.3F * blow;
        pose.put("brow_r", new Matrix4f().translate(0, brow, 0).rotateZ(rad(-7 * blow)));
        pose.put("brow_l", new Matrix4f().translate(0, brow, 0).rotateZ(rad(7 * blow)));
    }

    /** An arm from its shoulder (come round to his front) to what its hand holds, as long as that takes (the band's own arms stretch so). */
    private static Matrix4f arm(Map<String, Matrix4f> at, boolean bone, boolean right, double up, double fan, double clap, float pulse, float t) {
        Matrix4f torso = at.get("torso"), horn = at.get("horn"), slide = at.get("slide");
        double x = right ? -1 : 1;
        Vector3f from = tf(torso, 7.6 * x, 1.4, -4.6 * Math.max(up, 0.55)), to;
        if (bone) to = right ? tf(slide, -0.6, 1.4, -6.4) : tf(horn, 0.6, 1.6, -3.0);
        // the fingers on their keys: a little down with every note
        else to = right ? tf(horn, -2.6, 10.4, -4.4) : tf(horn, 2.4, 5.4 + 0.2 * Math.sin(t * 1.7), -5.4);
        if (fan > 0) {
            Vector3f fist = tf(torso, 11.5 * x, -12 + 7 * pulse, -3);
            to.lerp(fist, (float) smooth(fan));
        }
        if (clap > 0) to.lerp(tf(torso, (1.2 + 3.4 * Math.abs(Math.sin(t * 0.33))) * x, 2, -12.5), (float) (right ? 0.9 : 0));
        Matrix4f inv = new Matrix4f(torso).invert();
        Vector3f a = inv.transformPosition(from, new Vector3f()), b = inv.transformPosition(to, new Vector3f()), y = new Vector3f(b).sub(a);
        float len = Math.max(0.1F, y.length()), k = Mth.clamp(len / 6.2F, 0.8F, 2.4F), girth = Mth.clamp(0.95F - (k - 1) * 0.34F, 0.5F, 1F);
        y.div(len);
        Vector3f z = new Vector3f(0, 0.7F, 0.7F);
        z.sub(new Vector3f(y).mul(z.dot(y))).normalize();
        Vector3f w = new Vector3f(y).cross(z);
        // the arm's box hangs 2 px outside its pivot: its middle on the line
        return new Matrix4f(torso).mul(new Matrix4f(w.x, w.y, w.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, a.x, a.y, a.z, 1)).scale(girth, k, girth).translate((float) (-2 * x), 0, 0);
    }
}
