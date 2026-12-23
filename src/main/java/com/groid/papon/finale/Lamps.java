package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The show's light at one moment, taken once and asked at many places (client/FinaleLight lights the hall's blocks and everyone in it by it): the same as {@link Show#light} and
 * {@link Show#glow}, without working out the song again for every corner of the hall. tools/finale_raster.py: {@code lights}. Also the ordinary light the simulator's picture has.
 */
public final class Lamps {
    private static final float[] BAR = {1F, 0.96F, 0.88F};
    private final boolean inside, plain, dark;
    private final float house, bar, stage;
    private final float[] wash, night = {0.03F, 0.045F, 0.09F};
    private final double[][] keys, wisps;

    private Lamps(float t) {
        boolean slash = t > SLASH_A && t < SLASH_B;
        float stroke = slash ? Show.stroke(t) : 1;
        inside = t >= Ofrenda.WISPS && t < Ofrenda.END;
        plain = slash || t < Ofrenda.DIM || t >= Ofrenda.END;
        dark = Show.dark(t);
        house = plain ? stroke : Show.house(t);
        bar = plain ? stroke : Show.bar(t);
        stage = plain ? stroke : Show.stage(t);
        wash = plain ? new float[]{1, 1, 1} : Show.wash(t);
        List<double[]> k = new ArrayList<>(), w = new ArrayList<>();
        for (Show.Key q : Show.KEYS) if (t >= q.from() && t < q.to()) k.add(new double[]{q.x(), q.y(), q.z(), 1 / (q.r() * q.r()), q.rgb()[0] * stroke, q.rgb()[1] * stroke, q.rgb()[2] * stroke, q.r()});
        if (inside) for (Wisps.W q : Wisps.W.values()) {
            float a = Wisps.light(q, t);
            if (a <= 0) continue;
            Vec3 at = Wisps.at(q, t);
            boolean dim = t >= Ofrenda.DIM && t < Ofrenda.SONG;
            double r = dark ? 13 : dim ? 6.5 : 3.2;
            a *= dark ? 0.72F : dim ? 0.6F : 0.22F;
            w.add(new double[]{at.x, at.y, at.z, 1 / (r * r), a * q.rgb[0], a * q.rgb[1], a * q.rgb[2], r});
        }
        keys = k.toArray(new double[0][]);
        wisps = w.toArray(new double[0][]);
    }

    private static final float SLASH_A = Ofrenda.SLASH4 - 11, SLASH_B = Ofrenda.SLASH4 + 24;

    public static Lamps at(float t) { return new Lamps(t); }

    /** {@code out[0..2]} multiplies the ordinary light at a place, {@code out[3..5]} is added to it. */
    public void light(double x, double y, double z, float[] out) {
        out[0] = out[1] = out[2] = 1;
        out[3] = out[4] = out[5] = 0;
        for (double[] k : keys) ball(k, x, y, z, 1, out);
        if (z < FinaleSet.VENUE_Z0 || !inside) return;
        for (double[] k : wisps) ball(k, x, y, z, 0.55, out);
        boolean on = z >= 599.6, atBar = z < 574.6 && x > 16;
        float wide = (float) Mth.clamp((z - 588) / 11, 0, 1) * 0.35F * stage, near = (on ? 1 : (float) Mth.clamp((z - 580) / 19, 0, 1) * 0.75F + 0.12F) * 0.24F * stage;
        for (int i = 0; i < 3; i++) {
            out[i] = plain ? house : on ? stage * wash[i] : atBar ? bar * BAR[i] : house + wide * wash[i];
            if (!plain) out[3 + i] += dark ? night[i] : near * wash[i];
        }
    }

    private static void ball(double[] k, double x, double y, double z, double tall, float[] out) {
        double dx = x - k[0], dy = y - k[1], dz = z - k[2], d = (dx * dx + tall * dy * dy + dz * dz) * k[3];
        if (d >= 1) return;
        float a = (float) ((1 - d) * (1 - d));
        for (int i = 0; i < 3; i++) out[3 + i] += a * (float) k[4 + i];
    }

    // ------------------------------------------------------------------ the ordinary light

    private static final float[] NIGHT = {0.20F, 0.23F, 0.34F}, WARM = {1.0F, 0.80F, 0.56F};
    private static final java.util.Set<String> LIT = java.util.Set.of("lantern", "campfire", "glowstone", "ochre_froglight", "sea_lantern", "shroomlight");
    @javax.annotation.Nullable private static int[][] sources;

    /** The night and a lamp's warmth at a block light level, 0..1 each, whatever the player's own brightness is set to (tools/finale_animatic.py: light_rgb). */
    public static void ordinary(float level, float[] out) {
        float f = Mth.clamp(level, 0, 15) / 15, b = f / (4 - 3 * f), n = 1 - b, c = 0.5F * b + 0.5F * (1 - n * n * n * n);
        for (int i = 0; i < 3; i++) out[i] = Math.min(1, NIGHT[i] + WARM[i] * c);
    }

    /** Whether a block shines of itself. */
    public static boolean shines(String path) { return LIT.contains(path); }

    /** The block light the venue's own lamps give a place, between levels too. */
    public static float level(double x, double y, double z) {
        if (sources == null) {
            List<int[]> l = new ArrayList<>();
            for (FinaleSet.Piece p : FinaleSet.roadPieces()) {
                String id = p.block();
                int c = id.indexOf(':'), b = id.indexOf('[');
                if (p.z1() < FinaleSet.VENUE_Z0 - 70 || !shines(id.substring(c + 1, b < 0 ? id.length() : b))) continue;
                for (int i = p.x0(); i <= p.x1(); i++) for (int j = p.y0(); j <= p.y1(); j++) for (int k = p.z0(); k <= p.z1(); k++) l.add(new int[]{i, j, k});
            }
            sources = l.toArray(new int[0][]);
        }
        double most = 0;
        for (int[] s : sources) {
            double d = 15 - Math.abs(x - s[0] - 0.5) - Math.abs(z - s[2] - 0.5);
            if (d > most) most = Math.max(most, d - Math.abs(y - s[1] - 0.5));
        }
        return (float) most;
    }
}
