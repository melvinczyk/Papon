package com.groid.papon.finale.client;

import com.groid.cine.client.CineCamera;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** What the finale needs of the client while it plays (registered with its scenes: only with the Cinematic Engine). */
public final class FinaleEvents {
    private FinaleEvents() {}

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent e) { FinaleLight.stage(e); }

    /** The pack's mobs live a tick at a time for their pictures: no voice of theirs and nothing they would call up comes into the scene. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSound(PlaySoundEvent e) { if (LineCast.living) e.setSound(null); }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) { if (LineCast.living && e.getLevel().isClientSide) e.setCanceled(true); }

    /** The shape every shot was composed in. */
    private static final double SHAPE = 16 / 9.0;

    /**
     * The shot's own angle, after every other mod has had its say (2026-12-22, the user: "The FOV isnt correct in the actual game, like some things are cut off"); and in a window
     * narrower than the picture was composed for, wider by as much, so that nobody at its sides is cut off.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov e) {
        if (!FinaleLight.on || !CineCamera.isActive()) return;
        var w = net.minecraft.client.Minecraft.getInstance().getWindow();
        e.setFOV(fov(CineCamera.fov(), w.getWidth() / (double) Math.max(1, w.getHeight())));
    }

    static double fov(double fov, double aspect) { return aspect >= SHAPE ? fov : Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(fov / 2)) * SHAPE / aspect)); }
}
