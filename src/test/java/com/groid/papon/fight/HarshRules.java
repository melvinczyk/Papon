package com.groid.papon.fight;

import com.groid.cine.sim.Beat;
import com.groid.cine.sim.Critic;
import com.groid.cine.sim.Sample;
import com.groid.cine.sim.SimScene;
import com.groid.cine.sim.Take;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The harsh half of the fight's shot critic, over the engine's own (which passes a film that is merely correct): what makes a cutscene look cheap.
 * Faces turned from the lens, the same shot again, too close too often, nobody in front of or behind anybody, an eye thrown across the picture by a cut,
 * a scene that never shows where it is. (The bodies themselves: tools/fight_bodies.py.) On purpose: tag a take {@code break:harsh.<rule>}.
 */
final class HarshRules {
    /** cos of 55 degrees off the lens: past it a face is a profile. */
    private static final double OPEN = 0.57;
    private static final double TIGHT_SHARE = 0.34, ACROSS = 0.95, DEEP = 1.35;
    /** What the engine only warns of and the fight will not have. */
    private static final Set<String> NOT_HERE = Set.of("comp.edge", "comp.headroom", "comp.lookroom", "comp.balance", "comp.centre", "edit.thirty");

    private static final class Shot {
        final Take take;
        int n, faced, profile, back, tight, deep, others;
        double x, fill, yaw0 = Double.NaN, yaw, elev, firstX = Double.NaN, firstY, lastX, lastY;
        String who = "";
        Take.Size size = Take.Size.ANY;

        Shot(Take take) { this.take = take; }

        boolean person() { return faced > n / 2; }

        String third() { return x / Math.max(1, faced) < -0.2 ? "left" : x / Math.max(1, faced) > 0.2 ? "right" : "middle"; }
    }

    private final List<Shot> shots = new ArrayList<>();

    void sample(Sample s) {
        if (shots.isEmpty() || shots.get(shots.size() - 1).take != s.take()) shots.add(new Shot(s.take()));
        Shot k = shots.get(shots.size() - 1);
        k.n++;
        Sample.Seen p = s.primary();
        if (p == null || p.behind() || !p.who().shown()) return;
        if (Double.isNaN(k.firstX)) {
            k.firstX = p.x();
            k.firstY = p.y();
        }
        k.lastX = p.x();
        k.lastY = p.y();
        k.who = p.id();
        if (!p.who().hasFace()) return;
        k.faced++;
        k.x += p.x();
        k.fill += p.fill();
        k.elev += p.elev();
        if (p.toLens() < 0) k.back++;
        else if (p.toLens() < OPEN) k.profile++;
        if (Take.Size.of(p.fill()) == Take.Size.EXTREME) k.tight++;
        double d = Math.toDegrees(Math.atan2(s.view().eye().x - p.who().eyes().x, s.view().eye().z - p.who().eyes().z));
        if (Double.isNaN(k.yaw0)) k.yaw0 = d;
        k.yaw = d;
        // somebody nearer or farther than him in the picture (or a thing the scene films): depth to look into
        for (Sample.Seen o : s.all().values()) {
            if (o.id().equals(p.id()) || !o.who().shown() || !o.onScreen(1.1) || o.fill() < 0.06) continue;
            if (Math.max(o.depth(), p.depth()) > DEEP * Math.min(o.depth(), p.depth())) {
                k.deep++;
                break;
            }
        }
    }

    void check(Critic c, SimScene scene) {
        double all = 0, close = 0;
        int people = 0, deep = 0, same = 1;
        boolean where = false;
        Shot last = null;
        for (int i = 0; i < shots.size(); i++) {
            Shot k = shots.get(i);
            Take t = k.take;
            float mid = (t.from() + t.to()) / 2F;
            k.size = k.person() ? Take.Size.of(k.fill / Math.max(1, k.faced)) : t.size();
            boolean near = k.size == Take.Size.MEDIUM || k.size == Take.Size.CLOSE || k.size == Take.Size.EXTREME;
            if (!t.tagged("pov")) {
                all += t.seconds();
                if (k.size == Take.Size.CLOSE || k.size == Take.Size.EXTREME) close += t.seconds();
            }
            if (k.person()) {
                people++;
                if (k.deep > k.n / 3) deep++;
                if ((near || k.size == Take.Size.FULL) && k.back > k.faced * 0.5) bad(c, "harsh.back", t, mid, "%s has his back to the lens %.0f%% of it", k.who, 100.0 * k.back / k.faced);
                else if (near && k.profile > k.faced * 0.5) bad(c, "harsh.profile", t, mid, "%s is seen from the side %.0f%% of it: turn him to the lens or go round", k.who, 100.0 * k.profile / k.faced);
                if (k.tight > k.faced * 0.25) bad(c, "harsh.tight", t, mid, "only a piece of %s in the picture %.0f%% of it: back off", k.who, 100.0 * k.tight / k.faced);
            }
            if (i < 3 && (k.size == Take.Size.WIDE || k.size == Take.Size.FULL || t.size() == Take.Size.WIDE || t.size() == Take.Size.FULL)) where = true;
            if (last != null && k.person() && last.person()) {
                boolean again = k.size == last.size && k.third().equals(last.third()) && k.who.equals(last.who);
                double round = Math.abs((k.yaw0 - last.yaw + 540) % 360 - 180);
                if (again && round < 45) bad(c, "harsh.again", t, t.from(), "the shot before it over again: %s, %s, %.0f degrees round", k.size, k.third(), round);
                same = k.size == last.size && Math.signum((int) (k.elev / k.faced / 12)) == Math.signum((int) (last.elev / last.faced / 12)) && k.third().equals(last.third()) ? same + 1 : 1;
                if (same == 4) bad(c, "harsh.formula", t, t.from(), "four shots running of one size, one height and one third of the frame (%s)", k.size);
            } else { same = 1; }
            if (last != null && !Double.isNaN(k.firstX) && last.n > 0 && !last.who.isEmpty()) {
                // where the eye was is where it should find the next thing: a short shot gives it no time to cross the picture
                double far = Math.hypot(k.firstX - last.lastX, (k.firstY - last.lastY) * 0.6);
                if (far > ACROSS && t.seconds() < 3) bad(c, "harsh.trace", t, t.from(), "the eye is thrown %.2f across the picture by the cut", far);
            }
            if (t.seconds() > 5 && still(c, scene, t)) c.warn("harsh.air", t, mid, String.format(Locale.ROOT, "%.1f s with nothing said", t.seconds()));
            last = k;
        }
        if (!where && shots.size() > 2) c.fail("harsh.where", null, 0, "none of the first three shots shows where we are");
        if (all > 8 && close > TIGHT_SHARE * all) c.fail("harsh.close", null, 0, String.format(Locale.ROOT, "%.0f%% of the scene is close-ups: keep them for the moments that need one", 100 * close / all));
        if (people >= 5 && deep < people * 0.4) c.fail("harsh.flat", null, 0, String.format(Locale.ROOT, "%d of %d shots of somebody have anybody nearer or farther in them: stage in depth", deep, people));
        for (Critic.Finding f : c.of(Critic.Severity.WARN)) if (NOT_HERE.contains(f.rule())) {
            Take t = shots.stream().map(k -> k.take).filter(k -> k.name().equals(f.take())).findFirst().orElse(null);
            c.fail("harsh." + f.rule(), t, f.from(), f.message());
        }
    }

    private static boolean still(Critic c, SimScene scene, Take t) {
        for (Beat b : scene.beats()) if (b.kind() == Beat.Kind.LINE && b.at() < t.to() && b.end() > t.from()) return false;
        return true;
    }

    private static void bad(Critic c, String rule, Take t, float at, String msg, Object... args) { c.fail(rule, t, at, String.format(Locale.ROOT, msg, args)); }
}
