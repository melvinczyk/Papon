import com.google.gson.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/**
 * A pack mod's vanilla-style model and its AnimationDefinitions, read by running them (no game): what tools/gen_puppets.py builds a puppet from.
 *   java -cp <sim class path> tools/java/ModelDump.java out.json <Model class | Model class#method>[,more] [Animation class,...]
 * {"parts": {<model>: [{name, parent, pivot, rot, scale, quads: [12 corners, 8 uvs, 3 normal]}]}, "clips": {name: {length, loop, bones: {bone: {rot|pos|scale: [[t, x, y, z, smooth]]}}}}}
 * Rotations in radians, moves in the model's own terms (y down).
 */
public class ModelDump {
    static Object get(Object o, String f) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); } catch (NoSuchFieldException e) { }
        throw new NoSuchFieldException(o.getClass() + "." + f);
    }

    static double r(float v) { return Math.round(v * 1e5) / 1e5; }

    static JsonArray arr(float... v) { JsonArray a = new JsonArray(); for (float x : v) a.add(r(x)); return a; }

    static void walk(String name, Object part, int parent, JsonArray out) throws Exception {
        JsonObject p = new JsonObject();
        p.addProperty("name", name); p.addProperty("parent", parent);
        p.add("pivot", arr((float) get(part, "x"), (float) get(part, "y"), (float) get(part, "z")));
        p.add("rot", arr((float) get(part, "xRot"), (float) get(part, "yRot"), (float) get(part, "zRot")));
        p.add("scale", arr((float) get(part, "xScale"), (float) get(part, "yScale"), (float) get(part, "zScale")));
        JsonArray quads = new JsonArray();
        for (Object cube : (List<?>) get(part, "cubes")) for (Object poly : (Object[]) get(cube, "polygons")) {
            if (poly == null) continue;
            JsonArray q = new JsonArray(), uv = new JsonArray();
            for (Object v : (Object[]) get(poly, "vertices")) {
                org.joml.Vector3f at = (org.joml.Vector3f) get(v, "pos");
                q.add(r(at.x)); q.add(r(at.y)); q.add(r(at.z));
                uv.add(r((float) get(v, "u"))); uv.add(r((float) get(v, "v")));
            }
            q.addAll(uv);
            org.joml.Vector3f n = (org.joml.Vector3f) get(poly, "normal");
            q.add(r(n.x)); q.add(r(n.y)); q.add(r(n.z));
            quads.add(q);
        }
        p.add("quads", quads);
        int me = out.size();
        out.add(p);
        for (Map.Entry<?, ?> e : ((Map<?, ?>) get(part, "children")).entrySet()) walk((String) e.getKey(), e.getValue(), me, out);
    }

    public static void main(String[] a) throws Exception {
        JsonObject all = new JsonObject(), parts = new JsonObject(), clips = new JsonObject();
        for (String s : a[1].split(",")) {
            String cls = s.contains("#") ? s.substring(0, s.indexOf('#')) : s, only = s.contains("#") ? s.substring(s.indexOf('#') + 1) : null;
            Class<?> c = Class.forName(cls, false, ModelDump.class.getClassLoader());
            for (Method m : c.getDeclaredMethods()) {
                if (!Modifier.isStatic(m.getModifiers()) || !m.getReturnType().getSimpleName().equals("LayerDefinition") || only != null && !m.getName().equals(only) || m.getParameterCount() > 0) continue;
                m.setAccessible(true);
                Object layer = m.invoke(null), root = layer.getClass().getMethod("bakeRoot").invoke(layer);
                JsonArray out = new JsonArray();
                walk("", root, -1, out);
                parts.add(c.getSimpleName() + "#" + m.getName(), out);
                System.out.println(c.getSimpleName() + "#" + m.getName() + ": " + out.size() + " parts");
            }
        }
        if (a.length > 2) for (String s : a[2].split(",")) for (Field f : Class.forName(s).getDeclaredFields()) {
            if (!f.getType().getSimpleName().equals("AnimationDefinition")) continue;
            f.setAccessible(true);
            net.minecraft.client.animation.AnimationDefinition d = (net.minecraft.client.animation.AnimationDefinition) f.get(null);
            JsonObject clip = new JsonObject(), bones = new JsonObject();
            clip.addProperty("length", d.lengthInSeconds()); clip.addProperty("loop", d.looping());
            for (var e : d.boneAnimations().entrySet()) {
                JsonObject b = new JsonObject();
                for (var ch : e.getValue()) {
                    var g = ch.target();
                    String n = g == net.minecraft.client.animation.AnimationChannel.Targets.ROTATION ? "rot" : g == net.minecraft.client.animation.AnimationChannel.Targets.POSITION ? "pos" : "scale";
                    JsonArray ks = new JsonArray();
                    for (var k : ch.keyframes()) {
                        JsonArray q = arr(k.timestamp(), k.target().x(), k.target().y(), k.target().z());
                        q.add(k.interpolation() == net.minecraft.client.animation.AnimationChannel.Interpolations.CATMULLROM ? 1 : 0);
                        ks.add(q);
                    }
                    b.add(n, ks);
                }
                bones.add(e.getKey(), b);
            }
            clip.add("bones", bones);
            clips.add(f.getName(), clip);
        }
        all.add("parts", parts); all.add("clips", clips);
        try (Writer w = new FileWriter(a[0])) { new Gson().toJson(all, w); }
        System.out.println(clips.keySet());
    }
}
