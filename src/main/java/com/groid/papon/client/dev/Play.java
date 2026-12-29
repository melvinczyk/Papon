package com.groid.papon.client.dev;

import com.groid.papon.PaponMod;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.PaponBossEntity;
import com.groid.papon.client.Cinematic;
import com.groid.papon.entity.npc.TacoVendorEntity;
import com.groid.papon.network.PaponNetwork;
import com.groid.papon.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/**
 * -Pautoshot=play: phase four from the blow that begins it, the fight in all its three stages, his death, the credits, the finale, his ghost at the truck, Gerbin's pillow and a taco: one thing after
 * another by the game's own doing, to watch, with its sound; play:film: filmed ({@link Film}; its sound goes to a file then, and nothing is heard). About half an hour. -Pautoshot=play:death: from the end of the world on, the last blow half a minute later; play:check: the same, cut short. play:fight: no fight (the last blow at once); play:short: stops when the credits end.
 */
final class Play {
    private static final String MODE = System.getProperty("papon.autoshot", "");
    private static final boolean END = MODE.contains(":end");
    static final boolean ON = MODE.equals("play") || MODE.startsWith("play:");
    private static final boolean NO_FIGHT = MODE.contains(":fight"), SHORT = MODE.contains(":short"), FILM = MODE.contains(":film"), CHECK = MODE.contains(":check"), LAST = CHECK || MODE.contains(":death");
    /** How long each stage of the fight goes on. */
    private static final int[] STAGE = LAST ? new int[]{40, 160, 560} : new int[]{700, 1500, 2700};

    private static BossState last;
    private static int step, since, idle = -1, pillow = -1, seen;
    private static boolean died;

    private Play() {}

    static void tick(Minecraft mc, int tick) {
        if (tick == 1) mc.options.pauseOnLostFocus = false;
        if (tick == 20 && mc.player.isDeadOrDying()) { mc.player.respawn(); mc.setScreen(null); }
        if (tick == 30 || tick == 60) SceneShots.clear(mc);
        if (tick == 90000) end(mc, "too long");
        // what was on the screen, every five seconds (run/screenshots/play_*.png)
        if (!FILM && tick % 100 == 0) net.minecraft.client.Screenshot.grab(mc.gameDirectory, String.format("play_%05d_%s.png", tick, last), mc.getMainRenderTarget(), c -> {});
        switch (tick) {
            case 40 -> AutoShot.run("gamemode survival", "effect give @s resistance 100000 4 true", "effect give @s saturation 100000 1 true", "effect give @s regeneration 100000 9 true", "time set 5000",
                    "gamerule doDaylightCycle false", "weather clear 100000", "gamerule doMobSpawning false", "gamerule keepInventory true", "papon escort true", "clear @s", "tp @s 4000 200 4000");
            case 100 -> AutoShot.run("execute positioned 4000 0 4000 positioned over motion_blocking_no_leaves rotated 0 0 run papon tacoline");
            case 200 -> AutoShot.frontOfWindow(mc, 9, 4);
            case 260 -> AutoShot.run("papon fraud");
            default -> {}
        }
        if (END && tick >= 250) { ending(mc, tick); return; }
        if (tick < 280) return;
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        since++;
        if (step == 0) {
            // into the bowl the quick way
            if (b != null && since % 100 == 0) PaponMod.LOG.info("[play] {} {}", b.getBossState(), b.ticksInState());
            // (the whole of the unmasking first: he is not to be pulled out of it, and there is the truck he comes back to)
            if (b != null && since > 200 && b.getBossState() == BossState.IDLE) { go(1); AutoShot.run(AutoShot.MID, "papon bossstate P2_KNEEL"); }
            return;
        }
        if (step == 1) {
            if (since % 100 == 0) PaponMod.LOG.info("[play] {} bowl {} crowd {} you {} screen {}", b == null ? null : b.getBossState() + " " + b.ticksInState(), b != null && b.inColiseum(),
                    AutoShot.nearest(mc, com.groid.papon.boss.ColiseumCrowdEntity.class) != null, mc.player.blockPosition(), mc.screen);
            if (b != null && b.inColiseum() && b.getBossState() == BossState.P2_ARRIVE && b.ticksInState() > 5 && AutoShot.nearest(mc, com.groid.papon.boss.ColiseumCrowdEntity.class) != null) {
                go(2);
                AutoShot.run("give @s minecraft:netherite_sword{Unbreakable:1b}", "effect give @s absorption 100000 50 true", "effect give @s speed 100000 1 true", LAST ? "papon bossstate P4_RAGE" : "papon bossstate P4_FALL");
            }
            return;
        }
        if (b != null && b.getBossState() != last) {
            last = b.getBossState();
            PaponMod.LOG.info("[play] -> {} (stage hp {}, fps {})", last, b.getHealth(), mc.getFps());
            if (FILM && !last.name().startsWith("P2_")) Film.start();
            Film.mark(last.name());
        }
        if (mc.player.isDeadOrDying() && !died) { died = true; PaponMod.LOG.warn("[play] you died in {}", last); mc.player.respawn(); mc.setScreen(null); }
        if (step == 2) {
            if (b == null || !b.muertosFight() || !(b.getBossState() == BossState.IDLE || idle >= 0)) return;
            if (idle < 0) { idle = 0; Film.mark("FIGHT"); }
            idle++;
            AutoShot.whole(mc);
            if (!Cinematic.isActive()) fight(mc, b);
            if (idle == STAGE[0]) hp(b, 0.16F);
            if (idle == STAGE[1]) hp(b, 0.08F);
            if (idle >= STAGE[2] && idle % 20 == 0 || NO_FIGHT && idle > 60 && idle % 20 == 0) {
                AutoShot.run("data merge entity @e[type=papon:papon_boss,limit=1,sort=nearest] {Health:1f}", "execute as @s run damage @e[type=papon:papon_boss,limit=1,sort=nearest] 1000 minecraft:player_attack by @s");
            }
            if (b.getBossState().theEnd()) { hands(mc, false); go(3); }
            return;
        }
        // his death, the credits, the finale: nothing of ours in it; back at the truck there is somebody behind the counter
        if (step == 3) {
            // (play:check: a quarter of a minute of each, then on)
            if (CHECK && b != null && b.getBossState() == BossState.P5_FALL && b.ticksInState() == 900) AutoShot.run("papon bossstate P5_FAREWELL");
            if (CHECK && since % 100 == 0) AutoShot.run("papon credits " + (com.groid.papon.credits.Credits.END - 60));
            if (since % 200 == 0) PaponMod.LOG.info("[play] {} in {} fps {}", since, mc.level.dimension().location(), mc.getFps());
            String where = mc.level.dimension().location().getPath();
            if (where.equals("finale") && seen == 0) { seen = 1; Film.mark("AWAY"); }
            if (seen == 0 || where.equals("finale")) return;
            if (seen == 1) { seen = 2; Film.mark("BACK"); }
            if (SHORT) { end(mc, "short"); return; }
            TacoVendorEntity v = AutoShot.nearest(mc, TacoVendorEntity.class);
            if (v == null) return;
            if (b == null && !Cinematic.isActive() && pillow < 0) AutoShot.lookAtPoint(mc, v.position().add(0, 1.4, 0));
            if (pillow < 0 && mc.player.getInventory().countItem(ModItems.BODY_PILLOW.get()) > 0) { pillow = since; Film.mark("PILLOW"); }
            if (pillow < 0) return;
            int k = since - pillow;
            if (k == 70) AutoShot.frontOfWindow(mc, 4.0, 0.8);
            if (k == 100) com.groid.papon.client.ClientHooks.openTacoMenu(v.getId());
            if (k == 130 && mc.screen != null) mc.screen.setFocused(mc.screen.children().get(1));
            if (k == 160) { PaponNetwork.orderTaco(v.getId(), 3); mc.setScreen(null); }
            if (k > 160 && k < 420) AutoShot.lookAtPoint(mc, v.position().add(0, 1.6, 0));
            if (k == 420) end(mc, "done");
        }
    }

    /** -Pautoshot=play:end: /papon ending, and every tick of the way from his last picture into the credits and out of them into the finale: what is up, what is heard, a picture every third. */
    private static void ending(Minecraft mc, int tick) {
        if (tick == 250) AutoShot.run("papon ending 6");
        if (tick < 262) return;
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        var c = com.groid.cine.client.ClientScenes.ctx();
        String on = c == null ? "none" : c.key + " " + c.t();
        boolean credits = com.groid.cine.client.ClientScenes.running(com.groid.papon.credits.Credits.KEY), finale = com.groid.cine.client.ClientScenes.running(com.groid.papon.finale.Ofrenda.KEY);
        if (credits) shown++;
        if (finale) last3++;
        boolean dark = b != null && b.getBossState() == BossState.P5_FAREWELL && b.ticksInState() > com.groid.papon.boss.DeathScene.at("black") - 10 || b != null && b.getBossState() == BossState.DEATH || shown > 0;
        if (dark && (shown < 150 || !credits) && last3 < FIRST) {
            PaponMod.LOG.info("[end] tick {} boss {} camera {} scene {} fps {}", tick, b == null ? null : b.getBossState() + " " + b.ticksInState(), Cinematic.isActive(), on, mc.getFps());
            if (tick % 3 == 0) AutoShot.shot(mc, String.format(java.util.Locale.ROOT, "end_%05d_%s", tick, on.replace(' ', '_').replace(':', '_')));
        }
        if (shown == 150) AutoShot.run("papon credits " + (com.groid.papon.credits.Credits.END - 60));
        if (last3 == FIRST) AutoShot.run("papon finale " + (com.groid.papon.finale.Ofrenda.END - 60));
        // out of the finale: his ghost at the truck, and nobody and nothing seen before him
        if (last3 >= FIRST) {
            boolean open = b != null && b.getBossState() == BossState.P6_OPEN;
            if (open) opened++;
            if (!finale || open) {
                PaponMod.LOG.info("[end] tick {} back: boss {} camera {} scene {}", tick, b == null ? null : b.getBossState() + " " + b.ticksInState(), Cinematic.isActive(), on);
                if (tick % 3 == 0) AutoShot.shot(mc, String.format(java.util.Locale.ROOT, "end_%05d_back_%d", tick, opened));
            }
        }
        if (opened == 130 || tick > 6000) end(mc, opened >= 130 ? "done" : "never got there");
    }

    /** How much of the finale is played before it is cut short (play:end:long: his altar, whole). */
    private static final int FIRST = MODE.contains(":long") ? 1000 : 170;
    private static int shown, last3, opened;

    /** What was heard on the way. */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    static final class Heard {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void on(net.minecraftforge.client.event.sound.PlayStreamingSourceEvent e) { if (END) PaponMod.LOG.info("[end] music {}", e.getSound().getLocation()); }
    }

    private static void go(int to) { step = to; since = 0; PaponMod.LOG.info("[play] step {}", to); }

    private static void end(Minecraft mc, String why) {
        PaponMod.LOG.info("[play] {}", why);
        Film.mark("END");
        Film.stop();
        mc.stop();
    }

    private static void hp(PaponBossEntity b, float share) {
        AutoShot.run(String.format(java.util.Locale.ROOT, "data merge entity @e[type=papon:papon_boss,limit=1,sort=nearest] {Health:%.1ff}", b.getMaxHealth() * share));
    }

    /** Somebody playing: round him, in and out, never still, a blow whenever he is close enough. */
    private static void fight(Minecraft mc, PaponBossEntity b) {
        Vec3 d = b.position().add(0, b.getBbHeight() * 0.5, 0).subtract(mc.player.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F, pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        mc.player.setYRot(mc.player.getYRot() + Mth.wrapDegrees(yaw - mc.player.getYRot()) * 0.22F);
        mc.player.setXRot(mc.player.getXRot() + (Mth.clamp(pitch, -35, 25) - mc.player.getXRot()) * 0.18F);
        double far = d.horizontalDistance();
        hands(mc, true);
        mc.options.keyUp.setDown(far > 6 || idle / 50 % 3 == 0 && far > 2.6);
        mc.options.keyDown.setDown(far < 5 && idle / 50 % 3 == 1);
        mc.options.keyLeft.setDown(idle / 70 % 2 == 0);
        mc.options.keyRight.setDown(idle / 70 % 2 == 1);
        mc.options.keySprint.setDown(far > 9);
        mc.options.keyJump.setDown(idle % 46 < 2);
        if (d.length() < 4.6 && mc.player.getAttackStrengthScale(0) > 0.95F && mc.gameMode != null) {
            mc.gameMode.attack(mc.player, b);
            mc.player.swing(InteractionHand.MAIN_HAND);
        }
    }

    private static void hands(Minecraft mc, boolean on) {
        if (on) return;
        for (var k : new net.minecraft.client.KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keySprint, mc.options.keyJump}) k.setDown(false);
    }
}
