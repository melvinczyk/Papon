package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

/**
 * Inside the serpent (2026-12-27, the user's pick): the two serpents fused into one, wound round you and pulled tight; its living body is the wall, and the green fire is coming up inside it. The way out is up
 * its back, to him, sitting on its head. It bucks (jump what runs down it) and it rolls (run against it). Get to him and the two of them come apart under him.
 */
final class Viva {
    private static final int JADE = 0x52FF84, COOLDOWN = 2200;
    private static final UUID STEP = UUID.fromString("5f0c2c1e-7a52-4b8e-9d0a-51e5a1b7c0de");

    private final PaponBossEntity him;
    @Nullable private VivaEntity it;
    private final Map<Integer, Integer> hurt = new HashMap<>();
    private int cd = 1200;

    Viva(PaponBossEntity him) { this.him = him; }

    boolean ready(ServerLevel level) { return cd <= 0 && him.devCentre() != null && !him.trio.busy() && him.serpent(level, 0) != null && him.serpent(level, 1) != null; }

    void cool() { if (cd > 0) cd--; }

    void start() { cd = COOLDOWN; }

    void clear(ServerLevel level) {
        if (it != null) it.discard();
        it = null;
        hurt.clear();
        for (Player p : level.players()) step(p, false);
    }

    private static void step(Player p, boolean on) {
        var a = p.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (a == null || on == (a.getModifier(STEP) != null)) return;
        if (on) a.addTransientModifier(new AttributeModifier(STEP, "papon serpent", 0.6, AttributeModifier.Operation.ADDITION));
        else a.removeModifier(STEP);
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
        }
        if (k == VivaEntity.ROAD) it.lay(true);
        if (k < VivaEntity.ROAD) return;
        double fire = VivaEntity.fire(at);
        for (Player p : all) {
            step(p, true);
            p.fallDistance = 0;
            double[] o = it.on(p.getX(), p.getZ());
            double y = p.getY() - c.y;
            boolean up = it.carries(p.position(), at);
            // there he is
            if (up && o[0] > VivaEntity.LONG - 5) {
                over(level, true);
                return;
            }
            // what runs down its back
            if (up && VivaEntity.buck(o[0], at) > 0.72 && y < VivaEntity.back(o[0]) + 0.75 && again(p, 30) && him.deadHit(p, 0.16F)) {
                Vec3 out = new Vec3(p.getX() - c.x, 0, p.getZ() - c.z).normalize();
                him.fling(p, out.scale(-0.35).add(it.along(p.getX(), p.getZ()).scale(-0.8)).add(0, 0.75, 0));
            }
            if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) > 26) him.drag(p, c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.3));
            if (y < fire + 0.4 && again(p, 16)) {
                him.deadHit(p, 0.09F);
                Fx.groundFlame(level, p.position(), 2F);
            }
        }
        for (int b : VivaEntity.BUCKS) if (k == b) {
            sound(level, seat, SoundEvents.ENDER_DRAGON_GROWL, 8, 0.85F);
            sound(level, seat, SoundEvents.RAVAGER_ROAR, 6, 0.5F);
        }
        for (int[] r : VivaEntity.ROLLS) if (k == r[0] - 8) sound(level, seat, SoundEvents.WARDEN_ANGRY, 8, 0.5F);
        if (k == VivaEntity.FIRE) {
            him.say("p4_chaos1", 50);
            sound(level, c, SoundEvents.FIRECHARGE_USE, 6, 0.4F);
            sound(level, c, SoundEvents.BLAZE_SHOOT, 6, 0.4F);
        }
        if (fire > 0 && k % 3 == 0) for (int i = 0; i < 3; i++) {
            double a = him.getRandom().nextDouble() * Math.PI * 2, r = 13 * Math.sqrt(him.getRandom().nextDouble());
            Fx.jet(level, c.add(Math.cos(a) * r, fire, Math.sin(a) * r), new Vec3(0, 0.5, 0), 2.6F, JADE);
        }
    }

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
