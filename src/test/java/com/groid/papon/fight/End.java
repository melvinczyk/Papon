package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.DeathCues;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.GuardianScene;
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
import java.util.List;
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

    private static DeathFx.Hold hold() { return new DeathFx.Hold(BossRenderer.bonePos(Cast.boss, "hand_r"), BossRenderer.bonePos(Cast.boss, "hand_l")); }

    static TaleFx.Frame fx(Story.Tick k) { return DeathFx.at(k.state(), k.t(), hold()); }

    static com.groid.papon.client.AuraFx.Frame air(Story.Tick k, Vec3 eye) { return com.groid.papon.client.DeathAir.at(k.state(), k.t(), eye, hold()); }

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
        o.addProperty("dim", Math.max(DeathScene.black(s, t), DeathScene.shut(s, t)));
        o.addProperty("warrior", DeathScene.warrior(s, t));
        o.addProperty("red", DeathScene.red(s, t));
        if (s == BossState.P5_LOOSE && t > DeathScene.at("quake") || s == BossState.P5_THRONE) o.add("look", FightDraw.v(DeathScene.SEAT.add(0, 6, 0)));
        int eyes = DeathScene.eyes(s, t);
        o.addProperty("eyes", eyes);
        o.addProperty("hand", eyes > 0);
        o.addProperty("lens", DeathScene.lens(s, t));
        o.addProperty("bareheaded", s == BossState.P5_FAREWELL && DeathCues.bareheaded(BandRole.VIOLIN_1, s, k.t()));
        o.addProperty("noStand", DeathCues.leftIt(s, k.t()));
        JsonArray weep = new JsonArray();
        for (BandRole r : BandRole.values()) weep.add(DeathCues.weeping(r, s, k.t()));
        o.add("weep", weep);
        JsonArray tears = new JsonArray();
        for (BandRole r : BandRole.values()) {
            JsonArray one = new JsonArray();
            Vec3 p = r.singer() ? DeathScene.singer(s, t) : Cast.band.get(r.ordinal()).position();
            if (!Boolean.getBoolean("fight.list") && p.distanceTo(eye) < 20 && DeathCues.weeping(r, s, k.t())) for (float[] c : com.groid.papon.client.Tears.face(DeathScene.clock(p, s, t), r.ordinal())) {
                JsonArray q = new JsonArray();
                for (float v : c) q.add(Math.round(v * 100) / 100F);
                one.add(q);
            }
            tears.add(one);
        }
        o.add("tears", tears);
        DeathScene.You y = DeathScene.you(s, t);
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
            float coil = DeathScene.coil(kind, st, t), scale = (float) SkySerpentEntity.SCALE * coil, time = DeathScene.ruffled(st, t);
            Dead.Corners h = new Dead.Corners(), b = new Dead.Corners();
            PoseStack pose = new PoseStack();
            head.gape(DeathScene.jaw(kind, st, t), time);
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
        // (the row of them)
        Vec3 g = Vec3.ZERO;
        for (int i = 1; i < Cast.band.size(); i++) g = g.add(Cast.band.get(i).position().scale(1.0 / (Cast.band.size() - 1)));
        who.put("band", new SceneCritic.Who(g.add(0, 1.35, 0), g, 1.9, 0));
        // you, down on one knee, or sat
        if (y != null) who.put("you", new SceneCritic.Who(y.at().add(0, 1.55 - y.drop(), 0), y.at().add(0, -y.drop(), 0), 1.8, y.yaw() + y.head()));
        Vec3 seat = DeathScene.SEAT;
        who.put("throne", new SceneCritic.Who(seat.add(0, 1.2, 0), seat.add(0, -1, 0), 4.4, 0));
        if (DeathScene.seen(s, t) && !DeathScene.guards(s, t)) {
            Vec3 h = DeathScene.serpent(0, s, t, s == BossState.P5_LOOSE && t > DeathScene.at("climb") ? 9 : 14);
            who.put("ouros", new SceneCritic.Who(h, h.add(0, -4, 0), 10, 0));
        }
        if (s == BossState.P5_FAREWELL && t >= DeathScene.at("pile")) who.remove("him");
        who.put("horns", new SceneCritic.Who(new Vec3(-3.2, 2.9, -41), new Vec3(-3.2, 1, -41), 1.9, 0));
        who.put("coupon", new SceneCritic.Who(DeathScene.COUPON, DeathScene.COUPON.add(0, -0.2, 0), 0.5, 0));
        Vec3 f = new Vec3(24.1, 9.6, 42.9), f2 = new Vec3(-45.4, 9.3, -31.6);
        who.put("fan", new SceneCritic.Who(f, f.add(0, -1.2, 0), 1.9, 60));
        who.put("hats", new SceneCritic.Who(f2, f2.add(0, -1.2, 0), 1.9, -60));
    }

    /** What is torn out of the bowl (boss/Ruin): each block, and each seat, with the tick it goes on and the one it is back on (P5_THRONE's: 10000 over). */
    static com.google.gson.JsonObject ruin() throws Exception {
        com.google.gson.JsonArray blocks = new com.google.gson.JsonArray(), seats = new com.google.gson.JsonArray();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (long[] b : FightSets.plan(true)) {
            net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.of(b[0]);
            int g = com.groid.papon.boss.Ruin.gone(p.getX(), p.getY(), p.getZ());
            if (g != com.groid.papon.boss.Ruin.NEVER && seen.add(b[0]) && !FightSets.barrier(b)) for (int v : new int[]{p.getX(), p.getY(), p.getZ(), g, 10000 + com.groid.papon.boss.Ruin.back(p.getX(), p.getY(), p.getZ())}) blocks.add(v);
        }
        List<Coliseum.Seat> all = Coliseum.seats(12345, (int) GuardianScene.A, (int) GuardianScene.B);
        for (int i = 0; i < all.size(); i++) {
            Coliseum.Seat f = all.get(i);
            int g = com.groid.papon.boss.Ruin.gone(net.minecraft.util.Mth.floor(f.x() + 0.5), (int) f.y() - 1, net.minecraft.util.Mth.floor(f.z() + 0.5));
            if (g != com.groid.papon.boss.Ruin.NEVER) for (int v : new int[]{i, g, 10000 + com.groid.papon.boss.Ruin.back(net.minecraft.util.Mth.floor(f.x() + 0.5), (int) f.y() - 1, net.minecraft.util.Mth.floor(f.z() + 0.5)), Math.floorMod(f.seed(), 1009)}) seats.add(v);
        }
        System.out.println("ruin: " + blocks.size() / 5 + " blocks and " + seats.size() / 4 + " of " + all.size() + " seats of the bowl");
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.add("blocks", blocks);
        o.add("seats", seats);
        return o;
    }
}
