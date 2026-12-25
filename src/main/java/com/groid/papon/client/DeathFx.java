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
        TaleFx.Frame f = new TaleFx.Frame();
        blood(f, s, t);
        steps(f, s, t);
        steam(f, s, t);
        sky(f, s, t);
        switch (s) {
            case P5_FALL -> fall(f, t);
            case P5_GOODBYE -> key(f, t, his);
            case P5_FAREWELL -> marigolds(f, t, his);
            default -> {}
        }
        // nobody keeps it warm: it freezes over; and it is warm again under you
        float ice = s == BossState.P5_LOOSE ? ramp(t, at("frost") - 6, at("frost") + 30) : s == BossState.P5_THRONE ? 1 - ramp(t, at("dawn"), at("dawn") + 40) : 0;
        if (ice > 0) thing(f, "end_frost", to(THRONE).scale(1.008F, 1.004F, 1.008F), ice * 0.85F);
        light(f, s, t);
        return f;
    }

    // ------------------------------------------------------------------ what he leaves on the sand: from the blow to the last word, in every shot of it

    private static void blood(TaleFx.Frame f, BossState s, float t) {
        float now = t;
        for (BossState q = s; q != BossState.P5_FALL; ) now += DeathScene.length(q = BossState.values()[q.ordinal() - 1]);
        // the first word of the song: it opens, from him all the way back to where he was hit
        float open = s == BossState.P5_FAREWELL ? t - at("word") - 8 : -1;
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

    // ------------------------------------------------------------------ the key

    private static void key(TaleFx.Frame f, float t, Hold his) {
        float out = ramp(t, at("keyout") + 4, at("keyout") + 10), over = ramp(t, at("given") + 4, at("nod")), gone = ramp(t, at("lets") + 4, at("lets") + 12);
        if (out <= 0 || gone >= 1) return;
        Vec3 from = his.left != null ? his.left : DeathScene.END.add(1, 0.7, 0.9), to = DeathScene.hand(DeathScene.you(BossState.P5_GOODBYE, t), true), p = from.lerp(to, 0.5 * over).add(0, -0.10, 0.30);
        float swing = 0.14F * Mth.sin(t * 0.31F) + 0.05F * Mth.sin(t * 2.1F);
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
            Vec3 p = DeathScene.serpent(k, s, Math.min(t, at("dawn")), u);
            TaleFx.glow(f, p, 5, k == 0 ? GILT : JADE, 0.34F * light);
            TaleFx.glow(f, p, 2.4, WARM, 0.5F * light);
        }
        float w = s == BossState.P5_THRONE ? DeathScene.wave(s, t) : -1;
        if (w < 1 || w > 150) return;
        // out from the throne, over everybody: one line of it
        float a = 0.5F * (1 - ramp(w, 60, 140));
        for (int i = 0; i < 64; i++) {
            double q = i * Math.PI / 32, e = q + Math.PI / 32, y = 0.1 + Math.max(0, 9 - w * 0.42), high = 5 + Math.min(8, w * 0.12);
            Vec3 p = DeathScene.SEAT.add(Math.cos(q) * w, 0, Math.sin(q) * w), n = DeathScene.SEAT.add(Math.cos(e) * w, 0, Math.sin(e) * w);
            Vec3 a0 = new Vec3(p.x, y, p.z), b0 = new Vec3(n.x, y, n.z);
            TaleFx.quad(f, a0, b0, b0.add(0, high, 0), a0.add(0, high, 0), GILT, a, 0);
        }
    }

    private static void petal(TaleFx.Frame f, int i, Vec3 p, float spin, float tip, float size) { thing(f, "end_petal_" + (i % 7 == 0 ? 2 : i % 2), to(p).rotateY(spin).rotateX(tip).scale(size), 1); }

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
        turn[0] *= 0.62F;
        if (side == 0 || side == 5) turn[0] = Math.max(turn[0], 0.66F + 0.34F * (1 - Mth.clamp((float) Math.hypot((x + 1) / 9, (y - 15) / 9), 0, 1)));
        body.transformPosition(p);
        return new Vec3(p.x, p.y, p.z);
    }

    private static void marigolds(TaleFx.Frame f, float t, Hold his) {
        // a few, always, on the air of it
        if (t >= at("word") + 20) for (int i = 0; i < 90; i++) {
            if (t < at("word") + 20 + i * 2) break;
            double c = t * (0.03 + 0.02 * rnd(i, 31)), y = Mth.positiveModulo(16 * rnd(i, 32) - c, 16);
            petal(f, i, new Vec3(-24 + 48 * rnd(i, 33) + Math.sin(t * 0.03 + i), y, -44 + 40 * rnd(i, 34)), t * 0.05F + i, t * 0.06F + i, 0.7F);
        }
        float grown = DeathScene.flowers(BossState.P5_FAREWELL, t), taken = DeathScene.taken(BossState.P5_FAREWELL, t);
        if (grown > 0) {
            Matrix4f body = body();
            Vec3 hand = new Vec3(DeathScene.X + 1.55, 0.62, DeathScene.END.z - 0.3);
            float[] turn = new float[1];
            float from = at("faces") + 46, over = at("gone") + 30 - from;
            // what is already flowers of him the wind does not wait for: off the front of it, up, and away over the steps
            float edge = t - at("word");
            for (int i = 0; i < 420; i++) {
                float life = 70 + 50 * rnd(i, 41), born = 4 + (at("faces") + 40 - at("word")) * rnd(i, 42), age = edge - born;
                if (age <= 0 || age > life) continue;
                Vec3 p = skin(i * 7 + 3, body, hand, turn);
                p = hand.lerp(p, Mth.clamp(born / 110, 0, 1));
                float k = age / 20;
                p = p.add(k * (0.5 + 0.5 * rnd(i, 43)) + 0.3 * Math.sin(age * 0.09 + i), 0.75 * k + 0.12 * k * k, -k * (0.7 + 0.8 * rnd(i, 44)));
                petal(f, i, p, age * 0.2F + i, age * 0.17F + i, (1.0F + 0.4F * rnd(i, 45)) * (1 - ramp(age, life - 20, life)));
            }
            for (int i = 0; i < 2200; i++) {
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
        if (t >= at("gone")) {
            // it comes down where he was
            float d = t - at("coupon") + 30, k = Mth.clamp(d / 34, 0, 1), sway = (1 - k) * Mth.sin(d * 0.24F);
            Vec3 p = DeathScene.COUPON.add(0.5 * sway, 0.12 + 0.75 * (1 - k), 0);
            if (d > 0) thing(f, "end_coupon", to(p).rotateY(0.10F + 0.5F * sway).rotateX(-1.5708F + 0.02F + 0.35F * sway).scale(0.155F), 1);
        }
    }

    // ------------------------------------------------------------------ in the game

    @Nullable private static net.minecraft.client.resources.sounds.SoundInstance farewell;

    /** Ticks of his last song gone by, or less than nothing: it begins with the morning, and goes on into the credits. */
    public static float played(BossState s, float t) { return s == BossState.P5_THRONE ? t - at("dawn") : s == BossState.P5_FAREWELL ? t + DeathScene.length(BossState.P5_THRONE) - at("dawn") : -1; }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        PaponBossEntity b = boss();
        float gone = b == null ? -1 : played(b.getBossState(), b.ticksInState());
        if (gone < 0) { if (b != null) farewell = null; return; }
        if (farewell != null || gone > 20) return;
        farewell = new net.minecraft.client.resources.sounds.SimpleSoundInstance(PaponMod.id("music.amor_eterno.a"), net.minecraft.sounds.SoundSource.RECORDS, 1, 1, net.minecraft.util.RandomSource.create(), false, 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(farewell);
    }

    /** Seconds into his last song, or -1. */
    static float song(float partial) {
        PaponBossEntity b = boss();
        float gone = b == null ? -1 : played(b.getBossState(), b.ticksInState() + partial);
        return gone < 0 ? -1 : gone / 20F;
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
            AuraFx.draw(event.getPoseStack(), DeathAir.at(s, t, cam, new Hold(in(b, "hand_r", bowl), in(b, "hand_l", bowl))), cam, true);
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
