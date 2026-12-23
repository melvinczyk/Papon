package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * What he remembers, in the smoke behind him as he tells it (2026-12-23): shadow pictures (tools/gen_visions.py) that rise out of a bank of
 * smoke on the sand, waver, and are gone when he has done with them. They stand where the story's shots look past him (FightTakes: the camera
 * {@link #ANGLE} degrees round toward his right hand), he on the left of the picture and they on the right.
 *
 *   Ignis         P4_IGNIS, "He gave it to me, a long time ago..."
 *   the warrior   P4_PROPHECY, "One day a warrior would come..."
 *   Moctezuma     P4_THRONE, "...my old friend Moctezuma looked at their captain and saw a god"
 *   the gates     "So he opened his gates."; and what was left, "...and they took everything", gone before "I will not make his mistake"
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class Visions {
    private static final int FRAMES = 8;
    private static final float WIDTH = 16, HEIGHT = 10, STRIPS = 20;
    public static final float ANGLE = 30;
    private static final ResourceLocation SMOKE = PaponMod.id("textures/entity/vision_smoke.png");

    private Visions() {}

    /** A picture: from, to (ticks of its state), the way he faces while it is told, how far behind him. */
    private record Vision(String name, float from, float to, float yaw, double back) {}

    private static float toYou(PaponBossEntity b) {
        double[] you = com.groid.papon.boss.Marks.you(b.getBossState());
        com.groid.papon.boss.Marks.Mark him = com.groid.papon.boss.Marks.him(b.getBossState(), b.ticksInState());
        return you == null || him == null || !b.inColiseum() ? b.yBodyRot : com.groid.papon.boss.Marks.toward(him.x(), him.z(), you[0], you[1]);
    }

    @Nullable
    private static Vision now(PaponBossEntity b, float t) {
        BossState s = b.getBossState();
        Vision[] all = switch (s) {
            case P4_IGNIS -> {
                float a = VoiceLines.beat("p4.ignis", 50);
                yield new Vision[]{new Vision("ignis", a - 8, VoiceLines.beat("p4.throw", 171) - 40, toYou(b), 9)};
            }
            case P4_PROPHECY -> {
                float a = VoiceLines.beat("p4.warrior", 394);
                yield new Vision[]{new Vision("warrior", a - 6, a + 112, toYou(b), 11)};
            }
            case P4_THRONE -> {
                float m = VoiceLines.beat("p4.moctezuma", 18), g = VoiceLines.beat("p4.gates", 249), end = VoiceLines.beat("p4.mistake", 395), y = toYou(b) + 42;
                yield new Vision[]{new Vision("moctezuma", m + 14, g - 12, y, 11), new Vision("gates", g - 8, g + 72, y, 11), new Vision("fall", g + 70, end - 22, y, 11)};
            }
            default -> new Vision[0];
        };
        for (Vision v : all) if (t >= v.from && t < v.to) return v;
        return null;
    }

    private static Vec3 way(float yaw) { return Vec3.directionFromRotation(0, yaw); }

    /** The middle of its foot. */
    private static Vec3 foot(PaponBossEntity b, Vision v) { return b.position().subtract(way(v.yaw + ANGLE).scale(v.back)).add(way(v.yaw + ANGLE - 90).scale(v.back * 0.42)); }

    @Nullable
    private static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(64), b -> b.getBossState().phaseFour()).stream().findFirst().orElse(null);
    }

    /** The smoke it stands in. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        Vision v = now(b, b.ticksInState());
        if (v == null || b.ticksInState() > v.to - 14) return;
        RandomSource r = b.level().random;
        Vec3 side = way(v.yaw + ANGLE - 90), at = foot(b, v);
        for (int i = 0; i < 2; i++) {
            Vec3 p = at.add(side.scale((r.nextDouble() - 0.5) * WIDTH * 1.1)).add(way(v.yaw + ANGLE).scale(r.nextDouble() * 1.6 - 1.2));
            b.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.x, p.y + 0.1, p.z, (r.nextDouble() - 0.5) * 0.02, 0.015 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.02);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        float t = b.ticksInState() + event.getPartialTick();
        Vision v = now(b, t);
        if (v == null) return;
        // up in 1.1 s, away in 0.8
        float k = Math.min(Mth.clamp((t - v.from) / 22, 0, 1), Mth.clamp((v.to - t) / 16, 0, 1));
        int frame = Mth.clamp((int) (k * FRAMES), 0, FRAMES - 1);
        Vec3 cam = event.getCamera().getPosition(), at = foot(b, v), side = way(v.yaw + ANGLE - 90);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 behind = way(v.yaw + ANGLE).scale(-0.5);
        VertexConsumer vc = buffers.getBuffer(PaponRenderTypes.picture(SMOKE));
        sheet(vc, m, behind, side, WIDTH * 1.35F, HEIGHT * 1.3F, 0, 1, t * 0.6F, 0.22F, Mth.clamp(k * 1.6F, 0, 1));
        buffers.endBatch(PaponRenderTypes.picture(SMOKE));
        ResourceLocation id = PaponMod.id("textures/entity/vision_" + v.name + ".png");
        vc = buffers.getBuffer(PaponRenderTypes.picture(id));
        sheet(vc, m, Vec3.ZERO, side, WIDTH, HEIGHT, frame / (float) FRAMES, (frame + 1) / (float) FRAMES, t, 0.09F, 1);
        buffers.endBatch(PaponRenderTypes.picture(id));
        pose.popPose();
    }

    /** A picture in strips, each leaning a little on the smoke (the higher, the more). */
    private static void sheet(VertexConsumer vc, Matrix4f m, Vec3 o, Vec3 side, float w, float h, float v0, float v1, float t, float waver, float alpha) {
        for (int i = 0; i < STRIPS; i++) {
            float a = i / STRIPS, c = (i + 1) / STRIPS, ya = h * (1 - a), yb = h * (1 - c);
            float da = lean(ya, h, t, waver), db = lean(yb, h, t, waver);
            corner(vc, m, o, side, -w / 2 + da, ya, 0, Mth.lerp(a, v0, v1), alpha);
            corner(vc, m, o, side, -w / 2 + db, yb, 0, Mth.lerp(c, v0, v1), alpha);
            corner(vc, m, o, side, w / 2 + db, yb, 1, Mth.lerp(c, v0, v1), alpha);
            corner(vc, m, o, side, w / 2 + da, ya, 1, Mth.lerp(a, v0, v1), alpha);
        }
    }

    private static float lean(float y, float h, float t, float waver) { return waver * (0.3F + y / h) * (Mth.sin(y * 0.9F - t * 0.07F) + 0.5F * Mth.sin(y * 2.3F - t * 0.11F)); }

    private static void corner(VertexConsumer vc, Matrix4f m, Vec3 o, Vec3 side, float x, float y, float u, float v, float alpha) {
        vc.vertex(m, (float) (o.x + side.x * x), y - 0.15F, (float) (o.z + side.z * x)).color(1F, 1F, 1F, alpha).uv(u, v).endVertex();
    }
}
