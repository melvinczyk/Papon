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
 * The eclipse (2026-12-27, the user's pick): he pulls the sugar skull down till it is all the sky there is, and it opens its mouth and breathes in. El Gigante has dug its claws into the floor so as not to go:
 * behind one of its hands you do not go either. Between breaths its teeth come down; hit one and it goes back up where it came from. Enough of them and it lets go of the sky.
 */
public final class Eclipse {
    /** It is down by then; each breath: when it begins, how long it is; how long before, his claws go in. */
    static final int DOWN = 80, BREATH = 62, TELL = 34;
    static final int[] BREATHS = {122, 256, 390, 524};
    /** This near one of his hands you stay where you are. */
    static final double LEE = 6.6;
    /** ...and this near you are in among its fingers: out of them (bone all round your eyes, and nothing to be seen of the rest). */
    private static final double CLAW = 3.6;
    private static final int BONE = 0xE9DFC4, CYAN = 0x7CF0FF, RED = 0xFF3A2A, COOLDOWN = 1900;

    private final PaponBossEntity him;
    private final List<UUID> teeth = new ArrayList<>();
    private final Map<Integer, Integer> bitten = new HashMap<>();
    private int need, cd = 800, over;
    private final Vec3[] hands = new Vec3[2];

    Eclipse(PaponBossEntity him) { this.him = him; }

    boolean ready(ServerLevel level) {
        SpiritGiantEntity g = him.giant(level);
        return cd <= 0 && him.devCentre() != null && g != null && g.act() == SpiritGiantEntity.IDLE && g.hasHands();
    }

    void cool() { if (cd > 0) cd--; }

    void start() { cd = COOLDOWN; }

    // ------------------------------------------------------------------ the moon, the same on both sides ({@code broke}: the tick it was beaten, or 0)

    private static float ease(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** How far down out of the sky it is. */
    public static float near(float t, int broke) { return broke > 0 ? ease(1 - (t - broke) / 40F) : ease((t - 14) / (DOWN - 14F)) * ease((BossState.P4_ECLIPSE.duration - t) / 34F); }

    public static float jaw(float t, int broke) {
        if (broke > 0) return 0.5F * near(t, broke) + 0.2F * Mth.sin(t * 1.9F) * near(t, broke);
        float j = 0.16F * ease((t - 50) / 30F);
        for (int b : BREATHS) j = Math.max(j, ease((t - b + 16) / 18F) * (1 - ease((t - b - BREATH) / 5F)));
        return j * near(t, broke) + 0.02F * Mth.sin(t * 2.3F) * j;
    }

    private int breath(int t) {
        for (int i = 0; i < BREATHS.length; i++) if (t >= BREATHS[i] - TELL && t < BREATHS[i] + BREATH) return i;
        return -1;
    }

    // ------------------------------------------------------------------

    void tick(ServerLevel level, @Nullable LivingEntity target, int t) {
        SpiritGiantEntity g = him.giant(level);
        Vec3 c = him.devCentre();
        if (t == 1) {
            clear(level);
            need = 3 + Math.max(0, Jarana.all(level, him).size() - 1);
            over = 0;
            him.act(0);
            him.say("p4_luna", 70);
            him.crowdReact(level, CrowdMood.GASP, 70);
        }
        if (c == null || g == null || target == null || t >= BossState.P4_ECLIPSE.duration) {
            end(level);
            return;
        }
        g.keep(400);
        g.extendPortal(BossState.P4_ECLIPSE.duration - t + 200);
        // up between you and it, both arms on it
        Vec3 up = him.sand(target.position(), 8).add(0, 17, -12).subtract(him.position());
        him.setFlying(true);
        him.noPhysics = true;
        him.setDeltaMovement(up.scale(Math.min(1, 0.9 / Math.max(0.9, up.length())) * 0.3));
        him.turnToward(target.position(), 10);
        if (over > 0) {
            if (t - over == 26) him.feelsIt(level);
            return;
        }
        if (t < DOWN && t % 8 == 0) {
            PaponNetwork.shake(level, c, 120, 0.25F + 0.006F * t, 10);
            sound(level, target.position().add(0, 30, 0), SoundEvents.WARDEN_HEARTBEAT, 8, 0.4F);
        }
        if (t == 40) sound(level, target.position().add(0, 30, 0), SoundEvents.END_PORTAL_SPAWN, 6, 0.4F);
        int b = breath(t);
        if (b < 0) return;
        int u = t - BREATHS[b];
        double floor = him.deadFloor();
        if (u == -TELL) {
            // its claws in: one a run away from you, the other across from that
            // (it stands between you and the moon, looking at you with that behind its head: the moon is always at that end)
            Vec3 at = him.sand(target.position(), 6), to = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-to.z, 0, to.x);
            for (int i = 0; i < 2; i++) {
                Vec3 h = him.sand(at.add(side.scale(i == 0 ? 7.5 : -9)).subtract(to.scale(2 + 3 * him.getRandom().nextDouble())), 4);
                hands[i] = new Vec3(h.x, floor, h.z);
            }
            Vec3 mid = hands[0].add(hands[1]).scale(0.5), base = him.sand(mid.subtract(to.scale(15)), 5);
            boolean flip = hands[0].subtract(hands[1]).dot(new Vec3(-to.z, 0, to.x)) < 0;
            g.handTarget(flip ? 1 : 0, hands[0]);
            g.handTarget(flip ? 0 : 1, hands[1]);
            g.brace(new Vec3(base.x, g.base().y, base.z), (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90F);
        }
        if (u == -TELL + SpiritGiantEntity.BRACE_DOWN) for (Vec3 h : hands) {
            Fx.chunks(level, h.add(0, 0.5, 0), 34, 0.8F, 0x2C2438, 1.3);
            Fx.shock(level, h, 7F, CYAN);
            sound(level, h, SoundEvents.GENERIC_EXPLODE, 5, 0.45F);
            PaponNetwork.shake(level, h, 80, 0.8F, 14);
            PaponNetwork.impact(level, h, 1.5F, CYAN);
        }
        if (u >= -TELL + SpiritGiantEntity.BRACE_DOWN && u < BREATH && t % 4 == 0) for (Vec3 h : hands) Fx.zone(level, palm(h), (float) LEE, CYAN, 6, 0.55F);
        if (u == -14) sound(level, target.position().add(0, 26, -10), SoundEvents.WARDEN_ROAR, 9, 0.35F);
        if (u >= 0) inhale(level, u, b, floor);
        if (u >= -TELL + SpiritGiantEntity.BRACE_DOWN - 2) claws(level, floor);
        if (u == BREATH - 1) shut(level, target, floor);
    }

    /** Where a hand of it is, for whoever is behind it: its fingers lie out ahead of the wrist, away from the giant. */
    private static Vec3 palm(Vec3 wrist) { return wrist.add(0, 0, 3); }

    /** Its hands are something to get behind, not into. */
    private void claws(ServerLevel level, double floor) {
        for (Player p : Jarana.all(level, him)) for (Vec3 w : hands) {
            Vec3 h = palm(w);
            double x = p.getX() - h.x, z = p.getZ() - h.z, d = Math.hypot(x, z);
            if (d >= CLAW || p.getY() > floor + 5) continue;
            // (from right under it: away from the giant, where the lee of it is)
            Vec3 out = d < 0.3 ? new Vec3(0, 0, 1) : new Vec3(x / d, 0, z / d);
            him.drag(p, out.scale(0.07 + 0.16 * (1 - d / CLAW)));
        }
    }

    /** Everything that is not held down goes up. */
    private void inhale(ServerLevel level, int u, int b, double floor) {
        double hard = Mth.clamp(u / 22.0, 0, 1);
        for (Player p : Jarana.all(level, him)) {
            boolean lee = p.getY() < floor + 6 && (near(p, hands[0]) || near(p, hands[1]));
            for (int i = 0; i < 3; i++) {
                double a = him.getRandom().nextDouble() * Math.PI * 2, r = 6 + 9 * him.getRandom().nextDouble();
                Vec3 q = new Vec3(p.getX() + Math.cos(a) * r, floor + 0.3 + 3 * him.getRandom().nextDouble(), p.getZ() + Math.sin(a) * r);
                if (hands[0] != null && q.distanceTo(palm(hands[0])) > LEE + 0.5 && q.distanceTo(palm(hands[1])) > LEE + 0.5) Fx.jet(level, q, new Vec3(0, 1.3 * hard + 0.3, -0.35), 1.1F, i == 0 ? CYAN : 0xB8A8D8);
            }
            if (lee || bitten.getOrDefault(p.getId(), -1) == b) continue;
            // first off your feet, then off the ground
            him.drag(p, new Vec3(0, u < 14 ? 0 : 0.088 + 0.05 * hard, -0.035 * hard));
            p.fallDistance = 0;
            if (p.getY() > floor + 24 || u >= BREATH - 3 && p.getY() > floor + 5) {
                bitten.put(p.getId(), b);
                him.deadHit(p, 0.32F);
                him.fling(p, new Vec3(0, -1.6, 0.5));
                Vec3 at = p.position();
                Fx.flash(level, at, 4F);
                Fx.chunks(level, at, 30, 0.7F, BONE, 1.2);
                sound(level, at, SoundEvents.EVOKER_FANGS_ATTACK, 7, 0.35F);
                sound(level, at, SoundEvents.BONE_BLOCK_BREAK, 7, 0.3F);
            }
        }
        if (u % 10 == 0) {
            Vec3 at = him.position();
            sound(level, at, SoundEvents.ELYTRA_FLYING, 5, 0.5F + 0.4F * (float) hard);
            PaponNetwork.shake(level, at, 120, 0.3F + 0.3F * (float) hard, 12);
        }
        if (u % 9 == 0 && hands[0] != null) level.addFreshEntity(BossProp.create(level, BossProp.Kind.DEBRIS, him, him.sand(hands[0].add(hands[1]).scale(0.5).add(him.getRandom().nextGaussian() * 9, 0, him.getRandom().nextGaussian() * 9), 2).add(0, 0.4, 0)).life(50));
    }

    private static boolean near(Player p, @Nullable Vec3 h) { return h != null && Math.hypot(p.getX() - palm(h).x, p.getZ() - palm(h).z) < LEE; }

    /** Its jaw shuts on nothing, and what was loose in it comes down: one for each of you and one more. */
    private void shut(ServerLevel level, LivingEntity target, double floor) {
        sound(level, target.position().add(0, 26, -10), SoundEvents.ANVIL_LAND, 9, 0.35F);
        PaponNetwork.shake(level, target.position(), 120, 1.1F, 16);
        List<Player> all = Jarana.all(level, him);
        // (a serpent used to come through the hands while they were all there was to hold on to: more teeth instead, with room to get out from under)
        int fall = all.size() + 1 + (him.ticksInState() > BREATHS[1] ? 1 : 0) + (him.p4Stage() >= 3 ? 1 : 0);
        for (int i = 0; i < fall; i++) {
            Vec3 by = all.isEmpty() ? target.position() : all.get(i % all.size()).position();
            double a = him.getRandom().nextDouble() * Math.PI * 2, r = 5 + 4 * him.getRandom().nextDouble();
            Vec3 at = him.sand(by.add(Math.cos(a) * r, 0, Math.sin(a) * r), 3);
            BossProp p = BossProp.create(level, BossProp.Kind.TOOTH, him, new Vec3(at.x, floor, at.z)).life(130);
            level.addFreshEntity(p);
            teeth.add(p.getUUID());
            Fx.warnClosing(level, new Vec3(at.x, floor, at.z), 2.4F, BONE, BossProp.TOOTH_FALLS);
        }
    }

    /** As one lands. */
    void landed(ServerLevel level, BossProp p) {
        Vec3 at = p.position();
        for (LivingEntity e : him.victims(level, 60)) if (e.getY() < at.y + 5 && Math.hypot(e.getX() - at.x, e.getZ() - at.z) < 2.4 && him.deadHit(e, 0.2F)) him.fling(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.6, 0));
        Fx.chunks(level, at.add(0, 0.5, 0), 34, 0.7F, BONE, 1.2);
        Fx.shock(level, at, 6F, BONE);
        sound(level, at, SoundEvents.ANVIL_LAND, 5, 0.55F);
        PaponNetwork.shake(level, at, 40, 0.6F, 10);
        PaponNetwork.impact(level, at, 1.3F, BONE);
    }

    /** Somebody hit it: up it goes. */
    boolean struck(ServerLevel level, BossProp p, @Nullable LivingEntity by) {
        if (by == null || by == him || him.getBossState() != BossState.P4_ECLIPSE || over > 0 || p.tickCount < BossProp.TOOTH_FALLS || !teeth.remove(p.getUUID())) return false;
        Vec3 at = p.position().add(0, 2, 0);
        p.velocity(new Vec3(him.getRandom().nextGaussian() * 0.1, 2.6, -1.1)).life(p.tickCount + 34);
        Fx.flash(level, at, 4F);
        Fx.chunks(level, at, 24, 0.6F, BONE, 1.4);
        Fx.shock(level, p.position(), 8F, CYAN);
        sound(level, at, SoundEvents.ANVIL_LAND, 6, 1.1F);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 5, 0.9F);
        him.crowdRoar(level, 40);
        if (--need > 0) return true;
        // that is the one that does it
        over = him.ticksInState() + 12;
        him.act(over);
        sound(level, at.add(0, 24, 0), SoundEvents.WARDEN_DEATH, 10, 0.4F);
        PaponNetwork.shake(level, at, 140, 1.4F, 40);
        PaponNetwork.impact(level, at, 3, CYAN);
        SpiritGiantEntity g = him.giant(level);
        if (g != null) g.heaved();
        return true;
    }

    private void end(ServerLevel level) {
        clear(level);
        SpiritGiantEntity g = him.giant(level);
        if (g != null) g.heaved();
        him.noPhysics = false;
        him.setFlying(false);
        if (him.getBossState() == BossState.P4_ECLIPSE) him.setBossState(BossState.IDLE);
    }

    void clear(ServerLevel level) {
        for (UUID id : teeth) if (level.getEntity(id) instanceof BossProp p) p.discard();
        teeth.clear();
        bitten.clear();
        hands[0] = hands[1] = null;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    /** (client/dev/ArenaBot) Where it has to be by the breath; null: nowhere. */
    @Nullable public Vec3 lee(Vec3 you) {
        int t = him.ticksInState(), b = breath(t);
        if (him.getBossState() != BossState.P4_ECLIPSE || b < 0 || hands[0] == null || over > 0 || t < BREATHS[b] - TELL + 5) return null;
        Vec3 h = palm(hands[0].distanceTo(you) < hands[1].distanceTo(you) ? hands[0] : hands[1]), out = you.subtract(h).multiply(1, 0, 1);
        return h.add((out.lengthSqr() < 0.1 ? new Vec3(0, 0, 1) : out.normalize()).scale(4.9));
    }

    /** (client/dev/ArenaBot) One to hit. */
    @Nullable public Vec3 tooth(Vec3 you) {
        Vec3 best = null;
        if (him.level() instanceof ServerLevel level) for (UUID id : new ArrayList<>(teeth)) if (level.getEntity(id) instanceof BossProp p && p.tickCount > BossProp.TOOTH_FALLS && (best == null || p.position().distanceTo(you) < best.distanceTo(you))) best = p.position();
        return best;
    }

    void marks(List<double[]> out) {
        if (him.level() instanceof ServerLevel level) for (UUID id : new ArrayList<>(teeth)) if (level.getEntity(id) instanceof BossProp p && p.tickCount <= BossProp.TOOTH_FALLS) out.add(new double[]{p.getX(), p.getZ(), 2.6, BossProp.TOOTH_FALLS - p.tickCount, p.tickCount});
    }
}
