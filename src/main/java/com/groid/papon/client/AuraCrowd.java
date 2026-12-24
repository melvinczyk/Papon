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

    private static final Pose SIT = make(-4, 6, -26, -12, 0.4F, 0), HEY = make(3.2F, -7, -168, 0, 0.8F, 2.6F), HER = make(0, 0, 0, 0, 0.9F, 0.5F);
    static { SIT.leg = -88; HEY.armRZ = 26; HEY.armLZ = -26; hands(HER, 1, 2.2F, 8.5F, -11.8F); }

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

    /** {@code seed} the fan's own dice, {@code x z} his seat, {@code rank} his place in her row (0 is hers) or -1, of {@code n}; {@code t} P2_APOLOGY's tick. */
    static void pose(Pose p, int seed, float x, float z, int rank, int n, float t) {
        float r = (Math.floorMod(seed * 0x9E3779B1 >>> 8, 1000)) / 1000F;
        int hush = AuraScene.at("hush"), all = AuraScene.at("all"), wave = AuraScene.at("wave");
        if (t < AuraScene.at("ready") || t > AuraScene.at("shrug") + 30 && rank < 0) return;
        // one hand, and they are sitting up straight, all eyes
        p.set(p, SIT, AuraScene.ramp(t, AuraScene.at("ready") - 4 + r * 9, AuraScene.at("ready") + 3 + r * 9));
        for (int i = 1; i < 3; i++) {
            if (x > 0 != (i % 2 == 1)) continue;
            float d = t - AuraScene.at("hit" + i) - r * 1.5F;
            if (d > -3 && d < 22) p.set(p, HEY, d < 2 ? AuraScene.ramp(d, -3, 2) : 1 - AuraScene.ramp(d, 13, 21));
        }
        if (t >= wave && t < all + 4) {
            float crest = AuraScene.yaw(Math.min(t, all - 0.01F)) + AuraScene.POINT, d = Mth.wrapDegrees(AuraScene.bearing(x, z) - crest);
            float k = Math.abs(d) < 34 ? Mth.cos(d / 34 * Mth.HALF_PI) : 0;
            if (t < all) p.set(p, HEY, k);
        }
        // everybody up, louder and louder; and down on the fist, as one
        float up = AuraScene.ramp(t, all + r * 4, all + 5 + r * 4) * (1 - AuraScene.ramp(t, hush + r, hush + 3 + r));
        if (up > 0) {
            float jump = Math.max(0, Mth.sin(t * (0.5F + 0.12F * r) + r * 6)) * AuraScene.ramp(t, all, hush);
            p.set(p, HEY, up);
            p.rootY += 4.5F * jump * up;
            p.leg -= 22 * jump * up;
            p.armRZ += 14 * Mth.sin(t * 0.9F + r * 6) * up;
            p.armLZ += 14 * Mth.sin(t * 0.9F + r * 6) * up;
        }
        if (rank == 0) girl(p, t);
        else if (rank > 0) neighbour(p, t, rank, n);
        if (rank < 0) {
            // the rest have seen it: heads round, then on their feet for him
            float shrug = AuraScene.at("shrug");
            p.set(p, HEY, AuraScene.ramp(t, shrug + 4 + r * 8, shrug + 10 + r * 8) * (0.55F + 0.45F * Mth.sin(t * 0.6F + r * 9)));
        }
    }

    private static void girl(Pose p, float t) {
        int hush = AuraScene.at("hush"), sigh = AuraScene.at("sigh"), toss = AuraScene.at("toss"), got = AuraScene.at("catch"), wink = AuraScene.at("ting"), faint = AuraScene.at("faint"), fall = AuraScene.at("fall");
        float on = AuraScene.ramp(t, hush - 2, hush + 6);
        if (on <= 0) return;
        p.set(p, HER, on);
        p.leg *= 1 - on;
        float sway = Mth.sin((t - hush) * 0.17F) * (1 - AuraScene.ramp(t, toss, toss + 4)) + Mth.sin((t - got) * 0.2F) * AuraScene.ramp(t, got + 26, got + 32) * 0.8F;
        p.torsoZ += 7 * sway * on * (1 - AuraScene.ramp(t, wink, wink + 4));
        float ah = AuraScene.ramp(t, sigh, sigh + 5) * (1 - AuraScene.ramp(t, sigh + 18, sigh + 26));
        p.torsoX -= 9 * ah;
        p.mouth += 1.5F * ah;
        p.rootY += 1.2F * ah;
        // he has thrown it: hands to her cheeks. Is it...? She looks behind her. For HER?
        float gasp = AuraScene.ramp(t, toss + 1, toss + 5) * (1 - AuraScene.ramp(t, toss + 17, toss + 22));
        hands(p, gasp, 9.8F, 12.5F, -9.5F);
        p.mouth += 2.2F * gasp;
        p.brow += 0.7F * gasp;
        p.torsoX -= 7 * gasp;
        p.yaw += 46 * (AuraScene.ramp(t, toss + 7, toss + 10) - 2 * AuraScene.ramp(t, toss + 11, toss + 14) + AuraScene.ramp(t, toss + 15, toss + 18));
        // both arms up, on her toes, fingers going; up off the ground for it, and they close on it
        float reach = AuraScene.ramp(t, toss + 17, toss + 23) * (1 - AuraScene.ramp(t, got + 5, got + 15)), wait = AuraScene.ramp(t, toss + 20, toss + 24) * (1 - AuraScene.ramp(t, got - 7, got - 4)), shut = AuraScene.ramp(t, got - 2.5F, got);
        float jump = t > got - 6 && t < got + 5 ? Mth.sin((t - got + 6) / 11F * Mth.PI) : 0, hit = AuraScene.ramp(t, got, got + 2.5F) * (1 - AuraScene.ramp(t, got + 6, got + 14));
        hands(p, reach, Mth.lerp(shut, 10.5F + 1.2F * Mth.sin(t * 1.5F), 1.8F), 27.5F - 3.5F * hit, Mth.lerp(shut, -6F, -12.5F) + 1.5F * hit);
        p.rootY += 2.2F * wait * Math.abs(Mth.sin(t * 0.5F)) + 5.5F * jump;
        p.leg += 24 * jump;
        p.torsoX -= 6 * reach + 13 * hit;
        p.mouth += 1.8F * reach;
        p.brow += 0.6F * reach;
        // got it. In against her heart, and round it; then her nose in it, all the way; then she can not keep still
        float hug = AuraScene.ramp(t, got + 5, got + 15), smell = AuraScene.ramp(t, got + 17, got + 21) * (1 - AuraScene.ramp(t, got + 25, got + 29)), squeal = AuraScene.ramp(t, got + 27, got + 30) * (1 - AuraScene.ramp(t, wink + 1, wink + 3));
        hands(p, hug, 1.9F, 7.8F + 1.6F * smell, -12.2F);
        p.torsoX += 9 * hug * (1 - squeal) + 9 * smell - 7 * squeal;
        p.mouth = p.mouth * (1 - 0.9F * smell) + 1.2F * squeal;
        p.rootY += 0.9F * smell + 1.7F * squeal * Math.abs(Mth.sin(t * 0.95F));
        p.yaw += 9 * squeal * Mth.sin(t * 0.95F);
        // the wink reaches her: stiff as a board, then a hand to her brow, and over; the rose goes up out of the other one
        float hurt = AuraScene.ramp(t, wink + 2, wink + 6), hand = AuraScene.ramp(t, faint, faint + 5), fling = AuraScene.ramp(t, fall - 8, fall - 2);
        p.brow += 0.6F * hurt;
        p.mouth += 1.8F * hurt * (1 - AuraScene.ramp(t, faint + 6, faint + 12));
        p.torsoZ += hurt * (t < faint ? 1.5F * Mth.sin(t * 2.4F) : 0);
        arm(p, hand, 3.5F, 20.5F, -11.8F, true);
        arm(p, fling, 5, 24, -12, false);
        p.torsoX -= 14 * hand + 6 * hurt;
        p.torsoZ -= 8 * hand * Mth.sin((t - faint) * 0.5F) * (t < fall ? 1 : 0);
        p.lean = 82 * AuraScene.over(t - AuraScene.falls(0, 8));
    }

    private static void neighbour(Pose p, float t, int i, int n) {
        int sigh = AuraScene.at("sigh"), got = AuraScene.at("catch");
        float falls = AuraScene.falls(i, n), go = AuraScene.over(t - falls);
        boolean last = i == n - 1;
        // heads round to her at the sigh, and again at the rose
        float look = Math.max(AuraScene.ramp(t, sigh + 2 + i, sigh + 7 + i) * (1 - AuraScene.ramp(t, AuraScene.at("peek") + 8, AuraScene.at("peek") + 16)), AuraScene.ramp(t, got + i, got + 5 + i));
        // (and here it comes, over all of them)
        float over = AuraScene.ramp(t, AuraScene.at("near") - 6, AuraScene.at("near") + 2) * (1 - AuraScene.ramp(t, got - 2, got + 4));
        p.torsoX -= 13 * over;
        p.brow += 0.9F * over;
        p.mouth += 1.6F * over;
        p.yaw += -44 * look;
        p.torsoX += 4 * look;
        p.brow += 0.4F * look;
        // here it comes
        float oh = AuraScene.ramp(t, falls - 5, falls - 1);
        if (last) {
            // his: he has never been so happy; and then he looks round
            int rose = AuraScene.at("last");
            float want = AuraScene.ramp(t, rose - 16, rose - 8) * (1 - AuraScene.ramp(t, rose - 1, rose + 3)), has = AuraScene.ramp(t, rose, rose + 4);
            float up = Math.max(want, has);
            p.set(p, HER, up);
            p.rootY += 2.5F * want;
            p.yaw *= 1 - has * AuraScene.ramp(t, rose + 7, rose + 10);
            hands(p, want, Mth.lerp(AuraScene.ramp(t, rose - 3, rose), 10F, 1.8F), 26, Mth.lerp(AuraScene.ramp(t, rose - 3, rose), -6F, -12.5F));
            hands(p, has, 1.9F, 8.5F, -12.2F);
            p.mouth = 1.6F * up;
            p.torsoZ += 5 * has * Mth.sin(t * 0.8F) * (1 - go);
        } else {
            p.set(p, HEY, oh);
            p.yaw = -44 * (1 - go);
        }
        p.brow = Math.max(p.brow, 1.3F * oh);
        p.mouth = Math.max(p.mouth, 2.6F * oh);
        // each comes to rest on the next one, until the last of them goes too
        float rest = last || i < n - 2 ? 82 : 60 + 22 * AuraScene.over(t - AuraScene.falls(n - 1, n));
        p.lean = rest * go;
        p.leg = Mth.lerp(Math.max(oh, go), p.leg, 0);
    }

    // ------------------------------------------------------------------ the rose, once it has left his hand

    /** Where it leaves his fist, and where hers close on it, give or take her seat (the shot that goes with it: client/Cinematic). */
    static final Vec3 HAND = new Vec3(-1.1, 3.4, 1.2), HERS = new Vec3(-4.95, 8.75, 22.5);
    /** As big as it is in his fist, and small enough in hers not to hide her: the stands are smaller people. */
    private static final double HIS_SIZE = 1.75, HER_SIZE = 0.95;

    /** {x, y, z, over (degrees), how big, round, tipped}: the place of the bloom's foot. Null while he has it, and when it is done with. */
    @Nullable
    public static double[] rose(float t, List<Coliseum.Seat> seats, int[] row) {
        int toss = AuraScene.at("toss"), got = AuraScene.at("catch"), last = AuraScene.at("last"), n = row.length;
        if (t < toss || t > VoiceLines.beat("apology.end", 0) || n < 3) return null;
        float up = AuraScene.at("fall") - 2;
        if (t < got) return fly(HAND, held(got, 0, seats.get(row[0]), n), (t - toss) / (got - toss), 4.6, 720, Mth.lerp(AuraScene.ramp(t, toss, got - 10), HIS_SIZE, HER_SIZE));
        if (t < up) return held(t, 0, seats.get(row[0]), n);
        if (t < last) return fly(place(held(up, 0, seats.get(row[0]), n)), held(last, n - 1, seats.get(row[n - 1]), n), (t - up) / (last - up), 2.6, 720, HER_SIZE);
        return held(t, n - 1, seats.get(row[n - 1]), n);
    }

    /** On its way up to her, {@code k} of the way. */
    static Vec3 flight(double k) { return place(fly(HAND, new double[]{HERS.x, HERS.y, HERS.z, 0, 0, 0, 0}, k, 4.6, 0, 1)); }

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
        float one = rank == 0 ? AuraScene.ramp(t, AuraScene.at("faint"), AuraScene.at("faint") + 5) / 2 : 0;       // (the other hand is at her brow by then)
        Vec3 r = fist(p, true), l = fist(p, false), h = r.lerp(l, 0.5 + one);
        float hug = rank == 0 ? AuraScene.ramp(t, AuraScene.at("catch") + 5, AuraScene.at("catch") + 15) * (1 - one * 2) : AuraScene.ramp(t, AuraScene.at("last") + 1, AuraScene.at("last") + 6);
        // up the stem from her fist, lying against her shoulder once she has it close
        float tip = 24 * hug, back = -10 * hug;
        Vec3 stem = new Vec3(0, 5.5 * HER_SIZE / 0.8, 0).zRot(tip * Mth.DEG_TO_RAD);
        Vec3 q = h.add(stem);
        // her body's own turns (ColiseumCrowdRenderer.apply)
        q = q.subtract(0, 12, 0).xRot(-p.torsoX * Mth.DEG_TO_RAD).zRot(p.torsoZ * Mth.DEG_TO_RAD).add(0, 12, 0);
        q = q.zRot(p.lean * Mth.DEG_TO_RAD).add(0, p.rootY + 8 * Mth.sin(p.lean * Mth.DEG_TO_RAD), 0);
        float want = (float) (Mth.atan2(-s.z(), -s.x()) * Mth.RAD_TO_DEG) - 90F;
        float yaw = 180 - (s.yaw() + Mth.clamp(Mth.wrapDegrees(want - s.yaw()), -42F, 42F) * (1 - Math.min(1, p.lean / 20)) + p.yaw);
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
