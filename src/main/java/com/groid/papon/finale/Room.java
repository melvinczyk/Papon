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
 * Act IV's blocking, "the party" (docs/FINALE.md §9), about 45 s (2026-12-21, the user: "way way too long ... too many interactions";
 * "not enough background mobs"): pure functions of scene time, as {@link Rope}. He floats in through a room packed wall to wall with the
 * pack's dead, every boss busy with someone, to the bar: the muchachas turn him down, Ignis buys him a drink a ghost can hold, and the BAND
 * ONLY door. Nothing else happens on screen: every gag the room had is a cutaway in the song (§11), so the bosses here are set dressing,
 * each at their own table doing their own thing. The cast are {@link Rope}'s kind ({@link Who}, drawn by client/LineCast by id, the
 * Papons on the mourners' rig), every body as the game draws it ({@link MobSizes}: the bosses' real models run 4 to 19 blocks, so they
 * come to the party at about three and a half: their scale), the crowd ({@link #CROWD}) mobs from the pack's own mods (tools/finale_mobs.txt), placed by
 * {@link #crowd} where nothing else is.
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
            MONSTROSITY = f(-1.0, 594.5), LIMBO_AT = f(24.0, 594.2), BOWL = f(25.5, 586.0), LEVIATHAN = f(34.6, 581.0),
            MIC = new Vec3(13.5, Y + 2, 601.9), BACKUP_MIC = new Vec3(22.8, Y + 2, 602.2), DOOR_BAND = f(34.9, 590.0);
    /** The bar: his stool, the girls', Ignis's (first at the bar's west end, then beside him), Helvar's (the east end, his tab). */
    public static final Vec3 STOOL = g(25.3, 572.3), GIRL1 = new Vec3(27.0, Y + 0.56, 571.7), GIRL2 = new Vec3(28.3, Y + 0.56, 571.7),
            IGNIS_END = f(19.4, 572.4), IGNIS_BY = f(22.2, 572.4), HELVAR_BAR = f(32.6, 572.0);
    /** On the counter in front of him, in front of Ignis. */
    public static final Vec3 HIS_SPOT = new Vec3(25.25, Y + 1, 570.55), IGNIS_SPOT = new Vec3(23.0, Y + 1, 570.55);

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

    /** The props at a time (added to {@link Rope#props}): the room's furniture, and the two drinks. */
    public static void props(float t, List<Prop> out) {
        if (!on(t)) return;
        out.add(new Prop("mic", MIC, 180F, 0F, 0F, 1F));
        Band.props(t, out);
        Show.props(t, out);
        out.add(new Prop("table", TABLE, 0F, 0F, 0F, 1F));
        out.add(new Prop("table_long", TWILIGHT, 0F, 0F, 0F, 1F));
        out.add(new Prop("reserved", TWILIGHT.add(0, 18.0 / 16, 0), 0F, 0F, 0F, 0.4F));
        out.add(new Prop("booth", BOOTH, 0F, 0F, 0F, 1F));
        out.add(new Prop("bowl", BOWL, 0F, 0F, 0F, 1F));
        out.add(new Prop("buffet", BUFFET_AT, 0F, 0F, 0F, 1F));
        out.add(new Prop("bandonly", DOOR_BAND.add(0, 4.35, -0.08), 180F, 0F, 0F, 0.9F));
        for (Vec3 s : new Vec3[]{GIRL1, GIRL2, new Vec3(STOOL.x, Y, STOOL.z)}) out.add(new Prop("stool", new Vec3(s.x, Y, s.z + 0.1), 0F, 0F, 0F, 1F));
        // the arm wrestle about to start: the Enforcer's tankard on the table; Helvar's ledger at the bar's end (his tab)
        double fly = ramp(t, SLAM, SLAM + 16);
        out.add(new Prop("tankard", TABLE.add(-0.9, 12.0 / 16, 0.5).add(fly < 1 ? new Vec3(-0.8 * fly, 5.2 * fly * (1 - fly) - 0.75 * fly, -2.2 * fly) : new Vec3(-0.8, -0.65, -2.2)), (float) (300 * fly), (float) (90 * fly), 0F, 1F));
        out.add(new Prop("ledger", new Vec3(HELVAR_BAR.x, Y + 1, 570.55), 180F, 0F, 0F, 0.8F));
        // the limbo broom across the two Mutant Zombies' fists
        out.add(new Prop("broom", LIMBO_AT.add(0.2, 1.55, 0), 0F, 0F, 0F, 1F));
        // the Warden's earmuffs
        Act w = who("warden").act(t);
        out.add(new Prop("earmuffs", w.at().add(0, 2.55, 0), w.yaw(), 0F, 0F, 1F));
        // the bar: the two drinks, his lit by Ignis's fire, lifted, clinked, pushed along to Ignis
        if (t >= DRINKS - 6 && t < POWEROFF) {
            out.add(new Prop(t >= SOULFIRE ? "glass_blue" : "glass", glass(t), 0F, 0F, 0F, 1F));
            out.add(new Prop(t >= LIFT ? "glass_blue" : "glass", ignisGlass(t), 0F, 0F, 0F, 1F));
        }
    }

    // ------------------------------------------------------------------ him

    private static final Path PATH;
    private static final Vec3 LOVE_MARK = g(13.6, 569.8), WRESTLE = g(4.5, 571.2), FAN_MARK4 = g(9.6, 571.6), FAN_AT = f(9.6, 574.4);
    /** At the mic; aside for the introductions; behind the four at the backup mic; at the front of the stage in the dark; on the dance floor; in
     *  the corner of the picture. */
    private static final Vec3 AT_MIC = stage(13.5, 603.1), ASIDE = stage(26.0, 601.6), BACKUP_MARK = stage(22.8, 603.3), FRONT = stage(7.4, 601.1),
            FLOOR = g(11.4, 585.2), CORNER = stage(21.6, 601.8), KNOCK_MARK = g(22.4, 572.4), LIMBO_MARK = g(24.0, 591.4);
    /** His way through the room on the floor (the crowd keeps off it): the doors, the table, the bar. */
    private static final Vec3[] HIS_WAY = {g(13.6, 566.5), LOVE_MARK, FAN_MARK4, WRESTLE, FAN_MARK4, LOVE_MARK, g(16.0, 573.6), g(23.6, 573.6), STOOL};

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
        // along to the arm wrestle, greeting all the way; the two of them; the little one
        p = go(p.hold(GREET1 - 10), GREET1 + 12, g(12.0, 570.4), 20F, Ease.INOUT);
        p = go(p.hold(GREET2 - 38), GREET2 - 6, WRESTLE, 0F, Ease.INOUT);
        p = go(p.hold(GREET3 - 32), GREET3 - 6, FAN_MARK4, 0F, Ease.INOUT);
        p = turn(p.hold(MICCALL + 8), 0F, 8);
        // up over everyone's heads, a turn in the air, down at the mic, and round to face them all
        p = go(p.hold(WIDE4), WIDE4 + 20, g(9.8, 573.0).add(0, 4.2, 0), 0F, Ease.IN);
        p = go(p, WIDE4 + 52, g(13.2, 594.0).add(0, 6.4, 0), 90F, Ease.LINEAR);
        p = go(p, WIDE4 + 78, AT_MIC, 145F, Ease.OUT);
        p = turn(p, 180F, 7);
        // out of the light: theirs now
        p = turn(p.hold(CARD4 + 2), 150F, 10);
        p = turn(p.hold(ANN_NOT - 6), 180F, 8);
        p = go(p.hold(DIM + 2), DIM + 26, ASIDE, 150F, Ease.INOUT);
        // the song: chorus one at the bar, the limbo, his stool
        p = put(p, KNOCK - 24, KNOCK_MARK, 180F);
        p = put(p, LIMBO - 10, LIMBO_MARK, 0F);
        p = go(p.hold(LIMBO + 4), LIMBO + 24, LIMBO_MARK.add(0, -2.3, 0.6), 0F, Ease.IN);
        p = go(p, LIMBO + 52, g(24.0, 597.0).add(0, -2.3, 0), 0F, Ease.LINEAR);
        p = go(p, LIMBO + 66, g(24.0, 597.2), 180F, Ease.OUT);
        p = put(p, HOLA - 22, STOOL, 180F);
        // the girls (to his right, east), after them, slumped at the bar, to Ignis (left, west)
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
        // behind the four
        p = put(p, Ofrenda.beat(103.4), BACKUP_MARK, 180F);
        // the blackout: at the front of the stage, no mic, the loudest thing in the room; back behind them
        p = put(p, POWEROFF + 6, FRONT, 180F);
        p = put(p, RESUME, BACKUP_MARK, 180F);
        // down on the floor for the last of it: clapping along on his own, a tap on the shoulder, and he dances
        p = put(p, TAP - 40, FLOOR, 180F);
        p = turn(p.hold(TAP + 10), -90F, 10);
        // the picture
        PATH = put(p, FLASH4, CORNER, 176F);
    }

    public static Vec3 ghostAt(float t) {
        Vec3 at = PATH.at(t).add(0, 0.05 * Math.sin(t * 0.11), 0);
        // on the beat: behind the mic, and on the floor
        if (Show.playing(t) && (t >= Ofrenda.beat(103.4) && t < TAP - 40 || t >= TAP - 40 && t < FLASH4)) {
            double c = Beat.count(Show.sec(t)), k = t >= DANCE4 ? 1 : 0.55;
            at = at.add(t >= DANCE4 ? 0.5 * Math.sin(Math.PI * c / 2) : 0.12 * Math.sin(Math.PI * c), 0.16 * k * Math.abs(Math.sin(Math.PI * c)), 0);
        }
        return at;
    }

    public static float ghostYaw(float t) {
        // a turn under his own arm every other bar of the last chorus
        double spin = 0;
        if (t >= DANCE4 && t < LASTHIT) { double u = Beat.count(Show.sec(t)) / 8; spin = 360 * smooth((u - Math.floor(u)) * 3.2 - 1.1); }
        return PATH.yaw(t) + (float) spin;
    }

    /** Under the stage's edge while he goes beneath the floor at the limbo; about the room otherwise. */
    public static boolean ghostShown(float t) { return t < SONG || t >= KNOCK - 24 && (t < GOES + 16 || t >= Ofrenda.beat(103.4)); }

    // ------------------------------------------------------------------ the cast

    private static final List<Who> CAST = new ArrayList<>();
    /** The way the conga goes (built with the cast: {@link #buildConga}). */
    private static final List<Vec3> WAY = new ArrayList<>();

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
        double[] b = MobSizes.of(id, hx, hz, h);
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
    public static boolean drawn(Who w) { return CAST.contains(w); }

    /** Stands (sits) still at {@code at} facing {@code yaw}, the head on the room's focus. */
    private static Act still(Vec3 at, float yaw, float t) { return look(Act.still(at.add(0, bounce(at, t), 0), yaw, on(t)), t, 6.5); }

    /** How far off the floor the song has someone (blocks): on the foot-tap, each a little their own way, as hard as the song is. */
    private static double bounce(Vec3 at, float t) {
        if (t >= CLAPPING && t < RESUME) return 0.05 * (1 - Show.clapping(t));
        if (!Show.playing(t)) return 0;
        double s = Show.sec(t), lag = 0.04 * Math.sin(at.x * 7 + at.z * 3);
        return (0.05 + 0.17 * Band.heat(s) * Band.heat(s)) * Math.abs(Math.sin(Math.PI * Beat.count(s - lag)));
    }

    /** Along a path, its legs going by how fast. */
    private static Act along(Path p, float t, boolean shown) {
        Vec3 at = p.at(t);
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(at, p.yaw(t), 0F, 0F, shown, walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** What the room looks at: the mic stand on the stage (the cheer is for it), him at the clink; otherwise him when he is near. */
    private static Vec3 focus(Vec3 at, float t, double reach) {
        if (t >= ROOM && t < GREET1 || t >= ANN_OPEN - 40 && !(at.z < 574 && at.x > 16 && t < POWEROFF)) return t >= SCREECH && t < SAG + 10 ? Show.DWELLER.add(0, 1.5, 0) : MIC.add(0, 1.4, 0);
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1.2, 0);
        if (t >= WIDE4 && t < ANN_OPEN) return him;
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
            new Kind("alexsmobs:capuchin_monkey", "minecraft:fox", 0.33, 0.75), new Kind("legendary_monsters:beheaded_knight", "minecraft:skeleton", 0.75, 4.0)};

    /** Where Act IV's cameras stand and what they look at (client/OfrendaCamera.actFour, kept in step): the crowd keeps out of each line. */
    private static final Vec3[][] SIGHT = {{f(13.6, 574.2), f(13.6, 569.8)}, {new Vec3(10.5, Y + 3.6, 593.0), MIC}, {f(12.4, 575.0), f(12.0, 570.4)},
            {f(4.5, 577.6), f(4.5, 571.0)}, {f(10.8, 577.2), f(9.6, 571.6)}, {f(8.0, 578.2), f(4.5, 574.0)}, {f(8.4, 576.6), f(2.0, 568.6)},
            {f(24.0, 588.6), f(24.0, 597.0)}, {f(18.6, 588.4), f(24.0, 594.2)}, {f(-3.2, 577.0), f(-6.6, 574.2)}, {f(22.4, 575.6), f(22.4, 570.6)}, {f(-3.2, 591.6), f(-7.5, 591.0)}, {f(6.0, 599.4), f(22.5, 599.4)}, {f(14.5, 598.0), f(17.5, 598.0)}, {f(6.5, 597.6), f(9.5, 597.6)}, {f(3.4, 572.4), f(2.0, 568.6)}, {f(24.0, 599.2), f(24.0, 591.0)},
            {f(13.4, 577.6), f(13.4, 585.2)}, {f(8.0, 581.4), f(13.4, 585.2)}, {f(18.8, 581.4), f(13.4, 585.2)}};

    /** The girls' places in the line (behind the Lich) and when each steps in: as the line's own place reaches her stool. */
    private static final double[] GIRL_LAG = {4.8, 6.0};

    private static final Vec3[] IMPS = {f(1.2, 592.4), f(1.4, 596.6), f(-2.6, 598.0)};
    private static final Vec3[] KOBOLDS = {f(24.2, 588.3), f(25.4, 588.4), f(26.6, 588.3), f(-5.5, 569.4)};
    private static final Path IGNIS_P, ROADIE_P;

    /** Walks a list of points at a speed from {@code t}. */
    private static Path walk(Path p, double v, Vec3... to) {
        for (Vec3 q : to) p = p.walk(q, v);
        return p;
    }

    static {
        // Ignis: his back to the room at the bar's west end; along to the stool beside him
        IGNIS_P = Path.at(SHUT, IGNIS_END, 180F).hold(CLAP - 30).move(CLAP - 10, IGNIS_BY, 180F, Ease.INOUT);
        // the roadie on the stage
        ROADIE_P = Path.at(SHUT, new Vec3(13.5, Y + 2, 603.4), 180F);
        buildConga();

        // every boss at their own table, busy with someone (their gags are the song's cutaways: docs/FINALE.md §11)
        // the arm wrestle about to start: Helvar and the Enforcer squared up over the table, elbows down
        add("enforcer", "hadean_breathe:hadean_enforcer", "minecraft:vindicator", fit("hadean_breathe:hadean_enforcer", 3.2), 0.7, 0.7, 3.4, t -> {
            if (t >= FLASH4) return Act.still(Room.PHOTO.get("enforcer"), 180F, on(t));
            Act e = still(f(2.4, 574.0), -90F, t);
            // this way, that way, on the bass; and over he goes, table's edge and all
            double push = t >= Ofrenda.at(26) && t < SLAM ? Math.sin((t - Ofrenda.at(26)) * 0.33) : 0, over = OfrendaBlocking.Cam01.window(t, SLAM - 3, SLAM + 2, SLAM + 70, SLAM + 90);
            return lean(e, 18F - 10F * (float) over, (float) (9 * push + 46 * over));
        });
        add("helvar", "block_factorys_bosses:underworld_knight", "minecraft:wither_skeleton", fit("block_factorys_bosses:underworld_knight", 3.0), 0.45, 0.45, 2.6, t -> {
            if (t >= FLASH4) return Act.still(Room.PHOTO.get("helvar"), 180F, on(t));
            Act h = still(f(6.6, 574.0), 90F, t);
            double push = t >= Ofrenda.at(26) && t < SLAM ? Math.sin((t - Ofrenda.at(26)) * 0.33) : 0, up = OfrendaBlocking.Cam01.window(t, SLAM + 8, SLAM + 18, END, END + 1), down = OfrendaBlocking.Cam01.window(t, SLAM - 3, SLAM + 1, SLAM + 6, SLAM + 14);
            double talk = (t >= NOTED && t < NOTED + 29 || t >= AGAIN && t < AGAIN + 49 || t >= PAID && t < PAID + 34 || t >= GREET2 + 20 && t < GREET2 + 60) ? Math.sin(t * 0.9) : 0;
            h = lean(h, (float) (18 - 16 * up + 14 * down), (float) (9 * push * (1 - up)));
            // written down: his eyes on the page
            double page = OfrendaBlocking.Cam01.window(t, NOTED - 8, NOTED, NOTED + 26, NOTED + 40) + OfrendaBlocking.Cam01.window(t, PAID - 30, PAID - 22, PAID + 10, PAID + 24);
            return h.head(h.headYaw() * (float) (1 - page), (float) (h.headPitch() + 26 * page + 5 * talk));
        });
        // Ignis is posed by the scene itself (Show.ignis): this is only where he is, for the crowd, the camera and the marks
        add("ignis", "cataclysm:ignis", "minecraft:blaze", fit("cataclysm:ignis", 2.8), 0.75, 0.75, 3.3, t -> {
            if (t >= FLASH4) return Act.still(Room.PHOTO.get("ignis"), 180F, on(t));
            if (t >= TAP - 60) return moved(Act.still(Room.FLOOR2.add(1.15, 0, 0), 90F, on(t)), Room.FLOOR2.add(1.15 + 0.3 * Math.sin(Math.PI * Beat.count(Show.sec(t)) / 2), 0, 0));
            return along(IGNIS_P, t, on(t));
        });
        add("azazel", "netherman:azazel_human", "minecraft:evoker", fit("netherman:azazel_human", 3.2), 0.4, 0.4, 2.0, t -> still(f(23.0, 586.2), -90F, t));
        add("harbinger", "cataclysm:the_harbinger", "minecraft:iron_golem", fit("cataclysm:the_harbinger", 3.2), 1.0, 1.0, 3.0, t -> Act.still(f(-6.6, 574.2), 180F, on(t)).head(0F, t >= SMILE4 && t < FLASH4 ? (float) (4 + 5 * Math.sin(t * 0.8)) : 10F));
        // hide and seek, counting at the wall
        add("obliterator", "legendary_monsters:the_obliterator", "minecraft:iron_golem", fit("legendary_monsters:the_obliterator", 3.4), 0.7, 0.7, 3.0, t -> {
            // still counting; round he turns, in the dark, to nobody
            double round = t < POWEROFF ? 0 : smooth(ramp(t, READY + 6, READY + 40));
            return lean(Act.still(f(2.0, 568.6), 180F + 172F * (float) round, on(t)), 0F, 0F).head(0F, t >= READY && t < SCREECH - 12 ? (float) (4 * Math.sin(t * 0.7)) : 0F);
        });
        add("maledictus", "cataclysm:maledictus", "minecraft:stray", fit("cataclysm:maledictus", 3.0), 0.5, 0.5, 2.6, t -> lean(Act.still(f(-7.6, 578.5), 90F, on(t)), 24F, 0F));
        add("queen", "twilightforest:snow_queen", "minecraft:stray", 1F, 0.35, 0.35, 2.2, t -> still(f(-1.0, 582.2), 0F, t));
        add("naga", "twilightforest:naga", "minecraft:silverfish", fit("twilightforest:naga", 1.8), 0.8, 0.8, 1.6, t -> still(f(-6.4, 582.2), 0F, t));
        add("hydra", "twilightforest:hydra", "minecraft:ravager", fit("twilightforest:hydra", 3.0), 2.0, 2.0, 3.6, t -> still(f(-4.6, 587.2), 180F, t));
        add("urghast", "twilightforest:ur_ghast", "minecraft:ghast", fit("twilightforest:ur_ghast", 3.6), 2.0, 2.0, 4.0, t -> moved(still(f(-1.0, 587.2), 180F, t), new Vec3(-1.0, Y + 0.3 + 0.1 * Math.sin(t * 0.07), 587.2)));
        for (int i = 0; i < KOBOLDS.length; i++) {
            Vec3 at = KOBOLDS[i];
            add("tkobold" + i, "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> still(at, i2yaw(at, BOWL), t));
        }
        add("warlock", "eeeabsmobs:corpse_warlock", "minecraft:evoker", 1F, 0.45, 0.45, 2.2, t -> anim(still(f(-9.2, 591.0), -90F, t), "read", SHUT));
        add("chicken", "minecraft:chicken", "minecraft:chicken", 1F, 0.2, 0.2, 0.7, Room::chicken);
        add("monstrosity", "cataclysm:netherite_monstrosity", "minecraft:ravager", fit("cataclysm:netherite_monstrosity", 3.4), 1.6, 1.6, 3.6, t -> Act.still(MONSTROSITY, 90F, on(t)));
        for (int i = 0; i < IMPS.length; i++) {
            Vec3 at = IMPS[i];
            add("imp" + i, "realmrpg_demons:imp", "minecraft:vex", 1F, 0.3, 0.3, 1.0, t -> look(Act.still(at, OfrendaBlocking.yawTo(at, MONSTROSITY), on(t)), t, 5));
        }
        add("limboW", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 3.0), 0.9, 0.9, 3.2, t -> look(Act.still(f(20.6, 594.2), -90F, on(t)), t, 8));
        add("limboE", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 3.0), 0.9, 0.9, 3.2, t -> look(Act.still(f(27.4, 594.2), 90F, on(t)), t, 8));
        // Orion's conga, just starting: the two Haunted Knights and the Lich behind him
        add("orion", "legendary_monsters:posessed_paladin", "minecraft:vindicator", fit("legendary_monsters:posessed_paladin", 2.8), 0.45, 0.45, 2.4, t -> member(t, "orion", 0));
        add("knight1", "legendary_monsters:haunted_knight", "minecraft:skeleton", fit("legendary_monsters:haunted_knight", 2.4), 0.4, 0.4, 2.2, t -> member(t, "knight1", 1.2));
        add("knight2", "legendary_monsters:haunted_knight", "minecraft:skeleton", fit("legendary_monsters:haunted_knight", 2.4), 0.4, 0.4, 2.2, t -> member(t, "knight2", 2.4));
        add("lich", "twilightforest:lich", "minecraft:skeleton", 1F, 0.4, 0.4, 2.4, t -> member(t, "lich", 3.6));
        add("paimon", "groidcinematics:paimon", "minecraft:wither_skeleton", 1F, 0.5, 0.5, 2.4, t -> still(f(25.5, 587.6), 0F, t));
        add("scylla", "cataclysm:scylla", "minecraft:drowned", fit("cataclysm:scylla", 3.0), 0.45, 0.45, 2.6, t -> Act.still(f(30.2, 581.0), -90F, on(t)));
        add("leviathan", "cataclysm:the_leviathan", "minecraft:guardian", fit("cataclysm:the_leviathan", 1.8), 1.6, 4.5, 2.0, t -> anim(Act.still(LEVIATHAN, 90F, on(t)), "sleep", SHUT));
        add("warden", "minecraft:warden", "minecraft:warden", 1F, 0.45, 0.45, 2.9, t -> look(Act.still(f(32.6, 583.4), 90F, on(t)), t, 6));
        add("yeti", "block_factorys_bosses:yeti", "minecraft:polar_bear", fit("block_factorys_bosses:yeti", 3.2), 0.9, 0.9, 2.8, t -> Act.still(f(36.4, 568.8), 120F, on(t)));
        add("demonlord", "realmrpg_demons:ancient_demon_lord", "minecraft:ravager", fit("realmrpg_demons:ancient_demon_lord", 3.4), 0.7, 0.7, 3.6, t -> lean(Act.still(f(36.4, 574.0), -90F, on(t)), 34F, (float) (6 * Math.sin(t * 0.3))));
        // the fear ladder, at the foot of the stage: two skeletons shaking at the Mutant Skeleton, shaking at the Mutant Wither Skeleton
        add("skeleton1", "minecraft:skeleton", "minecraft:skeleton", 1F, 0.3, 0.3, 2.0, t -> shake(Act.still(f(-7.0, 601.4), 180F, on(t)), t, 1F));
        add("skeleton2", "minecraft:skeleton", "minecraft:skeleton", 1F, 0.3, 0.3, 2.0, t -> shake(Act.still(f(-7.0, 602.8), 180F, on(t)), t, 1.2F));
        add("mutantskel", "mutantmonsters:mutant_skeleton", "minecraft:skeleton", fit("mutantmonsters:mutant_skeleton", 3.0), 0.6, 0.6, 3.0, t -> shake(Act.still(f(-7.0, 604.8), 180F, on(t)), t, 0.7F));
        add("witherskel", "mutantmore:mutant_wither_skeleton", "minecraft:wither_skeleton", fit("mutantmore:mutant_wither_skeleton", 3.2), 0.7, 0.7, 3.4, t -> Act.still(f(-7.0, 607.2), 180F, on(t)));
        // the Papons: the roadie, the bartender, the muchachas (full size, skirts and marigolds, dry-eyed: the user, 2026-12-21)
        add("fan", "twilightforest:kobold", "minecraft:piglin", 1F, 0.3, 0.3, 1.1, t -> still(FAN_AT, 180F, t));
        // the horn section: Papon's own trumpets, on the stage's west side
        CAST.add(new Who("trumpet2", "papon:mariachi", "", 1F, 0.5, 0.45, 2.0, 2, t -> horn(4.0, 606.4, t)));
        papon("roadie", 2, 60, t -> anim(Act.still(ROADIE_P.at(t), 180F, on(t) && t < GREET2), t >= ROADIE - 4 && t < ROADIE + 40 ? "m_bow" : "m_idle", ROADIE - 4));
        papon("bartender", 0, 66, t -> anim(Act.still(new Vec3(25.2, Y + 0.5, 568.5), 0F, on(t)), "m_tend", SHUT));
        papon("girl1", 3, 100, t -> girl(0, t));
        papon("girl2", 3, 100, t -> girl(1, t));
        crowd();
    }

    /** Everyone's place in the Harbinger's picture. */
    private static final java.util.Map<String, Vec3> PHOTO = java.util.Map.of("enforcer", new Vec3(5.4, Y + 2, 602.6), "helvar", new Vec3(2.9, Y + 2, 602.6), "ignis", new Vec3(18.9, Y + 2, 605.6),
            "girl1", new Vec3(11.4, Y + 2, 601.4), "girl2", new Vec3(15.6, Y + 2, 601.4));

    /** The middle of the dance floor for the last chorus: his side of it and Ignis's. */
    private static final Vec3 FLOOR2 = f(17.3, 585.6);

    /** The roast, off its dish as the Warlock reads: up, down off the table's end, and away between everybody's legs. */
    private static Act chicken(float t) {
        Vec3 dish = new Vec3(-7.5, Y + 0.9, 591.0);
        if (t < CHICKEN) return Act.still(dish, 90F, on(t));
        double up = ramp(t, CHICKEN, CHICKEN + 14), run = Math.max(0, t - CHICKEN - 26) * 0.2;
        Vec3 land = f(-5.0, 589.6);
        if (t < CHICKEN + 14) return Act.still(dish.add(0, 0.9 * up, 0), 90F + 360F * (float) up, true);
        double drop = Math.min(1, (t - CHICKEN - 14) / 12.0);
        Vec3 at = run > 0 ? land.add(run, 0, 0.35 * Math.sin(run * 1.7)) : dish.add(0, 0.9, 0).lerp(land, drop).add(0, 1.2 * drop * (1 - drop), 0);
        return new Act(at, -90F, 0F, 0F, on(t) && run < 14, "walk", CHICKEN, run > 0 ? 0.2F : 0F, 0F, 0F, 1F, 0F);
    }

    private static float i2yaw(Vec3 from, Vec3 to) { return OfrendaBlocking.yawTo(from, to); }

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

    /** Clear of his way (and the trumpeter's jog, the conga's) by this much plus the body. */
    private static double clearOf(Vec3 p, Vec3[] way) {
        double d = 1e9;
        for (int i = 1; i < way.length; i++) d = Math.min(d, toSegment(p, way[i - 1], way[i]));
        return d;
    }

    /** Free floor: in the room, off the bar, the stage, backstage, the fireplace and the furniture. */
    private static boolean floor(double x, double z, double r) {
        if (x - r < -9.4 || x + r > 36.6 || z - r < 567.4 || z + r > 599.2) return false;
        if (z - r < 573.2 && x + r > 17.0) return false;                         // the bar and the stools in front of it
        if (x + r > 30.4 && z + r > 589.4) return false;                         // backstage
        if (x - r < -6.8 && z + r > 575.0 && z - r < 581.4) return false;        // the hearth
        double[][] boxes = {{2.6, 572.4, 6.4, 575.6}, {-9.4, 566.0, -3.8, 570.2}, {-7.4, 583.2, 0.4, 585.8}, {-9.4, 588.8, -5.6, 593.2},
                {31.6, 577.8, 37.0, 584.4}, {23.8, 584.4, 27.2, 587.8}, {9.2, 583.2, 17.4, 587.4}};
        for (double[] b : boxes) if (x + r > b[0] && x - r < b[2] && z + r > b[1] && z - r < b[3]) return false;
        return true;
    }

    private record Spot(Vec3 at, double r) {}

    /** Packs the floor: a jittered grid, each spot kept if the floor is free there, away from everyone already standing, off every way
     *  someone walks (his, the trumpeter's jog, the conga's) and every camera's line of sight. */
    private static void crowd() {
        List<Spot> taken = new ArrayList<>();
        for (Who w : CAST) {
            Act a = w.act(ROADIE);
            if (!a.shown()) continue;
            double[] off = MobSizes.offset(w.id(), a.yaw(), w.scale() * a.size());      // where its drawn body is
            taken.add(new Spot(a.at().add(off[0], 0, off[1]), Math.max(w.hx(), w.hz()) * w.scale() * a.size()));
        }
        Vec3[] run = {f(-5.0, 589.6), f(3.0, 589.6)};
        Vec3[] conga = WAY.toArray(new Vec3[0]);
        int n = 0;
        for (double z = 568.4; z < 599; z += 1.55)
            for (double x = -8.6; x < 36.4; x += 1.55, n++) {
                Kind k = KINDS[(int) (rnd(n, 1) * KINDS.length)];
                Vec3 p = f(x + (rnd(n, 2) - 0.5) * 0.7, z + (rnd(n, 3) - 0.5) * 0.7);
                double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
                double r = Math.max(b[0], b[1]);
                // the pit before the stage: nobody the back rows cannot see over
                if (p.z > 587 && b[2] > 2.5) continue;
                if (!floor(p.x, p.z, r) || rnd(n, 4) < 0.12) continue;
                if (clearOf(p, HIS_WAY) < r + 1.5 || clearOf(p, run) < r + 0.45 || clearOf(p, conga) < r + 1.1) continue;
                boolean ok = true;
                for (Vec3[] line : SIGHT) if (clearOf(p, line) < r + 0.8) { ok = false; break; }
                // bodies are boxes: kept apart along both axes, not only by distance
                for (Spot s : taken) if (ok && Math.max(Math.abs(s.at.x - p.x), Math.abs(s.at.z - p.z)) < r + s.r + 0.3) ok = false;
                if (!ok) continue;
                taken.add(new Spot(p, r));
                extra(CROWD.size(), k, p);
            }
    }

    /** One of the crowd: turned to whoever is nearest (talking), some dancing on the spot, looking at him as he goes by. */
    private static void extra(int i, Kind k, Vec3 at) {
        String name = "crowd" + i;
        CROWD.add(name);
        boolean dancer = rnd(i, 5) < 0.4;
        float yaw = (float) (rnd(i, 6) * 360 - 180);
        double phase = rnd(i, 7) * Math.PI * 2, rate = 0.25 + 0.1 * rnd(i, 8);
        double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
        CAST.add(new Who(name, k.id, k.fallback, 1F, b[0], b[1], b[2], 0, t -> {
            // the show: everyone turned to the stage, and on the foot-tap
            double turn = smooth(ramp(t, (float) (ANN_OPEN - 46 + 14 * rnd(i, 9)), (float) (ANN_OPEN - 28 + 14 * rnd(i, 9))));
            float front = OfrendaBlocking.yawTo(at, MIC) + (float) (14 * rnd(i, 10) - 7);
            if (turn > 0) {
                boolean go = Show.playing(t);
                double c = go ? Beat.count(Show.sec(t)) : 0, side = go ? Math.sin(Math.PI * c + phase * 0.12) * Band.heat(Show.sec(t)) : 0;
                return look(new Act(at.add(0, bounce(at, t) * (0.7 + 0.6 * rnd(i, 11)), 0), Mth.rotLerp((float) turn, yaw, front), 0F, 0F, on(t), go ? "walk" : "", SHUT, go && dancer ? 0.05F : 0F, 0F, (float) (6 * side), 1F, 0F), t, 4.5);
            }
            Act a = Act.still(at, yaw, on(t));
            if (!dancer) return look(a, t, 4.5);
            // on the spot: a bob, a sway, the legs going
            double s = Math.sin(t * rate + phase);
            a = new Act(at.add(0, 0.05 * Math.abs(s), 0), yaw + (float) (12 * s), 0F, 0F, on(t), "walk", SHUT, 0.05F, 0F, (float) (5 * s), 1F, 0F);
            return look(a, t, 4.5);
        }));
    }

    // ------------------------------------------------------------------ the conga (Orion's: round the dance floor, out past the bar)

    /** The way the conga goes: a lap first (for those behind the head), laps of the dance floor, out round the room past the bar (it takes
     *  the girls at TAKEN), back, more laps. */
    private static double[] cum;
    private static double speed, startS;
    private static final double EX = 6.6, EZ = 3.4;

    private static Vec3 ellipse(double th) { return f(13.4 + EX * Math.cos(th), 585.2 + EZ * Math.sin(th)); }

    private static void lap(double from, int n) {
        for (int i = 0; i < n * 48; i++) WAY.add(ellipse(from - i * Math.PI * 2 / 48));
    }

    private static void buildConga() {
        double depart = -Math.acos(4.0 / EX);
        lap(depart, 1);
        int before = WAY.size();
        List<Vec3> out = List.of(f(17.4, 580.0), f(17.4, 576.0), f(18.4, 573.9), f(27.0, 573.9));
        double perim = 0;
        for (int i = 0; i < 48; i++) perim += ellipse(depart - i * Math.PI / 24).distanceTo(ellipse(depart - (i + 1) * Math.PI / 24));
        double toGirls = ellipse(depart).distanceTo(out.get(0));
        for (int i = 1; i < out.size(); i++) toGirls += out.get(i - 1).distanceTo(out.get(i));
        // the laps before it leaves the floor: as many as keep it near 0.11 a tick
        int laps = Math.max(1, (int) Math.round((0.11 * danced(TAKEN) - toGirls) / perim));
        lap(depart, laps);
        WAY.add(ellipse(depart));
        WAY.addAll(out);
        int girls = WAY.size() - 1;
        WAY.addAll(List.of(f(28.6, 574.8), f(28.6, 580.0), f(21.6, 580.6), f(20.4, 583.0)));
        lap(0, 16);
        cum = new double[WAY.size()];
        for (int i = 1; i < WAY.size(); i++) cum[i] = cum[i - 1] + WAY.get(i - 1).distanceTo(WAY.get(i));
        startS = cum[before];
        speed = (cum[girls] - startS) / danced(TAKEN);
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
    private static double head(float t) { return startS + speed * danced(t); }

    /** How long the line has been going round: it stops for the announcement and for the blackout. */
    private static double danced(float t) {
        double d = Math.min(t, ANN_OPEN - 30) - SHUT;
        if (t > SONG) d += Math.min(t, POWEROFF + 8) - SONG;
        if (t > RESUME) d += t - RESUME;
        return d;
    }

    private static boolean dancing(float t) { return t < ANN_OPEN - 30 || t > SONG && t < POWEROFF + 8 || t > RESUME; }

    /** One of the conga, {@code lag} blocks behind Orion, on the way from the start (the girls join it at TAKEN). */
    private static Act member(float t, String name, double lag) {
        double s = head(t) - lag;
        Vec3 p = way(s), q = way(s + 0.3);
        float yaw = OfrendaBlocking.yawTo(way(s - 0.3), q);
        Act a = new Act(p, yaw, 0F, 0F, on(t), dancing(t) ? "walk" : "", SHUT, dancing(t) ? (float) speed : 0F, 0F, dancing(t) ? (float) (6 * Math.sin(t * 0.33 + lag)) : 0F, 1F, 0F);
        return name.startsWith("girl") ? anim(a, "m_conga", TAKEN - 10) : look(a, t, 4);
    }

    private static float joins(int i) { return TAKEN + (float) (GIRL_LAG[i] / speed); }

    // ------------------------------------------------------------------ the rest of them

    private static Act shake(Act a, float t, float k) { return lean(a, 0F, (float) (3 * k * Math.sin(t * 2.1 * k))); }

    /** The girls: on their stools, chatting; turned to him; a look at each other, the pat; off with Orion into the conga. */
    private static Act girl(int i, float t) {
        Vec3 seat = i == 0 ? GIRL1 : GIRL2;
        if (t >= FLASH4) return anim(Act.still(Room.PHOTO.get("girl" + (i + 1)), 180F, on(t)), "m_pity", FLASH4 - 6);
        if (t >= TAP - 60) return floorGirl(i, t);
        float join = joins(i);
        if (t >= join - 20) {
            // off the stool and into the line where Orion took her: the line's place at her stool, then on with it
            Act m = member(Math.max(t, join), "girl" + (i + 1), GIRL_LAG[i]);
            double in = smooth(ramp(t, join - 20, join));
            return new Act(seat.lerp(m.at(), in), Mth.rotLerp((float) in, 180F, m.yaw()), 0F, 0F, on(t), t >= join ? m.anim() : "m_perch",
                    t >= join ? join : SHUT, m.walk(), 0F, (float) (m.roll() * in), 1F, 0F);
        }
        Act a = Act.still(seat, 180F, on(t));
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(seat, him) - 180F);
        double turned = OfrendaBlocking.Cam01.window(t, HOLA + 20, HOLA + 30, TAKEN - 14, TAKEN - 8);
        double each = OfrendaBlocking.Cam01.window(t, PAT_HAND - 30, PAT_HAND - 24, PAT_HAND - 12, PAT_HAND - 6);
        // before him: turned to each other, chatting
        double chat = 1 - smooth(ramp(t, HOLA - 10, HOLA + 10));
        a = a.head((float) (-Mth.clamp(to, -70, 70) * turned + (i == 0 ? -50 : 50) * Math.max(each, chat)), 0F);
        return anim(a, i == 0 && t >= PAT_HAND - 6 && t < PAT_HAND + 30 ? "m_pity" : "m_perch", i == 0 && t >= PAT_HAND - 6 ? PAT_HAND - 6 : SHUT);
    }

    /** Out of the line and back for him: a tap on his shoulder, a hand held out; the last chorus with him, her sister's with Ignis. */
    private static Act floorGirl(int i, float t) {
        double c = Beat.count(Show.sec(t)), in = smooth(ramp(t, TAP - 36, TAP - 4));
        if (i == 1) {
            Vec3 at = Room.FLOOR2.add(-1.05 + 0.3 * Math.sin(Math.PI * c / 2), 0.1 * Math.abs(Math.sin(Math.PI * c)), 0);
            return anim(new Act(at, -90F, 0F, 0F, on(t), "", 0F, 0F, 0F, (float) (8 * Math.sin(Math.PI * c)), 1F, 0F), "m_conga", TAP - 60);
        }
        // to his left hand side, from behind
        Vec3 at = f(13.6, 588.0).lerp(f(13.35, 585.2), in);
        if (t < DANCE4) return anim(new Act(at, (float) Mth.lerp(in, 170, 90), 0F, 0F, on(t), "", 0F, in > 0 && in < 1 ? 0.1F : 0F, 0F, 0F, 1F, 0F), t < TAP - 4 ? "m_walk" : "m_pity", t < TAP - 4 ? TAP - 60 : TAP - 4);
        return anim(new Act(at.add(0.5 * Math.sin(Math.PI * c / 2), 0.1 * Math.abs(Math.sin(Math.PI * c)), 0), 90F, 0F, 0F, on(t), "", 0F, 0F, 0F, (float) (9 * Math.sin(Math.PI * c)), 1F, 0F), "m_conga", DANCE4);
    }

    /** One of the horn section: resting, up on every horn line of the record. */
    private static Act horn(double x, double z, float t) {
        boolean blow = Show.playing(t) && Beat.horns(Show.sec(t)) > 0.12F || t >= LASTHIT && t < LASTHIT + 30;
        double s = Show.sec(t), up = Show.playing(t) ? 0.09 * Math.abs(Math.sin(Math.PI * Beat.count(s))) : 0;
        Act a = Act.still(new Vec3(x, Y + 2 + up, z), 180F, t >= ANN_MEX - 6 && t < END);
        return new Act(a.at(), a.yaw(), 0F, 0F, a.shown(), blow ? "play" : Show.playing(t) || t >= LASTHIT ? "hyped" : "", 0F, 0F, 0F, Show.playing(t) ? (float) (5 * Math.sin(Math.PI * Beat.count(s))) : 0F, 1F, 0F);
    }

    /** The trumpeter, inside (Rope's from SHUT on): at the mic calling for him, the card handed over, then with the horns. */
    static Act trumpeter(float t) {
        Vec3 by = new Vec3(13.6, Y + 2, 603.0), side = new Vec3(11.2, Y + 2, 603.6);
        if (t < MICCALL - 20) return Act.still(side, 180F, false);
        if (t < ANN_MEX - 6) {
            double off = smooth(ramp(t, WIDE4 + 10, WIDE4 + 34));
            Vec3 at = by.lerp(side, off);
            double in = OfrendaBlocking.Cam01.window(t, CARD4 - 6, CARD4 + 6, CARD4 + 22, CARD4 + 34);
            Act a = Act.still(at.add(0.35 * in, 0, 0), 180F - 70F * (float) in, on(t));
            return anim(a, t < MICCALL + 50 ? "wave" : "", t < MICCALL + 50 ? MICCALL - 2 : WIDE4);
        }
        return horn(2.3, 606.2, t);
    }

    // ------------------------------------------------------------------ his eyes

    private static Vec3 at(String name, float t, double up) {
        Who w = Rope.who(name);
        Act a = w.act(t);
        return a.at().add(0, w.h() * w.scale() * a.size() * up, 0);
    }

    /** Where he looks (OfrendaFace): the mic, whoever he greets, the room, the card, the four, the girls, Ignis. */
    static Vec3 eyes(float t, Vec3 camera) {
        if (t >= ROADIE && t < GREET1 - 8) return MIC.add(0, 1.2, 0);
        if (t >= GREET1 - 8 && t < GREET2 - 30) return f(11.0 + 5 * Math.sin(t * 0.09), 578.0).add(0, 1.6, 0);
        if (t >= GREET2 - 30 && t < GREET3 - 28) return at(t < GREET2 + 18 ? "helvar" : t < GREET2 + 42 ? "enforcer" : "helvar", t, 0.85);
        if (t >= GREET3 - 28 && t < MICCALL + 6) return FAN_AT.add(0, 0.8, 0);
        if (t >= MICCALL + 6 && t < WIDE4 + 70) return MIC.add(0, 1.2, 0);
        if (t >= CARD4 && t < ANN_NOT - 4) return OfrendaBlocking.ghost(t).local(1.05, 0.42, 1.12);
        if (t >= ANN_NOT + 20 && t < ANN_FOUR - 4) return OfrendaBlocking.ghost(t).local(1.05, 0.42, 1.12);
        if (t >= ANN_OPEN && t < DIM) return new Vec3(13.5 + 7 * Math.sin(t * 0.05), Y + 1.6, 590);
        if (t >= DIM && t < SONG) return t >= ANN_MELVIN ? MIC.add(0, 1.4, 0.8) : t >= ANN_BLIND ? Band.feet(Band.P.BLIND, IN_BLIND).add(0, 1.4, 0) : t >= ANN_ZERO ? Band.feet(Band.P.ZERO, IN_ZERO).add(0, 1.4, 0) : Band.KIT.add(0, 1.6, 0);
        if (t >= KNOCK - 24 && t < KNOCK + 60) return new Vec3(22.4, Y + 1.0, 570.6);
        if (t >= HOLA - 24 && t < TAKEN + 30) return at(t < TAKEN ? "girl1" : "orion", t, 0.8);
        if (t >= TAKEN + 30 && t < CLAP) return HIS_SPOT.add(0, -0.2, 0);
        if (t >= DRINKS - 4 && t < LIFT) return HIS_SPOT.add(0, 0.2, 0);
        if (t >= NOTABLE - 24 && t < NOTABLE) return hand(t).add(0, 0.2, 0);
        if (t >= CLAP && t < GOES) return Show.ignisHead(t);
        if (t >= GOES && t < GOES + 20) return MIC;
        if (t >= SCREECH && t < CLAPNOW - 6) return Show.DWELLER.add(0, 1.6, 0);
        if (t >= TAP && t < LASTHIT) return at("girl1", t, 0.75);
        return camera;
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
}
