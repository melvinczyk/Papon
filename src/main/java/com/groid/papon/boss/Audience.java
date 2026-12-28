package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * You, in the scenes between the truck and his death (2026-12-28, the user: "the player model isnt shown so hes talking to no one, like in phase 2 and 3"; it was left out of them on purpose until then). One
 * mark, the place he has always looked at when he says "you" ({@link AuraScene#YOU}); everybody who is there sees themselves on it (client/EndPose), and only in the shots that have room for it: never
 * between the camera and his face, never up against the lens. A shot decides that as it is cut to, and keeps to it.
 */
public final class Audience {
    private Audience() {}

    public static final Vec3 MARK = AuraScene.YOU;
    /** Shots that begin with room for you and do not end with it (Cinematic's panels). */
    private static final Set<Integer> NOT = Set.of(602, 608, 653);
    private static final float[] SWORD = {4, 0, 7}, FREE = {-6, 0, -6};

    /** One of the scenes that has you in it, at this moment of it. */
    public static boolean on(BossState s, int panel) {
        if (NOT.contains(panel)) return false;
        return s == BossState.P3_KNOCKBACK || SaltScene.on(s) || WakeScene.on(s) || AuraScene.on(s) || TaleScene.on(s)
                // (not in the dark of his song, nor in the way of his car)
                || GodScene.on(s) && s != BossState.P3_BLACKOUT && s != BossState.P3_SERENADE && (s != BossState.P3_SHOWCAR || panel >= 447)
                || s == BossState.P4_BRETHREN || s == BossState.P4_BOW || s == BossState.P4_SERPENTS || s == BossState.P4_TALKING;
    }

    /** Whether a camera at {@code eye} has room for somebody at {@code at} without losing his {@code face}. */
    public static boolean room(Vec3 eye, Vec3 at, Vec3 him, Vec3 face, boolean his) {
        double near = Math.hypot(eye.x - at.x, eye.z - at.z);
        if (near < 1.5 || Math.hypot(him.x - at.x, him.z - at.z) < 1.5) return false;
        if (his) return true;
        Vec3 to = face.subtract(eye);
        double far = Math.hypot(to.x, to.z);
        if (far < 1e-3) return true;
        double k = ((at.x - eye.x) * to.x + (at.z - eye.z) * to.z) / (far * far);
        if (k <= 0 || k >= 1) return true;                                // behind us, or past him
        Vec3 p = eye.add(to.scale(k));
        // the line to his face, where it goes by you: over your head, or an arm and some past your shoulder (more, the nearer you are to the lens)
        return p.y > at.y + 2.1 + 0.25 * (1 - k) || Math.hypot(p.x - at.x, p.z - at.z) > 0.5 + 0.55 * k * far / Math.max(1, far);
    }

    /** How you stand on it: up at him, breathing, what you fight with let down. */
    public static DeathScene.You stand(Vec3 at, Vec3 him, Vec3 face, float t) {
        float yaw = (float) (Mth.atan2(him.z - at.z, him.x - at.x) * Mth.RAD_TO_DEG) - 90F;
        double flat = Math.max(0.5, Math.hypot(him.x - at.x, him.z - at.z));
        float pitch = Mth.clamp((float) -(Mth.atan2(face.y - at.y - 1.62, flat) * Mth.RAD_TO_DEG), -50, 25), breath = Mth.sin(t * 0.09F) * 1.2F;
        return new DeathScene.You(at, yaw, 0, pitch, 0, 0, new float[]{SWORD[0] + breath, 0, SWORD[2]}, new float[]{FREE[0] - breath, 0, FREE[2]}, 0, 0);
    }
}
