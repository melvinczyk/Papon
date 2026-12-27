package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El Gigante (phase four): a giant skeleton of the dead that rises up out of the floor of El Coliseo de los Muertos itself, at
 * one end of the arena, waist deep in it: a sugar skull 27 blocks over the floor, a ribcage and spine, shoulders as wide as a
 * house, two long arms of bone down to hands that can sweep the whole floor. (2026-10-04, the user: "it needs to be actually in
 * the arena... a giant threat; lasers from its eyes, thicker; its hand attacks need to be swipes that smack the player into the
 * walls". 2026-10-05: "a massive, three-dimensional physical presence... more convincing skeletal structure... its attacks a
 * meaningful part of the fight, alongside the serpents and the boss".) It rises, looks for you (its skull turns to follow
 * you, its eyes charge), and lasers come out of both eyes; its hands sweep across the floor in great arcs (a band marked on
 * the floor first) and send anyone they catch flying into the wall; one hand or both come down on you, and the floor rings
 * out from where they land; it roars; it sinks back into the floor. In the second half of phase four it stays in the arena
 * and fights beside him (PaponBossEntity.tickGiantLayer); the boss decides what it does and what it hits
 * (PaponBossEntity.tickGiantHazards), this says where its parts are: {@link #hand}, {@link #eye}, {@link #head}, the same sums
 * on the server and every client. Drawn by client/SpiritGiantRenderer.
 * <p>
 * The entity itself stands at the arena's middle ({@link #base} is where the giant stands): a server sends an entity only to
 * players within its tracking range of where it is, and the far end of the dead's coliseum can be further than that from you.
 */
public class SpiritGiantEntity extends net.minecraft.world.entity.Entity {
    public static final int RISE = 0, IDLE = 1, CHARGE = 2, LASER = 3, SLAM_L = 4, SLAM_R = 5, SINK = 6, SWIPE_L = 7, SWIPE_R = 8,
            SLAM_BOTH = 9, ROAR = 10, GRAB = 11, LUNGE = 12, HEED = 13, STOMP = 14, CLAP = 15, PIECES = 16, STUCK = 17, REEL = 18, HEAVE = 19, BRACE = 20;
    /** (BRACE) Its claws into the floor where it is told, by then; till then; back by then (boss/Eclipse). */
    public static final int BRACE_DOWN = 20, BRACE_HOLD = 96, BRACE_T = 110;
    /**
     * Ticks a rise and a sink take; a slam: the hand up, then down onto its mark at {@link #SLAM_HIT}, held, back.
     * The rise (2026-10-05, the user: "he should dig his way out of the ground instead of simply appearing... the arena ground
     * should react... take enough time to establish his enormous scale"): the floor cracks and heaves first (to
     * {@link #DIG_HANDS}), a hand bursts up through it and slams down flat, then the other ({@link #DIG_HAND_T} later each), and it
     * hauls itself up out of the floor on them in two heaves (from {@link #DIG_HEAVE}), the skull breaking the surface first.
     */
    public static final int RISE_T = 124, SINK_T = 156, SLAM_HIT = 21, SLAM_T = 40;
    /**
     * Dragged back under (SINK; 2026-10-06, the user: "make Gigante fall back into the underworld when he despawns. Big and obvious:
     * pulled back under, trying to hold on, but the underworld's spirits are stronger than even him... hungry to take you before
     * the portal closes"): the dead's hands burst up out of the rift round its waist and seize it, jerking it down (to
     * DRAG_SEIZE); it throws its hands down flat on the floor ahead of it and holds on (DRAG_CLING), dragged slowly down between
     * them, its claws scoring the floor as they slide in; one last grab at you (a hand torn free at DRAG_CLAW, down on your spot
     * at DRAG_CLAW_HIT, raked back to its hold); its left hand torn loose (DRAG_TEAR_L), then its right (DRAG_TEAR_R), and down it
     * goes, the skull last, screaming (DRAG_UNDER); the rift snaps shut (DRAG_SHUT); gone at SINK_T.
     */
    public static final int DRAG_SEIZE = 18, DRAG_CLING = 30, DRAG_CLAW = 50, DRAG_CLAW_HIT = 64, DRAG_TEAR_L = 88, DRAG_TEAR_R = 102,
            DRAG_UNDER = 128, DRAG_SHUT = 138;
    /**
     * Heeding him (HEED, 2026-10-06, the user: "make him respond to Papon's commands more"): its skull turns to him as he points
     * and shouts, a nod and a growl (HEED_NOD), and it does what it was told (PaponBossEntity.order) at HEED_T.
     */
    public static final int HEED_T = 16, HEED_NOD = 9;
    /** The dead's colour: the rift, the hands that take it back, its last grab's warning. */
    public static final int RIFT = 0x9A5CFF;
    public static final int DIG_HANDS = 34, DIG_HAND_T = 14, DIG_HEAVE = 70;
    /**
     * La Mano (GRAB): it rears up, its hand drawn back over its head (to GRAB_LOCK); wades through the floor toward you, the
     * ground tearing up ahead of it, bending its whole body over the arena (to GRAB_WADE); its hand comes down on your spot
     * (GRAB_CLOSE). Missed, the hand stays pressed into the floor a moment and goes back (GRAB_T_MISS). Caught (2026-10-06, the
     * user: "Oh shit, he actually caught me... pick the player up high enough that his enormous size becomes visually obvious"):
     * hoisted high over its head, forty blocks over the floor (GRAB_LIFT); brought round in front of its face (GRAB_BRING); its
     * eyes charge, point-blank, while you struggle (mash jump: {@link #struggle}) to GRAB_BLAST, when they fire into its own fist;
     * the fist goes up (GRAB_SLAM_UP) and comes down into the floor (GRAB_SLAM), and stays there, spent, to GRAB_T_HELD: your
     * window.
     */
    public static final int GRAB_LOCK = 22, GRAB_WADE = 54, GRAB_CLOSE = 66, GRAB_LIFT = 92, GRAB_BRING = 108, GRAB_BLAST = 144,
            GRAB_SLAM_UP = 154, GRAB_SLAM = 162, GRAB_T_HELD = 218, GRAB_T_MISS = 104;
    /**
     * La Embestida (LUNGE, 2026-10-06, the user: "I can essentially ignore him... sudden bursts of movement, terrifying
     * acceleration"): it rears back with its claws up, the line it will take torn open on the floor (to LUNGE_GO), and throws
     * itself along it through the floor, bent right over, its hands raking ahead of it (to LUNGE_STOP), and hauls itself
     * upright where it ended (LUNGE_T).
     */
    public static final int LUNGE_GO = 30, LUNGE_STOP = 44, LUNGE_T = 72;
    /**
     * La Palmada (CLAP, 2026-12-27): its hands out to either side of a spot ({@link #handMark}, both the same) as far as they go (CLAP_OUT), held there, and together over it (CLAP_GO to CLAP_HIT), a
     * wall of bone from each side; shut till CLAP_BACK. Out of it is toward it or away from it.
     */
    public static final int CLAP_OUT = 13, CLAP_GO = 19, CLAP_HIT = 27, CLAP_BACK = 37, CLAP_T = 48;
    public static final double CLAP_WIDE = 16, CLAP_HALF = 4.4;
    /**
     * Se Desarma (PIECES): it comes apart: the trunk goes down into the rift, the hat with it, its skull and its hands drop to the floor (PIECES_LOOSE) and are after you, each on its own
     * (boss/Gigante moves them: {@link #loose}); at PIECES_GATHER they are pulled back together.
     */
    public static final int PIECES_LOOSE = 26, PIECES_GATHER = 236, PIECES_T = 274;
    /** La mano atorada (STUCK): a hand of its fast in the floor after both came down, for as long as it takes to pull it out; shattered before that, it reels (REEL). */
    public static final int STUCK_T = 84, REEL_T = 78;
    /** A shattered hand is this long gone, and this long growing back. */
    public static final int HANDLESS = 420, REGROW = 40;
    /** The skull's middle over the floor as it rolls. */
    public static final double SKULL_LIES = 5.6;
    /** Both hands: up over its head to {@link #SLAM2_UP}, held, down onto their marks at {@link #SLAM2_HIT}, back by SLAM2_T. */
    public static final int SLAM2_UP = 16, SLAM2_HIT = 30, SLAM2_T = 56;
    /** A roar: thrown back, arms wide, then forward at you. */
    public static final int ROAR_T = 50;
    /** A swipe: the wind-up (the hand drawn back and up, the band marked) to SWIPE_FROM, the sweep to SWIPE_TO, back by SWIPE_T. */
    /** How far either side of its hand's round a swipe reaches (the band marked on the floor is as wide). */
    public static final double SWIPE_HALF = 4.3;
    public static final int SWIPE_FROM = 25, SWIPE_TO = 34, SWIPE_T = 53;
    /** How far round the swipe goes, either side of straight ahead (radians). */
    public static final double SWIPE_ARC = Math.toRadians(80);
    /** The skull's centre over the floor (the giant stands on the floor), and forward of it. */
    public static final double HEAD_Y = 31.4, HEAD_FWD = 1.9;
    /** From the top of its neck to the skull's middle, by the skull's own axes (blocks): it turns on its neck, not about its middle. */
    public static final double NECK_UP = 4.44, NECK_FWD = 1.6;
    /** The shoulders: over the floor, out to each side. */
    public static final double SHOULDER_Y = 18.5, SHOULDER_OUT = 10.5;
    /** Its arms: upper arm and forearm (blocks). */
    public static final double UPPER = 13.5, FORE = 13.5;
    /**
     * On its own legs (the spawn egg's giant, 2026-10-06, the user: "the summonable spawn egg version of him able to walk with a full
     * skeleton, legs rendered etc, rather than be in the form he is in the boss fight, when his body is half in the underworld"):
     * the boss's giant stays waist deep in the floor; the walker ({@link #walker}) stands on a pelvis and two legs, thigh FEMUR and
     * shin TIBIA, its waist STAND over the ground (CROUCH lower on its haunches), its hip joints HIP_DOWN under the waist and HIP_OUT
     * to each side, its feet FOOT_OUT apart with the ankle ANKLE over the sole. It bends at the hips and crouches to reach the ground
     * ({@link #bend}, {@link #crouch}); its feet stay planted where they stand and step when it has gone on without them
     * (STEP_AT), each landing a stomp. Out of the ground it digs as before and then stands up on its legs (STAND_T longer).
     */
    public static final double FEMUR = 12.6, TIBIA = 12.4, HIP_OUT = 4.4, HIP_DOWN = 2.2, ANKLE = 1.4, FOOT_OUT = 5.0, STAND = 27, CROUCH = 12.5,
            STEP_AT = 6.5;
    public static final int STAND_T = 46;
    /** La Pisada (STOMP, the walker's): the knee comes up and the foot hangs over your spot to STOMP_UP, down on it at STOMP_HIT, back by STOMP_T. */
    public static final int STOMP_UP = 20, STOMP_HIT = 28, STOMP_T = 50;
    /** The skull's units (blocks): the renderer's scale too (it was 1.0: a bobble head on a body of sticks). */
    public static final float V = 0.74F;
    /** The eyes in the skull (skull units): out to each side, down, forward. */
    public static final double EYE_OUT = 3.3, EYE_DOWN = 0.5, EYE_FWD = 5.6;

    private static final EntityDataAccessor<Integer> DATA_ACT = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACT_AT = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_HAND_L = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_HAND_R = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    /** Where its eyes are looking (the lasers' aim, or you), and the swipe's radius from its middle. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_SWIPE = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.FLOAT);
    /** Where it stands (the entity is at the arena's middle), and its facing (degrees, like a yaw). */
    private static final EntityDataAccessor<Vector3f> DATA_BASE = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_FACING = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.FLOAT);
    /** How wild it is (phase four's stage: 1..3): it breathes faster, its eyes burn hotter. */
    private static final EntityDataAccessor<Integer> DATA_FURY = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    /** La Mano: where it wades to, the way it turns to face, which hand reaches, and whom it holds (-1 nobody). */
    private static final EntityDataAccessor<Vector3f> DATA_GRAB_TO = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_GRAB_YAW = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GRAB_HAND = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HELD = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CAUGHT = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far whoever it holds has struggled free (0..100). */
    /** (HEAVE) The dance's: held still (boss/Baile). */
    private static final EntityDataAccessor<Boolean> DATA_CALM = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.BOOLEAN);
    /** (HEAVE) Ticks into it that it let the piece of floor go, or -1. */
    private static final EntityDataAccessor<Integer> DATA_LET = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STRUGGLE = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    /** The rift it came up through: the game tick it closes (low 31 bits; 0 never) and how long it was open for. */
    private static final EntityDataAccessor<Integer> DATA_PORTAL_END = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PORTAL_LEN = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    /** Dragged under: the hand it makes its last grab at you with (-1 none). */
    private static final EntityDataAccessor<Integer> DATA_CLAW = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT);
    /** On its legs ({@link #FEMUR}): the spawn egg's giant. */
    private static final EntityDataAccessor<Boolean> DATA_WALKER = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.BOOLEAN);
    /** In pieces: its skull, its left hand, its right (where each is), and the skull's yaw, how far it has rolled and its jaw (degrees); the hands' yaws. */
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Vector3f>[] DATA_LOOSE = new EntityDataAccessor[]{SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3),
            SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3), SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3)};
    private static final EntityDataAccessor<Vector3f> DATA_ROLL = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CRAWL = SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.VECTOR3);
    /** The game tick each hand was shattered (0: it has it). */
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer>[] DATA_BROKEN = new EntityDataAccessor[]{SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT),
            SynchedEntityData.defineId(SpiritGiantEntity.class, EntityDataSerializers.INT)};
    /** Client: the pieces last tick and this one. */
    private final Vec3[] looseO = new Vec3[5], looseN = new Vec3[5];
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** The walker's feet, both sides: where each sole is (now, last tick), a step's start and end, its yaw, how far through a step (-1 planted). */
    private final Vec3[] feet = new Vec3[2], feetO = new Vec3[2], stepFrom = new Vec3[2], stepTo = new Vec3[2];
    private final float[] footYaw = new float[2], footYawO = new float[2], yawFrom = new float[2], yawTo = new float[2];
    private final float[] stepK = {-1, -1}, stepKO = {-1, -1};
    private final int[] stepLen = {16, 16};
    @javax.annotation.Nullable private Vec3 lastBase;
    private int stillTicks;
    private boolean releasing;
    /** Presses of jump it takes to get out of its fist. */
    private int struggleNeed = 12;
    /** Client: where it stood and faced last tick and this one (it wades about now: drawn between them). */
    private Vec3 baseO, baseN;
    private float facingO, facingN;
    /** Server: wading this tick (the floor torn up round it). */
    private double wading;
    private int ownerId = -1;
    private int life = 720;
    /**
     * Summoned on its own (its spawn egg, /summon): no boss, it hunts by itself (WildGiant) until its rift closes. NBT on summon:
     * {@code Rift} (ticks its rift stays open, 0 forever; default {@link #WILD_RIFT}), {@code Fury} (1..3, default 2).
     */
    private boolean wild = true;
    @javax.annotation.Nullable private WildGiant brain;
    @javax.annotation.Nullable private net.minecraft.server.level.ServerBossEvent bar;
    private int wildRift = WILD_RIFT, wildFury = 2;
    public static final int WILD_RIFT = 3600;
    /** Client: the skull's turn toward what it looks at, eased (yaw, pitch; radians). */
    private float lookYaw, lookPitch, lookYawO, lookPitchO;

    public SpiritGiantEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** A giant standing at {@code at}, facing {@code lookAt}; the entity itself at {@code middle} (the arena's centre). */
    public static SpiritGiantEntity create(ServerLevel level, PaponBossEntity boss, Vec3 at, Vec3 lookAt, Vec3 middle) {
        SpiritGiantEntity g = new SpiritGiantEntity(com.groid.papon.registry.ModEntities.SPIRIT_GIANT.get(), level);
        g.ownerId = boss.getId();
        g.wild = false;
        float yaw = (float) (Mth.atan2(lookAt.z - at.z, lookAt.x - at.x) * Mth.RAD_TO_DEG) - 90F;
        g.moveTo(middle.x, middle.y, middle.z, yaw, 0);
        g.entityData.set(DATA_BASE, at.toVector3f());
        g.entityData.set(DATA_FACING, yaw);
        g.act(RISE);
        g.entityData.set(DATA_HAND_L, g.handRest(0).toVector3f());
        g.entityData.set(DATA_HAND_R, g.handRest(1).toVector3f());
        g.entityData.set(DATA_AIM, lookAt.toVector3f());
        return g;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_ACT, RISE);
        entityData.define(DATA_ACT_AT, 0);
        entityData.define(DATA_HAND_L, new Vector3f());
        entityData.define(DATA_HAND_R, new Vector3f());
        entityData.define(DATA_AIM, new Vector3f());
        entityData.define(DATA_SWIPE, 20F);
        entityData.define(DATA_BASE, new Vector3f());
        entityData.define(DATA_FACING, 0F);
        entityData.define(DATA_FURY, 1);
        entityData.define(DATA_GRAB_TO, new Vector3f());
        entityData.define(DATA_GRAB_YAW, 0F);
        entityData.define(DATA_GRAB_HAND, 0);
        entityData.define(DATA_HELD, -1);
        entityData.define(DATA_CAUGHT, false);
        entityData.define(DATA_STRUGGLE, 0);
        entityData.define(DATA_LET, -1);
        entityData.define(DATA_CALM, false);
        entityData.define(DATA_PORTAL_END, 0);
        entityData.define(DATA_PORTAL_LEN, 0);
        entityData.define(DATA_CLAW, -1);
        entityData.define(DATA_WALKER, false);
        for (int i = 0; i < 3; i++) entityData.define(DATA_LOOSE[i], new Vector3f());
        entityData.define(DATA_ROLL, new Vector3f());
        entityData.define(DATA_CRAWL, new Vector3f());
        for (int i = 0; i < 2; i++) entityData.define(DATA_BROKEN[i], 0);
    }

    // ------------------------------------------------------------------ the rift's clock (2026-10-06)
    // (the user: "keep that theme the whole time he is summoned, like he's hungry to take you before the portal closes and he has
    // to go back; a natural timer for his spawning that the player can see": the ring of the rift round its waist burns down like
    // a clock (client/SpiritGiantRenderer), the dead's hands reach up and pull at it more and more as it runs out, and a bar
    // under the boss's (client/BossBarRenderer))

    private int now31() { return (int) (level().getGameTime() & 0x7FFFFFFF); }

    /** The rift stays open {@code ticks} from now: then the dead drag it back down. */
    public void portal(int ticks) {
        entityData.set(DATA_PORTAL_END, Math.max(1, (now31() + ticks) & 0x7FFFFFFF));
        entityData.set(DATA_PORTAL_LEN, Math.max(1, ticks));
    }

    /** At least {@code ticks} more before it closes (its clock lengthened, never shortened). */
    public void extendPortal(int ticks) {
        if (entityData.get(DATA_PORTAL_LEN) <= 0) {
            portal(ticks);
            return;
        }
        int left = portalTicksLeft();
        if (left >= ticks) return;
        entityData.set(DATA_PORTAL_END, Math.max(1, (now31() + ticks) & 0x7FFFFFFF));
        entityData.set(DATA_PORTAL_LEN, entityData.get(DATA_PORTAL_LEN) + (ticks - Math.max(0, left)));
    }

    /** Ticks till the rift closes (negative: overdue), or Integer.MAX_VALUE with no clock. */
    public int portalTicksLeft() {
        if (entityData.get(DATA_PORTAL_LEN) <= 0) return Integer.MAX_VALUE;
        int d = (entityData.get(DATA_PORTAL_END) - now31()) & 0x7FFFFFFF;
        return d > (1 << 30) ? d - (1 << 31) : d;
    }

    /** How much of its time is left (1 just risen .. 0 closing), or -1 with no clock; 0 once it is being dragged under. */
    public float portalLeft(float partial) {
        int len = entityData.get(DATA_PORTAL_LEN);
        if (len <= 0) return -1;
        if (act() == SINK) return 0;
        return Mth.clamp((portalTicksLeft() - partial) / len, 0, 1);
    }

    /** How hard the dead pull at it (0 none .. 1 dragging it under): from half its time on, all of it as the rift closes. */
    public float pull(float partial) {
        if (act() == SINK) {
            float t = actTime(partial);
            return t > DRAG_SHUT ? 0 : Mth.clamp(t / 6F, 0, 1);
        }
        float left = portalLeft(partial);
        return left < 0 ? 0 : Mth.clamp((0.5F - left) / 0.5F, 0, 1) * 0.6F;
    }

    /** Its last grab at you as it goes under: the hand (-1 none). */
    public int claw() { return entityData.get(DATA_CLAW); }

    /** It turns to him to take an order (looking at {@code him}), nods, and waits for it (PaponBossEntity.order). */
    public void heed(Vec3 him) {
        if (act() != IDLE && act() != HEED) return;
        aim(him);
        act(HEED);
    }

    public void act(int act) {
        entityData.set(DATA_ACT, act);
        entityData.set(DATA_ACT_AT, (int) (level().getGameTime() & 0x7FFFFFFF));
        if (level() instanceof ServerLevel level) {
            Vec3 h = head(0);
            switch (act) {
                case RISE -> {
                    // the ground first: a rumble deep under the floor (the rest of the dig: tick)
                    level.playSound(null, base().x, base().y, base().z, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 6.0F, 0.35F);
                    level.playSound(null, base().x, base().y, base().z, SoundEvents.AMBIENT_BASALT_DELTAS_MOOD.value(), SoundSource.HOSTILE, 5.0F, 0.5F);
                }
                case GRAB -> {
                    level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.3F);
                    level.playSound(null, h.x, h.y, h.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5.0F, 0.4F);
                }
                case CHARGE -> level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 6.0F, 0.5F);
                case SLAM_L, SLAM_R, SWIPE_L, SWIPE_R, SLAM_BOTH -> level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 5.0F, 0.5F);
                case ROAR -> {
                    level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.35F);
                    level.playSound(null, h.x, h.y, h.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.4F);
                }
                case SINK -> {
                    // seized: the dead's hands burst out of the rift round its waist, and it roars
                    level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.45F);
                    level.playSound(null, base().x, base().y, base().z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 6.0F, 0.4F);
                    level.playSound(null, base().x, base().y, base().z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 6.0F, 0.35F);
                }
                case HEED -> level.playSound(null, h.x, h.y, h.z, SoundEvents.RAVAGER_AMBIENT, SoundSource.HOSTILE, 5.0F, 0.3F);
                default -> {}
            }
        }
    }

    public void sink() {
        if (act() == SINK) return;
        letGo();
        entityData.set(DATA_CLAW, -1);
        act(SINK);
    }

    /** Keeps it in the arena at least this many ticks longer. */
    public void keep(int ticks) { life = Math.max(life, ticks); }

    public void fury(int stage) { if (entityData.get(DATA_FURY) != stage) entityData.set(DATA_FURY, stage); }

    /** Summoned on its own (no boss behind it). */
    public boolean wild() { return wild; }

    /** Wild: where it stands now (it follows the ground as it wades). */
    void place(Vec3 at) { entityData.set(DATA_BASE, at.toVector3f()); }

    /** Dev and testing (/papon giant on a wild one): one of its acts now. */
    public boolean devAct(String move) {
        if (brain == null) return false;
        switch (move) {
            case "portal" -> portal(160);
            case "sink" -> sink();
            default -> { return brain.force(move); }
        }
        return true;
    }

    /** Its first tick on its own: where it was put is where it digs up out of the ground, facing the nearest player. */
    private void wake(ServerLevel level) {
        brain = new WildGiant(this);
        entityData.set(DATA_WALKER, true);
        Vec3 at = position();
        net.minecraft.world.entity.player.Player p = level.getNearestPlayer(at.x, at.y, at.z, 96, true);
        float yaw = p != null ? (float) (Mth.atan2(p.getZ() - at.z, p.getX() - at.x) * Mth.RAD_TO_DEG) - 90F : getYRot();
        entityData.set(DATA_BASE, at.toVector3f());
        entityData.set(DATA_FACING, yaw);
        fury(Mth.clamp(wildFury, 1, 3));
        act(RISE);
        entityData.set(DATA_HAND_L, handRest(0).toVector3f());
        entityData.set(DATA_HAND_R, handRest(1).toVector3f());
        aim(p != null ? p.getEyePosition() : at.add(forward().scale(20)));
        if (wildRift > 0) portal(wildRift + riseT());
        bar = new net.minecraft.server.level.ServerBossEvent(getDisplayName(), net.minecraft.world.BossEvent.BossBarColor.PURPLE,
                net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
        PaponNetwork.shake(level, at, 120, 0.7F, 40);
    }

    /** Wild: the rift's clock as a bar, for everyone near it. */
    private void tickBar(ServerLevel level) {
        if (bar == null || tickCount % 5 != 0) return;
        float left = portalLeft(0);
        bar.setProgress(left < 0 ? 1 : left);
        Vec3 b = base();
        for (net.minecraft.server.level.ServerPlayer p : level.players()) {
            boolean near = p.distanceToSqr(b) < 110 * 110;
            if (near && !bar.getPlayers().contains(p)) bar.addPlayer(p);
            else if (!near && bar.getPlayers().contains(p)) bar.removePlayer(p);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) bar.removeAllPlayers();
        if (brain != null && level() instanceof ServerLevel level) brain.clearBeams(level);
        letGo();
        super.remove(reason);
    }

    public int fury() { return entityData.get(DATA_FURY); }

    /** Hand {@code i} (0 its left, 1 its right) is going to come down on {@code at}. */
    public void handTarget(int i, Vec3 at) { entityData.set(i == 0 ? DATA_HAND_L : DATA_HAND_R, at.toVector3f()); }

    /** Where its eyes look (the lasers' end, or you). */
    public void aim(Vec3 at) {
        Vector3f v = at.toVector3f();
        if (!v.equals(entityData.get(DATA_AIM))) entityData.set(DATA_AIM, v);
    }

    public Vec3 aim() { return new Vec3(entityData.get(DATA_AIM)); }

    /** A swipe {@code r} blocks out from where it stands (the band its hand sweeps). */
    public void swipe(int act, double r) {
        entityData.set(DATA_SWIPE, (float) r);
        act(act);
    }

    public double swipeRadius() { return entityData.get(DATA_SWIPE); }

    public int act() { return entityData.get(DATA_ACT); }

    /** Ticks since the current act began (both sides: from the synced game tick). */
    public float actTime(float partial) {
        long now = level().getGameTime() & 0x7FFFFFFFL;
        long d = (now - entityData.get(DATA_ACT_AT)) & 0x7FFFFFFFL;
        return d > (1L << 30) ? 0 : d + partial;
    }

    /** How far up out of the floor it has come (0 under it, 1 risen): dug out in two heaves on its planted hands. */
    public float risen(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case RISE -> 0.5F * smooth((t - DIG_HEAVE) / 26F) + 0.5F * smooth((t - DIG_HEAVE - 30) / (RISE_T - DIG_HEAVE - 30F));
            case SINK -> dragRisen(t);
            default -> 1;
        };
    }

    /** Dragged under: jerked down, sinking between its hands as it holds on, lurching at each torn hand, then gone. */
    private static float dragRisen(float t) {
        if (t < DRAG_SEIZE) return 1 - 0.07F * smooth(t / DRAG_SEIZE);
        if (t < DRAG_TEAR_L) return 0.93F - 0.27F * smooth((t - DRAG_SEIZE) / (DRAG_TEAR_L - DRAG_SEIZE)) - 0.012F * Math.abs(Mth.sin(t * 0.9F));
        if (t < DRAG_TEAR_R + 10) return 0.66F - 0.3F * smooth((t - DRAG_TEAR_L) / (DRAG_TEAR_R + 10F - DRAG_TEAR_L));
        return 0.36F * (1 - smooth((t - DRAG_TEAR_R - 10) / (DRAG_UNDER - DRAG_TEAR_R - 10F)));
    }

    /** How far the floor has broken open round it as it digs (0 whole .. 1), for the cracks and the debris. */
    public float dug(float partial) {
        if (act() != RISE) return 1;
        return smooth(actTime(partial) / (DIG_HANDS + 8F));
    }

    /** How far below its risen place it is (blocks); ploughing through the floor it rides a little lower. */
    public double sunk(float partial) {
        double s = (1 - risen(partial)) * 46;
        if (walker()) return s;
        if (act() == GRAB) {
            float t = actTime(partial);
            s += 3.0 * Math.sin(Math.PI * Mth.clamp((t - GRAB_LOCK) / (GRAB_WADE - GRAB_LOCK), 0, 1));
        }
        if (act() == LUNGE) s += 3.5 * Math.sin(Math.PI * Mth.clamp((actTime(partial) - LUNGE_GO + 4) / (LUNGE_STOP - LUNGE_GO + 8F), 0, 1));
        return s;
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ------------------------------------------------------------------ in pieces, and without a hand (2026-12-27)

    /** How far it has come apart (0 whole .. 1 in pieces). */
    public float apart(float partial) {
        if (act() != PIECES) return 0;
        float t = actTime(partial);
        return t < PIECES_GATHER ? Mth.square(Mth.clamp(t / PIECES_LOOSE, 0, 1)) : 1 - smooth((t - PIECES_GATHER) / (PIECES_T - PIECES_GATHER - 6F));
    }

    /** Whether its pieces are about on their own. */
    public boolean loose() { return act() == PIECES && actTime(0) >= PIECES_LOOSE && actTime(0) < PIECES_GATHER; }

    /** Piece {@code k} (0 the skull, 1 its left hand, 2 its right; 3 the skull's turning, 4 the hands'), eased between ticks. */
    private Vec3 piece(int k, float partial) {
        if (level().isClientSide && looseN[k] != null) return looseO[k].lerp(looseN[k], partial);
        return new Vec3(entityData.get(k < 3 ? DATA_LOOSE[k] : k == 3 ? DATA_ROLL : DATA_CRAWL));
    }

    public Vec3 piece(int k) { return piece(k, 0); }

    /** Server: piece {@code k} is here now. Yaws are never wrapped, so nothing spins the long way round between two ticks. */
    public void piece(int k, Vec3 at) { entityData.set(k < 3 ? DATA_LOOSE[k] : k == 3 ? DATA_ROLL : DATA_CRAWL, at.toVector3f()); }

    public void comeApart(Vec3 skull, Vec3 left, Vec3 right) {
        float yaw = entityData.get(DATA_FACING);
        piece(0, skull);
        piece(1, left);
        piece(2, right);
        piece(3, new Vec3(yaw, 0, 20));
        piece(4, new Vec3(yaw, yaw, 0));
        act(PIECES);
    }

    /** The way a loose hand crawls. */
    public Vec3 crawl(int i, float partial) {
        Vec3 c = piece(4, partial);
        return act() == PIECES ? Vec3.directionFromRotation(0, (float) (i == 0 ? c.x : c.y)) : forward(partial);
    }

    /** In pieces: how wide its jaw is (degrees). */
    public float looseJaw(float partial) { return (float) piece(3, partial).z; }

    /** How much of hand {@code i} it has (0: shattered .. 1). */
    public float whole(int i, float partial) {
        int at = entityData.get(DATA_BROKEN[i]);
        if (at == 0) return 1;
        float d = ((now31() - at) & 0x7FFFFFFF) + partial;
        return smooth((d - HANDLESS) / REGROW);
    }

    public boolean hasHands() { return whole(0, 0) >= 1 && whole(1, 0) >= 1; }

    /** The hand held fast in the floor. */
    public void stuck(int i) {
        entityData.set(DATA_GRAB_HAND, i);
        act(STUCK);
    }

    /** ...is no more. */
    public void shatter(int i) {
        entityData.set(DATA_BROKEN[i], Math.max(1, now31()));
        entityData.set(DATA_GRAB_HAND, i);
        act(REEL);
    }

    /** La Palmada about {@code at} (on the floor). */
    public void clap(Vec3 at) {
        handTarget(0, at);
        handTarget(1, at);
        act(CLAP);
    }

    /** Hand {@code i} in La Palmada. */
    private Vec3 clapping(int i, Vec3 rest, float t, float partial) {
        Vec3 side = right(partial).scale(i == 0 ? 1 : -1), mid = handMark(i).add(0, 3.4, 0).subtract(forward(partial).scale(1.5));
        Vec3 wide = mid.add(side.scale(CLAP_WIDE)).add(0, 1.2, 0), shut = mid.add(side.scale(1.15));
        if (t < CLAP_OUT) return rest.lerp(wide, smooth(t / CLAP_OUT)).add(0, 5 * Math.sin(Math.PI * t / CLAP_OUT), 0);
        if (t < CLAP_GO) return wide.add(side.scale(1.4 * smooth((t - CLAP_OUT) / (CLAP_GO - CLAP_OUT))));
        if (t < CLAP_HIT) return mid.add(side.scale(clapAt(t)));
        if (t < CLAP_BACK) return shut.add(side.scale(0.25 * Math.sin(t * 2.6) * (1 - (t - CLAP_HIT) / (CLAP_BACK - CLAP_HIT))));
        return shut.lerp(rest, smooth((t - CLAP_BACK) / (CLAP_T - CLAP_BACK)));
    }

    /** How far each hand still is from the middle as they come together. */
    public static double clapAt(float t) {
        double k = Mth.clamp((t - CLAP_GO) / (CLAP_HIT - CLAP_GO), 0, 1);
        return Mth.lerp(k * k, CLAP_WIDE + 1.4, 1.15);
    }

    // ------------------------------------------------------------------ on its legs (the walker, 2026-10-06)

    /** On its legs (the spawn egg's giant), not waist deep in the floor (the boss's). */
    public boolean walker() { return entityData.get(DATA_WALKER); }

    /** How long its rise takes: the walker stands up on its legs after it has dug itself out. */
    public int riseT() { return walker() ? RISE_T + STAND_T : RISE_T; }

    /** A curve through keys {@code t0, v0, t1, v1, ...} (eased between them, held past the ends). */
    private static float keys(float t, float... kv) {
        if (t <= kv[0]) return kv[1];
        for (int i = 2; i < kv.length; i += 2) {
            if (t < kv[i]) return Mth.lerp(smooth((t - kv[i - 2]) / (kv[i] - kv[i - 2])), kv[i - 1], kv[i + 1]);
        }
        return kv[kv.length - 1];
    }

    /** The walker: how far down on its haunches (0 standing .. 1), as its hands go for the ground. */
    public float crouch(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case CHARGE -> keys(t, 0, 0.06F, 20, 0.2F);
            case LASER -> 0.2F;
            case SLAM_L, SLAM_R -> keys(t, 0, 0.06F, 9, 0.16F, SLAM_HIT, 0.9F, 30, 0.9F, SLAM_T, 0.06F);
            case SLAM_BOTH -> keys(t, SLAM2_UP, 0.06F, SLAM2_HIT - 6, 0.2F, SLAM2_HIT, 1F, SLAM2_HIT + 12, 1F, SLAM2_T, 0.06F);
            case SWIPE_L, SWIPE_R -> keys(t, 0, 0.06F, SWIPE_FROM - 6, 0.5F, SWIPE_FROM, 0.85F, SWIPE_TO + 4, 0.85F, SWIPE_T, 0.06F);
            case ROAR -> keys(t, 0, 0.06F, 14, 0.3F, 36, 0.3F, ROAR_T, 0.06F);
            case LUNGE -> keys(t, 0, 0.06F, LUNGE_GO, 0.45F, LUNGE_GO + 6, 0.7F, LUNGE_STOP + 8, 0.7F, LUNGE_T, 0.06F);
            case STOMP -> keys(t, 0, 0.06F, STOMP_UP, 0.2F, STOMP_HIT, 0.45F, STOMP_HIT + 8, 0.45F, STOMP_T, 0.06F);
            case GRAB -> !caught() || t < GRAB_CLOSE
                    ? keys(t, GRAB_LOCK, 0.06F, GRAB_WADE, 0.35F, GRAB_CLOSE, 0.9F, GRAB_CLOSE + 12, 0.9F, GRAB_T_MISS, 0.06F)
                    : keys(t, GRAB_CLOSE, 0.9F, GRAB_LIFT, 0.05F, GRAB_SLAM_UP, 0.05F, GRAB_SLAM, 0.9F, GRAB_T_HELD - 22, 0.9F, GRAB_T_HELD, 0.06F);
            default -> 0.06F;
        };
    }

    /** The walker: how far it bends forward at the hips (radians; back, below 0): hunched a little standing, right over to the ground. */
    public float bend(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case CHARGE -> keys(t, 0, 0.14F, 20, 0.32F);
            case LASER -> 0.32F;
            case SLAM_L, SLAM_R -> keys(t, 0, 0.14F, 9, -0.1F, SLAM_HIT, 1F, 30, 1F, SLAM_T, 0.14F);
            case SLAM_BOTH -> keys(t, 0, 0.14F, SLAM2_UP, -0.26F, SLAM2_HIT - 6, -0.26F, SLAM2_HIT, 1.05F, SLAM2_HIT + 12, 1.05F, SLAM2_T, 0.14F);
            case SWIPE_L, SWIPE_R -> keys(t, 0, 0.14F, SWIPE_FROM - 6, 0.5F, SWIPE_FROM, 0.9F, SWIPE_TO + 4, 0.9F, SWIPE_T, 0.14F);
            case ROAR -> keys(t, 0, 0.14F, 14, -0.36F, 24, 0.5F, 36, 0.5F, ROAR_T, 0.14F);
            case LUNGE -> keys(t, 0, 0.14F, LUNGE_GO, -0.3F, LUNGE_GO + 6, 1F, LUNGE_STOP + 8, 1F, LUNGE_T, 0.14F);
            case STOMP -> keys(t, 0, 0.14F, STOMP_UP, -0.06F, STOMP_HIT, 0.45F, STOMP_HIT + 8, 0.45F, STOMP_T, 0.14F);
            case HEED -> 0.14F + 0.2F * Mth.sin(Mth.PI * Mth.clamp(t / HEED_T, 0, 1));
            // hunched over its hands as it hauls itself out, then up on its legs
            case RISE -> keys(t, RISE_T - 14, 0.7F, riseT(), 0.14F);
            // held down clinging to the ground, then thrown back screaming at the sky
            case SINK -> keys(t, 0, 0.14F, DRAG_SEIZE, -0.26F, DRAG_CLING, 1F, DRAG_TEAR_L, 1F, DRAG_TEAR_L + 24, -0.2F);
            case GRAB -> !caught() || t < GRAB_CLOSE
                    ? keys(t, 0, 0.14F, GRAB_LOCK, -0.2F, GRAB_WADE, 0.5F, GRAB_CLOSE, 1.05F, GRAB_CLOSE + 12, 1.05F, GRAB_T_MISS, 0.14F)
                    : keys(t, GRAB_CLOSE, 1.05F, GRAB_LIFT, -0.15F, GRAB_BRING, 0.2F, GRAB_BLAST, 0.2F, GRAB_SLAM_UP, -0.2F, GRAB_SLAM, 1.05F,
                    GRAB_T_HELD - 22, 1.05F, GRAB_T_HELD, 0.14F);
            default -> 0.14F;
        };
    }

    /** Its trunk's up: bent forward at the hips on its legs; straight up out of the floor waist deep. */
    public Vec3 torsoUp(float partial) {
        if (!walker()) return UP;
        double b = bend(partial);
        return UP.scale(Math.cos(b)).add(forward(partial).scale(Math.sin(b)));
    }

    /** Its trunk's forward (square to {@link #torsoUp}). */
    public Vec3 torsoForward(float partial) {
        if (!walker()) return forward(partial);
        double b = bend(partial);
        return forward(partial).scale(Math.cos(b)).subtract(UP.scale(Math.sin(b)));
    }

    /** The walker: its waist over the ground, before its feet have a say: standing or down on its haunches; up out of the ground; pulled under. */
    private double lift(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case RISE -> STAND * smooth((t - RISE_T + 14) / (STAND_T + 14F));
            case SINK -> STAND * (1 - smooth(t / DRAG_CLING));
            default -> STAND - CROUCH * crouch(partial);
        };
    }

    /**
     * The middle of its waist, where the spine meets the pelvis. The boss's giant: in the floor where it stands. The walker: up on
     * its legs, the hips back as it squats, over toward the foot it stands on while the other steps, and never higher than its legs
     * reach from its feet (so it dips as it strides).
     */
    public Vec3 pelvis(float partial) {
        Vec3 b = base(partial);
        double y = b.y - sunk(partial);
        if (!walker()) return new Vec3(b.x, y, b.z);
        Vec3 f = forward(partial), r = right(partial);
        int a = act();
        Vec3 p = new Vec3(b.x, y + lift(partial), b.z);
        if (a == RISE || a == SINK || feet[0] == null) return p;
        p = p.subtract(f.scale(2.5 * crouch(partial)));
        for (int i = 0; i < 2; i++) {
            float k = step(i, partial);
            if (k >= 0) p = p.add(r.scale((i == 0 ? -1 : 1) * 0.9 * Math.sin(Math.PI * k)));
        }
        Vec3 u = torsoUp(partial);
        double reach = (FEMUR + TIBIA) * 0.985;
        for (int i = 0; i < 2; i++) {
            if (step(i, partial) >= 0) continue;
            Vec3 hip = p.add(u.scale(-HIP_DOWN)).add(r.scale((i == 0 ? 1 : -1) * HIP_OUT));
            Vec3 an = ankle(i, partial);
            double h2 = Mth.square(hip.x - an.x) + Mth.square(hip.z - an.z);
            double top = an.y + Math.sqrt(Math.max(1, reach * reach - h2)) + (p.y - hip.y);
            if (p.y > top) p = new Vec3(p.x, top, p.z);
        }
        return p;
    }

    /** The walker's hip joint {@code i} (0 its left, 1 its right: the hands' sides). */
    public Vec3 hipJoint(int i, float partial) {
        return pelvis(partial).add(torsoUp(partial).scale(-HIP_DOWN)).add(right(partial).scale((i == 0 ? 1 : -1) * HIP_OUT));
    }

    /** Where foot {@code i}'s sole is (on the ground, or in the air mid-step). */
    public Vec3 foot(int i, float partial) {
        if (feet[i] == null) return base(partial).add(right(partial).scale((i == 0 ? 1 : -1) * FOOT_OUT));
        return level().isClientSide ? feetO[i].lerp(feet[i], partial) : feet[i];
    }

    public Vec3 ankle(int i, float partial) { return foot(i, partial).add(0, ANKLE, 0); }

    /** The way foot {@code i} points (a yaw, degrees). */
    public float footYaw(int i, float partial) {
        if (feet[i] == null) return facing(partial);
        return level().isClientSide ? Mth.rotLerp(partial, footYawO[i], footYaw[i]) : footYaw[i];
    }

    /** How far through a step foot {@code i} is (0..1), or -1 planted. */
    public float step(int i, float partial) {
        if (!level().isClientSide || stepKO[i] < 0 || stepK[i] < 0) return stepK[i];
        return Mth.lerp(partial, stepKO[i], stepK[i]);
    }

    /** The knee of leg {@code i}: two bones from the hip to the ankle, bent forward and a little out. */
    public Vec3 knee(int i, float partial) {
        Vec3 h = hipJoint(i, partial), a = ankle(i, partial);
        Vec3 pole = forward(partial).add(right(partial).scale((i == 0 ? 1 : -1) * 0.22));
        return joint(h, a, FEMUR, TIBIA, pole);
    }

    /** The joint between two bones {@code l1}, {@code l2} long from {@code a} to {@code b}, bent toward {@code pole}. */
    public static Vec3 joint(Vec3 a, Vec3 b, double l1, double l2, Vec3 pole) {
        Vec3 d = b.subtract(a);
        double len = Mth.clamp(d.length(), 1e-3, l1 + l2 - 0.01);
        Vec3 dir = d.lengthSqr() < 1e-8 ? new Vec3(0, -1, 0) : d.normalize();
        double x = (l1 * l1 - l2 * l2 + len * len) / (2 * len);
        double h = Math.sqrt(Math.max(0, l1 * l1 - x * x));
        Vec3 perp = pole.subtract(dir.scale(pole.dot(dir)));
        perp = perp.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : perp.normalize();
        return a.add(dir.scale(x)).add(perp.scale(h));
    }

    /** La Pisada: which foot comes down. */
    public int stompFoot() { return entityData.get(DATA_GRAB_HAND); }

    /** La Pisada: foot {@code i} comes down on {@code at}. */
    public void stomp(int i, Vec3 at) {
        entityData.set(DATA_GRAB_TO, at.toVector3f());
        entityData.set(DATA_GRAB_HAND, i);
        act(STOMP);
    }

    /** Where foot {@code i} stands at rest under it. */
    private Vec3 stance(int i, Vec3 b, Vec3 r) { return b.add(r.scale((i == 0 ? 1 : -1) * FOOT_OUT)); }

    /** The ground at x, z: the top of the first solid block (leaves and water not) down from a little over {@code near}. */
    private double groundAt(double x, double z, double near) {
        net.minecraft.core.BlockPos.MutableBlockPos m = new net.minecraft.core.BlockPos.MutableBlockPos();
        int x0 = Mth.floor(x), z0 = Mth.floor(z), top = Mth.floor(near) + 10;
        for (int y = top; y >= top - 34; y--) {
            m.set(x0, y, z0);
            net.minecraft.world.level.block.state.BlockState s = level().getBlockState(m);
            if (!s.isAir() && s.blocksMotion() && !s.is(net.minecraft.tags.BlockTags.LEAVES)) return y + 1;
        }
        return near;
    }

    /**
     * Its feet, one tick (both sides alike, from where it stands): each stays planted where it is until the giant has gone on
     * {@link #STEP_AT} without it or turned from it, then steps (one at a time unless it is running) to its place under it, a
     * little past it the way it is going, lifted in an arc, quicker the faster it goes; the server stomps where each lands. Rising,
     * the legs come up out of the ground under it, the left knee first; dragged under, they go down into it.
     */
    /** The act (its start tick) the stomping foot last took off for. */
    private int stompSeen = -1;

    private void tickFeet() {
        float sp = level().isClientSide ? 1F : 0F;
        Vec3 b = base(sp), r = right(sp);
        float yaw = facing(sp);
        boolean init = feet[0] == null;
        for (int i = 0; i < 2; i++) {
            feetO[i] = feet[i];
            footYawO[i] = footYaw[i];
            stepKO[i] = stepK[i];
        }
        Vec3 vel = lastBase == null ? Vec3.ZERO : b.subtract(lastBase).multiply(1, 0, 1);
        lastBase = b;
        double speed = vel.length();
        int a = act();
        if (init || a == RISE || a == SINK) {
            Vec3 p = pelvis(sp);
            for (int i = 0; i < 2; i++) {
                Vec3 at = init || a == RISE ? stance(i, b, r).add(forward(sp).scale(a == RISE && i == 0 ? 3 : 0)) : feet[i];
                double down = a == SINK ? STAND - HIP_DOWN - ANKLE : i == 0 ? 15.5 : 22.0;
                double y = init && a != RISE ? groundAt(at.x, at.z, b.y)
                        : Math.min(a == SINK ? feet[i].y : groundAt(at.x, at.z, b.y), p.y - HIP_DOWN - ANKLE - down);
                feet[i] = new Vec3(at.x, y, at.z);
                if (a != SINK) footYaw[i] = yaw;
                stepK[i] = -1;
                if (init) {
                    feetO[i] = feet[i];
                    footYawO[i] = yaw;
                }
            }
            return;
        }
        int stomper = a == STOMP ? stompFoot() : -1;
        for (int i = 0; i < 2; i++) {
            if (i == stomper) {
                // La Pisada: the knee up, the foot hung over your spot, then down on it
                float t = actTime(sp);
                Vec3 mark = goingTo();
                int began = entityData.get(DATA_ACT_AT);
                if (stepFrom[i] == null || stompSeen != began) {
                    stompSeen = began;
                    stepFrom[i] = feetO[i] != null ? feetO[i] : feet[i];
                    yawFrom[i] = footYaw[i];
                }
                Vec3 hang = stepFrom[i].lerp(mark, 0.6).add(0, 14, 0);
                if (t < STOMP_UP) feet[i] = stepFrom[i].lerp(hang, smooth(t / STOMP_UP));
                else if (t < STOMP_HIT) {
                    float k = (t - STOMP_UP) / (STOMP_HIT - STOMP_UP);
                    feet[i] = hang.lerp(mark, k * k);
                } else feet[i] = mark;
                footYaw[i] = yaw;
                stepK[i] = t < STOMP_HIT ? Math.min(0.49F, 0.49F * t / STOMP_UP) : -1;
                continue;
            }
            if (stepK[i] < 0) continue;
            stepK[i] = Math.min(1, stepK[i] + 1F / stepLen[i]);
            float k = stepK[i], e = smooth(k);
            double lift = Mth.clamp(stepFrom[i].distanceTo(stepTo[i]) * 0.4, 1.4, 5.5);
            Vec3 h = stepFrom[i].lerp(stepTo[i], e);
            feet[i] = h.add(0, lift * Math.sin(Math.PI * k), 0);
            footYaw[i] = yawFrom[i] + Mth.wrapDegrees(yawTo[i] - yawFrom[i]) * e;
            if (k >= 1) {
                feet[i] = stepTo[i];
                stepK[i] = -1;
                if (level() instanceof ServerLevel level) landed(level, i);
            }
        }
        stillTicks = speed < 0.01 ? stillTicks + 1 : 0;
        if (a == STOMP) return;
        double[] err = new double[2];
        for (int i = 0; i < 2; i++) {
            Vec3 at = stance(i, b, r);
            err[i] = Math.sqrt(Mth.square(feet[i].x - at.x) + Mth.square(feet[i].z - at.z));
        }
        Vec3 dir = speed > 0.02 ? vel.scale(1 / speed) : Vec3.ZERO;
        int first = err[0] >= err[1] ? 0 : 1;
        for (int n = 0; n < 2; n++) {
            int i = n == 0 ? first : 1 - first;
            if (stepK[i] >= 0) continue;
            float yawErr = Math.abs(Mth.wrapDegrees(footYaw[i] - yaw));
            boolean need = err[i] > STEP_AT || yawErr > 40 || stillTicks > 16 && (err[i] > 1.4 || yawErr > 12);
            boolean otherUp = stepK[1 - i] >= 0 && stepK[1 - i] < 0.6F;
            if (!need || otherUp && err[i] < STEP_AT * 2.2) continue;
            Vec3 to = stance(i, b, r).add(dir.scale(Math.min(STEP_AT * 0.85, speed * 16)));
            stepFrom[i] = feet[i];
            stepTo[i] = new Vec3(to.x, groundAt(to.x, to.z, b.y), to.z);
            yawFrom[i] = footYaw[i];
            yawTo[i] = yaw;
            stepLen[i] = Mth.clamp((int) Math.round(18 - speed * 14), 6, 18);
            stepK[i] = 0;
        }
    }

    /** A foot down: the ground shakes and thuds, dust, and whoever it came down on (WildGiant.stomp). */
    private void landed(ServerLevel level, int i) {
        Vec3 at = feet[i];
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_STEP, SoundSource.HOSTILE, 6.0F, 0.4F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 5.0F, 0.35F);
        PaponNetwork.shake(level, at, 56, 0.35F, 8);
        Fx.dust(level, at, 3.2, 10);
        if (brain != null) brain.stomp(level, at, 0.08F, 3.4);
    }

    /** Where it stands: on the floor, at the end it rose at; wading toward you through the floor in La Mano. */
    public Vec3 base() { return base(0); }

    public Vec3 base(float partial) {
        Vec3 at = level().isClientSide && baseN != null ? baseO.lerp(baseN, partial) : syncedBase();
        int a = act();
        if (a != GRAB && a != LUNGE && a != HEAVE && a != BRACE) return at;
        Vector3f to = entityData.get(DATA_GRAB_TO);
        if (to.lengthSquared() == 0) return at;
        float t = actTime(partial);
        return at.lerp(new Vec3(to), a == GRAB ? wade(t) : a == HEAVE || a == BRACE ? smooth(t / (a == BRACE ? 18F : 26F)) : lunge(t));
    }

    private Vec3 syncedBase() {
        Vector3f b = entityData.get(DATA_BASE);
        return b.lengthSquared() == 0 ? position() : new Vec3(b);
    }

    /** How far along its wade it is (0 .. 1). */
    private static double wade(float t) { return smooth((t - GRAB_LOCK) / (GRAB_WADE - GRAB_LOCK)); }

    /** How far along its lunge (0 .. 1): a burst, fastest at the start, braking into the end. */
    private static double lunge(float t) {
        float k = Mth.clamp((t - LUNGE_GO) / (LUNGE_STOP - LUNGE_GO), 0, 1);
        return 1 - (1 - k) * (1 - k) * (1 - k);
    }

    public float facing(float partial) {
        float yaw = level().isClientSide && baseN != null ? Mth.rotLerp(partial, facingO, facingN) : entityData.get(DATA_FACING);
        int a = act();
        if (a != GRAB && a != LUNGE && a != HEAVE && a != BRACE) return yaw;
        float k = smooth(actTime(partial) / (a == LUNGE ? 12F : 18F));
        return yaw + Mth.wrapDegrees(entityData.get(DATA_GRAB_YAW) - yaw) * k;
    }

    /**
     * (2026-10-06) It hunts you: wades toward {@code to} through the floor at {@code speed} blocks a tick, turning to face where it
     * goes ({@code turn} degrees a tick; it turns first, then walks); only between its acts.
     */
    public void stalk(Vec3 to, double speed, float turn) {
        if (act() != IDLE) return;
        Vec3 b = syncedBase();
        Vec3 d = new Vec3(to.x - b.x, 0, to.z - b.z);
        double len = d.length();
        float yaw = entityData.get(DATA_FACING);
        if (len > 0.5) {
            float want = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            float diff = Mth.wrapDegrees(want - yaw);
            yaw += Mth.clamp(diff, -turn, turn);
            entityData.set(DATA_FACING, yaw);
            double go = Math.min(speed, len) * Math.max(0, Math.cos(Math.toRadians(diff)));
            if (go > 1e-3) {
                entityData.set(DATA_BASE, b.add(d.normalize().scale(go)).toVector3f());
                wading = go;
            }
        }
    }

    /** Round on the spot toward {@code at}, whatever it is doing. */
    public void turnTo(Vec3 at, float most) {
        Vec3 b = syncedBase();
        float yaw = entityData.get(DATA_FACING), want = (float) (Mth.atan2(at.z - b.z, at.x - b.x) * Mth.RAD_TO_DEG) - 90F;
        entityData.set(DATA_FACING, yaw + Mth.clamp(Mth.wrapDegrees(want - yaw), -most, most));
    }

    /** La Embestida: throws itself through the floor to {@code to}. */
    public void lungeTo(Vec3 to) {
        Vec3 from = syncedBase();
        entityData.set(DATA_GRAB_TO, to.toVector3f());
        entityData.set(DATA_GRAB_YAW, (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90F);
        act(LUNGE);
    }

    public Vec3 forward() { return forward(0); }

    public Vec3 forward(float partial) { return Vec3.directionFromRotation(0, facing(partial)); }

    public Vec3 right(float partial) {
        Vec3 f = forward(partial);
        return new Vec3(-f.z, 0, f.x);
    }

    public Vec3 right() {
        Vec3 f = forward();
        return new Vec3(-f.z, 0, f.x);
    }

    /** How it leans at {@code partial}: forward into a slam or a laser, back in a roar (blocks of the skull's travel). */
    public double lean(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case CHARGE -> 1.6 * smooth(t / 20F);
            case LASER -> 2.0;
            case SLAM_BOTH -> t < SLAM2_UP ? -1.8 * smooth(t / SLAM2_UP) : t < SLAM2_HIT ? -1.8 + 5.6 * smooth((t - SLAM2_UP) / (SLAM2_HIT - SLAM2_UP))
                    : 3.8 * (1 - smooth((t - SLAM2_HIT - 8) / 16F));
            case SLAM_L, SLAM_R -> t < 9 ? -0.8 * smooth(t / 9F) : t < SLAM_HIT ? 2.6 * smooth((t - 9) / (SLAM_HIT - 9F)) : 2.6 * (1 - smooth((t - 28) / 12F));
            case ROAR -> t < 14 ? -3.2 * smooth(t / 14F) : t < 36 ? -3.2 + 6.4 * smooth((t - 14) / 10F) : 3.2 * (1 - smooth((t - 36) / 14F));
            case RISE -> t < DIG_HEAVE ? 3.0 : 3.0 * (1 - smooth((t - DIG_HEAVE - 30) / 30F));       // hunched over its hands as it hauls
            case GRAB -> grabLean(t);
            case HEED -> 1.2 * Math.sin(Math.PI * Mth.clamp(t / HEED_T, 0, 1));
            case CLAP -> t < CLAP_GO ? -2.2 * smooth(t / CLAP_OUT) : t < CLAP_HIT ? -2.2 + 7.4 * smooth((t - CLAP_GO) / (CLAP_HIT - CLAP_GO)) : 5.2 * (1 - smooth((t - CLAP_BACK) / (CLAP_T - CLAP_BACK)));
            // bent over the hand it cannot pull out, heaving at it
            case STUCK -> 4.6 - 2.4 * Math.max(0, Math.sin(t * 0.42)) - (t > STUCK_T - 10 ? 4.6 * smooth((t - STUCK_T + 10) / 10F) : 0);
            // down on its elbows, its head being pulled up off its neck
            case BRACE -> 4.5 * smooth(t / BRACE_DOWN) * (1 - smooth((t - BRACE_HOLD) / 12F)) - 2.5 * smooth((t - 34) / 16F) * (1 - smooth((t - BRACE_HOLD) / 12F)) + 0.3 * Math.sin(t * 1.3);
            // down over it to dig, back under the weight of it, over its near edge with its teeth
            case HEAVE -> t < LosaEntity.LIFT ? 7 * smooth(t / 26F) : t < LosaEntity.UP ? 7 - 8 * smooth((t - LosaEntity.LIFT) / 40F) : -1 + (entityData.get(DATA_CALM) ? 0 : 9.5 * LosaEntity.bite(t));
            case REEL -> t < 12 ? 4.6 - 9.4 * smooth(t / 12F) : -4.8 * (1 - smooth((t - 48) / (REEL_T - 48F)));
            case SINK -> t < DRAG_SEIZE ? -2.6 * smooth(t / DRAG_SEIZE) : t < DRAG_CLING ? -2.6 + 8.6 * smooth((t - DRAG_SEIZE) / (DRAG_CLING - DRAG_SEIZE))
                    : t < DRAG_TEAR_L ? 6.0 : 6.0 * (1 - smooth((t - DRAG_TEAR_L) / 30F));
            case LUNGE -> t < LUNGE_GO ? -3.2 * smooth(t / LUNGE_GO) : t < LUNGE_STOP ? -3.2 + 12.2 * smooth((t - LUNGE_GO) / (LUNGE_STOP - LUNGE_GO))
                    : 9 * (1 - smooth((t - LUNGE_STOP - 6) / (LUNGE_T - LUNGE_STOP - 6F)));
            default -> 0;
        };
    }

    /** La Mano: reared back, then bent right over the arena after you, straightening as it lifts you (or slowly, missed). */
    private double grabLean(float t) {
        if (t < GRAB_LOCK) return -2.2 * smooth(t / GRAB_LOCK);
        if (t < GRAB_WADE) return -2.2 + 9.2 * smooth((t - GRAB_LOCK) / (GRAB_WADE - GRAB_LOCK));
        if (t < GRAB_CLOSE) return 7 + 8 * smooth((t - GRAB_WADE) / (GRAB_CLOSE - GRAB_WADE));
        if (caught()) {
            // reared back holding you up; leaning in to its face; recoiling from the blast; bent right over into the slam, spent
            if (t < GRAB_LIFT) return 15 - 17 * smooth((t - GRAB_CLOSE) / (GRAB_LIFT - GRAB_CLOSE));
            if (t < GRAB_BRING) return -2 + 5.5 * smooth((t - GRAB_LIFT) / (GRAB_BRING - GRAB_LIFT));
            if (t < GRAB_BLAST) return 3.5;
            if (t < GRAB_SLAM_UP) return 3.5 - 4.5 * smooth((t - GRAB_BLAST) / (GRAB_SLAM_UP - GRAB_BLAST));
            if (t < GRAB_SLAM) return -1 + 11 * smooth((t - GRAB_SLAM_UP) / (GRAB_SLAM - GRAB_SLAM_UP));
            return 10 * (1 - smooth((t - GRAB_T_HELD + 22) / 22F));
        }
        if (t < GRAB_CLOSE + 12) return 15;
        return 15 * (1 - smooth((t - GRAB_CLOSE - 12) / (GRAB_T_MISS - GRAB_CLOSE - 12F)));
    }

    /** La Mano's reaching hand (0 its left, 1 its right). */
    public int grabHand() { return entityData.get(DATA_GRAB_HAND); }

    /** Whom it holds in its fist (an entity id), or -1. */
    public int held() { return entityData.get(DATA_HELD); }

    /** This La Mano caught someone (the hand lifts and throws, rather than pressing the floor and going back). */
    public boolean caught() { return entityData.get(DATA_CAUGHT); }

    /** Where La Mano wades to or La Embestida ends (what {@link #grab} and {@link #lungeTo} sync), zero when it is going nowhere. */
    public Vec3 goingTo() { return new Vec3(entityData.get(DATA_GRAB_TO)); }

    /** Takes hold of the floor in front of {@code to}, facing {@code yaw}: hung from the sky (boss/Losa). */
    public void heave(Vec3 to, float yaw) { heave(to, yaw, false); }

    void heave(Vec3 to, float yaw, boolean calm) {
        entityData.set(DATA_CALM, calm);
        entityData.set(DATA_GRAB_TO, to.toVector3f());
        entityData.set(DATA_GRAB_YAW, yaw);
        entityData.set(DATA_LET, -1);
        act(HEAVE);
    }

    void brace(Vec3 to, float yaw) {
        if (act() == BRACE) settleGrab();
        entityData.set(DATA_GRAB_TO, to.toVector3f());
        entityData.set(DATA_GRAB_YAW, yaw);
        act(BRACE);
    }

    /** (BRACE) Hand {@code i}: up and over, claws into the floor, and there, dragged at. */
    private Vec3 bracing(int i, Vec3 rest, float t) {
        Vec3 in = handMark(i).add(0, 1.1, 0);
        double k = t < BRACE_DOWN ? smooth(t / BRACE_DOWN) : 1 - smooth((t - BRACE_HOLD) / (BRACE_T - BRACE_HOLD)), pull = Mth.clamp((t - 34) / 20F, 0, 1);
        return rest.lerp(in, k).add(0.14 * pull * k * Math.sin(t * 2.3 + i), (t < BRACE_DOWN ? 9 * Math.sin(Math.PI * t / BRACE_DOWN) : 0) + 0.2 * pull * k * Math.sin(t * 1.7 + i), 0);
    }

    void letFall() { if (entityData.get(DATA_LET) < 0) entityData.set(DATA_LET, (int) actTime(0)); }

    void heaved() {
        if (act() != HEAVE && act() != BRACE) return;
        settleGrab();
        act(IDLE);
    }

    /** (HEAVE) Hand {@code i}: on its side of the piece of floor it holds (boss/LosaEntity). */
    private Vec3 heaving(int i, Vec3 rest, float t, float partial) {
        int side = i == 0 ? 1 : -1, let = entityData.get(DATA_LET);
        double[] h = LosaEntity.hand(side, t, let < 0 ? -1 : t - let, entityData.get(DATA_CALM));
        Vec3 at = base(partial).add(right(partial).scale(h[0])).add(0, h[1], 0).add(forward(partial).scale((entityData.get(DATA_CALM) ? LosaEntity.STAGE_FWD : LosaEntity.FWD) + h[2]));
        return h[3] > 0 ? at.lerp(rest, h[3]) : at;
    }

    /**
     * La Mano: it wades to {@code to} (turned to face {@code faceTo}) and its hand {@code hand} comes down on {@code mark}
     * (set by the caller once it has picked where you will be).
     */
    public void grab(Vec3 to, Vec3 faceTo, int hand) {
        Vec3 from = base();
        entityData.set(DATA_GRAB_TO, to.toVector3f());
        entityData.set(DATA_GRAB_YAW, (float) (Mth.atan2(faceTo.z - to.z, faceTo.x - to.x) * Mth.RAD_TO_DEG) - 90F);
        entityData.set(DATA_GRAB_HAND, hand);
        entityData.set(DATA_HELD, -1);
        entityData.set(DATA_CAUGHT, false);
        entityData.set(DATA_STRUGGLE, 0);
        handTarget(hand, faceTo);
        act(GRAB);
        if (from.distanceToSqr(to) < 1e-4) entityData.set(DATA_GRAB_TO, new Vector3f());
    }

    /** It has {@code e} in its fist (riding it, held where its hand is: {@link #positionRider}). */
    public void hold(net.minecraft.world.entity.Entity e) {
        e.stopRiding();
        e.startRiding(this, true);
        entityData.set(DATA_HELD, e.getId());
        entityData.set(DATA_CAUGHT, true);
    }

    /** Lets go of whoever it holds. */
    public void letGo() {
        int id = held();
        entityData.set(DATA_HELD, -1);
        net.minecraft.world.entity.Entity e = id >= 0 ? level().getEntity(id) : null;
        if (e != null && e.getVehicle() == this) {
            releasing = true;
            e.stopRiding();
            releasing = false;
        }
    }

    /** Whether it holds {@code e} and is not letting go (no climbing down out of its fist). */
    public boolean holds(net.minecraft.world.entity.Entity e) { return !releasing && held() == e.getId(); }

    /** At the end of La Mano: it stays where it waded to, facing where it reached. */
    private void settleGrab() {
        Vector3f to = entityData.get(DATA_GRAB_TO);
        if (to.lengthSquared() > 0) entityData.set(DATA_BASE, new Vector3f(to));
        entityData.set(DATA_FACING, entityData.get(DATA_GRAB_YAW));
        entityData.set(DATA_GRAB_TO, new Vector3f());
    }

    /**
     * Let go, whoever it held stays where its fist had them (on the floor after the slam, in the air when they wriggle
     * free). The default put them at this entity's own position, the arena's middle (where it is kept for its tracking
     * range), and the client does its own dismount: a slammed player came up in the middle of the arena.
     */
    @Override
    public Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity passenger) { return passenger.position(); }

    @Override
    protected void positionRider(net.minecraft.world.entity.Entity passenger, MoveFunction move) {
        if (passenger.getId() == held()) {
            Vec3 h = hand(grabHand(), 0);
            // hanging out of the bottom of its fist (your eyes clear of its knuckles: you see its face)
            move.accept(passenger, h.x, Math.max(syncedBase().y + 0.05, h.y - 2.6), h.z);
            passenger.fallDistance = 0;
            return;
        }
        super.positionRider(passenger, move);
    }

    @Override
    public boolean shouldRiderSit() { return false; }

    /** The skull's centre (world), bobbing as it breathes, leaning with what it does. */
    public Vec3 head(float partial) {
        Vec3 h = level(partial);
        float k = 1 - apart(partial);
        if (k <= 0) return h;
        Vec3[] ax = skullAxes(partial);
        Vec3 up = torsoUp(partial), f = torsoForward(partial);
        return h.add(ax[1].subtract(up).scale(NECK_UP * k)).add(ax[2].subtract(f).scale(NECK_FWD * k));
    }

    /** Where its head is as it looks straight ahead. */
    private Vec3 level(float partial) {
        double breath = fury() >= 3 ? 0.11 : fury() == 2 ? 0.08 : 0.05;
        double bob = Math.sin((tickCount + partial) * breath) * 0.5;
        if (walker()) return pelvis(partial).add(torsoForward(partial).scale(HEAD_FWD)).add(torsoUp(partial).scale(HEAD_Y)).add(0, bob, 0);
        if (act() == PIECES) {
            float t = actTime(partial), k = apart(partial);
            Vec3 on = base(partial).add(forward(partial).scale(HEAD_FWD)).add(0, HEAD_Y + bob, 0);
            return on.lerp(piece(0, partial), k).add(0, t >= PIECES_GATHER ? 7 * Math.sin(Math.PI * k) : 0, 0);
        }
        return base(partial).add(forward(partial).scale(HEAD_FWD + lean(partial))).add(0, HEAD_Y - sunk(partial) + bob - Math.abs(lean(partial)) * 0.25, 0);
    }

    /** The skull's turn toward what it looks at (radians from straight ahead, toward its right positive; and up). */
    public float[] look(float partial) {
        float[] l = level().isClientSide ? new float[]{Mth.lerp(partial, lookYawO, lookYaw), Mth.lerp(partial, lookPitchO, lookPitch)} : lookWant();
        l[1] += actPitch(partial);
        return l;
    }

    /** The skull thrown back in a roar, ducked as it charges its eyes, recoiling as the lasers fire, nodding into a slam. */
    private float actPitch(float partial) {
        float t = actTime(partial);
        return switch (act()) {
            case ROAR -> t < 14 ? 0.55F * smooth(t / 14F) : t < 36 ? 0.55F - 0.85F * smooth((t - 14) / 8F) : -0.3F * (1 - smooth((t - 36) / 14F));
            case CHARGE -> -0.12F * smooth(t / 20F);
            case LASER -> 0.05F + 0.02F * Mth.sin(t * 2.1F);
            case SLAM_BOTH -> t < SLAM2_UP ? 0.3F * smooth(t / SLAM2_UP) : t < SLAM2_HIT ? 0.3F - 0.6F * smooth((t - SLAM2_UP) / (SLAM2_HIT - SLAM2_UP))
                    : -0.3F * (1 - smooth((t - SLAM2_HIT - 6) / 16F));
            case RISE -> 0.35F * (1 - smooth((t - DIG_HEAVE) / (RISE_T - DIG_HEAVE)));
            case GRAB -> t < GRAB_LOCK ? 0.3F * smooth(t / GRAB_LOCK) : t < GRAB_CLOSE ? 0.3F - 0.75F * smooth((t - GRAB_LOCK) / (GRAB_CLOSE - GRAB_LOCK))
                    : caught() ? caughtPitch(t) : -0.45F * (1 - smooth((t - GRAB_CLOSE - 12) / 26F));
            case LUNGE -> t < LUNGE_GO ? 0.4F * smooth(t / LUNGE_GO) : t < LUNGE_STOP ? 0.4F - 0.8F * smooth((t - LUNGE_GO) / 6F)
                    : -0.4F * (1 - smooth((t - LUNGE_STOP) / (LUNGE_T - LUNGE_STOP)));
            case CLAP -> t < CLAP_GO ? 0.22F * smooth(t / CLAP_OUT) : t < CLAP_HIT ? 0.22F - 0.5F * smooth((t - CLAP_GO) / (CLAP_HIT - CLAP_GO)) : -0.28F * (1 - smooth((t - CLAP_BACK) / (CLAP_T - CLAP_BACK)));
            case STUCK -> -0.35F + 0.3F * (float) Math.max(0, Math.sin(t * 0.42));
            case BRACE -> 0.55F * smooth((t - 30) / 14F) * (1 - smooth((t - BRACE_HOLD) / 12F));
            case HEAVE -> t < LosaEntity.UP ? -0.4F * (1 - smooth((t - LosaEntity.LIFT) / 40F)) * smooth(t / 20F) : (float) (-0.12 - (entityData.get(DATA_CALM) ? 0 : 0.35 * LosaEntity.bite(t)));
            case REEL -> t < 12 ? -0.35F + 1.1F * smooth(t / 12F) : (0.75F + 0.06F * Mth.sin(t * 1.9F)) * (1 - smooth((t - 48) / (REEL_T - 48F)));
            // the nod to him: down and back up
            case HEED -> -0.3F * Mth.sin(Mth.PI * Mth.clamp((t - HEED_NOD + 5) / 10F, 0, 1));
            // thrown back as they seize it, glaring at you as it holds on, screaming up at the sky as it goes
            case SINK -> t < DRAG_SEIZE ? 0.5F * smooth(t / DRAG_SEIZE) : t < DRAG_CLING ? 0.5F - 0.65F * smooth((t - DRAG_SEIZE) / 12F)
                    : t < DRAG_TEAR_L ? -0.15F : -0.15F + 0.75F * smooth((t - DRAG_TEAR_L) / 24F);
            default -> 0;
        };
    }

    /** Caught: looking up at you in its raised fist, square at you as its eyes charge, down into the slam. */
    private static float caughtPitch(float t) {
        if (t < GRAB_LIFT) return -0.45F + 0.95F * smooth((t - GRAB_CLOSE) / (GRAB_LIFT - GRAB_CLOSE));
        if (t < GRAB_BRING) return 0.5F - 0.5F * smooth((t - GRAB_LIFT) / (GRAB_BRING - GRAB_LIFT));
        if (t < GRAB_BLAST) return 0;
        if (t < GRAB_SLAM) return -0.6F * smooth((t - GRAB_BLAST) / (GRAB_SLAM - GRAB_BLAST));
        return -0.6F * (1 - smooth((t - GRAB_T_HELD + 22) / 22F));
    }

    /** Its eyes charging point-blank at whoever it holds (0..1), blazing as they fire (1.6), or -1. */
    public float charge(float partial) {
        if (act() != GRAB || !caught()) return -1;
        float t = actTime(partial);
        if (t < GRAB_BRING - 6 || t > GRAB_BLAST + 10) return -1;
        if (t >= GRAB_BLAST) return 1.6F;
        return Mth.clamp((t - GRAB_BRING + 6) / (GRAB_BLAST - GRAB_BRING + 6F), 0, 1);
    }

    /** How far whoever it holds has struggled free (0..1). */
    public float struggled() { return entityData.get(DATA_STRUGGLE) / 100F; }

    public void setStruggleNeed(int presses) { struggleNeed = Math.max(1, presses); }

    /**
     * One press of jump from whoever is in its fist, up to the moment its eyes fire: enough of them and they wriggle out of it
     * (returns true then; the boss sees it as the fist going empty).
     */
    public boolean struggle(net.minecraft.world.entity.Entity e) {
        if (act() != GRAB || !holds(e) || actTime(0) >= GRAB_BLAST - 1) return false;
        int s = Math.min(100, entityData.get(DATA_STRUGGLE) + Math.max(1, (int) Math.ceil(100.0 / struggleNeed)));
        entityData.set(DATA_STRUGGLE, s);
        if (s < 100) return false;
        letGo();
        return true;
    }

    private float[] lookWant() {
        Vec3 h = walker() ? level(0) : base().add(forward().scale(HEAD_FWD)).add(0, HEAD_Y, 0);
        Vec3 d = aim().subtract(h);
        Vec3 f = forward(), r = right();
        double fc = d.dot(f), rc = d.dot(r);
        float yaw = (float) Mth.clamp(Math.atan2(rc, Math.max(1, fc)), -0.9, 0.9);
        float pitch = (float) Mth.clamp(Math.atan2(d.y, Math.sqrt(fc * fc + rc * rc)), walker() ? -1.25 : -0.75, 0.3);
        return new float[]{yaw, pitch};
    }

    /** The skull's own axes in the world (unit: right, up, forward), turned to look; in pieces, turned as it rolls. */
    public Vec3[] skullAxes(float partial) {
        float[] lk = look(partial);
        // pitch about the skull's right axis, then yaw about up
        double cy = Math.cos(lk[0]), sy = Math.sin(lk[0]), cp = Math.cos(lk[1]), sp = Math.sin(lk[1]);
        Vec3 f = forward(partial), r = right(partial);
        Vec3 x = r.scale(cy).subtract(f.scale(sy)), y = r.scale(-sp * sy).add(UP.scale(cp)).subtract(f.scale(sp * cy)), z = r.scale(cp * sy).add(UP.scale(sp)).add(f.scale(cp * cy));
        float k = apart(partial);
        if (k <= 0) return new Vec3[]{x, y, z};
        Vec3 roll = piece(3, partial), lf = Vec3.directionFromRotation(0, (float) roll.x), lx = new Vec3(-lf.z, 0, lf.x);
        double a = roll.y * Mth.DEG_TO_RAD;
        Vec3 ly = UP.scale(Math.cos(a)).add(lf.scale(Math.sin(a))), lz = lf.scale(Math.cos(a)).subtract(UP.scale(Math.sin(a)));
        if (k >= 1) return new Vec3[]{lx, ly, lz};
        y = y.lerp(ly, k).normalize();
        z = z.lerp(lz, k);
        z = z.subtract(y.scale(z.dot(y)));
        z = z.lengthSqr() < 1e-4 ? lz : z.normalize();
        return new Vec3[]{z.cross(y), y, z};
    }

    /** A point in the skull (skull units: right, up, forward) in the world. */
    public Vec3 skull(double x, double y, double z, float partial) {
        Vec3[] ax = skullAxes(partial);
        return head(partial).add(ax[0].scale(x * V)).add(ax[1].scale(y * V)).add(ax[2].scale(z * V));
    }

    /** Eye {@code side} (-1 its right, 1 its left): deep in its socket. */
    public Vec3 eye(int side, float partial) { return skull(side * EYE_OUT, -EYE_DOWN, EYE_FWD, partial); }

    /** Shoulder {@code i} (0 its left, 1 its right). */
    public Vec3 shoulder(int i, float partial) {
        if (walker()) {
            return pelvis(partial).add(right(partial).scale((i == 0 ? 1 : -1) * SHOULDER_OUT)).add(torsoForward(partial).scale(0.6))
                    .add(torsoUp(partial).scale(SHOULDER_Y));
        }
        double l = lean(partial) * 0.55;
        // bent right over (La Mano) the shoulders come down with the chest
        double down = act() == GRAB ? Math.max(0, lean(partial)) * 0.55 : 0;
        return base(partial).add(right(partial).scale((i == 0 ? 1 : -1) * SHOULDER_OUT)).add(forward(partial).scale(0.6 + l))
                .add(0, SHOULDER_Y - sunk(partial) - Math.abs(l) * 0.2 - down, 0);
    }

    /** A hand's place at rest: down on the floor in front of it, a little out; on its legs, hanging at its side, swinging as it walks. */
    public Vec3 handRest(int i) { return handRest(i, 0); }

    public Vec3 handRest(int i, float partial) {
        if (!walker()) return groundRest(i, partial);
        Vec3 f = forward(partial), b = base(partial);
        // the arm swings against its own side's leg
        double swing = Mth.clamp(-0.3 * (foot(i, partial).subtract(b).dot(f) - foot(1 - i, partial).subtract(b).dot(f)), -3.5, 3.5);
        return shoulder(i, partial).add(0, -23.5, 0).add(f.scale(1.6 + swing)).add(right(partial).scale((i == 0 ? 1 : -1) * 1.6));
    }

    /** A hand flat on the ground in front of it, a little out (the boss's giant's rest; the walker's as it digs itself out). */
    public Vec3 groundRest(int i, float partial) {
        return base(partial).add(forward(partial).scale(12)).add(right(partial).scale((i == 0 ? 1 : -1) * 12)).add(0, 1.2, 0);
    }

    /** Where its hand {@code i} holds on as it is dragged under: flat on the floor ahead of it, sliding in toward the rift. */
    public Vec3 clingMark(int i, float partial) {
        float t = actTime(partial);
        double slide = 4.5 * smooth((t - DRAG_CLING) / (DRAG_TEAR_R - DRAG_CLING));
        return base(partial).add(forward(partial).scale(15 - slide)).add(right(partial).scale((i == 0 ? 1 : -1) * (11.5 - slide * 0.4))).add(0, 0.9, 0);
    }

    /** Where hand {@code i} is aimed (its slam's mark on the floor). */
    public Vec3 handMark(int i) { return new Vec3(entityData.get(i == 0 ? DATA_HAND_L : DATA_HAND_R)); }

    /** The swipe's angle now (radians from straight ahead, toward its right positive), for hand {@code i}'s swipe. */
    public static double swipeAngle(int i, float t) {
        double from = (i == 0 ? 1 : -1) * SWIPE_ARC * 1.15, to = -from * 0.95;
        if (t < SWIPE_FROM) return from;
        if (t < SWIPE_TO) {
            double k = (t - SWIPE_FROM) / (SWIPE_TO - SWIPE_FROM);
            k = k * k * (3 - 2 * k);
            return from + (to - from) * k;
        }
        return to;
    }

    /** Where hand {@code i} is now: at rest; in a slam up, over and down onto its mark; in a swipe drawn back, swept, back. */
    public Vec3 hand(int i, float partial) {
        Vec3 rest = walker() ? handRest(i, partial) : handRest(i, partial).add(0, -sunk(partial), 0);
        int a = act();
        float t = actTime(partial);
        if (a == RISE) {
            // its hands first: each bursts up through the floor, high, claws open, and slams down flat on it; then it hauls the
            // rest of itself up on them
            Vec3 flat = groundRest(i, partial);
            float at = DIG_HANDS + i * DIG_HAND_T;
            if (t < at) return flat.add(0, -16, 0);
            Vec3 burst = flat.add(forward(partial).scale(-2)).add(0, 11 + i, 0);
            if (t < at + 8) return flat.add(0, -16, 0).lerp(burst, smooth((t - at) / 8F));
            if (t < at + 13) return burst.add(0, Math.sin(t * 1.7 + i) * 0.4, 0);
            if (t < at + 18) {
                float k = (t - at - 13) / 5F;
                return burst.lerp(flat, k * k);
            }
            // up on its legs: off the ground to its sides
            if (walker() && t > RISE_T - 14) return flat.lerp(rest, smooth((t - RISE_T + 14) / (STAND_T + 6F)));
            // pressing down as it heaves: a little give in the arms at each pull
            return flat.add(0, -0.4 * Math.abs(Math.sin(Math.PI * Mth.clamp((t - DIG_HEAVE) / 30F, 0, 2))), 0);
        }
        if (a == PIECES) {
            float k = apart(partial);
            return rest.lerp(piece(1 + i, partial), k).add(0, t >= PIECES_GATHER ? 6 * Math.sin(Math.PI * k) : 0, 0);
        }
        if (a == CLAP) return clapping(i, rest, t, partial);
        if (a == BRACE) return bracing(i, rest, t);
        if (a == HEAVE) return heaving(i, rest, t, partial);
        if (a == STUCK) {
            // wrenching at it; the other braced on the floor beside it; out at the last
            double heave = Math.max(0, Math.sin(t * 0.42));
            if (i != grabHand()) return rest.lerp(handMark(1 - i).add(0, 0.9, 0).add(right(partial).scale((i == 0 ? 1 : -1) * 7)).subtract(forward(partial).scale(3)), smooth(t / 12F) * (1 - smooth((t - STUCK_T + 10) / 10F)));
            Vec3 in = handMark(i).add(0, 0.5 + 0.7 * heave + 0.12 * Math.sin(t * 2.9), 0);
            return t < STUCK_T - 10 ? in : in.lerp(rest, smooth((t - STUCK_T + 10) / 10F));
        }
        if (a == REEL) {
            // the stump flung up over its head, the other hand clapped to it
            Vec3 stump = shoulder(i, partial).add(right(partial).scale((i == 0 ? 1 : -1) * 6)).add(forward(partial).scale(5)).add(0, 14 + Math.sin(t * 1.5) * 0.6, 0);
            double k = smooth(t / 10F) * (1 - smooth((t - 52) / (REEL_T - 52F)));
            Vec3 to = i == grabHand() ? stump : shoulder(1 - i, partial).add(forward(partial).scale(8)).add(0, 4, 0);
            return (i == grabHand() ? handMark(i).add(0, 0.6, 0).lerp(rest, smooth((t - 40) / 20F)) : rest).lerp(to, k);
        }
        if (a == GRAB && i == grabHand()) {
            Vec3 mark = handMark(i).add(0, 0.8, 0);
            Vec3 high = shoulder(i, partial).add(forward(partial).scale(-3)).add(right(partial).scale((i == 0 ? 1 : -1) * 3)).add(0, 11, 0);
            if (t < GRAB_LOCK) return rest.lerp(high, smooth(t / GRAB_LOCK));
            if (t < GRAB_WADE) return high.add(0, Math.sin(t * 0.5) * 0.4, 0);
            if (t < GRAB_CLOSE) {
                float k = (t - GRAB_WADE) / (GRAB_CLOSE - GRAB_WADE);
                return high.lerp(mark, k * k).add(0, Math.sin(Math.PI * k) * 5, 0);
            }
            if (!caught()) {
                if (t < GRAB_CLOSE + 12) return mark;
                return mark.lerp(rest, smooth((t - GRAB_CLOSE - 12) / (GRAB_T_MISS - GRAB_CLOSE - 12F)));
            }
            // hoisted high over its head; brought round in front of its face; held there trembling as its eyes charge; the
            // recoil of the blast, up, and down into the floor on its new mark; planted there, then back
            Vec3 over = shoulder(i, partial).add(right(partial).scale((i == 0 ? 1 : -1) * 3)).add(forward(partial).scale(2)).add(0, 21, 0);
            Vec3 face = head(partial).add(forward(partial).scale(7.4)).add(0, -0.6, 0);
            Vec3 up = head(partial).add(forward(partial).scale(5)).add(right(partial).scale((i == 0 ? 1 : -1) * 2)).add(0, 8, 0);
            Vec3 slam = handMark(i).add(0, 0.9, 0);
            if (t < GRAB_LIFT) {
                double k = smooth((t - GRAB_CLOSE) / (GRAB_LIFT - GRAB_CLOSE));
                return mark.lerp(over, k).add(forward(partial).scale(Math.sin(Math.PI * k) * 3));
            }
            if (t < GRAB_BRING) return over.lerp(face, smooth((t - GRAB_LIFT) / (GRAB_BRING - GRAB_LIFT)));
            if (t < GRAB_BLAST) {
                double shake = 0.08 + 0.3 * (t - GRAB_BRING) / (GRAB_BLAST - GRAB_BRING);
                return face.add(right(partial).scale(Math.sin(t * 2.9) * shake)).add(0, Math.sin(t * 3.7) * shake, 0);
            }
            if (t < GRAB_SLAM_UP) return face.add(forward(partial).scale(1.2)).lerp(up, smooth((t - GRAB_BLAST) / (GRAB_SLAM_UP - GRAB_BLAST)));
            if (t < GRAB_SLAM) {
                float k = (t - GRAB_SLAM_UP) / (GRAB_SLAM - GRAB_SLAM_UP);
                return up.lerp(slam, k * k);
            }
            if (t < GRAB_T_HELD - 18) return slam;
            return slam.lerp(rest, smooth((t - GRAB_T_HELD + 18) / 18F));
        }
        if (a == SINK) {
            // seized and jerked; thrown down flat on the floor ahead of it, holding on, trembling, sliding in; one last grab at
            // you; torn loose, flung up, and down after the rest of it
            Vec3 cling = clingMark(i, partial);
            float tear = i == 0 ? DRAG_TEAR_L : DRAG_TEAR_R;
            if (t < DRAG_SEIZE) return rest.add(0, 3 * Math.sin(Math.PI * t / DRAG_SEIZE), 0);
            if (t < DRAG_CLING) {
                float k = (t - DRAG_SEIZE) / (DRAG_CLING - DRAG_SEIZE);
                return rest.lerp(cling, k * k).add(0, Math.sin(Math.PI * k) * 7, 0);
            }
            if (i == claw() && t >= DRAG_CLAW && t < DRAG_CLAW_HIT + 18) {
                Vec3 mark = handMark(i).add(0, 0.9, 0);
                Vec3 high = cling.lerp(mark, 0.5).add(0, 13, 0);
                if (t < DRAG_CLAW + 8) return cling.lerp(high, smooth((t - DRAG_CLAW) / 8F));
                if (t < DRAG_CLAW_HIT) {
                    float k = (t - DRAG_CLAW - 8) / (DRAG_CLAW_HIT - DRAG_CLAW - 8F);
                    return high.lerp(mark, k * k);
                }
                if (t < DRAG_CLAW_HIT + 4) return mark;
                return mark.lerp(cling, smooth((t - DRAG_CLAW_HIT - 4) / 14F));      // raked back across the floor
            }
            if (t < tear) return cling.add(Math.sin(t * 2.3 + i) * 0.15, Math.abs(Math.sin(t * 1.7 + i)) * 0.25, 0);
            float k = (t - tear) / 26F;
            Vec3 up = cling.add(0, 9, 0).add(forward(partial).scale(-4));
            if (k < 0.35F) return cling.lerp(up, smooth(k / 0.35F));
            return up.lerp(rest, smooth((k - 0.35F) / 0.65F));
        }
        if (a == LUNGE) {
            // claws up as it rears; raking the floor ahead of it as it throws itself along; planted, then back
            Vec3 up = shoulder(i, partial).add(forward(partial).scale(4)).add(right(partial).scale((i == 0 ? 1 : -1) * 3)).add(0, 9, 0);
            Vec3 rake = base(partial).add(forward(partial).scale(15)).add(right(partial).scale((i == 0 ? 1 : -1) * 6.5)).add(0, 1.0, 0);
            if (t < LUNGE_GO) return rest.lerp(up, smooth(t / LUNGE_GO));
            if (t < LUNGE_GO + 5) return up.lerp(rake, smooth((t - LUNGE_GO) / 5F));
            if (t < LUNGE_STOP + 8) return rake;
            return rake.lerp(rest, smooth((t - LUNGE_STOP - 8) / (LUNGE_T - LUNGE_STOP - 8F)));
        }
        if ((a == SWIPE_L && i == 0) || (a == SWIPE_R && i == 1)) {
            double r = swipeRadius();
            Vec3 f = forward(partial), rt = right(partial), b = base(partial);
            double ang = swipeAngle(i, t);
            Vec3 sweep = b.add(f.scale(Math.cos(ang) * r)).add(rt.scale(-Math.sin(ang) * r)).add(0, 1.6, 0);
            Vec3 back = b.add(f.scale(Math.cos(ang) * r * 0.55)).add(rt.scale(-Math.sin(ang) * r * 0.55)).add(0, 13, 0);
            if (t < SWIPE_FROM - 6) return rest.lerp(back, smooth(t / (SWIPE_FROM - 6F)));
            if (t < SWIPE_FROM) return back.lerp(sweep, smooth((t - SWIPE_FROM + 6) / 6F));
            if (t < SWIPE_TO + 4) return sweep;
            return sweep.lerp(rest, smooth((t - SWIPE_TO - 4) / (SWIPE_T - SWIPE_TO - 4F)));
        }
        if (a == SLAM_BOTH) {
            Vec3 mark = handMark(i).add(0, 0.9, 0);
            Vec3 high = head(partial).add(right(partial).scale((i == 0 ? 1 : -1) * 5.5)).add(forward(partial).scale(-1)).add(0, 9, 0);
            if (t < SLAM2_UP) return rest.lerp(high, smooth(t / SLAM2_UP));
            if (t < SLAM2_HIT - 6) return high.add(0, Math.sin(t * 0.9) * 0.3, 0);
            if (t < SLAM2_HIT) {
                float k = (t - SLAM2_HIT + 6) / 6F;
                return high.lerp(mark, k * k);
            }
            if (t < SLAM2_HIT + 12) return mark;
            return mark.lerp(rest, smooth((t - SLAM2_HIT - 12) / (SLAM2_T - SLAM2_HIT - 12F)));
        }
        if (a == ROAR) {
            // arms flung wide and up, then down on the floor either side as it bellows forward
            Vec3 wide = shoulder(i, partial).add(right(partial).scale((i == 0 ? 1 : -1) * 14)).add(forward(partial).scale(3)).add(0, 8, 0);
            if (t < 14) return rest.lerp(wide, smooth(t / 14F));
            if (t < 30) return wide.add(0, Math.sin(t * 1.3) * 0.5, 0);
            return wide.lerp(rest, smooth((t - 30) / 16F));
        }
        boolean slam = (a == SLAM_L && i == 0) || (a == SLAM_R && i == 1);
        double breath = fury() >= 3 ? 0.14 : 0.08;
        if (!slam) return rest.add(0, Math.sin((tickCount + partial) * breath + i * 2) * 0.5, 0);
        Vec3 mark = handMark(i).add(0, 0.8, 0);
        Vec3 high = rest.lerp(mark, 0.4).add(0, 16, 0);
        if (t < 9) return rest.lerp(high, smooth(t / 9F));
        if (t < SLAM_HIT) {
            float k = (t - 9) / (SLAM_HIT - 9F);
            return high.lerp(mark, k * k);
        }
        if (t < 30) return mark;
        return mark.lerp(rest, smooth((t - 30) / 10F));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 b = syncedBase();
            float fc = entityData.get(DATA_FACING);
            if (baseN == null) {
                baseN = b;
                facingN = fc;
            }
            baseO = baseN;
            facingO = facingN;
            baseN = b;
            facingN = fc;
            for (int k = 0; k < 5; k++) {
                Vec3 at = new Vec3(entityData.get(k < 3 ? DATA_LOOSE[k] : k == 3 ? DATA_ROLL : DATA_CRAWL));
                looseO[k] = looseN[k] == null || looseN[k].distanceToSqr(at) > 400 && k < 3 || act() != PIECES ? at : looseN[k];
                looseN[k] = at;
            }
            if (walker()) tickFeet();
            lookYawO = lookYaw;
            lookPitchO = lookPitch;
            float[] want = lookWant();
            float k = act() == LASER ? 0.3F : 0.12F;
            lookYaw += (want[0] - lookYaw) * k;
            lookPitch += (want[1] - lookPitch) * k;
            if (random.nextInt(2) == 0) {
                Vec3 h = head(0);
                level().addParticle(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME, true, h.x + (random.nextDouble() - 0.5) * 12,
                        h.y + (random.nextDouble() - 0.5) * 12, h.z + (random.nextDouble() - 0.5) * 12, 0, 0.05, 0);
            }
            // (2026-10-06) between its acts it breathes: a deep, slow growl out of its skull, quicker the angrier it is, so you
            // hear where it is when it is behind you
            int breath = fury() >= 3 ? 46 : fury() == 2 ? 62 : 80;
            if (act() == IDLE && risen(0) > 0.9F && (tickCount + getId() * 7) % breath == 0) {
                Vec3 h = head(0);
                level().playLocalSound(h.x, h.y, h.z, SoundEvents.RAVAGER_AMBIENT, SoundSource.HOSTILE, 4.5F, 0.32F + random.nextFloat() * 0.06F, false);
                level().playLocalSound(h.x, h.y - 6, h.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 3.0F, 0.5F, false);
            }
            // where it comes up through the floor: wisps of the dead
            if (risen(0) > 0.05F && random.nextInt(3) == 0) {
                Vec3 w = base();
                double a = random.nextDouble() * Math.PI * 2;
                level().addParticle(net.minecraft.core.particles.ParticleTypes.SOUL, true, w.x + Math.cos(a) * 7.5, w.y + 0.3, w.z + Math.sin(a) * 5.5,
                        0, 0.06 + random.nextDouble() * 0.05, 0);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (wild) {
            if (brain == null) wake(level);
            // kept where it stands: the server sends it to whoever is within its tracking range of here
            Vec3 b = base();
            if (position().distanceToSqr(b) > 0.01) setPos(b.x, b.y, b.z);
            tickBar(level);
        } else {
            boolean owner = level.getEntity(ownerId) instanceof PaponBossEntity b && b.isAlive();
            if (!owner || --life <= 0) {
                discard();
                return;
            }
        }
        float t = actTime(0);
        if (act() == RISE && t < RISE_T) dig(level, (int) t);
        // the rift closes: the dead take it back (not out of the middle of a move, nor with someone in its fist, unless overdue)
        if (act() != SINK && entityData.get(DATA_PORTAL_LEN) > 0) {
            int left = portalTicksLeft();
            if (left <= 0 && (act() == IDLE || act() == HEED || left < -300)) sink();
            else if (left > 0 && left <= 100 && left % 20 == 0) {
                // the last seconds: the rift groans, the dead stir under the floor
                Vec3 b = base();
                level.playSound(null, b.x, b.y, b.z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 4.0F, 0.35F + (100 - left) * 0.004F);
                level.playSound(null, b.x, b.y, b.z, SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
            }
            t = actTime(0);
        }
        if (act() == HEED && t > HEED_T + 20) act(IDLE);          // nobody gave it its order
        if (act() == SINK) drag(level, (int) t);
        if (act() == LUNGE) {
            if (t >= LUNGE_GO - 2 && t < LUNGE_STOP + 2 && !walker()) plough(level);
            if ((int) t == LUNGE_GO) {
                Vec3 h = head(0);
                level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.3F);
                level.playSound(null, base().x, base().y, base().z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.35F);
                PaponNetwork.shake(level, base(), 110, 1.0F, 20);
                PaponNetwork.impact(level, base(), 1.5F, 0x7CF0FF);
            }
            if (t >= LUNGE_T) {
                settleGrab();
                act(IDLE);
            }
        }
        if (wading > 0 && act() == IDLE && !walker()) {
            // wading after you: the floor heaving round its waist
            if (tickCount % 3 == 0) {
                Vec3 w = base();
                Fx.dust(level, w.add(forward().scale(5)).add(right().scale((random.nextDouble() - 0.5) * 10)), 3.0, 4);
                Fx.scorch(level, w.add(right().scale((random.nextDouble() - 0.5) * 8)), 3.0F, 300);
            }
            if (tickCount % 12 == 0) {
                Vec3 w = base();
                level.playSound(null, w.x, w.y, w.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 4.0F, 0.35F);
                PaponNetwork.shake(level, w, 60, 0.25F, 6);
            }
        }
        wading = 0;
        if (act() == GRAB) {
            if (t >= GRAB_LOCK && t < GRAB_WADE && tickCount % 2 == 0 && !walker()) plough(level);
            if ((int) t == GRAB_CLOSE) {
                Vec3 at = handMark(grabHand());
                Fx.chunks(level, at.add(0, 0.5, 0), 22, 0.7F, 0x2C2438, 1.0);
                Fx.shock(level, at, 7F, 0x7CF0FF);
                PaponNetwork.shake(level, at, 80, 0.9F, 18);
                PaponNetwork.impact(level, at, 2, 0x7CF0FF);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.45F);
            }
            if (t >= (caught() ? GRAB_T_HELD : GRAB_T_MISS)) {
                letGo();
                settleGrab();
                act(IDLE);
            }
        }
        if ((act() == SLAM_L || act() == SLAM_R) && (int) t == SLAM_HIT) {
            Vec3 at = handMark(act() == SLAM_L ? 0 : 1);
            Fx.flash(level, at.add(0, 1, 0), 2.5F);
            Fx.chunks(level, at.add(0, 0.5, 0), 18, 0.6F, 0x2C2438, 0.9);
            PaponNetwork.shake(level, at, 60, 0.8F, 16);
            PaponNetwork.impact(level, at, 2, 0x7CF0FF);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
        }
        if (act() == SLAM_BOTH && (int) t == SLAM2_HIT) {
            for (int i = 0; i < 2; i++) {
                Vec3 at = handMark(i);
                Fx.flash(level, at.add(0, 1, 0), 3.5F);
                Fx.chunks(level, at.add(0, 0.5, 0), 24, 0.7F, 0x2C2438, 1.1);
                PaponNetwork.impact(level, at, 2.4F, 0x7CF0FF);
            }
            Vec3 mid = handMark(0).lerp(handMark(1), 0.5);
            PaponNetwork.shake(level, mid, 90, 1.0F, 22);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.4F);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 4.0F, 0.3F);
        }
        if (act() == ROAR && (int) t == 26) PaponNetwork.shake(level, base(), 120, 0.7F, 30);
        if (act() == SLAM_L || act() == SLAM_R) { if (t >= SLAM_T) act(IDLE); }
        if (act() == SLAM_BOTH && t >= SLAM2_T) act(IDLE);
        if (act() == ROAR && t >= ROAR_T || act() == CLAP && t >= CLAP_T || act() == PIECES && t >= PIECES_T || act() == STUCK && t >= STUCK_T || act() == REEL && t >= REEL_T) act(IDLE);
        if (act() == STOMP && t >= STOMP_T) act(IDLE);
        if (act() == BRACE && t >= BRACE_T) {
            settleGrab();
            act(IDLE);
        }
        if (act() == SWIPE_L || act() == SWIPE_R) {
            if ((int) t == SWIPE_FROM) level.playSound(null, base().x, base().y + 4, base().z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 6.0F, 0.3F);
            if (t >= SWIPE_T) act(IDLE);
        }
        if (act() == RISE && t >= riseT()) {
            Vec3 b = base();
            level.playSound(null, b.x, b.y + 20, b.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.35F);
            act(IDLE);
        }
        if (brain != null && !isRemoved()) brain.tick(level);
        if (walker() && !isRemoved()) tickFeet();
        if (act() == SINK && actTime(0) >= SINK_T) discard();
    }

    /** Dragged under (see {@link #DRAG_SEIZE}): the floor, the sounds, its last grab at you; the rift snapping shut. */
    private void drag(ServerLevel level, int t) {
        Vec3 b = base();
        double floor = b.y;
        net.minecraft.world.entity.player.Player near = level.getNearestPlayer(b.x, floor, b.z, 70, p -> !p.isSpectator() && !((net.minecraft.world.entity.player.Player) p).isCreative());
        if (near != null && t % 4 == 0 && t < DRAG_TEAR_L) aim(near.position().add(0, 1, 0));
        if (t < DRAG_SEIZE && t % 2 == 0) {
            // the dead bursting up out of the rift round its waist
            for (int k = 0; k < 4; k++) {
                double a = random.nextDouble() * Math.PI * 2;
                Fx.far(level, net.minecraft.core.particles.ParticleTypes.SOUL, b.x + Math.cos(a) * 8, floor + 0.4, b.z + Math.sin(a) * 6, 0,
                        0.25 + random.nextDouble() * 0.2, 0);
                Fx.far(level, net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME, b.x + Math.cos(a) * 7, floor + 0.3, b.z + Math.sin(a) * 5,
                        0, 0.35, 0);
            }
            if (t == 0) {
                Fx.shock(level, b, 16F, RIFT);
                Fx.chunks(level, b.add(0, 1, 0), 30, 0.8F, 0x3A3046, 1.2);
                PaponNetwork.shake(level, b, 130, 1.0F, 20);
            }
        }
        if (t == DRAG_CLING) {
            for (int i = 0; i < 2; i++) {
                Vec3 m = clingMark(i, 0);
                Fx.chunks(level, m.add(0, 0.4, 0), 18, 0.7F, 0x3A3046, 1.0);
                Fx.shock(level, new Vec3(m.x, floor, m.z), 6F, RIFT);
                Fx.dust(level, new Vec3(m.x, floor, m.z), 3.0, 12);
                level.playSound(null, m.x, floor, m.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 5.0F, 0.3F);
                level.playSound(null, m.x, floor, m.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
            }
            PaponNetwork.shake(level, b, 120, 0.9F, 14);
        }
        if (t > DRAG_CLING && t < DRAG_TEAR_R && t % 4 == 0) {
            // its claws scoring the floor as it is dragged in between them
            for (int i = 0; i < 2; i++) {
                if (t >= (i == 0 ? DRAG_TEAR_L : DRAG_TEAR_R) || (i == claw() && t >= DRAG_CLAW && t < DRAG_CLAW_HIT + 18)) continue;
                Vec3 m = clingMark(i, 0);
                Fx.scorch(level, new Vec3(m.x, floor, m.z), 2.4F, 500);
                Fx.dust(level, new Vec3(m.x, floor, m.z), 2.0, 4);
                if (t % 8 == 0) level.playSound(null, m.x, floor, m.z, SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 4.0F, 0.35F);
            }
            if (t % 12 == 0) PaponNetwork.shake(level, b, 110, 0.35F, 8);
        }
        if (t == DRAG_CLAW && near != null && near.distanceToSqr(b.x, near.getY(), b.z) < 34 * 34) {
            // one last grab at you: the hand on your side torn off the floor and down on your spot
            Vec3 at = new Vec3(near.getX(), floor, near.getZ());
            int i = at.subtract(b).dot(right()) > 0 ? 1 : 0;
            entityData.set(DATA_CLAW, i);
            handTarget(i, at);
            Fx.warnClosing(level, at, 5.5F, RIFT, DRAG_CLAW_HIT - DRAG_CLAW);
            Vec3 h = head(0);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 7.0F, 0.35F);
        }
        if (t == DRAG_CLAW_HIT && claw() >= 0 && (brain != null || level.getEntity(ownerId) instanceof PaponBossEntity)) {
            Vec3 m = handMark(claw());
            if (brain != null) brain.grasp(level, m);
            else if (level.getEntity(ownerId) instanceof PaponBossEntity boss) boss.giantGrasp(level, m);
            level.playSound(null, m.x, floor, m.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.45F);
            PaponNetwork.shake(level, m, 90, 0.9F, 14);
            PaponNetwork.impact(level, new Vec3(m.x, floor, m.z), 2, 0x7CF0FF);
        }
        if (t == DRAG_TEAR_L || t == DRAG_TEAR_R) {
            // a hand torn off its hold
            Vec3 m = clingMark(t == DRAG_TEAR_L ? 0 : 1, 0);
            Fx.chunks(level, m.add(0, 0.5, 0), 22, 0.8F, 0x3A3046, 1.3);
            debris(level, new Vec3(m.x, floor, m.z), 5, 0.6);
            Vec3 h = head(0);
            level.playSound(null, m.x, floor, m.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 5.0F, 0.4F);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, t == DRAG_TEAR_L ? 0.55F : 0.7F);
            PaponNetwork.shake(level, b, 140, 1.1F, 18);
            PaponNetwork.impact(level, new Vec3(m.x, floor, m.z), 1.4F, RIFT);
        }
        if (t == DRAG_UNDER - 16) {
            Vec3 h = head(0);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.GHAST_HURT, SoundSource.HOSTILE, 8.0F, 0.35F);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_DEATH, SoundSource.HOSTILE, 6.0F, 0.5F);
        }
        if (t > DRAG_TEAR_L && t < DRAG_UNDER && t % 3 == 0) {
            Fx.dust(level, b.add((random.nextDouble() - 0.5) * 14, 0.3, (random.nextDouble() - 0.5) * 10), 3.0, 6);
            Fx.far(level, net.minecraft.core.particles.ParticleTypes.SOUL, b.x + (random.nextDouble() - 0.5) * 10, floor + 1, b.z + (random.nextDouble() - 0.5) * 8,
                    0, -0.15, 0);
        }
        if (t == DRAG_SHUT) {
            // the rift snaps shut over it
            Fx.shock(level, b, 22F, RIFT);
            Fx.flash(level, b.add(0, 1.5, 0), 6F);
            Fx.chunks(level, b.add(0, 0.6, 0), 30, 0.8F, 0x3A3046, 1.0);
            level.playSound(null, b.x, floor, b.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 6.0F, 0.5F);
            level.playSound(null, b.x, floor, b.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 6.0F, 0.5F);
            level.playSound(null, b.x, floor, b.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.6F);
            PaponNetwork.shake(level, b, 150, 1.2F, 22);
            PaponNetwork.impact(level, b, 2.4F, RIFT);
        }
    }

    /**
     * The dig: the floor heaving and cracking over it (shakes building), dirt and slabs of the floor itself thrown up as its
     * hands burst through and as its skull and shoulders break the surface, dust pouring off it as it hauls itself out.
     */
    private void dig(ServerLevel level, int t) {
        Vec3 b = base();
        double floor = b.y;
        if (t < DIG_HANDS && t % 3 == 0) {
            float k = t / (float) DIG_HANDS;
            PaponNetwork.shake(level, b, 110, 0.2F + 0.5F * k, 5);
            Fx.dust(level, b.add((random.nextDouble() - 0.5) * 14 * k, 0.2, (random.nextDouble() - 0.5) * 10 * k), 2.5, 4);
            if (t % 9 == 0) level.playSound(null, b.x, floor, b.z, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 4.0F, 0.4F + k * 0.2F);
        }
        for (int i = 0; i < 2; i++) {
            if (t != DIG_HANDS + i * DIG_HAND_T) continue;
            // a hand bursts up through the floor
            Vec3 at = groundRest(i, 0);
            debris(level, new Vec3(at.x, floor, at.z), 7, 0.55);
            Fx.chunks(level, new Vec3(at.x, floor + 0.5, at.z), 26, 0.7F, 0x3A3046, 1.2);
            Fx.dust(level, new Vec3(at.x, floor, at.z), 3.5, 18);
            PaponNetwork.shake(level, at, 110, 0.9F, 14);
            PaponNetwork.impact(level, at, 1.6F, 0x7CF0FF);
            level.playSound(null, at.x, floor, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0F, 0.5F);
            level.playSound(null, at.x, floor, at.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 6.0F, 0.5F);
        }
        for (int i = 0; i < 2; i++) {
            if (t != DIG_HANDS + i * DIG_HAND_T + 17) continue;
            // and slams down flat on it
            Vec3 at = groundRest(i, 0);
            Fx.shock(level, new Vec3(at.x, floor, at.z), 6F, 0x7CF0FF);
            PaponNetwork.shake(level, at, 90, 0.7F, 10);
            PaponNetwork.impact(level, at, 1.3F, 0x7CF0FF);
            level.playSound(null, at.x, floor, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 4.0F, 0.3F);
        }
        if (t == DIG_HEAVE || t == DIG_HEAVE + 30) {
            // each heave: the floor round its waist bursts open
            debris(level, new Vec3(b.x, floor, b.z), t == DIG_HEAVE ? 12 : 8, 0.75);
            Fx.chunks(level, b.add(0, 1, 0), 40, 0.9F, 0x3A3046, 1.4);
            PaponNetwork.shake(level, b, 130, 1.1F, 22);
            PaponNetwork.impact(level, b, 2.4F, 0x7CF0FF);
            level.playSound(null, b.x, floor, b.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.35F);
            level.playSound(null, b.x, floor, b.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 8.0F, 0.4F);
        }
        if (t > DIG_HEAVE && t % 3 == 0) {
            // dirt pouring off its skull and shoulders as they come up
            Vec3 h = head(0);
            Fx.fall(level, h.add((random.nextDouble() - 0.5) * 9, 4, (random.nextDouble() - 0.5) * 9), 3, 1.5, 0.35F, 0x4A3E36);
            Fx.dust(level, b.add((random.nextDouble() - 0.5) * 16, 0.3, (random.nextDouble() - 0.5) * 12), 3.0, 6);
        }
    }

    /** Wading through the floor toward you: the ground torn up and thrown aside ahead of it. */
    private void plough(ServerLevel level) {
        Vec3 b = base();
        Vec3 front = b.add(forward().scale(6));
        Fx.chunks(level, front.add(0, 0.6, 0), 10, 0.7F, 0x3A3046, 1.0);
        Fx.dust(level, front, 3.5, 6);
        if (tickCount % 4 == 0) debris(level, front, 3, 0.5);
        Fx.scorch(level, b.add(right().scale((random.nextDouble() - 0.5) * 9)), 3.5F, 400);
        if (tickCount % 6 == 0) {
            PaponNetwork.shake(level, b, 100, 0.5F, 8);
            level.playSound(null, b.x, b.y, b.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 5.0F, 0.4F);
            level.playSound(null, b.x, b.y, b.z, SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        }
    }

    /** Slabs of the floor itself, torn up and thrown out round {@code at}, tumbling, shattering where they land. */
    public void debris(ServerLevel level, Vec3 at, int n, double speed) {
        PaponBossEntity boss = level.getEntity(ownerId) instanceof PaponBossEntity b ? b : null;
        if (boss == null && !wild) return;
        net.minecraft.core.BlockPos below = net.minecraft.core.BlockPos.containing(at.x, at.y - 0.5, at.z);
        net.minecraft.world.level.block.state.BlockState floor = level.getBlockState(below);
        if (floor.isAir()) floor = com.groid.papon.registry.ModBlocks.MUERTOS_STONE.get().defaultBlockState();
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 v = new Vec3(Math.cos(a) * speed * (0.4 + random.nextDouble()), 0.55 + random.nextDouble() * 0.6, Math.sin(a) * speed * (0.4 + random.nextDouble()));
            BossProp p = BossProp.create(level, BossProp.Kind.DEBRIS, boss, at.add(Math.cos(a) * 2, 0.5, Math.sin(a) * 2)).debris(floor, at.y,
                    0.9F + random.nextFloat() * 1.3F).velocity(v).life(80);
            level.addFreshEntity(p);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() { return new AABB(base(), base()).inflate(60, 10, 60).expandTowards(0, 80, 0); }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) { return d < 256 * 256; }

    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Rift")) wildRift = Math.max(0, tag.getInt("Rift"));
        if (tag.contains("Fury")) wildFury = Mth.clamp(tag.getInt("Fury"), 1, 3);
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
