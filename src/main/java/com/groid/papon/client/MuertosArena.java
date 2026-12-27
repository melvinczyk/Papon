package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Fiesta;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

/**
 * The Final Guardian's grand moves on the floor of his arena (the same sums as the server: boss/Fiesta), all light:
 *
 *   La Pista de los Muertos   every tile of the floor lit in the fiesta's colours, pulsing on the beat; a measure's tiles
 *                             flashing in its colour with a white rim, then columns of spirit fire up out of them
 *   El Camino de Cempasúchil  the ectoplasm flooding the floor, rippling; the path of marigolds blooming across it, its
 *                             start wilting brown
 *   El Castillo               the sparks its wheels throw off, dropping to the floor and spinning out across it, each a
 *                             star with a tail (the tower itself is a prop: PropRenderer.drawCastillo)
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MuertosArena {
    private MuertosArena() {}

    private static final net.minecraft.client.renderer.RenderType WHITE_SOLID = net.minecraft.client.renderer.RenderType.entityCutoutNoCull(SpiritGiantRenderer.WHITE);
    private static final net.minecraft.client.renderer.RenderType TILES = net.minecraft.client.renderer.RenderType.entityCutoutNoCull(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
    private static final BufferBuilder SOLID = new BufferBuilder(1 << 18);

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        PaponBossEntity b = MuertosSky.boss();
        if (b == null) return;
        BossState s = b.getBossState();
        if (s != BossState.P4_PISTA && s != BossState.P4_CEMPASUCHIL && (s != BossState.P4_JUICIO || b.ticksInState() < s.duration - PaponBossEntity.JUICIO_BLAST - PaponBossEntity.JUICIO_RISES)) return;
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // (what is solid goes in a buffer of its own: both are written at once)
        BufferBuilder own = SOLID;
        own.begin(WHITE_SOLID.mode(), WHITE_SOLID.format());
        VertexConsumer white = own;
        VertexConsumer vc = buffers.getBuffer(PaponRenderTypes.glow());
        Matrix4f m = pose.last().pose();
        float t = b.ticksInState() + partial;
        Vec3 c = b.fightCenter();
        double floor = b.fieldFloor();
        double a = b.fieldA(), bb = b.fieldB();
        switch (s) {
            case P4_PISTA -> pista(vc, m, b, t, c, floor, a, bb);
            case P4_CEMPASUCHIL -> camino(vc, white, pose.last().normal(), m, b, t, c, floor, a, bb);
            case P4_JUICIO -> cerco(vc, m, t - s.duration + PaponBossEntity.JUICIO_BLAST, c, floor, a, bb);
            default -> {}
        }
        // (the solid first, so that the light lies over it)
        WHITE_SOLID.end(own, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        if (!tiles.isEmpty()) {
            own.begin(TILES.mode(), TILES.format());
            talavera(own, m, pose.last().normal());
            TILES.end(own, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        }
        buffers.endBatch(PaponRenderTypes.glow());
        pose.popPose();
    }

    // ------------------------------------------------------------------ La Pista de los Muertos

    private static final java.util.List<double[]> tiles = new java.util.ArrayList<>();
    private static final String[] TALAVERA = {"orange", "magenta", "cyan", "purple", "lime", "yellow"};

    /** The dance floor's tiles, solid: glazed, two blocks to a figure, on their stone. */
    private static void talavera(VertexConsumer v, org.joml.Matrix4f m, org.joml.Matrix3f n) {
        var atlas = Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
        var stone = atlas.apply(new net.minecraft.resources.ResourceLocation("block/terracotta"));
        var glaze = new net.minecraft.client.renderer.texture.TextureAtlasSprite[6];
        for (int i = 0; i < 6; i++) glaze[i] = atlas.apply(new net.minecraft.resources.ResourceLocation("block/" + TALAVERA[i] + "_glazed_terracotta"));
        for (double[] q : tiles) {
            float h = (float) q[3], x0 = (float) q[0] - h, z0 = (float) q[2] - h, y = (float) q[1], s = h * 2 / 3;
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
                // (the figure turned from piece to piece, as they are laid)
                int turn = (i & 1) + 2 * (j & 1);
                float[][] c = {{x0 + i * s, z0 + j * s}, {x0 + i * s, z0 + (j + 1) * s}, {x0 + (i + 1) * s, z0 + (j + 1) * s}, {x0 + (i + 1) * s, z0 + j * s}};
                for (int k = 0; k < 4; k++) corner(v, m, n, c[k][0], y, c[k][1], glaze[(int) q[4]], k + turn, 0, 1, 0, 200);
            }
            for (int f = 0; f < 4; f++) {
                float x1 = x0 + 2 * h, z1 = z0 + 2 * h, low = y - 3.4F;
                float[][] c = f == 0 ? new float[][]{{x0, z0}, {x1, z0}} : f == 1 ? new float[][]{{x1, z0}, {x1, z1}} : f == 2 ? new float[][]{{x1, z1}, {x0, z1}} : new float[][]{{x0, z1}, {x0, z0}};
                float nx = f == 1 ? 1 : f == 3 ? -1 : 0, nz = f == 0 ? -1 : f == 2 ? 1 : 0;
                corner(v, m, n, c[0][0], y, c[0][1], stone, 0, nx, 0, nz, 170);
                corner(v, m, n, c[0][0], low, c[0][1], stone, 1, nx, 0, nz, 90);
                corner(v, m, n, c[1][0], low, c[1][1], stone, 2, nx, 0, nz, 90);
                corner(v, m, n, c[1][0], y, c[1][1], stone, 3, nx, 0, nz, 170);
            }
        }
        tiles.clear();
    }

    private static void corner(VertexConsumer v, org.joml.Matrix4f m, org.joml.Matrix3f n, float x, float y, float z, net.minecraft.client.renderer.texture.TextureAtlasSprite s, int k, float nx, float ny, float nz, int shade) {
        k &= 3;
        v.vertex(m, x, y, z).color(shade, shade, shade, 255).uv(k < 2 ? s.getU0() : s.getU1(), k == 0 || k == 3 ? s.getV0() : s.getV1()).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).normal(n, nx, ny, nz).endVertex();
    }

    private static void pista(VertexConsumer vc, Matrix4f m, PaponBossEntity b, float t, Vec3 c, double floor, double a, double bb) {
        int seed = b.p4Seed();
        float on = Mth.clamp((t - Fiesta.PISTA_LEAD + 12) / 12F, 0, 1);
        double last = Fiesta.eruptBeat(Fiesta.PISTA_MEASURES - 1);
        float end = Fiesta.pistaBeat(last) + 22;
        on *= Mth.clamp((end - t) / 10F, 0, 1);
        if (on <= 0) return;
        double beatK = (t - Fiesta.PISTA_LEAD) / Fiesta.BEAT;
        int beat = (int) Math.floor(beatK);
        float pulse = beatK < 0 ? 0 : (float) Math.exp(-(beatK - beat) * 4.0);
        // which measure is warning now, which erupting
        int warnM = -1, eruptM = -1;
        float eruptAge = 0;
        for (int mm = 0; mm < Fiesta.PISTA_MEASURES; mm++) {
            int w = Fiesta.pistaBeat(Fiesta.warnBeat(mm)), e = Fiesta.pistaBeat(Fiesta.eruptBeat(mm));
            if (t >= w && t < e) warnM = mm;
            if (t >= e && t < e + Fiesta.ERUPT_TICKS + 8) {
                eruptM = mm;
                eruptAge = t - e;
            }
        }
        double h = Fiesta.TILE * 0.47;
        int n = (int) Math.ceil(Math.max(a, bb) / Fiesta.TILE) + 1;
        double y = floor + 0.07;
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                if (!Fiesta.tile(i, j, a, bb)) continue;
                double x = c.x + i * Fiesta.TILE, z = c.z + j * Fiesta.TILE;
                int which = Math.floorMod(i * 2 + j * 3, 6), base = Fiesta.colour(which);
                double lift = -0.12 + 0.2 * on;
                int al = (int) ((34 + 46 * pulse) * on);
                boolean warn = warnM >= 0 && Fiesta.pistaLit(seed, warnM, i, j);
                boolean fire = eruptM >= 0 && Fiesta.pistaLit(seed, eruptM, i, j);
                int col = base;
                if (warn) {
                    col = Fiesta.pistaColour(seed, warnM);
                    float flick = 0.6F + 0.4F * Mth.sin(t * 1.6F);
                    lift += 0.07 * Math.sin(t * 2.9 + i * 5 + j * 3);
                    al = (int) ((130 + 100 * flick) * on);
                    // a white rim round it
                    rim(vc, m, x, y + 0.01, z, h, 0xFFFFFF, (int) (200 * on));
                }
                if (fire) {
                    col = Fiesta.pistaColour(seed, eruptM);
                    al = (int) (255 * on);
                    float k = eruptAge < Fiesta.ERUPT_TICKS ? 1 : 1 - (eruptAge - Fiesta.ERUPT_TICKS) / 8F;
                    float rise = Math.min(1, eruptAge / 3F);
                    lift += 1.55 * (eruptAge < 3 ? 1 - Mth.square(1 - eruptAge / 3) : eruptAge < 5 ? 1 : Math.max(0, 1 - Mth.square((eruptAge - 5) / 6)));
                    pillar(vc, m, x, floor, z, h * 1.05, 6.5 * rise, col, (int) (210 * k * on), t + i * 7 + j * 3);
                }
                floorQuad(vc, m, x, floor + lift + 0.02, z, h, col, warn ? al : al / 2);
                tiles.add(new double[]{x, floor + lift, z, h, which});
            }
        }
    }

    // ------------------------------------------------------------------ El Camino de Cempasúchil

    private static void camino(VertexConsumer vc, VertexConsumer solid, org.joml.Matrix3f n, Matrix4f m, PaponBossEntity b, float t, Vec3 c, double floor, double a, double bb) {
        double[][] path = Fiesta.camino(b.p4Seed(), a, bb);
        float flood = Fiesta.flood(t);
        // the flood: the ectoplasm welling up and rippling across the floor
        if (flood > 0) {
            double cell = 3;
            double y = floor + 0.08 + 0.12 * flood;
            int nx = (int) Math.ceil(a / cell), nz = (int) Math.ceil(bb / cell);
            for (int i = -nx; i < nx; i++) {
                for (int j = -nz; j < nz; j++) {
                    double x0 = i * cell, z0 = j * cell;
                    if (!Fiesta.onSand(x0 + cell / 2, z0 + cell / 2, a, bb, 0.5)) continue;
                    float rip = 0.55F + 0.45F * Mth.sin((float) (x0 * 0.35 + z0 * 0.27) + t * 0.18F) * Mth.sin((float) (z0 * 0.31 - x0 * 0.12) - t * 0.13F);
                    int al = (int) (165 * flood * rip);
                    quadXZ(vc, m, c.x + x0, y, c.z + z0, c.x + x0 + cell, c.z + z0 + cell, 50, 255, 190, al);
                }
            }
        }
        // the road: its earth, and the flowers on it; what has wilted, brown and sinking; what is gone, gone
        int[] gaps = Fiesta.caminoGaps(b.p4Seed(), path.length);
        double w = Fiesta.CAMINO_WIDTH, y = floor + 0.3;
        for (int i = 0; i < path.length - 1; i++) {
            if (i > Fiesta.bloomed(t, path.length)) break;
            boolean there = Fiesta.blooms(gaps, i + 0.5, Math.max(t, Fiesta.CAMINO_BLOOM));
            double dead = Fiesta.wilted(t) - i;
            if (!there && (dead <= 0 || dead > 8)) continue;
            double[] p = path[i], q = path[i + 1];
            double dx = q[0] - p[0], dz = q[1] - p[1], len = Math.max(1e-6, Math.hypot(dx, dz)), nx = -dz / len * w, nz = dx / len * w, sink = dead > 0 ? dead * 0.09 : 0;
            int[] earth = dead > 0 ? BROWN : i % 2 == 0 ? EARTH : EARTH2;
            Shapes.quad(solid, m, n, new Vec3(c.x + p[0] - nx, y - sink, c.z + p[1] - nz), new Vec3(c.x + p[0] + nx, y - sink, c.z + p[1] + nz), new Vec3(c.x + q[0] + nx, y - sink, c.z + q[1] + nz),
                    new Vec3(c.x + q[0] - nx, y - sink, c.z + q[1] - nz), earth, 0xF000F0);
            float up = Mth.clamp((t - i / (float) path.length * Fiesta.CAMINO_BLOOM) / 9F, 0, 1);
            for (int k = 0; k < 5; k++) {
                long s = (i * 73856093L) ^ (k * 19349663L);
                double off = ((s >>> 3 & 255) / 255.0 * 2 - 1) * 0.92, on = (s >>> 11 & 255) / 255.0;
                // (each a little over the one beside it: all in one plane, their petals flickered through one another)
                Vec3 at = new Vec3(c.x + p[0] + dx * on + nx * off, y - sink + (i % 3 * 5 + k) * 0.013, c.z + p[1] + dz * on + nz * off);
                flower(solid, m, n, at, (0.3F + 0.16F * (s >>> 19 & 3)) * up, dead > 0 ? BROWN : (s >>> 21 & 3) == 0 ? YELLOW : ORANGE, (s & 7) + 0.1F * Mth.sin(t * 0.12F + i));
            }
            // its light along both sides
            if (dead <= 0) for (int sd = -1; sd <= 1; sd += 2) quad(vc, m, c.x + p[0] + nx * sd, y, c.z + p[1] + nz * sd, c.x + q[0] + nx * sd, y, c.z + q[1] + nz * sd,
                    c.x + q[0] + nx * sd * 1.35, y - 0.1, c.z + q[1] + nz * sd * 1.35, c.x + p[0] + nx * sd * 1.35, y - 0.1, c.z + p[1] + nz * sd * 1.35, 255, 170, 40, 110);
        }
        // the dead, reaching for whoever is on it
        if (flood > 0) for (int i = 3; i < path.length - 2; i += 2) for (int sd = -1; sd <= 1; sd += 2) {
            double[] p = path[i], q = path[i + 1];
            double dx = q[0] - p[0], dz = q[1] - p[1], len = Math.max(1e-6, Math.hypot(dx, dz)), out = w + 0.9 + (i * 37 % 10) * 0.16;
            Vec3 in = new Vec3(dz / len * sd, 0, -dx / len * sd), at = new Vec3(c.x + p[0] - in.x * out, floor - 0.4, c.z + p[1] - in.z * out);
            arm(solid, m, n, at, in, flood * (0.8F + 0.2F * Mth.sin(t * 0.1F + i * 2.1F)), t * 0.16F + i * 1.7F);
        }
    }

    private static final int[] EARTH = {92, 48, 22}, EARTH2 = {78, 40, 20}, BROWN = {70, 52, 38}, ORANGE = {255, 138, 22}, YELLOW = {255, 206, 54}, BONE = {232, 222, 196};

    /** A marigold: two squares of petals across one another and its heart. */
    private static void flower(VertexConsumer v, Matrix4f m, org.joml.Matrix3f n, Vec3 at, float r, int[] col, float turn) {
        if (r < 0.03F) return;
        for (int k = 0; k < 3; k++) {
            float s = r * (1 - k * 0.27F), y = 0.06F + k * r * 0.32F, a = turn + k * 0.8F;
            Vec3[] c = new Vec3[4];
            for (int i = 0; i < 4; i++) c[i] = at.add(Mth.cos(a + i * Mth.HALF_PI) * s, y, Mth.sin(a + i * Mth.HALF_PI) * s);
            int[] l = {Math.min(255, col[0] + k * 6), Math.min(255, col[1] + k * 22), Math.min(255, col[2] + k * 14)};
            Shapes.quad(v, m, n, c[3], c[2], c[1], c[0], l, 0xF000F0);
        }
    }

    // ------------------------------------------------------------------ El Juicio Final: the fire and the arches

    /** The wall of fire: up out of the foot of the stands, then in over the whole floor ({@code k}: ticks from when it goes). */
    private static void cerco(VertexConsumer vc, Matrix4f m, float k, Vec3 c, double floor, double a, double b) {
        if (k > PaponBossEntity.JUICIO_SHUTS + 1) return;
        float up = Mth.clamp((k + PaponBossEntity.JUICIO_RISES) / PaponBossEntity.JUICIO_RISES, 0, 1), in = (float) Math.max(0.01, 1 - Math.max(0, k) / PaponBossEntity.JUICIO_SHUTS);
        int n = 96;
        // (three sheets one behind another, each flickering its own way, hot at the foot)
        for (int l = 0; l < 3; l++) {
            double ra = (a - 0.6 + l * 1.3) * in, rb = (b - 0.6 + l * 1.3) * in;
            for (int i = 0; i < n; i++) {
                double t0 = Math.PI * 2 * i / n, t1 = Math.PI * 2 * (i + 1) / n;
                double x0 = c.x + Math.cos(t0) * ra, z0 = c.z + Math.sin(t0) * rb, x1 = c.x + Math.cos(t1) * ra, z1 = c.z + Math.sin(t1) * rb;
                double h0 = tongue(i, l, k) * up, h1 = tongue((i + 1) % n, l, k) * up;
                fire(vc, m, x0, z0, x1, z1, floor, h0 * 0.35, h1 * 0.35, 0, 0, 255, 190, 70, (int) (170 * up), 255, 90, 30, (int) (120 * up));
                fire(vc, m, x0, z0, x1, z1, floor, h0, h1, h0 * 0.35, h1 * 0.35, 255, 90, 30, (int) (120 * up), 170, 10, 40, 0);
            }
        }
    }

    private static double tongue(int i, int l, float k) { return 11 + 3.4 * Math.sin(i * 1.9 + l * 2 + k * 0.45) + 2.4 * Math.sin(i * 0.72 - k * 0.31 + l); }

    /** A piece of a sheet of fire from y0 up to y1, both sides of it. */
    private static void fire(VertexConsumer vc, Matrix4f m, double x0, double z0, double x1, double z1, double y, double top0, double top1, double low0, double low1,
                             int r, int g, int b, int al, int r2, int g2, int b2, int al2) {
        for (int s = 0; s < 2; s++) {
            double ax = s == 0 ? x0 : x1, az = s == 0 ? z0 : z1, bx = s == 0 ? x1 : x0, bz = s == 0 ? z1 : z0;
            double at = s == 0 ? top0 : top1, bt = s == 0 ? top1 : top0, al0 = s == 0 ? low0 : low1, bl0 = s == 0 ? low1 : low0;
            vc.vertex(m, (float) ax, (float) (y + al0), (float) az).color(r, g, b, al).endVertex();
            vc.vertex(m, (float) bx, (float) (y + bl0), (float) bz).color(r, g, b, al).endVertex();
            vc.vertex(m, (float) bx, (float) (y + bt), (float) bz).color(r2, g2, b2, al2).endVertex();
            vc.vertex(m, (float) ax, (float) (y + at), (float) az).color(r2, g2, b2, al2).endVertex();
        }
    }

    /** A shelter of marigolds: a ring of them on the floor and two hoops crossed over it, grown from the feet up. */
    static void arco(com.groid.papon.boss.BossProp p, PoseStack pose, MultiBufferSource buffers, float age) {
        VertexConsumer v = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(PropRenderer.WHITE));
        Matrix4f m = pose.last().pose();
        org.joml.Matrix3f n = pose.last().normal();
        float grown = Mth.clamp(age / 16F, 0, 1);
        double r = PaponBossEntity.JUICIO_ARCH + 0.3;
        for (int h = 0; h < 2; h++) {
            double yaw = Math.PI / 4 + h * Math.PI / 2;
            Vec3 dir = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)), was = null;
            for (int i = 0; i <= 24; i++) {
                double u = Math.PI * i / 24;
                // (both feet first, the top last)
                float here = Mth.clamp(grown * 2.2F - (float) Math.sin(u) * 1.2F, 0, 1);
                Vec3 at = dir.scale(Math.cos(u) * r).add(0, Math.sin(u) * 4.6, 0);
                if (was != null && here > 0) Shapes.tube(v, m, n, was, at, 0.17F, 0.17F, BROWN, 5, 0xF000F0);
                flower(v, m, n, at, 0.72F * here, i % 3 == 0 ? YELLOW : ORANGE, i * 1.3F);
                was = at;
            }
        }
        for (int i = 0; i < 22; i++) {
            double u = Math.PI * 2 * i / 22;
            flower(v, m, n, new Vec3(Math.cos(u) * r, 0, Math.sin(u) * r), 0.62F * grown, i % 3 == 0 ? YELLOW : ORANGE, i);
        }
        // its light, high enough to be seen from across the bowl
        VertexConsumer glow = buffers.getBuffer(PaponRenderTypes.glow());
        for (int i = 0; i < 24; i++) {
            double t0 = Math.PI * 2 * i / 24, t1 = Math.PI * 2 * (i + 1) / 24;
            fire(glow, m, Math.cos(t0) * r, Math.sin(t0) * r, Math.cos(t1) * r, Math.sin(t1) * r, 0, 16 * grown, 16 * grown, 0, 0, 255, 170, 40, (int) (80 * grown), 255, 200, 80, 0);
        }
    }

    /** An arm of bone out of the flood, its hand open, swaying in over the road. */
    private static void arm(VertexConsumer v, Matrix4f m, org.joml.Matrix3f n, Vec3 at, Vec3 in, float up, float sway) {
        Vec3 side = new Vec3(-in.z, 0, in.x).scale(0.35 * Math.sin(sway)), elbow = at.add(in.scale(0.15)).add(side).add(0, 1.3 * up, 0), wrist = elbow.add(in.scale(0.75 + 0.2 * Math.sin(sway * 1.3))).add(side).add(0, 1.1 * up, 0);
        Shapes.tube(v, m, n, at, elbow, 0.13F, 0.1F, BONE, 5, 0xF000F0);
        Shapes.ball(v, m, n, elbow, 0.15F, BONE, 0xF000F0);
        Shapes.tube(v, m, n, elbow, wrist, 0.1F, 0.09F, BONE, 5, 0xF000F0);
        Vec3 dir = in.add(0, 0.5, 0).normalize(), across = new Vec3(-in.z, 0, in.x);
        for (int f = 0; f < 4; f++) {
            Vec3 k = wrist.add(dir.scale(0.25)).add(across.scale((f - 1.5) * 0.12)), tip = k.add(dir.scale(0.2)).add(in.scale(0.2)).add(0, -0.22 - 0.1 * Math.sin(sway * 2 + f), 0);
            Shapes.tube(v, m, n, wrist, k, 0.05F, 0.05F, BONE, 4, 0xF000F0);
            Shapes.tube(v, m, n, k, tip, 0.05F, 0.03F, BONE, 4, 0xF000F0);
        }
    }

    // ------------------------------------------------------------------ drawing helpers (additive)

    private static void floorQuad(VertexConsumer vc, Matrix4f m, double x, double y, double z, double h, int col, int al) {
        quadXZ(vc, m, x - h, y, z - h, x + h, z + h, col >> 16 & 255, col >> 8 & 255, col & 255, al);
    }

    private static void quadXZ(VertexConsumer vc, Matrix4f m, double x0, double y, double z0, double x1, double z1, int r, int g, int b, int al) {
        if (al <= 0) return;
        quad(vc, m, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, r, g, b, al);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2,
                             double z2, double x3, double y3, double z3, int r, int g, int b, int al) {
        // both windings: the render type culls back faces
        vc.vertex(m, (float) x0, (float) y0, (float) z0).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x1, (float) y1, (float) z1).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x2, (float) y2, (float) z2).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x3, (float) y3, (float) z3).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x3, (float) y3, (float) z3).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x2, (float) y2, (float) z2).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x1, (float) y1, (float) z1).color(r, g, b, al).endVertex();
        vc.vertex(m, (float) x0, (float) y0, (float) z0).color(r, g, b, al).endVertex();
    }

    private static void rim(VertexConsumer vc, Matrix4f m, double x, double y, double z, double h, int col, int al) {
        double w = 0.22;
        int r = col >> 16 & 255, g = col >> 8 & 255, b = col & 255;
        quadXZ(vc, m, x - h, y, z - h, x + h, z - h + w, r, g, b, al);
        quadXZ(vc, m, x - h, y, z + h - w, x + h, z + h, r, g, b, al);
        quadXZ(vc, m, x - h, y, z - h, x - h + w, z + h, r, g, b, al);
        quadXZ(vc, m, x + h - w, y, z - h, x + h, z + h, r, g, b, al);
    }

    /** A column of spirit fire over a tile: crossed sheets, bright at the foot, fading up, flickering. */
    private static void pillar(VertexConsumer vc, Matrix4f m, double x, double floor, double z, double h, double height, int col, int al, float t) {
        int r = col >> 16 & 255, g = col >> 8 & 255, b = col & 255;
        for (int k = 0; k < 3; k++) {
            double an = k * Math.PI / 3 + t * 0.05;
            double dx = Math.cos(an) * h, dz = Math.sin(an) * h;
            double top = floor + height * (0.85 + 0.15 * Math.sin(t * 0.9 + k));
            for (int side = 0; side < 2; side++) {
                double ax = side == 0 ? x - dx : x + dx, az = side == 0 ? z - dz : z + dz;
                double bx = side == 0 ? x + dx : x - dx, bz = side == 0 ? z + dz : z - dz;
                vc.vertex(m, (float) ax, (float) floor, (float) az).color(r, g, b, al).endVertex();
                vc.vertex(m, (float) bx, (float) floor, (float) bz).color(r, g, b, al).endVertex();
                vc.vertex(m, (float) (x + (bx - x) * 0.3), (float) top, (float) (z + (bz - z) * 0.3)).color(255, 255, 230, 0).endVertex();
                vc.vertex(m, (float) (x + (ax - x) * 0.3), (float) top, (float) (z + (az - z) * 0.3)).color(255, 255, 230, 0).endVertex();
            }
        }
    }

    /** A soft star facing the camera: two crossed strips. */
    private static void star(VertexConsumer vc, Matrix4f m, Vec3 p, Vec3 cam, float s, int col, int al) {
        Vec3 toCam = cam.subtract(p).normalize();
        Vec3 right = toCam.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(toCam).normalize();
        ribbon(vc, m, p.subtract(up.scale(s)), p.add(up.scale(s)), cam, s * 0.9F, col, al);
        ribbon(vc, m, p.subtract(right.scale(s)), p.add(right.scale(s)), cam, s * 0.9F, col, al);
    }

    /** A thick bar from a to b (a strip turned to the camera). */
    private static void bar(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, double w, int r, int g, int bl, int al, Vec3 cam) {
        ribbon(vc, m, a, b, cam, (float) w, (r << 16) | (g << 8) | bl, al);
    }

    /** A flat strip from a to b turned to face the camera, {@code w} wide, both windings. */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 cam, float w, int col, int al) {
        if (al <= 0) return;
        Vec3 d = b.subtract(a);
        Vec3 side = d.cross(cam.subtract(a.add(d.scale(0.5))));
        if (side.lengthSqr() < 1e-10) return;
        side = side.normalize().scale(w / 2);
        Vec3 p0 = a.subtract(side), p1 = a.add(side), p2 = b.add(side), p3 = b.subtract(side);
        quad(vc, m, p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, p3.x, p3.y, p3.z, col >> 16 & 255, col >> 8 & 255, col & 255, al);
    }
}
