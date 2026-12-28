package com.groid.papon.client;

import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.MariachiEntity;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;

import java.util.function.Function;

/**
 * The band's hands, after whatever clip they are in and whatever song (MariachiModel): what a man plays is in his hands, and his arms go round him
 * and not through him.
 *
 *   the horn     at his lips while he blows, and nowhere near his face else: both hands to it before his chest while they wait to play, in his left hand at
 *                his side while he does anything else, held up with his fist when they shout
 *   the fiddle   at his chin to play; else along his side under his arm, the bow with it, and his right hand free
 *   the guitars  hang on their straps: the left hand stays on the neck
 *   the arms     a potato is as wide as he is deep and his shoulders are at his sides: an arm that reaches before him starts from the front of his side
 *                (the shoulder slides forward) and what it reaches for is kept out of him; the wrist keeps what the hand holds as the clip has it
 *
 * All of it in the model file's own space, px, his torso's (x to his left, -z before him; angles: tools/pose_solver.py).
 */
final class BandHands {
    /** How a thing is held. */
    private enum Hold { PLAY, READY, SIDE, TIGHT, UP }

    /** A thing's place: where its pivot is and which way it is turned. */
    private record Place(Vector3f p, Quaternionf q) {
        Place mix(Place o, float k) { return k <= 0 ? this : k >= 1 ? o : new Place(new Vector3f(p).lerp(o.p, k), new Quaternionf(q).slerp(o.q, k)); }
        Vector3f at(Vector3f v) { return q.transform(new Vector3f(v)).add(p); }
        Vector3f of(Vector3f w) { return new Quaternionf(q).conjugate().transform(new Vector3f(w).sub(p)); }
        Matrix4f matrix(Vector3f pivot) { return new Matrix4f().translation(p).rotate(q).translate(-pivot.x, -pivot.y, -pivot.z); }
    }

    /** What each of them eases between frames. */
    static final class Mem {
        private Hold hold;
        private Place from, last;
        private float since = 99;
        private final float[] on = {-1, -1};
        private final Vector3f[] reach = {null, null};
    }

    private static final float REACH = 6.5F, SHORT = 0.72F;
    private static final Vector3f[] SHOULDER = {new Vector3f(-8, 11, 0), new Vector3f(8, 11, 0)};
    private static final Vector3f LIPS = new Vector3f(0, 10.5F, -8.4F), CHIN = new Vector3f(9.996F, 6.159F, -11.754F), FROG = new Vector3f(-10, 4.5F, 0);
    /** On the horn, from its mouthpiece: the valves, his left hand under them and his right over them. */
    private static final Vector3f HORN_L = new Vector3f(1.3F, -0.4F, -4.4F), HORN_R = new Vector3f(-1.3F, 1.8F, -4.6F);
    /** On the fiddle, from its pivot: the neck, for the left hand. */
    private static final Vector3f NECK = new Vector3f(0.2F, 0.6F, -7.2F);

    /** What was written on the bones the clips mostly leave alone (place, and the fists' turn): found there again, it is ours and not a pose's. */
    private static final java.util.Map<CoreGeoBone, float[]> WROTE = new java.util.IdentityHashMap<>();       // (GeckoLib's bones are equal by name)
    private static final String[] OURS = {"arm_r", "arm_l", "hand_r", "hand_l", "trumpet", "violin", "bow"};

    private BandHands() {}

    /** Last picture's, taken off again (the bones are everybody's). */
    static void undo(Function<String, CoreGeoBone> bones) {
        for (String n : OURS) {
            CoreGeoBone b = bones.apply(n);
            float[] w = b == null ? null : WROTE.remove(b);
            if (w == null) continue;
            if (b.getPosX() == w[0]) b.setPosX(0);
            if (b.getPosY() == w[1]) b.setPosY(0);
            if (b.getPosZ() == w[2]) b.setPosZ(0);
            if (!n.startsWith("hand_")) continue;
            if (b.getRotX() == w[3]) b.setRotX(0);
            if (b.getRotY() == w[4]) b.setRotY(0);
            if (b.getRotZ() == w[5]) b.setRotZ(0);
        }
    }

    private static void wrote(Function<String, CoreGeoBone> bones) {
        if (WROTE.size() > 400) WROTE.clear();
        for (String n : OURS) {
            CoreGeoBone b = bones.apply(n);
            if (b != null) WROTE.put(b, new float[]{b.getPosX(), b.getPosY(), b.getPosZ(), b.getRotX(), b.getRotY(), b.getRotZ()});
        }
    }

    private static Hold hold(BandState s) {
        return switch (s) {
            case PLAY -> Hold.PLAY;
            case READY, COUNT, FOLLOW, GRAB, CATCH -> Hold.READY;
            case SCARED, DREAD, TAKEN, QUAKE, ROBBED -> Hold.TIGHT;
            case HYPED, PUMP -> Hold.UP;
            default -> Hold.SIDE;
        };
    }

    /** {@code lowered}: how far down what he plays is between his parts (0: he is playing). */
    static void pose(Function<String, CoreGeoBone> bones, MariachiEntity m, Mem mem, double now, float dt, float lowered) {
        BandState s = m.getBandState();
        CoreGeoBone body = bones.apply("body"), thing = bones.apply(m.getRole().instrument);
        if (body == null || thing == null) return;
        BandRole role = m.getRole();
        Matrix4f in = local(body), out = new Matrix4f(in).invert();
        Limb[] arms = {new Limb(bones, 0), new Limb(bones, 1)};
        boolean has = thing.getScaleX() > 0.5F && !(role.singer() && m.robbed());
        Hold hold = hold(s);
        CoreGeoBone brim = bones.apply("sombrero");
        boolean hat = brim != null && brim.getScaleX() > 0.5F && Math.abs(brim.getPosX()) + Math.abs(brim.getPosY()) + Math.abs(brim.getPosZ()) < 1.5F && s != BandState.TIP && s != BandState.GATHER && s != BandState.HUG && s != BandState.SCRAMBLE;
        float breath = (float) Math.sin(now * 0.11 + m.getId() * 1.7);
        Vector3f[] want = {null, null};                                         // (his torso's space)
        Place at = null, bow = null;
        if (has && role.instrument.equals("trumpet")) {
            Place lips = new Place(new Vector3f(LIPS), turned(thing));
            Place ready = new Place(new Vector3f(-3.2F, 5.4F + 0.15F * breath, -10.9F), aim(52, 6));
            Vector3f hand = out.transformPosition(new Vector3f(arms[1].at));
            Place next = switch (hold) {
                case PLAY -> lips.mix(ready, lowered);
                case READY -> ready;
                case TIGHT -> new Place(new Vector3f(-3.6F, 5.0F, -10.8F), aim(66, -6));
                case SIDE -> held(new Vector3f(11.6F, 5.3F + 0.2F * breath, -5.5F), HORN_L, aim(9, 18));
                case UP -> {                                                     // (up in the air with it, out past the brim of his hat)
                    float up = smooth((hand.y - 6) / 9);
                    yield held(new Vector3f(11.6F + 6 * up, 5.3F + 13.5F * up, -5.5F - 0.5F * up), HORN_L, aim(9 + 40 * smooth(up * 2) * (1 - 0.4F * up), 18 - 92 * up));
                }
            };
            at = settle(mem, hold, next, dt);
            want[1] = in.transformPosition(at.at(HORN_L));
            if (hold == Hold.PLAY || hold == Hold.READY) want[0] = in.transformPosition(at.at(HORN_R));
        } else if (has && role.instrument.equals("violin")) {
            Place chin = new Place(new Vector3f(CHIN), turned(thing));
            // (along his side, its strings outward, the scroll before him)
            Quaternionf flat = basis(new Vector3f(0.04F, 0.10F, -1), new Vector3f(1, 0.12F, 0));
            Place side = new Place(new Vector3f(11.0F, 5.4F + 0.2F * breath, -1.6F), flat);
            Place ready = new Place(new Vector3f(CHIN).add(0, -0.6F + 0.15F * breath, 0), new Quaternionf(chin.q).premul(new Quaternionf().rotationX(-0.14F)));
            at = settle(mem, hold, switch (hold) { case PLAY -> chin.mix(new Place(new Vector3f(CHIN).add(0.6F, -1.2F, 0), new Quaternionf(chin.q).premul(new Quaternionf().rotationX(-0.45F))), lowered); case READY -> ready; default -> side; }, dt);
            if (hold == Hold.PLAY) want[1] = in.transformPosition(at.at(chin.of(out.transformPosition(new Vector3f(arms[1].at)))));
            else want[1] = in.transformPosition(at.at(NECK));
            if (hold == Hold.SIDE || hold == Hold.TIGHT) bow = new Place(at.at(new Vector3f(3.2F, 2.0F, 3.5F)), basis(new Vector3f(0.05F, 0.03F, -1), new Vector3f(0, 1, 0)));
            else if (hold == Hold.READY) bow = new Place(null, basis(new Vector3f(0.18F, -0.12F, -1), new Vector3f(0, 1, 0)));
            else if (hold == Hold.UP) {
                float up = Mth.clamp((arms[0].at.y - 7) / 8, 0, 1);
                bow = new Place(null, basis(new Vector3f(0.12F - 1.0F * up, -0.1F + 1.2F * up, -1 + 0.6F * up), new Vector3f(0, 1, 0.2F)));
            }
        } else if (has && role.kind.equals("guitar") || has && role.singer()) {
            Matrix4f g = new Matrix4f(in).mul(local(thing));
            boolean both = hold == Hold.READY;
            Vector3f neck = switch (role.instrument) { case "requinto" -> new Vector3f(-5, 10.5F, -10.2F); case "vihuela" -> new Vector3f(0, 13, -13); case "guitarron" -> new Vector3f(0, 14, -15); default -> new Vector3f(0, 14.5F, -13); };
            Vector3f strings = switch (role.instrument) { case "requinto" -> new Vector3f(-5, 2, -12.6F); case "vihuela" -> new Vector3f(0, 2.5F, -16.5F); case "guitarron" -> new Vector3f(0, 0, -19.5F); default -> new Vector3f(0, 1, -16); };
            // (from one chord to the next, while he plays: the singer has his own)
            if (hold == Hold.PLAY) neck.y += 2.2F * (float) Math.tanh(4 * Math.sin(now * 0.12 + m.getId()));
            if ((hold != Hold.PLAY || !role.singer()) && s != BandState.HUG && s != BandState.CATCH) want[1] = g.transformPosition(neck);
            if (both && s != BandState.CATCH) want[0] = g.transformPosition(strings);
        } else mem.hold = null;
        for (int i = 0; i < 2; i++) {
            // his own arm, kept out of him; and over to what he holds
            Vector3f free = hold == Hold.PLAY && has && role.instrument.equals("violin") ? new Vector3f(arms[i].at) : in.transformPosition(clear(out.transformPosition(new Vector3f(arms[i].at)), i, hat));
            if (hold == Hold.UP && role.kind.equals("coro")) {                    // (shaking them at the sky, on either side of his face)
                Vector3f up = out.transformPosition(new Vector3f(free));
                float g = i == 0 ? -1 : 1;
                up.x += g * smooth((up.y - 9) / 5) * Math.max(0, 13 - up.x * g);
                free = in.transformPosition(up);
            }
            float to = want[i] == null ? 0 : 1;
            mem.on[i] = mem.on[i] < 0 ? to : Mth.clamp(mem.on[i] + Math.signum(to - mem.on[i]) * dt / 6, 0, 1);
            if (want[i] != null) mem.reach[i] = new Vector3f(want[i]);
            Vector3f hand = mem.reach[i] == null ? free : free.lerp(mem.reach[i], smooth(mem.on[i]));
            // (a guitarist's arms are thin at the strings: what he plays is to be seen past them)
            boolean strums = has && hold == Hold.PLAY && (role.kind.equals("guitar") || role.singer());
            if (strums && role.singer() && i == 0) hand.add(-1.6F, -0.4F, 0);
            arms[i].reach(hand, out, strums ? 0.6F : 1);
        }
        if (at != null) put(thing, in, at.matrix(pivot(thing)));
        CoreGeoBone stick = bones.apply("bow");
        if (bow != null && stick != null) {
            Vector3f p = bow.p == null ? new Vector3f(arms[0].hand) : in.transformPosition(new Vector3f(bow.p));
            put(stick, arms[0].grip(), new Place(p, bow.q).matrix(FROG));
        }
        // (a maraca, a microphone: past his fist, and not into his face)
        if (role.kind.equals("coro")) for (int i = 0; i < 2; i++) arms[i].point(in, out, i == 0 ? 6.5F : 8);
        wrote(bones);
    }

    /** Eight ticks from one hold to the next. */
    private static Place settle(Mem mem, Hold hold, Place next, float dt) {
        if (mem.hold != hold) {
            mem.from = mem.hold == null ? null : mem.last;
            mem.since = 0;
            mem.hold = hold;
        }
        mem.since += dt;
        return mem.last = mem.from == null ? next : mem.from.mix(next, smooth(mem.since / 8));
    }

    /** A hand kept out of him (his body's space): out along the line from the middle of that half of him, to the front of him or his side. */
    private static Vector3f clear(Vector3f h, int side, boolean hat) {
        float g = side == 0 ? -1 : 1, mx = 4.5F * g, dx = h.x - mx, dz = h.z, y = Mth.clamp((26.5F - h.y) / 2, 0, 1);
        float wide = dx * g > 0 ? (10.2F - 4.5F) : 14.7F, k = Math.max(Math.abs(dx) / wide, Math.abs(dz) / 10.6F);
        if (k < 1 && y > 0 && h.y >= 1) {
            if (k < 0.02F) { dz = -0.2F; k = 0.02F; }
            h.lerp(new Vector3f(mx + dx / k, h.y, dz / k), y);
        }
        // (at his cheek, and not over what is on his face)
        float over = smooth((h.y - 6) / 3) * smooth((24 - h.y) / 3) * smooth((-h.z - 6) / 3) * smooth((-h.z + 19) / 4);
        h.x += g * over * Math.max(0, 8.2F - h.x * g);
        // (a hand to his brow stays under the brim of his hat, and one in the air goes up past it)
        if (hat && h.y > 21 && Math.abs(h.z) < 15) {
            h.x += g * smooth((h.y - 23.5F) / 4) * Math.max(0, 16 - h.x * g);
            h.y = Mth.lerp(smooth((h.x * g - 13.6F) / 2.2F), 21, h.y);
        }
        return h;
    }

    /** One of his arms as the clip has it, and as it is to be. */
    private static final class Limb {
        final CoreGeoBone arm, mesh, fist, sleeve;
        final int side;
        final Quaternionf turn, hold;
        /** Where the hand is in the clip; and where it ends up. */
        final Vector3f at;
        Vector3f hand;
        private final Vector3f base;

        Limb(Function<String, CoreGeoBone> bones, int side) {
            this.side = side;
            String n = side == 0 ? "r" : "l";
            arm = bones.apply("arm_" + n);
            mesh = bones.apply("arm_" + n + "_mesh");
            fist = bones.apply("hand_" + n);
            sleeve = bones.apply("sleeve_" + n);
            turn = turned(arm);
            base = new Vector3f(arm.getPosX(), arm.getPosY(), arm.getPosZ());
            hold = new Quaternionf(turn).mul(turned(fist));
            at = turn.transform(new Vector3f(2 * (side == 0 ? -1 : 1) + fist.getPosX(), -REACH + fist.getPosY(), fist.getPosZ())).add(SHOULDER[side]).add(base);
        }

        /** The arm from the side of him, or from the front of it, to there. */
        void reach(Vector3f to, Matrix4f out, float most) {
            hand = to;
            Vector3f h = out.transformPosition(new Vector3f(to));
            float g = side == 0 ? -1 : 1, ahead = 6.8F * smooth((-h.z - 2.5F) / 7) * Mth.clamp((14 - h.x * g) / 3, 0, 1);
            Vector3f from = new Vector3f(SHOULDER[side]).add(base).add(0, 0, -ahead), v = new Vector3f(to).sub(from);
            float k = Math.max(SHORT, Mth.sqrt(Math.max(1, v.lengthSquared() - 4)) / REACH);
            Vector3f was = turn.transform(new Vector3f(2 * g, -REACH * k, 0));
            Quaternionf now = new Quaternionf().rotationTo(was, v).mul(turn);
            turn(arm, now);
            arm.setPosX(base.x);
            arm.setPosY(base.y);
            arm.setPosZ(base.z - ahead);
            float thin = Math.min(most, BandPoses.girth(k));
            mesh.setScaleX(thin);
            mesh.setScaleY(k);
            mesh.setScaleZ(thin);
            // (his sleeve is no longer than leaves his hand out of it: at its full length a short arm was all sleeve, and his hand gone)
            if (sleeve != null && sleeve.getScaleX() > 0.5F) sleeve.setScaleY(Math.min(1, (7 * k - 2.3F) / 4.8F));
            fist.setPosX(0);
            fist.setPosY(-(k - 1) * REACH);
            fist.setPosZ(0);
            turn(fist, new Quaternionf(now).conjugate().mul(hold));
        }

        Matrix4f grip() { return local(arm).mul(local(fist)); }

        /** What is in the hand ({@code far} px long, past the fist) turned out of him. */
        void point(Matrix4f in, Matrix4f out, float far) {
            Vector3f d = out.transformDirection(hold.transform(new Vector3f(0, -1, 0))).normalize(), h = out.transformPosition(new Vector3f(hand)), tip = new Vector3f(d).mul(far).add(h);
            float g = side == 0 ? -1 : 1;
            if (Math.abs(tip.x) > 10.5F || tip.y > 27 || tip.z > 9) return;
            Vector3f to = new Vector3f(d);
            if (h.z < -8) {
                to.z = Math.min(d.z, (-11 - h.z) / far);
                if (d.y > 0) to.x = g * Math.max(d.x * g, 0.8F * d.y);              // (up past his eyes, not over them)
            } else to.x = g * Math.max(d.x * g, (10.8F - h.x * g) / far);
            Quaternionf by = new Quaternionf().rotationTo(in.transformDirection(d), in.transformDirection(to.normalize()));
            turn(fist, turned(arm).conjugate().mul(by.mul(hold)));
        }
    }

    // ------------------------------------------------------------------ the rig (GeckoLib keeps x the other way about)

    private static Vector3f pivot(CoreGeoBone b) { return new Vector3f(-b.getPivotX(), b.getPivotY(), b.getPivotZ()); }

    private static Quaternionf turned(CoreGeoBone b) { return new Quaternionf().rotateZ(-b.getRotZ()).rotateY(-b.getRotY()).rotateX(b.getRotX()); }

    private static void turn(CoreGeoBone b, Quaternionf q) {
        Vector3f e = new Matrix3f().rotation(q).getEulerAnglesZYX(new Vector3f());
        b.setRotX(e.x);
        b.setRotY(-e.y);
        b.setRotZ(-e.z);
    }

    private static Matrix4f local(CoreGeoBone b) {
        Vector3f p = pivot(b);
        return new Matrix4f().translation(p.x + b.getPosX(), p.y + b.getPosY(), p.z + b.getPosZ()).rotate(turned(b)).scale(b.getScaleX(), b.getScaleY(), b.getScaleZ()).translate(-p.x, -p.y, -p.z);
    }

    /** A bone of {@code parent}'s to where {@code want} has it in his torso's space. */
    private static void put(CoreGeoBone b, Matrix4f parent, Matrix4f want) {
        Matrix4f l = b.getName().equals("bow") ? new Matrix4f(parent).invert().mul(want) : want;
        turn(b, l.getNormalizedRotation(new Quaternionf()));
        Vector3f p = pivot(b), q = l.transformPosition(new Vector3f(p));
        b.setPosX(q.x - p.x);
        b.setPosY(q.y - p.y);
        b.setPosZ(q.z - p.z);
    }

    /** Pointing that many degrees to his left, and that many down. */
    private static Quaternionf aim(float left, float down) { return new Quaternionf().rotateY(-left * Mth.DEG_TO_RAD).rotateX(-down * Mth.DEG_TO_RAD); }

    /** Its far end that way (-z), its top that way. */
    private static Quaternionf basis(Vector3f ahead, Vector3f up) {
        Vector3f z = new Vector3f(ahead).normalize().negate(), x = new Vector3f(up).cross(z).normalize(), y = new Vector3f(z).cross(x);
        return new Matrix3f(x, y, z).getNormalizedRotation(new Quaternionf());
    }

    private static Place held(Vector3f hand, Vector3f by, Quaternionf q) { return new Place(q.transform(new Vector3f(by)).negate().add(hand), q); }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
