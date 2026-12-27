package com.groid.papon.client;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
import com.groid.papon.fx.Fx;
import com.groid.papon.fx.FxOptions;
import com.groid.papon.registry.ModParticles;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * What a blow does to the place it lands on (PaponNetwork.Impact; 2026-12-27, the user: "make explosions and eruptions and impacts more impactful, make impact frames too"). By its power: under 1 an
 * eruption (rock and dust), 1 a landing (the floor's own blocks thrown up in a ring, the camera kicked), 2 and more a great blow: impact frames, two pictures in ink with the world stood still, then the
 * blow going out through the air. None of it in a cutscene: those have their own. Impact frames: config [effects] impactFrames, and never with vanilla's "hide lightning flashes" on.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class ImpactFx {
    /** Ink on white; white on ink; the world again (ticks). */
    private static final float INK = 1.3F, WHITE = 2.5F, OVER = 11;
    /** Between one lot of impact frames and the next: a flash a second at the most, whatever lands. */
    private static final int REST = 26;

    private record Stone(BlockPos pos, BlockState state, float far, Vec3 out, float high) {}
    private record Wave(List<Stone> stones, int at, float power) {}
    private record Blow(Vec3 at, float power, int at0) {}
    private record Later(int at, Runnable what) {}

    private static final List<Wave> WAVES = new ArrayList<>();
    private static final List<Blow> BLOWS = new ArrayList<>();
    private static final List<Later> LATER = new ArrayList<>();
    private static ShaderInstance shader;
    private static RenderTarget copy;
    private static boolean broken, held;
    private static int clock, lastSound = -999, kickAt = -999;
    /** When the last lot began: with the first picture drawn after it landed (counted from the tick it landed in, the first of the two was over before it was seen). */
    private static float lastFrame = -999;
    private static boolean due;
    private static float framePower, frameSeed, kick, kickSide;
    private static Vec3 frameAt = Vec3.ZERO;
    private static int frameHue;

    private ImpactFx() {}

    static void shaders(net.minecraftforge.client.event.RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), PaponMod.id("impact"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
        } catch (java.io.IOException | RuntimeException x) {
            PaponMod.LOG.warn("[papon] no impact frames: {}", x.toString());
        }
    }

    // ------------------------------------------------------------------ a blow lands

    public static void land(Vec3 at, float power, int hue) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || Cinematic.isActive()) return;
        // (a blast and the blow it is part of: once, as the heavier of them)
        for (Blow b : BLOWS) if (b.power >= power && b.at.distanceToSqr(at) < 16) return;
        BLOWS.add(new Blow(at, power, clock));
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double far = eye.distanceTo(at);
        float felt = power * (float) Mth.clamp(1.25 - far / 80, 0, 1);
        double floor = floor(mc.level, at);
        rock(mc.level, at, floor, power, hue);
        if (power >= 1 && floor > -999 && far < 70) ripple(mc.level, new Vec3(at.x, floor, at.z), power);
        if (felt > 0.5F && felt > strength(0) * 0.8F) {
            kick = Math.min(felt, 3);
            kickAt = clock;
            Vec3 to = at.subtract(eye), look = Vec3.directionFromRotation(0, mc.gameRenderer.getMainCamera().getYRot());
            kickSide = (float) Mth.clamp(to.normalize().dot(new Vec3(-look.z, 0, look.x)), -1, 1);
        }
        if (power >= 1 && clock - lastSound > 3) {
            lastSound = clock;
            mc.level.playLocalSound(at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(PaponMod.id(power >= 2 ? "boss.impact_great" : "boss.impact")), SoundSource.HOSTILE, 2 + power, 0.92F + mc.level.random.nextFloat() * 0.14F, false);
        }
        if (felt >= 1.6F && clock - lastFrame > REST && frames(mc)) {
            lastFrame = clock;
            due = true;
            framePower = Mth.clamp(felt / 2, 0.8F, 1.5F);
            frameSeed = mc.level.random.nextFloat();
            frameAt = at;
            frameHue = hue;
            held = false;
        }
    }

    private static boolean frames(Minecraft mc) {
        return shader != null && !broken && PaponConfig.IMPACT_FRAMES.get() && !mc.options.hideLightningFlash().get() && SkylineMirrors.supported() && !QteClient.active();
    }

    /** The top of the floor under it, or -1000: in the air. */
    private static double floor(ClientLevel level, Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 5; i++) {
            p.set(Mth.floor(at.x), Mth.floor(at.y + 0.2) - i, Mth.floor(at.z));
            if (whole(level, p)) return p.getY() + 1;
        }
        return -1000;
    }

    private static boolean whole(ClientLevel level, BlockPos p) { return level.getBlockState(p).isSolidRender(level, p); }

    /** What it throws: a skirt of dust racing out along the floor, rock over it, streaks of its own light, and smoke standing up where it was. */
    private static void rock(ClientLevel level, Vec3 at, double floor, float power, int hue) {
        RandomSource r = level.random;
        boolean ground = floor > -999;
        Vec3 o = ground ? new Vec3(at.x, floor, at.z) : at;
        int stone = 0x6A6070;
        if (ground) {
            BlockPos p = BlockPos.containing(at.x, floor - 0.5, at.z);
            stone = level.getBlockState(p).getMapColor(level, p).col;
        }
        int pale = mix(stone, 0xD8CEC2, 0.8F), dark = mix(stone, 0x6A5F66, 0.5F);
        float big = 0.6F + 0.4F * power;
        if (ground) {
            int n = (int) (8 + 12 * power);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * (i + r.nextDouble()) / n, v = (0.35 + 0.22 * power) * (0.8 + 0.4 * r.nextDouble());
                put(level, ModParticles.DUST.get(), -1, o.add(Math.cos(a) * 0.8, 0.35, Math.sin(a) * 0.8), new Vec3(Math.cos(a) * v, 0.03 + 0.06 * r.nextDouble(), Math.sin(a) * v), 0.7F + 0.6F * power, 2.3F, pale, 0.6F, 18 + (int) (5 * power));
            }
            put(level, ModParticles.DECAL.get(), Fx.DECAL_SCORCH, o.add(0, 0.03 + r.nextDouble() * 0.01, 0), Vec3.ZERO, 1.2F + 1.1F * power, 1, 0xFFFFFF, 0.9F, 120);
        }
        for (int i = 0; i < 8 + 16 * power; i++) {
            double a = r.nextDouble() * Math.PI * 2, v = (0.1 + 0.3 * r.nextDouble()) * big, up = (0.35 + 0.65 * r.nextDouble()) * big;
            put(level, ModParticles.CHUNK.get(), -1, o.add(Math.cos(a) * 0.6, 0.4, Math.sin(a) * 0.6), new Vec3(Math.cos(a) * v, up, Math.sin(a) * v), (0.2F + 0.4F * r.nextFloat()) * big, 0.9F, i % 3 == 0 ? pale : dark, 1, 34);
        }
        for (int i = 0; i < 4 + 9 * power; i++) {
            double a = r.nextDouble() * Math.PI * 2, v = (0.4 + 0.5 * r.nextDouble()) * big;
            put(level, ModParticles.SPARK.get(), -1, o.add(0, 0.5, 0), new Vec3(Math.cos(a) * v, 0.1 + 0.6 * r.nextDouble(), Math.sin(a) * v), 0.17F * big, 0.2F, hue == Fx.WHITE ? 0xFFDC96 : i % 3 == 0 ? 0xFFFFFF : hue, 1, 14);
        }
        if (power < 1) return;
        put(level, ModParticles.FLASH.get(), -1, o.add(0, 1, 0), Vec3.ZERO, 2.2F * power, 1.5F, 0xFFFFFF, 1, 6);
        if (ground) put(level, ModParticles.SHOCK.get(), -1, o.add(0, 0.14, 0), Vec3.ZERO, 1.6F * power, 3.2F, 0xFFFFFF, 1, 8);
        // it opens, after: the light of it first and then what is left hanging
        LATER.add(new Later(clock + 2, () -> {
            for (int i = 0; i < 2 + 2 * power; i++) put(level, ModParticles.FIRE.get(), -1, o.add(r.nextGaussian() * 0.5 * power, 0.6 + r.nextDouble() * power, r.nextGaussian() * 0.5 * power), new Vec3(r.nextGaussian() * 0.06, 0.12 + 0.16 * r.nextDouble(), r.nextGaussian() * 0.06), 1.1F * big, 2, hue == Fx.WHITE ? Fx.FIRE : hue, 1, 13);
            if (ground) put(level, ModParticles.SHOCK.get(), -1, o.add(0, 0.18, 0), Vec3.ZERO, 2.4F * power, 3.4F, hue, 0.8F, 13);
        }));
        LATER.add(new Later(clock + 4, () -> {
            for (int i = 0; i < 2 + 2.5F * power; i++) put(level, ModParticles.SMOKE.get(), -1, o.add(r.nextGaussian() * 0.7 * power, 0.5 + 0.5 * i / power, r.nextGaussian() * 0.7 * power), new Vec3(r.nextGaussian() * 0.03, 0.08 + 0.07 * i / power, r.nextGaussian() * 0.03), 1.6F * big, 2.1F, mix(pale, 0x6A626C, 0.5F), 0.5F, 34 + r.nextInt(18));
        }));
        if (power >= 2) LATER.add(new Later(clock + 9, () -> {
            // and it comes down again
            for (int i = 0; i < 14 * power; i++) put(level, ModParticles.CHUNK.get(), -1, o.add(r.nextGaussian() * 3 * power, 6 + 5 * r.nextDouble(), r.nextGaussian() * 3 * power), new Vec3(0, -0.2, 0), 0.15F + 0.2F * r.nextFloat(), 0.9F, i % 2 == 0 ? pale : dark, 1, 40);
        }));
    }

    private static void put(ClientLevel level, ParticleType<FxOptions> type, int sprite, Vec3 p, Vec3 v, float size, float grow, int col, float alpha, int life) {
        // (its own light on it: the dead's bowl is dark, and the dust of the heaviest blow in it was not seen)
        if (Minecraft.getInstance().particleEngine.createParticle(new FxOptions(type, sprite, size, grow, col, alpha, life, level.random.nextFloat() * 360), p.x, p.y, p.z, v.x, v.y, v.z) instanceof FxParticle fx) fx.lit = 14;
    }

    private static int mix(int a, int b, float k) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= (int) Mth.lerp(k, a >> s & 255, b >> s & 255) << s;
        return out;
    }

    // ------------------------------------------------------------------ the floor

    /** The floor's own blocks, up and down again as it goes out under them. */
    private static void ripple(ClientLevel level, Vec3 at, float power) {
        List<Stone> out = new ArrayList<>();
        int reach = Math.round(2 + 2.2F * Math.min(power, 3)), y = Mth.floor(at.y - 0.5);
        for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) {
            BlockPos p = new BlockPos(Mth.floor(at.x) + i, y, Mth.floor(at.z) + j);
            Vec3 d = new Vec3(p.getX() + 0.5 - at.x, 0, p.getZ() + 0.5 - at.z);
            float far = (float) d.length();
            if (far > reach || !whole(level, p) || whole(level, p.above()) || level.getBlockState(p).hasBlockEntity()) continue;
            out.add(new Stone(p, level.getBlockState(p), far, far < 0.1 ? new Vec3(1, 0, 0) : d.scale(1 / far), (0.35F + 0.4F * power) * (1 - 0.65F * far / reach) * (0.6F + 0.7F * level.random.nextFloat())));
        }
        if (WAVES.size() > 5) WAVES.remove(0);
        if (!out.isEmpty()) WAVES.add(new Wave(out, clock, power));
    }

    private static void ripples(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        for (Wave w : WAVES) {
            float t = clock + event.getPartialTick() - w.at, life = 9 + 2 * w.power;
            for (Stone s : w.stones) {
                float k = (t - s.far * 0.75F) / life;
                if (k <= 0 || k >= 1) continue;
                float up = 4 * k * (1 - k);
                pose.pushPose();
                pose.translate(s.pos.getX() + 0.5 - cam.x, s.pos.getY() + 0.5 + s.high * up - cam.y, s.pos.getZ() + 0.5 - cam.z);
                pose.mulPose(Axis.of(new org.joml.Vector3f((float) s.out.z, 0, (float) -s.out.x)).rotationDegrees(-24 * up * Math.min(1, s.high)));
                pose.scale(0.985F, 0.985F, 0.985F);
                pose.translate(-0.5, -0.5, -0.5);
                // (as a falling block is: its place's own green, and the light over it)
                var model = mc.getBlockRenderer().getBlockModel(s.state);
                long seed = s.state.getSeed(s.pos);
                for (RenderType type : model.getRenderTypes(s.state, RandomSource.create(seed), ModelData.EMPTY))
                    mc.getBlockRenderer().getModelRenderer().tesselateBlock(mc.level, model, s.state, s.pos.above(), pose, buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(type)), false, RandomSource.create(), seed, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    // ------------------------------------------------------------------ the camera

    private static float strength(float partial) {
        float t = clock + partial - kickAt;
        return t < 0 || t > 16 ? 0 : kick * (float) Math.exp(-t * 0.26);
    }

    /** Knocked one way, and back past where it was: a blow, where a shake is a rumble. */
    static void camera(ViewportEvent.ComputeCameraAngles event) {
        float k = Cinematic.isActive() ? 0 : strength((float) event.getPartialTick());
        if (k <= 0.01F) return;
        float t = clock + (float) event.getPartialTick() - kickAt, swing = Mth.cos(t * 1.25F);
        event.setPitch(event.getPitch() + 2.1F * k * swing);
        event.setRoll(event.getRoll() - (2.4F * kickSide + 0.7F) * k * swing);
    }

    static void fov(ViewportEvent.ComputeFov event) { event.setFOV(event.getFOV() * (1 + 0.045 * strength((float) event.getPartialTick()))); }

    static void tick() {
        clock++;
        if (Minecraft.getInstance().level == null) {
            WAVES.clear();
            LATER.clear();
        }
        BLOWS.removeIf(b -> clock - b.at0 > 3);
        WAVES.removeIf(w -> clock - w.at > 24);
        for (int i = LATER.size() - 1; i >= 0; i--) if (LATER.get(i).at <= clock) LATER.remove(i).what.run();
    }

    // ------------------------------------------------------------------ impact frames

    private static boolean inked(float partial) { return shader != null && !broken && !Cinematic.isActive() && clock + partial - lastFrame < WHITE; }

    /** (your hand is drawn after it: not in these two) */
    @SubscribeEvent
    public static void onHand(RenderHandEvent event) { if (inked(event.getPartialTick())) event.setCanceled(true); }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !WAVES.isEmpty()) ripples(event);
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || broken || shader == null) return;
        if (due) {
            due = false;
            lastFrame = clock + event.getPartialTick();
        }
        float t = clock + event.getPartialTick() - lastFrame;
        if (t < 0 || t >= OVER || Cinematic.isActive()) return;
        try {
            frame(event, t);
        } catch (RuntimeException x) {
            broken = true;
            PaponMod.LOG.warn("[papon] impact frames off: {}", x.toString());
        }
    }

    private static void frame(RenderLevelStageEvent event, float t) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
        boolean still = t < WHITE;
        // (the world stands still while it is ink: the same picture for both)
        if (!still || !held) {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            held = still;
        }
        main.bindWrite(true);
        Vec3 o = frameAt.subtract(event.getCamera().getPosition());
        Vector4f p = new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose()).transform(new Vector4f((float) o.x, (float) o.y + 0.6F, (float) o.z, 1));
        boolean seen = p.w > 0.05F;
        float x = seen ? Mth.clamp(p.x / p.w * 0.5F + 0.5F, -0.2F, 1.2F) : 0.5F, y = seen ? Mth.clamp(p.y / p.w * 0.5F + 0.5F, -0.2F, 1.2F) : -0.2F;
        shader.safeGetUniform("Size").set((float) main.width, (float) main.height);
        shader.safeGetUniform("At").set(x, y);
        shader.safeGetUniform("Mode").set(t < INK ? 0F : still ? 1F : 2F);
        shader.safeGetUniform("K").set(Mth.clamp((t - WHITE) / (OVER - WHITE), 0, 1));
        shader.safeGetUniform("Power").set(framePower);
        shader.safeGetUniform("Seed").set(frameSeed);
        shader.safeGetUniform("Hue").set((frameHue >> 16 & 255) / 255F, (frameHue >> 8 & 255) / 255F, (frameHue & 255) / 255F);
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        q.vertex(-1, -1, 0).uv(0, 0).endVertex();
        q.vertex(1, -1, 0).uv(1, 0).endVertex();
        q.vertex(1, 1, 0).uv(1, 1).endVertex();
        q.vertex(-1, 1, 0).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(q.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
