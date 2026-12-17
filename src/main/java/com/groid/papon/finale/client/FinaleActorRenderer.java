package com.groid.papon.finale.client;

import com.groid.papon.finale.FinaleActorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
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
    private static final float GR = 0.86F, GG = 0.94F, GB = 1.0F, GA = 0.9F;
    /** The ticket's ghost in his fist: the same size as the ticket on the altar (x0.6) once his 1.3x is applied (0.8 hid his face). */
    public static final float TICKET_IN_HAND = 0.46F;

    private final boolean ghost;

    public static FinaleActorRenderer ghost(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, true); }

    public static FinaleActorRenderer mourner(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, false); }

    private FinaleActorRenderer(EntityRendererProvider.Context ctx, boolean ghost) {
        super(ctx, ghost ? new FinaleFace("papon_ascended", "finale_ghost", "papon_finale") : new FinaleFace("finale_mourner", "finale_mourner", "papon_mourner"));
        this.ghost = ghost;
        withScale(1.0F);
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
            // the candle and the taco are the rig's own: shown while held
            String held = actor.holding();
            model.getBone("candle").ifPresent(bone -> bone.setHidden(!held.equals("candle")));
            model.getBone("taco").ifPresent(bone -> bone.setHidden(!held.equals("taco")));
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
        if (reRender) return;
        if (ghost && actor.holdsTicket() && bone.getName().equals("hand_l")) {
            // the ticket's ghost in his fist, face up toward him
            pose.pushPose();
            RenderUtils.prepMatrixForBone(pose, bone);
            pose.translate(bone.getPivotX() / 16F, (bone.getPivotY() - 3F) / 16F, (bone.getPivotZ() - 1.5F) / 16F);
            pose.mulPose(Axis.XP.rotationDegrees(-70));
            pose.scale(TICKET_IN_HAND, TICKET_IN_HAND, TICKET_IN_HAND);
            pose.translate(0, -3 / 16F, 0);
            FinaleProps.draw(pose, buffers, "ticket", lit(light), 0.72F);
            pose.popPose();
        }
        String held = ghost ? "" : actor.holding();
        if (!held.isEmpty() && !held.equals("candle") && !held.equals("taco") && bone.getName().equals("arm_r")) {
            // in the right fist (the arm's end, 7 below its shoulder): the flag and the flower by their grip, the plate flat on the palm
            pose.pushPose();
            RenderUtils.prepMatrixForBone(pose, bone);
            pose.translate((bone.getPivotX() - 2F) / 16F, (bone.getPivotY() - 7F) / 16F, -1F / 16F);
            if (held.equals("plate")) {
                pose.translate(1.5F / 16F, 0, -4F / 16F);
                pose.scale(0.7F, 0.7F, 0.7F);
            } else if (held.equals("hanky")) {
                pose.scale(0.9F, 0.9F, 0.9F);
            }
            FinaleProps.draw(pose, buffers, held, light, 1F);
            pose.popPose();
        }
    }

    /** His own pale light over whatever the candles give him. */
    private static int lit(int light) { return LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light)); }
}
