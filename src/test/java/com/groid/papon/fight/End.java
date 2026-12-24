package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.DeathCues;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.client.BossRenderer;
import com.groid.papon.client.ColiseumCrowdRenderer;
import com.groid.papon.client.DeathFx;
import com.groid.papon.client.SerpentModel;
import com.groid.papon.client.SkySerpentRenderer;
import com.groid.papon.client.TaleFx;
import com.groid.papon.client.YearFx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;

/** Scene 7 for the drawn clip: who is where in the dead's bowl (boss/DeathScene), you as you are posed, his serpents, whom the year has gone over. */
final class End {
    private End() {}

    static void band(BossState s, float t) throws Exception {
        Cast.Mariachi g = Cast.band.get(0);
        Cast.put(g, DeathScene.singer(s, t), g.home, 1, 1.9F);
    }

    /** Which way one of them is turned (PaponBossEntity.band: 60 degrees of his place at the most). */
    static float turned(Cast.Mariachi m, BossState s, int t) {
        BandRole r = m.role;
        if (r.singer()) return DeathScene.singerYaw(s, t);
        Vec3 to = DeathCues.eyes(r, s, t), at = m.position();
        if (to == null) to = DeathScene.END;
        float want = (float) (Mth.atan2(to.z - at.z, to.x - at.x) * Mth.RAD_TO_DEG) - 90;
        return m.home + Mth.clamp(Mth.wrapDegrees(want - m.home), -60, 60);
    }

    static Object[] mood(BossState s, int t) {
        CrowdMood m = DeathCues.mood(s, t);
        int from = t;
        while (from > 0 && DeathCues.mood(s, from - 1) == m) from--;
        return new Object[]{m, from == 0 ? -100 : from};
    }

    static TaleFx.Frame fx(Story.Tick k) { return DeathFx.at(k.state(), k.t(), new DeathFx.Hold(BossRenderer.bonePos(Cast.boss, "hand_r"), BossRenderer.bonePos(Cast.boss, "hand_l"))); }

    // ------------------------------------------------------------------ hats

    private static Method bareheaded, set;

    /** Into his bare head by that much (ColiseumCrowdRenderer.render). */
    static Object bare(Class<?> pc, Object p, Constructor<?> make, int seed, float time, float k) throws Exception {
        if (bareheaded == null) {
            (bareheaded = ColiseumCrowdRenderer.class.getDeclaredMethod("bareheaded", pc, int.class, float.class)).setAccessible(true);
            (set = pc.getDeclaredMethod("set", pc, pc, float.class)).setAccessible(true);
        }
        Object off = make.newInstance(), out = make.newInstance();
        bareheaded.invoke(null, off, seed, time);
        set.invoke(out, p, off, k);
        return out;
    }

    // ------------------------------------------------------------------ what is only in this one

    /** You, as client/EndPose draws you. */
    static JsonArray you(DeathScene.You y) {
        JsonArray a = new JsonArray();
        for (double v : new double[]{y.at().x, y.at().y, y.at().z, y.yaw(), y.head(), y.pitch(), y.drop(), y.lean()}) a.add(v);
        for (float[] arm : new float[][]{y.right(), y.left()}) for (float v : arm) a.add(v);
        a.add(y.legR());
        a.add(y.legL());
        return a;
    }

    static void frame(JsonObject o, Story.Tick k, Vec3 eye, java.io.OutputStream file, long[] at) throws Exception {
        BossState s = k.state();
        float t = k.t();
        o.addProperty("moonlit", 0);                                            // (his own two: DeathFx)
        o.addProperty("gone", DeathScene.gone(s, t));
        o.addProperty("wave", DeathScene.wave(s, t));
        o.addProperty("dim", DeathScene.black(s, t));
        DeathScene.You y = DeathFx.warrior(s, t) ? null : DeathScene.you(s, t);
        if (y != null) o.add("yourself", you(y));
        float[][] c = YearFx.tint(DeathScene.year(s, t));
        JsonArray year = new JsonArray();
        for (float[] q : c) for (float v : q) year.add(v);
        o.add("year", year);
        JsonArray geo = new JsonArray();
        if (!Boolean.getBoolean("fight.list")) serpents(s, t, eye, geo, file, at);
        o.add("geo", geo);
    }

    private static Method place, ruffle;

    /** SkySerpentRenderer.end, its corners into the file. */
    private static void serpents(BossState st, float t, Vec3 eye, JsonArray geo, java.io.OutputStream file, long[] at) throws Exception {
        if (!DeathScene.seen(st, t)) return;
        if (place == null) {
            (place = SkySerpentRenderer.class.getDeclaredMethod("place", PoseStack.class, Vec3.class, Vec3.class, Runnable.class)).setAccessible(true);
            (ruffle = SkySerpentRenderer.class.getDeclaredMethod("ruffle", SerpentModel.class, String.class, float.class)).setAccessible(true);
        }
        for (int kind = 0; kind < 2; kind++) {
            String name = kind == 0 ? "ouros" : "boros";
            SerpentModel head = Dead.model(name + "_head"), body = Dead.model(name + "_body");
            float coil = DeathScene.coil(kind, st, t), scale = (float) SkySerpentEntity.SCALE * coil, time = DeathScene.still(st, t) ? 0 : t;
            Dead.Corners h = new Dead.Corners(), b = new Dead.Corners();
            PoseStack pose = new PoseStack();
            ModelPart jaw = head.part("lower_jaw");
            if (jaw != null) jaw.xRot = 0.75F * DeathScene.jaw(kind, st, t);
            ruffle.invoke(null, head, "crest_", time);
            Vec3 snout = DeathScene.serpent(kind, st, t, 0), neck = DeathScene.serpent(kind, st, t, SkySerpentEntity.HEAD * coil);
            Vec3 to = snout.subtract(neck).normalize().lerp(DeathScene.SEAT.subtract(neck).normalize(), DeathScene.looks(st, t)).normalize().scale(SkySerpentEntity.HEAD * coil);
            place.invoke(null, pose, neck.add(to), neck, (Runnable) () -> Dead.part(pose, head.root, h, scale));
            ModelPart main = body.part("body"), tail = body.part("tail"), collar = body.part("collar");
            for (int i = 0; i <= SkySerpentEntity.SEGMENTS; i++) {
                double a = (SkySerpentEntity.HEAD + i * SkySerpentEntity.SEGMENT) * coil;
                boolean last = i == SkySerpentEntity.SEGMENTS;
                if (main != null) main.visible = !last;
                if (tail != null) tail.visible = last;
                if (collar != null) collar.visible = !last && i % 4 == 0;
                ruffle.invoke(null, body, "collar_", time + i * 3);
                ruffle.invoke(null, body, "fan_", time);
                place.invoke(null, pose, DeathScene.serpent(kind, st, t, a), DeathScene.serpent(kind, st, t, a + SkySerpentEntity.SEGMENT * coil), (Runnable) () -> Dead.part(pose, body.root, b, scale));
            }
            for (Dead.Corners c : new Dead.Corners[]{h, b}) {
                JsonArray q = new JsonArray();
                q.add("serpent_" + name + (c == h ? "_head" : "_body"));
                q.add(at[0]);
                q.add(c.n / 4);
                geo.add(q);
                Dead.write(c, file, at);
            }
        }
    }

    // ------------------------------------------------------------------ who a shot may be about

    static void who(Map<String, SceneCritic.Who> who, Story.Tick k) {
        BossState s = k.state();
        float t = k.t();
        DeathScene.You y = DeathScene.you(s, t);
        Vec3 g = Cast.band.get(BandRole.VIOLIN_2.ordinal()).position();
        who.put("band", new SceneCritic.Who(g.add(0, 1.35, 0), g, 1.9, 0));
        // you, down on one knee, or sat
        if (y != null) who.put("you", new SceneCritic.Who(y.at().add(0, 1.55 - y.drop(), 0), y.at().add(0, -y.drop(), 0), 1.8, y.yaw() + y.head()));
        Vec3 seat = DeathScene.SEAT;
        who.put("throne", new SceneCritic.Who(seat.add(0, 1.2, 0), seat.add(0, -1, 0), 4.4, 0));
        boolean lost = s == BossState.P5_LOOSE && t < DeathScene.at("lurch") - 4;
        if (lost || s == BossState.P5_THRONE && t >= DeathScene.at("heads") && t < DeathScene.at("split") - 1) {
            Vec3 h = DeathScene.serpent(0, s, t, s != BossState.P5_THRONE ? 45 : 14);
            who.put("ouros", new SceneCritic.Who(h, h.add(0, -4, 0), 10, 0));
        }
        if (DeathScene.gone(s, t)) who.remove("him");
        double[] halo = DeathScene.halo(t);
        if (s == BossState.P5_THRONE && t >= DeathScene.at("lifts") && t < DeathScene.at("break")) who.put("halo", new SceneCritic.Who(new Vec3(halo[0], halo[1], halo[2]), new Vec3(halo[0], halo[1] - halo[3], halo[2]), halo[3] * 2, 0));
        who.put("coupon", new SceneCritic.Who(DeathScene.COUPON, DeathScene.COUPON.add(0, -0.2, 0), 0.5, 0));
        Vec3 f = s == BossState.P5_THRONE ? new Vec3(24.1, 9.9, 42.9) : new Vec3(24.6, 8.7, -38.5), f2 = new Vec3(-40, 8.8, -28);
        who.put("fan", new SceneCritic.Who(f, f.add(0, -1.2, 0), 1.9, 60));
        who.put("hats", new SceneCritic.Who(f2, f2.add(0, -1.2, 0), 1.9, -60));
    }
}
