package com.groid.papon.finale.client;

import com.groid.papon.client.SkylineMirrors;
import com.mojang.blaze3d.platform.MemoryTracker;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * A corner written straight to memory (2026-12-23): the game's builder puts down a corner byte by byte and asks after its size and its format at each, which was a third of the finale's
 * frame. Here a few hundred are kept and handed over at once. Only for what the scene draws most of: bodies, and what shines.
 */
public final class Quick implements VertexConsumer {
    private static final int KEPT = 256;
    private static boolean on;

    /** Once a picture. Not under a shader pack: its corners have more to them than the game's. */
    public static void picture() { on = !SkylineMirrors.packed(); }

    /** Whether corners of this kind can be written here. */
    static boolean writes(RenderType t) { return on && (t.format() == DefaultVertexFormat.NEW_ENTITY || t.format() == DefaultVertexFormat.POSITION_COLOR) && t.mode() == VertexFormat.Mode.QUADS; }

    private final ByteBuffer kept;
    private BufferBuilder to;
    private final boolean body;
    private final int size;
    private final long start, end;
    private long at;
    private boolean one;
    private int fixed;

    Quick(BufferBuilder to, RenderType t) { this(to, t.format() == DefaultVertexFormat.NEW_ENTITY); }

    Quick(BufferBuilder to, boolean body) {
        this.to = to;
        this.body = body;
        size = (body ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.POSITION_COLOR).getVertexSize();
        kept = MemoryTracker.create(size * KEPT);
        start = at = MemoryUtil.memAddress(kept);
        end = start + (long) size * KEPT;
    }

    private static final java.lang.reflect.Field FORMAT = format();
    @org.jetbrains.annotations.Nullable private static Quick bones;

    private static java.lang.reflect.Field format() {
        try {
            return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(BufferBuilder.class, "f_85658_");
        } catch (RuntimeException x) {
            com.groid.papon.PaponMod.LOG.warn("[papon] bodies drawn the slow way: {}", x.toString());
            return null;
        }
    }

    /** What writes bodies into {@code c}, for one bone at a time ({@link #send} after it, before anybody else writes there); null: it takes them only the game's way. */
    @org.jetbrains.annotations.Nullable
    public static Quick on(VertexConsumer c) {
        if (c instanceof Quick q) return q.body ? q : null;
        if (!on || FORMAT == null || !(c instanceof BufferBuilder b)) return null;
        try {
            if (FORMAT.get(b) != DefaultVertexFormat.NEW_ENTITY) return null;
        } catch (IllegalAccessException x) {
            return null;
        }
        if (bones == null) bones = new Quick(b, true);
        bones.to = b;
        return bones;
    }

    boolean fits(RenderType t) { return body == (t.format() == DefaultVertexFormat.NEW_ENTITY); }

    /** What is kept, to the builder. Before anything else is done with it. */
    public void send() {
        if (at == start) return;
        kept.position(0).limit((int) (at - start));
        if (to.building()) to.putBulkData(kept);
        kept.clear();
        at = start;
    }

    private static int unit(float v) { return (int) (v * 255F) & 255; }

    private static int side(float v) { return (int) (Mth.clamp(v, -1F, 1F) * 127F) & 255; }

    @Override
    public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        long p = at;
        MemoryUtil.memPutFloat(p, x);
        MemoryUtil.memPutFloat(p + 4, y);
        MemoryUtil.memPutFloat(p + 8, z);
        MemoryUtil.memPutInt(p + 12, one ? fixed : unit(r) | unit(g) << 8 | unit(b) << 16 | unit(a) << 24);
        if (body) {
            MemoryUtil.memPutFloat(p + 16, u);
            MemoryUtil.memPutFloat(p + 20, v);
            MemoryUtil.memPutInt(p + 24, overlay);
            MemoryUtil.memPutInt(p + 28, light);
            MemoryUtil.memPutInt(p + 32, side(nx) | side(ny) << 8 | side(nz) << 16);
        }
        endVertex();
    }

    @Override public VertexConsumer vertex(double x, double y, double z) {
        MemoryUtil.memPutFloat(at, (float) x);
        MemoryUtil.memPutFloat(at + 4, (float) y);
        MemoryUtil.memPutFloat(at + 8, (float) z);
        if (one) MemoryUtil.memPutInt(at + 12, fixed);
        return this;
    }

    @Override public VertexConsumer color(int r, int g, int b, int a) { if (!one) MemoryUtil.memPutInt(at + 12, r & 255 | (g & 255) << 8 | (b & 255) << 16 | (a & 255) << 24); return this; }

    @Override public VertexConsumer uv(float u, float v) { if (body) { MemoryUtil.memPutFloat(at + 16, u); MemoryUtil.memPutFloat(at + 20, v); } return this; }

    @Override public VertexConsumer overlayCoords(int u, int v) { if (body) MemoryUtil.memPutInt(at + 24, u & 65535 | v << 16); return this; }

    @Override public VertexConsumer uv2(int u, int v) { if (body) MemoryUtil.memPutInt(at + 28, u & 65535 | v << 16); return this; }

    @Override public VertexConsumer normal(float x, float y, float z) { if (body) MemoryUtil.memPutInt(at + 32, side(x) | side(y) << 8 | side(z) << 16); return this; }

    @Override public void endVertex() { at += size; if (at == end) send(); }

    @Override public void defaultColor(int r, int g, int b, int a) { one = true; fixed = r & 255 | (g & 255) << 8 | (b & 255) << 16 | (a & 255) << 24; }

    @Override public void unsetDefaultColor() { one = false; }

    // ------------------------------------------------------------------ the game's own buffers, written this way

    /** The game's buffers as they are, in the same order, only quicker to fill. */
    public static final class Source extends MultiBufferSource.BufferSource {
        static final Source ALL = new Source();
        private static final Source FIGHT = new Source();
        private static final BufferBuilder NONE = new BufferBuilder(256);
        private final Map<BufferBuilder, Quick[]> quick = new IdentityHashMap<>();
        private MultiBufferSource.BufferSource to;

        private Source() { super(NONE, Map.of()); }

        Source of(MultiBufferSource.BufferSource to) { this.to = to; return this; }

        /** {@code to} written this way, for one thing drawn from start to end: {@link #finish} when it is (ending a batch does it too). */
        public static MultiBufferSource.BufferSource fight(MultiBufferSource.BufferSource to) { return to instanceof Source ? to : FIGHT.of(to); }

        /** The same for whoever is handed the game's buffers; anything else (an outline's) is left as it is. */
        public static MultiBufferSource fight(MultiBufferSource to) { return to instanceof MultiBufferSource.BufferSource b ? fight(b) : to; }

        /** All of it with the game's own again. */
        public static void finish(MultiBufferSource s) { if (s instanceof Source q) q.sendAll(); }

        private void sendAll() { for (Quick[] q : quick.values()) for (Quick k : q) if (k != null) k.send(); }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            sendAll();
            VertexConsumer c = to.getBuffer(type);
            if (!(c instanceof BufferBuilder b) || !writes(type)) return c;
            // (one builder does for both kinds in turn)
            Quick[] q = quick.computeIfAbsent(b, k -> new Quick[2]);
            int i = type.format() == DefaultVertexFormat.NEW_ENTITY ? 0 : 1;
            return q[i] == null ? q[i] = new Quick(b, type) : q[i];
        }

        @Override public void endLastBatch() { sendAll(); to.endLastBatch(); }

        @Override public void endBatch() { sendAll(); to.endBatch(); }

        @Override public void endBatch(RenderType type) { sendAll(); to.endBatch(type); }
    }

    // ------------------------------------------------------------------ what is seen through, farthest first

    /** The game's own order, found quicker: a see-through van is twenty thousand faces. By the bits of how far each is, eleven at a time; as they came where they are as far. */
    static final VertexSorting FAR_FIRST = new VertexSorting() {
        private static final int BITS = 11, MANY = 1 << BITS;
        private final int[] count = new int[MANY * 3];
        private int[] key = new int[0], by = key, other = key;

        @Override
        public int[] sort(org.joml.Vector3f[] of) {
            int n = of.length;
            if (key.length < n) { key = new int[n * 2]; by = new int[n * 2]; other = new int[n * 2]; }
            Arrays.fill(count, 0);
            for (int i = 0; i < n; i++) {
                // (the farther the lower: a distance's bits are in its own order)
                int k = Integer.MAX_VALUE - Float.floatToRawIntBits(of[i].lengthSquared());
                key[i] = k;
                by[i] = i;
                count[k & MANY - 1]++;
                count[MANY + (k >>> BITS & MANY - 1)]++;
                count[2 * MANY + (k >>> 2 * BITS)]++;
            }
            for (int pass = 0; pass < 3; pass++) {
                int from = pass * MANY, sum = 0;
                for (int i = from; i < from + MANY; i++) { int c = count[i]; count[i] = sum; sum += c; }
                for (int i = 0; i < n; i++) { int one = by[i]; other[count[from + (key[one] >>> pass * BITS & MANY - 1)]++] = one; }
                int[] was = by;
                by = other;
                other = was;
            }
            return Arrays.copyOf(by, n);
        }
    };
}
