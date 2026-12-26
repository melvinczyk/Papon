package com.groid.papon.finale.client;

import com.groid.papon.client.dev.FinalePerf;
import com.groid.papon.finale.FinaleSet;
import com.groid.papon.finale.Lamps;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The finale lit in the game as the simulator draws it (2026-12-22, the user: "the lighting isnt consistnet with the simulation, its a lot worse actually"). Three things: the light
 * map is the scene's own while it plays ({@link Lamps#ordinary}: a night that can be seen into, at one brightness whatever the player's own is set to); the venue's blocks are drawn
 * over themselves in the show's light ({@link #blocks}); and everyone in the hall takes the light of where they stand from a texel of the light map set aside for them ({@link #light}),
 * so what glows of itself still does.
 */
public final class FinaleLight {
    private FinaleLight() {}

    /** The scene is playing (OfrendaScript). */
    static boolean on;
    private static final ResourceLocation MAP = new ResourceLocation("dynamic/light_map_1");

    /** What the camera sees this frame. */
    @javax.annotation.Nullable private static net.minecraft.client.renderer.culling.Frustum view;

    /** Whether a ball round a place is in the picture. */
    static boolean sees(Vec3 at, double r) { return view == null || view.isVisible(new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r)); }

    /** Whether somebody that wide and tall is: with room for arms in the air. */
    static boolean sees(Vec3 at, double wide, double tall) { double w = wide * 1.3 + 0.4; return view == null || view.isVisible(new AABB(at.x - w, at.y - 0.6, at.z - w, at.x + w, at.y + tall * 1.35 + 0.5, at.z + w)); }

    /** Whether anything of a car standing there can be seen past the hall's walls: from inside, only through what is open or glass. (Each of the two is as much to draw as half the crowd.) */
    static boolean seesCar(Vec3 at, float yaw, double k, Vec3 cam) {
        if (!sees(at.add(0, 1.2, 0), 4.5 * k)) return false;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || cam.z < FinaleSet.VENUE_Z0 || at.z > FinaleSet.VENUE_Z0) return true;
        double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int a = -2; a <= 2; a++) for (int b = -1; b <= 1; b++) for (int h = 0; h < 3; h++) {
            if (open(level, p, cam, at.add((fx * a * 1.4 + fz * b) * k, (0.15 + h * 0.95) * k, (fz * a * 1.4 - fx * b) * k))) return true;
        }
        return false;
    }

    /** Whether anything of somebody in the hall can be seen from the street: through the doorway or a window. From inside, always. */
    static boolean seesIn(Vec3 at, double wide, double tall, Vec3 cam) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || cam.z > FinaleSet.VENUE_Z0 - 2 || at.z < FinaleSet.VENUE_Z0 + 3) return true;
        double w = wide * 1.3 + 0.4, h = tall * 1.35 + 0.5;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int across = Math.max(4, Mth.ceil(w * 4)), up = Math.max(4, Mth.ceil(h * 2));
        for (int a = 0; a <= across; a++) for (int b = 0; b <= up; b++) if (open(level, p, cam, at.add(w * (2.0 * a / across - 1), h * b / up, 0))) return true;
        return false;
    }

    /** Whether nothing solid of the front wall is between the two. */
    private static boolean open(ClientLevel level, BlockPos.MutableBlockPos p, Vec3 cam, Vec3 to) {
        Vec3 d = to.subtract(cam);
        for (double z = FinaleSet.VENUE_Z0 - 1.5; z <= FinaleSet.VENUE_Z0 + 2.5; z += 0.5) {
            double u = (z - cam.z) / d.z;
            if (u <= 0 || u >= 1) continue;
            p.set(Mth.floor(cam.x + d.x * u), Mth.floor(cam.y + d.y * u), Mth.floor(z));
            if (level.getBlockState(p).isSolidRender(level, p)) return false;
        }
        return true;
    }

    static void end() {
        on = false;
        view = null;
        for (Section s : SECTIONS) if (s != null && s.mesh != null) s.mesh.close();
        java.util.Arrays.fill(SECTIONS, null);
    }

    /** From the client's render stages. */
    public static void stage(RenderLevelStageEvent e) {
        if (!on) return;
        view = e.getFrustum();
        float time = OfrendaScript.time(e.getPartialTick());
        if (time < 0) return;
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { moon = com.groid.papon.finale.Show.moon(time); map(null); }
        else if (time < com.groid.papon.finale.Ofrenda.COAST) { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) ahead(); return; }
        else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) { long clock = FinalePerf.now(); blocks(e, time); FinalePerf.part("hall blocks", clock); }
        // the chests, the signs: drawn by the game with its light map, so the map is the hall's for as long as they are
        else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) map(hall(e.getCamera().getPosition(), time));
        else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) map(null);
    }

    // ------------------------------------------------------------------ the light map

    private static final float[] C = new float[3], S = new float[6];
    /** The moon over everything out of doors until the venue (Show.moon). */
    private static float[] moon = {1, 1, 1};

    @javax.annotation.Nullable
    private static DynamicTexture texture() { return Minecraft.getInstance().getTextureManager().getTexture(MAP) instanceof DynamicTexture d && d.getPixels() != null ? d : null; }

    /** The scene's own light map; {@code show}: under the show's light ({@link Lamps#light}). What shines by itself (the last texel) stays white. */
    private static void map(@javax.annotation.Nullable float[] show) {
        DynamicTexture d = texture();
        if (d == null) return;
        NativeImage px = d.getPixels();
        for (int block = 0; block < 16; block++) {
            // (blocks read it halfway to the level under theirs)
            Lamps.ordinary(show == null ? block + 0.5F : Math.max(block + 0.5F, 9), C);
            int c = show == null ? abgr(C[0] * moon[0], C[1] * moon[1], C[2] * moon[2]) : abgr(C[0] * show[0] + show[3], C[1] * show[1] + show[4], C[2] * show[2] + show[5]);
            for (int sky = 0; sky < 16; sky++) px.setPixelRGBA(block, sky, block == 15 && sky == 15 ? 0xFFFFFFFF : c);
        }
        d.upload();
    }

    private static int abgr(float r, float g, float b) { return 0xFF000000 | (int) (Mth.clamp(b, 0, 1) * 255 + 0.5F) << 16 | (int) (Mth.clamp(g, 0, 1) * 255 + 0.5F) << 8 | (int) (Mth.clamp(r, 0, 1) * 255 + 0.5F); }

    /** The show's light in the middle of what the camera sees of the hall. */
    private static float[] hall(Vec3 cam, float time) {
        float[] out = new float[6];
        Vec3 at = cam.add(new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector()).scale(8));
        Lamps.at(time).light(at.x, at.y, at.z, out);
        return out;
    }

    // ------------------------------------------------------------------ whoever is in it

    private static final int WIDE = 15;
    private static final List<Integer> SLOTS = new ArrayList<>();
    private static Lamps lamps = Lamps.at(0);

    /** Before anyone is asked about: the lamps of this frame. */
    static void people(float time) {
        lamps = Lamps.at(time);
        SLOTS.clear();
    }

    /** The packed light of something at {@code at} ({@code from}: where its ordinary light is taken), {@code show}: under the show's lamps too. Good once {@link #lit} is called, until {@link #unlit}. */
    static int light(Vec3 at, Vec3 from, boolean show) {
        Lamps.ordinary(Lamps.level(from.x, from.y, from.z), C);
        if (show) {
            lamps.light(at.x, at.y, at.z, S);
            for (int i = 0; i < 3; i++) C[i] = C[i] * S[i] + S[3 + i];
        }
        return slot(C[0], C[1], C[2]);
    }

    /** The texel of a colour: its own, or the nearest there is once they are all taken. */
    static int slot(float r, float g, float b) {
        int c = abgr(r, g, b) & 0xFFFCFCFC, best = SLOTS.indexOf(c);
        if (best < 0 && SLOTS.size() < WIDE * WIDE) {
            best = SLOTS.size();
            SLOTS.add(c);
        }
        if (best < 0) {
            int near = Integer.MAX_VALUE;
            for (int i = 0; i < SLOTS.size(); i++) {
                int q = SLOTS.get(i), d = 0;
                for (int k = 0; k < 24; k += 8) d += Math.abs((q >> k & 255) - (c >> k & 255));
                if (d < near) { near = d; best = i; }
            }
        }
        return LightTexture.pack(best % WIDE, best / WIDE);
    }

    static void lit() {
        DynamicTexture d = texture();
        if (d == null) return;
        NativeImage px = d.getPixels();
        // the last row and column: whatever is drawn as shining
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            int i = y * WIDE + x;
            px.setPixelRGBA(x, y, x == WIDE || y == WIDE || i >= SLOTS.size() ? 0xFFFFFFFF : SLOTS.get(i));
        }
        d.upload();
    }

    static void unlit() { map(null); }

    // ------------------------------------------------------------------ the venue's blocks

    private static final int X0 = FinaleSet.VENUE_X0 - 20, Z0 = FinaleSet.VENUE_Z0 - 46, Y0 = FinaleSet.TOP - 8, NX = 5, NY = 2, NZ = 6;
    private static final Section[] SECTIONS = new Section[NX * NY * NZ];

    /** One for every section, every time: a builder's memory is never given back, and a new one each time was tens of megabytes a second until the game stood still. */
    private static final BufferBuilder PAPER = new BufferBuilder(1 << 21);

    /** Sixteen blocks a side of the set: its faces as the game bakes them, and the same in this tick's light. */
    private static final class Section implements VertexConsumer {
        final int x, y, z;
        /** Per corner: place, picture, its own colour (tint, side and corner shade), the ordinary light on it. */
        float[] v = new float[1024 * 11];
        int n;
        VertexBuffer mesh;
        int lit = -1, by;
        boolean shines, kept;
        /** How many of its sixteen slices have been read. */
        int layers;

        Section(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }

        @SuppressWarnings("deprecation")
        void bake(ClientLevel level, int to) {
            int first = n, from = layers;
            layers = to;
            var mc = Minecraft.getInstance();
            var renderer = mc.getBlockRenderer();
            PoseStack pose = new PoseStack();
            RandomSource random = RandomSource.create();
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int i = from; i < to; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) {
                BlockState s = level.getBlockState(at.set(x + i, y + j, z + k));
                if (s.isAir() || s.getRenderShape() != RenderShape.MODEL) continue;
                shines = Lamps.shines(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
                var model = renderer.getBlockModel(s);
                ModelData data = model.getModelData(level, at, s, ModelData.EMPTY);
                random.setSeed(s.getSeed(at));
                for (RenderType type : model.getRenderTypes(s, random, data)) {
                    if (type == RenderType.translucent()) continue;
                    pose.pushPose();
                    pose.translate(i, j, k);
                    renderer.renderBatched(s, at.immutable(), level, pose, this, true, random, data, type);
                    pose.popPose();
                }
            }
            // a face's light: half a block out from it
            float[] e = new float[3];
            for (int q = first; q + 3 < n; q += 4) {
                Vec3 a = corner(q), face = corner(q + 1).subtract(a).cross(corner(q + 2).subtract(a)).normalize();
                for (int c = q; c < q + 4; c++) {
                    int o = c * 11;
                    v[o + 10] = (float) (Math.abs(face.y) * 0.95 + Math.abs(face.z) * 0.8 + Math.abs(face.x) * 0.6);
                    if (v[o + 9] < 0) { v[o + 5] = v[o + 6] = v[o + 7] = 1; e[0] = e[1] = e[2] = 1; }
                    else Lamps.ordinary(Lamps.level(x + v[o] + face.x * 0.5, y + v[o + 1] + face.y * 0.5, z + v[o + 2] + face.z * 0.5), e);
                    for (int i = 0; i < 3; i++) v[o + 5 + i] *= e[i];
                }
            }
        }

        /** The same for good, each corner with what the card needs to light it (shaders/core/finale_hall.vsh). */
        void send() {
            if (kept) return;
            kept = true;
            if (mesh == null) mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
            BufferBuilder b = PAPER;
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
            for (int q = 0; q + 3 < n; q += 4) {
                float mx = 0, mz = 0;
                for (int c = q; c < q + 4; c++) { mx += v[c * 11] / 4; mz += v[c * 11 + 2] / 4; }
                for (int c = q; c < q + 4; c++) {
                    int o = c * 11;
                    // (a hair in from its edge: the stage's light begins at a line)
                    b.vertex(v[o], v[o + 1], v[o + 2]).color(Math.min(1, v[o + 5]), Math.min(1, v[o + 6]), Math.min(1, v[o + 7]), Math.min(1, v[o + 10])).uv(v[o + 3], v[o + 4])
                            .uv2(Lamps.part(x + v[o] + (mx - v[o]) * 0.02, z + v[o + 2] + (mz - v[o + 2]) * 0.02), 0).endVertex();
                }
            }
            mesh.bind();
            mesh.upload(b.end());
        }

        private Vec3 corner(int c) { return new Vec3(v[c * 11], v[c * 11 + 1], v[c * 11 + 2]); }

        void light(Lamps lamps, int tick) {
            if (lit == tick) return;
            lit = tick;
            boolean other = kept;
            kept = false;
            // (the same lamps as when it was last lit: it is as it was)
            int now = lamps.on(x, y, z, 16);
            if (mesh != null && !other && now == by) return;
            by = now;
            BufferBuilder b = PAPER;
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            for (int q = 0; q + 3 < n; q += 4) {
                float mx = 0, my = 0, mz = 0;
                for (int c = q; c < q + 4; c++) { mx += v[c * 11] / 4; my += v[c * 11 + 1] / 4; mz += v[c * 11 + 2] / 4; }
                for (int c = q; c < q + 4; c++) {
                    int o = c * 11;
                    // (a hair in from its edge: the stage's light begins at a line)
                    lamps.light(x + v[o] + (mx - v[o]) * 0.02, y + v[o + 1] + (my - v[o + 1]) * 0.02, z + v[o + 2] + (mz - v[o + 2]) * 0.02, S);
                    b.vertex(v[o], v[o + 1], v[o + 2]).color(Math.min(1, v[o + 5] * S[0] + S[3] * v[o + 10]), Math.min(1, v[o + 6] * S[1] + S[4] * v[o + 10]), Math.min(1, v[o + 7] * S[2] + S[5] * v[o + 10]), 1F)
                            .uv(v[o + 3], v[o + 4]).endVertex();
                }
            }
            if (mesh == null) mesh = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            mesh.bind();
            mesh.upload(b.end());
        }

        // what the block renderer writes: the four corners of each face in turn
        private float px, py, pz, cr, cg, cb, u0, v0;
        @Override public VertexConsumer vertex(double a, double b, double c) { px = (float) a; py = (float) b; pz = (float) c; return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { cr = r / 255F; cg = g / 255F; cb = b / 255F; return this; }
        @Override public VertexConsumer uv(float u, float w) { u0 = u; v0 = w; return this; }
        @Override public VertexConsumer overlayCoords(int u, int w) { return this; }
        @Override public VertexConsumer uv2(int u, int w) { return this; }
        @Override public VertexConsumer normal(float a, float b, float c) { return this; }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
        @Override public void endVertex() {
            if ((n + 1) * 11 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
            int o = n++ * 11;
            v[o] = px; v[o + 1] = py; v[o + 2] = pz; v[o + 3] = u0; v[o + 4] = v0; v[o + 5] = cr; v[o + 6] = cg; v[o + 7] = cb; v[o + 9] = shines ? -1 : 0;
        }
    }

    /** The hall's blocks read before they are needed, a few layers of a section a frame, as soon as they are on this client. */
    private static void ahead() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        for (int i = 0; i < SECTIONS.length; i++) {
            int x = X0 + 16 * (i % NX), y = Y0 + 16 * (i / NX % NY), z = Z0 + 16 * (i / NX / NY);
            Section s = SECTIONS[i];
            if (s != null && s.layers == 16) continue;
            if (s == null) {
                if (!loaded(level, x, z)) continue;
                s = SECTIONS[i] = new Section(x, y, z);
            }
            s.bake(level, s.layers + 2);
            return;
        }
    }

    /** The card's own way of lighting the hall (2026-12-23): its blocks are sent once, and only the lamps every picture. Null: it could not be had, and they are lit here, corner by corner. */
    @javax.annotation.Nullable private static ShaderInstance hall;

    public static void shaders(RegisterShadersEvent e) {
        hall = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), com.groid.papon.PaponMod.id("finale_hall"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), s -> hall = s);
        } catch (java.io.IOException | RuntimeException x) {
            com.groid.papon.PaponMod.LOG.warn("[finale] the hall is lit without its shader: {}", x.toString());
        }
    }

    private static final float[] AT = new float[Lamps.MOST * 4], HUE = new float[Lamps.MOST * 4], FOUR = new float[16];

    /** The lamps that reach a section, to the card. */
    private static void lamps(ShaderInstance to, Lamps now, int x, int y, int z) {
        int n = now.near(x, y, z, 16, AT, HUE);
        to.safeGetUniform("Corner").set((float) x, (float) y, (float) z);
        to.safeGetUniform("Lamps").set((float) n);
        for (int i = 0; i * 4 < n; i++) {
            // (what is past the last of them shines nothing)
            for (int k = Math.max(0, (n - i * 4) * 4); k < 16; k++) HUE[i * 16 + k] = 0;
            System.arraycopy(AT, i * 16, FOUR, 0, 16);
            to.safeGetUniform("At" + i).set(FOUR);
            System.arraycopy(HUE, i * 16, FOUR, 0, 16);
            to.safeGetUniform("Hue" + i).set(FOUR);
        }
    }

    private static void blocks(RenderLevelStageEvent e, float time) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        Lamps now = null;
        int tick = (int) Math.floor(time);
        boolean set = false;
        // (under a shader pack everything is drawn by its programs: the game's own then, lit here)
        ShaderInstance card = com.groid.papon.client.SkylineMirrors.supported() ? hall : null;
        for (int i = 0; i < SECTIONS.length; i++) {
            int x = X0 + 16 * (i % NX), y = Y0 + 16 * (i / NX % NY), z = Z0 + 16 * (i / NX / NY);
            if (!e.getFrustum().isVisible(new AABB(x, y, z, x + 16, y + 16, z + 16))) continue;
            Section s = SECTIONS[i];
            if (s == null) {
                if (!loaded(level, x, z)) continue;
                s = SECTIONS[i] = new Section(x, y, z);
            }
            if (s.layers < 16) s.bake(level, 16);
            if (s.n == 0) continue;
            if (now == null) now = Lamps.at(time);
            if (card != null) s.send(); else s.light(now, tick);
            if (!set) {
                set = true;
                if (card == null) RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
                else {
                    RenderSystem.setShader(() -> card);
                    card.safeGetUniform("House").set(now.house());
                    card.safeGetUniform("Wash").set(now.wash());
                }
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
                Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).setFilter(false, true);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                RenderSystem.disableBlend();
                RenderSystem.enableCull();
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(515);
                RenderSystem.enablePolygonOffset();
                RenderSystem.polygonOffset(-1F, -4F);
            }
            if (card != null) lamps(card, now, x, y, z);
            s.mesh.bind();
            s.mesh.drawWithShader(new Matrix4f(e.getPoseStack().last().pose()).translate((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)), e.getProjectionMatrix(), RenderSystem.getShader());
        }
        if (!set) return;
        VertexBuffer.unbind();
        RenderSystem.polygonOffset(0F, 0F);
        RenderSystem.disablePolygonOffset();
    }

    /** The set there and round it is on this client. */
    private static boolean loaded(ClientLevel level, int x, int z) {
        for (int i = -1; i <= 16; i += 17) for (int k = -1; k <= 16; k += 17) if (!level.getChunkSource().hasChunk(x + i >> 4, z + k >> 4)) return false;
        return true;
    }
}
