package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Papon the Taquero at his window before anybody knows him (2026-12-26, the user: "make sure Papon's eyes and mouth and everything is animated even in this stage"): the
 * TacoVendorEntity's work, on ticks. The server keeps to these and client/HostPapon draws him by them, in his disguise, with the boss's rig, face and voice (clips b_stall_* in
 * gen_boss_anims.py), so the one who takes your coupon (BossState.TRUCK) is the one you have been watching all along. In the truck's own blocks, as ShopScene.
 */
public final class StallScene {
    private StallScene() {}

    /** A pass at the griddle: turned over at {@link #FLIP}, up over his shoulder at {@link #TOSS} and, the last time, in his hand at {@link #CATCH}, facing you. */
    public static final int PASS = 80, FLIP = 26, TOSS = 57, CATCH = 71;
    /** The laps of his two loops at the window (tools/gen_boss_anims.py stall_idle, stall_order): his face keeps the same time (client/HostPapon). */
    public static final int IDLE = 200, ORDER = 60;
    /** Handing it over: it is the customer's at {@link #GIVE}; he hits the bell at {@link #BELL}. */
    public static final int SERVE = 30, GIVE = 15, BELL = 22;

    /** The taco of an order: {x, y, z, turn, roll, size}, or null while there is none. {@code hand}: his right one. */
    public static double[] taco(BossState s, float t, Vec3 hand) {
        Vec3 g = ShopScene.GRIDDLE.add(0.1, 0.02, 0.1);
        boolean last = s == BossState.STALL_PLATE;
        if (s == BossState.STALL_COOK || last) {
            if (t < 8) return new double[]{g.x, g.y, g.z, 70, 0, 0.9 * ShopScene.ramp(t, 0, 8)};
            for (int at : last ? new int[]{FLIP} : new int[]{FLIP, TOSS}) {
                double k = (t - at) / 11.0;
                if (k > 0 && k < 1) return new double[]{g.x, g.y + 0.95 * 4 * k * (1 - k), g.z, 70, 360 * k, 0.9};
            }
            if (!last || t < TOSS) return new double[]{g.x, g.y, g.z, 70, 0, 0.9};
            if (t < CATCH) {
                double k = (t - TOSS) / (double) (CATCH - TOSS);
                Vec3 p = g.lerp(palm(hand), k).add(0, 0.62 * 4 * k * (1 - k), 0);
                return new double[]{p.x, p.y, p.z, 70 + 20 * k, 720 * k, 0.9 + 0.1 * k};
            }
        } else if (s != BossState.STALL_SERVE || t >= GIVE + 4) return null;
        Vec3 p = palm(hand);
        if (s == BossState.STALL_SERVE && t > GIVE) {
            double k = Mth.clamp((t - GIVE) / 4.0, 0, 1);
            p = p.lerp(new Vec3(0.1, 1.15, -0.35), k);
            return new double[]{p.x, p.y, p.z, 20, 0, 1 - 0.5 * k};
        }
        double dip = last ? 0.05 * Math.max(0, 1 - Math.abs(t - CATCH - 2) / 2) : 0;
        return new double[]{p.x, p.y - dip, p.z, s == BossState.STALL_SERVE ? 90 - 70 * ShopScene.ramp(t, 2, GIVE - 3) : 90, 0, 1};
    }

    private static Vec3 palm(Vec3 hand) { return hand.add(0, 0.24, 0); }

    /** When in VendorState.CLOSED he snaps his fingers and the shutter comes down: his line first. */
    public static int shutAt() {
        VoiceLines.Line v = VoiceLines.line("vendor_closed");
        return v == null ? 40 : 4 + v.ticks() - 6;
    }
}
