package com.groid.papon.client.fight;

import com.groid.cine.client.Shot;
import com.groid.papon.PaponMod;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.ColiseumCrowdEntity;
import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.SalsaDancerEntity;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.boss.Song;
import com.groid.papon.boss.SpiritGiantEntity;
import com.groid.papon.client.BossRenderer;
import com.groid.papon.client.QteClient;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.groid.papon.vehicle.CaravanEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * The fight's cutscenes, filmed on the Cinematic Engine (2026-12-22, the user: "revamp them to be better": the old system moved a marker
 * once a tick, half way to where it should be, and shook it on sines). Every tick the scene is noted down ({@link Stage}); every frame the
 * state's film ({@link FightTakes}) is asked for its picture at that instant, a pure function of what was noted, and the camera is exactly
 * there. {@link com.groid.papon.client.Cinematic} owns the camera, the bars and the HUD; only touched with the engine installed.
 */
public final class FightFilm {
    private static final double VENDOR_RANGE = 40, BOSS_RANGE = 80;
    /** The takes (dev: client/dev/Retake swaps in a newly compiled book while the game runs). */
    public static Function<Stage, Film> book = FightTakes::film;
    /** Told of every picture filmed (dev). */
    @Nullable public static java.util.function.BiConsumer<Stage, Film.Frame> watch;

    private static String key = "";
    private static float clock;
    private static List<Stage> seen = new ArrayList<>();
    @Nullable private static Film film;
    @Nullable private static Take take;
    private static Pick pick = Pick.NONE;
    @Nullable private static Entity subject;

    private FightFilm() {}

    public static String key() { return key; }

    @Nullable
    public static Film film() { return film; }

    public static List<Stage> stages() { return seen; }

    /** Notes the scene down; the entity the running cutscene is about, or null when there is none. */
    @Nullable
    public static Entity tick(Minecraft mc) {
        Stage s = look(mc);
        if (s == null) {
            stop();
            return null;
        }
        boolean fresh = !s.key().equals(key) || s.t() < clock - 3;
        if (fresh) {
            key = s.key();
            seen = new ArrayList<>();
            film = book.apply(s);
        } else if (s.t() <= clock) {
            seen.remove(seen.size() - 1);               // the clock stood still (a tick the server has not told of yet)
        }
        clock = Math.max(s.t(), fresh ? s.t() : clock);
        seen.add(s);
        return film == null || film.takes.isEmpty() ? null : subject;
    }

    public static void stop() {
        key = "";
        film = null;
        take = null;
        com.groid.papon.client.NightLight.fill = 0;
        com.groid.papon.client.NightLight.clear = 0;
        seen = new ArrayList<>();
        subject = null;
    }

    /** The picture at this frame (between the last tick and the one before it, as everything else is drawn), or null. */
    @Nullable
    public static Film.Frame frame(Minecraft mc, float partial) {
        // a new state's clock settles on its second tick (the server's count comes after its name): until then the last picture stays
        if (film == null || seen.isEmpty() || seen.size() < 2 && take != null) return null;
        Stage.Reel r = Stage.Reel.of(seen);
        float t = seen.size() == 1 ? clock : Math.max(seen.get(0).t(), clock - 1 + partial);
        Film.Frame f = film.at(r, t);
        if (f == null) return null;
        if (f.take() != take) {
            take = f.take();
            com.groid.papon.client.NightLight.fill = take.lit;
            com.groid.papon.client.NightLight.clear = take.clear;
            pick = Pick.of(mc, take, r, t, film.key);
        }
        Shot s = pick.on(f.shot());
        if (!take.tags().contains("raw")) s = clearOf(mc, s);
        Film.Frame out = new Film.Frame(s, f.take(), f.focus(), f.bokeh(), f.vignette(), f.vignetteColor(), f.tint(), f.tintColor(), f.blur(), f.flash(), f.dim());
        if (watch != null) watch.accept(r.at(t), out);
        return out;
    }

    // ------------------------------------------------------------------ what is there

    private static <T extends Entity> List<T> near(Minecraft mc, Class<T> c, Vec3 at, double r) { return mc.level.getEntitiesOfClass(c, new AABB(at, at).inflate(r)); }

    @Nullable
    private static Stage look(Minecraft mc) {
        Vec3 me = mc.player.position();
        PaponBossEntity b = near(mc, PaponBossEntity.class, me, BOSS_RANGE).stream().filter(e -> e.inColiseum() || e.distanceToSqr(me) < VENDOR_RANGE * VENDOR_RANGE)
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(me))).orElse(null);
        if (b != null) {
            Stage s = boss(mc, b);
            if (s != null) {
                subject = b;
                return s;
            }
        }
        // the one with a scene on, not the nearest: another truck may stand by
        TacoVendorEntity v = near(mc, TacoVendorEntity.class, me, VENDOR_RANGE).stream().filter(e -> FightTakes.KEYS.contains("V_" + e.getVendorState().name())).min(Comparator.comparingDouble(e -> e.distanceToSqr(me))).orElse(null);
        if (v == null) return null;
        String k = "V_" + v.getVendorState().name();
        subject = v;
        Stage.Body him = new Stage.Body(-1, v.position(), v.getYRot(), v.getBbHeight());
        Vec3 face = com.groid.papon.client.VendorRenderer.facePos(v);
        return new Stage(k, v.ticksInState(), him, face, him.local(0.7, 1, 0.3), him.local(-0.7, 1, 0.3), him.up(0.4), List.of(), v.getYRot(), me, mc.player.getYRot(),
                v.position(), 20, 20, v.position().add(0, 60, 0), face, null, null, null, null, null, null, plate(mc, v.position()), "");
    }

    /** The little Papon at the window, plate out, through all of it (the truck's scenes: he is {@link Stage#dancers} 0). */
    private static List<Stage.Body> plate(Minecraft mc, Vec3 at) {
        return near(mc, com.groid.papon.entity.WanderingPaponEntity.class, at, 9).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at)))
                .map(e -> List.of(new Stage.Body(-1, e.position(), e.yBodyRot, 1.9F))).orElse(List.of());
    }

    private static int own;
    private static String ownKey = "";

    /** The clock of a scene that has none of its own (a QTE, the duel). */
    private static int since(String k) {
        own = k.equals(ownKey) ? own + 1 : 0;
        ownKey = k;
        return own;
    }

    @Nullable
    private static Stage boss(Minecraft mc, PaponBossEntity b) {
        if (mc.player.getVehicle() instanceof SpiritGiantEntity g && g.holds(mc.player) && g.act() == SpiritGiantEntity.GRAB) return grab(mc, b, g);
        BossState st = b.getBossState();
        String k;
        float t = b.ticksInState();
        if (QteClient.focus(b)) t = since(k = "X_QTE");
        else if (QteClient.duel(b)) t = since(k = "X_DUEL");
        else if (QteClient.dancing(b)) t = since(k = "X_TANGO");
        else {
            k = st.name();
            ownKey = "";
        }
        if (!FightTakes.KEYS.contains(k)) return null;
        if (st == BossState.ROAR && k.equals("ROAR") && t >= FightTakes.ROAR_LENGTH) return null;
        boolean arena = b.inColiseum();
        if (st == BossState.DEATH && (!b.isPhaseFour() || !arena) || st == BossState.P4_RAGE && !arena) return null;
        if (!arena && (st == BossState.P2_SOLO || st == BossState.P2_CUTAWAY)) return null;
        List<MariachiEntity> band = new ArrayList<>(near(mc, MariachiEntity.class, b.position(), 120));
        band.removeIf(MariachiEntity::hired);
        band.sort(Comparator.comparingInt(m -> m.getRole().ordinal()));
        MariachiEntity singer = band.isEmpty() || !band.get(0).getRole().singer() ? null : band.get(0);
        if (singer == null && (st == BossState.P2_COUNT || st == BossState.P2_SHOWTIME || st == BossState.P2_SOLO)) return null;
        if (st == BossState.P2_HYPE) {
            int left = BossState.P2_HYPE_LENGTH - (int) t;
            Song song = Song.get();
            if (singer != null && singer.songStart() != 0 && song != null) {
                long since = ((mc.level.getGameTime() & 0x7FFFFFFFL) - (singer.songStart() & 0x7FFFFFFFL)) & 0x7FFFFFFFL;
                left = (int) (song.fightStartTicks() - (since >= (1L << 30) ? 0 : since));
            }
            t = Math.max(0, BossState.P2_HYPE_LENGTH - left);
        }
        ColiseumCrowdEntity crowd = near(mc, ColiseumCrowdEntity.class, b.position(), 160).stream().findFirst().orElse(null);
        Vec3 at = b.position();
        Stage.Body him = new Stage.Body(-1, at, b.yBodyRot, b.getBbHeight());
        Vec3 face = BossRenderer.facePos(b), hr = BossRenderer.bonePos(b, "hand_r"), hl = BossRenderer.bonePos(b, "hand_l"), scar = BossRenderer.bonePos(b, "scar");
        if (st == BossState.P2_KNEEL && BossRenderer.handPos(b) != null) hl = BossRenderer.handPos(b);
        CaravanEntity car = near(mc, CaravanEntity.class, at, 26).stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(b))).orElse(null);
        Vec3 guitar = prop(mc, at, BossProp.Kind.GUITAR), ignis = prop(mc, at, BossProp.Kind.IGNIS_HEAD);
        if (ignis == null) ignis = BossRenderer.ignisHeadPos(b);
        Vec3 sa = null, sb = null, smoke = null;
        for (SkySerpentEntity e : near(mc, SkySerpentEntity.class, at, 220)) {
            if (e.kind() == 0) sa = e.path().at(e.head(1F)); else sb = e.path().at(e.head(1F));
            smoke = e.portal();
        }
        // his bones are where they were last drawn: not yet, or not since he was far off, and they are his body's best guess
        if (face == null || face.distanceTo(him.up(0.76)) > b.getBbHeight() * 1.6) face = him.up(0.76);
        List<Stage.Body> dancers = near(mc, SalsaDancerEntity.class, at, 80).stream().sorted(Comparator.comparingInt(Entity::getId)).map(d -> new Stage.Body(-1, d.position(), d.yBodyRot, d.getBbHeight())).toList();
        if (dancers.isEmpty() && !arena) dancers = plate(mc, at);
        return new Stage(k, t, him, face, hr != null ? hr : him.local(b.getBbHeight() * 0.4, b.getBbHeight() * 0.4, 0.5), hl != null ? hl : him.local(-b.getBbHeight() * 0.4, b.getBbHeight() * 0.4, 0.5),
                scar != null ? scar : him.local(0, b.getBbHeight() * 0.3, b.getBbHeight() * 0.35),
                band.stream().map(m -> new Stage.Body(m.getRole().ordinal(), m.position(), m.getYRot(), m.getBbHeight() * m.getRole().height)).toList(),
                singer != null ? singer.stageYaw() : b.yBodyRot + 180, mc.player.position(), mc.player.getYRot(),
                arena ? b.fightCenter() : crowd != null ? crowd.position() : at, crowd != null ? crowd.sizeA() : 29, crowd != null ? crowd.sizeB() : 21, b.moonPos(), b.throneSpot(),
                car == null ? null : new Stage.Body(car.isSkyline() ? 1 : 0, car.position(), car.getYRot(), 1.8F), guitar, ignis, sa, sb, smoke, dancers,
                st == BossState.P2_CUTAWAY ? b.cutaway().name() : st == BossState.P4_RAGE ? String.valueOf(b.p4StageShown()) : arena ? "arena" : "");
    }

    /** In El Gigante's fist: he is the giant here (feet where he stands, face between his eyes, handR the fist, scar where it puts you down). */
    private static Stage grab(Minecraft mc, PaponBossEntity b, SpiritGiantEntity g) {
        float t = g.actTime(0);
        Vec3 mark = g.handMark(g.grabHand()), base = g.base();
        ColiseumCrowdEntity crowd = near(mc, ColiseumCrowdEntity.class, b.position(), 160).stream().findFirst().orElse(null);
        Stage.Body him = new Stage.Body(g.grabHand(), base, Lens.yawOf(g.forward()), (float) (g.head(0).y - base.y));
        return new Stage("X_GRAB", t, him, g.eye(-1, 0).lerp(g.eye(1, 0), 0.5), g.hand(g.grabHand(), 0), g.hand(1 - g.grabHand(), 0), new Vec3(mark.x, base.y, mark.z), List.of(), 0,
                mc.player.position(), mc.player.getYRot(), crowd != null ? crowd.position() : base.add(g.forward().scale(30)), crowd != null ? crowd.sizeA() : 29, crowd != null ? crowd.sizeB() : 21,
                b.moonPos(), b.throneSpot(), null, null, null, null, null, null, List.of(), String.valueOf(Math.max(0, g.charge(0))));
    }

    @Nullable
    private static Vec3 prop(Minecraft mc, Vec3 at, BossProp.Kind k) {
        return near(mc, BossProp.class, at, 40).stream().filter(p -> p.kind() == k).findFirst().map(Entity::position).orElse(null);
    }

    // ------------------------------------------------------------------ nothing in the way

    /** How a take was moved so that its subject is seen (round it, up, nearer), chosen once as it starts and kept to its end: a camera never hops in a shot. */
    private record Pick(double turn, double lift, double near) {
        static final Pick NONE = new Pick(0, 0, 1);

        Shot on(Shot s) {
            if (this == NONE) return s;
            Vec3 rel = s.eye().subtract(s.lookAt());
            double a = Math.toRadians(turn);
            Vec3 r = new Vec3(rel.x * Math.cos(a) - rel.z * Math.sin(a), rel.y, rel.x * Math.sin(a) + rel.z * Math.cos(a)).scale(near);
            return new Shot(s.lookAt().add(r).add(0, lift, 0), s.lookAt(), s.fov(), s.roll(), s.cut(), s.free(), s.exact());
        }

        static Pick of(Minecraft mc, Take k, Stage.Reel r, float now, String key) {
            if (k.isFree() || k.isPov()) return NONE;
            // (to come: everybody where they are now, the camera on its way)
            List<Shot> on = new ArrayList<>();
            for (float u : new float[]{0.02F, 0.5F, 0.98F}) {
                Shot s = k.fn.at(r, Mth.lerp(u, k.from, k.to));
                if (s != null) on.add(s);
            }
            for (double near : new double[]{1, 0.8, 0.6}) {
                for (double lift : new double[]{0, 1.2, 2.5}) {
                    for (double turn : new double[]{0, 18, -18, 36, -36, 60, -60, 90, -90, 130, -130}) {
                        Pick p = turn == 0 && lift == 0 && near == 1 ? NONE : new Pick(turn, lift, near);
                        boolean ok = true;
                        for (Shot s : on) {
                            Shot m = p.on(s);
                            if (!clear(mc, m.lookAt(), m.eye())) { ok = false; break; }
                        }
                        if (!ok) continue;
                        if (p != NONE) PaponMod.LOG.debug("[film] {}/{} moved {} deg, up {}, x{}: something was in the way", key, k.name, turn, lift, near);
                        return p;
                    }
                }
            }
            return NONE;
        }
    }

    private static boolean clear(Minecraft mc, Vec3 from, Vec3 eye) {
        Vec3 past = eye.add(eye.subtract(from).normalize().scale(0.4));
        // the last of the way to him is his own (he may stand against a wall); null: the coliseum's player-only railing is no wall to a camera
        if (mc.level.clip(new ClipContext(from, past, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getType() != HitResult.Type.MISS) return false;
        for (CaravanEntity van : near(mc, CaravanEntity.class, from.lerp(eye, 0.5), from.distanceTo(eye) / 2 + 4)) {
            if (subject != null && van == subject.getVehicle()) continue;
            AABB box = new AABB(-CaravanEntity.HALF_WIDTH, 0, -CaravanEntity.HALF_LENGTH, CaravanEntity.HALF_WIDTH, 2.0, CaravanEntity.HALF_LENGTH).inflate(0.2);
            Vec3 a = in(van, from), b = in(van, eye);
            if (!box.contains(a) && (box.contains(b) || box.clip(a, b).isPresent())) return false;
        }
        return true;
    }

    private static Vec3 in(CaravanEntity van, Vec3 p) {
        Vec3 r = p.subtract(van.position());
        return new Vec3(r.dot(van.left()), r.y, r.dot(van.forward()));
    }

    private static boolean roomy(Minecraft mc, Vec3 eye) { return !mc.level.getBlockCollisions(null, new AABB(eye, eye).inflate(0.2)).iterator().hasNext(); }

    /** An eye in a block comes in along its aim to the first place the lens has room (the engine's CineCamera.clearOf). */
    private static Shot clearOf(Minecraft mc, Shot s) {
        if (roomy(mc, s.eye())) return s;
        Vec3 d = s.lookAt().subtract(s.eye());
        double len = d.length();
        for (double t = 0.1; t < len - 0.5; t += 0.1) {
            Vec3 p = s.eye().add(d.scale(t / len));
            if (roomy(mc, p)) return new Shot(p, s.lookAt(), s.fov(), s.roll(), s.cut(), s.free(), s.exact());
        }
        for (double up = 0.25; up <= 3; up += 0.25) if (roomy(mc, s.eye().add(0, up, 0))) return new Shot(s.eye().add(0, up, 0), s.lookAt(), s.fov(), s.roll(), s.cut(), s.free(), s.exact());
        return s;
    }

    static int singer() { return BandRole.SINGER.ordinal(); }
}
