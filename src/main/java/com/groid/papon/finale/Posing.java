package com.groid.papon.finale;

import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Function;

/**
 * What the finale sets on its actors' bones besides their clips, in one place for the game (client/FinaleFace, FinaleActorRenderer,
 * OfrendaScript) and the simulator (OfrendaSimTest's GeckoLib actors), so the animatic poses them exactly as the game does.
 */
public final class Posing {
    private Posing() {}

    /** The mourners' hats, by {@code FinaleActorEntity.hat()} (1, 2, 3 the muchachas' skirt and marigolds; 0 none). */
    public static final String[] HATS = {"sombrero", "cap", "lady"};

    /** The clip an actor is asked for and from when: a new key asks for it again (OfrendaScript.dress, the next pose BLEND early). */
    public static String clipKey(OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) {
        OfrendaBlocking.Pose p = next.shown() ? next : now;
        return p.clip() + "@" + (int) p.clipFrom();
    }

    public static String clipOf(OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) { return (next.shown() ? next : now).clip(); }

    /** When the script has that clip starting (scene ticks). */
    public static float fromOf(OfrendaBlocking.Pose now, OfrendaBlocking.Pose next) { return (next.shown() ? next : now).clipFrom(); }

    /** After the animation: the face set whole, then the acting added on the clip's rotation. */
    public static void after(Function<String, CoreGeoBone> bones, @Nullable OfrendaFace.Face face, @Nullable Acting.Add acting) {
        if (face != null) for (Map.Entry<String, OfrendaFace.Channel> e : face.bones().entrySet()) {
            CoreGeoBone b = bones.apply(e.getKey());
            if (b != null) set(b, e.getValue());
        }
        // every clip keys these bones, so the clip's value is fresh each frame
        if (acting != null) for (Map.Entry<String, float[]> e : acting.bones().entrySet()) {
            CoreGeoBone b = bones.apply(e.getKey());
            if (b == null) continue;
            float[] r = e.getValue();
            b.setRotX(b.getRotX() - r[0] * Mth.DEG_TO_RAD);
            b.setRotY(b.getRotY() - r[1] * Mth.DEG_TO_RAD);
            b.setRotZ(b.getRotZ() + r[2] * Mth.DEG_TO_RAD);
        }
    }

    /** A channel as GeckoLib applies a keyframe: rotation X and Y and position X mirrored, on top of the bone's rest rotation. */
    public static void set(CoreGeoBone b, OfrendaFace.Channel c) {
        float rx = 0, ry = 0, rz = 0;
        if (b instanceof GeoBone g) {
            rx = g.getInitialSnapshot().getRotX();
            ry = g.getInitialSnapshot().getRotY();
            rz = g.getInitialSnapshot().getRotZ();
        }
        b.setRotX(rx - c.rx() * Mth.DEG_TO_RAD);
        b.setRotY(ry - c.ry() * Mth.DEG_TO_RAD);
        b.setRotZ(rz + c.rz() * Mth.DEG_TO_RAD);
        b.setPosX(-c.px());
        b.setPosY(c.py());
        b.setPosZ(c.pz());
        b.setScaleX(c.sx());
        b.setScaleY(c.sy());
        b.setScaleZ(c.sz());
    }

    /** A mourner's dress before drawing: its hat, and the rig's own candle, flame and taco shown while held. */
    public static void dress(Function<String, CoreGeoBone> bones, int hat, String held) {
        for (int i = 0; i < HATS.length; i++) hide(bones, HATS[i], hat != i + 1);
        hide(bones, "candle", !held.startsWith("candle"));
        hide(bones, "flame", !held.equals("candle"));      // "candle_out": he blew it out
        hide(bones, "taco", !held.equals("taco"));
    }

    private static void hide(Function<String, CoreGeoBone> bones, String name, boolean hidden) {
        CoreGeoBone b = bones.apply(name);
        if (b != null) b.setHidden(hidden);
    }
}
