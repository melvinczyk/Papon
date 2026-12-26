package com.groid.papon.boss;

import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.Map;

/**
 * His clips on the scene's clock. GeckoLib blends into a clip for a few ticks and only then starts it, and starts it only once he is drawn, so in a cutscene
 * every one of them ran three to seven ticks behind the camera, the sounds and the drawing (2026-12-25: he was still facing you when the shot of his back came).
 * Here a clip that is behind runs a little faster until it has caught up; far behind, it is put where it belongs. In the fight, and in his death (locked as it
 * is, with slow time of its own), nothing changes.
 */
final class SceneClock extends AnimationController<PaponBossEntity> {
    private static final double RATE = 0.6, NEAR = 0.5, FAR = 12;
    private RawAnimation clip;
    private BossState state;
    private int from;
    private double last;
    private float partial;

    SceneClock(PaponBossEntity him, int blend, AnimationStateHandler<PaponBossEntity> handler) { super(him, "main", blend, handler); }

    @Override
    public void process(CoreGeoModel<PaponBossEntity> model, AnimationState<PaponBossEntity> event, Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> was, double time, boolean crash) {
        partial = event.getPartialTick();
        super.process(model, event, bones, was, time, crash);
    }

    @Override
    protected double adjustTick(double tick) {
        if (currentRawAnimation != clip) {
            // (asked for as the state began, it began with it; later, when it was asked for)
            clip = currentRawAnimation;
            state = animatable.getBossState();
            int t = animatable.ticksInState();
            from = t <= 8 ? 0 : t;
        }
        double past = tick - last;
        last = tick;
        if (past > 0 && !shouldResetTick && follows()) {
            double behind = animatable.ticksInState() + partial - from - (tick - tickOffset);
            if (Math.abs(behind) > FAR) tickOffset -= behind;
            else if (Math.abs(behind) > NEAR) tickOffset -= Mth.clamp(behind, -past * RATE, past * RATE);
        }
        return super.adjustTick(tick);
    }

    private boolean follows() {
        BossState now = animatable.getBossState();
        return animationState == State.RUNNING && now == state && (now.cutscene() || now.host()) && !now.theEnd() && getAnimationSpeed() == 1
                && currentAnimation != null && currentAnimation.loopType() != Animation.LoopType.LOOP && clip != null && clip.getAnimationStages().size() == 1;
    }
}
