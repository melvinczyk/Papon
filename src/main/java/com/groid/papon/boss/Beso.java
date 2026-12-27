package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El Beso de la Muerte (made again 2026-12-27): the muchachas come up round you hand in hand, a garland of thorned roses taller than you between them, and dance it shut. One of them has let go: out through
 * the gap, which goes round with them, before they are on you. Ring after ring; in the end two at once, one inside the other, turning against each other. Nobody caught in any of them: he takes it badly.
 * (Before: roses thrown at the floor.)
 */
final class Beso {
    /** So wide it comes up; so tight it ends; how long that takes; coming up. */
    static final double WIDE = 13, TIGHT = 2.4, OPEN = 5.2;
    static final int UP = 22, ROSA = 0xFF3C8C;

    private static final class Ring {
        final BossProp p;
        final Vec3 at;
        final double wide, turns;
        final int from, takes;
        double gap;
        final Set<Integer> hit = new HashSet<>();
        final List<SalsaDancerEntity> girls = new ArrayList<>();

        Ring(BossProp p, Vec3 at, double wide, double gap, double turns, int from, int takes) {
            this.p = p;
            this.at = at;
            this.wide = wide;
            this.gap = gap;
            this.turns = turns;
            this.from = from;
            this.takes = takes;
        }

        double r(double k) {
            double q = Math.max(0, Math.min(1, (k - UP) / takes));
            return wide + (TIGHT - wide) * q;
        }
    }

    private final PaponBossEntity him;
    private final List<Ring> rings = new ArrayList<>();
    private int sent, caught, next;

    Beso(PaponBossEntity him) { this.him = him; }

    void clear(ServerLevel level) {
        for (Ring r : rings) r.p.discard();
        rings.clear();
    }

    /** Half of the gap, as an angle, at that size. */
    static double half(double r) { return Math.min(1.25, OPEN / 2 / Math.max(1, r)); }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        List<Player> all = Jarana.all(level, him);
        // (whoever he had his eye on may be out of his sight at the far end of a bowl this size)
        if (target == null && !all.isEmpty()) target = all.get(0);
        Vec3 c = him.p4Center();
        double floor = him.deadFloor();
        int st = him.p4Stage(), many = st >= 2 ? 4 : 3;
        List<SalsaDancerEntity> girls = him.muchachaList(level);
        if (t == 1) {
            clear(level);
            sent = caught = 0;
            next = 26;
            him.say("p4_beso", 60);
            him.crowdReact(level, CrowdMood.ROAR, 40);
            for (SalsaDancerEntity d : girls) d.away();
        }
        if (target == null || all.isEmpty() || girls.isEmpty() || t >= BossState.P4_BESO.duration) {
            him.setBossState(BossState.IDLE);
            return;
        }
        // he claps the time for them, just outside
        Vec3 off = him.position().subtract(target.position()).multiply(1, 0, 1), stand = him.sand(target.position().add((off.lengthSqr() < 1 ? new Vec3(1, 0, 0) : off.normalize()).scale(17)), 3);
        him.flyTo(new Vec3(stand.x, floor + 3 + Math.sin(t * 0.17), stand.z), 0.7);
        him.turnToward(target.position(), 14);
        if (sent < many && t >= next) {
            Player at = all.get(sent % all.size());
            boolean two = st >= 3;
            int takes = 84 - 6 * sent - 6 * st;
            double away = Math.atan2(at.getZ() - c.z, at.getX() - c.x) + Math.PI, first = away + (him.getRandom().nextBoolean() ? 1 : -1) * (0.7 + 1.1 * him.getRandom().nextDouble());
            int dir = him.getRandom().nextBoolean() ? 1 : -1;
            Vec3 mid = him.sand(at.position(), 6);
            ring(level, girls, two ? 0 : -1, new Vec3(mid.x, floor, mid.z), WIDE, first, dir * 0.013, t, takes);
            // (its second one outside it, a little later: the two gaps never far apart when you come to them)
            if (two) ring(level, girls, 1, new Vec3(mid.x, floor, mid.z), WIDE + 6, first + dir * 0.9, -dir * 0.009, t, takes + 44);
            sent++;
            next = t + takes + UP + (two ? 40 : 10);
        }
        for (Ring r : new ArrayList<>(rings)) step(level, r, all, floor, t);
        if (sent >= many && rings.isEmpty() && t > next - 8) {
            if (caught == 0) {
                him.crowdRoar(level, 50);
                Fx.shock(level, him.position(), 8, ROSA);
                him.noPhysics = false;
                him.setFlying(false);
                him.feelsIt(level);
            } else him.setBossState(BossState.IDLE);
        }
    }

    private void ring(ServerLevel level, List<SalsaDancerEntity> girls, int part, Vec3 at, double wide, double gap, double turns, int t, int takes) {
        BossProp p = BossProp.create(level, BossProp.Kind.GUIRNALDA, him, at).life(UP + takes + 40);
        p.setRadius((float) wide);
        p.setYRot((float) Math.toDegrees(gap));
        level.addFreshEntity(p);
        Ring r = new Ring(p, at, wide, gap, turns, t, takes);
        for (int i = 0; i < girls.size(); i++) if (part < 0 || i % 2 == part) r.girls.add(girls.get(i));
        rings.add(r);
        for (int i = 0; i < r.girls.size(); i++) r.girls.get(i).riseAt(place(r, i, wide), at);
        sound(level, at, SoundEvents.SOUL_ESCAPE, 5, 1.2F);
        sound(level, at, SoundEvents.CHERRY_LEAVES_PLACE, 6, 0.6F);
    }

    /** Hand in hand from one side of the gap round to the other. */
    private static Vec3 place(Ring r, int i, double now) {
        double h = half(now), a = r.gap + h + (Math.PI * 2 - h * 2) * (r.girls.size() == 1 ? 0 : i / (double) (r.girls.size() - 1));
        return r.at.add(Math.cos(a) * now, 0, Math.sin(a) * now);
    }

    private void step(ServerLevel level, Ring r, List<Player> all, double floor, int t) {
        int k = t - r.from;
        double was = r.r(k - 1), now = r.r(k);
        if (k > UP) r.gap += r.turns;
        r.p.setRadius((float) now);
        r.p.setYRot((float) Math.toDegrees(r.gap));
        for (int i = 0; i < r.girls.size(); i++) {
            Vec3 at = place(r, i, now), in = r.at.subtract(at);
            // (whirling as they come)
            float yaw = (float) Math.toDegrees(Math.atan2(in.z, in.x)) - 90F;
            r.girls.get(i).led(at, yaw + (k > UP && k % 32 < 10 ? k % 32 * 36 : 0));
        }
        if (k < UP) return;
        if (k % 16 == 0) sound(level, r.at, SoundEvents.NOTE_BLOCK_SNARE.value(), 3, 0.8F + 0.4F * (k - UP) / r.takes);
        if (k % 9 == 0) sound(level, r.at.add(now, 0, 0), SoundEvents.SWEET_BERRY_BUSH_BREAK, 2, 0.6F);
        double h = half(now) - 0.25 / Math.max(1, now);
        for (Player p : all) {
            Vec3 d = p.position().subtract(r.at).multiply(1, 0, 1);
            double l = d.length(), a = Math.IEEEremainder(Math.atan2(d.z, d.x) - r.gap, Math.PI * 2);
            if (p.getY() > floor + 4 || Math.abs(a) < h || l < now - 0.75 || l > was + 0.6 || !r.hit.add(p.getId())) continue;
            if (him.deadHit(p, 0.2F)) {
                caught++;
                him.fling(p, (l < 0.1 ? new Vec3(1, 0, 0) : d.normalize()).scale(1.05).add(0, 0.55, 0));
                Fx.chunks(level, p.position().add(0, 1, 0), 20, 0.25F, 0xD0203C, 0.8);
                sound(level, p.position(), SoundEvents.THORNS_HIT, 3, 0.8F);
            } else r.hit.remove(p.getId());
        }
        if (k < UP + r.takes) return;
        // shut: a kiss, and it bursts
        Fx.shock(level, r.at, 7, ROSA);
        Fx.chunks(level, r.at.add(0, 1.4, 0), 50, 0.3F, 0xD0203C, 1.5);
        Fx.flash(level, r.at.add(0, 1.5, 0), 4);
        sound(level, r.at, SoundEvents.GENERIC_EXPLODE, 4, 1.1F);
        sound(level, r.at, SoundEvents.CHERRY_LEAVES_BREAK, 5, 0.6F);
        PaponNetwork.shake(level, r.at, 50, 0.6F, 12);
        for (Player p : all) if (p.position().subtract(r.at).horizontalDistance() < TIGHT + 0.4 && r.hit.add(p.getId()) && him.deadHit(p, 0.24F)) caught++;
        for (SalsaDancerEntity d : r.girls) d.away();
        r.p.discard();
        rings.remove(r);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    /** (client/dev/ArenaBot) The hedge, where it will be. */
    void marks(List<double[]> out) {
        int t = him.ticksInState();
        for (Ring r : new ArrayList<>(rings)) for (int dt = 0; dt <= 24; dt += 4) {
            int k = t - r.from + dt;
            if (k < UP) continue;
            double now = r.r(k), g = r.gap + r.turns * dt, h = half(now) + 0.3 / Math.max(1, now);
            for (double a = h; a < Math.PI * 2 - h; a += 1.5 / now) out.add(new double[]{r.at.x + Math.cos(g + a) * now, r.at.z + Math.sin(g + a) * now, 1, dt, 20});
        }
    }

    /** ...and out through the gap. */
    @Nullable Vec3 out(Vec3 you) {
        int t = him.ticksInState();
        Ring r = rings.stream().filter(q -> you.subtract(q.at).horizontalDistance() < q.r(t - q.from) + 0.8).min(java.util.Comparator.comparingDouble(q -> q.r(t - q.from))).orElse(null);
        if (r == null) return null;
        double now = r.r(t - r.from), l = you.subtract(r.at).horizontalDistance(), a = Math.IEEEremainder(Math.atan2(you.z - r.at.z, you.x - r.at.x) - r.gap, Math.PI * 2);
        // (in front of it first, then through)
        double to = Math.abs(a) < half(now) * 0.6 ? now + 3.5 : Math.max(1, now - 2.5), g = r.gap + r.turns * 12;
        return r.at.add(Math.cos(g) * to, 0, Math.sin(g) * to);
    }
}
