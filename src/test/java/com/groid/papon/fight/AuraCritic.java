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

/** Scene 3 before the engine's critic, as {@link TruckCritic} the entrance: the guitar, his apology, the whole house, one girl, "where were we?". Its own checks:
 *  every beat of it is heard, the stadium is never quiet, the singer is singing when it is his shot, and the rose is never lost. */
final class AuraCritic implements SimScene {
    record At(Vec3 eye, Vec3 aim, float fov, float roll, int panel, Vec3 him, Vec3 feet, float yaw, float[] pose) {}

    private record Panel(String name, Take.Size size, List<String> who, Set<String> tags) {}

    private static final Map<Integer, Panel> PANELS = new LinkedHashMap<>();
    static {
        PANELS.put(40, new Panel("guitar", Take.Size.CLOSE, List.of("singer"), Set.of("break:comp.frame", "dominant")));       // (as it was: the band's own shot)
        // (poor: in the breath after "amigo", three ticks of it, too short for the rule to see)
        Object[][] l = {{"over", Take.Size.FULL, "him", "establishing"}, {"bow", Take.Size.MEDIUM, "him"}, {"poor", Take.Size.FULL, "him", "break:edit.line_cut"}, {"guest", Take.Size.MEDIUM, "him"}, {"breath", Take.Size.WIDE, "him", "establishing", "break:edit.length"},
                {"drop", Take.Size.FULL, "him", "dominant", "break:cam.speed", "break:cam.jerk", "dutch"}, {"singer", Take.Size.CLOSE, "singer"}, {"ear", Take.Size.FULL, "him"}, {"love", Take.Size.CLOSE, "him"},
                {"circle", Take.Size.FULL, "him", "break:cam.speed", "break:cam.jerk"}, {"sea", Take.Size.WIDE, "him", "dominant", "break:cam.speed", "break:cam.jerk"}, {"ole", Take.Size.FULL, "him", "dutch", "break:cam.speed", "break:cam.jerk"},
                {"band", Take.Size.FULL, "singer", "dominant"}, {"gather", Take.Size.CLOSE, "him"}, {"wild", Take.Size.FULL, "him", "dutch", "dominant", "break:cam.speed", "break:cam.jerk", "break:edit.line_cut"},
                {"girl", Take.Size.MEDIUM, "her"}, {"smirk", Take.Size.CLOSE, "him"}, {"spin", Take.Size.FULL, "him"}, {"wink", Take.Size.CLOSE, "him"}, {"toss", Take.Size.FULL, "him", "break:edit.length"},
                {"fly", Take.Size.WIDE, "her", "dominant", "break:cam.speed", "break:cam.jerk", "break:comp.frame", "break:edit.length"}, {"hers", Take.Size.MEDIUM, "her"}, {"where", Take.Size.CLOSE, "him"}, {"stance", Take.Size.FULL, "him"}};
        for (int i = 0; i < l.length; i++) PANELS.put(41 + i, new Panel((String) l[i][0], (Take.Size) l[i][1], List.of((String) l[i][2]), java.util.Arrays.stream(l[i], 3, l[i].length).map(String::valueOf).collect(java.util.stream.Collectors.toSet())));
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

    @Override public String name() { return "Scene 3: the guitar, his apology, the whole house, one girl, where were we"; }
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
        out.add(new Beat(start + AuraScene.at("drop"), 8, Beat.Kind.PUNCH, "him", "the first trumpet"));
        out.add(new Beat(start + AuraScene.at("boom"), 8, Beat.Kind.PUNCH, "him", "WILD"));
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

    /** Everything heard but the lines and the stadium, for the clip: the song as SongPlayer plays it (its parts cut short and all), the scene's list. */
    static List<JsonObject> sounds(Story story) {
        List<JsonObject> out = new ArrayList<>();
        int start = story.start(BossState.P2_APOLOGY);
        List<com.groid.papon.boss.Song.Part> parts = com.groid.papon.boss.Song.get().opening();
        for (com.groid.papon.boss.Song.Part p : parts) {
            JsonObject o = FightDraw.cue((int) Math.round(p.at()), "papon:" + com.groid.papon.boss.Song.get().sounds + p.segment().id(), Vec3.ZERO, 0.8F, 1);
            o.addProperty("flat", true);
            o.addProperty("music", true);
            o.addProperty("pre", p.segment().pre());
            if (p.length() < p.segment().length() * 20 - 1) o.addProperty("until", p.at() + p.length());
            out.add(o);
        }
        for (TruckCues.Cue q : AuraCues.CUES) out.add(FightDraw.cue(start + q.at(), q.sound(), new Vec3(q.x(), q.y(), q.z()), q.volume(), q.pitch()));
        return out;
    }

    /** The stadium, tick by tick, as client/CrowdSounds has it. */
    static com.google.gson.JsonArray beds(Story story) {
        com.google.gson.JsonArray out = new com.google.gson.JsonArray();
        for (int which = 0; which < 2; which++) {
            JsonObject o = new JsonObject();
            com.google.gson.JsonArray l = new com.google.gson.JsonArray();
            for (int i = 0; i < story.ticks.size(); i++) {
                boolean talking = false;
                for (Story.Said s : story.said) talking |= i >= s.at() && i < s.at() + s.ticks();
                l.add(com.groid.papon.client.CrowdSounds.stadium(which, AuraScene.noise(story.ticks.get(i).state(), story.ticks.get(i).t()), talking ? 0 : 1));
            }
            o.addProperty("sound", which == 0 ? "papon:crowd.ambience" : "papon:crowd.frenzy");
            o.add("level", l);
            out.add(o);
        }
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
        for (String b : new String[]{"drop", "ear", "circle", "sea", "ole", "gather", "boom", "solo", "smirk", "spin", "land", "ting", "take", "toss", "near", "catch", "faint", "where"})
            if (cues.stream().noneMatch(q -> Math.abs(q - AuraScene.at(b)) <= 9)) c.fail("aura.silence", null, start + AuraScene.at(b), b + " makes no sound");
        // nothing may happen in it for longer than two seconds
        List<Integer> heard = new ArrayList<>(cues);
        for (Story.Said s : story.said) for (int i = 0; i <= s.ticks(); i += 5) heard.add(s.at() + i - start);
        java.util.Collections.sort(heard);
        for (int i = 1; i < heard.size(); i++) if (heard.get(i) < AuraScene.at("fight") && heard.get(i) - heard.get(i - 1) > 32) c.fail("aura.silence", null, start + heard.get(i - 1), String.format(Locale.ROOT, "%.1f s with nothing in it", (heard.get(i) - heard.get(i - 1)) / 20.0));
        // a full house, and it never goes away
        for (int i = 0; i < story.ticks.size(); i++) if (AuraScene.noise(story.ticks.get(i).state(), story.ticks.get(i).t()) < 0.5F) { c.fail("aura.stadium", null, i, "the stadium is not there"); break; }
        // the song, as it is laid under it: his first word is the fight's; and the singer is singing while we look at him, all of them at it when it is their shot
        com.groid.papon.boss.Song song = com.groid.papon.boss.Song.get();
        List<com.groid.papon.boss.Song.Part> parts = song.opening();
        if (Math.abs(parts.get(parts.size() - 1).at() - start - AuraScene.at("fight")) > 1.5) c.fail("aura.song", null, start + AuraScene.at("fight"), "the first verse is at " + parts.get(parts.size() - 1).at());
        for (int p : new int[]{47, 53}) {
            int n = 0, sung = 0, horns = 0, bows = 0;
            for (int i = 0; i < at.size(); i++) if (at.get(i).panel == p) {
                com.groid.papon.boss.Song.Part on = parts.get(0);
                for (com.groid.papon.boss.Song.Part q : parts) if (q.at() <= i) on = q;
                double t = on.segment().start() + (i - on.at()) / 20;
                n++;
                if (song.voiceAt(t) > 0.06F) sung++;
                if (song.hornAt(t) > 0.5F) horns++;
                if (song.fiddleAt(t) > 0.5F) bows++;
            }
            if (sung < n * 0.6 || p == 53 && (horns < n * 0.6 || bows < n * 0.6)) c.fail("aura.band", null, start, String.format(Locale.ROOT, "shot %d: of %d ticks the singer sings %d, the trumpets play %d, the violins %d", p, n, sung, horns, bows));
        }
        for (int t = AuraScene.at("toss"); t < AuraScene.at("fight") - 1; t++) {
            double[] r = com.groid.papon.client.AuraCrowd.rose(t, seats, row), q = com.groid.papon.client.AuraCrowd.rose(t + 1, seats, row);
            if (r == null || q == null) { c.fail("aura.rose", null, start + t, "the rose is nowhere"); continue; }
            // it never jumps: not into her hands, not out of them
            double far = Math.sqrt((r[0] - q[0]) * (r[0] - q[0]) + (r[1] - q[1]) * (r[1] - q[1]) + (r[2] - q[2]) * (r[2] - q[2]));
            if (far > 1.8 || far > 0.42 && t >= AuraScene.at("catch")) c.fail("aura.rose", null, start + t, String.format(Locale.ROOT, "the rose jumps %.2f blocks", far));
        }
    }
}
