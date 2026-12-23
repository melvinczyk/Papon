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

        /** Drawn: 0 as ever, 1 not at all, 2 without its own boxes (what hangs on it stays). */
        default void show(int how) {}

        /** As its modeller left it, under no animation; false: it does not know. */
        default boolean rest(float[] six) { return false; }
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
        /** How low it came in its own animation. */
        float low;
        /** The corners of its boxes as they are drawn, each box turned about its own pivot (GeckoLib), from its joint. */
        final List<Vector3f> drawn = new ArrayList<>();

        Node(String name, @Nullable Node parent, Raw raw, @Nullable Vector3f lo, @Nullable Vector3f hi) { this.name = name; this.parent = parent; this.raw = raw; this.lo = lo; this.hi = hi; }

        boolean under(Node a) { for (Node n = this; n != null; n = n.parent) if (n == a) return true; return false; }
    }

    /** Parents before children. */
    public final List<Node> nodes = new ArrayList<>();
    private final Quaternionf base = new Quaternionf();
    private final Vector3f floor = new Vector3f();
    private final Map<String, Node> roles = new LinkedHashMap<>();
    /** A leg: its upper and lower bone, its foot; where the foot stood, how it lay, and which way the knee went, as its own animation had them. */
    private static final class Leg {
        final Node up;
        @Nullable final Node low, foot;
        final Vector3f at = new Vector3f(), knee = new Vector3f();
        final Quaternionf flat = new Quaternionf();

        Leg(Node up, @Nullable Node low, @Nullable Node foot) { this.up = up; this.low = low; this.foot = foot; }

        Vector3f end(MobRig r) { return foot != null ? new Vector3f(foot.p) : r.tip(low != null ? low : up); }
    }

    private final List<Leg> legs = new ArrayList<>();
    /** What lies on another bone and goes with it (a hat, a sleeve): the same joint, another part. */
    private final Map<Node, List<Node>> twins = new IdentityHashMap<>();
    private boolean first = true;
    private float height;
    /** What it was read from. */
    private final Object from;

    // ------------------------------------------------------------------ building it

    /** By which model it is, not by what is in it (two skeletons with the same bones are not one). */
    private static final Map<Object, MobRig> RIGS = new com.google.common.collect.MapMaker().weakKeys().makeMap();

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
        from = model;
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
        List<Vector3f> drawn = new ArrayList<>();
        for (GeoCube c : b.getCubes()) for (GeoQuad q : c.quads()) {
            if (q == null) continue;
            Vector3f about = c.pivot().toVector3f().div(16);
            Quaternionf by = new Quaternionf().rotationZYX((float) c.rotation().z, (float) c.rotation().y, (float) c.rotation().x);
            for (GeoVertex v : q.vertices()) {
                drawn.add(new Vector3f(v.position()).sub(about).rotate(by).add(about).sub(px, py, pz));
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

            @Override public void show(int how) { b.setHidden(how != 0); b.setChildrenHidden(how == 1); }

            @Override public boolean rest(float[] s) {
                var was = b.getInitialSnapshot();
                s[0] = px - ux; s[1] = py - uy; s[2] = pz - uz;
                s[3] = was == null ? 0 : was.getRotX(); s[4] = was == null ? 0 : was.getRotY(); s[5] = was == null ? 0 : was.getRotZ();
                return true;
            }
        }, lo, hi);
        n.drawn.addAll(drawn);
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
                boolean nameless = k.getKey().startsWith("#");
                if (names.put(k.getValue(), nameless ? names.getOrDefault(k.getValue(), "part" + all.size()) : k.getKey()) == null) all.add(k.getValue());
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

            @Override public void show(int how) { m.visible = how != 1; m.skipDraw = how == 2; }
        };
        else {
            String[] n = {"rotationPointX", "rotationPointY", "rotationPointZ", "rotateAngleX", "rotateAngleY", "rotateAngleZ"};
            Field[] f = new Field[6];
            for (int i = 0; i < 6; i++) f[i] = field(o.getClass(), n[i]);
            Field shown = field(o.getClass(), "showModel");
            raw = new Raw() {
                @Override public void show(int how) { try { if (shown != null) shown.setBoolean(o, how != 1); } catch (IllegalAccessException x) { throw new IllegalStateException(x); } }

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
            for (Object k : l) out.put(get(k, "boxName") instanceof String s && !s.isEmpty() && !out.containsKey(s) ? s : "#" + out.size(), k);      // (#: nameless)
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
        for (Node n : nodes) n.raw.read(n.now);
        solve();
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
            below("arm" + side, "fore" + side, said, "forearm", "lowerarm", "under", "arm2", "elbow", "fore", "arm");
            below("leg" + side, "shin" + side, said, "lowerleg", "shin", "calf", "knee", "under", "leg2", "leg");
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
        legs(said);
    }

    private void legs(List<String> said) {
        Node r = roles.get("legR"), l = roles.get("legL");
        List<Node> up = new ArrayList<>();
        for (Node n : nodes) {
            String p = plain(n.name);
            if (n == r || n == l || !(r != null && said.contains("legR")) && p.contains("leg") && !p.contains("legs") && !p.contains("legging") && !p.contains("armor") && !p.contains("base") && !p.contains("control") && !p.contains("flower") && (n.lo != null || !kids(n).isEmpty())) {
                boolean in = false;
                for (Node u : up) in |= n.under(u);
                if (!in) up.add(n);
            }
        }
        for (Node u : up) {
            Node low = u == r ? roles.get("shinR") : u == l ? roles.get("shinL") : null;
            if (low == null && !said.contains("shin")) for (Node k : kids(u)) if (low == null && (plain(k.name).matches(".*(leg|shin|calf|knee|lower|low|foot|feet|joint|ankle|claw).*") || kids(u).size() == 1 && k.lo != null)) low = k;
            Node foot = null;
            if (low != null) for (Node k : kids(low)) if (foot == null && (plain(k.name).matches(".*(foot|feet|ankle|toe|paw|hoof|leg|lower).*"))) foot = k;
            if (low != null && low.p.distance(u.p) < 0.04F) { low = foot; foot = null; }
            legs.add(new Leg(u, low, foot));
        }
    }

    private List<Node> kids(Node n) { List<Node> k = new ArrayList<>(); for (Node c : nodes) if (c.parent == n) k.add(c); return k; }

    /** Its tail (or any chain): the bones whose names say so, from its root on. */
    public List<Node> chain(String word) { List<Node> k = new ArrayList<>(); for (Node n : nodes) if (plain(n.name).contains(word)) k.add(n); return k; }

    private static String plain(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    private static boolean side(String n, String side) {
        String p = plain(n), s = side.equals("R") ? "right" : "left", o = side.equals("R") ? "left" : "right";
        if (p.contains(s)) return !p.contains(o);
        if (p.contains(o)) return false;
        String low = n.toLowerCase(Locale.ROOT), c = side.toLowerCase(Locale.ROOT);
        return low.startsWith(c + "_") || low.endsWith("_" + c) || low.contains("_" + c + "_") || n.endsWith(side) || n.length() > 1 && n.startsWith(c) && Character.isUpperCase(n.charAt(1));
    }

    /** Not a limb, whatever its name says. */
    private static final java.util.regex.Pattern NOT = java.util.regex.Pattern.compile("armor|armou?r|shadow|plate|weapon|mini|particle|guard|spike|pauldron|pad|control|group|blade|sword|shield|r[0-9]+$");

    @Nullable
    private Node find(String side, String[] words) {
        String s = side.equals("R") ? "right" : "left";
        // its plain name first ("right_arm", "RightArm", "arm_r", "armright1"); then whatever has the word, the nearest the root
        for (String w : words) for (Node n : nodes) {
            String p = plain(n.name).replaceAll("[0-9]+$", "");
            if (side(n.name, side) && (p.equals(s + w) || p.equals(w + s) || p.equals(w + s.charAt(0)) || p.equals(s.charAt(0) + w)) && (n.lo != null || !kids(n).isEmpty())) return n;
        }
        Node best = null;
        for (String w : words) {
            for (Node n : nodes) if (side(n.name, side) && plain(n.name).contains(w) && !NOT.matcher(plain(n.name)).find() && !plain(n.name).contains("fore") && (best == null || deep(n) < deep(best))) best = n;
            if (best != null) return best;
        }
        return null;
    }

    private static int deep(Node n) { int d = 0; for (Node p = n.parent; p != null; p = p.parent) d++; return d; }

    private void below(String of, String role, List<String> said, String... words) {
        Node up = roles.get(of);
        if (up == null || said.contains(role)) return;
        for (String w : words) for (Node n : nodes) if (n != up && n.under(up) && plain(n.name).contains(w) && !NOT.matcher(plain(n.name)).find() && n.p.distance(up.p) > 0.12F) { roles.put(role, n); return; }
    }

    @Nullable
    private Node named(String bone) { for (Node n : nodes) if (n.name.equals(bone)) return n; return null; }

    /** A bone by the part it plays ("armR", "foreL", "legR", "shinL", "head", "jaw", "neck", "body") or by its own name. */
    @Nullable
    public Node node(String s) { Node n = roles.get(s); return n != null ? n : named(s); }

    // ------------------------------------------------------------------ posing it

    /** Reads where its own animation left it. */
    void read() {
        seen();
        for (Node n : nodes) { n.raw.read(n.was); System.arraycopy(n.was, 0, n.now, 0, 6); n.touched = false; }
        solve();
        if (height == 0) {
            Node h = node("head");
            height = h != null && h.p.y > 0.2F ? h.p.y * 1.15F : Math.max(0.3F, top());
        }
        lifted = null;
        for (Node n : nodes) if (n.lo != null) n.low = low(n);
        if (first) { first = false; pairs(); }
        stood();
    }

    /** Out of its own animation altogether, stood as it was modelled: for one whose mod only ever has it lying about. */
    public void rest() {
        for (Node n : nodes) if (n.raw.rest(n.now)) n.touched = true;
        solve();
        stood();
    }

    private void stood() {
        for (Leg l : legs) {
            l.at.set(l.end(this));
            Node lie = l.foot != null ? l.foot : l.low;
            if (lie != null) l.flat.set(lie.q);
            l.knee.set(0, 0, 1);
            if (l.low != null) {
                Vector3f d = new Vector3f(l.at).sub(l.up.p).normalize(), b = new Vector3f(l.low.p).sub(l.up.p);
                b.sub(new Vector3f(d).mul(b.dot(d)));
                if (b.length() > 0.02F * height) l.knee.set(b.normalize());
            }
        }
    }

    private static final java.util.regex.Pattern ON = java.util.regex.Pattern.compile("hat|hair|sleeve|pants|jacket|headwear|helmet|mask|collar|hood");

    private void pairs() {
        for (Node a : nodes) for (Node b : nodes) {
            if (a == b || a.parent != b.parent || !ON.matcher(plain(b.name)).find() || ON.matcher(plain(a.name)).find() || a.lo == null && a != node("head")) continue;
            if (a.p.distance(b.p) < 0.003F && Math.abs(a.q.dot(b.q)) > 0.9999F) twins.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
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

    /** Between two poses, each over its own animation as it stands: {@code k} 0 the first, 1 the second. */
    void between(@Nullable Runnable a, @Nullable Runnable b, float k) {
        float[][] plain = now();
        if (a != null) a.run();
        seen();
        float[][] from = now();
        for (int i = 0; i < plain.length; i++) System.arraycopy(plain[i], 0, nodes.get(i).now, 0, 6);
        lifted = null;
        solve();
        if (b != null) b.run();
        Quaternionf q = new Quaternionf(), r = new Quaternionf();
        Matrix3f m = new Matrix3f();
        for (int i = 0; i < from.length; i++) {
            Node n = nodes.get(i);
            if (!n.touched) continue;
            float[] f = from[i], t = n.now;
            for (int j = 0; j < 3; j++) t[j] = Mth.lerp(k, f[j], t[j]);
            q.rotationZYX(f[5], f[4], f[3]).slerp(r.rotationZYX(t[5], t[4], t[3]), k).normalize().get(m);
            turns(m, t);
        }
        solve();
    }

    private float[][] now() { float[][] s = new float[nodes.size()][]; for (int i = 0; i < s.length; i++) s[i] = nodes.get(i).now.clone(); return s; }

    /** A turn as the three a bone keeps. */
    private static void turns(Matrix3f m, float[] to) {
        to[3] = (float) Mth.atan2(m.m12(), m.m22());
        to[4] = (float) Math.asin(Mth.clamp(-m.m02(), -1, 1));
        to[5] = (float) Mth.atan2(m.m01(), m.m00());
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

    void undo() { seen(); if (ours()) for (Node n : nodes) if (n.touched) n.raw.write(n.was); }

    private final List<Node> gone = new ArrayList<>();

    private void seen() { for (Node n : gone) n.raw.show(0); gone.clear(); }

    /** Not drawn, nor what hangs on it: an arm somebody has run off with. */
    public void hide(String... of) { for (String s : of) { Node n = node(s); if (n != null) { n.raw.show(1); gone.add(n); } } }

    /** What it holds, a model of its own in a field of its model (the mutant skeleton's crossbow, which its layer hangs on the hand): not drawn. */
    public void drop(String held) {
        Field f = field(from.getClass(), held);
        try {
            Object of = f == null ? null : f.get(from);
            if (of == null) return;
            for (Field k : of.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(k.getModifiers()) || k.getType() != ModelPart.class) continue;
                k.setAccessible(true);
                ModelPart m = (ModelPart) k.get(of);
                m.visible = false;
                gone.add(new Node(k.getName(), null, new Raw() {
                    @Override public void read(float[] s) {}

                    @Override public void write(float[] s) {}

                    @Override public void show(int how) { m.visible = how != 1; }
                }, null, null));
            }
        } catch (ReflectiveOperationException x) { throw new IllegalStateException(x); }
    }

    /** Nothing drawn but this and what hangs on it, the middle of its boxes (or {@code to}'s far end and its own joint) brought to where the mob stands: a piece of somebody, by itself. */
    public void only(String of, @Nullable String to) {
        Node a = node(of), b = to == null ? null : node(to);
        if (a == null) return;
        for (Node n : nodes) if (!n.under(a)) { n.raw.show(2); gone.add(n); }
        Vector3f mid = new Vector3f(a.p);
        if (b != null) mid.lerp(tip(b), 0.5F);
        else if (a.lo != null) mid.add(new Vector3f(a.lo).add(a.hi).mul(0.5F).rotate(a.q));
        go(-mid.x / height, -mid.y / height, -mid.z / height);
    }

    /** Turned to this in the mob's frame, its pivot there, and what it wears with it. */
    private void set(Node n, Quaternionf q, Vector3f p) {
        for (Node t : twins.getOrDefault(n, List.of())) put(t, q, p);
        put(n, q, p);
        solve();
    }

    private void put(Node n, Quaternionf q, Vector3f p) {
        Quaternionf up = new Quaternionf(n.parent == null ? base : n.parent.q).conjugate();
        Vector3f at = new Vector3f(p).sub(n.parent == null ? floor : n.parent.p).rotate(up);
        Matrix3f m = up.mul(q).normalize().get(new Matrix3f());
        n.now[0] = at.x;
        n.now[1] = at.y;
        n.now[2] = at.z;
        turns(m, n.now);
        n.touched = true;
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

    /** Its joint brought to a place of the mob's frame (parts of its height: to its left, up, ahead), as it is turned: a thing it holds, put down. */
    public void bring(String bone, float x, float y, float z, float k) {
        Node n = node(bone);
        if (n != null && k != 0) set(n, new Quaternionf(n.q), new Vector3f(n.p).lerp(new Vector3f(x, y, z).mul(height), k));
    }

    /** The far end of a bone: the middle of the end of its own boxes, or its first child. */
    private Vector3f tip(Node n) {
        // (Block Factory's Yeti is drawn at another size than its boxes say: by its joints; its left forearm has none, so as its right one, the other way round)
        boolean joints = n.name.startsWith("CTR_");
        if (joints && n.name.equals("CTR_lowerarm_left") && node("CTR_lowerarm_right") != null) {
            Node o = node("CTR_lowerarm_right");
            Vector3f v = tip(o).sub(o.p).rotate(new Quaternionf(o.q).conjugate());
            return new Vector3f(-v.x, v.y, v.z).rotate(n.q).add(n.p);
        }
        if (n.lo != null && !joints) {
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

    /** Points a leg of boxes that are turned in their bone (the Yeti's) by where it is drawn: out to its side, up, ahead. */
    public void leg(String bone, float side, float up, float ahead) {
        Node n = node(bone);
        if (n == null || n.drawn.isEmpty()) return;
        Vector3f mid = new Vector3f();
        for (Vector3f v : n.drawn) mid.add(v);
        point(n, mid.div(n.drawn.size()).rotate(n.q).add(n.p), new Vector3f(side, up, ahead).normalize(), 1);
    }

    /** All of it up or down until the lowest of these bones, as drawn, is on the floor. */
    public void stand(String... on) {
        float low = Float.MAX_VALUE;
        for (String s : on) { Node n = node(s); if (n != null) for (Vector3f v : n.drawn) low = Math.min(low, new Vector3f(v).rotate(n.q).add(n.p).y); }
        if (low < Float.MAX_VALUE) go(0, -low / height, 0);
    }

    /** Turns a bone until the far end of another that hangs from it points there (a sword of many parts by its blade). */
    public void aimBy(String bone, String end, float out, float up, float ahead, float k) {
        Node n = node(bone), e = node(end);
        if (n != null && e != null && k != 0) point(n, tip(e), new Vector3f(out * out(bone, n), up, ahead).normalize(), k);
    }

    /** What is set on its shoulders and what it holds between its fists, as it stands now, in the model's own blocks: where the neck is, how the trunk is turned (a quaternion), the middle between the fists. Null: no such bones. */
    @Nullable
    public float[] seat(String neck, String trunk, String right, String left) {
        Node n = named(neck), b = named(trunk), r = named(right), l = named(left);
        if (n == null || b == null || r == null || l == null) return null;
        return new float[]{n.p.x, n.p.y, n.p.z, b.q.x, b.q.y, b.q.z, b.q.w, (r.p.x + l.p.x) / 2, (r.p.y + l.p.y) / 2, (r.p.z + l.p.z) / 2};
    }

    /** Its two hands as it stands now (right, left; six numbers), in the model's own blocks: for what is put in them. Null: it has none. */
    @Nullable
    public float[] hands() {
        Node r = node(node("foreR") != null ? "foreR" : "armR"), l = node(node("foreL") != null ? "foreL" : "armL");
        if (r == null || l == null) return null;
        Vector3f a = tip(r), b = tip(l);
        return new float[]{a.x, a.y, a.z, b.x, b.y, b.z};
    }

    private void point(Node n, Vector3f end, Vector3f to, float k) {
        Vector3f d = end.sub(n.p);
        if (d.lengthSquared() < 1e-8) return;
        Quaternionf r = new Quaternionf().rotationTo(d.normalize(), to);
        set(n, new Quaternionf().slerp(r, k).mul(n.q), n.p);
    }

    /** A hand (or foot) to a point of the mob's frame, the joint bent toward {@code pole}; with one bone only it points there. */
    private void reach(Node a, @Nullable Node b, Vector3f to, Vector3f pole, float k, @Nullable Node end) {
        if (b == null) { point(a, tip(a), new Vector3f(to).sub(a.p).normalize(), k); return; }
        Vector3f hand = end != null ? new Vector3f(end.p) : tip(b), at = new Vector3f(hand).lerp(to, k);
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
        point(b, end != null ? new Vector3f(end.p) : tip(b), new Vector3f(d).mul(len).add(a.p).sub(b.p).normalize(), 1);
    }

    /** A hand to a place off another bone's joint (parts of its height: out to that hand's side, up, ahead), the elbow toward (out, up, ahead). */
    public void hand(String side, String by, float out, float up, float ahead, float eo, float eu, float ea, float k) {
        Node a = node("arm" + side), at = node(by);
        if (a == null || at == null || k == 0) return;
        float s = side.equals("R") ? -1 : 1;
        reach(a, node("fore" + side), new Vector3f(out * s, up, ahead).mul(height).add(at.p), new Vector3f(eo * s, eu, ea), k, null);
    }

    /** Some of its bones turned as one about a place in the middle of it (parts of its height: up, ahead): the man of a centaur about his waist. */
    public void bust(float pitch, float yaw, float roll, float up, float ahead, String... bones) {
        Vector3f about = new Vector3f(0, up, ahead).mul(height);
        Quaternionf r = turned(pitch, yaw, roll);
        for (String b : bones) { Node n = node(b); if (n != null) set(n, new Quaternionf(r).mul(n.q), new Vector3f(n.p).sub(about).rotate(r).add(about)); }
    }

    /** The lowest corner of a bone's boxes. */
    private static float low(Node n) {
        float y = Float.MAX_VALUE;
        for (int c = 0; c < 8; c++) y = Math.min(y, corner(n, c).y);
        return y;
    }

    /** Off the floor with what a pose has put through it (a low head, a jaw): leaned back out of it, then lifted; the feet left standing. */
    public void clear() {
        for (int i = 0; i < 4; i++) {
            Vector3f worst = null;
            float down = 0.01F * height;
            for (Node n : nodes) {
                boolean leg = n.lo == null;
                for (Leg l : legs) leg |= n.under(l.up);
                if (leg) continue;
                for (int c = 0; c < 8; c++) {
                    Vector3f at = corner(n, c);
                    if (Math.min(n.low, 0) - at.y > down) { down = Math.min(n.low, 0) - at.y; worst = at; }
                }
            }
            if (worst == null) return;
            float ahead = worst.z - hips().z;
            if (i < 3 && ahead > 0.4F * height) lean(-Math.min(20, 1.1F * down / ahead * Mth.RAD_TO_DEG), 0, 0);
            else sway(0, Math.min(down, 0.6F * height) / height, 0);
        }
    }

    /** Its fists on the floor, not through it: each arm swung up ahead of it until they are. */
    public void knuckles() {
        for (String s : new String[]{"R", "L"}) {
            Node a = node("arm" + s);
            for (int i = 0; a != null && i < 30; i++) {
                float y = 0;
                for (Node n : nodes) if (n.lo != null && n.under(a)) y = Math.min(y, low(n));
                if (y > -0.02F * height) break;
                turn("arm" + s, -2, 0, 0);
            }
        }
    }

    /** Laid on the floor, or stood on it: moved up or down until the lowest of its boxes touches. */
    public void settle() {
        float y = Float.MAX_VALUE;
        for (Node n : nodes) if (n.lo != null) y = Math.min(y, low(n));
        if (y != Float.MAX_VALUE) go(0, -y / height, 0);
    }

    /** A limb let fall that way (out, ahead) from where its joint is, straight, until it lies on the floor. */
    public void drop(String limb, @Nullable String low, float out, float ahead) {
        Node a = node(limb);
        for (float u = 0.6F; a != null && u > -1.2F; u -= 0.05F) {
            aim(limb, out, u, ahead, 1);
            if (low != null) aim(low, out, u, ahead, 1);
            float y = Float.MAX_VALUE;
            for (Node n : nodes) if (n.lo != null && (n == a || n.under(a))) y = Math.min(y, low(n));
            if (y < 0.012F * height) return;
        }
    }

    /** A hand to a place of the mob's own frame (parts of its height: to its left, up, ahead), the elbow toward (out, up, ahead); {@code end}: the bone that is the hand, if the forearm is not. */
    public void reach(String side, float x, float y, float z, float eo, float eu, float ea, float k, @Nullable String end) {
        Node a = node("arm" + side);
        if (a == null || k == 0) return;
        reach(a, node("fore" + side), new Vector3f(x, y, z).mul(height), new Vector3f(eo * (side.equals("R") ? -1 : 1), eu, ea), k, end == null ? null : node(end));
    }

    /** A mouth of petals opened: each turned out from the way {@code to} lies from {@code from}, degrees. */
    public void petals(String from, String to, float deg, String... of) {
        Node a = node(from), b = node(to);
        if (a == null || b == null) return;
        Vector3f way = new Vector3f(b.p).sub(a.p).normalize(), mid = new Vector3f();
        for (String s : of) mid.add(new Vector3f(node(s).p).div(of.length));
        for (String s : of) {
            Node n = node(s);
            Vector3f out = new Vector3f(n.p).sub(mid);
            out.sub(new Vector3f(way).mul(out.dot(way))).normalize();
            set(n, new Quaternionf().rotationAxis(deg * Mth.DEG_TO_RAD, new Vector3f(way).cross(out)).mul(n.q), n.p);
        }
    }

    /** Puts its feet back where its own animation had them, knees ahead. */
    public void plant() {
        for (Leg l : legs) {
            if (l.up == lifted) continue;
            if (l.low != null && l.foot != null) reach(l.up, l.low, l.at, l.knee, 1, l.foot);
            else reach(l.up, l.low, l.at, l.knee, 1, null);
            if (l.foot != null) set(l.foot, new Quaternionf(l.flat), new Vector3f(l.foot.p));
        }
    }

    /** A leg that is up and not to be planted ("legR"), or null for none. */
    public void lift(@Nullable String leg) { lifted = leg == null ? null : node(leg); }

    @Nullable private Node lifted;

    /** The middle between its hips (or half its height up). */
    private Vector3f hips() {
        Vector3f m = new Vector3f();
        for (Leg l : legs) m.add(l.up.p);
        return legs.isEmpty() ? new Vector3f(0, height * 0.42F, 0) : m.div(legs.size());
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
        boolean leg = false, over = false;
        for (Leg l : this.legs) { leg |= l.up == n; over |= l.up.under(n); }
        if (leg) return;
        if (!over || n == node("body") || n.lo != null) { out.add(n); return; }
        for (Node c : nodes) if (c.parent == n) above(c, out);
    }

    /** All of it over its feet, moved (parts of its height: to its left, up, ahead), the feet left standing. */
    public void sway(float x, float y, float z) {
        for (Node n : nodes) if (n.parent == null) set(n, new Quaternionf(n.q), new Vector3f(x, y, z).mul(height).add(n.p));
        plant();
    }

    /** All of it, feet and all, turned about the floor under it. */
    public void tilt(float pitch, float yaw, float roll) {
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
        s.append(String.join(",", l)).append("},\"legs\":[");
        l.clear();
        for (Leg g : legs) l.add("\"" + g.up.name + ">" + (g.low == null ? "" : g.low.name) + ">" + (g.foot == null ? "" : g.foot.name) + "\"");
        s.append(String.join(",", l)).append("],\"bones\":[");
        l.clear();
        for (Node n : nodes) l.add(String.format(Locale.ROOT, "\n[\"%s\",\"%s\",[%.2f,%.2f,%.2f],%s]", n.name, n.parent == null ? "" : n.parent.name, n.p.x, n.p.y, n.p.z,
                n.lo == null ? "null" : String.format(Locale.ROOT, "[%.2f,%.2f,%.2f]", tip(n).x, tip(n).y, tip(n).z)));
        return s.append(String.join(",", l)).append("]}").toString();
    }
}
