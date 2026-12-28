package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.boss.TaleScene;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The things a scene stands in the picture by the tick (meshes, flat light, glows), drawn the same in the game and in the drawn clip (fight/FightDraw): scene 5's coupon, and
 * what scenes 6 to 8 put there (GuardianFx, DeathFx, ShopFx). No particles; places are the bowl's own.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class TaleFx {
    private TaleFx() {}

    /** A mesh standing somewhere, how solid. */
    public record Thing(String mesh, Matrix4f at, float alpha) {}

    public record Frame(List<Thing> things, List<float[]> quads, List<float[]> glows) {
        public Frame() { this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>()); }
    }

    private static final float[] MOONLIGHT = {0.62F, 0.78F, 1.0F};

    private static float at(String beat) { return TaleScene.at(beat); }

    private static float ramp(float t, float a, float b) { return TaleScene.ramp(t, a, b); }

    /** What is in the picture of scene 5 ({@code throne}: its foot, in the bowl): the moon's light, on the one seat nobody has ever sat in. */
    public static Frame at(BossState s, float t, Vec3 throne) {
        Frame f = new Frame();
        float up = s == BossState.P4_THRONE ? ramp(t, at("moonlit"), at("moonlit") + 26) : 0;
        if (up > 0) {
            glow(f, throne.add(0, 2.2, 0.6), 4.6, MOONLIGHT, 0.60F * up);
            glow(f, throne.add(0, 3.0, 0.6), 2.2, MOONLIGHT, 0.75F * up);
        }
        return f;
    }

    static void glow(Frame f, Vec3 p, double r, float[] c, float a) { if (a > 0.003F) f.glows.add(new float[]{(float) p.x, (float) p.y, (float) p.z, (float) r, c[0], c[1], c[2], a}); }

    static void quad(Frame f, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] rgb, float near, float far) {
        f.quads.add(new float[]{(float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, (float) c.x, (float) c.y, (float) c.z, (float) d.x, (float) d.y, (float) d.z, rgb[0], rgb[1], rgb[2], near, far});
    }

    /** A line of fire, from one end to the other. */
    static void line(Frame f, Vec3 a, Vec3 b, double thick, float[] rgb, float alpha) {
        if (alpha < 0.01F) return;
        Vec3 d = b.subtract(a), w = Math.abs(d.y) > d.horizontalDistance() ? new Vec3(thick, 0, 0) : new Vec3(0, thick, 0), v = d.normalize().cross(w.normalize()).scale(thick);
        for (Vec3 q : new Vec3[]{w, v}) {
            quad(f, a, b, b.add(q), a.add(q), rgb, alpha, 0);
            quad(f, a, b, b.subtract(q), a.subtract(q), rgb, alpha, 0);
        }
    }

    static float rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** The coupon between his fingers, its face to us, in the bowl ({@code hand}: his right hand there); it tilts to the light once. */
    public static Matrix4f coupon(Vec3 hand, float yaw, float t) {
        float k = ramp(t, at("coupon_out") + 12, at("coupon_out") + 20) * (1 - ramp(t, at("coupon_away") - 2, at("coupon_away") + 8));
        Vec3 fw = Vec3.directionFromRotation(0, yaw);
        return new Matrix4f().translation((float) (hand.x + fw.x * 0.42), (float) hand.y + 0.42F, (float) (hand.z + fw.z * 0.42)).rotateY((float) Math.toRadians(-yaw + 10 * Mth.sin((t - at("coupon")) * 0.07F))).rotateZ(-0.12F).scale(1.25F * Math.max(0.01F, k));
    }

    // ------------------------------------------------------------------ drawing it

    private static PaponBossEntity boss() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(80), b -> b.inColiseum() && TaleScene.on(b.getBossState())).stream().findFirst().orElse(null);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;          // (over the flags on the stands: they are block entities)
        PaponBossEntity b = boss();
        if (b == null) return;
        float t = b.ticksInState() + event.getPartialTick();
        Vec3 bowl = Cinematic.arenaMiddle(b), cam = event.getCamera().getPosition().subtract(bowl);
        Frame f = at(b.getBossState(), t, b.throneSpot().subtract(bowl));
        if (TaleScene.coupon(b.getBossState(), t)) {
            Vec3 hand = BossRenderer.bonePos(b, "hand_r");
            if (hand != null) f.things.add(new Thing("finale_tale_coupon", coupon(hand.subtract(bowl), b.yBodyRot, t), 1));
        }
        draw(f, event.getPoseStack().last().pose(), cam);
    }

    /** All of it, about the camera (in the bowl's blocks). */
    static void draw(Frame f, Matrix4f m, Vec3 cam) {
        MultiBufferSource.BufferSource buffers = com.groid.papon.finale.client.Quick.Source.fight(Minecraft.getInstance().renderBuffers().bufferSource());
        for (Thing k : f.things) thing(k, m, buffers, cam);
        VertexConsumer light = buffers.getBuffer(PaponRenderTypes.glow());
        FightLight.draw(m, light, f.quads, f.glows, cam);
        buffers.endBatch(PaponRenderTypes.glow());
    }

    /** One of the meshes, lit like what stands round it. */
    static void solid(SkinnedMesh mesh, Matrix4f m, VertexConsumer vc, int light) { mesh(mesh, m, turn(), vc, 1, light, false); }

    /** From the camera's way of looking back to the world's. */
    private static Matrix3f turn() { return new Matrix3f(com.mojang.blaze3d.systems.RenderSystem.getInverseViewRotationMatrix()); }

    /**
     * Each side of it as bright as tools/fight_draw.py makes it (finale_raster.face_shade): by which way it lies in the world, on the side that is seen, and never under
     * 0.7. The game's own two lights left a petal nearly black on every edge it turned to them: he went to brown leaves, not marigolds (the user, 2026-12-25). So the
     * shade is in the colour, and the normal given is one both of the game's lights and KeyLight's fall full on.
     */
    private static void mesh(SkinnedMesh mesh, Matrix4f m, Matrix3f world, VertexConsumer vc, float alpha, int light, boolean shines) {
        Vector3f v = new Vector3f(), n = new Vector3f(), up = new Matrix3f(world).transpose().transform(new Vector3f(0, 1, 0));
        for (int i : mesh.indices) {
            v.set(mesh.positions[i * 3], mesh.positions[i * 3 + 1], mesh.positions[i * 3 + 2]);
            n.set(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]);
            m.transformPosition(v);
            m.transformDirection(n).normalize();
            if (n.dot(v) > 0) n.negate();
            world.transform(n);
            float c = shines ? 1 : 0.4F + 0.6F * (0.6F * n.x * n.x + 0.8F * n.z * n.z + (n.y > 0 ? 1 : 0.5F) * n.y * n.y);
            vc.vertex(v.x, v.y, v.z, c, c, c, alpha, mesh.uvs[i * 2], mesh.uvs[i * 2 + 1], OverlayTexture.NO_OVERLAY, light, up.x, up.y, up.z);
        }
    }

    private static void thing(Thing k, Matrix4f view, MultiBufferSource buffers, Vec3 cam) {
        int skin = k.mesh.indexOf('@');
        SkinnedMesh mesh = SkinnedMesh.get(skin < 0 ? k.mesh : k.mesh.substring(0, skin));
        if (mesh == null) return;
        ResourceLocation tex = skin < 0 ? mesh.texture : new ResourceLocation(mesh.texture.getNamespace(), mesh.texture.getPath().replace(".png", "_" + k.mesh.substring(skin + 1) + ".png"));
        Matrix4f m = new Matrix4f(view).translate((float) -cam.x, (float) -cam.y, (float) -cam.z).mul(k.at);
        VertexConsumer vc = buffers.getBuffer(k.alpha > 0.99F ? RenderType.entityCutoutNoCull(tex) : RenderType.entityTranslucent(tex));
        mesh(mesh, m, turn(), vc, k.alpha, LightTexture.FULL_BRIGHT, k.mesh.endsWith("end_sun") || k.mesh.endsWith("end_moon"));
    }
}
