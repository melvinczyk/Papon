package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * The light of a season over the picture, while the world has nobody (boss/DeathScene.year): hot, cold, both, one down each side of the throne; the sun gone; and the
 * morning. Each is a colour the whole picture is multiplied by (twice it: a half changes nothing). The halves meet where the plane through the middle of the throne is on
 * the screen, which every camera of theirs stands in.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class YearFx {
    private YearFx() {}

    private static final float[] HOT = {1.34F, 1.12F, 0.74F}, COLD = {0.46F, 0.64F, 1.16F}, DUSK = {0.16F, 0.13F, 0.24F}, DAWN = {1.20F, 1.00F, 0.82F};
    /** Half of the seam between them, of the picture's width. */
    public static final float SEAM = 0.012F;

    /** What the summer side of the picture is multiplied by, and the winter side. */
    public static float[][] tint(DeathScene.Year y) {
        float[][] out = new float[2][3];
        for (int i = 0; i < 3; i++) {
            float all = Mth.lerp(Math.abs(y.cold()), 1, y.cold() > 0 ? COLD[i] : HOT[i]) * Mth.lerp(y.dawn(), 1, DAWN[i]) * Mth.lerp(y.dusk(), 1, DUSK[i]);
            out[0][i] = all * Mth.lerp(y.halves(), 1, HOT[i]);
            out[1][i] = all * Mth.lerp(y.halves(), 1, COLD[i]);
        }
        return out;
    }

    /** Where the seam is at the foot of the picture and at the head of it (-1 .. 1), summer on the left if the third is more than 0: two places of the throne's plane, seen. */
    public static float[] seam(Matrix4f clip) {
        Vector4f a = clip.transform(new Vector4f(0, 0, -30, 1)), b = clip.transform(new Vector4f(0, 20, -47, 1)), w = clip.transform(new Vector4f(-8, 6, -40, 1));
        if (a.w <= 0.05F || b.w <= 0.05F) return new float[]{0, 0, 1};
        float ax = a.x / a.w, ay = a.y / a.w, bx = b.x / b.w, by = b.y / b.w, k = Math.abs(by - ay) < 1e-4F ? 0 : (bx - ax) / (by - ay);
        return new float[]{ax + k * (-1 - ay), ax + k * (1 - ay), w.w > 0 && w.x / w.w > ax ? -1 : 1};
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        PaponBossEntity b = DeathFx.boss();
        if (b == null) return;
        DeathScene.Year y = DeathScene.year(b.getBossState(), b.ticksInState() + event.getPartialTick());
        if (y.nothing()) return;
        Vec3 o = Cinematic.arenaMiddle(b).subtract(event.getCamera().getPosition());
        float[] seam = seam(new Matrix4f(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose()).translate((float) o.x, (float) o.y, (float) o.z));
        float[][] c = tint(y);
        float[] left = c[seam[2] > 0 ? 0 : 1], right = c[seam[2] > 0 ? 1 : 0];
        Matrix4f was = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.setProjectionMatrix(new Matrix4f(), com.mojang.blaze3d.vertex.VertexSorting.ORTHOGRAPHIC_Z);
        var view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.SRC_COLOR);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder q = Tesselator.getInstance().getBuilder();
        q.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float s = SEAM * 2;
        strip(q, -3, -3, seam[0] - s, seam[1] - s, left, left);
        strip(q, seam[0] - s, seam[1] - s, seam[0] + s, seam[1] + s, left, right);
        strip(q, seam[0] + s, seam[1] + s, 3, 3, right, right);
        BufferUploader.drawWithShader(q.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(was, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
    }

    private static void strip(BufferBuilder q, float x0, float x1, float x2, float x3, float[] a, float[] b) {
        q.vertex(x1, 1, 0).color(a[0] / 2, a[1] / 2, a[2] / 2, 1).endVertex();
        q.vertex(x0, -1, 0).color(a[0] / 2, a[1] / 2, a[2] / 2, 1).endVertex();
        q.vertex(x2, -1, 0).color(b[0] / 2, b[1] / 2, b[2] / 2, 1).endVertex();
        q.vertex(x3, 1, 0).color(b[0] / 2, b[1] / 2, b[2] / 2, 1).endVertex();
    }
}
