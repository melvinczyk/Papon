package com.groid.papon.finale;

import com.groid.papon.PaponMod;
import com.groid.papon.journey.TacoTruck;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The finale's sets, in their own level ({@code papon:finale}: always midnight, empty, nothing spawns). Built the first time a
 * scene needs them, and again whenever {@link #VERSION} goes up (a marker block below the lot remembers which).
 *
 * <p>Act I's lot: the Taco Truck at {@link #TRUCK} (window south, shutters down, the kitchen cold), his grave in front of the
 * window as an ofrenda (the altar and everything on it are 3dixel props the scene draws: finale/client/OfrendaScript; the set only
 * lights it and heaps marigolds round it), the old van parked beside the cab, and the road it leaves by, running south.
 */
public final class FinaleSet {
    /** The level's key (in a holder: the set's places below are read by the offline simulator, which has no registries). */
    private static final class Key {
        static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, PaponMod.id("finale"));
    }
    /** Bumped whenever the build below changes. */
    private static final int VERSION = 9;

    /** The truck template's origin (its window then faces south, at x 4.5, z 7). */
    public static final BlockPos TRUCK = new BlockPos(0, 64, 0);
    /** The altar prop's origin: the middle of its back, on the ground, against the shutters; its front faces south. The scene's anchor. */
    public static final Vec3 ALTAR = new Vec3(4.5, 64, 7.0);

    /** A spot on the altar, in its prop's pixels (tools/finale_props/altar/src/model.py SPOTS: keep in step), in the world. */
    public static Vec3 spot(double x, double y, double z) { return ALTAR.add(x / 16, y / 16, z / 16); }

    /** Where the photo stands (its foot, on the top tier). */
    public static final Vec3 PHOTO = spot(0, 18, 3);
    public static final Vec3 TOQUE = spot(-7, 12, 8), MUSTACHE = spot(7, 12, 8), PLATE = spot(0, 6, 13), FLOWER = spot(-10, 6, 14);
    /** Where the ticket comes to rest: standing on the top tier in front of the photo, leaning back on its frame (its curl lifted
     *  clear of the cloth: OfrendaSimTest checks its mesh against the altar and the frame). */
    public static final Vec3 TICKET = spot(3, 18, 5.9);
    /** The old van's parking spot beside the cab, nose to the south. */
    public static final Vec3 PARKING = new Vec3(13.5, 64, 3.5);
    /** The road out runs south down x = this. */
    public static final double ROAD_X = 13.5;
    /** Act I's lot ends here; Act II's road (fields either side) runs on from it to the venue. */
    private static final int LOT_END = 88;

    // ------------------------------------------------------------------ Act II: the road (docs/FINALE.md §6; the blocking: Road)
    /** The fields either side of the road (x), and how far south the set goes (z). */
    public static final int FIELD_X0 = -48, FIELD_X1 = 64, ROAD_END = 660;
    /** The road's paved width: x 11..15 (ROAD_X +- 2.5). */
    public static final int ROAD_X0 = 11, ROAD_X1 = 15;
    /** Down the road: the pig in it; the hill's foot; where the van dies on it; its crest; where La Mano sets the van down; where the
     *  flick leaves it; the venue's lot. */
    public static final double Z_PIG = 215, Z_HILL = 380, Z_STALL = 420, Z_CREST = 460, Z_SET = 466, Z_STOP2 = 518, Z_PARK = 540;
    /** How high the hill is (its top's ground at 64 + this). */
    public static final int HILL_UP = 16;
    /** The pig's mark: in the road, a little to the van's right (it has drifted). */
    public static final Vec3 PIG = new Vec3(ROAD_X - 0.9, 64, Z_PIG);
    /** The venue on the hilltop (its walls: x, y, z from..to, blocks), its doors in the middle of its front (north face, z = VENUE_Z0),
     *  a marquee over them; the forecourt and the lot in front of it, room for the lines, the cars and the bouncers (Act III). */
    public static final int VENUE_X0 = -12, VENUE_X1 = 39, VENUE_Z0 = 566, VENUE_Z1 = 612, VENUE_H = 18;
    public static final int TOP = 64 + HILL_UP;
    public static final Vec3 VENUE_DOORS = new Vec3(ROAD_X, TOP, VENUE_Z0);

    /** The ground's height (feet) along the road: flat, then the hill (a smooth step), then the hilltop. */
    public static double ground(double z) {
        double u = Math.max(0, Math.min(1, (z - Z_HILL) / (Z_CREST - Z_HILL)));
        return 64 + HILL_UP * u * u * (3 - 2 * u);
    }

    /** The slope of the ground there (rise over run). */
    public static double slope(double z) { return (ground(z + 0.5) - ground(z - 0.5)); }

    /** A box of one block (inclusive), the road set's solid geometry: built by {@link #road}, read by the offline simulator. */
    public record Piece(String block, int x0, int y0, int z0, int x1, int y1, int z1) {}

    /** The road set's solid geometry, south of the lot: the ground (fields, the hill), the road (dirt, then paved up the hill, to the
     *  half block), a few trees, the hilltop's forecourt and the venue's shell. Pure: no registries. */
    public static java.util.List<Piece> roadPieces() {
        java.util.List<Piece> l = new java.util.ArrayList<>();
        int z0 = LOT_END + 1, hill = (int) Z_HILL;
        // the flat: dirt, grass, the dirt road
        l.add(new Piece("minecraft:dirt", FIELD_X0, 60, z0, FIELD_X1, 62, hill - 1));
        l.add(new Piece("minecraft:grass_block", FIELD_X0, 63, z0, ROAD_X0 - 1, 63, hill - 1));
        l.add(new Piece("minecraft:grass_block", ROAD_X1 + 1, 63, z0, FIELD_X1, 63, hill - 1));
        l.add(new Piece("minecraft:dirt_path", ROAD_X0, 63, z0, ROAD_X1, 63, hill - 1));
        // the hill and the hilltop, a row at a time: fields to the whole block, the paved road to the half
        for (int z = hill; z <= ROAD_END; z++) {
            double g = ground(z + 0.5);
            int top = (int) Math.round(g);
            l.add(new Piece("minecraft:dirt", FIELD_X0, 60, z, FIELD_X1, top - 2, z));
            l.add(new Piece("minecraft:grass_block", FIELD_X0, top - 1, z, ROAD_X0 - 1, top - 1, z));
            l.add(new Piece("minecraft:grass_block", ROAD_X1 + 1, top - 1, z, FIELD_X1, top - 1, z));
            double half = Math.round(g * 2) / 2.0;
            int full = (int) Math.floor(half);
            if (z < Z_CREST + 40) {
                if (full - 1 > top - 2) l.add(new Piece("minecraft:dirt", ROAD_X0, top - 1, z, ROAD_X1, full - 2, z));
                l.add(new Piece("minecraft:polished_andesite", ROAD_X0, full - 1, z, ROAD_X1, full - 1, z));
                if (half > full) l.add(new Piece("minecraft:polished_andesite_slab", ROAD_X0, full, z, ROAD_X1, full, z));
            } else l.add(new Piece("minecraft:polished_andesite", ROAD_X0, top - 1, z, ROAD_X1, top - 1, z));
        }
        // the forecourt and the lot in front of the venue: paved
        l.add(new Piece("minecraft:smooth_stone", -24, TOP - 1, (int) Z_CREST + 40, 52, TOP - 1, VENUE_Z0 - 1));
        // trees along the flat, off the road (both sides, never in a shot's way: OfrendaSimTest sees them)
        int[][] trees = {{-6, 104}, {30, 121}, {-14, 168}, {34, 196}, {-4, 232}, {28, 262}, {-10, 300}, {36, 331}, {-2, 356}};
        for (int[] t : trees) {
            l.add(new Piece("minecraft:oak_log", t[0], 64, t[1], t[0], 68, t[1]));
            l.add(new Piece("minecraft:oak_leaves", t[0] - 2, 67, t[1] - 2, t[0] + 2, 68, t[1] + 2));
            l.add(new Piece("minecraft:oak_leaves", t[0] - 1, 69, t[1] - 1, t[0] + 1, 70, t[1] + 1));
        }
        // the venue: a shell of dark brick, a band of light stone at its top, its doors (a gap) under a marquee
        int y0 = TOP, y1 = TOP + VENUE_H - 1, dx0 = (int) ROAD_X - 3, dx1 = (int) ROAD_X + 3;
        l.add(new Piece("minecraft:polished_blackstone_bricks", VENUE_X0, y0, VENUE_Z1, VENUE_X1, y1, VENUE_Z1));
        l.add(new Piece("minecraft:polished_blackstone_bricks", VENUE_X0, y0, VENUE_Z0, VENUE_X0, y1, VENUE_Z1));
        l.add(new Piece("minecraft:polished_blackstone_bricks", VENUE_X1, y0, VENUE_Z0, VENUE_X1, y1, VENUE_Z1));
        l.add(new Piece("minecraft:polished_blackstone_bricks", VENUE_X0, y0, VENUE_Z0, dx0 - 1, y1, VENUE_Z0));
        // east of the doors, the bar's window (Act IV: x WINDOW_X0..X1, 1 to 4 up) onto the line
        l.add(new Piece("minecraft:polished_blackstone_bricks", dx1 + 1, y0, VENUE_Z0, WINDOW_X0 - 1, y1, VENUE_Z0));
        l.add(new Piece("minecraft:polished_blackstone_bricks", WINDOW_X1 + 1, y0, VENUE_Z0, VENUE_X1, y1, VENUE_Z0));
        l.add(new Piece("minecraft:polished_blackstone_bricks", WINDOW_X0, y0, VENUE_Z0, WINDOW_X1, y0, VENUE_Z0));
        l.add(new Piece("minecraft:polished_blackstone_bricks", WINDOW_X0, y0 + 5, VENUE_Z0, WINDOW_X1, y1, VENUE_Z0));
        // thrown open in the middle: a straw goes out through it, and those too big for the door look in
        l.add(new Piece("minecraft:glass", WINDOW_X0, y0 + 1, VENUE_Z0, WINDOW_X0, y0 + 4, VENUE_Z0));
        l.add(new Piece("minecraft:glass", WINDOW_X1, y0 + 1, VENUE_Z0, WINDOW_X1, y0 + 4, VENUE_Z0));
        l.add(new Piece("minecraft:polished_blackstone_bricks", dx0, y0 + 5, VENUE_Z0, dx1, y1, VENUE_Z0));
        l.add(new Piece("minecraft:smooth_quartz", VENUE_X0, y1 + 1, VENUE_Z0, VENUE_X1, y1 + 1, VENUE_Z1));
        l.add(new Piece("minecraft:dark_oak_slab", dx0 - 4, y0 + 5, VENUE_Z0 - 4, dx1 + 4, y0 + 5, VENUE_Z0 - 1));
        // (2026-12-18, the user: Act II "awful... doesnt even fit together") a venue that reads as one from the road: the marquee's
        // lit edge, the doors glowing warm from inside, a lit sign over them that says FINALE, rows of lit windows, two towers at its
        // front corners with lamps on top (the searchlights stand on them: OfrendaFx.road), a red carpet up to the doors
        int cx = (int) ROAD_X;
        l.add(new Piece("minecraft:glowstone", dx0 - 4, y0 + 4, VENUE_Z0 - 4, dx1 + 4, y0 + 4, VENUE_Z0 - 4));
        l.add(new Piece("minecraft:polished_blackstone_bricks", cx - 16, y1 + 1, VENUE_Z0, cx + 16, y1 + 4, VENUE_Z0));
        // the sign: a white board framed in bulbs, the word in red
        int sy0 = y0 + 7, sy1 = y0 + 15, sx0 = cx - 14, sx1 = cx + 14, sz = VENUE_Z0 - 1;
        l.add(new Piece("minecraft:white_concrete", sx0, sy0, sz, sx1, sy1, sz));
        for (int x = sx0 - 1; x <= sx1 + 1; x++) {
            String b = (x & 1) == 0 ? "minecraft:glowstone" : "minecraft:yellow_concrete";
            l.add(new Piece(b, x, sy0 - 1, sz, x, sy0 - 1, sz));
            l.add(new Piece(b, x, sy1 + 1, sz, x, sy1 + 1, sz));
        }
        for (int y = sy0; y <= sy1; y++) {
            String b = (y & 1) == 0 ? "minecraft:glowstone" : "minecraft:yellow_concrete";
            l.add(new Piece(b, sx0 - 1, y, sz, sx0 - 1, y, sz));
            l.add(new Piece(b, sx1 + 1, y, sz, sx1 + 1, y, sz));
        }
        letters(l, "FINALE", cx, sy0 + 2, sz - 1, "minecraft:red_concrete");
        // lit windows on its front and sides
        for (int x = VENUE_X0 + 3; x <= VENUE_X1 - 4; x += 5) {
            if (x > sx0 - 4 && x < sx1 + 2) continue;
            for (int wy : new int[]{y0 + 3, y0 + 10}) l.add(new Piece("minecraft:ochre_froglight", x, wy, VENUE_Z0, x + 1, wy + 3, VENUE_Z0));
        }
        for (int z = VENUE_Z0 + 4; z <= VENUE_Z1 - 4; z += 6)
            for (int x : new int[]{VENUE_X0, VENUE_X1}) l.add(new Piece("minecraft:ochre_froglight", x, y0 + 8, z, x, y0 + 11, z + 1));
        // the towers at the front corners, a lamp on each
        for (int x : new int[]{VENUE_X0, VENUE_X1}) {
            l.add(new Piece("minecraft:polished_blackstone", x - 1, y0, VENUE_Z0 - 1, x + 1, y1 + 6, VENUE_Z0 + 1));
            l.add(new Piece("minecraft:sea_lantern", x, y1 + 7, VENUE_Z0, x, y1 + 7, VENUE_Z0));
        }
        l.add(new Piece("minecraft:red_carpet", cx - 1, TOP, (int) Z_PARK + 10, cx + 1, TOP, VENUE_Z0 - 1));
        // lamp posts along the road's east side (every 24 blocks, the hill's included) and round the lot: the night needs its lights,
        // and passing them is how fast the van goes
        for (int z = LOT_END + 12; z < VENUE_Z0 - 4; z += 24) {
            int top = (int) Math.round(ground(z + 0.5));
            if (z >= Z_CREST + 40) top = TOP;
            l.add(new Piece("minecraft:dark_oak_fence", ROAD_X1 + 2, top, z, ROAD_X1 + 2, top + 2, z));
            l.add(new Piece("minecraft:lantern", ROAD_X1 + 2, top + 3, z, ROAD_X1 + 2, top + 3, z));
        }
        room(l);
        return l;
    }

    /** The bar's window in the venue's front wall (x, inclusive), 1 to 4 blocks up. */
    public static final int WINDOW_X0 = 23, WINDOW_X1 = 27;
    /** The bar's counter (x, inclusive, at z BAR_Z, one block high), the stage (its front edge z STAGE_Z, two blocks high), the backstage
     *  wall (x BACK_X from z BACK_Z to the back) with its door (x 34..35 in the wall at z BACK_Z). */
    public static final int BAR_X0 = 18, BAR_X1 = 34, BAR_Z = 570, STAGE_Z = 600, BACK_X = 31, BACK_Z = 590;

    /**
     * Act IV's room (docs/FINALE.md §9), inside the venue: a dark oak floor; the bar along the front wall east of the doors, barrels behind
     * it, the window onto the line; a fireplace on the west wall; Zero's chests stacked up both walls; the stage at the back (footlights,
     * a red curtain), the backstage wall and its BAND ONLY door beside it; chandeliers. The tables, the punch bowl, the buffet and the
     * photo booth are the scene's props (finale/Room.props: they break, slide and spill).
     */
    private static void room(java.util.List<Piece> l) {
        int y = TOP, x0 = VENUE_X0 + 1, x1 = VENUE_X1 - 1, z0 = VENUE_Z0 + 1, z1 = VENUE_Z1 - 1;
        l.add(new Piece("minecraft:dark_oak_planks", x0, y - 1, z0, x1, y - 1, z1));
        // the bar: the counter, lanterns on it, barrels behind it either side of the window
        l.add(new Piece("minecraft:dark_oak_planks", BAR_X0, y, BAR_Z, BAR_X1, y, BAR_Z));
        for (int x : new int[]{BAR_X0 + 11, BAR_X1 - 1}) l.add(new Piece("minecraft:lantern", x, y + 1, BAR_Z, x, y + 1, BAR_Z));
        l.add(new Piece("minecraft:barrel", BAR_X0, y, z0, WINDOW_X0 - 1, y + 1, z0));
        l.add(new Piece("minecraft:barrel", WINDOW_X1 + 1, y, z0, BAR_X1, y + 1, z0));
        // the fireplace on the west wall: brick cheeks and mantel, a fire in it, its chimney up the wall
        l.add(new Piece("minecraft:bricks", x0, y, 576, x0 + 1, y + 4, 576));
        l.add(new Piece("minecraft:bricks", x0, y, 580, x0 + 1, y + 4, 580));
        l.add(new Piece("minecraft:bricks", x0, y + 4, 577, x0 + 1, y + 4, 579));
        l.add(new Piece("minecraft:bricks", x0, y + 5, 577, x0, y + 16, 579));
        l.add(new Piece("minecraft:campfire[lit=true]", x0, y, 577, x0, y, 579));
        // Zero's chests, stacked up the walls (round the fireplace on the west; the east wall to the Leviathan's booths)
        l.add(new Piece("minecraft:chest[facing=east]", x0, y, z0, x0, y + 10, 574));
        l.add(new Piece("minecraft:chest[facing=east]", x0, y, 582, x0, y + 10, 598));
        l.add(new Piece("minecraft:chest[facing=west]", x1, y, 572, x1, y + 10, 576));
        // the stage: planks, footlights along its front, the curtain at the back, its frame and valance
        l.add(new Piece("minecraft:dark_oak_planks", -2, y, STAGE_Z, BACK_X - 2, y + 1, z1));
        for (int x = -1; x <= BACK_X - 2; x += 3) l.add(new Piece("minecraft:glowstone", x, y + 1, STAGE_Z, x, y + 1, STAGE_Z));
        l.add(new Piece("minecraft:red_wool", -2, y + 2, z1, BACK_X - 2, y + 13, z1));
        l.add(new Piece("minecraft:red_wool", -4, y, STAGE_Z, -3, y + 13, STAGE_Z));
        l.add(new Piece("minecraft:red_wool", BACK_X - 1, y, STAGE_Z, BACK_X - 1, y + 13, STAGE_Z));
        l.add(new Piece("minecraft:red_wool", -4, y + 12, STAGE_Z, BACK_X - 1, y + 13, STAGE_Z));
        // the drums' riser
        l.add(new Piece("minecraft:black_concrete", 11, y + 2, 605, 15, y + 2, 608));
        // backstage: its wall beside the stage, the BAND ONLY door in it (a gap two wide, three high), lit inside
        l.add(new Piece("minecraft:polished_blackstone_bricks", BACK_X, y, BACK_Z, BACK_X, y + 11, z1));
        l.add(new Piece("minecraft:polished_blackstone_bricks", BACK_X + 1, y, BACK_Z, 33, y + 11, BACK_Z));
        l.add(new Piece("minecraft:polished_blackstone_bricks", 36, y, BACK_Z, x1, y + 11, BACK_Z));
        l.add(new Piece("minecraft:polished_blackstone_bricks", 34, y + 4, BACK_Z, 35, y + 11, BACK_Z));
        l.add(new Piece("minecraft:ochre_froglight", 36, y + 5, 598, 36, y + 5, 598));
        // chandeliers: a lamp on a chain from the roof
        for (int cx : new int[]{-7, 1, 7, 19, 25, 33})
            for (int cz : new int[]{574, 582, 588}) {
                l.add(new Piece("minecraft:chain", cx, y + 8, cz, cx, y + VENUE_H - 1, cz));
                l.add(new Piece("minecraft:shroomlight", cx, y + 7, cz, cx, y + 7, cz));
            }
    }

    /** A word in blocks, letters 5 high (3 wide, the N 4) a block apart, centred on {@code cx}, its foot at {@code y}, on the plane z. */
    private static void letters(java.util.List<Piece> l, String word, int cx, int y, int z, String block) {
        java.util.Map<Character, String[]> font = java.util.Map.of(
                'F', new String[]{"###", "#..", "##.", "#..", "#.."}, 'I', new String[]{"###", ".#.", ".#.", ".#.", "###"},
                'N', new String[]{"#..#", "##.#", "#.##", "#..#", "#..#"}, 'A', new String[]{".#.", "#.#", "###", "#.#", "#.#"},
                'L', new String[]{"#..", "#..", "#..", "#..", "###"}, 'E', new String[]{"###", "#..", "##.", "#..", "###"});
        int w = -1;
        for (char ch : word.toCharArray()) w += font.get(ch)[0].length() + 1;
        int x0 = cx + w / 2;          // read from the road (north, looking south): left to right is east to west
        for (int i = 0; i < word.length(); i++) {
            String[] g = font.get(word.charAt(i));
            for (int r = 0; r < 5; r++)
                for (int c = 0; c < g[r].length(); c++)
                    if (g[r].charAt(c) == '#') {
                        int x = x0 - c;
                        l.add(new Piece(block, x, y + 4 - r, z, x, y + 4 - r, z));
                    }
            x0 -= g[0].length() + 1;
        }
    }

    private FinaleSet() {}

    @Nullable
    public static ServerLevel level(MinecraftServer server) { return server.getLevel(Key.LEVEL); }

    /** Builds the sets if they are missing or out of date. */
    public static void ensure(ServerLevel level) {
        BlockPos marker = new BlockPos(0, 2, 0);
        BlockState m = level.getBlockState(marker);
        if (m.is(Blocks.REPEATING_COMMAND_BLOCK) && level.getBlockState(marker.above()).is(Blocks.BEDROCK)
                && level.getBlockState(marker.above(1 + VERSION)).is(Blocks.EMERALD_BLOCK)) return;
        long t0 = System.nanoTime();
        build(level);
        for (int i = 0; i < 16; i++) level.setBlock(marker.above(i), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(marker, Blocks.REPEATING_COMMAND_BLOCK.defaultBlockState(), 2);
        level.setBlock(marker.above(), Blocks.BEDROCK.defaultBlockState(), 2);
        level.setBlock(marker.above(1 + VERSION), Blocks.EMERALD_BLOCK.defaultBlockState(), 2);
        PaponMod.LOG.info("[finale] sets built (v{}) in {} ms", VERSION, (System.nanoTime() - t0) / 1_000_000);
    }

    /** The set's chunks that something shines in, the altar's first. */
    @Nullable private static java.util.List<net.minecraft.world.level.ChunkPos> lampChunks;
    /** The next of them to be seen to; from the first again at every showing ({@link OfrendaScene}). */
    static int lamp;

    /**
     * Sees to it that the set's lamps are lit (2026-12-22, the user: "the lighting isn't consistent with the simulation, it's a lot worse"): a chunk that was built and put away in the
     * same breath lost its light before it was worked out, so the altar's candles and most of the road's lanterns shone on nothing. A chunk a tick from the scene's start, long before the
     * camera is there; one that has its light is left alone.
     */
    static void lamps(ServerLevel level) {
        if (lampChunks == null) {
            java.util.Set<net.minecraft.world.level.ChunkPos> s = new java.util.LinkedHashSet<>();
            for (int[] p : CANDLES) s.add(new net.minecraft.world.level.ChunkPos(TRUCK.offset(p[0], p[1], p[2])));
            for (Piece p : roadPieces()) {
                int c = p.block().indexOf(':'), b = p.block().indexOf('[');
                if (!Lamps.shines(p.block().substring(c + 1, b < 0 ? p.block().length() : b))) continue;
                for (int x = p.x0() >> 4; x <= p.x1() >> 4; x++) for (int z = p.z0() >> 4; z <= p.z1() >> 4; z++) s.add(new net.minecraft.world.level.ChunkPos(x, z));
            }
            lampChunks = java.util.List.copyOf(s);
        }
        if (lamp >= lampChunks.size()) return;
        net.minecraft.world.level.ChunkPos at = lampChunks.get(lamp++);
        // (kept loaded for fifteen seconds: the light is worked out on another thread)
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, at, 2, at.getWorldPosition());
        level.getChunk(at.x, at.z).findBlocks(s -> s.getLightEmission() > 0, (p, s) -> {
            if (level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p) < s.getLightEmission()) level.getChunkSource().getLightEngine().checkBlock(p.immutable());
        });
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void build(ServerLevel level) {
        RandomSource rnd = RandomSource.create(7);
        BlockState air = Blocks.AIR.defaultBlockState();
        // clear the old build (everything that could have been placed) before laying it again
        for (int x = FIELD_X0; x <= FIELD_X1; x++) {
            for (int z = -44; z <= ROAD_END; z++) {
                int top = z < Z_HILL ? 76 : TOP + VENUE_H + 4;
                for (int y = 60; y <= top; y++) set(level, x, y, z, air);
            }
        }
        // the lot: grass over dirt, long grass and a few flowers in it, worn bare round the truck; the road south out of it
        for (int x = -48; x <= 64; x++) {
            for (int z = -44; z <= LOT_END; z++) {
                double dRoad = Math.abs(x + 0.5 - ROAD_X);
                set(level, x, 61, z, Blocks.DIRT.defaultBlockState());
                set(level, x, 62, z, Blocks.DIRT.defaultBlockState());
                if (dRoad < 2.2 && z > 1) {
                    set(level, x, 63, z, (rnd.nextInt(7) == 0 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState());
                    continue;
                }
                boolean worn = x >= -3 && x <= 18 && z >= -4 && z <= 13;
                set(level, x, 63, z, (worn && rnd.nextInt(3) == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState());
                if (worn) continue;
                int r = rnd.nextInt(100);
                if (r < 26) set(level, x, 64, z, Blocks.GRASS.defaultBlockState());
                else if (r < 28) set(level, x, 64, z, Blocks.FERN.defaultBlockState());
                else if (r == 28) set(level, x, 64, z, Blocks.DANDELION.defaultBlockState());
            }
        }
        road(level, rnd);
        truck(level);
        ofrenda(level);
        // two fence posts at the lot's edge, the papel picado strung from the awning to them (drawn by the scene)
        for (int[] p : POSTS) {
            for (int y = 64; y <= 67; y++) set(level, p[0], y, p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
        }
    }

    /** Act II's road set ({@link #roadPieces}), long grass and flowers on its fields. */
    private static void road(ServerLevel level, RandomSource rnd) {
        for (Piece p : roadPieces()) {
            // a block, or a block with its state: minecraft:chest[facing=east]
            String id = p.block(), props = "";
            int br = id.indexOf('[');
            if (br >= 0) {
                props = id.substring(br + 1, id.length() - 1);
                id = id.substring(0, br);
            }
            Block b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(id));
            BlockState st = b.defaultBlockState();
            for (String kv : props.split(",")) {
                if (kv.isBlank()) continue;
                String[] a = kv.split("=");
                var pr = b.getStateDefinition().getProperty(a[0].trim());
                if (pr != null) st = with(st, pr, a[1].trim());
            }
            if (st.hasProperty(BlockStateProperties.PERSISTENT)) st = st.setValue(BlockStateProperties.PERSISTENT, true);
            for (int x = p.x0(); x <= p.x1(); x++)
                for (int y = p.y0(); y <= p.y1(); y++)
                    for (int z = p.z0(); z <= p.z1(); z++) set(level, x, y, z, st);
        }
        for (int x = FIELD_X0; x <= FIELD_X1; x++) {
            for (int z = LOT_END + 1; z < Z_CREST + 40; z++) {
                if (x >= ROAD_X0 - 1 && x <= ROAD_X1 + 1) continue;
                int top = (int) Math.round(ground(z + 0.5));
                if (!level.getBlockState(new BlockPos(x, top - 1, z)).is(Blocks.GRASS_BLOCK) || !level.getBlockState(new BlockPos(x, top, z)).isAir()) continue;
                int r = rnd.nextInt(100);
                if (r < 24) set(level, x, top, z, Blocks.GRASS.defaultBlockState());
                else if (r < 26) set(level, x, top, z, Blocks.FERN.defaultBlockState());
                else if (r == 26) set(level, x, top, z, Blocks.POPPY.defaultBlockState());
            }
        }
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p, String v) {
        return p.getValue(v).map(x -> s.setValue(p, x)).orElse(s);
    }

    /** The fence posts the papel picado runs to, from the awning. */
    public static final int[][] POSTS = {{0, 13}, {9, 13}};

    private static void truck(ServerLevel level) {
        var template = level.getStructureManager().get(TacoTruck.TEMPLATE);
        if (template.isEmpty()) {
            PaponMod.LOG.error("[finale] the Taco Truck template is missing");
            return;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.NONE).setMirror(Mirror.NONE).setIgnoreEntities(true);
        template.get().placeInWorld(level, TRUCK, TRUCK, settings, level.getRandom(), Block.UPDATE_CLIENTS);
        // closed for the night: the shutters down over the window, the griddle and the smokers out
        BlockState shutter = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.NORTH)
                .setValue(TrapDoorBlock.OPEN, true);
        for (int x = 2; x <= 6; x++) {
            for (int y = 2; y <= 3; y++) set(level, TRUCK.getX() + x, TRUCK.getY() + y, TRUCK.getZ() + 6, shutter);
        }
        BlockPos griddle = TRUCK.offset(3, 1, 1);
        BlockState g = level.getBlockState(griddle);
        if (g.hasProperty(BlockStateProperties.LIT)) set(level, griddle.getX(), griddle.getY(), griddle.getZ(), g.setValue(BlockStateProperties.LIT, false));
        for (int x : new int[]{2, 4}) {
            BlockPos p = TRUCK.offset(x, 1, 1);
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(BlockStateProperties.LIT)) set(level, p.getX(), p.getY(), p.getZ(), s.setValue(BlockStateProperties.LIT, false));
        }
    }

    /** Where the altar's candlelight comes from, off the truck's corner. */
    private static final int[][] CANDLES = {{3, 1, 8}, {6, 1, 8}, {4, 0, 10}};

    private static void ofrenda(ServerLevel level) {
        int ox = TRUCK.getX(), oy = TRUCK.getY(), oz = TRUCK.getZ();
        // orange flowers either side of the altar and in front of it (2026-12-17, the user: "what are those random orange blocks": the
        // phase-four marigold block is a full cube; these are flowers)
        int[][] at = {{0, 7}, {0, 8}, {9, 7}, {9, 8}, {1, 10}, {8, 10}, {3, 11}};
        for (int i = 0; i < at.length; i++)
            set(level, ox + at[i][0], oy, oz + at[i][1], (i % 2 == 0 ? Blocks.TORCHFLOWER : Blocks.ORANGE_TULIP).defaultBlockState());
        // the candlelight the altar's candles are drawn giving (unseen light blocks round it)
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 11);
        for (int[] p : CANDLES) set(level, ox + p[0], oy + p[1], oz + p[2], light);
    }
}
