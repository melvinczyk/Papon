package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;

/**
 * What can be seen of scene 7 (boss/DeathScene) but the people in it: what is behind him on the sand, the warrior of the prophecy where you stand, the key, his serpents'
 * light, the steps, snow and flowers, the sun and the moon and what they do over the throne, the year going out from it, and him, turned to marigolds; and a coupon. A
 * pure function of the state and its tick (in the bowl's blocks), drawn by {@link TaleFx#draw}, or by the simulator. Things: tools/end_props.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class DeathFx {
    private DeathFx() {}

    /** His two fists, in the bowl; nowhere if they cannot be seen. */
    public record Hold(@Nullable Vec3 right, @Nullable Vec3 left) {}

    private static final float[] GILT = {1F, 0.74F, 0.28F}, WARM = {1F, 0.86F, 0.58F}, WHITE = {0.86F, 0.93F, 1F}, ICE = {0.42F, 0.66F, 1F}, JADE = {0.25F, 0.95F, 0.62F}, LEAF = {0.45F, 0.9F, 0.35F}, FALL = {1F, 0.46F, 0.12F}, STEAM = {0.8F, 0.74F, 0.62F};
    /** What the sky hangs about, and how far off. */
    private static final Vec3 SKY = new Vec3(0, 0, -20);
    private static final double FAR = 120;

    private static int at(String beat) { return DeathScene.at(beat); }

    private static float ramp(float t, float a, float b) { return DeathScene.ramp(t, a, b); }

    private static float rnd(int i, int k) { return ColiseumCrowdRenderer.rnd(i * 31 + 7, k + 40); }

    private static void thing(TaleFx.Frame f, String mesh, Matrix4f m, float alpha) { if (alpha > 0.01F) f.things().add(new TaleFx.Thing("finale_" + mesh, m, alpha)); }

    private static Matrix4f to(Vec3 p) { return new Matrix4f().translation((float) p.x, (float) p.y, (float) p.z); }

    /** His throne where it stands, for as long as there is a coliseum: {@code foot} the middle of the foot of its seat. */
    public static final Vec3 THRONE = new Vec3(0, 10, -46.5);

    public static TaleFx.Frame at(BossState s, float t, Hold his) {
        TaleFx.Frame f = new TaleFx.Frame(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        behind(f, s, t);
        steps(f, s, t);
        steam(f, s, t);
        sky(f, s, t);
        switch (s) {
            case P5_FALL -> fall(f, t);
            case P5_YOU -> prophecy(f, t);
            case P5_GOODBYE -> key(f, t, his);
            case P5_LOOSE -> snow(f, s, t);
            case P5_THRONE -> {
                snow(f, s, t);
                serpents(f, s, t);
                year(f, t);
            }
            default -> marigolds(f, t, his);
        }
        field(f, s, t);
        return f;
    }

    // ------------------------------------------------------------------ the sand

    /** What he stood on, where it came off him; and the way he came from there. */
    private static void behind(TaleFx.Frame f, BossState s, float t) {
        if (DeathScene.passed(DeathScene.END, s, t)) return;
        boolean first = s == BossState.P5_FALL;
        float land = at("land"), d = first ? t - land : 1000;
        if (d < 0) return;
        double z = first ? DeathScene.stand(s, t).z : DeathScene.END.z, from = DeathScene.stand(BossState.P5_FALL, land).z, mid = DeathScene.stand(BossState.P5_FALL, at("slid") + 4).z, x = DeathScene.X;
        double k = Math.max(0.02, (from - Math.max(z, mid)) / 4);
        thing(f, "end_smear", to(new Vec3(x, 0.018, from)).scale(1.25F, 1, (float) k), 1);
        if (z < mid - 0.05) thing(f, "end_smear", to(new Vec3(x + 0.12, 0.026, mid + 0.3)).rotateY(0.035F).scale(0.95F, 1, (float) ((mid + 0.3 - z) / 4)), 1);
        float pool = first ? 0.55F * ramp(t, at("gave"), at("fall_end") + 60) : s == BossState.P5_YOU ? 0.40F + 0.10F * t / 150 : s == BossState.P5_GOODBYE ? 0.5F + 0.32F * ramp(t, 0, 700) : 0.82F;
        if (pool > 0.02F) thing(f, "end_pool", to(new Vec3(x, 0.034, DeathScene.END.z + 0.2)).scale(pool), 1);
        for (int g = -1; g <= 1; g += 2) {
            float q = Mth.clamp(d / (g > 0 ? 15 : 19), 0, 1);
            Vec3 a = new Vec3(x + 0.55 * g, 0.5, from + 1.1), b = new Vec3(x + (g > 0 ? 1.7 : -1.25), 0, from + (g > 0 ? 2.1 : 0.9));
            Vec3 p = a.lerp(b, q).add(0, 1.5 * 4 * q * (1 - q) * (1 - 0.3 * q), 0);
            Matrix4f m = to(p).rotateY(g * (0.7F + 2.2F * q)).translate(0, 0.28F, 0).rotateX((1 - q) * -5.2F).rotateZ(g * (1 - q) * 3F + (g > 0 ? 1.5708F * q : 0)).translate(0, -0.28F, 0).scale(DeathScene.GREAT);
            thing(f, "end_leg", m, 1);
        }
    }

    private static void fall(TaleFx.Frame f, float t) {
        // the last blow: white, and out of it
        Vec3 c = DeathScene.stand(BossState.P5_FALL, t).add(0, 2.4, 0.4);
        TaleFx.glow(f, c, 3.4 - t * 0.12, WARM, Math.max(0, 0.95F - t / 10));
        TaleFx.glow(f, c, 7, GILT, Math.max(0, 0.5F - t / 18));
        // what was in him to stand up with: gold, going back up where it came from
        float d = t - at("slid") + 24;
        if (d > 0 && d < 90) for (int i = 0; i < 90; i++) {
            float k = (d - 30 * rnd(i, 1)) / (26 + 26 * rnd(i, 2));
            if (k <= 0 || k >= 1) continue;
            double a = rnd(i, 3) * 6.283 + k * 2.4, r = 0.8 + 1.4 * rnd(i, 4);
            Vec3 him = DeathScene.stand(BossState.P5_FALL, t);
            TaleFx.glow(f, him.add(Math.cos(a) * r, 0.4 + 5.5 * k * k + rnd(i, 5), Math.sin(a) * r), 0.05 + 0.08 * rnd(i, 6), i % 3 == 0 ? JADE : GILT, 0.8F * Mth.sin(k * Mth.PI));
        }
    }

    // ------------------------------------------------------------------ who you are

    /** Four hard cuts on one drum: him of the stone, you, him, you. */
    public static final int CUT = 4;

    public static boolean warrior(BossState s, float t) { return s == BossState.P5_YOU && t >= at("flash") && t < at("wide") && (int) ((t - at("flash")) / CUT) % 2 == 0; }

    private static void prophecy(TaleFx.Frame f, float t) {
        if (!warrior(BossState.P5_YOU, t)) return;
        Vec3 you = DeathScene.you(BossState.P5_YOU, t).at();
        float slide = t * 0.35F;
        f.back().add(new TaleFx.Bank((float) you.x, -0.5F, (float) you.z + 7, 0, 34, 13, slide, 0.95F, 1));
        f.back().add(new TaleFx.Bank((float) you.x + 4, -0.5F, (float) you.z + 4.5F, 0, 26, 8, 13 - slide, 0.8F, 1));
        thing(f, "tale_warrior", to(you).rotateY(Mth.PI).scale(0.80F), 1);       // (your height: the cut goes from one to the other)
        f.front().add(new TaleFx.Bank((float) you.x - 2, -0.6F, (float) you.z - 0.9F, 0, 14, 1.9F, 5 + slide, 0.7F, 1));
        TaleFx.glow(f, you.add(0.5, 3.4, 2.4), 3.2, GILT, 0.30F);
    }

    // ------------------------------------------------------------------ the key

    private static void key(TaleFx.Frame f, float t, Hold his) {
        float out = ramp(t, at("keyout") + 6, at("keyout") + 12), over = ramp(t, at("given") - 6, at("given") + 6), gone = ramp(t, at("scratch") + 30, at("scratch") + 36);
        if (out <= 0 || gone >= 1) return;
        Vec3 from = his.left != null ? his.left : DeathScene.END.add(1, 0.7, 0.9), to = DeathScene.hand(DeathScene.you(BossState.P5_GOODBYE, t), true), p = from.lerp(to, over).add(-0.18 * over, -0.02 - 0.12 * over, 0.46 + 0.10 * over);          // (hung off the fist, on the side it is seen from)
        float swing = 0.14F * Mth.sin(t * 0.31F) * (1 - 0.6F * over);
        thing(f, "end_key", to(p).rotateY(0.45F).rotateZ(0.25F + swing).scale(0.42F * out * (1 - gone)), 1);
        float ting = t - at("keyout") - 12;
        if (ting > 0 && ting < 9) TaleFx.glow(f, p.add(0.06, 0.1, 0.06), 0.34, WHITE, 0.9F * (1 - ting / 9));
    }

    // ------------------------------------------------------------------ the steps, and the throne

    private static void steps(TaleFx.Frame f, BossState s, float t) {
        if (DeathScene.risen(0, s, t) <= 0) return;
        for (int i = 0; i < DeathScene.STEPS; i++) {
            float k = DeathScene.risen(i, s, t);
            if (k <= 0) continue;
            float e = 1 - (1 - k) * (1 - k);
            Vec3 p = DeathScene.step(i).add(0, -1.7 * (1 - e) + 0.10 * Math.sin(Math.PI * Math.min(1, k * 1.2)), 0);
            thing(f, "end_step", to(p).scale(1.16F, 1, 1), ramp(k, 0, 0.35F));
            if (k < 1) for (int g = -1; g <= 1; g += 2) TaleFx.glow(f, p.add(1.8 * g, 0.1, 0.5), 0.6, GILT, 0.5F * (1 - k));
        }
        float k = DeathScene.risen(DeathScene.STEPS - 1, s, t);
        thing(f, "end_landing", to(new Vec3(0, 10.0 - 1.7 * (1 - k), -45.42)).scale(1, 1, 0.98F), ramp(k, 0, 0.35F));
    }

    /** It is warm: off the seat, slowly. */
    private static void steam(TaleFx.Frame f, BossState s, float t) {
        float much = DeathScene.steam(s, t);
        if (much <= 0.01F || DeathScene.still(s, t)) return;
        for (int i = 0; i < 14; i++) {
            float k = ((t + i * 37) % 70) / 70;
            double a = i * 2.4 + k * 1.5;
            TaleFx.glow(f, THRONE.add(Math.cos(a) * (0.7 + 0.5 * k), 1.2 + 3.6 * k, 0.35 + Math.sin(a) * 0.3), 0.35 + 0.75 * k, STEAM, 0.16F * much * Mth.sin(k * Mth.PI));
        }
    }

    // ------------------------------------------------------------------ the sky

    private static void orb(TaleFx.Frame f, String mesh, DeathScene.Orb o, double far) {
        if (o.alpha() < 0.02F) return;
        Vec3 p = SKY.add(o.way().scale(far));
        thing(f, mesh, facing(p, o.size() * far / 100 / 16), o.alpha());
    }

    /** At {@code p}, its front to the middle of the bowl. */
    private static Matrix4f facing(Vec3 p, double scale) {
        Vec3 n = SKY.subtract(p).normalize(), r = new Vec3(0, 1, 0).cross(n).normalize(), u = n.cross(r);
        return new Matrix4f((float) r.x, (float) r.y, (float) r.z, 0, (float) u.x, (float) u.y, (float) u.z, 0, (float) n.x, (float) n.y, (float) n.z, 0, (float) p.x, (float) p.y, (float) p.z, 1).scale((float) scale);
    }

    private static void sky(TaleFx.Frame f, BossState s, float t) {
        DeathScene.Orb sun = DeathScene.sun(s, t), moon = DeathScene.moon(s, t);
        float dark = DeathScene.year(s, t).dusk();
        orb(f, "end_sun", sun, FAR);
        orb(f, "end_moon", moon, FAR - 3);
        Vec3 p = SKY.add(sun.way().scale(FAR - 1));
        double r = sun.size() * FAR / 100;
        TaleFx.glow(f, p, r * 1.1, GILT, 0.42F * sun.alpha() * (1 - dark));
        if (s == BossState.P5_FAREWELL || s == BossState.P5_THRONE && t > at("dawn") - 30) {
            // the morning, in long shafts through the east of the stands
            float much = s == BossState.P5_FAREWELL ? 1 : ramp(t, at("dawn") - 30, at("dawn") + 30);
            TaleFx.glow(f, p, r * 2.6, WARM, 0.20F * much);
            for (int i = 0; i < 7; i++) {
                double y = 7 + 4.4 * i + Math.sin(t * 0.004 + i) * 0.6, w = 0.9 + 0.7 * (i * 5 % 3);
                Vec3 a = new Vec3(-60, y + 17, -58 + i * 3), b = new Vec3(26 + i * 2, y - 17 + i, -12 + i * 4.5);
                TaleFx.quad(f, a.add(0, w, 0), a.add(0, -w, 0), b.add(0, -w * 2.6, 0), b.add(0, w * 2.6, 0), WARM, 0.05F * much, 0);
            }
        }
        if (s != BossState.P5_THRONE) return;
        // where they meet: a ring of fire round the moon, and theirs round that
        float met = ramp(t, at("eclipse") - 5, at("eclipse") + 3) * (1 - ramp(t, at("break"), at("break") + 12));
        if (met > 0) {
            Vec3 c = SKY.add(moon.way().scale(FAR - 4));
            Matrix4f m = facing(c, 1);
            TaleFx.glow(f, c, 26, GILT, 0.34F * met);
            TaleFx.glow(f, c, 13, WARM, 0.5F * met);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18 + t * 0.003, w = 0.06, out = 17 + 7 * rnd(i, 9) + 2 * Math.sin(t * 0.11 + i);
                TaleFx.quad(f, spot(m, a - w, 8.4), spot(m, a + w, 8.4), spot(m, a + 0.01, out), spot(m, a - 0.01, out), i % 2 == 0 ? WARM : GILT, 0.6F * met, 0);
            }
        }
        float ring = ramp(t, at("ring") + 6, at("lifts") - 4) * (1 - ramp(t, at("break") - 2, at("break") + 5));
        if (ring > 0) {
            double[] h = DeathScene.halo(t);
            Vec3 c = new Vec3(h[0], h[1], h[2]);
            Matrix4f m = t < at("lifts") ? to(c) : facing(c, 1);
            double wide = t < at("lifts") ? 0.7 : 0.7 + 1.1 * ramp(t, at("lifts"), at("eclipse"));
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI / 36, e = a + Math.PI / 36;
                float[] col = i % 36 < 18 ? GILT : JADE;
                float a0 = (0.65F + 0.35F * Mth.sin((float) (a * 3 - t * 0.9))) * ring;
                TaleFx.quad(f, spot(m, a, h[3]), spot(m, e, h[3]), spot(m, e, h[3] + wide), spot(m, a, h[3] + wide), col, a0, 0);
                TaleFx.quad(f, spot(m, a, h[3]), spot(m, e, h[3]), spot(m, e, h[3] - wide), spot(m, a, h[3] - wide), WARM, a0, 0);
            }
        }
    }

    private static Vec3 spot(Matrix4f m, double a, double r) {
        org.joml.Vector3f v = m.transformPosition(new org.joml.Vector3f((float) (Math.cos(a) * r), (float) (Math.sin(a) * r), 0));
        return new Vec3(v.x, v.y, v.z);
    }

    // ------------------------------------------------------------------ the seasons

    /** The snow's clock: it hangs in the air while you sit down. */
    private static float clock(BossState s, float t) { return DeathScene.loose(s, t) + (s == BossState.P5_THRONE ? Math.max(0, t - at("dive1")) : 0); }

    private static void snow(TaleFx.Frame f, BossState s, float t) {
        float c = clock(s, t) - at("snow") + 14, there = ramp(c, 0, 26) * (s == BossState.P5_THRONE ? 1 - ramp(t, at("break"), at("break") + 16) : 1);
        if (there <= 0) return;
        float split = s == BossState.P5_THRONE ? ramp(t, at("split"), at("split") + 10) : 0;
        for (int i = 0; i < 900; i++) {
            double x = (rnd(i, 1) - 0.5) * 64, z = -52 + 62 * rnd(i, 2), v = 0.05 + 0.05 * rnd(i, 3), y = Mth.positiveModulo(26 * rnd(i, 4) - c * v, 26);
            float a = there * 0.85F * (x < 0 ? 1 - split : 1);
            if (a < 0.02F) continue;
            Vec3 p = new Vec3(x + 0.6 * Math.sin(c * 0.05 + i), y, z + 0.4 * Math.cos(c * 0.04 + i * 2));
            double r = 0.05 + 0.05 * rnd(i, 5), q = c * 0.06 + i;
            Vec3 u = new Vec3(Math.cos(q), 0.3, Math.sin(q)).scale(r), w = new Vec3(-Math.sin(q) * 0.3, 1, Math.cos(q) * 0.3).scale(r);
            TaleFx.quad(f, p.add(u), p.add(w), p.subtract(u), p.subtract(w), WHITE, a, a);
        }
        // heat, on the other side of the throne: seeds of light going up
        if (split > 0) for (int i = 0; i < 160; i++) {
            float k = ((t + 60 * rnd(i, 6)) % 60) / 60;
            Vec3 p = new Vec3(-1.5 - 27 * rnd(i, 7), 0.2 + 7 * k, -46 + 44 * rnd(i, 8));
            TaleFx.glow(f, p, 0.06 + 0.06 * rnd(i, 9), i % 4 == 0 ? LEAF : GILT, 0.8F * split * there * Mth.sin(k * Mth.PI));
        }
    }

    /** Flowers and snow on the sand: where the season is that they belong to. */
    private static void field(TaleFx.Frame f, BossState s, float t) {
        if (s.ordinal() < BossState.P5_LOOSE.ordinal()) return;
        float now = clock(s, t), white = s == BossState.P5_LOOSE || s == BossState.P5_THRONE ? ramp(now, at("snow") + 20, at("snow") + 150) : 0;
        for (int i = 0; i < 190; i++) {
            double a = i * 2.39996, r = 2.7 * Math.sqrt(i + 0.8);
            Vec3 p = new Vec3(Math.cos(a) * r * 1.12, 0, -17 + Math.sin(a) * r * 0.78);
            if (Math.pow(p.x / 55, 2) + Math.pow(p.z / 39, 2) > 1 || Math.abs(p.x) < 3.6 && p.z < -21.5 || p.distanceTo(DeathScene.END) < 3.3 || stage(p)) continue;
            double off = Math.hypot(p.x, p.z - DeathScene.SEAT.z);
            float up = bloom(s, t, p.x, off, i);
            if (up > 0.02F) thing(f, "end_flowers_" + i % 3, to(p).rotateY(i * 1.3F).scale(0.85F + 0.35F * rnd(i, 14), up * (0.8F + 0.5F * rnd(i, 15)), 0.85F + 0.35F * rnd(i, 14)), 1);
            float lies = white * (0.7F + 0.5F * rnd(i, 16)) * (s == BossState.P5_THRONE ? (1 - ramp(t, at("split"), at("split") + 14) * (p.x < 0 ? 1 : 0)) * (DeathScene.wave(s, t) > off ? 0 : 1) : 1);
            if (lies > 0.05F) thing(f, "end_drift", to(p.add(0, 0.02 + 0.0007 * i, 0)).rotateY(i * 0.9F).scale(1.15F * lies, 1, 1.15F * lies), 1);
        }
    }

    /** The band's stage is not sand. */
    private static boolean stage(Vec3 p) { return Math.pow(p.x / 22, 2) + Math.pow((p.z + 42) / 17, 2) < 1; }

    private static float bloom(BossState s, float t, double x, double off, int i) {
        if (s == BossState.P5_FAREWELL) return 1;
        if (s == BossState.P5_LOOSE) {
            // they come up, and rot, and come up
            float c = t - at("lurch") - 20 * rnd(i, 17);
            return c < 0 || i % 2 == 0 ? 0 : Math.max(0, Mth.sin(c * 0.075F)) * 0.9F * (1 - ramp(t, at("snow") + 70, at("snow") + 120));
        }
        float half = x < 0 ? ramp(t, at("split") + (float) off * 0.35F, at("split") + (float) off * 0.35F + 12) : 0, wave = DeathScene.wave(s, t) - (float) off;
        float e = Mth.clamp(wave / 14, 0, 1);
        return Math.max(half, e * (1 + 0.25F * Mth.sin(e * Mth.PI)));
    }

    /** It breaks: a winter, a spring, a summer and an autumn, one behind the other, out from the throne and over everybody. */
    private static void year(TaleFx.Frame f, float t) {
        float w = DeathScene.wave(BossState.P5_THRONE, t);
        if (w < 0 || w > 150) return;
        float[][] four = {ICE, LEAF, GILT, FALL};
        for (int k = 0; k < 4; k++) {
            double r = w - k * 7;
            if (r < 1) continue;
            float a = 0.85F * (1 - ramp(w, 70, 140));
            for (int i = 0; i < 64; i++) {
                double q = i * Math.PI / 32, e = q + Math.PI / 32, y = 0.1 + Math.max(0, 9 - r * 0.42), high = 3.4 + Math.min(8, r * 0.12) + 1.2 * Math.sin(i * 1.9 + t * 0.2);
                Vec3 p = DeathScene.SEAT.add(Math.cos(q) * r, 0, Math.sin(q) * r), n = DeathScene.SEAT.add(Math.cos(e) * r, 0, Math.sin(e) * r);
                Vec3 a0 = new Vec3(p.x, y, p.z), b0 = new Vec3(n.x, y, n.z);
                TaleFx.quad(f, a0, b0, b0.add(0, high, 0), a0.add(0, high, 0), four[k], a, 0);
            }
        }
        for (int i = 0; i < 420; i++) {
            // what it carries: flakes on the first of it, petals on the rest
            double lag = 28 * rnd(i, 18), r = w - lag, a = rnd(i, 19) * 6.283;
            if (r < 2) continue;
            Vec3 p = DeathScene.SEAT.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            p = new Vec3(p.x, Math.max(0.2, 9 - r * 0.42) + 1 + 4.5 * rnd(i, 20) + Math.sin(t * 0.2 + i) * 0.6, p.z);
            if (lag < 7) TaleFx.glow(f, p, 0.14, WHITE, 0.8F);
            else petal(f, i, p, t * 0.3F + i, t * 0.23F + i * 2, 1.25F);
        }
    }

    private static void petal(TaleFx.Frame f, int i, Vec3 p, float spin, float tip, float size) { thing(f, "end_petal_" + (i % 7 == 0 ? 2 : i % 2), to(p).rotateY(spin).rotateX(tip).scale(size), 1); }

    // ------------------------------------------------------------------ his serpents

    /** The light they turn into, one of gold and one of jade. */
    private static void serpents(TaleFx.Frame f, BossState s, float t) {
        float light = DeathScene.light(s, t);
        if (light <= 0 || t >= at("lifts") + 2) return;
        for (int k = 0; k < 2; k++) for (double u = 0; u < Math.PI * DeathScene.RING; u += 0.8) {
            Vec3 p = DeathScene.serpent(k, s, t, u);
            TaleFx.glow(f, p, 1.25, k == 0 ? GILT : JADE, 0.42F * light);
            TaleFx.glow(f, p, 0.6, WARM, 0.5F * light);
        }
    }

    // ------------------------------------------------------------------ farewell

    /** The body he left the flowers in: how it leans once his hand is down (tools/gen_boss_anims.py: p5_farewell). */
    private static Matrix4f body() {
        double x = Math.toRadians(20.5), z = Math.toRadians(-6), low = 1e9;
        Matrix4f turn = new Matrix4f().rotateZ((float) z).rotateX((float) x);
        for (int c = 0; c < 8; c++) low = Math.min(low, turn.transformPosition(new org.joml.Vector3f((c & 1) * 16 - 8, (c & 2) * 10 + 4, (c & 4) * 4 - 8)).y);
        return to(DeathScene.END.add(0, 0.10, 0)).scale(DeathScene.HIS / 16).translate(0, (float) -low, 0).mul(turn);
    }

    /** Petal {@code i}'s place on him, and when it is its turn (0 his hand .. 1 the far foot of him). */
    private static Vec3 skin(int i, Matrix4f body, Vec3 hand, float[] turn) {
        float a = rnd(i, 21), b = rnd(i, 22), pick = rnd(i, 23);
        org.joml.Vector3f shoulder = body.transformPosition(new org.joml.Vector3f(-10, 11, 0));
        if (pick < 0.2F) {
            float k = rnd(i, 24);                           // up the arm of the hand that fell
            turn[0] = 0.32F * k;
            Vec3 p = hand.lerp(new Vec3(shoulder.x, shoulder.y, shoulder.z), k);
            return p.add((a - 0.5) * 0.5, (b - 0.5) * 0.5, (rnd(i, 25) - 0.5) * 0.5);
        }
        float x = a * 16 - 8, y = b * 20 + 4, w = a * 16 - 8;
        int side = (int) (rnd(i, 26) * 5.6F);
        org.joml.Vector3f p = side == 0 || side == 5 ? new org.joml.Vector3f(x, y, -8.2F) : side == 1 ? new org.joml.Vector3f(x, y, 8.2F) : side == 2 ? new org.joml.Vector3f(-8.2F, y, w) : side == 3 ? new org.joml.Vector3f(8.2F, y, w) : new org.joml.Vector3f(x, 24.2F, b * 16 - 8);
        turn[0] = 0.28F + 0.72F * Mth.clamp((float) Math.sqrt((p.x + 10) * (p.x + 10) + (p.y - 11) * (p.y - 11) + p.z * p.z * 0.5F) / 25, 0, 1);
        body.transformPosition(p);
        return new Vec3(p.x, p.y, p.z);
    }

    private static void marigolds(TaleFx.Frame f, float t, Hold his) {
        // a few, always, on the air of it
        for (int i = 0; i < 70; i++) {
            double c = t * (0.03 + 0.02 * rnd(i, 31)), y = Mth.positiveModulo(16 * rnd(i, 32) - c, 16);
            petal(f, i, new Vec3(-24 + 48 * rnd(i, 33) + Math.sin(t * 0.03 + i), y, -44 + 40 * rnd(i, 34)), t * 0.05F + i, t * 0.06F + i, 0.7F);
        }
        float grown = DeathScene.flowers(BossState.P5_FAREWELL, t), taken = DeathScene.taken(BossState.P5_FAREWELL, t);
        if (grown > 0) {
            Matrix4f body = body();
            Vec3 hand = his.right != null && !DeathScene.gone(BossState.P5_FAREWELL, t) ? his.right : new Vec3(DeathScene.X + 1.55, 0.55, DeathScene.END.z - 0.5);
            float[] turn = new float[1];
            float from = at("word") + 40, over = at("gone") - from;
            for (int i = 0; i < 1500; i++) {
                Vec3 p = skin(i, body, hand, turn);
                if (grown < turn[0]) continue;
                float flown = t - (from + turn[0] * over * 0.88F + 6 * rnd(i, 27));          // since the wind had it
                float spin = i * 1.7F, tip = i * 0.9F, size = 0.95F + 0.5F * rnd(i, 28);
                if (flown > 0) {
                    if (flown > 120) continue;
                    float k = flown / 20;
                    double push = 0.9 * k * k / (1 + 0.32 * k), wind = Math.sin(flown * 0.09 + i) * 0.45 * Math.min(1, k);
                    // up, round once, and away over the steps to you
                    p = p.add(push * (0.55 + 0.35 * rnd(i, 29)) + wind, 0.55 * k + 0.34 * k * k / (1 + 0.1 * k) * (0.5 + rnd(i, 30)), -push * (1.35 + 0.8 * rnd(i, 35)) + wind * 0.6);
                    spin += flown * (0.12F + 0.2F * rnd(i, 36));
                    tip += flown * (0.10F + 0.2F * rnd(i, 37));
                    size *= 1 - ramp(flown, 80, 120);
                }
                petal(f, i, p, spin, tip, size);
            }
        }
        if (t >= at("word") + 50) {
            // it was in his hand; it comes down where he was
            float d = t - at("gone") + 40, k = Mth.clamp(d / 34, 0, 1), sway = (1 - k) * Mth.sin(d * 0.24F);
            Vec3 p = DeathScene.COUPON.add(0.5 * sway, 0.75 * (1 - k), 0);
            if (d > 0) thing(f, "end_coupon", to(p).rotateY(0.10F + 0.5F * sway).rotateX(-1.5708F + 0.12F + 0.35F * sway).scale(0.155F), 1);
        }
    }

    // ------------------------------------------------------------------ in the game

    @Nullable private static net.minecraft.client.resources.sounds.SoundInstance farewell;

    /** His last song, once, everywhere, from its first note on his last scene's first tick; the credits go on with it. */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        PaponBossEntity b = boss();
        if (b == null || b.getBossState() != BossState.P5_FAREWELL) { if (b != null) farewell = null; return; }
        if (farewell != null || b.ticksInState() > 20) return;
        farewell = new net.minecraft.client.resources.sounds.SimpleSoundInstance(PaponMod.id("music.amor_eterno.a"), net.minecraft.sounds.SoundSource.RECORDS, 1, 1, net.minecraft.util.RandomSource.create(), false, 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(farewell);
    }

    /** Seconds into his last song, or -1. */
    static float song(float partial) {
        PaponBossEntity b = boss();
        return b == null || b.getBossState() != BossState.P5_FAREWELL ? -1 : (b.ticksInState() + partial) / 20F;
    }

    /** Him, in scene 7, in his bowl, for whoever is there. */
    @Nullable
    public static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(100), b -> b.inColiseum() && DeathScene.on(b.getBossState())).stream().findFirst().orElse(null);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;          // (over the flags on the stands: they are block entities)
        PaponBossEntity b = boss();
        if (b == null) return;
        BossState s = b.getBossState();
        float t = b.ticksInState() + event.getPartialTick();
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        TaleFx.Frame f = at(s, t, new Hold(in(b, "hand_r", bowl), in(b, "hand_l", bowl)));
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(Math.max(start, 600F));           // (the sun is a hundred blocks off)
        RenderSystem.setShaderFogEnd(Math.max(end, 900F));
        try {
            TaleFx.draw(f, event.getPoseStack().last().pose(), cam);
            SkySerpentRenderer.end(s, t, event.getPoseStack(), cam);
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        } finally {
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
        }
    }

    @Nullable
    private static Vec3 in(PaponBossEntity b, String bone, Vec3 bowl) {
        Vec3 p = BossRenderer.bonePos(b, bone);
        return p == null ? null : p.subtract(bowl);
    }
}
