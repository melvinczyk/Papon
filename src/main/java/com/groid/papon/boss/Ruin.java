package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What the two of them do to the dead's bowl while nobody has them (P5_LOOSE; 2026-12-25, the user: "the arena looks the exact same and no real damage has happened"): whole stretches of its stands and
 * its wall torn down, everything over them with it, down to the sand or the sky; and it stays down until the morning goes over it (P5_THRONE). Pure, by the bowl's own places (its middle 0 0 0, the
 * sand's top y 0): boss/Coliseum.wreck takes the blocks out and puts them back, tools/fight_draw.py leaves them out of the picture, client/DeathAir has what flies, lies and burns there, and the
 * fans who sat there are thrown ({@link #thrown}).
 */
public final class Ruin {
    private Ruin() {}

    /** Where; how wide, and how far down from there it goes; the beat of P5_LOOSE it goes on, and ticks after; whether one of them went through it (DeathScene.strikes), or it only comes down. */
    public record Bite(Vec3 at, double wide, double down, String beat, int after, boolean struck) {
        public int when() { return DeathScene.at(beat) + after; }
    }

    public static final List<Bite> BITES = List.of(
            // behind the first of them into the sand: the east wall
            new Bite(new Vec3(62, 20, -14), 14, 15, "strike1", 14, false),
            // along the stands, over their heads, and on through the wall
            new Bite(new Vec3(27, 17.5, 49), 10, 7, "rake", 0, true), new Bite(new Vec3(42, 20, 42), 11, 14, "rake", 9, false),
            new Bite(new Vec3(29, 14, -44), 11, 12, "burst", 12, false),
            // the west of it, one end to the other
            new Bite(new Vec3(-46, 18, 20), 11, 13, "wild", 8, true), new Bite(new Vec3(-63, 20, -5), 15, 18, "wild", 26, false), new Bite(new Vec3(-52, 19, -26), 10, 11, "strike2", 22, false),
            // and all along the south
            new Bite(new Vec3(2, 17, 56), 16, 16, "ruin", 14, false), new Bite(new Vec3(53, 18, 30), 14, 15, "ruin", 36, false), new Bite(new Vec3(-29, 20, 52), 13, 16, "ruin", 54, false),
            new Bite(new Vec3(-33, 16, -41), 10, 10, "take", 14, true), new Bite(new Vec3(62, 17, 10), 12, 16, "go", 14, false));

    public static final int NEVER = Integer.MAX_VALUE;

    /** The tick of P5_LOOSE that block is gone on. */
    public static int gone(int x, int y, int z) {
        if (y < 0 || Math.abs(x) <= 10 && z < -30) return NEVER;                // (the sand; his box, the throne, the band's stage)
        int when = NEVER;
        for (Bite b : BITES) {
            double dx = x - b.at.x, dz = z - b.at.z, flat = Math.sqrt(dx * dx + dz * dz), dy = y - b.at.y;
            if (flat > b.wide * 1.9) continue;
            // (as wide again at the top of the wall: what was over it had nothing to stand on)
            double n = dy < 0 ? Math.sqrt(flat * flat / (b.wide * b.wide) + dy * dy / (b.down * b.down)) : flat / (b.wide * (1 + 0.032 * dy));
            n += 0.30 * (dice(x >> 2, y >> 2, z >> 2) - 0.5) + 0.10 * (dice(x >> 1, y >> 1, z >> 1) - 0.5);
            if (n < 1) when = Math.min(when, b.when() + (int) (7 * Math.max(0, n) + 0.45 * Math.max(0, dy)));
        }
        return when;
    }

    /** ...and of P5_THRONE it is back on: when the wave is over it, and not two thousand of them in one tick. */
    public static int back(int x, int y, int z) {
        double far = Math.hypot(x - DeathScene.SEAT.x, z - DeathScene.SEAT.z);
        // (when DeathScene.wave is over it)
        double w = DeathScene.WAVE, g = DeathScene.GAINS;
        return DeathScene.at("dawn") + Math.floorMod(x * 31 + z * 17 + y * 7, 10) + (int) Math.ceil((Math.sqrt(w * w + 4 * g * Math.max(0, far - 1)) - w) / (2 * g));
    }

    public static boolean there(int x, int y, int z, BossState s, float t) {
        if (s != BossState.P5_LOOSE && s != BossState.P5_THRONE) return true;
        int g = gone(x, y, z);
        return g == NEVER || (s == BossState.P5_LOOSE ? t < g : t >= back(x, y, z));
    }

    /** The fan of that seat: null in it; else how far out of it he is {x, y, z}, how far round (degrees): and he is not to be seen once that is under the sand. */
    public static double[] thrown(Coliseum.Seat f, BossState s, float t) {
        if (s != BossState.P5_LOOSE && s != BossState.P5_THRONE) return null;
        int x = Mth.floor(f.x() + 0.5), y = (int) f.y() - 1, z = Mth.floor(f.z() + 0.5), g = gone(x, y, z);
        if (g == NEVER || (s == BossState.P5_LOOSE ? t < g : t >= back(x, y, z))) return null;
        double d = s == BossState.P5_LOOSE ? t - g : 999, r = Math.floorMod(f.seed(), 1009) / 1009.0, long_ = Math.hypot(f.x(), f.z());
        double v = 0.16 + 0.34 * r, up = 0.95 - 0.5 * r;
        return new double[]{-f.x() / long_ * v * d, up * d - 0.030 * d * d, -f.z() / long_ * v * d, d * (9 + 14 * r)};
    }

    /** 0..1, that block's own. */
    private static double dice(int x, int y, int z) {
        int h = x * 0x1F1F1F1F ^ y * 0x3C6EF372 ^ z * 0x5F356495;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFF) / 65535.0;
    }
}
