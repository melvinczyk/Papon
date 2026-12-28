package com.groid.papon.client;

import com.groid.papon.entity.WanderingPaponEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WanderingPaponRenderer extends GeoEntityRenderer<WanderingPaponEntity> {
    /** One bottle bone per JarritoItem.Flavor, in ordinal order. */
    private static final String[] JARRITO_BONES = {"jarrito_red", "jarrito_orange", "jarrito_yellow", "jarrito_green"};

    public WanderingPaponRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WanderingPaponModel());
        this.shadowRadius = 0.6F;
    }

    @Override
    public void preRender(PoseStack poseStack, WanderingPaponEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                          int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        // The animations show "the bottle"; only the flavour he was actually given is drawn.
        int flavor = animatable.getFlavorId();
        for (int i = 0; i < JARRITO_BONES.length; i++) {
            final boolean hidden = i != flavor;
            model.getBone(JARRITO_BONES[i]).ifPresent(b -> b.setHidden(hidden));
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight,
                packedOverlay, red, green, blue, alpha);
    }

    /** In scene 8 always, seen or not (render). */
    @Override
    public boolean shouldRender(WanderingPaponEntity e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return Cinematic.atShop() || super.shouldRender(e, frustum, x, y, z);
    }

    @Override
    public void render(WanderingPaponEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        // (GeckoLib only starts a clip once he is drawn: left out until he hopped up, scene 8's began there, and he stood through all he does in it)
        boolean waits = Cinematic.littleWaits(), lamp = Cinematic.atTruck() && KeyLight.on(buffers);
        pose.pushPose();
        if (waits) pose.translate(0, -400, 0);
        super.render(entity, yaw, partialTick, pose, buffers, light);
        pose.popPose();
        if (lamp) KeyLight.off(buffers);
        if (waits) return;
        SpeechBubble.render(entity, entity.getSpeech(), 0.45F, pose, buffers, light, entityRenderDispatcher);
    }

    @Override
    public void renderCubesOfBone(com.mojang.blaze3d.vertex.PoseStack pose, software.bernie.geckolib.cache.object.GeoBone bone, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        if (!com.groid.papon.client.Boxes.draw(pose, bone, buffer, light, overlay, r, g, b, a)) super.renderCubesOfBone(pose, bone, buffer, light, overlay, r, g, b, a);
    }
}
