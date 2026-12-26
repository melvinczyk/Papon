package com.groid.papon.client;

import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What phase two's moves of boss/Ruedo put on the sand (meshes of tools/arena_props). */
final class RuedoRenderer {
    private RuedoRenderer() {}

    static void draw(BossProp p, BossProp.Kind k, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        float age = p.tickCount + partial;
        pose.pushPose();
        switch (k) {
            case TORO -> toro(p, pose, buffers, light, partial, age);
            case PESTLE -> {
                pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, p.yRotO, p.getYRot())));
                pose.scale(9.6F, 6.2F, 9.6F);
                mesh("tejolote", pose, buffers, light);
            }
            case SHAKER -> {
                // upside down, its lid here, shaken
                float grow = Mth.clamp(age / 9, 0, 1), s = 4.6F * grow * (2 - grow);
                pose.mulPose(Axis.ZP.rotationDegrees(180 + 9 * Mth.sin(age * 1.1F)));
                pose.mulPose(Axis.XP.rotationDegrees(7 * Mth.cos(age * 0.9F)));
                pose.scale(s, s, s);
                pose.translate(0, -2, 0);
                mesh("salero", pose, buffers, light);
            }
            case SALT_PILLAR -> {
                float up = Math.max(0, 1 - age / BossProp.SALT_DROP);
                pose.translate(0, up * 26, 0);
                pose.mulPose(Axis.YP.rotationDegrees(p.getId() * 67 % 360));
                pose.scale(1.35F, 1.35F, 1.35F);
                mesh("sal_pilar", pose, buffers, light);
            }
            case SPEAR -> {
                float s = 1.4F;
                if (p.radius() == 0) {
                    // point first along its flight, turning about itself
                    Vec3 v = p.getDeltaMovement();
                    float yaw = (float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG), pitch = (float) (Mth.atan2(v.horizontalDistance(), -v.y) * Mth.RAD_TO_DEG);
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                    pose.mulPose(Axis.XP.rotationDegrees(-pitch));
                    pose.mulPose(Axis.YP.rotationDegrees(age * 40));
                } else {
                    // it stands there, still shivering; shaking again before it goes
                    float t = age - 17, left = 88 - 14 - t, shiver = t < 14 ? 7 * (1 - t / 14) : left < 12 ? 5 : 0;
                    pose.mulPose(Axis.YP.rotationDegrees(p.delay() * 137));
                    pose.mulPose(Axis.XP.rotationDegrees(12 + shiver * Mth.sin(age * 2.6F)));
                    pose.translate(0, -0.35, 0);
                }
                pose.scale(s, s, s);
                mesh("banderilla", pose, buffers, light);
            }
            case SHAVING -> {
                float grow = Math.min(1, 0.4F + age / 7);
                pose.mulPose(Axis.YP.rotationDegrees(-p.getYRot()));
                pose.translate(0, 0.15 + 0.12 * Mth.sin(age * 1.3F), 0);
                pose.mulPose(Axis.ZP.rotationDegrees(p.delay() > 0 ? 0 : 14 * Mth.sin(age * 0.9F)));
                pose.scale(2.4F * grow, 2.2F * grow, 2.0F * grow);
                mesh("viruta", pose, buffers, light);
            }
            default -> {}
        }
        pose.popPose();
    }

    private static void toro(BossProp p, PoseStack pose, MultiBufferSource buffers, int light, float partial, float age) {
        int how = Math.round(p.radius());
        float s = 1.75F, run = how == 1 ? 1 : 0, gait = age * 0.95F, bob = run * Math.abs(Mth.sin(gait)) * 0.16F;
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, p.yRotO, p.getYRot())));
        pose.translate(0, bob, 0);
        // running he pitches like a boat; dazed he sways
        pose.mulPose(Axis.XP.rotationDegrees(run * 7 * Mth.sin(gait + 0.6F)));
        if (how == 2) pose.mulPose(Axis.ZP.rotationDegrees(7 * Mth.sin(age * 0.5F)));
        pose.scale(s, s, s);
        mesh("toro_body", pose, buffers, light);
        pose.pushPose();
        pose.translate(0, 18 / 16F, 11 / 16F);
        // the horns down when he means it
        float down = how == 1 ? 26 : how == 0 ? 14 + 8 * Mth.sin(age * 0.45F) : 8;
        pose.mulPose(Axis.XP.rotationDegrees(down));
        if (how == 2) pose.mulPose(Axis.ZP.rotationDegrees(18 * Mth.sin(age * 0.5F + 1)));
        else if (how == 0) pose.mulPose(Axis.YP.rotationDegrees(9 * Mth.sin(age * 0.3F)));
        mesh("toro_head", pose, buffers, light);
        pose.popPose();
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2, right = i % 2 == 0;
            pose.pushPose();
            pose.translate((right ? -1 : 1) * (front ? 5 : 4) / 16F, 11.5F / 16, (front ? 6 : -9) / 16F);
            float swing = how == 1 ? 46 * Mth.sin(gait + (front ? 0 : 2.2F) + (right ? 0 : 0.5F)) : how == 0 && front && right ? -34 * Math.max(0, Mth.sin(age * 0.9F)) : 0;
            pose.mulPose(Axis.XP.rotationDegrees(swing));
            mesh("toro_leg", pose, buffers, light);
            pose.popPose();
        }
    }

    /** El Remolino: what the wind has picked up, going round him. */
    static void around(PaponBossEntity b, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (b.getBossState() != BossState.REMOLINO) return;
        float t = b.ticksInState() + partial, up = Mth.clamp((t - 10) / 12, 0, 1) * Mth.clamp((110 - t) / 8, 0, 1);
        if (up <= 0) return;
        for (int i = 0; i < 18; i++) {
            float h = (i * 0.618F + t * 0.012F) % 1, a = i * 137.5F + t * (34 - 10 * h);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-a));
            pose.translate(0, 0.3 + 4.4 * h, (1.5 + 1.7 * h) * up);
            pose.mulPose(Axis.ZP.rotationDegrees(80));
            pose.mulPose(Axis.XP.rotationDegrees(18 * Mth.sin(i)));
            float s = 0.62F * up * Math.min(1, 6 * Math.min(h, 1 - h));
            pose.scale(s, s, s);
            pose.translate(0, -1.4, 0);
            mesh(i % 3 == 0 ? "viruta" : "banderilla", pose, buffers, light);
            pose.popPose();
        }
    }

    private static void mesh(String name, PoseStack pose, MultiBufferSource buffers, int light) {
        // (in the sun of his ring: never a black block out of a corner of it)
        int sky = Math.max(light >> 20 & 15, 12), block = Math.max(light >> 4 & 15, 6);
        TrompoRenderer.mesh(name, "lit", pose, buffers, LightTexture.pack(block, sky), OverlayTexture.NO_OVERLAY, 1, 1, 1);
    }
}
