package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.cine.sim.geo.GeoSim;
import com.groid.cine.sim.geo.PoseTrack;
import com.groid.papon.boss.AuraScene;
import com.groid.papon.boss.BandRole;
import com.groid.papon.boss.BandState;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.boss.CrowdMood;
import com.groid.papon.boss.GodScene;
import com.groid.papon.boss.DeathCues;
import com.groid.papon.boss.DeathScene;
import com.groid.papon.boss.GuardianScene;
import com.groid.papon.boss.SaltScene;
import com.groid.papon.boss.TaleScene;
import com.groid.papon.boss.WakeScene;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.VoiceLines;
import com.groid.papon.client.BossModel;
import com.groid.papon.client.BossRenderer;
import com.groid.papon.client.Cinematic;
import com.groid.papon.client.ColiseumCrowdRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import static com.groid.papon.boss.BossState.*;
import static com.groid.papon.fight.Story.beat;

/**
 * The fight's cutscenes as pictures, with no game (tools/fight_draw.sh): the game's own camera (client/Cinematic: its shots, its unblocking, its
 * easing, its cuts) run tick by tick on stand-ins ({@link Cast}) that go where the server sends them ({@link Story}), he posed by GeckoLib and the
 * game's own BossModel and BossFace. What tools/fight_draw.py draws is written to build/fight/draw; every shot, with what it breaks, to
 * build/fight/&lt;scene&gt;_shots.txt.
 * <pre>
 *   guardian                     three pictures a shot
 *   guardian:P4_IGNIS,P4_THRONE  of some states; guardian:P4_IGNIS@100-140/4 every fourth tick of a stretch
 * </pre>
 */
final class FightDraw {
    private static final Path DIR = Path.of("build/fight/draw");
    private static final float[] AT = {0.1F, 0.5F, 0.9F};

    /** One tick's camera, and what it did to the picture. */
    private record Seen(Vec3 eye, Vec3 aim, float fov, float roll, float flash, float blur, float vignette, boolean pov, boolean cut, int shot, com.groid.papon.boss.DeathScene.You you) {}

    private final String scene;
    private final Story story;
    private final BossModel model;
    private final com.groid.papon.client.WanderingPaponModel littleModel;
    private final Cast.Little little = Cast.bare(Cast.Little.class);
    /** On the truck's set (his entrance). */
    private final boolean truck;
    /** The truck's set again: his ghost's (scene 8). */
    private final boolean shop;
    /** Out in the open, wherever the fight was (the knockdown); and his bowl with the band asleep in it. */
    private final boolean field, wake;
    /** The storyboard panel of every tick (Cinematic.truckShot), 0 anywhere else. */
    private final List<Integer> panels = new ArrayList<>();
    private AnimationProcessor<?> rig;
    private final com.groid.papon.client.MariachiModel bandModel = new com.groid.papon.client.MariachiModel() {
        @Override @SuppressWarnings("unchecked")
        public AnimationProcessor<com.groid.papon.boss.MariachiEntity> getAnimationProcessor() { return (AnimationProcessor<com.groid.papon.boss.MariachiEntity>) rig; }
    };

    private FightDraw(String scene) {
        this.scene = scene;
        this.story = new Story(scene);
        this.truck = scene.equals("truck");
        this.shop = scene.equals("open");
        this.field = scene.equals("salt");
        this.wake = scene.equals("wake");
        this.littleModel = new com.groid.papon.client.WanderingPaponModel() {
            @Override @SuppressWarnings("unchecked")
            public AnimationProcessor<com.groid.papon.entity.WanderingPaponEntity> getAnimationProcessor() { return (AnimationProcessor<com.groid.papon.entity.WanderingPaponEntity>) rig; }
        };
        this.model = new BossModel() {
            @Override @SuppressWarnings("unchecked")
            public AnimationProcessor<PaponBossEntity> getAnimationProcessor() { return (AnimationProcessor<PaponBossEntity>) rig; }
        };
    }

    public static void main(String[] args) throws Exception {
        FightSets.boot();
        Files.createDirectories(DIR);
        List<long[]> blocks = new ArrayList<>(FightSets.plan(false));
        blocks.removeIf(FightSets::barrier);
        for (String a : args.length > 0 ? List.of(args) : Story.SCENES.keySet()) {
            Cast.call(FightSets.coliseum(false), blocks);
            String s = a.contains(":") ? a.substring(0, a.indexOf(':')) : a;
            long from = System.nanoTime();
            int n = new FightDraw(s).write(a.contains(":") ? a.substring(a.indexOf(':') + 1) : "");
            System.out.printf(Locale.ROOT, "%s: %d pictures posed, %.1f s%n", a, n, (System.nanoTime() - from) / 1e9);
        }
        System.exit(0);
    }

    // ------------------------------------------------------------------ the camera: the game's own

    private static Method method(String name, Class<?>... p) throws NoSuchMethodException {
        Method m = Cinematic.class.getDeclaredMethod(name, p);
        m.setAccessible(true);
        return m;
    }

    private static Object call(Method m, Object... a) throws Exception {
        try { return m.invoke(null, a); } catch (InvocationTargetException e) { throw e.getCause() instanceof Exception x ? x : new IllegalStateException(e.getCause()); }
    }

    private static float f(String field) { return ((Number) Cast.get(Cinematic.class, null, field)).floatValue(); }

    private Method shot, unblock, move;
    private float flash, blur, vignette;
    private int shots = -1;

    private static Object part(Object shot, String name) throws Exception {
        Method m = shot.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(shot);
    }

    /** Cinematic.tick, for a cutscene that is running. */
    private Seen film() throws Exception {
        if (shot == null) {
            shot = method("bossShot", PaponBossEntity.class);
            Class<?> s = shot.getReturnType();
            unblock = method("unblock", Minecraft.class, s, PaponBossEntity.class);
            move = method("moveCamera", s);
            Cast.set(Cinematic.class, null, "camera", Cast.lens);
        }
        Cast.set(Cinematic.class, null, "pov", null);
        setF("blurWant", 0);
        setF("flashTarget", -1);
        Object s = call(shot, Cast.boss);
        if (s == null) return null;
        boolean pov = Cast.get(Cinematic.class, null, "pov") != null;
        if (!pov) s = call(unblock, Minecraft.getInstance(), s, Cast.boss);
        boolean jumped = (boolean) call(method("jumped", shot.getReturnType()), s) || (boolean) part(s, "cut") && !(boolean) Cast.get(Cinematic.class, null, "cutAsked");
        call(move, s);
        float want = f("flashTarget"), bw = f("blurWant");
        flash = want < 0 ? Math.max(0, flash - 0.08F) : want;
        blur += (bw - blur) * (bw > blur ? 0.5F : 0.25F);
        vignette = Mth.clamp(vignette + (pov ? 0.1F : -0.1F), 0, 1);
        if (jumped || shots < 0) shots++;
        Vec3 eye = Cast.lens.position();
        return new Seen(eye, eye.add(Vec3.directionFromRotation(Cast.lens.getXRot(), Cast.lens.getYRot()).scale(8)), f("fov"), f("roll"), flash, blur, vignette, pov || Cinematic.aside((int) Cast.get(Cinematic.class, null, "truckShot")), jumped, shots, Cinematic.you());
    }

    private static void setF(String field, float v) throws Exception {
        Field f = Cinematic.class.getDeclaredField(field);
        f.setAccessible(true);
        f.setFloat(null, v);
    }

    // ------------------------------------------------------------------ him

    private final Map<String, GeoSim.Actor> him = new HashMap<>(), forms = new HashMap<>();
    private final Map<String, String> playing = new HashMap<>();
    private final Map<String, BakedAnimations> clips = new HashMap<>();
    private JsonObject bossClips;

    private BakedAnimations clips(String anims) throws IOException {
        BakedAnimations b = clips.get(anims);
        if (b == null) clips.put(anims, b = GeoSim.animations("assets/papon/animations/entity/" + anims + ".animation.json"));
        return b;
    }

    private GeoSim.Actor actor(Map<String, GeoSim.Actor> in, String rig, String anims, int blend) throws IOException {
        GeoSim.Actor a = in.get(rig);
        if (a == null) in.put(rig, a = new GeoSim.Actor("assets/papon/geo/entity/" + rig + ".geo.json", clips(anims), "animation.", blend));
        return a;
    }

    private void ask(String who, GeoSim.Actor a, String clip, float from) {
        if (clip.equals(playing.get(who))) return;
        playing.put(who, clip);
        a.play(clip, from);
    }

    private static String rig(Story.Tick k) { return k.form() >= 4 ? "papon_muertos" : k.form() >= 3 ? "papon_ascended" : "papon_boss"; }

    private static String clip(BossState s) { return "papon_boss." + (s == P4_SERPENTS ? "p4_watch" : s == P4_TOBAND ? "p4_walk" : s == P2_SHOWTIME ? "p2_groove" : s == P2_ARRIVE ? "p2_arrive_sky" : s.name().toLowerCase(Locale.ROOT)); }

    /** PaponBossEntity.animateForm, for the scenes here. */
    private static String wears(BossState s, int t) {
        if (SaltScene.on(s)) return s == P2_SCREAM ? "p2_sprout" : null;
        if (s == P2_ARRIVE) return t < WakeScene.at("land") ? "p2_form_fly" : "p2_form_idle";
        if (AuraScene.on(s) && s != P2_APOLOGY) return "p2_form_aura";
        if (GodScene.on(s) && s != P3_RETURN && s != P3_BLACKOUT && (s != P3_SERENADE || t >= beat("serenade.hit1", 0))) {
            if (s == P3_SERENADE) return t >= beat("serenade.last", 0) - 4 ? "a_wings_sprout" : "a_wings_none";
            if (s == P3_ASCEND) return t < beat("ascend.down", 0) ? "a_wings_fly" : t >= beat("ascend.word", 0) && t < beat("ascend.word", 0) + 20 ? "a_wings_slam" : "a_wings_idle";
            int d = s == P3_GO ? t - beat("go.go", 0) : -1;
            return d >= 0 && d < 20 ? "a_wings_slam" : "a_wings_idle";
        }
        if (!s.phaseFour() && !s.theEnd()) return "p2_form_idle";
        if (s.theEnd()) return s == P5_FALL && t < DeathScene.at("stands") ? "a_wings_folded" : "a_wings_none";
        if (s == P4_HALFBAKED && GuardianScene.risen(s, t)) return t >= GuardianScene.at("wings") ? "a_wings_unfurl" : "a_wings_folded";
        if (s == P4_TOBAND || s == P4_HONOR || s == P4_MUCHACHAS) return "a_wings_folded";
        if (s == P4_THRONE && t >= TaleScene.at("moonlit") + 4) return t < TaleScene.at("moonlit") + 44 ? "a_wings_unfurl" : "a_wings_idle";
        return TaleScene.on(s) ? "a_wings_folded" : "a_wings_idle";
    }

    private static int prop(BossState s, int t) { return s == P4_BOW && t >= GuardianScene.BOW_FORM || s == P4_SERPENTS && t < GuardianScene.at("over") ? 3 : s == P4_IGNIS && t >= beat("p4.head_out", 20) && t < beat("p4.throw", 109) ? 4 : 0; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private GeoSim.Actor pose(Story.Tick k, int time) throws IOException {
        String rigName = rig(k), w = wears(k.state(), k.t());
        GeoSim.Actor a = actor(him, rigName, "papon_boss", 3), f = actor(forms, rigName, "papon_boss", 4);
        ask(rigName, a, clip(k.state()), time - k.t());
        if (w != null) {
            ask("form " + rigName, f, "papon_boss." + w, time);
            f.pose(time);
        }
        a.custom(m -> {
            JsonObject bones = w == null ? new JsonObject() : bossClips.getAsJsonObject("animation.papon_boss." + w).getAsJsonObject("bones");
            for (String n : truck || shop ? java.util.Set.<String>of() : bones.keySet()) {
                GeoBone x = a.bone(n), y = f.bone(n);
                if (x == null || y == null) continue;
                JsonObject ch = bones.getAsJsonObject(n);
                if (ch.has("rotation")) x.updateRotation(y.getRotX(), y.getRotY(), y.getRotZ());
                if (ch.has("position")) x.updatePosition(y.getPosX(), y.getPosY(), y.getPosZ());
                if (ch.has("scale")) x.updateScale(y.getScaleX(), y.getScaleY(), y.getScaleZ());
            }
            rig = a.getAnimationProcessor();
            model.setCustomAnimations(Cast.boss, 777, new AnimationState(Cast.boss, 0, 0, 0, false));
        });
        a.pose(time);
        // where the renderer leaves his eyes and fists for the camera (BossRenderer's maps: about his feet, his scale left out)
        Map<String, Matrix4f> m = a.matrices();
        Vec3[] eyes = {world(a, m, "eye_r", k), world(a, m, "eye_l", k)};
        ((Map<Integer, Vec3[]>) Cast.get(BossRenderer.class, null, "EYES")).put(777, eyes);
        Map<String, Vec3> at = new HashMap<>();
        for (String n : new String[]{"hand_r", "hand_l", "scar", "bow_tip_u", "bow_tip_l"}) if (m.containsKey(n)) at.put(n, world(a, m, n, k));
        ((Map<Integer, Map<String, Vec3>>) Cast.get(BossRenderer.class, null, "BONES")).put(777, at);
        return a;
    }

    /** A bone's pivot in the world, of a rig drawn at {@code scale}. */
    private static Vec3 spot(GeoSim.Actor a, Map<String, Matrix4f> m, String bone, float scale, Vec3 at, float yaw) {
        GeoBone g = a.bone(bone);
        Vector3f v = m.get(bone).transformPosition(new Vector3f(g.getPivotX() / 16F, g.getPivotY() / 16F, g.getPivotZ() / 16F)).rotateY((180 - yaw) * Mth.DEG_TO_RAD).mul(scale);
        return at.add(v.x, v.y, v.z);
    }

    /** A pose in a few numbers, for the critic's statues: every bone's turn. */
    private static float[] signature(GeoSim.Actor a) {
        List<Float> l = new ArrayList<>();
        for (String n : new String[]{"root", "torso", "arm_r", "arm_l", "body", "eye_r", "brow_r", "leg_r"}) {
            GeoBone b = a.bone(n);
            if (b == null) continue;
            for (float v : new float[]{b.getRotX(), b.getRotY(), b.getRotZ()}) l.add(v * Mth.RAD_TO_DEG);
            l.add(b.getPosX());
        }
        float[] f = new float[l.size()];
        for (int i = 0; i < f.length; i++) f[i] = l.get(i);
        return f;
    }

    private final List<TruckCritic.At> film = new ArrayList<>();
    private final List<AuraCritic.At> bowl = new ArrayList<>();
    private final List<SceneCritic.At> filmed = new ArrayList<>();

    /** Stood aside, he watches (PaponBossEntity.tickLeapOut). */
    private static final float ASIDE = -33;

    private static Vec3 smallAt(Story.Tick k) { return k.state() == TRUCK ? new Vec3(0, 0, 0.9) : new Vec3(-1.6, 0, 1.3); }

    private void remember(Story.Tick k, Seen s, int panel, GeoSim.Actor a, GeoSim.Actor small) {
        Map<String, Matrix4f> m = a.matrices(), n = small.matrices();
        Vec3 at = smallAt(k), c = spot(a, m, "eye_r", 1.5F, k.at(), k.yaw()).lerp(spot(a, m, "eye_l", 1.5F, k.at(), k.yaw()), 0.5);
        film.add(new TruckCritic.At(s.eye, s.aim, s.fov, s.roll, panel, c, spot(a, m, "root", 1.5F, k.at(), k.yaw()), spot(small, n, "eyelids", 1, at, k.state() == TRUCK ? 180 : ASIDE), spot(small, n, "root", 1, at, k.state() == TRUCK ? 180 : ASIDE),
                spot(a, m, "fraud_coupon", 1.5F, k.at(), k.yaw()), a.bone("fraud_coupon").getScaleX(), signature(a), signature(small), 180 - small.bone("root").getRotY() * Mth.RAD_TO_DEG));
    }

    /** What {@link SceneCritic} needs of a tick: the camera, and everybody a shot may be about. */
    private SceneCritic.At remember(Story.Tick k, Seen s, int panel, GeoSim.Actor a) {
        Map<String, Matrix4f> m = a.matrices();
        float big = size(k);
        Map<String, SceneCritic.Who> who = new java.util.LinkedHashMap<>();
        who.put("him", new SceneCritic.Who(spot(a, m, "eye_r", big, k.at(), k.yaw()).lerp(spot(a, m, "eye_l", big, k.at(), k.yaw()), 0.5), k.at(), big * 1.5, k.yaw()));
        Vec3 g = Cast.band.get(0).position();
        who.put("singer", new SceneCritic.Who(g.add(0, 1.35, 0), g, 1.9, 0));
        if (wake) for (Object[] o : new Object[][]{{"violin", BandRole.VIOLIN_2}, {"trumpet", BandRole.TRUMPET_2}, {"gordo", BandRole.GUITARRON}}) {
            Vec3 p = WakeScene.place((BandRole) o[1]);
            who.put((String) o[0], new SceneCritic.Who(p.add(0, 1.35, 0), p, 1.9, 0));
        }
        if (GodScene.on(k.state())) {
            who.put("fan", new SceneCritic.Who(new Vec3(-1, 8.8, 24), new Vec3(-1, 7, 24), 1.9, 180));
        }
        GodScene.Car c = field || wake ? null : GodScene.car(k.state(), k.t());
        if (c != null) who.put("car", new SceneCritic.Who(c.mid().add(0, 0.3, 0), c.foot(), 1.9, c.yaw()));
        if (shop) atWindow(who, k);
        else if (DeathScene.on(k.state())) End.who(who, k);
        else if (GuardianScene.on(k.state())) Dead.who(who, k);
        else if (TaleScene.on(k.state())) memories(who, k);
        else if (c == null && scene.equals("god")) who.put("car", new SceneCritic.Who(new Vec3(-30, 1.4, 0), new Vec3(-30, 0, 0), 2.6, -90));
        return new SceneCritic.At(s.eye, s.aim, s.fov, s.roll, panel, who, signature(a));
    }

    /** How big he is drawn (BossRenderer.scaleOf). */
    private static float size(Story.Tick k) {
        if (DeathScene.on(k.state())) return DeathScene.size(k.state(), k.t());
        if (k.state() == P6_OPEN || k.form() < 2) return 1.5F;
        if (k.form() < 3) return 1.75F;
        if (k.form() >= 4) return 2.25F;
        return k.state() == P3_SERENADE ? Mth.lerp(GodScene.gold(P3_SERENADE, k.t(), "body"), 1.75F, 2) : k.state() == P3_RETURN || k.state() == P3_BLACKOUT ? 1.75F : 2;
    }

    private static JsonArray list(float[] f) {
        JsonArray a = new JsonArray();
        for (float v : f) a.add(Math.round(v * 1e4) / 1e4);
        return a;
    }

    /** Who a shot of scene 5 may be about besides him: his throne, his gates, his gold, his own, the moon, whose head it is. */
    private static void memories(Map<String, SceneCritic.Who> who, Story.Tick k) {
        Vec3 throne = Cast.boss.throne, gate = new Vec3(-29, 0, 0), gold = new Vec3(0, 0, 0), house = new Vec3(1.0, 7.6, 26), head = TaleScene.LANDS;
        who.put("throne", new SceneCritic.Who(throne.add(0, 1, 0), throne.add(0, -1, 0), 3.2, 0));
        who.put("gate", new SceneCritic.Who(gate.add(0, 2.4, 0), gate, 5, -90));
        who.put("gold", new SceneCritic.Who(gold.add(0, 0.1, 0), gold, 8, 0));
        who.put("fans", new SceneCritic.Who(house.add(0, 1.2, 0), house, 1.9, 180));
        who.put("head", new SceneCritic.Who(head.add(0, 0.8, 0), head, 1.6, 0));
        Vec3 moon = new Vec3(0, Math.sin(com.groid.papon.boss.PaponBossEntity.MOON_ELEV) * com.groid.papon.boss.PaponBossEntity.MOON_DIST, -Math.cos(com.groid.papon.boss.PaponBossEntity.MOON_ELEV) * com.groid.papon.boss.PaponBossEntity.MOON_DIST);
        who.put("moon", new SceneCritic.Who(moon, moon.add(0, -20, 0), 40, 0));
    }

    /** Scene 5's own: client/TaleFx. */
    private void tale(JsonObject o, Story.Tick k, Vec3 eye) {
        o.addProperty("seen", false);
        o.addProperty("scale", size(k));
        com.groid.papon.client.TaleFx.Frame f = shop ? com.groid.papon.client.ShopFx.at(k.t(), BossRenderer.bonePos(Cast.boss, "hand_r")) : DeathScene.on(k.state()) ? End.fx(k) : GuardianScene.on(k.state()) ? Dead.fx(k, eye) : com.groid.papon.client.TaleFx.at(k.state(), k.t(), Cast.boss.throneSpot());
        JsonArray things = new JsonArray(), quads = new JsonArray(), glows = new JsonArray();
        List<com.groid.papon.client.TaleFx.Thing> all = new ArrayList<>(f.things());
        if (TaleScene.coupon(k.state(), k.t())) all.add(new com.groid.papon.client.TaleFx.Thing("finale_tale_coupon", com.groid.papon.client.TaleFx.coupon(BossRenderer.bonePos(Cast.boss, "hand_r"), k.yaw(), k.t()), 1));
        for (var p : all) {
            JsonArray q = new JsonArray();
            q.add(p.mesh());
            q.add(p.alpha());
            for (float v : p.at().get(new float[16])) q.add(v);
            things.add(q);
        }
        for (float[] q : f.quads()) quads.add(list(q));
        for (float[] q : f.glows()) glows.add(list(q));
        o.add("things", things);
        JsonObject fx = new JsonObject();
        fx.add("quads", quads);
        fx.add("glows", glows);
        o.add("fx", fx);
    }

    /** Who a shot of scene 8 may be about besides him: the window, the flower, you, the little one, whichever coupon it is. */
    private static void atWindow(Map<String, SceneCritic.Who> who, Story.Tick k) {
        Vec3 petal = com.groid.papon.boss.ShopScene.petal(k.t()), you = com.groid.papon.boss.ShopScene.YOU, little = com.groid.papon.boss.ShopScene.little(k.t());
        int a = com.groid.papon.boss.ShopScene.at("coupon"), z = com.groid.papon.boss.ShopScene.at("took"), out = com.groid.papon.boss.ShopScene.at("out");
        double[] c = com.groid.papon.boss.ShopScene.coupon(Mth.clamp(k.t(), a, z)), v = com.groid.papon.boss.ShopScene.voucher(Math.max(k.t(), out));
        Vec3 paper = new Vec3(c[0], c[1], c[2]), fake = new Vec3(v[0], v[1], v[2]);
        who.put("voucher", new SceneCritic.Who(fake, fake.add(0, -0.35, 0), 0.7, 0));
        who.put("window", new SceneCritic.Who(new Vec3(0, 2.6, -1), new Vec3(0, 0, -1), 4, 0));
        who.put("petal", new SceneCritic.Who(petal, petal.add(0, -0.35, 0), 0.7, 0));
        who.put("coupon", new SceneCritic.Who(paper, paper.add(0, -0.35, 0), 0.7, 0));
        who.put("you", new SceneCritic.Who(you.add(0, 1.62, 0), you, 1.8, 180));
        who.put("small", new SceneCritic.Who(little.add(0, 1.0, 0), little, 1.3, com.groid.papon.boss.ShopScene.littleYaw(k.t())));
    }

    /** Scene 8's cast: him as his ghost, the little one, you (Cinematic.openCast). */
    private static void shop(JsonObject o, Story.Tick k, JsonArray small, int panel) {
        o.addProperty("seen", false);
        o.addProperty("ghost", true);
        o.addProperty("gone", panel == 284 || panel == 291 || panel == 293);
        if (com.groid.papon.boss.ShopScene.littleThere(k.t())) small.add(body(com.groid.papon.boss.ShopScene.little(k.t()), com.groid.papon.boss.ShopScene.littleYaw(k.t()), 1, 0));
        if (panel != 292 && panel != 294) o.add("yourself", End.you(com.groid.papon.boss.ShopScene.you(k.t())));
    }

    /** Scene 4's own: his size, how far the gold has got, the car, client/GodFx. */
    private void god(JsonObject o, Story.Tick k) {
        BossState s = k.state();
        o.addProperty("scale", size(k));
        o.addProperty("robbed", s.ordinal() < P3_TOSS.ordinal() && s != P3_GO || s == P3_TOSS && k.t() < beat("toss.catch", 0) || s == P3_ASCEND);
        o.addProperty("spot", s != P3_RETURN && (s != P3_BLACKOUT || k.t() >= beat("gold.spot", 0)));
        o.addProperty("seen", false);
        if (k.form() >= 3) {
            JsonObject g = new JsonObject();
            for (String b : new String[]{"hand_r", "fore_r", "arm_r", "arm_l", "leg_r", "leg_l", "body"}) g.addProperty(b, GodScene.gold(s, k.t(), b));
            o.add("gold", g);
            o.addProperty("aura", s == P3_SERENADE ? k.t() < beat("serenade.last", 0) ? 0.2F + 0.7F * GodScene.ring(s, k.t()) : Math.max(0.3F, 1.1F - (k.t() - beat("serenade.last", 0)) / 24F) : 0.24F);
        }
        GodScene.Car c = GodScene.car(s, k.t());
        if (c != null) o.add("god_car", list(new float[]{(float) c.mid().x, (float) c.mid().y, (float) c.mid().z, c.yaw(), c.pitch(), c.roll(), c.wide(), c.high(), c.deep(), c.sky() ? 1 : 0, GodScene.glows(s, k.t()) ? 1 : 0, s == P3_GO ? 0 : 1, GodScene.steer(s, k.t()), GodScene.spun(s, k.t(), false), GodScene.spun(s, k.t(), true)}));
        com.groid.papon.client.GodFx.Frame f = com.groid.papon.client.GodFx.at(s, k.t());
        if (s == P3_TOSS && GodScene.guitar(k.t()) != null) { JsonArray q = new JsonArray(); for (double v : GodScene.guitar(k.t())) q.add(v); o.add("thrown", q); }
        o.addProperty("dark", GodScene.dark(s, k.t()));
        JsonArray props = new JsonArray(), quads = new JsonArray(), glows = new JsonArray();
        for (var p : f.props()) {
            JsonArray q = new JsonArray();
            q.add(p.mesh());
            for (float v : p.at().get(new float[16])) q.add(v);
            props.add(q);
        }
        for (float[] q : f.quads()) quads.add(list(q));
        for (float[] q : f.glows()) glows.add(list(q));
        JsonObject fx = new JsonObject();
        fx.add("quads", quads);
        fx.add("glows", glows);
        o.add("props", props);
        o.add("fx", fx);
    }

    private static Vec3 world(GeoSim.Actor a, Map<String, Matrix4f> m, String bone, Story.Tick k) {
        GeoBone g = a.bone(bone);
        Vector3f v = m.get(bone).transformPosition(new Vector3f(g.getPivotX() / 16F, g.getPivotY() / 16F, g.getPivotZ() / 16F)).rotateY((180 - k.yaw()) * Mth.DEG_TO_RAD);
        return k.at().add(v.x, v.y, v.z);
    }

    // ------------------------------------------------------------------ the band, the stands, the light

    private static BandState band(BandRole r, Story.Tick k) {
        if (DeathScene.on(k.state())) return r.singer() ? DeathCues.singer(k.state(), k.t()) : DeathCues.band(r, k.state(), k.t());
        if (GuardianScene.on(k.state())) return Dead.band(r, k.state(), k.t());
        if (WakeScene.on(k.state())) return WakeScene.band(r, WakeScene.clock(k.state(), k.t())).state();
        return switch (k.state()) {
            case P2_SHOWTIME, P2_APOLOGY, P2_HYPE, P2_ROSE, P2_RESUME -> BandState.PLAY;
            case P3_RETURN -> r.singer() && k.t() < 10 ? BandState.ROBBED : BandState.SCARED;
            case P3_ASCEND -> k.t() < beat("ascend.fist", 0) && !r.singer() ? BandState.PLAY : BandState.AWED;
            case P3_SERENADE -> k.t() >= beat("serenade.last", 0) && !r.singer() ? BandState.PLAY : BandState.AWED;
            case P3_BLACKOUT, P3_VERDICT -> BandState.AWED;
            case P3_TOSS -> { int d = k.t() - beat("toss.catch", 0); yield d < 0 ? BandState.AWED : r.singer() && d < 30 ? BandState.CATCH : d < 8 ? BandState.AWED : BandState.NERVOUS; }
            case P3_TO_CAR, P3_CRUSH, P3_SHOWCAR -> BandState.NERVOUS;
            case P3_GO -> k.t() >= beat("go.go", 0) + GodScene.scramble(r) ? BandState.SCRAMBLE : k.t() < beat("go.turn", 0) + 8 + (r.singer() ? 0 : 1 + r.ordinal() * 5 % 9) ? BandState.NERVOUS : r.singer() ? BandState.QUAKE : BandState.SCARED;
            case P4_FALL, P4_RISEUP, P4_IGNIS -> r.singer() && (k.state() != P4_FALL || k.t() >= beat("p4.jaw", 164) - 8) ? BandState.AGAPE : k.state() == P4_FALL && k.t() < 4 + Math.floorMod(r.ordinal() * 7, 13) ? BandState.PLAY : BandState.SHOCKED;
            case P4_PROPHECY -> k.t() < 20 ? BandState.SHOCKED : BandState.LISTEN;
            default -> BandState.LISTEN;
        };
    }

    private static String clip(BandRole r, BandState s) {
        int i = r.ordinal();
        String floor = r.dozer() ? "" : "_floor";                 // (MariachiEntity.chair)
        return switch (s) {
            case SLEEP -> r.dozer() ? "sleep_b" : "sleep_" + "abc".charAt(i % 3) + floor;
            case STARTLE, GETUP, JACKET, JACKET_SLOW, WHACKED -> s.name().toLowerCase(Locale.ROOT) + floor;
            case HAT, SHADES, COUNT, RESLEEP, HAT_SLOW -> s.name().toLowerCase(Locale.ROOT);
            case GRAB -> "grab_" + r.animKind();
            case PLAY -> "play_" + (r.singer() ? "singer" : r.animKind());
            case SCARED -> "scared";
            case BOW -> "bow";
            case END_RUN, END_STOP, END_HOLD, END_PLAY, END_BARE, END_BOW, END_FRONT, END_TELLS -> s.name().toLowerCase(Locale.ROOT);
            case END_CRY -> "end_cry_" + "abc".charAt(i % 3);
            case ROBBED -> "robbed";
            case AWED -> "awed";
            case GIVE -> "give";
            case QUAKE -> "quake";
            case SCRAMBLE -> "scramble_" + (r.singer() ? "singer" : r.animKind());
            case AGAPE -> "agape";
            case DREAD -> "dread_" + "ab".charAt(i % 2);
            case TAKEN -> "taken_" + "ab".charAt(i % 2);
            case HYPED -> "hype_" + r.animKind();
            case CATCH -> "catch";
            case NERVOUS -> i % 2 == 0 ? "nervous_a" : "nervous_b";
            case SHOCKED -> i % 3 == 1 ? "shocked_b" : "shocked_a";
            case LISTEN -> "listen_" + "abc".charAt(i % 3);
            case GAZE, STOIC, SOLO, TIP, GATHER, HUG, PUMP -> com.groid.papon.boss.GuardianBand.clip(r, s);
            default -> "ready_" + r.animKind();
        };
    }

    /** {mood, since when}. */
    private static Object[] mood(Story.Tick k) {
        int t = k.t();
        if (DeathScene.on(k.state())) return End.mood(k.state(), t);
        if (GuardianScene.on(k.state())) return Dead.mood(k.state(), t);
        if (WakeScene.on(k.state())) {
            float c = WakeScene.clock(k.state(), t);
            Object[] m = WakeScene.mood(c);
            return new Object[]{m[0], (int) m[1] - WakeScene.from(k.state())};
        }
        return switch (k.state()) {
            case P2_SHOWTIME -> new Object[]{CrowdMood.CHEER, 0};
            case P2_APOLOGY -> new Object[]{CrowdMood.CHEER, 1};
            case P2_HYPE -> new Object[]{CrowdMood.FIESTA, 0};
            case P2_ROSE, P2_RESUME -> new Object[]{CrowdMood.FIESTA, -200};
            case P3_RETURN -> t < beat("quiet.still", 0) ? new Object[]{CrowdMood.GASP, 2} : new Object[]{CrowdMood.HUSH, beat("quiet.still", 0)};
            case P3_SERENADE -> t < beat("serenade.last", 0) ? new Object[]{CrowdMood.LIGHTERS, 2} : new Object[]{CrowdMood.ROAR, beat("serenade.last", 0)};
            case P3_ASCEND -> t < beat("ascend.fist", 0) ? new Object[]{CrowdMood.ROAR, -44} : t < beat("ascend.word", 0) ? new Object[]{CrowdMood.HUSH, beat("ascend.fist", 0)} : new Object[]{CrowdMood.ROAR, beat("ascend.word", 0)};
            case P3_CRUSH -> t >= beat("crush.unfold", 0) && t < beat("crush.unfold", 0) + 40 ? new Object[]{CrowdMood.GASP, beat("crush.unfold", 0)} : new Object[]{CrowdMood.HUSH, -100};
            case P3_SHOWCAR -> new Object[]{CrowdMood.ROAR, 1};
            case P4_FALL -> t < 40 ? new Object[]{CrowdMood.GASP, 0} : new Object[]{CrowdMood.HUSH, 40};
            default -> new Object[]{CrowdMood.HUSH, -100};
        };
    }

    private Object crowd;
    private Method moodPose, prop, rnd, threshold;

    private Method feel, alive, face;
    private Method aura, wild, sway, ola, out, theirs;
    /** Which seat each fan of a picture is, or null: the forty of them, by the seats' dice. */
    private JsonArray fanOf;

    private JsonArray fans(Story.Tick k, Seen s, int time) throws Exception {
        if (crowd == null) {
            crowd = Cast.bare(ColiseumCrowdRenderer.class);
            for (Method m : ColiseumCrowdRenderer.class.getDeclaredMethods()) {
                m.setAccessible(true);
                switch (m.getName()) {
                    case "moodPose" -> moodPose = m;
                    case "prop" -> prop = m;
                    case "rnd" -> rnd = m;
                    case "threshold" -> threshold = m;
                    case "out" -> out = m;
                    default -> {}
                }
            }
        }
        Object[] mood = mood(k);
        Class<?> pc = moodPose.getParameterTypes()[0];
        var make = pc.getDeclaredConstructor();
        make.setAccessible(true);
        JsonArray fans = new JsonArray();
        // forty of them for everybody; while he conducts them each fan in the picture is his own (client/AuraCrowd)
        boolean farm = AuraScene.on(k.state()), end = DeathScene.on(k.state()), each = farm || end || GodScene.wild(k.state(), k.t()) > 0 || GodScene.sway(k.state(), k.t()) > 0 || GuardianScene.on(k.state()) && GuardianScene.dread(k.state(), k.t()) > 0;
        fanOf = each ? new JsonArray() : null;
        List<Coliseum.Seat> seats = end ? Coliseum.seats(12345, (int) GuardianScene.A, (int) GuardianScene.B) : Coliseum.seats(12345, Coliseum.A, Coliseum.B);
        int[] row = AuraScene.row(seats);
        Vec3 look = s == null ? Vec3.ZERO : s.aim.subtract(s.eye).normalize();
        double cone = s == null ? 1 : Math.cos(Math.atan(Math.tan(Math.toRadians(s.fov / 2)) * 2.08));
        for (int i = 0; i < (each ? seats.size() : 40); i++) {
            Coliseum.Seat seat = seats.get(i);
            if (each && s != null) {
                Vec3 d = new Vec3(seat.x(), seat.y() + 0.7, seat.z()).subtract(s.eye);
                // (the first sixty always, in the picture or not: the far ones are drawn by them, and stands were empty)
                if (!(end && i < 60) && d.length() > 3 && d.normalize().dot(look) < cone - 0.03) continue;
                if (end && d.length() > 34 && i >= 60) continue;                // (the far ones share the first sixty's: tools/fight_draw.py)
            }
            int seed = each ? seat.seed() : i * 7919 + 13, place = -1;
            Object p = make.newInstance();
            Cast.set(ColiseumCrowdRenderer.class, crowd, "lightersNow", lighters(k));
            float own = end ? time - DeathScene.lag(new Vec3(seat.x(), seat.y(), seat.z()), k.state(), k.t()) : time;
            moodPose.invoke(crowd, p, mood[0], seed, own, own / 9.4 + i * 0.0015, (float) (i * Math.PI / 20), (float) (k.t() - (int) mood[1]));
            if (each) {
                for (int j = 0; j < row.length; j++) if (row[j] == i) place = j;
                if (farm && aura == null) (aura = Class.forName("com.groid.papon.client.AuraCrowd").getDeclaredMethod("pose", pc, int.class, float.class, float.class, int.class, int.class, float.class)).setAccessible(true);
                if (farm) aura.invoke(null, p, seed, seat.x(), seat.z(), place, row.length, AuraScene.clock(k.state(), k.t()));
                fanOf.add(i);
            }
            if (GodScene.on(k.state())) {
                if (wild == null) (wild = Class.forName("com.groid.papon.client.AuraCrowd").getDeclaredMethod("wild", pc, int.class, float.class, float.class, float.class)).setAccessible(true);
                wild.invoke(null, p, seed, (float) time, GodScene.wild(k.state(), k.t()), 0.4F);
                if (sway == null) (sway = Class.forName("com.groid.papon.client.AuraCrowd").getDeclaredMethod("sway", pc, int.class, float.class, float.class)).setAccessible(true);
                sway.invoke(null, p, seed, (float) time, GodScene.sway(k.state(), k.t()));
                if (ola == null) (ola = Class.forName("com.groid.papon.client.AuraCrowd").getDeclaredMethod("ola", pc, float.class, float.class, float.class)).setAccessible(true);
                float crest = GodScene.crest(k.state(), k.t());
                if (!Float.isNaN(crest)) ola.invoke(null, p, seat.x(), seat.z(), crest);
            }
            if (GuardianScene.on(k.state())) {
                if (theirs == null) (theirs = Class.forName("com.groid.papon.client.AuraCrowd").getDeclaredMethod("guardian", pc, int.class, float.class, com.groid.papon.boss.BossState.class, float.class)).setAccessible(true);
                theirs.invoke(null, p, seed, (float) time, k.state(), (float) k.t());
            }
            if (feel == null) {
                Class<?> f = com.groid.papon.client.FanFace.class;
                (feel = f.getDeclaredMethod("feel", pc, int.class, float.class, int.class, float.class, float.class)).setAccessible(true);
                (alive = f.getDeclaredMethod("alive", pc, int.class, float.class)).setAccessible(true);
                (face = f.getDeclaredMethod("bones", pc)).setAccessible(true);
            }
            if (end) {
                float[] h = DeathScene.house(seed, new Vec3(seat.x(), seat.y(), seat.z()), k.state(), k.t());
                float ct = DeathScene.clock(new Vec3(seat.x(), seat.y(), seat.z()), k.state(), k.t());
                feel.invoke(null, p, seed, ct, (int) h[0], 1F, h[3]);
                feel.invoke(null, p, seed, ct, (int) h[1], h[2], h[3]);
            } else alive.invoke(null, p, seed, (float) time);
            float bare = DeathScene.bare(seed, k.state(), k.t());
            if (bare > 0) p = End.bare(pc, p, make, seed, DeathScene.clock(k.state(), k.t()), bare);
            JsonArray q = new JsonArray();
            for (String n : new String[]{"rootY", "yaw", "torsoX", "torsoZ", "bodyS", "armRX", "armRY", "armRZ", "armLX", "armLY", "armLZ", "leg", "brow", "mouth"}) {
                float v = (float) Cast.get(pc, p, n);
                if (n.equals("armRZ") || n.equals("armLZ")) v = (float) out.invoke(null, (float) Cast.get(pc, p, n.replace('Z', 'X')), v);
                q.add(Math.round(v * 100) / 100F);
            }
            q.add(place == 0 ? 0 : (int) (r(seed, 10) * 5));
            q.add(place == 0 ? 0 : (int) prop.invoke(null, seed));
            q.add(place == 0 || r(seed, 12) > 0.33F ? 0 : 1);
            q.add((int) (r(seed, 8) * 6) % 6);
            q.add(0.78F + r(seed, 7) * 0.16F);
            q.add(r(seed, 13) < lighters(k) ? 1 : 0);
            q.add((float) threshold.invoke(null, seed));
            q.add((float) Cast.get(pc, p, "lean"));
            q.add(place == 0 ? 1 : 0);
            q.add((float) Cast.get(pc, p, "slide"));
            for (String n : new String[]{"R", "L"}) q.add((float) Cast.get(pc, p, "reach" + n));
            q.add(bare);
            for (float v : (float[]) face.invoke(null, p)) q.add(Math.round(v * 1000) / 1000F);
            fans.add(q);
        }
        return fans;
    }

    private float r(int seed, int k) throws Exception { return (float) rnd.invoke(null, seed, k); }

    /** The share of them with a lighter up (godScene). */
    private static float lighters(Story.Tick k) {
        return k.state() == P3_SERENADE ? Mth.clamp((k.t() - 30) / 170F, 0, 1) : k.state() == P3_ASCEND || k.state() == P3_VERDICT || k.state() == P3_TOSS ? 1 : k.state() == P3_TO_CAR || k.state() == P3_CRUSH || k.state() == P3_SHOWCAR || k.state() == P3_GO ? 0.4F : 0;
    }

    private boolean duskOut;

    /** The sky the fight is under (boss/Dusk), once. */
    private void dusk() {
        if (duskOut) return;
        duskOut = true;
        JsonArray a = new JsonArray();
        for (float[] q : com.groid.papon.boss.Dusk.sky()) a.add(list(q));
        JsonObject o = new JsonObject();
        o.add("sky", a);
        o.add("light", list(com.groid.papon.boss.Dusk.NOON));
        JsonArray b = new JsonArray();
        for (float[] q : com.groid.papon.boss.Dusk.stars()) b.add(list(q));
        o.add("stars", b);
        o.add("moonlight", list(com.groid.papon.boss.Dusk.MOON_NOON));
        o.add("deep", list(com.groid.papon.boss.Dusk.deep()));
        try { java.nio.file.Files.writeString(java.nio.file.Path.of("build/fight/dusk.json"), o.toString()); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static float night(Story.Tick k) {
        if (k.state() == P6_OPEN) return com.groid.papon.boss.ShopScene.NIGHT;
        if (GodScene.on(k.state())) return GodScene.night(k.state(), k.t());
        if (TaleScene.on(k.state())) return TaleScene.night(k.state(), k.t());
        if (DeathScene.on(k.state())) return DeathScene.night(k.state(), k.t());
        if (GuardianScene.on(k.state())) return GuardianScene.night(k.state(), k.t());
        return k.state().phaseFour() ? 0.92F : 0;
    }

    private static float fog(Story.Tick k) {
        return TaleScene.on(k.state()) ? TaleScene.fog(k.state(), k.t()) : GuardianScene.on(k.state()) ? GuardianScene.fog(k.state(), k.t()) : 0;
    }

    // ------------------------------------------------------------------ writing it down

    static JsonArray v(Vec3 p) {
        JsonArray a = new JsonArray();
        for (double d : new double[]{p.x, p.y, p.z}) a.add(Math.round(d * 1e4) / 1e4);
        return a;
    }

    private static JsonArray body(Vec3 at, float yaw, float h, int role) {
        JsonArray a = v(at);
        a.add(yaw);
        a.add(h);
        a.add(role);
        return a;
    }

    private void stand(Story.Tick k, int time) throws Exception {
        Cast.Boss b = Cast.boss;
        if (GuardianScene.on(k.state()) || DeathScene.on(k.state())) Dead.bowl(k.state(), k.t());
        if (DeathScene.on(k.state())) End.band(k.state(), k.t());
        b.state = k.state();
        b.t = k.t();
        b.form = k.form();
        b.prop = prop(k.state(), k.t());
        b.arena = !truck && !shop && !field;
        b.centre = Vec3.ZERO;
        b.throne = new Vec3(0, Coliseum.rowHeight(3) + 2, -Math.round(Coliseum.B + 2 + 3.5));
        b.tickCount = time;
        float s = k.form() >= 3 ? 1.35F : truck || shop || field && k.form() < 2 ? 1 : 1.15F;
        Cast.put(b, k.at(), k.yaw(), 1.35F * s, 2.4F * s);
        b.yBodyRot = b.yBodyRotO = b.yHeadRot = k.yaw();
        b.line = null;
        little.line = null;
        for (Story.Said l : story.said) if (l.at() <= time && time < l.at() + l.ticks()) {
            if (l.who().equals("singer") || l.who().equals("band")) continue;
            if (l.who().equals("him")) {
                b.line = VoiceLines.line(l.line());
                b.said = (time - l.at()) / 20.0;
            } else {
                little.line = VoiceLines.line(l.line());
                little.said = (time - l.at()) / 20.0;
            }
        }
        if (Story.road(k.state())) {
            Cast.set(Cinematic.class, null, "subject", b);
            Cast.set(Cinematic.class, null, "active", true);
        }
        Vec3 mark = DeathScene.on(k.state()) && DeathScene.you(k.state(), k.t()) != null ? DeathScene.you(k.state(), k.t()).at() : story.you(k.state()), d = k.at().subtract(mark);
        Cast.put(Cast.you, mark, (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, 0.6F, 1.8F);
        Cast.world.all.removeIf(e -> e == Cast.ignis);         // (entities are equal by id, and all of these are 0)
        if (k.head() != null) {
            Cast.put(Cast.ignis, k.head(), 0, 0.5F, 0.5F);
            Cast.world.all.add(Cast.ignis);
        }
    }

    /** The serpents' corners, frame by frame. */
    private java.io.OutputStream geoOut;
    private final long[] geoAt = {0};

    private int write(String want) throws Exception {
        try (java.io.Reader r = new InputStreamReader(GeoSim.resource("assets/papon/animations/entity/papon_boss.animation.json"), StandardCharsets.UTF_8)) {
            bossClips = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("animations");
        }
        // twice through: the first finds the shots, the second is drawn (everything eases from tick to tick: it is all played, always)
        List<Seen> seen = new ArrayList<>();
        for (int i = 0; i < story.ticks.size(); i++) {
            Story.Tick k = story.ticks.get(i);
            stand(k, i);
            if (i > 0 && seen.get(i - 1) != null) Cast.look(seen.get(i - 1).eye);
            pose(k, i);
            seen.add(film());
            panels.add((int) Cast.get(Cinematic.class, null, "truckShot"));
        }
        report(seen);
        TreeSet<Integer> picks = new TreeSet<>();
        Map<Integer, Integer> of = new HashMap<>();
        for (int a = 0; a < seen.size(); ) {
            int z = a;
            while (z < seen.size() && seen.get(z) != null && seen.get(a) != null && seen.get(z).shot == seen.get(a).shot) z++;
            if (z == a) { a++; continue; }
            for (int j = 0; j < AT.length; j++) {
                int t = a + Math.min(z - a - 1, (int) ((z - a) * AT[j]));
                if (wanted(want, story.ticks.get(t))) of.putIfAbsent(t, j);
            }
            a = z;
        }
        if (want.contains("@")) {
            of.clear();
            for (int t = 0; t < seen.size(); t++) if (seen.get(t) != null && wanted(want, story.ticks.get(t))) of.put(t, 0);
        }
        picks.addAll(of.keySet());
        him.clear();
        forms.clear();
        playing.clear();
        geoOut = new java.io.BufferedOutputStream(Files.newOutputStream(DIR.resolve(scene + "_geo.bin")), 1 << 20);
        BandRole[] roles = BandRole.values();
        GeoSim.Actor[] players = new GeoSim.Actor[roles.length];
        JsonArray frames = new JsonArray();
        JsonArray[] asked = new JsonArray[13];
        for (int j = 0; j < asked.length; j++) asked[j] = new JsonArray();
        try (PoseTrack track = new PoseTrack(DIR, scene)) {
            for (String r : new String[]{"papon_boss", "papon_ascended", "papon_muertos"}) track.actor("him " + r, r, actor(him, r, "papon_boss", 3));
            GeoSim.Actor small = new GeoSim.Actor("assets/papon/geo/entity/wandering_papon.geo.json", clips("wandering_papon"), "animation.wandering_papon.", 5);
            if (truck || shop) track.actor("small", "wandering_papon", small);
            for (int i = 0; i < roles.length; i++) track.actor("band " + i, "mariachi", players[i] = new GeoSim.Actor("assets/papon/geo/entity/mariachi.geo.json", clips("mariachi"), "animation.mariachi.", 4));
            GeoSim.Actor[] girls = new GeoSim.Actor[GuardianScene.DANCERS.length];
            boolean last = scene.equals("guardian");
            for (int i = 0; last && i < girls.length; i++) track.actor("girl " + i, "salsa_dancer", girls[i] = new GeoSim.Actor("assets/papon/geo/entity/salsa_dancer.geo.json", clips("salsa_dancer"), "animation.salsa_dancer.", 4));
            for (int i = 0; i < story.ticks.size(); i++) {
                Story.Tick k = story.ticks.get(i);
                Seen s = seen.get(i);
                stand(k, i);
                if (s != null) Cast.look(s.eye);
                GeoSim.Actor a = pose(k, i);
                if (truck || shop) {
                    ask("small", small, shop ? "shop" : k.state() == TRUCK ? "truck" : "nervous", i - k.t());
                    small.custom(m -> {
                        rig = small.getAnimationProcessor();
                        littleModel.setCustomAnimations(little, 778, new AnimationState(little, 0, 0, 0, false));
                    });
                    small.pose(i);
                    if (truck) remember(k, s, panels.get(i), a, small);
                }
                if (scene.equals("apology")) {
                    Map<String, Matrix4f> m = a.matrices();
                    bowl.add(new AuraCritic.At(s.eye, s.aim, s.fov, s.roll, panels.get(i), spot(a, m, "eye_r", 1.75F, k.at(), k.yaw()).lerp(spot(a, m, "eye_l", 1.75F, k.at(), k.yaw()), 0.5), k.at(), k.yaw(), signature(a)));
                }
                if (Scenes.BY_NAME.containsKey(scene)) filmed.add(remember(k, s, panels.get(i), a));
                if (scene.equals("apology")) song(i);
                else if (scene.equals("god") || scene.equals("guardian")) song(story, i);
                else Cast.set(com.groid.papon.client.SongPlayer.class, null, "active", false);
                for (int j = 0; j < roles.length; j++) {
                    {
                        Cast.Mariachi who = Cast.band.get(j);
                        who.line = "";
                        for (Story.Said q : story.said) if (wake && q.at() <= i && i < q.at() + q.ticks() && !q.who().equals("him")) for (Object[] l : WakeScene.SAID) if (l[2].equals(q.line()) && l[3] == roles[j]) {
                            who.line = q.line();
                            who.said = i - q.at();
                        }
                        if (scene.equals("guardian")) for (com.groid.papon.boss.GuardianBand.Said q : com.groid.papon.boss.GuardianBand.SAID) {
                            int at = GuardianScene.at(q.beat()) + q.after();
                            if (q.who() != roles[j] || q.in() != k.state() || k.t() < at || k.t() >= at + q.ticks()) continue;
                            who.line = q.line();
                            who.said = k.t() - at;
                        }
                        if (scene.equals("guardian") && k.state() == BossState.P4_SOULS) for (GuardianScene.Cry q : GuardianScene.CRIES) if (q.who() == j && k.t() >= GuardianScene.at("band") + q.at()) {
                            who.line = q.line();
                            who.said = (int) (k.t() - GuardianScene.at("band") - q.at());
                        }
                        if (scene.equals("death") && j == 0) for (DeathCues.Said q : DeathCues.HIS) {
                            int d = k.t() - DeathScene.at(q.beat());
                            if (q.in() != k.state() || d < 0 || d >= 240) continue;       // (the last of them he has begun: his mouth stops where the line does)
                            who.line = q.line();
                            who.said = d;
                        }
                        GeoSim.Actor player = players[j];
                        who.state = band(roles[j], k);
                        who.look = scene.equals("guardian") && com.groid.papon.boss.GuardianBand.on(k.state()) ? com.groid.papon.boss.GuardianBand.glance(roles[j], k.state(), k.t())
                                : com.groid.papon.boss.GuardianBand.glance(k.at().add(0, 2.2, 0).subtract(who.position().add(0, 1.6, 0)), yawOf(who, k, wake));
                        for (Story.Said q : story.said) if ((q.line().equals("p3_wings") && roles[j] == BandRole.TRUMPET_1 || q.line().equals("p4_hype_look") && roles[j] == BandRole.VIOLIN_1) && q.at() <= i && i < q.at() + q.ticks()) { who.line = q.line(); who.said = i - q.at(); }
                        who.robbed = scene.equals("god") && j == 0 && (k.state().ordinal() < P3_TOSS.ordinal() && k.state() != P3_GO || k.state() == P3_TOSS && k.t() < beat("toss.catch", 0) || k.state() == P3_ASCEND);
                        who.tickCount = i;
                        player.custom(m -> {
                            rig = player.getAnimationProcessor();
                            bandModel.setCustomAnimations(who, 900 + who.role.ordinal(), new AnimationState(who, 0, 0, 0, false));
                        });
                    }
                    float own = scene.equals("death") ? i - DeathScene.lag(Cast.band.get(j).position(), k.state(), k.t()) : i;
                    com.groid.papon.boss.GuardianBand.Act act = scene.equals("guardian") && com.groid.papon.boss.GuardianBand.on(k.state()) ? com.groid.papon.boss.GuardianBand.act(roles[j], k.state(), k.t()) : null;
                    ask("band " + j, players[j], clip(roles[j], band(roles[j], k)), act != null && act.from() > 0 ? i - k.t() + act.from() : wake ? WakeScene.band(roles[j], WakeScene.clock(k.state(), k.t())).since() : own);
                    players[j].pose(own);
                    asked[j].add(clip(roles[j], band(roles[j], k)));
                }
                boolean up = last && Dead.girls(k.state(), k.t());
                for (int j = 0; up && j < girls.length; j++) if (Dead.up(j, k.state(), k.t())) {
                    ask("girl " + j, girls[j], Dead.dances(j, k.state(), k.t()), i);
                    girls[j].pose(i);
                }
                if (!picks.contains(i)) continue;
                track.frame(i);
                for (int j = 0; up && j < girls.length; j++) if (Dead.up(j, k.state(), k.t())) track.pose("girl " + j, girls[j]);
                String rigName = rig(k);
                track.pose("him " + rigName, a);
                if (truck || shop) track.pose("small", small);
                for (int j = 0; j < roles.length; j++) track.pose("band " + j, players[j]);
                frames.add(frame(k, s, i, of.get(i), rigName, seen));
            }
        }
        if (truck) TruckCritic.judge(story, film);
        if (scene.equals("apology")) AuraCritic.judge(story, bowl);
        SceneCritic.Spec spec = Scenes.BY_NAME.get(scene);
        if (spec != null) SceneCritic.judge(spec, story, filmed);
        geoOut.close();
        JsonObject out = new JsonObject();
        out.addProperty("scene", scene);
        out.add("frames", frames);
        JsonArray l = new JsonArray();
        for (Coliseum.Seat x : truck || shop || field ? List.<Coliseum.Seat>of() : Coliseum.seats(12345, Coliseum.A, Coliseum.B)) for (float y : new float[]{x.x(), x.y(), x.z(), x.yaw(), x.seed()}) l.add(y);
        out.add("seats", l);
        if (scene.equals("guardian") || scene.equals("death")) {
            JsonArray d = new JsonArray();
            for (Coliseum.Seat x : Coliseum.seats(12345, (int) GuardianScene.A, (int) GuardianScene.B)) for (float y : new float[]{x.x(), x.y(), x.z(), x.yaw(), x.seed()}) d.add(y);
            out.add("seatsDead", d);
            if (scene.equals("death")) out.add("ruin", End.ruin());
        }
        // for the clip's sound (tools/fight_sound.py): the camera at every tick, the lines, the scene's sounds
        JsonArray cam = new JsonArray(), cues = new JsonArray();
        for (Seen s : seen) {
            JsonObject c = new JsonObject();
            if (s != null) { c.add("eye", v(s.eye)); c.add("aim", v(s.aim)); }
            cam.add(c);
        }
        for (Story.Said q : story.said) if (q.who().equals("singer") || q.who().equals("band")) {
            JsonObject said = cue(q.at(), "papon:voice.band." + q.line(), seen.get(q.at()).eye.lerp(seen.get(q.at()).aim, 0.5), 0.8F, 1);
            if (com.groid.papon.boss.GuardianBand.heard(story.ticks.get(q.at()).state()) && !q.line().equals("count")) said.addProperty("front", true);
            if (said.has("front") && com.groid.papon.boss.GuardianBand.yields(story.ticks.get(q.at()).state())) said.addProperty("yields", true);
            cues.add(said);
        }
        else cues.add(cue(q.at(), "papon:voice.boss2." + q.line(), q.who().equals("him") ? wake ? story.ticks.get(q.at()).at().add(0, 2, 0) : shop ? new Vec3(0, 2.6, -1.6) : !truck ? new Vec3(0, 2, 0.4) : q.at() >= story.start(CHUG) ? new Vec3(1.2, 1.7, 5.3) : new Vec3(0, 2.6, -1.6) : new Vec3(0, 1, 0.9), 2.5F, 1));
        if (truck) {
            for (com.groid.papon.boss.TruckCues.Cue q : com.groid.papon.boss.TruckCues.CUES) cues.add(cue(q.at(), q.sound(), new Vec3(q.x(), q.y(), q.z()), q.volume(), q.pitch()));
            for (com.groid.papon.boss.TruckCues.Cue q : com.groid.papon.boss.TequilaCues.CUES) cues.add(cue(story.start(CHUG) + q.at(), q.sound(), new Vec3(q.x(), q.y(), q.z()), q.volume(), q.pitch()));
            // (PaponBossEntity.tickWeak)
            cues.add(cue(story.start(WEAK) + com.groid.papon.boss.PaponBossEntity.WEAK_PULSE, "minecraft:block.beacon.deactivate", new Vec3(1.2, 1.4, 5.2), 3, 0.7F));
        }
        if (scene.equals("apology")) {
            for (JsonObject q : AuraCritic.sounds(story)) cues.add(q);
            out.add("beds", AuraCritic.beds(story));
        }
        if (wake || scene.equals("guardian")) out.add("beds", AuraCritic.beds(story));
        if (spec != null) for (JsonObject q : SceneCritic.sounds(spec, story)) cues.add(q);
        if (scene.equals("god")) {
            com.groid.papon.boss.Song ps = com.groid.papon.boss.Song.get(com.groid.papon.boss.Song.PARA_SIEMPRE);
            for (String id : new String[]{"serenade", "pickup", "verse1"}) {
                JsonObject q = SceneCritic.flat(story.start(P3_SERENADE) + beat("serenade.start", 4) + (int) Math.round(ps.byId(id).start() * 20), "papon:music.para_siempre." + id, 1);
                q.addProperty("music", ps.byId(id).length());
                q.addProperty("pre", ps.byId(id).pre());
                if (id.equals("verse1")) q.addProperty("until", story.start(P3_ASCEND) + beat("ascend.fist", 0));
                cues.add(q);
            }
            out.add("beds", AuraCritic.beds(story));
        }
        if (scene.equals("guardian")) {
            // (VoiceDuck.music, tick by tick)
            com.google.gson.JsonArray under = new com.google.gson.JsonArray();
            for (int i = 0; i < story.ticks.size(); i++) {
                final int now = i;
                under.add(GuardianScene.song(story.ticks.get(i).state(), story.ticks.get(i).t(), story.said.stream().anyMatch(q -> q.who().equals("him") && now >= q.at() - 2 && now <= q.at() + q.ticks() + 6)));
            }
            out.add("song", under);
            int song = story.start(P4_HONOR) + GuardianScene.at("song"), sung = story.start(P4_GOODTIME) + GuardianScene.at("go");
            for (Object[] q : new Object[][]{{song, "intro"}, {song + 228, "intro"}, {song + 455, "intro"}, {sung, "verse1"}}) cues.add(SceneCritic.flat((int) q[0], "papon:music.persona_ideal." + q[1], 0.8F));
        }
        if (scene.equals("death")) cues.add(SceneCritic.flat(story.start(P5_FAREWELL) + DeathScene.at("song"), "papon:music.amor_eterno.a", 1));
        out.add("camera", cam);
        out.add("cues", cues);
        // (straight to the file: a long scene's is more than a string holds)
        try (var w = Files.newBufferedWriter(DIR.resolve(scene + ".json"))) { new com.google.gson.Gson().toJson(out, w); }
        JsonArray acts = new JsonArray();
        for (JsonArray a : asked) acts.add(a);
        Files.writeString(DIR.resolve(scene + "_band.json"), acts.toString());                  // (what each of the band is in, tick by tick: tools/band_body.py)
        return frames.size();
    }

    static JsonObject cue(int at, String sound, Vec3 pos, float volume, float pitch) {
        JsonObject o = new JsonObject();
        o.addProperty("at", at);
        o.addProperty("sound", sound);
        o.add("pos", v(pos));
        o.addProperty("volume", volume);
        o.addProperty("pitch", pitch);
        return o;
    }

    private static boolean wanted(String want, Story.Tick k) {
        if (want.isEmpty()) return true;
        for (String w : want.split(",")) {
            String[] p = w.split("@");
            if (!p[0].isEmpty() && !p[0].equals(k.state().name())) continue;
            if (p.length == 1) return true;
            String[] q = p[1].split("/"), r = q[0].split("-");
            int a = Integer.parseInt(r[0]), b = Integer.parseInt(r[r.length - 1]);
            if (k.t() >= a && k.t() <= b && (k.t() - a) % (q.length > 1 ? Integer.parseInt(q[1]) : 1) == 0) return true;
        }
        return false;
    }

    /** client/AuraFx, what is in the picture of it, as floats (there are thousands): {where, how many of the paper, the light, the glows, the flames (the farthest first)}. */
    private void bulk(JsonObject o, com.groid.papon.client.AuraFx.Frame f, Seen s) throws IOException {
        Vec3 look = s.aim.subtract(s.eye).normalize();
        double cone = Math.cos(Math.min(1.5, Math.atan(Math.tan(Math.toRadians(s.fov / 2)) * 2.08) + 0.05));
        long at = geoAt[0];
        JsonArray n = new JsonArray();
        n.add(at);
        for (List<float[]> l : List.of(f.paper(), f.quads(), f.glows(), com.groid.papon.client.AuraFx.sorted(f.flames(), s.eye))) {
            int got = 0;
            boolean light = l == f.quads() || l == f.glows();
            java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(l.size() * 72).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (float[] q : l) {
                Vec3 d = new Vec3(q[0], q[1], q[2]).subtract(s.eye);
                if (!light && (d.length() < 0.3 || d.normalize().dot(look) < cone)) continue;
                for (float v : q) b.putFloat(v);
                got++;
            }
            geoOut.write(b.array(), 0, b.position());
            geoAt[0] += b.position();
            n.add(got);
        }
        o.add("bulk", n);
    }

    /** The song at tick {@code i}, as client/SongPlayer has it: the band's lips and hands are its own (client/MariachiModel). */
    private void song(int i) {
        Class<?> c = com.groid.papon.client.SongPlayer.class;
        com.groid.papon.boss.Song song = com.groid.papon.boss.Song.get();
        Cast.world.time = i;
        com.groid.papon.boss.Song.Part on = song.opening().get(0);
        for (com.groid.papon.boss.Song.Part p : song.opening()) if (p.at() - p.segment().pre() * 20 <= i) on = p;
        Cast.set(c, null, "current", on.segment());
        Cast.set(c, null, "currentAt", on.at());
        Cast.set(c, null, "again", on.at() > 1 && on.segment().id().equals("intro"));
        Cast.set(c, null, "song", song);
        Cast.set(c, null, "active", true);
    }

    /** ...and his own two songs (scenes 4 and 6), a part after the other as the clip's sound has them. */
    private void song(Story story, int i) {
        Class<?> c = com.groid.papon.client.SongPlayer.class;
        boolean god = scene.equals("god");
        com.groid.papon.boss.Song song = com.groid.papon.boss.Song.get(god ? com.groid.papon.boss.Song.PARA_SIEMPRE : com.groid.papon.boss.Song.PERSONA_IDEAL);
        List<Object[]> parts = new ArrayList<>();
        if (god) for (String id : new String[]{"serenade", "pickup", "verse1"}) parts.add(new Object[]{story.start(P3_SERENADE) + beat("serenade.start", 4) + (int) Math.round(song.byId(id).start() * 20), id});
        else {
            int at = story.start(P4_HONOR) + GuardianScene.at("song");
            for (Object[] q : new Object[][]{{at, "intro"}, {at + 228, "intro"}, {at + 455, "intro"}, {story.start(P4_GOODTIME) + GuardianScene.at("go"), "verse1"}}) parts.add(q);
        }
        Cast.world.time = i;
        Object[] on = null;
        for (Object[] q : parts) if ((int) q[0] <= i) on = q;
        boolean plays = on != null && !(god && i >= story.start(P3_ASCEND) + beat("ascend.fist", 0));
        if (plays) {
            Cast.set(c, null, "current", song.byId((String) on[1]));
            Cast.set(c, null, "currentAt", (long) (int) on[0]);
            Cast.set(c, null, "again", false);
            Cast.set(c, null, "song", song);
        }
        Cast.set(c, null, "active", plays);
    }

    /** Which way one of the band is turned (as in {@link #frame}). */
    private float yawOf(Cast.Mariachi m, Story.Tick k, boolean wake) {
        if (DeathScene.on(k.state())) return End.turned(m, k.state(), k.t());
        if (GuardianScene.on(k.state())) return Dead.turned(m.role.ordinal(), k.state(), k.t());
        if (!wake) return m.home;
        Vec3 d = WakeScene.GORDO.subtract(m.position());
        float to = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        return m.home + Mth.wrapDegrees(to - m.home) * WakeScene.stare(m.role, WakeScene.clock(k.state(), k.t()));
    }

    private JsonObject frame(Story.Tick k, Seen s, int time, int i, String rigName, List<Seen> seen) throws Exception {
        JsonObject o = new JsonObject();
        int a = time, z = time;
        while (a > 0 && seen.get(a - 1) != null && seen.get(a - 1).shot == s.shot) a--;
        while (z + 1 < seen.size() && seen.get(z + 1) != null && seen.get(z + 1).shot == s.shot) z++;
        o.addProperty("time", time);
        o.addProperty("key", k.state().name());
        o.addProperty("tick", k.t());
        o.addProperty("take", "shot" + s.shot);
        o.addProperty("i", i);
        o.addProperty("from", story.ticks.get(a).t());
        o.addProperty("to", story.ticks.get(z).t());
        o.addProperty("size", "");
        o.add("show", new JsonArray());
        o.add("eye", v(s.eye));
        o.add("aim", v(s.aim));
        o.addProperty("fov", s.fov);
        o.addProperty("roll", s.roll);
        for (String n : new String[]{"focus", "bokeh", "tint", "tintColor", "dim", "lit", "clear"}) o.addProperty(n, 0);
        o.addProperty("vignette", s.vignette);
        o.addProperty("vignetteColor", 0x8A0A0A);
        o.addProperty("blur", s.blur);
        o.addProperty("flash", s.flash);
        o.addProperty("pov", s.pov);
        o.addProperty("rig", rigName);
        o.addProperty("form", k.form());
        o.add("him", body(k.at(), k.yaw(), Cast.boss.getBbHeight(), -1));
        o.add("face", v(BossRenderer.facePos(Cast.boss)));
        o.addProperty("seen", s.you == null && s.pov);
        if (s.you != null) o.add("yourself", End.you(s.you));
        o.add("you", body(story.you(k.state()), Cast.you.getYRot(), 1.8F, -1));
        JsonArray l = new JsonArray();
        boolean guardian = GuardianScene.on(k.state()), end = DeathScene.on(k.state());
        if (wake) for (Cast.Mariachi m : Cast.band) {
            // (MariachiEntity.turnTo)
            l.add(body(m.position(), yawOf(m, k, true), 1.9F, m.role.ordinal()));
        }
        else if (!truck && !shop && !field) for (Cast.Mariachi m : Cast.band) l.add(body(m.position(), end ? End.turned(m, k.state(), k.t()) : guardian ? Dead.turned(m.role.ordinal(), k.state(), k.t()) : m.home, 1.9F, m.role.ordinal()));
        o.add("band", l);
        JsonArray small = new JsonArray();
        int panel = panels.get(time);
        if (truck && (panel <= 2 || panel == 17 || panel == 18 || panel >= 5 && panel <= 7 || panel == 12 || panel == 16 || panel == 22 || panel == 23 || panel >= 29)) small.add(body(smallAt(k), k.state() == TRUCK ? 180 : ASIDE, 1.7F, -1));
        if (guardian && Dead.girls(k.state(), k.t())) for (int j = 0; j < GuardianScene.DANCERS.length; j++) {
            Vec3 g = Dead.girl(j, k.state(), k.t());
            small.add(body(Dead.up(j, k.state(), k.t()) ? g : new Vec3(g.x, -60, g.z), Dead.faces(j, k.state(), k.t()), 3, j == GuardianScene.HER ? 0 : j + 1));
        }
        o.add("dancers", small);
        if (shop) shop(o, k, small, panel);
        if (truck) {
            // Cinematic.inTruckShot
            o.addProperty("seen", panel == 1 || panel == 6 || panel == 7 || panel == 12 || panel == 16 || panel == 22 || panel == 23 || panel == 29 || panel == 30);
            o.addProperty("gone", panel == 12 || panel == 29);
            if (Story.road(k.state())) {
                float[] h = k.state() == CHUG ? Cinematic.tequilaHead(k.t()) : new float[]{0, 0};
                JsonArray t = new JsonArray();
                t.add(h[0]);
                t.add(h[1]);
                o.add("head", t);
                JsonArray w = new JsonArray();
                Cast.set(Cinematic.class, null, "truckShot", panel);
                Method m = method("doubles", float.class);
                for (Vec3 d : (Vec3[]) call(m, 0F)) w.add(v(d));
                o.add("doubles", w);
            }
        }
        if (k.head() != null) {
            o.add("ignis", v(k.head()));
            o.addProperty("ignisLies", Mth.clamp(k.head().y / 1.5, 0, 1));
            o.addProperty("ignisYaw", TaleScene.yaw(P4_IGNIS, beat("p4.throw", 349)));          // (as it was thrown: it does not turn with him)
        }
        else if (Cast.boss.prop == 4) {
            o.add("ignis", v(BossRenderer.ignisHeadPos(Cast.boss)));
            o.addProperty("ignisTurn", TaleScene.toss(k.state(), k.t())[1]);
        }
        o.add("moon", v(Cast.boss.moonPos()));
        o.addProperty("robbed", false);
        o.addProperty("night", night(k));
        if (guardian && GuardianScene.lit(k.state())) o.addProperty("lamps", true);
        o.addProperty("dusk", com.groid.papon.boss.Dusk.at(k.state(), k.t(), false));
        o.addProperty("dark", com.groid.papon.boss.Dusk.dark(k.state(), k.t(), false));
        dusk();
        o.addProperty("fog", fog(k));
        o.addProperty("moonlit", k.state() == P4_BRETHREN ? 2 : k.state() != P4_THRONE || k.t() < beat("p4.moon", 400) ? 0 : k.t() < beat("p4.moonlit", 560) ? 1 : 2);
        // (client/NightLight, client/MuertosSky: his fires out as the moon comes up; it lights the bowl cold; bone until he asks them for their strength, and painted after)
        o.addProperty("fires", 1 - TaleScene.moonrise(k.state(), k.t()));
        o.addProperty("cold", k.state() == P4_BRETHREN ? 1 : k.state() == P4_THRONE ? Mth.clamp((k.t() - beat("p4.moonlit", 560)) / 30F, 0, 1) : 0);
        o.addProperty("bone", k.state() == P4_THRONE || k.state() == P4_BRETHREN && k.t() < GuardianScene.at("turn"));
        o.addProperty("spot", false);
        o.addProperty("prop", Cast.boss.prop);
        o.addProperty("dead", end || guardian && GuardianScene.turned(k.state(), k.t()));
        JsonArray bones = new JsonArray();
        for (int j = 0; j < BandRole.values().length; j++) bones.add(end ? DeathScene.passed(Cast.band.get(j).position(), k.state(), k.t()) ? 0 : 1 : guardian && Dead.bones(j, k.state(), k.t()) ? 1 : 0);
        o.add("bones", bones);
        o.addProperty("bare", end || guardian || TaleScene.on(k.state()) && (k.state() != P4_FALL || k.t() >= beat("p4.jaw", 164)) && band(BandRole.SINGER, k) != BandState.AGAPE);
        for (Story.Said q : story.said) if (q.at() <= time && time < q.at() + q.ticks() + (end ? 14 : 0)) {
            o.addProperty("who", q.who());
            o.addProperty("line", q.line());
        }
        if (k.state() == P5_LOOSE || k.state() == P5_THRONE) o.addProperty("ruin", k.t() + (k.state() == P5_THRONE ? 10000 : 0));
        o.addProperty("mood", mood(k)[0].toString());
        o.addProperty("souls", k.state() == P4_SOULS ? GuardianScene.given(k.t()) : 0);
        if (!field) o.add("fans", fans(k, s, time));
        if (field || wake) {
            o.addProperty("seen", false);
            o.addProperty("hand", field && SaltScene.hand(SaltScene.clock(k.state(), k.t())));
            bulk(o, field ? com.groid.papon.client.SaltFx.at(SaltScene.clock(k.state(), k.t()), s.eye, (px, pz) -> 0) : com.groid.papon.client.WakeFx.at(WakeScene.clock(k.state(), k.t()), s.eye, false), s);
        }
        if (fanOf != null) {
            o.add("fanOf", fanOf);
            List<Coliseum.Seat> seats = Coliseum.seats(12345, Coliseum.A, Coliseum.B);
            double[] rose = com.groid.papon.client.AuraCrowd.rose(AuraScene.clock(k.state(), k.t()), seats, AuraScene.row(seats));
            if (rose != null) {
                JsonArray q = new JsonArray();
                for (double d : rose) q.add(d);
                o.add("rose", q);
            }
        }
        if (scene.equals("apology")) {
            o.addProperty("seen", false);                                       // (the player is in none of it)
            if (AuraScene.on(k.state())) bulk(o, com.groid.papon.client.AuraFx.at(AuraScene.clock(k.state(), k.t()), s.eye), s);
        }
        if (GodScene.on(k.state())) { god(o, k); bulk(o, com.groid.papon.client.GodShow.at(k.state(), k.t(), s.eye), s); }
        if (TaleScene.on(k.state()) || guardian || end || shop) tale(o, k, s.eye);
        if (!truck && !shop && !field) o.add("throne", v(new Vec3(0, 10, Math.round(-((end || guardian && GuardianScene.turned(k.state(), k.t()) ? GuardianScene.B : Coliseum.B) + 5.5)) + 0.5)));
        if (end) {
            End.frame(o, k, seen.get(time).eye(), geoOut, geoAt);
            bulk(o, End.air(k, s.eye), s);
        }
        if (guardian) {
            float dark = GuardianScene.dark(k.state(), k.t()), lit = GuardianScene.lit(k.state(), k.t());
            o.addProperty("black", dark >= 0.999F);
            if (dark < 0.999F) o.addProperty("dim", dark);
            o.addProperty("moonlit", k.state() == P4_BRETHREN && k.t() < GuardianScene.at("turn") ? 2 : 2);
            if (lit < 1) o.add("ember", list(new float[]{lit, lit, lit}));
            if (k.state() == P4_SOULS) o.addProperty("green", 0.9F * GuardianScene.glow(k.state(), k.t()) * lit);
            JsonArray geo = new JsonArray();
            Dead.serpents(k.state(), k.t(), geo, geoOut, geoAt);
            o.add("geo", geo);
            // (client/MoonFace: its mouth)
            float jaw = GuardianScene.jaw(k.state(), k.t());
            if (jaw > 0.001F) {
                JsonArray face = new JsonArray();
                for (com.groid.papon.client.MoonFace.Piece q : com.groid.papon.client.MoonFace.of(jaw)) face.add(list(new float[]{q.throat() ? 1 : 0, q.x0(), q.y0(), q.x1(), q.y1(), q.u0(), q.v0(), q.u1(), q.v1()}));
                o.add("moonface", face);
                o.addProperty("moonstands", GuardianScene.moonStands(k.state()) ? com.groid.papon.boss.PaponBossEntity.MOON_DIST : 0);
            }
        }
        return o;
    }

    // ------------------------------------------------------------------ the shots, and what is wrong with them

    /** The shots as a list: how long, how big he is in it, how far off his face it looks, how fast it moves; {@code !} what a viewer would complain of. */
    private void report(List<Seen> seen) throws IOException {
        StringBuilder out = new StringBuilder();
        int bad = 0;
        double lastSize = -1, lastSide = 999;
        for (int a = 0; a < seen.size(); ) {
            Seen s = seen.get(a);
            if (s == null) { a++; continue; }
            int z = a;
            while (z + 1 < seen.size() && seen.get(z + 1) != null && seen.get(z + 1).shot == s.shot) z++;
            Story.Tick k = story.ticks.get((a + z) / 2), k0 = story.ticks.get(a);
            Seen m = seen.get((a + z) / 2);
            float h = 2.4F * (k.form() >= 3 ? 1.35F : 1.15F);
            Vec3 mid = k.at().add(0, h * 0.55, 0), d = mid.subtract(m.eye), look = m.aim.subtract(m.eye).normalize();
            double off = Math.toDegrees(Math.acos(Mth.clamp(d.normalize().dot(look), -1, 1))), size = h / (2 * d.length() * Math.tan(Math.toRadians(m.fov / 2)));
            double side = Mth.wrapDegrees(Math.toDegrees(Math.atan2(m.eye.z - k.at().z, m.eye.x - k.at().x)) - 90 - k.yaw());
            boolean on = off < m.fov * 0.8;
            double path = 0;
            for (int i = a + 1; i <= z; i++) path += seen.get(i).eye.distanceTo(seen.get(i - 1).eye);
            List<String> wrong = new ArrayList<>();
            int n = z - a + 1;
            if (n < 16) wrong.add("gone in " + n + " ticks");
            if (n > 130) wrong.add(String.format(Locale.ROOT, "%.1f s without a cut", n / 20F));
            if (on && !m.pov && size > 1.35) wrong.add("cut off: he is " + Math.round(size * 100) + "% of the picture");
            if (on && lastSize > 0 && Math.abs(size / lastSize - 1) < 0.25 && Math.abs(Mth.wrapDegrees(side - lastSide)) < 28) wrong.add("the last shot over again (a jump cut)");
            if (on && Math.abs(side) > 125) wrong.add("his back");
            if (n > 50 && path < 0.05) wrong.add("nothing moves the camera");
            out.append(String.format(Locale.ROOT, "%3d %-13s %4d-%-4d %5.1f s  %s fov %2.0f  %4.0f deg round  %5.1f blocks travelled%s%n", s.shot, k0.state(), k0.t(), story.ticks.get(z).t(), n / 20F,
                    on ? String.format(Locale.ROOT, "he is %3.0f%%", size * 100) : "off him    ", m.fov, side, path, wrong.isEmpty() ? "" : "   ! " + String.join("; ", wrong)));
            bad += wrong.size();
            lastSize = on ? size : -1;
            lastSide = side;
            a = z + 1;
        }
        Files.writeString(Path.of("build/fight", scene + "_shots.txt"), out.toString());
        System.out.print(out);
        System.out.println(scene + ": " + (shots + 1) + " shots, " + bad + " complaints");
    }
}
