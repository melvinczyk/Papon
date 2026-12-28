package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.ColiseumCrowdEntity;
import com.groid.papon.boss.GuardianScene;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Scene 6 (boss/GuardianScene has when): the souls out of the stands and the band, round him and into him; the dark (a black room round him: nothing else is there), what
 * comes to him in it, two pairs of eyes; and all of it at once: the burst, the rockets, a field of flowers, ten thousand marigolds; the bow out of light, its arrow into the
 * moon; green fire where his dancers come up; a glint. All of it worked out from the tick and where his face was drawn, no
 * particles: the game and the drawn clip (fight/FightDraw) show the same. Places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class GuardianFx {
    private GuardianFx() {}

    /** Where he has been drawn: his eyes and his scar (all on the flat front of him), the fist the bow is in. */
    public record Him(Vec3 eyeR, Vec3 eyeL, Vec3 scar, @Nullable Vec3 hand, @Nullable Bow bow) {}

    /** The fist that draws it, and where its string is tied. */
    public record Bow(Vec3 draw, Vec3 up, Vec3 low) {}

    /** ...if all of it has been drawn. */
    @Nullable
    public static Bow bow(@Nullable Vec3 draw, @Nullable Vec3 up, @Nullable Vec3 low, Vec3 bowl) { return draw == null || up == null || low == null ? null : new Bow(draw.subtract(bowl), up.subtract(bowl), low.subtract(bowl)); }

    private static final float[] SOUL = {0.32F, 1F, 0.52F}, SOUL_CORE = {0.9F, 1F, 0.93F}, HOT = {1F, 0.84F, 0.5F}, GILT = {1F, 0.72F, 0.26F}, WHITE = {1F, 1F, 1F};
    /** What comes to him in the dark, green to blue. */
    private static final float[][] COLD = {{0.10F, 0.95F, 0.72F}, {0.12F, 0.70F, 1F}, {0.16F, 1F, 0.55F}, {0.20F, 0.48F, 1F}};
    /** The colours of the day of the dead: marigold, pink, spirit, violet, turquoise. */
    private static final float[][] FIESTA = {{1F, 0.58F, 0.10F}, {1F, 0.20F, 0.60F}, {0.32F, 1F, 0.52F}, {0.66F, 0.32F, 1F}, {0.18F, 0.86F, 0.95F}};
    static final float[][] MARIGOLD = {{1F, 0.52F, 0.06F}, {1F, 0.70F, 0.14F}, {0.95F, 0.36F, 0.04F}};

    private static float at(String beat) { return GuardianScene.at(beat); }

    private static float ramp(float t, float a, float b) { return GuardianScene.ramp(t, a, b); }

    private static float rnd(int i, int k) { return TaleFx.rnd(i, k); }

    private static void glow(TaleFx.Frame f, Vec3 p, double r, float[] c, float a) { TaleFx.glow(f, p, r, c, a); }

    /** {@code seats}: the stands' (as they are given: theirs go in the order of ColiseumCrowdRenderer.threshold); {@code band}: the thirteen, as they stand. */
    public static TaleFx.Frame at(BossState s, float t, Vec3 him, Him face, List<Coliseum.Seat> seats, List<Vec3> band, Vec3 eye) {
        TaleFx.Frame f = new TaleFx.Frame();
        lens = eye;
        switch (s) {
            case P4_SOULS -> souls(f, t, him.add(0, 1.6, 0), seats, band, eye);
            case P4_HALFBAKED -> { streaks(f, t, him); eyes(f, t, face); burst(f, t - at("flash"), him); house(f, t - at("flash")); }
            case P4_BOW -> { if (t < GuardianScene.BOW_LOOSE) house(f, t + at("halfbaked_end") - at("flash")); bow(f, t, him, face); mouth(f, s, t); tremor(f, s, t); }
            case P4_SERPENTS -> { mouth(f, s, t); tremor(f, s, t); out(f, s, t); breath(f, s, t); rockets(f, t - GuardianScene.roars(0)[1], 22); }
            case P4_TALKING -> rockets(f, t - at("talking") - 8, 22);
            case P4_TOBAND -> lamps(f, s, t);
            case P4_HONOR -> { lamps(f, s, t); rockets(f, t - at("song"), 9); }
            case P4_MUCHACHAS -> { lamps(f, s, t); rockets(f, t + at("honor_end") - at("song"), 9); girls(f, t); }
            case P4_GOODTIME -> { lamps(f, s, t); rockets(f, t - at("erupt"), 22); glint(f, t, face); }
            default -> {}
        }
        return f;
    }

    // ------------------------------------------------------------------ the souls

    private static void souls(TaleFx.Frame f, float t, Vec3 into, List<Coliseum.Seat> seats, List<Vec3> band, Vec3 eye) {
        if (t > GuardianScene.STANDS - 14 && t < GuardianScene.STANDS_END + LONGEST) for (Coliseum.Seat q : seats) {
            float d = t - GuardianScene.fanAt(ColiseumCrowdRenderer.threshold(q.seed())), fly = 50 + 18 * rnd(q.seed(), 2);
            if (d < -14 || d > fly) continue;
            Vec3 chest = new Vec3(q.x(), q.y() + 0.95, q.z());
            if (d < 5) glow(f, chest, 0.6 + 1.0 * ramp(d, -14, 0), SOUL, 0.95F * ramp(d, -14, 0) * (1 - ramp(d, 0, 5)));
            if (d <= 0) continue;
            // the last of them all go in together
            float k = d / fly;
            Vec3 p = whirl(chest, into, k, q.seed()), was = whirl(chest, into, Math.max(0, k - 0.05F), q.seed());
            float a = Math.min(1, d / 3) * (1 - 0.5F * ramp(k, 0.9F, 1));
            double far = p.distanceTo(eye);
            streak(f, was, p, eye, far < 26 ? 0.20 : 0.16 + 0.004 * far, SOUL, 0.55F * a);
            if (far < 26) ghost(f, p, p.subtract(was), eye, (0.95 - 0.35 * ramp(k, 0.6F, 1)) * (0.9 + 0.3 * rnd(q.seed(), 5)), a, t * 0.5F + q.seed() % 7);
            else streak(f, was.lerp(p, 0.72), p, eye, 0.10 + 0.0022 * far, SOUL_CORE, 0.8F * a);
        }
        storm(f, t, into, eye);
        for (int i = 0; i < band.size(); i++) {
            Vec3 chest = band.get(i).add(0, 1.0, 0);
            float d = t - GuardianScene.soulAt(i), k = d / flight(i);
            // it lights in him, it tears loose, and it is gone
            // (in front of him: a light in the middle of him is cut in two by his face)
            if (d > -10 && d < 8) glow(f, chest.add(0, -0.15, 1.0), 0.45 + 0.35 * ramp(d, -10, 1), SOUL, 0.55F * ramp(d, -10, 0) * (1 - ramp(d, 1, 8)));
            if (k > 0 && k < 1) wisp(f, chest.add(0, 0, 0.9), into, k, i == 0 ? 0.8F : 0.6F, i * 31 + 7, 16, i == 0 ? 0.5 : 3 + i % 4);
        }
        // each one lands in him; and all of them burn there
        for (int i = 0; i < band.size(); i++) {
            float d = t - GuardianScene.soulAt(i) - flight(i);
            if (d >= 0 && d < 12) glow(f, into, (i == 0 ? 2.6 : 1.5) * (0.5 + d / 12), i == 0 ? SOUL_CORE : SOUL, (i == 0 ? 0.8F : 0.4F) * (1 - d / 12));
        }
        float in = GuardianScene.glow(BossState.P4_SOULS, t), rush = GuardianScene.storm(BossState.P4_SOULS, t);
        glow(f, into, 2.2 + 1.6 * rush + (0.2 + 0.5 * rush) * Mth.sin(t * (0.3F + rush)), SOUL, 0.30F * (1 + rush) * in * GuardianScene.lit(BossState.P4_SOULS, t));
        // round and round him, all of them, before they go in
        if (rush > 0) for (int i = 0; i < 26; i++) {
            float turn = t * (0.17F + 0.05F * rnd(i, 1)) + i * 2.4F, life = (t * (0.016F + 0.008F * rnd(i, 2)) + rnd(i, 3)) % 1;
            Vec3 last = null;
            for (int j = 0; j < 9; j++) {
                float u = life - 0.022F * j;
                if (u < 0) break;
                double a = turn - 0.13 * j, rad = 3.6 * (1 - u) + 0.5, y = -2.6 + 3.4 * u + 0.5 * Math.sin(i + u * 5);
                Vec3 p = into.add(Math.cos(a) * rad, y, Math.sin(a) * rad);
                if (last != null) TaleFx.line(f, last, p, 0.10 * (1 - j / 10.0), j < 2 ? SOUL_CORE : SOUL, 0.75F * rush * (1 - j / 9F) * Math.min(1, u * 6) * (1 - 0.5F * u));
                last = p;
            }
        }
    }

    /** Where it is all seen from: a petal that hops up in front of that is as big as the moon (one was, yellow, over the arrow going into it: 2026-12-27). */
    private static Vec3 lens = Vec3.ZERO;
    private static boolean inTheEye(Vec3 petal) { return petal.distanceToSqr(lens) < 6; }

    private static final int LONGEST = 70;

    /** Where a fan's is, {@code k} of the way: torn straight up off him; caught, and round the whole bowl with the rest of them, faster the closer it gets; and in. */
    private static Vec3 whirl(Vec3 from, Vec3 into, float k, int seed) {
        double e = Math.pow(k, 1.9), off = 1.2 + 1.5 * rnd(seed, 3), dx = from.x - into.x, dz = from.z - into.z, r = Math.hypot(dx, dz) * (1 - e) + 0.2;
        double a = Math.atan2(dz, dx) + (1.1 + 1.3 * rnd(seed, 4)) * Math.pow(k, 1.6) * Math.PI, up = Math.sin(Math.min(1, k * 1.25) * Math.PI) * (3.5 + 7 * rnd(seed, 6));
        double rip = Math.min(1, k * 9), h = Mth.lerp(e, from.y + off * rip, into.y) + up;
        return new Vec3(into.x + Math.cos(a) * r, h, into.z + Math.sin(a) * r);
    }

    /** A streak of light that always lies flat to the eye, dying away behind. */
    private static void streak(TaleFx.Frame f, Vec3 tail, Vec3 head, Vec3 eye, double wide, float[] c, float a) {
        Vec3 w = head.subtract(tail).cross(head.subtract(eye));
        if (a < 0.01F || w.lengthSqr() < 1e-9) return;
        w = w.normalize().scale(wide);
        TaleFx.quad(f, head.add(w), head.subtract(w), tail.subtract(w.scale(0.25)), tail.add(w.scale(0.25)), c, a, 0);
    }

    /** What is torn out of one of them, seen close: his own face, screaming (the holes in it are its eyes and its mouth), and the rest of it trailing off behind. */
    private static final double[][] FACE = {{0, 7.6, 8, 10}, {0, 5.9, 1.4, 7.6}, {3.1, 5.9, 4.9, 7.6}, {6.6, 5.9, 8, 7.6}, {0, 4.6, 8, 5.9}, {0, 1.3, 2.3, 4.6}, {5.7, 1.3, 8, 4.6}, {0, 0, 8, 1.3}};

    private static void ghost(TaleFx.Frame f, Vec3 p, Vec3 way, Vec3 eye, double size, float a, float t) {
        Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        double tilt = 0.35 * Math.sin(t), c = Math.cos(tilt), n = Math.sin(tilt), u = size / 10;
        Vec3 x = right.scale(c * u).add(up.scale(n * u)), y = up.scale(c * u).subtract(right.scale(n * u)), o = p.subtract(x.scale(4)).subtract(y.scale(5));
        for (double[] q : FACE) TaleFx.quad(f, o.add(x.scale(q[0])).add(y.scale(q[3])), o.add(x.scale(q[2])).add(y.scale(q[3])), o.add(x.scale(q[2])).add(y.scale(q[1])), o.add(x.scale(q[0])).add(y.scale(q[1])), SOUL, 0.72F * a, 0.72F * a);
        Vec3 back = way.lengthSqr() < 1e-6 ? y.scale(-9) : way.normalize().scale(-1.1 * size);
        TaleFx.quad(f, o.add(x.scale(0.4)), o.add(x.scale(7.6)), o.add(x.scale(5)).add(back), o.add(x.scale(3)).add(back), SOUL, 0.55F * a, 0);
    }

    /** The whole of it turning: arms of light round the bowl, down on the sand and up over it, and a column of it out of him to the moon. */
    private static void storm(TaleFx.Frame f, float t, Vec3 into, Vec3 eye) {
        float k = GuardianScene.storm(BossState.P4_SOULS, t);
        if (k <= 0) return;
        for (int i = 0; i < 150; i++) {
            float life = (t * (0.011F + 0.007F * rnd(i, 21)) + rnd(i, 22)) % 1;
            double r0 = 14 + 17 * rnd(i, 23), y0 = -into.y + 0.3 + (i % 3 == 0 ? 0 : 14 * rnd(i, 24)), turn = 6.28 * rnd(i, 25);
            Vec3 last = null;
            for (int j = 0; j < 5; j++) {
                double u = life - 0.028 * j;
                if (u < 0) break;
                double e = Math.pow(u, 1.5), a = turn + 5.2 * e, r = r0 * (1 - e) + 0.6;
                Vec3 p = into.add(Math.cos(a) * r, y0 * (1 - e * e), Math.sin(a) * r);
                if (last != null) streak(f, p, last, eye, 0.13 + 0.10 * rnd(i, 26), j == 1 ? SOUL_CORE : SOUL, 0.55F * k * (1 - (j - 1) / 4F) * Math.min(1, life * 5) * (float) (1 - 0.3 * u));
                last = p;
            }
        }
        // up out of him
        float beat = 0.8F + 0.2F * Mth.sin(t * 1.7F);
        Vec3 side = into.subtract(eye).cross(new Vec3(0, 1, 0)).normalize(), top = into.add(0, 70, 0);
        for (double[] w : new double[][]{{2.6, 0.16}, {1.2, 0.30}, {0.4, 0.55}}) TaleFx.quad(f, into.add(side.scale(w[0] * beat)), into.subtract(side.scale(w[0] * beat)), top.subtract(side.scale(w[0])), top.add(side.scale(w[0])), w[0] < 1 ? SOUL_CORE : SOUL, (float) w[1] * k, (float) w[1] * k * 0.4F);
    }

    private static float flight(int i) { return i == 0 ? GuardianScene.FLIGHT - 2 : GuardianScene.FLIGHT; }

    /** One soul, {@code k} of the way over in an arc: a bright head, a tail. */
    private static void wisp(TaleFx.Frame f, Vec3 from, Vec3 to, float k, float size, int seed, int tail, double lift) {
        double sway = ((seed >> 3 & 15) - 7.5) * 0.5;
        Vec3 side = to.subtract(from).cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-6 ? Vec3.ZERO : side.normalize().scale(sway);
        for (int j = 0; j <= tail; j++) {
            double u = k - 0.028 * j;
            if (u < 0) break;
            double e = u * u * (3 - 2 * u), h = Math.sin(u * Math.PI);
            Vec3 p = from.lerp(to, e).add(side.scale(h)).add(0, h * lift, 0);
            float q = 1 - j / (tail + 1F);
            glow(f, p, size * (0.35 + 0.65 * q), SOUL, 0.72F * q);
            if (j == 0) glow(f, p, size * 0.42, SOUL_CORE, 0.7F);
        }
    }

    // ------------------------------------------------------------------ the dark

    /** A place on the front of him, in his rig's texels (x to his left, y up), {@code off} out from it. */
    private static Vec3 on(Him h, double x, double y, double off) {
        Vec3 mid = h.eyeR.lerp(h.eyeL, 0.5), a = h.eyeL.subtract(h.eyeR).scale(1 / 9.0), b = mid.subtract(h.scar);
        b = b.subtract(a.scale(b.dot(a) / a.lengthSqr())).normalize().scale(a.length());          // (the scar is off to one side)
        return mid.add(a.scale(x)).add(b.scale(y - 19.5)).add(a.cross(b).normalize().scale(off * a.length()));
    }

    /** A square of the front of him. */
    private static void texels(TaleFx.Frame f, Him h, double x, double y, double w, double tall, double off, float[] c, float a) {
        if (a > 0.004F) TaleFx.quad(f, on(h, x, y, off), on(h, x + w, y, off), on(h, x + w, y + tall, off), on(h, x, y + tall, off), c, a, a);
    }

    /**
     * In the black. Light, out of nowhere, a thread at a time and then a great many: it comes in low, finds something standing there, goes round it, up it, and into it. There is
     * nothing to be seen of him but where they go behind him and come out again.
     */
    private static void streaks(TaleFx.Frame f, float t, Vec3 him) {
        float from = at("streaks"), until = at("eyes") - 4;
        if (t < from || t > until + 40) return;
        for (int i = 0; i < 64; i++) {
            // one; another; and then they do not stop
            float born = from + (until - 34 - from) * (float) Math.pow(i / 64.0, 0.62), life = 44 + 14 * rnd(i, 1), head = (t - born) / life;
            if (head <= 0 || head >= 1.35F) continue;
            float side = rnd(i, 2) < 0.5F ? -1 : 1, start = rnd(i, 3) * 6.283F, turns = 1.1F + 1.1F * rnd(i, 4), far = 11 + 7 * rnd(i, 5), low = 0.15F + 3.2F * rnd(i, 6), high = 0.6F + 2.5F * rnd(i, 7), wide = 0.045F + 0.05F * rnd(i, 8);
            float[] c = COLD[i % 4];
            Vec3 last = null;
            for (int j = 0; j <= 22; j++) {
                float u = head - 0.016F * j;
                if (u > 1) continue;
                if (u < 0) break;
                Vec3 p = him.add(streak(u, side, start, turns, far, low, high));
                float a = (1 - j / 22F) * Math.min(1, u * 5) * (1 - 0.6F * ramp(u, 0.86F, 1));
                if (last != null) {
                    TaleFx.line(f, last, p, wide * (1.15 - j / 22.0), j < 3 ? SOUL_CORE : c, a);
                    TaleFx.line(f, last, p, wide * 3.6, c, 0.22F * a);
                } else glow(f, p, wide * 4.5, c, 0.8F * a);
                last = p;
            }
        }
    }

    /** One of them, {@code u} of the way: in from {@code far}, round him close, and in. */
    private static Vec3 streak(float u, float side, float start, float turns, float far, float low, float high) {
        float in = ramp(u, 0, 0.42F), round = ramp(u, 0.08F, 1), shut = ramp(u, 0.80F, 1);
        double a = start + side * turns * 6.283 * round, r = Mth.lerp(in, far, 1.75F) - 1.45 * shut;
        return new Vec3(Math.cos(a) * r, Mth.lerp(in, low * 1.6F, low) + (high - low) * ramp(u, 0.35F, 0.95F) + 0.25 * Math.sin(u * 9 + start), Math.sin(a) * r);
    }

    /** Round his sockets, on the Final Guardian's skin ({column, row, pink} from the outside of his right one; the other is its mirror): petals, as papon_muertos.png has them. */
    private static final int[][] SOCKET = {{1, 1, 1}, {2, 1, 1}, {3, 1, 0}, {4, 1, 1}, {5, 1, 1}, {5, 2, 1}, {6, 2, 0}, {6, 3, 0}, {6, 4, 1}, {6, 5, 1}, {6, 6, 1}, {5, 6, 0},
            {5, 7, 0}, {4, 7, 0}, {3, 7, 1}, {2, 7, 0}, {1, 7, 0}, {1, 6, 0}, {0, 6, 1}, {0, 5, 1}, {0, 4, 0}, {0, 3, 0}, {0, 2, 0}, {1, 2, 1}};

    private static void eyes(TaleFx.Frame f, float t, Him h) {
        float open = GuardianScene.eyes(BossState.P4_HALFBAKED, t), last = GuardianScene.eyes2(BossState.P4_HALFBAKED, t);
        for (int e = -1; e <= 1; e += 2) {
            if (open > 0) {
                // two of them, white, and there is nothing else
                float tall = 2.6F * open;
                texels(f, h, e * 4.5 - 2, 19.5 - tall / 2, 4, tall, 0.5, WHITE, 1);
                glow(f, on(h, e * 4.5, 19.5, 0.8), 0.55, WHITE, 0.45F * open);
                glow(f, on(h, e * 4.5, 19.5, 0.8), 1.2, COLD[1], 0.14F * open);
            }
            if (last > 0) {
                // his own: a line of it, and it opens, and flares, and burns
                float d = t - at("eyes2"), flare = ramp(d, 5, 9) * (1 - ramp(d, 9, 26)), tall = last * (1 + 0.45F * flare);
                texels(f, h, e * 4.5 - 1.5, 19.5 - 0.5 * tall, 3, tall, FRONT, SOUL, 1);
                texels(f, h, e * 4.5 - 0.5, 19.5 - 0.5 * tall, 1, tall, FRONT + 0.05, SOUL_CORE, 1);
                glow(f, on(h, e * 4.5, 19.5, FRONT + 0.4), 0.62 + 0.3 * flare, SOUL, (0.7F + 0.2F * flare) * last);
                if (flare > 0) glow(f, on(h, e * 4.5, 19.5, FRONT + 0.5), 0.3 + 0.2 * flare, WHITE, 0.6F * flare);
            }
            if (t >= at("petals") && t < at("flash")) flowers(f, h, t, e);
        }
    }

    /** The flowers round one of them ({@code e} -1 his right): a spark goes round like a fuse, and every petal it comes to catches, burns white, and is there; and they go on burning, low, and
     *  up once more as his eyes open. */
    private static void flowers(TaleFx.Frame f, Him h, float t, int e) {
        int n = SOCKET.length;
        float woke = t - at("eyes2"), up = ramp(woke, 4, 8) * (1 - ramp(woke, 12, 34));
        for (int i = 0; i < n; i++) {
            float d = t - GuardianScene.petal(i, n);
            if (d < 0) continue;
            double x = (e < 0 ? SOCKET[i][0] : 15 - SOCKET[i][0]) - 8, y = 23 - SOCKET[i][1];
            float hot = Math.max(1 - ramp(d, 1, 15), 0.14F * up), burn = Math.max(Math.max(1 - ramp(d, 8, 26), 0.34F), up);
            float[] c = FIESTA[SOCKET[i][2]];
            texels(f, h, x, y, 1, 1, FRONT, new float[]{Mth.lerp(hot, c[0], 1), Mth.lerp(hot, c[1], 0.86F), Mth.lerp(hot, c[2], 0.55F)}, Mth.lerp(hot, 0.40F + 0.07F * Mth.sin(t * 0.9F + i * 1.7F), 1));
            if (d < 7) glow(f, on(h, x + 0.5, y + 0.5, FRONT + 0.4), 0.24, FIRE[1], 0.75F * (1 - d / 7));
            // what it burns with, in squares half as big as his: tongues of it that lean and lick, off the top of the ring, and low ones off the bottom of it; yellow at the foot, red
            // at the tip
            boolean top = SOCKET[i][1] <= 2, foot = SOCKET[i][1] >= 6;
            if (top || foot) for (int k = 0; k < 2; k++) {
                double at = x + 0.5 * k, w = at + (e + 1) * 9, lick = 0.5 + 0.5 * Math.sin(w * 2.0 + t * 0.31) * Math.sin(w * 0.9 - t * 0.47 + 1.3), high = burn * (top ? 5.2 : 2.6) * (1.12 * Math.pow(lick, 1.5) - 0.10) * (0.8 + 0.4 * rnd((int) (t * 0.7F) * 40 + i * 2 + k, 22));
                if (high < 0.3) continue;
                for (int c2 = 0; c2 * 0.5 < high; c2++) {
                    double g = c2 * 0.5 / high, lean = Math.round(2 * 0.9 * g * g * Math.sin(t * 0.33 + w * 0.6)) / 2.0;
                    if (g > 0.75 && rnd((int) (t * 0.7F) * 17 + i * 2 + k, 23) < 0.35F) break;
                    texels(f, h, at + lean, y + 1 + 0.5 * c2, 0.5, 0.5, FRONT + 0.1, FLAME[g < 0.3 ? 0 : g < 0.68 ? 1 : 2], (float) (0.95 - 0.35 * g) * Math.min(1, d / 3));
                }
            }
            // embers off it
            for (int k = 0; k < 2; k++) {
                float life = 14 + 12 * rnd(i, 80 + k), age = d / life + (d < life ? 0 : rnd(i, 90 + k));
                int turn = (int) age, seed = i * 31 + k * 7 + turn * 131 + (e + 1) * 17;
                float g = age - turn;
                if (rnd(seed, 3) > burn * 0.8F) continue;
                double wide = 0.34 * (1 - 0.5 * g), px = x + rnd(seed, 5) + 0.7 * g * Math.sin(age * 5 + seed), py = y + 0.8 + g * (3 + 4.5 * rnd(seed, 6));
                texels(f, h, px - wide / 2, py - wide / 2, wide, wide, FRONT + 0.3, FIRE[g < 0.3F ? 0 : g < 0.65F ? 1 : 2], 1 - g * g);
            }
            // and sparks, as it catches
            if (d < 13) for (int k = 0; k < 3; k++) {
                float a = 6.283F * rnd(i * 5 + k, 7 + e), v = 0.22F + 0.35F * rnd(i * 5 + k, 8), was = Math.max(0, d - 1.4F);
                if (d > 7 + 6 * rnd(i, 9 + k)) continue;
                TaleFx.line(f, on(h, x + 0.5 + Mth.cos(a) * v * was, y + 0.5 + Mth.sin(a) * v * was + 0.10 * was - 0.022 * was * was, FRONT + 0.4), on(h, x + 0.5 + Mth.cos(a) * v * d, y + 0.5 + Mth.sin(a) * v * d + 0.10 * d - 0.022 * d * d, FRONT + 0.4), 0.012, FIRE[k % 2], 1 - d / 13);
            }
        }
        // the spark itself
        for (int i = 0; i < n; i++) {
            float a = GuardianScene.petal(i, n), b = GuardianScene.petal(i + 1, n);
            if (t < a || t >= b) continue;
            int[] p = SOCKET[i], q = SOCKET[Math.min(n - 1, i + 1)];
            double k = (t - a) / (b - a), x = Mth.lerp(k, p[0], q[0]), y = 23 - Mth.lerp(k, p[1], q[1]);
            Vec3 at = on(h, (e < 0 ? x : 15 - x) - 7.5, y + 0.5, FRONT + 0.6);
            glow(f, at, 0.10, WHITE, 1);
            glow(f, at, 0.30 + 0.05 * Math.sin(t * 5), FIRE[1], 0.85F);
        }
    }

    /** How far in front of his face they are, in his texels: his hair hangs over the top of his eyes, and in the dark it is a black box cut out of them. */
    private static final double FRONT = 3.2;

    private static final float[][] FLAME = {{1F, 0.70F, 0.16F}, {1F, 0.40F, 0.04F}, {0.72F, 0.12F, 0.02F}};
    /** Fire, as it goes up: yellow, orange, red. */
    private static final float[][] FIRE = {{1F, 0.88F, 0.45F}, {1F, 0.52F, 0.10F}, {0.85F, 0.16F, 0.04F}};

    // ------------------------------------------------------------------ all of it

    /** Off him, {@code d} ticks on: white, and then every colour there is, across the sand and up into the sky. */
    private static void burst(TaleFx.Frame f, float d, Vec3 him) {
        if (d < 0) return;
        Vec3 c = him.add(0, 1.6, 0);
        if (d < 26) {
            glow(f, c, 5 + d * 1.6, WHITE, (float) Math.pow(1 - d / 26, 1.5));
            glow(f, c, 12 + d * 1.9, FIESTA[0], 0.55F * (1 - d / 26));
        }
        // a pillar of it, up
        float tower = ramp(d, 0, 4) * (1 - ramp(d, 24, 70));
        if (tower > 0) for (int i = 0; i < 14; i++) {
            double a = i * Math.PI / 7 + d * 0.03, b = a + Math.PI / 7, r = 1.5 + 1.8 * (1 - ramp(d, 0, 30)), top = 60 * ramp(d, 0, 7);
            TaleFx.quad(f, him.add(Math.cos(a) * r, 0.05, Math.sin(a) * r), him.add(Math.cos(b) * r, 0.05, Math.sin(b) * r), him.add(Math.cos(b) * r * 1.9, top, Math.sin(b) * r * 1.9), him.add(Math.cos(a) * r * 1.9, top, Math.sin(a) * r * 1.9), FIESTA[i % 2 == 0 ? 0 : 1], 0.5F * tower, 0);
        }
        // three rings of it, over the sand and up the stands
        for (int n = 0; n < 3; n++) {
            float e = d - n * 5, ring = e * (1.75F - 0.25F * n);
            if (e < 0 || e > 40) continue;
            float a = 0.95F * (1 - e / 40);
            for (int i = 0; i < 64; i++) {
                double q = i * Math.PI / 32, z = q + Math.PI / 32, tall = 2.0 * (1 - e / 46);
                Vec3 p = him.add(Math.cos(q) * ring, 0.06, Math.sin(q) * ring), w = him.add(Math.cos(z) * ring, 0.06, Math.sin(z) * ring), back = new Vec3(Math.cos(q), 0, Math.sin(q)).scale(Math.min(ring, 5)), end = new Vec3(Math.cos(z), 0, Math.sin(z)).scale(Math.min(ring, 5));
                TaleFx.quad(f, w, p, p.add(0, tall, 0), w.add(0, tall, 0), FIESTA[n], a, 0);
                TaleFx.quad(f, w, p, p.subtract(back), w.subtract(end), FIESTA[n], 0.7F * a, 0);
            }
        }
        // and pieces of light, thrown
        if (d < 60) for (int i = 0; i < 150; i++) {
            float k = d / (30 + 28 * rnd(i, 61));
            if (k >= 1) continue;
            double a = i * 2.39996, up = 0.15 + 1.2 * rnd(i, 62), v = (0.5 + 0.9 * rnd(i, 63)) * (1 - Math.pow(0.93, d)) / 0.07, w = (0.5 + 0.9 * rnd(i, 63)) * (1 - Math.pow(0.93, Math.max(0, d - 2.5))) / 0.07;
            Vec3 o = new Vec3(Math.cos(a), up, Math.sin(a)), p = c.add(o.scale(v)).add(0, -0.012 * d * d, 0), q = c.add(o.scale(w)).add(0, -0.012 * Math.pow(Math.max(0, d - 2.5), 2), 0);
            TaleFx.line(f, q, p, 0.16 * (1 - 0.6 * k), FIESTA[i % 5], 0.95F * (1 - k));
            if (i % 3 == 0) glow(f, p, 0.35, WHITE, 0.8F * (1 - k));
        }
    }

    /** What it leaves of the place, {@code d} ticks after: rockets over it, flowers up out of the sand wherever it went, and it rains marigolds. */
    private static void house(TaleFx.Frame f, float d) {
        if (d < 0) return;
        rockets(f, d, GuardianScene.ROCKETS.length);
        blooms(f, d);
        petals(f, d);
    }

    private static void rockets(TaleFx.Frame f, float d, int most) {
        if (d > -11) for (int n = 0; n < most; n++) {
            float[] q = GuardianScene.ROCKETS[n];
            float e = d - q[0];
            Vec3 c = new Vec3(q[1], q[2], q[3]);
            // up
            if (e > -11 && e < 0) {
                double k = 1 + e / 11, y = Mth.lerp(1 - (1 - k) * (1 - k), 6, q[2]), z = Mth.lerp(1 - (1.18 - k) * (1.18 - k), 6, q[2]);
                TaleFx.line(f, new Vec3(q[1], Math.min(y, z), q[3]), new Vec3(q[1], y, q[3]), 0.16, HOT, 0.8F);
            }
            if (e < 0 || e > 46) continue;
            float gone = 1 - ramp(e, 20, 46), wide = q[4];
            float[] col = FIESTA[(int) q[5]], two = FIESTA[((int) q[5] + 1 + n % 2) % 5];
            if (e < 7) { glow(f, c, wide * 0.7, WHITE, 0.9F * (1 - e / 7)); glow(f, c, wide * 1.5, col, 0.5F * (1 - e / 7)); }
            double r = wide * (1 - Math.pow(0.87, e)), rr = wide * (1 - Math.pow(0.87, Math.max(0, e - 3.5)));
            for (int i = 0; i < 46; i++) {
                double v = 1 - 2 * (i + 0.5) / 46, h = Math.sqrt(1 - v * v), a = i * 2.39996 + n;
                boolean inner = i % 3 == 0;
                double s = inner ? 0.55 : 1;
                Vec3 o = new Vec3(Math.cos(a) * h, v, Math.sin(a) * h), p = c.add(o.scale(r * s)).add(0, -0.004 * e * e, 0), w = c.add(o.scale(rr * s)).add(0, -0.004 * e * e + 0.02 * e, 0);
                TaleFx.line(f, w, p, 0.20, inner ? two : col, 0.95F * gone);
                glow(f, p, 0.42, inner ? two : col, 0.8F * gone * (e > 14 && (i + (int) e) % 4 == 0 ? 0.3F : 1));
            }
        }
    }

    /** The first of them round his knee, the last at the foot of the wall: each comes up as it goes by. */
    private static void blooms(TaleFx.Frame f, float d) {
        float there = 1 - ramp(d, 470, 560);
        if (there <= 0) return;
        for (int i = 0; i < 260; i++) {
            double k = Math.sqrt((i + 0.5) / 260), a = i * 2.39996, x = Math.cos(a) * k * (GuardianScene.A - 3), z = Math.sin(a) * k * (GuardianScene.B - 3), r = Math.sqrt(x * x + z * z);
            if (r < 3.6) continue;
            float e = d - (float) r / 1.75F - 1, up = ramp(e, 0, 7) + 0.28F * Mth.sin(Mth.clamp(e / 13, 0, 1) * Mth.PI) * ramp(e, 4, 7);
            if (up <= 0.02F) continue;
            // (low, where he is looked at from)
            boolean lane = z > -1 && z < 11 && Math.abs(x) < 6.5 || z < 0 && z > -12 && Math.abs(x) < 3;
            float size = (lane ? 0.5F + 0.15F * rnd(i, 71) : 0.8F + 0.5F * rnd(i, 71)) * there;
            f.things().add(new TaleFx.Thing("finale_end_flowers_" + i % 3, new Matrix4f().translation((float) (x + rnd(i, 72) - 0.5), 0, (float) (z + 1 + rnd(i, 73) - 0.5)).rotateY(i * 1.3F).scale(size, size * up * (1 + 0.4F * rnd(i, 74)), size), 1));
        }
    }

    /** Marigolds, {@code d} ticks on: thrown up by it, everywhere at once, coming down; and they lie where they fall. */
    private static void petals(TaleFx.Frame f, float d) {
        if (d > 560) return;
        float there = 1 - ramp(d, 460, 560);
        for (int i = 0; i < 900; i++) {
            double r = Math.sqrt(rnd(i, 1)), a = rnd(i, 2) * 6.283, out = ramp(d, 0, 16);
            double y = 1 + 38 * rnd(i, 3) * (1 - Math.pow(0.86, d)) - Math.max(0, d - 8) * (0.055 + 0.05 * rnd(i, 4)), lies = 0.03 + 0.0004 * (i % 40);
            boolean down = y <= lies;
            float sway = down ? 0 : Mth.sin(d * 0.06F + i) * 0.5F, spin = down ? i : d * (0.05F + 0.08F * rnd(i, 5)) + i, tip = down ? 1.5708F : d * 0.07F * (0.4F + rnd(i, 6)) + i;
            Vec3 p = new Vec3(Math.cos(a) * r * 46 * out + sway, Math.max(y, lies), 1 + Math.sin(a) * r * 36 * out);
            Vec3 x = new Vec3(Math.cos(spin), 0, Math.sin(spin)).scale(0.095), z = new Vec3(-Math.sin(spin) * Math.sin(tip), Math.cos(tip), Math.cos(spin) * Math.sin(tip)).scale(0.14);
            if (inTheEye(p)) continue;
            TaleFx.quad(f, p.subtract(x).subtract(z), p.add(x).subtract(z), p.add(x.scale(0.7)).add(z), p.subtract(x.scale(0.7)).add(z), MARIGOLD[i % 3], 0.85F * there, 0.7F * there);
        }
    }

    // ------------------------------------------------------------------ the bow

    /** The moon, as he sees it. */
    public static final Vec3 MOON = new Vec3(0, Math.sin(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST, -Math.cos(PaponBossEntity.MOON_ELEV) * PaponBossEntity.MOON_DIST);

    private static void bow(TaleFx.Frame f, float t, Vec3 him, Him h) {
        float form = GuardianScene.BOW_FORM, loose = GuardianScene.BOW_LOOSE, hit = GuardianScene.BOW_HIT;
        Vec3 hand = h.hand != null ? h.hand : him.add(0, 2, -1);
        // what is left in the air of them, into his fist
        if (t < form + 8) for (int i = 0; i < 40; i++) {
            float k = (t + 7 - 9 * rnd(i, 31)) / 12;
            if (k <= 0 || k >= 1) continue;
            double a = rnd(i, 32) * 6.283, b = rnd(i, 33) * 3.1416 - 1.2, r = (1 - k * k) * (1.6 + 2.2 * rnd(i, 34));
            glow(f, hand.add(Math.cos(a) * Math.cos(b) * r, Math.sin(b) * r, Math.sin(a) * Math.cos(b) * r), 0.12, i % 3 == 0 ? SOUL_CORE : SOUL, 0.9F * k);
        }
        float got = t - form;
        if (got >= 0 && got < 16) glow(f, hand, 0.6 + got * 0.10, SOUL_CORE, 0.8F * (1 - got / 16));
        float pull = ramp(t, 34, loose - 4) * (t < loose ? 1 : 0);
        glow(f, hand, 0.35 + 0.35 * pull, SOUL, 0.5F * pull * (0.85F + 0.15F * Mth.sin(t * 1.1F)));
        // the string, to his fist, wherever that is; and what is on it: of the same light, brighter the farther back it comes, longer than the bow
        Bow q = h.bow;
        if (q != null && t >= GuardianScene.BOW_NOCK && t < loose) {
            Vec3 way = hand.subtract(q.draw).normalize(), tip = hand.add(way.scale(1.5));
            for (Vec3 end : new Vec3[]{q.up, q.low}) TaleFx.line(f, end, q.draw, 0.035, SOUL_CORE, 0.95F);
            float on = ramp(t, GuardianScene.BOW_NOCK, GuardianScene.BOW_NOCK + 6);
            TaleFx.line(f, q.draw, q.draw.lerp(tip, on), 0.07 + 0.03 * pull, SOUL_CORE, 0.95F);
            TaleFx.line(f, q.draw, q.draw.lerp(tip, on), 0.2 + 0.14 * pull, SOUL, 0.45F);
            glow(f, q.draw.lerp(tip, on), 0.28 + 0.5 * pull, SOUL_CORE, 0.55F + 0.4F * pull);
            glow(f, q.draw, 0.3, SOUL, 0.6F);
        }
        // away; and it is a long way, and it gets there
        if (t >= loose && t < hit + 40) {
            Vec3 from = hand;
            float k = Mth.clamp((t - loose) / (hit - loose), 0, 1), gone = t > hit ? Math.max(0, 1 - (t - hit) / 14F) : 1;
            Vec3 head = from.lerp(MOON, k * k), tail = from.lerp(MOON, Math.max(0, k * k - 0.3));
            TaleFx.line(f, tail, head, 0.22 + 1.6 * k * k, SOUL_CORE, 0.95F * gone);
            TaleFx.line(f, tail, head, 0.5 + 3.4 * k * k, SOUL, 0.35F * gone);
            TaleFx.line(f, from, tail, 0.12, SOUL, 0.35F * Math.max(0, 1 - (t - loose) / 30F));
            float in = t - hit;
            if (in >= 0) { glow(f, MOON.scale(0.97), 26 + in * 3.4, SOUL_CORE, 0.95F * Math.max(0, 1 - in / 12)); glow(f, MOON.scale(0.97), 60 + in * 2, SOUL, 0.5F * Math.max(0, 1 - in / 38)); }
        }
    }

    private static final float[] DUST = {0.40F, 0.36F, 0.32F};

    /** The ground (GuardianScene.quake): the flowers that lie on the sand hop on it, and dust comes down off the rim of the house, all the way round. */
    private static void tremor(TaleFx.Frame f, BossState s, float t) {
        float now = GuardianScene.quake(s, t);
        if (now > 0.05F) for (int i = 0; i < 130; i++) {
            float beat = (t * (0.13F + 0.05F * rnd(i, 71)) + rnd(i, 72)) % 1;
            double a = rnd(i, 73) * 6.283, r = 2.5 + 15 * Math.sqrt(rnd(i, 74)), high = 0.06 + 1.5 * now * (0.4 + 0.6 * rnd(i, 75)) * 4 * beat * (1 - beat), w = 0.07 + 0.07 * rnd(i, 76), turn = t * 0.5 + i;
            Vec3 p = GuardianScene.MARK.add(Math.cos(a) * r, high, Math.sin(a) * r), x = new Vec3(Math.cos(turn) * w, 0.4 * w, Math.sin(turn) * w), y = new Vec3(-Math.sin(turn) * w, 0.5 * w, Math.cos(turn) * w);
            if (inTheEye(p)) continue;
            TaleFx.quad(f, p.subtract(x), p.subtract(y), p.add(x), p.add(y), MARIGOLD[i % 3], 0.8F, 0.8F);
        }
        for (int i = 0; i < 150; i++) {
            float life = 30 + 22 * rnd(i, 81), born = (t + life * rnd(i, 82)) % life, much = GuardianScene.quake(s, t - born * 0.6F);
            if (much < 0.12F) continue;
            double a = i * 6.283 / 150 + 0.05 * rnd(i, 83), in = 0.93, k = born / life;
            Vec3 p = new Vec3(Math.cos(a) * GuardianScene.A * in, 27.5 - 17 * k * k - 3 * k, Math.sin(a) * GuardianScene.B * in), x = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.35 + 0.9 * k), y = new Vec3(0, 0.7 + 1.8 * k, 0);
            TaleFx.quad(f, p.subtract(x).add(y), p.subtract(x).subtract(y), p.add(x).subtract(y), p.add(x).add(y), DUST, 0.34F * much * (float) (1 - k), 0.05F * much);
        }
    }

    /** What it takes with it when it comes: teeth, and pieces of the moon as big as houses. */
    private static void out(TaleFx.Frame f, BossState s, float t) {
        Vec3 up = new Vec3(0, Math.cos(PaponBossEntity.MOON_ELEV), Math.sin(PaponBossEntity.MOON_ELEV)), way = GuardianScene.MOUTH.scale(-1).normalize();
        for (int kind = 0; kind < 2; kind++) {
            float gone = t - at(kind == 0 ? "out1" : "out2") - (kind == 0 ? 4 : GuardianScene.HOLD[1] - 3);
            for (int i = 0; i < 34; i++) {
                float d = gone - (kind == 0 ? 60 * rnd(i, 91) * rnd(i, 92) : 3 * rnd(i, 91));
                if (d < 0 || d > 62) continue;
                double a = rnd(i, 93) * 6.283, fast = kind == 0 ? 0.12 : 0.55, turn = d * (0.05 + 0.08 * rnd(i, 94)) + i, r = 0.35 + 1.1 * rnd(i, 95) * rnd(i, 95);
                float side = 0.5F + 0.5F * (float) Math.abs(Math.cos(turn)), fades = Math.min(1, (62 - d) / 16);
                float[] c = {0.62F * side, 0.60F * side, 0.50F * side};
                Vec3 p = GuardianScene.MOUTH.add(Math.cos(a) * (13 + d * fast), 0, 0).add(up.scale(Math.sin(a) * (11 + d * fast))).add(way.scale(d * (0.25 + 1.5 * fast * rnd(i, 96)))).add(0, -0.028 * d * d, 0);
                Vec3 x = new Vec3(Math.cos(turn) * r, Math.sin(turn) * r, 0), y = new Vec3(-Math.sin(turn) * r, Math.cos(turn) * r, 0.5 * r);
                TaleFx.quad(f, p.subtract(x), p.subtract(y), p.add(x), p.add(y), c, fades, fades);
            }
        }
    }

    /** What comes up out of them with it: green fire, down in the throat of it and then all over whoever it is roaring at. */
    private static void breath(TaleFx.Frame f, BossState s, float t) {
        for (int kind = 0; kind < 2; kind++) for (int from : GuardianScene.roars(kind)) {
            float r = t - from;
            if (r < 0 || r > 54) continue;
            com.groid.papon.boss.SerpentPath path = GuardianScene.path(kind);
            double q = GuardianScene.run(kind, GuardianScene.flown(kind, s, t));
            Vec3 snout = path.at(q), way = snout.subtract(path.at(q - 5)).normalize(), throat = path.at(q - 7);
            float wide = ramp(r, 1, 7) * (1 - ramp(r, 34, 48));
            glow(f, throat, 4.6, SOUL, 0.62F * wide * (0.8F + 0.2F * Mth.sin(t * 1.9F)));
            glow(f, throat, 2.2, SOUL_CORE, 0.5F * wide);
            Vec3 x = way.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(way);
            for (int i = 0; i < 70; i++) {
                float d = r - 34 * rnd(i, 111), life = 9 + 10 * rnd(i, 112);
                if (d < 0 || d > life) continue;
                double a = rnd(i, 113) * 6.283 + d * 0.12, out = 0.4 + d * (0.10 + 0.32 * rnd(i, 114)), w = (0.16 + 0.34 * rnd(i, 115)) * (1 - 0.6 * d / life), turn = d * 0.4 + i;
                Vec3 p = throat.add(way.scale(2 + d * (0.9 + 0.7 * rnd(i, 116)))).add(x.scale(Math.cos(a) * out)).add(y.scale(Math.sin(a) * out + 0.004 * d * d));
                Vec3 u = x.scale(Math.cos(turn) * w).add(y.scale(Math.sin(turn) * w)), v = x.scale(-Math.sin(turn) * w).add(y.scale(Math.cos(turn) * w));
                float k = 1 - d / life;
                TaleFx.quad(f, p.subtract(u), p.subtract(v), p.add(u), p.add(v), d < 3 ? SOUL_CORE : SOUL, 0.95F * k, 0.95F * k);
            }
        }
    }

    /** The moon's: the green of it coming up its throat, what drops off its teeth, and who is in there (GuardianScene.jaw, inside). */
    private static void mouth(TaleFx.Frame f, BossState s, float t) {
        float open = GuardianScene.jaw(s, t);
        if (open <= 0) return;
        Vec3 m = GuardianScene.MOUTH, up = new Vec3(0, Math.cos(PaponBossEntity.MOON_ELEV), Math.sin(PaponBossEntity.MOON_ELEV));
        glow(f, m, 15 * open, SOUL, 0.28F * open * (0.9F + 0.1F * Mth.sin(t * 0.21F)));
        float n = s == BossState.P4_BOW ? t - at("jaw6") : 1000;
        for (int i = 0; i < 46; i++) {
            float d = n - 92 * rnd(i, 61) * rnd(i, 62);
            if (d < 0 || d > 60) continue;
            Vec3 p = m.add((rnd(i, 63) - 0.5) * 40, 0, 0).add(up.scale((i % 2 == 0 ? 6 : -9) * open - 0.022 * d * d));
            double r = 0.35 + 0.6 * rnd(i, 64), a = d * 0.1 + i;
            Vec3 x = new Vec3(Math.cos(a) * r, 0, 0).add(up.scale(Math.sin(a) * r)), y = new Vec3(-Math.sin(a) * r, 0, 0).add(up.scale(Math.cos(a) * r));
            TaleFx.quad(f, p.subtract(x), p.subtract(y), p.add(x), p.add(y), BONE_DUST, 0.75F * (1 - d / 60), 0.75F * (1 - d / 60));
        }
        float in = GuardianScene.inside(s, t);
        if (in <= 0) return;
        Vec3 at = m.add(0.5 * Mth.sin(t * 0.05F), 0, 1).add(up.scale(-0.5));
        for (int g = -1; g <= 1; g += 2) {
            // (long, down at the inner end, and a slit in it)
            Vec3 e = at.add(g * 4.6, 0, 0), in_ = e.add(-g * 2.7, 0, 0).add(up.scale(-0.9)), out = e.add(g * 3.0, 0, 0).add(up.scale(1.5));
            double h = 1.7 * in;
            TaleFx.quad(f, in_, e.add(up.scale(h * 0.75)), out, e.add(up.scale(-h * 0.8)), SOUL_CORE, 0.95F, 0.95F);
            TaleFx.quad(f, in_, e.add(up.scale(h * 0.75)), out, e.add(up.scale(-h * 0.8)), SOUL_CORE, 0.6F, 0.6F);
            glow(f, e, 4.4, SOUL, 0.42F * in);
        }
    }

    private static final float[] BONE_DUST = {0.62F, 0.66F, 0.58F};

    // ------------------------------------------------------------------ the lamps

    /** They stand in the light of the lamps: himself and his band from the goodbye on, and the dancers. */
    static boolean lit() {
        PaponBossEntity b = boss();
        return b != null && GuardianScene.lit(b.getBossState());
    }

    private static final float[] WARM = {1F, 0.80F, 0.46F};
    /** Along the top of the wall behind his band: where each lamp is, what it is on, its colour (FIESTA). */
    private static final float[][] LAMPS = {{-34, -10, 0}, {-22, -14, 1}, {-9, -4, 2}, {9, 4, 3}, {22, 14, 1}, {34, 10, 0}};

    private static void lamps(TaleFx.Frame f, BossState s, float t) {
        float one = GuardianScene.lamp(s, t), all = GuardianScene.lamps(s, t);
        if (one > 0) shaft(f, new Vec3(0, 27, -34.6), new Vec3(0, 0.05, -33.4), 0.5, 5.6, WARM, 0.15F * one);
        if (all <= 0) return;
        float d = s == BossState.P4_HONOR ? t - at("song") : 200;
        for (int i = 0; i < LAMPS.length; i++) {
            float[] q = LAMPS[i];
            // (each on the beat after the last; and slowly from side to side)
            float on = all * ramp(d, i * 1.5F, i * 1.5F + 2);
            double sway = 3.2 * Math.sin(t * 0.045 + i * 1.7);
            shaft(f, new Vec3(q[0], 25, -51), new Vec3(q[1] + sway, 0.05, -21.5 + 2.5 * Math.cos(t * 0.04 + i)), 0.45, 3.6, FIESTA[(int) q[2]], 0.17F * on);
            glow(f, new Vec3(q[0], 25, -51), 1.5 + 1.8 * (1 - ramp(d, i * 1.5F + 2, i * 1.5F + 14)), FIESTA[(int) q[2]], 0.9F * on);
        }
    }

    /** A lamp's light through the smoke of the place, and what it makes on the sand. */
    private static void shaft(TaleFx.Frame f, Vec3 from, Vec3 to, double thin, double wide, float[] c, float a) {
        for (int i = 0; i < 16; i++) {
            double p = i * Math.PI / 8, q = p + Math.PI / 8;
            Vec3 u = new Vec3(Math.cos(p), 0, Math.sin(p)), v = new Vec3(Math.cos(q), 0, Math.sin(q));
            TaleFx.quad(f, from.add(u.scale(thin)), from.add(v.scale(thin)), to.add(v.scale(wide)), to.add(u.scale(wide)), c, a, 0.12F * a);
            TaleFx.quad(f, to.add(u.scale(wide * 0.55)), to.add(v.scale(wide * 0.55)), to, to, c, 1.5F * a, 1.9F * a);
            TaleFx.quad(f, to.add(u.scale(wide * 0.55)), to.add(v.scale(wide * 0.55)), to.add(v.scale(wide)), to.add(u.scale(wide)), c, 1.5F * a, 0);
        }
    }

    // ------------------------------------------------------------------ the dancers, and the last of it

    /** Green out of the floor, and one of them in it: each of the six; and his. And down again, his, with petals over the place. */
    private static void girls(TaleFx.Frame f, float t) {
        for (int n = 0; n < GuardianScene.DANCERS.length; n++) {
            Vec3 g = GuardianScene.girl(n, BossState.P4_MUCHACHAS, t);
            float d = t - GuardianScene.rises(n), falls = t - at("falls") - 2;
            if (n == GuardianScene.HER && falls > 0) d = falls * 0.8F;
            if (d < -4 || d > 46) continue;
            float up = Math.min(ramp(d, -4, 3), 1 - ramp(d, 12, 46));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + d * 0.05, b = a + Math.PI / 4, r = 1.25;
                Vec3 p = g.add(Math.cos(a) * r, 0.04, Math.sin(a) * r), q = g.add(Math.cos(b) * r, 0.04, Math.sin(b) * r);
                double high = 2.2 + 1.2 * ((i * 5) % 3);
                TaleFx.quad(f, p, q, q.add(0, high, 0), p.add(0, high, 0), i % 2 == 0 ? SOUL : GILT, 0.42F * up, 0);
            }
            glow(f, g.add(0, 0.5, 0), 1.9, SOUL, 0.35F * up);
            for (int i = 0; i < 14; i++) {
                float k = (d + 10 * rnd(i, 41)) / 34;
                if (k > 0 && k < 1) glow(f, g.add((rnd(i, 42) - 0.5) * 2.4, 4 * k * (0.5 + rnd(i, 43)), (rnd(i, 44) - 0.5) * 2.4), 0.09, i % 2 == 0 ? HOT : SOUL_CORE, 0.8F * (1 - k));
            }
        }
    }

    /** Off his eye, the left of them. */
    private static void glint(TaleFx.Frame f, float t, Him h) {
        float d = t - at("glint");
        if (d < 0 || d > 11) return;
        float k = Mth.sin(Mth.clamp(d / 10, 0, 1) * Mth.PI);
        double c = 5.4, y = 20.1, r = 4.6 * k, w = 0.28;
        float turn = d * 0.05F;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + turn, x1 = Math.cos(a), y1 = Math.sin(a);
            TaleFx.quad(f, on(h, c - y1 * w, y + x1 * w, 1.2), on(h, c + y1 * w, y - x1 * w, 1.2), on(h, c + x1 * r + y1 * 0.03, y + y1 * r - x1 * 0.03, 1.2), on(h, c + x1 * r - y1 * 0.03, y + y1 * r + x1 * 0.03, 1.2), SOUL_CORE, k, 0.1F);
        }
        glow(f, on(h, c, y, 1.2), 0.22 * k + 0.02, SOUL_CORE, k);
    }

    // ------------------------------------------------------------------ in the game

    @Nullable
    static PaponBossEntity boss() {
        PaponBossEntity b = MuertosSky.boss();
        return b != null && b.inColiseum() && GuardianScene.on(b.getBossState()) && Cinematic.isActive() ? b : null;
    }

    /** There is nothing there but him: for what else would be drawn in it. */
    public static boolean black() {
        PaponBossEntity b = boss();
        return b != null && b.getBossState() == BossState.P4_HALFBAKED && GuardianScene.black(b.getBossState(), b.ticksInState() + Minecraft.getInstance().getFrameTime());
    }

    /** Nor any smoke or spark of the game's (his own smoke lay on his head, grey, all through it). */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && mc.level != null && black()) mc.particleEngine.setLevel(mc.level);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS && black()) {
            // the bowl itself: whatever of it has been drawn is gone, colour and depth, before he is
            RenderSystem.clearColor(0, 0, 0, 1);
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT | org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            PaponBossEntity b = boss();
            Vec3 cam = event.getCamera().getPosition().subtract(Cinematic.arenaMiddle(b));
            room(event.getPoseStack().last().pose(), GuardianScene.stand(b.getBossState(), b.ticksInState() + event.getPartialTick()).multiply(1, 0, 1).subtract(cam));
            return;
        }
        boolean sky = event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY;
        if (!sky && event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        float partial = event.getPartialTick(), t = b.ticksInState() + partial;
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        Matrix4f m = event.getPoseStack().last().pose();
        if (sky) {
            if (black()) room(m, GuardianScene.stand(b.getBossState(), t).multiply(1, 0, 1).subtract(cam));
            return;
        }
        Vec3 r = BossRenderer.eyePos(b, 1), l = BossRenderer.eyePos(b, -1), scar = BossRenderer.bonePos(b, "scar"), hand = BossRenderer.bonePos(b, "hand_l");
        if (r == null || l == null || scar == null) return;
        ColiseumCrowdEntity crowd = b.getBossState() != BossState.P4_SOULS ? null : b.level().getEntitiesOfClass(ColiseumCrowdEntity.class, b.getBoundingBox().inflate(160), e -> true).stream().findFirst().orElse(null);
        List<Vec3> band = new ArrayList<>();
        if (b.getBossState() == BossState.P4_SOULS) b.level().getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(160), e -> !e.hired()).stream()
                .sorted(java.util.Comparator.comparingInt(e -> e.getRole().ordinal())).forEach(e -> band.add(e.getPosition(partial).subtract(bowl)));
        Him h = new Him(r.subtract(bowl), l.subtract(bowl), scar.subtract(bowl), hand == null ? null : hand.subtract(bowl), bow(BossRenderer.bonePos(b, "hand_r"), BossRenderer.bonePos(b, "bow_tip_u"), BossRenderer.bonePos(b, "bow_tip_l"), bowl));
        TaleFx.draw(at(b.getBossState(), t, b.getPosition(partial).subtract(bowl), h, crowd == null ? List.of() : crowd.seatList(), band, cam), m, cam);
    }

    /** A black room round him and the camera, its floor on top of the sand (it was under it, and the whole floor lay there lit in the dark): whatever is outside it is behind its walls. */
    private static void room(Matrix4f m, Vec3 c) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double r = 16, lo = 0.03, hi = 13;
        double[][] v = {{-r, lo, -r}, {r, lo, -r}, {r, lo, r}, {-r, lo, r}, {-r, hi, -r}, {r, hi, -r}, {r, hi, r}, {-r, hi, r}};
        for (int[] s : new int[][]{{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}})
            for (int i : s) q.vertex(m, (float) (c.x + v[i][0]), (float) (c.y + v[i][1]), (float) (c.z + v[i][2])).color(0, 0, 0, 255).endVertex();
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
    }

    /** The world going out, over the picture. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        PaponBossEntity b = boss();
        if (b == null || b.getBossState() != BossState.P4_SOULS) return;
        float k = GuardianScene.dark(b.getBossState(), b.ticksInState() + event.getPartialTick());
        if (k > 0) event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), (int) (k * 255) << 24);
    }
}
