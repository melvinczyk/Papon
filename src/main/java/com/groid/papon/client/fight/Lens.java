package com.groid.papon.client.fight;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Frame;
import com.groid.cine.client.Shot;
import com.groid.papon.client.fight.Stage.Body;
import com.groid.papon.client.fight.Stage.Reel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

/**
 * How a fight take is composed (the engine's {@link Frame}, the way an operator frames): a {@link View} says how much of somebody the
 * picture takes in, from which side and how low, and where in it they sit; the camera follows from that. A take is one view held on a
 * tripod ({@link #hold}), a move from one to another ({@link #move}: a push, an arc, a crane, all the same thing), or a view carried
 * along with somebody walking ({@link #ride}). The aim always rides on a spring, never pinned to a nodding head.
 */
public final class Lens {
    private Lens() {}

    /** The letterbox takes 11% off the top and the bottom: everything is framed this much wider so it sits inside the bars. */
    public static final float ROOM = 1.22F;

    /** Somebody in frame: the point the picture is composed on (a face), the way they face, how tall they are. */
    public record Who(Function<Stage, Vec3> point, Function<Stage, Float> yaw, Function<Stage, Float> h) {
        public Who at(double up) { Who w = this; return new Who(s -> w.point.apply(s).add(0, up * w.h.apply(s), 0), yaw, h); }
        /** The same, seen as if they faced {@code y}. */
        public Who facing(Function<Stage, Float> y) { return new Who(point, y, h); }
        public Vec3 p(Reel r, float t) { return point.apply(r.at(t)); }
    }

    public static final Who HIM = new Who(Stage::face, s -> s.him().yaw(), s -> s.him().h());
    /** The middle of him (his whole figure). */
    public static final Who BODY = new Who(s -> s.him().up(0.5), s -> s.him().yaw(), s -> s.him().h());

    public static Who member(int role) {
        return new Who(s -> { Body b = s.member(role); return b == null ? s.face() : b.up(0.7); }, Stage::stageYaw,
                s -> { Body b = s.member(role); return b == null ? s.him().h() : b.h(); });
    }

    public static Who dancer(int i) {
        return new Who(s -> i < s.dancers().size() ? s.dancers().get(i).up(0.7) : s.face(), s -> i < s.dancers().size() ? s.dancers().get(i).yaw() : s.him().yaw(), s -> 2.0F);
    }

    /** A place, faced from {@code yaw}, one block tall (views on it are in blocks). */
    public static Who place(Function<Stage, Vec3> p, Function<Stage, Float> yaw) { return new Who(p, yaw, s -> 1F); }

    /**
     * {@code tall}: the picture's height at them in their own heights (0.45 the eyes and mouth, 0.7 the face, 1.2 to the waist, 2.2 all of
     * them, 5 small in the place). {@code angle}: round from their front, + toward their right hand, 180 behind. {@code tilt}: + from below.
     * {@code x, y}: where they sit in it, -1..1 (a third is 0.33).
     */
    public record View(float tall, float angle, float tilt, float x, float y, float fov, float roll) {
        /** On a third, with the room on the side they look into, the eyes in the upper half (a wider picture carries them higher, and so does one so close that his mouth would go under the bar). */
        public static View of(double tall, double angle, double tilt) {
            return new View((float) tall, (float) angle, (float) tilt, (float) (-0.3 * Mth.clamp(angle / 14, -1, 1)), (float) (tall < 0.95 ? Mth.clamp(0.9 / tall - 1, 0.2, 0.42) : 0.2 + 0.1 * Mth.clamp(tall - 1.2, 0, 1)), 38F, 0F);
        }
        public View at(double x, double y) { return new View(tall, angle, tilt, (float) x, (float) y, fov, roll); }
        public View fov(double f) { return new View(tall, angle, tilt, x, y, (float) f, roll); }
        public View roll(double d) { return new View(tall, angle, tilt, x, y, fov, (float) d); }
        View mix(View o, float k) {
            return new View((float) Math.exp(Mth.lerp(k, Math.log(tall), Math.log(o.tall))), Mth.lerp(k, angle, o.angle), Mth.lerp(k, tilt, o.tilt), Mth.lerp(k, x, o.x),
                    Mth.lerp(k, y, o.y), Mth.lerp(k, fov, o.fov), Mth.lerp(k, roll, o.roll));
        }
    }

    public static View view(double tall, double angle, double tilt) { return View.of(tall, angle, tilt); }

    /** {@code v} on {@code w} as they are at {@code s}. */
    public static Shot frame(Stage s, Who w, View v) {
        Shot f = Frame.on(w.point.apply(s), w.yaw.apply(s)).height(v.tall * w.h.apply(s) * ROOM).angle(v.angle).tilt(v.tilt).place(v.x, v.y).fov(v.fov).roll(v.roll).shot();
        // a camera on the floor stays on it: never under the sand
        double floor = s.floor() + 0.4;
        return f.eye().y >= floor ? f : new Shot(new Vec3(f.eye().x, floor, f.eye().z), f.lookAt(), f.fov(), f.roll(), f.cut(), f.free(), f.exact());
    }

    /** On a tripod where {@code v} puts it as they are at {@code at}; the aim follows them. */
    public static Take.Fn hold(float at, Who w, View v) { return move(at, at, at + 1, w, v, v); }

    /** From view {@code a} to view {@code b} between {@code t0} and {@code t1}, eased, about where they are at {@code at}. */
    public static Take.Fn move(float at, float t0, float t1, Who w, View a, View b) {
        return (r, t) -> Cam.settle(u -> {
            Stage s = r.at(Math.min(at, u));          // before then it goes with them, and comes to rest through the spring
            Shot f = frame(s, w, a.mix(b, Cam.ease(Mth.clamp((u - t0) / Math.max(1, t1 - t0), 0, 1))));
            Vec3 off = f.lookAt().subtract(w.point.apply(s));
            return new Shot(f.eye(), w.point.apply(r.at(u)).add(off), f.fov(), f.roll(), false);
        }, t, 1.5F, 0.7F);
    }

    /** Carried along with them (a walk, a fall): the whole view travels, the eye a little behind. */
    public static Take.Fn ride(float t0, float t1, Who w, View a, View b) {
        return (r, t) -> Cam.settle(u -> frame(r.at(u), w, a.mix(b, Mth.clamp((u - t0) / Math.max(1, t1 - t0), 0, 1))), t, 1.3F, 0.8F);
    }

    /** From a place to a place looking from one thing to another, eased. */
    public static Take.Fn crane(float t0, float t1, Function<Stage, Vec3> e0, Function<Stage, Vec3> e1, Function<Stage, Vec3> l0, Function<Stage, Vec3> l1, float f0, float f1) {
        return (r, t) -> Cam.settle(u -> {
            Stage s = r.at(u);
            float k = Cam.ease(Mth.clamp((u - t0) / Math.max(1, t1 - t0), 0, 1));
            return new Shot(e0.apply(s).lerp(e1.apply(s), k), l0.apply(s).lerp(l1.apply(s), k), Mth.lerp(k, f0, f1), 0, false);
        }, t, 1.5F, 0.8F);
    }

    /** Fixed place, fixed look (both of the stage at {@code at}). */
    public static Take.Fn still(float at, Function<Stage, Vec3> eye, Function<Stage, Vec3> look, float fov) {
        return (r, t) -> new Shot(eye.apply(r.at(at)), look.apply(r.at(t)), fov, 0, false);
    }

    /**
     * Over somebody's shoulder at somebody else: {@code near}'s back big and soft down one side ({@code side} + the right of the frame's
     * line), {@code far}'s face sharp past it.
     */
    public static Take.Fn over(float at, Who near, Who far, double back, double side, double up, float fov) {
        return (r, t) -> Cam.settle(u -> {
            Stage s = r.at(Math.min(at, u)), n = r.at(u);
            Vec3 a = near.point.apply(s), b = far.point.apply(s), d = flat(b.subtract(a));
            Vec3 eye = a.subtract(d.scale(back)).add(right(d).scale(side)).add(0, up, 0);
            Vec3 look = far.point.apply(n);
            // off the shoulder's side: the face sits on the open side of the frame
            double dist = look.distanceTo(eye) * Math.tan(Math.toRadians(fov / 2));
            return new Shot(eye, look.subtract(right(d).scale(Math.signum(side) * dist * 0.3)).subtract(0, dist * 0.1, 0), fov, 0, false);
        }, t, 1.4F, 0.7F);
    }

    /** The lens closes on them while the camera runs back (or the other way): they hold still in the frame and the world behind them swells. */
    public static Take.Fn vertigo(float at, float t0, float t1, Who w, View v, double fovFrom, double fovTo) {
        return (r, t) -> {
            float k = Cam.ease(Mth.clamp((t - t0) / Math.max(1, t1 - t0), 0, 1));
            return hold(at, w, v.fov(Mth.lerp(k, fovFrom, fovTo))).at(r, t);
        };
    }

    public static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** The right of someone going along {@code f}. */
    public static Vec3 right(Vec3 f) { return new Vec3(-f.z, 0, f.x); }

    public static float yawOf(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }
}
