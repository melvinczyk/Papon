package com.groid.papon.boss;

import com.groid.papon.PaponMod;
import com.groid.papon.fx.Fx;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModDamage;
import com.groid.papon.registry.ModSounds;
import com.groid.papon.vehicle.CaravanEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * Phase three's eight of 2026-12-26 (the user: "Mexican and sun themed... a lot more brutal than the other ones, fit in attacks where we are lacking"): the golden god had one blow up close and nothing between them.
 *   El Machete del Sol    a blade of sunlight: across, through you, and down the length of the ring
 *   El Zapateado          he dances: under his heels, then all round them, in and out on the beat
 *   La Lucha Libre        off the ropes (his wall) and through you, twice, and the elbow from the top
 *   El Latigo del Sol     two whips of light round and round him, ankle high: jump them; and they turn back
 *   La Piedra del Sol     the calendar stone, as big as the ring, under everybody: what lights up goes up
 *   Los Soles             little suns, one after the other, each bursting into a cross
 *   El Nopal              rows of cactus at you out of the sand; and then they flower
 *   El Martillazo         the Skyline by its tail, from the sky, nose first
 * His line and his circles are settled {@link #SEEN} ticks and more before they land.
 */
public final class Sol {
    private static final int SEEN = 14;
    static final int GOLD = 0xFFD24A, WHITE = 0xFFF2C0, RED = 0xFF4A1E, GREEN = 0x5CB84A;
    // El Machete: across, through, down
    private static final int ACROSS = 22, THROUGH = 44, OUT = 50, DOWN = 74;
    private static final double BLADE = 5.0, DASH = 9.5, SPLIT = 15;
    // El Zapateado
    static final int[] HEELS = {22, 40, 58, 74, 90, 108};
    private static final double UNDER = 3.6, ROUND = 5.3, TOE = 1.55;
    // La Lucha Libre: 0 to the ropes, 1 off them (he picks his line), 2 through, 3 up, 4 down
    private static final int ROPES = 16, PICK = 17, CLIMB = 24;
    private static final double ELBOW = 3.5;
    // El Latigo
    private static final int LIT = 28, BACK = 76, LASH_END = 128;
    static final double LASH = 14;
    // La Piedra del Sol
    static final int FIRST = 44, EVERY = 34, HELD = 26, CALLS = 6;
    /** Where its inner ring ends, of its whole (client/SolRenderer has it too). */
    public static final double INNER = 0.44;
    // Los Soles
    private static final int FALL = 24;
    // El Nopal
    private static final int[] ROWS = {26, 46, 66};
    // El Martillazo
    private static final int[] SLAMS = {54, 88, 122};
    private static final double UP = 8, NOSE = 3.6;

    private final PaponBossEntity him;
    private int macheteCd = 20, zapateadoCd = 60, luchaCd = 40, latigoCd = 130, piedraCd = 200, solesCd = 70, nopalCd = 100, martillazoCd = 240, gazeCd = 160;
    private int phase, clock, runs, mask;
    private Vec3 way = Vec3.ZERO, from = Vec3.ZERO, at = Vec3.ZERO;
    private double angle, spin;
    private boolean holding;
    private final Set<Integer> struck = new HashSet<>();
    private final Map<Integer, Integer> lashed = new HashMap<>();
    private final List<BeamEntity> whips = new ArrayList<>();
    @Nullable private BossProp stone;

    Sol(PaponBossEntity him) { this.him = him; }

    static boolean mine(BossState s) { return s.ordinal() >= BossState.P3_MACHETE.ordinal() && s.ordinal() <= BossState.P3_MARTILLAZO.ordinal(); }

    /** The ones he does with his feet on the sand. */
    private static boolean afoot(BossState s) { return s == BossState.P3_MACHETE || s == BossState.P3_ZAPATEADO || s == BossState.P3_LATIGO || s == BossState.P3_NOPAL; }

    // ------------------------------------------------------------------ when

    void tick(ServerLevel level) {
        macheteCd--;
        zapateadoCd--;
        luchaCd--;
        latigoCd--;
        piedraCd--;
        solesCd--;
        nopalCd--;
        martillazoCd--;
        BossState s = him.getBossState();
        if (!whips.isEmpty() && s != BossState.P3_LATIGO) dropWhips();
        if (stone != null && s != BossState.P3_PIEDRA) dropStone();
        if (holding && s != BossState.P3_MARTILLAZO) putDown(level);
    }

    void options(List<BossState> to, double d, @Nullable CaravanEntity van, boolean arena) {
        if (macheteCd <= 0 && d < 9) to.add(BossState.P3_MACHETE);
        if (zapateadoCd <= 0 && d < 7) to.add(BossState.P3_ZAPATEADO);
        if (nopalCd <= 0 && d < 20) to.add(BossState.P3_NOPAL);
        if (solesCd <= 0 && d > 3) to.add(BossState.P3_SOLES);
        if (latigoCd <= 0 && d < 11) to.add(BossState.P3_LATIGO);
        if (!arena) return;
        if (luchaCd <= 0) to.add(BossState.P3_LUCHA);
        if (piedraCd <= 0) to.add(BossState.P3_PIEDRA);
        if (van != null && martillazoCd <= 0 && him.distanceTo(van) < 40) to.add(BossState.P3_MARTILLAZO);
    }

    void start(BossState s) {
        switch (s) {
            case P3_MACHETE -> macheteCd = 130;
            case P3_ZAPATEADO -> zapateadoCd = 230;
            case P3_LUCHA -> luchaCd = 260;
            case P3_LATIGO -> latigoCd = 460;
            case P3_PIEDRA -> piedraCd = 760;
            case P3_SOLES -> solesCd = 340;
            case P3_NOPAL -> nopalCd = 360;
            case P3_MARTILLAZO -> martillazoCd = 640;
            default -> {}
        }
    }

    void clear(ServerLevel level) {
        dropWhips();
        dropStone();
        if (holding) putDown(level);
    }

    private void dropWhips() {
        for (BeamEntity b : whips) b.discard();
        whips.clear();
        lashed.clear();
    }

    private void dropStone() {
        if (stone != null) stone.discard();
        stone = null;
        mask = 0;
    }

    private void putDown(ServerLevel level) {
        holding = false;
        CaravanEntity van = him.van(level);
        if (van == null) return;
        van.setTilt(0);
        van.setCarried(false);
        Vec3 c = him.devCentre(), to = c == null ? van.position() : Bronca.inside(c, van.position(), 3.4);
        van.setPos(to.x, him.groundY(to), to.z);
    }

    /** The sun has its eye on you: every so often, whatever he is at, it comes down three times after you, a step behind. */
    void gaze(ServerLevel level) {
        BossState s = him.getBossState();
        if (s == BossState.P3_NOVA || s == BossState.P3_PIEDRA || s == BossState.P3_SOLAR || s == BossState.P3_LATIGO || --gazeCd > 0) return;
        if (gazeCd > -24) {
            if (gazeCd % 8 == 0) for (var p : Jarana.all(level, him)) him.jarana().burst(level, ground(p.position()), 18, 1.6, 0.13F, Jarana.GOLD);
            return;
        }
        gazeCd = him.rage() ? 110 : 170;
    }

    // ------------------------------------------------------------------ what

    boolean tickState(ServerLevel level, @Nullable LivingEntity target) {
        BossState s = him.getBossState();
        if (!mine(s)) return false;
        int t = him.stateTicks();
        if (t == 1) {
            struck.clear();
            phase = clock = runs = mask = 0;
            way = look();
            from = him.position();
        }
        him.getNavigation().stop();
        if (afoot(s) && him.isFlying()) him.setFlying(false);
        switch (s) {
            case P3_MACHETE -> machete(level, target, t);
            case P3_ZAPATEADO -> zapateado(level, target, t);
            case P3_LUCHA -> lucha(level, target);
            case P3_LATIGO -> latigo(level, target, t);
            case P3_PIEDRA -> piedra(level, target, t);
            case P3_SOLES -> soles(level, target, t);
            case P3_NOPAL -> nopal(level, target, t);
            default -> martillazo(level, target, t);
        }
        return true;
    }

    // ------------------------------------------------------------------ El Machete del Sol

    private void machete(ServerLevel level, @Nullable LivingEntity target, int t) {
        boolean settled = t >= ACROSS - SEEN && t <= ACROSS || t >= THROUGH - SEEN && t <= OUT || t >= DOWN - 17 && t <= DOWN;
        if (target != null && !settled && t < DOWN) him.turnToward(target.position(), 24F);
        if (t == 4) {
            cue(level, him.position(), "machete_light", 2.4F, 1);
            him.say("p3_combo", 40);
        }
        Vec3 foot = foot();
        if (t > 3 && t < ACROSS - SEEN && target != null) step(target, 0.9);
        if (t == ACROSS - SEEN || t == THROUGH - SEEN || t == DOWN - 17) way = look();
        if (settled) him.face(him.position().add(way.scale(5)));
        if (t == ACROSS - SEEN) for (int i = -2; i <= 2; i++) Fx.warnClosing(level, foot.add(way.yRot(i * 0.55F).scale(3.1)), 1.7F, Fx.DANGER, SEEN);
        if (t == ACROSS) {
            for (LivingEntity e : him.inCone(level, him.position().add(0, 1, 0), way, BLADE, 78)) if (him.strike(e, 11F, ModDamage.DEMIGOD, true)) toss(e, way.scale(0.4), 0.25);
            cue(level, foot, "machete_cut", 2.6F, 1);
            Fx.slash(level, him.position().add(0, 1.3, 0).add(way.scale(1.6)), him.getYRot(), 5F, GOLD);
            PaponNetwork.shake(level, foot, 18, 0.3F, 7);
            // the light of it goes on: an arc of it out past the blade
            for (int i = -3; i <= 3; i++) burst(level, foot.add(way.yRot(i * 0.32F).scale(8)), 16, 1.35, 0.13F, Jarana.GOLD);
        }
        if (t == THROUGH - SEEN) {
            Vec3 c = him.devCentre();
            spin = c == null ? DASH : Math.min(DASH, Math.max(1, Bronca.wall(him.position(), way, c) - 1.5));
            Fx.warnLine(level, foot, foot.add(way.scale(spin + 1)), 2.8F, Fx.DANGER, SEEN);
            struck.clear();
        }
        if (t >= THROUGH && t < OUT) {
            him.setDeltaMovement(way.scale(spin / (OUT - THROUGH)).add(0, him.getDeltaMovement().y, 0));
            for (LivingEntity e : near(level, him.position(), 1.6)) if (struck.add(e.getId()) && him.strike(e, 13F, ModDamage.DEMIGOD, true)) toss(e, new Vec3(-way.z, 0, way.x).scale(0.5), 0.45);
            if (t == THROUGH) cue(level, foot, "sun_dash", 2.6F, 1);
            Fx.spark(level, him.position().add(0, 1.2, 0), 5, 0.5, 0.4F, GOLD);
        }
        if (t == OUT) him.setDeltaMovement(way.scale(0.1));
        if (t == DOWN - 17) Fx.warnLine(level, foot, foot.add(way.scale(SPLIT)), 2.9F, Fx.DANGER, 17);
        if (t == DOWN) {
            for (LivingEntity e : near(level, him.position(), SPLIT)) if (inLine(e, way, SPLIT, 1.4) && him.strike(e, 17F, ModDamage.DEMIGOD, true)) toss(e, way.scale(0.5), 0.8);
            beam(level, foot.add(way).add(0, 0.5, 0), foot.add(way.scale(SPLIT)).add(0, 0.5, 0), 2.2F, GOLD, 8);
            for (int i = 1; i < 8; i++) Fx.jet(level, foot.add(way.scale(i * 2)), new Vec3(0, 0.6, 0), 1.4F, i % 2 == 0 ? WHITE : GOLD);
            cue(level, foot.add(way.scale(3)), "machete_down", 3.2F, 1);
            Fx.scorch(level, foot.add(way.scale(3)), 2, 160);
            PaponNetwork.shake(level, foot, 34, 0.8F, 14);
            // and the ring cracks to either side of where it went
            for (int i = 1; i <= (him.rage() ? 5 : 4); i++) for (int s : new int[]{-1, 1}) burst(level, foot.add(way.scale(2.6 * i)).add(new Vec3(-way.z, 0, way.x).scale(s * (1.6 + 0.75 * i))), 14 + 2 * i, 1.3, 0.13F, Jarana.RED);
        }
        if (t >= BossState.P3_MACHETE.duration - 6) over();
    }

    // ------------------------------------------------------------------ El Zapateado

    private void zapateado(ServerLevel level, @Nullable LivingEntity target, int t) {
        if (target != null) him.turnToward(target.position(), 9F);
        if (t == 2) {
            him.crowdReact(level, CrowdMood.CLAP, 110);
            him.say("p3_mariachi", 40);
        }
        Vec3 foot = foot();
        for (int i = 0; i < HEELS.length; i++) {
            boolean out = i % 2 == 1;
            // between two of them he travels, after you, and never while they are marked
            if (target != null && t > (i == 0 ? 2 : HEELS[i - 1]) && t < HEELS[i] - SEEN) step(target, 0.85);
            if (t == HEELS[i] - SEEN) {
                him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
                at = foot;
                if (!out) Fx.warnClosing(level, at, (float) UNDER, Fx.DANGER, SEEN);
                else for (Vec3 p : around(at)) Fx.warnClosing(level, p, (float) TOE, Fx.DANGER, SEEN);
            }
            if (t != HEELS[i]) continue;
            boolean last = i == HEELS.length - 1;
            for (LivingEntity e : near(level, at, ROUND + TOE)) {
                double d = Math.hypot(e.getX() - at.x, e.getZ() - at.z);
                if (out == d < ROUND - TOE - 0.1 || !out && d > UNDER || e.getY() - at.y > 1.6) continue;
                if (him.strike(e, last ? 15F : 11F, ModDamage.DEMIGOD, true)) toss(e, away(e).scale(out ? -0.25 : 0.35), 0.5);
            }
            cue(level, at, "heel", 3, 0.92F + 0.05F * i);
            Fx.shock(level, at, (float) (out ? ROUND + TOE : UNDER), out ? RED : GOLD);
            for (Vec3 p : out ? around(at) : List.of(at)) Fx.jet(level, p.add(0, 0.1, 0), new Vec3(0, 0.5, 0), 1.3F, out ? RED : GOLD);
            Fx.dust(level, at, out ? 4 : 2, 12);
            PaponNetwork.shake(level, at, 24, 0.45F, 7);
            if (last || him.rage()) him.mashRing(level, at, last ? 0.5 : 0.4);
            if (last) him.crowdReact(level, CrowdMood.ROAR, 50);
        }
        if (t >= BossState.P3_ZAPATEADO.duration - 6) over();
    }

    private static List<Vec3> around(Vec3 at) {
        List<Vec3> out = new ArrayList<>();
        for (int k = 0; k < 13; k++) out.add(at.add(Math.cos(k * Math.PI * 2 / 13) * ROUND, 0, Math.sin(k * Math.PI * 2 / 13) * ROUND));
        return out;
    }

    // ------------------------------------------------------------------ La Lucha Libre

    private void lucha(ServerLevel level, @Nullable LivingEntity target) {
        Vec3 c = him.devCentre();
        if (c == null || target == null) {
            him.noPhysics = false;
            over();
            return;
        }
        clock++;
        him.setFlying(true);
        him.noPhysics = true;
        if (phase == 0) {
            // back into the ropes, away from you
            if (clock == 1) {
                Vec3 o = him.position().subtract(target.position()).multiply(1, 0, 1);
                o = o.lengthSqr() < 0.01 ? look().scale(-1) : o.normalize();
                from = him.position();
                at = Bronca.inside(c, c.add(o.scale(40)), 1.6).add(0, 1.2, 0);
                him.say("p3_flash", 40);
                him.crowdReact(level, CrowdMood.CHEER, 60);
                cue(level, him.position(), "ring_bell", 3, 1);
            }
            glide(from, at, clock / (double) ROPES);
            him.face(target.position());
            if (clock >= ROPES) twang(level);
            return;
        }
        if (phase == 1) {
            // pressed into them, and the line he is coming down
            him.setDeltaMovement(Vec3.ZERO);
            if (clock <= PICK - SEEN) {
                him.face(him.predict(target, 6));
                way = look();
            }
            if (clock == PICK - SEEN) {
                from = him.position();
                at = from.add(way.scale(Math.max(6, Bronca.wall(from, way, c) - 1.2)));
                Fx.warnLine(level, ground(from), ground(at), 3.0F, Fx.DANGER, SEEN + 1);
            }
            if (clock < PICK) return;
            struck.clear();
            cue(level, him.position(), "sun_dash", 3, 0.9F);
            go(2);
            return;
        }
        if (phase == 2) {
            double far = from.distanceTo(at);
            int n = Math.max(4, (int) Math.ceil(far / 2.4));
            glide(from, at, clock / (double) n);
            him.face(at);
            for (LivingEntity e : near(level, him.position().add(him.getDeltaMovement().scale(0.5)), 1.75)) {
                if (!struck.add(e.getId()) || !him.strike(e, 15F, ModDamage.DEMIGOD, true)) continue;
                toss(e, way.scale(0.7), 0.75);
                Fx.hit(level, e.position().add(0, 1.2, 0), 1.8F, WHITE);
            }
            Fx.spark(level, him.position().add(0, 1.2, 0), 5, 0.4, 0.4F, GOLD);
            if (clock % 2 == 0) Fx.dust(level, ground(him.position()), 0.7, 3);
            if (clock < n) return;
            if (++runs < (him.rage() ? 3 : 2)) twang(level);
            else {
                from = him.position();
                go(3);
            }
            return;
        }
        double floor = c.y;
        if (phase == 3) {
            // up on the top rope, over where you are, and there he stays
            if (clock == CLIMB - SEEN - 3 || clock == 1) at = ground(Bronca.inside(c, him.predict(target, 4), 1.5));
            if (clock == CLIMB - SEEN - 3) {
                Fx.warnClosing(level, at, (float) ELBOW, Fx.DANGER, SEEN + 6);
                him.crowdReact(level, CrowdMood.GASP, 20);
            }
            Vec3 over = new Vec3(at.x, floor + 10, at.z);
            Vec3 d = over.subtract(him.position());
            him.setDeltaMovement(d.scale(clock > CLIMB - 6 ? 0.6 : 0.28));
            if (clock >= CLIMB) go(4);
            return;
        }
        if (clock <= 3) {
            him.setDeltaMovement(new Vec3(at.x, floor + 0.05, at.z).subtract(him.position()).scale(1.0 / (4 - clock)));
            return;
        }
        if (clock == 4) {
            him.setDeltaMovement(Vec3.ZERO);
            him.setPos(at.x, floor, at.z);
            for (LivingEntity e : near(level, at, ELBOW)) if (him.strike(e, 19F, ModDamage.BELLY_FLOP, true)) toss(e, away(e).scale(0.9), 0.8);
            Fx.land(level, at, 6);
            Fx.chunks(level, at.add(0, 0.4, 0), 30, 0.6F, 0xE8CF94, 1.1);
            cue(level, at, "elbow", 3.4F, 1);
            PaponNetwork.shake(level, at, 40, 1, 20);
            him.crowdReact(level, CrowdMood.ROAR, 60);
            him.mashRing(level, at, 0.5);
            for (int k = 0; k < 10; k++) for (int r = 0; r < 2; r++) burst(level, at.add(Math.cos(k * 0.628 + r * 0.31) * (6 + 3.2 * r), 0, Math.sin(k * 0.628 + r * 0.31) * (6 + 3.2 * r)), 16 + 9 * r, 1.4, 0.13F, Jarana.GOLD);
        }
        him.setDeltaMovement(Vec3.ZERO);
        if (clock >= 22) {
            him.noPhysics = false;
            over();
        }
    }

    private void twang(ServerLevel level) {
        go(1);
        cue(level, him.position(), "ropes", 3, 0.95F + 0.08F * runs);
        PaponNetwork.shake(level, him.position(), 26, 0.35F, 8);
        Fx.dust(level, him.position(), 1.2, 8);
    }

    private void glide(Vec3 a, Vec3 b, double k) { him.setDeltaMovement(a.lerp(b, Mth.clamp(k, 0, 1)).subtract(him.position())); }

    // ------------------------------------------------------------------ El Latigo del Sol

    private int arms() { return him.rage() ? 3 : 2; }

    private void latigo(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 foot = foot();
        him.setDeltaMovement(0, him.getDeltaMovement().y, 0);
        if (t == 2) {
            him.say("p3_laser", 40);
            cue(level, foot, "whip_up", 3, 1);
        }
        if (t == 8) {
            angle = target == null ? 0 : Math.atan2(target.getZ() - foot.z, target.getX() - foot.x) + Math.PI / arms();
            for (int i = 0; i < arms(); i++) whips.add(beam(level, foot, foot.add(1, 0, 0), 0.34F, GOLD, 200));
            for (BeamEntity b : whips) b.setMode(BeamEntity.AIM);
            spin = him.getRandom().nextBoolean() ? 1 : -1;
        }
        if (whips.isEmpty()) return;
        // round, gathering; to a stop; and back the other way, faster
        double v = t < LIT ? 0.012 : t < BACK - 8 ? Math.min(0.074, 0.03 + (t - LIT) * 0.003) : t < BACK + 8 ? 0.074 * (BACK - t) / 8.0 : -Math.min(him.rage() ? 0.094 : 0.086, 0.074 + (t - BACK - 8) * 0.0006);
        angle += v * spin;
        if (t == LIT) {
            for (BeamEntity b : whips) b.setMode(BeamEntity.FIRE);
            cue(level, foot, "whip_crack", 3.4F, 1);
            PaponNetwork.shake(level, foot, 30, 0.5F, 10);
        }
        if (t == BACK) cue(level, foot, "whip_crack", 3.4F, 0.84F);
        if (t >= LIT && t < LASH_END && t % 12 == 0) cue(level, foot, "whip_hum", 1.8F, 0.9F + (float) Math.abs(v) * 2);
        if (t == LASH_END) {
            dropWhips();
            cue(level, foot, "whip_crack", 3, 1.2F);
        }
        for (int i = 0; i < whips.size(); i++) {
            double a = angle + Math.PI * 2 * i / whips.size();
            Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a)), tip = foot.add(dir.scale(LASH));
            whips.get(i).set(foot.add(dir.scale(0.9)).add(0, 0.42, 0), tip.add(0, 0.42, 0));
            if (t < LIT) continue;
            if (t % 2 == 0) Fx.spark(level, foot.add(dir.scale(3 + him.getRandom().nextDouble() * (LASH - 3))).add(0, 0.3, 0), 1, 0.1, 0.3F, WHITE);
            for (LivingEntity e : near(level, foot, LASH)) {
                Vec3 r = e.position().subtract(foot);
                if (r.y > 0.7 || r.dot(dir) < 0.5 || Math.abs(r.x * dir.z - r.z * dir.x) > 0.45 + e.getBbWidth() / 2) continue;
                Integer last = lashed.get(e.getId());
                if (last != null && t - last < 14 && t >= last) continue;
                lashed.put(e.getId(), t);
                if (!him.strike(e, 10F, ModDamage.DEMIGOD, true)) continue;
                toss(e, new Vec3(-dir.z, 0, dir.x).scale(0.5 * Math.signum(v * spin)), 0.5);
                cue(level, e.position(), "whip_crack", 1.6F, 1.5F);
            }
        }
        // no standing still between two jumps
        if (target != null && t > LIT + 6 && t < LASH_END - 20 && t % (him.rage() ? 21 : 30) == 0) burst(level, ground(target.position()), 20, 1.5, 0.13F, Jarana.RED);
        if (t >= BossState.P3_LATIGO.duration) over();
    }

    // ------------------------------------------------------------------ La Piedra del Sol

    /** Which of its sixteen fields (eight wedges inside, then the same eight outside) go up at call {@code k}: turned by where the stone began. */
    private int fields(int k) {
        int even = 0x55, turn = runs;
        int in, out;
        switch (k % 6) {
            case 0 -> { in = even; out = even; }
            case 1 -> { in = even << 1; out = even << 1; }
            case 2 -> { in = 0xFF; out = even; }
            case 3 -> { in = even; out = even << 1; }
            case 4 -> { in = 0x33; out = 0xCC; }
            default -> { in = 0xFF; out = 0x55 << 1; }
        }
        in = (in << turn | in >> 8 - turn) & 0xFF;
        out = (out << turn | out >> 8 - turn) & 0xFF;
        return in | out << 8;
    }

    /** Which field a place is in, or -1 off the stone. */
    static int field(double dx, double dz) {
        double x = dx / (Coliseum.A - 1), z = dz / (Coliseum.B - 1), r = Math.hypot(x, z);
        if (r > 1.02) return -1;
        return (int) (Mth.positiveModulo(Math.atan2(z, x), Math.PI * 2) / (Math.PI / 4)) % 8 + (r > INNER ? 8 : 0);
    }

    private void piedra(ServerLevel level, @Nullable LivingEntity target, int t) {
        Vec3 c = him.devCentre();
        if (c == null) {
            over();
            return;
        }
        him.setFlying(true);
        him.setDeltaMovement(new Vec3(c.x, c.y + 7 + Math.sin(t * 0.09) * 0.5, c.z).subtract(him.position()).scale(0.16));
        if (target != null) him.turnToward(target.position(), 8F);
        if (t == 2) {
            him.say("p3_solar", 60);
            him.crowdReact(level, CrowdMood.GASP, 50);
            runs = him.getRandom().nextInt(8);
        }
        if (t == 6) {
            stone = BossProp.create(level, BossProp.Kind.PIEDRA, him, new Vec3(c.x, c.y, c.z)).life(BossState.P3_PIEDRA.duration + 10);
            stone.setVariant(0);
            level.addFreshEntity(stone);
            cue(level, c, "stone_rise", 4, 1);
            PaponNetwork.shake(level, c, 60, 0.55F, 34);
        }
        if (stone == null) return;
        for (int k = 0; k < CALLS; k++) {
            int lit = FIRST + k * EVERY, off = lit + HELD;
            if (t == lit) {
                mask = fields(k);
                stone.setVariant(mask | k + 1 << 16);
                cue(level, c, "stone_call", 4, 0.9F + 0.06F * k);
            }
            if (t == off) {
                stone.setVariant(mask | k + 1 << 16 | 1 << 24);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(32, 6, 32), him::hittable)) {
                    int f = field(e.getX() - c.x, e.getZ() - c.z);
                    if (f < 0 || (mask >> f & 1) == 0 || e.getY() - c.y > 5) continue;
                    if (Mechanics.trueHit(e, 0.27F, him, true)) {
                        him.landedOne();
                        toss(e, Vec3.ZERO, 0.85);
                    }
                }
                for (int i = 0; i < 46; i++) {
                    double a = him.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(him.getRandom().nextDouble());
                    Vec3 p = c.add(Math.cos(a) * r * (Coliseum.A - 1), 0.1, Math.sin(a) * r * (Coliseum.B - 1));
                    int f = field(p.x - c.x, p.z - c.z);
                    if (f >= 0 && (mask >> f & 1) == 1) Fx.jet(level, p, new Vec3(0, 0.85, 0), 1.9F, i % 3 == 0 ? WHITE : i % 3 == 1 ? GOLD : RED);
                }
                cue(level, c, "stone_blast", 4.5F, 0.94F + 0.04F * (k % 3));
                PaponNetwork.shake(level, c, 64, 0.75F, 12);
                mask = 0;
            }
            // and through the later ones he throws a sun down into what is left
            if (target != null && (k > 2 || him.rage()) && t == lit + 4) sun(level, him.predict(target, 14), FALL, 0);
        }
        if (t == FIRST + (CALLS - 1) * EVERY + HELD) him.crowdReact(level, CrowdMood.ROAR, 60);
        if (t >= BossState.P3_PIEDRA.duration) over();
    }

    // ------------------------------------------------------------------ Los Soles

    private void soles(ServerLevel level, @Nullable LivingEntity target, int t) {
        him.setFlying(true);
        if (target != null) {
            Vec3 o = him.position().subtract(target.position()).multiply(1, 0, 1);
            o = o.lengthSqr() < 0.01 ? look().scale(-1) : o.normalize();
            Vec3 to = target.position().add(o.yRot(0.25F).scale(9));
            Vec3 c = him.devCentre();
            if (c != null) to = Bronca.inside(c, to, 3);
            him.setDeltaMovement(new Vec3(to.x, him.groundY(him.position()) + 5.5, to.z).subtract(him.position()).scale(0.12));
            him.turnToward(target.position(), 14F);
        }
        if (t == 2) {
            him.say("p3_comet", 40);
            cue(level, him.position(), "sun_gather", 3, 1);
        }
        int many = him.rage() ? 9 : 7, gap = him.rage() ? 11 : 13;
        int i = (t - 22) / gap;
        if (target != null && t >= 22 && (t - 22) % gap == 0 && i < many) sun(level, i % 3 == 2 ? target.position() : him.predict(target, 16), FALL, i % 2 == 0 ? 0 : Math.PI / 4);
        if (t >= BossState.P3_SOLES.duration) over();
    }

    /** One of them, out of his hand, to there; and the cross of it. */
    private void sun(ServerLevel level, Vec3 to, int fly, double turn) {
        Vec3 c = him.devCentre();
        Vec3 g = ground(c == null ? to : Bronca.inside(c, to, 1.2)), s = him.position().add(look().scale(1.2)).add(0, 3, 0);
        level.addFreshEntity(BossProp.create(level, BossProp.Kind.SOLECITO, him, s).toss(g.add(0, 0.6, 0), fly));
        burst(level, g, fly, 2.5, 0.2F, Jarana.GOLD);
        for (int k = 0; k < 4; k++) for (int r = 1; r <= 2; r++) {
            double a = turn + k * Math.PI / 2;
            burst(level, g.add(Math.cos(a) * (1.2 + 2.6 * r), 0, Math.sin(a) * (1.2 + 2.6 * r)), fly + 5 + 5 * r, 1.25, 0.12F, Jarana.RED);
        }
        cue(level, s, "sun_throw", 2.4F, 0.9F + him.getRandom().nextFloat() * 0.2F);
    }

    // ------------------------------------------------------------------ El Nopal

    private void nopal(ServerLevel level, @Nullable LivingEntity target, int t) {
        him.setDeltaMovement(him.getDeltaMovement().multiply(0.4, 1, 0.4));
        if (target != null) him.turnToward(target.position(), 16F);
        if (t == 2) him.say("p3_volcan", 40);
        Vec3 foot = foot();
        for (int w = 0; w < ROWS.length; w++) {
            if (t != ROWS[w]) continue;
            cue(level, foot, "heel", 3, 0.7F + 0.05F * w);
            Fx.land(level, foot.add(look().scale(1.4)), 3);
            PaponNetwork.shake(level, foot, 26, 0.5F, 9);
            if (target == null) continue;
            Vec3 aim = him.predict(target, 10).subtract(foot).multiply(1, 0, 1).normalize();
            int lines = w == 1 ? 2 : w == 2 || him.rage() ? 3 : 1;
            for (int l = 0; l < lines; l++) {
                Vec3 dir = aim.yRot((l - (lines - 1) / 2F) * 0.42F);
                for (int i = 0; i < 9; i++) {
                    Vec3 p = foot.add(dir.scale(3 + 2.5 * i));
                    if (!him.onSand(p, 1)) break;
                    int up = SEEN + 2 * i, bloom = up + 46 + 3 * i;
                    burst(level, p, up, 1.25, 0.15F, NOPAL);
                    BossProp n = BossProp.create(level, BossProp.Kind.NOPAL, him, p).life(bloom);
                    n.setVariant(up);
                    n.setYRot(him.getRandom().nextInt(360));
                    level.addFreshEntity(n);
                    // (every other one flowers: a way through between them)
                    if (i % 2 == w % 2) blooms.add(new double[]{p.x, p.y, p.z, bloom - 18});
                }
            }
        }
        if (t >= BossState.P3_NOPAL.duration) over();
    }

    /** The colour of a burst that is only the ground giving way to a cactus. */
    static final int NOPAL = 0x6FCF52;
    private final List<double[]> blooms = new ArrayList<>();

    /** (they flower whatever he has gone on to) */
    void tickBlooms(ServerLevel level) {
        for (int i = blooms.size() - 1; i >= 0; i--) {
            double[] b = blooms.get(i);
            if (--b[3] > 0) continue;
            blooms.remove(i);
            burst(level, new Vec3(b[0], b[1], b[2]), 18, 2.0, 0.15F, Jarana.PINK);
        }
    }

    // ------------------------------------------------------------------ El Martillazo

    private void martillazo(ServerLevel level, @Nullable LivingEntity target, int t) {
        CaravanEntity van = him.van(level);
        Vec3 c = him.devCentre();
        if (van == null || c == null || target == null || van.isVehicle()) {
            him.noPhysics = false;
            over();
            return;
        }
        him.setFlying(true);
        him.noPhysics = true;
        if (t == 1) {
            from = him.position();
            at = van.position();
            angle = van.getYRot();
            him.say("p3_nitro", 50);
        }
        if (t <= 14) {
            glide(from, at.add(0, 2.4, 0), t / 14.0);
            him.face(at);
            if (t == 14) {
                van.setCarried(true);
                holding = true;
                cue(level, at, "car_grab", 3, 1);
                level.playSound(null, at.x, at.y, at.z, ModSounds.SKYLINE_REV.get(), SoundSource.HOSTILE, 2.6F, 1);
            }
            return;
        }
        int i = 0;
        while (i < SLAMS.length && t > SLAMS[i] + 9) i++;
        double floor = c.y;
        if (i >= SLAMS.length) {
            if (holding) putDown(level);
            him.setDeltaMovement(new Vec3(him.getX(), floor + 3, him.getZ()).subtract(him.position()).scale(0.2));
            if (t >= BossState.P3_MARTILLAZO.duration) {
                him.noPhysics = false;
                over();
            }
            return;
        }
        int in = SLAMS[i] - t;
        if (in >= 17) at = ground(Bronca.inside(c, in > 17 ? target.position() : him.predict(target, 5), 2.5));
        if (in == 17) {
            Fx.warnClosing(level, at, (float) NOSE, Fx.DANGER, 17);
            level.playSound(null, at.x, at.y, at.z, ModSounds.SKYLINE_REV.get(), SoundSource.HOSTILE, 2.2F, 1.15F + 0.1F * i);
        }
        // up over you; there; and straight down
        double up = in > 4 ? UP : in > 0 ? UP * Math.sqrt(in / 5.0) * 0.9 : 0;
        Vec3 want = new Vec3(at.x, floor + 4.3 + up, at.z), d = want.subtract(him.position());
        him.setDeltaMovement(in <= 4 ? d : d.scale(in > 17 ? 0.3 : 0.55));
        him.face(him.position().add(target.getX() - at.x + 0.01, 0, target.getZ() - at.z));
        float turn = (float) angle + t * (in > 4 ? 9 : 0);
        van.setYRot(turn);
        double k = Mth.clamp((t - 14) / 12.0, 0, 1);
        van.setTilt((float) (-84 * k));
        Vec3 hung = him.position().add(him.getDeltaMovement()).add(0, -2.6 - 0.9 * k, 0);
        van.setPos(hung.x, hung.y, hung.z);
        van.setDeltaMovement(Vec3.ZERO);
        if (in != 0) return;
        for (LivingEntity e : near(level, at, NOSE)) if (him.strike(e, 18F, ModDamage.CARAVAN, true)) toss(e, away(e).scale(1.0), 0.75);
        boolean last = i == SLAMS.length - 1;
        Fx.land(level, at, 6);
        Fx.chunks(level, at.add(0, 0.4, 0), 34, 0.6F, 0xD9C08A, 1.1);
        Fx.spark(level, at.add(0, 0.6, 0), 24, 1.4, 0.45F, 0xB050FF);
        cue(level, at, "car_slam", 4, last ? 0.86F : 1 + 0.05F * i);
        PaponNetwork.shake(level, at, 46, 1, 18);
        him.mashRing(level, at, 0.5);
        int n = last ? 14 : 8;
        for (int r = 0; r < (last ? 3 : 1); r++) for (int q = 0; q < n; q++) {
            double a = q * Math.PI * 2 / n + r * Math.PI / n;
            burst(level, at.add(Math.cos(a) * (6 + 3.1 * r), 0, Math.sin(a) * (6 + 3.1 * r)), 15 + 7 * r, 1.35, 0.13F, PURPLE);
        }
        if (last) him.crowdReact(level, CrowdMood.ROAR, 70);
    }

    private static final int PURPLE = 0xB060FF;

    // ------------------------------------------------------------------ what they share

    private void burst(ServerLevel level, Vec3 p, int in, double r, float share, int colour) { if (him.onSand(p, 0.6)) him.jarana().burst(level, p, in, r, share, colour); }

    private void go(int p) {
        phase = p;
        clock = 0;
    }

    private void over() { him.setBossState(BossState.IDLE); }

    private Vec3 look() { return Vec3.directionFromRotation(0, him.getYRot()); }

    private Vec3 ground(Vec3 p) {
        Vec3 c = him.devCentre();
        return new Vec3(p.x, c != null ? c.y : him.groundY(p), p.z);
    }

    private Vec3 foot() { return ground(him.position()); }

    private void step(LivingEntity target, double most) {
        Vec3 d = target.position().subtract(him.position()).multiply(1, 0, 1);
        double l = d.length();
        him.setDeltaMovement(l < 0.01 ? Vec3.ZERO : d.scale(Mth.clamp((l - 2.6) * 0.3, 0, most) / l).add(0, him.getDeltaMovement().y, 0));
    }

    private boolean inLine(LivingEntity e, Vec3 dir, double far, double half) {
        Vec3 r = e.position().subtract(him.position());
        double on = r.x * dir.x + r.z * dir.z;
        return on > -0.4 && on < far + e.getBbWidth() / 2 && Math.abs(r.x * dir.z - r.z * dir.x) < half + e.getBbWidth() / 2 && r.y < 2.6;
    }

    private Vec3 away(LivingEntity e) {
        Vec3 o = e.position().subtract(him.position()).multiply(1, 0, 1);
        return o.lengthSqr() < 1e-4 ? look() : o.normalize();
    }

    private List<LivingEntity> near(ServerLevel level, Vec3 p, double r) {
        List<LivingEntity> out = level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(r + 1, 4, r + 1), him::hittable);
        out.removeIf(e -> Math.hypot(e.getX() - p.x, e.getZ() - p.z) > r + e.getBbWidth() / 2);
        return out;
    }

    private static void toss(LivingEntity e, Vec3 v, double up) {
        e.setDeltaMovement(v.x, up, v.z);
        e.hurtMarked = true;
    }

    private static BeamEntity beam(ServerLevel level, Vec3 a, Vec3 b, float wide, int colour, int life) {
        BeamEntity e = BeamEntity.create(level, a, b, wide, colour).life(life);
        e.setMode(BeamEntity.FIRE);
        level.addFreshEntity(e);
        return e;
    }

    /** One of tools/gen_sol_sounds.py's. */
    static net.minecraft.sounds.SoundEvent sound(String name) { return net.minecraft.sounds.SoundEvent.createVariableRangeEvent(com.groid.papon.PaponMod.id("boss.sol_" + name)); }

    static void cue(ServerLevel level, Vec3 p, String name, float volume, float pitch) {
        level.playSound(null, p.x, p.y, p.z, SoundEvent.createVariableRangeEvent(PaponMod.id("boss.sol_" + name)), SoundSource.HOSTILE, volume, pitch);
    }

    /** (client/dev/ArenaBot) circles about to go: x, z, radius, ticks left, ticks seen. (Bursts tell of themselves: Jarana.) */
    void marks(List<double[]> out) {
        BossState s = him.getBossState();
        int t = him.stateTicks();
        Vec3 p = him.position();
        if (s == BossState.P3_MACHETE) {
            if (t >= ACROSS - SEEN && t <= ACROSS) for (int i = -2; i <= 2; i++) {
                Vec3 q = p.add(way.yRot(i * 0.55F).scale(3.1));
                out.add(new double[]{q.x, q.z, 2.1, ACROSS - t, t - ACROSS + SEEN});
            }
            if (t >= THROUGH - SEEN && t < OUT) Jarana.line(out, p, p.add(way.scale(spin * (t < THROUGH ? 1 : (OUT - t) / (double) (OUT - THROUGH)) + 0.6)), 1.6, Math.max(1, THROUGH - t + 2), t - THROUGH + SEEN);
            if (t >= DOWN - 17 && t <= DOWN) Jarana.line(out, p, p.add(way.scale(SPLIT)), 1.4, DOWN - t, t - DOWN + 17);
        }
        if (s == BossState.P3_ZAPATEADO) for (int i = 0; i < HEELS.length; i++) {
            if (t < HEELS[i] - SEEN || t > HEELS[i]) continue;
            if (i % 2 == 0) out.add(new double[]{at.x, at.z, UNDER, HEELS[i] - t, t - HEELS[i] + SEEN});
            else for (Vec3 q : around(at)) out.add(new double[]{q.x, q.z, TOE, HEELS[i] - t, t - HEELS[i] + SEEN});
        }
        if (s == BossState.P3_LUCHA) {
            if (phase == 1 && clock >= PICK - SEEN || phase == 2) Jarana.line(out, phase == 1 ? from : p, at, 1.75, phase == 1 ? PICK - clock + 3 : 2, phase == 1 ? clock - PICK + SEEN : 20);
            if (phase == 3 && clock >= CLIMB - SEEN - 3) out.add(new double[]{at.x, at.z, ELBOW, CLIMB + 4 - clock, clock - CLIMB + SEEN + 3});
            if (phase == 4 && clock < 4) out.add(new double[]{at.x, at.z, ELBOW, 4 - clock, 20});
        }
        Vec3 c = him.devCentre();
        if (s == BossState.P3_PIEDRA && mask != 0 && c != null) {
            int k = (t - FIRST) / EVERY, left = FIRST + k * EVERY + HELD - t;
            for (int i = 0; i < 8; i++) for (double r : new double[]{0.1, 0.22, 0.34, 0.52, 0.64, 0.76, 0.88, 0.98}) for (double u : r < 0.3 ? new double[]{0.5} : new double[]{0.22, 0.5, 0.78}) {
                if ((mask >> i + (r > INNER ? 8 : 0) & 1) == 0) continue;
                double a = (i + u) * Math.PI / 4;
                out.add(new double[]{c.x + Math.cos(a) * r * (Coliseum.A - 1), c.z + Math.sin(a) * r * (Coliseum.B - 1), r < 0.3 ? 1.2 : 1.9, left, HELD - left});
            }
        }
        if (s == BossState.P3_MARTILLAZO) for (int d : SLAMS) if (t >= d - 17 && t <= d) out.add(new double[]{at.x, at.z, NOSE, d - t, t - d + 17});
    }

    /** ...and the whips, as a ring on its way to {@code who}: how long until the next is at their feet is all there is to know. */
    void rings(List<double[]> out, @Nullable LivingEntity who) {
        if (him.getBossState() != BossState.P3_LATIGO || who == null || whips.isEmpty() || him.stateTicks() < LIT) return;
        double d = Math.hypot(who.getX() - him.getX(), who.getZ() - him.getZ());
        if (d > LASH + 0.5 || d < 0.5) return;
        int t = him.stateTicks();
        double turn = (t < BACK ? 1 : -1) * spin, a = Math.atan2(who.getZ() - him.getZ(), who.getX() - him.getX()), best = 9, v = t < BACK - 8 ? 0.07 : t < BACK + 8 ? 0.03 : 0.086;
        for (int i = 0; i < whips.size(); i++) best = Math.min(best, Mth.positiveModulo((a - angle - Math.PI * 2 * i / whips.size()) * turn, Math.PI * 2));
        out.add(new double[]{him.getX(), him.getZ(), d - best * 10, v * 10});
    }
}
