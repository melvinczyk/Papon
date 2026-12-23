package com.groid.papon.client;

import com.groid.papon.PaponMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A fade to black and back over everything, HUD included (PaponNetwork.Fade: brought back to the Taco Truck). */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ScreenFade {
    private static long start = -1;
    private static int in, hold, out;

    private ScreenFade() {}

    private static boolean silent;

    public static void start(int fadeIn, int black, int fadeOut) {
        start(fadeIn, black, fadeOut, false);
    }

    /** {@code quiet}: all sound fades with the picture (the listener's gain), and comes back with it. */
    public static void start(int fadeIn, int black, int fadeOut, boolean quiet) {
        silent = quiet;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        start = mc.level.getGameTime();
        in = Math.max(1, fadeIn);
        hold = black;
        out = Math.max(1, fadeOut);
    }

    /** How black the screen is right now, 0..1. */
    private static float alpha(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (start < 0 || mc.level == null) return 0;
        float t = mc.level.getGameTime() - start + partial;
        if (t < 0) return 0;
        if (t < in) return t / in;
        if (t < in + hold) return 1;
        if (t < in + hold + out) return 1 - (t - in - hold) / out;
        start = -1;
        return 0;
    }

    private static boolean muted;

    /** The whole mix's gain (SoundEngine's listener), 1 = as set. */
    private static void gain(float g) {
        try {
            Object engine = net.minecraftforge.fml.util.ObfuscationReflectionHelper.getPrivateValue(
                    net.minecraft.client.sounds.SoundManager.class, Minecraft.getInstance().getSoundManager(), "f_120349_");
            Object listener = net.minecraftforge.fml.util.ObfuscationReflectionHelper.getPrivateValue(
                    net.minecraft.client.sounds.SoundEngine.class, (net.minecraft.client.sounds.SoundEngine) engine, "f_120221_");
            ((com.mojang.blaze3d.audio.Listener) listener).setGain(Math.max(0F, Math.min(1F, g)));
        } catch (Exception e) {
            silent = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (silent && start >= 0) {
            gain(1F - alpha(0F));
            muted = true;
        } else if (muted) {
            gain(1F);
            muted = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float a = alpha(event.getPartialTick());
        if (a <= 0) return;
        GuiGraphics g = event.getGuiGraphics();
        int argb = ((int) (a * 255) & 0xFF) << 24;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), argb);
    }
}
