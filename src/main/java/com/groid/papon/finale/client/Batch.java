package com.groid.papon.finale.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hundreds of bodies in a few dozen draws (2026-12-22): the game's own buffers send what they have whenever another picture is asked for, so every body and every layer of it was a draw of
 * its own; here all of one picture goes together, solid ones first, then what is seen through or shines over them, in the order it was asked for.
 */
final class Batch extends MultiBufferSource.BufferSource {
    static final Batch ALL = new Batch();
    private static final BufferBuilder NONE = new BufferBuilder(256);
    /** Kept: a builder's memory is never given back. */
    private final Map<RenderType, BufferBuilder> builders = new HashMap<>();
    /** What writes into them ({@link Quick}). */
    private final Map<RenderType, Quick> quick = new HashMap<>();
    private final List<RenderType> open = new ArrayList<>();
    /** What cannot be joined (strips, lines) goes the usual way. */
    private MultiBufferSource.BufferSource other;

    private Batch() { super(NONE, Map.of()); }

    Batch with(MultiBufferSource.BufferSource other) { this.other = other; return this; }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (!type.canConsolidateConsecutiveGeometry()) return other.getBuffer(type);
        BufferBuilder b = builders.computeIfAbsent(type, t -> new BufferBuilder(t.bufferSize()));
        if (!b.building()) { b.begin(type.mode(), type.format()); open.add(type); }
        return Quick.writes(type) ? quick.computeIfAbsent(type, t -> new Quick(b, t)) : b;
    }

    /** (a renderer that wants its own drawn at once: it is, with everybody's) */
    @Override public void endLastBatch() {}

    @Override public void endBatch() {}

    @Override public void endBatch(RenderType type) {}

    void flush() {
        for (Quick q : quick.values()) q.send();
        for (boolean over : new boolean[]{false, true})
            for (RenderType t : open) if (over(t) == over) t.end(builders.get(t), Quick.FAR_FIRST);
        open.clear();
        other.endBatch();
    }

    /** Everything {@link #flush} does but show it ({@link LineCast#practice}). */
    void drop() {
        for (Quick q : quick.values()) q.send();
        for (RenderType t : open) {
            BufferBuilder b = builders.get(t);
            if (over(t)) b.setQuadSorting(Quick.FAR_FIRST);
            b.end().release();
        }
        open.clear();
    }

    private static final Map<RenderType, Boolean> OVER = new HashMap<>();

    /** Whether it lies over what is solid: see-through, or light. */
    private static boolean over(RenderType t) {
        return OVER.computeIfAbsent(t, k -> { String s = k.toString(); return !(s.contains("solid") || s.contains("cutout")) ; });
    }
}
