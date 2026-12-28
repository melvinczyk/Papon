package com.groid.papon.journey;

import com.groid.papon.PaponConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Picks where the "nearest Taco Truck" is. The truck does not exist yet; it is built when he
 * gets there (see TacoTruck). The site is chosen from the generator's biome map without loading
 * a single chunk: the site is in open, flat country (plains, savanna and the like: the biome tag
 * papon:taco_truck; 2026-12-28, the user) on ground the generator says is level, and of those on
 * a ring the one with the least ocean and river on the straight line to it wins.
 */
public final class JourneyPlanner {
    private static final int CANDIDATES = 48;
    /** Places looked at for flat country on the ring asked for, and again on each wider one (the biome map alone: quick). */
    private static final int LOOKS = 600, WIDER = 6;
    private static final int LINE_SAMPLES = 24;

    private JourneyPlanner() {}

    public static BlockPos pickDestination(ServerLevel level, BlockPos from, RandomSource random) {
        int min = PaponConfig.JOURNEY_MIN_DISTANCE.get();
        int max = Math.max(min, PaponConfig.JOURNEY_MAX_DISTANCE.get());

        if (PaponConfig.REUSE_EXISTING_TRUCKS.get()) {
            BlockPos nearest = null;
            double best = (double) max * max;
            for (BlockPos t : JourneyData.get(level).trucks()) {
                if (!isFlatOnMap(level, t.getX(), t.getZ())) continue;          // (one from before he was particular about it)
                double d = horizontalDistSqr(from, t);
                if (d < best) {
                    best = d;
                    nearest = t;
                }
            }
            if (nearest != null) return nearest;
        }

        // the ring asked for first; a little farther out, and again, only when there is no such country on it
        for (int wide = 0; wide < WIDER; wide++) {
            int near = wide == 0 ? min : max + (wide - 1) * 400, far = wide == 0 ? max : max + wide * 400;
            List<BlockPos> sites = new ArrayList<>();
            for (int i = 0; i < LOOKS && sites.size() < CANDIDATES; i++) {
                BlockPos p = onRing(level, from, near, far, random);
                if (p != null && isFlatOnMap(level, p.getX(), p.getZ())) sites.add(p);
            }
            sites.sort(Comparator.comparingDouble(p -> lineScore(level, from, p)));
            BlockPos dry = null;
            for (int i = 0; i < Math.min(12, sites.size()); i++) {
                BlockPos p = sites.get(i);
                if (isLevelGround(level, p.getX(), p.getZ())) return p;
                if (dry == null) dry = p;
            }
            if (dry != null && wide > 1) return dry;
        }

        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < CANDIDATES; i++) {
            BlockPos p = onRing(level, from, min, max, random);
            if (p == null) continue;
            double score = random.nextDouble() + lineScore(level, from, p) + (isInlandOnMap(level, p.getX(), p.getZ()) ? 0 : 1000);
            if (score < bestScore) {
                bestScore = score;
                best = p;
            }
        }
        if (best == null) {
            // Everything was outside the world border: walk inward instead.
            best = new BlockPos(Mth.floor(from.getX() * 0.5), level.getSeaLevel(), Mth.floor(from.getZ() * 0.5));
        }
        return best;
    }

    @Nullable
    private static BlockPos onRing(ServerLevel level, BlockPos from, int min, int max, RandomSource random) {
        double angle = random.nextDouble() * Mth.TWO_PI, dist = min + random.nextDouble() * (max - min);
        BlockPos p = new BlockPos(from.getX() + (int) Math.round(Math.cos(angle) * dist), level.getSeaLevel(), from.getZ() + (int) Math.round(Math.sin(angle) * dist));
        return level.getWorldBorder().isWithinBounds(p) ? p : null;
    }

    /** What is in his way on the straight line there: water most of all, and mountains. */
    private static double lineScore(ServerLevel level, BlockPos from, BlockPos to) {
        double score = 0;
        for (int k = 1; k <= LINE_SAMPLES; k++) {
            double f = (double) k / LINE_SAMPLES;
            Holder<Biome> b = Terrain.generatedBiome(level, Mth.floor(Mth.lerp(f, from.getX(), to.getX())), Mth.floor(Mth.lerp(f, from.getZ(), to.getZ())));
            if (Terrain.isWetBiome(b)) score += 10;
            else if (b.is(BiomeTags.IS_MOUNTAIN)) score += 3;
        }
        return score;
    }

    /** Open, flat country on the biome map, for ~48 blocks in every direction. */
    public static boolean isFlatOnMap(ServerLevel level, int x, int z) {
        if (!Terrain.isFlatBiome(Terrain.generatedBiome(level, x, z))) return false;
        for (int i = 0; i < 8; i++) {
            double a = i * Mth.TWO_PI / 8;
            for (int r : new int[]{24, 48}) if (!Terrain.isFlatBiome(Terrain.generatedBiome(level, x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r)))) return false;
        }
        return true;
    }

    /** The land itself, as the generator will make it (no chunk is loaded): dry, and level enough to fight on 32 blocks round. */
    public static boolean isLevelGround(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            double a = i * Mth.TWO_PI / 8, r = i == 8 ? 0 : i % 2 == 0 ? 32 : 20;
            int y = source.getGenerator().getBaseHeight(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r), Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState());
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        return high - low <= 6 && low >= level.getSeaLevel();
    }

    /** Land on the biome map, with no sea, river or beach within ~48 blocks in any direction. */
    public static boolean isInlandOnMap(ServerLevel level, int x, int z) {
        if (Terrain.isShoreBiome(Terrain.generatedBiome(level, x, z))) return false;
        for (int i = 0; i < 8; i++) {
            double a = i * Mth.TWO_PI / 8;
            for (int r : new int[]{24, 48}) {
                if (Terrain.isShoreBiome(Terrain.generatedBiome(level, x + (int) (Math.cos(a) * r),
                        z + (int) (Math.sin(a) * r)))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Nearest flat country to {@code around} on the biome map (any inland ground if there is none), searching outward ring by ring;
     * among equally near rings it prefers the side facing {@code from} (where he is coming from).
     */
    public static BlockPos nearestInland(ServerLevel level, BlockPos around, BlockPos from) {
        BlockPos flat = nearest(level, around, from, true);
        return flat != null ? flat : java.util.Objects.requireNonNullElse(nearest(level, around, from, false), from);
    }

    @Nullable
    private static BlockPos nearest(ServerLevel level, BlockPos around, BlockPos from, boolean flat) {
        double toward = Math.atan2(from.getZ() - around.getZ(), from.getX() - around.getX());
        for (int r = 32; r <= 1024; r += 32) {
            int steps = Math.max(16, r / 8);
            for (int k = 0; k < steps; k++) {
                // alternate either side of the "toward him" bearing, nearest angle first
                int n = (k + 1) / 2 * (k % 2 == 0 ? 1 : -1);
                double a = toward + n * Mth.TWO_PI / steps;
                int x = around.getX() + (int) Math.round(Math.cos(a) * r);
                int z = around.getZ() + (int) Math.round(Math.sin(a) * r);
                if (level.getWorldBorder().isWithinBounds(x, z) && (flat ? isFlatOnMap(level, x, z) : isInlandOnMap(level, x, z))) { return new BlockPos(x, level.getSeaLevel(), z); }
            }
        }
        return null;
    }

    public static double horizontalDistSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }
}
