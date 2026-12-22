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
    private static final double Y = FinaleSet.TOP + 2, RISER = Y + 1;
    /** Where each stands: melvin at the mic, the guitar and the bass either side, the drums on their riser. */
    private static final Vec3 MIC = new Vec3(13.5, Y, 602.75), GTR = new Vec3(19.3, Y, 603.4), BAS = new Vec3(8.4, Y, 603.4);
    static final Vec3 KIT = new Vec3(13.5, RISER, 606.55);

    // ------------------------------------------------------------------ the rig

    private static final double UPPER = 4.8, LOWER = 5.4, THIGH = 6, SHIN = 6;

    private record Rig(Part head, Part body, Part armR, Part foreR, Part armL, Part foreL, Part thighR, Part shinR, Part thighL, Part shinL, List<Part> face, List<Part> lips) {}

    /** melvin's mouth, his skin having none: his own lip rig (OfrendaFace), the dark inside, the teeth, the tongue, the two lips and the
     *  corners, each a box one pixel to its unit, put where the mouth's shape says. */
    private static List<Part> lips(String n, int lip, boolean glow, int in, int teeth, int tongue) {
        return List.of(Puppet.plain(n + "in", in, false, -1, 0, -4.58F, 1, 1, -4.3F), Puppet.plain(n + "teeth", teeth, false, -1, 0, -4.63F, 1, 1, -4.4F),
                Puppet.plain(n + "tongue", tongue, false, -1, 0, -4.61F, 1, 1, -4.4F), Puppet.plain(n + "lipU", lip, glow, -1, -0.42F, -4.74F, 1, 0, -4.4F),
                Puppet.plain(n + "lipL", lip, glow, -1, 0, -4.74F, 1, 0.42F, -4.4F), Puppet.plain(n + "cornR", lip, glow, -0.34F, 0, -4.7F, 0, 1, -4.4F), Puppet.plain(n + "cornL", lip, glow, 0, 0, -4.7F, 0.34F, 1, -4.4F));
    }

    /** The inside of a mouth that is painted on its skin: flat on the face, under the skin's own pixels round it. */
    private static List<Part> inside(String n, int in, int teeth, int tongue, Part... own) {
        List<Part> out = new ArrayList<>(List.of(Puppet.plain(n + "in", in, false, -1, 0, -4.05F, 1, 1, -3.98F), Puppet.plain(n + "teeth", teeth, false, -1, 0, -4.12F, 1, 1, -3.98F),
                Puppet.plain(n + "tongue", tongue, false, -1, 0, -4.1F, 1, 1, -3.98F)));
        out.addAll(List.of(own));
        return out;
    }

    private static final Map<P, Rig> RIGS = new EnumMap<>(P.class);

    private static Part limb(String id, String tex, int u, int v, int ou, int ov, float x, float y, float h, float skip) {
        List<Quad> q = new ArrayList<>();
        Puppet.box(q, x, y, -2, 4, h, 4, u, v, 64, 64, 0, false, skip, 12);
        Puppet.box(q, x, y, -2, 4, h, 4, ou, ov, 64, 64, 0.25F, false, skip, 12);
        return new Part(id, tex, q, 0xFFFFFF, false);
    }

    static {
        for (P p : P.values()) {
            String t = "papon:textures/entity/finale/player_" + p.skin + ".png", n = p.skin + "/";
            List<Quad> h = new ArrayList<>(), b = new ArrayList<>();
            Puppet.box(h, -4, -8, -4, 8, 8, 8, 0, 0, 64, 64, 0, false, 0, 8);
            Puppet.box(h, -4, -8, -4, 8, 8, 8, 32, 0, 64, 64, 0.5F, false, 0, 8);
            Puppet.box(b, -4, -12, -2, 8, 12, 4, 16, 16, 64, 64, 0, false, 0, 12);
            Puppet.box(b, -4, -12, -2, 8, 12, 4, 16, 32, 64, 64, 0.25F, false, 0, 12);
            // the skins' own eyes and brows (tools/gen_puppets.py faces paints them out of the head's picture)
            List<Part> face = switch (p) {
                case MELVIN -> List.of(Puppet.pixels(n + "eyeR", t, true, 1, 3, 2, 1, -4.1F), Puppet.pixels(n + "eyeL", t, true, 5, 3, 2, 1, -4.1F));
                case BLIND -> List.of(Puppet.pixels(n + "eyeL", t, false, 5, 4, 2, 1, -4.06F), Puppet.pixels(n + "browR", t, false, 1, 3, 2, 1, -4.2F), Puppet.pixels(n + "browL", t, false, 5, 3, 2, 1, -4.2F));
                case ZERO -> List.of(Puppet.pixels(n + "eyeR", t, false, 1, 2, 1, 3, -4.1F), Puppet.pixels(n + "eyeL", t, false, 6, 2, 1, 3, -4.1F));
                // the whites as they show through the red glass
                case MEX -> List.of(Puppet.plain(n + "eyeR", 0xC4848A, false, -2.8F, -3.85F, -4.56F, -1.2F, -3.15F, -4.4F), Puppet.plain(n + "eyeL", 0xC4848A, false, 1.2F, -3.85F, -4.56F, 2.8F, -3.15F, -4.4F),
                        Puppet.pixels(n + "browR", t, false, 1, 3, 2, 1, -4.25F), Puppet.pixels(n + "browL", t, false, 5, 3, 2, 1, -4.25F));
            };
            RIGS.put(p, new Rig(new Part(n + "head", t.replace(".png", "_bare.png"), h, 0xFFFFFF, false), new Part(n + "body", t, b, 0xFFFFFF, false),
                    limb(n + "armR", t, 40, 16, 40, 32, -2, -2, 7, 0), limb(n + "foreR", t, 40, 16, 40, 32, -2, 0, 6, 6),
                    limb(n + "armL", t, 32, 48, 48, 48, -2, -2, 7, 0), limb(n + "foreL", t, 32, 48, 48, 48, -2, 0, 6, 6),
                    limb(n + "thighR", t, 0, 16, 0, 32, -2, 0, 6, 0), limb(n + "shinR", t, 0, 16, 0, 32, -2, 0, 6, 6),
                    limb(n + "thighL", t, 16, 48, 0, 48, -2, 0, 6, 0), limb(n + "shinL", t, 16, 48, 0, 48, -2, 0, 6, 6), face, switch (p) {
                case MELVIN -> lips(n, 0xFF5A10, true, 0x1C0303, 0xFFD9A8, 0xC22818);
                case BLIND -> inside(n, 0x2A0C10, 0xF4F0E6, 0xC8606A, Puppet.pixels(n + "lip", t, false, 3, 6, 2, 1, -4.16F));
                case ZERO -> inside(n, 0x232523, 0xF4F0E6, 0xFF566F, Puppet.pixels(n + "tongueOut", t, false, 3, 6, 1, 2, -4.18F));
                case MEX -> inside(n, 0x24070A, 0xFFFFFF, 0xB84A56, Puppet.pixels(n + "tache", t, false, 3, 5, 2, 1, -4.25F), Puppet.pixels(n + "tacheR", t, false, 2, 6, 1, 1, -4.25F),
                        Puppet.pixels(n + "tacheL", t, false, 5, 6, 1, 1, -4.25F), Puppet.pixels(n + "chin", t, false, 2, 7, 4, 1, -4.2F), Puppet.plain(n + "lipL", 0x5E3522, false, -1, 0, -4.16F, 1, 0.34F, -3.98F));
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

    private static void limb(List<Placed> out, Matrix4f w, Part up, Part low, Vec3 root, Vec3 target, double a, double b, Vec3 pole, Vec3 front) {
        // a little longer when it must be: a hand never lets go of what it holds
        double k = Mth.clamp(root.distanceTo(target) / (a + b) * 1.01, 1, 1.22);
        Ik.Reach r = Ik.solve(root, target, a * k, b * k, pole, 0.15);
        Vec3 bend = r.joint().subtract(root.lerp(r.end(), 0.5));
        Vec3 f = front.scale(1.2).subtract(bend.scale(0.45 * Math.signum(bend.dot(front) == 0 ? 1 : -bend.dot(front)) * -1));
        out.add(new Placed(up, bone(w, root, r.joint(), f, a)));
        out.add(new Placed(low, bone(w, r.joint(), r.end(), f, b)));
    }

    private static Drawn drawn(P p, B b, float light, int tint) {
        Rig r = RIGS.get(p);
        List<Placed> out = new ArrayList<>();
        Matrix4f w = world(b), c = chest(b);
        out.add(new Placed(r.body, new Matrix4f(w).mul(c).rotateX((float) Math.PI)));
        // the neck carries on from the back's lean, half of it: the eyes stay up
        Matrix4f head = new Matrix4f(c).translate(0, 12, 0).rotateY(rad(b.headYaw)).rotateX(rad(b.headPitch - b.lean * 0.5)).rotateZ(rad(-b.headRoll)).rotateX((float) Math.PI);
        out.add(new Placed(r.head, new Matrix4f(w).mul(head)));
        face(out, new Matrix4f(w).mul(head), p, r, b);
        Vec3 sR = tf(c, -5.9, 10.2, 0), sL = tf(c, 5.9, 10.2, 0), fwd = tf(c, 0, 0, 1).subtract(tf(c, 0, 0, 0));
        Vec3 hR = b.handR, hL = b.handL;
        if (b.guitar) {
            Matrix4f g = guitar(b);
            hR = tf(g, -0.4, 0.6 + b.strum, 2.3);
            hL = tf(g, b.fret, -1.2, 0.2);
        }
        limb(out, w, r.armR, r.foreR, sR, hR, UPPER, LOWER, sR.add(tf(c, -9, 1, -7).subtract(tf(c, 0, 10, 0))), fwd);
        limb(out, w, r.armL, r.foreL, sL, hL, UPPER, LOWER, sL.add(tf(c, 9, 1, -6).subtract(tf(c, 0, 10, 0))), fwd);
        Vec3 jR = tf(c, -2, 0, 0), jL = tf(c, 2, 0, 0);
        limb(out, w, r.thighR, r.shinR, jR, b.footR, THIGH, SHIN, jR.add(-1.5, -4, 12), v(0, 0, 1));
        limb(out, w, r.thighL, r.shinL, jL, b.footL, THIGH, SHIN, jL.add(1.5, -4, 12), v(0, 0, 1));
        return new Drawn(p.skin, b.at, out, light, tint, 1F);
    }

    /** A piece of the face from where it is painted: scaled and turned about (ax, ay), moved by (dx, dy). */
    private static void put(List<Placed> out, Part part, Matrix4f head, float ax, float ay, float dx, float dy, float sx, float sy, float turn) {
        out.add(new Placed(part, new Matrix4f(head).translate(ax + dx, ay + dy, 0).rotateZ(rad(turn)).scale(sx, sy, 1).translate(-ax, -ay, 0)));
    }

    /** The inside of an open mouth from {@code top} to {@code low}: dark, the upper teeth, the tongue. */
    private static void inside(List<Placed> out, Matrix4f head, Rig r, float half, float top, float low, float teeth, float tongue) {
        if (low - top < 0.04F) return;
        out.add(new Placed(r.lips.get(0), new Matrix4f(head).translate(0, top, 0).scale(half, low - top, 1)));
        if (teeth > 0.04F) out.add(new Placed(r.lips.get(1), new Matrix4f(head).translate(0, top, 0).scale(half * 0.9F, Math.min(teeth, low - top), 1)));
        if (tongue > 0.04F) out.add(new Placed(r.lips.get(2), new Matrix4f(head).translate(0, low - tongue, 0).scale(half * 0.6F, tongue, 1)));
    }

    /**
     * Their faces (2026-12-21, the user: "look at their skins each deeply"): the mouth, the eyes and the brows painted on each skin are what
     * moves, in his mouth's shapes; only melvin has a mouth put on him.
     */
    private static void face(List<Placed> out, Matrix4f head, P p, Rig r, B b) {
        float[] l = b.lips != null ? b.lips : new float[]{2.1F * b.mouth, 1.05F, b.mouth > 0.15F ? 1 : 0, 0};
        float up = Math.max(0, b.brow), down = Math.max(0, -b.brow), lid = Math.max(0, 1 - b.shut);
        float teeth = 0.5F * l[2] * Mth.clamp(l[0], 0, 1), tongue = 0.55F * l[3] * Mth.clamp(l[0] - 0.5F, 0, 1);
        switch (p) {
            case MELVIN -> {
                float open = Math.min(l[0] * 0.8F, 2.1F), half = 1.5F * l[1], top = -2.9F - 0.12F * open, low = top + open;
                inside(out, head, r, half, top, low, 1.1F * teeth, 1.1F * tongue);
                out.add(new Placed(r.lips.get(3), new Matrix4f(head).translate(0, top, 0).scale(half + 0.3F, 1, 1)));
                out.add(new Placed(r.lips.get(4), new Matrix4f(head).translate(0, low, 0).scale(half + 0.15F - 0.1F * open, 1, 1)));
                if (open > 0.1F) for (int i = 0; i < 2; i++) out.add(new Placed(r.lips.get(5 + i), new Matrix4f(head).translate(i == 0 ? -half : half, top, 0).scale(1, open, 1)));
                // two lights: shut they are two lines, thrown wide on the big notes, slanted when he means it
                for (int i = 0; i < 2; i++) put(out, r.face.get(i), head, i == 0 ? -2 : 2, -4.5F, 0, 0, 1, Math.max(0.14F, lid * (1 + 0.5F * up)), (i == 0 ? 9 : -9) * down);
            }
            case BLIND -> {
                // the collar stands in front of the chin: the mouth opens up from it, its painted line the upper lip
                float open = Math.min(l[0] * 0.72F, 2F), half = l[1] + 0.12F * open, low = -0.95F, top = low - open;
                inside(out, head, r, half, top, low, teeth, tongue);
                float thin = Mth.lerp(Mth.clamp(open * 2, 0, 1), 1, 0.42F);
                put(out, r.lips.get(3), head, 0, -1, 0, open > 0.04F ? top + 1 : 0, half, thin, 0);
                // one eye: the other is shut on his skin, and stays shut
                if (lid > 0.08F) put(out, r.face.get(0), head, 2, -3, 0, 0, 1, lid * (1 + 0.3F * up), 0);
                for (int i = 0; i < 2; i++) put(out, r.face.get(1 + i), head, i == 0 ? -2 : 2, -4.5F, 0, -0.7F * up + 0.25F * b.shut, 1, 1, (i == 0 ? 14 : -14) * down);
            }
            case ZERO -> {
                // open as painted, the tongue out at the side; singing, it shuts on the tongue and opens past where it was
                float high = Mth.lerp(b.sung, 3 + 0.5F * (b.lips == null ? b.mouth : 0), 0.7F + Math.min(2.9F, l[0] * 1.15F)), half = Mth.lerp(b.sung, 1, 1.12F * l[1]);
                float top = -Math.max(3, high), low = top + high, hang = 0.95F * Mth.clamp((2.8F - high) / 1.4F, 0, 1), from = Math.max(top + 0.4F, low - 2);
                inside(out, head, r, half, top, low, b.sung * teeth, 0);
                put(out, r.lips.get(3), head, -1, -2, 1 - half, from + 2, half, (low + hang - from) / 2, 0);
                for (int i = 0; i < 2; i++) put(out, r.face.get(i), head, i == 0 ? -2.5F : 2.5F, -3, 0, 0, 1, Math.max(0.1F, lid * (1 + 0.22F * up)), 0);
            }
            case MEX -> {
                // between the moustache and the beard: the one lifts, the other drops with the jaw
                float open = Math.min(l[0] * 0.82F, 2.2F), half = l[1], top = -1.5F - 0.45F * open, low = top + open, lift = Math.max(0, -2 - top), jaw = Math.max(0, low + 0.3F + 1) * Mth.clamp(open * 3, 0, 1);
                inside(out, head, r, half, top, low, teeth, tongue);
                if (open > 0.1F) out.add(new Placed(r.lips.get(7), new Matrix4f(head).translate(0, low - 0.04F, 0).scale(half, 1, 1)));
                put(out, r.lips.get(3), head, 0, -2, 0, -lift, 0.5F + 0.5F * half, 1, 0);
                put(out, r.lips.get(4), head, -1, -2, 1 - half, -0.5F * lift, 1, 1 + 0.3F * open, 0);
                put(out, r.lips.get(5), head, 1, -2, half - 1, -0.5F * lift, 1, 1 + 0.3F * open, 0);
                put(out, r.lips.get(6), head, 0, 0, 0, jaw, 1, 1, 0);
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
        return u >= 1 ? 0.4 * side * reach * Math.max(0, 1 - (u - 1)) : side * reach * Math.sin(Math.PI * u) * (0.6 + 0.4 * Math.min(1, len / 0.3));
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

    /** The jumps (seconds into the record they LAND on), everyone's: the band's biggest hits. */
    private static final double[] JUMPS = {5.41, 10.77, 48.12, 60.04, 94.65, 107.35, 134.41, 152.17, 167.6, 178.2, 188.47};

    /** How high off the stage (px), and how folded for it (0..1). */
    private static double[] jump(double s, int who) {
        for (double j : JUMPS) {
            double u = (s - (j - 0.46)) / 0.46, late = (s - j) / 0.3, before = (s - (j - 0.66)) / 0.2;
            if (u >= 0 && u < 1) return new double[]{(13 + 3 * rnd((int) j, who)) * 4 * u * (1 - u), 0.5 * Math.sin(Math.PI * u)};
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

    /** Playing: everything common to whoever stands with a guitar. {@code hard}: how much of the song is in the body (0..1). */
    private static void groove(B b, int who, double s, double c, double hard) {
        double p = Beat.pulse(s), side = Math.sin(Math.PI * c + who * 0.6), bar = Math.sin(Math.PI * c / 4 + who);
        double[] j = jump(s, who);
        b.guitar = true;
        b.py = 11.4 - (1.5 * hard) * p + j[0] - 3.4 * j[1];
        b.px = (1.0 + 0.8 * hard) * side;
        b.lean = 6 + 9 * hard * p + 6 * bar * hard + 16 * j[1];
        b.tip = 4.5 * side;
        b.twist = 7 * bar;
        b.headPitch = -6 + 22 * hard * p + 8 * j[1];
        b.headRoll = -5 * side;
        b.headYaw = 10 * Math.sin(c * 0.4 + who * 2);
        double wide = 1 + 0.7 * hard, tuck = Math.max(0, j[0]) * 0.35;
        b.footR = v(-2.4 - wide, j[0] + tuck + 1.6 * hard * Math.max(0, side) * (1 - p), 0.8 - tuck);
        b.footL = v(2.4 + wide, j[0] + tuck * 1.6 + 1.6 * hard * Math.max(0, -side) * (1 - p), -0.6 - tuck * 1.4);
    }

    /** How hard the band is going at it by the song's own shape. */
    static double heat(double s) {
        if (s < 5.4) return 0.35;
        if (s < 20.7) return 1;
        if (s < 36.3) return 0.5;
        if (s < 47.4) return 0.7;
        if (s < 69.5) return 1;
        if (s < 84) return 0.5;
        if (s < 95) return 0.7;
        if (s < Beat.SPLIT) return 1;
        if (s < 124) return 0.15;
        if (s < 134.4) return 0.6;
        return 1;
    }

    /** Before the song: stood in their light, the instrument low, waiting, and the look each of them comes on with. */
    private static B melvin(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.at = MIC;
        b.guitar = true;
        if (!Show.playing(t)) {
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
            if (t >= CLICKS && t < SONG) nod(b, t);
            if (t >= POWEROFF && t < RESUME) dark(b, t);
            return b;
        }
        double hard = heat(s);
        groove(b, 0, s, c, hard * 0.8);
        double sung = Mth.clamp(Beat.voice(s) * 4, 0, 1);
        sing(b, s, 1);
        // at the mic while he sings: planted, leaning in to it, the chin up; off it he throws himself about
        b.px *= 1 - 0.6 * sung;
        b.lean = Mth.lerp(sung * 0.75, b.lean, 9 + 3 * Beat.pulse(s));
        b.headPitch = Mth.lerp(sung * 0.85, b.headPitch, -9 - 9 * b.mouth);
        b.headYaw *= 1 - 0.6 * sung;
        b.pz = 1.4 * sung;
        b.brow = (float) (0.9 * b.mouth - 0.3);
        b.strum = strum(Beat.STRUM, s, 2.6);
        b.fret = fret(0, c, 0);
        b.shut = (float) (sung > 0.5 && rnd((int) (c / 4), 3) < 0.3 ? 0.9 * sung : 0);
        // the big lines: a fist to the roof, a hand out to them all
        for (double[] g : new double[][]{{57.9, 60.0, 0}, {101.2, 103.0, 1}, {118.4, 121.0, 1}, {144.6, 147.2, 0}, {170.0, 171.4, 1}, {182.6, 185.2, 0}, {187.0, 188.4, 0}}) {
            double k = win(s, g[0], g[0] + 0.3, g[1] - 0.2, g[1] + 0.15);
            if (k > 0.01) lift(b, k, g[2] == 0 ? v(-10, 33 - 1.5 * Beat.pulse(s), 3) : v(-10, 24, 12), null);
        }
        // the last hit: guitar up over his head
        double up = win(s, 188.47, 188.6, 260, 261);
        if (up > 0) { b.lean = -12; b.headPitch = -20; lift(b, up, v(-10, 35, 2), null); }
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
        b.brow = (float) Math.max(b.brow, 0.9 * b.mouth - 0.3);
    }

    /** Four clicks of the sticks: heads going with them. */
    private static void nod(B b, float t) {
        double u = (t - CLICKS) / CLICK_T, p = 1 - (u - Math.floor(u));
        b.headPitch += 16 * p * p;
        b.py -= 0.7 * p * p;
    }

    /** melvin in the blackout: round to the noise behind him; a look; over to it, a hand held out. */
    private static void dark(B b, float t) {
        double turn = win(t, SCREECH + 4, SCREECH + 16, THROW + 2, THROW + 10), go = win(t, OFFER - 26, OFFER - 6, THROW - 6, RESUME);
        b.at = MIC.lerp(new Vec3(16.6, Y, 604.6), go);
        b.spin = -118 * turn;
        b.headPitch = -12 * turn + 14 * hump((t - AGAIN) / 40.0, 1);
        b.headRoll = 9 * win(t, SAG, SAG + 8, OFFER, OFFER + 10);
        walkFeet(b, go * 3.4, 1.2 * hump(ramp(t, OFFER - 26, OFFER - 6), 1));
        double out = win(t, OFFER, OFFER + 10, THROW - 8, THROW);
        if (out > 0.01) lift(b, out, v(-6, 19, 12), null);
        b.brow = (float) (0.8 * win(t, OFFER, OFFER + 8, THROW, RESUME));
    }

    /** The strumming hand off the guitar and out to {@code to} by {@code k}. */
    private static void lift(B b, double k, Vec3 to, Vec3 left) {
        Matrix4f g = guitar(b);
        b.handR = tf(g, -0.4, 0.6 + b.strum, 2.3).lerp(to.add(b.px, b.py - 12, b.pz), k);
        b.handL = tf(g, b.fret, -1.2, 0.2);
        if (left != null) b.handL = b.handL.lerp(left, k);
        b.guitar = false;
        b.free = true;
    }

    private static B blind(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.guitar = true;
        if (!Show.playing(t)) {
            // on his knees across the whole stage, sparks off them, the V screaming; stopped dead in his light
            double u = ramp(t, IN_BLIND - 22, IN_BLIND), e = 1 - (1 - u) * (1 - u), up = smooth(ramp(t, IN_BLIND + 40, IN_BLIND + 62));
            b.at = new Vec3(Mth.lerp(e, 28.0, GTR.x), Y, Mth.lerp(e, 604.2, GTR.z)).add(0, 0, 0);
            b.shown = t >= IN_BLIND - 22;
            knees(b, 1 - up, t);
            b.yaw = (float) Mth.lerp(smooth(ramp(t, IN_BLIND - 6, IN_BLIND + 2)), 130, 180);
            b.strum = t < IN_BLIND + 36 ? 2.2 * Math.sin(t * 1.9) : 1.2;
            b.fret = 5 + 3 * Math.sin(t * 0.7);
            b.mouth = (float) (0.6 * win(t, IN_BLIND - 20, IN_BLIND - 10, IN_BLIND + 30, IN_BLIND + 40));
            b.brow = 0.8F * b.mouth - 0.3F;
            if (t >= CLICKS && t < SONG) nod(b, t);
            if (t >= POWEROFF && t < RESUME) wait(b, 1, t);
            return b;
        }
        double solo = Math.max(Math.max(win(s, 0, 0.2, 5.2, 5.4), win(s, 7.9, 8.1, 10.4, 10.7)), Math.max(win(s, 107.4, 107.8, 115, 115.2), win(s, 163, 163.4, 167.2, 167.6))), hard = heat(s);
        groove(b, 1, s, c, hard);
        double[] at = place(BLIND_AT, s);
        b.at = new Vec3(at[0], Y, at[1]);
        walkFeet(b, at[2], at[3]);
        b.strum = solo > 0.5 ? strum(Beat.STRUM, s, 1.5) + 0.7 * Math.sin(s * 46) : strum(Beat.STRUM, s, 2.4);
        b.fret = fret(1, c, solo);
        // the solo: bent back over it, the neck to the roof, eyes shut, the face of a man lifting a car
        b.lean = Mth.lerp(solo, b.lean, -14 + 5 * Math.sin(c * 1.3));
        b.rise = Mth.lerp(solo, 17, 40 + 8 * Math.sin(c * 0.9));
        b.headPitch = Mth.lerp(solo, b.headPitch, -18 + 9 * Math.sin(c * 0.7));
        b.shut = (float) (solo * (0.6 + 0.4 * Math.sin(c * 0.5)));
        b.mouth = (float) (solo * (0.35 + 0.4 * Beat.guitar(s) * 3 * Math.abs(Math.sin(c * 2.2))));
        b.brow = (float) (solo * 0.9 - 0.2);
        // down on his knees for the end of the big one
        double k = win(s, 110.2, 110.7, 115.0, 115.6);
        if (k > 0) knees(b, k, t);
        if (s >= 188.47) { b.rise = 58; b.lean = -14; }
        return b;
    }

    /** Down on his knees, sat back on his heels, by {@code k}. */
    private static void knees(B b, double k, float t) {
        b.py = Mth.lerp(k, b.py, 5.4);
        b.lean = Mth.lerp(k, b.lean, -20 + 3 * Math.sin(t * 0.3));
        b.rise = Mth.lerp(k, b.rise, 42);
        b.headPitch = Mth.lerp(k, b.headPitch, -16);
        b.footR = b.footR.lerp(v(-4.2, 0.4, -6.4), k);
        b.footL = b.footL.lerp(v(4.2, 0.4, -6.4), k);
    }

    /** The others in the blackout: heads round to the noise, then to each other, then clapping over their guitars with the room. */
    private static void wait(B b, int who, float t) {
        double to = win(t, SCREECH + 2 + who * 3, SCREECH + 12 + who * 3, CLAPNOW - 6, CLAPNOW + 6);
        b.headYaw = (who == 1 ? -44 : 50) * to;
        b.headPitch = 6;
        b.py = 11.6 + 0.12 * Math.sin(t * 0.1 + who);
        b.footR = v(-4, 0, 0.6);
        b.footL = v(4, 0, -0.6);
        b.lean = 3;
        b.spin = 0;
        if (t >= CLAPPING - 6) {
            double k = smooth(ramp(t, CLAPPING - 6, CLAPPING)) * (1 - smooth(ramp(t, THROW, RESUME))), open = Show.clapping(t);
            lift(b, k, v(-0.8 - 4.5 * open, 25, 7), v(0.8 + 4.5 * open, 25, 7));
            b.headPitch = 6 - 6 * open;
        }
    }

    private static B zero(float t) {
        B b = new B();
        double s = Show.sec(t), c = Beat.count(s);
        b.guitar = true;
        b.gy = 3.0;
        b.rise = 22;
        if (!Show.playing(t)) {
            // out of the roof: he drops into his light and the stage shakes; up out of the crouch, one low note
            double fall = ramp(t, IN_ZERO - 9, IN_ZERO), down = win(t, IN_ZERO - 1, IN_ZERO + 1, IN_ZERO + 10, IN_ZERO + 26);
            b.shown = t >= IN_ZERO - 9;
            b.at = BAS.add(0, 11 * (1 - fall * fall), 0);
            b.py = 11.6 - 5.2 * down;
            b.lean = 4 + 24 * down;
            b.headPitch = 18 * down - 6;
            b.footR = v(-4 - 1.5 * down, 0, 1.5);
            b.footL = v(4 + 1.5 * down, 0, -1);
            b.strum = -1.2 + 2.6 * smooth(ramp(t, IN_ZERO + 24, IN_ZERO + 28));
            b.fret = 14;
            b.brow = -0.5F;
            if (t >= CLICKS && t < SONG) nod(b, t);
            if (t >= POWEROFF && t < RESUME) wait(b, 2, t);
            return b;
        }
        double hard = heat(s);
        groove(b, 2, s, c, 0.35 + 0.65 * hard);
        double[] at = place(ZERO_AT, s);
        b.at = new Vec3(at[0], Y, at[1]);
        walkFeet(b, at[2], at[3]);
        b.strum = strum(Beat.BASS, s, 0.9) - 0.2;
        b.fret = Mth.lerp(1 - Beat.fret(s), 7, 18);
        // the low, wide stance of a bass player, the neck out in front, the head going like a chicken's
        b.py -= 0.8;
        b.footR = b.footR.add(-0.9, 0, 1.2);
        b.footL = b.footL.add(0.9, 0, -0.8);
        b.pz = 1.0 * Math.sin(Math.PI * 2 * c);
        b.headPitch += 6 * Math.sin(Math.PI * 2 * c);
        b.mouth = (float) (0.5 * hard * Math.max(0, Math.sin(Math.PI * c * 0.5)));
        // a whole turn on his heel, twice in the night
        for (double q : new double[]{17.4, 131.0, 160.4}) b.spin += 360 * smooth(ramp(s, q, q + 0.75));
        // back to back with the guitar, or stamping on his own at the front
        double front = win(s, 78, 79, 83, 84);
        b.lean += 8 * front;
        b.rise = Mth.lerp(smooth(ramp((float) s, 188.35F, 188.6F)), b.rise, 50);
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

    /** Kit pixels to the seated player's (he sits SEAT behind the kick, facing the same way). */
    private static Vec3 fromKit(Vec3 k) { return v(-k.x, k.y, SEAT - k.z); }

    private static Vec3[] sticks(float t) {
        double s = Show.sec(t);
        Vec3 rr = v(6, 20, 7), rl = v(-6, 20, 7);
        if (Show.playing(t)) return new Vec3[]{fromKit(tip(RIGHT, s, rr)), fromKit(tip(LEFT, s, rl))};
        if (t >= CLICKS - 6 && t < SONG) {
            // held up over his head: click, click, click, click
            double u = (t - CLICKS) / CLICK_T, x = u < 0 ? 1 : u - Math.floor(u), open = 4 * Math.sin(Math.PI * Math.min(1, x * 1.05));
            return new Vec3[]{v(-0.6 - open, 37, 6), v(0.6 + open, 37, 6)};
        }
        if (t >= POWEROFF && t < RESUME) {
            // still hitting for a moment, the only one with any sound left; then nothing; then he brings the room in on the sticks
            if (t >= CLAPPING) {
                double open = 5 * Show.clapping(t);
                return new Vec3[]{v(-0.6 - open, 34, 7), v(0.6 + open, 34, 7)};
            }
            double k = t < POWEROFF + 14 ? 5 * Math.abs(Math.sin((t - POWEROFF) * 0.45)) : 0;
            return new Vec3[]{fromKit(HATS.add(0, 1 + k, 0)), fromKit(SNARE.add(0, 1 + 5 - k, 0))};
        }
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
        boolean on = Show.playing(t);
        b.at = KIT.add(0, -under(t), SEAT * K);
        b.shown = t >= ANN_MEX + 4;
        double p = on ? Beat.pulse(s) : 0, kick = on ? Beat.ring(Beat.KICK, s, 0.16) : 0, hard = on ? heat(s) : 0, crash = on ? Beat.ring(Beat.CRASH, s, 0.5) : 0;
        b.py = 11.8 + 0.8 * hard * (1 - p);
        b.lean = 7 + 5 * p * hard - 8 * crash;
        b.twist = on ? 7 * Math.sin(Math.PI * c * 0.5) : 0;
        b.tip = 4 * Math.sin(Math.PI * c) * hard;
        b.headPitch = 6 + 24 * p * hard - 20 * crash;
        b.headRoll = 7 * Math.sin(Math.PI * c * 0.5) * hard;
        b.headYaw = on ? 12 * Math.sin(c * 0.35) : 0;
        b.mouth = (float) Math.max(0.75 * crash, 0.25 * hard);
        b.footR = v(-3.4, 2.4 - 1.8 * kick, 9.2);
        b.footL = v(4.2, 0.6 + 1.0 * p, 8.2);
        Vec3[] tips = sticks(t);
        b.handR = grip(tips[0], -1);
        b.handL = grip(tips[1], 1);
        if (!on && t >= CLICKS - 6 && t < SONG) nod(b, t);
        if (!on && t < CLICKS) { b.headPitch = -6; b.mouth = 0.5F * (float) win(t, IN_MEX, IN_MEX + 3, IN_MEX + 30, IN_MEX + 40); }
        if (t >= POWEROFF && t < CLAPNOW) { b.headYaw = 34 * win(t, SCREECH + 4, SCREECH + 12, CLAPNOW - 8, CLAPNOW); b.headPitch = 2; }
        return b;
    }

    private static B body(P p, float t) {
        B b = switch (p) { case MELVIN -> melvin(t); case BLIND -> blind(t); case ZERO -> zero(t); case MEX -> mex(t); };
        b.shut = Math.max(b.shut, blink(p.ordinal(), t));
        if (p != P.MELVIN && Show.playing(t)) backs(b, Show.sec(t));
        return b;
    }

    // ------------------------------------------------------------------ out

    /** On the stage from their introductions to the end. */
    public static boolean on(float t) { return t >= ANN_MEX && t < END; }

    /** melvin waits in the dark until his own spotlight finds him. */
    public static boolean shown(P p, float t) { return on(t) && (p == P.MELVIN ? t >= ANN_MELVIN - 4 : body(p, t).shown); }

    static void draw(float t, List<Drawn> out) {
        if (!on(t)) return;
        for (P p : P.values()) if (shown(p, t)) out.add(drawn(p, body(p, t), Show.lit(p, t), Show.tint(p, t)));
    }

    /** Someone's face, or the middle of them, in the world. */
    public static Vec3 face(P p, float t) { return point(p, t, 16); }

    public static Vec3 mid(P p, float t) { return point(p, t, 7); }

    private static Vec3 point(P p, float t, double up) {
        B b = body(p, t);
        return b.at.add(tf(world(b).mul(chest(b)), 0, up, 0));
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
        boolean on = Show.playing(t);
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
        if (shown(P.MEX, t)) {
            B b = body(P.MEX, t);
            Vec3[] tips = sticks(t);
            Matrix4f w = world(b);
            for (int i = 0; i < 2; i++) {
                Vec3 g = i == 0 ? b.handR : b.handL, a = tf(w, g.x, g.y, g.z), e = tf(w, tips[i].x, tips[i].y, tips[i].z);
                out.add(aimed("stick", b.at.add(a), e.subtract(a), K * 16));
            }
        }
    }

    private static double hit(float t, float at, float len) { return t < at || t > at + len ? 0 : Math.pow(1 - (t - at) / len, 2); }

    private static void cymbal(List<Prop> out, String mesh, Vec3 k, double roll, double pitch) {
        // the kit is turned to the room: its left is the world's right
        out.add(new Prop(mesh, KIT.add(k.x * K, k.y * K, k.z * K), 180F, (float) pitch, (float) roll, (float) (K * 16)));
    }
}
