package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModDamage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * His ring: phase two's six moves of 2026-12-26 (the user's pick), two of them the coliseum's and four his own.
 *
 * <p><b>La Corrida</b>: a gate bursts and a potato of a bull comes out of it, four runs at you, each along a line it settles before it goes. Into the wall, and it stands there seeing stars; into HIM (he
 * is right there, with a cape), and he is the one who pays.
 * <p><b>El Molcajete</b>: the bowl is a mortar. The tejolote comes down on you, and then grinds after you, faster than you run and slow to turn: cut back across it. Three times, and a last blow.
 * <p><b>La Lluvia de Sal</b>: the shaker over his head again. Pillars of rock salt come down round the sand; then the light of all of it goes across: be behind one.
 * <p><b>Las Banderillas</b>: seven fries like spears, each where you were; they stand there, and then go off in the order they fell.
 * <p><b>El Remolino</b>: he spins himself into a wind that drags at you and comes after you; and when it stops he does not know where he is.
 * <p><b>El Rallador</b>: a grater as big as he is: across, back across, and down, and what it takes off the floor comes at you along it.
 */
final class Ruedo {
    private static final int CORRIDA_CD = 700, MOLCAJETE_CD = 640, SAL_CD = 560, BANDERILLAS_CD = 380, REMOLINO_CD = 460, RALLADOR_CD = 260;
    /** CORRIDA: the bull is out; how long it paws before each run, its line settled this long before it goes; its runs. */
    static final int GATE = 34, PAW = 26, SETTLED = 13, RUNS = 4;
    /** MOLCAJETE: it lands; each grind; up in the air over you between two; its spot is marked this long before it lands; standing there before it moves; how wide its foot is. */
    static final int FIRST = 34, GRIND = 58, LIFT = 30, MARKED = 22, SPIN_UP = 14;
    static final double FOOT = 3.0;
    /** ...and how tall it is (PropRenderer: PESTLE). */
    static final double TOP = 16.2;
    /** LLUVIA_SAL: the pillars start coming, one so often, so many; the light. */
    static final int SALT_FROM = 12, SALT_EACH = 5, SALTS = 6, SALT_FALL = 18, LIGHT = 96;
    /** BANDERILLAS: the first is thrown, one so often; how long each is in the air; the first goes off, one so often. */
    static final int DART_FROM = 14, DART_EACH = 8, DARTS = 7, DART_FALL = 16, BURST_FROM = 88, BURST_EACH = 8;
    /** REMOLINO: he is up to speed; he is not any more. */
    static final int WIND_FROM = 20, WIND_TO = 104;
    /** RALLADOR: across, back, down. */
    static final int[] GRATE = {15, 29, 48};

    private final PaponBossEntity him;
    private int corridaCd = 160, molcajeteCd = 320, salCd = 120, banderillasCd = 60, remolinoCd = 340, ralladorCd = 40;
    @Nullable private UUID bull, pestle, shaker;
    private final List<UUID> standing = new ArrayList<>();
    private final List<Vec3> spots = new ArrayList<>();
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();
    private int phase, clock, runs, caught;
    private Vec3 way = Vec3.ZERO;

    Ruedo(PaponBossEntity him) { this.him = him; }

    static boolean mine(BossState s) { return s.ordinal() >= BossState.CORRIDA.ordinal() && s.ordinal() <= BossState.RALLADOR.ordinal(); }

    // ------------------------------------------------------------------ when

    void tick(ServerLevel level) {
        corridaCd--;
        molcajeteCd--;
        salCd--;
        banderillasCd--;
        remolinoCd--;
        ralladorCd--;
        if (!mine(him.getBossState()) && (bull != null || pestle != null || shaker != null || !standing.isEmpty())) sweep(level);
    }

    void options(List<BossState> to, double d, boolean arena) {
        if (arena && corridaCd <= 0) to.add(BossState.CORRIDA);
        if (arena && molcajeteCd <= 0) to.add(BossState.MOLCAJETE);
        if (arena && salCd <= 0) to.add(BossState.LLUVIA_SAL);
        if (banderillasCd <= 0 && d < 24) to.add(BossState.BANDERILLAS);
        if (remolinoCd <= 0 && d < 18) to.add(BossState.REMOLINO);
        if (ralladorCd <= 0 && d < 7) to.add(BossState.RALLADOR);
    }

    void start(BossState s) {
        switch (s) {
            case CORRIDA -> corridaCd = CORRIDA_CD;
            case MOLCAJETE -> molcajeteCd = MOLCAJETE_CD;
            case LLUVIA_SAL -> salCd = SAL_CD;
            case BANDERILLAS -> banderillasCd = BANDERILLAS_CD;
            case REMOLINO -> remolinoCd = REMOLINO_CD;
            case RALLADOR -> ralladorCd = RALLADOR_CD;
            default -> {}
        }
    }

    void clear(ServerLevel level) {
        sweep(level);
        corridaCd = 160;
        molcajeteCd = 320;
        salCd = 120;
        banderillasCd = 60;
        remolinoCd = 340;
        ralladorCd = 40;
    }

    /** Whatever of these is still standing about goes to pieces. */
    private void sweep(ServerLevel level) {
        for (UUID id : new UUID[]{bull, pestle, shaker}) if (prop(level, id) != null) prop(level, id).discard();
        bull = pestle = shaker = null;
        for (UUID id : standing) {
            BossProp p = prop(level, id);
            if (p == null) continue;
            Fx.chunks(level, p.position().add(0, 1, 0), 10, 0.3F, p.kind() == BossProp.Kind.SALT_PILLAR ? 0xE8ECF2 : 0xF0C050, 0.5);
            p.discard();
        }
        standing.clear();
        spots.clear();
        struck.clear();
    }

    boolean tickState(ServerLevel level, @Nullable LivingEntity target) {
        BossState s = him.getBossState();
        if (!mine(s)) return false;
        int t = him.stateTicks();
        if (t == 1) {
            sweep(level);
            phase = clock = runs = caught = rounds = 0;
        }
        switch (s) {
            case CORRIDA -> corrida(level, target, t);
            case MOLCAJETE -> molcajete(level, target, t);
            case LLUVIA_SAL -> sal(level, target, t);
            case BANDERILLAS -> banderillas(level, target, t);
            case REMOLINO -> remolino(level, target, t);
            default -> rallador(level, target, t);
        }
        return true;
    }

    // ------------------------------------------------------------------ La Corrida

    private void corrida(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        if (c == null || target == null) {
            over();
            return;
        }
        // he plays the matador: round you, side on, the cape out, never far
        him.getNavigation().stop();
        him.turnToward(target.position(), 9F);
        Vec3 to = target.position().subtract(him.position()).multiply(1, 0, 1);
        double d = to.length();
        Vec3 on = d < 1e-3 ? Vec3.ZERO : to.normalize();
        Vec3 walk = on.scale(d > 8 ? 0.16 : d < 5 ? -0.12 : 0).add(new Vec3(-on.z, 0, on.x).scale(0.07));
        Vec3 next = him.position().add(walk.scale(8));
        if (Coliseum.offset(next.x - c.x, next.z - c.z) > -3) walk = c.subtract(him.position()).multiply(1, 0, 1).normalize().scale(0.1);
        // off its line once he can see it: a step and a half, so he is caught only with the two of you well in a row
        BossProp it = prop(level, bull);
        if (it != null && (phase == 0 && clock >= paw() - SETTLED || phase == 1)) {
            Vec3 rel = him.position().subtract(it.position()).multiply(1, 0, 1);
            double side = rel.x * way.z - rel.z * way.x;
            if (rel.dot(way) > 0 && Math.abs(side) < 3) walk = new Vec3(way.z, 0, -way.x).scale(side >= 0 ? 0.1 : -0.1);
        }
        him.setDeltaMovement(walk.x, him.getDeltaMovement().y, walk.z);
        if (t == 4) him.say("catch", 40);
        if (t == 6) him.crowdReact(level, CrowdMood.ROAR, 70);
        // and he is not only holding the cape: a fry at you, off his other hand, when it is not already coming
        if (t > GATE + 30 && t % (him.hot() ? 26 : 38) == 0) {
            Vec3 s = him.position().add(0, 1.3, 0), aim = him.predict(target, 14), dir = aim.add(0, 0.9, 0).subtract(s);
            level.addFreshEntity(BossProp.create(level, BossProp.Kind.FRY, him, s).fry(dir.normalize(), 1.1, 14).life(60));
            Vec3 g = dir.multiply(1, 0, 1).normalize(), f = new Vec3(s.x, c.y, s.z);
            Fx.warnLine(level, f.add(g.scale(1.5)), f.add(g.scale(dir.horizontalDistance() + 4)), 0.6F, 0xFFD66A, 14);
        }
        if (t == GATE) {
            // out of the gate you are further from
            double x = target.getX() > c.x ? -1 : 1;
            Vec3 at = new Vec3(c.x + x * (Coliseum.A - 2.5), c.y, c.z);
            BossProp b = BossProp.create(level, BossProp.Kind.TORO, him, at).life(BossState.CORRIDA.duration + 10);
            b.setYRot(x > 0 ? 90 : -90);
            level.addFreshEntity(b);
            bull = b.getUUID();
            Fx.chunks(level, at.add(x * 1.5, 1.5, 0), 30, 0.6F, 0x7A4A2C, 1.2);
            Fx.dust(level, at, 2.5, 10);
            sound(level, at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 3, 0.6F);
            sound(level, at, SoundEvents.RAVAGER_ROAR, 3, 0.8F);
            PaponNetwork.shake(level, at, 60, 0.6F, 16);
            clock = 0;
        }
        BossProp b = prop(level, bull);
        if (t > GATE && b != null) bull(level, b, target, c);
        if (t > GATE && b == null || t >= BossState.CORRIDA.duration) over();
    }

    /** What it is at (BossProp.radius, for client/RuedoRenderer): it paws, it runs, it has met the wall, it skids round, it rears, it hooks. */
    static final int PAWS = 0, RUNS_AT = 1, DAZED = 2, SKIDS = 3, REARS = 4, HOOKS = 5;
    /** The skid; when the rear and the hook land, and are over. How wide they are. */
    private static final int SKID = 15, REAR = 20, REAR_END = 28, HOOK = 16, HOOK_END = 23;
    private static final double STAMP = 4.0, HORNS = 2.3;
    /** Times it has come round on this run without the wall; its last trick up close. */
    private int rounds;
    private boolean hooked;

    /**
     * (2026-12-26, the user: "more lethal and less stupid") It goes for where you will be. Missed you, it does not run on into the wall like a fool: it digs in, skids round and comes again, twice, three
     * times; stand by it and it rears or hooks. Only a wall right behind you, or the man with the cape, stops it.
     */
    private void bull(ServerLevel level, BossProp b, LivingEntity target, Vec3 c) {
        clock++;
        Vec3 at = b.position(), to = target.position().subtract(at).multiply(1, 0, 1);
        double d = to.length();
        b.setRadius(phase);
        if (clock % 7 == 3 && phase != DAZED) {
            Vec3 nose = at.add(ahead(b).scale(2.6)).add(0, 1.5, 0);
            Fx.smoke(level, nose, 1, 0.1, 0.28F, runs >= most() - 1 ? 0xE0503A : 0xF0EAE0);
        }
        switch (phase) {
            case PAWS -> {
                b.setDeltaMovement(Vec3.ZERO);
                // right on top of it: no run for that
                if (clock == 1 && d < 5) {
                    hooked = !hooked;
                    go(hooked ? HOOKS : REARS);
                    return;
                }
                if (clock <= paw() - SETTLED) turn(b, him.predict(target, (int) Mth.clamp(d, 4, 14)), 17);
                if (clock % 6 == 2) {
                    Fx.dust(level, at.subtract(ahead(b).scale(1.6)), 0.6, 4);
                    sound(level, at, SoundEvents.HOGLIN_STEP, 2, 0.6F);
                }
                if (clock == paw() - SETTLED) settle(level, b, at, c);
                if (clock < paw()) return;
                struck.clear();
                go(RUNS_AT);
                him.crowdReact(level, CrowdMood.CHEER, 24);
            }
            case RUNS_AT -> {
                double v = Math.min(1.2, 0.55 + clock * 0.09);
                Vec3 next = at.add(way.scale(v));
                b.setPos(next.x, c.y, next.z);
                b.setDeltaMovement(way.scale(v));
                if (clock % 2 == 0) Fx.dust(level, at, 0.8, 2);
                // hot, it leaves the sand heaving behind it
                if (him.hot() && clock % 6 == 5) him.jarana().burst(level, new Vec3(at.x, c.y, at.z).subtract(way.scale(1.5)), 20, 1.35, 0.15F, Jarana.MASH);
                if (clock % 4 == 0) {
                    sound(level, at, SoundEvents.RAVAGER_STEP, 2.4F, 0.8F);
                    PaponNetwork.shake(level, at, 16, 0.16F, 5);
                }
                for (LivingEntity e : near(level, next, 1.8)) {
                    if (e.getY() > c.y + 2.6 || !struck.add(e.getId())) continue;
                    if (!him.strike(e, 17F, ModDamage.BELLY_FLOP, true)) continue;
                    toss(e, way.scale(0.8), 0.95);
                    Fx.hit(level, e.position().add(0, 1, 0), 1.6F, Fx.WHITE);
                    sound(level, e.position(), SoundEvents.PLAYER_ATTACK_CRIT, 2.4F, 0.6F);
                    PaponNetwork.shake(level, e.position(), 14, 0.7F, 12);
                }
                // him. He had it coming
                if (clock > 3 && him.position().subtract(next).multiply(1, 0, 1).length() < 2.1) {
                    gored(level, b, next);
                    return;
                }
                double left = wall(next, way, c);
                if (left < 1.8) {
                    go(DAZED);
                    Fx.land(level, next.add(way.scale(1.5)), 3.5F);
                    Fx.chunks(level, next.add(way.scale(1.8)).add(0, 1.4, 0), 22, 0.45F, 0xC9B48A, 0.9);
                    sound(level, next, SoundEvents.GENERIC_EXPLODE, 2, 0.7F);
                    sound(level, next, SoundEvents.RAVAGER_STUNNED, 3, 0.8F);
                    PaponNetwork.shake(level, next, 40, 0.6F, 14);
                    return;
                }
                // past you, and room to turn in
                if (to.dot(way) < -2.5 && left > 8 && rounds < (him.hot() ? 3 : 2)) {
                    rounds++;
                    go(SKIDS);
                    sound(level, next, SoundEvents.RAVAGER_ROAR, 2, 1.35F);
                }
            }
            case SKIDS -> {
                // hindquarters round first, still going the way it was
                double v = 0.95 * Math.pow(0.8, clock);
                Vec3 next = inside(c, at.add(way.scale(v)), 2);
                b.setPos(next.x, c.y, next.z);
                b.setDeltaMovement(way.scale(v));
                turn(b, him.predict(target, 8), 19);
                Fx.dust(level, at, 1.2, 4);
                if (clock == 2) sound(level, at, SoundEvents.SAND_BREAK, 3, 0.6F);
                if (clock < SKID) return;
                if (d < 5) {
                    hooked = !hooked;
                    go(hooked ? HOOKS : REARS);
                    return;
                }
                // no pawing about it this time
                go(PAWS);
                clock = paw() - SETTLED;
                settle(level, b, at, c);
            }
            case REARS -> {
                b.setDeltaMovement(Vec3.ZERO);
                if (clock == 2) {
                    Fx.warnClosing(level, new Vec3(at.x, c.y, at.z), (float) STAMP, Fx.DANGER, REAR - 2);
                    sound(level, at, SoundEvents.RAVAGER_ROAR, 2.6F, 0.9F);
                }
                if (clock == REAR) {
                    for (LivingEntity e : near(level, at, STAMP)) if (him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.9), 0.6);
                    Fx.land(level, at, 5);
                    Fx.chunks(level, at.add(0, 0.4, 0), 22, 0.5F, 0xC9B48A, 0.9);
                    sound(level, at, SoundEvents.GENERIC_EXPLODE, 2.4F, 0.7F);
                    PaponNetwork.shake(level, at, 30, 0.8F, 14);
                    him.mashRing(level, new Vec3(at.x, c.y, at.z), 0.48);
                }
                if (clock >= REAR_END) again();
            }
            case HOOKS -> {
                b.setDeltaMovement(Vec3.ZERO);
                if (clock < 3) turn(b, target.position(), 40);
                if (clock == 3) {
                    way = ahead(b);
                    Fx.warnClosing(level, new Vec3(at.x, c.y, at.z).add(way.scale(3)), (float) HORNS, Fx.DANGER, HOOK - 3);
                    sound(level, at, SoundEvents.RAVAGER_ROAR, 2.2F, 1.3F);
                }
                if (clock > HOOK - 4 && clock <= HOOK) b.setPos(at.x + way.x * 0.35, c.y, at.z + way.z * 0.35);
                if (clock == HOOK) {
                    for (LivingEntity e : near(level, at.add(way.scale(2)), HORNS)) if (him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, way.scale(0.35), 1.05);
                    sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.5F);
                    Fx.dust(level, at.add(way.scale(2)), 1.2, 6);
                }
                if (clock >= HOOK_END) again();
            }
            default -> {
                b.setDeltaMovement(Vec3.ZERO);
                if (clock % 6 == 0) {
                    double a = clock * 0.5;
                    Fx.glint(level, at.add(ahead(b).scale(1.6)).add(Math.cos(a), 3.4, Math.sin(a)), 0.5F, 0xFFE070);
                }
                boolean last = runs >= most() - 1;
                if (last && clock == 4) Fx.warnClosing(level, new Vec3(at.x, c.y, at.z), 4.5F, Fx.DANGER, 18);
                if (clock < 22) return;
                rounds = 0;
                if (++runs < most()) {
                    go(PAWS);
                    return;
                }
                // all of it at once
                Fx.burst(level, at.add(0, 1.4, 0), 2, 6, 1);
                Fx.chunks(level, at.add(0, 1.4, 0), 44, 0.6F, 0xEED69C, 1.3);
                sound(level, at, SoundEvents.SLIME_BLOCK_BREAK, 3, 0.6F);
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 2.4F, 0.9F);
                for (LivingEntity e : near(level, at, 4.5)) if (him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, e.position().subtract(at).multiply(1, 0, 1).normalize(), 0.6);
                for (int k = 0; k < 9; k++) {
                    double a = Math.PI * 2 * k / 9;
                    Vec3 s = new Vec3(at.x + Math.cos(a) * 6.5, c.y, at.z + Math.sin(a) * 6.5);
                    if (him.onSand(s, 0.8)) him.jarana().burst(level, s, 16, 1.35, 0.15F, Jarana.MASH);
                }
                b.discard();
            }
        }
    }

    private void go(int p) {
        phase = p;
        clock = 0;
    }

    /** Off you go again, and no trick twice running. */
    private void again() {
        go(PAWS);
        clock = 1;
    }

    /** The times it has to meet the wall. */
    private int most() { return him.hot() ? RUNS : RUNS - 1; }

    /** Its line, from here on, whatever you do. */
    private void settle(ServerLevel level, BossProp b, Vec3 at, Vec3 c) {
        way = ahead(b);
        Fx.warnLine(level, at.add(way.scale(2)), at.add(way.scale(Math.min(34, wall(at, way, c)))), 1.8F, Fx.DANGER, SETTLED);
        sound(level, at, SoundEvents.RAVAGER_ROAR, 2.5F, 1.1F);
    }

    private void gored(ServerLevel level, BossProp b, Vec3 at) {
        b.discard();
        bull = null;
        Fx.chunks(level, at.add(0, 1.6, 0), 40, 0.55F, 0xEED69C, 1.2);
        Fx.hit(level, him.position().add(0, 1.4, 0), 2, 0xFFFFFF);
        sound(level, at, SoundEvents.PLAYER_ATTACK_CRIT, 3, 0.5F);
        sound(level, at, SoundEvents.ANVIL_LAND, 2, 0.5F);
        PaponNetwork.shake(level, at, 50, 0.9F, 20);
        PaponNetwork.impact(level, at, 2, 0xFFF6DC);
        him.gored(way);
        him.crowdReact(level, CrowdMood.GASP, 60);
    }

    // ------------------------------------------------------------------ El Molcajete

    private void molcajete(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        if (c == null || target == null) {
            over();
            return;
        }
        // he rides it
        him.setFlying(true);
        BossProp p = prop(level, pestle);
        Vec3 over = (p == null ? c.add(0, 20, 0) : p.position().add(0, TOP, 0)).subtract(him.position());
        him.setDeltaMovement(p == null || over.length() > 6 ? over.scale(0.16) : over.scale(0.7));
        him.turnToward(target.position(), 6F);
        if (t == 1) {
            p = BossProp.create(level, BossProp.Kind.PESTLE, him, new Vec3(target.getX(), c.y + 40, target.getZ())).life(BossState.MOLCAJETE.duration + 10);
            level.addFreshEntity(p);
            pestle = p.getUUID();
            him.say("qte2", 50);
            him.crowdReact(level, CrowdMood.GASP, 50);
        }
        if (p == null) {
            over();
            return;
        }
        clock++;
        int air = phase == 0 && runs == 0 ? FIRST : LIFT;
        if (phase == 0) {
            // over you; then it has its spot, and comes down on it
            double k = clock / (double) air, high = runs == 0 ? 40 * (1 - k) * (1 - k * 0.2) + 7 : 7 * Math.sin(Math.min(1, k * 1.6) * Math.PI / 2);
            int fix = air - MARKED;
            if (clock < fix) {
                Vec3 to = inside(c, target.position(), FOOT);
                p.setPos(Mth.lerp(0.3, p.getX(), to.x), c.y + high, Mth.lerp(0.3, p.getZ(), to.z));
            } else {
                double f = Math.max(0, (clock - (air - 5)) / 5.0);
                p.setPos(p.getX(), c.y + high * (1 - f * f), p.getZ());
            }
            if (clock == fix) Fx.warnClosing(level, new Vec3(p.getX(), c.y, p.getZ()), (float) FOOT + 0.3F, Fx.DANGER, MARKED);
            if (clock < air) return;
            p.setPos(p.getX(), c.y, p.getZ());
            slam(level, p.position(), runs == 3 ? 0.4F : 0.3F);
            phase = 1;
            clock = 0;
            struck.clear();
            way = target.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            if (runs == 3) {
                him.mashRing(level, p.position(), 0.5);
                him.mashRing(level, p.position(), 0.72);
            }
            return;
        }
        if (runs == 3) {
            // the last one: it stands in the crack it made, and up it goes
            if (clock > 24) p.setPos(p.getX(), c.y + (clock - 24) * (clock - 24) * 0.12, p.getZ());
            if (clock >= 44) {
                p.discard();
                pestle = null;
                over();
            }
            return;
        }
        // it grinds after you: faster than you, and slow to turn
        Vec3 want = target.position().subtract(p.position()).multiply(1, 0, 1);
        double v = Mth.clamp((clock - SPIN_UP) * 0.02, 0, 0.27 + 0.01 * runs);
        if (want.lengthSqr() > 1e-3) way = swing(way, want, 2.4 + 0.2 * runs);
        Vec3 to = inside(c, p.position().add(way.scale(v)), FOOT);
        p.setPos(to.x, c.y, to.z);
        p.setYRot(p.getYRot() + 13);
        if (clock % 2 == 0) Fx.chunks(level, to.add(way.scale(FOOT)).add(0, 0.2, 0), 3, 0.3F, 0xC9B48A, 0.35);
        if (clock % 5 == 0) {
            sound(level, to, SoundEvents.GRINDSTONE_USE, 2.4F, 0.5F);
            PaponNetwork.shake(level, to, 20, 0.16F, 6);
            Fx.splat(level, new Vec3(to.x, c.y, to.z), 2.6F, 0x8E3A20, 70);
        }
        // (it has only just hit whoever is under it)
        if (clock >= SPIN_UP) for (LivingEntity e : near(level, to, FOOT)) {
            if (e.getY() > c.y + 3 || !struck.add(e.getId())) continue;
            if (Mechanics.trueHit(e, 0.25F, him, true)) toss(e, e.position().subtract(to).multiply(1, 0, 1).normalize().scale(1.1), 0.5);
        }
        if (clock < GRIND) return;
        runs++;
        phase = clock = 0;
        sound(level, to, SoundEvents.PISTON_EXTEND, 3, 0.5F);
    }

    /** It paws less each time. */
    private int paw() { return Math.max(20, PAW - 2 * runs); }

    private void slam(ServerLevel level, Vec3 at, float share) {
        Fx.land(level, at, 6);
        him.mashRing(level, at, 0.45);
        Fx.chunks(level, at.add(0, 0.5, 0), 30, 0.6F, 0xC9B48A, 1.1);
        Fx.scorch(level, at, 4.5F, 160);
        sound(level, at, SoundEvents.ANVIL_LAND, 3, 0.4F);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 3, 0.6F);
        PaponNetwork.shake(level, at, 60, 0.9F, 18);
        PaponNetwork.impact(level, at, 1.6F, 0xFFF6DC);
        for (LivingEntity e : near(level, at, FOOT)) if (Mechanics.trueHit(e, share, him, true)) toss(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.2), 0.6);
    }

    // ------------------------------------------------------------------ La Lluvia de Sal

    private void sal(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        if (c == null || target == null) {
            over();
            return;
        }
        him.setFlying(true);
        him.setDeltaMovement(c.add(0, 5, 0).subtract(him.position()).scale(0.16));
        him.turnToward(target.position(), 5F);
        if (t == 1) {
            BossProp p = BossProp.create(level, BossProp.Kind.SHAKER, him, c.add(0, 12, 0)).life(BossState.LLUVIA_SAL.duration + 6);
            level.addFreshEntity(p);
            shaker = p.getUUID();
            him.crowdReact(level, CrowdMood.GASP, 50);
            // where they come down: all round the middle, one always near you
            double a0 = Math.atan2(target.getZ() - c.z, target.getX() - c.x);
            for (int i = 0; i < SALTS; i++) {
                double a = a0 + Math.PI * 2 * i / SALTS + (him.getRandom().nextDouble() - 0.5) * 0.5 + (i == 0 ? 0.45 : 0), r = 8 + him.getRandom().nextDouble() * 4;
                spots.add(new Vec3(c.x + Math.cos(a) * r * 1.2, c.y, c.z + Math.sin(a) * r));
            }
        }
        BossProp over = prop(level, shaker);
        if (over != null) {
            over.setPos(him.getX(), him.getY() + 6.5, him.getZ());
            if (t >= SALT_FROM && t < LIGHT - 24 && t % 2 == 0) Fx.fall(level, over.position(), 6, 1.2, 0.5F, 0xFFFFFF);
        }
        for (int i = 0; i < spots.size() && t < LIGHT; i++) {
            int at = SALT_FROM + i * SALT_EACH;
            Vec3 s = spots.get(i);
            if (t == at) Fx.warnClosing(level, s, 1.8F, 0xFFFFFF, SALT_FALL);
            if (t == at + SALT_FALL - 8) {
                BossProp p = BossProp.create(level, BossProp.Kind.SALT_PILLAR, him, s).life(200);
                level.addFreshEntity(p);          // (it falls out of the sky by its own age: SALT_DROP)
                standing.add(p.getUUID());
            }
            if (t == at + SALT_FALL) {
                Fx.land(level, s, 2.4F);
                Fx.chunks(level, s.add(0, 0.4, 0), 12, 0.35F, 0xF0F3F5, 0.6);
                sound(level, s, SoundEvents.GLASS_BREAK, 2, 0.5F);
                sound(level, s, SoundEvents.CALCITE_BREAK, 3, 0.5F);
                PaponNetwork.shake(level, s, 24, 0.3F, 8);
                for (LivingEntity e : near(level, s, 1.6)) if (him.strike(e, 10F, ModDamage.BELLY_FLOP, true)) toss(e, e.position().subtract(s).multiply(1, 0, 1).normalize().scale(0.8), 0.4);
            }
        }
        Vec3 from = him.position().add(0, 1.4, 0);
        if (t == 54) him.say("golden", 40);
        if (t >= 54 && t < LIGHT) {
            // it gathers; the shade behind each is where it will not be
            if (t % 6 == 0) for (Vec3 s : spots) Fx.warnLine(level, s.add(out(c, s).scale(1.4)), s.add(out(c, s).scale(5.5)), 1.5F, 0x6CFF6A, 8);
            if (t % 5 == 0) Fx.flash(level, from, 1.2F + (t - 54) * 0.05F);
            if (t % 10 == 4) sound(level, from, SoundEvents.BEACON_AMBIENT, 4, 0.7F + (t - 54) * 0.02F);
        }
        if (t == LIGHT) {
            Fx.flash(level, from, 9);
            for (int i = 1; i <= 4; i++) Fx.shock(level, c.add(0, 0.2, 0), 8F * i, 0xFFF6DC);
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                Fx.jet(level, from, new Vec3(Math.cos(a) * 1.7, -0.22, Math.sin(a) * 1.7), 1.2F, 0xFFFFFF);
            }
            sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 4, 1.3F);
            sound(level, c, SoundEvents.GENERIC_EXPLODE, 4, 1.2F);
            PaponNetwork.shake(level, c, 72, 1.1F, 24);
            PaponNetwork.impact(level, c, 2.6F, 0xFFF6DC);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(40, 12, 40), him::hittable)) {
                if (shaded(c, e.position())) continue;
                if (Mechanics.trueHit(e, 0.42F, him, true)) toss(e, out(c, e.position()).scale(1.4), 0.6);
            }
            for (UUID id : standing) {
                BossProp p = prop(level, id);
                if (p == null) continue;
                Fx.chunks(level, p.position().add(0, 1.4, 0), 20, 0.4F, 0xF0F3F5, 0.9);
                sound(level, p.position(), SoundEvents.GLASS_BREAK, 2, 0.7F);
                p.discard();
            }
            standing.clear();
            spots.clear();
        }
        if (t >= BossState.LLUVIA_SAL.duration) over();
    }

    /** Behind one of them, from the middle. */
    boolean shaded(Vec3 c, Vec3 e) {
        double d = Math.hypot(e.x - c.x, e.z - c.z);
        for (Vec3 s : spots) {
            Vec3 o = out(c, s);
            double r = Math.hypot(s.x - c.x, s.z - c.z), along = (e.x - c.x) * o.x + (e.z - c.z) * o.z, side = Math.abs((e.x - c.x) * o.z - (e.z - c.z) * o.x);
            if (d > r && along > r && along < r + 7 && side < 1.5) return true;
        }
        return false;
    }

    List<Vec3> salts() { return him.getBossState() == BossState.LLUVIA_SAL ? new ArrayList<>(spots) : List.of(); }

    // ------------------------------------------------------------------ Las Banderillas

    private void banderillas(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (target == null) {
            over();
            return;
        }
        him.setFlying(true);
        Vec3 up = target.position().add(him.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(6)).add(0, 7, 0);
        him.setDeltaMovement(him.getDeltaMovement().scale(0.5).add(up.subtract(him.position()).scale(0.05)));
        him.turnToward(target.position(), 12F);
        for (int i = 0; i < DARTS; i++) {
            int at = DART_FROM + i * DART_EACH;
            if (t == at) {
                Vec3 s = new Vec3(target.getX(), him.groundY(target.position()), target.getZ());
                Vec3 c = him.devCentre();
                if (c != null) s = inside(c, s, 1);
                spots.add(s);
                Vec3 hand = him.position().add(Vec3.directionFromRotation(0, him.getYRot() + (i % 2 == 0 ? 40 : -40)).scale(1.1)).add(0, him.getBbHeight() * 0.8, 0);
                BossProp p = BossProp.create(level, BossProp.Kind.SPEAR, him, hand).meteor(s, DART_FALL).life(400);
                p.setVariant(i);
                level.addFreshEntity(p);
                standing.add(p.getUUID());
                Fx.warnClosing(level, s, 1.5F, 0xFFC03A, DART_FALL);
                sound(level, hand, SoundEvents.TRIDENT_THROW, 2, 0.7F + 0.05F * i);
            }
            if (t == at + DART_FALL && i < spots.size()) {
                Vec3 s = spots.get(i);
                BossProp p = prop(level, standing.get(i));
                if (p != null) {
                    p.setPos(s.x, s.y, s.z);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.setRadius(1);
                }
                Fx.land(level, s, 1.4F);
                sound(level, s, SoundEvents.TRIDENT_HIT_GROUND, 2, 0.8F);
                for (LivingEntity e : near(level, s, 1.1)) if (him.strike(e, 8F, ModDamage.SPATULA, true)) toss(e, Vec3.ZERO, 0.25);
            }
            // in the order they fell
            int go = BURST_FROM + i * BURST_EACH;
            if (i >= spots.size()) continue;
            Vec3 s = spots.get(i);
            if (t == go - 12) {
                Fx.warnClosing(level, s, (float) BURST, Fx.DANGER, 12);
                sound(level, s, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6F, 0.8F + 0.06F * i);
            }
            if (t == go) {
                Fx.blast(level, s.add(0, 0.8, 0), 2.6F);
                Fx.chunks(level, s.add(0, 1, 0), 12, 0.35F, 0xF0C050, 0.8);
                sound(level, s, SoundEvents.GENERIC_EXPLODE, 1.6F, 1.1F);
                PaponNetwork.shake(level, s, 16, 0.3F, 8);
                BossProp p = prop(level, standing.get(i));
                if (p != null) p.discard();
                for (LivingEntity e : near(level, s, BURST)) {
                    e.invulnerableTime = 0;
                    if (him.strike(e, 10F, ModDamage.MOLOTOV, true)) toss(e, e.position().subtract(s).multiply(1, 0, 1).normalize().scale(0.7), 0.4);
                }
            }
        }
        if (t == DART_FROM - 8) him.say("toss", 40);
        if (t >= BossState.BANDERILLAS.duration) over();
    }

    /** How far each goes when it goes. */
    static final double BURST = 2.8;

    // ------------------------------------------------------------------ El Remolino

    private void remolino(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (target == null) {
            over();
            return;
        }
        if (him.isFlying()) him.setFlying(false);
        him.getNavigation().stop();
        Vec3 at = him.position(), to = target.position().subtract(at).multiply(1, 0, 1);
        if (t < WIND_FROM) {
            him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
            him.turnToward(target.position(), 12F);
            way = to.lengthSqr() < 1e-3 ? him.getLookAngle() : to.normalize();
            if (t == 3) Fx.warnClosing(level, new Vec3(at.x, him.groundY(at), at.z), 3, Fx.DANGER, WIND_FROM - 3);
            return;
        }
        if (t < WIND_TO) {
            // it leans after you, and cannot stop
            double v = Math.min(0.27, 0.1 + (t - WIND_FROM) * 0.003);          // (a sprint is 0.28, and it drags: across it, never straight away)
            if (to.lengthSqr() > 1e-3) way = swing(way, to, 2.6);
            Vec3 c = him.devCentre();
            if (c != null && Coliseum.offset(at.x + way.x * 2.4 - c.x, at.z + way.z * 2.4 - c.z) > -1) way = swing(way, c.subtract(at), 60);
            him.setDeltaMovement(way.x * v, him.getDeltaMovement().y, way.z * v);
            if (t % 6 == 0) {
                sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F + (t % 12) * 0.02F);
                Fx.dust(level, at, 1.6, 4);
            }
            if (t % 20 == 0) sound(level, at, SoundEvents.ELYTRA_FLYING, 1.4F, 1.4F);
            for (LivingEntity e : near(level, at, 11)) {
                Vec3 in = at.subtract(e.position()).multiply(1, 0, 1);
                double d = in.length();
                if (d > 2.2) him.drag(e, in.normalize().scale(0.045 * (1 - d / 12)));
                else if (t >= caught) {
                    caught = t + 22;          // (thrown clear, and a second to use it)
                    e.invulnerableTime = 0;
                    if (him.strike(e, 8F, ModDamage.SPATULA, true)) toss(e, in.normalize().scale(-1.15), 0.42);
                }
            }
            // and what is on his back comes off it
            if (t % 20 == 7) {
                double a = him.getRandom().nextDouble() * Math.PI * 2;
                int n = him.hot() ? 6 : 4;
                for (int i = 0; i < n; i++) {
                    Vec3 dir = new Vec3(Math.cos(a + i * Math.PI * 2 / n), 0, Math.sin(a + i * Math.PI * 2 / n)), s = at.add(dir.scale(1.6)).add(0, 0.8, 0);
                    level.addFreshEntity(BossProp.create(level, BossProp.Kind.FRY, him, s).fry(dir, 0.75, 10).life(46));
                    Fx.warnLine(level, at.add(dir.scale(2)), at.add(dir.scale(11)), 0.5F, 0xFFD66A, 10);
                }
            }
            return;
        }
        // round, and round, and down
        if (t == WIND_TO) him.mashRing(level, new Vec3(at.x, him.groundY(at), at.z), 0.44);
        him.setDeltaMovement(him.getDeltaMovement().multiply(0.8, 1, 0.8));
        if (t >= BossState.REMOLINO.duration) him.dizzy();
    }

    // ------------------------------------------------------------------ El Rallador

    private void rallador(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (him.isFlying()) him.setFlying(false);
        him.getNavigation().stop();
        for (int i = 0; i < 3; i++) {
            int hit = GRATE[i], from = i == 0 ? 0 : GRATE[i - 1] + 2;
            if (target != null && t >= from && t < hit - 5) him.turnToward(target.position(), i == 2 ? 14F : 10F);
            Vec3 look = Vec3.directionFromRotation(0, him.getYRot());
            if (t == hit - 4 && target != null) him.setDeltaMovement(look.scale(Mth.clamp((him.distanceTo(target) - 2.6) * 0.2, 0, 0.55)).add(0, him.getDeltaMovement().y, 0));
            if (t != hit) continue;
            if (i < 2) {
                for (LivingEntity e : him.inCone(level, him.position().add(0, 1, 0), look, 4.2, 70)) if (him.strike(e, 9F, ModDamage.SPATULA, true)) toss(e, look.scale(0.4), 0.2);
                sound(level, him.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F);
                continue;
            }
            Vec3 at = him.position().add(look.scale(2.4));
            for (LivingEntity e : near(level, at, 2)) if (him.strike(e, 14F, ModDamage.BELLY_FLOP, true)) toss(e, look.scale(0.7), 0.5);
            Fx.land(level, at, 3);
            sound(level, at, SoundEvents.ANVIL_LAND, 2.4F, 0.7F);
            sound(level, at, SoundEvents.GRINDSTONE_USE, 2.4F, 0.8F);
            PaponNetwork.shake(level, at, 20, 0.6F, 14);
            for (int k = -1; k <= 1; k++) {
                Vec3 dir = look.yRot(k * 0.42F), s = new Vec3(at.x, him.groundY(at) + 0.3, at.z).add(dir.scale(1));
                level.addFreshEntity(BossProp.create(level, BossProp.Kind.SHAVING, him, s).fry(dir, 0.55, 7).life(44));
                Fx.warnLine(level, s, s.add(dir.scale(15)), 0.8F, 0xFFCB4E, 9);
            }
        }
        if (t >= BossState.RALLADOR.duration) over();
    }

    // ------------------------------------------------------------------ what they share

    private void over() { him.setBossState(BossState.IDLE); }

    @Nullable
    private static BossProp prop(ServerLevel level, @Nullable UUID id) { return id != null && level.getEntity(id) instanceof BossProp p && p.isAlive() ? p : null; }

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

    private static Vec3 out(Vec3 c, Vec3 at) {
        Vec3 o = at.subtract(c).multiply(1, 0, 1);
        return o.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : o.normalize();
    }

    private static Vec3 ahead(BossProp p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    private static void turn(BossProp p, Vec3 at, float most) {
        float yaw = (float) (Mth.atan2(at.z - p.getZ(), at.x - p.getX()) * Mth.RAD_TO_DEG) - 90;
        p.setYRot(p.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - p.getYRot()), -most, most));
    }

    /** {@code way} turned toward {@code to} by no more than {@code most} degrees. */
    private static Vec3 swing(Vec3 way, Vec3 to, double most) {
        double a = Math.atan2(way.z, way.x), b = Math.atan2(to.z, to.x), d = Mth.wrapDegrees(Math.toDegrees(b - a));
        a += Math.toRadians(Mth.clamp(d, -most, most));
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** {@code at} brought in until something {@code r} wide clears the kerb. */
    private static Vec3 inside(Vec3 c, Vec3 at, double r) {
        double x = at.x - c.x, z = at.z - c.z;
        for (int i = 0; i < 60 && Coliseum.offset(x, z) > -r - 0.6; i++) {
            x *= 0.97;
            z *= 0.97;
        }
        return new Vec3(c.x + x, c.y, c.z + z);
    }

    /** How far it is to the kerb that way. */
    private static double wall(Vec3 at, Vec3 way, Vec3 c) {
        for (double d = 0; d < 60; d += 0.5) if (Coliseum.offset(at.x + way.x * d - c.x, at.z + way.z * d - c.z) > -1) return d;
        return 60;
    }

    /** (client/dev/ArenaBot) where one of these is about to be bad: x, z, how wide, ticks left, ticks seen. */
    void marks(List<double[]> out) {
        BossState s = him.getBossState();
        int t = him.stateTicks();
        if (s == BossState.LLUVIA_SAL) for (int i = 0; i < spots.size(); i++) {
            int at = SALT_FROM + i * SALT_EACH;
            if (t >= at && t <= at + SALT_FALL) out.add(new double[]{spots.get(i).x, spots.get(i).z, 1.6, at + SALT_FALL - t, t - at});
        }
        if (s == BossState.BANDERILLAS) for (int i = 0; i < spots.size(); i++) {
            int at = DART_FROM + i * DART_EACH, go = BURST_FROM + i * BURST_EACH;
            if (t >= at && t <= at + DART_FALL) out.add(new double[]{spots.get(i).x, spots.get(i).z, 1.1, at + DART_FALL - t, t - at});
            if (t >= BURST_FROM - 12 && t <= go) out.add(new double[]{spots.get(i).x, spots.get(i).z, BURST, go - t, 20});
        }
        if (s == BossState.MOLCAJETE && spotOf() != null) {
            int air = runs == 0 ? FIRST : LIFT;
            if (phase == 0 && clock >= air - MARKED) out.add(new double[]{spotOf().x, spotOf().z, FOOT, air - clock, clock - (air - MARKED)});
        }
        if (s == BossState.CORRIDA && spotOf() != null) {
            Vec3 p = spotOf();
            if (phase == REARS && clock >= 2 && clock <= REAR) out.add(new double[]{p.x, p.z, STAMP, REAR - clock, clock - 2});
            if (phase == HOOKS && clock >= 3 && clock <= HOOK) out.add(new double[]{p.x + way.x * 3, p.z + way.z * 3, HORNS, HOOK - clock, clock - 3});
            if (phase == DAZED && runs >= most() - 1 && clock >= 4) out.add(new double[]{p.x, p.z, 4.5, 22 - clock, clock - 4});
        }
        if (s == BossState.REMOLINO && t > 3 && t < WIND_FROM) out.add(new double[]{him.getX(), him.getZ(), 3, WIND_FROM - t, t - 3});
    }

    /** ...and what is running after them: x, z, its way, its speed, how wide, how far it turns a tick. */
    @Nullable
    double[] chaser() {
        BossState s = him.getBossState();
        if (s == BossState.MOLCAJETE && phase == 1 && runs < 3 && spotOf() != null) return new double[]{spotOf().x, spotOf().z, way.x, way.z, 0.29, FOOT, 2.7, Math.max(0, SPIN_UP + 4 - clock)};
        if (s == BossState.REMOLINO && him.stateTicks() >= WIND_FROM - 6 && him.stateTicks() < WIND_TO) return new double[]{him.getX(), him.getZ(), way.x, way.z, 0.27, 2.4, 2.6, Math.max(0, WIND_FROM - him.stateTicks())};
        if (s == BossState.CORRIDA && spotOf() != null && (phase == 1 || phase == 0 && clock >= paw() - SETTLED + 5)) return new double[]{spotOf().x, spotOf().z, way.x, way.z, phase == 1 ? 1.1 : 0.8, 2.0, 0, 0};
        return null;
    }

    @Nullable
    private Vec3 spotOf() {
        UUID id = him.getBossState() == BossState.CORRIDA ? bull : pestle;
        BossProp p = him.level() instanceof ServerLevel l ? prop(l, id) : null;
        return p == null ? null : p.position();
    }
}
