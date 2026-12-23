package com.groid.papon.finale.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The Harbinger's picture (2026-12-22, the user: "Papon still is idle and moving once the photo is taken"): the frame drawn at the flash is kept and
 * shown from then on, over whatever the world goes on doing under it. The scene itself stands still too ({@link com.groid.papon.finale.Ofrenda#held});
 * this is for what is not the scene's: particles, a mob's own clock, a block's moving texture.
 */
final class StillPicture {
    @Nullable private static TextureTarget kept;
    private static boolean failed;

    private StillPicture() {}

    /** From the first frame after the flash: keeps what is on the screen (the world, no lettering yet), then draws that. */
    static void draw(GuiGraphics g, int w, int h) {
        if (failed) return;
        try {
            g.flush();
            if (kept == null) take();
            var m = g.pose().last().pose();
            RenderSystem.disableBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.setShaderTexture(0, kept.getColorTextureId());
            var b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            b.vertex(m, 0, h, 0).uv(0, 0).endVertex();
            b.vertex(m, w, h, 0).uv(1, 0).endVertex();
            b.vertex(m, w, 0, 0).uv(1, 1).endVertex();
            b.vertex(m, 0, 0, 0).uv(0, 1).endVertex();
            BufferUploader.drawWithShader(b.end());
            RenderSystem.enableBlend();
        } catch (RuntimeException e) {
            failed = true;                       // the scene standing still is what is left
            com.groid.papon.PaponMod.LOG.warn("[finale] the picture could not be kept", e);
        }
    }

    private static void take() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        kept = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, kept.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(true);
    }

    /** Before the flash, and when the scene is over. */
    static void drop() {
        failed = false;
        if (kept == null) return;
        TextureTarget k = kept;
        kept = null;
        if (RenderSystem.isOnRenderThread()) k.destroyBuffers();
        else RenderSystem.recordRenderCall(k::destroyBuffers);
    }
}
