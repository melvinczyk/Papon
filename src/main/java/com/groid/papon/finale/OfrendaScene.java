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
        // the viewers wait out of shot, by the road (spectators: never seen), close enough to have the whole lot loaded
        Vec3 view = new Vec3(FinaleSet.ROAD_X - 6, 70, 30);
        SceneSpec spec = SceneSpec.of(level, Ofrenda.KEY, FinaleSet.ALTAR, 0F, Ofrenda.END)
                .onEnd(() -> {
                    if (after != null) after.run();
                })
                .audience(SceneSpec.Audience.LISTED).players(viewers).ferry(true).viewPoint(view).range(512);
        return spec.start();
    }
}
