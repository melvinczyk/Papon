package com.groid.papon.client.dev;

import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.Masher;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * What the test player (client/dev/FightBot) does about whatever is loose in the coliseum: everything on its way is a danger somewhere at some time, it tries seventeen ways to run and takes the one that
 * meets the least of it. It knows a thing a quarter of a second after it is there to be seen, never before.
 */
final class ArenaBot {
    /** How bad it is at (x, z), {@code dt} ticks from now (0 none, 1 a hit). */
    private interface Danger { double at(double x, double z, int dt); }

    private static final int REACT = 5, AHEAD = 26;
    private static final double RUN = 0.27;

    /** A thing on the sand, as it was on the server's last tick. */
    private record Thing(BossProp.Kind kind, Vec3 at, Vec3 aim, Vec3 v, float yaw, float radius, int delay, int life, int age, double gap) {}

    /** All of it, taken on the server (it is never looked at from here: that broke its own lists under it). */
    record Seen(List<Thing> things, List<double[]> marks, List<double[]> rings, Vec3 centre, int slam, double[] spud, List<double[]> ola, boolean loose, double[] chaser, List<Vec3> salts, Vec3 light, Vec3 shadow, List<double[]> ribbons, int a, int b, Vec3 ball) {}

    static volatile Seen seen;
    private static boolean pits;

    /** On the server. */
    static void look(PaponBossEntity him) {
        List<Thing> l = new ArrayList<>();
        boolean loose = him.devBusy();
        for (BossProp p : him.level().getEntitiesOfClass(BossProp.class, him.getBoundingBox().inflate(80))) {
            l.add(new Thing(p.kind(), p.position(), p.devAim(), p.getDeltaMovement(), p.getYRot(), p.radius(), p.delay(), p.devLife(), p.tickCount, p.gap()));
            loose |= switch (p.kind()) {
                case METEOR, TOT, TOT_SMALL, PRODUCE, FRY, CLEAVER, CLEAVER_DART, ROLLER, SALSA_WAVE, MASH, MASHER, SPROUTS, TORO, PESTLE, SPEAR, SALT_PILLAR, SHAVING, SOMBRERO, CALAVERA, CANDY -> true;
                default -> false;
            };
        }
        seen = new Seen(l, him.devMarks(), him.devRings(), him.devCentre(), him.devSlam(), him.devSpud(), him.devOla(), loose, him.devChaser(), him.devSalts(), him.devLight(), him.devShadow(), him.devRibbons(), him.fieldA() > 1 ? (int) him.fieldA() : Coliseum.A, him.fieldB() > 1 ? (int) him.fieldB() : Coliseum.B, him.devBall());
    }

    /** Down, now: a ribbon is about to go over (it takes its head out of the way, and stays down till it is by). */
    static boolean duck(Vec3 at) {
        if (seen != null) for (double[] r : seen.ribbons) {
            double in = (Math.hypot(at.x - r[0], at.z - r[1]) - r[2]) / r[3];
            if (in > -2 && in < 4) return true;
        }
        return false;
    }

    private ArenaBot() {}

    /** Where to run (zero: stay), or null when nothing is coming; {@code jump[0]}: over it, now. */
    static Vec3 way(Minecraft mc, LocalPlayer me, boolean[] jump) {
        Seen him = seen;
        if (him == null) return null;
        List<Danger> all = new ArrayList<>();
        Vec3 at = me.position();
        props(him, at, all, jump);
        for (double[] m : him.marks) {
            // a circle on the ground: x, z, radius, ticks until it goes, how long it has been there to be seen
            if (m[4] < REACT) continue;
            all.add((x, z, dt) -> dt >= m[3] - 1 && dt <= m[3] + 2 && Math.hypot(x - m[0], z - m[1]) < m[2] + 0.4 ? 1 - 0.1 * Math.hypot(x - m[0], z - m[1]) / (m[2] + 0.4) : 0);
        }
        for (double[] r : him.rings) {
            // a ring running out along the ground: x, z, radius, blocks a tick
            double d = Math.hypot(at.x - r[0], at.z - r[1]), in = (d - r[2]) / r[3];
            if (in > 0 && in < 6) jump[0] = true;
        }
        boolean oil = false;
        // (the floor gone out from under the place)
        if (me.onGround()) pits = him.a > 40;
        else if (at.y > Math.floor(at.y) + 0.01) pits = false;
        BlockPos under = me.blockPosition().below();
        for (int i = -7; i <= 7 && !oil; i++) for (int j = -7; j <= 7 && !oil; j++) oil = hot(mc, under.offset(i, 0, j));
        int y = under.getY();
        if (oil) all.add((x, z, dt) -> hot(mc, BlockPos.containing(x, y, z)) ? 0.25 : 0);
        if (him.centre != null) for (double[] o : him.ola) {
            // a wall of salsa: through its gap, and there before it is
            Vec3 m = him.centre;
            boolean onX = o[0] == 0;
            double here = ((onX ? at.x - m.x : at.z - m.z) - o[3]) * o[1], in = here / o[4];       // (blocks, ticks until it is on you)
            if (here < -2.5) continue;
            all.add((x, z, dt) -> {
                double along = ((onX ? x - m.x : z - m.z) - o[3]) * o[1] - o[4] * dt, side = Math.abs((onX ? z - m.z : x - m.x) - o[2]);
                return Math.abs(along) < 1.4 + o[4] && side > 1.3 ? 1 : dt == AHEAD && along > 0 ? Math.min(0.95, side * 0.045 * (in < 60 ? 1 : 0.4)) : 0;
            });
        }
        if (him.spud != null) {
            // the great one: as far out from under it as there is time for
            double[] s = him.spud;
            all.add((x, z, dt) -> dt == AHEAD ? 0.5 * Math.max(0, 1 - Math.hypot(x - s[0], z - s[1]) / 20) + (s[2] < AHEAD + 4 && Math.hypot(x - s[0], z - s[1]) < 10 ? 1 : 0) : 0);
        }
        if (him.chaser != null) {
            // something after them that turns slower than they do (its turn 0: it runs dead straight)
            double[] q = him.chaser;
            Vec3 me0 = at;
            all.add((x, z, dt) -> {
                double px = q[0], pz = q[1], a = Math.atan2(q[3], q[2]);
                for (int i = 0; i < dt; i++) {
                    double k = (i + 1.0) / dt, b = Math.atan2(me0.z + (z - me0.z) * k - pz, me0.x + (x - me0.x) * k - px), t = Math.toDegrees(b - a);
                    t = ((t + 180) % 360 + 360) % 360 - 180;
                    if (i < q[7]) continue;          // (it is not moving yet)
                    a += Math.toRadians(Math.max(-q[6], Math.min(q[6], t)));
                    px += Math.cos(a) * q[4];
                    pz += Math.sin(a) * q[4];
                }
                double d = Math.hypot(x - px, z - pz) - q[5];
                if (dt < q[7]) return d < 0.3 ? 0.3 : 0;
                return d < 0.6 ? 1 : d < 3 ? 0.06 * (3 - d) : 0;
            });
        }
        if (!him.salts.isEmpty() && him.centre != null) {
            // behind one of them, from the middle, by the time it lights
            Vec3 m = him.light != null ? him.light : him.centre;
            all.add((x, z, dt) -> {
                double best = 99;
                for (Vec3 s : him.salts) {
                    double l = Math.hypot(s.x - m.x, s.z - m.z), sx = s.x + (s.x - m.x) / l * 2.4, sz = s.z + (s.z - m.z) / l * 2.4;
                    best = Math.min(best, Math.hypot(x - sx, z - sz));
                }
                return dt == AHEAD ? Math.min(0.9, 0.06 * Math.max(0, best - 0.5)) : 0;
            });
        }
        if (him.shadow != null) all.add((x, z, dt) -> dt == AHEAD ? Math.min(0.9, 0.12 * Math.max(0, Math.hypot(x - him.shadow.x, z - him.shadow.z) - 1.6)) : 0);
        if (all.isEmpty()) return null;
        // (the kerb is no way out)
        Vec3 c = him.centre;
        if (c != null) all.add((x, z, dt) -> Coliseum.offset(x - c.x, z - c.z, him.a, him.b) > -1.5 ? 0.3 : 0);
        double best = cost(all, at, Vec3.ZERO, 0);
        if (best == 0) return Vec3.ZERO;
        Vec3 way = Vec3.ZERO;
        for (int i = 0; i < 24; i++) {
            Vec3 v = new Vec3(Math.cos(Math.PI * i / 12), 0, Math.sin(Math.PI * i / 12));
            // (that way, for as long as it takes, and stand)
            for (int n : new int[]{2, 5, 9, 14, 20, AHEAD}) {
                double q = cost(all, at, v, n) + 0.001 + n * 1e-4;
                if (q < best - 1e-6) {
                    best = q;
                    way = v;
                }
            }
        }
        return way;
    }

    private static double cost(List<Danger> all, Vec3 at, Vec3 way, int until) {
        double sum = 0;
        for (int dt = 1; dt <= AHEAD; dt++) {
            double k = RUN * Math.min(dt, until), x = at.x + way.x * k, z = at.z + way.z * k;
            for (Danger d : all) sum += d.at(x, z, dt) * (dt < 12 ? 1.3 : 1);
        }
        return sum;
    }

    private static boolean hot(Minecraft mc, BlockPos p) {
        var s = mc.level.getBlockState(p);
        if (pits && s.isAir()) return true;
        return s.is(ModBlocks.ARENA_HOT_SAND.get()) || s.is(ModBlocks.ARENA_FRYING_OIL.get());
    }

    private static void props(Seen him, Vec3 me, List<Danger> all, boolean[] jump) {
        for (Thing p : him.things) {
            // (the mash comes off his fists: they are seen coming down)
            if (p.age < REACT && p.kind != BossProp.Kind.MASH) continue;
            Vec3 at = p.at, aim = p.aim, v = p.v;
            switch (p.kind()) {
                case METEOR -> all.add((x, z, dt) -> Math.abs(dt - p.life) <= 1 && Math.hypot(x - aim.x, z - aim.z) < 2.9 ? 1 - 0.1 * Math.hypot(x - aim.x, z - aim.z) / 2.9 : 0);
                case TOT, TOT_SMALL -> {
                    // where its arc comes down
                    double fall = at.y - me.y, g = 0.06;
                    int in = (int) ((v.y + Math.sqrt(Math.max(0, v.y * v.y + 2 * g * fall))) / g);
                    double r = p.kind() == BossProp.Kind.TOT ? 3.4 : 2.2;
                    all.add((x, z, dt) -> Math.abs(dt - in) <= 2 && Math.hypot(x - at.x - v.x * in, z - at.z - v.z * in) < r ? 1 : 0);
                }
                case SOMBRERO -> all.add((x, z, dt) -> Math.hypot(x - at.x - v.x * dt, z - at.z - v.z * dt) < 2.6 ? 1 : 0);
                case CALAVERA -> {
                    if (v.lengthSqr() > 0.8) all.add((x, z, dt) -> dt < 12 && Math.hypot(x - at.x - v.x * dt, z - at.z - v.z * dt) < 1.6 ? 1 : 0);
                }
                case PINATA -> all.add((x, z, dt) -> dt < 10 && Math.hypot(x - at.x - v.x * dt, z - at.z - v.z * dt) < 3.4 && at.y - me.y < 2 ? 1 : 0);
                case PRODUCE -> all.add((x, z, dt) -> Math.hypot(x - at.x - v.x * dt, z - at.z - v.z * dt) < 1.1 && at.y + v.y * dt - 0.03 * dt * dt - me.y < 2 && at.y + v.y * dt - 0.03 * dt * dt > me.y - 1 ? 0.15 : 0);
                case FRY, CLEAVER_DART, SHAVING -> all.add((x, z, dt) -> {
                    int t = dt - p.delay();
                    double px = at.x + aim.x * t, pz = at.z + aim.z * t, py = at.y + aim.y * t;
                    // (a fast thing: anywhere on the last tick's flight)
                    return t >= 0 && py > me.y - 1.5 && py < me.y + 3.5 && near(x, z, px - aim.x, pz - aim.z, px, pz) < 1.0 ? 1 : 0;
                });
                case ROLLER -> all.add((x, z, dt) -> {
                    int t = Math.max(0, dt - p.delay());
                    return Math.hypot(x - at.x - aim.x * t, z - at.z - aim.z * t) < 2.5 ? 1 : 0;
                });
                case MASHER -> {
                    int next = him.slam;
                    if (next >= 0) all.add((x, z, dt) -> (dt >= next - 1 || dt == AHEAD) && !Masher.safe(p.yaw, p.delay(), new Vec3(x - at.x, 0, z - at.z), 0.4) ? 0.6 : 0);
                }
                case MASH -> {
                    double d = Math.hypot(me.x - at.x, me.z - at.z), in = d - p.radius();
                    if (in > 0 && in < 2.9) jump[0] = true;
                }
                default -> {}
            }
        }
    }

    private static double near(double x, double z, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az, l = dx * dx + dz * dz, k = l < 1e-6 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / l));
        return Math.hypot(x - ax - dx * k, z - az - dz * k);
    }
}
