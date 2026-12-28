package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.cine.client.Shot;
import com.groid.cine.sim.Beat;
import com.groid.cine.sim.Critic;
import com.groid.cine.sim.SimScene;
import com.groid.cine.sim.Simulator;
import com.groid.cine.sim.Solid;
import com.groid.cine.sim.Subject;
import com.groid.cine.sim.Take;
import com.groid.papon.boss.TruckCues;
import com.groid.papon.boss.VoiceLines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.groid.papon.fight.Story.beat;

/**
 * The unmasking at the truck before the engine's critic (../CinematicEngine/docs/DIRECTING.md), as the finale is (finale/FinaleScene): the camera the game
 * films with, everyone where their posed rigs put them, the truck's blocks. Its own checks beside it: the coupon hangs in front of him and never in him,
 * every line and its sound start on the cut or the beat, and nothing goes silent or moves without a sound. build/fight/critic_report.txt.
 */
final class TruckCritic implements SimScene {
    /** Everything known of a tick: the camera, the panel, his eyes and the little one's, the coupon's middle, their pose signatures. */
    record At(Vec3 eye, Vec3 aim, float fov, float roll, int panel, Vec3 him, Vec3 feet, Vec3 small, Vec3 smallFeet, Vec3 coupon, float couponSize, float[] pose, float[] smallPose, float smallYaw) {}

    /** What each panel means to be: its size, who it must show (the first is its subject), what it breaks on purpose. */
    private record Panel(String name, Take.Size size, List<String> who, Set<String> tags) {}

    private static final Map<Integer, Panel> PANELS = new LinkedHashMap<>();
    static {
        PANELS.put(1, new Panel("open", Take.Size.FULL, List.of("him", "small"), Set.of("establishing", "dominant")));
        PANELS.put(18, new Panel("offer", Take.Size.CLOSE, List.of("small", "coupon"), Set.of()));
        PANELS.put(17, new Panel("give", Take.Size.MEDIUM, List.of("him", "small", "coupon"), Set.of("dominant")));
        PANELS.put(2, new Panel("read", Take.Size.MEDIUM, List.of("him", "coupon"), Set.of()));
        PANELS.put(3, new Panel("drop", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(5, new Panel("lean", Take.Size.MEDIUM, List.of("him", "small"), Set.of("dominant")));
        PANELS.put(6, new Panel("point", Take.Size.MEDIUM, List.of("small", "you"), Set.of("dominant")));
        PANELS.put(7, new Panel("line", Take.Size.WIDE, List.of("you", "small"), Set.of("see:him", "dominant")));
        PANELS.put(8, new Panel("eyes", Take.Size.EXTREME, List.of("him"), Set.of()));
        PANELS.put(9, new Panel("fraud", Take.Size.CLOSE, List.of("him"), Set.of("dutch", "break:cam.speed", "break:cam.jerk")));
        PANELS.put(10, new Panel("rip", Take.Size.MEDIUM, List.of("him"), Set.of("dutch")));
        PANELS.put(11, new Panel("counter", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(12, new Panel("tilt", Take.Size.CLOSE, List.of("small", "you"), Set.of("see:him", "dominant")));
        PANELS.put(13, new Panel("frozen", Take.Size.MEDIUM, List.of("him"), Set.of("break:act.statue", "locked")));       // the joke: he does not move at all
        PANELS.put(14, new Panel("yes", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(15, new Panel("manager", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(16, new Panel("leap", Take.Size.MEDIUM, List.of("him"), Set.of("dutch", "break:cont.jump")));
        // the tequila
        PANELS.put(21, new Panel("road.out", Take.Size.CLOSE, List.of("him"), Set.of("dutch", "establishing")));
        PANELS.put(22, new Panel("road.offer", Take.Size.FULL, List.of("him", "you"), Set.of("dominant")));
        PANELS.put(23, new Panel("road.you", Take.Size.MEDIUM, List.of("you"), Set.of()));
        PANELS.put(24, new Panel("road.eyes", Take.Size.EXTREME, List.of("him"), Set.of()));
        PANELS.put(25, new Panel("road.clap", Take.Size.CLOSE, List.of("him"), Set.of("dutch")));
        PANELS.put(26, new Panel("road.drink", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(27, new Panel("road.through", Take.Size.CLOSE, List.of("him"), Set.of("dutch")));
        PANELS.put(28, new Panel("road.empty", Take.Size.MEDIUM, List.of("him"), Set.of()));
        PANELS.put(29, new Panel("road.dizzy", Take.Size.FULL, List.of("you"), Set.of("dutch", "break:cam.speed", "break:cam.jerk")));
        PANELS.put(30, new Panel("road.wrong", Take.Size.MEDIUM, List.of("him", "you"), Set.of("dominant")));
        PANELS.put(31, new Panel("road.look", Take.Size.CLOSE, List.of("him"), Set.of()));
        PANELS.put(33, new Panel("road.roar", Take.Size.CLOSE, List.of("him"), Set.of("dutch", "break:cam.speed", "break:cam.jerk")));
        PANELS.put(-2, new Panel("road.weak", Take.Size.MEDIUM, List.of("him"), Set.of("dutch", "break:edit.length")));
        PANELS.put(-3, new Panel("road.smirk", Take.Size.CLOSE, List.of("him"), Set.of("dutch")));
    }

    private final List<At> at;
    private final List<Take> takes = new ArrayList<>();
    private final Solid set = new Solid();
    private final Story story;

    private TruckCritic(Story story, List<At> at) throws IOException {
        this.story = story;
        this.at = at;
        for (int a = 0; a < at.size(); ) {
            int z = a, p = at.get(a).panel;
            while (z < at.size() && at.get(z).panel == p) z++;
            int from = a, to = z;
            Panel k = PANELS.get(p);
            takes.add(new Take(from, to, k.name, k.size, t -> shot(t, from, to), t -> k.who, k.tags));
            a = z;
        }
        blocks(set);
    }

    /** The truck, block by block. */
    static void blocks(Solid set) throws IOException {
        JsonObject o = JsonParser.parseString(Files.readString(Path.of("build/fight/set_truck.json"))).getAsJsonObject();
        JsonArray b = o.getAsJsonArray("blocks"), pal = o.getAsJsonArray("palette");
        for (int i = 0; i < b.size(); i += 4) {
            String n = pal.get(b.get(i + 3).getAsInt()).getAsString();
            if (n.contains("air") || n.contains("carpet") || n.contains("sign") || n.contains("lantern{") || n.contains("bars")) continue;
            double x = b.get(i).getAsInt() - 4.5, y = b.get(i + 1).getAsInt(), z = b.get(i + 2).getAsInt() - 7.5;
            set.add(new Solid.Box("block " + n.replaceAll("minecraft:|\\{.*", ""), x, y, z, x + 1, y + (n.contains("slab") ? 0.5 : 1), z + 1, n.contains("glass")));
        }
    }

    /** Runs it; the number of failures. */
    static int judge(Story story, List<At> at) throws IOException {
        Simulator.Result r = new Simulator(new TruckCritic(story, at)).step(0.5F).noFrames().out(Path.of("build/fight"), "critic").run();
        for (Critic.Severity s : new Critic.Severity[]{Critic.Severity.FAIL, Critic.Severity.WARN}) for (Critic.Finding f : r.critic().of(s)) System.out.println("  " + s + " " + f.line());
        int fails = r.critic().of(Critic.Severity.FAIL).size();
        System.out.printf(Locale.ROOT, "critic: %s, %d failures, %d warnings (build/fight/critic_report.txt)%n", r.passes() ? "PASS" : "FAIL", fails, r.critic().of(Critic.Severity.WARN).size());
        return fails;
    }

    private Shot shot(float t, int from, int to) {
        // between ticks within its own take, as the game's partial ticks do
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

    /** Out in the road: the tequila's half (panels 21 on). */
    private boolean road(float t) { return now(t).panel >= 21; }

    /** A beat of the tequila's on the whole entrance's clock. */
    private int road(String beat) { return story.start(com.groid.papon.boss.BossState.CHUG) + beat("tequila." + beat, 0); }

    private Vec3 you(float t) { return road(t) ? new Vec3(1.2, 0, 2.4) : story.you; }

    @Override public String name() { return "His entrance: the unmasking, the leap, the tequila, the roar"; }

    @Override public int end() { return at.size(); }

    @Override public List<Take> takes() { return takes; }

    @Override public Solid set() { return set; }

    @Override
    public List<Beat> beats() {
        List<Beat> out = new ArrayList<>();
        for (Story.Said s : story.said) out.add(new Beat(s.at(), s.ticks(), Beat.Kind.LINE, s.who().equals("him") ? "him" : "small", s.line()));
        out.add(new Beat(road("salud"), 10, Beat.Kind.PUNCH, "him", "clap"));
        out.add(new Beat(beat("truck.chef", 0), 10, Beat.Kind.PUNCH, "small", "chef?"));
        return out;
    }

    private static final double HIM = 2.4, SMALL = 1.6, FACE = 0.4;

    @Override
    public Map<String, Subject> subjects(float t) {
        Map<String, Subject> m = new LinkedHashMap<>();
        At a = now(t);
        m.put("him", Subject.person("him", lerp(t, At::him), lerp(t, At::feet), HIM, road(t) ? 180 : 0).head(HIM * FACE).posed(a.pose));
        m.put("small", Subject.person("small", lerp(t, At::small), lerp(t, At::smallFeet), SMALL, a.smallYaw).head(SMALL * FACE).posed(a.smallPose));
        m.put("you", Subject.person("you", you(t).add(0, 1.62, 0), you(t), 1.8, road(t) ? 0 : 180));
        Subject c = Subject.object("coupon", lerp(t, At::coupon), 0.7);
        m.put("coupon", a.couponSize > 0.5F ? c : c.hidden());
        return m;
    }

    @Override
    public List<Solid.Body> bodies(float t) {
        At a = now(t);
        List<Solid.Body> out = new ArrayList<>();
        // (over his eyes there is only his head's top: a box as deep as he is would swallow the coupon)
        if (a.panel != 12 && a.panel != 29) out.add(new Solid.Body("him", a.feet, 0, 1.7, 1.2, 0, HIM));
        if (Set.of(1, 18, 17, 2, 5, 6, 7, 12, 16, 22, 23, 29, 30, 31, 33).contains(a.panel)) out.add(new Solid.Body("small", a.smallFeet, a.smallYaw, 1.0, 0.8, 0, SMALL));
        if (Set.of(1, 6, 7, 12, 16, 22, 23, 29, 30).contains(a.panel)) out.add(new Solid.Body("you", you(t), 180, 0.6, 0.4, 0, 1.8));
        return out;
    }

    // ------------------------------------------------------------------ its own rules

    /** How far in front of his face the coupon may hang (blocks). */
    private static final double NEAR = 0.3, FAR = 1.6;

    @Override
    public void check(Critic c) {
        VoiceLines.Line cheers = VoiceLines.line("salud");
        double word = 0;
        while (word < 1 && cheers.envAt(word) <= 0.12) word += 0.01;
        if (Math.abs(road("cheers") + word * 20 - road("salud")) > 1.5) c.fail("truck.sync", null, road("salud"), "the glasses do not break on the word");
        int take = beat("truck.take", 0), lean = beat("truck.lean", 0), out = beat("truck.out", 0), rip = beat("truck.rip", 0);
        for (int t = out + 1; t < rip; t++) if (at.get(t).couponSize < 0.5F) c.fail("truck.coupon", null, t, "the coupon is not there");
        for (int t = take; t < lean; t++) {
            Vec3 d = at.get(t).coupon.subtract(at.get(t).him);
            if (d.z < NEAR || d.z > FAR || Math.abs(d.x) > 0.6) c.fail("truck.coupon", null, t, String.format(Locale.ROOT, "not in front of his face (%.2f to the side, %.2f ahead)", d.x, d.z));
        }
        for (int t = out + 4; t < at.size() && t < rip; t++) for (Solid.Body b : bodies(t))
            if (b.inside(at.get(t).coupon, 0)) c.fail("truck.coupon", null, t, "inside " + b.who());
        // a line starts in its first tenth of a second: his mouth, the cut and the word together
        for (Story.Said s : story.said) {
            if (s.line().equals("salud")) continue;             // (breathes in first: judged above)
            VoiceLines.Line l = VoiceLines.line(s.line());
            double on = 9;
            for (double q = 0; l != null && q < 3; q += 0.01) if (l.envAt(q) > 0.12) { on = q; break; }
            if (on > 0.1) c.fail("truck.sync", null, s.at(), String.format(Locale.ROOT, "%s: %.2f s of nothing before the word", s.line(), on));
        }
        if (beat("truck.fraud", -1) != takes.stream().filter(k -> k.name().equals("fraud")).findFirst().orElseThrow().from()) c.fail("truck.sync", null, 0, "the cut to FRAUD is not on the word");
        int road = story.start(com.groid.papon.boss.BossState.CHUG);
        Map<String, Integer> beats = new LinkedHashMap<>();
        for (String b : new String[]{"dig", "out", "give", "take", "half", "blank", "lean", "turn", "point", "line", "fraud", "rip", "counter", "who", "tilt", "frozen", "down", "up", "end"}) beats.put("truck." + b, beat("truck." + b, 0));
        for (String b : new String[]{"reach", "out", "offer", "hold", "you", "eyes", "wide", "salud", "bottle", "up", "drip", "toss", "dizzy", "crash", "wrong", "lives", "look", "end"}) beats.put("tequila." + b, road(b));
        List<Integer> cues = new ArrayList<>(TruckCues.CUES.stream().map(TruckCues.Cue::at).toList());
        cues.add(story.start(com.groid.papon.boss.BossState.WEAK) + com.groid.papon.boss.PaponBossEntity.WEAK_PULSE);
        for (TruckCues.Cue q : com.groid.papon.boss.TequilaCues.CUES) cues.add(road + q.at());
        // never dull: something is heard at least every second and a half, straight through the join, and everything that happens is heard within its first ticks
        List<Integer> heard = new ArrayList<>(cues);
        for (Story.Said s : story.said) for (int i = 0; i <= s.ticks(); i += 5) heard.add(s.at() + i);
        heard.add(road("end") + 26);              // (the roar rings on, two seconds of it)
        java.util.Collections.sort(heard);
        for (int i = 1; i < heard.size(); i++) if (heard.get(i) - heard.get(i - 1) > 30) c.fail("truck.silence", null, heard.get(i - 1), String.format(Locale.ROOT, "%.1f s with no sound at all", (heard.get(i) - heard.get(i - 1)) / 20.0));
        beats.forEach((b, t) -> { if (cues.stream().noneMatch(q -> Math.abs(q - t) <= 9)) c.fail("truck.silence", null, t, b + " makes no sound"); });
        // the join: he comes round from exactly where the leap put him down
        if (at.get(road).feet.distanceTo(at.get(road - 1).feet) > 0.3) c.fail("truck.join", null, road, "he is somewhere else after the leap");
    }
}
