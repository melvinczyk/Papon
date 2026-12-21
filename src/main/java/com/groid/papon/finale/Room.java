package com.groid.papon.finale;

import com.groid.papon.finale.OfrendaBlocking.Ease;
import com.groid.papon.finale.OfrendaBlocking.Path;
import com.groid.papon.finale.Rope.Act;
import com.groid.papon.finale.Rope.Prop;
import com.groid.papon.finale.Rope.Who;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act IV's blocking, "the party" (docs/FINALE.md §9): pure functions of scene time, as {@link Rope}. Every boss the four ever killed under
 * one roof, each table one gag, and him floating through all of them as the host nobody invited, round the room in one loop: the door, the
 * arm wrestle, the photo booth, hide and seek, the fireplace, the buffet, the limbo, the conga, the punch bowl and the quiet corner, the
 * bar (the yellow Jarrito, the muchachas, Ignis), the window, the BAND ONLY door. The cast are {@link Rope}'s kind ({@link Who}, drawn by
 * client/LineCast by id, a vanilla stand-in otherwise, the Papons on the mourners' rig): added to {@link Rope#CAST}.
 *
 * <p>The room (FinaleSet.room): the floor at {@link #Y}; the bar along the front wall east of the doors (counter z 570, x 18..34), the
 * stage at the back (z 600 on, 2 high), the fireplace in the west wall (z 577..579), backstage east of the stage behind its wall (x 31,
 * z 590) with the BAND ONLY door at x 34..35.
 */
public final class Room {
    private Room() {}

    public static final double Y = FinaleSet.TOP;
    private static final double HOV = OfrendaBlocking.HOVER;

    private static Vec3 g(double x, double z) { return new Vec3(x, Y + HOV, z); }

    private static Vec3 f(double x, double z) { return new Vec3(x, Y, z); }

    /** In the room: from the doors shutting behind him to the end. */
    private static boolean on(float t) { return t >= SHUT && t < END; }

    // ------------------------------------------------------------------ the room's things

    public static final Vec3 TABLE = f(4.5, 574.0), BOOTH = f(-6.5, 568.2), TWILIGHT = f(-3.5, 584.5), BUFFET_AT = f(-7.5, 591.0),
            MONSTROSITY = f(-1.0, 594.5), LIMBO_AT = f(13.0, 595.0), BOWL = f(25.5, 586.0), LEVIATHAN = f(34.6, 581.0),
            MIC = new Vec3(13.5, Y + 2, 601.6), STAGE_MID = new Vec3(13.5, Y + 3, 603.0), DOOR_BAND = f(34.9, 590.0);
    /** The bar: his stool, the girls', Ignis's (first at the bar's west end, then beside him), Helvar's (the east end, the tab). */
    public static final Vec3 STOOL = g(25.3, 572.3), GIRL1 = new Vec3(27.0, Y + 0.56, 571.7), GIRL2 = new Vec3(28.3, Y + 0.56, 571.7),
            IGNIS_END = f(19.6, 572.0), IGNIS_BY = f(23.4, 572.0), HELVAR_BAR = f(32.6, 572.0);
    /** On the counter in front of him, in front of Ignis. */
    public static final Vec3 HIS_SPOT = new Vec3(25.25, Y + 1, 570.55), IGNIS_SPOT = new Vec3(23.7, Y + 1, 570.55);
    /** Where Sirok comes up: through the dance floor (the wide), in the conga's gap (SIROK2), in the open behind him at the bar (CHOMP). */
    public static final Vec3 SIROK1 = f(13.0, 595.5), SIROK3 = f(14.0, 579.0);

    /** Helvar's arm through the table. */
    public static boolean broken(float t) { return t >= SLAM; }

    /** How low the limbo broom is (its height over the floor). */
    public static double broom(float t) {
        return Mth.lerp(smooth(ramp(t, LOWER - 6, LOWER + 14)), Mth.lerp(smooth(ramp(t, KNEEL - 10, KNEEL + 6)), 1.55, 1.05), 0.16);
    }

    /** The props at a time (added to {@link Rope#props}). */
    public static void props(float t, List<Prop> out) {
        if (!on(t)) return;
        out.add(new Prop("mic", MIC, 180F, 0F, 0F, 1F));
        out.add(new Prop(broken(t) ? "table_broken" : "table", TABLE, 0F, 0F, 0F, 1F));
        out.add(new Prop("table_long", TWILIGHT, 0F, 0F, 0F, 1F));
        out.add(new Prop("reserved", TWILIGHT.add(0, 18.0 / 16, 0), 0F, 0F, 0F, 0.4F));
        out.add(new Prop("booth", BOOTH, 0F, 0F, 0F, 1F));
        out.add(new Prop("bowl", BOWL, 0F, 0F, 0F, 1F));
        out.add(new Prop("buffet", BUFFET_AT, 0F, 0F, 0F, 1F));
        out.add(new Prop("bandonly", DOOR_BAND.add(0, 4.35, -0.08), 180F, 0F, 0F, 0.9F));
        for (Vec3 s : new Vec3[]{GIRL1, GIRL2, new Vec3(STOOL.x, Y, STOOL.z)}) out.add(new Prop("stool", new Vec3(s.x, Y, s.z + 0.1), 0F, 0F, 0F, 1F));
        // the arm wrestle: the Enforcer's tankard on the table, raised to Helvar for the toast; Helvar's ledger
        Act en = who("enforcer").act(t);
        double toast = OfrendaBlocking.Cam01.window(t, REBORN - 8, REBORN + 2, REBORN + 50, REBORN + 62);
        Vec3 down = broken(t) ? f(3.6, 574.6) : TABLE.add(-0.9, 12.0 / 16, 0.5), up = en.at().add(0.55, 3.15, -0.45);
        out.add(new Prop("tankard", down.lerp(up, toast), 0F, 0F, 0F, 1F));
        if (t >= ENTERED1 - 14 && t < PHOTO + 60) out.add(new Prop("ledger", f(5.7, 574.1).add(0, 0.9, 0), 90F, -30F, 0F, 0.8F));
        if (t >= BAR - 30) out.add(new Prop("ledger", new Vec3(HELVAR_BAR.x, Y + 1, 570.55), 180F, 0F, 0F, 0.8F));
        // the photo strip, out of the booth's slot
        if (t >= STRIP) out.add(new Prop("strip", BOOTH.add(1.75, 1.2 - 0.6 * smooth(ramp(t, STRIP, STRIP + 16)), 0.1), 0F, 0F, 0F, 1F));
        // Helvar's cloak round Maledictus
        if (t >= CLOAK) {
            Act m = who("maledictus").act(t);
            double drop = smooth(ramp(t, CLOAK, CLOAK + 10));
            out.add(new Prop("cloak", m.at().add(0, 2.35 + 0.8 * (1 - drop), 0), m.yaw(), 0F, 0F, 1F));
        }
        // the imps' skewers over the Monstrosity's back; the one he takes
        for (int i = 0; i < IMPS.length; i++) {
            Act a = who("imp" + i).act(t);
            Vec3 tip = a.at().add(MONSTROSITY.subtract(a.at()).multiply(0.5, 0, 0.5)).add(0, 1.25 + 0.5 * jump(t), 0);
            out.add(new Prop("skewer", tip, OfrendaBlocking.yawTo(a.at(), MONSTROSITY) + 90F, 0F, 0F, 1F));
        }
        if (t >= SKEWER - 6 && t < LIMBO) {
            OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t);
            double sniff = OfrendaBlocking.Cam01.window(t, SKEWER + 6, SKEWER + 14, SKEWER + 40, SKEWER + 48);
            out.add(new Prop("skewer", p.local(0.6 - 0.25 * sniff, 0.35, 1.25 + 0.25 * sniff), p.yaw() + 90F, 0F, 0F, 1F));
        }
        // the limbo broom across their fists (on the floor after)
        if (t < ERUPT + 20) out.add(new Prop("broom", LIMBO_AT.add(0.2, broom(t), 0), 0F, 0F, 0F, 1F));
        else out.add(new Prop("broom", LIMBO_AT.add(2.4, 0.06, 1.4), 30F, 0F, 0F, 1F));
        // the punch: the cork off the Snow Queen's bottle into the back of Paimon's head; his dust
        if (t >= CORK - 2 && t < CORK + 30) {
            Vec3 from = f(26.8, 584.6).add(0.1, 1.7, 0.3), hit = f(25.5, 587.6).add(0, 2.2, -0.3);
            double u = Mth.clamp((t - (CORK - 2)) / 2.0, 0, 1);
            Vec3 at = u < 1 ? from.lerp(hit, u) : hit.add(0.4 * (t - CORK) / 28, -2.2 * smooth(ramp(t, CORK, CORK + 14)), 0.5 * (t - CORK) / 28);
            out.add(new Prop("cork", at, t * 31F, 0F, 0F, 1F));
        }
        if (t >= CRACK + 10 && t < STONES + 50) out.add(new Prop("dust", f(25.5, 587.6), 0F, 0F, 0F, 1F));
        // the Warden's earmuffs
        Act w = who("warden").act(t);
        out.add(new Prop("earmuffs", w.at().add(0, 2.55, 0), w.yaw(), 0F, 0F, 1F));
        // the bar: the yellow Jarrito slid to him, blown over the far side, smashed; the two drinks, his lit by Ignis's fire, lifted, clinked,
        // pushed along to Ignis
        if (t >= JARRITO - 4 && t < SMASH4) {
            double slide = smooth(ramp(t, JARRITO - 4, JARRITO + 6)), tip = smooth(ramp(t, PUFF + 4, PUFF + 12)), fall = ramp(t, PUFF + 12, SMASH4);
            Vec3 at = HIS_SPOT.add(-1.4 * (1 - slide), 0, 0).add(0, -fall * fall, -0.5 * tip - 0.6 * fall);
            out.add(new Prop("jarrito", at, 0F, (float) (-90 * tip - 40 * fall), 0F, 1F));
        }
        if (t >= SMASH4) out.add(new Prop("shards", f(25.4, 569.5), 0F, 0F, 0F, 1F));
        if (t >= DRINKS - 6) {
            double slide = smooth(ramp(t, DRINKS - 6, DRINKS + 4));
            OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t);
            double lift = smooth(ramp(t, LIFT, LIFT + 12)) * (1 - smooth(ramp(t, HOLDDRINK - 6, HOLDDRINK + 2)));
            double clink = OfrendaBlocking.Cam01.window(t, CLINK - 8, CLINK - 1, CLINK + 6, CLINK + 16);
            Vec3 held = p.local(0.55, 0.3, 1.05), meet = new Vec3(24.4, Y + 2.0, 571.2);
            Vec3 his = HIS_SPOT.add(1.2 * (1 - slide), 0, 0).lerp(held, lift).lerp(meet.add(0.18, 0, 0), clink * lift);
            // "Hold my drink.": pushed along the bar to Ignis
            his = his.lerp(IGNIS_SPOT.add(0.35, 0, 0), smooth(ramp(t, HOLDDRINK + 2, HOLDDRINK + 14)));
            out.add(new Prop(t >= SOULFIRE ? "glass_blue" : "glass", his, 0F, 0F, 0F, 1F));
            Act ig = who("ignis").act(t);
            double up2 = smooth(ramp(t, LIFT + 4, LIFT + 14));
            Vec3 ignis = IGNIS_SPOT.add(1.2 * (1 - slide), 0, 0).lerp(ig.at().add(0.55, 2.1, -0.6), up2).lerp(meet.add(-0.18, 0, 0), clink * up2);
            out.add(new Prop("glass", ignis, 0F, 0F, 0F, 1F));
        }
    }

    // ------------------------------------------------------------------ him

    private static final Path PATH;
    private static final Vec3 LOVE_MARK = g(13.6, 569.8), WRESTLE_MARK = g(8.6, 572.4), PHOTO_MARK = g(-3.0, 571.6), BOMB_MARK = g(-4.3, 569.6),
            SEEK_MARK = g(-2.0, 575.0), FIRE_MARK = g(-1.6, 576.8), BUFFET_MARK = g(-4.8, 589.4), LIMBO_MARK = g(6.4, 592.4),
            CLAP_MARK = g(13.0, 595.5), PUNCH_MARK = g(22.2, 591.0), BACKSTAGE = g(34.9, 591.8);

    /** Moved on to {@code at} by {@code t}, turned the short way round to {@code yaw}. */
    private static Path go(Path p, float t, Vec3 at, float yaw, Ease e) { return p.move(t, at, p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), e); }

    private static Path turn(Path p, float yaw, float ticks) { return p.turnTo(p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), ticks); }

    private static float yaw(Vec3 from, Vec3 to) { return OfrendaBlocking.yawTo(from, to); }

    static {
        // (Rope.INSIDE and Rope.NEHEMOTH, copied: Room never touches Rope while it initializes, or Rope's own init, which calls cast(), finds CAST null)
        Path p = Path.at(SHUT, new Vec3(13.6, Y + HOV, 568.0), 0F).hold(ROOM);
        p = go(p, LOVE - 2, LOVE_MARK, 0F, Ease.INOUT);
        // the trumpeter's pat on the shoulder (to his right), a look after him
        p = turn(p.hold(T_PAT - 4), 45F, 8);
        p = turn(p.hold(T_PAT + 24), 0F, 12);
        // the arm wrestle
        p = go(p.hold(WIDE4 + 50), WRESTLE - 8, WRESTLE_MARK, yaw(WRESTLE_MARK, TABLE), Ease.INOUT);
        // round Azazel to the photo booth; into the corner of the frame at the flash
        p = go(p.hold(PHOTO - 40), PHOTO - 24, g(4.5, 569.8), 90F, Ease.IN);
        p = go(p, PHOTO - 4, PHOTO_MARK, yaw(PHOTO_MARK, f(-6.4, 569.4)), Ease.OUT);
        p = go(p.hold(FLASH - 13), FLASH - 1, BOMB_MARK, 0F, Ease.INOUT);
        // hide and seek: watching the Obliterator count, the kobolds dive, it go by; the fireplace
        p = go(p.hold(STRIP + 24), SEEK - 6, SEEK_MARK, yaw(SEEK_MARK, f(2.0, 567.8)), Ease.INOUT);
        p = turn(p.hold(PASS), yaw(SEEK_MARK, TWILIGHT), 16);
        p = go(p.hold(MARK + 40), FIRE - 6, FIRE_MARK, 90F, Ease.INOUT);
        // round the Twilight table's end to the buffet; the Monstrosity behind him
        p = go(p.hold(SCOOT + 8), SCOOT + 28, g(3.0, 582.0), yaw(FIRE_MARK, g(3.0, 582.0)), Ease.IN);
        p = go(p, SCOOT + 56, g(3.0, 588.4), 0F, Ease.LINEAR);
        p = go(p, BUFFET - 2, BUFFET_MARK, 90F, Ease.OUT);
        p = turn(p.hold(SHIFT - 16), yaw(BUFFET_MARK, MONSTROSITY), 12);
        // the limbo: watching, then up, flat, and under at ankle height; up for his bow
        p = go(p.hold(SKEWER + 44), LIMBO - 10, LIMBO_MARK, yaw(LIMBO_MARK, LIMBO_AT), Ease.INOUT);
        p = go(p.hold(LOWER + 8), LOWER + 30, g(13.0, 591.4), 0F, Ease.INOUT);
        p = go(p, UNDER, new Vec3(13.0, Y + 0.05, 592.2), 0F, Ease.INOUT);
        p = go(p, ERUPT - 4, new Vec3(13.0, Y + 0.05, 596.4), 0F, Ease.LINEAR);
        p = go(p, ERUPT + 6, g(13.0, 596.6), 180F, Ease.OUT);
        // clapping along to the conga
        p = go(p.hold(ERUPT + 30), CONGA + 20, CLAP_MARK, yaw(CLAP_MARK, f(4.2, 590.0)), Ease.INOUT);
        // the punch bowl; the Leviathan's eye, Scylla; tiptoe off past the quiet corner to the bar
        p = go(p.hold(SIROK2 + 30), SIROK2 + 50, new Vec3(15.0, Y + 3.0, 594.5), yaw(CLAP_MARK, PUNCH_MARK), Ease.IN);
        p = go(p, SIROK2 + 74, new Vec3(19.8, Y + 3.0, 591.6), yaw(CLAP_MARK, PUNCH_MARK), Ease.LINEAR);
        p = go(p, PUNCH - 6, PUNCH_MARK, yaw(PUNCH_MARK, f(25.5, 587.6)), Ease.INOUT);
        p = turn(p.hold(EYE + 6), yaw(PUNCH_MARK, f(30.2, 581.0)), 10);
        p = go(p.hold(TIPTOE), TIPTOE + 26, g(28.0, 589.6), 180F, Ease.IN);
        p = go(p, TIPTOE + 76, g(28.0, 576.0), 180F, Ease.LINEAR);
        p = go(p, BAR - 14, g(25.3, 573.6), 90F, Ease.LINEAR);
        p = go(p, BAR - 2, STOOL, 180F, Ease.OUT);
        // the girls (to his right, east), after them, slumped at the bar, to Ignis (left, west)
        p = turn(p.hold(HOLA - 4), -135F, 10);
        p = turn(p.hold(TAKEN + 8), -80F, 16);
        p = turn(p.hold(SLUMP - 4), 180F, 12);
        p = turn(p.hold(CLAP + 4), 135F, 10);
        p = turn(p.hold(DRINKS - 4), 180F, 8);
        p = turn(p.hold(CHANGED - 4), 150F, 10);
        p = turn(p.hold(NOTABLE - 16), 180F, 12);
        p = turn(p.hold(NOTABLE + 20), 145F, 12);
        p = turn(p.hold(CLINK + 30), 180F, 12);
        // the door, the look at each other, and off he goes backstage
        p = turn(p.hold(BANDONLY + 4), yaw(STOOL, DOOR_BAND), 14);
        p = turn(p.hold(BANDONLY + 34), 130F, 10);
        p = go(p.hold(GOES), GOES + 14, g(26.8, 573.8), yaw(STOOL, g(26.8, 573.8)), Ease.IN);
        p = go(p, GOES + 26, g(28.6, 576.0), 0F, Ease.LINEAR);
        p = go(p, GOES + 64, g(28.6, 587.0), 0F, Ease.LINEAR);
        // squared up to the door before he goes through it (diagonal, his corners went into the wall)
        p = go(p, GOES + 76, g(30.6, 588.6), yaw(g(28.6, 587.0), g(30.6, 588.6)), Ease.LINEAR);
        p = go(p, GOES + 90, g(34.9, 588.8), -90F, Ease.LINEAR);
        p = turn(p, 0F, 6);
        p = go(p, GOES + 104, g(34.9, 590.6), 0F, Ease.IN);
        PATH = go(p, GOES + 112, BACKSTAGE, 0F, Ease.OUT);
    }

    public static Vec3 ghostAt(float t) {
        Vec3 at = PATH.at(t);
        // a floater's bob (not while flat under the broom)
        double bob = 1 - OfrendaBlocking.Cam01.window(t, LOWER + 26, LOWER + 30, ERUPT - 2, ERUPT + 4);
        return at.add(0, 0.05 * Math.sin(t * 0.11) * bob, 0);
    }

    public static float ghostYaw(float t) { return PATH.yaw(t); }

    /** Through the BAND ONLY door, gone. */
    public static boolean ghostShown(float t) { return t < GOES + 110; }

    /** Lying flat in the air for the limbo. */
    public static boolean flat(float t) { return t >= LOWER + 26 && t < ERUPT + 2; }

    // ------------------------------------------------------------------ the cast

    private static final List<Who> CAST = new ArrayList<>();
    /** The way the conga goes (built with the cast: {@link #buildConga}). */
    private static final List<Vec3> WAY = new ArrayList<>();

    private static Who who(String name) {
        for (Who w : CAST) if (w.name().equals(name)) return w;
        throw new IllegalArgumentException(name);
    }

    private static void add(String name, String id, String fallback, float scale, double hx, double hz, double h, Function<Float, Act> at) {
        CAST.add(new Who(name, id, fallback, scale, hx, hz, h, 0, at));
    }

    /** A Papon (the mourners' rig): hat (0 none, 1 sombrero, 2 cap) and size (percent). */
    private static void papon(String name, int hat, int size, Function<Float, Act> at) {
        double s = size / 100.0;
        CAST.add(new Who(name, "papon:finale_mourner", "", 1F, 0.62 * s, 0.5 * s, (hat > 0 ? 1.875 : 1.5) * s, hat * 1000 + size, at));
    }

    /** Puts every one of the room's cast into the scene (from Rope's own list: client/LineCast, the simulator and the animatic read it). */
    static void cast(List<Who> into) {
        into.addAll(CAST);
        into.replaceAll(w -> w.name().equals("nehemoth") ? new Who(w.name(), w.id(), w.fallback(), w.scale(), w.hx(), w.hz(), w.h(), w.variant(),
                t -> t < NEH_OUT ? w.act(t) : nehemoth(t)) : w);
    }

    /** Stands (sits) still at {@code at} facing {@code yaw}, the head on the room's focus. */
    private static Act still(Vec3 at, float yaw, float t) { return look(Act.still(at, yaw, on(t)), t, 6.5); }

    /** Along a path, its legs going by how fast. */
    private static Act along(Path p, float t, boolean shown) {
        Vec3 at = p.at(t);
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(at, p.yaw(t), 0F, 0F, shown, walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /**
     * What the room looks at: the mic stand on the stage (the cheer is for it), the table as Helvar's arm goes through it, Paimon when he
     * shouts and bursts, Scylla when she shushes them, him under the broom and at the clink; otherwise him when he is near.
     */
    private static Vec3 focus(Vec3 at, float t, double reach) {
        if (t >= ROOM && t < WIDE4) return MIC.add(0, 1, 0);
        if (t >= SLAM - 2 && t < ENTERED1 + 20 && at.distanceTo(TABLE) < 16) return TABLE.add(0, 1, 0);
        if ((t >= NONE && t < NONE + 50 || t >= CORK && t < CRACK + 40) && at.distanceTo(BOWL) < 12) return f(25.5, 587.6).add(0, 2, 0);
        if (t >= PAID && t < SHUSH + 10) return f(30.2, 581.0).add(0, 2.2, 0);
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1.2, 0);
        if (t >= UNDER && t < ERUPT + 30 || t >= CLINK && t < ENTERED3 + 20) return him;
        return him.distanceTo(at) < reach ? him : null;
    }

    private static Act look(Act a, float t, double reach) {
        Vec3 to = focus(a.at(), t, reach);
        if (to == null) return a;
        float toward = Mth.wrapDegrees(OfrendaBlocking.yawTo(a.at(), to) - a.yaw());
        double flat = Math.hypot(to.x - a.at().x, to.z - a.at().z);
        float pitch = (float) Mth.clamp(-Math.toDegrees(Math.atan2(to.y - a.at().y - 1.4, flat)), -40, 40);
        return a.head(-Mth.clamp(toward, -70F, 70F), pitch);
    }

    private static Act lean(Act a, float pitch, float roll) {
        return new Act(a.at(), a.yaw(), a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), a.walk(), pitch, roll, a.size(), a.k());
    }

    private static Act anim(Act a, String clip, float since) { return a.doing(clip, since); }

    private static Act moved(Act a, Vec3 at) {
        return new Act(at, a.yaw(), a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), a.walk(), a.pitch(), a.roll(), a.size(), a.k());
    }

    private static Act shown(Act a, boolean shown) {
        return new Act(a.at(), a.yaw(), a.headYaw(), a.headPitch(), shown && a.shown(), a.anim(), a.since(), a.walk(), a.pitch(), a.roll(), a.size(), a.k());
    }

    /** The imps' jump when the Monstrosity shifts in its sleep. */
    private static double jump(float t) { return Math.sin(Math.PI * Mth.clamp((t - SHIFT) / 10.0, 0, 1)); }

    private static final Vec3[] IMPS = {f(-3.0, 592.6), f(1.0, 592.8), f(-1.0, 596.8)};
    /** The kobolds: two in the photo, two about; all four under the Twilight table for hide and seek; three at the punch bowl. */
    private static final Vec3[] KOBOLD_HOME = {f(-6.4, 569.2), f(-5.5, 569.4), f(1.6, 578.6), f(2.6, 577.6)},
            KOBOLD_HIDE = {f(-6.0, 584.6), f(-4.2, 584.3), f(-2.4, 584.7), f(-0.6, 584.4)},
            KOBOLD_BOWL = {f(24.2, 589.2), f(25.4, 589.5), f(26.6, 589.2)};
    private static final Path[] KOBOLDS = new Path[4];
    private static final Path HELVAR, AZAZEL, KNIGHT1, KNIGHT2, LICH, QUEEN_P, TRUMPET, NEH, IGNIS_P, OBLIT, MALED, ROADIE_P;
    private static final Path[] HASBEEN = new Path[2];

    /** Walks a list of points at a speed from {@code t}. */
    private static Path walk(Path p, double v, Vec3... to) {
        for (Vec3 q : to) p = p.walk(q, v);
        return p;
    }

    static {
        // the kobolds: each in its own lane (they never walk through each other), the nearest to the bowl first, kobold 3 left under the table
        Vec3[][] dive = {{f(-4.9, 572.0), f(-4.8, 578.0), f(-5.2, 582.2)}, {f(-3.6, 572.0), f(-3.8, 578.0)}, {f(2.0, 582.4)}, {f(3.4, 583.2)}};
        for (int i = 0; i < 4; i++) {
            Path p = Path.at(SHUT, KOBOLD_HOME[i], i < 2 ? 0F : 180F).hold(SEEK + 4 + 3 * i);
            p = walk(walk(p, 0.32, dive[i]), 0.32, i < 2 ? new Vec3[]{KOBOLD_HIDE[i]} : new Vec3[]{KOBOLD_HIDE[i].add(0.8, 0, 0), KOBOLD_HIDE[i]});
            p = turn(p, 0F, 6);
            if (i < 3) {
                double lane = 583.0;
                p = walk(p.hold(PUNCH - 120 + 8 * (2 - i)), 0.24, f(KOBOLD_HIDE[i].x, lane), f(2.6, lane), f(3.0, 589.0), KOBOLD_BOWL[i].add(0, 0, -0.2));
                p = turn(p, 180F, 6);
                // they scatter with the cups, back under the table
                p = walk(p.hold(CRACK + 6 + 9 * i), 0.36, f(KOBOLD_BOWL[i].x, 589.0), f(3.0, 589.0), f(2.6, lane), f(KOBOLD_HIDE[i].x, lane), KOBOLD_HIDE[i]);
            }
            KOBOLDS[i] = p;
        }
        // Helvar: the arm wrestle; past the fireplace; the limbo, too proud; the end of the bar
        Path h = Path.at(SHUT, f(6.6, 574.0), 90F).hold(SEE);
        h = walk(h, 0.16, f(7.8, 575.4), f(7.6, 580.6), f(-4.8, 580.8));
        h = turn(h.hold(COLD - 10), 180F, 10);
        h = walk(h.hold(COLD + 20), 0.1, f(-4.8, 578.4));
        h = turn(h.hold(SHOUT + 10), 90F, 12);
        h = turn(h.hold(CLOAK + 24), 0F, 10);
        h = walk(h, 0.16, f(4.6, 579.6), f(8.0, 588.0), f(17.8, 590.4), f(21.2, 592.6));
        h = turn(h, 90F, 10);
        h = walk(h.hold(ERUPT + 30), 0.2, f(28.8, 590.6), f(28.8, 575.0), f(32.6, 573.0), HELVAR_BAR);
        HELVAR = turn(h, 180F, 10);
        // Azazel: betting on the Enforcer; at the limbo, arms folded; his booth by the punch bowl
        Path a = Path.at(SHUT, f(4.5, 571.6), 0F).hold(PHOTO);
        a = walk(a, 0.18, f(7.6, 570.8), f(9.8, 573.4), f(10.5, 588.0), f(19.0, 593.0));
        a = turn(a, 90F, 10);
        a = walk(a.hold(CONGA + 6), 0.2, f(21.8, 589.4), f(23.0, 586.2));
        AZAZEL = turn(a, -90F, 10);
        // the knights of the ring: to the limbo queue, under it, aside, then the conga takes them
        KNIGHT1 = turn(walk(walk(Path.at(SHUT, f(3.0, 576.2), 180F).hold(BUFFET), 0.2, f(7.0, 586.6), f(12.4, 591.0), f(13.0, 590.4)).hold(LIMBO), 0.16, f(13.0, 598.4), f(7.6, 599.2)), 180F, 8);
        KNIGHT2 = turn(walk(walk(Path.at(SHUT, f(6.0, 576.2), 180F).hold(BUFFET + 6), 0.2, f(10.2, 585.2), f(13.0, 589.0)).hold(LIMBO + 18), 0.16, f(13.0, 590.4), f(13.0, 598.6), f(9.2, 599.4)), 180F, 8);
        // the Lich: the photo, then the limbo (last under)
        LICH = turn(walk(walk(Path.at(SHUT, f(-7.7, 569.3), 0F).hold(STRIP + 20), 0.18, f(-2.2, 578.0), f(4.0, 581.0), f(10.0, 586.0), f(13.0, 587.6)).hold(LIMBO + 36), 0.16,
                f(13.0, 590.4), f(13.0, 598.6), f(18.0, 599.2)), 180F, 8);
        // the Snow Queen: at the Twilight table; sits down by Maledictus; to the punch bowl with her bottle
        Path q = Path.at(SHUT, f(-1.0, 582.2), 0F).hold(QUEEN - 34);
        q = turn(walk(q, 0.2, f(-5.6, 581.2), f(-7.6, 580.6)), 90F, 6);
        QUEEN_P = turn(walk(q.hold(SCOOT + 40), 0.2, f(2.6, 581.0), f(20.0, 581.0), f(26.8, 584.6)), 0F, 10);
        // the trumpeter: inside with him, the pat, jogging off backstage
        Path tr = Path.at(SHUT, f(12.6, 568.2), 0F).hold(ROADIE).move(T_PAT - 6, f(12.4, 569.4), 0F, Ease.INOUT);
        TRUMPET = walk(tr.hold(T_PAT + 8), 0.26, f(11.0, 571.6), f(10.0, 576.0), f(16.0, 579.0), f(27.6, 578.0), f(28.6, 588.6), f(34.9, 589.9), f(34.9, 592.0));
        // Nehemoth steps out of the line and goes with the has-beens
        NEH = walk(Path.at(NEH_OUT, new Vec3(23.4, Y, 562.3), 90F), 0.12, f(24.4, 564.4), f(35.6, 564.4), f(37.4, 563.2), f(46.0, 560.0));
        HASBEEN[0] = walk(Path.at(WINDOW4 - 110, f(36.0, 564.4), 90F), 0.14, f(24.6, 565.0)).turnTo(0F, 8);
        HASBEEN[1] = walk(Path.at(WINDOW4 - 100, f(37.2, 563.8), 90F), 0.14, f(26.4, 565.0)).turnTo(0F, 8);
        HASBEEN[0] = walk(HASBEEN[0].hold(NEH_OUT - 14), 0.12, f(35.6, 564.6), f(37.4, 563.4), f(46.0, 561.0));
        HASBEEN[1] = walk(HASBEEN[1].hold(NEH_OUT - 30), 0.12, f(35.6, 564.6), f(37.4, 563.4), f(47.0, 561.5));
        // Ignis: his back to the room at the bar's west end; along to the stool beside him
        IGNIS_P = Path.at(SHUT, IGNIS_END, 180F).hold(CLAP - 24).move(CLAP - 4, IGNIS_BY, 180F, Ease.INOUT);
        // the Obliterator: counting at the wall, past the table, back to counting
        Path o = Path.at(SHUT, f(2.0, 568.3), 180F).hold(TURN - 14);
        o = walk(turn(o, 0F, 16).hold(PASS), 0.12, f(0.6, 571.0), f(0.6, 577.0), f(1.6, 579.0));
        OBLIT = turn(walk(o.hold(MARK + 50), 0.14, f(0.6, 577.0), f(0.6, 571.0), f(2.0, 568.3)), 180F, 14);
        // Maledictus at the hearth; to the other side of the fire away from her
        MALED = Path.at(SHUT, f(-7.6, 578.5), 90F).hold(SCOOT).move(SCOOT + 30, f(-8.2, 576.3), 90F, Ease.INOUT);
        // the roadie on the stage
        ROADIE_P = Path.at(SHUT, new Vec3(13.5, Y + 2, 603.4), 180F);
        buildConga();

        add("enforcer", "hadean_breathe:hadean_enforcer", "minecraft:vindicator", 1F, 0.7, 0.7, 3.4, t -> {
            Act e = still(f(2.4, 574.0), -90F, t);
            // over the table, the arm wrestle (leaning in), then up with the tankard
            double into = OfrendaBlocking.Cam01.window(t, WRESTLE - 20, WRESTLE, SLAM + 4, SLAM + 16);
            return anim(lean(e, (float) (22 * into), 0F), t >= SLAM - 2 && t < SLAM + 20 ? "slam" : t >= CLINK - 4 && t < CLINK + 40 ? "roar" : "", t >= CLINK - 4 ? CLINK - 4 : SLAM - 2);
        });
        add("helvar", "block_factorys_bosses:underworld_knight", "minecraft:wither_skeleton", 1F, 0.45, 0.45, 2.6, t -> {
            Act a2 = look(along(HELVAR, t, on(t)), t, 6.5);
            double into = OfrendaBlocking.Cam01.window(t, WRESTLE - 20, WRESTLE, SLAM - 2, SLAM);
            double flat = OfrendaBlocking.Cam01.window(t, SLAM, SLAM + 4, PHOTO, PHOTO + 20);
            // writing it down at the bar: head down over the ledger at each "Entered."
            double pen = OfrendaBlocking.Cam01.window(t, ENTERED2 - 10, ENTERED2, ENTERED2 + 40, ENTERED2 + 50) + OfrendaBlocking.Cam01.window(t, ENTERED3 - 10, ENTERED3, ENTERED3 + 40, ENTERED3 + 50);
            a2 = lean(a2, (float) (22 * into + 34 * flat + 18 * pen), 0F);
            if (pen > 0.1) a2 = a2.head(0F, 40F);
            return a2;
        });
        add("ignis", "cataclysm:ignis", "minecraft:blaze", 1F, 0.75, 0.75, 3.3, t -> {
            Act i = along(IGNIS_P, t, on(t));
            // his back to the room; the finger up at the Enforcer's question (FINGER); turned to him from the clap
            Vec3 him = OfrendaBlocking.ghost(t).at();
            float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(i.at(), him) - i.yaw());
            double turned = OfrendaBlocking.Cam01.window(t, CLAP - 2, CLAP + 6, BANDONLY, BANDONLY + 6) + OfrendaBlocking.Cam01.window(t, BANDONLY + 30, BANDONLY + 36, END, END + 1);
            double laugh = OfrendaBlocking.Cam01.window(t, LAUGH, LAUGH + 4, CLINK - 4, CLINK);
            i = i.head((float) (-Mth.clamp(to, -70, 70) * turned), (float) (-25 * laugh));
            if (t >= BANDONLY + 4 && t < BANDONLY + 30) i = i.head(-Mth.clamp(Mth.wrapDegrees(OfrendaBlocking.yawTo(i.at(), DOOR_BAND) - i.yaw()), -80F, 80F), 0F);
            return anim(i, t >= FINGER && t < FINGER + 30 ? "finger" : t >= LAUGH && t < CLINK ? "laugh" : "", t >= LAUGH ? LAUGH : FINGER);
        });
        add("azazel", "netherman:azazel_human", "minecraft:evoker", 1F, 0.4, 0.4, 2.0, t -> look(along(AZAZEL, t, on(t)), t, 6.5));
        add("knight1", "legendary_monsters:haunted_knight", "minecraft:skeleton", 1F, 0.4, 0.4, 2.2, t -> member(t, "knight1", KNIGHT1, 3.6));
        add("knight2", "legendary_monsters:haunted_knight", "minecraft:skeleton", 1F, 0.4, 0.4, 2.2, t -> member(t, "knight2", KNIGHT2, 4.8));
        add("lich", "twilightforest:lich", "minecraft:skeleton", 1F, 0.4, 0.4, 2.4, t -> limboing(look(along(LICH, t, on(t)), t, 6.5), t, LIMBO + 36));
        add("harbinger", "cataclysm:the_harbinger", "minecraft:iron_golem", 0.8F, 1.0, 1.0, 3.0, t -> {
            Act a2 = Act.still(f(-6.6, 574.2), 180F, on(t));
            return anim(a2.head(0F, 10F), t >= SCAN - 4 && t < FLASH + 10 ? "scan" : "", SCAN - 4);
        });
        add("obliterator", "legendary_monsters:the_obliterator", "minecraft:iron_golem", 0.9F, 0.7, 0.7, 3.0, t -> {
            Act a2 = along(OBLIT, t, on(t));
            // face to the wall counting; at "I see all." its head on the table
            if (t >= SEE - 4 && t < PASS + 20) a2 = a2.head(-Mth.clamp(Mth.wrapDegrees(OfrendaBlocking.yawTo(a2.at(), TWILIGHT) - a2.yaw()), -60F, 60F), 20F);
            return a2;
        });
        add("maledictus", "cataclysm:maledictus", "minecraft:stray", 1F, 0.5, 0.5, 2.6, t -> {
            Act m = along(MALED, t, on(t));
            // hunched at the fire; up at Helvar
            double up = OfrendaBlocking.Cam01.window(t, SHOUT - 4, SHOUT + 4, CLOAK + 20, CLOAK + 40);
            m = lean(m, (float) (24 * (1 - up)), 0F);
            if (up > 0.05) m = m.head((float) (-Mth.clamp(Mth.wrapDegrees(OfrendaBlocking.yawTo(m.at(), who("helvar").act(t).at()) - m.yaw()), -80, 80) * up), -10F);
            return m;
        });
        add("queen", "twilightforest:snow_queen", "minecraft:stray", 1F, 0.35, 0.35, 2.2, t -> look(along(QUEEN_P, t, on(t)), t, 6.5));
        add("naga", "twilightforest:naga", "minecraft:silverfish", 0.5F, 0.8, 0.8, 1.6, t -> still(f(-6.4, 582.2), 0F, t));
        add("hydra", "twilightforest:hydra", "minecraft:ravager", 0.35F, 2.0, 2.0, 3.6, t -> still(f(-4.6, 587.2), 180F, t));
        add("urghast", "twilightforest:ur_ghast", "minecraft:ghast", 0.3F, 2.0, 2.0, 4.0, t -> moved(still(f(-1.0, 587.2), 180F, t), new Vec3(-1.0, Y + 0.3 + 0.1 * Math.sin(t * 0.07), 587.2)));
        for (int i = 0; i < 4; i++) {
            int n = i;
            add("tkobold" + i, "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> look(along(KOBOLDS[n], t, on(t)), t, 5));
        }
        add("warlock", "eeeabsmobs:corpse_warlock", "minecraft:evoker", 1F, 0.45, 0.45, 2.2, t -> anim(still(f(-9.2, 591.0), -90F, t), t >= RAISE - 4 && t < RAISE + 20 ? "cast" : "read", RAISE - 4));
        add("chicken", "minecraft:chicken", "minecraft:chicken", 1F, 0.2, 0.2, 0.7, Room::chicken);
        add("monstrosity", "cataclysm:netherite_monstrosity", "minecraft:ravager", 0.6F, 1.6, 1.6, 3.6, t -> {
            Act m = Act.still(MONSTROSITY, 90F, on(t));
            return lean(m, 0F, (float) (8 * Math.sin(Math.PI * Mth.clamp((t - SHIFT + 4) / 14.0, 0, 1))));
        });
        for (int i = 0; i < IMPS.length; i++) {
            Vec3 at = IMPS[i];
            add("imp" + i, "realmrpg_demons:imp", "minecraft:vex", 1F, 0.3, 0.3, 1.0, t -> moved(look(Act.still(at, OfrendaBlocking.yawTo(at, MONSTROSITY), on(t)), t, 5), at.add(0, 0.9 * jump(t), 0)));
        }
        add("limboW", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, t -> look(Act.still(f(9.6, 595.0), -90F, on(t)), t, 8));
        add("limboE", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, t -> look(Act.still(f(16.4, 595.0), 90F, on(t)), t, 8));
        add("orion", "legendary_monsters:posessed_paladin", "minecraft:vindicator", 1F, 0.45, 0.45, 2.4, t -> member(t, "orion", Path.at(SHUT, f(19.6, 598.4), 180F), 0));
        add("sirok", "block_factorys_bosses:sandworm", "minecraft:silverfish", 0.7F, 0.9, 0.9, 3.0, Room::sirok);
        add("paimon", "groidcinematics:paimon", "minecraft:wither_skeleton", 1F, 0.5, 0.5, 2.4, t -> {
            // guarding the bowl; burst into dust by the cork (gone); back together behind Azazel, a kobold stuck in him
            if (t < CRACK + 16) return anim(still(f(25.5, 587.6), 0F, t), t >= CRACK ? "crack" : "", CRACK);
            Act p = still(f(24.2, 584.6), -90F, t);
            return shown(lean(p, 0F, 0F), t >= STONES + 30);
        });
        add("scylla", "cataclysm:scylla", "minecraft:drowned", 1F, 0.45, 0.45, 2.6, t -> {
            Act s = Act.still(f(30.2, 581.0), -90F, on(t));
            // turned to the whole room to shush it
            double round = OfrendaBlocking.Cam01.window(t, PAID - 10, PAID, SHUSH + 10, SHUSH + 24);
            return s.head((float) (-80 * round), (float) (-8 * round));
        });
        add("leviathan", "cataclysm:the_leviathan", "minecraft:guardian", 0.6F, 1.6, 4.5, 2.0, t -> anim(Act.still(LEVIATHAN, 90F, on(t)), t >= EYE && t < SHUSH + 20 ? "eye" : "sleep", EYE));
        add("warden", "minecraft:warden", "minecraft:warden", 1F, 0.45, 0.45, 2.9, t -> look(Act.still(f(32.6, 583.4), 90F, on(t)), t, 6));
        add("yeti", "block_factorys_bosses:yeti", "minecraft:polar_bear", 0.8F, 0.9, 0.9, 2.8, t -> anim(Act.still(f(36.4, 568.8), 120F, on(t)), t >= ICE - 6 && t < ICE + 30 ? "scoop" : "", ICE - 6));
        add("kraken", "block_factorys_bosses:kraken_tentacle", "minecraft:squid", 0.8F, 0.4, 0.4, 3.0, t -> {
            // up out of the sink with a bottle, down again
            double up = OfrendaBlocking.Cam01.window(t, ICE + 4, ICE + 16, ICE + 46, ICE + 60);
            return shown(moved(Act.still(f(20.6, 568.6), 0F, on(t)), new Vec3(20.6, Y - 2.4 * (1 - up), 568.6)), up > 0.02);
        });
        add("demonlord", "realmrpg_demons:ancient_demon_lord", "minecraft:ravager", 0.8F, 0.7, 0.7, 3.6, t -> lean(Act.still(f(36.4, 574.0), -90F, on(t)), 34F, (float) (6 * Math.sin(t * 0.3))));
        // the fear ladder, at the foot of the stage: two skeletons shaking at the Mutant Skeleton, shaking at the Mutant Wither Skeleton
        add("skeleton1", "minecraft:skeleton", "minecraft:skeleton", 1F, 0.3, 0.3, 2.0, t -> shake(Act.still(f(-7.0, 601.4), 180F, on(t)), t, 1F));
        add("skeleton2", "minecraft:skeleton", "minecraft:skeleton", 1F, 0.3, 0.3, 2.0, t -> shake(Act.still(f(-7.0, 602.8), 180F, on(t)), t, 1.2F));
        add("mutantskel", "mutantmonsters:mutant_skeleton", "minecraft:skeleton", 0.9F, 0.6, 0.6, 3.0, t -> shake(Act.still(f(-7.0, 604.8), 180F, on(t)), t, 0.7F));
        add("witherskel", "mutantmore:mutant_wither_skeleton", "minecraft:wither_skeleton", 0.9F, 0.7, 0.7, 3.4, t -> Act.still(f(-7.0, 607.2), 180F, on(t)));
        // the has-beens at the window (outside), Nehemoth's walk
        add("cavedweller", "minecraft:stray", "minecraft:stray", 1.35F, 0.3, 0.3, 2.0, t -> outside(0, t));
        add("fogman", "minecraft:zombie", "minecraft:zombie", 1F, 0.3, 0.3, 2.0, t -> outside(1, t));
        // the Papons: the roadie, the bartender, the girls
        papon("roadie", 2, 60, t -> anim(Act.still(ROADIE_P.at(t), 180F, on(t)), t >= ROADIE - 4 && t < ROADIE + 40 ? "m_bow" : "m_idle", ROADIE - 4));
        papon("bartender", 0, 66, t -> {
            Act b = Act.still(new Vec3(25.2, Y + 0.5, 568.5), 0F, on(t));
            // the jump back when the Jarrito smashes at its feet
            double hop = Math.sin(Math.PI * Mth.clamp((t - SMASH4) / 8.0, 0, 1));
            b = moved(b, b.at().add(0, 0.4 * hop, -0.2 * hop));
            return anim(b, t >= SMASH4 && t < SMASH4 + 26 ? "m_jump" : "m_tend", t >= SMASH4 ? SMASH4 : SHUT);
        });
        papon("girl1", 0, 62, t -> girl(0, t));
        papon("girl2", 0, 58, t -> girl(1, t));
    }

    // ------------------------------------------------------------------ the conga (Orion's, through the room)

    /** The way the conga goes: a lap first (for those behind the head), laps of the dance floor, out round the room past the bar (it takes
     *  the girls at TAKEN), back, more laps. */
    private static double[] cum;
    private static double speed, startS;
    private static final double EX = 6.5, EZ = 2.9;

    private static Vec3 ellipse(double th) { return f(13.0 + EX * Math.cos(th), 595.5 + EZ * Math.sin(th)); }

    private static void lap(double from, int n) {
        for (int i = 0; i < n * 48; i++) WAY.add(ellipse(from - i * Math.PI * 2 / 48));
    }

    private static void buildConga() {
        double depart = -Math.acos(4.0 / EX);
        // the laps before the excursion: as many as keep it near 0.11 a tick
        lap(depart, 1);
        int before = WAY.size();
        List<Vec3> out = List.of(f(17.0, 591.0), f(17.0, 576.0), f(17.6, 573.8), f(27.0, 573.8));
        double perim = 0;
        for (int i = 0; i < 48; i++) perim += ellipse(depart - i * Math.PI / 24).distanceTo(ellipse(depart - (i + 1) * Math.PI / 24));
        double toGirls = ellipse(depart).distanceTo(out.get(0));
        for (int i = 1; i < out.size(); i++) toGirls += out.get(i - 1).distanceTo(out.get(i));
        int laps = Math.max(1, (int) Math.round((0.11 * (TAKEN - CONGA) - toGirls) / perim));
        lap(depart, laps);
        WAY.add(ellipse(depart));
        WAY.addAll(out);
        int girls = WAY.size() - 1;
        WAY.addAll(List.of(f(28.6, 574.4), f(28.6, 589.6), f(21.4, 590.6), f(19.5, 594.0)));
        lap(0, 12);
        cum = new double[WAY.size()];
        for (int i = 1; i < WAY.size(); i++) cum[i] = cum[i - 1] + WAY.get(i - 1).distanceTo(WAY.get(i));
        startS = cum[before];
        speed = (cum[girls] - startS) / (TAKEN - CONGA);
    }

    private static Vec3 way(double s) {
        s = Mth.clamp(s, 0, cum[cum.length - 1]);
        int lo = 0, hi = cum.length - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (cum[mid] <= s) lo = mid;
            else hi = mid;
        }
        double seg = cum[hi] - cum[lo];
        return WAY.get(lo).lerp(WAY.get(hi), seg < 1e-6 ? 0 : (s - cum[lo]) / seg);
    }

    /** Where the head of the line is along the way at a time. */
    private static double head(float t) { return startS + speed * (t - CONGA); }

    /** One of the conga, {@code lag} blocks behind Orion: at home (on its own path) till it joins, then on the way. */
    private static Act member(float t, String name, Path home, double lag) {
        double s = head(t) - lag;
        float join = name.startsWith("girl") ? TAKEN - 10 : CONGA - 30;
        Act at = look(along(home, t, on(t)), t, 6.5);
        if (t < join) return name.equals("orion") ? anim(at, "dance", SHUT) : at;
        Vec3 p = way(s), q = way(s + 0.3);
        float yaw = OfrendaBlocking.yawTo(way(s - 0.3), q);
        double in = smooth(ramp(t, join, join + 30));
        Vec3 pos = at.at().lerp(p, in);
        Act a = new Act(pos, Mth.rotLerp((float) in, at.yaw(), yaw), 0F, 0F, on(t), "walk", join, (float) speed, 0F, (float) (6 * Math.sin(t * 0.33 + lag)), 1F, 0F);
        return name.startsWith("girl") ? anim(a, "m_conga", join) : look(a, t, 4);
    }

    // ------------------------------------------------------------------ the rest of them

    /** Under the broom (bent back) on its turn. */
    private static Act limboing(Act a, float t, float under) {
        double bend = OfrendaBlocking.Cam01.window(t, under - 4, under + 4, under + 40, under + 50);
        return lean(a, (float) (-38 * bend), 0F);
    }

    private static Act shake(Act a, float t, float k) { return lean(a, 0F, (float) (3 * k * Math.sin(t * 2.1 * k))); }

    /** The girls: on their stools; turned to him; a look at each other, the pat; off with Orion into the conga. */
    private static Act girl(int i, float t) {
        Vec3 seat = i == 0 ? GIRL1 : GIRL2;
        if (t >= TAKEN - 10) return member(t, "girl" + (i + 1), Path.at(SHUT, seat, 180F), 1.2 + 1.2 * i);
        Act a = Act.still(seat, 180F, on(t));
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(seat, him) - 180F);
        double turned = OfrendaBlocking.Cam01.window(t, HOLA + 20, HOLA + 30, TAKEN - 14, TAKEN - 8);
        double each = OfrendaBlocking.Cam01.window(t, PAT_HAND - 30, PAT_HAND - 24, PAT_HAND - 12, PAT_HAND - 6);
        a = a.head((float) (-Mth.clamp(to, -70, 70) * turned + (i == 0 ? -50 : 50) * each), 0F);
        return anim(a, i == 0 && t >= PAT_HAND - 6 && t < PAT_HAND + 30 ? "m_pity" : "m_perch", i == 0 && t >= PAT_HAND - 6 ? PAT_HAND - 6 : SHUT);
    }

    /** The roast chicken: raised off the buffet, sits up, runs, round and round the middle of the room, into Sirok's mouth. */
    private static Act chicken(float t) {
        Vec3 dish = new Vec3(-7.5, Y + 0.9, 591.0);
        if (t < RUN) return Act.still(dish, 90F, on(t) && t >= RAISE - 2);
        Vec3 c = f(6.0, 586.5);
        double r = 3.4, w = 0.16 / r;
        float t1 = RUN + 60, t2 = CHOMP - 40;
        Vec3 at;
        float yaw;
        if (t < t1) {
            Vec3 in = c.add(r * Math.cos(0), 0, r * Math.sin(0));
            double u = (t - RUN) / 60.0;
            at = dish.lerp(f(-5.8, 590.4), smooth(Math.min(1, u * 3))).lerp(in, smooth(Math.max(0, u * 1.5 - 0.5)));
            yaw = OfrendaBlocking.yawTo(dish, in);
        } else if (t < t2) {
            double th = (t - t1) * w;
            at = c.add(r * Math.cos(th), 0, r * Math.sin(th));
            yaw = (float) (Math.toDegrees(th) + 180F);
        } else {
            double th = (t2 - t1) * w;
            Vec3 from = c.add(r * Math.cos(th), 0, r * Math.sin(th));
            at = from.lerp(SIROK3, smooth((t - t2) / 40.0));
            yaw = OfrendaBlocking.yawTo(from, SIROK3);
        }
        return new Act(at, yaw, 0F, 0F, on(t) && t < CHOMP + 2, "walk", RUN, 0.25F, 0F, 0F, 1F, 0F);
    }

    /** Where Sirok comes up in the conga's gap. */
    public static Vec3 sirok2() { return way(head(SIROK2) - 2.4); }

    /** Sirok: up through the floor for a look round, sinking again; three times. */
    private static Act sirok(float t) {
        Vec3 spot;
        float from, to;
        if (t < SIROK2 - 20) { spot = SIROK1; from = WIDE4 + 30; to = WIDE4 + 110; }
        else if (t < CHOMP - 30) { spot = way(head(SIROK2) - 2.4); from = SIROK2 - 6; to = SIROK2 + 50; }
        else { spot = SIROK3; from = CHOMP - 16; to = CHOMP + 30; }
        double up = OfrendaBlocking.Cam01.window(t, from, from + 10, to - 12, to);
        Act a = Act.still(spot.add(0, -3.2 * (1 - up), 0), (float) (Math.sin(t * 0.05) * 60), on(t) && up > 0.02);
        return anim(a, t >= CHOMP - 2 && t < CHOMP + 14 ? "bite" : "", CHOMP - 2);
    }

    /** The has-beens: up to the window from the east, the scream, the beckon; off down the street with Nehemoth. */
    private static Act outside(int i, float t) {
        Path p = HASBEEN[i];
        Act a = along(p, t, t >= WINDOW4 - 60 + 10 * i && t < END);
        if (i == 0 && t >= SCREAM4 && t < SCREAM4 + 30) a = lean(a.doing("scream", SCREAM4), 14F, 0F);
        if (t >= BECKON && t < NEH_OUT + 10) a = a.head((float) (i == 0 ? 60 : 50), 0F).doing("beckon", BECKON);
        return a;
    }

    private static Act nehemoth(float t) { return along(NEH, t, t < END); }

    /** The trumpeter, inside (Rope's from SHUT on): beside him, a pat on the shoulder, and away backstage at a jog. */
    static Act trumpeter(float t) {
        Act a = along(TRUMPET, t, t < T_PAT + 8 + TRUMPET_RUN);
        String act = t >= T_PAT - 6 && t < T_PAT + 8 ? "wave" : a.walk() > 0.02 ? "in" : "";
        return anim(a, act, t >= T_PAT + 8 ? T_PAT + 8 : T_PAT - 6);
    }

    /** How long his jog backstage takes. */
    private static final float TRUMPET_RUN = 120;

    // ------------------------------------------------------------------ his eyes

    private static Vec3 at(String name, float t, double up) {
        Who w = Rope.who(name);
        Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * up, 0);
    }

    /** Where he looks (OfrendaFace): where the story is at each table; the camera when he plays to it. */
    static Vec3 eyes(float t, Vec3 camera) {
        if (t >= ROADIE && t < T_PAT - 6) return MIC.add(0, 1.2, 0);
        if (t >= T_PAT - 6 && t < T_PAT + 24) return at("trumpeter", t, 0.85);
        if (t >= KING && t < FINGER + 24) return at("ignis", t, 0.85);
        if (t >= WRESTLE - 8 && t < REBORN + 40) return t < SLAM + 30 ? TABLE.add(0, 1.0, 0) : at("helvar", t, 0.8);
        if (t >= PHOTO - 4 && t < FLASH - 7) return at("tkobold1", t, 0.8);
        if (t >= FLASH - 7 && t < STRIP) return at("harbinger", t, 0.85);
        if (t >= STRIP && t < STRIP + 24) return BOOTH.add(1.75, 0.8, 0.1);
        if (t >= SEEK - 6 && t < TURN) return at("obliterator", t, 0.85);
        if (t >= TURN && t < MARK + 40) return t < PASS ? TWILIGHT.add(0, 0.6, 0) : at("obliterator", t, 0.85);
        if (t >= SHOUT && t < CLOAK + 24) return at("helvar", t, 0.85);
        if (t >= FIRE - 6 && t < SCOOT + 8) return at(t >= QUEEN ? "queen" : "maledictus", t, 0.8);
        if (t >= BUFFET - 2 && t < SHIFT - 16) return t < RUN ? at("warlock", t, 0.8) : at("chicken", t, 0.5);
        if (t >= SHIFT - 16 && t < SKEWER) return at("monstrosity", t, 0.6);
        if (t >= SKEWER && t < SKEWER + 44) return OfrendaBlocking.ghost(t).local(0.5, 0.35, 1.4);
        if (t >= LIMBO - 10 && t < ERUPT) return t < KNEEL ? at("lich", t, 0.7) : t < KNEEL + 44 ? at("azazel", t, 0.85) : LIMBO_AT.add(0, broom(t), 0);
        if (t >= CONGA && t < PUNCH - 6) return at("orion", t, 0.85);
        if (t >= PUNCH - 6 && t < EYE) return t < STONES ? at(t < CRACK + 16 ? "paimon" : "tkobold1", t, 0.85) : at("azazel", t, 0.85);
        if (t >= EYE && t < TIPTOE) return t < PAID ? LEVIATHAN.add(-2.4, 1.0, 0) : at("scylla", t, 0.85);
        if (t >= BAR - 2 && t < JARRITO - 4) return at("bartender", t, 0.8);
        if (t >= JARRITO - 4 && t < SMASH4) return HIS_SPOT.add(0, 0.3, 0);
        if (t >= HOLA - 4 && t < TAKEN + 30) return at(t < TAKEN ? "girl1" : "orion", t, 0.8);
        if (t >= TAKEN + 30 && t < CLAP) return HIS_SPOT.add(0, -0.2, 0);
        if (t >= DRINKS - 4 && t < LIFT) return HIS_SPOT.add(0, 0.2, 0);
        if (t >= NOTABLE - 24 && t < NOTABLE) return OfrendaBlocking.ghost(t).local(0.55, 0.3, 1.05);
        if (t >= BANDONLY && t < BANDONLY + 30) return DOOR_BAND.add(0, 1.6, 0);
        if (t >= CLAP && t < GOES) return at("ignis", t, 0.85);
        if (t >= GOES) return DOOR_BAND.add(0, 1.6, 0);
        return camera;
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
}
