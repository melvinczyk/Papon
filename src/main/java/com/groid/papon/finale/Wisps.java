package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Turn;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * The four players' Wisps, all through Act IV (docs/FINALE_ACT4.md; the user, 2026-12-21: "we want the wisps moving everywhere and talking with each other"): green is
 * melvin's, purple blindhustler's, red Zero's, blue mex's. Never still: round the hall over everyone's heads ({@link #roam}), then the stage's lights, each over its
 * own player ({@link #home}), and off to every gag of theirs ({@link #SEGS}). The model, its idle, the mouth while it talks and its body language are Groid World's own
 * (wisp/client/WispRenderer: the same numbers), its two faces and the small sad mouth used as the mod uses them. Pure functions of scene time.
 */
public final class Wisps {
    private Wisps() {}

    /** In the players' order ({@link Band.P}). {@code rgb}: its light; {@code rim}, {@code fill}: its bubble. */
    public enum W {
        GREEN(new float[]{0.45F, 1.0F, 0.55F}, 0x8FFFA0, 0x0A3C1C, 1.72F), PURPLE(new float[]{0.8F, 0.4F, 1.0F}, 0xD08FFF, 0x240A3C, 1.6F),
        RED(new float[]{1.0F, 0.35F, 0.35F}, 0xFF8F8F, 0x3C0A0A, 1.66F), BLUE(new float[]{0.36F, 0.89F, 0.92F}, 0x8FF0F2, 0x0A2E30, 1.85F);

        public final float[] rgb;
        public final int rim, fill;
        public final float pitch;

        W(float[] rgb, int rim, int fill, float pitch) { this.rgb = rgb; this.rim = rim; this.fill = fill; this.pitch = pitch; }

        public Band.P player() { return Band.P.values()[ordinal()]; }
    }

    /** Open at rest and puzzled; happy for friends; the small mouth only for being a lamp and for having blinked. */
    enum Face { OPEN, HAPPY, SHUT }

    enum E { SPIN(50), TWIRL(24), FLIP(20), NOD(24), SHAKE(24), HOP(14), BOUNCE(30), WIGGLE(30), LOOK(70), SCARED(160), DROOP(90);
        final int len;
        E(int len) { this.len = len; } }

    private static final double Y = FinaleSet.TOP;
    /** As the game draws it (2026-12-22, the user: "the wisps are way too big, look at how they are in game"). */
    static final float K = 0.8F;

    private record Seg(W w, float from, float to, float in, float out, Function<Float, Vec3> at, Function<Float, Vec3> look, Face face) {}

    private record Emote(W w, float at, E kind) {}

    private static final List<Seg> SEGS = new ArrayList<>();
    private static final List<Emote> EMOTES = new ArrayList<>();

    /** Where blue is a lamp: Helvar's table; and at the end, his bit of the bar. */
    static final Vec3 LAMP_ON = new Vec3(5.2, Y + 1.5, 574.1);
    /** Up off what it stands on, on its little stand. */
    private static final double STAND = 0.36 + 0.37;

    private static Vec3 v(double x, double up, double z) { return new Vec3(x, Y + up, z); }

    private static void go(W w, float from, float to, float in, float out, Function<Float, Vec3> at, Function<Float, Vec3> look, Face face) { SEGS.add(new Seg(w, from, to, in, out, at, look, face)); }

    private static void still(W w, float from, float to, float in, float out, Vec3 at, Vec3 look, Face face) { go(w, from, to, in, out, t -> at, t -> look, face); }

    private static void emote(W w, float at, E kind) { EMOTES.add(new Emote(w, at, kind)); }

    /** Along points at an even pace over [a, b]. */
    private static Function<Float, Vec3> fly(float a, float b, Vec3... p) {
        double[] cum = new double[p.length];
        for (int i = 1; i < p.length; i++) cum[i] = cum[i - 1] + p[i].distanceTo(p[i - 1]);
        return t -> {
            double s = Mth.clamp((t - a) / (b - a), 0, 1);
            s = (s < 0.7 ? s * 1.13 : 0.791 + 0.209 * (1 - Math.pow(1 - (s - 0.7) / 0.3, 2))) * cum[p.length - 1];
            int i = 1;
            while (i < p.length - 1 && cum[i] < s) i++;
            double f = Mth.clamp((s - cum[i - 1]) / Math.max(1e-6, cum[i] - cum[i - 1]), 0, 1), f2 = f * f, f3 = f2 * f;
            Vec3 p0 = p[Math.max(0, i - 2)], p1 = p[i - 1], p2 = p[i], p3 = p[Math.min(p.length - 1, i + 1)];
            return p1.scale(2).add(p2.subtract(p0).scale(f)).add(p0.scale(2).subtract(p1.scale(5)).add(p2.scale(4)).subtract(p3).scale(f2)).add(p1.scale(3).subtract(p0).subtract(p2.scale(3)).add(p3).scale(f3)).scale(0.5);
        };
    }

    static {
        W[] all = W.values();
        // in over his shoulder, once round the whole hall, and stopped dead in a row before everybody
        double[] row = {12.15, 13.95, 14.85, 13.05};             // green purple red blue, as they stand
        for (W w : all) {
            int i = w.ordinal();
            float a = WISPS + 2 + i * 4;
            go(w, WISPS - 4, THEYALL - 5, 0, 5, fly(a, THEYALL - 6, v(13.2 + 0.25 * i, 2.3 + 0.12 * i, 565.0), v(12.6 + 0.5 * i, 2.9, 571.5), v(5.0 + i, 4.4, 580), v(4.0 + i, 5.0, 591), v(14 + i, 5.2, 595), v(27 - i, 4.8, 590),
                    v(26 - i, 4.2, 579), v(row[i] + 2, 3.2, 574.4), v(row[i], 2.55 + 0.12 * (i % 2), 572.7)), null, Face.OPEN);
            still(w, THEYALL - 5, SEAT - 4, 5, 26, v(row[i], 2.55 + 0.12 * (i % 2), 572.7), v(13.5, 2.3, 592), Face.HAPPY);
        }
        emote(W.BLUE, THEYALL + 2, E.BOUNCE);
        emote(W.PURPLE, THEYALL + WTALK + 2, E.SPIN);
        emote(W.RED, THEYALL + 2 * WTALK + 2, E.TWIRL);
        emote(W.GREEN, THEYALL + 2 * WTALK + 24, E.HOP);
        // chasing each other over somebody else's table
        go(W.RED, SEAT + 6, SEAT + 40, 20, 24, fly(SEAT + 2, SEAT + 42, v(-1.0, 4.9, 571.2), v(3.4, 4.5, 571.0), v(8.6, 4.7, 571.6), v(14.4, 3.9, 572.8)), null, Face.HAPPY);
        go(W.PURPLE, SEAT + 14, SEAT + 48, 20, 24, fly(SEAT + 10, SEAT + 50, v(-1.0, 4.7, 571.2), v(3.4, 4.7, 571.2), v(8.6, 4.4, 571.4), v(14.4, 4.1, 572.8)), null, Face.HAPPY);
        // green hears about the twenty-four seconds from behind the Wither
        still(W.GREEN, GROUP + 40, SLIME - 8, 30, 26, v(5.0, 3.75, 577.6), v(3.6, 1.9, 579.4), Face.OPEN);
        emote(W.GREEN, FARMED + 8, E.LOOK);
        emote(W.GREEN, SECS + 14, E.DROOP);
        // all four behind the biggest thing they can find
        for (W w : all) {
            int i = w.ordinal();
            still(w, BOOM + 14, SCOOT, 16, 30, v(8.6 + 0.62 * i, 3.75 + 0.22 * (i % 2), 572.9), v(14, 0.8, 567), Face.OPEN);
            emote(w, BOOM + 28, E.SCARED);
            emote(w, BOOM + 68, E.SCARED);
        }
        // the lamp: his ledger, over his arm, very interesting; he starts to look up
        go(W.BLUE, LAMP - 6, LAMP_UP, 30, 0, fly(LAMP - 6, LAMP_UP - 6, v(7.6, 4.4, 577.0), v(6.6, 3.4, 575.6), LAMP_ON.add(-0.35, STAND + 0.55, 0.1), LAMP_ON.add(0, STAND, 0)), t -> LAMP_ON.add(-0.9, 0, -0.35), Face.HAPPY);
        emote(W.BLUE, LAMP + 28, E.NOD);
        still(W.BLUE, LAMP_UP, MICCALL, 0, 24, LAMP_ON.add(0, STAND, 0), LAMP_ON.add(0.4, STAND, 3), Face.OPEN);
        // it cannot be their night without them: a row in front of him, waiting
        for (W w : all) { int i = w.ordinal(); still(w, SOFT - 6, LIGHTS4 - 12, 16, 20, v(12.0 + new double[]{0, 2, 3, 1}[i], 3.75 + 0.1 * (i % 2), 600.2), v(13.5, 4.0, 604), i == 0 || i == 3 ? Face.HAPPY : Face.OPEN); }
        emote(W.BLUE, SOFT + 6, E.HOP);
        emote(W.GREEN, SOFT + 14, E.WIGGLE);
        emote(W.RED, ANN_NIGHT + 44, E.BOUNCE);
        emote(W.PURPLE, ANN_NIGHT + 38, E.TWIRL);
        // four small lights, and off to the stage with them
        for (W w : all) { int i = w.ordinal(); still(w, LIGHTS4 - 6, ANN_MEX - 28, 0, 30, v(new double[]{12.6, 16.2, 9.0, 19.8}[i], 4.1 + 0.3 * (i % 2), 592.4), v(13.5, 4, 604), Face.OPEN); }
        // ---- the song. What is junk?
        for (W w : all) {
            int i = w.ordinal();
            double[] x = {30.05, 31.0, 30.525, 31.475};
            int[] by = {JUNK, JUNK + 48, JUNK + 90, JUNK + 132};
            W[] who = {W.GREEN, W.RED, W.PURPLE, W.GREEN};
            go(w, JUNK - 2, WRESTLE4, 0, 0, t -> v(x[i], 1.42, 570.5), t -> {
                int n = 0;
                while (n < 3 && t >= by[n + 1]) n++;
                boolean me = who[n] == w || t >= JUNK + 148;
                return me ? v(x[i] + (30.75 - x[i]) * 0.5, 1.5, 573.4) : v(x[who[n].ordinal()], 1.5, 571.3);
            }, Face.OPEN);
            go(w, JUNK + 126, WRESTLE4, 0, 0, t -> v(x[i], 1.42, 570.5), t -> v(x[i] + (30.75 - x[i]) * 0.5, 1.5, 573.4), Face.HAPPY);
            emote(w, JUNK + 148 + i, E.BOUNCE);
        }
        emote(W.GREEN, JUNK + 4, E.WIGGLE);
        emote(W.RED, JUNK + 60, E.LOOK);
        emote(W.PURPLE, JUNK + 94, E.NOD);
        emote(W.GREEN, JUNK + 133, E.HOP);
        // green, delighted to meet Sirok
        go(W.GREEN, CHICKEN4 - 2, HOLA - 6, 0, 0, fly(CHICKEN4 + 14, CHICKEN4 + 34, v(3.5, 4.6, 581), v(0.8, 3.6, 582.6), v(-1.4, 2.5, 584.4)), t -> t < CHICKEN4 + 30 ? v(-3.4, 2.4, 587) : v(-3.4, 2.6, 586), Face.HAPPY);
        emote(W.GREEN, CHICKEN4 + 38, E.BOUNCE);
        // ---- no power: somebody has held up a light, and that gives them an idea: up over the whole hall
        Vec3[] lantern = {v(15.4, 4.9, 589.0), v(17.9, 5.5, 590.6), v(11.2, 4.95, 589.4), v(13.2, 4.75, 588.4)};
        for (W w : all) {
            int i = w.ordinal();
            go(w, LANTERNS - 2, BURST4, 0, 0, t -> lantern[i].add(0.35 * Math.sin(t * 0.031 + i * 2), 0.18 * Math.sin(t * 0.047 + i), 0.3 * Math.cos(t * 0.027 + i * 1.3)), t -> i == 3 ? lantern[2] : i == 2 ? lantern[3] : i == 0 ? lantern[3] : lantern[0], i == 1 ? Face.OPEN : Face.HAPPY);
        }
        emote(W.BLUE, REMEMBER4 + 2, E.LOOK);
        emote(W.GREEN, REMEMBER4 + 48, E.BOUNCE);
        // round the five as they go up, over their heads; and down the middle of the room with them before that
        for (W w : all) { int i = w.ordinal(); go(w, BACK4 + 20, UP4 + 40, 24, 30, t -> v(10.4 + 2.1 * i + 0.4 * Math.sin(t * 0.05 + i), 4.5 + 0.2 * Math.sin(t * 0.08 + i * 1.6), Mth.clamp(586.5 + 0.17 * (t - BACK4 - 42), 584, 598.2)), t -> v(10.4 + 2.1 * i, 2, Mth.clamp(584 + 0.17 * (t - BACK4 - 42), 582, 597)), Face.HAPPY); emote(w, UP4 + 6 + i * 5, i % 2 == 0 ? E.SPIN : E.BOUNCE); }
        // purple, in the middle of his ring
        go(W.PURPLE, SURF, TAP, 10, 10, t -> flamingo(t).add(ahead(t).scale(0.62)).add(0, 0.42, 0), t -> flamingo(t).add(ahead(t).scale(6)), Face.HAPPY);
        emote(W.PURPLE, SURF + 12, E.SPIN);
        // junk to you too
        still(W.GREEN, JUNKTOO - 2, SQUEEZE - 6, 0, 20, v(14.6, 4.05, 601.8), v(14.0, 3.7, 598), Face.HAPPY);
        emote(W.GREEN, JUNKTOO + 1, E.TWIRL);
        // the picture: each over their own player
        for (W w : all) {
            int i = w.ordinal();
            still(w, LENS + 12 + i * 3, END + 1, 12, 0, v(new double[]{12.1, 14.95, 10.65, 16.6}[i], 4.5 + 0.16 * (i % 2), 601.6), LENS_EYE, Face.HAPPY);
            emote(w, LENS + 16 + i * 3, i % 2 == 0 ? E.WIGGLE : E.TWIRL);
        }
    }

    private static float ramp(float t, float a, float b) { return Mth.clamp((t - a) / Math.max(1e-3F, b - a), 0, 1); }

    private static double smooth(double u) { return u * u * (3 - 2 * u); }

    /** Round the hall over everybody's heads, each its own way. */
    static Vec3 roam(W w, float t) {
        int i = w.ordinal();
        double a = t * 0.02 + i * 1.62 + 0.5 * Math.sin(t * 0.013 + i);
        return new Vec3(13.5 + (9.5 + 3 * Math.sin(t * 0.017 + i * 2)) * Math.cos(a), Y + 4.7 + 0.8 * Math.sin(t * 0.05 + i * 1.7) + 0.35 * Math.sin(t * 0.13 + i), 581.5 + (7 + 2 * Math.cos(t * 0.019 + i)) * Math.sin(a));
    }

    /** Over its own player, a little out in front: the stage's light. */
    static Vec3 home(W w, float t) {
        Vec3 p = Band.place(w.player(), t);
        int i = w.ordinal();
        return new Vec3(p.x + 0.5 * Math.sin(t * 0.033 + i * 2), Y + 6.4 + 0.25 * Math.sin(t * 0.051 + i), p.z - 2.3 + 0.35 * Math.cos(t * 0.029 + i));
    }

    /** The Helium Flamingo (the relic, its own model): blindhustler's, over the crowd. */
    public static Vec3 flamingo(float t) {
        double u = (t - SURF) / (TAP - SURF);
        return v(20.6 - 9.5 * u, 3.45 + 0.14 * Math.sin(t * 0.21), 592.4 - 1.6 * u);
    }

    /** The way it goes. */
    private static Vec3 ahead(float t) { return flamingo(t + 2).subtract(flamingo(t - 2)).multiply(1, 0, 1).normalize(); }

    public static boolean flamingoShown(float t) { return t >= SURF && t < TAP; }

    /** Up in the lights or not: they come in with him; dark when the house is, and with the power. */
    public static boolean shown(W w, float t) {
        int i = w.ordinal();
        if (t < WISPS || t >= END) return false;
        if (t >= DIM + 10 && t < LIGHTS4 + i * 5) return false;
        if (t >= DARK4 + 10 && t < LANTERNS + 7 * i) return false;
        return true;
    }

    /** On Helvar's table as a lantern (blue): from the moment he starts to look up until the trumpeter calls. */
    public static boolean lantern(W w, float t) { return w == W.BLUE && t >= LAMP_UP && t < MICCALL; }

    public static Vec3 at(W w, float t) {
        Vec3 p = t < ANN_MEX - 28 ? roam(w, t) : home(w, t);
        for (Seg s : SEGS) {
            if (s.w != w || s.at == null || t < s.from - s.in || t >= s.to + s.out) continue;
            double k = (s.in <= 0 ? 1 : smooth(ramp(t, s.from - s.in, s.from))) * (s.out <= 0 ? 1 : 1 - smooth(ramp(t, s.to, s.to + s.out)));
            p = p.lerp(s.at.apply(t), k);
        }
        return p;
    }

    private static Seg seg(W w, float t) {
        Seg r = null;
        for (Seg s : SEGS) if (s.w == w && s.at != null && t >= s.from - s.in * 0.4F && t < s.to + s.out * 0.3F) r = s;
        return r;
    }

    private static Face face(W w, float t) {
        Face f = Face.OPEN;
        for (Seg s : SEGS) if (s.w == w && t >= s.from && t < s.to) f = s.face;
        return f;
    }

    private static Vec3 dir(W w, float t) {
        Seg s = seg(w, t);
        Vec3 look = s == null || s.look == null ? null : s.look.apply(t), d = look != null ? look.subtract(at(w, t)) : at(w, t + 2).subtract(at(w, t - 2));
        d = new Vec3(d.x, 0, d.z);
        return d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
    }

    public static float yaw(W w, float t) {
        Vec3 sum = Vec3.ZERO;
        for (int i = -3; i <= 3; i++) sum = sum.add(dir(w, t + i * 1.5F));
        return OfrendaBlocking.yawTo(Vec3.ZERO, sum.lengthSqr() < 1e-4 ? dir(w, t) : sum);
    }

    private static double tri(double u) { return u < 0.5 ? 2 * u : 2 - 2 * u; }

    static void draw(float t, List<Drawn> out) {
        for (W w : W.values()) if (shown(w, t)) out.add(drawn(w, t));
        if (flamingoShown(t)) {
            Vec3 at = flamingo(t), d = at.subtract(flamingo(t - 3));
            float yaw = OfrendaBlocking.yawTo(Vec3.ZERO, d);
            Matrix4f root = new Matrix4f().rotateY((float) Math.toRadians(-yaw)).rotateZ((float) (0.07 * Math.sin(t * 0.17))).scale(0.11F).rotateX((float) Math.PI);
            out.add(new Drawn("flamingo", at, Puppet.pose("flamingo", root, b -> null, null), Math.max(0.75F, Show.level(at, t)), 0xFFFFFF, 1F));
        }
    }

    private static Drawn drawn(W w, float t) {
        Face f = face(w, t);
        boolean lamp = lantern(w, t), off = false;
        double age = t + 17 * w.ordinal(), sec = age / 20;
        // the mod's own idle: a slow tilt from corner to corner, a bob, the tail
        double rx = 0, rz = 0, y = 0, tail = 1, ry = 0;
        float mouthY = f == Face.SHUT ? 0.34F : 1;
        if (!lamp) {
            double[][] c = {{8, 8}, {8, -8}, {-8, -8}, {-8, 8}};
            int i = (int) Math.floor(sec) & 3;
            double u = smooth(sec - Math.floor(sec));
            rx = Math.toRadians(Mth.lerp(u, c[i][0], c[(i + 1) & 3][0]));
            rz = Math.toRadians(Mth.lerp(u, c[i][1], c[(i + 1) & 3][1]));
            y = -0.7 * tri(sec - Math.floor(sec));
            tail = 1 + 0.25 * tri((sec / 2) % 1);
        }
        for (Emote e : EMOTES) {
            double n = t - e.at, x = n / e.kind.len, ease = Math.sin(Math.PI * Mth.clamp(x, 0, 1));
            if (e.w != w || x < 0 || x >= 1) continue;
            switch (e.kind) {
                case SPIN -> ry += smooth(x) * Math.PI * 2;
                case TWIRL -> ry += smooth(x) * Math.PI * 4;
                case FLIP -> { rx += x * Math.PI * 2; y -= ease * 4; }
                case NOD -> rx += Math.sin(n * 0.8) * 0.35 * (1 - x);
                case SHAKE -> ry += Math.sin(n * 0.9) * 0.45 * (1 - x);
                case HOP, BOUNCE -> { double h = Math.abs(Math.sin(x * Math.PI * (e.kind == E.HOP ? 1 : 3))); y -= 3 * h; tail *= 1 + 0.25 * h; }
                case WIGGLE -> rz += Math.sin(n * 0.9) * 0.3 * (1 - x);
                case LOOK -> ry += Math.sin(n * 0.09) * 0.9 * Math.sin(x * Math.PI);
                case SCARED -> { ry += 0.09 * Math.sin(n * 2.7) * Math.min(1, ease * 3); rz += 0.05 * Math.sin(n * 3.3); y += 0.6 * Math.min(1, ease * 3); }
                case DROOP -> { rx += 0.45 * ease; y += 1.5 * ease; }
            }
        }
        boolean talking = Bubbles.talking("wisp:" + w, t), open = !talking || Math.sin(age * 1.9) > -0.2 && Math.sin(age * 0.6) > -0.6;
        String show = f == Face.HAPPY ? "happy" : f == Face.SHUT ? "shut" : "open";
        double frx = rx, fry = ry, frz = rz, fy = y, ft = tail;
        Matrix4f root = new Matrix4f().rotateY((float) Math.toRadians(-yaw(w, t))).scale(K / 16F).rotateX((float) Math.PI);
        java.util.Map<String, Matrix4f> bones = new java.util.HashMap<>();
        List<Puppet.Placed> parts = Puppet.pose("wisp_" + w.name().toLowerCase(java.util.Locale.ROOT), root, b -> switch (b) {
            // a lantern, for now; and then the lantern has eyes
            case "tail" -> lamp ? Puppet.HIDE : null;
            case "body" -> new Turn((float) frx, (float) fry, (float) frz, 0, (float) fy, 0, 1);
            case "open", "happy", "shut" -> !lamp && b.equals(show) ? null : Puppet.HIDE;
            case "open_eyes", "happy_eyes", "shut_eyes" -> lamp && (t < LAMP_EYES || !b.equals("open_eyes")) ? Puppet.HIDE : null;
            case "mouth" -> open && !lamp ? new Turn(0, 0, 0, 0, mouthY < 1 ? 0.99F : 0, 0, mouthY < 1 ? 0.55F : 1) : Puppet.HIDE;
            default -> null;
        }, bones);
        // one body, top and bottom (the user: "they arent 2 arts they are 1 whole part"): the tail stretches from where it hangs on, as the mod's own scale does, and never comes off
        Matrix4f hung = bones.get("tail");
        for (Puppet.Placed p : parts) if (p.at() == hung) p.at().scale(1, (float) ft, 1);
        return new Drawn("wisp:" + w, at(w, t), parts, off ? 0.3F : 1F, 0xFFFFFF, off ? 0.75F : 1F);
    }

    /** How bright its light is on what is round it: a glow in a lit room, the only light there is in the dark. */
    static float light(W w, float t) {
        if (!shown(w, t)) return 0;
        float dark = t < DIM ? 0 : 1 - Mth.clamp(Show.house(t), 0, 1);
        return (0.12F + 0.95F * dark) * (0.92F + 0.08F * (float) Math.sin(t * 0.2 + w.ordinal()));
    }

    /** How far it is lighting its player from over the stage: 0 away on some business of its own. */
    static float beam(W w, float t) {
        if (t < ANN_MEX - 28 || t >= LASTHIT + 60 || !shown(w, t)) return 0;
        return 1 - Mth.clamp((float) (at(w, t).distanceTo(home(w, t)) - 0.6) / 1.2F, 0, 1);
    }
}
