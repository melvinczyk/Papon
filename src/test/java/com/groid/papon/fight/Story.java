package com.groid.papon.fight;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.GodScene;
import com.groid.papon.boss.TaleScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.Song;
import com.groid.papon.boss.VoiceLines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.boss.BossState.*;

/**
 * What the server does with him in a cutscene, tick by tick (PaponBossEntity's tick methods of each state: where he goes, how fast he turns, what
 * he says), the middle of the sand at 0 0 0 and one challenger who stands where the blow left them.
 */
final class Story {
    record Tick(BossState state, int t, int form, Vec3 at, float yaw, Vec3 head) {}
    record Said(int at, int ticks, String line, String who) {}

    static final Map<String, List<BossState>> SCENES = new LinkedHashMap<>();

    static {
        // his whole entrance is one scene, as it plays: the unmasking, the leap, the tequila, the roar
        SCENES.put("truck", List.of(TRUCK, LEAP_OUT, CHUG, ROAR));
        // three quarters of him gone: the blood, the apron, the salt, the scream, wherever the fight was (boss/SaltScene)
        SCENES.put("salt", List.of(P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM));
        // his coliseum, and his band asleep in it, to the count (boss/WakeScene)
        SCENES.put("wake", List.of(P2_ARRIVE, P2_NOTICE, P2_MARCH, P2_WAKE, P2_WAIT, P2_KICK, P2_COUNT));
        // the guitar, his apology, the whole house, one girl, "where were we?", to the first sung word: one scene (boss/AuraScene)
        SCENES.put("apology", List.of(P2_SHOWTIME, P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME));
        // the guitar in his fist, his song, his wings, his car, GO (boss/GodScene)
        SCENES.put("god", List.of(P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_VERDICT, P3_TOSS, P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO));
        // the scar, Ignis, the throne, the warrior, the coupon, Moctezuma, the moon (boss/TaleScene)
        SCENES.put("tale", List.of(P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE));
        /** The last of him: the souls, the dark, the Final Guardian (GuardianScene). */
        SCENES.put("guardian", List.of(P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS, P4_GOODTIME));
        // the last blow, who you are, goodbye, the world without him, your seat, the farewell (boss/DeathScene)
        SCENES.put("death", List.of(P5_FALL, P5_YOU, P5_GOODBYE, P5_LOOSE, P5_THRONE, P5_FAREWELL));
        // his ghost at his own window (boss/ShopScene), on the truck's set
        SCENES.put("open", List.of(P6_OPEN));
    }

    final List<Tick> ticks = new ArrayList<>();
    final List<Said> said = new ArrayList<>();
    final Vec3 you;
    private Vec3 at;
    private float yaw;

    static int beat(String k, int or) { return VoiceLines.beat(k, or); }

    Story(String name) {
        you = name.equals("truck") ? new Vec3(0.8, 0, 3.4) : AuraScene.YOU;
        at = new Vec3(3.5, 0, -12);
        yaw = toward(new Vec3(0, 0, -16));
        if (name.equals("truck") || name.equals("open")) {
            // the truck's set: the window at 0 0 0, the line out along +z
            at = new Vec3(0, 1, -2.6);
            yaw = 0;
        }
        for (BossState s : SCENES.get(name)) play(s);
    }

    /** The tequila's part of the entrance: he is out in the road, turned round to you. */
    static boolean road(BossState s) { return s == CHUG || s == ROAR; }

    /** Your mark (Cinematic.yourMark). */
    Vec3 you(BossState s) { return road(s) ? new Vec3(1.2, 0, 2.4) : you; }

    /** The tick a state starts on, or none. */
    int start(BossState s) {
        for (int i = 0; i < ticks.size(); i++) if (ticks.get(i).state() == s) return i;
        return -1;
    }

    static int length(BossState s) {
        if (s.theEnd()) return com.groid.papon.boss.DeathScene.length(s);
        if (com.groid.papon.boss.SaltScene.on(s)) return com.groid.papon.boss.SaltScene.end(s) - com.groid.papon.boss.SaltScene.from(s);
        if (com.groid.papon.boss.WakeScene.on(s)) return com.groid.papon.boss.WakeScene.length(s);
        return switch (s) {
            case P6_OPEN -> com.groid.papon.boss.ShopScene.length();
            case TRUCK -> beat("truck.end", s.duration);
            case CHUG -> beat("tequila.end", s.duration);
            case ROAR -> 30;                     // (the cutscene lets go of the camera there)
            case P2_APOLOGY -> beat("apology.end", s.duration);
            case P2_RESUME -> beat("resume.total", s.duration);
            case P2_HYPE -> beat("hype.total", s.duration);
            case P2_ROSE -> beat("rose.total", s.duration);
            case P3_RETURN -> beat("quiet.end", s.duration);
            case P3_BLACKOUT -> beat("gold.end", s.duration);
            case P3_SERENADE -> beat("serenade.end", s.duration);
            case P3_ASCEND -> beat("ascend.end", s.duration);
            case P3_VERDICT -> beat("verdict.end", s.duration);
            case P3_TOSS -> beat("toss.end", s.duration);
            case P3_TO_CAR -> beat("car.end", s.duration);
            case P3_CRUSH -> beat("crush.end", s.duration);
            case P3_SHOWCAR -> beat("showcar.end", s.duration);
            case P3_GO -> beat("go.end", s.duration);
            case P4_FALL -> beat("p4.fall_end", s.duration);
            case P4_RISEUP -> beat("p4.riseup_end", s.duration);
            case P4_IGNIS -> beat("p4.ignis_end", s.duration);
            case P4_PROPHECY -> beat("p4.prophecy_end", s.duration);
            case P4_THRONE -> beat("p4.throne_end", s.duration);
            case P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS -> com.groid.papon.boss.GuardianScene.length(s);
            case P4_GOODTIME -> com.groid.papon.boss.GuardianScene.length(s) + 14;       // (and the first word)
            default -> s.duration;
        };
    }

    private float toward(Vec3 p) { return (float) (Mth.atan2(p.z - at.z, p.x - at.x) * Mth.RAD_TO_DEG) - 90F; }

    private void turn(Vec3 p, float most) { yaw += Mth.clamp(Mth.wrapDegrees(toward(p) - yaw), -most, most); }

    /** A step of his own legs at a move control's speed (0.42 the attribute; ground friction 0.546). */
    private double pace, speed;

    private void walk(Vec3 to, double k, double till) {
        Vec3 d = to.subtract(at).multiply(1, 0, 1);
        boolean go = d.length() > till;
        double a = 0.42 * k;
        pace = pace * 0.546 + (go ? a * a : 0);
        if (d.length() > 1e-3 && pace > 1e-4) at = at.add(d.normalize().scale(Math.min(pace, d.length())));
        if (go) turn(to, 90);
    }

    private static com.google.gson.JsonObject band;

    /** One of the band's lines, in ticks (voice/band.json). */
    private static int band(String line) {
        if (band == null) try (var r = new java.io.InputStreamReader(com.groid.cine.sim.geo.GeoSim.resource("assets/papon/voice/band.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            band = com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        var l = band.getAsJsonObject("lines").getAsJsonArray(line);
        return l == null ? 40 : (int) Math.ceil(l.size() / band.get("rate").getAsFloat() * 20);
    }

    private void say(int t, String line, String who) {
        VoiceLines.Line l = VoiceLines.line(line);
        said.add(new Said(ticks.size(), who.equals("singer") || who.equals("band") ? band(line) : l == null ? 40 : l.ticks(), line, who));
    }

    private void play(BossState s) {
        Vec3 throne = new Vec3(0, Coliseum.rowHeight(3) + 2, -Math.round(Coliseum.B + 2 + 3.5));
        Vec3 moon = new Vec3(0, Math.sin(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST, -Math.cos(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST);
        Vec3 head = null, f;
        int n = length(s), form = s.intro() || s == ROAR ? 0 : s.ordinal() < P3_KNOCKBACK.ordinal() || s == P2_ROSE ? 2 : 3;
        for (int t = 0; t < n; t++) {
            switch (s) {
                case TRUCK -> {
                    for (String l : new String[]{"look", "where", "fraud", "who", "well", "manager"}) if (t == beat("truck." + l, -1)) say(t, "truck_" + l, "him");
                    if (t == beat("truck.chef", -1)) say(t, "truck_chef", "little");
                }
                case P6_OPEN -> { for (String[] l : com.groid.papon.boss.ShopCues.LINES) if (t == com.groid.papon.boss.ShopScene.at(l[0])) say(t, l[1], "him"); }
                case LEAP_OUT -> {
                    double p = Mth.clamp((t - 7) / 13.0, 0, 1);
                    at = new Vec3(0, 1.5, -0.7).lerp(new Vec3(1.2, 0, 5.6), p).add(0, Math.sin(Math.PI * p) * 2.4, 0);
                }
                case CHUG -> {
                    at = new Vec3(1.2, 0, 5.6);         // (PaponBossEntity.tickChug)
                    yaw = 180 - com.groid.papon.boss.TequilaCues.turn(t);
                    if (t == beat("tequila.cheers", -1)) say(t, "salud", "him");
                    if (t == beat("tequila.lives", -1)) say(t, "tequila_lives", "him");
                }
                case P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM -> {        // (PaponBossEntity.tickSalt)
                    int c = (int) com.groid.papon.boss.SaltScene.clock(s, t);
                    at = Vec3.ZERO;
                    yaw = 0;
                    form = com.groid.papon.boss.SaltScene.form(c);
                    for (String l : new String[]{"bleed", "enough", "salt", "golden"}) if (c == com.groid.papon.boss.SaltScene.at(l)) say(t, l, "him");
                }
                case P2_ARRIVE, P2_NOTICE, P2_MARCH, P2_WAKE, P2_WAIT, P2_KICK, P2_COUNT -> {        // (tickCall)
                    int c = (int) com.groid.papon.boss.WakeScene.clock(s, t);
                    at = com.groid.papon.boss.WakeScene.stand(c);
                    yaw = com.groid.papon.boss.WakeScene.yaw(c);
                    form = 2;
                    for (String[] l : new String[][]{{"welcome", "welcome"}, {"ready", "listos"}, {"music", "musica"}, {"ask", "maestro"}, {"yell", "despierten"}, {"moment", "momentito"}, {"oh", "ay"}, {"too", "gordo"}})
                        if (c == com.groid.papon.boss.WakeScene.at(l[0])) say(t, l[1], "him");
                    for (Object[] l : com.groid.papon.boss.WakeScene.SAID) if (c == com.groid.papon.boss.WakeScene.at((String) l[0]) + (Integer) l[1]) say(t, (String) l[2], "band");
                    if (s == P2_COUNT && t == 34) say(t, "count", "singer");
                }
                case P2_SHOWTIME -> { at = AuraScene.stand(0); yaw = 0; }
                case P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME -> {     // (PaponBossEntity.tickAura)
                    int c = (int) AuraScene.clock(s, t);
                    at = AuraScene.stand(c);
                    yaw = AuraScene.yaw(c);
                    if (c == beat("apology.line", 28)) say(t, "apology", "him");
                    if (c == AuraScene.at("listen")) say(t, "charm1", "him");
                    if (c == AuraScene.at("ole")) say(t, "charm5", "him");
                    if (c == AuraScene.at("wild")) say(t, "landed1", "him");
                    if (c == AuraScene.at("where") + 2) say(t, "resume", "him");
                }
                case P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_VERDICT, P3_TOSS, P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO -> {
                    at = GodScene.stand(s, t);                       // (godScene)
                    yaw = GodScene.yaw(s, t);
                    form = s == P3_RETURN || s == P3_BLACKOUT || s == P3_SERENADE && t < beat("serenade.hit1", 0) ? 2 : 3;
                    String[] l = switch (s) {
                        case P3_ASCEND -> new String[]{"ascend.god", "p3_god"};
                        case P3_VERDICT -> new String[]{"verdict.line", "mystyle"};
                        case P3_CRUSH -> t < beat("crush.lift", 0) ? new String[]{"crush.upgrade", "upgrade"} : new String[]{"crush.out", "p3_out"};
                        case P3_SHOWCAR -> new String[]{"showcar.line", "p3_new"};
                        case P3_GO -> new String[]{"go.line", "go"};
                        default -> null;
                    };
                    if (l != null && t == beat(l[0], -1)) say(t, l[1], "him");
                    if (s == P3_ASCEND && t == beat("ascend.band", 0) + 6) say(t, "p3_wings", "band");
                }
                case P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE -> {
                    at = TaleScene.stand(s, t);                       // (taleScene)
                    yaw = TaleScene.yaw(s, t);
                    String[][] lines = {{"scar", "p4_scar"}, {"howgot", "p4_howgot"}, {"ignis", "p4_ignis"}, {"askme", "tale_askme"}, {"years", "p4_years"}, {"throne", "p4_throne"}, {"carved", "p4_carved"}, {"warrior", "p4_warrior"},
                            {"coupon", "tale_coupon"}, {"moctezuma", "p4_moctezuma"}, {"gates", "p4_gates"}, {"mistake", "p4_mistake"}, {"prophecy", "p4_prophecy"}, {"lunaknows", "p4_lunaknows"}};
                    int[] of = switch (s) { case P4_FALL -> new int[]{0, 1}; case P4_RISEUP -> new int[]{1, 2}; case P4_IGNIS -> new int[]{2, 4}; case P4_PROPHECY -> new int[]{4, 9}; default -> new int[]{9, 14}; };
                    for (int i = of[0]; i < of[1]; i++) if (t == TaleScene.at(lines[i][0])) say(t, lines[i][1], "him");
                    int thrown = beat("p4.throw", 109), thud = beat("p4.thud", 122);
                    if (s == P4_IGNIS && t >= thrown) {
                        f = Vec3.directionFromRotation(0, yaw);
                        head = at.add(0, 3.24 * 0.7, 0).add(f.scale(1.82 * 0.6)).lerp(TaleScene.LANDS, Mth.clamp((t - thrown) / (double) (thud - thrown), 0, 1));
                    }
                }
                case P4_BRETHREN, P4_SOULS, P4_HALFBAKED, P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR, P4_MUCHACHAS, P4_GOODTIME -> {
                    at = com.groid.papon.boss.GuardianScene.stand(s, t);        // (guardianScene)
                    yaw = com.groid.papon.boss.GuardianScene.yaw(s, t);
                    form = com.groid.papon.boss.GuardianScene.risen(s, t) ? 4 : 3;
                    for (Object[] l : new Object[][]{{P4_BRETHREN, "brethren", 0, "p4_brethren"}, {P4_BRETHREN, "grant", 0, "p4_grant"}, {P4_SOULS, "feel", 0, "p4_feel"}, {P4_HALFBAKED, "halfbaked", 0, "p4_halfbaked"}, {P4_HALFBAKED, "guardian", 0, "p4_guardian"},
                            {P4_HALFBAKED, "flash", 0, "p4_burst"}, {P4_BOW, "bowline", 0, "p4_bow"}, {P4_TALKING, "talking", 0, "p4_talking"}, {P4_HONOR, "honor", 0, "p4_honor"}, {P4_MUCHACHAS, "muchachas", 0, "p4_muchachas"}, {P4_MUCHACHAS, "twirl_line", 0, "p4_twirl"},
                            {P4_GOODTIME, "goodtime", 0, "p4_goodtime"}, {P4_GOODTIME, "dance", 0, "last_dance"}}) if (l[0] == s && t == beat("p4." + l[1], -1) + (int) l[2]) say(t, (String) l[3], "him");
                    for (Object[] l : new Object[][]{{P4_SOULS, com.groid.papon.boss.GuardianScene.soulAt(9) + 14, "p4_bones"}, {P4_HALFBAKED, beat("p4.hyped", 0) + 2, "p4_hype_look"}, {P4_SERPENTS, 14, "p4_hype_serp"}, {P4_SERPENTS, 112, "p4_hype_epic"}, {P4_SERPENTS, 160, "p4_ay"},
                            {P4_TOBAND, 10, "p4_hype_last"}, {P4_TOBAND, 62, "p4_hype_andale"}, {P4_HONOR, beat("p4.farewell_a", 0), "p4_honor_a"}, {P4_HONOR, beat("p4.farewell_b", 0), "p4_honor_b"}, {P4_HONOR, beat("p4.farewell_c", 0), "p4_honor_c"}, {P4_HONOR, beat("p4.nod", 0), "p4_listo"}})
                        if (l[0] == s && t == (int) l[1]) say(t, (String) l[2], l[2].equals("p4_honor_b") || l[2].equals("p4_listo") ? "singer" : "band");
                }
                case P5_FALL, P5_YOU, P5_GOODBYE, P5_LOOSE, P5_THRONE, P5_FAREWELL -> {
                    at = com.groid.papon.boss.DeathScene.stand(s, t);          // (endScene)
                    yaw = com.groid.papon.boss.DeathScene.yaw(s, t);
                    form = com.groid.papon.boss.DeathScene.skull(s, t) ? 4 : 3;
                    for (com.groid.papon.boss.DeathCues.Said l : com.groid.papon.boss.DeathCues.LINES) if (l.in() == s && t == com.groid.papon.boss.DeathScene.at(l.beat())) say(t, l.line(), "him");
                }
                default -> {}
            }
            ticks.add(new Tick(s, t, form, at, yaw, head));
        }
    }
}
