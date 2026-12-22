package com.groid.papon.finale;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Measured checks of the acting rigs, by the scene's own clock (tools/rig_check.sh): "ignis" his chest's yaw at the bar; "bout" how deep anything of the arm wrestle is in anything else. */
public final class RigCheck {
    public static void main(String[] a) {
        if (a[0].equals("ignis")) ignis(); else bout(a.length > 1);
    }

    /** Which way each piece of his front looks (degrees from the way he faces, + to his left), over CLAP..HOLDDRINK. */
    private static void ignis() {
        float yaw = Rope.who("ignis").act(Ofrenda.CLAP + 20).yaw();
        for (String b : new String[]{"upperbody", "bodycore", "right_chestplate"}) {
            StringBuilder s = new StringBuilder(b);
            double was = 0, worst = 0;
            for (float t = Ofrenda.CLAP; t <= Ofrenda.HOLDDRINK; t += 2) {
                for (Puppet.Drawn d : Show.puppets(t)) if (d.who().equals("ignis")) for (Puppet.Placed p : d.parts()) if (p.part().id().equals("ignis/" + b)) {
                    Vector3f f = p.at().transformDirection(new Vector3f(0, 0, -1));
                    double y = net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-f.x, f.z)) - yaw);
                    if (t > Ofrenda.CLAP) worst = Math.max(worst, Math.abs(net.minecraft.util.Mth.wrapDegrees(y - was)) / 2);
                    was = y;
                    if ((int) (t - Ofrenda.CLAP) % 24 == 0) s.append(String.format(" %.0f", y));
                }
            }
            System.out.println(s + String.format("   fastest %.1f a tick", worst));
        }
    }

    /** One box of a part, or a thing of the set's: its corner-to-corner and where it is. */
    private record Box(String who, String part, Vector3f lo, Vector3f hi, Matrix4f at) {
        Vector3f mid() { return at.transformPosition(new Vector3f(lo).add(hi).mul(0.5F)); }
        Vector3f axis(int i) { return at.getColumn(i, new Vector3f()).normalize(); }
        float half(int i) { return (hi.get(i) - lo.get(i)) / 2 * at.getColumn(i, new Vector3f()).length(); }
    }

    /** How deep two boxes are in each other (the shortest way out of it), 0 if they are apart. */
    private static double depth(Box a, Box b) {
        List<Vector3f> axes = new ArrayList<>();
        for (int i = 0; i < 3; i++) { axes.add(a.axis(i)); axes.add(b.axis(i)); }
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) { Vector3f c = a.axis(i).cross(b.axis(j)); if (c.lengthSquared() > 1e-4) axes.add(c.normalize()); }
        Vector3f d = b.mid().sub(a.mid());
        double least = 1e9;
        for (Vector3f x : axes) {
            double r = -Math.abs(d.dot(x));
            for (int i = 0; i < 3; i++) r += Math.abs(a.axis(i).dot(x)) * a.half(i) + Math.abs(b.axis(i).dot(x)) * b.half(i);
            if (r <= 0) return 0;
            least = Math.min(least, r);
        }
        return least;
    }

    /** How deep a box is in something round standing up: its middle, radius, from and to what height. */
    private static double round(Box a, Vec3 c, double radius, double low, double high) {
        double worst = 0;
        int n = 8;
        for (int i = 0; i <= n; i++) for (int j = 0; j <= n; j++) for (int k = 0; k <= n; k++) {
            Vector3f p = a.at.transformPosition(new Vector3f(a.lo.x + (a.hi.x - a.lo.x) * i / n, a.lo.y + (a.hi.y - a.lo.y) * j / n, a.lo.z + (a.hi.z - a.lo.z) * k / n));
            double y = p.y - Room.Y, in = Math.min(radius - Math.hypot(p.x - c.x, p.z - c.z), Math.min(y - low, high - y));
            worst = Math.max(worst, in);
        }
        return worst;
    }

    private static List<Box> boxes(String who, List<Puppet.Placed> parts, Vec3 at) {
        List<Box> out = new ArrayList<>();
        for (Puppet.Placed p : parts) {
            List<Puppet.Quad> q = p.part().quads();
            for (int i = 0; i + 6 <= q.size() && q.size() % 6 == 0; i += 6) {
                Vector3f lo = new Vector3f(1e9F), hi = new Vector3f(-1e9F);
                for (int j = i; j < i + 6; j++) for (int c = 0; c < 12; c += 3) { Vector3f v = new Vector3f(q.get(j).p()[c], q.get(j).p()[c + 1], q.get(j).p()[c + 2]); lo.min(v); hi.max(v); }
                out.add(new Box(who, p.part().id().replaceAll(".*/", ""), lo, hi, new Matrix4f().translate((float) at.x, (float) at.y, (float) at.z).mul(p.at())));
            }
        }
        return out;
    }

    /** The arm wrestle, every second tick: the deepest anything is in anything else, but for what is meant to touch (their two hands, a hand and what it holds). */
    private static void bout(boolean all) {
        Rigs.Bout b = Rigs.bout();
        java.util.Map<String, double[]> worst = new java.util.TreeMap<>();
        java.util.Map<String, String> how = new java.util.HashMap<>();
        for (float t = Ofrenda.WRESTLE4 - 2; t < Ofrenda.BOWL4; t += 2) {
            List<Box> her = new ArrayList<>(), him = new ArrayList<>();
            for (Puppet.Drawn d : Show.puppets(t)) { if (d.who().equals("helvar")) him = boxes("helvar", d.parts(), d.at()); if (d.who().equals("enforcer")) her = boxes("enforcer", d.parts(), d.at()); }
            Rope.Prop l = Rigs.ledger(b, t), s = Rigs.stool(b, t);
            Box book = new Box("book", "", new Vector3f(-6.5F, 0.1F, -4.5F), new Vector3f(6.5F, 1.6F, 4.6F), new Matrix4f().translate((float) l.at().x, (float) l.at().y, (float) l.at().z).rotateY((float) Math.toRadians(l.yaw())).rotateX((float) Math.toRadians(l.pitch())).scale(l.scale() / 16));
            boolean table = t < b.cracks();
            Vec3 c = b.top();
            for (Box e : her) {
                for (Box h : him) if (!(e.part.matches("right_fore|fist") && h.part.matches("fore_R|right_hand|finger2|fingers2"))) see(worst, how, "enforcer / helvar", depth(e, h), t, e.part + " in " + h.part, all);
                see(worst, how, "enforcer / book", depth(e, book), t, e.part, all);
            }
            for (List<Box> who : List.of(her, him)) for (Box e : who) {
                if (table) { see(worst, how, e.who + " / table top", round(e, c, 0.8, 1.425 - 0.2, 1.425), t, e.part, all); see(worst, how, e.who + " / table leg", round(e, c, 0.4, 0.31, 1.24), t, e.part, all); }
                if (t < b.slam() + 3) see(worst, how, e.who + " / stool", round(e, s.at(), 0.28, 0, 0.56), t, e.part, all);
                if (e.who.equals("enforcer")) see(worst, how, "enforcer / floor", round(e, new Vec3(e.mid().x, 0, e.mid().z), 9, -3, 0), t, e.part, all);
            }
            for (Box h : him) if (!h.part.matches("fore_L|left_hand|finger|fingers")) see(worst, how, "helvar / book", depth(h, book), t, h.part, all);
        }
        worst.forEach((k, v) -> System.out.printf("%-24s %.2f blocks, at SLAM%+.0f (%s)%n", k, v[0], v[1] - Ofrenda.SLAM, how.get(k)));
    }

    private static void see(java.util.Map<String, double[]> worst, java.util.Map<String, String> how, String k, double d, float t, String what, boolean all) {
        if (all && d > 0.06) System.out.printf("SLAM%+.0f %s %.2f %s%n", t - Ofrenda.SLAM, k, d, what);
        if (d > worst.computeIfAbsent(k, x -> new double[]{0, 0})[0]) { worst.put(k, new double[]{d, t}); how.put(k, what); }
    }
}
