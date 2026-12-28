package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModDamage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Phase three's swordsmanship (2026-12-26, the user: "stray away from simple one line damage attacks", "dark souls level", "a brutal onslaught... THE final boss of the modpack"): no line he runs down and is done with.
 * A string of cuts with the machete of light, each a clip of its own (a wind-up he can sit in for as long as he likes, and the blow), so no two strings have the same time: quick, quick, <b>held</b>.
 * He follows every one of them up, comes down on you out of the air if you run, and every blow leaves something behind it: where you are going, or where you just were.
 *   P3_MACHETE    on foot, on top of you
 *   P3_FLASH      the same out of nowhere: gone, and beside you, behind you, in front of you, a cut each
 */
final class Espada {
    /** Across from his right, from his left, all the way round, and down out of the air. Their clips: sol_<name>_w (held), sol_<name>. */
    enum Blow { R, L, SPIN, DOWN }

    private record Step(Blow blow, int time, boolean gone) {}

    /** The blow's clip is asked for this long before it lands; his feet and his line are set this long before. */
    private static final int LEAD = 4, SET = 7, DROP = 13, AFTER = 3;
    private static final double KEEP = 3.1, REACH = 5.6, ROUND = 5.4, UNDER = 4.6;

    private final PaponBossEntity him;
    private final List<Step> string = new ArrayList<>();
    private int i, clock, acts;
    private Vec3 way = Vec3.ZERO, at = Vec3.ZERO, from = Vec3.ZERO;

    Espada(PaponBossEntity him) { this.him = him; }

    static boolean mine(BossState s) { return s == BossState.P3_MACHETE || s == BossState.P3_FLASH || s == BossState.P4_FILO || s == BossState.P4_TRIO || s == BossState.P4_LOSA; }

    void clear() {
        string.clear();
        i = clock = 0;
        him.act(0);
    }

    // ------------------------------------------------------------------ the strings

    void add(Blow b, int wait, boolean gone) { string.add(new Step(b, wait, gone)); }

    private int held() { return 24 + him.getRandom().nextInt(10); }

    private void compose(boolean gone, boolean away) {
        string.clear();
        var r = him.getRandom();
        if (him.getBossState() == BossState.P4_FILO) {
            // the dead's: on foot, and gone, and out of the air, all in one string; longer by stage
            int st = him.p4Stage();
            for (int k = 0; k < 1 + st; k++) {
                // (more than one of them: every round of it is somebody else's)
                boolean far = k == 0 ? away : him.crowd() || r.nextInt(3) > 0;
                add(k % 2 == 0 ? Blow.R : Blow.L, k == 0 ? 15 : 12, far);
                add(k % 2 == 0 ? Blow.L : Blow.R, 9, false);
                if (r.nextBoolean()) add(Blow.SPIN, r.nextInt(3) == 0 ? held() : 12, false);
                else add(Blow.DOWN, r.nextInt(3) == 0 ? held() : 17, false);
            }
            return;
        }
        if (gone) {
            int n = him.rage() ? 8 : 6;
            for (int k = 0; k < n; k++) add(k % 3 == 2 ? Blow.SPIN : r.nextBoolean() ? Blow.R : Blow.L, k > 0 && r.nextInt(4) == 0 ? 21 : k == 0 ? 13 : 10, true);
            add(Blow.DOWN, 18, false);
            return;
        }
        switch (r.nextInt(4)) {
            case 0 -> { add(Blow.R, 12, false); add(Blow.L, 9, false); add(Blow.R, held(), false); add(Blow.SPIN, 11, false); add(Blow.DOWN, 17, false); }
            case 1 -> { add(Blow.DOWN, 18, false); add(Blow.R, 11, false); add(Blow.L, 9, false); add(Blow.SPIN, held(), false); add(Blow.L, 10, false); }
            case 2 -> { add(Blow.L, 11, false); add(Blow.SPIN, 11, false); add(Blow.DOWN, held(), false); add(Blow.R, 10, false); add(Blow.L, 9, false); }
            default -> { add(Blow.SPIN, 14, false); add(Blow.L, 9, false); add(Blow.R, 9, false); add(Blow.L, held(), false); add(Blow.DOWN, 16, false); }
        }
        if (him.rage()) {
            add(Blow.R, 9, true);
            add(Blow.L, 9, true);
            add(Blow.DOWN, 16, false);
        }
    }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (t == 1) {
            compose(him.getBossState() == BossState.P3_FLASH, target != null && him.distanceTo(target) > 9);
            i = clock = 0;
            Sol.cue(level, him.position(), "machete_light", 2.4F, 1);
            him.say(him.getBossState() == BossState.P3_FLASH ? "p3_flash" : him.getBossState() == BossState.P4_FILO ? "p4_martillo" : "p3_combo", 40);
        }
        // from the storm on a serpent comes down in the middle of it
        if (target != null && him.getBossState() == BossState.P4_FILO && (t == 14 && him.p4Stage() >= 2 || t == 96 && him.p4Stage() >= 3)) him.trio.snap(level, him.prey(level, target), 62);
        him.getNavigation().stop();
        if (target == null || !target.isAlive() || !run(level, target)) {
            him.noPhysics = false;
            him.setBossState(BossState.IDLE);
        }
    }

    /** The next tick of whatever he has been given to do with it. @return whether there was anything. */
    boolean run(ServerLevel level, LivingEntity target) {
        if (i >= string.size()) {
            if (him.act() != 0 && him.getBossState() != BossState.P4_FILO && him.muertosFight()) him.act(0);
            return false;
        }
        Step s = string.get(i);
        clock++;
        int in = s.time - clock, set = s.blow == Blow.DOWN ? DROP : SET;
        // (gone, and there he is, at somebody else)
        if (clock == 1 && s.gone) target = him.another(level, target);
        if (clock == 1) begin(level, target, s);
        if (in >= set && !(s.gone && clock == 1)) {
            // on you: he turns with you, and there is no backing off from him
            him.turnToward(target.position(), 40F);
            if (s.blow != Blow.DOWN) step(target, 1.15);
            else him.setDeltaMovement(him.getDeltaMovement().multiply(0.5, 1, 0.5));
        }
        if (in == set) settle(level, target, s);
        if (in < set && in >= 0) {
            him.face(him.position().add(way.scale(5)));
            if (s.blow == Blow.DOWN) {
                // up over you, and hung there, and down
                double k = 1 - in / (double) DROP, up = k < 0.75 ? 6.5 * Math.sin(k / 0.75 * Math.PI / 2) : 6.5 * (1 - Mth.square((k - 0.75) / 0.25));
                Vec3 flat = from.lerp(at, Math.min(1, k / 0.7));
                him.setDeltaMovement(new Vec3(flat.x, floor() + up, flat.z).subtract(him.position()));
            } else {
                // (into the blow, but never into you: all you saw of it was potato)
                double room = him.distanceTo(target) - KEEP;
                him.setDeltaMovement(way.scale(room <= 0 ? -0.12 : Math.min(room, in < LEAD ? 0.5 : 0.1)).add(0, him.getDeltaMovement().y, 0));
            }
        }
        if (in == LEAD) him.act(++acts << 3 | s.blow.ordinal() << 1 | 1);
        if (in == 0) land(level, target, s);
        if (in <= -AFTER) {
            i++;
            clock = 0;
            // you ran: he does not walk after you
            if (i < string.size() && !string.get(i).gone && string.get(i).blow != Blow.DOWN && him.distanceTo(target) > 8 && him.getBossState() != BossState.P4_LOSA) string.set(i, new Step(Blow.DOWN, 17, false));
        }
        return true;
    }

    private void begin(ServerLevel level, LivingEntity target, Step s) {
        him.act(++acts << 3 | s.blow.ordinal() << 1);
        him.noPhysics = s.blow == Blow.DOWN;
        him.setFlying(s.blow == Blow.DOWN);
        if (!s.gone) return;
        // gone; what he leaves goes off behind you; and there he is, on the side you were running to, at your back, or in your face
        Vec3 was = foot(), p = him.predict(target, 7), run = p.subtract(target.position()).multiply(1, 0, 1);
        Fx.flash(level, him.position().add(0, 1.2, 0), 2F);
        if (!him.muertosFight()) him.jarana().burst(level, was, 20, 2.6, 0.2F, Jarana.GOLD);
        run = run.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0, target.getYRot()) : run.normalize();
        Vec3 to = in(p.add(run.yRot(new float[]{0, 0.7F, -0.7F, 3.14F}[him.getRandom().nextInt(4)]).scale(3.3)));
        him.setPos(to.x, floor(), to.z);
        him.setDeltaMovement(Vec3.ZERO);
        him.face(target.position());
        Fx.flash(level, him.position().add(0, 1.2, 0), 2.4F);
        Fx.shock(level, foot(), 2.6F, Sol.WHITE);
        Sol.cue(level, him.position(), "sun_dash", 2.2F, 1 + 0.04F * i);
    }

    private void settle(ServerLevel level, LivingEntity target, Step s) {
        way = Vec3.directionFromRotation(0, him.getYRot());
        from = him.position();
        switch (s.blow) {
            case DOWN -> {
                at = in(him.predict(target, 9));
                Fx.warnClosing(level, at, (float) UNDER, Fx.DANGER, DROP);
            }
            case SPIN -> Fx.warnClosing(level, foot(), (float) ROUND, Fx.DANGER, SET);
            default -> { for (int k = -2; k <= 2; k++) Fx.warnClosing(level, foot().add(way.yRot(k * 0.55F).scale(3.4)), 2F, Fx.DANGER, SET); }
        }
    }

    private void land(ServerLevel level, LivingEntity target, Step s) {
        Vec3 foot = foot();
        boolean last = i == string.size() - 1;
        switch (s.blow) {
            case R, L -> {
                for (LivingEntity e : him.inCone(level, him.position().add(0, 1, 0), way, REACH, 85)) if (him.strike(e, 9F, ModDamage.DEMIGOD, true)) toss(e, way.scale(0.25), 0.2);
                Fx.slash(level, him.position().add(0, 1.3, 0).add(way.scale(1.8)), him.getYRot(), 6.5F, Sol.GOLD);
                Sol.cue(level, foot, "machete_cut", 2.8F, s.blow == Blow.R ? 1 : 1.1F);
                PaponNetwork.shake(level, foot, 20, 0.35F, 6);
                // where you are off to
                if (!him.muertosFight()) him.jarana().burst(level, in(him.predict(target, 13)), 14, 2.4, 0.2F, Jarana.RED);
            }
            case SPIN -> {
                for (LivingEntity e : near(level, him.position(), ROUND)) if (him.strike(e, 11F, ModDamage.DEMIGOD, true)) toss(e, away(e).scale(0.5), him.getBossState() == BossState.P4_TRIO ? 0.95 : 0.35);
                for (int k = 0; k < 3; k++) Fx.slash(level, him.position().add(0, 1.2, 0), him.getYRot() + 120 * k, 7F, k == 0 ? Sol.WHITE : Sol.GOLD);
                Sol.cue(level, foot, "machete_cut", 3.2F, 0.82F);
                PaponNetwork.shake(level, foot, 26, 0.5F, 8);
                // out of its way is into the next one
                if (!him.muertosFight()) for (int k = 0; k < 11; k++) burst(level, foot.add(Math.cos(k * 0.571) * 7.6, 0, Math.sin(k * 0.571) * 7.6), 14, 2.1, 0.2F, Jarana.GOLD);
            }
            case DOWN -> {
                him.noPhysics = false;
                him.setFlying(false);
                him.setPos(at.x, floor(), at.z);
                him.setDeltaMovement(Vec3.ZERO);
                for (LivingEntity e : near(level, at, UNDER)) if (him.strike(e, 14F, ModDamage.DEMIGOD, true)) toss(e, away(e).scale(0.4), 0.7);
                Fx.land(level, at, 7);
                Fx.chunks(level, at.add(0, 0.4, 0), 26, 0.55F, 0xE8CF94, 1);
                for (int k = 0; k < 8; k++) Fx.jet(level, at.add(Math.cos(k * 0.785) * 2, 0.1, Math.sin(k * 0.785) * 2), new Vec3(0, 0.8, 0), 1.6F, k % 2 == 0 ? Sol.WHITE : Sol.GOLD);
                Sol.cue(level, at, "machete_down", 3.4F, 1);
                PaponNetwork.shake(level, at, 40, 0.9F, 14);
                PaponNetwork.impact(level, at, 1.3F, Sol.GOLD);
                him.mashRing(level, at, 0.55);
                if (!him.muertosFight() && (last || him.rage())) him.jarana().bloom(level, at, 14, him.rage() ? 5 : 4, 0.2F, Jarana.RED);
                if (last) him.crowdReact(level, CrowdMood.ROAR, 50);
            }
        }
    }

    // ------------------------------------------------------------------ what they share

    private void burst(ServerLevel level, Vec3 p, int in, double r, float share, int colour) { if (him.onSand(p, 0.6)) him.jarana().burst(level, p, in, r, share, colour); }

    private double floor() {
        Vec3 c = him.devCentre();
        if (him.getBossState() == BossState.P4_LOSA && him.losa.top() != null) return him.losa.top();
        return c != null ? c.y : him.groundY(him.position());
    }

    private Vec3 foot() { return new Vec3(him.getX(), floor(), him.getZ()); }

    private Vec3 in(Vec3 p) {
        if (him.getBossState() == BossState.P4_LOSA) return him.losa.in(p);
        if (him.muertosFight()) return him.sand(p, 1.5);
        Vec3 c = him.devCentre();
        Vec3 q = c == null ? p : Bronca.inside(c, p, 1.5);
        return new Vec3(q.x, floor(), q.z);
    }

    private void step(LivingEntity target, double most) {
        Vec3 d = target.position().subtract(him.position()).multiply(1, 0, 1);
        double l = d.length();
        him.setDeltaMovement(l < 0.01 ? Vec3.ZERO : d.scale(Mth.clamp((l - KEEP) * 0.45, -0.3, most) / l).add(0, him.getDeltaMovement().y, 0));
    }

    private Vec3 away(LivingEntity e) {
        Vec3 o = e.position().subtract(him.position()).multiply(1, 0, 1);
        return o.lengthSqr() < 1e-4 ? way : o.normalize();
    }

    private static void toss(LivingEntity e, Vec3 v, double up) {
        e.setDeltaMovement(v.x, up, v.z);
        e.hurtMarked = true;
    }

    private List<LivingEntity> near(ServerLevel level, Vec3 p, double r) {
        List<LivingEntity> out = level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(r + 1, 4, r + 1), him::hittable);
        out.removeIf(e -> Math.hypot(e.getX() - p.x, e.getZ() - p.z) > r + e.getBbWidth() / 2);
        return out;
    }

    /** (client/dev/ArenaBot) */
    void marks(List<double[]> out) {
        if (!mine(him.getBossState()) || i >= string.size()) return;
        Step s = string.get(i);
        int in = s.time - clock, set = s.blow == Blow.DOWN ? DROP : SET;
        if (in > set || in < 0) return;
        if (s.blow == Blow.DOWN) out.add(new double[]{at.x, at.z, UNDER, in, set - in});
        else if (s.blow == Blow.SPIN) out.add(new double[]{him.getX(), him.getZ(), ROUND, in, set - in});
        else for (int k = -2; k <= 2; k++) {
            Vec3 q = him.position().add(way.yRot(k * 0.55F).scale(3.4));
            out.add(new double[]{q.x, q.z, 2.3, in, set - in});
        }
    }
}
