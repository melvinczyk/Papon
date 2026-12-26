package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.ShopScene;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;

/** What can be seen of scene 8 (boss/ShopScene) but the people in it: the flower, his blue fire and the lights, your coupon, your taco. Meshes and light, no particles. */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShopFx {
    private ShopFx() {}

    private static final float[] BLUE = {0.30F, 0.62F, 1F}, PALE = {0.75F, 0.92F, 1F}, GILT = {1F, 0.74F, 0.28F};

    private static float rnd(int i, int k) { return ColiseumCrowdRenderer.rnd(i * 31 + 7, k + 40); }

    static Matrix4f to(double[] p) { return new Matrix4f().translation((float) p[0], (float) p[1], (float) p[2]).rotateY((float) p[3] * Mth.DEG_TO_RAD).rotateX((float) p[4] * Mth.DEG_TO_RAD).scale((float) p[5]); }

    static void thing(TaleFx.Frame f, String mesh, Matrix4f m) { f.things().add(new TaleFx.Thing("finale_" + mesh, m, 1)); }

    /** His fire, and what is left of him in the air of the place ({@code lit}, {@code dim}: how much of it, 0 to 1). */
    static void air(TaleFx.Frame f, float t, float lit, float dim) {
        if (lit <= 0) return;
        // the griddle is his again: blue
        for (int i = 0; i < 16; i++) {
            float k = (t * 0.045F + rnd(i, 1)) % 1;
            double x = ShopScene.GRIDDLE.x + (rnd(i, 2) - 0.5) * 1.5, z = ShopScene.GRIDDLE.z + (rnd(i, 3) - 0.5) * 0.7;
            TaleFx.glow(f, new Vec3(x + 0.05 * Math.sin(t * 0.3 + i), ShopScene.GRIDDLE.y + 0.65 * k * dim, z), 0.17 * (1 - 0.6 * k), k < 0.3F ? PALE : BLUE, dim * 0.75F * (1 - k));
        }
        // and what is left of him in the air about him: up off the counter, a few at a time
        for (int i = 0; i < 14; i++) {
            float k = (t * 0.012F + rnd(i, 4)) % 1;
            TaleFx.glow(f, new Vec3((rnd(i, 5) - 0.5) * 3.4 + 0.12 * Math.sin(t * 0.07 + i), 1.6 + 2.4 * k, -0.9 - 1.6 * rnd(i, 6)), 0.045 + 0.03 * rnd(i, 7), i % 4 == 0 ? GILT : BLUE, lit * 0.8F * Mth.sin(k * Mth.PI));
        }
    }

    /** Everything at a tick; {@code hand}: his right one, in the truck's blocks. */
    public static TaleFx.Frame at(float t, Vec3 hand) {
        TaleFx.Frame f = new TaleFx.Frame();
        float touch = ShopScene.at("touch"), light = ShopScene.at("light"), lit = ShopScene.lit(t), dim = lit * (1 - 0.75F * ShopScene.ramp(t, ShopScene.at("half") - 4, ShopScene.at("half") + 6) * (1 - ShopScene.ramp(t, ShopScene.at("back") + 10, ShopScene.at("back") + 22)));
        // one marigold petal, out of nowhere
        if (t < light + 4) {
            Vec3 p = ShopScene.petal(t);
            thing(f, "end_petal_0", new Matrix4f().translation((float) p.x, (float) p.y, (float) p.z).rotateY(t * 0.09F).rotateX(t < touch ? 0.7F + 0.6F * Mth.sin(t * 0.17F) : 1.5F).scale(1.0F * (1 - ShopScene.ramp(t, light, light + 4))));
        }
        // where it lands; and it runs the length of the counter
        float d = t - light;
        if (d > -3 && d < 16) {
            TaleFx.glow(f, ShopScene.COUNTER, 0.2 + 0.10 * Math.max(0, d), d < 2 ? GILT : BLUE, Mth.clamp(1.1F - Math.abs(d) / 16F, 0, 1));
            for (int i = -9; i <= 9; i++) {
                float k = d - Math.abs(i - 1) * 0.7F;
                if (k > 0 && k < 12) TaleFx.glow(f, new Vec3(0.26 * i, 1.64, -0.75), 0.16, BLUE, 0.85F * (1 - k / 12));
            }
        }
        air(f, t, lit, dim);
        double[] c = ShopScene.coupon(t), o = ShopScene.taco(t, hand != null ? hand : new Vec3(-1.5, 2.3, -2.3));
        if (c != null) {
            thing(f, "end_coupon", to(new double[]{c[0], c[1], c[2], c[3], c[4], 0.10 * c[5]}));
            float seen = ShopScene.ramp(t, ShopScene.at("read") + 10, ShopScene.at("read") + 20) * (1 - ShopScene.ramp(t, ShopScene.at("took") - 6, ShopScene.at("took")));
            TaleFx.glow(f, new Vec3(c[0], c[1], c[2] - 0.06), 0.55, GILT, 0.35F * seen);
        }
        double[] v = ShopScene.voucher(t);
        if (v != null) thing(f, "end_voucher", to(new double[]{v[0], v[1], v[2], v[3], v[4], 0.162 * v[5]}));
        if (o != null) {
            thing(f, "end_taco", to(new double[]{o[0], o[1], o[2], o[3], 0, 0.72 * o[5]}).rotateZ((float) o[4] * Mth.DEG_TO_RAD));
            float g = t - ShopScene.at("given");
            if (g > -1 && g < 12) TaleFx.glow(f, new Vec3(o[0], o[1] + 0.1, o[2]), 0.45, GILT, 0.8F * (1 - Math.max(0, g) / 12));
        }
        return f;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (PaponBossEntity b : mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(64), e -> e.getBossState() == BossState.P6_OPEN)) {
            Vec3 h = BossRenderer.bonePos(b, "hand_r");
            draw(event, b.position(), b.getYRot(), (window, turn) -> at(b.ticksInState() + event.getPartialTick(), h == null ? null : h.subtract(window).yRot(-turn)));
            mc.renderBuffers().bufferSource().endBatch();
            return;
        }
    }

    /** What there is to see, given the foot of the window and how far the truck is turned. */
    interface In { TaleFx.Frame at(Vec3 window, float turn); }

    /** A picture laid out in the truck's own blocks (out of the window is +z), drawn where the truck is; {@code cook}: where he stands in it. */
    static void draw(RenderLevelStageEvent event, Vec3 cook, float yaw, In in) {
        Vec3 out = Vec3.directionFromRotation(0, yaw), window = cook.add(out.scale(-ShopScene.COOK.z)).add(0, -ShopScene.COOK.y, 0);
        float turn = (float) Mth.atan2(out.x, out.z);
        Vec3 d = event.getCamera().getPosition().subtract(window), cam = d.yRot(-turn);
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotation(turn));
        TaleFx.draw(in.at(window, turn), pose.last().pose(), cam);
        pose.popPose();
    }
}
