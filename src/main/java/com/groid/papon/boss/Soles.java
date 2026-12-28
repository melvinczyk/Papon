package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Los Cinco Soles, the showpiece (rebuilt 2026-12-27, the user: "each sun destroys the whole arena its own way", no patterns on the floor): the five worlds and how each ended, one after the other.
 *   the jaguars     a pack of them round you, and out of it, from any side, one at your throat
 *   the wind        one hurricane as tall as the bowl, after you: near it you are off the ground, in it you are thrown over the stands
 *   the fire        the sky itself comes down burning, all of it but one hole, and the hole does not stand still
 *   the water       the bowl drowns: you swim, and the serpents come down through it
 *   the earthquake  the floor breaks into plates, and they fall out of the world
 */
final class Soles {
    static final int[] SUN = {34, 176, 312, 452, 604};
    static final int LAST = 772;
    private static final int JADE = 0x52FF84, GOLD = 0xFFC23A, RED = 0xFF3A2A, SEA = 0x3A9CFF, WIND = 0xBFE8FF;
    private static final int[] SKY = {GOLD, WIND, RED, SEA, JADE};

    private final PaponBossEntity him;
    private final Map<Integer, Integer> hurt = new HashMap<>();
    /** The middle of it. */
    private Vec3 heart = Vec3.ZERO;

    Soles(PaponBossEntity him) { this.him = him; }

    /** The hole in the sky, while it is the only place there is (null: none). */
    @Nullable Vec3 shelter() { return on(2) ? hole : null; }

    /** The bowl is full of water. */
    boolean swimming() { return on(3); }

    private boolean on(int sun) {
        int t = him.ticksInState();
        return him.getBossState() == BossState.P4_SOLES && t >= SUN[sun] && t < SUN[sun + 1];
    }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (him.devCentre() == null || target == null || t >= LAST) {
            him.setBossState(BossState.IDLE);
            return;
        }
        int st = him.p4Stage();
        double floor = him.deadFloor();
        if (t == 1) {
            clear(level);
            him.say("p4_charm7", 60);
            him.act(0);
            heart = him.sand(target.position(), 14);
        }
        heart = him.sand(heart.lerp(target.position(), 0.03), 14);
        // he is up over it, turning with it
        him.setFlying(true);
        him.noPhysics = true;
        Vec3 up = heart.add(0, 15, 0).subtract(him.position());
        him.setDeltaMovement(up.scale(Math.min(1, 0.9 / Math.max(0.9, up.length())) * 0.35));
        him.turnToward(target.position(), 8);
        for (int i = 0; i < 5; i++) if (t == SUN[i] - 20) {
            Fx.flash(level, him.position().add(0, 6, 0), 13F);
            Fx.shock(level, him.position().add(0, 4, 0), 30F, SKY[i]);
            Fx.shock(level, him.position().add(0, 5, 0), 18F, SKY[i]);
            Sol.cue(level, him.position(), "stone_call", 7F, 0.62F + 0.08F * i);
            sound(level, him.position(), SoundEvents.WARDEN_ROAR, 7, 0.5F + 0.06F * i);
            him.crowdReact(level, CrowdMood.GASP, 40);
            PaponNetwork.shake(level, heart, 120, 0.7F, 20);
        }
        int s = 0;
        while (s < 4 && t >= SUN[s + 1]) s++;
        int u = t - SUN[s];
        if (u < 0) return;
        switch (s) {
            case 0 -> pack(level, target, u, st);
            case 1 -> wind(level, target, u, st, floor);
            case 2 -> fire(level, target, u, st, floor);
            case 3 -> sea(level, target, u, st, floor);
            default -> quake(level, target, u, st, floor);
        }
    }

    // ------------------------------------------------------------------ the jaguars

    private static final int CROUCH = 9, LEAP = 18, BACK = 22, PACK = 128;
    private static final double RING = 11, CLAWS = 2.3;

    /** One of the pack: its place in it; and in a leap, since when, from where, where to. */
    private static final class Cat {
        final BossProp p;
        final double a;
        int at = -1;
        Vec3 from, to;
        @Nullable LivingEntity who;
        final Set<Integer> hit = new HashSet<>();

        Cat(BossProp p, double a) {
            this.p = p;
            this.a = a;
        }
    }

    private final List<Cat> cats = new ArrayList<>();
    private Vec3 prey = Vec3.ZERO;
    private int next, leaps;

    private void pack(ServerLevel level, LivingEntity target, int u, int st) {
        int n = 7 + st;
        double floor = him.deadFloor();
        if (u == 0) {
            prey = target.position();
            next = 26;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                BossProp p = BossProp.create(level, BossProp.Kind.JAGUAR, him, ring(prey, a, floor)).life(PACK + 14);
                p.setVariant(0);
                level.addFreshEntity(p);
                cats.add(new Cat(p, a));
                Fx.flash(level, p.position().add(0, 1, 0), 2.5F);
                Fx.torch(level, p.position(), new Vec3(0, 0.6, 0), 2F);
            }
            sound(level, prey, SoundEvents.RAVAGER_ROAR, 6, 1.4F);
        }
        prey = prey.lerp(target.position(), 0.09);
        if (u >= PACK) {
            for (Cat c : cats) {
                Fx.flash(level, c.p.position().add(0, 1, 0), 3F);
                c.p.discard();
            }
            cats.clear();
            return;
        }
        if (u >= next && u < PACK - CROUCH - LEAP) {
            // from behind you, or from a side: whichever of them you are not looking at
            Vec3 look = Vec3.directionFromRotation(0, target.getYRot());
            Cat best = null;
            double least = 9;
            for (Cat c : cats) {
                if (c.at >= 0) continue;
                double k = look.dot(c.p.position().subtract(target.position()).normalize()) + him.getRandom().nextDouble() * 1.6;
                if (k < least) {
                    least = k;
                    best = c;
                }
            }
            if (best != null) {
                best.at = u;
                best.who = him.nth(target, leaps++, 24);
                best.from = best.p.position();
                best.hit.clear();
                sound(level, best.from, SoundEvents.RAVAGER_ROAR, 4, 1.6F);
            }
            next = u + (st >= 3 ? 9 : 12);
        }
        for (Cat c : cats) {
            double a = c.a + u * 0.05;
            Vec3 place = ring(prey, a, floor), was = c.p.position(), to;
            int k = c.at < 0 ? -1 : u - c.at;
            if (k < 0) to = place;
            else if (k < CROUCH) {
                to = c.from;
                face(c.p, (c.who == null ? target : c.who).position().subtract(c.from));
            } else if (k <= CROUCH + LEAP) {
                if (k == CROUCH) {
                    c.to = him.sand(him.predict(c.who == null ? target : c.who, 7), 1);
                    Fx.warnClosing(level, c.to, (float) CLAWS, GOLD, LEAP);
                }
                double q = (k - CROUCH) / (double) LEAP;
                to = c.from.lerp(c.to, q).add(0, 3.6 * Math.sin(Math.PI * q), 0);
                if (k >= CROUCH + LEAP - 1) for (LivingEntity e : him.victims(level, 60)) if (e.getY() < floor + 3 && Math.hypot(e.getX() - c.to.x, e.getZ() - c.to.z) < CLAWS + e.getBbWidth() / 2 && c.hit.add(e.getId()) && him.deadHit(e, 0.18F)) him.fling(e, c.to.subtract(c.from).multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.45, 0));
                if (k == CROUCH + LEAP) {
                    Fx.dust(level, c.to, 2, 10);
                    sound(level, c.to, SoundEvents.RAVAGER_ATTACK, 3, 1.3F);
                }
            } else {
                double q = (k - CROUCH - LEAP) / (double) BACK;
                to = c.to.lerp(place, Mth.clamp(q * q * (3 - 2 * q), 0, 1));
                if (q >= 1) c.at = -1;
            }
            Vec3 go = to.subtract(was);
            if (k < 0 || k >= CROUCH) face(c.p, go);
            c.p.setPos(to.x, to.y, to.z);
            if (u % 5 == 0 && to.y < floor + 0.3) Fx.dust(level, to, 0.8, 2);
        }
    }

    private Vec3 ring(Vec3 c, double a, double floor) {
        Vec3 p = him.sand(new Vec3(c.x + Math.cos(a) * RING, floor, c.z + Math.sin(a) * RING), 1.5);
        return new Vec3(p.x, floor, p.z);
    }

    private static void face(BossProp p, Vec3 way) { if (way.horizontalDistanceSqr() > 1e-4) p.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F); }

    // ------------------------------------------------------------------ the wind

    private static final int BLOWS = 122;
    private static final double LIFTS = 9, CORE = 3.4;
    @Nullable private BossProp storm;
    private Vec3 eye = Vec3.ZERO;

    private void wind(ServerLevel level, LivingEntity target, int u, int st, double floor) {
        if (u == 0) {
            Vec3 d = heart.subtract(target.position()).multiply(1, 0, 1);
            d = d.lengthSqr() < 1 ? Vec3.directionFromRotation(0, target.getYRot()) : d.normalize();
            eye = him.sand(target.position().add(d.scale(21)), 3);
            storm = BossProp.create(level, BossProp.Kind.SPOUT, him, eye).life(BLOWS);
            storm.setVariant(BLOWS);
            storm.setRadius(3.1F);
            level.addFreshEntity(storm);
        }
        if (storm == null || u >= BLOWS) return;
        if (u % 8 == 0) {
            sound(level, eye.add(0, 6, 0), SoundEvents.ELYTRA_FLYING, 6, 0.55F);
            PaponNetwork.shake(level, eye, 34, 0.5F, 10);
        }
        if (u > 14) {
            Vec3 d = target.position().subtract(eye).multiply(1, 0, 1);
            eye = him.sand(eye.add(d.normalize().scale(Math.min(d.length(), st >= 3 ? 0.235 : 0.2))), 1);
        }
        storm.setPos(eye.x, floor, eye.z);
        for (int i = 0; i < 4; i++) {
            double a = him.getRandom().nextDouble() * Math.PI * 2, r = 5 + 16 * him.getRandom().nextDouble();
            Vec3 p = eye.add(Math.cos(a) * r, 0.4 + him.getRandom().nextDouble() * 9, Math.sin(a) * r);
            Fx.jet(level, p, new Vec3(-Math.sin(a), 0.12, Math.cos(a)).add(-Math.cos(a) * 0.4, 0, -Math.sin(a) * 0.4).scale(1.3), 1.0F, WIND);
        }
        if (u % 10 == 0) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, eye.add(him.getRandom().nextGaussian() * 4, 1, him.getRandom().nextGaussian() * 4)).life(50));
        double on = Mth.clamp((u - 10) / 14.0, 0, 1);
        for (LivingEntity e : him.victims(level, 90)) {
            Vec3 in = eye.subtract(e.position()).multiply(1, 0, 1);
            double r = in.length();
            if (r > 34) continue;
            Vec3 to = r < 0.1 ? Vec3.ZERO : in.scale(1 / r), round = new Vec3(-to.z, 0, to.x);
            // it leans on the whole bowl; near it the ground lets go of you
            him.drag(e, to.scale(0.034 * on * (1 - r / 50)).add(round.scale(0.022 * on)).add(0, r < LIFTS && e.getY() < floor + 16 ? 0.115 * on : 0, 0));
            if (r < CORE && u > 20 && again(e, 40) && him.deadHit(e, 0.26F)) {
                him.fling(e, round.scale(1.1).subtract(to.scale(0.6)).add(0, 1.15, 0));
                Fx.flash(level, e.position(), 3F);
            }
        }
        if (u == 70) him.trio.snap(level, him.prey(level, target), 34);
    }

    // ------------------------------------------------------------------ the fire

    private static final int FALLS = 66, BURNS = 134;
    static final double HOLE = 4.6;
    @Nullable private BossProp sky;
    private Vec3 hole = Vec3.ZERO;
    private double way;

    private void fire(ServerLevel level, LivingEntity target, int u, int st, double floor) {
        if (u == 0) {
            way = him.getRandom().nextDouble() * Math.PI * 2;
            hole = him.sand(target.position().add(Math.cos(way) * 9, 0, Math.sin(way) * 9), 8);
            sky = BossProp.create(level, BossProp.Kind.SKY_FIRE, him, new Vec3(hole.x, floor + 46, hole.z)).life(BURNS + 2);
            sky.setVariant(BURNS);
            sky.setRadius((float) HOLE);
            level.addFreshEntity(sky);
            sound(level, heart, SoundEvents.GENERIC_EXPLODE, 9, 0.35F);
        }
        if (sky == null || u >= BURNS) return;
        double k = Mth.clamp(u / (double) FALLS, 0, 1), h = 46 * (1 - k * k * (3 - 2 * k)) + 0.35;
        if (u > 24) {
            // it wanders, and turns back off the wall
            way += 0.05 * Math.sin(u * 0.09) + 0.02;
            Vec3 to = hole.add(new Vec3(Math.cos(way), 0, Math.sin(way)).scale(st >= 3 ? 0.18 : 0.155));
            if (him.onSand(to, 6)) hole = to;
            else way += 0.5;
        }
        sky.setPos(hole.x, floor + h, hole.z);
        if (u % 7 == 0) {
            sound(level, new Vec3(target.getX(), floor + h, target.getZ()), SoundEvents.BLAZE_SHOOT, 4, 0.4F);
            sound(level, new Vec3(target.getX(), floor + h, target.getZ()), SoundEvents.FIRE_AMBIENT, 7, 0.6F);
        }
        if (u == FALLS) {
            Fx.shock(level, new Vec3(hole.x, floor, hole.z), 40F, RED);
            sound(level, hole, SoundEvents.GENERIC_EXPLODE, 9, 0.5F);
            PaponNetwork.shake(level, hole, 120, 1.1F, 20);
            PaponNetwork.impact(level, new Vec3(hole.x, floor, hole.z), 2.4F, RED);
        }
        if (h < 14 && u % 2 == 0) for (int i = 0; i < 2; i++) {
            double a = him.getRandom().nextDouble() * Math.PI * 2, r = HOLE + 0.6 + 12 * him.getRandom().nextDouble();
            Fx.torch(level, new Vec3(hole.x + Math.cos(a) * r, floor + h, hole.z + Math.sin(a) * r), new Vec3(0, h < 1 ? 0.5 : -0.5, 0), 2.6F);
        }
        for (LivingEntity e : him.victims(level, 90)) {
            if (e.getY() + e.getBbHeight() < floor + h || Math.hypot(e.getX() - hole.x, e.getZ() - hole.z) < HOLE + 0.2 || !again(e, 10)) continue;
            him.deadHit(e, 0.08F);
            Fx.torch(level, e.position().add(0, 0.6, 0), new Vec3(0, 0.3, 0), 1.6F);
        }
    }

    // ------------------------------------------------------------------ the water

    private static final int DROWNS = 142;
    static final double DEEP = 7;
    @Nullable private BossProp water;

    private void sea(ServerLevel level, LivingEntity target, int u, int st, double floor) {
        if (u == 0) {
            water = BossProp.create(level, BossProp.Kind.SEA, him, new Vec3(heart.x, floor - 1, heart.z)).life(DROWNS + 2);
            water.setVariant(DROWNS);
            level.addFreshEntity(water);
            sound(level, heart, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 9, 0.4F);
            PaponNetwork.shake(level, heart, 120, 0.8F, 30);
        }
        if (water == null || u >= DROWNS) return;
        double h = DEEP * Mth.clamp(u / 30.0, 0, 1) * Mth.clamp((DROWNS - u) / 18.0, 0, 1);
        Vec3 c = him.devCentre();
        water.setPos(c.x, floor + h, c.z);
        for (LivingEntity e : him.victims(level, 120)) {
            // up to your neck in it, and up and down with it
            double under = floor + h - 1.0 + 0.55 * Math.sin(him.tickCount * 0.16) - e.getY();
            if (under > 0) him.drag(e, new Vec3(0, Math.min(0.13, 0.07 * under + 0.03), 0));
            e.fallDistance = 0;
            if (under > -0.6 && u % 6 == 0) Fx.spark(level, e.position().add(0, 1.0, 0), 3, 0.6, 0.5F, WIND);
        }
        if (u % 12 == 0) sound(level, target.position(), SoundEvents.PLAYER_SWIM, 3, 0.6F);
        if (u == 14 || u == 52 || u == 84 || st >= 3 && u == 34) him.trio.snap(level, him.prey(level, target), 34);
    }

    // ------------------------------------------------------------------ the earthquake

    private static final int CRACK = 27, EVERY = 42, WIDE = 23;
    private final Map<Long, BlockState> gone = new HashMap<>();
    /** Each plate's middle; its floor; whether it is still there (0), going (1), gone (2). */
    private final List<Vec3> plates = new ArrayList<>();
    private final Map<Integer, List<BlockPos>> stones = new HashMap<>();
    private int[] how = {};

    private void quake(ServerLevel level, LivingEntity target, int u, int st, double floor) {
        int waves = st >= 3 ? 4 : 3, end = waves * EVERY - 4;
        if (u == 0) split(level, floor);
        if (u > end) {
            if (u == end + 1) mend(level);
            return;
        }
        int v = u % EVERY, w = u / EVERY;
        if (v == 0 && w < waves) {
            // yours, always; and as many again as leave somewhere next to it to go
            List<Player> all = Jarana.all(level, him);
            Set<Integer> stay = new HashSet<>();
            for (Player p : all) {
                int on = plate(p.position(), -1);
                if (on < 0) continue;
                how[on] = 1;
            }
            for (Player p : all) {
                int to = plate(p.position(), 0);
                if (to >= 0) stay.add(to);
            }
            int left = 0, keep = Math.max(3, 9 - 2 * w);
            for (int h : how) if (h == 0) left++;
            for (int i = 0; i < 60 && left > keep; i++) {
                int k = him.getRandom().nextInt(how.length);
                if (how[k] != 0 || stay.contains(k)) continue;
                how[k] = 1;
                left--;
            }
            for (int k = 0; k < how.length; k++) if (how[k] == 1) for (BlockPos p : stones.get(k)) {
                gone.putIfAbsent(p.asLong(), level.getBlockState(p));
                level.setBlock(p, ModBlocks.ARENA_HOT_SAND.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            Vec3 at = new Vec3(heart.x, floor, heart.z);
            sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 7, 0.5F);
            sound(level, at, SoundEvents.ROOTED_DIRT_BREAK, 8, 0.3F);
        }
        if (v < CRACK) {
            if (v % 3 == 0) PaponNetwork.shake(level, heart, 90, 0.25F + 0.02F * v, 5);
            for (int k = 0; k < how.length; k++) if (how[k] == 1 && (v + k) % 4 == 0) {
                List<BlockPos> l = stones.get(k);
                Fx.jet(level, Vec3.atBottomCenterOf(l.get(him.getRandom().nextInt(l.size()))).add(0, 1.1, 0), new Vec3(0, 0.4 + 0.02 * v, 0), 1.8F, JADE);
            }
        }
        if (v == CRACK) {
            for (int k = 0; k < how.length; k++) if (how[k] == 1) {
                how[k] = 2;
                List<BlockPos> l = stones.get(k);
                for (BlockPos p : l) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int i = 0; i < 4; i++) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, Vec3.atCenterOf(l.get(him.getRandom().nextInt(l.size())))).life(46));
                Fx.dust(level, plates.get(k), 5, 14);
            }
            sound(level, heart, SoundEvents.GENERIC_EXPLODE, 9, 0.4F);
            PaponNetwork.shake(level, heart, 120, 1.2F, 18);
            PaponNetwork.impact(level, heart, 2.4F, 0xFFB040);
        }
        // out of the world, and thrown back into it
        for (LivingEntity e : him.victims(level, 120)) if (e.getY() < floor - 1.8 && again(e, 12)) {
            him.deadHit(e, 0.24F);
            int k = plate(e.position(), 0);
            Vec3 to = k < 0 ? heart : plates.get(k);
            e.teleportTo(to.x, floor + 0.2, to.z);
            e.fallDistance = 0;
            him.fling(e, new Vec3(0, 0.7, 0));
            Fx.flash(level, to.add(0, 1, 0), 3F);
        }
    }

    /** The plate nearest, of those as they are ({@code -1}: any not gone). */
    private int plate(Vec3 p, int as) {
        int best = -1;
        double d = 1e9;
        for (int k = 0; k < plates.size(); k++) {
            if (as < 0 ? how[k] == 2 : how[k] != as) continue;
            double q = plates.get(k).distanceToSqr(p.x, plates.get(k).y, p.z);
            if (q < d) {
                d = q;
                best = k;
            }
        }
        return best;
    }

    private void split(ServerLevel level, double floor) {
        plates.clear();
        stones.clear();
        Vec3 c = him.sand(heart, 16);
        // near enough to one another to get from any to the next in time: seven blocks or so
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
            Vec3 p = c.add(i * 7.4 + (j & 1) * 3.7 + him.getRandom().nextGaussian() * 0.8, 0, j * 6.6 + him.getRandom().nextGaussian() * 0.8);
            if (Math.hypot(p.x - c.x, p.z - c.z) < WIDE - 2 && him.onSand(p, 3)) plates.add(new Vec3(p.x, floor, p.z));
        }
        how = new int[plates.size()];
        for (int k = 0; k < how.length; k++) stones.put(k, new ArrayList<>());
        int y = Mth.floor(floor + 0.01) - 1;
        for (int i = -WIDE; i <= WIDE; i++) for (int j = -WIDE; j <= WIDE; j++) {
            Vec3 p = new Vec3(Mth.floor(c.x) + i + 0.5, floor, Mth.floor(c.z) + j + 0.5);
            if (i * i + j * j > WIDE * WIDE || !him.onSand(p, 1.5)) continue;
            int k = plate(p, -1);
            if (k >= 0) stones.get(k).add(new BlockPos(Mth.floor(p.x), y, Mth.floor(p.z)));
        }
        for (int k = 0; k < how.length; k++) if (stones.get(k).isEmpty()) how[k] = 2;
    }

    private void mend(ServerLevel level) {
        if (gone.isEmpty()) return;
        for (var e : gone.entrySet()) level.setBlock(BlockPos.of(e.getKey()), e.getValue(), Block.UPDATE_CLIENTS);
        gone.clear();
        // (nobody left under it)
        double floor = him.deadFloor();
        for (LivingEntity e : him.victims(level, 120)) if (e.getY() < floor && e.getY() > floor - 12) e.teleportTo(e.getX(), floor + 0.1, e.getZ());
    }

    // ------------------------------------------------------------------

    private boolean again(LivingEntity e, int every) {
        if (him.tickCount - hurt.getOrDefault(e.getId(), -999) < every) return false;
        hurt.put(e.getId(), him.tickCount);
        return true;
    }

    void clear(ServerLevel level) {
        for (Cat c : cats) c.p.discard();
        cats.clear();
        for (BossProp p : new BossProp[]{storm, sky, water}) if (p != null) p.discard();
        storm = sky = water = null;
        mend(level);
        hurt.clear();
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    /** (client/dev/ArenaBot) Where to be: under the hole in the sky, away from the wind. */
    @Nullable Vec3 refuge(Vec3 you) {
        int t = him.ticksInState();
        if (him.getBossState() != BossState.P4_SOLES) return null;
        if (t >= SUN[2] + 5 && t < SUN[2] + BURNS) return hole;
        if (t >= SUN[1] && t < SUN[1] + BLOWS) {
            Vec3 out = you.subtract(eye).multiply(1, 0, 1).normalize();
            // (round it, not into the wall)
            for (int i = 0; i < 12; i++) {
                Vec3 p = you.add(out.yRot((i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 0.35F).scale(9));
                if (him.onSand(p, 3)) return p;
            }
        }
        return null;
    }

    void marks(List<double[]> out) {
        int u = him.ticksInState() - SUN[0];
        for (Cat c : new ArrayList<>(cats)) if (c.at >= 0 && c.to != null && u - c.at >= CROUCH && u - c.at <= CROUCH + LEAP) out.add(new double[]{c.to.x, c.to.z, CLAWS + 0.3, CROUCH + LEAP - u + c.at, u - c.at - CROUCH});
    }
}
