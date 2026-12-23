package com.groid.papon.client.fight;

import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A state's takes put together: which one is on at a time, and its picture with everything laid over the camera. Pure. */
public final class Film {
    /** How long a whip pan takes to leave and to land, ticks. */
    static final float WHIP = 3.5F;

    /** A picture: the shot, the take it is of, and the grade of it. {@code focus} blocks from the lens, {@code bokeh} 0..1. */
    public record Frame(Shot shot, Take take, float focus, float bokeh, float vignette, int vignetteColor, float tint, int tintColor, float blur, float flash,
                        float dim) {}

    public final String key;
    public final List<Take> takes;

    public Film(String key, List<Take> takes) {
        this.key = key;
        this.takes = takes;
    }

    @Nullable
    public Take on(float t) {
        Take last = null;
        for (Take k : takes) {
            if (k.to <= k.from) continue;
            if (t >= k.from && t < k.to) return k;
            if (t >= k.from) last = k;
        }
        return last != null ? last : takes.isEmpty() ? null : takes.get(0);
    }

    @Nullable
    private Take after(Take k) {
        for (Take n : takes) if (n != k && n.to > n.from && Math.abs(n.from - k.to) < 0.5F) return n;
        return null;
    }

    @Nullable
    public Frame at(Stage.Reel r, float t) {
        Take k = on(t);
        if (k == null) return null;
        Shot plain = k.fn.at(r.since(k.from), t);
        if (plain == null) return null;
        Vec3 sharp = k.focus != null ? k.focus.at(r.at(t)) : plain.lookAt();
        Shot s = shot(k, r, t);
        for (Take.Hit h : k.jolts) s = Cam.shake(s, t, h.at(), h.strength(), h.decay());
        float whipped = 0;
        if (k.whip != 0 && t - k.from < WHIP) {
            float u = 1 - (t - k.from) / WHIP;
            s = turn(s, -k.whip * u * u);
            whipped = u * u;
        }
        Take n = after(k);
        if (n != null && n.whip != 0 && k.to - t < WHIP) {
            float u = 1 - (k.to - t) / WHIP;
            s = turn(s, n.whip * u * u);
            whipped = u * u;
        }
        float focus = k.pov ? 0 : (float) sharp.subtract(s.eye()).dot(s.lookAt().subtract(s.eye()).normalize());
        return new Frame(s, k, Math.max(0.5F, focus), k.pov ? 0 : k.bokehOr(), k.vignetteAt != null ? k.vignetteAt.at(t) : k.vignette, k.vignetteColor, k.tintAt != null ? k.tintAt.at(t) : k.tintStrength, k.tint,
                (k.blur == null ? 0 : k.blur.at(t)) + 5F * whipped, k.flash == null ? 0 : Mth.clamp(k.flash.at(t), 0, 1), k.dim == null ? 0 : Mth.clamp(k.dim.at(t), 0, 1));
    }

    /** {@code k}'s camera as it is operated (its sway and its punches; the jolts and the whips are laid over it): what the simulator's critic films. */
    public Shot shot(Take k, Stage.Reel r, float t) {
        Shot s = k.fn.at(r.since(k.from), t);
        if (k.hand > 0) s = Cam.drift(s, k.hand, t);
        for (Take.Hit h : k.punches) s = Cam.punch(s, t, h.at(), h.strength());
        return s;
    }

    /** The camera swung round where it stands, degrees (+ to the right). */
    private static Shot turn(Shot s, float deg) {
        Vec3 d = s.lookAt().subtract(s.eye());
        double a = Math.toRadians(deg);
        Vec3 o = new Vec3(d.x * Math.cos(a) - d.z * Math.sin(a), d.y, d.x * Math.sin(a) + d.z * Math.cos(a));
        return new Shot(s.eye(), s.eye().add(o), s.fov(), s.roll(), s.cut(), s.free(), s.exact());
    }
}
