package com.groid.papon.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/**
 * El Gigante's bones (2026-12-27, the user: the "same look, more detail"; before, only the skull was a mesh and all the rest of it tubes and balls of one flat colour).
 * Every bone of it is a signed distance field, turned into quads once by surface nets, with the shapes real ones have: vertebrae with their arches and spines, flat ribs and their
 * cartilage, shoulder blades, long bones that swell at the ends, a hand of nineteen.
 * <p>
 * The colour is a picture, not the corners': each quad has a tile of {@link #TILE} by {@link #TILE} texels of its own in one atlas, about the size of the game's own, and every texel is
 * painted from where it is on the bone (old ivory, its grain and cracks, the dark where it folds in, and the sugar skull's paint).
 * Nothing of the game's in here: tools/giant_view.sh draws it without it.
 */
public final class GiantMesh {
    /** A mesh: per vertex x, y, z and the normal; quads as 4 vertex indices each, wound to face out, and where each one's tile is (texels). */
    public static final class Mesh {
        final float[] pos, nrm;
        final int[] quads, tile;
        /** Where its corners are while it is drawn (GiantBody's own). */
        final float[] at, an;
        /** Its middle and how far it reaches from there. */
        final float mx, my, mz, reach;

        Mesh(float[] pos, float[] nrm, int[] quads) {
            this.pos = pos;
            this.nrm = nrm;
            this.quads = quads;
            tile = new int[quads.length / 4 * 2];
            at = new float[pos.length];
            an = new float[pos.length];
            float[] lo = {1e9F, 1e9F, 1e9F}, hi = {-1e9F, -1e9F, -1e9F};
            for (int i = 0; i < pos.length; i++) {
                lo[i % 3] = Math.min(lo[i % 3], pos[i]);
                hi[i % 3] = Math.max(hi[i % 3], pos[i]);
            }
            mx = (lo[0] + hi[0]) / 2;
            my = (lo[1] + hi[1]) / 2;
            mz = (lo[2] + hi[2]) / 2;
            reach = (float) Math.sqrt((hi[0] - lo[0]) * (hi[0] - lo[0]) + (hi[1] - lo[1]) * (hi[1] - lo[1]) + (hi[2] - lo[2]) * (hi[2] - lo[2])) / 2;
        }

        public int size() { return quads.length / 4; }
    }

    private interface Field { float at(float x, float y, float z); }

    private interface Paint { int at(float x, float y, float z, float ao); }

    private record Made(Mesh mesh, Paint paint, float[] ao) {}

    /** Texels along a quad's side; the atlas's side. */
    public static final int TILE = 4, ATLAS = 1024;
    /** The jaw's hinge (skull units): it opens about the x axis through here. */
    static final float HINGE_Y = -3.9F, HINGE_Z = -0.6F;
    /** The long bones as they are built (blocks), along y from 0. */
    static final float HUMERUS_L = 13.5F, FOREARM_L = 13.5F, FEMUR_L = 12.6F, SHIN_L = 12.4F, CLAVICLE_L = 10F, META_L = 3.75F, PHALANX_L = 2.5F, CLAW_L = 1.8F;
    /** One vertebra to the next in the ribcage (blocks); the ribcage's middle is the eighth from the bottom. */
    static final float STEP = 1.85F;

    public final Mesh skull, jaw, hat, flower, rose, plume, heart, vertebra, cage, scapula, clavicle, humerus, forearm, carpus, meta, phalanx, claw, pelvis, femur, shin, patella, tarsus;
    /** The atlas, ARGB, {@link #ATLAS} square. */
    public final int[] atlas = new int[ATLAS * ATLAS];
    public final int used;

    private static CompletableFuture<GiantMesh> making;

    /** Begun when the game loads its models, on another thread; waited for only if it is wanted before it is done. */
    public static synchronized CompletableFuture<GiantMesh> begin() { return making == null ? making = CompletableFuture.supplyAsync(GiantMesh::new) : making; }

    public static GiantMesh get() { return begin().join(); }

    private final List<Made> all = new ArrayList<>();

    private GiantMesh() {
        List<java.util.function.Supplier<Made>> jobs = List.of(
                () -> build(GiantMesh::skull, -10, 10, -10.5F, 10.5F, -10, 10.5F, 0.48F, GiantMesh::paintSkull),
                () -> build(GiantMesh::jaw, -7.5F, 7.5F, -11.5F, -2.4F, -3, 9, 0.4F, GiantMesh::paintJaw),
                () -> build(GiantMesh::hat, -12, 12, -2.5F, 14, -13, 13, 0.62F, GiantMesh::paintHat),
                () -> build(GiantMesh::flower, -1.5F, 1.5F, -0.9F, 1.2F, -1.5F, 1.5F, 0.17F, GiantMesh::paintFlower),
                () -> build(GiantMesh::rose, -1.5F, 1.5F, -0.9F, 1.3F, -1.5F, 1.5F, 0.17F, GiantMesh::paintRose),
                () -> build(GiantMesh::plume, -1.8F, 1.8F, -0.6F, 15.5F, -5.5F, 0.9F, 0.27F, GiantMesh::paintPlume),
                () -> build(GiantMesh::heart, -1.3F, 1.3F, -1.4F, 1.6F, -0.8F, 0.8F, 0.15F, GiantMesh::paintHeart),
                () -> build(GiantMesh::vertebra, -2.4F, 2.4F, -1.9F, 1.3F, -3.2F, 1.4F, 0.23F, GiantMesh::paintVertebra),
                () -> build(GiantMesh::cage, -9.5F, 9.5F, -16, 11, -3, 8.5F, 0.4F, GiantMesh::paintCage),
                () -> build(GiantMesh::scapula, -9.5F, 2.4F, -9.5F, 3, -4.2F, 1.8F, 0.32F, GiantMesh::paintPlain),
                () -> build(GiantMesh::clavicle, -1.6F, 1.6F, -1.2F, CLAVICLE_L + 1.2F, -1.8F, 1.8F, 0.27F, GiantMesh::paintPlain),
                () -> build(GiantMesh::humerus, -2.4F, 2.6F, -2, HUMERUS_L + 1.4F, -2.2F, 2.2F, 0.28F, GiantMesh::paintHumerus),
                () -> build(GiantMesh::forearm, -2.2F, 2.2F, -2.2F, FOREARM_L + 1.2F, -2.2F, 1.8F, 0.26F, GiantMesh::paintForearm),
                () -> build(GiantMesh::carpus, -2.2F, 2.2F, -0.9F, 2.2F, -1.2F, 1.2F, 0.24F, GiantMesh::paintPlain),
                () -> build(GiantMesh::meta, -0.8F, 0.8F, -0.8F, META_L + 0.8F, -0.8F, 0.8F, 0.19F, GiantMesh::paintFinger),
                () -> build(GiantMesh::phalanx, -0.7F, 0.7F, -0.7F, PHALANX_L + 0.7F, -0.7F, 0.7F, 0.18F, GiantMesh::paintFinger),
                () -> build(GiantMesh::claw, -0.6F, 0.6F, -0.6F, CLAW_L + 0.3F, -0.9F, 0.6F, 0.15F, GiantMesh::paintClaw),
                () -> build(GiantMesh::pelvis, -7.4F, 7.4F, -7, 3, -4.6F, 4.6F, 0.36F, GiantMesh::paintPlain),
                () -> build(GiantMesh::femur, -2.6F, 3.0F, -2, FEMUR_L + 1.4F, -2, 2.2F, 0.3F, GiantMesh::paintFemur),
                () -> build(GiantMesh::shin, -1.8F, 2.4F, -1.4F, SHIN_L + 1.2F, -1.8F, 1.8F, 0.28F, GiantMesh::paintShin),
                () -> build(GiantMesh::patella, -1.1F, 1.1F, -1.2F, 1.2F, -0.8F, 0.8F, 0.22F, GiantMesh::paintPlain),
                () -> build(GiantMesh::tarsus, -1.9F, 1.9F, -1.6F, 1.4F, -3.6F, 2.2F, 0.28F, GiantMesh::paintPlain));
        Made[] made = new Made[jobs.size()];
        IntStream.range(0, made.length).parallel().forEach(i -> made[i] = jobs.get(i).get());
        // a tile a quad, in rows
        int n = 0, per = ATLAS / TILE;
        for (Made m : made) {
            for (int q = 0; q < m.mesh.size(); q++, n++) {
                m.mesh.tile[q * 2] = n % per * TILE;
                m.mesh.tile[q * 2 + 1] = n / per * TILE;
            }
        }
        used = n;
        if (n > per * per) throw new IllegalStateException("El Gigante's skin is too big for its atlas: " + n + " tiles of " + per * per);
        IntStream.range(0, made.length).parallel().forEach(i -> bake(made[i]));
        int i = 0;
        skull = made[i++].mesh;
        jaw = made[i++].mesh;
        hat = made[i++].mesh;
        flower = made[i++].mesh;
        rose = made[i++].mesh;
        plume = made[i++].mesh;
        heart = made[i++].mesh;
        vertebra = made[i++].mesh;
        cage = made[i++].mesh;
        scapula = made[i++].mesh;
        clavicle = made[i++].mesh;
        humerus = made[i++].mesh;
        forearm = made[i++].mesh;
        carpus = made[i++].mesh;
        meta = made[i++].mesh;
        phalanx = made[i++].mesh;
        claw = made[i++].mesh;
        pelvis = made[i++].mesh;
        femur = made[i++].mesh;
        shin = made[i++].mesh;
        patella = made[i++].mesh;
        tarsus = made[i].mesh;
    }

    // ------------------------------------------------------------------ distance functions

    private static float len(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    private static float len(float x, float y) { return (float) Math.sqrt(x * x + y * y); }

    private static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); }

    private static float ellipsoid(float x, float y, float z, float rx, float ry, float rz) {
        float k0 = len(x / rx, y / ry, z / rz);
        float k1 = len(x / (rx * rx), y / (ry * ry), z / (rz * rz));
        return k1 < 1e-6F ? -Math.min(rx, Math.min(ry, rz)) : k0 * (k0 - 1) / k1;
    }

    private static float capsule(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float r) { return taper(x, y, z, ax, ay, az, bx, by, bz, r, r); }

    /** A bone's shaft: {@code ra} thick at a, {@code rb} at b. */
    private static float taper(float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float ra, float rb) {
        float px = x - ax, py = y - ay, pz = z - az, dx = bx - ax, dy = by - ay, dz = bz - az;
        float h = clamp((px * dx + py * dy + pz * dz) / (dx * dx + dy * dy + dz * dz), 0, 1);
        return len(px - dx * h, py - dy * h, pz - dz * h) - (ra + (rb - ra) * h);
    }

    private static float roundBox(float x, float y, float z, float bx, float by, float bz, float r) {
        float qx = Math.abs(x) - bx + r, qy = Math.abs(y) - by + r, qz = Math.abs(z) - bz + r;
        return len(Math.max(qx, 0), Math.max(qy, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, Math.max(qy, qz)), 0) - r;
    }

    /** Smooth union. */
    private static float smin(float a, float b, float k) {
        float h = Math.max(k - Math.abs(a - b), 0) / k;
        return Math.min(a, b) - h * h * k * 0.25F;
    }

    /** Smooth subtraction of b from a. */
    private static float cut(float a, float b, float k) { return -smin(-a, b, k); }

    // ---- the skull

    private static float socket(float x, float y, float z, int s) {
        // a little square and drooping at the outside, as a real one is
        float dx = x - s * 3.3F, dy = y + 0.5F + 0.12F * s * dx;
        return ellipsoid(dx, dy, z - 7.6F, 2.5F, 2.4F, 4.3F);
    }

    private static float nose(float x, float y, float z) {
        // an upside-down heart: two lobes side by side, meeting in a point at the top
        float ax = Math.abs(x);
        float lobe = ellipsoid(ax - 0.62F, y + 3.35F, z - 7.6F, 0.8F, 1.0F, 2.8F);
        return smin(lobe, taper(x, y, 0, 0, -1.6F, 0, 0, -3.2F, 0, 0.12F, 0.75F) + Math.max(0, Math.abs(z - 7.6F) - 2.6F), 0.25F);
    }

    private static float upperTeeth(float x, float y, float z) {
        float d = 1e9F;
        for (int i = -6; i <= 5; i++) {
            float tx = (i + 0.5F) * 0.86F, tz = 6.55F - 0.085F * tx * tx, ax = Math.abs(i + 0.5F);
            float w = ax < 1 ? 0.41F : ax < 3 ? 0.36F : 0.4F, h = ax < 1 ? 0.95F : ax > 2 && ax < 3 ? 1.02F : 0.82F;
            if (Math.abs(x - tx) > 1.2F && d < 1) continue;
            float t = roundBox(x - tx, y + 6.55F, z - tz, w, h, 0.42F, 0.24F);
            // its root, a ridge up into the jaw
            t = smin(t, capsule(x, y, z, tx, -5.6F, tz - 0.12F, tx * 0.96F, -4.3F, tz - 0.42F, 0.24F), 0.25F);
            d = Math.min(d, t);
        }
        return d;
    }

    /** The lines the skull's plates meet along: across over the brow, back down the middle, and round behind. */
    private static float suture(float x, float y, float z) {
        if (y < 2.4F) return 9;
        float wob = 0.22F * (float) Math.sin(x * 4.1F) + 0.16F * (float) Math.sin(x * 9.7F + 1), wz = 0.22F * (float) Math.sin(z * 4.3F) + 0.16F * (float) Math.sin(z * 8.9F);
        float coronal = Math.abs(z - 2.2F + 0.02F * x * x + wob), sagittal = z < 2.4F && z > -6.8F ? Math.abs(x + wz) : 9;
        float lambda = z < -4.5F ? Math.abs(z + 6.8F - 0.35F * Math.abs(x) + wob) : 9;
        return Math.min(coronal, Math.min(sagittal, lambda));
    }

    /** Cracks somebody left in it: from its left temple up over the crown, and a chip out of the brow. */
    private static float crack(float x, float y, float z) {
        float[][] p = {{6.6F, 2.2F, 4.4F}, {5.4F, 4.2F, 4.9F}, {5.7F, 5.6F, 3.4F}, {4.3F, 7.2F, 2.6F}, {4.6F, 8.3F, 0.4F}, {3.2F, 8.7F, -1.6F}};
        float d = 9;
        for (int i = 0; i + 1 < p.length; i++) d = Math.min(d, capsule(x, y, z, p[i][0], p[i][1], p[i][2], p[i + 1][0], p[i + 1][1], p[i + 1][2], 0));
        d = Math.min(d, capsule(x, y, z, 5.4F, 4.2F, 4.9F, 3.9F, 5.2F, 5.9F, 0));
        return Math.min(d, capsule(x, y, z, 4.3F, 7.2F, 2.6F, 2.6F, 7.5F, 3.4F, 0));
    }

    static float skull(float x, float y, float z) {
        float ax = Math.abs(x);
        float d = ellipsoid(x, y - 1.7F, z + 0.7F, 7.8F, 7.3F, 8.5F);
        d = smin(d, ellipsoid(ax - 3.4F, y - 2.9F, z + 3.6F, 4.4F, 4.6F, 4.8F), 2.0F);                // the bosses of the crown
        d = smin(d, ellipsoid(x, y + 1.6F, z + 6.6F, 4.2F, 3.0F, 2.6F), 1.8F);                        // the back of it
        d = smin(d, roundBox(x, y + 3.5F, z - 2.7F, 4.7F, 2.5F, 4.4F, 1.6F), 2.4F);                  // the face
        // cheekbones: out from under the socket, and the arch back to the ear with a hole behind it
        d = cut(d, ellipsoid(ax - 8.0F, y + 1.2F, z - 1.9F, 2.0F, 3.4F, 3.6F), 1.3F);                 // temples
        d = smin(d, capsule(ax, y, z, 4.0F, -2.9F, 6.2F, 6.5F, -2.5F, 4.2F, 1.0F), 1.0F);
        d = smin(d, capsule(ax, y, z, 6.5F, -2.5F, 4.2F, 7.6F, -2.3F, 0.4F, 0.62F), 0.6F);
        d = smin(d, capsule(ax, y, z, 7.6F, -2.3F, 0.4F, 7.0F, -2.2F, -2.2F, 0.66F), 0.7F);
        d = smin(d, capsule(ax, y, z, 6.4F, -2.3F, 4.3F, 6.2F, 1.4F, 5.0F, 0.72F), 0.8F);             // up the socket's outside
        d = smin(d, ellipsoid(ax - 6.3F, y + 4.3F, z + 2.2F, 1.0F, 1.7F, 1.2F), 0.8F);                // behind the ear
        d = smin(d, capsule(ax, y, z, 1.0F, 1.7F, 7.5F, 5.7F, 2.0F, 5.7F, 0.95F), 1.5F);              // the brow, scowling
        d = smin(d, capsule(x, y, z, 0, 0.9F, 7.4F, 0, -1.3F, 7.7F, 0.62F), 0.7F);                    // the bridge of its nose
        for (int s = -1; s <= 1; s += 2) d = cut(d, socket(x, y, z, s), 0.55F);
        d = cut(d, nose(x, y, z), 0.3F);
        d = cut(d, roundBox(x, y + 7.2F, z - 4.6F, 4.4F, 1.4F, 2.4F, 0.5F), 0.5F);                    // under the mouth's roof
        d = cut(d, ellipsoid(ax - 4.4F, y + 4.0F, z - 6.6F, 0.75F, 1.0F, 1.0F), 0.8F);                // hollows over the back teeth
        float c = crack(x, y, z);
        if (c < 0.5F) d = cut(d, c - 0.15F, 0.16F);
        d = cut(d, len(x - 5.2F, y - 2.6F, z - 7.2F) - 0.8F, 0.3F);                                   // the chip
        return smin(d, upperTeeth(x, y, z), 0.12F);
    }

    private static float lowerTeeth(float x, float y, float z) {
        float d = 1e9F;
        for (int i = -5; i <= 4; i++) {
            float tx = (i + 0.5F) * 0.84F, tz = 6.1F - 0.09F * tx * tx;
            d = Math.min(d, roundBox(x - tx, y + 7.65F, z - tz, 0.37F, 0.75F, 0.38F, 0.2F));
        }
        return d;
    }

    static float jaw(float x, float y, float z) {
        // the horseshoe of it, tall and thin, the chin, and up at the back to the hinge
        float ax = Math.abs(x), d = 1e9F;
        float[][] arc = {{0, -9.3F, 6.5F}, {2.2F, -9.2F, 6.0F}, {4.2F, -8.9F, 3.9F}, {5.3F, -8.4F, 0.6F}};
        for (int i = 0; i + 1 < arc.length; i++) {
            float[] a = arc[i], b = arc[i + 1];
            d = smin(d, taper(ax, y * 0.78F, z, a[0], a[1] * 0.78F, a[2], b[0], b[1] * 0.78F, b[2], 0.86F, 0.78F), 0.6F);
        }
        d = smin(d, ellipsoid(x, y + 9.9F, z - 6.8F, 1.7F, 0.95F, 0.85F), 0.8F);
        d = smin(d, ellipsoid(ax - 1.3F, y + 10.0F, z - 6.7F, 0.7F, 0.6F, 0.6F), 0.5F);
        d = smin(d, roundBox(ax - 5.4F, y + 6.6F, z + 0.2F, 0.5F, 2.5F, 1.35F, 0.4F), 0.7F);
        d = smin(d, ellipsoid(ax - 5.5F, y - HINGE_Y, z - HINGE_Z, 0.95F, 0.75F, 0.9F), 0.4F);
        d = smin(d, taper(ax, y, z, 5.4F, -4.6F, 1.0F, 5.2F, -3.3F, 1.7F, 0.5F, 0.3F), 0.4F);
        return smin(d, lowerTeeth(x, y, z), 0.12F);
    }

    // ---- the hat (its own axes: x right, y up the crown, z forward; skull units)

    static final float HAT_H = 11.5F, HAT_R = 6.3F, BRIM = 11.2F;

    private static float brimY(float x, float z) {
        float r = len(x, z / 1.08F), k = clamp((r - 5) / (BRIM - 5), 0, 1.1F), side = r < 1e-3F ? 0 : Math.abs(x) / r, front = r < 1e-3F ? 0 : z / 1.08F / r;
        return 0.1F + k * k * (2.3F * (float) Math.pow(side, 2.5) - 0.9F * Math.max(0, front) - 0.3F * Math.max(0, -front));
    }

    static float hat(float x, float y, float z) {
        float r = len(x, z);
        float wall = HAT_R * (1 + 0.1F * clamp(y / HAT_H, 0, 1)) - 0.22F * (float) Math.sin(Math.PI * clamp(y / HAT_H, 0, 1));
        // dents: it has been sat on
        wall -= 0.5F * (float) Math.exp(-(Math.pow(x - 5.2F, 2) + Math.pow(y - 8.2F, 2) * 0.5 + Math.pow(z - 4.2F, 2)) / 5);
        float top = HAT_H + 0.25F * x / HAT_R - 0.55F * Math.max(0, 1 - r * r / 26);
        float crown = Math.max(r - wall, y - top) * 0.92F;
        crown = Math.max(crown, -y - 0.6F);
        crown = smin(crown, Math.max(Math.abs(r - wall) - 0.24F, Math.abs(y - top + 0.1F) - 0.24F), 0.3F);     // its rolled rim
        if (y > -0.2F && y < 3.4F) crown = Math.min(crown, Math.max(r - wall - 0.3F, Math.abs(y - 1.65F) - 1.35F));      // the band
        float rb = len(x, z / 1.08F);
        float brim = Math.max(Math.abs(y - brimY(x, z)) * 0.88F - 0.3F, rb - BRIM);
        brim = smin(brim, len(rb - BRIM, y - brimY(x, z)) - 0.42F, 0.25F);
        return smin(crown, brim, 0.7F);
    }

    static float flower(float x, float y, float z) {
        // a marigold: three frilled rows of petals and a heart
        float r = len(x, z), a = (float) Math.atan2(z, x), d = ellipsoid(x, y - 0.35F, z, 0.42F, 0.42F, 0.42F);
        float[] rr = {1.25F, 0.98F, 0.68F}, yy = {0, 0.26F, 0.5F};
        for (int i = 0; i < 3; i++) {
            float n = 9 - i * 2, frill = 0.78F + 0.22F * (float) Math.abs(Math.cos(a * n / 2 + i * 0.9F));
            d = smin(d, ellipsoid(x / frill, y - yy[i] - 0.22F * r, z / frill, rr[i], 0.26F, rr[i]) * 0.7F, 0.08F);
        }
        return d;
    }

    static float rose(float x, float y, float z) {
        float r = len(x, z), a = (float) Math.atan2(z, x), d = ellipsoid(x, y - 0.4F, z, 0.8F, 0.75F, 0.8F);
        // its petals wound round it
        float wind = (float) Math.sin(a * 1.0F + r * 9);
        d -= 0.09F * wind * clamp(y + 0.3F, 0, 1);
        float n = 0.86F + 0.14F * (float) Math.abs(Math.cos(a * 2.5F));
        return smin(d, ellipsoid(x / n, y - 0.05F - 0.25F * r, z / n, 1.35F, 0.22F, 1.35F) * 0.7F, 0.1F);
    }

    /** Where a feather's shaft is at height y. */
    private static float quill(float y) { return -0.021F * y * y * (y > 0 ? 1 : 0); }

    private static float plumeWide(float y) {
        float u = clamp(y / 14.6F, 0, 1);
        return u < 0.08F ? 0.16F : 0.35F + 1.15F * (float) Math.pow(Math.sin(Math.PI * Math.pow((u - 0.08F) / 0.92F, 1.25)), 0.55);
    }

    static float plume(float x, float y, float z) {
        float yy = clamp(y, -0.4F, 14.6F), dz = z - quill(yy) - 0.1F * Math.abs(x), w = plumeWide(yy);
        // barbs parted here and there
        float part = 0.22F * Math.max(0, (float) Math.sin(yy * 2.7F + (x > 0 ? 1.4F : 0)) - 0.6F) * 2;
        float vane = Math.max(Math.abs(x) - w + part, Math.abs(dz) - 0.16F);
        vane = Math.max(vane, Math.abs(y - 7.1F) - 7.5F) * 0.8F;
        return Math.min(vane, Math.max(len(x, z - quill(yy)) - 0.24F + 0.009F * yy, Math.abs(y - 6.5F) - 6.9F));
    }

    static float heart(float x, float y, float z) {
        float ax = Math.abs(x);
        float d = smin(ellipsoid(ax - 0.42F, y - 0.3F, z, 0.56F, 0.56F, 0.42F), taper(ax, y, z, 0.3F, 0.1F, 0, 0, -0.95F, 0, 0.42F, 0.1F), 0.25F);
        // the flame over it
        return smin(d, taper(x, y, z, 0, 0.7F, 0, 0.12F, 1.35F, 0, 0.3F, 0.07F), 0.12F);
    }

    // ---- the trunk

    /** One of its spine: the body waisted, the arch behind it, a long spine down off that, a wing to each side, and the disc over it. */
    static float vertebra(float x, float y, float z) {
        float r = len(x, z * 1.12F), ax = Math.abs(x);
        float d = Math.max(r - 0.84F - 0.2F * (y / 0.62F) * (y / 0.62F), Math.abs(y) - 0.62F) * 0.9F;
        d = Math.min(d, Math.max(r - 0.82F, Math.abs(y - 0.8F) - 0.24F));
        d = smin(d, taper(ax, y, z, 0.6F, 0.15F, -0.7F, 0.25F, 0, -1.35F, 0.34F, 0.36F), 0.3F);
        d = smin(d, taper(x, y * 0.8F, z, 0, -0.05F, -1.3F, 0, -1.05F, -2.6F, 0.34F, 0.2F), 0.3F);
        d = smin(d, ellipsoid(x, y + 1.35F, z + 2.65F, 0.28F, 0.34F, 0.3F), 0.2F);
        d = smin(d, taper(ax, y, z, 0.6F, 0.1F, -0.8F, 1.85F, 0.3F, -1.35F, 0.34F, 0.22F), 0.3F);
        d = smin(d, ellipsoid(ax - 1.9F, y - 0.32F, z + 1.38F, 0.32F, 0.34F, 0.32F), 0.15F);
        return smin(d, capsule(ax, y, z, 0.5F, -0.7F, -1.05F, 0.55F, 0.75F, -1.0F, 0.24F), 0.2F);
    }

    private static final int RIBS = 10, ALONG = 12;
    /** Each rib of its left side as a line of points, and the gristle from its end to the breastbone. */
    private static final float[][][] RIB = new float[RIBS][][], GRISTLE = new float[RIBS][][];
    private static final float[][] STERNUM = {{0, 8.1F, 4.0F}, {0, 6.4F, 4.75F}, {0, 1.0F, 6.0F}, {0, -1.2F, 6.1F}};

    static {
        for (int k = 0; k < RIBS; k++) {
            float y0 = (4 - k) * STEP;
            double w = 3.0 + 4.9 * Math.sin(Math.PI * (k + 1.5) / 12.5), deep = 2.9 + 3.5 * Math.sin(Math.PI * (k + 1.0) / 11.5), drop = 2.6 + 0.3 * k;
            boolean floating = k >= 8;
            double end = floating ? 0.5 : 0.76;
            RIB[k] = new float[ALONG + 1][];
            for (int j = 0; j <= ALONG; j++) {
                double th = Math.PI * end * j / ALONG;
                RIB[k][j] = new float[]{(float) (0.7 + (w - 0.7) * Math.sin(th)), (float) (y0 + 0.2 - drop * (1 - Math.cos(th)) / 2),
                        (float) (-1.2 - 1.0 * Math.sin(Math.min(th * 2.4, Math.PI)) + (deep + 1.4) * (1 - Math.cos(th)) / 2)};
            }
            if (floating) continue;
            float[] e = RIB[k][ALONG];
            float at = Math.min(k, 6) * 1.12F;
            float[] to = {0.6F, 7.2F - at, 4.5F + 0.24F * at};
            GRISTLE[k] = new float[][]{e, {(e[0] + to[0]) / 2 + 0.2F, (e[1] * 0.62F + to[1] * 0.38F) - 0.3F, (e[2] + to[2]) / 2 + 0.55F}, to};
        }
    }

    private static float ribs(float ax, float y, float z) {
        float d = 1e9F;
        for (int k = 0; k < RIBS; k++) {
            float top = RIB[k][0][1] + 1.6F, low = RIB[k][ALONG][1] - 1.6F;
            float off = Math.max(y - top, low - y);
            if (off > d) continue;
            for (int j = 0; j < ALONG; j++) {
                float[] a = RIB[k][j], b = RIB[k][j + 1];
                // flat: taller than it is thick
                d = Math.min(d, taper(ax, y * 0.66F, z, a[0], a[1] * 0.66F, a[2], b[0], b[1] * 0.66F, b[2], j == 0 ? 0.5F : 0.39F, 0.38F));
            }
        }
        return d;
    }

    private static float gristle(float ax, float y, float z) {
        float d = 1e9F;
        for (float[][] g : GRISTLE) {
            if (g == null) continue;
            for (int j = 0; j < 2; j++) d = Math.min(d, taper(ax, y, z, g[j][0], g[j][1], g[j][2], g[j + 1][0], g[j + 1][1], g[j + 1][2], 0.5F, 0.44F));
        }
        return d;
    }

    private static float sternum(float x, float y, float z) {
        float ax = Math.abs(x), d = roundBox(x, y - 7.6F, z - 4.3F + 0.35F * (y - 7.6F), 1.5F - 0.2F * (8.6F - y), 1.1F, 0.42F, 0.35F);
        d = smin(d, taper(ax * 0.55F, y, z, 0, 6.4F, 4.75F, 0, 1.0F, 6.0F, 0.5F, 0.62F), 0.4F);
        return smin(d, taper(x, y, z, 0, 1.0F, 6.0F, 0, -1.4F, 6.1F, 0.42F, 0.16F), 0.4F);
    }

    /** Its ribs and breastbone in one: y up the spine from its middle (a vertebra every {@link #STEP}), z forward. */
    static float cage(float x, float y, float z) {
        float ax = Math.abs(x);
        return smin(smin(ribs(ax, y, z), gristle(ax, y, z), 0.25F), sternum(x, y, z), 0.3F);
    }

    /** A shoulder blade: from the joint (0, 0, 0) in toward the spine (-x) and down, the ridge across the back of it and the hook over the joint. */
    static float scapula(float x, float y, float z) {
        // the plate: a triangle in x and y, dished to lie on the ribs
        float[][] t = {{-0.6F, 0.4F}, {-7.4F, 1.6F}, {-6.2F, -8.0F}};
        float in = -1e9F;
        for (int i = 0; i < 3; i++) {
            float[] a = t[i], b = t[(i + 1) % 3];
            float ex = b[0] - a[0], ey = b[1] - a[1], l = len(ex, ey);
            in = Math.max(in, ((x - a[0]) * -ey + (y - a[1]) * ex) / -l);
        }
        float back = -2.2F - 0.05F * (x + 4) * (x + 4) * -1 - 0.03F * y;
        float d = smin(Math.abs(z - back + 0.35F) - 0.22F, 9, 1);
        d = Math.max(d, in - 0.3F) * 0.85F;
        // thicker round its edge
        d = smin(d, capsule(x, y, z, -7.3F, 1.5F, -2.1F, -6.2F, -7.8F, -2.3F, 0.42F), 0.4F);
        d = smin(d, capsule(x, y, z, -6.2F, -7.8F, -2.3F, -0.8F, -0.4F, -1.2F, 0.46F), 0.4F);
        d = smin(d, taper(x, y, z, -7.0F, 0.2F, -2.7F, 0.3F, 1.7F, -2.0F, 0.34F, 0.52F), 0.4F);
        d = smin(d, taper(x, y, z, 0.3F, 1.7F, -2.0F, 0.9F, 1.9F, -0.2F, 0.6F, 0.5F), 0.4F);
        d = smin(d, taper(x, y, z, -1.8F, 0.8F, -1.6F, -1.4F, 1.2F, 0.8F, 0.45F, 0.34F), 0.4F);
        return smin(d, ellipsoid(x + 0.9F, y + 0.1F, z + 0.7F, 0.7F, 1.2F, 1.0F), 0.5F);
    }

    static float clavicle(float x, float y, float z) {
        // a long S
        float u = clamp(y / CLAVICLE_L, 0, 1), bend = 0.75F * (float) Math.sin(u * Math.PI * 2), r = 0.4F + 0.22F * (float) Math.pow(Math.abs(u - 0.45F) * 2, 2);
        float d = len(x, (z - bend) * 1.1F, Math.max(0, Math.abs(y - CLAVICLE_L / 2) - CLAVICLE_L / 2)) - r;
        return d * 0.85F;
    }

    // ---- the arms and hands (along y from the joint they hang from; x to its outside)

    private static float shaft(float x, float y, float z, float l, float bow, float ra, float rm, float rb) {
        float u = clamp(y / l, 0, 1), k = 2 * u - 1, r = k < 0 ? rm + (ra - rm) * k * k * k * k : rm + (rb - rm) * k * k * k * k;
        return (len(x, z - bow * (float) Math.sin(Math.PI * u), Math.max(0, Math.abs(y - l / 2) - l / 2)) - r) * 0.92F;
    }

    static float humerus(float x, float y, float z) {
        float l = HUMERUS_L, d = shaft(x, y, z, l, 0.25F, 1.05F, 0.72F, 0.95F);
        d = smin(d, len(x + 0.5F, y - 0.1F, z) - 1.4F, 0.5F);
        d = smin(d, ellipsoid(x - 0.95F, y - 0.7F, z - 0.3F, 0.85F, 1.1F, 0.9F), 0.5F);
        d = smin(d, capsule(x, y, z, 0.55F, 4.2F, 0.45F, 0.62F, 6.2F, 0.4F, 0.42F), 0.6F);           // where a muscle was
        d = smin(d, taper(x, y, z, 1.15F, l - 0.4F, 0, 0.4F, l - 3.4F, 0, 0.72F, 0.3F), 0.5F);
        d = smin(d, taper(x, y, z, -1.35F, l - 0.3F, 0, -0.4F, l - 3.2F, 0, 0.78F, 0.3F), 0.5F);
        d = smin(d, capsule(x, y, z, -1.1F, l + 0.1F, 0.15F, 1.0F, l + 0.1F, 0.15F, 0.85F), 0.4F);
        return cut(d, ellipsoid(x, y - l + 1.1F, z + 1.15F, 0.7F, 0.8F, 0.6F), 0.3F);
    }

    /** The two of the forearm together: the ulna with its hook behind the elbow, the radius with its round head, both swelling where they should. */
    static float forearm(float x, float y, float z) {
        float l = FOREARM_L, u = clamp(y / l, 0, 1), part = 0.62F + 0.3F * (float) Math.sin(Math.PI * u);
        float ulna = shaft(x + part, y, z + 0.1F, l, -0.15F, 0.9F, 0.46F, 0.4F);
        ulna = smin(ulna, ellipsoid(x + 0.45F, y + 0.7F, z + 1.0F, 0.8F, 1.15F, 0.75F), 0.5F);
        ulna = smin(ulna, len(x + 0.8F, y - l + 0.1F, z + 0.25F) - 0.52F, 0.3F);
        float radius = shaft(x - part, y, z - 0.1F, l, 0.3F, 0.5F, 0.46F, 0.9F);
        radius = smin(radius, Math.max(len(x - 0.75F, z - 0.1F) - 0.78F, Math.abs(y - 0.35F) - 0.4F), 0.3F);
        radius = smin(radius, ellipsoid(x - 0.55F, y - l + 0.2F, z, 1.0F, 0.95F, 0.8F), 0.5F);
        return Math.min(ulna, radius);
    }

    /** The wrist: eight pebbles in two rows. y toward the fingers. */
    static float carpus(float x, float y, float z) {
        float d = 1e9F;
        for (int i = 0; i < 4; i++) {
            float q = (i - 1.5F) * 0.82F;
            d = smin(d, ellipsoid(x - q * 0.92F, y - 0.1F + 0.06F * i, z - 0.12F * (i % 2), 0.54F, 0.52F, 0.6F), 0.1F);
            d = smin(d, ellipsoid(x - q * 1.1F, y - 1.05F + 0.08F * Math.abs(i - 1), z + 0.1F * (i % 2), 0.58F, 0.56F, 0.62F), 0.1F);
        }
        return d;
    }

    private static float finger(float x, float y, float z, float l, float knob, float mid, float tip) {
        float d = shaft(x, y, z, l, 0.05F, mid * 1.25F, mid, mid * 1.15F);
        d = smin(d, ellipsoid(x, y - 0.12F, z, knob, knob * 0.85F, knob * 0.92F), 0.25F);
        return smin(d, smin(ellipsoid(x - tip * 0.42F, y - l + 0.1F, z, tip * 0.75F, tip * 0.9F, tip), ellipsoid(x + tip * 0.42F, y - l + 0.1F, z, tip * 0.75F, tip * 0.9F, tip), 0.12F), 0.25F);
    }

    static float meta(float x, float y, float z) { return finger(x, y, z, META_L, 0.56F, 0.34F, 0.56F); }

    static float phalanx(float x, float y, float z) { return finger(x, y, z, PHALANX_L, 0.5F, 0.3F, 0.44F); }

    /** The last of a finger, run out to a point and hooked. */
    static float claw(float x, float y, float z) {
        float u = clamp(y / CLAW_L, 0, 1);
        float d = (len(x, z + 0.42F * u * u, Math.max(0, Math.max(-y, y - CLAW_L))) - 0.37F * (1 - 0.86F * u * u)) * 0.85F;
        return smin(d, ellipsoid(x, y - 0.05F, z, 0.45F, 0.4F, 0.42F), 0.2F);
    }

    // ---- the hips and legs

    static float pelvis(float x, float y, float z) {
        float ax = Math.abs(x);
        // the wings: flared bowls, their crests rolled over
        float px = ax - 3.7F, bowl = Math.abs(px - 0.5F * (y + 1.2F) * 0.55F - 0.05F * z * z + 0.6F) - 0.26F;
        float edge = ellipsoid(px * 0.2F, y + 1.6F, z - 0.1F, 9, 3.1F, 3.5F);
        float d = Math.max(bowl, edge) * 0.8F;
        float[][] crest = {{2.2F, 0.4F, -2.9F}, {4.2F, 1.3F, -1.9F}, {5.3F, 1.4F, 0.2F}, {5.1F, 0.6F, 2.3F}, {4.3F, -0.9F, 3.2F}};
        for (int i = 0; i + 1 < crest.length; i++) d = smin(d, capsule(ax, y, z, crest[i][0], crest[i][1], crest[i][2], crest[i + 1][0], crest[i + 1][1], crest[i + 1][2], 0.48F), 0.4F);
        d = smin(d, len(ax - 4.0F, y + 2.6F, z - 0.4F) - 1.45F, 0.7F);
        d = cut(d, len(ax - 5.0F, y + 2.7F, z - 0.5F) - 1.05F, 0.3F);
        d = smin(d, taper(ax, y, z, 3.4F, -2.9F, 1.4F, 0.5F, -4.5F, 2.7F, 0.62F, 0.55F), 0.5F);       // the pubis
        d = smin(d, taper(ax, y, z, 3.6F, -3.4F, -0.3F, 2.9F, -5.6F, -0.9F, 0.72F, 0.7F), 0.5F);      // what it would sit on
        d = smin(d, taper(ax, y, z, 2.9F, -5.6F, -0.8F, 0.55F, -5.0F, 2.5F, 0.5F, 0.44F), 0.5F);
        // the sacrum and the tail of it
        d = smin(d, taper(x * 0.6F, y, z, 0, 0.6F, -2.0F, 0, -3.4F, -2.9F, 1.3F, 0.55F), 0.6F);
        d = smin(d, taper(x, y, z, 0, -3.4F, -2.9F, 0, -4.9F, -2.0F, 0.45F, 0.16F), 0.4F);
        for (int i = 0; i < 4; i++) d = cut(d, len(ax - 0.72F + 0.09F * i, y + 0.1F + i * 0.85F, z + 3.5F + 0.1F * i) - 0.24F, 0.15F);
        return d;
    }

    static float femur(float x, float y, float z) {
        float l = FEMUR_L, d = shaft(x - 1.2F * (1 - clamp(y / l, 0, 1)), y, z, l, 0.4F, 0.9F, 0.8F, 1.1F);
        d = smin(d, len(x, y, z) - 1.2F, 0.3F);
        d = smin(d, taper(x, y, z, 0.2F, 0.1F, 0, 1.7F, 1.1F, 0, 0.75F, 0.95F), 0.5F);
        d = smin(d, ellipsoid(x - 2.0F, y - 0.6F, z + 0.1F, 0.75F, 1.1F, 0.95F), 0.5F);
        for (int s = -1; s <= 1; s += 2) d = smin(d, ellipsoid(x - s * 0.85F, y - l + 0.1F, z + 0.25F, 0.88F, 1.1F, 1.25F), 0.45F);
        return cut(d, ellipsoid(x, y - l - 0.5F, z + 1.0F, 0.32F, 0.9F, 0.9F), 0.3F);
    }

    static float shin(float x, float y, float z) {
        float l = SHIN_L, d = shaft(x, y, z, l, 0.15F, 1.2F, 0.7F, 0.8F);
        d = smin(d, ellipsoid(x, y - 0.2F, z, 1.5F, 0.75F, 1.25F), 0.6F);
        d = smin(d, ellipsoid(x, y - 1.4F, z - 0.9F, 0.5F, 0.9F, 0.5F), 0.5F);
        d = smin(d, ellipsoid(x + 0.55F, y - l, z, 0.6F, 0.85F, 0.7F), 0.4F);
        float f = shaft(x - 1.45F + 0.25F * (float) Math.sin(Math.PI * clamp(y / l, 0, 1)), y, z + 0.4F, l + 0.2F, 0, 0.5F, 0.32F, 0.5F);
        return Math.min(d, smin(f, ellipsoid(x - 1.2F, y - l - 0.2F, z + 0.3F, 0.5F, 0.85F, 0.55F), 0.3F));
    }

    static float patella(float x, float y, float z) { return smin(ellipsoid(x, y, z, 0.9F, 0.95F, 0.55F), ellipsoid(x, y + 0.7F, z, 0.4F, 0.45F, 0.4F), 0.4F); }

    /** The ankle and the heel: the shin stands on it at 0, z toward the toes. */
    static float tarsus(float x, float y, float z) {
        float d = ellipsoid(x, y + 0.1F, z, 0.95F, 0.8F, 1.15F);
        d = smin(d, taper(x, y, z, 0, -0.5F, -0.6F, 0, -0.85F, -2.7F, 0.85F, 0.78F), 0.5F);
        for (int i = 0; i < 4; i++) d = smin(d, ellipsoid(x - (i - 1.5F) * 0.7F, y + 0.5F + 0.12F * Math.abs(i - 1), z - 1.25F, 0.5F, 0.5F, 0.7F), 0.18F);
        return d;
    }

    // ------------------------------------------------------------------ colour

    private static int rgb(float r, float g, float b) { return 0xFF000000 | clamp(r) << 16 | clamp(g) << 8 | clamp(b); }

    private static int clamp(float v) { return Math.max(0, Math.min(255, Math.round(v))); }

    private static int mix(int a, int b, float k) {
        k = clamp(k, 0, 1);
        return rgb((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k, (a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k, (a & 255) + ((b & 255) - (a & 255)) * k);
    }

    /** A colour on the bone, in its light: darker and a little bluer where it folds in, rubbed thin in places so the bone shows. */
    private static int paint(int c, float ao, float x, float y, float z) {
        float worn = noise(x * 1.7F + 3, y * 1.7F, z * 1.7F + 9);
        int on = lit(c, ao, 0.94F + 0.1F * noise(x * 4, y * 4, z * 4));
        return worn > 0.74F ? mix(on, bone(ao, x, y, z), (worn - 0.74F) * 4.2F) : on;
    }

    private static int lit(int c, float ao, float k) {
        float a = (0.36F + 0.64F * ao) * k;
        return rgb((c >> 16 & 255) * a + (1 - ao) * 6, (c >> 8 & 255) * a + (1 - ao) * 9, (c & 255) * a + (1 - ao) * 22);
    }

    /** Old bone: ivory, browner where the grave has stained it, paler where it is rubbed, pitted, with hairline cracks, and dark where it folds in. */
    private static int bone(float ao, float x, float y, float z) {
        float big = noise(x * 0.42F, y * 0.42F, z * 0.42F), mid = noise(x * 1.25F + 7, y * 1.25F, z * 1.25F), fine = noise(x * 4.6F, y * 4.6F, z * 4.6F + 5);
        float k = 0.9F + 0.1F * mid + 0.07F * (fine - 0.5F);
        int c = mix(0xF1E8CF, 0xCDB68C, clamp((big - 0.42F) * 1.9F, 0, 0.75F));
        if (fine > 0.79F) k *= 0.88F;
        float hair = Math.abs(noise(x * 0.5F + 31, y * 0.5F, z * 0.5F + 11) - 0.5F);
        if (hair < 0.011F && ao > 0.55F) k *= 0.7F;
        return lit(c, ao, k);
    }

    /** Smooth value noise, 0..1. */
    private static float noise(float x, float y, float z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        float fx = x - xi, fy = y - yi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        float v = 0;
        for (int c = 0; c < 8; c++) {
            int dx = c & 1, dy = c >> 1 & 1, dz = c >> 2 & 1;
            v += (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz) * hash(xi + dx, yi + dy, zi + dz);
        }
        return v;
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }

    private static final int PINK = 0xF0439A, DEEP = 0xB31E72, CYAN = 0x2FB9DC, NAVY = 0x1B5E9C, GOLD = 0xF6A21E, AMBER = 0xD9650F, LEAF = 0x3E9A4A, VIOLET = 0x8E3FC0, RED = 0xCF2338, CREAM = 0xFFF3C4;

    /** A flower painted flat: {@code n} petals out to {@code r}, a lighter vein down each, and an eye. 0 where it is not. */
    private static int bloom(float dx, float dy, float r, int n, int petal, int deep, int eye) {
        float d = len(dx, dy);
        if (d > r) return 0;
        if (d < r * 0.24F) return eye;
        double a = Math.atan2(dy, dx) * n / 2;
        float edge = 0.62F + 0.38F * (float) Math.abs(Math.cos(a));
        if (d > r * edge) return 0;
        return mix(deep, petal, (d / r - 0.24F) * 1.7F);
    }

    /** A vine curling in on itself about a point: how near its line this is. */
    private static float curl(float dx, float dy, float r, float turn) {
        float d = len(dx, dy);
        if (d > r) return 9;
        double a = Math.atan2(dy, dx) * turn;
        double k = (a / (Math.PI * 2) + d / (r * 0.46F) + 4) % 1.0;
        return (float) Math.min(k, 1 - k) * r * 0.46F;
    }

    private static int paintSkull(float x, float y, float z, float ao) {
        float ax = Math.abs(x);
        float tooth = upperTeeth(x, y, z);
        if (tooth < 0.1F && y < -5.55F) {
            // its left eye-tooth is gold
            boolean gold = x > 1.75F && x < 2.6F;
            float root = clamp((y + 5.55F) / -0.5F, 0, 1);
            return lit(mix(0xC9A56C, gold ? 0xFFC63A : 0xF8F2DC, root), ao, 0.93F + 0.1F * noise(x * 3, y * 2, z * 3));
        }
        for (int s = -1; s <= 1; s += 2) {
            float in = socket(x, y, z, s);
            if (in < 0.3F && in > -0.7F && z < 8.8F) {
                float deep = clamp((7.4F - z) / 3.2F, 0, 1);
                return mix(lit(0x7A5A4C, ao, 0.8F), 0x08060F, deep * 1.3F);
            }
        }
        float no = nose(x, y, z);
        if (no < 0.22F) return mix(lit(0x6A4A48, ao, 0.7F), 0x0A0812, clamp((7.9F - z) / 1.2F, 0, 1));
        if (crack(x, y, z) < 0.26F) return lit(0x4A3A34, ao, 0.8F);
        if (suture(x, y, z) < 0.1F && noise(x * 2, y * 2, z * 2) > 0.3F) return lit(0x8E7756, ao, 0.9F);
        if (z > 3.6F) {
            if (no < 0.5F && z > 6) return paint(DEEP, ao, x, y, z);
            // round each socket: a scallop of petals, then a row of beads
            float dx = ax - 3.3F, dy = y + 0.5F, r = len(dx / 1.03F, dy);
            if (r > 2.3F && r < 4.4F) {
                double a = Math.atan2(dy, dx);
                float lobe = (float) Math.abs(Math.cos(a * 6)), out = 2.95F + 0.62F * (float) Math.sqrt(lobe);
                if (r < out) return paint(mix(((int) Math.floor((a / (Math.PI / 6)) + 12.5) & 1) == 0 ? DEEP : AMBER, ((int) Math.floor((a / (Math.PI / 6)) + 12.5) & 1) == 0 ? PINK : GOLD, (r - 2.4F) * 1.3F), ao, x, y, z);
                double step = Math.PI / 8, na = (Math.floor(a / step) + 0.5) * step;
                if (y < 3 && len(dx - 4.0F * (float) Math.cos(na), dy - 4.0F * (float) Math.sin(na)) < 0.21F) return paint(CYAN, ao, x, y, z);
            }
            // the marigold on its brow, its leaves, and a curl of vine away over each eye
            float fy = y - 5.0F;
            int f = bloom(x, fy, 2.15F, 10, GOLD, AMBER, DEEP);
            if (f != 0) return paint(len(x, fy) < 1.15F && len(x, fy) > 0.5F && bloom(x, fy, 1.25F, 8, CREAM, GOLD, DEEP) != 0 ? 0xFFC94A : f, ao, x, y, z);
            for (int i = 0; i < 2; i++) {
                float lx = ax - 2.35F - i * 0.25F, ly = fy + 0.45F - i * 1.15F, u = lx * 0.93F + ly * (i == 0 ? -0.35F : 0.35F), v = -lx * (i == 0 ? -0.35F : 0.35F) + ly * 0.93F;
                if (u > -0.7F && u < 1.25F && Math.abs(v) < 0.42F * (float) Math.sin(Math.PI * (u + 0.7F) / 1.95F)) return paint(Math.abs(v) < 0.08F ? 0x8CCB5A : LEAF, ao, x, y, z);
            }
            if (curl(ax - 5.1F, y - 4.6F, 1.35F, 1) < 0.15F) return paint(CYAN, ao, x, y, z);
            // drops down from the flower to between its eyes
            for (int i = 0; i < 3; i++) if (len(x, y - 2.35F + i * 0.72F) < 0.29F - i * 0.05F) return paint(i % 2 == 0 ? PINK : CYAN, ao, x, y, z);
            // cheeks: a curl each, and dots after it
            if (y < -1.6F) {
                if (curl(ax - 5.25F, y + 4.3F, 1.2F, -1) < 0.14F) return paint(PINK, ao, x, y, z);
                for (int i = 0; i < 3; i++) if (len(ax - 6.6F + i * 0.1F, y + 3.1F + i * 0.75F) < 0.22F) return paint(GOLD, ao, x, y, z);
            }
            // stitches over its teeth
            if (y < -4.1F && y > -5.2F && Math.abs((ax / 0.86F) % 1 - 0.0F) < 0.14F) return paint(NAVY, ao, x, y, z);
        }
        // its temples: a web, as if a spider had it
        float wx = len(y - 1.2F, z + 1.4F);
        if (ax > 4.5F && wx < 3.6F && y > -1.9F) {
            double a = Math.atan2(y - 1.2F, z + 1.4F), sp = Math.PI / 5, off = Math.abs((a + Math.PI * 4) % sp - sp / 2);
            float sag = 0.16F * (float) Math.cos(off * 5) * wx / 3;
            if (Math.abs(Math.sin(a * 5)) < 0.07F + 0.1F / (wx + 0.3F) || Math.abs((wx + sag) % 1.15F - 0.55F) < 0.09F) return paint(VIOLET, ao, x, y, z);
        }
        return bone(ao, x, y, z);
    }

    private static int paintJaw(float x, float y, float z, float ao) {
        float ax = Math.abs(x);
        if (lowerTeeth(x, y, z) < 0.1F && y > -8.35F) return lit(mix(0xC9A56C, 0xF8F2DC, clamp((y + 8.35F) * 2.2F, 0, 1)), ao, 0.93F + 0.1F * noise(x * 3, y * 2, z * 3));
        if (z > 3.4F) {
            // the fan of a flower on its chin, and a string of beads back along the jaw from it
            int f = bloom(x, y + 9.7F, 1.35F, 8, PINK, DEEP, GOLD);
            if (f != 0) return paint(f, ao, x, y, z);
            if (y < -8.6F && ax > 1.4F) {
                float s = ax + (6.4F - z) * 0.55F, k = (s % 0.95F) - 0.475F;
                if (len(k, y + 9.45F - 0.04F * ax) < 0.25F) return paint(((int) (s / 0.95F) & 1) == 0 ? CYAN : GOLD, ao, x, y, z);
            }
        }
        return bone(ao, x, y, z);
    }

    private static int paintHat(float x, float y, float z, float ao) {
        float r = len(x, z), a = (float) Math.atan2(x, z), nap = noise(x * 5, y * 1.6F, z * 5), dust = noise(x * 0.5F + 4, y * 0.5F, z * 0.5F);
        float wall = HAT_R * (1 + 0.1F * clamp(y / HAT_H, 0, 1));
        if (y > 0.28F && y < 3.05F && r < wall + 0.5F && r > wall - 0.5F) {
            // the band: marigold silk between two violet edges, diamonds round it, a skull for a buckle
            if (y < 0.72F || y > 2.6F) return lit(VIOLET, ao, 0.85F + 0.2F * nap);
            float sx = a * HAT_R, sy = y - 1.62F;
            if (Math.abs(sx) < 1.7F) {
                boolean face = len(sx / 0.95F, sy - 0.15F) < 0.95F || Math.abs(sx) < 0.55F && sy < 0 && sy > -0.98F;
                if (face) return len(Math.abs(sx) - 0.4F, sy - 0.18F) < 0.27F || len(sx, sy + 0.28F) < 0.12F ? 0xFF1C1210 : lit(0xFFD566, ao, 0.95F);
                return lit(0xB06A10, ao, 0.95F);
            }
            float k = Math.abs((sx + 60) % 1.8F - 0.9F) + Math.abs(sy) * 1.02F;
            return lit(k < 0.34F ? CREAM : k < 0.74F ? PINK : k < 0.96F ? DEEP : GOLD, ao, 0.88F + 0.18F * nap);
        }
        int felt = mix(0x2A2433, 0x4A4156, nap * 0.6F);
        felt = mix(felt, 0x857A78, clamp((dust - 0.55F) * 1.2F, 0, 0.4F));
        float rb = len(x, z / 1.08F);
        if (rb > BRIM - 0.55F) {
            // its edge bound in violet, stitched in gold
            return ((int) Math.floor(a * 9) & 1) == 0 && rb < BRIM - 0.2F ? lit(GOLD, ao, 0.9F) : lit(VIOLET, ao, 0.75F + 0.25F * nap);
        }
        if (y > HAT_H - 0.35F && r > HAT_R) felt = mix(felt, 0x7C6E86, 0.5F);
        return lit(felt, ao, 1.05F);
    }

    private static int paintFlower(float x, float y, float z, float ao) {
        float r = len(x, z), a = (float) Math.atan2(z, x);
        int c = mix(AMBER, 0xFFBE35, clamp(r * 0.75F + 0.12F * (float) Math.sin(a * 18), 0, 1));
        return y < -0.12F ? lit(0x4C7A34, ao, 0.9F) : lit(r < 0.4F ? 0xC9500C : c, Math.max(ao, 0.78F), 1);
    }

    private static int paintRose(float x, float y, float z, float ao) {
        float r = len(x, z), wind = (float) Math.sin(Math.atan2(z, x) + r * 9);
        return y < -0.12F ? lit(0x2F6A34, ao, 0.9F) : lit(mix(0x7E0F24, 0xE6324A, 0.55F + 0.45F * wind), Math.max(ao, 0.7F), 1);
    }

    private static int paintPlume(float x, float y, float z, float ao) {
        if (Math.abs(x) < 0.14F) return rgb(240, 226, 190);
        float u = y / 14.6F, barb = 0.82F + 0.18F * (float) Math.sin((y - Math.abs(x) * 1.3F) * 9);
        // an eye near its end, as a peacock's has
        float ey = len(x, (y - 12.4F) * 0.75F);
        int c = ey < 0.34F ? NAVY : ey < 0.66F ? CYAN : ey < 0.95F ? GOLD : mix(VIOLET, PINK, clamp(u * 1.3F - 0.25F + Math.abs(x) * 0.18F, 0, 1));
        return lit(c, Math.max(ao, 0.7F), barb);
    }

    private static int paintHeart(float x, float y, float z, float ao) {
        if (y > 0.78F) return mix(AMBER, 0xFFE27A, (y - 0.78F) * 1.6F);
        float dot = len((Math.abs(x) + 10) % 0.4F - 0.2F, (y + 10) % 0.4F - 0.2F);
        return lit(Math.abs(y - 0.02F + 0.2F * (float) Math.sin(x * 5)) < 0.09F ? GOLD : dot < 0.07F ? CREAM : mix(RED, 0xF25A6A, clamp(y + 0.4F, 0, 0.7F)), Math.max(ao, 0.5F), 1);
    }

    private static int paintPlain(float x, float y, float z, float ao) { return bone(ao, x, y, z); }

    private static int paintVertebra(float x, float y, float z, float ao) {
        if (y > 0.6F && z > -0.95F && len(x, z) > 0.4F) return lit(0x9FB0B4, ao, 0.72F);              // the disc
        if (z < -2.2F) return paint(GOLD, ao, x, y, z);
        if (z < -1.9F) return paint(PINK, ao, x, y, z);
        if (Math.abs(x) > 1.7F) return paint(CYAN, ao, x, y, z);
        return bone(ao, x, y, z);
    }

    private static int paintCage(float x, float y, float z, float ao) {
        float ax = Math.abs(x), rib = ribs(ax, y, z), st = sternum(x, y, z);
        if (st < 0.12F && rib > 0.1F) {
            // down the breastbone: dots, big to small
            float k = (y + 20) % 1.3F - 0.65F;
            if (y < 5.4F && len(x, k) < 0.3F) return paint(((int) Math.floor((y + 20) / 1.3F) & 1) == 0 ? PINK : CYAN, ao, x, y, z);
            return bone(ao, x, y, z);
        }
        if (gristle(ax, y, z) < rib - 0.04F) return lit(mix(0xCDC6A8, 0xE6DFC4, noise(x, y, z)), ao, 0.9F);
        // each rib painted at its side: a gold ring with a stripe either side of it, the next one's pink
        float a = (float) Math.atan2(z - 1.8F, ax);
        int k = Math.round(4 - (y + 1.4F) / STEP);
        float at = 0.2F + 0.16F * (float) Math.sin(k * 1.3F), off = Math.abs(a - at);
        if (off < 0.055F) return paint(((k & 1) == 0) ? GOLD : PINK, ao, x, y, z);
        if (off > 0.085F && off < 0.115F) return paint(CYAN, ao, x, y, z);
        if (Math.abs(a - 0.95F) < 0.035F) return paint(VIOLET, ao, x, y, z);
        return bone(ao, x, y, z);
    }

    /** Bands round a long bone at {@code at}: papel picado's points either side of a row of diamonds. 0 where there are none. */
    private static int band(float x, float y, float z, float at, int n, int main, int deep, int trim) {
        float v = y - at;
        if (Math.abs(v) > 1.35F) return 0;
        double u = (Math.atan2(z, x) / (Math.PI * 2) + 1) * n % 1.0;
        float t = (float) Math.abs(u - 0.5) * 2, av = Math.abs(v);
        if (av < 0.52F) return t + av * 1.5F < 0.75F ? CREAM : mix(deep, main, 0.4F + 0.6F * t);
        if (av < 0.68F) return trim;
        return av < 0.68F + 0.62F * (1 - t) ? main : 0;
    }

    private static int paintHumerus(float x, float y, float z, float ao) {
        int c = band(x, y, z - 0.2F, 9.2F, 6, PINK, DEEP, CYAN);
        if (c == 0) c = band(x, y, z - 0.2F, 5.6F, 6, CYAN, NAVY, GOLD);
        // round the head of it: a flower
        if (c == 0 && y < 1.6F && x > 0.6F) c = bloom(y - 0.6F, z - 0.2F, 1.15F, 8, GOLD, AMBER, PINK);
        return c != 0 ? paint(c, ao, x, y, z) : bone(ao, x, y, z);
    }

    private static int paintForearm(float x, float y, float z, float ao) {
        float cx = x > 0 ? x - 0.8F : x + 0.8F;
        int c = band(cx, y, z, 11.0F, 4, GOLD, AMBER, PINK);
        if (c == 0) c = band(cx, y, z, 3.6F, 4, VIOLET, 0x54207A, GOLD);
        return c != 0 ? paint(c, ao, x, y, z) : bone(ao, x, y, z);
    }

    private static int paintFinger(float x, float y, float z, float ao) {
        if (z > 0.05F && y > 0.9F) {
            if (len(x, y - 1.35F) < 0.2F) return paint(PINK, ao, x, y, z);
            if (len(x, y - 1.85F) < 0.15F) return paint(CYAN, ao, x, y, z);
        }
        return bone(ao, x, y, z);
    }

    /** Bone to horn to nearly black at the point. */
    private static int paintClaw(float x, float y, float z, float ao) { return mix(bone(ao, x, y, z), lit(0x3A2A22, ao, 0.9F + 0.2F * noise(x * 6, y * 3, z * 6)), (y / CLAW_L - 0.25F) * 1.7F); }

    private static int paintFemur(float x, float y, float z, float ao) {
        int c = band(x - 0.2F, y, z, 8.6F, 6, PINK, DEEP, CYAN);
        return c != 0 ? paint(c, ao, x, y, z) : bone(ao, x, y, z);
    }

    private static int paintShin(float x, float y, float z, float ao) {
        int c = x < 0.95F ? band(x, y, z, 9.8F, 6, GOLD, AMBER, PINK) : 0;
        return c != 0 ? paint(c, ao, x, y, z) : bone(ao, x, y, z);
    }

    /** Every texel of a mesh's, from where it is on it. */
    private void bake(Made m) {
        float[] p = m.mesh.pos;
        for (int q = 0; q < m.mesh.size(); q++) {
            int a = m.mesh.quads[q * 4], b = m.mesh.quads[q * 4 + 1], c = m.mesh.quads[q * 4 + 2], d = m.mesh.quads[q * 4 + 3];
            for (int j = 0; j < TILE; j++) {
                for (int i = 0; i < TILE; i++) {
                    float u = (i + 0.5F) / TILE, v = (j + 0.5F) / TILE, wa = (1 - u) * (1 - v), wb = u * (1 - v), wc = u * v, wd = (1 - u) * v;
                    float x = p[a * 3] * wa + p[b * 3] * wb + p[c * 3] * wc + p[d * 3] * wd, y = p[a * 3 + 1] * wa + p[b * 3 + 1] * wb + p[c * 3 + 1] * wc + p[d * 3 + 1] * wd;
                    float z = p[a * 3 + 2] * wa + p[b * 3 + 2] * wb + p[c * 3 + 2] * wc + p[d * 3 + 2] * wd;
                    float ao = m.ao[a] * wa + m.ao[b] * wb + m.ao[c] * wc + m.ao[d] * wd;
                    atlas[(m.mesh.tile[q * 2 + 1] + j) * ATLAS + m.mesh.tile[q * 2] + i] = m.paint.at(x, y, z, ao);
                }
            }
        }
    }

    // ------------------------------------------------------------------ surface nets

    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private static Made build(Field f, float x0, float x1, float y0, float y1, float z0, float z1, float h, Paint paint) {
        int nx = (int) Math.ceil((x1 - x0) / h) + 1, ny = (int) Math.ceil((y1 - y0) / h) + 1, nz = (int) Math.ceil((z1 - z0) / h) + 1;
        float[] v = new float[nx * ny * nz];
        IntStream.range(0, nx).parallel().forEach(i -> {
            for (int j = 0; j < ny; j++) for (int k = 0; k < nz; k++) v[(i * ny + j) * nz + k] = f.at(x0 + i * h, y0 + j * h, z0 + k * h);
        });
        int[] cell = new int[(nx - 1) * (ny - 1) * (nz - 1)];
        Arrays.fill(cell, -1);
        List<float[]> verts = new ArrayList<>();
        float[] cv = new float[8];
        for (int i = 0; i < nx - 1; i++) for (int j = 0; j < ny - 1; j++) for (int k = 0; k < nz - 1; k++) {
            int in = 0;
            for (int c = 0; c < 8; c++) {
                cv[c] = v[((i + (c & 1)) * ny + j + (c >> 1 & 1)) * nz + k + (c >> 2 & 1)];
                if (cv[c] < 0) in++;
            }
            if (in == 0 || in == 8) continue;
            float sx = 0, sy = 0, sz = 0;
            int n = 0;
            for (int[] e : EDGES) {
                float a = cv[e[0]], b = cv[e[1]];
                if (a < 0 == b < 0) continue;
                float t = a / (a - b);
                sx += (e[0] & 1) + ((e[1] & 1) - (e[0] & 1)) * t;
                sy += (e[0] >> 1 & 1) + ((e[1] >> 1 & 1) - (e[0] >> 1 & 1)) * t;
                sz += (e[0] >> 2 & 1) + ((e[1] >> 2 & 1) - (e[0] >> 2 & 1)) * t;
                n++;
            }
            cell[(i * (ny - 1) + j) * (nz - 1) + k] = verts.size();
            verts.add(new float[]{x0 + (i + sx / n) * h, y0 + (j + sy / n) * h, z0 + (k + sz / n) * h});
        }
        int n = verts.size();
        float[] pos = new float[n * 3], nrm = new float[n * 3], ao = new float[n];
        float e = h * 0.5F;
        IntStream.range(0, n).parallel().forEach(i -> {
            float[] p = verts.get(i);
            float gx = f.at(p[0] + e, p[1], p[2]) - f.at(p[0] - e, p[1], p[2]), gy = f.at(p[0], p[1] + e, p[2]) - f.at(p[0], p[1] - e, p[2]), gz = f.at(p[0], p[1], p[2] + e) - f.at(p[0], p[1], p[2] - e);
            float gl = Math.max(1e-6F, len(gx, gy, gz));
            gx /= gl;
            gy /= gl;
            gz /= gl;
            pos[i * 3] = p[0];
            pos[i * 3 + 1] = p[1];
            pos[i * 3 + 2] = p[2];
            nrm[i * 3] = gx;
            nrm[i * 3 + 1] = gy;
            nrm[i * 3 + 2] = gz;
            // how open the space is a little way out from it
            float o = 0, big = h / 0.44F;
            for (float s : new float[]{0.5F * big, 1.2F * big, 2.4F * big}) o += clamp(f.at(p[0] + gx * s, p[1] + gy * s, p[2] + gz * s) / s, 0, 1);
            ao[i] = clamp(o / 2.8F, 0.12F, 1);
        });
        List<int[]> quads = new ArrayList<>();
        // a quad across every grid edge the surface crosses, joining the four cells round it
        for (int i = 1; i < nx - 1; i++) for (int j = 1; j < ny - 1; j++) for (int k = 1; k < nz - 1; k++) {
            float a = v[(i * ny + j) * nz + k];
            for (int axis = 0; axis < 3; axis++) {
                float b = v[((i + (axis == 0 ? 1 : 0)) * ny + j + (axis == 1 ? 1 : 0)) * nz + k + (axis == 2 ? 1 : 0)];
                if (a < 0 == b < 0) continue;
                int[] q = new int[4];
                boolean ok = true;
                for (int c = 0; c < 4; c++) {
                    int p = c == 1 || c == 2 ? 0 : -1, r = c >= 2 ? 0 : -1;
                    int ci = axis == 0 ? i : i + p, cj = axis == 0 ? j + p : axis == 1 ? j : j + r, ck = axis == 2 ? k : k + r;
                    q[c] = cell[(ci * (ny - 1) + cj) * (nz - 1) + ck];
                    if (q[c] < 0) ok = false;
                }
                if (ok) quads.add(facingOut(q, pos, nrm));
            }
        }
        int[] qs = new int[quads.size() * 4];
        for (int i = 0; i < quads.size(); i++) System.arraycopy(quads.get(i), 0, qs, i * 4, 4);
        return new Made(new Mesh(pos, nrm, qs), paint, ao);
    }

    private static int[] facingOut(int[] q, float[] p, float[] n) {
        float ax = p[q[2] * 3] - p[q[0] * 3], ay = p[q[2] * 3 + 1] - p[q[0] * 3 + 1], az = p[q[2] * 3 + 2] - p[q[0] * 3 + 2];
        float bx = p[q[3] * 3] - p[q[1] * 3], by = p[q[3] * 3 + 1] - p[q[1] * 3 + 1], bz = p[q[3] * 3 + 2] - p[q[1] * 3 + 2];
        float dot = 0;
        for (int i : q) dot += (ay * bz - az * by) * n[i * 3] + (az * bx - ax * bz) * n[i * 3 + 1] + (ax * by - ay * bx) * n[i * 3 + 2];
        return dot >= 0 ? q : new int[]{q[3], q[2], q[1], q[0]};
    }
}
