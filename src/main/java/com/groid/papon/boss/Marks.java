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
    private static final int PACE = 120, PACE_DONE = 24, PACE_TILL = 60;
    /** Where he is when a scene's challengers are put on their marks. */
    private static final double[] YOU_P2 = {0, 7}, YOU_P3 = {5, 5}, YOU_P4 = {6, 4}, YOU_DEAD = {0, 14}, YOU_LAST = {3, -12}, YOU_END = {0, 6.5};
    private static final double NEAR_BAND_DEAD = -29.6;
    /** Over the singer, from his side: open to a lens at the end of the stage, never his back or the side of his head. */
    private static final double OVER_X = 1.9, OVER_Z = -13.4;

    private Marks() {}

    // ------------------------------------------------------------------ a walk

    private record Leg(float from, float to, double x, double y, double z) {}
    private record Hop(float from, float to, double h) {}
    private record Turn(float from, float to, float yaw) {}

    private static final class Track {
        final double x, y, z;
        final float yaw;
        final List<Leg> legs = new ArrayList<>();
        final List<Turn> turns = new ArrayList<>();
        final List<Hop> hops = new ArrayList<>();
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
            legs.add(new Leg(from, to, tx, ty, tz));
            return this;
        }

        /** Through the air as he goes, {@code h} high in the middle of it. */
        Track hop(float from, float to, double h) {
            hops.add(new Hop(from, to, h));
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
                if (t <= l.from) break;
                double k = stride(Mth.clamp((t - l.from) / Math.max(1e-3F, l.to - l.from), 0, 1));
                px = Mth.lerp(k, px, l.x);
                py = Mth.lerp(k, py, l.y);
                pz = Mth.lerp(k, pz, l.z);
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
        m.put(BossState.P2_MARCH, still(0, 0, you).walk(0, 46, OVER_X, OVER_Z).lasts(46));
        // the whack at the singer; then round along the front of the stage, to shout at the lot of them
        int bellow = beat("wake.line", 42);
        m.put(BossState.P2_WAKE, still(OVER_X, OVER_Z, over).face(bellow - 8, bellow + 4, toward(0, 0, -1, -0.3)));
        // up and down in front of them; a finger up to you; then the guitarron's chair
        int ay = beat("wait.ay", 40);
        double gx = 5.8, gz = -14.55;
        m.put(BossState.P2_WAIT, still(OVER_X, OVER_Z, over).walk(2, 16, 3.2, -11.4).face(16, 26, you).walk(46, 70, -3.2, -11.4).face(64, 70, you).face(75, 83, 180)
                .walk(ay + 20, ay + 54, gx, gz).face(ay + 48, ay + 56, toward(gx, gz, 6.8, -17.7)).lasts(ay + 56));
        m.put(BossState.P2_KICK, still(gx, gz, toward(gx, gz, 6.8, -17.7)));
        waitOn = still(gx, gz, toward(gx, gz, 6.8, -17.7)).walk(2, PACE_DONE, 3.2, -11.4).face(PACE_DONE, PACE_DONE + 8, 160);
        for (int i = 0; i < 12; i++) {
            int o = i * PACE;
            waitOn.walk(o + PACE_TILL, o + PACE_TILL + 24, -3.2, -11.4).face(o + PACE_TILL + 24, o + PACE_TILL + 32, -160)
                    .walk(o + PACE, o + PACE + 24, 3.2, -11.4).face(o + PACE + 24, o + PACE + 32, 160);
        }
        float toSinger = toward(4.5, -12.9, 0, -15.4);
        m.put(BossState.P2_COUNT, still(3.2, -11.4, 160).slide(0, 14, 4.5, 0, -12.9).face(0, 14, toSinger));
        m.put(BossState.P2_SHOWTIME, still(4.5, -12.9, toSinger));
        m.put(BossState.P2_APOLOGY, still(4.5, -12.9, toSinger).walk(2, 46, 0, 1).face(40, 50, you));
        m.put(BossState.P2_RESUME, still(0, 1, you));
        m.put(BossState.P2_HYPE, still(0, 1, you).face(0, 14, -90).face(44, 72, 90).face(120, 134, you));

        // ---- phase three: flung across the sand away from you, the band beyond
        float back = toward(-9, 2, YOU_P3[0], YOU_P3[1]), band = toward(-9, 2, 0, -15.4);
        int noise = beat("glare.noise", 34);
        Track fly = new Track(1.5, 0, 4, back).slide(0, 14, -5.4, 0, 2.8).slide(14, 26, -9, 0, 2).hop(0, 14, 1.6);
        m.put(BossState.P3_KNOCKBACK, fly);
        m.put(BossState.P3_GLARE, still(-9, 2, back).face(0, noise * 0.4F, back + 22).face(noise * 0.4F, noise, back - 18).face(noise, noise + 34, band));
        m.put(BossState.P3_STALK, still(-9, 2, band).walk(0, 96, OVER_X, OVER_Z).face(80, 96, over).lasts(96));
        m.put(BossState.P3_SNATCH, still(OVER_X, OVER_Z, over));
        m.put(BossState.P3_RETURN, still(OVER_X, OVER_Z, over).walk(4, 66, 0, 0).face(62, 74, 180).lasts(74));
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
        m.put(BossState.P4_PROPHECY, still(-8.4, 2, hurt).walk(4, stop - 6, 0, 0).face(stop - 6, stop + 14, at4).face(look, look + 40, 180).face(carved - 10, carved + 24, at4));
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
        m.put(BossState.P4_TOBAND, still(0, 0, 0).walk(0, 134, 0, NEAR_BAND_DEAD).lasts(136));
        // he cannot say it to them: out to the house; "all of you": round to them
        int truck = beat("p4.truck", 14), honor = beat("p4.honor", 190), all = Math.round(truck + (honor - truck) * 0.7F);
        m.put(BossState.P4_HONOR, still(0, NEAR_BAND_DEAD, 180).face(0, 22, -16).face(all - 8, all + 18, 180));
        Vec3 her = muchachas(true).get(PARTNER);
        Vec3 reach = beside(her, Vec3.ZERO);
        float open = openTo(her, Vec3.ZERO);
        int rise = beat("p4.rise", 60), twirl = beat("p4.twirl", 112);
        m.put(BossState.DEATH, still(0, 0, 0));
        m.put(BossState.P4_MUCHACHAS, still(0, NEAR_BAND_DEAD, 180).face(0, 20, 0).walk(rise + 4, twirl - 6, reach.x, reach.z).face(twirl - 8, twirl + 2, open));
        float atLast = toward(reach.x, reach.z, YOU_LAST[0], YOU_LAST[1]);
        double nx = YOU_LAST[0] + (reach.x - YOU_LAST[0]) * 0.62, nz = YOU_LAST[1] + (reach.z - YOU_LAST[1]) * 0.62;
        m.put(BossState.P4_GOODTIME, still(reach.x, reach.z, open).face(0, 14, atLast).slide(14, 44, nx, 0, nz));
        return tracks = m;
    }

    /** Where he dances with her: at her side, she on his left, the two of them open to {@code house} (face to face, she hid his from everyone). */
    public static Vec3 beside(Vec3 her, Vec3 house) {
        Vec3 f = house.subtract(her).multiply(1, 0, 1).normalize();
        return her.subtract(new Vec3(f.z, 0, -f.x).scale(2.5)).subtract(f.scale(0.3));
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
