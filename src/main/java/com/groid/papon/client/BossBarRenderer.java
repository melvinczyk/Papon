package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chef Papon's boss bars, drawn in place of the vanilla one, a bar of its own for each phase: pixel art, a texel to a GUI pixel
 * (2026-12-22; textures/gui/bar_p1.png to bar_p4.png, tools/gen_boss_bars.py: the sheets' layout is described there). His face on
 * each is the front of his own head in that phase's skin.
 * <ul>
 *   <li>phase one, El Calvo: a taco filled with salsa, a tortilla chip scooping at its edge; his face on a talavera plate</li>
 *   <li>phase two, El Papa Horneado: a baked potato in foil under papel picado, melted butter; his face in a fan of fries</li>
 *   <li>phase three, Para Siempre: gold and crimson enamel, divine fire; the god on a sun stone whose rays turn</li>
 *   <li>phase four, the Final Guardian: obsidian and bone, cempasuchil, candles; marigold fire with the dead's light at its edge,
 *   petals falling off it; his calavera in his penacho; the stage breaks marked with bones</li>
 * </ul>
 * Every one of them shows what the last hits took (a pale trail that drains after a moment), flashes and shakes its medallion
 * as he is hit, and pulses as he nears his end.
 */
public final class BossBarRenderer {
    private static final ResourceLocation[] SHEETS = {null, PaponMod.id("textures/gui/bar_p1.png"), PaponMod.id("textures/gui/bar_p2.png"),
            PaponMod.id("textures/gui/bar_p3.png"), PaponMod.id("textures/gui/bar_p4.png")};
    /** The sheets' size, the frame's, and the channel (the fill's place) in it. */
    private static final int SW = 288, SH = 256, FRAME_H = 40, CH_X = 40, CH_Y = 19, CH_W = 204, CH_H = 10;
    /** The fill's scroll, texels a tick, by phase. */
    private static final float[] SCROLL = {0, 0.4F, 0.35F, 1.2F, 0.6F};
    /** Phase four's wicks, on the frame. */
    private static final int[][] WICKS = {{249, 12}, {256, 5}, {264, 17}};
    /** Phase four's stage breaks (PaponBossEntity.p4Stage), on a bar that is its own quarter of his health and nothing else. */
    private static final float[] P4_STAGES = {0.17F / 0.25F, 0.085F / 0.25F};

    /** Per bar: the trail's level, how long it holds, the hit flash, the last level seen, the last frame's clock. */
    private static final class Track {
        float lag = 1, hold, flash, last = -1;
        /** When this phase's bar came up (the real clock): it arrives over INTRO ms. */
        long introAt;
        long at = Util.getMillis();
        int phase;
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    private record Petal(float x, float y, float vx, float vy, float spin, long born) {}

    private static final List<Petal> PETALS = new ArrayList<>();

    private BossBarRenderer() {}

    public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bar = event.getBossEvent();
        if (!(bar.getName().getContents() instanceof TranslatableContents tc) || !tc.getKey().startsWith(PaponBossEntity.BAR_KEY)) return;
        event.setCanceled(true);
        String key = tc.getKey();
        int phase = key.endsWith("phase4") ? 4 : key.endsWith("phase3") ? 3 : key.endsWith("phase2") ? 2 : 1;
        GuiGraphics g = event.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int y = event.getY();
        float progress = Mth.clamp(bar.getProgress(), 0, 1);
        long time = mc.level == null ? 0 : mc.level.getGameTime();
        float partial = mc.getFrameTime();
        Track tr = TRACKS.computeIfAbsent(bar.getId(), k -> new Track());
        track(tr, progress, phase);
        event.setIncrement(54);
        drawPhase(g, mc, bar, tr, phase, cx, y, progress, time + partial);
        if (phase == 4 && drawRift(g, mc, cx, y + 53, time + partial, partial)) event.setIncrement(68);
    }

    /**
     * El Gigante's time (2026-10-06, the user: "a natural timer for his spawning that the player can see"): under the guardian's
     * bar while it is up, a thin bar of the rift it came through, burning down, the dead's blue going violet and then red and
     * pulsing as it closes; "dragged under" as the dead take it back. Its ring on the floor is the same clock.
     */
    private static boolean drawRift(GuiGraphics g, Minecraft mc, int cx, int y, float t, float partial) {
        if (mc.level == null || mc.player == null) return false;
        com.groid.papon.boss.SpiritGiantEntity giant = mc.level.getEntitiesOfClass(com.groid.papon.boss.SpiritGiantEntity.class,
                mc.player.getBoundingBox().inflate(160), e -> e.portalLeft(0) >= 0 && (e.act() != com.groid.papon.boss.SpiritGiantEntity.SINK
                        || e.actTime(0) < com.groid.papon.boss.SpiritGiantEntity.DRAG_SHUT)).stream().findFirst().orElse(null);
        if (giant == null) return false;
        float left = giant.portalLeft(partial);
        boolean drag = giant.act() == com.groid.papon.boss.SpiritGiantEntity.SINK;
        int w = 150, h = 4;
        int x0 = cx - w / 2;
        int col = left > 0.5F ? 0x3CD6FF : left > 0.2F ? 0xAA50FF : 0xFF3048;
        float pulse = left <= 0.2F || drag ? 0.5F + 0.5F * Mth.sin(t * (drag ? 0.9F : 0.45F + (0.2F - left) * 3F)) : 1F;
        String label = drag ? "EL GIGANTE \u2014 dragged under" : "EL GIGANTE \u2014 the rift closes";
        int tw = mc.font.width(label);
        g.pose().pushPose();
        g.pose().translate(cx - tw * 0.35F, y, 0);
        g.pose().scale(0.7F, 0.7F, 1);
        g.drawString(mc.font, label, 0, 0, drag ? 0xD9B8FF : 0xC8E8FF, true);
        g.pose().popPose();
        int by = y + 8;
        g.fill(x0 - 1, by - 1, x0 + w + 1, by + h + 1, 0xC0100818);
        int fillW = Math.round(w * left);
        if (fillW > 0) {
            int a = (int) (180 + 75 * pulse);
            g.fill(x0, by, x0 + fillW, by + h, (a << 24) | col);
            g.fill(x0, by, x0 + fillW, by + 1, ((a / 2) << 24) | 0xFFFFFF);
        }
        // the burning edge
        if (fillW > 0 && !drag) g.fill(x0 + fillW - 1, by - 1, x0 + fillW + 1, by + h + 1, 0xFFFFE6C0);
        return true;
    }

    /** The trail and the flash, on the real clock (frame-rate free): it holds 0.7 s after a hit, then drains. */
    private static void track(Track tr, float progress, int phase) {
        long now = Util.getMillis();
        float dt = Math.min(0.25F, (now - tr.at) / 1000F);
        tr.at = now;
        if (tr.last < 0 || tr.phase != phase) {
            tr.lag = progress;
            tr.last = progress;
            tr.phase = phase;
            tr.introAt = now;
        }
        if (progress < tr.last - 1e-4F) {
            tr.flash = Math.min(1F, tr.flash + 0.6F + (tr.last - progress) * 20);
            tr.hold = 0.7F;
        }
        tr.last = progress;
        if (progress > tr.lag) tr.lag = progress;
        if (tr.hold > 0) tr.hold -= dt;
        else tr.lag = Math.max(progress, tr.lag - dt * 0.35F);
        tr.flash = Math.max(0, tr.flash - dt * 3.5F);
    }

    // ------------------------------------------------------------------ the bar

    /** How long a new phase's bar takes to arrive, ms. */
    private static final float INTRO = 1500F;

    /**
     * (2026-10-06) Each phase's bar arrives with its form: the frame flashing white and settling, the medallion slammed in from
     * oversized with a quarter turn (overshooting, the way he lands), the fill sweeping up from empty to his health.
     */
    private static void drawPhase(GuiGraphics g, Minecraft mc, LerpingBossEvent bar, Track tr, int phase, int cx, int y, float progress, float t) {
        ResourceLocation tex = SHEETS[phase];
        float intro = Mth.clamp((Util.getMillis() - tr.introAt) / INTRO, 0, 1);
        float sweepIn = intro >= 1 ? 1 : smoothstep(Mth.clamp((intro - 0.22F) / 0.6F, 0, 1));
        progress *= sweepIn;
        int fx = cx - 128, fy = y + 10;
        int chX = fx + CH_X, chY = fy + CH_Y;
        int w = progress <= 0 ? 0 : Math.max(1, Math.round(CH_W * progress)), lagW = Math.round(CH_W * tr.lag);
        int frame = (int) (t / 3) & 3;
        float low = progress < 0.12F ? 0.5F + 0.5F * Mth.sin(t * 0.35F) : 0;
        RenderSystem.enableBlend();
        // the light round the god and the guardian, breathing (behind everything)
        if (phase >= 3) {
            float br = 0.55F + 0.45F * Mth.sin(t * 0.08F);
            gradientBand(g, chX - 6, chY - 12, chX + CH_W + 6, chY + CH_H + 12, phase == 3 ? 0xFF3A28 : 0x7A3CFF, (int) (60 * br + 70 * tr.flash));
        }
        g.blit(tex, fx, fy, 0, 0, SW, FRAME_H, SW, SH);
        if (intro < 0.4F) fillRect(g, chX - 8, chY - 6, chX + CH_W + 8, chY + CH_H + 6, 0xFFFFFF, (int) (210 * (1 - intro / 0.4F)));
        // the trail of the last hits, then the fill over it
        if (lagW > w && intro >= 1) fillRect(g, chX + w, chY, chX + lagW, chY + CH_H, trail(phase), (int) (200 * Math.min(1, 0.55F + tr.hold)));
        if (w > 0) {
            g.blit(tex, chX, chY, (int) (t * SCROLL[phase]) & 31, 40 + frame * CH_H, w, CH_H, SW, SH);
            // a sheen sweeping along it every few seconds, the flash of a hit over it
            int sweep = (int) ((t % 70) / 70F * (CH_W + 40)) - 20;
            int s0 = Math.max(0, sweep), s1 = Math.min(w, sweep + 10);
            if (s1 > s0) fillRect(g, chX + s0, chY + 1, chX + s1, chY + CH_H - 1, 0xFFFFFF, 34);
            if (tr.flash > 0) fillRect(g, chX, chY, chX + w, chY + CH_H, 0xFFFFFF, (int) (150 * tr.flash));
            if (low > 0) fillRect(g, chX, chY, chX + w, chY + CH_H, phase == 4 ? 0xFF2050 : 0xFF2020, (int) (90 * low));
        }
        // phase four: the stage breaks, a bone at each, broken once it is passed
        if (phase == 4) for (float k : P4_STAGES) g.blit(tex, chX + Math.round(CH_W * k) - 1, chY - 2, progress > k ? 140 : 146, 80, 3, 14, SW, SH);
        tip(g, tex, phase, chX, w, chY, t, frame);
        // the medallion, shaken by a hit
        float shake = tr.flash * 1.6F;
        int mx = fx + 20 + Math.round(Mth.sin(t * 7.1F) * shake), my = fy + 24 + Math.round(Mth.cos(t * 8.3F) * shake);
        // its arrival: down from oversized, a quarter turn, overshooting and settling
        float land = intro >= 1 ? 1 : backOut(Mth.clamp(intro / 0.45F, 0, 1));
        float mScale = 1 + 0.9F * (1 - land), mTurn = 90 * (1 - land);
        if (intro < 0.45F) gradientBand(g, mx - 30, my - 30, mx + 30, my + 30, phase == 1 ? 0xFFE6C0 : phase == 2 ? 0xFFC060 : phase == 3 ? 0xFF4030 : 0x7A3CFF,
                (int) (160 * (1 - intro / 0.45F)));
        g.pose().pushPose();
        g.pose().translate(mx, my, 0);
        if (mTurn > 0.01F) g.pose().mulPose(Axis.ZP.rotationDegrees(mTurn));
        g.pose().scale(mScale, mScale, 1);
        if (phase == 3) {
            // the sun's rays behind the disc, turning: eight drawn steps of one ray's spacing
            int k = (int) (t / 5) & 7;
            g.blit(tex, -26, -26, (k & 3) * 52, 128 + (k >> 2) * 52, 52, 52, SW, SH);
        }
        g.blit(tex, -24, -24, 0, 80, 48, 48, SW, SH);
        if (phase == 4) {
            // the light of the dead along its edge, breathing
            RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(0.35F + 0.35F * Mth.sin(t * 0.09F) + 0.3F * tr.flash, 0, 1));
            g.blit(tex, -24, -24, 48, 80, 48, 48, SW, SH);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
        g.pose().popPose();
        if (phase == 4) for (int i = 0; i < WICKS.length; i++) g.blit(tex, fx + WICKS[i][0] - 3, fy + WICKS[i][1] - 8, 96 + (frame + i & 3) * 8, 96, 7, 9, SW, SH);
        drawName(g, mc.font, bar.getName().getString(), phase, cx, y - 1, t);
        RenderSystem.disableBlend();
    }

    /** What rides the fill's edge, kept inside the channel: one, the chip; two, the melt and a glint; three and four, fire licking ahead (four's petals too). */
    private static void tip(GuiGraphics g, ResourceLocation tex, int phase, int chX, int w, int y, float t, int frame) {
        if (w <= 0) return;
        int x = chX + w, room = CH_W - w;
        if (phase == 1) {
            g.blit(tex, x - 8, y - 6 + (frame == 1 || frame == 2 ? 1 : 0), 96, 80, 14, 15, SW, SH);
            return;
        }
        if (phase == 2) {
            if (room > 0) g.blit(tex, x, y, 96, 80, Math.min(4, room), 10, SW, SH);
            g.blit(tex, Math.min(x - 4, chX + CH_W - 10), y - 1, 104 + frame * 9, 80, 9, 9, SW, SH);
            return;
        }
        if (room > 0) g.blit(tex, x, y - 1, 96 + frame * 10, 80, Math.min(9, room), 12, SW, SH);
        if (phase != 4) return;
        long now = Util.getMillis();
        if (PETALS.size() < 14 && Math.random() < 0.06) {
            PETALS.add(new Petal(x, y + (float) Math.random() * CH_H, (float) (Math.random() - 0.7) * 6, 8 + (float) Math.random() * 6,
                    (float) (Math.random() - 0.5) * 300, now));
        }
        PETALS.removeIf(p -> now - p.born > 1600);
        for (Petal p : PETALS) {
            float s = (now - p.born) / 1000F;
            RenderSystem.setShaderColor(1, 1, 1, 1 - s / 1.6F);
            g.blit(tex, Math.round(p.x + p.vx * s + Mth.sin(s * 5 + p.spin) * 2) - 2, Math.round(p.y + p.vy * s * (1 + s)) - 1,
                    96 + ((int) (s * 6 + Math.abs(p.spin)) & 3) * 6, 110, 4, 3, SW, SH);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static float smoothstep(float k) { return k * k * (3 - 2 * k); }

    /** Overshoots a little past 1 and settles (an ease-out-back). */
    private static float backOut(float k) {
        float c = 1.9F, u = k - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    /** The trail's colour: what is left of the hit, pale. */
    private static int trail(int phase) {
        return switch (phase) {
            case 1 -> 0xFFD8B8;
            case 2 -> 0xFFF0C0;
            case 3 -> 0xFFE9A8;
            default -> 0xB8FFE4;
        };
    }

    /**
     * The name over the bar, set in two parts (the lang key's "Name, epithet"): one and two, gold and bold, the epithet orange; three,
     * spaced capitals in pale gold, the epithet crimson; four, spaced capitals in bone, the epithet marigold, a breath of the
     * dead's light behind it.
     */
    private static void drawName(GuiGraphics g, Font font, String full, int phase, int cx, int y, float t) {
        int comma = full.indexOf(", ");
        String name = comma < 0 ? full : full.substring(0, comma), epithet = comma < 0 ? "" : full.substring(comma + 2);
        boolean caps = phase >= 3;
        if (caps) name = name.toUpperCase(java.util.Locale.ROOT);
        int spacing = phase <= 2 ? 0 : 1;
        int nameCol = phase <= 2 ? 0xFFD45A : phase == 3 ? 0xFFE9A8 : 0xF2E6C8;
        int epiCol = phase == 1 ? 0xFF6A48 : phase == 2 ? 0xFF9A3C : phase == 3 ? 0xFF4A5A : 0xFFA030;
        Style bold = Style.EMPTY.withBold(true);
        int nameW = spacedWidth(font, name, bold, spacing);
        float epiScale = 0.8F;
        int sep = epithet.isEmpty() ? 0 : 6;
        int epiW = epithet.isEmpty() ? 0 : Math.round(font.width(Component.literal(epithet).withStyle(Style.EMPTY.withItalic(true))) * epiScale);
        int x = cx - (nameW + sep + epiW) / 2;
        drawSpaced(g, font, name, bold, spacing, x, y, nameCol);
        if (!epithet.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x + nameW + sep, y + 1.6F, 0);
            g.pose().scale(epiScale, epiScale, 1);
            g.drawString(font, Component.literal(epithet).withStyle(Style.EMPTY.withItalic(true)), 0, 0, epiCol, true);
            g.pose().popPose();
            fillRect(g, x + nameW + 2, y + 3.5F, x + nameW + 3.5F, y + 5, epiCol, 200);
        }
    }

    private static int spacedWidth(Font font, String s, Style style, int spacing) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) w += font.width(Component.literal(String.valueOf(s.charAt(i))).withStyle(style)) + (i > 0 ? spacing : 0);
        return w;
    }

    private static void drawSpaced(GuiGraphics g, Font font, String s, Style style, int spacing, int x, int y, int col) {
        for (int i = 0; i < s.length(); i++) {
            Component c = Component.literal(String.valueOf(s.charAt(i))).withStyle(style);
            g.drawString(font, c, x, y, col, true);
            x += font.width(c) + spacing;
        }
    }

    /** A filled rectangle at fractional GUI coordinates, colour {@code rgb} at {@code alpha}. */
    private static void fillRect(GuiGraphics g, float x0, float y0, float x1, float y1, int rgb, int alpha) {
        if (alpha <= 0 || x1 <= x0) return;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().scale((x1 - x0) / 64F, (y1 - y0) / 64F, 1);
        g.fill(0, 0, 64, 64, (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF));
        g.pose().popPose();
    }

    /** A soft band of light round the bar: fading out above and below its middle. */
    private static void gradientBand(GuiGraphics g, float x0, float y0, float x1, float y1, int rgb, int alpha) {
        float mid = (y0 + y1) / 2;
        int c = (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF), clear = rgb & 0xFFFFFF;
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().scale((x1 - x0) / 64F, (mid - y0) / 64F, 1);
        g.fillGradient(0, 0, 64, 64, clear, c);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(x0, mid, 0);
        g.pose().scale((x1 - x0) / 64F, (y1 - mid) / 64F, 1);
        g.fillGradient(0, 0, 64, 64, c, clear);
        g.pose().popPose();
    }
}
