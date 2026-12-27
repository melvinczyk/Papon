package com.groid.papon.boss;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Salsa roja, salsa verde: which of it is where, in blocks from the middle of what he sprayed. The same sums paint the picture (tools/gen_salsa_floor.py: change both), so what you see
 * under your feet is what counts. {@code turn}: 0..7, how it lies this time (quarter turns; from 4 on the colours changed over).
 */
public final class SalsaFloor {
    private SalsaFloor() {}

    public static final int RED = 1, GREEN = 2;
    /** How far out it goes; the three bands, and into how many pieces each is cut. */
    public static final double OUT = 12;
    private static final double[] BAND = {3.2, 7.0};
    private static final int[] CUT = {4, 6, 10};
    /** Ticks from his shout to its going up, each time. */
    public static final int[] CALL = {27, 21, 16};

    /** 0: none. */
    public static int at(double x, double z, int turn) {
        for (int i = turn & 3; i > 0; i--) {
            double k = x;
            x = z;
            z = -k;
        }
        double r = Math.hypot(x, z), a = Math.atan2(z, x);
        r += 0.30 * Math.sin(3 * a + 1) + 0.22 * Math.sin(7 * a + 2);
        if (r > OUT - 0.6) return 0;
        a += (0.16 * Math.sin(1.3 * r) + 0.07 * Math.sin(3.1 * r + 1)) * Math.min(1, r / 3);
        int band = r < BAND[0] ? 0 : r < BAND[1] ? 1 : 2;
        int piece = (int) Math.floor((a / (2 * Math.PI) + 1) * CUT[band]);
        return (piece + band + (turn >> 2) & 1) == 0 ? RED : GREEN;
    }

    /** Whether he who stands there is in it: not on the lip of it, nor between two. */
    public static boolean in(double x, double z, int turn, int color) {
        double d = 0.28;
        return at(x, z, turn) == color && at(x + d, z, turn) == color && at(x - d, z, turn) == color && at(x, z + d, turn) == color && at(x, z - d, turn) == color;
    }

    /** Where a colour comes up: the same for everybody who sees it. */
    public static List<double[]> spots(int color, int turn) {
        RandomSource r = RandomSource.create(turn * 31L + color);
        List<double[]> l = new ArrayList<>();
        for (double x = -OUT; x < OUT; x += 1.75) {
            for (double z = -OUT; z < OUT; z += 1.75) {
                double px = x + r.nextDouble() * 1.3, pz = z + r.nextDouble() * 1.3;
                if (at(px, pz, turn) == color && at(px + 0.5, pz, turn) == color && at(px, pz + 0.5, turn) == color) l.add(new double[]{px, pz, r.nextDouble()});
            }
        }
        return l;
    }
}
