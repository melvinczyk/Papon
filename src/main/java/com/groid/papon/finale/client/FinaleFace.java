package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.finale.FinaleActorEntity;
import com.groid.papon.finale.OfrendaFace;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

import java.util.Map;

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
        OfrendaFace.Face face = actor.face;
        if (face == null) return;
        for (Map.Entry<String, OfrendaFace.Channel> e : face.bones().entrySet()) {
            CoreGeoBone b = getAnimationProcessor().getBone(e.getKey());
            if (b != null) set(b, e.getValue());
        }
    }

    /** A channel as GeckoLib applies a keyframe: rotation X and Y and position X mirrored, on top of the bone's rest rotation. */
    static void set(CoreGeoBone b, OfrendaFace.Channel c) {
        float rx = 0, ry = 0, rz = 0;
        if (b instanceof GeoBone g) {
            rx = g.getInitialSnapshot().getRotX();
            ry = g.getInitialSnapshot().getRotY();
            rz = g.getInitialSnapshot().getRotZ();
        }
        b.setRotX(rx - c.rx() * Mth.DEG_TO_RAD);
        b.setRotY(ry - c.ry() * Mth.DEG_TO_RAD);
        b.setRotZ(rz + c.rz() * Mth.DEG_TO_RAD);
        b.setPosX(-c.px());
        b.setPosY(c.py());
        b.setPosZ(c.pz());
        b.setScaleX(c.sx());
        b.setScaleY(c.sy());
        b.setScaleZ(c.sz());
    }
}
