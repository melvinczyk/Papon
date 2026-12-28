package com.groid.papon.fight;

import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.ColiseumCrowdEntity;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Stand-ins for everything client/Cinematic, client/BossModel and client/BossFace ask about, so the game's own cutscene code runs with no game:
 * a client whose level holds only the actors of the scene, each with the few things the simulator says of it. None is ever constructed
 * (no registry, no world): they are allocated bare and their getters answered here.
 */
@SuppressWarnings("removal")
final class Cast {
    private static final sun.misc.Unsafe UNSAFE;

    static {
        try {
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    private Cast() {}

    @SuppressWarnings("unchecked")
    static <T> T bare(Class<T> c) {
        try { return (T) UNSAFE.allocateInstance(c); } catch (InstantiationException e) { throw new IllegalStateException(e); }
    }

    static void set(Class<?> in, Object on, String field, Object v) {
        try {
            Field f = in.getDeclaredField(field);
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == int.class) UNSAFE.putInt(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), (Integer) v);
            else if (Modifier.isStatic(f.getModifiers()) && f.getType() == boolean.class) UNSAFE.putBoolean(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), (Boolean) v);
            // (a double put as an object is garbage, silently: the song's clock stood still in every drawn clip and the band with it)
            else if (Modifier.isStatic(f.getModifiers()) && f.getType() == double.class) UNSAFE.putDouble(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), ((Number) v).doubleValue());
            else if (Modifier.isStatic(f.getModifiers()) && f.getType() == float.class) UNSAFE.putFloat(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), ((Number) v).floatValue());
            else if (Modifier.isStatic(f.getModifiers()) && f.getType().isPrimitive()) throw new IllegalStateException(in + "." + field + ": a " + f.getType());
            else if (Modifier.isStatic(f.getModifiers())) UNSAFE.putObject(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f), v);
            else if (f.getType() == float.class) UNSAFE.putFloat(on, UNSAFE.objectFieldOffset(f), (Float) v);
            else UNSAFE.putObject(on, UNSAFE.objectFieldOffset(f), v);
        } catch (NoSuchFieldException e) { throw new IllegalStateException(in + "." + field, e); }
    }

    static Object get(Class<?> in, Object on, String field) {
        try {
            Field f = in.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(on);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(in + "." + field, e); }
    }

    /** Its place, its box, the way it faces (as a tick would leave them: where it was before is where it is). */
    static void put(Entity e, Vec3 at, float yaw, float w, float h) {
        set(Entity.class, e, "position", at);
        set(Entity.class, e, "blockPosition", BlockPos.containing(at));
        set(Entity.class, e, "chunkPosition", new net.minecraft.world.level.ChunkPos(BlockPos.containing(at)));
        set(Entity.class, e, "bb", new AABB(at.x - w / 2, at.y, at.z - w / 2, at.x + w / 2, at.y + h, at.z + w / 2));
        set(Entity.class, e, "dimensions", EntityDimensions.scalable(w, h));
        e.xo = e.xOld = at.x;
        e.yo = e.yOld = at.y;
        e.zo = e.zOld = at.z;
        e.setYRot(yaw);
        e.yRotO = yaw;
    }

    static final class Boss extends PaponBossEntity {
        BossState state;
        int t, form, prop;
        boolean arena;
        Vec3 centre, throne;
        VoiceLines.Line line;
        double said;
        private Boss() { super(null, null); }
        @Override public Level level() { return Minecraft.getInstance().level; }
        @Override public BossState getBossState() { return state; }
        @Override public int ticksInState() { return t; }
        @Override public boolean inColiseum() { return arena; }
        @Override public int form() { return form; }
        @Override public boolean isPhaseTwo() { return state.ordinal() >= BossState.P2_KNEEL.ordinal() && !state.intro() && state != BossState.WEAK; }
        @Override public boolean isPhaseThree() { return form >= 3 || state.phaseThree(); }
        @Override public boolean muertosFight() { return false; }
        @Override public int orderTick() { return 0; }
        @Override public int spiritProp() { return prop; }
        @Override public Vec3 fightCenter() { return centre; }
        @Override public Vec3 throneSpot() { return throne; }
        @Override public VoiceLines.Line talking() { return line; }
        @Override public double talkTime(float partial) { return said + partial / 20; }
        @Override public boolean isPassenger() { return false; }
        @Override public Vec3[] laidOut() { return null; }
        @Override public Entity getVehicle() { return null; }
        @Override public int getId() { return 777; }
    }

    /** The Wandering Papon, for his face (client/WanderingPaponModel). */
    static final class Little extends com.groid.papon.entity.WanderingPaponEntity {
        VoiceLines.Line line;
        double said;
        private Little() { super(null, null); }
        @Override public VoiceLines.Line talking() { return line; }
        @Override public double talkTime(float partial) { return said + partial / 20; }
        @Override public boolean isBabbling() { return false; }
    }

    static final class Player extends LocalPlayer {
        private Player() { super(null, null, null, null, null, false, false); }
        @Override public Entity getVehicle() { return null; }
        @Override public GameProfile getGameProfile() { return null; }
    }

    static final class Mariachi extends MariachiEntity {
        BandRole role;
        com.groid.papon.boss.BandState state = com.groid.papon.boss.BandState.PLAY;
        float home;
        private Mariachi() { super(null, null); }
        @Override public BandRole getRole() { return role; }
        @Override public float stageYaw() { return home; }
        @Override public int songStart() { return 0; }
        @Override public com.groid.papon.boss.BandState getBandState() { return state; }
        @Override public boolean isDead() { return false; }
        boolean robbed;
        float[] look = {0, 0};
        @Override public float[] glance(com.groid.papon.boss.PaponBossEntity him, float partial) { return look; }
        @Override public boolean robbed() { return robbed; }
        /** What he is saying (speech.papon.band.*), and for how long already. */
        String line = "";
        int said;
        @Override public String getSpeech() { return line.isEmpty() ? "" : "speech.papon.band." + line; }
        @Override public int speechAge() { return said; }
        @Override public int getId() { return 800 + role.ordinal(); }
    }

    static final class Crowd extends ColiseumCrowdEntity {
        int a, b;
        private Crowd() { super(null, null); }
        @Override public int sizeA() { return a; }
        @Override public int sizeB() { return b; }
    }

    static final class Prop extends BossProp {
        Kind kind;
        private Prop() { super(null, null); }
        @Override public Kind kind() { return kind; }
    }

    static final class World extends ClientLevel {
        List<Entity> all;
        Set<BlockPos> solid;
        long time;
        @Override public long getGameTime() { return time; }
        private World() { super(null, null, null, null, 0, 0, null, null, false, 0); }

        @Override
        public <T extends Entity> List<T> getEntitiesOfClass(Class<T> c, AABB box, Predicate<? super T> test) {
            List<T> out = new ArrayList<>();
            for (Entity e : all) if (c.isInstance(e) && e.getBoundingBox().intersects(box) && test.test(c.cast(e))) out.add(c.cast(e));
            return out;
        }

        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> c, AABB box) { return getEntitiesOfClass(c, box, e -> true); }

        /** The set's blocks, each a whole cube, the middle of the sand at 0 0 0 (the middle of a block's top). */
        @Override
        public BlockHitResult clip(ClipContext q) {
            Vec3 a = q.getFrom(), d = q.getTo().subtract(a);
            int n = Math.max(1, (int) Math.ceil(d.length() / 0.05));
            for (int i = 0; i <= n; i++) {
                Vec3 p = a.add(d.scale(i / (double) n));
                if (solid.contains(BlockPos.containing(p.x + 0.5, p.y, p.z + 0.5))) return new BlockHitResult(p, Direction.UP, BlockPos.containing(p), false);
            }
            return BlockHitResult.miss(q.getTo(), Direction.UP, BlockPos.containing(q.getTo()));
        }
    }

    static Boss boss;
    static Player you;
    static World world;
    static Crowd crowd;
    static Prop ignis;
    static Marker lens;
    static Camera camera;
    static final List<Mariachi> band = new ArrayList<>();

    /** The client itself, and everybody in it. {@code plan}: the coliseum's blocks (FightSets.plan). */
    static void call(Coliseum plan, List<long[]> blocks) {
        set(net.minecraftforge.fml.ModList.class, null, "INSTANCE", bare(net.minecraftforge.fml.ModList.class));
        set(net.minecraftforge.fml.ModList.class, net.minecraftforge.fml.ModList.get(), "indexedMods", Map.of());
        Minecraft mc = bare(Minecraft.class);
        set(Minecraft.class, null, "instance", mc);
        GameRenderer gr = bare(GameRenderer.class);
        camera = new Camera();
        set(GameRenderer.class, gr, "mainCamera", camera);
        set(Minecraft.class, mc, "gameRenderer", gr);
        world = bare(World.class);
        world.all = new ArrayList<>();
        world.solid = new HashSet<>();
        for (long[] b : blocks) world.solid.add(BlockPos.of(b[0]));
        mc.level = world;
        mc.player = you = bare(Player.class);
        set(Entity.class, you, "eyeHeight", 1.62F);
        boss = bare(Boss.class);
        crowd = bare(Crowd.class);
        ignis = bare(Prop.class);
        ignis.kind = BossProp.Kind.IGNIS_HEAD;
        lens = bare(Marker.class);
        set(Entity.class, lens, "levelCallback", net.minecraft.world.level.entity.EntityInLevelCallback.NULL);
        put(lens, new Vec3(0, -500, 0), 0, 0.1F, 0.1F);
        world.all.addAll(List.of(boss, crowd));
        band.clear();
        for (BandRole r : BandRole.values()) {
            Mariachi m = bare(Mariachi.class);
            m.role = r;
            m.home = plan.bandYaw(r.ordinal());
            put(m, plan.bandSpot(r.ordinal()).subtract(plan.centerVec()), m.home, 1, 1.9F);
            band.add(m);
        }
        world.all.addAll(band);
        crowd.a = Coliseum.A;
        crowd.b = Coliseum.B;
        put(crowd, Vec3.ZERO, 0, 0.5F, 0.5F);
    }

    static void look(Vec3 from) { set(Camera.class, camera, "position", from); }
}
