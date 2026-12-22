package com.groid.papon.finale;

import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Part;
import com.groid.papon.finale.Puppet.Placed;
import com.groid.papon.finale.Puppet.Turn;
import com.groid.papon.finale.Rope.Prop;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act IV's show round the four ({@link Band}): the record's clock, the lights (the house's, the stage's, each player's spot, the beams off
 * the truss), the title cards, Ignis at the bar and on the floor (his own rig, posed here: the user, "you never animated him too"), the two
 * has-beens at the breaker, and the stage's things. Pure functions of scene time, read by the game, the simulator and the animatic alike.
 */
public final class Show {
    private Show() {}

    private static final double Y = FinaleSet.TOP;

    // ------------------------------------------------------------------ the record

    /** Seconds into the record (held at its cut through the blackout). */
    public static double sec(float t) { return t < SONG ? 0 : t < POWEROFF ? (t - SONG) / 20.0 : t < RESUME ? Beat.SPLIT : Beat.SPLIT + (t - RESUME) / 20.0; }

    public static boolean playing(float t) { return t >= SONG && t < POWEROFF || t >= RESUME && sec(t) < 190.5; }

    /** The room's clap in the dark, 0 the hands together .. 1 apart (a clap every CLICK_T from CLAPPING). */
    public static float clapping(float t) {
        if (t < CLAPPING) return 0.6F;
        double u = (t - CLAPPING) / CLICK_T;
        return (float) Math.min(1, 1.3 * Math.sin(Math.PI * (u - Math.floor(u))));
    }

    /** The hits the fire goes up on. */
    static final int[] BLASTS = {at(134.41), at(152.17), at(167.6), at(188.47)};
    /** The hits the lights jump on besides. */
    private static final double[] ACCENTS = {5.41, 10.77, 48.12, 60.04, 94.65, 107.35, 134.41, 152.17, 167.6, 178.2, 188.47};

    static float accent(double s) { return Beat.ring(ACCENTS, s, 0.9); }

    // ------------------------------------------------------------------ the lights

    /** The hall's own light, 1 before the show. */
    static float house(float t) {
        if (t < DIM) return 1;
        if (t >= POWEROFF && t < RESUME) return t < THROW ? 0.1F + 0.2F * ramp(t, READY - 6, READY) : Mth.lerp(ramp(t, THROW + 20, RESUME), 0.3F, 0.5F);
        if (t < SONG) return Mth.lerp(ramp(t, DIM, DIM + 22), 1, 0.3F);
        double s = sec(t);
        if (t >= LASTHIT) return Mth.lerp(ramp(t, LASTHIT, LASTHIT + 14), 0.7F, 1F);
        return 0.5F + 0.2F * (float) Band.heat(s) + 0.3F * accent(s);
    }

    /** The bar keeps its lanterns until the power goes. */
    static float bar(float t) { return t >= POWEROFF && t < RESUME ? house(t) : t < DIM ? 1 : 0.95F; }

    /** The stage: dark for the introductions but for their spots, up on the first hit, breathing with the song. */
    static float stage(float t) {
        if (t < DIM) return 1;
        if (t >= POWEROFF && t < RESUME) return t < THROW ? house(t) : Mth.lerp(ramp(t, THROW + 2, RESUME), 0.2F, 0.6F);
        if (t < SONG) return Mth.lerp(ramp(t, DIM, DIM + 22), 1, 0.3F) + (t >= ANN_GO ? 0.3F * ramp(t, ANN_GO, ANN_GO + 30) : 0);
        double s = sec(t);
        if (s < 5.4) return 0.55F;
        if (t >= LASTHIT) return 1.35F;
        return Math.min(1.7F, 0.75F + 0.35F * (float) Band.heat(s) + 0.18F * Beat.pulse(s) + 0.45F * accent(s));
    }

    private static final float[] WHITE = {1, 1, 1}, BLUE = {0.5F, 0.62F, 1.15F}, AMBER = {1.12F, 0.86F, 0.55F}, RED = {1.15F, 0.55F, 0.5F}, VIOLET = {0.86F, 0.58F, 1.12F}, TEAL = {0.5F, 1.0F, 0.98F};

    /** The stage's colour by the song's sections. */
    static float[] wash(float t) {
        if (t < SONG || t >= POWEROFF && t < RESUME) return WHITE;
        double s = sec(t);
        if (s < 5.4) return BLUE;
        if (s < 21) return AMBER;
        if (s < 36.3) return TEAL;
        if (s < 47.4) return VIOLET;
        if (s < 59.3) return RED;
        if (s < 69.2) return AMBER;
        if (s < 84) return BLUE;
        if (s < 94.65) return VIOLET;
        if (s < 107.3) return RED;
        if (s < 134.4) return BLUE;
        if (s < 148) return VIOLET;
        if (s < 167.6) return TEAL;
        return t >= LASTHIT ? WHITE : AMBER;
    }

    /** What the stage's lamps (z over the stage and the pit) and the dark add to it: {r, g, b}, on top of {@link #light}. */
    public static float[] glow(Vec3 at, float t) {
        if (t < DIM || at.z < FinaleSet.VENUE_Z0 || t >= END) return new float[]{0, 0, 0};
        float[] keys = keys(at, t);
        if (t >= POWEROFF + 6 && t < THROW + 10) return new float[]{0.05F + keys[0], 0.07F + keys[1], 0.13F + keys[2]};  // night, not nothing
        float near = at.z >= 599.6 ? 1 : (float) Mth.clamp((at.z - 580) / 19, 0, 1) * 0.75F + 0.12F, k = near * 0.24F * stage(t);
        float[] w = wash(t);
        return new float[]{k * w[0] + keys[0], k * w[1] + keys[1], k * w[2] + keys[2]};
    }

    /** A lamp of its own over a gag on the floor, for as long as the cut to it: a soft ball of light. */
    public record Key(double x, double y, double z, double r, float from, float to, float[] rgb) {}

    private static final float[] GAG_WARM = {0.5F, 0.38F, 0.24F}, GAG_COLD = {0.16F, 0.2F, 0.3F}, GAG_PARTY = {0.55F, 0.36F, 0.42F}, SPOT = {0.62F, 0.58F, 0.5F};
    public static final List<Key> KEYS = List.of(
            new Key(13.5, Y + 4.6, 605.6, 4, IN_MEX - 2, SONG, SPOT), new Key(8.4, Y + 3.6, 602.6, 3.2, IN_ZERO - 2, SONG, SPOT), new Key(19.3, Y + 3.6, 602.6, 3.4, IN_BLIND - 6, Ofrenda.at(5.4), SPOT), new Key(13.5, Y + 3.8, 602, 3.2, IN_MELVIN - 2, SONG, SPOT),
            new Key(4.4, Y + 2, 575, 5.5, Ofrenda.at(26), SLAM + 60, GAG_WARM), new Key(-4.5, Y + 2, 591, 6, CHICKEN - 30, CHICKEN + 70, GAG_WARM), new Key(24, Y + 2, 594, 6.5, LIMBO - 20, LIMBO + 80, GAG_WARM),
            new Key(2.6, Y + 2.4, 570.5, 5, READY - 10, SCREECH, GAG_COLD), new Key(5, Y + 2.6, 575, 5, SCREECH, SAG, new float[]{0.5F, 0.6F, 0.85F}), new Key(28.4, Y + 4, 603.4, 5, SCREECH - 4, THROW + 30, GAG_COLD),
            new Key(14.4, Y + 2.2, 584.6, 8, TAP - 60, FLASH4, GAG_PARTY), new Key(4.4, Y + 2.4, 575, 5, PAID - 40, PAID + 50, new float[]{1.0F, 0.78F, 0.55F}), new Key(-5, Y + 2.4, 576, 5.5, LASTHIT, FLASH4, GAG_WARM));

    static float[] keys(Vec3 at, float t) {
        float[] c = new float[3];
        for (Key k : KEYS) {
            if (t < k.from || t >= k.to) continue;
            double d = Math.sqrt((at.x - k.x) * (at.x - k.x) + (at.y - k.y) * (at.y - k.y) + (at.z - k.z) * (at.z - k.z)) / k.r;
            if (d < 1) for (int i = 0; i < 3; i++) c[i] += k.rgb[i] * (float) ((1 - d * d) * (1 - d * d));
        }
        return c;
    }

    /** How lit something is by where it stands: {r, g, b}, multiplied over its ordinary light. */
    public static float[] light(Vec3 at, float t) {
        if (t < DIM || at.z < FinaleSet.VENUE_Z0 || t >= END) return WHITE;
        if (at.z >= 599.6) {
            float k = stage(t);
            float[] w = wash(t);
            return new float[]{k * w[0], k * w[1], k * w[2]};
        }
        if (at.z < 574.6 && at.x > 16) { float k = bar(t); return new float[]{k, k * 0.96F, k * 0.88F}; }
        // the pit catches the stage's light
        float k = house(t), near = (float) Mth.clamp((at.z - 588) / 11, 0, 1) * 0.35F * stage(t);
        float[] w = wash(t);
        return new float[]{k + near * w[0], k + near * w[1], k + near * w[2]};
    }

    private static final int[] IN = {IN_MELVIN, IN_BLIND, IN_ZERO, IN_MEX};

    /** Each player's own spot, 0..1. */
    static float spot(Band.P p, float t) {
        if (t < DIM) return 0;
        if (t < SONG) {
            int in = IN[p.ordinal()] - (p == Band.P.MELVIN ? 18 : p == Band.P.BLIND ? 24 : p == Band.P.ZERO ? 9 : 4);
            return t < in ? 0 : t < ANN_GO - 10 && t > IN[p.ordinal()] + 52 ? 0.55F : 1;
        }
        double s = sec(t);
        if (t >= POWEROFF && t < RESUME) return p == Band.P.MELVIN ? 0.5F * ramp(t, OFFER - 10, OFFER) : 0;
        if (s < 5.4) return p == Band.P.BLIND ? 1 : 0;
        if (s >= 107.4 && s < 115.2) return p == Band.P.BLIND ? 1 : 0.15F;
        if (s >= 115.1 && s < 124) return p == Band.P.MELVIN ? 1 : 0;
        return p == Band.P.MELVIN ? 0.7F : 0.35F;
    }

    static float lit(Band.P p, float t) {
        float s = Math.max(stage(t), spot(p, t));
        return Mth.clamp((0.25F + 0.75F * s) * (0.92F + 0.08F * (playing(t) ? Beat.pulse(sec(t)) : 0)), 0.4F, 1F);
    }

    static int tint(Band.P p, float t) {
        // a spot is white; without it they take a third of the stage's colour
        float[] w = wash(t);
        float k = 0.4F * (1 - spot(p, t));
        return rgb(Mth.lerp(k, 1, w[0]), Mth.lerp(k, 1, w[1]), Mth.lerp(k, 1, w[2]));
    }

    private static int rgb(float r, float g, float b) { return (int) (255 * Mth.clamp(r, 0, 1)) << 16 | (int) (255 * Mth.clamp(g, 0, 1)) << 8 | (int) (255 * Mth.clamp(b, 0, 1)); }

    /** The lamps on the truss. */
    static final Vec3[] LAMPS = {new Vec3(3.5, Y + 9.4, 601.2), new Vec3(7.5, Y + 9.4, 601.2), new Vec3(11.5, Y + 9.4, 601.2), new Vec3(15.5, Y + 9.4, 601.2), new Vec3(19.5, Y + 9.4, 601.2), new Vec3(23.5, Y + 9.4, 601.2)};

    /** Where a lamp points: sweeping the pit and the stage with the song. */
    static Vec3 lampAt(int i, float t) {
        double c = Beat.count(sec(t)), a = c * Math.PI / 8 + i * 1.05;
        boolean out = Band.heat(sec(t)) > 0.65;
        Vec3 l = LAMPS[i];
        return out ? new Vec3(l.x + 6.5 * Math.sin(a), Y + 0.2, 594.5 + 4.5 * Math.cos(a * 0.7 + i)) : new Vec3(l.x + 2.0 * Math.sin(a), Y + 2.05, 605 + 1.5 * Math.cos(a));
    }

    static float[] lampRgb(int i, float t) {
        float[][] c = {{1.0F, 0.35F, 0.3F}, {1.0F, 0.75F, 0.3F}, {0.35F, 0.6F, 1.0F}, {0.8F, 0.4F, 1.0F}, {0.3F, 1.0F, 0.85F}};
        return c[Math.floorMod(i + (int) Math.floor(Beat.count(sec(t)) / 8), c.length)];
    }

    static float lamps(float t) {
        if (!playing(t) || sec(t) < 5.4) return 0;
        double s = sec(t);
        return (float) ((0.35 + 0.65 * Beat.pulse(s)) * (0.35 + 0.65 * Band.heat(s)) + 0.5 * accent(s));
    }

    // ------------------------------------------------------------------ the title cards

    /** A player's name on the screen, big: how much of it shows and how long it has been up. */
    public record Title(String name, String part, float alpha, float since) {}

    public static Title title(float t) {
        Band.P[] order = {Band.P.MEX, Band.P.ZERO, Band.P.BLIND, Band.P.MELVIN};
        int[] in = {IN_MEX, IN_ZERO, IN_BLIND, IN_MELVIN};
        for (int i = 0; i < 4; i++) if (t >= in[i] + 3 && t < in[i] + 48) return new Title(order[i].title, order[i].part, Math.min(ramp(t, in[i] + 3, in[i] + 8), 1 - ramp(t, in[i] + 42, in[i] + 48)), t - in[i] - 3);
        return null;
    }

    /** The picture the Harbinger takes: the flash, and the frame it is held in. */
    public static float flash(float t) { return t < FLASH4 ? 0 : (float) Math.pow(1 - Mth.clamp((t - FLASH4) / 22F, 0, 1), 1.6); }

    public static boolean photo(float t) { return t >= FLASH4; }

    // ------------------------------------------------------------------ Ignis

    private static double w(float t, float a, float b, float c, float d) { return OfrendaBlocking.Cam01.window(t, a, b, c, d); }

    /** Every joint of him by the clock. Degrees in the model's own terms: rx - swings an arm forward and up, the right arm's rz + is out;
     *  the head's ry + turns it to his right (Papon, at the bar). */
    /** The toast: his arm's six angles (upper arm, forearm) that bring his glass to Papon's, found once. */
    private static double[] toast;

    /** From {@code a} toward the toast's angles from {@code i} on, by {@code k}. */
    private static Turn toward(double k, int i, Turn a) {
        if (k <= 0) return a;
        double[] q = toast();
        return Turn.of(Mth.lerp(k, Math.toDegrees(a.rx()), q[i]), Mth.lerp(k, Math.toDegrees(a.ry()), q[i + 1]), Mth.lerp(k, Math.toDegrees(a.rz()), q[i + 2]));
    }

    private static synchronized double[] toast() {
        if (toast != null) return toast;
        double[] rest = {-50, -4, 20, -60, 0, 0}, q = rest.clone();
        Vec3 to = Room.glass(CLINK).add(-0.2, 0.32, -0.12);
        toast = q;
        double best = missed(q, rest, to);
        for (double step = 24; step > 0.4; step *= 0.7)
            for (int n = 0; n < 3; n++) for (int i = 0; i < 6; i++) for (int d = -1; d <= 1; d += 2) {
                q[i] += d * step;
                double now = missed(q, rest, to);
                if (now < best) best = now; else q[i] -= d * step;
            }
        ignisAt = -1;
        return toast;
    }

    private static double missed(double[] q, double[] rest, Vec3 to) {
        ignisAt = -1;
        double e = ignisHand(CLINK).distanceToSqr(to) * 40;
        for (int i = 0; i < 6; i++) e += (q[i] - rest[i]) * (q[i] - rest[i]) * 2e-5;
        return e;
    }

    private static Turn ignisBone(String b, float t) {
        if (b.equals("sword") || b.equals("shield_root")) return Puppet.HIDE;
        double breath = Math.sin(t * 0.09), sway = Math.sin(t * 0.047 + 1);
        double s = sec(t), c = Beat.count(s), beat = playing(t) ? Beat.pulse(s) : 0, tap = playing(t) ? Math.sin(Math.PI * c) : 0;
        double floor = t >= TAP - 60 && t < FLASH4 ? 1 : 0;                                                              // on the dance floor
        double clapUp = w(t, CLAP - 18, CLAP - 6, CLAP - 5, CLAP - 1), clapOn = w(t, CLAP - 5, CLAP - 1, CLAP + 18, CLAP + 30);
        double two = w(t, TWO - 8, TWO, TWO + 16, TWO + 26), take = w(t, LIFT - 8, LIFT + 2, HOLDDRINK + 30, HOLDDRINK + 44);
        double clink = w(t, CLINK - 12, CLINK - 2, CLINK + 3, CLINK + 12), sip = w(t, CLINK + 16, CLINK + 24, CLINK + 36, CLINK + 46), laugh = w(t, LAUGH - 2, LAUGH + 6, CLINK - 14, CLINK - 6);
        double him = Math.max(w(t, CLAP - 4, CLAP + 4, TWO - 2, TWO + 6), Math.max(w(t, SOULFIRE, SOULFIRE + 8, CLINK + 10, CLINK + 18), w(t, HOLDDRINK - 6, HOLDDRINK + 2, GOES + 26, GOES + 40)));
        double talk = t >= CHANGED && t < CHANGED + 34 ? Math.sin((t - CHANGED) * 1.15) * Math.sin(Math.PI * (t - CHANGED) / 34) : 0, ha = laugh * Math.sin((t - LAUGH) * 1.5);
        double listen = w(t, WHYSTART, WHYSTART + 8, LAUGH - 8, LAUGH), nod = listen * Math.max(0, Math.sin((t - WHYSTART) * 0.21)) * 5;
        double still = 1 - floor;
        return switch (b) {
            case "root" -> Turn.of(0, 7 * tap * floor, 0).move(3.0 * tap * floor, -(3.2 * (1 - beat) * floor) + 0.6 * beat * still, 0);
            case "upperbody" -> Turn.of(5 * still + 1.2 * breath - 9 * laugh + 2.5 * ha + 5 * clapOn + 2.0 * beat * still - 4 * clink, 14 * him * still + 10 * Math.max(clapUp, clapOn) - 12 * tap * floor, 2 * sway + 7 * tap * floor - 5 * him * still);
            case "head" -> Turn.of(8 * still - 28 * laugh + 5 * ha + 5 * talk + nod + 4 * beat * (1 - him) - 24 * sip + (t < CLAP ? 6 : 0) - 4 * floor, 46 * him * still - 6 * tap * floor, 7 * listen - 5 * laugh + 8 * tap * floor + 3 * talk);
            // the right one, Papon's side: up and round for the clap, down on his back; the glass, lifted, clinked, drunk
            case "right_arm" -> toward(clink, 0, Turn.of(-18 * still + 2 * breath - 62 * clapUp + 34 * clapOn - 34 * take - 14 * clink - 26 * sip - (62 + 26 * beat) * floor, 10 * clapOn - 4 * take + 10 * clink + 34 * sip, 6 + 30 * clapUp + 62 * clapOn + 2 * take + 16 * clink + (26 + 10 * tap) * floor));
            case "right_hand" -> toward(clink, 3, Turn.of(-26 * still - 18 * clapUp + 8 * clapOn - 46 * take + 18 * clink - 34 * sip - 62 * floor, 0, 4 - 10 * clapOn));
            case "right_fist" -> Turn.of(10 * clapOn, 0, 0);
            // the left: on the bar; two fingers for the barman; on his knee when he laughs
            case "left_arm" -> Turn.of(-4 * still - 2 * breath - 82 * two + 12 * laugh - (62 + 26 * (1 - beat)) * floor, -8 * two, -6 - 8 * two - 14 * laugh - (26 - 10 * tap) * floor);
            case "left_hand" -> Turn.of(-12 * still - 26 * two - 20 * laugh - 62 * floor, 0, -4);
            case "bodycore" -> Turn.of(0, t * 3.2, 0);
            case "lowerbody" -> Turn.of(2 * sway, 0, -6 * tap * floor);
            default -> b.startsWith("fire") ? new Turn(0, 0, 0, 0, 0, 0, (float) (1 + 0.12 * Math.sin(t * 0.5 + b.hashCode()))) : null;
        };
    }

    private record Posed(List<Placed> parts, Map<String, Matrix4f> bones, Vec3 at) {}

    private static float ignisAt = -1;
    private static Posed ignisPose;

    private static synchronized Posed ignis(float t) {
        if (ignisPose != null && ignisAt == t) return ignisPose;
        Rope.Who w = Rope.who("ignis");
        Rope.Act a = w.act(t);
        Map<String, Matrix4f> bones = new HashMap<>();
        List<Placed> parts = Puppet.pose("ignis", Puppet.root(a.yaw(), IGNIS_K), b -> ignisBone(b, t), bones);
        ignisPose = new Posed(parts, bones, a.at());
        ignisAt = t;
        return ignisPose;
    }

    /** His rig stands 3.1 blocks with its horns at 1: at the bar he is not quite a block over Papon. */
    static final float IGNIS_K = 0.86F;

    /** Ignis is drawn by his rig here, not as the mob (client/LineCast, the animatic). */
    public static boolean ignisRig(float t) { return t >= ROOM - 4 && t < END; }

    /** The end of his right fist, where his glass is. */
    public static Vec3 ignisHand(float t) {
        Posed p = ignis(t);
        Vector3f o = p.bones.get("right_fist").transformPosition(new Vector3f(0, 5.5F, -5.5F));
        return p.at.add(o.x, o.y, o.z);
    }

    public static Vec3 ignisHead(float t) {
        Posed p = ignis(t);
        Vector3f o = p.bones.get("head").transformPosition(new Vector3f(0, -4F, -2F));
        return p.at.add(o.x, o.y, o.z);
    }

    // ------------------------------------------------------------------ the two who used to be scary

    /** At the breaker on the wall at the stage's side: the dweller, and the man from the fog behind it. */
    public static final Vec3 BREAKER = new Vec3(30.97, Y + 2.7, 605.0), DWELLER = new Vec3(28.5, Y + 2, 604.0), FOGMAN = new Vec3(29.2, Y + 2, 606.3);

    /** The dweller's chest. */
    public static Vec3 dweller(float t) { return DWELLER.add(0, 1.5, 0); }

    public static boolean hasBeens(float t) { return t >= at(110.0) && t < END; }

    private static Turn dwellerBone(String b, float t) {
        double pull = w(t, POWEROFF - 14, POWEROFF - 6, POWEROFF + 8, POWEROFF + 16) + w(t, THROW - 12, THROW - 4, THROW + 8, THROW + 16), scream = w(t, SCREECH - 1, SCREECH + 3, SAG - 34, SAG - 14), sag = w(t, SAG - 14, SAG + 6, OFFER + 14, OFFER + 26);
        double shake = scream * Math.sin(t * 2.6), happy = t >= RESUME ? 1 : 0, c = Beat.count(sec(t)), beat = happy * Beat.pulse(sec(t)), blink = Math.sin(t * 0.06);
        return switch (b) {
            case "upperbody" -> Turn.of(-16 * scream + 24 * sag + 3 * blink + 14 * beat, 4 * shake, 0);
            case "neck" -> Turn.of(12 * sag - 10 * scream, 0, 0);
            case "head" -> Turn.of(18 * sag - 12 * scream + 16 * beat, 7 * shake, 6 * shake + 8 * happy * Math.sin(Math.PI * c));
            case "jaw" -> Turn.of(34 * scream + 12 * happy, 0, 0);
            case "rightupperarm" -> Turn.of(-118 * scream - 96 * pull - 4 * sag - (120 + 30 * beat) * happy * (1 - Math.min(1, pull)), 0, 34 * scream + 24 * happy);
            case "leftupperarm" -> Turn.of(-118 * scream - 4 * sag - (120 + 30 * (1 - beat)) * happy, 0, -34 * scream - 24 * happy);
            case "rightlowerarm", "leftlowerarm" -> Turn.of(-34 * scream - 10 * sag - 22 * happy, 0, 0);
            case "base" -> new Turn(0, 0, 0, 0, (float) (-3.0 * happy * (1 - beat)), 0, 1);
            default -> null;
        };
    }

    private static final Part FOG_HEAD = Puppet.plain("fog/head", 0x050507, false, -4, -8, -4, 4, 0, 4), FOG_BODY = Puppet.plain("fog/body", 0x050507, false, -4, 0, -2, 4, 14, 2),
            FOG_ARM = Puppet.plain("fog/arm", 0x050507, false, -1.5F, -1, -1.5F, 1.5F, 15, 1.5F), FOG_LEG = Puppet.plain("fog/leg", 0x050507, false, -1.7F, 0, -1.7F, 1.7F, 14, 1.7F),
            FOG_EYE = Puppet.plain("fog/eye", 0xFFFFFF, true, -0.9F, -0.5F, -0.12F, 0.9F, 0.5F, 0);

    /** The man from the fog: a tall black shape with white eyes, off a few boxes. */
    private static void fogman(float t, List<Drawn> out) {
        double scream = w(t, SCREECH - 1, SCREECH + 5, SAG - 34, SAG - 14), sag = w(t, SAG - 14, SAG + 6, OFFER + 14, OFFER + 26), c = Beat.count(sec(t)), happy = t >= RESUME ? 1 : 0, beat = happy * Beat.pulse(sec(t));
        Matrix4f root = Puppet.root(hasYaw(t), 1.12F).translate(0, -4, 0);
        List<Placed> l = new ArrayList<>();
        Matrix4f body = new Matrix4f(root).translate(0, (float) (14 - 14 + beat * 1.2), 0).rotateX((float) Math.toRadians(16 * sag - 6 * scream + 8 * beat));
        l.add(new Placed(FOG_BODY, body));
        Matrix4f head = new Matrix4f(body).rotateX((float) Math.toRadians(26 * sag - 8 * scream + 14 * beat)).rotateZ((float) Math.toRadians(8 * happy * Math.sin(Math.PI * c)));
        l.add(new Placed(FOG_HEAD, head));
        for (int i = -1; i <= 1; i += 2) {
            l.add(new Placed(FOG_EYE, new Matrix4f(head).translate(i * 1.9F, -4, -4.05F).scale(1, (float) (1 - 0.55 * sag), 1)));
            double up = -150 * scream - (110 + 40 * (i > 0 ? beat : 1 - beat)) * happy;
            l.add(new Placed(FOG_ARM, new Matrix4f(body).translate(i * 5.6F, 1.5F, 0).rotateZ((float) Math.toRadians(-i * (4 + 26 * scream + 12 * happy))).rotateX((float) Math.toRadians(up))));
            l.add(new Placed(FOG_LEG, new Matrix4f(root).translate(i * 2.1F, 14, 0)));
        }
        out.add(new Drawn("fogman", FOGMAN, l, 1F, 0xFFFFFF, 1));
    }

    /** The two of them: at the wall until the lever is down, then out at the room. */
    private static float hasYaw(float t) { return Mth.rotLerp((float) (w(t, POWEROFF + 10, POWEROFF + 24, THROW - 26, THROW - 14) + (t >= RESUME ? 1 : 0)), -90F, 150F); }

    /** Where the switch is, degrees: up, thrown down at POWEROFF, back up at THROW. */
    static float lever(float t) { return (float) (150 * (ramp(t, POWEROFF - 3, POWEROFF + 1) - ramp(t, THROW - 2, THROW + 2))); }

    // ------------------------------------------------------------------ out

    /** Everyone posed by the scene itself, at a time. */
    public static List<Drawn> puppets(float t) {
        List<Drawn> out = new ArrayList<>();
        if (t < SHUT || t >= END) return out;
        Band.draw(t, out);
        Horns.draw(t, out);
        if (ignisRig(t)) {
            Posed p = ignis(t);
            float[] l = light(p.at, t);
            out.add(new Drawn("ignis", p.at, p.parts, Mth.clamp((l[0] + l[1] + l[2]) / 3F + 0.2F, 0.2F, 1F), 0xFFFFFF, 1));
        }
        if (hasBeens(t)) {
            out.add(new Drawn("dweller", DWELLER, Puppet.pose("cave_dweller", Puppet.root(hasYaw(t), 0.95F), b -> dwellerBone(b, t), null), Mth.clamp(light(DWELLER, t)[0], t >= SCREECH ? 0.85F : 0.45F, 1F), 0xFFFFFF, 1));
            fogman(t, out);
        }
        return out;
    }

    /** The stage's things: the amps, the truss and its lamps, the banner, his mic at the side, the breaker, the card in his hand. */
    static void props(float t, List<Prop> out) {
        for (double x : new double[]{7.4, 8.9, 18.1, 19.6}) out.add(new Prop("amp", new Vec3(x, Y + 2, 609.6), 180F, 0F, 0F, 1F));
        for (double x : new double[]{5.5, 9.5, 13.5, 17.5, 21.5}) out.add(new Prop("truss", new Vec3(x, Y + 9.8, 601.2), 0F, 0F, 0F, 1F));
        for (int i = 0; i < LAMPS.length; i++) {
            Vec3 d = (playing(t) ? lampAt(i, t) : LAMPS[i].add(0, -6, 3)).subtract(LAMPS[i]).normalize();
            // the lamp's mesh shines down its -y
            out.add(new Prop("lamp", LAMPS[i], (float) Math.toDegrees(Math.atan2(d.x, d.z)), (float) (Math.toDegrees(Math.acos(-d.y)) * -1), 0F, 1.3F));
        }
        out.add(new Prop("banner", new Vec3(13.5, Y + 6.2, 610.8), 180F, 0F, 0F, 1.1F));
        out.add(new Prop("breaker", BREAKER, -90F, 0F, 0F, 1F));
        out.add(new Prop("lever", BREAKER.add(-0.3, 0.9, 0), -90F, lever(t), 0F, 1F));
        if (t >= at(95)) out.add(new Prop("mic", Room.BACKUP_MIC, 180F, 0F, 0F, 1F));
        if (t >= CARD4 + 4 && t < ANN_FOUR + 40) {
            OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
            out.add(new Prop("card", g.local(1.05, 0.42, 1.12), g.yaw(), -30F, 0F, 1.5F));
        }
    }

    static float ramp(float t, float a, float b) { return (float) OfrendaBlocking.Cam01.ramp(t, a, b); }
}
