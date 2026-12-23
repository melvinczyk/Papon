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

    /** From the middle of the sand out past you. */
    private static Vec3 away(Stage s) { return flat(s.you().subtract(s.centre())); }

    /** The storm breaking, and the end of the world: it is getting away from him, and he calls all of it down. */
    private static void rage(Book b, Stage s) {
        boolean last = s.extra().equals("3");
        float burst = beat(last ? "p4r.burst3" : "p4r.burst2", 102);
        Who you = toward(HIM, Stage::you), body = toward(BODY, Stage::you);
        if (last) {
            b.take("no_no_no", 0, 30, FULL, ride(0, 30, you, view(3.8, -28, 14), view(3.0, -20, 13))).vignette(0.4F).show("him");
            b.take("ten_thousand_years", 30, 74, MEDIUM, move(30, 30, 74, you, view(2.2, 20, -14), view(1.6, 12, -13))).vignette(0.4F).show("him");
            b.take("not_tonight", 74, burst - 12, FULL, move(74, 74, burst - 12, body, view(4.1, -20, 20).fov(60), view(3.42, -14, 20).fov(58))).free().show("him");
            b.take("not_to_you", burst - 12, burst + 14, MEDIUM, move(burst - 12, burst - 12, burst + 14, you, view(1.34, 0, 6), view(1.12, 0, 6))).vignette(0.5F).show("him");
        } else {
            b.take("enough", 0, 26, FULL, ride(0, 26, you, view(3.6, 28, 9), view(3.0, 20, 9))).show("him");
            // the names, and each of them over his shoulder
            b.take("each_by_name", 26, 68, WIDE, move(26, 26, 68, body, view(7.07, 30, 24).at(-0.2, -0.12).fov(68), view(6.38, 20, 24).at(-0.2, -0.12).fov(68))).free().bokeh(0).show("him");
            b.take("with_me", 68, burst + 12, MEDIUM, move(68, 68, burst + 12, you, view(2.74, 16, 9), view(1.74, 6, 9))).show("him");
        }
        b.take("it_answers", burst + (last ? 14 : 12), ON, WIDE, crane(burst + 12, burst + 50, q -> bowl(q, q.b() * 0.86, 16, q.a() * 0.3), q -> bowl(q, q.b() * 0.94, 20, q.a() * 0.38), q -> q.him().up(0.1), q -> q.him().up(-0.3), 66, 72))
                .jolt(burst + 14, 0.6F, 8).free().bokeh(0).show("him");
    }

    /** The Final Guardian's death: no hurry in it, and at the end of it nothing moves. */
    private static void death(Book b, Stage s) {
        float land = beat("death.land", 16), up = beat("death.up", 44), knees = beat("death.knees", 96), tru = beat("death.true", 128), thr = beat("death.throne", 174), them = beat("death.them", 240),
                last = beat("death.last", 306), still = beat("death.still", 340), ad = beat("death.adios", 322);
        // the same high place the scar was opened from
        b.take("thrown", 0, up - 2, WIDE, still(0, q -> bowl(q, 13, 11, -7), q -> q.centre().add(0, 2, 0), 66)).jolt(land, 0.7F, 6).free().show("him");
        b.take("the_music_goes", up - 2, up + 38, WIDE, faces(up - 2, up + 50, 6.0, 5.0, 44, 40)).free().bokeh(0.2F).show("band");
        b.take("knees", up + 38, tru - 6, FULL, move(knees, up + 38, tru - 6, BODY, view(4.1, -34, -15).at(0.24, 0.05), view(3.53, -28, -15).at(0.24, 0.05))).jolt(knees, 0.25F, 5).show("him");
        b.take("it_was_true", tru - 6, thr - 8, CLOSE, move(tru - 6, tru - 6, thr - 8, HIM, view(1.43, -16, -17), view(1.2, -10, -16))).vignette(0.36F).show("him");
        b.take("yours_now", thr - 8, them - 12, FULL, over(thr, YOU, HIM.at(-0.1), 11.5, -4.2, 1.0, 42)).tag("you").tag("dominant").show("him", "you");
        // them behind him, and in to him: one breath, one shot
        b.take("keep_it_warm", them - 12, ad - 8, MEDIUM, ride(them - 12, ad - 8, HIM, view(4.6, 40, -12).at(0.25, 0.05), view(1.3, 8, 1))).vignette(t -> 0.36F * Mth.clamp((t - them) / 60, 0, 1)).show("him");
        // every hat in the band down, and the singer's last, for all of them
        b.take("good_night", ad - 8, still - 6, FULL, move(ad - 8, ad - 8, still - 6, SINGER, view(1.9, 26, 13), view(1.5, 18, 14))).lit(0.35F).free().bokeh(0.1F).show("band", "singer");
        b.take("nothing_moves", still - 6, ON, WIDE, still(still, q -> q.centre().add(moonward(q).scale(-25)).add(Lens.right(moonward(q)).scale(4.6)).add(0, 1.6, 0), q -> q.him().up(2.7), 56)).free().bokeh(0).tag("locked").tag("you").show("him");
    }

    /** Out over the counter, looking down at whoever is at the window. */
    /** A place about the little Papon at the window: to his right, up, before him. */
    private static Vec3 fromTheCounter(Stage q, double back, double up) { return q.him().up(0).add(q.him().forward().scale(1.45 - back)).add(q.him().right().scale(-0.35)).add(0, up, 0); }

    private static Vec3 little(Stage q, double right, double up, double forward) { return q.dancers().isEmpty() ? q.face() : q.dancers().get(0).local(right, up, forward); }

    private static float beat(String k, int or) { return VoiceLines.beat(k, or); }

    private static final Who YOU = new Who(s -> s.you().add(0, 1.55, 0), Stage::youYaw, s -> 1.8F);
    private static final Who SINGER = member(BandRole.SINGER.ordinal());
    /** The little Papon at the truck's window. */
    private static final Who LITTLE = dancer(0);
    private static final int FREE = com.groid.papon.entity.npc.TacoVendorEntity.FREE;

    private static final int GOLD = 0xFFB040, BLOOD = 0x7A0A0A, COLD = 0x20304A, NIGHT = 0x101A3A, JADE = 0x1E6B4A, DUSK = 0x7A3A18;

    /** 1 falling to 0 over {@code n} ticks from {@code at}. */
    private static Take.Curve burst(float at, float n, float peak) { return t -> t < at ? 0 : peak * Math.max(0, 1 - (t - at) / n); }

    private static Take.Curve rise(float at, float n) { return t -> Mth.clamp((t - at) / n, 0, 1); }

    /** An eye shutting and opening round {@code at}. */
    private static float blink(float t, float at, float half) { return Mth.clamp(1.25F - Math.abs(t - at) / half, 0, 1); }

    // ------------------------------------------------------------------ the unmasking

    static {
        // (2026-12-23) the tests: he wants it to be fake so badly. All from his left, the coupon's side, till he looks down at the plate
        SCENES.put("V_INSPECTING", (b, s) -> {
            b.take("one_coupon", 0, 42, WIDE, crane(0, 42, q -> q.him().local(-10.6, 2.4, 11.6), q -> q.him().local(-7.6, 1.4, 8.2), q -> q.him().local(0, 0.75, 1.4), q -> q.him().local(0, 0.85, 1.1), 50, 46)).free().show("him", "little");
            b.take("reads_it", 42, 84, MEDIUM, move(42, 42, 84, HIM, view(1.61, -34, 3), view(1.44, -26, 3))).show("him");
            b.take("bites_it", 84, 114, MEDIUM, move(84, 84, 114, HIM, view(1.5, 6, 13).at(0, 0.12), view(1.36, 4, 13).at(0, 0.12))).show("him");
            b.take("weighs_it", 114, 157, FULL, over(114, LITTLE, HIM, 4.8, 2.4, 0.5, 46)).free().show("him");
            b.take("to_the_light", 157, FREE - 2, MEDIUM, move(157, 157, FREE - 2, HIM, view(1.94, -36, 14), view(1.65, -30, 12))).show("him");
            b.take("for_free", FREE - 2, 262, CLOSE, move(FREE - 2, FREE - 2, 250, HIM, view(1.34, 2, 3), view(1.15, 0, 3))).show("him");
            // down there: the plate
            b.take("the_plate", 262, ON, MEDIUM, crane(262, 312, q -> fromTheCounter(q, 0.1, 2.05), q -> fromTheCounter(q, -0.35, 1.95), q -> little(q, 0, 0.95, 0.2), q -> little(q, 0, 1.05, 0.2), 66, 56)).free().show("little");
        });
        SCENES.put("V_FRAUD", (b, s) -> {
            b.take("fraud", 0, 50, MEDIUM, move(0, 6, 30, HIM, view(1.65, -16, 6).fov(52), view(2.51, -22, 8).fov(56))).jolt(8, 0.5F, 5).jolt(20, 0.4F, 6).show("him");
            // it comes off in the middle of the word, and nobody moves
            b.take("it_slips", 50, 84, CLOSE, hold(50, HIM, view(1.34, -4, 2))).show("him");
            b.take("he_saw", 84, 108, CLOSE, crane(84, 108, q -> fromTheCounter(q, 0, 1.6), q -> fromTheCounter(q, -0.15, 1.5), q -> little(q, 0, 1.08, 0.2), q -> little(q, 0, 1.15, 0.2), 54, 46)).free().show("little");
            b.take("back_on", 108, ON, MEDIUM, move(108, 130, 170, HIM, view(2.3, -26, -13), view(1.75, -20, -13))).show("him");
        });
        SCENES.put("V_EXPOSED", (b, s) -> {
            // the street: his lit window, everyone gone, and you
            b.take("caught", 0, 40, WIDE, move(0, 0, 40, HIM, view(8.44, -34, -4).fov(46), view(6.16, -25, -2).fov(44))).show("him");
            b.take("sweat", 40, 86, CLOSE, vertigo(40, 41, 84, HIM, view(1.26, -5, -13), 26, 58)).grade(COLD, 0.10F).hand(0.02F).show("him");
        });
        SCENES.put("V_UNMASK", (b, s) -> {
            b.take("rip", 0, 73, CLOSE, move(0, 0, 46, HIM, view(1.7, -40, 3).fov(50), view(1.36, -10, 5).fov(46))).punch(20, 6).jolt(20, 0.3F).show("him");
            // the light comes off it
            b.take("norwood", 73, ON, MEDIUM, move(73, 73, 106, HIM.at(0.12), view(2.3, -30, -8).fov(56), view(1.8, -22, -13).fov(56))).grade(GOLD, 0.10F).flash(burst(74, 6, 0.4F)).show("him");
        });
        SCENES.put("V_REALIZE", (b, s) -> {
            b.take("a_draught", 0, 39, FULL, move(0, 0, 41, HIM, view(3.88, -8, 2).fov(70), view(3.31, -5, 2).fov(70))).grade(COLD, 0.08F).show("him");
            b.take("everyone_saw", 39, ON, CLOSE, (r, t) -> Cam.dutch(vertigo(39, 42, 86, HIM, view(1.15, 4, -14), 58, 24).at(r, t), 7 * Cam.ease(Mth.clamp((t - 38) / 44, 0, 1))))
                    .grade(COLD, 0.14F).vignette(0.45F).tag("dutch").show("him");
        });
        SCENES.put("V_RAGE", (b, s) -> {
            b.take("boil", 0, 31, MEDIUM, move(0, 0, 31, HIM, view(2.1, -34, 14), view(1.62, -26, 15))).hand(0.03F).grade(BLOOD, 0.2F).vignette(0.6F, 0x3A0000).show("him");
            b.take("bellow", 31, ON, FULL, move(31, 32, 46, HIM, view(2.9, -6, 15).fov(58), view(4.0, -12, 18).fov(62))).jolt(34, 0.6F, 5).show("him");
        });

        // -------------------------------------------------------------- his entrance
        SCENES.put("LEAP_OUT", (b, s) ->
            // from the kerb, low: out through the window at you
            b.take("out", 0, 30, WIDE, still(0, q -> q.you().add(q.him().right().scale(-11.5)).add(q.him().forward().scale(5)).add(0, 0.5, 0), q -> q.him().up(0.35), 53)).jolt(20, 0.5F).show("him"));
        SCENES.put("CHUG", (b, s) -> {
            b.take("bottle", 0, 40, FULL, move(0, 0, 40, HIM, view(3.4, -52, 8), view(2.9, -40, 9))).show("him");
            b.take("glug", 40, 72, MEDIUM, move(40, 40, 72, HIM, view(1.52, -34, 15), view(1.26, -24, 19))).grade(GOLD, 0.08F).show("him");
            b.take("empty", 72, 102, MEDIUM, over(72, YOU, HIM, 2.2, -1.2, 0.25, 40)).jolt(89, 0.25F).tag("you").show("him");
            b.take("breakfast", 102, ON, CLOSE, move(102, 102, 144, HIM, view(1.45, -24, 13), view(1.24, -15, 14))).hand(0.03F).show("him");
        });
        SCENES.put("ROAR", (b, s) ->
            b.take("roar", 0, ROAR_LENGTH, FULL, move(0, 3, 20, HIM, view(2.6, -14, 15).fov(52), view(3.9, -20, 19).fov(60))).jolt(5, 0.7F, 5).show("him"));
    }

    // ------------------------------------------------------------------ phase two, on the ground

    static {
        SCENES.put("P2_KNEEL", (b, s) -> {
            b.take("knee", 0, 42, WIDE, move(0, 0, 42, HIM.at(0.35), view(7.4, 40, -9).fov(46), view(5.2, 30, -8).fov(46))).jolt(11, 0.3F).show("him");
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
            b.take("blood", 0, apron - 8, CLOSE, move(0, 0, apron - 8, HIM, view(1.5, 24, 2), view(1.16, 15, 3))).show("him");
            // down his front with his eyes: the apron, and what is on it
            b.take("good_apron", apron - 8, enough - 8, FULL, move(apron - 8, apron - 8, enough - 8, HIM.at(0.12), view(3.2, 40, -8).fov(40), view(2.7, 32, -7).fov(40))).show("him");
            b.take("enough", enough - 8, rip - 4, MEDIUM, ride(enough - 8, rip - 4, HIM, view(2.2, -8, 13), view(1.6, -3, 14))).show("him");
            b.take("apron", rip - 4, end + ON, FULL, move(rip, rip - 4, end, HIM.at(-0.05), view(2.9, 34, 8), view(3.6, 24, 10))).punch(rip, 5).jolt(rip, 0.3F).show("him");
        });
        SCENES.put("P2_SEASON", (b, s) -> {
            float golden = beat("season.golden", 84), kiss = beat("season.kiss", 118);
            b.take("shaker", 0, 42, WIDE, move(0, 0, 42, HIM.at(0.5), view(7.6, 16, 9).at(-0.2, 0), view(5.8, 8, 11).at(-0.2, 0))).show("him");
            b.take("salt", 42, golden - 8, MEDIUM, move(42, 42, golden - 8, HIM.at(0.1), view(2.7, 8, -38).at(-0.2, 0.32).fov(44), view(2.0, 26, -34).at(-0.2, 0.32).fov(44))).show("him");
            b.take("golden", golden - 8, ON, CLOSE, ride(golden - 8, kiss + 8, HIM, view(1.48, 24, 4), view(1.09, 7, 7))).grade(GOLD, 0.2F).flash(burst(golden - 4, 9, 0.75F))
                    .jolt(golden - 4, 0.4F).punch(kiss + 2, 4).show("him");
        });
        SCENES.put("P2_SCREAM", (b, s) -> {
            float out = beat("scream.end", 70) - 14;
            b.take("scream", 0, 30, MEDIUM, move(0, 13, 26, HIM, view(1.65, 30, 12).fov(50), view(2.51, 25, 17).fov(58))).jolt(15, 0.8F, 6).grade(GOLD, 0.15F).vignette(0.4F).show("him");
            b.take("wings", 30, ON, FULL, move(30, 30, out + 14, HIM, view(3.31, 20, 16).fov(56), view(5.24, 12, 20).fov(58))).jolt(38, 0.3F, 6).grade(GOLD, 0.2F).flash(rise(out, 12)).show("him");
        });
    }

    // ------------------------------------------------------------------ El Coliseo Papa

    /** A place in the bowl: {@code out} from its middle toward the stands across from the band, {@code side} along them. */
    private static Vec3 bowl(Stage s, double out, double up, double side) {
        Vec3 f = s.stageForward();
        return s.centre().add(f.scale(out)).add(Lens.right(f).scale(side)).add(0, up, 0);
    }

    /** Between him and the singer, at their faces. */
    private static Vec3 twoOfThem(Stage s) {
        Body m = s.member(0);
        return m == null ? s.face() : s.him().up(0.6).lerp(m.up(0.6), 0.35);
    }

    /** About the guitarron's chair: {@code out} to its open side along the stage. */
    private static Vec3 gordo(Stage s, double out, double up, double front) {
        Body g = s.member(BandRole.GUITARRON.ordinal());
        Vec3 f = s.stageForward(), at = g == null ? s.bandMiddle() : g.pos();
        return at.add(Lens.right(f).scale(-out)).add(0, up, 0).add(f.scale(front));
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
                b.take("clears", 0, ON, FULL, move(0, 0, 60, BODY, view(3.42, 12, 14), view(2.05, 4, 10))).flash(burst(0, 14, 1)).show("him");
                return;
            }
            float wel = beat("arrive.welcome", 46), r1 = beat("arrive.roar1", 89), lis = beat("arrive.listos", 105), r2 = beat("arrive.roar2", 135), mus = beat("arrive.musica", 161),
                    hush = beat("arrive.hush", 196);
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            float on = beat("arrive.lights", 48);
            // nothing: you, and a great many of them breathing
            b.take("in_the_dark", 0, on, WIDE, crane(0, on, q -> q.you().add(away(q).scale(4.6)).add(0, 1.9, 0), q -> q.you().add(away(q).scale(3.6)).add(0, 1.7, 0), q -> q.you().add(away(q).scale(-2)).add(0, 1.5, 0), q -> q.you().add(away(q).scale(-2)).add(0, 1.6, 0), 56, 52)).flash(burst(0, 16, 1)).free().tag("you").show("you");
            // somebody throws the switch on the sun
            b.take("bowl", on, wel - 3, WIDE, crane(on + 6, wel + 6, q -> bowl(q, q.b() + 2, 15, -11), q -> bowl(q, q.b() - 5, 6, -6), q -> q.centre().add(0, 5, 0), q -> q.him().up(0.7), 66, 46))
                    .flash(burst(on, 10, 0.7F)).free().show("him");
            // the welcome, and the roar that comes back: the lens gives ground to it
            b.take("welcome", wel - 3, lis - 1, MEDIUM, move(wel, wel - 3, lis - 1, HIM.facing(q -> q.stageYaw() - 24), view(1.9, -22, 14), view(2.8, -14, 17))).jolt(r1 + 1, 0.2F, 6).show("him");
            b.take("listos", lis - 1, r2 + 1, CLOSE, move(lis, lis - 1, r2, HIM.facing(q -> q.stageYaw() + 24), view(1.52, 18, 13), view(1.26, 10, 15))).show("him");
            // from in among them
            b.take("from_the_rows", r2 + 1, mus - 5, WIDE, crane(r2, mus - 5, q -> seat(q, 14, 4.4), q -> seat(q, 11, 4.0), q -> q.him().up(0.7), q -> q.him().up(0.7), 40, 32)).jolt(r2 + 2, 0.2F, 6).free().show("him");
            // he throws it to the band: seen from where they lie
            b.take("musica", mus - 5, hush, MEDIUM, move(mus + 6, mus - 5, hush, band, view(2.05, -17, -10).fov(20), view(1.75, -13, -10).fov(20))).bokeh(0.35F).show("him");
            b.take("smile_dies", hush, ON, CLOSE, move(hush, hush, hush + 34, band, view(1.26, -10, 2), view(1.05, -6, 3))).show("him");
        });
        SCENES.put("P2_NOTICE", (b, s) -> {
            float res = beat("notice.resting", 90), fume = beat("notice.fume", 167);
            Who band = HIM.facing(q -> q.stageYaw() + 180), house = HIM.facing(Stage::stageYaw);
            b.take("asleep", 0, 18, INSERT, crane(0, 20, q -> pit(q, 5.6, 1.7, -2.8), q -> pit(q, 5.0, 1.6, -1.6), q -> pit(q, 0, 1.2, -2.0), q -> pit(q, 0, 1.2, -1.0), 40, 38)).free().bokeh(0.4F).show("band");
            b.take("maestro", 18, res - 14, MEDIUM, move(18, 18, res - 14, band, view(1.56, -30, 4), view(1.3, -20, 4))).show("him");
            // round to his public with that smile: head on, nowhere to hide
            b.take("meditating", res - 14, fume - 3, CLOSE, move(res + 2, res - 14, fume - 3, house, view(1.61, 13, 2).fov(34), view(1.12, 5, 2).fov(34))).show("him");
            b.take("fume", fume - 3, ON, CLOSE, move(fume - 3, fume - 3, fume + 22, house, view(1.2, -34, 13).fov(46), view(1.02, -28, 15).fov(46))).grade(BLOOD, 0.16F).vignette(0.5F, 0x300000).show("him");
        });
        SCENES.put("P2_MARCH", (b, s) ->
            // down a long lens from the foot of the stage: he comes at them
            b.take("march", 0, ON, FULL, crane(0, 46, q -> pit(q, -1.6, 5.2, -3.6), q -> pit(q, -1.2, 4.7, -3.2), q -> q.him().up(-0.4), q -> q.him().up(0), 54, 56)).free().bokeh(0.2F).show("him"));
        SCENES.put("P2_WAKE", (b, s) -> {
            float line = beat("wake.line", 42), end = beat("wake.end", 130), cut = line + 46;
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            // the two of them from the end of the stage: the sleeper near, him over him, the bowl behind
            b.take("whack", 0, line - 2, MEDIUM, crane(0, line, q -> pit(q, 5.4, 1.7, 5.8), q -> pit(q, 5.2, 1.4, 4.9), FightTakes::twoOfThem, FightTakes::twoOfThem, 62, 56)).free().jolt(17, 0.35F).jolt(27, 0.35F).jolt(37, 0.5F).show("him", "singer");
            b.take("despierten", line - 2, cut, CLOSE, crane(line - 2, cut, q -> pit(q, 7.0, 0.6, 6.6), q -> pit(q, 6.7, 0.6, 5.6), q -> q.him().up(0.6), q -> q.him().up(0.6), 26, 23)).free().jolt(line + 2, 0.35F, 5).show("him");
            b.take("scramble", cut, ON, FULL, crane(cut, end, q -> pit(q, 7.0, 2.6, 4.4), q -> pit(q, 5.8, 2.1, 2.4), q -> pit(q, 0, 1.5, 3.4), q -> pit(q, 0, 1.5, 2.8), 50, 46)).free().show("band");
        });
        SCENES.put("P2_WAIT", (b, s) -> {
            // he plays host with the band falling over itself behind him; every camera on him stands on the sand
            float mo = beat("wait.momentito", 22), ay = beat("wait.ay", 98);
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            b.take("momentito", 0, ay - 9, MEDIUM, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                float k = Cam.ease(Mth.clamp(u / (ay - 14), 0, 1));
                return new Shot(pit(q, 15.4 - 1.4 * k, 1.8, 1.6), pit(q, 3.2, 0.7, 0).lerp(q.him().up(0.3), 0.6), 40, 0, false);
            }, t, 1.6F, 0.8F)).free().show("him");
            b.take("oh_no", ay - 9, ay + 22, CLOSE, ride(ay - 9, ay + 22, band, view(1.45, -34, -4).fov(62), view(1.24, -24, -3).fov(62))).tag("break:cont.direction").show("him");
            b.take("dead_to_the_world", ay + 22, com.groid.papon.boss.Marks.WAIT_ON, MEDIUM, crane(ay + 22, ay + 56, q -> gordo(q, 2.4, 3.0, 5.0), q -> gordo(q, 2.2, 2.7, 4.3), q -> gordo(q, -0.5, 1.0, 0.8), q -> gordo(q, -0.5, 1.0, 0.8), 60, 58)).free().tag("break:harsh.profile").show("band:GUITARRON");
            // the second wait: dressing, his foot, his smile, a sombrero, all of them
            float w = com.groid.papon.boss.Marks.WAIT_ON;
            b.take("dressing", w, w + 95, WIDE, crane(w, w + 84, q -> pit(q, 8.4, 5.0, 4.0), q -> pit(q, 7.6, 4.8, 1.4), q -> pit(q, 0, 1.4, 1.8), q -> pit(q, 0, 1.4, -0.4), 44, 42)).free().bokeh(0.3F).show("band");
            b.take("everything_is_fine", w + 95, w + 119, CLOSE, move(w + 95, w + 95, w + 122, HIM, view(1.4, 26, -4).fov(74), view(1.15, 16, -3).fov(74))).show("him");
            b.take("finery", w + 119, w + 170, MEDIUM, move(w + 122, w + 122, w + 170, member(BandRole.TRUMPET_1.ordinal()), view(2.74, 24, 2), view(2.05, 14, 3))).free().bokeh(0.4F).show("band:TRUMPET_1");
            b.take("nearly", w + 170, ON, WIDE, crane(w + 170, w + 264, q -> pit(q, 8.8, 4.6, -5.4), q -> pit(q, 7.4, 4.0, -3.0), q -> pit(q, 0, 1.7, -1.6), q -> pit(q, 0, 1.7, 0), 44, 42)).free().show("band");
        });
        SCENES.put("P2_KICK", (b, s) -> {
            // both of them: the sleeper, and over him the face
            float boot = beat("kick.boot", 32);
            b.take("gordo", 0, ON, CLOSE, crane(0, boot, q -> gordo(q, 3.1, 2.5, 0.9), q -> gordo(q, 2.9, 2.3, 0.7), q -> q.him().up(0.6).lerp(gordo(q, 0, 1.2, 0), 0.3), q -> q.him().up(0.6).lerp(gordo(q, 0, 1.2, 0), 0.3), 66, 62)).jolt(boot, 0.45F).free().show("him");
        });
        SCENES.put("P2_COUNT", (b, s) ->
            // one medium close-up, steady: his whole head, his mouth on every number, his fist (the user, 2026-10-05)
            b.take("count", 0, ON, MEDIUM, move(0, 0, 112, SINGER.at(-0.03), view(1.61, -17, 5).fov(34), view(1.34, -9, 7).fov(34))).free().tag("break:harsh.air").show("singer"));
        SCENES.put("P2_SHOWTIME", (b, s) -> {
            b.take("all_of_them", 0, 40, WIDE, crane(0, 40, q -> pit(q, 12.0, 0.9, 4.2), q -> pit(q, 9.0, 1.2, 2.4), q -> pit(q, 0, 2.6, 0.4), q -> pit(q, 0, 2.4, 0), 50, 46)).jolt(1, 0.25F, 6).free().show("band");
            b.take("star", 40, ON, MEDIUM, move(40, 40, 68, SINGER, view(1.56, -34, 16), view(1.3, -20, 12))).grade(GOLD, 0.1F).free().show("singer");
        });
        SCENES.put("P2_APOLOGY", (b, s) -> {
            float line = beat("apology.line", 12), aura = beat("apology.aura", 134), wink = beat("apology.wink", 174), end = beat("apology.end", 346);
            float half = (line + aura) / 2 + 6, close = Math.max(aura + 32, wink - 7), stands = wink + 24, wide = Math.max(stands + 44, end - 92);
            Who show = HIM.facing(Stage::stageYaw);
            b.take("walks_over", 0, line + 34, FULL, over(line, YOU, HIM.at(-0.1), 6.4, -2.6, 0.7, 42)).tag("you").show("him", "you");
            b.take("hospitality", line + 34, half, MEDIUM, move(line + 36, line + 34, half, show, view(1.6, 46, 3), view(1.4, 36, 3))).show("him");
            b.take("sincere", half, aura, CLOSE, move(half, half, aura, show, view(1.16, -2, -13).fov(32), view(0.98, -5, -13).fov(32))).show("him");
            b.take("aura", aura, close, MEDIUM, move(aura, aura, close, show, view(2.8, -16, 14), view(2.0, -8, 16))).grade(GOLD, 0.14F).show("him");
            b.take("wink", close, stands, CLOSE, move(close, close, stands, show, view(1.38, 6, 13), view(1.2, 3, 14))).punch(wink + 1, 5).grade(GOLD, 0.14F).show("him");
            b.take("they_swoon", stands, wide, WIDE, crane(stands, wide, q -> bowl(q, q.b() - 17, 2.2, -8), q -> bowl(q, q.b() - 15, 2.8, 2), q -> bowl(q, q.b() + 10, 11, -7), q -> bowl(q, q.b() + 10, 12, 5), 36, 32)).free();
            b.take("whole_bowl", wide, ON, FULL, crane(wide, end, q -> bowl(q, 14, 7.5, 7), q -> bowl(q, 12.4, 1.8, 3.8), q -> q.him().up(0.9), q -> q.him().up(0.55), 58, 40)).free().show("him");
        });
        SCENES.put("P2_RESUME", (b, s) -> b.take("where_were_we", 0, ON, CLOSE, move(0, 0, beat("resume.total", 39), HIM, view(1.43, 30, 13), view(1.15, 10, 14))).show("him"));
        SCENES.put("P2_HYPE", (b, s) -> {
            // a hand to his ear, one side; what comes back; the other side; then you
            Who left = HIM.facing(q -> q.stageYaw() - 90), right = HIM.facing(q -> q.stageYaw() + 90), house = HIM.facing(Stage::stageYaw);
            b.take("cant_hear_you", 0, 50, MEDIUM, move(6, 0, 50, left, view(2.62, 26, 13), view(1.82, 16, 14))).tag("break:cont.direction").show("him");
            b.take("we_can", 50, 77, WIDE, crane(50, 80, q -> seat(q, -6.5, -4.2, 2.4), q -> seat(q, -4.8, -4.2, 2.2), q -> seat(q, -4, 0.4, 1.6), q -> seat(q, -2.3, 0.4, 1.6), 46, 42)).jolt(52, 0.25F, 6).free();
            b.take("louder", 77, 123, MEDIUM, move(78, 77, 123, right, view(1.94, -24, 14), view(2.74, -15, 17))).jolt(100, 0.2F, 6).show("him");
            b.take("you", 123, ON, CLOSE, move(134, 123, 158, house, view(1.52, -14, 13).fov(66), view(1.17, -4, 14).fov(56))).jolt(149, 0.4F, 6).show("him");
        });
        SCENES.put("P2_SOLO", (b, s) -> {
            Who hands = member(BandRole.GUITAR.ordinal()).at(-0.32);
            b.take("fingers", 0, 22, INSERT, move(0, 0, 22, hands, view(0.62, 34, 8).fov(34), view(0.5, 24, 6).fov(34))).free();
            b.take("face", 22, 42, CLOSE, move(22, 22, 42, SINGER, view(1.3, -22, 12), view(1.14, -14, 10))).whip(50).free().show("singer");
            b.take("to_the_sand", 42, ON, WIDE, (r, t) -> new Shot(r.at(42).member(0) == null ? r.at(42).face() : r.at(42).member(0).local(1.3, 2.3, -1.7), r.at(t).him().up(0.5), 48, 0, false)).free().show("him");
        });
        SCENES.put("P2_CUTAWAY", FightTakes::cutaway);
        SCENES.put("P4_RAGE", FightTakes::rage);
        SCENES.put("DEATH", FightTakes::death);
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
            b.take("held", 0, ON, MEDIUM, move(0, 0, 80, HIM.at(-0.05), view(1.61, 38, -10).at(0.1, 0.1).fov(44), view(1.26, 32, -8).at(0.1, 0.1).fov(40))).tag("you").bokeh(0.35F).show("him", "you"));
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

    /** One unbroken move through the views {@code v} at the ticks {@code at}, never stopping at any of them (a Catmull-Rom through them all), from his strings up to his face. */
    private static Take.Fn round(float[] at, View[] v) {
        return (r, t) -> Cam.settle(u -> {
            Stage s = r.at(u);
            int n = at.length - 1, i = 0;
            while (i < n - 1 && u >= at[i + 1]) i++;
            float k = Mth.clamp((u - at[i]) / (at[i + 1] - at[i]), 0, 1);
            if (i == 0) k = k * k * (2 - k);                                  // it starts from rest and comes to rest
            else if (i == n - 1) k = k * (1 + k - k * k);
            View a = v[Math.max(0, i - 1)], b = v[i], c = v[i + 1], d = v[Math.min(n, i + 2)];
            View w = new View((float) Math.exp(spline(k, Math.log(a.tall()), Math.log(b.tall()), Math.log(c.tall()), Math.log(d.tall()))), (float) spline(k, a.angle(), b.angle(), c.angle(), d.angle()),
                    (float) spline(k, a.tilt(), b.tilt(), c.tilt(), d.tilt()), (float) spline(k, a.x(), b.x(), c.x(), d.x()), (float) spline(k, a.y(), b.y(), c.y(), d.y()),
                    (float) spline(k, a.fov(), b.fov(), c.fov(), d.fov()), 0);
            // the strings first, his mouth by the time he sings, the whole of him by the end
            float up = Cam.ease(Mth.clamp((u - 70) / 110, 0, 1)), all = Cam.ease(Mth.clamp((u - at[n - 1] + 20) / 50, 0, 1));
            Vec3 strings = s.him().local(0, 0.34 * s.him().h(), 0.42 * s.him().h()), mouth = SUNG.p(r, u), body = s.him().up(0.55), p = strings.lerp(mouth, up).lerp(body, all);
            return Lens.frame(s, new Who(q -> p, q -> q.him().yaw(), q -> q.him().h()), w);
        }, t, 2.6F, 0.85F);
    }

    private static double spline(float t, double a, double b, double c, double d) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private static final Who HANDS = new Who(s -> s.face().add(s.him().local(0, -0.3 * s.him().h(), 0.5).subtract(s.him().pos())), s -> s.him().yaw(), s -> 1.0F);

    static {
        SCENES.put("P3_KNOCKBACK", (b, s) -> {
            float knee = beat("knock.knee", 76), hurt = beat("knock.hurt", 84);
            // off the sand by the stands, long and low: he goes the whole width of it, and stays where he lands
            b.take("blown_back", 0, 42, WIDE, still(0, q -> bowl(q, 15.6, 1.1, 1.4), q -> q.him().up(0.45), 66)).jolt(14, 0.7F, 4).free().show("him");
            b.take("the_arm_gives", 42, knee, FULL, move(46, 42, knee, BODY, view(3.6, 40, 6).at(-0.2, 0.05), view(3.0, 30, 7).at(-0.2, 0.05))).show("him");
            b.take("that_hurt", knee, hurt + 51, CLOSE, move(knee + 6, knee, hurt + 51, HIM, view(1.5, 20, -14), view(1.12, 10, -13))).hand(0.025F).show("him");
            b.take("on_his_feet", hurt + 51, ON, MEDIUM, ride(hurt + 53, hurt + 86, HIM, view(1.74, 28, 14), view(2.17, 22, 16))).hand(0.04F).show("him");
        });
        SCENES.put("P3_GLARE", (b, s) -> {
            float noise = beat("glare.noise", 34), focus = beat("glare.focus", 85), scare = beat("glare.scare", 115), face = beat("glare.face", 149), rp = beat("glare.realplay", 244), end = beat("glare.end", 302);
            // through his eyes: the bowl swimming, his head lolling round to the band, and then they are the only sharp thing in the world
            b.take("his_eyes", 0, scare, EXTREME, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Body h = q.him();
                Vec3 eye = h.local(0, h.h() * 0.74, 0.8), band = q.band().isEmpty() ? h.local(0, h.h() * 0.5, 10) : q.bandMiddle().add(0, 1.3, 0);
                double yaw = Math.sin(u * 0.06) * 0.9 + 0.3, pitch = 0.15 + Math.sin(u * 0.11) * 0.12;
                Vec3 loll = eye.add(h.forward().scale(Math.cos(yaw)).add(h.right().scale(Math.sin(yaw))).add(0, pitch, 0).scale(12));
                float k = Cam.ease(Mth.clamp((u - noise) / Math.max(1, focus - noise), 0, 1)), z = Cam.ease(Mth.clamp((u - focus) / 24, 0, 1));
                return new Shot(eye, loll.lerp(band, k), 72 - 50 * z, (1 - k) * Mth.sin(u * 0.08F) * 8, false);
            }, t, 1.6F, 0.6F)).pov().hand(0.03F).tag("dutch").tag("break:act.speaker").blur(t -> t < focus ? 9 + 2 * Mth.sin(t * 0.15F) : 9 * Math.max(0, 1 - (t - focus) / 14))
                    .dim(t -> Math.max(blink(t, 0, 9), Math.max(blink(t, 19, 3.5F), blink(t, noise + 20, 3)))).vignette(0.75F, 0x2A0000);
            // and what they see looking back: the maraca goes
            b.take("he_heard", scare, face, FULL, crane(scare, face, q -> pit(q, 8.0, 1.5, -4.0), q -> pit(q, 6.4, 1.5, -2.6), q -> pit(q, 0, 1.4, 0.6), q -> pit(q, 0, 1.4, 1.2), 46, 42)).jolt(scare, 0.2F).free().show("band");
            Who band = toward(HIM, Stage::bandMiddle);
            b.take("who_am_i", face, rp - 6, CLOSE, move(face, face, rp - 10, band, view(1.56, 22, 13), view(1.1, 10, 15))).grade(BLOOD, 0.12F).vignette(0.45F, 0x2A0000).show("him");
            b.take("really_play", rp - 6, ON, CLOSE, move(rp - 6, rp - 6, end, band, view(1.16, -28, 13), view(0.98, -22, 14))).grade(BLOOD, 0.08F).show("him");
        });
        SCENES.put("P3_STALK", (b, s) -> {
            b.take("no_hurry", 0, 32, MEDIUM, ride(0, 32, HIM, view(2.5, -30, 14), view(2.1, -24, 15))).vignette(0.3F).show("him");
            // from in among them, over the singer: he does not hurry
            b.take("he_comes", 32, ON, FULL, crane(32, 96, q -> pit(q, -1.4, 5.4, -3.8), q -> pit(q, -1.0, 5.0, -4.4), q -> q.him().up(-0.25), q -> q.him().up(0), 60, 66)).free().show("him");
        });
        SCENES.put("P3_SNATCH", (b, s) -> {
            float grab = beat("snatch.grab", 34);
            // from the end of the stage, low: his face coming down on the singer's, the guitar between, the whole bowl watching
            b.take("gimme", 0, grab + 6, MEDIUM, crane(0, grab + 8, q -> pit(q, 5.2, 1.3, 5.4), q -> pit(q, 5.0, 1.1, 4.4), FightTakes::twoOfThem, FightTakes::twoOfThem, 48, 42)).jolt(grab, 0.35F).free().tag("break:cont.direction").show("him", "singer");
            b.take("they_cower", grab + 6, ON, WIDE, crane(grab + 8, grab + 48, q -> pit(q, 7.0, 0.5, 4.6), q -> pit(q, 6.2, 0.5, 3.4), q -> pit(q, 0, 1.8, -0.6), q -> pit(q, 0, 1.8, 0.2), 50, 46)).free().show("band");
        });
        SCENES.put("P3_RETURN", (b, s) -> {
            b.take("lights_out", 0, 40, WIDE, crane(0, 60, q -> bowl(q, q.b() + 8, 17, -7), q -> bowl(q, q.b() + 5, 14, -4), q -> q.him().up(0.5), q -> q.him().up(0.5), 58, 50)).free().show("him");
            // up to the lens and round, his back to all of you
            b.take("into_the_dark", 40, ON, MEDIUM, ride(40, 74, HIM.facing(Stage::stageYaw), view(2.51, 18, 13), view(1.94, 14, 14))).vignette(0.4F).show("him");
        });
        SCENES.put("P3_BLACKOUT", (b, s) -> {
            b.take("breath", 0, 29, CLOSE, move(0, 0, 29, HIM, view(1.43, 9, 13), view(1.3, 4, 14))).vignette(0.6F).show("him");
            b.take("spotlight", 29, ON, FULL, move(30, 30, 72, BODY, view(4.45, 22, 14).at(-0.22, -0.25).fov(66), view(3.53, 18, 13).at(-0.22, -0.2).fov(62))).jolt(30, 0.3F).show("him");
        });
        // (2026-12-23) one shot, start to finish. It opens on the strings, with him a shape in the dark over them; goes slowly round him while the first
        // cracks run up his arm; is in front of him, and close, when he sings; and backs away as the arm goes up, till he is alone in the light again
        SCENES.put("P3_SERENADE", (b, s) -> {
            float sing = beat("serenade.start", 4) + 220, end = beat("serenade.end", 384);
            View[] v = {view(1.5, 88, 2).at(0, 0.05).fov(34), view(1.9, 62, 4).at(-0.1, 0.05).fov(35), view(2.5, 34, 6).at(-0.16, 0.0).fov(37), view(1.5, 12, 3).at(-0.05, 0.08).fov(37),
                    view(1.12, -8, 1).at(0.04, 0.1).fov(37), view(1.02, -26, 2).at(0.1, 0.12).fov(38), view(1.9, -40, 9).at(0.12, 0.05).fov(44), view(3.9, -52, 13).at(0.18, -0.1).fov(50)};
            float[] at = {0, 60, 130, sing - 22, sing + 30, sing + 92, 352, end};
            b.take("para_siempre", 0, ON, MEDIUM, round(at, v)).vignette(t -> 0.55F - 0.3F * Mth.clamp((t - 40) / 160, 0, 1)).grade(GOLD, t -> 0.14F * Mth.clamp((t - 60) / 300, 0, 1)).tag("oner").tag("break:harsh.air").show("him");
        });
        SCENES.put("P3_VERDICT", (b, s) ->
            // to the band, from where they stand
            b.take("my_style", 0, ON, CLOSE, move(0, 0, beat("verdict.end", 97) - 14, HIM.facing(q -> q.stageYaw() + 180), view(1.61, 26, 13), view(1.16, 12, 14))).show("him"));
        SCENES.put("P3_TOSS", (b, s) -> {
            float cat = beat("toss.catch", 42), gl = beat("toss.glance", 58), t2 = beat("toss.talk2", 97), t3 = beat("toss.talk3", 126);
            gl += 8;                                                                  // his face when he has it back, long enough to read
            // over his shoulder: the guitar goes the whole way home in one piece of film
            b.take("there_you_go", 0, cat - 1, WIDE, crane(0, cat, q -> q.him().up(1.5).add(flat(q.him().pos().subtract(q.bandMiddle())).scale(8.5)).add(Lens.right(q.stageForward()).scale(6.5)), q -> q.him().up(1.4).add(flat(q.him().pos().subtract(q.bandMiddle())).scale(7.5)).add(Lens.right(q.stageForward()).scale(5.6)), q -> pit(q, 3.4, 1.6, 0), q -> pit(q, 2.4, 1.5, 0), 46, 40)).free().show("singer");
            b.take("caught", cat - 1, gl + 4, MEDIUM, move(cat, cat - 1, gl + 4, SINGER.at(-0.05), view(1.8, -14, -14), view(1.6, -10, -13))).jolt(cat, 0.15F).lit(0.35F).free().show("singer");
            b.take("whispers", gl + 4, t2 - 2, MEDIUM, two(gl + 4, t2, BandRole.GUITAR, BandRole.VIHUELA, 1.8, -14)).lit(0.35F).free().show("band:GUITAR");
            b.take("whispers_back", t2 - 2, t3 - 2, CLOSE, two(t2, t3, BandRole.VIHUELA, BandRole.GUITAR, 1.12, 22)).lit(0.35F).free().show("band:VIHUELA");
            b.take("all_of_them", t3 - 2, ON, FULL, crane(t3, t3 + 50, q -> pit(q, 7.2, 1.7, 3.6), q -> pit(q, 5.8, 1.6, 1.8), q -> pit(q, 0, 1.4, 0), q -> pit(q, 0, 1.4, 0), 44, 42)).free().lit(0.5F).show("band");
        });
        SCENES.put("P3_ASCEND", (b, s) -> {
            float cut = beat("ascend.cut", 48), groan = beat("ascend.groan1", 56), hand = beat("ascend.hand", 12), burst = beat("ascend.burst", 98), roar = beat("ascend.roar", 104), god = beat("ascend.god", 162), crowd = beat("ascend.crowd", 241);
            // still the last chord: his hand comes down into the picture, and he looks at what is in it
            b.take("the_light_in_it", 0, groan - 4, CLOSE, move(hand + 14, 0, groan - 8, HIM.at(-0.06), view(1.44, -16, -13), view(1.22, -10, -13))).vignette(0.5F).show("him");
            b.take("something_wrong", groan - 4, cut, MEDIUM, move(groan, groan - 4, cut, HIM.at(0.2), view(2.39, -32, -14), view(1.82, -24, -13))).hand(0.03F).vignette(0.55F).show("him");
            b.take("the_band_sees", cut, burst - 18, WIDE, crane(cut, burst - 18, q -> pit(q, 8.2, 0.6, 3.8), q -> pit(q, 7.2, 0.6, 2.8), q -> pit(q, 0, 1.5, 0.4), q -> pit(q, 0, 1.5, 0), 50, 46)).free().lit(0.55F).show("band");
            b.take("splitting", burst - 18, roar - 2, CLOSE, move(burst - 18, burst - 18, burst, HIM, view(1.4, -26, 13).at(0.05, 0.16), view(1.24, -20, 13).at(0.05, 0.16))).flash(burst(burst, 6, 1)).jolt(burst, 1F, 6).grade(BLOOD, 0.15F).show("him");
            // the lens is thrown back off him
            b.take("ascended", roar - 2, god - 2, FULL, move(roar, roar - 2, roar + 40, BODY, view(2.51, -20, 14).at(0.15, 0.05).fov(60), view(5.02, -30, 15).at(0.2, 0.0).fov(62))).jolt(roar + 9, 0.6F, 8).grade(GOLD, 0.1F).show("him");
            b.take("potato_god", god - 2, crowd - 4, MEDIUM, move(god, god - 2, crowd - 4, HIM, view(1.7, -44, 14), view(1.2, -10, 15))).grade(GOLD, 0.1F).show("him");
            // and the whole black bowl gets to its feet behind him
            b.take("on_their_feet", crowd - 4, ON, FULL, crane(crowd - 4, crowd + 70, q -> bowl(q, -8.6, 0.9, 8.4), q -> bowl(q, -7.4, 0.9, 7.2), q -> q.him().up(0.95), q -> q.him().up(1.15), 72, 68)).free().lit(0.45F).jolt(crowd, 0.2F, 6).tag("break:harsh.air").show("him");
        });
        SCENES.put("P3_POWER", (b, s) -> {
            float grin = beat("power.grin", 84);
            b.take("so_much_power", 0, grin, MEDIUM, move(0, 0, grin, HIM, view(2.62, -40, 13), view(1.7, -28, 15))).jolt(2, 0.4F, 5).grade(GOLD, 0.08F).show("him");
            b.take("grin", grin, ON, CLOSE, move(grin, grin, grin + 40, HIM, view(1.23, -10, 13), view(1.05, -4, 14))).show("him");
        });
        SCENES.put("P3_FELT", (b, s) -> {
            float sm = beat("felt.smile", 80);
            b.take("felt", 0, sm, MEDIUM, move(0, 0, sm, HIM, view(1.8, 40, 13), view(1.4, 28, 14))).show("him");
            b.take("smile", sm, ON, CLOSE, move(sm, sm, sm + 26, HIM, view(1.16, -8, 13), view(1.0, -12, 15))).show("him");
        });
        SCENES.put("P3_TO_CAR", (b, s) -> // from beside the van: he comes at it through the air, out of the light
            b.take("to_the_van", 0, ON, FULL, still(0, q -> q.centre().add(com.groid.papon.boss.Marks.van(false)).add(1.4, 1.1, -6.6), q -> q.him().up(0.55), 58)).free().show("him"));
        SCENES.put("P3_CRUSH", (b, s) -> {
            float out = beat("crush.out", 77), lifted = beat("crush.lifted", 87), ball = beat("crush.ball", 126), ref = beat("crush.reform", 136), down = beat("crush.down", 150);
            b.take("an_upgrade", 0, out - 3, MEDIUM, move(0, 0, out - 3, HIM, view(3.0, -32, -13).fov(54), view(2.6, -24, -13).fov(52))).free().show("him");
            b.take("up_it_goes", out - 3, ball - 10, FULL, move(out, out - 3, lifted + 14, BODY, view(3.42, -50, 18).at(0.2, -0.05).fov(54), view(4.22, -44, 20).at(0.2, -0.15).fov(58))).jolt(lifted, 0.4F).jolt(beat("crush.squeeze", 102), 0.3F).show("him");
            Who fist = new Who(q -> q.him().up(1.08).add(q.him().forward().scale(0.6)), q -> q.him().yaw(), q -> 1F);
            b.take("the_ball", ball - 10, ref - 1, INSERT, move(ball, ball - 10, ref - 1, fist, view(3.8, -50, 6).fov(36), view(2.7, -40, 6).fov(36))).hand(0.03F);
            b.take("slammed_down", ref - 1, ON, FULL, move(ref, ref, down + 4, BODY, view(3.6, -52, -10).at(0.2, 0.0).fov(58), view(4.4, -46, -9).at(0.2, 0.0).fov(60))).flash(burst(ref, 6, 1)).jolt(down, 0.9F, 5).free().show("him");
        });
        SCENES.put("P3_SHOWCAR", (b, s) -> showcar(b));
        SCENES.put("P3_GO", (b, s) -> {
            Who band = s.band().isEmpty() ? HIM : toward(HIM, Stage::bandMiddle);
            b.take("go", 0, ON, CLOSE, move(0, 0, 60, band, view(1.56, -18, 13).fov(46), view(1.21, -9, 14).fov(46))).jolt(beat("go.line", 8), 0.4F, 5).show("him");
        });
        SCENES.put("P3_DANCE", (b, s) -> {
            Who you = toward(HIM, Stage::you);
            if (s.band().isEmpty()) {
                b.take("dance", 0, ON, CLOSE, move(0, 0, 100, you, view(1.56, 14, 8), view(0.95, 5, 8))).show("him");
                return;
            }
            float drop = beat("dance.drop", 42), ln = beat("dance.line", 76), end = beat("dance.end", 131);
            b.take("pickup", 0, drop, MEDIUM, move(0, 0, drop, SINGER, view(1.61, 18, 6), view(1.26, 9, 8))).free().show("singer");
            b.take("the_fire_comes_back", drop, ln - 1, WIDE, crane(drop, ln, q -> bowl(q, 5, 1.4, 3), q -> bowl(q, 1, 5.2, 0), q -> bowl(q, -q.b() - 4, 7, -4), q -> bowl(q, -q.b() - 4, 9, 2), 66, 70)).jolt(drop, 0.6F, 6).free();
            b.take("lets_dance", ln - 1, ON, CLOSE, move(ln - 1, ln - 1, end - 4, you, view(1.56, 16, 13), view(1.0, 4, 15))).grade(BLOOD, 0.08F).show("him");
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
        b.take("lamp", 0, glow - 2, INSERT, car(4, glow - 2, v(hw + 1.3, 0.75, hl + 2.6), v(hw + 0.6, 0.84, hl + 1.6), v(0.5, 0.7, hl), v(0.75, 0.78, hl), 38, 32)).free().vignette(0.55F).punch(lamps + 1, 4);
        b.take("skirt", glow - 2, rev - 2, INSERT, car(glow - 2, rev - 2, v(hw + 1.2, 0.3, hl + 1.0), v(hw + 1.05, 0.32, hl - 0.2), v(hw * 0.5, 0.15, -hl), v(hw * 0.5, 0.25, -hl), 54, 50)).free().bokeh(0.5F);
        b.take("pipes", rev - 2, rev + 18, INSERT, car(rev - 2, rev + 18, v(-1.7, 0.36, -hl - 2.2), v(-1.45, 0.36, -hl - 1.9), v(-0.2, 0.42, -hl), v(-0.2, 0.42, -hl), 42, 40)).free().punch(rev + 1, -5).punch(rev + 9, -6).jolt(rev + 1, 0.2F).jolt(rev + 9, 0.25F);
        b.take("hood", rev + 18, rev + 36, INSERT, (r, t) -> {
            float k = Cam.ease(Mth.clamp((t - rev - 18) / 18, 0, 1));
            double a = Math.toRadians(-44 + 58 * k);
            return car(r.at(t), v(Math.sin(a) * 4.5, 1.6, hl * 0.4 + Math.cos(a) * 4.5), v(0, 0.7, hl * 0.45), 46, -2.4F * Mth.sin(k * Mth.PI));
        }).free();
        b.take("flank", rev + 36, bov, INSERT, car(rev + 36, bov, v(-hw - 1.0, 0.4, hl + 0.4), v(-hw - 2.1, 0.6, -hl + 3.0), v(-hw, 0.45, hl - 1.6), v(0, 0.6, -hl + 1.5), 46, 50)).free().hand(0.03F).bokeh(0.5F);
        b.take("wing", bov, line - 3, INSERT, car(bov, line - 3, v(1.3, 2.5, -hl - 2.4), v(0.8, 2.8, -hl - 3.0), v(0, 0.9, -0.5), v(0, 0.9, -0.5), 50, 48)).free().jolt(bov + 1, 0.3F);
        // the two of them: his side of it, then he lets it roar
        b.take("the_new", line - 3, ON, FULL, (r, t) -> Cam.settle(u -> {
            Stage q = r.at(line - 3);
            Body c = q.car() == null ? q.him() : q.car();
            Vec3 mid = q.him().pos().lerp(c.pos(), 0.42), d = flat(c.pos().subtract(q.him().pos()));
            float k = Cam.ease(Mth.clamp((u - line + 3) / 50, 0, 1));
            return new Shot(mid.add(Lens.right(d).scale(-7.4 + 0.9 * k)).add(d.scale(5.4 - 0.8 * k)).add(0, 1.0, 0), mid.add(0, 1.45, 0), 62, 0, false);
        }, t, 1.5F, 0.8F)).free().bokeh(0).jolt(roar, 0.4F, 8).show("him", "car");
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
        return crane(t0, t1, q -> front(q, from, 1.7).add(Lens.right(q.stageForward()).scale(-4.2)), q -> front(q, to, 1.6).add(Lens.right(q.stageForward()).scale(-3.0)), q -> front(q, -1.2, 1.5), q -> front(q, -1.2, 1.5), f0, f1);
    }

    private static Vec3 front(Stage s, double out, double up) {
        Body m = s.member(0);
        Vec3 at = m == null ? s.bandMiddle() : m.pos();
        return new Vec3(at.x, s.bandMiddle().y, at.z).add(s.stageForward().scale(out)).add(0, up, 0);
    }

    static {
        SCENES.put("P4_FALL", (b, s) -> {
            float look = beat("p4.look", 86), line = beat("p4.scar", 112), jefe = beat("p4.jefe", 164);
            // from high over the sand: how far he goes, and how small he is at the end of it
            b.take("thrown", 0, 44, WIDE, still(0, q -> bowl(q, 13, 11, -5), q -> q.him().up(0.3), 68)).jolt(beat("p4.land", 14), 0.8F, 5).free().show("him");
            b.take("breathing", 44, look, MEDIUM, move(46, 44, look, BODY, view(2.22, 40, 4).at(-0.2, 0.12), view(1.82, 30, 5).at(-0.2, 0.12))).hand(0.03F).grade(COLD, 0.12F).show("him");
            Who scar = new Who(Stage::scar, q -> q.him().yaw(), q -> 1F);
            b.take("the_scar", look, line - 4, INSERT, move(look + 6, look, line - 4, scar, view(2.0, 22, -16).fov(34), view(1.25, 14, -10).fov(34))).grade(BLOOD, 0.08F);
            b.take("it_reopened", line - 4, jefe - 10, CLOSE, move(line, line - 4, jefe - 10, HIM, view(1.48, 30, 3), view(1.17, 18, 4))).show("him");
            b.take("jaws", jefe - 10, ON, WIDE, faces(jefe - 10, jefe + 44, 5.6, 4.0, 44, 38)).free().bokeh(0.2F).show("band", "singer");
        });
        SCENES.put("P4_RISEUP", (b, s) -> {
            float cough = beat("p4.cough", 52), line = beat("p4.howgot", 92), end = beat("p4.riseup_end", 183);
            b.take("struggles_up", 0, line - 6, MEDIUM, move(20, 0, line - 6, HIM.at(0.1), view(3.0, 34, -15), view(2.0, 24, -13))).jolt(cough + 1, 0.15F).hand(0.02F).show("him");
            // one long slow close on a face that is enjoying this
            b.take("how_i_got_it", line - 6, ON, CLOSE, move(line - 6, line - 6, end - 6, HIM, view(1.5, -4, 13), view(1.1, 2, 14))).show("him");
        });
        SCENES.put("P4_IGNIS", (b, s) -> {
            float line = beat("p4.ignis", 50), thr = beat("p4.throw", 171), thud = beat("p4.thud", 184), met = beat("p4.met", 210), end = beat("p4.ignis_end", 283);
            b.take("reaches_back", 0, line - 6, FULL, move(0, 0, line - 6, HIM, view(3.6, -40, 6).at(0.1, 0.08), view(3.0, -34, 6).at(0.1, 0.08))).show("him");
            // the two faces of them, his and the one in his fist
            b.take("he_remembers", line - 6, line + 54, MEDIUM, move(line - 6, line - 6, line + 54, HIM, view(2.5, -12, 8).at(0.08, 0.12).fov(50), view(2.1, -18, 8).at(0.08, 0.12).fov(50))).show("him");
            b.take("nothing_notable", line + 54, thr - 5, CLOSE, move(line + 54, line + 54, thr - 2, HIM, view(1.39, -5, 4), view(1.09, -8, 5))).show("him");
            b.take("at_your_feet", thr - 5, met - 2, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(thr - 2), n = r.at(u);
                Vec3 at = n.ignis() != null ? n.ignis() : q.him().local(0, 0.4, 4.5);
                return new Shot(q.him().local(3.6, 0.6, 12.4), at.lerp(n.face(), u < thud + 4 ? 0.3 : 0.45), 58, 0, false);
            }, t, 2.2F, 0.75F)).jolt(thud, 0.4F).bokeh(0.1F).show("him");
            b.take("you_two_have_met", met - 2, met + 41, MEDIUM, over(met, YOU, HIM.at(-0.05), 1.9, -1.0, 0.25, 32)).tag("you").show("him", "you");
            b.take("no", met + 41, ON, CLOSE, move(met + 41, met + 41, end, HIM, view(1.34, 16, 6), view(1.12, 9, 7))).show("him");
        });
        SCENES.put("P4_PROPHECY", (b, s) -> {
            float look = beat("p4.throne_look", 119), thr = beat("p4.throne", 133), carved = beat("p4.carved", 262), war = beat("p4.warrior", 368), end = beat("p4.prophecy_end", 562);
            Who up = toward(HIM, Stage::throne), you = toward(HIM, Stage::you);
            b.take("alone_with_it", 0, 54, WIDE, move(0, 0, 54, BODY, view(7.8, 40, 3).at(-0.3, -0.16).fov(66), view(6.6, 34, 3).at(-0.3, -0.16).fov(64))).free().bokeh(0).show("him");
            b.take("ten_thousand_years", 54, look - 14, MEDIUM, ride(54, look - 14, HIM, view(2.3, 38, 3), view(1.7, 30, 4))).show("him");
            b.take("his_throne", look - 14, thr + 26, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(look - 14);
                Vec3 d = flat(q.throne().subtract(q.him().pos())), side = Lens.right(d);
                double h = q.him().h();
                float k = Cam.ease(Mth.clamp((u - look + 14) / 56, 0, 1));
                return new Shot(q.him().pos().subtract(d.scale(h * (3.6 + 0.3 * k))).add(side.scale(h * 1.9)).add(0, h * (0.35 + 0.7 * k), 0), q.throne().lerp(q.face(), 0.35), 54, 0, false);
            }, t, 1.2F, 0.85F)).free().bokeh(0).show("him", "throne");
            b.take("kept_warm", thr + 26, carved - 4, CLOSE, move(thr + 26, thr + 26, carved - 4, up, view(1.56, 34, 13), view(1.15, 18, 14))).show("him");
            b.take("to_you", carved - 4, carved + 60, MEDIUM, over(carved - 4, YOU, HIM.at(-0.05), 2.8, -1.3, 0.25, 36)).tag("you").show("him", "you");
            b.take("they_listen", carved + 60, war - 4, WIDE, faces(carved + 60, war, 6.0, 4.4, 44, 38)).free().bokeh(0.2F).show("band");
            b.take("the_warrior", war - 4, war + 88, FULL, move(war - 4, war - 4, war + 88, new Who(BODY.point(), you.yaw(), BODY.h()), view(5.24, 36, 4).at(-0.25, -0.18).fov(58), view(4.33, 26, 4).at(-0.24, -0.15).fov(58))).bokeh(0).show("him");
            b.take("carry_the_world", war + 88, ON, CLOSE, move(war + 88, war + 88, end, you, view(1.43, 0, 13).fov(54), view(1.1, -3, 14).fov(46))).show("him");
        });
        SCENES.put("P4_THRONE", (b, s) -> {
            float moct = beat("p4.moctezuma", 18), gates = beat("p4.gates", 249), mis = beat("p4.mistake", 395), moon = beat("p4.moon", 581), lit = beat("p4.moonlit", 701), pro = beat("p4.prophecy", 747),
                    luna = beat("p4.lunaknows", 842), end = beat("p4.throne_end", 921);
            Who you = toward(HIM, Stage::you), story = HIM.facing(q -> yawOf(flat(q.you().subtract(q.him().pos()))) + 42), m = toward(HIM, Stage::moon);
            b.take("a_friend_once", 0, moct + 62, FULL, move(0, 0, moct + 62, new Who(BODY.point(), story.yaw(), BODY.h()), view(5.7, 34, 4).at(-0.25, -0.2).fov(64), view(4.56, 26, 4).at(-0.25, -0.18).fov(58))).free().bokeh(0).show("him");
            b.take("moctezuma", moct + 62, moct + 146, MEDIUM, move(moct + 62, moct + 62, moct + 146, story, view(2.51, 44, 4).at(-0.2, 0.15), view(1.82, 32, 5).at(-0.18, 0.15))).show("him");
            b.take("he_saw_a_god", moct + 146, gates - 6, CLOSE, move(moct + 146, moct + 146, gates - 6, story, view(1.48, -2, 14), view(1.12, -6, 15))).grade(DUSK, 0.06F).show("him");
            b.take("opened_the_gates", gates - 6, gates + 66, FULL, move(gates - 6, gates - 6, gates + 66, new Who(BODY.point(), story.yaw(), BODY.h()), view(5.59, 24, 3).at(-0.28, -0.18).fov(60), view(4.45, 32, 3).at(-0.27, -0.16).fov(58))).free().bokeh(0).show("him");
            b.take("they_took_everything", gates + 66, mis - 8, CLOSE, move(gates + 66, gates + 66, mis - 8, story, view(1.56, 26, 4), view(1.17, 14, 5))).show("him");
            // cold, controlled: nothing moves
            b.take("not_his_mistake", mis - 8, mis + 80, MEDIUM, hold(mis - 8, you, view(1.88, 9, 3).fov(30))).tag("locked").vignette(0.4F).show("him");
            b.take("take_it_from_me", mis + 80, moon - 3, CLOSE, move(mis + 80, mis + 80, moon - 3, you, view(1.16, 5, 13).fov(30), view(0.96, 2, 14).fov(30))).vignette(0.5F).show("him");
            b.take("dark_moon", moon - 3, moon + 46, WIDE, behind(moon - 3, moon + 46, 3.4, 2.9, 0.4, 0.6, 1.2, 60, 54)).free().bokeh(0).show("moon");
            b.take("the_mist", moon + 46, lit - 14, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(moon + 46);
                Vec3 d = moonward(q);
                float k = Cam.ease(Mth.clamp((u - moon - 46) / Math.max(1, lit - moon - 60), 0, 1));
                Vec3 eye = q.centre().subtract(d.scale(q.b() * 0.9)).add(Lens.right(d).scale(q.a() * (0.34 - 0.22 * k))).add(0, 1.0 + 2.2 * k, 0);
                return new Shot(eye, q.him().up(0.6).lerp(q.moon(), 0.03 + 0.03 * k), 56, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him");
            b.take("she_lights", lit - 14, pro - 6, INSERT, (r, t) -> new Shot(r.at(lit - 14).him().pos().subtract(moonward(r.at(lit - 14)).scale(4)).add(0, 4, 0), r.at(lit - 14).moon(), Mth.lerp(Cam.ease((t - lit + 14) / 54), 27, 21), 0, false))
                    .free().bokeh(0).vignette(0.5F).show("moon");
            b.take("fulfilled", pro - 6, luna - 6, MEDIUM, move(pro - 6, pro - 6, luna - 6, m, view(1.9, 46, 13), view(1.4, 36, 15))).grade(NIGHT, 0.08F).show("him");
            b.take("la_luna_knows", luna - 6, luna + 47, CLOSE, move(luna - 6, luna - 6, luna + 47, m, view(1.12, 6, 13), view(0.98, 3, 14))).grade(NIGHT, 0.08F).show("him");
            b.take("under_her", luna + 47, ON, FULL, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(luna + 47);
                Vec3 d = moonward(q);
                float k = Cam.ease(Mth.clamp((u - luna - 47) / Math.max(1, end - luna - 47), 0, 1));
                return new Shot(q.him().pos().subtract(d.scale(14.5 + 2 * k)).add(Lens.right(d).scale(4)).add(0, 0.8 + 4 * k, 0), q.him().up(1.0).lerp(q.moon(), 0.05 + 0.035 * k), 60, 0, false);
            }, t, 1.1F, 0.9F)).free().clear(0.4F).bokeh(0).tag("break:harsh.back").show("him", "moon");
        });
        SCENES.put("P4_BRETHREN", (b, s) -> {
            float line = beat("p4.brethren", 20), grant = beat("p4.grant", 139), turn = beat("p4.turn", 186), end = beat("p4.brethren_end", 246);
            Who you = toward(HIM, Stage::you), m = toward(HIM, Stage::moon);
            b.take("my_brethren", 0, line + 48, MEDIUM, move(0, 0, line + 48, you, view(2.62, -36, 13), view(1.8, -24, 15))).grade(NIGHT, 0.08F).show("him");
            // the ones he is talking to
            b.take("every_face", line + 48, grant - 5, WIDE, crane(line + 48, grant - 5, q -> bowl(q, q.b() - 15, 2.6, 7), q -> bowl(q, q.b() - 17, 2.2, -3), q -> bowl(q, q.b() + 10, 12, 6), q -> bowl(q, q.b() + 10, 11, -6), 38, 34)).free().clear(0.85F).lit(0.4F).bokeh(0.1F).grade(NIGHT, 0.08F);
            b.take("grant_me", grant - 5, turn + 8, FULL, move(grant - 5, grant - 5, turn + 8, new Who(BODY.point(), m.yaw(), BODY.h()), view(2.9, -30, 14).at(0.22, 0.05).fov(70), view(3.6, -22, 16).at(0.22, 0.05).fov(74))).clear(0.35F).grade(JADE, 0.08F).show("him");
            b.take("the_dead_moon", turn + 8, ON, FULL, behind(turn + 8, end, 4.8, 4.3, 0.12, 0.3, 1.5, 60, 54)).free().clear(0.45F).bokeh(0).tag("break:harsh.back").show("him", "moon");
        });
        SCENES.put("P4_SOULS", (b, s) -> {
            float feel = beat("p4.feel", 214), end = beat("p4.souls_end", 366);
            Who you = toward(HIM, Stage::you);
            b.take("they_pour", 0, 60, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(0);
                float k = Cam.ease(Mth.clamp(u / 60, 0, 1));
                Vec3 f = q.stageForward();
                return new Shot(q.centre().add(f.scale(q.b() * (0.92 - 0.2 * k))).add(Lens.right(f).scale(q.a() * 0.3)).add(0, 15 - 6 * k, 0), q.him().up(0.7), 62 - 8 * k, 0, false);
            }, t, 1.1F, 0.9F)).free().clear(0.6F).bokeh(0).show("him");
            b.take("bone_left_behind", 60, 108, WIDE, crane(60, 108, q -> bowl(q, q.b() - 16, 2.2, -8), q -> bowl(q, q.b() - 14, 2.8, 1), q -> bowl(q, q.b() + 10, 11, -7), q -> bowl(q, q.b() + 10, 12, 4), 38, 32)).free().bokeh(0).clear(0.5F).lit(0.35F).grade(JADE, 0.08F);
            // the one who slept through everything is the first on his feet for him
            b.take("gordo_first", 108, 150, MEDIUM, move(108, 108, 150, member(BandRole.GUITARRON.ordinal()), view(2.62, 24, 3), view(1.82, 14, 4))).free().grade(JADE, 0.08F).lit(0.4F);
            b.take("the_band_gives", 150, feel - 8, WIDE, faces(150, feel - 8, 6.4, 4.8, 44, 40)).lit(0.3F).free().bokeh(0.1F).grade(JADE, 0.08F).show("band");
            b.take("i_feel_them", feel - 8, feel + 74, CLOSE, move(feel - 8, feel - 8, feel + 70, you, view(1.61, 22, 13), view(1.15, 8, 15))).jolt(feel, 0.5F, 8).grade(JADE, 0.16F).show("him");
            b.take("all_of_them", feel + 74, ON, FULL, move(feel + 74, feel + 74, end, new Who(BODY.point(), you.yaw(), BODY.h()), view(3.31, 20, 12).at(-0.2, 0).fov(54), view(5.02, 34, 9).at(-0.25, 0).fov(58))).free().clear(0.6F).grade(JADE, 0.12F).show("him");
        });
        SCENES.put("P4_HALFBAKED", (b, s) -> {
            float burst = beat("p4.burst", 112), flash = beat("p4.flash", 196), clear = beat("p4.clear", 222), gua = beat("p4.guardian", 266), end = beat("p4.halfbaked_end", 375);
            Who you = toward(HIM, Stage::you);
            b.take("half_baked", 0, burst - 3, CLOSE, move(0, 0, burst - 3, you, view(1.56, 24, 7), view(1.12, 9, 9))).grade(JADE, 0.12F).show("him");
            b.take("burst", burst - 3, burst + 40, MEDIUM, move(burst - 3, burst, burst + 14, you, view(1.7, 20, 12).fov(56), view(2.85, 28, 14).fov(62))).jolt(burst, 1F, 8).grade(JADE, 0.2F).show("him");
            b.take("it_takes_him", burst + 40, flash + 8, CLOSE, move(burst + 40, burst + 40, flash, you, view(1.48, 12, 9), view(1.05, 5, 9))).hand(0.04F).grade(JADE, 0.24F).flash(rise(flash - 6, 10)).show("him");
            // the light goes, and somebody else is standing there
            b.take("the_guardian", flash + 8, gua - 6, FULL, move(flash + 9, flash + 9, gua - 6, new Who(BODY.point(), q -> 0F, q -> 3.5F), view(4.9, -42, 9).at(0.22, 0.05).fov(54), view(3.53, -24, 12).at(0.22, 0.05).fov(50))).flash(burst(flash + 8, 14, 1)).show("him");
            b.take("his_name", gua - 6, gua + 58, MEDIUM, move(gua - 6, gua - 6, gua + 58, HIM, view(1.61, -20, 13), view(1.2, -7, 15))).grade(JADE, 0.06F).show("him");
            b.take("the_dead_coliseum", gua + 58, ON, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(gua + 58);
                float k = Cam.ease(Mth.clamp((u - gua - 58) / Math.max(1, end - gua - 58), 0, 1));
                Vec3 f = q.him().forward();
                return new Shot(q.him().pos().add(f.scale(16.5 + 2.5 * k)).add(q.him().right().scale(-6 - 2 * k)).add(0, 2.0 + 7 * k, 0), q.him().up(0.7 + 0.5 * k), 66, 0, false);
            }, t, 1.1F, 0.9F)).free().bokeh(0).show("him");
        });
        SCENES.put("P4_BOW", (b, s) -> {
            float loose = PaponBossEntity.BOW_LOOSE, hit = PaponBossEntity.BOW_HIT, smoke = PaponBossEntity.BOW_SMOKE, call = beat("p4.bowline", 112), end = beat("p4.bow_end", 245);
            // he turns up into the lens and draws on what is behind it
            b.take("draws", 0, loose, FULL, move(0, 0, loose, toward(HIM, Stage::moon), view(5.4, 30, 13), view(2.7, 20, 14))).grade(JADE, 0.08F).show("him");
            b.take("looses", loose, call - 4, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(loose), n = r.at(u);
                Vec3 d = moonward(q), eye = q.him().pos().subtract(d.scale(q.him().h() * 3.6)).add(Lens.right(d).scale(q.him().h() * 1.4)).add(0, q.him().h() * 0.45, 0);
                Vec3 tear = n.smoke() != null ? n.smoke() : q.moon();
                float k = Cam.ease(Mth.clamp((u - smoke - 2) / 16, 0, 1));
                Vec3 look = q.moon().subtract(eye).normalize().lerp(tear.subtract(eye).normalize(), k);
                return new Shot(eye, eye.add(look.scale(60)), Mth.lerp(Cam.ease((u - loose) / Math.max(1, hit - loose)), 52, 34) + 16 * k, 0, false);
            }, t, 1.2F, 0.8F)).free().bokeh(0).jolt(loose, 0.3F).jolt(hit, 0.6F, 6).show("moon");
            b.take("calls_them_down", call - 4, call + 66, MEDIUM, move(call - 4, call - 4, call + 66, HIM, view(2.62, 32, 14), view(1.74, 18, 14))).show("him");
            // nothing to see yet but what it does to the sand (MuertosSky.shadows)
            b.take("something_over_us", call + 66, ON, WIDE, crane(call + 66, end, q -> q.centre().add(moonward(q).scale(-15)).add(0, 27, 0), q -> q.centre().add(moonward(q).scale(-11)).add(0, 21, 0),
                    q -> q.him().up(0.4), q -> q.him().up(0.6), 62, 56)).free().bokeh(0).lit(0.35F).show("him");
        });
        SCENES.put("P4_SERPENTS", (b, s) -> {
            b.take("out_of_the_smoke", 0, 60, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u);
                Vec3 a = q.serpentA() == null ? q.moon() : q.serpentA(), c = q.serpentB() == null ? a : q.serpentB(), d = moonward(r.at(0));
                return new Shot(q.centre().subtract(d.scale(q.a() * 0.35)).add(0, 4, 0), a.lerp(c, 0.5 * (1 - Cam.ease(Mth.clamp(u / 24, 0, 1)))), 56, 0, false);
            }, t, 1.2F, 0.8F)).lit(0.3F).free().bokeh(0);
            // from over the far stands: the whole length of it, and the bowl and him under it, how big it is
            b.take("over_your_head", 60, 130, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u), q0 = r.at(60);
                Vec3 a = q.serpentA() == null ? q.centre().add(0, 26, 0) : q.serpentA(), a0 = q0.serpentA() == null ? q0.moon() : q0.serpentA(), d = flat(a0.subtract(q0.centre()));
                return new Shot(q0.centre().subtract(d.scale(q0.a() * 0.95)).add(0, 34, 0), a.lerp(q0.centre(), 0.35), 66, 0, false);
            }, t, 1.6F, 0.75F)).lit(0.3F).free().bokeh(0);
            b.take("kukulcan", 130, 178, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(u), q0 = r.at(130);
                Vec3 at = q.serpentB() == null ? q.moon() : q.serpentB(), at0 = q0.serpentB() == null ? q0.moon() : q0.serpentB();
                return new Shot(q0.centre().add(0, 30, 0).add(at0.subtract(q0.centre()).multiply(1, 0, 1).scale(0.35)), at, 30, 0, false);
            }, t, 1.3F, 0.75F)).free().bokeh(0);
            if (!s.band().isEmpty()) b.take("the_band_is_up", 178, ON, WIDE, faces(178, 250, 6.4, 4.2, 46, 40)).lit(0.4F).free().bokeh(0.2F).show("band");
            else b.take("circling", 178, ON, WIDE, (r, t) -> {
                Stage q = r.at(t);
                return new Shot(q.centre().add(moonward(q).scale(q.a() * 1.7)).add(0, 58, 0), q.centre().add(0, 14, 0), 62, 0, false);
            }).free().bokeh(0);
        });
        SCENES.put("P4_TALKING", (b, s) -> b.take("now_we_are_talking", 0, ON, CLOSE, move(0, 0, beat("p4.talking_end", 54), toward(HIM, q -> q.him().pos().add(q.stageForward())), view(1.65, 16, 7), view(1.21, 7, 8))).punch(beat("p4.talking", 6) + 4, 3).show("him"));
        SCENES.put("P4_TOBAND", (b, s) -> {
            Who band = HIM.facing(q -> q.stageYaw() + 180);
            // not his back through a silent crowd: his face, and what he is walking up to
            b.take("to_the_band", 0, 72, MEDIUM, ride(4, 72, band, view(2.74, -28, 6).fov(56), view(1.94, -20, 6).fov(56))).show("him");
            b.take("they_see_him", 72, ON, FULL, crane(72, 136, q -> pit(q, -2.4, 6.4, 4.6), q -> pit(q, -1.6, 5.8, 4.2), q -> q.him().up(0.45), q -> q.him().up(0.45), 50, 60)).free().show("him");
        });
        SCENES.put("P4_HONOR", (b, s) -> {
            // he cannot say it to their faces: out to the empty house, with all of them behind him; then round to them
            float truck = beat("p4.truck", 14), honor = beat("p4.honor", 190), song = beat("p4.song", 263), fa = beat("p4.farewell_a", 139), fb = beat("p4.farewell_b", 225), fc = beat("p4.farewell_c", 302), gor = beat("p4.gordo", 330), nod = beat("p4.nod", 232), end = beat("p4.honor_end", 311);
            float all = truck + (honor - truck) * 0.7F - 9;
            b.take("nobody_to_cook_for", 0, all, MEDIUM, crane(0, all, q -> pit(q, 21.5, 2.6, 5.2), q -> pit(q, 19.0, 2.3, 3.4), q -> q.him().up(0.3).add(Lens.right(q.stageForward()).scale(-1.2)), q -> q.him().up(0.4).add(Lens.right(q.stageForward()).scale(-0.9)), 54, 44)).lit(0.4F).free().bokeh(0.12F).show("him");
            b.take("all_of_you", all, honor - 4, FULL, crane(all, honor, q -> pit(q, -2.2, 5.6, 4.4), q -> pit(q, -1.8, 5.2, 3.4), q -> q.him().up(0.2), q -> q.him().up(0.3), 58, 54)).lit(0.4F).free().bokeh(0).show("him");
            float ask = honor + (fa - honor) * 0.5F;
            b.take("an_honor", honor - 4, ask, MEDIUM, move(honor, honor - 4, ask, HIM, view(2.2, -28, 2).fov(66), view(1.95, -22, 3).fov(66))).lit(0.4F).free().show("him");
            b.take("one_last_song", ask, fa - 5, CLOSE, move(ask, ask, fa - 5, HIM, view(1.35, -8, -13).fov(60), view(1.15, -4, -13).fov(60))).lit(0.4F).free().show("him");
            b.take("goodbye_violin", fa - 5, fb - 4, MEDIUM, move(fa, fa - 5, fb - 4, member(BandRole.VIOLIN_2.ordinal()), view(1.8, -32, 3), view(1.45, -24, 4))).lit(0.4F).free().show("band:VIOLIN_2");
            b.take("goodbye_singer", fb - 4, fc - 4, MEDIUM, move(fb, fb - 4, fc - 4, SINGER.facing(q -> Lens.yawOf(flat(member(BandRole.VIOLIN_2.ordinal()).point().apply(q).subtract(SINGER.point().apply(q))))), view(1.9, -46, 3), view(1.55, -38, 4))).lit(0.4F).free().show("singer");
            b.take("goodbye_all", fc - 4, gor - 4, WIDE, crane(fc - 4, gor + 4, q -> pit(q, 7.0, 2.8, -4.6), q -> pit(q, 6.0, 2.6, -3.4), q -> pit(q, -2.5, 1.6, 0), q -> pit(q, -2.5, 1.6, 0), 52, 46)).lit(0.4F).free().bokeh(0.1F).show("band", "band:TRUMPET_1");
            // the one who slept through all of it: him, and then Gordo, wide awake
            b.take("stay_awake", gor - 4, nod - 35, CLOSE, move(gor, gor - 4, nod - 35, HIM, view(1.5, 24, 13).fov(66), view(1.3, 17, 13).fov(66))).lit(0.4F).free().show("him");
            b.take("wide_awake", nod - 35, nod - 4, MEDIUM, move(nod - 35, nod - 35, nod - 4, member(BandRole.GUITARRON.ordinal()), view(2.2, -26, 3), view(1.9, -20, 3))).lit(0.4F).free().show("band:GUITARRON");
            b.take("si_jefe", nod - 4, song - 2, MEDIUM, move(nod - 4, nod - 4, song - 2, SINGER, view(1.56, 26, -13).fov(56), view(1.34, 16, -14).fov(56))).lit(0.4F).free().show("singer");
            b.take("the_brass", song - 2, ON, FULL, move(song, song - 2, end, member(BandRole.TRUMPET_2.ordinal()), view(3.08, -20, 5), view(2.8, -15, 5))).lit(0.4F).free().bokeh(0.1F).show("band:TRUMPET_2");
        });
        SCENES.put("P4_MUCHACHAS", (b, s) -> {
            float clap = beat("p4.clap", 61), rise = beat("p4.rise", 71), twirl = beat("p4.twirl", 123), dip = beat("p4.dip", 181), line = beat("p4.twirl_line", 137);
            Who m = HIM.facing(Stage::stageYaw);
            b.take("where_are_they", 0, rise + 4, MEDIUM, move(0, 0, clap, m, view(2.17, -22, 13), view(1.75, -12, 14))).punch(clap, 5).show("him");
            b.take("they_rise", rise + 4, twirl, WIDE, (r, t) -> Cam.settle(u -> {
                Stage q = r.at(Math.max(u, rise + 2));
                Vec3 at = q.dancers().isEmpty() ? q.bandMiddle() : Stage.middle(q.dancers()), in = flat(q.centre().subtract(at));
                float k = Cam.ease(Mth.clamp((u - rise - 4) / Math.max(1, twirl - rise - 4), 0, 1));
                return new Shot(at.add(in.scale(11.5 - 2 * k)).add(Lens.right(in).scale(4.5 - 3 * k)).add(0, 0.7 + 0.9 * k, 0), at.add(0, 1.4, 0), 50, 0, false);
            }, t, 1.2F, 0.85F)).free().bokeh(0.1F).grade(JADE, 0.08F).show("dancers");
            b.take("twirl", twirl, line + 50, FULL, move(twirl, twirl, line + 50, m, view(4.2, 6, 8).at(-0.2, 0.05), view(3.6, -4, 9).at(-0.2, 0.05))).free().bokeh(0.1F).lit(0.45F).show("him");
            b.take("dip", line + 50, ON, MEDIUM, move(line + 50, line + 50, line + 100, HIM, view(2.0, 28, 13).at(-0.2, 0.05).fov(66), view(1.8, 23, 14).at(-0.2, 0.05).fov(66))).free().bokeh(0.1F).lit(0.45F).show("him");
        });
        SCENES.put("P4_GOODTIME", (b, s) -> {
            float dance = beat("p4.dance", 24), line = beat("p4.goodtime", 125), erupt = beat("p4.erupt", 164);
            float cut = dance + 26;
            b.take("he_comes", 0, cut, FULL, (r, t) -> over(t, YOU, BODY.at(0.2), 6.4, 2.6, -0.6, 46).at(r, t)).tag("you").tag("dominant").bokeh(0.1F).show("him", "you");
            b.take("a_dance", cut, line - 4, MEDIUM, move(cut, cut, line - 4, toward(HIM, Stage::you), view(2.0, -44, 13), view(1.6, -28, 15))).show("him");
            b.take("show_me", line - 4, erupt + 3, CLOSE, move(line - 4, line - 4, line + 8, toward(HIM, Stage::you), view(1.25, 6, 13), view(1.08, 8, 15))).jolt(line + 4, 0.4F, 7).grade(JADE, 0.1F).show("him");
            b.take("erupts", erupt + 3, ON, FULL, move(erupt + 3, erupt + 3, erupt + 60, new Who(BODY.point(), toward(HIM, Stage::you).yaw(), BODY.h()), view(3.42, 16, 14).at(-0.15, 0).fov(62), view(5.47, 34, 13).at(-0.2, 0).fov(64))).jolt(erupt + 4, 0.6F, 8).free().bokeh(0).show("him");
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
