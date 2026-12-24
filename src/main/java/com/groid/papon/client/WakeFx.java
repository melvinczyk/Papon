package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.WakeScene;
import com.groid.papon.client.AuraFx.Frame;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;

import static com.groid.papon.client.AuraFx.glow;
import static com.groid.papon.client.AuraFx.rnd;
import static com.groid.papon.client.AuraFx.sheet;
import static com.groid.papon.client.AuraFx.streak;
import static com.groid.papon.client.AuraFx.thrown;

/** What there is to see of the arrival besides them (boss/WakeScene has when): the sand he comes down on, rockets, a camera going off in every row; and of a band asleep:
 *  its Zs, the steam out of him, stars. No particles, as {@link AuraFx}; places are the bowl's own. */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class WakeFx {
    private WakeFx() {}

    private static final float[] SAND = {0.86F, 0.77F, 0.55F}, DARK = {0.70F, 0.60F, 0.40F}, WHITE = {1, 1, 1}, PALE = {1F, 0.92F, 0.68F}, GOLD = {1F, 0.78F, 0.22F}, PUFF = {0.90F, 0.90F, 0.92F}, WOOD = {0.55F, 0.36F, 0.18F}, BLUE = {0.62F, 0.80F, 1F}, RED = {0.88F, 0.15F, 0.18F};

    /** {@code playing}: his band is up already (he is back with a new coliseum): nothing here is about them. */
    public static Frame at(float t, Vec3 eye, boolean playing) {
        Frame f = new Frame(new ArrayList<>(1024), new ArrayList<>(512), new ArrayList<>(64), 1);
        int land = WakeScene.at("land");
        if (land > 50000) return f;
        AuraFx.flashes(f, t, eye, 0.9F * Math.max(0, WakeScene.noise(t) - 0.25F));
        for (AuraScene.Shell s : WakeScene.shells()) AuraFx.rocket(f, s, t - s.at(), eye);
        dive(f, t, eye, land);
        if (playing) return f;
        for (BandRole r : BandRole.values()) one(f, r, t, eye);
        him(f, t, eye);
        whack(f, t, eye);
        chair(f, t);
        gleam(f, WakeScene.SHADES.add(0, 0, 0.7), t - WakeScene.at("shades") - 13, 0.42, eye);
        return f;
    }

    private static void dive(Frame f, float t, Vec3 eye, int land) {
        if (t < land) {
            Vec3 p = WakeScene.stand(t);
            for (int i = 0; i < 18; i++) {
                double a = i * Math.PI / 9, r = 0.7 + 0.5 * rnd(i, 1), y = p.y + 0.5 + 2.4 * rnd(i, 2);
                streak(f, new Vec3(Math.cos(a) * r, y, Math.sin(a) * r), new Vec3(Math.cos(a) * r, y + 3 + 5 * rnd(i, 3), Math.sin(a) * r), eye, 0.08, i % 3 == 0 ? GOLD : WHITE, 0.6F, 0, true);
            }
            return;
        }
        float d = t - land;
        if (d > 46) return;
        for (int j = 0; j < 2; j++) { float q = (d - j * 4) / 20; if (q > 0 && q < 1) AuraFx.ring(f, 0.06 + 0.02 * j, 17 * (1 - (1 - q) * (1 - q)), 2.6, j == 0 ? PALE : GOLD, 0.6F * (1 - q)); }
        for (int i = 0; i < 230; i++) {
            double a = rnd(i, 4) * Math.PI * 2, out = 0.16 + 0.62 * rnd(i, 5), up = 0.25 + 0.85 * rnd(i, 6) * rnd(i, 7);
            Vec3 p = thrown(new Vec3(Math.cos(a) * 0.9, 0.05, Math.sin(a) * 0.9), new Vec3(Math.cos(a) * out, up, Math.sin(a) * out), d, 0.085, 0.2);
            if (p.y < 0.03) { if (d > 34) continue; p = new Vec3(p.x, 0.04, p.z); }
            SaltFx.chip(f, p, 0.03 + 0.06 * rnd(i, 8), i, i % 3 == 0 ? DARK : SAND);
        }
    }

    // ------------------------------------------------------------------ the thirteen

    /** Zs over whoever is asleep; and when he is not any more, that. */
    private static void one(Frame f, BandRole r, float t, Vec3 eye) {
        WakeScene.Doing d = WakeScene.band(r, t);
        Vec3 head = WakeScene.place(r).add(0, r.dozer() ? 2.15 : 1.75, 0.25);
        float on = t - d.since();
        if (d.state() == BandState.SLEEP) {
            for (int i = 0; i < 3; i++) {
                float span = 54, at = t + r.ordinal() * 17 + i * span / 3, k = at % span / span;
                if (on < k * span) continue;
                double big = (0.018 + 0.034 * k) * (r.dozer() && t > WakeScene.at("snore") - 4 ? 1.7 : 1);
                letter(f, head.add(0.3 + 0.5 * k + 0.1 * Math.sin(at * 0.16), 0.15 + 1.35 * k, 0.25), big * Math.min(1, k * 6) * Math.min(1, (1 - k) * 5), eye, Z, BLUE);
            }
        } else if ((d.state() == BandState.STARTLE || d.state() == BandState.WHACKED) && on < 17) {
            double k = Math.min(1, on / 2.5), big = 0.075 * (1 + 0.5 * (1 - k)) * k * (on > 13 ? (17 - on) / 4 : 1);
            letter(f, head.add(0, 0.75 + 0.25 * k + (r.singer() ? 1.0 * Math.min(1, on / 6) : 0), 0.3), big, eye, BANG, r.singer() ? RED : GOLD);
        }
    }

    /** Five by five, {column, row up, wide}. */
    private static final int[][] Z = {{0, 0, 5}, {1, 1, 1}, {2, 2, 1}, {3, 3, 1}, {0, 4, 5}}, BANG = {{2, 0, 1}, {2, 2, 1}, {2, 3, 1}, {2, 4, 1}, {2, 5, 1}};

    private static void letter(Frame f, Vec3 p, double px, Vec3 eye, int[][] rows, float[] c) {
        if (px < 0.004) return;
        Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        for (int back = 0; back < 2; back++) for (int[] r : rows) {
            // (a dark one behind it, a little bigger: it is read off the sky as well as off a hat)
            double fat = back == 0 ? 0.55 : 0;
            Vec3 m = p.add(right.scale(px * (r[0] + r[2] / 2.0 - 2.5))).add(up.scale(px * (r[1] + 0.5))).add(to.scale(back == 0 ? 0.03 : 0));
            sheet(f, m.x, m.y, m.z, right.scale(px * (r[2] / 2.0 + fat)), up.scale(px * (0.5 + fat)), back == 0 ? new float[]{0.08F, 0.08F, 0.14F} : c, 1);
        }
    }

    // ------------------------------------------------------------------ and him

    /** Out of both his ears, when he has thought about it. */
    private static void him(Frame f, float t, Vec3 eye) {
        float d = t - WakeScene.at("fume");
        if (d < 0 || d > 30) return;
        Vec3 at = WakeScene.stand(t).add(0, 2.5, 0);
        double w = Math.toRadians(WakeScene.yaw(t));
        Vec3 left = new Vec3(Math.cos(w), 0, Math.sin(w));
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 26; i++) {
            float q = d - i * 0.6F;
            if (q < 0 || q > 14) continue;
            Vec3 p = at.add(left.scale(side * (0.9 + 0.16 * q * Math.exp(-q * 0.05)))).add((rnd(i, 14) - 0.5) * 0.03 * q, 0.035 * q + 0.004 * q * q, (rnd(i, 15) - 0.5) * 0.03 * q);
            double r = 0.05 + 0.02 * q;
            float a = 1 - q / 14;
            if (a > 0.25) SaltFx.chip(f, p, r * a * 1.25, i, PUFF);
            glow(f, p, r * 2.4, WHITE, 0.05F * a);
        }
    }

    private static void whack(Frame f, float t, Vec3 eye) {
        float d = t - WakeScene.at("whack");
        if (d < 0) return;
        Vec3 hit = WakeScene.place(BandRole.SINGER).add(0, 1.75, 0.35);
        if (d < 9) {
            // a star with him in the middle of it
            Vec3 to = hit.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI / 7 + 0.2, far = (i % 2 == 0 ? 2.6 : 1.6) * Math.min(1, d / 2.0 + 0.4);
                Vec3 out = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                streak(f, hit.add(out.scale(0.5 + 0.12 * d)), hit.add(out.scale(far + 0.12 * d)), eye, 0.24 * (1 - d / 9), i % 2 == 0 ? WHITE : GOLD, 1, 1, false);
            }
            glow(f, hit, 1.6 + 0.3 * d, PALE, 0.9F * (1 - d / 9));
        }
        // and what he can see
        float till = WakeScene.at("moment") - WakeScene.at("whack");
        if (d < 12 || d > till) return;
        Vec3 over = WakeScene.place(BandRole.SINGER).add(0, 2.55, 0);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + d * 0.16;
            star(f, over.add(Math.cos(a) * 0.75, 0.07 * Math.sin(a * 2), Math.sin(a) * 0.75), 0.13 * Math.min(1, Math.min((d - 12) / 5, (till - d) / 8)), d * 0.2 + i, eye);
        }
    }

    private static void star(Frame f, Vec3 p, double r, double spin, Vec3 eye) {
        Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        for (int i = 0; i < 3; i++) {
            double a = spin + i * Math.PI / 3;
            Vec3 u = right.scale(Math.cos(a)).add(up.scale(Math.sin(a))), v = to.cross(u);
            sheet(f, p.x, p.y, p.z, u.scale(r), v.scale(r * 0.28), GOLD, 1);
        }
    }

    /** The chair, as far as it goes. */
    private static void chair(Frame f, float t) {
        float d = t - WakeScene.at("boot");
        if (d < 0 || d > 30) return;
        for (int i = 0; i < 46; i++) {
            double a = rnd(i, 20) * Math.PI * 2, out = 0.06 + 0.24 * rnd(i, 21);
            Vec3 p = thrown(WakeScene.GORDO.add(0, 0.5, 0.3), new Vec3(Math.cos(a) * out, 0.2 + 0.4 * rnd(i, 22), Math.sin(a) * out - 0.08), d, 0.06, 0.24);
            if (p.y < 1.03) p = new Vec3(p.x, 1.04, p.z);
            SaltFx.chip(f, p, 0.025 + 0.04 * rnd(i, 23), i, i % 4 == 0 ? DARK : WOOD);
        }
    }

    private static void gleam(Frame f, Vec3 p, float d, double r, Vec3 eye) {
        if (d < 0 || d > 9) return;
        Vec3 to = p.subtract(eye).normalize(), right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to);
        double k = Math.sin(Math.PI * d / 9) * r;
        for (Vec3 u : new Vec3[]{right, up}) for (int s = -1; s <= 1; s += 2) streak(f, p, p.add(u.scale(s * k)), eye, 0.09, WHITE, 1, 0, true);
        glow(f, p, 0.35 * k / r, WHITE, 0.9F);
    }

    // ------------------------------------------------------------------ in the game

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        PaponBossEntity b = mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(96), e -> e.inColiseum() && WakeScene.on(e.getBossState())).stream().findFirst().orElse(null);
        if (b == null) return;
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        boolean playing = !mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(64), m -> !m.hired() && m.getBandState() == BandState.PLAY).isEmpty();
        AuraFx.draw(event.getPoseStack(), at(WakeScene.clock(b.getBossState(), b.ticksInState() + event.getPartialTick()), cam, playing), cam, true);
    }
}
