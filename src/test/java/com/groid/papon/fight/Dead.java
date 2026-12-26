package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.GuardianBand;
import com.groid.papon.boss.GuardianScene;
import com.groid.papon.boss.SerpentPath;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.client.BossRenderer;
import com.groid.papon.client.GuardianFx;
import com.groid.papon.client.SerpentModel;
import com.groid.papon.client.SkySerpentRenderer;
import com.groid.papon.client.TaleFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.groid.papon.boss.BossState.*;

/** Scene 6 for the drawn clip: the dead's bowl in place of the other, his serpents as they are drawn in the game, his dancers, who is a skeleton by when. */
final class Dead {
    private Dead() {}

    // ------------------------------------------------------------------ the two bowls

    private static Set<BlockPos> was, is;
    private static Vec3[] wasBand, isBand;

    /** Everything stands in the bowl of that tick (in the dark there is none). */
    static void bowl(BossState s, float t) throws Exception {
        boolean dead = s.theEnd() || GuardianScene.turned(s, t);
        if (was == null) {
            was = Cast.world.solid;
            wasBand = Cast.band.stream().map(m -> m.position()).toArray(Vec3[]::new);
            is = new HashSet<>();
            for (long[] b : FightSets.plan(true)) if (!FightSets.barrier(b)) is.add(BlockPos.of(b[0]));
            Coliseum c = FightSets.coliseum(true);
            isBand = new Vec3[wasBand.length];
            for (int i = 0; i < isBand.length; i++) isBand[i] = c.bandSpot(i).subtract(c.centerVec());
        }
        Cast.world.solid = !s.theEnd() && GuardianScene.black(s, t) ? Set.of() : dead ? is : was;
        for (int i = 0; i < wasBand.length; i++) Cast.put(Cast.band.get(i), GuardianBand.on(s) ? GuardianBand.place((dead ? isBand : wasBand)[i], GuardianBand.act(BandRole.values()[i], s, t)) : (dead ? isBand : wasBand)[i], Cast.band.get(i).home, 1, 1.9F);
        Cast.crowd.a = dead ? (int) GuardianScene.A : Coliseum.A;
        Cast.crowd.b = dead ? (int) GuardianScene.B : Coliseum.B;
    }

    // ------------------------------------------------------------------ the band, the stands

    static BandState band(BandRole r, BossState s, int t) {
        if (GuardianBand.on(s)) return GuardianBand.act(r, s, t).state();
        return switch (s) {
            case P4_BRETHREN -> t < GuardianScene.at("alone") + r.ordinal() * 5 % 24 ? BandState.LISTEN : BandState.DREAD;
            case P4_SOULS -> r.singer() ? t >= GuardianScene.at("singer") - 40 ? BandState.GIVE : BandState.DREAD : t >= GuardianScene.soulAt(r.ordinal()) - GuardianScene.LEAD ? BandState.TAKEN : BandState.DREAD;
            case P4_HALFBAKED -> t < GuardianScene.at("flash") ? BandState.TAKEN : BandState.HYPED;
            case P4_MUCHACHAS, P4_GOODTIME -> BandState.PLAY;
            default -> BandState.HYPED;
        };
    }

    /** Which way one of them is turned (boss/GuardianBand). */
    static float turned(int i, BossState s, int t) {
        float home = Cast.band.get(i).home;
        return GuardianBand.on(s) ? GuardianBand.yaw(home, GuardianBand.act(BandRole.values()[i], s, t)) : home;
    }

    static boolean bones(int i, BossState s, int t) { return s != P4_BRETHREN && (s != P4_SOULS || t >= GuardianScene.soulAt(i) + (i == 0 ? 12 : GuardianScene.BARE)); }

    static Object[] mood(BossState s, int t) {
        return switch (s) {
            case P4_BRETHREN -> t >= GuardianScene.at("turn") ? new Object[]{CrowdMood.GASP, GuardianScene.at("turn")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_HALFBAKED -> t >= GuardianScene.at("flash") ? new Object[]{CrowdMood.FIESTA, GuardianScene.at("flash")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_BOW -> t >= GuardianScene.at("jaw6") ? new Object[]{CrowdMood.HUSH, -100} : t >= GuardianScene.BOW_HIT ? new Object[]{CrowdMood.GASP, GuardianScene.BOW_HIT} : new Object[]{CrowdMood.FIESTA, -100};
            case P4_SERPENTS -> t < GuardianScene.roars(0)[0] + 10 ? new Object[]{CrowdMood.HUSH, -100} : t < GuardianScene.roars(0)[0] + 100 ? new Object[]{CrowdMood.ROAR, GuardianScene.roars(0)[0] + 10}
                    : t < GuardianScene.roars(0)[1] ? new Object[]{CrowdMood.FIESTA, -100} : new Object[]{CrowdMood.ROAR, GuardianScene.roars(0)[1]};
            case P4_TALKING -> new Object[]{CrowdMood.ROAR, 0};
            case P4_TOBAND -> new Object[]{CrowdMood.FIESTA, -100};
            case P4_HONOR -> t >= GuardianScene.at("song") ? new Object[]{CrowdMood.CHEER, GuardianScene.at("song")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_MUCHACHAS -> new Object[]{CrowdMood.CHEER, -100};
            case P4_GOODTIME -> t >= GuardianScene.at("erupt") ? new Object[]{CrowdMood.ROAR, GuardianScene.at("erupt")} : new Object[]{CrowdMood.CHEER, -100};
            default -> new Object[]{CrowdMood.HUSH, -100};
        };
    }

    // ------------------------------------------------------------------ the dancers (SalsaDancerEntity)

    static boolean girls(BossState s, int t) { return s == P4_GOODTIME || s == P4_MUCHACHAS && t >= GuardianScene.at("rise"); }

    /** (his: gone through the floor at the end of it; and while everything stands still the four that stay are by the band: PaponBossEntity.muchachas) */
    static boolean up(int i, BossState s, int t) {
        if (s == P4_GOODTIME) return i < GuardianScene.GIRLS.length || i != GuardianScene.HER && t <= GuardianScene.at("show") + 6;
        return t >= GuardianScene.rises(i) && (i != GuardianScene.HER || t < GuardianScene.at("falls") + 16);
    }

    private static boolean gone(BossState s, int t) { return s == P4_GOODTIME && t > GuardianScene.at("show") + 6; }

    static Vec3 girl(int i, BossState s, int t) { return gone(s, t) && i < GuardianScene.GIRLS.length ? GuardianScene.GIRLS[i] : GuardianScene.girl(i, s, t); }

    static String dances(int i, BossState s, int t) {
        if (i == GuardianScene.HER) return "duet";
        if (s == P4_MUCHACHAS && t < GuardianScene.rises(i) + 40) return "rise";
        return "salsa_" + "abc".charAt(i * 7 % 3);
    }

    static float faces(int i, BossState s, int t) {
        if (!gone(s, t)) return GuardianScene.faces(i, s, t);
        Vec3 g = girl(i, s, t);
        return (float) (Mth.atan2(-g.z, -g.x) * Mth.RAD_TO_DEG) - 90;
    }

    // ------------------------------------------------------------------ what client/GuardianFx makes of it

    static TaleFx.Frame fx(Story.Tick k, Vec3 eye) {
        Vec3 r = BossRenderer.eyePos(Cast.boss, 1), l = BossRenderer.eyePos(Cast.boss, -1), scar = BossRenderer.bonePos(Cast.boss, "scar");
        List<Vec3> band = new ArrayList<>();
        for (Cast.Mariachi m : Cast.band) band.add(m.position());
        return GuardianFx.at(k.state(), k.t(), k.at(), new GuardianFx.Him(r, l, scar, BossRenderer.bonePos(Cast.boss, "hand_l"),
                GuardianFx.bow(BossRenderer.bonePos(Cast.boss, "hand_r"), BossRenderer.bonePos(Cast.boss, "bow_tip_u"), BossRenderer.bonePos(Cast.boss, "bow_tip_l"), Vec3.ZERO)), k.state() == P4_SOULS ? Coliseum.seats(12345, Coliseum.A, Coliseum.B) : List.of(), band, eye);
    }

    // ------------------------------------------------------------------ his serpents: SkySerpentRenderer.draw, its corners written down

    static final class Corners implements VertexConsumer {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private final ByteBuffer one = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        int n;
        @Override public VertexConsumer vertex(double x, double y, double z) { one.putFloat(0, (float) x).putFloat(4, (float) y).putFloat(8, (float) z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { one.putFloat(12, u).putFloat(16, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { out.write(one.array(), 0, 20); n++; }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }

    private static Method place, ruffle, thrash;

    static SerpentModel model(String name) throws Exception {
        @SuppressWarnings("unchecked") Map<String, SerpentModel> cache = (Map<String, SerpentModel>) Cast.get(SerpentModel.class, null, "CACHE");
        if (!cache.containsKey(name)) try (var r = new InputStreamReader(com.groid.cine.sim.geo.GeoSim.resource("assets/papon/serpent/" + name + ".json"), StandardCharsets.UTF_8)) {
            var c = SerpentModel.class.getDeclaredConstructor(JsonObject.class);
            c.setAccessible(true);
            cache.put(name, c.newInstance(JsonParser.parseReader(r).getAsJsonObject()));
        }
        return cache.get(name);
    }

    private static void part(PoseStack pose, ModelPart root, VertexConsumer to) { part(pose, root, to, (float) SkySerpentEntity.SCALE); }

    static void part(PoseStack pose, ModelPart root, VertexConsumer to, float scale) {
        pose.pushPose();
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -1.0, 0);
        root.render(pose, to, 0, 0);
        pose.popPose();
    }

    /** Both of them, {@code flown} ticks out; what of them is in the file is added to {@code geo}. */
    static void serpents(BossState st, int t, JsonArray geo, java.io.OutputStream file, long[] at) throws Exception {
        if (GuardianScene.flown(0, st, t) <= 0 || Boolean.getBoolean("fight.list")) return;          // (half a gigabyte of them, tick by tick, and nothing to draw)
        if (place == null) {
            (place = SkySerpentRenderer.class.getDeclaredMethod("place", PoseStack.class, SerpentPath.class, Vec3.class, double.class, double.class, Runnable.class)).setAccessible(true);
            (thrash = SkySerpentRenderer.class.getDeclaredMethod("thrash", PoseStack.class, float[].class, double.class)).setAccessible(true);
            (ruffle = SkySerpentRenderer.class.getDeclaredMethod("ruffle", SerpentModel.class, String.class, float.class)).setAccessible(true);
        }
        for (int kind = 0; kind < 2; kind++) {
            String name = kind == 0 ? "ouros" : "boros";
            SerpentModel head = model(name + "_head"), body = model(name + "_body");
            SerpentPath path = GuardianScene.path(kind);
            float flown = GuardianScene.flown(kind, st, t);
            if (flown <= 0) continue;
            double s = GuardianScene.run(kind, flown);
            Corners h = new Corners(), b = new Corners();
            PoseStack pose = new PoseStack();
            int r = 999;
            if (st == P4_SERPENTS) for (int q : GuardianScene.roars(kind)) if (t >= q && t < q + 50) r = t - q;
            head.gape(Math.max(SkySerpentEntity.jaw(r, flown, kind), GuardianScene.bares(kind, flown)), flown);
            float[] shakes = SkySerpentEntity.thrash(r, kind);
            ruffle.invoke(null, head, "crest_", flown);
            float far = GuardianScene.deep(s);
            place.invoke(null, pose, path, Vec3.ZERO, s, s - SkySerpentEntity.HEAD * far, (Runnable) () -> {
                try { thrash.invoke(null, pose, shakes, SkySerpentEntity.HEAD * far); } catch (Exception e) { throw new RuntimeException(e); }
                part(pose, head.root, h, (float) SkySerpentEntity.SCALE * far);
            });
            ModelPart main = body.part("body"), tail = body.part("tail"), collar = body.part("collar");
            for (int i = 0; i <= SkySerpentEntity.SEGMENTS; i++) {
                double a = s - SkySerpentEntity.HEAD - i * SkySerpentEntity.SEGMENT;
                if (a <= 0) break;
                boolean last = i == SkySerpentEntity.SEGMENTS;
                if (main != null) main.visible = !last;
                if (tail != null) tail.visible = last;
                if (collar != null) collar.visible = !last && i % 4 == 0;
                ruffle.invoke(null, body, "collar_", flown + i * 3);
                ruffle.invoke(null, body, "fan_", flown);
                place.invoke(null, pose, path, Vec3.ZERO, a, Math.max(0, a - SkySerpentEntity.SEGMENT), (Runnable) () -> part(pose, body.root, b, (float) SkySerpentEntity.SCALE * GuardianScene.deep(a)));
            }
            for (Corners c : new Corners[]{h, b}) {
                JsonArray q = new JsonArray();
                q.add("serpent_" + name + (c == h ? "_head" : "_body"));
                q.add(at[0]);
                q.add(c.n / 4);
                geo.add(q);
                write(c, file, at);
            }
        }
    }

    static void write(Corners c, java.io.OutputStream file, long[] at) throws IOException {
        byte[] b = c.out.toByteArray();
        file.write(b);
        at[0] += b.length;
    }

    // ------------------------------------------------------------------ who a shot may be about

    static void who(Map<String, SceneCritic.Who> who, Story.Tick k) {
        BossState s = k.state();
        for (Object[] o : new Object[][]{{"violin", BandRole.VIOLIN_2}, {"violin2", BandRole.VIOLIN_1}, {"coro", BandRole.CORO_2}, {"trumpet", BandRole.TRUMPET_3}, {"gordo", BandRole.GUITARRON}, {"b1", BandRole.TRUMPET_1}, {"b2", BandRole.TRUMPET_2}, {"b3", BandRole.TRUMPET_3}, {"b4", BandRole.VIOLIN_1}, {"b5", BandRole.VIOLIN_2}, {"b6", BandRole.VIOLIN_3}, {"b7", BandRole.GUITAR},
                {"b8", BandRole.VIHUELA}, {"b9", BandRole.GUITARRON}, {"b10", BandRole.CORO_1}, {"b11", BandRole.CORO_2}, {"b12", BandRole.CORO_3}}) {
            Vec3 g = Cast.band.get(((BandRole) o[1]).ordinal()).position();
            who.put((String) o[0], new SceneCritic.Who(g.add(0, 1.35, 0), g, 1.9, 0));
        }
        Vec3 g = girl(GuardianScene.HER, s, k.t()), moon = GuardianFx.MOON;
        who.put("girl", new SceneCritic.Who(g.add(0, 2.4, 0), g, 3.2, 0));
        who.put("moon", new SceneCritic.Who(moon, moon.add(0, -20, 0), 40, 0));
        who.put("fan", new SceneCritic.Who(new Vec3(9.4, 8.2, 22.4), new Vec3(9.4, 7, 22.4), 1.9, 180));
        who.put("fanM", new SceneCritic.Who(new Vec3(0.9, 8.2, 23.5), new Vec3(0.9, 7, 23.5), 1.9, 180));
        who.put("fanW", new SceneCritic.Who(new Vec3(12.1, 8.2, 21.7), new Vec3(12.1, 7, 21.7), 1.9, 197));
        who.put("fanE", new SceneCritic.Who(new Vec3(22.1, 9.2, 18), new Vec3(22.1, 8, 18), 1.9, 215));
        who.put("fanD", new SceneCritic.Who(new Vec3(12.0, 9.2, 44.5), new Vec3(12.0, 8, 44.5), 1.9, 180));
        for (int i = 0; i < 2; i++) if (s != P4_GOODTIME && (s == P4_SERPENTS || GuardianScene.flown(i, s, k.t()) > 0)) {
            Vec3 h = GuardianScene.path(i).at(GuardianScene.run(i, GuardianScene.flown(i, s, k.t())));
            who.put(i == 0 ? "serpent" : "serpent2", new SceneCritic.Who(h, h.add(0, -6, 0), 12, 0));
        }
    }
}
