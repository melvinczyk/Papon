package com.groid.papon.client;

import com.groid.papon.entity.npc.TacoVendorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Papon the Taquero, in his disguise. Once he is beaten and back at his window (TacoVendorEntity#isFriendly) he is his own ghost, and {@link HostPapon} draws him. */
public class VendorRenderer extends CrowdRenderer<TacoVendorEntity> {
    public VendorRenderer(EntityRendererProvider.Context ctx) { super(ctx, new CrowdModel<>("taco_vendor", "papon_npc", false), 1.5F, 0.9F, 0.35F); }

    @Override
    public void render(TacoVendorEntity v, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (v.isFriendly()) HostPapon.render(v, partialTick, pose, buffers);
        else super.render(v, yaw, partialTick, pose, buffers, light);
    }
}
