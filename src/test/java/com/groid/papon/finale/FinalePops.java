package com.groid.papon.finale;

import com.groid.cine.client.Shot;
import com.groid.papon.finale.client.OfrendaCamera;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Where somebody snaps from one pose or place to another in no time at all within a shot (2026-12-22, the user: "smoother animations"): everyone's place, turn and head, and every limb of the
 * bosses and the band, half a tick apart; what moved far is looked into a tenth of a tick at a time, so a fast stroke is told from a jump. tools/finale_pops.sh runs it over the whole scene.
 */
public final class FinalePops {
    private static final double LEAST = 0.07;

    private static Map<String, Vec3[]> at(float t) {
        Map<String, Vec3[]> o = new HashMap<>();
        java.util.Set<String> rigs = new java.util.HashSet<>();
        for (Puppet.Drawn d : Show.puppets(t)) {
            rigs.add(d.who());
            Map<String, Integer> n = new HashMap<>();
            for (Puppet.Placed p : d.parts()) {
                if (p.part() == null || p.part().quads().isEmpty()) continue;
                String id = p.part().id();
                Vector3f a = p.at().transformPosition(new Vector3f()), b = p.at().transformPosition(new Vector3f(0, -6, 0)), c = p.at().transformPosition(new Vector3f(0, 0, -5));
                o.put(d.who() + " " + id + (n.merge(id, 1, Integer::sum) > 1 ? "'" + n.get(id) : ""), new Vec3[]{d.at().add(a.x, a.y, a.z), d.at().add(b.x, b.y, b.z), d.at().add(c.x, c.y, c.z)});
            }
        }
        for (Rope.Who w : Rope.CAST) {
            if (rigs.contains(w.name()) || w.name().startsWith("crowd") && w.name().hashCode() % 12 != 0) continue;     // (a twelfth of the crowd: they are all alike)
            Rope.Act a = w.act(t);
            if (a.shown()) o.put(w.name() + " (" + a.anim() + ")", new Vec3[]{a.at(), a.at().add(turned(a.yaw(), 0.5)), a.at().add(turned(a.yaw() + a.headYaw(), 0.4)).add(0, -0.4 * Math.sin(Math.toRadians(a.headPitch() + a.pitch())), 0)});
        }
        return o;
    }

    private static Vec3 turned(float yaw, double r) { return new Vec3(-r * Math.sin(Math.toRadians(yaw)), 0, r * Math.cos(Math.toRadians(yaw))); }

    private static double far(Vec3[] a, Vec3[] b) {
        double m = 0;
        for (int i = 0; i < a.length; i++) m = Math.max(m, a[i].distanceTo(b[i]));
        return m;
    }

    private static boolean seen(float t, Vec3 p) {
        Shot s = OfrendaCamera.takes().get(OfrendaCamera.index(t)).at(t);
        Vec3 f = s.lookAt().subtract(s.eye()).normalize(), d = p.subtract(s.eye());
        return d.length() < 26 && d.normalize().dot(f) > Math.cos(Math.toRadians(s.fov() * 0.95));
    }

    public static void main(String[] a) {
        net.minecraft.SharedConstants.tryDetectVersion();
        Ofrenda.held(0);              // (the timeline first: the show is laid out on it)
        float from = Float.parseFloat(a[0]), to = Float.parseFloat(a[1]);
        Map<String, Vec3[]> was = at(from);
        for (float t = from + 0.5F; t < to; t += 0.5F) {
            Map<String, Vec3[]> now = at(t);
            if (OfrendaCamera.index(t) == OfrendaCamera.index(t - 0.5F)) {
                Map<String, String> worst = new HashMap<>();
                Map<String, Double> most = new HashMap<>();
                for (Map.Entry<String, Vec3[]> e : now.entrySet()) {
                    Vec3[] b = was.get(e.getKey());
                    if (b == null || far(b, e.getValue()) < LEAST) continue;
                    String who = e.getKey().substring(0, e.getKey().indexOf(' '));
                    if (most.merge(who, far(b, e.getValue()), Math::max) == far(b, e.getValue())) worst.put(who, e.getKey());
                }
                if (!worst.isEmpty()) {
                    // five steps of a tenth of a tick: a jump is all in one of them
                    java.util.List<Map<String, Vec3[]>> in = new java.util.ArrayList<>(java.util.List.of(was));
                    for (int j = 4; j > 0; j--) in.add(at(t - j * 0.1F));
                    in.add(now);
                    for (String k : worst.values()) {
                        double all = 0, top = 0;
                        int where = 0;
                        for (int j = 1; j < in.size(); j++) {
                            Vec3[] x = in.get(j - 1).get(k), y = in.get(j).get(k);
                            double d = x == null || y == null ? 0 : far(x, y);
                            all += d;
                            if (d > top) { top = d; where = j; }
                        }
                        if (top > LEAST && top > 0.7 * all && seen(t, now.get(k)[0]))
                            System.out.printf(Locale.ROOT, "%5.2f  t %-9.1f %-12s %s%n", top, t - 0.5F + where * 0.1F, OfrendaCamera.name(t), k);
                    }
                }
            }
            was = now;
        }
    }
}
