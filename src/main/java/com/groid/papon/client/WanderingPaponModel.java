package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.entity.WanderingPaponEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * The Wandering Papon, and his face (tools/gen_model.py): the lips follow the shapes of a recorded line ({@link BossFace#lips}); the rest is {@link NpcFace}'s.
 */
public class WanderingPaponModel extends DefaultedEntityGeoModel<WanderingPaponEntity> {
    public WanderingPaponModel() { super(PaponMod.id("wandering_papon")); }

    @Override
    public void setCustomAnimations(WanderingPaponEntity papon, long instanceId, AnimationState<WanderingPaponEntity> state) {
        super.setCustomAnimations(papon, instanceId, state);
        float partial = state.getPartialTick();
        VoiceLines.Line line = papon.talking();
        double t = line == null ? -1 : papon.talkTime(partial);
        BossFace.Lips lips = line != null && t >= 0 && t <= line.length() + 0.1 ? BossFace.lips(line, t) : null;
        // (the simulator's stands in no level: src/test/.../fight/Cast)
        if (papon.level() != null) NpcFace.papon(getAnimationProcessor(), papon, lips, partial);
        else if (lips != null) BossFace.mouth(getAnimationProcessor(), Math.min(lips.open(), 2.2F), lips.width(), lips.teeth(), lips.tongue());
        else BossFace.mouth(getAnimationProcessor(), 0, 1, 1, 0.5F);
    }
}
