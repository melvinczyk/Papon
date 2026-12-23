package com.groid.papon.finale;

import com.groid.cine.sim.Beat;
import com.groid.cine.sim.SimScene;
import com.groid.cine.sim.Solid;
import com.groid.cine.sim.Subject;
import com.groid.cine.sim.Take;
import com.groid.cine.sim.geo.GeoSim;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.client.OfrendaCamera;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.loading.object.BakedAnimations;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The finale as the engine's simulator sees it (com.groid.cine.sim): its takes, its people and things, its set and bodies, its lines, so the
 * engine's critic (docs/DIRECTING.md: composition, continuity, editing, acting) judges it beside the finale's own checks (OfrendaSimTest).
 */
final class FinaleScene implements SimScene {
    private final OfrendaSimTest sim;
    private final List<OfrendaCamera.Take> raw = OfrendaCamera.takes();
    private final List<Take> takes = new ArrayList<>();
    private final Solid set = new Solid();
    private final BakedAnimations ghostAnims, mournerAnims;

    FinaleScene(OfrendaSimTest sim) throws IOException {
        this.sim = sim;
        ghostAnims = GeoSim.animations("assets/papon/animations/entity/papon_finale.animation.json");
        mournerAnims = GeoSim.animations("assets/papon/animations/entity/papon_mourner.animation.json");
        for (OfrendaSimTest.Box b : sim.blocks) set.add(new Solid.Box(b.what(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.clear()));
        for (OfrendaSimTest.Box b : sim.altar) set.add(new Solid.Box(b.what(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.clear()));
        for (int i = 0; i < raw.size(); i++) {
            OfrendaCamera.Take k = raw.get(i);
            Set<String> tags = new HashSet<>();
            for (String s : k.seeThrough()) tags.add("see:" + (s.equals("mourners") ? "mourner" : s));
            if (k.size() == OfrendaCamera.Size.INSERT) tags.add("insert");
            if (OfrendaBlocking.pov((k.from() + k.to()) / 2F)) tags.add("pov");
            if (i == 0) tags.add("establishing");
            // his two entrances are cut on their own words: out of the frame, and through the doors (one second of dust, and every head round)
            if (Set.of("heave", "pop", "missme", "music").contains(k.name())) tags.add("break:edit.line_cut");
            if (k.name().equals("burst")) tags.add("break:edit.length");
            // what the finale's own checks allow: he and the pig's ghost are part of the van they ride in; flights, flings and grabs
            // move faster than a walk on purpose
            for (float t = k.from(); t < k.to(); t += 1) {
                if (OfrendaBlocking.inVan(t)) { tags.add("see:ghost"); tags.add("see:pigGhost"); }
                // through the doors
                if (t >= Ofrenda.ROOM && t < Ofrenda.ROOM + 13) tags.add("break:cont.jump");
                if (OfrendaBlocking.flying(t) || Road.flung(t) || t >= Ofrenda.SCRUFF && t < Ofrenda.SCRUFF + 12 || t >= Ofrenda.DROP - 2 && t < Ofrenda.DROP + 14
                        || t >= Ofrenda.SET && t < Ofrenda.FLING || t >= Ofrenda.THROUGH && t <= Ofrenda.POOF) tags.add("break:cont.jump");
            }
            takes.add(new Take(k.from(), k.to(), k.name(), size(k.size()), t -> OfrendaCamera.composed(k.at(t)), t -> {
                Set<String> who = new LinkedHashSet<>();
                for (OfrendaCamera.Mark m : k.marks().apply(t)) who.add(m.who());
                return new ArrayList<>(who);
            }, tags));
        }
    }

    /** The finale's sizes in the engine's (measured by the subject's whole body: the names mean the same). */
    static Take.Size size(OfrendaCamera.Size s) {
        return switch (s) {
            case WIDE -> Take.Size.WIDE;
            case FULL -> Take.Size.FULL;
            case MEDIUM -> Take.Size.MEDIUM;
            case CLOSE -> Take.Size.CLOSE;
            case EXTREME -> Take.Size.EXTREME;
            case INSERT -> Take.Size.INSERT;
            case SKY -> Take.Size.ANY;
        };
    }

    /** A Papon is a potato on short legs, all head: his face (brows to chin, the upper part of the tuber) is this much of his height. */
    static final double FACE = 0.4;

    @Override public String name() { return "The finale, Acts I-III"; }

    @Override public int end() { return Ofrenda.END; }

    @Override public List<Take> takes() { return takes; }

    @Override public Solid set() { return set; }

    @Override
    public List<Beat> beats() {
        List<Beat> out = new ArrayList<>();
        for (Ofrenda.Line l : Ofrenda.LINES) {
            // Zero, while the room is told of the rent: the cut is the joke
            out.add(new Beat(l.at(), l.ticks(), Beat.Kind.LINE, "ghost", l.id(), l.id().equals("finale_ann_melvin") ? Set.of("reaction cut") : Set.of()));
        }
        for (Ofrenda.Said l : Ofrenda.SAID) out.add(new Beat(l.at(), l.ticks(), Beat.Kind.LINE, "rope:" + l.who(), l.id()));
        return out;
    }

    @Override
    public List<Solid.Body> bodies(float t) {
        List<Solid.Body> out = new ArrayList<>();
        for (OfrendaSimTest.Body b : sim.bodies(Ofrenda.held(t))) out.add(new Solid.Body(b.who(), b.at(), b.yaw(), b.hx(), b.hz(), b.y0(), b.y1()));
        return out;
    }

    @Override
    public Map<String, Subject> subjects(float clock) {
        float t = Ofrenda.held(clock);           // (from the picture on, the instant it was taken)
        Map<String, Subject> out = new LinkedHashMap<>();
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        Subject ghost = Subject.person("ghost", OfrendaBlocking.face(t), g.at(), OfrendaBlocking.GHOST_TOP, g.yaw()).head(FACE * OfrendaBlocking.GHOST_TOP).posed(pose(ghostAnims, "animation.papon_finale.", g, t,
                Acting.ghost(t)));
        out.put("ghost", g.shown() ? ghost : ghost.hidden());
        for (Mourner m : Mourner.values()) {
            OfrendaBlocking.Pose p = OfrendaBlocking.mourner(m, t);
            Subject s = Subject.person("mourner:" + m.name(), OfrendaBlocking.eyes(m, t), p.at(), m.height(), p.yaw()).head(FACE * m.height())
                    .posed(pose(mournerAnims, "animation.papon_mourner.", p, t, Acting.mourner(m, t)));
            out.put(s.id(), p.shown() ? s : s.hidden());
        }
        // the rest are things where the take frames them
        OfrendaCamera.Take k = null;
        for (OfrendaCamera.Take x : raw) if (t >= x.from() && t < x.to()) k = x;
        if (k != null) for (OfrendaCamera.Mark m : k.marks().apply(t)) {
            if (out.containsKey(m.who())) continue;
            Subject s = Subject.object(m.who(), m.at(), OfrendaSimTest.height(m.who()));
            out.put(m.who(), OfrendaSimTest.shown(m.who(), t) ? s : s.hidden());
        }
        // whoever the take names only for a part of it stands where they come in (or were last) for the rest: the critic would measure their first
        // step from wherever another shot last framed them
        if (k != null) for (OfrendaCamera.Mark m : named(k)) {
            if (out.containsKey(m.who())) continue;
            OfrendaCamera.Mark at = null;
            for (float d = 0.5F; at == null && d < k.to() - k.from() + 1; d += 0.5F)
                for (float u : new float[]{t + d, t - d}) if (at == null && u >= k.from() && u < k.to()) at = k.marks().apply(u).stream().filter(o -> o.who().equals(m.who())).findFirst().orElse(null);
            if (at != null) out.put(m.who(), Subject.object(m.who(), at.at(), OfrendaSimTest.height(m.who())));
        }
        return out;
    }

    private final Map<OfrendaCamera.Take, List<OfrendaCamera.Mark>> named = new java.util.IdentityHashMap<>();

    /** Everyone a take names at any time of it. */
    private List<OfrendaCamera.Mark> named(OfrendaCamera.Take k) {
        return named.computeIfAbsent(k, q -> {
            Map<String, OfrendaCamera.Mark> all = new LinkedHashMap<>();
            for (float t = q.from(); t < q.to(); t += 1) for (OfrendaCamera.Mark m : q.marks().apply(t)) all.putIfAbsent(m.who(), m);
            return List.copyOf(all.values());
        });
    }

    /** What the body is doing, for act.statue: its clip, how far into it (held once a held clip ends), its acting. */
    private static float[] pose(BakedAnimations anims, String prefix, OfrendaBlocking.Pose p, float t, Acting.Add act) {
        Animation a = anims.getAnimation(prefix + p.clip());
        float into = t - p.clipFrom();
        if (a != null && a.loopType() != Animation.LoopType.LOOP) into = (float) Math.min(into, a.length());
        float sway = 0;
        for (float[] r : act.bones().values()) for (float v : r) sway += v;
        return new float[]{p.clip().hashCode(), Math.round(into), Math.round(sway * 4)};
    }
}
