package com.groid.papon.boss;

import com.groid.papon.PaponMod;
import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import net.minecraft.core.NonNullList;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * El Trompo: his spit of al pastor (boss/Cocina brings it). Out from behind his back and over his head, both of them on his own clock ({@link #carry}: the clip's); down, and it stands
 * there turning, a knife on a rail round it. Every couple of seconds the knife goes to the top of its rail, glints, and comes down: a slab goes along the ground at you, then three
 * abreast, then eight all round. Jump them.
 *
 * <p>It takes a number of blows, not of damage: whatever you swing. A blow while the knife is up there glinting ({@link #PARRY} ticks) and the slab goes to him.
 */
public class TrompoEntity extends LivingEntity {
    /** How much bigger than its model it stands. */
    public static final float SIZE = 1.15F;
    /** Between two cuts (sooner when half of it is gone); the knife goes up; from here on a blow sends it back; it comes down. */
    public static final int EVERY = 44, HURRIED = 32, UP = 20, PARRY = 13;
    private static final int LIFE = 320, BLOWS = 7, MORE = 3, FALL = 16;

    private static final EntityDataAccessor<Integer> DATA_HIM = SynchedEntityData.defineId(TrompoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STANDS = SynchedEntityData.defineId(TrompoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_LEFT = SynchedEntityData.defineId(TrompoEntity.class, EntityDataSerializers.FLOAT);
    /** Ticks to the next cut (counted down on both sides, put right by the server), and where the knife is round it. */
    private static final EntityDataAccessor<Integer> DATA_CUT = SynchedEntityData.defineId(TrompoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_KNIFE = SynchedEntityData.defineId(TrompoEntity.class, EntityDataSerializers.FLOAT);

    private int blows = BLOWS, had = BLOWS, stood, cuts, orphan;
    private final Map<UUID, Integer> struck = new HashMap<>();
    /** (Drawn: client/TrompoRenderer.) How far round it has turned, the knife's way round; as they were a tick ago. */
    public float spin, spinWas, knife, knifeWas;
    /** Ticks since it came down, since it was last hit on the knife, on this side. */
    public int standing;

    public TrompoEntity(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_HIM, -1);
        entityData.define(DATA_STANDS, false);
        entityData.define(DATA_LEFT, 1F);
        entityData.define(DATA_CUT, EVERY);
        entityData.define(DATA_KNIFE, 0F);
    }

    // ------------------------------------------------------------------ in his hands

    void carriedBy(PaponBossEntity him, int players) {
        entityData.set(DATA_HIM, him.getId());
        had = blows = BLOWS + MORE * (players - 1);
        Vec3 at = him.position();
        moveTo(at.x, at.y, at.z, him.getYRot(), 0);
        yBodyRot = yHeadRot = him.getYRot();
    }

    @Nullable
    public PaponBossEntity him() { return level().getEntity(entityData.get(DATA_HIM)) instanceof PaponBossEntity b ? b : null; }

    public boolean stands() { return entityData.get(DATA_STANDS); }

    /** How much of it there still is, 0 .. 1. */
    public float left() { return entityData.get(DATA_LEFT); }

    /** Ticks to the next cut. */
    public int cut() { return entityData.get(DATA_CUT); }

    private static final float[][] CARRY = {
            // his tick, ahead of him, up, leaning (degrees, + forward), how much of it is out (it sits on his head, its legs either side of it, a hand to each: tools/move_view.py)
{4, -1.0F, 0.1F, -20, 0.05F}, {9, -1.2F, 0.5F, -34, 0.8F}, {14, -0.35F, 1.95F, -16, 1}, {18, -0.48F, 1.72F, -14, 1}, {22, -1.05F, 1.5F, -34, 1}, {24, 0.35F, 2.2F, 6, 1}, {Cocina.SLAM, 2.2F, 0, 0, 1}};

    /** Where it is at his tick {@code t}: ahead of him and up (blocks), leaning (degrees), how much of it is out of wherever he keeps it. */
    public static float[] carry(float t) {
        int i = 0;
        while (i < CARRY.length - 2 && t > CARRY[i + 1][0]) i++;
        float[] a = CARRY[i], b = CARRY[i + 1];
        float u = Mth.clamp((t - a[0]) / (b[0] - a[0]), 0, 1);
        u = i >= CARRY.length - 3 ? u * u : u * u * (3 - 2 * u);
        float[] o = new float[4];
        for (int k = 0; k < 4; k++) o[k] = Mth.lerp(u, a[k + 1], b[k + 1]);
        return o;
    }

    /** Where he is going to put it. */
    Vec3 spot() {
        PaponBossEntity b = him();
        if (b == null) return position();
        Vec3 at = b.position().add(Vec3.directionFromRotation(0, b.getYRot()).scale(CARRY[CARRY.length - 1][1]));
        return new Vec3(at.x, b.groundY(at), at.z);
    }

    void plant() {
        Vec3 at = spot();
        setPos(at.x, at.y, at.z);
        entityData.set(DATA_STANDS, true);
        entityData.set(DATA_CUT, 34);
    }

    // ------------------------------------------------------------------ on its feet

    @Override
    public void tick() {
        super.tick();
        PaponBossEntity b = him();
        if (!stands()) {
            if (b != null) {
                float[] c = carry(b.ticksInState());
                Vec3 at = b.position().add(Vec3.directionFromRotation(0, b.getYRot()).scale(c[0])).add(0, c[1], 0);
                setPos(at.x, at.y, at.z);
                setYRot(b.getYRot());
                yBodyRot = yHeadRot = getYRot();
            }
            if (!level().isClientSide && (b == null || b.getBossState() != BossState.TROMPO)) discard();
            return;
        }
        standing++;
        spinWas = spin;
        knifeWas = knife;
        spin += (left() < 0.5F ? 17 : 10) * Mth.clamp((standing - 4) / 24F, 0, 1);
        knife = Mth.rotLerp(0.25F, knife, entityData.get(DATA_KNIFE));
        if (level() instanceof ServerLevel level) stand(level, b);
        else if (isAlive()) {
            if (cut() > 0) entityData.set(DATA_CUT, cut() - 1);
            smoke();
        }
    }

    /** The fat on the fire. */
    private void smoke() {
        if (tickCount % 3 != 0) return;
        double a = Math.toRadians(yBodyRot) + Math.PI, x = getX() - Math.sin(a) * 0.75, z = getZ() + Math.cos(a) * 0.75;
        level().addParticle(new com.groid.papon.fx.FxOptions(com.groid.papon.registry.ModParticles.SMOKE.get(), -1, 0.4F, 2.2F, 0xD8CEC2, 0.35F, 26, 0), true, x, getY() + 1.2 + random.nextDouble() * 2, z, 0, 0.05, 0);
        if (random.nextInt(3) == 0) level().addParticle(net.minecraft.core.particles.ParticleTypes.LAVA, x, getY() + 1.4 + random.nextDouble() * 1.4, z, 0, 0, 0);
    }

    private void stand(ServerLevel level, @Nullable PaponBossEntity b) {
        if (!isAlive()) return;
        if (b == null || !b.isAlive()) {
            if (++orphan > 10) over(level);
            return;
        }
        if (++stood > LIFE) {
            over(level);
            return;
        }
        LivingEntity target = b.getTarget() != null && b.hittable(b.getTarget()) ? b.getTarget() : level.getNearestPlayer(getX(), getY(), getZ(), 24, e -> e instanceof LivingEntity l && b.hittable(l));
        int cut = cut() - 1;
        entityData.set(DATA_CUT, cut);
        if (target != null && cut > 4) entityData.set(DATA_KNIFE, way(target.position()));
        if (cut == PARRY) {
            sound(level, "tell", 1.8F, 1.15F);
            Fx.glint(level, knifeAt(1), 1.1F, 0xFFF2C0);
        }
        if (cut > 0) return;
        Vec3 from = position().add(0, 0.12, 0);
        sound(level, "trompo_cut", 1.7F, 0.95F + random.nextFloat() * 0.1F);
        if (target != null) {
            float to = way(b.predict(target, (int) Math.min(10, distanceTo(target) / SPEED * 0.5)));
            switch (cuts++ % 3) {
                case 0 -> slab(level, b, from, to, false);
                case 1 -> { for (int i = -1; i <= 1; i++) slab(level, b, from, to + i * 26, false); }
                default -> { for (int i = 0; i < 8; i++) slab(level, b, from, to + 22.5F + i * 45, false); }
            }
        }
        entityData.set(DATA_CUT, left() < 0.5F ? HURRIED : EVERY);
    }

    private static final double SPEED = 0.62;

    /** The way to it from here, as a yaw. */
    private float way(Vec3 at) { return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90F; }

    /** The knife ({@code up}: 1 the top of its rail). */
    private Vec3 knifeAt(double up) { return position().add(Vec3.directionFromRotation(0, entityData.get(DATA_KNIFE)).scale(0.8 * SIZE)).add(0, (1.5 + 1.38 * up) * SIZE, 0); }

    private void slab(ServerLevel level, PaponBossEntity b, Vec3 from, float yaw, boolean back) {
        Vec3 dir = Vec3.directionFromRotation(0, yaw);
        BossProp p = BossProp.create(level, BossProp.Kind.PASTOR, b, from.add(dir.scale(1.1))).velocity(dir.scale(back ? 1.0 : SPEED)).life(back ? 60 : 38);
        p.setYRot(yaw);
        p.setRadius(back ? 1 : 0);
        level.addFreshEntity(p);
    }

    private void sound(ServerLevel level, String id, float volume, float pitch) {
        level.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvent.createVariableRangeEvent(PaponMod.id("boss." + id)), SoundSource.HOSTILE, volume, pitch);
    }

    // ------------------------------------------------------------------ hit

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || !isAlive() || !stands() || amount <= 0) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            over(level);
            return true;
        }
        if (!(source.getEntity() instanceof Player p)) return false;
        // (one swing, one blow: however many times what they hold hits)
        Integer last = struck.get(p.getUUID());
        if (last != null && tickCount - last < 9) return false;
        struck.put(p.getUUID(), tickCount);
        PaponBossEntity b = him();
        int cut = cut();
        if (b != null && cut > 0 && cut <= PARRY && source.getDirectEntity() == p) {
            // on the knife: this one is for him
            blows -= 2;
            float to = way(b.position());
            entityData.set(DATA_KNIFE, to);
            slab(level, b, position().add(0, 0.9, 0), to, true);
            sound(level, "trompo_back", 2.2F, 1);
            Fx.spark(level, knifeAt(0.6), 14, 0.4, 0.4F, 0xFFE070);
            Fx.glint(level, knifeAt(0.6), 1.8F, 0xFFE070);
            PaponNetwork.shake(level, position(), 12, 0.35F, 8);
            entityData.set(DATA_CUT, left() < 0.5F ? HURRIED : EVERY);
        } else blows--;
        hurtTime = hurtDuration = 8;
        level.broadcastEntityEvent(this, (byte) 2);
        sound(level, "trompo_struck", 1.4F, 0.9F + random.nextFloat() * 0.2F);
        Fx.chunks(level, position().add(0, 1.8, 0), 7, 0.2F, 0xB5481D, 0.4);
        entityData.set(DATA_LEFT, Math.max(0, blows / (float) had));
        if (blows <= 0) {
            Fx.chunks(level, position().add(0, 2, 0), 26, 0.3F, 0xC44F1F, 0.75);
            Fx.blast(level, position().add(0, 1.8, 0), 1.4F);
            sound(level, "trompo_down", 2.2F, 1);
            over(level);
        }
        return true;
    }

    /** It goes over, and is gone. */
    void over(ServerLevel level) {
        if (!isAlive()) return;
        if (!stands()) {
            discard();
            return;
        }
        setHealth(0);
        level.broadcastEntityEvent(this, (byte) 60);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) setHealth(0);
        else if (id == 2) hurtTime = hurtDuration = 8;
        else super.handleEntityEvent(id);
    }

    /** (Drawn.) How far over it has gone, 0 .. 1: it hits the ground and jumps once. */
    public float fallen(float partial) {
        if (isAlive()) return 0;
        float u = Mth.clamp((deathTime + partial) / 9F, 0, 1.6F);
        return u < 1 ? u * u * u : 1 - 0.06F * Mth.sin((u - 1) / 0.6F * Mth.PI);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) return;
        if (deathTime == 9) {
            Vec3 lies = position().add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(-2.2));
            Fx.dust(level, lies, 1.8, 8);
            Fx.shock(level, lies, 2.4F, 0xFFE0C0);
            PaponNetwork.shake(level, lies, 16, 0.3F, 8);
            sound(level, "comal", 1.2F, 0.7F);
        }
        if (deathTime >= FALL) {
            Vec3 lies = position().add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(-2.0));
            Fx.smoke(level, lies.add(0, 0.5, 0), 10, 1.4, 1.2F, 0xCFC4B4);
            Fx.chunks(level, lies.add(0, 0.5, 0), 10, 0.22F, 0x8E3018, 0.4);
            discard();
        }
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) {}
    @Override public boolean canBeCollidedWith() { return isAlive() && stands(); }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean isPickable() { return isAlive() && stands(); }
    @Override public boolean shouldDropExperience() { return false; }
    @Override protected boolean shouldDropLoot() { return false; }
    /** (In his hands {@link #tick} puts it where his clock says, whatever this did; but where he set it down comes a moment before the word that it stands: never dropped.) */
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) { super.lerpTo(x, y, z, yaw, pitch, 1, teleport); }
    @Override public Iterable<ItemStack> getArmorSlots() { return NonNullList.withSize(4, ItemStack.EMPTY); }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
}
