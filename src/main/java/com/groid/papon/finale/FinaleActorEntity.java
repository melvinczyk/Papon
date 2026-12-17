package com.groid.papon.finale;

import com.groid.papon.entity.Speech;
import com.groid.papon.entity.npc.TacoNpc;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import javax.annotation.Nullable;

/**
 * An actor in the finale (docs/FINALE.md): his ghost (finale_ghost, the taquero's rig) or one of the Papons who mourn him
 * (finale_mourner, the customers' rig). Scenery the director ({@link OfrendaScene}) moves by hand: no AI, no gravity, never saved.
 * His ghost is Ascended Papon (papon_ascended, as he fought in phase three, wings and all; animations papon_finale.animation.json,
 * tools/gen_finale_anims.py); the mourners are customer Papons with faces (finale_mourner: tools/gen_finale_mourner.py; animations
 * papon_mourner.animation.json, tools/gen_finale_anims.py).
 * The director names a clip (played with its own loop setting) and where to be; the
 * actor walks there in a straight line at the speed it is given.
 */
public class FinaleActorEntity extends TacoNpc {
    private static final EntityDataAccessor<String> DATA_CLIP = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.STRING);
    /** Mourners: which hat (0 none, 1 sombrero, 2 cap) and how big (percent). */
    private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.INT);
    /** The ghost: the FINALE ticket's ghost is in his left hand (drawn there by the renderer). */
    private static final EntityDataAccessor<Boolean> DATA_TICKET = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.BOOLEAN);
    /** The prop in a mourner's right hand (a finale prop's name: flag, hanky, flower, plate), "" for none. */
    private static final EntityDataAccessor<String> DATA_HOLD = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.STRING);

    /** Client: its face this frame (finale/OfrendaFace), set by the scene before it is drawn (client/FinaleFace). */
    @Nullable public transient OfrendaFace.Face face;

    @Nullable private Vec3 goal;
    private double speed;
    @Nullable private String arriveClip;

    public FinaleActorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        setInvulnerable(true);
        setSilent(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CLIP, "");
        entityData.define(DATA_LOOK, 100);
        entityData.define(DATA_TICKET, false);
        entityData.define(DATA_HOLD, "");
    }

    public String holding() { return entityData.get(DATA_HOLD); }

    public void hold(String prop) { entityData.set(DATA_HOLD, prop); }

    public boolean holdsTicket() { return entityData.get(DATA_TICKET); }

    public void holdTicket(boolean on) { entityData.set(DATA_TICKET, on); }

    public boolean isGhost() { return getType() == com.groid.papon.registry.ModEntities.FINALE_GHOST.get(); }

    public String clip() { return entityData.get(DATA_CLIP); }

    /** Plays animation {@code name} (without its file prefix) from its start. */
    public void play(String name) {
        entityData.set(DATA_CLIP, name);
        setStateId(stateId() + 1);
    }

    /** Hat and size, for a mourner. */
    public void look(int hat, int percent) { entityData.set(DATA_LOOK, hat * 1000 + percent); }

    public int hat() { return entityData.get(DATA_LOOK) / 1000; }

    public float size() { return entityData.get(DATA_LOOK) % 1000 / 100F; }

    /** Faces {@code yaw} now. */
    public void turn(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        yRotO = yaw;
        yBodyRotO = yaw;
    }

    /** Stand here, facing {@code yaw}. */
    public void put(Vec3 at, float yaw) {
        goal = null;
        moveTo(at.x, at.y, at.z, yaw, 0);
        turn(yaw);
    }

    /** Walk to {@code to} at {@code blocksPerTick}, playing {@code walkClip}, then {@code thenClip} (null: keep walking it). */
    public void walk(Vec3 to, double blocksPerTick, String walkClip, @Nullable String thenClip) {
        goal = to;
        speed = blocksPerTick;
        arriveClip = thenClip;
        if (!walkClip.equals(clip())) play(walkClip);
    }

    public boolean arrived() { return goal == null; }

    /** Into the passenger seat of {@code van} (the only thing an actor ever rides). */
    public void board(CaravanEntity van) {
        goal = null;
        startRiding(van, true);
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return vehicle instanceof CaravanEntity && super.startRiding(vehicle, true);
    }

    @Override
    protected void serverStep(ServerLevel level) {
        if (goal == null || isPassenger()) return;
        Vec3 d = goal.subtract(position());
        double len = d.length();
        if (len <= speed) {
            setPos(goal);
            goal = null;
            if (arriveClip != null) play(arriveClip);
            return;
        }
        Vec3 step = d.scale(speed / len);
        setPos(position().add(step));
        if (d.horizontalDistanceSqr() > 1.0E-4) {
            float want = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            turn(Mth.approachDegrees(getYRot(), want, 12F));
        }
        if (tickCount % (isGhost() ? 9 : 11) == 0 && !isGhost()) playSound(SoundEvents.WOOL_STEP, 0.25F, 1.3F);
    }

    @Override
    protected Speech.Voice voice() { return new Speech.Voice(SoundEvents.WOOL_STEP, 1.4F, 0F); }

    // the director owns them: nothing of them outlives a scene
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override protected void registerGoals() {}

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::animate).setSoundKeyframeHandler(this::onSoundCue));
    }

    private int playedId = -1;
    private String playedClip = "";

    private PlayState animate(AnimationState<FinaleActorEntity> event) {
        String clip = clip();
        if (clip.isEmpty()) return PlayState.STOP;
        if (playedId != stateId()) {
            // the same clip asked for again starts over; a new one blends in from the last
            if (clip.equals(playedClip)) event.getController().forceAnimationReset();
            playedId = stateId();
            playedClip = clip;
        }
        return event.setAndContinue(RawAnimation.begin().thenPlay((isGhost() ? "animation.papon_finale." : "animation.papon_mourner.") + clip));
    }
}
