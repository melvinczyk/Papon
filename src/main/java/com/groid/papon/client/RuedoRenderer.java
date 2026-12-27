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

    /** What each bull was last seen at, since when, how far it leans, its stride so far: by its id. */
    private static final java.util.Map<Integer, float[]> TOROS = new java.util.HashMap<>();
    /** Each pose of it: how far its hindquarters are under it, its pitch, its head down, its front legs out, its hind ones, how high it is off the sand. */
    private static final float[][] POSES = {{0, 3, 12, 0, 0, 0}, {0, 0, 24, 0, 0, 0}, {0, -9, 14, 34, 40, -0.12F}, {0, -13, -14, -38, 34, -0.14F}, {0, -44, 10, -40, 40, 0.1F}, {0, 6, 34, -14, 12, -0.06F}};

    /**
     * El toro (boss/Ruedo.bull). A gallop in two beats, gathered and stretched right out, leaning into where it is going; it paws with all of its neck in it; digs its front feet in and lets its quarters
     * swing round; goes up on its hind legs and comes down with everything; drops its horns and tears them up; and sits down, seeing stars.
     */
    private static void toro(BossProp p, PoseStack pose, MultiBufferSource buffers, int light, float partial, float age) {
        int how = Mth.clamp(Math.round(p.radius()), 0, 5);
        float[] m = TOROS.computeIfAbsent(p.getId(), k -> new float[]{how, age, 0, 0, age, 0, 0, 0, 0, 0});
        if (TOROS.size() > 24) TOROS.clear();
        if (m[0] != how) {
            m[0] = how;
            m[1] = age;
        }
        float dt = Mth.clamp(age - m[4], 0, 3), t = age - m[1], ease = 1 - (float) Math.exp(-0.42F * dt);
        m[4] = age;
        float turn = Mth.wrapDegrees(p.getYRot() - p.yRotO);
        m[2] += (Mth.clamp(turn * 1.5F, -26, 26) - m[2]) * ease;
        float speed = (float) p.getDeltaMovement().horizontalDistance();
        m[3] += dt * (how == 1 ? 0.55F + 0.35F * speed : 0);
        float[] q = POSES[how].clone();
        float roll = m[2], yaw = 0, nod = 0, shake = 0, breath = Mth.sin(age * 0.22F), stretch = 1;
        float[] leg = new float[4];
        switch (how) {
            case 1 -> {
                float g = m[3], reach = Mth.sin(g);
                q[5] = 0.34F * Math.max(0, Mth.sin(g + 0.5F));
                q[1] = 11 * Mth.sin(g + 1.6F);
                q[2] = 26 - 10 * Mth.sin(g + 1.6F);
                stretch = 1 + 0.09F * reach;
                for (int i = 0; i < 4; i++) leg[i] = (i < 2 ? -58 : 58) * Mth.sin(g + (i % 2 == 0 ? 0 : 0.35F));
            }
            case 0 -> {
                // a foreleg raking the sand, the neck going down with it
                float r = age * 0.62F, rake = Math.max(0, Mth.sin(r));
                leg[0] = -46 * rake + 30 * Math.max(0, -Mth.sin(r));
                q[2] += 14 * rake;
                q[1] += 3 * rake;
                yaw = 8 * Mth.sin(age * 0.21F);
                stretch = 1 + 0.015F * breath;
            }
            case 2 -> {
                float slam = (float) Math.exp(-t * 0.35F);
                stretch = 1 - 0.24F * slam;
                roll += 6 * Mth.sin(age * 0.42F);
                yaw = 26 * Mth.sin(age * 0.42F + 1);
                nod = 12 * Mth.cos(age * 0.42F + 1);
            }
            case 3 -> {
                roll *= 1.35F;
                shake = 2.2F * Mth.sin(age * 2.7F);
            }
            case 4 -> {
                // up, pawing at the air; and down at 20
                float up = Mth.clamp(t / 9, 0, 1), down = Mth.clamp((t - 16) / 4, 0, 1);
                up = up * up * (3 - 2 * up) * (1 - down * down);
                float hit = t > 20 ? (float) Math.exp(-(t - 20) * 0.4F) : 0;
                q = new float[]{0, -48 * up + 9 * hit, 16 * up + 20 * down * hit, -30 * up, 44 * up, 0.12F * up - 0.2F * hit};
                leg[0] = 34 * Mth.sin(age * 0.8F) * up;
                leg[1] = -34 * Mth.sin(age * 0.8F) * up;
                stretch = 1 - 0.12F * hit;
            }
            default -> {
                // right down, and round, and up at 16
                float down = Mth.clamp(t / 10, 0, 1), up = Mth.clamp((t - 12) / 4, 0, 1), rest = Mth.clamp((t - 17) / 6, 0, 1);
                up = up * up * (1 - rest);
                down *= 1 - Mth.clamp((t - 12) / 4, 0, 1);
                q = new float[]{0, 11 * down - 17 * up, 44 * down - 52 * up, -16 * down + 20 * up, 14 * down + 16 * up, -0.1F * down + 0.12F * up};
                yaw = -34 * down + 38 * up;
                roll += 12 * up;
            }
        }
        // into each from the last
        for (int i = 0; i < 5; i++) m[5 + i] += (q[i + 1] - m[5 + i]) * (how == 1 ? 1 - (float) Math.exp(-1.2F * dt) : how >= 4 ? 1 - (float) Math.exp(-1.6F * dt) : ease);
        float s = 1.95F;
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, p.yRotO, p.getYRot())));
        pose.translate(0, m[9], 0);
        pose.scale(s, s, s);
        // about its hind feet
        pose.translate(0, 0, -9 / 16F);
        pose.mulPose(Axis.ZP.rotationDegrees(roll + shake));
        pose.mulPose(Axis.XP.rotationDegrees(m[5]));
        pose.translate(0, 0, 9 / 16F);
        pose.pushPose();
        float thin = 1 / Mth.sqrt(stretch);
        pose.translate(0, 0.75, 0);
        pose.scale(thin, thin, stretch);
        pose.translate(0, -0.75, 0);
        mesh("toro_body", pose, buffers, light);
        pose.translate(0, 18 / 16F, 11 / 16F);
        pose.mulPose(Axis.XP.rotationDegrees(m[6] + nod));
        pose.mulPose(Axis.YP.rotationDegrees(yaw - roll * 0.5F));
        pose.mulPose(Axis.ZP.rotationDegrees(-roll * 0.6F));
        mesh("toro_head", pose, buffers, light);
        pose.popPose();
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2, right = i % 2 == 0;
            pose.pushPose();
            pose.translate((right ? -1 : 1) * (front ? 5 : 4) / 16F, 11.5F / 16, (front ? 6 : -9) / 16F * stretch);
            // (reared up its hind legs still stand)
            pose.mulPose(Axis.XP.rotationDegrees((front ? m[7] : m[8]) + leg[i]));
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
