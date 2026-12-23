package com.groid.papon.finale.client;

import com.groid.papon.finale.Road;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/**
 * El Gigante's hand in Act II (Road.hand): its forearm out of the hill and its hand, curling with the grip (or a fist with the middle
 * finger cocked for the flick), the thumb up for the thumbs up. The animatic draws a stand-in (tools/finale_mobs.hand).
 */
final class LaMano {
    private LaMano() {}


    /** Its size here: the hand as long as the box hand it replaces (wrist to fingertip ~8 blocks; the fight's is 1.25). */
    private static final float SCALE = 0.88F;

    /**
     * (2026-12-18, the user: "you need to use El Gigante's real hand") drawn with the giant's own bone (SpiritGiantRenderer.drawHand):
     * the same shapes, paint and blue shell as in the fight. The grip and the flick as before: each finger's curl from Road.Hand, a
     * joint's turn the same as the box hand's (62 degrees a joint at 1).
     */
    static void draw(Road.Hand h, PoseStack pose, MultiBufferSource buffers, Vec3 cam) {
        if (!h.shown()) return;
        double yaw = Math.toRadians(h.yaw());
        Vec3 f = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        boolean flicking = h.yaw() < 45;
        double g = h.grip(), fl = h.flick(), th = h.thumb();
        float[] curls = new float[4];
        for (int i = 0; i < 4; i++) {
            double c = flicking ? Math.max(i != 1 ? 1.0 : 1.15 * (1 - fl), th * 1.2) : 0.15 + 0.95 * g;
            curls[i] = (float) Math.min(2.2, c * Math.toRadians(62) / 0.55);
        }
        float splay = (float) (flicking ? 0.3 : 0.9 - 0.5 * g);
        pose.pushPose();
        com.groid.papon.client.SpiritGiantRenderer.drawHand(pose, buffers, cam, h.root(), h.wrist(), f, SCALE, curls, splay, (float) th, 40);
        pose.popPose();
    }
}
