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
import com.groid.papon.boss.BossState;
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

/** A scene in the bowl before the engine's critic, from scene 4 on (scene 3 has {@link AuraCritic}): its panels, its sounds, and the rules of this fight (docs/
 *  FIGHT_CUTSCENES_HANDOFF.md, "Every scene from now on"): a line starts within half a second of its sound, nothing happens in silence for two. */
final class SceneCritic implements SimScene {
    /** One tick of it as filmed: the camera, and whoever a shot may be about ({name: eyes, feet, height, yaw}). */
    record At(Vec3 eye, Vec3 aim, float fov, float roll, int panel, Map<String, Who> who, float[] pose) {}

    record Who(Vec3 eyes, Vec3 feet, double tall, float yaw) {}

    /** What a panel is of, how big, and the critic's rules it breaks on purpose. */
    record Panel(String name, Take.Size size, String who, String... tags) {}

    /** A scene: its panels from the first number on, its sounds, its punches {state, beat}, and the stretches that may be quiet. */
    record Spec(String name, int first, List<Panel> panels, Map<BossState, List<TruckCues.Cue>> cues, List<Object[]> punches, Set<BossState> music, Set<String> late) {}

    private final Spec spec;
    private final Story story;
    private final List<At> at;
    private final List<Take> takes = new ArrayList<>();
    private final Solid set = new Solid();

    private SceneCritic(Spec spec, Story story, List<At> at) throws IOException {
        this.spec = spec;
        this.story = story;
        this.at = at;
        for (int a = 0; a < at.size(); ) {
            int z = a, p = at.get(a).panel;
            while (z < at.size() && at.get(z).panel == p) z++;
            int from = a, to = z;
            if (p < spec.first || p >= spec.first + spec.panels.size()) throw new IllegalStateException("no panel " + p + " at " + a);
            Panel k = spec.panels.get(p - spec.first);
            takes.add(new Take(from, to, k.name, k.size, t -> shot(t, from, to), t -> List.of(k.who), Set.of(k.tags)));
            a = z;
        }
        if (spec.name.equals("open")) TruckCritic.blocks(set);
        else set.add(new Solid.Box("sand", -30, -1, -22, 30, 0, 22, false));
    }

    static int judge(Spec spec, Story story, List<At> at) throws IOException {
        String out = "critic_" + spec.name;
        Simulator.Result r = new Simulator(new SceneCritic(spec, story, at)).step(0.5F).noFrames().out(Path.of("build/fight"), out).run();
        for (Critic.Severity s : new Critic.Severity[]{Critic.Severity.FAIL, Critic.Severity.WARN}) for (Critic.Finding f : r.critic().of(s)) System.out.println("  " + s + " " + f.line());
        int fails = r.critic().of(Critic.Severity.FAIL).size();
        System.out.printf(Locale.ROOT, "critic: %s, %d failures, %d warnings (build/fight/%s_report.txt)%n", r.passes() ? "PASS" : "FAIL", fails, r.critic().of(Critic.Severity.WARN).size(), out);
        return fails;
    }

    private Shot shot(float t, int from, int to) {
        int a = Mth.clamp((int) Math.floor(t), from, to - 1), b = Math.min(to - 1, a + 1);
        double k = Mth.clamp(t - a, 0, 1);
        At p = at.get(a), q = at.get(b);
        return new Shot(p.eye.lerp(q.eye, k), p.aim.lerp(q.aim, k), (float) Mth.lerp(k, p.fov, q.fov), (float) Mth.lerp(k, p.roll, q.roll), false);
    }

    @Override public String name() { return spec.name; }
    @Override public int end() { return at.size(); }
    @Override public List<Take> takes() { return takes; }
    @Override public Solid set() { return set; }

    @Override
    public List<Beat> beats() {
        List<Beat> out = new ArrayList<>();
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
        for (Object[] p : spec.punches) out.add(new Beat(story.start((BossState) p[0]) + Story.beat((String) p[1], 0), 8, Beat.Kind.PUNCH, (String) p[2], (String) p[1]));
        return out;
    }

    @Override
    public Map<String, Subject> subjects(float t) {
        int a = Mth.clamp((int) t, 0, at.size() - 1), b = Math.min(at.size() - 1, a + 1);
        if (at.get(a).panel != at.get(b).panel) b = a;
        double k = t - a;
        Map<String, Subject> m = new LinkedHashMap<>();
        for (Map.Entry<String, Who> e : at.get(a).who.entrySet()) {
            Who p = e.getValue(), q = at.get(b).who.getOrDefault(e.getKey(), p);
            m.put(e.getKey(), Subject.person(e.getKey(), p.eyes.lerp(q.eyes, k), p.feet.lerp(q.feet, k), p.tall, p.yaw).head(p.tall * 0.4).posed(e.getKey().equals("him") ? at.get(a).pose : new float[]{t * 3}));
        }
        return m;
    }

    @Override
    public List<Solid.Body> bodies(float t) {
        Who h = at.get(Mth.clamp((int) t, 0, at.size() - 1)).who.get("him");
        int panel = at.get(Mth.clamp((int) t, 0, at.size() - 1)).panel;
        return h == null || com.groid.papon.client.Cinematic.aside(panel) || panel == 284 || panel == 291 || panel == 293 ? List.of() : List.of(new Solid.Body("him", h.feet, h.yaw, 2, 1.6, 0, h.tall));
    }

    // ------------------------------------------------------------------ its sound

    /** Every sound of it, on the scene's own clock. */
    static List<JsonObject> sounds(Spec spec, Story story) {
        List<JsonObject> out = new ArrayList<>();
        spec.cues.forEach((s, l) -> {
            int from = story.start(s);
            if (from >= 0) for (TruckCues.Cue q : l) out.add(FightDraw.cue(from + q.at(), q.sound(), new Vec3(q.x(), q.y(), q.z()), q.volume(), q.pitch()));
        });
        return out;
    }

    static JsonObject flat(int at, String sound, float volume) {
        JsonObject o = FightDraw.cue(at, sound, Vec3.ZERO, volume, 1);
        o.addProperty("flat", true);
        return o;
    }

    @Override
    public void check(Critic c) {
        List<Integer> heard = new ArrayList<>();
        for (Story.Said s : story.said) {
            VoiceLines.Line l = VoiceLines.line(s.line());
            if (s.who().equals("band") || s.who().equals("singer")) { for (int i = 0; i <= s.ticks(); i += 5) heard.add(s.at() + i); continue; }          // (their lines are cut to the word)
            double on = 9;
            for (double q = 0; l != null && q < 3; q += 0.01) if (l.envAt(q) > 0.12) { on = q; break; }
            if (on > 0.5 && !spec.late.contains(s.line())) c.fail("fight.sync", null, s.at(), String.format(Locale.ROOT, "%s: %.2f s of nothing before the word", s.line(), on));
            for (int i = 0; i <= s.ticks(); i += 5) heard.add(s.at() + i);
        }
        // (as long as it lasts, less its tail: a choir of eleven seconds is not one tick of it)
        for (JsonObject o : sounds(spec, story)) for (int i = 0; i <= Math.max(length(o.get("sound").getAsString()) * 14, (length(o.get("sound").getAsString()) - 1) * 20); i += 5) heard.add(Math.min(story.ticks.size(), o.get("at").getAsInt() + i));
        for (int i = 0; i < story.ticks.size(); i += 10) if (spec.music.contains(story.ticks.get(i).state()) || story.ticks.get(i).state() == BossState.P4_HONOR && story.ticks.get(i).t() >= com.groid.papon.boss.GuardianScene.at("song")) heard.add(i);
        // (scene 7: everything stops, and there is nothing to be heard in the world)
        if (story.start(BossState.P5_THRONE) >= 0) for (int i = com.groid.papon.boss.DeathScene.at("still"); i <= com.groid.papon.boss.DeathScene.at("heads"); i += 5) heard.add(story.start(BossState.P5_THRONE) + i);
        heard.add(0);
        heard.add(story.ticks.size());
        java.util.Collections.sort(heard);
        for (int i = 1; i < heard.size(); i++) if (heard.get(i) - heard.get(i - 1) > 40) System.out.println("  ! silent from " + heard.get(i - 1) + " (" + story.ticks.get(Math.min(heard.get(i - 1), story.ticks.size() - 1)).state() + " " + story.ticks.get(Math.min(heard.get(i - 1), story.ticks.size() - 1)).t() + ")");
        // (scene 5 is quiet on purpose: the user, "way too many unnecessary sfx")
        if (!spec.name.equals("tale")) for (int i = 1; i < heard.size(); i++) if (heard.get(i) - heard.get(i - 1) > 40) c.fail("fight.silence", null, heard.get(i - 1), String.format(Locale.ROOT, "%.1f s with nothing heard", (heard.get(i) - heard.get(i - 1)) / 20F));
    }

    private static final java.util.Map<String, Double> LENGTHS = new java.util.HashMap<>();

    /** How long a sound of ours is, seconds (its .ogg's last page says); the game's own: 0. */
    private static double length(String id) {
        return LENGTHS.computeIfAbsent(id, k -> {
            if (!k.startsWith("papon:")) return 0.0;
            try {
                java.nio.file.Path root = java.nio.file.Path.of("src/main/resources/assets/papon");
                com.google.gson.JsonElement e = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(root.resolve("sounds.json"))).getAsJsonObject().getAsJsonObject(k.substring(6)).getAsJsonArray("sounds").get(0);
                String name = e.isJsonObject() ? e.getAsJsonObject().get("name").getAsString() : e.getAsString();
                java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(java.nio.file.Files.readAllBytes(root.resolve("sounds/" + name.substring(name.indexOf(':') + 1) + ".ogg"))).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                int last = b.limit() - 14;
                while (last > 0 && b.getInt(last) != 0x5367674F) last--;
                return b.getLong(last + 6) / (double) b.getInt(40);
            } catch (Exception e) { return 0.0; }
        });
    }
}
