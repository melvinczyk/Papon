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
        // the guitar, his apology, the aura farm, "where were we?", and the stands worked up to the first sung word: one scene
        SCENES.put("apology", List.of(P2_SHOWTIME, P2_APOLOGY, P2_RESUME, P2_HYPE));
        // the guitar in his fist, his song, his wings, his car, GO (boss/GodScene)
        SCENES.put("god", List.of(P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_VERDICT, P3_TOSS, P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO));
        // the scar, Ignis, the throne, the warrior, the coupon, Moctezuma, the moon (boss/TaleScene)
        SCENES.put("tale", List.of(P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE));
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
        if (name.equals("truck")) {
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
        return switch (s) {
            case TRUCK -> beat("truck.end", s.duration);
            case CHUG -> beat("tequila.end", s.duration);
            case ROAR -> 30;                     // (the cutscene lets go of the camera there)
            case P2_APOLOGY -> beat("apology.end", s.duration);
            case P2_RESUME -> beat("resume.total", s.duration);
            case P2_HYPE -> P2_HYPE_LENGTH;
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
            case P4_BRETHREN -> beat("p4.brethren_end", s.duration);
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

    private void say(int t, String line, String who) {
        VoiceLines.Line l = VoiceLines.line(line);
        said.add(new Said(ticks.size(), l == null ? 40 : l.ticks(), line, who));
    }

    private void play(BossState s) {
        Vec3 throne = new Vec3(0, Coliseum.rowHeight(3) + 2, -Math.round(Coliseum.B + 2 + 3.5));
        Vec3 moon = new Vec3(0, Math.sin(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST, -Math.cos(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST);
        Vec3 head = null, f;
        int n = length(s), form = s.intro() || s == ROAR ? 0 : s.ordinal() < P3_KNOCKBACK.ordinal() ? 2 : 3;
        for (int t = 0; t < n; t++) {
            switch (s) {
                case TRUCK -> {
                    for (String l : new String[]{"look", "where", "fraud", "who", "well", "manager"}) if (t == beat("truck." + l, -1)) say(t, "truck_" + l, "him");
                    if (t == beat("truck.chef", -1)) say(t, "truck_chef", "little");
                }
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
                case P2_SHOWTIME -> { at = AuraScene.stand(0); yaw = 0; }
                case P2_APOLOGY -> {
                    int line = beat("apology.line", 30);           // (PaponBossEntity.tickApology)
                    at = AuraScene.stand(t);
                    yaw = AuraScene.yaw(t);
                    if (t == line) say(t, "apology", "him");
                }
                case P2_RESUME -> {
                    yaw = AuraScene.yaw(beat("apology.end", 0));
                    if (t == beat("resume.line", 2)) say(t, "resume", "him");
                }
                case P2_HYPE -> {                                     // (tickHype)
                    yaw = AuraScene.hypeYaw(t);
                    if (t == 10) say(t, "charm1", "him");
                    if (t == 78) say(t, "landed1", "him");
                    if (t == 148) say(t, "charm5", "him");
                }
                case P3_RETURN, P3_BLACKOUT, P3_SERENADE, P3_ASCEND, P3_VERDICT, P3_TOSS, P3_TO_CAR, P3_CRUSH, P3_SHOWCAR, P3_GO -> {
                    at = GodScene.stand(s, t);                       // (godScene)
                    yaw = GodScene.yaw(s, t);
                    form = s == P3_RETURN || s == P3_BLACKOUT && t < beat("gold.note1", 0) ? 2 : 3;
                    String[] l = switch (s) {
                        case P3_ASCEND -> new String[]{"ascend.god", "p3_god"};
                        case P3_VERDICT -> new String[]{"verdict.line", "mystyle"};
                        case P3_CRUSH -> t < beat("crush.lift", 0) ? new String[]{"crush.upgrade", "upgrade"} : new String[]{"crush.out", "p3_out"};
                        case P3_SHOWCAR -> new String[]{"showcar.line", "p3_new"};
                        case P3_GO -> new String[]{"go.line", "go"};
                        default -> null;
                    };
                    if (l != null && t == beat(l[0], -1)) say(t, l[1], "him");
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
                case P4_BRETHREN -> {
                    if (t < beat("p4.grant", 114)) turn(you.normalize().scale(60), 3);
                    else turn(moon, 4);
                    if (t == beat("p4.brethren", 14)) say(t, "p4_brethren", "him");
                    if (t == beat("p4.grant", 114)) say(t, "p4_grant", "him");
                }
                default -> {}
            }
            ticks.add(new Tick(s, t, form, at, yaw, head));
        }
    }
}
