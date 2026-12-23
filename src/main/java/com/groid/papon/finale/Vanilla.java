package com.groid.papon.finale;

import com.groid.papon.finale.Rope.Prop;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Props that are the game's own things (or another mod's), never a copy of them in our assets: a {@link Prop} whose mesh is a name with a colon,
 * drawn by client/FinaleProps through the game's renderers and by tools/finale_animatic.py (class Real) out of the jars.
 * <pre>
 *   item:NS:PATH           an item, upright, its picture toward +z, its middle at the prop's place (16 px = scale 1)
 *   block:NS:PATH[k=v]     a block, the middle of its underside at the prop's place
 *   chest:OPEN             the vanilla chest, its lid OPEN (0..1) of the way up, its front toward +z, standing on the prop's place
 * </pre>
 */
public final class Vanilla {
    private Vanilla() {}

    /** Mex's weapon: simplyswords' own item, a ring of fire and ice (a chakram, 16 px across), its picture moving. Without the mod, our plain steel ring (finale_chakram). */
    public static final String TEMPEST = "item:simplyswords:tempest";

    /** What fills the chest: {block?, x, y, z in px from its middle and its foot, yaw, pitch, roll, size, how much higher it is heaped with the lid up}. */
    private static final float[][] HEAP = {
            {1, -3.4F, 8.4F, -2.6F, 14, 0, 0, 0.31F, 1.0F}, {1, 2.3F, 8.2F, -3.0F, -22, 0, 0, 0.31F, 1.6F}, {1, -0.4F, 8.0F, 2.4F, 38, 0, 0, 0.31F, 0.6F}, {1, -0.7F, 8.6F, -2.0F, 5, 12, 8, 0.31F, 5.4F},
            {0, 4.3F, 10.2F, 2.6F, 20, -78, 0, 0.5F, 1.4F}, {0, -4.4F, 10.3F, 3.0F, -35, -80, 0, 0.5F, 1.2F}, {0, 1.6F, 10.6F, 4.4F, 70, -66, 0, 0.5F, 1.0F}, {0, 4.6F, 10.8F, -1.0F, 110, -70, 10, 0.5F, 2.2F},
            {0, -4.6F, 11.0F, 0.2F, 200, -64, 0, 0.5F, 2.0F}, {0, 1.4F, 11.4F, 0.6F, -15, -74, 0, 0.5F, 4.4F}, {0, -2.4F, 11.2F, 1.2F, 48, -60, 12, 0.5F, 3.6F}, {0, -0.4F, 11.8F, -2.0F, 80, -84, 0, 0.5F, 7.7F}};

    /** A chest full of netherite, blocks and ingots, its lid {@code open} (0..1) of the way up and its front toward {@code yaw} (0 = +z). */
    public static void chest(List<Prop> out, Vec3 at, float yaw, float open, float scale) {
        open = Mth.clamp(open, 0, 1);
        out.add(new Prop(String.format(java.util.Locale.ROOT, "chest:%.2f", open), at, yaw, 0F, 0F, scale));
        if (open < 0.02F) return;
        Quaternionf turn = new Quaternionf().rotationY(yaw * Mth.DEG_TO_RAD);
        for (float[] h : HEAP) {
            Vector3f p = turn.transform(new Vector3f(h[1], h[2] + h[8] * open, h[3]).mul(scale / 16));
            out.add(new Prop(h[0] > 0 ? "block:minecraft:netherite_block" : "item:minecraft:netherite_ingot", at.add(p.x, p.y, p.z), yaw + h[4], h[5], h[6], h[7] * scale));
        }
    }
}
