package com.groid.papon.client;

import com.groid.papon.boss.BossProp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** What phase four's moves of boss/Mictlan put on the sand: the jaguars, the hurricane's spouts, the burning skull, the candles, the stones out of the sky (meshes of tools/arena_props). */
final class MictlanRenderer {
    private MictlanRenderer() {}

    /** How far a candle's light reaches (boss/Mictlan.LIGHT). */
    private static final float LIGHT = 5.2F;

    static void draw(BossProp p, BossProp.Kind k, PoseStack pose, MultiBufferSource buffers, float partial) {
        float age = p.tickCount + partial;
        pose.pushPose();
        switch (k) {
            case JAGUAR -> jaguar(p, pose, buffers, age);
            case SPOUT -> spout(p, pose, buffers, age);
            case PELOTA -> ball(p, pose, buffers, age);
            case VELA -> candle(p, pose, buffers, age);
            case FIRESTONE -> {
                pose.mulPose(Axis.YP.rotationDegrees(age * 21));
                pose.mulPose(Axis.XP.rotationDegrees(age * 33));
                pose.scale(1.5F, 1.5F, 1.5F);
                pose.translate(0, -0.5F, 0);
                mesh("piedra_fuego", pose, buffers, 1, 1, 1);
                pose.translate(0, 0.5F, 0);
                glow(pose, buffers, 1.1F, 1, 0.45F, 0.1F, 0.55F);
            }
            default -> {}
        }
        pose.popPose();
    }

    private static void mesh(String name, PoseStack pose, MultiBufferSource buffers, float r, float g, float b) {
        TrompoRenderer.mesh(name, "lit", pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b);
    }

    /** Crouched while it waits, its haunches going; then flat out: gathered, stretched, gathered. */
    private static void jaguar(BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        float wait = p.delay(), t = age - wait, up = Mth.clamp(age / 6, 0, 1), s = 1.75F;
        boolean runs = t > 0;
        float g = t * 0.85F, reach = runs ? Mth.sin(g) : 0, off = Mth.clamp((p.devLife() - 0) / 1F, 0, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-p.getYRot()));
        pose.scale(s * up, s * up, s * up * (runs ? 1 + 0.12F * reach : 0.92F));
        float hop = runs ? 0.22F * Math.max(0, Mth.sin(g + 0.6F)) : -0.16F;
        pose.translate(0, hop, runs ? 0 : 0.03F * Mth.sin(age * 2.1F));
        pose.mulPose(Axis.XP.rotationDegrees(runs ? 9 * Mth.sin(g + 1.6F) : -7));
        mesh("jaguar_cuerpo", pose, buffers, 1, 1, 1);
        // the head level whatever its back does; the jaw is in it
        pose.pushPose();
        pose.translate(0, 14.5F / 16, 11F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(runs ? -7 * Mth.sin(g + 1.6F) : 12));
        mesh("jaguar_cabeza", pose, buffers, 1, 1, 1);
        pose.translate(0, 1.5F / 16, 8.2F / 16);
        glow(pose, buffers, 0.34F, 0.35F, 1, 0.55F, 0.8F);
        pose.popPose();
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            float a = runs ? (front ? -62 : 62) * Mth.sin(g + (i % 2) * 0.3F) : front ? -30 : 34;
            pose.pushPose();
            pose.translate((i % 2 == 0 ? 3.2F : -3.2F) / 16, 10F / 16, (front ? 7.5F : -8F) / 16);
            pose.mulPose(Axis.XP.rotationDegrees(a));
            mesh("jaguar_pata", pose, buffers, 1, 1, 1);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0, 13F / 16, -11F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(runs ? 18 * Mth.sin(g) - 10 : -20));
        pose.mulPose(Axis.YP.rotationDegrees(24 * Mth.sin(age * 0.6F)));
        mesh("jaguar_cola", pose, buffers, 1, 1, 1);
        pose.popPose();
    }

    /** A funnel of wind: bands of it round and round, faster below, each layer off the one under it. */
    private static void spout(BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        float in = Mth.clamp(age / 20, 0, 1) * Mth.clamp((98 - age) / 8, 0, 1);
        int rows = 22, cuts = 14;
        for (int i = 0; i < rows; i++) {
            float y0 = i * 0.48F, y1 = y0 + 0.62F, r0 = 0.7F + 0.028F * i * i * 0.42F + 0.06F * i, r1 = r0 + 0.14F;
            float ox = 0.35F * Mth.sin(age * 0.13F + i * 0.28F) * i / 9F, oz = 0.35F * Mth.cos(age * 0.11F + i * 0.28F) * i / 9F, spin = age * (0.62F - i * 0.016F) + i * 0.9F;
            for (int k = 0; k < cuts; k++) {
                float a0 = spin + Mth.TWO_PI * k / cuts, a1 = spin + Mth.TWO_PI * (k + 1) / cuts;
                float s0 = streak(k, i), s1 = streak(k + 1, i), al = in * (0.55F - 0.016F * i);
                float x0 = Mth.cos(a0), z0 = Mth.sin(a0), x1 = Mth.cos(a1), z1 = Mth.sin(a1);
                g.vertex(m, ox + x0 * r0, y0, oz + z0 * r0).color(0.55F, 0.8F, 0.95F, al * s0).endVertex();
                g.vertex(m, ox + x1 * r0, y0, oz + z1 * r0).color(0.55F, 0.8F, 0.95F, al * s1).endVertex();
                g.vertex(m, ox + x1 * r1, y1, oz + z1 * r1).color(0.85F, 0.97F, 1, al * s1 * 0.35F).endVertex();
                g.vertex(m, ox + x0 * r1, y1, oz + z0 * r1).color(0.85F, 0.97F, 1, al * s0 * 0.35F).endVertex();
            }
        }
        // where it stands on the floor: as wide as it hurts
        ring(g, m, 2.4F, 0.05F, 0.6F, 0.9F, 1, 0.75F * in);
    }

    private static float streak(int k, int i) { return 0.25F + 0.75F * Mth.square(Mth.sin((k % 14) * Mth.PI / 14 * 3 + i * 1.7F)); }

    private static void ball(BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        float hot = p.radius(), s = 0.27F + 0.05F * hot;
        pose.mulPose(Axis.YP.rotationDegrees(age * 13));
        pose.mulPose(Axis.XP.rotationDegrees(age * (22 + 16 * hot)));
        SpiritGiantRenderer.drawSkull(pose, buffers, s);
        glow(pose, buffers, 2.1F + 0.9F * hot, 1, 0.55F - 0.3F * hot, 0.12F, 0.5F + 0.3F * hot);
        glow(pose, buffers, 1.2F, 1, 0.85F, 0.4F, 0.4F);
    }

    private static void candle(BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        int how = Math.round(p.radius());
        float up = Mth.clamp(age / 16, 0, 1);
        pose.pushPose();
        pose.scale(1.9F, 1.9F * up * (2 - up), 1.9F);
        pose.mulPose(Axis.YP.rotationDegrees(p.getId() * 71 % 360));
        float dim = how == 0 ? 0.25F : 1;
        mesh("vela", pose, buffers, dim, dim, dim);
        pose.popPose();
        if (how == 0) return;
        // guttering: it jumps, and nearly goes, more and more
        float f = how == 2 ? 0.45F + 0.4F * Mth.sin(age * 2.3F) * Mth.sin(age * 0.9F) : 0.94F + 0.06F * Mth.sin(age * 0.7F);
        f *= Mth.clamp((age - 8) / 14, 0, 1);
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        float r = LIGHT, red = how == 2 ? 0.45F : 0.72F;
        // its light on the floor, and the edge of it plain to see
        for (int i = 0; i < 40; i++) {
            float a0 = Mth.TWO_PI * i / 40, a1 = Mth.TWO_PI * (i + 1) / 40;
            g.vertex(m, 0, 0.06F, 0).color(1, red, 0.28F, 0.6F * f).endVertex();
            g.vertex(m, Mth.cos(a0) * r, 0.06F, Mth.sin(a0) * r).color(1, red * 0.8F, 0.2F, 0.2F * f).endVertex();
            g.vertex(m, Mth.cos(a1) * r, 0.06F, Mth.sin(a1) * r).color(1, red * 0.8F, 0.2F, 0.2F * f).endVertex();
            g.vertex(m, 0, 0.06F, 0).color(1, red, 0.28F, 0.6F * f).endVertex();
        }
        ring(g, m, r, 0.07F, 1, red, 0.25F, 0.85F * f);
        pose.translate(0, 3.55F, 0);
        glow(pose, buffers, 2.6F * f, 1, red, 0.25F, 0.55F);
        flame(pose, buffers, f, age);
    }

    private static void ring(VertexConsumer g, Matrix4f m, float r, float y, float cr, float cg, float cb, float a) {
        for (int i = 0; i < 48; i++) {
            float a0 = Mth.TWO_PI * i / 48, a1 = Mth.TWO_PI * (i + 1) / 48;
            g.vertex(m, Mth.cos(a0) * (r - 0.3F), y, Mth.sin(a0) * (r - 0.3F)).color(cr, cg, cb, 0).endVertex();
            g.vertex(m, Mth.cos(a0) * r, y, Mth.sin(a0) * r).color(cr, cg, cb, a).endVertex();
            g.vertex(m, Mth.cos(a1) * r, y, Mth.sin(a1) * r).color(cr, cg, cb, a).endVertex();
            g.vertex(m, Mth.cos(a1) * (r - 0.3F), y, Mth.sin(a1) * (r - 0.3F)).color(cr, cg, cb, 0).endVertex();
        }
    }

    private static void flame(PoseStack pose, MultiBufferSource buffers, float f, float age) {
        pose.pushPose();
        pose.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        float lean = 0.1F * Mth.sin(age * 0.5F);
        for (int i = 0; i < 2; i++) {
            float w = (i == 0 ? 0.3F : 0.16F) * f, h = (i == 0 ? 1.1F : 0.65F) * f, b = i == 0 ? 0.15F : 0.75F, gr = i == 0 ? 0.6F : 0.95F;
            g.vertex(m, 0, -0.15F, 0).color(1, gr, b, 0.9F).endVertex();
            g.vertex(m, w, h * 0.35F, 0).color(1, gr, b, 0.9F).endVertex();
            g.vertex(m, lean, h, 0).color(1, gr, b, 0.5F).endVertex();
            g.vertex(m, -w, h * 0.35F, 0).color(1, gr, b, 0.9F).endVertex();
        }
        pose.popPose();
    }

    /** A soft ball of light, facing you. */
    private static void glow(PoseStack pose, MultiBufferSource buffers, float r, float cr, float cg, float cb, float a) {
        pose.pushPose();
        // (whatever it hangs in has turned: only where it is and how big matter)
        Matrix4f at = pose.last().pose();
        org.joml.Vector3f o = at.getTranslation(new org.joml.Vector3f());
        PoseStack flat = new PoseStack();
        flat.translate(o.x, o.y, o.z);
        flat.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        Matrix4f m = flat.last().pose();
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        for (int i = 0; i < 20; i++) {
            float a0 = Mth.TWO_PI * i / 20, a1 = Mth.TWO_PI * (i + 1) / 20;
            g.vertex(m, 0, 0, 0).color(cr, cg, cb, a).endVertex();
            g.vertex(m, Mth.cos(a0) * r, Mth.sin(a0) * r, 0).color(cr, cg, cb, 0).endVertex();
            g.vertex(m, Mth.cos(a1) * r, Mth.sin(a1) * r, 0).color(cr, cg, cb, 0).endVertex();
            g.vertex(m, 0, 0, 0).color(cr, cg, cb, a).endVertex();
        }
        pose.popPose();
    }
}
