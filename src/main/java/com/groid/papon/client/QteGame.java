package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.network.PaponNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/**
 * One of the little games a grab of his is (2026-12-26, the user: "make the quick time events more fun and engaging"): each is what he is doing to you, not a row of letters. Timed on the real clock (it
 * stands while the game is paused). Get through it and there is one more key: hit him back with it, on its ring, and that one costs him.
 */
abstract class QteGame {
    /** (tools/gen_qte_ui.py) a sheet a phase: the taco stand, the potato, Mexico, the Day of the Dead; and that phase's boss bar (gen_boss_bars), whose trough every meter here is. */
    private static final ResourceLocation[] SHEETS = new ResourceLocation[5], BARS = new ResourceLocation[5];
    static {
        for (int i = 1; i < 5; i++) {
            SHEETS[i] = new ResourceLocation(PaponMod.MOD_ID, "textures/gui/qte_" + i + ".png");
            BARS[i] = new ResourceLocation(PaponMod.MOD_ID, "textures/gui/bar_p" + i + ".png");
        }
    }
    private static final int[] TITLE = {0, 0xFFFFC23C, 0xFFFFE58A, 0xFFFF6A48, 0xFFFF9A2E}, INK = {0, 0xFF4A1418, 0xFF4A2A18, 0xFF1E2A6A, 0xFF2A1438};
    /** Which phase's things they are drawn with (1 to 4), set as one starts. */
    static int look = 1;
    static final int REST = 0, NEXT = 1, RIGHT = 2, WRONG = 3, OFF = 4;
    /** The answer to him: how long its ring takes to close, how near it has to be. */
    private static final double ANSWER = 0.75, ANSWER_GOOD = 0.11;

    final int bossId, kind;
    final RandomSource random;
    /** Keys held down now (QteClient). */
    final Set<Integer> down = new HashSet<>();
    /** Seconds in. */
    double t;
    private long last = System.nanoTime();
    private double answerAt = -1, answered = -9;
    private boolean over, hitBack;
    /** 1 as something lands, running down: the camera's punch in, and the thing's own. */
    float kick;
    /** The same for one that got through. */
    float hurt;
    /** (dev) it plays itself for as long as this is up. */
    double auto = -1;

    QteGame(int bossId, int kind, int seed) {
        this.bossId = bossId;
        this.kind = kind;
        this.random = RandomSource.create(seed);
    }

    /** {@code dt} seconds go by. */
    abstract void go(double dt);

    abstract void press(int key);

    abstract void draw(GuiGraphics g, int cx, int cy, float pt);

    /** (dev) as a good player would. */
    abstract void play();

    /** 0..1, how it is going. */
    abstract float meter();

    /** What his body does with it (BossModel.qte), and yours: by kind. */
    abstract float[] act();

    final boolean over() { return over; }

    final boolean answering() { return answerAt >= 0; }

    /** 1 as you hit him back, running down. */
    final float answer() { return hitBack ? (float) Mth.clamp(1 - (t - answered) / 0.4, 0, 1) : 0; }

    final void advance() {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - last) / 1e9);
        last = now;
        if (Minecraft.getInstance().isPaused() || over) return;
        t += dt;
        kick = (float) Math.max(0, kick - dt * 5);
        hurt = (float) Math.max(0, hurt - dt * 3);
        if (t < auto) {
            if (answerAt < 0) play();
            else if (t >= answerAt - 0.02) key(GLFW.GLFW_KEY_SPACE);
        }
        if (over) return;
        if (answerAt < 0) go(dt);
        else if (t > answerAt + ANSWER_GOOD) done(true, 50);
    }

    final void key(int k) {
        if (over) return;
        if (answerAt < 0) {
            press(k);
            return;
        }
        if (k != GLFW.GLFW_KEY_SPACE || t < answerAt - 0.45) return;
        hitBack = Math.abs(t - answerAt) <= ANSWER_GOOD;
        answered = t;
        if (hitBack) {
            kick = 1;
            sound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT, 0.7F, 1);
        }
        done(true, hitBack ? 100 : 50);
    }

    /** He has not got you: now hit him. */
    final void through() {
        if (answerAt >= 0 || over) return;
        answerAt = t + ANSWER;
        sound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 1.5F, 0.5F);
    }

    final void lost() { done(false, Math.round(meter() * 100)); }

    private void done(boolean won, int score) {
        if (over) return;
        over = true;
        PaponNetwork.qteResult(bossId, kind, won, score);
    }

    /** One that landed right, or one that got through to you. */
    final void good(int n) {
        kick = 1;
        PaponNetwork.qteInput(bossId, n, true);
    }

    final void bad(int n) {
        hurt = 1;
        PaponNetwork.qteInput(bossId, n, false);
    }

    final void render(GuiGraphics g, int cx, int cy, float pt) {
        int x = cx + (hurt > 0 ? (int) ((random.nextFloat() - 0.5F) * 10 * hurt) : 0);
        if (answerAt < 0) {
            draw(g, x, cy, pt);
            return;
        }
        float left = (float) Mth.clamp((answerAt - t) / ANSWER, 0, 1);
        boolean now = Math.abs(answerAt - t) < ANSWER_GOOD;
        // his own thing, turned round on him
        sprite(g, x + 96 * (1 - left * left) - 150, cy, 144, 32, 48, 48, 1.9F, 180 - 60 * left, 1);
        ring(g, x, cy, 1.7F + (now ? 0.12F : 0));
        close(g, x, cy, 1.7F + 2.6F * left);
        key(g, x, cy, now ? RIGHT : NEXT, "SPACE", now ? 1.6F : 1.45F, true);
    }

    // ------------------------------------------------------------------ to draw with

    /** A piece of the sheet about a point, turned (degrees) and see-through. */
    static void sprite(GuiGraphics g, float x, float y, int u, int v, int w, int h, float scale, float turn, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1, 1, 1, alpha);
        g.pose().translate(-w / 2F, -h / 2F, 0);
        g.blit(SHEETS[look], 0, 0, u, v, w, h);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    static void key(GuiGraphics g, float x, float y, int state, String name, float scale, boolean wide) {
        sprite(g, x, y, wide ? 72 * (state % 2) : 24 * state, wide ? 24 + 24 * (state / 2) : 0, wide ? 72 : 24, 24, scale, 0, 1);
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(x + 0.5F * scale, y - (look == 4 ? 0 : 1) * scale, 1);
        float s = scale * (look == 4 ? 0.95F : 1.1F);
        g.pose().scale(s, s, 1);
        g.drawString(font, name, -font.width(name) / 2, -4, state == OFF ? 0xFFB8AEA2 : INK[look], false);
        g.pose().popPose();
    }

    /** Where a thing has to be, and what closes on it. */
    static void ring(GuiGraphics g, float x, float y, float scale) { sprite(g, x, y, 144, 80, 64, 64, scale, 0, 1); }

    static void close(GuiGraphics g, float x, float y, float scale) { sprite(g, x, y, 0, 128, 64, 64, scale, 0, 1); }

    static void life(GuiGraphics g, float x, float y, boolean left) { sprite(g, x, y, left ? 120 : 136, 0, 16, 16, 1.2F, 0, 1); }

    static int color() { return TITLE[look]; }

    /** What hangs across the top of it all: the stand's awning, fries on a string, papel picado. */
    static void garland(GuiGraphics g, int w, float y, float scale, double time) {
        float wide = 128 * scale;
        int n = (int) Math.ceil(w / wide / 2) + 1;
        for (int i = -n; i <= n; i++) sprite(g, w / 2F + i * wide, y + 14 * scale, 0, 96, 128, 28, scale, 0, 1);
    }

    /** What this one is called, big, slammed in ({@code in} 1 to 0). */
    static void title(GuiGraphics g, int kind, float x, float y, float scale) {
        String own = "qte.papon.title." + kind + "." + look;
        text(g, Component.translatable(net.minecraft.client.resources.language.I18n.exists(own) ? own : "qte.papon.title." + kind).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, scale, TITLE[look]);
    }

    static void text(GuiGraphics g, Component c, float x, float y, float scale, int color) {
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, -font.width(c) / 2, -4, color, true);
        g.pose().popPose();
    }

    /** A meter: this phase's boss bar, small, filled to {@code k}; {@code bad}: it throbs. */
    static void bar(GuiGraphics g, float cx, float cy, float k, float scale, boolean bad) {
        float beat = bad ? 0.65F + 0.35F * Mth.sin(System.nanoTime() / 6e7F) : 1;
        int f = (int) (System.nanoTime() / 140_000_000L % 4), run = (int) (System.nanoTime() / 60_000_000L % 32);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-142, -24, 0);
        RenderSystem.enableBlend();
        g.blit(BARS[look], 0, 0, 0F, 0F, 288, 40, 288, 256);
        g.setColor(1, beat, beat, 1);
        g.blit(BARS[look], 40, 19, 32F - run, 40F + 10 * f, (int) (204 * Mth.clamp(k, 0, 1)), 10, 288, 256);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    /** Your own face. */
    static void you(GuiGraphics g, float x, float y, float scale, float turn) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(scale, scale, 1);
        net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, p.getSkinTextureLocation(), -4, -4, 8);
        g.pose().popPose();
    }

    static void sound(SoundEvent s, float pitch, float volume) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume)); }
}
