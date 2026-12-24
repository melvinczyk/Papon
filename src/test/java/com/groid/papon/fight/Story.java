package com.groid.papon.fight;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.GodScene;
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
        SCENES.put("guardian", List.of(P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE, P4_BRETHREN));
    }

    final List<Tick> ticks = new ArrayList<>();
    final List<Said> said = new ArrayList<>();
    final Vec3 you;
    private Vec3 at;
    private float yaw;

    static int beat(String k, int or) { return VoiceLines.beat(k, or); }

    Story(String name) {
        boolean p4 = name.equals("guardian");
        you = name.equals("truck") ? new Vec3(0.8, 0, 3.4) : p4 ? new Vec3(2.5, 0, 12.5) : AuraScene.YOU;
        at = p4 ? new Vec3(1, 0, 6.5) : new Vec3(3.5, 0, -12);
        yaw = p4 ? toward(you) : toward(new Vec3(0, 0, -16));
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
        Vec3 from = at, away = at.subtract(you).multiply(1, 0, 1).normalize(), land = at.add(away.scale(9)), skid = land.add(away.scale(2.4));
        Vec3 moon = new Vec3(0, Math.sin(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST, -Math.cos(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST);
        Vec3 head = null, f = Vec3.directionFromRotation(0, yaw), hand = null, lands = null;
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
                case P4_FALL -> {
                    int down = beat("p4.land", 14);
                    double k = Math.min(1, t / (double) down), q = Mth.clamp((t - down) / 10.0, 0, 1);
                    at = t <= down ? from.lerp(land, 1 - (1 - k) * (1 - k)).add(0, Math.sin(k * Math.PI) * 3.2, 0) : land.lerp(skid, 1 - (1 - q) * (1 - q));
                    if (t == beat("p4.scar", 76)) say(t, "p4_scar", "him");
                }
                case P4_RISEUP -> {
                    if (t > 20) turn(you, 4);
                    if (t == beat("p4.howgot", 52)) say(t, "p4_howgot", "him");
                }
                case P4_IGNIS -> {
                    turn(you, 3);
                    int thrown = beat("p4.throw", 109), thud = beat("p4.thud", 122);
                    if (t == beat("p4.ignis", 34)) say(t, "p4_ignis", "him");
                    if (t == thrown) {
                        f = Vec3.directionFromRotation(0, yaw);
                        hand = at.add(0, 3.24 * 0.7, 0).add(f.scale(1.82 * 0.6));
                        lands = at.add(f.scale(4.5)).add(new Vec3(-f.z, 0, f.x).scale(1.2));
                    }
                    if (hand != null) head = hand.lerp(lands, Mth.clamp((t - thrown) / (double) (thud - thrown), 0, 1));
                    if (t == beat("p4.met", 138)) say(t, "p4_met", "him");
                }
                case P4_PROPHECY -> {
                    int look = beat("p4.throne_look", 119), carved = beat("p4.carved", 262);
                    walk(Vec3.ZERO, 0.26, t < look ? 3 : 1e9);
                    if (t >= look && t < carved - 10) turn(throne, 3);
                    else if (t >= carved - 10) turn(you, 3);
                    if (t == beat("p4.years", 10)) say(t, "p4_years", "him");
                    if (t == beat("p4.throne", 133)) say(t, "p4_throne", "him");
                    if (t == carved) say(t, "p4_carved", "him");
                    if (t == beat("p4.warrior", 368)) say(t, "p4_warrior", "him");
                }
                case P4_THRONE -> {
                    int mistake = beat("p4.mistake", 395), up = beat("p4.moon", 573);
                    if (t < mistake - 10) turn(you.add(Vec3.directionFromRotation(0, yaw + 70).scale(6)), 1.5F);
                    else if (t < up) turn(you, 5);
                    else turn(moon, 360);
                    if (t == beat("p4.moctezuma", 18)) say(t, "p4_moctezuma", "him");
                    if (t == beat("p4.gates", 249)) say(t, "p4_gates", "him");
                    if (t == mistake) say(t, "p4_mistake", "him");
                    if (t == beat("p4.prophecy", 617)) say(t, "p4_prophecy", "him");
                    if (t == beat("p4.lunaknows", 712)) say(t, "p4_lunaknows", "him");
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
