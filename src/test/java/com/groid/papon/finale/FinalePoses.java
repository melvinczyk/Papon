package com.groid.papon.finale;

import com.groid.cine.client.Shot;
import com.groid.cine.sim.geo.GeoSim;
import com.groid.cine.sim.geo.PoseTrack;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.client.OfrendaCamera;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The finale's actors posed by GeckoLib itself (the engine's GeoSim) as the game poses them: OfrendaScript asks each shown actor for its
 * clip BLEND ticks early (Posing.clipKey), the entity's controller plays it (the engine's ClipDriver, the same class), then the face and the
 * acting are set on the bones (Posing.after) and a mourner dressed (Posing.dress). Out: {@code act1_poses.bin/json} (PoseTrack), which
 * tools/finale_animatic.py draws instead of evaluating the animations itself.
 */
final class FinalePoses {
    private FinalePoses() {}

    static final String GHOST = "assets/papon/geo/entity/finale_ghost.geo.json", MOURNER = "assets/papon/geo/entity/finale_mourner.geo.json";

    /** Poses every actor at every {@code dt} from {@code from} to {@code to}; returns the clips found stopped (GeckoLib's freeze). */
    static List<String> write(Path dir, String prefix, List<OfrendaCamera.Take> takes, float from, float to, float dt) throws IOException {
        BakedAnimations ga = GeoSim.animations("assets/papon/animations/entity/papon_finale.animation.json");
        BakedAnimations ma = GeoSim.animations("assets/papon/animations/entity/papon_mourner.animation.json");
        int blend = (int) Ofrenda.BLEND;
        GeoSim.Actor ghost = new GeoSim.Actor(GHOST, ga, "animation.papon_finale.", blend);
        Map<Mourner, GeoSim.Actor> mourners = new EnumMap<>(Mourner.class);
        Map<GeoSim.Actor, String> keys = new java.util.HashMap<>();
        Map<GeoSim.Actor, String> held = new java.util.HashMap<>();
        List<String> stuck = new java.util.ArrayList<>();
        // his acting is most of the work and a pure function of the time: worked out a little ahead on three threads, taken in order
        java.util.concurrent.ExecutorService ahead = java.util.concurrent.Executors.newFixedThreadPool(3);
        java.util.ArrayDeque<java.util.concurrent.Future<Acting.Add>> acting = new java.util.ArrayDeque<>();
        float next = from;
        try (PoseTrack track = new PoseTrack(dir, prefix)) {
            track.actor("ghost", "finale_ghost", ghost);
            for (Mourner m : Mourner.values()) {
                GeoSim.Actor a = new GeoSim.Actor(MOURNER, ma, "animation.papon_mourner.", blend);
                mourners.put(m, a);
                track.actor(m.name(), "finale_mourner", a);
            }
            int ti = 0;
            for (float t = from; t < to; t += dt) {
                while (ti < takes.size() - 1 && t >= takes.get(ti).to()) ti++;
                Shot s = takes.get(ti).at(t);
                Vec3 eye = s == null ? Vec3.ZERO : s.eye();
                float time = Ofrenda.held(t);      // (from the picture on, the instant it was taken)
                for (; next < to && acting.size() < 256; next += dt) {
                    float at = Ofrenda.held(next);
                    acting.add(ahead.submit(() -> Acting.ghost(at)));
                }
                java.util.concurrent.Future<Acting.Add> his = acting.remove();
                track.frame(t);
                for (Map.Entry<Mourner, GeoSim.Actor> e : mourners.entrySet()) {
                    OfrendaBlocking.Pose p = OfrendaBlocking.mourner(e.getKey(), time);
                    if (!p.shown()) continue;
                    GeoSim.Actor a = e.getValue();
                    ask(a, keys, p, OfrendaBlocking.mourner(e.getKey(), time + Ofrenda.BLEND));
                    if (!p.hold().equals(held.get(a))) held.put(a, p.hold());
                    OfrendaFace.Face face = OfrendaFace.mourner(e.getKey(), time, eye);
                    Acting.Add act = Acting.mourner(e.getKey(), time);
                    String h = held.get(a);
                    a.custom(m -> {
                        Posing.after(n -> m.getBone(n).orElse(null), face, act);
                        Posing.dress(n -> m.getBone(n).orElse(null), e.getKey().hat, h);
                    });
                    a.pose(time);
                    track.pose(e.getKey().name(), a);
                }
                OfrendaBlocking.Pose g = OfrendaBlocking.ghost(time);
                if (g.shown()) {
                    ask(ghost, keys, g, OfrendaBlocking.ghost(time + Ofrenda.BLEND));
                    OfrendaFace.Face face = OfrendaFace.ghost(time, eye);
                    Acting.Add act = his.get();
                    ghost.custom(m -> Posing.after(n -> m.getBone(n).orElse(null), face, act));
                    ghost.pose(time);
                    track.pose("ghost", ghost);
                }
            }
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            throw new IllegalStateException(e);
        } finally { ahead.shutdownNow(); }
        stuck.addAll(ghost.stuck.stream().map(c -> "ghost " + c).toList());
        for (Map.Entry<Mourner, GeoSim.Actor> e : mourners.entrySet()) stuck.addAll(e.getValue().stuck.stream().map(c -> e.getKey() + " " + c).toList());
        return stuck;
    }

    private static void ask(GeoSim.Actor a, Map<GeoSim.Actor, String> keys, OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) {
        String key = Posing.clipKey(now, next);
        if (!key.equals(keys.get(a))) {
            keys.put(a, key);
            a.play(Posing.clipOf(now, next), Posing.fromOf(now, next));
        }
    }
}
