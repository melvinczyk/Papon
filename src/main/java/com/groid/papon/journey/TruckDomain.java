package com.groid.papon.journey;

import com.groid.papon.PaponConfig;
import com.groid.papon.PaponMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Taco Truck's domain: a wide superflat field round the truck for as long as the fight may happen there, and the land
 * exactly as it was once it is over. Every block it changes is remembered (saved with the world, so a restart mid-fight
 * loses nothing). The truck itself, its lane and the van's pad are left out: they stay when the field goes.
 */
public class TruckDomain extends SavedData {
    private static final String NAME = "papon_truck_domain";
    /** No block updates and no drops: nothing flows in, falls or pops off while the land is being swapped. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final int MAX_FILL = 12;

    /** One block of the land that was changed: what was there (and its contents), and what was put. */
    private record Saved(BlockState was, CompoundTag contents, BlockState put) {}

    private static final class Domain {
        BlockPos center;
        final Map<BlockPos, Saved> blocks = new LinkedHashMap<>();
    }

    /** By the truck's ordering window. */
    private final Map<BlockPos, Domain> domains = new HashMap<>();

    public static TruckDomain get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(t -> load(level, t), TruckDomain::new, NAME);
    }

    /** Flattens the field round the truck of this line. Does nothing if it is already up. */
    public static void raise(ServerLevel level, TacoLine line) {
        TruckDomain data = get(level);
        int radius = PaponConfig.DOMAIN_RADIUS.get();
        if (radius <= 0 || data.domains.containsKey(line.window())) return;
        Domain d = new Domain();
        d.center = BlockPos.containing(line.slot(0).add(Vec3.atLowerCornerOf(line.out().getNormal()).scale(5.6)));
        int ground = line.window().getY();
        List<BoundingBox> keep = TacoTruck.footprint(level, line);
        BlockState air = Blocks.AIR.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = d.center.getX() - radius; x <= d.center.getX() + radius; x++) {
            for (int z = d.center.getZ() - radius; z <= d.center.getZ() + radius; z++) {
                int dx = x - d.center.getX(), dz = z - d.center.getZ();
                if (dx * dx + dz * dz > radius * radius || keeps(keep, x, z)) continue;
                level.getChunk(x >> 4, z >> 4);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top - 1; y >= ground; y--) data.set(level, d, p.set(x, y, z), air);
                data.set(level, d, p.set(x, ground - 1, z), grass);
                for (int y = ground - 2; y >= ground - 1 - MAX_FILL; y--) {
                    if (level.getBlockState(p.set(x, y, z)).isSolidRender(level, p)) break;
                    data.set(level, d, p, dirt);
                }
            }
        }
        data.domains.put(line.window(), d);
        data.setDirty();
        unbury(level, d.center, radius);
        PaponMod.LOG.info("Taco Truck domain raised at {} ({} blocks kept for later)", d.center, d.blocks.size());
    }

    /** Puts the land back as it was. Anything a player built in open air on the field is left standing. */
    public static void restore(ServerLevel level, TacoLine line) {
        TruckDomain data = get(level);
        Domain d = data.domains.remove(line.window());
        if (d == null) return;
        data.setDirty();
        // in the order they were taken: each column from the top down, so put them back from the other end
        List<Map.Entry<BlockPos, Saved>> all = new ArrayList<>(d.blocks.entrySet());
        for (int i = all.size() - 1; i >= 0; i--) {
            BlockPos pos = all.get(i).getKey();
            Saved s = all.get(i).getValue();
            level.getChunk(pos);
            BlockState now = level.getBlockState(pos);
            boolean ours = now.is(s.put().getBlock()) || now.canBeReplaced() || now.is(Blocks.DIRT) || now.is(Blocks.GRASS_BLOCK) || now.is(Blocks.DIRT_PATH);
            if (!ours) {
                if (s.was().isAir()) continue;
                Block.dropResources(now, level, pos, level.getBlockEntity(pos));
            }
            level.removeBlockEntity(pos);
            level.setBlock(pos, s.was(), FLAGS);
            if (s.contents() != null) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be != null) {
                    be.load(s.contents());
                    be.setChanged();
                    level.sendBlockUpdated(pos, s.was(), s.was(), Block.UPDATE_CLIENTS);
                }
            }
        }
        unbury(level, d.center, PaponConfig.DOMAIN_RADIUS.get());
        long off = all.stream().filter(e -> level.getBlockState(e.getKey()) != e.getValue().was()).count();
        PaponMod.LOG.info("Taco Truck domain at {} is gone, the land is back ({} blocks, {} not as they were)", d.center, all.size(), off);
    }

    private void set(ServerLevel level, Domain d, BlockPos pos, BlockState state) {
        BlockState was = level.getBlockState(pos);
        if (was == state || was.is(Blocks.BEDROCK)) return;
        BlockEntity be = level.getBlockEntity(pos);
        d.blocks.putIfAbsent(pos.immutable(), new Saved(was, be == null ? null : be.saveWithoutMetadata(), state));
        if (be != null) level.removeBlockEntity(pos);       // (its contents are in the record: a chest must not spill them)
        level.setBlock(pos, state, FLAGS);
    }

    private static boolean keeps(List<BoundingBox> keep, int x, int z) {
        for (BoundingBox b : keep) if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) return true;
        return false;
    }

    /** Whoever the change left inside the ground is stood on top of it. */
    private static void unbury(ServerLevel level, BlockPos center, int radius) {
        AABB area = new AABB(center).inflate(radius, 48, radius);
        for (Entity e : level.getEntities((Entity) null, area, e -> !e.noPhysics && !e.isPassenger())) {
            if (level.noCollision(e)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ());
            if (y > e.getY()) e.teleportTo(e.getX(), y, e.getZ());
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        domains.forEach((window, d) -> {
            CompoundTag t = new CompoundTag();
            t.put("Window", NbtUtils.writeBlockPos(window));
            t.put("Center", NbtUtils.writeBlockPos(d.center));
            Map<BlockState, Integer> palette = new LinkedHashMap<>();
            long[] at = new long[d.blocks.size()];
            int[] was = new int[at.length], put = new int[at.length];
            ListTag contents = new ListTag();
            int i = 0;
            for (var e : d.blocks.entrySet()) {
                at[i] = e.getKey().asLong();
                was[i] = palette.computeIfAbsent(e.getValue().was(), k -> palette.size());
                put[i] = palette.computeIfAbsent(e.getValue().put(), k -> palette.size());
                if (e.getValue().contents() != null) {
                    CompoundTag c = new CompoundTag();
                    c.putInt("I", i);
                    c.put("Tag", e.getValue().contents());
                    contents.add(c);
                }
                i++;
            }
            ListTag states = new ListTag();
            palette.keySet().forEach(s -> states.add(NbtUtils.writeBlockState(s)));
            t.put("Palette", states);
            t.putLongArray("At", at);
            t.putIntArray("Was", was);
            t.putIntArray("Put", put);
            t.put("Contents", contents);
            list.add(t);
        });
        tag.put("Domains", list);
        return tag;
    }

    private static TruckDomain load(ServerLevel level, CompoundTag tag) {
        HolderLookup<Block> blocks = level.holderLookup(Registries.BLOCK);
        TruckDomain data = new TruckDomain();
        for (Tag e : tag.getList("Domains", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            Domain d = new Domain();
            d.center = NbtUtils.readBlockPos(t.getCompound("Center"));
            List<BlockState> palette = new ArrayList<>();
            for (Tag s : t.getList("Palette", Tag.TAG_COMPOUND)) palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) s));
            Map<Integer, CompoundTag> contents = new HashMap<>();
            for (Tag c : t.getList("Contents", Tag.TAG_COMPOUND)) contents.put(((CompoundTag) c).getInt("I"), ((CompoundTag) c).getCompound("Tag"));
            long[] at = t.getLongArray("At");
            int[] was = t.getIntArray("Was"), put = t.getIntArray("Put");
            for (int i = 0; i < at.length; i++) d.blocks.put(BlockPos.of(at[i]), new Saved(palette.get(was[i]), contents.get(i), palette.get(put[i])));
            data.domains.put(NbtUtils.readBlockPos(t.getCompound("Window")), d);
        }
        return data;
    }
}
