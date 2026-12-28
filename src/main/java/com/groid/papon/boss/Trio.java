package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Phase four's pressure (2026-12-27, the user: no "things moving from left to right in a line", no loose marks on the floor): the three of them at once, one combination after another. His machete, El Gigante's
 * hands and a serpent out of the sky at your back, each blow into where the last one sent you, never two in the same moment: every one of them can be got away from, and away from it is where the next is.
 */
final class Trio {
    /** A serpent striking: which, where on its path it left its orbit, when its jaws shut, where. */
    private static final class Snap {
        final int k;
        final double s0;
        final LivingEntity at;
        long shuts;
        Vec3 bite, in;
        boolean set;
        final Set<Integer> hit = new HashSet<>();

        Snap(int k, double s0, LivingEntity at) {
            this.k = k;
            this.s0 = s0;
            this.at = at;
        }
    }

    /** Its jaws take this much floor; it stops following you so long before they shut; its neck is this thick after. */
    static final double BITE = 4.4, NECK = 3.2;
    private static final int LOCK = 17, KINDS = 4, MORE = 6, JADE = 0x52FF84;

    private final PaponBossEntity him;
    private final List<Snap> snaps = new ArrayList<>();
    private int kind = -1, end, chain, from;
    @Nullable private java.util.UUID rest;

    Trio(PaponBossEntity him) { this.him = him; }

    /** All of them are there for it. */
    boolean ready(ServerLevel level) {
        SpiritGiantEntity g = him.giant(level);
        return him.devCentre() != null && snaps.isEmpty() && g != null && (g.act() == SpiritGiantEntity.IDLE || g.act() == SpiritGiantEntity.HEED);
    }

    void clear() { snaps.clear(); }

    boolean busy() { return !snaps.isEmpty(); }

    // ------------------------------------------------------------------ the combinations

    void tick(ServerLevel level, @Nullable LivingEntity target, int ticks) {
        SpiritGiantEntity g = him.giant(level);
        int st = Math.max(1, him.p4Stage());
        if (ticks == 1) {
            from = 0;
            chain = 0;
        }
        int t = ticks - from;
        if (t == 1) {
            int was = kind;
            do kind = him.getRandom().nextInt(st >= 2 ? MORE : KINDS); while (kind == was);
            rest = target == null ? null : him.prey(level, target).getUUID();
            him.espada().clear();
            if (him.getRandom().nextInt(3) > 0) him.say("p4_crush", 40);
            end = 130;
        }
        if (target == null || !target.isAlive()) {
            finish();
            return;
        }
        switch (kind) {
            // up into the air off his blade, and its hand is already on its way round
            case 0 -> {
                blow(t, 14, Espada.Blow.R, false);
                blow(t, 23, Espada.Blow.L, false);
                blow(t, 37, Espada.Blow.SPIN, false);
                if (t == 26) hand(level, g, second(level, target), 0);
                if (t == 6) snap(level, second(level, target), 76 - t);
                blow(t, 94, Espada.Blow.DOWN, false);
                end = 104;
            }
            // both hands down, him out of the dust; one more, him off the back of it, and the jaws
            case 1 -> {
                if (t == 4) hand(level, g, second(level, target), 2);
                blow(t, 47, Espada.Blow.R, true);
                blow(t, 56, Espada.Blow.L, false);
                if (t == 64) hand(level, g, second(level, target), 1);
                blow(t, 100, Espada.Blow.DOWN, false);
                if (t == 50) snap(level, second(level, target), 116 - t);
                blow(t, 130, Espada.Blow.SPIN, true);
                end = 138;
            }
            // its palms shut on you, and he is waiting on the way out
            case 2 -> {
                if (t == 4) hand(level, g, second(level, target), 3);
                blow(t, 48, Espada.Blow.DOWN, false);
                blow(t, 62, Espada.Blow.R, true);
                blow(t, 71, Espada.Blow.L, false);
                if (t == 22) snap(level, second(level, target), 86 - t);
                if (t == 71) hand(level, g, second(level, target), 0);
                blow(t, 114, Espada.Blow.SPIN, true);
                end = 122;
            }
            // its palms, out of them into a serpent's shadow, its hand round after you, and the other serpent
            case 4 -> {
                if (t == 4) hand(level, g, second(level, target), 3);
                if (t == 8) snap(level, second(level, target), 74 - t);
                blow(t, 48, Espada.Blow.R, true);
                blow(t, 57, Espada.Blow.L, false);
                if (t == 60) hand(level, g, second(level, target), 0);
                if (t == 50) snap(level, target, 112 - t);
                blow(t, 100, Espada.Blow.SPIN, true);
                blow(t, 113, Espada.Blow.L, false);
                blow(t, 131, Espada.Blow.DOWN, false);
                end = 138;
            }
            // a serpent out of the sky with him right behind it, both hands, and round again
            case 5 -> {
                if (t == 2) snap(level, second(level, target), 52 - t);
                blow(t, 20, Espada.Blow.R, true);
                blow(t, 29, Espada.Blow.L, false);
                blow(t, 41, Espada.Blow.SPIN, false);
                if (t == 34) hand(level, g, second(level, target), 2);
                if (t == 58) snap(level, target, 120 - t);
                blow(t, 90, Espada.Blow.DOWN, false);
                if (t == 94) hand(level, g, second(level, target), 1);
                blow(t, 108, Espada.Blow.R, true);
                blow(t, 117, Espada.Blow.L, false);
                blow(t, 140, Espada.Blow.SPIN, true);
                end = 147;
            }
            // driven back onto its chest as it comes through the floor
            default -> {
                blow(t, 14, Espada.Blow.R, true);
                blow(t, 23, Espada.Blow.L, false);
                blow(t, 32, Espada.Blow.R, false);
                if (t == 16) hand(level, g, second(level, target), 4);
                if (t == 12) snap(level, second(level, target), 78 - t);
                if (t == 92) hand(level, g, second(level, target), 2);
                blow(t, 108, Espada.Blow.L, true);
                blow(t, 140, Espada.Blow.DOWN, false);
                end = 148;
            }
        }
        // the end of the world: the other serpent as well
        if (st >= 3 && t == end - 74) snap(level, him.prey(level, target), 62);
        if (!him.espada().run(level, target)) prowl(target);
        if (t < end) return;
        // from the storm on they do not always stop at one
        if (chain < st - 1 && him.getRandom().nextInt(10) < (st >= 3 ? 7 : 5) && g != null && !him.turning()) {
            chain++;
            from = ticks;
            him.another(level, target);
        } else finish();
    }

    /** The one El Gigante and the serpents are at in it: somebody else than he is, while there is anybody. */
    private LivingEntity second(ServerLevel level, LivingEntity target) {
        return rest != null && level.getEntity(rest) instanceof net.minecraft.server.level.ServerPlayer p && p.isAlive() && !p.isSpectator() ? p : target;
    }

    private void finish() {
        him.noPhysics = false;
        him.setFlying(false);
        him.setBossState(BossState.IDLE);
    }

    /** Between his blows: round you, just out of reach. */
    private void prowl(LivingEntity target) {
        him.setFlying(false);
        him.noPhysics = false;
        him.turnToward(target.position(), 30F);
        Vec3 d = target.position().subtract(him.position()).multiply(1, 0, 1);
        double l = Math.max(0.01, d.length());
        Vec3 in = d.scale(1 / l), side = new Vec3(-in.z, 0, in.x);
        him.setDeltaMovement(in.scale(Mth.clamp((l - 7) * 0.2, -0.3, 0.7)).add(side.scale(0.25)).add(0, him.getDeltaMovement().y, 0));
    }

    /** One of his: it lands on tick {@code land}. */
    private void blow(int t, int land, Espada.Blow b, boolean gone) {
        int in = b == Espada.Blow.DOWN ? 18 : gone ? 13 : 10;
        if (t == land - in) him.espada().add(b, in, gone);
    }

    /** One of El Gigante's: 0 a sweep, 1 a hand, 2 both, 3 its palms, 4 all of it. */
    private void hand(ServerLevel level, @Nullable SpiritGiantEntity g, LivingEntity target, int which) {
        if (g == null || g.act() != SpiritGiantEntity.IDLE) return;
        boolean right = target.position().subtract(g.base()).dot(g.right()) > 0;
        switch (which) {
            case 0 -> him.giantSwipe(g, target, right ? SpiritGiantEntity.SWIPE_R : SpiritGiantEntity.SWIPE_L);
            case 1 -> him.giantSlam(level, g, target, false);
            case 2 -> him.giantSlam(level, g, target, true);
            case 3 -> { if (g.hasHands()) him.gigante().clapOnce(level, g, target); else him.giantSwipe(g, target, SpiritGiantEntity.SWIPE_L); }
            default -> him.giantLunge(level, g, target);
        }
    }

    // ------------------------------------------------------------------ the serpents

    /** One of them out of the sky at your back, its jaws shutting in about {@code in} ticks: down through you and on through the floor. */
    boolean snap(ServerLevel level, LivingEntity target, int in) {
        for (int k = 0; k < 2; k++) {
            SkySerpentEntity sp = him.serpent(level, k);
            if (sp == null || sp.busy() || !free(k)) continue;
            Snap s = new Snap(k, sp.head(0) + 6, target);
            aim(sp, s, level);
            // (it cannot be here sooner than it can fly)
            if (s.shuts - level.getGameTime() < in) {
                double wait = (in - (s.shuts - level.getGameTime())) * SkySerpentEntity.SPEED;
                Snap late = new Snap(k, s.s0 + wait, target);
                aim(sp, late, level);
                s = late;
            }
            snaps.add(s);
            return true;
        }
        return false;
    }

    private boolean free(int k) { return snaps.stream().noneMatch(s -> s.k == k); }

    private void aim(SkySerpentEntity sp, Snap s, ServerLevel level) {
        Vec3 p = him.sand(s.at.position().add(s.at instanceof net.minecraft.server.level.ServerPlayer ? him.predict(s.at, 5).subtract(s.at.position()) : Vec3.ZERO), 2);
        Vec3 look = Vec3.directionFromRotation(0, s.at.getYRot());
        // (from behind you, its shadow going over your head)
        if (s.in == null) s.in = look;
        s.in = s.in.lerp(look, 0.12);
        s.in = s.in.lengthSqr() < 0.01 ? look : s.in.normalize();
        Soles soles = him.mictlan.soles();
        Vec3 shelter = soles.shelter();
        if (shelter != null) {
            // (never through the one place there is to stand)
            Vec3 off = p.subtract(shelter).multiply(1, 0, 1);
            double clear = Soles.HOLE + BITE + 2;
            if (off.length() < clear) p = shelter.add((off.lengthSqr() < 0.01 ? s.in : off.normalize()).scale(clear)).with(net.minecraft.core.Direction.Axis.Y, p.y);
        } else if (soles.swimming()) p = p.add(s.in.yRot(s.k == 0 ? 1.57F : -1.57F).scale(2.4));          // (up to your neck in it you are slow: to one side of you, and seen for longer)
        s.bite = p;
        s.shuts = level.getGameTime() + sp.snap(p.subtract(s.in.scale(9)).add(0, 16, 0), p.add(s.in.scale(0.6)).add(0, 0.5, 0), s.s0);
    }

    /** All the time, whatever he is doing: a serpent on its way does not stop. */
    void always(ServerLevel level) {
        long now = level.getGameTime();
        snaps.removeIf(s -> {
            SkySerpentEntity sp = him.serpent(level, s.k);
            if (sp == null || now > s.shuts + 110) return true;
            int in = (int) (s.shuts - now);
            int lock = him.mictlan.soles().swimming() ? 32 : LOCK;
            if (in > lock && !s.set && now % 2 == 0 && s.at.isAlive()) aim(sp, s, level);
            if (in == LOCK + 12) sp.roar();
            if (in <= lock && !s.set) {
                s.set = true;
                Fx.warnClosing(level, s.bite, (float) BITE, JADE, Math.max(1, in));
                level.playSound(null, s.bite.x, s.bite.y + 8, s.bite.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 1.3F);
            }
            if (in == 0) {
                Fx.chunks(level, s.bite.add(0, 0.5, 0), 40, 0.8F, 0x3A3046, 1.6);
                Fx.shock(level, s.bite, 9F, JADE);
                PaponNetwork.shake(level, s.bite, 60, 1.0F, 16);
                PaponNetwork.impact(level, s.bite, 2, JADE);
                level.playSound(null, s.bite.x, s.bite.y, s.bite.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.6F);
                level.playSound(null, s.bite.x, s.bite.y, s.bite.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 5.0F, 0.4F);
            }
            // the jaws; and its neck, going down through the floor behind them
            if (in <= 0 && in > -100) for (LivingEntity e : him.victims(level, 120)) {
                // (it comes down on a slant, from behind you: where it is at the height of your eyes, not where it goes through the floor)
                Vec3 it = in > -4 ? s.bite : s.bite.subtract(s.in.scale(Mth.clamp(e.getEyeY() - s.bite.y, 0, 15) * 0.62));
                double d = Math.hypot(e.getX() - it.x, e.getZ() - it.z);
                if (e.getY() > s.bite.y + 14 || d > (in > -4 ? BITE : NECK) + e.getBbWidth() / 2) continue;
                // (it is as solid as a tower: never inside it)
                if (in <= -4) him.drag(e, (d < 0.1 ? s.in : new Vec3((e.getX() - it.x) / d, 0, (e.getZ() - it.z) / d)).scale(0.12 + 0.12 * Math.max(0, NECK - d)));
                if (s.hit.contains(e.getId())) continue;
                s.hit.add(e.getId());
                if (!him.deadHit(e, in > -4 ? 0.26F : 0.08F)) continue;
                Vec3 out = d < 0.1 ? s.in : new Vec3((e.getX() - it.x) / d, 0, (e.getZ() - it.z) / d);
                him.fling(e, out.scale(1.1).add(0, 0.7, 0));
            }
            if (in < 0 && in > -100 && in % 5 == 0) Fx.dust(level, s.bite, 3.4, 8);
            return false;
        });
    }

    /** (client/dev/ArenaBot) */
    void marks(List<double[]> out, long now) {
        for (Snap s : new ArrayList<>(snaps)) {
            if (!s.set) continue;
            int in = (int) (s.shuts - now);
            if (in >= -4) out.add(new double[]{s.bite.x, s.bite.z, BITE + 0.2, Math.max(0, in), (him.mictlan.soles().swimming() ? 32 : LOCK) - in});
            else if (in > -100) for (int k = 0; k <= 20; k += 5) out.add(new double[]{s.bite.x, s.bite.z, NECK + 0.4, k, 20});
        }
    }
}
