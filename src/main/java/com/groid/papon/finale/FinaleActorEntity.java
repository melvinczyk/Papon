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
import software.bernie.geckolib.core.object.PlayState;

import javax.annotation.Nullable;

/**
 * An actor in the finale (docs/FINALE.md): his ghost (finale_ghost) or one of the Papons who mourn him
 * (finale_mourner, the customers' rig). Scenery the director ({@link OfrendaScene}) moves by hand: no AI, no gravity, never saved.
 * His ghost is blue, winged and legless: he floats (finale_ghost; animations papon_finale.animation.json,
 * tools/gen_finale_anims.py); the mourners are customer Papons with faces (finale_mourner: tools/gen_finale_mourner.py; animations
 * papon_mourner.animation.json, tools/gen_finale_anims.py).
 * The director names a clip (played with its own loop setting) and where to be; the
 * actor walks there in a straight line at the speed it is given.
 */
public class FinaleActorEntity extends TacoNpc {
    private static final EntityDataAccessor<String> DATA_CLIP = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.STRING);
    /** Mourners: which hat (0 none, 1 sombrero, 2 cap) and how big (percent). */
    private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.INT);
    /** The prop in a mourner's right hand (a finale prop's name: flag, hanky, flower, plate), "" for none. */
    private static final EntityDataAccessor<String> DATA_HOLD = SynchedEntityData.defineId(FinaleActorEntity.class, EntityDataSerializers.STRING);

    /** Client: its face this frame (finale/OfrendaFace), set by the scene before it is drawn (client/FinaleFace). */
    @Nullable public transient OfrendaFace.Face face;
    /** Client: the acting on top of its clip this frame (finale/Acting), set with the face. */
    @Nullable public transient Acting.Add acting;
    /** Client: where its lit candle's flame was drawn last frame, in the frame's view space (null: no lit candle). */
    @Nullable public transient org.joml.Vector3f flameView;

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
        entityData.define(DATA_HOLD, "");
    }

    public String holding() { return entityData.get(DATA_HOLD); }

    public void hold(String prop) { entityData.set(DATA_HOLD, prop); }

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
        controllers.add(new com.groid.cine.perform.ClipController<>(this, "main", (int) Ofrenda.BLEND, this::animate).setSoundKeyframeHandler(this::onSoundCue));
    }

    private static final java.util.Set<String> STUCK = new java.util.HashSet<>();
    /** The scene's time now and when the script has the clip asked for starting (OfrendaScript.dress): where a cold start picks it up. */
    public transient float sceneTime, clipFrom;
    private final com.groid.cine.perform.ClipDriver driver = new com.groid.cine.perform.ClipDriver((int) Ofrenda.BLEND);

    /**
     * The engine's ClipDriver, shared with the simulator's actors (2026-12-18, the user: "none of their limbs move": a controller fallen to
     * STOPPED is built again).
     */
    private PlayState animate(AnimationState<FinaleActorEntity> event) {
        String clip = clip();
        return driver.drive(event, clip, stateId(), sceneTime - clipFrom, isGhost() ? "animation.papon_finale." : "animation.papon_mourner.",
                c -> { if (STUCK.add(c)) com.groid.papon.PaponMod.LOG.warn("[finale] {} controller stopped on {}: restarted", isGhost() ? "ghost" : "mourner", c); });
    }
}
