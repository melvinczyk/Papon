package com.groid.papon.finale;

import com.groid.cine.perform.Gaze;
import com.groid.cine.perform.Gaze.Look;
import com.groid.cine.perform.Chain;
import com.groid.cine.perform.Life;
import com.groid.cine.perform.Motion;
import com.groid.cine.perform.Talk;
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

    /**
     * (2026-12-19, the user: bodies "move diagonally, especially at the beginning", heads "look the complete wrong way") The turn is on
     * {@code body}, which pivots at the feet and carries the whole potato: a big turn twists it off its legs, a pitch leans all of it. So
     * the gaze is a nudge (at most {@link #REACH_YAW} on the potato, a few degrees of pitch), nobody turns while walking, and a look the
     * staging points away from (a dab played to the side, a sob to the camera) is not taken at all: the blocking's facing wins.
     */
    static final float REACH_YAW = 30F, REACH_PITCH = 20F;

    /** Clips that carry the body somewhere: it looks where it goes. */
    private static boolean moving(String clip) {
        return clip.startsWith("m_walk") || clip.startsWith("m_procession") || clip.startsWith("m_flee") || clip.startsWith("m_leap")
                || clip.startsWith("m_jump") || clip.equals("g_walk") || clip.equals("g_fly") || clip.equals("g_glide") || clip.equals("g_rush");
    }

    /** 1 while the look in force is within an easy turn of the way the blocking faces, fading from 30 to 0 by 60 degrees off. */
    private static float reach(List<Look> looks, Vec3 eyes, float yaw, float t) {
        Look in = null;
        for (Look l : looks) if (l.at() <= t) in = l;
        if (in == null || in.target() == null) return 1F;
        float off = Math.abs(Gaze.angles(eyes, yaw, in.target().at(t), 180F, 90F)[0]);
        return 1F - Cam.ramp(off, 30F, 60F);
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
        float w = moving(p.clip()) ? 0F : weight(m, t);
        if (w > 0) w *= reach(MOURNERS.get(m), OfrendaBlocking.eyes(m, t), p.yaw(), t);
        float[] g = w > 0 ? Gaze.aim(OfrendaBlocking.eyes(m, t), p.yaw(), MOURNERS.get(m), t, m.ordinal() * 131L + 7, REACH_YAW, REACH_PITCH) : new float[2];
        float b = Life.breath(t, m.ordinal(), 16F + 10F * Cam.window(t, W_FLOWER, W_FLOWER + 20, CRESCENDO + 40, NOTICE));
        float[] s = Life.sway(t, m.ordinal(), 1.4F * (1F - (float) OfrendaBlocking.down(m, t)));
        Map<String, float[]> out = new HashMap<>();
        // the potato is the head: most of the turn there, a little in the torso under it
        out.put("body", new float[]{g[1] * 0.3F * w + s[0], -g[0] * 0.6F * w + s[1], s[2]});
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
        if (t >= ROAD) return later(t);
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        if (!g.shown()) return Add.NONE;
        float w = moving(g.clip()) ? 0F : hisWeight(t);
        if (w > 0) w *= reach(HIS, OfrendaBlocking.face(t), g.yaw(), t);
        float[] a = w > 0 ? Gaze.aim(OfrendaBlocking.face(t), g.yaw(), HIS, t, 4242L, REACH_YAW + 5F, REACH_PITCH) : new float[2];
        // (2026-12-22) the same body as in the later acts (weight in his glides, the words in his head and chest, the tail), under the gaze;
        // none of the lean where the clip flies or hangs him itself (the pop and its loop, upside down with the big one)
        float loose = Math.min(1F - Cam.window(t, POP - 4, POP, LAND, LAND + 10), 1F - Cam.window(t, SWOOP3, SWOOP3 + 6, UPRIGHT, UPRIGHT + 12));
        Map<String, float[]> out = layers(t, loose);
        float[] body = out.get("body"), torso = out.get("torso");
        body[0] += a[1] * 0.3F * w;
        body[1] -= a[0] * 0.55F * w;
        torso[1] -= a[0] * 0.2F * w;
        return new Add(out);
    }

    /**
     * (2026-12-21, the user: "very very flat and stiff") Acts II to IV had nothing on top of his clips. Now, as NarrativeCraft's actors and
     * the engine's Motion: he breathes and sways; out of the van he leans into every glide, rocks back when he stops and settles, banks
     * into a turn, his body trailing his face round it; and through each of his lines his head and chest move with the words (Talk),
     * a nod as it starts and halfway.
     */
    private static Add later(float t) {
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        return g.shown() ? new Add(layers(t, 1F)) : Add.NONE;
    }

    /** {@code loose}: how much of his weight shows (0: the clip carries him). */
    private static Map<String, float[]> layers(float t, float loose) {
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        float b = Life.breath(t, 99, 15F);
        float[] s = Life.sway(t, 99, 2.2F);
        Motion m = OfrendaBlocking.inVan(t) || loose <= 0 ? Motion.STILL
                : Motion.of(u -> OfrendaBlocking.ghost(u).at(), u -> OfrendaBlocking.ghost(u).yaw(), t, Motion.FLOAT);
        float level = 0F, b0 = -100F, b1 = -100F;
        for (Line l : LINES) {
            float k = Cam.window(t, l.at() - 2, l.at() + 3, l.at() + l.ticks() - 4, l.at() + l.ticks() + 2);
            if (k > level) { level = k; b0 = l.at() + 1; b1 = l.at() + l.ticks() * 0.45F; }
        }
        float[] head = Talk.head(t, 4243L, level, b0, b1), chest = Talk.chest(t, 4243L, level);
        Map<String, float[]> out = new HashMap<>();
        out.put("torso", new float[]{b * 1.4F + s[0] + m.pitch() * loose + chest[0], s[1] + m.lag() * loose + chest[1], s[2] - m.roll() * loose + chest[2]});
        out.put("body", new float[]{s[0] * 0.5F + head[0] - m.pitch() * loose * 0.35F, -m.lag() * loose * 0.8F + head[1], head[2] + m.roll() * loose * 0.3F});
        float flap = 2.5F * b, drag = Math.min(14F, m.speed() * 2.2F);
        out.put("wing_r", new float[]{0F, drag, -flap});
        out.put("wing_l", new float[]{0F, -drag, flap});
        // his tail (BBS2's chains): trailing his turns, streaming back with his speed and swinging up when he stops, a breath of air in it
        if (!OfrendaBlocking.inVan(t) && loose > 0) {
            float now = g.yaw();
            float[] side = TAIL_TURN.at(u -> now + Mth.wrapDegrees(OfrendaBlocking.ghost(u).yaw() - now), t);
            float[] back = TAIL_SPEED.at(u -> {
                OfrendaBlocking.Pose p = OfrendaBlocking.ghost(u);
                Vec3 v = Motion.vel(w -> OfrendaBlocking.ghost(w).at(), u);
                double y = Math.toRadians(p.yaw());
                return Math.min(30, (v.x * -Math.sin(y) + v.z * Math.cos(y)) * 6);
            }, t);
            for (int i = 0; i < 5; i++) out.put("tail" + (i + 1), new float[]{back[i] * loose, -side[i] * loose, 0F});
        }
        return out;
    }

    private static final Chain TAIL_TURN = Chain.of(5, 1.8F, 0.55F, 0.4F).wind(1.5F, 2.5F, 77L), TAIL_SPEED = Chain.of(5, 1.6F, 0.55F, 0.4F);

    /** Smoothstep envelopes (the engine's, without the client class). */
    private static final class Cam {
        static float ramp(float t, float a, float b) {
            float k = Mth.clamp((t - a) / Math.max(1e-4F, b - a), 0F, 1F);
            return k * k * (3 - 2 * k);
        }

        static float window(float t, float a, float b, float c, float d) { return ramp(t, a, b) * (1F - ramp(t, c, d)); }
    }
}
