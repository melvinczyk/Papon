package com.groid.papon.finale;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.groid.papon.finale.Rope.Act;
import com.groid.papon.finale.Rope.Who;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The acting rigs (finale/Rigs) out of the room, for tools/rig_strip.py: who, "clip@tick clip@tick" (or "wrestle:LENGTH"), the ticks to draw. Round 0 0 0, facing +z. */
public final class RigStrip {
    private static float T0 = Ofrenda.SHUT + 1500;

    /** A tick of the scene: 11700, or one of Ofrenda's own names with something added: SLAM-4. */
    static float tick(String s) throws Exception {
        int i = 0;
        while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) i++;
        if (Character.isDigit(s.charAt(0))) return Float.parseFloat(s);
        return Ofrenda.class.getField(s.substring(0, i)).getInt(null) + (i < s.length() ? Float.parseFloat(s.substring(i)) : 0);
    }

    /** "scene": these of the cast as the film has them then, where they are, with the props within three blocks of them. */
    private static void scene(String out, List<String> who, String ticks) throws Exception {
        JsonObject o = new JsonObject(), parts = new JsonObject();
        JsonArray frames = new JsonArray();
        Map<String, Boolean> met = new HashMap<>();
        for (String s : ticks.split(",")) {
            float t = tick(s);
            JsonObject f = new JsonObject();
            JsonArray ps = new JsonArray(), props = new JsonArray();
            List<Vec3> at = new ArrayList<>();
            for (Puppet.Drawn d : Show.puppets(t)) if (who.contains(d.who()) || d.who().equals("page")) { if (who.contains(d.who())) at.add(d.at()); put(d, met, parts, ps); }
            for (Rope.Prop p : Rope.props(t)) if (p.mesh().indexOf(':') < 0 && at.stream().anyMatch(v -> Math.hypot(v.x - p.at().x, v.z - p.at().z) < 2.5)) props.add(prop(p));
            f.addProperty("t", s); f.add("parts", ps); f.add("props", props); frames.add(f);
        }
        o.add("parts", parts); o.add("frames", frames);
        Files.writeString(Path.of(out), o.toString());
    }

    private static JsonArray prop(Rope.Prop p) { JsonArray m = new JsonArray(); m.add(p.mesh()); for (double v : new double[]{p.at().x, p.at().y - Room.Y, p.at().z, p.yaw(), p.pitch(), p.roll(), p.scale()}) m.add(v); return m; }

    private static void put(Puppet.Drawn d, Map<String, Boolean> met, JsonObject parts, JsonArray ps) {
        for (Puppet.Placed p : d.parts()) {
            if (met.putIfAbsent(p.part().id(), true) == null) {
                JsonObject x = new JsonObject();
                JsonArray q = new JsonArray();
                for (Puppet.Quad k : p.part().quads()) { JsonArray r = new JsonArray(); for (float v : k.p()) r.add(v); for (float v : k.uv()) r.add(v); q.add(r); }
                x.addProperty("tex", p.part().texture()); x.addProperty("rgb", p.part().rgb()); x.addProperty("glow", p.part().glow()); x.add("quads", q);
                parts.add(p.part().id(), x);
            }
            JsonArray m = new JsonArray();
            m.add(p.part().id()); m.add(d.alpha());
            float[] v = new Matrix4f().translate((float) d.at().x, (float) (d.at().y - Room.Y), (float) d.at().z).mul(p.at()).get(new float[16]);
            for (float z : v) m.add(z);
            ps.add(m);
        }
    }

    public static void main(String[] a) throws Exception {
        if (a[2].equals("scene")) { scene(a[0], List.of(a[1].split("\\+")), a[3]); return; }
        String who = a[1];
        String[] clips = a[2].split(" ");
        if (clips[0].startsWith("photo")) T0 = Ofrenda.LENS + 20;
        // "room": as Room has him, round where he is then; the ticks are the scene's own
        boolean room = clips[0].equals("room");
        if (room) T0 = 0;
        boolean bout = clips[0].startsWith("wrestle");
        float len = bout && clips[0].contains(":") ? Float.parseFloat(clips[0].split(":")[1]) : 90;
        Rigs.Bout b = room ? Rigs.bout() : new Rigs.Bout(new Vec3(0, Room.Y + 1.425, 0), T0, T0 + len, T0 + len + 16);
        List<Who> cast = new ArrayList<>();
        if (bout) { cast.add(who("helvar", t -> Act.still(new Vec3(0, Room.Y, -1.65), 0F, true).doing("x", 0F))); cast.add(who("enforcer", t -> Act.still(new Vec3(0, Room.Y, 1.45), 180F, true).doing("wrestle", T0 - 20))); }
        else if (room) { Who r = Rope.who(who); Vec3 at = r.act(Float.parseFloat(a[3].split(",")[0])).at(); cast.add(who(who, t -> { Act c = r.act(t); return new Act(new Vec3(c.at().x - at.x, c.at().y, c.at().z - at.z), c.yaw(), c.headYaw(), c.headPitch(), c.shown(), c.anim(), c.since(), c.walk(), c.pitch(), c.roll(), c.size(), c.k()); })); }
        else cast.add(who(who, t -> {
            Act out = Act.still(new Vec3(0, Room.Y, 0), 0F, true);
            for (String c : clips) {
                String[] n = c.split("@");
                float from = T0 + (n.length > 1 ? Float.parseFloat(n[1]) : 0);
                if (t < from && c != clips[0]) continue;
                String[] w = n[0].split("=");
                String does = w[0].equals("idle") ? "" : w[0];
                double v = w.length > 1 ? Double.parseDouble(w[1]) : 0;
                out = new Act(new Vec3(0, Room.Y, v * (t - T0)), 0F, 0F, 0F, true, does, n.length > 1 ? from : T0 - 200, (float) v, 0F, 0F, 1F, 0F);
            }
            return out;
        }));
        JsonObject o = new JsonObject(), parts = new JsonObject();
        JsonArray frames = new JsonArray();
        Map<String, Boolean> met = new HashMap<>();
        for (String s : a[3].split(",")) {
            float t = T0 + Float.parseFloat(s);
            JsonObject f = new JsonObject();
            JsonArray ps = new JsonArray(), props = new JsonArray();
            List<Puppet.Drawn> all = new ArrayList<>();
            for (Who w : cast) { Rigs.Posed p = Rigs.posed(w, b, t); List<Puppet.Placed> pl = p.body().place(p.root()); if (w.act(t).anim().equals("photo") && w.name().equals("helvar")) Rigs.thumb(p, pl); if (w.name().equals("hydra")) { Rigs.straws(p, w.act(t), pl); if (w.act(t).anim().equals("drink")) all.add(Rigs.cup(p, w.act(t), 1)); } all.add(new Puppet.Drawn(w.name(), p.at(), pl, 1, 0xFFFFFF, 1)); if (a.length > 4) System.out.println(s + " " + Rigs.probe(w, b, t)); }
            List<Rope.Prop> pr = new ArrayList<>();
            if (bout) { Rigs.table(b, t, 1.9, pr); pr.add(Rigs.ledger(b, t)); pr.add(new Rope.Prop("chair", new Vec3(0, Room.Y, -1.75), 0, 0, 0, 1.75F)); Rigs.page(b, t, all); }
            if (who.equals("hydra") && cast.get(0).act(t).anim().equals("drink")) Rigs.hydraProps(Rigs.posed(cast.get(0), b, t), cast.get(0).act(t), pr);
            if (clips[0].startsWith("stool")) pr.add(new Rope.Prop("stool", new Vec3(0, Room.Y, 0), 0, 0, 0, 1));
            if (clips[0].startsWith("sit") || clips[0].startsWith("sad")) pr.add(new Rope.Prop("chair", new Vec3(0, Room.Y, -0.05), 0, 0, 0, who.equals("orion") ? 1.4F : 1.15F));
            for (Puppet.Drawn d : all) put(d, met, parts, ps);
            for (Rope.Prop p : pr) props.add(prop(p));
            f.addProperty("t", s); f.add("parts", ps); f.add("props", props); frames.add(f);
        }
        o.add("parts", parts); o.add("frames", frames);
        Files.writeString(Path.of(a[0]), o.toString());
    }

    private static Who who(String n, java.util.function.Function<Float, Act> f) { return new Who(n, "", "", 1F, 1, 1, 2, 0, f); }
}
