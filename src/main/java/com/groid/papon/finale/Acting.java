package com.groid.papon.finale;

import com.groid.cine.perform.Gaze;
import com.groid.cine.perform.Gaze.Look;
import com.groid.cine.perform.Life;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * The acting on top of the clips (2026-12-19, the user: the scenes were "stiff, bland"): who looks at whom, and when. Every head turns
 * to what matters (the photo, whoever is doing something, him), with the speed of a real glance and the small darts of attention a
 * face makes while it holds a look (the engine's {@link Gaze}); the mourners' heads follow him round in a ripple, nearest first; and
 * everyone breathes and sways ({@link Life}). Pure: the client adds it to the clip's pose (client/FinaleFace), the simulator exports
 * it to the animatic, which adds it the same way.
 * <p>
 * The result is additive rotations in the animation files' convention (degrees: rx + tips the head down, ry + turns it to its left:
 * the gaze's yaw, + to its right, goes in negated).
 * Where a clip does the looking itself (the ticket tracked down, the flight, the bow, a faint) the gaze lets go ({@code hold}).
 */
public final class Acting {
    private Acting() {}

    /** Additive rotations per bone (rx, ry, rz), degrees. */
    public record Add(Map<String, float[]> bones) {
        public static final Add NONE = new Add(Map.of());
    }

    // ------------------------------------------------------------------ targets

    private static Gaze.Target photo() { return t -> FinaleSet.PHOTO.add(0, 0.5, 0); }

    private static Gaze.Target him() { return OfrendaBlocking::face; }

    private static Gaze.Target at(Mourner m) { return t -> OfrendaBlocking.eyes(m, t); }

    /** The crowd, as he sees it from the front of the altar: its middle, its left and right (his). */
    private static final Vec3 CROWD = new Vec3(4.8, 65.2, 13.2), CROWD_L = new Vec3(6.9, 65.0, 12.9), CROWD_R = new Vec3(2.7, 65.0, 12.9);

    // ------------------------------------------------------------------ the mourners

    private static final Map<Mourner, List<Look>> MOURNERS = new EnumMap<>(Mourner.class);

    /** The ripple: how many ticks after an event a mourner reacts, by its distance from {@code from}. */
    private static float late(Mourner m, Vec3 from, float at) {
        return at + 2F + (float) OfrendaBlocking.eyes(m, at).distanceTo(from) * 1.6F + 3F * Gaze.unit(m.ordinal(), 9);
    }

    static {
        for (Mourner m : Mourner.values()) {
            List<Look> l = new ArrayList<>();
            l.add(new Look(0, photo()));
            // the wake: the honk turns the heads near the small one; the snack, the one-upping, each glanced at by a rival
            if (m != Mourner.SMALL) {
                float a = late(m, OfrendaBlocking.eyes(Mourner.SMALL, HONK + 16), HONK + 16);
                if (a < HONK + 24) {
                    l.add(new Look(a, at(Mourner.SMALL)));
                    l.add(new Look(a + 20, photo()));
                }
            }
            if (m == Mourner.FLOWER) { l.add(new Look(SNACK + 30, at(Mourner.PLATE))); l.add(new Look(SNACK + 52, photo())); }
            if (m == Mourner.BIG) { l.add(new Look(W_FLOWER + 10, at(Mourner.FLOWER))); l.add(new Look(W_FLOWER + 34, photo())); }
            if (m == Mourner.SMALL) { l.add(new Look(W_BIG + 8, at(Mourner.BIG))); l.add(new Look(W_BIG + 30, photo())); }
            if (m == Mourner.FLOWER) { l.add(new Look(W_SMALL + 6, at(Mourner.SMALL))); l.add(new Look(W_SMALL + 26, photo())); }
            if (m == Mourner.PLATE) { l.add(new Look(W_BIG + 14, at(Mourner.BIG))); l.add(new Look(W_BIG + 36, photo())); }
            // the photo comes alive: every eye on it; then on him as he comes out, follows him up and round, nearest first
            l.add(new Look(late(m, FinaleSet.PHOTO, GLOW + 4), photo()));
            l.add(new Look(late(m, FinaleSet.PHOTO, RISE + 6), him()));
            // the big one falls: they look at it, then back at him
            if (m != Mourner.BIG) {
                float f = late(m, OfrendaBlocking.chest(Mourner.BIG, FAINT + 10), FAINT + 10);
                l.add(new Look(f, at(Mourner.BIG)));
                l.add(new Look(f + 22, him()));
                float c = late(m, OfrendaBlocking.chest(OfrendaBlocking.CANDLE_FAN, CFAINT + 12), CFAINT + 12);
                if (m != OfrendaBlocking.CANDLE_FAN) { l.add(new Look(c, at(OfrendaBlocking.CANDLE_FAN))); l.add(new Look(c + 18, him())); }
            }
            l.sort((x, y) -> Float.compare(x.at(), y.at()));
            MOURNERS.put(m, l);
        }
    }

    /** How much a mourner's own head is the gaze's (0: the clip's alone). */
    private static float weight(Mourner m, float t) {
        // the ticket tracked down by the clip; the scream; down on the ground
        float w = 1F - Cam.window(t, NOTICE - 6, NOTICE, INSERT + 4, INSERT + 12);
        w = Math.min(w, 1F - 0.6F * Cam.window(t, SHOCK - 2, SHOCK + 2, SHOCK + 20, SHOCK + 30));
        w *= (float) (1 - OfrendaBlocking.down(m, t));
        return w * (1F - Cam.ramp(t, FLEE, FLEE + 6));
    }

    public static Add mourner(Mourner m, float t) {
        if (t >= ROAD) return Add.NONE;
        OfrendaBlocking.Pose p = OfrendaBlocking.mourner(m, t);
        if (!p.shown()) return Add.NONE;
        float w = weight(m, t);
        float[] g = w > 0 ? Gaze.aim(OfrendaBlocking.eyes(m, t), p.yaw(), MOURNERS.get(m), t, m.ordinal() * 131L + 7, 70F, 35F) : new float[2];
        float b = Life.breath(t, m.ordinal(), 16F + 10F * Cam.window(t, W_FLOWER, W_FLOWER + 20, CRESCENDO + 40, NOTICE));
        float[] s = Life.sway(t, m.ordinal(), 1.4F * (1F - (float) OfrendaBlocking.down(m, t)));
        Map<String, float[]> out = new HashMap<>();
        // the potato is the head: most of the turn there, a little in the torso under it
        out.put("body", new float[]{g[1] * 0.55F * w + s[0], -g[0] * 0.6F * w + s[1], s[2]});
        out.put("torso", new float[]{b * 1.2F, -g[0] * 0.25F * w, 0F});
        return new Add(out);
    }

    // ------------------------------------------------------------------ him

    private static final List<Look> HIS = new ArrayList<>();

    static {
        // stuck in the frame: to all of them
        HIS.add(Look.at(RISE, CROWD));
        // the ta-da: straight out; then a showman's sweep of his public, left to right, before the second one
        HIS.add(new Look(LAND + 6, null));
        HIS.add(Look.at(HUSH + 10, CROWD_L));
        HIS.add(Look.at(HUSH + 30, CROWD));
        HIS.add(Look.at(HUSH + 50, CROWD_R));
        HIS.add(new Look(TADA2 - 6, null));
        // the ovation: he takes it in, one side then the other
        HIS.add(Look.at(PREEN, CROWD_R));
        HIS.add(Look.at(APPLAUSE + 16, CROWD));
        HIS.add(Look.at(APPLAUSE + 34, CROWD_L));
        HIS.add(new Look(BOW - 6, null));
        // the small one, patted; then the hand (the clip looks at it); then to us
        HIS.add(new Look(SWOOP1 + 6, at(Mourner.SMALL)));
        HIS.add(new Look(DEAD - 4, null));
        // the candle's bearer, nose to nose; the one that faints
        HIS.add(new Look(SWOOP2 + 4, at(OfrendaBlocking.CANDLE_FAN)));
        HIS.add(new Look(WISH - 2, null));
        HIS.add(new Look(BLOWN + 6, at(OfrendaBlocking.CANDLE_FAN)));
        HIS.add(new Look(EFFECT, null));
    }

    private static float hisWeight(float t) {
        float w = 1F;
        w = Math.min(w, 1F - Cam.window(t, POP - 4, POP, LAND, LAND + 6));          // the flight
        w = Math.min(w, 1F - Cam.window(t, BOW - 4, BOW, SWOOP1, SWOOP1 + 4));      // the bow
        w = Math.min(w, 1F - Cam.window(t, DEAD - 6, DEAD, FANTASTIC - 4, FANTASTIC)); // looking at his hand
        w = Math.min(w, 1F - Cam.window(t, WISH - 4, WISH, BLOWN, BLOWN + 4));      // eyes shut, the wish
        return w * (1F - Cam.ramp(t, SPOT - 4, SPOT + 2));
    }

    public static Add ghost(float t) {
        if (t >= ROAD) return Add.NONE;
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        if (!g.shown()) return Add.NONE;
        float w = hisWeight(t);
        float[] a = w > 0 ? Gaze.aim(OfrendaBlocking.face(t), g.yaw(), HIS, t, 4242L, 60F, 30F) : new float[2];
        float b = Life.breath(t, 99, 15F);
        // floating: a slower, wider sway than standing
        float[] s = Life.sway(t, 99, 2.2F);
        Map<String, float[]> out = new HashMap<>();
        out.put("body", new float[]{a[1] * 0.5F * w + s[0] * 0.5F, -a[0] * 0.55F * w, 0F});
        out.put("torso", new float[]{b * 1.4F + s[0], -a[0] * 0.2F * w + s[1], s[2]});
        // the wings breathe with him
        float flap = 2.5F * b;
        out.put("wing_r", new float[]{0F, 0F, -flap});
        out.put("wing_l", new float[]{0F, 0F, flap});
        return new Add(out);
    }

    /** Smoothstep envelopes (the engine's, without the client class). */
    private static final class Cam {
        static float ramp(float t, float a, float b) {
            float k = Mth.clamp((t - a) / Math.max(1e-4F, b - a), 0F, 1F);
            return k * k * (3 - 2 * k);
        }

        static float window(float t, float a, float b, float c, float d) { return ramp(t, a, b) * (1F - ramp(t, c, d)); }
    }
}
