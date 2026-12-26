package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.Dusk;
import com.groid.papon.boss.PaponBossEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Dusk over the fight (boss/Dusk says when and what of). Only what is drawn: for as long as a frame takes the level's clock is dusk's, and it is put back after it, so
 * nothing that is not a picture hears of it. The sky is ours, over vanilla's; NightLight warms the light (and lays his night over all of it).
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DuskSky {
    private DuskSky() {}

    private static final double RANGE = 160;
    /** Four seconds for the sun to go down. */
    private static final float STEP = 1 / 80F;
    private static float k, kO, n, nO;
    private static ClientLevel held;
    private static long was;

    /** How much of a dusk it is, 0..1. */
    public static float at(float partial) { float x = Mth.lerp(partial, kO, k); return x * x * (3 - 2 * x); }

    /** ...and how much of that is night by now (Dusk.dark). */
    public static float dark(float partial) { return Mth.lerp(partial, nO, n) * at(partial); }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        kO = k;
        nO = n;
        if (mc.level == null || mc.player == null) { k = kO = n = nO = 0; return; }
        PaponBossEntity b = mc.level.getEntitiesOfClass(PaponBossEntity.class, mc.player.getBoundingBox().inflate(RANGE), e -> Dusk.on(e.getBossState())).stream().findFirst().orElse(null);
        // (in his coliseum there never was another sky)
        if (b != null && b.inColiseum()) k = kO = 1;
        else if (DeathFx.boss() != null) k = kO = 0;                                         // (his throne is nobody's: days of its own, from one tick to the next)
        else k = Mth.clamp(k + (b != null ? STEP : -STEP), 0, 1);
        float want = b == null ? 0 : Dusk.dark(b.getBossState(), b.ticksInState(), b.isMuertos());
        n = b != null && b.inColiseum() && Math.abs(want - n) > 0.5F && b.getBossState() != com.groid.papon.boss.BossState.P4_THRONE ? want : n + Mth.clamp(want - n, -0.05F, 0.05F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) { back(); return; }
        ClientLevel level = Minecraft.getInstance().level;
        float x = at(event.renderTickTime);
        if (level == null || x <= 0) return;
        held = level;
        was = level.getLevelData().getDayTime();
        // the short way round to it: from noon it goes down, from midnight it comes back up
        long day = Math.floorDiv(was, 24000L) * 24000L, now = was - day, to = Dusk.TIME - now;
        level.getLevelData().setDayTime(was + Math.round(to * (double) x));
    }

    private static void back() {
        if (held != null) held.getLevelData().setDayTime(was);
        held = null;
    }

    /** Over vanilla's sky, under his night (NightLight, which draws the sky's layers in order). */
    static void draw(PoseStack pose, float partial) {
        float x = at(partial);
        if (x <= 0) return;
        Matrix4f m = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float night = dark(partial);
        if (night < 1) for (float[] q : Dusk.sky()) for (int i = 0; i < 28; i += 7) buf.vertex(m, q[i] * 100, q[i + 1] * 100, q[i + 2] * 100).color(q[i + 3], q[i + 4], q[i + 5], q[i + 6] * x).endVertex();
        if (night > 0) for (float[] q : Dusk.stars()) for (int i = 0; i < 28; i += 7) buf.vertex(m, q[i] * 100, q[i + 1] * 100, q[i + 2] * 100).color(q[i + 3], q[i + 4], q[i + 5], q[i + 6] * night).endVertex();
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** What is far off goes into the edge of it (his night after that: NightLight, LOW). */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float x = at((float) event.getPartialTick());
        if (x <= 0) return;
        float[] c = Dusk.haze(event.getCamera().getYRot() + 90), deep = Dusk.deep();
        float night = dark((float) event.getPartialTick());
        c = new float[]{Mth.lerp(night, c[0], deep[0]), Mth.lerp(night, c[1], deep[1]), Mth.lerp(night, c[2], deep[2])};
        event.setRed(Mth.lerp(x, event.getRed(), c[0]));
        event.setGreen(Mth.lerp(x, event.getGreen(), c[1]));
        event.setBlue(Mth.lerp(x, event.getBlue(), c[2]));
    }
}
