package com.groid.papon.finale.client;

import com.groid.papon.finale.Puppet;
import com.groid.papon.finale.Show;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Act IV's puppets in the game (finale/Puppet: the four players, Ignis at the bar, the two at the breaker): their parts at the matrices
 * {@link Show#puppets} gives for this frame's time, the very ones the animatic draws. Their light is the show's own (a level and a
 * colour), so they are drawn full bright and coloured by it, whatever the hall's lanterns do.
 */
final class PuppetRenderer {
    private PuppetRenderer() {}

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private static final Map<String, Boolean> THERE = new HashMap<>();

    /** The puppets of a time that can be drawn: a boss's picture is its own mod's, and without the mod its stand-in plays the part (LineCast). */
    static List<Puppet.Drawn> shown(float time) {
        List<Puppet.Drawn> out = new ArrayList<>(Show.puppets(time));
        out.removeIf(d -> !d.parts().isEmpty() && !THERE.computeIfAbsent(d.parts().get(0).part().texture(), k -> Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(k)).isPresent()));
        return out;
    }

    /** The farthest any of them comes from its place, blocks: the biggest are drawn from the middle of their feet. */
    private static final double REACH = 14;

    static void draw(List<Puppet.Drawn> puppets, PoseStack pose, MultiBufferSource buffers, Vec3 cam) {
        for (Puppet.Drawn d : puppets) {
            if (!FinaleLight.sees(d.at().add(0, 1.5, 0), REACH)) continue;
            pose.pushPose();
            pose.translate(d.at().x - cam.x, d.at().y - cam.y, d.at().z - cam.z);
            boolean see = d.alpha() < 0.999F;
            for (Puppet.Placed p : d.parts()) {
                ResourceLocation tex = TEXTURES.computeIfAbsent(p.part().texture(), ResourceLocation::new);
                VertexConsumer vc = buffers.getBuffer(see ? RenderType.entityTranslucent(tex) : RenderType.entityCutoutNoCull(tex));
                boolean glow = p.part().glow();
                part(pose, vc, p, glow ? 1 : d.light(), glow ? 0xFFFFFF : d.tint(), (int) (d.alpha() * 255));
            }
            pose.popPose();
        }
    }

    private static void part(PoseStack pose, VertexConsumer vc, Puppet.Placed p, float light, int tint, int a) {
        Matrix4f m = new Matrix4f(pose.last().pose()).mul(p.at());
        // the model space is a rotation and one scale: its own upper 3x3 turns the normals once they are made unit again
        Matrix3f n = new Matrix3f(pose.last().normal()).mul(new Matrix3f(p.at()));
        int c = p.part().rgb();
        int r = (int) ((c >> 16 & 255) * (tint >> 16 & 255) / 255F * light), g = (int) ((c >> 8 & 255) * (tint >> 8 & 255) / 255F * light), b = (int) ((c & 255) * (tint & 255) / 255F * light);
        org.joml.Vector3f nv = new org.joml.Vector3f(), v = new org.joml.Vector3f();
        float rf = r / 255F, gf = g / 255F, bf = b / 255F, af = a / 255F;
        for (Puppet.Quad q : p.part().quads()) {
            n.transform(q.n()[0], q.n()[1], q.n()[2], nv);
            if (nv.lengthSquared() > 1e-9F) nv.normalize();
            for (int i = 0; i < 4; i++) {
                m.transformPosition(q.p()[i * 3], q.p()[i * 3 + 1], q.p()[i * 3 + 2], v);
                vc.vertex(v.x, v.y, v.z, rf, gf, bf, af, q.uv()[i * 2], q.uv()[i * 2 + 1], OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, nv.x, nv.y, nv.z);
            }
        }
    }
}
