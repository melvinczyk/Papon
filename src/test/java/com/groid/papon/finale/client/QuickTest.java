package com.groid.papon.finale.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link Quick} leaves the very bytes the game's own builder does, however a corner is given. */
class QuickTest {
    private static final int CORNERS = 4000;

    private static byte[] bytes(boolean body, boolean quick, BiConsumer<VertexConsumer, Random> corner) {
        BufferBuilder b = new BufferBuilder(1 << 18);
        b.begin(VertexFormat.Mode.QUADS, body ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.POSITION_COLOR);
        Quick q = quick ? new Quick(b, body) : null;
        Random r = new Random(7);
        for (int i = 0; i < CORNERS; i++) corner.accept(quick ? q : b, r);
        if (quick) q.send();
        var out = b.end();
        var v = out.vertexBuffer();
        byte[] all = new byte[v.remaining()];
        v.get(all);
        out.release();
        assertTrue(all.length == CORNERS * (body ? 36 : 16));
        return all;
    }

    private static void same(boolean body, BiConsumer<VertexConsumer, Random> corner) { assertArrayEquals(bytes(body, false, corner), bytes(body, true, corner)); }

    private static float f(Random r) { return r.nextFloat() * 60 - 30; }

    private static float n(Random r) { return r.nextFloat() * 2.4F - 1.2F; }

    @Test
    void theSameBytes() {
        Matrix4f m = new Matrix4f().rotateXYZ(0.4F, 1.1F, -0.3F).translate(3, -2, 9);
        Matrix3f w = new Matrix3f(m);
        // a body's corner given at once; bit by bit; a glow's, in whole numbers and in parts of one
        same(true, (v, r) -> v.vertex(f(r), f(r), f(r), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextInt(), r.nextInt(), n(r), n(r), n(r)));
        same(true, (v, r) -> v.vertex(m, f(r), f(r), f(r)).color(r.nextInt(256), r.nextInt(256), r.nextInt(256), r.nextInt(256)).uv(r.nextFloat(), r.nextFloat()).overlayCoords(r.nextInt())
                .uv2(r.nextInt()).normal(w, n(r) / 2, n(r) / 2, n(r) / 2).endVertex());
        same(false, (v, r) -> v.vertex(m, f(r), f(r), f(r)).color(r.nextInt(256), r.nextInt(256), r.nextInt(256), r.nextInt(256)).endVertex());
        same(false, (v, r) -> v.vertex(m, f(r), f(r), f(r)).color(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()).endVertex());
    }
}
