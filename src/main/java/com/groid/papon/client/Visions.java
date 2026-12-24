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
 * What he remembers, in the smoke behind him as he tells it: shadow pictures (tools/gen_visions.py) that rise out of a bank of smoke on the
 * sand, waver, and are gone when he has done with them. Each is seen by the shots of {@link Cinematic} that look past him at it: the camera
 * stands {@link #way} from him, he on the left of the frame, the picture behind him on the right.
 *
 *   Ignis         P4_IGNIS, over "He gave it to me, a long time ago..."
 *   the warrior   P4_PROPHECY, "One day a warrior would come..."
 *   Moctezuma     P4_THRONE, his old friend who looked at their captain and saw a god
 *   the gates     "So he opened his gates."; and what was left, gone before "I will not make his mistake"
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class Visions {
    private static final int FRAMES = 8;
    private static final float WIDTH = 16, HEIGHT = 10, STRIPS = 20;
    private static final ResourceLocation SMOKE = PaponMod.id("textures/entity/vision_smoke.png");

    private Visions() {}

    /** One, now: the middle of its foot, the way across it (left to right as the camera sees it), its size, how far it has risen (0..1). */
    public record Picture(String name, Vec3 foot, Vec3 side, float width, float height, float up) {}

    private record Told(String name, float from, float to) {}

    @Nullable
    private static Told told(BossState s, float t) {
        Told[] all = switch (s) {
            case P4_IGNIS -> new Told[]{new Told("ignis", VoiceLines.beat("p4.ignis", 50) + 14, VoiceLines.beat("p4.ignis", 50) + 94)};
            case P4_PROPHECY -> {
                float a = VoiceLines.beat("p4.warrior", 394);
                yield new Told[]{new Told("warrior", a - 2, a + 94)};
            }
            case P4_THRONE -> {
                float m = VoiceLines.beat("p4.moctezuma", 18), g = VoiceLines.beat("p4.gates", 249), end = VoiceLines.beat("p4.mistake", 395);
                yield new Told[]{new Told("moctezuma", m + 57, m + 152), new Told("gates", g - 4, g + 80), new Told("fall", g + 80, end - 16)};
            }
            default -> new Told[0];
        };
        for (Told v : all) if (t >= v.from && t < v.to) return v;
        return null;
    }

    /** From him toward the camera of the shots that see them: round toward his right from the way to you (you do not move, nor does he: neither does the picture). */
    static Vec3 way(PaponBossEntity b) {
        Vec3 d = Minecraft.getInstance().player.position().subtract(b.position()).multiply(1, 0, 1);
        d = d.lengthSqr() < 1 ? Vec3.directionFromRotation(0, b.yBodyRot) : d.normalize();
        double a = Math.toRadians(30);
        return new Vec3(d.x * Math.cos(a) - d.z * Math.sin(a), 0, d.x * Math.sin(a) + d.z * Math.cos(a));
    }

    /** What stands in the smoke {@code t} ticks into his state, or null. */
    @Nullable
    public static Picture picture(PaponBossEntity b, float t) {
        Told v = told(b.getBossState(), t);
        if (v == null || !b.inColiseum()) return null;
        Vec3 to = way(b), side = new Vec3(to.z, 0, -to.x);          // the camera's right, as it looks back past him
        double back = 9;
        Vec3 foot = b.position().subtract(to.scale(back)).add(side.scale(back * 0.72));
        // up in 1.1 s, away in 0.8
        return new Picture(v.name, foot, side, WIDTH, HEIGHT, Math.min(Mth.clamp((t - v.from) / 22, 0, 1), Mth.clamp((v.to - t) / 16, 0, 1)));
    }

    @Nullable
    private static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !Cinematic.isActive()) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.getBossState().phaseFour()).stream().findFirst().orElse(null);
    }

    /** The smoke it stands in. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        PaponBossEntity b = boss();
        Picture v = b == null ? null : picture(b, b.ticksInState());
        if (v == null || picture(b, b.ticksInState() + 14) == null) return;
        RandomSource r = b.level().random;
        Vec3 toward = new Vec3(-v.side.z, 0, v.side.x);
        for (int i = 0; i < 2; i++) {
            Vec3 p = v.foot.add(v.side.scale((r.nextDouble() - 0.5) * v.width * 1.1)).add(toward.scale(r.nextDouble() * 1.6 - 1.2));
            b.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, p.x, p.y + 0.1, p.z, (r.nextDouble() - 0.5) * 0.02, 0.015 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.02);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        PaponBossEntity b = boss();
        if (b == null) return;
        float t = b.ticksInState() + event.getPartialTick();
        Picture v = picture(b, t);
        if (v == null) return;
        int frame = Mth.clamp((int) (v.up * FRAMES), 0, FRAMES - 1);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(v.foot.x - cam.x, v.foot.y - cam.y, v.foot.z - cam.z);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(PaponRenderTypes.picture(SMOKE));
        sheet(vc, m, new Vec3(v.side.z, 0, -v.side.x).scale(0.5), v.side, v.width * 1.35F, v.height * 1.3F, 0, 1, t * 0.6F, 0.22F, Mth.clamp(v.up * 1.6F, 0, 1));
        buffers.endBatch(PaponRenderTypes.picture(SMOKE));
        ResourceLocation id = PaponMod.id("textures/entity/vision_" + v.name + ".png");
        vc = buffers.getBuffer(PaponRenderTypes.picture(id));
        sheet(vc, m, Vec3.ZERO, v.side, v.width, v.height, frame / (float) FRAMES, (frame + 1) / (float) FRAMES, t, 0.09F, 1);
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
