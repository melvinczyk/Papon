package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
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
 * Hung from the sky (2026-12-27, the user's pick): El Gigante digs his fingers in round you, tears that piece of the floor up and holds it over the arena in his two hands. Up there with you is Papon and his
 * machete. He lets go with one hand, and it tips, and the hand comes down on the half you are sliding to; his teeth come over the near edge; what they hit breaks off. Then he throws it down, you on it.
 * Off the edge is thirty blocks down, and the serpents.
 */
final class Losa {
    private final PaponBossEntity him;
    @Nullable private LosaEntity slab;
    private final Set<Integer> fell = new HashSet<>();
    private int empty, cd = 500;

    Losa(PaponBossEntity him) { this.him = him; }

    static final int COOLDOWN = 1700;

    boolean ready(ServerLevel level) {
        SpiritGiantEntity g = him.giant(level);
        return cd <= 0 && him.devCentre() != null && g != null && g.act() == SpiritGiantEntity.IDLE && g.hasHands();
    }

    void cool() { if (cd > 0) cd--; }

    void start() { cd = COOLDOWN; }

    /** Where he stands on it, or null: he is not on it. */
    boolean on(Player p) { return slab != null && slab.isAlive() && slab.carries(p); }

    @Nullable Double top() { return slab != null && slab.isAlive() && slab.falling(0) < 0 && slab.time(0) >= LosaEntity.UP ? slab.getY() + LosaEntity.H : null; }

    /** Where somebody who comes back into the fight now should stand, or null: it is not up. */
    @Nullable Vec3 way() { return top() == null ? null : slab.inside(slab.position(), 1).add(0, 0.1, 0); }

    Vec3 in(Vec3 p) { return slab == null ? p : slab.inside(p, 1.2); }

    void clear(ServerLevel level) {
        if (slab != null) slab.discard();
        slab = null;
        fell.clear();
    }

    /** The middle of the piece he will take: under you, where he can stand to hold it. */
    @Nullable private Vec3[] place(SpiritGiantEntity g, LivingEntity target) {
        Vec3 at = him.sand(target.position(), 11);
        at = new Vec3(Math.floor(at.x) + 0.5, at.y, Math.floor(at.z) + 0.5);
        Vec3 d = at.subtract(g.base()).multiply(1, 0, 1);
        d = d.lengthSqr() < 0.01 ? g.forward() : d.normalize();
        for (int i = 0; i < 13; i++) {
            Vec3 way = d.yRot((float) Math.toRadians((i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 30)), base = at.subtract(way.scale(LosaEntity.FWD));
            if (him.onSand(base, 5)) return new Vec3[]{at, base, way};
        }
        return null;
    }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        SpiritGiantEntity g = him.giant(level);
        if (t == 1) {
            clear(level);
            Vec3[] p = g == null || target == null ? null : place(g, target);
            if (p == null) {
                him.setBossState(BossState.IDLE);
                return;
            }
            float yaw = (float) Math.toDegrees(Math.atan2(p[2].z, p[2].x)) - 90F;
            slab = LosaEntity.create(level, p[0], yaw);
            level.addFreshEntity(slab);
            g.heave(p[1], yaw);
            g.extendPortal(BossState.P4_LOSA.duration + 120);
            him.espada().clear();
            him.say("p4_mano", 60);
            him.crowdReact(level, CrowdMood.GASP, 60);
            empty = 0;
        }
        if (slab == null || !slab.isAlive() || g == null || t > BossState.P4_LOSA.duration) {
            over(level, g);
            return;
        }
        float at = slab.time(0), fall = slab.falling(0);
        int k = (int) at;
        Vec3 mid = slab.position();
        g.keep(400);
        if (target != null) g.aim(target.position().add(0, 1, 0));
        if (fall < 0) held(level, g, target, k, mid);
        else falls(level, g, target, (int) fall, mid);
    }

    // ------------------------------------------------------------------ up, and up there

    private void held(ServerLevel level, SpiritGiantEntity g, @Nullable LivingEntity target, int k, Vec3 mid) {
        List<Player> all = Jarana.all(level, him);
        if (k == LosaEntity.PLUNGE - 2) {
            for (int s : new int[]{-1, 1}) {
                Vec3 rim = mid.add(slab.right().scale(s * LosaEntity.R));
                Fx.chunks(level, rim.add(0, 0.5, 0), 40, 0.8F, 0x2C2438, 1.4);
                Fx.shock(level, rim, 7F, 0x7CF0FF);
            }
            boom(level, mid, SoundEvents.GENERIC_EXPLODE, 6, 0.4F, 1.0F);
            for (int s : new int[]{-1, 1}) PaponNetwork.impact(level, mid.add(slab.right().scale(s * LosaEntity.R)), 1.8F, 0x7CF0FF);
        }
        // the ground goes in towards it: whoever was running is on it
        if (k >= 16 && k < LosaEntity.LIFT) for (Player p : all) {
            Vec3 in = mid.subtract(p.position()).multiply(1, 0, 1);
            if (in.length() > 7) him.drag(p, in.normalize().scale(0.06 + 0.012 * (k - 16)));
        }
        if (k >= LosaEntity.PLUNGE && k < LosaEntity.UP && k % 4 == 0) {
            Fx.dust(level, mid.add(0, slab.height(0) - 1, 0), 9, 14);
            PaponNetwork.shake(level, mid, 90, 0.5F, 8);
        }
        if (k == LosaEntity.LIFT) {
            boom(level, mid, SoundEvents.WARDEN_EMERGE, 8, 0.4F, 1.3F);
            boom(level, mid, SoundEvents.ROOTED_DIRT_BREAK, 8, 0.3F, 0);
            for (Player p : all) slab.takeOn(p);
            fell.clear();
            for (int i = 0; i < 14; i++) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, mid.add(Math.cos(i * 0.45) * LosaEntity.R, 0.6, Math.sin(i * 0.45) * LosaEntity.R)).life(60));
        }
        if (k == LosaEntity.UP - 2) slab.lay(true);
        if (k == LosaEntity.UP) {
            slab.letOff();
            him.crowdRoar(level, 60);
        }
        if (k >= LosaEntity.LIFT) duel(level, target, k, mid);
        else hover(mid.add(0, 9, 0), target);
        if (k <= LosaEntity.UP) return;
        // what is coming down on it, and what it leaves
        float[] now = LosaEntity.coming(k), was = LosaEntity.coming(k - 1);
        if (now[0] != 0 && was[0] == 0) {
            Vec3 h = g.head(0);
            level.playSound(null, h.x, h.y, h.z, now[0] == 2 ? SoundEvents.WARDEN_ROAR : SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 7.0F, 0.45F);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 6.0F, 0.3F);
        }
        if (now[0] == 0 && was[0] != 0) {
            int what = (int) was[0];
            Vec3 top = mid.add(0, LosaEntity.H, 0), on = top.add(what == 2 ? slab.forward().scale(-6) : slab.right().scale(what * 5));
            slab.lay(true);
            for (Player p : all) {
                double[] o = slab.on(p.getX(), p.getZ());
                if (!slab.carries(p) || p.getY() > top.y + 4 || !LosaEntity.struck(what, o[0], o[1])) continue;
                if (him.deadHit(p, what == 2 ? 0.3F : 0.26F)) him.fling(p, (what == 2 ? slab.forward() : slab.right().scale(-what)).scale(0.7).add(0, 0.75, 0));
            }
            Fx.chunks(level, on.add(0, 0.5, 0), 60, 0.9F, 0x2C2438, 1.6);
            Fx.shock(level, on.add(0, 0.05, 0), 6F, 0x7CF0FF);
            boom(level, on, what == 2 ? SoundEvents.EVOKER_FANGS_ATTACK : SoundEvents.GENERIC_EXPLODE, 7, 0.4F, 1.2F);
            boom(level, on, SoundEvents.BONE_BLOCK_BREAK, 7, 0.35F, 0);
            PaponNetwork.impact(level, on, 2.4F, 0x7CF0FF);
            for (int i = 0; i < 7; i++) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, on.add((i - 3) * 1.4, 0.3, him.getRandom().nextGaussian() * 2)).life(60));
            him.crowdReact(level, CrowdMood.GASP, 30);
        }
        // over the edge: all the way down, and a serpent waiting
        int up = 0;
        for (Player p : all) {
            if (slab.carries(p)) up++;
            else if (p.getY() < mid.y + 3 && fell.add(p.getId())) {
                him.deadHit(p, 0.22F);
                Fx.land(level, new Vec3(p.getX(), mid.y, p.getZ()), 3);
                him.trio.snap(level, p, 45);
            } else if (p.getY() < mid.y + 3 && k % 80 == 0) him.trio.snap(level, p, 45);
        }
        empty = up == 0 ? empty + 1 : 0;
        if (k >= LosaEntity.LAST || empty > 40) {
            slab.drop();
            g.letFall();
            slab.lay(false);
            for (Player p : all) if (slab.carries(p)) slab.takeOn(p);
            Vec3 h = g.head(0);
            level.playSound(null, h.x, h.y, h.z, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.35F);
            him.crowdReact(level, CrowdMood.GASP, 40);
        }
    }

    /** Him on it: a string between one of El Gigante's and the next, and out of its way when it comes. */
    private void duel(ServerLevel level, @Nullable LivingEntity target, int k, Vec3 mid) {
        Vec3 top = mid.add(0, slab.height(0), 0);
        if (target == null || k < LosaEntity.UP || !(target instanceof Player p) || !slab.carries(p)) {
            hover(top.add(slab.forward().scale(5)).add(0, k < LosaEntity.UP ? 3 : 0.1, 0), target);
            return;
        }
        Espada e = him.espada();
        switch (k) {
            case 106 -> { e.add(Espada.Blow.R, 14, false); e.add(Espada.Blow.L, 10, false); e.add(Espada.Blow.SPIN, 12, false); }
            case 188 -> { e.add(Espada.Blow.L, 13, true); e.add(Espada.Blow.R, 10, false); }
            case 256 -> { e.add(Espada.Blow.R, 13, true); e.add(Espada.Blow.SPIN, 11, false); }
            case 306 -> { e.add(Espada.Blow.R, 13, true); e.add(Espada.Blow.L, 10, false); }
            case 368 -> { e.add(Espada.Blow.DOWN, 20, false); }
            default -> {}
        }
        boolean fights = e.run(level, target);
        if (!fights) {
            // off the half that is about to go, facing you
            float[] now = LosaEntity.coming(k);
            Vec3 to = now[0] == 0 ? target.position().add(him.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(5)) : top.add(now[0] == 2 ? slab.forward().scale(6) : slab.right().scale(-now[0] * 4));
            hover(slab.inside(to, 1).add(0, 0.05, 0), target);
        } else if (him.getY() < top.y + 0.6) {
            // (what you stand on is not there for him)
            him.setPos(him.getX(), top.y + 0.02, him.getZ());
            him.setDeltaMovement(him.getDeltaMovement().multiply(1, 0, 1));
            him.setFlying(true);
            him.noPhysics = true;
        }
    }

    private void hover(Vec3 to, @Nullable LivingEntity target) {
        him.setFlying(true);
        him.noPhysics = true;
        Vec3 d = to.subtract(him.position());
        him.setDeltaMovement(d.length() > 1.4 ? d.normalize().scale(Math.min(1.8, d.length() * 0.3)) : d.scale(0.3));
        if (target != null) him.turnToward(target.position(), 25F);
    }

    // ------------------------------------------------------------------ and down

    private void falls(ServerLevel level, SpiritGiantEntity g, @Nullable LivingEntity target, int f, Vec3 mid) {
        hover(mid.add(slab.forward().scale(13)).add(0, f < LosaEntity.FALL ? 10 : 0.1, 0), target);
        if (f < LosaEntity.FALL) return;
        if (f == LosaEntity.FALL) {
            slab.letOff();
            for (Player p : Jarana.all(level, him)) {
                double d = Math.hypot(p.getX() - mid.x, p.getZ() - mid.z);
                // it comes down on whoever fell off it and stayed there; whoever rode it is shaken, no more
                if (d < LosaEntity.R) him.deadHit(p, fell.contains(p.getId()) ? 0.3F : 0.08F);
            }
            Fx.flash(level, mid.add(0, 1, 0), 8F);
            Fx.chunks(level, mid.add(0, 0.6, 0), 110, 1.1F, 0x2C2438, 2.2);
            Fx.shock(level, mid, 26F, 0x7CF0FF);
            Fx.dust(level, mid, 12, 50);
            boom(level, mid, SoundEvents.GENERIC_EXPLODE, 10, 0.35F, 1.5F);
            PaponNetwork.impact(level, mid, 3, 0x7CF0FF);
            boom(level, mid, SoundEvents.ANVIL_LAND, 8, 0.35F, 0);
            for (int i = 0; i < 20; i++) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, mid.add(Math.cos(i * 0.314) * 8, 0.6, Math.sin(i * 0.314) * 8)).life(70));
            him.crowdRoar(level, 60);
        }
        // his hand is under what he threw: yours to break
        if (f >= LosaEntity.FALL + 10) {
            SpiritGiantEntity it = g;
            Vec3 side = mid.add(slab.right().scale(LosaEntity.R - 2));
            over(level, it);
            it.handTarget(0, new Vec3(side.x, him.deadFloor(), side.z));
            him.gigante().stick(level, it, 0);
        }
    }

    private void over(ServerLevel level, @Nullable SpiritGiantEntity g) {
        clear(level);
        if (g != null) g.heaved();
        him.noPhysics = false;
        him.setFlying(false);
        him.setBossState(BossState.IDLE);
    }

    private static void boom(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch, float shake) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch);
        if (shake > 0) PaponNetwork.shake(level, at, 110, shake, 18);
    }

    /** (client/dev/ArenaBot) */
    @Nullable Vec3 middle() { return slab == null || !slab.isAlive() || slab.falling(0) >= 0 || slab.time(0) < 10 || LosaEntity.coming(slab.time(0))[0] != 0 ? null : slab.position(); }

    /** (client/dev/ArenaBot) The half it is coming down on, as marks; and its edge is an edge. */
    void marks(List<double[]> out, Vec3 you) {
        if (slab == null || !slab.isAlive() || slab.falling(0) >= 0) return;
        float t = slab.time(0), now[] = LosaEntity.coming(t);
        if (t < LosaEntity.UP) return;
        double[] o = slab.on(you.x, you.z);
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
            double r = Math.round(o[0] / 2) * 2 + i * 2, f = Math.round(o[1] / 2) * 2 + j * 2;
            Vec3 p = slab.position().add(slab.right().scale(r)).add(slab.forward().scale(f));
            if (!LosaEntity.solid(r, f, t)) for (int q = 0; q <= 20; q += 5) out.add(new double[]{p.x, p.z, 1.3, q, 20});
            else if (now[0] != 0 && LosaEntity.struck((int) now[0], r, f)) out.add(new double[]{p.x, p.z, 1.3, LosaEntity.TELL * (1 - now[1]), LosaEntity.TELL * now[1]});
        }
    }
}
