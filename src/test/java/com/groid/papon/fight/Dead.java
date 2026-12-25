package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.CrowdMood;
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
        for (int i = 0; i < wasBand.length; i++) Cast.put(Cast.band.get(i), (dead ? isBand : wasBand)[i], Cast.band.get(i).home, 1, 1.9F);
        Cast.crowd.a = dead ? (int) GuardianScene.A : Coliseum.A;
        Cast.crowd.b = dead ? (int) GuardianScene.B : Coliseum.B;
    }

    // ------------------------------------------------------------------ the band, the stands

    static BandState band(BandRole r, BossState s, int t) {
        return switch (s) {
            case P4_BRETHREN -> t < GuardianScene.at("alone") + r.ordinal() * 5 % 24 ? BandState.LISTEN : BandState.DREAD;
            case P4_SOULS -> r.singer() ? t >= GuardianScene.at("singer") - 40 ? BandState.GIVE : BandState.DREAD : t >= GuardianScene.soulAt(r.ordinal()) - GuardianScene.LEAD ? BandState.TAKEN : BandState.DREAD;
            case P4_HALFBAKED -> t < GuardianScene.at("flash") ? BandState.TAKEN : BandState.HYPED;
            case P4_HONOR -> t >= GuardianScene.bows() && t < GuardianScene.up() ? BandState.BOW : t >= GuardianScene.vamonos() && t < GuardianScene.at("nod") - 5 ? BandState.HYPED : t < GuardianScene.at("song") ? BandState.READY : BandState.PLAY;
            case P4_MUCHACHAS, P4_GOODTIME -> BandState.PLAY;
            default -> BandState.HYPED;
        };
    }

    /** Which way one of them is turned, over his own (PaponBossEntity.farewell). */
    static float turned(int i, BossState s, int t) {
        if (s != P4_HONOR || t < GuardianScene.at("farewell_a") || t >= GuardianScene.vamonos()) return Cast.band.get(i).home;
        int who = t < GuardianScene.at("farewell_b") ? BandRole.VIOLIN_2.ordinal() : t < GuardianScene.at("farewell_c") ? 0 : BandRole.TRUMPET_3.ordinal();
        Vec3 at = Cast.band.get(i).position(), to = i != who ? Cast.band.get(who).position() : who == 0 ? Cast.band.get(BandRole.VIOLIN_2.ordinal()).position()
                : who == BandRole.VIOLIN_2.ordinal() ? Cast.band.get(0).position() : Cast.band.stream().map(m -> m.position()).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / Cast.band.size());
        float want = (float) (Mth.atan2(to.z - at.z, to.x - at.x) * Mth.RAD_TO_DEG) - 90;
        return Cast.band.get(i).home + Mth.wrapDegrees(want - Cast.band.get(i).home);
    }

    static boolean bones(int i, BossState s, int t) { return s != P4_BRETHREN && (s != P4_SOULS || t >= GuardianScene.soulAt(i) + (i == 0 ? 12 : GuardianScene.BARE)); }

    static Object[] mood(BossState s, int t) {
        return switch (s) {
            case P4_BRETHREN -> t >= GuardianScene.at("turn") ? new Object[]{CrowdMood.GASP, GuardianScene.at("turn")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_HALFBAKED -> t >= GuardianScene.at("flash") ? new Object[]{CrowdMood.FIESTA, GuardianScene.at("flash")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_BOW -> t >= GuardianScene.BOW_HIT ? new Object[]{CrowdMood.GASP, GuardianScene.BOW_HIT} : new Object[]{CrowdMood.FIESTA, -100};
            case P4_SERPENTS -> t < 2 ? new Object[]{CrowdMood.FIESTA, -100} : t < 62 ? new Object[]{CrowdMood.GASP, 2} : t < 150 ? new Object[]{CrowdMood.FIESTA, -100} : new Object[]{CrowdMood.ROAR, 150};
            case P4_TALKING -> new Object[]{CrowdMood.ROAR, 0};
            case P4_TOBAND -> new Object[]{CrowdMood.FIESTA, -100};
            case P4_HONOR -> t >= GuardianScene.at("song") ? new Object[]{CrowdMood.CHEER, GuardianScene.at("song")} : new Object[]{CrowdMood.HUSH, -100};
            case P4_MUCHACHAS -> new Object[]{CrowdMood.CHEER, -100};
            case P4_GOODTIME -> t >= GuardianScene.at("erupt") && t < GuardianScene.at("freeze") ? new Object[]{CrowdMood.ROAR, GuardianScene.at("erupt")} : new Object[]{t < 90 ? CrowdMood.CHEER : CrowdMood.HUSH, -100};
            default -> new Object[]{CrowdMood.HUSH, -100};
        };
    }

    // ------------------------------------------------------------------ the dancers (SalsaDancerEntity)

    static boolean girls(BossState s, int t) { return s == P4_GOODTIME || s == P4_MUCHACHAS && t >= GuardianScene.at("rise"); }

    static boolean up(int i, BossState s, int t) { return s == P4_GOODTIME || t >= GuardianScene.rises(i); }

    static String dances(int i, BossState s, int t) {
        if (s == P4_MUCHACHAS && t < GuardianScene.rises(i) + 30) return "rise";
        if (i == GuardianScene.HER && s == P4_MUCHACHAS && t >= GuardianScene.at("twirl") && t < GuardianScene.at("twirl") + 110) return "twirled";
        return "salsa_" + "abc".charAt(i * 7 % 3);
    }

    static float faces(int i, BossState s, int t) {
        Vec3 g = GuardianScene.GIRLS[i], to = i == GuardianScene.HER && s == P4_MUCHACHAS && t >= GuardianScene.at("twirl") ? GuardianScene.stand(s, t) : Vec3.ZERO;
        return (float) (Mth.atan2(to.z - g.z, to.x - g.x) * Mth.RAD_TO_DEG) - 90;
    }

    // ------------------------------------------------------------------ what client/GuardianFx makes of it

    static TaleFx.Frame fx(Story.Tick k) {
        Vec3 r = BossRenderer.eyePos(Cast.boss, 1), l = BossRenderer.eyePos(Cast.boss, -1), scar = BossRenderer.bonePos(Cast.boss, "scar");
        List<Vec3> band = new ArrayList<>();
        for (Cast.Mariachi m : Cast.band) band.add(m.position());
        return GuardianFx.at(k.state(), k.t(), k.at(), new GuardianFx.Him(r, l, scar, BossRenderer.bonePos(Cast.boss, "hand_l"),
                GuardianFx.bow(BossRenderer.bonePos(Cast.boss, "hand_r"), BossRenderer.bonePos(Cast.boss, "bow_tip_u"), BossRenderer.bonePos(Cast.boss, "bow_tip_l"), Vec3.ZERO)), k.state() == P4_SOULS ? Coliseum.seats(12345, Coliseum.A, Coliseum.B) : List.of(), band);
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

    private static Method place, ruffle;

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
        float flown = GuardianScene.flown(st, t);
        if (flown <= 0 || GuardianScene.still(st, t) > 0 || Boolean.getBoolean("fight.list")) return;          // (half a gigabyte of them, tick by tick, and nothing to draw)
        if (place == null) {
            (place = SkySerpentRenderer.class.getDeclaredMethod("place", PoseStack.class, SerpentPath.class, Vec3.class, double.class, double.class, Runnable.class)).setAccessible(true);
            (ruffle = SkySerpentRenderer.class.getDeclaredMethod("ruffle", SerpentModel.class, String.class, float.class)).setAccessible(true);
        }
        for (int kind = 0; kind < 2; kind++) {
            String name = kind == 0 ? "ouros" : "boros";
            SerpentModel head = model(name + "_head"), body = model(name + "_body");
            SerpentPath path = GuardianScene.path(kind);
            double s = flown * SkySerpentEntity.SPEED;
            Corners h = new Corners(), b = new Corners();
            PoseStack pose = new PoseStack();
            ModelPart jaw = head.part("lower_jaw");
            int r = st == P4_SERPENTS ? t - GuardianScene.ROARS[kind][0] : -1;
            if (jaw != null) jaw.xRot = 0.75F * (r >= 0 && r < 44 ? Mth.sin(r / 44F * Mth.PI) : 0.12F);
            ruffle.invoke(null, head, "crest_", flown);
            place.invoke(null, pose, path, Vec3.ZERO, s, s - SkySerpentEntity.HEAD, (Runnable) () -> part(pose, head.root, h));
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
                place.invoke(null, pose, path, Vec3.ZERO, a, Math.max(0, a - SkySerpentEntity.SEGMENT), (Runnable) () -> part(pose, body.root, b));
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

    /** The smoke they come out of (SkySerpentRenderer.smoke): {x, y, z, half its size, turn, how light, how thick}. */
    static JsonArray smoke(BossState st, int t) {
        JsonArray out = new JsonArray();
        float flown = GuardianScene.flown(st, t);
        double through = flown * SkySerpentEntity.SPEED / (SkySerpentEntity.HEAD + SkySerpentEntity.SEGMENT * (SkySerpentEntity.SEGMENTS + 1));
        if (flown < 0 || through >= 1.6) return out;
        float k = (float) Math.min(1, Math.min(flown / 20.0, (1.6 - through) / 0.4));
        for (int kind = 0; kind < 2; kind++) {
            java.util.Random r = new java.util.Random((kind + 40) * 31L);
            for (int i = 0; i < 70; i++) {
                double ang = r.nextDouble() * Math.PI * 2 + flown * (0.004 + r.nextDouble() * 0.01) * (i % 2 == 0 ? 1 : -1), rad = (8 + r.nextDouble() * 38) * (0.5 + 0.5 * k);
                Vec3 p = GuardianScene.portal(kind).add(Math.cos(ang) * rad, (r.nextDouble() - 0.5) * 30 * k, Math.sin(ang) * rad);
                float size = (float) ((16 + r.nextDouble() * 22) * k), spin = flown * 0.01F * (r.nextBoolean() ? 1 : -1) + r.nextFloat() * 6;
                JsonArray q = new JsonArray();
                for (double v : new double[]{p.x, p.y, p.z, size, spin, (10 + r.nextInt(18)) / 255.0, 0.92 * k}) q.add(Math.round(v * 1e3) / 1e3);
                out.add(q);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ who a shot may be about

    static void who(Map<String, SceneCritic.Who> who, Story.Tick k) {
        BossState s = k.state();
        for (Object[] o : new Object[][]{{"violin", BandRole.VIOLIN_2}, {"trumpet", BandRole.TRUMPET_3}, {"gordo", BandRole.GUITARRON}, {"b1", BandRole.TRUMPET_1}, {"b2", BandRole.TRUMPET_2}, {"b3", BandRole.TRUMPET_3}, {"b4", BandRole.VIOLIN_1}, {"b5", BandRole.VIOLIN_2}, {"b6", BandRole.VIOLIN_3}, {"b7", BandRole.GUITAR},
                {"b8", BandRole.VIHUELA}, {"b9", BandRole.GUITARRON}, {"b10", BandRole.CORO_1}, {"b11", BandRole.CORO_2}, {"b12", BandRole.CORO_3}}) {
            Vec3 g = Cast.band.get(((BandRole) o[1]).ordinal()).position();
            who.put((String) o[0], new SceneCritic.Who(g.add(0, 1.35, 0), g, 1.9, 0));
        }
        Vec3 g = GuardianScene.GIRLS[GuardianScene.HER], moon = GuardianFx.MOON;
        who.put("girl", new SceneCritic.Who(g.add(0, 2.4, 0), g, 3.2, 0));
        who.put("moon", new SceneCritic.Who(moon, moon.add(0, -20, 0), 40, 0));
        who.put("fan", new SceneCritic.Who(new Vec3(9.4, 8.2, 22.4), new Vec3(9.4, 7, 22.4), 1.9, 180));
        who.put("fanM", new SceneCritic.Who(new Vec3(0.9, 8.2, 23.5), new Vec3(0.9, 7, 23.5), 1.9, 180));
        who.put("fanW", new SceneCritic.Who(new Vec3(12.1, 8.2, 21.7), new Vec3(12.1, 7, 21.7), 1.9, 197));
        who.put("fanE", new SceneCritic.Who(new Vec3(22.1, 9.2, 18), new Vec3(22.1, 8, 18), 1.9, 215));
        who.put("fanD", new SceneCritic.Who(new Vec3(12.0, 9.2, 44.5), new Vec3(12.0, 8, 44.5), 1.9, 180));
        if (s != P4_SERPENTS || k.t() >= 58) return;
        Vec3 h = GuardianScene.path(0).at(Math.max(0, GuardianScene.flown(s, k.t())) * SkySerpentEntity.SPEED);
        who.put("serpent", new SceneCritic.Who(h, h.add(0, -6, 0), 12, 0));
    }
}
