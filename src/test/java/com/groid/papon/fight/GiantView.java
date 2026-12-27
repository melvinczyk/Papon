package com.groid.papon.fight;

import com.groid.papon.boss.SpiritGiantEntity;
import com.groid.papon.client.GiantBody;
import com.groid.papon.client.GiantMesh;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.Arrays;

/** El Gigante drawn without the game (tools/giant_view.sh): his own bones and skin (client/GiantMesh, GiantBody), lit as the game lights an entity, a person beside him for scale. Views: pose:yaw,pitch,dist[,x,y,z] */
public final class GiantView {
    static final int W = 960, H = 720;
    static final float[] Z = new float[W * H];
    static final int[] RGB = new int[W * H];
    static Vec3 eye, cf, cr, cu;
    static final double FOV = Math.tan(Math.toRadians(30));
    static final Vec3 L0 = new Vec3(0.2, 1, -0.7).normalize(), L1 = new Vec3(-0.2, 1, 0.7).normalize();

    public static void main(String[] a) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        try { net.minecraft.server.Bootstrap.bootStrap(); } catch (Throwable e) { /* Forge wants its launcher, last of all: what is needed is there by then */ }
        long t0 = System.currentTimeMillis();
        GiantMesh k = GiantMesh.get();
        System.out.println("made in " + (System.currentTimeMillis() - t0) + " ms, " + k.used + " tiles of " + (GiantMesh.ATLAS / GiantMesh.TILE) * (GiantMesh.ATLAS / GiantMesh.TILE));
        StringBuilder sizes = new StringBuilder();
        for (Field f : GiantMesh.class.getFields()) if (f.getType() == GiantMesh.Mesh.class) sizes.append(f.getName()).append(' ').append(((GiantMesh.Mesh) f.get(k)).size()).append("  ");
        System.out.println(sizes);
        new File("build/fight").mkdirs();
        for (int v = 1; v < a.length; v++) {
            String[] p = a[v].split(":"), n = p[1].split(",");
            double[] d = Arrays.stream(n).mapToDouble(Double::parseDouble).toArray();
            Vec3 at = d.length > 3 ? new Vec3(d[3], d[4], d[5]) : new Vec3(0, 16, 0);
            double y = Math.toRadians(d[0]), q = Math.toRadians(d[1]);
            // yaw 0: straight in front of him
            eye = at.add(Math.sin(y) * Math.cos(q) * d[2], Math.sin(q) * d[2], Math.cos(y) * Math.cos(q) * d[2]);
            cf = at.subtract(eye).normalize();
            cr = cf.cross(new Vec3(0, 1, 0)).normalize();
            cu = cr.cross(cf);
            Arrays.fill(Z, 1e9F);
            for (int i = 0; i < RGB.length; i++) RGB[i] = 0x2A2140 + (i / W) / 24 * 0x010101;
            ground();
            int[] count = {0};
            pose(p[0]).draw((m, o, x, yy, z) -> count[0] += mesh(k, m, o, x, yy, z));
            box(new Vec3(4, 0, 17), new Vec3(4.6, 1.8, 17.3), 0x3AA0A8);
            BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            im.setRGB(0, 0, W, H, RGB, 0, W);
            File out = new File(a[0] + "_" + v + ".png");
            ImageIO.write(im, "png", out);
            System.out.println(out + "  " + p[0] + "  faces drawn " + count[0]);
        }
    }

    static GiantBody pose(String name) {
        GiantBody b = new GiantBody();
        b.base = Vec3.ZERO;
        b.f = b.F = new Vec3(0, 0, 1);
        b.r = new Vec3(-1, 0, 0);
        b.U = new Vec3(0, 1, 0);
        b.pelvis = b.base;
        b.head = new Vec3(0, SpiritGiantEntity.HEAD_Y, SpiritGiantEntity.HEAD_FWD);
        b.t = 13;
        b.jaw = 8;
        double pitch = -0.2, yaw = 0;
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? 1 : -1;
            b.shoulder[i] = b.r.scale(s * SpiritGiantEntity.SHOULDER_OUT).add(0, SpiritGiantEntity.SHOULDER_Y, 0.6);
            b.hand[i] = b.r.scale(s * 12).add(0, 1.2, 12);
            b.crawl[i] = b.f;
        }
        switch (name) {
            case "slam" -> {
                b.a = SpiritGiantEntity.SLAM_BOTH;
                b.jaw = 32;
                for (int i = 0; i < 2; i++) b.hand[i] = b.head.add(b.r.scale((i == 0 ? 1 : -1) * 6)).add(0, 9, 1);
                pitch = 0.1;
            }
            case "clap" -> {
                b.a = SpiritGiantEntity.CLAP;
                b.act = 20;
                b.jaw = 30;
                b.lean = 1;
                for (int i = 0; i < 2; i++) b.hand[i] = b.r.scale((i == 0 ? 1 : -1) * 12).add(0, 4, 17);
            }
            case "apart" -> {
                b.a = SpiritGiantEntity.PIECES;
                b.act = 80;
                b.apart = 1;
                b.jaw = 30;
                b.head = new Vec3(3, SpiritGiantEntity.SKULL_LIES, 12);
                b.hand[0] = new Vec3(-10, 2.2, 14);
                b.hand[1] = new Vec3(12, 2.2, 8);
                pitch = 0;
            }
            case "reel" -> {
                b.a = SpiritGiantEntity.REEL;
                b.whole[1] = 0;
                b.grabHand = 1;
                b.jaw = 38;
                b.hand[1] = b.shoulder[1].add(6, 14, 5);
                pitch = 0.4;
            }
            // (looking as far as it can: to one side and down, and up)
            case "side" -> { yaw = 0.9; pitch = -0.5; }
            case "up" -> pitch = 0.55;
            case "down" -> pitch = -0.75;
            default -> {}
        }
        // SpiritGiantEntity.skullAxes, and its head turning on its neck
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        b.nx = b.r.scale(cy).subtract(b.f.scale(sy));
        b.ny = b.r.scale(-sp * sy).add(b.U.scale(cp)).subtract(b.f.scale(sp * cy));
        b.nz = b.r.scale(cp * sy).add(b.U.scale(sp)).add(b.f.scale(cp * cy));
        if (b.apart == 0) b.head = b.head.add(b.ny.subtract(b.U).scale(SpiritGiantEntity.NECK_UP)).add(b.nz.subtract(b.f).scale(SpiritGiantEntity.NECK_FWD));
        return b.settle();
    }

    static int mesh(GiantMesh k, GiantMesh.Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
        try {
            float[] pos = (float[]) POS.get(m), nrm = (float[]) NRM.get(m);
            int[] q = (int[]) QUADS.get(m), tile = (int[]) TILE.get(m);
            int n = 0;
            Vec3 xi = x.scale(1 / x.lengthSqr()), yi = y.scale(1 / y.lengthSqr()), zi = z.scale(1 / z.lengthSqr());
            for (int i = 0; i < q.length / 4; i++) {
                Vec3[] p = new Vec3[4];
                double[] l = new double[4];
                double facing = 0;
                for (int c = 0; c < 4; c++) {
                    int v = q[i * 4 + c] * 3;
                    p[c] = o.add(x.scale(pos[v])).add(y.scale(pos[v + 1])).add(z.scale(pos[v + 2]));
                    Vec3 no = xi.scale(nrm[v]).add(yi.scale(nrm[v + 1])).add(zi.scale(nrm[v + 2])).normalize();
                    l[c] = Math.min(1, 0.4 + 0.6 * (Math.max(0, no.dot(L0)) + Math.max(0, no.dot(L1))));
                    facing += no.dot(eye.subtract(p[c]));
                }
                if (facing > 0) n++;
                double[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                tri(p[0], p[1], p[2], uv[0], uv[1], uv[2], l[0], l[1], l[2], k.atlas, tile[i * 2], tile[i * 2 + 1], 0);
                tri(p[0], p[2], p[3], uv[0], uv[2], uv[3], l[0], l[2], l[3], k.atlas, tile[i * 2], tile[i * 2 + 1], 0);
            }
            return n;
        } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }

    static final Field POS = field("pos"), NRM = field("nrm"), QUADS = field("quads"), TILE = field("tile");

    static Field field(String n) {
        try {
            Field f = GiantMesh.Mesh.class.getDeclaredField(n);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) { throw new RuntimeException(e); }
    }

    static void ground() {
        for (int x = -40; x < 40; x += 2) for (int z = -30; z < 40; z += 2) {
            int c = ((x + z) / 2 & 1) == 0 ? 0x6A5A66 : 0x5E5060;
            Vec3 a = new Vec3(x, 0, z), b = new Vec3(x + 2, 0, z), d = new Vec3(x + 2, 0, z + 2), e = new Vec3(x, 0, z + 2);
            flat(a, b, d, e, c);
        }
    }

    static void box(Vec3 a, Vec3 b, int c) {
        flat(new Vec3(a.x, a.y, b.z), new Vec3(b.x, a.y, b.z), new Vec3(b.x, b.y, b.z), new Vec3(a.x, b.y, b.z), c);
        flat(new Vec3(a.x, a.y, a.z), new Vec3(b.x, a.y, a.z), new Vec3(b.x, b.y, a.z), new Vec3(a.x, b.y, a.z), c);
        flat(new Vec3(a.x, a.y, a.z), new Vec3(a.x, a.y, b.z), new Vec3(a.x, b.y, b.z), new Vec3(a.x, b.y, a.z), c);
        flat(new Vec3(b.x, a.y, a.z), new Vec3(b.x, a.y, b.z), new Vec3(b.x, b.y, b.z), new Vec3(b.x, b.y, a.z), c);
    }

    static final double[] O = {0, 0};

    static void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int col) {
        tri(a, b, c, O, O, O, 1, 1, 1, null, 0, 0, col);
        tri(a, c, d, O, O, O, 1, 1, 1, null, 0, 0, col);
    }

    static void tri(Vec3 a, Vec3 b, Vec3 c, double[] ta, double[] tb, double[] tc, double la, double lb, double lc, int[] tex, int tx, int ty, int col) {
        double[][] s = {to(a), to(b), to(c)};
        if (s[0] == null || s[1] == null || s[2] == null) return;
        double area = (s[1][0] - s[0][0]) * (s[2][1] - s[0][1]) - (s[1][1] - s[0][1]) * (s[2][0] - s[0][0]);
        if (Math.abs(area) < 1e-9) return;
        int x0 = (int) Math.max(0, Math.floor(Math.min(s[0][0], Math.min(s[1][0], s[2][0])))), x1 = (int) Math.min(W - 1, Math.ceil(Math.max(s[0][0], Math.max(s[1][0], s[2][0]))));
        int y0 = (int) Math.max(0, Math.floor(Math.min(s[0][1], Math.min(s[1][1], s[2][1])))), y1 = (int) Math.min(H - 1, Math.ceil(Math.max(s[0][1], Math.max(s[1][1], s[2][1]))));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            double px = x + 0.5, py = y + 0.5;
            double w0 = ((s[1][0] - px) * (s[2][1] - py) - (s[1][1] - py) * (s[2][0] - px)) / area, w1 = ((s[2][0] - px) * (s[0][1] - py) - (s[2][1] - py) * (s[0][0] - px)) / area, w2 = 1 - w0 - w1;
            if (w0 < 0 || w1 < 0 || w2 < 0) continue;
            double iz = w0 / s[0][2] + w1 / s[1][2] + w2 / s[2][2], z = 1 / iz;
            if (z >= Z[y * W + x]) continue;
            Z[y * W + x] = (float) z;
            double k0 = w0 / s[0][2] * z, k1 = w1 / s[1][2] * z, k2 = w2 / s[2][2] * z, l = la * k0 + lb * k1 + lc * k2;
            int c2 = col;
            if (tex != null) {
                int u = (int) Math.min(GiantMesh.TILE - 1, Math.max(0, (ta[0] * k0 + tb[0] * k1 + tc[0] * k2) * GiantMesh.TILE)), v = (int) Math.min(GiantMesh.TILE - 1, Math.max(0, (ta[1] * k0 + tb[1] * k1 + tc[1] * k2) * GiantMesh.TILE));
                c2 = tex[(ty + v) * GiantMesh.ATLAS + tx + u];
            }
            RGB[y * W + x] = (int) ((c2 >> 16 & 255) * l) << 16 | (int) ((c2 >> 8 & 255) * l) << 8 | (int) ((c2 & 255) * l);
        }
    }

    static double[] to(Vec3 p) {
        Vec3 d = p.subtract(eye);
        double z = d.dot(cf);
        if (z < 0.3) return null;
        return new double[]{W / 2.0 + d.dot(cr) / (z * FOV) * H / 2, H / 2.0 - d.dot(cu) / (z * FOV) * H / 2, z};
    }
}
