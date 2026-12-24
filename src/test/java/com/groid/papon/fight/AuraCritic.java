package com.groid.papon.fight;

import com.google.gson.JsonObject;
import com.groid.cine.client.Shot;
import com.groid.cine.sim.Beat;
import com.groid.cine.sim.Critic;
import com.groid.cine.sim.SimScene;
import com.groid.cine.sim.Simulator;
import com.groid.cine.sim.Solid;
import com.groid.cine.sim.Subject;
import com.groid.cine.sim.Take;
import com.groid.papon.boss.AuraCues;
import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.TruckCues;
import com.groid.papon.boss.VoiceLines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.groid.papon.fight.Story.beat;

/** The aura farm before the engine's critic, as {@link TruckCritic} the entrance: the guitar, his apology, the farm, "where were we?", the stands worked up to
 *  the first sung word. Its own checks: every beat of it is heard, on the guitar's beat where he conducts, and the rose is never lost. */
final class AuraCritic implements SimScene {
    record At(Vec3 eye, Vec3 aim, float fov, float roll, int panel, Vec3 him, Vec3 feet, float yaw, float[] pose) {}

    private record Panel(String name, Take.Size size, List<String> who, Set<String> tags) {}

    private static final Map<Integer, Panel> PANELS = new LinkedHashMap<>();
    static {
        PANELS.put(40, new Panel("guitar", Take.Size.CLOSE, List.of("singer"), Set.of("break:comp.frame", "dominant")));       // (as it was: the band's own shot)
        PANELS.put(41, new Panel("over", Take.Size.FULL, List.of("him"), Set.of("establishing")));
        PANELS.put(42, new Panel("bow", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(43, new Panel("heaven", Take.Size.FULL, List.of("him"), Set.of()));
        PANELS.put(44, new Panel("please", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(45, new Panel("rose", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(46, new Panel("taps", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(47, new Panel("sides", Take.Size.FULL, List.of("him"), Set.of("dominant")));
        PANELS.put(48, new Panel("wave", Take.Size.MEDIUM, List.of("him"), Set.of("break:cam.speed", "break:cam.jerk")));      // round with his hand
        PANELS.put(49, new Panel("all", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(50, new Panel("girl", Take.Size.MEDIUM, List.of("her"), Set.of()));
        PANELS.put(51, new Panel("peek", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(52, new Panel("teeth", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(53, new Panel("dance", Take.Size.FULL, List.of("him"), Set.of()));
        PANELS.put(54, new Panel("brows", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(55, new Panel("kiss", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(56, new Panel("fly", Take.Size.WIDE, List.of("her"), Set.of("dominant", "break:cam.speed", "break:cam.jerk", "break:comp.frame", "break:edit.length")));      // with the rose
        PANELS.put(57, new Panel("catch", Take.Size.MEDIUM, List.of("her"), Set.of()));
        PANELS.put(58, new Panel("wink", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(59, new Panel("row", Take.Size.FULL, List.of("row"), Set.of("dominant")));
        PANELS.put(60, new Panel("shrug", Take.Size.FULL, List.of("him"), Set.of()));
        PANELS.put(61, new Panel("where", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(65, new Panel("ear", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(66, new Panel("ear.two", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(67, new Panel("roof", Take.Size.FULL, List.of("him"), Set.of()));
        PANELS.put(68, new Panel("finger", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(69, new Panel("ole", Take.Size.MEDIUM, List.of("him"), Set.of("dutch", "break:cam.speed", "break:cam.jerk", "break:edit.length")));
    }

    private final Story story;
    private final List<At> at;
    private final List<Take> takes = new ArrayList<>();
    private final Solid set = new Solid();
    private final int start;
    private final List<Coliseum.Seat> seats = Coliseum.seats(12345, Coliseum.A, Coliseum.B);
    private final int[] row = AuraScene.row(seats);

    private AuraCritic(Story story, List<At> at) {
        this.story = story;
        this.at = at;
        start = story.start(BossState.P2_APOLOGY);
        for (int a = 0; a < at.size(); ) {
            int z = a, p = at.get(a).panel;
            while (z < at.size() && at.get(z).panel == p) z++;
            int from = a, to = z;
            Panel k = PANELS.get(p);
            if (k == null) throw new IllegalStateException("no panel " + p + " at " + a);
            takes.add(new Take(from, to, k.name, k.size, t -> shot(t, from, to), t -> k.who, k.tags));
            a = z;
        }
        set.add(new Solid.Box("sand", -30, -1, -22, 30, 0, 22, false));
        set.add(new Solid.Box("stand", -6, 6, 22.6, 6, 7, 24.2, false));
    }

    static int judge(Story story, List<At> at) throws IOException {
        Simulator.Result r = new Simulator(new AuraCritic(story, at)).step(0.5F).noFrames().out(Path.of("build/fight"), "critic_apology").run();
        for (Critic.Severity s : new Critic.Severity[]{Critic.Severity.FAIL, Critic.Severity.WARN}) for (Critic.Finding f : r.critic().of(s)) System.out.println("  " + s + " " + f.line());
        int fails = r.critic().of(Critic.Severity.FAIL).size();
        System.out.printf(Locale.ROOT, "critic: %s, %d failures, %d warnings (build/fight/critic_apology_report.txt)%n", r.passes() ? "PASS" : "FAIL", fails, r.critic().of(Critic.Severity.WARN).size());
        return fails;
    }

    private Shot shot(float t, int from, int to) {
        int a = Mth.clamp((int) Math.floor(t), from, to - 1), b = Math.min(to - 1, a + 1);
        double k = Mth.clamp(t - a, 0, 1);
        At p = at.get(a), q = at.get(b);
        return new Shot(p.eye.lerp(q.eye, k), p.aim.lerp(q.aim, k), (float) Mth.lerp(k, p.fov, q.fov), (float) Mth.lerp(k, p.roll, q.roll), false);
    }

    private Vec3 lerp(float t, java.util.function.Function<At, Vec3> f) {
        int a = Mth.clamp((int) Math.floor(t), 0, at.size() - 1), b = Math.min(at.size() - 1, a + 1);
        if (at.get(a).panel != at.get(b).panel) return f.apply(at.get(a));
        return f.apply(at.get(a)).lerp(f.apply(at.get(b)), t - Math.floor(t));
    }

    private At now(float t) { return at.get(Mth.clamp((int) t, 0, at.size() - 1)); }

    @Override public String name() { return "The aura farm: the guitar, his apology, the rose, the wink, her row, where were we"; }
    @Override public int end() { return at.size(); }
    @Override public List<Take> takes() { return takes; }
    @Override public Solid set() { return set; }

    @Override
    public List<Beat> beats() {
        List<Beat> out = new ArrayList<>();
        // a line is as many beats as it has phrases: it may be cut in the breath between two of them, never in the words
        for (Story.Said s : story.said) {
            VoiceLines.Line l = VoiceLines.line(s.line());
            double on = -1, quiet = 0;
            for (double q = 0; l != null && q <= l.length() + 0.3; q += 0.02) {
                boolean heard = q <= l.length() && l.envAt(q) > 0.12;
                if (heard && on < 0) on = q;
                quiet = heard ? 0 : quiet + 0.02;
                if (on >= 0 && quiet > 0.2) {
                    out.add(new Beat(s.at() + (int) Math.floor(on * 20), Math.max(1, (int) Math.ceil((q - quiet - on) * 20)), Beat.Kind.LINE, "him", s.line()));
                    on = -1;
                }
            }
        }
        out.add(new Beat(start + AuraScene.at("hush"), 8, Beat.Kind.PUNCH, "him", "the fist"));
        out.add(new Beat(start + AuraScene.at("ting"), 8, Beat.Kind.PUNCH, "him", "the wink"));
        return out;
    }

    private static final double HIM = 2.6, FACE = 0.4, FAN = 1.25;

    /** A fan's eyes, over his feet. */
    private static Vec3 eyes(Coliseum.Seat s) { return new Vec3(s.x(), s.y() + 0.95, s.z()); }

    @Override
    public Map<String, Subject> subjects(float t) {
        Map<String, Subject> m = new LinkedHashMap<>();
        At a = now(t);
        m.put("him", Subject.person("him", lerp(t, At::him), lerp(t, At::feet), HIM, a.yaw).head(HIM * FACE).posed(a.pose));
        Coliseum.Seat her = seats.get(row[0]);
        float s = t - start;
        m.put("her", Subject.person("her", eyes(her), new Vec3(her.x(), her.y(), her.z()), FAN, her.yaw()).head(FAN * FACE).posed(new float[]{s * 3}));
        // whoever is on his way down
        double k = Mth.clamp((s - AuraScene.at("fall")) / (AuraScene.at("last") - AuraScene.at("fall")), 0, 1) * (row.length - 1);
        Coliseum.Seat p = seats.get(row[(int) k]), q = seats.get(row[Math.min(row.length - 1, (int) k + 1)]);
        Vec3 e = eyes(p).lerp(eyes(q), k - (int) k);
        m.put("row", Subject.person("row", e, e.add(0, -0.95, 0), FAN, 180).head(FAN * FACE).posed(new float[]{s * 3}));
        Vec3 g = Cast.band.get(0).position();
        m.put("singer", Subject.person("singer", g.add(0, 1.35, 0), g, 1.9, 0).head(0.8).posed(new float[]{t * 3}));
        return m;
    }

    @Override
    public List<Solid.Body> bodies(float t) {
        At a = now(t);
        List<Solid.Body> out = new ArrayList<>();
        out.add(new Solid.Body("him", a.feet, a.yaw, 1.75, 1.4, 0, HIM));
        return out;
    }

    // ------------------------------------------------------------------ its sound, and its own rules

    /** Everything heard but the lines, for the clip: the guitar's passes, the stands' bed, the scene's list, the roars of P2_HYPE (tickHype, client/CrowdSounds). */
    static List<JsonObject> sounds(Story story) {
        List<JsonObject> out = new ArrayList<>();
        int start = story.start(BossState.P2_APOLOGY), hype = story.start(BossState.P2_HYPE), passes = beat("song.passes", 2), end = story.ticks.size();
        for (int i = 0; i < passes; i++) flat(out, (int) Math.round(i * (double) end / passes), "papon:music.song.intro", 0.62F, 1);
        for (int t = 0; t < end; t += 60) flat(out, t, "papon:crowd.ambience", t > start + AuraScene.at("tap1") && t < start + AuraScene.at("all") - 40 || t > start + AuraScene.at("hush") - 40 && t < start + AuraScene.at("shrug") - 20 ? 0.04F : 0.12F, 1);
        for (TruckCues.Cue q : AuraCues.CUES) out.add(FightDraw.cue(start + q.at(), q.sound(), new Vec3(q.x(), q.y(), q.z()), q.volume(), q.pitch()));
        flat(out, 0, "papon:crowd.roar", 0.4F, 1);
        for (int t : new int[]{32, 60, 74, 104, 150}) flat(out, hype + t, "papon:crowd.roar", t == 150 ? 0.9F : 0.45F, 1);
        for (int t = 82; t < 128; t += 19) flat(out, hype + t, "papon:crowd.chant", 0.6F, 1);
        flat(out, hype + 128, "papon:crowd.gasp", 0.6F, 1);
        return out;
    }

    private static void flat(List<JsonObject> out, int at, String sound, float volume, float pitch) {
        JsonObject o = FightDraw.cue(at, sound, Vec3.ZERO, volume, pitch);
        o.addProperty("flat", true);
        out.add(o);
    }

    @Override
    public void check(Critic c) {
        for (Story.Said s : story.said) {
            VoiceLines.Line l = VoiceLines.line(s.line());
            double on = 9;
            for (double q = 0; l != null && q < 3; q += 0.01) if (l.envAt(q) > 0.12) { on = q; break; }
            if (on > 0.5) c.fail("aura.sync", null, s.at(), String.format(Locale.ROOT, "%s: %.2f s of nothing before the word", s.line(), on));
        }
        Set<Integer> cues = new java.util.TreeSet<>();
        for (TruckCues.Cue q : AuraCues.CUES) cues.add(q.at());
        for (String b : new String[]{"rose", "tap1", "tap2", "tap3", "hit1", "hit2", "hit3", "hit4", "wave", "all", "hush", "girl", "sigh", "peek", "bite", "chomp", "clap1", "clap2", "heel1", "heel2", "heel3", "spin", "pose", "brow1", "pull", "kiss", "toss", "fly", "catch", "wink", "ting", "faint", "fall", "last", "topple", "shrug", "turn"})
            if (cues.stream().noneMatch(q -> Math.abs(q - AuraScene.at(b)) <= 9)) c.fail("aura.silence", null, start + AuraScene.at(b), b + " makes no sound");
        // the guitar never stops under it, but nothing may happen in it for longer than two seconds
        List<Integer> heard = new ArrayList<>(cues);
        for (Story.Said s : story.said) for (int i = 0; i <= s.ticks(); i += 5) heard.add(s.at() + i - start);
        java.util.Collections.sort(heard);
        for (int i = 1; i < heard.size(); i++) if (heard.get(i) < beat("apology.end", 0) && heard.get(i) - heard.get(i - 1) > 32) c.fail("aura.silence", null, start + heard.get(i - 1), String.format(Locale.ROOT, "%.1f s with only the guitar", (heard.get(i) - heard.get(i - 1)) / 20.0));
        if (row.length != 8) c.fail("aura.row", null, start, "her row is " + row.length + ", the sounds are for 8");
        for (int t = AuraScene.at("toss"); t < AuraScene.at("shrug"); t++) {
            double[] r = com.groid.papon.client.AuraCrowd.rose(t, seats, row), q = com.groid.papon.client.AuraCrowd.rose(t + 1, seats, row);
            if (r == null || q == null) { c.fail("aura.rose", null, start + t, "the rose is nowhere"); continue; }
            // it never jumps: not into her hands, not out of them
            double far = Math.sqrt((r[0] - q[0]) * (r[0] - q[0]) + (r[1] - q[1]) * (r[1] - q[1]) + (r[2] - q[2]) * (r[2] - q[2]));
            if (far > 1.35 || far > 0.42 && t >= AuraScene.at("catch") && t < AuraScene.at("fall") - 3) c.fail("aura.rose", null, start + t, String.format(Locale.ROOT, "the rose jumps %.2f blocks", far));
        }
    }
}
