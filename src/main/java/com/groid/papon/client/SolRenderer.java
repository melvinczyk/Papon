package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.Sol;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** What phase three's moves of boss/Sol put in his ring: the calendar stone under all of it (tools/gen_sol_floor.py), the little suns, the cactus. */
final class SolRenderer {
    private SolRenderer() {}

    private static final ResourceLocation STONE = PaponMod.id("textures/entity/fight/piedra.png"), SUN = PaponMod.id("textures/entity/fight/solecito.png");
    /** Each stone's fields and how long they have been as they are: by its id. */
    private static final Map<Integer, float[]> SEEN = new HashMap<>();
    private static final int CUTS = 64;

    static void draw(BossProp p, BossProp.Kind k, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        float age = p.tickCount + partial;
        pose.pushPose();
        switch (k) {
            case PIEDRA -> stone(p, pose, buffers, age);
            case SOLECITO -> sun(pose, buffers, age);
            default -> nopal(p, pose, buffers, light, age);
        }
        pose.popPose();
    }

    // ------------------------------------------------------------------ La Piedra del Sol

    private static void stone(BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        int d = p.delay(), mask = d & 0xFFFFFF;
        boolean gone = (d >>> 24 & 1) != 0;
        if (SEEN.size() > 8) SEEN.clear();
        float[] s = SEEN.computeIfAbsent(p.getId(), i -> new float[]{-1, 0});
        if (s[0] != d) {
            s[0] = d;
            s[1] = age;
        }
        float t = age - s[1], up = Mth.clamp(age / 26, 0, 1), out = Mth.clamp((250 - age) / 14, 0, 1), a = 1 - Mth.square(1 - up);
        a *= out;
        float rx = Coliseum.A - 1, rz = Coliseum.B - 1, y = 0.07F;
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(STONE));
        // it opens out from the middle as it comes up
        for (int i = 0; i < CUTS; i++) {
            float a0 = Mth.TWO_PI * i / CUTS, a1 = Mth.TWO_PI * (i + 1) / CUTS;
            at(vc, m, 0, y, 0, .5F, .5F, a);
            at(vc, m, Mth.cos(a0) * rx * up, y, Mth.sin(a0) * rz * up, .5F + .5F * Mth.cos(a0) * up, .5F + .5F * Mth.sin(a0) * up, a);
            at(vc, m, Mth.cos(a1) * rx * up, y, Mth.sin(a1) * rz * up, .5F + .5F * Mth.cos(a1) * up, .5F + .5F * Mth.sin(a1) * up, a);
            at(vc, m, 0, y, 0, .5F, .5F, a);
        }
        if (mask == 0) return;
        // lit: red, filling out from its middle to its edge as its time goes; the edge of each field bright at once
        float full = Mth.clamp(t / 24, 0, 1), flash = gone ? Mth.clamp(1 - t / 9, 0, 1) : 0, beat = 0.75F + 0.25F * Mth.sin(t * (0.5F + 0.9F * full));
        if (gone && flash <= 0) return;
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        for (int f = 0; f < 24; f++) {
            if ((mask >> f & 1) == 0) continue;
            boolean outer = f >= 8;
            float in = outer ? (float) Sol.INNER : 0.02F, to = outer ? 1 : (float) Sol.INNER, wide = Mth.TWO_PI / (outer ? 16 : 8), from = outer ? wide * (f - 8) : wide * f;
            for (int i = 0; i < (outer ? 4 : 8); i++) {
                float a0 = from + Mth.TWO_PI / 64 * i, a1 = from + Mth.TWO_PI / 64 * (i + 1);
                if (gone) {
                    wall(g, m, a0, a1, in, to, rx, rz, 7.5F * Mth.sin(Mth.PI * Math.min(1, (t + 1.5F) / 10)), flash);
                    patch(g, m, a0, a1, in, to, rx, rz, 0.12F, 1, 0.86F, 0.5F, 0.85F * flash, 0.85F * flash);
                } else {
                    patch(g, m, a0, a1, in, to, rx, rz, 0.1F, 1, 0.22F, 0.05F, 0.3F * beat, 0.42F * beat);
                    patch(g, m, a0, a1, in, Mth.lerp(full, in, to), rx, rz, 0.11F, 1, 0.45F, 0.08F, 0.22F + 0.2F * full, 0.5F * beat);
                    patch(g, m, a0, a1, to - 0.018F, to, rx, rz, 0.12F, 1, 0.75F, 0.3F, 0.9F, 0.9F);
                }
            }
            if (!gone) for (float e : new float[]{from, from + wide - 0.02F}) patch(g, m, e, e + 0.02F, in, to, rx, rz, 0.12F, 1, 0.75F, 0.3F, 0.9F, 0.9F);
        }
    }

    private static void patch(VertexConsumer g, Matrix4f m, float a0, float a1, float in, float to, float rx, float rz, float y, float r, float gr, float b, float near, float far) {
        g.vertex(m, Mth.cos(a0) * in * rx, y, Mth.sin(a0) * in * rz).color(r, gr, b, near).endVertex();
        g.vertex(m, Mth.cos(a0) * to * rx, y, Mth.sin(a0) * to * rz).color(r, gr, b, far).endVertex();
        g.vertex(m, Mth.cos(a1) * to * rx, y, Mth.sin(a1) * to * rz).color(r, gr, b, far).endVertex();
        g.vertex(m, Mth.cos(a1) * in * rx, y, Mth.sin(a1) * in * rz).color(r, gr, b, near).endVertex();
    }

    /** The light standing up off a field as it goes: off both its edges and through its middle. */
    private static void wall(VertexConsumer g, Matrix4f m, float a0, float a1, float in, float to, float rx, float rz, float h, float k) {
        for (float q : new float[]{in, (in + to) / 2, to}) {
            float x0 = Mth.cos(a0) * q * rx, z0 = Mth.sin(a0) * q * rz, x1 = Mth.cos(a1) * q * rx, z1 = Mth.sin(a1) * q * rz;
            g.vertex(m, x0, 0, z0).color(1, 0.72F, 0.22F, 0.75F * k).endVertex();
            g.vertex(m, x1, 0, z1).color(1, 0.72F, 0.22F, 0.75F * k).endVertex();
            g.vertex(m, x1, h, z1).color(1, 0.3F, 0.05F, 0).endVertex();
            g.vertex(m, x0, h, z0).color(1, 0.3F, 0.05F, 0).endVertex();
        }
    }

    private static void at(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, float a) {
        vc.vertex(m, x, y, z).color(1F, 1F, 1F, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    // ------------------------------------------------------------------ Los Soles

    private static void sun(PoseStack pose, MultiBufferSource buffers, float age) {
        float s = 1.5F * Mth.clamp(age / 5, 0.2F, 1) * (1 + 0.06F * Mth.sin(age * 1.3F));
        pose.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(age * 9));
        card(pose, buffers, s, 0, 0.5F);
        pose.popPose();
        pose.translate(0, 0, 0.05F);
        card(pose, buffers, s * 0.66F, 0.5F, 1);
        disc(pose, buffers, s * 1.7F, 0.42F);
    }

    /** One half of its picture: the rays (turning), the face (upright). */
    private static void card(PoseStack pose, MultiBufferSource buffers, float s, float u0, float u1) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(SUN));
        Matrix4f m = pose.last().pose();
        at(vc, m, -s, -s, 0, u1, 1, 1);
        at(vc, m, s, -s, 0, u0, 1, 1);
        at(vc, m, s, s, 0, u0, 0, 1);
        at(vc, m, -s, s, 0, u1, 0, 1);
    }

    private static void disc(PoseStack pose, MultiBufferSource buffers, float r, float a) {
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < 16; i++) {
            float a0 = Mth.TWO_PI * i / 16, a1 = Mth.TWO_PI * (i + 1) / 16;
            g.vertex(m, 0, 0, 0).color(1, 0.72F, 0.25F, a).endVertex();
            g.vertex(m, Mth.cos(a0) * r, Mth.sin(a0) * r, 0).color(1, 0.4F, 0.08F, 0).endVertex();
            g.vertex(m, Mth.cos(a1) * r, Mth.sin(a1) * r, 0).color(1, 0.4F, 0.08F, 0).endVertex();
            g.vertex(m, 0, 0, 0).color(1, 0.72F, 0.25F, a).endVertex();
        }
    }

    /** The light about a thing hung down y from {@code y0}: two crossed sheets of it, soft at their edges. */
    static void halo(PoseStack pose, MultiBufferSource buffers, float x, float mid, float wide, float half, float a) {
        VertexConsumer g = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < 2; i++) for (int s = -1; s <= 1; s += 2) {
            float w = s * wide * 1.9F, dx = i == 0 ? w : 0, dz = i == 0 ? 0 : w - 0.1F;
            g.vertex(m, x, mid + half, 0).color(1, 0.7F, 0.25F, a * 0.5F).endVertex();
            g.vertex(m, x, mid - half, 0).color(1, 0.7F, 0.25F, a).endVertex();
            g.vertex(m, x + dx, mid - half, dz).color(1, 0.4F, 0.08F, 0).endVertex();
            g.vertex(m, x + dx, mid + half, dz).color(1, 0.4F, 0.08F, 0).endVertex();
        }
    }

    // ------------------------------------------------------------------ El Nopal

    private static void nopal(BossProp p, PoseStack pose, MultiBufferSource buffers, int light, float age) {
        float t = age - p.delay();
        if (t < 0) return;
        // up all at once, past itself, and back; shaking before it goes
        float up = t < 3 ? t / 3 * 1.25F : 1 + 0.25F * (float) Math.exp(-(t - 3) * 0.35F) * Mth.cos((t - 3) * 0.9F), late = Mth.clamp((t - 34) / 14, 0, 1);
        float s = 1.35F * (0.85F + (p.getId() * 37 % 10) * 0.035F);
        int lit = LightTexture.pack(Math.max(light >> 4 & 15, 6), Math.max(light >> 20 & 15, 12));
        pose.mulPose(Axis.YP.rotationDegrees(p.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(5 * late * Mth.sin(age * 2.3F)));
        pose.scale(s * (1 + 0.12F * late), s * up, s * (1 + 0.12F * late));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(82 * i));
            if (i == 1) pose.scale(0.72F, 0.72F, 0.72F);
            TrompoRenderer.mesh("nopal", "lit", pose, buffers, lit, OverlayTexture.NO_OVERLAY, 1, 1, 1);
            pose.popPose();
        }
        if (late <= 0) return;
        pose.translate(0, 1.55, 0);
        pose.scale(late * 1.2F, late * 1.2F, late * 1.2F);
        TrompoRenderer.mesh("tuna_flor", "lit", pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }
}
