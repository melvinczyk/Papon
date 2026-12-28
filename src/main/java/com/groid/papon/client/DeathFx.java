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
 * What can be seen of scene 7 (boss/DeathScene) but the people in it: what is behind him on the sand, his serpents'
 * light, the steps, snow and flowers, the sun and the moon and what they do over the throne, the year going out from it, and him, turned to marigolds; and what they lie on: a coupon, and two keys. A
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
        TaleFx.Frame f = new TaleFx.Frame();
        if (DeathScene.warrior(s, t)) return f;                           // (there is nothing there but what he sees: DeathAir.smoke)
        blood(f, s, t);
        steps(f, s, t);
        steam(f, s, t);
        sky(f, s, t);
        switch (s) {
            case P5_FALL -> fall(f, t);
            case P5_FAREWELL -> marigolds(f, t, his);
            default -> {}
        }
        // nobody keeps it warm: it freezes over; and it is warm again under you
        float ice = s == BossState.P5_LOOSE ? ramp(t, at("frost") - 6, at("frost") + 30) : s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn"), at("dawn") + 24) : 0;
        if (ice > 0) thing(f, "end_frost", to(THRONE).scale(1.008F, 1.004F, 1.008F), ice);
        cracks(f, s, t);
        if (s == BossState.P5_LOOSE) torn(f, t);
        if (s == BossState.P5_THRONE) storm(f, s, t);
        light(f, s, t);
        return f;
    }

    // ------------------------------------------------------------------ what he leaves on the sand: from the blow to the last word, in every shot of it

    private static void blood(TaleFx.Frame f, BossState s, float t) {
        float now = t;
        for (BossState q = s; q != BossState.P5_FALL; ) now += DeathScene.length(q = BossState.values()[q.ordinal() - 1]);
        // he has said all he has to say: it opens, from him all the way back to where he was hit
        float open = s == BossState.P5_FAREWELL ? t - at("turns") - 14 : -1;
        int i = 0;
        for (DeathScene.Mark m : DeathScene.marks()) {
            i++;
            float k = m.grows() <= 0 ? 1 : (now - m.from()) / m.grows();
            if (k <= 0) continue;
            float size = 2 * m.size() * Mth.lerp(1 - (1 - Math.min(1, k)) * (1 - Math.min(1, k)), m.grows() > 20 ? 0.45F : 0.8F, 1);
            float far = (float) Math.hypot(m.x() - DeathScene.END.x, m.z() - DeathScene.END.z), turned = ramp(open, far * 7, far * 7 + 16);
            Matrix4f at = to(new Vec3(m.x(), 0.020 + 0.0022 * i, m.z())).rotateY(m.turn()).scale(size, 1, size);
            if (turned < 1) thing(f, "end_stain_" + m.mesh(), at, 1);
            if (turned > 0) thing(f, "end_bloom_" + m.mesh(), new Matrix4f(at).translate(0, 0.018F, 0).scale(0.6F + 0.44F * turned), 1);
            if (turned > 0) for (int j = 0; j < 5; j++) {
                double a = j * 2.4 + i, r = (0.25 + 0.75 * rnd(j, i)) * (m.grows() > 20 ? 1.5 : 0.8);
                float up = ramp(open, far * 7 + 6 + j * 4, far * 7 + 24 + j * 4);
                if (up > 0.02F && Math.hypot((m.x() + Math.cos(a) * r - DeathScene.COUPON.x) / 1.35, m.z() + Math.sin(a) * r - DeathScene.COUPON.z) > 1.35) thing(f, "end_flowers_" + (i + j) % 3, to(new Vec3(m.x() + Math.cos(a) * r, 0.02, m.z() + Math.sin(a) * r)).rotateY(j * 1.3F).scale(0.75F * up), 1);
            }
        }
        for (int k = 0; k < 3; k++) {
            if (open >= 0 && k == 2 && open > 120 || open > 180) continue;
            double[] q = DeathScene.piece(k, s, t);
            float high = k == 2 ? 3 : 4;
            thing(f, k == 2 ? "end_hand" : "end_leg", to(new Vec3(q[0], q[1], q[2])).rotateY((float) Math.toRadians(q[4])).rotateX((float) Math.toRadians(q[3])).rotateZ((float) Math.toRadians(q[5]))
                    .scale(k == 2 ? 1.9F : 2.1F).translate(0, -high / 32, 0).scale(open < 0 ? 1 : 1 - ramp(open, k == 2 ? 60 : 110, k == 2 ? 118 : 178)), 1);
        }
    }

    private static void fall(TaleFx.Frame f, float t) {
        // the last blow: white, and out of it
        Vec3 c = DeathScene.stand(BossState.P5_FALL, t).add(0, 2.2, 1.0);
        TaleFx.glow(f, c, 3.0 - t * 0.12, WARM, Math.max(0, 0.9F - t / 7));
        TaleFx.glow(f, c, 6, GILT, Math.max(0, 0.4F - t / 14));
        // what was in him to stand up with: gold, going back up where it came from
        float d = t - at("land") - 4;
        if (d > 0 && d < 90) for (int i = 0; i < 60; i++) {
            float k = (d - 30 * rnd(i, 1)) / (26 + 26 * rnd(i, 2));
            if (k <= 0 || k >= 1) continue;
            double a = rnd(i, 3) * 6.283 + k * 2.4, r = 0.8 + 1.4 * rnd(i, 4);
            Vec3 him = DeathScene.stand(BossState.P5_FALL, t);
            TaleFx.glow(f, him.add(Math.cos(a) * r, 0.4 + 5.5 * k * k + rnd(i, 5), Math.sin(a) * r), 0.05 + 0.07 * rnd(i, 6), i % 3 == 0 ? JADE : GILT, 0.7F * Mth.sin(k * Mth.PI));
        }
    }

    // ------------------------------------------------------------------ the steps, and the throne

    private static void steps(TaleFx.Frame f, BossState s, float t) {
        if (DeathScene.risen(0, s, t) <= 0) return;
        for (int i = 0; i < DeathScene.STEPS; i++) {
            float k = DeathScene.risen(i, s, t);
            if (k <= 0) continue;
            float e = 1 - (1 - k) * (1 - k);
            Vec3 p = DeathScene.step(i).add(0, -1.7 * (1 - e) + 0.10 * Math.sin(Math.PI * Math.min(1, k * 1.2)), 0);
            thing(f, "end_step", to(p).scale(1, 1, (float) (DeathScene.TREAD * 16 / 18)), ramp(k, 0, 0.35F));          // (one stair: each ends where the next begins)
            if (k < 1) for (int g = -1; g <= 1; g += 2) TaleFx.glow(f, p.add(1.8 * g, 0.1, 0.5), 0.6, GILT, 0.5F * (1 - k));
        }
        float k = DeathScene.risen(DeathScene.STEPS - 1, s, t);
        thing(f, "end_landing", to(new Vec3(0, 10.0 - 1.7 * (1 - k), -45.91)).scale(1, 1, 0.98F), ramp(k, 0, 0.35F));
    }

    /** It is warm: off the seat, slowly. */
    private static void steam(TaleFx.Frame f, BossState s, float t) {
        float much = DeathScene.steam(s, t);
        if (much <= 0.01F || DeathScene.still(s, t) || s == BossState.P5_THRONE && t < at("dawn")) return;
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
    }

    // ------------------------------------------------------------------ the morning, and his serpents into it

    private static void light(TaleFx.Frame f, BossState s, float t) {
        float light = DeathScene.light(s, t);
        if (light > 0) for (int k = 0; k < 2; k++) for (double u = 0; u < 210; u += 5) {
            Vec3 p = DeathScene.serpent(k, s, Math.min(t, at("dawn") + 6), u);
            TaleFx.glow(f, p, 5, k == 0 ? GILT : JADE, 0.34F * light);
            TaleFx.glow(f, p, 2.4, WARM, 0.5F * light);
        }
        if (s != BossState.P5_THRONE) return;
        // you sat down: out of the seat, over the sand and all of them, and it hangs where it was as everything stops
        float p = DeathScene.pulse(s, t);
        if (p > 0) {
            ring(f, p, 1.2F + p * 0.05F, WHITE, 0.55F * (1 - ramp(p, 30, 75)));
            ring(f, p * 0.93F, 0.8F + p * 0.03F, ICE, 0.35F * (1 - ramp(p, 30, 75)));
            TaleFx.glow(f, DeathScene.SEAT, 7, WHITE, 0.8F * (1 - ramp(t, at("pulse") + 1, at("pulse") + 12)));
        }
        // they come down on you, and the morning goes out from there: over the steps, his band, him, the stands
        float hit = t - at("dawn");
        if (hit > -4) for (int i = 0; i < 3; i++) TaleFx.glow(f, DeathScene.SEAT.add(0, 0.6, 0.4), 4 + 5 * i + Math.max(0, hit) * 0.25, i == 0 ? WHITE : WARM, 0.85F * ramp(hit, -4, 1) * (1 - ramp(hit, 4 + 6 * i, 26 + 10 * i)));
        float w = DeathScene.wave(s, t);
        if (w < 1 || w > 170) return;
        float a = 0.62F * (1 - ramp(w, 90, 160));
        ring(f, w, 5 + Math.min(9, w * 0.14F), GILT, a);
        ring(f, Math.max(0.5F, w - 1.6F), 2.6F + Math.min(6, w * 0.09F), WARM, a * 0.8F);
        ring(f, Math.max(0.4F, w - 4.5F), 1.2F, LEAF, a * 0.4F);
    }

    // ------------------------------------------------------------------ the bowl, coming apart

    private static final int CRACKS = 15, LINKS = 11;
    @Nullable private static Vec3[][] cracks;

    /** Out from under him to the walls, every way there is. */
    private static Vec3[][] cracked() {
        if (cracks != null) return cracks;
        Vec3[][] l = new Vec3[CRACKS][LINKS + 1];
        for (int i = 0; i < CRACKS; i++) {
            double a = i * 0.419 + 0.25 * rnd(i, 61), r = 2.6 + 2.5 * rnd(i, 62);
            Vec3 p = DeathScene.END.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            for (int j = 0; j <= LINKS; j++) {
                l[i][j] = p;
                double q = a + 1.5 * (rnd(i * 20 + j, 63) - 0.5), n = 2.0 + 2.6 * rnd(i * 20 + j, 64);
                p = p.add(Math.cos(q) * n, 0, Math.sin(q) * n);
            }
        }
        return cracks = l;
    }

    /** What is under the sand, and it is burning: from the first of it, out to the walls, and wider; shut behind the morning. */
    private static void cracks(TaleFx.Frame f, BossState s, float t) {
        if (s != BossState.P5_THRONE && (s != BossState.P5_LOOSE || t < at("quake"))) return;
        float first = DeathScene.clock(BossState.P5_LOOSE, at("quake") + 6), wild = DeathScene.clock(BossState.P5_LOOSE, at("wild"));
        Vec3[][] l = cracked();
        for (int i = 0; i < CRACKS; i++) for (int j = 0; j < LINKS; j++) {
            Vec3 a = l[i][j], b = l[i][j + 1];
            if (b.z < -33.5 || (b.x / 54) * (b.x / 54) + ((b.z + 2) / 39) * ((b.z + 2) / 39) > 1) break;
            float now = DeathScene.clock(a, s, t), k = ramp(now, first + j * 9 + i % 4 * 5, first + j * 9 + i % 4 * 5 + 9), shut = s == BossState.P5_THRONE && DeathScene.passed(a, s, t) ? ramp(now - DeathScene.clock(BossState.P5_THRONE, at("still")), 0, 34) : 0;
            if (k <= 0 || shut >= 1) continue;
            Vec3 e = a.lerp(b, k), side = new Vec3(a.z - b.z, 0, b.x - a.x).normalize();
            double w = (0.10 + 0.13 * rnd(i, 65)) * (1 + 1.6 * ramp(now, wild, wild + 80)) * (1 - shut) * (1 - 0.05 * j);
            float lit = 0.75F + 0.25F * Mth.sin(now * 0.11F + i * 2 + j);
            flat(f, a, e, side, w, 0.076, new float[]{1F, 0.34F, 0.06F}, 0.85F * lit);
            flat(f, a, e, side, w * 0.45, 0.080, WARM, 0.8F * lit);
            flat(f, a, e, side, w * 4.5, 0.072, FALL, 0.13F * lit);
        }
        for (DeathScene.Strike k : DeathScene.strikes()) {
            float[] q = DeathAir.since(k, s, t);
            if (q[0] < 0 || q[1] >= 1) continue;
            float flash = 1 - ramp(q[0], 0, 9);
            TaleFx.glow(f, k.at().add(0, 0.6, 0), k.floor() ? 5 : 7, FALL, (0.24F * (k.floor() ? 1 : 1 - ramp(q[0], 4, 30)) + 0.55F * flash) * (1 - q[1]));
        }
    }

    private static final float[] RENT = {0.95F, 0.30F, 0.85F};

    /** A place on the sky: degrees round from the throne's way, and up. */
    private static Vec3 above(double az, double el) {
        double a = Math.toRadians(az), e = Math.toRadians(el);
        return SKY.add(new Vec3(Math.sin(a) * Math.cos(e), Math.sin(e), -Math.cos(a) * Math.cos(e)).scale(FAR - 6));
    }

    /** The sky, broken like a window (DeathScene.torn), what comes out of it onto the house, and what goes out from him over the sand when he has not got hold of it any more. */
    private static void torn(TaleFx.Frame f, float t) {
        float much = DeathScene.torn(BossState.P5_LOOSE, t), flash = 0;
        for (DeathScene.Lurch l : DeathScene.LURCHES) {
            float d = t - l.when();
            if (d < 0) continue;
            flash = Math.max(flash, 1 - ramp(d, 0, 14));
            if (d > 34) continue;
            double r = 2 + 2.3 * d;
            float a = 0.5F * (1 - d / 34) * (1 - d / 34);
            for (int i = 0; i < 56; i++) {
                double q = i * Math.PI / 28, e = q + Math.PI / 28;
                Vec3 a0 = DeathScene.END.add(Math.cos(q) * r, 0.1, Math.sin(q) * r), b0 = DeathScene.END.add(Math.cos(e) * r, 0.1, Math.sin(e) * r);
                TaleFx.quad(f, a0, b0, b0.add(0, 0.5 + 0.35 * l.hard(), 0), a0.add(0, 0.5 + 0.35 * l.hard(), 0), GILT, a, 0);
                TaleFx.quad(f, a0, b0, b0.scale(1).add(DeathScene.END.subtract(b0).scale(0.22)), a0.add(DeathScene.END.subtract(a0).scale(0.22)), WARM, a * 0.7F, 0);
            }
        }
        if (much > 0) for (int i = 0; i < 9; i++) {
            // (two long ones right across it, the rest off the middle; and every one of them splits)
            double way = i < 2 ? 14 + 176 * i : 360.0 * (i - 2) / 7 + 34 * rnd(i, 121);
            rent(f, t, i, -12, 47, way, i < 2 ? 1.7 : 0.6 + 0.6 * rnd(i, 122), 1, much, flash, 0, 0);
        }
        int n = 0;
        for (DeathScene.Bolt b : DeathScene.BOLTS) {
            float d = t - b.when();
            n++;
            if (d < 0 || d > 16) continue;
            // (it stands there and dies; it does not flicker)
            float a = d < 3 ? 1 : 1 - ramp(d, 3, 16);
            Vec3 foot = new Vec3(b.x(), 25, b.z()), top = new Vec3(b.x() * 0.45, 105, b.z() * 0.8);
            bolt(f, top, foot, 400 + 37 * n + (int) (d / 6), 0.42, RENT, a);
            bolt(f, top.lerp(foot, 0.45), foot.add(16 * (rnd(n, 125) - 0.5) + 9, 14, 6), 700 + 37 * n, 0.22, RENT, a * 0.8F);
            TaleFx.glow(f, foot, 13, RENT, 0.7F * a);
            TaleFx.glow(f, foot, 5, WHITE, a);
            for (int i = 0; i < 18; i++) {
                Vec3 v = new Vec3(rnd(i + n * 20, 126) - 0.5, 0.5 + rnd(i + n * 20, 127), rnd(i + n * 20, 128) - 0.5).scale(1.3);
                TaleFx.glow(f, foot.add(v.scale(d)).add(0, -0.05 * d * d, 0), 0.55, WARM, a);
            }
        }
    }

    /** One crack of it from there, a length at a time as it goes, thinner and thinner; {@code from}: how much of the sky was torn before it began. */
    private static void rent(TaleFx.Frame f, float t, int seed, double az, double el, double way, double long_, double thick, float much, float flash, float from, int deep) {
        int links = deep == 0 ? 13 : 6;
        for (int j = 0; j < links; j++) {
            float k = ramp(much * 13.5F, from + j, from + j + 1);
            if (k <= 0) return;
            double turn = Math.toRadians(way + 96 * (rnd(seed * 13 + j, 123) - 0.5)), step = (3.2 + 4.2 * rnd(seed * 13 + j, 124)) * long_ * k, az1 = az + Math.cos(turn) * step * 1.35, el1 = Math.min(84, el + Math.sin(turn) * step);
            Vec3 a = above(az, el), b = above(az1, el1), side = b.subtract(a).cross(a.subtract(SKY)).normalize();
            double w0 = FAR * 0.0042 * thick * (1 - j / (double) links) * (0.6 + 0.6 * much) * (1 + 0.6 * flash), w1 = FAR * 0.0042 * thick * (1 - (j + 1) / (double) links) * (0.6 + 0.6 * much) * (1 + 0.6 * flash);
            float lit = (0.80F + 0.20F * Mth.sin(t * 0.6F + seed * 2 + j)) * Math.min(1, much * 4);
            // (many, one in the other: no edge to the light of it)
            for (int q = 0; q < 5; q++) band(f, a, b, side, w0 * (2 + 2.2 * q), w1 * (2 + 2.2 * q), RENT, (0.16F - 0.022F * q) * lit * (1 + 0.8F * flash));
            band(f, a, b, side, w0, w1, WHITE, lit);
            if (deep < 2 && j % 3 == 1 && k >= 1) rent(f, t, seed * 7 + j + 50, az1, el1, way + (rnd(seed + j, 129) < 0.5 ? -1 : 1) * (38 + 30 * rnd(seed + j, 130)), long_ * 0.75, thick * (1 - j / (double) links) * 0.7, much, flash, from + j + 1, deep + 1);
            az = az1;
            el = el1;
        }
    }

    private static void band(TaleFx.Frame f, Vec3 a, Vec3 b, Vec3 side, double w0, double w1, float[] c, float alpha) {
        TaleFx.quad(f, a.subtract(side.scale(w0)), a.add(side.scale(w0)), b.add(side.scale(w1)), b.subtract(side.scale(w1)), c, alpha, alpha);
    }

    private static void flat(TaleFx.Frame f, Vec3 a, Vec3 b, Vec3 side, double w, double y, float[] c, float alpha) {
        Vec3 o = side.scale(w), up = new Vec3(0, y, 0);
        TaleFx.quad(f, a.add(up).subtract(o), a.add(up).add(o), b.add(up).add(o), b.add(up).subtract(o), c, alpha, alpha);
    }

    /** A length of lightning, both ways across. */
    private static void bolt(TaleFx.Frame f, Vec3 a, Vec3 b, int seed, double w, float[] c, float alpha) {
        Vec3 was = a, way = b.subtract(a);
        int n = 9;
        for (int i = 1; i <= n; i++) {
            Vec3 p = a.add(way.scale(i / (double) n));
            double loose = i == n ? 0 : way.length() * 0.075;
            p = p.add((rnd(seed + i, 71) - 0.5) * 2 * loose, (rnd(seed + i, 72) - 0.5) * 2 * loose, (rnd(seed + i, 73) - 0.5) * 2 * loose);
            Vec3 d = p.subtract(was), s1 = d.cross(new Vec3(0.3, 1, 0.2)).normalize(), s2 = d.cross(s1).normalize();
            for (Vec3 o : new Vec3[]{s1, s2}) {
                TaleFx.quad(f, was.subtract(o.scale(w)), was.add(o.scale(w)), p.add(o.scale(w)), p.subtract(o.scale(w)), WHITE, alpha, alpha);
                TaleFx.quad(f, was.subtract(o.scale(w * 3.4)), was.add(o.scale(w * 3.4)), p.add(o.scale(w * 3.4)), p.subtract(o.scale(w * 3.4)), c, alpha * 0.35F, alpha * 0.35F);
            }
            was = p;
        }
    }

    /** A hoop of light round the throne, {@code high} up it. */
    private static void hoop(TaleFx.Frame f, double r, double y, double high, float[] c, float a) {
        if (a > 0.01F) for (int i = 0; i < 40; i++) {
            double q = i * Math.PI / 20, e = q + Math.PI / 20;
            Vec3 a0 = new Vec3(Math.cos(q) * r, y, -44 + Math.sin(q) * r), b0 = new Vec3(Math.cos(e) * r, y, -44 + Math.sin(e) * r);
            TaleFx.quad(f, a0, b0, b0.add(0, high, 0), a0.add(0, high, 0), c, a, 0);
        }
    }

    /** A shaft of it, straight up out of your seat. */
    private static void shaft(TaleFx.Frame f, double r, double high, float[] c, float a) {
        // (six, one in the other: no edge to it)
        if (a > 0.01F) for (int k = 0; k < 6; k++) for (int i = 0; i < 20; i++) {
            double q = i * Math.PI / 10, e = q + Math.PI / 10, w = r * (0.25 + 0.19 * k);
            Vec3 a0 = DeathScene.SEAT.add(Math.cos(q) * w, 0.9 - 0.2 * k, Math.sin(q) * w), b0 = DeathScene.SEAT.add(Math.cos(e) * w, 0.9 - 0.2 * k, Math.sin(e) * w);
            TaleFx.quad(f, a0, b0, b0.add(0, high, 0), a0.add(0, high, 0), c, a * 0.24F, 0);
        }
    }

    /** Gold and green, round and round you and up, as they are (P5_THRONE tight, to dawn). */
    private static void whirl(TaleFx.Frame f, float t, float a) {
        if (a <= 0.01F) return;
        double turn = (t - at("tight")) * (0.10 + 0.0016 * (t - at("tight")));
        for (int k = 0; k < 6; k++) for (int i = 0; i < 34; i++) {
            double u = i / 34.0, v = (i + 1) / 34.0, q = turn + k * Math.PI / 3 - u * 7, e = turn + k * Math.PI / 3 - v * 7, w = 1.75 + 0.9 * u + 0.15 * Math.sin(t * 0.2 + k), x = 1.75 + 0.9 * v + 0.15 * Math.sin(t * 0.2 + k), high = 0.16 * Math.sin(Math.PI * Math.min(1, u * 1.1)) + 0.02;
            Vec3 p = DeathScene.SEAT.add(Math.cos(q) * w, -0.3 + 7.5 * u, Math.sin(q) * w), n = DeathScene.SEAT.add(Math.cos(e) * x, -0.3 + 7.5 * v, Math.sin(e) * x);
            TaleFx.quad(f, p, n, n.add(0, high, 0), p.add(0, high, 0), k % 2 == 0 ? GILT : JADE, a * (float) (1 - 0.8 * u), 0);
            if (i % 4 == (int) (t / 2) % 4) TaleFx.glow(f, p, 0.16, k % 2 == 0 ? WARM : JADE, a * (float) (1 - 0.8 * u));
        }
    }

    /**
     * The two of them round you, all the way up: what comes off them, gold and green, longer the faster they go; hoops of it up the throne after them; you, lit, and it goes up out of
     * you to them; lightning from the one to the other, and down to the bowl; and all of it, straight down.
     */
    private static void storm(TaleFx.Frame f, BossState s, float t) {
        float go = t - at("rise"), hit = t - at("dawn");
        if (go < 0 || hit > 60) return;
        float up = ramp(go, 0, 40), fast = ramp(t, at("rise"), at("stop")), left = 1 - ramp(hit, -2, 6);
        if (left > 0) {
            for (int k = 0; k < 2; k++) {
                float[] c = k == 0 ? GILT : JADE;
                for (double u = 0; u < 210 + 110 * fast; u += 3.5) {
                    Vec3 p = DeathScene.serpent(k, s, t, u);
                    float a = u < 205 ? 1 : (float) (1 - (u - 205) / (115 * Math.max(0.05, fast)));
                    if (a > 0) TaleFx.glow(f, p, 2.6 + 1.2 * fast, c, 0.20F * up * a * left);
                    // (sparks off its back)
                    int i = (int) (u / 3.5);
                    float life = Mth.positiveModulo(go * 0.05F + rnd(i, 74 + k), 1);
                    if (a > 0 && i % 2 == 0) TaleFx.glow(f, p.add((rnd(i, 75) - 0.5) * 5 * life, -4 * life, (rnd(i, 76) - 0.5) * 5 * life), 0.34 * (1 - life) + 0.08, i % 4 == 0 ? WARM : c, 0.85F * up * a * left);
                }
            }
            for (int i = 0; i < 24; i++) {
                float d = go - i * 11 + i * i * 0.10F;
                if (d < 0 || d > 60) continue;
                hoop(f, 9 + 0.10 * d + 0.0045 * d * d, 5 + d * (0.7 + 0.5 * fast), 2.2 + 1.6 * fast, i % 2 == 0 ? GILT : JADE, 0.42F * (1 - d / 60) * up * left);
            }
        }
        float lit = ramp(t, at("tight"), at("eye")) * (1 - ramp(hit, 4, 44));
        whirl(f, t, 0.75F * lit * (1 - ramp(hit, -4, 2)));
        shaft(f, 1.1 + 0.15 * Math.sin(t * 0.7), 120, WHITE, 0.13F * lit);
        shaft(f, 2.6 + 0.3 * Math.sin(t * 0.5 + 1), 120, GILT, 0.17F * lit);
        if (hit >= 0) {
            shaft(f, 3 + 0.22 * hit, 150, WHITE, 0.5F * (1 - ramp(hit, 6, 40)));
            shaft(f, 5 + 0.42 * hit, 150, WARM, 0.34F * (1 - ramp(hit, 10, 56)));
        }
        // (each of them there for five ticks, and never all of the picture)
        int slot = (int) (t / 5);
        float in = 1 - (t % 5) / 6;
        if (t > at("tight") && hit < -4) for (int i = 0; i < 3; i++) {
            if (rnd(slot * 3 + i, 77) > 0.25F + 0.55F * fast) continue;
            Vec3 a = DeathScene.serpent(i % 2, s, t, 6 + 60 * rnd(slot + i, 78)), b = i == 2 ? new Vec3(-30 + 60 * rnd(slot, 79), 0, -24 + 30 * rnd(slot, 80)) : DeathScene.serpent(1 - i % 2, s, t, 4 + 70 * rnd(slot + i, 81));
            bolt(f, a, b, slot * 40 + i * 13, 0.16, i == 0 ? JADE : ICE, 0.9F * in);
        }
    }

    /** A wall of light {@code high}, standing that far round your seat. */
    private static void ring(TaleFx.Frame f, float w, float high, float[] c, float a) {
        if (a <= 0.01F) return;
        for (int i = 0; i < 72; i++) {
            double q = i * Math.PI / 36, e = q + Math.PI / 36, y = 0.1 + Math.max(0, 9 - w * 0.42);
            Vec3 a0 = new Vec3(DeathScene.SEAT.x + Math.cos(q) * w, y, DeathScene.SEAT.z + Math.sin(q) * w), b0 = new Vec3(DeathScene.SEAT.x + Math.cos(e) * w, y, DeathScene.SEAT.z + Math.sin(e) * w);
            TaleFx.quad(f, a0, b0, b0.add(0, high, 0), a0.add(0, high, 0), c, a, 0);
        }
    }

    private static void petal(TaleFx.Frame f, int i, Vec3 p, float spin, float tip, float size) { thing(f, "end_petal_" + (i % 7 == 0 ? 2 : i % 2), to(p).rotateY(spin).rotateX(tip).scale(size), 1); }

    // ------------------------------------------------------------------ farewell

    /** The body he left the flowers in: how it leans once his hand is down (tools/gen_boss_anims.py: p5_farewell). */
    private static Matrix4f body() {
        double x = Math.toRadians(13), low = 1e9;
        Matrix4f turn = new Matrix4f().rotateX((float) x);
        for (int c = 0; c < 8; c++) low = Math.min(low, turn.transformPosition(new org.joml.Vector3f((c & 1) * 16 - 8, (c & 2) * 10 + 4, (c & 4) * 4 - 8)).y);
        return to(DeathScene.END).scale(DeathScene.HIS / 16).translate(0, (float) -low, -2.5F).mul(turn);
    }

    /** Petal {@code i}'s place on him, and when it is its turn (0 the wrist of that arm .. 1 his face). */
    private static Vec3 skin(int i, Matrix4f body, Vec3 wrist, Vec3 fist, float[] turn) {
        float a = rnd(i, 21), b = rnd(i, 22), pick = rnd(i, 23), k = rnd(i, 24);
        org.joml.Vector3f shoulder = body.transformPosition(new org.joml.Vector3f(pick < 0.17F ? -10 : 10, 11, 0));
        if (pick < 0.30F) {
            // up the one arm; and, when it has gone over him, down the other
            boolean first = pick < 0.17F;
            turn[0] = first ? 0.30F * k : 0.80F - 0.16F * k;
            // (on the outside of it, whichever way it is turned)
            double u = (a - 0.5) * 2, v = (b - 0.5) * 2, w = (rnd(i, 25) - 0.5) * 2, out = 0.50 / Math.max(0.2, Math.max(Math.abs(u), Math.max(Math.abs(v), Math.abs(w))));
            return (first ? wrist : fist).lerp(new Vec3(shoulder.x, shoulder.y, shoulder.z), k * 1.1 - 0.1).add(u * out, v * out, w * out);
        }
        float x = a * 16 - 8, y = b * 20 + 4, w = a * 16 - 8;
        int side = (int) (rnd(i, 26) * 5.6F);
        org.joml.Vector3f p = side == 0 || side == 5 ? new org.joml.Vector3f(x, y, -8.3F - 0.9F * rnd(i, 55)) : side == 1 ? new org.joml.Vector3f(x, y, 8.3F) : side == 2 ? new org.joml.Vector3f(-8.3F, y, w) : side == 3 ? new org.joml.Vector3f(8.3F, y, w) : new org.joml.Vector3f(x, 24.3F, b * 16 - 8);
        turn[0] = 0.28F + 0.50F * Mth.clamp((float) Math.sqrt((p.x + 10) * (p.x + 10) + (p.y - 11) * (p.y - 11) + p.z * p.z * 0.5F) / 25, 0, 1);
        if (side == 0 || side == 5) turn[0] = 0.79F + 0.20F * (1 - Mth.clamp((float) Math.hypot(x / 10, (y - 18.5F) / 11), 0, 1));          // (his eyes are the last of him)
        body.transformPosition(p);
        return new Vec3(p.x, p.y, p.z);
    }

    private static final int PETALS = 3000;

    /** Off him, up over the sand, and past you, on either side of your throne and over the back of it, from tick {@code a} to {@code b} (the user: "the flowers never fly by the throne"). */
    private static void past(TaleFx.Frame f, float t, float a, float b, int n, int seed) {
        for (int i = 0; i < n; i++) {
            int k = seed + i;
            float d = t - a - (b - a) * i / n, life = 84 + 30 * rnd(k, 121);
            if (d <= 0 || d >= life) continue;
            float u = d / life, v = 1 - u, g = rnd(k, 122) < 0.5F ? -1 : 1;
            Vec3 from = DeathScene.END.add((rnd(k, 123) - 0.5) * 3, 0.3 + rnd(k, 124), (rnd(k, 125) - 0.5) * 5), up = new Vec3(-2 + (rnd(k, 126) - 0.5) * 7, 9 + 4 * rnd(k, 127), -34);
            Vec3 by = DeathScene.SEAT.add(g * (0.9 + 1.7 * rnd(k, 128)), 0.3 + 2.0 * rnd(k, 129), 2.6), gone = DeathScene.SEAT.add(g * (2.5 + 3 * rnd(k, 130)), 4 + 5 * rnd(k, 131), -7);
            Vec3 p = from.scale(v * v * v).add(up.scale(3 * v * v * u)).add(by.scale(3 * v * u * u * 1.0)).add(gone.scale(u * u * u));
            p = p.add(0.35 * Math.sin(d * 0.11 + i) * Math.min(1, u * 4), 0.22 * Math.sin(d * 0.17 + i * 2), 0);
            petal(f, k, p, d * (0.10F + 0.16F * rnd(k, 132)) + i, d * (0.09F + 0.15F * rnd(k, 133)) + i, (1.15F + 0.5F * rnd(k, 134)) * ramp(d, 0, 8) * (1 - ramp(d, life - 14, life)));
        }
    }

    private static void marigolds(TaleFx.Frame f, float t, Hold his) {
        past(f, t, at("turns") + 14, at("word") - 30, 560, 7000);
        past(f, t, at("faces") + 60, at("pile") - 20, 520, 7600);
        // a few, always, on the air of it
        if (t >= at("word") + 20) for (int i = 0; i < 90; i++) {
            if (t < at("word") + 20 + i * 2) break;
            double c = t * (0.03 + 0.02 * rnd(i, 31)), y = Mth.positiveModulo(16 * rnd(i, 32) - c, 16);
            petal(f, i, new Vec3(-24 + 48 * rnd(i, 33) + Math.sin(t * 0.03 + i), y, -44 + 40 * rnd(i, 34)), t * 0.05F + i, t * 0.06F + i, 0.7F);
        }
        float grown = DeathScene.flowers(BossState.P5_FAREWELL, t);
        if (grown > 0) {
            Matrix4f body = body();
            Vec3 wrist = his.right != null ? his.right : new Vec3(DeathScene.X + 1.55, 0.62, DeathScene.END.z - 0.3), fist = his.left != null ? his.left : new Vec3(DeathScene.X - 1.55, 0.62, DeathScene.END.z - 0.3);
            float[] turn = new float[1];
            float from = at("faces") + 34, over = at("gone") - from;
            // one now and then lets go of him, from the first of them on
            float edge = t - at("petal") - 30;
            for (int i = 0; i < 260; i++) {
                float life = 80 + 50 * rnd(i, 41), born = (from - at("petal") - 30) * (float) Math.sqrt(rnd(i, 42)), age = edge - born;
                if (age <= 0 || age > life) continue;
                Vec3 p = skin(i * 7 + 3, body, wrist, fist, turn);
                if (DeathScene.flowers(BossState.P5_FAREWELL, t - age) < turn[0]) p = wrist;
                float k = age / 20;
                p = p.add(k * (0.5 + 0.5 * rnd(i, 43)) + 0.3 * Math.sin(age * 0.09 + i), 0.5 * k + 0.12 * k * k, -k * (0.7 + 0.8 * rnd(i, 44)));
                petal(f, i, p, age * 0.2F + i, age * 0.17F + i, (1.0F + 0.4F * rnd(i, 45)) * (1 - ramp(age, life - 20, life)));
            }
            float gust = t - at("pile") - 16, long_ = at("coupon") - at("pile") - 16;
            for (int i = 0; i < PETALS; i++) {
                Vec3 p = skin(i, body, wrist, fist, turn);
                float here = grown - turn[0];
                if (here < 0) continue;
                float size = (1.05F + 0.55F * rnd(i, 28)) * Math.min(1, 0.35F + here * 26), spin = i * 1.7F, tip = i * 0.9F;
                // his head first, and the rest of him after it, down to the sand
                float off = t - (from + (1 - Mth.clamp((float) (p.y / 2.7), 0, 1)) * over * 0.80F + 0.14F * over * rnd(i, 27));
                if (off > 0) {
                    float k = off / 20;
                    if (rnd(i, 38) < 0.36F) {
                        // up, round once, and away over the steps to you
                        if (off > 120) continue;
                        double push = 0.9 * k * k / (1 + 0.32 * k), wind = Math.sin(off * 0.09 + i) * 0.45 * Math.min(1, k);
                        p = p.add(push * (0.55 + 0.35 * rnd(i, 29)) + wind, 0.55 * k + 0.34 * k * k / (1 + 0.1 * k) * (0.5 + rnd(i, 30)), -push * (1.35 + 0.8 * rnd(i, 35)) + wind * 0.6);
                        spin += off * (0.12F + 0.2F * rnd(i, 36));
                        tip += off * (0.10F + 0.2F * rnd(i, 37));
                        size *= 1 - ramp(off, 80, 120);
                    } else {
                        // the rest of them only fall: a heap, where he was
                        double r = 1.42 * Math.pow(rnd(i, 46), 0.62), q = rnd(i, 47) * 6.283, top = 0.46 * Math.pow(1 - r / 1.55, 1.3);
                        Vec3 lies = DeathScene.COUPON.add(-0.30 + r * Math.cos(q) * 1.12, 0.025 + top * rnd(i, 48) + 0.0006 * (i % 40), r * Math.sin(q) * 0.86);
                        float down = 14 + 16 * (float) p.y * 0.5F + 10 * rnd(i, 49), g = Math.min(1, off / down);
                        p = new Vec3(Mth.lerp(g, p.x, lies.x) + 0.22 * Math.sin(off * 0.25 + i) * g * (1 - g) * 2, Mth.lerp(g * g, p.y, lies.y), Mth.lerp(g, p.z, lies.z));
                        spin += 3 * g;
                        tip = Mth.lerp(g, tip % 6.283F, -1.5708F + 0.5F * (rnd(i, 50) - 0.5F));
                        // and then the wind has those too: from the one side of it to the other, the top ones first
                        float leaves = long_ * (0.10F + 0.62F * (float) ((lies.x - DeathScene.COUPON.x + 1.9) / 3.4) + 0.20F * rnd(i, 52) - 0.12F * (float) (lies.y / 0.46)), d = gust - leaves;
                        // (but what lies over what he wrote, under the rest of it: those wait for the last of it)
                        if (rnd(i, 56) < 0.12F) {
                            lies = DeathScene.COUPON.add(-0.66 + 1.32 * rnd(i, 57), 0.022 + 0.0009 * (i % 40), -0.46 + 0.17 * rnd(i, 58));
                            p = new Vec3(Mth.lerp(g, p.x, lies.x), Mth.lerp(g, p.y, lies.y), Mth.lerp(g, p.z, lies.z));
                            d = t - at("gust") - 14 * (float) ((0.66 - (lies.x - DeathScene.COUPON.x)) / 1.32) - 8 * rnd(i, 59);
                        } else if (rnd(i, 53) < 0.05F && Math.hypot(lies.x - DeathScene.COUPON.x + 0.3, (lies.z - DeathScene.COUPON.z) * 1.3) > 1.15) d = -1;
                        if (d > 0) {
                            if (d > 90) continue;
                            float e = d / 20;
                            p = p.add(-(0.35 * e + 1.1 * e * e), 0.10 * Math.abs(Math.sin(d * 0.22 + i)) + 0.16 * e * e * rnd(i, 51), 0.45 * e * (rnd(i, 54) - 0.2) + 0.2 * Math.sin(d * 0.12 + i) * Math.min(1, e));
                            spin += d * (0.10F + 0.15F * rnd(i, 36));
                            tip += d * (0.12F + 0.15F * rnd(i, 37));
                            size *= 1 - ramp(d, 60, 90);
                        }
                    }
                }
                petal(f, i, p, spin, tip, size);
            }
        }
        if (t >= at("gone") - 16) {
            // it was under him all along; and beside it, what he never handed anybody
            thing(f, "end_coupon", to(DeathScene.COUPON).rotateY(3.1416F + 0.09F).rotateX(-1.5708F).scale(0.155F), 1);
            thing(f, "end_key", to(DeathScene.KEY).rotateY(3.1416F - 0.5F).rotateX(-1.5708F).scale(0.62F), 1);
            float ting = t - at("coupon") + 12;
            if (ting > 0 && ting < 12) TaleFx.glow(f, DeathScene.KEY.add(0.02, 0.10, -0.05), 0.30, WHITE, 0.9F * Mth.sin(ting / 12 * Mth.PI));
        }
    }

    // ------------------------------------------------------------------ in the game

    @Nullable private static net.minecraft.client.resources.sounds.SoundInstance farewell;

    /** Ticks of his last song gone by, or less than nothing: it begins on his singer's first chord, and goes on into the credits. */
    public static float played(BossState s, float t) { return s == BossState.P5_FAREWELL ? t - at("song") : -1; }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        PaponBossEntity b = boss();
        float gone = b == null ? -1 : played(b.getBossState(), b.ticksInState());
        // (once a death: on a slow game his clock steps back a few ticks now and then, and every time it came past the first chord again there was one more of the song on top, five of them: 2026-12-27)
        if (b != null && farewell != null && (b.getBossState() != BossState.P5_FAREWELL || gone < -200)) {
            Minecraft.getInstance().getSoundManager().stop(farewell);
            farewell = null;
        }
        // (the credits' pictures, once it is black: five ticks before they begin)
        boolean dark = b != null && b.getBossState() == BossState.P5_FAREWELL && b.ticksInState() >= at("black") + 50;
        if (dark && !readied && com.groid.papon.finale.Ofrenda.available()) com.groid.papon.credits.client.CreditsScript.ready();
        readied = dark;
        if (gone < 0 || farewell != null || gone > 1780) return;
        // (come in late, or /papon ending: from where it would be by now)
        farewell = new Farewell(gone > 20 ? gone / 20F : 0);
        Minecraft.getInstance().getSoundManager().play(farewell);
    }

    /** Amor Eterno, the same wherever the camera is, and down under his last words (VoiceDuck.music). */
    private static final class Farewell extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private final float from;

        private Farewell(float from) {
            super(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(PaponMod.id("music.amor_eterno.a")), net.minecraft.sounds.SoundSource.RECORDS, net.minecraft.util.RandomSource.create());
            attenuation = Attenuation.NONE;
            relative = true;
            this.from = from;
        }

        @Override
        public void tick() { volume = VoiceDuck.music(); }

        /** The first {@link #from} seconds of it are read and thrown away. */
        @Override
        public java.util.concurrent.CompletableFuture<net.minecraft.client.sounds.AudioStream> getStream(net.minecraft.client.sounds.SoundBufferLibrary library, net.minecraft.client.resources.sounds.Sound sound, boolean looping) {
            var stream = super.getStream(library, sound, looping);
            return from <= 0 ? stream : stream.thenApply(s -> {
                var f = s.getFormat();
                long left = (long) (from * f.getFrameRate()) * f.getFrameSize();
                try {
                    while (left > 0) {
                        int n = s.read((int) Math.min(left, 65536)).remaining();
                        if (n == 0) break;
                        left -= n;
                    }
                } catch (java.io.IOException e) { PaponMod.LOG.warn("[boss] his last song from its beginning", e); }
                return s;
            });
        }
    }

    private static boolean readied;

    /** The credits have the rest of it. */
    public static void songOver() {
        if (farewell != null) Minecraft.getInstance().getSoundManager().stop(farewell);
        farewell = null;
    }

    /** Seconds into his last song, or -1. */
    static float song(float partial) {
        PaponBossEntity b = boss();
        float gone = b == null ? -1 : played(b.getBossState(), b.ticksInState() + partial);
        return gone < 0 ? -1 : gone / 20F;
    }

    @Nullable private static PaponBossEntity him;
    private static long asked = Long.MIN_VALUE;

    /** How far whoever is there ({@code at}, in the world) has fallen behind his own ticks (DeathScene.lag: slow while you climb, and stopped): taken off every clock but his and his serpents'. */
    public static float lag(Vec3 at, float partial) {
        PaponBossEntity b = boss();
        return b == null ? 0 : DeathScene.lag(at.subtract(Cinematic.arenaMiddle(b)), b.getBossState(), b.ticksInState() + partial);
    }

    /** Him, in scene 7, in his bowl, for whoever is there (looked for once a tick: the whole house asks). */
    @Nullable
    public static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        long now = mc.level.getGameTime();
        if (now == asked && (him == null || !him.isRemoved() && DeathScene.on(him.getBossState()))) return him;
        asked = now;
        return him = mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(100), b -> b.inColiseum() && DeathScene.on(b.getBossState())).stream().findFirst().orElse(null);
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
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        boolean lamp = false;
        try {
            // (what is solid first: the smoke and the light lie over them, the fire behind their teeth too)
            SkySerpentRenderer.end(s, t, event.getPoseStack(), cam);
            buffers.endBatch();
            lamp = KeyLight.on(buffers);                                 // (not the serpents: their crests went brown in it)
            TaleFx.draw(f, event.getPoseStack().last().pose(), cam);
            AuraFx.draw(event.getPoseStack(), DeathAir.at(s, t, cam, new Hold(in(b, "hand_r", bowl), in(b, "hand_l", bowl))), cam, true);
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        } finally {
            if (lamp) KeyLight.off(buffers);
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
