package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The finale's props (meshes/finale_&lt;name&gt;.json from tools/gen_finale_props.py, built in 3dixel: tools/finale_props): drawn at
 * the pose's origin, one mesh pixel = 1/16 block, the prop's front toward +z. The "lit" faces take the light given, the "glow" ones
 * (candle flames) are full bright. {@code alpha} &lt; 1 draws it see-through (the ticket's ghost).
 */
public final class FinaleProps {
    private FinaleProps() {}

    public static void draw(PoseStack pose, MultiBufferSource buffers, String name, int light, float alpha) { draw(pose, buffers, name, "", light, alpha); }

    /** {@code skin}: another of its pictures (textures/entity/finale/NAME_SKIN.png: the living photo, the altar's blue candles), "" for its own. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, String name, String skin, int light, float alpha) {
        SkinnedMesh m = SkinnedMesh.get("finale_" + name);
        if (m == null) return;
        ResourceLocation texture = skin.isEmpty() ? m.texture : PaponMod.id("textures/entity/finale/" + name + "_" + skin + ".png");
        boolean see = alpha < 0.999F;
        int[] lit = m.groups.getOrDefault("lit", new int[]{0, m.indices.length});
        int[] glow = m.groups.getOrDefault("glow", new int[]{0, 0});
        VertexConsumer vc = buffers.getBuffer(see ? RenderType.entityTranslucent(texture) : RenderType.entityCutout(texture));
        quads(pose, vc, m, lit[0], lit[1], light, alpha);
        if (glow[1] > 0) {
            VertexConsumer g = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
            quads(pose, g, m, glow[0], glow[1], LightTexture.FULL_BRIGHT, alpha);
        }
    }

    private static void quads(PoseStack pose, VertexConsumer vc, SkinnedMesh m, int start, int count, int light, float alpha) {
        Matrix4f mat = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        int a = (int) (alpha * 255);
        for (int i = start; i < start + count; i++) {
            int v = m.indices[i];
            vc.vertex(mat, m.positions[v * 3], m.positions[v * 3 + 1], m.positions[v * 3 + 2]).color(255, 255, 255, a)
                    .uv(m.uvs[v * 2], m.uvs[v * 2 + 1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(nm, m.normals[v * 3], m.normals[v * 3 + 1], m.normals[v * 3 + 2]).endVertex();
        }
    }
}
