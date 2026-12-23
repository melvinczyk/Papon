package com.groid.papon.client.fight;

import com.groid.cine.client.Shot;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One shot of a fight cutscene: when (ticks of its state), how big its subject is meant to be, the camera, and what is laid over it: the
 * jolts, the lens punches, a hand's sway, the whip it comes in on, the depth of field, the grade. Composed by {@link Film}.
 */
public final class Take {
    public enum Size { WIDE, FULL, MEDIUM, CLOSE, EXTREME, INSERT }

    @FunctionalInterface
    public interface Fn { Shot at(Stage.Reel r, float t); }

    /** What a take is about, and how sharp the rest is: a place in focus. */
    @FunctionalInterface
    public interface Point { net.minecraft.world.phys.Vec3 at(Stage s); }

    @FunctionalInterface
    public interface Curve { float at(float t); }

    record Hit(float at, float strength, float decay) {}

    public final String name;
    public final float from, to;
    public final Size size;
    public final Fn fn;
    final List<Hit> jolts = new ArrayList<>(), punches = new ArrayList<>();
    final Set<String> tags = new LinkedHashSet<>();
    /** What must be seen in it, by the simulator's names (him, you, singer, band:ROLE, car, throne, moon ...). */
    public final List<String> shows = new ArrayList<>();
    float hand, whip, fade;
    float bokeh = -1, vignette = 0.28F;
    int tint, vignetteColor;
    float tintStrength;
    Curve vignetteAt, tintAt;
    public float lit, clear;
    Curve blur, flash, dim;
    Point focus;
    boolean pov, free, near;

    public Take(String name, float from, float to, Size size, Fn fn) {
        this.name = name;
        this.from = from;
        this.to = to;
        this.size = size;
        this.fn = fn;
    }

    /** A jolt at {@code at}: 0.3 a slam, 1 a blast; short (the user: "the camera shake is way too much"). */
    public Take jolt(float at, float strength) { jolts.add(new Hit(at, strength, 3.2F)); return this; }

    public Take jolt(float at, float strength, float decay) { jolts.add(new Hit(at, strength, decay)); return this; }

    /** The lens closes {@code deg} on a beat and eases back (negative: kicked wide). */
    public Take punch(float at, float deg) { punches.add(new Hit(at, deg, 0)); return this; }

    /** A held camera's sway (blocks, ~0.05). */
    public Take hand(float amount) { hand = amount; return this; }

    /** Comes in on a whip pan: the take before it swings out {@code deg} (+ to the right), this one swings in and lands. */
    public Take whip(float deg) { whip = deg; return this; }

    /** Depth of field: 0 all sharp, 1 a long lens wide open. Unset: by the size. */
    public Take bokeh(float k) { bokeh = k; return this; }

    /** What is sharp (else what it looks at). */
    public Take focus(Point p) { focus = p; return this; }

    public Take grade(int rgb, float strength) { tint = rgb; tintStrength = strength; return this; }

    public Take vignette(float k) { vignette = k; return this; }

    /** The dark round the edges, or the grade, changing over the take. */
    public Take vignette(Curve c) { vignetteAt = c; return this; }

    public Take grade(int rgb, Curve c) { tint = rgb; tintAt = c; return this; }

    public Take vignette(float k, int rgb) { vignette = k; vignetteColor = rgb; return this; }

    /** A film light: this much of the night taken off everything for the take (client/NightLight.fill), so a dark house still has faces in it. */
    public Take lit(float k) { lit = k; return this; }

    /** This much of the fog taken off for the take: the mist is still in it, and so is what it is about. */
    public Take clear(float k) { clear = k; return this; }

    public Take blur(Curve c) { blur = c; return this; }

    public Take flash(Curve c) { flash = c; return this; }

    /** Black over the picture, 0..1. */
    public Take dim(Curve c) { dim = c; return this; }

    /** Through his own eyes: he is not drawn, you are. */
    public Take pov() { pov = true; tags.add("pov"); return this; }

    /** Placed in the open on purpose: never moved off a wall or somebody in the way. */
    public Take free() { free = true; return this; }

    public Take tag(String... t) { tags.addAll(List.of(t)); return this; }

    public Take show(String... who) { shows.addAll(List.of(who)); return this; }

    public Set<String> tags() { return tags; }

    public boolean isPov() { return pov; }

    public boolean isFree() { return free; }

    float bokehOr() {
        if (bokeh >= 0) return bokeh;
        return switch (size) {
            case EXTREME -> 1F;
            case CLOSE -> 0.8F;
            case INSERT -> 0.85F;
            case MEDIUM -> 0.5F;
            case FULL -> 0.22F;
            case WIDE -> 0F;
        };
    }
}
