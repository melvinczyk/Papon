package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Inside the serpent (2026-12-27, the user's pick): the two serpents fused into one, wound round you and pulled tight; its living body is the wall, and the floor inside it goes to acid (2026-12-27, the user: "so it forces the player to have to climb it"), and rises. The way out is up
 * its back, to him, sitting on its head. It bucks (jump what runs down it) and it rolls (run against it). Get to him and the two of them come apart under him.
 */
final class Viva {
    private static final int JADE = 0x52FF84, LIME = 0xB4F02C, FUME = 0xA8D860, COOLDOWN = 2200;

    private final PaponBossEntity him;
    @Nullable private VivaEntity it;
    private final Map<Integer, Integer> hurt = new HashMap<>();
    /** How far up it each of you has been: what throws you back never takes you further. */
    private final Map<Integer, Double> climbed = new HashMap<>();
    private int cd = 1200;

    Viva(PaponBossEntity him) { this.him = him; }

    boolean ready(ServerLevel level) { return cd <= 0 && him.devCentre() != null && !him.trio.busy() && him.serpent(level, 0) != null && him.serpent(level, 1) != null; }

    void cool() { if (cd > 0) cd--; }

    void start() { cd = COOLDOWN; }

    void clear(ServerLevel level) {
        if (it != null) it.discard();
        it = null;
        hurt.clear();
        climbed.clear();
    }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (t == 1) {
            clear(level);
            if (target == null) {
                him.setBossState(BossState.IDLE);
                return;
            }
            Vec3 c = him.sand(target.position(), VivaEntity.R + 5);
            c = new Vec3(Math.floor(c.x) + 0.5, him.deadFloor(), Math.floor(c.z) + 0.5);
            it = VivaEntity.create(level, c, him.getRandom().nextDouble() * Math.PI * 2, him.getRandom().nextBoolean() ? 1 : -1);
            level.addFreshEntity(it);
            him.act(0);
            him.say("p4_fusion", 60);
            for (int k = 0; k < 2; k++) if (him.serpent(level, k) != null) him.serpent(level, k).roar();
            Vec3 at = it.at(0, 0);
            Fx.flash(level, at.add(0, 4, 0), 9F);
            Fx.chunks(level, at.add(0, 3, 0), 70, 1F, 0x3A3046, 2);
            Fx.shock(level, at.add(0, 3, 0), 16F, JADE);
            him.crowdReact(level, CrowdMood.GASP, 70);
        }
        if (it == null || !it.isAlive() || target == null || t >= VivaEntity.LAST) {
            over(level, false);
            return;
        }
        float at = it.time(0);
        int k = (int) at;
        // he rides its head
        double nose = Math.min(VivaEntity.snout(at), VivaEntity.LONG + VivaEntity.HEAD) - 7;
        Vec3 seat = it.at(nose, at).add(0, VivaEntity.BACK + 0.9, 0);
        him.noPhysics = true;
        him.setFlying(true);
        if (him.position().distanceTo(seat) > 14 && k < 20) him.setDeltaMovement(seat.subtract(him.position()).scale(0.2));
        else {
            him.setDeltaMovement(Vec3.ZERO);
            him.setPos(seat.x, seat.y, seat.z);
        }
        him.turnToward(target.position(), 30);
        List<Player> all = Jarana.all(level, him);
        Vec3 c = it.position();
        if (k < VivaEntity.ROUND) {
            if (k % 6 == 0) PaponNetwork.shake(level, c, 100, 0.45F, 9);
            if (k % 16 == 0) sound(level, it.at(nose, at), SoundEvents.ENDER_DRAGON_GROWL, 6, 0.6F);
            Fx.dust(level, it.at(Math.min(nose, 6), at).add(0, 2, 0), 5, 4);
        }
        // whoever is in it stays in it, whoever is out of it comes in, and it closes
        if (k < VivaEntity.ROAD) for (Player p : all) {
            Vec3 in = c.subtract(p.position()).multiply(1, 0, 1);
            double far = in.length(), room = VivaEntity.radius(at) - VivaEntity.WIDE - 1.9;
            if (far > room) him.drag(p, in.normalize().scale(Math.min(0.55, 0.14 + 0.1 * (far - room))));
        }
        if (k == VivaEntity.SHUT) {
            sound(level, c, SoundEvents.GENERIC_EXPLODE, 6, 0.5F);
            sound(level, c, SoundEvents.WARDEN_ROAR, 8, 0.5F);
            PaponNetwork.shake(level, c, 100, 1F, 16);
            PaponNetwork.impact(level, c, 1.6F, JADE);
        }
        if (k == VivaEntity.ROAD) {
            it.lay(true);
            // (nobody shut inside it as it goes hard)
            for (Player p : level.players()) {
                double[] o = it.on(p.getX(), p.getZ());
                double up = c.y + VivaEntity.back(o[0]);
                if (!p.isSpectator() && Math.abs(o[1]) < VivaEntity.WIDE * VivaEntity.girth(o[0]) + 0.3 && p.getY() < up && p.getY() > up - 6) p.teleportTo(p.getX(), up + 0.05, p.getZ());
            }
        }
        if (k < VivaEntity.ROAD) return;
        double acid = VivaEntity.acid(at);
        for (Player p : all) {
            p.fallDistance = 0;
            double[] o = it.on(p.getX(), p.getZ());
            double y = p.getY() - c.y;
            boolean up = it.carries(p.position(), at);
            if (up) climbed.merge(p.getId(), o[0], Math::max);
            // there he is
            if (up && o[0] > VivaEntity.LONG - 8) {
                over(level, true);
                return;
            }
            // what runs down its back
            if (up && VivaEntity.buck(o[0], at) > 0.7 && y < VivaEntity.back(o[0]) + 0.6 && again(p, 30) && him.deadHit(p, 0.16F)) {
                // back the way you came, and still on it if you mind your feet (thrown inward it was the fire, and all of it to run again)
                him.fling(p, it.along(p.getX(), p.getZ()).scale(-0.75).add(0, 0.5, 0));
                Fx.shock(level, p.position(), 3F, JADE);
            }
            if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) > 26) him.drag(p, c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.3));
            if (k < VivaEntity.FULL) {
                // the floor going from under you: it eats at you, and shoves you on toward the tail
                if (up || y > 0.9 || !it.covers(p.getX(), p.getZ(), at)) continue;
                Vec3 on = it.foot().subtract(p.position()).multiply(1, 0, 1);
                if (on.lengthSqr() > 1) him.drag(p, on.normalize().scale(0.07));
                if (again(p, 12) && him.deadHit(p, 0.07F)) splash(level, p.position(), 0.8F);
            } else if (y < acid + 0.1 && !up && Math.hypot(p.getX() - c.x, p.getZ() - c.z) < VivaEntity.SPILT && again(p, 24)) spat(level, p, at, o[0]);
            else if (y < acid + 0.2 && again(p, 16)) {
                him.deadHit(p, 0.09F);
                splash(level, p.position(), 0.8F);
            }
        }
        for (int b : VivaEntity.BUCKS) if (k == b) {
            sound(level, seat, SoundEvents.ENDER_DRAGON_GROWL, 8, 0.85F);
            sound(level, seat, SoundEvents.RAVAGER_ROAR, 6, 0.5F);
        }
        for (int[] r : VivaEntity.ROLLS) if (k == r[0] - 8) sound(level, seat, SoundEvents.WARDEN_ANGRY, 8, 0.5F);
        if (k == VivaEntity.ACID) {
            him.say("p4_chaos1", 50);
            sound(level, c, SoundEvents.LAVA_EXTINGUISH, 8, 0.4F);
            sound(level, c, SoundEvents.WARDEN_DIG, 6, 0.6F);
            PaponNetwork.shake(level, c, 100, 0.5F, 40);
        }
        if (k == VivaEntity.FULL) {
            sound(level, c, SoundEvents.LAVA_EXTINGUISH, 8, 0.5F);
            PaponNetwork.shake(level, c, 100, 0.6F, 24);
        }
        if (k % 14 == 0) sound(level, c.add(0, acid, 0), SoundEvents.LAVA_AMBIENT, 5, 0.6F);
        if (k % 22 == 0) sound(level, c.add(0, acid, 0), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 5, 0.6F);
        if (acid > 0 && k % 2 == 0) {
            double a = him.getRandom().nextDouble() * Math.PI * 2, r = 16 * Math.sqrt(him.getRandom().nextDouble());
            Vec3 p = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (it.covers(p.x, p.z, at)) {
                p = p.add(0, acid, 0);
                if (k % 10 == 0) splash(level, p, 1.4F);
                else Fx.mist(level, p.add(0, 0.4, 0), new Vec3(0, 0.09, 0), 1.3F, FUME, 34);
            }
        }
    }

    /** It leaps up where something goes in, or comes up out of it. */
    private static void splash(ServerLevel level, Vec3 at, float size) {
        Fx.chunks(level, at.add(0, 0.3, 0), (int) (9 * size), 0.3F * size, LIME, 0.55);
        Fx.mist(level, at.add(0, 0.6, 0), new Vec3(0, 0.12, 0), 1.6F * size, FUME, 26);
        sound(level, at, SoundEvents.LAVA_EXTINGUISH, 1.6F, 1.1F);
    }

    /** Into the acid: it burns, and it throws you up out of it, onto its back a little behind where you came off (at the bottom of it it was one burn after another till the end, and no way back up). */
    private void spat(ServerLevel level, Player p, float at, double u) {
        him.deadHit(p, 0.12F);
        splash(level, p.position(), 2F);
        // (its angle on the floor is not how far you have come: under its head it threw you nearly there)
        Vec3 to = perch(at, Math.min(u, climbed.getOrDefault(p.getId(), 0.0)) - 9);
        Vec3 up = it.along(to.x, to.z);
        p.stopRiding();
        p.teleportTo(to.x, to.y, to.z);
        p.setDeltaMovement(up.scale(0.12).add(0, 0.35, 0));
        p.hurtMarked = true;
        p.fallDistance = 0;
        Fx.flash(level, to.add(0, 1, 0), 3F);
        splash(level, to, 1.4F);
    }

    /** On its back, {@code u} along or as much further up as the acid asks for. */
    private Vec3 perch(float at, double u) {
        double dry = (VivaEntity.acid(at) + 2.2) / VivaEntity.UP * VivaEntity.LONG;
        return it.top(Math.min(VivaEntity.LONG - 9, Math.max(3, Math.max(u, dry))), 200).add(0, 0.1, 0);
    }

    /** Where somebody who comes back into the fight now should stand, or null: anywhere. */
    @Nullable Vec3 way() { return it == null || !it.isAlive() ? null : it.time(0) < VivaEntity.ROAD ? it.position() : perch(it.time(0), 3); }

    private boolean again(LivingEntity e, int every) {
        if (him.tickCount - hurt.getOrDefault(e.getId(), -999) < every) return false;
        hurt.put(e.getId(), him.tickCount);
        return true;
    }

    private void over(ServerLevel level, boolean won) {
        Vec3 c = it == null ? him.position() : it.position();
        if (it != null) {
            float at = it.time(0);
            for (double u = 0; u < VivaEntity.LONG + VivaEntity.HEAD; u += 9) {
                Fx.flash(level, it.at(u, at), won ? 6F : 3F);
                Fx.chunks(level, it.at(u, at), 12, 0.8F, u % 18 < 9 ? 0x2F9A3C : 0xE2A92C, 1.3);
            }
            Fx.shock(level, c, 26F, JADE);
            PaponNetwork.shake(level, c, 130, won ? 1.4F : 0.8F, 26);
            PaponNetwork.impact(level, c, won ? 3 : 1.6F, JADE);
            sound(level, c, SoundEvents.GENERIC_EXPLODE, 9, 0.5F);
            if (won) sound(level, c, SoundEvents.ENDER_DRAGON_DEATH, 5, 1.2F);
        }
        clear(level);
        him.noPhysics = false;
        him.setFlying(false);
        if (!won) {
            him.setBossState(BossState.IDLE);
            return;
        }
        // off its head with what is left of it
        him.setPos(c.x, c.y + 0.1, c.z);
        him.feelsIt(level);
    }

    @Nullable VivaEntity it() { return it; }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }
}
