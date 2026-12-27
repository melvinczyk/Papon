package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModDamage;
import com.groid.papon.registry.ModSounds;
import com.groid.papon.vehicle.CaravanEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Phase two's brawl (2026-12-26, the user: "close combat and car attacks"): three of his own up close and two with the van.
 *   El Aletazo     his wings of fries: round with one, back with the other, and both shut on you
 *   El Rodillazo   the flying knee, the back of his hand for whoever stepped aside, the heel
 *   El Puño        a fist of mash as big as he is: a feint, the punch, and it goes into the sand
 *   El Vanazo      the van by its tail, for a bat: round, down, and down again
 *   El Surf        up on its roof, round you, then through you; the wall has the last word
 * His line settles before every blow and the blow is no wider than it looks: all of it can be walked out of.
 */
final class Bronca {
    // El Aletazo: when each lands, how far the wings reach
    private static final int[] WING = {17, 34, 53};
    private static final double WINGSPAN = 4.2, CLAP = 6.2, CLAP_WIDE = 1.35;
    // El Rodillazo
    private static final int KNEE = 15, KNEE_LAND = 23, BACKHAND = 40, HEEL = 60;
    // El Puño
    private static final int FEINT = 20, PUNCH = 38, PLANT = 62;
    private static final double PUNCH_REACH = 5.6, PUNCH_WIDE = 1.3;
    // El Vanazo: up by HOLD, round from SWEEP to SWEPT, down at each of DOWN
    private static final int HOLD = 20, SWEEP = 40, SWEPT = 49, SET_DOWN = 118;
    private static final int[] DOWN = {74, 102};
    /** From him to its middle, held by its tail; how far its nose reaches. */
    private static final double ARM = 3.9, NOSE = ARM + CaravanEntity.HALF_LENGTH;
    // El Surf
    private static final int HOP = 16, ROUND = 64, SETTLED = 10, RUNS = 3;                      // (four, hot)

    private final PaponBossEntity him;
    private int aletazoCd = 50, rodillazoCd = 90, punoCd = 130, vanazoCd = 200, surfCd = 320;
    /** El Surf: 0 up, 1 round, 2 he picks his line, 3 along it. */
    private int phase, clock, runs;
    private double angle, turnWay = 1;
    private Vec3 way = Vec3.ZERO, from = Vec3.ZERO;
    private boolean holding;
    private final Set<Integer> struck = new HashSet<>();

    Bronca(PaponBossEntity him) { this.him = him; }

    static boolean mine(BossState s) { return s.ordinal() >= BossState.ALETAZO.ordinal() && s.ordinal() <= BossState.SURF.ordinal(); }

    static boolean withVan(BossState s) { return s == BossState.VANAZO || s == BossState.SURF; }

    // ------------------------------------------------------------------ when

    void tick(ServerLevel level) {
        aletazoCd--;
        rodillazoCd--;
        punoCd--;
        vanazoCd--;
        surfCd--;
        if (holding && !withVan(him.getBossState())) putDown(level);
    }

    void options(List<BossState> to, LivingEntity target, double d, @Nullable CaravanEntity van, boolean arena) {
        if (aletazoCd <= 0 && d < 6) to.add(BossState.ALETAZO);
        if (rodillazoCd <= 0 && d > 2.5 && d < 11) to.add(BossState.RODILLAZO);
        if (punoCd <= 0 && d < 7) to.add(BossState.PUNO_PURE);
        if (van == null || !arena) return;
        if (vanazoCd <= 0 && d < 12 && him.distanceTo(van) < 34) to.add(BossState.VANAZO);
        if (surfCd <= 0 && him.distanceTo(van) < 34) to.add(BossState.SURF);
    }

    void start(BossState s) {
        switch (s) {
            case ALETAZO -> aletazoCd = 200;
            case RODILLAZO -> rodillazoCd = 180;
            case PUNO_PURE -> punoCd = 260;
            case VANAZO -> vanazoCd = 760;
            case SURF -> surfCd = 900;
            default -> {}
        }
    }

    void clear(ServerLevel level) {
        if (holding) putDown(level);
        aletazoCd = 40;
        rodillazoCd = 80;
        punoCd = 120;
        vanazoCd = 200;
        surfCd = 320;
    }

    /** The van back on its wheels, wherever it is. */
    private void putDown(ServerLevel level) {
        holding = false;
        CaravanEntity van = him.van(level);
        if (van == null) return;
        van.setTilt(0);
        van.setCarried(false);
        Vec3 c = him.devCentre();
        Vec3 at = c == null ? van.position() : inside(c, van.position(), 3.4);
        van.setPos(at.x, him.groundY(at), at.z);
    }

    boolean tickState(ServerLevel level, @Nullable LivingEntity target) {
        BossState s = him.getBossState();
        if (!mine(s)) return false;
        int t = him.stateTicks();
        if (t == 1) {
            struck.clear();
            phase = clock = runs = 0;
        }
        if (s != BossState.SURF && him.isFlying()) him.setFlying(false);
        him.getNavigation().stop();
        if (s == BossState.ALETAZO && t > WING[2] - 15 && t <= WING[2] || s == BossState.RODILLAZO && (t >= KNEE - 7 && t < KNEE_LAND || t > BACKHAND - 13 && t <= BACKHAND || t > HEEL - 15 && t <= HEEL) || s == BossState.PUNO_PURE && t > PUNCH - 15 && t <= PUNCH) him.face(him.position().add(way.scale(5)));
        switch (s) {
            case ALETAZO -> aletazo(level, target, t);
            case RODILLAZO -> rodillazo(level, target, t);
            case PUNO_PURE -> puno(level, target, t);
            case VANAZO -> vanazo(level, target, t);
            default -> surf(level, target, t);
        }
        return true;
    }

    // ------------------------------------------------------------------ El Aletazo

    private void aletazo(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (target != null && (t < WING[0] - 6 || t > WING[0] + 2 && t < WING[2] - 15)) him.turnToward(target.position(), 11F);
        Vec3 look = look(), foot = foot();
        if (t == 2) him.say("landed" + him.getRandom().nextInt(4), 30);
        for (int i = 0; i < 2; i++) {
            // (a step in before it is marked, never after)
            if (i == 1 && t == WING[0] + 1 && target != null) step(target, look, 0.6);
            if (t == WING[i] - 15) Fx.warnClosing(level, foot, (float) WINGSPAN, Fx.DANGER, 15);
            if (t != WING[i]) continue;
            for (LivingEntity e : near(level, him.position(), WINGSPAN)) if (him.strike(e, 9F, ModDamage.SPATULA, true)) toss(e, away(e).scale(0.75), 0.35);
            sound(level, foot, SoundEvents.ENDER_DRAGON_FLAP, 2.4F, 0.8F + 0.15F * i);
            Fx.dust(level, foot, WINGSPAN * 0.7, 14);
            for (int k = 0; k < 10; k++) Fx.flake(level, foot.add(0, 1.2, 0), new Vec3(Math.cos(k * 0.63) * 0.5, 0.12, Math.sin(k * 0.63) * 0.5), 0.5F, 0xF0B93A);
        }
        if (t == WING[2] - 15) way = look;
        if (t > WING[2] - 15) look = way;
        if (t == WING[2] - 15) Fx.warnLine(level, foot.add(look.scale(0.6)), foot.add(look.scale(CLAP)), (float) CLAP_WIDE * 2, Fx.DANGER, 15);
        if (t == WING[2]) {
            for (LivingEntity e : near(level, him.position(), CLAP)) if (inLine(e, look, CLAP, CLAP_WIDE) && him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, look.scale(1.0), 0.4);
            Vec3 at = foot.add(look.scale(2.6)).add(0, 1.2, 0);
            sound(level, at, SoundEvents.ENDER_DRAGON_FLAP, 3, 0.6F);
            Fx.flash(level, at, 1.4F);
            PaponNetwork.shake(level, at, 18, 0.45F, 10);
            // and what the clap shakes out of them
            for (int k = -2; k <= 2; k++) {
                Vec3 dir = look.yRot(k * 0.36F), s = him.position().add(dir.scale(1.6)).add(0, 0.8, 0);
                level.addFreshEntity(BossProp.create(level, BossProp.Kind.FRY, him, s).fry(dir, 0.75, 12).life(46));
                Fx.warnLine(level, foot.add(dir.scale(2)), foot.add(dir.scale(12)), 0.5F, 0xFFD66A, 12);
            }
        }
        if (t >= BossState.ALETAZO.duration - 8) over();
    }

    // ------------------------------------------------------------------ El Rodillazo

    private void rodillazo(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 foot = foot();
        if (target != null && t < KNEE - 7) him.turnToward(target.position(), 16F);
        if (t == KNEE - 7) {
            way = look();
            double d = target == null ? 5 : Math.hypot(target.getX() - him.getX(), target.getZ() - him.getZ());
            angle = Mth.clamp(d - 0.9, 2.5, 11);               // (up to you, not into you)
            Fx.warnLine(level, foot, foot.add(way.scale(angle + 1.4)), 1.9F, Fx.DANGER, 7);
        }
        if (t >= KNEE && t < KNEE_LAND) {
            double v = angle / (KNEE_LAND - KNEE);
            Vec3 c = him.devCentre(), next = him.position().add(way.scale(v));
            if (c != null && Coliseum.offset(next.x - c.x, next.z - c.z) > -1.5) v = 0;
            him.setDeltaMovement(way.x * v, t < KNEE + 3 ? 0.16 : -0.12, way.z * v);
            for (LivingEntity e : near(level, him.position(), 1.25)) {
                if (!struck.add(e.getId()) || !him.strike(e, 11F, ModDamage.BELLY_FLOP, true)) continue;
                toss(e, way.scale(0.5), 0.45);
                Fx.hit(level, e.position().add(0, 1.2, 0), 1.2F, Fx.WHITE);
            }
            if (t == KNEE) sound(level, foot, SoundEvents.PLAYER_ATTACK_SWEEP, 2.2F, 0.6F);
            Fx.dust(level, foot, 0.5, 3);
        }
        if (t == KNEE_LAND) {
            him.setDeltaMovement(way.scale(0.1));
            Fx.land(level, foot, 2);
        }
        // past you? the back of his hand is not
        if (target != null && t >= KNEE_LAND && t < BACKHAND - 13) him.turnToward(target.position(), 45F);
        if (t == BACKHAND - 13) way = look();
        if (t == BACKHAND - 13) Fx.warnClosing(level, foot.add(way.scale(1.6)), 1.9F, Fx.DANGER, 13);
        if (t == BACKHAND) {
            for (LivingEntity e : him.inCone(level, him.position().add(0, 1, 0), way, 3.2, 55)) if (him.strike(e, 9F, ModDamage.SPATULA, false)) toss(e, way.scale(0.35), 0.2);
            sound(level, foot, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.7F);
        }
        if (target != null && t > BACKHAND + 2 && t < HEEL - 15) him.turnToward(target.position(), 12F);
        if (t == HEEL - 15) {
            way = look();
            Fx.warnClosing(level, foot.add(way.scale(2.2)), 1.8F, Fx.DANGER, 15);
        }
        if (t == HEEL) {
            Vec3 at = foot.add(way.scale(2.2));
            for (LivingEntity e : near(level, at, 1.8)) if (him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, way.scale(0.5), 0.3);
            Fx.land(level, at, 3);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.4F, 1.2F);
            PaponNetwork.shake(level, at, 18, 0.6F, 12);
            him.mashRing(level, at, 0.42);
        }
        if (t >= BossState.RODILLAZO.duration - 7) over();
    }

    // ------------------------------------------------------------------ El Puño de Puré

    private void puno(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 foot = foot();
        if (target != null && (t < FEINT || t > FEINT + 2 && t < PUNCH - 15)) him.turnToward(target.position(), 9F);
        if (t < FEINT && t % 4 == 1) {
            sound(level, foot, SoundEvents.SLIME_SQUISH, 1.6F, 0.6F + t * 0.02F);
            Fx.chunks(level, him.position().add(0, 1.8, 0).add(look().yRot(-1.6F).scale(1.1)), 3, 0.25F, 0xF2E2B0, 0.2);
        }
        // the shoulder goes, and nothing comes
        if (t == FEINT) sound(level, foot, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.6F);
        if (t == PUNCH - 15) {
            way = look();
            Fx.warnLine(level, foot.add(way.scale(0.5)), foot.add(way.scale(PUNCH_REACH)), (float) PUNCH_WIDE * 2, Fx.DANGER, 15);
        }
        if (t == PUNCH - 2 && target != null) step(target, way, 0.7);
        if (t == PUNCH) {
            for (LivingEntity e : near(level, him.position(), PUNCH_REACH)) if (inLine(e, way, PUNCH_REACH, PUNCH_WIDE) && him.strike(e, 16F, ModDamage.BELLY_FLOP, true)) toss(e, way.scale(1.3), 0.45);
            Vec3 at = foot.add(way.scale(3.4)).add(0, 1.1, 0);
            Fx.flash(level, at, 1.6F);
            Fx.chunks(level, at, 26, 0.45F, 0xF2E2B0, 0.8);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.8F, 1.3F);
            sound(level, at, SoundEvents.SLIME_SQUISH, 2.4F, 0.5F);
            PaponNetwork.shake(level, at, 22, 0.7F, 12);
            // the wind of it goes on without him
            for (int i = 0; i < 3; i++) lump(level, foot.add(way.scale(7.6 + 2.7 * i)), 12 + 4 * i);
        }
        if (target != null && t > PUNCH + 8 && t < PLANT - 8) him.turnToward(target.position(), 12F);
        if (t == PLANT - 13) Fx.warnClosing(level, foot, 2.7F, Fx.DANGER, 13);
        if (t == PLANT) {
            for (LivingEntity e : near(level, him.position(), 2.7)) if (him.strike(e, 12F, ModDamage.BELLY_FLOP, true)) toss(e, away(e).scale(0.7), 0.5);
            Fx.land(level, foot, 3.4F);
            Fx.chunks(level, foot.add(0, 0.4, 0), 30, 0.5F, 0xF2E2B0, 0.9);
            sound(level, foot, SoundEvents.GENERIC_EXPLODE, 2, 0.8F);
            PaponNetwork.shake(level, foot, 24, 0.8F, 14);
            PaponNetwork.impact(level, foot, 1.5F, 0xF2E2B0);
            // up through the sand all round, a gap between each
            double a0 = him.getRandom().nextDouble() * Math.PI;
            for (int ring = 0; ring < 2; ring++) for (int k = 0; k < 6; k++) {
                double a = a0 + Math.PI * (k + 0.5 * ring) / 3;
                lump(level, foot.add(Math.cos(a) * (4.8 + 3.4 * ring), 0, Math.sin(a) * (4.8 + 3.4 * ring)), 14 + 7 * ring);
            }
        }
        if (t >= BossState.PUNO_PURE.duration - 7) over();
    }

    private void lump(ServerLevel level, Vec3 at, int in) { if (him.onSand(at, 0.8)) him.jarana().burst(level, at, in, 1.35, him.hot() ? 0.18F : 0.15F, Jarana.MASH); }

    // ------------------------------------------------------------------ El Vanazo

    private void vanazo(ServerLevel level, @Nullable LivingEntity target, int t) {
        CaravanEntity van = him.van(level);
        if (van == null || van.isVehicle() && van.getControllingPassenger() != him) {
            holding = false;
            over();
            return;
        }
        him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
        if (t == 1) {
            from = van.position();
            van.setCarried(true);
            holding = true;
            angle = van.getYRot();
            him.say("catch", 40);
            sound(level, from, SoundEvents.IRON_GOLEM_REPAIR, 2, 0.5F);
        }
        boolean turns = t < SWEEP - 10 || t > SWEPT + 2 && t < DOWN[0] - 16 || t > DOWN[0] + 5 && t < DOWN[1] - 16;
        if (target != null && turns) him.turnToward(target.position(), t > DOWN[0] ? 9F : 7F);
        Vec3 foot = foot();
        float yaw = him.getYRot();
        if (t < SET_DOWN) {
            double[] h = hold(t);
            Vec3 dir = Vec3.directionFromRotation(0, yaw + (float) h[0]);
            double e = Math.toRadians(h[1]);
            Vec3 mid = him.position().add(0, 1.25, 0).add(dir.scale(ARM * Math.cos(e))).add(0, ARM * Math.sin(e), 0);
            float turn = yaw + (float) h[0];
            double k = Mth.clamp(t / (double) (HOLD - 4), 0, 1);
            k = k * k * (3 - 2 * k);
            Vec3 at = from.add(0, 4 * k * (1 - k), 0).lerp(mid.add(0, -1, 0), k);
            van.setPos(at.x, at.y, at.z);
            van.setYRot(t < HOLD ? Mth.rotLerp((float) k, (float) angle, turn) : turn);
            van.setTilt((float) (h[1] * k));
            van.setDeltaMovement(Vec3.ZERO);
        } else if (holding) {
            putDown(level);
            sound(level, van.position(), ModSounds.CARAVAN_CRASH.get(), 1.6F, 1.1F);
            Fx.dust(level, van.position(), 2, 10);
        }
        // round: everything in front of him and to both sides, out to its bumper
        if (t == SWEEP - 24) Fx.warnClosing(level, foot, (float) NOSE, Fx.DANGER, 24);
        if (t == SWEEP - 2) sound(level, foot, SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.35F);
        if (t >= SWEEP && t <= SWEPT) {
            double now = hold(t)[0], was = hold(t - 1)[0];
            for (LivingEntity e : near(level, him.position(), NOSE)) {
                double a = Mth.wrapDegrees(yawTo(e) - yaw);
                if (a > was + 8 || a < now - 8 || !struck.add(e.getId())) continue;
                if (!him.strike(e, 13F, ModDamage.CARAVAN, true)) continue;
                toss(e, Vec3.directionFromRotation(0, yaw + (float) now - 90).scale(1.3), 0.5);
                sound(level, e.position(), ModSounds.CARAVAN_HIT.get(), 2, 0.9F);
            }
            Fx.dust(level, van.position(), 1.6, 4);
        }
        if (t == SWEPT + 1) him.crowdReact(level, CrowdMood.ROAR, 50);
        for (int i = 0; i < DOWN.length; i++) {
            Vec3 look = look();
            if (t == DOWN[i] - 16) {
                way = look;
                Fx.warnLine(level, foot.add(look), foot.add(look.scale(NOSE + 0.4)), 3.4F, Fx.DANGER, 16);
                sound(level, foot, SoundEvents.RAVAGER_ROAR, 1.6F, 1.3F);
            }
            if (t != DOWN[i]) continue;
            for (LivingEntity e : near(level, him.position(), NOSE + 0.4)) {
                if (!inLine(e, way, NOSE + 0.4, 1.5) || !him.strike(e, 15F, ModDamage.CARAVAN, true)) continue;
                toss(e, new Vec3(-way.z, 0, way.x).scale(Math.signum(side(e, way)) * -0.8), 0.45);
            }
            Vec3 nose = foot.add(way.scale(NOSE - 1.6));
            Fx.land(level, nose, 4.5F);
            Fx.chunks(level, nose.add(0, 0.4, 0), 26, 0.6F, 0xD9C08A, 1.0);
            Fx.smoke(level, nose.add(0, 1, 0), 5, 0.8, 1.2F, 0x5A5450);
            sound(level, nose, ModSounds.CARAVAN_CRASH.get(), 3, i == 0 ? 0.75F : 0.65F);
            sound(level, nose, SoundEvents.GENERIC_EXPLODE, 2.2F, 0.7F);
            PaponNetwork.shake(level, nose, 34, 0.95F, 18);
            him.mashRing(level, nose, 0.45);
            // the second one splits the sand on past its nose
            if (i == 1) for (int k = 0; k < 4; k++) lump(level, foot.add(way.scale(NOSE + 2 + 2.6 * k)), 12 + 4 * k);
        }
        if (t >= BossState.VANAZO.duration) over();
    }

    /** Where it is in his hands: degrees round from his front (+ his right), degrees up. (tools/gen_boss_anims.b_vanazo has his arms on the same ticks.) */
    private static double[] hold(int t) {
        double[][] k = {{0, 104, 14}, {SWEEP - 12, 104, 14}, {SWEEP - 1, 122, 10}, {SWEPT, -112, 8}, {SWEPT + 5, -122, 12}, {DOWN[0] - 13, 0, 96}, {DOWN[0] - 5, 0, 112}, {DOWN[0], 0, -2}, {DOWN[0] + 7, 0, -2},
                {DOWN[1] - 13, 0, 98}, {DOWN[1] - 5, 0, 114}, {DOWN[1], 0, -2}, {SET_DOWN, 0, -2}};
        for (int i = 1; i < k.length; i++) {
            if (t > k[i][0]) continue;
            double u = Mth.clamp((t - k[i - 1][0]) / (k[i][0] - k[i - 1][0]), 0, 1);
            // (a blow gathers speed; the rest eases)
            boolean blow = k[i][0] == SWEPT || k[i][0] == DOWN[0] || k[i][0] == DOWN[1];
            u = blow ? k[i][0] == SWEPT ? u : u * u : u * u * (3 - 2 * u);
            return new double[]{Mth.lerp(u, k[i - 1][1], k[i][1]), Mth.lerp(u, k[i - 1][2], k[i][2])};
        }
        return new double[]{0, -2};
    }

    // ------------------------------------------------------------------ El Surf

    private void surf(ServerLevel level, @Nullable LivingEntity target, int t) {
        CaravanEntity van = him.van(level);
        Vec3 c = him.devCentre();
        if (van == null || c == null || target == null || van.isVehicle() && van.getControllingPassenger() != him) {
            him.setFlying(him.isRisen());
            over();
            return;
        }
        clock++;
        if (phase == 0) {
            // up onto its roof, wherever it is
            if (clock == 1) {
                from = him.position();
                van.setCarried(true);
                holding = true;
                him.setFlying(true);
                him.say("keys", 40);
            }
            double k = clock / (double) HOP;
            Vec3 to = van.position().add(0, CaravanEntity.ROOF, 0), at = from.lerp(to, k).add(0, 5 * k * (1 - k) * 2, 0);
            him.setDeltaMovement(at.subtract(him.position()));
            him.face(van.position());
            if (clock < HOP) return;
            him.setDeltaMovement(Vec3.ZERO);
            him.startRiding(van, true);
            van.honk();
            sound(level, to, ModSounds.CARAVAN_HIT.get(), 1.6F, 0.7F);
            him.crowdReact(level, CrowdMood.CHEER, 60);
            Vec3 o = van.position().subtract(target.position());
            angle = Math.atan2(o.z, o.x);
            turnWay = him.getRandom().nextBoolean() ? 1 : -1;
            next(1);
            return;
        }
        if (him.getVehicle() != van) {
            him.setFlying(him.isRisen());
            over();
            return;
        }
        Vec3 at = van.position();
        if (phase == 1) {
            // round you, nose in, tail out, and something off the roof every so often
            double r = Math.hypot(at.x - target.getX(), at.z - target.getZ()), want = Mth.lerp(Math.min(1, clock / 30.0), r, 10.5);
            double v = Math.min(0.62, 0.12 + clock * 0.03);
            angle = Math.atan2(at.z - target.getZ(), at.x - target.getX()) + turnWay * v / Math.max(6, r);
            Vec3 to = inside(c, target.position().add(Math.cos(angle) * want, 0, Math.sin(angle) * want), 3.4);
            Vec3 d = to.subtract(at).multiply(1, 0, 1);
            if (d.length() > v) d = d.normalize().scale(v);
            drive(van, at.add(d), c.y);
            if (d.lengthSqr() > 0.01) turn(van, yaw(d) + (float) turnWay * 22, 12);
            if (clock % 5 == 0) Fx.smoke(level, van.local(0.9, 0.2, -1.9), 2, 0.3, 0.9F, 0xC8C4BE);
            if (clock % 24 == 6) sound(level, at, ModSounds.CARAVAN_SCREECH.get(), 1.4F, 1);
            if (clock > 14 && clock % 11 == 0) {
                Vec3 s = him.position().add(0, 1.8, 0), aim = him.predict(target, 14).add((him.getRandom().nextDouble() - 0.5) * 2, 0, (him.getRandom().nextDouble() - 0.5) * 2);
                double g = 0.06;
                int fly = 20;
                level.addFreshEntity(BossProp.create(level, BossProp.Kind.PRODUCE, him, s).velocity(new Vec3((aim.x - s.x) / fly, (aim.y + 0.3 - s.y + 0.5 * g * fly * fly) / fly, (aim.z - s.z) / fly)).life(fly + 20));
                sound(level, s, SoundEvents.SNOWBALL_THROW, 1.4F, 0.6F);
            }
            if (clock >= ROUND) next(2);
            return;
        }
        if (phase == 2) {
            int len = Math.max(18, 26 - 3 * runs);
            if (clock == 1) {
                van.burnout(len);
                if (runs == 0) him.say("brick", 40);
            }
            drive(van, at, c.y);
            if (clock <= len - SETTLED) turn(van, yaw(target.position().subtract(at)), 13);
            if (clock == len - SETTLED) {
                way = van.forward();
                Fx.warnLine(level, at.add(way.scale(3)), at.add(way.scale(Math.max(4, wall(at, way, c)))), 3.0F, Fx.DANGER, SETTLED + 4);
                van.honk();
            }
            if (clock >= len) {
                struck.clear();
                next(3);
            }
            return;
        }
        // along it
        double v = Math.min(1.15, 0.42 + clock * 0.08);
        drive(van, at.add(way.scale(v)), c.y);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, van.getBoundingBox().inflate(3, 1, 3), him::hittable)) {
            Vec3 rel = e.position().subtract(at);
            if (Math.abs(rel.x * way.z - rel.z * way.x) > CaravanEntity.HALF_WIDTH + 0.15 + e.getBbWidth() / 2 || Math.abs(rel.dot(way)) > CaravanEntity.HALF_LENGTH + 0.4 || rel.y > 1.9 || !struck.add(e.getId())) continue;
            if (!him.strike(e, 15F, ModDamage.CARAVAN, true)) continue;
            double s = Math.signum(rel.x * way.z - rel.z * way.x);
            toss(e, way.scale(0.7).add(new Vec3(way.z, 0, -way.x).scale(0.6 * (s == 0 ? 1 : s))), 0.6);
            sound(level, e.position(), ModSounds.CARAVAN_HIT.get(), 2.4F, 0.9F);
            PaponNetwork.shake(level, e.position(), 16, 0.7F, 14);
        }
        // what falls off the back of it
        if (runs > 0 && clock % 5 == 0) lump(level, new Vec3(at.x, c.y, at.z).subtract(way.scale(3)), 18);
        if (wall(at, way, c) > CaravanEntity.HALF_LENGTH + 0.4 && clock < 60) return;
        Vec3 nose = van.local(0, 0.9, CaravanEntity.HALF_LENGTH);
        boolean last = ++runs >= (him.hot() ? RUNS + 1 : RUNS);
        Fx.hit(level, nose, 1.8F, Fx.WHITE);
        Fx.chunks(level, nose, 18, 0.5F, 0xC9B07C, 0.9);
        sound(level, nose, ModSounds.CARAVAN_CRASH.get(), last ? 3 : 1.8F, last ? 0.7F : 1.1F);
        PaponNetwork.shake(level, nose, 36, last ? 1 : 0.5F, last ? 18 : 10);
        if (!last) {
            next(2);
            return;
        }
        // the van stops, and he does not
        Fx.smoke(level, nose, 8, 0.6, 1.4F, 0x5A5450);
        him.crowdReact(level, CrowdMood.GASP, 50);
        Vec3 off = inside(c, at.subtract(way.scale(4.2)), 2);
        him.stopRiding();
        putDown(level);
        him.setFlying(false);
        him.moveTo(off.x, c.y + 1.2, off.z, him.getYRot(), 0);
        him.dizzy();
    }

    private void next(int p) {
        phase = p;
        clock = 0;
    }

    private static void drive(CaravanEntity van, Vec3 to, double y) {
        van.setPos(to.x, y, to.z);
        van.setDeltaMovement(Vec3.ZERO);
    }

    private static void turn(CaravanEntity van, float yaw, float most) { van.setYRot(van.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - van.getYRot()), -most, most)); }

    // ------------------------------------------------------------------ what they share

    private void over() { him.setBossState(BossState.IDLE); }

    private Vec3 look() { return Vec3.directionFromRotation(0, him.getYRot()); }

    private Vec3 foot() { return new Vec3(him.getX(), him.groundY(him.position()), him.getZ()); }

    /** Toward them by a part of what is between, stopping a blade's length off. */
    private void step(LivingEntity target, Vec3 look, double most) {
        double d = Math.hypot(target.getX() - him.getX(), target.getZ() - him.getZ());
        him.setDeltaMovement(look.scale(Mth.clamp((d - 2.4) * 0.25, 0, most)).add(0, him.getDeltaMovement().y, 0));
    }

    private static float yaw(Vec3 d) { return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90; }

    private float yawTo(LivingEntity e) { return yaw(e.position().subtract(him.position())); }

    private double side(LivingEntity e, Vec3 way) {
        Vec3 r = e.position().subtract(him.position());
        return r.x * way.z - r.z * way.x;
    }

    private boolean inLine(LivingEntity e, Vec3 way, double far, double half) {
        double on = e.position().subtract(him.position()).multiply(1, 0, 1).dot(way);
        return on > -0.4 && on < far + e.getBbWidth() / 2 && Math.abs(side(e, way)) < half + e.getBbWidth() / 2;
    }

    private Vec3 away(LivingEntity e) {
        Vec3 o = e.position().subtract(him.position()).multiply(1, 0, 1);
        return o.lengthSqr() < 1e-4 ? look() : o.normalize();
    }

    private List<LivingEntity> near(ServerLevel level, Vec3 at, double r) {
        List<LivingEntity> out = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 1, 4, r + 1), him::hittable);
        out.removeIf(e -> Math.hypot(e.getX() - at.x, e.getZ() - at.z) > r + e.getBbWidth() / 2);
        return out;
    }

    private static void toss(LivingEntity e, Vec3 way, double up) {
        e.setDeltaMovement(way.x, up, way.z);
        e.hurtMarked = true;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float volume, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, volume, pitch); }

    static Vec3 inside(Vec3 c, Vec3 at, double r) {
        double x = at.x - c.x, z = at.z - c.z;
        for (int i = 0; i < 60 && Coliseum.offset(x, z) > -r; i++) {
            x *= 0.97;
            z *= 0.97;
        }
        return new Vec3(c.x + x, c.y, c.z + z);
    }

    /** How far it is to the kerb that way. */
    static double wall(Vec3 at, Vec3 way, Vec3 c) {
        for (double d = 0; d < 60; d += 0.5) if (Coliseum.offset(at.x + way.x * d - c.x, at.z + way.z * d - c.z) > -1) return d;
        return 60;
    }

    /** (client/dev/ArenaBot) where a blow of these is about to land: circles of x, z, radius, ticks left, ticks seen. */
    void marks(List<double[]> out) {
        BossState s = him.getBossState();
        int t = him.stateTicks();
        double x = him.getX(), z = him.getZ();
        Vec3 look = look(), at = him.position();
        if (s == BossState.ALETAZO) {
            for (int i = 0; i < 2; i++) if (t >= WING[i] - 15 && t <= WING[i]) out.add(new double[]{x, z, WINGSPAN, WING[i] - t, t - WING[i] + 15});
            if (t >= WING[2] - 15 && t <= WING[2]) Jarana.line(out, at, at.add(way.scale(CLAP)), CLAP_WIDE, WING[2] - t, t - WING[2] + 15);
        }
        if (s == BossState.RODILLAZO) {
            if (t >= KNEE - 7 && t < KNEE_LAND) for (int i = 0; i < 8; i++) if (KNEE + i >= t) {
                Vec3 p = at.add(way.scale(angle * (i + 1 - Math.max(0, t - KNEE)) / 8));
                out.add(new double[]{p.x, p.z, 1.3, KNEE + i - t, t - KNEE + 7});
            }
            if (t >= BACKHAND - 13 && t <= BACKHAND) out.add(new double[]{x + way.x * 1.7, z + way.z * 1.7, 1.9, BACKHAND - t, t - BACKHAND + 13});
            if (t >= HEEL - 15 && t <= HEEL) out.add(new double[]{x + way.x * 2.2, z + way.z * 2.2, 1.8, HEEL - t, t - HEEL + 15});
        }
        if (s == BossState.PUNO_PURE) {
            if (t >= PUNCH - 15 && t <= PUNCH) Jarana.line(out, at, at.add(way.scale(PUNCH_REACH)), PUNCH_WIDE, PUNCH - t, t - PUNCH + 15);
            if (t >= PLANT - 13 && t <= PLANT) out.add(new double[]{x, z, 2.7, PLANT - t, t - PLANT + 13});
        }
        if (s == BossState.VANAZO) {
            if (t >= SWEEP - 24 && t <= SWEPT) for (int i = Math.max(0, t - SWEEP); i <= SWEPT - SWEEP; i += 3) out.add(new double[]{x, z, NOSE, SWEEP + i - t, t - SWEEP + 24});
            for (int d : DOWN) if (t >= d - 16 && t <= d) Jarana.line(out, at.add(way), at.add(way.scale(NOSE + 0.4)), 1.5, d - t, t - d + 16);
        }
    }

    /** ...and the van coming (Ruedo.chaser). */
    @Nullable
    double[] chaser() {
        if (him.getBossState() != BossState.SURF || !(him.level() instanceof ServerLevel l) || him.van(l) == null) return null;
        Vec3 at = him.van(l).position();
        int len = Math.max(18, 26 - 3 * runs);
        if (phase == 3 || phase == 2 && clock >= len - SETTLED + 5) return new double[]{at.x, at.z, way.x, way.z, 0.9, 1.6, 0, phase == 3 ? 0 : len - clock};
        return null;
    }
}
