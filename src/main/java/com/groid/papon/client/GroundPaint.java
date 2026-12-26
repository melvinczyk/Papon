package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.SalsaFloor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Pictures laid on the ground as it is, block by block, up and down with it (boss/Cocina): the half of it that is going to be cut, and his two salsas (tools/gen_salsa_floor.py). */
final class GroundPaint {
    private GroundPaint() {}

    private static final ResourceLocation HALF = PaponMod.id("textures/entity/fight/half.png"), GEYSER = PaponMod.id("textures/entity/fight/geyser.png");
    private static final ResourceLocation[] PICTURES = {PaponMod.id("textures/entity/fight/salsa_red.png"), PaponMod.id("textures/entity/fight/salsa_green.png"), PaponMod.id("textures/entity/fight/salsa_red_b.png"),
            PaponMod.id("textures/entity/fight/salsa_green_b.png")};

    /** What lies under one: the height of every column of it, over where it is (NaN: nothing within reach), and what its salsa is up to. */
    private static final class Under {
        int x0, z0, n;
        float[] h;
        int seen = -1;
        float since;
    }

    private static final Map<BossProp, Under> UNDER = new WeakHashMap<>();

    private static Under under(BossProp p, double reach) {
        Under u = UNDER.computeIfAbsent(p, k -> new Under());
        if (u.h != null) return u;
        u.x0 = Mth.floor(p.getX() - reach);
        u.z0 = Mth.floor(p.getZ() - reach);
        u.n = Mth.ceil(reach * 2) + 1;
        u.h = new float[u.n * u.n];
        Level level = p.level();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int y0 = Mth.floor(p.getY() + 0.01);
        for (int i = 0; i < u.h.length; i++) {
            u.h[i] = Float.NaN;
            for (int y = y0 + 3; y >= y0 - 5; y--) {
                at.set(u.x0 + i % u.n, y, u.z0 + i / u.n);
                VoxelShape s = level.getBlockState(at).getCollisionShape(level, at);
                if (s.isEmpty()) continue;
                // (under a roof, or in a wall: nothing of it is seen)
                if (y < y0 + 3) u.h[i] = (float) (y + s.max(net.minecraft.core.Direction.Axis.Y) - p.getY());
                break;
            }
        }
        return u;
    }

    /** Where a corner (blocks from the middle) is in the picture, and how much of it is there: {u, v, alpha}. */
    private interface Where { void at(double dx, double dz, float[] uva); }

    private static void lay(BossProp p, PoseStack pose, VertexConsumer vc, double reach, float lift, boolean adds, float r, float g, float b, Where where) {
        Under un = under(p, Math.max(reach, 6.5));
        Matrix4f m = pose.last().pose();
        Vector3f up = pose.last().normal().transform(new Vector3f(0, 1, 0));
        float[] c = new float[3];
        for (int i = 0; i < un.h.length; i++) {
            float h = un.h[i];
            if (Float.isNaN(h)) continue;
            double x = un.x0 + i % un.n - p.getX(), z = un.z0 + i / un.n - p.getZ();
            if (Math.hypot(x + 0.5, z + 0.5) > reach + 0.75) continue;
            for (int k = 0; k < 4; k++) {
                double cx = x + (k == 0 || k == 1 ? 0 : 1), cz = z + (k == 0 || k == 3 ? 0 : 1);
                where.at(cx, cz, c);
                vc.vertex(m, (float) cx, h + lift, (float) cz).color(r * (adds ? c[2] : 1), g * (adds ? c[2] : 1), b * (adds ? c[2] : 1), Mth.clamp(c[2], 0, 1)).uv(c[0], c[1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(up.x, up.y, up.z).endVertex();
            }
        }
    }

    /** ¡Orden lista!: HALF. Bright at once, gone in its few ticks. */
    static void half(BossProp p, PoseStack pose, MultiBufferSource buffers, float partial) {
        int which = p.delay() >>> 24, color = p.delay() & 0xFFFFFF;
        boolean cut = color != 0xFFD24A;
        float t = p.tickCount + partial, a = Mth.clamp(1.25F - t / (cut ? 6 : 8), 0, 1);
        double yaw = p.getYRot() * Mth.DEG_TO_RAD, fx = -Math.sin(yaw), fz = Math.cos(yaw);
        // (the picture covers 12 blocks, what is ahead of him at the top of it, his right on the right: your left)
        for (int side = 0; side < 2; side++) {
            if (which != 2 && which != side) continue;
            int s = side == 0 ? 1 : -1;
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(HALF));
            lay(p, pose, vc, p.radius(), 0.06F, false, (color >> 16) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (x, z, o) -> {
                o[0] = (float) (0.5 + s * (x * -fz + z * fx) / 12);
                o[1] = (float) (0.5 - (x * fx + z * fz) / 12);
                o[2] = a;
            });
        }
    }

    /** Salsa roja, salsa verde: SALSA_FLOOR. */
    static void salsa(BossProp p, PoseStack pose, MultiBufferSource buffers, float partial) {
        int d = p.delay(), turn = d >> 8, call = d >> 4 & 15, color = d & 15;
        float age = p.tickCount + partial;
        Under un = under(p, SalsaFloor.OUT);
        if (un.seen != (d & 255)) {
            un.seen = d & 255;
            un.since = age;
        }
        float t = age - un.since, whole = color == 3 ? Mth.clamp(1 - t / 16, 0, 1) : 1, done = p.radius();
        int len = SalsaFloor.CALL[Mth.clamp(call - 1, 0, 2)];
        double yaw = Math.toRadians(p.getYRot());
        for (int c = SalsaFloor.RED; c <= SalsaFloor.GREEN; c++) {
            boolean on = c == color && call > 0;
            float heat = !on ? 0 : t < len ? 0.25F + 0.75F * t / len : Mth.clamp(1 - (t - len) / 7, 0, 1);
            float beat = on && t < len ? 0.5F + 0.5F * Mth.sin(t * t * 0.022F + t * 0.5F) : 0;
            float lit = on ? 1 : call > 0 && color != 3 ? 0.5F : 0.86F;
            Where where = (x, z, o) -> {
                double a = x, b = z;
                for (int i = turn & 3; i > 0; i--) {
                    double k = a;
                    a = b;
                    b = -k;
                }
                o[0] = (float) (0.5 + a / 24);
                o[1] = (float) (0.5 + b / 24);
                // (round he goes, a bottle in each fist: what they have been over)
                double way = Mth.positiveModulo(Math.atan2(-x, z) - yaw - Math.PI / 2, Math.PI) / Math.PI;
                o[2] = whole * (float) Mth.clamp((done * 1.12 - way) * 9, 0, 1);
            };
            lay(p, pose, buffers.getBuffer(RenderType.entityTranslucent(picture(c, turn))), SalsaFloor.OUT, 0.045F, false, lit, lit, lit, where);
            if (on && heat > 0.01F) {
                float k = heat * (0.45F + 0.55F * beat);
                lay(p, pose, buffers.getBuffer(RenderType.eyes(picture(c, turn))), SalsaFloor.OUT, 0.06F, true, k, k, k, where);
            }
        }
        if (call == 0 || color == 3) return;
        // it simmers under the called one, more and more; and goes up
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        VertexConsumer vc = null;
        for (double[] s : SalsaFloor.spots(color, turn)) {
            float e = t - len - (float) (s[2] * 1.6);
            if (e < 0 || e > 13) continue;
            int i = Mth.floor(p.getX() + s[0]) - un.x0, j = Mth.floor(p.getZ() + s[1]) - un.z0;
            if (i < 0 || j < 0 || i >= un.n || j >= un.n || Float.isNaN(un.h[j * un.n + i])) continue;
            if (vc == null) vc = buffers.getBuffer(RenderType.entityCutoutNoCull(GEYSER));
            geyser(vc, pose, (float) s[0], un.h[j * un.n + i], (float) s[1], e, (float) (2.4 + 2.6 * (s[2] * 7 % 1)), color, p.position().subtract(eye));
        }
    }

    /** (Each colour painted twice: where it is, and, from turn 4 on, where the other one was.) */
    private static ResourceLocation picture(int color, int turn) { return PICTURES[(color == SalsaFloor.RED ? 0 : 1) + (turn < 4 ? 0 : 2)]; }

    /** One column of it: up in three ticks, falling in on itself by the thirteenth (the picture: four of it side by side, red above, green below). */
    private static void geyser(VertexConsumer vc, PoseStack pose, float x, float y, float z, float e, float tall, int color, Vec3 from) {
        float up = e < 3 ? 1 - Mth.square(1 - e / 3) : 1 - Mth.square((e - 3) / 10), h = tall * Math.max(0.02F, up), w = 0.62F * (e < 3 ? 0.7F + 0.1F * e : 1 + 0.03F * (e - 3));
        int frame = Mth.clamp((int) (e / 3.3F), 0, 3);
        float v0 = color == SalsaFloor.RED ? 0 : 0.5F, u0 = frame / 4F;
        double dx = from.x + x, dz = from.z + z, l = Math.max(0.01, Math.hypot(dx, dz));
        float rx = (float) (dz / l) * w, rz = (float) (-dx / l) * w;
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[][] q = {{-1, 0, 0, 1}, {1, 0, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] k : q) {
            vc.vertex(m, x + rx * k[0], y - 0.05F + h * k[1], z + rz * k[0]).color(1F, 1F, 1F, 1F).uv(u0 + k[2] / 4F, v0 + k[3] / 2F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
        }
    }
}
