package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El Ultimo Tango, for everybody in the fight at once (2026-12-27, the user: "make sure that if there are multiple players that it can handle all of them doing it all at once, max 6 players but really 4"): they
 * stand round him and dance the same phrases on the same beats (client/DanceOff, one seed), each judged on their own; the stands go by all of them together. Together they win (P4_TANGO_LOSE) or he does
 * (P4_TANGO_WIN), and then only whoever lost their own dance is hit.
 * <p>
 * It is one of his moves, on the floor, now and then; and once for certain, right before the last stage: P4_ALZA, El Gigante digs his fingers in round the great skull in the middle of the floor and lifts it up
 * over the bowl with all of them on it; the dance, up there, in front of its face; P4_SUELTA, he throws it down, and that is the end of the world.
 */
final class Baile {
    /** The most that dance; how far round him they stand. */
    static final int MOST = 6;
    private static final double AWAY = 5.6;
    private static final int ROSA = 0xEC2E8C, CYAN = 0x7CF0FF;

    private static final class Dancer {
        float meter = 0.5F;
        int score = -1;
        boolean won;
    }

    private final PaponBossEntity him;
    private final Map<UUID, Dancer> dancers = new LinkedHashMap<>();
    @Nullable private LosaEntity slab;
    private int waits;

    Baile(PaponBossEntity him) { this.him = him; }

    /** On the skull, up over the floor. */
    boolean aloft() { return slab != null && slab.isAlive(); }

    int many() { return dancers.size(); }

    static boolean mine(BossState s) { return s == BossState.P4_ALZA || s == BossState.P4_TANGO || s == BossState.P4_TANGO_WIN || s == BossState.P4_TANGO_LOSE || s == BossState.P4_SUELTA; }

    private double floor() { return aloft() ? slab.getY() + slab.height(0) : him.deadFloor(); }

    private List<ServerPlayer> there(ServerLevel level) {
        List<ServerPlayer> l = new ArrayList<>();
        for (Player p : Jarana.all(level, him)) if (p instanceof ServerPlayer s) l.add(s);
        l.sort(Comparator.comparingDouble(him::distanceToSqr));
        return l;
    }

    // ------------------------------------------------------------------ the skull goes up

    /** P4_ALZA. */
    void rise(ServerLevel level, int t) {
        SpiritGiantEntity g = him.giant(level);
        Vec3 c = him.devCentre();
        if (t == 1) {
            stop(level);
            waits = 0;
            him.trio.clear();
            him.act(0);
        }
        if (c == null || there(level).isEmpty()) {
            him.startRage(level);
            return;
        }
        if (slab == null) {
            // (what it is in the middle of, first; and if it is not there at all, up it comes)
            hover(c.add(0, 9, 0));
            if (g == null) g = him.summonGiant(level, him.getTarget());
            if (g != null) {
                g.keep(400);
                g.extendPortal(1200);
            }
            if (g == null || g.act() != SpiritGiantEntity.IDLE || !g.hasHands()) {
                if (++waits < 420) return;
                him.startRage(level);
                return;
            }
            Vec3 at = new Vec3(Math.floor(c.x) + 0.5, him.deadFloor(), Math.floor(c.z) + 0.5), d = at.subtract(g.base()).multiply(1, 0, 1);
            // (at the skull's chin or at its brow: along the bowl it has the room)
            d = d.lengthSqr() < 1 ? g.forward() : d.normalize();
            float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90F;
            slab = LosaEntity.create(level, at, yaw);
            slab.calm();
            level.addFreshEntity(slab);
            Vec3 base = at.subtract(d.scale(LosaEntity.STAGE_FWD));
            g.heave(new Vec3(base.x, g.base().y, base.z), yaw, true);
            him.say("p4_tango", 90);
            him.crowdReact(level, CrowdMood.GASP, 70);
        }
        if (g == null) {
            stop(level);
            him.startRage(level);
            return;
        }
        g.keep(400);
        Vec3 mid = slab.position();
        g.aim(mid.add(0, slab.height(0) + 1, 0));
        int k = (int) slab.time(0);
        hover(mid.add(slab.forward().scale(-4)).add(0, slab.height(0) + (k < LosaEntity.UP ? 2.5 : 0.05), 0));
        him.face(mid.add(slab.forward().scale(20)));
        if (k < LosaEntity.LIFT) for (ServerPlayer p : there(level)) {
            Vec3 in = mid.subtract(p.position()).multiply(1, 0, 1);
            if (in.length() > 8) him.drag(p, in.normalize().scale(0.2));
        }
        if (k == LosaEntity.PLUNGE - 2) for (int s : new int[]{-1, 1}) {
            Vec3 rim = mid.add(slab.right().scale(s * LosaEntity.STAGE));
            Fx.chunks(level, rim.add(0, 0.5, 0), 40, 0.8F, 0x2C2438, 1.4);
            Fx.shock(level, rim, 7F, CYAN);
            boom(level, rim, SoundEvents.GENERIC_EXPLODE, 5, 0.4F, 0.9F);
        }
        if (k == LosaEntity.LIFT) {
            // everybody, wherever they had got to
            for (ServerPlayer p : there(level)) {
                Vec3 off = p.position().subtract(mid).multiply(1, 0, 1);
                if (off.length() > 9) {
                    off = off.normalize().scale(7);
                    p.stopRiding();
                    put(p, mid.x + off.x, mid.y + 0.1, mid.z + off.z, p.getYRot(), p.getXRot());
                    Fx.flash(level, p.position().add(0, 1, 0), 2.5F);
                }
                slab.takeOn(p);
            }
            boom(level, mid, SoundEvents.WARDEN_EMERGE, 8, 0.4F, 1.2F);
        }
        if (k > LosaEntity.LIFT && k < LosaEntity.UP && k % 4 == 0) {
            Fx.dust(level, mid.add(0, slab.height(0) - 1, 0), 10, 14);
            PaponNetwork.shake(level, mid, 90, 0.35F, 8);
        }
        if (k == LosaEntity.UP - 2) slab.lay(true);
        if (k >= LosaEntity.UP + 6) {
            slab.letOff();
            him.setBossState(BossState.P4_TANGO);
        }
    }

    // ------------------------------------------------------------------ the dance

    /** P4_TANGO. */
    void dance(ServerLevel level, int t) {
        hold(level);
        if (t == 1) {
            dancers.clear();
            if (!aloft()) him.say("p4_tango", 60);
            him.crowdReact(level, CrowdMood.CHEER, 40);
        }
        List<ServerPlayer> all = there(level);
        if (all.isEmpty()) {
            if (t > 5) next(level, BossState.IDLE);
            return;
        }
        double floor = floor();
        // where he is, and which way the rest of them are from there
        Vec3 way, mark;
        if (aloft()) {
            way = slab.forward();
            mark = slab.position().add(way.scale(-3.4));
        } else {
            Vec3 lead = all.get(0).position();
            way = lead.subtract(him.position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, him.getYRot()) : way.normalize();
            mark = him.sand(lead.subtract(way.scale(AWAY)), all.size() > 1 ? 7 : 2);
        }
        if (t < 28) hover(new Vec3(mark.x, floor + 0.02, mark.z));
        else {
            still(floor);
            if (t == 28) {
                Fx.shock(level, him.position(), 4F, ROSA);
                Fx.dust(level, him.position(), 1.6, 10);
                boom(level, him.position(), SoundEvents.ANVIL_LAND, 1.2F, 0.9F, 0);
            }
        }
        him.face(him.position().add(way.scale(5)));
        if (t == 29) {
            // round him, a step apart, all of them turned to him: from the middle out, whoever is nearest first
            List<ServerPlayer> l = all.subList(0, Math.min(MOST, all.size()));
            int n = l.size(), seed = him.getRandom().nextInt(1 << 20);
            for (int i = 0; i < n; i++) {
                ServerPlayer p = l.get(i);
                double a = n == 1 ? 0 : Math.toRadians((i - (n - 1) / 2.0) * Math.min(34, 150.0 / (n - 1)));
                Vec3 to = him.position().add(way.yRot((float) a).scale(AWAY));
                if (!aloft()) to = him.sand(to, 1);
                p.stopRiding();
                if (n > 1 || aloft() || p.position().distanceTo(to) > 1.5) {
                    Vec3 d = him.position().subtract(to);
                    put(p, to.x, floor + 0.05, to.z, (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90F, 4);
                    Fx.shock(level, to, 2.2F, ROSA);
                }
                dancers.put(p.getUUID(), new Dancer());
                PaponNetwork.qteStart(p, him.getId(), 7, new int[]{seed, PaponBossEntity.TANGO_TICKS, him.songId(), n}, PaponBossEntity.TANGO_TICKS | him.qtePhase() << 16);
                Mechanics.root(p, PaponBossEntity.TANGO_TICKS + 60);
            }
            him.meter(0.5F);
            him.crowdMood(level, CrowdMood.CLAP);
        }
        if (t < 30) return;
        // whoever is gone (out of it, out of the game) is out of the dance
        dancers.keySet().removeIf(id -> all.stream().noneMatch(p -> p.getUUID().equals(id)));
        if (dancers.isEmpty()) {
            next(level, BossState.IDLE);
            return;
        }
        if (t % 20 == 0) for (ServerPlayer p : all) if (dancers.containsKey(p.getUUID())) Mechanics.root(p, 40);
        if (t % 9 == 0) Fx.far(level, ParticleTypes.NOTE, him.getX(), him.getY() + him.getBbHeight() + 0.3, him.getZ(), 1, 0.4, 0.2, 0.4, 1.0);
        boolean out = t > 30 + PaponBossEntity.TANGO_TICKS + 80;
        if (!out && dancers.values().stream().anyMatch(d -> d.score < 0)) return;
        float sum = 0;
        for (Dancer d : dancers.values()) {
            if (d.score < 0) d.score = 0;
            sum += d.score;
        }
        // (one of them: as it was judged; more: all of them together)
        boolean won = dancers.size() == 1 ? dancers.values().iterator().next().won : sum / dancers.size() >= 50;
        for (ServerPlayer p : all) if (dancers.containsKey(p.getUUID())) {
            PaponNetwork.qteEnd(p, won);
            free(p);
        }
        him.setBossState(won ? BossState.P4_TANGO_LOSE : BossState.P4_TANGO_WIN);
    }

    void result(ServerPlayer p, boolean won, int score) {
        Dancer d = dancers.get(p.getUUID());
        if (him.getBossState() != BossState.P4_TANGO || d == null || d.score >= 0) return;
        d.won = won;
        d.score = Mth.clamp(score, 0, 100);
        d.meter = d.score / 100F;
        him.meter(together());
    }

    /** @return how all of them are doing, or -1: {@code p} is not one of them */
    float meter(ServerPlayer p, float v) {
        Dancer d = dancers.get(p.getUUID());
        if (d == null || d.score >= 0) return -1;
        d.meter = Mth.clamp(v, 0, 1);
        return together();
    }

    private float together() {
        float s = 0;
        for (Dancer d : dancers.values()) s += d.meter;
        return dancers.isEmpty() ? 0.5F : s / dancers.size();
    }

    private static void put(ServerPlayer p, double x, double y, double z, float yaw, float pitch) {
        if (p instanceof net.minecraftforge.common.util.FakePlayer) p.moveTo(x, y, z, yaw, pitch);        // (client/dev/FightBot's)
        else p.connection.teleport(x, y, z, yaw, pitch);
    }

    private static void free(Player p) { p.removeEffect(com.groid.papon.registry.ModEffects.ROOTED.get()); }

    // ------------------------------------------------------------------ and who had the better of it

    /** P4_TANGO_WIN: he did. Whoever lost their own gets it. */
    void his(ServerLevel level, int t) {
        hold(level);
        List<ServerPlayer> lost = there(level);
        lost.removeIf(p -> !dancers.containsKey(p.getUUID()) || dancers.get(p.getUUID()).won);
        still(floor());
        ServerPlayer first = lost.isEmpty() ? null : lost.get(0);
        if (first != null) him.face(first.position());
        if (t == 2) {
            him.say("p4_tango_won", 50);
            him.crowdReact(level, CrowdMood.ROAR, 40);
        }
        if (t == 8 && lost.size() == 1 && him.distanceTo(first) > 3) {
            Vec3 to = first.position().subtract(first.position().subtract(him.position()).multiply(1, 0, 1).normalize().scale(2));
            him.setPos(to.x, him.getY(), to.z);
        }
        if (t == 30) for (ServerPlayer p : lost) {
            if (Mechanics.trueHit(p, 0.28F + 0.3F * (1 - dancers.get(p.getUUID()).score / 100F), him, true)) Mechanics.stun(p);
            Fx.shock(level, p.position(), 4F, ROSA);
            Fx.dust(level, p.position(), 1.6, 14);
            boom(level, p.position(), SoundEvents.ANVIL_LAND, 1.6F, 0.6F, 0.8F);
        }
        if (t >= BossState.P4_TANGO_WIN.duration) next(level, BossState.IDLE);
    }

    /** P4_TANGO_LOSE: they did, and he is open. */
    void theirs(ServerLevel level, int t) {
        hold(level);
        him.getNavigation().stop();
        still(floor());
        if (t == 2) {
            him.say("p4_tango_lost", 60);
            him.crowdRoar(level, 50);
            him.salvo(level, 4);
        }
        if (t % 10 == 0) Fx.far(level, ParticleTypes.CRIT, him.getX(), him.getY() + him.getBbHeight() + 0.2, him.getZ(), 4, 0.5, 0.1, 0.5, 0.05);
        if (t >= BossState.P4_TANGO_LOSE.duration) next(level, BossState.IDLE);
    }

    /** What comes after: up there, down with it. */
    private void next(ServerLevel level, BossState s) {
        dancers.clear();
        him.setBossState(aloft() ? BossState.P4_SUELTA : s);
    }

    /** P4_SUELTA: he has had enough of it. */
    void drop(ServerLevel level, int t) {
        SpiritGiantEntity g = him.giant(level);
        if (slab == null || !slab.isAlive() || t > BossState.P4_SUELTA.duration) {
            stop(level);
            him.startRage(level);
            return;
        }
        Vec3 mid = slab.position();
        hold(level);
        hover(mid.add(0, slab.height(0) + 9, 0));
        if (t == 10) {
            for (Player p : Jarana.all(level, him)) if (slab.carries(p)) slab.takeOn(p);
            slab.drop();
            slab.lay(false);
            if (g != null) g.letFall();
            boom(level, g == null ? mid : g.head(0), SoundEvents.WARDEN_ROAR, 8, 0.35F, 0.6F);
            him.crowdReact(level, CrowdMood.GASP, 40);
        }
        if (slab.falling(0) == LosaEntity.FALL) {
            slab.letOff();
            Fx.flash(level, mid.add(0, 1, 0), 9F);
            Fx.chunks(level, mid.add(0, 0.6, 0), 120, 1.1F, 0x2C2438, 2.2);
            Fx.shock(level, mid, 30F, CYAN);
            Fx.dust(level, mid, 13, 50);
            boom(level, mid, SoundEvents.GENERIC_EXPLODE, 10, 0.35F, 1.5F);
            PaponNetwork.impact(level, mid, 3, CYAN);
            for (Player p : Jarana.all(level, him)) him.fling(p, p.position().subtract(mid).multiply(1, 0, 1).normalize().scale(0.4).add(0, 0.6, 0));
        }
    }

    // ------------------------------------------------------------------

    /** El Gigante stays under it as long as they are up there. */
    private void hold(ServerLevel level) {
        SpiritGiantEntity g = him.giant(level);
        if (!aloft() || g == null) return;
        g.keep(400);
        if (him.tickCount % 40 == 0) g.extendPortal(400);
        g.aim(him.position().add(0, 1, 0));
    }

    private void hover(Vec3 to) {
        him.setFlying(true);
        him.noPhysics = true;
        Vec3 d = to.subtract(him.position());
        him.setDeltaMovement(d.length() > 1.6 ? d.normalize().scale(Math.min(2.2, d.length() * 0.3)) : d.scale(0.4));
    }

    private void still(double floor) {
        // (what they stand on up there is not there for him)
        him.setFlying(aloft());
        him.noPhysics = aloft();
        if (aloft()) {
            him.setPos(him.getX(), floor + 0.02, him.getZ());
            him.setDeltaMovement(Vec3.ZERO);
        } else him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
    }

    /** Whatever ended it: everybody's keys back, and the skull back in the floor. */
    void stop(ServerLevel level) {
        for (UUID id : dancers.keySet()) if (level.getEntity(id) instanceof ServerPlayer p) {
            PaponNetwork.qteEnd(p, false);
            free(p);
        }
        dancers.clear();
        if (slab != null) {
            slab.discard();
            SpiritGiantEntity g = him.giant(level);
            if (g != null) g.heaved();
            him.noPhysics = false;
            him.setFlying(false);
        }
        slab = null;
    }

    private static void boom(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch, float shake) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch);
        if (shake > 0) PaponNetwork.shake(level, at, 110, shake, 18);
    }
}
