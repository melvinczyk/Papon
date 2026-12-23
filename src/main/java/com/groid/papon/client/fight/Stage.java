package com.groid.papon.client.fight;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything a fight cutscene's camera may look at, at one instant: who is where, how tall and which way they face. The live camera
 * ({@link FightFilm}) takes one a tick off the synced entities; the simulator (src/test: FightSimTest) reads the ones a real run wrote
 * down. A take is a pure function of these, so it films the same in both.
 */
public record Stage(String key, float t, Body him, Vec3 face, Vec3 handR, Vec3 handL, Vec3 scar, List<Body> band, float stageYaw, Vec3 you, float youYaw,
                    Vec3 centre, double a, double b, Vec3 moon, Vec3 throne, @Nullable Body car, @Nullable Vec3 guitar, @Nullable Vec3 ignis,
                    @Nullable Vec3 serpentA, @Nullable Vec3 serpentB, @Nullable Vec3 smoke, List<Body> dancers, String extra) {

    /** Somebody: feet, facing (Minecraft's yaw), height; {@code role} a band member's {@link com.groid.papon.boss.BandRole} ordinal. */
    public record Body(int role, Vec3 pos, float yaw, float h) {
        public Vec3 forward() { return Vec3.directionFromRotation(0, yaw); }
        /** His own right. */
        public Vec3 right() { Vec3 f = forward(); return new Vec3(-f.z, 0, f.x); }
        public Vec3 up(double k) { return pos.add(0, h * k, 0); }
        public Vec3 local(double right, double up, double forward) { return pos.add(right().scale(right)).add(0, up, 0).add(forward().scale(forward)); }
        Body lerp(Body o, float k) { return new Body(role, pos.lerp(o.pos, k), Mth.rotLerp(k, yaw, o.yaw), Mth.lerp(k, h, o.h)); }
    }

    /** The band member playing {@code role}, or the first, or null with no band. */
    @Nullable
    public Body member(int role) {
        for (Body b : band) if (b.role == role) return b;
        return band.isEmpty() ? null : band.get(0);
    }

    public Vec3 bandMiddle() { return band.isEmpty() ? him.local(0, 0, 10) : middle(band); }

    public static Vec3 middle(List<Body> l) {
        Vec3 s = Vec3.ZERO;
        for (Body b : l) s = s.add(b.pos);
        return l.isEmpty() ? s : s.scale(1.0 / l.size());
    }

    /** The ground they are on: the arena's sand, else whatever the lower of the two stands on. */
    public double floor() { return extra.equals("arena") || !band.isEmpty() ? centre.y : Math.min(him.pos.y, you.y); }

    public Vec3 stageForward() { return Vec3.directionFromRotation(0, stageYaw); }

    public Stage lerp(Stage o, float k) {
        if (k <= 0) return this;
        if (k >= 1) return o;
        // a cut in the world (the coliseum swapped in the flash) is a cut: nobody slides through it
        if (!band.isEmpty() && band.size() == o.band.size() && band.get(0).pos.distanceToSqr(o.band.get(0).pos) > 25) return this;
        if (Math.abs(o.t - t) < 1.5F && him.pos.distanceToSqr(o.him.pos) > 1.6 * 1.6) return this;         // nor him, put farther along his walk behind a cut (boss/Marks.steps)
        return new Stage(key, Mth.lerp(k, t, o.t), him.lerp(o.him, k), face.lerp(o.face, k), handR.lerp(o.handR, k), handL.lerp(o.handL, k), scar.lerp(o.scar, k),
                bodies(band, o.band, k), Mth.rotLerp(k, stageYaw, o.stageYaw), you.lerp(o.you, k), Mth.rotLerp(k, youYaw, o.youYaw), centre.lerp(o.centre, k), a, b,
                moon.lerp(o.moon, k), throne, car == null || o.car == null ? o.car : car.lerp(o.car, k), v(guitar, o.guitar, k), v(ignis, o.ignis, k),
                v(serpentA, o.serpentA, k), v(serpentB, o.serpentB, k), v(smoke, o.smoke, k), bodies(dancers, o.dancers, k), o.extra);
    }

    private static Vec3 v(@Nullable Vec3 a, @Nullable Vec3 b, float k) { return a == null || b == null ? b : a.lerp(b, k); }

    private static List<Body> bodies(List<Body> a, List<Body> b, float k) {
        if (a.size() != b.size()) return b;
        List<Body> out = new ArrayList<>(a.size());
        for (int i = 0; i < a.size(); i++) out.add(a.get(i).lerp(b.get(i), k));
        return out;
    }

    /** The stages of one state over its time (a time before the first or after the last is held). */
    public interface Reel {
        Stage at(float t);

        /** As a take that begins at {@code from} sees it: from before then (its camera's spring coming to rest), not if he was somewhere else altogether. */
        default Reel since(float from) {
            return u -> {
                Stage s = at(u);
                if (u >= from) return s;
                Stage f = at(from);
                return s.him.pos.distanceTo(f.him.pos) > 1.2 + (from - u) * 0.9 ? f : s;
            };
        }

        static Reel of(List<Stage> l) {
            return t -> {
                int n = l.size();
                if (n == 1 || t <= l.get(0).t) return l.get(0);
                if (t >= l.get(n - 1).t) return l.get(n - 1);
                int lo = 0, hi = n - 1;
                while (hi - lo > 1) {
                    int m = (lo + hi) >>> 1;
                    if (l.get(m).t <= t) lo = m; else hi = m;
                }
                Stage a = l.get(lo), b = l.get(hi);
                return a.lerp(b, (t - a.t) / Math.max(1e-4F, b.t - a.t));
            };
        }
    }
}
