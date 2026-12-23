package com.groid.papon.client;

import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * No arm through its owner and no foot through the floor, whatever was asked of them: the last thing done to a pose, every frame, so the
 * blend between two clips and the hands laid on an instrument at runtime are as clean as the clips themselves. The simulator runs the very same
 * (src/test: fight/FightDraw), and tools/fight_bodies.py checks it.
 *
 * Every Papon is one potato (16 x 20 x 16 px) with straight arms hinged on the skin of his sides. An arm across his front cut through the corner of
 * him: the shoulder now slides along his side toward the hand, which stays exactly where it was (the arm turned and stretched to reach it), and what it holds
 * keeps its angle. Only if that is not enough is the arm turned aside, at its own length: never a rubber arm.
 */
public final class BodyGuard {
    /** px: how deep a sleeve may lie against him; the farthest a shoulder slides along his side; how far an arm may be turned aside (radians). */
    private static final float TOUCH = 0.35F, SLIDE = 5.2F, PUSH = 1.9F;
    private static final float SHOULDER = 6.5F;

    private BodyGuard() {}

    /** What was left on a bone's channel, and what it was before: a channel no animation has set since is still ours to take back. */
    private static final class Was {
        final float[] left = new float[9], base = new float[9];
        boolean any;
    }

    private static final Map<CoreGeoBone, Was> WAS = new WeakHashMap<>();

    private static float[] read(CoreGeoBone b) { return new float[]{b.getRotX(), b.getRotY(), b.getRotZ(), b.getPosX(), b.getPosY(), b.getPosZ(), b.getScaleX(), b.getScaleY(), b.getScaleZ()}; }

    private static void write(CoreGeoBone b, float[] v) {
        b.updateRotation(v[0], v[1], v[2]);
        b.updatePosition(v[3], v[4], v[5]);
        b.updateScale(v[6], v[7], v[8]);
    }

    /** Back to what the animation says (our own last frame taken off). */
    private static float[] fresh(CoreGeoBone b) {
        float[] v = read(b);
        Was w = WAS.get(b);
        if (w == null || !w.any) return v;
        boolean changed = false;
        for (int g = 0; g < 9; g += 3) {
            boolean same = true;
            for (int i = g; i < g + 3; i++) same &= Math.abs(v[i] - w.left[i]) < 1e-6F;
            if (same) for (int i = g; i < g + 3; i++) {
                changed |= v[i] != w.base[i];
                v[i] = w.base[i];
            }
        }
        w.any = false;
        if (changed) write(b, v);
        return v;
    }

    private static void leave(CoreGeoBone b, float[] base, float[] v) {
        Was w = WAS.computeIfAbsent(b, k -> new Was());
        write(b, v);
        System.arraycopy(base, 0, w.base, 0, 9);
        System.arraycopy(read(b), 0, w.left, 0, 9);
        w.any = true;
    }

    /** The bones as the animations left them: before anything reads or adds to them this frame. */
    public static void before(Function<String, ? extends CoreGeoBone> rig) { before(rig, true); }

    /**
     * {@code stretches}: whether this rig's clips key its sleeves' lengths and its hands' places. What no clip keys is put to rest here: GeckoLib eases an unkeyed
     * channel back over some ticks from whatever it last saw there (ours), and the next correction went on top of the last.
     */
    public static void before(Function<String, ? extends CoreGeoBone> rig, boolean stretches) {
        for (String n : new String[]{"arm_r", "arm_l", "arm_r_mesh", "arm_l_mesh", "fore_r", "fore_l", "hand_r", "hand_l", "root"}) {
            CoreGeoBone b = rig.apply(n);
            if (b == null) continue;
            fresh(b);
            if (n.length() == 5 && n.startsWith("arm")) b.updatePosition(0, 0, 0);
            else if (!stretches && n.endsWith("mesh")) b.updateScale(1, 1, 1);
            else if (!stretches && n.startsWith("hand")) b.updatePosition(0, 0, 0);
        }
    }

    // ------------------------------------------------------------------ the sums (geo px, in the torso's frame)

    private static Matrix4f local(CoreGeoBone b, float[] v) {
        float x = b.getPivotX(), y = b.getPivotY(), z = b.getPivotZ();
        return new Matrix4f().translate(-v[3], v[4], v[5]).translate(x, y, z).rotateZ(v[2]).rotateY(v[1]).rotateX(v[0]).scale(v[6], v[7], v[8]).translate(-x, -y, -z);
    }

    private static Matrix3f turn(float[] v) { return new Matrix3f().rotateZ(v[2]).rotateY(v[1]).rotateX(v[0]); }

    /** The rotation as GeckoLib's three angles, those nearest to {@code near}. */
    private static void angles(Matrix3f m, float[] v, float[] near) {
        float y = (float) Math.asin(Mth.clamp(-m.m02(), -1, 1)), x = (float) Mth.atan2(m.m12(), m.m22()), z = (float) Mth.atan2(m.m01(), m.m00());
        float[] a = {x, y, z}, b = {x + Mth.PI, Mth.PI - y, z + Mth.PI};
        float da = 0, db = 0;
        for (int i = 0; i < 3; i++) {
            a[i] = near[i] + wrap(a[i] - near[i]);
            b[i] = near[i] + wrap(b[i] - near[i]);
            da += Math.abs(a[i] - near[i]);
            db += Math.abs(b[i] - near[i]);
        }
        System.arraycopy(da <= db ? a : b, 0, v, 0, 3);
    }

    private static float wrap(float a) { return a - Mth.TWO_PI * Math.round(a / Mth.TWO_PI); }

    /** How deep a stick from {@code a} to {@code b}, {@code r} thick each way from its middle, is in him ({@code into}: the torso's frame to his own). */
    private static float depth(Matrix4f into, Vector3f joint, Vector3f a, Vector3f b, float rx, float rz, Matrix3f way) {
        float deep = 0;
        Vector3f p = new Vector3f(), ex = way.transform(new Vector3f(rx, 0, 0)), ez = way.transform(new Vector3f(0, 0, rz));
        for (int i = 0; i <= 8; i++) for (int s = -1; s <= 1; s++) for (int t = -1; t <= 1; t++) {
            a.lerp(b, i / 8F, p).add(ex.x * s + ez.x * t, ex.y * s + ez.y * t, ex.z * s + ez.z * t);
            if (p.distanceSquared(joint) < SHOULDER * SHOULDER) continue;
            into.transformPosition(p);
            deep = Math.max(deep, Math.min(Math.min(8 - Math.abs(p.x), 8 - Math.abs(p.z)), Math.min(p.y - 4, 24 - p.y)));
        }
        return deep;
    }

    /** One arm as posed: where its parts are, and what they would be with the shoulder slid and the hand moved. */
    private static final class Arm {
        final CoreGeoBone arm, mesh, fore, hand;
        final float[] a, m, f, h;
        final Vector3f pivot, elbow0, joint, end, elbow;
        final Matrix3f ra;
        final float side, girth, reach;
        final boolean bent;
        // the last tried
        Matrix3f rb;
        Vector3f at;
        float k;

        Arm(Function<String, ? extends CoreGeoBone> rig, String s) {
            arm = rig.apply("arm_" + s);
            mesh = rig.apply("arm_" + s + "_mesh");
            fore = rig.apply("fore_" + s);
            hand = rig.apply("hand_" + s);
            a = read(arm);
            m = mesh == null ? new float[]{0, 0, 0, 0, 0, 0, 1, 1, 1} : read(mesh);
            f = fore == null ? null : read(fore);
            h = hand == null ? null : read(hand);
            pivot = new Vector3f(arm.getPivotX(), arm.getPivotY(), arm.getPivotZ());
            side = Math.signum(pivot.x);
            joint = new Vector3f(pivot).add(-a[3], a[4], a[5]);
            ra = turn(a);
            var rest = fore == null ? null : fore.getInitialSnapshot();
            bent = fore != null && Math.abs(f[0] - rest.getRotX()) + Math.abs(f[1] - rest.getRotY()) + Math.abs(f[2] - rest.getRotZ()) > 0.05F;
            girth = 2 * Math.max(0.5F, m[6] * a[6]);
            // to the fist, or (bent) to the elbow
            reach = bent ? 4 : 7;
            elbow0 = new Vector3f(side * 2, -reach * m[7], 0).mul(a[6], a[7], a[8]);
            elbow = ra.transform(new Vector3f(elbow0)).add(joint);
            end = bent ? forearm(ra, joint, m[7], turn(f), 0) : elbow;
        }

        /** The bent arm's fist. */
        private Vector3f forearm(Matrix3f r, Vector3f at, float k, Matrix3f rf, float up) {
            Vector3f piv = new Vector3f(fore.getPivotX() - pivot.x, fore.getPivotY() - pivot.y, 0);
            Vector3f d = rf.transform(new Vector3f(0, -4 * f[7], 0)).add(piv).add(0, -(k - 1) * 4, 0);
            return r.transform(d).add(at);
        }

        /** The shoulder {@code dz} along his side, the arm then turned by {@code turn} toward {@code out}: how deep that leaves it. */
        float tried(Matrix4f into, float dz, Vector3f out, float turn) {
            at = new Vector3f(joint).add(0, 0, dz);
            Vector3f from = new Vector3f(elbow).sub(joint), to = new Vector3f(elbow).sub(at);
            k = Mth.clamp(to.length() / Math.max(1e-3F, from.length()), 0.85F, 1.2F);
            if (turn > 0) {
                Vector3f axis = new Vector3f(to).cross(out);
                float most = to.angle(out);
                if (axis.lengthSquared() > 1e-4F) to.rotateAxis(Math.min(turn, most), axis.normalize().x, axis.y, axis.z);
            }
            Vector3f by = new Vector3f(to).add(at).sub(elbow);
            rb = new Matrix3f().rotation(new org.joml.Quaternionf().rotationTo(from, to)).mul(ra);
            Vector3f e = new Vector3f(to).normalize(from.length() * k).add(at), start = rb.transform(new Vector3f(side * 2, 0, 0)).add(at);
            float d = depth(into, at, start, e, girth, Math.max(1.5F, 3 * m[8] * a[8]) , rb);
            if (bent) {
                Vector3f fist = new Vector3f(end).add(by);
                d = Math.max(d, depth(into, at, e, fist, girth, 2.4F, rb));
            }
            return d;
        }

        void put() {
            float[] a2 = a.clone(), m2 = m.clone();
            angles(rb, a2, a);
            a2[5] = a[5] + (at.z - joint.z);
            m2[7] = m[7] * k;
            Matrix3f back = new Matrix3f(rb).transpose().mul(ra);
            if (hand != null) {
                float[] h2 = h.clone();
                h2[4] = h[4] - (m2[7] - m[7]) * 6.5F;
                angles(back.mul(turn(h), new Matrix3f()), h2, h);
                leave(hand, h, h2);
            }
            if (fore != null) {
                float[] f2 = f.clone();
                f2[4] = f[4] - (m2[7] - m[7]) * 4;
                if (bent) angles(back.mul(turn(f), new Matrix3f()), f2, f);
                else f2[7] = f[7] * k;
                leave(fore, f, f2);
            }
            if (mesh != null) leave(mesh, m, m2);
            else a2[7] = a[7] * k;
            leave(arm, a, a2);
        }
    }

    /**
     * What was done to somebody's two arms as he was last drawn: the next is eased from it. Two ways round him can be as good as each other, and an arm that
     * changed its mind between two ticks was a jump worse than the one put right.
     */
    private static final class Held {
        float time = Float.NEGATIVE_INFINITY;
        final org.joml.Quaternionf[] turn = {new org.joml.Quaternionf(), new org.joml.Quaternionf()};
        final float[] dz = new float[2], k = {1, 1}, way = new float[2];
        final int[] out = new int[2];
    }

    private static final Map<Object, Held> HELD = new WeakHashMap<>();
    /** The fastest an arm is moved aside, radians a tick: only a change of mind (the other way round him) is ever slowed by it. */
    private static final float QUICK = 0.6F;

    /** The way out found, taken as far as {@code dt} ticks allow. */
    private static void ease(Arm q, Held h, int i, float dt, boolean clear) {
        var want = clear ? new org.joml.Quaternionf() : new org.joml.Quaternionf().setFromNormalized(new Matrix3f(q.rb).mul(new Matrix3f(q.ra).transpose()));
        float dz = clear ? 0 : q.at.z - q.joint.z, k = clear ? 1 : q.k;
        if (dt >= 0 && dt < 6) {
            float off = 2 * (float) Math.acos(Math.min(1, Math.abs(h.turn[i].dot(want)))), u = off <= QUICK * dt ? 1 : QUICK * dt / off;
            want = new org.joml.Quaternionf(h.turn[i]).slerp(want, u);
            dz = h.dz[i] + Mth.clamp(dz - h.dz[i], -4 * dt, 4 * dt);
            k = h.k[i] + Mth.clamp(k - h.k[i], -0.25F * dt, 0.25F * dt);
        }
        h.turn[i].set(want);
        h.dz[i] = dz;
        h.k[i] = k;
        if (Math.abs(want.w) > 0.99999F && Math.abs(dz) < 0.01F && Math.abs(k - 1) < 0.002F) return;
        q.rb = want.get(new Matrix3f()).mul(q.ra);
        q.at = new Vector3f(q.joint).add(0, 0, dz);
        q.k = k;
        q.put();
    }

    private static void arm(Function<String, ? extends CoreGeoBone> rig, String s, Held h, float dt) {
        int side = s.equals("r") ? 0 : 1;
        CoreGeoBone body = rig.apply("body");
        if (body == null || rig.apply("arm_" + s) == null) return;
        Arm q = new Arm(rig, s);
        if (Math.min(q.a[7], q.m[7]) < 0.2F) return;
        Matrix4f into = local(body, read(body)).invert();
        Vector3f no = new Vector3f();
        if (q.tried(into, 0, no, 0) <= TOUCH) {
            ease(q, h, side, dt, true);
            return;
        }
        // toward the hand: to his front for one in front of him
        Vector3f fist = into.transformPosition(new Vector3f(q.end));
        // (and the way it went before, unless it is well past him by now)
        float way = fist.z <= 2 ? -1 : 1;
        if (dt >= 0 && dt < 6 && h.way[side] != 0 && fist.z > -4 && fist.z < 7) way = h.way[side];
        h.way[side] = way;
        float lo = 0, hi = SLIDE, best = q.tried(into, way * SLIDE, no, 0), at = SLIDE;
        for (int i = 1; i <= 8; i++) {
            float d = q.tried(into, way * SLIDE * i / 8, no, 0);
            if (d <= TOUCH) {               // (short of that, all the way along: a little here and a lot there was a jump between two ticks)
                best = d;
                at = SLIDE * i / 8;
                break;
            }
        }
        if (best <= TOUCH) {
            lo = at - SLIDE / 8;
            hi = at;
            for (int i = 0; i < 6; i++) {
                float mid = (lo + hi) / 2;
                if (q.tried(into, way * mid, no, 0) <= TOUCH) hi = mid;
                else lo = mid;
            }
            q.tried(into, way * hi, no, 0);
            ease(q, h, side, dt, false);
            return;
        }
        // the hand is in him, or against him: straight out of the side of him it is nearest, no farther than clears it
        // (one across him to the far side: out in front of him, never on through)
        float nx = Mth.clamp(fist.x * q.side / 8, 0, 1.6F), nz = Mth.clamp(fist.z / 8, -1.6F, 1.6F);
        Vector3f[] ways = {new Vector3f((nx * nx * nx + 0.05F) * q.side, fist.y > 23 ? 0.5F : 0, nz * nz * nz * 1.6F + way * 0.12F).normalize(),
                new Vector3f(q.side, 0, 0.35F * way).normalize(), new Vector3f(0.45F * q.side, 0, way).normalize(), new Vector3f(0.8F * q.side, 0.6F, 0.2F * way).normalize()};
        // the first way far enough round that is clear (a way right through him and out again is none); the one it took before, unless another is far shorter
        float least = Float.MAX_VALUE;
        int took = 0;
        for (int n = 0; n < ways.length; n++) {
            float d = 99, w = 0;
            for (int i = 1; i <= 10 && d > TOUCH; i++) {
                float e = q.tried(into, way * at, ways[n], PUSH * i / 10);
                if (e < d - 0.05F) {
                    d = e;
                    w = PUSH * i / 10;
                }
            }
            float cost = w + Math.max(0, d - TOUCH) * 3 + (n == h.out[side] ? 0 : 0.5F);
            if (cost < least) {
                least = cost;
                best = d;
                hi = w;
                took = n;
            }
        }
        h.out[side] = took;
        lo = Math.max(0, hi - PUSH / 10);
        if (best <= TOUCH) for (int i = 0; i < 6; i++) {
            float mid = (lo + hi) / 2;
            if (q.tried(into, way * at, ways[took], mid) <= TOUCH) hi = mid;
            else lo = mid;
        }
        q.tried(into, way * at, ways[took], hi);
        ease(q, h, side, dt, false);
    }

    /** Both arms out of him. {@code who} (drawn with bones he shares with others) at {@code time}, in ticks. */
    public static void arms(Function<String, ? extends CoreGeoBone> rig, Object who, float time) {
        Held h = HELD.computeIfAbsent(who, w -> new Held());
        float dt = time - h.time;
        h.time = time;
        arm(rig, "r", h, dt);
        arm(rig, "l", h, dt);
    }

    /** Knees, seat and the bottom of him on the floor he stands on, never through it: he is lifted by as much as he would sink. */
    public static void floor(Function<String, ? extends CoreGeoBone> rig) {
        CoreGeoBone root = rig.apply("root"), torso = rig.apply("torso"), body = rig.apply("body");
        if (root == null || torso == null || body == null) return;
        float[] r = read(root);
        Matrix4f up = local(root, r);
        float low = lowest(new Matrix4f(up).mul(local(torso, read(torso))).mul(local(body, read(body))), -8, 4, 8);
        for (String s : new String[]{"leg_r", "leg_l"}) {
            CoreGeoBone leg = rig.apply(s);
            if (leg == null || leg.getScaleY() < 0.2F) continue;
            float x = Math.signum(leg.getPivotX());
            low = Math.min(low, lowest(new Matrix4f(up).mul(local(leg, read(leg))), Math.min(x, x * 7), 0, 3));
        }
        if (low >= -0.05F) return;
        float[] v = r.clone();
        v[4] -= low;
        leave(root, r, v);
    }

    private static float lowest(Matrix4f m, float x0, float y0, float half) {
        float low = 99;
        Vector3f p = new Vector3f();
        for (int i = 0; i < 4; i++) low = Math.min(low, m.transformPosition(p.set(i % 2 == 0 ? x0 : x0 + (half == 8 ? 16 : 6), y0, i < 2 ? -half : half)).y);
        return low;
    }
}
