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
            case CORRIDA -> cape(b, t, partial, Mth.clamp((t - 6) / 4, 0, 1), buffers, light);
            // the stand's own hot sauce, in the left (its handle put away: BossModel.qte)
            case QTE_HOLD -> { if (sauce(b)) bottle(1, 0, 1, QteGame.look == 1 ? 1 : 0, t, buffers, light); }
            case QTE_FAIL -> { if (sauce(b) && t < 28) bottle(1, 0, 1, 1, t, buffers, light); }
            case RALLADOR -> grater(Mth.clamp((t - 2) / 4, 0, 1) * Mth.clamp((66 - t) / 4, 0, 1), buffers, light);
            case PUNO_PURE -> fist(t, buffers, light);
            case P3_MACHETE -> machete(Mth.clamp((t - 3) / 5, 0, 1) * Mth.clamp((97 - t) / 5, 0, 1), t, buffers);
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

    /** The cape: off his right fist, hanging as cloth does whatever his arm is at, swung a little by what he does with it. */
    private static void cape(PaponBossEntity b, float t, float partial, float size, MultiBufferSource buffers, int light) {
        if (!SEEN[0] || size <= 0) return;
        org.joml.Vector3f p = new Matrix4f(HAND[0]).translate(X[0], 1.5F / 16, 0).getTranslation(new org.joml.Vector3f());
        PoseStack pose = new PoseStack();
        pose.translate(p.x, p.y, p.z);
        pose.mulPoseMatrix(new Matrix4f(new org.joml.Matrix3f(com.mojang.blaze3d.systems.RenderSystem.getInverseViewRotationMatrix()).transpose()));
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, b.yBodyRotO, b.yBodyRot)));
        pose.mulPose(Axis.YP.rotationDegrees(16 * Mth.sin(t * 0.16F)));
        pose.mulPose(Axis.XP.rotationDegrees(9 * Mth.sin(t * 0.16F + 1)));
        pose.scale(1.25F * size, 1.25F * size, 1.25F * size);
        pose.translate(-0.9, 0, 0.1);
        TrompoRenderer.mesh("capote", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }

    /** The grater, by its handle, on past the end of his right arm. */
    private static void grater(float size, MultiBufferSource buffers, int light) {
        if (!SEEN[0] || size <= 0) return;
        PoseStack pose = new PoseStack();
        pose.mulPoseMatrix(HAND[0]);
        pose.translate(X[0], 1.5F / 16, 0);
        pose.scale(1.55F * size, 1.55F * size, 1.55F * size);
        pose.translate(0, -30.6F / 16, 0);
        TrompoRenderer.mesh("rallador", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }

    /** El Puño de Puré: the fist of mash on the end of his right arm, swelling a gulp at a time, gone into the sand (boss/Bronca). */
    private static void fist(float t, MultiBufferSource buffers, int light) {
        if (!SEEN[0] || t < 1 || t >= 63) return;
        float grow = Mth.clamp((t - 1) / 17, 0, 1), k = 0.45F + 0.9F * grow + (t < 18 ? 0.07F * Mth.sin(t * 1.6F) : 0), hit = t >= 38 ? (float) Math.exp(-(t - 38) * 0.35F) : 0;
        PoseStack pose = new PoseStack();
        pose.mulPoseMatrix(HAND[0]);
        pose.translate(X[0], 0, 0);
        pose.scale(k * (1 + 0.3F * hit), k * (1 - 0.3F * hit), k * (1 + 0.3F * hit));
        TrompoRenderer.mesh("puno", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }

    /** El Machete del Sol: a blade of light on past his right fist, growing out of it; it flares as it cuts (boss/Sol). */
    private static void machete(float size, float t, MultiBufferSource buffers) {
        if (!SEEN[0] || size <= 0) return;
        PoseStack pose = new PoseStack();
        pose.mulPoseMatrix(HAND[0]);
        pose.translate(X[0], 1.5F / 16, 0);
        float k = 1.5F * (0.35F + 0.65F * size), flare = Math.max(Math.max(0, 1 - Math.abs(t - 22) / 5), Math.max(Math.max(0, 1 - Math.abs(t - 47) / 6), Math.max(0, 1 - Math.abs(t - 74) / 6)));
        pose.scale(k, k * size, k);
        TrompoRenderer.mesh("machete_sol", "lit", pose, buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        SolRenderer.halo(pose, buffers, 0, -1.75F, 0.24F + 0.2F * flare, 1.7F, 0.3F + 0.35F * flare + 0.05F * Mth.sin(t * 1.7F));
    }

    private static final float BELL = 0.95F, BOTTLE = 0.85F;

    /** Phase one's Last Call: he has the red bottle in his fist, not the tequila. */
    static boolean sauce(PaponBossEntity b) { return !b.isRisen() && !b.isPhaseTwo() && b.qteKind() == 1; }

    private static void bottles(float size, float squeezed, float t, MultiBufferSource buffers, int light) {
        if (size <= 0) return;
        for (int i = 0; i < 2; i++) bottle(i, i, size, squeezed, t, buffers, light);
    }

    private static void bottle(int i, int which, float size, float squeezed, float t, MultiBufferSource buffers, int light) {
        if (SEEN[i]) {
            PoseStack pose = new PoseStack();
            pose.mulPoseMatrix(HAND[i]);
            // the nozzle on past the end of his arm (its middle in his fist)
            pose.translate(X[i], 1.5F / 16, 0);
            float k = BOTTLE * size, in = 1 - 0.12F * squeezed * (0.5F + 0.5F * Mth.sin(t * 2.1F + i));
            pose.scale(k * in, k, k * (2 - in));
            pose.translate(0, -5F / 16, 0);
            TrompoRenderer.mesh(which == 0 ? "salsa_bottle_red" : "salsa_bottle_green", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        }
    }
}
