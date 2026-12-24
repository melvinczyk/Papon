package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.entity.WanderingPaponEntity;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * The Wandering Papon, and his mouth (2026-12-23, the user: "make the little papon have its mouth move like how the mariachi does"; the band's rig,
 * tools/gen_model.py): the lips follow the shapes of a recorded line ({@link BossFace#lips}), or flap to his babble. Set every frame: no
 * animation keys them.
 */
public class WanderingPaponModel extends DefaultedEntityGeoModel<WanderingPaponEntity> {
    public WanderingPaponModel() { super(PaponMod.id("wandering_papon")); }

    @Override
    public void setCustomAnimations(WanderingPaponEntity papon, long instanceId, AnimationState<WanderingPaponEntity> state) {
        super.setCustomAnimations(papon, instanceId, state);
        float partial = state.getPartialTick();
        VoiceLines.Line line = papon.talking();
        double t = line == null ? -1 : papon.talkTime(partial);
        if (line != null && t >= 0 && t <= line.length() + 0.1) {
            BossFace.Lips l = BossFace.lips(line, t);
            BossFace.mouth(getAnimationProcessor(), Math.min(l.open(), 2.2F), l.width(), l.teeth(), l.tongue());
            return;
        }
        float open = 0;
        if (papon.isBabbling()) {
            // two waves that never meet: syllables that never repeat (CrowdModel's jaw)
            float at = papon.tickCount + partial;
            open = 2.0F * Math.max(0F, Mth.sin(at * 1.9F) * 0.6F + Mth.sin(at * 0.73F + 1.3F) * 0.4F);
        }
        BossFace.mouth(getAnimationProcessor(), open, 1 - 0.06F * open, 1, 0.5F);
    }
}
