package com.groid.papon.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A lamp beside the camera on whoever a cutscene is about. The game lights every body from straight above, so a face as big as his went dark brown
 * whenever he leaned over you or turned from the sun; in a cutscene his light comes over the camera's shoulder instead. Only which way the light
 * comes from: how bright the place is stays the place's own. (2026-12-25: his band, the stands, you and what lies on the sand have it too: by day
 * they were brown on every side that was not up, beside him.)
 */
final class KeyLight {
    // as the camera sees: x right, y up, z towards it
    private static final Vector3f KEY = new Vector3f(-0.35F, 0.45F, 0.82F).normalize(), TOP = new Vector3f(0.25F, 0.95F, 0.2F).normalize();

    private KeyLight() {}

    /** Before he is drawn: true if the lamp is on, and then {@link #off} after. */
    static boolean on(MultiBufferSource buffers) {
        if (!Cinematic.isActive() || Cinematic.qteActive() || !(buffers instanceof MultiBufferSource.BufferSource b)) return false;
        b.endBatch();                  // what was drawn before him keeps its own light
        RenderSystem.setShaderLights(KEY, TOP);
        return true;
    }

    static void off(MultiBufferSource buffers) {
        if (buffers instanceof MultiBufferSource.BufferSource b) b.endBatch();
        Matrix4f view = new Matrix4f(new Matrix3f(RenderSystem.getInverseViewRotationMatrix()).invert());
        var level = Minecraft.getInstance().level;
        if (level != null && level.effects().constantAmbientLight()) Lighting.setupNetherLevel(view);
        else Lighting.setupLevel(view);
    }
}
