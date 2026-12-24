package com.groid.papon.finale;

import com.groid.cine.scene.ActiveScene;
import com.groid.cine.scene.SceneSpec;
import com.groid.papon.PaponMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collection;

/**
 * Act I's director (server; needs the Cinematic Engine: only reached through {@link Ofrenda#available}). Builds the set in
 * {@code papon:finale}, ferries the viewers there and back, and runs the clock. Everything that moves (the mourners, his ghost, the
 * old van, the ticket) is the client's, drawn from the blocking ({@link OfrendaBlocking}) on the scene's clock: client/OfrendaScript.
 */
public final class OfrendaScene {
    private OfrendaScene() {}

    /** Starts Act I for {@code viewers}; {@code after} runs once it is over and they are back where they were. */
    @Nullable
    public static ActiveScene play(MinecraftServer server, Collection<ServerPlayer> viewers, @Nullable Runnable after) {
        ServerLevel level = FinaleSet.level(server);
        if (level == null) {
            PaponMod.LOG.error("[finale] no papon:finale level: the scene cannot play");
            return null;
        }
        FinaleSet.ensure(level);
        FinaleSet.lamp = 0;
        // the viewers wait out of shot, by the road (spectators: never seen), close enough to have the whole lot loaded
        Vec3 view = new Vec3(FinaleSet.ROAD_X - 6, 70, 30);
        java.util.List<ServerPlayer> watching = java.util.List.copyOf(viewers);
        SceneSpec spec = SceneSpec.of(level, Ofrenda.KEY, FinaleSet.ALTAR, 0F, Ofrenda.END)
                .ticker((scene, t) -> follow(level, watching, t))
                .onEnd(() -> {
                    if (after != null) after.run();
                })
                .audience(SceneSpec.Audience.LISTED).players(viewers).ferry(true).viewPoint(view).range(512);
        return spec.start();
    }

    /** The running finale jumps on to tick {@code to} (forward only). */
    public static boolean seek(int to) {
        for (ActiveScene s : java.util.List.copyOf(com.groid.cine.scene.SceneManager.active())) {
            if (s.key.equals(Ofrenda.KEY)) return com.groid.cine.scene.SceneManager.seek(s, to);
        }
        return false;
    }

    /** How high over the van the ferried viewers ride along in Act II (out of every shot: the camera never looks that far up). */
    private static final double RIDE_UP = 70;

    /**
     * Act II goes 500 blocks down the road, past the reach of the chunks loaded round where the viewers wait: from the cut to the road
     * the ferried viewers (spectators, never seen) are carried along high over the van, a second at a time, so the road and the venue
     * are loaded wherever the camera is.
     */
    private static void follow(ServerLevel level, java.util.List<ServerPlayer> viewers, int t) {
        FinaleSet.lamps(level);
        if (t < Ofrenda.ROAD - 20 || t % 20 != 0) return;
        Vec3 v = OfrendaBlocking.van(Math.min(t + 20, Ofrenda.END)).at();
        for (ServerPlayer p : viewers) {
            if (p.isRemoved() || p.level() != level || !p.isSpectator() || !com.groid.cine.scene.Ferry.away(p)) continue;
            p.teleportTo(level, v.x, v.y + RIDE_UP, v.z, p.getYRot(), p.getXRot());
        }
    }
}
