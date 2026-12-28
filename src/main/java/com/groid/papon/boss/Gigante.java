package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
 * El Gigante's three of 2026-12-27 (the user picked them; his older ones are in PaponBossEntity, "giantLayer"):
 *   La Palmada        his hands come in from both sides and shut on you: out toward him or away from him, then jump what rolls out of it; by stage once, twice, three times, turned each time
 *   Se Desarma        he falls to pieces and the pieces are after you: the skull rolls at you, stands up and bites; the hands crawl after you one either side, rear up, and pounce
 *   La mano atorada   both hands came down too hard and one is stuck in the floor: enough blows and it shatters; he reels, and Papon, who feels it too, is open
 * Every place that hurts is settled and marked on the floor {@link #SEEN} ticks and more before it does.
 */
final class Gigante {
    private static final int BLUE = 0x40E2FF, SEEN = 14;
    /** Blows it takes to break the hand, and more for each more of you. */
    private static final int BLOWS = 6, MORE = 3;
    /** The skull: how wide it rolls; its bite. The hands: their pounce. */
    private static final double ROLLS = 4.3, BITE = 3.9, POUNCE = 2.7;

    private final PaponBossEntity him;
    private final Set<Integer> hit = new HashSet<>();
    private int claps;

    Gigante(PaponBossEntity him) { this.him = him; }

    // ------------------------------------------------------------------ La Palmada

    /** The one, in the middle of something of his. */
    void clapOnce(ServerLevel level, SpiritGiantEntity g, LivingEntity target) {
        claps = 1;
        shutOn(level, g, target);
    }

    void clap(ServerLevel level, SpiritGiantEntity g, LivingEntity target) {
        claps = Math.max(1, him.p4Stage());
        shutOn(level, g, target);
    }

    private void shutOn(ServerLevel level, SpiritGiantEntity g, LivingEntity target) {
        claps--;
        hit.clear();
        Vec3 at = him.sand(him.predict(target, 7), 3);
        g.clap(at);
        g.aim(at.add(0, 1, 0));
        Vec3 side = g.right().scale(SpiritGiantEntity.CLAP_WIDE);
        Fx.warnLine(level, at.add(side), at.subtract(side), (float) SpiritGiantEntity.CLAP_HALF * 2, BLUE, SpiritGiantEntity.CLAP_HIT);
        sound(level, g.head(0), ModSounds.GIANT_TELL_SWIPE.get(), 8, 0.8F);
    }

    private void tickClap(ServerLevel level, SpiritGiantEntity g, @Nullable LivingEntity target, float t) {
        Vec3 mid = g.handMark(0), r = g.right(), f = g.forward();
        if (t >= SpiritGiantEntity.CLAP_GO && t <= SpiritGiantEntity.CLAP_HIT) {
            // the two walls of bone, where they have got to
            double now = SpiritGiantEntity.clapAt(t), was = SpiritGiantEntity.clapAt(t - 1);
            boolean shut = (int) t == SpiritGiantEntity.CLAP_HIT;
            for (LivingEntity e : him.victims(level, 40)) {
                Vec3 d = e.position().subtract(mid);
                double out = Math.abs(d.dot(r));
                if (Math.abs(d.dot(f)) > SpiritGiantEntity.CLAP_HALF + e.getBbWidth() / 2 || e.getY() > mid.y + 6 || hit.contains(e.getId())) continue;
                if (!shut && (out < now - 1.6 || out > was + 1.6)) continue;
                hit.add(e.getId());
                if (shut || out < 5) {
                    // between them
                    if (him.deadHit(e, 0.32F)) {
                        Mechanics.stun(e);
                        him.fling(e, f.scale(d.dot(f) > 0 ? 0.9 : -0.9).add(0, 0.9, 0));
                    }
                } else if (him.deadHit(e, 0.14F)) him.fling(e, r.scale(d.dot(r) > 0 ? -0.8 : 0.8).add(0, 0.3, 0));
            }
            for (int s = -1; s <= 1; s += 2) Fx.dust(level, mid.add(r.scale(s * now)), 2.6, 5);
        }
        if ((int) t == SpiritGiantEntity.CLAP_HIT) {
            him.deadRing(mid.x, mid.z, 0);
            if (him.p4Stage() >= 2) him.deadRing(mid.x, mid.z, PaponBossEntity.RING_GAP);
            Fx.flash(level, mid.add(0, 3, 0), 5F);
            Fx.shock(level, mid, 18F, BLUE);
            Fx.shock(level, mid.add(0, 3, 0), 9F, 0xFFFFFF);
            Fx.chunks(level, mid.add(0, 3, 0), 26, 0.6F, 0xE9DFC4, 1.1);
            Fx.scorch(level, mid, 5F, 200);
            sound(level, mid, SoundEvents.GENERIC_EXPLODE, 8, 0.55F);
            sound(level, mid, SoundEvents.BONE_BLOCK_BREAK, 6, 0.4F);
            PaponNetwork.shake(level, mid, 120, 1.2F, 20);
            PaponNetwork.impact(level, mid, 2.6F, BLUE);
            him.crowdReact(level, CrowdMood.GASP, 30);
        }
        if (t >= SpiritGiantEntity.CLAP_BACK && claps > 0 && target != null) {
            g.turnTo(target.position(), 7F);
            if (t >= SpiritGiantEntity.CLAP_T - 1.5F) shutOn(level, g, target);
        }
    }

    // ------------------------------------------------------------------ Se Desarma

    private enum Skull {WINDS, ROLLS, STANDS, BITES, RESTS}

    private enum Hand {CRAWLS, REARS, LEAPS, RESTS}

    private Skull skull = Skull.RESTS;
    private int skullT, rollFor;
    private Vec3 skullAt = Vec3.ZERO, skullWay = new Vec3(0, 0, 1), biteAt = Vec3.ZERO, biteFrom = Vec3.ZERO;
    private double yaw, roll, jaw;
    private final Hand[] hand = {Hand.CRAWLS, Hand.CRAWLS};
    private final int[] handT = new int[2];
    private final double[] handYaw = new double[2];
    private final Vec3[] handAt = {Vec3.ZERO, Vec3.ZERO}, handFrom = {Vec3.ZERO, Vec3.ZERO}, handTo = {Vec3.ZERO, Vec3.ZERO};

    void comeApart(ServerLevel level, SpiritGiantEntity g) {
        Vec3 c = g.base().add(g.forward().scale(7)), r = g.right();
        skullAt = him.sand(c, 7).add(0, SpiritGiantEntity.SKULL_LIES, 0);
        for (int i = 0; i < 2; i++) handAt[i] = him.sand(c.add(r.scale(i == 0 ? 11 : -11)), 3).add(0, 1.2, 0);
        g.comeApart(skullAt, handAt[0], handAt[1]);
        yaw = g.facing(0);
        handYaw[0] = handYaw[1] = yaw;
        roll = 0;
        jaw = 20;
        skull = Skull.RESTS;
        skullT = 0;
        for (int i = 0; i < 2; i++) {
            hand[i] = Hand.CRAWLS;
            handT[i] = -14 * i;
        }
        Vec3 h = g.head(0);
        sound(level, h, SoundEvents.WARDEN_ROAR, 8, 0.45F);
        sound(level, h, SoundEvents.SKELETON_DEATH, 8, 0.4F);
        him.crowdReact(level, CrowdMood.GASP, 60);
    }

    private void tickPieces(ServerLevel level, SpiritGiantEntity g, @Nullable LivingEntity target, float t) {
        if ((int) t == SpiritGiantEntity.PIECES_LOOSE) {
            for (Vec3 p : new Vec3[]{skullAt, handAt[0], handAt[1]}) land(level, p, 5);
            PaponNetwork.shake(level, skullAt, 100, 1.1F, 20);
        }
        if ((int) t == SpiritGiantEntity.PIECES_GATHER) {
            sound(level, g.base(), SoundEvents.WARDEN_EMERGE, 8, 0.6F);
            sound(level, g.base(), SoundEvents.SOUL_ESCAPE, 8, 0.5F);
        }
        if (!g.loose()) return;
        // (nothing new so late that it would be cut short)
        boolean late = t > SpiritGiantEntity.PIECES_GATHER - 46;
        skull(level, target, late);
        // (each piece of it after somebody of its own)
        for (int i = 0; i < 2; i++) hand(level, target == null ? null : him.nth(target, i + 1, 200), i, late);
        g.piece(0, skullAt);
        g.piece(1, handAt[0]);
        g.piece(2, handAt[1]);
        g.piece(3, new Vec3(yaw, roll, jaw));
        g.piece(4, new Vec3(handYaw[0], handYaw[1], 0));
    }

    private void skull(ServerLevel level, @Nullable LivingEntity target, boolean late) {
        int st = him.p4Stage(), t = ++skullT;
        double floor = him.deadFloor();
        Vec3 foot = new Vec3(skullAt.x, floor, skullAt.z);
        switch (skull) {
            case RESTS -> {
                jaw += (14 - jaw) * 0.2;
                if (target == null || late) return;
                turnSkull(target.position(), 9);
                if (t < (st >= 3 ? 8 : 14)) return;
                // where you will be, and on past it to the wall
                Vec3 to = him.sand(him.predict(target, 12), 5), d = to.subtract(foot).multiply(1, 0, 1);
                skullWay = d.lengthSqr() < 1 ? Vec3.directionFromRotation(0, (float) yaw) : d.normalize();
                double far = d.length() + 9;
                Vec3 end = him.sand(foot.add(skullWay.scale(far)), 5.5);
                rollFor = (int) Math.ceil(end.distanceTo(foot) / rolls());
                Fx.warnLine(level, foot, end.add(skullWay.scale(2)), (float) ROLLS * 2, BLUE, 16 + rollFor);
                sound(level, foot, SoundEvents.RAVAGER_ROAR, 5, 0.5F);
                hit.clear();
                next(Skull.WINDS);
            }
            case WINDS -> {
                // rocks back off its chin
                turnSkull(foot.add(skullWay.scale(20)), 14);
                roll = -26 * Math.sin(Math.PI / 2 * Math.min(1, t / 12.0));
                if (t >= 16) next(Skull.ROLLS);
            }
            case ROLLS -> {
                yaw = near(yaw, heading(skullWay));
                skullAt = skullAt.add(skullWay.scale(rolls()));
                skullAt = new Vec3(skullAt.x, floor + SpiritGiantEntity.SKULL_LIES + 0.5 * Math.abs(Math.sin(t * 0.7)), skullAt.z);
                roll += Math.toDegrees(rolls() / 5.2);
                jaw = 12 + 10 * Math.abs(Math.sin(t * 0.7));
                for (LivingEntity e : him.victims(level, 40)) {
                    if (e.getY() > floor + 8 || flat(e, skullAt) > ROLLS + e.getBbWidth() / 2 || !hit.add(e.getId())) continue;
                    Vec3 off = e.position().subtract(skullAt).multiply(1, 0, 1);
                    Vec3 side = off.subtract(skullWay.scale(off.dot(skullWay)));
                    side = side.lengthSqr() < 0.01 ? new Vec3(-skullWay.z, 0, skullWay.x) : side.normalize();
                    if (him.deadHit(e, 0.24F)) him.fling(e, side.scale(1.3).add(skullWay.scale(0.5)).add(0, 0.6, 0));
                }
                if (t % 3 == 0) Fx.dust(level, foot, 3, 8);
                if (t % 5 == 0) {
                    sound(level, foot, SoundEvents.BONE_BLOCK_BREAK, 4, 0.4F);
                    PaponNetwork.shake(level, foot, 30, 0.35F, 6);
                    Fx.scorch(level, foot, 2.4F, 120);
                }
                if (t >= rollFor) next(Skull.STANDS);
            }
            case STANDS -> {
                // round to you and upright, its jaw coming down
                double up = Math.round(roll / 360) * 360.0;
                roll += (up - roll) * 0.35;
                skullAt = new Vec3(skullAt.x, Mth.lerp(0.4, skullAt.y, floor + SpiritGiantEntity.SKULL_LIES), skullAt.z);
                if (target != null) turnSkull(target.position(), 26);
                jaw += (38 - jaw) * 0.25;
                if (t < 9 || target == null) return;
                roll = 0;
                if (late || flat(target, skullAt) > 17) {
                    next(Skull.RESTS);
                    return;
                }
                Vec3 you = him.sand(him.predict(target, 8), 2), d = you.subtract(foot).multiply(1, 0, 1);
                double go = Mth.clamp(d.length(), 5.5, 13);
                Vec3 way = d.lengthSqr() < 0.1 ? Vec3.directionFromRotation(0, (float) yaw) : d.normalize();
                yaw = near(yaw, heading(way));
                biteFrom = skullAt;
                biteAt = foot.add(way.scale(go));
                skullWay = way;
                Fx.warnClosing(level, biteAt, (float) BITE, 0xFF2046, SEEN + 4);
                sound(level, foot, ModSounds.GIANT_TELL_GRAB.get(), 6, 1.35F);
                next(Skull.BITES);
            }
            case BITES -> {
                int in = SEEN + 4 - t;
                jaw = in > 1 ? Math.min(46, jaw + 3) : 0;
                double k = in > 5 ? -0.12 * Math.sin(Math.PI / 2 * Math.min(1, t / 9.0)) : in >= 0 ? 1 - Mth.square(in / 5.0) : 1;
                // its teeth where the mark is, not the middle of its head
                Vec3 to = biteAt.subtract(skullWay.scale(3.6));
                skullAt = new Vec3(Mth.lerp(k, biteFrom.x, to.x), floor + SpiritGiantEntity.SKULL_LIES + (in > 0 && in <= 5 ? 1.4 * Math.sin(Math.PI * k) : 0), Mth.lerp(k, biteFrom.z, to.z));
                if (in == 0) {
                    for (LivingEntity e : him.victims(level, 40)) if (flat(e, biteAt) < BITE + e.getBbWidth() / 2 && e.getY() < floor + 6 && him.deadHit(e, 0.3F)) him.fling(e, skullWay.scale(1.2).add(0, 0.7, 0));
                    land(level, biteAt, 4);
                    sound(level, biteAt, SoundEvents.EVOKER_FANGS_ATTACK, 8, 0.4F);
                    PaponNetwork.shake(level, biteAt, 60, 0.9F, 12);
                    PaponNetwork.impact(level, biteAt, 2, BLUE);
                    if (st >= 2) him.deadRing(biteAt.x, biteAt.z, 0);
                }
                if (t >= SEEN + 12) next(Skull.RESTS);
            }
        }
    }

    private double rolls() { return him.p4Stage() >= 3 ? 0.95 : him.p4Stage() == 2 ? 0.85 : 0.75; }

    private void next(Skull s) {
        skull = s;
        skullT = 0;
    }

    private void turnSkull(Vec3 at, double most) {
        Vec3 d = at.subtract(skullAt).multiply(1, 0, 1);
        if (d.lengthSqr() > 0.5) yaw += Mth.clamp(near(yaw, heading(d)) - yaw, -most, most);
    }

    /** A hand on its fingers: round to your side, up on its wrist, and down on you. Never both in the air. */
    private void hand(ServerLevel level, @Nullable LivingEntity target, int i, boolean late) {
        int st = him.p4Stage(), t = ++handT[i];
        double floor = him.deadFloor();
        if (target == null) return;
        switch (hand[i]) {
            case CRAWLS -> {
                Vec3 to = target.position().subtract(handAt[i]).multiply(1, 0, 1);
                double d = to.length();
                Vec3 way = d < 0.1 ? new Vec3(0, 0, 1) : to.scale(1 / d);
                // (one round either side of you)
                if (d > 9) way = way.add(new Vec3(-way.z, 0, way.x).scale(i == 0 ? 0.55 : -0.55)).normalize();
                handYaw[i] += Mth.clamp(near(handYaw[i], heading(way)) - handYaw[i], -11, 11);
                double go = d < 5 ? 0 : st >= 3 ? 0.34 : st == 2 ? 0.3 : 0.26;
                // scuttling: in bursts
                Vec3 step = Vec3.directionFromRotation(0, (float) handYaw[i]).scale(go * (0.7 + 0.6 * Math.abs(Math.sin(t * 0.45))));
                Vec3 p = him.sand(handAt[i].add(step), 2);
                handAt[i] = new Vec3(p.x, floor + 1.2 + 0.25 * Math.abs(Math.sin(t * 0.9)), p.z);
                if (t > 0 && t % 4 == 0) sound(level, handAt[i], SoundEvents.SKELETON_STEP, 2.5F, 0.5F + 0.1F * him.getRandom().nextFloat());
                Hand o = hand[1 - i];
                if (late || t < 14 || d > 9.5 || o == Hand.REARS || o == Hand.LEAPS) return;
                handFrom[i] = handAt[i];
                handTo[i] = him.sand(him.predict(target, 9), 1.5);
                Fx.warnClosing(level, handTo[i], (float) POUNCE, 0xFF2046, SEEN + 6);
                sound(level, handAt[i], SoundEvents.BONE_BLOCK_HIT, 5, 0.5F);
                sound(level, handAt[i], SoundEvents.SPIDER_AMBIENT, 4, 0.4F);
                next(i, Hand.REARS);
            }
            case REARS -> {
                handYaw[i] += Mth.clamp(near(handYaw[i], heading(handTo[i].subtract(handAt[i]))) - handYaw[i], -20, 20);
                handAt[i] = new Vec3(handFrom[i].x, floor + 1.2 + 3.2 * Math.sin(Math.PI / 2 * Math.min(1, t / 9.0)), handFrom[i].z);
                if (t >= SEEN) {
                    handFrom[i] = handAt[i];
                    next(i, Hand.LEAPS);
                }
            }
            case LEAPS -> {
                double k = Math.min(1, t / 6.0);
                Vec3 p = handFrom[i].lerp(handTo[i].add(0, 1.2, 0), k);
                handAt[i] = p.add(0, 3.5 * Math.sin(Math.PI * k), 0);
                if (t < 6) return;
                for (LivingEntity e : him.victims(level, 40)) if (flat(e, handTo[i]) < POUNCE + e.getBbWidth() / 2 && e.getY() < floor + 4 && him.deadHit(e, 0.18F)) {
                    e.setDeltaMovement(0, 0.5, 0);
                    e.hurtMarked = true;
                }
                land(level, handTo[i], 2.6);
                PaponNetwork.shake(level, handTo[i], 24, 0.45F, 7);
                next(i, Hand.RESTS);
            }
            case RESTS -> { if (t > (st >= 3 ? 8 : 16)) next(i, Hand.CRAWLS); }
        }
    }

    private void next(int i, Hand h) {
        hand[i] = h;
        handT[i] = 0;
    }

    // ------------------------------------------------------------------ La mano atorada

    private int blows, stuckCd;
    @Nullable private UUID stuckHand;
    private final Map<UUID, Integer> struck = new HashMap<>();

    /** Both its hands have come down: is one of them fast in the floor? */
    void cameDown(ServerLevel level, SpiritGiantEntity g) {
        if (stuckCd > 0 || !g.hasHands() || him.getRandom().nextInt(3) == 0) return;
        stuckIn = 8;
        stuckI = him.getRandom().nextInt(2);
        LivingEntity t = him.getTarget();
        // (the one nearer to you)
        if (t != null) stuckI = t.distanceToSqr(g.handMark(0)) < t.distanceToSqr(g.handMark(1)) ? 0 : 1;
    }

    private int stuckIn, stuckI;

    void stick(ServerLevel level, SpiritGiantEntity g, int i) {
        stuckCd = 900;
        g.stuck(i);
        blows = BLOWS + MORE * Math.max(0, Jarana.all(level, him).size() - 1);
        struck.clear();
        Vec3 at = g.handMark(i);
        BossProp p = BossProp.create(level, BossProp.Kind.GIANT_HAND, him, new Vec3(at.x, him.deadFloor(), at.z)).life(SpiritGiantEntity.STUCK_T + 4);
        level.addFreshEntity(p);
        stuckHand = p.getUUID();
        Fx.chunks(level, at.add(0, 0.5, 0), 20, 0.6F, 0x2C2438, 0.8);
        sound(level, at, SoundEvents.BONE_BLOCK_BREAK, 6, 0.35F);
        sound(level, g.head(0), SoundEvents.RAVAGER_STUNNED, 8, 0.4F);
    }

    /** Somebody hit it. */
    boolean struck(ServerLevel level, BossProp p, @Nullable LivingEntity by) {
        SpiritGiantEntity g = him.giant(level);
        if (by == null || by == him || g == null || g.act() != SpiritGiantEntity.STUCK || !p.getUUID().equals(stuckHand)) return false;
        Integer last = struck.get(by.getUUID());
        if (last != null && him.tickCount - last < 7) return false;
        struck.put(by.getUUID(), him.tickCount);
        blows--;
        Vec3 at = p.position().add(0, 1.6, 0), from = at.add(by.getEyePosition().subtract(at).normalize().scale(1.8));
        Fx.chunks(level, from, 7, 0.32F, 0xE9DFC4, 0.7);
        Fx.spark(level, from, 6, 0.4, 0.35F, 0x9FF4FF);
        sound(level, at, SoundEvents.BONE_BLOCK_BREAK, 3, 0.9F - 0.06F * blows);
        sound(level, at, SoundEvents.SKELETON_HURT, 3, 0.4F);
        if (blows > 0) return true;
        // it goes to pieces
        int i = g.grabHand();
        g.shatter(i);
        p.discard();
        Fx.flash(level, at, 5F);
        Fx.shock(level, at, 14F, 0xFFFFFF);
        Fx.chunks(level, at, 60, 0.8F, 0xE9DFC4, 1.3);
        Fx.spark(level, at, 40, 1.6, 0.6F, 0x9FF4FF);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 6, 0.8F);
        sound(level, at, SoundEvents.SKELETON_DEATH, 8, 0.35F);
        sound(level, g.head(0), SoundEvents.WARDEN_ROAR, 8, 0.6F);
        PaponNetwork.shake(level, at, 120, 1.2F, 24);
        PaponNetwork.impact(level, at, 3, 0x9FF4FF);
        him.crowdReact(level, CrowdMood.ROAR, 90);
        him.feelsIt(level);
        return true;
    }

    // ------------------------------------------------------------------ all of it, every tick

    /** From PaponBossEntity.tickGiantHazards: whatever {@code g} is at, if it is one of these. */
    void tick(ServerLevel level, @Nullable SpiritGiantEntity g, @Nullable LivingEntity target) {
        if (stuckCd > 0) stuckCd--;
        if (g == null) {
            clear(level);
            return;
        }
        float t = g.actTime(0);
        if (stuckIn > 0 && --stuckIn == 0 && g.act() == SpiritGiantEntity.SLAM_BOTH) stick(level, g, stuckI);
        switch (g.act()) {
            case SpiritGiantEntity.CLAP -> tickClap(level, g, target, t);
            case SpiritGiantEntity.PIECES -> tickPieces(level, g, target, t);
            default -> {}
        }
    }

    void clear(ServerLevel level) {
        claps = stuckIn = 0;
        if (stuckHand != null && level.getEntity(stuckHand) instanceof BossProp p) p.discard();
        stuckHand = null;
    }

    /** (client/dev/ArenaBot) */
    void marks(List<double[]> out, @Nullable SpiritGiantEntity g) {
        if (g == null) return;
        int t = (int) g.actTime(0);
        if (g.act() == SpiritGiantEntity.CLAP && t <= SpiritGiantEntity.CLAP_HIT) {
            Vec3 m = g.handMark(0), side = g.right().scale(SpiritGiantEntity.CLAP_WIDE);
            Jarana.line(out, m.add(side), m.subtract(side), SpiritGiantEntity.CLAP_HALF + 0.3, Math.max(1, SpiritGiantEntity.CLAP_HIT - 4 - t), t);
        }
        if (!g.loose()) return;
        Vec3 foot = new Vec3(skullAt.x, him.deadFloor(), skullAt.z);
        if (skull == Skull.WINDS || skull == Skull.ROLLS) {
            int left = skull == Skull.WINDS ? rollFor : rollFor - skullT, wait = skull == Skull.WINDS ? 16 - skullT : 0;
            for (int k = 0; k <= left; k += 3) {
                Vec3 p = foot.add(skullWay.scale(rolls() * k));
                out.add(new double[]{p.x, p.z, ROLLS + 0.4, wait + k, skull == Skull.WINDS ? skullT : 20});
            }
        }
        if (skull == Skull.BITES && skullT <= SEEN + 4) out.add(new double[]{biteAt.x, biteAt.z, BITE + 0.3, SEEN + 4 - skullT, skullT});
        for (int i = 0; i < 2; i++) {
            if (hand[i] == Hand.REARS) out.add(new double[]{handTo[i].x, handTo[i].z, POUNCE + 0.3, SEEN + 6 - handT[i], handT[i]});
            if (hand[i] == Hand.LEAPS) out.add(new double[]{handTo[i].x, handTo[i].z, POUNCE + 0.3, 6 - handT[i], SEEN + handT[i]});
        }
    }

    // ------------------------------------------------------------------ what they share

    private void land(ServerLevel level, Vec3 p, double r) {
        Vec3 at = new Vec3(p.x, him.deadFloor(), p.z);
        Fx.shock(level, at, (float) r * 1.6F, BLUE);
        Fx.chunks(level, at.add(0, 0.4, 0), 14, 0.5F, 0x2C2438, 0.8);
        Fx.dust(level, at, r, 8);
        Fx.scorch(level, at, (float) r, 160);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 4, 0.7F);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float loud, float pitch) { level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, loud, pitch); }

    private static double flat(LivingEntity e, Vec3 p) { return Math.hypot(e.getX() - p.x, e.getZ() - p.z); }

    private static double heading(Vec3 d) { return Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG - 90; }

    /** The turn of {@code want} nearest to {@code now} (never the long way round). */
    private static double near(double now, double want) { return now + Mth.wrapDegrees(want - now); }
}
