package com.groid.papon.finale;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.groid.papon.finale.Ofrenda.*;

/**
 * Act I's light and paper, worked out from the clock alone like everything else (no particles: the same on every screen and in the
 * animatic): the glint on his tooth, the rays out of the photo, the blast he comes out in (flash, rings, marigold petals and papel
 * picado thrown over the mourners and settling on the grass), the light he leaves behind him in the air, his landing, the smoke off
 * the candle, the glint on the ticket. Drawn by client/FinaleFx, exported by the simulator for tools/finale_animatic.py.
 */
public final class OfrendaFx {
    private OfrendaFx() {}

    /**
     * Quads: four corners (x y z), r g b, the alpha at the first two corners and at the last two, 1 for added light (0: solid paint).
     * Glows: round soft lights facing the eye: x y z, radius, r g b, alpha.
     * Pictures: another mod's own, full bright, seen from both sides ({@link Picture}).
     */
    public record Frame(List<float[]> quads, List<float[]> glows, List<Picture> pictures) {}

    /** A piece of a texture (a file of a mod's assets) on four corners: x y z each, then u v each (0..1). */
    public record Picture(String texture, float[] at) {}

    private static final float[] BLUE = {0.45F, 0.78F, 1.0F}, PALE = {0.82F, 0.94F, 1.0F}, GOLD = {1.0F, 0.93F, 0.7F};
    /** Marigold petals (two in three), and scraps of papel picado. */
    private static final float[][] PAPER = {{1.0F, 0.56F, 0.06F}, {1.0F, 0.68F, 0.12F}, {0.95F, 0.46F, 0.04F}, {0.95F, 0.18F, 0.55F}, {0.15F, 0.75F, 0.72F}, {0.55F, 0.3F, 0.85F}};
    private static final Vec3 PHOTO = FinaleSet.PHOTO.add(0, 0.52, 0.08);
    /** Where his teeth are in the photo (tools/finale_props/src/portrait.py). */
    private static final Vec3 TOOTH = FinaleSet.PHOTO.add(-0.04, 0.36, 0.09);
    private static final int PETALS = 110;

    /** The white of the blast over the whole picture, 0..1 (0xC8EBFF). */
    public static float flash(float t) {
        return Math.max(hit(t, POP, 14) * 0.85F, hit(t, LAND, 8) * 0.22F);
    }

    /** How blue the altar's candles burn: while the photo is alive, until he has gone from the altar. */
    public static float flames(float t) { return Math.min(ramp(t, GLOW, GLOW + 8), 1 - ramp(t, SPOT, SPOT + 60)); }

    /** The light he gives the ones round him, 0..1 (blazing as he comes out). */
    public static float light(float t) {
        if (t < RISE) return 0;
        return Math.max(0.55F, Math.max(hit(t, POP, 30), hit(t, LAND, 24)));
    }

    public static Frame at(float t, Vec3 eye) {
        List<float[]> q = new ArrayList<>(), g = new ArrayList<>();
        // the glint on his tooth, and again as he winks in the photo
        glint(q, g, t - TING, TOOTH, 0.2F, GOLD, eye);
        glint(q, g, t - SMIRK - 3, TOOTH, 0.2F, PALE, eye);
        rays(q, g, t);
        blast(q, g, t, eye);
        petals(q, t);
        trail(g, t);
        landing(q, g, t);
        smoke(g, t);
        // the glint on the ticket; his own, on the wink to us
        glint(q, g, t - SPOT, FinaleSet.TICKET.add(0.1, 0.3, 0.06), 0.42F, GOLD, eye);
        if (t >= WINK_AT) {
            OfrendaBlocking.Pose p = OfrendaBlocking.ghost(t);
            glint(q, g, t - WINK_AT - 3, p.local(OfrendaBlocking.GHOST_FACE + 0.06, -0.3, OfrendaBlocking.GHOST_EYE), 0.3F, PALE, eye);
        }
        // the ticket's ghost shines a little
        OfrendaBlocking.Ticket k = OfrendaBlocking.ghostTicket(t);
        if (k.shown()) g.add(glow(k.at().add(0, 0.12, 0), 0.75F, BLUE, 0.22F));
        if (t >= ROAD - 40) road(q, g, t, eye);
        // Act III: the dust off whoever is through the door like a cork, and off whoever lands; him through both of them
        if (t >= HOGGO && t < ROOM + 40) {
            puffs(g, t - JAM, new Vec3(11.8, FinaleSet.TOP + 2.2, 565.6), 1.3, 21);
            puffs(g, (t - UNJAM) * 1.2F, new Vec3(11.8, FinaleSet.TOP + 1.4, 566.4), 1.9, 23);
            puffs(g, (t - DROP - 6) * 1.6F, Rope.SET_MARK.add(0, -0.3, 0), 0.7, 25);
            for (int i = 0; i < 2; i++) puffs(g, t - ROOM + 1, new Vec3(11.8 + 3.5 * i, FinaleSet.TOP + 0.9 + 0.8 * i, 566.8), 1.9, 27 + i);
        }
        if (t >= SOULFIRE - 2 && t < OUT4) drinks(q, g, t, eye);
        if (t >= WISPS - 4 && t < END) show(q, g, t, eye);
        List<Picture> p = new ArrayList<>();
        if (t >= SLASH4 - 20 && t < SLASH4 + 16) stroke(p, t, eye);
        return new Frame(q, g, p);
    }

    // ------------------------------------------------------------------ Act IV, the Roaring Knight's stroke

    /**
     * The Roaring Knight's slash as his own mod draws it: the red line laid through what will be cut, turning into place as it thins (its slash.geo and slash.animation, "west_east", twenty ticks
     * before), the line itself shooting in along it, the black crescent of the sword (its "slash" particle, six pictures) and the white squares that fly off the cut (its "charge").
     */
    private static void stroke(List<Picture> out, float t, Vec3 eye) {
        float s = (t - SLASH4) / 20F + 1;
        Vec3 mid = Room.CAKE_AT.add(0, Room.CAKE_UP + 0.62, 0);
        float turn = (float) Math.toRadians(-45 - 135 * out2(s / 0.875F)), laid = (float) Math.sin(Math.min(1, s / 0.9583F) * Math.PI / 2);
        if (s < 0.9583F) line(out, mid, turn, 0, 25 + 35 * laid, 2.8F * (1 - laid), 3.2F * (1 - laid), 0, 0.1F);
        if (s >= 0.9583F) {
            float in = Math.min(1, (s - 0.8333F) / 0.2084F), far = (float) (-333 / 16.0 * (1 - Math.sqrt(1 - (in - 1) * (in - 1))));
            float w = s < 1 ? 4 * back((s - 0.9583F) / 0.0417F) : s < 1.125F ? 4 : 4 * (1 - out2((s - 1.125F) / 0.5417F));
            float len = s < 1 ? 16 + 24 * back((s - 0.9583F) / 0.0417F) : s < 1.125F ? 40 + 30 * out2((s - 1) / 0.125F) : 70 - 6.3F * out2((s - 1.125F) / 0.5417F);
            if (w > 0) line(out, mid, turn, far, len, w, w, 4, 0);
        }
        float d = t - SLASH4;
        if (d < 0) return;
        // (his particle lives five ticks; here it has nine, to be seen)
        if (d < 9) board(out, "roaring:textures/particle/slash_" + (1 + Math.min(5, (int) (d / 1.5F))) + ".png", Room.CAKE_AT.add(-0.1, 1.75, 1.1), 2.6, 0.06 * d, eye);
        for (int i = 0; i < 44 && d < 12; i++) {
            Vec3 from = mid.add((i - 21.5) * 0.3, 1.2 * (rnd(i, 61) - 0.3), 1.4 * (rnd(i, 62) - 0.5));
            double go = 1 - Math.pow(0.8, d);
            board(out, "roaring:textures/particle/charge_" + (1 + Math.min(2, (int) (d / 4))) + ".png", from.add(2 * (rnd(i, 63) - 0.5) * go, 2 * (rnd(i, 64) - 0.2) * go, 2 * (rnd(i, 65) - 0.5) * go), 0.16, 0, eye);
        }
    }

    private static float out2(float u) { u = Math.max(0, Math.min(1, u)); return 1 - (1 - u) * (1 - u); }

    private static float back(float u) { float v = u - 1; return 1 + 2.70158F * v * v * v + 1.70158F * v * v; }

    /** The mod's slash box (16 x 2 x 2 pixels of its geo), stretched, turned about the upright, slid along itself; its pixels start at {@code v0} in the picture. */
    private static void line(List<Picture> out, Vec3 mid, float turn, float slid, float len, float high, float deep, int v0, float inflate) {
        double x = (0.5 + inflate / 16) * len, y = (1 + inflate) / 16 * high, z = (1 + inflate) / 16 * deep;
        Vec3 along = new Vec3(Math.cos(turn), 0, -Math.sin(turn)), side = new Vec3(Math.sin(turn), 0, Math.cos(turn)), up = new Vec3(0, y, 0);
        Vec3 c = mid.add(along.scale(slid)), a = c.subtract(along.scale(x)), b = c.add(along.scale(x)), s = side.scale(z);
        String tex = "roaring:textures/entities/slash.png";
        picture(out, tex, a.add(up).subtract(s), b.add(up).subtract(s), b.subtract(up).subtract(s), a.subtract(up).subtract(s), 2, v0 + 2, 18, v0 + 4, 64);
        picture(out, tex, a.add(up).add(s), b.add(up).add(s), b.subtract(up).add(s), a.subtract(up).add(s), 20, v0 + 2, 36, v0 + 4, 64);
        picture(out, tex, a.add(up).subtract(s), b.add(up).subtract(s), b.add(up).add(s), a.add(up).add(s), 2, v0, 18, v0 + 2, 64);
        picture(out, tex, a.subtract(up).subtract(s), b.subtract(up).subtract(s), b.subtract(up).add(s), a.subtract(up).add(s), 18, v0, 34, v0 + 2, 64);
    }

    /** A whole picture facing the eye, as a particle does. */
    private static void board(List<Picture> out, String tex, Vec3 at, double half, double roll, Vec3 eye) {
        Vec3 to = at.subtract(eye).normalize(), r = to.cross(new Vec3(0, 1, 0)).normalize(), u = r.cross(to);
        Vec3 a = r.scale(Math.cos(roll) * half).add(u.scale(Math.sin(roll) * half)), b = u.scale(Math.cos(roll) * half).subtract(r.scale(Math.sin(roll) * half));
        picture(out, tex, at.subtract(a).add(b), at.add(a).add(b), at.add(a).subtract(b), at.subtract(a).subtract(b), 0, 0, 1, 1, 1);
    }

    private static void picture(List<Picture> out, String tex, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, float of) {
        out.add(new Picture(tex, new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z, (float) d.x, (float) d.y, (float) d.z,
                u0 / of, v0 / of, u1 / of, v0 / of, u1 / of, v1 / of, u0 / of, v1 / of}));
    }

    // ------------------------------------------------------------------ Act IV, the two drinks

    private static final float[] SOUL = {0.35F, 0.85F, 1.0F};

    /** Ignis's soul fire: it catches round Papon's glass (SOULFIRE), holds Ignis's own up (LIFT), burns low on both, and puffs where they
     *  touch (CLINK). */
    private static void drinks(List<float[]> q, List<float[]> g, float t, Vec3 eye) {
        Vec3 his = Room.glass(t).add(0, 0.2, 0), ignis = Room.ignisGlass(t).add(0, 0.2, 0);
        float flick = 0.85F + 0.15F * (float) Math.sin(t * 0.9), lit = ramp(t, SOULFIRE - 2, SOULFIRE + 4) * (1 - ramp(t, FADE_OUT, FADE_OUT + FADE_T));
        g.add(glow(his, 0.42F, SOUL, 0.3F * lit * flick));
        g.add(glow(ignis, 0.42F, SOUL, 0.3F * ramp(t, LIFT, LIFT + 6) * lit * flick));
        // the curl of it round his glass as it catches: sparks up a turn and a half
        float c = t - SOULFIRE;
        for (int i = 0; i < 12; i++) {
            float s = c - i * 0.9F;
            if (s < 0 || s > 16) continue;
            double a = i * 0.75 + s * 0.22, r = 0.24 - 0.008 * s;
            g.add(glow(his.add(Math.cos(a) * r, -0.2 + s * 0.045, Math.sin(a) * r), 0.13F, SOUL, 0.8F * (1 - s / 16F)));
        }
        // the clink
        float p = hit(t, CLINK, 16);
        if (p <= 0) return;
        Vec3 at = Room.glass(CLINK).add(-0.1, 0.32, -0.05);
        g.add(glow(at, 0.5F + (1 - p) * 0.7F, SOUL, 0.7F * p));
        for (int i = 0; i < 10; i++) {
            double a = i * 0.63, r = (1 - p) * (0.35 + 0.35 * rnd(i, 23));
            g.add(glow(at.add(Math.cos(a) * r, (1 - p) * (0.3 + 0.5 * rnd(i, 29)), Math.sin(a) * r), 0.12F + 0.1F * rnd(i, 31), SOUL, 0.8F * p));
        }
        glint(q, g, t - CLINK, at, 0.35F, PALE, eye);
    }

    // ------------------------------------------------------------------ Act IV, the show

    private static final double FLOOR = FinaleSet.TOP;
    private static final float[] SPOTLIGHT = {1.0F, 0.95F, 0.82F}, FIRE = {1.0F, 0.55F, 0.16F}, FIRE_CORE = {1.0F, 0.9F, 0.55F}, DUST = {0.62F, 0.5F, 0.34F};
    private static final float[][] CONFETTI = {{0.95F, 0.25F, 0.2F}, {0.2F, 0.75F, 0.35F}, {0.98F, 0.95F, 0.9F}, {1.0F, 0.75F, 0.15F}, {0.75F, 0.35F, 0.95F}};

    /** The four Wisps' glow and the light each throws down on its player, the lamps' beams off the truss, the fire along the lip of the stage on the hits, what each player comes in with, Paimon's dust, the sparks off
     *  the pole, the confetti of the last hit. */
    private static void show(List<float[]> q, List<float[]> g, float t, Vec3 eye) {
        for (Wisps.W w : Wisps.W.values()) {
            float l = Wisps.light(w, t), k = Wisps.beam(w, t);
            if (l <= 0) continue;
            Vec3 at = Wisps.at(w, t);
            boolean lens = at.distanceTo(eye) < 3;
            if (!lens) { g.add(glow(at, 0.75F + 0.5F * l, w.rgb, 0.2F + 0.32F * l)); g.add(glow(at, 2.4F * l, w.rgb, 0.16F * l)); }
            if (k <= 0.02F) continue;
            Band.P p = w.player();
            Vec3 to = Band.shown(p, t) ? Band.feet(p, t) : p == Band.P.MEX ? Band.KIT : null;
            if (to == null) continue;
            to = new Vec3(to.x, FLOOR + (p == Band.P.MEX ? 3 : 2), to.z);
            Vec3 d = to.subtract(at);
            beam(q, at, d.normalize(), d.length(), 0.1, 1.25, w.rgb, 0.2F * k * Math.min(1, 0.45F + l), eye);
            pool(q, to.add(0, 0.03, 0), 1.35, w.rgb, 0.24F * k);
        }
        // the doors: dust off them at every blow; and the smoke still hanging where the slime comes from
        for (int b : new int[]{0, 26, 38, 66}) puffs(g, t - BOOM - b, new Vec3(13.6, FLOOR + 1.6, 567.0), 1.7, 3 + b);
        if (t >= SLIME_IN - 2 && t < SLIME_IN + 90) for (int i = 0; i < 9; i++) g.add(glow(new Vec3(10.6 + 0.75 * i, FLOOR + 0.5 + 0.02 * (t - SLIME_IN) + 0.4 * rnd(i, 5), 564.2 + 0.6 * Math.sin(i * 2.1)), 1.1F, PUFF, 0.07F * (1 - ramp(t, SLIME_IN + 40, SLIME_IN + 90))));
        // two hands that could break walls; what the creeper was holding in; the wrong setting
        puffs(g, (t - CLASP) * 1.6F, Room.CLASP_AT, 0.8, 11);
        // the Yeti's fist in Sirok's side
        puffs(g, (t - HURL4) * 1.4F, new Vec3(-2.3, FLOOR + 3.9, 591.4), 1.1, 17);
        if (t >= LETGO && t < LETGO + 60) for (int i = 0; i < 16; i++) g.add(glow(Room.CREEPER_AT.add(1.1 * Math.sin(i * 2.4) * (0.4 + 0.02 * (t - LETGO)), 0.6 + 0.05 * i + 0.012 * (t - LETGO), -0.6 + 0.9 * Math.cos(i * 1.7)), 0.9F, STINK, 0.17F * ramp(t, LETGO, LETGO + 5) * (1 - ramp(t, LETGO + 30, LETGO + 60))));
        if (t >= CHARGE4 && t < ZAP + 12) {
            Vec3 e = Room.LASER_EYE;
            float c = ramp(t, CHARGE4, ZAP), shot = ramp(t, ZAP - 1, ZAP + 1) * (1 - ramp(t, ZAP + 5, ZAP + 12));
            // Cataclysm's own death laser (its textures/entity/harbinger/death_laser_beam.png and laser_beam.png, in quads: an amber ball in a crimson rim, growing by steps; a bar of crimson, orange down its middle)
            float grown = 0.12F + 0.42F * (float) Math.ceil(c * 6) / 6F * (1 - 0.6F * ramp(t, ZAP + 5, ZAP + 12));
            Vec3 d = new Vec3(0.25, 0.62, 1).normalize(), to = e.add(d.scale(16));
            for (int k = 0; k < 3; k++) disc(q, e.add(eye.subtract(e).normalize().scale(0.05 + 0.02 * k)), grown * new float[]{1F, 0.8F, 0.6F}[k], LASER_[k], eye);
            for (int i = 0; i < 10; i++) { double u = 1 - ((t * 0.07 + i * 0.1) % 1), w = i * 2.4; g.add(glow(e.add(Math.cos(w) * 1.3 * u, Math.sin(w) * 1.3 * u, 0.2 * u), 0.1F, LASER_[1], 0.8F * c * (1 - shot))); }
            g.add(glow(e, 0.5F + 0.9F * c + 1.2F * shot, LASER_[1], 0.3F + 0.35F * c));
            if (shot > 0.02F) {
                double wob = 1 + 0.12 * Math.sin(t * 2.6);
                for (int k = 0; k < 3; k++) bar(q, e, to, new double[]{0.4, 0.24, 0.1}[k] * shot * wob, LASER_[k], eye.add(0, 0, 0), 0.02 * k);
                bar(q, e, to, 0.9 * shot, LASER_[0], eye, -0.02, 0.35F);
                for (int k = 0; k < 14; k++) { double a = rnd(k, 71) * Math.PI * 2, v = (0.06 + 0.12 * rnd(k, 72)) * (t - ZAP + 1); g.add(glow(to.add(Math.cos(a) * v, -0.3 - 0.03 * v * (t - ZAP), Math.sin(a) * v), 0.22F, k % 2 == 0 ? LASER_[1] : LASER_[2], 0.9F * shot)); }
            }
        }
        for (Rigs.Sheet s : Rigs.sheets(t)) sheet(q, g, s, t);
        if (t < DIM - 2) return;
        // his own, at the side, while he calls them on
        if (t >= DIM + 12 && t < SONG - 20) {
            Vec3 h = OfrendaBlocking.ghost(t).at();
            spot(q, g, new Vec3(h.x, FLOOR + 2, h.z), 0.6F * ramp(t, DIM + 12, DIM + 24) * (1 - ramp(t, ANN_GO + 20, SONG - 20)), eye);
        }
        float lamps = Show.lamps(t);
        if (lamps > 0.03F) for (int i = 0; i < Show.LAMPS.length; i++) {
            Vec3 from = Show.LAMPS[i].add(0, -0.3, 0), to = Show.lampAt(i, t), d = to.subtract(from);
            float[] c = Show.lampRgb(i, t);
            beam(q, from, d.normalize(), d.length(), 0.12, 1.15, c, 0.16F * lamps, eye);
            g.add(glow(from, 0.7F, c, 0.7F * Math.min(1, lamps)));
            pool(q, new Vec3(to.x, to.y + 0.03, to.z), 1.4, c, 0.2F * lamps);
        }
        // the banner's and the footlights' warmth breathing with the song
        if (Show.playing(t) && !Show.dark(t)) for (int i = 0; i < 10; i++) g.add(glow(new Vec3(-0.5 + i * 3, FLOOR + 2.1, 600.1), 0.8F, SPOTLIGHT, 0.2F));
        // the way they come in: the floor thrown up round the drums, the stage's dust under Zero, sparks off Blind's knees
        puffs(g, t - IN_MEX, Band.KIT, 1.9, 1);
        // Mex's ring, flame and frost: its own light round it, sparks thrown off its rim, a flash as it goes up
        Vec3 ring = Band.ringAt(t);
        if (ring != null) {
            float[] flame = {1.0F, 0.5F, 0.16F}, frost = {0.35F, 0.72F, 1.0F};
            double a = Math.toRadians(t * 3.2);
            float live = 0.85F + 0.15F * (float) Math.sin(t * 0.9);
            for (int i = 0; i < 2; i++) g.add(glow(ring.add((i == 0 ? 0.42 : -0.42) * Math.cos(a), (i == 0 ? 0.42 : -0.42) * Math.sin(a), 0.1), 1.15F, i == 0 ? flame : frost, 0.34F * live));
            for (int i = 0; i < 14; i++) {
                float s = (t * 0.045F + rnd(i, 61)) % 1;
                double b = a + i * Math.PI * 2 / 14, r = 0.72 + 0.65 * s;
                g.add(glow(ring.add(Math.cos(b) * r, Math.sin(b) * r + 0.25 * s, 0), 0.11F * (1 - s) + 0.03F, i % 2 == 0 ? flame : frost, 0.9F * (1 - s)));
            }
            glint(q, g, t - IN_MEX, ring, 1.1F, PALE, eye);
        }
        puffs(g, t - IN_ZERO, new Vec3(8.4, FLOOR + 2, 603.4), 1.6, 2);
        float slide = t - (IN_BLIND - 22);
        if (slide >= 0 && slide < 34) for (int i = 0; i < 40; i++) {
            float born = rnd(i, 41) * 22, d = slide - born;
            if (d < 0 || d > 12) continue;
            Vec3 from = Band.feet(Band.P.BLIND, IN_BLIND - 22 + born);
            g.add(glow(from.add(0.1 * d * (0.5 + rnd(i, 42)), 0.1 + 0.16 * d * rnd(i, 43) - 0.012 * d * d, (rnd(i, 44) - 0.5) * 0.12 * d), 0.13F, FIRE_CORE, 0.9F * (1 - d / 12)));
        }
        // fire along the lip of the stage
        for (int at : Show.BLASTS) {
            float d = t - at;
            if (d < 0 || d > 26) continue;
            for (int i = 0; i < 6; i++) flame(q, g, new Vec3(1.5 + i * 4.8, FLOOR + 2, 600.35), d - (i % 2) * 2, i, eye);
        }
        // two eyes in the dark; and the small light it holds up
        if (t >= CAVE - 2 && t < BURST4) {
            float open = ramp(t, CAVE + 2, CAVE + 6) * (t >= CAVE + 14 && t < CAVE + 17 ? 0.1F : 1);
            for (Vec3 e : Bosses.eyes(t)) { g.add(glow(e, 0.085F, PALE, open)); g.add(glow(e, 0.2F, PALE, 0.3F * open)); }
            float lit = ramp(t, TORCH, TORCH + 5);
            if (lit > 0) { Vec3 f = Bosses.hand("dweller", t).add(0, 0.62, 0); g.add(glow(f, 0.4F, FIRE_CORE, 0.9F * lit)); g.add(glow(f, 3.2F + 0.15F * (float) Math.sin(t * 0.9), FIRE, 0.3F * lit)); }
        }
        // the line down: sparks off the pole
        float zap = t - DARK4;
        if (zap >= 0 && zap < 24) for (int i = 0; i < 46; i++) {
            float d = zap - rnd(i, 81) * 8;
            if (d < 0 || d > 14) continue;
            double a = rnd(i, 82) * Math.PI * 2, v = 0.12 + 0.22 * rnd(i, 83);
            g.add(glow(new Vec3(Room.POLE.x + Math.cos(a) * v * d, FLOOR + 9.6 + 0.2 * d * rnd(i, 84) - 0.022 * d * d, Room.POLE.z + Math.sin(a) * v * d), 0.5F, i % 3 == 0 ? PALE : SOUL, 1 - d / 14));
        }
        // confetti: the drop after the dark, and the end
        confetti(q, t - BURST4, 0.7F);
        confetti(q, t - Ofrenda.at(167.6), 0.8F);
        confetti(q, t - LASTHIT, 1F);
    }

    private static final float[][] LASER_ = {{0.66F, 0.1F, 0.17F}, {1.0F, 0.42F, 0.1F}, {1.0F, 0.76F, 0.16F}};

    /** A solid bar between two points, turned to the eye. */
    private static void bar(List<float[]> q, Vec3 a, Vec3 b, double w, float[] c, Vec3 eye, double near) { bar(q, a, b, w, c, eye, near, -1F); }

    private static void bar(List<float[]> q, Vec3 a, Vec3 b, double w, float[] c, Vec3 eye, double near, float glow) {
        Vec3 to = eye.subtract(a).normalize().scale(near), side = b.subtract(a).cross(a.subtract(eye)).normalize().scale(w);
        a = a.add(to); b = b.add(to);
        q.add(quad(a.add(side), a.subtract(side), b.subtract(side), b.add(side), c, glow < 0 ? 1 : glow, glow < 0 ? 1 : glow, glow >= 0));
    }

    /** A flat disc of eight sides, turned to the eye. */
    private static void disc(List<float[]> q, Vec3 c, double r, float[] rgb, Vec3 eye) {
        Vec3 n = eye.subtract(c).normalize(), x = n.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(n);
        for (int i = 0; i < 4; i++) {
            Vec3[] p = new Vec3[3];
            for (int k = 0; k < 3; k++) { double a = (i * 2 + k + 0.5) * Math.PI / 4; p[k] = c.add(x.scale(r * Math.cos(a))).add(y.scale(r * Math.sin(a))); }
            q.add(quad(c, p[0], p[1], p[2], rgb, 1, 1, false));
        }
    }

    /** Three by five, a row of bits a line: enough to write a name with. */
    private static final int[] LETTERS = {025755, 065656, 034443, 065556, 074647, 074644, 034553, 055755, 072227, 011152, 055655, 044447, 057755, 065555, 025552, 065644, 025573, 065655, 034216, 072222, 055557, 055552, 055775, 055255, 055222, 071247};
    private static final String[] NAMES = {"NAGA", "LICH", "MINOSHROOM", "HYDRA", "UR GHAST", "ALPHA YETI", "SNOW QUEEN", "WITHER", "MALEDICTUS", "SCYLLA", "LEVIATHAN", "MONSTROSITY", "SUN SPIRIT", "SIROK"};
    private static final float[] INK = {0.55F, 1.0F, 1.0F}, STRUCK = {1.0F, 0.2F, 0.12F}, LEAF_ = {0.25F, 0.75F, 0.9F}, ROD = {0.35F, 0.95F, 1.0F};

    /** Helvar's ledger, as Groid World draws it (HelvarFx.ledger): a sheet of light between two rods, a rule down each side, names written down it a line at a time, some of them struck out and burning. */
    private static void sheet(List<float[]> q, List<float[]> g, Rigs.Sheet s, float t) {
        if (s.open() < 0.01F) return;
        Vec3 r = new Vec3(s.front().z, 0, -s.front().x).normalize(), up = new Vec3(0, 1, 0), tl = s.top().subtract(r.scale(s.w() / 2));
        double h = s.h() * s.open(), w = s.w(), k = w / 3.4;
        pane(q, tl, r, up, 0, 0, w, h, LEAF_, 0.2F * s.light());
        pane(q, tl, r, up, 0, -0.06 * k * 1.4, w, 0.06 * k * 1.4, ROD, 0.85F * s.light());
        pane(q, tl, r, up, 0, h - 0.04 * k, w, h + 0.1 * k, ROD, 0.85F * s.light());
        pane(q, tl, r, up, 0.1 * k, 0, 0.13 * k, h, ROD, 0.3F * s.light());
        pane(q, tl, r, up, w - 0.13 * k, 0, w - 0.1 * k, h, ROD, 0.3F * s.light());
        double px = w / 50, line = px * 7.4;
        for (int n = 0; n < NAMES.length; n++) {
            double y = 0.26 * k + (n - s.scroll()) * line;
            if (y < 0.1 * k || y + 5 * px > h - 0.1 * k) continue;
            boolean struck = n % 5 == 1 || n == 8;
            String name = NAMES[n];
            for (int i = 0; i < name.length(); i++) {
                int c = name.charAt(i) - 'A';
                if (c < 0) continue;
                for (int row = 0; row < 5; row++) for (int col = 0; col < 3; col++) if ((LETTERS[c] >> (3 * (4 - row)) >> (2 - col) & 1) == 1)
                    pane(q, tl.add(s.front().scale(0.012)), r, up, 0.24 * k + px * (4 * i + col), y + px * row, 0.24 * k + px * (4 * i + col + 1), y + px * (row + 1), struck ? STRUCK : INK, (struck ? 0.65F : 0.95F) * s.light());
            }
            if (struck) pane(q, tl.add(s.front().scale(0.016)), r, up, 0.2 * k, y + 2 * px, 0.3 * k + px * 4 * name.length(), y + 3 * px, STRUCK, 0.95F * s.light());
        }
        g.add(glow(s.top().add(0, -h / 2, 0), (float) (0.75 * w), LEAF_, 0.13F * s.light()));
    }

    private static void pane(List<float[]> q, Vec3 tl, Vec3 r, Vec3 up, double x0, double y0, double x1, double y1, float[] c, float a) {
        q.add(quad(tl.add(r.scale(x0)).add(up.scale(-y0)), tl.add(r.scale(x1)).add(up.scale(-y0)), tl.add(r.scale(x1)).add(up.scale(-y1)), tl.add(r.scale(x0)).add(up.scale(-y1)), c, a, a, true));
    }

    private static void spot(List<float[]> q, List<float[]> g, Vec3 floor, float k, Vec3 eye) {
        Vec3 from = new Vec3(floor.x * 0.8 + 13.5 * 0.2, FLOOR + 10.4, floor.z - 3.2), d = floor.subtract(from);
        beam(q, from, d.normalize(), d.length(), 0.16, 1.5, SPOTLIGHT, 0.22F * k, eye);
        pool(q, floor.add(0, 0.03, 0), 1.7, SPOTLIGHT, 0.34F * k);
        g.add(glow(from, 0.8F, SPOTLIGHT, 0.8F * k));
    }

    /** A soft disc of light on the floor. */
    private static void pool(List<float[]> q, Vec3 c, double r, float[] rgb, float a) {
        for (int i = 0; i < 12; i++) {
            Vec3 p = on(c, i * Math.PI / 6, r, true), n = on(c, (i + 1) * Math.PI / 6, r, true), pi = on(c, i * Math.PI / 6, r * 0.7, true), ni = on(c, (i + 1) * Math.PI / 6, r * 0.7, true);
            q.add(quad(c, c, ni, pi, rgb, a, a, true));
            q.add(quad(pi, ni, n, p, rgb, a, 0, true));
        }
    }

    private static void puffs(List<float[]> g, float d, Vec3 at, double r, int seed) {
        if (d < 0 || d > 26) return;
        float a = 0.09F * (1 - d / 26);
        for (int i = 0; i < 22; i++) {
            double w = i * 2 * Math.PI / 22 + rnd(i, seed), out = r * (0.4 + (1 - Math.pow(1 - d / 26, 3)) * (0.7 + 0.5 * rnd(i, seed + 7)));
            g.add(glow(at.add(Math.cos(w) * out, 0.15 + 0.03 * d * rnd(i, seed + 9), Math.sin(w) * out), 0.5F + 0.03F * d, PUFF, a));
        }
    }

    private static void flame(List<float[]> q, List<float[]> g, Vec3 at, float d, int i, Vec3 eye) {
        if (d < 0 || d > 24) return;
        double h = 4.6 * Math.min(1, d / 4) * (d < 14 ? 1 : 1 - (d - 14) / 10) * (0.9 + 0.1 * Math.sin(d * 2.3 + i));
        if (h < 0.05) return;
        beam(q, at, new Vec3(0, 1, 0), h, 0.34, 0.08, FIRE, 0.75F, eye);
        beam(q, at, new Vec3(0, 1, 0), h * 0.7, 0.16, 0.04, FIRE_CORE, 0.9F, eye);
        for (int k = 0; k < 7; k++) g.add(glow(at.add(0.16 * Math.sin(d * 1.3 + k * 2), h * (k + 0.5) / 7, 0.1 * Math.cos(d + k)), (float) (0.62 - 0.05 * k), k < 3 ? FIRE_CORE : FIRE, 0.45F));
    }

    private static void confetti(List<float[]> q, float d, float amount) {
        if (d < 0 || d > 150) return;
        int n = (int) (150 * amount);
        for (int i = 0; i < n; i++) {
            float late = 10 * rnd(i, 61), s = d - late;
            if (s < 0) continue;
            double up = Math.min(1, s / 14), y = FLOOR + 3 + 6.5 * rnd(i, 62) * (1 - (1 - up) * (1 - up)) - Math.max(0, s - 14) * (0.035 + 0.02 * rnd(i, 63));
            if (y < FLOOR + 0.1) continue;
            Vec3 at = new Vec3(-1 + 30 * rnd(i, 64) + 0.5 * Math.sin(s * 0.09 + i), y, 588 + 19 * rnd(i, 65) + 0.4 * Math.cos(s * 0.08 + i));
            double a = s * (0.15 + 0.2 * rnd(i, 66)) + i, b = i * 1.7;
            Vec3 u = new Vec3(Math.cos(b), 0, Math.sin(b)).scale(0.07), w = new Vec3(-Math.sin(b) * Math.cos(a), Math.sin(a), Math.cos(b) * Math.cos(a)).scale(0.045);
            float[] c = CONFETTI[i % CONFETTI.length];
            float fade = 1 - ramp(d, 120, 150);
            q.add(quad(at.subtract(u).subtract(w), at.add(u).subtract(w), at.add(u).add(w), at.subtract(u).add(w), c, 0.95F * fade, 0.95F * fade, false));
        }
    }

    // ------------------------------------------------------------------ Act II, the road

    private static final float[] WARM = {1.0F, 0.86F, 0.55F}, EARTH = {0.36F, 0.25F, 0.15F}, GRASS = {0.3F, 0.45F, 0.2F},
            SLIME = {0.45F, 1.0F, 0.7F}, PUFF = {0.92F, 0.92F, 0.95F}, STINK = {0.42F, 0.72F, 0.2F}, RED = {1.0F, 0.12F, 0.08F};

    /**
     * (2026-12-18, the user: Act II "doesnt even fit together coherently") What ties the road together: the venue's two searchlights
     * sweeping the sky over the hill from the first shot (where he is going), the pig's puff, the ectoplasm the van coughs as it
     * dies, the earth La Mano bursts out of, the dust where it sets the van down, and the venue's glow on the crest.
     */
    private static void road(List<float[]> q, List<float[]> g, float t, Vec3 eye) {
        // the searchlights: from the venue's front corners, crossing and parting
        for (int i = 0; i < 2; i++) {
            Vec3 base = new Vec3(i == 0 ? FinaleSet.VENUE_X0 + 1 : FinaleSet.VENUE_X1 - 1, FinaleSet.TOP + FinaleSet.VENUE_H + 7, FinaleSet.VENUE_Z0 + 1);
            double sweep = Math.sin(t * 0.011 + i * 2.1) * 0.55 + (i == 0 ? 0.25 : -0.25), lean = 0.32 + 0.1 * Math.sin(t * 0.017 + i);
            Vec3 dir = new Vec3(Math.sin(sweep) * Math.cos(lean + 0.9), Math.sin(lean + 0.9), -Math.cos(sweep) * Math.cos(lean + 0.9) * 0.6).normalize();
            beam(q, base, dir, 170, 1.2, 9.0, WARM, 0.22F, eye);
            g.add(glow(base, 2.2F, WARM, 0.8F));
        }
        // the venue's glow over the crest and its doors
        g.add(glow(FinaleSet.VENUE_DOORS.add(0, 9, -2), 26F, WARM, 0.16F));
        // the pig's puff (it keels over of fright) and the porkchop's little shine
        float p = hit(t, POOF, 22);
        if (p > 0) {
            for (int i = 0; i < 9; i++) {
                double a = i * 0.7, r = 0.25 + (1 - p) * 0.9 * rnd(i, 3);
                g.add(glow(Road.PIG_LAND.add(Math.cos(a) * r, 0.35 + (1 - p) * 0.6 * rnd(i, 5), Math.sin(a) * r), 0.35F + 0.25F * rnd(i, 7), PUFF, 0.7F * p));
            }
        }
        // the ectoplasm it coughs out of its exhaust as it dies, green, in puffs
        if (t >= ECTO && t < STALL + 30) {
            OfrendaBlocking.Van v = OfrendaBlocking.van(t);
            for (int i = 0; i < 6; i++) {
                float s = (t - ECTO + i * 7) % 42, a = 1 - s / 42;
                if (t - s < ECTO) continue;
                Vec3 pipe = v.local(-0.7, 0.35, -2.75 - s * 0.04);
                g.add(glow(pipe.add(0, s * 0.03, 0), 0.18F + s * 0.012F, SLIME, 0.55F * a * (t < STALL ? 1 : 1 - ramp(t, STALL, STALL + 30))));
            }
        }
        // the earth La Mano bursts out of: clods thrown up and falling back, dust
        float e = t - HAND;
        if (e >= 0 && e < 60) {
            Road.Hand h = Road.hand(HAND + HAND_T * 0.5F);
            Vec3 at = new Vec3(Road.OUT_X, FinaleSet.ground(h.wrist().z), h.wrist().z);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.4, sp = 0.18 + 0.22 * rnd(i, 11), up = 0.3 + 0.5 * rnd(i, 13);
                double x = Math.cos(a) * sp * e, z = Math.sin(a) * sp * e, y = up * e - 0.025 * e * e;
                if (y < -0.5) continue;
                float sz = 0.22F + 0.35F * rnd(i, 17);
                Vec3 c = at.add(x, Math.max(0, y), z);
                q.add(quad(c.add(-sz, -sz, 0), c.add(sz, -sz, 0), c.add(sz, sz, 0), c.add(-sz, sz, 0), i % 4 == 0 ? GRASS : EARTH, 1, 1, false));
            }
            float d = 1 - e / 60F;
            g.add(glow(at.add(0, 1.5 + e * 0.05, 0), 3.5F + e * 0.12F, EARTH, 0.5F * d));
        }
        // the dust where it sets the van down, and where the flick stops it
        for (float at : new float[]{SET, STOP2}) {
            float d = hit(t, at, 30);
            if (d <= 0) continue;
            OfrendaBlocking.Van v = OfrendaBlocking.van(at);
            for (int i = 0; i < 10; i++) {
                double a = i * 0.63;
                g.add(glow(v.local(Math.cos(a) * (1.6 + (1 - d) * 1.4), 0.2, Math.sin(a) * (3.2 + (1 - d) * 1.6)), 0.6F + (1 - d) * 0.9F, PUFF, 0.35F * d));
            }
        }
    }

    /** A beam of light from {@code from} along {@code dir}, turned to face the eye, widening and fading to its end. */
    private static void beam(List<float[]> q, Vec3 from, Vec3 dir, double len, double w0, double w1, float[] c, float a, Vec3 eye) {
        Vec3 to = from.add(dir.scale(len));
        Vec3 side = dir.cross(from.subtract(eye)).normalize();
        if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
        q.add(quad(from.add(side.scale(w0)), from.subtract(side.scale(w0)), to.subtract(side.scale(w1)), to.add(side.scale(w1)), c, a, 0, true));
    }

    // ------------------------------------------------------------------ the pieces

    /** A four-pointed star that swells, turns and is gone in 14 ticks. */
    private static void glint(List<float[]> q, List<float[]> g, float d, Vec3 at, float size, float[] c, Vec3 eye) {
        if (d < 0 || d > 14) return;
        float a = Math.min(1, d / 3F) * (1 - ramp(d, 6, 14)), s = size * (0.5F + 0.5F * a);
        Vec3 f = eye.subtract(at).normalize(), r = f.cross(new Vec3(0, 1, 0)).normalize(), u = r.cross(f);
        Vec3 p = at.add(f.scale(0.06));
        double turn = d * 0.05;
        for (int i = 0; i < 4; i++) {
            double w = turn + i * Math.PI / 2;
            Vec3 out = r.scale(Math.cos(w)).add(u.scale(Math.sin(w))), side = r.scale(-Math.sin(w)).add(u.scale(Math.cos(w))).scale(s * 0.1);
            q.add(quad(p.add(side), p.subtract(side), p.add(out.scale(s)), p.add(out.scale(s)), c, a, 0, true));
        }
        g.add(glow(p, s * 0.75F, c, 0.55F * a));
    }

    /** Light out of the photo: from the moment the candles flare until he is out of it. */
    private static void rays(List<float[]> q, List<float[]> g, float t) {
        float a = Math.min(ramp(t, GLOW + 4, RISE), 1 - ramp(t, POP, POP + 12));
        if (a <= 0) return;
        a *= 0.85F + 0.15F * Mth.sin(t * 0.9F);
        g.add(glow(PHOTO, 0.9F + 0.5F * a, BLUE, 0.35F * a));
        for (int i = 0; i < 9; i++) {
            double w = i * Math.PI * 2 / 9 + t * 0.012 + Math.sin(t * 0.03 + i) * 0.12;
            float len = (1.1F + 0.5F * rnd(i, 1) + 0.15F * Mth.sin(t * 0.13F + i * 2)) * (0.5F + 0.5F * a), half = 0.1F + 0.06F * rnd(i, 2);
            q.add(ray(PHOTO, w, 0.28, len, half, 0.5F, BLUE, 0.2F * a));
        }
    }

    /** POP: rays thrown wide, a ring of light out of the frame, another across the grass, a great glow. */
    private static void blast(List<float[]> q, List<float[]> g, float t, Vec3 eye) {
        float d = t - POP;
        if (d < 0 || d > 26) return;
        float a = 1 - ramp(d, 2, 26);
        g.add(glow(PHOTO.add(0, 0, 0.5), 1.5F + d * 0.14F, PALE, 0.8F * a * a));
        for (int i = 0; i < 14; i++) {
            double w = i * Math.PI * 2 / 14 + rnd(i, 3) * 0.3;
            q.add(ray(PHOTO, w, 0.2, 2.2F + 2.6F * rnd(i, 4) + d * 0.12F, 0.2F + 0.14F * rnd(i, 5), 1.6F, i % 2 == 0 ? BLUE : PALE, 0.5F * a * a));
        }
        ring(q, PHOTO.add(0, 0, 0.25 + d * 0.09), 0.4 + d * 0.26, 0.5, false, BLUE, 0.75F * a);
        ring(q, new Vec3(PHOTO.x, 64.06, 8.6), 0.6 + d * 0.34, 0.8, true, BLUE, 0.6F * a);
    }

    /** Marigold petals and paper: thrown out of the photo, up and over the mourners, fluttering down, lying in the grass until he
     *  has gone from the altar. */
    private static void petals(List<float[]> q, float t) {
        float d = t - POP;
        if (d < 0 || t > SPOT + 40) return;
        float alpha = 1 - ramp(t, SPOT, SPOT + 40);
        for (int i = 0; i < PETALS; i++) {
            double w = (rnd(i, 6) - 0.5) * 2.5, up = 0.12 + 0.3 * rnd(i, 7), out = 0.14 + 0.34 * rnd(i, 8);
            double drag = 0.06 + 0.04 * rnd(i, 9), gravity = 0.0035 + 0.002 * rnd(i, 10), e = 1 - Math.exp(-drag * d);
            double x = PHOTO.x + Math.sin(w) * out / drag * e, z = PHOTO.z + 0.2 + Math.cos(w) * out / drag * e;
            double y = PHOTO.y + (up + gravity / drag) / drag * e - gravity / drag * d;
            double flutter = Math.min(1, d / 20) * 0.12;
            boolean down = y <= 64.04 + 0.0004 * i;
            float land = down ? landed(up, drag, gravity, 64.04 + 0.0004 * i) : d;
            x += Math.sin(land * 0.16 + i) * flutter;
            z += Math.cos(land * 0.13 + i * 2) * flutter;
            y = Math.max(y, 64.04 + 0.0004 * i);
            float s = i % 3 == 2 ? 0.085F : 0.055F + 0.03F * rnd(i, 11);
            double ax = down ? Math.PI / 2 : d * (0.13 + 0.12 * rnd(i, 12)) + i, ay = land * 0.09 * (rnd(i, 13) - 0.5) + i * 1.7;
            Vec3 r = new Vec3(Math.cos(ay), 0, Math.sin(ay)).scale(s);
            Vec3 u = new Vec3(-Math.sin(ay) * Math.sin(ax), Math.cos(ax), Math.cos(ay) * Math.sin(ax)).scale(s * 0.8);
            Vec3 c = new Vec3(x, y, z);
            float[] col = i % 3 == 2 ? PAPER[3 + i / 3 % 3] : PAPER[i % 3];
            // the night on them, the blast's light for a moment
            float lit = Math.min(1, 0.55F + 0.45F * (1 - Math.min(1, d / 40F)) + (float) Math.max(0, 0.2 - 0.05 * (z - 8)));
            q.add(quad(c.add(r).add(u), c.add(r).subtract(u), c.subtract(r).subtract(u), c.subtract(r).add(u),
                    new float[]{col[0] * lit, col[1] * lit, col[2] * lit}, alpha, alpha, false));
        }
    }

    /** When a petal reaches {@code floor} (ticks after POP), by halving. */
    private static float landed(double up, double drag, double gravity, double floor) {
        float lo = 0, hi = 600;
        for (int i = 0; i < 16; i++) {
            float m = (lo + hi) / 2;
            double y = PHOTO.y + (up + gravity / drag) / drag * (1 - Math.exp(-drag * m)) - gravity / drag * m;
            if (y > floor || m < 4) lo = m;
            else hi = m;
        }
        return hi;
    }

    /** The light he leaves in the air behind him, fading. */
    private static void trail(List<float[]> g, float t) {
        if (t < POP + 2 || t > LAND + 22) return;
        for (int i = 1; i <= 44; i++) {
            float s = t - i * 0.5F;
            if (s < POP + 1 || s >= LAND) continue;
            float a = 1 - i / 45F;
            if (OfrendaBlocking.middle(s).distanceTo(OfrendaBlocking.middle(t)) < 1.5) continue;      // behind him, never over his face
            Vec3 p = OfrendaBlocking.middle(s).add(Math.sin(s * 1.9) * 0.12, Math.cos(s * 1.4) * 0.12, 0);
            g.add(glow(p, 0.22F + 0.5F * a, i % 5 == 0 ? PALE : BLUE, 0.3F * a * a));
        }
    }

    /** He lands: a ring over the grass, and two fountains of light either side of him, like a stage's. */
    private static void landing(List<float[]> q, List<float[]> g, float t) {
        float d = t - LAND;
        if (d < 0 || d > 30) return;
        Vec3 at = OfrendaBlocking.LAND_MARK;
        float a = 1 - ramp(d, 4, 22);
        if (d <= 22) ring(q, at.add(0, 0.07, 0), 0.5 + d * 0.16, 0.5, true, BLUE, 0.7F * a);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 16; i++) {
            float s = d - rnd(i, 20) * 8;
            if (s < 0 || s > 22) continue;
            double vx = side * (0.02 + 0.05 * rnd(i, 21)), vy = 0.15 + 0.11 * rnd(i, 22);
            Vec3 p = at.add(side * 1.25 + vx * s, 0.1 + vy * s - 0.006 * s * s, -0.2 + 0.4 * rnd(i, 23));
            g.add(glow(p, 0.09F + 0.08F * rnd(i, 24), i % 3 == 0 ? GOLD : PALE, 0.8F * (1 - s / 22F)));
        }
    }

    /** The candle blown out: its smoke, a thread going up. */
    private static void smoke(List<float[]> g, float t) {
        float d = t - BLOWN;
        if (d < 0 || d > 70) return;
        Vec3 wick = OfrendaBlocking.mourner(OfrendaBlocking.CANDLE_FAN, Math.min(t, CFAINT)).local(0.42, 0, 0.5);
        for (int i = 0; i < 14; i++) {
            float s = d - i * 3F;
            if (s < 0 || s > 32 || BLOWN + i * 3 > CFAINT) continue;
            g.add(glow(wick.add(Math.sin(s * 0.2 + i) * 0.004 * s, s * 0.03, Math.cos(s * 0.17 + i) * 0.003 * s), 0.05F + s * 0.005F, PALE, 0.22F * (1 - s / 32F)));
        }
    }

    // ------------------------------------------------------------------ shapes

    private static float[] quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] rgb, float near, float far, boolean add) {
        return new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z,
                (float) d.x, (float) d.y, (float) d.z, rgb[0], rgb[1], rgb[2], near, far, add ? 1 : 0};
    }

    private static float[] glow(Vec3 p, float r, float[] rgb, float a) {
        return new float[]{(float) p.x, (float) p.y, (float) p.z, r, rgb[0], rgb[1], rgb[2], a};
    }

    /** A ray from {@code from} at angle {@code w} in the photo's plane, leaning {@code out} a block toward us, fading to its end. */
    private static float[] ray(Vec3 from, double w, double start, double len, double half, double out, float[] c, float a) {
        Vec3 dir = new Vec3(Math.cos(w), Math.sin(w), 0), side = new Vec3(-Math.sin(w), Math.cos(w), 0);
        Vec3 s = from.add(dir.scale(start)), e = from.add(dir.scale(len)).add(0, 0, out);
        return quad(s.add(side.scale(half * 0.3)), s.subtract(side.scale(half * 0.3)), e.subtract(side.scale(half)), e.add(side.scale(half)), c, a, 0, true);
    }

    /** A ring of light (flat on the ground, or facing us), brightest at its outer edge. */
    private static void ring(List<float[]> q, Vec3 c, double r, double wide, boolean flat, float[] rgb, float a) {
        int n = 28;
        double in = Math.max(0, r - wide);
        for (int i = 0; i < n; i++) {
            double w0 = i * Math.PI * 2 / n, w1 = (i + 1) * Math.PI * 2 / n;
            q.add(quad(on(c, w0, r, flat), on(c, w1, r, flat), on(c, w1, in, flat), on(c, w0, in, flat), rgb, a, 0, true));
        }
    }

    private static Vec3 on(Vec3 c, double w, double r, boolean flat) {
        return flat ? c.add(Math.cos(w) * r, 0, Math.sin(w) * r) : c.add(Math.cos(w) * r, Math.sin(w) * r, 0);
    }

    /** 0..1, the same every time for the same two numbers. */
    private static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float hit(float t, float at, float len) { return t < at || t > at + len ? 0 : (float) Math.pow(1 - (t - at) / len, 1.7); }

    private static float ramp(float t, float a, float b) { return (float) OfrendaBlocking.Cam01.ramp(t, a, b); }
}
