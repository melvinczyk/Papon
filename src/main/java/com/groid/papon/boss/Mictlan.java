package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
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
 * The Final Guardian's three of 2026-12-27 (the user picked them):
 *   Los Cinco Soles     boss/Soles
 *   El Juego de Pelota  a burning skull for a ball: hit it back at him, faster every time, until he misses
 *   La Ultima Vela      dark but for five candles: the dead take whoever is out of their light; he blows them out one by one and comes at you out of the dark
 * Whatever hurts has been on the floor to be seen for fourteen ticks or more.
 */
public final class Mictlan {
    private static final int JADE = 0x52FF84, GOLD = 0xFFC23A, RED = 0xFF3A2A, SEA = 0x3A9CFF, BONE = 0xE9DFC4;

    private final PaponBossEntity him;
    final Soles soles;
    private int solesCd = 500, pelotaCd = 260, velaCd = 420;

    Mictlan(PaponBossEntity him) {
        this.him = him;
        soles = new Soles(him);
    }

    void options(List<BossState> o, LivingEntity target, double d) {
        if (him.devCentre() == null) return;
        if (solesCd <= 0 && him.p4Stage() >= 2 && !him.flooded()) o.add(BossState.P4_SOLES);
        if (pelotaCd <= 0 && target instanceof Player) o.add(BossState.P4_PELOTA);
        if (velaCd <= 0) o.add(BossState.P4_ULTIMA);
    }

    void start(BossState s) {
        switch (s) {
            case P4_SOLES -> solesCd = 2400;
            case P4_PELOTA -> pelotaCd = 1100;
            case P4_ULTIMA -> velaCd = 1500;
            default -> {}
        }
    }

    boolean tickState(ServerLevel level, @Nullable LivingEntity target) {
        int t = him.ticksInState();
        switch (him.getBossState()) {
            case P4_SOLES -> soles.tick(level, target, t);
            case P4_PELOTA -> pelota(level, target, t);
            case P4_ULTIMA -> ultima(level, target, t);
            default -> { return false; }
        }
        return true;
    }

    void tick(ServerLevel level) {
        int k = him.p4Stage() >= 3 ? 2 + (him.tickCount & 1) : him.p4Stage() == 2 ? 2 : 1 + (him.tickCount & 1);
        solesCd -= k;
        pelotaCd -= k;
        velaCd -= k;
    }

    /** The middle of what he is doing, in a bowl this size. */
    private Vec3 eye = Vec3.ZERO;
    private static final double WIDE = 19;
    private final Map<Integer, Integer> hurt = new HashMap<>();

    Soles soles() { return soles; }

    // ------------------------------------------------------------------ El Juego de Pelota

    private static final int SERVE = 26, LOCK = 13;
    static final double BLAST = 3.2;

    @Nullable private UUID ball;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private int clock, flight, rally, misses, swings, idle;
    private boolean atYou, waiting;

    private void pelota(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        him.getNavigation().stop();
        if (c == null || target == null || t > 700) {
            endBall(level);
            him.setBossState(BossState.IDLE);
            return;
        }
        double floor = him.deadFloor();
        him.turnToward(target.position(), 16);
        if (t == 1) {
            him.say("p4_charm8", 50);
            rally = misses = 0;
            waiting = true;
            clock = 0;
            him.act(0);
            him.crowdReact(level, CrowdMood.ROAR, 60);
        }
        // the other end from you, on his toes
        Vec3 you = target.position().subtract(c).multiply(1, 0, 1), away = you.lengthSqr() < 4 ? him.position().subtract(target.position()).multiply(1, 0, 1).normalize() : you.normalize().scale(-1);
        Vec3 stand = him.sand(target.position().add(away.scale(15)).add(new Vec3(-away.z, 0, away.x).scale(2.5 * Math.sin(t * 0.09))), 2.5), go = stand.subtract(him.position()).multiply(1, 0, 1);
        double far = go.length();
        him.setDeltaMovement(far < 0.2 ? Vec3.ZERO : go.scale(Math.min(0.62, far * 0.2) / far));
        BossProp b = ball != null && level.getEntity(ball) instanceof BossProp p ? p : null;
        clock++;
        if (waiting) {
            Vec3 over = him.position().add(0, him.getBbHeight() + 1.6, 0);
            if (b == null && clock >= 6) {
                b = BossProp.create(level, BossProp.Kind.PELOTA, him, over).life(900);
                level.addFreshEntity(b);
                ball = b.getUUID();
                Fx.flash(level, over, 3F);
                sound(level, over, SoundEvents.BLAZE_SHOOT, 3, 0.6F);
            }
            if (b != null) b.setPos(over.x, over.y + 0.4 * Math.sin(clock * 0.3), over.z);
            if (clock == SERVE - 8) blow(2);
            if (clock >= SERVE && b != null) drive(level, b, target);
            return;
        }
        if (b == null) {
            waiting = true;
            clock = 0;
            return;
        }
        double k = Math.min(1, clock / (double) flight);
        if (atYou) {
            if (flight - clock >= LOCK) {
                // after you until then; from there it is going where it is going
                to = him.sand(him.predict(target, Math.min(8, flight - clock)), 1).add(0, 1.3, 0);
                if (clock % 2 == 0) Fx.zone(level, new Vec3(to.x, floor, to.z), (float) BLAST, RED, 3, 0.5F);
                if (flight - clock == LOCK) Fx.warnClosing(level, new Vec3(to.x, floor, to.z), (float) BLAST, RED, LOCK);
            }
            for (Player p : Jarana.all(level, him)) if (p.swinging && p.swingTime <= 3 && p.getEyePosition().distanceTo(b.position()) < 5.6 && p.getLookAngle().dot(b.position().subtract(p.getEyePosition()).normalize()) > 0.35) {
                back(level, b, p);
                return;
            }
        } else {
            to = him.position().add(0, 1.4, 0);
            if (flight - clock == 5) blow(rally >= need() ? 1 : rally % 2);
        }
        Vec3 at = from.lerp(to, k).add(0, (atYou ? 1.4 : 2.2) * Math.sin(Math.PI * k), 0);
        b.setDeltaMovement(at.subtract(b.position()));
        b.setPos(at.x, at.y, at.z);
        Fx.torch(level, at.add(0, 0.4, 0), new Vec3(0, 0.12, 0), 1.5F);
        if (clock < flight) return;
        if (!atYou) {
            if (rally >= need()) inHisFace(level, b);
            else drive(level, b, him.another(level, target));
            return;
        }
        // nobody hit it
        Vec3 g = new Vec3(at.x, floor, at.z);
        Fx.blast(level, g.add(0, 1, 0), 5F);
        Fx.shock(level, g, 9F, RED);
        Fx.scorch(level, g, 4F, 200);
        sound(level, g, SoundEvents.GENERIC_EXPLODE, 6, 0.7F);
        PaponNetwork.shake(level, g, 50, 0.9F, 12);
        PaponNetwork.impact(level, g, 1.8F, RED);
        for (LivingEntity e : him.victims(level, 40)) if (Math.hypot(e.getX() - g.x, e.getZ() - g.z) < BLAST + e.getBbWidth() / 2 && e.getY() < floor + 4 && him.deadHit(e, 0.24F)) toss(e, e.position().subtract(g).multiply(1, 0, 1).normalize().scale(0.6), 0.6);
        him.deadRing(g.x, g.z, 0);
        endBall(level);
        rally = Math.max(0, rally - 2);
        if (++misses >= 3) {
            him.crowdReact(level, CrowdMood.CHANT, 60);
            him.setBossState(BossState.IDLE);
            return;
        }
        waiting = true;
        clock = 0;
    }

    /** How many of yours before he misses one. */
    private int need() { return 4 + him.p4Stage(); }

    private void blow(int which) { him.act(++swings << 3 | (which == 2 ? 3 : which) << 1 | 1); }

    private void drive(ServerLevel level, BossProp b, LivingEntity target) {
        // (now and then one of the serpents has it first)
        waiting = false;
        atYou = true;
        clock = 0;
        flight = Math.max(15, 30 - 3 * rally);
        from = b.position();
        to = target.position().add(0, 1.3, 0);
        b.setRadius(Math.min(1, rally / (float) need()));
        struckIt(level, b, 0.8F);
    }

    private void back(ServerLevel level, BossProp b, LivingEntity by) {
        atYou = false;
        rally++;
        clock = 0;
        from = b.position();
        flight = Math.max(9, 18 - rally);
        b.setRadius(Math.min(1, rally / (float) need()));
        struckIt(level, b, 1.1F + 0.06F * rally);
        him.crowdReact(level, CrowdMood.ROAR, 24);
        Fx.hit(level, b.position(), 2.4F, 0xFFFFFF);
        by.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 30, 0, false, false, false));
    }

    private void struckIt(ServerLevel level, BossProp b, float pitch) {
        Vec3 p = b.position();
        Fx.shock(level, p, 4F, GOLD);
        Fx.spark(level, p, 14, 0.8, 0.5F, 0xFF8A1E);
        sound(level, p, SoundEvents.BONE_BLOCK_BREAK, 4, pitch * 0.7F);
        sound(level, p, SoundEvents.FIRECHARGE_USE, 3, pitch);
        PaponNetwork.shake(level, p, 40, 0.3F, 5);
    }

    /** Somebody hit it as it came. */
    boolean struck(ServerLevel level, BossProp p, @Nullable LivingEntity by) {
        if (by == null || by == him || him.getBossState() != BossState.P4_PELOTA || waiting || !atYou || !p.getUUID().equals(ball)) return false;
        back(level, p, by);
        return true;
    }

    private void inHisFace(ServerLevel level, BossProp b) {
        Vec3 p = b.position();
        Fx.blast(level, p, 8F);
        Fx.flash(level, p, 7F);
        Fx.shock(level, p, 14F, GOLD);
        Fx.chunks(level, p, 40, 0.6F, BONE, 1.2);
        sound(level, p, SoundEvents.GENERIC_EXPLODE, 8, 0.6F);
        sound(level, p, SoundEvents.SKELETON_DEATH, 5, 0.5F);
        PaponNetwork.shake(level, p, 90, 1.2F, 20);
        PaponNetwork.impact(level, p, 3, GOLD);
        endBall(level);
        him.feelsIt(level);
    }

    private void endBall(ServerLevel level) {
        if (ball != null && level.getEntity(ball) instanceof BossProp p) p.discard();
        ball = null;
    }

    // ------------------------------------------------------------------ La Ultima Vela

    static final double LIGHT = 5.2;
    private static final int LAST = 430, FALLS = 29, VELA = 493;
    private static final int[] OUT = {120, 205, 285, 355};
    private final List<UUID> candles = new ArrayList<>();
    private final Map<Integer, Integer> dark = new HashMap<>();
    private int going = -1, cut = -1;
    private Vec3 cutFrom = Vec3.ZERO, cutTo = Vec3.ZERO, lurks = Vec3.ZERO;

    private void ultima(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        if (c == null || t >= VELA) {
            snuff(level);
            him.setBossState(BossState.IDLE);
            return;
        }
        int st = him.p4Stage();
        double floor = him.deadFloor();
        if (t == 1) {
            snuff(level);
            eye = him.sand(target != null ? target.position() : c, 15);
            him.say("p4_velas", 60);
            double a0 = him.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0; i < 5; i++) {
                double a = a0 + i * Math.PI * 2 / 5;
                BossProp p = BossProp.create(level, BossProp.Kind.VELA, him, new Vec3(eye.x + Math.cos(a) * 13, floor, eye.z + Math.sin(a) * 13)).life(VELA + 10);
                p.setRadius(1);
                level.addFreshEntity(p);
                candles.add(p.getUUID());
            }
            dark.clear();
            going = cut = -1;
            sound(level, c, SoundEvents.SOUL_ESCAPE, 8, 0.4F);
        }
        List<BossProp> lit = lit(level);
        if (target != null) blowOut(level, target, t, lit);
        // whoever is out of the light: a moment, and then they have you
        for (LivingEntity e : him.victims(level, 40)) {
            if (t < 50 || t >= LAST) break;
            boolean in = lit.stream().anyMatch(p -> Math.hypot(e.getX() - p.getX(), e.getZ() - p.getZ()) < LIGHT + 0.4);
            int d = in ? 0 : dark.getOrDefault(e.getId(), 0) + 1;
            dark.put(e.getId(), d);
            if (d > 6 && d % 3 == 0) {
                double a = him.getRandom().nextDouble() * Math.PI * 2;
                Fx.far(level, net.minecraft.core.particles.ParticleTypes.SOUL, e.getX() + Math.cos(a) * 1.4, floor + 0.2, e.getZ() + Math.sin(a) * 1.4, 2, 0.1, 0.3, 0.1, 0.03);
            }
            if (d == 14) sound(level, e.position(), SoundEvents.SOUL_ESCAPE, 3, 0.7F);
            // (from one candle to the next is a second and a bit)
            if (d >= 34 && (d - 34) % 14 == 0 && him.deadHit(e, 0.09F)) {
                Fx.spark(level, e.position().add(0, 1, 0), 12, 0.6, 0.4F, 0x9FF4FF);
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 12, 0, false, false, false));
            }
        }
        if (t < LAST) {
            stalk(level, target, t, st, lit);
            return;
        }
        // the last of them, and him over it
        him.setInvisible(false);
        BossProp last = lit.isEmpty() ? null : lit.get(0);
        if (t == LAST) {
            cutTo = last != null ? last.position() : him.sand(c, 2);
            him.setPos(cutTo.x, floor + 11, cutTo.z);
            him.act(++swings << 3 | 3 << 1);
            Fx.warnClosing(level, cutTo, 6.2F, RED, FALLS);
            Sol.cue(level, cutTo, "sun_gather", 5F, 0.6F);
        }
        int u = t - LAST;
        if (u < FALLS) {
            him.setDeltaMovement(new Vec3(0, u < FALLS - 6 ? 0 : (floor - him.getY()) / (FALLS - u), 0));
            if (u == FALLS - 4) him.act(++swings << 3 | 3 << 1 | 1);
        } else if (u == FALLS) {
            him.noPhysics = false;
            him.setFlying(false);
            him.setPos(cutTo.x, floor, cutTo.z);
            him.setDeltaMovement(Vec3.ZERO);
            for (LivingEntity e : him.victims(level, 40)) if (Math.hypot(e.getX() - cutTo.x, e.getZ() - cutTo.z) < 6.2 && e.getY() < floor + 4 && him.deadHit(e, 0.3F)) toss(e, e.position().subtract(cutTo).multiply(1, 0, 1).normalize().scale(0.6), 0.7);
            snuff(level);
            Fx.blast(level, cutTo.add(0, 1, 0), 7F);
            Fx.flash(level, cutTo.add(0, 2, 0), 9F);
            Fx.shock(level, cutTo, 20F, GOLD);
            him.deadRing(cutTo.x, cutTo.z, 0);
            him.deadRing(cutTo.x, cutTo.z, 12);
            him.jarana().bloom(level, cutTo, 20, 4, 0.16F, JADE);
            sound(level, cutTo, SoundEvents.GENERIC_EXPLODE, 8, 0.5F);
            Sol.cue(level, cutTo, "machete_down", 5F, 0.7F);
            PaponNetwork.shake(level, cutTo, 100, 1.2F, 20);
            PaponNetwork.impact(level, cutTo, 2.8F, GOLD);
            him.crowdReact(level, CrowdMood.ROAR, 60);
        } else him.setDeltaMovement(Vec3.ZERO);
    }

    /** One guttering, and gone: the one you are at, if there are others. */
    private void blowOut(ServerLevel level, LivingEntity target, int t, List<BossProp> lit) {
        for (int i = 0; i < OUT.length; i++) {
            if (t == OUT[i] - 34 && lit.size() > 1) {
                BossProp p = lit.stream().min(java.util.Comparator.comparingDouble(q -> q.distanceToSqr(target))).orElseThrow();
                going = p.getId();
                p.setRadius(2);
                sound(level, p.position(), SoundEvents.CANDLE_EXTINGUISH, 6, 0.6F);
                Sol.cue(level, p.position(), "whip_hum", 3F, 0.6F);
            }
            if (t == OUT[i] && going >= 0 && level.getEntity(going) instanceof BossProp p) {
                p.setRadius(0);
                going = -1;
                Fx.smoke(level, p.position().add(0, 3.4, 0), 8, 0.3, 1.2F, 0xB8B0C0);
                sound(level, p.position(), SoundEvents.CANDLE_EXTINGUISH, 8, 0.4F);
                sound(level, p.position(), SoundEvents.SOUL_ESCAPE, 6, 0.5F);
                him.crowdReact(level, CrowdMood.GASP, 20);
            }
        }
    }

    /** Round you in the dark: two eyes, a line across your light, and him along it. */
    private void stalk(ServerLevel level, @Nullable LivingEntity target, int t, int st, List<BossProp> lit) {
        double floor = him.deadFloor();
        him.noPhysics = true;
        him.setFlying(true);
        if (target == null) return;
        int every = st >= 3 ? 33 : st == 2 ? 38 : 44;
        if (cut < 0) {
            him.setInvisible(t > 24);
            Vec3 c = him.devCentre();
            // (kept near, out of sight)
            double a = t * 0.05;
            lurks = him.sand(target.position().add(Math.cos(a) * 11, 0, Math.sin(a) * 11), 1);
            him.setDeltaMovement(lurks.subtract(him.position()).scale(0.2));
            if (t < 60 || t > LAST - 40 || (t - 60) % every != 0) return;
            target = him.another(level, target);
            Vec3 you = him.sand(him.predict(target, 8), 1), way = new Vec3(Math.cos(a), 0, Math.sin(a));
            cutFrom = him.sand(you.add(way.scale(11)), 0.8);
            Vec3 dir = you.subtract(cutFrom).multiply(1, 0, 1).normalize();
            cutTo = him.sand(you.add(dir.scale(9)), 0.8);
            him.setPos(cutFrom.x, floor, cutFrom.z);
            him.setDeltaMovement(Vec3.ZERO);
            him.face(you);
            cut = 0;
            him.act(++swings << 3 | (swings % 2) << 1);
            Fx.warnLine(level, cutFrom, cutTo, 3.4F, RED, 18);
            sound(level, cutFrom, SoundEvents.ENDERMAN_STARE, 1.5F, 0.6F);
            Sol.cue(level, cutFrom, "machete_light", 3F, 0.8F);
            return;
        }
        cut++;
        Vec3 dir = cutTo.subtract(cutFrom).normalize(), right = new Vec3(-dir.z, 0, dir.x);
        him.face(him.position().add(dir.scale(5)));
        if (cut == 2 || cut == 8) for (int s = -1; s <= 1; s += 2) Fx.glint(level, cutFrom.add(right.scale(0.35 * s)).add(dir.scale(0.6)).add(0, him.getBbHeight() * 0.72, 0), 0.9F, JADE);
        him.setInvisible(cut < 9);
        if (cut < 16) {
            him.setDeltaMovement(Vec3.ZERO);
            if (cut == 12) him.act(++swings << 3 | (swings % 2) << 1 | 1);
            return;
        }
        double k = Math.min(1, (cut - 15) / 5.0);
        Vec3 p = cutFrom.lerp(cutTo, k), was = cutFrom.lerp(cutTo, Math.max(0, k - 0.2));
        him.setDeltaMovement(p.subtract(him.position()));
        if (cut <= 20) {
            if (cut == 17) {
                Sol.cue(level, p, "machete_cut", 4F, 0.9F);
                PaponNetwork.shake(level, p, 24, 0.4F, 6);
            }
            Fx.slash(level, p.add(0, 1.3, 0), him.getYRot(), 6F, JADE);
            for (LivingEntity e : him.victims(level, 40)) if (Jarana.off(e.position(), was, p) < 1.7 + e.getBbWidth() / 2 && e.getY() < floor + 3 && again(e, 20) && him.deadHit(e, 0.2F)) toss(e, right.scale(0.4), 0.3);
            return;
        }
        him.setDeltaMovement(Vec3.ZERO);
        // (seen for a moment, there: hit him if you are quick)
        if (cut > 27) cut = -1;
    }

    private List<BossProp> lit(ServerLevel level) {
        List<BossProp> l = new ArrayList<>();
        for (UUID id : candles) if (level.getEntity(id) instanceof BossProp p && p.radius() > 0) l.add(p);
        return l;
    }

    private void snuff(ServerLevel level) {
        for (UUID id : candles) if (level.getEntity(id) instanceof BossProp p) p.discard();
        candles.clear();
    }

    /** In the dark nothing finds him but in the moment of his cut. */
    boolean hidden() { return him.getBossState() == BossState.P4_ULTIMA && him.ticksInState() < LAST + FALLS && (cut < 9 || cut < 0); }

    // ------------------------------------------------------------------ what the arena throws while he is at something else


    // ------------------------------------------------------------------ shared

    private Vec3 any(Vec3 c) {
        double a = him.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(him.getRandom().nextDouble()) * 0.95;
        return him.sand(c.add(Math.cos(a) * r * WIDE, 0, Math.sin(a) * r * WIDE), 0.8);
    }

    private boolean again(LivingEntity e, int gap) {
        Integer last = hurt.get(e.getId());
        if (last != null && him.tickCount - last < gap && last <= him.tickCount) return false;
        hurt.put(e.getId(), him.tickCount);
        return true;
    }

    private static void toss(LivingEntity e, Vec3 v, double up) {
        e.setDeltaMovement(v.x, up, v.z);
        e.hurtMarked = true;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    /** Out of one of them, however it ended. */
    void leave(ServerLevel level, BossState old) {
        if (old == BossState.P4_SOLES) soles.clear(level);
        if (old == BossState.P4_PELOTA) endBall(level);
        if (old == BossState.P4_ULTIMA) {
            snuff(level);
            him.setInvisible(false);
            cut = -1;
        }
        him.noPhysics = false;
    }

    void clear(ServerLevel level) {
        soles.clear(level);
        endBall(level);
        snuff(level);
    }

    /** (client/dev/ArenaBot) */
    void marks(List<double[]> out) {
        soles.marks(out);
        BossState s = him.getBossState();
        Vec3 c = him.devCentre();
        if (c == null) return;
        if (s == BossState.P4_PELOTA && !waiting && atYou && flight - clock <= LOCK) out.add(new double[]{to.x, to.z, BLAST + 0.3, flight - clock, LOCK - flight + clock});
        if (s == BossState.P4_ULTIMA) {
            if (cut >= 0 && cut <= 20) Jarana.line(out, cutFrom, cutTo, 2.0, Math.max(0, 17 - cut), cut);
            int u = him.ticksInState() - LAST;
            if (u >= 0 && u <= FALLS) out.add(new double[]{cutTo.x, cutTo.z, 6.5, FALLS - u, u});
        }
    }

    /** The candle to be at: lit, not guttering, nearest to {@code to}. */
    @Nullable Vec3 candle(Vec3 to) {
        if (him.getBossState() != BossState.P4_ULTIMA || him.ticksInState() >= LAST || !(him.level() instanceof ServerLevel level)) return null;
        List<BossProp> l = lit(level);
        return l.stream().filter(p -> p.radius() < 1.5F).min(java.util.Comparator.comparingDouble(p -> p.position().distanceToSqr(to))).map(net.minecraft.world.entity.Entity::position).orElse(null);
    }

    /** The ball, coming, for the test player to hit: where it is. */
    @Nullable Vec3 incoming() { return him.getBossState() == BossState.P4_PELOTA && !waiting && atYou && ball != null && him.level() instanceof ServerLevel l && l.getEntity(ball) instanceof BossProp p ? p.position() : null; }
}
