package com.groid.papon.credits;

import com.groid.cine.scene.ActiveScene;
import com.groid.cine.scene.SceneManager;
import com.groid.cine.scene.SceneSpec;
import com.groid.papon.finale.OfrendaScene;
import com.groid.papon.network.PaponNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The credits' director (server; needs the Cinematic Engine). Nobody is moved: the screen is black where they stand. */
public final class CreditsScene {
    private CreditsScene() {}

    public static ActiveScene play(MinecraftServer server, Collection<ServerPlayer> viewers, @Nullable Runnable after) {
        // (the counters of whoever is on are in memory: written out first)
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.getStats().save();
        var stats = server.getWorldPath(LevelResource.PLAYER_STATS_DIR);
        var ledger = server.getServerDirectory().toPath().resolve("groid").resolve("stats.json");
        List<PlayerStats> four = Credits.PLAYERS.stream().map(p -> PlayerStats.load(p[0], p[1], stats, ledger)).toList();
        for (ServerPlayer p : viewers) PaponNetwork.credits(p, four);
        ServerPlayer first = viewers.iterator().next();
        return SceneSpec.of(first.serverLevel(), Credits.KEY, first.position(), 0F, Credits.END).onEnd(after).players(viewers).start();
    }

    /** His death's: the credits, then the finale out of the same black, then {@code rewards}, which are never lost. */
    public static void beforeFinale(MinecraftServer server, List<ServerPlayer> fighters, Runnable rewards) {
        List<UUID> ids = fighters.stream().map(ServerPlayer::getUUID).toList();
        play(server, fighters, () -> {
            List<ServerPlayer> here = ids.stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList();
            if (!server.isRunning() || here.isEmpty()) { rewards.run(); return; }
            // (black over the crossing only: the finale opens on its own black, and a fade held longer covered "3 Days Later")
            for (ServerPlayer p : here) PaponNetwork.fade(p, 1, 16, 1, true);
            if (OfrendaScene.play(server, here, rewards) == null) rewards.run();
        });
    }

    public static boolean seek(int to) {
        for (ActiveScene s : List.copyOf(SceneManager.active())) if (s.key.equals(Credits.KEY)) return SceneManager.seek(s, to);
        return false;
    }
}
