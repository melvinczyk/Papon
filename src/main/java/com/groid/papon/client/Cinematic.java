package com.groid.papon.client;

import com.groid.papon.PaponConfig;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The cutscenes, Block Factory's Bosses style: while the taquero unmasks (EXPOSED to RAGE) and
 * while the boss makes his entrance (LEAP_OUT, CHUG, the first second and a half of ROAR), every
 * player within {@link #RANGE} watches through a scripted camera with letterbox bars, the HUD and
 * hand hidden and their movement held.
 *
 * Shots are worked out each tick from the subject's synced state and its ticks in that state, so
 * the camera follows the same clock as the animations and needs no packets. The camera is a
 * client-only marker entity made the camera entity (so the player's own body is in the shot);
 * between ticks it is interpolated like any entity. With the Cinematic Engine installed the cutscenes are its scene
 * ({@link FightScene}): its camera stands where the marker is, to the frame; the QTEs, the duel and the dance keep the marker.
 */
public final class Cinematic {
    private static final double RANGE = 48;
    /** A boss's cutscene reaches everyone in his coliseum (the sand is nearly 60 blocks end to end; the band stand is at its edge). */
    private static final double BOSS_RANGE = 80;
    /** Ticks a cutscene survives without a subject (its entity gone for a moment). */
    private static final int GRACE = 8;

    /** The Cinematic Engine is here, and has what a scene run by the client needs (1.8: CineScript.untouched, keepsMusic, skippable). */
    static final boolean ENGINE = net.minecraftforge.fml.ModList.get().getModContainerById("cinematicengine")
            .map(c -> c.getModInfo().getVersion().compareTo(new org.apache.maven.artifact.versioning.DefaultArtifactVersion("1.8.0")) >= 0).orElse(false);

    private static Marker camera;
    /** The engine's camera is the one looked through now (it stands where {@link #camera} is). */
    private static boolean filmed;
    /** The view to go back to, once the engine has put its camera away. */
    @Nullable private static CameraType lateType;
    private static boolean active;
    private static int lost;
    @Nullable private static CameraType savedType;
    private static float bars;
    private static float barsO;
    private static float fov = 70;
    private static float roll;
    private static float fovO = 70, rollO;
    /** Whoever the camera is on, for the subtitles. */
    @Nullable private static Entity subject;
    private static int lastBossState = -1;
    private static int lastQteState = -1;
    /** The boss whose eyes the camera is (the phase-two point-of-view shot), or null. */
    @Nullable private static PaponBossEntity pov;
    private static float vignette;
    private static float vignetteO;
    private static float flash;
    private static float flashO;

    private Cinematic() {}

    public static boolean isActive() {
        return active;
    }

    /** Phase three's cutscene is on screen. */
    public static boolean inPhaseThree() {
        return active && subject instanceof PaponBossEntity b && b.getBossState().phaseThree();
    }

    /**
     * Whether {@code e} is kept out of the shot: through his phase-two cutscene on the ground (kneel to
     * scream) every other mob within 10 blocks of him disappears so nothing stands between the camera and
     * him, the van included (not you in his point of view, where you are what he sees).
     */
    public static boolean hidden(Entity e) {
        // (the ones who are out of it are heads in the air)
        if ((active || OutView.on()) && e instanceof net.minecraft.world.entity.player.Player p && p.isSpectator() && p != Minecraft.getInstance().player) return true;
        if (atTruck()) return !inTruckShot(e);
        if (!active || !(subject instanceof PaponBossEntity b) || e == b || !b.getBossState().silent()) return false;
        if (e instanceof net.minecraft.world.entity.player.Player && povActive()) return false;
        return e.distanceToSqr(b) <= 10 * 10;
    }

    public static float bars(float partial) {
        return Mth.lerp(partial, barsO, bars);
    }

    public static float fov() {
        return fov;
    }

    /** The other way about from a shot's: the simulator every one of them was approved in turns the camera, the game the picture (2026-12-25: every tilt was mirrored in the game). */
    public static float roll() {
        return -roll;
    }

    /** The lens and the tilt between ticks, for the engine's camera. */
    static float fov(float partial) { return Mth.lerp(partial, fovO, fov); }

    static float roll(float partial) { return -Mth.lerp(partial, rollO, roll); }

    @Nullable
    static Marker marker() { return camera; }

    /** The engine's camera is looked through: it sets the lens and the tilt itself. */
    public static boolean filmed() { return filmed; }

    /** For the engine's scene overlay (/groid scene debug). */
    static String shotName() {
        return subject instanceof PaponBossEntity b ? b.getBossState() + " " + b.ticksInState() : "";
    }

    /** True while the camera looks out of this boss's eyes (he is not drawn; the player is). */
    public static boolean isPovOf(Entity e) {
        return active && pov != null && pov == e;
    }

    /** The QTE shot: over the held player's shoulder onto his face (the player stays in shot). */
    private static boolean qte;

    public static boolean qteActive() {
        return active && (qte || duelShot);
    }

    /** The guitar duel's shot: over the challenger's shoulder at him shredding; no letterbox over the fretboard. */
    private static boolean duelShot, duelWas, danceWas;

    public static boolean povActive() {
        return active && pov != null;
    }

    /** The red, pulsing edge of the point-of-view shot, 0..1. */
    public static float vignette(float partial) {
        return Mth.lerp(partial, vignetteO, vignette);
    }

    /** The white-out over the jump into the potato dome, 0..1. */
    public static float flash(float partial) {
        return Mth.lerp(partial, flashO, flash);
    }

    /** Whether what {@code e} says is in the bottom bar, and not in a bubble over its head: his, the little one's and his band's, in every cutscene. */
    public static boolean isSubject(Entity e) {
        return active && (subject == e || e instanceof com.groid.papon.entity.WanderingPaponEntity || e instanceof com.groid.papon.boss.MariachiEntity m && !m.hired());
    }

    private static Entity spoke;

    /** Whoever is speaking in the cutscene, or null: him before anybody, then the little one, the Maestro, and of the rest of the band whoever began. */
    public static Entity speaker() {
        if (!active || subject == null || !subject.isAlive()) return spoke = null;
        if (talks(subject)) return spoke = subject;
        var near = subject.level().getEntities(subject, subject.getBoundingBox().inflate(48), e -> isSubject(e) && talks(e));
        for (Entity e : near) if (e instanceof com.groid.papon.entity.WanderingPaponEntity && e.distanceToSqr(subject) < 12 * 12) return spoke = e;
        near.removeIf(e -> !(e instanceof com.groid.papon.boss.MariachiEntity));
        for (Entity e : near) if (((com.groid.papon.boss.MariachiEntity) e).getRole().singer()) return spoke = e;
        return near.contains(spoke) ? spoke : (spoke = near.isEmpty() ? null : near.get(0));
    }

    private static boolean talks(Entity e) { return e instanceof com.groid.papon.entity.Speech.Speaker s && !s.getSpeech().isEmpty(); }

    private static double smooth(double k) {
        return k * k * (3 - 2 * k);
    }

    /** A camera position for a tick; {@code free}: placed in the open on purpose (a wide shot of the stands), not to be moved off walls. */
    private record Shot(Vec3 eye, Vec3 lookAt, float fov, float roll, boolean cut, boolean free) {
        Shot(Vec3 eye, Vec3 lookAt, float fov, float roll, boolean cut) { this(eye, lookAt, fov, roll, cut, false); }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        barsO = bars;
        vignetteO = vignette;
        flashO = flash;
        fovO = fov;
        rollO = roll;
        pov = null;
        if (mc.level == null || mc.player == null || !PaponConfig.CINEMATICS.get()) {
            if (active) stop(mc);
            bars = Math.max(0, bars - 0.1F);
            return;
        }
        blurWant = 0;
        // (dead or alive: a scene is for everybody who is there)
        Shot shot = !(ENGINE && FightScene.taken()) ? findShot(mc) : null;
        if (shot != null) {
            lost = 0;
            if (!active) start(mc, shot);
            moveCamera(shot);
            carry(mc);
            // the game's own music never plays under a cutscene (SoundMix keeps any other from starting)
            mc.getMusicManager().stopPlaying();
        } else if (active && ++lost > GRACE) {
            stop(mc);
        } else if (active) {
            hold();
        }
        bars = Mth.clamp(bars + (active && !duelShot ? 0.12F : -0.15F), 0, 1);
        if (!active) pov = null;
        vignette = Mth.clamp(vignette + (pov != null ? 0.1F : -0.1F), 0, 1);
        if (flashTarget < 0) flash = Math.max(0, flash - 0.08F);
        else flash = flashTarget;
        flashTarget = -1;
        if (!active) blurWant = 0;
        blurNow += (blurWant - blurNow) * (blurWant > blurNow ? 0.5F : 0.25F);
        if (blurNow < 0.2F && blurWant == 0) blurNow = 0;
        BlurFx.set(blurNow);
    }

    private static float flashTarget = -1;
    /** The blur a shot wants this tick (his swimming vision), and what is on screen (eased). */
    private static float blurWant, blurNow;

    @Nullable
    private static Shot findShot(Minecraft mc) {
        audience = null;
        Vec3 me = mc.player.position();
        PaponBossEntity boss = mc.level.getEntitiesOfClass(PaponBossEntity.class, new AABB(me, me).inflate(BOSS_RANGE),
                        b -> b.inColiseum() || b.distanceToSqr(me) < RANGE * RANGE).stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(me))).orElse(null);
        if (OutView.him() != null) boss = OutView.him();
        if (boss != null) {
            Shot s = bossShot(boss);
            if (s != null) {
                subject = boss;
                return pov != null ? s : unblock(mc, s, boss);
            }
        }
        truckShot = 0;
        return null;
    }

    /** The state the current fallback angle was picked in, and which one it was (see {@link #unblock}). */
    private static int unblockState = -1;
    private static int unblockPick;

    /**
     * A scene on its own clock in the bowl: every shot of it was seen and judged where it stands, and what is about him is drawn by the scene. Never moved
     * (2026-12-24: the van's entity, not to be seen, was "in the way" of four shots of scene 4, and he was filmed from the side with a wing over him).
     */
    private static boolean exact(PaponBossEntity b) {
        BossState s = b.getBossState();
        return b.inColiseum() && (com.groid.papon.boss.WakeScene.on(s) || com.groid.papon.boss.AuraScene.on(s) || com.groid.papon.boss.GodScene.on(s)
                || com.groid.papon.boss.TaleScene.on(s) || com.groid.papon.boss.GuardianScene.on(s) || com.groid.papon.boss.DeathScene.on(s));
    }

    /**
     * Keeps the subject in view: if a wall, a tree or the van stands between the camera and him, the
     * same shot from the other side of him, then craned up, then craned up on the other side, then
     * high above; only if all of those are blocked does the camera come in to just short of whatever
     * is in the way (never closer than 2.5 blocks). The pick sticks for the rest of the state, so the
     * camera does not hop between angles.
     */
    private static Shot unblock(Minecraft mc, Shot s, PaponBossEntity subject) {
        if (s.free() || exact(subject)) return s;
        int state = subject.getBossState().ordinal();
        if (unblockState != state || s.cut()) {
            // a new shot: look again from its own angle
            unblockState = state;
            unblockPick = 0;
        }
        Vec3 f = Vec3.directionFromRotation(0, subject.getYRot());
        Vec3 right = new Vec3(-f.z, 0, f.x);
        double side = s.eye().subtract(subject.position()).dot(right);
        Vec3 mirrored = s.eye().subtract(right.scale(2 * side));
        Vec3[] options = {s.eye(), mirrored, s.eye().add(0, 3, 0), mirrored.add(0, 3, 0), s.eye().add(0, 6, 0)};
        for (int i = unblockPick; i < options.length; i++) {
            if (clearWithMargin(mc, s.lookAt(), options[i], subject)) {
                boolean changed = i != unblockPick;
                unblockPick = i;
                return i == 0 ? s : new Shot(options[i], s.lookAt(), s.fov(), s.roll(), s.cut() || changed);
            }
        }
        // round the subject at the same distance and height, a twelfth of a turn at a time, then nearer
        Vec3 rel = s.eye().subtract(s.lookAt());
        for (double scale : new double[]{1.0, 0.75, 0.55}) {
            for (int k = 1; k < 12; k++) {
                double a = Math.toRadians(30 * ((k + 1) / 2) * (k % 2 == 0 ? -1 : 1));
                Vec3 r = new Vec3(rel.x * Math.cos(a) - rel.z * Math.sin(a), rel.y, rel.x * Math.sin(a) + rel.z * Math.cos(a)).scale(scale);
                Vec3 eye = s.lookAt().add(r);
                if (clearWithMargin(mc, s.lookAt(), eye, subject)) return new Shot(eye, s.lookAt(), s.fov(), s.roll(), s.cut());
            }
        }
        // nothing clear: just in front of whatever is in the way (never inside it), however close that is
        Vec3 eye = options[0];
        Vec3 hit = firstHit(mc, s.lookAt(), eye, subject);
        Vec3 back = eye.subtract(s.lookAt()).normalize();
        Vec3 in = hit.subtract(back.scale(0.5));
        if (in.distanceTo(s.lookAt()) < 0.8) in = s.lookAt().add(back.scale(0.8));
        return new Shot(in, s.lookAt(), s.fov(), s.roll(), s.cut());
    }

    /** Clear from the subject to the eye, and half a block past it (the near plane must not dip into a wall). */
    private static boolean clearWithMargin(Minecraft mc, Vec3 from, Vec3 eye, Entity subject) {
        Vec3 past = eye.add(eye.subtract(from).normalize().scale(0.5));
        return clear(mc, from, past, subject);
    }

    private static Vec3 toVan(com.groid.papon.vehicle.CaravanEntity van, Vec3 p) {
        Vec3 r = p.subtract(van.position());
        return new Vec3(r.dot(van.left()), r.y, r.dot(van.forward()));
    }

    private static boolean clear(Minecraft mc, Vec3 from, Vec3 to, Entity subject) {
        return firstHit(mc, from, to, subject) == to;
    }

    /** The first block or van between the two points (from the subject outward), or {@code to} if none. */
    private static Vec3 firstHit(Minecraft mc, Vec3 from, Vec3 to, Entity subject) {
        Vec3 best = to;
        double bestD = from.distanceToSqr(to);
        var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, null));       // null: the coliseum's player-only railing is no wall to a camera
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && from.distanceToSqr(hit.getLocation()) < bestD) {
            best = hit.getLocation();
            bestD = from.distanceToSqr(best);
        }
        for (var van : mc.level.getEntitiesOfClass(com.groid.papon.vehicle.CaravanEntity.class, new AABB(from, to).inflate(4))) {
            if (van == subject.getVehicle()) continue;
            // the van's real footprint: its box in van space (x left, z forward), the segment taken there
            Vec3 lf = toVan(van, from);
            Vec3 lt = toVan(van, to);
            AABB box = new AABB(-com.groid.papon.vehicle.CaravanEntity.HALF_WIDTH, 0, -com.groid.papon.vehicle.CaravanEntity.HALF_LENGTH,
                    com.groid.papon.vehicle.CaravanEntity.HALF_WIDTH, 2.1, com.groid.papon.vehicle.CaravanEntity.HALF_LENGTH);
            if (box.contains(lf)) continue;
            var at = box.clip(lf, lt);
            if (at.isEmpty()) continue;
            double k = at.get().distanceTo(lf) / Math.max(1e-6, lt.distanceTo(lf));
            Vec3 world = from.lerp(to, k);
            if (from.distanceToSqr(world) < bestD) {
                best = world;
                bestD = from.distanceToSqr(best);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ the shots

    /** Where he cooked (the truck's scene is laid out about it; he leaves it in LEAP_OUT), and which way he looked out. */
    @Nullable private static Vec3 cook, cookOut;
    /** The storyboard panel on screen (tools/fight_board.py truck), 0 outside the scene at the truck. */
    private static int truckShot;
    private static final String[] TRUCK_CUTS = {"offer", "pass", "over", "stop", "lean", "turn", "line", "eyes", "fraud", "rip", "counter", "tilt", "frozen", "down", "up"};
    private static final int[] TRUCK_PANELS = {1, 18, 17, 2, 3, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};

    /** The tequila's shots (BossState.CHUG), the same way: panels 21 on. */
    private static final String[] TEQUILA_CUTS = {"offer", "you", "eyes", "wide", "bottle", "through", "empty", "dizzy", "wrong", "look"};

    /**
     * The tequila, on the truck's own set: he came down at 1.2 0 5.6 and turned round to you at 1.2 0 2.4 (yourMark). Low while he is a host, a stand-off
     * eye to eye, round him from below while it goes down, down the bottle itself, then out of his own eyes and over your shoulder.
     */
    private static Shot tequilaShot(PaponBossEntity b, int t) {
        lay(b);
        if (cook == null) {
            cookOut = Vec3.directionFromRotation(0, b.getYRot()).scale(-1);
            cook = b.position().subtract(cookOut.scale(8.2)).subtract(cookOut.z * 1.2, -1, -cookOut.x * 1.2);
        }
        int i = 0, from = 0, to = VoiceLines.beat("tequila.end", BossState.CHUG.duration);
        while (i < TEQUILA_CUTS.length && t >= VoiceLines.beat("tequila." + TEQUILA_CUTS[i], Integer.MAX_VALUE)) from = VoiceLines.beat("tequila." + TEQUILA_CUTS[i++], 0);
        if (i < TEQUILA_CUTS.length) to = VoiceLines.beat("tequila." + TEQUILA_CUTS[i], to);
        int was = truckShot;
        truckShot = 21 + i;
        double k = Mth.clamp((t - from) / (double) Math.max(1, to - from), 0, 1);
        boolean cut = truckShot != was;
        return switch (truckShot) {
            case 21 -> push(set(0.35, 0.5, 1.9), set(0.9, 1.25, 5.2), 50, -3, 0.10 * smooth(k), cut);
            case 22 -> push(set(13.2, 0.8, 3.3), set(1.2, 1.12, 3.9), 38, 0, 0.06 * smooth(k), cut);
            case 23 -> push(set(1.75, 1.6, 4.35), set(1.05, 1.36, 2.4), 48, 0, 0.10 * smooth(k), cut);
            case 24 -> push(set(1.15, 1.62, 3.45), set(1.2, 1.6, 4.7), 40, 0, 0.12 * k, cut);
            case 25 -> push(set(0.55, 0.7, 2.1), set(1.17, 1.5, 5.0), 56, 4, 0.10 * smooth(k), cut);
            case 26 -> {
                // round him from below, the sky behind him, as it goes down
                double a = Math.toRadians(-62 + 44 * smooth(k)), r = 4.4 - 0.5 * k;
                yield new Shot(set(1.2 + r * Math.sin(a), 0.35, 5.6 - r * Math.cos(a)), set(0.7, 1.75, 5.4), 53, 0, cut, true);
            }
            case 27 -> push(set(1.0, 3.9, 3.4), set(1.2, 1.95, 5.2), 54, (float) (5 * k), 0.10 * k, cut);
            case 28 -> push(set(-1.2, 1.2, 1.2), set(0.95, 1.4, 5.0), 52, 0, 0.06 * k, cut);
            case 29 -> {
                blurWant = 1;
                yield new Shot(set(1.2 + 0.12 * Math.sin(t * 0.13), 1.75, 5.35), set(1.2 + 0.5 * Math.sin(t * 0.11), 1.15 + 0.12 * Math.sin(t * 0.17), 2.4), 58 + 4 * Mth.sin(t * 0.2F), 9 * Mth.sin(t * 0.12F), cut, true);
            }
            case 30 -> push(set(3.1, 1.85, -0.2), set(1.7, 1.3, 5.0), 48, 0, 0.10 * smooth(k), cut);
            default -> push(set(2.35, 1.15, 2.95), set(1.4, 1.5, 4.9), 54, 0, 0.10 * smooth(k), cut);
        };
    }

    /** How far off its mark each of the three of you swims in his eyes (blocks of the set), nothing in any other shot. */
    static Vec3[] doubles(float partial) {
        if (truckShot != 29 || cook == null || subject == null) return new Vec3[0];
        double t = (subject instanceof PaponBossEntity b ? b.ticksInState() : 0) + partial, w = 1.15 + 0.45 * Math.sin(t * 0.14);
        Vec3 o = set(0, 0, 0);
        return new Vec3[]{set(-w, 0.05 * Math.sin(t * 0.21), 0.3 * Math.sin(t * 0.1)).subtract(o), set(w * 0.9, 0.05 * Math.cos(t * 0.19), 0.35 * Math.cos(t * 0.12)).subtract(o)};
    }

    /** How the ground a scene's {@link #you} is laid out on is turned: the truck stands as it stands. */
    static float turned() { return atShop() && cookOut != null ? (float) (Mth.atan2(cookOut.z, cookOut.x) * Mth.RAD_TO_DEG) - 90F : 0; }

    /** How your body on the mark is turned: {body yaw, head yaw, pitch}, or null to leave it as you stand. */
    @Nullable
    static float[] yourTurn() {
        if (atTruck() && truckShot > 40) {
            Vec3 d = com.groid.papon.boss.AuraScene.HIM.subtract(com.groid.papon.boss.AuraScene.YOU);
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            return new float[]{yaw, yaw, 0};
        }
        if (!atTruck() || cookOut == null) return null;
        float out = (float) (Mth.atan2(cookOut.z, cookOut.x) * Mth.RAD_TO_DEG) - 90F;
        if (truckShot < 21) return new float[]{out + 180, out + 180, 0};
        int t = subject instanceof PaponBossEntity b ? b.ticksInState() : 0;
        float[] h = tequilaHead(t);
        return new float[]{out, out + h[0], h[1]};
    }

    /** Your head through the tequila: at your glass and up at him; at whoever he is telling off, and back. {yaw off him, pitch}. */
    public static float[] tequilaHead(int t) {
        int you = VoiceLines.beat("tequila.you", 86), lives = VoiceLines.beat("tequila.lives", 430), look = VoiceLines.beat("tequila.look", 490);
        if (t < VoiceLines.beat("tequila.hold", 60) + 8) return new float[]{0, 0};
        if (t < you + 20) return new float[]{0, 28 * smoothF((t - VoiceLines.beat("tequila.hold", 60) - 8) / 8F)};
        if (t < you + 60) return new float[]{0, 28 * (1 - smoothF((t - you - 20) / 6F))};
        if (t > lives + 20 && t < look) return new float[]{-55 * smoothF((t - lives - 20) / 8F), 4};
        return new float[]{t >= look ? -55 * (1 - smoothF((t - look) / 8F)) : 0, 0};
    }

    /** The truck's set where the server has it (PaponBossEntity.laidOut), whenever you came to it. */
    private static void lay(PaponBossEntity b) {
        Vec3[] at = b.laidOut();
        if (at == null) return;
        cook = at[0];
        cookOut = at[1];
    }

    private static float smoothF(float x) { return (float) smooth(Mth.clamp(x, 0, 1)); }

    /** Block coordinates of the truck's set: {@code z} out from the window along the line, {@code x} to its left looking out, {@code y} up. */
    private static Vec3 set(double x, double y, double z) {
        return cook.add(cookOut.scale(z + 2.6)).add(cookOut.z * x, y - 1, -cookOut.x * x);
    }

    /**
     * The unmasking at the truck, as approved on the storyboard: every panel its own shot, held, with a slow push at most (one crash zoom, on
     * "...FRAUD!!!"). Placed by hand on the truck's own set, so nothing moves them off a wall.
     */
    private static Shot truckShot(PaponBossEntity b, int t) {
        cook = b.position();
        cookOut = Vec3.directionFromRotation(0, b.getYRot());
        int i = 0, from = 0, to = VoiceLines.beat("truck.end", BossState.TRUCK.duration);
        while (i < TRUCK_CUTS.length && t >= VoiceLines.beat("truck." + TRUCK_CUTS[i], Integer.MAX_VALUE)) from = VoiceLines.beat("truck." + TRUCK_CUTS[i++], 0);
        if (i < TRUCK_CUTS.length) to = VoiceLines.beat("truck." + TRUCK_CUTS[i], to);
        int was = truckShot;
        truckShot = TRUCK_PANELS[i];
        double k = Mth.clamp((t - from) / (double) Math.max(1, to - from), 0, 1);
        boolean cut = truckShot != was;
        return switch (truckShot) {
            case 1 -> push(set(6.5, 2.6, 8.5), set(0, 2.2, -1), 48, 0, 0.10 * k, cut);
            // side on, at his height: he finds it, holds it up, sends it over
            case 18 -> push(set(2.5, 1.5, -0.3), set(0, 1.08, 0.42), 50, 0, 0.07 * smooth(k), cut);
            // the coupon, up over the counter between the two of them
            case 17 -> push(set(3.9, 1.9, 1.5), set(0.1, 1.95, -0.7), 46, 0, 0.08 * smooth(k), cut);
            // over the little one's hat: he reads it where it hangs
            case 2 -> push(set(1.8, 2.3, 3.7), set(0.75, 2.25, -1.5), 46, 0, 0.06 * k, cut);
            // 3 and 4, all but straight on, one long push: half the smile goes, then the other half
            case 3 -> push(set(-0.95, 2.6, 2.1), set(-0.4, 2.45, -1.5), 40, 0, 0.14 * smooth(k), cut);
            case 5 -> push(set(3.0, 1.5, 3.3), set(0.2, 1.75, -0.2), 48, 0, 0.06 * k, cut);
            case 6 -> push(set(5.0, 1.5, 2.9), set(0.3, 1.05, 1.2), 44, 0, 0.05 * k, cut);
            case 7 -> push(set(1.75, 3.0, -4.0), set(0.35, 1.5, 2.0), 50, 0, 0.04 * k, cut);
            case 8 -> push(set(0, 2.75, 0.1), set(0, 2.72, -1.4), 32, 0, 0.05 * k, cut);
            case 9 -> {
                // the crash zoom, on the word: three ticks from the lane into his mouth
                double z = Math.min(1, (t - from) / 3.0);
                yield push(set(0.15, 2.3, 3.4).lerp(set(0.15, 2.3, 0.7), z), set(0, 2.42, -1.4), 58, 6, 0, cut);
            }
            case 10 -> push(set(-1.9, 1.7, 3.1), set(0.35, 2.45, -1.5), 56, -4, 0.04 * k, cut);
            case 11 -> push(set(0.6, 0.9, 3.9), set(-0.8, 2.6, -0.7), 56, 0, 0.05 * k, cut);
            case 12 -> push(set(0.35, 2.0, -0.4), set(0.1, 0.8, 2.6), 50, 0, 0.05 * k, cut);
            // 11 again, from where it stopped, and nothing moves but his eyes
            case 13 -> push(set(0.6, 0.9, 3.9), set(-0.8, 2.6, -0.7), 56, 0, 0.05, cut);
            case 14 -> push(set(-1.6, 2.8, 2.9), set(-0.4, 2.95, -0.4), 44, 0, 0.06 * k, cut);
            default -> push(set(1.6, 1.7, 4.8), set(0.95, 2.95, -0.5), 54, 0, 0.05 * k, cut);
        };
    }

    /** {@code eye} on {@code aim}, {@code in} of the way toward it. */
    private static Shot push(Vec3 eye, Vec3 aim, float fov, float roll, double in, boolean cut) { return new Shot(eye.lerp(aim, in), aim, fov, roll, cut, true); }

    /** The truck's scene is on: its lines are in the bottom bar, and only its cast is in shot. */
    static boolean atTruck() { return active && truckShot > 0; }

    /** Who is in the picture at the truck: him (not from over his own shoulder), the little one and you where the storyboard has you. */
    private static boolean inTruckShot(Entity e) {
        if (atShop()) return openCast(e);
        if (atEnd()) return e instanceof PaponBossEntity || e instanceof com.groid.papon.boss.MariachiEntity || e instanceof com.groid.papon.boss.ColiseumCrowdEntity || e == Minecraft.getInstance().player && you() != null;
        if (truckShot >= 40) {
            // his van waits out of sight until it is driven in (parked on the sand it stood there in the dark all through his song)
            // (and wherever the fight left his car it is in none of scenes 5 and 6: its purple lay on the floor in the dark)
            if (e instanceof com.groid.papon.vehicle.CaravanEntity && subject instanceof PaponBossEntity b) {
                BossState s = b.getBossState();
                if (com.groid.papon.boss.TaleScene.on(s) || com.groid.papon.boss.GuardianScene.on(s) || com.groid.papon.boss.GodScene.on(s) && com.groid.papon.boss.GodScene.car(s, b.ticksInState()) == null) return false;
            }
            // the aura scene is his: nobody in it but him and the band (the user: not the player, from here to the death scene)
            // (and the muchachas, in scene 6: left off this list they were there, with their shadows, and never drawn; the simulator does not ask it)
            // (2026-12-28, the user again: "hes talking to no one". You are, where there is room for you: boss/Audience)
            if (e instanceof net.minecraft.world.entity.player.Player) return e == Minecraft.getInstance().player && audience != null;
            return e instanceof PaponBossEntity || e instanceof com.groid.papon.boss.MariachiEntity || e instanceof com.groid.papon.boss.SalsaDancerEntity || truckShot >= 80 && e instanceof com.groid.papon.vehicle.CaravanEntity || !(e instanceof net.minecraft.world.entity.LivingEntity);
        }
        if (e instanceof PaponBossEntity) return truckShot != 12 && truckShot != 29;
        if (e instanceof com.groid.papon.entity.WanderingPaponEntity) return truckShot <= 2 || truckShot == 17 || truckShot == 18 || truckShot >= 5 && truckShot <= 7 || truckShot == 12 || truckShot == 16 || truckShot == 22 || truckShot == 23 || truckShot >= 29;
        // everyone watching sees themselves on the one mark in line, and nobody else (yourMark)
        if (e instanceof net.minecraft.world.entity.player.Player) return e == Minecraft.getInstance().player && (truckShot == 1 || truckShot == 6 || truckShot == 7 || truckShot == 12 || truckShot == 16 || truckShot == 22 || truckShot == 23 || truckShot == 29 || truckShot == 30);
        return e instanceof com.groid.papon.vehicle.CaravanEntity || !(e instanceof net.minecraft.world.entity.LivingEntity);
    }

    /** Where your body is drawn at the truck, however many of you there are and wherever you really stand; null anywhere else. */
    /** Where you are and how you hold yourself in the last scene, if you can be seen in it now (client/EndPose draws it). */
    @Nullable
    public static DeathScene.You you() {
        if (audience != null) return audience;
        if (!atEnd() && !atShop() || !(subject instanceof PaponBossEntity b)) return null;
        float t = b.ticksInState() + Minecraft.getInstance().getPartialTick();
        if (atShop()) return com.groid.papon.boss.ShopScene.you(t);
        return DeathScene.you(b.getBossState(), t);
    }

    static boolean warrior() { return atEnd() && subject instanceof PaponBossEntity b && DeathScene.warrior(b.getBossState(), b.ticksInState()); }

    @Nullable
    static Vec3 yourMark() { DeathScene.You y = you(); return y != null ? atShop() ? set(y.at().x, y.at().y, y.at().z) : bowl.add(y.at()) : atTruck() && truckShot > 40 ? bowl.add(com.groid.papon.boss.AuraScene.YOU) : atTruck() && cook != null ? truckShot < 21 ? set(0.8, 0, 3.4) : set(1.2, 0, 2.4) : null; }

    /** Your own body is in shot (it stands in the way of the camera otherwise). */
    private static float white = -1;

    /** The coliseum's blocks round {@code bowl} are drawn, not only sent (always, without a game). */
    private static boolean standsDrawn(Vec3 bowl) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.levelRenderer == null) return true;
        asking = true;
        try {
        for (int i = 0; i < 12; i++) {
            Vec3 p = bowl.add(way(i * 30, i % 2 == 0 ? 25 : 32)).add(0, i % 2 == 0 ? 6 : 13, 0);
            if (!mc.levelRenderer.isChunkCompiled(net.minecraft.core.BlockPos.containing(p))) return false;
        }
        return true;
        } finally {
            asking = false;
        }
    }

    /** {@link #standsDrawn} wants to know what is really built. */
    private static boolean asking;

    /** Everybody is drawn, whether or not the ground they stand on is (mixin/LevelRendererMixin). */
    public static boolean drawsAll() { return active && !asking; }

    /** Where the built ground is kept round while he has the camera: you. */
    public static double keptX(double x) { return active && Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getX() : x; }

    public static double keptZ(double z) { return active && Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getZ() : z; }

    /** How far out from the middle the stands go. */
    private static final double HOUSE = 54;

    /**
     * A shot of the whole bowl from outside it, brought in until all of it is within what this player's game draws, and as much wider: at a render distance of 8 half the house was missing from
     * it (2026-12-28). From 12 on it is as it was made.
     */
    private static Shot within(PaponBossEntity b, @Nullable Shot shot) {
        Minecraft mc = Minecraft.getInstance();
        if (shot == null || mc == null || mc.options == null || bowl == null || !b.inColiseum()) return shot;
        Vec3 eye = shot.eye.subtract(bowl), aim = shot.lookAt.subtract(bowl);
        double far = Math.max(Math.hypot(eye.x, eye.z), eye.y), reach = mc.options.getEffectiveRenderDistance() * 16 - HOUSE;
        if (far <= reach || Math.hypot(aim.x, aim.z) > HOUSE + 10) return shot;
        double k = reach / far;
        return new Shot(shot.lookAt.add(eye.subtract(aim).scale(k)), shot.lookAt, (float) Math.min(98, 2 * Math.toDegrees(Math.atan(Math.tan(Math.toRadians(shot.fov / 2)) / k))), shot.roll, shot.cut, shot.free);
    }

    /** His own eyes, over his own blood (P2_KNEEL): the red at the edge of them is all the way up. */
    static boolean bleeding() { return povActive() && (pov.getBossState() == BossState.P2_KNEEL || pov.getBossState().theEnd()); }

    static boolean showsYou() { return you() != null || povActive() || atTruck() && inTruckShot(Minecraft.getInstance().player); }

    /** You, on your mark in the shot that is on, if it has you in it (boss/Audience); and what the last cut decided about that. */
    @Nullable private static DeathScene.You audience;
    private static int seatedFor = -1;
    private static boolean seated;

    @Nullable
    private static Shot bossShot(PaponBossEntity b) {
        Shot shot = within(b, picture(b));
        audience = null;
        BossState s = b.getBossState();
        if (shot == null || qte || duelShot || !com.groid.papon.boss.Audience.on(s, truckShot)) { seatedFor = -1; return shot; }
        // (the knockdown is wherever the fight was, laid out from him; the rest from the middle of the sand)
        boolean knocked = s == BossState.P3_KNOCKBACK, field = knocked || com.groid.papon.boss.SaltScene.on(s);
        if (knocked && b.ticksInState() < VoiceLines.beat("knock.up", 130)) { seatedFor = -1; return shot; }
        if (field) bowl = b.position();
        Vec3 m = com.groid.papon.boss.Audience.MARK, f = field ? Vec3.directionFromRotation(0, knocked ? b.yBodyRot : b.getYRot()) : new Vec3(0, 0, 1), at = new Vec3(f.z * m.x + f.x * m.z, 0, f.z * m.z - f.x * m.x);
        Vec3 him = b.position().subtract(bowl), face = him.add(0, b.getBbHeight() * 0.68, 0);
        if (seatedFor != truckShot) {
            seatedFor = truckShot;
            seated = com.groid.papon.boss.Audience.room(shot.eye.subtract(bowl), at, him, face, pov == b);
        }
        // (never with the lens inside you: a shot that goes by you has you in it once it is past)
        Vec3 lens = shot.eye.subtract(bowl).subtract(at);
        if (seated && Math.hypot(lens.x, lens.z) > (field ? 2.2 : 1.1)) audience = com.groid.papon.boss.Audience.stand(at, him, face, b.ticksInState());
        return shot;
    }

    @Nullable
    private static Shot picture(PaponBossEntity b) {
        BossState s = b.getBossState();
        int t = b.ticksInState();
        if (s.ordinal() != lastBossState) {
            lastBossState = s.ordinal();
        }
        Vec3 f = Vec3.directionFromRotation(0, b.getYRot());
        Vec3 right = new Vec3(-f.z, 0, f.x);
        Vec3 body = b.position().add(0, 1.3, 0);
        if (s == BossState.TRUCK) return truckShot(b, t);
        if (s == BossState.REMATCH) {
            // nobody left: from the ground at his feet, where they all are
            double h = b.getBbHeight();
            boolean first = truckShot != -1;
            truckShot = -1;
            return new Shot(b.position().add(f.scale(h * (1.75 - 0.25 * smooth(Mth.clamp(t / 60.0, 0, 1))))).add(right.scale(h * 0.45)).add(0, h * 0.22, 0), b.position().add(0, h * 0.62, 0), 52, 4, first);
        }
        if (s == BossState.WEAK) {
            // his hand, the light going by you; then all smirk, closer and closer
            double h = b.getBbHeight();
            int which = t < 18 ? -2 : -3;
            boolean first = truckShot != which;
            truckShot = which;
            // (no farther off than this: the truck is behind you, and a camera in its wall was pushed up on its roof, 2026-12-27)
            if (which == -2) return new Shot(b.position().add(f.scale(h * 1.7)).add(right.scale(h * 0.6)).add(0, h * 0.3, 0), b.position().add(0, h * 0.5, 0), 66, -3, first);
            double k = smooth(Mth.clamp((t - 18) / 70.0, 0, 1));
            return new Shot(b.position().add(f.scale(h * (2.1 - 0.4 * k))).add(right.scale(-h * 0.45)).add(0, h * 0.42, 0), b.position().add(0, h * 0.44, 0), 48, 3, first);
        }
        if (s != BossState.LEAP_OUT && s != BossState.CHUG && (s != BossState.ROAR || t >= 30)) truckShot = 0;
        qte = false;
        Shot grab = giantGrabShot();
        if (grab != null) {
            qte = true;             // you are in shot, in its fist
            return grab;
        }
        if (QteClient.focus(b)) {
            // in slow motion, over your shoulder, his face filling the frame; pushing in as it goes on
            qte = true;
            float k = b.isRisen() ? 1.75F / 1.5F : 1F;
            // from off his shoulder, three-quarters on: his face and you in his fist both in frame, clear of your head
            Vec3 face = b.position().add(f.scale(0.5 * k)).add(0, 1.9 * k, 0);
            Vec3 eye = b.position().add(f.scale(4.2 * k)).add(right.scale(-3.4 * k)).add(0, 2.8 * k, 0);
            float push = Math.min(1F, t / 80F);
            eye = eye.lerp(face, 0.2 * push);
            boolean cut = s.ordinal() != lastQteState;
            lastQteState = s.ordinal();
            // (it feels what lands: in on a good one, knocked askew by one that gets through)
            QteGame game = QteClient.game(b);
            float hit = game == null ? 0 : game.kick, hurt = game == null ? 0 : game.hurt;
            return new Shot(eye, face, 46F - 10F * push - 4F * hit * hit, 5F * hurt * Mth.sin(t * 2.3F), cut);
        }
        lastQteState = -1;
        duelShot = false;
        if (QteClient.duel(b) && Minecraft.getInstance().player != null) {
            // the duel: low over your shoulder, him shredding in front of you, the camera drifting slowly from side to side
            duelShot = true;
            boolean cut = !duelWas;
            duelWas = true;
            var me = Minecraft.getInstance().player;
            Vec3 toHim = b.position().subtract(me.position()).multiply(1, 0, 1);
            toHim = toHim.lengthSqr() < 1e-4 ? f.scale(-1) : toHim.normalize();
            Vec3 side = new Vec3(-toHim.z, 0, toHim.x);
            double drift = Math.sin(b.tickCount * 0.025) * 1.4;
            Vec3 eye = me.position().subtract(toHim.scale(3.2)).add(side.scale(1.5 + drift)).add(0, 2.1, 0);
            return new Shot(eye, b.position().add(0, b.getBbHeight() * 0.55, 0), 64, 0, cut);
        }
        duelWas = false;
        if (QteClient.dancing(b) && Minecraft.getInstance().player != null) {
            // the dance-off: a slow circle round the two of you, a little above, both of you in the frame
            duelShot = true;
            boolean cut = !danceWas;
            danceWas = true;
            var me = Minecraft.getInstance().player;
            Vec3 mid = b.position().lerp(me.position(), 0.5);
            Vec3 across = b.position().subtract(me.position()).multiply(1, 0, 1);
            across = across.lengthSqr() < 1e-4 ? f : across.normalize();
            Vec3 side = new Vec3(-across.z, 0, across.x);
            double ang = Math.toRadians(-35 + 70 * Math.sin(b.tickCount * 0.012));
            Vec3 dir = side.scale(Math.cos(ang)).add(across.scale(Math.sin(ang)));
            double far = 8 + b.getBbHeight() * 1.6;
            return new Shot(mid.add(dir.scale(far)).add(0, 2.4 + b.getBbHeight() * 0.45, 0), mid.add(0, b.getBbHeight() * 0.35, 0), 64, 0, cut);
        }
        danceWas = false;
        if (b.inColiseum() && com.groid.papon.boss.GuardianScene.on(s)) return guardianShot(b, s, t);
        if (DeathScene.on(s)) return deathShot(b, s, t);
        if (s == BossState.P6_OPEN) return openShot(b, t);
        Shot p4 = phaseFourShot(b, s, t);
        if (p4 != null) return p4;
        if (b.inColiseum() && com.groid.papon.boss.GodScene.on(s)) return godShot(b, s, t);
        if (b.inColiseum() && com.groid.papon.boss.TaleScene.on(s)) return taleShot(b, s, t);
        Shot p3 = phaseThreeShot(b, s, t, f, right);
        if (p3 != null) return b.isAscended() ? ascendedRoom(b, p3) : p3;
        Shot col = coliseumShot(b, s, t, f, right);
        if (col != null) return col;
        Shot p2 = phaseTwoShot(b, s, t, f, right);
        if (p2 != null) return p2;
        return switch (s) {
            case LEAP_OUT -> {
                // 16: out through the window over your head, low from where he comes down
                boolean first = truckShot != 16;
                lay(b);
                if (first && truckShot == 0 || cook == null) {
                    cook = b.position().subtract(0, 0.5, 0).subtract(f.scale(1.9));
                    cookOut = f;
                }
                truckShot = 16;
                Vec3 at = set(0, 3.2, 1.0);
                yield new Shot(set(3.4, 0.5, 8.8), at.lerp(body.add(0, -0.45, 0), smooth(Mth.clamp((t - 7) / 11.0, 0, 1))), 62, -7, first, true);
            }
            case CHUG -> tequilaShot(b, t);
            case ROAR -> {
                // the roar: straight up into it, at your own height
                lay(b);
                if (t >= 30 || cook == null) yield null;
                boolean first = truckShot != 33;
                truckShot = 33;
                double z = smooth(Mth.clamp((t - 4) / 5.0, 0, 1)), q = t > 6 ? 0.05 * Math.max(0, 1 - (t - 6) / 20.0) : 0;
                yield new Shot(set(0.3, 0.5, 1.9).lerp(set(0.8, 0.8, 3.3), z).add(q * Math.sin(t * 2.9), q * Math.sin(t * 3.7), 0), set(1.2, 1.6, 5.6), 60, (float) (-5 * z), first, true);
            }
            default -> null;
        };
    }

    private static int grabCut = -1;

    /**
     * La Mano from outside (2026-10-06, the user: "Oh shit, he actually caught me... pick the player up high enough that his
     * enormous size becomes visually obvious"; from your own eyes you only saw the inside of its fist): while El Gigante holds
     * you, the camera is out in the arena. Caught: low on the floor beyond where you stood, its whole body looming over you as
     * you go up. Hoisted: over its fist, looking down past your feet at the arena far below. Brought to its face: over your
     * shoulder onto its skull, pushing in as its eyes charge (mash to struggle). The slam: wide and side-on, the arm coming down
     * with you in it. Then back to your eyes, on the floor. Null when it holds nobody of yours.
     */
    @Nullable
    private static Shot giantGrabShot() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof com.groid.papon.boss.SpiritGiantEntity g) || !g.holds(mc.player)
                || g.act() != com.groid.papon.boss.SpiritGiantEntity.GRAB) {
            grabCut = -1;
            return null;
        }
        float t = g.actTime(0);
        Vec3 me = mc.player.position();
        Vec3 base = g.base();
        Vec3 away = me.subtract(base).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? g.forward() : away.normalize();
        Vec3 side = new Vec3(-away.z, 0, away.x);
        int beat = t < com.groid.papon.boss.SpiritGiantEntity.GRAB_LIFT - 6 ? 0 : t < com.groid.papon.boss.SpiritGiantEntity.GRAB_BRING ? 1
                : t < com.groid.papon.boss.SpiritGiantEntity.GRAB_SLAM_UP ? 2 : 3;
        boolean cut = beat != grabCut;
        grabCut = beat;
        double floor = base.y;
        // the arena's middle (the crowd stands there): open sand, the way to point every shot that is low on the floor
        Vec3 mid = mc.level.getEntitiesOfClass(com.groid.papon.boss.ColiseumCrowdEntity.class, mc.player.getBoundingBox().inflate(160), e -> true)
                .stream().findFirst().map(Entity::position).orElse(base.add(g.forward().scale(30)));
        switch (beat) {
            case 0 -> {
                // caught: from the floor beyond your spot, looking up at you going up with all of it over you
                double k = smooth(Mth.clamp((t - com.groid.papon.boss.SpiritGiantEntity.GRAB_CLOSE) / 20.0, 0, 1));
                Vec3 from = new Vec3(me.x, floor + 1.4, me.z);
                Vec3 open = new Vec3(mid.x - me.x, 0, mid.z - me.z);
                open = open.lengthSqr() < 4 ? away : open.normalize();
                Vec3 eye = pullIn(mc, from, from.add(open.scale(10)).add(new Vec3(-open.z, 0, open.x).scale(3.5)), g);
                Vec3 look = me.add(0, 1, 0).lerp(g.head(0), 0.25 * k);
                return new Shot(eye, look, 70 - 6 * (float) k, 0, cut, true);
            }
            case 1 -> {
                // high over its head: past your dangling feet, the arena far below
                Vec3 eye = pullIn(mc, me.add(0, 1, 0), me.add(away.scale(5.5)).add(side.scale(2.2)).add(0, 3.0, 0), g);
                Vec3 look = new Vec3(me.x, Math.max(floor + 1, me.y - 5), me.z).subtract(away.scale(2));
                return new Shot(eye, look, 76, 0, cut, true);
            }
            case 2 -> {
                // face to face: over your shoulder onto its skull (its eyes, not the top of its head under the hat), pushing in as
                // they come up to full
                Vec3 skull = g.eye(-1, 0).lerp(g.eye(1, 0), 0.5);
                Vec3 u = me.add(0, 1.6, 0).subtract(skull);
                u = u.lengthSqr() < 1e-4 ? away : u.normalize();
                // on the side away from the arm that holds you (its forearm runs from your side back to it: from behind you
                // on that side it filled the frame)
                Vec3 s2 = g.right(0).scale(g.grabHand() == 0 ? -1 : 1);
                float charge = Math.max(0, g.charge(0));
                double push = Math.min(1, charge);
                // far enough back that its whole skull is in frame over your shoulder, its eyes swelling; pushing in as they charge
                Vec3 head = me.add(0, 1.6, 0);
                // a little under its eyes, looking up into its face: the hat's brim frames them from above instead of hiding them
                Vec3 eye = pullIn(mc, head, head.add(u.scale(8.5 - 2.6 * push)).add(s2.scale(4.2)).add(0, -1.2, 0), g);
                float fov = charge >= 1.5F ? 80 : 62 - 10 * (float) push;
                return new Shot(eye, skull.lerp(head, 0.15), fov, 0, cut, true);
            }
            default -> {
                if (t > com.groid.papon.boss.SpiritGiantEntity.GRAB_SLAM + 6) return null;
                // the slam: from out on the sand beyond where it will put you down, low, the fist coming down at the lens with you
                Vec3 mark = g.handMark(g.grabHand());
                Vec3 land = new Vec3(mark.x, floor, mark.z);
                Vec3 out = new Vec3(mid.x - land.x, 0, mid.z - land.z);
                out = out.lengthSqr() < 4 ? g.forward() : out.normalize();
                // from the side of where it puts you down (and a little toward the open middle), clear of its body
                Vec3 perp = new Vec3(-out.z, 0, out.x);
                Vec3 armway = new Vec3(land.x - base.x, 0, land.z - base.z);
                if (armway.lengthSqr() > 1e-4 && perp.dot(armway.normalize()) < 0) perp = perp.scale(-1);
                Vec3 eye = pullIn(mc, land.add(0, 1.5, 0), land.add(perp.scale(11)).add(out.scale(5)).add(0, 3.0, 0), g);
                Vec3 fist = g.hand(g.grabHand(), 0);
                return new Shot(eye, fist.lerp(land, 0.45), 72, 0, cut, true);
            }
        }
    }

    /** {@code eye}, or short of the first block between {@code from} and it (the stands, a wall), a block and a half clear. */
    private static Vec3 pullIn(Minecraft mc, Vec3 from, Vec3 eye, Entity subject) {
        Vec3 hit = firstHit(mc, from, eye.add(eye.subtract(from).normalize().scale(1.5)), subject);
        if (hit.distanceToSqr(from) >= eye.distanceToSqr(from)) return eye;
        Vec3 back = eye.subtract(from).normalize();
        return from.distanceTo(hit) > 2.5 ? hit.subtract(back.scale(1.5)) : from.add(back.scale(1.0));
    }

    /**
     * Phase two's cutscene, beat by beat:
     *   P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM   one scene on one clock: SALT and saltShot
     *   P2_ARRIVE  the white clears on him hanging in the air of his potato dimension
     */
    @Nullable
    private static Shot phaseTwoShot(PaponBossEntity b, BossState s, int t, Vec3 f, Vec3 right) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 face = b.position().add(0, 1.1, 0);
        return switch (s) {
            case P2_KNEEL, P2_TALK, P2_SEASON, P2_SCREAM -> saltShot(b, (int) com.groid.papon.boss.SaltScene.clock(s, t));
            case P2_ARRIVE -> {
                if (t < 14) flashTarget = 1F - t / 14F;
                Vec3 body = b.position().add(0, 1.4, 0);
                yield new Shot(body.add(f.scale(9.0 - t / 50.0 * 2.0)).add(0, -2.5, 0), body, 60, 0, t == 0);
            }
            default -> null;
        };
    }

    /**
     * El Coliseo Papa, beat by beat:
     *   P2_ARRIVE to P2_COUNT   one scene on one clock: CALL and callShot
     *   P2_SHOWTIME  the guitar: in on his hands, tilting up to his face, the shades
     *   P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME   one scene on one clock: AURA and auraShot
     *   P2_SOLO      (mid-fight) the singer's guitar solo: in on his hands, up to his face, then
     *                from behind him out over the sand at the boss air-guitaring along
     */
    @Nullable
    private static Shot coliseumShot(PaponBossEntity b, BossState s, int t, Vec3 f, Vec3 right) {
        if (!b.inColiseum() || !(s == BossState.P2_ARRIVE || s.coliseum() || s == BossState.P2_SOLO || s == BossState.P2_CUTAWAY)) return null;
        Minecraft mc = Minecraft.getInstance();
        // he is risen (1.75x) by now: his face is high on him
        Vec3 body = b.position().add(0, b.getBbHeight() * 0.55, 0);
        Vec3 face = b.position().add(0, b.getBbHeight() * 0.78, 0);
        java.util.List<com.groid.papon.boss.MariachiEntity> band = mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class,
                b.getBoundingBox().inflate(64), e -> !e.hired());
        com.groid.papon.boss.MariachiEntity singer = band.stream().filter(m -> m.getRole().singer()).findFirst().orElse(null);
        Vec3 stage = band.isEmpty() ? b.position().add(f.scale(10))
                : band.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / band.size());
        Vec3 stageFacing = singer != null ? Vec3.directionFromRotation(0, singer.stageYaw()) : new Vec3(0, 0, 1);
        Vec3 stageSide = new Vec3(-stageFacing.z, 0, stageFacing.x);
        Vec3 you = mc.player.position().add(0, 1.4, 0);
        switch (s) {
            case P2_ARRIVE, P2_NOTICE, P2_MARCH, P2_WAKE, P2_WAIT, P2_KICK, P2_COUNT -> { return callShot(b, com.groid.papon.boss.WakeScene.clock(s, t)); }
            case P2_SHOWTIME -> {
                if (singer == null) return null;
                panel(40);
                // the requinto and both his hands on it, from the side its body is on: from the other the microphone and his arm are in front of all of it
                Vec3 guitar = singer.position().add(stageFacing.scale(0.6)).add(0, 0.52, 0);
                Vec3 sf = singer.position().add(0, singer.getBbHeight() * 0.7, 0);
                double k = t < 34 ? 0 : Math.min(1, (t - 34) / 30.0);
                k = k * k * (3 - 2 * k);
                Vec3 look = guitar.lerp(sf, k);
                // (from in front, over the strings: his arm is before them from the side)
                Vec3 eye = guitar.add(stageFacing.scale(2.05 - Math.min(1, t / 34.0) * 0.3)).add(stageSide.scale(0.75 - Math.min(1, t / 34.0) * 0.3)).add(0, 0.8, 0)
                        .lerp(sf.add(stageFacing.scale(3.0)).add(stageSide).add(0, -0.4, 0), k);
                return new Shot(eye, look, 46, 0, t == 0);
            }
            case P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME -> { return auraShot(b, (int) com.groid.papon.boss.AuraScene.clock(b.getBossState(), t)); }
            case P2_CUTAWAY -> {
                return cutawayShot(b, b.cutaway(), t, band, stageFacing, stageSide);
            }
            case P2_SOLO -> {
                if (singer == null) return null;
                Vec3 sf = singer.position().add(0, singer.getBbHeight() * 0.7, 0);
                Vec3 hands = singer.position().add(stageFacing.scale(0.8)).add(stageSide.scale(-0.25)).add(0, 0.35, 0);
                if (t < 26) {
                    double push = t / 26.0;
                    return new Shot(hands.add(stageFacing.scale(3.0 - push * 0.8)).add(stageSide.scale(-1.5)).add(0, 0.5, 0), hands, 46, 0, t == 0);
                }
                if (t < 44) {
                    double k = (t - 26) / 18.0;
                    k = k * k * (3 - 2 * k);
                    return new Shot(sf.add(stageFacing.scale(3.9)).add(stageSide.scale(-1.3)).add(0, -0.3 + k * 0.3, 0), hands.lerp(sf, k), 50, 0, t == 26);
                }
                Vec3 eye = singer.position().subtract(stageFacing.scale(1.6)).add(stageSide.scale(1.2)).add(0, singer.getBbHeight() + 0.6, 0);
                return new Shot(eye, b.position().add(0, b.getBbHeight() * 0.5, 0), 62, 0, t == 44);
            }
            default -> {
                return null;
            }
        }
    }

    /** The panel of the aura scene on screen (truckShot, from 40 on: who is in it, the bottom bar, your mark): true if it has just come up. */
    private static boolean panel(int i) {
        truckShot = i;
        boolean cut = auraPanel != i;
        auraPanel = i;
        return cut;
    }

    private static int auraPanel;

    /** The aura scene's own set: blocks from the middle of the sand, the band at -z (boss/AuraScene). */
    private static Vec3 bowl(double x, double y, double z) { return bowl.add(x, y, z); }

    private static Vec3 bowl = Vec3.ZERO;

    private static Vec3 way(double yaw, double far) { return Vec3.directionFromRotation(0, (float) yaw).scale(far); }

    /** The knockdown's cuts, from panel 300 on: the beats they fall on (salt.*), and how many ticks off them. */
    private static final Object[][] SALT = {{"", 0}, {"pov", 0}, {"kneel_end", 0}, {"wipe", -1}, {"rip", -7}, {"crack1", -6}, {"talk_end", 1}, {"snap", -3}, {"pour", -1}, {"bliss", 0}, {"burst", -5}, {"golden", -3}, {"gone", 0}, {"scream", -1},
            {"mouth", 0}};

    /** Where a scene's cuts have got to: {which, the clock it came up on}. */
    private static int[] cutAt(Object[][] cuts, String of, float t) {
        int i = 0, from = 0;
        for (int k = 1; k < cuts.length; k++) {
            int at = VoiceLines.beat(of + cuts[k][0], 100000) + (Integer) cuts[k][1];
            if (t >= at) { i = k; from = at; }
        }
        return new int[]{i, from};
    }

    /** What is left of a hit at {@code since} ticks after it: the camera thrown about, and still again. */
    private static double jolt(double since, double hard, double over) { return since < 0 || since > over ? 0 : Math.sin(since * 2.3) * hard * (1 - since / over); }

    /**
     * The knockdown (2026-12-24, the user: "its also flat"; boss/SaltScene has the beats, {@code t} its clock), in blocks from his feet, +z the way he faces, +x his left:
     * the blow, and the knee; his own eyes, on what is coming out of him, and on his hand; his face, coming up off it, and he is smiling. The back of his hand, and we go
     * up with him, round to the front and in: "Enough playing around", and nothing in his face moves. The apron, past our ear. A neck. "A little bit of salt..."; his
     * fingers; and it comes down out of the sky. From up where it is, him under it; his face; the end of the shaker, and what it does to him. "Mmm, and nice and
     * GOLDEN!" His fingers to his lips. And then the smile goes, and there is only one thing left to do about you. Few shots, and long ones: he is in no hurry.
     */
    private static Shot saltShot(PaponBossEntity b, int t) {
        int[] on = cutAt(SALT, "salt.", t);
        double d = t - on[1];
        boolean cut = panel(300 + on[0]);
        Vec3 f = Vec3.directionFromRotation(0, b.getYRot());
        java.util.function.Function<double[], Vec3> at = p -> b.position().add(f.scale(p[2])).add(f.z * p[0], p[1], -f.x * p[0]);
        int knee = VoiceLines.beat("salt.knee", 18), hand = VoiceLines.beat("salt.hand", 62), bake = VoiceLines.beat("salt.bake", 405), stop = VoiceLines.beat("salt.stop", 333), burst = VoiceLines.beat("salt.burst", 395);
        return switch (truckShot) {
            // the blow: everything he had goes out of him, and he goes down where he stands
            case 300 -> {
                if (t < 5) flashTarget = 0.9F * (1 - t / 5F);
                double k = smooth(Mth.clamp((t - knee + 6) / 8.0, 0, 1));
                yield new Shot(at.apply(new double[]{3.3, 0.5, 4.3 + d * 0.015}), at.apply(new double[]{0.1, 1.35 - 0.4 * k, 0.1 + 0.25 * k}), 48, (float) (4 * (1 - k) + jolt(d, 4, 12) + jolt(t - knee, 3.5, 11)), cut);
            }
            case 301 -> {
                // his eyes: on the ground; across, to what is coming up into them; and in on it. Slow, and heavy, and not one shake of the hand
                pov = b;
                Vec3 eye = at.apply(new double[]{0, 1.35 + 0.02 * Math.sin(t * 0.26), 1.05}), down = at.apply(new double[]{0, 0.05, 2.35}), drawn = BossRenderer.bonePos(b, "hand_l");
                Vec3 h = drawn != null && t > hand + 2 ? drawn : at.apply(new double[]{0.3, 0.85, 1.75});
                double k = smooth(Mth.clamp((t - hand - 3) / 19.0, 0, 1)), in = smooth(Mth.clamp((t - hand - 8) / 20.0, 0, 1));
                yield new Shot(eye, down.lerp(h, k), 64 - 17 * (float) in, (float) Math.sin(t * 0.11) * 4.5F, cut);
            }
            // up out of his hand, and he is smiling
            case 302 -> new Shot(at.apply(new double[]{0.95 - d * 0.004, 0.95, 4.5 - d * 0.012}), at.apply(new double[]{0.12, 1.06, 0.3}), 43, 0, cut);
            // up with him, and round, and in; and there it stops
            case 303 -> {
                double k = smooth(Mth.clamp((t - VoiceLines.beat("salt.up", 190) + 8) / 30.0, 0, 1)), in = smooth(Mth.clamp((t - VoiceLines.beat("salt.cold", 204)) / 27.0, 0, 1));
                yield new Shot(at.apply(new double[]{2.7 - 3.3 * k, 0.5 + 0.85 * k, 3.5 + 0.9 * k - 0.6 * in}), at.apply(new double[]{0.1 - 0.1 * k, 1.05 + 0.33 * k, 0.25 - 0.2 * k}), 46 - 4 * (float) in, 0, cut);
            }
            // (over your shoulder: it is you he says it to)
            case 304 -> new Shot(at.apply(new double[]{0.35, 1.7, 7.5}), at.apply(new double[]{0.25, 1.3, 0}), 42, (float) jolt(t - VoiceLines.beat("salt.rip", 238) - 9, 2, 8), cut);
            case 305 -> new Shot(at.apply(new double[]{-0.75, 1.2, 4.1 - d * 0.014}), at.apply(new double[]{0, 1.36, 0}), 42, 0, cut);
            // a palm to the sky; a snap of the fingers on it
            case 306 -> new Shot(at.apply(new double[]{2.3 - d * 0.008, 1.1, 4.6 - d * 0.012}), at.apply(new double[]{0.1, 1.55, 0.1}), 48, 0, cut);
            case 307 -> new Shot(at.apply(new double[]{2.7, 0.38 + 0.05 * jolt(t - stop, 1, 8), 6.3}), at.apply(new double[]{0, 3.2, 0}), 66, (float) jolt(t - stop, 2.6, 9), cut);
            // from where the salt is
            case 308 -> new Shot(at.apply(new double[]{1.9 - d * 0.02, 6.9 - d * 0.02, 3.7}), at.apply(new double[]{0, 1.85, 0.25}), 56, 0, cut);
            case 309 -> new Shot(at.apply(new double[]{1.0 - d * 0.006, 1.9, 4.5 - d * 0.014}), at.apply(new double[]{0, 1.5, 0.1}), 43, 0, cut);
            case 310 -> {
                if (t >= bake && t < bake + 6) flashTarget = 0.95F * (1 - (t - bake) / 6F);
                double k = t < bake ? 0 : 1 - Math.pow(1 - Mth.clamp((t - bake) / 5.0, 0, 1), 2);
                yield new Shot(at.apply(new double[]{2.2, 0.7, 5.6 + 0.8 * k}), at.apply(new double[]{0, 2.6 - 0.9 * smooth(Mth.clamp((t - burst - 4) / 6.0, 0, 1)), 0}), 60 + 12 * (float) (t < bake ? 0 : Math.max(0, 1 - (t - bake) / 8.0)), (float) jolt(t - bake, 5, 10), cut);
            }
            // the line, and what cooks do with their fingers
            case 311 -> new Shot(at.apply(new double[]{0.9 - d * 0.006, 1.2, 4.9 - 0.7 * smooth(Mth.clamp(d / 50, 0, 1))}), at.apply(new double[]{-0.05, 1.42, 0}), 43, 0, cut);
            // it goes out of his face, and we should not be this close
            case 312 -> new Shot(at.apply(new double[]{0.25, 1.35, 4.9 + 0.02 * d}), at.apply(new double[]{0, 1.42 - 0.22 * smooth(Mth.clamp((t - VoiceLines.beat("salt.season_end", 486)) / 12.0, 0, 1)), 0.05}), 32,
                    (float) (t < VoiceLines.beat("salt.season_end", 486) ? 0 : Math.sin(t * 2.7) * 0.10 * (t - VoiceLines.beat("salt.season_end", 486))), cut);
            // and it blows us off our feet, back and up and round, and it does not stop
            case 313 -> {
                double k = 1 - Math.pow(1 - Mth.clamp((d - 1) / 9.0, 0, 1), 3), q = smooth(Mth.clamp((d - 8) / 34.0, 0, 1)), a = 0.12 - 0.75 * q, far = 2.8 + 4.4 * k + 3.4 * q;
                if (d >= 1 && d < 4) flashTarget = 0.5F * (1 - ((float) d - 1) / 3F);
                yield new Shot(at.apply(new double[]{Math.sin(a) * far, 0.55 + 4.2 * q, Math.cos(a) * far}), at.apply(new double[]{0, 1.5 + 0.55 * k + 0.2 * q, 0}), d < 1 ? 46 : 92 - 24 * (float) k - 8 * (float) q, (float) (Math.sin(t * 2.1) * (3.2 - 1.8 * q)), cut);
            }
            default -> {
                // in, all the way; and there is nothing down there but white
                int out = VoiceLines.beat("salt.scream_end", 557) - 11;
                if (t >= out) flashTarget = Math.min(1F, (t - out) / 9F);
                double k = Math.pow(Mth.clamp(d / 15.0, 0, 1), 2.2);
                yield new Shot(at.apply(new double[]{0, 1.95 - 0.1 * k, 5.6 - 3.9 * k}), at.apply(new double[]{0, 1.85 + 0.1 * k, 0}), 52 + 22 * (float) k, (float) (Math.sin(t * 2.3) * (0.5 + k)), cut);
            }
        };
    }

    /** The arrival's cuts, from panel 330 on (beats call.*). */
    private static final Object[][] CALL = {{"", 0}, {"sand", 0}, {"rise", 2}, {"mine", -2}, {"fans", -9}, {"ready", -5}, {"roar2", -1}, {"spin", -2}, {"arrive_end", 0}, {"ask", -3}, {"far", -1}, {"turn", -2}, {"notice_end", 0}, {"over", 0},
            {"march_end", 0}, {"whack", -8}, {"jolt", -3}, {"yell", -3}, {"house", -2}, {"sore", 0}, {"moment", -8}, {"hats", -1}, {"horns", 0}, {"shades", 0}, {"tap", -1}, {"gordo", 0}, {"oh", -2}, {"oh", 20}, {"boot", -3}, {"set", -1}, {"kick_end", 0},
            {"kick_end", 33}, {"kick_end", 70}, {"kick_end", 88}};

    /**
     * His coliseum, and nobody awake to play in it (2026-12-24, the user: "a little flat and he talks too close to the mariachi"; boss/WakeScene has who is where, {@code t}
     * its clock): over his shoulder on the way down into eight thousand of them; from the sand he lands on; his face. "WELCOME... to MY COLISEUM!!!"; "ARE YOU READY?!", and
     * from behind him, all of them, that they are. "MUSIC, MAESTRO!!!" And nothing. The thirteen of them. "Maestro?" From the top row. To us, still smiling. Over, in his own
     * time; from behind who is about to get it; up; BONK. Two steps back for "WAKE UP, you lazy bums!", and the house they have been sleeping in front of. "One moment,
     * amigo": hats, horns, shades. A snore. "YOU TOO, GORDO!!!" Thirteen of them. ¡Un, dos, tres, cuatro!
     */
    private static Shot callShot(PaponBossEntity b, float t) {
        bowl = arenaMiddle(b);
        int[] on = cutAt(CALL, "call.", t);
        double d = t - on[1];
        boolean cut = panel(330 + on[0]);
        Vec3 he = com.groid.papon.boss.WakeScene.stand(t);
        float yaw = com.groid.papon.boss.WakeScene.yaw(t);
        Vec3 chest = bowl.add(he).add(0, 1.6, 0), face = bowl.add(he).add(0, 1.75, 0);
        int land = VoiceLines.beat("call.land", 34), whack = VoiceLines.beat("call.whack", 436), boot = VoiceLines.beat("call.boot", 815);
        return switch (truckShot) {
            // over his shoulder, all the way down into it
            case 330 -> {
                // white until the stands are there to be seen (the game has them to draw first; the fans hung in an empty sky)
                if (t < 2 || white > t) white = -1;
                if (white < 0 && (t >= 10 && standsDrawn(bowl) || t >= 26)) white = t;
                float w = white < 0 ? 1 : 1 - (t - white) / 8F;
                if (w > 0) flashTarget = w;
                yield new Shot(bowl.add(he).add(1.6, 5.4, -5.2), bowl.add(he).add(0, -1.5 - d * 0.06, 3.5), 72, 0, cut, true);
            }
            case 331 -> new Shot(bowl(-2.3, 0.4 + 0.08 * jolt(t - land, 1, 10), 6.6), bowl(0, Math.min(9, 1.3 + he.y * 0.85), 0), 60, (float) jolt(t - land, 4.5, 12), cut);
            case 332 -> new Shot(bowl(1.7 - d * 0.012, 0.6, 5.5 - d * 0.016), bowl(0, 1.45 + 0.6 * smooth(Mth.clamp(d / 14, 0, 1)), 0), 55, 0, cut);
            // his, all of it; and if you look, who that is, at the back
            case 333 -> { double k = 1 - Math.pow(1 - Mth.clamp(d / 34, 0, 1), 2); yield new Shot(bowl(9 + 6.5 * k, 2.6 + 7.4 * k, 11 + 7.5 * k), bowl(-0.6 * k, 2.4 + 2.2 * k, -2 * k), 58 + 6 * (float) k, 0, cut, true); }
            case 334 -> new Shot(bowl(7.5 - d * 0.10, 8.9, 18.6 + d * 0.02), bowl(-2.5 - d * 0.06, 8.7, 25), 52, 0, cut, true);
            case 335 -> new Shot(bowl(0.8, 1.05, 5.4 - 0.8 * smooth(Mth.clamp((d - 14) / 6, 0, 1)) - d * 0.01), bowl(0, 1.86, 0), 47, (float) jolt(d - 17, 2, 8), cut);
            // from behind him: what he is looking at
            case 336 -> new Shot(bowl(1.0 - d * 0.03, 0.45, -5.4 - d * 0.02), bowl(0, 4.4, 5), 70, (float) jolt(d, 2.5, 14), cut);
            // round on his heel; the line; and he holds it. And holds it, and we go in, and there is not a sound
            case 337 -> { double k = smooth(Mth.clamp((t - VoiceLines.beat("call.hush", 216)) / 34, 0, 1)); yield new Shot(bowl(-1.2 + 0.6 * k, 0.95 + 0.5 * k, -5.7 + 0.95 * k), bowl(0, 1.95 - 0.05 * k, 0), 52 - 8 * (float) k, (float) jolt(t - VoiceLines.beat("call.snap", 201), 1.6, 7), cut); }
            case 338 -> new Shot(bowl(-3.6 + d * 0.05, 3.3, -8.4 - d * 0.02), bowl(-0.6 + d * 0.03, 1.9, -17), 54, 0, cut);
            case 339 -> new Shot(face.add(way(yaw - 14, 5.0 - d * 0.012)).add(0, -0.25, 0), face.add(0, 0, 0), 46, 0, cut);
            // from the top row
            case 340 -> new Shot(bowl(9.5 - d * 0.03, 14.5, 25.5), bowl(0.6, 1.5, -3), 46, 0, cut, true);
            case 341 -> new Shot(face.add(way(-6, 5.0 - d * 0.022)).add(0, 0.05, 0), face.add(0, 0.12, 0), 46, 0, cut);
            // in his own time, and what comes out on the way
            case 342 -> new Shot(chest.add(4.0 - d * 0.02, -0.55, -4.6), chest.add(0, 0.25, 0), 52, 0, cut);
            // from behind the hat it is all about to happen to
            case 343 -> new Shot(bowl(2.5 - d * 0.012, 3.5, -18.2), bowl(0.2, 1.75, -10.6), 50, 0, cut);
            case 344 -> new Shot(bowl(2.2, 1.6 + d * 0.01, -14.3), bowl(-0.1, 2.3, he.z), 68, 0, cut, true);
            case 345 -> new Shot(bowl(7.0 - 0.7 * smooth(Mth.clamp((t - whack) / 14, 0, 1)), 1.9, -12.9), bowl(0, 2.6, -13.2), 52, (float) jolt(t - whack, 4, 10), cut);
            case 346 -> new Shot(bowl(2.6 + d * 0.02, 3.9, -12.4 + d * 0.01), bowl(-1.1 - d * 0.02, 1.9, -18.2), 66, 0, cut);
            case 347 -> new Shot(bowl.add(he).add(-1.4 + d * 0.012, 1.15, -5.3 + d * 0.014), face.add(0, 0.05, 0), 47, (float) jolt(d - 16, 1.5, 8), cut);
            // from behind the band: what they have been asleep in front of
            case 348 -> new Shot(bowl(2.3 - d * 0.03, 4.9, -19.3), bowl(0, 3.6, -5), 62, 0, cut, true);
            case 349 -> new Shot(bowl(1.3 - d * 0.01, 2.25, -11.8), bowl(0, 2.05, -15.4), 44, 0, cut);
            case 350 -> new Shot(face.add(way(-11, 5.4 - d * 0.014)).add(0, -0.1, 0), face.add(0.1, 0.05, 0), 47, 0, cut);
            // hats; horns; shades
            case 351 -> new Shot(bowl(-4.4, 2.5, -13.0), bowl(-5.1, 2.15, -17), 46, 0, cut);
            case 352 -> new Shot(bowl(-1.0 - d * 0.012, 3.55, -17.0), bowl(-2.3, 3.3, -20), 58, 0, cut);
            case 353 -> new Shot(bowl(0.75, 2.45, -11.6 - d * 0.02), bowl(0, 2.5, -15.4), 40, 0, cut);
            case 354 -> new Shot(bowl.add(he).add(way(yaw + 24, 5.4 - d * 0.01)).add(0, 1.0, 0), bowl.add(he).add(0, 1.35, 0), 48, 0, cut);
            // there is always one
            case 355 -> new Shot(bowl(8.6 - d * 0.012, 2.5, -13.2), bowl(6.6, 2.0, -17.7), 44, 0, cut);
            case 356 -> { Vec3 f0 = bowl(0, 1.75, com.groid.papon.boss.WakeScene.BACK); yield new Shot(f0.add(way(-159, 5.0 - 0.7 * smooth(Mth.clamp((d - 4) / 4, 0, 1)))), bowl.add(he).add(0, 1.8, 0), 44, 0, cut); }
            // over the top of him: what is coming
            case 357 -> new Shot(bowl(7.7, 4.5, -19.3), bowl(Mth.lerp(0.75, 6.0, he.x), 1.7 + 0.5 * he.y, -12.8), 50, (float) jolt(t - VoiceLines.beat("call.too", 780) - 12, 1.5, 9), cut, true);
            // and there it goes
            case 358 -> new Shot(bowl(4.7 - d * 0.008, 5.1, -13.7), bowl(7.2, 1.75, -16.4), 56, (float) jolt(t - boot, 4, 10), cut);
            case 359 -> new Shot(bowl(-0.6, 3.5, -8.2 + d * 0.012), bowl(0, 2.3, -18), 58, 0, cut);
            // his back to them; he does not need to look
            case 360 -> new Shot(bowl.add(he).add(1.3 - d * 0.01, 0.95, 5.0 - d * 0.012), bowl.add(he).add(0, 1.95, 0), 50, 0, cut);
            case 361 -> new Shot(bowl(1.0, 2.35, -11.6 - d * 0.02), bowl(0, 2.15, -15.4), 44, 0, cut);
            case 362 -> new Shot(bowl(7.4 - d * 0.05, 3.1, -12.0), bowl(-1.5, 2.4, -18.6), 56, 0, cut);
            default -> new Shot(bowl.add(he).add(-0.6, 0.95, 4.8 - d * 0.03), bowl.add(he).add(0, 1.95, 0), 50, 0, cut);
        };
    }

    /** Scene 3's cuts, from panel 41 on: the beats they fall on, and how many ticks off them. */
    private static final Object[][] AURA = {{"", 0}, {"apology.line", 0}, {"apology.poor", -1}, {"apology.guest", -4}, {"aura.drop", -18}, {"aura.drop", -1}, {"aura.singer", 0}, {"aura.ear", 0}, {"aura.listen", 19}, {"aura.circle", 3},
            {"aura.sea", 0}, {"aura.ole", -3}, {"aura.play", 0}, {"aura.gather", 0}, {"aura.boom", -2}, {"aura.solo", 0}, {"aura.smirk", -1}, {"aura.spin", -1}, {"aura.wink", -5}, {"aura.take", -2}, {"aura.fly", 1},
            {"aura.near", 1}, {"aura.where", 0}, {"aura.where", 31}};

    /**
     * Scene 3 (2026-12-24, the fourth time; boss/AuraScene has the beats, {@code t} its clock): he strolls up to you; the bow; his arms up; his excuses, and what he is
     * really thinking; the whole bowl holding its breath round him; and the trumpets: all of it. The singer, singing. A hand to his ear; "They LOVE me." Round the house
     * with him; from the middle of them, as he waves; OLE; the thirteen of them at it. His face, going down; WILD, and back, and up, until it is all in the picture. One
     * girl; half a smile; round; a rose; a wink; hers. "Now, where were we?" His face is clear in all of it (tools/fight_seen.py).
     */
    private static Shot auraShot(PaponBossEntity b, int t) {
        bowl = arenaMiddle(b);
        int i = 0, from = 0;
        for (int k = 1; k < AURA.length; k++) {
            int at = VoiceLines.beat((String) AURA[k][0], 100000) + (Integer) AURA[k][1];
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        boolean cut = panel(41 + i);
        // between his eyes and his mouth: both have to be in the picture, his crown does not
        Vec3 face = bowl(0, 1.72, 0);
        float yaw = com.groid.papon.boss.AuraScene.yaw(t);
        double gx = -4.9, gy = 7, gz = 23.2;
        return switch (truckShot) {
            // straight at us, and we give way
            case 41 -> new Shot(bowl(-1.1, 0.9, 4.6 + d * 0.022), bowl(0, 1.75, com.groid.papon.boss.AuraScene.stand(t).z), 46, 0, cut);
            case 42 -> new Shot(bowl(1.9 - d * 0.004, 1.0, 5.2 - d * 0.012), bowl(0, 1.55, 0.2), 46, 0, cut);
            case 43 -> new Shot(bowl(-1.3 + d * 0.004, 0.75, 6.9 - d * 0.014), bowl(0, 2.3, 0), 54, 0, cut);
            case 44 -> new Shot(bowl(1.5 - d * 0.004, 1.6, 4.4 - d * 0.014), bowl(0, 1.72, 0), 42, 0, cut);
            // eight thousand of them, and one of him
            case 45 -> new Shot(bowl(2.6, 11.3 - d * 0.02, 26.2 - d * 0.05), bowl(0, 5.4, 0), 62, 0, cut);
            // all of it
            case 46 -> {
                double k = 1 - Math.pow(1 - Mth.clamp(d / 12.0, 0, 1), 3);
                yield new Shot(bowl(0.5, 0.5, 4.4 + 4.4 * k + d * 0.02), bowl(0, 2.3 + 1.9 * k, 0), 56 + (float) (12 * k), (float) (Math.sin(t * 2.1) * 2.4 * Math.max(0, 1 - d / 14)), cut);
            }
            case 47 -> bandShot(0, d, cut);
            // a hand to his ear, and past it all of them
            case 48 -> new Shot(bowl(0, 1.35, 0).add(way(34, 5.6 - d * 0.014)), bowl(0.1, 2.05, 0), 50, 0, cut);
            case 49 -> new Shot(face.add(way(-9, 4.3 - d * 0.02)), face.add(0, 0.1, 0), 42, 0, cut);
            // round with him, the house going by behind
            case 50 -> new Shot(bowl(0, 0.75 + d * 0.006, 0).add(way(yaw + 26 - d * 0.55, 6.4)), bowl(0, 2.75, 0), 62, 0, cut);
            // what they see of him
            case 51 -> {
                // (from the fourth row, over the heads of three, where he is about to come round to)
                Vec3 out = way(com.groid.papon.boss.AuraScene.yaw(com.groid.papon.boss.AuraScene.at("sea") + 3), 1);
                double far = 1 / Math.sqrt(out.x * out.x / 1156 + out.z * out.z / 676);
                yield new Shot(bowl(0, 10.3 - d * 0.008, 0).add(out.scale(far - 0.9 - d * 0.03)), bowl(0, 4.3, 0), 42, 0, cut);
            }
            case 52 -> new Shot(bowl(0, 0.55, 0).add(way(yaw - 20 + d * 0.5, 5.4 + d * 0.03)), bowl(0, 2.7, 0), 62, (float) (Math.sin(t * 2.1) * 1.6 * Math.max(0, 1 - d / 9)), cut);
            case 53 -> bandShot(1, d, cut);
            // in, as he goes down; he has not taken his eyes off us
            case 54 -> {
                double low = 0.34 * (1 - smooth(Mth.clamp((t - com.groid.papon.boss.AuraScene.at("wild") - 5) / 16.0, 0, 1)));
                yield new Shot(face.add(way(33, 5.0 - d * 0.024)).add(0, -0.45 - low, 0), face.add(0, -0.02 - low, 0), 46, 0, cut);
            }
            // and back; and up, over the front rows; until it is all in the picture, and the sky over it
            case 55 -> {
                double k = smooth(Mth.clamp((d - 9) / 21.0, 0, 1)), q = 1 - k;
                Vec3 a = new Vec3(-0.3, 1.0, 4.0 + d * 0.05), m = new Vec3(-1.0, 11, 9), z = new Vec3(2.4, 11.9 + d * 0.012, 27.0);
                yield new Shot(bowl.add(a.scale(q * q)).add(m.scale(2 * q * k)).add(z.scale(k * k)), bowl(0, 2.0 + 6.4 * k, -7 * k), 56 + (float) (22 * k), (float) (Math.sin(t * 2.3) * 3.4 * Math.max(0, 1 - d / 12)), cut);
            }
            // one of them is not jumping
            case 56 -> new Shot(bowl(gx + 1.3 - d * 0.006, gy + 1.45, gz - 3.7 + d * 0.012), bowl(gx + 0.15, gy + 0.95, gz), 42, 0, cut);
            case 57 -> new Shot(face.add(way(yaw + 12, 4.2 - d * 0.02)).add(0, 0.1, 0), face.add(0.05, 0.08, 0), 40, 0, cut);
            // all of him, for as long as it takes to go round once; and in, on what he has got there
            case 58 -> {
                double k = smooth(Mth.clamp((t - com.groid.papon.boss.AuraScene.at("land") + 1) / 14.0, 0, 1));
                float her = com.groid.papon.boss.AuraScene.HER;
                yield new Shot(bowl(0, 0.7 + 0.35 * k, 0).add(way(her - 20 + 3 * k, 6.6 - 1.3 * k)), bowl(0, 2.25 - 0.2 * k, 0), 52, 0, cut);
            }
            // (from his other side: the bloom is past his cheek, not in front of it)
            case 59 -> new Shot(face.add(way(yaw + 22, 4.1 - d * 0.022)).add(0, 0, 0), face.add(0.05, 0.1, 0), 42, 0, cut);
            case 60 -> new Shot(bowl(0, 1.0, 0).add(way(yaw + 5, 6.2 - d * 0.012)), bowl(-0.1, 2.4, 0), 56, 0, cut);
            // behind the rose, all the way up to her
            case 61 -> {
                double toss = com.groid.papon.boss.AuraScene.released(), k = (t - toss) / (VoiceLines.beat("aura.catch", 605) - toss);
                // (she is past it, not behind it)
                Vec3 p = AuraCrowd.flight(k), q = AuraCrowd.HERS.add(0, 0.1, 0), w = q.subtract(p).normalize();
                yield new Shot(bowl.add(p.subtract(w.scale(3.0)).add(-1.5, 0.5, 0)), bowl.add(q.add(0.6 * (1 - k), 0, 0)), 56, 0, cut);
            }
            // under it as it comes down to her; in, as she takes it in; and over she goes
            case 62 -> {
                double k = smooth(Mth.clamp((t - VoiceLines.beat("aura.catch", 605) - 2) / 14.0, 0, 1)), q = smooth(Mth.clamp((t - com.groid.papon.boss.AuraScene.at("faint")) / 14.0, 0, 1));
                yield new Shot(bowl(gx - 0.55 + 0.25 * k + 0.5 * q, gy + 0.9 + 0.35 * k, gz - 3.8 + 0.35 * k), bowl(gx + 0.1 + 0.5 * q, gy + 1.15 - 0.3 * k - 0.1 * q, gz), 50 - (float) (3 * k), 0, cut);
            }
            case 63 -> new Shot(bowl(1.9 - d * 0.004, 1.65, 3.9 - d * 0.012), bowl(0, 1.6, 0.1), 40, 0, cut);
            // and there he is
            default -> new Shot(bowl(1.0, 0.7, 5.6 + d * 0.03), bowl(0, 2.05, 0), 56, 0, cut);
        };
    }

    /** The band, while he has his back to them: the singer's face; all thirteen, along the front of the stage. */
    private static Shot bandShot(int which, double d, boolean cut) {
        java.util.List<com.groid.papon.boss.MariachiEntity> band = Minecraft.getInstance().level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, new AABB(bowl, bowl).inflate(60), m -> !m.hired());
        com.groid.papon.boss.MariachiEntity singer = band.stream().filter(m -> m.getRole().singer()).findFirst().orElse(null);
        if (singer == null) return new Shot(bowl(0, 1.2, 7), bowl(0, 2.2, 0), 54, 0, cut);
        Vec3 s = singer.position(), f = way(singer.stageYaw(), 1), r = f.cross(new Vec3(0, 1, 0));
        if (which == 0) return new Shot(s.add(f.scale(3.3 - d * 0.012)).add(r.scale(1.5 - d * 0.02)).add(0, 1.25, 0), s.add(0, 1.0, 0), 46, 0, cut);
        Vec3 mid = band.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / band.size());
        return new Shot(s.add(f.scale(4.0 + d * 0.09)).add(r.scale(4.4 - d * 0.13)).add(0, 1.6 + d * 0.022, 0), mid.lerp(s, 0.4).add(r.scale(0.7 - d * 0.03)).add(0, 1.2, 0), 62, 0, cut);
    }

    /** Scene 4's cuts, a panel each from 80 on: the state, the beat it comes up on, ticks after it. */
    private record Up(BossState in, String beat, int after) {}

    /** How long after p4.band the {@code n}th shot of his band begins. */
    private static int their(int n) { return com.groid.papon.boss.GuardianScene.shotAt(n); }

    private static final Up[] GOD = {new Up(BossState.P3_RETURN, null, 0), new Up(BossState.P3_RETURN, "quiet.walk", -2), new Up(BossState.P3_RETURN, "quiet.walk", 38), new Up(BossState.P3_RETURN, "quiet.walk", 68),
            new Up(BossState.P3_BLACKOUT, null, 0), new Up(BossState.P3_BLACKOUT, "gold.push", 0),
            new Up(BossState.P3_SERENADE, null, 0), new Up(BossState.P3_SERENADE, "serenade.hit2", -6), new Up(BossState.P3_SERENADE, "serenade.hit3", -31), new Up(BossState.P3_SERENADE, "serenade.hit4", -14), new Up(BossState.P3_SERENADE, "serenade.hit6", -26), new Up(BossState.P3_SERENADE, "serenade.sing", 0), new Up(BossState.P3_SERENADE, "serenade.sing", 64),
            new Up(BossState.P3_SERENADE, "serenade.hit8", 3), new Up(BossState.P3_SERENADE, "serenade.pick", 18), new Up(BossState.P3_SERENADE, "serenade.last", -1), new Up(BossState.P3_SERENADE, "serenade.last", 24),
            new Up(BossState.P3_ASCEND, "ascend.horns", 0), new Up(BossState.P3_ASCEND, "ascend.band", 0), new Up(BossState.P3_ASCEND, "ascend.round", 0), new Up(BossState.P3_ASCEND, "ascend.fist", -4), new Up(BossState.P3_ASCEND, "ascend.god", -6), new Up(BossState.P3_ASCEND, "ascend.word", -4),
            new Up(BossState.P3_VERDICT, null, 0), new Up(BossState.P3_TOSS, null, 0), new Up(BossState.P3_TOSS, "toss.throw", 3), new Up(BossState.P3_TOSS, "toss.catch", 3),
            new Up(BossState.P3_TO_CAR, null, 0), new Up(BossState.P3_TO_CAR, "car.cough", 0), new Up(BossState.P3_TO_CAR, "car.in", 34), new Up(BossState.P3_TO_CAR, "car.stop", -2), new Up(BossState.P3_TO_CAR, "car.look", 0),
            new Up(BossState.P3_CRUSH, null, 0), new Up(BossState.P3_CRUSH, "crush.lift", -4), new Up(BossState.P3_CRUSH, "crush.fold1", -3), new Up(BossState.P3_CRUSH, "crush.palm", -6), new Up(BossState.P3_CRUSH, "crush.fist", 2), new Up(BossState.P3_CRUSH, "crush.flick", -2), new Up(BossState.P3_CRUSH, "crush.hang", 2), new Up(BossState.P3_CRUSH, "crush.open", 6), new Up(BossState.P3_CRUSH, "crush.drop", -1),
            new Up(BossState.P3_SHOWCAR, null, 0), new Up(BossState.P3_SHOWCAR, "showcar.burn", 1), new Up(BossState.P3_SHOWCAR, "showcar.launch", 0), new Up(BossState.P3_SHOWCAR, "showcar.launch", 20), new Up(BossState.P3_SHOWCAR, "showcar.launch", 38), new Up(BossState.P3_SHOWCAR, "showcar.launch", 62), new Up(BossState.P3_SHOWCAR, "showcar.spin", -4), new Up(BossState.P3_SHOWCAR, "showcar.line", -4), new Up(BossState.P3_SHOWCAR, "showcar.glow", -3), new Up(BossState.P3_SHOWCAR, "showcar.glow", 16), new Up(BossState.P3_SHOWCAR, "showcar.smudge", -4),
            new Up(BossState.P3_GO, null, 0), new Up(BossState.P3_GO, "go.turn", 14), new Up(BossState.P3_GO, "go.line", 10), new Up(BossState.P3_GO, "go.all", 0),
            new Up(BossState.P3_GO, "go.go", -3), new Up(BossState.P3_GO, "go.go", 15), new Up(BossState.P3_GO, "go.shades", -1)};

    /**
     * Scene 4 (2026-12-24, twice; boss/GodScene has him and his car, by the tick): one hand and they are quiet; his boots; the lights going out round the bowl; the last
     * one. Black; the shaft of it, and what crosses it. His hand, and the first strum; up the arm; from over it, a sun lit on the sand a ring at a time; round him, with
     * what he is playing going up round him too; his face, shut; and it opens its mouth. Behind him, every lighter they have; from under him, he is off the ground. In,
     * with everything else, on the breath; and it throws us off our feet. The whole stadium of it. Them; the ones who cannot stop playing; once round him in the middle of
     * it; a fist, and nothing. One finger. The POTATO GOD. The guitar home. A whistle; an old van; a bumper. Up in one hand, a drum to a fold; a ball; purple between
     * his fingers; up; round it, while the sky puts it together; its lamps, in our eyes; down. Behind a man who does not turn round. Its tyres; out from behind him;
     * beside it, sideways; the ring it burns; his face, and it goes by; onto its mark, and the smoke goes over us. The purple; the pair of them; one smudge. And
     * round on the ones who are not playing.
     */
    private static Shot godShot(PaponBossEntity b, BossState s, int t) {
        bowl = arenaMiddle(b);
        int i = 0, from = 0;
        for (int k = 0; k < GOD.length; k++) {
            if (GOD[k].in != s) continue;
            int at = GOD[k].beat == null ? 0 : com.groid.papon.boss.GodScene.at(GOD[k].beat) + GOD[k].after;
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        // (the whole stadium of it holds over into the next state, till the trumpets)
        if (s == BossState.P3_ASCEND && t < com.groid.papon.boss.GodScene.at("ascend.horns")) { i = 16; d = t + com.groid.papon.boss.GodScene.at("serenade.end") - com.groid.papon.boss.GodScene.at("serenade.last") - 24; }
        boolean cut = panel(400 + i);
        Vec3 him = com.groid.papon.boss.GodScene.stand(s, t), top = com.groid.papon.boss.GodScene.TOP;
        double z = him.z, y = him.y;
        com.groid.papon.boss.GodScene.Car car = com.groid.papon.boss.GodScene.car(s, t);
        java.util.function.ToDoubleFunction<String> since = beat -> t - com.groid.papon.boss.GodScene.at(beat);
        return switch (truckShot) {
            // -- one hand
            case 400 -> new Shot(bowl(1.6 - d * 0.004, 2.1, z + 7.0 - d * 0.016), bowl(-0.25, 1.75, z), 50, 0, cut);
            // his boots, a light to a step; along with him, evenly, whatever his feet do
            case 401 -> { double w = com.groid.papon.boss.GodScene.FROM + 0.133 * Math.max(0, d - 2); yield new Shot(bowl(2.9, 0.3, w + 2.7), bowl(0, 0.42, w + 0.3), 40, 0, cut); }
            case 402 -> new Shot(bowl(-5.5 + d * 0.02, 13.5, 25.5), bowl(0, 1.5, -5.5), 58, 0, cut);
            case 403 -> new Shot(bowl(1.0, 1.1, 6.6), bowl(0, 1.7, z), 48, 0, cut);
            // -- nothing; and then the light
            case 404 -> new Shot(bowl(-0.6, 1.5, 15.5 - d * 0.016), bowl(0, 3.3, 0), 54, 0, cut);
            case 405 -> { double k = smooth(Mth.clamp(d / 50.0, 0, 1)); yield new Shot(bowl(1.8 - 0.9 * k, 0.75 + 0.5 * k, 9.8 - 3.6 * k), bowl(0, 1.75 - 0.15 * k, 0), 46, 0, cut); }
            // -- his song: what it does to him, a strum at a time
            case 406 -> new Shot(bowl(-2.5 + d * 0.006, 1.45, 4.0 - d * 0.01), bowl(-0.45, 0.98, 1.1), 42, 0, cut);
            case 407 -> new Shot(bowl(-1.2 + d * 0.02, 0.6, 6.4 - d * 0.03), bowl(0, 2.05, 0), 54, 0, cut);
            case 408 -> { double k = smooth(Mth.clamp(d / 44.0, 0, 1)); yield new Shot(bowl(-4.5 + 3 * k, 19 - 5.5 * k, 13.5 - 2 * k), bowl(0, 0.6, 0), 60, 0, cut); }
            case 409 -> new Shot(bowl(0, 0.75 + d * 0.012, 0).add(way(66 - d * 1.55, 7.4 - d * 0.008)), bowl(0, 1.9, 0), 52, 0, cut);
            case 410 -> { double k = smooth(Mth.clamp(d / 60.0, 0, 1)); yield new Shot(bowl(-1.5 + 0.7 * k, 1.35 + 0.2 * k, 6.6 - 1.7 * k), bowl(0, 1.95, 0), 42, 0, cut); }
            case 411 -> new Shot(bowl(1.3 - d * 0.012, 1.55 + y * 0.8, 5.6 - d * 0.006), bowl(0, 2.0 + y, 0), 44, 0, cut);
            case 412 -> new Shot(bowl(6.4 - d * 0.05, 7.6 + d * 0.02, -14.5 + d * 0.02), bowl(0, 2.9 + y * 0.6, 4), 62, 0, cut);
            case 413 -> new Shot(bowl(2.2 - d * 0.03, 0.4, 6.2 - d * 0.012), bowl(0, 2.1 + y, 0), 62, 0, cut);
            // in, on the breath
            case 414 -> { double k = Math.pow(Mth.clamp(d / 22.0, 0, 1), 1.6); yield new Shot(bowl(-0.4 + 0.3 * k, 1.75 + y, 6.4 - 2.3 * k), bowl(0, 2.0 + y, 0), 46 - 6 * (float) k, (float) (Math.sin(t * 2.2) * 0.5 * k), cut); }
            // and off our feet
            case 415 -> {
                double hit = since.applyAsDouble("serenade.last"), k = 1 - Math.pow(1 - Mth.clamp(hit / 11, 0, 1), 3);
                if (hit >= 0 && hit < 4) flashTarget = 0.85F * (float) (1 - hit / 4);
                yield new Shot(bowl(0.6, 0.9 + 0.62 * y, 4.9 + 2.3 * k + 0.02 * Math.max(0, hit)), bowl(0, 2.0 + y, 0), 80 - 16 * (float) k, (float) jolt(hit, 5, 16), cut);
            }
            case 416 -> new Shot(bowl(-19.5 + d * 0.06, 14.5 + d * 0.03, 18.5), bowl(1.5, 6.4, -2), 68, (float) jolt(d + 3, 1.2, 14), cut);
            // -- them
            case 417 -> new Shot(bowl(7.0 - d * 0.08, 8.7, 18.4 + d * 0.02), bowl(-2.5 - d * 0.05, 9.1, 25), 54, (float) (Math.sin(t * 2.1) * 0.5), cut, true);
            // over the hats of the ones who cannot stop playing: up at the back of him, and all of it beyond him
            case 418 -> new Shot(bowl(2.6 - d * 0.03, 4.6 + d * 0.006, -19.4), bowl(0, 4.4, 0), 66, (float) (Math.sin(t * 2.3) * 0.5), cut, true);
            // once round him, in the middle of it
            case 419 -> { double k = smooth(Mth.clamp(d / 56.0, 0, 1)); yield new Shot(bowl(0, 1.3 + 2.3 * k, 0).add(way(-56 + 78 * k, 10.4 - 1.6 * k)), bowl(0, y + 1.9, 0), 60 - 4 * (float) k, (float) (3 - 3 * k), cut); }
            case 420 -> new Shot(bowl(1.5, 0.8, 8.2 - d * 0.02), bowl(0, 2.0 + y * 0.7, 0), 52, (float) jolt(since.applyAsDouble("ascend.down"), 2.6, 10), cut);
            case 421 -> new Shot(bowl(-0.9 + d * 0.006, 1.45, 5.5 - d * 0.012), bowl(0, 1.95, 0), 44, 0, cut);
            case 422 -> {
                double hit = since.applyAsDouble("ascend.word"), k = 1 - Math.pow(1 - Mth.clamp(hit / 10, 0, 1), 3);
                if (hit >= 0 && hit < 4) flashTarget = 0.6F * (float) (1 - hit / 4);
                yield new Shot(bowl(0.7, 0.55, 7.4 + 4.6 * k - 0.012 * Math.max(0, hit)), bowl(0, 2.9 + 0.7 * k, 0), 70 - 8 * (float) k, (float) jolt(hit, 3.5, 14), cut);
            }
            // -- the guitar home
            case 423 -> new Shot(bowl(1.6 - d * 0.004, 1.45, 7.6 - d * 0.01), bowl(-0.2, 1.9, 0), 46, 0, cut);
            case 424 -> new Shot(bowl(6.0, 1.1, 5.4), bowl(-0.4, 2.3, -0.4), 52, 0, cut);
            // after it, over their heads, and down with it into his hands
            case 425 -> {
                double[] g = com.groid.papon.boss.GodScene.guitar(t);
                Vec3 hands = new Vec3(0, 2.1, -15.4), p = g == null ? hands : new Vec3(g[0], g[1], g[2]);
                double k = smooth(Mth.clamp(d / 16.0, 0, 1));
                yield new Shot(bowl(3.1, 1.9, -7.6 - 0.6 * k), bowl.add(p.lerp(hands, 0.35 + 0.65 * k)), 58, 0, cut);
            }
            case 426 -> new Shot(bowl(-1.5, 1.7, 6.6 - d * 0.014), bowl(0, 1.9, 0), 42, 0, cut);
            // -- a whistle
            case 427 -> new Shot(bowl(3.4, 1.55, 6.6 - d * 0.014), bowl(-0.1, 1.9, 0), 43, 0, cut);
            // out of the dark of the gate, and past us
            case 428 -> { double x = car == null ? -26 : Math.max(-26, car.mid().x), q = car == null || car.mid().x < -26 ? 0.2 : car.mid().z; yield new Shot(bowl(-8.2, 0.8, 8.4), bowl(x, 1.35, q), 50, 0, cut); }
            case 429 -> new Shot(bowl(4.4 - d * 0.01, 1.2, 7.4), bowl(-2.0, 1.45, 0.6), 60, 0, cut);
            // the bumper's own
            case 430 -> new Shot(bowl(1.5, 0.35, 6.2 - d * 0.006), bowl(-1.45, 0.62, 2.7), 46, 0, cut);
            case 431 -> new Shot(bowl(0.0, 1.7, 6.8 - d * 0.012), bowl(-0.2, 1.9, 0), 42, 0, cut);
            // -- an upgrade
            case 432 -> new Shot(bowl(4.0 - d * 0.004, 1.3, 6.8 - d * 0.012), bowl(-0.75, 1.65, 0.8), 50, 0, cut);
            case 433 -> { double k = smooth(Mth.clamp((d - 4) / 18.0, 0, 1)); yield new Shot(bowl(1.6, 0.5, 9.0 + 0.8 * k), bowl(-0.9 + 0.2 * k, 1.5 + 1.0 * k, 0.3), 58, 0, cut); }
            case 434 -> new Shot(bowl(-4.4 + d * 0.006, 1.2, 7.4 - d * 0.03), bowl(-0.75, 2.6, 0.1), 54, jolt(t), cut);
            case 435 -> new Shot(bowl(1.0, 1.7, 6.6 - d * 0.02), bowl(-0.4, 1.9, 0.4), 43, 0, cut);
            // it is coming out between his fingers, and it lights his face
            case 436 -> new Shot(bowl(-2.6 + d * 0.02, 1.35, 5.2 - d * 0.03), bowl(-0.55, 1.95, 0.8), 46, (float) (Math.sin(t * 2.4) * 0.05 * d), cut);
            case 437 -> { double k = smooth(Mth.clamp((d - 2) / 13.0, 0, 1)); yield new Shot(bowl(-3.0, 0.55, 8.2 + 0.6 * k), bowl(-0.5 + 0.6 * k, 2.2 + 5.0 * k, -2.2 * k), 62 + 6 * (float) k, 0, cut); }
            // up there with it: half way round while they hit it
            case 438 -> {
                double k = d / 42.0, hit = 100;
                for (int n = 1; n <= 4; n++) if (since.applyAsDouble("crush.bolt" + n) >= 0) hit = since.applyAsDouble("crush.bolt" + n);
                if (hit < 2) flashTarget = 0.34F;
                yield new Shot(bowl.add(top).add(0, 1.4 - 3.0 * k, 0).add(way(66 - 74 * k, 9.6 - 1.0 * k)), bowl.add(top), 56, (float) (4 - 6 * k + jolt(hit, 2.4, 7)), cut);
            }
            // straight down its lamps
            case 439 -> { double on = since.applyAsDouble("crush.lamps"); yield new Shot(bowl.add(top).add(1.5 - d * 0.02, -2.6, 8.6 - d * 0.03), bowl.add(top).add(0, -0.1, 0), 34 + 5 * (float) Math.exp(-Math.max(0, on) * 0.4), (float) jolt(on, 1.2, 8), cut); }
            case 440 -> { double k = Mth.clamp((d - 1) / 11.0, 0, 1); yield new Shot(bowl(-3.4, 0.6, 7.8), bowl(0, 9.5 - 7.3 * k * k, -4.6), 66, 0, cut); }
            // he does not turn round
            case 441 -> {
                if (t < 4) flashTarget = 0.7F * (1 - t / 4F);
                yield new Shot(bowl(0.8, 0.9, 8.0 + 0.10 * d), bowl(0, 2.7, -1), 60, (float) jolt(d, 5, 13), cut);
            }
            // -- and in with the new
            case 442 -> new Shot(bowl(4.7, 0.5, -3.1), bowl(0.9, 0.85, -6.3), 56, (float) (Math.sin(t * 2.6) * 0.7), cut);
            case 443 -> { Vec3 c = car.mid(); yield new Shot(bowl(-4.4, 0.5, 5.8), bowl.add(c.lerp(new Vec3(0, 1.6, 0), 0.42 - 0.014 * d)), 64, (float) (Math.sin(t * 2.3) * 0.5), cut); }
            // off its back wheel, in what is coming off it; its nose at him, and he has not opened his eyes
            case 444 -> {
                Vec3 now = com.groid.papon.boss.GodScene.car(s, t).mid(), was = com.groid.papon.boss.GodScene.car(s, t - 1).mid(), go = now.subtract(was).multiply(1, 0, 1).normalize(), out = now.multiply(1, 0, 1).normalize();
                yield new Shot(bowl.add(now).add(go.scale(-1.6 - 0.05 * d)).add(out.scale(5.6)).add(0, 1.25, 0), bowl.add(now.lerp(new Vec3(0, 2.4, 0), 0.3)), 62, (float) (-5 + Math.sin(t * 2.5) * 0.5), cut);
            }
            // what it is drawing, with him in the middle of it
            case 445 -> new Shot(bowl(0, 21.5 - d * 0.06, 8.5), bowl(0, 0, -0.4), 62, (float) (-9 + d * 0.75), cut);
            // he can hear where it is
            case 446 -> new Shot(bowl(-1.0 + d * 0.02, 1.35, 6.2 - d * 0.01), bowl(0, 1.95, 0), 48, 0, cut);
            // and the smoke goes over us
            case 447 -> { double hit = since.applyAsDouble("showcar.stop"); yield new Shot(bowl(4.0 - 0.02 * d, 0.55, 11.2 - 0.03 * d), bowl(-1.0, 1.35, 1.0), 56, (float) (hit < 0 ? Math.sin(t * 2.3) * 0.5 : jolt(hit, 2.2, 9)), cut); }
            case 448 -> new Shot(bowl(5.2 - d * 0.006, 1.15, 7.4 - d * 0.014), bowl(-1.15, 1.45, 1.6), 50, 0, cut);
            case 449 -> new Shot(bowl(-7.0 + d * 0.05, 0.45, -2.6), bowl(-1.9, 1.35, 2.6), 62, (float) jolt(since.applyAsDouble("showcar.glow"), 1.6, 9), cut);
            case 450 -> new Shot(bowl(3.4 - d * 0.03, 0.7, 12.4 - d * 0.02), bowl(-1.0, 4.0, -0.5), 66, 0, cut);
            case 451 -> new Shot(bowl(1.2, 1.6, 6.8 - d * 0.012), bowl(-0.75, 1.6, 0.6), 46, 0, cut);
            // -- well?
            case 452 -> new Shot(bowl(1.5 - d * 0.008, 1.55, -7.4 + d * 0.012), bowl(0, 1.95, 0), 48, 0, cut);
            // the one he is looking at; what he has to say to them; all thirteen of them, hearing it
            case 453 -> new Shot(bowl(1.15 - d * 0.008, 2.75, -10.7 - d * 0.03), bowl(0.0, 2.1, -15.4), 40, (float) (Math.sin(t * 2.6) * 0.35), cut);
            case 454 -> new Shot(bowl(-1.0 + d * 0.006, 1.05, -5.6 + d * 0.022), bowl(0, 2.05, 0), 44, 0, cut);
            case 455 -> new Shot(bowl(-1.6 + d * 0.03, 3.5, -8.6 - d * 0.04), bowl(0.1, 1.75, -16.2), 58, (float) (Math.sin(t * 2.6) * 0.3), cut);
            case 456 -> new Shot(bowl(-1.9, 0.6, -4.9 - d * 0.05), bowl(0, 2.05, 0), 62 + (float) Math.max(0, 8 - d), (float) (Math.sin(t * 2.3) * 3.4 * Math.max(0, 1 - d / 12)), cut);
            // all of them at once, into each other; and the maestro, his glasses
            case 457 -> new Shot(bowl(1.7 - d * 0.03, 3.1, -8.4 - d * 0.03), bowl(0.1, 1.75, -16.2), 56, (float) (Math.sin(t * 2.1) * 2 * Math.max(0, 1 - d / 6)), cut);
            default -> new Shot(bowl(-0.75, 2.35, -10.9 - 0.4 * smooth(Mth.clamp(d / 26, 0, 1))), bowl(0, 2.3, -15.4), 42, 0, cut);
        };
    }

    /** Scene 5 is on. */
    static boolean telling() { return active && subject instanceof PaponBossEntity b && com.groid.papon.boss.TaleScene.on(b.getBossState()); }

    /** The camera is where he sits, on whoever is behind him: he is left out of that one (BossRenderer). */
    public static boolean aside() { return active && aside(truckShot) && telling(); }

    public static boolean aside(int panel) { return panel == 547; }

    /** Scene 5's cuts, a panel each from 520 on. */
    private static final Up[] TALE = {new Up(BossState.P4_FALL, null, 0), new Up(BossState.P4_FALL, "land", 3), new Up(BossState.P4_FALL, "land", 26), new Up(BossState.P4_FALL, "look", -3), new Up(BossState.P4_FALL, "scar", -2), new Up(BossState.P4_FALL, "jaw", -6),
            new Up(BossState.P4_RISEUP, null, 0), new Up(BossState.P4_RISEUP, "cough", -2), new Up(BossState.P4_RISEUP, "howgot", -4), new Up(BossState.P4_IGNIS, null, 0), new Up(BossState.P4_IGNIS, "ignis", 38), new Up(BossState.P4_IGNIS, "toss", -3),
            new Up(BossState.P4_IGNIS, "askme", -6), new Up(BossState.P4_IGNIS, "smirk", -3), new Up(BossState.P4_IGNIS, "ofcourse", 40), new Up(BossState.P4_IGNIS, "throw", -5), new Up(BossState.P4_PROPHECY, null, 0), new Up(BossState.P4_PROPHECY, "years", 44),
            new Up(BossState.P4_PROPHECY, "stop1", -10), new Up(BossState.P4_PROPHECY, "throne", -6), new Up(BossState.P4_PROPHECY, "once", -8), new Up(BossState.P4_PROPHECY, "coupon_out", -6), new Up(BossState.P4_PROPHECY, "coupon", 18), new Up(BossState.P4_PROPHECY, "coupon", 46), new Up(BossState.P4_PROPHECY, "you", -1),
            new Up(BossState.P4_THRONE, null, 0), new Up(BossState.P4_THRONE, "moctezuma", 38), new Up(BossState.P4_THRONE, "moctezuma", 132), new Up(BossState.P4_THRONE, "moctezuma", 162), new Up(BossState.P4_THRONE, "gates", -2), new Up(BossState.P4_THRONE, "gold", -1),
            new Up(BossState.P4_THRONE, "city", -1), new Up(BossState.P4_THRONE, "seat", -1), new Up(BossState.P4_THRONE, "took", -1), new Up(BossState.P4_THRONE, "up", -12), new Up(BossState.P4_THRONE, "mistake", 33), new Up(BossState.P4_THRONE, "mistake", 76),
            new Up(BossState.P4_THRONE, "mistake", 123), new Up(BossState.P4_THRONE, "moon", 0), new Up(BossState.P4_THRONE, "moon", 46), new Up(BossState.P4_THRONE, "moonlit", -12), new Up(BossState.P4_THRONE, "prophecy", 28), new Up(BossState.P4_THRONE, "lunaknows", -10),
            new Up(BossState.P4_THRONE, "lunaknows", 13), new Up(BossState.P4_THRONE, "lunaknows", 54)};

    /**
     * Scene 5 (2026-12-24, the storyboard the user passed; boss/TaleScene has him by the tick): thrown over us; a stadium that is not breathing; the scar; his singer, who
     * cannot believe it, and his shades. Up; what he coughs up; "how I got this scar?". Whose head; the only thing he wants to know, and he knows; over his shoulder with it.
     * It lies in the sand and he walks off past it, to his band; and sits down on the edge of their stage, his throne over his head. A thumb at it, and no look; the throne:
     * "Not one time." A coupon; YOU. An old friend; his singer, listening; his gates, his gold, his city, his throne, on the word of each: what this one has to lose; and him,
     * by himself, under all of it. Down off it, and toward you; his eyes. The moon over the throne, dark; the day going out over his face; it lights, over it, over him; and
     * he turns round to look.
     */
    private static Shot taleShot(PaponBossEntity b, BossState s, int t) {
        bowl = arenaMiddle(b);
        int i = 0, from = 0;
        for (int k = 0; k < TALE.length; k++) {
            if (TALE[k].in != s) continue;
            int at = TALE[k].beat == null ? 0 : com.groid.papon.boss.TaleScene.at(TALE[k].beat) + TALE[k].after;
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        boolean cut = panel(520 + i);
        Vec3 down = bowl.add(com.groid.papon.boss.TaleScene.DOWN), at = bowl.add(com.groid.papon.boss.TaleScene.stand(s, t)), head = bowl.add(com.groid.papon.boss.TaleScene.LANDS), throne = b.throneSpot();
        return switch (truckShot) {
            // -- the blow
            case 520 -> new Shot(bowl(5.8, 0.35, 8.2), at.add(-0.3, 1.2, -0.5), 62, 4 + (t < 5 ? (float) Math.sin(t * 2.6) * 3 : 0), cut);
            case 521 -> { double k = Mth.clamp(d / 24, 0, 1); yield new Shot(down.add(-0.2, 9.8 - 2.4 * k, 2.4), down.add(0, 0.4, -1.1), 52, (float) (4 + k * 7), cut); }
            case 522 -> new Shot(bowl(12.5, 3.0, 17.5), bowl(2.6, 1.6, -2), 33, 0, cut, true);
            case 523 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); Vec3 c = scar(b, down.add(0, 1.0, 1.0)); double e = t - com.groid.papon.boss.TaleScene.at("rip"); yield new Shot(c.add(1.7 - 0.4 * k, 1.5 - 0.3 * k, 4.3 - 1.1 * k), c.add(0.1, 0.45, 0), 42, (float) (e >= 0 && e < 27 ? Math.sin(t * 2.7) * 1.6 * Math.max(0, 1 - e % 9 / 5) : 0), cut); }
            case 524 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(down.add(2.9 - 0.4 * k, 1.5, 3.1 - 0.35 * k), down.add(-0.1, 1.5, 0), 44, 0, cut); }
            case 525 -> { double k = smooth(Mth.clamp((d - 4) / 40, 0, 1)); yield new Shot(bowl(1.25 - 0.5 * k, 2.6 - 0.1 * k, -10.4 - 0.6 * k), bowl(0, 2.25, -15.4), 40, 0, cut); }
            // -- up
            case 526 -> new Shot(down.add(-3.0, 0.6 + 0.012 * d, 7.4), down.add(-0.1, 1.6, 0), 50, 0, cut);
            case 527 -> new Shot(down.add(1.2, 0.5, 5.3), down.add(0.05, 1.35, 0.9), 46, 0, cut);
            case 528 -> { double k = smooth(Mth.clamp((d - 4) / 60, 0, 1)); yield new Shot(down.add(-1.9 + 0.3 * k, 0.6 + 0.1 * k, 5.9 - 1.0 * k), down.add(0, 1.9, 0), 44, 0, cut); }
            // -- whose it is
            case 529 -> { double k = smooth(Mth.clamp((d - 20) / 50, 0, 1)); yield new Shot(down.add(1.9 - 0.4 * k, 1.5 + 0.2 * k, 7.6 - 1.2 * k), down.add(-0.45 * k, 1.95 + 0.1 * k, 0.4), 46, 0, cut); }
            case 530 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(down.add(2.9 - 0.2 * k, 1.75, 4.3 - 0.3 * k), down.add(-0.4, 2.0, 0.3), 42, 0, cut); }
            case 531 -> new Shot(down.add(2.4, 0.75, 6.9 - d * 0.01), down.add(-0.35, 2.6, 0), 50, 0, cut);
            case 532 -> { double k = smooth(Mth.clamp((d - 4) / 44, 0, 1)); yield new Shot(down.add(3.5 - 0.5 * k, 1.6, 4.7 - 0.6 * k), down.add(0.05, 1.7, 0), 38, 0, cut); }
            case 533 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(down.add(-1.4 + 0.1 * k, 1.8, 5.5 - 0.5 * k), down.add(-0.7, 1.9, 0.4), 42, 0, cut); }
            case 534 -> { double k = smooth(Mth.clamp((d - 20) / 40, 0, 1)); yield new Shot(down.add(3.6 - 0.3 * k, 1.3, 5.7 - 0.4 * k), down.add(-0.15, 1.95, 0), 46, 0, cut); }
            case 535 -> { double hit = t - com.groid.papon.boss.TaleScene.at("thud"); yield new Shot(head.add(-3.3, 0.5, -2.2), head.lerp(down, 0.55).add(0.1, 1.3, 0), 56, hit >= 0 && hit < 6 ? (float) Math.sin(t * 2.6) * 1.8F : 0, cut); }
            // -- ten thousand years: it lies where it fell; he is coming, from where they stand; up on the edge of it, and all of that over him
            case 536 -> new Shot(head.add(-1.35 + d * 0.002, 0.55, 3.2), head.add(1.2, 1.35, -5.7), 52, 0, cut);
            case 537 -> new Shot(bowl(2.3, 3.0, -17.3), at.add(-0.5, 1.4, 0), 46, 0, cut, true);
            case 538 -> { double k = smooth(Mth.clamp((d - 8) / 90, 0, 1)); yield new Shot(bowl(0, 1.1, -0.2 - 1.2 * k), bowl(0, 6.0, -20), 60, 0, cut); }
            case 539 -> { double k = smooth(Mth.clamp(d / 80, 0, 1)); yield new Shot(at.add(2.8 - 0.35 * k, 1.5, 5.9 - 0.5 * k), at.add(0, 1.7, 0), 44, 0, cut); }
            case 540 -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(throne.add(2.1 - 0.5 * k, 0.5, 9.4 - 0.9 * k), throne.add(0, 1.35, 0), 45, 0, cut, true); }
            // -- a coupon
            case 541 -> { double k = smooth(Mth.clamp(d / 80, 0, 1)); yield new Shot(at.add(1.4 - 0.3 * k, 1.85, 5.6 - 0.5 * k), at.add(-0.5, 1.75, 0.3), 42, 0, cut); }
            case 542 -> { Vec3 q = paper(b, at); double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(q.add(0.55 - 0.2 * k, 0.3, 3.0 - 0.35 * k), q.add(0.1, 0.1, 0), 38, 0, cut); }
            case 543 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(at.add(-2.9 + 0.2 * k, 0.9, 7.2 - 0.6 * k), at.add(0, 1.55, 0), 42, 0, cut); }
            case 544 -> { double k = smooth(Mth.clamp(d / 5, 0, 1)); yield new Shot(at.add(1.0, 1.5, 6.0 - 0.55 * k - 0.003 * d), at.add(-0.55, 1.65, 0), 40, 0, cut); }
            // -- an old friend; and what each of his words is, here
            case 545 -> new Shot(bowl(5.4 - d * 0.006, 1.7, -8.3), bowl(0, 2.55, -12.9), 40, 0, cut);
            case 546 -> { double k = smooth(Mth.clamp(d / 96, 0, 1)); yield new Shot(at.add(-2.8 + 0.4 * k, 1.25, 5.4 - 0.8 * k), at.add(0.35, 1.65, -0.3), 42, 0, cut); }
            case 547 -> new Shot(bowl(-1.7 + d * 0.006, 2.4, -11.6), bowl(0.1, 2.3, -15.4), 40, 0, cut, true);
            case 548 -> { double k = smooth(Mth.clamp(d / 60, 0, 1)); yield new Shot(at.add(1.6 - 0.2 * k, 1.3, 5.0 - 0.4 * k), at.add(0, 1.75, 0), 38, 0, cut); }
            case 549 -> new Shot(bowl(-18.6 - d * 0.02, 1.4, 1.5), bowl(-29, 2.4, 0), 52, 0, cut, true);
            case 550 -> new Shot(bowl(0, 11.5 - d * 0.03, 6.6), bowl(0, 0, -0.4), 58, 0, cut, true);
            case 551 -> new Shot(bowl(-2.5 + d * 0.01, 9.4, 20.6), bowl(1.5, 8.8, 27), 46, 0, cut, true);
            case 552 -> new Shot(bowl(-3.4, 9.0, -15.5 - d * 0.015), bowl(0, 12.0, -25.5), 40, 0, cut, true);
            case 553 -> new Shot(bowl(3, 15 + d * 0.012, 24 + d * 0.01), bowl(0, 3, -14), 58, 0, cut, true);
            // -- on his feet
            case 554 -> new Shot(bowl(1.7, 0.95, -5.7), bowl(0, Mth.lerp(com.groid.papon.boss.TaleScene.ramp(t, com.groid.papon.boss.TaleScene.at("up"), com.groid.papon.boss.TaleScene.at("landed") + 6), 3.0, 2.5), -11.4), 48, 0, cut);
            case 555 -> new Shot(at.add(-1.5, 0.75, 6.3), at.add(0.1, 2.35, 0), 52, 0, cut);
            case 556 -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield new Shot(at.add(1.7 - 0.2 * k, 1.75, 5.4 - 0.5 * k), at.add(0, 1.85, 0), 40, 0, cut); }
            case 557 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(at.add(0, 2.3, 4.3 - 0.35 * k), at.add(0, 2.25, 0), 29, 0, cut); }
            // -- and there it is
            case 558 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(bowl(0, 9.4 - 0.5 * k, 2.0), bowl(0, 27.5 + 1.5 * k, -42), 64, 0, cut, true); }
            case 559 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(at.add(1.9 - 0.3 * k, 1.35, 5.6 - 0.5 * k), at.add(0, 1.85, 0), 42, 0, cut); }
            case 560 -> new Shot(bowl(0, 0.7, 19.6 - d * 0.008), bowl(0, 11.0, -12), 66, 0, cut, true);
            case 561 -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield new Shot(at.add(-1.7 + 0.2 * k, 1.25, 5.2 - 0.4 * k), at.add(0, 1.85, 0), 40, 0, cut); }
            case 562 -> new Shot(bowl(4.0, 1.3, 6.0 - d * 0.006), bowl(0, 2.7, 0.6), 48, 0, cut);
            case 563 -> new Shot(bowl(-2.5, 1.2, -3.6 + d * 0.004), bowl(0, 2.15, 1), 44, 0, cut);
            default -> new Shot(bowl(2.6, 0.5, 13.4 + d * 0.012), bowl(0.5, 10.6, -14), 66, 0, cut, true);
        };
    }

    private static final Up[] GUARDIAN = {new Up(BossState.P4_BRETHREN, null, 0), new Up(BossState.P4_BRETHREN, "sisters", -4), new Up(BossState.P4_BRETHREN, "people", -5),
            new Up(BossState.P4_BRETHREN, "alone", -3), new Up(BossState.P4_BRETHREN, "alone", 34), new Up(BossState.P4_BRETHREN, "ask", -4),
            new Up(BossState.P4_BRETHREN, "hearts", -4), new Up(BossState.P4_BRETHREN, "yours", -3), new Up(BossState.P4_BRETHREN, "strength", -3),
            new Up(BossState.P4_BRETHREN, "turn", -9), new Up(BossState.P4_BRETHREN, "turn", 22), /* (soulsPicture has these five) */ new Up(BossState.P4_SOULS, null, 0), new Up(BossState.P4_SOULS, null, 0),
            new Up(BossState.P4_SOULS, null, 0), new Up(BossState.P4_SOULS, null, 0), new Up(BossState.P4_SOULS, null, 0), new Up(BossState.P4_SOULS, "band", 0),
            new Up(BossState.P4_SOULS, "band", their(1)), new Up(BossState.P4_SOULS, "band", their(2)), new Up(BossState.P4_SOULS, "band", their(3)), new Up(BossState.P4_SOULS, "band", their(4)), new Up(BossState.P4_SOULS, "singer", 0),
            new Up(BossState.P4_SOULS, "singer", 30), new Up(BossState.P4_SOULS, "nod2", -16), new Up(BossState.P4_SOULS, "last", -14), new Up(BossState.P4_SOULS, "shut", -3),
            new Up(BossState.P4_SOULS, "zoom", 0), new Up(BossState.P4_HALFBAKED, null, 0), new Up(BossState.P4_HALFBAKED, "streaks", -6),
            new Up(BossState.P4_HALFBAKED, "eyes", -6), new Up(BossState.P4_HALFBAKED, "petals", -10), new Up(BossState.P4_HALFBAKED, "flash", 0),
            new Up(BossState.P4_HALFBAKED, "crowd", 0), new Up(BossState.P4_HALFBAKED, "hyped", 0), new Up(BossState.P4_HALFBAKED, "kneel", 0),
            new Up(BossState.P4_HALFBAKED, "back", 0), new Up(BossState.P4_HALFBAKED, "rises", -2), new Up(BossState.P4_HALFBAKED, "smirk6", -10),
            new Up(BossState.P4_BOW, null, 0), new Up(BossState.P4_BOW, null, 34), new Up(BossState.P4_BOW, null, 58), new Up(BossState.P4_BOW, null, com.groid.papon.boss.GuardianScene.BOW_HIT + 3), new Up(BossState.P4_BOW, "miren", -4),
            new Up(BossState.P4_BOW, "gape", -8), new Up(BossState.P4_BOW, "inside", 10), new Up(BossState.P4_SERPENTS, null, 0), new Up(BossState.P4_SERPENTS, "rumble", -2), new Up(BossState.P4_SERPENTS, "out1", -4), new Up(BossState.P4_SERPENTS, "out1", 26),
            new Up(BossState.P4_SERPENTS, "out1", 71), new Up(BossState.P4_SERPENTS, "kukul", -3), new Up(BossState.P4_SERPENTS, "out2", -3), new Up(BossState.P4_SERPENTS, "out2", 31), new Up(BossState.P4_SERPENTS, "over", -2), new Up(BossState.P4_SERPENTS, "around", -38),
            new Up(BossState.P4_SERPENTS, "around", -2), new Up(BossState.P4_SERPENTS, "meet", -2), new Up(BossState.P4_SERPENTS, "plunge", -4), new Up(BossState.P4_TALKING, null, 0), new Up(BossState.P4_TOBAND, null, 0),
            new Up(BossState.P4_TOBAND, "huesos", -4), new Up(BossState.P4_TOBAND, "bump", -5), new Up(BossState.P4_TOBAND, "ultima", -3), new Up(BossState.P4_TOBAND, "ultima", 32), new Up(BossState.P4_TOBAND, "comes", -3),
            new Up(BossState.P4_TOBAND, "comes", 44), new Up(BossState.P4_HONOR, null, 0), new Up(BossState.P4_HONOR, "been", 8), new Up(BossState.P4_HONOR, "need", -6), new Up(BossState.P4_HONOR, "farewell_a", -5),
            new Up(BossState.P4_HONOR, "farewell_b", -4), new Up(BossState.P4_HONOR, "hug", -8), new Up(BossState.P4_HONOR, "ven", -8), new Up(BossState.P4_HONOR, "quiero", -12), new Up(BossState.P4_HONOR, "leads", -14),
            new Up(BossState.P4_HONOR, "orgullo", -4), new Up(BossState.P4_HONOR, "maestro", -8), new Up(BossState.P4_HONOR, "nod", -4), new Up(BossState.P4_HONOR, "solo", -2), new Up(BossState.P4_HONOR, "solo", 38),
            new Up(BossState.P4_HONOR, "song", -4), new Up(BossState.P4_HONOR, "song", 22), new Up(BossState.P4_MUCHACHAS, null, 0), new Up(BossState.P4_MUCHACHAS, "rise", -4), new Up(BossState.P4_MUCHACHAS, "half", -4), new Up(BossState.P4_MUCHACHAS, "middle", -5),
            new Up(BossState.P4_MUCHACHAS, "step", -4), new Up(BossState.P4_MUCHACHAS, "twirl", -6), new Up(BossState.P4_MUCHACHAS, "never", -2), new Up(BossState.P4_MUCHACHAS, "lead", 44),
            new Up(BossState.P4_MUCHACHAS, "dip", -4), new Up(BossState.P4_GOODTIME, null, 0), new Up(BossState.P4_GOODTIME, "erupt", -2), new Up(BossState.P4_GOODTIME, "show", -3)};

    /**
     * Scene 6 (2026-12-24; boss/GuardianScene has him by the tick, client/GuardianFx the souls, the dark, all of it): he can hardly say it, and what it does to them; he asks, closer
     * and lower and louder; the moon hears him. The stands, frightened; theirs go; in him. The band, a face to a shot, quicker and quicker; and the one who leads them, who looks him
     * in the eye. In at his face, fast, and black: his heart. Light finds somebody there. Eyes; shut; it stops. Eyes. ALL OF IT, and it throws you up the house; out of their
     * minds; his band. One knee; his back; his wings; up; and at us. The bow; the string; away; it opens its mouth; "Miren... la luna"; eyes in it. Out they come, a name each; over the house; round all of it, till they meet; "Come down..."; down on the back of one. "Now
     * we're TALKING!" His band, getting each other ready, and the one who does not; over to them; "one last song"; their goodbyes, and what they hold on to; what he says to them; what
     * they do; and he plays, on his own; brass. "Hey!"; up they come, and out between them; the middle of it, and her; round under his hand; "a DANCE"; down. "Come on!"; the house; his eyes.
     */
    private static Shot guardianShot(PaponBossEntity b, BossState s, int t) { return shaken(guardianPicture(b, s, t), com.groid.papon.boss.GuardianScene.quake(s, t), t); }

    /** A picture with the ground going under it (0..1): the way it looks jumps about, less through a long lens, and it rolls. */
    private static Shot shaken(Shot q, float much, int t) {
        if (much <= 0.01F) return q;
        Vec3 way = q.lookAt.subtract(q.eye), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way).normalize();
        double far = way.length() * much * 0.034 * Math.min(1, q.fov / 55), x = Math.sin(t * 2.6) + 0.6 * Math.sin(t * 4.3 + 1), y = Math.cos(t * 3.1 + 0.4) + 0.6 * Math.sin(t * 5.2);
        return new Shot(q.eye.add(side.scale(0.05 * much * y)).add(up.scale(0.05 * much * x)), q.lookAt.add(side.scale(far * 0.6 * x)).add(up.scale(far * y)), q.fov, q.roll + much * 1.5F * (float) Math.sin(t * 2.3), q.cut, q.free);
    }

    /** The stands' souls, a shot from each of these ticks. */
    private static final int[] TAKEN = {0, 30, 62, 94, 142, 174, 222, com.groid.papon.boss.GuardianScene.STANDS_END + 10, com.groid.papon.boss.GuardianScene.GIVEN};

    /**
     * They look at one another; a whole house on its feet and nowhere to go; the first of them, right in front of us; from behind him, out of every row there is; along the front of them
     * as they hold on; from the top of the bowl, all of them, round and round and in; what it does to him; what is left sitting there; and him, with them burning in him.
     */
    private static Shot soulsPicture(PaponBossEntity b, int t) {
        int i = 0;
        for (int k = 0; k < TAKEN.length; k++) if (t >= TAKEN[k]) i = k;
        double d = t - TAKEN[i], w = Math.sin(t * 0.9) * 0.5;
        boolean cut = panel(694 + i);                 // (after the last of GUARDIAN's)
        Vec3 at = bowl.add(com.groid.papon.boss.GuardianScene.stand(BossState.P4_SOULS, t));
        return switch (i) {
            case 0 -> new Shot(bowl(10.0 + d * 0.022, 8.7, 16.4), bowl(11.9 + d * 0.022, 7.7, 21.7), 36, 0, cut, true);
            case 1 -> new Shot(bowl(-7 + d * 0.10, 7.6, 12.5), bowl(-17 + d * 0.16, 10.5, 25), 62, 0, cut, true);
            case 2 -> new Shot(bowl(18.3 + d * 0.02, 9.6, 13.0), bowl(21.9 + d * 0.02, 8.6, 18.0), 34, 0, cut, true);
            case 3 -> { double k = smooth(Mth.clamp(d / 48, 0, 1)); yield new Shot(bowl(-3.6 + 2.0 * k, 1.0 + 0.9 * k, -7.4 - 2.6 * k), bowl(0.4, 5.6 + 1.6 * k, 6), 76, (float) w, cut, true); }
            case 4 -> { double q = Math.toRadians(126 - d * 1.2); yield new Shot(bowl(Math.cos(q) * 25.5, 9.3, Math.sin(q) * 19), bowl(Math.cos(q - 0.24) * 31.5, 9.0, Math.sin(q - 0.24) * 25), 58, (float) (w - 2), cut, true); }
            case 5 -> { double k = smooth(Mth.clamp(d / 52, 0, 1)), q = Math.toRadians(20 + d * 0.8); yield new Shot(bowl(Math.cos(q) * (17 - 3 * k), 31 - 5 * k, Math.sin(q) * (17 - 3 * k)), bowl(0, 4, 0), 76, 0, cut, true); }
            case 6 -> { double k = smooth(Mth.clamp(d / 38, 0, 1)); yield new Shot(at.add(-1.9 + 0.7 * k, -0.7, 5.6 - 1.3 * k), at.add(0, 1.75, 0), 54, (float) (w * 2 + 2), cut, true); }
            case 7 -> new Shot(bowl(7.9 + d * 0.02, 8.7, 17.0), bowl(9.3 + d * 0.02, 7.7, 22.4), 34, 0, cut, true);
            default -> { double k = smooth(Mth.clamp(d / 48, 0, 1)); yield new Shot(at.add(-2.4 + 0.8 * k, 0.9, 7.6 - 1.4 * k), at.add(0, 1.9, 0), 48, 0, cut); }
        };
    }

    private static Shot guardianPicture(PaponBossEntity b, BossState s, int t) {
        bowl = arenaMiddle(b);
        if (s == BossState.P4_SOULS && t < com.groid.papon.boss.GuardianScene.at("band")) return soulsPicture(b, t);
        int i = 0, from = 0;
        for (int k = 0; k < GUARDIAN.length; k++) {
            if (GUARDIAN[k].in != s) continue;
            int at = (GUARDIAN[k].beat == null ? 0 : com.groid.papon.boss.GuardianScene.at(GUARDIAN[k].beat)) + GUARDIAN[k].after;
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        boolean cut = panel(600 + i);
        Vec3 at = bowl.add(com.groid.papon.boss.GuardianScene.stand(s, t)), moon = b.moonPos();
        Vec3 up = bowl(0, com.groid.papon.boss.GuardianScene.LIFT, 1), band = bowl.add(com.groid.papon.boss.GuardianScene.BAND);
        return switch (truckShot) {
            // -- "My brothers..."
            case 600 -> { double k = smooth(Mth.clamp((d - 14) / 60, 0, 1)); yield new Shot(bowl(1.9 - 0.7 * k, 1.35, 8.6 - 1.7 * k), bowl(0, 2.0, 1), 48, 0, cut); }
            case 601 -> new Shot(bowl(-0.9 + d * 0.022, 8.75, 17.7), bowl(0.6 + d * 0.022, 7.75, 23.5), 36, 0, cut, true);
            case 602 -> { double k = smooth(Mth.clamp(d / 54, 0, 1)); yield new Shot(bowl(0.8 - 0.25 * k, 1.75, 6.3 - 0.9 * k), bowl(0.05, 1.9, 1), 36, 0, cut); }
            case 603 -> new Shot(bowl(-3.0 + d * 0.006, 0.8, 5.4), bowl(0, 1.75, 1.2), 42, 0, cut);
            case 604 -> new Shot(bowl(-6.6 + d * 0.02, 3.3, -9.8), bowl(-4.4 + d * 0.02, 2.7, -16.6), 40, 0, cut, true);
            // -- and he asks
            case 605 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(bowl(-1.5 + 0.5 * k, 0.9, 7.0 - 1.4 * k), bowl(0, 2.0, 1), 42, 0, cut); }
            case 606 -> new Shot(bowl(2.6, 0.9, 6.6 - d * 0.03), bowl(-0.35, 2.15, 1), 46, -3, cut);
            case 607 -> new Shot(bowl(-2.0 + d * 0.016, 1.3, -6.6 + d * 0.02), bowl(0.6, 4.7, 9), 64, 2, cut, true);
            case 608 -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield new Shot(bowl(0.8 - 0.3 * k, 0.35, 6.4 - 1.2 * k), bowl(0.05, 3.5, 0.6), 58 + (float) (4 * k), 0, cut, true); }
            // -- it hears him
            case 609 -> new Shot(bowl(0, 13.5, 13), moon, 25 - (float) (d * 0.06), 0, cut, true);
            case 610 -> { double k = smooth(Mth.clamp(d / 30, 0, 1)); yield new Shot(bowl(13.0 - 1.5 * k, 9.5, 14.0), bowl(-2.5, 2.4, -3.0), 58, 0, cut, true); }
            // -- them
            // -- his band, a face at a time
            // -- a trumpet, Gordo, the last of the coro: scared, at the man beside him, back at Papon, and it is torn out of him
            case 616, 618, 620 -> {
                com.groid.papon.boss.BandRole r = truckShot == 616 ? com.groid.papon.boss.BandRole.TRUMPET_1 : truckShot == 618 ? com.groid.papon.boss.BandRole.GUITARRON : com.groid.papon.boss.BandRole.CORO_3;
                Vec3 p = one(b, r);
                double since = t - com.groid.papon.boss.GuardianScene.soulAt(r.ordinal());
                // (it lifts him off his heels, and the camera with him; and he drops)
                double lift = 0.32 * smooth(Mth.clamp(since / 3, 0, 1)) - 0.30 * smooth(Mth.clamp((since - 7) / 6, 0, 1));
                if (truckShot == 618) yield new Shot(p.add(0.5, 1.75 + 0.4 * lift, 2.5 - d * 0.008), p.add(0, 1.25 + lift, 0), 56, 0, cut, true);
                double g = truckShot == 616 ? 1 : -1;
                yield new Shot(p.add(0.55 * g, 1.42 + 0.4 * lift, 2.15 - d * 0.008), p.add(0.18 * g, 1.14 + lift, 0), truckShot == 616 ? 65 : 60, 0, cut, true);
            }
            // the violins, along them as they go
            case 617 -> new Shot(bowl(-5.6 + d * 0.022, 2.7, -12.0), bowl(-5.3 + d * 0.012, 2.15, -17), 38, 0, cut, true);
            // the rest of them, all round the one who does not move
            case 619 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(bowl(6.0 - 0.9 * k, 3.1, -11.2 - 0.5 * k), bowl(0.8, 2.6, -19.5), 46, 0, cut, true); }
            // -- and the one who leads them
            case 621 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(6.4 - 0.4 * k, 2.4, -11.9), bowl(0, 2.35, -12.5), 52, 0, cut, true); }
            case 622 -> { double k = smooth(Mth.clamp(d / 60, 0, 1)); yield new Shot(bowl(0.7 - 0.2 * k, 2.35, -11.6 - 0.8 * k), bowl(0, 2.3, -15.4), 34, 0, cut, true); }
            case 623 -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield new Shot(bowl(-1.0 + 0.25 * k, 2.35, -14.3 + 0.35 * k), at.add(0, 1.9, 0), 36, 0, cut); }
            case 624 -> new Shot(bowl(-6.4 + d * 0.012, 2.6, -11.4), bowl(0, 2.45, -12.7), 50, 0, cut, true);
            case 625 -> { double k = smooth(Mth.clamp(d / 33, 0, 1)); yield new Shot(bowl(0.75 - 0.65 * k, 2.5, -14.5 + 0.2 * k), at.add(0, 1.9, 0), 38, 0, cut); }
            case 626 -> { double k = Mth.clamp(d / 13, 0, 1); yield new Shot(bowl(0.1 * (1 - k), 2.5 + 0.55 * k * k, -14.3 + 2.3 * k * k), at.add(0, 1.9 + 0.55 * k * k, 0), 38 - (float) (6 * k * k), 0, false); }
            // -- black
            case 627 -> new Shot(bowl(0, 2.1, 9.5), bowl(0, 2.0, 1), 46, 0, cut, true);
            case 628 -> { double k = smooth(Mth.clamp(d / 116, 0, 1)); yield new Shot(bowl(-1.2 + 1.6 * k, 1.7, 9.6 - 1.5 * k), bowl(0, 1.85, 1), 46, 0, cut, true); }
            case 629 -> { double k = smooth(Mth.clamp(d / 120, 0, 1)); yield new Shot(bowl(0, 2.6, 6.6 - 1.0 * k), bowl(0, 2.6, 1), 34, 0, cut, true); }
            case 630 -> { double k = smooth(Mth.clamp(d / 130, 0, 1)); yield new Shot(bowl(0, 2.9, 6.3 - 0.9 * k), bowl(0, 2.9, 1), 37, 0, cut, true); }
            // -- and all of it: it throws you back up the house
            case 631 -> { double k = 1 - Math.pow(1 - Mth.clamp(d / 54, 0, 1), 3); yield new Shot(bowl(1.5 + 6.5 * k, 2.2 + 10.8 * k, 11 + 27 * k), bowl(0, 3.2 + 8.0 * k, -3 - 6 * k), 72, d < 20 ? (float) Math.sin(t * 2.3) * (float) (2.4 - d * 0.12) : 0, cut, true); }
            case 632 -> new Shot(bowl(9.6 + d * 0.05, 8.2, 38.4), bowl(11.8 + d * 0.05, 9.9, 45), 50, (float) Math.sin(t * 0.9) * 0.6F, cut, true);
            case 633 -> new Shot(bowl(5.6 - d * 0.02, 2.5, -29.6), bowl(-0.6, 2.0, -37.6), 52, 0, cut, true);
            // -- him
            case 634 -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(bowl(3.0 - 1.9 * k, 0.8 + 0.3 * k, 10.6 - 4.0 * k), bowl(0, 1.75, 1), 48, 0, cut, true); }
            case 635 -> { double k = smooth(Mth.clamp(d / 32, 0, 1)), q = smooth(Mth.clamp((d - 30) / 46, 0, 1)); yield new Shot(bowl(1.9 - 1.1 * k - 0.8 * q, 0.9 + 1.7 * k + 0.7 * q, -5.0 - 0.6 * k - 6.4 * q), bowl(0, 1.4 + 0.9 * k + 0.8 * q, 1), 48 + (float) (8 * q), 0, cut, true); }
            case 636 -> { double k = smooth(Mth.clamp((d - 6) / 40, 0, 1)); yield new Shot(bowl(-4.4 + 0.6 * k, 0.9, 10.4), bowl(0, 2.0 + 1.0 * k, 1), 52, 0, cut, true); }
            case 637 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(bowl(0.9 - 0.4 * k, 1.95, 8.6 - 1.5 * k), bowl(0, 2.05, 1), 36, 0, cut); }
            // -- the bow
            case 638 -> { double q = smooth(Mth.clamp(d / 30, 0, 1)); yield new Shot(bowl(6.4 + 0.4 * q, 1.7, -4.2 + 2.6 * q), bowl(0, 2.6, 0.8), 52, 0, cut); }
            case 639 -> { double q = smooth(Mth.clamp(d / 24, 0, 1)); yield new Shot(bowl(6.5 - 0.4 * q, 4.3 - 0.2 * q, 4.1 - 0.4 * q), bowl(0.4, 2.65, 0.6), 48, 0, cut); }
            case 640 -> new Shot(bowl(7.0, 0.4, 6.6 + d * 0.012), bowl(3.9, 4.6, -2), 62, 0, cut, true);
            // it opens its mouth; what they can say about it; him, before it; and there is somebody in there
            case 641 -> { double k = smooth(Mth.clamp((d - 30) / 40, 0, 1)); yield new Shot(bowl(0, 13.5, 13), moon.add(0, -5 * k, 0), 28 - (float) (d * 0.03), 0, cut, true); }
            case 642 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(-9.4 + 0.25 * k, 1.9, -39.9), bowl(-6.4, 2.35, -38.5), 46, 0, cut, true); }
            case 643 -> new Shot(bowl(-4.8, 0.8, 8.6 - d * 0.012), bowl(-2.2, 9.2, -10), 70, 0, cut, true);
            case 644 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(bowl(0, 13.5, 13), bowl.add(com.groid.papon.boss.GuardianScene.MOUTH).add(0, 1.5, 0), (float) (17 - 5.5 * k), 0, cut, true); }
            // -- what comes out of it: the first of their names, and there it is; the house; the other name, and there it is, and the first of them over all of it
            case 645 -> { double k = smooth(Mth.clamp(d / 24, 0, 1)); yield new Shot(bowl(-1.7 + 0.2 * k, 0.9, -5.6 + 0.5 * k), bowl(0, 3.1, 1), 52, 0, cut); }
            // it is coming: what lies on the sand jumps, and he stands there. Over the rim of the house, as if it sat on it, the moon; and something comes out of it, slowly, and it does not
            // stop coming. From under it: it looks at you; and says so
            case 646 -> { double q = smooth(Mth.clamp(d / 36, 0, 1)); yield new Shot(bowl(2.6 - 0.5 * q, 0.32, 9.6 - 0.8 * q), bowl(0.1, 3.4, -4), 58, 0, cut, true); }
            case 647 -> { double q = smooth(Mth.clamp(d / 32, 0, 1)); yield new Shot(bowl(-9.5, 1.2, 12), bowl.add(com.groid.papon.boss.GuardianScene.MOUTH).add(0, -3 + 3 * q, 0), (float) (31 - 6 * q), 0, cut, true); }
            case 648 -> {
                double q = smooth(Mth.clamp(d / 22, 0, 1)), back = smooth(Mth.clamp((d - 18) / 8, 0, 1));
                Vec3 h = bowl.add(com.groid.papon.boss.GuardianScene.path(0).at(33));
                yield new Shot(h.add(-12.5 + 2.5 * q - 1.5 * back, -5.5 + 2.0 * q, 15 - 3 * q + 3 * back), h.add(0.5, -0.5, 1), (float) (48 + 6 * back), 0, cut, true);
            }
            // and it goes, over your head, and it goes on going
            case 649 -> { Vec3 h = bowl.add(com.groid.papon.boss.GuardianScene.path(0).at(66)); double q = smooth(Mth.clamp((d - 8) / 20, 0, 1)); yield new Shot(h.add(-4.5, -15, 5), h.add(-2.5 + 4 * q, 1.0 + 3.5 * q, -22), (float) (54 + 14 * q), 0, cut, true); }
            // the other name; and that one does not wait: out of there, and at you
            case 650 -> { double q = smooth(Mth.clamp(d / 24, 0, 1)); yield new Shot(bowl(4.6 - 0.2 * q, 0.8, 8.2 - 0.4 * q), bowl(2.2, 8.6, -10), 70, 0, cut, true); }
            case 651 -> { Vec3 h = bowl.add(com.groid.papon.boss.GuardianScene.path(1).at(57)); double q = smooth(Mth.clamp((d - 18) / 12, 0, 1)); yield new Shot(h.add(0.6, -2.2, 1.5), bowl.add(com.groid.papon.boss.GuardianScene.MOUTH).add(-6, 0.5 - 1.5 * q, 0), (float) (52 + 20 * q), 0, cut, true); }
            case 652 -> new Shot(bowl(9.9 + d * 0.04, 8.4, 38.6), bowl(12.0 + d * 0.04, 9.9, 45), 48, 0, cut, true);
            case 653 -> { double k = smooth(Mth.clamp(d / 42, 0, 1)); yield new Shot(bowl(96 - 5 * k, 61 - 3 * k, 72 + 4 * k), bowl(34 - 8 * k, 40, -16 + 8 * k), 68, 0, cut, true); }
            case 654 -> new Shot(bowl(1.0 - d * 0.004, 2.5, -37.4), bowl(-1.5, 3.7, -41), 50, 0, cut, true);
            // round and round, from over all of it, till they meet
            case 655 -> { double k = smooth(Mth.clamp(d / 74, 0, 1)); yield new Shot(bowl(0, 132 - 14 * k, -112 + 10 * k), bowl(0, 20, 5 + 6 * k), 68, 0, cut, true); }
            case 656 -> { double k = smooth(Mth.clamp(d / 66, 0, 1)); yield new Shot(bowl(-1.5 + 0.25 * k, 1.5, -6.2 + 1.3 * k), bowl(0, 2.6, 1), 42, 0, cut); }
            case 657 -> {
                // on the second of them, behind its head, and down
                com.groid.papon.boss.SerpentPath p = com.groid.papon.boss.GuardianScene.path(1);
                double f = com.groid.papon.boss.GuardianScene.run(1, com.groid.papon.boss.GuardianScene.flown(1, s, t));
                yield new Shot(bowl.add(p.at(f - 44)).add(0, 17, 0), bowl.add(p.at(f + 20)).add(0, 2, 0).lerp(bowl(0, 4, 0), 0.3), 62, 0, cut, true);
            }
            case 658 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(bowl(-8.0 + 0.8 * k, 0.7, 2.7 - 0.2 * k), bowl(0, 5.0, 0.8), 62, 0, cut); }
            // -- his band, and what is left in them: born for this; to the BONES; into each other; the last one; and the one who leads them has not moved; and he comes
            case 659 -> new Shot(bowl(-3.1 - d * 0.004, 4.35, -35.2), bowl(-4.5, 2.95, -41), 34, 0, cut, true);
            case 660 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(bowl(-4.2 - 0.12 * k, 4.0, -38.2 - 0.2 * k), bowl(-4.75, 2.78, -41), 43, 0, cut, true); }
            case 661 -> new Shot(bowl(-3.2, 4.4, -34.6), bowl(-4.5, 3.3, -41), 31, d > 4 && d < 9 ? (float) Math.sin(t * 2.3) * 1.4F : 0, cut, true);
            case 662 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(0.2 + 0.2 * k, 3.4, -38.4), bowl(3.5, 3.6, -41), 54, 0, cut, true); }
            case 663 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(-1.3 + 0.1 * k, 2.2, -31.6 - 0.7 * k), bowl(0.1, 2.75, -38), 50, 0, cut, true); }
            case 664 -> new Shot(bowl(2.3, 3.5, -39.7 + d * 0.012), at.add(0, 2.0, 0).lerp(bowl(0, 2.0, -26), 0.6), 46, 0, cut, true);
            case 665 -> new Shot(band.add(2.2, 1.7 + d * 0.004, -3.2), at.add(0, 2.3, 0), 46, 0, cut, true);
            case 666 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(band.add(7.2 - 0.8 * k, 2.2, -1.2), band.add(0, 2.5, -2.6), 50, 0, cut, true); }
            case 667 -> new Shot(band.add(-3.6 - d * 0.012, 1.5, -0.4), band.add(0.8, 2.0, -7.8), 56, 0, cut, true);
            case 668 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(band.add(-2.2 + 0.2 * k, 2.3, -4.0 + 0.2 * k), band.add(0, 2.08, 0), 49, 0, cut, true); }
            // goodbye: the one, and the other, and the two of them; Gordo; the trumpets; and he has not moved
            case 669 -> { double k = smooth(Mth.clamp(d / 74, 0, 1)); yield new Shot(bowl(-10.0 + 0.4 * k, 2.45, -35.9 - 0.1 * k), bowl(-5.6, 2.1, -37.7), 31, 0, cut, true); }
            case 670 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(-5.6 - 0.1 * k, 2.2, -33.6 - 0.25 * k), bowl(-6.35, 2.05, -38.4), 32, 0, cut, true); }
            case 671 -> { double k = smooth(Mth.clamp(d / 54, 0, 1)); yield new Shot(bowl(-9.0 + 0.45 * k, 2.2, -33.75 - 0.6 * k), bowl(-5.8, 2.1, -38), 29, 0, cut, true); }
            case 672 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(bowl(5.2 + 0.2 * k, 2.2, -32.2 - 0.5 * k), bowl(5.95, 2.1, -38), 29, 0, cut, true); }
            case 673 -> { double k = smooth(Mth.clamp(d / 58, 0, 1)); yield new Shot(bowl(-4.8 + 0.2 * k, 4.6 - 0.05 * k, -35.2 - 0.5 * k), bowl(-4.5, 2.95, -41), 24, 0, cut, true); }
            case 674 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(bowl(-2.9 + 0.3 * k, 2.6, -32.9), bowl(0.5, 2.85, -38.8), 60, 0, cut, true); }
            case 675 -> { double k = smooth(Mth.clamp(d / 84, 0, 1)); yield new Shot(bowl(-1.4 + 0.5 * k, 2.55, -32.9 - 0.7 * k), bowl(0.1, 2.35, -36.4), 41, 0, cut, true); }
            case 676 -> { double k = smooth(Mth.clamp(d / 56, 0, 1)); yield new Shot(bowl(-4.6 + 0.4 * k, 4.3, -31.6), bowl(0.3, 2.6, -38.9), 56, 0, cut, true); }
            case 677 -> { double k = smooth(Mth.clamp(d / 28, 0, 1)); yield new Shot(bowl(4.3 - 0.1 * k, 2.9, -28.2 - 0.2 * k), bowl(0.0, 2.6, -36), 30, 0, cut, true); }
            // his; on his own; and them, in the dark, and all those people
            case 678 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(bowl(1.5 - 0.3 * k, 1.9 + 0.35 * k, -33.6 - 0.1 * k), bowl(-0.05, 2.05 + 0.35 * k, -36.4), 40, 0, cut, true); }
            case 679 -> { double k = smooth(Mth.clamp(d / 36, 0, 1)); yield new Shot(bowl(2.4 - 0.3 * k, 3.7, -39.4 - 0.2 * k), bowl(-0.6, 3.1, -32), 58, 0, cut, true); }
            // the brass, over the fiddles' hats; and back and up, and the lamps come on
            case 680 -> { double k = smooth(Mth.clamp((d - 4) / 22, 0, 1)); yield new Shot(band.add(-3.4 - 0.9 * k, 4.2 + 0.3 * k, -5.4 + 1.6 * k), band.add(-3.2 + 0.8 * k, 3.5, -9.8), (float) (50 + 6 * k), 0, cut, true); }
            // and all of it: the lamps, the stands, and what goes round over them
            case 681 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(bowl(9 - 2 * k, 1.6 + 0.6 * k, -9 + 1.5 * k), bowl(-3, 15.5, -44), 74, 0, cut, true); }
            // -- the muchachas: out between them, to the middle of it; and one of them for him
            case 682 -> { double k = smooth(Mth.clamp(d / 50, 0, 1)); yield new Shot(at.add(-2.4, 1.5, 8.2 - 0.9 * k), at.add(0, 2.2, 0), 48, 0, cut); }
            case 683 -> new Shot(bowl(1.3, 0.9, -8.2 + d * 0.012), bowl(0.1, 3.0, -24), 60, 0, cut, true);
            case 684 -> { double k = smooth(Mth.clamp(d / 62, 0, 1)); yield new Shot(bowl(-10.5 + 4 * k, 7.2 - 2.2 * k, 14.5 - 2 * k), at.add(0, 2.0, 0).lerp(bowl(0, 2.2, -6), 0.45), 54, 0, cut, true); }
            case 685 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(bowl(1.6 - 0.3 * k, 1.2 + 0.2 * k, 10.4 - 0.8 * k), bowl(0.05, 2.0, 1), 40, 0, cut); }
            case 686 -> new Shot(bowl(-3.4 + d * 0.045, 0.8, 10.8), bowl(0, 2.0, 1), 44, 0, cut);
            case 687 -> { double k = smooth(Mth.clamp(d / 52, 0, 1)); yield new Shot(bowl(3.4 - 1.0 * k, 0.9, 9.8 - 0.3 * k), bowl(0.1, 2.35, 1.4), 47, 0, cut); }
            // he says it over her shoulder; and round, and they are all of them round him; and down
            case 688 -> { double k = smooth(Mth.clamp(d / 46, 0, 1)); yield new Shot(bowl(-0.9 + 0.35 * k, 2.5, 9.4 - 1.0 * k), bowl(0.15, 2.4, 1), 34, 0, cut); }
            case 689 -> new Shot(bowl(0.4, 0.9 + d * 0.012, 9.2), bowl(-0.9, 2.3, 1), 60, 0, cut, true);
            case 690 -> { double k = smooth(Mth.clamp(d / 30, 0, 1)); yield new Shot(bowl(2.5 - 0.3 * k, 1.0, 9.0 - 0.5 * k), bowl(-0.5, 1.95, 1), 43, 0, cut); }
            // -- the last thing he says
            case 691 -> { double k = Math.min(1, d / 40); yield new Shot(at.add(-2.3, 1.7, 6.2 - 0.9 * k), at.add(-0.1, 2.3, 0), 42, 0, cut); }
            // (inside the ring of them: from outside it one of them dances through the lens)
            case 692 -> new Shot(at.add(0.6, 1.0, 8.0 - d * 0.01), at.add(0, 4.6, -3), 74, 0, cut, true);
            default -> {
                // "SHOW ME...": in to his face; "A GOOD TIME!!!"; and to his eyes, and they are the only thing there is
                double k = Mth.clamp(d / 14, 0, 1), q = smooth(k), slow = Mth.clamp((d - 10) / 50, 0, 1);
                Vec3 e = eyes(b, at.add(0, 2.55, 1.1));
                double in = smooth(Mth.clamp((t - com.groid.papon.boss.GuardianScene.at("glint") + 5) / 6F, 0, 1));
                yield new Shot(e.add(-2.2 + 1.0 * q + 0.1 * slow, -0.1, 6.9 - 3.0 * q - 0.5 * slow), e.add(0, -0.62 * (1 - in), 0), (float) (54 - 9 * q - 18 * in), 0, cut, true);
            }
        };
    }

    private static final Up[] SHOP = {new Up(BossState.P6_OPEN, null, 0), new Up(BossState.P6_OPEN, "touch", -14), new Up(BossState.P6_OPEN, "rise", -8), new Up(BossState.P6_OPEN, "see", -14), new Up(BossState.P6_OPEN, "coupon", -7), new Up(BossState.P6_OPEN, "read", 2),
            new Up(BossState.P6_OPEN, "real", -5), new Up(BossState.P6_OPEN, "took", -4), new Up(BossState.P6_OPEN, "give", -9), new Up(BossState.P6_OPEN, "given", 6), new Up(BossState.P6_OPEN, "little", 0), new Up(BossState.P6_OPEN, "out", -12),
            new Up(BossState.P6_OPEN, "fake", 4), new Up(BossState.P6_OPEN, "half", -5), new Up(BossState.P6_OPEN, "tremble", 0), new Up(BossState.P6_OPEN, "back", -4), new Up(BossState.P6_OPEN, "house", 48), new Up(BossState.P6_OPEN, "wide", 2)};

    static boolean atShop() { return active && truckShot >= 279 && truckShot < 279 + SHOP.length; }

    /** Scene 8, before the little one hops up. */
    static boolean littleWaits() { return atShop() && subject instanceof PaponBossEntity b && !com.groid.papon.boss.ShopScene.littleThere(b.ticksInState() + Minecraft.getInstance().getPartialTick()); }

    /** Him, but not from beside his own shoulder; the little one; you, on the mark; nobody else who happens to be about. */
    private static boolean openCast(Entity e) {
        if (e instanceof PaponBossEntity) return truckShot != 284 && truckShot != 291 && truckShot != 293;
        if (e instanceof com.groid.papon.entity.WanderingPaponEntity) return true;           // (waiting: drawn out of sight, WanderingPaponRenderer)
        if (e instanceof net.minecraft.world.entity.player.Player) return e == Minecraft.getInstance().player && truckShot != 292 && truckShot != 294;
        return !(e instanceof net.minecraft.world.entity.LivingEntity);
    }

    /**
     * Scene 8 (2026-12-24; boss/ShopScene): nobody there; a petal on the counter; a hat; his face; yours, over the counter; what it says; "...is real."; not looking, one hand out;
     * over to you; there it is. And up he hops; "one more time"; what that says; the first scene's shot of the word, exactly; the two of you; the smile; everybody; and away.
     */
    private static Shot openShot(PaponBossEntity b, int t) {
        cook = b.position();
        cookOut = Vec3.directionFromRotation(0, b.getYRot());
        int i = 0, from = 0;
        for (int k = 0; k < SHOP.length; k++) {
            int at = (SHOP[k].beat == null ? 0 : com.groid.papon.boss.ShopScene.at(SHOP[k].beat)) + SHOP[k].after;
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        boolean cut = panel(279 + i);
        return switch (truckShot) {
            case 279 -> { double k = smooth(Mth.clamp(d / 60, 0, 1)); yield new Shot(set(5.0 - 0.4 * k, 1.1, 8.4 - 0.7 * k), set(0.4, 2.9, -1), 50, 0, cut, true); }
            case 280 -> new Shot(set(0.85, 2.5, 0.3 - d * 0.005), set(0.28, 1.72, -0.78), 38, 0, cut, true);
            case 281 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(set(0.32, 1.72 + 0.08 * k, 1.5 - 0.3 * k), set(0, 2.5 + 0.1 * k, -2.2), 52, 0, cut, true); }
            case 282 -> { double k = smooth(Mth.clamp(d / 80, 0, 1)); yield new Shot(set(-1.45 + 0.2 * k, 1.95, 2.3 - 0.5 * k), set(0.3, 2.55, -1.6), 40, 0, cut, true); }
            case 283 -> { double k = smooth(Mth.clamp(d / 34, 0, 1)); yield new Shot(set(-4.3 + 0.2 * k, 1.35, 3.9 - 0.2 * k), set(0.35, 2.15, -0.3), 46, 0, cut, true); }
            case 284 -> { double k = smooth(Mth.clamp(d / 30, 0, 1)); yield new Shot(set(1.05, 2.45, -1.75 + 0.12 * k), set(0.68, 1.99, -0.5), 40, 0, cut, true); }
            case 285 -> { double k = smooth(Mth.clamp(d / 56, 0, 1)); yield new Shot(set(-1.6 + 0.2 * k, 2.3, 1.75 - 0.3 * k), set(0.4, 2.45, -1.6), 40, 0, cut, true); }
            case 286 -> { double k = smooth(Mth.clamp(d / 56, 0, 1)); yield new Shot(set(-0.05 - 0.15 * k, 2.1, 2.9 - 0.2 * k), set(-0.5, 2.45, -2.2), 50, 0, cut, true); }
            case 287 -> new Shot(set(2.7, 2.6, 4.7 - d * 0.006), set(0.3, 2.0, -1.0), 44, 0, cut, true);
            case 288 -> new Shot(set(-0.15, 1.8 - d * 0.002, -0.3), set(0.95, 1.4, 1.75), 50, 0, cut, true);
            case 289 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(set(3.2 - 0.2 * k, 2.4, 7.2 - 0.3 * k), set(-0.8, 1.5, 0.3), 50, 0, cut, true); }
            case 290 -> new Shot(set(0.3 - d * 0.003, 0.85, -0.22), set(-0.7, 1.05, 0.85), 64, 0, cut, true);
            case 291 -> new Shot(set(-0.45, 2.5, -1.78 + d * 0.004), set(-0.92, 2.05, -0.42), 40, 0, cut, true);
            case 292 -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(set(0.25 - 0.05 * k, 2.0, 2.3 - 0.45 * k), set(-0.08, 2.32, -1.3), 40, 0, cut, true); }
            case 293 -> new Shot(set(0.25, 2.85, -1.5), set(0.12, 0.95, 1.3), 50, 0, cut, true);
            case 294 -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(set(1.35 - 0.2 * k, 2.35, 1.9 - 0.3 * k), set(-0.3, 2.45, -1.6), 40, 0, cut, true); }
            case 295 -> { double k = smooth(Mth.clamp(d / 40, 0, 1)); yield new Shot(set(0.35, 0.95, 5.4 + 0.3 * k), set(0.1, 2.25, -1), 52, 0, cut, true); }
            default -> { double k = smooth(Mth.clamp(d / 84, 0, 1)); yield new Shot(set(2.6 + 3.8 * k, 2.4 + 4.2 * k, 10.0 + 8.0 * k), set(0.3, 2.7 + 0.2 * k, -1), 52, 0, cut, true); }
        };
    }

    private static final Up[] END = {
            new Up(BossState.P5_FALL, null, 0), new Up(BossState.P5_FALL, "land", -8), new Up(BossState.P5_FALL, "stands", 0), new Up(BossState.P5_FALL, "slip", -8), new Up(BossState.P5_FALL, "face", 0), new Up(BossState.P5_FALL, "lift", 0), new Up(BossState.P5_FALL, "above", 0), new Up(BossState.P5_FALL, "look", 0), new Up(BossState.P5_FALL, "notyet", -4), new Up(BossState.P5_FALL, "crawl", 0), new Up(BossState.P5_FALL, "wrist", 0), new Up(BossState.P5_FALL, "slides", -3), new Up(BossState.P5_FALL, "pov", 0), new Up(BossState.P5_FALL, "tip", 0), new Up(BossState.P5_FALL, "catch", 0), new Up(BossState.P5_FALL, "hands", 0),
            new Up(BossState.P5_YOU, null, 0), new Up(BossState.P5_YOU, "up", 0), new Up(BossState.P5_YOU, "see", 0), new Up(BossState.P5_YOU, "it", 0), new Up(BossState.P5_YOU, "face_you", -8), new Up(BossState.P5_YOU, "goes", 8), new Up(BossState.P5_YOU, "warrior", -4), new Up(BossState.P5_YOU, "lookyou", 0),
            new Up(BossState.P5_GOODBYE, null, 0), new Up(BossState.P5_GOODBYE, "weep", 0), new Up(BossState.P5_GOODBYE, "mine", 0), new Up(BossState.P5_GOODBYE, "nods", 0), new Up(BossState.P5_GOODBYE, "worry", 0),
            new Up(BossState.P5_LOOSE, null, 0), new Up(BossState.P5_LOOSE, "dark", 0), new Up(BossState.P5_LOOSE, "begun", -4), new Up(BossState.P5_LOOSE, "quake", 0), new Up(BossState.P5_LOOSE, "fear", 0), new Up(BossState.P5_LOOSE, "bandfear", 0), new Up(BossState.P5_LOOSE, "happening", -4), new Up(BossState.P5_LOOSE, "frost", 0), new Up(BossState.P5_LOOSE, "hurrying", 0), new Up(BossState.P5_LOOSE, "wild", 0), new Up(BossState.P5_LOOSE, "ruin", 0), new Up(BossState.P5_LOOSE, "point", 0), new Up(BossState.P5_LOOSE, "go", -4), new Up(BossState.P5_LOOSE, "steps", 4), new Up(BossState.P5_LOOSE, "climb", 0), new Up(BossState.P5_LOOSE, "slow1", 0), new Up(BossState.P5_LOOSE, "climb2", 0), new Up(BossState.P5_LOOSE, "slow2", 0), new Up(BossState.P5_LOOSE, "turnhim", 0), new Up(BossState.P5_LOOSE, "heave2", 0), new Up(BossState.P5_LOOSE, "heave3", -2), new Up(BossState.P5_LOOSE, "beside", 0), new Up(BossState.P5_LOOSE, "climb3", 0), new Up(BossState.P5_LOOSE, "slow3", 0), new Up(BossState.P5_LOOSE, "climb4", 0),
            new Up(BossState.P5_THRONE, null, 0), new Up(BossState.P5_THRONE, "pulse", -2), new Up(BossState.P5_THRONE, "tears", 0), new Up(BossState.P5_THRONE, "bowed", 0), new Up(BossState.P5_THRONE, "his", 0), new Up(BossState.P5_THRONE, "look1", 0), new Up(BossState.P5_THRONE, "rise", 0), new Up(BossState.P5_THRONE, "tight", 0), new Up(BossState.P5_THRONE, "storm", 0), new Up(BossState.P5_THRONE, "eye", 0), new Up(BossState.P5_THRONE, "stop", 0), new Up(BossState.P5_THRONE, "dawn", -2), new Up(BossState.P5_THRONE, "himback", 0), new Up(BossState.P5_THRONE, "round", 0), new Up(BossState.P5_THRONE, "back", 0), new Up(BossState.P5_THRONE, "sky", 0), new Up(BossState.P5_THRONE, "guard", 0),
            new Up(BossState.P5_FAREWELL, null, 0), new Up(BossState.P5_FAREWELL, "yousit", 0), new Up(BossState.P5_FAREWELL, "asks", 0), new Up(BossState.P5_FAREWELL, "round_", 0), new Up(BossState.P5_FAREWELL, "which", -4), new Up(BossState.P5_FAREWELL, "smile", 0), new Up(BossState.P5_FAREWELL, "breaks", -4), new Up(BossState.P5_FAREWELL, "name", 0), new Up(BossState.P5_FAREWELL, "few", 0), new Up(BossState.P5_FAREWELL, "all", 0), new Up(BossState.P5_FAREWELL, "names", 0), new Up(BossState.P5_FAREWELL, "lifts", 0), new Up(BossState.P5_FAREWELL, "fine", -14), new Up(BossState.P5_FAREWELL, "stands_up", 0), new Up(BossState.P5_FAREWELL, "men", -4), new Up(BossState.P5_FAREWELL, "sings", -36), new Up(BossState.P5_FAREWELL, "sings", -2),  new Up(BossState.P5_FAREWELL, "bandhats", 0), new Up(BossState.P5_FAREWELL, "fetch", 0), new Up(BossState.P5_FAREWELL, "song", 4), new Up(BossState.P5_FAREWELL, "leaves", 6), new Up(BossState.P5_FAREWELL, "listen", 0), new Up(BossState.P5_FAREWELL, "weeping", 0), new Up(BossState.P5_FAREWELL, "hats", 0), new Up(BossState.P5_FAREWELL, "cry", 0), new Up(BossState.P5_FAREWELL, "petal", 0), new Up(BossState.P5_FAREWELL, "wide", 0), new Up(BossState.P5_FAREWELL, "last", 0), new Up(BossState.P5_FAREWELL, "turns", 0), new Up(BossState.P5_FAREWELL, "drift", 0), new Up(BossState.P5_FAREWELL, "word", -10), new Up(BossState.P5_FAREWELL, "faces", -40), new Up(BossState.P5_FAREWELL, "alone", 0), new Up(BossState.P5_FAREWELL, "past", 0), new Up(BossState.P5_FAREWELL, "pile", 0)};

    private static final int END_FIRST = 700;

    /** You are in shot, and on the mark (boss/DeathScene.you): from the shadow on him to the throne. */
    static boolean atEnd() { return active && truckShot >= END_FIRST && truckShot < END_FIRST + END.length; }

    /** His own blood on his own eyes (tools/gen_wounds.py lens), 0..1: out of them, in scene 7; and his lids over them. */
    static float lens() { return !active || pov == null ? 0 : DeathScene.lens(pov.getBossState(), pov.ticksInState()); }

    static float shut(float partial) { return !active || pov == null ? 0 : DeathScene.shut(pov.getBossState(), pov.ticksInState() + partial); }

    /** All of it is coming down, and whoever holds this is standing on it. */
    private static Shot shook(Shot q, BossState s, int t) {
        double k = DeathScene.quake(s, t);
        return new Shot(q.eye.add(0.055 * k * Math.sin(t * 1.9), 0.075 * k * Math.sin(t * 2.7 + 1), 0.055 * k * Math.sin(t * 2.3 + 2)), q.lookAt.add(0.05 * k * Math.sin(t * 2.1 + 3), 0.09 * k * Math.sin(t * 1.7), 0), q.fov, q.roll + (float) (1.1 * k * Math.sin(t * 1.3)), q.cut, q.free);
    }

    private static Vec3 yours(BossState s, int t) { return bowl.add(DeathScene.you(s, t).at()); }

    /**
     * Scene 7, its third version (2026-12-25; the user: "too fast pacing", "you turn him in every other jump cut", "we want everything 100% still"): boss/DeathScene has everybody by the
     * tick, client/DeathFx and DeathAir the rest. He is only ever turned in the picture (708 over, 713 round, 742 round again); from the pulse to the first serpent's head nothing moves
     * in any of it, the camera least of all.
     */
    private static Shot deathShot(PaponBossEntity b, BossState s, int t) {
        bowl = arenaMiddle(b);
        int i = 0, from = 0;
        for (int k = 0; k < END.length; k++) {
            if (END[k].in != s) continue;
            int at = (END[k].beat == null ? 0 : DeathScene.at(END[k].beat)) + END[k].after;
            if (t >= at) { i = k; from = at; }
        }
        double d = t - from;
        boolean cut = panel(END_FIRST + i);
        Vec3 at = bowl.add(DeathScene.stand(s, t)), him = bowl.add(DeathScene.END), seat = bowl.add(DeathScene.SEAT), sing = bowl.add(DeathScene.singer(s, t));
        return switch (s.name().substring(3) + (END[i].beat == null ? "" : ":" + END[i].beat + (END[i].after == -36 ? "-" : ""))) {
            // -- the last blow
            case "FALL" -> new Shot(bowl(-7.9 + d * 0.006, 0.9, -6.4 - d * 0.03), at.add(-0.2, 1.4, -0.2), 56, (float) (6 - d * 0.05), cut, true);
            case "FALL:land" -> new Shot(bowl(-8.9, 2.7, -13.2 - d * 0.004), at.add(0, 0.8, -0.2), 46, 0, cut, true);
            case "FALL:stands" -> new Shot(bowl(22.4, 9.8, 36.6 + d * 0.012), bowl(24.2, 9.3, 43.0), 46, 0, cut, true);
            case "FALL:slip" -> new Shot(bowl(-2.4, 2.6, -29.0 - d * 0.008), bowl(0.3, 2.9, -38), 50, 0, cut, true);
            case "FALL:face" -> new Shot(at.add(0.02, 6.3 - d * 0.008, 0.30), at.add(0, 1.0, -0.42), 40, 0, cut, true);
            case "FALL:lift" -> new Shot(at.add(-4.9 + d * 0.004, 2.2, -2.3), at.add(-0.2, 1.75, 0.2), 42, 0, cut, true);
            case "FALL:above" -> new Shot(bowl(-1.2, 10.5 + d * 0.02, -13.2), bowl(-2.4, 0, -15.2), 52, 0, cut, true);
            // -- the throne: over his own head, the wrong way up
            case "FALL:look" -> {
                pov = b;
                blurWant = (float) (1.6 + 1.2 * Math.sin(d * 0.13));
                yield new Shot(bowl(-2.4 + 0.04 * Math.sin(d * 0.11), 1.35, -18.2), bowl(-0.6, 6.6 + 0.3 * Math.sin(d * 0.07), -46), 62, (float) (174 + Math.sin(d * 0.06) * 3), cut, true);
            }
            case "FALL:notyet" -> new Shot(at.add(-2.6 + d * 0.003, 4.1, -2.3), at.add(-0.1, 0.9, 0.1), 42, 0, cut, true);
            case "FALL:crawl" -> new Shot(bowl(-1.3, 0.75, -25.3 - d * 0.004), at.add(0.1, 1.1, -0.4), 42, 0, cut, true);
            case "FALL:wrist" -> new Shot(bowl(2.7 - d * 0.004, 0.75, -21.6), at.add(0.75, 0.85, -0.35), 36, 0, cut, true);
            // -- and it is not there to lean on: down on his face, right in front of us; and he lies in it
            case "FALL:slides" -> { double k = smooth(Mth.clamp((d - 16) / 58, 0, 1)); yield new Shot(bowl(0.7 + 0.5 * k, 0.55 + 3.5 * k, -24.9 + 0.8 * k), bowl(-2.2 - 0.2 * k, 0.70 - 0.5 * k, -20.9), 46, 0, cut, true); }
            case "FALL:pov" -> {
                // out of his eyes; there is the throne, and there it swims; and somebody is coming, and he takes for ever
                pov = b;
                blurWant = (float) (2.6 + 1.6 * Math.sin(d * 0.11));
                // (his cheek in it; and up off it, as far as he can get)
                double k = smooth(Mth.clamp((d - 62) / 60, 0, 1)), up = smooth(Mth.clamp((d - 26) / 34, 0, 1));
                yield new Shot(bowl(-2.4 + 0.06 * Math.sin(d * 0.09), 0.24 + 0.94 * up - d * 0.0005, -20.6 + 1.2 * up), bowl(-1.8 + 0.4 * Math.sin(d * 0.05), 0.9 + 3.7 * up, -34).lerp(sing.add(0.1, 1.7, 0), k), (float) Mth.lerp(k, 70, 58), (float) (62 * (1 - up) + Math.sin(d * 0.06) * 4), cut, true);
            }
            case "FALL:tip" -> {
                pov = b;
                blurWant = (float) (3.8 + 2.4 * Math.sin(d * 0.10 + 1));
                double k = smooth(Mth.clamp(d / 66, 0, 1));
                yield new Shot(bowl(-2.4, 1.1 - 0.3 * k, -19.6), sing.add(0, 1.3 + 0.1 * k, 0), 62, (float) (4 + 14 * k), cut, true);
            }
            case "FALL:catch" -> { double k = smooth(Mth.clamp(d / 76, 0, 1)); yield new Shot(bowl(-7.4 + 0.3 * k, 1.75, -16.4 - 0.3 * k), bowl(-3.0, 1.15, -20.5), 42, 0, cut, true); }
            case "FALL:hands" -> new Shot(him.add(-1.9, 0.5, 3.1 - d * 0.003), him.add(-1.25, 1.2, -1.0), 42, 0, cut, true);
            // -- who you are: past your knees
            case "YOU" -> new Shot(him.add(-2.9, 0.75, 7.6 - d * 0.008), him.add(0.15, 1.15, 0), 40, 0, cut, true);
            case "YOU:up" -> new Shot(him.add(-1.2, 1.6, 5.1 - d * 0.006), him.add(-0.05, 1.5, 0), 34, 0, cut, true);
            case "YOU:see" -> new Shot(him.add(0.05, 1.0, 1.0), him.add(1.35, 1.62, 3.4), 66, 0, cut, true);          // (the one picture, to the pixel, whoever is in it)
            case "YOU:it" -> new Shot(him.add(-1.7, 1.35, 5.0 - d * 0.004), him.add(0.2, 1.4, 0), 40, 5, cut, true);
            case "YOU:goes" -> new Shot(him.add(-3.1, 0.55, 2.7 - d * 0.003), him.add(-1.55, 1.2, -0.8), 42, 0, cut, true);
            case "YOU:warrior" -> { double k = smooth(Mth.clamp(d / 56, 0, 1)); yield new Shot(him.add(-0.5, 1.6, 5.2 - 0.7 * k), him.add(-0.1, 1.45, 0), 36, 0, cut, true); }
            case "YOU:lookyou" -> new Shot(him.add(4.3 - d * 0.003, 2.2, 6.6), him.add(0.5, 1.15, 0.8), 44, 0, cut, true);
            // -- what it means
            case "GOODBYE" -> { double k = smooth(Mth.clamp(d / 104, 0, 1)); yield new Shot(him.add(-1.5, 1.6, 5.0 - 0.6 * k), him.add(-0.05, 1.45, 0), 36, 0, cut, true); }
            case "GOODBYE:weep" -> { double k = smooth(Mth.clamp(d / 58, 0, 1)); yield new Shot(bowl(-1.7 + 0.3 * k, 8.6 + 0.3 * k, -33.5), seat.add(0, 0.7, 0), 38, 0, cut, true); }
            case "GOODBYE:mine" -> new Shot(him.add(-0.9, 1.5, 4.7 - d * 0.005), him.add(-0.05, 1.45, 0), 36, 0, cut, true);
            case "GOODBYE:nods" -> new Shot(bowl(22.4, 9.8, 36.6 + d * 0.012), bowl(24.2, 9.3, 43.0), 40, 0, cut, true);
            case "GOODBYE:worry" -> { double k = smooth(Mth.clamp(d / 82, 0, 1)); yield new Shot(him.add(-2.1, 0.95, 5.4 - 0.5 * k), him.add(0.35, 1.75, 0), 42, 0, cut, true); }
            // -- the world without him
            case "LOOSE" -> shook(new Shot(bowl(9, 1.6, 7), bowl(-1, 15, -20), 74, 0, cut, true), s, t);
            case "LOOSE:dark" -> shook(new Shot(bowl(24, 15.6, 45.5 - d * 0.01), bowl(-3, 23, -30), 72, -4, cut, true), s, t);
            case "LOOSE:begun" -> shook(new Shot(him.add(-0.8, 1.35, 4.9 - d * 0.006), him.add(-0.05, 1.45, 0), 38, 0, cut, true), s, t);
            case "LOOSE:happening" -> shook(new Shot(him.add(-2.2, 0.5, 2.7), him.add(-1.3, 1.25, -1.0), 46, 3, cut, true), s, t);
            case "LOOSE:frost" -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield shook(new Shot(bowl(2.6 - 0.4 * k, 12.4, -38.4 - 0.9 * k), seat.add(0, 1.0, 0), 46, 0, cut, true), s, t); }
            case "LOOSE:hurrying" -> { double k = smooth(Mth.clamp(d / 60, 0, 1)); yield shook(new Shot(him.add(0.7, 1.3, 4.5 - 0.7 * k), him.add(-0.1, 1.4, 0), 40, -5, cut, true), s, t); }
            case "LOOSE:point" -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield shook(new Shot(him.add(5.4 - 0.5 * k, 1.15, 3.5 - 0.4 * k), him.add(2.2, 2.0, -1.9), 52, 0, cut, true), s, t); }
            case "LOOSE:steps" -> shook(new Shot(bowl(8.4, 1.3, -21.0), bowl(0.4, 5.0, -36.5), 62, 0, cut, true), s, t);
            // -- up to it, and there is no hurry left in anything
            case "LOOSE:climb" -> { Vec3 you = yours(s, t); yield new Shot(you.add(2.7, 0.6, 3.6), you.add(-0.2, 1.05, -0.6), 48, 0, cut, true); }
            case "LOOSE:slow1" -> new Shot(bowl(20.4 + d * 0.01, 9.7, 36.0), bowl(24.0, 9.5, 43.0), 46, 0, cut, true);
            case "LOOSE:climb2" -> { Vec3 you = yours(s, t); yield new Shot(you.add(1.5, 4.9, -5.4), you.add(-0.1, 1.05, 0), 46, 0, cut, true); }
            case "LOOSE:slow2" -> { Vec3 h = bowl.add(DeathScene.serpent(0, s, t, 9)); yield new Shot(bowl(2, 9, 6), h, 62, 0, cut, true); }
            case "LOOSE:climb3" -> { double k = smooth(Mth.clamp(d / 60, 0, 1)); yield new Shot(bowl(-8.6 + 0.5 * k, 2.2, -15.0), bowl(1.0, 11.5, -46), 64, 0, cut, true); }
            case "LOOSE:slow3" -> new Shot(bowl(-4.9 + d * 0.01, 2.0, -29.4), bowl(-0.4, 2.5, -39), 48, 0, cut, true);
            case "LOOSE:climb4" -> { Vec3 you = yours(s, t); yield new Shot(you.add(1.3, 2.2, 4.3), you.add(-0.2, 1.75, -1.5), 54, 0, cut, true); }
            // -- everything stops
            case "THRONE" -> new Shot(bowl(4.4, 12.0, -41.0), seat.add(0, 0.5, 0.2), 42, 0, cut, true);
            case "THRONE:pulse" -> new Shot(bowl(-15, 8.5, -9), bowl(1, 8.0, -40), 66, 0, cut, true);
            case "THRONE:tears" -> new Shot(bowl(20.6, 10.0, 36.4), bowl(24.2, 9.3, 43.0), 44, 0, cut, true);
            case "THRONE:bowed" -> new Shot(bowl(-4.4, 1.7, -29.6), bowl(-0.4, 2.4, -39), 48, 0, cut, true);
            case "THRONE:his" -> new Shot(him.add(-1.3, 2.0, -5.0), him.add(0.05, 1.25, 0), 38, 0, cut, true);
            case "THRONE:look1" -> { Vec3 h = bowl.add(DeathScene.serpent(0, BossState.P5_THRONE, DeathScene.at("still"), 8)); yield new Shot(h.add(9.0, -4.0, -17.5), h.add(0.5, 0, 0), 58, 0, cut, true); }
            case "THRONE:stop" -> new Shot(bowl(2.6, 9.9, -35.6), bowl(0, 31, -45), 84, 0, cut, true);
            case "THRONE:dawn" -> new Shot(bowl(-3.4, 5.6, -20.5), bowl(0.4, 6.6, -46), 66, 0, cut, true);
            case "THRONE:himback" -> new Shot(him.add(-1.3, 2.0, -5.0 + d * 0.004), him.add(0.05, 1.25, 0), 38, 0, cut, true);
            case "THRONE:round" -> { double k = smooth(Mth.clamp(d / 22, 0, 1)); yield new Shot(bowl(0, 25 + 0.6 * k, -40.5), bowl(0, 4, 16), 84, 0, cut, true); }
            case "THRONE:back" -> new Shot(bowl(18.4, 11.0, 34.4 + d * 0.006), bowl(24.6, 9.6, 43.0), 54, 0, cut, true);
            case "THRONE:sky" -> { double k = smooth(Mth.clamp(d / 62, 0, 1)); yield new Shot(bowl(11, 3.0 + 0.6 * k, 13), bowl(-7, 16, -24), 74, 0, cut, true); }
            case "THRONE:guard" -> { double k = smooth(Mth.clamp(d / 86, 0, 1)); yield new Shot(bowl(0, 11.0 + 0.2 * k, -35.6 - 0.9 * k), bowl(0, 12.1, -46.6), 52, 0, cut, true); }
            // -- goodbye
            case "FAREWELL" -> new Shot(him.add(-0.7, 1.9, -4.9 + d * 0.004), him.add(0, 1.3, 0), 36, 0, cut, true);
            case "FAREWELL:yousit" -> { double k = smooth(Mth.clamp(d / 58, 0, 1)); yield new Shot(bowl(1.2, 11.9, -40.4 - 0.3 * k), seat.add(0, 0.65, 0), 40, 0, cut, true); }
            // -- one, two, three, four, at them, with his arm; and they have it; and he goes back to him, on his feet
            case "FAREWELL:fetch" -> new Shot(bowl(-6.9 + d * 0.004, 1.9, -30.4), sing.add(0.35, 1.35, 0), 46, 0, cut, true);
            case "FAREWELL:song" -> new Shot(bowl(2.6 - d * 0.006, 2.5, -31.6), bowl(-0.6, 2.4, -39), 48, 0, cut, true);
            case "FAREWELL:leaves" -> { double k = smooth(Mth.clamp((d - 10) / 90, 0, 1)); yield new Shot(bowl(-10.6 + 0.5 * k, 1.5, -25.2 + 2.2 * k), bowl(-4.6 + 0.8 * k, 1.05, -25.6 + 4.6 * k), 44, 0, cut, true); }
            case "FAREWELL:name" -> { Vec3 c = bowl.add(DeathScene.CALLER); yield new Shot(c.add(-1.25, 1.35, -4.3 + d * 0.004), c.add(0.02, 1.02, 0), 38, 0, cut, true); }
            case "FAREWELL:few" -> { Vec3 c = bowl.add(DeathScene.CALLER); yield new Shot(c.add(-2.6, 2.3, -7.6 + d * 0.006), c.add(0.1, 1.0, 0.4), 46, 0, cut, true); }
            case "FAREWELL:lifts" -> new Shot(him.add(-5.6, 1.7, -3.0 + d * 0.003), him.add(0.3, 1.6, -0.9), 42, 0, cut, true);
            case "FAREWELL:fine" -> new Shot(him.add(-2.1, 1.7, -3.6 + d * 0.004), him.add(0, 1.55, 0), 37, 0, cut, true);
            // "It's YOU": nothing in it but his face
            case "YOU:face_you" -> new Shot(him.add(0.75, 1.55, 5.3 - d * 0.005), him.add(0.0, 1.42, 0), 32, 0, cut, true);
            // -- the first of them, straight down through the sand; over their heads, along the wall behind them; up out of it, beside the band; the other one, down, and all of it, from over your throne
            case "LOOSE:quake" -> { double k = smooth(Mth.clamp((d - 6) / 26, 0, 1)); yield shook(new Shot(bowl(-8.5, 2.3, 14.5), bowl(5 + 4 * k, 17 - 12 * k, -2 + 4 * k), 78, 0, cut, true), s, t); }
            case "LOOSE:fear" -> shook(new Shot(bowl(17.0, 9.9, 33.2 + d * 0.01), bowl(25.4, 12.4, 45.4), 66, 4, cut, true), s, t);
            case "LOOSE:bandfear" -> shook(new Shot(bowl(-8.6, 2.9, -26.6 - d * 0.006), bowl(5.2, 5.4, -36.4), 70, -4, cut, true), s, t);
            case "LOOSE:wild" -> shook(new Shot(bowl(7.0, 3.2, 17.5), bowl(-17, 10.5, 4), 80, 5, cut, true), s, t);
            case "LOOSE:ruin" -> { double k = smooth(Mth.clamp(d / 84, 0, 1)); yield shook(new Shot(bowl(-2.5, 27 + 3 * k, -54 - 2 * k), bowl(0, 2, 2), 80, 0, cut, true), s, t); }
            case "LOOSE:go" -> shook(new Shot(bowl(-10.0, 1.9, -19.6), bowl(6.5, 4.4, -16.2), 66, 3, cut, true), s, t);
            // -- round to it, the two of them, a heave at a time; and there you are, half way up
            case "LOOSE:turnhim" -> new Shot(him.add(-4.7, 1.7, 3.1 - d * 0.004), him.add(-0.6, 1.1, -0.1), 44, 0, cut, true);
            case "LOOSE:heave2" -> new Shot(him.add(-4.9 + d * 0.004, 1.3, -2.5), him.add(0.1, 1.15, 0), 44, 0, cut, true);
            case "LOOSE:heave3" -> { double k = smooth(Mth.clamp((d - 14) / 44, 0, 1)); yield new Shot(him.add(-1.9 + 0.3 * k, 2.5, 6.6 - 0.5 * k), him.add(0.9, 1.5 + 1.0 * k, -6), 60, 0, cut, true); }
            case "LOOSE:beside" -> { double k = smooth(Mth.clamp(d / 84, 0, 1)); yield new Shot(him.add(-0.2, 2.0, -5.1 + 0.4 * k), him.add(0.75, 1.45, 0.1), 44, 0, cut, true); }
            // -- up, and round you: from the sand; from over the far stands; past the ones who are watching it; in the middle of it, you
            case "THRONE:rise" -> { double k = smooth(Mth.clamp((d - 4) / 70, 0, 1)); yield shook(new Shot(bowl(-9, 2.2, 3.0), bowl(0, 19 + 12 * k, -42), 80, 0, cut, true), s, t); }
            case "THRONE:tight" -> { double k = smooth(Mth.clamp(d / 66, 0, 1)); yield shook(new Shot(bowl(-36 + 6 * k, 15 + 3 * k, 16), bowl(0, 32 + 10 * k, -44), 76, 3, cut, true), s, t); }
            case "THRONE:storm" -> shook(new Shot(bowl(20.5, 14.6, 46.6), bowl(1.0, 33, -44), 66, 0, cut, true), s, t);
            case "THRONE:eye" -> { double k = smooth(Mth.clamp(d / 44, 0, 1)); yield shook(new Shot(bowl(1.0, 11.6, -41.8 - 0.5 * k), seat.add(0, 1.05, 0), 52, 0, cut, true), s, t); }
            // -- him and his maestro: beside him; round in front of him; the one's face, and the other's
            case "FAREWELL:asks" -> new Shot(him.add(0.2 - d * 0.001, 1.95, -5.5), him.add(0.55, 1.15, 0.3), 42, 0, cut, true);
            case "FAREWELL:round_" -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(him.add(-6.2 + 0.4 * k, 1.75, -2.6), him.add(0.6, 1.25, -1.25), 46, 0, cut, true); }
            case "FAREWELL:which" -> new Shot(him.add(-1.9 + d * 0.003, 1.45, -0.9), him.add(0.62, 1.30, -2.75), 42, 0, cut, true);
            case "FAREWELL:smile" -> { double k = smooth(Mth.clamp(d / 72, 0, 1)); yield new Shot(him.add(-2.15, 1.6, -3.6 + 0.4 * k), him.add(0.0, 1.5, 0), 39, 0, cut, true); }
            case "FAREWELL:breaks" -> { double k = smooth(Mth.clamp(d / 220, 0, 1)); yield new Shot(him.add(-1.75 + 0.3 * k, 1.0, -1.05 - 0.1 * k), him.add(0.62, 1.15, -2.72), 48, 0, cut, true); }
            // -- all of them, and the two of them in the middle of it
            case "FAREWELL:names" -> { double k = smooth(Mth.clamp(d / 74, 0, 1)); yield new Shot(bowl(5.5 - 0.8 * k, 9.0 + 0.8 * k, -34.5), bowl(-2.6, 3.0, 2), 66, 0, cut, true); }
            // -- the twelve, and what he has to say to them
            case "FAREWELL:stands_up" -> new Shot(bowl(-7.3 + d * 0.005, 3.1, -27.4), bowl(0.2, 2.2, -39), 54, 0, cut, true);
            case "FAREWELL:men" -> { double k = smooth(Mth.clamp(d / 70, 0, 1)); yield new Shot(bowl(-3.4 + 0.1 * k, 2.35, -30.6 + 0.4 * k), sing.add(0, 1.45, 0), 42, 0, cut, true); }
            case "FAREWELL:sings-" -> new Shot(bowl(3.6, 2.5, -31.4 - d * 0.006), bowl(-0.4, 2.5, -39), 50, 0, cut, true);
            // -- and one look at him from there to the end of it: his eyes shut, and it has him; and he sings
            case "FAREWELL:sings" -> { double k = smooth(Mth.clamp((d - 20) / 100, 0, 1)); yield new Shot(bowl(-4.52, 1.9 - 0.15 * k, -29.7 + 0.75 * k), sing.add(0, 1.22 - 0.05 * k, 0), 40, 0, cut, true); }
            case "FAREWELL:bandhats" -> new Shot(bowl(-7.4 + d * 0.006, 3.0, -29.2), bowl(0.0, 2.5, -39.0), 52, 0, cut, true);
            // -- and from here there is only the song
            case "FAREWELL:listen" -> new Shot(him.add(0.6, 2.2, -5.4 + d * 0.005), him.add(0, 1.25, 0), 36, 0, cut, true);
            case "FAREWELL:hats" -> new Shot(bowl(-39.0 + d * 0.012, 10.3, -24.9), bowl(-45.4, 9.2, -31.6), 44, 0, cut, true);
            case "FAREWELL:cry" -> new Shot(bowl(-40.6 + d * 0.008, 10.0, -26.6), bowl(-45.4, 9.3, -31.6), 40, 0, cut, true);
            case "FAREWELL:petal" -> { double k = smooth(Mth.clamp(d / 100, 0, 1)); yield new Shot(him.add(3.6 - 0.3 * k, 1.6, -3.3), him.add(0.75, 1.0, -0.1), 44, 0, cut, true); }
            case "FAREWELL:wide" -> { double k = smooth(Mth.clamp(d / 108, 0, 1)); yield new Shot(bowl(4.2 - 0.5 * k, 6.6 + 0.6 * k, -32.4 - 0.4 * k), bowl(-2.8, 2.4, -14), 60, 0, cut, true); }
            case "FAREWELL:all" -> { double k = smooth(Mth.clamp(d / 72, 0, 1)); yield new Shot(bowl(15.5 - 4.5 * k, 10.5 + 2.5 * k, 29.5 - 6.5 * k), bowl(25.0, 11.0, 44), 62, 0, cut, true); }
            case "FAREWELL:weeping" -> new Shot(bowl(21.6, 9.6, 37.8 + d * 0.006), bowl(24.2, 9.2, 43.0), 40, 0, cut, true);
            case "FAREWELL:last" -> { double k = smooth(Mth.clamp(d / 140, 0, 1)); yield new Shot(him.add(0.5, 2.1, -5.4 + 0.9 * k), him.add(0.05, 1.3, 0), 35, 0, cut, true); }
            // -- his blood, and it opens; and they are up, and away past you
            case "FAREWELL:turns" -> { double k = smooth(Mth.clamp(d / 90, 0, 1)); yield new Shot(him.add(-3.6 + 0.3 * k, 1.05, 4.9 - 0.7 * k), him.add(-0.1, 0.25, 1.5), 44, 0, cut, true); }
            case "FAREWELL:drift" -> { double k = smooth(Mth.clamp(d / 130, 0, 1)); yield new Shot(bowl(3.0 - 0.4 * k, 12.4 + 0.3 * k, -39.4 - 0.3 * k), seat.add(-0.45, 0.75, 0), 50, 0, cut, true); }
            case "FAREWELL:word" -> { double k = smooth(Mth.clamp(d / 90, 0, 1)); yield new Shot(him.add(5.4 + 0.4 * k, 2.3 + 0.3 * k, -5.0), him.add(-0.4, 0.8, 1.9), 54, 0, cut, true); }
            // it takes as long as it takes, and we do not look away: over him, his face last; and the wind has what it wants of it, and what is left is a heap of flowers
            case "FAREWELL:faces" -> { double k = smooth(Mth.clamp((d - 40) / 160, 0, 1)); yield new Shot(him.add(0.35 + 0.5 * k, 2.2 + 0.1 * k, -5.2 - 0.6 * k), him.add(0.1, 1.2 - 0.25 * k, 0), 40, 0, cut, true); }
            case "FAREWELL:alone" -> new Shot(bowl(1.6 - d * 0.004, 2.6, -25.6), sing.add(0.9, 0.8, 0.6), 46, 0, cut, true);
            case "FAREWELL:past" -> new Shot(bowl(0, 12.6, -41.3 + d * 0.004), seat.add(0, 0.8, 0), 56, 0, cut, true);
            default -> {
                // they lie on it; and one by one they do not; it is all there is, for as long as it takes to read it twice
                double k = smooth(Mth.clamp((d - 30) / 150, 0, 1));
                Vec3 c = bowl.add(DeathScene.COUPON);
                yield new Shot(c.add(0.5 - 0.25 * k, Mth.lerp(k, 2.5, 1.55), Mth.lerp(k, -2.7, -0.85)), c.add(0.12, 0.1 * (1 - k), 0), (float) Mth.lerp(k, 46, 44), 0, cut, true);
            }
        };
    }

    /** Between his eyes, where he has been drawn; or about there. */
    private static Vec3 eyes(PaponBossEntity b, Vec3 or) {
        Vec3 r = BossRenderer.eyePos(b, 1), l = BossRenderer.eyePos(b, -1);
        return r == null || l == null ? or : r.lerp(l, 0.5);
    }

    /** One of the band's feet: his place on the stage of whichever bowl it is. */
    private static Vec3 one(PaponBossEntity b, com.groid.papon.boss.BandRole role) {
        for (com.groid.papon.boss.MariachiEntity m : b.level().getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(120), e -> !e.hired())) if (m.getRole() == role) return m.position();
        return bowl(0, 1, -16);
    }

    private static Vec3 gordo(PaponBossEntity b) { return one(b, com.groid.papon.boss.BandRole.GUITARRON); }

    /** The head of one of his serpents. */
    private static Vec3 head(int kind, BossState s, float t) { return bowl.add(com.groid.papon.boss.GuardianScene.path(kind).at(com.groid.papon.boss.GuardianScene.run(kind, com.groid.papon.boss.GuardianScene.flown(kind, s, t)))); }

    /** The coupon in his hand (client/TaleFx.coupon), where he has been drawn. */
    private static Vec3 paper(PaponBossEntity b, Vec3 at) { Vec3 p = BossRenderer.bonePos(b, "hand_r"); return p == null ? at.add(0, 2.2, 0) : p.add(Vec3.directionFromRotation(0, b.yBodyRot).scale(0.42)).add(0, 0.42, 0); }

    /** His scar, where he has been drawn; or about there. */
    private static Vec3 scar(PaponBossEntity b, Vec3 or) { Vec3 p = BossRenderer.bonePos(b, "scar"); return p == null ? or : p; }

    /** The picture jumps on each drum his fist shuts on. */
    private static float jolt(int t) {
        for (int i = 1; i <= 5; i++) { int d = t - com.groid.papon.boss.GodScene.at("crush.fold" + i); if (d >= 0 && d < 4) return (i % 2 == 0 ? 1.6F : -1.6F) * (1 - d / 4F); }
        return 0;
    }

    /** The middle of the arena he is in (the crowd stands there), or where he is. */
    static Vec3 arenaMiddle(PaponBossEntity b) {
        return Minecraft.getInstance().level.getEntitiesOfClass(com.groid.papon.boss.ColiseumCrowdEntity.class, b.getBoundingBox().inflate(80), e -> true)
                .stream().findFirst().map(Entity::position).orElse(b.position());
    }

    /**
     * Phase three's cutscene, shot like a western and then like a concert film: the knockback low and in his
     * face as he skids at the lens; the glare in extreme close-ups, his eyes and the singer's; the stalk from
     * the band's side as he looms over them; the snatch over the singer's shoulder; the lights going out round
     * the bowl from high in the stands; the spotlight slamming on, looked up into; a slow orbit and his
     * fingers on the strings; the bowl full of lighters behind him; a slow push in as he sings; straight down
     * on him for the last chord; the guitar's flight; and "Now... let's DANCE." up close.
     */
    /** Ascended Papon is bigger: shots on him (not the band's, not the wide ones) step back to keep his face whole. */
    private static Shot ascendedRoom(PaponBossEntity b, Shot s) {
        Vec3 c = b.position().add(0, b.getBbHeight() * 0.6, 0);
        if (s.lookAt().distanceTo(c) > b.getBbHeight() * 0.8 || s.eye().distanceTo(s.lookAt()) > 9) return s;
        Vec3 eye = s.lookAt().add(s.eye().subtract(s.lookAt()).scale(1.5));
        return new Shot(eye, s.lookAt(), s.fov(), s.roll(), s.cut(), s.free());
    }

    /** From behind your shoulder at him: you a dark edge of the picture, a long lens. */
    private static Shot overYou(Vec3 you, Vec3 face, Vec3 toYou, float fov, boolean cut) {
        Vec3 eye = you.add(toYou.scale(2.6)).add(new Vec3(-toYou.z, 0, toYou.x).scale(1.0)).add(0, 0.35, 0);
        return new Shot(eye, face.add(0, -0.4, 0), fov, 0, cut);
    }

    /** A point to look at, {@code deg} up from level toward {@code flat}. */
    private static Vec3 up(Vec3 eye, Vec3 flat, double deg) { return eye.add(flat.scale(20 * Math.cos(Math.toRadians(deg)))).add(0, 20 * Math.sin(Math.toRadians(deg)), 0); }

    private static boolean near(int t, int at) {
        return t >= at && t < at + 3;
    }

    /** Turned {@code deg} degrees round the vertical. */
    private static Vec3 yaw(Vec3 v, double deg) {
        double a = Math.toRadians(deg);
        return new Vec3(v.x * Math.cos(a) - v.z * Math.sin(a), v.y, v.x * Math.sin(a) + v.z * Math.cos(a));
    }

    /**
     * Phase four, the Final Guardian's awakening, beat by beat (the beats p4.* from his lines, VoiceLines; close shots framed on
     * his drawn eyes, fists and scar: BossRenderer.facePos / bonePos):
     *   P4_BRETHREN   behind him to the stands he addresses; low on him; under his raised arms; the moon turning (long lens)
     *   P4_SOULS      high over the sand, the souls pouring into him; a stand of fans turning to bone; the band's; him aglow
     *   P4_HALFBAKED  his face in the green light; the burst; the flash; low round the Final Guardian in the new arena; wide
     *   P4_BOW        the bow forming in his fist; down the arrow at the moon; up the streak; the sky torn open
     *   P4_SERPENTS   their heads out of the smoke; from the sand craning up at Quetzalcoatl; a long lens on Kukulcan; high over it all
     *   P4_TALKING .. P4_GOODTIME  his face; walking to the band; the two-shot with the singer; the trumpets' fanfare; the
     *                 muchachas rising; the twirl and the dip; him striding at you, the smirk, the bowl erupting round him
     */
    @Nullable
    private static Shot phaseFourShot(PaponBossEntity b, BossState s, int t) {
        if (!s.phaseFour()) return null;
        Minecraft mc = Minecraft.getInstance();
        Vec3 f = Vec3.directionFromRotation(0, b.yBodyRot);
        Vec3 right = new Vec3(-f.z, 0, f.x);
        float h = b.getBbHeight();
        Vec3 body = b.position().add(0, h * 0.55, 0);
        Vec3 face = b.position().add(0, h * 0.62, 0);
        Vec3 c = b.fightCenter();
        Vec3 moon = b.moonPos();
        Vec3 toMoon = moon.subtract(b.position()).normalize();
        java.util.List<com.groid.papon.boss.MariachiEntity> band = new java.util.ArrayList<>(mc.level.getEntitiesOfClass(
                com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(120), e -> !e.hired()));
        band.sort(java.util.Comparator.comparingInt(m -> m.getRole().ordinal()));
        com.groid.papon.boss.MariachiEntity singer = band.isEmpty() ? null : band.get(0);
        Vec3 stageFacing = singer != null ? Vec3.directionFromRotation(0, singer.stageYaw()) : new Vec3(0, 0, 1);
        Vec3 stage = band.isEmpty() ? c.add(0, 0, -20) : band.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / band.size());
        com.groid.papon.boss.ColiseumCrowdEntity crowd = mc.level.getEntitiesOfClass(com.groid.papon.boss.ColiseumCrowdEntity.class,
                b.getBoundingBox().inflate(160), e -> true).stream().findFirst().orElse(null);
        double arenaA = crowd != null ? crowd.sizeA() : 29, arenaB = crowd != null ? crowd.sizeB() : 21;
        switch (s) {
            case P4_BRETHREN -> {
                int line = VoiceLines.beat("p4.call", 30), grant = VoiceLines.beat("p4.ask", 217), turn = VoiceLines.beat("p4.turn", 414);
                Vec3 fp = BossRenderer.facePos(b);
                if (t < line + 50) {
                    // from the stands' side of him, low and wide, drawing in: his arms open to them (your side of the sand: he turns to it)
                    Vec3 to = mc.player.position().subtract(b.position()).multiply(1, 0, 1);
                    to = to.lengthSqr() < 1e-3 ? f : to.normalize();
                    Vec3 eye = b.position().add(yaw(to, -24).scale(h * (3.9 - 0.012 * t))).add(0, 0.5, 0);
                    return new Shot(eye, body.add(0, h * 0.25, 0), 60, 0, near(t, 0));
                }
                if (t < line + 90) {
                    // the stands he speaks to, silent, every face on him
                    Vec3 stand = b.position().add(f.scale(arenaB + 8)).add(0, 13.5 + (t - line - 50) * 0.04, 0);
                    Vec3 eye = b.position().add(f.scale(4)).add(0, h * 0.9, 0);
                    return new Shot(eye, stand, 34, 0, near(t, line + 50), true);
                }
                if (t < grant) return new Shot(fp.add(f.scale(h * 1.7)).add(right.scale(h * 0.6)).add(0, -h * 0.2, 0), fp, 46, 0, near(t, line + 90));
                if (t < turn - 2) {
                    // under him, up past his raised arms to the sky
                    Vec3 eye = b.position().add(f.scale(h * 2.4)).add(right.scale(-h * 0.8)).add(0, 0.3, 0);
                    return new Shot(eye, fp.add(0, h * 0.5, 0), 66, 0, near(t, grant));
                }
                if (t < turn + 34) {
                    // the moon itself, a long lens: it turns
                    Vec3 eye = b.position().add(0, h * 0.5 + 14, 0).add(right.scale(h * 1.6 + 2));
                    return new Shot(eye, moon, 22, 0, near(t, turn - 2), true);
                }
                // low behind him, the dead's moon over him
                Vec3 flat = toMoon.multiply(1, 0, 1).normalize();
                Vec3 eye = b.position().subtract(flat.scale(h * 3.0)).add(0, 0.6, 0);
                return new Shot(eye, up(eye, flat, 25), 66, 0, near(t, turn + 34), true);
            }
            case P4_SOULS -> {
                int feel = VoiceLines.beat("p4.shut", 592);
                if (t < 56) {
                    // high over the sand: the souls pouring out of every stand into him
                    Vec3 eye = c.add(f.scale(-arenaA * 0.5)).add(right.scale(arenaA * 0.3)).add(0, 16, 0);
                    return new Shot(eye, body, 80, 0, near(t, 0), true);
                }
                if (t < 112) {
                    // a section of the stands: the fans' souls leaving them, the bone left behind
                    Vec3 dir = f.scale(-1);
                    Vec3 stand = c.add(dir.scale(arenaB + 9)).add(0, 7, 0);
                    Vec3 eye = stand.add(dir.scale(-14)).add(right.scale(4)).add(0, 1.5, 0);
                    return new Shot(eye, stand, 62, 0, near(t, 56), true);
                }
                if (t < 200 && !band.isEmpty()) {
                    // the band giving theirs, one by one
                    Vec3 eye = stage.add(stageFacing.scale(12)).add(0, 3.2, 0);
                    return new Shot(eye, stage.add(0, 1.6, 0), 64, 0, near(t, 112), true);
                }
                Vec3 fp = BossRenderer.facePos(b);
                if (t < feel) {
                    double push = Math.min(1, (t - 200) / 14.0);
                    return new Shot(fp.add(f.scale(h * (2.0 - 0.3 * push))).add(0, -h * 0.2, 0), fp, 46, 0, near(t, 200));
                }
                // the scream: a whip back, the frame shaking
                double k = Math.min(1, (t - feel) / 8.0);
                return new Shot(body.add(f.scale(h * (2.0 + 2.6 * k))).add(0, -h * 0.4, 0), body, 70, (float) Math.sin(t * 1.9) * 3F, near(t, feel));
            }
            case P4_HALFBAKED -> {
                int line = VoiceLines.beat("p4.halfbaked", 156), burst = VoiceLines.beat("p4.streaks", 257), flash = VoiceLines.beat("p4.flash", 610),
                        guardian = VoiceLines.beat("p4.guardian", 555);
                Vec3 fp = BossRenderer.facePos(b);
                if (t < burst) {
                    double push = Math.min(1, t / (double) burst);
                    return new Shot(fp.add(f.scale(h * (2.0 - push * 0.4))).add(right.scale(h * 0.3)), fp, 46, 0, near(t, 0));
                }
                if (t < flash + 8) {
                    double k = Math.min(1, (t - burst) / 10.0);
                    k = 1 - (1 - k) * (1 - k);
                    return new Shot(body.add(f.scale(h * (2.2 + 2.8 * k))).add(0, h * 0.2 * k, 0), body, t < burst + 4 ? 96 : 72,
                            (float) Math.sin(t * 1.7) * 4F, near(t, burst));
                }
                if (t < guardian - 6) {
                    // the new arena: low on the Final Guardian, circling
                    double ang = 25 + (t - flash - 8) * 0.7;
                    Vec3 eye = b.position().add(yaw(f, ang).scale(h * 3.2)).add(0, h * 0.2, 0);
                    return new Shot(eye, body.add(0, h * 0.15, 0), 62, 0, near(t, flash + 8));
                }
                if (t < guardian + 54) {
                    // his name: from below, his face and the penacho against the sky, pushing in
                    double push = Math.min(1, (t - guardian + 6) / 60.0);
                    return new Shot(fp.add(f.scale(h * (1.9 - 0.4 * push))).add(0, -h * 0.5, 0), fp.add(0, h * 0.15, 0), 50, 0, near(t, guardian - 6));
                }
                // out wide: him in the middle of El Coliseo de los Muertos
                Vec3 eye = c.add(f.scale(arenaA * 0.55)).add(right.scale(arenaA * 0.2)).add(0, 9, 0);
                return new Shot(eye, b.position().add(0, h * 0.5, 0), 66, 0, near(t, guardian + 54), true);
            }
            case P4_BOW -> {
                int form = com.groid.papon.boss.GuardianScene.BOW_FORM, loose = com.groid.papon.boss.GuardianScene.BOW_LOOSE, hit = com.groid.papon.boss.GuardianScene.BOW_HIT, smoke = hit + 30,
                        call = VoiceLines.beat("p4.gape", 182);
                Vec3 handL = BossRenderer.bonePos(b, "hand_l");
                if (handL == null) handL = b.position().add(right.scale(h * 0.4)).add(0, h * 0.6, 0);
                Vec3 flat = toMoon.multiply(1, 0, 1).normalize();
                Vec3 side = new Vec3(-flat.z, 0, flat.x);
                if (t < 30) return new Shot(handL.add(f.scale(h * 1.8)).add(right.scale(h * 0.7)).add(0, h * 0.1, 0), handL, 48, 0, near(t, 0));
                if (t < loose) {
                    // over his shoulder down the arrow at the moon, as he draws
                    Vec3 eye = b.position().subtract(flat.scale(h * 2.3)).add(side.scale(-h * 1.3)).add(0, h * 1.25, 0);
                    Vec3 aim = BossRenderer.facePos(b).add(toMoon.scale(24));
                    return new Shot(eye, aim, 58 - (t - 30) * 0.3F, 0, near(t, 30), true);
                }
                if (t < smoke) {
                    // beside him, up the streak into the moon: the hit
                    Vec3 eye = b.position().add(side.scale(h * 2.2)).add(0, h * 0.4, 0);
                    return new Shot(eye, moon, t < hit ? 46 - (t - loose) * 1.6F : 26, t >= hit && t < hit + 8 ? (float) Math.sin(t * 2.3) * 2F : 0,
                            t == loose, true);
                }
                com.groid.papon.boss.SkySerpentEntity sp = mc.level.getEntitiesOfClass(com.groid.papon.boss.SkySerpentEntity.class,
                        b.getBoundingBox().inflate(200), e -> true).stream().findFirst().orElse(null);
                Vec3 look = sp != null ? sp.portal() : moon;
                if (t < call - 4) {
                    // the sky torn open: black smoke over the moon's side
                    Vec3 eye = c.add(flat.scale(-arenaA * 0.4)).add(0, 6, 0);
                    return new Shot(eye, look, 64, 0, near(t, smoke), true);
                }
                // calling them down: from low behind him, the bow up, the smoke beyond
                Vec3 eye = b.position().subtract(flat.scale(h * 1.8)).add(side.scale(h * 1.1)).add(0, 0.5, 0);
                return new Shot(eye, b.position().add(flat.scale(10)).add(0, h * 1.6, 0), 68, 0, near(t, call - 4), true);
            }
            case P4_SERPENTS -> {
                java.util.List<com.groid.papon.boss.SkySerpentEntity> sps = mc.level.getEntitiesOfClass(com.groid.papon.boss.SkySerpentEntity.class,
                        b.getBoundingBox().inflate(200), e -> true);
                com.groid.papon.boss.SkySerpentEntity a = sps.stream().filter(e -> e.kind() == 0).findFirst().orElse(null);
                com.groid.papon.boss.SkySerpentEntity bb = sps.stream().filter(e -> e.kind() == 1).findFirst().orElse(a);
                float partial = mc.getFrameTime();
                Vec3 flat = toMoon.multiply(1, 0, 1).normalize();
                if (a == null) return new Shot(b.position().add(f.scale(h * 3)).add(0, h * 0.5, 0), body, 60, 0, near(t, 0));
                Vec3 headA = a.path().at(a.head(partial)), headB = bb.path().at(bb.head(partial));
                if (t < 56) {
                    // out of the smoke: their heads coming through
                    Vec3 eye = c.add(flat.scale(-arenaA * 0.3)).add(0, 8, 0);
                    return new Shot(eye, headA.lerp(headB, 0.5), 54, 0, near(t, 0), true);
                }
                if (t < 124) {
                    // from the sand beside him, craning up as it comes over: how big it is
                    Vec3 eye = b.position().add(right.scale(h * 1.8)).add(f.scale(-h * 0.6)).add(0, 0.8, 0);
                    return new Shot(eye, headA, 78, 0, near(t, 56), true);
                }
                if (t < 160) {
                    // a long lens on Kukulcan's gold mask
                    Vec3 eye = c.add(0, 34, 0).add(headB.subtract(c).multiply(1, 0, 1).scale(0.3));
                    return new Shot(eye, headB, 30, 0, near(t, 124), true);
                }
                if (t < 238 && !band.isEmpty()) {
                    // (2026-10-06, the user: "they are supposed to be hyping each other out") the band, up on their toes, egging each
                    // other on (the singer's "are you ready?", their roar back): from the sand, pushing in over the singer
                    double push = Mth.clamp((t - 160) / 78.0, 0, 1);
                    Vec3 front = singer != null ? singer.position() : stage;
                    Vec3 faces = front.lerp(stage, 0.35).add(0, 1.6, 0);
                    Vec3 eye = front.add(stageFacing.scale(10.5 - 3.5 * push)).add(0, 1.8, 0);
                    return new Shot(eye, faces, 56 - 8 * (float) push, 0, near(t, 160), true);
                }
                // high over it all: the two of them circling the coliseum of the dead
                Vec3 eye = c.add(flat.scale(arenaA * 2.0)).add(0, 70, 0);
                return new Shot(eye, c.add(0, 18, 0), 74, 0, near(t, 160) || near(t, 238), true);
            }
            case P4_TALKING -> {
                Vec3 fp = BossRenderer.facePos(b);
                if (t < 14) return new Shot(fp.add(f.scale(h * 1.8)).add(0, -h * 0.3, 0), fp, 50, 0, near(t, 0));
                return new Shot(body.add(f.scale(h * 2.9)).add(right.scale(h * 0.8)).add(0, -h * 0.35, 0), body.add(0, h * 0.3, 0), 64, 0, near(t, 14));
            }
            case P4_TOBAND -> {
                Vec3 eye = body.subtract(f.scale(h * 2.2)).add(right.scale(h * 1.3)).add(0, h * 0.25, 0);
                return new Shot(eye, body.add(f.scale(5)), 58, 0, near(t, 0));
            }
            case P4_HONOR -> {
                // (2026-10-05, the user: "the camera needs to be steady instead of constantly switching") one unbroken shot: side
                // on to the two of them from the sand, pushing in slowly while he asks for one last song; when the brass comes in
                // it pans, unhurried, onto the trumpets. It used to cut four times (one shot under a second), and its side was
                // chosen against the arena's middle, which lies almost on the line between him and the singer: the camera flipped
                // from one side of them to the other as he swayed, cutting every time.
                int song = VoiceLines.beat("p4.song", 128);
                int fa = VoiceLines.beat("p4.farewell_a", 104), nod = VoiceLines.beat("p4.nod", 270);
                if (t >= fa - 6 && t < nod - 4 && !band.isEmpty()) {
                    // (2026-10-06) their own moment: one shot on the stage from the sand while they say goodbye to each
                    // other, pushing in slowly; back on the two of them for the singer's answer to him
                    float k = Mth.clamp((t - fa + 6) / (float) Math.max(1, nod - fa), 0F, 1F);
                    Vec3 side = new Vec3(-stageFacing.z, 0, stageFacing.x);
                    Vec3 at = stage.add(0, 1.5, 0);
                    Vec3 eye = at.add(stageFacing.scale(11.5 - 2.5 * k)).add(side.scale(2.2)).add(0, 1.4 - 0.3 * k, 0);
                    return new Shot(eye, at, 46, 0, near(t, fa - 6));
                }
                Vec3 sf = singer != null ? singer.position().add(0, singer.getBbHeight() * 0.72, 0) : stage.add(0, 1.5, 0);
                Vec3 hf = b.position().add(0, h * 0.62, 0);               // his face's height off his feet (the tracked bone sways)
                Vec3 mid = hf.lerp(sf, 0.5);
                Vec3 across = sf.subtract(hf).multiply(1, 0, 1);
                Vec3 perp = across.lengthSqr() < 1e-4 ? right : new Vec3(-across.z, 0, across.x).normalize();
                Vec3 fixedSide = new Vec3(-stageFacing.z, 0, stageFacing.x);  // the stage's own side: never changes in the scene
                if (perp.dot(fixedSide) < 0) perp = perp.scale(-1);
                float push = Mth.clamp(t / (float) Math.max(1, song), 0F, 1F);
                push = push * push * (3 - 2 * push);
                // wide enough for both of them and his wings, a little round toward the singer's side so his face shows
                Vec3 toSinger = across.lengthSqr() < 1e-4 ? f : across.normalize();
                Vec3 eye = mid.add(perp.scale(14.0 - 3.0 * push)).add(toSinger.scale(2.5)).add(0, 3.2 - 0.6 * push, 0);
                Vec3 look = mid;
                if (t > song) {
                    java.util.List<com.groid.papon.boss.MariachiEntity> horns = band.stream().filter(m -> m.getRole().instrument.equals("trumpet")).toList();
                    Vec3 at = horns.isEmpty() ? stage : horns.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / horns.size());
                    float pan = Mth.clamp((t - song) / 40F, 0F, 1F);
                    pan = pan * pan * (3 - 2 * pan);
                    look = mid.lerp(at.add(0, 1.4, 0), pan);
                    eye = eye.add(at.subtract(mid).multiply(1, 0, 1).scale(0.12 * pan));
                }
                return new Shot(eye, look, 50 - 4 * push, 0, near(t, 0) || near(t, nod - 4), true);
            }
            case P4_MUCHACHAS -> {
                int clap = VoiceLines.beat("p4.clap", 50), twirl = VoiceLines.beat("p4.twirl", 112), dip = VoiceLines.beat("p4.dip", 170);
                Vec3 fp = BossRenderer.facePos(b);
                java.util.List<com.groid.papon.boss.SalsaDancerEntity> ds = mc.level.getEntitiesOfClass(com.groid.papon.boss.SalsaDancerEntity.class,
                        b.getBoundingBox().inflate(80), e -> true);
                Vec3 toC = c.subtract(fp).multiply(1, 0, 1).normalize();
                if (t < clap + 6 || ds.isEmpty()) return new Shot(fp.add(toC.scale(h * 2.2)).add(new Vec3(-toC.z, 0, toC.x).scale(h * 0.5)), fp, 50, 0, near(t, 0));
                Vec3 dc = ds.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / ds.size());
                if (t < twirl) {
                    // the muchachas rising by the stage in green fire
                    Vec3 in = c.subtract(dc).multiply(1, 0, 1).normalize();
                    return new Shot(dc.add(in.scale(15)).add(0, 3.5, 0), dc.add(0, 1.6, 0), 62, 0, near(t, clap + 6), true);
                }
                com.groid.papon.boss.SalsaDancerEntity d = ds.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(b))).orElse(ds.get(0));
                Vec3 mid = b.position().lerp(d.position(), 0.5);
                Vec3 across = d.position().subtract(b.position()).multiply(1, 0, 1);
                Vec3 toHer = across.lengthSqr() < 1e-4 ? f : across.normalize();
                Vec3 perp = new Vec3(-toHer.z, 0, toHer.x);
                if (perp.dot(c.subtract(mid)) < 0) perp = perp.scale(-1);
                // side on from the sand (his wings are folded for the dance): the twirl, then the dip
                Vec3 dir = perp.add(toHer.scale(0.25)).normalize();
                double ang = (t - twirl) * 0.2;
                if (t < dip) return new Shot(mid.add(yaw(dir, ang).scale(10.5)).add(0, 2.6, 0), mid.add(0, h * 0.4, 0), 56, 0, near(t, twirl), true);
                return new Shot(mid.add(yaw(dir, ang - 25).scale(8.0)).add(0, 1.4, 0), mid.add(0, h * 0.25, 0), 54, 0, near(t, dip), true);
            }
            case P4_GOODTIME -> {
                int line = VoiceLines.beat("p4.goodtime", 40), erupt = VoiceLines.beat("p4.erupt", 103);
                Vec3 fp = BossRenderer.facePos(b);
                Vec3 you = mc.player.getEyePosition();
                int dance = VoiceLines.beat("p4.dance", 24);
                if (t < dance + 30) {
                    // over your shoulder: him striding at you
                    Vec3 toYou = you.subtract(fp).multiply(1, 0, 1);
                    double far = Math.min(toYou.length() * 0.8, h * 5);
                    toYou = toYou.normalize();
                    return new Shot(fp.add(toYou.scale(far)).add(new Vec3(-toYou.z, 0, toYou.x).scale(h * 0.6)).add(0, -h * 0.15, 0), fp, 54, 0, near(t, 0));
                }
                if (t < line) {
                    // "This was never a fight, amigo. It is a dance.": a slow push on his face, from a touch below
                    double push = Math.min(1, (t - dance - 30) / 70.0);
                    return new Shot(fp.add(f.scale(h * (2.2 - 0.6 * push))).add(right.scale(-h * 0.25)).add(0, -h * 0.25, 0), fp, 46, 0, near(t, dance + 30));
                }
                if (t < erupt + 4) {
                    // close: the scream, punched in
                    float punch = (float) Math.min(1, (t - line) / 6.0);
                    return new Shot(fp.add(f.scale(h * (1.7 - 0.3 * punch))).add(right.scale(h * 0.2)).add(0, -h * 0.2, 0), fp, 48 - 12 * punch,
                            (float) Math.sin(t * 2.1) * 1.5F * punch, near(t, line));
                }
                // round him as the bowl erupts, till the first word
                double ang = (t - erupt) * 1.4;
                return new Shot(body.add(yaw(f, ang).scale(h * 3.2)).add(0, h * 0.25, 0), body.add(0, h * 0.2, 0), 70, 0, near(t, erupt + 4));
            }
            default -> {
                return null;
            }
        }
    }

    @Nullable
    private static Shot phaseThreeShot(PaponBossEntity b, BossState s, int t, Vec3 f0, Vec3 right0) {
        if (!s.phaseThree()) return null;
        Minecraft mc = Minecraft.getInstance();
        // the way his body (the model) faces, not where his head was last told to look
        Vec3 f = Vec3.directionFromRotation(0, b.yBodyRot);
        Vec3 right = new Vec3(-f.z, 0, f.x);
        float h = b.getBbHeight();
        Vec3 body = b.position().add(0, h * 0.55, 0);
        // his face: the ascended model sits lower in its (bigger) box, so his eyes are lower down it
        Vec3 face = b.position().add(0, h * (b.isAscended() ? 0.62 : 0.69), 0);
        java.util.List<com.groid.papon.boss.MariachiEntity> band = mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class,
                b.getBoundingBox().inflate(64), e -> !e.hired());
        com.groid.papon.boss.MariachiEntity singer = band.stream().filter(m -> m.getRole().singer()).findFirst().orElse(null);
        Vec3 stageFacing = singer != null ? Vec3.directionFromRotation(0, singer.stageYaw()) : f.scale(-1);
        Vec3 stageSide = new Vec3(-stageFacing.z, 0, stageFacing.x);
        Vec3 stage = band.isEmpty() ? b.position().add(f.scale(10))
                : band.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / band.size());
        Vec3 center = singer != null ? singer.position().add(stageFacing.scale(com.groid.papon.boss.Coliseum.B - 5.6)).add(0, -1, 0) : b.position();
        Vec3 singerFace = singer != null ? singer.position().add(0, singer.getBbHeight() * 0.72, 0) : stage.add(0, 1.5, 0);
        switch (s) {
            case P3_KNOCKBACK -> {
                int fall = VoiceLines.beat("knock.fall", 54), knee = VoiceLines.beat("knock.knee", 76),
                        up = VoiceLines.beat("knock.up", 130);
                if (t < 16) {
                    // in front of his face as he is blown away from the lens, down onto the sand
                    Vec3 eye = face.add(f.scale(5.2 + t * 0.15)).add(right.scale(1.2)).add(0, -0.4, 0);
                    return new Shot(eye, face, 50 + (t >= 13 && t < 16 ? 10 : 0), t >= 14 ? (float) Math.sin(t * 2.7) * 5F : 0, t == 0);
                }
                if (t < fall - 4) {
                    // straight down on him, flat on his back, his chest heaving: a slow push in
                    Vec3 head = b.position().subtract(f.scale(h * 0.6)).add(0, 0.5, 0);
                    double k = (t - 16) / (double) Math.max(1, fall - 20);
                    return new Shot(head.add(0, 4.4 - 1.3 * k, 0).add(f.scale(0.4)), head, 50, (float) Math.sin(t * 0.05) * 3F, t == 16);
                }
                if (t < knee) {
                    // low on the sand at his side: an arm pushes him up, and gives way
                    Vec3 mid = b.position().add(0, 0.6, 0);
                    return new Shot(mid.add(right.scale(4.6)).add(f.scale(0.8)).add(0, -0.2, 0), mid, 52, 0, t == fall - 4);
                }
                if (t < up) {
                    // from the ground in front of him, on one knee: "Hhh... that one... HURT.", the lip wiped
                    Vec3 kneel = b.position().add(0, h * 0.46, 0);
                    double k = (t - knee) / (double) Math.max(1, up - knee);
                    return new Shot(kneel.add(f.scale(5.2 - 0.8 * k)).add(right.scale(0.9)).add(0, -0.5, 0), kneel, 48, 0, t == knee);
                }
                // up, swaying on his feet: over your shoulder, his face (2026-12-28; it was from below, and nobody there)
                return new Shot(b.position().add(f.scale(7.6)).add(right.scale(-0.4)).add(0, 1.75, 0), face, 46, (float) Math.sin(t * 0.2) * 3F, t == up);
            }
            case P3_GLARE -> {
                int noise = VoiceLines.beat("glare.noise", 34), focus = VoiceLines.beat("glare.focus", 84),
                        scare = VoiceLines.beat("glare.scare", 114), faceAt = VoiceLines.beat("glare.face", 148),
                        ns = VoiceLines.beat("glare.notstyle", 158), rp = VoiceLines.beat("glare.realplay", 230);
                if (t < faceAt) {
                    // through his eyes: everything swimming, the band's song muffled in his ears (client/SongPlayer); his head
                    // lolls round the bowl, drags round to the band stand, and the blur pulls into focus on them as his eyes
                    // zoom in; they see him and freeze
                    pov = b;
                    Vec3 eye = b.position().add(f.scale(b.getBbWidth() * 0.55)).add(0, h * 0.74, 0);
                    Vec3 bandAt = singer != null ? stage.add(0, 1.3, 0) : eye.add(f.scale(10));
                    double yaw0 = Math.sin(noise * 0.06) * 0.9 + 0.3, pitch0 = 0.15 + Math.sin(noise * 0.11) * 0.12;
                    Vec3 lolled = eye.add(f.scale(Math.cos(yaw0)).add(right.scale(Math.sin(yaw0))).add(0, pitch0, 0).scale(12));
                    if (t < noise) {
                        double yaw = Math.sin(t * 0.06) * 0.9 + 0.3, pitch = 0.15 + Math.sin(t * 0.11) * 0.12;
                        Vec3 dir = f.scale(Math.cos(yaw)).add(right.scale(Math.sin(yaw))).add(0, pitch, 0);
                        blurWant = 9F;
                        return new Shot(eye.add(0, Math.sin(t * 0.21) * 0.04, 0), eye.add(dir.scale(12)), 74, (float) Math.sin(t * 0.08) * 7F, t == 0);
                    }
                    if (t < focus) {
                        double k = smooth(Math.min(1, (t - noise) / (double) Math.max(1, focus - noise)));
                        blurWant = 9F;
                        return new Shot(eye, lolled.lerp(bandAt, k), 74, (float) ((1 - k) * Math.sin(t * 0.08) * 7F), false);
                    }
                    double k = smooth(Math.min(1, (t - focus) / 22.0));
                    blurWant = (float) (9 * Math.max(0, 1 - (t - focus) / 12.0));
                    float jolt = t >= scare && t < scare + 6 ? (float) Math.sin(t * 2.5) * 2F : 0;
                    return new Shot(eye, bandAt, (float) (74 - 52 * k), jolt, false);
                }
                if (t < rp) {
                    // his face, furious, close; pushing in through "...who do you think I AM?!"
                    double k = Math.min(1, (t - faceAt) / (double) Math.max(20, rp - faceAt));
                    return new Shot(face.add(f.scale(5.2 - 1.2 * k)).add(right.scale(0.5)).add(0, -0.35, 0), face, 42 - (float) k * 6,
                            t >= ns && t < ns + 10 ? (float) Math.sin(t * 2.2) * 2F : 0, t == faceAt);
                }
                // "Let me show you how to REALLY play.": low, in front of him, up into his face
                return new Shot(face.add(f.scale(4.0)).add(right.scale(-1.1)).add(0, -1.1, 0), face, 46, 0, t == rp);
            }
            case P3_STALK -> {
                // backing away in front of him as he comes: his face, and the band waiting behind the lens
                double toBand = singer != null ? b.position().distanceTo(singer.position()) : 8;
                double d = Mth.clamp(toBand - 1.2, 3.2, 5.5);
                return new Shot(face.add(f.scale(d)).add(right.scale(0.8)).add(0, -0.5, 0), face, 46, 0, t == 0);
            }
            case P3_SNATCH -> {
                int grab = VoiceLines.beat("snatch.grab", 22);
                if (t < grab - 4) {
                    // over the singer's shoulder, up into his face
                    Vec3 eye = singer != null ? singer.position().subtract(stageFacing.scale(0.4)).add(stageSide.scale(1.9)).add(0, singer.getBbHeight() + 0.9, 0)
                            : face.add(f.scale(4));
                    return new Shot(eye, face, 46, 0, t == 0);
                }
                if (t < grab + 26) {
                    // his face as he rips it away and holds it up
                    return new Shot(face.add(f.scale(4.6)).add(right.scale(1.8)).add(0, -0.2, 0), face.add(0, 0.5, 0), 52,
                            t >= grab && t < grab + 4 ? (float) Math.sin(t * 2.4) * 3F : 0, t == grab - 4);
                }
                // the band cowering
                return new Shot(stage.add(stageFacing.scale(7.5)).add(stageSide.scale(-3)).add(0, 2.2, 0), stage.add(0, 1.0, 0), 58, 0, t == grab + 26);
            }
            case P3_DANCE -> {
                if (!b.inColiseum() || singer == null) { return new Shot(face.add(f.scale(4.6)).add(0, -0.2, 0), face, 42, 0, t == 0); }
                int drop = VoiceLines.beat("dance.drop", 42), ln = VoiceLines.beat("dance.line", drop + 66);
                if (t < drop) return new Shot(singerFace.add(stageFacing.scale(3.6 - t * 0.015)).add(stageSide.scale(-0.7)), singerFace, 44, 0, t == 0);
                int under = (drop + ln) / 2 - 2;
                if (t >= under && t < ln - 10) {
                    // and him in the middle of it, from the sand, all of the bowl alight behind him (the name of his song still up: client/TitleCard)
                    double k = (t - under) / (double) (ln - 10 - under);
                    return new Shot(face.add(f.scale(8.6 - 1.2 * k)).add(right.scale(-2.6 + 1.2 * k)).add(0, -1.5, 0), face.add(0, 0.1, 0), 58, 0, t == under);
                }
                if (t < ln - 10) {
                    // the band crashes in and the fire comes back round the whole bowl: high, behind the band, out over it
                    double k = Math.min(1, (t - drop) / 22.0), on = (t - drop) * 0.02;
                    Vec3 eye = stage.subtract(stageFacing.scale(4 + 2 * k)).add(0, 9 + 3 * k + on, 0);
                    return new Shot(eye, center.add(0, 2, 0), 76, t < drop + 6 ? (float) Math.sin(t * 2.6) * 4F : 0, t == drop, true);
                }
                // "Now... let's DANCE.": close, and closer
                double k = Math.min(1, (t - (ln - 10)) / 50.0);
                return new Shot(face.add(f.scale(5.0 - 1.0 * k)).add(right.scale(0.4)).add(0, -0.3, 0), face, 44 - (float) k * 6, 0, t == ln - 10);
            }
            default -> {
                return null;
            }
        }
    }

    /** The band member playing {@code role} (or, null, the singer), else {@code fallback}. */
    @Nullable
    private static com.groid.papon.boss.MariachiEntity role(java.util.List<com.groid.papon.boss.MariachiEntity> band,
                                                            @Nullable com.groid.papon.boss.BandRole role,
                                                            @Nullable com.groid.papon.boss.MariachiEntity fallback) {
        for (com.groid.papon.boss.MariachiEntity m : band) if (role == null ? m.getRole().singer() : m.getRole() == role) return m;
        return fallback;
    }

    /**
     * The cut to the band mid-fight (P2_CUTAWAY, 1.8 s, two quick shots):
     *   TRUMPETS   low in front of the three of them as the horns come up; then along the row, the bells flaring
     *   VIOLINS    in tight on a bow arm flying over the strings; then gliding along the three fiddles
     *   GUITARRON  from the floor up the big guitarron to Gordo; then his face, deep in it
     *   STRINGS    the vihuela's strumming hand; then the guitarist's face
     *   CORO       the three of them lifting their mics; then in on the middle one singing
     *   STANDS     from the sand up at the fans going wild, flags waving; then from the top rows down over their heads
     */
    @Nullable
    private static Shot cutawayShot(PaponBossEntity b, PaponBossEntity.Cutaway c, int t, java.util.List<com.groid.papon.boss.MariachiEntity> band,
                                    Vec3 sf, Vec3 ss) {
        boolean second = t >= 18;
        int tt = second ? t - 18 : t;
        double k = tt / 18.0;
        boolean cut = t == 0 || t == 18;
        if (c == PaponBossEntity.Cutaway.STANDS) {
            // the long side of the bowl nearest him: up at the stands from the sand, then down over the fans from the top rows
            com.groid.papon.boss.ColiseumCrowdEntity crowd = Minecraft.getInstance().level.getEntitiesOfClass(
                    com.groid.papon.boss.ColiseumCrowdEntity.class, b.getBoundingBox().inflate(80), e -> true).stream().findFirst().orElse(null);
            Vec3 ctr = crowd != null ? crowd.position() : b.position();
            Vec3 out = new Vec3(b.getX() >= ctr.x ? 1 : -1, 0, 0);
            Vec3 along = new Vec3(0, 0, 1);
            int a = com.groid.papon.boss.Coliseum.A;
            if (!second) {
                Vec3 eye = ctr.add(out.scale(a - 7)).add(along.scale(-6 + 5 * k)).add(0, 1.2, 0);
                return new Shot(eye, ctr.add(out.scale(a + 9)).add(along.scale(2 + 4 * k)).add(0, 9, 0), 72, 0, cut, true);
            }
            Vec3 eye = ctr.add(out.scale(a + 11)).add(along.scale(4 - 6 * k)).add(0, 15, 0);
            return new Shot(eye, b.position().add(0, b.getBbHeight() * 0.5, 0), 70, 0, cut);
        }
        Shot sh = bandCut(c, second, k, cut, band, sf, ss);
        return sh == null ? null : new Shot(clearOfBand(sh.eye(), band), sh.lookAt(), sh.fov(), sh.roll(), sh.cut(), sh.free());
    }

    /** A camera inside one of the band (they stand close on the stage): up over his head instead. */
    private static Vec3 clearOfBand(Vec3 eye, java.util.List<com.groid.papon.boss.MariachiEntity> band) {
        for (int pass = 0; pass < 2; pass++) {
            for (com.groid.papon.boss.MariachiEntity m : band) {
                net.minecraft.world.phys.AABB box = m.getBoundingBox().inflate(0.45, 0.2, 0.45);
                if (box.contains(eye)) eye = new Vec3(eye.x, box.maxY + 0.35, eye.z);
            }
        }
        return eye;
    }

    @Nullable
    private static Shot bandCut(PaponBossEntity.Cutaway c, boolean second, double k, boolean cut,
                                java.util.List<com.groid.papon.boss.MariachiEntity> band, Vec3 sf, Vec3 ss) {
        com.groid.papon.boss.MariachiEntity m1 = member(band, c, 0), m2 = member(band, c, 1), m3 = member(band, c, 2);
        if (m1 == null) return null;
        if (c == PaponBossEntity.Cutaway.VIOLINS) {
            // the front-most fiddler for the close-up (the others stand behind him)
            com.groid.papon.boss.MariachiEntity front = m1;
            for (com.groid.papon.boss.MariachiEntity m : new com.groid.papon.boss.MariachiEntity[]{m2, m3}) {
                if (m != null && m.position().dot(sf) > front.position().dot(sf)) front = m;
            }
            if (!second) {
                Vec3 f = Vec3.directionFromRotation(0, front.getYRot());
                Vec3 belly = front.position().add(f.scale(0.7)).add(0, front.getBbHeight() * 0.42, 0);
                return new Shot(belly.add(sf.scale(2.1)).add(ss.scale(-0.9 + 0.8 * k)).add(0, 0.45, 0), belly.add(0, 0.15, 0), 46, 0, cut);
            }
        }
        Vec3 f1 = Vec3.directionFromRotation(0, m1.getYRot());
        Vec3 s1 = new Vec3(-f1.z, 0, f1.x);
        Vec3 face1 = m1.position().add(0, m1.getBbHeight() * 0.72, 0);
        Vec3 belly1 = m1.position().add(f1.scale(0.7)).add(0, m1.getBbHeight() * 0.38, 0);
        switch (c) {
            case TRUMPETS -> {
                Vec3 mid = m3 != null ? m1.position().lerp(m3.position(), 0.5) : m1.position();
                if (!second) {
                    // over the heads of the fiddles in front of them, pushing in on the horns as they come up
                    Vec3 at = mid.add(0, m1.getBbHeight() * 0.8, 0);
                    return new Shot(mid.add(sf.scale(3.4 - 0.8 * k)).add(0, m1.getBbHeight() + 1.0, 0), at, 54 - (float) k * 6, 0, cut);
                }
                // along the row from the end, the bells in a line
                Vec3 end = m3 != null ? m3.position() : m1.position();
                Vec3 dir = end.subtract(m1.position()).multiply(1, 0, 1);
                dir = dir.lengthSqr() < 1e-3 ? ss : dir.normalize();
                Vec3 eye = m1.position().subtract(dir.scale(2.4)).add(sf.scale(1.2 + 0.4 * k)).add(0, m1.getBbHeight() * 1.05, 0);
                return new Shot(eye, end.add(0, m1.getBbHeight() * 0.8, 0), 50, 0, cut);
            }
            case VIOLINS -> {
                if (!second) {
                    // the bow arm, close, sliding past
                    return new Shot(belly1.add(sf.scale(1.9)).add(s1.scale(-1.4 + 1.0 * k)).add(0, 0.5, 0), belly1.add(0, 0.2, 0), 44, 0, cut);
                }
                Vec3 end = m3 != null ? m3.position() : m1.position().add(ss.scale(3));
                Vec3 at = m1.position().lerp(end, k).add(0, m1.getBbHeight() * 0.6, 0);
                return new Shot(at.add(sf.scale(3.2)).add(0, 0.4, 0), at, 52, 0, cut);
            }
            case GUITARRON -> {
                if (!second) {
                    // from the floor, up the big guitarron to him
                    return new Shot(m1.position().add(f1.scale(2.4)).add(s1.scale(-0.9)).add(0, 0.25, 0), belly1.lerp(face1, 0.3 * k), 60, 0, cut);
                }
                return new Shot(face1.add(f1.scale(2.6 - 0.5 * k)).add(s1.scale(-0.6)).add(0, -0.1, 0), face1, 44, 0, cut);
            }
            case STRINGS -> {
                if (!second) return new Shot(belly1.add(f1.scale(1.8)).add(s1.scale(1.2)).add(0, 0.4, 0), belly1, 44, 0, cut);
                com.groid.papon.boss.MariachiEntity g = m2 != null ? m2 : m1;
                Vec3 gf = Vec3.directionFromRotation(0, g.getYRot());
                Vec3 face = g.position().add(0, g.getBbHeight() * 0.72, 0);
                return new Shot(face.add(gf.scale(2.8 - 0.4 * k)).add(new Vec3(-gf.z, 0, gf.x).scale(0.7)), face, 46, 0, cut);
            }
            case CORO -> {
                Vec3 mid = m2 != null ? m2.position() : m1.position();
                if (!second) {
                    Vec3 at = mid.add(0, m1.getBbHeight() * 0.7, 0);
                    return new Shot(at.add(sf.scale(4.4 - 0.6 * k)).add(0, -0.2, 0), at, 56, 0, cut);
                }
                com.groid.papon.boss.MariachiEntity g = m2 != null ? m2 : m1;
                Vec3 face = g.position().add(0, g.getBbHeight() * 0.72, 0);
                return new Shot(face.add(sf.scale(2.6 - 0.3 * k)).add(ss.scale(0.6)), face, 42, 0, cut);
            }
            default -> {
                return null;
            }
        }
    }

    /** The {@code i}th member of the band playing what a cutaway is about (stage order). */
    @Nullable
    private static com.groid.papon.boss.MariachiEntity member(java.util.List<com.groid.papon.boss.MariachiEntity> band, PaponBossEntity.Cutaway c, int i) {
        java.util.List<com.groid.papon.boss.MariachiEntity> l = band.stream().filter(m -> switch (c) {
            case TRUMPETS -> m.getRole().instrument.equals("trumpet");
            case VIOLINS -> m.getRole().instrument.equals("violin");
            case GUITARRON -> m.getRole() == com.groid.papon.boss.BandRole.GUITARRON;
            case STRINGS -> m.getRole() == com.groid.papon.boss.BandRole.VIHUELA || m.getRole() == com.groid.papon.boss.BandRole.GUITAR;
            case CORO -> m.getRole().coro();
            default -> false;
        }).sorted(Comparator.comparingInt(m -> m.getRole().ordinal())).toList();
        return i < l.size() ? l.get(i) : null;
    }

    // ------------------------------------------------------------------ the camera

    private static void start(Minecraft mc, Shot shot) {
        active = true;
        savedType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        camera = new Marker(EntityType.MARKER, mc.level);
        place(shot, true);
        mc.setCameraEntity(camera);
    }

    /** Whose camera is looked through: the engine's in a cutscene, the marker itself while you play (a QTE, the duel, the dance, its fist). */
    private static void carry(Minecraft mc) {
        if (!ENGINE) return;
        // (the engine looks away from the dead: for them it is the marker)
        boolean want = !qte && !duelShot && mc.player.isAlive();
        if (want && !FightScene.running()) {
            // the engine goes back to whatever it was looked through before it: you, never the marker
            mc.setCameraEntity(mc.player);
            FightScene.start(camera.position(), camera.getYRot());
        } else if (!want && filmed) {
            mc.setCameraEntity(camera);
            FightScene.stop();
        }
        filmed = want;
    }

    /** Nothing new this tick: it stands still where it got to. */
    private static void hold() {
        camera.setPos(camera.getX(), camera.getY(), camera.getZ());
        camera.setOldPosAndRot();
    }

    /** After the engine's own tick: it puts back the view it found, first person; this is the one you had. */
    static void afterTick() {
        if (lateType == null) return;
        Minecraft.getInstance().options.setCameraType(lateType);
        lateType = null;
    }

    private static void stop(Minecraft mc) {
        active = false;
        truckShot = 0;
        cook = null;
        lastBossState = -1;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        if (filmed) {
            FightScene.stop();
            lateType = savedType;
        }
        filmed = false;
        if (savedType != null) mc.options.setCameraType(savedType);
        savedType = null;
        camera = null;
        subject = null;
        fov = 70;
        roll = 0;
    }

    private static void moveCamera(Shot shot) {
        if (camera == null) return;
        // a cut is a cut whether or not the shot's tick was seen (t == n can be skipped when the clock follows the server):
        // a new shot far from the camera, or looking somewhere else entirely, is cut to, not swooped to
        // (a shot asks for its cut a few ticks running, in case one is missed: cut once, or its first moments step instead of gliding)
        boolean cut = shot.cut() && !cutAsked || jumped(shot);
        cutAsked = shot.cut();
        place(shot, cut);
        if (cut) {
            fov = fovO = shot.fov();
            roll = rollO = shot.roll();                                  // (a tilt never leans on into the next shot)
        } else {
            fov += (shot.fov() - fov) * 0.3F;
            roll += (shot.roll() - roll) * 0.4F;
        }
    }

    private static boolean cutAsked;

    private static boolean jumped(Shot shot) {
        if (shot.eye().distanceTo(camera.position()) > 4.0) return true;
        Vec3 look = shot.lookAt().subtract(shot.eye());
        if (look.lengthSqr() < 1e-6) return false;
        return look.normalize().dot(Vec3.directionFromRotation(camera.getXRot(), camera.getYRot())) < 0.55;
    }

    private static void place(Shot shot, boolean cut) {
        Vec3 eye = shot.eye();
        Vec3 d = shot.lookAt().subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        Entity c = camera;
        float prevYaw = c.getYRot();
        // keep yaw continuous so the interpolation never spins the long way round
        yaw = prevYaw + Mth.wrapDegrees(yaw - prevYaw);
        if (cut) {
            c.setPos(eye.x, eye.y, eye.z);
            c.xo = eye.x;
            c.yo = eye.y;
            c.zo = eye.z;
            c.xOld = eye.x;
            c.yOld = eye.y;
            c.zOld = eye.z;
            c.setYRot(yaw);
            c.setXRot(pitch);
            c.yRotO = yaw;
            c.xRotO = pitch;
        } else {
            c.xo = c.getX();
            c.yo = c.getY();
            c.zo = c.getZ();
            c.xOld = c.getX();
            c.yOld = c.getY();
            c.zOld = c.getZ();
            c.yRotO = c.getYRot();
            c.xRotO = c.getXRot();
            Vec3 now = c.position().lerp(eye, 0.5);
            c.setPos(now.x, now.y, now.z);
            c.setYRot(Mth.lerp(0.5F, c.getYRot(), yaw));
            c.setXRot(Mth.lerp(0.5F, c.getXRot(), pitch));
        }
    }
}
