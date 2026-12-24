package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.cine.client.Shot;
import com.groid.cine.sim.Beat;
import com.groid.cine.sim.geo.GeoSim;
import com.groid.cine.sim.geo.PoseTrack;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.Marks;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.SerpentPath;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.client.BossFace;
import com.groid.papon.client.BossModel;
import com.groid.papon.client.ColiseumCrowdRenderer;
import com.groid.papon.client.SerpentModel;
import com.groid.papon.client.fight.Film;
import com.groid.papon.client.fight.Stage;
import com.groid.papon.client.fight.Take;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import static com.groid.papon.boss.BossState.*;
import static com.groid.papon.fight.FightSim.beat;

/**
 * The fight's cutscenes as pictures, with no game: for chosen ticks of a scene everything tools/fight_draw.py needs to draw them. The camera and
 * its grade are the game's own film (Film.at), he is posed by GeckoLib with his form's wings and crown, his arms on a guitar, his props and his
 * face by the game's own code (BossModel.offline, BossFace.offline: his mouth on his recorded lines), the band by the clips of its states, the
 * stands by the crowd renderer's poses. Out, in build/fight/draw: {@code <scene>.json}, {@code <scene>_poses.bin/json}, {@code <scene>_geo.bin}.
 * <pre>
 *   scene                       three pictures a take
 *   scene:P4_IGNIS,P4_BOW       ...of some states; scene:P4_IGNIS.throw of one take
 *   scene:P4_IGNIS.throw@100-140   every tick of a stretch (its own state's clock), for a clip; @100 one tick, @100-140/4 every fourth
 * </pre>
 */
final class FightDraw {
    private static final float[] AT = {0.1F, 0.5F, 0.9F};
    private static final Path DIR = Path.of("build/fight/draw");
    /** For tools/fight_bodies.py: every tick of a scene, poses and places only, in files of its own. */
    private static final boolean BODIES = System.getenv("SIM_BODIES") != null;

    private final FightSim sim;
    private final String scene;
    private final List<BandCue> band = new ArrayList<>();

    private FightDraw(String scene) throws IOException {
        this.scene = scene;
        this.sim = new FightSim(scene);
        if (!sim.parts.get(0).stages().get(0).band().isEmpty()) rehearse();
    }

    static void main(String[] args) throws Exception {
        Files.createDirectories(DIR);
        for (String a : args.length > 0 ? List.of(args) : FightSim.SCENES.keySet()) {
            // one after another: his face keeps its state in one place
            long at = System.nanoTime();
            String s = a.contains(":") ? a.substring(0, a.indexOf(':')) : a;
            FightDraw d = new FightDraw(s);
            int n = d.write(a.contains(":") ? a.substring(a.indexOf(':') + 1) : BODIES ? "@0-99999" : "");
            System.out.printf(Locale.ROOT, "%-18s %d pictures posed, %.1f s%n", a, n, (System.nanoTime() - at) / 1e9);
        }
    }

    // ------------------------------------------------------------------ which ticks

    private record Pick(FightSim.Part part, int tick, String take, int of) {
        int time() { return part.at() + tick - part.from(); }
    }

    private List<Pick> picks(String wants) {
        List<Pick> out = new ArrayList<>();
        for (String w : wants.split(",", -1)) out.addAll(pick(w));
        return out;
    }

    private List<Pick> pick(String want) {
        String only = want, range = null;
        if (want.contains("@")) {
            only = want.substring(0, want.indexOf('@'));
            range = want.substring(want.indexOf('@') + 1);
        }
        String key = only.contains(".") ? only.substring(0, only.indexOf('.')) : only, take = only.contains(".") ? only.substring(only.indexOf('.') + 1) : "";
        List<Pick> out = new ArrayList<>();
        for (FightSim.Part p : sim.parts) {
            if (!key.isEmpty() && !p.key().equals(key)) continue;
            int from = p.from(), end = from + p.length();
            if (range != null) {
                int step = range.contains("/") ? Integer.parseInt(range.substring(range.indexOf('/') + 1)) : 1;
                String[] r = range.replaceAll("/.*", "").split("-");
                for (int t = Math.max(from, Integer.parseInt(r[0])); t <= Integer.parseInt(r[r.length - 1]) && t < end; t += step) {
                    Take k = p.film().on(t);
                    out.add(new Pick(p, t, k == null ? "" : k.name, 0));
                }
                continue;
            }
            for (Take k : p.film().takes) {
                float a = Math.max(k.from, from), b = Math.min(k.to, end);
                if (b <= a || k.to <= k.from || !take.isEmpty() && !k.name.equals(take)) continue;
                TreeSet<Integer> ticks = new TreeSet<>();
                for (float u : AT) ticks.add(Mth.clamp((int) (a + (b - a) * u), from, end - 1));
                int i = 0;
                for (int t : ticks) out.add(new Pick(p, t, k.name, i++));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the scene's light, its stands

    private float night(BossState s, float t) {
        return switch (s) {
            case P2_ARRIVE -> t < beat("arrive.lights", 48) ? 0.92F : 0;
            case P3_RETURN -> 0.35F * Mth.clamp(t / Math.max(1, Marks.length(P3_RETURN)), 0, 1);
            case P3_BLACKOUT -> Math.min(1, 0.6F + t / 16 * 0.4F);
            case P3_SERENADE -> Math.max(0.85F, 1 - t / 120 * 0.15F);
            case P3_ASCEND, P3_POWER, P3_VERDICT, P3_TOSS, P3_FELT, P3_TO_CAR -> 0.85F;
            case P3_CRUSH -> Math.max(0.3F, 0.85F - 0.02F * t);
            case P3_SHOWCAR, P3_GO -> 0.3F;
            case P3_DANCE -> Math.max(0, 0.3F - t * 0.05F);
            case P4_THRONE -> {
                int moon = beat("p4.moon", 400), lit = beat("p4.moonlit", 560);
                double d = Mth.clamp((t - moon - 16) / (double) Math.max(1, lit - moon - 16), 0, 1);
                yield t < moon ? 0 : t >= lit ? 0.92F : (float) (0.7 * d * d * (3 - 2 * d));
            }
            case P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS, P4_GOODTIME, P4_RAGE, DEATH -> 0.92F;
            default -> 0;
        };
    }

    private float fog(BossState s, float t) {
        int moon = beat("p4.moon", 400);
        double k = s == P4_THRONE ? Mth.clamp((t - moon) / 100.0, 0, 1) : s == P4_BRETHREN || s == P4_SOULS ? 1 : 0;
        return (float) (k * k * (3 - 2 * k));
    }

    private int moon(BossState s, float t) {
        return s == P4_THRONE ? t < beat("p4.moon", 400) ? 0 : t < beat("p4.moonlit", 560) ? 1 : 2
                : s == P4_BRETHREN || s == P4_SOULS || s == P4_HALFBAKED || sim.form(s, t) == 4 ? 2 : 0;
    }

    private boolean spot(BossState s, float t) {
        return s == P3_BLACKOUT ? t >= 30 : s.name().startsWith("P3_") && s.ordinal() >= P3_SERENADE.ordinal() && s != P3_RETURN && s != P3_DANCE && s != P3_KNOCKBACK && s != P3_GLARE && s != P3_STALK
                && s != P3_SNATCH && sim.scene().indexOf(s.name()) > sim.scene().indexOf("P3_BLACKOUT");
    }

    /** What the stands do (crowdMood, crowdReact in PaponBossEntity): {state, tick or beat, mood, ticks (0: until the next)}. */
    private static final Object[][] MOODS = {
            {"P2_ARRIVE", 0, CrowdMood.HUSH, 0}, {"P2_ARRIVE", "arrive.lights", CrowdMood.CHEER, 0}, {"P2_ARRIVE", "arrive.lights", CrowdMood.ROAR, 60}, {"P2_ARRIVE", "arrive.hush", CrowdMood.HUSH, 0},
            {"P2_WAKE", 14, CrowdMood.GASP, 18}, {"P2_WAKE", 33, CrowdMood.ROAR, 30}, {"P2_KICK", "kick.boot", CrowdMood.ROAR, 25}, {"P2_COUNT", 36, CrowdMood.CLAP, 0},
            {"P2_SHOWTIME", 0, CrowdMood.CHEER, 0}, {"P2_SHOWTIME", 1, CrowdMood.ROAR, 70}, {"P2_APOLOGY", 2, CrowdMood.SWOON, 90}, {"P2_APOLOGY", 100, CrowdMood.CLAP, 0},
            {"P2_RESUME", 10, CrowdMood.CHANT, 50}, {"P2_RESUME", 128, CrowdMood.GASP, 10}, {"P2_HYPE", 0, CrowdMood.FIESTA, 0},
            {"P3_KNOCKBACK", 0, CrowdMood.CHEER, 0}, {"P3_KNOCKBACK", 1, CrowdMood.GASP, 30}, {"P3_KNOCKBACK", 34, CrowdMood.HUSH, 0}, {"P3_SNATCH", 20, CrowdMood.GASP, 30},
            {"P3_SERENADE", 2, CrowdMood.LIGHTERS, 0}, {"P3_ASCEND", 1, CrowdMood.GASP, 60}, {"P3_ASCEND", "ascend.burst", CrowdMood.GASP, 40}, {"P3_ASCEND", "ascend.god", CrowdMood.ROAR, 50},
            {"P3_POWER", 4, CrowdMood.SWOON, 60}, {"P3_VERDICT", 0, CrowdMood.HUSH, 0}, {"P3_VERDICT", "verdict.end", CrowdMood.ROAR, 40}, {"P3_TOSS", "toss.catch", CrowdMood.HUSH, 0},
            {"P3_SHOWCAR", 10, CrowdMood.ROAR, 50}, {"P3_GO", 1, CrowdMood.HUSH, 0}, {"P3_GO", 60, CrowdMood.CHEER, 0}, {"P3_DANCE", 20, CrowdMood.ROAR, 70},
            {"P4_FALL", 0, CrowdMood.HUSH, 0}, {"P4_FALL", 0, CrowdMood.GASP, 40}, {"P4_IGNIS", "p4.throw", CrowdMood.GASP, 30}, {"P4_THRONE", "p4.moonlit", CrowdMood.GASP, 40}, {"P4_HALFBAKED", 200, CrowdMood.FIESTA, 0},
            {"P4_BOW", 0, CrowdMood.FIESTA, 0}, {"P4_BOW", 60, CrowdMood.GASP, 40}, {"P4_SERPENTS", 30, CrowdMood.GASP, 60}, {"P4_HONOR", 1, CrowdMood.HUSH, 0}, {"P4_MUCHACHAS", 0, CrowdMood.CHEER, 0},
            {"P4_GOODTIME", 30, CrowdMood.FIESTA, 0}, {"P4_RAGE", 0, CrowdMood.FIESTA, 0}, {"P4_RAGE", 2, CrowdMood.GASP, 60}, {"DEATH", 0, CrowdMood.HUSH, 0}, {"DEATH", 1, CrowdMood.GASP, 60}};

    private record Mood(CrowdMood mood, float since) {}

    private Mood mood(int time) {
        CrowdMood base = CrowdMood.HUSH, now = null;
        float baseAt = 0, nowAt = 0;
        for (FightSim.Part p : sim.parts) {
            for (Object[] m : MOODS) {
                if (!m[0].equals(p.key())) continue;
                int at = p.at() + (m[1] instanceof Integer i ? i : beat((String) m[1], 0)) - p.from(), last = (Integer) m[3];
                if (at > time) continue;
                if (last == 0) {
                    base = (CrowdMood) m[2];
                    baseAt = at;
                } else if (time < at + last) {
                    now = (CrowdMood) m[2];
                    nowAt = at;
                }
            }
        }
        return now != null ? new Mood(now, time - nowAt) : new Mood(base, time - baseAt);
    }

    // ------------------------------------------------------------------ the band

    private record BandCue(int role, int at, BandState state) {}

    private int at(String key, int tick) {
        for (FightSim.Part p : sim.parts) if (p.key().equals(key) && tick >= p.from() && tick <= p.from() + p.length()) return p.at() + tick - p.from();
        return Integer.MAX_VALUE / 2;
    }

    private int chain(int role, int at, BandState... states) {
        for (BandState s : states) {
            band.add(new BandCue(role, at, s));
            at += s.duration;
        }
        return at;
    }

    /** Who does what when (MariachiEntity's states, asked for where PaponBossEntity asks for them). */
    private void rehearse() {
        for (BandRole r : BandRole.values()) {
            int i = r.ordinal(), late = Math.floorMod(i * 7, 13);
            boolean singer = r.singer();
            switch (scene) {
                case "coliseum" -> {
                    chain(i, -400, BandState.SLEEP);
                    int up = at("P2_WAKE", singer ? 14 : 17);
                    if (singer) chain(i, up, BandState.WHACKED, BandState.JACKET_SLOW, BandState.HAT_SLOW, BandState.SHADES, BandState.GRAB, BandState.READY);
                    else if (r.dozer()) {
                        chain(i, up, BandState.STARTLE, BandState.GETUP, BandState.RESLEEP, BandState.SLEEP);
                        chain(i, at("P2_KICK", beat("kick.boot", 12)), BandState.STARTLE, BandState.GETUP, BandState.JACKET, BandState.HAT, BandState.GRAB, BandState.READY);
                    } else {
                        chain(i, up, BandState.STARTLE);
                        chain(i, up + BandState.STARTLE.duration + late * 2, BandState.GETUP, BandState.JACKET, BandState.HAT, BandState.GRAB, BandState.READY);
                    }
                    if (singer) chain(i, at("P2_COUNT", 1), BandState.COUNT);
                    chain(i, at("P2_SHOWTIME", 0), BandState.PLAY);
                }
                case "siempre" -> {
                    chain(i, -400, BandState.PLAY);
                    chain(i, at("P3_KNOCKBACK", 2), BandState.READY);
                    if (singer) chain(i, at("P3_SNATCH", beat("snatch.gimme", 20)), BandState.ROBBED, BandState.SCARED);
                    else chain(i, at("P3_STALK", 30) + late, BandState.SCARED);
                    chain(i, at("P3_SERENADE", 40) + late, BandState.AWED);
                    chain(i, at("P3_ASCEND", 2) + late, BandState.SCARED);
                    chain(i, at("P3_POWER", 20) + late, BandState.AWED);
                    if (singer) chain(i, at("P3_TOSS", beat("toss.catch", 42)), BandState.CATCH, BandState.NERVOUS);
                    else chain(i, at("P3_TOSS", beat("toss.catch", 42) + 10), BandState.NERVOUS);
                    chain(i, at("P3_GO", 40) + late, BandState.READY);
                    chain(i, at("P3_DANCE", 2), BandState.PLAY);
                }
                case "guardian" -> {
                    chain(i, -400, BandState.PLAY);
                    chain(i, at("P4_FALL", 2) + late, BandState.SHOCKED);
                    chain(i, at("P4_PROPHECY", 20) + late * 3, BandState.LISTEN);
                    chain(i, at("P4_SOULS", 1) + late, BandState.AWED);
                    chain(i, at("P4_HALFBAKED", 200) + late * 2, BandState.HYPED);
                }
                case "last_song" -> {
                    chain(i, -400, BandState.HYPED);
                    chain(i, at("P4_HONOR", 1), BandState.READY);
                    chain(i, at("P4_HONOR", beat("p4.honor_end", 200) - 2), BandState.PLAY);
                }
                case "farewell" -> {
                    chain(i, -400, BandState.PLAY);
                    chain(i, singer ? 34 : 8 + Math.floorMod(i * 7, 24), BandState.SHOCKED);
                    chain(i, at("DEATH", beat("death.knees", 120) + 10), BandState.READY);
                    chain(i, at("DEATH", singer ? beat("death.still", 340) - 4 : beat("death.last", 306)), BandState.BOW);
                }
                default -> chain(i, -400, BandState.PLAY);
            }
        }
    }

    /** A state's clip (MariachiEntity.animate). */
    private static String clip(BandRole r, BandState s) {
        int i = r.ordinal();
        String sit = r.dozer() ? "" : "_floor", abc = String.valueOf("abc".charAt(i % 3));
        return switch (s) {
            case SLEEP -> r.dozer() ? "sleep_b" : "sleep_" + abc + sit;
            case STARTLE -> "startle" + sit;
            case GETUP -> "getup" + sit;
            case JACKET -> "jacket" + sit;
            case WHACKED -> "whacked" + sit;
            case JACKET_SLOW -> "jacket_slow" + sit;
            case GRAB -> "grab_" + r.animKind();
            case READY -> "ready_" + r.animKind();
            case PLAY -> "play_" + (r.singer() ? "singer" : r.animKind());
            case NERVOUS -> i % 2 == 0 ? "nervous_a" : "nervous_b";
            case SHOCKED -> i % 3 == 1 ? "shocked_b" : "shocked_a";
            case HYPED -> "hype_" + r.animKind();
            case LISTEN -> "listen_" + abc;
            default -> s.name().toLowerCase(Locale.ROOT);
        };
    }

    // ------------------------------------------------------------------ him

    private final Map<String, GeoSim.Actor> him = new HashMap<>(), forms = new HashMap<>();
    private final Map<String, String> playing = new HashMap<>();
    private final Map<String, BakedAnimations> clips = new HashMap<>();
    private JsonObject bossClips;

    private GeoSim.Actor actor(Map<String, GeoSim.Actor> in, String rig, String anims, int blend) throws IOException {
        GeoSim.Actor a = in.get(rig);
        if (a == null) {
            BakedAnimations b = clips.get(anims);
            if (b == null) clips.put(anims, b = GeoSim.animations("assets/papon/animations/entity/" + anims + ".animation.json"));
            in.put(rig, a = new GeoSim.Actor("assets/papon/geo/entity/" + rig + ".geo.json", b, "animation.", blend));
        }
        return a;
    }

    private void ask(String who, GeoSim.Actor a, String clip, float from) {
        if (clip.equals(playing.get(who))) return;
        playing.put(who, clip);
        a.play(clip, from);
    }

    private static String wears(BossState s, float t, int form) {
        if (s == P2_SCREAM) return "p2_sprout";
        if (s == P2_APOLOGY && t > beat("apology.aura", 100) || s == P2_HYPE) return "p2_form_aura";
        if (form < 2) return null;
        if (form >= 3) return s == P3_ASCEND ? "a_wings_sprout" : s == P4_HALFBAKED && form == 4 ? "a_wings_unfurl"
                : s == P4_FALL || s == P4_RISEUP || s == P4_IGNIS || s == P4_TOBAND || s == P4_HONOR || s == P4_MUCHACHAS ? "a_wings_folded" : s == P4_SOULS ? "a_wings_fly" : "a_wings_idle";
        return s == P2_ARRIVE ? "p2_form_fly" : "p2_form_idle";
    }

    /** What is in his hands (PaponBossEntity.spiritProp): 1 the hammer, 3 the bow, 4 Ignis's head. */
    private static int prop(BossState s, float t, int form) {
        return switch (s) {
            case P4_IGNIS -> t >= beat("p4.head_out", 20) && t < beat("p4.throw", 109) ? 4 : 0;
            case P4_BOW -> t >= PaponBossEntity.BOW_FORM ? 3 : 0;
            case P4_SERPENTS -> t < 20 ? 3 : 0;
            default -> 0;
        };
    }

    private final BossModel model = new BossModel();

    private GeoSim.Actor pose(FightSim.Part p, int tick, Stage st, Vec3 lens, String line, double said) throws IOException {
        int time = p.at() + tick - p.from();
        String k = p.key();
        boolean window = k.startsWith("V_"), truck = scene.equals("unmasking");
        BossState s = window ? null : BossState.valueOf(k);
        int form = truck ? 0 : sim.form(s, tick);
        String rig = window ? "taco_vendor" : form >= 3 ? form == 4 ? "papon_muertos" : "papon_ascended" : "papon_boss";
        String clip = window ? "papon_npc.vendor_" + (k.equals("V_INSPECTING") ? "inspect" : k.substring(2).toLowerCase(Locale.ROOT)) : truck ? "papon_boss." + k.toLowerCase(Locale.ROOT) : FightSim.clip(s, tick);
        GeoSim.Actor a = actor(him, rig, clip.substring(0, clip.indexOf('.')), 5);
        ask(rig, a, clip, time - (truck ? tick : FightSim.clipTime(s, tick)));
        String w = truck ? null : wears(s, tick, form);
        GeoSim.Actor f = null;
        if (w != null) {
            f = actor(forms, rig, "papon_boss", 4);
            ask("form " + rig, f, "papon_boss." + w, time);
            f.pose(time);
        }
        GeoSim.Actor worn = f;
        Vec3 bandAt = st.band().isEmpty() ? null : st.bandMiddle();
        a.custom(m -> {
            com.groid.papon.client.BodyGuard.before(a::bone, !window);
            if (worn != null) wear(a, worn, w);
            if (!window) model.offline(a.getAnimationProcessor(), s, tick, form, prop(s, tick, form), s == P3_SERENADE ? (tick - beat("serenade.start", 4)) / 20.0 : Double.NaN);
            boolean apron = truck || scene.equals("salt") && (s == P2_KNEEL || s == P2_TALK);
            // the rage's third break has its own look, as in the fight (BossFace)
            BossFace.offline(a.getAnimationProcessor(), time, k, tick, line, said, s == P3_SERENADE ? (tick - beat("serenade.start", 4)) / 20.0 : Double.NaN, st.him().yaw(), st.face(), st.you().add(0, 1.6, 0),
                    bandAt, apron, lens);
            com.groid.papon.client.BodyGuard.arms(a::bone, a, time);
            if (!window) com.groid.papon.client.BodyGuard.floor(a::bone);
        });
        a.pose(time);
        return a;
    }

    /** The second controller's bones over the first's: each channel its clip keys. */
    private void wear(GeoSim.Actor on, GeoSim.Actor from, String clip) {
        JsonObject bones = bossClips.getAsJsonObject("animation.papon_boss." + clip).getAsJsonObject("bones");
        for (String n : bones.keySet()) {
            GeoBone a = on.bone(n), b = from.bone(n);
            if (a == null || b == null) continue;
            JsonObject ch = bones.getAsJsonObject(n);
            if (ch.has("rotation")) a.updateRotation(b.getRotX(), b.getRotY(), b.getRotZ());
            if (ch.has("position")) a.updatePosition(b.getPosX(), b.getPosY(), b.getPosZ());
            if (ch.has("scale")) a.updateScale(b.getScaleX(), b.getScaleY(), b.getScaleZ());
        }
    }

    // ------------------------------------------------------------------ the serpents

    private static final class Quads implements VertexConsumer {
        final List<float[]> v = new ArrayList<>();
        private float[] now;
        @Override public VertexConsumer vertex(double x, double y, double z) { now = new float[]{(float) x, (float) y, (float) z, 0, 0}; return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float w) { now[3] = u; now[4] = w; return this; }
        @Override public VertexConsumer overlayCoords(int u, int w) { return this; }
        @Override public VertexConsumer uv2(int u, int w) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { v.add(now); }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }

    private final Map<String, SerpentModel> serpents = new HashMap<>();

    private SerpentModel serpent(String n) {
        return serpents.computeIfAbsent(n, k -> {
            try (InputStreamReader r = new InputStreamReader(FightDraw.class.getResourceAsStream("/assets/papon/serpent/" + k + ".json"), StandardCharsets.UTF_8)) {
                return new SerpentModel(JsonParser.parseReader(r).getAsJsonObject());
            } catch (IOException e) { throw new IllegalStateException(e); }
        });
    }

    /** SkySerpentRenderer.draw, into a list. */
    private Map<String, Quads> serpent(int which, float age) {
        String kind = which == 0 ? "ouros" : "boros";
        SerpentModel head = serpent(kind + "_head"), body = serpent(kind + "_body");
        SerpentPath path = Marks.serpentPath(which);
        double s = age * SkySerpentEntity.SPEED;
        Map<String, Quads> out = new LinkedHashMap<>();
        if (s <= 0) return out;
        PoseStack pose = new PoseStack();
        ModelPart jaw = head.part("lower_jaw");
        if (jaw != null) jaw.xRot = 0.35F;
        place(pose, path, s, s - SkySerpentEntity.HEAD, head.root, out.computeIfAbsent("serpent_" + kind + "_head", k -> new Quads()));
        ModelPart main = body.part("body"), tail = body.part("tail"), collar = body.part("collar");
        for (int i = 0; i <= SkySerpentEntity.SEGMENTS; i++) {
            double a = s - SkySerpentEntity.HEAD - i * SkySerpentEntity.SEGMENT;
            if (a <= 0) break;
            boolean last = i == SkySerpentEntity.SEGMENTS;
            if (main != null) main.visible = !last;
            if (tail != null) tail.visible = last;
            if (collar != null) collar.visible = !last && i % 4 == 0;
            place(pose, path, a, Math.max(0, a - SkySerpentEntity.SEGMENT), body.root, out.computeIfAbsent("serpent_" + kind + "_body", k -> new Quads()));
        }
        return out;
    }

    private static void place(PoseStack pose, SerpentPath path, double from, double to, ModelPart part, Quads out) {
        Vec3 front = path.at(from), back = path.at(to), d = front.subtract(back);
        d = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, -1) : d.normalize();
        Vec3 mid = front.add(back).scale(0.5);
        float k = (float) SkySerpentEntity.SCALE;
        pose.pushPose();
        pose.translate(mid.x, mid.y, mid.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-d.x, -d.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(d.y, -1, 1))));
        pose.scale(-k, -k, k);
        pose.translate(0, -1.0, 0);
        part.render(pose, out, 0, 0);
        pose.popPose();
    }

    // ------------------------------------------------------------------ writing it down

    private static JsonArray v(Vec3 p) {
        JsonArray a = new JsonArray();
        for (double d : new double[]{p.x, p.y, p.z}) a.add(Math.round(d * 1e4) / 1e4);
        return a;
    }

    private static JsonArray body(Stage.Body b) {
        JsonArray a = v(b.pos());
        a.add(b.yaw());
        a.add(b.h());
        a.add(b.role());
        return a;
    }

    private int write(String want) throws Exception {
        try (java.io.Reader r = new InputStreamReader(GeoSim.resource("assets/papon/animations/entity/papon_boss.animation.json"), StandardCharsets.UTF_8)) {
            bossClips = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("animations");
        }
        BossFace.offlineReset();
        List<Pick> picks = picks(want);
        Map<Integer, Pick> at = new java.util.TreeMap<>();
        for (Pick p : picks) at.putIfAbsent(p.time(), p);
        if (at.isEmpty()) return 0;
        int first = at.keySet().iterator().next(), last = ((java.util.TreeMap<Integer, Pick>) at).lastKey();
        JsonObject out = new JsonObject();
        out.addProperty("scene", scene);
        JsonArray frames = new JsonArray();
        List<Coliseum.Seat> seats = null;
        BandRole[] roles = BandRole.values();
        GeoSim.Actor[] players = new GeoSim.Actor[roles.length], girls = new GeoSim.Actor[8];
        GeoSim.Actor small = null;
        long geoAt = 0;
        String file = scene + (BODIES ? "_bodies" : "");
        try (PoseTrack track = new PoseTrack(DIR, file); OutputStream geo = new java.io.BufferedOutputStream(Files.newOutputStream(DIR.resolve(file + "_geo.bin")), 1 << 20)) {
            for (String[] r : new String[][]{{"taco_vendor", "papon_npc"}, {"papon_boss", "papon_boss"}, {"papon_ascended", "papon_boss"}, {"papon_muertos", "papon_boss"}})
                track.actor("him " + r[0], r[0], actor(him, r[0], r[1], 5));
            boolean band = !this.band.isEmpty();
            for (int i = 0; band && i < roles.length; i++) track.actor("band " + i, "mariachi", players[i] = new GeoSim.Actor("assets/papon/geo/entity/mariachi.geo.json", clip("mariachi"), "animation.mariachi.", 4));
            if (scene.equals("unmasking")) track.actor("small", "wandering_papon", small = new GeoSim.Actor("assets/papon/geo/entity/wandering_papon.geo.json", clip("wandering_papon"), "animation.wandering_papon.", 5));
            if (scene.equals("last_song")) for (int i = 0; i < girls.length; i++) track.actor("girl " + i, "salsa_dancer", girls[i] = new GeoSim.Actor("assets/papon/geo/entity/salsa_dancer.geo.json", clip("salsa_dancer"), "animation.salsa_dancer.", 5));
            for (FightSim.Part p : sim.parts) {
                String k = p.key();
                BossState s = k.startsWith("V_") ? null : BossState.valueOf(k);
                for (int tick = p.from(); tick < p.from() + p.length(); tick++) {
                    int time = p.at() + tick - p.from();
                    // his face eases from tick to tick, a clip blends out of the last: enough of a run-up, and no more
                    if (time < first - 60 || time > last) continue;
                    Integer next = ((java.util.TreeMap<Integer, Pick>) at).ceilingKey(time);
                    if (next == null || next - time > 60) continue;
                    Stage st = p.stages().get(tick - p.from());
                    Film.Frame f = p.film().at(p.by(tick), tick);
                    Beat says = null;
                    for (Beat b : sim.beats) if (b.kind() == Beat.Kind.LINE && b.at() <= time && time < b.at() + b.ticks()) says = b;
                    boolean his = says != null && says.who().equals("him");
                    GeoSim.Actor a = pose(p, tick, st, f == null ? Vec3.ZERO : f.shot().eye(), his ? says.id() : null, his ? (time - says.at()) / 20.0 : 0);
                    Pick pick = at.get(time);
                    boolean soon = next - time <= 7;
                    if (soon && band) for (int i = 0; i < roles.length; i++) {
                        BandCue c = null;
                        for (BandCue q : this.band) if (q.role == i && q.at <= time) c = q;
                        if (c == null) continue;
                        ask("band " + i, players[i], clip(roles[i], c.state), c.at);
                        Beat b = says;
                        boolean mine = b != null && b.who().equals(i == 0 ? "singer" : "band:" + roles[i]);
                        GeoSim.Actor q = players[i];
                        float open = mine ? 0.6F + 1.4F * Math.abs(Mth.sin(time * 1.3F)) : 0;
                        q.custom(m -> {
                            com.groid.papon.client.BodyGuard.before(q::bone);
                            com.groid.papon.client.BodyGuard.arms(q::bone, q, time);
                            com.groid.papon.client.BodyGuard.floor(q::bone);
                            if (open == 0) return;
                            GeoBone lip = q.bone("lip_low"), in = q.bone("mouth_in");
                            if (lip != null) lip.setPosY(lip.getPosY() - open);
                            if (in != null) in.setScaleY(Math.max(0.001F, open - 0.2F));
                        });
                        q.pose(time);
                    }
                    if (soon && small != null) {
                        ask("small", small, k.equals("V_INSPECTING") ? "waiting_plate" : "busted", k.equals("V_INSPECTING") ? 0 : at("V_FRAUD", 0));
                        small.pose(time);
                    }
                    if (soon && girls[0] != null) for (int i = 0; i < Math.min(girls.length, st.dancers().size()); i++) {
                        int up = at("P4_MUCHACHAS", beat("p4.rise", 60));
                        boolean rising = time < up + 40;
                        int tw = at("P4_MUCHACHAS", beat("p4.twirl", 112));
                        if (i == com.groid.papon.boss.Marks.PARTNER && time >= tw && time < tw + 110) ask("girl " + i, girls[i], "twirled", tw);
                        else ask("girl " + i, girls[i], rising ? "rise" : "salsa_" + "abc".charAt(i % 3), rising ? up : up + 40);
                        GeoSim.Actor g = girls[i];
                        g.custom(m -> {
                            com.groid.papon.client.BodyGuard.before(g::bone, false);
                            com.groid.papon.client.BodyGuard.arms(g::bone, g, time);
                        });
                        g.pose(time);
                    }
                    if (pick == null || f == null) continue;
                    // ---- the picture
                    track.frame(time);
                    int form = scene.equals("unmasking") ? 0 : sim.form(s, tick);
                    String rig = k.startsWith("V_") ? "taco_vendor" : form >= 3 ? form == 4 ? "papon_muertos" : "papon_ascended" : "papon_boss";
                    track.pose("him " + rig, a);
                    for (int i = 0; band && i < roles.length; i++) track.pose("band " + i, players[i]);
                    if (small != null) track.pose("small", small);
                    if (girls[0] != null) for (int i = 0; i < Math.min(girls.length, st.dancers().size()); i++) track.pose("girl " + i, girls[i]);
                    JsonObject o = new JsonObject();
                    o.addProperty("time", time);
                    o.addProperty("key", k);
                    o.addProperty("tick", tick);
                    o.addProperty("take", f.take().name);
                    o.addProperty("i", pick.of);
                    o.addProperty("from", f.take().from);
                    o.addProperty("to", f.take().to);
                    o.addProperty("size", f.take().size.name());
                    JsonArray show = new JsonArray();
                    for (String x : f.take().shows) show.add(x);
                    o.add("show", show);
                    Shot c = f.shot();
                    o.add("eye", v(c.eye()));
                    o.add("aim", v(c.lookAt()));
                    o.addProperty("fov", c.fov());
                    o.addProperty("roll", c.roll());
                    o.addProperty("focus", f.focus());
                    o.addProperty("bokeh", f.bokeh());
                    o.addProperty("vignette", f.vignette());
                    o.addProperty("vignetteColor", f.vignetteColor());
                    o.addProperty("tint", f.tint());
                    o.addProperty("tintColor", f.tintColor());
                    o.addProperty("blur", f.blur());
                    o.addProperty("flash", f.flash());
                    o.addProperty("dim", f.dim());
                    o.addProperty("lit", f.take().lit);
                    o.addProperty("clear", f.take().clear);
                    o.addProperty("pov", f.take().isPov());
                    o.addProperty("rig", rig);
                    o.addProperty("form", form);
                    o.add("him", body(st.him()));
                    o.add("face", v(st.face()));
                    o.addProperty("seen", f.take().tags().contains("you"));      // Cinematic.showsYou
                    o.add("you", body(new Stage.Body(-1, st.you(), st.youYaw(), 1.8F)));
                    JsonArray l = new JsonArray();
                    st.band().forEach(b -> l.add(body(b)));
                    o.add("band", l);
                    JsonArray g = new JsonArray();
                    st.dancers().forEach(b -> g.add(body(b)));
                    o.add("dancers", g);
                    if (st.car() != null) o.add("car", body(st.car()));
                    if (st.guitar() != null) o.add("guitar", v(st.guitar()));
                    if (st.ignis() != null) o.add("ignis", v(st.ignis()));
                    if (st.smoke() != null) o.add("smoke", v(st.smoke()));
                    o.add("handR", v(st.handR()));
                    o.add("handL", v(st.handL()));
                    o.add("scar", v(st.scar()));
                    o.add("moon", v(st.moon()));
                    o.addProperty("robbed", scene.equals("siempre") && time >= at("P3_SNATCH", beat("snatch.gimme", 20)) && time < at("P3_TOSS", beat("toss.catch", 42)));
                    if (s != null) {
                        o.addProperty("night", night(s, tick));
                        o.addProperty("fog", fog(s, tick));
                        o.addProperty("moonlit", moon(s, tick));
                        o.addProperty("spot", spot(s, tick));
                        o.addProperty("prop", prop(s, tick, form));
                    }
                    boolean dead = band && st.b() > Coliseum.B * 1.5;
                    o.addProperty("dead", dead);
                    JsonArray bones = new JsonArray();
                    for (int i = 0; band && i < roles.length; i++) bones.add(dead || s == P4_SOULS && tick >= Marks.soulAt(i) + 8 || s == P4_HALFBAKED ? 1 : 0);
                    o.add("bones", bones);
                    if (says != null) {
                        o.addProperty("who", says.who());
                        o.addProperty("line", says.id());
                        o.addProperty("said", (time - says.at()) / (float) Math.max(1, says.ticks()));
                    }
                    if (BODIES) {
                        JsonArray fl = new JsonArray();
                        fl.add(sim.floor(st.him().pos()));
                        fl.add(sim.floor(st.you()));
                        st.band().forEach(b -> fl.add(sim.floor(b.pos())));
                        st.dancers().forEach(b -> fl.add(sim.floor(b.pos())));
                        o.add("floors", fl);
                        // and the highest of it under any part of him: a stage's edge he stands in
                        double most = -99, w = st.him().h() * 0.3;
                        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) most = Math.max(most, sim.floor(st.him().pos().add(i * w, 0.6, j * w)));
                        o.addProperty("step", most);
                    }
                    if (band && !BODIES) {
                        // the stands: forty fans' poses, dealt out over the seats
                        Mood m = mood(time);
                        o.addProperty("mood", m.mood.name());
                        float lighters = s == P3_SERENADE ? Mth.clamp((tick - 30) / 170F, 0, 1) : spot(s, tick) ? 0.5F : 0;
                        double souls = s == P4_SOULS ? Mth.clamp((tick - PaponBossEntity.SOULS_STANDS) / (double) (PaponBossEntity.SOULS_STANDS_END - PaponBossEntity.SOULS_STANDS), 0, 1) : dead ? 1 : 0;
                        o.addProperty("souls", souls);
                        JsonArray fans = new JsonArray();
                        for (int i = 0; i < 40; i++) {
                            JsonArray q = new JsonArray();
                            for (float x : ColiseumCrowdRenderer.offline(m.mood, i * 7919 + 13, time, time / 9.4 + i * 0.0015, (float) (i * Math.PI / 20), m.since, lighters)) q.add(Math.round(x * 1000) / 1000F);
                            fans.add(q);
                        }
                        o.add("fans", fans);
                    }
                    float age = s == null || st.serpentA() == null ? -1 : s == P4_BOW ? tick - PaponBossEntity.BOW_SMOKE : FightSim.since(s, tick);
                    if (age >= 0 && scene.equals("last_song") && !BODIES) {
                        JsonArray gs = new JsonArray();
                        for (int w = 0; w < 2; w++) for (Map.Entry<String, Quads> e : serpent(w, age).entrySet()) {
                            List<float[]> q = e.getValue().v;
                            ByteBuffer b = ByteBuffer.allocate(q.size() * 20).order(ByteOrder.LITTLE_ENDIAN);
                            for (float[] x : q) for (float y : x) b.putFloat(y);
                            geo.write(b.array());
                            JsonArray r = new JsonArray();
                            r.add(e.getKey());
                            r.add(geoAt);
                            r.add(q.size() / 4);
                            gs.add(r);
                            geoAt += b.capacity();
                        }
                        o.add("geo", gs);
                    }
                    // his clip and how far into it: its sound keys (tools/fight_film.py)
                    o.addProperty("clip", k.startsWith("V_") ? "papon_npc.vendor_" + (k.equals("V_INSPECTING") ? "inspect" : k.substring(2).toLowerCase(Locale.ROOT))
                            : scene.equals("unmasking") ? "papon_boss." + k.toLowerCase(Locale.ROOT) : FightSim.clip(s, tick));
                    o.addProperty("clipTick", s == null || scene.equals("unmasking") ? tick : FightSim.clipTime(s, tick));
                    frames.add(o);
                }
            }
        }
        out.add("frames", frames);
        JsonArray lines = new JsonArray(), cues = new JsonArray();
        for (Beat b : sim.beats) if (b.kind() == Beat.Kind.LINE) {
            JsonArray l = new JsonArray();
            l.add(b.at());
            l.add(b.ticks());
            l.add(b.who());
            l.add(b.id());
            lines.add(l);
        }
        for (BandCue c : this.band) {
            JsonArray l = new JsonArray();
            l.add(c.role);
            l.add(c.at);
            l.add(c.state.name());
            l.add("mariachi." + clip(roles[c.role], c.state));
            cues.add(l);
        }
        out.add("lines", lines);
        out.add("bandCues", cues);
        if (!band.isEmpty() && !BODIES) for (boolean dead : new boolean[]{false, true}) {
            int q = dead ? Coliseum.DEAD_SCALE : 1;
            JsonArray l = new JsonArray();
            for (Coliseum.Seat x : Coliseum.seats(12345, Coliseum.A * q, Coliseum.B * q)) if (!ColiseumCrowdRenderer.empty(x.seed())) for (float y : new float[]{x.x(), x.y(), x.z(), x.yaw(), x.seed()}) l.add(y);
            out.add(dead ? "seatsDead" : "seats", l);
        }
        Files.writeString(DIR.resolve(file + ".json"), out.toString());
        return frames.size();
    }

    private BakedAnimations clip(String anims) throws IOException {
        BakedAnimations b = clips.get(anims);
        if (b == null) clips.put(anims, b = GeoSim.animations("assets/papon/animations/entity/" + anims + ".animation.json"));
        return b;
    }
}
