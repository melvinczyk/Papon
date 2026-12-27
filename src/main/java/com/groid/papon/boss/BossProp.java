package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Everything Chef Papon throws, summons or leaves lying about, one entity with a {@link Kind}: it flies
 * (server-driven, both sides moving it by its velocity so it looks smooth), and when it touches someone
 * it hands them to the boss ({@link PaponBossEntity#propHit}), who decides what that costs them. Drawn
 * by client/PropRenderer with the models from tools/gen_weapons.py. Never saved: a reload clears the air.
 */
public class BossProp extends Entity {
    public enum Kind {
        /** A meat cleaver: out on a curve, back to his hand. Hits once each way. */
        CLEAVER,
        /** A giant fry: hangs aimed at you for its warning, then flies straight and fast. */
        FRY,
        /** A tater tot, lobbed: bursts on landing into six little ones that burst in turn. */
        TOT,
        /** A little tot from the big one. */
        TOT_SMALL,
        /** A baked potato from the sky: straight down onto its warning. */
        METEOR,
        /** The burrito rolled round someone (follows them while it lasts). */
        BURRITO,
        /** Potato sprouts out of the ground round someone's ankles. */
        SPROUTS,
        /** The Spud Singularity: hangs where he puts it. */
        GIANT_SPUD,
        /** A wall of mash rolling outward as a ring: radius = {@link #radius()}. */
        MASH,
        /** A cleaver from one of his echoes: hangs aimed for its warning, then flies straight, end over end. */
        CLEAVER_DART,
        /** ¡Abucheo!: a tomato, a potato, a carrot thrown from the stands, lobbed. */
        PRODUCE,
        /** El Machacador: the giant masher, its plate (with the holes: boss/Masher) at this height; radius = height over the sand. */
        MASHER,
        /** ¡Estampida!: a giant potato at the edge of the sand; waits its warning, then rolls straight across. */
        ROLLER,
        /** Phase three: the singer's requinto, thrown back to him over the boss's shoulder, end over end on an arc. */
        GUITAR,
        /** La Piñata (phase three): hangs over the sand on its rope (radius = how far down it has come) until he kicks it open. */
        PINATA,
        /** A candy bomb out of the piñata: on an arc onto its warning, where it goes off. */
        CANDY,
        // ---- 2026-10-04 (appended: the ordinal is synced). All moved by the boss each tick.
        /** El Sombrero Asesino: a giant sombrero spinning flat like a saw blade, ricocheting round the sand. */
        SOMBRERO,
        /** Las Calaveras: a sugar-skull potato, risen out of the sand; it circles you, then dives at you. */
        CALAVERA,
        /** ¡Fuego, Mariachi!: a blast off the band rolling across the sand, an arc of a ring: radius = {@link #radius()}, its
         *  heading the yaw, which (the delay slot) 0 a trumpet's (low: jump it) or 1 a violin's (head high: duck it). */
        BAND_WAVE,
        /** ¡La Ola!: a wall of salsa curling over as it rolls across the sand: half its length = radius, travelling along its
         *  yaw; the delay slot is where its gap is (see {@link #gap}). */
        SALSA_WAVE,
        /** The salsa burst: a ring of salsa thrown out round him (radius synced, like the mash wave). */
        SALSA_RING,
        /** El Sol Azteca: a giant potato stood on end, risen out of the sand: the only shade from his sun. */
        MONOLITH,
        /** La Grieta de las Almas (phase four): a tortured soul out of the rift, reaching for you (moved by the boss). */
        SOUL,
        /** Papel Picado (phase four): a string of giant cut-paper banners sweeping the floor: half its length = radius,
         *  travelling along its yaw; the delay slot 0 low (jump it), 1 high (duck it). Moved by the boss. */
        PAPEL,
        // ---- phase four, reworked (appended)
        /** Ignis's head (the user's Ignis trophy, kubejs in the pack): thrown down at his feet, where it stays; radius = the floor. */
        IGNIS_HEAD,
        // ---- 2026-10-05 (appended)
        /** A slab of the floor torn up by El Gigante, tumbling through the air (the block: the delay slot; its size: radius). */
        DEBRIS,
        /** El Tzompantli: a line of skull posts bursting up out of the floor, racing out along its yaw (a maths angle); radius =
         *  how far out its front is, the delay slot how far it goes. Each post stands a while and sinks (SKULL_* below). */
        SKULL_LINE,
        /** El Tzompantli: a ring of skull posts bursting up as it spreads out from him: radius = the ring's; its gaps: the yaw
         *  (degrees) and the delay slot (degrees, or -1 for one gap). */
        SKULL_RING,
        /** El Beso de la Muerte: a muchacha's rose, kissed and thrown on an arc. */
        ROSE,
        /** El Beso de la Muerte: a thicket of thorned rose vines burst up where a rose fell (radius its size; delay 1 the great
         *  rose in the middle). */
        THORNS,
        /** El Beso de la Muerte: a vine of thorns and roses racing along the floor along its yaw (a maths angle); radius = its length. */
        VINE,
        /** El Beso de la Muerte: the great rose's burst, a ring of petals rolling out across the floor: radius = the ring's. */
        PETAL_RING,
        /** El Castillo: the fiesta's fireworks tower, risen out of the middle of the floor (its age is the move's clock; radius 1
         *  once it has burst). */
        CASTILLO,
        // ---- phase one's three of 2026-12-26 (appended; boss/Cocina)
        /** A slab off El Trompo, turning flat along the ground (jump it); radius 1: sent back at him, after him wherever he goes. */
        PASTOR,
        /** ¡Orden lista!: half the ground round him, or all of it, lit for a moment ({@link #delay}: which << 24 | its colour; its reach: radius; the way he faces: the yaw). */
        HALF,
        /** Salsa roja, salsa verde: all of it on the ground ({@link SalsaFloor}): radius how much is sprayed yet (0 .. 1), delay how it lies << 8 | which call << 4 | its colour. */
        SALSA_FLOOR,
        // ---- phase two's six of 2026-12-26 (appended; boss/Ruedo moves the first four)
        /** La Corrida: the bull, its heading the yaw; radius 0 pawing, 1 running, 2 seeing stars. */
        TORO,
        /** El Molcajete: the pestle, its foot here, turning by its yaw. */
        PESTLE,
        /** La Lluvia de Sal: the giant shaker, upside down, its lid here. */
        SHAKER,
        /** La Lluvia de Sal: a pillar of rock salt; it comes down out of the sky over its first {@link #SALT_DROP} ticks. */
        SALT_PILLAR,
        /** Las Banderillas: a fry like a spear, point first; radius 1 once it stands in the sand. */
        SPEAR,
        /** El Rallador: a curl off the floor, along it at you (flies as a fry does). */
        SHAVING,
        // ---- phase three's (appended 2026-12-26; boss/Sol)
        /** La Piedra del Sol: the calendar stone laid over his whole ring; the delay slot: the sixteen fields lit | which call << 16 | gone off << 24. */
        PIEDRA,
        /** Los Soles: a little sun, on an arc. */
        SOLECITO,
        /** El Nopal: a cactus; it comes up when its delay slot's ticks are over, and flowers before its life is. */
        NOPAL,
        // ---- phase four's (appended 2026-12-27; boss/Gigante, boss/Mictlan)
        /** El Gigante's hand fast in the floor: nothing to see (it is his), something to hit. */
        GIANT_HAND,
        /** Los Cinco Soles: a jaguar; it waits its delay slot's ticks, then runs. */
        JAGUAR,
        /** Los Cinco Soles: a spout of the hurricane. */
        SPOUT,
        /** Los Cinco Soles: a stone on fire out of the sky. */
        FIRESTONE,
        /** El Juego de Pelota: the burning skull; radius how hot it is by now (0 .. 1). */
        PELOTA,
        /** La Ultima Vela: a candle as tall as you; radius 0 out, 1 lit, 2 guttering. */
        VELA,
        /** One of the moon's teeth: down out of the sky, stood in the floor; hit, it goes back up (boss/Eclipse). */
        TOOTH,
        /** The sky come down burning (boss/Soles): all of it at this height but a hole here, so wide (radius). */
        SKY_FIRE,
        /** The bowl full of water: its top is here. */
        SEA,
        /** El Castillo: one of its wheels, broken loose, rolling along its yaw (a maths angle); the delay slot: which; radius 1 once it goes. */
        RUEDA,
        /** El Beso: the garland between the muchachas, a hedge of roses in a ring (radius) but for a gap (the yaw, a maths angle). */
        GUIRNALDA,
        /** El Juicio Final: two hoops of marigolds crossed over a ring of them, big enough for the few of you: the last fire goes round it. */
        ARCO
    }

    public static final int SALT_DROP = 8;

    /** El Tzompantli's posts: spacing along a line or round a ring, the front's speed (blocks a tick), and a post's life: up by
     *  SKULL_UP ticks after the front passes, standing to SKULL_STAND, gone at SKULL_GONE. */
    public static final double SKULL_GAP = 2.2, SKULL_SPEED = 1.1;
    public static final int SKULL_UP = 4, SKULL_STAND = 30, SKULL_GONE = 38;
    /** A gap in a skull ring: how wide (blocks). */
    public static final double RING_GAP = 4.5;
    /** El Beso de la Muerte: how long a thicket stands (it withers over its last 12 ticks), and the great rose. */
    public static final int THORNS_LIFE = 72, BLOOM_LIFE = 46;

    /** GUITAR: the pull down on its arc each tick. */
    private static final double TOSS_G = 0.05;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(BossProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(BossProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DELAY = SynchedEntityData.defineId(BossProp.class, EntityDataSerializers.INT);

    @Nullable private UUID ownerId;
    @Nullable private UUID followId;
    private int life = 200;
    /** CLEAVER: the throw's outward velocity and which way it curves; FRY: the flight; METEOR: the landing spot. */
    private Vec3 aim = Vec3.ZERO;
    private float curve;
    private boolean returning;
    private final Set<Integer> hits = new HashSet<>();

    public BossProp(EntityType<? extends BossProp> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** {@code owner} may be null only for DEBRIS (a wild El Gigante's: it needs nobody). */
    public static BossProp create(ServerLevel level, Kind kind, @Nullable PaponBossEntity owner, Vec3 at) {
        BossProp p = new BossProp(ModEntities.BOSS_PROP.get(), level);
        p.entityData.set(DATA_KIND, kind.ordinal());
        p.ownerId = owner == null ? null : owner.getUUID();
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    // ---- set-up, per kind
    public BossProp life(int ticks) {
        life = ticks;
        return this;
    }

    public BossProp velocity(Vec3 v) {
        setDeltaMovement(v);
        return this;
    }

    /** Thrown down to land on {@code at} in {@code ticks} (an arc under TOSS_G), then lying where it fell. */
    public BossProp throwDown(Vec3 at, int ticks) {
        Vec3 d = at.subtract(position());
        int n = Math.max(1, ticks);
        setDeltaMovement(new Vec3(d.x / n, (d.y + TOSS_G * n * (n - 1) / 2.0) / n, d.z / n));
        aim = at;
        entityData.set(DATA_RADIUS, (float) at.y);
        return this;
    }

    public BossProp cleaver(Vec3 out, float curve) {
        this.aim = out;
        this.curve = curve;
        setDeltaMovement(out);
        return this;
    }

    /** A fry: waits {@code delay} ticks aimed along {@code dir}, then flies at {@code speed}. */
    public BossProp fry(Vec3 dir, double speed, int delay) {
        this.aim = dir.normalize().scale(speed);
        entityData.set(DATA_DELAY, delay);
        setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F);
        setXRot((float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG));
        return this;
    }

    /** A meteor: from where it is now down onto {@code to} in {@code ticks}. */
    public BossProp meteor(Vec3 to, int ticks) {
        this.aim = to;
        this.life = ticks;
        setDeltaMovement(to.subtract(position()).scale(1.0 / ticks));
        return this;
    }

    /** A throw on an arc that lands on {@code to} in {@code ticks} (both sides fly it the same way). */
    public BossProp toss(Vec3 to, int ticks) {
        this.life = ticks;
        Vec3 d = to.subtract(position());
        setDeltaMovement(new Vec3(d.x / ticks, (d.y + TOSS_G * ticks * (ticks - 1) / 2.0) / ticks, d.z / ticks));
        return this;
    }

    /** DEBRIS: a slab of {@code block} {@code size} across, falling until it hits {@code floor}. */
    public BossProp debris(net.minecraft.world.level.block.state.BlockState block, double floor, float size) {
        entityData.set(DATA_DELAY, net.minecraft.world.level.block.Block.getId(block));
        entityData.set(DATA_RADIUS, size);
        aim = new Vec3(0, floor, 0);
        return this;
    }

    /** DEBRIS: the block it is a slab of. */
    public net.minecraft.world.level.block.state.BlockState block() { return net.minecraft.world.level.block.Block.stateById(delay()); }

    /** SKULL_LINE / VINE: heading {@code deg} (a maths angle, degrees), out to {@code reach} blocks. */
    public BossProp line(double deg, int reach) {
        setYRot((float) deg);
        entityData.set(DATA_DELAY, reach);
        entityData.set(DATA_RADIUS, 0F);
        return this;
    }

    public BossProp follow(Entity e) {
        followId = e.getUUID();
        return this;
    }

    public Kind kind() { return Kind.values()[Mth.clamp(entityData.get(DATA_KIND), 0, Kind.values().length - 1)]; }

    public float radius() { return entityData.get(DATA_RADIUS); }

    /** (client/dev/ArenaBot) where it is off to, and how long it has. */
    public Vec3 devAim() { return aim; }

    public int devLife() { return life; }

    public void setRadius(float r) { entityData.set(DATA_RADIUS, r); }

    /** MASHER: which layout of holes the plate has (boss/Masher; synced in the fry's delay slot, which it does not use). */
    public void setVariant(int v) { entityData.set(DATA_DELAY, v); }

    /** Ticks a fry still hangs before it flies (synced, the renderer shakes it). */
    public int delay() { return entityData.get(DATA_DELAY); }

    @Nullable
    public PaponBossEntity owner() {
        if (ownerId == null || !(level() instanceof ServerLevel level)) return null;
        return level.getEntity(ownerId) instanceof PaponBossEntity b && b.isAlive() ? b : null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_KIND, 0);
        entityData.define(DATA_RADIUS, 0F);
        entityData.define(DATA_DELAY, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Kind k = kind();
        if (level().isClientSide) {
            clientTick(k);
            return;
        }
        ServerLevel level = (ServerLevel) level();
        PaponBossEntity boss = owner();
        if (boss == null && (k != Kind.DEBRIS || ownerId != null) || --life <= 0) {
            if (k == Kind.METEOR && boss != null) boss.propLand(this, aim);
            if (k == Kind.CANDY && boss != null) boss.propLand(this, position());
            if (k == Kind.TOT || k == Kind.TOT_SMALL) burst(level, boss);
            if (k == Kind.ROLLER) {
                Fx.chunks(level, position().add(0, 1.4, 0), 24, 0.6F, Fx.POTATO, 0.8);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
            }
            discard();
            return;
        }
        switch (k) {
            case CLEAVER -> tickCleaver(level, boss);
            case FRY, CLEAVER_DART, SHAVING -> tickFry(level, boss);
            case SPEAR -> { if (radius() == 0) move(); }
            case JAGUAR -> { if (tickCount > delay()) move(); }
            case FIRESTONE -> move();
            case TOOTH -> {
                move();
                if (tickCount == TOOTH_FALLS && boss != null) boss.eclipse.landed(level, this);
            }
            case ROLLER -> tickRoller(level, boss);
            case TOT, TOT_SMALL -> tickTot(level, boss);
            case PRODUCE -> tickProduce(level, boss);
            case METEOR -> move();
            case GUITAR -> {
                move();
                setDeltaMovement(getDeltaMovement().add(0, -TOSS_G, 0));
            }
            case IGNIS_HEAD -> {
                if (getY() > radius() + 0.01 || getDeltaMovement().y > 0) {
                    move();
                    setDeltaMovement(getDeltaMovement().add(0, -TOSS_G, 0));
                    if (getY() <= radius()) {
                        setPos(getX(), radius(), getZ());
                        setDeltaMovement(Vec3.ZERO);
                    }
                }
            }
            case CANDY, ROSE -> {
                move();
                setDeltaMovement(getDeltaMovement().add(0, -TOSS_G, 0));
            }
            case DEBRIS -> {
                move();
                setDeltaMovement(getDeltaMovement().add(0, -TOSS_G * 1.4, 0).scale(0.99));
                if (getDeltaMovement().y < 0 && getY() <= aim.y + 0.2) {
                    // it lands and shatters
                    Fx.chunks(level, position().add(0, 0.4, 0), 8, 0.35F * radius(), 0x3A3046, 0.5);
                    Fx.dust(level, position(), radius(), 4);
                    if (random.nextInt(3) == 0) level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
                    discard();
                }
            }
            case PINATA -> {
                move();
                setDeltaMovement(getDeltaMovement().scale(0.9));
            }
            case PASTOR -> tickPastor(level, boss);
            case BURRITO -> {
                Entity f = followId == null ? null : level.getEntity(followId);
                if (!(f instanceof LivingEntity le) || !le.isAlive() || !com.groid.papon.event.StunEvents.burrito(le)) {
                    Fx.chunks(level, position().add(0, 1, 0), 8, 0.25F, 0xEED69C, 0.3);
                    discard();
                    return;
                }
                setPos(f.getX(), f.getY(), f.getZ());
            }
            default -> {}
        }
    }

    private void move() {
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
    }

    private void clientTick(Kind k) {
        switch (k) {
            case FRY, CLEAVER_DART, SHAVING -> {
                if (delay() <= 0) move();
            }
            case ROLLER -> {
                if (delay() <= 0) {
                    move();
                    if (tickCount % 2 == 0) level().addParticle(net.minecraft.core.particles.ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 0, 0.05, 0);
                }
            }
            case PASTOR -> {
                move();
                boolean gold = radius() > 0;
                level().addParticle(new com.groid.papon.fx.FxOptions(com.groid.papon.registry.ModParticles.FIRE.get(), -1, gold ? 0.8F : 0.45F, 0.5F, gold ? 0xFFF0B0 : 0xFFFFFF, 0.9F, gold ? 12 : 8, 0), true,
                        getX() + (random.nextDouble() - 0.5) * 1.2, getY() + 0.25, getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.03, 0);
            }
            case TOT, TOT_SMALL, PRODUCE -> move();
            case GUITAR, CANDY, ROSE -> {
                move();
                setDeltaMovement(getDeltaMovement().add(0, -TOSS_G, 0));
                if (k == Kind.ROSE && tickCount % 2 == 0) {
                    level().addParticle(new com.groid.papon.fx.FxOptions(com.groid.papon.registry.ModParticles.SMOKE.get(), -1, 0.35F, 1.2F,
                            0xE0204A, 0.8F, 14, 0), true, getX(), getY() + 0.2, getZ(), 0, 0.01, 0);
                }
            }
            case DEBRIS -> {
                move();
                setDeltaMovement(getDeltaMovement().add(0, -TOSS_G * 1.4, 0).scale(0.99));
            }
            case IGNIS_HEAD -> {
                if (getY() > radius() + 0.01 || getDeltaMovement().y > 0) {
                    move();
                    setDeltaMovement(getDeltaMovement().add(0, -TOSS_G, 0));
                    if (getY() <= radius()) {
                        setPos(getX(), radius(), getZ());
                        setDeltaMovement(Vec3.ZERO);
                    }
                }
                if (tickCount % 6 == 0) level().addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, getX() + (random.nextDouble() - 0.5) * 0.6,
                        getY() + 0.9, getZ() + (random.nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
            }
            case PINATA -> {
                move();
                setDeltaMovement(getDeltaMovement().scale(0.9));
            }
            case SPEAR -> { if (radius() == 0) move(); }
            case JAGUAR -> { if (tickCount > delay()) move(); }
            case FIRESTONE, TOOTH -> move();
            case METEOR -> {
                move();
                Vec3 v = getDeltaMovement().normalize();
                // a trail of fire and smoke behind it
                level().addParticle(new com.groid.papon.fx.FxOptions(com.groid.papon.registry.ModParticles.FIRE.get(), -1, 0.9F, 1.6F,
                        0xFFFFFF, 1F, 12, 0), getX() - v.x * 0.8, getY() - v.y * 0.8 + 0.4, getZ() - v.z * 0.8, 0, 0.02, 0);
                if (tickCount % 2 == 0) {
                    level().addParticle(new com.groid.papon.fx.FxOptions(com.groid.papon.registry.ModParticles.SMOKE.get(), -1, 0.8F, 1.8F,
                            0x4A4440, 0.7F, 20, 0), getX() - v.x * 1.6, getY() - v.y * 1.6 + 0.4, getZ() - v.z * 1.6, 0, 0.01, 0);
                }
            }
            case SOUL -> {
                // a tail of soul smoke behind it
                if (tickCount % 2 == 0) level().addParticle(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL, getX() + (random.nextDouble() - 0.5) * 0.4,
                        getY() + 0.6, getZ() + (random.nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
            }
            case BAND_WAVE -> {
                // notes riding the blast
                if (tickCount % 2 == 0) {
                    double a = Math.toRadians(getYRot()) + (random.nextDouble() - 0.5) * Math.toRadians(140);   // yaw = its heading, a maths angle (x, z)
                    double r = radius();
                    boolean horn = delay() == 0;
                    level().addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, getX() + Math.cos(a) * r, getY() + (horn ? 0.6 : 2.1),
                            getZ() + Math.sin(a) * r, random.nextFloat(), 0, 0);
                }
            }
            default -> {}
        }
    }

    /** SALSA_WAVE: where its gap is, across it from its middle (blocks). */
    public double gap() { return (delay() - 1000) / 10.0; }

    public void setGap(double across) { entityData.set(DATA_DELAY, 1000 + (int) Math.round(across * 10)); }

    // ---- El Trompo's slabs
    private void tickPastor(ServerLevel level, PaponBossEntity boss) {
        if (radius() > 0) {
            // his own back at him, whatever he does about it
            Vec3 to = boss.position().add(0, 1.3, 0).subtract(position());
            if (to.length() < 1.7) {
                boss.cocina.served(level);
                discard();
                return;
            }
            setDeltaMovement(to.normalize().scale(Math.min(to.length(), 0.95 + 0.03 * tickCount)));
            move();
            return;
        }
        move();
        // along the ground, a block up or down with it; into a wall, and that is that
        double g = boss.groundY(position());
        if (g - getY() > 1.3 || g - getY() < -4) {
            Fx.chunks(level, position().add(0, 0.3, 0), 6, 0.2F, 0xB5481D, 0.4);
            discard();
            return;
        }
        setPos(getX(), Mth.lerp(0.6, getY(), g + 0.12), getZ());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(1.4, 1.2, 1.4), boss::hittable)) {
            if (Math.hypot(e.getX() - getX(), e.getZ() - getZ()) > 1.0 + e.getBbWidth() / 2 || e.getY() > getY() + 0.6 || !hits.add(e.getId())) continue;
            if (boss.strike(e, 6F, com.groid.papon.registry.ModDamage.SPATULA, false)) {
                Vec3 v = getDeltaMovement().normalize().scale(0.45);
                e.setDeltaMovement(v.x, 0.3, v.z);
                e.hurtMarked = true;
                Fx.hit(level, e.position().add(0, 0.5, 0), 0.8F, 0xFFB060);
            }
        }
    }

    // ---- the cleaver: out on a curve, then home to his hand
    private void tickCleaver(ServerLevel level, PaponBossEntity boss) {
        int t = tickCount;
        if (!returning) {
            Vec3 v = aim.yRot(curve * t * 0.045F).scale(Math.max(0.15, 1.0 - t / 16.0));
            setDeltaMovement(v);
            if (t >= 16) {
                returning = true;
                hits.clear();
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 1.0F, 1.4F);
            }
        } else {
            Vec3 hand = boss.position().add(0, boss.getBbHeight() * 0.6, 0);
            Vec3 to = hand.subtract(position());
            double d = to.length();
            if (d < 1.6 || t > 70) {
                discard();
                return;
            }
            double speed = Math.min(1.3, 0.35 + (t - 16) * 0.05);
            setDeltaMovement(getDeltaMovement().scale(0.6).add(to.scale(speed / d * 0.4)).normalize().scale(speed));
        }
        move();
        if (t % 5 == 0) level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.5F, 1.8F);
        touch(level, boss, 0.7);
    }

    // ---- the fry: hangs, aimed, for its warning; then a straight, fast flight
    private void tickFry(ServerLevel level, PaponBossEntity boss) {
        int d = delay();
        if (d > 0) {
            entityData.set(DATA_DELAY, d - 1);
            setDeltaMovement(Vec3.ZERO);
            if (d == 1) {
                setDeltaMovement(aim);
                hasImpulse = true;
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.2F, 0.8F);
            }
            return;
        }
        if (getDeltaMovement().lengthSqr() < 1e-4) {
            return;                                   // stuck in the ground: lies there until it goes
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        HitResult hr = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hr.getType() == HitResult.Type.BLOCK) {
            setPos(hr.getLocation().x, hr.getLocation().y, hr.getLocation().z);
            setDeltaMovement(Vec3.ZERO);
            life = Math.min(life, 30);
            if (kind() == Kind.CLEAVER_DART) Fx.spark(level, hr.getLocation(), 5, 0.2, 0.3F, 0xE6EAF0);
            else Fx.chunks(level, hr.getLocation(), 6, 0.2F, Fx.POTATO, 0.3);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.HOSTILE, 1.0F, 0.8F);
            return;
        }
        move();
        touch(level, boss, 0.6);
    }

    // ---- the roller: waits its warning at the edge of the sand, then rolls straight across, flattening whoever it meets
    private void tickRoller(ServerLevel level, PaponBossEntity boss) {
        int d = delay();
        if (d > 0) {
            entityData.set(DATA_DELAY, d - 1);
            if (d == 1) {
                setDeltaMovement(aim);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 2.0F, 0.6F);
            }
            return;
        }
        move();
        if (tickCount % 6 == 0) level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 1.4F, 0.5F);
        touch(level, boss, 1.4);
    }

    // ---- the tot: lobbed, bursts where it lands
    private void tickTot(ServerLevel level, PaponBossEntity boss) {
        Vec3 v = getDeltaMovement().add(0, -0.06, 0);
        setDeltaMovement(v);
        hasImpulse = true;
        Vec3 from = position();
        HitResult hr = level.clip(new ClipContext(from, from.add(v), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hr.getType() == HitResult.Type.BLOCK && tickCount > 3) {
            setPos(hr.getLocation().x, hr.getLocation().y, hr.getLocation().z);
            burst(level, boss);
            discard();
            return;
        }
        move();
        if (getY() < level.getMinBuildHeight()) discard();
    }

    // ---- produce from the stands: lobbed, hits whoever it lands on, splats
    private void tickProduce(ServerLevel level, PaponBossEntity boss) {
        Vec3 v = getDeltaMovement().add(0, -0.06, 0);
        setDeltaMovement(v);
        hasImpulse = true;
        touch(level, boss, 0.35);
        if (isRemoved()) return;
        Vec3 from = position();
        HitResult hr = level.clip(new ClipContext(from, from.add(v), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hr.getType() == HitResult.Type.BLOCK && tickCount > 6) {
            setPos(hr.getLocation().x, hr.getLocation().y, hr.getLocation().z);
            boss.propLand(this, position());
            discard();
            return;
        }
        move();
        if (getY() < level.getMinBuildHeight()) discard();
    }

    private void burst(ServerLevel level, @Nullable PaponBossEntity boss) {
        if (boss == null) return;
        boss.propLand(this, position());
        if (kind() == Kind.TOT) {
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + random.nextDouble() * 0.4;
                double s = 0.32 + random.nextDouble() * 0.12;
                BossProp small = create(level, Kind.TOT_SMALL, boss, position().add(0, 0.4, 0))
                        .velocity(new Vec3(Math.cos(a) * s, 0.55, Math.sin(a) * s)).life(60);
                level.addFreshEntity(small);
            }
        }
    }

    /** Anyone it touches goes to the boss, once (per pass, for the cleaver). */
    private void touch(ServerLevel level, PaponBossEntity boss, double pad) {
        AABB box = getBoundingBox().inflate(pad);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, boss::canHit)) {
            if (!hits.add(e.getId())) continue;
            boss.propHit(this, e);
            if (kind() == Kind.FRY || kind() == Kind.SHAVING || kind() == Kind.CLEAVER_DART || kind() == Kind.PRODUCE) {
                discard();
                return;
            }
        }
    }

    @Override
    public boolean isPickable() { return kind() == Kind.PINATA || kind() == Kind.GIANT_HAND || kind() == Kind.PELOTA || kind() == Kind.TOOTH; }

    /** Ticks it takes one to come down. */
    public static final int TOOTH_FALLS = 22;

    /** Some of them are for hitting: what it does is his (boss/Gigante, boss/Mictlan). */
    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || !isPickable() || owner() == null) return false;
        LivingEntity by = source.getEntity() instanceof LivingEntity l ? l : null;
        if (kind() == Kind.TOOTH) return owner().eclipse.struck(level, this, by);
        return kind() == Kind.GIANT_HAND ? owner().gigante.struck(level, this, by) : kind() == Kind.PELOTA && owner().mictlan.struck(level, this, by);
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        return switch (kind()) {
            case GIANT_HAND -> net.minecraft.world.entity.EntityDimensions.fixed(5.2F, 3.4F);
            case TOOTH -> net.minecraft.world.entity.EntityDimensions.fixed(2.8F, 4.6F);
            case PELOTA -> net.minecraft.world.entity.EntityDimensions.fixed(2.6F, 2.6F);
            default -> super.getDimensions(pose);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (DATA_KIND.equals(data)) refreshDimensions();
    }

    /** (the piñata: as big as it is drawn, three blocks up its own rope's end; the rest are never hit) */
    @Override
    protected AABB makeBoundingBox() {
        if (entityData == null || kind() != Kind.PINATA) return super.makeBoundingBox();
        return new AABB(getX() - 1.9, getY() + 0.9, getZ() - 1.9, getX() + 1.9, getY() + 5.1, getZ() + 1.9);
    }

    @Override
    public boolean skipAttackInteraction(Entity by) {
        PaponBossEntity boss = kind() == Kind.PINATA ? owner() : null;
        if (boss != null && by instanceof net.minecraft.world.entity.player.Player p) boss.bat(p, this);
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }

    @SuppressWarnings("unused")
    private static BlockPos below(Vec3 v) {
        return BlockPos.containing(v.x, v.y - 0.5, v.z);
    }
}
