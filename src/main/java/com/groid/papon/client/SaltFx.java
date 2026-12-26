package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.SaltScene;
import com.groid.papon.client.AuraFx.Frame;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.function.DoubleBinaryOperator;

import static com.groid.papon.client.AuraFx.glow;
import static com.groid.papon.client.AuraFx.rnd;
import static com.groid.papon.client.AuraFx.sheet;
import static com.groid.papon.client.AuraFx.streak;
import static com.groid.papon.client.AuraFx.thrown;

/**
 * What comes out of him, and down on him (the knockdown: boss/SaltScene has when): blood on the dirt, the dirt, salt by the bucket, the light it puts in him, and the
 * sky when he screams. No particles: the game and the drawn clip show the same. Places are his own (blocks from where he stands, +z the way he faces).
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class SaltFx {
    private SaltFx() {}

    private static final float[] BLOOD = {0.50F, 0.03F, 0.05F}, WET = {0.68F, 0.07F, 0.08F}, SALT = {0.97F, 0.97F, 0.94F}, SHADE = {0.80F, 0.83F, 0.88F}, GLASS = {0.72F, 0.88F, 0.90F}, DIRT = {0.42F, 0.30F, 0.19F}, GRASS = {0.36F, 0.50F, 0.22F},
            GOLD = {1F, 0.72F, 0.22F}, PALE = {1F, 0.92F, 0.68F}, FIRE = {1F, 0.45F, 0.12F}, WHITE = {1, 1, 1};

    /** {@code ground}: how high the ground is at a place about him. */
    public static Frame at(float t, Vec3 eye, DoubleBinaryOperator ground) {
        Frame f = new Frame(new ArrayList<>(1024), new ArrayList<>(512), new ArrayList<>(64), 1);
        if (SaltScene.at("knee") > 50000) return f;
        blood(f, t, ground);
        dirt(f, t - SaltScene.at("knee"), 0, 34, 0.55, ground);
        salt(f, t, eye, ground);
        light(f, t, eye);
        scream(f, t, eye, ground);
        return f;
    }

    // ------------------------------------------------------------------ the blood

    /** Out of his mouth, and what it does to the dirt. */
    private static void blood(Frame f, float t, DoubleBinaryOperator ground) {
        for (int n = 0; n < SaltScene.DROPS.length; n++) {
            float d = t - SaltScene.DROPS[n];
            if (d < 0) continue;
            for (int i = 0; i < 3; i++) {
                double x = (rnd(n * 9 + i, 1) - 0.5) * 0.75, z = 1.55 + 0.75 * rnd(n * 9 + i, 2);
                float q = d - i * 1.6F, fall = 6.5F;
                double floor = ground.applyAsDouble(x, z);
                if (q >= 0 && q < fall) {
                    double k = q / fall, y = Mth.lerp(k * k, 0.95, floor);
                    chip(f, new Vec3(Mth.lerp(k, 0.1, x), y, Mth.lerp(k, 1.05, z)), 0.035 + 0.012 * i, n * 40 + i, WET);
                } else if (q >= fall) splat(f, x, floor, z, n * 9 + i, Math.min(1, (q - fall) / 2.5F));
            }
        }
        // his hand is at it too
        float hand = t - SaltScene.at("hand") - 14;
        for (int i = 0; i < 3 && t < SaltScene.at("kneel_end") + 30; i++) {
            float q = hand - i * 8, fall = 6;
            if (q < 0) continue;
            double x = 0.24 + 0.1 * i, z = 1.75 - 0.08 * i, floor = ground.applyAsDouble(x, z), k = q / fall;
            if (k < 1) chip(f, new Vec3(x, Mth.lerp(k * k, 0.8, floor), z), 0.03, 300 + i, WET);
            else splat(f, x, floor, z, 60 + i, Math.min(1, (q - fall) / 2.5F));
        }
    }

    /** A sixteenth of a block to a square, as everything here is: a middle, and what flew off it. */
    private static void splat(Frame f, double x, double y, double z, int seed, float k) {
        double px = 1 / 16.0;
        for (int i = 0; i < 26; i++) {
            double a = rnd(seed * 31 + i, 5) * Math.PI * 2, r = (i < 14 ? 0.12 * Math.sqrt(rnd(seed * 31 + i, 6)) : 0.14 + 0.2 * rnd(seed * 31 + i, 6)) * k;
            double qx = Math.round((x + Math.cos(a) * r) / px) * px, qz = Math.round((z + Math.sin(a) * r) / px) * px;
            float lit = i % 5 == 0 ? 1.35F : 0.85F + 0.2F * rnd(i, seed);
            sheet(f, qx, y + 0.012 + 0.0006 * (i % 7), qz, new Vec3(px / 2, 0, 0), new Vec3(0, 0, px / 2), BLOOD, lit);
        }
    }

    /** A little cube, tumbling. */
    static void chip(Frame f, Vec3 p, double r, int seed, float[] c) {
        double a = seed * 1.7 + p.y * 5, b = seed * 0.9 + p.x * 4;
        Vec3 u = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b)).scale(r), v = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(r), w = u.cross(v).normalize().scale(r);
        int i = 0;
        for (Vec3 n : new Vec3[]{u, v, w}) {
            Vec3 g = n == u ? v : u, h = n == w ? v : w;
            for (int s = -1; s <= 1; s += 2) sheet(f, p.x + n.x * s, p.y + n.y * s, p.z + n.z * s, g, h, c, 0.78F + 0.09F * i++ % 0.4F + (n.y * s > 0 ? 0.2F : 0));
        }
    }

    /** What he comes down on, thrown up. */
    private static void dirt(Frame f, float d, int seed, int many, double hard, DoubleBinaryOperator ground) {
        if (d < 0 || d > 26) return;
        for (int i = 0; i < many; i++) {
            double a = rnd(seed + i, 10) * Math.PI * 2, out = hard * (0.18 + 0.32 * rnd(seed + i, 11)), up = hard * (0.32 + 0.5 * rnd(seed + i, 12));
            Vec3 p = thrown(new Vec3(-0.3 + Math.cos(a) * 0.45, 0.05, 0.5 + Math.sin(a) * 0.45), new Vec3(Math.cos(a) * out, up, Math.sin(a) * out), d, 0.06, 0.25);
            double floor = ground.applyAsDouble(p.x, p.z);
            if (p.y < floor + 0.02) { if (d > 20) continue; p = new Vec3(p.x, floor + 0.03, p.z); }
            chip(f, p, 0.03 + 0.045 * rnd(seed + i, 13), seed + i, i % 3 == 0 ? GRASS : DIRT);
        }
    }

    // ------------------------------------------------------------------ the salt

    private static void salt(Frame f, float t, Vec3 eye, DoubleBinaryOperator ground) {
        int snap = SaltScene.at("snap"), stop = SaltScene.at("stop"), pour = SaltScene.at("pour"), burst = SaltScene.at("burst"), bake = SaltScene.at("bake");
        // on its way down: the air it goes through
        if (t > snap && t < stop + 3) for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.2, k = Mth.clamp((t - snap) / (double) (stop - snap), 0, 1), y = 27 * (1 - k * k) + 4.6;
            streak(f, new Vec3(Math.cos(a) * 0.8, y, Math.sin(a) * 0.8), new Vec3(Math.cos(a) * 0.8, y + 5 + 3 * rnd(i, 20), Math.sin(a) * 0.8), eye, 0.09, WHITE, 0.55F * (1 - Mth.clamp((t - stop) / 3, 0, 1)), 0, true);
        }
        // by the bucket: out of the bottom of it, on him, off him, and on the ground round him
        for (int i = 0; i < 300 && t > pour; i++) {
            float span = 13 + 5 * rnd(i, 21), at = t - pour - span * rnd(i, 22);
            if (at < 0) continue;
            int n = (int) (at / span);
            float d = at - n * span;
            if (t - d > burst) continue;
            int q = i + 400 * n;
            double swing = 0.5 * Math.sin((t - d) * 2.4), a = rnd(q, 23) * Math.PI * 2, r = 0.55 * Math.sqrt(rnd(q, 24));
            Vec3 p = new Vec3(swing + Math.cos(a) * r * (1 + d * 0.06), 3.7 - 0.02 * d * d - 0.09 * d, 0.15 + Math.sin(a) * r * (1 + d * 0.06));
            // (off the top of his head, out over his shoulders)
            if (p.y < 2.45 && Math.hypot(p.x, p.z) < 1.0) { double k = 2.45 - p.y; p = new Vec3(p.x + Math.cos(a) * k * 0.75, 2.45 + 0.12 - k * k * 0.9, p.z + Math.sin(a) * k * 0.75); }
            if (p.y < ground.applyAsDouble(p.x, p.z)) continue;
            chip(f, p, 0.016 + 0.018 * rnd(q, 25), q, i % 4 == 0 ? SHADE : SALT);
        }
        int lie = (int) (260 * SaltScene.ramp(t, pour + 8, burst + 6));
        float left = 1 - 0.85F * SaltScene.ramp(t, bake - 4, bake + 1);
        for (int i = 0; i < lie; i++) {
            if (rnd(i, 26) > left) continue;
            double a = rnd(i, 27) * Math.PI * 2, r = 0.7 + 1.5 * rnd(i, 28) * rnd(i, 29), x = Math.cos(a) * r, z = Math.sin(a) * r;
            double w = 0.03 + 0.035 * rnd(i, 30);
            sheet(f, x, ground.applyAsDouble(x, z) + 0.02 + 0.03 * rnd(i, 31), z, new Vec3(Math.cos(a) * w, 0, Math.sin(a) * w), new Vec3(-Math.sin(a) * w, 0, Math.cos(a) * w), i % 4 == 0 ? SHADE : SALT, 0.97F);
        }
        // the end of the shaker; and he takes the lot
        float d = t - burst;
        if (d >= 0 && t < bake + 1) for (int i = 0; i < 190; i++) {
            double y = 1 - 2 * (i + 0.5) / 190, r = Math.sqrt(1 - y * y), w = i * 2.39996;
            double far = 0.5 + 2.7 * (1 - Math.pow(1 - Math.min(1, d / 5.0), 2)) * (0.6 + 0.4 * rnd(i, 32)), in = Mth.clamp((d - 4) / (bake - burst - 4.0), 0, 1);
            in = in * in;
            w += 2.6 * in;
            Vec3 p = new Vec3(Math.cos(w) * r * far, 4.6 + y * far * 0.8, Math.sin(w) * r * far).lerp(new Vec3(0, 1.4, 0), in);
            chip(f, p, (i % 6 == 0 ? 0.075 : 0.028) * (1 - 0.5 * in), i, i % 6 == 0 ? GLASS : i % 6 == 1 ? new float[]{0.62F, 0.64F, 0.68F} : SALT);
            if (in > 0.1 && i % 3 == 0) streak(f, p, p.add(p.subtract(0, 1.4, 0).scale(0.3)), eye, 0.05, PALE, 0.7F, 0, true);
        }
    }

    // ------------------------------------------------------------------ the light in him

    private static void light(Frame f, float t, Vec3 eye) {
        float k = SaltScene.heat(t);
        Vec3 heart = new Vec3(0, 1.5, 0), to = heart.subtract(eye).multiply(1, 0, 1).normalize(), right = to.cross(new Vec3(0, 1, 0)), up = new Vec3(0, 1, 0), c = heart.add(to.scale(1.4));
        int bake = SaltScene.at("bake");
        float d = t - bake;
        if (k > 0) {
            for (int i = 0; i < 16; i++) {
                double w = i * Math.PI / 8 + t * 0.016, half = i % 2 == 0 ? 0.11 : 0.06, far = (2.2 + 3.0 * k) * (i % 2 == 0 ? 1 : 0.72);
                float[] h = i % 2 == 0 ? GOLD : PALE;
                Vec3 a = ray(c, right, up, w - half, 0.7), b = ray(c, right, up, w + half, 0.7), e = ray(c, right, up, w + half, far), g = ray(c, right, up, w - half, far);
                f.quads().add(new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) e.x, (float) e.y, (float) e.z, (float) g.x, (float) g.y, (float) g.z, h[0], h[1], h[2], Math.min(0.42F, 0.24F * k), 0, 1});
            }
            glow(f, c, 1.9 + 0.8 * k, GOLD, Math.min(0.6F, 0.34F * k));
            licks(f, t, eye, to, k, 48, GOLD, FIRE);
        }
        if (d < 0 || d > 34) return;
        // struck: up out of him, and out over the ground
        float a = 0.7F * (1 - d / 22);
        if (a > 0) {
            streak(f, to.scale(1.1), new Vec3(0, 40, 0).add(to.scale(1.1)), eye, 1.2 + 2.0 * Math.min(1, d / 3), GOLD, a, 0, true);
            streak(f, to.scale(1.1), new Vec3(0, 40, 0).add(to.scale(1.1)), eye, 0.6 + 0.7 * Math.min(1, d / 3), WHITE, a, 0, true);
        }
        if (d < 5) glow(f, heart, 3.4 + d, PALE, 0.8F * (1 - d / 5));
        for (int j = 0; j < 2; j++) { float q = (d - j * 4) / 20; if (q > 0 && q < 1) ring(f, 0.08 + 0.02 * j, 13 * (1 - (1 - q) * (1 - q)), 2.2, j == 0 ? PALE : GOLD, 0.7F * (1 - q)); }
        // what is left of the salt, coming down lit
        for (int i = 0; i < 70; i++) {
            double w = i * 2.39996, s = 0.12 + 0.3 * rnd(i, 40);
            Vec3 p = thrown(new Vec3(0, 1.6, 0), new Vec3(Math.cos(w) * s, 0.12 + 0.34 * rnd(i, 41), Math.sin(w) * s), d, 0.09, 0.05);
            if (p.y > 0.05) glow(f, p, 0.07 + 0.05 * rnd(i, 42), i % 3 == 0 ? WHITE : PALE, 1 - d / 34);
        }
    }

    private static Vec3 ray(Vec3 c, Vec3 right, Vec3 up, double w, double r) { return c.add(right.scale(Math.cos(w) * r)).add(up.scale(Math.sin(w) * r)); }

    /** Up off the ground all round him; never up the front of his face. */
    private static void licks(Frame f, float t, Vec3 eye, Vec3 to, float k, int many, float[] one, float[] two) {
        for (int i = 0; i < many; i++) {
            float span = 10 + 8 * rnd(i, 50), at = t + rnd(i, 51) * span;
            int n = (int) (at / span);
            float d = (at - n * span) / span;
            double w = rnd(i + n * 61, 52) * Math.PI * 2, r = 0.95 + 0.4 * rnd(i + n * 61, 53), foot = 0.05 + 1.3 * d, high = (0.6 + 1.3 * rnd(i + n * 61, 54)) * Math.min(1.5, 0.5 + 0.7 * k);
            if (-(Math.cos(w) * to.x + Math.sin(w) * to.z) > 0.12) continue;
            streak(f, new Vec3(Math.cos(w) * r, foot, Math.sin(w) * r), new Vec3(Math.cos(w + 0.12) * (r + 0.12), foot + high, Math.sin(w + 0.12) * (r + 0.12)), eye, 0.22 * (1 - 0.6 * d), rnd(i, 55) > 0.4F ? one : two, Math.min(0.9F, 0.75F * k) * Mth.sin(d * Mth.PI), 0, true);
        }
    }

    private static void ring(Frame f, double y, double r, double wide, float[] c, float a) { AuraFx.ring(f, y, r, wide, c, a); }

    // ------------------------------------------------------------------ the scream

    private static void scream(Frame f, float t, Vec3 eye, DoubleBinaryOperator ground) {
        int from = SaltScene.at("season_end"), at = SaltScene.at("scream");
        if (t < from) return;
        Vec3 heart = new Vec3(0, 1.6, 0), to = heart.subtract(eye).multiply(1, 0, 1).normalize();
        float d = t - at;
        if (d < 0) {
            // the ground does not like it; everything loose is on its way to him
            float k = (t - from) / (float) (at - from);
            for (int i = 0; i < 40; i++) {
                double a = rnd(i, 60) * Math.PI * 2, r = 1.3 + 3.2 * rnd(i, 61), x = Math.cos(a) * r, z = Math.sin(a) * r;
                chip(f, new Vec3(x, ground.applyAsDouble(x, z) + 1.5 * k * k * rnd(i, 62) + 0.03, z), 0.03 + 0.04 * rnd(i, 63), i, i % 3 == 0 ? GRASS : DIRT);
                double s = 1 - (t * 0.09 + rnd(i, 64)) % 1;
                Vec3 p = new Vec3(Math.cos(a) * 4.5 * s, 1.4 + 2.2 * (rnd(i, 65) - 0.4) * s, Math.sin(a) * 4.5 * s);
                streak(f, p, p.add(p.subtract(0, 1.4, 0).scale(0.22)), eye, 0.05, i % 2 == 0 ? GOLD : FIRE, 0.8F * k, 0, true);
            }
            return;
        }
        float over = 1 - SaltScene.ramp(t, SaltScene.at("scream_end") - 4, SaltScene.at("scream_end"));
        licks(f, t, eye, to, 1.5F, 60, FIRE, GOLD);
        glow(f, heart.add(to.scale(1.6)), 4.2, FIRE, 0.45F * over);
        for (int j = 0; j < 6; j++) {
            float q = (d - j * 7) / 18;
            if (q > 0 && q < 1) { ring(f, 0.08 + 0.02 * j, 20 * (1 - (1 - q) * (1 - q)), 2.6, j % 2 == 0 ? PALE : FIRE, 0.75F * (1 - q)); shell(f, heart, 7.5 * q, eye, 0.35F * (1 - q)); }
        }
        // out of his mouth, and off him, all ways
        for (int i = 0; i < 54; i++) {
            float span = 7 + 5 * rnd(i, 66), q = ((d + rnd(i, 67) * span) % span) / span;
            int n = (int) ((d + rnd(i, 67) * span) / span);
            double y = 1.7 * rnd(i + n * 71, 68) - 0.45, w = rnd(i + n * 71, 69) * Math.PI * 2;
            Vec3 dir = new Vec3(Math.cos(w), y, Math.sin(w)).normalize();
            if (-(dir.x * to.x + dir.z * to.z) > 0.6) continue;
            streak(f, heart.add(dir.scale(1.6 + 7 * q)), heart.add(dir.scale(1.6 + 7 * q - 1.6)), eye, 0.09, i % 3 == 0 ? WHITE : PALE, 0.8F * (1 - q) * over, 0, true);
        }
        dirt(f, d, 900, 70, 1.25, ground);
        for (int i = 0; i < 5; i++) bolt(f, d - i * 9 + (i == 0 ? 0 : 2), i, eye, ground);
    }

    /** What you can see of a sound. */
    private static void shell(Frame f, Vec3 c, double r, Vec3 eye, float a) {
        Vec3 to = c.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        for (int i = 0; i < 28; i++) {
            Vec3 p = ray(c, right, up, i * Math.PI / 14, r), q = ray(c, right, up, (i + 1) * Math.PI / 14, r), pi = ray(c, right, up, i * Math.PI / 14, r * 0.88), qi = ray(c, right, up, (i + 1) * Math.PI / 14, r * 0.88);
            f.quads().add(new float[]{(float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, (float) qi.x, (float) qi.y, (float) qi.z, (float) pi.x, (float) pi.y, (float) pi.z, 1, 0.9F, 0.7F, a, 0, 1});
        }
    }

    /** The sky answers. */
    private static void bolt(Frame f, float d, int i, Vec3 eye, DoubleBinaryOperator ground) {
        if (d < 0 || d > 9) return;
        double a = 2.1 + i * 2.4, r = 6 + 2.4 * i % 5, x = Math.cos(a) * r, z = Math.sin(a) * r;
        float lit = d < 2 ? 1 : d < 3.5 ? 0.35F : Math.max(0, 1 - (d - 3.5F) / 5.5F);
        Vec3 was = new Vec3(x, ground.applyAsDouble(x, z), z);
        glow(f, was, 2.6, PALE, 0.8F * lit);
        for (int j = 1; j <= 9; j++) {
            Vec3 p = new Vec3(x + 2.6 * (rnd(i * 20 + j, 70) - 0.5), j * 4.2, z + 2.6 * (rnd(i * 20 + j, 71) - 0.5));
            streak(f, was, p, eye, 0.75, PALE, 0.4F * lit, 0.4F * lit, true);
            streak(f, was, p, eye, 0.2, WHITE, lit, lit, true);
            was = p;
        }
    }

    // ------------------------------------------------------------------ in the game

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        PaponBossEntity b = mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), e -> SaltScene.on(e.getBossState())).stream().findFirst().orElse(null);
        if (b == null) return;
        Vec3 o = b.position();
        float yaw = b.getYRot(), c = Mth.cos(yaw * Mth.DEG_TO_RAD), s = Mth.sin(yaw * Mth.DEG_TO_RAD);
        Vec3 w = event.getCamera().getPosition().subtract(o), cam = new Vec3(w.x * c + w.z * s, w.y, -w.x * s + w.z * c);
        // (the ground as it lies, as long as it is not a cliff)
        DoubleBinaryOperator ground = (x, z) -> {
            double up = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(o.x + x * c - z * s), Mth.floor(o.z + x * s + z * c)) - o.y;
            return Math.abs(up) > 1.6 ? 0 : up;
        };
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        AuraFx.draw(pose, at(SaltScene.clock(b.getBossState(), b.ticksInState() + event.getPartialTick()), cam, ground), cam, true);
        pose.popPose();
    }
}
