package com.groid.papon.client.dev;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.groid.papon.PaponMod;
import com.groid.papon.client.fight.FightFilm;
import com.groid.papon.client.fight.Film;
import com.groid.papon.client.fight.Stage;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * -Pretake: the fight's cutscenes, looked at (dev only; tools/retake.py drives it). One client stays up; it reads its orders from
 * run/retake/ask.txt (a line each: {@code cmd <command>}, {@code wait <ticks>}, {@code until <KEY> [timeout]}, {@code roll <name>},
 * {@code cut}, {@code shot <name>}, {@code reload} (the takes, newly compiled into build/takes, without a restart), {@code quit}) and writes
 * run/retake/done.txt when they are carried out. Rolling, every take is photographed near its start, its middle and its end
 * (run/retake/&lt;name&gt;/&lt;n&gt;_&lt;KEY&gt;_&lt;take&gt;_&lt;1..3&gt;.png) and every tick of the scene and of the camera noted down (trace.jsonl), what the
 * engine's simulator films the takes over (src/test: FightSim).
 */
@Mod.EventBusSubscriber(modid = PaponMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class Retake {
    private static final String BOOK = System.getProperty("papon.retake", "");
    private static final boolean ON = !BOOK.isEmpty();
    private static final Gson GSON = new Gson();
    private static final float[] AT = {0.12F, 0.52F, 0.93F};

    private static final Deque<String> orders = new ArrayDeque<>();
    private static int wait, idle, ticks, n, snapped;
    private static String until = "", rolling = "", what = "";
    private static PrintWriter trace;
    private static String asked;
    private static boolean opened;

    private Retake() {}

    private static Path dir() { return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().resolve("retake"); }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (!opened && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                opened = true;
                open(mc);
            }
            return;
        }
        if (ticks++ == 0) {
            mc.options.pauseOnLostFocus = false;
            say("ready");
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen) mc.player.respawn();
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (trace != null) record(mc);
        try {
            step(mc);
        } catch (Exception e) {
            PaponMod.LOG.error("[retake]", e);
            say("error " + e);
            orders.clear();
        }
    }

    private static void open(Minecraft mc) {
        String w = "retake";
        if (mc.getLevelSource().levelExists(w)) {
            mc.createWorldOpenFlows().loadLevel(new TitleScreen(), w);
            return;
        }
        GameRules rules = new GameRules();
        mc.createWorldOpenFlows().createFreshLevel(w, new LevelSettings(w, GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT),
                new WorldOptions(20261222L, false, false), reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions());
    }

    private static void step(Minecraft mc) throws Exception {
        Path ask = dir().resolve("ask.txt");
        if (orders.isEmpty() && ticks % 5 == 0 && Files.exists(ask)) {
            for (String l : Files.readAllLines(ask)) if (!l.isBlank()) orders.add(l.strip());
            Files.delete(ask);
            Files.deleteIfExists(dir().resolve("done.txt"));
            orders.add("done");
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (!until.isEmpty()) {
            boolean there = until.equals("END") ? FightFilm.key().isEmpty() : FightFilm.key().equals(until);
            if (!there && idle-- > 0) return;
            if (!there) PaponMod.LOG.warn("[retake] gave up waiting for {} (on {})", until, FightFilm.key());
            until = "";
        }
        while (!orders.isEmpty()) {
            String[] o = orders.poll().split(" ", 2);
            String a = o.length > 1 ? o[1] : "";
            switch (o[0]) {
                case "cmd" -> mc.player.connection.sendCommand(a);
                case "wait" -> { wait = Integer.parseInt(a); return; }
                case "until" -> {
                    String[] u = a.split(" ");
                    until = u[0];
                    idle = u.length > 1 ? Integer.parseInt(u[1]) : 1200;
                    return;
                }
                case "roll" -> roll(a);
                case "cut" -> cut();
                case "look" -> { String[] u = a.split(" "); mc.player.setYRot(Float.parseFloat(u[0])); mc.player.setXRot(Float.parseFloat(u[1])); }
                case "shot" -> asked = a;
                case "reload" -> reload();
                case "done" -> say("done");
                case "quit" -> { cut(); say("bye"); mc.stop(); }
                default -> PaponMod.LOG.warn("[retake] no order {}", o[0]);
            }
        }
    }

    private static void say(String s) {
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve("done.txt"), s + "\n");
        } catch (IOException e) { PaponMod.LOG.error("[retake]", e); }
    }

    private static void roll(String name) throws IOException {
        cut();
        rolling = name;
        Files.createDirectories(dir().resolve(name));
        trace = new PrintWriter(Files.newBufferedWriter(dir().resolve(name).resolve("trace.jsonl")));
        n = 0;
        what = "";
        traced = null;
        built = null;
        FightFilm.watch = Retake::note;
    }

    private static void cut() {
        FightFilm.watch = null;
        rolling = "";
        if (trace != null) trace.close();
        trace = null;
    }

    private static Film.Frame last;
    private static Stage lastStage;

    private static void note(Stage s, Film.Frame f) {
        last = f;
        lastStage = s;
    }

    /** The scene as it was this tick: everything the takes are pure functions of, and what everybody is saying. */
    private static void record(Minecraft mc) {
        List<Stage> l = FightFilm.stages();
        if (l.isEmpty() || l.get(l.size() - 1) == traced) return;
        Stage s = traced = l.get(l.size() - 1);
        boolean arena = !s.extra().isEmpty() && !s.extra().equals("0.0") || s.centre().y > 200;
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(s.centre());
        if (!at.equals(built)) {
            built = at;
            set(mc, at, arena);
        }
        JsonObject o = new JsonObject();
        o.add("stage", GSON.toJsonTree(s));
        JsonObject said = new JsonObject();
        String his = "";
        for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(90)))
            if ((e instanceof com.groid.papon.boss.PaponBossEntity || e instanceof com.groid.papon.entity.npc.TacoVendorEntity)
                    && !((com.groid.papon.entity.Speech.Speaker) e).getSpeech().isEmpty()) his = ((com.groid.papon.entity.Speech.Speaker) e).getSpeech();
        if (!his.isEmpty()) said.addProperty("him", his);
        for (var m : mc.level.getEntitiesOfClass(com.groid.papon.boss.MariachiEntity.class, new net.minecraft.world.phys.AABB(at).inflate(90)))
            if (!m.hired() && !m.getSpeech().isEmpty()) said.addProperty(m.getRole().singer() ? "singer" : "band:" + m.getRole(), m.getSpeech());
        if (said.size() > 0) o.add("said", said);
        trace.println(GSON.toJson(o));
    }

    private static Stage traced;
    private static net.minecraft.core.BlockPos built;

    /** The solid set round {@code at}, its outer blocks only: "x,y,z" from there. */
    private static void set(Minecraft mc, net.minecraft.core.BlockPos at, boolean arena) {
        int far = arena ? 78 : 30, up = arena ? 44 : 22;
        StringBuilder b = new StringBuilder();
        var p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int y = -5; y <= up; y++) for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
            if (!solid(mc, p.setWithOffset(at, x, y, z))) continue;
            boolean seen = false;
            for (var d : net.minecraft.core.Direction.values()) if (!solid(mc, p.setWithOffset(at, x + d.getStepX(), y + d.getStepY(), z + d.getStepZ()))) { seen = true; break; }
            if (seen) b.append(x).append(',').append(y).append(',').append(z).append(' ');
        }
        JsonObject o = new JsonObject();
        o.addProperty("set", at.getX() + "," + at.getY() + "," + at.getZ());
        o.addProperty("blocks", b.toString());
        trace.println(GSON.toJson(o));
    }

    private static boolean solid(Minecraft mc, net.minecraft.core.BlockPos p) {
        var st = mc.level.getBlockState(p);
        return !st.isAir() && !st.getCollisionShape(mc.level, p, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty()
                && !net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock()).getPath().contains("barrier");
    }

    /** After the frame with its bars and grade: the pictures. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END || Minecraft.getInstance().level == null) return;
        if (asked != null) {
            save(dir().resolve(asked + ".png"));
            asked = null;
        }
        if (rolling.isEmpty() || last == null) return;
        Film.Frame f = last;
        Stage s = lastStage;
        last = null;
        String now = s.key() + "/" + f.take().name;
        if (!now.equals(what)) {
            what = now;
            n++;
            snapped = 0;
        }
        List<com.groid.papon.client.fight.Take> all = FightFilm.film() == null ? List.of() : FightFilm.film().takes;
        // a last take runs on for as long as the state does: taken at what it is likely to last
        float to = f.take().to > 9000 || !all.isEmpty() && f.take() == all.get(all.size() - 1) && f.take().to > f.take().from + 200 ? f.take().from + 40 : f.take().to;
        if (snapped < AT.length && s.t() >= f.take().from + (to - f.take().from) * AT[snapped]) {
            snapped++;
            save(dir().resolve(rolling).resolve(String.format(Locale.ROOT, "%03d_%s_%s_%d.png", n, s.key(), f.take().name, snapped)));
        }
    }

    private static void save(Path p) {
        NativeImage full = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
        net.minecraft.Util.ioPool().execute(() -> {
            try (full; NativeImage small = new NativeImage(640, 360, false)) {
                full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), small);
                Files.createDirectories(p.getParent());
                small.writeToFile(p);
            } catch (Exception e) { PaponMod.LOG.error("[retake]", e); }
        });
    }

    /** The takes as they are in build/takes now: FightTakes and Lens (and theirs) out of a loader that looks there first. */
    @SuppressWarnings("unchecked")
    private static void reload() throws Exception {
        Path at = Path.of(BOOK);
        ClassLoader cl = new ClassLoader(FightFilm.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.startsWith("com.groid.papon.client.fight.FightTakes") && !name.startsWith("com.groid.papon.client.fight.Lens")) return super.loadClass(name, resolve);
                Class<?> c = findLoadedClass(name);
                if (c != null) return c;
                try {
                    byte[] b = Files.readAllBytes(at.resolve(name.replace('.', '/') + ".class"));
                    return defineClass(name, b, 0, b.length);
                } catch (IOException e) { throw new ClassNotFoundException(name, e); }
            }
        };
        Method film = Class.forName("com.groid.papon.client.fight.FightTakes", true, cl).getMethod("film", Stage.class);
        FightFilm.book = (Function<Stage, Film>) s -> {
            try {
                return (Film) film.invoke(null, s);
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        };
        PaponMod.LOG.info("[retake] new takes");
    }
}
