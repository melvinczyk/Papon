package com.groid.papon.credits.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.cine.client.Cam;
import com.groid.cine.client.CineSound;
import com.groid.cine.client.ClientScenes;
import com.groid.cine.client.SceneCtx;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.PaponMod;
import com.groid.papon.credits.Credits;
import com.groid.papon.credits.PlayerStats;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.groid.papon.credits.Credits.*;

/**
 * The credits on the screen: the pack's logo and who made it, then the user's pictures on the left, oldest first, while the four players'
 * numbers count up on the right; the songs; the last picture alone. All of it by the scene's clock, over black, in units of a 240 high screen.
 */
public final class CreditsScript {
    private CreditsScript() {}

    private record Picture(ResourceLocation id, int w, int h, String date) {}

    /** The logo's frames, one under another: a frame's size, how many, ms each. */
    private record Logo(ResourceLocation id, int w, int h, int frames, int ms) {}

    private static Logo logo;                                   // (read with the pictures)
    private static final List<Picture> ALL = pictures();
    private static final int WHITE = 0xFFFFFF, GREY = 0x9A9A9A, GOLD = 0xF2B632;

    /** His last scene has just gone black: the pictures are read now, in the dark, not on the credits' first frame. */
    public static void ready() { ClientScenes.prepare(KEY); }

    public static void register() { ClientScenes.register(KEY, CreditsScript::build); }

    private static List<Picture> pictures() {
        List<Picture> out = new ArrayList<>();
        try (var in = CreditsScript.class.getResourceAsStream("/assets/papon/credits.json")) {
            DateTimeFormatter day = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
            JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), l = all.getAsJsonObject("logo");
            logo = new Logo(PaponMod.id("textures/gui/credits/" + l.get("file").getAsString() + ".png"), l.get("w").getAsInt(), l.get("h").getAsInt(), l.get("frames").getAsInt(), l.get("ms").getAsInt());
            for (var e : all.getAsJsonArray("pictures")) {
                JsonObject p = e.getAsJsonObject();
                out.add(new Picture(PaponMod.id(String.format("textures/gui/credits/%02d.jpg", out.size() + 1)), p.get("w").getAsInt(), p.get("h").getAsInt(),
                        LocalDate.parse(p.get("date").getAsString()).format(day)));
            }
        } catch (Exception e) {
            PaponMod.LOG.error("[credits] no pictures", e);
        }
        return out;
    }

    private static Storyboard build() {
        boolean[] begun = {false};
        return Storyboard.of()
                // (nothing of the world is seen: up, where there is least of it to draw)
                .shot(0, END, "credits", (c, t, k) -> new Shot(c.anchor.add(0, 150, 0), c.anchor.add(0.1, 250, 0), 70, t == 0).asExact())
                .hideMobs(c -> true)
                .hush()
                // (on the first tick there is, whichever that is: the engine's first can be its second, and a cue at 0 was then never given: no song at all; 2026-12-28)
                .every(0, 40, 1, (c, t) -> {
                    if (begun[0]) return;
                    begun[0] = true;
                    com.groid.papon.client.ScreenFade.clear();
                    com.groid.papon.client.DeathFx.songOver();
                    CineSound.ramp("papon:music.amor_eterno.b", null, time -> 1F - Cam.ramp(time, END - 12, END - 2), time -> 1F);
                })
                .preload(p -> { if (logo != null) p.textures(logo.id()); for (Picture i : ALL) p.textures(i.id()); })
                .hud(CreditsScript::hud)
                // (100 MB on the graphics card, wanted once)
                .onEnd((c, t) -> {
                    com.groid.papon.client.ScreenFade.hold(20, 10);
                    var textures = Minecraft.getInstance().getTextureManager();
                    if (logo != null) textures.release(logo.id());
                    for (Picture i : ALL) textures.release(i.id());
                });
    }

    private static void hud(SceneCtx c, GuiGraphics g, int w, int h, float partial) {
        float t = c.time(partial), s = h / 240F, wide = w / s;
        g.fill(0, 0, w, h, 0xFF000000);
        g.pose().pushPose();
        g.pose().scale(s, s, 1F);
        card(g, wide, t, Cam.ramp(t, CARD, CARD + CARD_IN) * (1F - Cam.ramp(t, CARD_END - 24, CARD_END)));
        int last = ALL.size() - 1;
        for (int i = 0; i <= last; i++) {
            float from = from(i), to = i == last ? BLACK : from(i + 1);
            if (t < from || t >= to + CROSS) continue;
            float k = i == last ? Cam.ramp(t, from, from + CROSS) * (1F - Cam.ramp(t, LAST_OUT, BLACK)) : window(t, from, to + CROSS, CROSS);
            // the last one has the whole screen
            if (i == last) picture(g, s, ALL.get(i), wide / 2F, 112, wide * 0.84F, 178, (t - from) / (to - from), k);
            else picture(g, s, ALL.get(i), wide * 0.335F, 114, wide * 0.57F, 176, (t - from) / (to - from), k);
        }
        float x = wide * 0.66F, room = wide * 0.295F;
        for (int i = 0; i < Credits.shown.size(); i++) {
            int from = from(i * PER_PLAYER), to = from((i + 1) * PER_PLAYER);
            if (t >= from && t < to) player(g, Credits.shown.get(i), x, room, t - from, window(t, from, to, 14));
        }
        g.pose().popPose();
    }

    private static float window(float t, float from, float to, float ease) { return Cam.ramp(t, from, from + ease) * (1F - Cam.ramp(t, to - ease, to)); }

    /** The pack's logo, moving as it does on its title screen, and one line beneath it. */
    private static void card(GuiGraphics g, float wide, float t, float k) {
        if (k <= 0.004F) return;
        if (logo != null) {
            float w = Math.min(288, wide * 0.8F), h = w * logo.h() / logo.w();
            int frame = (int) (t * 50 / logo.ms()) % logo.frames();
            quad(g, logo.id(), (wide - w) / 2, 106 - h / 2, w, h, 0, (float) frame / logo.frames(), 1, (frame + 1F) / logo.frames(), k);
        }
        text(g, tr("created"), wide / 2, 170, 1.5F, WHITE, k, wide * 0.9F, 0.5F);
    }

    /** Fitted in {@code bw} by {@code bh} round its middle, drawing slowly nearer inside its own edges. */
    private static void picture(GuiGraphics g, float s, Picture p, float cx, float cy, float bw, float bh, float along, float k) {
        if (k <= 0.004F) return;
        float fit = Math.min(bw / p.w(), bh / p.h()), pw = p.w() * fit, ph = p.h() * fit, x = cx - pw / 2, y = cy - ph / 2;
        float near = 0.03F * Mth.clamp(along, 0, 1.2F);        // of each side, cropped
        quad(g, p.id(), x, y, pw, ph, near, near, 1 - near, 1 - near, k);
        text(g, p.date(), cx, y + ph + 6, 0.75F, GREY, k, bw, 0.5F);
    }

    private static void quad(GuiGraphics g, ResourceLocation id, float x, float y, float w, float h, float u0, float v0, float u1, float v1, float k) {
        var m = g.pose().last().pose();
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1F, 1F, 1F, k);
        RenderSystem.setShaderTexture(0, id);
        var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, x, y + h, 0).uv(u0, v1).endVertex();
        b.vertex(m, x + w, y + h, 0).uv(u1, v1).endVertex();
        b.vertex(m, x + w, y, 0).uv(u1, v0).endVertex();
        b.vertex(m, x, y, 0).uv(u0, v0).endVertex();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(b.end());
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
    }

    private static void player(GuiGraphics g, PlayerStats p, float x, float room, float t, float k) {
        g.setColor(1F, 1F, 1F, k);
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x, 24, 0);
        PlayerFaceRenderer.draw(g, PaponMod.id("textures/gui/credits/" + p.name().toLowerCase(Locale.ROOT) + ".png"), 0, 0, 24);
        g.pose().popPose();
        g.setColor(1F, 1F, 1F, 1F);
        text(g, p.name(), x + 30, 32, 1F, GOLD, k, room - 30, 0F);
        if (p.ticks() < 0) return;                              // (never played in this world)
        List<String[]> rows = new ArrayList<>();
        float[] up = new float[8];
        for (int i = 0; i < up.length; i++) { float u = Mth.clamp((t - 16 - i * 12) / 34F, 0, 1); up[i] = 1 - (1 - u) * (1 - u) * (1 - u); }
        rows.add(new String[]{"time", time((long) (p.ticks() * up[0]))});
        rows.add(new String[]{"deaths", count(p.deaths() * up[1])});
        if (!p.killer().isEmpty()) rows.add(new String[]{"killer", mob(p.killer())});
        rows.add(new String[]{"mobs", count(p.mobs() * up[rows.size()])});
        if (p.bosses() >= 0) rows.add(new String[]{"bosses", count(p.bosses() * up[rows.size()])});
        // (the counter is in tenths of a point; a heart is two)
        rows.add(new String[]{"damage", Component.translatable("cine.papon.credits.hearts", count(p.damage() / 20.0 * up[rows.size()])).getString()});
        rows.add(new String[]{"distance", String.format(Locale.ENGLISH, "%,.1f km", p.cm() / 100000.0 * up[rows.size()])});
        for (int i = 0; i < rows.size(); i++) {
            float in = k * Cam.ramp(t, 12 + i * 12, 26 + i * 12), y = 58 + i * 21;
            text(g, tr(rows.get(i)[0]), x, y, 0.75F, GREY, in, room, 0F);
            text(g, rows.get(i)[1], x, y + 8, 1F, WHITE, in, room, 0F);
        }
    }

    private static String tr(String key) { return Component.translatable("cine.papon.credits." + key).getString(); }

    private static String count(double n) { return String.format(Locale.ENGLISH, "%,d", Math.round(n)); }

    private static String time(long ticks) {
        long min = ticks / 1200;
        return min < 60 ? min + "m" : String.format(Locale.ENGLISH, "%,dh %dm", min / 60, min % 60);
    }

    private static String mob(String id) {
        ResourceLocation at = ResourceLocation.tryParse(id);
        return at == null ? id : BuiltInRegistries.ENTITY_TYPE.getOptional(at).map(e -> e.getDescription().getString()).orElse(at.getPath().replace('_', ' '));
    }

    /** {@code align}: 0 from x on, 0.5 round it; smaller where it would not fit in {@code room}. */
    private static void text(GuiGraphics g, String s, float x, float y, float size, int colour, float k, float room, float align) {
        int a = (int) (Mth.clamp(k, 0, 1) * 255);
        if (a < 5) return;                                      // (the font draws the faintest as solid)
        var font = Minecraft.getInstance().font;
        float z = Math.min(size, room / Math.max(1, font.width(s)));
        g.pose().pushPose();
        g.pose().translate(x - font.width(s) * z * align, y + (size - z) * 4, 0);
        g.pose().scale(z, z, 1F);
        g.drawString(font, s, 0, 0, a << 24 | colour, false);
        g.pose().popPose();
    }
}
