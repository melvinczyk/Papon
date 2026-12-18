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
    private static final int VERSION = 3;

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
    private static final int ROAD_END = 260;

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

    private static void set(ServerLevel level, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void build(ServerLevel level) {
        RandomSource rnd = RandomSource.create(7);
        BlockState air = Blocks.AIR.defaultBlockState();
        // clear the old build (everything that could have been placed) before laying it again
        for (int x = -48; x <= 64; x++) {
            for (int z = -44; z <= ROAD_END; z++) {
                boolean lot = z <= 88;
                boolean road = Math.abs(x + 0.5 - ROAD_X) < 6;
                if (!lot && !road) continue;
                for (int y = 60; y <= 76; y++) set(level, x, y, z, air);
            }
        }
        // the lot: grass over dirt, long grass and a few flowers in it, worn bare round the truck; the road south out of it
        for (int x = -48; x <= 64; x++) {
            for (int z = -44; z <= ROAD_END; z++) {
                double dRoad = Math.abs(x + 0.5 - ROAD_X);
                boolean lot = z <= 88;
                boolean road = dRoad < 6;
                if (!lot && !road) continue;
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
        truck(level);
        ofrenda(level);
        // two fence posts at the lot's edge, the papel picado strung from the awning to them (drawn by the scene)
        for (int[] p : POSTS) {
            for (int y = 64; y <= 67; y++) set(level, p[0], y, p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
        }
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

    private static void ofrenda(ServerLevel level) {
        int ox = TRUCK.getX(), oy = TRUCK.getY(), oz = TRUCK.getZ();
        // orange flowers either side of the altar and in front of it (2026-12-17, the user: "what are those random orange blocks": the
        // phase-four marigold block is a full cube; these are flowers)
        int[][] at = {{0, 7}, {0, 8}, {9, 7}, {9, 8}, {1, 10}, {8, 10}, {3, 11}};
        for (int i = 0; i < at.length; i++)
            set(level, ox + at[i][0], oy, oz + at[i][1], (i % 2 == 0 ? Blocks.TORCHFLOWER : Blocks.ORANGE_TULIP).defaultBlockState());
        // the candlelight the altar's candles are drawn giving (unseen light blocks round it)
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 11);
        for (int[] p : new int[][]{{3, 1, 8}, {6, 1, 8}, {4, 0, 10}}) set(level, ox + p[0], oy + p[1], oz + p[2], light);
    }
}
