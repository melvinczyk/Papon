package com.groid.papon.client;

import com.groid.papon.boss.SpiritGiantEntity;
import com.groid.papon.client.GiantMesh.Mesh;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * El Gigante's skeleton one frame (2026-12-27; out of client/SpiritGiantRenderer): where each of its bones ({@link GiantMesh}) is and how it is turned, handed one after the other to whoever draws them
 * ({@link Sink}: the renderer's bone, then its light; tools/giant_view.sh's picture).
 * The entity says where its head, its shoulders and its hands are (the same sums the server hits with); everything between them is worked out here.
 * World space; {@code i} 0 its left, 1 its right: its left is on the +{@link #r} side.
 */
public final class GiantBody {
    /** A bone, its own origin at {@code o}, its own axes laid along x, y and z (blocks for one of its units). */
    public interface Sink { void mesh(Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z); }

    static final int VERTS = 15;
    private static final float V = SpiritGiantEntity.V;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    // ---- given
    public Vec3 base, f, r, head, F, U, pelvis;
    /** The skull's own axes, unit. */
    public Vec3 nx, ny, nz;
    public final Vec3[] shoulder = new Vec3[2], hand = new Vec3[2], hip = new Vec3[2], knee = new Vec3[2], ankle = new Vec3[2];
    public final float[] footYaw = new float[2], footStep = {-1, -1};
    public float t, act, jaw, sunk, breath, lean;
    public double twist;
    public int a = SpiritGiantEntity.IDLE, grabHand;
    public boolean walker, caught;
    /** A hand it does not have (shattered), and how much of it is back (0 none .. 1). */
    public final float[] whole = {1, 1};
    /** In pieces (SpiritGiantEntity.PIECES): 0 whole .. 1 apart; the way each loose hand crawls. */
    public float apart;
    public final Vec3[] crawl = new Vec3[2];

    // ---- worked out
    public final Vec3[] spine = new Vec3[VERTS + 1];
    public Vec3 heart, manubrium, waist;
    private Vec3 centre, chest, cy, cz;

    public static GiantBody of(SpiritGiantEntity g, float partial) {
        GiantBody b = new GiantBody();
        b.base = g.base(partial);
        b.f = g.forward(partial);
        b.r = g.right(partial);
        b.t = g.tickCount + partial;
        b.a = g.act();
        b.act = g.actTime(partial);
        b.sunk = (float) g.sunk(partial);
        b.breath = Mth.sin(b.t * (g.fury() >= 3 ? 0.11F : g.fury() == 2 ? 0.08F : 0.05F));
        b.head = g.head(partial);
        b.lean = (float) g.lean(partial);
        b.walker = g.walker();
        b.F = g.torsoForward(partial);
        b.U = g.torsoUp(partial);
        b.pelvis = g.pelvis(partial);
        b.grabHand = g.grabHand();
        b.caught = g.caught();
        b.apart = g.apart(partial);
        Vec3[] ax = g.skullAxes(partial);
        b.nx = ax[0];
        b.ny = ax[1];
        b.nz = ax[2];
        for (int i = 0; i < 2; i++) {
            b.shoulder[i] = g.shoulder(i, partial);
            b.hand[i] = g.hand(i, partial);
            b.whole[i] = g.whole(i, partial);
            b.crawl[i] = g.crawl(i, partial);
            if (!b.walker) continue;
            b.hip[i] = g.hipJoint(i, partial);
            b.knee[i] = g.knee(i, partial);
            b.ankle[i] = g.ankle(i, partial);
            b.footYaw[i] = g.footYaw(i, partial);
            b.footStep[i] = g.step(i, partial);
        }
        if (b.swiping(0) || b.swiping(1)) {
            // twisting into a swipe: the shoulders turn with the sweeping hand
            double k = b.act < SpiritGiantEntity.SWIPE_T - 8 ? 1 : Math.max(0, (SpiritGiantEntity.SWIPE_T - b.act) / 8.0);
            b.twist = SpiritGiantEntity.swipeAngle(b.swiping(0) ? 0 : 1, b.act) * 0.32 * k;
        }
        // striding, its shoulders swing against its hips
        if (b.walker && b.a == SpiritGiantEntity.IDLE) b.twist += Mth.clamp(b.ankle[0].subtract(b.ankle[1]).dot(b.f) * 0.018, -0.16, 0.16);
        return b.settle();
    }

    private boolean swiping(int i) { return b(i == 0 ? SpiritGiantEntity.SWIPE_L : SpiritGiantEntity.SWIPE_R); }

    private boolean b(int act) { return a == act; }

    /** The rest of it, from what is given. */
    public GiantBody settle() {
        centre = walker ? pelvis : base;
        // the spine: from below the floor up to under the skull, bowed back through the chest (on its legs: up out of its pelvis)
        Vec3 p2 = head.subtract(ny.scale(SpiritGiantEntity.NECK_UP)).subtract(nz.scale(SpiritGiantEntity.NECK_FWD)), p0, p1;
        if (apart > 0 && !walker) p2 = p2.lerp(base.add(f.scale(2)).add(0, 22 - sunk - 34 * apart, 0), Math.min(1, apart * 4));
        double down = sunk + 34 * apart;
        if (walker) {
            p0 = pelvis.add(U.scale(0.6)).add(F.scale(-1.9));
            p1 = pelvis.add(F.scale(-3.6)).add(U.scale(12));
        } else {
            p0 = base.add(f.scale(-1.0)).add(0, -4.5 - down, 0);
            p1 = base.add(f.scale(-3.4 + lean * 0.3)).add(0, 12 - down, 0);
        }
        for (int i = 0; i <= VERTS; i++) spine[i] = curve(p0, p1, p2, i / (double) VERTS);
        waist = p0;
        for (int i = 0; i < 2; i++) shoulder[i] = turn(shoulder[i].add(U.scale(0.25 * breath)).add(0, -34 * apart, 0));
        // the ribcage is one piece, set along the middle of the spine
        chest = turn(curve(p0, p1, p2, walker ? 0.55 : 0.56));
        cy = turnAway(curve(p0, p1, p2, 0.76).subtract(curve(p0, p1, p2, 0.4)).normalize());
        Vec3 fr = turnAway(F);
        cz = fr.subtract(cy.scale(fr.dot(cy))).normalize();
        manubrium = chest.add(cy.scale(8.3)).add(cz.scale(4.0));
        heart = chest.add(cz.scale(2.2)).add(cy.scale(1.5));
        return this;
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, double t) { return a.scale((1 - t) * (1 - t)).add(b.scale(2 * (1 - t) * t)).add(c.scale(t * t)); }

    /** Turned with the twist about its waist. */
    Vec3 turn(Vec3 p) { return twist == 0 ? p : centre.add(turnAway(p.subtract(centre))); }

    private Vec3 turnAway(Vec3 d) {
        if (twist == 0) return d;
        double c = Math.cos(twist), s = Math.sin(twist), fc = d.dot(F), rc = d.dot(r);
        return d.add(F.scale(fc * c - rc * s - fc)).add(r.scale(fc * s + rc * c - rc));
    }

    // ------------------------------------------------------------------ drawing

    /** A bone along y from {@code a} by {@code along} for each of its units, its front toward {@code front}, its outside (x) on side {@code s} of it. */
    private static void bone(Sink to, Mesh m, Vec3 a, Vec3 along, Vec3 front, double thick, int s) {
        Vec3 y = along.normalize(), z = front.subtract(y.scale(front.dot(y)));
        z = z.lengthSqr() < 1e-6 ? any(y) : z.normalize();
        to.mesh(m, a, y.cross(z).scale(thick * s), along, z.scale(thick));
    }

    private static Vec3 any(Vec3 y) { return y.cross(Math.abs(y.y) > 0.9 ? new Vec3(1, 0, 0) : UP).normalize(); }

    public void draw(Sink to) {
        GiantMesh k = GiantMesh.get();
        skull(to, k);
        // its spine
        for (int i = 0; i < VERTS; i++) {
            Vec3 at = turnPart(i, spine[i]), up = turnPart(i + 1, spine[i + 1]).subtract(at);
            double len = up.length() / GiantMesh.STEP, w = Mth.lerp(i / (double) VERTS, 1.22, 0.74);
            Vec3 y = up.normalize(), z = F.subtract(y.scale(F.dot(y))).normalize();
            to.mesh(k.vertebra, at.add(up.scale(0.42)), z.cross(y).scale(-w), y.scale(len * 1.06), z.scale(w));
        }
        double br = 1 + 0.035 * breath;
        Vec3 cx = cy.cross(cz);
        to.mesh(k.cage, chest, cx.scale(br), cy, cz.scale(br));
        // on its breast: a flower, and a heart on that
        Vec3 bloom = chest.add(cy.scale(4.6)).add(cz.scale(5.6 * br));
        to.mesh(k.flower, bloom, cx.scale(1.5), cz.scale(1.3), cy.scale(1.5));
        to.mesh(k.heart, bloom.add(cz.scale(1.25)), cx.scale(0.95), cy.scale(0.95), cz.scale(0.8));
        if (walker) legs(to, k);
        else to.mesh(k.pelvis, base.add(0, -sunk - 34 * apart, 0), r.scale(1.12), UP.scale(1.12), f.scale(1.12));
        for (int i = 0; i < 2; i++) arm(to, k, i);
    }

    private void skull(Sink to, GiantMesh k) {
        Vec3 x = nx.scale(V), y = ny.scale(V), z = nz.scale(V);
        to.mesh(k.skull, head, x, y, z);
        double c = Math.cos(Math.toRadians(jaw)), s = Math.sin(Math.toRadians(jaw));
        Vec3 jy = y.scale(c).add(z.scale(s)), jz = z.scale(c).subtract(y.scale(s));
        Vec3 h = y.scale(GiantMesh.HINGE_Y).add(z.scale(GiantMesh.HINGE_Z));
        to.mesh(k.jaw, head.add(h).subtract(jy.scale(GiantMesh.HINGE_Y)).subtract(jz.scale(GiantMesh.HINGE_Z)), x, jy, jz);
        hat(to, k, x, y, z);
    }

    private static final double HAT_TILT = Math.toRadians(-11), HAT_BACK = Math.toRadians(-7), HAT_Y = 6.0;

    /** El Catrín's top hat, tipped over to its left and back a little; marigolds round a rose on the band, and three feathers. */
    private void hat(Sink to, GiantMesh k, Vec3 x, Vec3 y, Vec3 z) {
        double ct = Math.cos(HAT_TILT), st = Math.sin(HAT_TILT), cb = Math.cos(HAT_BACK), sb = Math.sin(HAT_BACK);
        Vec3 o = head.add(x.scale(0.4)).add(y.scale(HAT_Y)).add(z.scale(-0.8));
        if (apart > 0) {
            // off it comes, and sits over the rift by itself till it has a head again
            float off = apart * apart * (3 - 2 * apart);
            Vec3 lx = r.scale(V), ly = UP.scale(V), lz = f.scale(V);
            x = x.lerp(lx, off);
            y = y.lerp(ly, off);
            z = z.lerp(lz, off);
            o = o.lerp(base.add(0, 1.4 + 0.5 * Math.sin(t * 0.09), 0), off).add(0, 9 * Math.sin(Math.PI * off), 0);
        }
        Vec3 hx = x.scale(ct).add(y.scale(st * cb)).add(z.scale(st * sb)), hy = x.scale(-st).add(y.scale(ct * cb)).add(z.scale(ct * sb)), hz = y.scale(-sb).add(z.scale(cb));
        to.mesh(k.hat, o, hx, hy, hz);
        for (int i = 0; i < 8; i++) {
            boolean rose = i == 3;
            double an = Math.toRadians(118 + i * 15.5), up = rose ? 1.9 : 0.9 + (i % 2) * 1.7, out = GiantMesh.HAT_R + (rose ? 0.75 : 0.35), big = rose ? 1.55 : i % 2 == 0 ? 1.25 : 1.0;
            Vec3 n = hx.scale(Math.cos(an)).add(hz.scale(Math.sin(an))).add(hy.scale(0.25)), side = n.cross(hy).normalize().scale(V * big);
            Vec3 at = o.add(hx.scale(Math.cos(an) * out)).add(hz.scale(Math.sin(an) * out)).add(hy.scale(up));
            to.mesh(rose ? k.rose : k.flower, at, side, n.normalize().scale(V * big), side.cross(n).normalize().scale(V * big));
        }
        // the feathers up out of the flowers and back, stirring as it breathes
        for (int i = 0; i < 3; i++) {
            double an = Math.toRadians(168 + i * 15), len = 1.05 - 0.14 * i, sway = 0.05 * Math.sin(t * 0.07 + i);
            Vec3 at = o.add(hx.scale(Math.cos(an) * 6.7)).add(hz.scale(Math.sin(an) * 6.7)).add(hy.scale(1.2));
            Vec3 up = hy.add(hx.scale(-0.28 + sway - 0.16 * i)).add(hz.scale(-0.1 - 0.2 * i + sway)).normalize(), front = hz.scale(0.8).add(hx.scale(0.6));
            bone(to, k.plume, at, up.scale(V * len), front, V * 1.15, 1);
        }
    }

    /** The part of the spine above the chest turns with the twist; the loins do not. */
    private Vec3 turnPart(int i, Vec3 p) { return twist == 0 || i < 5 ? p : p.lerp(turn(p), Math.min(1, (i - 5) / 3.0)); }

    private void arm(Sink to, GiantMesh k, int i) {
        int s = i == 0 ? 1 : -1;
        Vec3 sh = shoulder[i], out = turnAway(r.scale(s)), front = turnAway(F), h = hand[i];
        // the blade on the back of its ribs, the collarbone from the top of its breastbone
        Vec3 bx = out.scale(0.93).add(front.scale(0.36)).normalize(), bz = front.scale(0.93).subtract(out.scale(0.36)).normalize();
        to.mesh(k.scapula, sh.subtract(out.scale(0.4)), bx, U, bz);
        Vec3 c0 = manubrium.add(out.scale(1.1)).add(U.scale(0.3)), c1 = sh.add(U.scale(1.2)).subtract(out.scale(1.7)).subtract(front.scale(0.2));
        bone(to, k.clavicle, c0, c1.subtract(c0).scale(1 / GiantMesh.CLAVICLE_L), front, 1.15, s);
        if (apart > 0.02F) {
            // its hand off on its own, a splintered end of the arm dragged after it
            Vec3 away = crawl[i];
            Vec3 el = h.subtract(away.scale(5)).add(0, 1.6 + 0.4 * Math.sin(t * 0.8 + i), 0);
            bone(to, k.forearm, el.subtract(away.scale(1.2)), h.subtract(el.subtract(away.scale(1.2))).scale(1 / GiantMesh.FOREARM_L), UP, 0.95, s);
            fingers(to, k, i, h, away, UP, 1, 0.42F, true);
            return;
        }
        Vec3 el = elbow(sh, h, out, front);
        Vec3 bend = el.subtract(sh.lerp(h, SpiritGiantEntity.UPPER / (SpiritGiantEntity.UPPER + SpiritGiantEntity.FORE)));
        Vec3 inside = bend.lengthSqr() < 0.04 ? front : bend.scale(-1);
        bone(to, k.humerus, sh, el.subtract(sh).scale(1 / GiantMesh.HUMERUS_L), inside, 1.05, s);
        float has = whole[i];
        if (has < 1) {
            // shattered: the forearm ends in splinters where its hand was
            bone(to, k.forearm, el, h.subtract(el).scale((0.5 + 0.5 * has) / GiantMesh.FOREARM_L), inside, 1.05 * (0.75 + 0.25 * has), s);
            if (has < 0.35F) return;
        } else bone(to, k.forearm, el, h.subtract(el).scale(1 / GiantMesh.FOREARM_L), inside, 1.05, s);
        Vec3 along = h.subtract(el).normalize();
        double floor = base.y - (walker ? 0 : sunk) + 1.2;
        boolean clap = a == SpiritGiantEntity.CLAP && act > 6 && act < SpiritGiantEntity.CLAP_BACK;
        boolean low = !clap && h.y < floor + 2.5;
        // flat on the floor its fingers lie along it, out ahead of it; clapping, they stand up with the palms in
        Vec3 fwd = low ? new Vec3(along.x, 0, along.z).normalize().lerp(f, 0.35).normalize() : clap ? f.scale(0.75).add(0, 0.66, 0).normalize() : along;
        Vec3 back = clap ? r.scale(s) : low ? UP : UP.subtract(along.scale(along.y)).lengthSqr() < 0.05 ? f : UP;
        boolean slam = b(i == 0 ? SpiritGiantEntity.SLAM_L : SpiritGiantEntity.SLAM_R) || b(SpiritGiantEntity.SLAM_BOTH) || b(SpiritGiantEntity.STUCK) && i == grabHand;
        boolean reach = b(SpiritGiantEntity.GRAB) && i == grabHand, fist = reach && caught && act >= SpiritGiantEntity.GRAB_CLOSE - 1 && act < SpiritGiantEntity.GRAB_SLAM + 2;
        boolean dig = b(SpiritGiantEntity.RISE) && act < SpiritGiantEntity.DIG_HEAVE;
        float splay = slam || clap || reach && !fist || dig ? 1F : swiping(i) ? 0.95F : 0.45F + 0.15F * Mth.sin(t * 0.1F + i);
        float curl = fist ? 1.25F : clap ? 0.12F : reach || dig ? 0.2F : low && !slam ? 0.2F + 0.05F * Mth.sin(t * 0.07F + i) : slam ? 0.18F : (1 - splay) * 0.9F;
        // its claws dig in where it is held fast
        if (b(SpiritGiantEntity.STUCK) && i == grabHand) curl = 0.55F + 0.12F * Mth.sin(t * 2.3F);
        fingers(to, k, i, h, fwd, back, splay, curl, false);
    }

    /** A hand from its wrist: fingers along {@code fwd}, the back of it toward {@code back}; {@code crawling}: each finger stepping. */
    private void fingers(Sink to, GiantMesh k, int i, Vec3 wrist, Vec3 fwd, Vec3 back, float splay, float curl, boolean crawling) {
        float[] c = new float[4];
        double[] step = new double[4];
        for (int n = 0; n < 4; n++) {
            // (at rest they drum on the floor, one after the other)
            c[n] = curl + (a == SpiritGiantEntity.IDLE && !crawling ? 0.16F * Math.max(0, Mth.sin(t * 0.22F - n * 0.7F + i * 2)) : 0);
            if (crawling) step[n] = Math.sin(t * 0.95 + (n % 2) * Math.PI + n * 0.4);
        }
        Hand h = new Hand(wrist, fwd, back, i == 0 ? 1 : -1, 1.25);
        h.draw(to, k, splay, c, step, 0);
    }

    /** One hand, wherever it is (La Mano out on the road too: SpiritGiantRenderer.drawHand). */
    record Hand(Vec3 wrist, Vec3 fwd, Vec3 back, int s, double sc) {
        private static final float[] LONG = {0.94F, 1.0F, 0.95F, 0.86F};

        void draw(Sink to, GiantMesh k, float splay, float[] curl, double[] step, float thumbUp) {
            Vec3 up = back.subtract(fwd.scale(back.dot(fwd)));
            up = up.lengthSqr() < 1e-6 ? any(fwd) : up.normalize();
            Vec3 side = fwd.cross(up);                       // across its knuckles
            to.mesh(k.carpus, wrist.subtract(fwd.scale(0.3 * sc)), side.scale(sc * 0.95), fwd.scale(sc * 0.95), up.scale(sc * 0.95));
            for (int n = 0; n < 4; n++) {
                // from the thumb's side out to the little one
                double x = (n - 1.5) * s, spread = x * 0.17 * splay;
                Vec3 dir = fwd.scale(Math.cos(spread)).add(side.scale(Math.sin(spread)));
                double lift = step[n];
                dir = dir.add(up.scale(0.34 + 0.28 * lift)).normalize();
                Vec3 p = wrist.add(side.scale(x * 0.62 * sc)).add(fwd.scale(1.0 * sc));
                double l = LONG[n] * sc, meta = 3.0 * l;
                bone(to, k.meta, p, dir.scale(meta / GiantMesh.META_L), up, sc, 1);
                p = p.add(dir.scale(meta));
                double bend = 0;
                double[] len = {2.7 * l, 2.1 * l, 1.9 * l};
                for (int j = 0; j < 3; j++) {
                    bend += curl[n] * (0.45 + 0.3 * j) + 0.2 + 0.3 * lift;
                    Vec3 d = dir.scale(Math.cos(bend)).subtract(up.scale(Math.sin(bend))), z = up.scale(Math.cos(bend)).add(dir.scale(Math.sin(bend)));
                    Mesh m = j < 2 ? k.phalanx : k.claw;
                    bone(to, m, p, d.scale(len[j] / (j < 2 ? GiantMesh.PHALANX_L : GiantMesh.CLAW_L)), z, sc * (j == 0 ? 0.95 : j == 1 ? 0.82 : 0.86), 1);
                    p = p.add(d.scale(len[j]));
                }
            }
            // the thumb, off its side toward its middle
            Vec3 td = fwd.scale(0.62).add(side.scale(-s * 0.74)).subtract(up.scale(0.12)).normalize();
            td = td.scale(1 - thumbUp).add(up.scale(thumbUp)).normalize();
            Vec3 p = wrist.add(side.scale(-s * 1.25 * sc)).add(fwd.scale(0.35 * sc));
            bone(to, k.meta, p, td.scale(1.7 * sc / GiantMesh.META_L), up, sc * 1.05, 1);
            p = p.add(td.scale(1.7 * sc));
            double in = curl[0] * 0.55 * (1 - thumbUp);
            Vec3 d = td.scale(Math.cos(in)).add(fwd.scale(Math.sin(in) * 0.7)).subtract(up.scale(Math.sin(in) * 0.7)).normalize();
            bone(to, k.phalanx, p, d.scale(1.75 * sc / GiantMesh.PHALANX_L), up, sc, 1);
            bone(to, k.claw, p.add(d.scale(1.75 * sc)), d.subtract(up.scale(0.25)).normalize().scale(1.5 * sc / GiantMesh.CLAW_L), up, sc * 0.92, 1);
        }
    }

    private void legs(Sink to, GiantMesh k) {
        to.mesh(k.pelvis, pelvis, r, U, F);
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? 1 : -1;
            Vec3 thigh = knee[i].subtract(hip[i]), leg = ankle[i].subtract(knee[i]);
            Vec3 kf = thigh.normalize().subtract(leg.normalize());
            kf = kf.lengthSqr() < 1e-4 ? f : kf.normalize();
            bone(to, k.femur, hip[i], thigh.scale(1 / GiantMesh.FEMUR_L), kf, 1.02, side(thigh, kf, s));
            bone(to, k.shin, knee[i].add(leg.normalize().scale(0.75)), leg.scale(0.94 / GiantMesh.SHIN_L), kf, 1, side(leg, kf, s));
            Vec3 py = thigh.normalize().add(leg.normalize()).normalize().scale(-1), pz = kf.subtract(py.scale(kf.dot(py))).normalize();
            to.mesh(k.patella, knee[i].add(kf.scale(1.5)), py.cross(pz), py, pz);
            foot(to, k, i, s);
        }
    }

    /** Which way round a leg's bone goes for its outside to be on its own side. */
    private int side(Vec3 along, Vec3 front, int s) { return along.normalize().cross(front).dot(r) * s >= 0 ? 1 : -1; }

    /** The foot: rolled off its toes as it lifts, its toes up as it comes down, flat planted; the big toe inside. */
    private void foot(Sink to, GiantMesh k, int i, int s) {
        float st = footStep[i];
        double pitch = st < 0 ? 0 : st < 0.5 ? -0.55 * Math.sin(Math.PI * st * 2) : 0.4 * Math.sin(Math.PI * (st - 0.5) * 2);
        Vec3 ff = Vec3.directionFromRotation(0, footYaw[i]), fs = new Vec3(-ff.z, 0, ff.x);
        Vec3 fwd = ff.scale(Math.cos(pitch)).add(0, Math.sin(pitch), 0), up = ff.scale(-Math.sin(pitch)).add(0, Math.cos(pitch), 0);
        Vec3 at = ankle[i];
        to.mesh(k.tarsus, at, fs.scale(s * 1.05), up, fwd);
        for (int m = 0; m < 5; m++) {
            double x = (m - 2) * s, w = m == 0 ? 1.25 : 0.95;
            Vec3 p = at.add(fwd.scale(1.5)).add(up.scale(-0.55)).add(fs.scale(x * 0.5)), q = at.add(fwd.scale(5.0 - 0.32 * Math.abs(m - 1))).add(up.scale(-1.0)).add(fs.scale(x * 0.9));
            bone(to, k.meta, p, q.subtract(p).scale(1 / GiantMesh.META_L), up, w, 1);
            double l = (m == 0 ? 1.7 : 1.4 - 0.1 * m);
            bone(to, k.phalanx, q, fwd.add(up.scale(0.1)).normalize().scale(l / GiantMesh.PHALANX_L), up, w * 0.95, 1);
            bone(to, k.claw, q.add(fwd.scale(l)).add(up.scale(0.1 * l)), fwd.subtract(up.scale(0.2)).normalize().scale(1.3 / GiantMesh.CLAW_L), up, w * 0.95, 1);
        }
    }

    /** The elbow of an arm from {@code sh} to {@code hand}, bent out and back. */
    static Vec3 elbow(Vec3 sh, Vec3 hand, Vec3 out, Vec3 f) { return SpiritGiantEntity.joint(sh, hand, SpiritGiantEntity.UPPER, SpiritGiantEntity.FORE, out.add(f.scale(-0.6)).add(0, -0.4, 0)); }
}
