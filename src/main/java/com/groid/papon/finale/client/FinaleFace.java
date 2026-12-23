package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.finale.FinaleActorEntity;
import com.groid.papon.finale.Posing;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * The finale's actors' model (his ghost: papon_ascended + papon_finale; a mourner: finale_mourner + papon_mourner), with their faces
 * set every frame from {@link OfrendaFace} (OfrendaScript hands each actor its face before it is drawn). The animations never key a
 * face bone, so the face is set whole, absolutely, after them: nothing piles up and nothing leaks from one actor to the next.
 */
public class FinaleFace extends GeoModel<FinaleActorEntity> {
    private final ResourceLocation geo, texture, animation;

    public FinaleFace(String model, String texture, String animations) {
        this.geo = PaponMod.id("geo/entity/" + model + ".geo.json");
        this.texture = PaponMod.id("textures/entity/" + texture + ".png");
        this.animation = PaponMod.id("animations/entity/" + animations + ".animation.json");
    }

    @Override public ResourceLocation getModelResource(FinaleActorEntity a) { return geo; }

    @Override public ResourceLocation getTextureResource(FinaleActorEntity a) { return texture; }

    @Override public ResourceLocation getAnimationResource(FinaleActorEntity a) { return animation; }

    @Override
    public void setCustomAnimations(FinaleActorEntity actor, long instanceId, AnimationState<FinaleActorEntity> state) {
        Posing.after(n -> getAnimationProcessor().getBone(n), actor.face, actor.acting);
    }
}
