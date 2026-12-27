package com.groid.papon.journey;

import com.groid.papon.PaponMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Taco Truck. Never part of world generation: it is placed from
 * data/papon/structures/taco_truck.nbt only when a Wandering Papon arrives (or by /papon).
 *
 * The template is authored with its serving window on the +Z side. {@link #WINDOW} is the
 * ordering spot, the ground cell right in front of the counter, and is what gets pinned to the
 * requested window position. {@link #VENDOR} is the floor cell the Papon working the window
 * stands on, {@link #GRIDDLE} the stove behind him. To replace the truck, save a new build with
 * a structure block as papon:taco_truck, window on the south side, and update these three.
 *
 * The line runs straight out from the window; {@link #place} levels a lane for it too.
 */
public final class TacoTruck {
    public static final ResourceLocation TEMPLATE = PaponMod.id("taco_truck");
    /** Template-local ordering spot, in front of the counter. */
    private static final BlockPos WINDOW = new BlockPos(4, 0, 7);
    /** Template-local cell the vendor stands in (feet), behind the counter. */
    private static final BlockPos VENDOR = new BlockPos(4, 1, 4);
    /** Template-local griddle (campfire) at the back of the kitchen. */
    private static final BlockPos GRIDDLE = new BlockPos(3, 1, 1);
    /** Gerbin's spots, template-local: at the prep counter (facing west) and at the sink (facing east). */
    private static final BlockPos GERBIN_CHOP = new BlockPos(2, 1, 2);
    private static final BlockPos GERBIN_SINK = new BlockPos(5, 1, 2);
    /** Up at the counter, beside the cook. */
    private static final BlockPos GERBIN_COUNTER = new BlockPos(2, 1, 5);
    /** Where Chef Papon's van is parked, beside the cab, nose toward the window side. */
    private static final Vec3 PARKING = new Vec3(13.5, 0, 3.5);
    /** Headroom cleared above the footprint before placing, so trees and tall grass do not poke through. */
    private static final int CLEAR_ABOVE = 4;
    private static final int MAX_FILL_BELOW = 8;

    private TacoTruck() {}

    /** Where a placed truck put things. */
    public record Placement(BoundingBox box, TacoLine line, Vec3 vendorPos, float vendorYaw, Vec3 griddle) {}

    /**
     * Places the truck with its ordering spot at {@code window} and the window facing
     * {@code out}, and levels a lane {@code laneLength} blocks long for the line. Returns empty if
     * the template is missing.
     */
    public static Optional<Placement> place(ServerLevel level, BlockPos window, Direction out, int laneLength) {
        Optional<StructureTemplate> found = level.getStructureManager().get(TEMPLATE);
        if (found.isEmpty()) {
            PaponMod.LOG.error("Taco Truck template {} is missing", TEMPLATE);
            return Optional.empty();
        }
        StructureTemplate template = found.get();
        Rotation rotation = rotationFacing(out);
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE)
                .setIgnoreEntities(true);

        BlockPos origin = window.subtract(StructureTemplate.calculateRelativePosition(settings, WINDOW));
        BoundingBox box = template.getBoundingBox(settings, origin);
        TacoLine line = new TacoLine(window.immutable(), out);

        prepareGround(level, box, window.getY());
        prepareLane(level, line, laneLength);
        template.placeInWorld(level, origin, origin, settings, level.getRandom(), Block.UPDATE_ALL);

        BlockPos vendorCell = origin.offset(StructureTemplate.calculateRelativePosition(settings, VENDOR));
        Vec3 vendorPos = Vec3.atBottomCenterOf(vendorCell).add(out.getStepX() * 0.4, 0, out.getStepZ() * 0.4);
        BlockPos griddleCell = origin.offset(StructureTemplate.calculateRelativePosition(settings, GRIDDLE));

        prepareParking(level, line);
        arrivalEffects(level, box, line, laneLength);
        PaponMod.LOG.info("Taco Truck placed at {}, window {} facing {}", origin, window, out);
        return Optional.of(new Placement(box, line, vendorPos, out.toYRot(), Vec3.atCenterOf(griddleCell)));
    }

    /** Rotation that turns the template's +Z (south) window to face {@code dir}. */
    private static Rotation rotationFacing(Direction dir) {
        for (Rotation r : Rotation.values()) { if (r.rotate(Direction.SOUTH) == dir) return r; }
        return Rotation.NONE;
    }

    /**
     * Of the four ways a truck could stand in front of {@code spot} (window {@code gap} blocks ahead,
     * truck beyond it), the one over the flattest, driest, loaded ground. {@code preferred} wins ties.
     */
    public static Direction bestFacing(ServerLevel level, BlockPos spot, Direction preferred, int gap) {
        Direction best = preferred;
        double bestScore = Double.MAX_VALUE;
        Direction d = preferred;
        for (int i = 0; i < 4; i++, d = d.getClockWise()) {
            double score = footprintScore(level, spot, d, gap) + (d == preferred ? 0 : 6);
            if (score < bestScore) {
                bestScore = score;
                best = d;
            }
        }
        return best;
    }

    private static double footprintScore(ServerLevel level, BlockPos spot, Direction ahead, int gap) {
        Direction side = ahead.getClockWise();
        double score = 0;
        for (int along = -3; along <= gap + 9; along += 2) {
            for (int lat = -6; lat <= 6; lat += 2) {
                int x = spot.getX() + ahead.getStepX() * along + side.getStepX() * lat;
                int z = spot.getZ() + ahead.getStepZ() * along + side.getStepZ() * lat;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    score += 40;
                    continue;
                }
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                score += Math.min(12, Math.abs(y - spot.getY()));
                if (level.getFluidState(new BlockPos(x, y - 1, z)).is(FluidTags.WATER)) score += 8;
            }
        }
        return score;
    }

    /** Levels the footprint (plus a one-block apron) to {@code groundY}: fills dips, clears above. */
    private static void prepareGround(ServerLevel level, BoundingBox box, int groundY) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) {
            for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) { levelColumn(level, x, z, groundY, box.maxY() + CLEAR_ABOVE, grass); }
        }
    }

    // ------------------------------------------------------------------ places in and around the truck

    /** A spot to stand and the way to face there. */
    public record Station(Vec3 pos, float yaw) {}

    /** The ground the truck keeps for itself (footprint, the line's lane, the van's pad): the domain goes round it. */
    static List<BoundingBox> footprint(ServerLevel level, TacoLine line) {
        List<BoundingBox> out = new ArrayList<>();
        level.getStructureManager().get(TEMPLATE).ifPresent(t -> {
            BoundingBox b = t.getBoundingBox(settingsFor(line), originOf(line));
            out.add(new BoundingBox(b.minX() - 1, b.minY(), b.minZ() - 1, b.maxX() + 1, b.maxY(), b.maxZ() + 1));
        });
        int lane = (int) Math.ceil((TacoTruckScene.customerCount() + 3) * TacoLine.SPACING) + 3;
        out.add(BoundingBox.fromCorners(line.window().relative(line.side(), -3), line.window().relative(line.out(), lane).relative(line.side(), 3)));
        out.add(BoundingBox.fromCorners(BlockPos.containing(toWorld(line, new Vec3(11.5, 0, -0.5))), BlockPos.containing(toWorld(line, new Vec3(16.5, 0, 8.5)))));
        return out;
    }

    private static StructurePlaceSettings settingsFor(TacoLine line) {
        return new StructurePlaceSettings().setRotation(rotationFacing(line.out())).setMirror(Mirror.NONE);
    }

    /** The template origin of the truck a line belongs to. */
    private static BlockPos originOf(TacoLine line) {
        return line.window().subtract(StructureTemplate.calculateRelativePosition(settingsFor(line), WINDOW));
    }

    /** A template-local point (block corner coordinates) in the world. */
    private static Vec3 toWorld(TacoLine line, Vec3 local) {
        StructurePlaceSettings settings = settingsFor(line);
        Vec3 rotated = StructureTemplate.transform(local, settings.getMirror(), settings.getRotation(), BlockPos.ZERO);
        return Vec3.atLowerCornerOf(originOf(line)).add(rotated);
    }

    private static Station station(TacoLine line, BlockPos cell, Direction facing, double lean) {
        Direction world = settingsFor(line).getRotation().rotate(facing);
        Vec3 at = toWorld(line, new Vec3(cell.getX() + 0.5 + facing.getStepX() * lean, cell.getY(),
                cell.getZ() + 0.5 + facing.getStepZ() * lean));
        return new Station(at, world.toYRot());
    }

    /** Gerbin at the prep counter. */
    public static Station gerbinChop(TacoLine line) {
        return station(line, GERBIN_CHOP, Direction.WEST, 0.1);
    }

    /** Gerbin at the sink. */
    public static Station gerbinSink(TacoLine line) {
        return station(line, GERBIN_SINK, Direction.EAST, 0.1);
    }

    /** Gerbin at the window, with something for you. */
    public static Station gerbinCounter(TacoLine line) { return station(line, GERBIN_COUNTER, Direction.SOUTH, 0); }

    /** The van's parking spot beside the cab. */
    public static Station parking(TacoLine line) {
        return new Station(toWorld(line, PARKING), line.out().toYRot());
    }

    /** Levels the pad beside the cab where the van parks. */
    private static void prepareParking(ServerLevel level, TacoLine line) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        int groundY = line.window().getY();
        for (int x = 11; x <= 16; x++) {
            for (int z = -1; z <= 8; z++) {
                Vec3 w = toWorld(line, new Vec3(x + 0.5, 0, z + 0.5));
                levelColumn(level, Mth.floor(w.x), Mth.floor(w.z), groundY, groundY + CLEAR_ABOVE, grass);
            }
        }
    }

    /** A flat strip for the line: a dirt path down the middle, grass for the walkway on one side of it and for whoever has to sleep there on the other. */
    private static void prepareLane(ServerLevel level, TacoLine line, int length) {
        Direction out = line.out();
        Direction side = line.side();
        BlockPos w = line.window();
        for (int along = 0; along <= length; along++) {
            for (int lat = -3; lat <= 3; lat++) {
                int x = w.getX() + out.getStepX() * along + side.getStepX() * lat;
                int z = w.getZ() + out.getStepZ() * along + side.getStepZ() * lat;
                BlockState top = lat == 0 && along >= 1 ? Blocks.DIRT_PATH.defaultBlockState()
                        : Blocks.GRASS_BLOCK.defaultBlockState();
                levelColumn(level, x, z, w.getY(), w.getY() + CLEAR_ABOVE, top);
            }
        }
    }

    private static void levelColumn(ServerLevel level, int x, int z, int groundY, int clearTo, BlockState top) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, groundY, z);
        for (int y = groundY; y <= clearTo; y++) {
            p.setY(y);
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        p.setY(groundY - 1);
        level.setBlock(p, top, Block.UPDATE_CLIENTS);
        for (int y = groundY - 2, n = 0; n < MAX_FILL_BELOW; y--, n++) {
            p.setY(y);
            BlockState s = level.getBlockState(p);
            if (s.isSolidRender(level, p)) break;
            level.setBlock(p, dirt, Block.UPDATE_CLIENTS);
        }
    }

    private static void arrivalEffects(ServerLevel level, BoundingBox box, TacoLine line, int laneLength) {
        Vec3i c = box.getCenter();
        for (int i = 0; i < 6; i++) {
            level.sendParticles(ParticleTypes.CLOUD, c.getX() + 0.5, box.minY() + 1 + i * 0.6, c.getZ() + 0.5,
                    40, box.getXSpan() * 0.3, 0.4, box.getZSpan() * 0.3, 0.02);
        }
        for (int i = 0; i <= laneLength; i += 2) {
            Vec3 s = line.slot(0).add(line.out().getStepX() * i, 0, line.out().getStepZ() * i);
            level.sendParticles(ParticleTypes.CLOUD, s.x, s.y + 0.8, s.z, 12, 0.6, 0.6, 0.6, 0.02);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.getX() + 0.5, box.minY() + 2, c.getZ() + 0.5,
                40, box.getXSpan() * 0.4, 1.5, box.getZSpan() * 0.4, 0.0);
        level.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(),
                SoundSource.NEUTRAL, 3.0F, 1.4F);
        level.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.NEUTRAL, 2.0F, 1.0F);
    }

    /** A truck already stands within {@code radius} of the spot. */
    @Nullable
    public static BlockPos existingNear(ServerLevel level, BlockPos spot, int radius) {
        for (BlockPos t : JourneyData.get(level).trucks()) { if (JourneyPlanner.horizontalDistSqr(t, spot) <= (double) radius * radius) return t; }
        return null;
    }
}
