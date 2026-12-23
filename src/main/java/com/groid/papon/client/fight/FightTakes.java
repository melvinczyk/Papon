package com.groid.papon.client.fight;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.SpiritGiantEntity;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.client.fight.Lens.View;
import com.groid.papon.client.fight.Lens.Who;
import com.groid.papon.client.fight.Stage.Body;
import com.groid.papon.client.fight.Take.Size;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

import static com.groid.papon.client.fight.Lens.*;
import static com.groid.papon.client.fight.Take.Size.*;

/**
 * Every cutscene of the fight, take by take, cut on the beats of his lines ({@link VoiceLines}). How they are shot
 * (CinematicEngine/docs/DIRECTING.md, docs/FIGHT_CINEMATICS.md): faces to the lens and close, the room thrown out of focus behind them;
 * from below when he has the power and from above when he has lost it; every cut changes the size and the side; something near the lens
 * in the wide ones (a head, a shoulder, the sand); moves eased, stillness where it is quiet; one jolt on a blow, never a shake.
 */
public final class FightTakes {
    private FightTakes() {}

    public static final int ROAR_LENGTH = 62;
    private static final float ON = 9999;

    private static final Map<String, BiConsumer<Book, Stage>> SCENES = new LinkedHashMap<>();

    /** The takes of one state being listed. */
    private static final class Book {
        final List<Take> l = new ArrayList<>();
        Take take(String name, float from, float to, Size size, Take.Fn fn) {
            Take t = new Take(name, from, to, size, fn);
            l.add(t);
            return t;
        }
    }

    public static Film film(Stage s) {
        Book b = new Book();
        BiConsumer<Book, Stage> c = SCENES.get(s.key());
        if (c != null) c.accept(b, s);
        return new Film(s.key(), b.l);
    }

    private static float beat(String k, int or) { return VoiceLines.beat(k, or); }

    private static final Who YOU = new Who(s -> s.you().add(0, 1.55, 0), Stage::youYaw, s -> 1.8F);
    private static final Who SINGER = member(BandRole.SINGER.ordinal());
    private static final Who FEET = new Who(s -> s.him().up(0.08), s -> s.him().yaw(), s -> s.him().h());

    private static final int GOLD = 0xFFB040, BLOOD = 0x7A0A0A, COLD = 0x20304A, NIGHT = 0x101A3A, JADE = 0x1E6B4A, DUSK = 0x7A3A18;

    /** 1 falling to 0 over {@code n} ticks from {@code at}. */
    private static Take.Curve burst(float at, float n, float peak) { return t -> t < at ? 0 : peak * Math.max(0, 1 - (t - at) / n); }

    private static Take.Curve rise(float at, float n) { return t -> Mth.clamp((t - at) / n, 0, 1); }

    /** An eye shutting and opening round {@code at}. */
    private static float blink(float t, float at, float half) { return Mth.clamp(1.25F - Math.abs(t - at) / half, 0, 1); }

    // ------------------------------------------------------------------ the unmasking

    static {
        SCENES.put("V_EXPOSED", (b, s) -> {
            // the street: his lit window, everyone gone, and you
            b.take("caught", 0, 40, WIDE, move(0, 0, 40, HIM, view(7.4, -34, -4).fov(46), view(5.4, -25, -2).fov(44))).show("him");
            b.take("sweat", 40, 86, CLOSE, vertigo(40, 41, 84, HIM, view(0.95, -5, 1), 26, 58)).grade(COLD, 0.10F).hand(0.02F).show("him");
        });
        SCENES.put("V_UNMASK", (b, s) -> {
            b.take("fingers", 0, 14, INSERT, move(0, 0, 14, HIM.at(-0.12), view(0.6, -34, -4).fov(34), view(0.52, -28, -3).fov(34))).show("him");
            b.take("rip", 14, 73, CLOSE, move(14, 16, 70, HIM, view(1.25, -12, 3).fov(50), view(0.92, -5, 5).fov(46))).punch(20, 6).jolt(20, 0.3F).show("him");
            // the light comes off it
            b.take("norwood", 73, ON, MEDIUM, move(73, 73, 106, HIM.at(0.12), view(1.8, -40, -9).fov(34), view(1.4, -30, -15).fov(34))).grade(GOLD, 0.10F).flash(burst(74, 6, 0.4F)).show("him");
        });
        SCENES.put("V_REALIZE", (b, s) -> {
            b.take("a_draught", 0, 37, FULL, move(0, 0, 37, HIM, view(3.0, -14, 3).fov(40), view(2.8, -9, 3).fov(40))).grade(COLD, 0.08F).show("him");
            b.take("everyone_saw", 37, ON, EXTREME, (r, t) -> Cam.dutch(vertigo(37, 40, 86, HIM, view(0.66, 4, 2), 58, 24).at(r, t), 7 * Cam.ease(Mth.clamp((t - 38) / 44, 0, 1))))
                    .grade(COLD, 0.14F).vignette(0.45F).tag("dutch").show("him");
        });
        SCENES.put("V_RAGE", (b, s) -> {
            b.take("boil", 0, 31, CLOSE, move(0, 0, 31, HIM, view(1.05, -36, 4), view(0.8, -28, 5))).hand(0.03F).grade(BLOOD, 0.2F).vignette(0.6F, 0x3A0000).show("him");
            b.take("bellow", 31, ON, MEDIUM, move(31, 32, 46, HIM, view(1.4, -8, 6).fov(56), view(2.1, -12, 8).fov(60))).jolt(34, 0.6F, 5).show("him");
        });

        // -------------------------------------------------------------- his entrance
        SCENES.put("LEAP_OUT", (b, s) ->
            // from the kerb, low: out through the window at you
            b.take("out", 0, 30, MEDIUM, still(0, q -> q.you().add(q.him().right().scale(-4.4)).add(q.him().forward().scale(-0.4)).add(0, 0.55, 0), q -> q.him().up(0.42), 44)).jolt(20, 0.5F).show("him"));
        SCENES.put("CHUG", (b, s) -> {
            b.take("bottle", 0, 34, FULL, move(0, 0, 34, HIM, view(3.6, -56, 5), view(2.9, -44, 6))).show("him");
            b.take("glug", 34, 72, CLOSE, move(34, 34, 72, HIM, view(1.25, -34, 15), view(0.95, -24, 19))).grade(GOLD, 0.08F).show("him");
            b.take("empty", 72, 102, MEDIUM, over(72, YOU, HIM, 2.2, -1.2, 0.25, 40)).jolt(89, 0.25F).tag("you").show("him");
            b.take("breakfast", 102, ON, CLOSE, move(102, 102, 144, HIM, view(1.05, -12, 4), view(0.78, -5, 5))).hand(0.03F).show("him");
        });
        SCENES.put("ROAR", (b, s) ->
            b.take("roar", 0, ROAR_LENGTH, MEDIUM, move(0, 3, 20, HIM, view(1.45, -14, 14).fov(50), view(2.3, -20, 18).fov(58))).jolt(5, 0.7F, 5).show("him"));
    }

    // ------------------------------------------------------------------ phase two, on the ground

    static {
        SCENES.put("P2_KNEEL", (b, s) -> {
            b.take("knee", 0, 42, WIDE, move(0, 0, 42, HIM, view(8.4, 42, 3).fov(44), view(5.0, 30, 2).fov(42))).jolt(11, 0.3F).show("him");
            b.take("his_eyes", 42, ON, EXTREME, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Body h = q.him();
                Vec3 eye = h.local(0, 1.35, 1.05), down = h.local(0.1, 0.05, 2.4), hand = q.handL(), you = q.you().add(0, 1.6, 0);
                float a = Cam.ease(Mth.clamp((u - 50) / 28, 0, 1)), c = Cam.ease(Mth.clamp((u - 76) / 50, 0, 1));
                Vec3 look = down.lerp(hand, a).lerp(you, c);
                float fov = 62 - 16 * Cam.ease(Mth.clamp((u - 70) / 22, 0, 1)) * (1 - c) - 6 * c;
                return new Shot(eye, look, fov, 3 * Mth.sin(u * 0.09F) * (1 - 0.6F * c), false);
            }, t, 1.8F, 0.6F)).pov().hand(0.02F).blur(t -> 7 * Math.max(0, 1 - (t - 42) / 26) + 4 * blink(t, 95, 7)).dim(t -> Math.max(blink(t, 42, 6), blink(t, 94, 3)))
                    .vignette(0.7F, 0x4A0000);
        });
        SCENES.put("P2_TALK", (b, s) -> {
            float apron = beat("talk.apron", 79), enough = beat("talk.enough", 133), rip = beat("talk.rip", 191), end = beat("talk.end", 233);
            b.take("blood", 0, apron - 8, EXTREME, move(0, 0, apron - 8, HIM, view(0.64, 22, 2), view(0.48, 15, 3))).show("him");
            // down his front with his eyes: the apron, and what is on it
            b.take("good_apron", apron - 8, enough - 8, MEDIUM, move(apron - 8, apron - 8, enough - 8, HIM.at(-0.1), view(1.75, 40, -14).fov(36), view(1.45, 34, -10).fov(36))).show("him");
            b.take("enough", enough - 8, rip - 4, CLOSE, ride(enough - 8, rip - 4, HIM, view(1.15, 12, 4), view(0.75, 6, 7))).show("him");
            b.take("apron", rip - 4, end + ON, MEDIUM, move(rip, rip - 4, end, HIM.at(-0.05), view(1.7, 26, 7), view(2.3, 19, 9))).punch(rip, 5).jolt(rip, 0.3F).show("him");
        });
        SCENES.put("P2_SEASON", (b, s) -> {
            float golden = beat("season.golden", 84), kiss = beat("season.kiss", 118);
            b.take("shaker", 0, 42, FULL, move(0, 0, 42, HIM.at(0.5), view(3.6, 32, 7).at(-0.2, 0), view(3.0, 22, 9).at(-0.2, 0))).show("him");
            b.take("salt", 42, golden - 8, MEDIUM, move(42, 42, golden - 8, HIM.at(0.1), view(2.3, 20, -46).at(-0.2, 0.32).fov(44), view(1.6, 46, -40).at(-0.2, 0.32).fov(44))).show("him");
            b.take("golden", golden - 8, ON, CLOSE, ride(golden - 8, kiss + 8, HIM, view(1.2, 24, 4), view(0.76, 7, 7))).grade(GOLD, 0.2F).flash(burst(golden - 4, 9, 0.75F))
                    .jolt(golden - 4, 0.4F).punch(kiss + 2, 4).show("him");
        });
        SCENES.put("P2_SCREAM", (b, s) -> {
            float out = beat("scream.end", 70) - 14;
            b.take("scream", 0, 30, MEDIUM, move(0, 13, 26, HIM, view(1.4, 30, 12).fov(50), view(2.2, 25, 17).fov(58))).jolt(15, 0.8F, 6).grade(GOLD, 0.15F).vignette(0.4F).show("him");
            b.take("wings", 30, ON, FULL, move(30, 30, out + 14, HIM, view(2.9, 20, 16).fov(56), view(4.6, 12, 20).fov(58))).jolt(38, 0.3F, 6).grade(GOLD, 0.2F).flash(rise(out, 12)).show("him");
        });
    }

    // ------------------------------------------------------------------ El Coliseo Papa

    /** A place in the bowl: {@code out} from its middle toward the stands across from the band, {@code side} along them. */
    private static Vec3 bowl(Stage s, double out, double up, double side) {
        Vec3 f = s.stageForward();
        return s.centre().add(f.scale(out)).add(Lens.right(f).scale(side)).add(0, up, 0);
    }

    /** A place by the band stand: in front of its middle, along it. */
    private static Vec3 pit(Stage s, double out, double up, double side) {
        Vec3 f = s.stageForward();
        return s.bandMiddle().add(f.scale(out)).add(Lens.right(f).scale(side)).add(0, up, 0);
    }

    /** A place in the stands on his left (negative: his right side's), {@code out} along them, {@code in} back from the lowest row, {@code up} over the seats. */
    private static Vec3 seat(Stage s, double out, double in) { return seat(s, out, in, 3.6); }

    private static Vec3 seat(Stage s, double out, double in, double up) {
        double x = s.a() + 2.5 + Math.abs(in);
        Vec3 at = bowl(s, out, 0, Math.signum(in) * x);
        double d = Coliseum.offset(at.x - s.centre().x, at.z - s.centre().z, (int) s.a(), (int) s.b());
        return at.add(0, Coliseum.rowHeight(Mth.clamp((int) Math.floor(d - 2), 0, Coliseum.ROWS - 1)) + up, 0);
    }

    static {
        SCENES.put("P2_ARRIVE", (b, s) -> {
            if (!s.extra().equals("arena")) {
                b.take("clears", 0, ON, FULL, move(0, 0, 60, BODY, view(3, 12, 14), view(1.8, 4, 10))).flash(burst(0, 14, 1)).show("him");
                return;
            }
            float wel = beat("arrive.welcome", 46), r1 = beat("arrive.roar1", 89), lis = beat("arrive.listos", 105), r2 = beat("arrive.roar2", 135), mus = beat("arrive.musica", 161),
                    hush = beat("arrive.hush", 196);
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            b.take("bowl", 0, wel - 3, WIDE, crane(8, wel + 6, q -> bowl(q, q.b() + 2, 15, -11), q -> bowl(q, q.b() - 5, 6, -6), q -> q.centre().add(0, 4, 0), q -> q.him().up(0.7), 66, 46))
                    .flash(t -> t < 14 ? 1 : burst(14, 14, 1).at(t)).free().show("him");
            // the welcome, and the roar that comes back: the lens gives ground to it
            b.take("welcome", wel - 3, lis - 1, MEDIUM, move(wel, wel - 3, lis - 1, HIM.facing(q -> q.stageYaw() - 24), view(1.6, -22, 9), view(2.4, -14, 15))).jolt(r1 + 1, 0.2F, 6).show("him");
            b.take("listos", lis - 1, r2 + 1, CLOSE, move(lis, lis - 1, r2, HIM.facing(q -> q.stageYaw() + 24), view(1.25, 16, 6), view(0.95, 9, 8))).show("him");
            // from in among them
            b.take("from_the_rows", r2 + 1, mus - 5, WIDE, crane(r2, mus - 5, q -> seat(q, 14, 4.4), q -> seat(q, 11, 4.0), q -> q.him().up(0.7), q -> q.him().up(0.7), 40, 32)).jolt(r2 + 2, 0.2F, 6).free().show("him");
            // he throws it to the band: seen from where they lie
            b.take("musica", mus - 5, hush, MEDIUM, move(mus + 6, mus - 5, hush, band, view(1.8, -26, -2).fov(20), view(1.45, -21, -2).fov(20))).bokeh(0.35F).show("him");
            b.take("smile_dies", hush, ON, CLOSE, move(hush, hush, hush + 34, band, view(0.95, -10, 2), view(0.72, -6, 3))).show("him");
        });
        SCENES.put("P2_NOTICE", (b, s) -> {
            float res = beat("notice.resting", 90), fume = beat("notice.fume", 167);
            Who band = HIM.facing(q -> q.stageYaw() + 180), house = HIM.facing(Stage::stageYaw);
            b.take("asleep", 0, 18, INSERT, crane(0, 20, q -> pit(q, 5.6, 1.7, -2.8), q -> pit(q, 5.0, 1.6, -1.6), q -> pit(q, 0, 1.2, -2.0), q -> pit(q, 0, 1.2, -1.0), 40, 38)).free().bokeh(0.4F).show("band");
            b.take("maestro", 18, res - 14, CLOSE, move(18, 18, res - 14, band, view(1.3, -30, 4), view(1.0, -20, 4))).show("him");
            // round to his public with that smile: head on, nowhere to hide
            b.take("meditating", res - 14, fume - 3, CLOSE, move(res + 2, res - 14, fume - 3, house, view(1.35, 13, 2).fov(34), view(0.8, 5, 2).fov(34))).show("him");
            b.take("fume", fume - 3, ON, EXTREME, move(fume - 3, fume - 3, fume + 22, house, view(0.66, -12, 5).fov(48), view(0.54, -7, 6).fov(48))).grade(BLOOD, 0.16F).vignette(0.5F, 0x300000).show("him");
        });
        SCENES.put("P2_MARCH", (b, s) ->
            // down a long lens from the foot of the stage: he comes at them
            b.take("march", 0, ON, MEDIUM, still(0, q -> pit(q, 5.4, 1.5, -6.4), q -> q.him().up(0.5), 34)).free().bokeh(0.4F).show("him"));
        SCENES.put("P2_WAKE", (b, s) -> {
            float line = beat("wake.line", 42), end = beat("wake.end", 130), cut = line + 50;
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            b.take("whack", 0, line - 2, MEDIUM, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(0), n = r.at(u);
                Body m = q.member(0);
                Vec3 at = m == null ? q.bandMiddle() : m.pos(), d = flat(at.subtract(q.him().pos())), mid = q.him().pos().lerp(at, 0.5);
                float k = Cam.ease(Mth.clamp(u / 40, 0, 1));
                return new Shot(mid.add(Lens.right(d).scale(5.8 - 0.7 * k)).add(d.scale(1.6)).add(0, 1.5, 0), mid.lerp(n.him().pos(), 0.2).add(0, 1.25, 0), 46, 0, false);
            }, t, 1.6F, 0.7F)).free().jolt(17, 0.35F).jolt(27, 0.35F).jolt(37, 0.5F).show("him", "singer");
            b.take("despierten", line - 2, cut, CLOSE, move(line, line - 2, cut, band, view(1.3, 26, 3).fov(56), view(0.95, 17, 6).fov(56))).free().jolt(line + 2, 0.35F, 5).show("him");
            b.take("scramble", cut, ON, FULL, crane(cut, end, q -> pit(q, 7.0, 2.6, 4.4), q -> pit(q, 5.8, 2.1, 2.4), q -> pit(q, 0, 1.5, 0.6), q -> pit(q, 0, 1.5, -0.6), 50, 46)).free().show("band");
        });
        SCENES.put("P2_WAIT", (b, s) -> {
            // he plays host with the band falling over itself behind him; every camera on him stands on the sand
            float mo = beat("wait.momentito", 22), ay = beat("wait.ay", 98);
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            b.take("momentito", 0, ay - 14, MEDIUM, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                float k = Cam.ease(Mth.clamp(u / (ay - 14), 0, 1));
                return new Shot(pit(q, 13.4 - 1.6 * k, 1.8, 1.4), pit(q, 3.2, 0.7, 0).lerp(q.him().up(0.3), 0.6), 40, 0, false);
            }, t, 1.6F, 0.8F)).free().show("him");
            b.take("oh_no", ay - 14, ay + 22, CLOSE, ride(ay - 14, ay + 22, band, view(1.3, -34, -4).fov(62), view(0.98, -24, -3).fov(62))).show("him");
            b.take("dead_to_the_world", ay + 22, com.groid.papon.boss.Marks.WAIT_ON, INSERT, move(ay + 22, ay + 22, ay + 56, member(BandRole.GUITARRON.ordinal()), view(1.5, -48, 2), view(1.2, -40, 2))).free().show("band:GUITARRON");
            // the second wait: dressing, his foot, his smile, a sombrero, all of them
            float w = com.groid.papon.boss.Marks.WAIT_ON;
            b.take("dressing", w, w + 84, FULL, crane(w, w + 84, q -> pit(q, 8.4, 2.4, 5.0), q -> pit(q, 7.6, 2.0, 1.4), q -> pit(q, 0, 1.6, 2.4), q -> pit(q, 0, 1.6, -0.4), 44, 42)).free().bokeh(0.3F).show("band");
            b.take("the_foot", w + 84, w + 98, INSERT, move(w + 84, w + 84, w + 98, FEET.at(0.12).facing(q -> q.stageYaw() + 180), view(0.7, -40, -8).fov(60), view(0.6, -34, -8).fov(60)));
            b.take("everything_is_fine", w + 98, w + 122, CLOSE, move(w + 98, w + 98, w + 122, band, view(1.2, -30, -4).fov(62), view(0.95, -22, -3).fov(62))).show("him");
            b.take("finery", w + 122, w + 170, MEDIUM, move(w + 122, w + 122, w + 170, member(BandRole.TRUMPET_1.ordinal()), view(2.4, 24, 2), view(1.8, 14, 3))).free().bokeh(0.4F).show("band:TRUMPET_1");
            b.take("nearly", w + 170, ON, FULL, crane(w + 170, w + 264, q -> pit(q, 7.6, 1.6, -5.4), q -> pit(q, 7.0, 1.7, -2.4), q -> pit(q, 0, 1.7, -1.6), q -> pit(q, 0, 1.7, 0), 44, 42)).free().show("band");
        });
        SCENES.put("P2_KICK", (b, s) -> {
            // both of them: the sleeper, and over him the face
            float boot = beat("kick.boot", 32);
            b.take("gordo", 0, ON, MEDIUM, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(0), n = r.at(u);
                Body g = q.member(BandRole.GUITARRON.ordinal());
                Vec3 at = g == null ? q.bandMiddle() : g.pos();
                float k = Cam.ease(Mth.clamp(u / boot, 0, 1));
                Vec3 f = q.stageForward();
                return new Shot(at.add(f.scale(1.9)).add(Lens.right(f).scale(-5.4 + 0.6 * k)).add(0, 1.0, 0), n.him().up(0.5).lerp(at.add(0, 0.9, 0), 0.45), 46, 0, false);
            }, t, 1.8F, 0.7F)).jolt(boot, 0.45F).free().show("him");
        });
        SCENES.put("P2_COUNT", (b, s) ->
            // one medium close-up, steady: his whole head, his mouth on every number, his fist (the user, 2026-10-05)
            b.take("count", 0, ON, CLOSE, move(0, 0, 112, SINGER.at(-0.03), view(1.35, -17, 5).fov(34), view(1.05, -9, 7).fov(34))).free().show("singer"));
        SCENES.put("P2_SHOWTIME", (b, s) -> {
            b.take("all_of_them", 0, 40, WIDE, crane(0, 40, q -> pit(q, 12.0, 0.9, 4.2), q -> pit(q, 9.0, 1.2, 2.4), q -> pit(q, 0, 2.6, 0.4), q -> pit(q, 0, 2.4, 0), 50, 46)).jolt(1, 0.25F, 6).free().show("band");
            b.take("star", 40, ON, CLOSE, move(40, 40, 68, SINGER, view(1.3, -34, 16), view(1.0, -20, 12))).grade(GOLD, 0.1F).free().show("singer");
        });
        SCENES.put("P2_APOLOGY", (b, s) -> {
            float line = beat("apology.line", 12), aura = beat("apology.aura", 134), wink = beat("apology.wink", 174), end = beat("apology.end", 346);
            float half = (line + aura) / 2 + 6, close = Math.max(aura + 32, wink - 7), stands = wink + 24, wide = Math.max(stands + 44, end - 92);
            Who show = HIM.facing(Stage::stageYaw);
            b.take("walks_over", 0, line + 34, FULL, over(line, YOU, HIM.at(-0.1), 2.6, -1.3, 0.3, 46)).tag("you").show("him", "you");
            b.take("hospitality", line + 34, half, CLOSE, move(line + 36, line + 34, half, show, view(1.2, 42, 3), view(0.98, 30, 3))).show("him");
            b.take("sincere", half, aura, EXTREME, move(half, half, aura, show, view(0.66, 9, 1).fov(28), view(0.5, 5, 2).fov(28))).show("him");
            b.take("aura", aura, close, MEDIUM, move(aura, aura, close, show, view(2.2, 30, 14), view(1.6, 18, 16))).grade(GOLD, 0.14F).show("him");
            b.take("wink", close, stands, EXTREME, move(close, close, stands, show, view(0.66, 8, 4), view(0.54, 4, 5))).punch(wink + 1, 5).grade(GOLD, 0.14F).show("him");
            b.take("they_swoon", stands, wide, WIDE, crane(stands, wide, q -> bowl(q, q.b() - 17, 2.2, -8), q -> bowl(q, q.b() - 15, 2.8, 2), q -> bowl(q, q.b() + 10, 11, -7), q -> bowl(q, q.b() + 10, 12, 5), 36, 32)).free();
            b.take("whole_bowl", wide, ON, FULL, crane(wide, end, q -> bowl(q, 14, 7.5, 7), q -> bowl(q, 9.8, 1.8, 3.0), q -> q.him().up(0.9), q -> q.him().up(0.55), 58, 40)).free().show("him");
        });
        SCENES.put("P2_RESUME", (b, s) -> b.take("where_were_we", 0, ON, CLOSE, move(0, 0, beat("resume.total", 39), HIM, view(1.15, 36, 4), view(0.78, 24, 6))).show("him"));
        SCENES.put("P2_HYPE", (b, s) -> {
            // a hand to his ear, one side; what comes back; the other side; then you
            Who left = HIM.facing(q -> q.stageYaw() - 90), right = HIM.facing(q -> q.stageYaw() + 90), house = HIM.facing(Stage::stageYaw);
            b.take("cant_hear_you", 0, 50, MEDIUM, move(6, 0, 50, left, view(2.3, 26, 8), view(1.6, 16, 9))).show("him");
            b.take("we_can", 50, 77, CLOSE, crane(50, 80, q -> seat(q, -6.5, -4.2, 2.4), q -> seat(q, -4.8, -4.2, 2.2), q -> seat(q, -4, 0.4, 1.6), q -> seat(q, -2.3, 0.4, 1.6), 46, 42)).jolt(52, 0.25F, 6).free();
            b.take("louder", 77, 123, MEDIUM, move(78, 77, 123, right, view(1.7, -24, 12), view(2.4, -15, 17))).jolt(100, 0.2F, 6).show("him");
            b.take("you", 123, ON, CLOSE, move(134, 123, 158, house, view(1.35, -14, 6), view(0.85, -4, 8))).jolt(149, 0.4F, 6).show("him");
        });
        SCENES.put("P2_SOLO", (b, s) -> {
            Who hands = member(BandRole.GUITAR.ordinal()).at(-0.32);
            b.take("fingers", 0, 22, INSERT, move(0, 0, 22, hands, view(0.62, 34, 8).fov(34), view(0.5, 24, 6).fov(34))).free();
            b.take("face", 22, 42, CLOSE, move(22, 22, 42, SINGER, view(1.0, -22, 12), view(0.82, -14, 10))).whip(50).free().show("singer");
            b.take("to_the_sand", 42, ON, WIDE, (r, t) -> new Shot(r.at(42).member(0) == null ? r.at(42).face() : r.at(42).member(0).local(1.3, 2.3, -1.7), r.at(t).him().up(0.5), 48, 0, false)).free().show("him");
        });
        SCENES.put("P2_CUTAWAY", FightTakes::cutaway);
    }

    /** Two quick shots of whoever the music is about. */
    private static void cutaway(Book b, Stage s) {
        int half = 18;
        switch (s.extra()) {
            case "STANDS" -> {
                Vec3 out = new Vec3(s.him().pos().x >= s.centre().x ? 1 : -1, 0, 0), along = new Vec3(0, 0, 1);
                double a = Coliseum.A;
                b.take("up_the_rows", 0, half, WIDE, crane(0, half, q -> q.centre().add(out.scale(a - 6)).add(along.scale(-6)).add(0, 1.0, 0), q -> q.centre().add(out.scale(a - 6)).add(along.scale(-1)).add(0, 1.4, 0),
                        q -> q.centre().add(out.scale(a + 9)).add(along.scale(2)).add(0, 8, 0), q -> q.centre().add(out.scale(a + 9)).add(along.scale(6)).add(0, 10, 0), 60, 56)).free();
                b.take("over_their_heads", half, ON, WIDE, crane(half, 36, q -> q.centre().add(out.scale(a + 10)).add(along.scale(4)).add(0, 13.2, 0), q -> q.centre().add(out.scale(a + 10)).add(along.scale(-1)).add(0, 12.6, 0),
                        q -> q.him().up(0.5), q -> q.him().up(0.5), 40, 34)).free().show("him");
            }
            case "TRUMPETS" -> pair(b, half, BandRole.TRUMPET_2, view(1.9, -10, 6), view(1.6, -4, 8), BandRole.TRUMPET_1, view(1.0, 34, 6), view(0.9, 24, 8));
            case "VIOLINS" -> pair(b, half, BandRole.VIOLIN_1, view(0.9, 34, 6), view(0.8, 22, 6), BandRole.VIOLIN_2, view(1.7, -24, 4), view(1.4, -12, 4));
            case "GUITARRON" -> pair(b, half, BandRole.GUITARRON, view(1.7, 22, 22), view(1.4, 14, 20), BandRole.GUITARRON, view(0.85, -18, 4), view(0.72, -10, 4));
            case "STRINGS" -> pair(b, half, BandRole.VIHUELA, view(1.0, -36, 2), view(0.85, -24, 4), BandRole.GUITAR, view(1.0, 20, 8), view(0.8, 12, 8));
            default -> pair(b, half, BandRole.CORO_2, view(2.0, 10, 6), view(1.7, 4, 6), BandRole.CORO_1, view(0.95, -22, 8), view(0.8, -14, 8));
        }
    }

    private static void pair(Book b, int half, BandRole one, View a0, View a1, BandRole two, View b0, View b1) {
        b.take("one", 0, half, MEDIUM, move(0, 0, half, member(one.ordinal()), a0, a1)).free().show("band:" + one);
        b.take("two", half, ON, CLOSE, move(half, half, 36, member(two.ordinal()), b0, b1)).whip(45).free().show("band:" + two);
    }

    // ------------------------------------------------------------------ you in it: the QTEs, the duel, the tango, La Mano

    static {
        SCENES.put("X_QTE", (b, s) ->
            // off his shoulder, his face and you in his fist both in frame; closing as it goes on
            b.take("held", 0, ON, MEDIUM, move(0, 0, 80, HIM.at(-0.05), view(1.35, 38, -10).at(0.1, 0.1).fov(44), view(0.95, 32, -8).at(0.1, 0.1).fov(40))).tag("you").bokeh(0.35F).show("him", "you"));
        SCENES.put("X_DUEL", (b, s) ->
            b.take("duel", 0, ON, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 d = flat(q.him().pos().subtract(q.you()));
                double side = 1.7 + 1.1 * Math.sin(u * 0.025);
                return new Shot(q.you().subtract(d.scale(3.0)).add(Lens.right(d).scale(side)).add(0, 1.9, 0), q.him().up(0.55), 56, 0, false);
            }, t, 1.1F, 0.8F)).tag("you").free().bokeh(0).show("him", "you"));
        SCENES.put("X_TANGO", (b, s) ->
            b.take("tango", 0, ON, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 mid = q.him().pos().lerp(q.you(), 0.5), d = flat(q.him().pos().subtract(q.you())), side = Lens.right(d);
                double ang = Math.toRadians(-35 + 70 * Math.sin(u * 0.012)), h = q.him().h(), far = 6.5 + h * 1.3;
                Vec3 dir = side.scale(Math.cos(ang)).add(d.scale(Math.sin(ang)));
                return new Shot(mid.add(dir.scale(far)).add(0, 1.6 + h * 0.3, 0), mid.add(0, h * 0.36, 0), 56, 0, false);
            }, t, 1.0F, 0.9F)).tag("you").free().bokeh(0).show("him", "you"));
        SCENES.put("X_GRAB", (b, s) -> {
            int lift = SpiritGiantEntity.GRAB_LIFT - 6, bring = SpiritGiantEntity.GRAB_BRING, up = SpiritGiantEntity.GRAB_SLAM_UP, slam = SpiritGiantEntity.GRAB_SLAM;
            // caught: from the floor, all of it over you
            b.take("caught", 0, lift, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u), q0 = r.at(0);
                Vec3 open = flat(q0.centre().subtract(q0.you()));
                return new Shot(new Vec3(q0.you().x, q0.him().pos().y + 1.1, q0.you().z).add(open.scale(8.5)).add(Lens.right(open).scale(3.2)), q.you().add(0, 1, 0).lerp(q.face(), 0.3 * Mth.clamp((u - SpiritGiantEntity.GRAB_CLOSE) / 20, 0, 1)), 66, 0, false);
            }, t, 1.6F, 0.7F)).jolt(SpiritGiantEntity.GRAB_CLOSE, 0.6F).tag("you").bokeh(0).free().show("you");
            // hoisted: past your feet, the arena far under them
            b.take("hoisted", lift, bring, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 away = flat(q.you().subtract(q.him().pos()));
                return new Shot(q.you().add(away.scale(4.6)).add(Lens.right(away).scale(2.4)).add(0, 3.6, 0), q.you().add(0, 0.2, 0).subtract(away.scale(0.8)).subtract(0, 1.4, 0), 78, 0, false);
            }, t, 1.6F, 0.7F)).tag("you").bokeh(0).free().show("you");
            // face to face
            b.take("face_to_face", bring, up, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                float charge = parse(q.extra());
                Vec3 head = q.you().add(0, 1.6, 0), v = head.subtract(q.face()).normalize(), side = Lens.right(q.him().forward()).scale(q.him().role() == 0 ? -1 : 1);
                double push = Math.min(1, charge);
                return new Shot(head.add(v.scale(8 - 2.8 * push)).add(side.scale(4.0)).add(0, -1.4, 0), q.face().lerp(head, 0.14), 58 - 12 * (float) push, (float) (4 * push), false);
            }, t, 1.6F, 0.7F)).tag("you").bokeh(0).grade(JADE, 0.12F).free().show("you");
            b.take("slammed", up, ON, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(up), n = r.at(u);
                Vec3 out = flat(q.centre().subtract(q.scar())), perp = Lens.right(out), arm = flat(q.scar().subtract(q.him().pos()));
                if (perp.dot(arm) < 0) perp = perp.scale(-1);
                return new Shot(q.scar().add(perp.scale(9.5)).add(out.scale(5)).add(0, 1.4, 0), n.handR().lerp(q.scar(), 0.45), 66, 0, false);
            }, t, 2.0F, 0.7F)).jolt(slam, 1F, 6).tag("you").bokeh(0).free().show("you");
        });
    }

    private static float parse(String s) {
        try { return Float.parseFloat(s); } catch (NumberFormatException e) { return 0; }
    }

    // ------------------------------------------------------------------ phase three, "Para Siempre"

    /** Where his mouth and his eyes are both in it (his face is most of him): the singing is framed here. */
    private static final Who SUNG = HIM.at(-0.1);
    private static final Who HANDS = new Who(s -> s.handR().lerp(s.handL(), 0.4), s -> s.him().yaw(), s -> 1.0F);

    static {
        SCENES.put("P3_KNOCKBACK", (b, s) -> {
            float fall = beat("knock.fall", 54), knee = beat("knock.knee", 76), hurt = beat("knock.hurt", 84), up = beat("knock.up", 142);
            b.take("blown_back", 0, 16, MEDIUM, ride(0, 16, HIM.at(-0.08), view(0.95, 16, 0).fov(46), view(1.3, 10, -4).fov(46))).jolt(14, 0.7F, 4).show("him");
            b.take("flat_on_his_back", 16, fall - 4, FULL, move(20, 16, fall - 4, BODY.at(-0.3), view(1.75, 8, -80).fov(42), view(1.25, 20, -76).fov(42).roll(6))).vignette(0.5F).show("him");
            b.take("the_arm_gives", fall - 4, knee, MEDIUM, move(fall, fall - 4, knee, BODY.at(-0.22), view(1.15, 74, 3), view(1.0, 62, 3))).show("him");
            b.take("that_hurt", knee, hurt + 38, CLOSE, move(knee + 6, knee, hurt + 38, HIM, view(0.85, 16, 8), view(0.62, 8, 6))).hand(0.025F).show("him");
            b.take("you_did_that", hurt + 38, up, MEDIUM, over(hurt + 38, HIM, YOU, 3.0, 1.7, -0.3, 38)).tag("you").show("you");
            b.take("on_his_feet", up, ON, CLOSE, move(up + 14, up, up + 28, HIM, view(0.95, -20, 20), view(0.7, -12, 16))).hand(0.05F).show("him");
        });
        SCENES.put("P3_GLARE", (b, s) -> {
            float noise = beat("glare.noise", 34), focus = beat("glare.focus", 85), scare = beat("glare.scare", 115), face = beat("glare.face", 149), rp = beat("glare.realplay", 244), end = beat("glare.end", 302);
            // through his eyes: the bowl swimming, his head lolling round to the band, and then they are the only sharp thing in the world
            b.take("his_eyes", 0, face, EXTREME, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Body h = q.him();
                Vec3 eye = h.local(0, h.h() * 0.74, 0.8), band = q.band().isEmpty() ? h.local(0, h.h() * 0.5, 10) : q.bandMiddle().add(0, 1.3, 0);
                double yaw = Math.sin(u * 0.06) * 0.9 + 0.3, pitch = 0.15 + Math.sin(u * 0.11) * 0.12;
                Vec3 loll = eye.add(h.forward().scale(Math.cos(yaw)).add(h.right().scale(Math.sin(yaw))).add(0, pitch, 0).scale(12));
                float k = Cam.ease(Mth.clamp((u - noise) / Math.max(1, focus - noise), 0, 1)), z = Cam.ease(Mth.clamp((u - focus) / 24, 0, 1));
                return new Shot(eye, loll.lerp(band, k), 72 - 50 * z, (1 - k) * Mth.sin(u * 0.08F) * 8, false);
            }, t, 1.6F, 0.6F)).pov().hand(0.03F).jolt(scare, 0.3F).blur(t -> t < focus ? 9 + 2 * Mth.sin(t * 0.15F) : 9 * Math.max(0, 1 - (t - focus) / 14))
                    .dim(t -> Math.max(blink(t, 0, 9), Math.max(blink(t, 19, 3.5F), blink(t, noise + 20, 3)))).vignette(0.75F, 0x2A0000);
            float turn = (face + rp) / 2 + 6;
            b.take("not_my_style", face, turn, CLOSE, move(face, face, turn, HIM, view(0.72, 13, 5), view(0.55, 7, 7))).grade(BLOOD, 0.08F).show("him");
            b.take("who_am_i", turn, rp, EXTREME, move(turn, turn, rp, HIM, view(0.55, -12, 8), view(0.4, -5, 9))).grade(BLOOD, 0.16F).vignette(0.5F, 0x2A0000).show("him");
            b.take("really_play", rp, ON, CLOSE, move(rp, rp, end, HIM, view(0.9, 22, 18), view(0.68, 14, 16))).show("him");
        });
        SCENES.put("P3_STALK", (b, s) -> {
            b.take("boots", 0, 24, INSERT, ride(0, 24, FEET.at(0.14), view(0.8, 24, 1).fov(40), view(0.75, 14, 1).fov(40))).show("him");
            b.take("he_comes", 24, ON, CLOSE, ride(24, 80, HIM, view(0.9, 14, 14), view(0.66, 6, 14))).show("him");
        });
        SCENES.put("P3_SNATCH", (b, s) -> {
            float grab = beat("snatch.grab", 34);
            b.take("gimme", 0, grab - 4, MEDIUM, over(0, SINGER, HIM, 1.6, 1.25, 0.45, 42)).free().show("him", "singer");
            b.take("mine_now", grab - 4, grab + 26, CLOSE, move(grab, grab - 4, grab + 26, HIM, view(0.95, 28, 10), view(0.8, 20, 14))).punch(grab, 6).jolt(grab, 0.35F).show("him");
            b.take("they_cower", grab + 26, ON, MEDIUM, crane(grab + 26, grab + 50, q -> pit(q, 6.6, 1.9, -3), q -> pit(q, 5.6, 1.7, -1.6), q -> pit(q, 0, 1.2, -0.6), q -> pit(q, 0, 1.2, 0), 44, 40)).free().show("band");
        });
        SCENES.put("P3_RETURN", (b, s) -> {
            b.take("lights_out", 0, 40, WIDE, crane(0, 60, q -> bowl(q, q.b() + 8, 17, -7), q -> bowl(q, q.b() + 5, 14, -4), q -> q.him().up(0.5), q -> q.him().up(0.5), 58, 50)).free().show("him");
            b.take("into_the_dark", 40, ON, CLOSE, ride(40, 120, HIM, view(1.0, -14, 8), view(0.72, -8, 8))).show("him");
        });
        SCENES.put("P3_BLACKOUT", (b, s) -> {
            b.take("breath", 0, 29, CLOSE, hold(0, HIM, view(0.6, 10, 6))).vignette(0.6F).show("him");
            b.take("spotlight", 29, ON, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(30);
                float k = Cam.ease(Mth.clamp((u - 32) / 18, 0, 1));
                Shot low = frame(q, BODY, view(1.5, -6, 14).fov(48));
                return new Shot(low.eye(), q.him().up(3.4).lerp(low.lookAt(), k), 58 - 10 * k, 0, false);
            }, t, 1.8F, 0.75F)).jolt(30, 0.3F).show("him");
        });
        SCENES.put("P3_SERENADE", (b, s) -> {
            float sing = beat("serenade.start", 4) + 220, end = beat("serenade.end", 384);
            b.take("alone", 0, 44, FULL, move(0, 0, 44, BODY.at(0.1), view(2.2, -46, 5), view(1.4, -20, 7))).vignette(0.5F).show("him");
            b.take("strings", 44, 80, INSERT, move(44, 44, 80, HANDS, view(1.5, 34, 6).fov(32), view(1.15, 22, 4).fov(32))).show("him");
            b.take("first_lighters", 80, 104, WIDE, crane(80, 110, q -> bowl(q, -4, 2.2, -8), q -> bowl(q, -2, 2.6, -5), q -> bowl(q, 6, 7, q.a() + 8), q -> bowl(q, 9, 8, q.a() + 8), 54, 50)).free();
            b.take("up_to_his_face", 104, 148, CLOSE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(104);
                return Cam.arc(frame(q, HANDS, view(1.6, -58, 10).fov(36)), frame(q, HIM, view(0.75, -18, 12).fov(36)), q.him().up(0.45), Mth.clamp((u - 108) / 38, 0, 1));
            }, t, 1.4F, 0.8F)).show("him");
            b.take("bowl_of_lights", 148, 184, WIDE, crane(148, 184, q -> q.him().local(2.2, 1.2, -5.5), q -> q.him().local(1.5, q.him().h() * 1.15, -5.8), q -> q.him().local(0, 5, 26), q -> q.him().local(0, 8, 28), 60, 56)).free().show("him");
            b.take("profile", 184, sing, CLOSE, move(184, 184, sing, HIM, view(0.85, 72, 4).at(-0.2, 0.1), view(0.68, 46, 5).at(-0.14, 0.1))).show("him");
            b.take("he_sings", sing, sing + 62, CLOSE, move(sing, sing, sing + 62, SUNG, view(0.92, 8, -3), view(0.68, 3, -2))).show("him");
            b.take("the_long_note", sing + 62, 330, EXTREME, move(sing + 62, sing + 62, 330, SUNG, view(0.6, -30, 0), view(0.52, 6, 1))).show("him");
            b.take("other_side", 330, 358, CLOSE, move(330, 330, 358, HIM, view(0.8, 42, 8), view(0.72, 32, 10))).show("him");
            b.take("last_chord", 358, ON, FULL, move(358, 358, end, HIM.at(0.05), view(1.2, -12, 24).fov(48), view(2.2, -8, 26).fov(52))).show("him");
        });
        SCENES.put("P3_VERDICT", (b, s) -> {
            float end = beat("verdict.end", 97) - 12;
            b.take("my_style", 0, end, CLOSE, move(0, 0, end, HIM, view(0.82, 22, 5).at(0.16, 0.1), view(0.6, 14, 6).at(0.12, 0.1))).show("him");
            b.take("and_out", end, ON, FULL, move(end, end, end + 14, BODY.at(0.15), view(1.0, -14, 10).fov(48), view(2.2, -20, 10).fov(52))).show("him");
        });
        SCENES.put("P3_TOSS", (b, s) -> {
            float thr = beat("toss.throw", 20), cat = beat("toss.catch", 42), gl = beat("toss.glance", 58), t2 = beat("toss.talk2", 97), t3 = beat("toss.talk3", 126);
            b.take("here", 0, thr + 1, MEDIUM, move(0, 0, thr, HIM.at(-0.06), view(1.05, -24, 8), view(0.95, -18, 8))).show("him");
            b.take("flight", thr + 1, cat + 2, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Body m = q.member(0);
                Vec3 to = m == null ? q.bandMiddle() : m.up(0.6), from = q.him().up(0.6), d = flat(to.subtract(from));
                Vec3 at = q.guitar() != null ? q.guitar() : from.lerp(to, Mth.clamp((u - thr) / Math.max(1, cat - thr), 0, 1));
                return new Shot(at.subtract(d.scale(1.8)).add(Lens.right(d).scale(4.2)).add(0, 0.2, 0), at.add(d.scale(0.6)), 46, -4, false);
            }, t, 3.0F, 0.8F)).free().bokeh(0.5F);
            b.take("caught", cat + 2, gl + 4, CLOSE, hold(cat + 2, SINGER.at(-0.08), view(1.1, -12, 2))).free().show("singer");
            b.take("whispers", gl + 4, t2, CLOSE, two(gl + 4, t2, BandRole.GUITAR, BandRole.VIHUELA, 1.15, -14)).free().show("band:GUITAR");
            b.take("whispers_back", t2, t3, CLOSE, two(t2, t3, BandRole.VIHUELA, BandRole.GUITAR, 1.0, 16)).free().show("band:VIHUELA");
            b.take("all_of_them", t3, ON, MEDIUM, crane(t3, t3 + 40, q -> pit(q, 6.4, 1.7, 2.6), q -> pit(q, 5.8, 1.6, 1.6), q -> pit(q, 0, 1.25, 0), q -> pit(q, 0, 1.25, 0), 44, 42)).free().show("band");
        });
        SCENES.put("P3_ASCEND", (b, s) -> {
            float cut = beat("ascend.cut", 48), burst = beat("ascend.burst", 98), roar = beat("ascend.roar", 104), god = beat("ascend.god", 162), crowd = beat("ascend.crowd", 241), band = beat("ascend.band", 275);
            b.take("something_wrong", 0, cut, CLOSE, move(0, 0, cut, HIM, view(0.85, 18, -6), view(0.6, 10, -2))).hand(0.03F).vignette(0.55F).show("him");
            b.take("the_band_sees", cut, cut + 22, MEDIUM, crane(cut, cut + 22, q -> pit(q, 6.4, 1.3, 1.6), q -> pit(q, 5.6, 1.3, 1.2), q -> pit(q, 0, 1.35, 0), q -> pit(q, 0, 1.35, 0), 42, 40)).free().show("band");
            b.take("his_back", cut + 22, burst + 12, MEDIUM, move(burst, cut + 22, burst, BODY.at(0.12), view(1.35, 158, 10), view(1.0, 164, 12))).flash(burst(burst, 9, 1)).jolt(burst, 1F, 6).grade(BLOOD, 0.1F).show("him");
            b.take("ascended", burst + 12, god - 2, WIDE, move(burst + 12, burst + 12, burst + 46, BODY.at(0.15), view(1.7, -10, 20).fov(58), view(3.0, 6, 22).fov(62))).jolt(roar + 9, 0.6F, 8).grade(GOLD, 0.1F).show("him");
            b.take("potato_god", god - 2, crowd, CLOSE, move(god, god - 2, crowd, HIM, view(1.05, 14, 20), view(0.6, 4, 16))).grade(GOLD, 0.1F).show("him");
            b.take("on_their_feet", crowd, band, WIDE, crane(crowd, band, q -> bowl(q, 2, 1.6, q.a() - 9), q -> bowl(q, 4, 2.0, q.a() - 7), q -> bowl(q, 6, 7.5, q.a() + 7), q -> bowl(q, 10, 9, q.a() + 7), 58, 54)).free();
            b.take("struck_dumb", band, ON, MEDIUM, crane(band, band + 36, q -> pit(q, 6.8, 1.5, -2.6), q -> pit(q, 5.4, 1.5, -1.2), q -> pit(q, 0, 1.35, 0), q -> pit(q, 0, 1.35, 0), 44, 38)).free().show("band");
        });
        SCENES.put("P3_POWER", (b, s) -> {
            float line = beat("power.line", 22), grin = beat("power.grin", 84);
            b.take("it_hits_him", 0, line - 2, FULL, move(0, 0, line, BODY.at(0.05), view(2.0, 58, 6), view(1.7, 46, 8))).jolt(2, 0.5F, 5).show("him");
            b.take("so_much_power", line - 2, grin, CLOSE, move(line, line - 2, grin, HIM.at(-0.06), view(1.05, -20, 10), view(0.78, -10, 12))).grade(GOLD, 0.08F).show("him");
            b.take("grin", grin, ON, EXTREME, move(grin, grin, grin + 24, SUNG, view(0.6, 8, 6), view(0.5, 4, 7))).show("him");
        });
        SCENES.put("P3_FELT", (b, s) -> {
            float ln = beat("felt.line", 14), sm = beat("felt.smile", 80);
            b.take("in_his_light", 0, ln, FULL, hold(0, BODY.at(0.1), view(2.3, 10, 12))).show("him");
            b.take("felt", ln, sm, CLOSE, move(ln, ln, sm, HIM, view(0.9, -14, 8), view(0.6, -6, 8))).show("him");
            b.take("smile", sm, ON, EXTREME, hold(sm, SUNG, view(0.55, 6, 6))).show("him");
        });
        SCENES.put("P3_TO_CAR", (b, s) -> b.take("to_the_van", 0, ON, MEDIUM, ride(0, 60, HIM.at(-0.06), view(1.15, 30, 10), view(0.85, 18, 10))).show("him"));
        SCENES.put("P3_CRUSH", (b, s) -> {
            float out = beat("crush.out", 77), lifted = beat("crush.lifted", 87), ball = beat("crush.ball", 126), ref = beat("crush.reform", 136), down = beat("crush.down", 150);
            b.take("an_upgrade", 0, out - 8, CLOSE, move(0, 0, out - 8, HIM, view(0.95, 24, 6).at(0.2, 0.1), view(0.75, 16, 7).at(0.15, 0.1))).show("him");
            b.take("up_it_goes", out - 8, lifted + 8, WIDE, move(out, out - 8, lifted + 8, BODY.at(0.45), view(2.6, -16, 16).fov(56), view(3.0, -10, 22).fov(58))).jolt(lifted, 0.4F).show("him");
            b.take("folding", lifted + 8, ball, CLOSE, move(lifted + 8, lifted + 8, ball, HIM.at(0.2), view(1.4, 30, 18), view(1.05, 18, 20))).hand(0.03F).jolt(beat("crush.squeeze", 102), 0.4F).show("him");
            Who fist = new Who(q -> q.him().up(1.08).add(q.him().forward().scale(0.6)), q -> q.him().yaw(), q -> 1F);
            b.take("the_ball", ball, ref, INSERT, hold(ball, fist, view(1.8, -14, 8).fov(32)));
            b.take("slammed_down", ref, ON, WIDE, move(ref, ref, down + 4, BODY.at(0.05), view(2.6, -22, 10).fov(56), view(2.9, -30, 7).fov(58))).flash(burst(ref, 6, 1)).jolt(down, 0.9F, 5).show("him");
        });
        SCENES.put("P3_SHOWCAR", (b, s) -> showcar(b));
        SCENES.put("P3_GO", (b, s) -> b.take("go", 0, ON, CLOSE, move(0, 0, 10, HIM, view(0.5, 4, 10).fov(50), view(0.95, 8, 12).fov(52))).jolt(beat("go.line", 8), 0.4F, 5).show("him"));
        SCENES.put("P3_DANCE", (b, s) -> {
            if (s.band().isEmpty()) {
                b.take("dance", 0, ON, CLOSE, move(0, 0, 100, HIM, view(0.9, 10, 8), view(0.55, 4, 8))).show("him");
                return;
            }
            float drop = beat("dance.drop", 42), ln = beat("dance.line", 76);
            b.take("pickup", 0, drop, CLOSE, move(0, 0, drop, SINGER, view(1.15, 14, 6), view(0.85, 6, 8))).free().show("singer");
            b.take("the_fire_comes_back", drop, drop + 20, WIDE, crane(drop, drop + 20, q -> pit(q, -2.5, 4.6, 0), q -> pit(q, -4.5, 8.5, 0), q -> q.centre().add(0, 1, 0), q -> q.centre().add(0, 2.5, 0), 66, 70))
                    .jolt(drop, 0.6F, 6).free();
            b.take("through_him", drop + 20, ln - 5, MEDIUM, move(drop + 20, drop + 20, ln - 5, HIM.at(-0.08), view(1.25, -28, 16), view(1.0, -20, 16))).grade(BLOOD, 0.1F).show("him");
            b.take("lets_dance", ln - 5, ON, CLOSE, move(ln - 5, ln - 5, ln + 46, HIM, view(0.78, 10, 9), view(0.48, 3, 9))).grade(BLOOD, 0.08F).show("him");
        });
    }

    /** Two of them with their heads together, {@code who} nearer the lens' focus. */
    private static Take.Fn two(float from, float to, BandRole who, BandRole other, double tall, double angle) {
        return (r, t) -> Cam.settle(u -> {
            Stage q = r.at(from);
            Body a = q.member(who.ordinal()), c = q.member(other.ordinal());
            if (a == null || c == null) return frame(q, SINGER, view(1.5, 0, 4));
            Vec3 pa = a.up(0.7), pc = c.up(0.7), mid = pa.lerp(pc, 0.42);
            double apart = pa.distanceTo(pc);
            float k = Cam.ease(Mth.clamp((u - from) / Math.max(1, to - from), 0, 1));
            return frame(q, place(z -> mid, Stage::stageYaw), view(Math.max(tall * 1.9, apart * 0.95) - 0.25 * k, angle * (1 - 0.4 * k), 3));
        }, t, 1.4F, 0.8F);
    }

    /**
     * "...and in with the NEW.": the Skyline, a quick-cut montage on its rev. Every place is the car's own (x left, z forward), a camera on a
     * car mount: dark off its nose; a headlamp blinking on; the skirt as the glow runs down it; the pipes; whipped round the nose; the roof
     * from straight above; the flank at wheel height to the limiter; behind the wing on the overrun; and the two of them.
     */
    private static void showcar(Book b) {
        float lamps = beat("showcar.lamps", 16), glow = beat("showcar.glow", 34), rev = beat("showcar.rev", 56), bov = beat("showcar.bov", 110), line = beat("showcar.line", 128), roar = beat("showcar.roar", 157);
        double hl = CaravanEntity.HALF_LENGTH, hw = CaravanEntity.HALF_WIDTH;
        b.take("dark", 0, lamps, FULL, car(0, lamps, v(3.2, 0.35, hl + 5.2), v(2.5, 0.35, hl + 4.4), v(0, 0.6, 0), v(0, 0.6, 0.3), 46, 44)).free().vignette(0.55F).show("car");
        b.take("lamp", lamps, glow - 2, INSERT, car(lamps, glow - 2, v(hw + 0.75, 0.9, hl + 1.9), v(hw + 0.45, 0.86, hl + 1.5), v(0.75, 0.78, hl), v(0.75, 0.78, hl), 34, 30)).free().punch(lamps + 1, 4);
        b.take("skirt", glow - 2, rev - 2, INSERT, car(glow - 2, rev - 2, v(hw + 1.2, 0.16, hl + 1.0), v(hw + 1.05, 0.2, hl - 0.2), v(hw * 0.5, 0.1, -hl), v(hw * 0.5, 0.2, -hl), 54, 50)).free().bokeh(0.5F);
        b.take("pipes", rev - 2, rev + 16, INSERT, car(rev - 2, rev + 16, v(-1.7, 0.36, -hl - 2.2), v(-1.45, 0.34, -hl - 1.9), v(-0.2, 0.42, -hl), v(-0.2, 0.42, -hl), 42, 40)).free().punch(rev + 1, -5).punch(rev + 9, -6).jolt(rev + 1, 0.2F).jolt(rev + 9, 0.25F);
        b.take("hood", rev + 16, rev + 30, MEDIUM, (r, t) -> {
            float k = Cam.ease(Mth.clamp((t - rev - 16) / 14, 0, 1));
            double a = Math.toRadians(-50 + 105 * k);
            return car(r.at(t), v(Math.sin(a) * 4.5, 1.6, hl * 0.4 + Math.cos(a) * 4.5), v(0, 0.7, hl * 0.45), 46, -6 * Mth.sin(k * Mth.PI));
        }).free().whip(55).show("car");
        b.take("roof", rev + 30, rev + 44, FULL, (r, t) -> {
            double a = Math.toRadians((t - rev - 30) * 6 + 200);
            return car(r.at(t), v(Math.sin(a) * 0.4, 7.4, Math.cos(a) * 0.4), v(0, 0.5, 0), 54, 0);
        }).free().bokeh(0.1F).show("car");
        b.take("flank", rev + 44, bov, INSERT, car(rev + 44, bov, v(-hw - 1.0, 0.34, hl + 0.7), v(-hw - 1.0, 0.34, -hl - 0.4), v(-hw, 0.4, hl - 1.2), v(-hw, 0.4, -hl - 2.2), 42, 42)).free().hand(0.03F).bokeh(0.5F);
        b.take("wing", bov, line - 4, MEDIUM, car(bov, line - 4, v(1.3, 2.5, -hl - 2.4), v(0.8, 2.8, -hl - 3.0), v(0, 0.9, -0.5), v(0, 0.9, -0.5), 50, 48)).free().jolt(bov + 1, 0.3F).show("car");
        b.take("the_new", line - 4, roar - 2, FULL, (r, t) -> Cam.settle(u -> {
            Stage q = r.at(line - 4);
            Body c = q.car() == null ? q.him() : q.car();
            Vec3 away = flat(c.pos().subtract(q.him().pos()));
            float k = Cam.ease(Mth.clamp((u - line + 4) / 34, 0, 1));
            return new Shot(c.pos().add(away.scale(4.6 - 0.9 * k)).add(Lens.right(away).scale(2.7)).add(0, 0.5, 0), q.face().lerp(c.pos().add(0, 0.7, 0), 0.4), 52 - 4 * k, 0, false);
        }, t, 1.5F, 0.8F)).free().bokeh(0).show("him", "car");
        b.take("the_roar", roar - 2, ON, FULL, (r, t) -> car(r.at(t), v(-1.5, 0.42, hl + 3.3 - 0.5 * Cam.ease(Mth.clamp((t - roar) / 24, 0, 1))), v(-0.1, 0.7, hl), 44, 3)).free().jolt(roar, 0.4F, 8).show("car");
    }

    private static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }

    private static Shot car(Stage s, Vec3 eye, Vec3 look, float fov, float roll) {
        Body c = s.car() == null ? s.him() : s.car();
        return new Shot(c.local(-eye.x, eye.y, eye.z), c.local(-look.x, look.y, look.z), fov, roll, false);
    }

    private static Take.Fn car(float t0, float t1, Vec3 e0, Vec3 e1, Vec3 l0, Vec3 l1, float f0, float f1) {
        return (r, t) -> {
            float k = Cam.ease(Mth.clamp((t - t0) / Math.max(1, t1 - t0), 0, 1));
            return car(r.at(t), e0.lerp(e1, k), l0.lerp(l1, k), Mth.lerp(k, f0, f1), 0);
        };
    }

    // ------------------------------------------------------------------ phase four, the Final Guardian

    /** The way to the moon along the ground. */
    private static Vec3 moonward(Stage s) { return flat(s.moon().subtract(s.him().pos())); }

    private static Who toward(Who w, Function<Stage, Vec3> to) { return w.facing(s -> yawOf(flat(to.apply(s).subtract(s.him().pos())))); }

    /** The band's faces from the sand at their own height, closing on them over the singer. */
    private static Take.Fn faces(float t0, float t1, double from, double to, float f0, float f1) {
        return crane(t0, t1, q -> front(q, from, 1.7), q -> front(q, to, 1.6), q -> front(q, -1.2, 1.5), q -> front(q, -1.2, 1.5), f0, f1);
    }

    private static Vec3 front(Stage s, double out, double up) {
        Body m = s.member(0);
        Vec3 at = m == null ? s.bandMiddle() : m.pos();
        return new Vec3(at.x, s.bandMiddle().y, at.z).add(s.stageForward().scale(out)).add(0, up, 0);
    }

    static {
        SCENES.put("P4_FALL", (b, s) -> {
            float land = beat("p4.land", 14), elbow = beat("p4.elbow", 66), look = beat("p4.look", 86), line = beat("p4.scar", 112), end = beat("p4.fall_end", 184);
            b.take("thrown", 0, land + 4, FULL, ride(0, land + 4, BODY, view(2.6, 80, 5).fov(50), view(2.1, 74, 3).fov(50))).jolt(land, 0.8F, 5).show("him");
            b.take("not_a_sound", land + 4, 44, FULL, move(land + 8, land + 4, 44, BODY.at(-0.3), view(2.1, 6, -80).fov(40), view(1.5, 20, -78).fov(40).roll(8))).grade(COLD, 0.12F).vignette(0.5F).show("him");
            b.take("breathing", 44, elbow, MEDIUM, move(46, 44, elbow, BODY.at(-0.25), view(1.1, 72, 3), view(0.98, 64, 3))).hand(0.03F).show("him");
            b.take("silent_arena", elbow, look, WIDE, (r, t) -> {
                Stage q = r.at(elbow);
                Vec3 d = flat(q.bandMiddle().subtract(q.him().pos()));
                return new Shot(q.him().pos().subtract(d.scale(Math.min(q.b() * 0.8, 18))).add(Lens.right(d).scale(2)).add(0, 1.3, 0), r.at(t).him().up(0.4), 26, 0, false);
            }).free().bokeh(0.15F).show("him");
            Who scar = new Who(Stage::scar, q -> q.him().yaw(), q -> 1F);
            b.take("the_scar", look, line + 4, INSERT, move(look + 6, look, line + 4, scar, view(2.0, 22, -16).fov(34), view(1.25, 14, -10).fov(34))).grade(BLOOD, 0.08F).show("him");
            b.take("it_reopened", line + 4, end - 30, CLOSE, move(line + 6, line + 4, end - 30, HIM, view(0.78, -18, -4), view(0.58, -10, -2))).show("him");
            b.take("jaws", end - 30, ON, MEDIUM, faces(end - 30, end, 7.2, 4.6, 44, 36)).free().bokeh(0.2F).show("band");
        });
        SCENES.put("P4_RISEUP", (b, s) -> {
            float cough = beat("p4.cough", 52), line = beat("p4.howgot", 92), end = beat("p4.riseup_end", 183);
            b.take("struggles_up", 0, cough - 2, MEDIUM, move(20, 0, cough - 2, BODY.at(0), view(1.5, 26, 6), view(1.15, 16, 10))).hand(0.02F).show("him");
            b.take("coughs", cough - 2, cough + 20, CLOSE, hold(cough, HIM.at(-0.1), view(0.9, -72, 4))).jolt(cough + 1, 0.15F).show("him");
            b.take("at_you", cough + 20, line, MEDIUM, over(cough + 20, HIM, YOU, 3.4, 2.3, 0.2, 34)).tag("you").show("you");
            b.take("how_i_got_it", line, ON, CLOSE, move(line, line, end - 8, HIM, view(0.95, 12, 10), view(0.44, 3, 8))).show("him");
        });
        SCENES.put("P4_IGNIS", (b, s) -> {
            float out = beat("p4.head_out", 26), line = beat("p4.ignis", 50), thr = beat("p4.throw", 171), thud = beat("p4.thud", 184), met = beat("p4.met", 210), end = beat("p4.ignis_end", 283);
            Who head = new Who(q -> q.ignis() != null ? q.ignis() : q.handR(), q -> q.him().yaw(), q -> 1F);
            b.take("reaches_back", 0, out, MEDIUM, move(0, 0, out, BODY.at(0.1), view(1.5, 128, 10), view(1.3, 118, 12))).show("him");
            b.take("the_head", out, line + 30, INSERT, move(out + 4, out, line + 30, head, view(2.3, -16, 4).fov(34), view(1.7, -8, 4).fov(34))).grade(DUSK, 0.1F);
            b.take("he_remembers", line + 30, line + 84, MEDIUM, move(line + 30, line + 30, line + 84, new Who(q -> q.face().lerp(q.ignis() != null ? q.ignis() : q.handR(), 0.4), q -> q.him().yaw(), q -> q.him().h()),
                    view(1.2, -34, 4), view(1.0, -20, 6))).show("him");
            b.take("nothing_notable", line + 84, thr, CLOSE, move(line + 84, line + 84, thr, HIM, view(0.68, 16, 4), view(0.52, 9, 5))).show("him");
            b.take("at_your_feet", thr, met, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(thr), n = r.at(u);
                Vec3 at = n.ignis() != null ? n.ignis() : q.him().local(0, 0.4, 4.5);
                return new Shot(q.him().local(1.5, 0.35, 8.2), at.lerp(n.face(), u < thud + 6 ? 0.25 : 0.42), 46, 0, false);
            }, t, 2.2F, 0.75F)).jolt(thud, 0.4F).bokeh(0.1F).show("him");
            b.take("you_two_have_met", met, met + 32, MEDIUM, over(met, YOU, HIM, 1.7, 0.95, 0.2, 34)).tag("you").show("him", "you");
            b.take("no", met + 32, ON, CLOSE, move(met + 32, met + 32, end, HIM, view(0.66, -13, 9), view(0.5, -7, 9))).show("him");
        });
        SCENES.put("P4_PROPHECY", (b, s) -> {
            float look = beat("p4.throne_look", 119), carved = beat("p4.carved", 262), war = beat("p4.warrior", 368), thr = beat("p4.throne", 133), end = beat("p4.prophecy_end", 562);
            Who up = toward(HIM, Stage::throne);
            b.take("ten_thousand_years", 0, look - 46, MEDIUM, ride(0, look - 46, HIM.at(-0.1), view(1.35, 70, 3).at(-0.3, 0.1).fov(28), view(1.1, 58, 3).at(-0.26, 0.1).fov(28))).show("him");
            b.take("walks", look - 46, look, WIDE, ride(look - 46, look, BODY.at(0.1), view(3.4, -24, 12).fov(46), view(2.7, -18, 12).fov(46))).show("him");
            b.take("his_throne", look, thr + 46, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(look + 8);
                Vec3 d = flat(q.throne().subtract(q.him().pos())), side = Lens.right(d);
                double h = q.him().h();
                float k = Cam.ease(Mth.clamp((u - look) / 56, 0, 1));
                return new Shot(q.him().pos().subtract(d.scale(h * (2.6 + 0.3 * k))).add(side.scale(h * 1.7)).add(0, h * (0.35 + 0.75 * k), 0), q.throne().lerp(q.face(), 0.3), 48, 0, false);
            }, t, 1.2F, 0.85F)).free().bokeh(0).show("him", "throne");
            b.take("kept_warm", thr + 46, thr + 104, INSERT, (r, t) -> {
                Stage q = r.at(thr + 46);
                Vec3 d = flat(q.throne().subtract(q.him().pos()));
                return new Shot(q.him().pos().add(0, q.him().h() * 0.9, 0).add(Lens.right(d).scale(q.him().h() * 1.5)), q.throne().add(0, 0.7, 0), Mth.lerp(Cam.ease((t - thr - 46) / 58), 17, 12), 0, false);
            }).free().bokeh(0).show("throne");
            b.take("looks_up_at_it", thr + 104, carved - 6, CLOSE, move(thr + 104, thr + 104, carved - 6, up, view(0.8, 26, 18), view(0.66, 18, 20))).show("him");
            b.take("to_you", carved - 6, carved + 34, MEDIUM, over(carved, YOU, HIM, 1.8, 1.0, 0.25, 34)).tag("you").show("him", "you");
            b.take("they_listen", carved + 34, carved + 88, MEDIUM, faces(carved + 34, carved + 88, 7.6, 5.4, 44, 38)).free().bokeh(0.2F).show("band");
            b.take("carved", carved + 88, war, CLOSE, hold(carved + 88, HIM, view(0.66, -16, 6))).show("him");
            b.take("the_warrior", war, war + 92, MEDIUM, move(war, war, war + 92, HIM.at(-0.06), view(1.5, -46, 10), view(1.0, 6, 12))).show("him");
            b.take("carry_the_world", war + 92, ON, CLOSE, move(war + 92, war + 92, end, HIM, view(0.82, 18, 5), view(0.48, 5, 6))).show("him");
        });
        SCENES.put("P4_THRONE", (b, s) -> {
            float moct = beat("p4.moctezuma", 18), gates = beat("p4.gates", 249), mis = beat("p4.mistake", 395), moon = beat("p4.moon", 581), lit = beat("p4.moonlit", 701), pro = beat("p4.prophecy", 747),
                    luna = beat("p4.lunaknows", 842), end = beat("p4.throne_end", 921);
            b.take("a_friend_once", 0, moct + 58, WIDE, move(0, 0, moct + 58, BODY.at(0.2), view(5.2, 26, 5).fov(30), view(4.2, 22, 5).fov(30))).free().bokeh(0.1F).show("him");
            b.take("moctezuma", moct + 58, moct + 148, MEDIUM, move(moct + 58, moct + 58, moct + 148, HIM.at(-0.08), view(1.05, 62, 3).at(-0.2, 0.1), view(0.85, 22, 5).at(-0.1, 0.1))).show("him");
            b.take("he_saw_a_god", moct + 148, gates, CLOSE, move(moct + 148, moct + 148, gates, HIM, view(0.7, -20, 12), view(0.54, -12, 14))).grade(DUSK, 0.06F).show("him");
            b.take("opened_the_gates", gates, gates + 78, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(gates);
                Vec3 d = flat(q.throne().subtract(q.him().pos())), side = Lens.right(d);
                double h = q.him().h();
                float k = Cam.ease(Mth.clamp((u - gates) / 78, 0, 1));
                return new Shot(q.him().pos().subtract(d.scale(h * 2.7)).add(side.scale(-h * (2.1 - 0.7 * k))).add(0, h * 0.8, 0), q.throne().lerp(q.face(), 0.35), 44 - 4 * k, 0, false);
            }, t, 1.2F, 0.85F)).free().bokeh(0).show("him", "throne");
            b.take("they_took_everything", gates + 78, mis, CLOSE, move(gates + 78, gates + 78, mis, HIM, view(0.76, 17, 4), view(0.52, 8, 5))).show("him");
            // cold, controlled: nothing moves
            b.take("not_his_mistake", mis, mis + 72, CLOSE, hold(mis, HIM, view(0.62, 0, 4).fov(30))).vignette(0.4F).show("him");
            b.take("take_it_from_me", mis + 72, moon, EXTREME, move(mis + 72, mis + 72, moon, HIM, view(0.52, -8, 5).fov(28), view(0.34, -3, 5).fov(28))).vignette(0.5F).show("him");
            b.take("dark_moon", moon, moon + 42, WIDE, behind(moon, moon + 42, 2.3, 1.5, 0.5, 0.9, 0.75, 46, 42)).free().bokeh(0).show("moon");
            b.take("the_mist", moon + 42, lit - 14, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(moon + 42);
                Vec3 d = moonward(q);
                float k = Cam.ease(Mth.clamp((u - moon - 42) / Math.max(1, lit - moon - 56), 0, 1));
                Vec3 eye = q.centre().subtract(d.scale(q.b() * 0.8)).add(Lens.right(d).scale(q.a() * (0.34 - 0.22 * k))).add(0, 1.0 + 2.2 * k, 0);
                return new Shot(eye, q.him().up(0.6).lerp(q.moon(), 0.06 + 0.12 * k), 50, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him");
            b.take("she_lights", lit - 14, lit + 32, INSERT, (r, t) -> new Shot(r.at(lit - 14).him().pos().subtract(moonward(r.at(lit - 14)).scale(4)).add(0, 4, 0), r.at(lit - 14).moon(), Mth.lerp(Cam.ease((t - lit + 14) / 46), 24, 17), 0, false))
                    .free().bokeh(0).vignette(0.5F).show("moon");
            b.take("night", lit + 32, pro + 6, WIDE, behind(lit + 32, pro + 6, 2.6, 2.4, 0.4, 0.55, 0.7, 48, 46)).free().bokeh(0).grade(NIGHT, 0.08F).show("him", "moon");
            Who m = toward(HIM, Stage::moon);
            b.take("fulfilled", pro + 6, luna, CLOSE, move(pro + 6, pro + 6, luna, m, view(0.82, -20, 16), view(0.58, -10, 18))).grade(NIGHT, 0.08F).show("him");
            b.take("la_luna_knows", luna, luna + 50, EXTREME, move(luna, luna, luna + 50, m, view(0.56, 14, 12), view(0.46, 9, 13))).grade(NIGHT, 0.08F).show("him");
            b.take("under_her", luna + 50, ON, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(luna + 50);
                Vec3 d = moonward(q);
                float k = Cam.ease(Mth.clamp((u - luna - 50) / Math.max(1, end - luna - 50), 0, 1));
                return new Shot(q.him().pos().subtract(d.scale(11 + 3 * k)).add(Lens.right(d).scale(4)).add(0, 0.8 + 4 * k, 0), q.him().up(1.0).lerp(q.moon(), 0.12), 56, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him", "moon");
        });
        SCENES.put("P4_BRETHREN", (b, s) -> {
            float line = beat("p4.brethren", 20), grant = beat("p4.grant", 139), turn = beat("p4.turn", 186), end = beat("p4.brethren_end", 246);
            b.take("my_brethren", 0, line + 48, MEDIUM, move(4, 0, line + 48, HIM.at(-0.08), view(1.3, 34, 10), view(1.0, 22, 12))).grade(NIGHT, 0.08F).show("him");
            b.take("every_face", line + 48, line + 88, WIDE, crane(line + 48, line + 88, q -> q.him().local(3.2, 1.2, -5.5), q -> q.him().local(2.6, 2.6, -5.5), q -> q.him().local(0, 7, 26), q -> q.him().local(0, 9, 28), 52, 46)).free().bokeh(0).show("him");
            b.take("he_asks", line + 88, grant, CLOSE, move(line + 88, line + 88, grant, HIM, view(0.72, -16, 6), view(0.58, -10, 7))).grade(NIGHT, 0.08F).show("him");
            b.take("grant_me", grant, turn - 2, FULL, move(grant, grant, turn - 2, BODY.at(0.2), view(1.7, 14, 24).fov(52), view(2.0, 6, 28).fov(54))).grade(JADE, 0.08F).show("him");
            b.take("she_turns", turn - 2, turn + 34, INSERT, (r, t) -> new Shot(r.at(turn).him().up(1).add(0, 12, 0).add(r.at(turn).him().right().scale(7)), r.at(turn).moon(), Mth.lerp(Cam.ease((t - turn + 2) / 36), 22, 16), 0, false)).free().bokeh(0).show("moon");
            b.take("the_dead_moon", turn + 34, ON, WIDE, behind(turn + 34, end, 3.0, 2.6, 0.12, 0.2, 1.1, 56, 54)).free().bokeh(0).show("him", "moon");
        });
        SCENES.put("P4_SOULS", (b, s) -> {
            float feel = beat("p4.feel", 214), end = beat("p4.souls_end", 366);
            b.take("they_pour", 0, 54, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(0);
                float k = Cam.ease(Mth.clamp(u / 54, 0, 1));
                Vec3 f = q.him().forward();
                return new Shot(q.centre().subtract(f.scale(q.a() * (0.62 - 0.2 * k))).add(q.him().right().scale(q.a() * 0.34)).add(0, 17 - 7 * k, 0), q.him().up(0.7), 66 - 8 * k, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him");
            b.take("bone_left_behind", 54, 110, WIDE, crane(54, 110, q -> q.centre().add(q.him().forward().scale(-(q.b() - 4))).add(q.him().right().scale(-7)).add(0, 2.4, 0),
                    q -> q.centre().add(q.him().forward().scale(-(q.b() - 3))).add(q.him().right().scale(3)).add(0, 3.6, 0), q -> q.centre().add(q.him().forward().scale(-(q.b() + 9))).add(q.him().right().scale(-2)).add(0, 7, 0),
                    q -> q.centre().add(q.him().forward().scale(-(q.b() + 9))).add(q.him().right().scale(5)).add(0, 8, 0), 48, 44)).free().bokeh(0).grade(JADE, 0.08F);
            b.take("the_band_gives", 110, 196, MEDIUM, faces(110, 196, 8.6, 5.2, 48, 40)).free().bokeh(0.1F).grade(JADE, 0.08F).show("band");
            b.take("filling", 196, feel, CLOSE, move(196, 196, feel, HIM, view(0.75, 12, 12), view(0.56, 7, 12))).grade(JADE, 0.16F).show("him");
            b.take("i_feel_them", feel, feel + 62, MEDIUM, move(feel, feel, feel + 9, HIM.at(-0.08), view(0.6, 5, 12).fov(56), view(1.35, 8, 18).fov(58))).jolt(feel, 0.6F, 8).grade(JADE, 0.16F).show("him");
            b.take("all_of_them", feel + 62, ON, WIDE, move(feel + 62, feel + 62, end, BODY.at(0.25), view(2.4, -34, 18).fov(52), view(3.8, -8, 14).fov(56))).free().grade(JADE, 0.12F).show("him");
        });
        SCENES.put("P4_HALFBAKED", (b, s) -> {
            float burst = beat("p4.burst", 112), flash = beat("p4.flash", 196), clear = beat("p4.clear", 222), gua = beat("p4.guardian", 266), end = beat("p4.halfbaked_end", 375);
            b.take("half_baked", 0, burst, CLOSE, move(0, 0, burst, HIM, view(0.86, 14, 8), view(0.5, 4, 10))).grade(JADE, 0.12F).show("him");
            b.take("burst", burst, burst + 40, MEDIUM, move(burst, burst, burst + 9, BODY.at(0.12), view(1.0, 3, 16).fov(62), view(2.3, 8, 18).fov(64))).jolt(burst, 1F, 8).grade(JADE, 0.2F).show("him");
            b.take("it_takes_him", burst + 40, flash + 8, CLOSE, move(burst + 40, burst + 40, flash, HIM, view(0.8, -24, 20), view(0.5, -10, 18))).hand(0.04F).grade(JADE, 0.24F).flash(rise(flash - 6, 10)).show("him");
            b.take("the_guardian", flash + 8, gua - 6, FULL, move(clear, flash + 8, gua - 6, BODY.at(0.2), view(2.7, 44, 14).fov(50), view(2.2, 12, 18).fov(50))).flash(burst(flash + 8, 14, 1)).show("him");
            b.take("his_name", gua - 6, gua + 54, CLOSE, move(gua, gua - 6, gua + 54, HIM.at(0.06), view(1.1, -12, 20), view(0.7, -4, 18))).grade(JADE, 0.06F).show("him");
            b.take("the_dead_coliseum", gua + 54, ON, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(gua + 54);
                float k = Cam.ease(Mth.clamp((u - gua - 54) / Math.max(1, end - gua - 54), 0, 1));
                Vec3 f = q.him().forward();
                return new Shot(q.him().pos().add(f.scale(9 + 11 * k)).add(q.him().right().scale(4 + 3 * k)).add(0, 1.0 + 8 * k, 0), q.him().up(0.7 + 0.5 * k), 58, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him");
        });
        SCENES.put("P4_BOW", (b, s) -> {
            float loose = PaponBossEntity.BOW_LOOSE, hit = PaponBossEntity.BOW_HIT, smoke = PaponBossEntity.BOW_SMOKE, call = beat("p4.bowline", 112), end = beat("p4.bow_end", 245);
            Who bow = new Who(Stage::handL, q -> q.him().yaw(), q -> 1F);
            b.take("the_bow", 0, 28, INSERT, move(4, 0, 28, bow, view(3.4, -26, 6).fov(36), view(2.6, -16, 6).fov(36))).grade(JADE, 0.08F).show("him");
            b.take("draws", 28, loose, MEDIUM, move(30, 28, loose, toward(HIM, Stage::moon).at(-0.02), view(1.0, -28, 14), view(0.7, -16, 14))).show("him");
            b.take("looses", loose, smoke, WIDE, (r, t) -> {
                Stage q = r.at(loose);
                Vec3 d = moonward(q);
                return new Shot(q.him().pos().subtract(d.scale(q.him().h() * 1.9)).add(Lens.right(d).scale(q.him().h() * 1.3)).add(0, q.him().h() * 0.45, 0), q.moon(), Mth.lerp(Cam.ease((t - loose) / Math.max(1, hit - loose)), 46, 24), 0, false);
            }).free().bokeh(0).jolt(loose, 0.3F).jolt(hit, 0.6F, 6).show("moon");
            b.take("the_sky_tears", smoke, call - 4, WIDE, (r, t) -> {
                Stage q = r.at(t);
                Vec3 d = moonward(q);
                return new Shot(q.centre().subtract(d.scale(q.a() * 0.4)).add(0, 5, 0), q.smoke() != null ? q.smoke() : q.moon(), 52 - 5 * Cam.ease(Mth.clamp((t - smoke) / 30, 0, 1)), 0, false);
            }).free().bokeh(0).hand(0.05F);
            b.take("calls_them_down", call - 4, call + 64, MEDIUM, move(call, call - 4, call + 64, HIM.at(-0.06), view(1.25, 26, 22), view(0.95, 14, 20))).show("him");
            b.take("it_answers", call + 64, ON, WIDE, behind(call + 64, end, 2.6, 2.1, 0.15, 0.3, 1.0, 58, 54)).free().bokeh(0).show("him");
        });
        SCENES.put("P4_SERPENTS", (b, s) -> {
            b.take("out_of_the_smoke", 0, 54, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 a = q.serpentA() == null ? q.moon() : q.serpentA(), c = q.serpentB() == null ? a : q.serpentB(), d = moonward(r.at(0));
                return new Shot(q.centre().subtract(d.scale(q.a() * 0.35)).add(0, 4, 0), a.lerp(c, 0.5), 50, 0, false);
            }, t, 1.2F, 0.8F)).free().bokeh(0);
            // from the sand by him, the whole length of it going over: how big it is
            b.take("over_your_head", 54, 122, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u), q0 = r.at(54);
                return new Shot(q0.him().local(3.4, 0.5, -4.2), q.serpentA() == null ? q.him().up(3) : q.serpentA(), 70, 0, false);
            }, t, 1.3F, 0.75F)).free().bokeh(0).hand(0.04F);
            b.take("kukulcan", 122, 158, MEDIUM, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u), q0 = r.at(122);
                Vec3 at = q.serpentB() == null ? q.moon() : q.serpentB(), at0 = q0.serpentB() == null ? q0.moon() : q0.serpentB();
                return new Shot(q0.centre().add(0, 30, 0).add(at0.subtract(q0.centre()).multiply(1, 0, 1).scale(0.35)), at, 30, 0, false);
            }, t, 1.3F, 0.75F)).free().bokeh(0);
            if (!s.band().isEmpty()) b.take("the_band_is_up", 158, 238, MEDIUM, faces(158, 238, 8.4, 5.4, 50, 42)).free().bokeh(0.2F).show("band");
            b.take("circling", s.band().isEmpty() ? 158 : 238, ON, WIDE, (r, t) -> {
                Stage q = r.at(t);
                return new Shot(q.centre().add(moonward(q).scale(q.a() * 1.7)).add(0, 58, 0), q.centre().add(0, 14, 0), 62, 0, false);
            }).free().bokeh(0);
        });
        SCENES.put("P4_TALKING", (b, s) -> b.take("now_we_are_talking", 0, ON, CLOSE, move(0, 0, beat("p4.talking_end", 54), HIM, view(0.82, -14, 12), view(0.6, -6, 12))).punch(beat("p4.talking", 6) + 4, 3).show("him"));
        SCENES.put("P4_TOBAND", (b, s) -> b.take("to_the_band", 0, ON, FULL, ride(0, 90, BODY.at(0.15), view(1.9, -34, 10), view(1.5, -24, 10))).show("him"));
        SCENES.put("P4_HONOR", (b, s) -> {
            // steady (the user, 2026-10-05): one two-shot he asks in, one of the band saying goodbye, and back on it; the side is the stage's
            float song = beat("p4.song", 263), fa = beat("p4.farewell_a", 139), nod = beat("p4.nod", 232), end = beat("p4.honor_end", 311);
            Take.Fn both = (r, t) -> Cam.settle(u -> {
                Stage q = r.at(6), n = r.at(u);
                Body m = q.member(0);
                Vec3 sing = m == null ? q.bandMiddle().add(0, 1.5, 0) : m.up(0.72), him = q.him().up(0.62), d = flat(sing.subtract(him));
                Vec3 side = Lens.right(d);
                if (side.dot(Lens.right(q.stageForward())) < 0) side = side.scale(-1);
                Vec3 mid = him.lerp(sing, 0.45);
                float k = Cam.ease(Mth.clamp(u / Math.max(1, song), 0, 1)), pan = Cam.ease(Mth.clamp((u - song) / 34, 0, 1));
                Body horn = q.member(BandRole.TRUMPET_2.ordinal());
                Vec3 brass = horn == null ? q.bandMiddle() : horn.up(0.6);
                double wide = him.distanceTo(sing) * 1.25 + 4.6 - 1.6 * k;
                return new Shot(mid.add(side.scale(wide)).add(d.scale(2.2)).add(0, 0.7, 0), mid.lerp(brass, pan), 40 - 6 * pan, 0, false);
            }, t, 1.0F, 0.95F);
            b.take("one_last_song", 0, fa - 6, FULL, both).free().bokeh(0.1F).show("him", "singer");
            b.take("goodbyes", fa - 6, nod - 4, MEDIUM, crane(fa - 6, nod - 4, q -> pit(q, 8.0, 1.7, 2.2), q -> pit(q, 6.2, 1.6, 1.4), q -> pit(q, 0, 1.3, 0), q -> pit(q, 0, 1.3, 0), 44, 40)).free().bokeh(0.15F).show("band");
            b.take("si_jefe", nod - 4, ON, FULL, both).free().bokeh(0.1F).show("him", "singer");
        });
        SCENES.put("P4_MUCHACHAS", (b, s) -> {
            float clap = beat("p4.clap", 61), twirl = beat("p4.twirl", 123), dip = beat("p4.dip", 181);
            Who m = toward(HIM, Stage::centre);
            b.take("where_are_they", 0, clap - 3, CLOSE, move(0, 0, clap - 3, m, view(0.85, 18, 7), view(0.7, 11, 8))).show("him");
            b.take("claps", clap - 3, clap + 9, MEDIUM, hold(clap, m.at(-0.1), view(1.1, -20, 8))).punch(clap, 5).show("him");
            b.take("they_rise", clap + 9, twirl, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 at = q.dancers().isEmpty() ? q.bandMiddle() : Stage.middle(q.dancers()), in = flat(q.centre().subtract(at));
                float k = Cam.ease(Mth.clamp((u - clap - 9) / Math.max(1, twirl - clap - 9), 0, 1));
                return new Shot(at.add(in.scale(11.5 - 2 * k)).add(Lens.right(in).scale(-3 + 4.5 * k)).add(0, 0.7 + 0.9 * k, 0), at.add(0, 1.4, 0), 50, 0, false);
            }, t, 1.2F, 0.85F)).free().bokeh(0.1F).grade(JADE, 0.08F).show("dancers");
            b.take("twirl", twirl, dip, FULL, pair(twirl, dip, 6.8, 6.0, 1.4, 0.45, 18)).free().bokeh(0.3F).show("him");
            b.take("dip", dip, ON, MEDIUM, pair(dip, dip + 50, 5.2, 4.4, 0.9, 0.36, -26)).free().bokeh(0.45F).show("him");
        });
        SCENES.put("P4_GOODTIME", (b, s) -> {
            float dance = beat("p4.dance", 24), line = beat("p4.goodtime", 125), erupt = beat("p4.erupt", 164);
            float cut = dance + 26;
            b.take("he_comes", 0, cut, FULL, (r, t) -> over(t, YOU, BODY.at(0.2), 2.0, 1.1, 0.1, 46).at(r, t)).tag("you").bokeh(0.1F).show("him", "you");
            b.take("a_dance", cut, line, CLOSE, move(cut + 6, cut, line, HIM, view(0.85, -15, 11), view(0.55, -5, 11))).show("him");
            b.take("show_me", line, erupt + 3, EXTREME, move(line, line, line + 8, HIM.at(-0.05), view(0.62, 7, 10), view(0.48, 4, 11))).jolt(line + 4, 0.4F, 7).grade(JADE, 0.1F).show("him");
            b.take("erupts", erupt + 3, ON, WIDE, move(erupt + 3, erupt + 3, erupt + 60, BODY.at(0.3), view(1.9, -20, 24).fov(62), view(3.6, 34, 18).fov(64))).jolt(erupt + 4, 0.6F, 8).free().bokeh(0).show("him");
        });
    }

    /** From behind him, off to one side of his wings, up past him at the moon (heights and distances in his own heights). */
    private static Take.Fn behind(float t0, float t1, double back0, double back1, double up0, double up1, double side, float f0, float f1) {
        return (r, t) -> Cam.settle(u -> {
            Stage q = r.at(t0);
            Vec3 d = moonward(q);
            double h = q.him().h();
            float k = Cam.ease(Mth.clamp((u - t0) / Math.max(1, t1 - t0), 0, 1));
            Vec3 eye = q.him().pos().subtract(d.scale(h * Mth.lerp(k, back0, back1))).add(Lens.right(d).scale(h * side)).add(0, h * Mth.lerp(k, up0, up1), 0);
            // the moon high on the open side, him low on the other
            return new Shot(eye, q.him().up(0.9).lerp(eye.add(q.moon().subtract(eye).normalize().scale(eye.distanceTo(q.him().up(0.9)))), 0.55), Mth.lerp(k, f0, f1), 0, false);
        }, t, 1.1F, 0.9F);
    }

    /** Him and the muchacha he dances with, from the sand, turning slowly round them. */
    private static Take.Fn pair(float t0, float t1, double d0, double d1, double up, double look, double angle) {
        return (r, t) -> Cam.settle(u -> {
            Stage q = r.at(t0), n = r.at(u);
            Body her = nearest(q), now = nearest(n);
            Vec3 to = her == null ? q.him().forward() : flat(her.pos().subtract(q.him().pos())), side = Lens.right(to);
            Vec3 mid = her == null ? q.him().pos() : q.him().pos().lerp(her.pos(), 0.5), aim = now == null ? n.him().pos() : n.him().pos().lerp(now.pos(), 0.45);
            if (side.dot(q.centre().subtract(mid)) < 0) side = side.scale(-1);
            float k = Mth.clamp((u - t0) / Math.max(1, t1 - t0), 0, 1);
            double a = Math.toRadians(angle * (1 - k));
            Vec3 dir = side.scale(Math.cos(a)).add(to.scale(Math.sin(a)));
            return new Shot(mid.add(dir.scale(Mth.lerp(k, d0, d1))).add(0, up, 0), aim.add(0, n.him().h() * look, 0), 46, 0, false);
        }, t, 1.3F, 0.8F);
    }

    private static Body nearest(Stage s) {
        Body best = null;
        for (Body d : s.dancers()) if (best == null || d.pos().distanceToSqr(s.him().pos()) < best.pos().distanceToSqr(s.him().pos())) best = d;
        return best;
    }

    /** Every state with a film. */
    public static final Set<String> KEYS = Set.copyOf(SCENES.keySet());
}
