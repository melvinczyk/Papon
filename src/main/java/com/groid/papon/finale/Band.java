package com.groid.papon.finale;

import com.groid.cine.perform.Ik;
import com.groid.papon.finale.Puppet.Drawn;
import com.groid.papon.finale.Puppet.Part;
import com.groid.papon.finale.Puppet.Placed;
import com.groid.papon.finale.Puppet.Quad;
import com.groid.papon.finale.Rope.Prop;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * The four who beat everything, playing (docs/FINALE.md §9, 2026-12-21, the user: "make it like a music video of them playing"): melvin0czyk
 * sings and plays rhythm guitar, blindhustler lead, Zerobarbecue117 bass, mysteriousmex21 drums. In their own skins on a rig with elbows,
 * knees and a waist, posed by the clock and by the record itself ({@link Beat}): every stroke of the strumming hand is a strum in the
 * recording, every stick lands on the drum that is heard, the fretting hand moves with the notes, the mouth with the words.
 *
 * <p>Everything here is in the player's own pixels (x to their left, y up, z forward, feet at 0, {@link #K} blocks to a pixel) until
 * {@link #drawn} puts it in the world.
 */
public final class Band {
    private Band() {}

    public enum P {
        MELVIN("melvin0czyk", "melvin0czyk", "VOCALS  /  GUITAR"), BLIND("blindhustler", "blindhustler", "LEAD GUITAR"),
        ZERO("zerobarbecue117", "Zerobarbecue117", "BASS"), MEX("mysteriousmex21", "mysteriousmex21", "DRUMS");

        public final String skin, title, part;

        P(String skin, String title, String part) { this.skin = skin; this.title = title; this.part = part; }
    }

    /** Blocks to a pixel: a player (15/16 of the model) a fifth bigger than life, to hold a stage among bosses. */
    public static final double K = 15.0 / 16 * 1.22 / 16, HEIGHT = 32 * K;
    static final double Y = FinaleSet.TOP + 2, RISER = Y + 1;
    /** Where each stands: melvin at the mic, the guitar and the bass either side, the drums on their riser. */
    private static final Vec3 MIC = new Vec3(13.5, Y, 602.75), GTR = new Vec3(19.3, Y, 603.4), BAS = new Vec3(8.4, Y, 603.4);
    static final Vec3 KIT = new Vec3(13.5, RISER, 606.55);

    // ------------------------------------------------------------------ the rig

    private static final double UPPER = 4.8, LOWER = 5.4, THIGH = 6, SHIN = 6;

    record Rig(Part head, Part body, Part armR, Part foreR, Part armL, Part foreL, Part thighR, Part shinR, Part thighL, Part shinL, List<Part> face, List<Part> lips) {}

    /** A mouth: one flat opening of one colour on the face (2026-12-21, the user: "don't make lips for any of them just make it a simple
     *  mouth"), a pixel to its unit, and the skin's own pixels that move with it. */
    private static List<Part> mouth(String n, int in, boolean glow, Part... own) {
        List<Part> out = new ArrayList<>(List.of(Puppet.plain(n + "in", in, glow, -1, 0, -4.05F, 1, 1, -3.98F)));
        out.addAll(List.of(own));
        return out;
    }

    private static final Map<P, Rig> RIGS = new EnumMap<>(P.class);

    private static Part limb(String id, String tex, int u, int v, int ou, int ov, float x, float y, float w, float h, float skip) {
        List<Quad> q = new ArrayList<>();
        Puppet.box(q, x, y, -2, w, h, 4, u, v, 64, 64, 0, false, skip, 12);
        Puppet.box(q, x, y, -2, w, h, 4, ou, ov, 64, 64, 0.25F, false, skip, 12);
        return new Part(id, tex, q, 0xFFFFFF, false);
    }

    /** Someone in a player's skin, with the face as it is painted ({@code slim}: three-pixel arms). */
    static Rig rig(String skin, String n, boolean slim) { return rig(skin, n, slim, "", List.of(), List.of()); }

    private static Rig rig(String skin, String n, boolean slim, String bare, List<Part> face, List<Part> lips) {
        String t = "papon:textures/entity/finale/" + skin + ".png";
        List<Quad> h = new ArrayList<>(), b = new ArrayList<>();
        Puppet.box(h, -4, -8, -4, 8, 8, 8, 0, 0, 64, 64, 0, false, 0, 8);
        Puppet.box(h, -4, -8, -4, 8, 8, 8, 32, 0, 64, 64, 0.5F, false, 0, 8);
        Puppet.box(b, -4, -12, -2, 8, 12, 4, 16, 16, 64, 64, 0, false, 0, 12);
        Puppet.box(b, -4, -12, -2, 8, 12, 4, 16, 32, 64, 64, 0.25F, false, 0, 12);
        float w = slim ? 3 : 4, r = -2, l = slim ? -1 : -2;
        return new Rig(new Part(n + "head", t.replace(".png", bare + ".png"), h, 0xFFFFFF, false), new Part(n + "body", t, b, 0xFFFFFF, false),
                limb(n + "armR", t, 40, 16, 40, 32, r, -2, w, 7, 0), limb(n + "foreR", t, 40, 16, 40, 32, r, 0, w, 6, 6),
                limb(n + "armL", t, 32, 48, 48, 48, l, -2, w, 7, 0), limb(n + "foreL", t, 32, 48, 48, 48, l, 0, w, 6, 6),
                limb(n + "thighR", t, 0, 16, 0, 32, -2, 0, 4, 6, 0), limb(n + "shinR", t, 0, 16, 0, 32, -2, 0, 4, 6, 6),
                limb(n + "thighL", t, 16, 48, 0, 48, -2, 0, 4, 6, 0), limb(n + "shinL", t, 16, 48, 0, 48, -2, 0, 4, 6, 6), face, lips);
    }

    static {
        for (P p : P.values()) {
            String t = "papon:textures/entity/finale/player_" + p.skin + ".png", n = p.skin + "/";
            // the skins' own eyes and brows (tools/gen_puppets.py faces paints them out of the head's picture)
            List<Part> face = switch (p) {
                case MELVIN -> List.of(Puppet.pixels(n + "eyeR", t, true, 1, 3, 2, 1, -4.1F), Puppet.pixels(n + "eyeL", t, true, 5, 3, 2, 1, -4.1F));
                case BLIND -> List.of(Puppet.pixels(n + "eyeL", t, false, 5, 4, 2, 1, -4.06F), Puppet.pixels(n + "browR", t, false, 1, 3, 2, 1, -4.2F), Puppet.pixels(n + "browL", t, false, 5, 3, 2, 1, -4.2F));
                case ZERO -> List.of(Puppet.pixels(n + "eyeR", t, false, 1, 2, 1, 3, -4.1F), Puppet.pixels(n + "eyeL", t, false, 6, 2, 1, 3, -4.1F));
                // the whites as they show through the red glass
                case MEX -> List.of(Puppet.plain(n + "eyeR", 0xC4848A, false, -2.8F, -3.85F, -4.56F, -1.2F, -3.15F, -4.4F), Puppet.plain(n + "eyeL", 0xC4848A, false, 1.2F, -3.85F, -4.56F, 2.8F, -3.15F, -4.4F),
                        Puppet.pixels(n + "browR", t, false, 1, 3, 2, 1, -4.25F), Puppet.pixels(n + "browL", t, false, 5, 3, 2, 1, -4.25F));
            };
            RIGS.put(p, rig("player_" + p.skin, n, false, "_bare", face, switch (p) {
                // lit like his eyes
                case MELVIN -> mouth(n, 0xFF4A00, true);
                case BLIND -> mouth(n, 0x4A1A1C, false, Puppet.pixels(n + "line", t, false, 3, 6, 2, 1, -4.03F));
                case ZERO -> mouth(n, 0x232523, false, Puppet.pixels(n + "tongueOut", t, false, 3, 6, 1, 2, -4.18F));
                case MEX -> mouth(n, 0x6E1E22, false, Puppet.pixels(n + "tache", t, false, 3, 5, 2, 1, -4.25F), Puppet.pixels(n + "tacheR", t, false, 2, 6, 1, 1, -4.25F),
                        Puppet.pixels(n + "tacheL", t, false, 5, 6, 1, 1, -4.25F), Puppet.pixels(n + "chin", t, false, 2, 7, 4, 1, -4.2F));
            }));
        }
    }

    // ------------------------------------------------------------------ a pose

    /** One of them at a time, before it is put in the world: the pelvis (px), the waist's turn (degrees: lean forward, twist to its left,
     *  tip to its left), the head's on top of it, the hands and feet (px, their targets), the instrument, the face. */
    static final class B {
        Vec3 at = Vec3.ZERO;
        float yaw = 180;
        double px, py = 12, pz, lean, twist, tip, spin;
        double headYaw, headPitch, headRoll;
        Vec3 handR = v(-8, 11, 1), handL = v(8, 11, 1), footR = v(-2.6, 0, 0), footL = v(2.6, 0, 0);
        /** The guitar in the chest's space: where, its neck's rise, how far its neck comes forward. */
        double gx = 0.6, gy = 4.2, gz = 4.4, rise = 17, fore = 12;
        boolean guitar, free;
        double strum, fret = 10;
        float mouth, brow, shut;
        /** The mouth's shape while he sings ({@link Beat#sing}), or null: {@code mouth} is how far it hangs open. */
        float[] lips;
        /** How far the lips are the song's (0 their skin's own mouth as painted, 1 singing). */
        float sung;
        boolean shown = true;
    }

    static Vec3 v(double x, double y, double z) { return new Vec3(x, y, z); }

    private static Vec3 tf(Matrix4f m, double x, double y, double z) {
        Vector3f o = m.transformPosition((float) x, (float) y, (float) z, new Vector3f());
        return new Vec3(o.x, o.y, o.z);
    }

    private static float rad(double d) { return (float) Math.toRadians(d); }

    /** The chest's space: from the pelvis up, turned at the waist. */
    private static Matrix4f chest(B b) {
        return new Matrix4f().translate((float) b.px, (float) b.py, (float) b.pz).rotateY(rad(b.twist)).rotateX(rad(b.lean)).rotateZ(rad(-b.tip));
    }

    private static Matrix4f guitar(B b) {
        return chest(b).translate((float) b.gx, (float) b.gy, (float) b.gz).rotateY(rad(-b.fore)).rotateZ(rad(b.rise));
    }

    /** From the player's pixels to the world (about {@code at}). */
    private static Matrix4f world(B b) {
        return new Matrix4f().rotateY(rad(-b.yaw + b.spin)).scale((float) K);
    }

    /** A bone from {@code a} to {@code e}, its front toward {@code front}, stretched from {@code rest} to reach. */
    private static Matrix4f bone(Matrix4f w, Vec3 a, Vec3 e, Vec3 front, double rest) {
        Vec3 y = e.subtract(a);
        double len = y.length();
        y = y.scale(1 / Math.max(1e-6, len));
        Vec3 z = front.subtract(y.scale(front.dot(y))).scale(-1);
        z = z.lengthSqr() < 1e-6 ? v(0, 0, -1) : z.normalize();
        Vec3 x = y.cross(z);
        float s = (float) (len / rest);
        return new Matrix4f(w).mul(new Matrix4f((float) x.x, (float) x.y, (float) x.z, 0, (float) y.x * s, (float) y.y * s, (float) y.z * s, 0,
                (float) z.x, (float) z.y, (float) z.z, 0, (float) a.x, (float) a.y, (float) a.z, 1));
    }

    /**
     * An arm or a leg: two bones to {@code target}, bent toward {@code pole}. Both turn about the one hinge, square to the plane they bend in, so an elbow or
     * a knee only ever opens and shuts ({@code front}: 1 a knee, its front the way it bends; -1 an elbow, its front the other way).
     */
    private static void limb(List<Placed> out, Matrix4f w, Part up, Part low, Vec3 root, Vec3 target, double a, double b, Vec3 pole, int front) {
        // a little longer when it must be: a hand never lets go of what it holds
        double k = Mth.clamp(root.distanceTo(target) / (a + b) * 1.01, 1, 1.22);
        Ik.Reach r = Ik.solve(root, target, a * k, b * k, pole, 0.15);
        Vec3 line = r.end().subtract(root), to = pole.subtract(root);
        Vec3 f = to.subtract(line.scale(to.dot(line) / Math.max(1e-6, line.lengthSqr())));
        f = f.normalize().scale(front);
        out.add(new Placed(up, bone(w, root, r.joint(), f, a)));
        out.add(new Placed(low, bone(w, r.joint(), r.end(), f, b)));
    }

    /**
     * An arm that goes anywhere (up, out, down again): bent toward {@code pole} too, but its front is carried along with it, the shortest way round from how it hangs, and the lower one's with the
     * upper one's. By the pole it would turn right over about itself every time it goes past where the pole is.
     */
    private static void loose(List<Placed> out, Matrix4f w, Matrix4f c, Part up, Part low, Vec3 root, Vec3 target, double a, double b, Vec3 pole, int side) {
        double k = Mth.clamp(root.distanceTo(target) / (a + b) * 1.01, 1, 1.22);
        Ik.Reach r = Ik.solve(root, target, a * k, b * k, pole, 0.15);
        // (from out ahead of him and down: its other end, up behind him, is where no arm goes)
        Vector3f rest = c.transformDirection(new Vector3f(side * 0.5F, -0.7F, 0.5F)).normalize(), front = c.transformDirection(new Vector3f(0, 0.5F, 0.7F)).normalize();
        Vector3f u = r.joint().subtract(root).toVector3f().normalize(), l = r.end().subtract(r.joint()).toVector3f().normalize();
        new org.joml.Quaternionf().rotationTo(rest, u).transform(front);
        out.add(new Placed(up, bone(w, root, r.joint(), new Vec3(front), a)));
        new org.joml.Quaternionf().rotationTo(u, l).transform(front);
        out.add(new Placed(low, bone(w, r.joint(), r.end(), new Vec3(front), b)));
    }

    static String name(P p) { return p.skin; }

    static Drawn drawn(P p, B b, float light, int tint) { return drawn(p.skin, RIGS.get(p), p, b, light, tint, 1F); }

    static Drawn drawn(String who, Rig r, P p, B b, float light, int tint, float alpha) {
        List<Placed> out = new ArrayList<>();
        Matrix4f w = world(b), c = chest(b);
        out.add(new Placed(r.body, new Matrix4f(w).mul(c).rotateX((float) Math.PI)));
        // the neck carries on from the back's lean, half of it: the eyes stay up
        Matrix4f head = new Matrix4f(c).translate(0, 12, 0).rotateY(rad(b.headYaw)).rotateX(rad(b.headPitch - b.lean * 0.5)).rotateZ(rad(-b.headRoll)).rotateX((float) Math.PI);
        out.add(new Placed(r.head, new Matrix4f(w).mul(head)));
        if (p != null) face(out, new Matrix4f(w).mul(head), p, r, b);
        Vec3 sR = tf(c, -5.9, 10.2, 0), sL = tf(c, 5.9, 10.2, 0);
        Vec3 hR = b.handR, hL = b.handL;
        if (b.guitar) {
            Matrix4f g = guitar(b);
            hR = tf(g, -0.4, 0.6 + b.strum, 2.3);
            hL = tf(g, b.fret, -1.2, 0.2);
        }
        Vec3 eR = sR.add(tf(c, -9, 1, -7).subtract(tf(c, 0, 10, 0))), eL = sL.add(tf(c, 9, 1, -6).subtract(tf(c, 0, 10, 0)));
        if (p == null) {
            loose(out, w, c, r.armR, r.foreR, sR, hR, UPPER, LOWER, eR, -1);
            loose(out, w, c, r.armL, r.foreL, sL, hL, UPPER, LOWER, eL, 1);
        } else {
            limb(out, w, r.armR, r.foreR, sR, hR, UPPER, LOWER, eR, -1);
            limb(out, w, r.armL, r.foreL, sL, hL, UPPER, LOWER, eL, -1);
        }
        Vec3 jR = tf(c, -2, 0, 0), jL = tf(c, 2, 0, 0);
        limb(out, w, r.thighR, r.shinR, jR, b.footR, THIGH, SHIN, jR.add(-1.5, -4, 12), 1);
        limb(out, w, r.thighL, r.shinL, jL, b.footL, THIGH, SHIN, jL.add(1.5, -4, 12), 1);
        return new Drawn(who, b.at, out, light, tint, alpha);
    }

    /** A piece of the face from where it is painted: scaled and turned about (ax, ay), moved by (dx, dy). */
    private static void put(List<Placed> out, Part part, Matrix4f head, float ax, float ay, float dx, float dy, float sx, float sy, float turn) {
        out.add(new Placed(part, new Matrix4f(head).translate(ax + dx, ay + dy, 0).rotateZ(rad(turn)).scale(sx, sy, 1).translate(-ax, -ay, 0)));
    }

    /** The mouth open from {@code top} to {@code low}. */
    private static void open(List<Placed> out, Matrix4f head, Rig r, float half, float top, float low) {
        if (low - top > 0.06F) out.add(new Placed(r.lips.get(0), new Matrix4f(head).translate(0, top, 0).scale(half, low - top, 1)));
    }

    /**
     * Their faces (2026-12-21, the user: "look at their skins each deeply"): the mouth, the eyes and the brows painted on each skin are what
     * moves, in his mouth's shapes; melvin, whose skin has no mouth, has one only while it is open.
     */
    private static void face(List<Placed> out, Matrix4f head, P p, Rig r, B b) {
        float[] l = b.lips != null ? b.lips : new float[]{2.1F * b.mouth, 1.05F, b.mouth > 0.15F ? 1 : 0, 0};
        float up = Math.max(0, b.brow), down = Math.max(0, -b.brow), lid = Math.max(0, 1 - b.shut);
        switch (p) {
            case MELVIN -> {
                float open = Math.min(l[0] * 0.62F, 1.7F);
                open(out, head, r, l[1], -2.3F - 0.5F * open, -2.3F + 0.5F * open);
                // two lights: shut they are two lines, thrown wide on the big notes, slanted when he means it
                for (int i = 0; i < 2; i++) put(out, r.face.get(i), head, i == 0 ? -2 : 2, -4.5F, 0, 0, 1, Math.max(0.14F, lid * (1 + 0.5F * up)), (i == 0 ? 9 : -9) * down);
            }
            case BLIND -> {
                // the collar stands in front of the chin: the mouth opens up from it, over the line painted there
                float open = Math.min(l[0] * 0.72F, 2F);
                put(out, r.lips.get(1), head, 0, -1, 0, 0, 1, 1, 0);
                open(out, head, r, l[1] + 0.12F * open, -0.95F - open, -0.95F);
                // one eye: the other is shut on his skin, and stays shut
                if (lid > 0.08F) put(out, r.face.get(0), head, 2, -3, 0, 0, 1, lid * (1 + 0.3F * up), 0);
                for (int i = 0; i < 2; i++) put(out, r.face.get(1 + i), head, i == 0 ? -2 : 2, -4.5F, 0, -0.7F * up + 0.25F * b.shut, 1, 1, (i == 0 ? 14 : -14) * down);
            }
            case ZERO -> {
                // open as painted, the tongue out at the side; singing, it shuts on the tongue and opens past where it was
                float high = Mth.lerp(b.sung, 3 + 0.5F * (b.lips == null ? b.mouth : 0), 0.7F + Math.min(2.9F, l[0] * 1.15F)), half = Mth.lerp(b.sung, 1, 1.12F * l[1]);
                float top = -Math.max(3, high), low = top + high, hang = 0.95F * Mth.clamp((2.8F - high) / 1.4F, 0, 1), from = Math.max(top + 0.4F, low - 2);
                open(out, head, r, half, top, low);
                put(out, r.lips.get(1), head, -1, -2, 1 - half, from + 2, half, (low + hang - from) / 2, 0);
                for (int i = 0; i < 2; i++) put(out, r.face.get(i), head, i == 0 ? -2.5F : 2.5F, -3, 0, 0, 1, Math.max(0.1F, lid * (1 + 0.22F * up)), 0);
            }
            case MEX -> {
                // between the moustache and the beard: the one lifts, the other drops with the jaw
                float open = Math.min(l[0] * 0.82F, 2.2F), half = l[1], top = -1.5F - 0.45F * open, low = top + open, lift = Math.max(0, -2 - top), jaw = Math.max(0, low + 1) * Mth.clamp(open * 3, 0, 1);
                open(out, head, r, half, top, low);
                put(out, r.lips.get(1), head, 0, -2, 0, -lift, 0.5F + 0.5F * half, 1, 0);
                put(out, r.lips.get(2), head, -1, -2, 1 - half, -0.5F * lift, 1, 1 + 0.3F * open, 0);
                put(out, r.lips.get(3), head, 1, -2, half - 1, -0.5F * lift, 1, 1 + 0.3F * open, 0);
                put(out, r.lips.get(4), head, 0, 0, 0, jaw, 1, 1, 0);
                if (lid > 0.08F) for (int i = 0; i < 2; i++) put(out, r.face.get(i), head, i == 0 ? -2 : 2, -3.15F, 0, 0, 1, lid * (1 + 0.15F * up), 0);
                for (int i = 0; i < 2; i++) put(out, r.face.get(2 + i), head, i == 0 ? -2 : 2, -4.5F, 0, -0.7F * up, 1, 1, (i == 0 ? 14 : -14) * down);
            }
        }
    }

    // ------------------------------------------------------------------ what they do

    /** A blink every few seconds. */
    private static float blink(int who, float t) {
        double u = (t / 20.0 + who * 1.7) % 3.7;
        double d = (t / 20.0 + who * 1.7) % 11.1 > 9.9 ? 0.3 : 0;      // now and then two together
        return (float) Math.max(hump(u, 0.16), hump(u - d - 0.02, d > 0 ? 0.16 : 0));
    }

    private static double hump(double u, double len) { return len <= 0 || u < 0 || u > len ? 0 : Math.sin(Math.PI * u / len); }

    private static double smooth(double u) { u = Mth.clamp(u, 0, 1); return u * u * (3 - 2 * u); }

    private static double ramp(double t, double a, double b) { return Mth.clamp((t - a) / (b - a), 0, 1); }

    private static double win(double t, double a, double b, double c, double d) { return smooth(ramp(t, a, b)) * (1 - smooth(ramp(t, c, d))); }

    /** The strumming hand off the strings' middle: through it at every strum in the record, down then up. */
    private static double strum(double[] at, double s, double reach) {
        int i = Beat.last(at, s);
        if (i < 0) return reach;
        double next = i + 1 < at.length ? at[i + 1] : at[i] + 2, len = Math.min(next - at[i], 0.7), u = (s - at[i]) / len;
        double side = i % 2 == 0 ? -1 : 1;
        // (up off the strings and down to them again by the next: never there from one instant to the next)
        return u >= 1 ? 0.4 * side * reach * Math.max(0, 1 - (u - 1)) * smooth((u - 1) * 4) * smooth((next - s) / 0.15) : side * reach * Math.sin(Math.PI * u) * (0.6 + 0.4 * Math.min(1, len / 0.3));
    }

    private static double rnd(int i, int k) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (k * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** The fretting hand along the neck (px): a place for every chord, sliding there; quicker and higher while it solos. */
    private static double fret(int who, double c, double solo) {
        double per = solo > 0.5 ? 0.5 : 2;
        int i = (int) Math.floor(c / per);
        double u = c / per - i, a = 5.5 + 7.5 * rnd(i - 1, who), b = 5.5 + 7.5 * rnd(i, who);
        if (solo > 0.5) { a = 3.6 + 6 * rnd(i - 1, who + 9); b = 3.6 + 6 * rnd(i, who + 9); }
        return Mth.lerp(smooth(u * 4), a, b) + (solo > 0.5 ? 0.25 * Math.sin(u * 40) : 0);
    }

    /** The jumps (seconds into the record they LAND on), each of theirs: only the end is everybody's. */
    private static final double[][] JUMPS = {{60.04, 134.41, 188.47}, {10.77, 48.12, 94.65, 134.41, 167.6, 188.47}, {188.47}};

    /** How high off the stage (px), and how folded for it (0..1). */
    private static double[] jump(double s, int who) {
        for (double j : JUMPS[who]) {
            double u = (s - (j - 0.46)) / 0.46, late = (s - j) / 0.3, before = (s - (j - 0.66)) / 0.2;
            if (u >= 0 && u < 1) return new double[]{(13 + 3 * rnd((int) j, who)) * 4 * u * (1 - u), 0.5 * Math.sin(Math.PI * u) + 0.7 * smooth(1 - u * 5)};
            if (late >= 0 && late < 1) return new double[]{0, 0.8 * (late < 0.25 ? smooth(late * 4) : (1 - late) * (1 - late) / 0.5625)};
            if (before >= 0 && before < 1) return new double[]{0, 0.7 * Math.sin(Math.PI / 2 * before)};
        }
        return new double[]{0, 0};
    }

    /** Where someone is on the stage through the song: from place to place, {seconds, x, z}. */
    private static double[] place(double[][] k, double s) {
        int i = 0;
        while (i + 1 < k.length && k[i + 1][0] <= s) i++;
        if (i + 1 >= k.length) return new double[]{k[i][1], k[i][2], 0, 0};
        double go = Math.min(1.7, k[i + 1][0] - k[i][0]), u = ramp(s, k[i + 1][0] - go, k[i + 1][0]), e = smooth(u);
        double dx = k[i + 1][1] - k[i][1], dz = k[i + 1][2] - k[i][2], d = Math.hypot(dx, dz);
        return new double[]{k[i][1] + dx * e, k[i][2] + dz * e, d * e, u > 0 && u < 1 && d > 0.05 ? 6 * u * (1 - u) * d / go : 0};
    }

    /** Places by the record's seconds. */
    private static final double[][] BLIND_AT = {{0, 19.3, 603.4}, {5.4, 19.3, 603.4}, {12, 19.0, 601.9}, {20.7, 19.6, 603.6}, {41.7, 16.0, 602.3}, {47.4, 19.0, 601.6}, {60, 20.2, 603.0},
            {95, 19.0, 601.5}, {107.4, 15.9, 601.4}, {115.1, 15.9, 601.4}, {121, 19.3, 603.4}, {134.4, 18.4, 601.6}, {147.5, 20.4, 602.6}, {163, 16.0, 602.2}, {168, 18.6, 601.5}, {188, 17.0, 601.5}, {200, 17.0, 601.5}},
            ZERO_AT = {{0, 8.4, 603.4}, {12, 8.4, 602.0}, {20.7, 7.9, 603.6}, {41.7, 8.8, 602.8}, {47.4, 8.4, 601.6}, {60, 10.2, 603.6}, {69.5, 8.2, 603.2}, {78, 9.4, 601.6}, {84, 8.2, 603.2}, {95, 8.6, 601.5},
                    {108, 8.0, 603.4}, {125, 8.4, 602.2}, {134.4, 8.6, 601.6}, {147.5, 10.4, 603.0}, {163, 9.4, 602.0}, {168, 8.4, 601.6}, {188, 10.2, 601.5}, {200, 10.2, 601.5}};

    private static void walkFeet(B b, double gone, double pace) {
        double w = Math.min(1, pace * 0.9), a = gone * 3.3;
        b.footR = b.footR.add(0, 2.4 * w * Math.max(0, Math.sin(a)), 3.4 * w * Math.cos(a));
        b.footL = b.footL.add(0, 2.4 * w * Math.max(0, -Math.sin(a)), -3.4 * w * Math.cos(a));
        b.py -= 0.5 * w * Math.abs(Math.sin(a));
    }

    /** Which leg the weight is on (-1 the right .. 1 the left): somewhere new every {@code per} beats, there in one, and still in between. Nobody goes with the beat. */
    private static double weight(int who, double c, double per) {
        int i = (int) Math.floor(c / per);
        return Mth.lerp(smooth((c - i * per) / 1.4), lean(i - 1, who), lean(i, who));
    }

    private static double lean(int i, int who) { return (i % 2 == 0 ? 1 : -1) * (0.45 + 0.55 * rnd(i, who + 40)); }

    /** Whether an instrument is heard (0..1): up for its own passages of the record, off the strings a moment before and after. */
    private static double plays(double[][] when, double s) {
        double k = 0;
        for (double[] w : when) k = Math.max(k, win(s, w[0] - 0.45, w[0], w[1], w[1] + 0.5));
        return k;
    }

    /** The two guitars, the bass and the drums in the recording: one clean guitar is blindhustler's, the loud passages both of theirs (Beat.GUITAR's level, read by ear). */
    private static final double[][] MEL_PLAYS = {{0, 12.0}, {34.6, 59.6}, {79.2, 115.0}, {124.2, 147.2}, {163.8, 169.4}, {177.9, 182.0}, {187.9, 200}},
            BLIND_PLAYS = {{0, 147.2}, {158.2, 169.6}, {174.8, 200}}, ZERO_PLAYS = {{0, 8.8}, {10.1, 118.2}, {125.5, 181.5}, {183.6, 185.2}, {188.4, 200}}, MEX_PLAYS = {{0, 114.95}, {124.1, 200}};

    /** Stood on both feet with the weight on one: common to whoever stands with a guitar. The feet stay where they are; the hips go over them. */
    private static void stance(B b, int who, double s, double w, double wide) {
        double[] j = jump(s, who);
        double breath = Math.sin(s * 1.5 + who * 2);
        b.guitar = true;
        // (2026-12-25: more of each: the hips well over the leg he is on, the shoulders the other way, the head after them; thrown back by the few hits that are events)
        double struck = big(s);
        b.px = 2.6 * w;
        b.py = 11.75 - 0.6 * Math.abs(w) - 0.9 * struck + 0.07 * breath + j[0] - 3.4 * j[1];
        b.tip = -5 * w;
        b.lean = 3 + 0.9 * breath + 16 * j[1] - 9 * struck;
        b.headRoll = 4 * w;
        b.headPitch = -3 + 8 * j[1] - 7 * struck;
        double tuck = j[0] * 0.35;
        b.footR = v(-2.2 - wide, j[0] + tuck + 0.35 * Math.max(0, w), 1.2 - tuck + 0.6 * w);
        b.footL = v(2.2 + wide, j[0] + tuck * 1.6 + 0.35 * Math.max(0, -w), -0.2 - tuck * 1.4 - 0.6 * w);
    }

    /** The voice with its gaps between words closed (0..1). */
    private static double voiced(double s) {
        double v = 0;
        for (int i = -4; i <= 4; i++) v += Beat.voice(s + i * 0.09);
        return smooth(v / 9 * 3);
    }

    /** How hard the band is going at it by the song's own shape. */
    static double heat(double s) {
        double h = 0.35;
        // (from one to the next in the third of a second before it)
        for (double[] k : HEATS) { if (s < k[0] - 0.33) break; h = Mth.lerp(smooth((s - k[0]) / 0.33 + 1), h, k[1]); }
        return h;
    }

    private static final double[][] HEATS = {{5.4, 1}, {20.7, 0.5}, {36.3, 0.7}, {47.4, 1}, {69.5, 0.5}, {84, 0.7}, {95, 1}, {Beat.SPLIT, 0.15}, {124, 0.6}, {134.4, 1}};

    /** Before the song: stood in their light, the instrument low, waiting, and the look each of them comes on with. */
    private static B melvin(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.at = MIC;
        b.guitar = true;
        if (t < SONG) {
            // the last one: his back to them in the light, guitar low; on his name he turns, a finger to the sky (the introductions);
            // through the blackout he stands and looks, then he goes to them
            double turn = smooth(ramp(t, IN_MELVIN - 10, IN_MELVIN + 4)), point = win(t, IN_MELVIN, IN_MELVIN + 6, IN_MELVIN + 44, IN_MELVIN + 60);
            b.spin = t < SONG ? 180 * (1 - turn) : 0;
            b.lean = 10 * (1 - turn);
            b.headPitch = Mth.lerp(turn, 26, -8 - 14 * point);
            b.footR = v(-4, 0, 0.5);
            b.footL = v(4, 0, -0.5);
            b.py = 11.6 + 0.15 * Math.sin(t * 0.11);
            b.fret = 9;
            b.strum = 1.4;
            b.brow = -0.6F;
            if (point > 0.01) lift(b, point, v(-9, 34, 2), null);
            pull(b, t);
            if (t >= CLICKS && t < SONG) nod(b, t);
            return b;
        }
        // the singer: he holds the ground at the mic and does nothing he does not mean. The guitar only where the record has a second one; else a hand on the mic
        double sung = voiced(s), play = plays(MEL_PLAYS, s), w = weight(0, c, 8), look = weight(3, c, 6);
        stance(b, 0, s, w * (1 - 0.55 * sung), 1.5);
        sing(b, s, 1);
        b.lean = Mth.lerp(sung, b.lean, 9);
        b.pz = 1.5 * sung;
        b.headPitch = Mth.lerp(sung, b.headPitch, -7 - 10 * b.mouth);
        b.headYaw = 17 * look * (1 - 0.7 * sung) + 5 * Math.sin(c * 0.23) * sung;
        b.brow = (float) (0.9 * b.mouth - 0.3);
        b.strum = strum(Beat.STRUM, s, 2.4) * play + 1.2 * (1 - play);
        b.fret = fret(0, play > 0 ? c : 0, 0);
        b.shut = (float) (sung * smooth((rnd((int) (c / 8), 3) < 0.4 ? 1 : 0) * Math.sin(Math.PI * (c / 8 - Math.floor(c / 8))) * 1.6) * 0.9);
        if (play < 0.99) {
            // round the mic while he sings; over the top of the guitar while he only listens
            Vec3 mic = v(-0.9, 23.4, 11.0).subtract(b.px, b.py - 12, b.pz), rest = v(-3.4, 14.6, 6.2);
            lift(b, 1 - play, rest.lerp(mic, s > 158.5 && s < 163 ? 0 : smooth(Math.max(sung, plays(new double[][]{{20.9, 34.4}, {69.2, 79.0}, {115.1, 124}}, s)))), null);
        }
        // the big lines: a fist to the roof, a hand out to them all
        for (double[] g : new double[][]{{57.9, 59.8, 0}, {101.2, 103.0, 1}, {118.4, 121.0, 1}, {144.6, 147.0, 0}, {170.0, 171.4, 1}, {182.6, 185.2, 0}}) {
            double k = win(s, g[0], g[0] + 0.4, g[1] - 0.3, g[1] + 0.2);
            if (k > 0.01) reach(b, k, g[2] == 0 ? v(-9, 33, 3) : v(-10, 23, 12));
        }
        after(P.MELVIN, b, t);
                return b;
    }

    private static void sing(B b, double s, double k) {
        b.lips = Beat.sing(s);
        b.lips[0] *= (float) k;
        b.sung = (float) k;
        b.mouth = Math.min(1, b.lips[0] / 2.4F);
    }

    /** The choruses: the other three shout them with him (0..1), in the same shapes. */
    private static double backing(double s) { return Math.max(win(s, 47.9, 48.1, 59.2, 59.5), Math.max(win(s, 94.5, 94.7, 107.0, 107.3), win(s, 167.5, 167.7, 188.0, 188.3))); }

    private static void backs(B b, double s) {
        double k = backing(s);
        if (k < 0.02) return;
        sing(b, s, k);
        double sung = k * Mth.clamp(Beat.voice(s) * 4, 0, 1);
        // out at them, chin up
        b.headPitch = Mth.lerp(sung * 0.6, b.headPitch, -8 - 8 * b.mouth);
        b.headYaw *= 1 - 0.7 * k;
        b.brow = (float) Math.max(b.brow, 0.9 * b.mouth - 0.3);
    }

    /** Four clicks of the sticks: heads going with them. */
    private static void nod(B b, float t) {
        double u = (t - CLICKS) / CLICK_T, p = 1 - (u - Math.floor(u));
        b.headPitch += 16 * p * p;
        b.py -= 0.7 * p * p;
    }

    /** A hand on its way goes round in front of its shoulder, never through it (an arm that passes there turns inside out). */
    private static Vec3 round(double k, int side) { double u = 4 * k * (1 - k); return v(side * 3.5 * u, 0, 5.5 * u); }

    /** The right hand from wherever it is to {@code to}. */
    private static void reach(B b, double k, Vec3 to) {
        if (!b.free) { lift(b, k, to, null); return; }
        b.handR = b.handR.lerp(to.add(b.px, b.py - 12, b.pz), k).add(round(k, -1));
    }

    /** Zero's little amp, and the chest he came in with: full of somebody else's netherite. */
    static final Vec3 AMP = new Vec3(6.55, Y, 603.7), CHEST = new Vec3(6.7, Y, 602.0);

    /** The hit rung out, and what comes after it: melvin says good night to his Wisp, and they all stand still for the picture. */
    private static void after(P p, B b, float t) {
        double hit = win(t, LASTHIT - 4, LASTHIT + 3, LASTHIT + 30, LASTHIT + 46), pic = smooth(ramp(t, SQUEEZE - 4, SQUEEZE + 8));
        switch (p) {
            case MELVIN -> {
                if (hit > 0) { b.lean = Mth.lerp(hit, b.lean, -11); b.headPitch = Mth.lerp(hit, b.headPitch, -18); reach(b, hit, v(-9, 34, 2)); }
                double type = win(t, JUNKTOO - 34, JUNKTOO - 24, SQUEEZE - 10, SQUEEZE - 2), up = win(t, JUNKTOO, JUNKTOO + 8, SQUEEZE - 10, SQUEEZE - 2), tap = type * (1 - up) * Math.max(0, Math.sin(t * 1.9));
                if (type > 0) {
                    lift(b, smooth(type * 2.5), v(-2.2, 18.4, 7.6).lerp(v(-6, 12, 6), 1 - type), v(1.6 - 0.8 * tap, 19.2, 7.2 + 0.9 * tap).lerp(v(6, 12, 5), 1 - type));
                    b.headPitch = Mth.lerp(type, b.headPitch, 24 - 40 * up);
                    b.headYaw = Mth.lerp(type, b.headYaw, -24 * up);
                    b.lean = Mth.lerp(type, b.lean, 3);
                    b.mouth = (float) (0.55 * up);
                    b.lips = null;
                    b.brow = (float) (0.7 * up);
                }
                if (pic > 0) { reach(b, pic, v(-10, 27, 5)); b.headPitch = Mth.lerp(pic, b.headPitch, -4); b.headYaw *= 1 - pic; b.mouth = (float) Math.max(b.mouth, 0.4 * pic); b.lips = null; }
            }
            case BLIND -> {
                if (hit > 0) { b.lean = Mth.lerp(hit, b.lean, -14); b.headPitch = Mth.lerp(hit, b.headPitch, -14); }
                b.rise = Mth.lerp(hit, Mth.lerp(smooth(ramp(t, LASTHIT + 30, LASTHIT + 46)), b.rise, 12), 58);
                if (t > LASTHIT + 30) b.shut = 0;
                if (pic > 0) { lift(b, pic, v(-9, 30, 4), null); b.lean = Mth.lerp(pic, b.lean, -5); b.tip = -7 * pic; b.headRoll = -8 * pic; b.headYaw *= 1 - pic; }
            }
            case ZERO -> {
                b.rise = Mth.lerp(hit, b.rise, 50);
                if (pic > 0) { lift(b, pic, v(-7, 22, 9), null); b.headRoll = 7 * pic; b.headYaw *= 1 - pic; }
            }
            case MEX -> { }
        }
    }

    /** The strumming hand off the guitar and out to {@code to} by {@code k}. */
    private static void lift(B b, double k, Vec3 to, Vec3 left) {
        Matrix4f g = guitar(b);
        b.handR = tf(g, -0.4, 0.6 + b.strum, 2.3).lerp(to.add(b.px, b.py - 12, b.pz), k).add(round(k, -1));
        b.handL = tf(g, b.fret, -1.2, 0.2);
        if (left != null) b.handL = b.handL.lerp(left, k).add(round(k, 1));
        b.guitar = false;
        b.free = true;
    }

    private static B blind(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.guitar = true;
        if (t < SONG) {
            // on his knees across the whole stage, sparks off them, the V screaming; stopped dead in his light
            double u = ramp(t, IN_BLIND - 22, IN_BLIND), e = 1 - (1 - u) * (1 - u), up = smooth(ramp(t, IN_BLIND + 14, IN_BLIND + 34));
            b.at = new Vec3(Mth.lerp(e, 28.0, GTR.x), Y, Mth.lerp(e, 604.2, GTR.z));
            b.shown = t >= IN_BLIND - 22;
            b.lean = 2;
            b.footR = v(-3.8, 0, 1.2);
            b.footL = v(3.8, 0, -0.6);
            knees(b, 1 - up, t);
            b.yaw = (float) Mth.lerp(smooth(ramp(t, IN_BLIND - 6, IN_BLIND + 2)), 130, 180);
            b.strum = t < IN_BLIND + 24 ? 2.2 * Math.sin(t * 1.9) : 1.2;
            b.fret = 5 + 3 * Math.sin(Math.min(t, IN_BLIND + 24) * 0.7);
            b.mouth = (float) (0.6 * win(t, IN_BLIND - 20, IN_BLIND - 10, IN_BLIND + 16, IN_BLIND + 26));
            b.brow = 0.8F * b.mouth - 0.3F;
            if (t >= CLICKS && t < SONG) nod(b, t);
            return b;
        }
        // the one who cannot stay anywhere: his weight thrown about, the neck swung to whoever he is playing at; and when the guitar rests, so does he
        double solo = Math.max(Math.max(win(s, 0, 0.2, 5.2, 5.4), win(s, 7.9, 8.1, 10.4, 10.7)), Math.max(win(s, 107.4, 107.8, 115, 115.2), win(s, 163, 163.4, 167.2, 167.6))), hard = heat(s), play = plays(BLIND_PLAYS, s);
        double w = weight(1, c, 5), at0 = weight(5, c, 7);
        stance(b, 1, s, w, 1.9 + 0.8 * hard);
        double[] at = place(BLIND_AT, s);
        b.at = new Vec3(at[0], Y, at[1]);
        walkFeet(b, at[2], at[3]);
        b.strum = (solo > 0.5 ? strum(Beat.STRUM, s, 1.5) + 0.7 * Math.sin(s * 46) : strum(Beat.STRUM, s, 2.4)) * play;
        b.fret = fret(1, play > 0 ? c : 0, solo);
        b.twist = 13 * at0 * (0.4 + 0.6 * hard);
        b.lean += 5 * hard - 4 * Math.max(0, w) * hard;
        b.rise = 17 + 9 * at0 * hard;
        b.headYaw = 15 * at0;
        b.headPitch = 8 * (1 - hard) + 3;
        // the solo: bent back over it, the neck to the roof, eyes shut, the face of a man lifting a car
        b.lean = Mth.lerp(solo, b.lean, -13 + 4 * Math.sin(c * 0.5));
        b.rise = Mth.lerp(solo, b.rise, 40 + 7 * Math.sin(c * 0.37));
        b.headPitch = Mth.lerp(solo, b.headPitch, -16 + 7 * Math.sin(c * 0.43));
        b.shut = (float) (solo * (0.6 + 0.4 * Math.sin(c * 0.3)));
        b.mouth = (float) (solo * (0.35 + 0.5 * Math.min(1, Beat.guitar(s)) * Math.abs(Math.sin(c * 0.8))));
        b.brow = (float) (solo * 0.9 - 0.2);
        // down on his knees for the end of the big one
        double k = win(s, 110.2, 110.7, 115.0, 115.6);
        if (k > 0) knees(b, k, t);
        if (play < 0.99) {
            // nothing to play: it hangs, his arm hangs, and he watches the others
            lift(b, 1 - play, v(-7.4, 11.6, 2.4), null);
            b.rise = Mth.lerp(play, 6, b.rise);
            b.headYaw = Mth.lerp(play, 34, b.headYaw);
        }
        b.yaw -= (float) (34 * win(t, AIR4 - 1, AIR4, OUT4 - 40, OUT4 - 10));
        after(P.BLIND, b, t);
        return b;
    }

    /** The hand down to the five from the start, to pull them up. */
    private static void pull(B b, float t) {
        double k = win(t, UP4 - 10, UP4 + 2, UP4 + 26, UP4 + 38);
        if (k <= 0) return;
        b.headPitch = Mth.lerp(k, b.headPitch, 22);
        b.headYaw *= 1 - k;
        b.lean = Mth.lerp(k, b.lean, 22);
        b.brow = (float) Mth.lerp(k, b.brow, 0.6);
        reach(b, k, v(-3, 9, 15));
    }

    /** Where each is in the picture: shoulder to shoulder, in front. */
    private static final double[] PIC_X = {12.8, 14.3, 11.3, 15.85};

    /** The picture (2026-12-22): in from wherever they were, and each their own pose; blindhustler is in the air when it is taken. */
    private static void picture(P p, B b, float t) {
        int i = p.ordinal();
        double u = smooth(ramp(t, LENS + 2 * i, LENS + 14 + 2 * i)), x = PIC_X[i], side = Math.signum(x - 13.5);
        b.at = new Vec3(x + side * 1.6 * (1 - u), Y, 601.45);
        b.yaw = 180;
        b.spin = b.px = b.pz = b.twist = b.headYaw = 0;
        b.py = 12;
        b.lean = -3;
        b.tip = 3 * side * u;
        b.headPitch = -3;
        b.headRoll = 5 * side * u;
        b.footR = v(-3.2, 0, 1);
        b.footL = v(3.2, 0, -1);
        b.lips = null;
        b.sung = 0;
        b.shut = 0;
        b.mouth = 0.55F;
        b.brow = 0.6F;
        switch (p) {
            case MELVIN -> lift(b, u, v(-9, 34, 2), null);
            case ZERO -> lift(b, u, v(-8, 28, 7), null);
            case MEX -> { b.handR = v(-7, 12, 2).lerp(v(-7.5, 32, 4), u); b.handL = v(7, 12, 2).lerp(v(7.5, 32, 4), u); }
            case BLIND -> {
                double j = Math.sin(Math.PI * ramp(t, FLASH4 - 9, FLASH4 + 9));
                b.at = b.at.add(0, 0.62 * j, 0);
                b.rise = 40;
                b.lean = -9 * j;
                b.footR = b.footR.add(-0.6, 3.4 * j, -5.5 * j);
                b.footL = b.footL.add(1.2, 2.0 * j, 3.5 * j);
                b.mouth = 0.9F;
                lift(b, u, v(-10, 33, 3), null);
            }
        }
    }

    /** Down on his knees, sat back on his heels, by {@code k}. */
    private static void knees(B b, double k, float t) {
        b.py = Mth.lerp(k, b.py, 5.4);
        b.lean = Mth.lerp(k, b.lean, -20 + 3 * Math.sin(t * 0.09));
        b.rise = Mth.lerp(k, b.rise, 42);
        b.headPitch = Mth.lerp(k, b.headPitch, -16);
        b.footR = b.footR.lerp(v(-4.2, 0.4, -6.4), k);
        b.footL = b.footL.lerp(v(4.2, 0.4, -6.4), k);
    }

    private static B zero(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.guitar = true;
        b.gy = 3.0;
        b.rise = 22;
        if (t < SONG) {
            // down out of the roof on both feet, and up
            double fall = ramp(t, IN_ZERO - 9, IN_ZERO), down = win(t, IN_ZERO - 1, IN_ZERO + 1, IN_ZERO + 10, IN_ZERO + 26), up = win(t, IN_ZERO + 26, IN_ZERO + 36, TRIO - 4, TRIO + 8);
            b.shown = t >= IN_ZERO - 9;
            b.at = BAS.add(0, 11 * (1 - fall * fall), 0);
            b.py = 11.6 - 5.2 * down + 0.12 * Math.sin(t * 0.1);
            b.lean = 4 + 24 * down;
            b.headPitch = 18 * down - 6;
            b.headYaw = 6 * Math.sin(t * 0.05);
            b.footR = v(-4 - 1.5 * down, 0, 1.5);
            b.footL = v(4 + 1.5 * down, 0, -1);
            b.strum = 1.0 + 1.6 * Math.sin((t - IN_ZERO) * 0.9) * win(t, IN_ZERO + 12, IN_ZERO + 15, IN_ZERO + 22, IN_ZERO + 28);
            b.fret = 14;
            b.brow = (float) Mth.lerp(up, -0.5, 0.6);
            if (up > 0) { lift(b, up, v(-9, 31, 3), null); }
            // down at the three at the edge of the stage; and nowhere in particular, when it comes to rent
            double glance = win(t, TRIO - 10, TRIO, TRIO + 40, TRIO + 54), rent = win(t, RENT4 + 2, RENT4 + 12, IN_MELVIN + 6, IN_MELVIN + 20);
            b.headYaw = Mth.lerp(glance, b.headYaw, -10);
            b.headPitch = Mth.lerp(glance, b.headPitch, 24);
            b.headYaw = Mth.lerp(rent, b.headYaw, 52);
            b.headPitch = Mth.lerp(rent, b.headPitch, -14);
            pull(b, t);
            if (t >= CLICKS && t < SONG) nod(b, t);
            return b;
        }
        // the bass: feet wide, planted, and the rest of him rocks slowly over them like a boat; half the time he is watching the drums
        double hard = heat(s), play = plays(ZERO_PLAYS, s), rock = Math.sin(Math.PI * c / 6), look = smooth(weight(2, c, 9) + 0.5);
        stance(b, 2, s, 0.55 * weight(2, c, 12), 3.0);
        double[] at = place(ZERO_AT, s);
        b.at = new Vec3(at[0], Y, at[1]);
        walkFeet(b, at[2], at[3]);
        b.strum = (strum(Beat.BASS, s, 0.9) - 0.2) * play;
        // to the note and there: a hand slides, it does not blink from fret to fret
        int n = Beat.last(Beat.BASS, s);
        double e = n < 0 ? 1 : smooth((s - Beat.BASS[n]) / 0.09);
        b.fret = Mth.lerp(1 - Mth.lerp(e, Beat.fret(n <= 0 ? 0 : Beat.BASS[n - 1] + 1e-4), Beat.fret(s)), 7, 18);
        b.py -= 1.1;
        b.lean = 5 + (3 + 4 * hard) * rock;
        b.pz = 0.9 * rock;
        b.rise = 22 - 5 * rock * hard;
        b.headPitch = 5 - 5 * rock;
        b.headYaw = 40 * look * (1 - backing(s));
        b.mouth = (float) (0.35 * hard * smooth(rock));
        if (play < 0.99) {
            // both hands off it, and up at the lights
            lift(b, 1 - play, v(-5.5, 13.5, 5.6), null);
            b.headPitch = Mth.lerp(play, -20, b.headPitch);
            b.headYaw = Mth.lerp(play, 12 * Math.sin(c * 0.2), b.headYaw);
        }
        after(P.ZERO, b, t);
        return b;
    }

    // ------------------------------------------------------------------ the drums

    /** What he hits (kit px: x to HIS left, y up, z from the kick toward him), as gen'd in the drums' mesh, seen from the seat. */
    private static final Vec3 SNARE = v(-5, 14.6, 9), HATS = v(11, 17.6, 9), CRASH_R = v(11, 27.4, 0), CRASH_L = v(-12, 27.4, 0), TOM = v(-4.6, 23.6, 1), FLOOR = v(-13, 13.7, 11);
    private static final double SEAT = 17;

    private record Hit(double at, Vec3 on, boolean cymbal) {}

    private static final List<Hit> RIGHT = new ArrayList<>(), LEFT = new ArrayList<>();

    static {
        // the right hand: the hats, the crash in place of one when it is heard; the left: the snare (a run of them walks round the toms)
        double last = -1;
        for (double h : Beat.HAT) {
            if (h - last < 0.13) continue;
            last = h;
            boolean crash = near(Beat.CRASH, h, 0.06);
            RIGHT.add(new Hit(h, crash ? CRASH_R : HATS, crash));
        }
        double was = -9;
        int run = 0;
        for (double n : Beat.SNARE) {
            run = n - was < 0.22 ? run + 1 : 0;
            LEFT.add(new Hit(n, run == 0 ? SNARE : run % 3 == 1 ? TOM : run % 3 == 2 ? FLOOR : SNARE, false));
            was = n;
        }
    }

    private static boolean near(double[] at, double s, double d) {
        int i = Beat.last(at, s + d);
        return i >= 0 && Math.abs(at[i] - s) <= d;
    }

    /** Where a stick's tip is: down on every hit as it is heard, up and across between. */
    private static Vec3 tip(List<Hit> hits, double s, Vec3 rest) {
        int lo = -1, hi = hits.size();
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (hits.get(mid).at <= s) lo = mid;
            else hi = mid;
        }
        Vec3 a = lo < 0 ? rest : hits.get(lo).on, b = hi >= hits.size() ? rest : hits.get(hi).on;
        double t0 = lo < 0 ? s - 1 : hits.get(lo).at, t1 = hi >= hits.size() ? s + 1 : hits.get(hi).at, len = t1 - t0;
        // a long wait: back to rest, then the wind-up for the next
        double u = len > 0.9 ? s - t0 < 0.45 ? (s - t0) / 0.9 : t1 - s < 0.45 ? 1 - (t1 - s) / 0.9 : 0.5 : (s - t0) / len;
        double high = Math.min(8, 3 + 16 * Math.min(len, 0.9));
        return a.lerp(b, smooth(u)).add(0, high * Math.pow(Math.sin(Math.PI * u), 0.75), 0);
    }

    /** A stick as an arm can take it: the same hits, the way between them rounded off over a tenth of a second (a wrist follows, it does not snap). */
    private static Vec3 stroke(List<Hit> hits, double s, Vec3 rest) {
        double[] w = {0.07, 0.24, 0.38, 0.24, 0.07};
        Vec3 sum = Vec3.ZERO;
        for (int i = 0; i < 5; i++) sum = sum.add(tip(hits, s + (i - 2) * 0.045, rest).scale(w[i]));
        return sum;
    }

    /** Kit pixels to the seated player's (he sits SEAT behind the kick, facing the same way). */
    private static Vec3 fromKit(Vec3 k) { return v(-k.x, k.y, SEAT - k.z); }

    private static Vec3[] sticks(float t) {
        if (t >= LENS) return new Vec3[]{v(-2.5, 39, 4), v(2.5, 39, 4)};
        double s = Show.sec(t);
        Vec3 rr = v(6, 20, 7), rl = v(-6, 20, 7);
        if (t >= SONG) {
            Vec3 r = fromKit(stroke(RIGHT, s, rr)), l = fromKit(stroke(LEFT, s, rl));
            // down from the count over his head into the first beat
            double in = 1 - smooth(ramp(t, SONG, SONG + 9));
            // nothing to hit: across his knees; and on the last one, both of them up
            double off = 1 - plays(MEX_PLAYS, s), end = win(t, LASTHIT + 8, LASTHIT + 26, END, END + 1);
            Vec3 way = v(0, 0, 9 * 4 * end * (1 - end));
            r = r.lerp(v(-1.5, 14.5, 15), off).lerp(v(-0.6, 37, 6), in).add(v(-3, 0, 5).scale(4 * in * (1 - in))).lerp(v(-8, 37, 4), end).add(way);
            l = l.lerp(v(1.5, 14.5, 15), off).lerp(v(0.6, 37, 6), in).add(v(3, 0, 5).scale(4 * in * (1 - in))).lerp(v(8, 37, 4), end).add(way);
            return new Vec3[]{r, l};
        }
        Vec3[] wait = entrance(t);
        if (t >= CLICKS - 16 && t < SONG) {
            // held up over his head: click, click, click, click
            double u = (t - CLICKS) / CLICK_T, x = u < 0 ? 1 : u - Math.floor(u), open = 4 * Math.sin(Math.PI * Math.min(1, x * 1.05));
            double k = smooth(ramp(t, CLICKS - 16, CLICKS - 2));
            return new Vec3[]{wait[0].lerp(v(-0.6 - open, 37, 6), k), wait[1].lerp(v(0.6 + open, 37, 6), k)};
        }
        return wait;
    }

    /** Mex's ring (Simply Swords' Tempest: the user, "you never even show the tempest weapon"): how much of it there is in his right fist, thrust at the roof from under the floor
     *  until the next is announced. */
    private static double ring(float t) { return ramp(t, ANN_MEX + 2, ANN_MEX + 6) * (1 - smooth(ramp(t, ANN_ZERO + 4, ANN_ZERO + 14))); }

    private static final double RING = 1.6;

    /** Where he holds it from: his fist, the arm straight up; a punch higher as he lands. */
    private static Vec3 ringFist(float t) { return v(-6.6, 33.5 + 1.6 * hit(t, IN_MEX, 16) + 0.35 * Math.sin(t * 0.13), 2.5); }

    /** The middle of the ring, held by its rim over his fist; null when he has none (OfrendaFx lights it). */
    public static Vec3 ringAt(float t) {
        if (!on(t) || t >= SONG || ring(t) <= 0.02 || !shown(P.MEX, t)) return null;
        B b = body(P.MEX, t);
        return b.at.add(tf(world(b), b.handR.x, b.handR.y, b.handR.z)).add(0, RING * 0.42 * ring(t), 0);
    }

    private static Vec3[] entrance(float t) {
        // his entrance: up through the floor, a stick spun in each hand, and both down on the crashes
        double hit = ramp(t, IN_MEX - 7, IN_MEX);
        Vec3 r = v(-9, 36, 4).lerp(fromKit(CRASH_R), hit * hit), l = v(9, 36, 4).lerp(fromKit(CRASH_L), hit * hit);
        double back = smooth(ramp(t, IN_MEX + 3, IN_MEX + 14));
        return new Vec3[]{r.lerp(v(-9, 34, 3), back), l.lerp(v(9, 34, 3), back)};
    }

    /** Out of the basement: how far under the stage he still is (blocks). */
    private static double under(float t) { return 3.4 * (1 - smooth(ramp(t, ANN_MEX + 6, IN_MEX - 10))); }

    /** A drummer's hand for a stick whose tip is there: back toward him and up off it. */
    private static Vec3 grip(Vec3 tip, double side) {
        Vec3 from = v(side * 7.5, 17, 2.5), d = from.subtract(tip);
        return tip.add(d.normalize().scale(8.2));
    }

    private static B mex(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        boolean on = t >= SONG;
        b.at = KIT.add(0, -under(t), SEAT * K);
        b.shown = t >= ANN_MEX + 4;
        double kick = on ? Beat.ring(Beat.KICK, s, 0.16) : 0, hard = on ? heat(s) * plays(MEX_PLAYS, s) : 0, crash = on ? big(s) : 0;
        Vec3[] tips = sticks(t);
        // he goes where his hands go: round to the hats, across to the floor tom, up to a cymbal; his own head stays out of it
        double side = 0, quiet = 0;
        if (on) for (int i = -4; i <= 4; i++) side += (tip(LEFT, s + i * 0.11, v(-6, 20, 7)).x + tip(RIGHT, s + i * 0.11, v(6, 20, 7)).x) / 18;
        side *= smooth(ramp(t, SONG, SONG + 12));
        b.py = 11.8;
        b.lean = 6 + 5 * hard - 9 * crash + 3 * quiet;
        b.twist = -1.9 * side;
        b.tip = 0.5 * side;
        b.headPitch = 7 - 18 * crash + 10 * quiet;
        b.headYaw = on ? -2.6 * side + 26 * weight(4, c, 11) * (1 - quiet) * 0.6 : 0;
        b.headRoll = -0.6 * side;
        b.mouth = (float) Math.max(0.75 * crash, 0.22 * hard);
        b.footR = v(-3.4, 2.4 - 1.8 * kick, 9.2);
        b.footL = v(4.2, 0.6, 8.2);
        if (on && plays(MEX_PLAYS, s) < 1) b.headPitch = Mth.lerp(plays(MEX_PLAYS, s), -18, b.headPitch);
        b.handR = grip(tips[0], -1);
        b.handL = grip(tips[1], 1);
        double ring = on ? 0 : ring(t);
        if (ring > 0) {
            // up on his feet with it, chest out, his face to it, the other fist down
            b.handR = b.handR.lerp(ringFist(t), ring);
            b.at = b.at.add(0, 0.34 * ring, 0);
            b.lean = Mth.lerp(ring, b.lean, -5);
        }
        if (!on && t >= CLICKS - 6 && t < SONG) nod(b, t);
        if (!on && t < CLICKS) { b.headPitch = -6; b.mouth = 0.5F * (float) win(t, IN_MEX, IN_MEX + 3, IN_MEX + 30, IN_MEX + 40); }
        return b;
    }

    /** The few crashes that are events (not the ones he rides through the choruses): 1 as it lands, gone in seven tenths of a second. */
    private static double big(double s) {
        for (double a : new double[]{10.77, 20.68, 58.11, 68.6, 94.65, 134.4, 152.17, 188.47}) if (s >= a - 0.07 && s < a + 0.7) return s < a ? smooth((s - a) / 0.07 + 1) : Math.pow(1 - (s - a) / 0.7, 2);
        return 0;
    }

    private static B body(P p, float t) {
        B b = switch (p) { case MELVIN -> melvin(t); case BLIND -> blind(t); case ZERO -> zero(t); case MEX -> mex(t); };
        b.shut = Math.max(b.shut, blink(p.ordinal(), t));
        if (p != P.MELVIN && t >= SONG) backs(b, Show.sec(t));
        if (p == P.BLIND && t >= SURF && t < TAP) {
            // sat back in the ring of a flamingo, over everybody, the V across him
            Vec3 f = Wisps.flamingo(t), d = f.subtract(Wisps.flamingo(t - 3));
            b.yaw = OfrendaBlocking.yawTo(Vec3.ZERO, d);
            b.at = f.add(0, -0.42, 0);
            b.spin = b.px = b.pz = 0;
            b.py = 9.5;
            b.lean = -30;
            b.twist = 0;
            b.headYaw = 14 * Math.sin(t * 0.08);
            b.headPitch = 16;
            b.footR = v(-3.2, 8.5 + 1.2 * Math.sin(t * 0.31), 12);
            b.footL = v(3.2, 8.5 + 1.2 * Math.sin(t * 0.31 + 2), 12);
            b.mouth = 0.8F;
            b.brow = 0.6F;
            b.shut = 0;
            lift(b, 1, v(-9 + 1.5 * Math.sin(t * 0.3), 27, 0), null);
        }
        if (t >= LENS) picture(p, b, t);
        return b;
    }

    // ------------------------------------------------------------------ out

    /** On the stage from their introductions to the end. */
    public static boolean on(float t) { return t >= ANN_MEX && t < END; }

    /** melvin waits in the dark until his own spotlight finds him. */
    public static boolean shown(P p, float t) { return on(t) && (p == P.MELVIN ? t >= IN_MELVIN - 34 : body(p, t).shown); }

    static void draw(float t, List<Drawn> out) {
        if (!on(t)) return;
        for (P p : P.values()) if (shown(p, t)) {
            // (lit by what he holds up, not by his Wisp)
            boolean ring = p == P.MEX && ringAt(t) != null;
            out.add(drawn(p, body(p, t), ring ? 1F : Show.lit(p, t), ring ? 0xFFF1DC : Show.tint(p, t)));
        }
    }

    /** Someone's face, or the middle of them, in the world. */
    public static Vec3 face(P p, float t) { return point(p, t, 16); }

    public static Vec3 mid(P p, float t) { return point(p, t, 7); }

    private static Vec3 point(P p, float t, double up) {
        B b = body(p, t);
        return b.at.add(tf(world(b).mul(chest(b)), 0, up, 0));
    }

    /** Where someone stands, or will (the lights look for them there before they are on). */
    static Vec3 place(P p, float t) {
        if (p == P.MEX) return KIT.add(0, 0, SEAT * K);
        float from = switch (p) { case BLIND -> IN_BLIND - 22; case ZERO -> IN_ZERO + 2; default -> IN_MELVIN - 34; };
        Vec3 spot = p == P.MELVIN ? MIC : p == P.BLIND ? GTR : BAS;
        return shown(p, t) && t >= from ? spot.lerp(feet(p, t), smooth(ramp(t, from, from + 12))) : spot;
    }

    /** The strings under the strumming hand. */
    public static Vec3 strings(P p, float t) {
        B b = body(p, t);
        return b.at.add(tf(world(b).mul(guitar(b)), 3, 0, 1));
    }

    public static Vec3 feet(P p, float t) { return body(p, t).at; }

    public static float yaw(P p, float t) { B b = body(p, t); return b.yaw - (float) b.spin; }

    /** A mesh at a matrix (rigid, about {@code at}) as the scene's props are placed: yaw, pitch, roll. */
    private static Prop prop(String mesh, Vec3 at, Matrix4f m, double scale) {
        Vector3f x = m.transformDirection(1, 0, 0, new Vector3f()).normalize(), y = m.transformDirection(0, 1, 0, new Vector3f()).normalize(), z = m.transformDirection(0, 0, 1, new Vector3f()).normalize();
        double pitch = Math.asin(Mth.clamp(-z.y, -1, 1));
        return new Prop(mesh, at.add(tf(m, 0, 0, 0)), (float) Math.toDegrees(Math.atan2(z.x, z.z)), (float) Math.toDegrees(pitch), (float) Math.toDegrees(Math.atan2(x.y, y.y)), (float) scale);
    }

    private static Prop aimed(String mesh, Vec3 at, Vec3 dir, double scale) {
        Vec3 d = dir.normalize();
        return new Prop(mesh, at, (float) Math.toDegrees(Math.atan2(d.x, d.z)), (float) Math.toDegrees(Math.asin(-d.y)), 0F, (float) scale);
    }

    /** Their instruments (the finale's prop meshes, tools/finale_props/show). */
    static void props(float t, List<Prop> out) {
        out.add(new Prop("drums", KIT, 180F, 0F, 0F, (float) (K * 16)));
        double s = Show.sec(t);
        boolean on = t >= SONG;
        // the cymbals rock as they are hit
        double hat = on ? Beat.ring(Beat.HAT, s, 0.14) : 0, cr = on ? Beat.ring(Beat.CRASH, s, 1.1) : hit(t, IN_MEX, 24), sw = Math.sin((on ? s * 20 : t) * 1.7);
        cymbal(out, "hihat", HATS.add(0, -0.4 + 0.25 * hat, 0), 0, 0);
        cymbal(out, "cymbal", CRASH_R.add(0, -0.4, 0), -12 + 20 * cr * sw, 5);
        cymbal(out, "cymbal", CRASH_L.add(0, -0.4, 0), 12 + (on ? 6 : 20) * cr * sw, 5);
        if (!on(t)) return;
        for (P p : new P[]{P.MELVIN, P.BLIND, P.ZERO}) {
            if (!shown(p, t)) continue;
            B b = body(p, t);
            out.add(prop(p == P.MELVIN ? "strat" : p == P.BLIND ? "flyingv" : "bass", b.at, world(b).mul(guitar(b)), K * 16));
        }
        // the amp, and his chest: down out of the roof with him
        out.add(new Prop("amp", AMP, 180F, 0F, 0F, 0.6F));
        double chest = ramp(t, IN_ZERO - 5, IN_ZERO + 4);
        // (the lid flies up as it lands, falls back and settles)
        double lid = ramp(t, IN_ZERO + 4, IN_ZERO + 9) * (1 - 0.22 * Math.exp(-Math.max(0, t - IN_ZERO - 9) / 7) * (1 - Math.cos(Math.max(0, t - IN_ZERO - 9) * 0.7)));
        if (chest > 0) Vanilla.chest(out, CHEST.add(0, 11 * (1 - chest * chest), 0), 172F, (float) (0.08 + 0.92 * lid), 1F);
        if (t >= JUNKTOO - 30 && t < Room.cut(SQUEEZE - 2)) {
            B b = body(P.MELVIN, t);
            out.add(new Prop("phone", b.at.add(tf(world(b), b.handR.x + 1.6, b.handR.y + 1.2, b.handR.z + 0.8)), b.yaw, 28F, 0F, 0.42F));
        }
        if (shown(P.MEX, t)) {
            B b = body(P.MEX, t);
            Vec3[] tips = sticks(t);
            Matrix4f w = world(b);
            for (int i = 0; i < 2; i++) {
                if (i == 0 && t < SONG && ring(t) > 0.5) continue;       // (the ring is in that hand)
                Vec3 g = i == 0 ? b.handR : b.handL, a = tf(w, g.x, g.y, g.z), e = tf(w, tips[i].x, tips[i].y, tips[i].z);
                out.add(aimed("stick", b.at.add(a), e.subtract(a), K * 16));
            }
            double ring = t < SONG ? ring(t) : 0;
            if (ring > 0.02) {
                // it goes slowly round like a wheel, its face to the room and a little either way
                out.add(new Prop(Vanilla.TEMPEST, ringAt(t), (float) (180 + 14 * Math.sin(t * 0.07)), 0F, t * 3.2F, (float) (RING * ring)));
            }
        }
    }

    private static double hit(float t, float at, float len) { return t < at - 1.4F || t > at + len ? 0 : t < at ? smooth((t - at) / 1.4 + 1) : Math.pow(1 - (t - at) / len, 2); }

    private static void cymbal(List<Prop> out, String mesh, Vec3 k, double roll, double pitch) {
        // the kit is turned to the room: its left is the world's right
        out.add(new Prop(mesh, KIT.add(k.x * K, k.y * K, k.z * K), 180F, (float) pitch, (float) roll, (float) (K * 16)));
    }
}
