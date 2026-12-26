package com.groid.papon.client;

import com.groid.papon.boss.MariachiEntity;
import com.groid.papon.entity.WanderingPaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/**
 * What is said in a cutscene, in the bottom bar: "Papon: all of the line", from its first word to its last (2026-12-25, the user: "we dont like the hiding thing... just do it like how it
 * normally is supposed to be"). One look for every scene, the finale's too; the singer is the Maestro.
 */
public final class Captions {
    public static final int PAPON = 0xF2C14E, BAND = 0xE05A4E;

    private Captions() {}

    /** What the bar calls them. */
    public static String name(Entity e) {
        if (e instanceof MariachiEntity m) return m.getRole().singer() ? "Maestro" : "Mariachi";
        return e instanceof WanderingPaponEntity ? "Wandering Papon" : "Papon";
    }

    public static int color(Entity e) { return e instanceof MariachiEntity ? BAND : PAPON; }

    /** In a bar {@code bar} high at the foot of the picture: as large as fits in it whole (sizes of whole pixels), never over the picture. */
    public static void draw(GuiGraphics g, int w, int h, int bar, String who, int color, Component text) {
        var mc = Minecraft.getInstance();
        var font = mc.font;
        Component full = Component.literal(who + ": ").withStyle(s -> s.withColor(color)).append(text.copy().withStyle(s -> s.withColor(0xFFFFFF)));
        int px = (int) Math.max(1, mc.getWindow().getGuiScale()), n = Math.max(1, (int) (bar * 0.36F / 10 * px));
        while (n > 1 && font.split(full, (w - 24) * px / n).size() * 10 * n > (bar - 3) * px) n--;
        float size = n / (float) px;
        var rows = font.split(full, (int) ((w - 24) / size));
        float y = h - bar / 2F - (rows.size() * 10 - 2) * size / 2;
        for (var row : rows) {
            g.pose().pushPose();
            g.pose().translate(Math.round((w - font.width(row) * size) / 2 * px) / (float) px, Math.round(y * px) / (float) px, 0);
            g.pose().scale(size, size, 1);
            g.drawString(font, row, 0, 0, 0xFFFFFF, false);
            g.pose().popPose();
            y += 10 * size;
        }
    }
}
