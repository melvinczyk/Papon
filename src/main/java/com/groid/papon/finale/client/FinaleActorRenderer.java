package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.client.CrowdModel;
import com.groid.papon.finale.FinaleActorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

/**
 * The finale's actors. His ghost: Ascended Papon as he fought in phase three (papon_ascended: the golden potato, the eagle wings),
 * at the boss's 1.5x, drawn see-through with a pale cast, lit by himself as much as by the candles; the FINALE ticket's ghost in his
 * left fist while he holds it. A mourner: a customer Papon in its hat, at its own size. No speech bubbles: the scene subtitles.
 */
public class FinaleActorRenderer extends GeoEntityRenderer<FinaleActorEntity> {
    private static final String[] HATS = {"sombrero", "cap"};
    /** The ghost's cast and how much of him there is. */
    private static final float GR = 0.86F, GG = 0.94F, GB = 1.0F, GA = 0.66F;
    static final ResourceLocation TICKET = PaponMod.id("textures/entity/finale_ticket.png");

    private final boolean ghost;

    public static FinaleActorRenderer ghost(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, true); }

    public static FinaleActorRenderer mourner(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, false); }

    private FinaleActorRenderer(EntityRendererProvider.Context ctx, boolean ghost) {
        super(ctx, ghost ? new CrowdModel<>("papon_ascended", "papon_finale", false) : new CrowdModel<>("customer_papon", "papon_npc", false));
        this.ghost = ghost;
        withScale(ghost ? 1.5F : 1.0F);
        this.shadowRadius = ghost ? 0 : 0.55F;
    }

    @Override
    public RenderType getRenderType(FinaleActorEntity actor, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return ghost ? RenderType.entityTranslucent(texture) : super.getRenderType(actor, texture, buffers, partialTick);
    }

    @Override
    public void preRender(PoseStack pose, FinaleActorEntity actor, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
                          boolean reRender, float partialTick, int light, int overlay, float r, float g, float b, float a) {
        if (!ghost) {
            int hat = actor.hat();
            for (int i = 0; i < HATS.length; i++) {
                int index = i;
                model.getBone(HATS[i]).ifPresent(bone -> bone.setHidden(hat != index + 1));
            }
            float s = actor.size();
            if (!reRender) pose.scale(s, s, s);
        }
        super.preRender(pose, actor, model, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }

    @Override
    public void actuallyRender(PoseStack pose, FinaleActorEntity actor, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
                               VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float r, float g, float b,
                               float a) {
        if (ghost) {
            super.actuallyRender(pose, actor, model, type, buffers, buffer, reRender, partialTick, lit(light), overlay, r * GR, g * GG, b * GB, a * GA);
            return;
        }
        super.actuallyRender(pose, actor, model, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
    }

    @Override
    public void renderRecursively(PoseStack pose, FinaleActorEntity actor, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float r, float g, float b,
                                  float a) {
        super.renderRecursively(pose, actor, bone, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
        if (ghost && !reRender && actor.holdsTicket() && bone.getName().equals("hand_l")) {
            pose.pushPose();
            RenderUtils.prepMatrixForBone(pose, bone);
            pose.translate(bone.getPivotX() / 16F, (bone.getPivotY() - 3F) / 16F, (bone.getPivotZ() - 1.5F) / 16F);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            ticket(pose, buffers.getBuffer(RenderType.entityTranslucent(TICKET)), 0.36F, 0.18F, lit(light), 0.7F);
            pose.popPose();
        }
    }

    /** His own pale light over whatever the candles give him. */
    private static int lit(int light) { return LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light)); }

    /** A ticket quad, both sides, centred on the pose's origin in its XY plane. */
    static void ticket(PoseStack pose, VertexConsumer vc, float w, float h, int light, float alpha) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float x = w / 2, y = h / 2;
        int al = (int) (alpha * 255);
        float[][] q = {{-x, -y, 0, 1}, {x, -y, 1, 1}, {x, y, 1, 0}, {-x, y, 0, 0}};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                float[] v = q[side == 0 ? i : 3 - i];
                vc.vertex(m, v[0], v[1], 0).color(255, 255, 255, al).uv(side == 0 ? v[2] : 1 - v[2], v[3]).overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light).normal(n, 0, 0, side == 0 ? 1 : -1).endVertex();
            }
        }
    }
}
