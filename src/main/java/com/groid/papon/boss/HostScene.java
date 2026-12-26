package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Him at his window for good, after every cutscene: the friendly TacoVendorEntity's work, on ticks. The server keeps to these, and client/HostPapon draws him by them, as the ghost
 * he is in ShopScene (his boss's rig, face and voice; clips b_p6_host/cook/serve/greet). In the truck's own blocks, as ShopScene.
 */
public final class HostScene {
    private HostScene() {}

    /** An order: the taco is up off the griddle at {@link #TOSS} and in his hand at {@link #CATCH}, and he has not looked; over the counter, and it is yours at {@link #GIVE}. */
    public static final int COOK = 60, TOSS = 36, CATCH = 48, SERVE = 40, GIVE = 14, GREET = 50;

    /** Gerbin at the counter (GerbinState.GIVE): from here till here the boss has heard him. */
    public static final int HEARD = 8, LET_IT_GO = 46;

    /**
     * The taco of an order: {x, y, z, turn, roll, size}, or null while there is none. {@code hand}: his right one; {@code you}: who it is for.
     */
    public static double[] taco(BossState s, float t, Vec3 hand, Vec3 you) {
        Vec3 palm = hand.add(0, 0.24, 0);
        if (s == BossState.P6_COOK) {
            if (t < TOSS) return null;
            if (t >= CATCH) return new double[]{palm.x, palm.y - 0.05 * Math.max(0, 1 - Math.abs(t - CATCH - 3) / 3), palm.z, 90, 0, 1};
            double k = (t - TOSS) / (CATCH - TOSS);
            Vec3 p = ShopScene.GRIDDLE.add(0, 0.25, 0).lerp(palm, k).add(-0.5 * Math.sin(Math.PI * k), 0.72 * 4 * k * (1 - k), 0);
            return new double[]{p.x, p.y, p.z, 90, 540 * k, Math.min(1, 0.3 + k * 2)};
        }
        if (s != BossState.P6_SERVE || t >= GIVE + 8) return null;
        float turn = 90 - 70 * ShopScene.ramp(t, 3, GIVE - 3);
        if (t < GIVE) return new double[]{palm.x, palm.y, palm.z, turn, 0, 1};
        double k = Mth.clamp((t - GIVE) / 8.0, 0, 1);
        Vec3 p = palm.lerp(you, 0.8 * k).add(0, 0.12 * 4 * k * (1 - k), 0);
        return new double[]{p.x, p.y, p.z, turn, 0, 1 - 0.8 * k};
    }
}
