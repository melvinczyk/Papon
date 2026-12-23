package com.groid.papon.fight;

import com.groid.cine.client.Shot;
import com.groid.cine.sim.Beat;
import com.groid.cine.sim.Critic;
import com.groid.cine.sim.SimScene;
import com.groid.cine.sim.Simulator;
import com.groid.cine.sim.Solid;
import com.groid.cine.sim.Subject;
import com.groid.cine.sim.geo.GeoSim;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.Marks;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.boss.Song;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.client.fight.FightTakes;
import com.groid.papon.client.fight.Film;
import com.groid.papon.client.fight.Stage;
import com.groid.papon.client.fight.Take;
import com.groid.papon.entity.npc.VendorState;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.groid.papon.boss.BossState.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fight's cutscenes in the engine's simulator, as the finale's acts are (finale/FinaleScene): its critic
 * (CinematicEngine/docs/DIRECTING.md) on every take of {@link FightTakes}. Everything is computed, nothing is recorded: he and his
 * challengers stand on their marks ({@link Marks}: the server plays the same ones), the coliseum and the band's places are its plan's, he is
 * posed by GeckoLib itself (the engine's GeoSim), so his eyes and his hands are where the game draws them.
 * <pre>
 * tools/fight_sim.sh [scene ...]         a few seconds; build/fight/&lt;scene&gt;_report.txt
 * ./gradlew test --tests '*FightSim*'
 * </pre>
 */
class FightSim implements SimScene {
    /** Each scene: its states in the order they play. */
    static final Map<String, List<String>> SCENES = new LinkedHashMap<>();

    static {
        SCENES.put("unmasking", List.of("V_INSPECTING", "V_FRAUD", "V_EXPOSED", "V_UNMASK", "V_REALIZE", "V_RAGE", "LEAP_OUT", "CHUG", "ROAR"));
        SCENES.put("salt", names(P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM));
        SCENES.put("coliseum", names(P2_ARRIVE, P2_NOTICE, P2_MARCH, P2_WAKE, P2_WAIT, P2_KICK, P2_WAIT, P2_COUNT, P2_SHOWTIME, P2_APOLOGY, P2_RESUME, P2_HYPE));
        SCENES.put("siempre", names(P3_KNOCKBACK, P3_GLARE, P3_STALK, P3_SNATCH, P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_POWER, P3_VERDICT, P3_TOSS, P3_FELT,
                P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO, P3_DANCE));
        SCENES.put("guardian", names(P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE, P4_BRETHREN, P4_SOULS, P4_HALFBAKED));
        SCENES.put("last_song", names(P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS, P4_GOODTIME));
        SCENES.put("storm", names(P4_RAGE));
        SCENES.put("end_of_the_world", names(P4_RAGE));
        SCENES.put("farewell", names(DEATH));
    }

    private static List<String> names(BossState... s) { return List.of(s).stream().map(Enum::name).toList(); }

    /** One state from its first tick to its last, laid at {@code at} on the scene's clock; {@code from}: its own clock then. */
    record Part(String key, int at, int from, List<Stage> stages, Film film) {
        int length() { return stages.size(); }

        /** What the game has seen by {@code t} of this state (never what is to come). */
        Stage.Reel by(float t) { return Stage.Reel.of(stages.subList(0, Mth.clamp((int) Math.ceil(t - from) + 1, 1, stages.size()))); }
    }

    private final String name;
    final List<Part> parts = new ArrayList<>();
    private final List<com.groid.cine.sim.Take> takes = new ArrayList<>();
    final List<Beat> beats = new ArrayList<>();
    private final Solid set = new Solid();
    private final Poser poser = new Poser();
    int end;

    FightSim(String name) throws IOException {
        this.name = name;
        switch (name) {
            case "unmasking" -> truck();
            case "salt" -> ground(-40, 40);
            default -> bowl(late());
        }
        boolean waited = false;
        for (String k : SCENES.get(name)) {
            int from = k.equals("P2_WAIT") && waited ? Marks.WAIT_ON : 0;
            waited |= k.equals("P2_WAIT");
            part(k, from);
        }
        beats.sort(java.util.Comparator.comparingDouble(Beat::at));
    }

    /** Phase four's second half and its end: the dead coliseum. */
    private boolean late() { return List.of("last_song", "storm", "end_of_the_world", "farewell").contains(name); }

    // ------------------------------------------------------------------ how long, who says what

    static int beat(String k, int or) { return VoiceLines.beat(k, or); }

    private static int length(String k, int from) {
        if (k.startsWith("V_")) return VendorState.valueOf(k.substring(2)).duration;
        BossState s = BossState.valueOf(k);
        int fight = Song.get().fightStartTicks(), total = beat("resume.total", 0);
        return switch (s) {
            case ROAR -> FightTakes.ROAR_LENGTH;
            case P2_TALK -> beat("talk.end", s.duration);
            case P2_SEASON -> beat("season.end", s.duration);
            case P2_SCREAM -> beat("scream.end", s.duration);
            case P2_ARRIVE -> beat("arrive.end", s.duration);
            case P2_NOTICE -> beat("notice.end", s.duration);
            case P2_WAKE -> beat("wake.end", s.duration);
            // the guitarron up, dressed and in his place (BandState), then the end of the stand from which he goes on into the count
            case P2_WAIT -> from == 0 ? Marks.length(s) : 264;
            case P2_KICK -> beat("kick.end", s.duration);
            case P2_APOLOGY -> Math.min(beat("apology.end", s.duration), fight - total - P2_SHOWTIME.duration);
            case P2_RESUME -> total;
            case P2_HYPE -> P2_HYPE_LENGTH;
            case P3_KNOCKBACK -> beat("knock.end", 150);
            case P3_GLARE -> beat("glare.end", s.duration);
            case P3_SNATCH -> beat("snatch.end", s.duration);
            case P3_ASCEND -> beat("ascend.end", s.duration);
            case P3_POWER -> beat("power.end", s.duration);
            case P3_SERENADE -> beat("serenade.end", s.duration);
            case P3_VERDICT -> beat("verdict.end", s.duration);
            case P3_TOSS -> beat("toss.end", s.duration);
            case P3_FELT -> beat("felt.end", s.duration);
            case P3_CRUSH -> beat("crush.end", s.duration);
            case P3_SHOWCAR -> beat("showcar.end", s.duration);
            case P3_GO -> beat("go.end", s.duration);
            case P3_DANCE -> beat("dance.end", s.duration);
            case P4_FALL -> beat("p4.fall_end", s.duration);
            case P4_RISEUP -> beat("p4.riseup_end", s.duration);
            case P4_IGNIS -> beat("p4.ignis_end", s.duration);
            case P4_PROPHECY -> beat("p4.prophecy_end", s.duration);
            case P4_THRONE -> beat("p4.throne_end", 760);
            case P4_BRETHREN -> beat("p4.brethren_end", s.duration);
            case P4_SOULS -> beat("p4.souls_end", s.duration);
            case P4_HALFBAKED -> beat("p4.halfbaked_end", s.duration);
            case P4_RAGE -> beat("p4r.end2", 146);
            case DEATH -> beat("death.end", 404);
            case P4_BOW -> beat("p4.bow_end", s.duration);
            case P4_TALKING -> beat("p4.talking_end", s.duration);
            case P4_HONOR -> beat("p4.honor_end", s.duration);
            case P4_MUCHACHAS -> beat("p4.muchachas_end", s.duration);
            case P4_GOODTIME -> beat("p4.erupt", 103) + 60;
            default -> Marks.length(s) > 0 ? Marks.length(s) : s.duration;
        };
    }

    /** Everything said in a state: {beat or tick, line[, who]} (PaponBossEntity's tick methods). */
    private static final Map<String, Object[][]> SAID = new LinkedHashMap<>();

    static {
        SAID.put("V_INSPECTING", new Object[][]{{44, "vendor_inspect"}, {166, "vendor_real"}, {200, "vendor_free"}});
        SAID.put("V_FRAUD", new Object[][]{{0, "vendor_fraud"}, {119, "vendor_fraud2"}});
        SAID.put("V_EXPOSED", new Object[][]{{42, "vendor_exposed"}});
        SAID.put("V_UNMASK", new Object[][]{{18, "vendor_unmask"}});
        SAID.put("V_REALIZE", new Object[][]{{40, "vendor_realize"}});
        SAID.put("V_RAGE", new Object[][]{{34, "vendor_rage"}});
        SAID.put("CHUG", new Object[][]{{6, "salud"}, {102, "breakfast"}});
        SAID.put("ROAR", new Object[][]{{6, "intro"}});
        SAID.put("P2_TALK", new Object[][]{{"talk.bleed", "bleed"}, {"talk.apron", "apron"}, {"talk.enough", "enough"}});
        SAID.put("P2_SEASON", new Object[][]{{"season.salt", "salt"}, {"season.golden", "golden"}});
        SAID.put("P2_ARRIVE", new Object[][]{{"arrive.welcome", "welcome"}, {"arrive.listos", "listos"}, {"arrive.musica", "musica"}});
        SAID.put("P2_NOTICE", new Object[][]{{"notice.maestro", "maestro"}, {"notice.resting", "resting"}});
        SAID.put("P2_WAKE", new Object[][]{{14, "ouch", BandRole.SINGER}, {"wake.line", "despierten"}});
        SAID.put("P2_WAIT", new Object[][]{{"wait.momentito", "momentito"}, {"wait.ay", "ay"}});
        SAID.put("P2_KICK", new Object[][]{{"kick.gordo", "gordo"}});
        SAID.put("P2_APOLOGY", new Object[][]{{"apology.line", "apology"}});
        SAID.put("P2_RESUME", new Object[][]{{"resume.line", "resume"}});
        SAID.put("P2_HYPE", new Object[][]{{10, "charm1"}, {78, "landed1"}, {148, "charm5"}});
        SAID.put("P3_KNOCKBACK", new Object[][]{{"knock.hurt", "p3_hurt"}});
        SAID.put("P3_GLARE", new Object[][]{{"glare.noise", "p3_noise"}, {"glare.notstyle", "notstyle"}, {"glare.realplay", "realplay"}});
        SAID.put("P3_SNATCH", new Object[][]{{"snatch.gimme", "gimme"}});
        SAID.put("P3_ASCEND", new Object[][]{{"ascend.groan1", "groan1"}, {"ascend.groan2", "groan2"}, {"ascend.roar", "ascend"}, {"ascend.god", "p3_god"}});
        SAID.put("P3_POWER", new Object[][]{{"power.line", "p3_power"}});
        SAID.put("P3_VERDICT", new Object[][]{{"verdict.line", "mystyle"}});
        SAID.put("P3_FELT", new Object[][]{{"felt.line", "felt"}});
        SAID.put("P3_CRUSH", new Object[][]{{"crush.upgrade", "upgrade"}, {"crush.out", "p3_out"}});
        SAID.put("P3_SHOWCAR", new Object[][]{{"showcar.line", "p3_new"}});
        SAID.put("P3_GO", new Object[][]{{"go.line", "go"}});
        SAID.put("P3_DANCE", new Object[][]{{"dance.line", "dance"}});
        SAID.put("P4_FALL", new Object[][]{{"p4.scar", "p4_scar"}, {"p4.jefe", "p4_jefe", BandRole.SINGER}});
        SAID.put("P4_RISEUP", new Object[][]{{"p4.howgot", "p4_howgot"}});
        SAID.put("P4_IGNIS", new Object[][]{{"p4.ignis", "p4_ignis"}, {"p4.met", "p4_met"}});
        SAID.put("P4_PROPHECY", new Object[][]{{"p4.years", "p4_years"}, {"p4.throne", "p4_throne"}, {"p4.carved", "p4_carved"}, {"p4.warrior", "p4_warrior"}});
        SAID.put("P4_THRONE", new Object[][]{{"p4.moctezuma", "p4_moctezuma"}, {"p4.gates", "p4_gates"}, {"p4.mistake", "p4_mistake"}, {"p4.prophecy", "p4_prophecy"}, {"p4.lunaknows", "p4_lunaknows"}});
        SAID.put("P4_BRETHREN", new Object[][]{{"p4.brethren", "p4_brethren"}, {"p4.grant", "p4_grant"}});
        SAID.put("P4_SOULS", new Object[][]{{"p4.feel", "p4_feel"}});
        SAID.put("P4_HALFBAKED", new Object[][]{{"p4.halfbaked", "p4_halfbaked"}, {"p4.burst", "p4_burst"}, {"p4.guardian", "p4_guardian"}});
        SAID.put("P4_BOW", new Object[][]{{"p4.bowline", "p4_bow"}});
        SAID.put("P4_RAGE", new Object[][]{{4, "p4_stage2"}, {4, "p4_stage3"}});
        SAID.put("DEATH", new Object[][]{{"death.true", "p4_death"}, {"death.throne", "p4_death2"}, {"death.them", "p4_death3"}, {"death.adios", "p4_adios", BandRole.SINGER}});
        SAID.put("P4_TALKING", new Object[][]{{"p4.talking", "p4_talking"}});
        SAID.put("P4_HONOR", new Object[][]{{"p4.truck", "p4_truck"}, {"p4.honor", "p4_honor"}, {"p4.farewell_a", "p4_honor_a", BandRole.VIOLIN_2}, {"p4.farewell_b", "p4_honor_b", BandRole.SINGER}, {"p4.farewell_c", "p4_honor_c", BandRole.TRUMPET_1}, {"p4.gordo", "p4_gordo"}, {"p4.nod", "p4_listo", BandRole.SINGER}});
        SAID.put("P4_MUCHACHAS", new Object[][]{{"p4.muchachas", "p4_muchachas"}, {"p4.twirl_line", "p4_twirl"}});
        SAID.put("P4_GOODTIME", new Object[][]{{"p4.dance", "p4_dance"}, {"p4.goodtime", "p4_goodtime"}});
    }

    // ------------------------------------------------------------------ who is where

    private static Stage.Body body(int role, Vec3 at, float yaw, float h) { return new Stage.Body(role, at, yaw, h); }

    /** What he is by then: 0 as he came, 1 baked, 2 risen, 3 ascended, 4 the Final Guardian. */
    int form(BossState s, float t) {
        boolean open = name.equals("salt"), dead = late() || s == P4_HALFBAKED && t >= beat("p4.flash", 136) + 8;
        return s.name().startsWith("P4") || s == DEATH ? dead ? 4 : 3 : s.name().startsWith("P3") ? s.ordinal() == P3_ASCEND.ordinal() && t < beat("ascend.burst", 100) || List.of(P3_KNOCKBACK, P3_GLARE, P3_STALK, P3_SNATCH, P3_RETURN, P3_BLACKOUT, P3_SERENADE).contains(s) ? 2 : 3
                : open ? s == P2_SCREAM && t >= 15 ? 2 : s == P2_SCREAM || s == P2_SEASON && t >= 80 ? 1 : 0 : 2;
    }

    /** Everybody at tick {@code t} of a state. */
    private Stage stage(String k, float t) {
        if (k.startsWith("V_") || k.equals("LEAP_OUT") || k.equals("CHUG") || k.equals("ROAR")) return atTruck(k, t);
        BossState s = BossState.valueOf(k);
        boolean open = name.equals("salt"), dead = late() || s == P4_HALFBAKED && t >= beat("p4.flash", 136) + 8;
        int form = form(s, t);
        Marks.Mark m = open ? new Marks.Mark(0, 0, 0, 0) : s == P4_RAGE ? new Marks.Mark(0, 10, 0, 0) : Marks.him(s, t);
        double y = !Double.isNaN(m.y()) ? m.y() : s == P4_SOULS ? Math.min(3, t / 200 * 3) : t < beat("p4.flash", 136) + 8 ? 3 : 0;
        float h = 2.4F * (form == 4 ? 1.45F : form == 3 ? 1.35F : form == 2 ? 1.15F : 1);
        Stage.Body him = body(-1, new Vec3(m.x(), y, m.z()), m.yaw(), h);
        poser.pose(form >= 3 ? form == 4 ? "papon_muertos" : "papon_ascended" : "papon_boss", clip(s, t), clipTime(s, t));
        float scale = form == 4 ? 2.25F : form == 3 ? 2.0F : form == 2 ? 1.75F : 1.5F;
        Vec3 face = poser.eyes(him, scale), handR = poser.bone(him, scale, "hand_r"), handL = poser.bone(him, scale, "hand_l"), scar = poser.bone(him, scale, "scar");
        double[] mark = open ? new double[]{0, 6} : s == P4_RAGE ? new double[]{4, 16} : Marks.you(s);
        Vec3 you = Marks.you(mark, 0, 1);
        List<Stage.Body> band = new ArrayList<>();
        double b = Coliseum.B * (dead ? 2 : 1), a = Coliseum.A * (dead ? 2 : 1);
        if (!open) for (BandRole r : BandRole.values()) {
            Vec3 at = Coliseum.bandPlace(r.ordinal(), (int) b);
            band.add(body(r.ordinal(), at, turned(s, t, r, at, (int) b), 1.9F * r.height));
        }
        Vec3 moon = new Vec3(0, Math.sin(Marks.MOON_ELEV) * Marks.MOON_DIST, -Math.cos(Marks.MOON_ELEV) * Marks.MOON_DIST);
        Vec3 throne = new Vec3(0, Coliseum.rowHeight(3) + 2, -Math.round(b + 2 + 3.5));
        Vec3 sa = null, sb = null, smoke = null;
        float born = s == P4_BOW ? t - PaponBossEntity.BOW_SMOKE : dead && s != P4_HALFBAKED ? since(s, t) : -1;
        if (born >= 0) {
            sa = Marks.serpent(0, born);
            sb = Marks.serpent(1, born);
            smoke = Marks.serpentPortal(1);
        }
        Vec3 ignis = s == P4_IGNIS ? head(him, handR, t) : null, guitar = null;
        int thrown = beat("toss.throw", 20), caught = beat("toss.catch", 42);
        if (s == P3_TOSS && t >= thrown && t < caught) {
            double q = (t - thrown) / (caught - thrown);
            guitar = him.up(0.85).lerp(band.get(0).up(0.6), q).add(0, 4 * q * (1 - q) * 3, 0);
        }
        List<Stage.Body> dancers = new ArrayList<>();
        if (s == P4_MUCHACHAS && t >= beat("p4.rise", 60) || s == P4_GOODTIME) for (Vec3 at : Marks.muchachas(true)) {
            boolean his = dancers.size() == Marks.PARTNER && s == P4_MUCHACHAS && t >= beat("p4.twirl", 112);      // SalsaDancerEntity.TWIRLED: half to him, half to the house
            dancers.add(body(-1, at, his ? Marks.herOpenTo(at, Vec3.ZERO) : Marks.toward(at.x, at.z, 0, 0), 1.9F));
        }
        return new Stage(k, t, him, face, handR, handL, scar, band, open ? 180 : 0, you, Marks.toward(you.x, you.z, him.pos().x, him.pos().z), Vec3.ZERO, a, b, moon, throne, car(s, t, him), guitar,
                ignis, sa, sb, smoke, dancers, open ? "" : s == P4_RAGE ? name.equals("storm") ? "2" : "3" : "arena");
    }

    /** Where one of the band faces: out to the house, but in their goodbyes whoever speaks, and Gordo at his line (PaponBossEntity.tickP4Honor); eased from one to the next. */
    private static float turned(BossState s, float t, BandRole r, Vec3 at, int b) {
        float out = Marks.toward(at.x, at.z, 0, 4), yaw = out;
        if (s != P4_HONOR) return out;
        Vec3 violin = Coliseum.bandPlace(BandRole.VIOLIN_2.ordinal(), b), singer = Coliseum.bandPlace(0, b), gordo = Coliseum.bandPlace(BandRole.GUITARRON.ordinal(), b);
        int fc = beat("p4.farewell_c", 302), late = r.ordinal() * 5 % 9;
        Object[][] turns = {{beat("p4.farewell_a", 139), r == BandRole.VIOLIN_2 ? singer : violin}, {beat("p4.farewell_b", 225), r == BandRole.SINGER ? violin : singer}, {fc, null},
                {beat("p4.gordo", 250) + 4, r == BandRole.GUITARRON ? null : gordo}, {beat("p4.gordo", 250) + 72, null}};
        for (Object[] turn : turns) {
            float u = t - (int) turn[0] - late;
            if (u <= 0) break;
            float to = turn[1] instanceof Vec3 v ? Marks.toward(at.x, at.z, v.x, v.z) : out, d = Mth.wrapDegrees(to - yaw);
            float q = Mth.clamp(u / Math.max(10, Math.abs(d) / 5.5F), 0, 1);
            yaw += d * q * q * (3 - 2 * q);
        }
        return yaw;
    }

    /** Ticks the serpents have been out as {@code t} of a later state comes. */
    static float since(BossState s, float t) {
        float n = length("P4_BOW", 0) - PaponBossEntity.BOW_SMOKE;
        for (String k : SCENES.get("last_song")) {
            if (k.equals(s.name())) return n + t;
            if (!k.equals("P4_BOW")) n += length(k, 0);
        }
        return n + t;
    }

    private static Vec3 head(Stage.Body him, Vec3 hand, float t) {
        int out = beat("p4.head_out", 20), thrown = beat("p4.throw", 109), thud = beat("p4.thud", 122);
        if (t < out) return null;
        Vec3 lands = him.local(-1.2, 0.3, 4.5);
        return t < thrown ? hand : hand.lerp(lands, Mth.clamp((t - thrown) / (thud - thrown), 0, 1));
    }

    private static Stage.Body car(BossState s, float t, Stage.Body him) {
        if (!s.name().startsWith("P3_")) return null;
        Vec3 parked = Marks.van(false), over = him.pos().add(0, him.h() + 0.6, 0), fist = him.local(0, him.h() + 0.2, 0.6), ground = him.local(0, 0, 5);
        if (s.ordinal() == P3_SHOWCAR.ordinal() || s == P3_GO || s == P3_DANCE) return body(1, Marks.him(P3_SHOWCAR, 0).from(Vec3.ZERO).add(5, 0, 0), 0, 1.8F);
        if (s != P3_CRUSH) return him.pos().distanceTo(parked) > 26 ? null : body(0, parked, 180, 1.8F);
        int lifted = beat("crush.lifted", 14), squeeze = beat("crush.squeeze", 18), ball = beat("crush.ball", 42), reform = beat("crush.reform", 52), down = beat("crush.down", 66);
        Vec3 at = t <= lifted ? parked.lerp(over, Mth.clamp((t - lifted + 14) / 14, 0, 1)) : t < reform ? over.lerp(fist, Mth.clamp((t - squeeze) / (ball - squeeze), 0, 1))
                : fist.lerp(ground, Math.pow(Mth.clamp((t - reform) / (down - reform), 0, 1), 2));
        return body(t >= reform ? 1 : 0, at, 0, 1.8F);
    }

    /** The truck's window is at 0, facing +z (TacoTruck.WINDOW, VENDOR); he lands 5 out from it. */
    private Stage atTruck(String k, float t) {
        Vec3 from = new Vec3(0, 1, -2.6), to = new Vec3(0, 0, 5);
        boolean in = k.startsWith("V_");
        float p = in ? 0 : k.equals("LEAP_OUT") ? Mth.clamp((t - 7) / 13, 0, 1) : 1;
        Vec3 at = in ? from : from.lerp(to, p).add(0, Math.sin(Math.PI * p) * 1.5 + (1 - p) * 0.3, 0);
        Stage.Body him = body(-1, at, 0, in ? 1.5F : 2.4F);
        Vec3 face = at.add(0, 1.83, 0), hr = him.local(0.7, 1, 0.3), hl = him.local(-0.7, 1, 0.3);
        if (in) {
            poser.pose("taco_vendor", "papon_npc.vendor_" + (k.equals("V_INSPECTING") ? "inspect" : k.substring(2).toLowerCase(Locale.ROOT)), t);
            face = poser.eyes(him, 1.5F);
        } else {
            poser.pose("papon_boss", "papon_boss." + k.toLowerCase(Locale.ROOT), t);
            face = poser.eyes(him, 1.5F);
            hr = poser.bone(him, 1.5F, "hand_r");
            hl = poser.bone(him, 1.5F, "hand_l");
        }
        Vec3 you = new Vec3(0, 0, in ? 3 : 11);
        return new Stage(k, t, him, face, hr, hl, him.up(0.4), List.of(), in ? 0 : 180, you, 180, Vec3.ZERO, 20, 20, new Vec3(0, 60, 0), new Vec3(0, 40, 40), null, null, null, null, null, null, List.of(body(-1, new Vec3(0, 0, 0.3), 180, 1.9F)), "");
    }

    static String clip(BossState s, float t) {
        boolean moving = Marks.moving(s, t);
        String n = switch (s) {
            case P2_ARRIVE -> "p2_arrive_sky";
            case P2_SHOWTIME -> "p2_groove";
            case P2_MARCH, P2_WAIT -> moving ? "p2_march" : "p2_wait";
            case P3_STALK, P3_TO_CAR -> moving ? "p3_stalk" : "p3_glare_hold";
            case P3_RETURN -> moving ? "p3_carry" : "p3_carry_hold";
            case P4_SERPENTS -> "p4_watch";
            case P4_RAGE -> "d_rage";
            case DEATH -> "p4_death";
            case P4_TOBAND -> "p4_walk";
            default -> s.name().toLowerCase(Locale.ROOT);
        };
        return "papon_boss." + n;
    }

    static float clipTime(BossState s, float t) { return s == P2_WAIT && t >= Marks.WAIT_ON ? t - Marks.WAIT_ON : t; }

    /** Him, posed by GeckoLib: each rig with his animations; points of its bones in the world. */
    List<String> scene() { return SCENES.get(name); }

    static final class Poser {
        private final Map<String, GeoSim.Actor> actors = new LinkedHashMap<>();
        private final Map<GeoSim.Actor, float[]> clocks = new java.util.HashMap<>();
        private GeoSim.Actor on;
        private Map<String, org.joml.Matrix4f> bones;
        private String was = "";
        private float clock, last = -1;

        void pose(String rig, String clip, float t) {
            try {
                on = actors.get(rig);
                if (on == null) {
                    BakedAnimations a = GeoSim.animations("assets/papon/animations/entity/" + clip.substring(0, clip.indexOf('.')) + ".animation.json");
                    actors.put(rig, on = new GeoSim.Actor("assets/papon/geo/entity/" + rig + ".geo.json", a, "animation.", 5));
                }
            } catch (IOException e) { throw new IllegalStateException(e); }
            clock++;
            String key = rig + clip;
            if (!key.equals(was) || t < last) on.play(clip, clock - t);   // a change of form in the middle of a clip goes on from there
            was = key;
            last = t;
            on.pose(clock);
            bones = on.matrices();
        }

        private Vec3 world(Stage.Body b, float scale, String bone) {
            org.joml.Matrix4f m = bones.get(bone);
            if (m == null) return null;
            software.bernie.geckolib.cache.object.GeoBone g = on.bone(bone);
            org.joml.Vector3f v = m.transformPosition(new org.joml.Vector3f(g.getPivotX() / 16F, g.getPivotY() / 16F, g.getPivotZ() / 16F));
            v.mul(scale).rotateY((180 - b.yaw()) * Mth.DEG_TO_RAD);
            return b.pos().add(v.x, v.y, v.z);
        }

        Vec3 bone(Stage.Body b, float scale, String bone) {
            Vec3 v = world(b, scale, bone);
            return v != null ? v : b.local(0, b.h() * 0.4, 0.5);
        }

        Vec3 eyes(Stage.Body b, float scale) {
            Vec3 r = world(b, scale, "eye_r"), l = world(b, scale, "eye_l");
            return r == null || l == null ? b.up(0.76) : r.lerp(l, 0.5);
        }
    }

    // ------------------------------------------------------------------ the sets

    private void ground(int from, int to) { set.add(new Solid.Box("ground", from, -2, from, to, 0, to, false)); }

    /** The truck as its structure file has it. */
    private void truck() throws IOException {
        ground(-30, 40);
        CompoundTag t = NbtIo.readCompressed(FightSim.class.getResourceAsStream("/data/papon/structures/taco_truck.nbt"));
        ListTag palette = t.getList("palette", Tag.TAG_COMPOUND), blocks = t.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag b = blocks.getCompound(i);
            String n = palette.getCompound(b.getInt("state")).getString("Name");
            if (n.endsWith("air") || n.contains("pane") || n.contains("carpet") || n.contains("lantern") || n.contains("chain") || n.contains("button") || n.contains("sign") || n.contains("banner")) continue;
            ListTag p = b.getList("pos", Tag.TAG_INT);
            double x = p.getInt(0) - 4.5, y = p.getInt(1), z = p.getInt(2) - 7.5;
            boolean half = n.contains("slab") || n.contains("trapdoor") || n.contains("stairs");
            set.add(new Solid.Box(n.substring(n.indexOf(':') + 1), x, y, z, x + 1, y + (half ? 0.5 : 1), z + 1, false));
        }
    }

    /** The coliseum's solid shape (Coliseum: the podium, the stands, the facade, the stage), in columns run together along x. */
    private void bowl(boolean dead) {
        int a = Coliseum.A * (dead ? 2 : 1), b = Coliseum.B * (dead ? 2 : 1), rx = a + 23, rz = b + 23;
        set.add(new Solid.Box("sand", -rx, -2, -rz, rx, 0, rz, false));
        for (int z = -rz; z <= rz; z++) {
            int run = -rx, h = 0;
            for (int x = -rx; x <= rx + 1; x++) {
                int now = x > rx ? 0 : height(x, z, a, b);
                if (now == h) continue;
                if (h > 0) set.add(new Solid.Box(h == 1 || h == 2 ? "stage" : h == Coliseum.PODIUM ? "podium" : h > 30 ? "facade" : "stands", run, 0, z, x, h, z + 1, false));
                run = x;
                h = now;
            }
        }
        double top = Coliseum.rowHeight(4) + 5;
        set.add(new Solid.Box("canopy", -6, top, -(b + 7.5), 7, top + 1, -(b + 2), false));
        for (int side : new int[]{-1, 1}) set.add(new Solid.Box("statue", side * (a + 5) - 2, Coliseum.PODIUM, -3, side * (a + 5) + 3, Coliseum.PODIUM + 13, 4, false));
    }

    private static int height(int x, int z, int a, int b) {
        double d = Coliseum.offset(x, z, a, b);
        if (d < 0) {
            boolean stage = Math.abs(x) <= 10 && z <= -b + 8 && Math.pow(x / 10.0, 2) + Math.pow((z + b) / 7.5, 2) <= 1;
            return !stage ? 0 : Math.abs(x) <= 7 && z <= -b + 2 ? 2 : 1;
        }
        if (d < 2) return Coliseum.PODIUM;
        if (d < 19) return Coliseum.rowHeight(Mth.clamp((int) Math.floor(d - 2), 0, Coliseum.ROWS - 1)) + 1;
        return d < 22 ? 34 : 0;
    }

    // ------------------------------------------------------------------ the film of it

    private void part(String key, int from) {
        int n = length(key, from);
        List<Stage> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(stage(key, from + i));
        Part p = new Part(key, end, from, l, FightTakes.film(l.get(0)));
        parts.add(p);
        List<Take> k = p.film.takes.stream().filter(x -> x.to > from && x.from < from + n && x.to > x.from).toList();
        for (int i = 0; i < k.size(); i++) {
            Take x = k.get(i);
            int f = i == 0 ? 0 : Math.max(0, Math.round(x.from - from)), t = i == k.size() - 1 ? n : Math.min(n, Math.round(x.to - from));
            if (t <= f) continue;
            Set<String> tags = new HashSet<>(x.tags());
            if (x.size == Take.Size.INSERT) tags.add("insert");
            if (x.isPov()) tags.addAll(List.of("see:him", "dutch"));
            String id = key + "." + x.name;
            for (int j = 2; named(id); j++) id = key + "." + x.name + "~" + j;
            takes.add(new com.groid.cine.sim.Take(end + f, end + t, id, com.groid.cine.sim.Take.Size.valueOf(x.size.name()), at -> shot(p, x, at), at -> x.shows, tags));
        }
        for (Object[] s : SAID.getOrDefault(key, new Object[0][])) {
            int at = s[0] instanceof Integer i ? i : beat((String) s[0], -1);
            String id = (String) s[1], who = s.length < 3 ? "him" : s[2] == BandRole.SINGER ? "singer" : "band:" + s[2];
            if (at < from || at >= from + n || key.equals("P2_WAIT") && from > 0 || id.equals(name.equals("storm") ? "p4_stage3" : "p4_stage2")) continue;
            int ticks = Math.min(s.length < 3 ? VoiceLines.ticks(id, 40) : 30, from + n - at);
            // a long speech is cut between its phrases, as in a scene
            beats.add(new Beat(end + at - from, ticks, Beat.Kind.LINE, who, id, ticks > 70 ? Set.of("reaction cut") : Set.of()));
        }
        end += n;
    }

    private boolean named(String s) { return takes.stream().anyMatch(x -> x.name().equals(s)); }

    /** The camera at the scene's {@code t}: the take's own picture, off what the game knew then. */
    private static Shot shot(Part p, Take k, float t) {
        float u = p.from + t - p.at;
        return p.film.shot(k, p.by(u), u);
    }

    private Stage stage(float t) {
        Part last = parts.get(0);
        for (Part p : parts) if (t >= p.at) last = p;
        return Stage.Reel.of(last.stages).at(last.from + t - last.at);
    }

    @Override public String name() { return "The fight: " + name; }

    @Override public int end() { return end; }

    @Override public List<com.groid.cine.sim.Take> takes() { return takes; }

    @Override public List<Beat> beats() { return beats; }

    @Override public Solid set() { return set; }
    /** The top of whatever is under somebody standing at {@code p} (a step up counts). */
    double floor(Vec3 p) {
        double y = -99;
        for (Solid.Box b : set.near(p.add(0, 1, 0), p.add(0, -6, 0))) if (p.x >= b.x0() && p.x < b.x1() && p.z >= b.z0() && p.z < b.z1() && b.y1() <= p.y + 0.9) y = Math.max(y, b.y1());
        return y;
    }

    /** A Papon is all head: his face is this much of his height (finale/FinaleScene). */
    private static final double FACE = 0.4;

    private static Subject papon(String id, Vec3 eyes, Stage.Body b) { return Subject.person(id, eyes, b.pos(), b.h(), b.yaw()).head(FACE * b.h()); }

    private static String role(Stage.Body b) { return b.role() == BandRole.SINGER.ordinal() ? "singer" : "band:" + BandRole.values()[b.role()]; }

    @Override
    public Map<String, Subject> subjects(float t) {
        Stage s = stage(t);
        Map<String, Subject> out = new LinkedHashMap<>();
        out.put("him", papon("him", s.face(), s.him()));
        out.put("you", Subject.person("you", s.you().add(0, 1.62, 0), s.you(), 1.8, s.youYaw()));
        for (Stage.Body b : s.band()) out.put(role(b), papon(role(b), b.up(0.7), b));
        if (!s.band().isEmpty()) out.put("band", Subject.object("band", s.bandMiddle().add(0, 1.4, 0), 3));
        if (s.car() != null) out.put("car", Subject.object("car", s.car().pos().add(0, 0.8, 0), 1.6));
        out.put("moon", Subject.object("moon", s.moon(), 40));
        out.put("throne", Subject.object("throne", s.throne().add(0, 1.5, 0), 3));
        if (!s.dancers().isEmpty()) out.put("dancers", Subject.object("dancers", Stage.middle(s.dancers()).add(0, 1.2, 0), 2.4));
        for (com.groid.cine.sim.Take k : takes) if (t >= k.from() && t < k.to()) for (String w : k.subjects().apply(t)) out.computeIfAbsent(w, x -> Subject.object(x, s.centre(), 1).hidden());
        return out;
    }

    @Override
    public List<Solid.Body> bodies(float t) {
        Stage s = stage(t);
        List<Solid.Body> out = new ArrayList<>();
        out.add(new Solid.Body("him", s.him().pos(), s.him().yaw(), s.him().h() * 0.31, s.him().h() * 0.25, 0, s.him().h()));
        out.add(new Solid.Body("you", s.you(), s.youYaw(), 0.3, 0.25, 0, 1.8));
        for (Stage.Body b : s.band()) out.add(new Solid.Body(role(b), b.pos(), b.yaw(), b.h() * 0.3, b.h() * 0.22, 0, b.h()));
        if (s.car() != null) out.add(new Solid.Body("car", s.car().pos(), s.car().yaw(), CaravanEntity.HALF_WIDTH, CaravanEntity.HALF_LENGTH, 0, 1.6));
        return out;
    }

    private final HarshRules harsh = new HarshRules();

    @Override
    public void sample(com.groid.cine.sim.Critic c, com.groid.cine.sim.Sample s) { harsh.sample(s); }

    @Override
    public void check(com.groid.cine.sim.Critic c) { harsh.check(c, this); }

    // ------------------------------------------------------------------ run

    static Simulator.Result run(String scene) throws IOException { return new Simulator(new FightSim(scene)).step(0.5F).noFrames().out(Path.of("build/fight"), scene).run(); }

    public static void main(String[] args) throws Exception {
        boolean ok = true;
        if (args.length > 0 && args[0].equals("--draw")) {
            FightDraw.main(java.util.Arrays.copyOfRange(args, 1, args.length));
            System.exit(0);
        }
        for (String s : args.length > 0 ? List.of(args) : SCENES.keySet()) {
            Simulator.Result r = run(s);
            ok &= r.passes();
            System.out.printf(Locale.ROOT, "%-10s %s, %d failures, %d warnings (build/fight/%s_report.txt), %.1f s%n", s, r.passes() ? "PASS" : "FAIL", r.critic().of(Critic.Severity.FAIL).size(),
                    r.critic().of(Critic.Severity.WARN).size(), s, r.seconds());
        }
        System.exit(ok ? 0 : 1);
    }
}
