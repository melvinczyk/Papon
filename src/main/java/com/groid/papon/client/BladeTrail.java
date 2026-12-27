package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * What his weapons do to the air: the wake behind the real edge of whatever he is swinging, drawn from where that edge was in every frame (BossRenderer hands its bones over), so it is as
 * long as the blow is fast and lies exactly where the blow was. And the warning: a star of light on that same edge as he winds up, white for one you can block, red for one you cannot
 * (the cues {@code tell} and {@code tell_heavy} of tools/gen_boss_anims.py). Pictures by tools/gen_fight_fx.py.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class BladeTrail {
    private BladeTrail() {}

    /** An edge of his: the bone it is on, its near and its far end (px of the model file). */
    enum Edge {
        SPATULA("big_spatula", -10, -8, 0, -10, -22.5F, 0), CLEAVER_R("cleaver_r", -10, -5, -5.5F, -10, -18.5F, -5.5F), CLEAVER_L("cleaver_l", 10, -5, -5.5F, 10, -18.5F, -5.5F),
        COMAL("comal", 5, 1, 0, 18.5F, 1, 0), FIST_R("hand_r", -10, 7, 0, -10, 0, 0), FIST_L("hand_l", 10, 7, 0, 10, 0, 0);

        final String bone;
        private final Vector4f near, far;

        Edge(String bone, float x, float y, float z, float fx, float fy, float fz) {
            this.bone = bone;
            // (GeckoLib's x is the file's the other way about)
            near = new Vector4f(-x / 16F, y / 16F, z / 16F, 1);
            far = new Vector4f(-fx / 16F, fy / 16F, fz / 16F, 1);
        }
    }

    private static final Edge[] NONE = {}, SPATULA = {Edge.SPATULA}, CLEAVERS = {Edge.CLEAVER_R, Edge.CLEAVER_L}, RIGHT = {Edge.FIST_R}, FISTS = {Edge.FIST_R, Edge.FIST_L}, COMAL = {Edge.COMAL};

    /** What he hits with in it. */
    static Edge[] edges(BossState s) {
        return switch (s) {
            case SWIPE, SWIPE_OVERHEAD, UPPERCUT, AIR_SPIKE, DASH_COMBO, LEAP, ORDEN_VA, ORDEN_CORTE_IZQ, ORDEN_CORTE_DER, ORDEN_CORTE_TODO -> SPATULA;
            case RIPOSTE, RIPOSTE_WIND, CLEAVER_TOSS -> CLEAVERS;
            case BLINK, HAYMAKER, THROW, BURRITO_TOSS, GATLING, RALLADOR, BANDERILLAS, PUNO_PURE, P3_MACHETE, P3_FLASH, P4_FILO, P4_TRIO, P4_LOSA, P4_ULTIMA -> RIGHT;
            case RODILLAZO, P3_COMBO, P3_LUCHA -> FISTS;
            case DRUNK_FLURRY -> FISTS;
            case COMAL_SLAM -> COMAL;
            default -> NONE;
        };
    }

    /** Something in his hand (or the hand itself) goes by you in it: it sounds like that. */
    public static boolean armed(BossState s) { return edges(s).length > 0; }

    /** The last warning was a red one, and this is what it was of. */
    public static boolean heavy(PaponBossEntity b) {
        Him h = HIM.get(b.getId());
        return h != null && h.heavy && now(0) - h.tell < 24;
    }

    /** Where an edge was in one frame. */
    private record At(double time, Vec3 near, Vec3 far, float fast) {}

    private static final class Him {
        final Map<Edge, List<At>> was = new EnumMap<>(Edge.class);
        double tell = -100;
        boolean heavy;
    }

    private static final Map<Integer, Him> HIM = new HashMap<>();
    /** Ticks a wake hangs in the air, and how fast an edge has to go to leave one (blocks a tick: nothing, all of it). */
    private static final double LIFE = 4.6, SLOW = 0.28, FAST = 0.85;
    private static final int STAR = 8;

    private static double now(float partial) { return Minecraft.getInstance().level.getGameTime() + partial; }

    /** The cue: something is coming. */
    public static void tell(PaponBossEntity b, boolean heavy) {
        Him h = HIM.computeIfAbsent(b.getId(), k -> new Him());
        h.tell = now(Minecraft.getInstance().getFrameTime());
        h.heavy = heavy;
    }

    /** From his renderer, for every bone of him, with the pose its boxes are drawn under (the eye at the middle, the view's own turn in it). */
    static void bone(PaponBossEntity b, String name, PoseStack pose, float partial) {
        BossState s = b.getBossState();
        for (Edge e : edges(s)) {
            if (!e.bone.equals(name)) continue;
            Matrix4f m = pose.last().pose();
            Vec3 near = world(m, e.near), far = world(m, e.far);
            if (near.distanceToSqr(far) < 0.01) return;                       // (put away)
            Him h = HIM.computeIfAbsent(b.getId(), k -> new Him());
            List<At> l = h.was.computeIfAbsent(e, k -> new ArrayList<>());
            double now = now(partial);
            At last = l.isEmpty() ? null : l.get(l.size() - 1);
            if (last != null && now - last.time < 0.02) return;
            if (last != null && (now - last.time > 2 || last.far.distanceToSqr(far) > 36)) {
                l.clear();                                                    // (somewhere else altogether: a blink)
                last = null;
            }
            float fast = last == null ? 0 : (float) Mth.clamp((last.far.distanceTo(far) / (now - last.time) - SLOW) / (FAST - SLOW), 0, 1);
            l.add(new At(now, near, far, last == null ? 0 : Mth.lerp(0.6F, last.fast, fast)));
            return;
        }
    }

    private static Vec3 world(Matrix4f m, Vector4f p) {
        Vector4f v = m.transform(new Vector4f(p));
        Vector3f w = new Vector3f(v.x, v.y, v.z).mul(RenderSystem.getInverseViewRotationMatrix());
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(w.x, w.y, w.z);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || HIM.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            HIM.clear();
            return;
        }
        double now = now(event.getPartialTick());
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        for (Iterator<Map.Entry<Integer, Him>> it = HIM.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            if (!(mc.level.getEntity(entry.getKey()) instanceof PaponBossEntity b)) {
                it.remove();
                continue;
            }
            Him h = entry.getValue();
            var wake = buffers.getBuffer(PaponRenderTypes.picture(WAKE));
            for (var l : h.was.values()) {
                l.removeIf(a -> now - a.time > LIFE);
                float[] c = colour(b.getBossState(), h, now);
                for (int i = 1; i < l.size(); i++) wake(wake, m, l, i, now, c);
            }
            buffers.endBatch(PaponRenderTypes.picture(WAKE));
            if (now - h.tell < STAR) star(buffers.getBuffer(PaponRenderTypes.picture(GLINT)), m, b, h, now, event);
            buffers.endBatch(PaponRenderTypes.picture(GLINT));
        }
        pose.popPose();
    }

    private static final net.minecraft.resources.ResourceLocation WAKE = PaponMod.id("textures/effect/blade_trail.png"), GLINT = PaponMod.id("textures/effect/glint.png");
    private static final float[] STEEL = {1F, 0.97F, 0.88F}, HOT = {1F, 0.50F, 0.26F}, DRUNK = {1F, 0.80F, 0.42F};

    private static float[] colour(BossState s, Him h, double now) { return h.heavy && now - h.tell < 30 ? HOT : s == BossState.DRUNK_FLURRY ? DRUNK : STEEL; }

    /** The piece between one frame and the next, bent through the ones on either side of it. */
    private static void wake(VertexConsumer out, Matrix4f m, List<At> l, int i, double now, float[] c) {
        At b = l.get(i - 1), d = l.get(i);
        if (b.fast <= 0.02F && d.fast <= 0.02F) return;
        At a = l.get(Math.max(0, i - 2)), e = l.get(Math.min(l.size() - 1, i + 1));
        int n = Mth.clamp((int) Math.ceil(b.far.distanceTo(d.far) / 0.35), 1, 8);
        Vec3 near = b.near, far = b.far;
        for (int k = 1; k <= n; k++) {
            double u = k / (double) n;
            Vec3 near2 = through(a.near, b.near, d.near, e.near, u), far2 = through(a.far, b.far, d.far, e.far, u);
            float t0 = (float) ((now - Mth.lerp((k - 1) / (double) n, b.time, d.time)) / LIFE), t1 = (float) ((now - Mth.lerp(u, b.time, d.time)) / LIFE);
            float s0 = Mth.lerp((k - 1) / (float) n, b.fast, d.fast), s1 = Mth.lerp((float) u, b.fast, d.fast);
            corner(out, m, far, t0, 0, c, s0);
            corner(out, m, near, t0, 1, c, s0);
            corner(out, m, near2, t1, 1, c, s1);
            corner(out, m, far2, t1, 0, c, s1);
            near = near2;
            far = far2;
        }
    }

    private static void corner(VertexConsumer out, Matrix4f m, Vec3 p, float old, float v, float[] c, float a) {
        out.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(c[0], c[1], c[2], a).uv(Mth.clamp(old, 0, 1), v).endVertex();
    }

    /** Catmull-Rom. */
    private static Vec3 through(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double t2 = t * t, t3 = t2 * t;
        return a.scale(-0.5 * t3 + t2 - 0.5 * t).add(b.scale(1.5 * t3 - 2.5 * t2 + 1)).add(c.scale(-1.5 * t3 + 2 * t2 + 0.5 * t)).add(d.scale(0.5 * t3 - 0.5 * t2));
    }

    /** Up in two ticks, gone in eight, turning a little; on the edge it warns of, or between his eyes when there is none. */
    private static void star(VertexConsumer out, Matrix4f m, PaponBossEntity b, Him h, double now, RenderLevelStageEvent event) {
        float t = (float) (now - h.tell), k = t < 2 ? t / 2 : 1 - (t - 2) / (STAR - 2), size = (h.heavy ? 1.25F : 0.85F) * (float) Math.pow(Math.max(0, k), 0.7);
        Vec3 at = null;
        for (Edge e : edges(b.getBossState())) {
            List<At> l = h.was.get(e);
            if (at == null && l != null && !l.isEmpty()) at = l.get(l.size() - 1).far;
        }
        if (at == null) at = BossRenderer.facePos(b);
        Vec3 cam = event.getCamera().getPosition();
        at = at.add(cam.subtract(at).normalize().scale(0.45));               // (clear of what it is on)
        Vector3f left = event.getCamera().getLeftVector(), up = event.getCamera().getUpVector();
        double turn = 0.35 + t * 0.05;
        Vec3 x = new Vec3(left).scale(Math.cos(turn)).add(new Vec3(up).scale(Math.sin(turn))).scale(size), y = new Vec3(up).scale(Math.cos(turn)).subtract(new Vec3(left).scale(Math.sin(turn))).scale(size);
        float g = h.heavy ? 0.36F : 0.96F, bl = h.heavy ? 0.2F : 0.8F;
        for (int pass = 0; pass < 2; pass++) {
            // (the colour, and a smaller white heart on top of it)
            float s = pass == 0 ? 1 : 0.5F, gg = pass == 0 ? g : 0.96F, bb = pass == 0 ? bl : 0.86F;
            Vec3 o = pass == 0 ? at : at.add(cam.subtract(at).normalize().scale(0.02));
            Vec3[] q = {o.subtract(x.scale(s)).subtract(y.scale(s)), o.add(x.scale(s)).subtract(y.scale(s)), o.add(x.scale(s)).add(y.scale(s)), o.subtract(x.scale(s)).add(y.scale(s))};
            float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
            for (int i = 0; i < 4; i++) out.vertex(m, (float) q[i].x, (float) q[i].y, (float) q[i].z).color(1F, gg, bb, 1F).uv(uv[i][0], uv[i][1]).endVertex();
        }
    }
}
