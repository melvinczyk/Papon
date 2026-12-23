package com.groid.papon.client.dev;

import com.groid.papon.finale.client.MobActs;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * (2026-12-21, the user: "when you make the renders and simulations you need to include the actual mobs and mods they are from") the
 * finale's animatic drew every modded mob as a grey box. This records what the game actually draws for a mob: its renderer is run into a
 * recording buffer (whatever it is: vanilla parts, GeckoLib, Cataclysm's own models, layers and glows included), every vertex kept
 * (posed position, texture uv, colour) with the texture each render type binds, over an idle, a walk and what it does in the finale (finale/client/MobActs). The animatic
 * (tools/finale_animatic.py, tools/mob_meshes.py) draws those quads.
 *
 * <pre>
 * ./gradlew packLibs runClient -Pmobcapture=tools/finale_mobs.txt     (one entity id a line; run/mobcapture/&lt;ns&gt;__&lt;id&gt;/)
 * </pre>
 *
 * Out per mob: {@code mesh.json} (per layer: texture, render type, quad count; per clip its frames) and {@code frames.bin}
 * (little-endian float32: for each clip, each frame, each layer, each vertex x y z u v r g b a), the textures as PNGs.
 */
@Mod.EventBusSubscriber(modid = "papon", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MobCapture {
    private static final String LIST = System.getProperty("papon.mobcapture", "");
    /** A frame every so many ticks: every other one; every one of those that move fast and far. */
    private static final java.util.Set<String> FAST = java.util.Set.of("block_factorys_bosses:sandworm", "block_factorys_bosses:yeti");
    private static int step(String id) { return FAST.contains(id) ? 1 : 2; }
    private static final Pattern TEXTURE = Pattern.compile("texture\\[Optional\\[([a-z0-9_.\\-]+:[a-z0-9_./\\-]+)\\]");
    private static int wait = 60;
    private static boolean done;

    private MobCapture() {}

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (LIST.isEmpty() || done || e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || --wait > 0) return;
        done = true;
        Path out = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolve("mobcapture");
        List<String> ids;
        try {
            ids = Files.readAllLines(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve(LIST)).stream().map(String::trim)
                    .filter(s -> !s.isEmpty() && !s.startsWith("#")).toList();
            Files.createDirectories(out);
        } catch (IOException ex) {
            System.out.println("[mobcapture] cannot read " + LIST + ": " + ex);
            mc.stop();
            return;
        }
        StringBuilder report = new StringBuilder();
        for (String id : ids) {
            String r;
            try {
                r = capture(mc, id, out);
            } catch (Throwable ex) {
                r = "FAILED " + ex;
                ex.printStackTrace(System.out);
            }
            System.out.println("[mobcapture] " + id + ": " + r);
            report.append(id).append('\t').append(r).append('\n');
        }
        try {
            Files.writeString(out.resolve("report.txt"), report.toString());
        } catch (IOException ignored) {}
        mc.stop();
    }

    /** Out of a pack GeckoLib puts its example creeper over the game's own: the game's own back, as it is in the pack. */
    @Mod.EventBusSubscriber(modid = "papon", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Vanilla {
        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
        public static void onRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            if (!net.minecraftforge.fml.loading.FMLEnvironment.production) event.registerEntityRenderer(EntityType.CREEPER, net.minecraft.client.renderer.entity.CreeperRenderer::new);
        }
    }

    /** One layer: what one render type drew. */
    private static final class Layer {
        final String type;
        final ResourceLocation texture;
        final List<float[]> verts = new ArrayList<>();
        Layer(String type, ResourceLocation texture) { this.type = type; this.texture = texture; }
    }

    private static String capture(Minecraft mc, String id, Path out) throws IOException {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
        if (type == null || !ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(id))) return "MISSING (mod not loaded)";
        Entity en = type.create(mc.level);
        if (en == null) return "MISSING (cannot create)";
        en.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        en.setYRot(0);
        en.setXRot(0);
        if (en instanceof LivingEntity le) {
            le.yBodyRot = le.yBodyRotO = 0;
            le.yHeadRot = le.yHeadRotO = 0;
        }
        Path dir = out.resolve(id.replace(":", "__"));
        Files.createDirectories(dir);
        EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
        Map<String, List<List<Layer>>> clips = new LinkedHashMap<>();
        // alive a while first: whatever it does on arriving is over
        for (int i = 0; i < 80; i++) { MobActs.tick(en); face(en); if (i % 4 == 0) frame(d, en, id, "idle", i); }
        Files.writeString(dir.resolve("can.txt"), MobActs.describe(en));
        com.groid.papon.finale.client.MobRig rig = com.groid.papon.finale.client.MobRig.of(en, id);
        if (rig != null) Files.writeString(dir.resolve("rig.json"), rig.json());
        if (en.isMultipartEntity() && en.getParts() != null) System.out.println("[mobcapture] " + id + " is in parts: " + java.util.Arrays.stream(en.getParts()).map(p -> p.getClass().getSimpleName() + (d.getRenderer(p) instanceof net.minecraft.client.renderer.entity.NoopRenderer ? "" : " (" + d.getRenderer(p) + ")")).distinct().toList());
        Map<String, MobActs.Clip> all = MobActs.all(id);
        StringBuilder hands = new StringBuilder(), seats = new StringBuilder();
        for (Map.Entry<String, MobActs.Clip> c : all.entrySet()) {
            String clip = c.getKey();
            MobActs.Clip k = c.getValue();
            Double own = k.geo() == null ? null : MobActs.animations(en).get(k.geo());
            if (k.geo() != null && own == null) { System.out.println("[mobcapture] " + id + " has no animation " + k.geo()); continue; }
            int ticks = k.length() > 0 ? k.length() : (int) Math.round(own);
            MobActs.act(en, id, clip, "" + en.tickCount);
            MobActs.hands = MobActs.seat = null;
            List<String> seat = new ArrayList<>();
            List<List<Layer>> frames = new ArrayList<>();
            // (a change of clip is blended: a loop is recorded once it is in it)
            int lead = k.loop() ? Math.max(20, k.geo() == null ? 20 : ticks) : 0;
            for (int f = -lead; f < ticks; f++) {
                if (en instanceof LivingEntity le) {
                    le.walkAnimation.setSpeed(k.walk());
                    le.walkAnimation.update(k.walk(), 1F);
                }
                MobActs.tick(en);
                MobActs.hold(en, id, clip, f + lead);
                face(en);
                if (en instanceof LivingEntity le && k.walk() == 0) le.walkAnimation.setSpeed(0F);
                en.setDeltaMovement(0, 0, k.walk() > 0 ? 0.12 : 0);
                if (Math.floorMod(f, step(id)) == 0) { List<Layer> l = frame(d, en, id, clip, f + (k.loop() ? 0 : lead)); if (f >= 0) { frames.add(l); if (MobActs.seat != null) seat.add(java.util.Arrays.toString(MobActs.seat)); } }
            }
            clips.put(clip, frames);
            if (!seat.isEmpty()) seats.append(seats.length() == 0 ? "" : ",").append('"').append(clip).append("\":").append(seat);
            if (k.pose() != null && MobActs.hands != null) hands.append(hands.length() == 0 ? "" : ",").append('"').append(clip).append("\":").append(java.util.Arrays.toString(MobActs.hands));
        }
        // where its hands are at the end of each clip (right x y z, left x y z; the model's own blocks, before its renderer's scale)
        Files.writeString(dir.resolve("hands.json"), "{" + hands + "}");
        if (seats.length() > 0) Files.writeString(dir.resolve("neck.json"), "{" + seats + "}");
        return write(mc, id, en, clips, all, dir);
    }

    private static void face(Entity en) {
        en.setYRot(0);
        en.yRotO = 0;
        en.setXRot(0);
        en.xRotO = 0;
        en.setPosRaw(en.getX(), en.getY(), en.getZ());
        en.xo = en.xOld = en.getX();
        en.yo = en.yOld = en.getY();
        en.zo = en.zOld = en.getZ();
        if (en instanceof LivingEntity le) {
            le.yBodyRot = le.yBodyRotO = 0;
            le.yHeadRot = le.yHeadRotO = 0;
        }
    }

    private static List<Layer> frame(EntityRenderDispatcher d, Entity en, String id, String clip, float into) {
        Map<String, Layer> layers = new LinkedHashMap<>();
        MultiBufferSource src = rt -> {
            String name = rt.toString();
            Layer l = layers.computeIfAbsent(name, k -> new Layer(kind(name), texture(name)));
            return new Recorder(l);
        };
        d.render(en, 0, 0, 0, 0F, 0F, new PoseStack(), MobActs.bent(src, en, id, clip, into), 0xF000F0);
        MobActs.straighten(en);
        return new ArrayList<>(layers.values());
    }

    private static String kind(String rt) {
        int a = rt.indexOf('['), b = rt.indexOf(':');
        return a >= 0 && b > a ? rt.substring(a + 1, b) : rt;
    }

    private static ResourceLocation texture(String rt) {
        Matcher m = TEXTURE.matcher(rt);
        return m.find() ? new ResourceLocation(m.group(1)) : null;
    }

    private static String write(Minecraft mc, String id, Entity en, Map<String, List<List<Layer>>> clips, Map<String, MobActs.Clip> all, Path dir) throws IOException {
        StringBuilder js = new StringBuilder("{\"id\":\"").append(id).append("\",\"height\":").append(en.getBbHeight()).append(",\"width\":")
                .append(en.getBbWidth()).append(",\"hold\":[").append(String.join(",", clips.keySet().stream().filter(k -> !all.get(k).loop()).map(k -> "\"" + k + "\"").toList())).append("]").append(",\"step\":").append(step(id)).append(",\"clips\":{");
        int textures = 0, quads = 0;
        Map<ResourceLocation, String> saved = new LinkedHashMap<>();
        try (OutputStream o = Files.newOutputStream(dir.resolve("frames.bin")); DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(o))) {
            boolean firstClip = true;
            for (Map.Entry<String, List<List<Layer>>> c : clips.entrySet()) {
                js.append(firstClip ? "" : ",").append('"').append(c.getKey()).append("\":[");
                firstClip = false;
                boolean firstFrame = true;
                for (List<Layer> frame : c.getValue()) {
                    js.append(firstFrame ? "" : ",").append('[');
                    firstFrame = false;
                    boolean firstLayer = true;
                    for (Layer l : frame) {
                        String tex = "";
                        if (l.texture != null) {
                            tex = saved.computeIfAbsent(l.texture, r -> save(mc, r, dir));
                            if (!tex.isEmpty()) textures++;
                        }
                        int n = l.verts.size();
                        js.append(firstLayer ? "" : ",").append("{\"type\":\"").append(l.type).append("\",\"texture\":\"").append(tex).append("\",\"verts\":").append(n).append('}');
                        firstLayer = false;
                        quads += n / 4;
                        for (float[] v : l.verts) for (float x : v) out.writeInt(Integer.reverseBytes(Float.floatToIntBits(x)));
                    }
                    js.append(']');
                }
                js.append(']');
            }
        }
        js.append("},\"textures\":{");
        boolean first = true;
        for (Map.Entry<ResourceLocation, String> t : saved.entrySet()) {
            if (t.getValue().isEmpty()) continue;
            js.append(first ? "" : ",").append('"').append(t.getValue()).append("\":\"").append(t.getKey()).append('"');
            first = false;
        }
        js.append("}}");
        Files.writeString(dir.resolve("mesh.json"), js.toString());
        return "OK " + quads / Math.max(1, clips.values().stream().mapToInt(List::size).sum()) + " quads a frame, " + saved.size() + " textures, " + clips.keySet();
    }

    /** The texture's PNG next to the mesh (by the resource manager: dynamic textures that are not resources are left out). */
    private static String save(Minecraft mc, ResourceLocation r, Path dir) {
        var res = mc.getResourceManager().getResource(r);
        if (res.isEmpty()) return "";
        String name = r.getNamespace() + "__" + r.getPath().replace('/', '_');
        try (InputStream in = res.get().open()) {
            Files.write(dir.resolve(name), in.readAllBytes());
            return name;
        } catch (IOException ex) {
            return "";
        }
    }

    /** Keeps every vertex a renderer sends: position (already posed), uv, colour. */
    private static final class Recorder implements VertexConsumer {
        private final Layer layer;
        private float x, y, z, u, v, r = 1, g = 1, b = 1, a = 1;
        private int[] def;
        Recorder(Layer layer) { this.layer = layer; }

        @Override public VertexConsumer vertex(double x, double y, double z) { this.x = (float) x; this.y = (float) y; this.z = (float) z; return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { this.r = r / 255F; this.g = g / 255F; this.b = b / 255F; this.a = a / 255F; return this; }
        @Override public VertexConsumer uv(float u, float v) { this.u = u; this.v = v; return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {
            if (def != null) { r = def[0] / 255F; g = def[1] / 255F; b = def[2] / 255F; a = def[3] / 255F; }
            layer.verts.add(new float[]{x, y, z, u, v, r, g, b, a});
            r = g = b = a = 1;
        }
        @Override public void defaultColor(int r, int g, int b, int a) { def = new int[]{r, g, b, a}; }
        @Override public void unsetDefaultColor() { def = null; }
    }

    static {
        if (!LIST.isEmpty()) System.out.println("[mobcapture] will capture the mobs listed in " + LIST);
    }
}
