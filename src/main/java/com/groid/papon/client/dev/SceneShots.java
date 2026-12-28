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
 * -Pautoshot=scene:truck[:every] (a state after that, scene:guardian:5:P4_TOBAND, goes straight to it: quick, and NOT how the fight gets there, only for chasing a bug) (salt, wake, apology, open, god, tale, guardian, death; several in one run: scene:open+god+tale+guardian+death:5, death last): one of the
 * fight's cutscenes as the game plays it, a frame every so many ticks (2) to
 * run/screenshots/scene/&lt;scene&gt;_&lt;n&gt;_&lt;STATE&gt;_&lt;tick&gt;.png, half size, HUD on; every sound it plays, with how loud it is at the camera, and every
 * second where he, you and the camera are, in the log ("[scene]"). tools/fight_game.py lays the frames beside the drawn ones.
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
final class SceneShots {
    private static final String MODE = System.getProperty("papon.autoshot", "");
    static final boolean ON = MODE.startsWith("scene:");
    private static final String[] ARGS = MODE.split(":");
    /** The scenes of this run, one after the other; the one that is on. */
    private static final String[] QUEUE = ON ? ARGS[1].split("\\+") : new String[]{""};
    private static int at, began;
    private static String scene() { return QUEUE[at]; }
    private static final int EVERY = ARGS.length > 2 && MODE.startsWith("scene:") ? Integer.parseInt(ARGS[2]) : 2;
    /** The states a scene is made of. */
    private static final Map<String, List<BossState>> STATES = Map.of(
            "open", List.of(BossState.P6_OPEN),
            "god", List.of(BossState.P3_RETURN, BossState.P3_BLACKOUT, BossState.P3_SERENADE, BossState.P3_ASCEND, BossState.P3_VERDICT, BossState.P3_TOSS, BossState.P3_TO_CAR, BossState.P3_CRUSH, BossState.P3_SHOWCAR, BossState.P3_GO, BossState.P3_DANCE),
            "tale", List.of(BossState.P4_FALL, BossState.P4_RISEUP, BossState.P4_IGNIS, BossState.P4_PROPHECY, BossState.P4_THRONE),
            "guardian", List.of(BossState.P4_BRETHREN, BossState.P4_SOULS, BossState.P4_HALFBAKED, BossState.P4_BOW, BossState.P4_SERPENTS, BossState.P4_TALKING, BossState.P4_TOBAND, BossState.P4_HONOR, BossState.P4_MUCHACHAS, BossState.P4_GOODTIME),
            "death", List.of(BossState.P5_FALL, BossState.P5_YOU, BossState.P5_GOODBYE, BossState.P5_LOOSE, BossState.P5_THRONE, BossState.P5_FAREWELL),
            "truck", List.of(BossState.TRUCK, BossState.LEAP_OUT, BossState.CHUG, BossState.ROAR, BossState.WEAK),
            "salt", List.of(BossState.P2_KNEEL, BossState.P2_TALK, BossState.P2_SEASON, BossState.P2_SCREAM),
            "wake", List.of(BossState.P2_ARRIVE, BossState.P2_NOTICE, BossState.P2_MARCH, BossState.P2_WAKE, BossState.P2_WAIT, BossState.P2_KICK, BossState.P2_COUNT),
            "apology", List.of(BossState.P2_COUNT, BossState.P2_SHOWTIME, BossState.P2_APOLOGY, BossState.P2_HYPE, BossState.P2_ROSE, BossState.P2_RESUME));

    /** What a scene in his bowl is asked for with: the blow that leads to it, always, and everything the fight plays between that and the scene (2026-12-24, the user: "fix the way you test in game,
     *  because its not correct": the last transition was asked for out of the middle of his arrival, his band asleep in it, no night, no fog; now all of scene 5 plays before it, two minutes, not filmed). */
    private static final Map<String, String> ASK = Map.of("god", "P3_KNOCKBACK", "tale", "P4_FALL", "guardian", "P4_FALL", "death", "P5_FALL");

    private static BossState last;
    private static int n, over = -1;
    private static String where = "";

    private SceneShots() {}

    static void tick(Minecraft mc, int tick) {
        if (tick == 1) {
            File dir = new File(mc.gameDirectory, "screenshots/scene");
            dir.mkdirs();
            for (String q : QUEUE) {
                File[] old = dir.listFiles((d, f) -> f.startsWith(q + "_"));
                if (old != null) for (File f : old) f.delete();
            }
        }
        // (saved dead by the run before)
        if (tick == 20 && at == 0 && mc.player.isDeadOrDying()) { mc.player.respawn(); mc.setScreen(null); }
        int k = tick - began;
        boolean window = scene().equals("truck") || scene().equals("open"), more = at + 1 < QUEUE.length;
        // (between two scenes in the bowl it stays as it is)
        // (before the first: everything an old run left, wherever you wake up; a house of his with him in it was let stand, and four of him were in the film)
        if (at == 0 && k < 100 && k % 6 == 0 || (window || !inBowl(mc)) && (k == 45 || k == 95) || over > 0 && tick == over + 80 && (window || !more)) clear(mc);
        if (k > 100 && tick % 5 == 0) alone(mc);
        if (window) truck(mc, k);
        else if (scene().equals("apology") || scene().equals("salt") || scene().equals("wake")) { if (!joined) aura(k); }
        else bowl(mc, k);
        if (tick == 24000) mc.stop();
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        // (whether he is still about or not: a run whose boss had gone stayed open)
        if (over > 0 && tick >= over + 90) { if (more) next(tick); else mc.stop(); return; }
        if (b == null) {
            // (scene 8 lets go of him the tick it ends: the rest of the queue was never filmed)
            if (n > 100 && over < 0) { over = tick; PaponMod.LOG.info("[check] {}: {} {}", scene(), WRONG.isEmpty() ? "PASS" : "FAIL", WRONG.isEmpty() ? BLACK.get() + " black frames" : WRONG); }
            return;
        }
        BossState s = b.getBossState();
        int t = b.ticksInState();
        where = s + " " + t;
        if (s != last) {
            PaponMod.LOG.info("[scene] {} -> {} (fps {}, film {})", last, s, mc.getFps(), Cinematic.isActive());
            last = s;
        }
        // one runs straight on into the next
        if (n > 100 && more && over < 0 && STATES.get(QUEUE[at + 1]).contains(s)) { verdict(); next(tick); }
        boolean in = STATES.get(scene()).contains(s);
        if (over < 0) check(mc, b, s, in);
        if (in && over < 0) {
            if (n++ % EVERY == 0) frame(mc, String.format(Locale.ROOT, "%s_%04d_%s_%03d", scene(), n - 1, s, t));
            if (mc.screen != null) { PaponMod.LOG.info("[scene] {} closing {}", where, mc.screen.getClass().getName()); mc.setScreen(null); }
            if (t % 20 == 0) {
                Vec3 c = mc.gameRenderer.getMainCamera().getPosition();
                PaponMod.LOG.info("[scene] {} he {} yaw {} you {} camera {} show {} saving {} fps {}", where, at(b.position()), (int) b.getYRot(), at(mc.player.position()), at(c), com.groid.papon.client.GodFx.cost, SAVING.get(), mc.getFps());
            }
        }
        // and what you are left with once it lets go
        if (n > 100 && !in && over < 0) {
            over = tick;
            verdict();
        }
        if (over > 0 && tick <= over + 60 && tick % 10 == 0) frame(mc, String.format(Locale.ROOT, "%s_%04d_after_%s_%03d", scene(), n + tick - over, s, t));
    }

    private static void verdict() {
        List<BossState> missed = STATES.get(scene()).stream().filter(q -> !SEEN.contains(q)).toList();
        if (!missed.isEmpty() && ARGS.length < 4) wrong("never played: " + missed);
        for (var q : com.groid.papon.boss.GuardianBand.SAID) if (SEEN.contains(q.in()) && !HEARD.contains("voice.band." + q.line())) wrong("said, never heard: " + q.line());
        if (SEEN.contains(BossState.P4_MUCHACHAS) && DRAWN.get() == 0) wrong("the muchachas were never drawn");
        PaponMod.LOG.info("[check] {}: {} {}", scene(), WRONG.isEmpty() ? "PASS" : "FAIL", WRONG.isEmpty() ? BLACK.get() + " black frames" : WRONG);
    }

    /** What is wrong with the run itself or with the picture, whatever it looks like: said once each in the log ("[check]"), and all of it at the end of the scene. */
    private static final java.util.Set<String> WRONG = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());
    private static final java.util.Set<BossState> SEEN = java.util.EnumSet.noneOf(BossState.class);

    /** The band's lines that got as far as the speakers; how often a muchacha was drawn. */
    private static final java.util.Set<String> HEARD = new java.util.HashSet<>();
    private static final java.util.concurrent.atomic.AtomicInteger DRAWN = new java.util.concurrent.atomic.AtomicInteger();

    @SubscribeEvent
    static void onDrawn(software.bernie.geckolib.event.GeoRenderEvent.Entity.Post e) { if (ON && e.getEntity() instanceof com.groid.papon.boss.SalsaDancerEntity) DRAWN.incrementAndGet(); }

    private static void wrong(String what) { if (WRONG.add(what)) PaponMod.LOG.warn("[check] {}: {}", where, what); }

    private static void check(Minecraft mc, PaponBossEntity b, BossState s, boolean in) {
        if (!in) return;
        SEEN.add(s);
        if (s == BossState.P4_MUCHACHAS && b.ticksInState() % 20 == 0) {
            var girls = mc.level.getEntitiesOfClass(com.groid.papon.boss.SalsaDancerEntity.class, b.getBoundingBox().inflate(160));
            PaponMod.LOG.info("[scene] {} muchachas here {} drawn {}: {}", where, girls.size(), DRAWN.get(), girls.stream().map(g -> at(g.position()) + " " + g.getDancerState() + (g.isInvisible() ? " invisible" : "")).toList());
        }
        // (killed by his fight in the middle of his death, and the film went on without anybody in it)
        if (mc.player.isDeadOrDying()) { wrong("you died in " + s); PaponMod.LOG.info("[check] {}: FAIL {}", scene(), WRONG); mc.stop(); }
        // (full health and a flinch is the fight letting go of them as he falls: 40 back to their own 20)
        if (mc.player.hurtTime > 0 && b.ticksInState() > 12 && mc.player.getHealth() < mc.player.getMaxHealth()) wrong("you were hurt in " + s + " (" + mc.player.getHealth() + " left)");
        if (s.theEnd() && b.ticksInState() > 45) {
            // (2026-12-25: he was at his jefe's side in the simulator, and on the stage in the game; the fight's serpents came back over them; you were in none of it)
            if (!mc.level.getEntitiesOfClass(com.groid.papon.boss.SkySerpentEntity.class, b.getBoundingBox().inflate(300)).isEmpty()) wrong("the fight's serpents are there in " + s);
            if (s == BossState.P5_YOU || s == BossState.P5_GOODBYE) for (var m : mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(160)))
                if (!m.hired() && m.getRole().singer() && m.distanceTo(b) > 8) wrong("his maestro is not at his side in " + s);
            if (com.groid.papon.boss.DeathScene.you(s, b.ticksInState()) != null && !mc.player.noCulling) wrong("you may be left out of " + s);
        }
        if (b.ticksInState() > 5 && !Cinematic.isActive() && !(s == BossState.ROAR && b.ticksInState() >= 30)) wrong("no cutscene camera in " + s);
        if (s.phaseFour() || s.theEnd()) for (var m : mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, b.getBoundingBox().inflate(160)))
            if (!m.hired() && m.getBandState().ordinal() < com.groid.papon.boss.BandState.GRAB.ordinal()) wrong("his band is not up: " + m.getBandState() + " in " + s);
    }

    /** In the dark, before anything comes to him in it, there is nothing in the picture at all (between the bars: his words are under it). */
    private static void dark(NativeImage p, String name) {
        int lit = 0, seen = 0;
        for (int y = p.getHeight() * 14 / 100; y < p.getHeight() * 85 / 100; y += 2) for (int x = 0; x < p.getWidth(); x += 2) {
            int c = p.getPixelRGBA(x, y);
            seen++;
            if (Math.max(c & 255, Math.max(c >> 8 & 255, c >> 16 & 255)) > 6) lit++;
        }
        if (lit > 0) wrong(String.format(Locale.ROOT, "not black: %.2f%% of %s", 100.0 * lit / seen, name));
        else BLACK.incrementAndGet();
    }

    private static final java.util.concurrent.atomic.AtomicInteger BLACK = new java.util.concurrent.atomic.AtomicInteger();

    /** This scene runs straight on from the one before: he is there already (another of him walked into the arrival). */
    private static boolean joined;

    private static void next(int tick) {
        at++;
        joined = last != null && STATES.get(scene()).contains(last);
        began = tick;
        n = 0;
        over = -1;
        WRONG.clear();
        SEEN.clear();
        asked = false;
        PaponMod.LOG.info("[scene] next: {}", scene());
    }

    private static boolean asked;

    private static boolean inBowl(Minecraft mc) {
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        return b != null && b.inColiseum();
    }

    /** Phases three and four and his end: into the bowl the quick way (his arrival cut short), and the scene asked for. */
    private static void bowl(Minecraft mc, int k) {
        PaponBossEntity b = AutoShot.nearest(mc, PaponBossEntity.class);
        if (asked || b != null && STATES.get(scene()).contains(b.getBossState())) return;
        if (b == null || !b.inColiseum()) { aura(k); return; }
        BossState s = b.getBossState();
        boolean there = s == BossState.P2_ARRIVE && b.ticksInState() > 5 || !s.atWindow() && s.ordinal() > BossState.P2_ARRIVE.ordinal() && k > 20;
        if (!there || AutoShot.nearest(mc, com.groid.papon.boss.ColiseumCrowdEntity.class) == null) return;
        // (after "guardian" with the dead all round you. Not by blows any more: no stage of his last phase can be skipped, and whoever stands still for them dies in El Juicio Final)
        if (scene().equals("death") && b.muertosFight() && k < 200) return;
        asked = true;
        AutoShot.run("effect give @s regeneration 100000 4 true", "papon bossstate " + (ARGS.length > 3 ? ARGS[3] : ASK.get(scene())));
    }

    /** Whatever the last run left standing goes without a word: killed, he plays his death scene (and that was filmed instead). */
    static void clear(Minecraft mc) {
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

    /** One of him, ever (2026-12-24: four were filmed on top of one another): any other that turns up, out of a chunk an old run saved, goes at once; so does a second house or band. */
    private static void alone(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> {
            List<PaponBossEntity> all = new java.util.ArrayList<>();
            for (var level : server.getAllLevels()) for (var e : level.getAllEntities()) if (e instanceof PaponBossEntity b && !b.isRemoved()) all.add(b);
            if (all.size() < 2) return;
            // (the one whose scene is on; else the youngest: the one this run asked for)
            PaponBossEntity keep = all.stream().max(java.util.Comparator.comparing((PaponBossEntity b) -> STATES.get(scene()).contains(b.getBossState())).thenComparing(net.minecraft.world.entity.Entity::getId)).orElseThrow();
            PaponMod.LOG.warn("[scene] {} of him: only {} stays", all.size(), keep.getId());
            for (PaponBossEntity b : all) if (b != keep) b.discard();
        });
    }

    private static void truck(Minecraft mc, int tick) {
        switch (tick) {
            case 40 -> AutoShot.run("gamemode survival", "effect give @s resistance 100000 4 true", "effect give @s saturation 100000 1 true", "time set 5000", "gamerule doDaylightCycle false",
                    "weather clear 100000", "gamerule doMobSpawning false", "papon escort true", "tp @s 4000 200 4000");
            case 100 -> AutoShot.run("execute positioned 4000 0 4000 positioned over motion_blocking_no_leaves rotated 0 0 run papon tacoline");
            // off to the side and turned away: the scene itself has to put you in line
            case 200 -> AutoShot.frontOfWindow(mc, 9, 4);
            case 260 -> AutoShot.run(scene().equals("open") ? "papon shop" : "papon fraud");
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
            case 6000 -> { if (!ASK.containsKey(scene())) Minecraft.getInstance().stop(); }
            default -> {}
        }
    }

    private static String at(Vec3 p) { return String.format(Locale.ROOT, "%.1f %.1f %.1f", p.x, p.y, p.z); }

    /** Pictures still being written: while there are many, a low frame rate is the film's own doing. */
    private static final java.util.concurrent.atomic.AtomicInteger SAVING = new java.util.concurrent.atomic.AtomicInteger();

    private static void frame(Minecraft mc, String name) {
        NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        SAVING.incrementAndGet();
        PaponBossEntity him = AutoShot.nearest(mc, PaponBossEntity.class);
        boolean black = him != null && him.getBossState() == BossState.P4_HALFBAKED && him.ticksInState() > 1 && him.ticksInState() < 230;
        Util.ioPool().execute(() -> {
            try (full; NativeImage half = new NativeImage(full.getWidth() / 2, full.getHeight() / 2, false)) {
                full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), half);
                if (black) dark(half, name);
                half.writeToFile(new File(mc.gameDirectory, "screenshots/scene/" + name + ".png"));
            } catch (Exception e) {
                PaponMod.LOG.error("[scene] {}", name, e);
            } finally { SAVING.decrementAndGet(); }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onSound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (!ON || s == null || last == null || !STATES.get(scene()).contains(last)) return;
        Minecraft mc = Minecraft.getInstance();
        try {
            s.resolve(mc.getSoundManager());
            double d = s.isRelative() ? 0 : mc.gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(s.getX(), s.getY(), s.getZ()));
            double reach = Math.max(1, s.getVolume()) * s.getSound().getAttenuationDistance();
            double loud = Math.min(1, s.getVolume()) * (s.getAttenuation() == SoundInstance.Attenuation.NONE ? 1 : Math.max(0, 1 - d / reach)) * mc.options.getSoundSourceVolume(s.getSource());
            HEARD.add(s.getLocation().getPath());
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
