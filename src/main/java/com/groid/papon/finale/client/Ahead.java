package com.groid.papon.finale.client;

import com.groid.papon.PaponMod;
import com.groid.papon.finale.Ofrenda;
import com.groid.papon.finale.Room;
import com.groid.papon.finale.Rope;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Everything the later acts need for the first time, got ready while the first plays (2026-12-22, the user: "players don't have issues and get lagged behind or get frozen"): the seven
 * hundred bodies, their models' and props' files and pictures, who stands out of the way of which shot. All of it used to be done in the frame that first showed it: two thirds of a second
 * when the doors opened. A little a frame here, most of it while the picture is still black.
 */
final class Ahead {
    private Ahead() {}

    /** While the picture is still black, and after. */
    private static final long BLACK = 40_000_000, BUDGET = 1_500_000;
    private static final ArrayDeque<Runnable> TODO = new ArrayDeque<>();
    private static boolean begun;
    private static long spent;
    private static int pieces;

    static void drop() {
        TODO.clear();
        begun = false;
        SEEN.clear();
    }

    static boolean done() { return begun && TODO.isEmpty(); }

    /** Once a frame. */
    static void work(float time) {
        if (!begun) {
            begun = true;
            spent = pieces = 0;
            plan();
        }
        if (TODO.isEmpty()) return;
        long from = System.nanoTime();
        long budget = time < Ofrenda.OPEN ? BLACK : BUDGET;
        while (!TODO.isEmpty() && System.nanoTime() - from < budget) {
            long at = System.nanoTime();
            try {
                TODO.poll().run();
                if (System.nanoTime() - at > 40_000_000) PaponMod.LOG.info("[finale] piece {} took {} ms", pieces, (System.nanoTime() - at) / 1_000_000);
            } catch (Throwable x) {
                // it will be got ready when it is needed, as ever
                PaponMod.LOG.warn("[finale] not ready ahead: {}", x.toString());
            }
            pieces++;
        }
        spent += System.nanoTime() - from;
        if (TODO.isEmpty()) PaponMod.LOG.info("[finale] {} pieces ready by {} in {} ms", pieces, time, spent / 1_000_000);
    }

    private static void plan() {
        // the line's first, in the order they are met; one of each kind is drawn, to nowhere
        Set<String> kinds = new HashSet<>();
        // (the lamps on whoever each shot is of are hung once, for the whole film)
        TODO.add(com.groid.papon.finale.Show::hung);
        for (Rope.Who w : Rope.CAST) TODO.add(() -> LineCast.of(w));
        for (Rope.Who w : Rope.CAST) if (kinds.add(w.id())) TODO.add(() -> LineCast.rehearse(w, NOWHERE));
        TODO.add(() -> LineCast.rehearseCar(NOWHERE));
        // (and the thinned meshes)
        for (String n : new String[]{"caravan", "skyline"}) TODO.add(() -> {
            com.groid.papon.client.mesh.SkinnedMesh m = com.groid.papon.client.mesh.SkinnedMesh.get(n);
            if (m != null) for (int[] run : m.groups.values()) if (run[1] > 3000) m.far(run[0], run[1]);
        });
        TODO.add(() -> {
            com.groid.papon.client.mesh.SkinnedMesh m = com.groid.papon.client.mesh.SkinnedMesh.get("makima");
            if (m != null) m.far(0, m.groups.get("blush") == null ? m.indices.length : m.groups.get("blush")[0]);
        });
        var takes = OfrendaCamera.takes();
        Set<String> props = new LinkedHashSet<>();
        for (var k : takes) {
            float mid = (k.from() + k.to()) / 2F;
            if (k.to() <= Ofrenda.COAST) continue;
            TODO.add(() -> { for (Rope.Prop p : Rope.props(mid)) if (props.add(p.mesh())) TODO.add(() -> FinaleProps.draw(new PoseStack(), NOWHERE, p.mesh(), 0, 1F)); });
            if (k.from() < Ofrenda.SHUT) continue;
            int n = OfrendaCamera.index(k.from() + 0.5F);
            TODO.add(() -> Room.ready(n));
            TODO.add(() -> PuppetRenderer.draw(PuppetRenderer.shown(mid), new PoseStack(), NOWHERE, net.minecraft.world.phys.Vec3.ZERO));
        }
    }

    private static final Set<RenderType> SEEN = new HashSet<>();

    /** Takes what is drawn and drops it; the first time it is asked for a picture, the picture is loaded. */
    static final MultiBufferSource.BufferSource NOWHERE = new MultiBufferSource.BufferSource(new BufferBuilder(256), Map.of()) {
        @Override public VertexConsumer getBuffer(RenderType type) {
            if (SEEN.add(type)) { type.setupRenderState(); type.clearRenderState(); }
            return nothing();      // (one each: an enchanted item's glint refuses to share one with the item)
        }

        @Override public void endLastBatch() {}

        @Override public void endBatch() {}

        @Override public void endBatch(RenderType type) {}
    };

    private static VertexConsumer nothing() { return new VertexConsumer() {
        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }; }
}
