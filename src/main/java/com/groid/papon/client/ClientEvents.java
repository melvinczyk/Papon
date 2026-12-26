package com.groid.papon.client;

import com.groid.papon.PaponMod;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client game-bus wiring: cutscenes, camera shake, boss music, the boss bar. */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    /** Before the Cinematic Engine's own (FightScene): a cut is on screen the tick it is worked out. */
    /** On fire in his last phase, which is most of it: the flames along the bottom of the screen and no higher, or there is no seeing what comes next. */
    @SubscribeEvent
    public static void onFire(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() != net.minecraftforge.client.event.RenderBlockScreenEffectEvent.OverlayType.FIRE) return;
        var b = MuertosSky.boss();
        if (b != null && b.isMuertos()) event.getPoseStack().translate(0, -0.32, 0);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            freeze();
            MakimaRider.keys();
            return;
        }
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        CullingCompat.tick();
        // held in El Gigante's fist (La Mano) there is no "Press Shift to dismount": you cannot
        if (mc.player != null && mc.player.getVehicle() instanceof com.groid.papon.boss.SpiritGiantEntity) mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
        ScreenShake.tick();
        Cinematic.tick();
        SongPlayer.tick();
        BossMusic.tick();
        CrowdSounds.tick();
        FlagFireworks.tick();
        PyroShow.tick();
        GiantGrabHud.tick();
        PillowClient.tick();
        PotatoSky.tick();
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onClientTickLast(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Cinematic.afterTick();
    }

    /** After the frame: the Skyline's mirrors drawn for the next one. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) SkylineMirrors.render(event.renderTickTime);
        // (you are drawn on your mark, wherever you really stand: looked for there, you were left out of every shot that did not have that place in it)
        else if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.noCulling = Cinematic.yourMark() != null;
    }

    /** The crowd renderer culls its fans against the level's own frustum. */
    @SubscribeEvent
    public static void onRenderSpotlights(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) {
            ColiseumCrowdRenderer.frustum = event.getFrustum();
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (Cinematic.isActive() && !Cinematic.filmed()) event.setRoll(event.getRoll() + Cinematic.roll());
        ScreenShake.apply(event);
        PillowClient.camera(event);
        MakimaRider.camera(event);
        SkylineCockpit.camera(event);
        String phase = com.groid.papon.client.dev.AutoShot.shakePhase();
        if (phase != null) {
            var c = event.getCamera().getPosition();
            Minecraft mc = Minecraft.getInstance();
            com.groid.papon.PaponMod.LOG.info("[shake] {} t {} yaw {} pitch {} roll {} cam {} {} {} shake {}", phase,
                    String.format(java.util.Locale.ROOT, "%.3f", (mc.level == null ? 0 : mc.level.getGameTime()) + event.getPartialTick()),
                    event.getYaw(), event.getPitch(), event.getRoll(), c.x, c.y, c.z, ScreenShake.strength(c, (float) event.getPartialTick()));
        }
    }

    /** The sky turns while he transforms: gold as the salt comes down, then blood-orange through the scream. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var boss = mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, mc.player.getBoundingBox().inflate(64)).stream()
                .findFirst().orElse(null);
        if (boss == null) return;
        var s = boss.getBossState();
        float t = boss.ticksInState() + (float) event.getPartialTick();
        float k;
        float r, g, b;
        if (s == com.groid.papon.boss.BossState.P2_SEASON) {
            float salt = com.groid.papon.boss.SaltScene.clock(s, t);
            k = 0.35F * (1 - com.groid.papon.boss.SaltScene.ramp(salt, com.groid.papon.boss.SaltScene.at("snap"), com.groid.papon.boss.SaltScene.at("pour"))) + 0.6F * com.groid.papon.boss.SaltScene.ramp(salt, com.groid.papon.boss.SaltScene.at("pour"), com.groid.papon.boss.SaltScene.at("bake"));
            boolean gold = salt > com.groid.papon.boss.SaltScene.at("pour");
            r = gold ? 1.0F : 0.25F; g = gold ? 0.78F : 0.05F; b = gold ? 0.32F : 0.05F;
        } else if (s == com.groid.papon.boss.BossState.P2_SCREAM) {
            k = 0.75F;
            r = 0.85F; g = 0.22F; b = 0.08F;
        } else if (s == com.groid.papon.boss.BossState.P2_GRAVITY) {
            // El Gran Meteoro: the sky goes blood-orange as it looms, and white at the impact
            if (t >= 150 && t < 158) {
                k = 1F - (t - 150) / 8F;
                r = 1F; g = 0.97F; b = 0.85F;
            } else {
                k = Math.min(1F, Math.max(0, (t - 5) / 60F)) * 0.8F * (t > 158 ? Math.max(0, 1F - (t - 158) / 20F) : 1F);
                r = 0.95F; g = 0.36F; b = 0.10F;
            }
        } else if (s == com.groid.papon.boss.BossState.P2_KNEEL || s == com.groid.papon.boss.BossState.P2_TALK) {
            k = Math.min(1F, t / 40F) * 0.35F;
            r = 0.25F; g = 0.05F; b = 0.05F;
        } else { return; }
        event.setRed(event.getRed() + (r - event.getRed()) * k);
        event.setGreen(event.getGreen() + (g - event.getGreen()) * k);
        event.setBlue(event.getBlue() + (b - event.getBlue()) * k);
    }

    /** Phase four's fog (PaponBossEntity.fog): it rolls in thick over the sand through his monologue and the souls. */
    @Nullable
    private static com.groid.papon.boss.PaponBossEntity foggy() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(com.groid.papon.boss.PaponBossEntity.class, mc.player.getBoundingBox().inflate(160), b -> b.fog() > 0)
                .stream().findFirst().orElse(null);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        var b = foggy();
        if (b != null && event.getMode() == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) {
            float k = b.fog();
            // (2026-12-24: 32 was a wall of it twenty blocks off, and the stands were gone)
            event.setNearPlaneDistance(Mth.lerp(k, event.getNearPlaneDistance(), 6F));
            event.setFarPlaneDistance(Mth.lerp(k * k * (3 - 2 * k), event.getFarPlaneDistance(), 110F));
            event.setCanceled(true);
        }
        SkylineMirrors.fog(event);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onMistColor(ViewportEvent.ComputeFogColor event) {
        var b = foggy();
        if (b == null) return;
        float k = Math.min(1F, b.fog() * 1.2F);
        // a cold grey mist, and as dark as the night it is in
        float dark = 1 - 0.8F * NightLight.night((float) event.getPartialTick());
        event.setRed(Mth.lerp(k, event.getRed(), 0.30F * dark));
        event.setGreen(Mth.lerp(k, event.getGreen(), 0.36F * dark));
        event.setBlue(Mth.lerp(k, event.getBlue(), 0.42F * dark));
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (Cinematic.filmed()) return;
        if (Cinematic.isActive()) event.setFOV(Cinematic.fov());
        else {
            SkylineCockpit.fov(event);
            MakimaRider.fov(event);
        }
    }

    /** Phase three's spotlight, over the finished world (BossRenderer.drawSpotlights). */
    @SubscribeEvent
    public static void onRenderStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        BossRenderer.drawSpotlights(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
        PyroShow.render(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (Cinematic.isActive() || PillowClient.hidesHands() || SkylineCockpit.hidesHands()) event.setCanceled(true);
    }

    /**
     * (2026-10-05) No attacking, using or picking through a cutscene. The camera is not you then, so the game aims your click
     * from the camera, and from there what it hits can be your own body: the server kicks anyone who attacks themselves
     * ("Attempting to attack an invalid entity"). The user was kicked like that in the middle of phase two's cutscene, before
     * his coliseum was up, and came back to a fight without it (phase three's ground version followed).
     */
    @SubscribeEvent
    public static void onInteract(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (Cinematic.isActive() || (mc.player != null && mc.getCameraEntity() != mc.player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /**
     * Through a cutscene you stand still: no input (onMovement) and no momentum either (the user: a jump or a sprint into
     * one carried on through it). Your fall is left alone, so you still land.
     */
    private static void freeze() {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.isPaused() || !Cinematic.isActive() || Cinematic.qteActive() || p.isPassenger()) return;
        var v = p.getDeltaMovement();
        p.setDeltaMovement(0, p.getAbilities().flying ? 0 : Math.min(0, v.y), 0);
        p.setSprinting(false);
        if (p.isFallFlying()) p.stopFallFlying();
    }

    @SubscribeEvent
    public static void onMovement(MovementInputUpdateEvent event) {
        if (!Cinematic.isActive()) return;
        var in = event.getInput();
        in.forwardImpulse = 0;
        in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    /** During a cutscene only titles and sound subtitles stay up (dialogue is subtitled in the bars). */
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!Cinematic.isActive()) return;
        NamedGuiOverlay o = event.getOverlay();
        if (o.id().equals(VanillaGuiOverlay.TITLE_TEXT.id()) && Cinematic.roaring()) {
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(0, event.getWindow().getGuiScaledHeight() * 0.25F, 0);
            lowered = true;
        }
        if (o.id().equals(VanillaGuiOverlay.TITLE_TEXT.id()) || o.id().equals(VanillaGuiOverlay.SUBTITLES.id())) { return; }
        event.setCanceled(true);
    }

    /** His name is being drawn low, under his face (Cinematic.roaring). */
    private static boolean lowered;

    @SubscribeEvent
    public static void onOverlayDone(RenderGuiOverlayEvent.Post event) {
        if (!lowered || !event.getOverlay().id().equals(VanillaGuiOverlay.TITLE_TEXT.id())) return;
        lowered = false;
        event.getGuiGraphics().pose().popPose();
    }

    /** In the van: no row of a hundred hearts for its health; a speedometer instead. */
    @SubscribeEvent
    public static void onVanHud(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof com.groid.papon.vehicle.CaravanEntity van)) return;
        if (event.getOverlay().id().equals(VanillaGuiOverlay.MOUNT_HEALTH.id())) {
            event.setCanceled(true);
            if (van.getControllingPassenger() != mc.player) return;
            // (2026-10-06) the Skyline's own speedo is lit on its dash: from the driver's seat no number floats over it
            if (van.isSkyline() && mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON) return;
            double kmh = CaravanSounds.speedOf(van) * 20 * 3.6;
            var text = net.minecraft.network.chat.Component.translatable("hud.papon.speed", (int) Math.round(kmh))
                    .withStyle(net.minecraft.ChatFormatting.WHITE);
            int w = event.getWindow().getGuiScaledWidth();
            int h = event.getWindow().getGuiScaledHeight();
            event.getGuiGraphics().drawString(mc.font, text, w / 2 + 10, h - 49, 0xFFFFFF, true);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
        if (copying) return;                                    // one of the three of you, off the first one's pose
        // the cutscene camera stands where it likes; the player's own body must not block the shot
        // (except in his point-of-view shot, where the camera is his eyes and you are what he sees)
        if (Cinematic.isActive() && !Cinematic.showsYou() && !Cinematic.qteActive() && event.getEntity() == Minecraft.getInstance().player) {
            event.setCanceled(true);
            return;
        }
        // at the truck you are drawn on the mark the shots were made for (the only thing on the pose after this is you)
        net.minecraft.world.phys.Vec3 mark = event.getEntity() == Minecraft.getInstance().player ? Cinematic.yourMark() : null;
        if (mark != null) {
            net.minecraft.world.phys.Vec3 at = mark.subtract(event.getEntity().getPosition(event.getPartialTick()));
            event.getPoseStack().translate(at.x, at.y, at.z);
            float[] turn = Cinematic.yourTurn();
            if (turn != null && yours == null) {
                var p = event.getEntity();
                yours = new float[]{p.yBodyRot, p.yBodyRotO, p.yHeadRot, p.yHeadRotO, p.getXRot(), p.xRotO};
                p.yBodyRot = p.yBodyRotO = turn[0];
                p.yHeadRot = p.yHeadRotO = turn[1];
                p.setXRot(turn[2]);
                p.xRotO = turn[2];
            }
        }
    }

    /** How you were really turned while you are drawn on the mark. */
    private static float[] yours;

    /** Back as you were; and in his drunken eyes two more of you (Cinematic.doubles). */
    @SubscribeEvent
    public static void onRenderedPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Post event) {
        var p = event.getEntity();
        if (yours == null || p != Minecraft.getInstance().player || copying) return;
        copying = true;
        try {
            for (var d : Cinematic.doubles(event.getPartialTick())) {
                event.getPoseStack().pushPose();
                event.getPoseStack().translate(d.x, d.y, d.z);
                event.getRenderer().render((net.minecraft.client.player.AbstractClientPlayer) p, p.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
                event.getPoseStack().popPose();
            }
        } finally {
            copying = false;
            p.yBodyRot = yours[0];
            p.yBodyRotO = yours[1];
            p.yHeadRot = yours[2];
            p.yHeadRotO = yours[3];
            p.setXRot(yours[4]);
            p.xRotO = yours[5];
            yours = null;
        }
    }

    private static boolean copying;

    /** Everyone else near him is kept out of his phase-two cutscene (Cinematic.hidden). */
    @SubscribeEvent
    public static void onRenderLiving(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (GuardianFx.black()) { event.setCanceled(true); return; }
        boolean hidden = Cinematic.hidden(event.getEntity());
        shadow(!hidden);
        if (!(event.getEntity() instanceof net.minecraft.client.player.LocalPlayer) && hidden) event.setCanceled(true);
    }

    /** Whoever is kept out of a shot leaves no shadow in it either (the game draws it after them, drawn or not: round spots on the grass with nobody over them). */
    private static void shadow(boolean on) { Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(on); }

    /** (The last word, whoever it was that kept you out of the picture: the engine does it before anything here is asked.) */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST, receiveCanceled = true)
    public static void onPlayerGone(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) { if (event.isCanceled() && Cinematic.isActive()) shadow(false); }

    @SubscribeEvent
    public static void onEntitiesDrawn(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) shadow(true);
    }

    /** The same for GeckoLib-drawn entities (the van, the Taco Truck crowd, Gerbin): they do not fire the event above. */
    @SubscribeEvent
    public static void onRenderGeo(software.bernie.geckolib.event.GeoRenderEvent.Entity.Pre event) {
        if (!(event.getEntity() instanceof com.groid.papon.boss.PaponBossEntity) && GuardianFx.black()) { event.setCanceled(true); return; }
        if (event.getEntity() == null) return;
        boolean hidden = Cinematic.hidden(event.getEntity());
        shadow(!hidden && !(event.getEntity() instanceof com.groid.papon.entity.WanderingPaponEntity && Cinematic.littleWaits()));
        if (hidden) event.setCanceled(true);
    }

    /** No on-fire (or in-wall, underwater) overlay over a cutscene shot: the camera is not in your eyes. */
    @SubscribeEvent
    public static void onScreenEffect(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (Cinematic.isActive() && !Cinematic.povActive()) event.setCanceled(true);
    }

    /** Letterbox bars (and, in phase two's cutscene, the red edge of his point of view and the white-out). */
    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        float pt = event.getPartialTick();
        if (!Cinematic.isActive()) PotatoSplat.render(g, w, h, pt);
        GiantGrabHud.render(g, w, h, pt);
        GiantTells.render(g, w, h, pt);
        float v = Cinematic.vignette(pt);
        if (v > 0) {
            Minecraft mc0 = Minecraft.getInstance();
            float time = (mc0.level == null ? 0 : mc0.level.getGameTime() % 20) + pt;
            float beat = (float) Math.max(Math.exp(-time * 0.5), Math.exp(-Math.abs(time - 5) * 0.6) * 0.7);
            boolean blood = Cinematic.bleeding();
            float a = v * (blood ? 0.85F + 0.15F * beat : 0.55F + 0.45F * beat);
            int bands = 14;
            for (int i = 0; i < bands; i++) {
                float k0 = 1F - i / (float) bands;
                int alpha = (int) (a * (blood ? 235 : 200) * k0 * k0);
                int col = (alpha << 24) | (blood ? 0x7E0000 : 0x5A0000);
                int ix = (int) (w * 0.22F * i / bands);
                int iy = (int) (h * 0.22F * i / bands);
                g.fill(ix, iy, ix + (int) (w * 0.22F / bands) + 1, h - iy, col);
                g.fill(w - ix - (int) (w * 0.22F / bands) - 1, iy, w - ix, h - iy, col);
                g.fill(ix, iy, w - ix, iy + (int) (h * 0.22F / bands) + 1, col);
                g.fill(ix, h - iy - (int) (h * 0.22F / bands) - 1, w - ix, h - iy, col);
            }
        }
        float lens = Cinematic.lens();
        if (lens > 0) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.setColor(1, 1, 1, lens);
            g.blit(PaponMod.id("textures/misc/lens_blood.png"), 0, 0, 0, 0, w, h, w, h);
            g.setColor(1, 1, 1, 1);
        }
        float shut = Cinematic.shut(pt);
        if (shut > 0) g.fill(0, 0, w, h, (int) (Math.min(1F, shut) * 255) << 24);
        float fl = Cinematic.flash(pt);
        if (fl > 0) g.fill(0, 0, w, h, ((int) (Math.min(1F, fl) * 255) << 24) | 0xFFF6E0);
        float k = Cinematic.bars(pt);
        if (k <= 0) return;
        int bar = Math.round(h * 0.11F * k);
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        if (!Cinematic.filmed()) povLine(g, w, h, pt);
    }

    /** The line in the bottom bar: through his own eyes (no bubble in shot), and at the truck. */
    private static String captioned = "";
    private static long captionedAt;

    /** The part of a long line he has got to ({@code share} of it said): by sentences, or commas, as many as fit (tools/fight_draw.py page()). */
    static String phrase(String text, float share) {
        int most = 74;
        if (text.length() <= most) return text;
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : text.split("(?<=[.!?]) ")) {
            for (int cut; s.length() > most && (cut = s.lastIndexOf(", ", most)) >= 0; s = s.substring(cut + 2)) join(out, s.substring(0, cut + 1), most);
            join(out, s, most);
        }
        int at = 0, whole = out.stream().mapToInt(String::length).sum();
        for (String s : out) if ((at += s.length()) > share * whole) return s;
        return out.get(out.size() - 1);
    }

    private static void join(java.util.List<String> out, String s, int most) {
        int last = out.size() - 1;
        if (last >= 0 && out.get(last).length() + 1 + s.length() <= most) out.set(last, out.get(last) + " " + s);
        else out.add(s);
    }

    static void povLine(GuiGraphics g, int w, int h, float pt) {
        float k = Cinematic.bars(pt);
        int bar = Math.round(h * 0.11F * k);
        if (!Cinematic.povActive() && !Cinematic.atTruck()) return;
        String said = Cinematic.subjectSpeech();
        net.minecraft.network.chat.Component line = com.groid.papon.entity.Speech.decode(said);
        long now = net.minecraft.Util.getMillis();
        if (!said.equals(captioned)) { captioned = said; captionedAt = now; }
        if (line == null || k < 1) return;
        var font = Minecraft.getInstance().font;
        int y = h - bar + 4;
        // what he has said of it so far (its words come up as he gets to them)
        String part = Captions.at(said.substring(said.lastIndexOf('.') + 1), (now - captionedAt) / 1000.0);
        if (part != null) {
            if (part.isEmpty()) return;
            line = net.minecraft.network.chat.Component.literal(part);
        }
        // two rows fit under the picture: more than that, or a story, goes a phrase at a time, as he says it
        if (part == null && Cinematic.telling() || font.split(line, w - 40).size() > 2) {
            var voice = com.groid.papon.boss.VoiceLines.line(said.substring(said.lastIndexOf('.') + 1));
            line = net.minecraft.network.chat.Component.literal(phrase(line.getString(), voice == null ? 0 : (now - captionedAt) / (float) (voice.length() * 1000)));
        }
        for (var row : font.split(line, w - 40)) {
            g.drawString(font, row, (w - font.width(row)) / 2, y, 0xFFFFFF, false);
            y += 10;
        }
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        BossBarRenderer.render(event);
    }
}
