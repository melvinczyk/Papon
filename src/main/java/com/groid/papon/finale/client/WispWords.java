package com.groid.papon.finale.client;

import com.groid.papon.finale.Texts;
import com.groid.papon.finale.Wisps;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the Wisps say, over their heads (2026-12-23, the user: "have the text be above their heads exactly the way they talk in game, not as subtitles"): Groid World's own bubble
 * (wisp/client/WispRenderer.bubble: the same numbers), its words coloured by the mod itself when it is there (WispText.style) and its keywords wiggling. Seen from further than it is
 * in the game it grows with the distance, so it can always be read; close to it is kept inside the picture. tools/finale_animatic.py draws the same.
 */
final class WispWords {
    private WispWords() {}

    /** WispColor's fills, in {@link Wisps.W}'s order; the borders are {@link Wisps.W#rim}. */
    private static final int[] FILL = {0x0A3C1C, 0x240A3C, 0x3C0A0A, 0x0A2E30};
    /** WispText.KEY: a keyword wiggles. */
    private static final int KEY = 0xFFD54A;
    private static final Map<String, Component> STYLED = new HashMap<>();

    static void drop() { STYLED.clear(); }

    static void draw(float t, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        boolean any = false;
        for (Texts.Say s : Texts.ALL) {
            if (!s.over() || t < s.at() || t >= s.until()) continue;
            for (Wisps.W w : Wisps.W.values()) {
                if (!s.by(w) || !Wisps.shown(w, t)) continue;
                bubble(w, s, t, pose, buffers, cam);
                any = true;
            }
        }
        if (any) buffers.endBatch();
    }

    private static Component styled(String said) {
        return STYLED.computeIfAbsent(said, k -> {
            try {
                return (Component) Class.forName("com.groid.cinematics.wisp.WispText").getMethod("style", String.class).invoke(null, k);
            } catch (ReflectiveOperationException | LinkageError x) {
                return Component.literal(k);
            }
        });
    }

    private static void bubble(Wisps.W w, Texts.Say s, float t, PoseStack ps, MultiBufferSource buffers, Vec3 cam) {
        float age = t - s.at(), a = Math.min(1F, age / 6F) * Mth.clamp((s.until() - t) / 8F, 0F, 1F);
        if (a <= 0.03F) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        List<FormattedCharSequence> lines = font.split(styled(Component.translatable(s.key()).getString()), 150);
        int width = 0;
        for (FormattedCharSequence l : lines) width = Math.max(width, font.width(l));
        float pad = 5F, lh = 10F, bw = width + pad * 2, bh = lines.size() * lh + pad * 2 - 2F;
        float pop = 1F + 0.12F * (float) Math.sin(Math.min(1F, age / 6F) * Math.PI);
        float fov = OfrendaCamera.shot(t).fov();
        Vec3 at = Wisps.at(w, t).add(0, 0.85 + s.lift(w), 0), off = at.subtract(cam);
        var lens = mc.gameRenderer.getMainCamera();
        double deep = off.dot(new Vec3(lens.getLookVector()));
        if (deep < 0.2) return;
        double grown = Texts.grown(deep, fov), half = deep * Math.tan(Math.toRadians(fov / 2)), px = Texts.PIXEL * grown / half;
        // all of it in the picture: under the upper black bar, off the sides
        double up = off.dot(new Vec3(lens.getUpVector())) / half, across = -off.dot(new Vec3(lens.getLeftVector())) / half, side = (double) mc.getWindow().getWidth() / mc.getWindow().getHeight() - 0.03 - (bw / 2 + 1) * px;
        at = at.add(new Vec3(lens.getUpVector()).scale(Math.min(0, Texts.TOP - (bh + 9) * px - up) * half)).add(new Vec3(lens.getLeftVector()).scale((across - Mth.clamp(across, -side, side)) * half));
        ps.pushPose();
        ps.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        ps.mulPose(mc.gameRenderer.getMainCamera().rotation());
        float k = (float) (Texts.PIXEL * grown) * pop;
        ps.scale(-k, -k, k);
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackgroundSeeThrough());
        int x0 = Math.round(-bw / 2F), x1 = Math.round(bw / 2F), y1 = -8, y0 = Math.round(y1 - bh);
        int border = ((int) (a * 235) << 24) | w.rim, fill = ((int) (a * 225) << 24) | FILL[w.ordinal()];
        rounded(vc, m, x0 - 1, y0 - 1, x1 + 1, y1 + 1, border, 0F);
        rounded(vc, m, x0, y0, x1, y1, fill, -0.01F);
        quad(vc, m, -3, y1 + 1, 3, y1 + 1, 0, y1 + 7, 0, y1 + 7, border, 0F);
        quad(vc, m, -2, y1, 2, y1, 0, y1 + 5, 0, y1 + 5, fill, -0.01F);
        int text = ((int) (a * 255) << 24) | 0xFFFFFF;
        Matrix4f tm = new Matrix4f(m).translate(0F, 0F, -0.03F);
        for (int i = 0; i < lines.size(); i++) {
            float[] x = {-font.width(lines.get(i)) / 2F};
            float y = y0 + pad + i * lh;
            int[] n = {0};
            lines.get(i).accept((idx, style, cp) -> {
                boolean key = style.getColor() != null && style.getColor().getValue() == KEY;
                var one = FormattedCharSequence.codepoint(cp, style);
                font.drawInBatch(one, x[0], y + (key ? (float) Math.sin(t * 0.45F + n[0] * 0.8F) * 1.3F : 0F), text, false, tm, buffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
                x[0] += font.width(one);
                n[0]++;
                return true;
            });
        }
        ps.popPose();
    }

    private static void rounded(VertexConsumer vc, Matrix4f m, int x0, int y0, int x1, int y1, int color, float z) {
        quad(vc, m, x0 + 1, y0, x1 - 1, y0, x1 - 1, y1, x0 + 1, y1, color, z);
        quad(vc, m, x0, y0 + 1, x1, y0 + 1, x1, y1 - 1, x0, y1 - 1, color, z);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int color, float z) {
        vc.vertex(m, ax, ay, z).color(color).uv2(0xF000F0).endVertex();
        vc.vertex(m, dx, dy, z).color(color).uv2(0xF000F0).endVertex();
        vc.vertex(m, cx, cy, z).color(color).uv2(0xF000F0).endVertex();
        vc.vertex(m, bx, by, z).color(color).uv2(0xF000F0).endVertex();
    }
}
