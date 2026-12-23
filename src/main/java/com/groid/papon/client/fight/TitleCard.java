package com.groid.papon.client.fight;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A name slammed on (2026-12-22; the finale's own cards, OfrendaScript.title): not vanilla's two centred lines over his face but a plate
 * driven in from the left under the picture, the name big on it, a rule in the act's colour, his billing over it. In a scene or in the
 * fight alike (PaponNetwork.Card): the plate shoots in, the name lands a beat after it and rings, it holds, it is wiped off to the left.
 */
public final class TitleCard {
    private TitleCard() {}

    private static String key = "";
    private static long from;
    private static int stay;

    public static void show(String k, int ticks) {
        key = k;
        stay = ticks;
        from = Util.getMillis();
    }

    /** The act's colour: the taco truck's red, the show's gold, crimson, the dead's jade. */
    private static int accent(String k) {
        return k.endsWith("guardian") ? 0x3FE0A0 : k.endsWith("para_siempre") || k.endsWith("supernova") || k.endsWith("god") ? 0xFF3040 : k.endsWith("fraud") ? 0xFF5A3C : 0xFFC43C;
    }

    public static void render(GuiGraphics g, int w, int h) {
        if (key.isEmpty()) return;
        float t = (Util.getMillis() - from) / 50F, out = Mth.clamp((t - stay) / 7F, 0, 1);
        if (out >= 1) {
            key = "";
            return;
        }
        var font = Minecraft.getInstance().font;
        Component name = Component.translatable(key).withStyle(ChatFormatting.BOLD), part = Component.translatable(key + ".subtitle");
        // the plate first (5 ticks), the name lands on it at 4, over-size, and settles; the billing slides in after
        float plate = 1 - (float) Math.pow(1 - Mth.clamp(t / 5F, 0, 1), 3), land = Mth.clamp((t - 3) / 4F, 0, 1), bill = Mth.clamp((t - 9) / 6F, 0, 1);
        float wipe = out * out * out, a = 1 - out * 0.6F;
        float big = Math.min(h / 6.6F / 9F, w * 0.62F / font.width(name)), small = Math.max(1, h / 19F / 9F);
        int color = accent(key), y = (int) (h * 0.735F), half = (int) (6.4F * big), rule = Math.max(1, h / 110);
        float x = w / 15F, right = x + font.width(name) * big + h / 12F;
        float shift = -(right + 20) * (1 - plate) - (right + 20) * wipe;
        int alpha = (int) (a * 255);
        g.pose().pushPose();
        g.pose().translate(shift, 0, 0);
        // a plate with a raked end
        for (int i = 0; i < 2 * half; i += 2) {
            int r = (int) (right + (half - i) * 0.35F);
            g.fill(-4, y - half + i, r, y - half + i + 2, (int) (178 * a) << 24 | 0x0B080C);
        }
        g.fill(-4, y + half, (int) (right - half * 0.35F), y + half + rule, alpha << 24 | color);
        g.fill(0, y - half, Math.max(2, h / 90), y + half, alpha << 24 | color);
        if (land > 0) {
            float over = 1 + 0.55F * (1 - land) * (1 - land), ring = t > 7 && t < 15 ? (float) Math.sin((t - 7) * 2.6) * (15 - t) / 8F * big * 0.35F : 0;
            text(g, name, x + ring, y - 4F * big * over, big * over, (int) (alpha * land) << 24 | 0xFFFFFF);
            if (t < 11) g.fill(-4, y - half, (int) right, y + half, (int) (150 * Math.max(0, 1 - Math.abs(t - 7) / 4F)) << 24 | 0xFFFFFF);
        }
        if (bill > 0) text(g, part, x + (1 - bill) * -h / 10F, y - half - 10.5F * small, small, Math.max(4, (int) (alpha * bill)) << 24 | color);
        g.pose().popPose();
    }

    private static void text(GuiGraphics g, Component c, float x, float y, float scale, int argb) {
        if ((argb >>> 24) < 5) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(Minecraft.getInstance().font, c, 0, 0, argb, true);
        g.pose().popPose();
    }
}
