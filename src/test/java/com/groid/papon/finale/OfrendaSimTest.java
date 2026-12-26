package com.groid.papon.finale;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.cine.client.Cam;
import com.groid.cine.client.Shot;
import com.groid.cine.client.Storyboard;
import com.groid.papon.finale.OfrendaBlocking.Mourner;
import com.groid.papon.finale.client.OfrendaCamera;
import com.groid.papon.finale.client.OfrendaCamera.Mark;
import com.groid.papon.finale.client.OfrendaCamera.Size;
import com.groid.papon.finale.client.OfrendaCamera.Take;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.groid.papon.finale.Ofrenda.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Act I of the finale, simulated without the game: the set (the truck's structure file, the lot, the altar's tiers), every actor's
 * body from the blocking, and the camera of every take, sampled every half tick from the first to the last. Fails on anything that
 * would look broken on screen (the rules are listed in {@link #rules}), writes a per-shot report, and the whole timeline for the
 * animatic (tools/finale_animatic.py): build/finale/act1_report.txt, build/finale/act1_timeline.json.
 *
 * <pre>./gradlew test --tests '*OfrendaSimTest*'</pre>
 */
class OfrendaSimTest {
    static final float DT = 0.5F;
    /** --from T --to T: check only this stretch (the half-tick checks; the timeline's other frames are kept from the last full run). */
    static float FROM = 0, TO = Float.MAX_VALUE;
    /** The screen's shape (the scene is filmed and checked at 16:9). */
    static final double ASPECT = 16.0 / 9.0;
    /** The longest a take's subject may pass behind something (ticks). */
    static final float BLINK = 6;

    static String rules() {
        return """
                camera: never inside or within 0.2 of a block, never inside the truck (hollow or not), never inside a body; every frame of [0, END) has exactly one take
                framing: every mark of a take on screen (|x|, |y| <= 0.92 of the frame), a close-up's face between -0.5 and 0.8 high
                sight: nothing solid between the camera and its first mark for over 0.3 s, the others seen 60% of the take (glass, see-through bodies excepted)
                size: a take's first mark at its framing, of the frame's height (wide: a block <= 0.35; medium: its subject 0.3-0.88; close: its subject 0.7-1.6, the face never cropped; extreme: his face, >= 1.2; insert: a block >= 0.8)
                motion: within a take the eye moves <= 0.7 a tick and turns <= 8 deg a tick
                cuts: at a cut the view turns >= 20 deg, or moves >= 2.5 blocks, or the lens changes 1.3x (no jump cuts)
                screen direction: across a cut between two takes of him, which way he faces on screen does not flip (the 180-degree rule)
                continuity: nothing on screen jumps (> 1 block a tick) except at a cut
                lines: no cut inside a line, he is in the take that carries it, lines never overlap, all over before the fade out
                blocking: no two bodies overlap, no body in a block or the altar (his rise through the photo and his seat in the van excepted)
                ticket: its fall never passes through a block, its mesh never into the altar or the frame, never turning over 25 deg a tick
                clips: every clip named exists
                joints (Act IV): no bone of a player's turns over 60 deg in a tick
                sounds: every cue's sound is registered, and whoever makes it is there""";
    }

    // ------------------------------------------------------------------ the world

    private static boolean conga(String who) {
        return who.equals("rope:orion") || who.equals("rope:girl1") || who.equals("rope:girl2") || who.equals("rope:knight1") || who.equals("rope:knight2") || who.equals("rope:lich") || who.equals("rope:ignis");
    }

    /** Act IV's who may be into each other. */
    private static final List<Set<String>> TOGETHER = List.of(Set.of("rope:bowlhead", "rope:pin", "rope:bowlder"), Set.of("rope:enforcer", "rope:helvar"), Set.of("rope:harbinger", "rope:obliterator"), Set.of("rope:enforcer", "rope:ignis"), Set.of("rope:fright", "rope:dweller", "rope:obliterator"), Set.of("rope:tremorzilla", "rope:dagonzilla"),
            Set.of("rope:wither", "rope:golem", "rope:minoshroom", "rope:enforcer"), Set.of("rope:pin", "rope:bowlder"), Set.of("rope:skyvern", "rope:sky", "rope:rider"), Set.of("rope:mimicube", "rope:scared"), Set.of("rope:ribskobold", "rope:dapper"), Set.of("rope:pin", "rope:crowd"), Set.of("rope:tremorzilla", "rope:slime"), Set.of("rope:tremorzilla", "rope:spider"), Set.of("rope:dagonzilla", "rope:bouncerW"), Set.of("rope:dagonzilla", "rope:gull"), Set.of("rope:makima", "rope:makimapillow", "rope:gerbin"));

    /** An axis-aligned box: a block, a tier of the altar. {@code clear}: glass (blocks the camera, not the view). */
    record Box(String what, double x0, double y0, double z0, double x1, double y1, double z1, boolean clear) {
        double dist(Vec3 p) {
            double dx = Math.max(Math.max(x0 - p.x, 0), p.x - x1), dy = Math.max(Math.max(y0 - p.y, 0), p.y - y1),
                    dz = Math.max(Math.max(z0 - p.z, 0), p.z - z1);
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        /** Where along a->b (0..1) the segment first enters, or -1. */
        double hit(Vec3 a, Vec3 b) { return slab(a, b, x0, y0, z0, x1, y1, z1); }
    }

    /** A body: a box turned to {@code yaw} round its feet ({@code hx} across, {@code hz} front to back, y0..y1 over its feet). */
    record Body(String who, Vec3 at, float yaw, double hx, double hz, double y0, double y1) {
        Vec3 local(Vec3 p) {
            Vec3 f = Vec3.directionFromRotation(0, yaw);
            Vec3 r = new Vec3(-f.z, 0, f.x);
            Vec3 d = p.subtract(at);
            return new Vec3(d.dot(r), d.y, d.dot(f));
        }

        boolean inside(Vec3 p, double grow) {
            Vec3 l = local(p);
            return Math.abs(l.x) < hx + grow && Math.abs(l.z) < hz + grow && l.y > y0 - grow && l.y < y1 + grow;
        }

        double hit(Vec3 a, Vec3 b) {
            Vec3 la = local(a), lb = local(b);
            return slab(la, lb, -hx, y0, -hz, hx, y1, hz);
        }

        /** The four corners on the ground plane. */
        double[][] corners(double shrink) {
            Vec3 f = Vec3.directionFromRotation(0, yaw);
            Vec3 r = new Vec3(-f.z, 0, f.x);
            double[][] c = new double[4][];
            int i = 0;
            for (int sx = -1; sx <= 1; sx += 2)
                for (int sz = -1; sz <= 1; sz += 2) {
                    Vec3 p = at.add(r.scale(sx * hx * shrink)).add(f.scale(sz * hz * shrink));
                    c[i++] = new double[]{p.x, p.z};
                }
            return new double[][]{c[0], c[1], c[3], c[2]};
        }
    }

    static double slab(Vec3 a, Vec3 b, double x0, double y0, double z0, double x1, double y1, double z1) {
        double t0 = 0, t1 = 1;
        double[] o = {a.x, a.y, a.z}, d = {b.x - a.x, b.y - a.y, b.z - a.z}, lo = {x0, y0, z0}, hi = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) {
                if (o[i] < lo[i] || o[i] > hi[i]) return -1;
                continue;
            }
            double ta = (lo[i] - o[i]) / d[i], tb = (hi[i] - o[i]) / d[i];
            if (ta > tb) { double s = ta; ta = tb; tb = s; }
            t0 = Math.max(t0, ta);
            t1 = Math.min(t1, tb);
            if (t0 > t1) return -1;
        }
        return t0;
    }

    final List<Box> blocks = new ArrayList<>();
    /** The blocks by 16 blocks of z (a box in every slice it reaches): the road set is long, a sight line short. */
    final Map<Integer, Slice> slices = new HashMap<>();

    /** A slice's boxes, in the set's order, and which of them reach each CELL x CELL square of the ground. */
    static final class Slice {
        static final int CELL = 4;
        final List<Box> boxes = new ArrayList<>();
        final Map<Long, java.util.BitSet> cells = new HashMap<>();

        static int cell(double v) { return (int) Math.floor(v / CELL); }

        static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }

        void add(Box b) {
            for (int x = cell(b.x0()); x <= cell(b.x1()); x++) for (int z = cell(b.z0()); z <= cell(b.z1()); z++) cells.computeIfAbsent(key(x, z), k -> new java.util.BitSet()).set(boxes.size());
            boxes.add(b);
        }

        void near(double x0, double z0, double x1, double z1, List<Box> into) {
            java.util.BitSet got = null;
            boolean own = false;
            for (int x = cell(x0); x <= cell(x1); x++) for (int z = cell(z0); z <= cell(z1); z++) {
                java.util.BitSet c = cells.get(key(x, z));
                if (c == null) continue;
                if (got == null) { got = c; continue; }
                if (!own) { got = (java.util.BitSet) got.clone(); own = true; }
                got.or(c);
            }
            if (got != null) for (int i = got.nextSetBit(0); i >= 0; i = got.nextSetBit(i + 1)) into.add(boxes.get(i));
        }
    }

    void slice() {
        slices.clear();
        for (Box b : blocks)
            for (int i = (int) Math.floor(b.z0() / 16); i <= (int) Math.floor(b.z1() / 16); i++) slices.computeIfAbsent(i, k -> new Slice()).add(b);
    }

    /** The blocks that may be between two points (or within a block of one). */
    List<Box> near(Vec3 a, Vec3 b) { return near(a, b, 1); }

    /** The blocks of the slices a sight line passes that come within {@code pad} of the ground under it: a slice after the other, each in the set's order. */
    List<Box> near(Vec3 a, Vec3 b, double pad) {
        int i0 = (int) Math.floor((Math.min(a.z, b.z) - 1) / 16), i1 = (int) Math.floor((Math.max(a.z, b.z) + 1) / 16);
        List<Box> l = new ArrayList<>();
        for (int i = i0; i <= i1; i++) {
            Slice s = slices.get(i);
            if (s != null) s.near(Math.min(a.x, b.x) - pad, Math.min(a.z, b.z) - pad, Math.max(a.x, b.x) + pad, Math.max(a.z, b.z) + pad, l);
        }
        return l;
    }
    final List<Box> altar = new ArrayList<>();
    final JsonArray setJson = new JsonArray();

    private static final Set<String> PASSABLE = Set.of("air", "light", "grass", "fern", "dandelion", "lantern", "iron_bars", "muertos_marigold", "torchflower", "orange_tulip",
            "cave_air", "torch", "dark_oak_wall_sign", "oak_wall_sign", "oak_sign");

    void block(int x, int y, int z, String name, Map<String, String> props) {
        String n = name.substring(name.indexOf(':') + 1);
        JsonArray b = new JsonArray();
        b.add(x);
        b.add(y);
        b.add(z);
        b.add(name + (props.isEmpty() ? "" : props.toString()));
        setJson.add(b);
        if (PASSABLE.contains(n) || n.endsWith("_sign")) return;
        double y0 = 0, y1 = 1, x0 = 0, x1 = 1, z0 = 0, z1 = 1;
        if (n.endsWith("_slab")) {
            if ("top".equals(props.get("type"))) y0 = 0.5;
            else if (!"double".equals(props.get("type"))) y1 = 0.5;
        } else if (n.endsWith("_carpet")) y1 = 1 / 16.0;
        else if (n.equals("campfire")) y1 = 7 / 16.0;
        else if (n.endsWith("_fence")) { x0 = z0 = 6 / 16.0; x1 = z1 = 10 / 16.0; y1 = 1.5; }
        else if (n.endsWith("_trapdoor") && "true".equals(props.get("open"))) {
            switch (props.getOrDefault("facing", "north")) {
                case "north" -> z0 = 13 / 16.0;
                case "south" -> z1 = 3 / 16.0;
                case "west" -> x0 = 13 / 16.0;
                default -> x1 = 3 / 16.0;
            }
        }
        boolean glass = n.contains("glass");
        blocks.add(new Box(n, x + x0, y + y0, z + z0, x + x1, y + y1, z + z1, glass));
    }

    Box hull;

    void buildSet() throws Exception {
        // the lot and the road: solid to y 64 (FinaleSet.build)
        blocks.add(new Box("ground", -48, 0, -44, 65, 64, 89, false));
        // Act II's road set (FinaleSet.roadPieces: the fields, the hill to the half block, trees, the venue)
        for (FinaleSet.Piece p : FinaleSet.roadPieces()) {
            String n = p.block().substring(p.block().indexOf(':') + 1);
            if (n.indexOf('[') >= 0) n = n.substring(0, n.indexOf('['));
            boolean ground = n.equals("dirt") || n.equals("grass_block") || n.equals("dirt_path") || n.equals("polished_andesite") || n.endsWith("_slab") && n.startsWith("polished_andesite")
                    || n.equals("smooth_stone") || n.equals("dark_oak_planks") && p.y1() < FinaleSet.TOP;
            double top = n.endsWith("_slab") ? p.y1() + 0.5 : n.endsWith("_carpet") ? p.y1() + 1 / 16.0 : n.equals("campfire") ? p.y1() + 7 / 16.0 : p.y1() + 1;
            // glass (the bar's window) and a chandelier's chain: they stop the camera, not the view
            boolean clear = n.contains("glass") || n.equals("chain");
            blocks.add(new Box(ground ? "ground" : n, p.x0(), p.y0() - (ground ? 60 : 0), p.z0(), p.x1() + 1, top, p.z1() + 1, clear));
        }
        // the truck, from its structure file, at FinaleSet.TRUCK
        CompoundTag nbt;
        try (InputStream in = getClass().getResourceAsStream("/data/papon/structures/taco_truck.nbt")) {
            assertTrue(in != null, "taco_truck.nbt is on the classpath");
            nbt = NbtIo.readCompressed(in);
        }
        ListTag palette = nbt.getList("palette", Tag.TAG_COMPOUND);
        ListTag list = nbt.getList("blocks", Tag.TAG_COMPOUND);
        Map<Long, Boolean> shutters = new HashMap<>();
        // the truck's hull: its body (every template row but the awning's), solid to the camera though it is hollow
        int maxZ = 0;
        for (int i = 0; i < list.size(); i++) maxZ = Math.max(maxZ, list.getCompound(i).getList("pos", Tag.TAG_INT).getInt(2));
        double[] hb = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
        for (int x = 2; x <= 6; x++) for (int y = 2; y <= 3; y++) shutters.put(key(FinaleSet.TRUCK.getX() + x, FinaleSet.TRUCK.getY() + y, FinaleSet.TRUCK.getZ() + 6), true);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag b = list.getCompound(i);
            ListTag pos = b.getList("pos", Tag.TAG_INT);
            int x = FinaleSet.TRUCK.getX() + pos.getInt(0), y = FinaleSet.TRUCK.getY() + pos.getInt(1), z = FinaleSet.TRUCK.getZ() + pos.getInt(2);
            if (pos.getInt(2) < maxZ) {
                hb[0] = Math.min(hb[0], x); hb[1] = Math.min(hb[1], y); hb[2] = Math.min(hb[2], z);
                hb[3] = Math.max(hb[3], x + 1); hb[4] = Math.max(hb[4], y + 1); hb[5] = Math.max(hb[5], z + 1);
            }
            if (shutters.containsKey(key(x, y, z))) continue;
            CompoundTag st = palette.getCompound(b.getInt("state"));
            Map<String, String> props = new LinkedHashMap<>();
            CompoundTag p = st.getCompound("Properties");
            for (String k : p.getAllKeys()) props.put(k, p.getString(k));
            block(x, y, z, st.getString("Name"), props);
        }
        hull = new Box("the truck", hb[0], hb[1], hb[2], hb[3], hb[4], hb[5], false);
        // closed for the night: the shutters down over the window
        for (Long k : shutters.keySet()) {
            int x = (int) (k >> 40), y = (int) ((k >> 20) & 0xFFFFF) - 1000, z = (int) (k & 0xFFFFF) - 1000;
            block(x, y, z, "minecraft:iron_trapdoor", Map.of("facing", "north", "open", "true"));
        }
        // the fence posts the papel picado runs to
        for (int[] p : FinaleSet.POSTS) for (int y = 64; y <= 67; y++) block(p[0], y, p[1], "minecraft:spruce_fence", Map.of());
        // the altar (tools/finale_props/altar/src/model.py: TIERS, the arch's posts and its half circle), and the photo on it
        int[][] tiers = {{24, 6, 18}, {18, 12, 12}, {11, 18, 6}};
        for (int[] t : tiers) altar.add(px("altar", -t[0], 0, 0, t[0], t[1], t[2]));
        for (int side = -1; side <= 1; side += 2) altar.add(px("altar", side * 22 - 1.5, 0, 1, side * 22 + 1.5, 30, 4));
        for (int k = 0; k < 8; k++) {
            double a0 = Math.PI * k / 8, a1 = Math.PI * (k + 1) / 8;
            double xa = 22 * Math.cos(a0), ya = 30 + 22 * Math.sin(a0), xb = 22 * Math.cos(a1), yb = 30 + 22 * Math.sin(a1);
            altar.add(px("altar", Math.min(xa, xb) - 1.5, Math.min(ya, yb) - 1.5, 1, Math.max(xa, xb) + 1.5, Math.max(ya, yb) + 1.5, 4));
        }
        Vec3 ph = FinaleSet.PHOTO;
        altar.add(new Box("photo", ph.x - 10 / 16.0, ph.y, ph.z - 5 / 16.0, ph.x + 10 / 16.0, ph.y + 16.4 / 16, ph.z + 1 / 16.0, false));
        slice();
    }

    static long key(int x, int y, int z) { return ((long) x << 40) | ((long) (y + 1000) << 20) | (z + 1000); }

    static Box px(String what, double x0, double y0, double z0, double x1, double y1, double z1) {
        Vec3 a = FinaleSet.ALTAR;
        return new Box(what, a.x + x0 / 16, a.y + y0 / 16, a.z + z0 / 16, a.x + x1 / 16, a.y + y1 / 16, a.z + z1 / 16, false);
    }

    // ------------------------------------------------------------------ the bodies at a time

    List<Body> bodies(float t) {
        List<Body> out = new ArrayList<>();
        OfrendaBlocking.Pose g = OfrendaBlocking.ghost(t);
        if (g.shown()) {
            double s = OfrendaBlocking.GHOST_SCALE;
            // pushing out of the photo (g_stuck)
            double grow = t < RISE + 12 ? 0.3 + 0.7 * Math.max(0, (t - RISE) / 12.0) : 1;
            // his body (the rig's 'body' cube, 4 px up on his short legs, which are left out)
            out.add(new Body("ghost", g.at(), g.yaw(), 8.4 / 16 * s * grow, 8.4 / 16 * s * grow, 4.0 / 16 * s, OfrendaBlocking.GHOST_TOP * grow));
            // his wings (papon_ascended: x +-2.03, y 0..2.31, z -0.46..0.75 at 1x): folded down his back most of the scene (no wider than
            // his body), spread for the ta-da, the bow and the scream (OfrendaBlocking.wings, the g_* clips); folded small in the van
            if (!OfrendaBlocking.inVan(t)) {
                double w = OfrendaBlocking.wings(t);
                out.add(new Body("ghost:wings", g.local(-0.45 * s * grow, 0, 0), g.yaw(), Mth.lerp(w, 0.5, 2.03) * s * grow, 0.9 * s * grow, 0.3 * grow, 2.31 * s * grow));
            }
        }
        for (Mourner m : Mourner.values()) {
            OfrendaBlocking.Pose p = OfrendaBlocking.mourner(m, t);
            if (!p.shown()) continue;
            double s = m.size / 100.0, d = OfrendaBlocking.down(m, t);
            // standing, or going over onto its back (d 1: flat where it fell)
            double len = m.height() / 2, top = (m.hat > 0 ? 30.0 : 24.0) / 16 * s;
            out.add(new Body("mourner:" + m.name(), p.local(-len * d, 0, 0), p.yaw(), 10.0 / 16 * s, Mth.lerp(d, 8.0 / 16 * s, len), 0,
                    Mth.lerp(d, top, 9.0 / 16 * s)));
        }
        OfrendaBlocking.Van v = OfrendaBlocking.van(t);
        if (v.form() > 0) out.add(new Body("van", v.at(), v.yaw(), 1.08 * v.form() * v.scale(), 2.78 * v.form() * v.scale(), 0, 2.1 * v.form() * v.scale()));
        // Act II (Road): the pig (over on its side as it keels), its ghost, the chicken jockey, La Mano and its forearm
        Road.Critter pig = Road.pig(t);
        if (pig.shown()) out.add(pig.roll() < 45 ? new Body("pig", pig.at(), pig.yaw(), 0.32, 0.6, 0, 0.9) : new Body("pig", pig.at(), pig.yaw(), 0.45, 0.6, 0, 0.62));
        Road.Critter pg = Road.pigGhost(t);
        if (pg.shown()) out.add(new Body("pigGhost", pg.at(), pg.yaw(), 0.29, 0.54, 0, 0.81));
        // Act III (Rope): the line's cast, the Skyline
        for (Rope.Who w : Rope.CAST) {
            Rope.Act a = w.act(t);
            // (Tremorzilla six times over outside the window: an eye, not a body)
            if (!a.shown() || t >= ROOM && a.size() > 3) continue;
            double k = w.scale() * a.size();
            // the body where the game draws it (MobSizes: a model's middle is not always over its feet)
            double[] off = Room.drawn(w) ? MobSizes.offset(w.id(), a.yaw(), k) : new double[]{0, 0};
            // (the Skyvern is eleven blocks long and bends: its body comes after its head along the way it flew, so its front, at every moment, is all of it)
            if (w.name().equals("skyvern")) { out.add(new Body("rope:skyvern", a.at(), a.yaw(), 0.8, 1.0, 0, 1.6)); continue; }
            // flat out on the floor
            if (!w.name().equals("arm") /* (turns over and over about its own middle) */ && Math.abs(a.pitch()) > 60) {
                out.add(new Body("rope:" + w.name(), a.at().add(Vec3.directionFromRotation(0, a.yaw()).scale(Math.signum(a.pitch()) * w.h() * k / 2)), a.yaw(), w.hx() * k, w.h() * k / 2, 0, 0.8));
                continue;
            }
            // (Maledictus is drawn seven blocks wide by his wings, of soul fire: as a ghost's, anybody may stand in them and be seen through them)
            if (w.name().equals("maledictus")) { out.add(new Body("rope:maledictus", a.at(), a.yaw(), 0.6, 0.6, 0, w.h() * k)); continue; }
            out.add(new Body("rope:" + w.name(), a.at().add(off[0], 0, off[1]), a.yaw(), w.hx() * k, w.hz() * k, 0, w.h() * k));
        }
        // Act IV: the four, their drums, (finale/Band)
        if (t >= DIM) {
            for (Band.P p : Band.P.values()) if (Band.shown(p, t) && Band.feet(p, t).y > (p == Band.P.MEX ? Band.KIT.y - 0.01 : FinaleSet.TOP + 1.9)) out.add(new Body("band:" + p.name(), Band.feet(p, t), Band.yaw(p, t), 0.34, 0.3, 0, Band.HEIGHT));
            if (t >= IN_MEX) out.add(new Body("drums", Band.KIT.add(0, 0, -0.65), 180F, 1.15, 0.5, 0, 0.95));
        }
        if (t >= COAST) out.add(new Body("skyline", Rope.SKYLINE, 0F, 1.08, 2.78, 0, 1.4));
        Road.Hand h = Road.hand(t);
        if (h.shown()) {
            out.add(new Body("hand", h.wrist().add(Vec3.directionFromRotation(0, h.yaw()).scale(3.8)).add(0, -0.7, 0), h.yaw(), 2.2, 3.8, 0, 1.5));
            for (int i = 1; i <= 4; i++) {
                Vec3 a = h.root().lerp(h.wrist(), (i - 0.5) / 4.5);
                out.add(new Body("hand:arm" + i, a.add(0, -0.7, 0), h.yaw(), 0.7, 0.9, 0, 1.4));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ the camera's frame

    record Frame(Vec3 eye, Vec3 f, Vec3 r, Vec3 u, double tanV, double tanH) {
        /** Whether any of a ball there could be in the picture. */
        boolean sees(Vec3 p, double rad) {
            Vec3 d = p.subtract(eye);
            double z = d.dot(f);
            if (z < -rad) return false;
            return Math.abs(d.dot(r)) < Math.max(0, z) * tanH + rad * 1.6 && Math.abs(d.dot(u)) < Math.max(0, z) * tanV + rad * 1.6;
        }

        static Frame of(Shot s) {
            Vec3 f = s.lookAt().subtract(s.eye()).normalize();
            Vec3 r = f.cross(new Vec3(0, 1, 0));
            if (r.lengthSqr() < 1e-8) r = new Vec3(1, 0, 0);
            r = r.normalize();
            Vec3 u = r.cross(f).normalize();
            double roll = Math.toRadians(s.roll());
            Vec3 r2 = r.scale(Math.cos(roll)).add(u.scale(Math.sin(roll))), u2 = u.scale(Math.cos(roll)).subtract(r.scale(Math.sin(roll)));
            double tv = Math.tan(Math.toRadians(s.fov()) / 2);
            return new Frame(s.eye(), f, r2, u2, tv, tv * ASPECT);
        }

        /** Screen position (-1..1 both ways, y up), or null behind the camera. */
        double[] project(Vec3 p) {
            Vec3 d = p.subtract(eye);
            double z = d.dot(f);
            if (z < 0.05) return null;
            return new double[]{d.dot(r) / (z * tanH), d.dot(u) / (z * tanV), z};
        }

        /** How much of the frame's height one block fills at distance {@code z}. */
        double blockFill(double z) { return 1 / (2 * z * tanV); }
    }

    // ------------------------------------------------------------------ the run

    final List<String> fails = new ArrayList<>(), warns = new ArrayList<>();
    final Map<String, Integer> failCount = new LinkedHashMap<>();
    /** Failures with a time, folded into spans: (rule + what) -> first, last, count. */
    final Map<String, float[]> spans = new LinkedHashMap<>();

    void fail(String rule, String msg) {
        failCount.merge(rule, 1, Integer::sum);
        // "t123.5 take: what" -> one line per take and what, with the span of time it is wrong for
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^t(\\d+(?:\\.\\d+)?):? (.*)$").matcher(msg);
        if (m.matches()) {
            float t = Float.parseFloat(m.group(1));
            String what = m.group(2).replaceAll("-?\\d+\\.\\d+", "#");
            float[] sp = spans.computeIfAbsent("[" + rule + "] " + what, k -> new float[]{t, t, 0});
            sp[1] = t;
            sp[2]++;
            return;
        }
        fails.add("[" + rule + "] " + msg);
    }

    void foldSpans() {
        for (Map.Entry<String, float[]> e : spans.entrySet()) {
            float[] sp = e.getValue();
            fails.add(String.format(Locale.ROOT, "%s  (t%.1f-%.1f, %d samples)", e.getKey(), sp[0], sp[1], (int) sp[2]));
        }
        spans.clear();
    }

    static String tk(float t) { return String.format(Locale.ROOT, "t%.1f", t); }

    /** tools/finale_sim.sh: Act I's checks (and with --self the self-test) without Gradle; exit 1 on a broken rule. */
    public static void main(String[] args) throws Exception {
        OfrendaSimTest sim = new OfrendaSimTest();
        sim.buildSet();
        java.util.List<String> argl = java.util.Arrays.asList(args);
        if (argl.contains("--from")) FROM = Float.parseFloat(argl.get(argl.indexOf("--from") + 1));
        if (argl.contains("--to")) TO = Float.parseFloat(argl.get(argl.indexOf("--to") + 1));
        if (argl.contains("--take")) {
            String name = argl.get(argl.indexOf("--take") + 1);
            for (Take k : OfrendaCamera.takes()) if (k.name().equals(name)) { FROM = k.from(); TO = k.to(); }
        }
        long t0 = System.nanoTime();
        boolean ok = true;
        // --only check|frames|poses|critic|self: one part of a run (tools/finale_sim.sh runs them side by side: they share nothing)
        String only = argl.contains("--only") ? argl.get(argl.indexOf("--only") + 1) : "";
        if (only.isEmpty() || only.equals("frames")) sim.frames(OfrendaCamera.takes());
        if (only.isEmpty() || only.equals("check")) try {
            sim.check(OfrendaCamera.takes(), true);
        } catch (AssertionError e) {
            ok = false;
        }
        // the actors posed by GeckoLib itself, for the animatic (always the whole film: a clip changed in a stretch is drawn as it is now)
        if ((only.isEmpty() || only.equals("poses")) && !argl.contains("--no-poses")) {
            long p0 = System.nanoTime();
            List<String> stuck = FinalePoses.write(Path.of(System.getProperty("papon.sim.out", "build/finale")), "act1", OfrendaCamera.takes(), 0, END, DT);
            System.out.printf(Locale.ROOT, "posed by GeckoLib in %.1f s%s%n", (System.nanoTime() - p0) / 1e9, stuck.isEmpty() ? "" : ", controllers stopped (restarted): " + stuck);
        }
        // the engine's critic (../CinematicEngine/docs/DIRECTING.md) on the same film: build/finale/critic_report.txt, critic_critic.json
        if ((only.isEmpty() || only.equals("critic")) && !argl.contains("--no-critic")) {
            com.groid.cine.sim.Simulator.Result r = new com.groid.cine.sim.Simulator(new FinaleScene(sim)).step(DT).between(Math.max(0, FROM), Math.min(END, TO)).noFrames()
                    .out(Path.of(System.getProperty("papon.sim.out", "build/finale")), "critic").run();
            System.out.printf(Locale.ROOT, "critic: %s, %d failures, %d warnings (build/finale/critic_report.txt), %.1f s%n", r.passes() ? "PASS" : "FAIL",
                    r.critic().of(com.groid.cine.sim.Critic.Severity.FAIL).size(), r.critic().of(com.groid.cine.sim.Critic.Severity.WARN).size(), r.seconds());
        }
        if (only.equals("self") || only.isEmpty() && argl.contains("--self")) {
            try {
                new OfrendaSimTest().catchesBrokenTakes();
                System.out.println("self-test: every rule caught its broken take");
            } catch (AssertionError e) {
                System.out.println("self-test FAILED: " + e.getMessage());
                ok = false;
            }
        }
        System.out.printf(Locale.ROOT, "simulated in %.1f s%n", (System.nanoTime() - t0) / 1e9);
        System.exit(ok ? 0 : 1);
    }

    @Test
    void act1() throws Exception {
        buildSet();
        frames(OfrendaCamera.takes());
        check(OfrendaCamera.takes(), true);
    }

    /**
     * The simulator's own test: each rule must catch a take broken on purpose (a camera inside the truck, a subject out of frame or
     * behind a post, a jump cut, a crossed line, a cut inside a line), or a passing Act I would prove nothing.
     */
    @Test
    void catchesBrokenTakes() throws Exception {
        buildSet();
        List<Take> good = OfrendaCamera.takes();
        Map<String, Take> by = new LinkedHashMap<>();
        for (Take k : good) by.put(k.name(), k);
        Take scream = by.get("scream");
        Map<String, List<Take>> broken = new LinkedHashMap<>();
        broken.put("camera", replace(good, with(by.get("applause"), (c, k, t) -> Cam.look(new Vec3(4.5, 65.5, 3.5), OfrendaBlocking.face(t), 40F))));
        broken.put("framing", replace(good, with(scream, (c, k, t) -> Cam.look(OfrendaBlocking.face(t).add(0, 0, 2.5), OfrendaBlocking.face(t).add(0, 0, 6), 40F))));
        broken.put("cuts", replace(good, with(by.get("scatter"), (c, k, t) -> scream.at(scream.to() - 0.01F))));
        broken.put("screen direction", replace(replace(good, with(by.get("applause"), (c, k, t) -> Cam.look(OfrendaBlocking.face(t).add(3.0, 0.1, 0.8), OfrendaBlocking.face(t), 40F))),
                with(by.get("bow"), (c, k, t) -> Cam.look(OfrendaBlocking.face(t).add(-3.0, 0.1, 0.8), OfrendaBlocking.face(t), 40F))));
        broken.put("sight", replace(good, with(by.get("autographs"), (c, k, t) -> {
            Vec3 post = new Vec3(0.5, 65.6, 13.5), face = OfrendaBlocking.face(t);
            return Cam.look(post.add(post.subtract(face).normalize().scale(0.8)), face, 40F);
        })));
        List<Take> late = new ArrayList<>(good);
        int i = late.indexOf(by.get("ticket"));
        Take read = late.get(i), next = late.get(i + 1);
        int inside = WITHOUT + 10;
        late.set(i, new Take(read.from(), inside, read.name(), read.size(), read.fn(), read.marks(), read.seeThrough()));
        late.set(i + 1, new Take(inside, next.to(), next.name(), next.size(), next.fn(), next.marks(), next.seeThrough()));
        broken.put("lines", late);
        List<String> missed = new ArrayList<>();
        // they are all Act I's: the rest of the film (most of it) has nothing to catch
        float to = TO;
        TO = Math.min(TO, ROAD);
        try {
            for (Map.Entry<String, List<Take>> e : broken.entrySet()) {
                Map<String, Integer> caught = check(e.getValue(), false);
                System.out.println("broken on purpose for [" + e.getKey() + "]: caught " + caught);
                if (!caught.containsKey(e.getKey())) missed.add(e.getKey());
            }
        } finally { TO = to; }
        assertTrue(missed.isEmpty(), "the simulator missed takes broken on purpose for: " + missed);
    }

    static Take with(Take k, Storyboard.ShotFn fn) { return new Take(k.from(), k.to(), k.name(), k.size(), fn, k.marks(), k.seeThrough()); }

    static List<Take> replace(List<Take> takes, Take k) {
        List<Take> l = new ArrayList<>();
        for (Take t : takes) l.add(t.name().equals(k.name()) ? k : t);
        return l;
    }

    /** Runs every rule over the takes; with {@code out} writes the report and fails on any broken rule. */
    Map<String, Integer> check(List<Take> takes, boolean out) throws Exception {
        fails.clear();
        warns.clear();
        failCount.clear();
        spans.clear();
        lastTicket = null;
        Map<String, Double> clipLen = clipLengths();
        StringBuilder report = new StringBuilder();
        report.append("The finale, Acts I-III (the ofrenda, the road, the line): ").append(END).append(" ticks = ").append(String.format(Locale.ROOT, "%.1f s", END / 20.0)).append("\n\n");

        // ---- coverage
        for (int i = 0; i < takes.size(); i++) {
            Take a = takes.get(i);
            if (a.to() <= a.from()) fail("coverage", a.name() + " is empty");
            if (i == 0 && a.from() != 0) fail("coverage", "nothing films [0, " + a.from() + ")");
            if (i == 0) {
                // the toast: the two glasses really meet, and on the hit
                Vec3 g = Room.glass(CLINK), o = Room.ignisGlass(CLINK);
                if (g.distanceTo(o) > 0.42) fail("prop", String.format("the clink: the glasses are %.2f apart (his %s, Ignis's %s)", g.distanceTo(o), v(g), v(o)));
            }
            if (i > 0 && takes.get(i - 1).to() != a.from()) fail("coverage", "gap or overlap between " + takes.get(i - 1).name() + " and " + a.name());
        }
        if (takes.get(takes.size() - 1).to() < END) fail("coverage", "nothing films the end up to " + END);

        // ---- lines
        List<Line> lines = LINES;
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            int end = l.at() + l.ticks();
            if (i > 0) {
                Line p = lines.get(i - 1);
                if (l.at() < p.at() + p.ticks() + 4) fail("lines", l.id() + " starts over " + p.id());
            }
            if (end > FADE_OUT) fail("lines", l.id() + " runs into the fade out");
            // over the hall's loudspeakers: the introductions are cut between him and who they are about
            boolean speakers = l.id().startsWith("finale_ann_");
            // his two entrances are said across the action: he comes out of the frame, and through the doors, on the words themselves
            if (Set.of("finale_entrance", "finale_greet1", "finale_nono").contains(l.id())) continue;
            for (Take t : takes) {
                if (speakers && t.marks().apply((float) l.at()).stream().noneMatch(m -> m.who().equals("ghost"))) continue;
                if (!speakers && t.from() > l.at() && t.from() < end) fail("lines", "cut to " + t.name() + " at " + t.from() + " inside " + l.id() + " [" + l.at() + "-" + end + "]");
                if (t.from() <= l.at() && t.to() > l.at() && t.marks().apply((float) l.at()).stream().noneMatch(m -> m.who().equals("ghost")))
                    fail("lines", l.id() + " is said over " + t.name() + ", which does not show him");
            }
        }

        // the others' lines (Act III: the Creeper, the trumpeter): never over his, never cut, and on screen
        for (Said l : SAID) {
            int end = l.at() + l.ticks();
            if (end > FADE_OUT) fail("lines", l.id() + " runs into the fade out");
            for (Line p : lines) if (l.at() < p.at() + p.ticks() + 4 && p.at() < end + 4) fail("lines", l.id() + " and " + p.id() + " are said over each other");
            for (Take tk : takes) {
                if (tk.from() > l.at() && tk.from() < end) fail("lines", "cut to " + tk.name() + " at " + tk.from() + " inside " + l.id() + " [" + l.at() + "-" + end + "]");
                if (tk.from() <= l.at() && tk.to() > l.at() && tk.marks().apply((float) l.at()).stream().noneMatch(m -> m.who().equals("rope:" + l.who())))
                    fail("lines", l.id() + " is said over " + tk.name() + ", which does not show the " + l.who());
            }
        }

        ending(takes);

        Set<String> missing = new HashSet<>();
        // ---- clips
        for (float t = 0; t < END; t += 1) {
            String c = OfrendaBlocking.ghost(t).clip();
            if (c != null && !clipLen.containsKey(c) && missing.add(c)) fail("clips", "missing animation " + c);
            for (Mourner m : Mourner.values()) {
                String mc = OfrendaBlocking.mourner(m, t).clip();
                if (mc != null && !clipLen.containsKey(mc) && missing.add(mc)) fail("clips", "missing animation " + mc);
            }
        }
        clipWarnings(clipLen);
        // ---- sounds: every papon: cue is a registered sound, every cue's source is someone on the set
        try (InputStream in = getClass().getResourceAsStream("/assets/papon/sounds.json")) {
            JsonObject snd = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Bed b : BEDS) if (b.sound().startsWith("papon:") && !snd.has(b.sound().substring(6))) fail("sounds", "no sound " + b.sound() + " (a bed)");
            for (Cue q : CUES) {
                if (q.sound().startsWith("papon:") && !snd.has(q.sound().substring(6))) fail("sounds", "no sound " + q.sound() + " at " + q.at());
                if (q.who().startsWith("rope:")) {
                    if (!shown(q.who(), q.at())) fail("sounds", q.sound() + " from " + q.who() + " at " + q.at() + ", which is not there");
                } else if (Set.of("pig", "pigGhost", "hand", "porkchop").contains(q.who())) {
                    if (!shown(q.who(), q.at())) fail("sounds", q.sound() + " from the " + q.who() + " at " + q.at() + ", which is not there");
                } else if (!Set.of("altar", "ghost", "van", "field", "radio", "venue", "doors", "inside", "bandonly", "stage", "window").contains(q.who()) && !q.who().startsWith("wisp:") && !q.who().startsWith("player:")) {
                    Mourner m = Mourner.valueOf(q.who());
                    if (!OfrendaBlocking.mourner(m, q.at()).shown()) fail("sounds", q.sound() + " from " + m + " at " + q.at() + ", who has gone");
                }
            }
        }

        // ---- every half tick
        Map<String, int[]> partial = new LinkedHashMap<>();
        Map<String, Vec3> lastAt = new HashMap<>();
        Set<String> seenLast = new HashSet<>();
        Map<String, String> hiddenBy = new HashMap<>();
        Shot prev = null;
        Take prevTake = null;
        Map<String, double[]> stats = new LinkedHashMap<>();
        for (float t = Math.max(0, Math.round(FROM / DT) * DT); t < Math.min(END, TO); t += DT) {
            // the show at whole ticks (five minutes of a full house)
            if (t >= ROOM && t != Math.floor(t)) continue;
            float DT = t > ROOM ? 1F : OfrendaSimTest.DT;
            Take take = null;
            for (Take k : takes) if (t >= k.from() && t < k.to()) take = k;
            if (take == null) continue;
            Shot s = take.at(t);
            // whoever is in it is where the picture has them, once it is taken
            float h = held(t);
            Frame fr = Frame.of(s);
            boolean cut = prevTake != take;
            List<Body> bodies = bodies(h);
            double[] st = stats.computeIfAbsent(take.name(), k -> new double[]{1e9, -1e9, 0, 0, 1e9});

            // the camera's place
            for (Box b : near(s.eye(), s.eye())) if (b.dist(s.eye()) < 0.2) fail("camera", tk(t) + " " + take.name() + ": eye " + v(s.eye()) + " in/near " + b.what());
            for (Box b : altar) if (b.dist(s.eye()) < 0.15) fail("camera", tk(t) + " " + take.name() + ": eye inside the " + b.what());
            if (hull.dist(s.eye()) == 0) fail("camera", tk(t) + " " + take.name() + ": eye inside the truck");
            for (Body b : bodies) if (b.inside(s.eye(), 0.15) && !(b.who().equals("van") && take.seeThrough().contains("van")))
                fail("camera", tk(t) + " " + take.name() + ": eye inside " + b.who());
            double pitch = Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, fr.f().y))));
            if (Math.abs(pitch) > 88) fail("camera", tk(t) + " " + take.name() + ": looking straight up or down (the view spins)");

            // what it must show, between the black bars
            Frame inside = Frame.of(OfrendaCamera.composed(s));
            List<Mark> marks = take.marks().apply(h);
            boolean first = true;
            for (Mark m : marks) {
                if (!shown(m.who(), h)) continue;
                double[] p = inside.project(m.at());
                if (p == null || Math.abs(p[0]) > 0.92 || Math.abs(p[1]) > 0.92) {
                    fail("framing", tk(t) + " " + take.name() + ": " + m.who() + " off screen " + (p == null ? "(behind)" : String.format(Locale.ROOT, "(%.2f, %.2f)", p[0], p[1])));
                } else if (take.size() == Size.EXTREME && Math.abs(p[1]) > 0.7) {
                    fail("framing", tk(t) + " " + take.name() + ": his eyes at the edge");
                } else if (take.size() == Size.CLOSE && m.who().equals("ghost") && (p[1] > 0.8 || p[1] < -0.5)) {
                    fail("framing", tk(t) + " " + take.name() + String.format(Locale.ROOT, ": his eyes at %.2f of the height (close-ups keep them between -0.5 and 0.8)", p[1]));
                }
                String hidden = blocker(s.eye(), m, bodies, take.seeThrough(), h);
                // the take's first mark is never hidden for longer than a blink (passing behind a post); the others (a crowd) may be, for
                // under 40% of the take
                int[] run = partial.computeIfAbsent("run|" + take.name() + "|" + m.who(), k -> new int[2]);
                run[0] = hidden != null ? run[0] + 1 : 0;
                if (hidden != null && first && run[0] > BLINK / DT) fail("sight", tk(t) + " " + take.name() + ": " + m.who() + " hidden by " + hidden);
                int[] seen = partial.computeIfAbsent(take.name() + "|" + m.who(), k -> new int[2]);
                seen[0]++;
                if (hidden != null) { seen[1]++; hiddenBy.put(take.name() + "|" + m.who(), hidden); }
                if (first && p != null) {
                    // medium and close shots are sized by their subject (his 1.3x body is two blocks of potato), the rest by a block
                    double fill = inside.blockFill(p[2]) * (take.size() == Size.FULL || take.size() == Size.MEDIUM || take.size() == Size.CLOSE || take.size() == Size.EXTREME ? height(m.who()) : 1);
                    st[0] = Math.min(st[0], fill);
                    st[1] = Math.max(st[1], fill);
                    st[2] += fill;
                    st[3]++;
                    first = false;
                }
                if (p != null) st[4] = Math.min(st[4], 0.92 - Math.max(Math.abs(p[0]), Math.abs(p[1])));
            }

            // motion within a take, and cuts between them
            if (prev != null && !cut) {
                double step = prev.eye().distanceTo(s.eye()) / DT;
                double turn = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, Frame.of(prev).f().dot(fr.f()))))) / DT;
                if (step > 0.7) fail("motion", tk(t) + " " + take.name() + String.format(Locale.ROOT, ": the eye moves %.2f a tick", step));
                if (turn > 8) fail("motion", tk(t) + " " + take.name() + String.format(Locale.ROOT, ": the view turns %.1f deg a tick", turn));
            }
            if (prev != null && cut) {
                Frame pf = Frame.of(prev);
                double ang = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, pf.f().dot(fr.f())))));
                double moved = prev.eye().distanceTo(s.eye());
                double lens = Math.max(prev.fov(), s.fov()) / Math.min(prev.fov(), s.fov());
                if (ang < 20 && moved < 2.5 && lens < 1.3)
                    fail("cuts", String.format(Locale.ROOT, "%s -> %s at %s: a jump cut (turns %.0f deg, moves %.1f, lens x%.2f)", prevTake.name(), take.name(), tk(t), ang, moved, lens));
                screenDirection(prevTake, take, pf, fr, t, DT);
            }

            // nothing on screen jumps but at a cut
            for (Body b : bodies) {
                Vec3 was = lastAt.get(b.who());
                boolean fast = OfrendaBlocking.flying(t) && b.who().startsWith("ghost") || Road.flung(t) && !b.who().startsWith("hand")
                        || b.who().equals("rope:gull") || b.who().startsWith("rope:sky") /* (a turn runs down it like a rope: its tail goes faster than its head) */ || b.who().equals("rope:dagonzilla") || b.who().startsWith("rope:pin") || b.who().equals("rope:bowlhead") || b.who().startsWith("band:") && t < SONG || b.who().equals("ghost") && t >= WIDE4 && t < ANN_ONE
                        || b.who().equals("rope:enforcer") && t >= SLAM && t < SLAM + 6 || b.who().startsWith("ghost") && (t >= SCRUFF && t < SCRUFF + 12 || t >= DROP - 2 && t < DROP + 14)
                        || b.who().startsWith("hand") && t >= SET && t < FLING;
                if (was != null && seenLast.contains(b.who()) && was.distanceTo(b.at()) > DT * (b.who().equals("band:ZERO") && t < SONG ? 7 : b.who().startsWith("band:") && t < SONG ? 4 : fast ? 2 : 1) && !cut && fr.project(b.at().add(0, 0.5, 0)) != null)
                    fail("continuity", tk(t) + " " + take.name() + ": " + b.who() + " jumps " + String.format(Locale.ROOT, "%.2f", was.distanceTo(b.at())));
                lastAt.put(b.who(), b.at());
            }
            if (t >= ROOM) { joints(h, cut); }
            seenLast.clear();
            for (Body b : bodies) seenLast.add(b.who());

            blocking(h, bodies);
            OfrendaBlocking.Ticket tkt = OfrendaBlocking.ticket(t);
            if (tkt.shown() && t < TICKET_LAND) for (Box b : blocks) if (b.dist(tkt.at()) < 0.08) fail("ticket", tk(t) + ": the falling ticket passes through " + b.what());
            if (tkt.shown() && t >= TICKET_FALL) ticketMesh(t, tkt);

            prev = s;
            prevTake = take;
        }

        for (Map.Entry<String, int[]> e : partial.entrySet()) {
            if (e.getKey().startsWith("run|")) continue;
            int[] c = e.getValue();
            if (c[1] > 0.4 * c[0]) fail("sight", String.format(Locale.ROOT, "%s hidden %.0f%% of the take (by %s)", e.getKey().replace('|', ':'), 100.0 * c[1] / c[0], hiddenBy.get(e.getKey())));
        }

        // ---- the size of each take, and the report
        report.append(String.format(Locale.ROOT, "%-3s %-10s %-7s %9s %6s %-24s %s%n", "#", "take", "size", "ticks", "secs", "fill (min avg max)", "edge margin"));
        int n = 0;
        for (Take k : takes) {
            double[] st = stats.getOrDefault(k.name(), new double[]{0, 0, 0, 0, 0});
            double avg = st[3] > 0 ? st[2] / st[3] : 0;
            report.append(String.format(Locale.ROOT, "%-3d %-10s %-7s %4d-%-4d %6.1f %5.2f %5.2f %5.2f        %5.2f%n", ++n, k.name(), k.size(), k.from(), k.to(),
                    (k.to() - k.from()) / 20.0, st[3] > 0 ? st[0] : 0, avg, st[3] > 0 ? st[1] : 0, st[4]));
            if (st[3] > 0) {
                boolean ok = switch (k.size()) {
                    case WIDE -> avg <= 0.35;
                    case FULL -> avg >= 0.25 && avg <= 0.65;
                    case MEDIUM -> avg >= 0.3 && avg <= 0.88;
                    case CLOSE -> avg >= 0.7 && avg <= 1.6;
                    case EXTREME -> avg >= 1.2;
                    case INSERT -> avg >= 0.8;
                    case SKY -> true;
                };
                if (!ok) fail("size", String.format(Locale.ROOT, "%s is meant %s, but %s fills %.2f of the frame's height", k.name(), k.size(),
                        k.size() == Size.FULL || k.size() == Size.MEDIUM || k.size() == Size.CLOSE ? "its subject" : "a block", avg));
            }
            if (k.to() - k.from() < 30 && k.size() != Size.INSERT) warns.add(k.name() + " is under 1.5 s");
        }
        foldSpans();
        report.append("\nLines:\n");
        for (Line l : LINES) report.append(String.format(Locale.ROOT, "  %4d-%-4d %s%n", l.at(), l.at() + l.ticks(), l.id()));
        report.append("\nRules:\n").append(rules()).append("\n\n");
        report.append(fails.isEmpty() ? "PASS\n" : "FAIL (" + failCount + ")\n");
        for (String f : fails) report.append("  ").append(f).append('\n');
        if (!warns.isEmpty()) report.append("\nWarnings:\n");
        for (String w : warns) report.append("  ").append(w).append('\n');

        if (!out) return new LinkedHashMap<>(failCount);
        Path dir = Path.of(System.getProperty("papon.sim.out", "build/finale"));
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("act1_report.txt"), report);
        System.out.println(report);
        assertTrue(fails.isEmpty(), "Act I breaks " + failCount.size() + " rule(s): see build/finale/act1_report.txt\n" + String.join("\n", fails));
        return failCount;
    }

    // ------------------------------------------------------------------ the checks

    /** The ticket prop's vertices (meshes/finale_ticket.json, in blocks, x mirrored as SkinnedMesh loads it). */
    List<Vec3> ticketVerts;
    OfrendaBlocking.Ticket lastTicket;

    /** The ticket as OfrendaScript draws it (0.02 up, x0.6, yaw then pitch then roll): never into the altar's cloths or the frame,
     *  and never turning faster than 25 degrees a tick (no snap as it lands). */
    void ticketMesh(float t, OfrendaBlocking.Ticket tk) throws Exception {
        if (ticketVerts == null) {
            ticketVerts = new ArrayList<>();
            try (InputStream in = getClass().getResourceAsStream("/assets/papon/meshes/finale_ticket.json")) {
                JsonArray a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("positions");
                for (int i = 0; i < a.size(); i += 3)
                    ticketVerts.add(new Vec3(-a.get(i).getAsDouble() / 16, a.get(i + 1).getAsDouble() / 16, a.get(i + 2).getAsDouble() / 16));
            }
        }
        double cy = Math.cos(Math.toRadians(tk.yaw())), sy = Math.sin(Math.toRadians(tk.yaw()));
        double cp = Math.cos(Math.toRadians(tk.pitch())), sp = Math.sin(Math.toRadians(tk.pitch()));
        double cr = Math.cos(Math.toRadians(tk.roll())), sr = Math.sin(Math.toRadians(tk.roll()));
        Vec3 at = tk.at().add(0, 0.02, 0);
        double worst = 0;
        String into = null;
        for (Vec3 v0 : ticketVerts) {
            double x = v0.x * 0.6, y = v0.y * 0.6, z = v0.z * 0.6;
            double x1 = x * cr - y * sr, y1 = x * sr + y * cr;           // roll (Z)
            double y2 = y1 * cp - z * sp, z2 = y1 * sp + z * cp;         // pitch (X)
            double x3 = x1 * cy + z2 * sy, z3 = -x1 * sy + z2 * cy;      // yaw (Y)
            Vec3 w = at.add(x3, y2, z3);
            for (Box b : altar) {
                double d = Math.min(Math.min(Math.min(w.x - b.x0(), b.x1() - w.x), Math.min(w.y - b.y0(), b.y1() - w.y)), Math.min(w.z - b.z0(), b.z1() - w.z));
                if (d > 0.004 && d > worst) { worst = d; into = b.what(); }
            }
        }
        if (into != null) fail("ticket", tk(t) + String.format(Locale.ROOT, ": the ticket's mesh is %.1f px into the %s", worst * 16, into));
        if (lastTicket != null) {
            float turn = Math.max(Math.abs(Mth.wrapDegrees(tk.yaw() - lastTicket.yaw())), Math.max(Math.abs(tk.pitch() - lastTicket.pitch()), Math.abs(tk.roll() - lastTicket.roll()))) / DT;
            if (turn > 25) fail("ticket", tk(t) + String.format(Locale.ROOT, ": the ticket turns %.0f deg a tick", turn));
        }
        lastTicket = tk;
    }

    /** How tall a mark's subject is, in blocks (the rigs' heights at their scales). */
    static double height(String who) {
        if (who.equals("ghost")) return OfrendaBlocking.GHOST_TOP;
        if (who.startsWith("mourner:")) return Mourner.valueOf(who.substring(8)).size / 100.0 * 31 / 16;
        if (who.equals("van")) return 2.1;
        if (who.equals("pig") || who.equals("pigGhost")) return 0.9;
        if (who.equals("hand")) return 4;
        if (who.equals("rope:ignis")) return 3.0;
        if (who.startsWith("rope:")) { Rope.Who w = Rope.who(who.substring(5)); return w.h() * w.scale(); }
        if (who.startsWith("band:")) return Band.HEIGHT;
        if (who.startsWith("wisp:")) return 0.62;
        if (who.startsWith("spirit:")) return 1.95;
        if (who.equals("skyline")) return 1.4;
        return 1;
    }

    static boolean shown(String who, float t) {
        if (who.equals("ghost")) return OfrendaBlocking.ghost(t).shown();
        if (who.startsWith("mourner:")) return OfrendaBlocking.mourner(Mourner.valueOf(who.substring(8)), t).shown();
        if (who.equals("ghostTicket")) return OfrendaBlocking.ghostTicket(t).shown();
        if (who.equals("ticket")) return OfrendaBlocking.ticket(t).shown();
        if (who.equals("pig")) return Road.pig(t).shown();
        if (who.equals("pigGhost")) return Road.pigGhost(t).shown();
        if (who.equals("hand")) return Road.hand(t).shown();
        if (who.equals("porkchop")) return Road.porkchop(t).shown();
        if (who.startsWith("rope:")) return Rope.who(who.substring(5)).act(t).shown();
        if (who.startsWith("band:")) return Band.shown(Band.P.valueOf(who.substring(5)), t);
        if (who.startsWith("wisp:")) return Wisps.shown(Wisps.W.valueOf(who.substring(5)), t);
        return true;
    }

    /** What hides {@code m} from {@code eye}, or null. */
    String blocker(Vec3 eye, Mark m, List<Body> bodies, Set<String> see, float t) {
        Vec3 d = m.at().subtract(eye);
        double len = d.length();
        // stop a little short of the mark (what it rests on is not in the way)
        Vec3 end = eye.add(d.scale(Math.max(0, (len - 0.12) / len)));
        for (Box b : near(eye, end)) if (!b.clear() && b.hit(eye, end) >= 0) return b.what() + " at " + v(new Vec3(b.x0(), b.y0(), b.z0()));
        boolean onAltar = m.who().equals("altar") || m.who().equals("photo") || m.who().equals("ticket");
        for (Box b : altar) {
            if (onAltar && (b.what().equals("altar") || b.what().equals("photo"))) continue;
            if (b.hit(eye, end) >= 0) return "the " + b.what();
        }
        for (Body b : bodies) {
            String whose = b.who().startsWith("ghost") ? "ghost" : b.who().startsWith("hand") ? "hand" : b.who().startsWith("rope:sky") && !b.who().equals("rope:skyline") ? "rope:skyvern" : b.who();
            if (whose.equals(m.who()) || see.contains(whose) || (see.contains("mourners") && b.who().startsWith("mourner:"))) continue;
            // in the van he is part of it
            if (m.who().equals("van") && (b.who().equals("ghost") || b.who().equals("pigGhost")) && OfrendaBlocking.inVan(t)) continue;
            // the mirror is inside the van, the porkchop under the pig it was
            if (m.who().equals("mirror") && b.who().equals("van")) continue;
            if (b.hit(eye, end) >= 0) return b.who();
        }
        return null;
    }

    /** The 180-degree rule for him: which way he faces (and moves) across the screen does not flip at a cut between two takes of him. */
    void screenDirection(Take a, Take b, Frame fa, Frame fb, float t, float DT) {
        boolean both = a.marks().apply(t - DT).stream().anyMatch(m -> m.who().equals("ghost")) && b.marks().apply(t).stream().anyMatch(m -> m.who().equals("ghost"));
        if (!both || !OfrendaBlocking.ghost(t).shown() || OfrendaBlocking.inVan(t)) return;
        Vec3 face = Vec3.directionFromRotation(0, OfrendaBlocking.ghost(t).yaw());
        double sa = face.dot(fa.r()), sb = face.dot(fb.r());
        if (Math.abs(sa) > 0.35 && Math.abs(sb) > 0.35 && Math.signum(sa) != Math.signum(sb))
            fail("screen direction", String.format(Locale.ROOT, "%s -> %s at %s: he faces screen %s, then screen %s (the camera crossed his line)", a.name(), b.name(),
                    tk(t), sa > 0 ? "right" : "left", sb > 0 ? "right" : "left"));
        Vec3 mv = OfrendaBlocking.ghost(t + 1).at().subtract(OfrendaBlocking.ghost(t - 1).at()).multiply(1, 0, 1);
        if (mv.length() > 0.04) {
            double ma = mv.normalize().dot(fa.r()), mb = mv.normalize().dot(fb.r());
            if (Math.abs(ma) > 0.35 && Math.abs(mb) > 0.35 && Math.signum(ma) != Math.signum(mb))
                fail("screen direction", a.name() + " -> " + b.name() + " at " + tk(t) + ": he moves across the screen one way, then the other");
        }
    }

    /** Each player's bones as last drawn (bone order is the rig's). */
    private final Map<String, List<Puppet.Placed>> lastBones = new HashMap<>();
    private float lastBonesAt;
    private static final String ZERO = Band.name(Band.P.ZERO);

    /** (2026-12-21, the user: "joints spinning round") nothing on a player or a horn turns faster than an arm can: 60 degrees in a tick against its own body. Zero's own way in, at five frames a second, excepted. */
    void joints(float t, boolean cut) {
        Map<String, List<Puppet.Placed>> now = new HashMap<>();
        for (Puppet.Drawn d : Show.puppets(t)) {
            if (d.who().startsWith("wisp:") || d.who().startsWith("ghost:") || d.who().equals("flamingo")) continue;
            now.put(d.who(), d.parts());
            List<Puppet.Placed> was = cut || t - lastBonesAt > 1.01 ? null : lastBones.get(d.who());
            if (was == null || was.size() != d.parts().size() || d.who().equals(ZERO) && t >= IN_ZERO - 6 && t < IN_ZERO + 4) continue;
            for (int i = 0; i < was.size(); i++) {
                if (was.get(i).part() != d.parts().get(i).part()) continue;
                if (d.parts().get(i).part() != null && d.parts().get(i).part().id().startsWith("hydra/straw")) continue;       // no joint: a straw torn about between three heads
                org.joml.Matrix3f a = new org.joml.Matrix3f(was.get(i).at()), b = new org.joml.Matrix3f(d.parts().get(i).at());
                for (org.joml.Matrix3f m : List.of(a, b)) for (int c = 0; c < 3; c++) { org.joml.Vector3f v = m.getColumn(c, new org.joml.Vector3f()); if (v.length() > 1e-5) v.normalize(); m.setColumn(c, v); }
                double swing = Math.toDegrees(a.getColumn(1, new org.joml.Vector3f()).angle(b.getColumn(1, new org.joml.Vector3f())));
                double tr = a.transpose().mul(b).m00 + a.m11 + a.m22, deg = Math.toDegrees(Math.acos(Mth.clamp((tr - 1) / 2, -1, 1)));
                if (deg > 61) fail("joints", tk(t) + " " + d.who() + ": its " + (d.parts().get(i).part() == null ? i : d.parts().get(i).part().id()) + String.format(Locale.ROOT, " turns %.0f deg in a tick (swings %.0f)", deg, swing));
            }
        }
        lastBones.clear();
        lastBones.putAll(now);
        lastBonesAt = t;
    }

    void blocking(float t, List<Body> bodies) {
        // squeezing out of the photo until he pops
        boolean rising = t < POP + 6;
        // the circle round each: what is outside it cannot touch, and nearly everything is
        double[] round = new double[bodies.size()], x = new double[round.length], z = new double[round.length];
        for (int i = 0; i < round.length; i++) {
            Body b = bodies.get(i);
            round[i] = Math.sqrt(b.hx() * b.hx() + b.hz() * b.hz()) + 1e-6;
            x[i] = b.at().x;
            z[i] = b.at().z;
        }
        for (int i = 0; i < bodies.size(); i++) {
            Body a = bodies.get(i);
            double ax = a.at().x, az = a.at().z, ar = round[i];
            // his wings are part of a ghost: anyone may stand in them (the camera may not, nor see through them)
            if (a.who().equals("ghost:wings")) continue;
            // on the ground, never in it
            // (the hill is built to the half block: 0.26 of give; La Mano comes up out of the ground and goes back into it)
            // (Act IV: Sirok comes up through the floor and goes back into it; the Kraken's tentacle out of the sink)
            boolean under = a.who().equals("rope:sirok") || a.who().equals("rope:tremorzilla") || a.who().equals("rope:dagonzilla") || a.who().equals("rope:enforcer") && t >= Ofrenda.GATE4 - 14 && t < Ofrenda.HORNS5 + 14 || a.who().equals("drums");
            if (!a.who().startsWith("hand") && !a.who().equals("pigGhost") && !under && a.at().y + a.y0() < (a.at().z > 89 ? FinaleSet.ground(a.at().z) - 0.26 : 64) - 0.01)
                fail("blocking", tk(t) + ": " + a.who() + " sinks into the ground");
            for (int j = i + 1; j < bodies.size(); j++) {
                // too far apart to touch (their boxes' circles): the exact test and its exceptions only for the near ones
                double dx = ax - x[j], dz = az - z[j], reach = ar + round[j];
                if (dx * dx + dz * dz > reach * reach) continue;
                Body b = bodies.get(j);
                if (b.who().equals("ghost:wings")) continue;
                // the exact test before the exceptions: it is far cheaper than they are, and almost nobody touches
                if (!overlap(a, b, 0.85)) continue;
                Set<String> ab = new HashSet<>(List.of(a.who(), b.who()));
                boolean seated = ab.contains("van") && (OfrendaBlocking.inVan(t) && ab.contains("ghost") || ab.contains("pigGhost") && t >= PIG_SIT - 40);
                if (seated) continue;
                // the two of them side by side in the front; the ghost van through the pig; La Mano round the van, its arm through its hand
                if (ab.equals(Set.of("ghost", "pigGhost")) || ab.equals(Set.of("van", "pig")) || ab.equals(Set.of("ghost", "pig"))) continue;
                if (a.who().startsWith("hand") && b.who().startsWith("hand")) continue;
                // Act IV: everyone steps over Sirok
                if (ab.contains("rope:sirok")) continue;
                // Act IV: the Enforcer over Helvar's table, Azazel up on his Chariot, somebody's head out of Paimon, a hug, ten kobolds and what hits them, the Demon Lord in a chest
                if (t >= ROOM - 14 && TOGETHER.stream().anyMatch(g -> g.contains(a.who().replaceAll("\\d+$", "")) && g.contains(b.who().replaceAll("\\d+$", "")))) continue;
                // the last chorus: he dances with her, Ignis with her sister; the four round each other at one microphone; the two at the wall
                if (t >= TAP - 30 && ab.contains("ghost") && ab.contains("rope:girl1")) continue;
                if (a.who().startsWith("band:") && b.who().startsWith("band:") || ab.contains("drums")) continue;
                // the conga: hands on the hips of whoever is in front (and joining it)
                if (t >= Ofrenda.SHUT && conga(a.who()) && conga(b.who())) continue;
                // Act III: held over the bouncer's head; the slime's halves out of it; the Skyvern's coil; the gull at his ticket; the swat
                if (ab.contains("ghost") && ab.contains("rope:bouncerE") && t >= SCRUFF - 8 && t < DROP + 8) continue;
                if (a.who().startsWith("rope:slime") && b.who().startsWith("rope:slime") && t >= SPLIT - 2 && t < SPLIT + 24) continue;
                if (ab.contains("ghost") && ab.contains("rope:gull") && t >= GULL - 8 && t < GULL + 10) continue;
                // the next in line: over the top of him, a shoulder from each of them on the back of it, through a door as wide as half of it
                if (ab.contains("rope:hoglin") && t >= HOGGO && t < UNJAM + 22 && (ab.contains("ghost") || ab.contains("rope:bouncerE") || ab.contains("rope:bouncerW"))) continue;
                // the flat hand he walks into; the slime's little brother, behind him
                if (ab.contains("ghost") && ab.contains("rope:bouncerW") && t >= PALM - 4 && t < HOGGO + 12) continue;
                // he leans into the slime round it, and it hops into him: the bit
                if (ab.contains("ghost") && ab.contains("rope:slime") && t >= SIDLE - 4 && t < SPLIT + 4) continue;
                if (ab.contains("van") && (a.who().startsWith("hand") || b.who().startsWith("hand")) && t >= GRAB - 12 && t < FLING + 6) continue;
                if ((a.who().startsWith("hand") || b.who().startsWith("hand")) && (ab.contains("ghost") || ab.contains("pigGhost")) && t >= GRAB - 12 && t < FLING + 6) continue;
                // out of the photo over their heads, in through the van's door and out of its other side, out of the little one's head: a ghost
                if (a.who().equals("ghost") && (b.who().equals("van") && t >= CLIMB || OfrendaBlocking.flying(t))) continue;
                // his maestro, arms out, straight through him
                if (ab.contains("ghost") && ab.contains("rope:maestro") && t >= MAESTRO + 38 && t < MAESTRO + 64) continue;
                // the small one in the big one's arms, from its leap until it is dropped
                boolean carried = t >= SHOCK && t < FAINT + 14 && Set.of(a.who(), b.who()).equals(Set.of("mourner:BIG", "mourner:SMALL"));
                if (carried) continue;
                // two of the crowd turning on the spot may brush shoulders for a tick
                if (a.who().startsWith("rope:crowd") && b.who().startsWith("rope:crowd") && !overlap(a, b, 0.7)) continue;
                fail("blocking", tk(t) + ": " + a.who() + " and " + b.who() + " overlap");
            }
            if (a.who().equals("ghost") && (rising || OfrendaBlocking.flying(t) || OfrendaBlocking.inVan(t))) continue;
            if (a.who().startsWith("hand") || a.who().equals("pigGhost") || under) continue;
            for (Box b : altar) if (overlap(a, b)) fail("blocking", tk(t) + ": " + a.who() + " stands in the " + b.what());
            for (Box b : near(a.at(), a.at(), ar)) if (b.x0() < ax + ar && b.x1() > ax - ar && b.z0() < az + ar && b.z1() > az - ar && !b.what().equals("ground") && !b.what().endsWith("_carpet") && !(a.who().equals("rope:hoglin") && t >= HOGGO && t < UNJAM + 22 /* it does not fit: the bit */) && !(b.what().equals("dark_oak_planks") && t >= Ofrenda.HOLA - 40 && t < Ofrenda.DARK4 + 14 && (a.who().equals("ghost") || a.who().equals("rope:ignis"))) && overlap(a, b)) fail("blocking", tk(t) + ": " + a.who() + " stands in " + b.what() + " at " + v(new Vec3(b.x0(), b.y0(), b.z0())));
        }
    }

    static boolean overlap(Body a, Body b, double shrink) {
        if (a.at().y + a.y1() <= b.at().y + b.y0() || b.at().y + b.y1() <= a.at().y + a.y0()) return false;
        return sat(a.corners(shrink), b.corners(shrink));
    }

    static boolean overlap(Body a, Box b) {
        if (a.at().y + a.y1() <= b.y0() + 0.01 || b.y1() <= a.at().y + a.y0() + 0.01) return false;
        double[][] box = {{b.x0(), b.z0()}, {b.x1(), b.z0()}, {b.x1(), b.z1()}, {b.x0(), b.z1()}};
        return sat(a.corners(1), box);
    }

    /** Two convex quads on the ground overlap (separating axes). */
    static boolean sat(double[][] p, double[][] q) {
        for (double[][] poly : new double[][][]{p, q}) {
            for (int i = 0; i < 4; i++) {
                double[] e0 = poly[i], e1 = poly[(i + 1) % 4];
                double nx = -(e1[1] - e0[1]), nz = e1[0] - e0[0];
                double amin = 1e18, amax = -1e18, bmin = 1e18, bmax = -1e18;
                for (double[] c : p) { double d = c[0] * nx + c[1] * nz; amin = Math.min(amin, d); amax = Math.max(amax, d); }
                for (double[] c : q) { double d = c[0] * nx + c[1] * nz; bmin = Math.min(bmin, d); bmax = Math.max(bmax, d); }
                if (amax <= bmin + 1e-6 || bmax <= amin + 1e-6) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ the clips

    Map<String, Double> clipLengths() throws Exception {
        Map<String, Double> out = new HashMap<>();
        for (String f : new String[]{"papon_finale", "papon_mourner"}) {
            try (InputStream in = getClass().getResourceAsStream("/assets/papon/animations/entity/" + f + ".animation.json")) {
                assertTrue(in != null, f + " animations on the classpath");
                JsonObject a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
                for (String k : a.keySet()) {
                    JsonObject o = a.getAsJsonObject(k);
                    double len = o.has("animation_length") ? o.get("animation_length").getAsDouble() : 0;
                    boolean hold = o.has("loop") && o.get("loop").isJsonPrimitive() && "hold_on_last_frame".equals(o.get("loop").getAsString());
                    out.put(k.substring(k.lastIndexOf('.') + 1), hold ? len : -len);
                }
            }
        }
        return out;
    }

    /** A one-shot clip replaced before it has played out (a warning: it may be meant). */
    void clipWarnings(Map<String, Double> len) {
        List<String[]> runs = new ArrayList<>();
        runs.add(new String[]{"ghost"});
        for (Mourner m : Mourner.values()) runs.add(new String[]{m.name()});
        for (String[] r : runs) {
            String last = null;
            float since = 0;
            for (float t = 0; t <= END; t += 1) {
                OfrendaBlocking.Pose p = r[0].equals("ghost") ? OfrendaBlocking.ghost(t) : OfrendaBlocking.mourner(Mourner.valueOf(r[0]), t);
                String c = p.clip() + "@" + p.clipFrom();
                if (!c.equals(last)) {
                    if (last != null) {
                        String clip = last.substring(0, last.indexOf('@'));
                        Double l = len.get(clip);
                        if (l != null && l > 0 && (t - since) < l * 20 - 2)
                            warns.add(String.format(Locale.ROOT, "%s: %s (%.1f s) cut after %.1f s at %d", r[0], clip, l, (t - since) / 20.0, (int) t));
                    }
                    last = c;
                    since = t;
                }
            }
        }
    }

    // ------------------------------------------------------------------ out

    static String v(Vec3 p) { return String.format(Locale.ROOT, "(%.2f, %.2f, %.2f)", p.x, p.y, p.z); }

    static JsonArray arr(Vec3 p) {
        JsonArray a = new JsonArray();
        a.add(Math.round(p.x * 1000) / 1000.0);
        a.add(Math.round(p.y * 1000) / 1000.0);
        a.add(Math.round(p.z * 1000) / 1000.0);
        return a;
    }

    static JsonArray pictures(List<OfrendaFx.Picture> l) {
        JsonArray a = new JsonArray();
        for (OfrendaFx.Picture p : l) { JsonObject o = new JsonObject(); o.addProperty("texture", p.texture()); o.add("at", rows(List.of(p.at())).get(0)); a.add(o); }
        return a;
    }

    static JsonArray rows(List<float[]> l) {
        JsonArray a = new JsonArray();
        for (float[] r : l) {
            JsonArray b = new JsonArray();
            for (float x : r) b.add(Math.round(x * 1000) / 1000.0);
            a.add(b);
        }
        return a;
    }

    static JsonObject pose(OfrendaBlocking.Pose p) {
        JsonObject o = new JsonObject();
        o.add("at", arr(p.at()));
        o.addProperty("yaw", p.yaw());
        o.addProperty("clip", p.clip());
        o.addProperty("clipFrom", p.clipFrom());
        o.addProperty("hold", p.hold());
        o.addProperty("shown", p.shown());
        return o;
    }

    static JsonObject face(OfrendaFace.Face f) {
        JsonObject o = new JsonObject();
        f.bones().forEach((bone, c) -> {
            JsonArray a = new JsonArray();
            for (float x : new float[]{c.rx(), c.ry(), c.rz(), c.px(), c.py(), c.pz(), c.sx(), c.sy(), c.sz()}) a.add(Math.round(x * 1000) / 1000.0);
            o.add(bone, a);
        });
        return o;
    }

    /** The puppets' parts met so far (exported once: act1_parts.json), by id. */
    final Map<String, Integer> partIds = new LinkedHashMap<>();
    final List<Puppet.Part> parts = new ArrayList<>();

    static double r4(double v) { return Math.round(v * 1e4) / 1e4; }

    /** What goes on after the picture: the clock, the sound, the flash, the lettering, the black. Everything else of a frame is the picture. */
    private static final List<String> LIVE = List.of("t", "cut", "black", "duck", "bed", "beds", "white", "logo", "thanks");

    /** The end (the user, 2026-12-22): the picture is still from the flash to the black, the title is all there well before the black and nothing speaks over it, the last words are on the black. */
    void ending(List<Take> takes) {
        Take last = takes.get(takes.size() - 1);
        if (last.from() > FLASH4) fail("ending", "cut to " + last.name() + " after the picture is taken");
        String was = null;
        for (float t = FLASH4; t < FADE_OUT + FADE_T; t += t < FLASH4 + 12 ? 1 : 7) {
            Shot s = last.at(t);
            JsonObject f = showFrame(t, last, s, false, Frame.of(s));
            for (String k : LIVE) f.remove(k);
            String now = json(f);
            if (was != null && !now.equals(was)) { fail("ending", tk(t) + ": something in the picture still moves"); break; }
            was = now;
        }
        for (float t = 0; t < END; t += 1) {
            boolean black = OfrendaCamera.black(t) >= 1;
            if (OfrendaCamera.thanks(t) > 0 && !black) fail("ending", tk(t) + ": the last words before it is black");
            if (OfrendaCamera.logo(t) > 0 && t < FLASH4 + 30) fail("ending", tk(t) + ": the title over the flash");
            if (t >= FADE_OUT + FADE_T && !black) fail("ending", tk(t) + ": the picture is back");
        }
        if (FADE_OUT - LOGO - LOGO_T < 40) fail("ending", "the title is whole for under two seconds");
        if (THANKS_OUT - THANKS - THANKS_T < 60) fail("ending", "the last words are up for under three seconds");
        if (OfrendaCamera.thanks(END - 1) > 0) fail("ending", "the last words are cut off by the end");
        for (Said l : SAID) if (l.at() + l.ticks() > FLASH4) fail("ending", l.id() + " is said over the picture");
        for (Line l : LINES) if (l.at() + l.ticks() > FLASH4) fail("ending", l.id() + " is said over the picture");
    }

    /** A frame of the show: only what is in it and on camera (the rest is the base frame's: tools/finale_animatic.py). */
    JsonObject showFrame(float t, Take take, Shot s, boolean cut, Frame view) {
        JsonObject o = new JsonObject();
        o.addProperty("t", t);
        o.addProperty("take", take.name());
        o.addProperty("cut", cut);
        o.add("eye", arr(s.eye()));
        o.add("aim", arr(s.lookAt()));
        o.addProperty("fov", s.fov());
        o.addProperty("roll", s.roll());
        o.addProperty("black", OfrendaCamera.black(t));
        OfrendaCamera.Grading gr = OfrendaCamera.grade(t);
        if (gr.vignette() > 0 || gr.wash() > 0) {
            JsonArray ga = new JsonArray();
            ga.add(gr.vignette());
            ga.add(gr.vignetteColor());
            ga.add(gr.wash());
            ga.add(gr.washColor());
            o.add("grade", ga);
        }
        // the picture (Ofrenda.held): from the flash on the whole room is at that one instant; the lens, the light on it and the sound are not
        float h = held(t);
        JsonObject g = pose(OfrendaBlocking.ghost(h));
        g.addProperty("scale", OfrendaBlocking.GHOST_SCALE);
        o.add("ghost", g);
        o.add("ghostFace", face(OfrendaFace.ghost(h, s.eye())));
        Acting.Add ga = Acting.ghost(h);
        JsonObject act = new JsonObject();
        if (!ga.bones().isEmpty()) act.add("ghost", adds(ga));
        o.add("act", act);
        o.addProperty("duck", duck(t));
        o.addProperty("bed", bed(t));
        JsonArray bv = new JsonArray();
        for (Bed b : BEDS) { JsonArray x = new JsonArray(); x.add(b.volume().at(t)); x.add(b.pitch().at(t)); bv.add(x); }
        o.add("beds", bv);
        o.addProperty("wings", OfrendaBlocking.wings(h));
        JsonObject ro = new JsonObject();
        for (Rope.Who w : Rope.CAST) {
            Rope.Act a = w.act(h);
            if (!a.shown()) continue;
            double k = a.size() * w.scale(), rad = Math.max(w.h(), 2 * Math.max(w.hx(), w.hz())) * k;
            if (w.name().startsWith("crowd") && !view.sees(a.at().add(0, w.h() * k / 2, 0), rad)) continue;
            JsonObject x = new JsonObject();
            x.add("at", arr(a.at()));
            x.addProperty("yaw", r4(a.yaw()));
            if (a.headYaw() != 0) x.addProperty("headYaw", r4(a.headYaw()));
            if (a.headPitch() != 0) x.addProperty("headPitch", r4(a.headPitch()));
            if (!a.anim().isEmpty()) x.addProperty("anim", a.anim());
            x.addProperty("since", a.since());
            if (a.walk() != 0) x.addProperty("walk", r4(a.walk()));
            if (a.pitch() != 0) x.addProperty("pitch", r4(a.pitch()));
            if (a.roll() != 0) x.addProperty("roll", r4(a.roll()));
            x.addProperty("size", r4(k));
            if (Show.own(w.name(), h)) x.addProperty("own", true);
            if (w.id().equals("papon:finale_mourner")) x.add("face", face(OfrendaFace.guest(w.name(), a, h)));
            ro.add(w.name(), x);
        }
        o.add("rope", ro);
        JsonArray props = new JsonArray();
        for (Rope.Prop p : Rope.props(h)) {
            if (!view.sees(p.at(), p.mesh().equals("banner") ? 8 : p.mesh().equals("pole") ? 16 : 3)) continue;
            JsonObject x = new JsonObject();
            x.addProperty("mesh", p.mesh());
            x.add("at", arr(p.at()));
            x.addProperty("yaw", r4(p.yaw()));
            x.addProperty("pitch", r4(p.pitch()));
            x.addProperty("roll", r4(p.roll()));
            x.addProperty("scale", r4(p.scale()));
            props.add(x);
        }
        o.add("props", props);
        JsonArray pups = new JsonArray();
        for (Puppet.Drawn d : Show.puppets(h)) {
            if (!view.sees(d.at().add(0, 1.4, 0), 2.6)) continue;
            JsonObject x = new JsonObject();
            x.addProperty("who", d.who());
            x.add("at", arr(d.at()));
            x.addProperty("light", r4(d.light()));
            x.addProperty("tint", d.tint());
            x.addProperty("alpha", d.alpha());
            JsonArray pl = new JsonArray();
            for (Puppet.Placed q : d.parts()) {
                if (q.part() == null || q.part().quads().isEmpty()) continue;
                JsonArray m = new JsonArray();
                m.add(partIds.computeIfAbsent(q.part().id(), k -> { parts.add(q.part()); return parts.size() - 1; }));
                org.joml.Matrix4f a = q.at();
                for (float f : new float[]{a.m00(), a.m10(), a.m20(), a.m30(), a.m01(), a.m11(), a.m21(), a.m31(), a.m02(), a.m12(), a.m22(), a.m32()}) m.add(r4(f));
                pl.add(m);
            }
            x.add("parts", pl);
            pups.add(x);
        }
        o.add("puppets", pups);
        // the show's light where things stand: the hall, the bar, the stage and its wash (Show.light; the animatic's show_light)
        JsonArray li = new JsonArray();
        if (h >= DIM) {
            li.add(r4(Show.house(h)));
            li.add(r4(Show.bar(h)));
            li.add(r4(Show.stage(h)));
            for (float f : Show.wash(h)) li.add(r4(f));
            if (Show.dark(h)) for (float f : Show.glow(new Vec3(13, 200, 600), h)) li.add(r4(f));
        } else for (float f : Show.moon(h)) li.add(r4(f));
        float gone = h > SLASH4 - 11 && h < SLASH4 + 24 ? Show.stroke(h) : 1;
        if (gone < 1) for (int i = 0; i < 6; i++) { float v = i < 3 ? gone : 1; if (i < li.size()) li.set(i, new com.google.gson.JsonPrimitive(li.get(i).getAsFloat() * v)); else li.add(v); }
        o.add("light", li);
        JsonArray keys = new JsonArray();
        for (Show.Key k : Show.hung()) if (h >= k.from() && h < k.to()) {
            JsonArray a = new JsonArray();
            for (double v : new double[]{k.x(), k.y(), k.z(), k.r(), k.rgb()[0] * (gone < 1 && h < DIM ? 0 : gone), k.rgb()[1] * (gone < 1 && h < DIM ? 0 : gone), k.rgb()[2] * (gone < 1 && h < DIM ? 0 : gone)}) a.add(r4(v));
            keys.add(a);
        }
        if (!keys.isEmpty()) o.add("keys", keys);
        Show.Title ti = Show.title(h);
        if (ti != null) {
            JsonArray a = new JsonArray();
            a.add(ti.name());
            a.add(ti.part());
            a.add(ti.alpha());
            a.add(ti.since());
            o.add("title", a);
        }
        // the four small lamps' light (Show.wisps)
        JsonArray wl = new JsonArray();
        for (Wisps.W w : Wisps.W.values()) {
            float k = Wisps.light(w, h);
            if (k <= 0) continue;
            JsonArray a = new JsonArray();
            Vec3 at = Wisps.at(w, h);
            for (double v : new double[]{at.x, at.y, at.z, Show.dark(h) ? 13 : h >= DIM && h < SONG ? 6.5 : 3.2, k * (Show.dark(h) ? 0.72 : h >= DIM && h < SONG ? 0.6 : 0.22), w.rgb[0], w.rgb[1], w.rgb[2]}) a.add(r4(v));
            wl.add(a);
        }
        if (!wl.isEmpty()) o.add("wisps", wl);
        if (Show.flash(t) > 0) o.addProperty("white", Show.flash(t));
        if (Show.photo(t)) o.addProperty("photograph", true);
        if (OfrendaCamera.logo(t) > 0) o.addProperty("logo", OfrendaCamera.logo(t));
        if (OfrendaCamera.thanks(t) > 0) o.addProperty("thanks", OfrendaCamera.thanks(t));
        o.add("ghostEye", arr(OfrendaBlocking.face(h)));
        o.addProperty("night", night(h));
        OfrendaFx.Frame fx = OfrendaFx.at(h, s.eye());
        JsonObject fo = new JsonObject();
        fo.add("quads", rows(fx.quads()));
        fo.add("glows", rows(fx.glows()));
        if (!fx.pictures().isEmpty()) fo.add("pictures", pictures(fx.pictures()));
        o.add("fx", fo);
        return o;
    }

    JsonObject frame(float t, Take take, Shot s, boolean cut) {
        JsonObject o = new JsonObject();
        o.addProperty("t", t);
        o.addProperty("take", take.name());
        o.addProperty("cut", cut);
        o.add("eye", arr(s.eye()));
        o.add("aim", arr(s.lookAt()));
        o.addProperty("fov", s.fov());
        o.addProperty("roll", s.roll());
        o.addProperty("black", OfrendaCamera.black(t));
        OfrendaCamera.Grading gr = OfrendaCamera.grade(t);
        if (gr.vignette() > 0 || gr.wash() > 0) {
            com.google.gson.JsonArray ga = new com.google.gson.JsonArray();
            ga.add(gr.vignette());
            ga.add(gr.vignetteColor());
            ga.add(gr.wash());
            ga.add(gr.washColor());
            o.add("grade", ga);
        }
        o.addProperty("card", OfrendaCamera.card(t));
        o.addProperty("mirror", OfrendaCamera.mirrorShot(t));
        JsonObject g = pose(OfrendaBlocking.ghost(t));
        g.addProperty("scale", OfrendaBlocking.GHOST_SCALE);
        o.add("ghost", g);
        JsonObject ms = new JsonObject();
        for (Mourner m : Mourner.values()) {
            JsonObject p = pose(OfrendaBlocking.mourner(m, t));
            p.addProperty("size", m.size / 100.0);
            p.addProperty("down", OfrendaBlocking.down(m, t));
            p.addProperty("hat", m.hat);
            ms.add(m.name(), p);
        }
        o.add("mourners", ms);
        // the faces (OfrendaFace: his to the camera's eye), the mix's duck under his voice
        o.add("ghostFace", face(OfrendaFace.ghost(t, s.eye())));
        JsonObject mf = new JsonObject();
        for (Mourner m : Mourner.values()) if (OfrendaBlocking.mourner(m, t).shown()) mf.add(m.name(), face(OfrendaFace.mourner(m, t, s.eye())));
        o.add("mournerFaces", mf);
        // the acting on top of the clips (finale/Acting): additive rotations the animatic adds as client/FinaleFace does
        JsonObject act = new JsonObject();
        Acting.Add ga = Acting.ghost(t);
        if (!ga.bones().isEmpty()) act.add("ghost", adds(ga));
        for (Mourner m : Mourner.values()) {
            Acting.Add ma = Acting.mourner(m, t);
            if (!ma.bones().isEmpty()) act.add(m.name(), adds(ma));
        }
        if (act.size() > 0) o.add("act", act);
        o.addProperty("duck", duck(t));
        o.addProperty("bed", bed(t));
        JsonArray bv = new JsonArray();
        for (Bed b : BEDS) { JsonArray x = new JsonArray(); x.add(b.volume().at(t)); x.add(b.pitch().at(t)); bv.add(x); }
        o.add("beds", bv);
        o.addProperty("wings", OfrendaBlocking.wings(t));
        // Act III's cast (Rope), for the animatic's stand-ins
        JsonObject ro = new JsonObject();
        for (Rope.Who w : Rope.CAST) {
            Rope.Act a = w.act(t);
            if (!a.shown()) continue;
            JsonObject x = new JsonObject();
            x.add("at", arr(a.at()));
            x.addProperty("yaw", a.yaw());
            x.addProperty("headYaw", a.headYaw());
            x.addProperty("headPitch", a.headPitch());
            x.addProperty("anim", a.anim());
            x.addProperty("since", a.since());
            x.addProperty("walk", a.walk());
            x.addProperty("pitch", a.pitch());
            x.addProperty("roll", a.roll());
            x.addProperty("size", a.size() * w.scale());
            x.addProperty("k", a.k());
            if (w.id().equals("papon:finale_mourner")) x.add("face", face(OfrendaFace.guest(w.name(), a, t)));
            ro.add(w.name(), x);
        }
        o.add("rope", ro);
        JsonArray props = new JsonArray();
        for (Rope.Prop p : Rope.props(t)) {
            JsonObject x = new JsonObject();
            x.addProperty("mesh", p.mesh());
            x.add("at", arr(p.at()));
            x.addProperty("yaw", p.yaw());
            x.addProperty("pitch", p.pitch());
            x.addProperty("roll", p.roll());
            x.addProperty("scale", p.scale());
            props.add(x);
        }
        JsonArray moon = new JsonArray();
        for (float f : Show.moon(t)) moon.add(r4(f));
        o.add("light", moon);
        // the forecourt's moon and lamp
        JsonArray keys = new JsonArray();
        for (Show.Key k : Show.hung()) if (t >= k.from() && t < k.to()) {
            JsonArray a = new JsonArray();
            for (double v : new double[]{k.x(), k.y(), k.z(), k.r(), k.rgb()[0], k.rgb()[1], k.rgb()[2]}) a.add(r4(v));
            keys.add(a);
        }
        if (!keys.isEmpty()) o.add("keys", keys);
        o.add("props", props);
        o.add("ghostEye", arr(OfrendaBlocking.face(t)));
        o.addProperty("doorW", Rope.doorW(t));
        o.addProperty("doorE", Rope.doorE(t));
        OfrendaBlocking.Van v = OfrendaBlocking.van(t);
        JsonObject vo = new JsonObject();
        vo.add("at", arr(v.at()));
        vo.addProperty("yaw", v.yaw());
        vo.addProperty("rolled", v.rolled());
        vo.addProperty("engine", v.engine());
        vo.addProperty("engineFor", v.engineFor());
        vo.addProperty("door", OfrendaBlocking.doorOpen(t));
        vo.addProperty("form", v.form());
        vo.addProperty("pitch", v.pitch());
        vo.addProperty("roll", v.roll());
        vo.addProperty("scale", v.scale());
        o.add("van", vo);
        // Act II's actors (Road), for the animatic's stand-ins
        JsonObject road = new JsonObject();
        road.add("pig", critter(Road.pig(t)));
        road.getAsJsonObject("pig").addProperty("walked", Road.pigWalked(t));
        road.add("porkchop", critter(Road.porkchop(t)));
        road.add("pigGhost", critter(Road.pigGhost(t)));
        Road.Hand h = Road.hand(t);
        JsonObject ho = new JsonObject();
        ho.add("wrist", arr(h.wrist()));
        ho.add("root", arr(h.root()));
        ho.addProperty("yaw", h.yaw());
        ho.addProperty("grip", h.grip());
        ho.addProperty("flick", h.flick());
        ho.addProperty("thumb", h.thumb());
        ho.addProperty("shown", h.shown());
        road.add("hand", ho);
        o.add("road", road);
        OfrendaBlocking.Ticket tk = OfrendaBlocking.ticket(t);
        JsonObject to = new JsonObject();
        to.add("at", arr(tk.at()));
        to.addProperty("yaw", tk.yaw());
        to.addProperty("pitch", tk.pitch());
        to.addProperty("roll", tk.roll());
        to.addProperty("shown", tk.shown());
        o.add("ticket", to);
        OfrendaBlocking.Ticket gt = OfrendaBlocking.ghostTicket(t);
        JsonObject go = new JsonObject();
        go.add("at", arr(gt.at()));
        go.addProperty("yaw", gt.yaw());
        go.addProperty("pitch", gt.pitch());
        go.addProperty("roll", gt.roll());
        go.addProperty("shown", gt.shown());
        go.addProperty("scale", OfrendaBlocking.GHOST_TICKET);
        o.add("ghostTicket", go);
        OfrendaBlocking.Photo ph = OfrendaBlocking.photo(t);
        JsonObject po = new JsonObject();
        po.add("at", arr(ph.at()));
        po.addProperty("yaw", ph.yaw());
        po.addProperty("pitch", ph.pitch());
        po.addProperty("roll", ph.roll());
        po.addProperty("skin", ph.skin());
        o.add("photo", po);
        o.addProperty("flames", OfrendaFx.flames(t));
        o.addProperty("flash", OfrendaFx.flash(t));
        o.addProperty("ghostLight", OfrendaFx.light(t));
        o.addProperty("night", night(t));
        OfrendaFx.Frame fx = OfrendaFx.at(t, s.eye());
        JsonObject fo = new JsonObject();
        fo.add("quads", rows(fx.quads()));
        fo.add("glows", rows(fx.glows()));
        if (!fx.pictures().isEmpty()) fo.add("pictures", pictures(fx.pictures()));
        o.add("fx", fo);
        o.addProperty("flagDown", OfrendaBlocking.flagDropped(t));
        o.addProperty("plate", t >= PLATE_DOWN);
        o.addProperty("flower", t >= FLOWER_DOWN);
        o.addProperty("glow", Cam.window(t, GLOW, RISE, POP, POP + 20));
        return o;
    }

    static JsonObject critter(Road.Critter c) {
        JsonObject o = new JsonObject();
        o.add("at", arr(c.at()));
        o.addProperty("yaw", c.yaw());
        o.addProperty("roll", c.roll());
        o.addProperty("pitch", c.pitch());
        o.addProperty("headYaw", c.headYaw());
        o.addProperty("headPitch", c.headPitch());
        o.addProperty("shown", c.shown());
        return o;
    }

    /** The timeline for the animatic (its own part of a run: nothing of it is checked, nothing of the checks is in it). */
    void frames(List<Take> takes) throws Exception {
        // each frame turned to text as it is made, on the other cores, and let go: a whole film of them as objects is gigabytes
        List<java.util.concurrent.CompletableFuture<Line2>> frames = new ArrayList<>();
        parts.clear();
        partIds.clear();
        for (float t = IN_BLIND; t < END; t += 97)
            for (Puppet.Drawn d : Show.puppets(t)) for (Puppet.Placed q : d.parts()) if (q.part() != null && !q.part().quads().isEmpty()) partIds.computeIfAbsent(q.part().id(), k -> { parts.add(q.part()); return parts.size() - 1; });
        Take was = null;
        for (float t = Math.max(0, Math.round(FROM / DT) * DT); t < Math.min(END, TO); t += DT) {
            if (t >= ROOM && t != Math.floor(t)) continue;
            Take take = null;
            for (Take k : takes) if (t >= k.from() && t < k.to()) take = k;
            if (take == null) continue;
            Shot s = take.at(t);
            JsonObject f = t >= ROOM ? showFrame(t, take, s, was != take, Frame.of(s)) : frame(t, take, s, was != take);
            was = take;
            float at = t;
            frames.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> new Line2(at, json(f), json(heard(f)))));
        }
        write(frames, takes);
    }

    /** A frame as its lines in act1_frames_<k>.json and act1_heard_<k>.json. */
    record Line2(float t, String frame, String heard) { }

    void write(List<java.util.concurrent.CompletableFuture<Line2>> frames, List<Take> takes) throws Exception {
        Path dir = Path.of(System.getProperty("papon.sim.out", "build/finale"));
        Files.createDirectories(dir);
        JsonObject root = new JsonObject();
        root.addProperty("end", END);
        root.addProperty("rate", (int) (20 / DT));
        JsonArray skins = new JsonArray();
        for (String k : OfrendaBlocking.PHOTOS) skins.add(k);
        root.add("photos", skins);
        JsonObject anchors = new JsonObject();
        anchors.add("altar", arr(FinaleSet.ALTAR));
        anchors.add("photo", arr(FinaleSet.PHOTO));
        anchors.add("toque", arr(FinaleSet.TOQUE));
        anchors.add("mustache", arr(FinaleSet.MUSTACHE));
        anchors.add("plate", arr(FinaleSet.PLATE));
        anchors.add("flower", arr(FinaleSet.FLOWER));
        anchors.add("ticket", arr(FinaleSet.TICKET));
        root.add("anchors", anchors);
        // Act II's road set as boxes (FinaleSet.roadPieces): x0 y0 z0 x1 y1 z1 (inclusive blocks), block
        JsonArray pieces = new JsonArray();
        for (FinaleSet.Piece pc : FinaleSet.roadPieces()) {
            JsonArray a = new JsonArray();
            for (int c : new int[]{pc.x0(), pc.y0(), pc.z0(), pc.x1(), pc.y1(), pc.z1()}) a.add(c);
            a.add(pc.block());
            pieces.add(a);
        }
        root.add("pieces", pieces);
        root.add("set", setJson);
        JsonArray ls = new JsonArray();
        for (Line l : LINES) {
            JsonObject lo = new JsonObject();
            lo.addProperty("at", l.at());
            lo.addProperty("id", l.id());
            lo.addProperty("ticks", l.ticks());
            ls.add(lo);
        }
        root.add("lines", ls);
        JsonArray tks = new JsonArray();
        for (Take k : takes) {
            JsonObject ko = new JsonObject();
            ko.addProperty("name", k.name());
            ko.addProperty("from", k.from());
            ko.addProperty("to", k.to());
            ko.addProperty("size", k.size().name());
            tks.add(ko);
        }
        root.add("takes", tks);
        // the client's look and sound numbers (FinaleLook), so the animatic draws and mixes with the game's own
        JsonObject look = new JsonObject();
        look.addProperty("ghostAlpha", FinaleLook.GHOST_ALPHA);
        JsonArray vt = new JsonArray();
        for (float f : FinaleLook.VAN_TINT) vt.add(f);
        look.add("vanTint", vt);
        look.addProperty("voice", FinaleLook.VOICE);
        look.addProperty("roadVoice", FinaleLook.ROAD_VOICE);
        look.addProperty("film", FinaleLook.FILM);
        look.addProperty("saidVoice", FinaleLook.SAID_VOICE);
        look.addProperty("logo", FinaleLook.LOGO);
        look.addProperty("logoDim", FinaleLook.LOGO_DIM);
        look.addProperty("blend", OfrendaBlocking.BLEND);
        look.addProperty("rumpBack", Road.RUMP_BACK);
        look.addProperty("rumpUp", Road.RUMP_UP);
        root.add("look", look);
        // Act III's cast: who each is (per frame only where they are and what they do)
        JsonObject cast = new JsonObject();
        for (Rope.Who w : Rope.CAST) {
            JsonObject x = new JsonObject();
            x.addProperty("id", w.id());
            x.addProperty("fallback", w.fallback());
            x.addProperty("variant", w.variant());
            x.addProperty("hx", w.hx());
            x.addProperty("hz", w.hz());
            x.addProperty("h", w.h());
            cast.add(w.name(), x);
        }
        root.add("cast", cast);
        JsonObject sky = new JsonObject();
        sky.add("at", arr(Rope.SKYLINE));
        sky.addProperty("yaw", 0F);
        sky.addProperty("from", COAST);
        root.add("skyline", sky);
        // the others' lines (Act III)
        JsonArray said = new JsonArray();
        for (Said l : SAID) {
            JsonObject so = new JsonObject();
            so.addProperty("id", l.id());
            so.addProperty("at", l.at());
            so.addProperty("ticks", l.ticks());
            so.addProperty("who", l.who());
            so.addProperty("name", l.name());
            so.addProperty("color", l.color());
            said.add(so);
        }
        root.add("said", said);
        // the ones with no voice: their words in the same bar
        JsonArray texts = new JsonArray();
        for (Texts.Say l : Texts.ALL) {
            JsonObject so = new JsonObject();
            so.addProperty("key", l.key());
            if (l.over()) {
                // over their heads (client/WispWords): where each of them is, tick by tick
                so.addProperty("until", l.until());
                JsonArray by = new JsonArray();
                for (Wisps.W w : Wisps.W.values()) {
                    if (!l.by(w)) continue;
                    JsonObject one = new JsonObject();
                    one.addProperty("w", w.name());
                    one.addProperty("rim", w.rim);
                    JsonArray at = new JsonArray();
                    for (float t = l.at(); t <= l.until() + 1; t++) { Vec3 p = Wisps.at(w, t).add(0, 0.85 + l.lift(w), 0); JsonArray v = new JsonArray(); v.add(p.x); v.add(p.y); v.add(p.z); at.add(v); }
                    one.add("at", at);
                    by.add(one);
                }
                so.add("over", by);
            }
            so.addProperty("at", l.at());
            so.addProperty("ticks", l.ticks());
            so.addProperty("name", l.name());
            so.addProperty("color", l.color());
            texts.add(so);
        }
        root.add("texts", texts);
        JsonObject cues = new JsonObject();
        for (String[] c : new String[][]{{"crickets", "" + CRICKETS}, {"board", "" + BOARD}, {"door", "" + DOOR_OPEN}, {"door_close", "" + (DOOR_SHUT + 6)}, {"start", "" + START}, {"drive", "" + (DRIVE - 6)}, {"fade_out", "" + FADE_OUT}, {"flash4", "" + FLASH4}, {"logo", "" + LOGO}, {"thanks", "" + THANKS}, {"road", "" + ROAD}}) cues.addProperty(c[0], Integer.parseInt(c[1]));
        cues.addProperty("out", Ofrenda.OUT);
        cues.addProperty("room", ROOM);
        root.add("cues", cues);
        JsonArray sounds = new JsonArray();
        for (Cue q : CUES) {
            JsonObject so = new JsonObject();
            so.addProperty("at", q.at());
            so.addProperty("sound", q.sound());
            so.addProperty("who", q.who());
            so.addProperty("volume", q.volume());
            so.addProperty("pitch", q.pitch());
            sounds.add(so);
        }
        root.add("sounds", sounds);
        JsonArray beds = new JsonArray();
        for (Bed b : BEDS) {
            JsonObject bo = new JsonObject();
            bo.addProperty("sound", b.sound());
            bo.addProperty("from", b.from());
            beds.add(bo);
        }
        root.add("beds", beds);
        anchors.add("dropped_flag", arr(OfrendaBlocking.DROPPED_FLAG));
        // the frames in chunks of CHUNK ticks (act1_frames_<k>.json), the rest in act1_timeline.json: a stretch (--from/--to) rewrites only its
        // chunks; numbers to 4 places (a float's tail is most of the file and none of the picture)
        boolean stretch = FROM > 0 || TO < END;
        int chunks = (int) Math.ceil(END / (double) CHUNK);
        root.addProperty("chunk", CHUNK);
        root.addProperty("chunks", chunks);
        Map<Integer, List<Line2>> byChunk = new java.util.TreeMap<>();
        for (java.util.concurrent.CompletableFuture<Line2> f : frames) byChunk.computeIfAbsent((int) (f.join().t() / CHUNK), k -> new ArrayList<>()).add(f.join());
        boolean whole = byChunk.entrySet().parallelStream().allMatch(e -> writeFrames(dir.resolve("act1_frames_" + e.getKey() + ".json"), e.getValue(), Line2::frame, stretch)
                && writeFrames(dir.resolve("act1_heard_" + e.getKey() + ".json"), e.getValue(), Line2::heard, stretch));
        if (!whole) return;
        if (!stretch) for (int k = chunks; Files.deleteIfExists(dir.resolve("act1_frames_" + k + ".json")); k++) ;
        // what a show frame leaves out (showFrame), and the puppets' parts it names
        root.add("base", frame(ROOM, takes.stream().filter(k -> k.from() == ROOM).findFirst().orElseThrow(), Cam.look(new Vec3(13, 82, 574), new Vec3(13, 82, 570), 50F), false));
        JsonArray meshes = new JsonArray();
        java.util.TreeSet<String> names = new java.util.TreeSet<>();
        for (float t = 0; t < END; t += 7) for (Rope.Prop p : Rope.props(t)) names.add(p.mesh());
        for (String n : names) meshes.add(n);
        root.add("propMeshes", meshes);
        // (a stretch of the show numbers its parts as the whole run did)
        Path pf = dir.resolve("act1_parts.json");
        if (!stretch) {
            JsonArray ps = new JsonArray();
            for (Puppet.Part p : parts) {
                JsonObject x = new JsonObject();
                x.addProperty("id", p.id());
                x.addProperty("texture", p.texture());
                x.addProperty("rgb", p.rgb());
                x.addProperty("glow", p.glow());
                JsonArray qs = new JsonArray();
                for (Puppet.Quad q : p.quads()) { JsonArray a = new JsonArray(); for (float f : q.p()) a.add(f); for (float f : q.uv()) a.add(f); qs.add(a); }
                x.add("quads", qs);
                ps.add(x);
            }
            writeJson(pf, ps);
        }
        writeJson(dir.resolve("act1_timeline.json"), root);
    }

    static JsonObject adds(Acting.Add a) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, float[]> e : a.bones().entrySet()) {
            JsonArray r = new JsonArray();
            for (float v : e.getValue()) r.add(v);
            o.add(e.getKey(), r);
        }
        return o;
    }

    static final int CHUNK = 1000;

    /** Frames a line each, so that one is read without the rest and a stretch swaps its own lines without parsing the others. */
    static boolean writeFrames(Path file, List<Line2> own, java.util.function.Function<Line2, String> text, boolean stretch) {
        try {
            Map<Float, String> at = new java.util.TreeMap<>();
            if (stretch) {
                if (!Files.exists(file)) { System.out.println("(a stretch only, and no full timeline to put it in: run without --from/--to)"); return false; }
                for (String l : Files.readAllLines(file)) if (l.startsWith("{\"t\":")) at.put(Float.parseFloat(l.substring(5, l.indexOf(',', 5))), l.endsWith(",") ? l.substring(0, l.length() - 1) : l);
            }
            for (Line2 f : own) at.put(f.t(), text.apply(f));
            Files.writeString(file, "[\n" + String.join(",\n", at.values()) + "\n]\n");
            return true;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    /** What the sound needs of a frame (tools/finale_animatic.py, Heard): where things are, not how they are posed. */
    static JsonObject heard(JsonObject f) {
        JsonObject o = new JsonObject();
        for (String k : List.of("t", "eye", "aim", "night", "duck", "bed", "beds", "ghost", "van", "road", "mourners")) if (f.has(k)) o.add(k, f.get(k));
        JsonObject rope = new JsonObject();
        if (f.has("rope")) for (Map.Entry<String, JsonElement> e : f.getAsJsonObject("rope").entrySet()) rope.add(e.getKey(), some(e.getValue().getAsJsonObject(), "at", "size"));
        o.add("rope", rope);
        JsonArray pups = new JsonArray();
        if (f.has("puppets")) { for (JsonElement e : f.getAsJsonArray("puppets")) pups.add(some(e.getAsJsonObject(), "who", "at")); o.addProperty("show", true); }
        o.add("puppets", pups);
        return o;
    }

    private static JsonObject some(JsonObject f, String... keys) {
        JsonObject o = new JsonObject();
        for (String k : keys) if (f.has(k)) o.add(k, f.get(k));
        return o;
    }

    /** JSON with every number to 4 places at most (fast: no BigDecimal). */
    static void writeJson(Path file, JsonElement el) throws Exception { Files.writeString(file, json(el)); }

    static String json(JsonElement el) {
        StringBuilder out = new StringBuilder(1 << 16);
        json(el, out);
        return out.toString();
    }

    private static void json(JsonElement el, StringBuilder out) {
        if (el instanceof JsonObject o) {
            char c = '{';
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                out.append(c);
                c = ',';
                json(e.getKey(), out);
                out.append(':');
                json(e.getValue(), out);
            }
            if (c == '{') out.append(c);
            out.append('}');
        } else if (el instanceof JsonArray a) {
            char c = '[';
            for (int i = 0; i < a.size(); i++) {
                out.append(c);
                c = ',';
                json(a.get(i), out);
            }
            if (c == '[') out.append(c);
            out.append(']');
        } else if (el instanceof com.google.gson.JsonPrimitive v) {
            if (v.isNumber()) json(v.getAsNumber(), out);
            else if (v.isBoolean()) out.append(v.getAsBoolean());
            else json(v.getAsString(), out);
        } else out.append("null");
    }

    private static void json(Number n, StringBuilder out) {
        if (n instanceof Integer || n instanceof Long) { out.append(n.longValue()); return; }
        double d = n.doubleValue();
        if (!Double.isFinite(d)) { out.append('0'); return; }
        long q = Math.round(d * 10000);
        if (q < 0) { out.append('-'); q = -q; }
        out.append(q / 10000);
        int f = (int) (q % 10000);
        if (f == 0) return;
        out.append('.');
        for (int k = 1000; f > 0; k /= 10) { out.append((char) ('0' + f / k)); f %= k; }
    }

    private static void json(String s, StringBuilder out) {
        boolean plain = true;
        for (int i = 0; plain && i < s.length(); i++) { char c = s.charAt(i); plain = c >= ' ' && c != '"' && c != '\\' && c != '\u2028' && c != '\u2029'; }
        // (anything to escape is left to Gson, which writes it as it always did)
        if (plain) out.append('"').append(s).append('"'); else out.append(new com.google.gson.GsonBuilder().disableHtmlEscaping().create().toJson(s));
    }
}
