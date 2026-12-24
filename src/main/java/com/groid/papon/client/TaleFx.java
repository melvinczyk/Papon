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
 * What he remembers (scene 5; boss/TaleScene has where), as big as it was, in a wall of smoke he walks along: Ignis, who stands up round the fire of the scar he left; the
 * stone the oldest potatoes carved; a warrior before an empty throne; Moctezuma, and the captain he took for a god; the gates, the city, and its lights going out.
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
    private static final ResourceLocation SMOKE = PaponMod.id("textures/entity/tale_smoke.png");
    private static final float[] FIRE = {1F, 0.45F, 0.1F}, HOT = {1F, 0.8F, 0.45F}, GILT = {1F, 0.74F, 0.28F}, JADE = {0.25F, 0.95F, 0.62F}, LAMP = {1F, 0.66F, 0.28F}, PALE = {0.8F, 0.78F, 0.95F};
    private static final float PX = 1 / 16F;

    private static float at(String beat) { return TaleScene.at(beat); }

    private static float ramp(float t, float a, float b) { return TaleScene.ramp(t, a, b); }

    /** Up over {@code in} ticks from {@code from}, gone over {@code out} by {@code to}. */
    private static float shown(float t, float from, float in, float to, float out) { return Math.min(ramp(t, from, from + in), 1 - ramp(t, to - out, to)); }

    public static Frame at(BossState s, float t) {
        Frame f = new Frame(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        switch (s) {
            case P4_IGNIS -> ignis(f, t);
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

    private static void wall(Frame f, Vec3 mid, float yaw, float wide, float high, float t, float up) {
        if (up <= 0.01F) return;
        Vec3 out = Vec3.directionFromRotation(0, yaw);
        for (int i = 0; i < 3; i++) {
            Vec3 p = mid.add(out.scale(i * 1.3));
            f.back.add(new Bank((float) p.x, -0.4F, (float) p.z, yaw, wide * (1 - 0.06F * i), high * (1 - 0.16F * i), i * 11.3F + t * (0.012F + 0.009F * i) * (i == 1 ? -1 : 1), 1, up));
        }
    }

    /** What lies on the sand before it, thin. */
    private static void drift(Frame f, Vec3 mid, float yaw, float wide, float t, float up, float thick) {
        if (up > 0.01F) f.front.add(new Bank((float) mid.x, -0.35F, (float) mid.z, yaw, wide, 2.6F, 5 - t * 0.02F, thick, up));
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

    // ------------------------------------------------------------------ Ignis

    /** Where the scar is on him as he stands there with the head up (BossRenderer.bonePos "scar", in the bowl). */
    private static final Vec3 SCAR = TaleScene.DOWN.add(-0.05, 1.02, 1.12);

    private static void ignis(Frame f, float t) {
        float burn = at("burn"), blade = at("blade"), swing = at("swing"), hit = swing + 9;
        float bank = shown(t, burn - 6, 26, hit + 40, 26);
        Vec3 back = TaleScene.DOWN.add(1.6, 0, -7.0);
        wall(f, back, 0, 26, 9.5F, t, bank);
        drift(f, TaleScene.IGNIS.add(0, 0, 1.6), 0, 15, t, bank, 0.7F);
        // the scar catches: he does not look at it
        float hot = shown(t, burn - 4, 10, blade - 2, 8);
        for (int i = -3; i <= 3; i++) glow(f, SCAR.add(i * 0.19, 0.06 * Mth.sin(i * 2.4F), 0.05), 0.30 + 0.05 * Mth.sin(t * 0.9F + i), i % 2 == 0 ? HOT : FIRE, 0.75F * hot);
        line(f, SCAR.add(-0.62, 0, 0.08), SCAR.add(0.62, 0.05, 0.08), 0.09, HOT, hot);
        // him, up out of the smoke round it; and what is left of him when it is over
        float up = shown(t, blade - 10, 18, hit + 9, 8);
        Matrix4f m = place(TaleScene.IGNIS, -1.0 * (1 - ramp(t, blade - 10, blade + 8)), TaleScene.IGNIS_YAW, TaleScene.IGNIS_SIZE * (1 + 0.10F * ramp(t, hit, hit + 9)));
        float raise = Mth.lerp(ramp(t, blade - 4, blade + 12), -40, -172), cut = ramp(t, swing, hit - 1);
        cut = cut * cut;
        Matrix4f arm = new Matrix4f(m).translate(-15 * PX, 43 * PX, 0).rotateZ((float) Math.toRadians(-14 + 30 * cut)).rotateX((float) Math.toRadians(Mth.lerp(cut, raise, -66)));
        Matrix4f fist = new Matrix4f(arm).translate(0, -31 * PX, 0).rotateX((float) Math.toRadians(Mth.lerp(cut, 14, 62)));
        if (up > 0.01F) {
            f.things.add(new Thing("finale_tale_ignis", m, up));
            f.things.add(new Thing("finale_tale_arm", arm, up));
        }
        // the fire goes from the one to the other, over his shoulder, and is the blade
        float fly = ramp(t, blade - 12, blade + 2);
        Vec3 hilt = point(fist, 0, 0, 2), tip = point(fist, 0, 0, 58), mid = hilt.lerp(tip, 0.5);
        if (fly < 1 && fly > 0) {
            Vec3 over = new Vec3(SCAR.x + 2.1, 5.6, SCAR.z - 0.4), p = SCAR.scale((1 - fly) * (1 - fly)).add(over.scale(2 * fly * (1 - fly))).add(mid.scale(fly * fly));
            Vec3 way = new Vec3(1, 0.05, 0).lerp(tip.subtract(hilt).normalize(), fly).normalize().scale(0.65 + 1.6 * fly);
            line(f, p.subtract(way), p.add(way), 0.12 + 0.1 * fly, HOT, 0.95F);
            for (int i = 0; i < 9; i++) { float q = Math.max(0, fly - i * 0.05F); Vec3 o = SCAR.scale((1 - q) * (1 - q)).add(over.scale(2 * q * (1 - q))).add(mid.scale(q * q)); glow(f, o, 0.55 - i * 0.04, i < 2 ? HOT : FIRE, 0.6F * (1 - i / 9F)); }
        }
        float steel = shown(t, blade - 1, 5, hit + 9, 7);
        if (steel > 0.01F) {
            f.things.add(new Thing("finale_tale_blade", fist, steel));
            for (int i = 1; i <= 6; i++) glow(f, hilt.lerp(tip, i / 6.0), 0.55 + 0.1 * Mth.sin(t * 0.7F + i), FIRE, 0.34F * steel);
            glow(f, point(m, 0, 38, 9), 1.0 + 0.12 * Mth.sin(t * 0.35F), FIRE, 0.42F * up);
            for (int e = -1; e <= 1; e += 2) glow(f, point(m, e * 3.2, 51.5, 9), 0.24, HOT, 0.8F * up);
        }
        // the way the blade came, for as long as an eye keeps it
        for (int i = 0; i < 9; i++) {
            float u = t - i * 0.8F, c = ramp(u, swing, hit - 1), v = ramp(u - 0.8F, swing, hit - 1);
            if (c <= 0.001F || t > hit + 8) continue;
            Matrix4f a = blade(m, c * c), b = blade(m, v * v);
            quad(f, point(a, 0, 0, 14), point(a, 0, 0, 58), point(b, 0, 0, 58), point(b, 0, 0, 14), i < 3 ? HOT : FIRE, 0.17F * (1 - i / 9F), 0.17F * (1 - i / 9F));
        }
        // it breaks on him; embers, and he has not moved
        float d = t - hit;
        if (d >= 0 && d < 40) {
            glow(f, SCAR.add(1.1, 2.2, -1.0), 2.6 * (1 - d / 14), HOT, Math.max(0, 0.9F * (1 - d / 10)));
            for (int i = 0; i < 70; i++) {
                float k = d / (16 + 22 * rnd(i, 1));
                if (k >= 1) continue;
                double a = rnd(i, 2) * 6.283, r = (0.4 + 3.4 * rnd(i, 3)) * (1 - (1 - k) * (1 - k));
                Vec3 o = TaleScene.IGNIS.add(Math.cos(a) * r, 0.8 + 5.2 * rnd(i, 4) + 1.4 * k - 2.2 * k * k, Math.sin(a) * r * 0.6 + 1.4 * k);
                glow(f, o, 0.09 + 0.11 * rnd(i, 5), i % 3 == 0 ? HOT : FIRE, 0.95F * (1 - k));
            }
        }
    }

    private static Matrix4f blade(Matrix4f m, float cut) {
        return new Matrix4f(m).translate(-15 * PX, 43 * PX, 0).rotateZ((float) Math.toRadians(-14 + 30 * cut)).rotateX((float) Math.toRadians(Mth.lerp(cut, -172, -66))).translate(0, -31 * PX, 0).rotateX((float) Math.toRadians(Mth.lerp(cut, 14, 62)));
    }

    // ------------------------------------------------------------------ the prophecy

    private static void stone(Frame f, float t) {
        float a = at("carved"), up = shown(t, a - 8, 30, at("warrior") + 70, 26);
        Vec3 p = TaleScene.along(TaleScene.STELA[0], TaleScene.STELA[1]);
        wall(f, TaleScene.along(5.2, 7.6), TaleScene.FRONT, 24, 9, t, shown(t, a - 14, 30, at("coupon_out") + 26, 30));
        drift(f, TaleScene.along(4.4, 2.7), TaleScene.FRONT, 16, t, shown(t, a - 4, 30, at("coupon_out") + 20, 26), 0.6F);
        // the stone heaves up out of the sand, a hand's breadth at a time
        float rise = 0;
        for (int i = 0; i < 4; i++) rise += 0.25F * ramp(t, a - 6 + i * 8, a - 1 + i * 8);
        Matrix4f m = place(p, -5.6 * (1 - rise), TaleScene.FRONT + 6, 1.15F);
        if (up > 0.01F && rise > 0) f.things.add(new Thing("finale_tale_stela", m, up));
        String[] marks = {"potato", "man", "seat"};
        float[] on = {a + 34, at("warrior") + 8, at("warrior") + 22};
        double[] y = {55, 36, 14};
        for (int i = 0; i < 3; i++) {
            float k = Math.min(up, ramp(t, on[i], on[i] + 7)), flash = Math.max(0, 1 - Math.abs(t - on[i] - 5) / 12);
            if (k <= 0.01F) continue;
            f.things.add(new Thing("finale_tale_" + marks[i], m, k));
            glow(f, point(m, 0, y[i], 7), 1.1 + 0.5 * flash, GILT, (0.24F + 0.4F * flash) * k);
        }
    }

    private static void warrior(Frame f, float t) {
        float a = at("warrior"), out = at("coupon_out") + 14, up = shown(t, a + 26, 26, out, 26);
        stand(f, "throne", TaleScene.along(TaleScene.SEAT[0], TaleScene.SEAT[1] - 2), TaleScene.FRONT, 1.25F, shown(t, a + 20, 28, out, 26));
        Matrix4f m = stand(f, "warrior", TaleScene.along(TaleScene.HERO[0], TaleScene.HERO[1]), TaleScene.FRONT + 180, 1.15F, up);
        wall(f, TaleScene.along(13.5, 10.4), TaleScene.FRONT, 26, 11, t, shown(t, a + 12, 30, out + 8, 30));
        drift(f, TaleScene.along(10.5, 1.9), TaleScene.FRONT, 13, t, up, 0.45F);
        if (up <= 0.01F) return;
        // the light off the empty chair, and on whoever it is; the edge of the sword
        Vec3 sun = TaleScene.along(TaleScene.SEAT[0], TaleScene.SEAT[1] - 2.4).add(0, 4.35, 0);
        float take = ramp(t, a + 100, a + 122);
        glow(f, sun, 1.6 + 1.7 * take, GILT, (0.4F + 0.3F * take) * up);
        glow(f, sun, 0.6, HOT, 0.7F * up);
        for (int i = 0; i < 12; i++) {
            double q = i * Math.PI / 6 + t * 0.004, w = 0.10;
            Vec3 x = new Vec3(Math.cos(Math.toRadians(TaleScene.FRONT)), 0, Math.sin(Math.toRadians(TaleScene.FRONT)));
            Vec3 d = x.scale(Math.cos(q)).add(0, Math.sin(q), 0), e = x.scale(Math.cos(q + w)).add(0, Math.sin(q + w), 0);
            double r = 2.2 + 3.4 * take;
            quad(f, sun.add(d.scale(0.5)), sun.add(e.scale(0.5)), sun.add(e.scale(r)), sun.add(d.scale(r)), GILT, 0.30F * up * (0.4F + 0.6F * take), 0);
        }
        glow(f, point(m, 9, 8, -1), 0.5, GILT, 0.35F * up);
    }

    // ------------------------------------------------------------------ Moctezuma

    private static void friend(Frame f, float t) {
        float m0 = at("moctezuma"), g = at("gates"), up = shown(t, 14, 26, g - 4, 24), god = m0 + 136;
        if (t > g + 2) return;
        Vec3 p = TaleScene.along(TaleScene.FRIEND[0], TaleScene.FRIEND[1]);
        wall(f, TaleScene.along(17, 8.4), TaleScene.FRONT, 32, 10, t, shown(t, 0, 28, g + 2, 26));
        drift(f, TaleScene.along(16, 2.4), TaleScene.FRONT, 18, t, up, 0.55F);
        // he goes down on his knees to it, his arms still out
        float kneel = ramp(t, god + 4, god + 26);
        stand(f, "moctezuma", p.add(0, -0.7 * kneel, 0), TaleScene.WALK - 26, 1.45F, up);
        for (int i = 0; i < 3; i++) {
            double[] r = TaleScene.rider(i, t);
            float step = Math.max(0, 1 - ramp(t, 120 + i * 7, 142 + i * 7)), bob = 0.07F * step * Math.abs(Mth.sin(t * 0.30F + i));
            Matrix4f h = place(TaleScene.along(r[0], r[1]), bob - 0.9 * (1 - up), (float) r[2], i == 0 ? 1.45F : 1.3F).rotateX(0.03F * step * Mth.sin(t * 0.30F + i));
            if (up > 0.01F) f.things.add(new Thing(i == 0 ? "finale_tale_captain" : "finale_tale_rider", h, up * (i == 0 ? 1 : 0.92F)));
        }
        // what his friend saw: green feathers as wide as the sky open behind the captain, and something with a great many coils comes home round him
        float see = shown(t, god - 6, 26, g - 6, 22);
        if (see <= 0.01F) return;
        double[] r = TaleScene.rider(0, t);
        Vec3 c = TaleScene.along(r[0] + 0.2, r[1] + 1.1).add(0, 4.1, 0), x = new Vec3(Math.cos(Math.toRadians(TaleScene.FRONT)), 0, Math.sin(Math.toRadians(TaleScene.FRONT)));
        for (int i = 0; i < 17; i++) {
            float o = ramp(t, god - 6 + Math.abs(i - 8) * 1.6F, god + 10 + Math.abs(i - 8) * 1.6F);
            double q = Math.toRadians(-14 + i * 13), w = 0.085, L = (4.3 - Math.abs(i - 8) * 0.12) * o;
            Vec3 d = x.scale(Math.cos(q)).add(0, Math.sin(q), 0), e = x.scale(Math.cos(q + w)).add(0, Math.sin(q + w), 0), b = x.scale(Math.cos(q - w)).add(0, Math.sin(q - w), 0);
            quad(f, c.add(d.scale(0.9)), c.add(d.scale(L)), c.add(e.scale(L * 0.86)), c.add(e.scale(0.9)), JADE, 0.34F * see, 0.10F * see);
            quad(f, c.add(d.scale(0.9)), c.add(d.scale(L)), c.add(b.scale(L * 0.86)), c.add(b.scale(0.9)), JADE, 0.34F * see, 0.10F * see);
            glow(f, c.add(d.scale(L)), 0.3, JADE, 0.5F * see * o);
        }
        glow(f, c, 2.6, JADE, 0.26F * see);
        for (int i = 0; i < 46; i++) {
            float k = i / 45F, o = ramp(t, god + 16 + k * 26, god + 24 + k * 26);
            double q = k * 11.4 - t * 0.02, R = 2.0 - 0.7 * k + 0.12 * Math.sin(i * 1.7);
            Vec3 b = TaleScene.along(r[0], r[1]).add(Math.cos(q) * R, 0.6 + 5.4 * k, Math.sin(q) * R);
            glow(f, b, (0.40 - 0.18 * Math.abs(k - 0.55)) * (0.7 + 0.3 * o), i % 5 == 0 ? GILT : JADE, 0.55F * see * o);
        }
    }

    // ------------------------------------------------------------------ the city

    private static void city(Frame f, float t) {
        float g = at("gates"), end = at("mistake") - 8, up = shown(t, g - 12, 24, end, 26);
        if (up <= 0.01F) return;
        float walls = Math.min(up, 1 - ramp(t, at("took") - 34, at("took") - 10));
        wall(f, TaleScene.along(17.6, 17.4), TaleScene.FRONT, 36, 12, t, up);
        drift(f, TaleScene.along(17.2, 4.6), TaleScene.FRONT, 20, t, up, 0.5F);
        drift(f, TaleScene.along(17.2, 10.5), TaleScene.FRONT, 26, t + 90, up, 0.6F);
        Matrix4f m = stand(f, "city", TaleScene.along(TaleScene.CITY[0], TaleScene.CITY[1]), TaleScene.FRONT, 0.92F, up);
        for (int i = 0; i < TaleScene.WINDOWS.length; i++) {
            float[] w = TaleScene.WINDOWS[i];
            float out = TaleScene.dark(i), on = t < out ? 1 : Math.max(0, 1 - (t - out) / 4), flick = 0.88F + 0.12F * Mth.sin(t * (0.31F + 0.05F * (i % 7)) + i * 2.1F);
            if (on <= 0) continue;
            boolean last = i == TaleScene.WINDOWS.length - 1;
            Vec3 p = point(m, w[0], w[1], w[2] + 0.6), a = point(m, w[0] - 1.1, w[1] - 1.7, w[2] + 0.6), b = point(m, w[0] + 1.1, w[1] - 1.7, w[2] + 0.6), c = point(m, w[0] + 1.1, w[1] + 1.7, w[2] + 0.6), d = point(m, w[0] - 1.1, w[1] + 1.7, w[2] + 0.6);
            quad(f, a, b, c, d, HOT, 0.95F * up * on, 0.95F * up * on);
            glow(f, p, (last ? 0.9 : 0.5) * flick, LAMP, (last ? 0.8F : 0.5F) * up * on);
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
        // the light of it comes out to meet them
        Vec3 sill = TaleScene.along(TaleScene.GATE[0], TaleScene.GATE[1] - 0.2);
        glow(f, sill.add(0, 2.0, 0), 2.8 * TaleScene.gates(t), LAMP, 0.30F * walls * TaleScene.gates(t));
        for (int i = 0; i < 3; i++) {
            double[] r = TaleScene.rider(i, t);
            float ride = Math.min(walls, ramp(t, g + 22, g + 40)), bob = 0.07F * Math.abs(Mth.sin(t * 0.30F + i));
            if (ride > 0.01F) f.things.add(new Thing(i == 0 ? "finale_tale_captain" : "finale_tale_rider", place(TaleScene.along(r[0], r[1]), bob - 0.9 * (1 - ride), (float) r[2], i == 0 ? 1.15F : 1.05F).rotateX(0.03F * Mth.sin(t * 0.30F + i)), ride));
        }
    }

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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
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
        float high = k.high * (0.35F + 0.65F * k.up), v = 1 - Math.min(1, k.high / TALL);
        for (int i = 0; i < COLUMNS; i++) {
            float p = i / (float) COLUMNS, q = (i + 1) / (float) COLUMNS;
            corner(vc, m, k, cam, sx, sz, p, high, v);
            corner(vc, m, k, cam, sx, sz, p, 0, 1);
            corner(vc, m, k, cam, sx, sz, q, 0, 1);
            corner(vc, m, k, cam, sx, sz, q, high, v);
        }
    }

    private static void corner(VertexConsumer vc, Matrix4f m, Bank k, Vec3 cam, double sx, double sz, float across, float y, float v) {
        double d = (across - 0.5) * k.wide;
        vc.vertex(m, (float) (k.x + sx * d - cam.x), (float) (k.y + y - cam.y), (float) (k.z + sz * d - cam.z)).color(1F, 1F, 1F, thick(k, across, y)).uv((float) (d / TILE + k.slide / TILE), v).endVertex();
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
        SkinnedMesh mesh = SkinnedMesh.get(k.mesh);
        if (mesh == null) return;
        Matrix4f m = new Matrix4f(view).translate((float) -cam.x, (float) -cam.y, (float) -cam.z).mul(k.at);
        VertexConsumer vc = buffers.getBuffer(k.alpha > 0.99F ? RenderType.entityCutoutNoCull(mesh.texture) : RenderType.entityTranslucent(mesh.texture));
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
