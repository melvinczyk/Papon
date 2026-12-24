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
 * Scene 6 (boss/GuardianScene has when): the souls out of the stands and the band and into him; the light of the whole house after them; the dark (a black room round him:
 * nothing else is there); the cracks in his crust, a texel at a time, and the crust off him; two eyes; ten thousand marigolds, in the air on the frame the lights come on;
 * the bow out of light, its arrow into the moon; green fire where his dancers come up; a glint. All of it worked out from the tick and where his face was drawn, no
 * particles: the game and the drawn clip (fight/FightDraw) show the same. Places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class GuardianFx {
    private GuardianFx() {}

    /** Where he has been drawn: his eyes and his scar (all on the flat front of him), the fist the bow is in. */
    public record Him(Vec3 eyeR, Vec3 eyeL, Vec3 scar, @Nullable Vec3 hand) {}

    private static final float[] SOUL = {0.32F, 1F, 0.52F}, SOUL_CORE = {0.9F, 1F, 0.93F}, EMBER = {1F, 0.46F, 0.1F}, HOT = {1F, 0.84F, 0.5F}, GILT = {1F, 0.72F, 0.26F};
    private static final float[][] MARIGOLD = {{1F, 0.52F, 0.06F}, {1F, 0.70F, 0.14F}, {0.95F, 0.36F, 0.04F}};

    private static float at(String beat) { return GuardianScene.at(beat); }

    private static float ramp(float t, float a, float b) { return GuardianScene.ramp(t, a, b); }

    private static float rnd(int i, int k) { return TaleFx.rnd(i, k); }

    private static void glow(TaleFx.Frame f, Vec3 p, double r, float[] c, float a) { TaleFx.glow(f, p, r, c, a); }

    /** {@code seats}: the stands' (as they are given: theirs go in the order of ColiseumCrowdRenderer.threshold); {@code band}: the thirteen, as they stand. */
    public static TaleFx.Frame at(BossState s, float t, Vec3 him, Him face, List<Coliseum.Seat> seats, List<Vec3> band) {
        TaleFx.Frame f = new TaleFx.Frame(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        switch (s) {
            case P4_SOULS -> souls(f, t, him.add(0, 1.6, 0), seats, band);
            case P4_HALFBAKED -> { baked(f, t, face); risen(f, t, him); petals(f, t - at("flash")); }
            case P4_BOW -> { petals(f, t + at("halfbaked_end") - at("flash")); bow(f, t, him, face); }
            case P4_SERPENTS -> petals(f, t + at("halfbaked_end") - at("flash") + at("bow_end"));
            case P4_MUCHACHAS -> girls(f, t);
            case P4_GOODTIME -> glint(f, t, face);
            default -> {}
        }
        return f;
    }

    // ------------------------------------------------------------------ the souls

    private static void souls(TaleFx.Frame f, float t, Vec3 into, List<Coliseum.Seat> seats, List<Vec3> band) {
        float sweep = (t - GuardianScene.STANDS) / (GuardianScene.STANDS_END - GuardianScene.STANDS);
        if (sweep > 0 && sweep < 1 + GuardianScene.SPAN) for (Coliseum.Seat q : seats) {
            float k = (sweep - ColiseumCrowdRenderer.threshold(q.seed())) / GuardianScene.SPAN;
            if (k > 0 && k < 1) wisp(f, new Vec3(q.x(), q.y() + 1.3, q.z()), into, k, 0.42F, q.seed(), 4, 7 + (q.seed() & 7));
        }
        for (int i = 0; i < band.size(); i++) {
            float k = (t - GuardianScene.soulAt(i)) / (i == 0 ? GuardianScene.FLIGHT + 12 : GuardianScene.FLIGHT);
            if (k > 0 && k < 1) wisp(f, band.get(i).add(0, 1.3, 0), into, k, i == 0 ? 0.9F : 0.7F, i * 31 + 7, i == 0 ? 14 : 9, i == 0 ? 1.2 : 4 + i % 4);
        }
        // each one lands in him; and all of them burn there
        for (int i = 0; i < band.size(); i++) {
            float d = t - GuardianScene.soulAt(i) - (i == 0 ? GuardianScene.FLIGHT + 12 : GuardianScene.FLIGHT);
            if (d >= 0 && d < 12) glow(f, into, (i == 0 ? 2.6 : 1.5) * (0.5 + d / 12), i == 0 ? SOUL_CORE : SOUL, (i == 0 ? 0.8F : 0.4F) * (1 - d / 12));
        }
        float in = GuardianScene.glow(BossState.P4_SOULS, t);
        glow(f, into, 2.2 + 0.2 * Mth.sin(t * 0.3F), SOUL, 0.30F * in * GuardianScene.lit(BossState.P4_SOULS, t));
        // and every lamp in the house after them
        float d0 = at("dark") - 12;
        for (int i = 0; i < 72; i++) {
            float k = (t - d0 - 8 * rnd(i, 1)) / 17;
            if (k <= 0 || k >= 1) continue;
            double a = i * Math.PI * 2 / 72, r = 1 - k * k * k;
            Vec3 p = new Vec3(Math.cos(a) * (Coliseum.A + 2), 3 + 9 * rnd(i, 2), Math.sin(a) * (Coliseum.B + 2));
            for (int j = 0; j < 3; j++) { double q = Math.min(1, r + 0.05 * j * k); glow(f, into.lerp(p, q), 0.5 - 0.12 * j, j == 0 ? HOT : EMBER, 0.7F - 0.2F * j); }
        }
    }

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
            glow(f, p, size * (0.35 + 0.65 * q), SOUL, 0.75F * q * q);
            if (j == 0) glow(f, p, size * 0.42, SOUL_CORE, 1);
        }
    }

    // ------------------------------------------------------------------ the crust

    /** A place on the front of him, in his rig's texels (x to his left, y up), {@code off} out from it. */
    private static Vec3 on(Him h, double x, double y, double off) {
        Vec3 mid = h.eyeR.lerp(h.eyeL, 0.5), a = h.eyeL.subtract(h.eyeR).scale(1 / 9.0), b = mid.subtract(h.scar).scale(1 / 12.5);
        return mid.add(a.scale(x)).add(b.scale(y - 19.5)).add(a.cross(b).normalize().scale(off * a.length()));
    }

    /** A square of the front of him. */
    private static void texels(TaleFx.Frame f, Him h, double x, double y, double w, double tall, double off, float[] c, float a) {
        if (a > 0.004F) TaleFx.quad(f, on(h, x, y, off), on(h, x + w, y, off), on(h, x + w, y + tall, off), on(h, x, y + tall, off), c, a, a);
    }

    private static void baked(TaleFx.Frame f, float t, Him h) {
        float blow = at("blow"), out = 1 - ramp(t, blow, blow + 5), eyes = GuardianScene.eyes(BossState.P4_HALFBAKED, t);
        if (t < blow + 5) for (int i = 0; i < GuardianScene.CRACKS.length; i++) {
            float from = at("crack" + (i + 1));
            int[][] run = GuardianScene.CRACKS[i];
            float got = (t - from) / 7 * run.length, hot = Math.max(0, 1 - (t - from) / 16), beat = 0.86F + 0.14F * Mth.sin(t * 0.7F + i * 1.7F);
            for (int j = 0; j < run.length && j < got; j++) {
                int x = run[j][0], y = run[j][1];
                texels(f, h, x, y, 1, 1, 0.75, HOT, (0.85F + 0.15F * hot) * beat * out);
                texels(f, h, x - 1, y - 1, 3, 3, 0.7, EMBER, (0.13F + 0.12F * hot) * beat * out);
                if (j % 3 == 1) glow(f, on(h, x + 0.5, y + 0.5, 1.4), 0.42, EMBER, (0.20F + 0.35F * hot) * beat * out);
            }
        }
        float d = t - blow;
        if (d >= 0 && d < 40) {
            Vec3 mid = on(h, 0, 13, -8);
            glow(f, mid, 3.4 - d * 0.1, HOT, Math.max(0, 0.95F * (1 - d / 9)));
            glow(f, mid, 5.2, EMBER, Math.max(0, 0.6F * (1 - d / 15)));
            crust(f, d, h);
            for (int i = 0; i < 60; i++) {
                float k = d / (14 + 22 * rnd(i, 21));
                if (k >= 1) continue;
                double a = rnd(i, 22) * 6.283, r = (0.8 + 5 * rnd(i, 23)) * (1 - (1 - k) * (1 - k));
                glow(f, mid.add(Math.cos(a) * r, (rnd(i, 24) - 0.35) * r - 1.6 * k * k, Math.sin(a) * r), 0.07 + 0.08 * rnd(i, 25), i % 3 == 0 ? HOT : EMBER, 0.95F * (1 - k));
            }
        }
        if (eyes > 0) for (int e = -1; e <= 1; e += 2) {
            // two of them, and there is nothing else
            float tall = 1.9F * eyes, on = 0.92F + 0.08F * Mth.sin(t * 0.35F + e);
            texels(f, h, e * 4.5 - 1.5, 19.5 - tall / 2, 3, tall, 0.5, HOT, on);
            texels(f, h, e * 4.5 - 1, 19.5 - tall * 0.3, 2, tall * 0.6, 0.55, SOUL_CORE, on);
            glow(f, on(h, e * 4.5, 19.5, 0.8), 0.62, EMBER, 0.55F * eyes * on);
            glow(f, on(h, e * 4.5, 19.5, 0.8), 1.25, EMBER, 0.16F * eyes);
        }
    }

    /** Plates of it off all four sides of him and the top, end over end. */
    private static void crust(TaleFx.Frame f, float d, Him h) {
        float alpha = 1 - ramp(d, 8, 26);
        if (alpha <= 0.01F) return;
        Vec3 a = h.eyeL.subtract(h.eyeR).scale(1 / 9.0), b = h.eyeR.lerp(h.eyeL, 0.5).subtract(h.scar).scale(1 / 12.5), n = a.cross(b).normalize().scale(a.length());
        double px = a.length();
        int i = 0;
        for (int side = 0; side < 4; side++) {
            double g = side * Math.PI / 2;
            Vec3 x = a.scale(Math.cos(g)).add(n.scale(-Math.sin(g))), z = n.scale(Math.cos(g)).add(a.scale(Math.sin(g))), mid = on(h, 0, 13, -8);
            for (int c = -6; c <= 6; c += 4) for (int r = 6; r <= 22; r += 4, i++) {
                Vec3 p = mid.add(x.scale(c)).add(b.scale(r - 13)).add(z.scale(8.4)), o = z.scale(1 / px), w = x.scale(1 / px);
                double v = 0.26 + 0.22 * rnd(i, 1), drag = (1 - Math.pow(0.94, d)) / 0.06;
                p = p.add(o.scale(v * drag)).add(w.scale((c * 0.03 + (rnd(i, 2) - 0.5) * 0.12) * drag)).add(0, (0.05 + 0.16 * rnd(i, 3)) * drag - 0.011 * d * d, 0);
                Matrix4f m = new Matrix4f((float) x.x, (float) x.y, (float) x.z, 0, (float) b.x, (float) b.y, (float) b.z, 0, (float) z.x, (float) z.y, (float) z.z, 0, (float) p.x, (float) p.y, (float) p.z, 1);
                m.rotateX(d * (0.10F + 0.35F * rnd(i, 4)) * (rnd(i, 5) < 0.5F ? -1 : 1)).rotateY(d * 0.25F * (rnd(i, 6) - 0.5F));
                f.things().add(new TaleFx.Thing("finale_tale_crust_" + "abcd".charAt(i % 4), m.scale(16F * 1.04F), alpha));
            }
        }
    }

    // ------------------------------------------------------------------ the lights

    private static void risen(TaleFx.Frame f, float t, Vec3 him) {
        float d = t - at("flash");
        if (d < 0) return;
        // a sun behind him, and what it does to the sand
        Vec3 c = him.add(0, 2.2, -1.6);
        float up = Math.max(0.30F, 1 - d / 26) * (1 - ramp(d, 70, 130));
        glow(f, c, 7.5, GILT, 0.42F * up);
        glow(f, c, 3.2, HOT, 0.55F * up);
        for (int i = 0; i < 18; i++) {
            double q = i * Math.PI / 9 + d * 0.0045, w = i % 2 == 0 ? 0.075 : 0.045, r = (i % 2 == 0 ? 13 : 9) * (0.55 + 0.45 * ramp(d, 0, 8));
            Vec3 u = new Vec3(Math.cos(q), Math.sin(q), 0), v = new Vec3(Math.cos(q + w), Math.sin(q + w), 0), z = new Vec3(Math.cos(q - w), Math.sin(q - w), 0);
            TaleFx.quad(f, c.add(z.scale(1.2)), c.add(v.scale(1.2)), c.add(v.scale(r)), c.add(z.scale(r)), GILT, 0.34F * up, 0);
        }
        float ring = d * 1.5F;
        if (d < 34) for (int i = 0; i < 56; i++) {
            double q = i * Math.PI / 28, e = q + Math.PI / 28;
            Vec3 a = new Vec3(Math.cos(q), 0, Math.sin(q)), b = new Vec3(Math.cos(e), 0, Math.sin(e)), m = new Vec3(0, 0.08, 1);
            TaleFx.quad(f, m.add(b.scale(ring)), m.add(a.scale(ring)), m.add(a.scale(Math.max(0, ring - 4))), m.add(b.scale(Math.max(0, ring - 4))), GILT, 0.7F * (1 - d / 34), 0);
        }
    }

    /** Marigolds, {@code d} ticks on: everywhere at once, coming down; and they lie where they fall. */
    private static void petals(TaleFx.Frame f, float d) {
        if (d < 0 || d > 560) return;
        float there = 1 - ramp(d, 460, 560);
        for (int i = 0; i < 620; i++) {
            double r = Math.sqrt(rnd(i, 1)) * 34, a = rnd(i, 2) * 6.283;
            double y = 1 + 34 * rnd(i, 3) - d * (0.055 + 0.05 * rnd(i, 4)), lies = 0.03 + 0.0004 * (i % 40);
            boolean down = y <= lies;
            float sway = down ? 0 : Mth.sin(d * 0.06F + i) * 0.5F, spin = down ? i : d * (0.05F + 0.08F * rnd(i, 5)) + i, tip = down ? 1.5708F : d * 0.07F * (0.4F + rnd(i, 6)) + i;
            Vec3 p = new Vec3(Math.cos(a) * r + sway, Math.max(y, lies), 1 + Math.sin(a) * r * 0.85);
            Vec3 x = new Vec3(Math.cos(spin), 0, Math.sin(spin)).scale(0.085), z = new Vec3(-Math.sin(spin) * Math.sin(tip), Math.cos(tip), Math.cos(spin) * Math.sin(tip)).scale(0.125);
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
        // away; and it is a long way, and it gets there
        if (t >= loose && t < hit + 40) {
            Vec3 from = him.add(0, 3.2, -1.4);
            float k = Mth.clamp((t - loose) / (hit - loose), 0, 1), gone = t > hit ? Math.max(0, 1 - (t - hit) / 14F) : 1;
            Vec3 head = from.lerp(MOON, k * k), tail = from.lerp(MOON, Math.max(0, k * k - 0.3));
            TaleFx.line(f, tail, head, 0.22 + 1.6 * k * k, SOUL_CORE, 0.95F * gone);
            TaleFx.line(f, tail, head, 0.5 + 3.4 * k * k, SOUL, 0.35F * gone);
            TaleFx.line(f, from, tail, 0.12, SOUL, 0.35F * Math.max(0, 1 - (t - loose) / 30F));
            float in = t - hit;
            if (in >= 0) { glow(f, MOON.scale(0.97), 26 + in * 3.4, SOUL_CORE, 0.95F * Math.max(0, 1 - in / 12)); glow(f, MOON.scale(0.97), 60 + in * 2, SOUL, 0.5F * Math.max(0, 1 - in / 38)); }
        }
    }

    // ------------------------------------------------------------------ the dancers, and the last of it

    private static void girls(TaleFx.Frame f, float t) {
        float d = t - at("rise");
        if (d < -4 || d > 46) return;
        float up = Math.min(ramp(d, -4, 3), 1 - ramp(d, 12, 46));
        for (Vec3 g : GuardianScene.GIRLS) {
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
    private static PaponBossEntity boss() {
        PaponBossEntity b = MuertosSky.boss();
        return b != null && b.inColiseum() && GuardianScene.on(b.getBossState()) && Cinematic.isActive() ? b : null;
    }

    /** There is nothing there but him: for what else would be drawn in it. */
    public static boolean black() {
        PaponBossEntity b = boss();
        return b != null && b.getBossState() == BossState.P4_HALFBAKED && GuardianScene.black(b.getBossState(), b.ticksInState() + Minecraft.getInstance().getFrameTime());
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        boolean sky = event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY;
        if (!sky && event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        float partial = event.getPartialTick(), t = b.ticksInState() + partial;
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        Matrix4f m = event.getPoseStack().last().pose();
        if (sky) {
            if (black()) room(m, GuardianScene.stand(b.getBossState(), t).subtract(cam));
            return;
        }
        Vec3 r = BossRenderer.eyePos(b, 1), l = BossRenderer.eyePos(b, -1), scar = BossRenderer.bonePos(b, "scar"), hand = BossRenderer.bonePos(b, "hand_l");
        if (r == null || l == null || scar == null) return;
        ColiseumCrowdEntity crowd = b.getBossState() != BossState.P4_SOULS ? null : b.level().getEntitiesOfClass(ColiseumCrowdEntity.class, b.getBoundingBox().inflate(160), e -> true).stream().findFirst().orElse(null);
        List<Vec3> band = new ArrayList<>();
        if (b.getBossState() == BossState.P4_SOULS) b.level().getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(160), e -> !e.hired()).stream()
                .sorted(java.util.Comparator.comparingInt(e -> e.getRole().ordinal())).forEach(e -> band.add(e.getPosition(partial).subtract(bowl)));
        Him h = new Him(r.subtract(bowl), l.subtract(bowl), scar.subtract(bowl), hand == null ? null : hand.subtract(bowl));
        TaleFx.draw(at(b.getBossState(), t, b.getPosition(partial).subtract(bowl), h, crowd == null ? List.of() : crowd.seatList(), band), m, cam);
    }

    /** A black room round him and the camera, over the sand: whatever is outside it is behind its walls. */
    private static void room(Matrix4f m, Vec3 c) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double r = 16, lo = -2.4, hi = 13;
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
