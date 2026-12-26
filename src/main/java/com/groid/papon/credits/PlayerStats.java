package com.groid.papon.credits;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.FriendlyByteBuf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * One player's numbers in the credits, from the game's own counters ({@code <world>/stats/<uuid>.json}) and Groid World's boss ledger
 * ({@code <server>/groid/stats.json}). {@code ticks} under 0: they have never played here; {@code bosses} under 0: no ledger.
 */
public record PlayerStats(String name, long ticks, long deaths, String killer, long mobs, long bosses, long damage, long cm) {
    public static PlayerStats load(String name, String uuid, Path stats, Path ledger) {
        JsonObject all = object(json(stats.resolve(uuid + ".json")), "stats");
        JsonObject custom = object(all, "minecraft:custom");
        String killer = "";
        long most = 0, cm = 0;
        for (Map.Entry<String, com.google.gson.JsonElement> e : object(all, "minecraft:killed_by").entrySet()) {
            if (e.getValue().getAsLong() > most) { most = e.getValue().getAsLong(); killer = e.getKey(); }
        }
        for (Map.Entry<String, com.google.gson.JsonElement> e : custom.entrySet()) { if (e.getKey().endsWith("_one_cm")) cm += e.getValue().getAsLong(); }
        JsonObject boss = object(object(json(ledger), "players"), uuid);
        return new PlayerStats(name, custom.has("minecraft:play_time") ? number(custom, "minecraft:play_time") : -1, number(custom, "minecraft:deaths"), killer,
                number(custom, "minecraft:mob_kills"), boss.has("kills") ? number(boss, "kills") : -1, number(custom, "minecraft:damage_dealt"), cm);
    }

    /** What is in {@code file}, or nothing if it is missing or broken: the credits roll all the same. */
    private static JsonObject json(Path file) {
        if (!Files.isRegularFile(file)) return new JsonObject();
        try (var in = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            com.groid.papon.PaponMod.LOG.warn("[credits] {} cannot be read", file, e);
            return new JsonObject();
        }
    }

    private static JsonObject object(JsonObject in, String key) { return in.has(key) && in.get(key).isJsonObject() ? in.getAsJsonObject(key) : new JsonObject(); }

    private static long number(JsonObject in, String key) { return in.has(key) ? in.get(key).getAsLong() : 0; }

    public void write(FriendlyByteBuf b) {
        b.writeUtf(name);
        b.writeVarLong(ticks);
        b.writeVarLong(deaths);
        b.writeUtf(killer);
        b.writeVarLong(mobs);
        b.writeVarLong(bosses);
        b.writeVarLong(damage);
        b.writeVarLong(cm);
    }

    public static PlayerStats read(FriendlyByteBuf b) {
        return new PlayerStats(b.readUtf(), b.readVarLong(), b.readVarLong(), b.readUtf(), b.readVarLong(), b.readVarLong(), b.readVarLong(), b.readVarLong());
    }
}
