package com.groid.papon.finale;

import com.groid.papon.finale.OfrendaBlocking.Ease;
import com.groid.papon.finale.OfrendaBlocking.Path;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act III's blocking, "the line" (docs/FINALE.md §7): pure functions of scene time, as {@link OfrendaBlocking} and {@link Road}. He is late:
 * the line goes round the block, two Mutant Zombies keep the door, and every boss is already inside. The line is the pack's mobs, drawn
 * client-side by id from whichever mods are loaded (a vanilla stand-in otherwise: {@link Who#fallback}); none is ever spawned.
 *
 * <p>The forecourt (FinaleSet: paved at {@link #Y}): the doors in the venue's front (x 10..17, z 566) under the marquee; the rope across
 * them at {@link #ROPE_Z}; the line from the door east along the front ({@link #LINE_Z}) and round the corner back toward the road along
 * {@link #TAIL_X}. Mobs face the way the line goes (west along the front, +z along the tail).
 */
public final class Rope {
    private Rope() {}

    /** The forecourt's floor. */
    public static final double Y = FinaleSet.TOP;
    private static final double HOV = OfrendaBlocking.HOVER;

    // ------------------------------------------------------------------ the set

    /** The Skyline (the players' now: his old car from phase three), parked east of where the van stops, nose to the venue. */
    public static final Vec3 SKYLINE = new Vec3(FinaleSet.ROAD_X + 5.1, Y, FinaleSet.Z_PARK + 0.4);
    /** The velvet rope across the doors: its two brass posts (the prop "rope" spans ROPE_LEN = 6.25 blocks). */
    public static final double ROPE_Z = 562.2, POST_W = 10.35, POST_E = POST_W + 6.25;
    /** The line along the front, and its tail back toward the road. */
    public static final double LINE_Z = 562.3, TAIL_X = 34.5;
    /** The two doors' hinges (each leaf 3.5 wide: the "door" prop) and how far open they are (degrees). */
    public static final Vec3 HINGE_W = new Vec3(10.0, Y, 566.2), HINGE_E = new Vec3(17.0, Y, 566.2);
    /** Where the seagull sits on the marquee's lit edge, chewing his ticket. */
    public static final Vec3 PERCH = new Vec3(12.4, Y + 5.5, 562.75);

    /** The west door's swing (0 shut .. 90 wide open, toward the street): a crack as the trumpeter peeks out, banged open, swung shut. */
    public static float doorW(float t) {
        double peek = 24 * OfrendaBlocking.Cam01.window(t, GLANCE - 6, GLANCE + 2, DOUBLE + 10, DOUBLE + 18);
        return (float) Math.max(peek, bang(t));
    }

    public static float doorE(float t) { return (float) bang(t); }

    /** Both doors: flung open (with a bounce off their stops), swung shut behind him. */
    private static double bang(float t) {
        if (t < BANG) return 0;
        double u = Mth.clamp((t - BANG) / 6.0, 0, 1), open = 90 * u * u;
        if (t >= BANG + 6) open = 90 - 14 * Math.exp(-(t - BANG - 6) / 5.0) * Math.abs(Math.sin((t - BANG - 6) * 0.5));
        return open * (1 - smooth(ramp(t, SHUT - 16, SHUT)));
    }

    /** A prop of the forecourt's (meshes/finale_MESH.json, drawn by client/OfrendaScript and the animatic alike). */
    public record Prop(String mesh, Vec3 at, float yaw, float pitch, float roll, float scale) {}

    /** The forecourt's props at a time: the rope on its two posts, the doors (hinged at their outer edges, opening to the street), the
     *  Creeper's cane. */
    public static List<Prop> props(float t) {
        List<Prop> out = new ArrayList<>();
        if (!on(t)) return out;
        out.add(new Prop("stanchion", new Vec3(POST_W, Y, ROPE_Z), 0F, 0F, 0F, 1F));
        out.add(new Prop("stanchion", new Vec3(POST_E, Y, ROPE_Z), 0F, 0F, 0F, 1F));
        out.add(new Prop("rope", new Vec3(POST_W, Y, ROPE_Z), 0F, 0F, 0F, 1F));
        out.add(new Prop("door", HINGE_W, doorW(t), 0F, 0F, 1F));
        out.add(new Prop("door", HINGE_E, 180F - doorE(t), 0F, 0F, 1F));
        if (who("creeper").act(t).shown()) out.add(new Prop("cane", cane(t), 90F, 0F, -8F, 1F));
        return out;
    }

    // ------------------------------------------------------------------ the cast

    /**
     * Someone in the scene: their name (marks, cues), the entity they are drawn as and the vanilla stand-in when that mod is missing, the
     * size they are drawn at, their body for the simulator (half width, half depth, height, in blocks at that size), {@code variant} (a
     * slime's size, a mariachi's role, a skyvern segment's place) and where they are.
     */
    public record Who(String name, String id, String fallback, float scale, double hx, double hz, double h, int variant, Function<Float, Act> at) {
        public Act act(float t) { return at.apply(t); }
    }

    /**
     * Where one is at a time: feet, body yaw, head turned (degrees, + to its left) and pitched (+ down), shown, its act ("" idle,
     * "walk", "roar", "slam", "grab", "drop", "swell", "fly", "perch", "squish", "startle", "hyped") since when, how fast it walks
     * (blocks a tick: the legs), its tilt (pitch + nose down, roll), a size factor and {@code k} (the creeper's swell, the gull's
     * flight, the slime's squish).
     */
    public record Act(Vec3 at, float yaw, float headYaw, float headPitch, boolean shown, String anim, float since, float walk, float pitch,
                      float roll, float size, float k) {
        static Act still(Vec3 at, float yaw, boolean shown) { return new Act(at, yaw, 0F, 0F, shown, "", 0F, 0F, 0F, 0F, 1F, 0F); }

        Act head(float yaw, float pitch) { return new Act(at, this.yaw, yaw, pitch, shown, anim, since, walk, this.pitch, roll, size, k); }

        Act doing(String a, float from) { return new Act(at, yaw, headYaw, headPitch, shown, a, from, walk, pitch, roll, size, k); }
    }

    /** When the act begins: everyone at their places from PARKED, gone at the fade. */
    private static boolean on(float t) { return t >= COAST && t < END; }

    public static final List<Who> CAST = new ArrayList<>();

    // ------------------------------------------------------------------ him

    /** His marks: out of the van, the back of the line, its corner, the Nehemoth, the Creeper, the rope; held up; set down; over the
     *  gull; by the bouncers. */
    public static final Vec3 BACK_MARK = new Vec3(32.3, Y + HOV, 546.2), CORNER_MARK = new Vec3(32.3, Y + HOV, 560.5),
            NEHE_MARK = new Vec3(27.3, Y + HOV, 560.4), CREEPER_MARK = new Vec3(22.4, Y + HOV, 560.5), ROPE_MARK = new Vec3(13.6, Y + HOV, 560.7),
            SET_MARK = new Vec3(TAIL_X, Y + HOV, 547.6), BUMP_MARK = new Vec3(TAIL_X, Y + HOV, 545.9), GULL_MARK = new Vec3(13.9, Y + 4.1, 560.55),
            TOLD_MARK = new Vec3(13.6, Y + HOV, 560.6), INSIDE = new Vec3(13.5, Y + HOV, 567.6);

    private static final Path PATH;
    /** The bouncer (east) who carries him: its route; the west one stands. */
    private static final Path CARRIER;
    private static final double CARRY_V = 0.32;
    public static final Vec3 BOUNCER_W = new Vec3(8.7, Y, 563.3), BOUNCER_E = new Vec3(18.3, Y, 563.3), GRAB_AT = new Vec3(15.0, Y, 561.3),
            DROP_AT = new Vec3(32.0, Y, 544.6);

    static {
        OfrendaBlocking.Van v = OfrendaBlocking.van(OUT);
        Vec3 seat = v.local(OfrendaBlocking.SEAT_X, OfrendaBlocking.SEAT_Y, OfrendaBlocking.SEAT_Z),
                doorway = v.local(OfrendaBlocking.SEAT_X + 1.05, OfrendaBlocking.SEAT_Y + 0.15, OfrendaBlocking.SEAT_Z),
                out = v.local(2.2, 0, -0.35).add(0, HOV, 0), pat = v.local(1.78, 0, -0.1).add(0, HOV, 0);
        float vy = v.yaw();
        Path p = Path.at(OUT, seat, vy).move(OUT + OUT_T * 0.45F, doorway, vy - 90F, Ease.IN).move(OUT + OUT_T, out, vy - 90F, Ease.OUT)
                // the Skyline gleaming beside his van (to his right as he gets out); back to the van, in to it, a pat on its roof
                .hold(LOOKS).turnTo(-90F, 10).hold(LOOKS + 24).turnTo(90F, 12).hold(PAT_ROOF - 10).move(PAT_ROOF - 2, pat, 90F, Ease.INOUT)
                .hold(LOOKSGOOD + 40).turnTo(10F, 10)
                // over to the back of the line (the wide: the line round the block), past the Skyline's tail
                .hold(THUMP).move(THUMP + 24, new Vec3(16.55, Y + HOV, 544.2), 10F, Ease.IN).move(THUMP + BACK_T, BACK_MARK, -84F, Ease.OUT)
                .turnTo(0F, 8).hold(DOWNLINE)
                // up the line past them all, to its corner; turned along the front
                .move(DOWNLINE + DOWNLINE_T, CORNER_MARK, 0F, Ease.INOUT).turnTo(90F, 8)
                // the carpet: tiptoeing through, slow
                .move(CARPET + TIPTOE_T, NEHE_MARK, 90F, Ease.LINEAR)
                // the Nehemoth: turned to it; up to its snout to pat it
                .turnTo(34F, 6).hold(ROAR).move(ROAR + 8, NEHE_MARK.add(0.35, 0, -0.35), 34F, Ease.OUT).hold(SCARY - 6)
                .move(SCARY + 6, NEHE_MARK.add(-0.35, 0.55, 0.45), 30F, Ease.INOUT).hold(DEFLATE_N + 4).move(DEFLATE_N + 12, NEHE_MARK, 90F, Ease.INOUT)
                // on to the Creeper
                .hold(ONWARD).move(CREEPER_AT, CREEPER_MARK, 90F, Ease.INOUT).turnTo(14F, 8)
                // it flashes: he flinches back, arms up
                .hold(FLASH + 4).move(FLASH + 10, CREEPER_MARK.add(0.3, 0, -0.55), 14F, Ease.OUT).hold(FIZZLE + 8)
                // on to the rope
                .hold(ROPE_GO).move(ROPE_AT, ROPE_MARK, 90F, Ease.INOUT).turnTo(0F, 8)
                // the gull: up on his toes after it
                .hold(NONO).move(NONO + 10, ROPE_MARK.add(-0.3, 0.35, 0.2), -10F, Ease.OUT).hold(NONO + 34).move(GENTLEMEN - 4, ROPE_MARK, 0F, Ease.INOUT)
                .hold(SCRUFF);
        PATH = p;

        // the east bouncer: steps over to him as he shouts, carries him back down the line overhead, and walks back to its post
        Path c = Path.at(COAST, BOUNCER_E, 180F).hold(SCRUFF - 54);
        c.walk(new Vec3(17.3, Y, 561.7), 0.1).walk(GRAB_AT, 0.1).turnTo(OfrendaBlocking.yawTo(GRAB_AT, ROPE_MARK), 8).hold(CARRY);
        c.walk(new Vec3(18.6, Y, 559.55), CARRY_V).walk(new Vec3(30.7, Y, 559.4), CARRY_V).walk(new Vec3(30.8, Y, 547.4), CARRY_V).walk(DROP_AT, CARRY_V);
        float drop = c.end();
        c.turnTo(OfrendaBlocking.yawTo(DROP_AT, SET_MARK), 4).hold(SPLIT + 30);
        c.walk(new Vec3(30.8, Y, 547.4), 0.2).walk(new Vec3(30.7, Y, 559.4), 0.2).walk(new Vec3(18.6, Y, 559.55), 0.2).walk(BOUNCER_E, 0.2).turnTo(180F, 10);
        CARRIER = c;
        if (Math.abs(drop - DROP) > 8) throw new IllegalStateException("the carry reaches the drop at " + drop + ", DROP is " + DROP);
    }

    /** He is in the act's hands from OUT (Act III) on. */
    public static boolean act3(float t) { return t >= OUT; }

    /** Overhead in the bouncer's hands. */
    public static boolean held(float t) { return t >= SCRUFF + 6 && t < DROP + 4; }

    /** Where he is: the path, the bouncer's grip, set down, bumped back, the swoop up and over to the gull, down, and in. */
    public static Vec3 ghostAt(float t) {
        if (t < SCRUFF) return bob(PATH.at(t), t);
        Vec3 grip = hands(Math.max(t, SCRUFF + 10));
        if (t < SCRUFF + 10) return PATH.at(SCRUFF).lerp(grip, smooth(ramp(t, SCRUFF + 2, SCRUFF + 10)));
        if (t < DROP) return grip.add(0, 0.06 * Math.sin(t * 0.55), 0);
        if (t < DROP + 12) return hands(Math.min(t, DROP + 4)).lerp(SET_MARK, smooth(ramp(t, DROP, DROP + 12)));
        if (t < RISE3) return bob(SET_MARK.lerp(BUMP_MARK, smooth(ramp(t, SPLIT + 2, SPLIT + 14))), t);
        if (t < GULL_LOOK) return bob(swoop(smooth(ramp(t, RISE3, GULL_LOOK))), t);
        if (t < TOLD_AT) return bob(GULL_MARK.lerp(TOLD_MARK, smooth(ramp(t, GULL_LOOK + 30, TOLD_AT))), t);
        // in: up over the rope and through the doors
        double u = smooth(ramp(t, ENTER, ENTER + 36));
        Vec3 in = TOLD_MARK.lerp(INSIDE, u).add(0, 0.7 * Math.sin(Math.PI * Math.min(1, u * 1.6)), 0);
        return bob(in, t);
    }

    /** The swoop up from the back of the line, over all of them, to the gull: a curve through its points. */
    private static Vec3 swoop(double u) {
        Vec3[] k = {BUMP_MARK, new Vec3(33.4, Y + 4.4, 548.8), new Vec3(22.0, Y + 6.6, 557.4), GULL_MARK};
        return spline(k, u);
    }

    private static Vec3 bob(Vec3 p, float t) { return p.add(0, 0.05 * Math.sin(t * 0.11), 0); }

    public static float ghostYaw(float t) {
        if (t < SCRUFF) return PATH.yaw(t);
        if (t < DROP) return Mth.rotLerp((float) smooth(ramp(t, SCRUFF + 2, SCRUFF + 12)), PATH.yaw(SCRUFF), carrier(t).yaw());
        if (t < DROP + 12) return Mth.rotLerp((float) smooth(ramp(t, DROP, DROP + 12)), carrier(DROP).yaw(), 0F);
        if (t < JEFE + 16) return 0F;
        if (t < RISE3) return (float) Mth.lerp(smooth(ramp(t, JEFE + 16, JEFE + 26)), 0, 46.8);
        if (t < GULL_LOOK) {
            Vec3 a = swoop(smooth(ramp(t - 1, RISE3, GULL_LOOK))), b = swoop(smooth(ramp(t + 1, RISE3, GULL_LOOK)));
            float go = b.subtract(a).horizontalDistanceSqr() < 1e-6 ? 46.8F : OfrendaBlocking.yawTo(a, b);
            return Mth.rotLerp((float) smooth(ramp(t, GULL_LOOK - 14, GULL_LOOK)), go, OfrendaBlocking.yawTo(GULL_MARK, PERCH));
        }
        if (t < TOLD_AT) return Mth.rotLerp((float) smooth(ramp(t, GULL_LOOK + 30, GULL_LOOK + 40)), OfrendaBlocking.yawTo(GULL_MARK, PERCH), 0F);
        // the smirk to the east bouncer, then in
        return Mth.rotLerp((float) OfrendaBlocking.Cam01.window(t, TOLD - 2, TOLD + 6, ENTER - 6, ENTER + 2), 0F, -60F);
    }

    /** Shown from the act on until the doors have shut behind him. */
    public static boolean ghostShown(float t) { return t < SHUT + 2; }

    // ------------------------------------------------------------------ the bouncers

    /** The carrying bouncer's route (its feet, its facing). */
    private static Act carrier(float t) {
        Vec3 at = CARRIER.at(t);
        double walk = CARRIER.at(t + 0.5F).distanceTo(CARRIER.at(t - 0.5F));
        return new Act(at, CARRIER.yaw(t), 0F, 0F, on(t), "", 0F, (float) walk, 0F, 0F, 1F, 0F);
    }

    /** Where its hands hold him over its head (its feet, a little back, 4.2 up): set from the Mutant Zombie's throw pose. */
    private static Vec3 hands(float t) {
        Act a = carrier(t);
        double r = Math.toRadians(a.yaw());
        return a.at().add(-Math.sin(r) * 0.75, 3.5, Math.cos(r) * 0.75);
    }

    /** The bouncers' heads: they look at each other, down at him, then (both at once, deadpan) to the back of the line. */
    private static Act bouncer(boolean east, float t) {
        Act a = east ? carrier(t) : Act.still(BOUNCER_W, 180F, on(t));
        float side = east ? 1F : -1F;
        double each = OfrendaBlocking.Cam01.window(t, LOOKAT, LOOKAT + 6, LOOKAT + 18, LOOKAT + 24);
        double down = OfrendaBlocking.Cam01.window(t, LOOKAT + 22, LOOKAT + 28, BACK_LOOK - 4, BACK_LOOK + 2);
        double back = OfrendaBlocking.Cam01.window(t, BACK_LOOK, BACK_LOOK + 8, FINALBOSS + 20, FINALBOSS + 30);
        // and when he smirks at them, a look down at him (the east one turns away)
        double told = OfrendaBlocking.Cam01.window(t, TOLD + 2, TOLD + 8, ENTER + 10, ENTER + 20);
        // (+ is to its left: facing the street, the west one is the east one's left)
        float yaw = (float) (60 * side * each + 34 * side * down - 70 * back + (east ? 40 : -30) * told);
        float pitch = (float) (40 * down + 34 * told - 6 * back);
        Act out = a.head(yaw, pitch);
        if (!east && t >= SWAT - 10 && t < SWAT + 15) out = out.doing("slam", SWAT - 10);
        if (east && t >= SCRUFF && t < DROP) out = out.doing("grab", SCRUFF);
        if (east && t >= DROP && t < DROP + 12) out = out.doing("drop", DROP);
        return out;
    }

    // ------------------------------------------------------------------ the line

    /** How a mob in line follows him with its head (in its own frame), within reach, and everyone at the big moments. */
    private static Act liner(Vec3 at, float yaw, float t, double reach) {
        Vec3 him = OfrendaBlocking.ghost(t).at().add(0, 1, 0);
        double d = him.distanceTo(at);
        float flinch = (float) OfrendaBlocking.Cam01.window(t, FLASH + 2, FLASH + 6, FIZZLE + 2, FIZZLE + 12);
        // everyone turns to the doors at JEFE; follows him up as he flies over them
        boolean all = t >= JEFE && t < TOLD_AT || t >= CARRY && t < DROP + 30;
        double near = all ? 1 : 1 - smooth(ramp((float) d, (float) reach - 1.5F, (float) reach));
        Vec3 look = t >= JEFE && t < RISE3 ? FinaleSet.VENUE_DOORS.add(0, 2, 0) : him;
        float toward = Mth.wrapDegrees(OfrendaBlocking.yawTo(at, look) - yaw);
        float hy = (float) (Mth.clamp(toward, -75F, 75F) * near);
        double flat = Math.hypot(look.x - at.x, look.z - at.z);
        float hp = (float) (Mth.clamp(-Math.toDegrees(Math.atan2(look.y - at.y - 1.2, flat)), -50, 40) * near);
        Vec3 back = Vec3.directionFromRotation(0, yaw).scale(-0.35 * flinch);
        return new Act(at.add(back), yaw, -hy, hp, on(t), flinch > 0.5F ? "startle" : "", FLASH, 0F, -8F * flinch, 0F, 1F, 0F);
    }

    private static Who liner(String name, String id, String fallback, float scale, double hx, double h, Vec3 at, float yaw) {
        return new Who(name, id, fallback, scale, hx, hx, h, 0, t -> liner(at, yaw, t, 5.5));
    }

    /** The front along the venue, facing west to the door: x for each. */
    private static Vec3 front(double x) { return new Vec3(x, Y, LINE_Z); }

    /** The tail back toward the road, facing +z to the corner: z for each. */
    private static Vec3 tail(double z) { return new Vec3(TAIL_X, Y, z); }

    public static final Vec3 CREEPER = front(21.9), NEHEMOTH = front(25.9);
    /** The big Slime at the back, and where its four halves hop to ahead of him. */
    public static final Vec3 SLIME = tail(550.0);
    public static final double[] SLIMES = {552.5, 550.95, 549.4, 547.85};

    public static final int SEGMENTS = 10;
    public static final float SKYVERN_SCALE = 0.7F;

    /** The carpet of swarm spiders and kobolds across the front (deterministic scatter), some spilling into his way. */
    private static final double[][] CARPET_AT = {{28.3, 560.45, 0}, {29.5, 560.35, 1}, {30.7, 560.5, 0}, {27.5, 561.85, 0}, {28.6, 562.75, 1}, {29.0, 561.9, 0},
            {29.8, 563.5, 0}, {30.2, 562.6, 1}, {30.6, 561.85, 0}, {31.4, 562.9, 0}, {31.7, 561.95, 1}, {27.7, 563.55, 0}, {32.4, 562.9, 0}};

    static {
        // the bouncers
        CAST.add(new Who("bouncerW", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, 0, t -> bouncer(false, t)));
        CAST.add(new Who("bouncerE", "mutantmonsters:mutant_zombie", "minecraft:zombie", 1F, 0.9, 0.9, 3.2, 0, t -> bouncer(true, t)));
        // the front of the line
        CAST.add(liner("froglin", "fromtheshadows:froglin", "minecraft:frog", 1F, 0.35, 0.9, front(20.4), 90F));
        CAST.add(new Who("creeper", "minecraft:creeper", "minecraft:creeper", 1F, 0.3, 0.3, 1.7, 0, Rope::creeper));
        CAST.add(liner("frowzy", "opposing_force:frowzy", "minecraft:zombie", 1F, 0.3, 1.95, front(23.4), 90F));
        CAST.add(new Who("nehemoth", "fromtheshadows:nehemoth", "minecraft:ravager", 1F, 0.75, 0.75, 3.0, 0, Rope::nehemoth));
        for (int i = 0; i < CARPET_AT.length; i++) {
            double[] c = CARPET_AT[i];
            boolean kobold = c[2] > 0;
            int n = i;
            CAST.add(new Who((kobold ? "kobold" : "spider") + i, kobold ? "twilightforest:kobold" : "twilightforest:swarm_spider", kobold ? "minecraft:piglin" : "minecraft:cave_spider",
                    kobold ? 1F : 1F, kobold ? 0.3 : 0.25, kobold ? 0.3 : 0.25, kobold ? 0.9 : 0.45, 0, t -> critter(n, t)));
        }
        CAST.add(liner("spiderpig", "mutantmonsters:spider_pig", "minecraft:pig", 1F, 0.7, 0.9, front(33.9), 90F));
        // the tail
        CAST.add(liner("volt", "opposing_force:volt", "minecraft:blaze", 1F, 0.3, 1.8, tail(560.0), 0F));
        CAST.add(liner("enderman", "minecraft:enderman", "minecraft:enderman", 1F, 0.3, 2.9, tail(558.3), 0F));
        CAST.add(liner("raccoon", "alexsmobs:raccoon", "minecraft:fox", 1F, 0.4, 0.9, tail(556.8), 0F));
        CAST.add(liner("witch", "minecraft:witch", "minecraft:witch", 1F, 0.3, 1.95, tail(555.3), 0F));
        CAST.add(liner("emu", "alexsmobs:emu", "minecraft:chicken", 1F, 0.4, 1.8, tail(553.7), 0F));
        CAST.add(new Who("slime", "minecraft:slime", "minecraft:slime", 1F, 1.56, 1.56, 3.12, 6, Rope::bigSlime));
        for (int i = 0; i < SLIMES.length; i++) {
            int n = i;
            CAST.add(new Who("slime" + i, "minecraft:slime", "minecraft:slime", 1F, 0.78, 0.78, 1.56, 3, t -> halfSlime(n, t)));
        }
        // the Skyvern (its head and its body after it) and the gull
        CAST.add(new Who("skyvern", "opposing_force:skyvern", "minecraft:phantom", SKYVERN_SCALE, 0.5, 0.5, 0.8, 0, t -> skyvern(0, t)));
        for (int i = 1; i <= SEGMENTS; i++) {
            int n = i;
            CAST.add(new Who("skyvern" + i, "opposing_force:skyvern_segment", "", SKYVERN_SCALE, 0.4, 0.4, 0.7, i, t -> skyvern(n, t)));
        }
        CAST.add(new Who("gull", "alexsmobs:seagull", "minecraft:parrot", 1F, 0.25, 0.25, 0.6, 0, Rope::gull));
        // the trumpeter (a mariachi: BandRole.TRUMPET_1)
        CAST.add(new Who("trumpeter", "papon:mariachi", "papon:mariachi", 1F, 0.3, 0.3, 1.9, 1, Rope::trumpeter));
    }

    public static Who who(String name) {
        for (Who w : CAST) if (w.name().equals(name)) return w;
        throw new IllegalArgumentException(name);
    }

    // ------------------------------------------------------------------ the old Creeper

    /** Leaning on its cane at the front, its head bobbing (old); turns to him; flashes and swells (FLASH) and fizzles (FIZZLE), sagging. */
    private static Act creeper(float t) {
        Act a = liner(CREEPER, 90F, t, 6.0);
        // its own flinch is the swell, not a hop back
        a = new Act(CREEPER, 90F, a.headYaw(), a.headPitch() + 8F + 3F * (float) Math.sin(t * 0.21), a.shown(), "", 0F, 0F, 4F, 0F, 1F, 0F);
        double swell = smooth(ramp(t, FLASH, FLASH + 24)) * (1 - smooth(ramp(t, FIZZLE, FIZZLE + 6)));
        // and after: sagged, the last of it hissing out
        float sag = (float) (10 * smooth(ramp(t, FIZZLE, FIZZLE + 10)) * (1 - smooth(ramp(t, FIZZLE + 40, FIZZLE + 70))));
        return new Act(a.at(), a.yaw(), a.headYaw(), a.headPitch() + sag, a.shown(), swell > 0 ? "swell" : "", FLASH, 0F, 4F + sag, 0F, 1F, (float) swell);
    }

    /** Its cane, leaning on its front, to its right. */
    public static Vec3 cane(float t) { return CREEPER.add(-0.42, 0, 0.22); }

    // ------------------------------------------------------------------ the Nehemoth

    /** Facing up the line; turns and leans in to roar in his face (ROAR); deflates and shuffles aside (DEFLATE_N). */
    private static Act nehemoth(float t) {
        Act a = liner(NEHEMOTH, 90F, t, 5.0);
        double aside = smooth(ramp(t, DEFLATE_N, DEFLATE_N + 24));
        Vec3 at = NEHEMOTH.add(0.1 * aside, 0, 1.0 * aside);
        double turn = OfrendaBlocking.Cam01.window(t, NEHEMOTH_AT - 4, NEHEMOTH_AT + 8, DEFLATE_N + 4, DEFLATE_N + 20);
        float yaw = (float) Mth.lerp(turn, 90F, 90F + Mth.wrapDegrees(OfrendaBlocking.yawTo(NEHEMOTH, NEHE_MARK) - 90F));
        float size = (float) (1 - 0.15 * smooth(ramp(t, DEFLATE_N - 2, DEFLATE_N + 10)));
        float walk = (float) (t >= DEFLATE_N && t < DEFLATE_N + 24 ? 0.05 : 0);
        Act out = new Act(at, yaw, a.headYaw() * (float) (1 - turn), a.headPitch() * (float) (1 - turn) + 14F * (float) turn, a.shown(), "", 0F, walk, 0F, 0F, size, 0F);
        return t >= ROAR && t < ROAR + ROAR_T ? out.doing("roar", ROAR) : out;
    }

    // ------------------------------------------------------------------ the carpet

    /** Swarm spiders and kobolds milling about; the ones in his way scuttle aside as he comes (and back after). */
    private static Act critter(int i, float t) {
        double[] c = CARPET_AT[i];
        Vec3 home = new Vec3(c[0], Y, c[1]);
        Vec3 him = OfrendaBlocking.ghost(t).at();
        // milling: a small loop each, out of step
        double ph = i * 1.7, r = c[2] > 0 ? 0.08 : 0.12;
        Vec3 mill = new Vec3(r * Math.sin(t * 0.09 + ph), 0, r * Math.cos(t * 0.07 + ph));
        // out of his way: away from him, a little, while he is close (and in his path)
        double d = Math.hypot(him.x - home.x, him.z - home.z);
        // the ones on his path scuttle to the street side as he tiptoes by, and to the wall as the bouncer carries him back
        Vec3 away = Vec3.ZERO;
        if (c[1] < 561) {
            if (t >= CARRY - 10) {
                Vec3 b = carrier(t).at();
                away = new Vec3(0, 0, 0.55 * (1 - smooth(ramp((float) Math.hypot(b.x - home.x, b.z - home.z), 1.4F, 2.6F))));
            } else away = new Vec3(0, 0, -0.95 * (1 - smooth(ramp((float) d, 0.8F, 1.8F))));
        }
        Vec3 at = home.add(mill).add(away);
        Vec3 was = home.add(new Vec3(r * Math.sin((t - 1) * 0.09 + ph), 0, r * Math.cos((t - 1) * 0.07 + ph)));
        float yaw = OfrendaBlocking.yawTo(was, at);
        // kobolds look up at him as he goes over; on the carry they all squeak up at him
        Act a = liner(at, yaw, t, 3.0);
        return new Act(at, yaw, a.headYaw(), a.headPitch(), on(t), a.anim(), a.since(), (float) Math.max(0.03, at.distanceTo(was)), 0F, 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ the slimes

    /** The huge Slime at the back: breathing (squish) until he pokes it; it splits (SPLIT). */
    private static Act bigSlime(float t) {
        float squish = (float) (0.12 * Math.sin(t * 0.13)) + (float) (0.6 * OfrendaBlocking.Cam01.window(t, POKE + 2, POKE + 4, POKE + 6, SPLIT));
        Act a = liner(SLIME, 0F, t, 5.0);
        return new Act(SLIME, 0F, a.headYaw(), 0F, on(t) && t < SPLIT, "squish", 0F, 0F, 0F, 0F, 1F, squish);
    }

    /** Its four halves: out of where it was, a hop each to a place in the line ahead of him, a last squish. */
    private static Act halfSlime(int i, float t) {
        Vec3 to = tail(SLIMES[i]);
        double u = smooth(ramp(t, SPLIT + 2 * i, SPLIT + 12 + 2 * i));
        Vec3 at = SLIME.add((i - 1.5) * 0.4, 0, 0).lerp(to, u).add(0, 1.2 * Math.sin(Math.PI * u), 0);
        float squish = (float) (u < 1 ? -0.4 * Math.sin(Math.PI * u) : 0.5 * Math.exp(-(t - SPLIT - 12 - 2 * i) / 4.0));
        return new Act(at, 0F, 0F, 0F, on(t) && t >= SPLIT, "squish", 0F, 0F, 0F, 0F, 1F, squish);
    }

    // ------------------------------------------------------------------ the Skyvern

    /** How far apart its segments ride along its swoop (ticks of path). */
    private static final float LAG = 2.2F;
    /** Its swoop: out of the sky behind the forecourt, down onto the rope, at the west bouncer. */
    private static final Vec3[] FLIGHT = {new Vec3(-6, Y + 16, 538), new Vec3(1, Y + 10, 548), new Vec3(6, Y + 5, 555), new Vec3(9.0, Y + 2.6, 559.6)};
    /** Where it lies after: a coil on the paving, west of the rope. */
    public static final Vec3 HEAP_AT = new Vec3(8.4, Y, 559.0);

    private static Vec3 flight(float t) {
        double u = Mth.clamp((t - SKYVERN) / (double) (SWAT - SKYVERN), 0, 1);
        // speeding up as it dives at the rope; swatted where it is
        return spline(FLIGHT, 0.6 * u + 0.4 * u * u);
    }

    /** The head (0) or a segment (1..): along the swoop behind the head; swatted (SWAT), they drop into a coil (HEAP), twitching. */
    private static Act skyvern(int i, float t) {
        boolean shown = t >= SKYVERN && t < END;
        float when = t - i * LAG;
        Vec3 at = flight(when), ahead = flight(when + 0.8F);
        float yaw = at.distanceToSqr(ahead) < 1e-6 ? 160F : OfrendaBlocking.yawTo(at, ahead);
        float pitch = at.distanceToSqr(ahead) < 1e-6 ? 0F : (float) -Math.toDegrees(Math.atan2(ahead.y - at.y, Math.hypot(ahead.x - at.x, ahead.z - at.z)));
        if (t >= SWAT) {
            // the coil: round and up from the head at its middle
            double a = i * 0.95, r = 0.35 + 0.1 * i;
            Vec3 coil = HEAP_AT.add(r * Math.cos(a), 0.25 + 0.05 * i, r * Math.sin(a));
            double u = smooth(ramp(t, SWAT + i * 0.6F, HEAP + i * 0.6F));
            Vec3 from = flight(SWAT - i * LAG);
            at = from.lerp(coil, u).add(0, 0.6 * Math.sin(Math.PI * u) * (1 - i / (double) SEGMENTS), 0);
            yaw = (float) Mth.lerp(u, yaw, Math.toDegrees(a) + 90);
            pitch = (float) Mth.lerp(u, pitch, 0);
            // twitching (its wings), dazed: stars over the head (OfrendaScript)
            float twitch = t > HEAP + 10 ? (float) (3 * Math.sin(t * 1.3 + i) * Math.exp(-(t - HEAP) / 120.0)) : 0F;
            return new Act(at, yaw, 0F, 0F, shown, "fly", SKYVERN, 0F, pitch, 90F * (float) u + twitch, 1F, 0F);
        }
        return new Act(at, yaw, 0F, 0F, shown && when >= SKYVERN - 0.01F, "fly", SKYVERN, 0F, pitch, (float) (14 * Math.sin(t * 0.2 + i)), 1F, 0F);
    }

    /** It is swatted at SWAT: for the cue and the shake. */
    public static Vec3 swatAt() { return flight(SWAT); }

    // ------------------------------------------------------------------ the seagull

    /** Out of the sky at his ticket (GULL), off with it in its beak up onto the marquee, sat there chewing. */
    private static Act gull(float t) {
        Vec3 from = new Vec3(4.0, Y + 12, 546.0), grab = ticketHeld(GULL);
        Vec3 at;
        float k;
        if (t < GULL) {
            double u = smooth(ramp(t, GULL - 26, GULL));
            at = from.lerp(grab.add(0, 0.25, -0.1), u).add(0, 2.2 * Math.sin(Math.PI * u) * 0.5, 0);
            k = 1F;
        } else {
            double u = smooth(ramp(t, GULL, GULL + 26));
            at = grab.add(0, 0.25, -0.1).lerp(PERCH, u).add(0, 1.6 * Math.sin(Math.PI * u), 0);
            k = (float) (1 - smooth(ramp(t, GULL + 20, GULL + 30)));
        }
        Vec3 ahead = t < GULL + 26 ? gullRaw(t + 1) : at;
        float yaw = t >= GULL + 26 || ahead.distanceToSqr(at) < 1e-6 ? 180F + (float) (20 * Math.sin(t * 0.05)) : OfrendaBlocking.yawTo(at, ahead);
        // sat: its head down to the ticket and up, chewing; a look at him as he comes by
        Act a = new Act(at, yaw, 0F, t >= GULL + 30 ? 25F + 15F * (float) Math.max(0, Math.sin(t * 0.7)) : 0F, t >= GULL - 26 && t < END, k > 0.5F ? "fly" : "perch", GULL, 0F, 0F, 0F, 1F, k);
        if (t >= GULL_LOOK - 10 && t < TOLD_AT) a = a.head(Mth.wrapDegrees(OfrendaBlocking.yawTo(PERCH, GULL_MARK) - yaw) * -1F, -5F);
        return a;
    }

    private static Vec3 gullRaw(float t) {
        Vec3 from = new Vec3(4.0, Y + 12, 546.0), grab = ticketHeld(GULL);
        if (t < GULL) {
            double u = smooth(ramp(t, GULL - 26, GULL));
            return from.lerp(grab.add(0, 0.25, -0.1), u).add(0, 1.1 * Math.sin(Math.PI * u), 0);
        }
        double u = smooth(ramp(t, GULL, GULL + 26));
        return grab.add(0, 0.25, -0.1).lerp(PERCH, u).add(0, 1.6 * Math.sin(Math.PI * u), 0);
    }

    /** His ticket's ghost as he holds it up (TICKET..GULL), in the gull's beak after. */
    public static Vec3 ticketHeld(float t) {
        Vec3 at = PATH.at(Math.min(t, GULL));
        return at.add(0.25, 2.15, -0.55);
    }

    /** The ticket: out of him and up in his hand (TICKET), snatched (GULL), in the gull's beak (and on the marquee, chewed) after. */
    public static OfrendaBlocking.Ticket ticket(float t) {
        if (t < TICKET || t >= END) return new OfrendaBlocking.Ticket(Vec3.ZERO, 0, 0, 0, false);
        if (t < GULL) {
            double u = smooth(ramp(t, TICKET, TICKET + 14));
            Vec3 at = PATH.at(t).add(0, 0.9, 0).lerp(ticketHeld(t), u);
            return new OfrendaBlocking.Ticket(at, 180F, -10F, 0F + 3F * (float) Math.sin(t * 0.2), true);
        }
        Act g = gull(t);
        double r = Math.toRadians(g.yaw());
        Vec3 beak = g.at().add(-Math.sin(r) * 0.32, 0.42 - 0.12 * Math.sin(Math.toRadians(g.headPitch())), Math.cos(r) * 0.32);
        return new OfrendaBlocking.Ticket(beak, g.yaw() + 90F, 0F, 70F, true);
    }

    // ------------------------------------------------------------------ the trumpeter

    /** Inside: peeks out of the door's crack (GLANCE), looks again (DOUBLE), out through the doors (BANG) waving him in, back inside. */
    private static Act trumpeter(float t) {
        Vec3 peek = new Vec3(11.3, Y, 567.0), out = new Vec3(13.5, Y, 565.2), back = new Vec3(15.0, Y, 568.2);
        Vec3 at;
        if (t < BANG) at = peek;
        else if (t < ENTER) at = peek.lerp(out, smooth(ramp(t, BANG, BANG + 8)));
        else at = out.lerp(back, smooth(ramp(t, ENTER - 4, ENTER + 12)));
        float yaw = 180F;
        boolean shown = t >= GLANCE - 6 && t < SHUT && !(t >= DOUBLE + 18 && t < BANG);
        String act = t >= DOUBLE && t < DOUBLE + 18 ? "startle" : t >= BANG + 4 && t < RISE3 + 40 ? "hyped" : "";
        float since = act.equals("startle") ? DOUBLE : BANG + 4;
        // looking out to him at the back of the line
        float hy = Mth.wrapDegrees(OfrendaBlocking.yawTo(at, OfrendaBlocking.ghost(t).at()) - yaw);
        return new Act(at, yaw, -Mth.clamp(hy, -60, 60), -10F, shown, act, since, (float) (t >= BANG && t < BANG + 8 ? 0.25 : 0), 0F, 0F, 1F, 0F);
    }

    // ------------------------------------------------------------------ util

    private static double ramp(float t, float a, float b) { return OfrendaBlocking.Cam01.ramp(t, a, b); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    private static Vec3 spline(Vec3[] k, double u) {
        double s = Mth.clamp(u, 0, 1) * (k.length - 1);
        int i = Mth.clamp((int) s, 0, k.length - 2);
        double f = s - i;
        Vec3 a = k[Math.max(0, i - 1)], b = k[i], c = k[i + 1], d = k[Math.min(k.length - 1, i + 2)];
        return new Vec3(cr(a.x, b.x, c.x, d.x, f), cr(a.y, b.y, c.y, d.y, f), cr(a.z, b.z, c.z, d.z, f));
    }

    private static double cr(double a, double b, double c, double d, double f) {
        return 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f);
    }
}
