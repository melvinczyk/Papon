package com.groid.papon.finale;

import com.groid.papon.PaponMod;
import com.groid.papon.journey.TacoTruck;
import com.groid.papon.registry.ModBlocks;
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
 * window as an ofrenda (three steps of planks: candles, marigolds, and on top his photo, the toque and the fake mustache: drawn by
 * the scene, finale/client/OfrendaScript), the old van parked beside the cab, and the road it leaves by, running south.
 */
public final class FinaleSet {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, PaponMod.id("finale"));
    /** Bumped whenever the build below changes. */
    private static final int VERSION = 1;

    /** The truck template's origin (its window then faces south, at x 4.5, z 7). */
    public static final BlockPos TRUCK = new BlockPos(0, 64, 0);
    /** The middle of the ofrenda's top step, on the ground: the scene's anchor. */
    public static final Vec3 ALTAR = new Vec3(4.5, 64, 7.5);
    /** Where the photo stands (its foot) and the top of the top step. */
    public static final Vec3 PHOTO = new Vec3(4.5, 66, 7.35);
    /** The second step's top, where the plate and the marigold are set down. */
    public static final double STEP2 = 65;
    /** The old van's parking spot beside the cab, nose to the south. */
    public static final Vec3 PARKING = new Vec3(13.5, 64, 3.5);
    /** The road out runs south down x = this. */
    public static final double ROAD_X = 13.5;
    private static final int ROAD_END = 260;

    private FinaleSet() {}

    @Nullable
    public static ServerLevel level(MinecraftServer server) { return server.getLevel(LEVEL); }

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
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState candles = ModBlocks.MUERTOS_CANDLES.get().defaultBlockState();
        BlockState marigold = ModBlocks.MUERTOS_MARIGOLD.get().defaultBlockState();
        int ox = TRUCK.getX(), oy = TRUCK.getY(), oz = TRUCK.getZ();
        // the top step, against the shutters: two high (his photo, the toque, the mustache: drawn)
        for (int x = 3; x <= 5; x++) {
            set(level, ox + x, oy, oz + 7, plank);
            set(level, ox + x, oy + 1, oz + 7, plank);
        }
        // the second step: candles at its ends (the plate and the marigold are set down on it in the scene)
        for (int x = 2; x <= 6; x++) set(level, ox + x, oy, oz + 8, plank);
        set(level, ox + 2, oy + 1, oz + 8, candles);
        set(level, ox + 6, oy + 1, oz + 8, candles);
        // the ground step: candles in a row, a white cloth between them, marigolds heaped at both ends
        for (int x = 1; x <= 7; x++) {
            boolean candle = x == 1 || x == 3 || x == 5 || x == 7;
            set(level, ox + x, oy, oz + 9, candle ? candles : Blocks.WHITE_CARPET.defaultBlockState());
        }
        for (int[] p : new int[][]{{1, 8}, {7, 8}, {0, 9}, {8, 9}, {1, 10}, {7, 10}}) set(level, ox + p[0], oy, oz + p[1], marigold);
        set(level, ox + 2, oy, oz + 10, Blocks.ORANGE_CARPET.defaultBlockState());
        set(level, ox + 6, oy, oz + 10, Blocks.ORANGE_CARPET.defaultBlockState());
        for (int x = 3; x <= 5; x++) set(level, ox + x, oy, oz + 10, Blocks.MAGENTA_CARPET.defaultBlockState());
    }

    /** The marigold a mourner sets down (on the second step, left of the plate). */
    public static final BlockPos LAID_MARIGOLD = TRUCK.offset(3, 1, 8);

    public static void layMarigold(ServerLevel level, boolean on) {
        level.setBlock(LAID_MARIGOLD, on ? Blocks.POTTED_ORANGE_TULIP.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }
}
