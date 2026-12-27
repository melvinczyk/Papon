package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El Camino de Cempasuchil (made again 2026-12-27): the marigolds bloom from your feet all the way to him at the far end, the dead rise everywhere else, and the road dies behind you: run it. He blows it
 * to pieces ahead of you (jump what is gone). Get to him before it is all gone and he is yours. (Before: a road to stand on, anywhere on it.) Its sums are Fiesta's, the same on both sides.
 */
final class Camino {
    private final PaponBossEntity him;
    /** What the synced seed says: a throw of the dice, and where it starts. */
    int seed;

    Camino(PaponBossEntity him) { this.him = him; }

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.p4Center();
        double floor = him.deadFloor(), a = him.fieldA(), b = him.fieldB();
        List<Player> all = Jarana.all(level, him);
        // (whoever he had his eye on may be out of his sight at the far end of a bowl this size)
        if (target == null && !all.isEmpty()) target = all.get(0);
        if (t == 1) {
            seed = Fiesta.caminoSeed(him.getRandom().nextInt(1 << 10), target == null ? 0 : target.getX() - c.x, target == null ? 0 : target.getZ() - c.z, a, b);
            him.seed(seed);
            him.say("p4_cempasuchil", 60);
            sound(level, c.add(0, 2, 0), SoundEvents.AZALEA_LEAVES_PLACE, 6, 0.6F);
        }
        if (target == null || all.isEmpty()) {
            if (t > 5) him.setBossState(BossState.IDLE);
            return;
        }
        double[][] path = Fiesta.camino(seed, a, b);
        double[] end = path[path.length - 1], last = path[path.length - 5];
        Vec3 home = new Vec3(c.x + end[0], floor, c.z + end[1]), out = new Vec3(end[0] - last[0], 0, end[1] - last[1]).normalize();
        him.flyTo(home.add(out.scale(2.4)).add(0, 1.4 + 0.3 * Math.sin(t * 0.1), 0), 1.2);
        him.face(target.position());
        if (t == Fiesta.CAMINO_FLOOD) {
            sound(level, c.add(0, 2, 0), SoundEvents.SOUL_ESCAPE, 6, 0.4F);
            sound(level, c.add(0, 2, 0), SoundEvents.WARDEN_EMERGE, 6, 0.6F);
            him.crowdReact(level, CrowdMood.GASP, 30);
        }
        if (t > Fiesta.CAMINO_FLOOD && t < Fiesta.CAMINO_DRAIN && t % 8 == 0) {
            double g = him.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(him.getRandom().nextDouble());
            sound(level, new Vec3(c.x + Math.cos(g) * a * r, floor, c.z + Math.sin(g) * b * r), SoundEvents.SOUL_ESCAPE, 3, 0.5F + 0.3F * him.getRandom().nextFloat());
        }
        // a skull for every piece of it he blows away
        int[] gaps = Fiesta.caminoGaps(seed, path.length);
        for (int g : gaps) {
            int at = Fiesta.gapAt(g);
            Vec3 hole = new Vec3(c.x + path[g][0], floor, c.z + path[g][1]);
            if (t == at - 22) {
                BossProp skull = BossProp.create(level, BossProp.Kind.CALAVERA, him, him.position().add(0, 2, 0)).toss(hole.add(0, 0.4, 0), 22);
                skull.life(22);
                level.addFreshEntity(skull);
                sound(level, him.position(), SoundEvents.WITHER_SHOOT, 3, 0.7F);
            }
            if (t != at) continue;
            Fx.blast(level, hole.add(0, 0.6, 0), 3.4F);
            Fx.chunks(level, hole.add(0, 0.5, 0), 26, 0.35F, 0xFF9618, 1);
            sound(level, hole, SoundEvents.GENERIC_EXPLODE, 4, 0.9F);
            PaponNetwork.shake(level, hole, 40, 0.5F, 9);
            for (Player p : all) if (Mth.square(p.getX() - hole.x) + Mth.square(p.getZ() - hole.z) < 2.6 * 2.6 && p.getY() < floor + 2.5 && him.deadHit(p, 0.14F)) him.fling(p, new Vec3(0, 0.6, 0));
        }
        if (Fiesta.flood(t) >= 1 && t % 5 == 0) for (Player p : all) {
            if (p.getY() > floor + 0.5 || Fiesta.onCamino(path, gaps, p.getX() - c.x, p.getZ() - c.z, t)) continue;
            if (him.deadHit(p, 0.035F)) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 0, false, false));
                Fx.far(level, ParticleTypes.SOUL, p.getX(), floor + 0.4, p.getZ(), 6, 0.4, 0.3, 0.4, 0.03);
            }
        }
        // there you are
        if (t > Fiesta.CAMINO_FULL) for (Player p : all) if (Mth.square(p.getX() - home.x) + Mth.square(p.getZ() - home.z) < 3.4 * 3.4) {
            for (int i = 4; i < path.length; i += 5) Fx.chunks(level, new Vec3(c.x + path[i][0], floor + 0.4, c.z + path[i][1]), 8, 0.3F, i % 2 == 0 ? 0xFF9618 : 0xFFD63C, 0.9);
            Fx.shock(level, home, 22, 0xFF9618);
            Fx.flash(level, home.add(0, 1.5, 0), 6);
            sound(level, home, SoundEvents.BELL_BLOCK, 6, 0.6F);
            sound(level, home, SoundEvents.TOTEM_USE, 2, 0.8F);
            Vec3 at = him.sand(home, 2);
            him.noPhysics = false;
            him.setFlying(false);
            him.setPos(at.x, floor + 0.05, at.z);
            him.setDeltaMovement(Vec3.ZERO);
            him.feelsIt(level);
            return;
        }
        if (t >= Fiesta.CAMINO_DRAIN + 18) him.setBossState(BossState.IDLE);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    /** (client/dev/ArenaBot) The next step along it from {@code you}. */
    @Nullable Vec3 ahead(Vec3 you) {
        if (him.ticksInState() < 8 || him.ticksInState() > Fiesta.CAMINO_DRAIN) return null;
        Vec3 c = him.p4Center();
        double[][] path = Fiesta.camino(seed, him.fieldA(), him.fieldB());
        int near = Fiesta.nearest(path, you.x - c.x, you.z - c.z);
        double off = Math.hypot(path[near][0] - you.x + c.x, path[near][1] - you.z + c.z);
        int go = off > 1.8 ? near : Math.min(path.length - 1, near + 3);
        return new Vec3(c.x + path[go][0], you.y, c.z + path[go][1]);
    }

    /** ...and whether to jump: what is under the next step is gone. */
    boolean jump(Vec3 you) {
        int t = him.ticksInState();
        if (him.getBossState() != BossState.P4_CEMPASUCHIL || t < 8) return false;
        Vec3 c = him.p4Center();
        double[][] path = Fiesta.camino(seed, him.fieldA(), him.fieldB());
        int near = Fiesta.nearest(path, you.x - c.x, you.z - c.z);
        for (int g : Fiesta.caminoGaps(seed, path.length)) if (t >= Fiesta.gapAt(g) - 8 && g - near >= 1 && g - near <= 2) return true;
        return false;
    }
}
