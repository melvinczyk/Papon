package com.groid.papon.client;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.PaponBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Out of the fight for a while (fight/Fight, the user: "they can return after 30 seconds and have an areal view of the fight"): the camera goes up from where you fell and circles
 * over him and whoever he is fighting. The mouse turns it, the wheel brings it nearer; left alone it goes round by itself. How long is left stands under his bar, clear of the chat.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = Dist.CLIENT)
public final class OutView {
    private static final float RISE = 34, NEAR = 11, FAR = 34;
    private static int boss = -1, left, total, age, still;
    private static float dist = 21, distWas = 21, wantDist = 21, turnedBy;
    private static Vec3 from = Vec3.ZERO, focus = Vec3.ZERO, focusWas = Vec3.ZERO;

    private OutView() {}

    /** From the server: out over {@code id} for {@code ticks} (-1: until he starts the phase again), or 0: back on your feet. */
    public static void set(int id, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (ticks == 0 || mc.player == null) {
            boss = -1;
            return;
        }
        if (boss < 0) {
            age = still = 0;
            from = mc.gameRenderer.getMainCamera().getPosition();
            focus = focusWas = mc.player.position().add(0, 1, 0);
            dist = distWas = wantDist = 21;
        }
        boss = id;
        left = total = ticks;
    }

    public static boolean on() { return boss >= 0; }

    /** Whose fight you are out of. */
    static PaponBossEntity him() {
        Minecraft mc = Minecraft.getInstance();
        return on() && mc.level != null && mc.level.getEntity(boss) instanceof PaponBossEntity b ? b : null;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!on()) return;
        if (mc.level == null || mc.player == null || !mc.player.isSpectator() && age > 40) {
            boss = -1;
            return;
        }
        if (mc.isPaused()) return;
        age++;
        if (left > 0) left--;
        focusWas = focus;
        distWas = dist;
        dist += (wantDist - dist) * 0.2F;
        PaponBossEntity b = him();
        if (b != null) {
            // him, and whoever is nearest him still up
            Vec3 at = b.position().add(0, 1.4, 0);
            Player near = null;
            for (Player p : mc.level.players()) if (p != mc.player && !p.isSpectator() && p.isAlive() && p.distanceTo(b) < 26 && (near == null || p.distanceTo(b) < near.distanceTo(b))) near = p;
            if (near != null) at = at.lerp(near.position().add(0, 1, 0), 0.4);
            focus = focus.lerp(at, 0.14);
        }
        mc.player.setDeltaMovement(Vec3.ZERO);
        // left alone, it goes round by itself
        still = Math.abs(Mth.wrapDegrees(mc.player.getYRot() - turnedBy)) > 0.01F ? 0 : still + 1;
        if (still > 30) {
            float by = 0.35F * Math.min(1, (still - 30) / 40F);
            mc.player.setYRot(mc.player.getYRot() + by);
        }
        turnedBy = mc.player.getYRot();
    }

    /** ComputeCameraAngles (ClientEvents). */
    static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || mc.player == null || mc.level == null || Cinematic.isActive()) return;
        float pt = (float) event.getPartialTick(), k = smooth((age + pt) / RISE);
        float yaw = event.getYaw(), pitch = Mth.clamp(event.getPitch() * 0.6F + 34, 18, 82);
        Vec3 look = Vec3.directionFromRotation(pitch, yaw), mid = focusWas.lerp(focus, pt);
        Vec3 want = mid.subtract(look.scale(Mth.lerp(pt, distWas, dist)));
        var hit = mc.level.clip(new ClipContext(mid, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) want = hit.getLocation().add(look.scale(0.4));
        event.setPitch(Mth.lerp(k, event.getPitch(), pitch));
        MakimaRider.move(event.getCamera(), from.lerp(want, k));
    }

    private static java.lang.reflect.Method mode;
    private static GameType was;
    private static boolean unseen;

    /**
     * Round every frame: in a shot that has you in it you are there as you were, whole and in your armour. (Out of the fight you are a spectator, and the game draws those as a see-through head.)
     */
    static void body(boolean start) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo me = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (me == null || start == (was != null) || start && !(mc.player.isSpectator() && Cinematic.isActive() && Cinematic.showsYou())) return;
        try {
            if (mode == null) mode = ObfuscationReflectionHelper.findMethod(PlayerInfo.class, "m_105317_", GameType.class);
            if (start) {
                was = me.getGameMode();
                unseen = mc.player.isInvisible();
                mode.invoke(me, GameType.SURVIVAL);
                mc.player.setInvisible(false);
            } else {
                mode.invoke(me, was);
                mc.player.setInvisible(unseen);
                was = null;
            }
        } catch (ReflectiveOperationException e) { PaponMod.LOG.warn("[papon] no body for whoever is out: {}", e.toString()); }
    }

    /** Dead the game's own way while a scene of his is on: its red screen waits until the scene is over. */
    @SubscribeEvent
    public static void onDeathScreen(ScreenEvent.Render.Pre event) { if (event.getScreen() instanceof DeathScreen && Cinematic.isActive()) event.setCanceled(true); }

    @SubscribeEvent
    public static void onDeathScreenClick(ScreenEvent.MouseButtonPressed.Pre event) { if (event.getScreen() instanceof DeathScreen && Cinematic.isActive()) event.setCanceled(true); }

    @SubscribeEvent
    public static void onDeathScreenKey(ScreenEvent.KeyPressed.Pre event) { if (event.getScreen() instanceof DeathScreen && Cinematic.isActive()) event.setCanceled(true); }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!on() || Minecraft.getInstance().screen != null) return;
        wantDist = Mth.clamp(wantDist - (float) event.getScrollDelta() * 2, NEAR, FAR);
        event.setCanceled(true);
    }

    /** Clicking on somebody would put you in their eyes (spectators do that). */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!on()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!on()) return;
        var in = event.getInput();
        in.forwardImpulse = in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
    }

    static void render(GuiGraphics g, int w, int h, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || Cinematic.isActive() || mc.options.hideGui) return;
        float in = smooth((age + partial - 10) / 14F);
        if (in <= 0.02F) return;
        int a = (int) (255 * in) << 24, cx = w / 2, y = 66 - (int) (10 * (1 - in));
        Component line = Component.translatable(total < 0 ? "hud.papon.out.all" : "hud.papon.out");
        g.drawString(mc.font, line, cx - mc.font.width(line) / 2, y, a | 0xF2D9A0, true);
        if (total > 0) {
            // the seconds, each one landing as it comes up
            String n = String.valueOf((left + 19) / 20);
            float beat = 1 - ((left % 20 + 1 - partial) / 20F), s = 2.4F + 0.5F * (float) Math.exp(-beat * 7);
            g.pose().pushPose();
            g.pose().translate(cx, y + 22, 0);
            g.pose().scale(s, s, 1);
            g.drawString(mc.font, n, -mc.font.width(n) / 2, -4, a | (left < 100 ? 0xFFE27A : 0xFFFFFF), true);
            g.pose().popPose();
            int bw = 92, x = cx - bw / 2, fill = Math.round(bw * (1 - (left - partial) / total));
            g.fill(x - 1, y + 37, x + bw + 1, y + 41, (int) (190 * in) << 24);
            g.fill(x, y + 38, x + Mth.clamp(fill, 0, bw), y + 40, a | 0xE0A63C);
        }
        if (age < 160 && total > 0) {
            Component how = Component.translatable("hud.papon.out.how");
            int fade = (int) (200 * in * Mth.clamp((160 - age - partial) / 20F, 0, 1));
            if (fade > 8) g.drawString(mc.font, how, cx - mc.font.width(how) / 2, y + 48, fade << 24 | 0xC9C3B8, true);
        }
    }
}
