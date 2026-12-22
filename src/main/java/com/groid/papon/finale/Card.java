package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The announcement he reads the four from, in his right fist in every clip that holds it (g_card...: {@link HeldAt}, tools/finale_hand.py), blended from clip to clip as GeckoLib does. */
public final class Card {
    private Card() {}

    /** The card at a time, or null when he has none in his hand: Show.props adds it. */
    public static Rope.Prop at(float t) {
        OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t), next = OfrendaBlocking.ghost(t + OfrendaBlocking.BLEND);
        double[] a = HeldAt.card(p.clip(), t - p.clipFrom());
        if (a == null || !p.shown()) return null;
        Vec3 at = p.local(a[0], a[1], a[2]);
        Quaternionf q = turn(a);
        double[] b = next.clip().equals(p.clip()) && next.clipFrom() == p.clipFrom() ? null : HeldAt.card(next.clip(), 0);
        if (b != null) {
            float k = Mth.clamp((t - next.clipFrom() + OfrendaBlocking.BLEND) / OfrendaBlocking.BLEND, 0, 1);
            at = at.lerp(p.local(b[0], b[1], b[2]), k);
            q.slerp(turn(b), k);
        }
        Vector3f e = q.getEulerAnglesYXZ(new Vector3f());
        return new Rope.Prop("card", at, Mth.RAD_TO_DEG * e.y - p.yaw(), Mth.RAD_TO_DEG * e.x, Mth.RAD_TO_DEG * e.z, 1);
    }

    private static Quaternionf turn(double[] a) { return new Quaternionf((float) a[3], (float) a[4], (float) a[5], (float) a[6]).normalize(); }
}
