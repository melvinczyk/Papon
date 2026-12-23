package com.groid.papon.boss;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The blocking of the fight's cutscenes in his coliseum: where he stands and which way he faces at every tick of each, and where
 * his challengers are put, as offsets from the middle of the sand. A pure function of the state and its clock, so the server
 * (PaponBossEntity.stage) moves him along it, and the simulator (src/test: fight/FightSim) films the same scene without the game. Wherever
 * the blow that starts a scene lands, the scene is played on its marks: clear of the stage, the wall, the band and his van.
 *
 * x east, z south; the band stand is north (-z), so yaw 180 faces the band and 0 the stands across from it.
 */
public final class Marks {
    /** Offsets from the middle of the floor; {@code y} NaN: his height is the scene's own (he is rising, or held up). */
    public record Mark(double x, double y, double z, float yaw) {
        public Vec3 from(Vec3 centre) { return centre.add(x, Double.isNaN(y) ? 0 : y, z); }
    }

    /** The Día de los Muertos moon: how far off, how high over the band. */
    public static final double MOON_DIST = 220, MOON_ELEV = Math.toRadians(38);

    /** P2_WAIT's clock once the guitarron's chair is kicked: he paces on until they are ready (never the first wait's beats again). */
    public static final int WAIT_ON = 1000;
    private static final int PACE = 120, PACE_DONE = 22, PACE_TILL = 60, BOUND = 9;
    /** Where he is when a scene's challengers are put on their marks. */
    private static final double[] YOU_P2 = {0, 7}, YOU_P3 = {5, 5}, YOU_P4 = {6, 4}, YOU_DEAD = {0, 14}, YOU_LAST = {3, -12}, YOU_END = {0, 6.5};
    private static final double NEAR_BAND_DEAD = -29.6;
    /** What one of his steps covers, px of his model (legs of 4, 46 degrees each way: gen_boss_anims.walk_legs); ticks GeckoLib takes to blend into a clip. */
    private static final double STEP = 5.755;
    private static final int SETTLE = 5;
    /** Over the singer, up on the stage with him ({@code STAGE} high, its edge a block past there), from his side: open to a lens at the end of it. */
    private static final double OVER_X = 2.0, OVER_Z = -14.2, STAGE = 1;

    private Marks() {}

    // ------------------------------------------------------------------ a walk

    /** {@code bounds}: 0 an even pace with a step into it and out of it, -1 as his feet go, -2 there at once, or so many leaps. */
    private record Leg(float from, float to, double x, double y, double z, int bounds, double high) {}
    private record Hop(float from, float to, double h) {}
    private record Turn(float from, float to, float yaw) {}

    private static final class Track {
        final double x, y, z;
        final float yaw;
        final List<Leg> legs = new ArrayList<>();
        final List<Turn> turns = new ArrayList<>();
        final List<Hop> hops = new ArrayList<>();
        final List<Hop> levels = new ArrayList<>();
        /** Its length (0: the state's own). */
        int length;

        Track(double x, double y, double z, float yaw) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }

        /** Over to a place, turning to face the way he goes. */
        Track walk(float from, float to, double tx, double tz) {
            Mark m = at(from);
            face(from, from + Math.min(8, (to - from) / 2), toward(m.x, m.z, tx, tz));
            return slide(from, to, tx, m.y, tz);
        }

        /** Moved there, facing as he does. */
        Track slide(float from, float to, double tx, double ty, double tz) {
            legs.add(new Leg(from, to, tx, ty, tz, 0, 0));
            return this;
        }

        /**
         * On his own feet, {@code steps} of them landing evenly between two ticks: as far as his legs reach and no farther ({@link #STEP}: gen_boss_anims.walk_legs plants
         * each foot), the last of it at the place given. The scene cuts to it at {@code cut}: wherever he was, he is then that far short of it.
         */
        Track steps(float cut, float from, float to, double steps, double size, double tx, double tz, double fx, double fz) {
            double d = Math.max(1e-3, Math.hypot(fx - tx, fz - tz)), far = steps * STEP * size / 16;
            double sx = tx + (fx - tx) / d * far, sz = tz + (fz - tz) / d * far;
            legs.add(new Leg(cut, cut, sx, 0, sz, -2, 0));
            legs.add(new Leg(from, to, tx, 0, tz, -1, 0));
            float way = toward(sx, sz, tx, tz);
            return face(cut - 0.01F, cut, way);
        }

        /** On his own feet from where he is, toward a place, as far as so many steps take him. */
        Track walkOn(float from, float to, double steps, double size, double tx, double tz) {
            Mark m = at(from);
            double d = Math.max(1e-3, Math.hypot(tx - m.x, tz - m.z)), far = Math.min(1, steps * STEP * size / 16 / d);
            face(Math.max(0, from - 5), from + 6, toward(m.x, m.z, tx, tz));
            legs.add(new Leg(from, to, m.x + (tx - m.x) * far, m.y, m.z + (tz - m.z) * far, -1, 0));
            return this;
        }

        /** In leaps of {@link #BOUND} ticks: he is still on the ground between them, and never slides. */
        Track bounds(float from, int n, double tx, double tz, double high) { return bounds(from, n, tx, 0, tz, high); }

        /** The last of them up onto something {@code ty} high (the first of them down off it). */
        Track bounds(float from, int n, double tx, double ty, double tz, double high) {
            Mark m = at(from);
            // he springs round in the air as he goes: the farther round, the longer it takes him
            float way = toward(m.x, m.z, tx, tz), round = Mth.degreesDifferenceAbs(m.yaw, way);
            face(from - 1, from + Math.max(5, round / 11), way);
            legs.add(new Leg(from, from + n * BOUND, tx, ty, tz, n, high));
            return this;
        }

        /** Through the air as he goes, {@code h} high in the middle of it. */
        Track hop(float from, float to, double h) {
            hops.add(new Hop(from, to, h));
            return this;
        }

        /** On foot onto something {@code h} high (or down off it), between two ticks: a hop of a step. */
        Track level(float from, float to, double h) {
            levels.add(new Hop(from, to, h));
            return this;
        }

        Track face(float from, float to, float yaw) {
            turns.add(new Turn(from, to, yaw));
            return this;
        }

        Track lasts(int n) {
            length = n;
            return this;
        }

        Mark at(float t) {
            double px = x, py = y, pz = z;
            for (Leg l : legs) {
                if (l.bounds == -2 ? t < l.from : t <= l.from) break;
                double k = Mth.clamp((t - l.from) / Math.max(1e-3F, l.to - l.from), 0, 1);
                if (l.bounds > 0) py = Mth.lerp(Mth.clamp(k * l.bounds - (l.y > py ? l.bounds - 1 : 0), 0, 1), py, l.y);
                if (l.bounds == -2) k = 1;
                else if (l.bounds == 0) k = stride(k);
                else if (l.bounds > 0 && k < 1) {
                    double i = Math.floor(k * l.bounds), f = Mth.clamp((k * l.bounds - i) / 0.82, 0, 1);
                    py += l.high * 4 * f * (1 - f);
                    k = (i + f) / l.bounds;
                }
                px = Mth.lerp(k, px, l.x);
                if (l.bounds == 0) py = Mth.lerp(k, py, l.y);
                pz = Mth.lerp(k, pz, l.z);
            }
            for (Hop h : levels) if (t > h.from) {
                double k = Math.min(1, (t - h.from) / (h.to - h.from));
                py = Mth.lerp(k, py, h.h) + 1.6 * k * (1 - k);
            }
            for (Hop h : hops) if (t > h.from && t < h.to) py += h.h * Math.sin(Math.PI * (t - h.from) / (h.to - h.from));
            float w = yaw;
            for (Turn n : turns) {
                if (t <= n.from) break;
                float k = Mth.clamp((t - n.from) / Math.max(1e-3F, n.to - n.from), 0, 1);
                w = Mth.rotLerp(k * k * (3 - 2 * k), w, n.yaw);
            }
            return new Mark(px, py, pz, Mth.wrapDegrees(w));
        }

        /** An even pace with a step into it and a step out of it. */
        private static double stride(double k) {
            double a = 0.14, v = 1 / (1 - a);
            return k < a ? v * k * k / (2 * a) : k > 1 - a ? 1 - v * (1 - k) * (1 - k) / (2 * a) : v * (k - a / 2);
        }
    }

    public static float toward(double x, double z, double tx, double tz) { return (float) (Mth.atan2(tz - z, tx - x) * Mth.RAD_TO_DEG) - 90F; }

    private static int beat(String k, int or) { return VoiceLines.beat(k, or); }

    private static Track still(double x, double z, float yaw) { return new Track(x, 0, z, yaw); }

    // ------------------------------------------------------------------ the scenes

    @Nullable private static Map<BossState, Track> tracks;
    @Nullable private static Track waitOn;

    private static Map<BossState, Track> tracks() {
        if (tracks != null) return tracks;
        Map<BossState, Track> m = new EnumMap<>(BossState.class);
        // ---- phase two: down out of the sky facing you; to each side of the bowl; round to the band
        int musica = beat("arrive.musica", 74), resting = beat("notice.resting", 48), you = 0;
        m.put(BossState.P2_ARRIVE, new Track(0, 12, 0, you).slide(beat("arrive.down", 62), beat("arrive.down", 62) + 36, 0, 0, 0).face(beat("arrive.welcome", 108) + 16, beat("arrive.welcome", 108) + 38, -62).face(beat("arrive.listos", 100) - 2, beat("arrive.listos", 100) + 24, 58)
                .face(musica - 6, musica + 12, 180));
        float over = toward(OVER_X, OVER_Z, 0, -15.4);
        m.put(BossState.P2_NOTICE, still(0, 0, 180).face(resting - 14, resting, you));
        m.put(BossState.P2_MARCH, still(0, 0, you).bounds(0, 5, OVER_X, STAGE, OVER_Z, 1.1).lasts(46));
        // the whack at the singer; then round along the front of the stage, to shout at the lot of them
        int bellow = beat("wake.line", 42);
        m.put(BossState.P2_WAKE, new Track(OVER_X, STAGE, OVER_Z, over).face(bellow - 8, bellow + 4, toward(0, 0, -1, -0.3)));
        // up and down in front of them; a finger up to you; then the guitarron's chair
        int ay = beat("wait.ay", 40);
        double gx = 7.3, gz = -15.2;             // up beside him: no leg of his reaches a chair from the sand
        m.put(BossState.P2_WAIT, new Track(OVER_X, STAGE, OVER_Z, over).bounds(2, 1, 3.2, -11.4, 0.6).face(12, 24, you).bounds(44, 3, -3.2, -11.4, 0.7).face(66, 76, you).face(82, 96, 180)
                .bounds(ay + 21, 3, 6.6, -12.1, 0.8).bounds(ay + 21 + 3 * BOUND, 1, gx, STAGE, gz, 0.9).face(ay + 53, ay + 61, toward(gx, gz, 8.2, -17.8)).lasts(ay + 61));
        m.put(BossState.P2_KICK, new Track(gx, STAGE, gz, toward(gx, gz, 8.2, -17.8)));
        waitOn = new Track(gx, STAGE, gz, toward(gx, gz, 8.2, -17.8)).bounds(2, 1, 7, -12.1, 0.6).bounds(2 + BOUND, 1, 3.2, -11.4, 0.6).face(PACE_DONE, PACE_DONE + 8, 160);
        for (int i = 0; i < 12; i++) {
            int o = i * PACE;
            waitOn.bounds(o + PACE_TILL, 3, -3.2, -11.4, 0.6).face(o + PACE_TILL + 25, o + PACE_TILL + 33, -160)
                    .bounds(o + PACE, 3, 3.2, -11.4, 0.6).face(o + PACE + 25, o + PACE + 33, 160);
        }
        float toSinger = toward(4.5, -12.05, 0, -15.4);
        m.put(BossState.P2_COUNT, still(3.2, -11.4, 160).slide(0, 14, 4.5, 0, -12.05).face(0, 14, toSinger));
        m.put(BossState.P2_SHOWTIME, still(4.5, -12.05, toSinger));
        m.put(BossState.P2_APOLOGY, still(4.5, -12.05, toSinger).steps(0, 7, 45, 5, 1.75, 0, 1, 4.5, -12.05).face(40, 50, you));
        m.put(BossState.P2_RESUME, still(0, 1, you));
        m.put(BossState.P2_HYPE, still(0, 1, you).face(0, 14, -90).face(44, 72, 90).face(120, 134, you));

        // ---- phase three: flung across the sand away from you, the band beyond
        float back = toward(-9, 2, YOU_P3[0], YOU_P3[1]), band = toward(-9, 2, 0, -15.4);
        int noise = beat("glare.noise", 34);
        Track fly = new Track(1.5, 0, 4, back).slide(0, 14, -5.4, 0, 2.8).slide(14, 26, -9, 0, 2).hop(0, 14, 1.6);
        m.put(BossState.P3_KNOCKBACK, fly);
        m.put(BossState.P3_GLARE, still(-9, 2, back).face(0, noise * 0.4F, back + 22).face(noise * 0.4F, noise, back - 18).face(noise, noise + 34, band));
        m.put(BossState.P3_STALK, still(-9, 2, band).walkOn(5, 32, 3, 1.75, OVER_X, OVER_Z).steps(32, 32, 91, 59 / 9.0, 1.75, OVER_X, OVER_Z, -9, 2).level(53, 61, STAGE).face(80, 96, over).lasts(96));
        m.put(BossState.P3_SNATCH, new Track(OVER_X, STAGE, OVER_Z, over));
        m.put(BossState.P3_RETURN, new Track(OVER_X, STAGE, OVER_Z, over).walkOn(5, 40, 35 / 9.0, 1.75, 0, 0).level(31, 38, 0).steps(40, 40, 63, 23 / 9.0, 1.75, 0, 0, OVER_X, OVER_Z).face(60, 74, 180).lasts(74));
        for (BossState s : new BossState[]{BossState.P3_BLACKOUT, BossState.P3_ASCEND, BossState.P3_POWER, BossState.P3_SERENADE}) m.put(s, still(0, 0, 180));
        float at3 = toward(0, 0, YOU_P3[0], YOU_P3[1]);
        int said = beat("verdict.end", 97);
        m.put(BossState.P3_VERDICT, still(0, 0, 180).face(said - 14, said, at3));       // said to the band, and round from them
        m.put(BossState.P3_TOSS, still(0, 0, at3));
        m.put(BossState.P3_FELT, still(0, 0, at3));
        // through the air to his van, parked at the east end; the Skyline comes down past it
        Vec3 van = van(false);
        double cx = van.x - 3.3, cz = van.z;
        m.put(BossState.P3_TO_CAR, still(0, 0, at3).walk(0, 34, cx, cz).hop(0, 34, 1.8).face(30, 38, -90).lasts(38));
        m.put(BossState.P3_CRUSH, still(cx, cz, -90));
        m.put(BossState.P3_SHOWCAR, still(cx, cz, -90));
        m.put(BossState.P3_GO, still(cx, cz, -90).face(0, 8, toward(cx, cz, 0, -15.4)));
        m.put(BossState.P3_DANCE, still(cx, cz, toward(cx, cz, 0, -15.4)).face(4, 34, toward(cx, cz, YOU_P3[0], YOU_P3[1])));

        // ---- phase four: thrown on his back; to the middle under his throne
        float hurt = toward(-8.4, 2, YOU_P4[0], YOU_P4[1]), at4 = toward(0, 0, YOU_P4[0], YOU_P4[1]);
        int land = beat("p4.land", 14), stop = beat("p4.stop", 110), look = beat("p4.throne_look", 119), carved = beat("p4.carved", 262);
        m.put(BossState.P4_FALL, new Track(3, 0, 3.4, hurt).slide(0, land, -6, 0, 2.3).slide(land, land + 10, -8.4, 0, 2).hop(0, land, 3.2));
        m.put(BossState.P4_RISEUP, still(-8.4, 2, hurt));
        m.put(BossState.P4_IGNIS, still(-8.4, 2, hurt));
        m.put(BossState.P4_PROPHECY, still(-8.4, 2, hurt).walkOn(9, stop - 1, 12, 2, 0, 0).face(stop - 6, stop + 14, at4).face(look, look + 40, 180).face(carved - 10, carved + 24, at4));
        int mistake = beat("p4.mistake", 395), moon = beat("p4.moon", 573);
        m.put(BossState.P4_THRONE, still(0, 0, at4).face(0, 40, at4 + 42).face(mistake - 30, mistake - 12, at4).face(moon, moon + 16, 180));
        int grant = beat("p4.grant", 114), flash = beat("p4.flash", 136);
        m.put(BossState.P4_BRETHREN, still(0, 0, 180).face(0, 40, at4).face(grant, grant + 40, 180));
        m.put(BossState.P4_SOULS, new Track(0, Double.NaN, 0, 180).face(0, 70, at4));
        m.put(BossState.P4_HALFBAKED, new Track(0, Double.NaN, 0, at4).face(flash + 7, flash + 8, 0));
        // the dead's coliseum, twice the size
        m.put(BossState.P4_BOW, still(0, 0, 0).face(0, 22, 180));
        Track sky = still(0, 0, 180);
        for (int t = 8; t < BossState.P4_SERPENTS.duration; t += 16) {
            Vec3 s = serpent(0, BOW_TILL_SERPENTS() + t + 8);
            sky.face(t, t + 16, toward(0, 0, s.x, s.z));
        }
        m.put(BossState.P4_SERPENTS, sky);
        float last = sky.at(9999).yaw;
        m.put(BossState.P4_TALKING, still(0, 0, last).face(0, 14, 0));
        m.put(BossState.P4_TOBAND, still(0, 0, 0).walkOn(5, 72, 6.7, 2.25, 0, NEAR_BAND_DEAD).steps(72, 72, 136, 6.4, 2.25, 0, NEAR_BAND_DEAD, 0, 0).lasts(136));
        // he cannot say it to them: out to the house; "all of you": round to them
        int truck = beat("p4.truck", 14), honor = beat("p4.honor", 190), all = Math.round(truck + (honor - truck) * 0.7F);
        m.put(BossState.P4_HONOR, still(0, NEAR_BAND_DEAD, 180).face(0, 22, -16).face(all - 8, all + 18, 180));
        Vec3 her = muchachas(true).get(PARTNER);
        Vec3 reach = beside(her, Vec3.ZERO);
        float open = openTo(her, Vec3.ZERO);
        int rise = beat("p4.rise", 60), twirl = beat("p4.twirl", 112);
        m.put(BossState.DEATH, still(0, 0, 0));
        m.put(BossState.P4_MUCHACHAS, still(0, NEAR_BAND_DEAD, 180).face(0, 20, 0).steps(rise + 4, rise + 9, twirl - 1, 5, 2.25, reach.x, reach.z, reach.x + 0.01, reach.z - 9).face(twirl - 8, twirl + 2, open));
        float atLast = toward(reach.x, reach.z, YOU_LAST[0], YOU_LAST[1]);
        m.put(BossState.P4_GOODTIME, still(reach.x, reach.z, open).face(0, 14, atLast).walkOn(24, 54, 3, 2.25, YOU_LAST[0], YOU_LAST[1]));
        return tracks = m;
    }

    /** Where he dances with her: at her side, she on his left, the two of them open to {@code house} (face to face, she hid his from everyone). */
    public static Vec3 beside(Vec3 her, Vec3 house) {
        Vec3 f = house.subtract(her).multiply(1, 0, 1).normalize();
        return her.subtract(new Vec3(f.z, 0, -f.x).scale(3.53)).subtract(f.scale(0.3));
    }

    /** The way he faces there: between her and the house. */
    public static float openTo(Vec3 her, Vec3 house) {
        Vec3 f = house.subtract(her).multiply(1, 0, 1).normalize();
        return toward(0, 0, f.x * 0.82 + f.z * 0.57, f.z * 0.82 - f.x * 0.57);
    }

    /** And the way she faces, the same the other way: half to him, half to the house (squarely at him, she danced with her back to everyone). */
    public static float herOpenTo(Vec3 her, Vec3 house) {
        Vec3 f = house.subtract(her).multiply(1, 0, 1).normalize();
        return toward(0, 0, f.x * 0.82 - f.z * 0.57, f.z * 0.82 + f.x * 0.57);
    }

    /** The muchacha he twirls. */
    public static final int PARTNER = 1;

    /** Where the muchachas dance: on the sand in front of the stage, two each side of it. */
    public static List<Vec3> muchachas(boolean dead) {
        double b = Coliseum.B * (dead ? Coliseum.DEAD_SCALE : 1);
        List<Vec3> l = new ArrayList<>();
        for (double s : new double[]{-12, -6, 6, 12}) l.add(new Vec3(-s, 0, Math.max(-b + 2.8 + 17 + Math.abs(s) * 0.2, -b * 0.7)));
        return l;
    }

    /** His van's parking place, nose to the north: the east end of the sand. */
    public static Vec3 van(boolean dead) { return new Vec3(Coliseum.A * (dead ? Coliseum.DEAD_SCALE : 1) - 9, 0, 6); }

    /** Ticks a serpent has been out of its smoke as P4_SERPENTS begins. */
    private static int BOW_TILL_SERPENTS() { return beat("p4.bow_end", BossState.P4_BOW.duration) - PaponBossEntity.BOW_SMOKE; }

    /** The two serpents as they come out over the moon's side of the sky ({@code PaponBossEntity.spawnSerpents}), round the middle at 0. */
    public static SerpentPath serpentPath(int kind) {
        double big = Coliseum.A * Coliseum.DEAD_SCALE;
        return new SerpentPath(serpentPortal(kind), Vec3.ZERO, big + 62 + kind * 16, big * 0.6 + 34 + kind * 14, kind == 0 ? 1 : -1, List.of());
    }

    public static Vec3 serpentPortal(int kind) {
        double big = Coliseum.A * Coliseum.DEAD_SCALE, a = -Math.PI / 2 + (kind == 0 ? -0.6 : 0.6);
        return new Vec3(Math.cos(a) * (big + 95), big * 0.6 + 62, Math.sin(a) * (big + 95));
    }

    /** A serpent's head {@code age} ticks out of its smoke. */
    public static Vec3 serpent(int kind, float age) { return serpentPath(kind).at(Math.max(0, age) * SkySerpentEntity.SPEED); }

    // ------------------------------------------------------------------ what the server and the simulator ask

    /** Where he is at {@code t} of a scene in his coliseum, or null: not one that is staged. */
    @Nullable
    public static Mark him(BossState s, float t) {
        Track k = tracks().get(s);
        if (k == null) return null;
        return s == BossState.P2_WAIT && t >= WAIT_ON ? waitOn.at(t - WAIT_ON) : k.at(t);
    }

    /** Whether he is on his way somewhere at {@code t}: which of a scene's two loops plays (walks a blend early, or his first step slides). */
    public static boolean moving(BossState s, float t) {
        Track k = s == BossState.P2_WAIT && t >= WAIT_ON ? waitOn() : tracks().get(s);
        if (k == null) return false;
        float u = s == BossState.P2_WAIT && t >= WAIT_ON ? t - WAIT_ON : t;
        for (Leg l : k.legs) if (l.bounds != -2 && u >= l.from - (l.bounds == -1 ? SETTLE : 0) && u < l.to) return true;
        return false;
    }

    private static Track waitOn() {
        tracks();
        return waitOn;
    }

    /** How long a walk of his lasts (a scene with a length of its own: 0). */
    public static int length(BossState s) {
        Track k = tracks().get(s);
        return k == null ? 0 : k.length;
    }

    /** P2_WAIT after the kick: he is at the end of the stage from which he goes on into the count. */
    public static boolean waitedOut(int t) {
        int u = Math.floorMod(t - WAIT_ON, PACE);
        return u >= PACE_DONE && u < PACE_TILL;
    }

    /** Where the challengers are during a scene, or null before he has a coliseum. */
    @Nullable
    public static double[] you(BossState s) {
        String n = s.name();
        if (n.startsWith("P2_")) return s.ordinal() == BossState.P2_KNEEL.ordinal() || s == BossState.P2_TALK || s == BossState.P2_SEASON || s == BossState.P2_SCREAM ? null : YOU_P2;
        if (n.startsWith("P3_")) return YOU_P3;
        return switch (s) {
            case P4_FALL, P4_RISEUP, P4_IGNIS, P4_PROPHECY, P4_THRONE, P4_BRETHREN, P4_SOULS, P4_HALFBAKED -> YOU_P4;
            case P4_BOW, P4_SERPENTS, P4_TALKING, P4_TOBAND, P4_HONOR -> YOU_DEAD;
            case DEATH -> YOU_END;
            case P4_MUCHACHAS, P4_GOODTIME -> YOU_LAST;
            default -> null;
        };
    }

    /** The {@code i}th of {@code n} challengers' place: side by side across from him. */
    public static Vec3 you(double[] mark, int i, int n) {
        double s = n <= 1 ? 0 : (i - (n - 1) / 2.0) * Math.min(1.6, 12.0 / (n - 1));
        return new Vec3(mark[0] + s, 0, mark[1] + Math.abs(s) * 0.15);
    }

    /** When (P4_SOULS) the band's {@code i}th gives his soul up: Gordo first, then the rest one after another. */
    public static int soulAt(int i) {
        int gordo = BandRole.GUITARRON.ordinal();
        return i == gordo ? 120 : 150 + (i > gordo ? i - 1 : i) * 4;
    }
}
