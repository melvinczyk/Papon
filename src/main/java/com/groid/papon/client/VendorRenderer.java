package com.groid.papon.client;

import com.groid.papon.entity.npc.TacoVendorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Papon the Taquero. Once he is beaten and back at his window (TacoVendorEntity#isFriendly) he has
 * nothing left to hide: no toque, no fake mustache, the Norwood 7 out for all to see. His animations
 * pin those away, so the hair is shown here after they have run (and the hiding is set every frame
 * either way: the baked model is shared with every other vendor).
 */
public class VendorRenderer extends CrowdRenderer<TacoVendorEntity> {
    private static final String[] DISGUISE = {"toque", "mustache", "stache_mark"};
    private static final String[] HAIR = {"hair", "wisps"};

    public VendorRenderer(EntityRendererProvider.Context ctx) { super(ctx, new CrowdModel<>("taco_vendor", "papon_npc", false), SCALE, 0.9F, 0.35F); }

    @Override
    public void preRender(PoseStack pose, TacoVendorEntity v, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
                          boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        boolean friendly = v.isFriendly();
        for (String name : DISGUISE) model.getBone(name).ifPresent(bone -> bone.setHidden(friendly));
        for (String name : EYES) model.getBone(name).ifPresent(bone -> bone.setTrackingMatrices(true));
        super.preRender(pose, v, model, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }

    @Override
    public void renderFinal(PoseStack pose, TacoVendorEntity v, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
                            float partialTick, int light, int overlay, float r, float g, float b, float a) {
        super.renderFinal(pose, v, model, buffers, buffer, partialTick, light, overlay, r, g, b, a);
        var er = model.getBone(EYES[0]);
        var el = model.getBone(EYES[1]);
        if (er.isEmpty() || el.isEmpty()) return;
        var p = er.get().getWorldPosition().add(el.get().getWorldPosition(), new org.joml.Vector3d()).mul(0.5);
        FACES.put(v.getId(), new Vec3(p.x, p.y, p.z));
    }

    private static final String[] EYES = {"eye_r", "eye_l"};
    private static final java.util.Map<Integer, Vec3> FACES = new java.util.HashMap<>();

    /** Between his eyes, as drawn last. Unlike the boss's (BossRenderer.scaled) his tracked bones have the render scale in them: only a layer drawn over a model takes it out. */
    public static Vec3 facePos(TacoVendorEntity v) {
        Vec3 o = v.position(), rest = o.add(0, EYE_HEIGHT, 0), f = FACES.get(v.getId());
        if (f == null) return rest;
        return f.distanceTo(rest) > 1.6 ? rest : f;
    }

    private static final float SCALE = 1.5F;
    /** His eyes' height standing at rest, drawn. */
    public static final double EYE_HEIGHT = 1.83;

    @Override
    public void renderRecursively(PoseStack pose, TacoVendorEntity v, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                                  boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        if (v.isFriendly()) {
            for (String name : HAIR) {
                if (bone.getName().equals(name)) {
                    bone.setScaleX(1);
                    bone.setScaleY(1);
                    bone.setScaleZ(1);
                }
            }
        }
        super.renderRecursively(pose, v, bone, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }
}
