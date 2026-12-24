package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.GodScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.groid.papon.finale.client.FinaleFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
 * What scene 4 has that is nobody's body (boss/GodScene has when): the dust on the wind through his spotlight, the tumbleweed, the old van's bumper; the gold coming off
 * him; the fire his wings come out of; the purple his car comes out of, and the sand it throws. Worked out from the tick, no particles: the game and the drawn clip
 * (fight/FightDraw) show the same. Places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class GodFx {
    private GodFx() {}

    /** A thing with a mesh (tools/gen_god_props.py), stood in the bowl by {@code at}. */
    public record Prop(String mesh, Matrix4f at) {}

    /** {quads: 12 corners, rgb, near and far alpha, adds light}, {glows: place, radius, rgb, alpha}. */
    public record Frame(List<Prop> props, List<float[]> quads, List<float[]> glows) {}

    private static final float[] GOLD = {1F, 0.74F, 0.26F}, PALE = {1F, 0.92F, 0.7F}, FIRE = {1F, 0.42F, 0.1F}, PURPLE = {0.62F, 0.25F, 1F}, DUST = {0.95F, 0.82F, 0.6F};

    public static Frame at(BossState s, float t) {
        Frame f = new Frame(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        double[] w = GodScene.weed(s, t), b = GodScene.bumper(s, t);
        if (w != null) f.props.add(new Prop("finale_god_tumbleweed", new Matrix4f().translation((float) w[0], (float) w[1], (float) w[2]).rotateY(0.3F).rotateZ((float) -Math.toRadians(w[3])).rotateX(0.4F).scale(1.15F)));
        if (b != null) f.props.add(new Prop("finale_god_bumper", new Matrix4f().translation((float) b[0], (float) b[1], (float) b[2]).rotateY((float) Math.toRadians(-b[3])).rotateZ((float) Math.toRadians(b[4])).rotateX((float) Math.toRadians(b[5]))));
        switch (s) {
            case P3_BLACKOUT -> { dust(f, t); notes(f, t); }
            case P3_SERENADE -> { dust(f, t + 226); aura(f, t, 1); wings(f, t - GodScene.at("serenade.last")); }
            case P3_ASCEND -> { wings(f, t + 40); aura(f, t, 1); }
            case P3_VERDICT, P3_TOSS -> aura(f, t, 0.8F);
            case P3_TO_CAR -> { aura(f, t, 0.6F); van(f, t); }
            case P3_CRUSH -> { aura(f, t, 0.6F); crush(f, t); }
            case P3_SHOWCAR -> { aura(f, t, 0.6F); sand(f, t); }
            case P3_GO -> { aura(f, t, 0.8F); go(f, t - GodScene.at("go.go")); }
            default -> {}
        }
        return f;
    }

    private static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static void glow(Frame f, double x, double y, double z, double r, float[] c, float a) { if (a > 0.003F) f.glows.add(new float[]{(float) x, (float) y, (float) z, (float) r, c[0], c[1], c[2], a}); }

    private static void ring(Frame f, double y, Vec3 c, double r, double wide, float[] rgb, float a) {
        if (a <= 0.004F || r <= 0) return;
        double in = Math.max(0, r - wide);
        for (int i = 0; i < 32; i++) {
            double p = i * Math.PI / 16, q = (i + 1) * Math.PI / 16;
            f.quads.add(new float[]{(float) (c.x + Math.cos(p) * r), (float) y, (float) (c.z + Math.sin(p) * r), (float) (c.x + Math.cos(q) * r), (float) y, (float) (c.z + Math.sin(q) * r),
                    (float) (c.x + Math.cos(q) * in), (float) y, (float) (c.z + Math.sin(q) * in), (float) (c.x + Math.cos(p) * in), (float) y, (float) (c.z + Math.sin(p) * in), rgb[0], rgb[1], rgb[2], a, 0, 1});
        }
    }

    /** A streak of light: from {@code a} to {@code b}, seen from the front of the bowl. */
    private static void streak(Frame f, Vec3 a, Vec3 b, double wide, float[] c, float near, float far) {
        Vec3 d = b.subtract(a), side = d.cross(new Vec3(0, 0.15, 1)).normalize().scale(wide / 2);
        Vec3[] q = {a.add(side), a.subtract(side), b.subtract(side), b.add(side)};
        float[] o = new float[18];
        for (int i = 0; i < 4; i++) { o[i * 3] = (float) q[i].x; o[i * 3 + 1] = (float) q[i].y; o[i * 3 + 2] = (float) q[i].z; }
        o[12] = c[0]; o[13] = c[1]; o[14] = c[2]; o[15] = near; o[16] = far; o[17] = 1;
        f.quads.add(o);
    }

    /** On the wind through the light, and seen only in it: motes, and the long soft sheets they come in. */
    private static void dust(Frame f, float t) {
        float up = GodScene.ramp(t, GodScene.at("gold.spot"), GodScene.at("gold.spot") + 24);
        if (up <= 0) return;
        for (int i = 0; i < 150; i++) {
            double wind = 0.045 + 0.05 * rnd(i, 1), x = (rnd(i, 2) * 12 + t * wind) % 12 - 6, y = 0.1 + 7 * Math.pow(rnd(i, 3), 1.4) + 0.25 * Math.sin(t * 0.05 + i), z = rnd(i, 4) * 9 - 3.5 + 0.3 * Math.sin(t * 0.04 + i * 2);
            double r = Math.hypot(x, z), wide = 3.6 - y * 0.12;
            float in = (float) Mth.clamp((wide - r) / 1.1, 0, 1), out = z > 2.5 ? 0.35F : 0;
            glow(f, x, y, z, 0.035 + 0.045 * rnd(i, 5), PALE, up * Math.max(in, out) * (0.35F + 0.5F * rnd(i, 6)));
        }
        for (int i = 0; i < 14; i++) {
            double x = (rnd(i, 7) * 13 + t * (0.05 + 0.03 * rnd(i, 8))) % 13 - 6.5, y = 0.25 + 1.3 * rnd(i, 9);
            float in = (float) Mth.clamp((4.4 - Math.abs(x)) / 2.5, 0, 1);
            glow(f, x, y, rnd(i, 10) * 6 - 1.5, 1.1 + 0.9 * rnd(i, 11), DUST, up * in * 0.075F);
        }
    }

    /** Each note: a ring of it over the sand, and what comes off him. */
    private static void notes(Frame f, float t) {
        int n = 0;
        for (String b : new String[]{"gold.note1", "gold.note2", "gold.note3"}) {
            n++;
            float d = t - GodScene.at(b);
            if (d < 0) return;
            float k = d / 24;
            if (k < 1) ring(f, 0.05, Vec3.ZERO, 0.6 + (4 + 2.2 * n) * (1 - (1 - k) * (1 - k)), 0.9, GOLD, (0.16F + 0.12F * n) * (1 - k) * (1 - k));
            for (int i = 0; i < 9 + 6 * n; i++) {
                float life = d - rnd(i, 20 + n) * 8, age = life / (26 + 20 * rnd(i, 21));
                if (life < 0 || age > 1) continue;
                double w = rnd(i, 22 + n) * Math.PI * 2, r = 0.4 + 0.5 * rnd(i, 23) + 0.5 * age, y = n == 1 ? 1.0 : 0.6 + 2 * rnd(i, 24);
                glow(f, (n == 1 ? -0.6 : 0) + Math.cos(w) * r, y + age * 1.5, (n == 1 ? 1 : 0.2) + Math.sin(w) * r, 0.05 + 0.04 * rnd(i, 25), GOLD, 0.95F * (1 - age));
            }
        }
        aura(f, t, 0.35F * GodScene.ramp(t, GodScene.at("gold.note2"), GodScene.at("gold.eyes")));
    }

    /** It never stops coming off him: slow, upward, and gone. */
    private static void aura(Frame f, float t, float k) {
        if (k <= 0) return;
        for (int i = 0; i < 34; i++) {
            float span = 44 + 40 * rnd(i, 30), age = (t + rnd(i, 31) * span) % span / span;
            double w = rnd(i, 32) * Math.PI * 2 + age * 0.8, r = 1.15 + 0.35 * rnd(i, 33) - 0.2 * age;
            glow(f, Math.cos(w) * r, 0.2 + 1.4 * rnd(i, 34) + 2.6 * age, Math.sin(w) * r, 0.045 + 0.05 * rnd(i, 35), rnd(i, 36) > 0.5F ? GOLD : PALE, 0.8F * k * Mth.sin(age * Mth.PI));
        }
        glow(f, 0, 1.6, -0.9, 3.1, GOLD, 0.11F * k * (0.9F + 0.1F * Mth.sin(t * 0.13F)));
    }

    /** The last chord: fire out of his back, both ways and up; a ring that crosses the sand; feathers of it coming down for a while. */
    private static void wings(Frame f, float d) {
        if (d < 0) return;
        float hot = Math.max(0, 1 - d / 9);
        glow(f, 0, 2.1, -0.8, 3 + 5 * Math.min(1, d / 3), PALE, 0.9F * hot);
        for (int j = 0; j < 2; j++) { float k = (d - j * 4) / 22; if (k > 0 && k < 1) ring(f, 0.06, Vec3.ZERO, 26 * (1 - (1 - k) * (1 - k)), 2.6, j == 0 ? PALE : FIRE, 0.6F * (1 - k)); }
        for (int i = 0; i < 90; i++) {
            float life = d - rnd(i, 40) * 4, age = life / (16 + 22 * rnd(i, 41));
            if (life < 0 || age > 1) continue;
            double a = (i % 2 == 0 ? 0 : Math.PI) + (rnd(i, 42) - 0.35) * 1.5 * (i % 2 == 0 ? 1 : -1), far = (2 + 6.5 * rnd(i, 43)) * (1 - Math.pow(1 - age, 2.4));
            glow(f, Math.cos(a) * far, 1.9 + Math.sin(a) * far * (i % 2 == 0 ? 1 : 1) - 1.6 * age * age, -0.8 - 1.2 * rnd(i, 44) * age, (0.5 + 0.55 * rnd(i, 45)) * (1 - 0.6 * age), rnd(i, 46) > 0.35F ? FIRE : GOLD, 0.75F * (1 - age));
        }
        for (int i = 0; i < 40; i++) {
            float life = d - 6 - rnd(i, 47) * 20, age = life / (60 + 50 * rnd(i, 48));
            if (life < 0 || age > 1) continue;
            double w = rnd(i, 49) * Math.PI * 2, r = 1.5 + 6 * rnd(i, 50);
            glow(f, Math.cos(w) * r + 0.5 * Math.sin(life * 0.08 + i), (3 + 4 * rnd(i, 51)) * (1 - age), Math.sin(w) * r, 0.07, GOLD, 0.9F * (1 - age) * (0.6F + 0.4F * Mth.sin(life * 0.5F + i)));
        }
    }

    /** The old van's breath: blue smoke the whole way in, and steam out of the front of it when it stops. */
    private static void van(Frame f, float t) {
        for (int i = 0; i < 26; i++) {
            float born = GodScene.at("car.in") + i * 3.1F, age = (t - born) / 46;
            GodScene.Car c = age < 0 || age > 1 ? null : GodScene.car(BossState.P3_TO_CAR, born);
            if (c == null) continue;
            double y = Math.toRadians(c.yaw());
            glow(f, c.mid().x + Math.sin(y) * 3, 0.4 + 1.6 * age, c.mid().z - Math.cos(y) * 3 + 0.2 * Math.sin(i), 0.35 + 1.1 * age, new float[]{0.55F, 0.6F, 0.72F}, 0.16F * (1 - age));
        }
        float d = t - GodScene.at("car.stop");
        for (int i = 0; d > 0 && i < 12; i++) {
            float age = ((d + i * 4.3F) % 40) / 40;
            if (d < i * 3) continue;
            glow(f, -1.7 + 0.5 * rnd(i, 60), 1.15 + 2 * age, 2.6 + 0.5 * rnd(i, 61), 0.2 + 0.55 * age, new float[]{0.9F, 0.92F, 0.95F}, 0.14F * (1 - age));
        }
    }

    /** What the fist does to it; then nothing; then purple, out of the middle of it, for as long as it takes to open. */
    private static void crush(Frame f, float t) {
        for (int n = 1; n <= 5; n++) {
            float d = t - GodScene.at("crush.fold" + n);
            if (d < 0 || d > 16) continue;
            GodScene.Car c = GodScene.car(BossState.P3_CRUSH, t);
            if (d < 3) glow(f, c.mid().x, c.mid().y, c.mid().z, 2.2, PALE, 0.4F * (1 - d / 3));
            for (int i = 0; i < 16; i++) {
                float age = d / (8 + 8 * rnd(i, 70 + n));
                if (age > 1) continue;
                double w = rnd(i, 71 + n) * Math.PI * 2, r = (0.6 + 2.4 * rnd(i, 72 + n)) * age;
                Vec3 at = c.mid().add(Math.cos(w) * r, Math.sin(w) * r * 0.7 - 2 * age * age, 0.5 * Math.sin(w * 3));
                streak(f, at, at.add(Math.cos(w) * 0.25, Math.sin(w) * 0.18 - 0.1, 0), 0.04, FIRE, 0.9F * (1 - age), 0);
            }
        }
        int un = GodScene.at("crush.unfold"), open = GodScene.at("crush.open");
        if (t < un - 4) return;
        GodScene.Car c = GodScene.car(BossState.P3_CRUSH, t);
        float k = Mth.clamp((t - un) / (open - un), 0, 1), up = Math.min(1, (t - un + 4) / 5), end = 1 - GodScene.ramp(t, open - 4, open + 8);
        Vec3 m = c.mid();
        glow(f, m.x, m.y, m.z, 2.4 + 2.4 * k, PURPLE, 0.55F * up * end);
        glow(f, m.x, m.y, m.z, 1.0 + 0.8 * k, PALE, 0.6F * up * end * (1 - 0.6F * k));
        for (int i = 0; i < 26; i++) {
            double w = rnd(i, 80) * Math.PI * 2 + k * 0.7, in = 1.0 + 2.6 * k + rnd(i, 81), out = in + (1.2 + 2.2 * rnd(i, 82)) * end;
            Vec3 way = new Vec3(Math.cos(w), Math.sin(w), 0.3 * (rnd(i, 83) - 0.5));
            streak(f, m.add(way.scale(in)), m.add(way.scale(out)), 0.05 + 0.05 * rnd(i, 84), PURPLE, 0, 0.7F * up * end * rnd(i, 85));
        }
    }

    /** What it throws up coming down, and all the way round. */
    private static void sand(Frame f, float t) {
        if (t < 24) ring(f, 0.05, new Vec3(0, 0, -6.4), 9 * (1 - Math.pow(1 - t / 24, 2)), 2.2, DUST, 0.3F * (1 - t / 24));
        int stop = GodScene.at("showcar.stop");
        for (int i = 0; i < 120; i++) {
            float born = i * stop / 120F, age = (t - born) / (26 + 18 * rnd(i, 90));
            if (age < 0 || age > 1) continue;
            GodScene.Car c = GodScene.car(BossState.P3_SHOWCAR, born);
            double y = Math.toRadians(c.yaw()), side = i % 2 == 0 ? 0.9 : -0.9;
            // off its back wheels, thrown outward
            Vec3 at = c.foot().add(Math.sin(y) * 2 + Math.cos(y) * side, 0, -Math.cos(y) * 2 + Math.sin(y) * side), out = at.multiply(1, 0, 1).normalize();
            glow(f, at.x + out.x * 2.4 * age, 0.3 + 1.1 * age, at.z + out.z * 2.4 * age, 0.4 + 1.0 * age, DUST, 0.17F * (1 - age));
        }
        float g = t - GodScene.at("showcar.glow");
        if (g >= 0 && g < 24) ring(f, 0.05, GodScene.STOP, 1.4 + 5 * (g / 24), 2.6, PURPLE, 0.5F * (1 - g / 24));
        float w = t - GodScene.at("showcar.smudge") - 26;
        if (w >= 0 && w < 12) for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.1 * w, r = 0.55 * Mth.sin(w / 12 * Mth.PI);
            streak(f, new Vec3(-2.15, 1.05, 1.0), new Vec3(-2.15 + Math.cos(a) * r, 1.05 + Math.sin(a) * r, 1.0), 0.07, PALE, 1, 0);
        }
    }

    /** GO: his wings open and the sand leaves. */
    private static void go(Frame f, float d) {
        if (d < 0) return;
        float k = d / 18;
        if (k < 1) { ring(f, 0.06, Vec3.ZERO, 20 * (1 - (1 - k) * (1 - k)), 2.4, PALE, 0.5F * (1 - k)); ring(f, 1.6, Vec3.ZERO, 15 * (1 - (1 - k) * (1 - k)), 1.4, DUST, 0.2F * (1 - k)); }
        for (int i = 0; i < 46; i++) {
            float age = d / (12 + 10 * rnd(i, 95));
            if (age > 1) continue;
            double x = (rnd(i, 96) - 0.5) * 7, far = 15 * (1 - (1 - age) * (1 - age));
            streak(f, new Vec3(x, 0.4 + 2.6 * rnd(i, 97), -1 - far), new Vec3(x * 1.05, 0.4 + 2.7 * rnd(i, 97), 0.2 - far), 0.05, DUST, 0.5F * (1 - age), 0);
        }
    }

    // ------------------------------------------------------------------ in the game

    /** The boss whose scene this is, while it is on the screen. */
    static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.inColiseum() && GodScene.on(b.getBossState())).stream().findFirst().orElse(null);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        Frame f = at(b.getBossState(), b.ticksInState() + event.getPartialTick());
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Prop p : f.props) prop(p, pose, buffers, cam, b.level(), bowl);
        Matrix4f m = pose.last().pose();
        VertexConsumer light = buffers.getBuffer(PaponRenderTypes.glow());
        for (float[] q : f.quads) { FinaleFx.quad(m, light, q, cam); FinaleFx.back(m, light, q, cam); }
        for (float[] g : f.glows) FinaleFx.glow(m, light, g, cam);
        buffers.endBatch(PaponRenderTypes.glow());
    }

    private static void prop(Prop p, PoseStack pose, MultiBufferSource buffers, Vec3 cam, net.minecraft.world.level.Level level, Vec3 bowl) {
        SkinnedMesh mesh = SkinnedMesh.get(p.mesh);
        if (mesh == null) return;
        Matrix4f m = new Matrix4f(pose.last().pose()).translate((float) -cam.x, (float) -cam.y, (float) -cam.z).mul(p.at);
        Vector3f o = p.at.getTranslation(new Vector3f());
        int sky = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, net.minecraft.core.BlockPos.containing(bowl.add(o.x, o.y + 0.5, o.z)));
        int packed = LightTexture.pack(11, LightTexture.sky(sky));                 // (it is in his light, whatever the night)
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(mesh.texture));
        Vector3f v = new Vector3f(), n = new Vector3f();
        for (int i : mesh.indices) {
            v.set(mesh.positions[i * 3], mesh.positions[i * 3 + 1], mesh.positions[i * 3 + 2]);
            n.set(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]);
            m.transformPosition(v);
            p.at.transformDirection(n).normalize();
            vc.vertex(v.x, v.y, v.z, 1, 1, 1, 1, mesh.uvs[i * 2], mesh.uvs[i * 2 + 1], OverlayTexture.NO_OVERLAY, packed, n.x, n.y, n.z);
        }
    }
}
