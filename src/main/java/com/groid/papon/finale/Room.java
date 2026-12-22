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
 * Act IV's blocking (docs/FINALE_ACT4.md): the hall he walks into and everyone in it, by scene time. Every boss off work at a gag of their own ({@link #S}: where, how turned,
 * doing what, from when; moved only across cuts, or walked), the crowd packed round them ({@link #crowd}: in each shot only those who are not in its way), him ({@link #PATH}), the
 * bar and its drinks, the room's furniture. Nobody bounces to the beat (the user, 2026-12-21). Pure functions of scene time, read by the game, the simulator and the animatic alike.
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

    /** Helvar's table; the support group's; Azazel's booth; Sirok's long one; the buffet; the punch; the Leviathan over three booths; the mics; the band's door. */
    public static final Vec3 TABLE = f(4.5, 574.0), GROUP_AT = f(3.5, 580.5), BOOTH = f(-6.5, 568.0), TWILIGHT = f(-3.5, 584.5), BUFFET_AT = f(-7.5, 591.0), BOWL = f(25.5, 586.0), LEVIATHAN = f(34.0, 581.6),
            MIC = new Vec3(13.5, Y + 2, 601.9), BACKUP_MIC = new Vec3(22.8, Y + 2, 602.2), DOOR_BAND = f(34.9, 590.0), CHEST_AT = f(35.7, 574.2);
    /** The bar: his stool, the girls', Ignis's beside him, the end of it (Helvar's tab, and his lamp). */
    public static final Vec3 STOOL = g(25.3, 572.3), GIRL1 = new Vec3(27.0, Y + 0.56, 571.7), GIRL2 = new Vec3(28.3, Y + 0.56, 571.7), IGNIS_BY = f(22.2, 572.4), HELVAR_BAR = f(32.6, 572.0);
    /** On the counter in front of him, in front of Ignis. */
    public static final Vec3 HIS_SPOT = new Vec3(25.25, Y + 1, 570.55), IGNIS_SPOT = new Vec3(23.0, Y + 1, 570.55);
    /** The table's top: table_long at this scale. */
    static final float TABLE_K = 0.65F;
    static final double TABLE_UP = 0.75;

    /** Papon's drink: slid along the bar to him, in his left hand (Ignis's side) from the lift until it is drunk, back on the bar, and at "Hold my
     *  drink." pushed along to Ignis. */
    static Vec3 glass(float t) {
        double lift = smooth(ramp(t, LIFT - 4, LIFT + 6)) * (1 - smooth(ramp(t, HOLDDRINK - 14, HOLDDRINK - 4)));
        Vec3 at = HIS_SPOT.add(1.2 * (1 - smooth(ramp(t, DRINKS - 6, DRINKS + 4))), 0, 0);
        if (lift > 0) at = at.lerp(hand(t), lift);
        return at.lerp(IGNIS_SPOT.add(0.45, 0, 0), smooth(ramp(t, HOLDDRINK + 2, HOLDDRINK + 10)));
    }

    /** Ignis's: on the bar until he picks it up; in his right fist (Show.ignisHand) from then on. */
    static Vec3 ignisGlass(float t) {
        Vec3 at = IGNIS_SPOT.add(1.2 * (1 - smooth(ramp(t, DRINKS - 6, DRINKS + 4))), 0, 0);
        double up = smooth(ramp(t, LIFT - 5, LIFT + 1)) * (1 - smooth(ramp(t, HOLDDRINK + 34, HOLDDRINK + 42)));
        return up > 0 ? at.lerp(Show.ignisHand(t).add(0, -0.2, 0), up) : at;
    }

    /** The end of his left fist (HeldAt, blended from clip to clip as GeckoLib does), where he holds his glass. */
    private static Vec3 hand(float t) {
        OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t), next = OfrendaBlocking.ghost(t + BLEND);
        double[] a = HeldAt.at(p.clip(), t - p.clipFrom()), b = next.clip().equals(p.clip()) ? null : HeldAt.at(next.clip(), 0);
        if (a == null) a = b != null ? b : HeldAt.at("g_clink", 60);
        Vec3 at = p.local(a[0], a[1], a[2]);
        return b == null ? at : at.lerp(p.local(b[0], b[1], b[2]), ramp(t, next.clipFrom() - BLEND, next.clipFrom()));
    }

    private static void prop(List<Prop> out, String mesh, Vec3 at, double yaw, double pitch, double roll, double k) { out.add(new Prop(mesh, at, (float) yaw, (float) pitch, (float) roll, (float) k)); }

    /** The props at a time (added to {@link Rope#props}): the room's furniture, and what each gag needs. */
    public static void props(float t, List<Prop> out) {
        if (!on(t)) return;
        prop(out, "mic", MIC, 180, 0, 0, 1);
        Band.props(t, out);
        Show.props(t, out);
        Ghosts.props(t, out);
        prop(out, "table_long", TWILIGHT, 0, 0, 0, 1);
        prop(out, "booth", BOOTH, 0, 0, 0, 1.4);
        prop(out, "bowl", BOWL, 0, 0, 0, 1);
        prop(out, "buffet", BUFFET_AT, 0, 0, 0, 1);
        prop(out, "bandonly", DOOR_BAND.add(0, 4.35, -0.08), 180, 0, 0, 0.9);
        for (Vec3 s : new Vec3[]{GIRL1, GIRL2, new Vec3(STOOL.x, Y, STOOL.z)}) prop(out, "stool", new Vec3(s.x, Y, s.z + 0.1), 0, 0, 0, 1);
        // the height chart by the door
        prop(out, "heightchart", f(5.9, 567.3), 0, 0, 0, 0.8);
        // the support group: the table, one small candle, a chair for the Enforcer once he has pulled it up; the Wither's drink, slid to the Nehemoth
        prop(out, "table_long", GROUP_AT, 0, 0, 0, TABLE_K);
        prop(out, "groupcandle", GROUP_AT.add(0.1, TABLE_UP, 0.1), 0, 0, 0, 1);
        double slid = smooth(ramp(t, TALLY + 46, TALLY + 62));
        prop(out, "tankard", GROUP_AT.add(-0.6 - 1.9 * slid, TABLE_UP, -0.15 + 0.3 * slid), 30, 0, 0, 1.2);
        double chair = smooth(ramp(t, YEAH2 - 2, YEAH2 + 24));
        prop(out, "chair", f(10.2, 577.0).lerp(CHAIR, chair), 0, 0, 0, 1.15);
        if (t >= TALLY - 12 && t < BETTER) { Act n = who("tallied").act(t); prop(out, "tally", back(n, 0.62, 1.5), n.yaw() + 180, 0, 0, 1.9); }
        if (t >= BETTER - 8 && t < CHESTS) { Act b = who("better").act(t); prop(out, "better", back(b, -0.62, 1.35), b.yaw(), 0, 0, 0.62); }
        // Helvar's table, his ledger, and what the Enforcer does to it
        if (t < SLAM) prop(out, "table_long", TABLE, 0, 0, 0, TABLE_K);
        else prop(out, "table_broken", TABLE.add(0, 0.1, 0), 90, 0, 0, 2.6);
        if (t < WRESTLE4 - 2) prop(out, "ledger", TABLE.add(0.15, TABLE_UP, -0.2), 0, 0, 0, 0.9);
        if (t >= PAID4 - 4) prop(out, "ledger", new Vec3(HELVAR_BAR.x, Y + 1, 570.55), 180, 0, 0, 0.9);
        // the slime's drink, on the bar
        double sip = OfrendaBlocking.Cam01.window(t, SLIME_SIP + 2, SLIME_SIP + 8, SLIME_SIP + 16, SLIME_SIP + 22);
        if (t >= SLIME_IN - 4 && t < CHESTS) prop(out, "glass", new Vec3(19.2, Y + 1 + 0.35 * sip, 570.9 + 0.5 * sip), 0, -40 * sip, 0, 1);
        // Zero's chests: the open one the Demon Lord is in; at the end the right one, and it is full of them
        if (t < GREET1) prop(out, "chestopen", CHEST_AT, 90, 0, 0, 1);
        if (t >= FULL - 4 && t < SQUEEZE) prop(out, t < FULL + 8 ? "chest" : "chestfull", CHEST_AT, 90, 0, 0, 1);
        // the straw, to the glass
        if (t >= EYE4 - 2 && t < CHORUS1) {
            prop(out, "tankard", new Vec3(25.0, Y + 2.28 + 0.02 * Math.sin(t * 0.3), 569.6), 90, 0, 0, 1);
            prop(out, "straw", new Vec3(25.0, Y + 2.4, 569.6), 180, -38, 0, 1.25);
        }
        // the buffet: the platter somebody is lying on, the salad; the Gorger's fork, and what he takes
        double took = smooth(ramp(t, BUFFET4 + 58, BUFFET4 + 72));
        prop(out, "salad", BUFFET_AT.add(0.05, 17.0 / 16, 1.7).lerp(f(-5.9, 592.6).add(0, 1.35, 0), took), 0, 0, 0, 1);
        prop(out, "roast", BUFFET_AT.add(0, 17.0 / 16, -2.1), 20, 0, 0, 0.9);
        if (t >= BUFFET4 - 2 && t < CHICKEN4) {
            double poke = OfrendaBlocking.Cam01.window(t, BUFFET4 + 14, BUFFET4 + 26, BUFFET4 + 44, BUFFET4 + 54);
            Vec3 at = who("gorger").act(t).at().add(-0.8 - 0.35 * poke, 1.15 + 0.35 * poke, -0.75);
            prop(out, "fork", at, 90, 30 + 34 * poke, 0, 1.3);
        }
        // Sirok's chicken, and the plate pushed away
        double push = smooth(ramp(t, CHICKEN4 + 84, CHICKEN4 + 98));
        prop(out, "roast", TWILIGHT.add(0.1, 18.5 / 16, 0.25 - 0.85 * push), 0, 0, 0, 1.15);
        // the cork
        double fly = ramp(t, CORK - 5, CORK);
        if (t >= PAIMON4 - 2 && t < CORK) prop(out, "cork", QUEEN_AT.add(-0.55, 1.5, -0.1).lerp(PAIMON_AT.add(0.3, 2.0, 0), fly).add(0, 0.5 * fly * (1 - fly), 0), 0, 0, 90 + 500 * fly, 1.6);
        // the two chairs by the wall
        for (double x : new double[]{-2.9, -1.9}) prop(out, "chair", f(x, 568.0), 0, 0, 0, 1);
        // the Warden's coat over an arm
        if (t >= LEAVES + 22 && t < SONG) { Act w = who("warden").act(t); prop(out, "coat", local(w, -0.95, 1.55, 0.75), w.yaw(), 0, 0, 1.2); }
        // Tremorzilla's tail and the power line
        if (t >= TAIL4 - 4 && t < DARK4 + 30) { double over = ramp(t, DARK4 - 3, DARK4 + 9); prop(out, "pole", POLE, 90, 0, 78 * over * over, 1.5); }
        // the bar: the two drinks, his lit by Ignis's fire, lifted, clinked, pushed along to Ignis
        if (t >= DRINKS - 6 && t < TAIL4) {
            prop(out, t >= SOULFIRE ? "glass_blue" : "glass", glass(t), 0, 0, 0, 1);
            prop(out, t >= LIFT ? "glass_blue" : "glass", ignisGlass(t), 0, 0, 0, 1);
        }
        // everybody's height at the Harbinger's camera
    }

    private static final Vec3 CHAIR = f(6.0, 578.5), QUEEN_AT = f(28.7, 587.0), PAIMON_AT = f(25.5, 587.9), POLE = f(33.0, 527.0);

    /** A point on somebody: {@code r} to their right, {@code up}, {@code ahead}. */
    private static Vec3 local(Act a, double r, double up, double ahead) {
        double y = Math.toRadians(a.yaw()), fx = -Math.sin(y), fz = Math.cos(y);
        return a.at().add(fx * ahead - fz * r, up, fz * ahead + fx * r);
    }

    private static Vec3 back(Act a, double behind, double up) { return local(a, 0, up, -behind); }

    // ------------------------------------------------------------------ him

    private static final Path PATH;
    private static final Vec3 LOVE_MARK = g(13.6, 569.8), TAG_MARK = g(8.7, 571.6), FAN_MARK4 = g(9.6, 571.6), FAN_AT = f(9.6, 574.4);
    /** At the mic; aside for the introductions; behind the four at the backup mic; at the stage's edge over the ghosts; on the dance floor; in the corner of the picture. */
    private static final Vec3 AT_MIC = stage(13.5, 603.1), ASIDE = stage(26.0, 601.6), BACKUP_MARK = stage(22.8, 603.3), EDGE = stage(16.6, 600.9), FLOOR = g(11.4, 585.2), CORNER = stage(21.6, 601.8);
    /** His way through the room on the floor (the crowd keeps off it). */
    private static final Vec3[] HIS_WAY = {g(13.6, 566.5), LOVE_MARK, g(15.4, 570.2), FAN_MARK4, TAG_MARK};

    private static Vec3 stage(double x, double z) { return new Vec3(x, Y + 2 + HOV, z); }

    /** Moved on to {@code at} by {@code t}, turned the short way round to {@code yaw}. */
    private static Path go(Path p, float t, Vec3 at, float yaw, Ease e) { return p.move(t, at, p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), e); }

    private static Path turn(Path p, float yaw, float ticks) { return p.turnTo(p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), ticks); }

    private static float yaw(Vec3 from, Vec3 to) { return OfrendaBlocking.yawTo(from, to); }

    /** Somewhere else from {@code t} on: only ever across a cut. */
    private static Path put(Path p, float t, Vec3 at, float yaw) { return p.hold(t - 0.5F).move(t - 0.01F, at, yaw, Ease.LINEAR); }

    static {
        Path p = Path.at(SHUT, new Vec3(13.6, Y + HOV, 568.0), 0F).hold(ROOM);
        p = go(p, LOVE - 2, LOVE_MARK, 0F, Ease.INOUT);
        // one very long name tag
        p = put(p, TAG - 4, TAG_MARK, -52F);
        // along the room greeting everybody; the little one
        p = put(p, GREET1 - 10, g(15.4, 570.2), 20F);
        p = go(p, GREET1 + 34, g(11.6, 570.9), 8F, Ease.INOUT);
        p = go(p.hold(GREET3 - 22), GREET3 - 4, FAN_MARK4, 0F, Ease.INOUT);
        p = turn(p.hold(MICCALL + 8), -2F, 8);
        // up over everyone's heads, a turn in the air, down at the mic, and round to face them all
        p = go(p.hold(WIDE4), WIDE4 + 20, g(9.8, 573.0).add(0, 4.2, 0), 0F, Ease.IN);
        p = go(p, WIDE4 + 52, g(13.2, 594.0).add(0, 6.4, 0), 90F, Ease.LINEAR);
        p = go(p, WIDE4 + 76, AT_MIC, 145F, Ease.OUT);
        p = turn(p, 180F, 7);
        p = turn(p.hold(CARD4 + 2), 150F, 10);
        p = turn(p.hold(GROIDS - 10), 180F, 8);
        // out of the light: theirs now
        p = go(p.hold(DIM + 2), DIM + 26, ASIDE, 150F, Ease.INOUT);
        // his stool: the girls (to his right, east), after them, slumped at the bar, to Ignis (left, west)
        p = put(p, HOLA - 22, STOOL, 180F);
        p = turn(p.hold(HOLA - 6), -135F, 10);
        p = turn(p.hold(TAKEN + 8), -80F, 14);
        p = turn(p.hold(SLUMP - 4), 180F, 10);
        p = turn(p.hold(CLAP + 4), 135F, 10);
        p = turn(p.hold(DRINKS - 4), 180F, 8);
        p = turn(p.hold(CHANGED - 4), 150F, 10);
        p = turn(p.hold(NOTABLE - 16), 180F, 12);
        p = turn(p.hold(NOTABLE + 20), 145F, 12);
        p = turn(p.hold(HOLDDRINK - 4), 130F, 8);
        p = go(p.hold(GOES), GOES + 16, g(26.4, 574.4).add(0, 1.6, 0), yaw(STOOL, g(26.4, 574.4)), Ease.IN);
        // behind the four; a look at the Knight's pose, and his own
        p = put(p, Ofrenda.beat(103.4), BACKUP_MARK, 180F);
        p = turn(p.hold(AURA + 6), 208F, 10);
        p = turn(p.hold(POSE4 - 4), 168F, 8);
        // leaning down over the edge of the stage at the ones from the start
        p = put(p, ATSTART - 4, EDGE, 160F);
        // on the floor at the end: a tap on the shoulder, and he dances
        p = put(p, TAP - 4, FLOOR, 180F);
        p = turn(p.hold(TAP + 6), -90F, 8);
        // the picture
        PATH = put(p, SQUEEZE - 2, CORNER, 176F);
    }

    public static Vec3 ghostAt(float t) { return PATH.at(t).add(0, 0.05 * Math.sin(t * 0.11), 0); }

    public static float ghostYaw(float t) { return PATH.yaw(t); }

    /** Not in the song but at the bar, behind his second microphone, with the ones from the start, and on the floor for the end of it. */
    public static boolean ghostShown(float t) { return t < SONG || t >= HOLA - 22 && t < GOES + 16 || t >= Ofrenda.beat(103.4) && t < SCREAM4 || t >= ATSTART - 4; }

    // ------------------------------------------------------------------ the cast

    private static final List<Who> CAST = new ArrayList<>();

    private static Who who(String name) {
        for (Who w : CAST) if (w.name().equals(name)) return w;
        throw new IllegalArgumentException(name);
    }

    /** The scale that makes a mob stand this tall as the game draws it (the bosses come to the party at about three blocks). */
    private static float fit(String id, double height) {
        double[] b = MobSizes.DRAWN.get(id);
        return b == null ? 1F : (float) (height / b[2]);
    }

    /** One of the cast, its body as the game draws it (MobSizes, from the captures) when it was captured: the hitbox otherwise. */
    private static void add(String name, String id, String fallback, float scale, double hx, double hz, double h, Function<Float, Act> at) {
        double[] b = Bosses.rig(name) && !name.equals("ignis") ? new double[]{hx / scale, hz / scale, h / scale} : MobSizes.of(id, hx, hz, h);        // posed by us: not in its fighting crouch
        CAST.add(new Who(name, id, fallback, scale, b[0], b[1], b[2], 0, at));
    }

    /** A Papon (the mourners' rig): hat (0 none, 1 sombrero, 2 cap, 3 the lady Papons' skirt and marigolds) and size (percent). */
    private static void papon(String name, int hat, int size, Function<Float, Act> at) {
        double s = size / 100.0;
        CAST.add(new Who(name, "papon:finale_mourner", "", 1F, 0.62 * s, 0.5 * s, (hat == 1 || hat == 2 ? 1.875 : 1.5) * s, hat * 1000 + size, at));
    }

    /** Puts every one of the room's cast into the scene (from Rope's own list: client/LineCast, the simulator and the animatic read it). */
    static void cast(List<Who> into) { into.addAll(CAST); }

    /** One of Act IV's cast, sized as the game draws it (MobSizes): the simulator puts its body where the model is. */
    public static boolean drawn(Who w) { return !Bosses.rig(w.name()) && CAST.contains(w); }

    /** Somebody from a time on: where, turned how, doing what ({@link com.groid.papon.finale.client MobActs}' names; "" its own idle), since when; gone ({@code at} null); its head on the room's focus. */
    private record S(float from, Vec3 at, float yaw, String anim, float since, boolean look) {
        S(float from, Vec3 at, double yaw, String anim) { this(from, at, (float) yaw, anim, from, false); }
        S(float from, Vec3 at, double yaw) { this(from, at, (float) yaw, "", from, true); }
        /** Not in the room. */
        S(float from) { this(from, null, 0F, "", from, false); }
        /** The same place, doing something else. */
        S(float from, S as, String anim) { this(from, as.at, as.yaw, anim, from, false); }
        S moved(float when) { return new S(when, at, yaw, anim, when, look); }
    }

    /** Moved, come or gone from one to the next: across the nearest cut then. */
    private static boolean jump(S a, S b) { return (a.at == null) != (b.at == null) || a.at != null && a.at.distanceTo(b.at) > 0.5; }

    private static Act by(float t, S... s) {
        S now = s[0], was = null;
        float from = now.from;
        for (int i = 1; i < s.length; i++) {
            float f = jump(s[i - 1], s[i]) ? cut(s[i].from) : s[i].from;
            if (f <= t) { was = now; now = s[i]; from = f; }
        }
        if (now.at == null) return Act.still(f(13.5, 590), 0F, false);
        // the same place turned another way: over eight ticks
        double k = was == null || was.at == null || jump(was, now) ? 1 : smooth(ramp(t, from, from + 8));
        Act a = k >= 1 ? Act.still(now.at, now.yaw, on(t)) : Act.still(was.at.lerp(now.at, k), Mth.rotLerp((float) k, was.yaw, now.yaw), on(t));
        a = a.doing(now.anim, now.since);
        return now.look ? look(a, t, 6.5) : a;
    }

    private static final java.util.Map<Float, Float> CUTS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The cut nearest to a time (within fourteen ticks of it, else the time itself): whoever changes place does it there, never in the picture. */
    static float cut(float t) { return t <= SHUT || t >= END ? t : CUTS.computeIfAbsent(t, q -> com.groid.papon.finale.client.OfrendaCamera.nearest(q, 14)); }

    /** A walk from {@code from}, at an even pace, arriving at {@code to}: over the schedule for as long as it lasts. */
    private static Act walks(float t, float from, float to, Vec3 a, Vec3 b, Act rest) {
        if (t < from || t >= to) return rest;
        float u = (t - from) / (to - from), yaw = OfrendaBlocking.yawTo(a, b);
        double v = a.distanceTo(b) / (to - from);
        return new Act(a.lerp(b, u), yaw, 0F, 0F, rest.shown() || on(t), "walk", from, (float) v, 0F, 0F, 1F, 0F);
    }

    /** Along a path, its legs going by how fast. */
    private static Act along(Path p, float t, boolean shown) {
        Vec3 at = p.at(t);
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(at, p.yaw(t), 0F, 0F, shown, walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** What the room looks at: the mic stand on the stage, him when he is near; the stage from the introductions on. */
    private static Vec3 focus(Vec3 at, float t, double reach) {
        if (t >= ROOM && t < WISPS || t >= WIDE4 + 60) return MIC.add(0, 1.4, 0);
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1.2, 0);
        if (t >= WIDE4) return him;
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

    private static Act moved(Act a, Vec3 at, float yaw) { return new Act(at, yaw, a.headYaw(), a.headPitch(), a.shown(), a.anim(), a.since(), a.walk(), a.pitch(), a.roll(), a.size(), a.k()); }

    /** On the stage, for the picture. */
    private static Vec3 up(double x, double z) { return new Vec3(x, Y + 2, z); }

    /**
     * The party-goers (2026-12-21, the user: "packed, mixed ... 90% non vanilla"): mobs from the pack's own mods, every one captured from
     * its own renderer for the animatic (client/dev/MobCapture). Their id, the vanilla stand-in, half width and height (the game's box).
     */
    private record Kind(String id, String fallback, double hw, double h) {}

    public static final List<String> CROWD = new ArrayList<>();
    private static final Kind[] KINDS = {
            new Kind("cataclysm:ignited_revenant", "minecraft:blaze", 0.8, 2.8), new Kind("cataclysm:ignited_berserker", "minecraft:zombie", 0.5, 2.4),
            new Kind("cataclysm:deepling", "minecraft:drowned", 0.3, 2.3), new Kind("cataclysm:deepling_brute", "minecraft:drowned", 0.35, 2.6),
            new Kind("cataclysm:deepling_angler", "minecraft:drowned", 0.33, 2.45), new Kind("legendary_monsters:haunted_guard", "minecraft:skeleton", 0.5, 2.5),
            new Kind("legendary_monsters:flameborn_warrior", "minecraft:zombie", 0.5, 3.0), new Kind("legendary_monsters:resurrected_knight", "minecraft:skeleton", 0.62, 3.0),
            new Kind("block_factorys_bosses:crossbow_pirate", "minecraft:pillager", 0.3, 2.3), new Kind("block_factorys_bosses:pirate_rook", "minecraft:vindicator", 0.3, 2.3),
            new Kind("block_factorys_bosses:pirate_captain", "minecraft:vindicator", 0.3, 2.3), new Kind("block_factorys_bosses:soul_skeleton", "minecraft:skeleton", 0.3, 2.0),
            new Kind("block_factorys_bosses:frozen_skeleton", "minecraft:stray", 0.3, 2.0), new Kind("block_factorys_bosses:soul_knight_wither_skeleton", "minecraft:wither_skeleton", 0.3, 2.5),
            new Kind("twilightforest:redcap", "minecraft:piglin", 0.45, 1.4), new Kind("twilightforest:minotaur", "minecraft:zombie", 0.3, 2.1),
            new Kind("twilightforest:lower_goblin_knight", "minecraft:piglin", 0.35, 1.1), new Kind("twilightforest:skeleton_druid", "minecraft:skeleton", 0.3, 2.0),
            new Kind("mutantmonsters:mutant_snow_golem", "minecraft:snow_golem", 0.58, 2.3), new Kind("fromtheshadows:cleric", "minecraft:evoker", 0.3, 1.95),
            new Kind("opposing_force:terror", "minecraft:spider", 0.65, 1.1), new Kind("opposing_force:rambler", "minecraft:ravager", 1.0, 2.25),
            new Kind("realmrpg_demons:imp_guard", "minecraft:piglin", 0.45, 1.4), new Kind("realmrpg_demons:demon", "minecraft:piglin_brute", 0.45, 1.9),
            new Kind("realmrpg_demons:chort", "minecraft:piglin", 0.4, 1.4), new Kind("eeeabsmobs:immortal_skeleton", "minecraft:skeleton", 0.3, 2.2),
            new Kind("eeeabsmobs:immortal_knight", "minecraft:skeleton", 0.3, 2.2), new Kind("eeeabsmobs:immortal_warrior", "minecraft:skeleton", 0.3, 2.2),
            new Kind("eeeabsmobs:corpse", "minecraft:zombie", 0.3, 1.95), new Kind("hadean_breathe:flamed_husk", "minecraft:husk", 0.3, 1.8),
            new Kind("hadean_breathe:flame_guardian", "minecraft:blaze", 0.7, 2.7), new Kind("netherman:believer", "minecraft:villager", 0.3, 1.95),
            new Kind("netherman:welcomer", "minecraft:villager", 0.31, 2.25), new Kind("netherman:blacksmith", "minecraft:villager", 0.3, 1.95),
            new Kind("mutantmore:mutant_husk", "minecraft:husk", 0.95, 3.4), new Kind("mutantmore:mutant_blaze", "minecraft:blaze", 0.95, 4.5),
            new Kind("alexsmobs:raccoon", "minecraft:fox", 0.4, 0.9), new Kind("alexsmobs:gorilla", "minecraft:panda", 0.58, 1.35),
            new Kind("alexsmobs:capuchin_monkey", "minecraft:fox", 0.33, 0.75), new Kind("legendary_monsters:beheaded_knight", "minecraft:skeleton", 0.75, 4.0),
            // (2026-12-21, the user: "more mobs, like skarrier, opposing force, enemy expansion")
            new Kind("enemyexpansion:huntsman", "minecraft:spider", 0.7, 1.4), new Kind("enemyexpansion:vampire", "minecraft:evoker", 0.35, 2.0), new Kind("enemyexpansion:goblin", "minecraft:piglin", 0.35, 1.3),
            new Kind("enemyexpansion:silverqueen", "minecraft:silverfish", 0.6, 1.9), new Kind("enemyexpansion:slugger", "minecraft:zombie", 0.5, 2.0), new Kind("skarrier_mobs:carnager", "minecraft:ravager", 0.6, 2.2),
            new Kind("skarrier_mobs:rager", "minecraft:zombie", 0.5, 2.1), new Kind("skarrier_mobs:sorcerer", "minecraft:evoker", 0.4, 2.0), new Kind("skarrier_mobs:trawler", "minecraft:drowned", 0.5, 2.0),
            new Kind("skarrier_mobs:stone_golem", "minecraft:iron_golem", 0.8, 2.4), new Kind("opposing_force:trembler", "minecraft:zombie", 0.5, 2.0), new Kind("opposing_force:umber_spider", "minecraft:spider", 0.7, 1.0),
            new Kind("opposing_force:dicer", "minecraft:enderman", 0.5, 2.6), new Kind("opposing_force:slug", "minecraft:slime", 0.5, 0.8), new Kind("opposing_force:whizz", "minecraft:bee", 0.3, 0.6)};

    /** Ten of them, stood up like pins; where they land. */
    private static final Vec3[] PINS = new Vec3[10];
    private static final Path ROADIE_P, WARDEN_P, SLIME_P, MONSTROSITY_P, ORION_P;
    private static final Path[] GIRL_P = new Path[2];

    /** Walks a list of points at a speed from {@code t}. */
    private static Path walk(Path p, double v, Vec3... to) {
        for (Vec3 q : to) p = p.walk(q, v);
        return p;
    }

    /** Along the floor in hops of {@code len} ticks from {@code from}, {@code n} of them. */
    private static double hop(float t, float from, float len, int n) {
        if (t < from || t >= from + len * n) return 0;
        double u = ((t - from) / len) % 1;
        return 0.55 * 4 * u * (1 - u);
    }

    static {
        // the roadie: the mic stand; back to slap Zero's amp
        Vec3 slap = up(5.75, 603.3);
        ROADIE_P = walk(Path.at(SHUT, up(13.5, 603.4), 180F).hold(CHART).move(CHART + 0.01F, up(-0.6, 604.2), -90F, Ease.LINEAR).hold(SLAPPED - 50), 0.16, slap).hold(SLAPPED + 22);
        // the Warden: sees who is on the stage; its coat; the door
        WARDEN_P = walk(Path.at(SHUT, f(16.6, 579.0), 0F).hold(LEAVES + 10).turnTo(180F, 12).hold(LEAVES + 26), 0.085, f(15.9, 572.0));
        // six hops to the bar, four back
        Path p = Path.at(SHUT, f(13.6, 567.4), -20F).hold(SLIME_IN + 12);
        p = p.move(SLIME_IN + 32, f(15.0, 570.4), -40F, Ease.LINEAR).move(SLIME_IN + 62, f(19.0, 573.2), -70F, Ease.LINEAR).move(SLIME_IN + 72, f(19.2, 572.2).add(0, 0.56, 0), -178F, Ease.LINEAR);
        p = p.hold(SLIME_OUT + 4).move(SLIME_OUT + 14, f(18.4, 573.4), -330F, Ease.LINEAR).move(SLIME_OUT + 34, f(15.0, 570.6), -230F, Ease.LINEAR);
        SLIME_P = p.move(SLIME_OUT + 44, f(13.6, 567.6), -205F, Ease.LINEAR);
        MONSTROSITY_P = Path.at(SHUT, f(29.9, 578.8), -140F).hold(CHESTS + 82).move(CHESTS + 122, f(28.4, 580.6), -150F, Ease.IN);
        // Orion: takes the girls dancing, out past the bar
        ORION_P = walk(Path.at(SHUT, f(34.4, 577.4), 90F).hold(TAKEN - 46), 0.14, f(29.4, 574.0)).turnTo(150F, 6).hold(TAKEN + 4);
        walk(ORION_P, 0.12, f(29.0, 578.6), f(20.5, 581.0));
        for (int i = 0; i < 2; i++) {
            Vec3 seat = i == 0 ? GIRL1 : GIRL2;
            GIRL_P[i] = walk(Path.at(SHUT, seat, 180F).hold(TAKEN - 4 + i * 5).move(TAKEN + 8 + i * 5, f(seat.x + 0.5, 573.4), 330F, Ease.INOUT), 0.12, f(28.9 + 0.3 * i, 577.2 - 0.6 * i), f(23.4 + 1.4 * i, 580.2));
        }
        for (int i = 0, row = 0; row < 4; row++) for (int k = 0; k <= row; k++, i++) PINS[i] = f(12.4 - 1.05 * row, 585.2 + (k - row / 2.0) * 1.0);

        // ---- the Hadean Enforcer: the height chart; one of the group; through the table
        float big = fit("hadean_breathe:hadean_enforcer", 3.0);
        S chart = new S(SHUT, f(7.3, 568.5), 0, "chart"), group = new S(YEAH2 + 26, CHAIR.add(0, -0.2, 0.12), 0, "sad"), arm = new S(GREET1, f(4.5, 575.55), 180, "wrestle");
        add("enforcer", "hadean_breathe:hadean_enforcer", "minecraft:vindicator", big, 0.7, 0.7, 3.4, t -> {
            Act e = by(t, chart, new S(BENCHMARK - 4, chart, "talk"), new S(BENCHMARK + 44, chart, "chart"), new S(TAG), new S(YEAH2 - 6, group.at, 0, "sad"), group, new S(SECS + 28, group, "pat"), new S(SLIME, f(0.4, 592.6), 0), new S(WRESTLE4 - 2, arm, "wrestle"), new S(SLAM, arm, "wrestle"), new S(BOWL4, f(0.4, 592.6), 0), new S(HUG4 - 2, f(5.7, 579.0), 24, "pat"), new S(HI4, f(0.4, 592.6), 0), new S(SQUEEZE - 2, up(5.2, 602.4), 178, "chart"));
            e = walks(t, YEAH2 - 6, YEAH2 + 26, f(10.4, 577.0), group.at, e);
            if (t < SLAM || t >= BOWL4) return e;
            // down and through: flat on his face in what is left of it
            double u = smooth(ramp(t, SLAM - 1, SLAM + 5));
            return lean(moved(e, f(4.5, 575.55 + 0.75 * u).add(0, 0.5 * u, 0), 180F), (float) (84 * u), 0F);
        });
        // ---- Helvar: at his table with his ledger; over the arm wrestle; his tab at the bar's end (posed by Bosses)
        add("helvar", "block_factorys_bosses:underworld_knight", "minecraft:wither_skeleton", fit("block_factorys_bosses:underworld_knight", 2.72), 0.45, 0.45, 2.6, t -> by(t, new S(SHUT, f(4.5, 572.75), 0, "x"), new S(BOWL4, f(-1.0, 589.6), 0, "x"),
                new S(PAID4 - 4, HELVAR_BAR, 180, "x"), new S(SQUEEZE - 2, up(2.6, 602.9), 182, "x")));
        // Ignis (posed by Show): nobody sees him until his hand lands on Papon's back
        add("ignis", "cataclysm:ignis", "minecraft:blaze", fit("cataclysm:ignis", 2.8), 0.75, 0.75, 3.3, t -> by(t, new S(SHUT), new S(CLAP - 4, IGNIS_BY, 180, "x"), new S(DARK4), new S(SQUEEZE - 2, up(24.0, 604.4), 178, "x")));
        // ---- the booth: Azazel (posed) and his Chariot; the dance floor, flat out
        add("azazel", "netherman:azazel_human", "minecraft:evoker", 0.235F, 0.4, 0.4, 2.0, t -> {
            Act a = by(t, new S(SHUT, f(-5.0, 569.7), 0, "x"), new S(WHEELS - 2, new Vec3(16.6, Y + 2.35, 585.4), 0, "x"), new S(HUG4, f(-5.0, 569.7), 0, "x"), new S(SQUEEZE - 2, up(17.7, 605.8), 180, "x"));
            return t >= cut(WHEELS - 2) && t < cut(HUG4) ? moved(a, a.at(), spin(t)) : a;
        });
        add("chariot", "netherman:azazel", "minecraft:ravager", fit("netherman:azazel", 3.0), 1.0, 1.0, 3.0, t -> {
            Act c = by(t, new S(SHUT, f(-7.4, 569.4), 0, ""), new S(ILIKE + 44, f(-7.4, 569.4), 0, "wheel"), new S(JUNK, f(-7.4, 569.4), 0, ""), new S(WHEELS - 2, f(16.6, 585.4), 0, "wheel"), new S(HUG4, f(-7.4, 569.4), 0, ""));
            return t >= cut(WHEELS - 2) && t < cut(HUG4) ? moved(c, c.at(), spin(t)) : c;
        });
        // ---- the support group, the other Minoshroom, the Nehemoth's back
        S wither = new S(SHUT, f(3.4, 578.7).add(0, 0.1, 0), 0, "");
        add("wither", "minecraft:wither", "minecraft:wither", fit("minecraft:wither", 3.0), 0.75, 0.5, 3.4, t -> by(t, wither, new S(FARMED - 2, wither, "talk"), new S(FARMED + 58, wither, "sad"), new S(SECS - 2, wither, "talk"), new S(SECS + 54, wither, "sad"),
                new S(SLIME, wither, ""), new S(WIDE4, f(17.6, 594.0).add(0, 0.1, 0), 0, ""), new S(HEADS, f(17.6, 594.0).add(0, 0.1, 0), 0, "up"), new S(SONG, wither, ""), new S(HUG4 - 2, f(3.6, 579.2).add(0, 0.1, 0), 0, "hug"), new S(SQUEEZE - 2, up(9.9, 606.6).add(0, 0.1, 0), 180, "")));
        S golem = new S(SHUT, f(0.5, 579.3), -24, "");
        add("golem", "legendary_monsters:cloud_golem", "minecraft:iron_golem", fit("legendary_monsters:cloud_golem", 2.7), 0.8, 0.5, 2.8, t -> by(t, golem, new S(YEAH1 - 26, golem, "sad"), new S(YEAH1, golem, "yeah"), new S(SLIME, golem, ""), new S(HUG4 - 2, f(1.9, 579.4), -40, "hug"),
                new S(HI4, golem, ""), new S(SQUEEZE - 2, up(27.0, 605.4), 176, "")));
        S mino = new S(SHUT, f(8.0, 580.4), 62, "");
        add("minoshroom", "twilightforest:minoshroom", "minecraft:zombie", fit("twilightforest:minoshroom", 2.5), 0.5, 0.5, 2.5, t -> walks(t, BETTER_GO + 6, BETTER_GO + 44, f(8.0, 580.4), f(8.2, 585.4), by(t, mino, new S(YEAH2 - 24, mino, "sad"), new S(YEAH2, mino, "yeah"),
                new S(BETTER + 22, mino, "look"), new S(BETTER_GO, mino, ""), new S(BETTER_GO + 44, f(2.2, 589.4), 180, ""), new S(HUG4 - 2, f(5.1, 580.2), 60, "hug"), new S(HI4, f(2.2, 589.4), 180, ""), new S(SQUEEZE - 2, up(-0.4, 603.2), 184, ""))));
        add("better", "twilightforest:minoshroom", "minecraft:zombie", fit("twilightforest:minoshroom", 2.8), 0.5, 0.5, 2.8, t -> walks(t, BETTER - 8, BETTER + 18, f(14.2, 581.0), f(10.0, 580.6), by(t, new S(SHUT, f(5.0, 592.6), 0), new S(BETTER + 18, f(10.0, 580.6), 70, ""),
                new S(CHESTS, f(5.0, 592.6), 0), new S(SQUEEZE - 2, up(-2.0, 604.6), 186, ""))));
        add("tallied", "fromtheshadows:nehemoth", "minecraft:ravager", fit("fromtheshadows:nehemoth", 3.0), 0.8, 0.8, 3.0, t -> {
            Act n = by(t, new S(SHUT, f(-1.1, 581.0), 10, ""), new S(SLIME, f(1.9, 568.6), 0, ""), new S(CHESTS, f(-4.8, 596.0), 0));
            return t >= TALLY - 12 && t < BETTER ? moved(n, n.at(), 10F + 168F * (float) smooth(ramp(t, TALLY + 6, TALLY + 30))) : n;
        });
        // ---- the scariest thing in the room, and who is scared of it
        S laughing = new S(SHUT, f(10.2, 571.4), 30, "laugh"), wall = new S(SLIME_IN + 2, f(9.8, 569.4), 0, "");
        S lens = new S(SMILE4 - 8, f(13.4, 586.9), 0, "");
        add("harbinger", "cataclysm:the_harbinger", "minecraft:iron_golem", fit("cataclysm:the_harbinger", 3.1), 1.0, 1.0, 3.0, t -> by(t, new S(SHUT, f(-6.4, 583.0), -20), laughing.moved(SLIME - 2), wall, new S(CHESTS, f(-1.6, 595.8), 0), lens, new S(FLASH4, lens, "")));
        add("mutant", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 2.9), 0.9, 0.9, 3.0, t -> by(t, new S(SHUT, f(20.6, 594.6), 0), new S(SLIME - 2, f(7.0, 572.2), -58, "laugh"), new S(SLIME_IN + 2, f(6.4, 569.0), 0, ""), new S(CHESTS, f(20.6, 594.6), 0)));
        add("mimicube", "alexsmobs:mimicube", "minecraft:slime", 1.15F, 0.45, 0.45, 0.9, t -> {
            if (t >= cut(SQUEEZE - 2)) return Act.still(up(24.6, 600.9), 180F, on(t));
            Act m = along(SLIME_P, t, t >= SLIME_IN + 2 && t < SLIME_OUT + 44);
            double h = hop(t, SLIME_IN + 12, 10, 6) + hop(t, SLIME_OUT + 4, 10, 4);
            return anim(moved(m, m.at().add(0, h, 0), m.yaw()), "", SHUT);
        });
        // ---- Zero's chests
        add("demonlord", "realmrpg_demons:ancient_demon_lord", "minecraft:ravager", 0.97F, 0.7, 0.7, 3.2, t -> by(t, new S(SHUT, f(34.3, 574.2), -90, "x"), new S(NETHERITE - 8, f(34.3, 574.2), -118, "x"), new S(GREET1, f(29.6, 596.4), 0, "x"), new S(FULL - 4, f(34.2, 574.2), -104, "x"),
                new S(HI4, f(29.6, 596.4), 0, "x"), new S(SQUEEZE - 2, up(20.0, 606.6), 180, "x")));
        add("monstrosity", "cataclysm:netherite_monstrosity", "minecraft:ravager", fit("cataclysm:netherite_monstrosity", 3.2), 1.6, 1.6, 3.4, t -> {
            Act m = along(MONSTROSITY_P, t, t < QUEUE + 40);
            return t < CHESTS + 82 ? anim(m, t >= CHESTS + 38 ? "lookdown" : "", CHESTS + 38) : new Act(m.at(), m.yaw(), 0F, 0F, m.shown(), "sneak", CHESTS + 82, m.walk(), 0F, 0F, 1F, 0F);
        });
        // ---- the queue at the bar, in the order the Twilight Forest is climbed; the Hydra cuts in; three of them look up
        add("naga", "twilightforest:naga", "minecraft:silverfish", fit("twilightforest:naga", 1.9), 0.8, 0.8, 1.6, t -> t < GREET1 ? lean(by(t, new S(SHUT), new S(CHESTS, f(19.6, 574.0), 118, "")), 10F, 9F) : by(t, new S(SHUT, f(13.4, 594.2), 0, ""), new S(SONG, f(2.6, 596.0), -20)));
        S lich = new S(SHUT, f(22.1, 573.9), 100, "wait");
        add("lich", "twilightforest:lich", "minecraft:skeleton", 1.05F, 0.4, 0.4, 2.4, t -> by(t, lich, new S(ORDER - 6, f(22.1, 573.9), 26, "talk"), new S(ORDER + 84, lich, "wait"), new S(GREET1, f(16.0, 591.6), 0), new S(SQUEEZE - 2, up(7.0, 605.6), 180, "")));
        add("phantom", "twilightforest:knight_phantom", "minecraft:skeleton", fit("twilightforest:knight_phantom", 2.9), 0.4, 0.4, 2.6, t -> by(t, new S(SHUT, f(24.6, 574.0), 90, ""), new S(GREET1, f(5.4, 596.4), 0)));
        add("urghast", "twilightforest:ur_ghast", "minecraft:ghast", fit("twilightforest:ur_ghast", 3.4), 1.4, 1.0, 3.4, t -> { Act a = by(t, new S(SHUT, f(27.6, 574.3), 90, ""), new S(GREET1, f(26.8, 590.2), 0, "")); return moved(a, a.at().add(0, 0.35 + 0.08 * Math.sin(t * 0.07), 0), a.yaw()); });
        add("alphayeti", "twilightforest:alpha_yeti", "minecraft:polar_bear", fit("twilightforest:alpha_yeti", 3.0), 0.9, 0.6, 3.0, t -> by(t, new S(SHUT, f(30.6, 574.2), 90, "wait"), new S(GREET1, f(23.4, 591.0), 0)));
        add("queen", "twilightforest:snow_queen", "minecraft:stray", 1.05F, 0.35, 0.35, 2.4, t -> by(t, new S(SHUT, f(32.8, 574.0), 90, "wait"), new S(CHESTS - 2), new S(QUEUE - 2, f(32.8, 574.0), 90, "wait"), new S(GREET1, f(18.4, 597.0), 0), new S(PAIMON4 - 12, QUEEN_AT, 90, "cork"), new S(BESTPART, f(28.7, 583.0), 0),
                new S(SQUEEZE - 2, up(18.0, 602.0), 180, "")));
        add("hydra", "twilightforest:hydra", "minecraft:ravager", fit("twilightforest:hydra", 2.9), 1.6, 2.4, 3.0, t -> {
            Act h = by(t, new S(SHUT), new S(QUEUE - 2, f(21.2, 581.0), 180, ""), new S(GREET1, f(8.6, 594.6), 0, ""), new S(SONG));
            return walks(t, cut(QUEUE - 2), QUEUE + 26, f(21.2, 581.0), f(20.9, 577.6), t >= QUEUE + 26 && t < GREET1 ? moved(h, f(20.9, 577.6), OfrendaBlocking.yawTo(f(21.2, 581.0), f(20.9, 577.6))) : h);
        });
        // ---- a very small zombie with a very long name; at the bar when melvin's story comes up
        add("franklin", "minecraft:zombie", "minecraft:zombie", 0.62F, 0.3, 0.3, 1.95, t -> by(t, new S(SHUT, f(11.0, 571.7), 58, "stand"), new S(GROUP), new S(GREET1, f(30.0, 573.4), 0, "stand"), new S(ZOMBIEBOW, f(30.0, 573.4), 0, "bow"), new S(ZOMBIEBOW + 50, f(30.0, 573.4), 0, "stand"), new S(JUNK, f(12.2, 591.8), 0, "")));
        add("chartkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT, f(5.9, 568.7), 0, "stand"), new S(TAG)));
        add("fan", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT, FAN_AT, 180, "stand"), new S(GREET3 + 52, FAN_AT, 180, "offended"), new S(ANN_ONE, f(9.6, 597.4), 0)));
        add("warden", "minecraft:warden", "minecraft:warden", 1F, 0.45, 0.45, 2.9, t -> { Act w = along(WARDEN_P, t, on(t) && t < SONG); return anim(w, t < LEAVES + 22 ? "listen" : t < LEAVES + 27 ? "" : "leave", t < LEAVES + 22 ? SHUT : LEAVES + 27); });
        // ---- bowling
        add("troll", "enemyexpansion:troll", "minecraft:ravager", fit("enemyexpansion:troll", 2.6), 0.6, 0.6, 2.3, t -> by(t, new S(SHUT, f(24.9, 581.6), 40), new S(BOWL4 - 4, f(23.6, 585.2), 90, ""), new S(STRIKE - 30, f(23.6, 585.2), 90, "bowl"), new S(STRIKE + 4, f(23.6, 585.2), 90, "roar"), new S(EYE4, f(24.9, 581.6), 40)));
        add("bowlder", "skarrier_mobs:bowlder", "minecraft:iron_golem", fit("skarrier_mobs:bowlder", 1.7), 0.8, 0.5, 1.6, Room::bowlder);
        for (int i = 0; i < 10; i++) { int n = i; add("pin" + i, "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> pin(n, t)); }
        // ---- the window: Tremorzilla did not fit
        add("tremorzilla", "alexscaves:tremorzilla", "minecraft:ravager", 1F, 1.5, 4, 11, t -> {
            if (t >= cut(EYE4 - 2) && t < CHORUS1) return new Act(new Vec3(42.3, Y - 57.5, 559.9), 90F, 0F, 0F, true, "peek", EYE4, 0F, 0F, 0F, 6F, 0F);
            return new Act(f(33.0, 548.0), 0F, 0F, 0F, t >= TAIL4 - 4 && t < DARK4 + 30, "tail", TAIL4 - 9, 0F, 0F, 0F, 1.5F, 0F);
        });
        add("strawkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(EYE4 - 2, new Vec3(25.0, Y + 1, 570.45), 180, "hold"), new S(CHORUS1)));
        // ---- the buffet
        add("meature", "enemyexpansion:meature", "minecraft:slime", 1.25F, 0.4, 0.4, 0.6, t -> Act.still(BUFFET_AT.add(0, 17.0 / 16, -0.2), -90F, on(t)).doing("bobble", SHUT));
        add("gorger", "skarrier_mobs:gorger", "minecraft:ravager", fit("skarrier_mobs:gorger", 2.4), 0.6, 0.8, 2.4, t -> { S g = new S(BUFFET4 + 16, f(-5.0, 591.4), 100, ""); return walks(t, cut(BUFFET4 - 6), BUFFET4 + 16, f(-2.4, 592.6), f(-5.0, 591.4), by(t, new S(SHUT, f(-2.4, 592.6), 60), g, new S(BUFFET4 + 70, g, "eat"), new S(HOLA, f(-2.4, 592.6), 0))); });
        // ---- Sirok's dinner
        add("sirok", "block_factorys_bosses:sandworm", "minecraft:ravager", fit("block_factorys_bosses:sandworm", 3.2), 0.6, 1.1, 3.2, t -> by(t, new S(SHUT, f(-3.4, 587.7), 180, "")));
        // ---- the solo's other half
        S knight = new S(SHUT, f(24.6, 596.2), 0), playing = new S(SOLO4 - 2, up(26.6, 602.2), 166, "play");
        add("knight", "roaring:roaring_knight", "minecraft:wither_skeleton", fit("roaring:roaring_knight", 3.0), 0.5, 0.5, 2.8, t -> by(t, knight, playing, new S(AURA, playing, "aura"), new S(LANTERNS, knight, ""), new S(SQUEEZE - 2, up(-3.0 + 32, 603.4), 170, "aura")));
        // ---- hide and seek
        S count = new S(CHESTS, f(2.0, 568.9), 180, "");
        add("obliterator", "legendary_monsters:the_obliterator", "minecraft:iron_golem", fit("legendary_monsters:the_obliterator", 3.2), 0.9, 0.6, 3.0, t -> {
            Act o = by(t, new S(SHUT, f(24.4, 578.0), 20), new S(SLIME_IN + 2, f(4.0, 568.8), 0, ""), count, new S(BURST4 - 2, f(2.0, 569.4), 0, "peek"), new S(SCREAM4 + 8, f(2.0, 569.4), 0, "scream"), new S(PAIMON4, f(28.6, 598.0), 0));
            return t >= READY && t < BURST4 - 2 ? moved(o, o.at(), 180F + 172F * (float) smooth(ramp(t, READY + 8, READY + 44))) : o;
        });
        add("hider", "twilightforest:kobold", "minecraft:piglin", 1.05F, 0.3, 0.3, 1.1, t -> by(t, new S(SHUT), new S(BURST4 - 2, f(2.0, 571.5), 180, "stand"), new S(SCREAM4 + 8, f(2.0, 571.5), 180, "scream"), new S(PAIMON4)));
        // ---- the punch bowl's gatekeeper
        S gate = new S(SHUT, PAIMON_AT, 180, "");
        add("paimon", "groidcinematics:paimon", "minecraft:wither_skeleton", fit("groidcinematics:paimon", 3.0), 0.5, 0.5, 2.6, t -> by(t, gate, new S(PAIMON4 - 2, gate, "guard"), new S(CORK, gate, "dust"), new S(REFORM - 10, gate, "rise"), new S(NONE, gate, "talk"), new S(NONE + 40, gate, "")));
        add("punchkobold", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> t >= REFORM && t < BESTPART ? Act.still(PAIMON_AT.add(0, 1.0, -0.34), 180F, true).doing(t < REFORM + 26 ? "scream" : "offended", t < REFORM + 26 ? REFORM : REFORM + 26)
                : by(t, new S(SHUT), new S(t >= CORK + 14 ? END : PAIMON4 - 4, f(24.1, 586.3), -90, "cheer"), new S(t >= CORK + 14 ? END : CORK + 6, f(24.1, 586.3), -40, "stand")));
        // ---- "Shh."
        add("leviathan", "cataclysm:the_leviathan", "minecraft:guardian", fit("cataclysm:the_leviathan", 2.3), 1.6, 1.6, 2.2, t -> Act.still(LEVIATHAN, 90F, on(t)));
        S shh = new S(SCYLLA4 - 2, f(31.0, 579.4), 138, "");
        add("scylla", "cataclysm:scylla", "minecraft:drowned", fit("cataclysm:scylla", 2.8), 0.45, 0.45, 2.6, t -> by(t, new S(SHUT, f(30.6, 583.4), 90, ""), shh, new S(SHH - 6, shh, "shh"), new S(GHOSTS4, f(30.6, 583.4), 90, "")));
        // ---- "...Banger."
        S pit = new S(SHUT, f(27.6, 594.0), 0);
        add("maledictus", "cataclysm:maledictus", "minecraft:stray", fit("cataclysm:maledictus", 2.7), 0.6, 0.6, 2.6, t -> by(t, pit, new S(SONG, f(27.6, 594.0), -14, "headbang")));
        // ---- the wall: Gerbin, his pillow on the chair beside him, and the real one
        add("gerbin", "papon:gerbin", "minecraft:piglin", 1F, 0.35, 0.35, 1.5, t -> by(t, new S(SHUT, f(-3.95, 568.2), 0, ""), new S(SQUEEZE - 2, up(17.0, 600.9), 180, "")));
        add("makimapillow", "papon:body_pillow", "minecraft:armor_stand", 1F, 0.3, 0.3, 1.5, t -> Act.still(f(-2.9, 568.0).add(0, 0.7, 0), 0F, on(t) && t < SQUEEZE - 2));
        add("makima", "papon:makima", "minecraft:witch", 1F, 0.35, 0.35, 2.0, t -> {
            if (t < HI4 - 30 || t >= SQUEEZE - 2) return Act.still(up(9.9, 600.9), 180F, t >= SQUEEZE - 2 && on(t));
            // down beside it; at it; the head on one side
            double look = smooth(ramp(t, HI4 + 6, HI4 + 16)), tilt = smooth(ramp(t, HI4 + 18, HI4 + 28));
            return lean(Act.still(f(-1.75, 568.3), (float) (52 * look), true), 0F, (float) (-9 * tilt));
        });
        // ---- the horn section, the roadie, the bartender, the muchachas, Orion
        CAST.add(new Who("trombone", "papon:mariachi", "", 1F, 0.5, 0.45, 2.0, 2, t -> horn(4.4, 606.5, t)));
        papon("roadie", 2, 60, t -> { Act r = along(ROADIE_P, t, on(t) && (t < CHART || t >= IN_ZERO - 20 && t < ANN_BLIND)); return t < CHART ? anim(r, t >= ROADIE - 4 && t < ROADIE + 40 ? "m_bow" : "m_idle", ROADIE - 4) : anim(r, t >= SLAPPED - 9 ? "m_place" : r.anim().equals("walk") ? "m_walk" : "m_idle", t >= SLAPPED - 9 ? SLAPPED - 9 : IN_ZERO - 20); });
        papon("bartender", 0, 66, t -> anim(Act.still(new Vec3(t >= cut(EYE4 - 2) && t < CHORUS1 ? 30.4 : 25.2, Y + 0.5, 568.5), 0F, on(t)), "m_tend", SHUT));
        add("orion", "legendary_monsters:posessed_paladin", "minecraft:vindicator", fit("legendary_monsters:posessed_paladin", 2.8), 0.45, 0.45, 2.4, t -> t < cut(DARK4) ? along(ORION_P, t, on(t)) : by(t, new S(SHUT, f(20.4, 584.6), 0)));
        papon("girl1", 3, 100, t -> girl(0, t));
        papon("girl2", 3, 100, t -> girl(1, t));
        crowd();
    }

    /** The Chariot flat out: eight degrees a tick, and Azazel on top of it. */
    private static float spin(float t) { return Mth.wrapDegrees((t - WHEELS) * 8F); }

    /** Rolled down the room at ten of them, straight through. */
    private static Act bowlder(float t) {
        S rest = new S(SHUT, f(30.4, 588.0), 60);
        if (t < BOWL4 - 4 || t >= EYE4) return by(t, rest);
        double u = Mth.clamp((t - (STRIKE - 24)) / 24.0, 0, 1.35);
        Vec3 at = f(21.4 - 9.0 * u, 585.2);
        return new Act(at, 90F, 0F, 0F, true, u > 0 && u < 1.35 ? "spin" : "", STRIKE - 24, 0F, 0F, 0F, 1F, 0F);
    }

    /** One of the ten: stood there; knocked up and away; sat where it lands. */
    private static Act pin(int i, float t) {
        boolean here = t >= BOWL4 - 4 && t < EYE4;
        Vec3 at = PINS[i];
        float hit = STRIKE + (float) ((12.4 - at.x) / 0.375 * 0.6);
        if (!here || t < hit) return Act.still(at, -90F, here).doing("cheer", BOWL4 + i * 3);
        double d = Math.min(t - hit, 22), side = (at.z - 585.2) * 0.9 + 0.35 * (rnd(i, 90) - 0.5), away = 0.12 + 0.1 * rnd(i, 91);
        Vec3 p = at.add(-away * d, Math.max(0, 0.36 * d - 0.0164 * d * d), side * 0.12 * d);
        return new Act(p, -90F, 0F, 0F, true, "scream", hit, 0F, (float) (d < 22 ? -330 * d / 22 : -330 - 30), 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ the crowd

    /** A hash in [0, 1) of a number and a salt. */
    private static double rnd(int i, int salt) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Distance from a point to a segment, on the floor. */
    private static double toSegment(Vec3 p, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, l = dx * dx + dz * dz;
        double u = l < 1e-9 ? 0 : Mth.clamp(((p.x - a.x) * dx + (p.z - a.z) * dz) / l, 0, 1);
        return Math.hypot(p.x - (a.x + u * dx), p.z - (a.z + u * dz));
    }

    /** Clear of a way across the floor by this much. */
    private static double clearOf(Vec3 p, Vec3[] way) {
        double d = 1e9;
        for (int i = 1; i < way.length; i++) d = Math.min(d, toSegment(p, way[i - 1], way[i]));
        return d;
    }

    /** Free floor: in the room, off the bar, the stage, backstage, the fireplace and the furniture. */
    private static boolean floor(double x, double z, double r) {
        if (x - r < -9.4 || x + r > 36.6 || z - r < 567.4 || z + r > 598.8) return false;
        if (z - r < 573.2 && x + r > 17.0) return false;                         // the bar and the stools in front of it
        if (x + r > 30.4 && z + r > 589.4) return false;                         // backstage
        if (x - r < -6.8 && z + r > 575.0 && z - r < 581.4) return false;        // the hearth
        double[][] boxes = {{1.4, 573.2, 7.6, 574.8}, {-9.4, 566.0, -4.0, 570.6}, {-8.2, 583.2, 1.2, 585.8}, {-8.6, 587.8, -6.6, 594.2}, {0.5, 579.7, 6.6, 581.3}, {30.4, 578.0, 37.0, 585.2}, {24.8, 585.4, 26.2, 586.6}, {-4.6, 567.0, -1.0, 569.0}};
        for (double[] b : boxes) if (x + r > b[0] && x - r < b[2] && z + r > b[1] && z - r < b[3]) return false;
        return true;
    }

    private record Spot(Vec3 at, double r) {}

    /** Packs the floor: a jittered grid, each spot kept if the floor is free there and clear of everybody else in it. Who of them is in a shot is decided shot by shot ({@link #inShot}). */
    private static void crowd() {
        List<Spot> taken = new ArrayList<>();
        int n = 0;
        for (double z = 568.4; z < 599; z += 1.5)
            for (double x = -8.6; x < 36.4; x += 1.5, n++) {
                Kind k = KINDS[(int) (rnd(n, 1) * KINDS.length)];
                Vec3 p = f(x + (rnd(n, 2) - 0.5) * 0.7, z + (rnd(n, 3) - 0.5) * 0.7);
                double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
                double r = Math.max(b[0], b[1]);
                // the pit before the stage: nobody the back rows cannot see over
                if (p.z > 587 && b[2] > 2.5) continue;
                if (!floor(p.x, p.z, r) || rnd(n, 4) < 0.08 || clearOf(p, HIS_WAY) < r + 1.0) continue;
                boolean ok = true;
                // bodies are boxes: kept apart along both axes, not only by distance
                for (Spot s : taken) if (Math.max(Math.abs(s.at.x - p.x), Math.abs(s.at.z - p.z)) < r + s.r + 0.3) { ok = false; break; }
                if (!ok) continue;
                taken.add(new Spot(p, r));
                extra(CROWD.size(), k, p, r, b[2]);
            }
    }

    /** One of the crowd: turned to whoever is nearest (talking), looking at him as he goes by; to the stage once it begins; pressed up against the walls for the slime. */
    private static void extra(int i, Kind k, Vec3 at, double r, double h) {
        String name = "crowd" + i;
        CROWD.add(name);
        float yaw = (float) (rnd(i, 6) * 360 - 180);
        double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
        CAST.add(new Who(name, k.id, k.fallback, 1F, b[0], b[1], b[2], 0, t -> {
            double turn = smooth(ramp(t, (float) (WIDE4 + 40 + 14 * rnd(i, 9)), (float) (WIDE4 + 60 + 14 * rnd(i, 9))));
            float front = OfrendaBlocking.yawTo(at, MIC) + (float) (14 * rnd(i, 10) - 7);
            return look(Act.still(at, Mth.rotLerp((float) turn, yaw, front), on(t) && !(t >= SLIME_IN - 2 && t < CHESTS && at.z < 580) && inShot(i, at, r, h, t)), t, 4.5);
        }));
    }

    /** Which of the crowd each shot leaves out, worked out from the shots themselves the first time it is asked: whoever stands at the lens, between it and what it is of, or where
     *  one of the cast is for as long as it lasts. They are never seen to go: only across a cut. */
    private static java.util.Map<Integer, java.util.BitSet> hidden;

    private static boolean inShot(int i, Vec3 at, double r, double h, float t) {
        int k = com.groid.papon.finale.client.OfrendaCamera.index(t);
        java.util.BitSet b;
        synchronized (CROWD) {
            if (hidden == null) hidden = new java.util.HashMap<>();
            b = hidden.computeIfAbsent(k, n -> clear(com.groid.papon.finale.client.OfrendaCamera.lines(n)));
        }
        return !b.get(i);
    }

    /** {@code lines}: eye and subject pairs of a shot, then its first and last tick (x, y of the last entry). */
    private static java.util.BitSet clear(List<Vec3[]> lines) {
        java.util.BitSet out = new java.util.BitSet();
        Vec3 span = lines.get(lines.size() - 1)[0];
        List<Spot> cast = new ArrayList<>();
        for (Who w : CAST) {
            if (w.name().startsWith("crowd")) break;
            for (int s = 0; s <= 16; s++) {
                Act a = w.act((float) (span.x + (span.y - span.x) * s / 16.0));
                if (!a.shown() || a.at().y > Y + 1.5 || a.size() > 3) continue;
                double[] off = MobSizes.offset(w.id(), a.yaw(), w.scale() * a.size());
                cast.add(new Spot(a.at().add(off[0], 0, off[1]), Math.max(w.hx(), w.hz()) * w.scale() * a.size()));
            }
        }
        for (int s = 0; s <= 4; s++) { OfrendaBlocking.Pose g = OfrendaBlocking.ghost((float) (span.x + (span.y - span.x) * s / 4.0)); if (g.shown() && g.at().y < Y + 1.6) cast.add(new Spot(g.at(), 1.0)); }
        int i = 0;
        for (Who w : CAST) {
            if (!w.name().startsWith("crowd")) continue;
            Vec3 p = w.at().apply(-1F).at();
            double r = Math.max(w.hx(), w.hz()), top = Y + w.h();
            boolean gone = false;
            for (Spot q : cast) if (Math.max(Math.abs(q.at.x - p.x), Math.abs(q.at.z - p.z)) < r + q.r + 0.12) { gone = true; break; }
            for (int n = 0; n < lines.size() - 1 && !gone; n++) {
                Vec3 e = lines.get(n)[0], m = lines.get(n)[1];
                if (Math.hypot(e.x - p.x, e.z - p.z) < r + 1.3 && e.y < top + 1.2) { gone = true; break; }
                // over their head? how high the line is where it passes them
                double dx = m.x - e.x, dz = m.z - e.z, l = dx * dx + dz * dz, u = l < 1e-6 ? 0 : Mth.clamp(((p.x - e.x) * dx + (p.z - e.z) * dz) / l, 0, 1);
                if (u < 0.97 && Math.hypot(p.x - e.x - u * dx, p.z - e.z - u * dz) < r + 0.75 * u + 0.2 && e.y + (m.y - e.y) * u - 0.9 * u < top + 0.1) gone = true;
            }
            if (gone) out.set(i);
            i++;
        }
        return out;
    }

    // ------------------------------------------------------------------ the rest of them

    /** The girls: on their stools, chatting; turned to him; a look at each other, the pat; off with Orion. The first of them comes back for him. */
    private static Act girl(int i, float t) {
        Vec3 seat = i == 0 ? GIRL1 : GIRL2;
        if (t >= SQUEEZE - 2) return anim(Act.still(up(i == 0 ? 11.2 : 15.8, 601.5), 180F, on(t)), "m_pity", SQUEEZE - 2);
        if (t >= TAP - 40) {
            // to his left hand side, from behind: a tap on his shoulder, a hand held out, and they dance
            if (i == 1) return Act.still(seat, 180F, false);
            double in = smooth(ramp(t, TAP - 30, TAP - 2));
            Vec3 at = f(14.8, 587.6).lerp(f(13.35, 585.2), in);
            if (t < FORME + 26) return anim(new Act(at, (float) Mth.lerp(in, 150, 90), 0F, 0F, on(t), "", 0F, in > 0 && in < 1 ? 0.1F : 0F, 0F, 0F, 1F, 0F), t < TAP - 2 ? "m_walk" : "m_pity", t < TAP - 2 ? TAP - 40 : TAP - 2);
            return anim(Act.still(at, 90F, on(t)), "m_conga", FORME + 26);
        }
        if (t >= TAKEN - 4 + i * 5) {
            Act w = along(GIRL_P[i], t, on(t) && t < DARK4);
            return anim(w, w.walk() > 0.02 ? "m_walk" : "m_idle", w.walk() > 0.02 ? TAKEN - 4 + i * 5 : TAKEN + 100);
        }
        Act a = Act.still(seat, 180F, on(t));
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(seat, him) - 180F);
        double turned = OfrendaBlocking.Cam01.window(t, HOLA + 20, HOLA + 30, TAKEN - 14, TAKEN - 8), each = OfrendaBlocking.Cam01.window(t, PAT_HAND - 30, PAT_HAND - 24, PAT_HAND - 12, PAT_HAND - 6);
        // before him: turned to each other, chatting
        double chat = 1 - smooth(ramp(t, HOLA - 10, HOLA + 10));
        a = a.head((float) (-Mth.clamp(to, -70, 70) * turned + (i == 0 ? -50 : 50) * Math.max(each, chat)), 0F);
        return anim(a, i == 0 && t >= PAT_HAND - 6 && t < PAT_HAND + 30 ? "m_pity" : "m_perch", i == 0 && t >= PAT_HAND - 6 ? PAT_HAND - 6 : SHUT);
    }

    /** One of the horn section: where he stands. "horn": he is finale/Horns' own rig, not the band's (client/LineCast and the animatic leave him out). */
    private static Act horn(double x, double z, float t) {
        Act a = Act.still(new Vec3(x, Y + 2, z), 180F, t >= ANN_MEX - 6 && t < END);
        return new Act(a.at(), a.yaw(), 0F, 0F, a.shown(), "horn", 0F, 0F, 0F, 0F, 1F, 0F);
    }

    /** The band member who fetched him, inside (Rope's from SHUT on): at the mic calling for him, the card handed over, then up with his saxophone. */
    static Act trumpeter(float t) {
        Vec3 by = new Vec3(12.3, Y + 2, 603.0), side = new Vec3(11.2, Y + 2, 603.6);
        if (t < MICCALL - 20) return Act.still(side, 180F, false);
        if (t < ANN_MEX - 6) {
            double off = smooth(ramp(t, WIDE4 + 10, WIDE4 + 34));
            Vec3 at = by.lerp(side, off);
            double in = OfrendaBlocking.Cam01.window(t, CARD4 - 6, CARD4 + 6, CARD4 + 22, CARD4 + 34);
            Act a = Act.still(at.add(0.35 * in, 0, 0), 180F - 70F * (float) in, on(t));
            return anim(a, t < MICCALL + 50 ? "wave" : "", t < MICCALL + 50 ? MICCALL - 2 : WIDE4);
        }
        return horn(1.5, 605.9, t);
    }

    // ------------------------------------------------------------------ his eyes

    private static Vec3 at(String name, float t, double up) {
        Who w = Rope.who(name);
        Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * up, 0);
    }

    /** Where he looks (OfrendaFace): the mic, whoever he greets, the room, the card, the four, the girls, Ignis. */
    static Vec3 eyes(float t, Vec3 camera) {
        if (t >= ROADIE && t < WISPS) return MIC.add(0, 1.2, 0);
        // along the tag, over the little one's head; and down to it
        if (t >= TAG - 10 && t < GROUP) return t < FRANKLIN + 96 ? f(9.5 + 3.0 * ramp((t - FRANKLIN) % 48, 0, 44), 571.7).add(0, 1.95, 0) : at("franklin", t, 0.7);
        if (t >= GREET1 - 14 && t < GREET3 - 22) return f(11.0 + 5 * Math.sin(t * 0.09), 578.0).add(0, 1.6, 0);
        if (t >= GREET3 - 22 && t < MICCALL + 6) return FAN_AT.add(0, 0.8, 0);
        if (t >= MICCALL + 6 && t < WIDE4 + 70) return MIC.add(0, 1.2, 0);
        if (t >= CARD4 && t < GROIDS - 8) return OfrendaBlocking.ghost(t).local(1.05, 0.42, 1.12);
        if (t >= GROIDS && t < DIM) return new Vec3(13.5 + 7 * Math.sin(t * 0.05), Y + 1.6, 590);
        if (t >= DIM && t < SONG) return t >= ANN_MELVIN ? MIC.add(0, 1.4, 0.8) : t >= ANN_BLIND ? Band.feet(Band.P.BLIND, IN_BLIND).add(0, 1.4, 0) : t >= ANN_ZERO ? Band.feet(Band.P.ZERO, IN_ZERO).add(0, 1.4, 0) : Band.KIT.add(0, 1.6, 0);
        if (t >= HOLA - 24 && t < TAKEN + 30) return at(t < TAKEN ? "girl1" : "orion", t, 0.8);
        if (t >= TAKEN + 30 && t < CLAP) return HIS_SPOT.add(0, -0.2, 0);
        if (t >= DRINKS - 4 && t < LIFT) return HIS_SPOT.add(0, 0.2, 0);
        if (t >= NOTABLE - 24 && t < NOTABLE) return hand(t).add(0, 0.2, 0);
        if (t >= CLAP && t < GOES) return Show.ignisHead(t);
        if (t >= GOES && t < GOES + 20) return MIC;
        if (t >= KNIGHT + 10 && t < POSE4 - 4) return at("knight", t, 0.8);
        if (t >= ATSTART - 4 && t < CHORUS3) return Ghosts.mid(Ghosts.G.KIP, t).lerp(Ghosts.mid(Ghosts.G.FAST, t), 0.5 + 0.5 * Math.sin(t * 0.07));
        if (t >= TAP && t < SQUEEZE - 2) return at("girl1", t, 0.75);
        return camera;
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
}
