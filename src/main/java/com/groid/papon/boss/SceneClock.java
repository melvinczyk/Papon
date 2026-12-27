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
 * is, with slow time of its own), nothing changes. (2026-12-26) In the fight too now, or the blade came down three ticks after it had hit you.
 */
final class SceneClock extends AnimationController<PaponBossEntity> {
    /** A blow makes up its three ticks in the wind-up, so quicker than a scene does. */
    private static final double RATE = 0.6, NEAR = 0.5, FAR = 12, QUICK = 0.9;
    private RawAnimation clip;
    private BossState state;
    private int from;
    private boolean late;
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
            // (the phase started again: the scene's clip from its last line on)
            late = (state == BossState.CHUG || state == BossState.P3_DANCE) && t > 40;
            // (a leap is taken up in the air when it was not him who jumped: P2, the van)
            from = late || t <= 8 || state == BossState.LEAP && !falling() ? 0 : t;
        }
        double past = tick - last;
        last = tick;
        if (past > 0 && !shouldResetTick && follows()) {
            double behind = animatable.ticksInState() + partial - from - (tick - tickOffset);
            // (what goes round and round: the same stride of the same lap)
            int lap = lap(state);
            if (lap > 0) behind -= lap * Math.round(behind / lap);
            if (Math.abs(behind) > (rate() == RATE ? FAR : FAR / 2)) tickOffset -= behind;
            else if (Math.abs(behind) > NEAR) tickOffset -= Mth.clamp(behind, -past * rate(), past * rate());
        }
        return super.adjustTick(tick);
    }

    /** How long a loop is that keeps time (its clip's length), or 0. (Risen he blinks quicker than the clip goes round.) */
    private int lap(BossState s) { return s == BossState.BLINK && !animatable.ascendedFight() ? PaponBossEntity.BLINK_LAP : s == BossState.STALL_IDLE ? StallScene.IDLE : s == BossState.STALL_ORDER ? StallScene.ORDER : 0; }

    private double rate() { return state.cutscene() || state.host() || state.stall() || late ? RATE : QUICK; }

    /** The way down is a clip of its own. */
    private boolean falling() { return currentRawAnimation.getAnimationStages().get(0).animationName().endsWith("leap_dive"); }

    private boolean follows() {
        BossState now = animatable.getBossState();
        return animationState == State.RUNNING && now == state && (now.cutscene() || now.host() || now.stall() || late || now.duration > 0 || now == BossState.LEAP || Espada.mine(now) || lap(now) > 0) && !now.theEnd() && getAnimationSpeed() == 1
                && currentAnimation != null && (currentAnimation.loopType() != Animation.LoopType.LOOP || lap(now) > 0) && clip != null && clip.getAnimationStages().size() == 1;
    }
}
