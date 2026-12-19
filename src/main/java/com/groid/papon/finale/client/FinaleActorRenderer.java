package com.groid.papon.finale.client;

import com.groid.papon.finale.FinaleActorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * The finale's actors. His ghost: Papon as he fought last, but a ghost (finale_ghost: ghostly blue, the eagle wings, no legs: he
 * trails off into wisps and floats), see-through and shining on his own. A mourner: a customer Papon in its hat, at its own size.
 * No speech bubbles: the scene subtitles.
 */
public class FinaleActorRenderer extends GeoEntityRenderer<FinaleActorEntity> {
    private static final String[] HATS = {"sombrero", "cap"};
    /** How much of him there is. */
    private static final float ALPHA = com.groid.papon.finale.FinaleLook.GHOST_ALPHA;

    private final boolean ghost;

    public static FinaleActorRenderer ghost(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, true); }

    public static FinaleActorRenderer mourner(EntityRendererProvider.Context ctx) { return new FinaleActorRenderer(ctx, false); }

    private FinaleActorRenderer(EntityRendererProvider.Context ctx, boolean ghost) {
        super(ctx, ghost ? new FinaleFace("finale_ghost", "finale_ghost", "papon_finale") : new FinaleFace("finale_mourner", "finale_mourner", "papon_mourner"));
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
            if (!reRender) actor.flameView = null;
            int hat = actor.hat();
            for (int i = 0; i < HATS.length; i++) {
                int index = i;
                model.getBone(HATS[i]).ifPresent(bone -> bone.setHidden(hat != index + 1));
            }
            // the candle and the taco are the rig's own: shown while held
            String held = actor.holding();
            model.getBone("candle").ifPresent(bone -> bone.setHidden(!held.startsWith("candle")));
            model.getBone("flame").ifPresent(bone -> bone.setHidden(!held.equals("candle")));      // "candle_out": he blew it out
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
            super.actuallyRender(pose, actor, model, type, buffers, buffer, reRender, partialTick, LightTexture.FULL_BRIGHT, overlay, r, g, b, a * ALPHA);
            return;
        }
        held = null;
        super.actuallyRender(pose, actor, model, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
        if (held == null || reRender) return;
        // drawn once the body is done: asking the buffers for the prop's own type mid-model ends the body's batch, and GeckoLib went on
        // writing the bones after the right arm into the prop's (the legs and hat in the flag's or hanky's colours)
        pose.pushPose();
        pose.last().pose().set(heldPose);
        pose.last().normal().set(heldNormal);
        FinaleProps.draw(pose, buffers, held, light, 1F);
        pose.popPose();
    }

    /** The prop in the right fist, and where, caught while the arm was drawn. */
    @org.jetbrains.annotations.Nullable private String held;
    private final org.joml.Matrix4f heldPose = new org.joml.Matrix4f();
    private final org.joml.Matrix3f heldNormal = new org.joml.Matrix3f();

    @Override
    public void renderRecursively(PoseStack pose, FinaleActorEntity actor, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float r, float g, float b,
                                  float a) {
        super.renderRecursively(pose, actor, bone, type, buffers, buffer, reRender, partialTick, light, overlay, r, g, b, a);
        if (reRender) return;
        String held = ghost ? "" : actor.holding();
        if (held.equals("candle") && bone.getName().equals("flame")) {
            // the flame's tip, for OfrendaScript's flame particles
            pose.pushPose();
            RenderUtils.prepMatrixForBone(pose, bone);
            org.joml.Vector4f tip = new org.joml.Vector4f(bone.getPivotX() / 16F, (bone.getPivotY() + 1.5F) / 16F, bone.getPivotZ() / 16F, 1F).mul(pose.last().pose());
            actor.flameView = new org.joml.Vector3f(tip.x, tip.y, tip.z);
            pose.popPose();
        }
        if (!held.isEmpty() && !held.startsWith("candle") && !held.equals("taco") && bone.getName().equals("arm_r")) {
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
            heldPose.set(pose.last().pose());
            heldNormal.set(pose.last().normal());
            this.held = held;
            pose.popPose();
        }
    }

    private static final java.util.Set<String> SEEN = new java.util.HashSet<>();

    /** The engine's Actor.draw swallows anything a renderer throws: say it once here, or an actor stuck mid-animation never shows why. */
    @Override
    public void render(FinaleActorEntity actor, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        try {
            super.render(actor, yaw, partialTick, pose, buffers, light);
        } catch (RuntimeException | Error x) {
            if (SEEN.add(x.getClass().getName() + x.getMessage())) com.groid.papon.PaponMod.LOG.error("[finale] actor {} ({}) failed to draw", actor.clip(), actor.isGhost() ? "ghost" : "mourner", x);
            throw x;
        }
    }
}
