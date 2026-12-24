package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.client.Cinematic;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * -Pautoshot=scene:truck[:every] (or scene:apology): one of the fight's cutscenes as the game plays it, a frame every so many ticks (2) to
 * run/screenshots/scene/&lt;scene&gt;_&lt;n&gt;_&lt;STATE&gt;_&lt;tick&gt;.png, half size, HUD on; every sound it plays, with how loud it is at the camera, and every
 * second where he, you and the camera are, in the log ("[scene]"). tools/fight_game.py lays the frames beside the drawn ones.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
final class SceneShots {
    private static final String MODE = System.getProperty("papon.autoshot", "");
    static final boolean ON = MODE.startsWith("scene:");
    private static final String[] ARGS = MODE.split(":");
    private static final String SCENE = ON ? ARGS[1] : "";
    private static final int EVERY = ARGS.length > 2 ? Integer.parseInt(ARGS[2]) : 2;
    /** The states a scene is made of. */
    private static final Map<String, List<BossState>> STATES = Map.of(
            "truck", List.of(BossState.TRUCK, BossState.LEAP_OUT, BossState.CHUG, BossState.ROAR),
            "apology", List.of(BossState.P2_COUNT, BossState.P2_SHOWTIME, BossState.P2_APOLOGY, BossState.P2_RESUME, BossState.P2_HYPE));

    private static BossState last;
    private static int n, over = -1;
    private static String where = "";

    private SceneShots() {}

    static void tick(Minecraft mc, int tick) {
        if (tick == 1) {
            File dir = new File(mc.gameDirectory, "screenshots/scene");
            dir.mkdirs();
            File[] old = dir.listFiles((d, f) -> f.startsWith(SCENE + "_"));
            if (old != null) for (File f : old) f.delete();
        }
        if (tick == 45 || tick == 95 || over > 0 && tick == over + 80) clear(mc);
        if (SCENE.equals("truck")) truck(mc, tick);
        else aura(tick);
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        if (b == null) return;
        BossState s = b.getBossState();
        int t = b.ticksInState();
        where = s + " " + t;
        if (s != last) {
            PaponMod.LOG.info("[scene] {} -> {} (fps {}, film {})", last, s, mc.getFps(), Cinematic.isActive());
            last = s;
        }
        boolean in = STATES.get(SCENE).contains(s);
        if (in && over < 0) {
            if (n++ % EVERY == 0) frame(mc, String.format(Locale.ROOT, "%s_%04d_%s_%03d", SCENE, n - 1, s, t));
            if (mc.screen != null) { PaponMod.LOG.info("[scene] {} closing {}", where, mc.screen.getClass().getName()); mc.setScreen(null); }
            if (t % 20 == 0) {
                Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
                PaponMod.LOG.info("[scene] {} he {} yaw {} you {} camera {} fps {}", where, at(b.position()), (int) b.getYRot(), at(mc.player.position()), at(c), mc.getFps());
            }
        }
        // and what you are left with once it lets go
        if (n > 100 && !in && over < 0) over = tick;
        if (over > 0 && tick <= over + 60 && tick % 10 == 0) frame(mc, String.format(Locale.ROOT, "%s_%04d_after_%s_%03d", SCENE, n + tick - over, s, t));
        if (over > 0 && tick == over + 90) mc.stop();
    }

    /** Whatever the last run left standing goes without a word: killed, he plays his death scene (and that was filmed instead). */
    private static void clear(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            for (var level : server.getAllLevels()) {
                List<net.minecraft.world.entity.Entity> all = new java.util.ArrayList<>();
                for (var e : level.getAllEntities()) if (net.minecraft.world.entity.EntityType.getKey(e.getType()).getNamespace().equals(PaponMod.MOD_ID)) all.add(e);
                all.forEach(net.minecraft.world.entity.Entity::discard);
            }
        });
    }

    private static void truck(Minecraft mc, int tick) {
        switch (tick) {
            case 40 -> AutoShot.run("gamemode survival", "effect give @s resistance 100000 4 true", "effect give @s saturation 100000 1 true", "time set 5000", "gamerule doDaylightCycle false",
                    "weather clear 100000", "gamerule doMobSpawning false", "papon escort true", "tp @s 4000 200 4000");
            case 100 -> AutoShot.run("execute positioned 4000 0 4000 positioned over motion_blocking_no_leaves rotated 0 0 run papon tacoline");
            // off to the side and turned away: the scene itself has to put you in line
            case 200 -> AutoShot.frontOfWindow(mc, 9, 4);
            case 260 -> AutoShot.run("papon fraud");
            case 2600 -> mc.stop();
            default -> {}
        }
    }

    private static void aura(int tick) {
        switch (tick) {
            case 40 -> AutoShot.run("gamemode survival", "effect give @s resistance 100000 4 true", "effect give @s saturation 100000 1 true", "time set 5000", "gamerule doDaylightCycle false",
                    "weather clear 100000", "gamerule doMobSpawning false", "tp @s 4000 200 4000");
            case 70 -> AutoShot.run("execute positioned 4000 0 4000 positioned over motion_blocking_no_leaves run tp @s ~ ~ ~ 0 0");
            case 100 -> AutoShot.run("execute at @s rotated 0 0 run papon boss");
            case 220 -> AutoShot.run("papon bossstate IDLE", AutoShot.MID, "papon bossstate P2_KNEEL");
            case 6000 -> Minecraft.getInstance().stop();
            default -> {}
        }
    }

    private static String at(Vec3 p) { return String.format(Locale.ROOT, "%.1f %.1f %.1f", p.x, p.y, p.z); }

    private static void frame(Minecraft mc, String name) {
        NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        Util.ioPool().execute(() -> {
            try (full; NativeImage half = new NativeImage(full.getWidth() / 2, full.getHeight() / 2, false)) {
                full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), half);
                half.writeToFile(new File(mc.gameDirectory, "screenshots/scene/" + name + ".png"));
            } catch (Exception e) {
                PaponMod.LOG.error("[scene] {}", name, e);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onSound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (!ON || s == null || last == null || !STATES.get(SCENE).contains(last)) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            s.resolve(mc.getSoundManager());
            double d = s.isRelative() ? 0 : mc.gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(s.getX(), s.getY(), s.getZ()));
            double reach = Math.max(1, s.getVolume()) * s.getSound().getAttenuationDistance();
            double loud = Math.min(1, s.getVolume()) * (s.getAttenuation() == SoundInstance.Attenuation.NONE ? 1 : Math.max(0, 1 - d / reach)) * mc.options.getSoundSourceVolume(s.getSource());
            PaponMod.LOG.info(String.format(Locale.ROOT, "[scene] %s sound %s volume %.2f pitch %.2f, %.1f away: %.2f", where, s.getLocation(), s.getVolume(), s.getPitch(), d, loud));
        } catch (RuntimeException x) {
            PaponMod.LOG.info("[scene] {} sound {} ({})", where, s.getLocation(), x.toString());
        }
    }

    @SubscribeEvent
    static void onScreen(ScreenEvent.Opening e) {
        if (ON && e.getNewScreen() instanceof net.minecraft.client.gui.screens.ChatScreen) PaponMod.LOG.info("[scene] a chat box opens", new Throwable("who"));
    }
}
