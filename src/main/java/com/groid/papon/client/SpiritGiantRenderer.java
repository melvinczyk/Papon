package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.SpiritGiantEntity;
import com.groid.papon.client.GiantMesh.Mesh;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * El Gigante (boss/SpiritGiantEntity) drawn: its bones (client/GiantMesh: every one a sculpted mesh with a painted skin) where client/GiantBody puts them, lit like everything else in the world
 * and full bright so the night cannot hide it; then the dead's light, added over it: a thin rim round its edges, its eyes, its heart, the rift it stands in and what drags at it.
 * What it is about to do is shown in the world and only there (2026-12-27, the user: "stop having the warnings on screen all the time"): its body, and marks on the floor.
 */
public class SpiritGiantRenderer extends EntityRenderer<SpiritGiantEntity> {
    static final ResourceLocation WHITE = PaponMod.id("textures/misc/white.png");
    private static final int[] CYAN = {60, 214, 255}, PINK = {255, 60, 170}, VIOLET = {200, 100, 255}, BLOOD = {255, 40, 80}, EMBER = {255, 110, 60};
    private static final int[] GHOST = {64, 30, 104}, GHOST_HAND = {84, 44, 132};
    private static final int FULL = LightTexture.FULL_BRIGHT;
    /** How long its eyes charge before they fire (20..26 ticks). */
    private static final float LASER_CHARGE = 24F;
    @Nullable private static ResourceLocation skin;

    public SpiritGiantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
        GiantMesh.begin();
    }

    /** Its painted skin, put on the card the first time it is wanted. */
    private static ResourceLocation skin() {
        if (skin == null) {
            GiantMesh k = GiantMesh.get();
            NativeImage im = new NativeImage(GiantMesh.ATLAS, GiantMesh.ATLAS, false);
            for (int y = 0; y < GiantMesh.ATLAS; y++) for (int x = 0; x < GiantMesh.ATLAS; x++) {
                int c = k.atlas[y * GiantMesh.ATLAS + x];
                im.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
            }
            skin = Minecraft.getInstance().getTextureManager().register("papon_gigante", new DynamicTexture(im));
        }
        return skin;
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritGiantEntity e) { return WHITE; }

    @Override
    public boolean shouldRender(SpiritGiantEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }

    /** One frame's frame of reference. */
    private static final class Frame {
        Vec3 origin, base, f, r, cam;
        float t, act, risen, glow;
        int a, fury;
        /** Measured from the pose it hangs in, not in the world: nothing to look up on the screen by (the ball of El Juego de Pelota was looked for at 0 0 0, and never drawn). */
        boolean loose;
        /** Its rim's colour: the dead's blue, burning hotter as it gets away from him. */
        int[] rim = CYAN;
        Matrix4f m;
        Matrix3f n;
    }

    @Override
    public void render(SpiritGiantEntity g, float yaw, float partial, PoseStack ps, MultiBufferSource given, int light) {
        MultiBufferSource buffers = com.groid.papon.finale.client.Quick.Source.fight(given);
        Frame fr = new Frame();
        fr.origin = g.getPosition(partial);
        fr.cam = entityRenderDispatcher.camera.getPosition();
        fr.base = g.base(partial);
        fr.f = g.forward(partial);
        fr.r = g.right(partial);
        fr.t = g.tickCount + partial;
        fr.act = g.actTime(partial);
        fr.a = g.act();
        fr.fury = g.fury();
        fr.risen = g.risen(partial);
        fr.glow = (0.55F + 0.45F * fr.risen) * (fr.fury >= 3 ? 1.25F + 0.2F * Mth.sin(fr.t * 0.9F) : 1F);
        if (fr.fury >= 3) fr.rim = new int[]{255, 84, 70};
        fr.m = ps.last().pose();
        fr.n = ps.last().normal();
        GiantBody body = GiantBody.of(g, partial);
        body.jaw = jaw(g, fr, partial);

        long began = System.nanoTime();
        body.draw(new Bone(buffers.getBuffer(RenderType.entityCutoutNoCull(skin())), fr));
        spirits(null, new Solid(buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), fr), fr, g, body, partial);

        VertexConsumer glow = buffers.getBuffer(PaponRenderTypes.glow());
        body.draw(new Rim(glow, fr, Math.min(1.3F, fr.glow) * 150));
        if (TIMED) {
            spent += System.nanoTime() - began;
            if (++frames % 200 == 0) {
                com.groid.papon.PaponMod.LOG.info("[moves] El Gigante's body: {} ms a frame to put together", String.format(java.util.Locale.ROOT, "%.2f", spent / 200 / 1e6));
                spent = 0;
            }
        }
        eyes(glow, fr, g, partial);
        // its heart: a marigold glow behind its breastbone, beating
        float beat = (float) Math.pow(Math.max(0, Mth.sin(fr.t * (fr.fury >= 3 ? 0.42F : 0.26F))), 6);
        if (body.apart < 0.5F) glow(glow, fr.m, body.heart.subtract(fr.origin), 2.6F + 1.1F * beat, 255, 150, 30, (int) ((90 + 90 * beat) * fr.glow));
        floorRing(glow, fr, g, partial);
        spirits(glow, null, fr, g, body, partial);
        for (int i = 0; i < 2; i++) {
            boolean swipe = fr.a == (i == 0 ? SpiritGiantEntity.SWIPE_L : SpiritGiantEntity.SWIPE_R);
            if (swipe && fr.act < SpiritGiantEntity.SWIPE_FROM + 2) swipeBand(glow, fr, g, i);
        }
        tells(glow, fr, g, partial);
        com.groid.papon.finale.client.Quick.Source.finish(buffers);
    }

    /** How wide its jaw is (degrees): breathing, working, wide as it roars and fires. */
    private static float jaw(SpiritGiantEntity g, Frame fr, float partial) {
        float t = fr.t, a = fr.act;
        return switch (fr.a) {
            case SpiritGiantEntity.CHARGE -> 6F + 18F * Math.min(1, a / LASER_CHARGE);
            case SpiritGiantEntity.LASER -> 28F + 4F * Mth.sin(t * 2.3F);
            case SpiritGiantEntity.ROAR -> a < 12 ? 6 + 30 * a / 12F : a < 40 ? 36F + 3F * Mth.sin(t * 3.1F) : 36 - 30 * Math.min(1, (a - 40) / 10F);
            case SpiritGiantEntity.SWIPE_L, SpiritGiantEntity.SWIPE_R, SpiritGiantEntity.RISE, SpiritGiantEntity.SLAM_BOTH -> 30F;
            case SpiritGiantEntity.GRAB -> a < SpiritGiantEntity.GRAB_CLOSE ? 22F + 10F * Mth.sin(t * 0.6F) : 34F + 4F * Mth.sin(t * 2.1F);
            case SpiritGiantEntity.LUNGE -> a < SpiritGiantEntity.LUNGE_GO ? 10F + 26F * a / SpiritGiantEntity.LUNGE_GO : 36F - 20F * Math.min(1, (a - SpiritGiantEntity.LUNGE_STOP) / 20F);
            // heeding him: a low growl through barely parted teeth
            case SpiritGiantEntity.HEED -> 9F + 5F * Mth.sin(t * 0.9F);
            // dragged under: roaring, gnashing, screaming as it goes
            case SpiritGiantEntity.SINK -> a < SpiritGiantEntity.DRAG_CLING ? 36F : a < SpiritGiantEntity.DRAG_TEAR_L ? 18F + 10F * Math.abs(Mth.sin(t * 0.7F)) : 38F + 3F * Mth.sin(t * 2.9F);
            case SpiritGiantEntity.CLAP -> a < SpiritGiantEntity.CLAP_GO ? 8F + 20F * a / SpiritGiantEntity.CLAP_GO : 34F;
            case SpiritGiantEntity.PIECES -> Mth.lerp(g.apart(partial), 24F, g.looseJaw(partial));
            case SpiritGiantEntity.STUCK -> 14F + 14F * Math.max(0, Mth.sin(t * 0.42F));
            case SpiritGiantEntity.REEL -> a < 50 ? 38F + 3F * Mth.sin(t * 3.1F) : 38F - 30F * Math.min(1, (a - 50) / 20F);
            default -> 6F + 4F * Mth.sin(t * 0.07F);
        };
    }

    /** Two burning lights deep in its sockets, blazing as it charges and fires. */
    private static void eyes(VertexConsumer vc, Frame fr, SpiritGiantEntity g, float partial) {
        float eye = fr.a == SpiritGiantEntity.CHARGE ? 0.5F + 0.6F * Math.min(1, fr.act / LASER_CHARGE) : fr.a == SpiritGiantEntity.LASER ? 1.35F
                : fr.a == SpiritGiantEntity.ROAR ? 1.0F : fr.a == SpiritGiantEntity.REEL ? 0.25F + 0.2F * Mth.sin(fr.t * 2.7F) : 0.5F + 0.1F * fr.fury;
        // La Mano's point-blank blast: its eyes swelling into two suns in front of you, then firing
        float charge = g.charge(partial);
        if (charge >= 0) eye = Math.max(eye, 0.6F + 1.3F * charge + (charge < 1 ? 0.15F * Mth.sin(fr.t * (1.5F + 2F * charge)) : 0));
        int[] c = fr.fury >= 3 ? new int[]{255, 120, 90} : new int[]{120, 240, 255};
        for (int s : new int[]{-1, 1}) {
            Vec3 at = g.eye(s, partial).subtract(fr.origin);
            glow(vc, fr.m, at, 1.2F + 1.7F * eye, c[0], c[1], c[2], (int) Math.min(255, 210 * eye * fr.glow));
            glow(vc, fr.m, at, 0.45F + 0.75F * eye, 255, 255, 255, (int) Math.min(255, 255 * eye));
        }
    }

    // ------------------------------------------------------------------ the bones

    /** Puts a bone's corners where they go (against the entity's place), and says which way round its faces are. */
    private static boolean set(Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
        float ox = (float) o.x, oy = (float) o.y, oz = (float) o.z, xx = (float) x.x, xy = (float) x.y, xz = (float) x.z, yx = (float) y.x, yy = (float) y.y, yz = (float) y.z, zx = (float) z.x, zy = (float) z.y, zz = (float) z.z;
        // (a normal goes by each axis over its length squared)
        float a = 1 / (float) x.lengthSqr(), b = 1 / (float) y.lengthSqr(), c = 1 / (float) z.lengthSqr();
        float[] p = m.pos, n = m.nrm, at = m.at, an = m.an;
        for (int i = 0; i < p.length; i += 3) {
            float px = p[i], py = p[i + 1], pz = p[i + 2], nx = n[i] * a, ny = n[i + 1] * b, nz = n[i + 2] * c;
            at[i] = ox + xx * px + yx * py + zx * pz;
            at[i + 1] = oy + xy * px + yy * py + zy * pz;
            at[i + 2] = oz + xz * px + yz * py + zz * pz;
            float qx = xx * nx + yx * ny + zx * nz, qy = xy * nx + yy * ny + zy * nz, qz = xz * nx + yz * ny + zz * nz, l = Mth.invSqrt(qx * qx + qy * qy + qz * qz);
            an[i] = qx * l;
            an[i + 1] = qy * l;
            an[i + 2] = qz * l;
        }
        return x.cross(y).dot(z) > 0;
    }

    /** Nowhere on the screen (most of it, with you at its feet). */
    private static boolean hidden(Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
        double r = m.reach * Math.sqrt(Math.max(x.lengthSqr(), Math.max(y.lengthSqr(), z.lengthSqr()))) + 0.1;
        double cx = o.x + x.x * m.mx + y.x * m.my + z.x * m.mz, cy = o.y + x.y * m.mx + y.y * m.my + z.y * m.mz, cz = o.z + x.z * m.mx + y.z * m.my + z.z * m.mz;
        return !net.minecraft.client.Minecraft.getInstance().levelRenderer.getFrustum().isVisible(new net.minecraft.world.phys.AABB(cx - r, cy - r, cz - r, cx + r, cy + r, cz + r));
    }

    /** (dev) What drawing it costs: nanoseconds, frames. */
    private static long spent, frames;
    private static final boolean TIMED = !System.getProperty("papon.autoshot", "").isEmpty();

    /** Whether the face is turned from whoever is looking (from {@code c}). */
    private static boolean away(float[] p, int a, int b, int c, int d, float cx, float cy, float cz, boolean right) {
        float ux = p[c] - p[a], uy = p[c + 1] - p[a + 1], uz = p[c + 2] - p[a + 2], vx = p[d] - p[b], vy = p[d + 1] - p[b + 1], vz = p[d + 2] - p[b + 2];
        float dot = (uy * vz - uz * vy) * (cx - p[a]) + (uz * vx - ux * vz) * (cy - p[a + 1]) + (ux * vy - uy * vx) * (cz - p[a + 2]);
        return right ? dot < 0 : dot > 0;
    }

    /** Against your very eyes: left out, or with a hand of it over you there is a sheet of bone and nothing else to be seen. */
    private static boolean close(float[] p, int a, float cx, float cy, float cz) {
        float x = p[a] - cx, y = p[a + 1] - cy, z = p[a + 2] - cz;
        return x * x + y * y + z * z < 0.8F;
    }

    /** As bone: its skin, the world's light. */
    private record Bone(VertexConsumer vc, Frame fr) implements GiantBody.Sink {
        private static final float S = 1F / GiantMesh.ATLAS, IN = 0.02F * S, T = GiantMesh.TILE * S;

        @Override
        public void mesh(Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
            if (!fr.loose && hidden(m, o, x, y, z)) return;
            boolean right = set(m, o.subtract(fr.origin), x, y, z);
            float cx = (float) (fr.cam.x - fr.origin.x), cy = (float) (fr.cam.y - fr.origin.y), cz = (float) (fr.cam.z - fr.origin.z);
            int[] q = m.quads;
            for (int i = 0, k = 0; i < q.length; i += 4, k += 2) {
                int a = q[i] * 3, b = q[i + 1] * 3, c = q[i + 2] * 3, d = q[i + 3] * 3;
                if (away(m.at, a, b, c, d, cx, cy, cz, right) || close(m.at, a, cx, cy, cz)) continue;
                float u = m.tile[k] * S, v = m.tile[k + 1] * S;
                put(m, a, u + IN, v + IN);
                put(m, b, u + T - IN, v + IN);
                put(m, c, u + T - IN, v + T - IN);
                put(m, d, u + IN, v + T - IN);
            }
        }

        private void put(Mesh m, int i, float u, float v) {
            float[] p = m.at, n = m.an;
            Matrix4f w = fr.m;
            Matrix3f r = fr.n;
            float x = p[i], y = p[i + 1], z = p[i + 2], nx = n[i], ny = n[i + 1], nz = n[i + 2];
            vc.vertex(w.m00() * x + w.m10() * y + w.m20() * z + w.m30(), w.m01() * x + w.m11() * y + w.m21() * z + w.m31(), w.m02() * x + w.m12() * y + w.m22() * z + w.m32(), 1, 1, 1, 1, u, v,
                    OverlayTexture.NO_OVERLAY, FULL, r.m00() * nx + r.m10() * ny + r.m20() * nz, r.m01() * nx + r.m11() * ny + r.m21() * nz, r.m02() * nx + r.m12() * ny + r.m22() * nz);
        }
    }

    /** The dead's light round its edges: brighter the more a face is turned from you, nothing where it faces you. */
    private record Rim(VertexConsumer vc, Frame fr, float most) implements GiantBody.Sink {
        @Override
        public void mesh(Mesh m, Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
            if (!fr.loose && hidden(m, o, x, y, z)) return;
            boolean right = set(m, o.subtract(fr.origin), x, y, z);
            float cx = (float) (fr.cam.x - fr.origin.x), cy = (float) (fr.cam.y - fr.origin.y), cz = (float) (fr.cam.z - fr.origin.z);
            int[] q = m.quads, al = new int[4];
            for (int i = 0; i < q.length; i += 4) {
                if (away(m.at, q[i] * 3, q[i + 1] * 3, q[i + 2] * 3, q[i + 3] * 3, cx, cy, cz, right) || close(m.at, q[i] * 3, cx, cy, cz)) continue;
                int top = 0;
                for (int k = 0; k < 4; k++) {
                    int v = q[i + k] * 3;
                    float dx = cx - m.at[v], dy = cy - m.at[v + 1], dz = cz - m.at[v + 2];
                    float e = 1 - Math.abs(dx * m.an[v] + dy * m.an[v + 1] + dz * m.an[v + 2]) * Mth.invSqrt(dx * dx + dy * dy + dz * dz);
                    al[k] = Math.min(255, (int) (most * e * e * e));
                    top = Math.max(top, al[k]);
                }
                if (top < 14) continue;
                for (int k = 0; k < 4; k++) {
                    int v = q[i + k] * 3;
                    vc.vertex(fr.m, m.at[v] + m.an[v] * 0.05F, m.at[v + 1] + m.an[v + 1] * 0.05F, m.at[v + 2] + m.an[v + 2] * 0.05F).color(fr.rim[0], fr.rim[1], fr.rim[2], al[k]).endVertex();
                }
            }
        }
    }

    /** One plain colour, lit: what is not bone (the dead's arms). */
    private record Solid(VertexConsumer vc, Frame fr) {
        void tube(Vec3 a, Vec3 b, float ra, float rb, int[] col, int sides) {
            Vec3 d = b.subtract(a);
            if (d.lengthSqr() < 1e-8) return;
            Vec3 dir = d.normalize(), s1 = dir.cross(Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), s2 = dir.cross(s1).normalize();
            for (int i = 0; i < sides; i++) {
                double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
                Vec3 n0 = s1.scale(Math.cos(a0)).add(s2.scale(Math.sin(a0))), n1 = s1.scale(Math.cos(a1)).add(s2.scale(Math.sin(a1)));
                v(a.add(n0.scale(ra)), n0, col);
                v(b.add(n0.scale(rb)), n0, col);
                v(b.add(n1.scale(rb)), n1, col);
                v(a.add(n1.scale(ra)), n1, col);
            }
        }

        private void v(Vec3 p, Vec3 n, int[] c) {
            vc.vertex(fr.m, (float) (p.x - fr.origin.x), (float) (p.y - fr.origin.y), (float) (p.z - fr.origin.z)).color(c[0], c[1], c[2], 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL)
                    .normal(fr.n, (float) n.x, (float) n.y, (float) n.z).endVertex();
        }
    }

    // ------------------------------------------------------------------ the tells

    /** What it is about to do, on the floor: a ring closing where a hand will come down, the lane it will tear along, the lines its eyes have picked. No pillars of light: they washed out all there was to see. */
    private static void tells(VertexConsumer vc, Frame fr, SpiritGiantEntity g, float partial) {
        switch (fr.a) {
            case SpiritGiantEntity.CHARGE -> laserTell(vc, fr, g, partial);
            case SpiritGiantEntity.SLAM_L, SpiritGiantEntity.SLAM_R -> mark(vc, fr, g.handMark(fr.a == SpiritGiantEntity.SLAM_L ? 0 : 1), 5.0F, fr.act / SpiritGiantEntity.SLAM_HIT, VIOLET);
            case SpiritGiantEntity.SLAM_BOTH -> { for (int i = 0; i < 2; i++) mark(vc, fr, g.handMark(i), 5.5F, fr.act / SpiritGiantEntity.SLAM2_HIT, VIOLET); }
            case SpiritGiantEntity.GRAB -> { if (!g.caught()) mark(vc, fr, g.handMark(g.grabHand()), 4.4F, fr.act / SpiritGiantEntity.GRAB_CLOSE, BLOOD); }
            case SpiritGiantEntity.STOMP -> mark(vc, fr, g.goingTo(), 5F, fr.act / SpiritGiantEntity.STOMP_HIT, VIOLET);
            case SpiritGiantEntity.LUNGE -> {
                Vec3 to = g.goingTo();
                if (fr.act < SpiritGiantEntity.LUNGE_STOP && to.lengthSqr() > 1) {
                    Vec3 b = g.base(partial), dir = to.subtract(b).multiply(1, 0, 1).normalize();
                    floorLine(vc, fr, b.add(dir.scale(3)), to.add(dir.scale(16)), 6F, 0.3F + 0.5F * Mth.clamp(fr.act / SpiritGiantEntity.LUNGE_GO, 0, 1), EMBER, fr.t);
                }
            }
            case SpiritGiantEntity.CLAP -> {
                if (fr.act < SpiritGiantEntity.CLAP_HIT) {
                    Vec3 mid = g.handMark(0), side = fr.r.scale(SpiritGiantEntity.CLAP_WIDE);
                    float k = 0.3F + 0.5F * Mth.clamp(fr.act / SpiritGiantEntity.CLAP_GO, 0, 1);
                    floorLine(vc, fr, mid.add(side), mid, (float) SpiritGiantEntity.CLAP_HALF, k, VIOLET, fr.t);
                    floorLine(vc, fr, mid.subtract(side), mid, (float) SpiritGiantEntity.CLAP_HALF, k, VIOLET, fr.t);
                }
            }
            default -> {}
        }
    }

    private static void mark(VertexConsumer vc, Frame fr, Vec3 at, float r, float k, int[] col) {
        if (k > 1.1F || at.lengthSqr() < 1) return;
        k = Mth.clamp(k, 0, 1);
        floorRing(vc, fr, at, r * (1.6F - 0.6F * k), 0.35F, 0.2F + 0.6F * k, col, fr.t);
    }

    /** The eyes charging: two suns swelling in its sockets, and a thin line from each to where its beam will land. */
    private static void laserTell(VertexConsumer vc, Frame fr, SpiritGiantEntity g, float partial) {
        float k = Mth.clamp(fr.act / LASER_CHARGE, 0, 1), flick = 0.75F + 0.25F * Mth.sin(fr.t * (1.2F + 3F * k));
        Vec3 aim = g.aim().subtract(fr.origin), cam = fr.cam.subtract(fr.origin);
        for (int s : new int[]{-1, 1}) {
            Vec3 eye = g.eye(s, partial).subtract(fr.origin);
            glow(vc, fr.m, eye, (1.5F + 3.4F * k * k) * flick, 150, 235, 255, (int) (110 + 120 * k));
            glow(vc, fr.m, eye, (0.8F + 1.6F * k) * flick, 255, 255, 255, (int) (150 + 95 * k));
            if (aim.distanceToSqr(eye) < 1) continue;
            ribbon(vc, fr.m, eye, aim, cam, 0.3F + 0.7F * k, 90, 220, 255, (int) (40 + 110 * k));
            ribbon(vc, fr.m, eye, aim, cam, 0.1F + 0.2F * k, 255, 255, 255, (int) (80 + 110 * k));
        }
        mark(vc, fr, g.aim(), 3.4F, k, CYAN);
    }

    /** A ring flat on the floor round {@code at}: radius r, band {@code width} wide, alpha by k (0..1), flickering. */
    private static void floorRing(VertexConsumer vc, Frame fr, Vec3 at, float r, float width, float k, int[] col, float t) {
        Vec3 c = at.subtract(fr.origin).add(0, 0.14, 0);
        int n = 36;
        int al = (int) (Math.min(1F, k) * (150 + 100 * (0.5F + 0.5F * Mth.sin(t * 1.3F))));
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3 i0 = c.add(Math.cos(a0) * (r - width), 0, Math.sin(a0) * (r - width)), o0 = c.add(Math.cos(a0) * (r + width), 0, Math.sin(a0) * (r + width));
            Vec3 i1 = c.add(Math.cos(a1) * (r - width), 0, Math.sin(a1) * (r - width)), o1 = c.add(Math.cos(a1) * (r + width), 0, Math.sin(a1) * (r + width));
            quad2c(vc, fr.m, i0, o0, o1, i1, col, al, al);
        }
        // and the filled disc inside it, faint
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3 p0 = c.add(Math.cos(a0) * r, 0, Math.sin(a0) * r), p1 = c.add(Math.cos(a1) * r, 0, Math.sin(a1) * r);
            quad2c(vc, fr.m, c, c, p1, p0, col, al / 3, al / 5);
        }
    }

    /** A strip down the floor from {@code a} to {@code b}, {@code half} either side of the line, chevrons running along it. */
    private static void floorLine(VertexConsumer vc, Frame fr, Vec3 a, Vec3 b, float half, float k, int[] col, float t) {
        Vec3 d = b.subtract(a).multiply(1, 0, 1);
        double len = d.length();
        if (len < 1) return;
        Vec3 dir = d.scale(1 / len), side = new Vec3(-dir.z, 0, dir.x).scale(half);
        Vec3 s = a.subtract(fr.origin).add(0, 0.13, 0);
        int segs = Math.max(2, (int) (len / 3));
        int al = (int) (Math.min(1F, k) * 120);
        for (int i = 0; i < segs; i++) {
            Vec3 p0 = s.add(dir.scale(len * i / segs)), p1 = s.add(dir.scale(len * (i + 1) / segs));
            // marching chevrons: every other segment lit, the lit ones sliding along
            boolean lit = ((i + (int) (t * 0.5F)) & 1) == 0;
            int a2 = lit ? al : al / 3;
            quad2c(vc, fr.m, p0.subtract(side), p0.add(side), p1.add(side), p1.subtract(side), col, a2, a2);
        }
        // its edges, hot
        int e = (int) (Math.min(1F, k) * 230);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 o = side.scale(sgn);
            quad2c(vc, fr.m, s.add(o), s.add(o.scale(1.06)), s.add(dir.scale(len)).add(o.scale(1.06)), s.add(dir.scale(len)).add(o), col, e, e);
        }
    }

    // ------------------------------------------------------------------ the light round it

    /** Where it comes up through the floor: cracks out from its waist and a glow, the dead's blue. */
    private static void floorRing(VertexConsumer vc, Frame fr, SpiritGiantEntity g, float partial) {
        float dug = g.dug(0);
        boolean drag = fr.a == SpiritGiantEntity.SINK;
        float shown = drag ? 1F : Math.max(fr.risen, dug);
        if (drag && fr.act > SpiritGiantEntity.DRAG_SHUT + 4) return;
        if (shown <= 0.01F) return;
        Vec3 c = fr.base.subtract(fr.origin).add(0, 0.08, 0);
        Vec3 f = fr.f, r = fr.r;
        // digging: the cracks run out from where it will come up before anything of it shows, flickering with the dead's light
        float flick = fr.a == SpiritGiantEntity.RISE && fr.act < SpiritGiantEntity.DIG_HEAVE ? 0.75F + 0.25F * Mth.sin(fr.t * 1.3F) : 1F;
        int al = (int) (110 * shown * fr.glow * flick);
        // (2026-10-06) the rift's clock: the ring burns down round from its front as its time runs out, the dead's blue going violet,
        // then red and pulsing in its last fifth; the part burnt out only embers. Dragged under, it blazes violet and closes.
        float left = g.portalLeft(partial);
        float shrink = drag ? 1F - Mth.clamp((fr.act - SpiritGiantEntity.DRAG_UNDER) / (float) (SpiritGiantEntity.DRAG_SHUT - SpiritGiantEntity.DRAG_UNDER), 0F, 1F) : 1F;
        int[] lit = ringColour(drag ? 0.3F : left, fr.t);
        if (drag) al = (int) (200 * shrink);
        int n = 48;
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            // round from straight ahead of it, the way a clock's hand goes
            double u = (i + 0.5) / n;
            boolean on = drag || left < 0 || u <= left;
            double s0 = Math.PI / 2 - a0, s1 = Math.PI / 2 - a1;
            Vec3 p0 = c.add(r.scale(Math.cos(s0) * 7.5 * shrink)).add(f.scale(Math.sin(s0) * 5.5 * shrink));
            Vec3 p1 = c.add(r.scale(Math.cos(s1) * 7.5 * shrink)).add(f.scale(Math.sin(s1) * 5.5 * shrink));
            Vec3 q0 = c.add(r.scale(Math.cos(s0) * 10.5 * shrink)).add(f.scale(Math.sin(s0) * 8 * shrink));
            Vec3 q1 = c.add(r.scale(Math.cos(s1) * 10.5 * shrink)).add(f.scale(Math.sin(s1) * 8 * shrink));
            if (on) quad2c(vc, fr.m, p0, p1, q1, q0, lit, al, 0);
            else quad2c(vc, fr.m, p0, p1, q1, q0, EMBER, (int) (al * 0.22F), 0);
            // the burning edge: a bright flare where the clock has burnt down to
            if (left >= 0 && !drag && Math.abs(u - left) < 0.5 / n + 1e-4) {
                Vec3 e = p0.lerp(q0, 0.5);
                glow(vc, fr.m, e, 2.2F + 0.4F * Mth.sin(fr.t * 0.8F), lit[0], lit[1], lit[2], 230);
            }
        }
        // the cracks: jagged lines out over the floor
        long seed = g.getId() * 31L;
        int reach = Math.max(1, Math.round(4 + 3 * dug));
        for (int k = 0; k < 12; k++) {
            double ang = Math.PI * 2 * k / 12 + ((seed >> k) & 7) * 0.05;
            Vec3 dir = r.scale(Math.cos(ang)).add(f.scale(Math.sin(ang)));
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            Vec3 p = c.add(dir.scale(6.5 * Math.max(0.3, dug)));
            for (int s = 0; s < reach; s++) {
                Vec3 q = p.add(dir.scale(2.2 + ((k * 7 + s * 3) % 5) * 0.4)).add(side.scale((((k + s) % 3) - 1) * 0.9));
                Vec3 w = side.scale(Math.max(0.05, 0.2 - s * 0.022));
                quad2(vc, fr.m, p.subtract(w), q.subtract(w.scale(0.6)), q.add(w.scale(0.6)), p.add(w), (int) (al * 1.6 * Math.max(0, 1 - s * 0.14)),
                        (int) (al * 1.6 * Math.max(0, 1 - (s + 1) * 0.14)));
                p = q;
            }
        }
    }

    /** The rift's colour by how much of its time is left: the dead's blue, violet, then a red pulsing faster. */
    private static int[] ringColour(float left, float t) {
        if (left < 0 || left > 0.5F) return CYAN;
        if (left > 0.2F) {
            float k = (0.5F - left) / 0.3F;
            return new int[]{(int) Mth.lerp(k, CYAN[0], 170), (int) Mth.lerp(k, CYAN[1], 80), (int) Mth.lerp(k, CYAN[2], 255)};
        }
        float pulse = 0.5F + 0.5F * Mth.sin(t * (0.5F + (0.2F - left) * 6F));
        return new int[]{(int) Mth.lerp(pulse, 170, 255), (int) Mth.lerp(pulse, 80, 40), (int) Mth.lerp(pulse, 255, 70)};
    }

    /** {@link #quad2} in a colour of its own. */
    private static void quad2c(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int[] col, int a0, int a1) {
        int[][] order = {{0, 1, 2, 3}, {3, 2, 1, 0}};
        Vec3[] p = {p0, p1, p2, p3};
        int[] al = {Math.min(255, a0), Math.min(255, a1), Math.min(255, a1), Math.min(255, a0)};
        for (int[] o : order) {
            for (int i : o) vc.vertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).color(col[0], col[1], col[2], al[i]).endVertex();
        }
    }

    /** As bone ({@code solid}: a dark violet body, so they read in daylight too) or as light ({@code vc}: the glow round it). */
    private static void spirits(@org.jetbrains.annotations.Nullable VertexConsumer vc, @org.jetbrains.annotations.Nullable Solid solid, Frame fr,
                                SpiritGiantEntity g, GiantBody sk, float partial) {
        float pull = g.pull(partial);
        if (pull <= 0.01F) return;
        boolean drag = fr.a == SpiritGiantEntity.SINK;
        int n = Math.round(14 * pull);
        Vec3 cam = fr.cam;
        for (int k = 0; k < n; k++) {
            // where it rises from on the ring, and what it takes hold of
            double a = Math.PI * 2 * ((k * 0.381966) % 1.0) + fr.t * 0.004 * (k % 2 == 0 ? 1 : -1);
            Vec3 root = fr.base.add(fr.r.scale(Math.cos(a) * 8.6)).add(fr.f.scale(Math.sin(a) * 6.4)).add(0, 0.1, 0);
            Vec3 grip = sk.walker ? switch (k % 5) {
                case 0 -> sk.ankle[0];
                case 1 -> sk.ankle[1];
                case 2 -> sk.knee[k / 5 % 2];
                case 3 -> sk.pelvis;
                default -> sk.hand[k / 5 % 2];
            } : switch (k % 5) {
                case 0 -> sk.hand[0];
                case 1 -> sk.hand[1];
                case 2 -> sk.shoulder[k / 5 % 2];
                case 3 -> sk.spine[4 + (k * 3) % 6];
                default -> sk.heart;
            };
            // reaching up: it grows out of the rift over a few ticks (dragging: at the seizure, each at its own moment)
            float reach = drag ? Mth.clamp((fr.act - (k % 4) * 2) / 7F, 0F, 1F) : 1F;
            if (reach <= 0) continue;
            Vec3 d = grip.subtract(root);
            Vec3 side = d.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1e-4 ? fr.r : side.normalize();
            int segs = 9;
            Vec3 prev = root;
            float wob = drag ? 0.9F : 0.5F;
            for (int s = 1; s <= segs; s++) {
                double u = s / (double) segs * reach;
                // bowed out and up, wavering like smoke
                Vec3 p = root.add(d.scale(u)).add(0, Math.sin(Math.PI * u) * 2.2, 0)
                        .add(side.scale(Math.sin(fr.t * 0.21 + k * 1.7 + u * 5) * wob * Math.sin(Math.PI * u)));
                float w = (float) (0.75 - 0.35 * u) * (drag ? 1.15F : 1F);
                int al = (int) ((drag ? 230 : 150) * Math.min(1, pull * 1.6) * (0.55 + 0.45 * u));
                if (solid != null) solid.tube(prev, p, w * 0.42F, w * 0.38F, GHOST, 6);
                if (vc != null) {
                    ribbon(vc, fr.m, prev.subtract(fr.origin), p.subtract(fr.origin), cam.subtract(fr.origin), w * 2.0F, 150, 70, 255, al);
                    ribbon(vc, fr.m, prev.subtract(fr.origin), p.subtract(fr.origin), cam.subtract(fr.origin), w * 0.6F, 220, 200, 255, al);
                }
                prev = p;
            }
            if (reach < 1) continue;
            // the hand: four fingers clutching round what it holds
            Vec3 fwd = d.normalize();
            Vec3 up2 = fwd.cross(side).normalize();
            for (int fgr = 0; fgr < 4; fgr++) {
                double fa = (fgr - 1.5) * 0.5;
                Vec3 base = grip.add(side.scale(Math.sin(fa) * 0.9)).subtract(fwd.scale(0.4));
                Vec3 tip = base.add(fwd.scale(1.3)).add(up2.scale(-0.9 - 0.2 * Mth.sin(fr.t * 0.3F + fgr))).add(side.scale(Math.sin(fa) * 0.6));
                if (solid != null) solid.tube(base, tip, 0.2F, 0.13F, GHOST_HAND, 5);
                if (vc != null) ribbon(vc, fr.m, base.subtract(fr.origin), tip.subtract(fr.origin), cam.subtract(fr.origin), 0.6F, 190, 140, 255, drag ? 230 : 150);
            }
        }
    }

    /** A soft band from a to b, {@code w} wide, turned to the camera: bright down its middle, fading to its edges. */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 cam, float w, int r, int g, int bl, int al) {
        Vec3 dir = b.subtract(a);
        Vec3 side = dir.cross(cam.subtract(a.add(b).scale(0.5)));
        if (side.lengthSqr() < 1e-8) return;
        side = side.normalize().scale(w / 2);
        for (int half = -1; half <= 1; half += 2) {
            Vec3 s = side.scale(half);
            Vec3[] p = {a, b, b.add(s), a.add(s)};
            int[] alpha = {al, al, 0, 0};
            for (int[] o : new int[][]{{0, 1, 2, 3}, {3, 2, 1, 0}}) {
                for (int i : o) vc.vertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).color(r, g, bl, Math.min(255, alpha[i])).endVertex();
            }
        }
    }

    private static void quad2(VertexConsumer vc, Matrix4f m, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int a0, int a1) {
        int[][] order = {{0, 1, 2, 3}, {3, 2, 1, 0}};
        Vec3[] p = {p0, p1, p2, p3};
        int[] al = {Math.min(255, a0), Math.min(255, a1), Math.min(255, a1), Math.min(255, a0)};
        for (int[] o : order) {
            for (int i : o) vc.vertex(m, (float) p[i].x, (float) p[i].y, (float) p[i].z).color(CYAN[0], CYAN[1], CYAN[2], al[i]).endVertex();
        }
    }

    /** The band a swipe will sweep: an arc on the floor round it, pulsing as it comes. */
    private static void swipeBand(VertexConsumer vc, Frame fr, SpiritGiantEntity g, int i) {
        double rad = g.swipeRadius();
        double a0 = SpiritGiantEntity.swipeAngle(i, 0), a1 = SpiritGiantEntity.swipeAngle(i, 99);
        float k = Mth.clamp(fr.act / SpiritGiantEntity.SWIPE_FROM, 0, 1);
        int al = (int) ((90 + 110 * (0.5F + 0.5F * Mth.sin(fr.t * 1.4F))) * (0.4F + 0.6F * k));
        Vec3 c = fr.base.subtract(fr.origin).add(0, 0.12, 0);
        Vec3 f = fr.f, r = fr.r;
        int n = 28;
        double[] rr = {rad - SpiritGiantEntity.SWIPE_HALF, rad + SpiritGiantEntity.SWIPE_HALF};
        for (int s = 0; s < n; s++) {
            double u0 = a0 + (a1 - a0) * s / n, u1 = a0 + (a1 - a0) * (s + 1) / n;
            Vec3 q0 = c.add(f.scale(Math.cos(u0) * rr[0])).add(r.scale(-Math.sin(u0) * rr[0]));
            Vec3 q1 = c.add(f.scale(Math.cos(u0) * rr[1])).add(r.scale(-Math.sin(u0) * rr[1]));
            Vec3 q2 = c.add(f.scale(Math.cos(u1) * rr[1])).add(r.scale(-Math.sin(u1) * rr[1]));
            Vec3 q3 = c.add(f.scale(Math.cos(u1) * rr[0])).add(r.scale(-Math.sin(u1) * rr[0]));
            int[] col = (s & 1) == 0 ? PINK : CYAN;
            for (Vec3[] w : new Vec3[][]{{q0, q1, q2, q3}, {q3, q2, q1, q0}}) {
                for (Vec3 p : w) vc.vertex(fr.m, (float) p.x, (float) p.y, (float) p.z).color(col[0], col[1], col[2], al / 2).endVertex();
            }
        }
    }

    /** A soft round light facing every way (two crossed discs and a flat one). */
    private static void glow(VertexConsumer vc, Matrix4f m, Vec3 c, float r, int cr, int cg, int cb, int a) {
        for (int plane = 0; plane < 3; plane++) {
            for (int i = 0; i < 12; i++) {
                double a0 = Math.PI * 2 * i / 12, a1 = Math.PI * 2 * (i + 1) / 12;
                Vec3 p0 = disc(c, plane, a0, r), p1 = disc(c, plane, a1, r);
                vc.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(cr, cg, cb, a).endVertex();
                vc.vertex(m, (float) p0.x, (float) p0.y, (float) p0.z).color(cr, cg, cb, 0).endVertex();
                vc.vertex(m, (float) p1.x, (float) p1.y, (float) p1.z).color(cr, cg, cb, 0).endVertex();
                vc.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(cr, cg, cb, a).endVertex();
            }
        }
    }

    private static Vec3 disc(Vec3 c, int plane, double a, float r) {
        double u = Math.cos(a) * r, v = Math.sin(a) * r;
        return switch (plane) {
            case 0 -> c.add(u, v, 0);
            case 1 -> c.add(0, v, u);
            default -> c.add(u, 0, v);
        };
    }


    // ------------------------------------------------------------------ its hand, elsewhere

    /** Its skull by itself, {@code sc} of its size, about where the pose is (El Juego de Pelota: client/MictlanRenderer). */
    static void drawSkull(PoseStack ps, MultiBufferSource buffers, float sc) {
        GiantMesh k = GiantMesh.get();
        Frame fr = new Frame();
        fr.origin = Vec3.ZERO;
        fr.loose = true;
        // (the eye, in the skull's own turning frame: what faces away is left out by it)
        org.joml.Vector3f eye = new Matrix4f(ps.last().pose()).invert().transformPosition(new org.joml.Vector3f());
        fr.cam = new Vec3(eye.x, eye.y, eye.z);
        fr.m = ps.last().pose();
        fr.n = ps.last().normal();
        Vec3 x = new Vec3(sc, 0, 0), y = new Vec3(0, sc, 0), z = new Vec3(0, 0, sc);
        Bone b = new Bone(buffers.getBuffer(RenderType.entityCutoutNoCull(skin())), fr);
        b.mesh(k.skull, Vec3.ZERO, x, y, z);
        b.mesh(k.jaw, Vec3.ZERO, x, y, z);
    }

    /**
     * La Mano outside the fight (the finale's Act II, finale/Road.hand): its forearm up out of the ground and its hand, the giant's own bones, scaled by {@code sc} (the fight's is 1.25).
     * {@code fwd}: where the fingers point (level), the back of the hand up; {@code curls}: each finger's curl from the index (the fight's: 0.15 reaching, 1.25 a fist); {@code thumbUp} 0..1.
     */
    public static void drawHand(PoseStack ps, MultiBufferSource buffers, Vec3 cam, Vec3 root, Vec3 wrist, Vec3 fwd, float sc, float[] curls, float splay, float thumbUp, int shell) {
        Frame fr = new Frame();
        fr.origin = fr.cam = cam;
        fr.m = ps.last().pose();
        fr.n = ps.last().normal();
        handShapes(new Bone(buffers.getBuffer(RenderType.entityCutoutNoCull(skin())), fr), root, wrist, fwd, sc, curls, splay, thumbUp);
        if (shell > 0) handShapes(new Rim(buffers.getBuffer(PaponRenderTypes.glow()), fr, shell * 4), root, wrist, fwd, sc, curls, splay, thumbUp);
    }

    private static void handShapes(GiantBody.Sink to, Vec3 root, Vec3 wrist, Vec3 fwd, float sc, float[] curls, float splay, float thumbUp) {
        Vec3 along = wrist.subtract(root), y = along.normalize(), f = new Vec3(fwd.x, 0, fwd.z).normalize(), up = new Vec3(0, 1, 0);
        Vec3 z = up.subtract(y.scale(y.y));
        z = z.lengthSqr() < 1e-3 ? f.scale(-1) : z.normalize();
        to.mesh(GiantMesh.get().forearm, root, y.cross(z).scale(-0.84 * sc), along.scale(1 / GiantMesh.FOREARM_L), z.scale(0.84 * sc));
        new GiantBody.Hand(wrist, f, up, -1, sc).draw(to, GiantMesh.get(), splay, curls, new double[4], thumbUp);
    }
}
