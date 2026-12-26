package com.groid.papon.client;

import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.client.ColiseumCrowdRenderer.Pose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The stands while he conducts them ({@link AuraScene}): what each fan does over whatever mood they are in, by where they sit; and the rose once it has left
 *  him, which is in somebody's hands or on its way to them. Pure: the drawn clip and the critic use it too. */
public final class AuraCrowd {
    private AuraCrowd() {}

    private static final Pose HEY = make(3.2F, -7, -168, 0, 0.8F, 2.6F), HER = make(0, 0, 0, 0, 0.9F, 0.5F), LOW = make(-3, 22, -40, 0, 0.5F, 1), CATCH = make(-1, 10, -66, 0, 1.2F, 2.2F);
    static { LOW.armRZ = 24; LOW.armLZ = -24; HEY.armRZ = 26; HEY.armLZ = -26; hands(HER, 1, 2.2F, 8.5F, -11.8F); }

    /**
     * Both fists to {@code x y z} (px on a fan's body: each out to its own side, up from the feet, -z out of the face), by {@code k}. Short arms on a wide box:
     * the shoulders come forward and the arms stretch, or they would go through it.
     */
    private static void hands(Pose p, float k, float x, float y, float z) {
        arm(p, k, x, y, z, true);
        arm(p, k, x, y, z, false);
        p.slide = Mth.lerp(k, p.slide, slide(z));
    }

    private static float slide(float z) { return Mth.clamp(-z - 2, 0, 9.5F); }

    private static void arm(Pose p, float k, float x, float y, float z, boolean right) {
        float in = 10 - x, up = y - 11, out = -z - slide(z), far = Mth.sqrt(in * in + up * up + out * out);
        float a = -(float) Math.acos(Mth.clamp(-up / far, -1, 1)) * Mth.RAD_TO_DEG, b = (float) Mth.atan2(in, out) * Mth.RAD_TO_DEG;
        if (right) {
            p.armRX = Mth.lerp(k, p.armRX, a);
            p.armRY = Mth.lerp(k, p.armRY, -b);
            p.armRZ *= 1 - k;
            p.reachR = Mth.lerp(k, p.reachR, far / 6.5F);
        } else {
            p.armLX = Mth.lerp(k, p.armLX, a);
            p.armLY = Mth.lerp(k, p.armLY, b);
            p.armLZ *= 1 - k;
            p.reachL = Mth.lerp(k, p.reachL, far / 6.5F);
        }
    }

    private static Pose make(float up, float lean, float arm, float in, float brow, float mouth) {
        Pose p = new Pose();
        p.rootY = up;
        p.torsoX = lean;
        p.armRX = p.armLX = arm;
        p.armRY = in;
        p.armLY = -in;
        p.brow = brow;
        p.mouth = mouth;
        return p;
    }

    /**
     * Out of their minds: {@code wild} is how many of them are at any one time (they take turns under 1; at 1 it is all of them), {@code seen}: he is looking at this one.
     * Off the ground, all the way up on their toes and down again, each his own way about it.
     */
    static void wild(Pose p, int seed, float t, float wild, float seen) {
        if (wild <= 0) return;
        float r = (Math.floorMod(seed * 0x9E3779B1 >>> 8, 1000)) / 1000F, r2 = (Math.floorMod(seed * 0x5BD1E995 >>> 9, 1000)) / 1000F, r3 = (Math.floorMod(seed * 0x27D4EB2F >>> 7, 1000)) / 1000F;
        float turn = t / (34 + 22 * r3) + 7 * r;
        int n = (int) Math.floor(turn);
        float k = Mth.lerp(AuraScene.ramp(turn - n, 0, 0.22F), up(seed, n - 1, wild), up(seed, n, wild));
        // sat down, they still can not keep still
        float fidget = Math.min(1, wild * 2) * (1 - k);
        p.torsoZ += 5 * Mth.sin(t * 0.31F + r * 6.3F) * fidget;
        p.rootY += 1.6F * Math.abs(Mth.sin(t * 0.34F + r2 * 6.3F)) * fidget;
        p.mouth = Math.max(p.mouth, 1.3F * fidget);
        if (k <= 0) return;
        float s = Mth.sin(t * (0.5F + 0.16F * r2) + r * 6.3F), hop = Math.max(0, s), land = Math.max(0, -s), high = 0.75F + 0.6F * seen;
        p.set(p, HEY, k);
        p.rootY += ((7.5F + 5 * r3) * hop * high + 1.5F * seen) * k;
        p.leg -= 34 * hop * k;
        p.bodyS += (0.07F * hop - 0.06F * land) * k;
        p.torsoZ += 9 * Mth.sin(t * 0.27F + r3 * 6.3F) * k;
        // four ways to lose your mind: both arms, side to side; one fist round and round; hands out to him; out like a star and in again
        if (r2 < 0.3F) {
            float w = Mth.sin(t * 0.62F + r * 6);
            p.armRZ += 24 * w * k;
            p.armLZ += 24 * w * k;
        } else if (r2 < 0.55F) {
            p.armRX += 40 * Mth.sin(t * 0.8F + r * 6) * k;
            p.armRZ += 32 * Mth.cos(t * 0.8F + r * 6) * k;
            p.armLX = Mth.lerp(k, p.armLX, -30);
        } else if (r2 < 0.78F) {
            float o = k * Math.max(0.4F, seen);
            p.armRX = Mth.lerp(o, p.armRX, -118 + 16 * Mth.sin(t * 1.1F + r * 6));
            p.armLX = Mth.lerp(o, p.armLX, -118 - 16 * Mth.sin(t * 1.1F + r * 6));
            p.torsoX += 14 * seen * k;
        } else {
            p.armRZ += 46 * hop * k;
            p.armLZ -= 46 * hop * k;
            p.yaw += 16 * Mth.sin(t * 0.19F + r * 6) * k;
        }
        p.mouth = Math.max(p.mouth, (2 + 1.1F * hop) * k);
        p.brow = Math.max(p.brow, 0.9F * k);
    }

    /** Whether it is his turn to be up. */
    private static float up(int seed, int n, float wild) { return wild >= 1 || ColiseumCrowdRenderer.rnd(seed * 31 + n, 41) < wild ? 1 : 0; }

    private static final Pose TORN = make(3.4F, -31, 34, 0, 1.6F, 3.2F), HUNG = make(-0.6F, 25, -16, 0, 0.2F, 0.6F), OATH = make(0.6F, -5, 0, 0, -0.2F, 0);
    static { TORN.rootY = 6.5F; TORN.armRZ = 82; TORN.armLZ = -82; TORN.leg = 16; HUNG.armRZ = 7; HUNG.armLZ = -7; OATH.armRX = -62; OATH.armRY = -40; OATH.slide = 3; OATH.armLZ = -8; }

    /**
     * He is asking them for their souls ({@link com.groid.papon.boss.GuardianScene}); over whatever mood they are in. It sinks in ({@code dread}), and no two of them take it the
     * same way: one holds on to the man beside him, one has both hands to his mouth, one is down behind his arms, one looks round for somebody who will say no, one is on his feet
     * with his fist up already. A hand to his chest: it has started. It goes, and it is not gentle: off his heels, his arms out behind it; and he hangs where he stands, bones.
     * Then, one at a time, they stand up straight, a fist on the heart that is not there. And when he is what he is they are out of their minds.
     */
    static void guardian(Pose p, int seed, float t, com.groid.papon.boss.BossState s, float at) {
        float mad = com.groid.papon.boss.GuardianScene.wild(s, at);
        wild(p, seed, t, mad, 1.3F);
        // (never with longer arms, the user: "do not stretch them at all": higher off the seat, and all of him over from one side to the other)
        if (mad > 0) {
            float r0 = Math.floorMod(seed * 0x5BD1E995 >>> 9, 1000) / 1000F;
            p.rootY += 3.2F * Math.max(0, Mth.sin(t * (0.55F + 0.12F * r0) + r0 * 6.3F)) * mad;
            p.torsoZ += 9 * Mth.sin(t * 0.36F + r0 * 6.3F) * mad;
            p.yaw += 12 * Mth.sin(t * 0.23F + r0 * 12) * mad;
        }
        float dread = com.groid.papon.boss.GuardianScene.dread(s, at);
        if (dread <= 0) return;
        float r = (Math.floorMod(seed * 0x9E3779B1 >>> 8, 1000)) / 1000F, r2 = (Math.floorMod(seed * 0x5BD1E995 >>> 9, 1000)) / 1000F, r3 = (Math.floorMod(seed * 0x27D4EB2F >>> 7, 1000)) / 1000F;
        float k = Mth.clamp(dread * 1.8F - 0.8F * r3, 0, 1), side = r2 < 0.5F ? -1 : 1, shake = Mth.sin(t * 2.7F + r * 40);
        // this one's way about it
        Pose q = new Pose();
        q.brow = 1.4F;
        q.torsoZ = 1.6F * shake;
        float look = Mth.sin(t * (0.09F + 0.04F * r2) + r * 6.3F), glance = Mth.clamp(look * 3, -1, 1);          // (a look held, and then the other way)
        if (r < 0.24F) {
            q.yaw = 32 * side + 8 * glance;
            q.torsoZ += 9 * side;
            q.torsoX = 6;
            q.armRX = side > 0 ? -84 : -58;
            q.armLX = side > 0 ? -58 : -84;
            q.armRY = -16;
            q.armLY = 16;
            q.slide = 2;
            q.mouth = 0.7F + 0.3F * shake;
        } else if (r < 0.44F) {
            q.armRX = q.armLX = -122 + 2 * shake;
            q.armRY = -42;
            q.armLY = 42;
            q.slide = 3.5F;
            q.torsoX = -4;
            q.yaw = 14 * glance;
            q.mouth = 1.4F;
            q.brow = 1.8F;
        } else if (r < 0.58F) {
            q.rootY = -3.6F;
            q.leg = -34;
            q.torsoX = 24;
            q.armRX = q.armLX = -148 + 3 * shake;
            q.armRY = -34;
            q.armLY = 34;
            q.mouth = 1.1F;
        } else if (r < 0.80F) {
            q.rootY = 1;
            q.yaw = 38 * glance;
            q.armRX = -26 - 20 * r2;
            q.armLX = -26 - 20 * r3;
            q.armRZ = 26;
            q.armLZ = -26;
            q.mouth = 0.5F + 0.9F * Math.abs(glance);
        } else {
            float pump = Math.max(0, Mth.sin(t * 0.33F + r2 * 6));
            q.rootY = 2 + 2.4F * pump;
            q.torsoX = -7;
            q.torsoZ = 0;
            q.armRX = -128 - 40 * pump;
            q.armRZ = 14;
            q.armLZ = -14;
            q.brow = -0.3F;
            q.mouth = 1.1F + 1.5F * pump;
        }
        p.set(p, q, k);
        if (s != com.groid.papon.boss.BossState.P4_SOULS) return;
        float d = at - com.groid.papon.boss.GuardianScene.fanAt(ColiseumCrowdRenderer.threshold(seed));
        float panic = com.groid.papon.boss.GuardianScene.panic(s, at);
        p.fear = d < 10 ? panic : 0;
        frantic(p, r, r2, r3, t, panic * (1 - AuraScene.ramp(d, -12, -6)));
        // it has him: off his seat, toward the man who is taking it, holding on to the air behind him
        float drawn = AuraScene.ramp(d, -10, 0) * (d < 0 ? 1 : 0);
        if (drawn > 0) {
            p.rootY += 5 * drawn;
            p.torsoX += 20 * drawn;
            p.torsoZ += 7 * Mth.sin(t * 3.1F + r * 40) * drawn;
        }
        // he feels it first
        p.set(p, OATH, AuraScene.ramp(d, -16, -9));
        p.brow = Mth.lerp(AuraScene.ramp(d, -16, -9), p.brow, 1.7F);
        p.mouth = Mth.lerp(AuraScene.ramp(d, -8, -2), p.mouth, 1.6F);
        if (d < 0) return;
        p.set(p, TORN, AuraScene.ramp(d, 0, 2.5F));
        p.torsoZ += 3 * Mth.sin(d * 2.9F) * (1 - AuraScene.ramp(d, 6, 10));
        p.set(p, HUNG, AuraScene.ramp(d, 8, 14));
        float up = AuraScene.ramp(d, 44 + 24 * r2, 62 + 24 * r2);
        p.set(p, OATH, up);
        p.brow = Mth.lerp(up, p.brow, -0.3F);
    }

    /** Out of their minds with it, {@code k} (2026-12-25, the user: "they arent frantic"): one is climbing out over the row behind, one has the man beside him by the shoulders and shakes him,
     *  one jumps and waves it away with both arms, one holds his head and rocks, one throws himself down and up again. Fast, and none of them in time with any other. */
    private static void frantic(Pose p, float r, float r2, float r3, float t, float k) {
        if (k <= 0) return;
        float side = r2 < 0.5F ? -1 : 1, fast = 0.75F + 0.5F * r3, a = Mth.sin(t * fast + r * 40), b = Mth.sin(t * fast * 1.7F + r2 * 40), leap = Math.abs(Mth.sin(t * fast * 0.6F + r3 * 9));
        Pose q = new Pose();
        q.brow = 2;
        q.mouth = 1.9F + 0.6F * b;
        if (r < 0.20F) {
            q.yaw = side * (150 + 22 * a);
            q.torsoX = 20 + 7 * b;
            q.rootY = 6F * leap;
            q.torsoZ = 9 * a;
            q.armRX = -140 + 50 * a;
            q.armLX = -140 - 50 * a;
            q.leg = 32 * a;
        } else if (r < 0.44F) {
            q.yaw = side * (46 + 12 * a);
            q.armRX = -86 + 14 * b;
            q.armLX = -86 + 14 * b;
            q.torsoX = 18 * a;
            q.torsoZ = 12 * b;
            q.rootY = 3F * leap;
        } else if (r < 0.76F) {
            q.yaw = 24 * a;
            q.rootY = 9F * leap;
            q.armRX = q.armLX = -168;
            q.armRZ = 30 + 38 * b;
            q.armLZ = -30 + 38 * b;
            q.torsoX = -8;
            q.torsoZ = 14 * a;
        } else if (r < 0.90F) {
            q.armRX = q.armLX = -140 + 5 * b;
            q.armRY = -36;
            q.armLY = 36;
            q.torsoX = 20 * a;
            q.torsoZ = 13 * b;
            q.yaw = 50 * a;
            q.rootY = 3F * leap;
        } else {
            q.rootY = -3.4F + 7 * leap;
            q.torsoX = 26 - 34 * leap;
            q.armRX = q.armLX = -60 - 100 * leap;
            q.armRZ = 20;
            q.armLZ = -20;
            q.leg = -26 * (1 - leap);
        }
        p.set(p, q, k);
    }

    /** With the song, side to side, all of them as one ({@code k}; over a half and their arms are up in it). Their mouths shut: it is his. */
    static void sway(Pose p, int seed, float t, float k) {
        if (k <= 0) return;
        float r = (Math.floorMod(seed * 0x9E3779B1 >>> 8, 1000)) / 1000F, w = Mth.sin(t * Mth.TWO_PI / 46.4F + 0.35F * r), arms = AuraScene.ramp(k, 0.5F, 1);
        float mouth = p.mouth * (1 - k);
        p.set(p, HEY, arms);
        p.rootY = Mth.lerp(arms, p.rootY, 1.5F * Math.abs(w));
        p.torsoZ += 13 * w * k;
        p.armRZ += 20 * w * arms;
        p.armLZ += 20 * w * arms;
        p.mouth = mouth;
    }

    /** It goes by, and they are on their feet for it, a block of them at a time: {@code crest} where it is, {@code x z} his seat (GodScene.crest). */
    static void ola(Pose p, float x, float z, float crest) {
        float d = Math.abs(Mth.wrapDegrees(((float) Mth.atan2(z, x) - crest) * Mth.RAD_TO_DEG));
        if (Float.isNaN(d) || d > 48) return;
        float k = Mth.square(Mth.cos(d / 48 * Mth.HALF_PI));
        float mouth = p.mouth;
        p.set(p, HEY, k);
        p.rootY += 9 * k;
        p.leg -= 26 * k;
        p.torsoX -= 8 * k;
        p.mouth = Math.max(mouth, 3 * k);
    }

    /** {@code seed} the fan's own dice, {@code x z} his seat, {@code rank} his place in her row (0 is hers) or -1, of {@code n}; {@code t} the scene's clock. */
    static void pose(Pose p, int seed, float x, float z, int rank, int n, float t) {
        float r = (Math.floorMod(seed * 0x9E3779B1 >>> 8, 1000)) / 1000F, r2 = (Math.floorMod(seed * 0x5BD1E995 >>> 9, 1000)) / 1000F;
        int drop = AuraScene.at("drop"), circle = AuraScene.at("circle"), gather = AuraScene.at("gather"), boom = AuraScene.at("boom"), solo = AuraScene.at("solo");
        // here it comes: fists up and shaking, and then all of it at once, and it does not stop
        float want = AuraScene.ramp(t, drop - 24 + r * 8, drop - 6 + r * 3) * (1 - AuraScene.ramp(t, drop, drop + 2));
        if (want > 0) {
            p.set(p, HEY, 0.75F * want);
            p.torsoX += 14 * want;
            p.armRZ += 5 * Mth.sin(t * 2.6F + r * 6) * want;
            p.armLZ += 5 * Mth.sin(t * 2.6F + r * 6) * want;
        }
        // wherever he is looking they are off the ground, and trying to get to him
        float seen = 0;
        if (t >= circle && t < gather + 8) {
            float d = Math.abs(Mth.wrapDegrees(AuraScene.bearing(x, z) - AuraScene.yaw(t)));
            seen = d < 62 ? Mth.cos(d / 62 * Mth.HALF_PI) : 0;
        }
        float down = AuraScene.ramp(t, gather + 2 + r * 6, gather + 14 + r * 6) * (1 - AuraScene.ramp(t, boom - 2 + r, boom + 2 + r));
        float wild = AuraScene.ramp(t, drop + r * 2, drop + 3 + r * 2) * (1 - 0.35F * AuraScene.ramp(t, circle - 30, circle)) * (1 - 0.6F * AuraScene.ramp(t, solo + r * 10, solo + 20 + r * 10));
        wild = Math.max(wild, AuraScene.ramp(t, boom - 1 + r, boom + 2 + r) * (1 - 0.6F * AuraScene.ramp(t, solo + r * 10, solo + 20 + r * 10)));
        for (String b : new String[]{"land", "toss", "catch"}) wild = Math.max(wild, 0.9F * AuraScene.ramp(t, AuraScene.at(b) + r * 3, AuraScene.at(b) + 3 + r * 3) * (1 - AuraScene.ramp(t, AuraScene.at(b) + 12 + r * 5, AuraScene.at(b) + 24)));
        wild = Math.max(wild, AuraScene.ramp(t, AuraScene.at("where") + 24 + r * 12, AuraScene.at("where") + 36 + r * 12)) * (1 - down);
        wild(p, seed, t, wild, seen);
        // down with his hands, right down, shaking; and up with them
        if (down > 0) {
            float up = AuraScene.ramp(t, gather + 16, boom - 2);
            p.set(p, LOW, down);
            p.rootY = Mth.lerp(down, p.rootY, -4.5F + 4 * up);
            p.leg = Mth.lerp(down, p.leg, -40 * (1 - up));
            p.armRX = Mth.lerp(down, p.armRX, -34 - 96 * up + 4 * Mth.sin(t * 2.9F + r * 6));
            p.armLX = Mth.lerp(down, p.armLX, -34 - 96 * up - 4 * Mth.sin(t * 2.9F + r * 6));
            p.mouth = Math.max(p.mouth, (0.8F + 1.8F * up) * down);
        }
        if (rank == 0) girl(p, t);
        else if (rank > 0) neighbour(p, t, rank);
    }

    /** One of them is not jumping. She can not: he is right there. */
    private static void girl(Pose p, float t) {
        int solo = AuraScene.at("solo"), land = AuraScene.at("land"), ting = AuraScene.at("ting"), toss = AuraScene.at("toss"), got = AuraScene.at("catch"), faint = AuraScene.at("faint");
        float on = AuraScene.ramp(t, solo - 8, solo);
        if (on <= 0) return;
        p.set(p, HER, on);
        p.leg *= 1 - on;
        // up and down on her toes, from side to side, sighing at him
        float still = 1 - AuraScene.ramp(t, AuraScene.at("smirk") + 14, AuraScene.at("smirk") + 20);
        p.rootY += on * 1.8F * Math.abs(Mth.sin((t - solo) * 0.42F)) * still;
        p.torsoZ += 9 * Mth.sin((t - solo) * 0.21F) * on * still;
        float ah = AuraScene.ramp(t, solo + 6, solo + 11) * (1 - AuraScene.ramp(t, solo + 20, solo + 26));
        p.torsoX -= 10 * ah;
        p.mouth += 1.6F * ah;
        // he spins; he is looking at HER; he winks: hands to her cheeks
        float oh = AuraScene.ramp(t, land + 1, land + 6) * (1 - AuraScene.ramp(t, toss + 2, toss + 7));
        hands(p, oh, 9.8F, 12.5F, -9.5F);
        p.mouth += 2.2F * oh;
        p.brow += 0.7F * oh;
        p.torsoX -= 6 * oh;
        float hit = AuraScene.ramp(t, ting, ting + 3) * (1 - AuraScene.ramp(t, ting + 9, ting + 16));
        p.torsoX -= 12 * hit;
        p.rootY += 2 * hit;
        // up it comes: both arms up, off the ground for it, and they close on it
        float reach = AuraScene.ramp(t, toss + 5, toss + 11) * (1 - AuraScene.ramp(t, got + 3, got + 9)), shut = AuraScene.ramp(t, got - 2, got);
        float jump = t > got - 6 && t < got + 5 ? Mth.sin((t - got + 6) / 11F * Mth.PI) : 0, take = AuraScene.ramp(t, got, got + 2.5F) * (1 - AuraScene.ramp(t, got + 4, got + 9));
        hands(p, reach, Mth.lerp(shut, 10.5F + 1.2F * Mth.sin(t * 1.5F), 1.8F), 27.5F - 3.5F * take, Mth.lerp(shut, -6F, -12.5F) + 1.5F * take);
        p.rootY += 5.5F * jump;
        p.leg += 24 * jump;
        p.torsoX -= 6 * reach + 13 * take;
        p.mouth += 1.8F * reach;
        p.brow += 0.6F * reach;
        // hers. In against her heart; and that is all she can take: stiff as a board, into her neighbours' arms
        float hug = AuraScene.ramp(t, got + 3, got + 9);
        hands(p, hug, 1.9F, 7.8F, -12.2F);
        p.torsoX += 7 * hug * (1 - AuraScene.ramp(t, faint - 3, faint + 1));
        p.lean = -47 * AuraScene.over(t - faint);
        p.mouth = Mth.lerp(AuraScene.ramp(t, faint - 2, faint + 3), p.mouth, 1.1F);
    }

    /** Whoever sits next to her: as mad about him as the rest; and then they have to catch her. */
    private static void neighbour(Pose p, float t, int i) {
        int solo = AuraScene.at("solo"), got = AuraScene.at("catch"), faint = AuraScene.at("faint");
        float over = AuraScene.ramp(t, AuraScene.at("near") - 4, AuraScene.at("near") + 3) * (1 - AuraScene.ramp(t, got + 1, got + 6));
        p.torsoX -= 13 * over;
        p.brow += 0.9F * over;
        p.mouth += 1.6F * over;
        if (i > 2) return;
        // (out of her light: they stay in their own seats while it is about her)
        float calm = AuraScene.ramp(t, solo - 4, solo + 6);
        p.rootY *= 1 - 0.7F * calm;
        float look = AuraScene.ramp(t, got + i, got + 5 + i), arms = AuraScene.ramp(t, faint + 1, faint + 7);
        p.yaw += -52 * look;
        p.set(p, CATCH, i == 1 ? arms : 0);
        p.yaw = Mth.lerp(i == 1 ? arms : 0, p.yaw, -58);
        p.lean = i == 1 ? 9 * AuraScene.over(t - faint - 6) : 0;
    }

    // ------------------------------------------------------------------ the rose, once it has left his hand

    /** Where it leaves his fist, and where hers close on it, give or take her seat (the shot that goes with it: client/Cinematic). */
    static final Vec3 HAND = new Vec3(-1.3, 3.5, 0.75), HERS = new Vec3(-4.95, 8.75, 22.5);
    /** As big as it is in his fist, and small enough in hers not to hide her: the stands are smaller people. */
    private static final double HIS_SIZE = 1.75, HER_SIZE = 0.95;

    /** {x, y, z, over (degrees), how big, round, tipped}: the place of the bloom's foot. Null while he has it, and once he has turned round again. */
    @Nullable
    public static double[] rose(float t, List<Coliseum.Seat> seats, int[] row) {
        int toss = AuraScene.released(), got = AuraScene.at("catch"), n = row.length;
        if (t < toss || t > AuraScene.at("fight") || n < 3) return null;
        if (t < got) return fly(HAND, held(got, 0, seats.get(row[0]), n), (t - toss) / (got - toss), 4.2, 720, Mth.lerp(AuraScene.ramp(t, toss, got - 6), HIS_SIZE, HER_SIZE));
        return held(t, 0, seats.get(row[0]), n);
    }

    /** On its way up to her, {@code k} of the way. */
    static Vec3 flight(double k) { return place(fly(HAND, new double[]{HERS.x, HERS.y, HERS.z, 0, 0, 0, 0}, k, 4.2, 0, 1)); }

    private static Vec3 place(double[] r) { return new Vec3(r[0], r[1], r[2]); }

    private static double[] fly(Vec3 a, double[] to, double k, double high, double turns, double big) {
        k = 1 - Math.pow(1 - k, 1.3);                                       // (it hangs a little as it comes down: he has thrown it, she has all the time in the world)
        Vec3 p = a.lerp(place(to), k);
        // over and over, slower and slower: it comes down the right way up
        double left = 1 - k;
        return new double[]{p.x, p.y + high * 4 * k * left, p.z, turns * (1 - left * left), big, 0, 0};
    }

    /** In the hands of the {@code rank}th of her row: wherever they are, tipped as they are. */
    private static double[] held(float t, int rank, Coliseum.Seat s, int n) {
        Pose p = new Pose();
        pose(p, s.seed(), s.x(), s.z(), rank, n, t);
        Vec3 h = fist(p, true).lerp(fist(p, false), 0.5);
        float hug = AuraScene.ramp(t, AuraScene.at("catch") + 3, AuraScene.at("catch") + 9);
        // up the stem from her fist, lying against her shoulder once she has it close
        float tip = 24 * hug, back = -10 * hug;
        Vec3 stem = new Vec3(0, 5.5 * HER_SIZE / 0.8, 0).zRot(-tip * Mth.DEG_TO_RAD);
        Vec3 q = h.add(stem);
        // her body's own turns (ColiseumCrowdRenderer.apply; a bone's Z goes the other way round from Vec3.zRot)
        q = q.subtract(0, 12, 0).xRot(-p.torsoX * Mth.DEG_TO_RAD).zRot(-p.torsoZ * Mth.DEG_TO_RAD).add(0, 12, 0);
        q = q.zRot(-p.lean * Mth.DEG_TO_RAD).add(0, p.rootY + 8 * Math.abs(Mth.sin(p.lean * Mth.DEG_TO_RAD)), 0);
        float want = (float) (Mth.atan2(-s.z(), -s.x()) * Mth.RAD_TO_DEG) - 90F;
        float yaw = 180 - (s.yaw() + Mth.clamp(Mth.wrapDegrees(want - s.yaw()), -42F, 42F) * (1 - Math.min(1, Math.abs(p.lean) / 20)) + p.yaw);
        double size = (0.78 + ColiseumCrowdRenderer.rnd(s.seed(), 7) * 0.16) / 16;
        Vec3 w = q.scale(size).yRot(yaw * Mth.DEG_TO_RAD);
        return new double[]{s.x() + w.x, s.y() + w.y, s.z() + w.z, -p.torsoX * (1 - hug) + back, HER_SIZE, yaw, p.torsoZ + p.lean + tip};
    }

    /** Where a fist is, in the model's space (its x the other way about from the rig's). */
    private static Vec3 fist(Pose p, boolean right) {
        double a = -(right ? p.armRX : p.armLX) * Mth.DEG_TO_RAD, b = (right ? -p.armRY : p.armLY) * Mth.DEG_TO_RAD, far = 6.5 * (right ? p.reachR : p.reachL);
        double in = 10 - far * Math.sin(a) * Math.sin(b);
        return new Vec3(right ? in : -in, 11 - far * Math.cos(a), -p.slide - far * Math.sin(a) * Math.cos(b));
    }
}
