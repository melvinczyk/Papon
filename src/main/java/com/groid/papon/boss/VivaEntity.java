package com.groid.papon.boss;

import com.groid.papon.block.ArenaBarrierBlock;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Inside the serpent (boss/Viva): the two of them one, wound once round whoever is in the fight, its tail in the floor and its head nineteen blocks up over it. All of it is worked out from when it began,
 * the same on both sides: {@code u} is how far along its back, 0 where it comes out of the floor. What they run on is {@code arena_barrier} under the picture of its back.
 */
public class VivaEntity extends Entity {
    private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(VivaEntity.class, EntityDataSerializers.INT), DIR = SynchedEntityData.defineId(VivaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(VivaEntity.class, EntityDataSerializers.FLOAT);

    public static final double R = 17, UP = 19, HEAD = SkySerpentEntity.HEAD;
    /** From the floor to the back of its head. */
    public static final double LONG = 0.93 * Math.PI * 2 * R;
    /** Its back over the middle of it; how wide you can run on it, either side. */
    public static final double BACK = 2.9, WIDE = 3.4;
    /** How high a buck lifts its back, and how much of it either side of its top: a jump clears it. */
    public static final double HUMP = 0.95, HUMP_LONG = 2.7;
    /** Round you; tight; it is a road; the fire comes; it is over. */
    public static final int ROUND = 92, SHUT = 136, ROAD = 142, FIRE = 214, LAST = 700;
    /** It bucks, from its head down (jump it); it rolls (against it): when, and which way. */
    public static final int[] BUCKS = {226, 298, 366, 424, 484, 544, 604};
    public static final int[][] ROLLS = {{262, 1}, {338, -1}, {452, 1}, {512, -1}, {574, 1}};
    public static final double RUNS = 0.95;
    public static final int ROLL = 34;

    private boolean stale, laid;

    public VivaEntity(EntityType<? extends VivaEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static VivaEntity create(ServerLevel level, Vec3 at, double turn, int dir) {
        VivaEntity e = new VivaEntity(ModEntities.VIVA.get(), level);
        e.moveTo(at.x, at.y, at.z, 0, 0);
        e.entityData.set(START, (int) (level.getGameTime() & 0x7FFFFFFF));
        e.entityData.set(TURN, (float) turn);
        e.entityData.set(DIR, dir);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(START, 0);
        entityData.define(DIR, 1);
        entityData.define(TURN, 0F);
    }

    public float time(float partial) {
        long d = ((level().getGameTime() & 0x7FFFFFFFL) - entityData.get(START)) & 0x7FFFFFFFL;
        return d > (1L << 30) ? 0 : d + partial;
    }

    private static double ease(double k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** How wide it is wound. */
    public static double radius(float t) { return R + 9 * (1 - ease((t - ROUND - 6) / (SHUT - ROUND - 6.0))); }

    /** How far along it its snout is. */
    public static double snout(float t) { return Mth.lerp(ease(t / ROUND), -10, LONG + HEAD); }

    /** How high the back of it is there. */
    public static double back(double u) { return u < 0 ? u * 0.6 : UP * Math.min(1, u / LONG); }

    /** The buck going down it, there: 0..1. */
    public static double buck(double u, float t) {
        double b = 0;
        for (int s : BUCKS) if (t >= s && t < s + 124) b = Math.max(b, Math.exp(-Mth.square((u - LONG + RUNS * (t - s)) / HUMP_LONG)));
        return b;
    }

    /** How far over it is rolled: outward 1 .. inward -1. */
    public static double roll(float t) {
        for (int[] r : ROLLS) if (t >= r[0] && t < r[0] + ROLL) return r[1] * ease((t - r[0]) / 9.0) * ease((r[0] + ROLL - t) / 9.0);
        return 0;
    }

    /** How high the fire is in it. */
    public static double fire(float t) { return t < FIRE ? -1 : 0.15 + (UP - 3.5) * Math.pow(Mth.clamp((t - FIRE - 50) / (LAST - FIRE - 70.0), 0, 1), 1.15); }

    /** How much of its width there is there: its tail comes to a point. */
    public static double girth(double u) { return Mth.clamp(0.25 + (u + 14) / 22, 0.25, 1); }

    /** How far over it leans as it rolls (radians): no more than its back stays under your feet. */
    public static double lean(float t) { return 0.13 * roll(t); }

    /** Its back there, over the middle of it: what you walk on. */
    public Vec3 top(double u, float t) {
        double r = radius(t), a = entityData.get(TURN) + entityData.get(DIR) * u / R;
        return new Vec3(getX() + Math.cos(a) * r, getY() + back(u) + HUMP * buck(u, t) + breath(u, t), getZ() + Math.sin(a) * r);
    }

    /** (it breathes till it is a road: from then on its back is where your feet are) */
    private static double breath(double u, float t) { return 0.12 * Math.sin(t * 0.09 + u * 0.1) * Mth.clamp((ROAD - t) / 20.0, 0, 1); }

    /** Out from the middle of the coil, there. */
    public Vec3 out(double u) {
        double a = entityData.get(TURN) + entityData.get(DIR) * u / R;
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** The middle of it, {@code u} along. */
    public Vec3 at(double u, float t) {
        return top(u, t).add(0, -BACK, 0);
    }

    /** {how far along it, how far out from the middle of its back}. */
    public double[] on(double x, double z) {
        double dx = x - getX(), dz = z - getZ(), a = (Math.atan2(dz, dx) - entityData.get(TURN)) * entityData.get(DIR), full = Math.PI * 2;
        a = ((a % full) + full) % full;
        return new double[]{a * R, Math.hypot(dx, dz) - R};
    }

    /** Which way is up it, there. */
    public Vec3 along(double x, double z) {
        Vec3 out = new Vec3(x - getX(), 0, z - getZ()).normalize();
        return new Vec3(-out.z, 0, out.x).scale(entityData.get(DIR));
    }

    /** Whether somebody there is on its back. */
    public boolean carries(Vec3 p, float t) {
        double[] o = on(p.x, p.z);
        double y = p.y - getY();
        return t >= ROAD && Math.abs(o[1]) < WIDE * girth(o[0]) + 0.6 && y > 0.6 && Math.abs(y - back(o[0])) < 3;
    }

    // ------------------------------------------------------------------ what they run on

    void lay(boolean there) {
        if (!(level() instanceof ServerLevel level) || laid == there) return;
        laid = there;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = Mth.ceil(R + WIDE) + 1, floor = Mth.floor(getY() + 0.01);
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            double x = Mth.floor(getX()) + i + 0.5, z = Mth.floor(getZ()) + j + 0.5, o[] = on(x, z);
            if (Math.abs(o[1]) > WIDE * girth(o[0])) continue;
            // (a slope, not stairs: the last of each column is as much of a block as its back is there)
            int high = Math.max(1, (int) Math.round(back(o[0]) * 16)), up = (high + 15) / 16, part = high - (up - 1) * 16;
            // (as thick as it is: no getting in under its back)
            for (int k = Math.max(1, up - 4); k <= up; k++) {
                p.set(Mth.floor(x), floor - 1 + k, Mth.floor(z));
                if (there && level.getBlockState(p).isAir()) level.setBlock(p, ModBlocks.ARENA_BARRIER.get().defaultBlockState().setValue(ArenaBarrierBlock.HEIGHT, k == up ? part : 16), Block.UPDATE_CLIENTS);
                else if (!there && level.getBlockState(p).is(ModBlocks.ARENA_BARRIER.get())) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (stale) {
            laid = true;
            lay(false);
            discard();
            return;
        }
        if (time(0) > LAST + 60) discard();
    }

    @Override
    public void remove(RemovalReason why) {
        if (!level().isClientSide && why.shouldDestroy()) lay(false);
        super.remove(why);
    }

    /** (left in the save by a server that went down in the middle of it) */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        stale = true;
        entityData.set(TURN, tag.getFloat("Turn"));
        entityData.set(DIR, tag.getInt("Dir") < 0 ? -1 : 1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Turn", entityData.get(TURN));
        tag.putInt("Dir", entityData.get(DIR));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) { return true; }
}
