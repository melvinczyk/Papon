package com.groid.papon.client;

import com.groid.papon.client.mesh.SkinnedMesh;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Papon the Taquero: {@link HostPapon} draws him with the boss's own rig and face, in his disguise and, once he is beaten and back at his window
 * (TacoVendorEntity#isFriendly), as his own ghost; his old rig here is only what the renderer is made of. By night the
 * shutter is down in front of him (TacoVendorEntity#shutter; painted in tools/end_props/src/model.py): it comes out of the roof over the window, so it needs no block of its own.
 */
public class VendorRenderer extends CrowdRenderer<TacoVendorEntity> {
    /** From his feet: how far out the window is, the top of the counter, and where in the roof the shutter is rolled up (blocks). */
    private static final float OUT = 2.06F, SILL = 0.5F, HIGH = 2.5F, ROLL = 3.4F;

    public VendorRenderer(EntityRendererProvider.Context ctx) { super(ctx, new CrowdModel<>("taco_vendor", "papon_npc", false), 1.5F, 0.9F, 0.35F); }

    @Override
    public void render(TacoVendorEntity v, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (v.isFriendly()) {
            HostPapon.render(v, partialTick, pose, buffers, LightTexture.FULL_BRIGHT);
            return;
        }
        float shut = v.shutter(partialTick);
        if (shut < 0.95F) HostPapon.render(v, partialTick, pose, buffers, light);
        if (shut > 0) shutter(v, shut, pose, buffers);
    }

    private static void shutter(TacoVendorEntity v, float shut, PoseStack pose, MultiBufferSource buffers) {
        SkinnedMesh mesh = SkinnedMesh.get("finale_end_shutter");
        if (mesh == null) return;
        // (the light of the street: his lamp is behind it)
        Vec3 out = Vec3.directionFromRotation(0, v.getYRot());
        int light = LevelRenderer.getLightColor(v.level(), BlockPos.containing(v.position().add(out.scale(3)).add(0, 1, 0)));
        float up = SILL + (1 - shut) * HIGH;
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-v.getYRot()));
        var m = pose.last().pose();
        var n = pose.last().normal();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(mesh.texture));
        for (int i : mesh.indices) {
            float y = Math.min(ROLL, mesh.positions[i * 3 + 1] + up);
            vc.vertex(m, mesh.positions[i * 3], y, mesh.positions[i * 3 + 2] + OUT).color(1F, 1F, 1F, 1F).uv(mesh.uvs[i * 2], mesh.uvs[i * 2 + 1])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]).endVertex();
        }
        pose.popPose();
    }
}
