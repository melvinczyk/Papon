package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

/** Draws the name that is up ({@link TitleCard}), over the letterbox, along the foot of the picture. */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TitleCards {
    private TitleCards() {}

    private static final float SHEET_W = 512, SHEET_H = 256;
    private static String card;
    private static int ticks;
    /** Its foot, down the picture: on the bar in a cutscene, clear of the hearts out of one. */
    private static float foot, footO;

    public static void start(String name) {
        if (!TitleCard.LENGTH.containsKey(name)) return;
        card = name;
        ticks = 0;
        foot = footO = seat();
    }

    private static float seat() { return Cinematic.isActive() ? 0.885F : 0.80F; }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || card == null || mc.isPaused()) return;
        footO = foot;
        foot += (seat() - foot) * 0.3F;
        if (mc.level == null || ++ticks >= TitleCard.LENGTH.get(card)) card = null;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onGui(RenderGuiEvent.Post event) {
        if (card == null) return;
        GuiGraphics g = event.getGuiGraphics();
        float t = ticks + event.getPartialTick();
        List<TitleCard.Q> all = TitleCard.at(card, t);
        if (all.isEmpty()) return;
        var window = event.getWindow();
        float k = (float) (TitleCard.scale(card, window.getWidth()) / window.getGuiScale());
        int w = g.guiWidth(), h = g.guiHeight();
        float bottom = h * Mth.lerp(event.getPartialTick(), footO, foot);
        int dark = (int) (255 * TitleCard.shade(card, t)) << 24;
        if (dark != 0) {
            int y0 = (int) (bottom - (TitleCard.height(card) + 20) * k), y1 = (int) (y0 + 55 * k), foot = Cinematic.isActive() ? h - Math.round(h * 0.11F * Cinematic.bars(event.getPartialTick())) : h;
            g.fillGradient(0, y0, w, Math.min(y1, foot), 0, dark);
            if (foot > y1) g.fill(0, y1, w, foot, dark);
        }
        g.flush();
        TitleCard.Sheet sheet = TitleCard.sheet(card);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(w / 2F, bottom - TitleCard.height(card) * k, 0);
        pose.scale(k, k, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, PaponMod.id("textures/gui/title_" + card + ".png"));
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        for (TitleCard.Q q : all) {
            TitleCard.Piece p = sheet.pieces().get(q.piece());
            float px = q.hung() ? 3 : p.w() / 2F, py = q.hung() ? 3 : p.h() / 2F;
            pose.pushPose();
            pose.translate(q.x() + px, q.y() + py, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(q.turn()));
            pose.scale(q.size(), q.size(), 1);
            pose.translate(-px, -py, 0);
            Matrix4f m = pose.last().pose();
            if (!q.glow()) {
                RenderSystem.defaultBlendFunc();
                quad(m, p, q, q.alpha(), q.r(), q.g(), q.b());
            }
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            if (q.glow()) {
                // (light is on the picture: the bars stay black)
                int bar = Cinematic.isActive() ? Math.round(h * 0.11F * Cinematic.bars(event.getPartialTick())) : 0;
                g.enableScissor(0, bar, w, h - bar);
                quad(m, p, q, q.alpha(), q.r(), q.g(), q.b());
                g.disableScissor();
            }
            else for (float hot = q.hot(); hot > 0.01F; hot--) quad(m, p, q, q.alpha() * Math.min(1, hot), 1, 1, 1);
            pose.popPose();
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        pose.popPose();
    }

    private static void quad(Matrix4f m, TitleCard.Piece p, TitleCard.Q q, float a, float r, float g, float b) {
        // (cut on whole texels)
        int x0 = Math.round(q.l() * p.w()), x1 = Math.round(q.rt() * p.w()), y0 = Math.round(q.t() * p.h()), y1 = Math.round(q.bt() * p.h());
        if (x1 <= x0 || y1 <= y0 || a < 0.004F) return;
        a = Math.min(1, a);
        float u0 = (p.u() + x0) / SHEET_W, u1 = (p.u() + x1) / SHEET_W, v0 = (p.v() + y0) / SHEET_H, v1 = (p.v() + y1) / SHEET_H;
        var buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        buf.vertex(m, x0, y0, 0).color(r, g, b, a).uv(u0, v0).endVertex();
        buf.vertex(m, x0, y1, 0).color(r, g, b, a).uv(u0, v1).endVertex();
        buf.vertex(m, x1, y1, 0).color(r, g, b, a).uv(u1, v1).endVertex();
        buf.vertex(m, x1, y0, 0).color(r, g, b, a).uv(u1, v0).endVertex();
        BufferUploader.drawWithShader(buf.end());
    }
}
