package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.finale.client.FinaleFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * What a stadium does for him (scene 3; boss/AuraScene has when): paper out of the stands, ribbons, flowers, rockets over the walls, fire round the sand, a camera
 * going off in every row; and what comes off him: the light behind him, the licks of it, a ring over the sand on every big one. And the hearts over one girl. All of it
 * worked out from the scene's clock, no particles: the game and the drawn clip (fight/FightDraw) show the same. Places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class AuraFx {
    private AuraFx() {}

    /**
     * {paper: 12 corners, rgb}, {light: 12 corners, rgb, near and far alpha, 1}, {glows: place, radius, rgb, alpha}; how much of the paper is still about;
     * {flames: 12 corners, rgb, alpha}: seen through, and hiding nothing.
     */
    public record Frame(List<float[]> paper, List<float[]> quads, List<float[]> glows, float left, List<float[]> flames) {
        public Frame(List<float[]> paper, List<float[]> quads, List<float[]> glows, float left) { this(paper, quads, glows, left, new ArrayList<>()); }

        int size() { return paper.size() + quads.size() + glows.size() + flames.size(); }
}

    private static final float[] GOLD = {1F, 0.72F, 0.22F}, PALE = {1F, 0.92F, 0.68F}, FIRE = {1F, 0.45F, 0.12F}, WHITE = {1, 1, 1}, PINK = {1F, 0.36F, 0.56F};
    /** The flag's, and gold (AuraScene.Shell.colour). */
    static final float[][] FLAG = {{0.12F, 0.68F, 0.30F}, {0.98F, 0.97F, 0.93F}, {0.88F, 0.15F, 0.18F}, {1F, 0.78F, 0.22F}, {0.62F, 0.22F, 1F}, {0.93F, 0.62F, 1F}};

    /** {@code t} the scene's clock, {@code eye} where it is seen from, in the bowl. */
    public static Frame at(float t, Vec3 eye) {
        Frame f = new Frame(new ArrayList<>(2048), new ArrayList<>(1024), new ArrayList<>(64), 1 - Mth.clamp((t - AuraScene.at("fight")) / AFTER, 0, 1));
        int drop = AuraScene.at("drop");
        if (drop > 50000) return f;
        lens = eye;
        flashes(f, t, eye);
        if (t >= drop) {
            paper(f, t);
            ribbons(f, t, eye);
            flowers(f, t);
            fire(f, t, eye);
            him(f, t, eye);
        }
        for (AuraScene.Shell s : AuraScene.shells()) rocket(f, s, t - s.at(), eye);
        hearts(f, t, eye);
        return f;
    }

    static float rnd(int i, int k) {
        int h = i * 0x9E3779B1 ^ k * 0x5BD1E995;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return ((h ^ h >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }

    // ------------------------------------------------------------------ the pieces

    private static Vec3 lens = Vec3.ZERO;

    /** Where the next pieces are seen from (at() has set its own). */
    static void from(Vec3 eye) { lens = eye; }

    static void sheet(Frame f, double x, double y, double z, Vec3 a, Vec3 b, float[] c, float lit) {
        f.paper.add(new float[]{(float) (x - a.x - b.x), (float) (y - a.y - b.y), (float) (z - a.z - b.z), (float) (x + a.x - b.x), (float) (y + a.y - b.y), (float) (z + a.z - b.z),
                (float) (x + a.x + b.x), (float) (y + a.y + b.y), (float) (z + a.z + b.z), (float) (x - a.x + b.x), (float) (y - a.y + b.y), (float) (z - a.z + b.z), c[0] * lit, c[1] * lit, c[2] * lit});
    }

    /** A square of fire or smoke: what is behind it shows. */
    static void flame(Frame f, Vec3 p, Vec3 a, Vec3 b, float[] c, float lit, float alpha) {
        f.flames.add(new float[]{(float) (p.x - a.x - b.x), (float) (p.y - a.y - b.y), (float) (p.z - a.z - b.z), (float) (p.x + a.x - b.x), (float) (p.y + a.y - b.y), (float) (p.z + a.z - b.z),
                (float) (p.x + a.x + b.x), (float) (p.y + a.y + b.y), (float) (p.z + a.z + b.z), (float) (p.x - a.x + b.x), (float) (p.y - a.y + b.y), (float) (p.z - a.z + b.z), c[0] * lit, c[1] * lit, c[2] * lit, alpha});
    }

    /** The farthest first. */
    public static List<float[]> sorted(List<float[]> flames, Vec3 cam) {
        int n = flames.size();
        long[] by = new long[n];
        for (int i = 0; i < n; i++) {
            float[] q = flames.get(i);
            double x = (q[0] + q[6]) / 2 - cam.x, y = (q[1] + q[7]) / 2 - cam.y, z = (q[2] + q[8]) / 2 - cam.z;
            by[i] = (long) Float.floatToIntBits((float) (x * x + y * y + z * z)) << 32 | i;
        }
        java.util.Arrays.sort(by);
        List<float[]> out = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) out.add(flames.get((int) by[i]));
        return out;
    }

    /** From {@code a} to {@code b}, turned to be seen: of light, or of something. */
    static void streak(Frame f, Vec3 a, Vec3 b, Vec3 eye, double wide, float[] c, float near, float far, boolean light) {
        Vec3 side = b.subtract(a).cross(eye.subtract(a));
        double n = side.length();
        if (n < 1.0E-5) return;
        side = side.scale(wide / 2 / n);
        float[] o = new float[light ? 18 : 15];
        Vec3[] q = {a.add(side), a.subtract(side), b.subtract(side), b.add(side)};
        for (int i = 0; i < 4; i++) { o[i * 3] = (float) q[i].x; o[i * 3 + 1] = (float) q[i].y; o[i * 3 + 2] = (float) q[i].z; }
        o[12] = c[0]; o[13] = c[1]; o[14] = c[2];
        if (light) { o[15] = near; o[16] = far; o[17] = 1; }
        (light ? f.quads : f.paper).add(o);
    }

    static void glow(Frame f, Vec3 p, double r, float[] c, float a) { if (a > 0.004F) f.glows.add(new float[]{(float) p.x, (float) p.y, (float) p.z, (float) r, c[0], c[1], c[2], a}); }

    static void ring(Frame f, double y, double r, double wide, float[] c, float a) {
        if (a <= 0.004F || r <= 0) return;
        double in = Math.max(0, r - wide);
        for (int i = 0; i < 40; i++) {
            double p = i * Math.PI / 20, q = (i + 1) * Math.PI / 20;
            f.quads.add(new float[]{(float) (Math.cos(p) * r), (float) y, (float) (Math.sin(p) * r), (float) (Math.cos(q) * r), (float) y, (float) (Math.sin(q) * r), (float) (Math.cos(q) * in), (float) y, (float) (Math.sin(q) * in),
                    (float) (Math.cos(p) * in), (float) y, (float) (Math.sin(p) * in), c[0], c[1], c[2], a, 0, 1});
        }
    }

    /** Thrown from {@code from} at {@code v} a tick, through air this thick, {@code d} ticks ago; it falls {@code drift} a tick in the end. */
    static Vec3 thrown(Vec3 from, Vec3 v, float d, double thick, double drift) {
        double k = (1 - Math.exp(-thick * d)) / thick;
        return new Vec3(from.x + v.x * k, from.y + (v.y + drift) * k - drift * d, from.z + v.z * k);
    }

    /** A place in the front rows, this way round the house. */
    static Vec3 seat(double yaw, double up) {
        double a = Math.toRadians(yaw + 90);
        return new Vec3(Math.cos(a) * (Coliseum.A + 2 + up * 1.4), 6 + up, Math.sin(a) * (Coliseum.B + 2 + up * 1.4));
    }

    // ------------------------------------------------------------------ the stands

    /** A camera going off in every row, and never the same one. */
    private static void flashes(Frame f, float t, Vec3 eye) { flashes(f, t, eye, t < AuraScene.at("drop") ? 0.45F : 1); }

    static void flashes(Frame f, float t, Vec3 eye, float much) {
        for (int i = 0; i < 64; i++) {
            float span = 26 + 30 * rnd(i, 1), at = t + rnd(i, 2) * span;
            int n = (int) Math.floor(at / span);
            float d = at - n * span;
            if (d > 3.4F || rnd(i + n * 97, 3) > much) continue;
            Vec3 p = seat(rnd(i + n * 97, 4) * 360, 1 + 15 * rnd(i + n * 97, 5)).add(0, 0.8, 0), up = new Vec3(0, 0.85, 0), over = p.subtract(eye).cross(up).normalize().scale(0.85);
            float a = 1 - d / 3.4F;
            for (Vec3 w : new Vec3[]{up, over}) { streak(f, p, p.add(w), eye, 0.26, WHITE, a, 0, true); streak(f, p, p.subtract(w), eye, 0.26, WHITE, a, 0, true); }
        }
    }

    /** Paper: guns of it all round on the first trumpet and on WILD, by the handful from whoever he is waving at, and coming down over the sand ever after. */
    private static void paper(Frame f, float t) {
        int drop = AuraScene.at("drop"), boom = AuraScene.at("boom"), circle = AuraScene.at("circle"), gather = AuraScene.at("gather");
        for (int g = 0; g < 26; g++) for (int i = 0; i < 20; i++) gun(f, t - drop - g % 4, g * 1000 + i, g * 360 / 26.0 + 5 * rnd(g, 7));
        for (int g = 0; g < 30; g++) for (int i = 0; i < 26; i++) gun(f, t - boom - g % 3, 100000 + g * 1000 + i, g * 12.0 + 5 * rnd(g, 8));
        // and out of the sand itself, straight up, all round him
        for (int g = 0; g < 12; g++) for (int i = 0; i < 30; i++) {
            float d = t - (i < 15 ? drop : boom) - g % 2 * 2;
            if (d < 0) continue;
            int q = 400000 + g * 1000 + i;
            double w = (g + 0.5) * Math.PI / 6, a = rnd(q, 17) * Math.PI * 2, s = 0.3 * rnd(q, 18);
            flutter(f, d, q, thrown(new Vec3(Math.cos(w) * 15, 0.3, Math.sin(w) * 11), new Vec3(Math.cos(a) * s, 0.8 + 1.3 * rnd(q, 19), Math.sin(a) * s), d, 0.085, 0.06 + 0.035 * rnd(q, 23)));
        }
        for (int i = 0; i < 380; i++) {
            float born = circle + (gather - circle) * i / 380F;
            if (t >= born) piece(f, t - born, 200000 + i, seat(AuraScene.yaw(born) + (rnd(i, 9) - 0.5) * 76, 6 * rnd(i, 10)), 0.42 + 0.5 * rnd(i, 11), 0.5 + 0.45 * rnd(i, 12));
        }
        for (int i = 0; i < 300; i++) {
            float span = 190 + 60 * rnd(i, 13), at = t - drop - 18 - span * rnd(i, 14);
            if (at < 0) continue;
            float d = at % span;
            double w = rnd(i, 15) * Math.PI * 2, r = 17 * Math.sqrt(rnd(i, 16));
            flutter(f, d, 300000 + i, new Vec3(Math.cos(w) * r * 1.3, 17 - 0.085 * d, Math.sin(w) * r));
        }
    }

    static void gun(Frame f, float d, int i, double yaw) {
        if (d >= 0) piece(f, d, i, seat(yaw, 1), 0.5 + 1.25 * rnd(i, 20), 0.85 + 1.05 * rnd(i, 21));
    }

    private static void piece(Frame f, float d, int i, Vec3 from, double out, double up) {
        Vec3 in = from.multiply(-1, 0, -1).normalize();
        double side = (rnd(i, 22) - 0.5) * 0.75;
        flutter(f, d, i, thrown(from, new Vec3(in.x * out - in.z * side, up, in.z * out + in.x * side), d, 0.075, 0.06 + 0.035 * rnd(i, 23)));
    }

    /** One of them: over and over as it comes, and flat on the sand when it has. */
    static void flutter(Frame f, float d, int i, Vec3 p) {
        if (p.distanceToSqr(lens) < 3.2) return;                                // (never in our eyes)
        if (rnd(i, 99) > f.left) return;                                    // (the fight is on: the sand is his to fight on)
        float[] c = FLAG[(int) (rnd(i, 24) * 4)];
        double wide = 0.10 + 0.05 * rnd(i, 25), high = 0.065 + 0.03 * rnd(i, 26), spin = rnd(i, 27) * 6.28;
        double floor = Math.abs(p.x) < Coliseum.A && Math.abs(p.z) < Coliseum.B ? 0.03 + 0.02 * rnd(i, 28) : -9;
        if (p.y < floor || p.y < 1 && floor < 0) {
            if (floor < 0) return;
            sheet(f, p.x + 0.4 * Math.sin(i), floor, p.z, new Vec3(Math.cos(spin) * wide, 0, Math.sin(spin) * wide), new Vec3(-Math.sin(spin) * high, 0, Math.cos(spin) * high), c, 0.86F);
            return;
        }
        double a = spin + d * (0.16 + 0.22 * rnd(i, 29)), b = spin * 3 + d * 0.05;
        Vec3 along = new Vec3(Math.cos(b), 0.25 * Math.sin(a * 0.7), Math.sin(b)).scale(wide), over = new Vec3(-Math.sin(b) * Math.cos(a), Math.sin(a), Math.cos(b) * Math.cos(a)).scale(high);
        sheet(f, p.x + 0.35 * Math.sin(d * 0.11 + i), p.y, p.z + 0.35 * Math.cos(d * 0.09 + i * 2), along, over, c, 0.74F + 0.30F * (float) Math.abs(Math.cos(a)));
    }

    /** Ribbons, over the first rows and down on the sand. */
    private static void ribbons(Frame f, float t, Vec3 eye) {
        for (int i = 0; i < 64; i++) {
            float d = t - (i < 28 ? AuraScene.at("drop") : AuraScene.at("boom")) - 6 * rnd(i, 30);
            if (d < 0 || d > 120) continue;
            Vec3 from = seat(rnd(i, 31) * 360, 1 + 5 * rnd(i, 32)), in = from.multiply(-1, 0, -1).normalize();
            double out = 0.7 + 0.9 * rnd(i, 33), up = 0.9 + 0.7 * rnd(i, 34), side = rnd(i, 35) - 0.5;
            Vec3 v = new Vec3(in.x * out - in.z * side, up, in.z * out + in.x * side), was = null;
            for (int j = 0; j < 11; j++) {
                float q = d - j * 1.15F;
                if (q < 0) break;
                Vec3 p = thrown(from, v, q, 0.07, 0.12);
                double curl = 0.30 * Math.min(1, q / 12);
                p = p.add(curl * Math.sin(q * 0.55 + i), curl * Math.cos(q * 0.55 + i), curl * Math.sin(q * 0.4 + i * 2));
                if (p.y < 0.05) p = new Vec3(p.x, 0.05, p.z);
                if (was != null) streak(f, was, p, eye, 0.15, FLAG[i % 4], 1, 1, false);
                was = p;
            }
        }
    }

    /** Flowers, from the ones he waves at to his feet. */
    private static void flowers(Frame f, float t) {
        int circle = AuraScene.at("circle"), gather = AuraScene.at("gather");
        for (int i = 0; i < 54; i++) {
            float born = circle - 8 + (gather - circle) * i / 54F, d = t - born, span = 26 + 6 * rnd(i, 40);
            if (d < 0 || rnd(i, 98) > f.left) continue;
            float k = Math.min(1, d / span);
            Vec3 from = seat(AuraScene.yaw(Math.max(circle, born)) + (rnd(i, 41) - 0.5) * 60, 1), to = from.multiply(1, 0, 1).normalize().scale(1.9 + 3.6 * rnd(i, 42));
            double x = Mth.lerp(k, from.x, to.x), y = Mth.lerp(k, from.y, 0.08) + 16 * k * (1 - k), z = Mth.lerp(k, from.z, to.z), a = i + (k < 1 ? d * 0.4 : span * 0.4);
            float[] c = i % 3 == 0 ? FLAG[2] : i % 3 == 1 ? PINK : FLAG[1];
            Vec3 u = new Vec3(Math.cos(a), k < 1 ? 0.5 * Math.sin(a) : 0, Math.sin(a)), w = new Vec3(-Math.sin(a), k < 1 ? 0.6 : 0.12, Math.cos(a));
            sheet(f, x + u.x * 0.24, y - 0.02, z + u.z * 0.24, u.scale(0.24), w.scale(0.025), FLAG[0], 0.62F);
            sheet(f, x, y + 0.02, z, u.scale(0.15), w.scale(0.07), c, 0.95F);
            sheet(f, x, y + 0.03, z, u.scale(0.07), w.scale(0.15), c, 0.82F);
            sheet(f, x, y + 0.045, z, u.scale(0.045), w.scale(0.045), FLAG[3], 1);
        }
    }

    // ------------------------------------------------------------------ over them, and round him

    static void rocket(Frame f, AuraScene.Shell s, float d, Vec3 eye) {
        if (d < -AuraScene.CLIMB || d > 44) return;
        float[] c = FLAG[s.colour()];
        Vec3 at = s.place();
        if (d < 0) {
            double k = 1 + d / AuraScene.CLIMB, q = Math.max(0, k - 0.16);
            Vec3 foot = new Vec3(at.x, 14, at.z), a = foot.lerp(at, 1 - (1 - k) * (1 - k)), b = foot.lerp(at, 1 - (1 - q) * (1 - q));
            streak(f, a, b, eye, 0.30, PALE, 1, 0, true);
            streak(f, a, a.lerp(b, 0.4), eye, 0.16, FLAG[3], 1, 1, false);
            return;
        }
        if (d < 5) glow(f, at, s.size() * (0.5 + 0.12 * d), PALE, 0.85F * (1 - d / 5));
        int n = s.size() > 10 ? 84 : 56;
        float life = 30 + 6 * rnd(s.at(), 50);
        for (int i = 0; i < n; i++) {
            double y = 1 - 2 * (i + 0.5) / n, r = Math.sqrt(1 - y * y), w = i * 2.39996 + s.at();
            float age = d / (life * (0.75F + 0.25F * rnd(i, 51)));
            if (age >= 1) continue;
            Vec3 dir = new Vec3(Math.cos(w) * r, y, Math.sin(w) * r).scale(s.size() * (0.86 + 0.14 * rnd(i, 52)));
            Vec3 a = spark(at, dir, d), b = spark(at, dir, Math.max(0, d - 2.2F - 1.6F * age));
            float white = Math.max(0, 1 - d / 6), thin = 1 - age * age;
            float[] q = i % 4 == 3 ? FLAG[s.colour() > 3 ? 9 - s.colour() : s.colour() == 3 ? 1 : 3] : c, h = {Mth.lerp(white, q[0], 1), Mth.lerp(white, q[1], 1), Mth.lerp(white, q[2], 1)};
            streak(f, a, b, eye, 0.30 * thin, h, 1, 1, false);
            streak(f, a, b, eye, 0.85 * thin, q, 0.55F * (1 - age), 0, true);
        }
    }

    private static Vec3 spark(Vec3 at, Vec3 dir, float d) {
        double k = 1 - Math.exp(-0.17 * d);
        return new Vec3(at.x + dir.x * k, at.y + dir.y * k - 0.0042 * d * d, at.z + dir.z * k);
    }

    /** Fountains of it round the edge of the sand. */
    private static void fire(Frame f, float t, Vec3 eye) {
        for (String b : new String[]{"drop", "boom"}) {
            float on = t - AuraScene.at(b);
            boolean all = b.equals("boom");
            if (on < 0 || on > (all ? 66 : 52)) continue;
            for (int g = 0; g < (all ? 12 : 8); g++) {
                double w = (g + 0.5) * Math.PI * 2 / (all ? 12 : 8), x = Math.cos(w) * (Coliseum.A - 6), z = Math.sin(w) * (Coliseum.B - 5);
                for (int i = 0; i < 34; i++) {
                    float d = (on + i * 0.55F) % 18.7F, born = on - d;
                    if (born < 0 || born > (all ? 46 : 32)) continue;
                    int q = g * 100 + i + 1000 * (int) ((on + i * 0.55F) / 18.7F);
                    Vec3 v = new Vec3((rnd(q, 60) - 0.5) * 0.24, 0.72 + 0.3 * rnd(q, 61), (rnd(q, 62) - 0.5) * 0.24), a = up(x, z, v, d), e = up(x, z, v, Math.max(0, d - 2));
                    streak(f, a, e, eye, 0.22, d < 7 ? PALE : GOLD, 1 - d / 19, 0.4F * (1 - d / 19), true);
                    if (i % 2 == 0) streak(f, a, e, eye, 0.10, FLAG[3], 1, 1, false);
                }
            }
        }
    }

    private static Vec3 up(double x, double z, Vec3 v, float d) { return new Vec3(x + v.x * d, 0.1 + v.y * d - 0.022 * d * d, z + v.z * d); }

    /** How much of it is coming off him. */
    public static float power(float t) {
        int drop = AuraScene.at("drop"), ear = AuraScene.at("ear"), circle = AuraScene.at("circle"), gather = AuraScene.at("gather"), boom = AuraScene.at("boom"), solo = AuraScene.at("solo"), land = AuraScene.at("land");
        if (t < drop) return 0;
        float v = Mth.lerp(AuraScene.ramp(t, drop + 14, ear), 1.25F, 0.6F) * AuraScene.ramp(t, drop - 1, drop + 2);
        v += 0.35F * AuraScene.ramp(t, circle, circle + 20);
        v = Mth.lerp(AuraScene.ramp(t, gather, gather + 14), v, 0.45F);
        v = Mth.lerp(AuraScene.ramp(t, gather + 20, boom - 2), v, 1.1F);
        v = Mth.lerp(AuraScene.ramp(t, boom - 1, boom + 2), v, 1.7F);
        v = Mth.lerp(AuraScene.ramp(t, solo - 6, solo + 16), v, 0.25F);
        v = Mth.lerp(AuraScene.ramp(t, land - 2, land + 1), v, 1.1F);
        return Mth.lerp(AuraScene.ramp(t, AuraScene.at("toss"), AuraScene.at("catch")), v, 0.35F);
    }

    private static void him(Frame f, float t, Vec3 eye) {
        float k = power(t);
        int boom = AuraScene.at("boom");
        Vec3 heart = new Vec3(0, 1.9, 0), to = heart.subtract(eye).multiply(1, 0, 1).normalize(), right = to.cross(new Vec3(0, 1, 0)), up = new Vec3(0, 1, 0);
        // the light behind him, going slowly round
        Vec3 c = heart.add(to.scale(1.5));
        double far = 3.6 + 3.4 * k;
        for (int i = 0; i < 18; i++) {
            double w = i * Math.PI / 9 + t * 0.012, half = (i % 2 == 0 ? 0.105 : 0.055), long_ = far * (i % 2 == 0 ? 1 : 0.74) * (0.94 + 0.06 * Math.sin(t * 0.3 + i * 2));
            Vec3 a = out(c, right, up, w - half, 0.75), b = out(c, right, up, w + half, 0.75), e = out(c, right, up, w + half, long_), g = out(c, right, up, w - half, long_);
            float[] h = i % 2 == 0 ? GOLD : PALE;
            f.quads.add(new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) e.x, (float) e.y, (float) e.z, (float) g.x, (float) g.y, (float) g.z, h[0], h[1], h[2], Math.min(0.6F, 0.4F * k), 0, 1});
        }
        glow(f, c, 2.3 + 0.7 * k, GOLD, Math.min(0.6F, 0.3F * k));
        // licks of it, up off the sand all round him
        for (int i = 0; i < 62; i++) {
            float span = 11 + 9 * rnd(i, 70), at = t + rnd(i, 71) * span;
            int n = (int) (at / span);
            float d = (at - n * span) / span;
            double w = rnd(i + n * 61, 72) * Math.PI * 2, r = 0.95 + 0.45 * rnd(i + n * 61, 73), foot = 0.05 + 1.5 * d, high = (0.7 + 1.5 * rnd(i + n * 61, 74)) * Math.min(1.5, 0.5 + 0.7 * k);
            // (round behind him and at his sides: never up the front of his face)
            if (-(Math.cos(w) * to.x + Math.sin(w) * to.z) > 0.12) continue;
            Vec3 a = new Vec3(Math.cos(w) * r, foot, Math.sin(w) * r), b = new Vec3(Math.cos(w + 0.12) * (r + 0.12), foot + high, Math.sin(w + 0.12) * (r + 0.12));
            streak(f, a, b, eye, 0.24 * (1 - 0.6 * d), rnd(i, 75) > 0.4F ? GOLD : FIRE, Math.min(0.9F, 0.75F * k) * Mth.sin(d * Mth.PI), 0, true);
        }
        for (int i = 0; i < 26; i++) {
            float span = 34 + 30 * rnd(i, 76), at = t + rnd(i, 77) * span, d = at % span / span;
            double w = rnd(i, 78) * Math.PI * 2 + d * 1.4, r = 1.2 + 0.9 * rnd(i, 79);
            if (-(Math.cos(w) * to.x + Math.sin(w) * to.z) > 0.3) continue;
            glow(f, new Vec3(Math.cos(w) * r, 0.2 + 4.4 * d, Math.sin(w) * r), 0.06 + 0.05 * rnd(i, 80), PALE, Math.min(1, k) * Mth.sin(d * Mth.PI));
        }
        // over the sand, on every big one
        for (Object[] o : new Object[][]{{"drop", 1F}, {"ole", 0.75F}, {"boom", 1.3F}, {"land", 0.6F}, {"ting", 0.35F}}) {
            float much = (Float) o[1];
            for (int j = 0; j < 2; j++) {
                float d = (t - AuraScene.at((String) o[0]) - j * 5) / 24;
                if (d > 0 && d < 1) ring(f, 0.06 + 0.02 * j, 24 * much * (1 - (1 - d) * (1 - d)), 2.8 * much, j == 0 ? PALE : GOLD, 0.62F * Math.min(1, much) * (1 - d));
            }
        }
        // WILD: straight up out of him
        float d = t - boom;
        if (d >= 0 && d < 30) {
            double wide = 1.5 + 2.4 * Math.min(1, d / 4);
            float a = 0.55F * (1 - d / 30);
            streak(f, new Vec3(0, 0, 0).add(to.scale(1.2)), new Vec3(0, 34, 0).add(to.scale(1.2)), eye, wide, GOLD, a, 0, true);
            streak(f, new Vec3(0, 0, 0).add(to.scale(1.2)), new Vec3(0, 34, 0).add(to.scale(1.2)), eye, wide * 0.45, PALE, a, 0, true);
            if (d < 5) glow(f, heart, 4 + d, PALE, 0.5F * (1 - d / 5));
        }
    }

    private static Vec3 out(Vec3 c, Vec3 right, Vec3 up, double w, double r) { return c.add(right.scale(Math.cos(w) * r)).add(up.scale(Math.sin(w) * r)); }

    /** Up off one girl in the front row. */
    private static void hearts(Frame f, float t, Vec3 eye) {
        int solo = AuraScene.at("solo"), got = AuraScene.at("catch");
        Vec3 her = new Vec3(-4.9, 7.45, 23);
        for (int i = 0; i < 30; i++) {
            boolean burst = i >= 20;
            float d = t - (burst ? got + (i - 20) * 0.7F : solo - 14 + i * 8);
            float life = burst ? 26 : 34;
            if (d < 0 || d > life) continue;
            double w = rnd(i, 90) * Math.PI * 2, r = burst ? 0.4 + 0.045 * d : 0.62;
            Vec3 p = her.add(Math.cos(w) * r + 0.12 * Math.sin(d * 0.25 + i), 0.9 + (burst ? 0.05 : 0.036) * d, -0.45 + 0.2 * Math.sin(w));
            Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
            double px = 0.04 * (burst ? 1.25 : 1) * Math.min(1, d / 4) * Math.min(1, (life - d) / 5);
            // seven by six, as the game's own is
            for (int[] b : new int[][]{{-3, 1, 6, 1}, {-3, 2, 2, 1}, {1, 2, 2, 1}, {-2, 0, 4, 1}, {-1, -1, 2, 1}}) {
                Vec3 m = p.add(right.scale(px * (b[0] + b[2] / 2.0))).add(up.scale(px * (b[1] + 0.5)));
                sheet(f, m.x, m.y, m.z, right.scale(px * b[2] / 2), up.scale(px / 2), PINK, 1);
            }
        }
    }

    // ------------------------------------------------------------------ in the game

    private static final ResourceLocation BLANK = new ResourceLocation("textures/misc/white.png");
    /** Where the scene ended, and when: what is in the air then still has to come down. */
    private static Vec3 bowl = Vec3.ZERO;
    private static long over = Long.MIN_VALUE;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        PaponBossEntity b = mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), e -> e.inColiseum() && AuraScene.on(e.getBossState())).stream().findFirst().orElse(null);
        float t;
        if (b != null) {
            t = AuraScene.clock(b.getBossState(), b.ticksInState() + event.getPartialTick());
            bowl = Cinematic.arenaMiddle(b);
            over = mc.level.getGameTime();
        } else {
            long d = mc.level.getGameTime() - over;
            if (over == Long.MIN_VALUE || d < 0 || d > AFTER) return;
            t = AuraScene.at("fight") + d + event.getPartialTick();
        }
        Vec3 cam = event.getCamera().getPosition().subtract(bowl);
        Frame f = at(t, cam);
        draw(event.getPoseStack(), f, cam, b != null);
    }

    /** A scene's paper and light, over whatever is drawn already: {@code cam} the camera on the frame's own ground ({@code pose} turned as that is turned). */
    static void draw(PoseStack pose, Frame f, Vec3 cam, boolean lit) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Matrix4f m = pose.last().pose();
        VertexConsumer paper = buffers.getBuffer(RenderType.entityCutoutNoCull(BLANK));
        for (float[] q : f.paper) {
            for (int i = 0; i < 4; i++) paper.vertex(m, (float) (q[i * 3] - cam.x), (float) (q[i * 3 + 1] - cam.y), (float) (q[i * 3 + 2] - cam.z)).color(Math.min(1, q[12]), Math.min(1, q[13]), Math.min(1, q[14]), 1F)
                    .uv(i == 0 || i == 3 ? 0 : 1, i < 2 ? 0 : 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(BLANK));
        if (!f.flames.isEmpty()) {
            RenderType fire = PaponRenderTypes.picture(BLANK);
            VertexConsumer vc = buffers.getBuffer(fire);
            for (float[] q : sorted(f.flames, cam)) {
                for (int i = 0; i < 4; i++) vc.vertex(m, (float) (q[i * 3] - cam.x), (float) (q[i * 3 + 1] - cam.y), (float) (q[i * 3 + 2] - cam.z))
                        .color(Math.min(1, q[12]), Math.min(1, q[13]), Math.min(1, q[14]), q[15]).uv(i == 0 || i == 3 ? 0 : 1, i < 2 ? 0 : 1).endVertex();
            }
            buffers.endBatch(fire);
        }
        if (!lit) return;
        VertexConsumer light = buffers.getBuffer(PaponRenderTypes.glow());
        for (float[] q : f.quads) { FinaleFx.quad(m, light, q, cam); FinaleFx.back(m, light, q, cam); }
        for (float[] g : f.glows) FinaleFx.glow(m, light, g, cam);
        buffers.endBatch(PaponRenderTypes.glow());
    }

    private static final int AFTER = 160;
}
