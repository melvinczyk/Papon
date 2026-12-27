package com.groid.papon.boss;

import com.groid.papon.registry.ModBlocks;
import com.groid.papon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hung from the sky (boss/Losa): a round of the arena's floor, torn up by El Gigante and held over it with whoever is in the fight on top. Everything it does is worked out from two times (when it began, when it
 * was let go), the same on both sides. It carries whoever is on it up and down (they ride it); held still, what they stand on is {@code arena_barrier} under the picture of it.
 */
public class LosaEntity extends Entity {
    private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(LosaEntity.class, EntityDataSerializers.INT), DROP = SynchedEntityData.defineId(LosaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(LosaEntity.class, EntityDataSerializers.FLOAT);
    /** The dance's (boss/Baile): the whole of the great skull, held still, nobody hitting it. */
    private static final EntityDataAccessor<Boolean> CALM = SynchedEntityData.defineId(LosaEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far out that one goes; how far in front of him its middle is; the time it stops at. */
    public static final double STAGE = 12, STAGE_FWD = 22;
    static final int STILL = 140;

    /** How far out it goes; how high it is held; how far in front of El Gigante its middle is. */
    public static final double R = 9.4, H = 29, FWD = 19;
    /** His fingers into the floor; up it comes; held; how long it falls. */
    public static final int PLUNGE = 34, LIFT = 48, UP = 98, FALL = 20, LAST = 440;
    /** His hand down on one half of it: when, and which half (1 his right). */
    public static final int[][] SLAPS = {{176, 1}, {296, -1}, {412, 1}};
    /** His teeth over the near edge. */
    public static final int[] BITES = {240, 354};
    /** How long before, it is to be seen coming. */
    public static final int TELL = 28;
    /** What is left of a side he has broken off, and of the near edge he has bitten. */
    private static final double SIDE = 5.6, NEAR = 6.2;

    private boolean stale, laid, open;

    public LosaEntity(EntityType<? extends LosaEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static LosaEntity create(ServerLevel level, Vec3 at, float yaw) {
        LosaEntity e = new LosaEntity(ModEntities.LOSA.get(), level);
        e.moveTo(at.x, at.y, at.z, 0, 0);
        e.entityData.set(YAW, yaw);
        e.entityData.set(START, (int) (level.getGameTime() & 0x7FFFFFFF));
        return e;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(START, 0);
        entityData.define(DROP, 0);
        entityData.define(YAW, 0F);
        entityData.define(CALM, false);
    }

    // ------------------------------------------------------------------ what it does, by time

    public float time(float partial) { return calmed() ? Math.min(STILL, since(entityData.get(START), partial)) : since(entityData.get(START), partial); }

    void calm() { entityData.set(CALM, true); }

    public boolean calmed() { return entityData.get(CALM); }

    public double wide() { return calmed() ? STAGE : R; }

    /** Whether there is any of this one left there. */
    public boolean has(double r, double f, float t) { return calmed() ? r * r + f * f <= STAGE * STAGE : solid(r, f, t); }

    private float since(int then, float partial) {
        long d = ((level().getGameTime() & 0x7FFFFFFFL) - then) & 0x7FFFFFFFL;
        return d > (1L << 30) ? 0 : d + partial;
    }

    /** Ticks since it was let go, or -1. */
    public float falling(float partial) { return entityData.get(DROP) == 0 ? -1 : since(entityData.get(DROP), partial); }

    public void drop() { if (entityData.get(DROP) == 0) entityData.set(DROP, Math.max(1, (int) (level().getGameTime() & 0x7FFFFFFF))); }

    public double height(float partial) {
        float f = falling(partial);
        return f >= 0 ? H * (1 - Mth.square(Mth.clamp(f / FALL, 0, 1))) : height(time(partial), 0);
    }

    /** ...held up by him (nobody has let go). */
    static double height(float t, int none) {
        double k = ease((t - LIFT) / (UP - LIFT));
        return H * k + (t > LIFT && t < UP ? 0.25 * Math.sin(t * 1.7) * (1 - k) : 0);
    }

    static double ease(double k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** How far over it is tipped, {toward his right, toward him}: -1 .. 1 each. */
    public static double[] tilt(float t) {
        double side = 0, near = 0;
        for (int[] s : SLAPS) side += s[1] * hold(t - s[0], TELL, 14);
        for (int b : BITES) near += hold(t - b, TELL - 2, 16);
        return new double[]{side, near};
    }

    private static double hold(float t, int before, int after) { return t < -before || t > after ? 0 : t < 0 ? ease((t + before) / 14.0) : 1 - ease(t / after); }

    /** Which half is coming down on ({@code 1 / -1}, 0 none), or 2: his teeth; and how far along it is (0..1). */
    public static float[] coming(float t) {
        for (int[] s : SLAPS) if (t >= s[0] - TELL && t < s[0]) return new float[]{s[1], (t - s[0] + TELL) / TELL};
        for (int b : BITES) if (t >= b - TELL && t < b) return new float[]{2, (t - b + TELL) / TELL};
        return new float[]{0, 0};
    }

    /** Whether {@code coming}'s blow takes this place on it ({@code r} toward his right, {@code f} away from him). */
    public static boolean struck(int what, double r, double f) { return what == 2 ? f < -2.6 : r * what > 0.5; }

    /** Whether there is any of it left there. */
    public static boolean solid(double r, double f, float t) {
        if (r * r + f * f > R * R) return false;
        for (int[] s : SLAPS) if (t >= s[0] && r * s[1] > SIDE) return false;
        for (int b : BITES) if (t >= b && f < -NEAR) return false;
        return true;
    }

    /** How far out its edge is on that side now: where his hand holds it. */
    static double edge(int side, float t) {
        for (int[] s : SLAPS) if (t >= s[0] && s[1] == side) return SIDE;
        return R - 0.6;
    }

    /** How far his head is over the edge (0..1). */
    static double bite(float t) {
        double k = 0;
        for (int b : BITES) k = Math.max(k, t < b - 6 ? -0.25 * ease((t - b + TELL) / 14.0) : t < b ? -0.25 + 1.25 * ease((t - b + 6) / 6.0) : 1 - ease((t - b - 6) / 14.0));
        return t < BITES[0] - TELL ? 0 : k;
    }

    /** El Gigante's hand on side {@code side}, from the middle of it: {toward his right, up, away from him}, and how much it is where he rests it otherwise. */
    static double[] hand(int side, float t, double fall, boolean calm) {
        if (calm) t = Math.min(t, STILL);
        double grip = calm ? STAGE - 0.1 : edge(side, t) + 0.5;
        if (t < PLUNGE) {
            double up = ease(t / 24.0), down = Mth.clamp((t - 26) / (PLUNGE - 26.0), 0, 1);
            return new double[]{side * ((calm ? STAGE : R) + 0.4), 13 * up * (1 - down * down) - 0.5 * down, 0, 1 - up};
        }
        // (the dance's: from under it, so that nothing of it is between you and him)
        if (calm) {
            double u = ease((t - LIFT) / 30.0);
            return new double[]{side * (STAGE + 1.6 * u), (fall >= 0 ? H * (1 - Mth.square(Mth.clamp(fall / FALL, 0, 1))) + 0.9 : height(t, 0) - 0.7) - 3.4 * u * (fall >= 0 ? 1 - Mth.clamp(fall / FALL, 0, 1) : 1), 0, 0};
        }
        double h = fall >= 0 ? H * (1 - Mth.square(Mth.clamp(fall / FALL, 0, 1))) + 0.9 : height(t, 0) - 0.7;
        double out = side * grip, y = h, z = 0;
        if (fall < 0) for (int[] s : SLAPS) {
            float k = t - s[0];
            if (s[1] != side || k < -TELL || k > 26) continue;
            if (k < -7) {
                double q = ease((k + TELL) / 14.0);
                out = Mth.lerp(q, side * grip, side * 6.5);
                y = h + 14 * q + 0.3 * Math.sin(t * 1.9) * q;
            } else if (k < 0) {
                double q = (k + 7) / 7.0;
                out = side * Mth.lerp(q, 6.5, 4.6);
                y = h + 14 * (1 - q * q) + 1.5 * q * q;
            } else {
                double q = ease((k - 8) / 18.0);
                out = Mth.lerp(q, side * 4.6, side * grip);
                y = Mth.lerp(q, h + 1.5, h) + 3 * Math.sin(Math.PI * q);
            }
        }
        return new double[]{out, y, z, 0};
    }

    // ------------------------------------------------------------------ on it

    public Vec3 forward() { return Vec3.directionFromRotation(0, entityData.get(YAW)); }

    public Vec3 right() {
        Vec3 f = forward();
        return new Vec3(-f.z, 0, f.x);
    }

    /** {toward his right, away from him} from its middle. */
    public double[] on(double x, double z) {
        Vec3 f = forward(), r = right();
        double dx = x - getX(), dz = z - getZ();
        return new double[]{dx * r.x + dz * r.z, dx * f.x + dz * f.z};
    }

    public boolean solidAt(double x, double z, float t) {
        double[] p = on(x, z);
        return has(p[0], p[1], t);
    }

    /** {@code p} brought in over what is left of it. */
    Vec3 inside(Vec3 p, double margin) {
        float t = time(0);
        double x = p.x - getX(), z = p.z - getZ();
        for (int i = 0; i < 40; i++) {
            double l = Math.hypot(x, z), k = l < 0.01 ? 1 : (l + margin) / l;
            if (solidAt(getX() + x * k, getZ() + z * k, t)) break;
            x *= 0.92;
            z *= 0.92;
        }
        return new Vec3(getX() + x, getY() + H, getZ() + z);
    }

    /** Whether it has whoever rides it in its keeping (they cannot climb down). */
    boolean holding() { return !open && isAlive(); }

    void takeOn(LivingEntity e) {
        e.stopRiding();
        e.startRiding(this, true);
    }

    void letOff() {
        open = true;
        ejectPassengers();
        open = false;
    }

    @Override
    protected boolean canAddPassenger(Entity e) { return e instanceof LivingEntity; }

    @Override
    protected void positionRider(Entity p, MoveFunction move) {
        double dx = p.getX() - getX(), dz = p.getZ() - getZ(), l = Math.hypot(dx, dz), most = wide() - 2.2;
        double k = l <= most ? 1 : Math.max(most, l - 0.7) / l;
        move.accept(p, getX() + dx * k, getY() + height(0) + 0.02, getZ() + dz * k);
        p.fallDistance = 0;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) { return new Vec3(e.getX(), getY() + height(0) + 0.1, e.getZ()); }

    @Override
    public boolean shouldRiderSit() { return false; }

    // ------------------------------------------------------------------ what they stand on

    /** Lays what is left of it to stand on, and takes away what is not. */
    void lay(boolean there) {
        if (!(level() instanceof ServerLevel level) || !there && !laid) return;
        laid = there;
        float t = time(0);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = Mth.floor(getY() + H + 0.01) - 1, n = Mth.ceil(wide()) + 1;
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            p.set(Mth.floor(getX()) + i, y, Mth.floor(getZ()) + j);
            boolean want = there && solidAt(p.getX() + 0.5, p.getZ() + 0.5, t), is = level.getBlockState(p).is(ModBlocks.ARENA_BARRIER.get());
            if (want && !is && level.getBlockState(p).isAir()) level.setBlock(p, ModBlocks.ARENA_BARRIER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            else if (!want && is) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (stale) {
            // (left in the save by a server that went down in the middle of it: nothing to stand on in the empty sky)
            laid = true;
            lay(false);
            discard();
            return;
        }
        if (tickCount > (calmed() ? 1500 : 900)) discard();
    }

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide && why.shouldDestroy()) {
            open = true;
            lay(false);
        }
        super.remove(why);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { stale = true; }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double d) { return true; }

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(60); }

    /** Whether {@code p} is up on it. */
    public boolean carries(Player p) { return p.getY() > getY() + H - 1.2 && p.getY() < getY() + H + 6 && Math.hypot(p.getX() - getX(), p.getZ() - getZ()) < wide() + 1.5; }
}
