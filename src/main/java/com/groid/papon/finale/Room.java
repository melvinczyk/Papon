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
            MONSTROSITY = f(-1.0, 594.5), LIMBO_AT = f(13.0, 595.0), BOWL = f(25.5, 586.0), LEVIATHAN = f(34.6, 581.0),
            MIC = new Vec3(13.5, Y + 2, 601.6), DOOR_BAND = f(34.9, 590.0);
    /** The bar: his stool, the girls', Ignis's (first at the bar's west end, then beside him), Helvar's (the east end, his tab). */
    public static final Vec3 STOOL = g(25.3, 572.3), GIRL1 = new Vec3(27.0, Y + 0.56, 571.7), GIRL2 = new Vec3(28.3, Y + 0.56, 571.7),
            IGNIS_END = f(19.4, 572.4), IGNIS_BY = f(22.9, 572.4), HELVAR_BAR = f(32.6, 572.0);
    /** On the counter in front of him, in front of Ignis. */
    public static final Vec3 HIS_SPOT = new Vec3(25.25, Y + 1, 570.55), IGNIS_SPOT = new Vec3(23.7, Y + 1, 570.55);

    /** Where Ignis's fire holds his glass up. */
    private static final Vec3 IGNIS_GLASS = new Vec3(23.5, Y + 1.55, 570.75);

    /** Papon's drink: slid along the bar to him, in his left hand (Ignis's side) from the lift until it is drunk, back on the bar, and at "Hold my
     *  drink." pushed along to Ignis. */
    static Vec3 glass(float t) {
        double lift = smooth(ramp(t, LIFT - 4, LIFT + 6)) * (1 - smooth(ramp(t, CLINK + 22, CLINK + 30)));
        Vec3 at = HIS_SPOT.add(1.2 * (1 - smooth(ramp(t, DRINKS - 6, DRINKS + 4))), 0, 0);
        if (lift > 0) at = at.lerp(hand(t), lift);
        return at.lerp(IGNIS_SPOT.add(0.45, 0, 0), smooth(ramp(t, HOLDDRINK + 2, HOLDDRINK + 10)));
    }

    /** Ignis's: a sword in one hand and a shield on the other arm, so his own soul fire holds it, over the bar between them, and to the clink. */
    static Vec3 ignisGlass(float t) {
        double up = smooth(ramp(t, LIFT + 4, LIFT + 14)) * (1 - smooth(ramp(t, CLINK + 26, CLINK + 38)));
        Vec3 at = IGNIS_SPOT.add(1.2 * (1 - smooth(ramp(t, DRINKS - 6, DRINKS + 4))), 0, 0).lerp(IGNIS_GLASS.add(0, 0.04 * Math.sin(t * 0.13), 0), up);
        double clink = OfrendaBlocking.Cam01.window(t, CLINK - 8, CLINK, CLINK + 5, CLINK + 14);
        return clink > 0 ? at.lerp(glass(t).add(-0.2, 0.03, -0.1), clink) : at;
    }

    /** The end of his left fist (HeldAt, blended from clip to clip as GeckoLib does), where he holds his glass. */
    private static Vec3 hand(float t) {
        OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t), next = OfrendaBlocking.ghost(t + BLEND);
        double[] a = HeldAt.at(p.clip(), t - p.clipFrom()), b = next.clip().equals(p.clip()) ? null : HeldAt.at(next.clip(), 0);
        if (a == null) a = b != null ? b : HeldAt.at("g_clink", CLINK + 30 - LAUGH);
        Vec3 at = p.local(a[0], a[1], a[2]);
        return b == null ? at : at.lerp(p.local(b[0], b[1], b[2]), ramp(t, next.clipFrom() - BLEND, next.clipFrom()));
    }

    /** The props at a time (added to {@link Rope#props}): the room's furniture, and the two drinks. */
    public static void props(float t, List<Prop> out) {
        if (!on(t)) return;
        out.add(new Prop("mic", MIC, 180F, 0F, 0F, 1F));
        out.add(new Prop("table", TABLE, 0F, 0F, 0F, 1F));
        out.add(new Prop("table_long", TWILIGHT, 0F, 0F, 0F, 1F));
        out.add(new Prop("reserved", TWILIGHT.add(0, 18.0 / 16, 0), 0F, 0F, 0F, 0.4F));
        out.add(new Prop("booth", BOOTH, 0F, 0F, 0F, 1F));
        out.add(new Prop("bowl", BOWL, 0F, 0F, 0F, 1F));
        out.add(new Prop("buffet", BUFFET_AT, 0F, 0F, 0F, 1F));
        out.add(new Prop("bandonly", DOOR_BAND.add(0, 4.35, -0.08), 180F, 0F, 0F, 0.9F));
        for (Vec3 s : new Vec3[]{GIRL1, GIRL2, new Vec3(STOOL.x, Y, STOOL.z)}) out.add(new Prop("stool", new Vec3(s.x, Y, s.z + 0.1), 0F, 0F, 0F, 1F));
        // the arm wrestle about to start: the Enforcer's tankard on the table; Helvar's ledger at the bar's end (his tab)
        out.add(new Prop("tankard", TABLE.add(-0.9, 12.0 / 16, 0.5), 0F, 0F, 0F, 1F));
        out.add(new Prop("ledger", new Vec3(HELVAR_BAR.x, Y + 1, 570.55), 180F, 0F, 0F, 0.8F));
        // the limbo broom across the two Mutant Zombies' fists, waiting for the song
        out.add(new Prop("broom", LIMBO_AT.add(0.2, 1.55, 0), 0F, 0F, 0F, 1F));
        // the Warden's earmuffs
        Act w = who("warden").act(t);
        out.add(new Prop("earmuffs", w.at().add(0, 2.55, 0), w.yaw(), 0F, 0F, 1F));
        // the bar: the two drinks, his lit by Ignis's fire, lifted, clinked, pushed along to Ignis
        if (t >= DRINKS - 6) {
            out.add(new Prop(t >= SOULFIRE ? "glass_blue" : "glass", glass(t), 0F, 0F, 0F, 1F));
            out.add(new Prop(t >= LIFT ? "glass_blue" : "glass", ignisGlass(t), 0F, 0F, 0F, 1F));
        }
    }

    // ------------------------------------------------------------------ him

    private static final Path PATH;
    private static final Vec3 LOVE_MARK = g(13.6, 569.8), CRUSH1 = g(16.0, 573.6), CRUSH2 = g(23.6, 573.6), BACKSTAGE = g(34.9, 591.8);
    /** His way through the room: the door, his mark, along the crush to the bar, and out to the BAND ONLY door (the crowd keeps off it). */
    private static final Vec3[] HIS_WAY = {g(13.6, 566.5), LOVE_MARK, CRUSH1, CRUSH2, STOOL, g(26.8, 573.8), g(28.6, 576.0), g(28.6, 587.0),
            g(30.6, 588.6), g(34.9, 588.8), BACKSTAGE};

    /** Moved on to {@code at} by {@code t}, turned the short way round to {@code yaw}. */
    private static Path go(Path p, float t, Vec3 at, float yaw, Ease e) { return p.move(t, at, p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), e); }

    private static Path turn(Path p, float yaw, float ticks) { return p.turnTo(p.lastYaw() + Mth.wrapDegrees(yaw - p.lastYaw()), ticks); }

    private static float yaw(Vec3 from, Vec3 to) { return OfrendaBlocking.yawTo(from, to); }

    static {
        Path p = Path.at(SHUT, new Vec3(13.6, Y + HOV, 568.0), 0F).hold(ROOM);
        p = go(p, LOVE - 2, LOVE_MARK, 0F, Ease.INOUT);
        // the trumpeter's pat on the shoulder (to his right), a look after him
        p = turn(p.hold(T_PAT - 4), 45F, 8);
        p = turn(p.hold(T_PAT + 24), 0F, 12);
        // through the crush to the bar, working the room as he goes (the crane: WIDE4)
        p = go(p.hold(WIDE4 + 6), WIDE4 + 34, CRUSH1, yaw(LOVE_MARK, CRUSH1), Ease.IN);
        p = go(p, BAR - 20, CRUSH2, -90F, Ease.LINEAR);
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
        p = turn(p.hold(CLINK + 24), 180F, 12);
        // the door, the look at each other, and off he goes backstage
        p = turn(p.hold(BANDONLY + 4), yaw(STOOL, DOOR_BAND), 14);
        p = turn(p.hold(BANDONLY + 19), 130F, 8);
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

    public static Vec3 ghostAt(float t) { return PATH.at(t).add(0, 0.05 * Math.sin(t * 0.11), 0); }

    public static float ghostYaw(float t) { return PATH.yaw(t); }

    /** Through the BAND ONLY door, gone. */
    public static boolean ghostShown(float t) { return t < GOES + 110; }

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
    private static Act still(Vec3 at, float yaw, float t) { return look(Act.still(at, yaw, on(t)), t, 6.5); }

    /** Along a path, its legs going by how fast. */
    private static Act along(Path p, float t, boolean shown) {
        Vec3 at = p.at(t);
        double walk = p.at(t + 0.5F).distanceTo(p.at(t - 0.5F));
        return new Act(at, p.yaw(t), 0F, 0F, shown, walk > 0.02 ? "walk" : "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** What the room looks at: the mic stand on the stage (the cheer is for it), him at the clink; otherwise him when he is near. */
    private static Vec3 focus(Vec3 at, float t, double reach) {
        if (t >= ROOM && t < WIDE4) return MIC.add(0, 1, 0);
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1.2, 0);
        if (t >= CLINK && t < CLINK + 40 && at.distanceTo(him) < 14) return him;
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
    private static final Vec3[][] SIGHT = {{f(13.6, 574.2), f(13.6, 569.8)}, {new Vec3(10.5, Y + 3.6, 593.0), MIC}, {f(13.0, 574.0), f(13.0, 569.6)},
            {f(21.5, 579.5), f(16.0, 573.6)}, {f(21.5, 579.5), f(23.6, 573.6)}, {f(25.8, 584.4), f(28.6, 576.0)}, {f(25.8, 584.4), f(28.6, 587.0)}, {f(25.8, 584.4), f(34.9, 588.8)}};

    /** The girls' places in the line (behind the Lich) and when each steps in: as the line's own place reaches her stool. */
    private static final double[] GIRL_LAG = {4.8, 6.0};

    private static final Vec3[] IMPS = {f(1.2, 592.4), f(1.4, 596.6), f(-2.6, 598.0)};
    private static final Vec3[] KOBOLDS = {f(24.2, 588.3), f(25.4, 588.4), f(26.6, 588.3), f(-5.5, 569.4)};
    private static final Path TRUMPET, IGNIS_P, ROADIE_P;

    /** Walks a list of points at a speed from {@code t}. */
    private static Path walk(Path p, double v, Vec3... to) {
        for (Vec3 q : to) p = p.walk(q, v);
        return p;
    }

    static {
        // the trumpeter: inside with him, the pat, jogging off backstage
        Path tr = Path.at(SHUT, f(12.6, 568.2), 0F).hold(ROADIE).move(T_PAT - 6, f(12.4, 569.4), 0F, Ease.INOUT);
        TRUMPET = walk(tr.hold(T_PAT + 8), 0.26, f(11.0, 571.6), f(10.0, 576.0), f(14.0, 582.4), f(27.0, 582.4), f(28.6, 588.6), f(34.9, 589.9), f(34.9, 592.0));
        // Ignis: his back to the room at the bar's west end; along to the stool beside him
        IGNIS_P = Path.at(SHUT, IGNIS_END, 180F).hold(CLAP - 24).move(CLAP - 4, IGNIS_BY, 180F, Ease.INOUT);
        // the roadie on the stage
        ROADIE_P = Path.at(SHUT, new Vec3(13.5, Y + 2, 603.4), 180F);
        buildConga();

        // every boss at their own table, busy with someone (their gags are the song's cutaways: docs/FINALE.md §11)
        // the arm wrestle about to start: Helvar and the Enforcer squared up over the table, elbows down
        add("enforcer", "hadean_breathe:hadean_enforcer", "minecraft:vindicator", fit("hadean_breathe:hadean_enforcer", 3.2), 0.7, 0.7, 3.4, t -> {
            Act e = still(f(2.4, 574.0), -90F, t);
            return anim(lean(e, 18F, 0F), t >= CLINK - 4 && t < CLINK + 40 ? "roar" : "", CLINK - 4);
        });
        add("helvar", "block_factorys_bosses:underworld_knight", "minecraft:wither_skeleton", fit("block_factorys_bosses:underworld_knight", 3.0), 0.45, 0.45, 2.6, t -> lean(still(f(6.6, 574.0), 90F, t), 18F, 0F));
        add("ignis", "cataclysm:ignis", "minecraft:blaze", fit("cataclysm:ignis", 2.8), 0.75, 0.75, 3.3, t -> {
            Act i = along(IGNIS_P, t, on(t));
            // his back to the room; turned to him from the clap
            Vec3 him = OfrendaBlocking.ghost(t).at();
            float to = Mth.wrapDegrees(OfrendaBlocking.yawTo(i.at(), him) - i.yaw());
            double turned = OfrendaBlocking.Cam01.window(t, CLAP - 2, CLAP + 6, BANDONLY, BANDONLY + 6) + OfrendaBlocking.Cam01.window(t, BANDONLY + 30, BANDONLY + 36, END, END + 1);
            double laugh = OfrendaBlocking.Cam01.window(t, LAUGH, LAUGH + 4, CLINK - 4, CLINK);
            i = i.head((float) (-Mth.clamp(to, -70, 70) * turned), (float) (-25 * laugh));
            if (t >= BANDONLY + 4 && t < BANDONLY + 30) i = i.head(-Mth.clamp(Mth.wrapDegrees(OfrendaBlocking.yawTo(i.at(), DOOR_BAND) - i.yaw()), -80F, 80F), 0F);
            return anim(i, t >= LAUGH && t < CLINK ? "laugh" : "", LAUGH);
        });
        add("azazel", "netherman:azazel_human", "minecraft:evoker", fit("netherman:azazel_human", 3.2), 0.4, 0.4, 2.0, t -> still(f(23.0, 586.2), -90F, t));
        add("harbinger", "cataclysm:the_harbinger", "minecraft:iron_golem", fit("cataclysm:the_harbinger", 3.2), 1.0, 1.0, 3.0, t -> Act.still(f(-6.6, 574.2), 180F, on(t)).head(0F, 10F));
        // hide and seek, counting at the wall
        add("obliterator", "legendary_monsters:the_obliterator", "minecraft:iron_golem", fit("legendary_monsters:the_obliterator", 3.4), 0.7, 0.7, 3.0, t -> Act.still(f(2.0, 568.3), 180F, on(t)));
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
        add("chicken", "minecraft:chicken", "minecraft:chicken", 1F, 0.2, 0.2, 0.7, t -> Act.still(new Vec3(-7.5, Y + 0.9, 591.0), 90F, on(t)));
        add("monstrosity", "cataclysm:netherite_monstrosity", "minecraft:ravager", fit("cataclysm:netherite_monstrosity", 3.4), 1.6, 1.6, 3.6, t -> Act.still(MONSTROSITY, 90F, on(t)));
        for (int i = 0; i < IMPS.length; i++) {
            Vec3 at = IMPS[i];
            add("imp" + i, "realmrpg_demons:imp", "minecraft:vex", 1F, 0.3, 0.3, 1.0, t -> look(Act.still(at, OfrendaBlocking.yawTo(at, MONSTROSITY), on(t)), t, 5));
        }
        add("limboW", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 3.0), 0.9, 0.9, 3.2, t -> look(Act.still(f(9.6, 595.0), -90F, on(t)), t, 8));
        add("limboE", "mutantmonsters:mutant_zombie", "minecraft:zombie", fit("mutantmonsters:mutant_zombie", 3.0), 0.9, 0.9, 3.2, t -> look(Act.still(f(16.4, 595.0), 90F, on(t)), t, 8));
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
        papon("roadie", 2, 60, t -> anim(Act.still(ROADIE_P.at(t), 180F, on(t)), t >= ROADIE - 4 && t < ROADIE + 40 ? "m_bow" : "m_idle", ROADIE - 4));
        papon("bartender", 0, 66, t -> anim(Act.still(new Vec3(25.2, Y + 0.5, 568.5), 0F, on(t)), "m_tend", SHUT));
        papon("girl1", 3, 100, t -> girl(0, t));
        papon("girl2", 3, 100, t -> girl(1, t));
        crowd();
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
                {31.6, 577.8, 37.0, 584.4}, {23.8, 584.4, 27.2, 587.8}};
        for (double[] b : boxes) if (x + r > b[0] && x - r < b[2] && z + r > b[1] && z - r < b[3]) return false;
        return true;
    }

    private record Spot(Vec3 at, double r) {}

    /** Packs the floor: a jittered grid, each spot kept if the floor is free there, away from everyone already standing, off every way
     *  someone walks (his, the trumpeter's jog, the conga's) and every camera's line of sight. */
    private static void crowd() {
        List<Spot> taken = new ArrayList<>();
        for (Who w : CAST) {
            Act a = w.act(BAR);
            if (!a.shown()) continue;
            double[] off = MobSizes.offset(w.id(), a.yaw(), w.scale() * a.size());      // where its drawn body is
            taken.add(new Spot(a.at().add(off[0], 0, off[1]), Math.max(w.hx(), w.hz()) * w.scale() * a.size()));
        }
        Vec3[] trumpet = {f(12.4, 569.4), f(11.0, 571.6), f(10.0, 576.0), f(14.0, 582.4), f(27.0, 582.4), f(28.6, 588.6), f(34.9, 589.9)};
        Vec3[] conga = WAY.toArray(new Vec3[0]);
        int n = 0;
        for (double z = 568.4; z < 599; z += 1.55)
            for (double x = -8.6; x < 36.4; x += 1.55, n++) {
                Kind k = KINDS[(int) (rnd(n, 1) * KINDS.length)];
                Vec3 p = f(x + (rnd(n, 2) - 0.5) * 0.7, z + (rnd(n, 3) - 0.5) * 0.7);
                double[] b = MobSizes.of(k.id, k.hw, k.hw, k.h);
                double r = Math.max(b[0], b[1]);
                if (!floor(p.x, p.z, r) || rnd(n, 4) < 0.12) continue;
                if (clearOf(p, HIS_WAY) < r + 1.5 || clearOf(p, trumpet) < r + 1.0 || clearOf(p, conga) < r + 1.1) continue;
                boolean ok = true;
                for (Vec3[] line : SIGHT) if (clearOf(p, line) < r + 0.8) { ok = false; break; }
                // bodies are boxes: kept apart along both axes, not only by distance
                for (Spot s : taken) if (ok && Math.max(Math.abs(s.at.x - p.x), Math.abs(s.at.z - p.z)) < r + s.r + 0.25) ok = false;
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
    private static final double EX = 6.5, EZ = 2.9;

    private static Vec3 ellipse(double th) { return f(13.0 + EX * Math.cos(th), 595.5 + EZ * Math.sin(th)); }

    private static void lap(double from, int n) {
        for (int i = 0; i < n * 48; i++) WAY.add(ellipse(from - i * Math.PI * 2 / 48));
    }

    private static void buildConga() {
        double depart = -Math.acos(4.0 / EX);
        lap(depart, 1);
        int before = WAY.size();
        List<Vec3> out = List.of(f(17.0, 591.0), f(17.0, 576.0), f(17.6, 573.8), f(27.0, 573.8));
        double perim = 0;
        for (int i = 0; i < 48; i++) perim += ellipse(depart - i * Math.PI / 24).distanceTo(ellipse(depart - (i + 1) * Math.PI / 24));
        double toGirls = ellipse(depart).distanceTo(out.get(0));
        for (int i = 1; i < out.size(); i++) toGirls += out.get(i - 1).distanceTo(out.get(i));
        // the laps before it leaves the floor: as many as keep it near 0.11 a tick
        int laps = Math.max(1, (int) Math.round((0.11 * (TAKEN - SHUT) - toGirls) / perim));
        lap(depart, laps);
        WAY.add(ellipse(depart));
        WAY.addAll(out);
        int girls = WAY.size() - 1;
        WAY.addAll(List.of(f(28.6, 574.4), f(28.6, 589.6), f(21.4, 590.6), f(19.5, 594.0)));
        lap(0, 12);
        cum = new double[WAY.size()];
        for (int i = 1; i < WAY.size(); i++) cum[i] = cum[i - 1] + WAY.get(i - 1).distanceTo(WAY.get(i));
        startS = cum[before];
        speed = (cum[girls] - startS) / (TAKEN - SHUT);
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
    private static double head(float t) { return startS + speed * (t - SHUT); }

    /** One of the conga, {@code lag} blocks behind Orion, on the way from the start (the girls join it at TAKEN). */
    private static Act member(float t, String name, double lag) {
        double s = head(t) - lag;
        Vec3 p = way(s), q = way(s + 0.3);
        float yaw = OfrendaBlocking.yawTo(way(s - 0.3), q);
        Act a = new Act(p, yaw, 0F, 0F, on(t), "walk", SHUT, (float) speed, 0F, (float) (6 * Math.sin(t * 0.33 + lag)), 1F, 0F);
        return name.startsWith("girl") ? anim(a, "m_conga", TAKEN - 10) : look(a, t, 4);
    }

    private static float joins(int i) { return TAKEN + (float) (GIRL_LAG[i] / speed); }

    // ------------------------------------------------------------------ the rest of them

    private static Act shake(Act a, float t, float k) { return lean(a, 0F, (float) (3 * k * Math.sin(t * 2.1 * k))); }

    /** The girls: on their stools, chatting; turned to him; a look at each other, the pat; off with Orion into the conga. */
    private static Act girl(int i, float t) {
        Vec3 seat = i == 0 ? GIRL1 : GIRL2;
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

    /** Where he looks (OfrendaFace): the mic, the trumpeter, the room he works on his way through, the girls, Ignis, the door. */
    static Vec3 eyes(float t, Vec3 camera) {
        if (t >= ROADIE && t < T_PAT - 6) return MIC.add(0, 1.2, 0);
        if (t >= T_PAT - 6 && t < T_PAT + 24) return at("trumpeter", t, 0.85);
        if (t >= WIDE4 + 6 && t < BAR - 20) {
            // working the room: whoever is nearest ahead of him, a new face every second
            Vec3 me = OfrendaBlocking.ghost(t).at();
            Who best = null;
            double bd = 1e9;
            int pick = (int) (t / 20);
            for (int i = 0; i < CROWD.size(); i++) {
                Who w = Rope.who(CROWD.get(i));
                Vec3 a = w.act(t).at();
                double d = a.distanceTo(me) + 3 * rnd(i, pick);
                if (a.x > me.x - 0.5 && d < bd) { bd = d; best = w; }
            }
            if (best != null) return at(best.name(), t, 0.85);
        }
        if (t >= BAR - 2 && t < HOLA - 4) return at("bartender", t, 0.8);
        if (t >= HOLA - 4 && t < TAKEN + 30) return at(t < TAKEN ? "girl1" : "orion", t, 0.8);
        if (t >= TAKEN + 30 && t < CLAP) return HIS_SPOT.add(0, -0.2, 0);
        if (t >= DRINKS - 4 && t < LIFT) return HIS_SPOT.add(0, 0.2, 0);
        if (t >= NOTABLE - 24 && t < NOTABLE) return hand(t).add(0, 0.2, 0);
        if (t >= BANDONLY && t < BANDONLY + 30) return DOOR_BAND.add(0, 1.6, 0);
        if (t >= CLAP && t < GOES) return at("ignis", t, 0.85);
        if (t >= GOES) return DOOR_BAND.add(0, 1.6, 0);
        return camera;
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
}
