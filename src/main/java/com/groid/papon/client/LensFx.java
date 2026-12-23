package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.List;

/**
 * The cutscenes' lens: depth of field (a close-up's crowd melts behind him) and a soft focus over everything (his swimming eyes, a whip
 * pan), one post pass (shaders/program/lens) run on the finished level before the hand clears its depth. Off under a shader pack, and for
 * good after anything goes wrong: the picture is only sharper.
 */
final class LensFx {
    private static PostChain chain;
    private static List<PostPass> passes;
    private static boolean broken;
    private static int w, h;
    private static float focus = 5, bokeh, soft;

    private LensFx() {}

    static void set(float focusBlocks, float open, float blur) {
        focus = focusBlocks;
        bokeh = open;
        soft = blur;
    }

    static void off() { bokeh = soft = 0; }

    static void render(float partial) {
        if (broken || bokeh <= 0.01F && soft <= 0.1F || !SkylineMirrors.supported()) return;
        Minecraft mc = Minecraft.getInstance();
        var main = mc.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, PaponMod.id("shaders/post/lens.json"));
                @SuppressWarnings("unchecked")
                List<PostPass> p = (List<PostPass>) ObfuscationReflectionHelper.findField(PostChain.class, "f_110009_").get(chain);
                passes = p;
                w = 0;
            }
            if (w != main.width || h != main.height) {
                w = main.width;
                h = main.height;
                chain.resize(w, h);
            }
            for (PostPass p : passes) {
                p.getEffect().safeGetUniform("Focus").set(focus);
                p.getEffect().safeGetUniform("Bokeh").set(bokeh);
                p.getEffect().safeGetUniform("Soft").set(soft);
                p.getEffect().safeGetUniform("Far").set(mc.gameRenderer.getDepthFar());
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            chain.process(partial);
        } catch (Throwable e) {
            broken = true;
            PaponMod.LOG.warn("[papon] no depth of field for the cutscenes: {}", e.toString());
        }
        main.bindWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }
}
