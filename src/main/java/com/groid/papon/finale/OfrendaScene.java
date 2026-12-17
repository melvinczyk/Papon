package com.groid.papon.finale;

import com.groid.cine.scene.ActiveScene;
import com.groid.cine.scene.SceneSpec;
import com.groid.papon.PaponMod;
import com.groid.papon.registry.ModEntities;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I's director (server; needs the Cinematic Engine: only reached through {@link Ofrenda#available}). Builds the set, casts the
 * mourners, his ghost and the old van in {@code papon:finale}, ferries the viewers there and back, and moves everyone on
 * {@link Ofrenda}'s clock. The camera, the card, the sound and the props on the altar are the client's (client/OfrendaScript).
 */
public final class OfrendaScene {
    private OfrendaScene() {}

    /** A mourner: where it stands (altar-relative: x east of the altar's middle, z south of its back), its hat, size, prop. */
    private record Mourner(double x, double z, int hat, int size, String prop, String idle) {}

    private static final Mourner[] MOURNERS = {
            new Mourner(-1.5, 2.2, 1, 66, "flag", "mourn_idle"),        // the fan with the little flag, lowered
            new Mourner(0.4, 4.6, 2, 62, "plate", "mourn_walk"),        // brings him tacos
            new Mourner(-0.5, 5.0, 0, 64, "flower", "mourn_walk"),      // brings him a marigold
            new Mourner(1.7, 2.4, 1, 78, "", "mourn_comfort"),          // the big one...
            new Mourner(1.15, 2.0, 0, 48, "hanky", "mourn_sob"),        // ...and the small one crying into him
    };

    /** Where the plate and flower bearers stop, in front of the altar. */
    private static final Vec3 PLATE_AT = new Vec3(0.35, 0, 1.55), FLOWER_AT = new Vec3(-0.55, 0, 1.6);

    /** Starts Act I for {@code viewers}; {@code after} runs once it is over and they are back where they were. */
    @Nullable
    public static ActiveScene play(MinecraftServer server, Collection<ServerPlayer> viewers, @Nullable Runnable after) {
        ServerLevel level = FinaleSet.level(server);
        if (level == null) {
            PaponMod.LOG.error("[finale] no papon:finale level: the scene cannot play");
            return null;
        }
        FinaleSet.ensure(level);
        Cast cast = new Cast();
        Vec3 view = FinaleSet.ALTAR.add(0, 2, 9);
        SceneSpec spec = SceneSpec.of(level, KEY, FinaleSet.ALTAR, 0F, END)
                .ticker((scene, t) -> cast.tick(level, scene, t))
                .onEnd(() -> {
                    cast.clear();
                    if (after != null) after.run();
                })
                .audience(SceneSpec.Audience.LISTED).players(viewers).ferry(true).viewPoint(view).range(512);
        return spec.start();
    }

    private static Vec3 rel(double x, double y, double z) { return FinaleSet.ALTAR.add(x, y, z); }

    private static final class Cast {
        final List<FinaleActorEntity> mourners = new ArrayList<>();
        @Nullable FinaleActorEntity ghost;
        @Nullable CaravanEntity van;

        void tick(ServerLevel level, ActiveScene scene, int t) {
            if (t <= 1 && mourners.isEmpty()) cast(level);
            if (mourners.size() == MOURNERS.length) mourn(t);
            him(level, scene, t);
            if (van != null) drive(t);
        }

        void cast(ServerLevel level) {
            for (int i = 0; i < MOURNERS.length; i++) {
                Mourner m = MOURNERS[i];
                FinaleActorEntity a = ModEntities.FINALE_MOURNER.get().create(level);
                if (a == null) return;
                a.look(m.hat, m.size);
                a.hold(m.prop);
                a.put(rel(m.x, 0, m.z), 180F);
                a.play(m.idle);
                level.addFreshEntity(a);
                mourners.add(a);
            }
            // the small one turned into the big one
            mourners.get(4).turn(130F);
            mourners.get(3).turn(-140F);
            van = ModEntities.CARAVAN.get().create(level);
            if (van != null) {
                van.moveTo(FinaleSet.PARKING.x, FinaleSet.PARKING.y, FinaleSet.PARKING.z, 0F, 0F);
                van.setYBodyRot(0F);
                van.setSilent(true);
                van.setGhost(true);
                van.setSilent(false);
                level.addFreshEntity(van);
            }
        }

        void mourn(int t) {
            FinaleActorEntity flag = mourners.get(0), plate = mourners.get(1), flower = mourners.get(2), big = mourners.get(3), small = mourners.get(4);
            if (t == OPEN - 30) {
                plate.walk(rel(PLATE_AT.x, 0, PLATE_AT.z), 0.035, "mourn_walk", "mourn_idle");
                flower.walk(rel(FLOWER_AT.x, 0, FLOWER_AT.z), 0.03, "mourn_walk", "mourn_idle");
            }
            if (t == PLATE_PLACE) { plate.turn(180F); plate.play("mourn_place"); }
            if (t == PLATE_DOWN) plate.hold("");
            if (t == FLOWER_PLACE) { flower.turn(180F); flower.play("mourn_place"); }
            if (t == FLOWER_DOWN) flower.hold("");
            if (t == PLATE_PLACE + 60) plate.play("mourn_idle");
            if (t == FLOWER_PLACE + 60) flower.play("mourn_idle");
            if (t == HUG) { big.play("mourn_hug"); small.play("mourn_sob"); }
            // home, one by one: the bearers first, the flag last (a last look back at him)
            int[] order = {1, 2, 3, 4, 0};
            for (int k = 0; k < order.length; k++) {
                FinaleActorEntity a = mourners.get(order[k]);
                int at = LEAVE + k * LEAVE_GAP;
                if (t == at) a.walk(rel(a.getX() - FinaleSet.ALTAR.x + (k % 2 == 0 ? 1.5 : -1.5), 0, 30), 0.085, "mourn_walk", null);
                if (t == at + 120) a.discard();
            }
        }

        void him(ServerLevel level, ActiveScene scene, int t) {
            if (t == RISE) {
                ghost = ModEntities.FINALE_GHOST.get().create(level);
                if (ghost == null) return;
                ghost.put(rel(0, -1.4, 0.35), 0F);
                ghost.play("ghost_rise");
                level.addFreshEntity(ghost);
                scene.setSubject(ghost);
            }
            if (ghost == null) return;
            if (t > RISE && t <= RISE + 40) {
                // out through the photo: up and forward to hover in front of the altar
                float k = (t - RISE) / 40F;
                float e = k * k * (3 - 2 * k);
                ghost.setPos(rel(0, -1.4 + 1.55 * e, 0.35 + 1.55 * e));
            }
            if (t == PICKUP) ghost.play("ghost_pickup");
            if (t == PICKUP + TAKE) ghost.holdTicket(true);
            if (t == READ) ghost.play("ghost_read");
            if (t == SCREAM) ghost.play("ghost_scream");
            if (t == LOOKUP) ghost.play("ghost_lookup");
            if (t == FRET) ghost.play("ghost_fret");
            if (t == POCKETS) { ghost.play("ghost_pockets"); ghost.holdTicket(false); }
            if (t == REMEMBER) ghost.play("ghost_remember");
            if (t == VAN_LOOK) {
                ghost.play("ghost_sigh");
                if (van != null) ghost.turn(yawTo(ghost.position(), van.position()));
            }
            if (t == WALK && van != null) ghost.walk(van.driverDoor().add(0, 0.15, 0), van.driverDoor().distanceTo(ghost.position()) / WALK_T, "ghost_hover", "ghost_sigh");
            if (t == BOARD && van != null) {
                ghost.board(van);
                ghost.play("ghost_drive");
            }
        }

        void drive(int t) {
            if (t == START) van.remoteStart(400);
            if (t == DRIVE) {
                van.setBricked(true);
                van.autopilot(new Vec3(FinaleSet.ROAD_X, FinaleSet.PARKING.y, 400), false, false);
            }
        }

        void clear() {
            for (FinaleActorEntity a : mourners) a.discard();
            mourners.clear();
            if (ghost != null) ghost.discard();
            if (van != null) {
                for (Entity p : van.getPassengers()) p.stopRiding();
                van.discard();
            }
            ghost = null;
            van = null;
        }
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Math.atan2(to.z - from.z, to.x - from.x) * 180 / Math.PI) - 90F;
    }
}
