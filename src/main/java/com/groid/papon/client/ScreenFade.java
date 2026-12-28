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
    /** Its own clock: a world just come into begins at nought, and the black was off for its loading screen. */
    private static long ticks = 1000;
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
        // (black already: it stays so)
        boolean dark = alpha(0F) >= 1;
        in = Math.max(1, fadeIn);
        start = ticks - (dark ? in : 0);
        hold = black;
        out = Math.max(1, fadeOut);
    }

    /** A black picture has just been let go of, and the server's own black is a moment behind it: none of the world between the two. */
    public static void hold(int black, int fadeOut) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || start >= 0) return;
        silent = false;
        in = 1;
        hold = black;
        out = fadeOut;
        start = ticks - 1;
    }

    /** Whatever was waited for in the dark is on the screen now (the credits, over a black of their own). */
    public static void clear() { start = -1; }

    /** How black the screen is right now, 0..1. */
    private static float alpha(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (start < 0) return 0;
        float t = ticks - start + partial;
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
        if (Minecraft.getInstance().level == null && Minecraft.getInstance().getConnection() == null) start = -1;          // (left the game)
        if (!Minecraft.getInstance().isPaused()) ticks++;
        if (silent && start >= 0) {
            gain(1F - alpha(0F));
            muted = true;
        } else if (muted) {
            gain(1F);
            muted = false;
        }
    }

    /** "Joining world", "Loading terrain": on the way to the finale's world and back they flashed up in the middle of the black. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderScreen(net.minecraftforge.client.event.ScreenEvent.Render.Post event) {
        var s = event.getScreen();
        if (!(s instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen || s instanceof net.minecraft.client.gui.screens.ProgressScreen || s instanceof net.minecraft.client.gui.screens.GenericDirtMessageScreen)) return;
        if (alpha(event.getPartialTick()) > 0) black(event.getGuiGraphics(), 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float a = alpha(event.getPartialTick());
        if (a <= 0) return;
        black(event.getGuiGraphics(), a);
    }

    private static void black(GuiGraphics g, float a) {
        int argb = ((int) (a * 255) & 0xFF) << 24;
        // (over everything: the boss bar's name, the chat and the hotbar's items stand nearer than nought, and showed through the black)
        g.pose().pushPose();
        g.pose().translate(0, 0, 900);
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), argb);
        g.pose().popPose();
    }
}
