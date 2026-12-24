package com.groid.papon.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Our render types. {@link #glow()} is vanilla's lightning (additive, coloured vertices, no texture) but it does not write
 * depth (2026-10-05). Lightning does, so every glow we drew with it (the spotlight's cone, the beams, the flames, El Gigante's
 * light) stamped its shape into the depth buffer: anything drawn after it and behind it failed the depth test and vanished,
 * the stands behind phase three's spotlight left with a hole in the shape of the beam (the user: "the crowd rendering behind
 * the spotlight"). A glow should only ever add light.
 */
public final class PaponRenderTypes extends RenderType {
    private static final RenderType GLOW = create("papon_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setOutputState(WEATHER_TARGET).createCompositeState(false));

    private PaponRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup,
                             Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** Additive light: adds to what is behind it, hides nothing. */
    public static RenderType glow() { return GLOW; }

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> MIRRORS = new java.util.HashMap<>();

    /**
     * A mirror's live picture (SkylineMirrors): unlit (the picture is already lit like the world it shows), smooth, opaque,
     * both sides; text's shader for its colour times the lightmap, and fog.
     */
    public static RenderType mirror(net.minecraft.resources.ResourceLocation picture) {
        return MIRRORS.computeIfAbsent(picture, id -> create("papon_mirror", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 256,
                false, false, CompositeState.builder().setShaderState(RENDERTYPE_TEXT_SHADER).setTextureState(new TextureStateShard(id, true, false))
                        .setLightmapState(LIGHTMAP).setCullState(NO_CULL).createCompositeState(false)));
    }

    /**
     * The swirl over him (vanilla's charged creeper), its depth left alone. Vanilla's writes it: two shells bigger than he is stamped into the depth buffer, and
     * whoever was drawn after him and stood behind their edge was gone, half the band with them (2026-12-24, the user: "Papon's wings and the shader around them block
     * rendering from things behind it").
     */
    public static RenderType aura(net.minecraft.resources.ResourceLocation id, float u, float v) {
        return create("papon_aura", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true, CompositeState.builder().setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                .setTextureState(new TextureStateShard(id, false, false)).setTexturingState(new OffsetTexturingStateShard(u, v)).setTransparencyState(ADDITIVE_TRANSPARENCY)
                .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> EMBERS = new java.util.HashMap<>();

    /**
     * What glows on him ({@code id} his skin; its _glowmask), from both sides. GeckoLib's own leaves back faces out, and it has taken those pixels off the skin: on a
     * wing, one flat sheet, the gold edge was a row of holes from in front. (It writes depth: there is nothing else under these pixels to do it.)
     */
    public static RenderType ember(net.minecraft.resources.ResourceLocation id) {
        software.bernie.geckolib.cache.texture.AutoGlowingTexture.getRenderType(id);            // (it is this that makes the picture)
        return EMBERS.computeIfAbsent(id, k -> create("papon_ember", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true, CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER).setTextureState(new TextureStateShard(software.bernie.geckolib.cache.texture.GeoAbstractTexture.appendToPath(k, "_glowmask"), false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setOverlayState(OVERLAY).createCompositeState(false)));
    }

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> BRIGHTS = new java.util.HashMap<>();

    /** The same picture once more over {@link #ember}, no light on it at all: its colours as they were painted. No depth of its own. */
    public static RenderType bright(net.minecraft.resources.ResourceLocation id) {
        software.bernie.geckolib.cache.texture.AutoGlowingTexture.getRenderType(id);
        return BRIGHTS.computeIfAbsent(id, k -> create("papon_bright", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true, CompositeState.builder()
                .setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(new TextureStateShard(software.bernie.geckolib.cache.texture.GeoAbstractTexture.appendToPath(k, "_glowmask"), false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));
    }

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> PICTURES = new java.util.HashMap<>();

    /** A see-through picture standing in the world, unlit, its colours its own; tests depth and writes none (TaleFx). */
    public static RenderType picture(net.minecraft.resources.ResourceLocation id) {
        return PICTURES.computeIfAbsent(id, k -> create("papon_picture", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorTexShader)).setTextureState(new TextureStateShard(k, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)));
    }
}
