package com.groid.papon.fight;

import com.google.gson.Gson;
import com.groid.papon.boss.Coliseum;
import com.groid.papon.registry.ModBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The two coliseums as block lists for tools/fight_draw.py, from the plan the game builds them by (Coliseum.offline), with no game: the mod's
 * blocks are made here as its registry would. Out: build/fight/set_papa.json, set_muertos.json ({palette, blocks: x y z state ..., flags}).
 */
final class FightSets {
    private FightSets() {}

    /** The registries, the mod's blocks in them. */
    static void boot() throws Exception {
        SharedConstants.tryDetectVersion();
        try { Bootstrap.bootStrap(); } catch (Throwable e) { /* Forge's network, last of all, wants its launcher: the blocks are there by then */ }
        register();
    }

    public static void main(String[] args) throws Exception {
        boot();
        for (boolean dead : new boolean[]{false, true}) {
            Map<String, Integer> palette = new LinkedHashMap<>();
            List<Integer> out = new ArrayList<>();
            List<double[]> flags = new ArrayList<>();
            for (long[] b : plan(dead)) {
                BlockState s = Block.BLOCK_STATE_REGISTRY.byId((int) b[1]);
                String n = name(s);
                if (barrier(b)) continue;
                BlockPos p = BlockPos.of(b[0]);
                out.addAll(List.of(p.getX(), p.getY(), p.getZ(), palette.computeIfAbsent(n, k -> palette.size())));
                if (b.length > 3) flags.add(new double[]{p.getX(), p.getY(), p.getZ(), b[2], Double.longBitsToDouble(b[3])});
            }
            Path to = Path.of("build/fight", dead ? "set_muertos.json" : "set_papa.json");
            Files.createDirectories(to.getParent());
            Files.writeString(to, new Gson().toJson(Map.of("palette", palette.keySet(), "blocks", out, "flags", flags, "at", List.of(-0.5, 0, -0.5))));
            System.out.println(to + ": " + out.size() / 4 + " blocks, " + palette.size() + " kinds, " + flags.size() + " flags and lamps");
        }
        truck();
        System.exit(0);
    }

    /** Its blocks round 0 0 0, with no world. */
    @SuppressWarnings("unchecked")
    static List<long[]> plan(boolean dead) throws Exception {
        var blocks = Coliseum.class.getDeclaredMethod("blocks");
        blocks.setAccessible(true);
        return (List<long[]>) blocks.invoke(coliseum(dead));
    }

    static Coliseum coliseum(boolean dead) throws Exception {
        int k = dead ? Coliseum.DEAD_SCALE : 1;
        var make = Coliseum.class.getDeclaredConstructor(BlockPos.class, net.minecraft.world.phys.Vec3.class, int.class, int.class, boolean.class);
        make.setAccessible(true);
        return (Coliseum) (make.newInstance(BlockPos.ZERO, net.minecraft.world.phys.Vec3.ZERO, Coliseum.A * k, Coliseum.B * k, dead));
    }

    /** The truck as its structure file has it, its window at 0 0 0 facing +z (as FightSim's). */
    private static void truck() throws Exception {
        net.minecraft.nbt.CompoundTag t = net.minecraft.nbt.NbtIo.readCompressed(FightSets.class.getResourceAsStream("/data/papon/structures/taco_truck.nbt"));
        List<String> palette = new ArrayList<>();
        for (net.minecraft.nbt.Tag x : t.getList("palette", 10)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) x, p = c.getCompound("Properties");
            palette.add(c.getString("Name") + (p.isEmpty() ? "" : "{" + String.join(", ", p.getAllKeys().stream().map(k -> k + "=" + p.getString(k)).toList()) + "}"));
        }
        List<Integer> out = new ArrayList<>();
        for (net.minecraft.nbt.Tag x : t.getList("blocks", 10)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) x;
            net.minecraft.nbt.ListTag p = c.getList("pos", 3);
            if (!palette.get(c.getInt("state")).endsWith("air")) out.addAll(List.of(p.getInt(0), p.getInt(1), p.getInt(2), c.getInt("state")));
        }
        Files.writeString(Path.of("build/fight/set_truck.json"), new Gson().toJson(Map.of("palette", palette, "blocks", out, "flags", List.of(), "at", List.of(-4.5, 0, -7.5))));
    }

    /** The players' railing: nothing to a camera, nothing to see. */
    static boolean barrier(long[] b) { return name(Block.BLOCK_STATE_REGISTRY.byId((int) b[1])).equals("papon:arena_barrier"); }

    private static final Map<Block, String> NAMES = new IdentityHashMap<>();

    private static String name(BlockState s) {
        StringBuilder b = new StringBuilder(NAMES.getOrDefault(s.getBlock(), String.valueOf(BuiltInRegistries.BLOCK.getKey(s.getBlock()))));
        if (!s.getValues().isEmpty()) b.append('{').append(String.join(", ", s.getValues().entrySet().stream().map(e -> e.getKey().getName() + "=" + value(e.getValue())).toList())).append('}');
        return b.toString();
    }

    private static String value(Object v) { return v instanceof net.minecraft.util.StringRepresentable r ? r.getSerializedName() : String.valueOf(v); }

    @SuppressWarnings("unchecked")
    private static void register() throws Exception {
        // the block registry takes no new block once it is frozen: opened again, for this run only
        for (Class<?> c = BuiltInRegistries.BLOCK.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                if (f.getName().equals("unregisteredIntrusiveHolders") && f.get(BuiltInRegistries.BLOCK) == null) f.set(BuiltInRegistries.BLOCK, new IdentityHashMap<>());
                if (f.getName().equals("frozen") || f.getName().equals("locked")) f.setBoolean(BuiltInRegistries.BLOCK, false);
            }
        }
        Field entries = DeferredRegister.class.getDeclaredField("entries"), value = RegistryObject.class.getDeclaredField("value");
        entries.setAccessible(true);
        value.setAccessible(true);
        for (Map.Entry<RegistryObject<Block>, Supplier<Block>> e : ((Map<RegistryObject<Block>, Supplier<Block>>) entries.get(ModBlocks.REGISTRY)).entrySet()) {
            Block b = e.getValue().get();
            value.set(e.getKey(), b);
            NAMES.put(b, e.getKey().getId().toString());
            for (BlockState s : b.getStateDefinition().getPossibleStates()) Block.BLOCK_STATE_REGISTRY.add(s);
        }
    }
}
