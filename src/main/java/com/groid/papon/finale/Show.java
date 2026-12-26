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
 * the truss), the title cards, Ignis at the bar (his own rig, posed here: the user, "you never animated him too"), and the stage's things. The four Wisps
 * are the players' spots ({@link Wisps#beam}), and all the light there is while the power is out. Pure functions of scene time, read by the game, the simulator and the animatic alike.
 */
public final class Show {
    private Show() {}

    private static final double Y = FinaleSet.TOP;

    // ------------------------------------------------------------------ the record

    /** Seconds into the record: it never stops (the power goes in its own quiet part). */
    public static double sec(float t) { return t < SONG ? 0 : Math.min((t - SONG) / 20.0, 193.6); }

    /** The band playing: from the first note until the last one has rung out. */
    public static boolean playing(float t) { return t >= SONG && t < LASTHIT + 40; }

    /** No power: Tremorzilla's tail to the drums coming back in. */
    static boolean dark(float t) { return t >= DARK4 && t < BURST4; }

    /** The hits the fire goes up on. */
    static final int[] BLASTS = {at(134.41), at(167.6), at(188.47)};
    /** The hits the lights jump on besides. */
    private static final double[] ACCENTS = {5.41, 10.77, 48.12, 60.04, 94.65, 107.35, 134.41, 152.17, 167.6, 178.2, 188.47};

    static float accent(double s) { return Beat.ring(ACCENTS, s, 0.9); }

    // ------------------------------------------------------------------ the lights

    /** The hall's own light, 1 before the show. */
    static float house(float t) {
        if (t < DIM) return 1;
        if (dark(t)) return Mth.lerp(ramp(t, DARK4, DARK4 + 6), 0.6F, 0.10F);
        if (t < SONG) return Mth.lerp(ramp(t, DIM, DIM + 22), 1, 0.38F);
        double s = sec(t);
        if (t >= LASTHIT) return Mth.lerp(ramp(t, LASTHIT, LASTHIT + 14), 0.8F, 1F);
        return 0.8F + 0.12F * (float) Band.heat(s) + 0.22F * accent(s);
    }

    /** The bar keeps its lanterns until the power goes. */
    static float bar(float t) { return dark(t) ? house(t) : t < DIM ? 1 : 0.95F; }

    /** The stage: dark for the introductions but for their spots, up on the first hit, breathing with the song. */
    static float stage(float t) {
        if (t < DIM) return 1;
        if (dark(t)) return house(t);
        if (t < SONG) return Mth.lerp(ramp(t, DIM, DIM + 22), 1, 0.3F) + (t >= ANN_GO ? 0.3F * ramp(t, ANN_GO, ANN_GO + 30) : 0);
        double s = sec(t);
        if (s < 5.4) return 0.55F;
        if (t >= LASTHIT) return 1.35F;
        return Math.min(1.7F, 0.84F + 0.35F * (float) Band.heat(s) + 0.45F * accent(s));
    }

    private static final float[] WHITE = {1, 1, 1}, BLUE = {0.5F, 0.62F, 1.15F}, AMBER = {1.12F, 0.86F, 0.55F}, RED = {1.15F, 0.55F, 0.5F}, VIOLET = {0.86F, 0.58F, 1.12F}, TEAL = {0.5F, 1.0F, 0.98F};

    /** The stage's colour by the song's sections. */
    static float[] wash(float t) {
        if (t < SONG || dark(t)) return WHITE;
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
        if (at.z < FinaleSet.VENUE_Z0 && t >= COAST && t < END) return keys(at, t);         // outside: the moon
        if (t < WISPS || t >= END) return new float[]{0, 0, 0};
        float[] keys = keys(at, t), wisp = wisps(at, t);
        if (t < DIM) return new float[]{keys[0] + wisp[0], keys[1] + wisp[1], keys[2] + wisp[2]};
        if (dark(t)) return new float[]{0.03F + keys[0] + wisp[0], 0.045F + keys[1] + wisp[1], 0.09F + keys[2] + wisp[2]};  // night, not nothing
        float near = at.z >= 599.6 ? 1 : (float) Mth.clamp((at.z - 580) / 19, 0, 1) * 0.75F + 0.12F, k = near * 0.24F * stage(t);
        float[] w = wash(t);
        return new float[]{k * w[0] + keys[0] + wisp[0], k * w[1] + keys[1] + wisp[1], k * w[2] + keys[2] + wisp[2]};
    }

    /** The four small lamps' light where something stands: soft and close with the lights up, right across the hall when there is nothing else. */
    static float[] wisps(Vec3 at, float t) {
        float[] c = new float[3];
        for (Wisps.W w : Wisps.W.values()) {
            float k = Wisps.light(w, t);
            if (k <= 0) continue;
            Vec3 l = Wisps.at(w, t);
            double r = dark(t) ? 13 : t >= DIM && t < SONG ? 6.5 : 3.2, d = Math.sqrt((at.x - l.x) * (at.x - l.x) + 0.55 * (at.y - l.y) * (at.y - l.y) + (at.z - l.z) * (at.z - l.z)) / r;
            if (d >= 1) continue;
            float a = k * (dark(t) ? 0.72F : t >= DIM && t < SONG ? 0.6F : 0.22F) * (float) ((1 - d * d) * (1 - d * d));
            for (int i = 0; i < 3; i++) c[i] += a * w.rgb[i];
        }
        return c;
    }

    /** How bright somebody is where they stand, 0..1: for what the scene draws itself. */
    static float level(Vec3 at, float t) {
        float[] l = light(at, t), g = glow(at, t);
        return Mth.clamp((l[0] + l[1] + l[2] + g[0] + g[1] + g[2]) / 3F, dark(t) ? 0.16F : 0.3F, 1F);
    }

    /** A lamp of its own over a gag on the floor, for as long as the cut to it: a soft ball of light. */
    public record Key(double x, double y, double z, double r, float from, float to, float[] rgb) {}

    private static final float[] WARM = {0.68F, 0.52F, 0.34F}, LIT = {1.0F, 0.82F, 0.62F}, COLD = {0.16F, 0.2F, 0.3F}, PARTY = {0.8F, 0.56F, 0.62F}, CANDLE_ = {0.32F, 0.2F, 0.1F}, SPOT = {0.55F, 0.52F, 0.46F}, MOON = {0.62F, 0.76F, 1F};
    /** The chandeliers up over the party until the lights go down for the introduction: nobody's joke is told in the dark. */
    private static final float[] HALL = {0.52F, 0.45F, 0.36F};
    public static final List<Key> KEYS = java.util.stream.Stream.concat(gags().stream(), java.util.stream.Stream.of(
            new Key(2, Y + 5, 577, 15, SHUT, DIM, HALL), new Key(18, Y + 5, 580, 15, SHUT, DIM, HALL), new Key(33, Y + 4, 577, 11, SHUT, DIM, HALL), new Key(13.5, Y + 4, 570, 9, SHUT, DIM, HALL),
            // the introductions: them, and who is looking at them
            new Key(13.5, Y + 4.6, 605.6, 4, IN_MEX - 2, SONG, SPOT), new Key(8.4, Y + 3.6, 602.6, 3.2, IN_ZERO - 2, SONG, SPOT), new Key(19.3, Y + 3.6, 602.6, 3.4, IN_BLIND - 6, Ofrenda.at(5.4), SPOT), new Key(13.5, Y + 3.8, 602, 3.2, IN_MELVIN - 2, SONG, SPOT),
            new Key(12, Y + 3.4, 594.6, 11, FLINCH - 4, ANN_ZERO, WARM), new Key(20, Y + 3.4, 592.6, 11, FLINCH - 4, ANN_ZERO, WARM), new Key(9.6, Y + 2.4, 599.2, 6, TRIO - 4, NETHERITE - 6, LIT), new Key(5.4, Y + 3, 599, 6, NETHERITE - 6, ANN_BLIND, new float[]{0.85F, 0.66F, 0.5F}),
            new Key(13.6, Y + 3, 569, 11, BACK4 - 2, BACK4 + 60, SPOT), new Key(13.6, Y + 4, 590, 13, BACK4 + 30, ANN_GO, LIT), new Key(13.5, Y + 3, 597.5, 8, BACK4 + 60, ANN_GO, WARM),
            // the party's scenes
            new Key(3.5, Y + 2.2, 580.5, 5.5, GROUP, SUN, WARM), new Key(5.2, Y + 2.9, 576.2, 7, SEAT, GROUP, LIT), new Key(9.6, Y + 2.6, 573, 6, SUN, SLIME, WARM), new Key(20.4, Y + 2.6, 571.4, 6, SLIME_IN, SCAN, WARM), new Key(14.6, Y + 3, 578.4, 7.5, SCAN, GUARD4, WARM), new Key(1.6, Y + 2.8, 571.0, 6.5, COAT, SEAT, LIT),
            new Key(22, Y + 2.8, 573.0, 6.5, GUARD4 - 4, PUNCH4, LIT), new Key(15.8, Y + 2.8, 584.6, 7, PUNCH4 - 2, FLOOR4, LIT), new Key(12, Y + 3, 588.0, 7.5, FLOOR4 - 2, ATBAR4, LIT), new Key(22, Y + 2.8, 572.2, 6.5, ATBAR4 - 2, DAP, LIT), new Key(14.6, Y + 2.6, 573.6, 7, DAP - 2, CAKE4, LIT), new Key(14.7, Y + 3, 579.4, 8, CAKE4 - 2, MICCALL, LIT), new Key(15.6, Y + 2.4, 576.9, 6, CAKE4 - 2, MICCALL, new float[]{3.6F, 2.8F, 2.1F}), new Key(13.6, Y + 2.6, 569.4, 8, CAKE4 - 2, MICCALL, new float[]{2.6F, 2.7F, 3.4F}), new Key(14.6, Y + 3, 580.0, 7.5, DAP, CAKE4, LIT), new Key(16.4, Y + 3.4, 575.4, 5.5, DAP, CAKE4, new float[]{2.4F, 1.9F, 1.5F}), new Key(13.6, Y + 2.2, 564.5, 6, SLIME_IN - 2, SLIME_IN + 90, MOON),
            // outside
            new Key(30, Y + 16, 540, 60, KEY_OFF - 30, ROOM, new float[]{0.34F, 0.42F, 0.56F}), new Key(28.6, Y + 9, 538.6, 21, KEY_OFF - 30, ROOM, new float[]{0.42F, 0.33F, 0.22F}), new Key(30, Y + 16, 540, 60, OUT4 - 4, CAVE, MOON), new Key(30, Y + 16, 540, 60, POLE_UP - 6, BURST4 + 6, MOON), new Key(34, Y + 30, 506, 44, OUT4 - 4, BURST4 + 6, new float[]{3.4F, 2.1F, 4.2F}), new Key(27.4, Y - 6, 561, 6, STRAWS - 14, PAID4, new float[]{0.7F, 0.8F, 0.95F}), new Key(25.4, Y - 7, 557, 3.4, STRAWS - 14, PAID4, new float[]{2.4F, 2.7F, 3.2F}), new Key(42.3, Y - 56, 560, 12, EYE4 - 14, CHORUS1, MOON),
            // the song's
            new Key(15.6, Y + 4, 586, 8.5, BOOTH4, HORNS4, PARTY), new Key(6.6, Y + 2.7, 574.2, 6.5, WRESTLE4, BOWL4, LIT), new Key(12, Y + 2.4, 585.2, 7, BOWL4, STRIKE + 12, PARTY), new Key(20.6, Y + 3, 587, 8, BOWL4, Ofrenda.EYE4, LIT), new Key(10.6, Y + 3, 586.4, 7.5, BOWL4, Ofrenda.EYE4, LIT), new Key(-1.8, Y + 3.6, 585.6, 9.5, CHICKEN4, HOLA, LIT), new Key(1.4, Y + 3.4, 589.6, 6, CHICKEN4, HOLA, LIT), new Key(22, Y + 2.4, 585.2, 6, BOWL4, EYE4, PARTY),
            new Key(14.6, Y + 3, 579.4, 8, HYDRA4, CHICKEN4, WARM), new Key(-3, Y + 2.2, 585, 6.5, CHICKEN4, HOLA, WARM),
            new Key(13.5, Y + 3, 594.5, 5.5, CAVE + 20, TORCH, COLD), new Key(13.0, Y + 2.8, 595.4, 9, TORCH, BURST4, new float[]{0.62F, 0.44F, 0.22F}), new Key(14.4, Y + 2.6, 576.4, 7, GATE4, HORNS5, WARM),
            new Key(19.4, Y + 3, 590.6, 8, SOB, SKYV, new float[]{0.6F, 0.7F, 0.85F}), new Key(12, Y + 4, 586, 10, SKYV, BIGS, LIT), new Key(16.4, Y + 3, 593.4, 6.5, AIR4, ARM4, PARTY), new Key(32.4, Y + 2.4, 570.6, 5.5, PAID4, LAST4, LIT), new Key(12.4, Y + 2.2, 585, 7, TAP - 4, BANGER4, PARTY), new Key(27.6, Y + 2, 594.6, 5, BANGER4, HORNS6, new float[]{0.2F, 0.5F, 0.44F}),
            new Key(-2.6, Y + 1.6, 570, 5, HI4, OUT4, WARM), new Key(13.5, Y + 3, 594, 6, SQUEEZE, LENS, WARM),
            // the picture: a flash's worth of light on every one of them
            new Key(13.5, Y + 4.4, 599.5, 9, LENS, END, new float[]{0.5F, 0.46F, 0.4F}), new Key(13.5, Y + 5, 606, 16, LENS, END, new float[]{0.34F, 0.31F, 0.28F}))).toList();

    /** On whoever a gag is about, bright, and little of it on the crowd behind them: each right on them (somebody is lit by where they stand, so one hung a few blocks off is mostly gone by then). */
    private static List<Key> gags() {
        float[] bright = {1.5F, 1.3F, 1.05F}, gold = {2.4F, 1.75F, 0.9F}, rose = {2.4F, 1.05F, 1.7F}, sky = {0.95F, 1.75F, 2.4F}, dark = {2.3F, 2.0F, 1.7F};
        List<Key> l = new java.util.ArrayList<>();
        // the best robot anybody has ever seen: a dance floor, its colours going round the three of them; then plain light, for the look
        float[][] floor = {gold, rose, sky};
        double[] at = {8.7, 14, 19.3};
        for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) l.add(new Key(at[j], Y + 1.2, j == 1 ? 584.4 : 586.2, 4.8, ROBOT4 + i * 14.5F, i == 3 ? PUZZLED4 : ROBOT4 + (i + 1) * 14.5F, floor[(i + j) % 3]));
        for (double x : at) l.add(new Key(x, Y + 1.2, x == 14 ? 584.4 : 586.2, 4.8, PUZZLED4, NOTABLE - 13, dark));
        for (double x : new double[]{10.8, 14.6, 18.4}) l.add(new Key(x, Y + 1.2, 578.4, 4.6, HOLDIN - 8, AIR4, bright));
        // (the Annihilator is the darkest of them)
        l.add(new Key(8.7, Y + 0.8, 585.4, 3.2, ROBOT4, NOTABLE - 13, bright));
        l.add(new Key(3.4, Y + 0.8, 588.6, 3.4, HORNS6 + THROWN + 14, STRAWS, bright));
        l.add(new Key(14.6, Y + 1.2, 578.2, 5.4, ARM4, HI4, bright));
        for (double x = 2; x < 25; x += 6) l.add(new Key(x, Y + 1.2, 588, 5.4, HORNS5, SOB, bright));
        for (double x : new double[]{11, 15.8}) l.add(new Key(x, Y + 1.2, 579.6, 4.6, BIGS, RIDE4, dark));
        for (int i = 0; i < 7; i++) l.add(new Key(1 + i * 5.5, Y + 1.2, 586.3, 5.2, RIDE4, CHORUS3, i % 2 == 0 ? new float[]{1.8F, 1.35F, 0.95F} : new float[]{1.6F, 1.15F, 1.5F}));
        for (double x = 2; x < 28; x += 6) l.add(new Key(x, Y + 1.2, 587, 5.6, HORNS6, STRAWS, bright));
        return l;
    }

    /** Everything goes dark for one stroke of a sword, and comes slowly back: 1, but for then. */
    static float stroke(float t) { return Math.max(0.05F, 1 - ramp(t, SLASH4 - 11, SLASH4 - 5) * (1 - ramp(t, SLASH4 + 12, SLASH4 + 24))); }

    /** Drawn as bright as ever while everything round it is dark: whose stroke it is, black in his white outline. */
    public static boolean own(String who, float t) { return who.equals("knight") && t > SLASH4 - 11 && t < SLASH4 + 24; }

    /**
     * The moon over the wake and the road, multiplied over what light there is out there (2026-12-25: the road was as good as black: nothing in it but the van): a little at the
     * wake, where the candles do it; up as he drives off; down again before the venue's own lamps, which do the rest.
     */
    public static float[] moon(float t) {
        if (t >= COAST) return WHITE;
        float up = ramp(t, ROAD - 46, ROAD + 10), k = up * (t >= REVEAL ? 0.3F : 1);
        return new float[]{Mth.lerp(k, 1.18F, 2.05F), Mth.lerp(k, 1.2F, 2.1F), Mth.lerp(k, 1.22F, 1.95F)};
    }

    /**
     * A lamp on whoever each shot is of (2026-12-25: a gag was as dark as the crowd behind it): hung on the marks its take must show, only as strong as they need where they stand,
     * warm, for that take and no longer. None where the dark is the point, on nobody who shines of himself, and none by day.
     */
    private static List<Key> fills;

    /** Every lamp hung on its own: the gags' and the shots'. */
    public static List<Key> hung() {
        if (fills != null) return fills;
        List<Key> all = new java.util.ArrayList<>(KEYS);
        for (com.groid.papon.finale.client.OfrendaCamera.Take k : com.groid.papon.finale.client.OfrendaCamera.all()) {
            if (k.from() < COAST || k.from() >= LENS || dark(k.from() + 1) || dark(k.to() - 1) || k.from() < SLASH4 + 24 && k.to() > SLASH4 - 11) continue;
            List<Vec3> at = new java.util.ArrayList<>();
            for (float u : new float[]{0.15F, 0.5F, 0.85F}) for (com.groid.papon.finale.client.OfrendaCamera.Mark m : k.marks().apply(Mth.lerp(u, k.from(), k.to()))) {
                if (!m.who().startsWith("rope:") || at.size() > 3) continue;
                Rope.Act a = Rope.who(m.who().substring(5)).act(Mth.lerp(u, k.from(), k.to()));
                Vec3 p = a.at().add(0, 1.1, 0);
                if (at.stream().noneMatch(q -> q.distanceTo(p) < 1.8)) at.add(p);
            }
            float mid = (k.from() + k.to()) / 2F;
            for (Vec3 p : at) {
                float[] c = new float[3];
                Lamps.ordinary(Lamps.level(p.x, p.y - 0.6, p.z), c);
                float[] l = light(p, mid), g = lit(KEYS, p, mid);
                float now = 0.3F * (c[0] * l[0] + g[0]) + 0.5F * (c[1] * l[1] + g[1]) + 0.2F * (c[2] * l[2] + g[2]), need = Math.min(1.05F, 1.32F - now);
                if (need > 0.06F) all.add(new Key(p.x, p.y, p.z, k.size() == com.groid.papon.finale.client.OfrendaCamera.Size.WIDE ? 9 : k.size() == com.groid.papon.finale.client.OfrendaCamera.Size.FULL ? 6.5 : 5, k.from(), k.to(), new float[]{need * 1.12F, need, need * 0.84F}));
            }
        }
        return fills = List.copyOf(all);
    }

    static float[] keys(Vec3 at, float t) {
        if (t > SLASH4 - 11 && t < SLASH4 + 24) { float[] k = lamps(at, t), out = {k[0] * stroke(t), k[1] * stroke(t), k[2] * stroke(t)}; return out; }
        return lamps(at, t);
    }

    private static float[] lamps(Vec3 at, float t) { return lit(hung(), at, t); }

    private static float[] lit(List<Key> keys, Vec3 at, float t) {
        float[] c = new float[3];
        for (Key k : keys) {
            if (t < k.from || t >= k.to) continue;
            double d = Math.sqrt((at.x - k.x) * (at.x - k.x) + (at.y - k.y) * (at.y - k.y) + (at.z - k.z) * (at.z - k.z)) / k.r;
            if (d < 1) for (int i = 0; i < 3; i++) c[i] += k.rgb[i] * (float) ((1 - d * d) * (1 - d * d));
        }
        return c;
    }

    /** How lit something is by where it stands: {r, g, b}, multiplied over its ordinary light. */
    public static float[] light(Vec3 at, float t) {
        if (t > SLASH4 - 11 && t < SLASH4 + 24 && at.z >= FinaleSet.VENUE_Z0) { float k = stroke(t); return new float[]{k, k, k}; }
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

    /** How much of a player their own Wisp has lit, 0..1: that is who the spots are. */
    static float spot(Band.P p, float t) { return Wisps.beam(Wisps.W.values()[p.ordinal()], t); }

    static float lit(Band.P p, float t) {
        float s = Math.max(stage(t), spot(p, t));
        return Mth.clamp(0.25F + 0.75F * s, dark(t) ? 0.3F : 0.4F, 1F);
    }

    static int tint(Band.P p, float t) {
        // in their own Wisp's light they are half its colour; without it a third of the stage's
        float k = spot(p, t), in = 0.4F * (1 - k), out = (dark(t) ? 0.62F : 0.3F) * k;
        float[] w = wash(t), l = Wisps.W.values()[p.ordinal()].rgb;
        float[] c = new float[3];
        for (int i = 0; i < 3; i++) c[i] = Mth.lerp(out, Mth.lerp(in, 1, w[i]), l[i]);
        return rgb(c[0], c[1], c[2]);
    }

    private static int rgb(float r, float g, float b) { return (int) (255 * Mth.clamp(r, 0, 1)) << 16 | (int) (255 * Mth.clamp(g, 0, 1)) << 8 | (int) (255 * Mth.clamp(b, 0, 1)); }

    /** The lamps on the truss. */
    static final Vec3[] LAMPS = {new Vec3(3.5, Y + 9.4, 601.2), new Vec3(7.5, Y + 9.4, 601.2), new Vec3(11.5, Y + 9.4, 601.2), new Vec3(15.5, Y + 9.4, 601.2), new Vec3(19.5, Y + 9.4, 601.2), new Vec3(23.5, Y + 9.4, 601.2)};

    /** Where a lamp points: sweeping the pit and the stage with the song. */
    static Vec3 lampAt(int i, float t) {
        double c = Beat.count(sec(t)), a = c * Math.PI / 16 + i * 1.05;
        boolean out = Band.heat(sec(t)) > 0.65;
        Vec3 l = LAMPS[i];
        return out ? new Vec3(l.x + 6.5 * Math.sin(a), Y + 0.2, 594.5 + 4.5 * Math.cos(a * 0.7 + i)) : new Vec3(l.x + 2.0 * Math.sin(a), Y + 2.05, 605 + 1.5 * Math.cos(a));
    }

    static float[] lampRgb(int i, float t) {
        float[][] c = {{1.0F, 0.35F, 0.3F}, {1.0F, 0.75F, 0.3F}, {0.35F, 0.6F, 1.0F}, {0.8F, 0.4F, 1.0F}, {0.3F, 1.0F, 0.85F}};
        return c[Math.floorMod(i + (int) Math.floor(Beat.count(sec(t)) / 8), c.length)];
    }

    static float lamps(float t) {
        if (!playing(t) || sec(t) < 5.4 || dark(t) || t >= LASTHIT) return 0;
        double s = sec(t);
        return (float) ((0.25 + 0.5 * Band.heat(s)) + 0.5 * accent(s));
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
        double clapUp = w(t, CLAP - 18, CLAP - 6, CLAP - 5, CLAP - 1), clapOn = w(t, CLAP - 5, CLAP - 1, CLAP + 18, CLAP + 30);
        double two = w(t, TWO - 8, TWO, TWO + 16, TWO + 26), take = w(t, LIFT - 8, LIFT + 2, HOLDDRINK + 30, HOLDDRINK + 44);
        double clink = w(t, CLINK - 12, CLINK - 2, CLINK + 3, CLINK + 12), sip = w(t, CLINK + 16, CLINK + 24, CLINK + 36, CLINK + 46), laugh = w(t, LAUGH - 2, LAUGH + 6, CLINK - 14, CLINK - 6);
        double him = Math.max(w(t, CLAP - 4, CLAP + 4, TWO - 2, TWO + 6), Math.max(w(t, SOULFIRE, SOULFIRE + 8, CLINK + 10, CLINK + 18), w(t, HOLDDRINK - 6, HOLDDRINK + 2, GOES + 26, GOES + 40)));
        double talk = t >= CHANGED && t < CHANGED + 34 ? Math.sin((t - CHANGED) * 1.15) * Math.sin(Math.PI * (t - CHANGED) / 34) : 0, ha = laugh * Math.sin((t - LAUGH) * 1.5);
        double listen = w(t, WHYSTART, WHYSTART + 8, LAUGH - 8, LAUGH), nod = listen * Math.max(0, Math.sin((t - WHYSTART) * 0.21)) * 5;
        // his Enforcer on one knee: he looks down at him, a hand to his shoulder; round at Helvar, an arm at him; and then he laughs
        double down = w(t, GATE4, GATE4 + 10, YOU - 8, YOU), hand = w(t, DOUBT - 6, DOUBT + 10, YOU - 14, YOU - 2), point = w(t, YOU - 3, YOU + 6, BOX4 - 4, BOX4 + 12), round = w(t, YOU - 6, YOU + 4, HORNS5 + 40, HORNS5 + 60), mirth = w(t, MIRTH - 4, MIRTH + 6, HORNS5 + 40, HORNS5 + 60), hm = mirth * Math.sin((t - MIRTH) * 1.4);
        for (Said l : SAID) if (l.who().equals("ignis") && l.at() >= GATE4 && t >= l.at() && t < l.at() + l.ticks()) talk += Math.sin((t - l.at()) * 1.05) * Math.sin(Math.PI * (t - l.at()) / l.ticks());
        return switch (b) {
            case "upperbody" -> Turn.of(5 + 1.2 * breath - 9 * laugh + 2.5 * ha + 5 * clapOn - 4 * clink + 7 * down - 8 * mirth + 2.5 * hm + 4 * point, 14 * him + 10 * Math.max(clapUp, clapOn) - 26 * round, 2 * sway - 5 * him);
            case "head" -> Turn.of(8 - 28 * laugh + 5 * ha + 5 * talk + nod - 24 * sip + (t < CLAP ? 6 : 0) + 15 * down - 24 * mirth + 5 * hm, 46 * him - 34 * round, 7 * listen - 5 * laugh + 3 * talk);
            // the right one, Papon's side: up and round for the clap, down on his back; the glass, lifted, clinked, drunk
            case "right_arm" -> toward(clink, 0, Turn.of(-18 + 2 * breath - 62 * clapUp + 34 * clapOn - 34 * take - 14 * clink - 26 * sip - 52 * hand + 8 * mirth, 10 * clapOn - 4 * take + 10 * clink + 34 * sip, 6 + 30 * clapUp + 62 * clapOn + 2 * take + 16 * clink));
            case "right_hand" -> toward(clink, 3, Turn.of(-26 - 18 * clapUp + 8 * clapOn - 46 * take + 18 * clink - 34 * sip, 0, 4 - 10 * clapOn));
            case "right_fist" -> Turn.of(10 * clapOn, 0, 0);
            // the left: on the bar; two fingers for the barman; on his knee when he laughs
            case "left_arm" -> Turn.of(-4 - 2 * breath - 82 * two + 12 * laugh - 76 * point + 10 * mirth, -8 * two - 12 * point, -6 - 8 * two - 14 * laugh - 14 * mirth);
            case "left_hand" -> Turn.of(-12 - 26 * two - 20 * laugh - 10 * point - 18 * mirth, 0, -4);
            case "lowerbody" -> Turn.of(2 * sway, 0, 0);
            // (the plate over his heart, "bodycore", stays on it: it went round and round him, the user's note 16)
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
        if (a.anim().equals("photo")) {
            Rigs.Posed p = Rigs.ignisPhoto(w, IGNIS_K, t);
            for (String b : new String[]{"right_fist", "head"}) bones.put(b, new Matrix4f(p.root()).translate(p.body().at(b, 0, 0, 0)).rotate(p.body().turned(b)));
            ignisPose = new Posed(p.body().place(p.root()), bones, a.at());
            ignisAt = t;
            return ignisPose;
        }
        List<Placed> parts = Puppet.pose("ignis", Puppet.root(a.yaw(), IGNIS_K), b -> ignisBone(b, t), bones);
        ignisPose = new Posed(parts, bones, a.at());
        ignisAt = t;
        return ignisPose;
    }

    /** His rig stands 3.1 blocks with its horns at 1: at the bar he is not quite a block over Papon. */
    static final float IGNIS_K = 0.86F;

    /** Ignis is drawn by his rig here, not as the mob (client/LineCast, the animatic). */
    public static boolean ignisRig(float t) { return t >= CLAP - 4 && t < DARK4 || t >= Room.cut(GATE4 - 2) && t < Room.cut(HORNS5) || t >= LENS && t < END; }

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
        Bosses.draw(t, out);
        Ghosts.draw(t, out);
        Wisps.draw(t, out);
        return out;
    }

    /** The stage's things: the amps, the truss and its lamps, the banner, his mic at the side, the breaker, the card in his hand. */
    static void props(float t, List<Prop> out) {
        for (double x : new double[]{7.4, 8.9, 18.1, 19.6}) out.add(new Prop("amp", new Vec3(x, Y + 2, 609.6), 180F, 0F, 0F, 1F));
        for (double x : new double[]{5.5, 9.5, 13.5, 17.5, 21.5}) out.add(new Prop("truss", new Vec3(x, Y + 9.8, 601.2), 0F, 0F, 0F, 1F));
        for (int i = 0; i < LAMPS.length; i++) {
            Vec3 d = (playing(t) && t < LASTHIT ? lampAt(i, t) : LAMPS[i].add(0, -6, 3)).subtract(LAMPS[i]).normalize();
            // the lamp's mesh shines down its -y
            out.add(new Prop("lamp", LAMPS[i], (float) Math.toDegrees(Math.atan2(d.x, d.z)), (float) (Math.toDegrees(Math.acos(-d.y)) * -1), 0F, 1.3F));
        }
        out.add(new Prop("banner", new Vec3(13.5, Y + 6.2, 610.8), 180F, 0F, 0F, 1.1F));
        Prop card = Card.at(t);
        if (card != null) out.add(card);
    }

    static float ramp(float t, float a, float b) { return (float) OfrendaBlocking.Cam01.ramp(t, a, b); }
}
