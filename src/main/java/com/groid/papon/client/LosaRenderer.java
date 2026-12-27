package com.groid.papon.client;

import com.groid.papon.boss.LosaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.model.data.ModelData;

/** The piece of floor El Gigante holds up (boss/LosaEntity): the very blocks it was, broken stone hanging under them; the hole it left; which half of it his hand is coming for. */
public class LosaRenderer extends EntityRenderer<LosaEntity> {
    private record Cube(int x, int y, int z, BlockState state) {}

    /** The pieces of the one there is. */
    private int of = -1;
    private final List<Cube> cubes = new ArrayList<>();

    public LosaRenderer(EntityRendererProvider.Context c) { super(c); }

    private void build(LosaEntity e) {
        of = e.getId();
        cubes.clear();
        BlockPos at = BlockPos.containing(e.getX(), e.getY() - 0.5, e.getZ());
        int n = Mth.ceil(LosaEntity.R);
        BlockState rough = Blocks.BLACKSTONE.defaultBlockState(), deep = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            double r = Math.hypot(i, j), jag = 1.6 * Math.sin(i * 1.7 + j * 0.9) + 1.3 * Math.sin(j * 2.3 - i * 0.6);
            if (r > LosaEntity.R) continue;
            BlockState s = e.level().getBlockState(at.offset(i, 0, j));
            cubes.add(new Cube(i, 0, j, s.getRenderShape() == RenderShape.MODEL ? s : rough));
            // (what hangs under it: only what can be seen)
            int down = (int) Math.max(1, (1 - r / LosaEntity.R) * 5 + 1.6 + jag);
            for (int y = 1; y <= down; y++) if (y == down || r > LosaEntity.R - 1.5 || Math.hypot(i, j) > 2 && y >= down - 2) cubes.add(new Cube(i, -y, j, (i * 7 + j * 13 + y) % 3 == 0 ? deep : rough));
        }
    }

    @Override
    public void render(LosaEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (of != e.getId()) build(e);
        float t = e.time(partial);
        double h = e.height(partial);
        VertexConsumer glow = buffers.getBuffer(PaponRenderTypes.glow());
        float rim = Mth.clamp((t - 4) / 20, 0, 1);
        // round where he will tear it, then round the hole
        for (int i = 0; i < 3; i++) band(glow, pose, (float) LosaEntity.R - 0.5F * i, (float) LosaEntity.R + 0.5F + 0.3F * i, 0.07F, 0.35F, 0.95F, 1, (t < LosaEntity.LIFT ? 0.5F + 0.3F * Mth.sin(t * 0.8F) : 0.45F) * rim);
        if (h <= 0.05 && e.falling(partial) < 0) return;
        if (e.falling(partial) < LosaEntity.FALL) hole(pose, buffers);
        double[] tip = e.falling(partial) >= 0 ? new double[2] : LosaEntity.tilt(t);
        Vec3 r = e.right(), f = e.forward();
        pose.pushPose();
        pose.translate(0, h, 0);
        // (a little: the rest of how it tips is your own view of everything, and your feet)
        pose.mulPose(new org.joml.Quaternionf().rotateAxis((float) Math.toRadians(-3.2 * tip[0]), (float) f.x, 0, (float) f.z).rotateAxis((float) Math.toRadians(-3.2 * tip[1]), (float) r.x, 0, (float) r.z));
        float[] now = LosaEntity.coming(t);
        var blocks = Minecraft.getInstance().getBlockRenderer();
        for (Cube c : cubes) {
            double[] on = {c.x * r.x + c.z * r.z, c.x * f.x + c.z * f.z};
            if (!LosaEntity.solid(on[0], on[1], t)) continue;
            pose.pushPose();
            pose.translate(c.x - 0.5, c.y - 1, c.z - 0.5);
            blocks.renderSingleBlock(c.state, pose, buffers, LightTexture.pack(c.y == 0 ? 11 : 7, 10), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        if (now[0] != 0 && e.falling(partial) < 0) {
            // where it is coming down: that half lit, brighter and faster
            glow = buffers.getBuffer(PaponRenderTypes.glow());
            var m = pose.last().pose();
            float a = (0.16F + 0.34F * now[1]) * (0.75F + 0.25F * Mth.sin(t * (0.6F + now[1])));
            for (Cube c : cubes) {
                if (c.y != 0) continue;
                double rr = c.x * r.x + c.z * r.z, ff = c.x * f.x + c.z * f.z;
                if (!LosaEntity.solid(rr, ff, t) || !LosaEntity.struck((int) now[0], rr, ff)) continue;
                glow.vertex(m, c.x - 0.5F, 0.03F, c.z - 0.5F).color(1, 0.22F, 0.16F, a).endVertex();
                glow.vertex(m, c.x - 0.5F, 0.03F, c.z + 0.5F).color(1, 0.22F, 0.16F, a).endVertex();
                glow.vertex(m, c.x + 0.5F, 0.03F, c.z + 0.5F).color(1, 0.22F, 0.16F, a).endVertex();
                glow.vertex(m, c.x + 0.5F, 0.03F, c.z - 0.5F).color(1, 0.22F, 0.16F, a).endVertex();
            }
        }
        pose.popPose();
    }

    private static void band(VertexConsumer g, PoseStack pose, float in, float out, float y, float cr, float cg, float cb, float a) {
        var m = pose.last().pose();
        for (int i = 0; i < 56; i++) {
            float a1 = Mth.TWO_PI * i / 56, a0 = Mth.TWO_PI * (i + 1) / 56, j0 = 0.25F * Mth.sin((i + 1) % 56 * 2.7F), j1 = 0.25F * Mth.sin(i * 2.7F);
            g.vertex(m, Mth.cos(a0) * (in + j0), y, Mth.sin(a0) * (in + j0)).color(cr, cg, cb, 0).endVertex();
            g.vertex(m, Mth.cos(a0) * (out + j0), y, Mth.sin(a0) * (out + j0)).color(cr, cg, cb, a).endVertex();
            g.vertex(m, Mth.cos(a1) * (out + j1), y, Mth.sin(a1) * (out + j1)).color(cr, cg, cb, a).endVertex();
            g.vertex(m, Mth.cos(a1) * (in + j1), y, Mth.sin(a1) * (in + j1)).color(cr, cg, cb, 0).endVertex();
        }
    }

    /** What it left in the floor: black, and the dead's light far down in it. */
    private static void hole(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer v = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(SpiritGiantRenderer.WHITE));
        var m = pose.last().pose();
        var n = pose.last().normal();
        for (int i = 0; i < 28; i++) {
            float a0 = Mth.TWO_PI * i / 28, a1 = Mth.TWO_PI * (i + 1) / 28, r = (float) LosaEntity.R;
            for (float[] p : new float[][]{{0, 0}, {Mth.cos(a1) * r, Mth.sin(a1) * r}, {Mth.cos(a0) * r, Mth.sin(a0) * r}, {0, 0}})
                v.vertex(m, p[0], 0.045F, p[1]).color(4, 8, 14, 255).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
        }
    }

    // ------------------------------------------------------------------ you on it

    private static LosaEntity yours() {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.isSpectator()) return null;
        for (LosaEntity e : mc.level.getEntitiesOfClass(LosaEntity.class, mc.player.getBoundingBox().inflate(14, 40, 14))) if (e.falling(0) < 0 && e.time(0) >= LosaEntity.UP && e.carries(mc.player)) return e;
        return null;
    }

    /** Each tick: down the way it tips. */
    static void slide() {
        LosaEntity e = yours();
        if (e == null || !Minecraft.getInstance().player.onGround()) return;
        double[] tip = LosaEntity.tilt(e.time(0));
        var p = Minecraft.getInstance().player;
        p.setDeltaMovement(p.getDeltaMovement().add(e.right().scale(tip[0] * 0.052)).add(e.forward().scale(-tip[1] * 0.052)));
    }

    /** Your eyes tip with it. */
    static void camera(ViewportEvent.ComputeCameraAngles event) {
        LosaEntity e = Cinematic.isActive() ? null : yours();
        if (e == null) return;
        double[] tip = LosaEntity.tilt(e.time((float) event.getPartialTick()));
        Vec3 down = e.right().scale(tip[0]).add(e.forward().scale(-tip[1])), look = Vec3.directionFromRotation(0, event.getYaw());
        event.setRoll(event.getRoll() + (float) (15 * down.dot(new Vec3(-look.z, 0, look.x))));
        event.setPitch(event.getPitch() + (float) (7 * down.dot(look)));
    }

    @Override
    public ResourceLocation getTextureLocation(LosaEntity e) { return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS; }
}
