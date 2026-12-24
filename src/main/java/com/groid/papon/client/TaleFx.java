package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.TaleScene;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.groid.papon.finale.client.FinaleFx;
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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What he remembers (scene 5; boss/TaleScene has where), as big as it was, in a wall of smoke he walks along: the stone, and two of the oldest potatoes carving it; a warrior
 * on the way to an empty throne; Moctezuma, and the captain he took for a god; the gates, the city, and its lights going out. All of it grey but the gold (2026-12-24, the
 * user: "because this is a prophecy reading or memory papon is having"), and every one of them moves: the horses walk on their own legs, feet where they were put down.
 * Figures of tools/gen_tale_props.py, the smoke in sheets behind, among and before them. All of it is worked out from the tick, no particles: the game and the drawn clip
 * (fight/FightDraw) show the same. Places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class TaleFx {
    private TaleFx() {}

    /** Somebody or something of smoke, how solid. */
    public record Thing(String mesh, Matrix4f at, float alpha) {}

    /** A sheet of smoke: the middle of its foot, its way across, size, how far along the picture it starts, how thick, how much of it has risen. */
    public record Bank(float x, float y, float z, float yaw, float wide, float high, float slide, float alpha, float up) {}

    public record Frame(List<Bank> back, List<Thing> things, List<Bank> front, List<float[]> quads, List<float[]> glows) {}

    /** The smoke's picture is 32 blocks by 12. */
    public static final float TILE = 32, TALL = 12;
    public static final int COLUMNS = 24;
    /** A sheet lower than this has the torn top of the picture on it and nothing else; how light any of it is, under a sky like that. */
    public static final float LOW = 4, TONE = 0.80F;
    private static final ResourceLocation SMOKE = PaponMod.id("textures/entity/tale_smoke.png");
    private static final float[] HOT = {1F, 0.86F, 0.52F}, GILT = {1F, 0.74F, 0.28F};
    private static final float PX = 1 / 16F;

    private static float at(String beat) { return TaleScene.at(beat); }

    private static float ramp(float t, float a, float b) { return TaleScene.ramp(t, a, b); }

    /** Up over {@code in} ticks from {@code from}, gone over {@code out} by {@code to}. */
    private static float shown(float t, float from, float in, float to, float out) { return Math.min(ramp(t, from, from + in), 1 - ramp(t, to - out, to)); }

    public static Frame at(BossState s, float t) {
        Frame f = new Frame(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        switch (s) {
            case P4_PROPHECY -> { stone(f, t); warrior(f, t); }
            case P4_THRONE -> { friend(f, t); city(f, t); }
            default -> {}
        }
        return f;
    }

    // ------------------------------------------------------------------ building it

    private static Matrix4f place(Vec3 p, double up, float yaw, float size) { return new Matrix4f().translation((float) p.x, (float) (p.y + up), (float) p.z).rotateY((float) Math.toRadians(-yaw)).scale(size); }

    /** It comes up out of the ground of it as it thickens. */
    private static Matrix4f stand(Frame f, String mesh, Vec3 p, float yaw, float size, float up) {
        Matrix4f m = place(p, -0.9 * (1 - up) * size, yaw, size);
        if (up > 0.01F) f.things.add(new Thing("finale_tale_" + mesh, m, up));
        return m;
    }

    /** A wall of it, bent round toward us at its two ends, three deep, each going its own way. */
    private static void wall(Frame f, Vec3 mid, float yaw, float wide, float high, float t, float up) {
        if (up <= 0.01F) return;
        Vec3 out = Vec3.directionFromRotation(0, yaw);
        double R = wide * 0.62;
        for (int i = 0; i < 3; i++) for (int j : new int[]{0, -1, 1, -2, 2}) {
            float turn = j * 25;
            Vec3 c = mid.add(out.scale(R)), p = c.subtract(Vec3.directionFromRotation(0, yaw + turn).scale(R - i * 1.2));
            f.back.add(new Bank((float) p.x, -0.4F, (float) p.z, yaw + turn, wide * 0.52F, high * (1 - 0.17F * i) * (1 - 0.05F * Math.abs(j)), i * 11.3F + j * 6.7F + t * (0.012F + 0.009F * i) * (i == 1 ? -1 : 1), 1, up));
        }
    }

    /** What lies on the sand before it, thin. */
    private static void drift(Frame f, Vec3 mid, float yaw, float wide, float t, float up, float thick) {
        if (up <= 0.01F) return;
        Vec3 out = Vec3.directionFromRotation(0, yaw);
        for (int i = -1; i <= 1; i += 2) f.front.add(new Bank((float) (mid.x + out.x * i * 0.5), -0.25F, (float) (mid.z + out.z * i * 0.5), yaw, wide, 1.5F, 5 + 9 * i - t * 0.02F * i, thick, up));
    }

    static void glow(Frame f, Vec3 p, double r, float[] c, float a) { if (a > 0.003F) f.glows.add(new float[]{(float) p.x, (float) p.y, (float) p.z, (float) r, c[0], c[1], c[2], a}); }

    static void quad(Frame f, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] rgb, float near, float far) {
        f.quads.add(new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z, (float) d.x, (float) d.y, (float) d.z, rgb[0], rgb[1], rgb[2], near, far});
    }

    /** A line of fire, from one end to the other. */
    static void line(Frame f, Vec3 a, Vec3 b, double thick, float[] rgb, float alpha) {
        if (alpha < 0.01F) return;
        Vec3 d = b.subtract(a), w = Math.abs(d.y) > d.horizontalDistance() ? new Vec3(thick, 0, 0) : new Vec3(0, thick, 0), v = d.normalize().cross(w.normalize()).scale(thick);
        for (Vec3 q : new Vec3[]{w, v}) {
            quad(f, a, b, b.add(q), a.add(q), rgb, alpha, 0);
            quad(f, a, b, b.subtract(q), a.subtract(q), rgb, alpha, 0);
        }
    }

    static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static Vec3 point(Matrix4f m, double x, double y, double z) {
        Vector3f v = m.transformPosition(new Vector3f((float) x * PX, (float) y * PX, (float) z * PX));
        return new Vec3(v.x, v.y, v.z);
    }

    // ------------------------------------------------------------------ moving them

    /** A joint of somebody: a place on him (texels), and how it is bent there. */
    private static Matrix4f joint(Matrix4f m, double x, double y, double z, double pitch, double yaw, double roll) {
        return new Matrix4f(m).translate((float) x * PX, (float) y * PX, (float) z * PX).rotateY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(pitch)).rotateZ((float) Math.toRadians(roll));
    }

    private static void part(Frame f, String mesh, Matrix4f m, float alpha) { if (alpha > 0.01F) f.things.add(new Thing("finale_tale_" + mesh, m, alpha)); }

    /** A leg of two lengths from its hip to where its foot is (texels), the joint of it bent forward or back; the two of them hang from their own tops. */
    private static void leg(Frame f, Matrix4f m, String upper, String lower, double x, double y, double z, double a, double b, double footY, double footZ, int bend, float alpha) {
        double dy = y - footY, dz = footZ - z, d = Math.min(Math.hypot(dy, dz), a + b - 0.02), aim = Math.atan2(dz, dy);
        double hip = aim + bend * Math.acos(Mth.clamp((a * a + d * d - b * b) / (2 * a * d), -1, 1)), ky = y - a * Math.cos(hip), kz = z + a * Math.sin(hip);
        double knee = Math.atan2(z + d * Math.sin(aim) - kz, ky - (y - d * Math.cos(aim)));
        part(f, upper, joint(m, x, y, z, -Math.toDegrees(hip), 0, 0), alpha);
        part(f, lower, joint(m, x, ky, kz, -Math.toDegrees(knee), 0, 0), alpha);
    }

    /** Where a foot is in its step, {@code p} steps gone: {how far before the hip, how high}: down it stays where it was put, then it swings through. */
    private static double[] foot(double p, double stride, double duty, double lift) {
        double u = p - Math.floor(p), v = (u - duty) / (1 - duty);
        return u < duty ? new double[]{stride * (0.5 - u / duty), 0} : new double[]{stride * (v * v * (3 - 2 * v) - 0.5), lift * Math.sin(Math.PI * v)};
    }

    private static final String[] COAT = {"@coal", "", "@dapple"};
    private static final double[] LATERAL = {0.25, 0.75, 0.0, 0.5};                       // left fore, right fore, left hind, right hind

    /** A man of iron on his horse, {@code go} blocks into his ride: four beats, each hoof where it was put down till the horse is past it. {@code walk}: 0 once it stands. */
    private static void mounted(Frame f, Matrix4f at, int i, float size, double go, float walk, float t, float alpha) {
        double cycle = 22, p = go * 16 / size / cycle + i * 0.37;
        String c = COAT[i];
        Matrix4f m = new Matrix4f(at).translate(0, (float) (-0.9 - 0.45 * walk * Math.cos(p * 4 * Math.PI)) * PX, 0);
        part(f, "horse_body" + c, m, alpha);
        part(f, "horse_head" + c, joint(m, 0, 26, 12, 4 * walk * Math.sin(p * 4 * Math.PI + 0.6) + 2.5 * Math.sin(t * 0.05 + i * 2), 3 * Math.sin(t * 0.037 + i), 0), alpha);
        part(f, "horse_tail" + c, joint(m, 0, 30, -18.2, 13 + 4 * walk, 0, 9 * Math.sin(t * 0.09 + i * 1.7)), alpha);
        for (int k = 0; k < 4; k++) {
            boolean fore = k < 2;
            double[] q = foot(p + LATERAL[k], cycle * 0.62, 0.62, fore ? 5 : 4);
            double x = (k % 2 == 0 ? 1 : -1) * (fore ? 3.3 : 3.6), z = fore ? 10 : -12;
            leg(f, m, (fore ? "fore_up" : "hind_up") + c, (fore ? "fore_low" : "hind_low") + c, x, fore ? 19 : 20, z, 10, fore ? 9 : 10, 0.9 + 0.45 * walk * Math.cos(p * 4 * Math.PI) + q[1] * walk, z + q[0], fore ? 1 : -1, alpha);
        }
        Matrix4f man = joint(m, 0, 31.5, 0, 2.2 * walk * Math.sin(p * 4 * Math.PI), 0, 1.6 * walk * Math.sin(p * 2 * Math.PI));
        part(f, i == 0 ? "captain" : "rider", man, alpha);
        if (i > 0) return;
        part(f, "lance", joint(man, -6.8, 12, 0, 0, 0, 0), alpha);
        // his banner, a strip of it after another down the wind
        Matrix4f w = joint(man, -7.5, 54, 6.6, 0, 78, 0);
        for (int k = 0; k < 6; k++) {
            w = new Matrix4f(w).rotateY((float) Math.toRadians((7 + 3 * k) * Math.sin(t * 0.21 - k * 0.95) - 2));
            part(f, "flag_" + k, w, alpha);
            w = new Matrix4f(w).translate(5 * PX, 0, 0);
        }
    }

    /** His friend: how far his arms are out (0..1), how far down on his knees, what he holds. */
    private static void mocte(Frame f, Matrix4f m, float reach, float kneel, boolean gold, float t, float alpha) {
        double hip = 17.5 - 8 * kneel + 0.15 * Math.sin(t * 0.09);
        Matrix4f b = joint(m, 0, hip, 0, 3 * reach + 9 * kneel * (1 - kneel) * 4 - 4 * kneel, 0, 0);
        part(f, "mocte_body", b, alpha);
        for (int s = -1; s <= 1; s += 2) {
            Matrix4f a = joint(b, 6.8 * s, 11.5, 0, Mth.lerp(reach, 4, gold ? -38 : -52) - 14 * kneel, 0, s * (gold ? -4 : Mth.lerp(reach, 5, 16) + 16 * kneel));
            part(f, "mocte_arm", a, alpha);
            part(f, "mocte_fore", joint(a, 0, -6, 0, Mth.lerp(reach, -12, gold ? -52 : -34) + 3 * Math.sin(t * 0.08 + s), 0, gold ? -s * 14 : 0), alpha);
            leg(f, m, "mocte_thigh", "mocte_shin", 2.6 * s, hip, 0, 8, 8, 1.5, -8 * kneel + 1.2 * s * (1 - kneel), 1, alpha);
        }
        if (gold) part(f, "tray", joint(b, 0, 7.5, 13.5, 0, 0, 0), alpha);
    }

    /** The warrior, {@code go} blocks into the walk: the cloak after them, the point of the sword along the ground. */
    private static void hero(Frame f, Matrix4f at, float size, double go, float walk, float t, float alpha) {
        double cycle = 21, p = go * 16 / size / cycle, swing = Math.sin(p * 2 * Math.PI) * walk;
        Matrix4f m = new Matrix4f(at).translate(0, (float) (-0.8 * walk - 0.4 * walk * Math.cos(p * 4 * Math.PI)) * PX, 0), b = joint(m, 0, 17.5, 0, 4 * walk, 5 * swing, 0);
        part(f, "hero_body", b, alpha);
        for (int s = -1; s <= 1; s += 2) {
            double[] q = foot(p + (s > 0 ? 0 : 0.5), cycle * 0.6, 0.6, 3.4);
            leg(f, m, "hero_thigh", "hero_shin", 2.6 * s, 17.5, 0, 8, 8, 1.5 + 0.8 * walk + 0.4 * walk * Math.cos(p * 4 * Math.PI) + q[1] * walk, Mth.lerp(walk, 1.3 * s, q[0]), 1, alpha);
        }
        Matrix4f l = joint(b, 6.8, 11.5, 0, 22 * swing, 0, 8);
        part(f, "hero_arm", l, alpha);
        part(f, "hero_fore", joint(l, 0, -6, 0, -18 - 8 * swing, 0, 0), alpha);
        Matrix4f a = joint(b, -6.8, 11.5, 0, 16 + 4 * swing, 0, -10), fist = joint(a, 0, -6, 0, -8, 0, 0);
        part(f, "hero_arm", a, alpha);
        part(f, "hero_fore", fist, alpha);
        Matrix4f sword = joint(fist, 0, -8.6, 0, 46 - 4 * swing, 0, 6);
        part(f, "hero_sword", sword, alpha);
        Vec3 tip = point(sword, 0, -28.5, 0);
        if (walk > 0.05F) for (int i = 0; i < 5; i++) {
            float k = (t * 0.17F + i * 0.2F) % 1;
            glow(f, tip.add((rnd(i, (int) (t * 0.17F + i * 0.2F)) - 0.5) * 0.5 * k, 0.05 + 0.5 * k - 0.6 * k * k, (rnd(i + 9, (int) (t * 0.17F + i * 0.2F)) - 0.5) * 0.5 * k), 0.07, GILT, 0.9F * (1 - k) * walk * alpha);
        }
        Matrix4f c = joint(b, 0, 13.2, -3.6, 8 + 7 * walk + 2 * Math.sin(t * 0.11), 0, 0);
        for (int k = 0; k < 3; k++) {
            part(f, "hero_cape_" + k, c, alpha);
            c = joint(c, 0, -9, 0, 4 * walk + (3 + 2 * k) * Math.sin(t * 0.13 - k * 0.9), 0, 2.4 * Math.sin(t * 0.07 - k));
        }
    }

    // ------------------------------------------------------------------ the prophecy

    private static void stone(Frame f, float t) {
        float a = at("carved"), up = shown(t, a - 8, 30, at("warrior") + 70, 26);
        Vec3 p = TaleScene.along(TaleScene.STELA[0], TaleScene.STELA[1]);
        wall(f, TaleScene.along(5.2, 7.6), TaleScene.FRONT, 24, 10, t, shown(t, a - 14, 30, at("coupon_out") + 26, 30));
        drift(f, TaleScene.along(4.4, 2.2), TaleScene.FRONT, 16, t, shown(t, a - 4, 30, at("coupon_out") + 20, 26), 0.55F);
        // the stone heaves up out of the sand, a hand's breadth at a time
        float rise = 0;
        for (int i = 0; i < 4; i++) rise += 0.25F * ramp(t, a - 6 + i * 6, a - 1 + i * 6);
        Matrix4f m = place(p, -5.6 * (1 - rise), TaleScene.FRONT + 6, 1.15F);
        if (rise > 0) part(f, "stela", m, up);
        for (int e = 0; e < 2; e++) {
            double[] q = TaleScene.ELDERS[e];
            float there = Math.min(up, ramp(t, a + 4 + 5 * e, a + 20 + 5 * e)), ph = Math.floorMod(Math.round((t - a - 20) * 8) - e * TaleScene.BLOW * 4, TaleScene.BLOW * 8) / (TaleScene.BLOW * 8F);
            boolean at_it = t < at("warrior") + 4;
            Vec3 o = TaleScene.along(q[0], q[1]);
            Matrix4f b = place(o, (at_it ? 0.05 * Math.abs(Mth.sin(ph * Mth.PI)) : 0) - 0.6 * (1 - there), TaleScene.FRONT + 180 + (e == 0 ? 24 : -24), 1.15F);
            part(f, "elder", b, there);
            float arm = !at_it ? -30 : ph < 0.75F ? Mth.lerp(ramp(ph, 0.1F, 0.75F), -70, -152) : Mth.lerp((ph - 0.75F) / 0.25F * ((ph - 0.75F) / 0.25F), -152, -70);
            part(f, "elder_mallet", joint(b, -6.5, 11, 1, arm, 0, 8), there);
            Matrix4f c = joint(b, 6.5, 11, 1, at_it ? -82 : -24, 0, -20);
            part(f, "elder_chisel", c, there);
            // what comes off the stone
            float since = ph * TaleScene.BLOW;
            Vec3 tip = point(c, 0, -9, 8);
            if (at_it && since < 8 && t > a + 18) for (int i = 0; i < 7; i++) {
                float k = since / 8;
                glow(f, tip.add((rnd(i, e) - 0.5) * 1.5 * k, 0.7 * rnd(i, 3) * k - 0.9 * k * k, (rnd(i, 5) - 0.2) * 0.9 * k), 0.07 + 0.05 * rnd(i, 7), i % 2 == 0 ? HOT : GILT, 0.95F * (1 - k) * there);
            }
        }
        String[] marks = {"potato", "man", "seat"};
        float[] on = {a + 34, at("warrior") + 8, at("warrior") + 22};
        double[] y = {55, 36, 14};
        for (int i = 0; i < 3; i++) {
            float k = Math.min(up, ramp(t, on[i], on[i] + 7)), flash = Math.max(0, 1 - Math.abs(t - on[i] - 5) / 12);
            if (k <= 0.01F) continue;
            part(f, marks[i], m, k);
            glow(f, point(m, 0, y[i], 20), 0.9 + 0.5 * flash, GILT, (0.24F + 0.4F * flash) * k);
        }
    }

    private static void warrior(Frame f, float t) {
        float a = at("warrior"), out = at("coupon_out") + 14, up = shown(t, a + 14, 22, out, 26);
        stand(f, "throne", TaleScene.along(TaleScene.SEAT[0], TaleScene.SEAT[1]), TaleScene.FRONT, 1.25F, shown(t, a + 10, 26, out, 26));
        wall(f, TaleScene.along(13.5, 10.8), TaleScene.FRONT, 26, 12, t, shown(t, a + 4, 28, out + 8, 30));
        drift(f, TaleScene.along(11.5, 1.2), TaleScene.FRONT, 13, t, up, 0.4F);
        if (up <= 0.01F) return;
        double go = TaleScene.strode(t);
        hero(f, place(TaleScene.warrior(t), -0.7 * (1 - up), TaleScene.heading(), 1.15F), 1.15F, go, Math.min(ramp(t, a + 18, a + 26), 1 - ramp(t, a + 118, a + 132)), t, up);
        // the light off the empty chair, and on whoever it is
        Vec3 sun = TaleScene.along(TaleScene.SEAT[0], TaleScene.SEAT[1] - 0.55).add(0, 4.05, 0);
        float take = ramp(t, a + 100, a + 122);
        glow(f, sun, 1.6 + 1.7 * take, GILT, (0.32F + 0.3F * take) * up);
        glow(f, sun, 0.6, HOT, 0.5F * up);
        for (int i = 0; i < 12; i++) {
            double q = i * Math.PI / 6 + t * 0.004, w = 0.10;
            Vec3 x = new Vec3(Math.cos(Math.toRadians(TaleScene.FRONT)), 0, Math.sin(Math.toRadians(TaleScene.FRONT)));
            Vec3 d = x.scale(Math.cos(q)).add(0, Math.sin(q), 0), e = x.scale(Math.cos(q + w)).add(0, Math.sin(q + w), 0);
            double r = 2.2 + 3.4 * take;
            quad(f, sun.add(d.scale(0.5)), sun.add(e.scale(0.5)), sun.add(e.scale(r)), sun.add(d.scale(r)), GILT, 0.30F * up * (0.4F + 0.6F * take), 0);
        }
    }

    // ------------------------------------------------------------------ Moctezuma

    private static final float MAN = 1.35F, HORSE = 1.2F;

    private static void friend(Frame f, float t) {
        float m0 = at("moctezuma"), g = at("gates"), up = shown(t, 6, 24, g - 4, 24), god = m0 + 136;
        if (t > g + 2) return;
        wall(f, TaleScene.along(17, 8.8), TaleScene.FRONT, 32, 11.5F, t, shown(t, 0, 24, g + 2, 26));
        wall(f, TaleScene.along(27.5, 3.4), TaleScene.WALK + 180, 20, 11, t + 60, shown(t, 0, 24, g + 2, 26));
        drift(f, TaleScene.along(16.5, 1.9), TaleScene.FRONT, 18, t, up, 0.4F);
        // what he saw: he goes down on his knees to it, his arms still out
        mocte(f, place(TaleScene.along(TaleScene.FRIEND[0], TaleScene.FRIEND[1]), -0.8 * (1 - up), TaleScene.WALK - 14, MAN), ramp(t, m0 + 70, m0 + 96), ramp(t, god + 8, god + 32), false, t, up);
        for (int i = 0; i < 3; i++) {
            double[] r = TaleScene.rider(i, t);
            // up out of the smoke
            float there = Math.min(up, ramp(t, 10 + i * 6, 34 + i * 6));
            mounted(f, place(TaleScene.along(r[0], r[1]), -0.8 * (1 - there), (float) r[2], HORSE), i, HORSE, r[3], 1 - ramp(t, 112 + i * 9, 126 + i * 9), t, there);
        }
        // a god: something with a great many coils comes up out of the smoke behind the captain, its feathers gold round its head
        float see = shown(t, god - 10, 14, g - 6, 22);
        if (see > 0.01F) serpent(f, t, god - 10, see);
    }

    /** The way it comes up: {along, into, up}. */
    private static final double[][] COIL = {{27, 9.5, -4}, {25.6, 8.6, 1.5}, {21.0, 8.4, 3.4}, {17.4, 8.0, 5.0}, {18.6, 7.4, 7.6}, {21.8, 7.6, 8.4}, {22.8, 7.8, 6.9}, {21.4, 7.4, 6.0}, {19.7, 6.7, 5.5}};
    private static final float SNAKE = 1.35F;

    private static Vec3 coil(double u) {
        int n = COIL.length - 1, i = Mth.clamp((int) Math.floor(u * n), 0, n - 1);
        double k = u * n - i;
        double[] a = COIL[Math.max(0, i - 1)], b = COIL[i], c = COIL[i + 1], d = COIL[Math.min(n, i + 2)];
        double[] o = new double[3];
        for (int j = 0; j < 3; j++) o[j] = 0.5 * (2 * b[j] + (c[j] - a[j]) * k + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * k * k + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * k * k * k);
        return TaleScene.along(o[0], o[1]).add(0, o[2], 0);
    }

    private static Matrix4f toward(Vec3 p, Vec3 d, float size) {
        return new Matrix4f().translation((float) p.x, (float) p.y, (float) p.z).rotateY((float) Math.atan2(d.x, d.z)).rotateX((float) -Math.atan2(d.y, d.horizontalDistance())).scale(size);
    }

    private static void serpent(Frame f, float t, float from, float alpha) {
        // how far along its own way each hundredth of it is
        int n = 120;
        double[] far = new double[n + 1];
        Vec3[] way = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) { way[i] = coil(i / (double) n); far[i] = i == 0 ? 0 : far[i - 1] + way[i].distanceTo(way[i - 1]); }
        double k = Mth.clamp((t - from) / 46F, 0, 1), head = far[n] * (0.12 + 0.88 * (1 - Math.pow(1 - k, 2.2))), link = SNAKE * 0.98;
        Vec3 at = spot(way, far, head), eye = TaleScene.along(TaleScene.FRIEND[0], TaleScene.FRIEND[1]).add(0, 2.2, 0);
        for (int i = 0; i < 26; i++) {
            double w = head - link * (i + 0.45);
            if (w < 0) break;
            Vec3 b = spot(way, far, w), sway = new Vec3(0, 0.10 * Math.sin(t * 0.08 - i * 0.7), 0);
            part(f, "serpent_body", toward(b.add(sway), spot(way, far, Math.min(head, w + 0.3)).subtract(spot(way, far, Math.max(0, w - 0.3))), SNAKE * (float) Math.max(0.55, 1 - i * 0.012)), alpha);
        }
        // it comes round to look at him as it stops
        Vec3 go = at.subtract(spot(way, far, head - 0.6)).normalize(), look = eye.subtract(at).normalize(), d = go.lerp(look, 0.75 * k * k);
        Matrix4f m = toward(at.add(0, 0.10 * Math.sin(t * 0.08), 0), d, SNAKE * 1.05F);
        part(f, "serpent_head", m, alpha);
        part(f, "serpent_jaw", joint(m, 0, -0.6, 0, 8 + 12 * k + 3 * Math.sin(t * 0.1), 0, 0), alpha);
        for (int s = -1; s <= 1; s += 2) glow(f, point(m, 9.4 * s, 6.8, 3.6), 0.34, HOT, 0.8F * alpha);
        // the gold of it opens round its head
        float open = ramp(t, from + 22, from + 40);
        glow(f, at, 3.4, GILT, 0.22F * alpha * open);
        Vector3f r = m.transformDirection(new Vector3f(1, 0, 0)).normalize(), u = m.transformDirection(new Vector3f(0, 1, 0)).normalize();
        Vec3 c = point(m, 0, 5, -7);
        for (int i = 0; i < 20; i++) {
            double q = i * Math.PI / 10 + t * 0.003, w = 0.09, L = 2.3 + 1.7 * open + (i % 2) * 0.5;
            Vec3 e = fan(r, u, q), g = fan(r, u, q + w), h = fan(r, u, q - w);
            quad(f, c.add(e.scale(1.2)), c.add(e.scale(L)), c.add(g.scale(L * 0.86)), c.add(g.scale(1.2)), GILT, 0.26F * alpha * open, 0);
            quad(f, c.add(e.scale(1.2)), c.add(e.scale(L)), c.add(h.scale(L * 0.86)), c.add(h.scale(1.2)), GILT, 0.26F * alpha * open, 0);
        }
    }

    private static Vec3 fan(Vector3f r, Vector3f u, double q) { return new Vec3(r.x, r.y, r.z).scale(Math.cos(q)).add(new Vec3(u.x, u.y, u.z).scale(Math.sin(q))); }

    private static Vec3 spot(Vec3[] way, double[] far, double w) {
        int i = 1;
        while (i < way.length - 1 && far[i] < w) i++;
        return way[i - 1].lerp(way[i], Mth.clamp((w - far[i - 1]) / Math.max(1e-6, far[i] - far[i - 1]), -1, 2));
    }

    // ------------------------------------------------------------------ the city

    private static void city(Frame f, float t) {
        float g = at("gates"), end = at("mistake") - 8, up = shown(t, g - 12, 24, end, 26);
        if (up <= 0.01F) return;
        float took = at("took"), walls = Math.min(up, 1 - ramp(t, took - 13, took - 2));
        wall(f, TaleScene.along(17.6, 17.4), TaleScene.FRONT, 38, 13, t, up);
        drift(f, TaleScene.along(17.2, 3.4), TaleScene.FRONT, 20, t, up, 0.35F);
        drift(f, TaleScene.along(17.2, 11), TaleScene.FRONT, 26, t + 90, up, 0.5F);
        Matrix4f m = stand(f, "city", TaleScene.along(TaleScene.CITY[0], TaleScene.CITY[1]), TaleScene.FRONT, 0.92F, up);
        for (int i = 0; i < TaleScene.WINDOWS.length; i++) {
            float[] w = TaleScene.WINDOWS[i];
            float out = TaleScene.dark(i), on = t < out ? 1 : Math.max(0, 1 - (t - out) / 4), flick = 0.88F + 0.12F * Mth.sin(t * (0.31F + 0.05F * (i % 7)) + i * 2.1F);
            if (on <= 0) continue;
            boolean last = i == TaleScene.WINDOWS.length - 1;
            Vec3 p = point(m, w[0], w[1], w[2] + 0.6), a = point(m, w[0] - 1.1, w[1] - 1.7, w[2] + 0.6), b = point(m, w[0] + 1.1, w[1] - 1.7, w[2] + 0.6), c = point(m, w[0] + 1.1, w[1] + 1.7, w[2] + 0.6), d = point(m, w[0] - 1.1, w[1] + 1.7, w[2] + 0.6);
            quad(f, a, b, c, d, HOT, 0.95F * up * on, 0.95F * up * on);
            glow(f, p, (last ? 0.9 : 0.5) * flick, GILT, (last ? 0.8F : 0.5F) * up * on);
        }
        if (walls <= 0.01F) return;
        double wide = 3.35, size = 1.12;
        for (int e = -1; e <= 1; e += 2) stand(f, "tower", TaleScene.along(TaleScene.GATE[0] - e * wide, TaleScene.GATE[1]), TaleScene.FRONT, 1.12F, walls);
        float open = 104 * TaleScene.gates(t);
        for (int e = -1; e <= 1; e += 2) {
            Vec3 hinge = TaleScene.along(TaleScene.GATE[0] - e * 2.24, TaleScene.GATE[1]);
            // the left leaf is hinged on its left edge, the other is the same one turned about
            stand(f, "leaf", hinge, TaleScene.FRONT + (e < 0 ? -open : 180 + open), (float) size, walls);
        }
        // the light of it comes out to meet them; he stands at the side of it with his gold held out to them
        Vec3 sill = TaleScene.along(TaleScene.GATE[0], TaleScene.GATE[1] - 0.2);
        glow(f, sill.add(0, 2.0, 0), 2.8 * TaleScene.gates(t), GILT, 0.24F * walls * TaleScene.gates(t));
        float host = Math.min(walls, ramp(t, g + 10, g + 26));
        mocte(f, place(TaleScene.along(HOST[0], HOST[1]), -0.6 * (1 - host), TaleScene.FRONT - 50, MAN), 1, 0, true, t, host);
        glow(f, TaleScene.along(HOST[0] + 0.7, HOST[1] - 0.6).add(0, 2.35, 0), 0.7, GILT, 0.35F * host);
        for (int i = 0; i < 3; i++) {
            double[] r = TaleScene.rider(i, t);
            float ride = Math.min(walls, ramp(t, g + 12 + i * 8, g + 26 + i * 8));
            mounted(f, place(TaleScene.along(r[0], r[1]), -0.6 * (1 - ride), (float) r[2], 1.05F), i, 1.05F, r[3], ramp(t, g + 26 + i * 19, g + 32 + i * 19), t, ride);
        }
    }

    /** Where he stands with it, in the gate. */
    public static final double[] HOST = {14.6, 4.4};

    // ------------------------------------------------------------------ the coupon

    /** The coupon between his fingers, its face to us, in the bowl ({@code hand}: his right hand there); it tilts to the light once. */
    public static Matrix4f coupon(Vec3 hand, float yaw, float t) {
        float k = ramp(t, at("coupon_out") + 12, at("coupon_out") + 20) * (1 - ramp(t, at("coupon_away") - 2, at("coupon_away") + 8));
        Vec3 fw = Vec3.directionFromRotation(0, yaw);
        return new Matrix4f().translation((float) (hand.x + fw.x * 0.42), (float) hand.y + 0.42F, (float) (hand.z + fw.z * 0.42)).rotateY((float) Math.toRadians(-yaw + 10 * Mth.sin((t - at("coupon")) * 0.07F))).rotateZ(-0.12F).scale(1.25F * Math.max(0.01F, k));
    }

    // ------------------------------------------------------------------ drawing it

    private static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.inColiseum() && TaleScene.on(b.getBossState())).stream().findFirst().orElse(null);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;          // (over the flags on the stands: they are block entities)
        PaponBossEntity b = boss();
        if (b == null) return;
        float t = b.ticksInState() + event.getPartialTick();
        Frame f = at(b.getBossState(), t);
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        if (TaleScene.coupon(b.getBossState(), t)) {
            Vec3 hand = BossRenderer.bonePos(b, "hand_r");
            if (hand != null) f.things.add(new Thing("finale_tale_coupon", coupon(hand.subtract(bowl), b.yBodyRot, t), 1));
        }
        draw(f, event.getPoseStack().last().pose(), cam);
    }

    /** All of it, about the camera (in the bowl's blocks). */
    static void draw(Frame f, Matrix4f m, Vec3 cam) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderType smoke = PaponRenderTypes.picture(SMOKE);
        for (Bank k : f.back) bank(buffers.getBuffer(smoke), m, k, cam);
        buffers.endBatch(smoke);
        for (Thing k : f.things) thing(k, m, buffers, cam);
        for (Bank k : f.front) bank(buffers.getBuffer(smoke), m, k, cam);
        buffers.endBatch(smoke);
        VertexConsumer light = buffers.getBuffer(PaponRenderTypes.glow());
        for (float[] q : f.quads) { FinaleFx.quad(m, light, q, cam); FinaleFx.back(m, light, q, cam); }
        for (float[] g : f.glows) FinaleFx.glow(m, light, g, cam);
        buffers.endBatch(PaponRenderTypes.glow());
    }

    /** How thick a sheet is at a corner: gone at its two ends, and at the top of what has risen. */
    public static float thick(Bank k, float across, float up) {
        float end = Mth.clamp(Math.min(across, 1 - across) * 5, 0, 1);
        return k.alpha * end * Mth.clamp(k.up * 1.5F, 0, 1);
    }

    private static void bank(VertexConsumer vc, Matrix4f m, Bank k, Vec3 cam) {
        double a = Math.toRadians(k.yaw);
        double sx = Math.cos(a), sz = Math.sin(a);
        float high = k.high * (0.35F + 0.65F * k.up), v = k.high < LOW ? 0.10F : 0, foot = k.high < LOW ? 0.10F + 1.7F * k.high / TALL : 1;
        for (int i = 0; i < COLUMNS; i++) {
            float p = i / (float) COLUMNS, q = (i + 1) / (float) COLUMNS;
            corner(vc, m, k, cam, sx, sz, p, high, v);
            corner(vc, m, k, cam, sx, sz, p, 0, foot);
            corner(vc, m, k, cam, sx, sz, q, 0, foot);
            corner(vc, m, k, cam, sx, sz, q, high, v);
        }
    }

    private static void corner(VertexConsumer vc, Matrix4f m, Bank k, Vec3 cam, double sx, double sz, float across, float y, float v) {
        double d = (across - 0.5) * k.wide;
        vc.vertex(m, (float) (k.x + sx * d - cam.x), (float) (k.y + y - cam.y), (float) (k.z + sz * d - cam.z)).color(TONE, TONE, TONE, thick(k, across, y)).uv((float) (d / TILE + k.slide / TILE), v).endVertex();
    }

    /** One of the meshes, lit like what stands round it. */
    static void solid(SkinnedMesh mesh, Matrix4f m, VertexConsumer vc, int light) {
        Vector3f v = new Vector3f(), n = new Vector3f();
        for (int i : mesh.indices) {
            v.set(mesh.positions[i * 3], mesh.positions[i * 3 + 1], mesh.positions[i * 3 + 2]);
            n.set(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]);
            m.transformPosition(v);
            m.transformDirection(n).normalize();
            vc.vertex(v.x, v.y, v.z, 1, 1, 1, 1, mesh.uvs[i * 2], mesh.uvs[i * 2 + 1], OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
        }
    }

    private static void thing(Thing k, Matrix4f view, MultiBufferSource buffers, Vec3 cam) {
        int skin = k.mesh.indexOf('@');
        SkinnedMesh mesh = SkinnedMesh.get(skin < 0 ? k.mesh : k.mesh.substring(0, skin));
        if (mesh == null) return;
        ResourceLocation tex = skin < 0 ? mesh.texture : new ResourceLocation(mesh.texture.getNamespace(), mesh.texture.getPath().replace(".png", "_" + k.mesh.substring(skin + 1) + ".png"));
        Matrix4f m = new Matrix4f(view).translate((float) -cam.x, (float) -cam.y, (float) -cam.z).mul(k.at);
        VertexConsumer vc = buffers.getBuffer(k.alpha > 0.99F ? RenderType.entityCutoutNoCull(tex) : RenderType.entityTranslucent(tex));
        Vector3f v = new Vector3f(), n = new Vector3f();
        for (int i : mesh.indices) {
            v.set(mesh.positions[i * 3], mesh.positions[i * 3 + 1], mesh.positions[i * 3 + 2]);
            n.set(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]);
            m.transformPosition(v);
            k.at.transformDirection(n).normalize();
            vc.vertex(v.x, v.y, v.z, 1, 1, 1, k.alpha, mesh.uvs[i * 2], mesh.uvs[i * 2 + 1], OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, n.x, n.y, n.z);
        }
    }
}
