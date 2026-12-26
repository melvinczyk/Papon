package com.groid.papon.client;

import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * What he holds that is not part of him (meshes of tools/fight_props), in phase one: the bell of his counter on his left palm, upright whatever his arm does; a bottle of salsa in each fist.
 * His hands are caught as his bones are drawn ({@link #bone}), and what is in them drawn when he is done.
 */
final class Held {
    private Held() {}

    private static final Matrix4f[] HAND = {new Matrix4f(), new Matrix4f()};
    private static final boolean[] SEEN = new boolean[2];
    /** (tools/gen_boss_anims: hand_r, hand_l; GeckoLib's x is the file's the other way about.) */
    private static final float[] X = {10 / 16F, -10 / 16F};

    static void bone(PaponBossEntity b, String name, PoseStack pose) {
        int i = name.equals("hand_r") ? 0 : name.equals("hand_l") ? 1 : -1;
        if (i < 0) return;
        HAND[i].set(pose.last().pose());
        SEEN[i] = true;
    }

    static void draw(PaponBossEntity b, float partial, MultiBufferSource buffers, int light) {
        BossState s = b.getBossState();
        float t = b.ticksInState() + partial;
        switch (s) {
            case ORDEN, ORDEN_IZQ, ORDEN_DER, ORDEN_TODO -> bell(b, s, t, partial, 1, buffers, light);
            case ORDEN_VA -> bell(b, s, t, partial, 1 - Mth.clamp((t - 2) / 3, 0, 1), buffers, light);
            case SALSAS -> bottles(Mth.clamp((t - 3) / 3, 0, 1), t > 9 && t < 35 ? 1 : 0, t, buffers, light);
            case SALSA_ROJA, SALSA_VERDE, SALSA_BOIL -> bottles(1, 0, t, buffers, light);
            case SALSAS_FIN -> bottles(1 - Mth.clamp((t - 4) / 2, 0, 1), 0, t, buffers, light);
            default -> {}
        }
        SEEN[0] = SEEN[1] = false;
    }

    private static void bell(PaponBossEntity b, BossState s, float t, float partial, float size, MultiBufferSource buffers, int light) {
        if (!SEEN[1] || size <= 0) return;
        if (s == BossState.ORDEN) size *= Mth.clamp((t - 4) / 3, 0, 1);
        // its foot in his palm, and it stands: his hand says where, and nothing else
        Matrix4f at = new Matrix4f(HAND[1]).translate(X[1], 2.2F / 16, 0);
        org.joml.Vector3f p = at.getTranslation(new org.joml.Vector3f());
        PoseStack pose = new PoseStack();
        pose.translate(p.x, p.y, p.z);
        pose.mulPoseMatrix(new Matrix4f(new org.joml.Matrix3f(com.mojang.blaze3d.systems.RenderSystem.getInverseViewRotationMatrix()).transpose()));
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, b.yBodyRotO, b.yBodyRot)));
        // rung, it jumps
        float rung = s == BossState.ORDEN_TODO && t >= 6 ? t - 6 : t - 3;
        if (s != BossState.ORDEN && s != BossState.ORDEN_VA && rung >= 0) {
            float k = (float) Math.exp(-rung * 0.5F);
            pose.mulPose(Axis.ZP.rotationDegrees(9 * k * Mth.sin(rung * 2.6F)));
            size *= 1 + 0.16F * k * Mth.cos(rung * 2.2F);
        }
        size *= BELL;
        pose.scale(size, size, size);
        TrompoRenderer.mesh("kitchen_bell", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }

    private static final float BELL = 0.95F, BOTTLE = 0.85F;

    private static void bottles(float size, float squeezed, float t, MultiBufferSource buffers, int light) {
        if (size <= 0) return;
        for (int i = 0; i < 2; i++) {
            if (!SEEN[i]) continue;
            PoseStack pose = new PoseStack();
            pose.mulPoseMatrix(HAND[i]);
            // the nozzle on past the end of his arm (its middle in his fist)
            pose.translate(X[i], 1.5F / 16, 0);
            float k = BOTTLE * size, in = 1 - 0.12F * squeezed * (0.5F + 0.5F * Mth.sin(t * 2.1F + i));
            pose.scale(k * in, k, k * (2 - in));
            pose.translate(0, -5F / 16, 0);
            TrompoRenderer.mesh(i == 0 ? "salsa_bottle_red" : "salsa_bottle_green", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        }
    }
}
