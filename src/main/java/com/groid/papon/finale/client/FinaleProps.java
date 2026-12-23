package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.client.PropRenderer;
import com.groid.papon.client.mesh.SkinnedMesh;
import com.groid.papon.finale.Vanilla;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The finale's props (meshes/finale_&lt;name&gt;.json from tools/gen_finale_props.py, built in 3dixel: tools/finale_props): drawn at
 * the pose's origin, one mesh pixel = 1/16 block, the prop's front toward +z. The "lit" faces take the light given, the "glow" ones
 * (candle flames) are full bright. A name with a colon is no mesh of ours: the game's own item, block or chest ({@link Vanilla}). {@code alpha} &lt; 1 draws it see-through (the ticket's ghost).
 */
public final class FinaleProps {
    private FinaleProps() {}

    public static void draw(PoseStack pose, MultiBufferSource buffers, String name, int light, float alpha) { draw(pose, buffers, name, "", light, alpha); }

    /** {@code skin}: another of its pictures (textures/entity/finale/NAME_SKIN.png: the living photo, the altar's blue candles), "" for its own. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, String name, String skin, int light, float alpha) {
        if (name.indexOf(':') > 0) {
            real(pose, buffers, name, light);
            return;
        }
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

    private static final Map<String, Float> REACH = new HashMap<>();

    /** How far a prop comes from its place at most, blocks. */
    static float reach(String name) {
        if (name.indexOf(':') > 0) return 2F;
        return REACH.computeIfAbsent(name, k -> {
            SkinnedMesh m = SkinnedMesh.get("finale_" + k);
            float far = 0;
            if (m != null) for (int i = 0; i < m.positions.length; i += 3) far = Math.max(far, org.joml.Vector3f.lengthSquared(m.positions[i], m.positions[i + 1], m.positions[i + 2]));
            return (float) Math.sqrt(far);
        });
    }

    private static void quads(PoseStack pose, VertexConsumer vc, SkinnedMesh m, int start, int count, int light, float alpha) {
        Matrix4f mat = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        org.joml.Vector3f p = new org.joml.Vector3f(), n = new org.joml.Vector3f();
        // (a vertex in one call: a value at a time was most of the furniture's cost)
        for (int i = start; i < start + count; i++) {
            int v = m.indices[i];
            mat.transformPosition(m.positions[v * 3], m.positions[v * 3 + 1], m.positions[v * 3 + 2], p);
            nm.transform(m.normals[v * 3], m.normals[v * 3 + 1], m.normals[v * 3 + 2], n);
            vc.vertex(p.x, p.y, p.z, 1F, 1F, 1F, alpha, m.uvs[v * 2], m.uvs[v * 2 + 1], OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
        }
    }

    // ------------------------------------------------------------------ the game's own things (finale/Vanilla)

    /** The vanilla chest with its lid where the scene has it. */
    private static final class Lid extends ChestBlockEntity {
        private float open;

        private Lid() { super(BlockPos.ZERO, Blocks.CHEST.defaultBlockState()); }

        @Override
        public float getOpenNess(float partial) { return open; }
    }

    private static Lid lid;
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();
    private static final Map<String, BlockState> BLOCKS = new HashMap<>();

    private static void real(PoseStack pose, MultiBufferSource buffers, String name, int light) {
        int c = name.indexOf(':');
        String kind = name.substring(0, c), id = name.substring(c + 1);
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        if (kind.equals("chest")) {
            if (lid == null) lid = new Lid();
            lid.open = Float.parseFloat(id);
            pose.translate(-0.5F, 0F, -0.5F);
            BlockEntityRenderer<ChestBlockEntity> r = mc.getBlockEntityRenderDispatcher().getRenderer((ChestBlockEntity) lid);
            if (r != null) r.render(lid, 0F, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        } else if (kind.equals("block")) {
            pose.translate(-0.5F, 0F, -0.5F);
            mc.getBlockRenderer().renderSingleBlock(BLOCKS.computeIfAbsent(id, FinaleProps::state), pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        } else {
            ItemStack stack = ITEMS.computeIfAbsent(id, k -> new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(k))));
            boolean tempest = name.equals(Vanilla.TEMPEST);
            if (stack.isEmpty()) { if (tempest) draw(pose, buffers, "chakram", light, 1F); }
            // (the ring is flame and frost, half of it see-through: as the item renderer draws it, and full bright; the rest solid, see drawSolid)
            else if (tempest) mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            else PropRenderer.drawSolid(stack, pose, buffers, light, mc.level, 0);
        }
        pose.popPose();
    }

    private static BlockState state(String id) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), id, false).blockState();
        } catch (CommandSyntaxException e) {
            PaponMod.LOG.warn("[finale] no such block: {}", id);
            return Blocks.AIR.defaultBlockState();
        }
    }
}
