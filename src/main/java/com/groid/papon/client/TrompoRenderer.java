package com.groid.papon.client;

import com.groid.papon.boss.BossProp;
import com.groid.papon.boss.TrompoEntity;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** El Trompo (tools/fight_props): its stand, the meat turning on it and growing thin, the knife on its rail; and the slabs that come off it. */
public class TrompoRenderer extends EntityRenderer<TrompoEntity> {
    public TrompoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.95F;
    }

    @Override
    public void render(TrompoEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot), out = 1, left = e.left();
        pose.pushPose();
        if (!e.stands()) {
            var him = e.him();
            float[] c = TrompoEntity.carry(him == null ? 0 : him.ticksInState() + partial);
            out = c[3];
            pose.mulPose(Axis.YP.rotationDegrees(-body));
            pose.mulPose(Axis.XP.rotationDegrees(c[2]));
            pose.mulPose(Axis.YP.rotationDegrees(body));
        } else {
            // it rings on its feet when it comes down, and when it is hit
            float s = e.standing + partial, ring = 5 * (float) Math.exp(-s * 0.22) * Mth.cos(s * 1.5F) + (e.hurtTime > 0 ? 2.2F * Mth.sin((e.hurtTime - partial) * 2.4F) * e.hurtTime / 8F : 0);
            pose.mulPose(Axis.YP.rotationDegrees(-body));
            pose.mulPose(Axis.ZP.rotationDegrees(ring - 88 * e.fallen(partial)));
            pose.mulPose(Axis.YP.rotationDegrees(body));
        }
        float size = TrompoEntity.SIZE * out;
        pose.scale(size, size, size);
        int hurt = OverlayTexture.pack(0, OverlayTexture.v(e.hurtTime > 0));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        mesh("trompo_stand", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        // the clay breathes
        float glow = 0.86F + 0.14F * Mth.sin((e.tickCount + partial) * 0.31F);
        mesh("trompo_stand", "glow", pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glow, glow, glow);
        pose.popPose();
        // what is left of it
        pose.pushPose();
        float thin = Mth.lerp(left, 0.62F, 1);
        pose.mulPose(Axis.YP.rotationDegrees(-body - Mth.lerp(partial, e.spinWas, e.spin)));
        pose.scale(thin, 1, thin);
        mesh("trompo_spit", "lit", pose, buffers, light, hurt, 1, 1, 1);
        pose.popPose();
        // the knife
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-(e.stands() ? Mth.rotLerp(partial, e.knifeWas, e.knife) : body)));
        mesh("trompo_rail", "lit", pose, buffers, light, OverlayTexture.NO_OVERLAY, 1, 1, 1);
        float cut = e.cut() - partial, up = 0.4F;
        boolean hot = false;
        if (e.stands() && e.isAlive()) {
            float every = left < 0.5F ? TrompoEntity.HURRIED : TrompoEntity.EVERY, since = every - cut;
            if (cut < 3) up = Mth.square(Math.max(0, cut) / 3);
            else if (cut < TrompoEntity.UP) up = Mth.lerp(ease((TrompoEntity.UP - cut) / (TrompoEntity.UP - TrompoEntity.PARRY)), 0.4F, 1);
            else if (since < 10) up = 0.4F * ease(since / 10);
            hot = cut <= TrompoEntity.PARRY && cut > 0;
            if (hot) pose.translate(0.012 * Mth.sin(cut * 9), 0.01 * Mth.cos(cut * 11), 0);
        }
        // (its flat to whoever it is after, the edge of it in to the meat)
        pose.translate(0, (24 + 22 * up) / 16, 11.4 / 16);
        pose.mulPose(Axis.YP.rotationDegrees(28));
        pose.scale(1.15F, 0.8F, 1.15F);
        mesh("trompo_knife", "lit", pose, buffers, hot ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, 1, hot ? 0.96F : 1, hot ? 0.8F : 1);
        pose.popPose();
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static float ease(float u) {
        u = Mth.clamp(u, 0, 1);
        return 1 - (1 - u) * (1 - u);
    }

    /** A slab along the ground (BossProp PASTOR): flat, turning as fast as you can see, itself behind it twice. */
    static void slab(BossProp p, PoseStack pose, MultiBufferSource buffers, float partial) {
        float age = p.tickCount + partial;
        boolean back = p.radius() > 0;
        Vec3 v = p.getDeltaMovement();
        float grow = Math.min(1, 0.35F + age / 4);
        for (int i = back ? 3 : 2; i >= 0; i--) {
            pose.pushPose();
            pose.translate(-v.x * i * 0.55, 0.2 - v.y * i * 0.55, -v.z * i * 0.55);
            pose.mulPose(Axis.YP.rotationDegrees((age - i * 0.55F) * (back ? 58 : 41)));
            pose.mulPose(Axis.XP.rotationDegrees(6));
            float s = 1.25F * grow * (1 - 0.06F * i);
            pose.scale(s, s, s);
            float g = back ? 0.88F : 1, b = back ? 0.45F : 1;
            if (i == 0) mesh("trompo_blade", "lit", pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, g, b);
            else {
                SkinnedMesh m = SkinnedMesh.get("finale_trompo_blade");
                if (m != null) draw(m, m.groups.get("lit"), pose.last().pose(), buffers.getBuffer(RenderType.entityTranslucent(m.texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, g, b, 0.42F - 0.12F * i);
            }
            pose.popPose();
        }
    }

    /** One of the props of tools/fight_props (or the finale's: the one format): a run of it ("lit", "glow"). */
    static void mesh(String name, String run, PoseStack pose, MultiBufferSource buffers, int light, int overlay, float r, float g, float b) {
        SkinnedMesh m = SkinnedMesh.get("finale_" + name);
        if (m == null || m.groups.get(run) == null) return;
        draw(m, m.groups.get(run), pose.last().pose(), buffers.getBuffer(RenderType.entityCutoutNoCull(m.texture)), light, overlay, r, g, b, 1);
    }

    /** (As TaleFx.mesh: the shade of a side is in its colour, by the way it lies in the world, so that the game draws it as its picture was drawn.) */
    private static void draw(SkinnedMesh mesh, int[] run, Matrix4f m, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        Matrix3f world = new Matrix3f(RenderSystem.getInverseViewRotationMatrix());
        Vector3f v = new Vector3f(), n = new Vector3f(), up = new Matrix3f(world).transpose().transform(new Vector3f(0, 1, 0));
        for (int k = run[0]; k < run[0] + run[1]; k++) {
            int i = mesh.indices[k];
            v.set(mesh.positions[i * 3], mesh.positions[i * 3 + 1], mesh.positions[i * 3 + 2]);
            n.set(mesh.normals[i * 3], mesh.normals[i * 3 + 1], mesh.normals[i * 3 + 2]);
            m.transformPosition(v);
            m.transformDirection(n).normalize();
            if (n.dot(v) > 0) n.negate();
            world.transform(n);
            float c = 0.42F + 0.58F * (0.62F * n.x * n.x + 0.8F * n.z * n.z + (n.y > 0 ? 1 : 0.5F) * n.y * n.y);
            vc.vertex(v.x, v.y, v.z, Math.min(1, c * r), Math.min(1, c * g), Math.min(1, c * b), a, mesh.uvs[i * 2], mesh.uvs[i * 2 + 1], overlay, light, up.x, up.y, up.z);
        }
    }

    @Override
    public boolean shouldRender(TrompoEntity e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) { return e.distanceToSqr(x, y, z) < 128 * 128; }

    @Override
    public ResourceLocation getTextureLocation(TrompoEntity e) {
        SkinnedMesh m = SkinnedMesh.get("finale_trompo_stand");
        return m == null ? com.groid.papon.PaponMod.id("textures/entity/finale/trompo_stand.png") : m.texture;
    }
}
