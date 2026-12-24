package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.object.Color;

/**
 * Papon the Taquero. Once he is beaten and back at his window (TacoVendorEntity#isFriendly) he runs it as his own ghost (boss/ShopScene, scene 8): the finale's blue, in its own
 * light, see-through, no legs, his hat and his apron on, and no fake mustache (what is hidden is said every frame either way: the baked model is shared with every other vendor).
 */
public class VendorRenderer extends CrowdRenderer<TacoVendorEntity> {
    private static final ResourceLocation GHOST = PaponMod.id("textures/entity/taco_vendor_ghost.png");
    private static final String[] GONE = {"mustache", "stache_mark", "leg_r", "leg_l"};

    public VendorRenderer(EntityRendererProvider.Context ctx) { super(ctx, new CrowdModel<>("taco_vendor", "papon_npc", false), 1.5F, 0.9F, 0.35F); }

    @Override
    public ResourceLocation getTextureLocation(TacoVendorEntity v) { return v.isFriendly() ? GHOST : super.getTextureLocation(v); }

    @Override
    public RenderType getRenderType(TacoVendorEntity v, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return v.isFriendly() ? RenderType.entityTranslucent(texture) : super.getRenderType(v, texture, buffers, partialTick);
    }

    @Override
    public Color getRenderColor(TacoVendorEntity v, float partialTick, int light) {
        return v.isFriendly() ? Color.ofRGBA(1F, 1F, 1F, BossRenderer.GHOST_ALPHA) : super.getRenderColor(v, partialTick, light);
    }

    @Override
    public void render(TacoVendorEntity v, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(v, yaw, partialTick, pose, buffers, v.isFriendly() ? LightTexture.FULL_BRIGHT : light);
    }

    @Override
    public void preRender(PoseStack pose, TacoVendorEntity v, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
                          boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        boolean friendly = v.isFriendly();
        for (String name : GONE) model.getBone(name).ifPresent(bone -> bone.setHidden(friendly));
        super.preRender(pose, v, model, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }

    /** The Norwood 7 still shows under the hat: his animations pin it away for the disguise. */
    @Override
    public void renderRecursively(PoseStack pose, TacoVendorEntity v, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                                  boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        if (v.isFriendly() && bone.getName().equals("hair")) {
            bone.setScaleX(1);
            bone.setScaleY(1);
            bone.setScaleZ(1);
        }
        super.renderRecursively(pose, v, bone, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }
}
