package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El Castillo (made again 2026-12-27, the user: "continue improving the moves... like the tower"): the fireworks tower with him on top of it, and its burning wheels break loose one after another and hunt you
 * across the bowl. They are fast and they turn wide: step out of the way, and get the tower between you and them. Each one led into its legs brings it nearer to falling; enough of them and it comes down, with
 * him on it. Too few, and all the powder left in it goes up at once. (Before: spirals of sparks across the floor.)
 */
final class Castillo {
    private static final int[] SLOW = {60, 132, 204, 276}, QUICK = {60, 100, 184, 224};
    /** A wheel off the tower: down on the floor, on the spot, and off; its speed, the most it turns a tick (radians), how long it lives. */
    static final int LANDS = 16, GOES = 34, BURNS = 230;
    private static final double SPEED = 0.52, TURN = 0.042, WHEEL = 4.6, BLAST = 15;
    private static final int GIVES_UP = 480, SWELLS = 54, TIPS = 30, ORO = 0xFFB040;

    private static final class Rueda {
        final BossProp p;
        final int tier, from;
        final Player at;
        double way;
        boolean left;

        Rueda(BossProp p, int tier, int from, Player at, double way) {
            this.p = p;
            this.tier = tier;
            this.from = from;
            this.at = at;
            this.way = way;
        }
    }

    private final PaponBossEntity him;
    @Nullable private BossProp tower;
    private final List<Rueda> wheels = new ArrayList<>();
    /** Fire on the floor behind them: x, z, until. */
    private final List<double[]> trail = new ArrayList<>();
    private final Map<Integer, Integer> hurt = new HashMap<>();
    private int gone, struck, falls = -1, swell = -1;
    private Vec3 over = Vec3.ZERO;

    Castillo(PaponBossEntity him) { this.him = him; }

    void clear() {
        if (tower != null && tower.radius() == 0) tower.discard();
        for (Rueda r : wheels) r.p.discard();
        tower = null;
        wheels.clear();
        trail.clear();
        hurt.clear();
        gone = struck = 0;
        falls = swell = -1;
    }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        double floor = him.deadFloor();
        if (t == 1) {
            clear();
            Vec3 m = him.p4Center();
            tower = BossProp.create(level, BossProp.Kind.CASTILLO, him, new Vec3(m.x, floor, m.z)).life(BossState.P4_CASTILLO.duration + 60);
            level.addFreshEntity(tower);
            him.say("p4_castillo", 50);
            sound(level, tower.position(), SoundEvents.WARDEN_EMERGE, 4, 1.3F);
            PaponNetwork.shake(level, m, 100, 0.4F, 26);
            Fx.dust(level, tower.position(), 4, 30);
        }
        if (tower == null || !tower.isAlive() || t >= BossState.P4_CASTILLO.duration) {
            him.setBossState(BossState.IDLE);
            return;
        }
        Vec3 c = tower.position();
        List<Player> all = Jarana.all(level, him);
        // (whoever he had his eye on may be out of his sight at the far end of a bowl this size)
        if (target == null && !all.isEmpty()) target = all.get(0);
        double top = Fiesta.TOWER_TOP + 3;
        him.noPhysics = true;
        him.setFlying(true);
        if (falls < 0) {
            double y = floor + 2 + (top - 2) * Math.min(1, t / (double) Fiesta.RISE);
            Vec3 to = new Vec3(c.x, y, c.z).subtract(him.position());
            him.setDeltaMovement(to.length() > 2 ? to.scale(0.28) : to);
        }
        if (target != null) him.turnToward(target.position(), 6);
        if (t < Fiesta.RISE && t % 3 == 0) {
            Fx.chunks(level, c.add(0, 0.5, 0), 10, 0.6F, 0x3A3046, 0.9);
            PaponNetwork.shake(level, c, 90, 0.3F, 5);
        }
        if (t == Fiesta.FUSE) {
            sound(level, him.position(), SoundEvents.FLINTANDSTEEL_USE, 4, 0.8F);
            sound(level, him.position(), SoundEvents.TNT_PRIMED, 5, 0.7F);
            him.crowdReact(level, CrowdMood.GASP, 20);
        }
        for (int k = 0; k < Fiesta.CASTILLO_TIERS; k++) if (t == Fiesta.tierStart(k)) {
            sound(level, c.add(0, Fiesta.tierHeight(k), 0), SoundEvents.FIREWORK_ROCKET_LAUNCH, 5, 0.7F + 0.1F * k);
            sound(level, c.add(0, Fiesta.tierHeight(k), 0), SoundEvents.FIRECHARGE_USE, 4, 0.5F);
        }
        // nobody stands in it
        if (falls < 0) for (Player p : all) {
            Vec3 out = p.position().subtract(c).multiply(1, 0, 1);
            if (p.getY() < floor + 4 && out.length() < Fiesta.TOWER_HALF + 0.7) him.drag(p, (out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize()).scale(0.32));
        }
        int[] when = him.p4Stage() >= 2 ? QUICK : SLOW;
        if (falls < 0 && swell < 0) for (int k = 0; k < when.length; k++) if (t == when[k] && !all.isEmpty()) loose(level, k, all.get(k % all.size()), t);
        burn(level, floor, all);
        roll(level, c, floor, all, t);
        if (falls >= 0) {
            fall(level, c, floor, all, t - falls);
            return;
        }
        // all of them spent and it still stands: what is left in it goes up
        if (swell < 0 && (t >= GIVES_UP || Integer.bitCount(gone) == when.length && wheels.isEmpty())) {
            swell = t;
            tower.setVariant(state(1));
            sound(level, c, SoundEvents.WARDEN_SONIC_CHARGE, 8, 0.6F);
            sound(level, c, SoundEvents.TNT_PRIMED, 8, 0.5F);
            him.crowdReact(level, CrowdMood.GASP, 50);
        }
        if (swell >= 0) blow(level, c, floor, all, t - swell);
    }

    /** What client/PropRenderer draws of it: the times its legs were struck | the wheels gone | swelling or falling | since when, by its own age. */
    private int state(int what) { return struck | gone << 3 | what << 7 | (what == 0 || tower == null ? 0 : tower.tickCount) << 9; }

    private int need() { return Jarana.all((ServerLevel) him.level(), him).size() > 2 ? 3 : 2; }

    private void loose(ServerLevel level, int k, Player at, int t) {
        Vec3 c = tower.position(), d = at.position().subtract(c).multiply(1, 0, 1);
        double way = Math.atan2(d.z, d.x);
        gone |= 1 << k;
        tower.setVariant(state(0));
        BossProp p = BossProp.create(level, BossProp.Kind.RUEDA, him, c.add(0, Fiesta.tierHeight(k) - WHEEL, 0)).life(BURNS + 40);
        p.setVariant(k);
        p.setYRot((float) Math.toDegrees(way));
        level.addFreshEntity(p);
        wheels.add(new Rueda(p, k, t, at, way));
        sound(level, p.position(), SoundEvents.CHAIN_BREAK, 6, 0.5F);
        sound(level, p.position(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 5, 0.6F);
        Fx.chunks(level, c.add(0, Fiesta.tierHeight(k), 0), 26, 0.4F, 0xD6B06A, 1);
        him.crowdReact(level, CrowdMood.GASP, 20);
    }

    private void roll(ServerLevel level, Vec3 c, double floor, List<Player> all, int t) {
        for (Rueda r : new ArrayList<>(wheels)) {
            int k = t - r.from;
            BossProp p = r.p;
            int col = Fiesta.colour(r.tier * 2 + 1);
            // after whoever it was sent for, or the nearest of them
            Player at = all.contains(r.at) ? r.at : all.stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
            Vec3 way = new Vec3(Math.cos(r.way), 0, Math.sin(r.way));
            if (k <= LANDS) {
                double q = k / (double) LANDS, y0 = Fiesta.tierHeight(r.tier) - WHEEL;
                Vec3 to = c.add(way.scale(8.5 * q));
                p.setPos(to.x, floor + Math.max(0, y0 * (1 - q * q) + 5 * q * (1 - q)), to.z);
                if (k == LANDS) {
                    Fx.shock(level, p.position(), 5, col);
                    Fx.dust(level, p.position(), 2, 14);
                    sound(level, p.position(), SoundEvents.GENERIC_EXPLODE, 3, 1.1F);
                    PaponNetwork.shake(level, p.position(), 60, 0.5F, 10);
                }
                continue;
            }
            // (close to, it runs straight on: a step aside is enough)
            if (at != null) {
                Vec3 d = at.position().subtract(p.position());
                double turn = Mth.wrapDegrees(Math.toDegrees(Math.atan2(d.z, d.x) - r.way)) * Mth.DEG_TO_RAD, most = k < GOES - 6 ? 0.2 : k > GOES && d.horizontalDistance() < 7 ? 0 : TURN;
                r.way += Mth.clamp(turn, -most, most);
                p.setYRot((float) Math.toDegrees(r.way));
            }
            if (k < GOES) {
                if (k == LANDS + 2) sound(level, p.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 5, 0.5F);
                if (k % 2 == 0) Fx.jet(level, p.position().add(0, 0.4, 0).subtract(way.scale(2)), way.scale(-0.5).add(0, 0.25, 0), 1.6F, col);
                continue;
            }
            if (p.radius() == 0) p.setRadius(1);
            double fast = SPEED * Math.min(1, (k - GOES) / 12.0);
            way = new Vec3(Math.cos(r.way), 0, Math.sin(r.way));
            Vec3 to = p.position().add(way.scale(fast));
            if (!him.onSand(to, 2.5)) {
                // off the wall, and round again
                Vec3 in = c.subtract(p.position());
                r.way = Math.atan2(in.z, in.x) + (him.getRandom().nextDouble() - 0.5) * 0.6;
                sound(level, p.position(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 4, 0.6F);
                Fx.spark(level, p.position().add(way.scale(2)).add(0, 3, 0), 20, 1.4, 0.5F, col);
                continue;
            }
            p.setPos(to.x, floor, to.z);
            double off = to.subtract(c).horizontalDistance();
            if (off > Fiesta.TOWER_HALF + WHEEL + 2.5) r.left = true;
            if (k % 3 == 0) {
                Fx.groundFlame(level, to, 1.5F);
                trail.add(new double[]{to.x, to.z, him.tickCount + 46});
            }
            if (k % 12 == 0) sound(level, to, SoundEvents.FIREWORK_ROCKET_TWINKLE, 3, 0.6F + 0.1F * r.tier);
            if (k % 5 == 0) sound(level, to, SoundEvents.WOOD_STEP, 3, 0.5F);
            for (Player q : all) {
                Vec3 d = q.position().subtract(to);
                double along = d.x * way.x + d.z * way.z, side = d.x * -way.z + d.z * way.x;
                if (Math.abs(along) > 3.4 || Math.abs(side) > 1.15 || d.y > 7 || !again(q, 30) || !him.deadHit(q, 0.17F)) continue;
                him.fling(q, new Vec3(-way.z, 0, way.x).scale(side >= 0 ? 0.7 : -0.7).add(way.scale(0.4)).add(0, 0.55, 0));
                q.setSecondsOnFire(2);
            }
            if (r.left && off < Fiesta.TOWER_HALF + 2.6 && falls < 0) {
                smash(level, r, floor, true);
                struck++;
                tower.setVariant(state(0));
                sound(level, c, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 8, 0.4F);
                sound(level, c, SoundEvents.GENERIC_EXPLODE, 6, 0.7F);
                PaponNetwork.shake(level, c, 110, 0.9F, 20);
                PaponNetwork.impact(level, c, 2, ORO);
                him.crowdRoar(level, 40);
                if (struck >= need()) {
                    falls = t;
                    swell = -1;
                    over = way;
                    tower.setYRot((float) Math.toDegrees(r.way));
                    tower.setVariant(state(2));
                    sound(level, c, SoundEvents.RAVAGER_ROAR, 5, 0.7F);
                }
            } else if (k > BURNS) smash(level, r, floor, false);
        }
    }

    private void smash(ServerLevel level, Rueda r, double floor, boolean loud) {
        Vec3 at = r.p.position().add(0, 3, 0);
        int col = Fiesta.colour(r.tier * 2 + 1);
        Fx.chunks(level, at, loud ? 70 : 34, 0.5F, 0xD6B06A, 1.4);
        Fx.spark(level, at, loud ? 60 : 30, 2.4, 0.7F, col);
        if (loud) Fx.blast(level, at, 5);
        sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 6, 0.8F);
        r.p.discard();
        wheels.remove(r);
    }

    private void burn(ServerLevel level, double floor, List<Player> all) {
        trail.removeIf(f -> him.tickCount > f[2] || him.tickCount < f[2] - 60);
        for (Player p : all) if (p.getY() < floor + 0.7) for (double[] f : trail) {
            if (Mth.square(p.getX() - f[0]) + Mth.square(p.getZ() - f[1]) > 1.1 || him.tickCount > f[2] - 6 || him.tickCount < f[2] - 40) continue;
            if (again(p, 20) && him.deadHit(p, 0.05F)) p.setSecondsOnFire(1);
            break;
        }
    }

    /** Down it comes, along the way the last wheel was going, and him with it. */
    private void fall(ServerLevel level, Vec3 c, double floor, List<Player> all, int k) {
        double q = Math.min(1, k / (double) TIPS), a = Math.PI / 2 * q * q * q, top = Fiesta.TOWER_TOP + 3;
        if (k <= TIPS) {
            Vec3 at = c.add(over.scale(Math.sin(a) * top)).add(0, Math.max(0.1, Math.cos(a) * top), 0);
            him.setDeltaMovement(Vec3.ZERO);
            him.setPos(at.x, at.y, at.z);
            if (k % 5 == 0) sound(level, c, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 6, 0.4F + 0.02F * k);
        }
        if (k != TIPS) return;
        for (int i = 1; i <= 9; i++) {
            Vec3 at = c.add(over.scale(i * 3)).add(0, 0.6, 0);
            Fx.chunks(level, at, 22, 0.6F, 0xD6B06A, 1.3);
            Fx.dust(level, at, 2.4, 10);
            Fx.spark(level, at, 16, 2, 0.8F, Fiesta.colour(i));
        }
        for (Player p : all) {
            Vec3 d = p.position().subtract(c);
            double along = d.x * over.x + d.z * over.z, side = d.x * -over.z + d.z * over.x;
            if (along > 0 && along < top + 1 && Math.abs(side) < 3.4 && d.y < 5 && him.deadHit(p, 0.2F)) him.fling(p, new Vec3(-over.z, 0, over.x).scale(side >= 0 ? 0.9 : -0.9).add(0, 0.5, 0));
        }
        Vec3 land = him.sand(c.add(over.scale(top)), 2);
        him.setPos(land.x, floor + 0.05, land.z);
        him.noPhysics = false;
        him.setFlying(false);
        Fx.land(level, land, 5);
        Fx.shock(level, land, 16, ORO);
        sound(level, land, SoundEvents.GENERIC_EXPLODE, 8, 0.5F);
        sound(level, land, SoundEvents.ANVIL_LAND, 4, 0.5F);
        PaponNetwork.shake(level, land, 130, 1.2F, 26);
        PaponNetwork.impact(level, land, 3, ORO);
        for (Rueda r : new ArrayList<>(wheels)) smash(level, r, floor, false);
        tower.life(26);
        tower.setRadius(2);
        him.salvo(level, 6);
        him.feelsIt(level);
    }

    private void blow(ServerLevel level, Vec3 c, double floor, List<Player> all, int k) {
        if (k < SWELLS) {
            if (k % 4 == 0) PaponNetwork.shake(level, c, 110, 0.2F + 0.7F * k / SWELLS, 6);
            if (k % 6 == 0) sound(level, c, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 6, 0.6F + 0.9F * k / SWELLS);
            return;
        }
        if (k > SWELLS) {
            if (k > SWELLS + 34) him.setBossState(BossState.IDLE);
            return;
        }
        Fx.flash(level, c.add(0, 10, 0), 24);
        for (int i = 0; i < 9; i++) Fx.spark(level, c.add(0, 1 + i * 3, 0), 40, 6, 0.9F, Fiesta.colour(i));
        Fx.chunks(level, c.add(0, 8, 0), 120, 0.7F, 0xD6B06A, 2.4);
        Fx.shock(level, c, (float) BLAST + 4, 0xFF9618);
        PaponNetwork.impact(level, c, 3, 0xFF9618);
        for (Player p : all) {
            Vec3 d = p.position().subtract(c).multiply(1, 0, 1);
            if (d.length() < BLAST && him.deadHit(p, 0.34F)) {
                him.fling(p, d.normalize().scale(1.1).add(0, 0.8, 0));
                p.setSecondsOnFire(4);
            }
        }
        for (int i = 0; i < 2 + him.p4Stage() / 2; i++) him.ring(c, 10 + i * 17);
        tower.setRadius(1);
        sound(level, c, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, 8, 0.6F);
        sound(level, c, SoundEvents.GENERIC_EXPLODE, 9, 0.5F);
        PaponNetwork.shake(level, c, 140, 1.3F, 34);
        him.crowdRoar(level, 60);
        him.salvo(level, 8);
    }

    private boolean again(LivingEntity e, int gap) {
        Integer last = hurt.get(e.getId());
        if (last != null && him.tickCount - last < gap && last <= him.tickCount) return false;
        hurt.put(e.getId(), him.tickCount);
        return true;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    // ------------------------------------------------------------------ (client/dev/ArenaBot)

    /** Where they are going to be. */
    void marks(List<double[]> out) {
        int t = him.ticksInState();
        for (Rueda r : new ArrayList<>(wheels)) {
            int k = t - r.from;
            if (k < LANDS) continue;
            Vec3 way = new Vec3(Math.cos(r.way), 0, Math.sin(r.way));
            for (int i = 0; i <= 28; i += 3) {
                Vec3 at = r.p.position().add(way.scale(Math.max(0, i - Math.max(0, GOES - k)) * SPEED + 2));
                out.add(new double[]{at.x, at.z, 1.9, i, 20});
            }
        }
        for (double[] f : new ArrayList<>(trail)) if (him.tickCount < f[2] - 6) out.add(new double[]{f[0], f[1], 1.2, 0, 20});
        if (tower != null && swell >= 0 && t - swell <= SWELLS) out.add(new double[]{tower.getX(), tower.getZ(), BLAST + 0.5, SWELLS - t + swell, t - swell});
        if (tower != null && falls >= 0 && t - falls <= TIPS) for (int i = 0; i < 10; i++) {
            Vec3 at = tower.position().add(over.scale(i * 3));
            out.add(new double[]{at.x, at.z, 3.8, TIPS - t + falls, t - falls});
        }
    }

    /** With the tower between you and the nearest of them. */
    @Nullable Vec3 behind(Vec3 you) {
        if (tower == null || falls >= 0 || swell >= 0) return null;
        BossProp p = wheels.stream().filter(r -> r.p.radius() > 0).map(r -> r.p).min(Comparator.comparingDouble(q -> q.position().distanceToSqr(you))).orElse(null);
        if (p == null) return null;
        Vec3 d = tower.position().subtract(p.position()).multiply(1, 0, 1);
        return d.length() < 9 ? null : tower.position().add(d.normalize().scale(8.5));
    }
}
