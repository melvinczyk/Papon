package com.groid.papon.boss;

import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What phase three's moves leave behind them on the sand (2026-12-26, the user: "more fun and spectacular and harder"): every one of them now has a second half, and it is made of these.
 * <p>A <b>burst</b>: a circle marked on the ground, and then a pillar of light out of it. A <b>thread</b>: the line one of his dashes went down stays lit behind him, and goes off when they all have.
 * Whatever goes off has been on the ground to be seen for {@link #SEEN} ticks at least, and one of them at a time can hurt anybody.
 */
final class Jarana {
    static final int GOLD = 0xFFD24A, RED = 0xFF3A2A, SALSA = 0xFF3A14, PINK = 0xFF4AB0;
    static final int SEEN = 14;

    private static final class Burst {
        Vec3 at;
        int left, age, colour;
        double r;
        float share;
    }

    private static final class Thread {
        Vec3 a, b;
        /** Not lit to go yet: -1. */
        int left = -1;
        BeamEntity beam;
    }

    private final PaponBossEntity him;
    private final List<Burst> bursts = new ArrayList<>();
    private final List<Thread> threads = new ArrayList<>();
    /** Who was last hurt by one of these, and when. */
    private final Map<Integer, Integer> hurt = new HashMap<>();
    /** (for the test player) circles somebody else sees to: x, z, radius, left, age. */
    private final List<double[]> told = new ArrayList<>();

    Jarana(PaponBossEntity him) { this.him = him; }

    /** A circle that goes off in {@code in} ticks for {@code share} of anybody in it. */
    void burst(ServerLevel level, Vec3 at, int in, double r, float share, int colour) {
        Burst b = new Burst();
        b.at = at;
        b.left = Math.max(SEEN, in);
        b.r = r;
        b.share = share;
        b.colour = colour;
        bursts.add(b);
        Fx.warnClosing(level, at, (float) r, colour, b.left);
    }

    /** A flower of them about {@code c}, a ring at a time outward, each ring's in the gaps of the one before: step in from one to the next. */
    void bloom(ServerLevel level, Vec3 c, int in, int rings, float share, int colour) {
        double a0 = him.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < rings; i++) {
            int n = 5 + i * 3;
            for (int k = 0; k < n; k++) {
                double a = a0 + Math.PI * 2 * (k + 0.5 * (i % 2)) / n, r = 3.6 + i * 3.0;
                Vec3 at = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                if (him.onSand(at, 0.8)) burst(level, at, in + i * 7, 1.35, share, colour);
            }
        }
    }

    /** The line of a dash, left lying. */
    void thread(ServerLevel level, Vec3 a, Vec3 b) {
        Thread t = new Thread();
        t.a = a;
        t.b = b;
        t.beam = BeamEntity.create(level, a.add(0, 0.25, 0), b.add(0, 0.25, 0), 0.5F, GOLD).life(200);
        level.addFreshEntity(t.beam);
        threads.add(t);
    }

    /** All of them, in the order they were drawn. */
    void pull(ServerLevel level) {
        int i = 0;
        for (Thread t : threads) {
            if (t.left >= 0) continue;
            t.left = 18 + 5 * i++;
            Fx.warnLine(level, t.a, t.b, 1.9F, RED, t.left);
        }
        if (i > 0) level.playSound(null, him.getX(), him.getY(), him.getZ(), Sol.sound("sun_gather"), SoundSource.HOSTILE, 2.5F, 1.3F);
    }

    void tell(Vec3 at, double r, int in) { told.add(new double[]{at.x, at.z, r, in, 0}); }

    void tick(ServerLevel level) {
        for (int i = bursts.size() - 1; i >= 0; i--) {
            Burst b = bursts.get(i);
            b.age++;
            if (--b.left > 0) continue;
            bursts.remove(i);
            goOff(level, b);
        }
        for (int i = threads.size() - 1; i >= 0; i--) {
            Thread t = threads.get(i);
            if (t.left < 0) {
                // (he was cut short: they fade)
                if (him.getBossState() != BossState.P3_FLASH) drop(i);
                continue;
            }
            if (--t.left > 0) continue;
            BeamEntity bang = BeamEntity.create(level, t.a.add(0, 0.6, 0), t.b.add(0, 0.6, 0), 1.7F, GOLD).life(7);
            bang.setMode(BeamEntity.FIRE);
            level.addFreshEntity(bang);
            Vec3 mid = t.a.lerp(t.b, 0.5);
            for (int k = 0; k <= 6; k++) Fx.jet(level, t.a.lerp(t.b, k / 6.0).add(0, 0.2, 0), new Vec3(0, 0.55, 0), 1.2F, GOLD);
            level.playSound(null, mid.x, mid.y, mid.z, Sol.sound("whip_crack"), SoundSource.HOSTILE, 2.2F, 1);
            PaponNetwork.shake(level, mid, 30, 0.35F, 7);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(t.a, t.b).inflate(2, 2, 2), him::canHit)) {
                if (e.getY() - t.a.y < 2 && off(e.position(), t.a, t.b) < 1.0 + e.getBbWidth() / 2) hit(e, 0.2F, 0.6);
            }
            drop(i);
        }
        told.removeIf(d -> --d[3] < 0 || ++d[4] < 0);
        if (him.tickCount % 200 == 0) hurt.clear();
    }

    private void drop(int i) { if (threads.get(i).beam != null) threads.get(i).beam.discard(); threads.remove(i); }

    private void goOff(ServerLevel level, Burst b) {
        if (b.colour == MASH) {
            // (phase two's: a lump of it up through the sand, no light in it)
            Fx.land(level, b.at, (float) b.r * 1.6F);
            Fx.chunks(level, b.at.add(0, 0.5, 0), 16, 0.45F, 0xF2E2B0, 1.0);
            for (int k = 0; k < 5; k++) Fx.jet(level, b.at.add(0, 0.2, 0), new Vec3(Math.cos(k * 1.26) * 0.14, 0.62, Math.sin(k * 1.26) * 0.14), 1.2F, 0xF2E2B0);
            Fx.splat(level, b.at, (float) b.r * 1.2F, 0xEED69C, 80);
            level.playSound(null, b.at.x, b.at.y, b.at.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 2, 0.6F);
        } else if (b.colour == Sol.NOPAL) {
            // (a cactus of his: spines and green, no light in it)
            Fx.chunks(level, b.at.add(0, 0.8, 0), 14, 0.42F, 0x4C8A50, 0.9);
            for (int k = 0; k < 6; k++) Fx.jet(level, b.at.add(0, 0.6, 0), new Vec3(Math.cos(k * 1.05) * 0.4, 0.2, Math.sin(k * 1.05) * 0.4), 0.6F, 0xEE5A80);
            Fx.shock(level, b.at, (float) b.r * 1.3F, 0xEE5A80);
            level.playSound(null, b.at.x, b.at.y, b.at.z, Sol.sound("cactus"), SoundSource.HOSTILE, 1.4F, 0.9F + him.getRandom().nextFloat() * 0.25F);
        } else light(level, b);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(b.at, b.at).inflate(b.r + 1, 3, b.r + 1), him::canHit)) {
            if (Math.hypot(e.getX() - b.at.x, e.getZ() - b.at.z) < b.r + e.getBbWidth() / 2) hit(e, b.share, 0.55);
        }
    }

    static final int MASH = 0xFFE6A8;

    private void light(ServerLevel level, Burst b) {
        BeamEntity up = BeamEntity.create(level, b.at, b.at.add(0, 6.5, 0), (float) b.r * 1.1F, b.colour).life(8);
        up.setMode(BeamEntity.FIRE);
        level.addFreshEntity(up);
        Fx.shock(level, b.at, (float) b.r * 1.5F, b.colour);
        Fx.spark(level, b.at.add(0, 0.5, 0), 6, b.r * 0.5, 0.4F, b.colour);
        level.playSound(null, b.at.x, b.at.y, b.at.z, Sol.sound("burst"), SoundSource.HOSTILE, 1.4F, 0.9F + him.getRandom().nextFloat() * 0.2F);
    }

    private void hit(LivingEntity e, float share, double up) {
        Integer last = hurt.get(e.getId());
        if (last != null && him.tickCount - last < 9) return;
        if (!Mechanics.trueHit(e, share, him, true)) return;
        hurt.put(e.getId(), him.tickCount);
        him.landedOne();
        e.setDeltaMovement(e.getDeltaMovement().multiply(0.4, 0, 0.4).add(0, up, 0));
        e.hurtMarked = true;
    }

    static double off(Vec3 p, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, l = dx * dx + dz * dz, k = l < 1e-6 ? 0 : Mth.clamp(((p.x - a.x) * dx + (p.z - a.z) * dz) / l, 0, 1);
        return Math.hypot(p.x - a.x - dx * k, p.z - a.z - dz * k);
    }

    /** For the test player: everything about to go off as circles. */
    void marks(List<double[]> out) {
        for (Burst b : new ArrayList<>(bursts)) out.add(new double[]{b.at.x, b.at.z, b.r + 0.3, b.left, b.age});
        for (Thread t : new ArrayList<>(threads)) if (t.left >= 0) line(out, t.a, t.b, 1.3, t.left, 20);
        for (double[] d : new ArrayList<>(told)) out.add(d.clone());
    }

    static void line(List<double[]> out, Vec3 a, Vec3 b, double r, int left, int age) {
        int n = (int) Math.ceil(a.distanceTo(b) / 1.2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) Math.max(1, n));
            out.add(new double[]{p.x, p.z, r, left, age});
        }
    }

    boolean busy() { return !bursts.isEmpty() || !threads.isEmpty() || !told.isEmpty(); }

    void clear() {
        for (Thread t : threads) if (t.beam != null) t.beam.discard();
        threads.clear();
        bursts.clear();
        told.clear();
        hurt.clear();
    }

    /** Whoever is about: the players in the bowl with him. */
    static List<Player> all(ServerLevel level, PaponBossEntity him) { return level.getEntitiesOfClass(Player.class, him.getBoundingBox().inflate(48, 24, 48), him::canHit); }
}
