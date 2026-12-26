package com.groid.papon.boss;

import com.groid.papon.PaponMod;
import com.groid.papon.fight.Fight;
import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModDamage;
import com.groid.papon.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * His kitchen: phase one's three moves of 2026-12-26 (the user's pick), each asking for something else.
 *
 * <p><b>El Trompo</b> asks you to turn your back on him: a spit of al pastor taller than he is, slammed down in the middle of it all, throwing slabs of meat along the ground
 * ({@link TrompoEntity}) for as long as it stands, while he goes on fighting. Break it, or hit it as its knife glints and the slab goes to him instead.
 *
 * <p><b>¡Orden lista!</b> asks you to remember: the bell on his counter, rung three or four times, high for your left, low for your right, twice for all round him; and then he does exactly
 * that, in that order, as fast as he can. The side lights up as it is rung, never as it is cut.
 *
 * <p><b>Salsa roja, salsa verde</b> asks you to listen: the floor sprayed red and green ({@link SalsaFloor}), a colour shouted, and that colour goes up; three times, each sooner.
 */
final class Cocina {
    /** Ticks: how long before he may do each again. */
    private static final int TROMPO_CD = 760, ORDEN_CD = 420, SALSA_CD = 520;
    /** TROMPO: he is done turning, it hits the ground. */
    static final int LOCK = 18, SLAM = 26;
    /** The cuts of the order: when they land, how far they reach, and how far over the middle (he is looking straight at you: stand still and either gets you). */
    private static final int CUT = 6;
    private static final double REACH = 5.6, OVER = 0.3;
    /** SALSAS: the bottles open and shut. */
    static final int SPRAY = 10, SPRAYED = 34;

    private final PaponBossEntity him;
    /** (The first of each comes early in the fight: they are what is new in it.) */
    private int trompoCd = 300, ordenCd = 140, salsaCd = 220;
    @Nullable private UUID trompo;
    /** The order: 0 your left, 1 your right, 2 all round; how many have been rung, and cut. */
    private int[] order = {};
    private int at;
    @Nullable private BossProp floor;
    private int called, reds;
    /** The last one that rocked him. */
    @Nullable private UUID rocked;

    Cocina(PaponBossEntity him) { this.him = him; }

    // ------------------------------------------------------------------ when

    void tick(ServerLevel level) {
        trompoCd--;
        ordenCd--;
        salsaCd--;
        BossState s = him.getBossState();
        TrompoEntity t = standing(level);
        if (t != null && (s.cutscene() || s == BossState.DEATH || him.isPhaseTwo())) t.over(level);
        if (floor != null && !salsa(s)) {
            floor.discard();
            floor = null;
        }
    }

    void clear(ServerLevel level) {
        TrompoEntity t = standing(level);
        if (t != null) t.discard();
        trompo = null;
        if (floor != null) floor.discard();
        floor = null;
        trompoCd = 300;
        ordenCd = 140;
        salsaCd = 220;
    }

    void options(ServerLevel level, List<BossState> to, LivingEntity target, double d) {
        boolean flat = Math.abs(target.getY() - him.getY()) < 2.5;
        // (one thing to remember at a time: neither of the others with the spit throwing)
        if (standing(level) != null) return;
        if (trompoCd <= 0 && d < 16 && flat) to.add(BossState.TROMPO);
        if (ordenCd <= 0 && d < 7 && flat) to.add(BossState.ORDEN);
        if (salsaCd <= 0 && d < 9 && flat) to.add(BossState.SALSAS);
    }

    /** One of these has been picked. */
    void start(BossState s) {
        switch (s) {
            case TROMPO -> trompoCd = TROMPO_CD;
            case SALSAS -> salsaCd = SALSA_CD;
            case ORDEN -> ordenCd = ORDEN_CD;
            default -> {}
        }
    }

    /** What he is going to serve: three of them, four from 88% of his health down; never the same twice running. */
    private void take() {
        order = new int[him.getHealth() > him.getMaxHealth() * 0.88F ? 3 : 4];
        for (int i = 0, last = -1; i < order.length; i++) {
            int k = him.getRandom().nextInt(last < 0 ? 3 : 2);
            order[i] = last = last < 0 ? k : (last + 1 + k) % 3;
        }
        at = 0;
    }

    static boolean salsa(BossState s) { return s == BossState.SALSAS || s == BossState.SALSA_ROJA || s == BossState.SALSA_VERDE || s == BossState.SALSA_BOIL || s == BossState.SALSAS_FIN; }

    /** @return whether it was one of these. */
    boolean tickState(ServerLevel level, @Nullable LivingEntity target) {
        BossState s = him.getBossState();
        int t = him.ticksInState();
        switch (s) {
            case TROMPO -> trompo(level, target, t);
            case ORDEN, ORDEN_IZQ, ORDEN_DER, ORDEN_TODO, ORDEN_VA -> ring(level, target, s, t);
            case ORDEN_CORTE_IZQ, ORDEN_CORTE_DER, ORDEN_CORTE_TODO -> cut(level, target, s, t);
            case SALSAS -> spray(level, target, t);
            case SALSA_ROJA, SALSA_VERDE -> call(level, target, s, t);
            case SALSA_BOIL -> boil(level, t);
            case ORDEN_FIN, SALSAS_FIN -> { if (t >= s.duration) him.setBossState(BossState.IDLE); }
            default -> { return false; }
        }
        return true;
    }

    private void sound(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(PaponMod.id("boss." + id)), SoundSource.HOSTILE, volume, pitch);
    }

    // ------------------------------------------------------------------ El Trompo

    @Nullable
    private TrompoEntity standing(ServerLevel level) { return trompo != null && level.getEntity(trompo) instanceof TrompoEntity t && t.isAlive() ? t : null; }

    private void trompo(ServerLevel level, @Nullable LivingEntity target, int t) {
        him.getNavigation().stop();
        if (target != null && t < LOCK) him.face(target.position());
        if (t == 2) {
            TrompoEntity old = standing(level);
            if (old != null) old.over(level);
            TrompoEntity e = ModEntities.TROMPO.get().create(level);
            if (e != null) {
                Fight fight = Fight.of(him);
                e.carriedBy(him, fight == null ? 1 : Math.max(1, fight.size()));
                level.addFreshEntity(e);
                trompo = e.getUUID();
            }
        }
        TrompoEntity e = standing(level);
        if (e == null) {
            if (t > 3) him.setBossState(BossState.IDLE);
            return;
        }
        if (t == LOCK) Fx.warnClosing(level, e.spot().add(0, 0.05, 0), 3.6F, Fx.DANGER, SLAM - LOCK);
        if (t == SLAM) {
            Vec3 at = e.spot();
            e.plant();
            Fx.shock(level, at, 4.2F, 0xFFC27A);
            Fx.dust(level, at, 1.8, 10);
            Fx.scorch(level, at, 2.6F, 200);
            Fx.chunks(level, at.add(0, 0.4, 0), 14, 0.28F, 0x7A6A54, 0.5);
            PaponNetwork.shake(level, at, 26, 0.6F, 14);
            sound(level, at, "trompo_slam", 2.2F, 1);
            for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(4, 2.5, 4), him::hittable)) {
                if (Math.hypot(v.getX() - at.x, v.getZ() - at.z) > 3.6 + v.getBbWidth() / 2 || v.getY() > at.y + 2) continue;
                if (him.strike(v, 11F, ModDamage.SPATULA, true)) push(v, at, 0.9, 0.42);
            }
        }
        if (t == SLAM + 4) him.say("trompo", 40);
        if (t >= BossState.TROMPO.duration) him.setBossState(BossState.IDLE);
    }

    /** What it threw has come back at him. */
    void served(ServerLevel level) {
        him.say("trompo_ow", 50);
        Fx.blast(level, him.position().add(0, 1.4, 0), 1.6F);
        Fx.chunks(level, him.position().add(0, 1.4, 0), 14, 0.26F, 0xC44F1F, 0.6);
        sound(level, him.position(), "trompo_hit", 2.0F, 0.8F);
        PaponNetwork.shake(level, him.position(), 20, 0.4F, 10);
        BossState s = him.getBossState();
        if (s.cutscene() || s.intro() || s == BossState.DEATH || him.isPassenger() || s.unstoppable() || s == BossState.GRAB_COMBO || s.qte()) return;
        // (once a spit: after that it only hurts)
        if (java.util.Objects.equals(rocked, trompo)) return;
        rocked = trompo;
        him.setBossState(BossState.STAGGER);
    }

    static void push(LivingEntity e, Vec3 from, double out, double up) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        d = d.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : d.normalize();
        e.setDeltaMovement(d.x * out, up, d.z * out);
        e.hurtMarked = true;
    }

    // ------------------------------------------------------------------ ¡Orden lista!

    private static final BossState[] DINGS = {BossState.ORDEN_IZQ, BossState.ORDEN_DER, BossState.ORDEN_TODO};
    private static final BossState[] CUTS = {BossState.ORDEN_CORTE_IZQ, BossState.ORDEN_CORTE_DER, BossState.ORDEN_CORTE_TODO};

    private void ring(ServerLevel level, @Nullable LivingEntity target, BossState s, int t) {
        him.getNavigation().stop();
        if (target != null) him.face(target.position());
        if (s == BossState.ORDEN) {
            if (t == 1 || order.length == 0) take();
            if (t >= s.duration) him.setBossState(DINGS[order[at = 0]]);
            return;
        }
        if (s == BossState.ORDEN_VA) {
            if (t == 1) him.say("orden", 30);
            if (t >= s.duration) him.setBossState(CUTS[order[at = 0]]);
            return;
        }
        int which = order[Math.min(at, order.length - 1)];
        if (t == 3) {
            sound(level, him.position(), which == 0 ? "bell_high" : which == 1 ? "bell_low" : "bell_twice", 2.4F, 1);
            half(level, which, 0xFFD24A, 9);
        }
        if (t >= s.duration) him.setBossState(++at < order.length ? DINGS[order[at]] : BossState.ORDEN_VA);
    }

    /** The side of him it is, on the ground ({@code which}: as in {@link #order}). */
    private void half(ServerLevel level, int which, int color, int life) {
        BossProp p = BossProp.create(level, BossProp.Kind.HALF, him, him.position()).life(life);
        p.setYRot(him.getYRot());
        p.setVariant(which << 24 | color);
        p.setRadius((float) REACH);
        level.addFreshEntity(p);
    }

    private void cut(ServerLevel level, @Nullable LivingEntity target, BossState s, int t) {
        int which = s == BossState.ORDEN_CORTE_IZQ ? 0 : s == BossState.ORDEN_CORTE_DER ? 1 : 2;
        him.getNavigation().stop();
        if (t <= 1 && target != null) {
            him.face(target.position());
            // after you, if you make for the door
            double d = Math.sqrt(him.distanceToSqr(target));
            if (d > 3) {
                Vec3 to = him.flatTo(target.position()).scale(Math.min(0.85, (d - 2.6) * 0.3));
                him.setDeltaMovement(to.x, 0.05, to.z);
                him.hasImpulse = true;
            }
        }
        if (t == CUT) {
            Vec3 f = Vec3.directionFromRotation(0, him.getYRot()), right = new Vec3(-f.z, 0, f.x), me = him.position();
            half(level, which, 0xFF4A2A, 7);
            Vec3 mid = me.add(f.scale(1.6)).add(right.scale(which == 0 ? 1.4 : which == 1 ? -1.4 : 0));
            Fx.dust(level, mid, 1.6, 5);
            PaponNetwork.shake(level, me, 14, 0.3F, 6);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, him.getBoundingBox().inflate(REACH, 2, REACH), him::hittable)) {
                Vec3 to = e.position().subtract(me);
                if (Math.hypot(to.x, to.z) > REACH + e.getBbWidth() / 2) continue;
                // (his right is your left)
                double side = to.x * right.x + to.z * right.z;
                if (which == 0 ? side < -OVER : which == 1 ? side > OVER : e.getY() - him.groundY(e.position()) > 0.55) continue;
                if (him.strike(e, 9F, ModDamage.SPATULA, false)) push(e, me, 0.28, 0.12);
            }
        }
        if (t >= s.duration) him.setBossState(++at < order.length ? CUTS[order[at]] : BossState.ORDEN_FIN);
    }

    // ------------------------------------------------------------------ Salsa roja, salsa verde

    private void spray(ServerLevel level, @Nullable LivingEntity target, int t) {
        him.getNavigation().stop();
        him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
        if (target != null && t < SPRAY - 2) him.face(target.position());
        if (t == SPRAY - 2) {
            called = 0;
            reds = 0;
            if (floor != null) floor.discard();
            floor = BossProp.create(level, BossProp.Kind.SALSA_FLOOR, him, new Vec3(him.getX(), him.groundY(him.position()), him.getZ())).life(260);
            floor.setYRot(him.getYRot());
            floor.setVariant(him.getRandom().nextInt(8) << 8);
            level.addFreshEntity(floor);
        }
        if (t == SPRAY) sound(level, him.position(), "salsa_spray", 2.0F, 1);
        if (floor != null && t >= SPRAY) floor.setRadius(Mth.clamp((t + 1 - SPRAY) / (float) (SPRAYED - SPRAY) * 2, 0, 1));            // (once round, two bottles: half a turn does it)
        if (t >= BossState.SALSAS.duration) next(level);
    }

    private void next(ServerLevel level) {
        if (floor == null || floor.isRemoved() || called >= SalsaFloor.CALL.length) {
            // (it soaks away)
            if (floor != null) floor.setVariant(floor.delay() & 0xF00 | called << 4 | 3);
            him.setBossState(BossState.SALSAS_FIN);
            return;
        }
        // (never one of them three times)
        boolean red = called == 2 && reds != 1 ? reds == 0 : him.getRandom().nextBoolean();
        if (red) reds++;
        called++;
        floor.setVariant(floor.delay() & 0xF00 | called << 4 | (red ? SalsaFloor.RED : SalsaFloor.GREEN));
        him.setBossState(red ? BossState.SALSA_ROJA : BossState.SALSA_VERDE);
    }

    private void call(ServerLevel level, @Nullable LivingEntity target, BossState s, int t) {
        him.getNavigation().stop();
        if (target != null) him.face(target.position());
        int color = s == BossState.SALSA_ROJA ? SalsaFloor.RED : SalsaFloor.GREEN;
        if (t == 1) {
            him.say(color == SalsaFloor.RED ? "salsa_red" : "salsa_green", 24);
            sound(level, him.position(), "salsa_boil", 1.8F, 0.9F + 0.15F * called);
        }
        if (floor == null) {
            him.setBossState(BossState.SALSAS_FIN);
            return;
        }
        if (t < SalsaFloor.CALL[Mth.clamp(called - 1, 0, 2)]) return;
        // up it goes
        int turn = floor.delay() >> 8;
        Vec3 c = floor.position();
        sound(level, c, "salsa_erupt", 2.6F, 0.95F + 0.08F * called);
        PaponNetwork.shake(level, c, 26, 0.55F, 12);
        for (double[] p : SalsaFloor.spots(color, turn)) {
            Vec3 g = new Vec3(c.x + p[0], 0, c.z + p[1]);
            g = new Vec3(g.x, him.groundY(g), g.z);
            if (Math.abs(g.y - c.y) > 4) continue;
            Fx.chunks(level, g.add(0, 0.6, 0), 3, 0.24F, color == SalsaFloor.RED ? Fx.SALSA : 0x5E9A2C, 0.55);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(SalsaFloor.OUT, 5, SalsaFloor.OUT), him::hittable)) {
            if (!SalsaFloor.in(e.getX() - c.x, e.getZ() - c.z, turn, color) || e.getY() - him.groundY(e.position()) > 3) continue;
            e.invulnerableTime = 0;
            if (him.strike(e, 13F, ModDamage.TEQUILA_FIRE, false)) {
                Mechanics.heat(e, 1, him);
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(v.x * 0.3, 0.85, v.z * 0.3);
                e.hurtMarked = true;
            }
        }
        him.setBossState(BossState.SALSA_BOIL);
    }

    private void boil(ServerLevel level, int t) {
        if (t >= BossState.SALSA_BOIL.duration) next(level);
    }
}
