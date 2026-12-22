package com.groid.papon.finale.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.RenderUtils;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Any mob's model as one skeleton (2026-12-22, the user: "a lot of bosses dont even have animations"): vanilla's ModelPart, Citadel's and
 * LionfishAPI's boxes and GeckoLib's bones alike, read where their own animation left them, turned in the mob's own frame (x its left, y up,
 * z ahead; lengths as parts of its height) and written back. So a pose says "this hand on that hip, the elbow out", whatever the axes and
 * signs of the model, and feet stay where they stand ({@link #plant}). {@link MobActs} applies it on the way to being drawn.
 */
public final class MobRig {
    /** How one kind of model keeps a bone. */
    private interface Raw {
        /** x y z of its pivot from its parent's (blocks), then its three turns (radians, about z, then y, then x). */
        void read(float[] six);

        void write(float[] six);
    }

    public static final class Node {
        public final String name;
        @Nullable public final Node parent;
        final Raw raw;
        final float[] was = new float[6], now = new float[6];
        /** Where it is and how it is turned, in the mob's frame. */
        public final Vector3f p = new Vector3f();
        public final Quaternionf q = new Quaternionf();
        /** Its own boxes round its pivot, in its own frame; null: none. */
        @Nullable final Vector3f lo, hi;
        boolean touched;

        Node(String name, @Nullable Node parent, Raw raw, @Nullable Vector3f lo, @Nullable Vector3f hi) { this.name = name; this.parent = parent; this.raw = raw; this.lo = lo; this.hi = hi; }

        boolean under(Node a) { for (Node n = this; n != null; n = n.parent) if (n == a) return true; return false; }
    }

    /** Parents before children. */
    public final List<Node> nodes = new ArrayList<>();
    private final Quaternionf base = new Quaternionf();
    private final Vector3f floor = new Vector3f();
    private final Map<String, Node> roles = new LinkedHashMap<>();
    private final Map<Node, Vector3f> stood = new IdentityHashMap<>();
    private final Map<Node, Quaternionf> flat = new IdentityHashMap<>();
    private float height;

    // ------------------------------------------------------------------ building it

    private static final Map<Object, MobRig> RIGS = new java.util.WeakHashMap<>();

    /** The skeleton of what draws it (one for all who share the model), or null. */
    @Nullable
    public static MobRig of(Entity e, String id) {
        Object model = model(e);
        if (model == null) return null;
        MobRig r = RIGS.computeIfAbsent(model, m -> new MobRig(m, id));
        return r.nodes.isEmpty() ? null : r;
    }

    @Nullable
    private static Object model(Entity e) {
        if (e instanceof GeoEntity g) return hooked(g);
        EntityRenderer<?> r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        return r instanceof LivingEntityRenderer<?, ?> l ? l.getModel() : null;
    }

    private MobRig(Object model, String id) {
        if (model instanceof Tops t) {
            base.rotationY(Mth.PI);
            for (GeoBone b : t.of) gecko(b, null);
        } else {
            base.rotationX(Mth.PI);
            floor.set(0, 1.501F, 0);
            vanilla(model);
        }
        roles(id);
    }

    private void gecko(GeoBone b, @Nullable Node parent) {
        float px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
        GeoBone up = b.getParent();
        float ux = up == null ? 0 : up.getPivotX() / 16, uy = up == null ? 0 : up.getPivotY() / 16, uz = up == null ? 0 : up.getPivotZ() / 16;
        Vector3f lo = null, hi = null;
        for (GeoCube c : b.getCubes()) for (GeoQuad q : c.quads()) {
            if (q == null) continue;
            for (GeoVertex v : q.vertices()) {
                Vector3f at = new Vector3f(v.position()).sub(px, py, pz);
                if (lo == null) { lo = new Vector3f(at); hi = new Vector3f(at); }
                lo.min(at);
                hi.max(at);
            }
        }
        Node n = new Node(b.getName(), parent, new Raw() {
            @Override public void read(float[] s) {
                s[0] = px - ux - b.getPosX() / 16; s[1] = py - uy + b.getPosY() / 16; s[2] = pz - uz + b.getPosZ() / 16;
                s[3] = b.getRotX(); s[4] = b.getRotY(); s[5] = b.getRotZ();
            }

            @Override public void write(float[] s) {
                b.setPosX(-(s[0] - px + ux) * 16); b.setPosY((s[1] - py + uy) * 16); b.setPosZ((s[2] - pz + uz) * 16);
                b.setRotX(s[3]); b.setRotY(s[4]); b.setRotZ(s[5]);
                // (GeckoLib forgets the flags itself at the end of its next tick: left up, it would think a controller had moved them)
                b.resetStateChanges();
            }
        }, lo, hi);
        nodes.add(n);
        for (GeoBone k : b.getChildBones()) gecko(k, n);
    }

    private void vanilla(Object model) {
        // every part its fields hold, under a name; then who is whose child
        Map<Object, String> names = new IdentityHashMap<>();
        List<Object> all = new ArrayList<>();
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(model);
                    if (v instanceof ModelPart || v != null && !v.getClass().isArray() && field(v.getClass(), "rotateAngleX") != null) {
                        if (names.putIfAbsent(v, f.getName()) == null) all.add(v);
                    } else if (v instanceof Object[] a) for (int i = 0; i < a.length; i++)
                        if (a[i] instanceof ModelPart || a[i] != null && field(a[i].getClass(), "rotateAngleX") != null) if (names.putIfAbsent(a[i], f.getName() + i) == null) all.add(a[i]);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // not to be had
                }
            }
        Map<Object, Object> parent = new IdentityHashMap<>();
        for (int i = 0; i < all.size(); i++) {
            Object o = all.get(i);
            for (Map.Entry<String, Object> k : children(o).entrySet()) {
                parent.putIfAbsent(k.getValue(), o);
                // the name its model gave it is the better one of a vanilla part's two
                if (names.put(k.getValue(), k.getKey().isEmpty() ? names.getOrDefault(k.getValue(), "part" + i) : k.getKey()) == null) all.add(k.getValue());
            }
        }
        for (Object o : all) if (!parent.containsKey(o)) part(o, null, names);
    }

    private void part(Object o, @Nullable Node parent, Map<Object, String> names) {
        Vector3f lo = null, hi = null;
        for (float[] c : boxes(o)) {
            if (lo == null) { lo = new Vector3f(c[0], c[1], c[2]).div(16); hi = new Vector3f(c[3], c[4], c[5]).div(16); }
            lo.min(new Vector3f(c[0], c[1], c[2]).div(16));
            hi.max(new Vector3f(c[3], c[4], c[5]).div(16));
        }
        Raw raw;
        if (o instanceof ModelPart m) raw = new Raw() {
            @Override public void read(float[] s) { s[0] = m.x / 16; s[1] = m.y / 16; s[2] = m.z / 16; s[3] = m.xRot; s[4] = m.yRot; s[5] = m.zRot; }

            @Override public void write(float[] s) { m.x = s[0] * 16; m.y = s[1] * 16; m.z = s[2] * 16; m.xRot = s[3]; m.yRot = s[4]; m.zRot = s[5]; }
        };
        else {
            String[] n = {"rotationPointX", "rotationPointY", "rotationPointZ", "rotateAngleX", "rotateAngleY", "rotateAngleZ"};
            Field[] f = new Field[6];
            for (int i = 0; i < 6; i++) f[i] = field(o.getClass(), n[i]);
            raw = new Raw() {
                @Override public void read(float[] s) { try { for (int i = 0; i < 6; i++) s[i] = f[i].getFloat(o) / (i < 3 ? 16 : 1); } catch (IllegalAccessException x) { throw new IllegalStateException(x); } }

                @Override public void write(float[] s) { try { for (int i = 0; i < 6; i++) f[i].setFloat(o, s[i] * (i < 3 ? 16 : 1)); } catch (IllegalAccessException x) { throw new IllegalStateException(x); } }
            };
        }
        Node node = new Node(names.get(o), parent, raw, lo, hi);
        nodes.add(node);
        for (Object k : children(o).values()) part(k, node, names);
    }

    private static Map<String, Object> children(Object o) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (o instanceof ModelPart p) {
            Map<String, ModelPart> kids = ObfuscationReflectionHelper.getPrivateValue(ModelPart.class, p, "f_104213_");
            if (kids != null) out.putAll(kids);
        } else if (get(o, "childModels") instanceof List<?> l) {
            int i = 0;
            for (Object k : l) { Object n = get(k, "boxName"); out.put(n instanceof String s && !s.isEmpty() && !out.containsKey(s) ? s : "" + " ".repeat(i++), k); }
            // (nameless ones keep their field's name: vanilla() reads a blank as none)
            Map<String, Object> named = new LinkedHashMap<>();
            out.forEach((n, k) -> named.put(n, k));
            return named;
        }
        return out;
    }

    private static List<float[]> boxes(Object o) {
        List<float[]> out = new ArrayList<>();
        if (o instanceof ModelPart p) {
            List<ModelPart.Cube> cubes = ObfuscationReflectionHelper.getPrivateValue(ModelPart.class, p, "f_104212_");
            if (cubes != null) for (ModelPart.Cube c : cubes) out.add(new float[]{c.minX, c.minY, c.minZ, c.maxX, c.maxY, c.maxZ});
        } else if (get(o, "cubeList") instanceof List<?> l) for (Object c : l) {
            float[] b = new float[6];
            String[] n = {"posX1", "posY1", "posZ1", "posX2", "posY2", "posZ2"};
            for (int i = 0; i < 6; i++) if (get(c, n[i]) instanceof Number v) b[i] = v.floatValue();
            out.add(b);
        }
        return out;
    }

    @Nullable
    private static Object get(Object o, String name) {
        Field f = field(o.getClass(), name);
        try {
            return f == null ? null : f.get(o);
        } catch (IllegalAccessException x) {
            return null;
        }
    }

    @Nullable
    static Field field(Class<?> c, String n) {
        for (; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException ignored) {
                // look further up
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ GeckoLib: its bones are turned between its animation and its drawing

    /** The top bones of a baked model, as the list a renderer walks once its animation is done: whoever is about to be drawn is posed first. */
    static final class Tops extends AbstractList<GeoBone> {
        final List<GeoBone> of;
        @Nullable Runnable first;

        Tops(List<GeoBone> of) { this.of = of; }

        @Override public GeoBone get(int i) { return of.get(i); }

        @Override public int size() { return of.size(); }

        @Override public Iterator<GeoBone> iterator() {
            Runnable r = first;
            if (r != null && StackWalker.getInstance().walk(s -> s.limit(4).anyMatch(f -> f.getMethodName().equals("actuallyRender")))) r.run();
            return of.iterator();
        }
    }

    /** The baked model a mob is drawn from, its list of top bones made ours (again after every reload of the assets). */
    @Nullable
    static Tops hooked(GeoEntity g) {
        try {
            @SuppressWarnings({"unchecked", "rawtypes"}) var at = ((GeoModel) RenderUtils.getGeoModelForEntity((Entity) g)).getModelResource(g);
            BakedGeoModel m = GeckoLibCache.getBakedModels().get(at);
            if (m == null) return null;
            if (m.topLevelBones() instanceof Tops t) return t;
            Tops t = new Tops(m.topLevelBones());
            GeckoLibCache.getBakedModels().put(at, new BakedGeoModel(t, m.properties()));
            return t;
        } catch (RuntimeException x) {
            return null;
        }
    }

    // ------------------------------------------------------------------ which bone is what

    /** Bones by the part they play, where their names do not say it (MobMoves fills it): id -> role, bone, role, bone ... */
    static final Map<String, String[]> ROLES = new java.util.HashMap<>();

    private void roles(String id) {
        String[] own = ROLES.getOrDefault(id, new String[0]);
        for (int i = 0; i < own.length; i += 2) { Node n = named(own[i + 1]); if (n != null) roles.put(own[i], n); }
        List<String> said = new ArrayList<>();
        for (int i = 0; i < own.length; i += 2) said.add(own[i]);
        for (String side : new String[]{"R", "L"}) {
            for (String limb : new String[]{"arm", "leg"}) {
                if (said.contains(limb + side)) continue;
                Node up = find(side, limb.equals("arm") ? new String[]{"upperarm", "arm", "shoulder"} : new String[]{"upperleg", "thigh", "leg", "hip"});
                if (up != null) roles.put(limb + side, up);
            }
            below("arm" + side, "fore" + side, said, "forearm", "lowerarm", "arm", "elbow", "fore");
            below("leg" + side, "shin" + side, said, "lowerleg", "shin", "calf", "knee", "leg");
        }
        for (String[] r : new String[][]{{"head", "head", "skull"}, {"jaw", "jaw", "mouth"}, {"body", "torso", "upperbody", "body", "chest", "waist", "spine"}, {"neck", "neck"}}) {
            if (said.contains(r[0])) continue;
            Node best = null;
            for (int k = 1; k < r.length && best == null; k++) {
                for (Node n : nodes) if (plain(n.name).equals(r[k])) { best = n; break; }
                if (best == null) for (Node n : nodes) if (plain(n.name).contains(r[k]) && !plain(n.name).contains("band")) { best = n; break; }
            }
            if (best != null) roles.put(r[0], best);
        }
    }

    private static String plain(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    private static boolean side(String n, String side) {
        String p = plain(n), s = side.equals("R") ? "right" : "left", o = side.equals("R") ? "left" : "right";
        if (p.contains(s)) return !p.contains(o);
        if (p.contains(o)) return false;
        String low = n.toLowerCase(Locale.ROOT), c = side.toLowerCase(Locale.ROOT);
        return low.startsWith(c + "_") || low.endsWith("_" + c) || low.contains("_" + c + "_") || n.endsWith(side) || n.length() > 1 && n.startsWith(c) && Character.isUpperCase(n.charAt(1));
    }

    @Nullable
    private Node find(String side, String[] words) {
        for (String w : words) for (Node n : nodes) if (side(n.name, side) && plain(n.name).contains(w) && !plain(n.name).contains("armor") && !plain(n.name).contains("fore")) return n;
        return null;
    }

    private void below(String of, String role, List<String> said, String... words) {
        Node up = roles.get(of);
        if (up == null || said.contains(role)) return;
        for (String w : words) for (Node n : nodes) if (n != up && n.under(up) && plain(n.name).contains(w) && !plain(n.name).contains("armor")) { roles.put(role, n); return; }
    }

    @Nullable
    private Node named(String bone) { for (Node n : nodes) if (n.name.equals(bone)) return n; return null; }

    /** A bone by the part it plays ("armR", "foreL", "legR", "shinL", "head", "jaw", "neck", "body") or by its own name. */
    @Nullable
    public Node node(String s) { Node n = roles.get(s); return n != null ? n : named(s); }

    // ------------------------------------------------------------------ posing it

    /** Reads where its own animation left it. */
    void read() {
        for (Node n : nodes) { n.raw.read(n.was); System.arraycopy(n.was, 0, n.now, 0, 6); n.touched = false; }
        solve();
        if (height == 0) {
            Node h = node("head");
            height = h != null && h.p.y > 0.2F ? h.p.y * 1.15F : Math.max(0.3F, top());
        }
        stood.clear();
        flat.clear();
        for (String l : new String[]{"legR", "legL"}) {
            Node leg = node(l), shin = node("shin" + l.charAt(3));
            if (leg == null) continue;
            stood.put(leg, tip(shin != null ? shin : leg));
            if (shin != null) flat.put(shin, new Quaternionf(shin.q));
        }
    }

    private float top() {
        float y = 0;
        for (Node n : nodes) if (n.lo != null) for (int c = 0; c < 8; c++) y = Math.max(y, corner(n, c).y);
        return y;
    }

    private static Vector3f corner(Node n, int c) {
        return new Vector3f((c & 1) == 0 ? n.lo.x : n.hi.x, (c & 2) == 0 ? n.lo.y : n.hi.y, (c & 4) == 0 ? n.lo.z : n.hi.z).rotate(n.q).add(n.p);
    }

    /** Where everything is, from the turns as they are now. */
    private void solve() {
        for (Node n : nodes) {
            Quaternionf up = n.parent == null ? base : n.parent.q;
            n.p.set(n.now[0], n.now[1], n.now[2]).rotate(up).add(n.parent == null ? floor : n.parent.p);
            n.q.set(up).mul(new Quaternionf().rotationZYX(n.now[5], n.now[4], n.now[3]));
        }
    }

    /** Writes the poses into its model. Returns nothing: {@link #undo} knows. */
    void write() { for (Node n : nodes) if (n.touched) n.raw.write(n.now); }

    /** Whether the model still stands as {@link #write} left it (else its animation has run again since). */
    boolean ours() {
        float[] s = new float[6];
        for (Node n : nodes) {
            if (!n.touched) continue;
            n.raw.read(s);
            for (int i = 0; i < 6; i++) if (Math.abs(s[i] - n.now[i]) > 1e-4) return false;
        }
        return true;
    }

    void undo() { if (ours()) for (Node n : nodes) if (n.touched) n.raw.write(n.was); }

    /** Turned to this in the mob's frame, its pivot there. */
    private void set(Node n, Quaternionf q, Vector3f p) {
        Quaternionf up = new Quaternionf(n.parent == null ? base : n.parent.q).conjugate();
        Vector3f at = new Vector3f(p).sub(n.parent == null ? floor : n.parent.p).rotate(up);
        Matrix3f m = up.mul(q).normalize().get(new Matrix3f());
        n.now[0] = at.x;
        n.now[1] = at.y;
        n.now[2] = at.z;
        n.now[3] = (float) Mth.atan2(m.m12(), m.m22());
        n.now[4] = (float) Math.asin(Mth.clamp(-m.m02(), -1, 1));
        n.now[5] = (float) Mth.atan2(m.m01(), m.m00());
        n.touched = true;
        solve();
    }

    /** Its height, in the model's own blocks. */
    public float height() { return height; }

    /** Which side it is on: -1 its right, 1 its left, by its role or its place. */
    private float out(String bone, Node n) {
        char c = bone.charAt(bone.length() - 1);
        return c == 'R' ? -1 : c == 'L' ? 1 : n.p.x < 0 ? -1 : 1;
    }

    private static Quaternionf turned(float pitch, float yaw, float roll) { return new Quaternionf().rotationYXZ(yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD, roll * Mth.DEG_TO_RAD); }

    /** Turned about its joint, degrees: down (a nod), to its left, over to its right. */
    public void turn(String bone, float pitch, float yaw, float roll) {
        Node n = node(bone);
        if (n != null) set(n, turned(pitch, yaw, roll).mul(n.q), n.p);
    }

    /** Moved, in parts of its height: to its left, up, ahead. */
    public void shift(String bone, float x, float y, float z) {
        Node n = node(bone);
        if (n != null) set(n, new Quaternionf(n.q), new Vector3f(x, y, z).mul(height).add(n.p));
    }

    /** The far end of a bone: the middle of the end of its own boxes, or its first child. */
    private Vector3f tip(Node n) {
        if (n.lo != null) {
            float[] far = {-n.lo.x, n.hi.x, -n.lo.y, n.hi.y, -n.lo.z, n.hi.z};
            int k = 0;
            for (int i = 1; i < 6; i++) if (far[i] > far[k]) k = i;
            Vector3f t = new Vector3f(n.lo).add(n.hi).mul(0.5F);
            float v = (k & 1) == 0 ? -far[k] : far[k];
            if (k < 2) t.x = v; else if (k < 4) t.y = v; else t.z = v;
            return t.rotate(n.q).add(n.p);
        }
        for (Node c : nodes) if (c.parent == n) return c.lo != null && c.p.distance(n.p) < 0.03F * height ? tip(c) : new Vector3f(c.p);
        return new Vector3f(0, -0.1F * height, 0).add(n.p);
    }

    /** Points a bone, from where it points now: out to its side, up, ahead; {@code k} of the way. */
    public void aim(String bone, float out, float up, float ahead, float k) {
        Node n = node(bone);
        if (n == null || k == 0) return;
        Node low = bone.startsWith("arm") ? node("fore" + bone.substring(3)) : bone.startsWith("leg") ? node("shin" + bone.substring(3)) : null;
        point(n, low != null ? new Vector3f(low.p) : tip(n), new Vector3f(out * out(bone, n), up, ahead).normalize(), k);
    }

    private void point(Node n, Vector3f end, Vector3f to, float k) {
        Vector3f d = end.sub(n.p);
        if (d.lengthSquared() < 1e-8) return;
        Quaternionf r = new Quaternionf().rotationTo(d.normalize(), to);
        set(n, new Quaternionf().slerp(r, k).mul(n.q), n.p);
    }

    /** A hand (or foot) to a point of the mob's frame, the joint bent toward {@code pole}; with one bone only it points there. */
    private void reach(Node a, @Nullable Node b, Vector3f to, Vector3f pole, float k) {
        if (b == null) { point(a, tip(a), new Vector3f(to).sub(a.p).normalize(), k); return; }
        Vector3f hand = tip(b), at = new Vector3f(hand).lerp(to, k);
        float la = b.p.distance(a.p), lb = hand.distance(b.p);
        Vector3f d = new Vector3f(at).sub(a.p);
        float len = Mth.clamp(d.length(), Math.abs(la - lb) + 1e-3F, (la + lb) * 0.999F);
        d.normalize();
        Vector3f bent = new Vector3f(b.p).sub(a.p);
        Vector3f side = new Vector3f(pole).normalize().mul(k).add(new Vector3f(bent).sub(new Vector3f(d).mul(bent.dot(d))).mul((1 - k) / Math.max(1e-4F, la)));
        side.sub(new Vector3f(d).mul(side.dot(d)));
        if (side.lengthSquared() < 1e-8) side.set(0, 0, 1).sub(new Vector3f(d).mul(d.z));
        side.normalize();
        float x = (la * la - lb * lb + len * len) / (2 * len), y = Mth.sqrt(Math.max(0, la * la - x * x));
        point(a, new Vector3f(b.p), new Vector3f(d).mul(x).add(side.mul(y)).normalize(), 1);
        point(b, tip(b), new Vector3f(d).mul(len).add(a.p).sub(b.p).normalize(), 1);
    }

    /** A hand to a place off another bone's joint (parts of its height: out to that hand's side, up, ahead), the elbow toward (out, up, ahead). */
    public void hand(String side, String by, float out, float up, float ahead, float eo, float eu, float ea, float k) {
        Node a = node("arm" + side), at = node(by);
        if (a == null || at == null || k == 0) return;
        float s = side.equals("R") ? -1 : 1;
        reach(a, node("fore" + side), new Vector3f(out * s, up, ahead).mul(height).add(at.p), new Vector3f(eo * s, eu, ea), k);
    }

    /** Puts its feet back where its own animation had them, knees ahead. */
    public void plant() {
        for (String s : new String[]{"R", "L"}) {
            Node leg = node("leg" + s), shin = node("shin" + s);
            if (leg == null || !stood.containsKey(leg)) continue;
            reach(leg, shin, stood.get(leg), new Vector3f(0, 0, 1), 1);
        }
    }

    /** The middle between its hips (or half its height up). */
    private Vector3f hips() {
        Node r = node("legR"), l = node("legL");
        return r != null && l != null ? new Vector3f(r.p).add(l.p).mul(0.5F) : new Vector3f(0, height * 0.42F, 0);
    }

    /** All of it above the hips, turned about them as one, the feet left standing: down, to its left, over to its right. */
    public void lean(float pitch, float yaw, float roll) {
        Vector3f about = hips();
        Quaternionf r = turned(pitch, yaw, roll);
        List<Node> tops = new ArrayList<>();
        for (Node n : nodes) if (n.parent == null) above(n, tops);
        for (Node n : tops) set(n, new Quaternionf(r).mul(n.q), new Vector3f(n.p).sub(about).rotate(r).add(about));
        plant();
    }

    /** The highest bones without a leg under them; a trunk its legs hang from goes whole (its feet are planted after). */
    private void above(Node n, List<Node> out) {
        Node r = node("legR"), l = node("legL");
        boolean legs = r != null && r.under(n) || l != null && l.under(n);
        if (!legs || n == node("body") || n.lo != null && n != r && n != l) { if (n != r && n != l) out.add(n); return; }
        for (Node c : nodes) if (c.parent == n) above(c, out);
    }

    /** All of it over its feet, moved (parts of its height: to its left, up, ahead), the feet left standing. */
    public void sway(float x, float y, float z) {
        for (Node n : nodes) if (n.parent == null) { n.now[0] += 0; set(n, new Quaternionf(n.q), new Vector3f(x, y, z).mul(height).add(n.p)); }
        plant();
    }

    /** All of it, feet and all, turned about the floor under it. */
    public void tip(float pitch, float yaw, float roll) {
        Quaternionf r = turned(pitch, yaw, roll);
        for (Node n : nodes) if (n.parent == null) set(n, new Quaternionf(r).mul(n.q), new Vector3f(n.p).rotate(r));
    }

    /** All of it, feet and all, moved. */
    public void go(float x, float y, float z) { for (Node n : nodes) if (n.parent == null) set(n, new Quaternionf(n.q), new Vector3f(x, y, z).mul(height).add(n.p)); }

    /** For the capture's report: every bone, its parent, its joint, its boxes; and who plays what. */
    public String json() {
        read();
        StringBuilder s = new StringBuilder("{\"height\":" + height + ",\"roles\":{");
        List<String> l = new ArrayList<>();
        roles.forEach((r, n) -> l.add("\"" + r + "\":\"" + n.name + "\""));
        s.append(String.join(",", l)).append("},\"bones\":[");
        l.clear();
        for (Node n : nodes) l.add(String.format(Locale.ROOT, "\n[\"%s\",\"%s\",[%.2f,%.2f,%.2f],%s]", n.name, n.parent == null ? "" : n.parent.name, n.p.x, n.p.y, n.p.z,
                n.lo == null ? "null" : String.format(Locale.ROOT, "[%.2f,%.2f,%.2f]", tip(n).x, tip(n).y, tip(n).z)));
        return s.append(String.join(",", l)).append("]}").toString();
    }
}
