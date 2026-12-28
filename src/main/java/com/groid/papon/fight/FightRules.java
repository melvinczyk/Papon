package com.groid.papon.fight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.groid.papon.PaponMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The numbers of the fight, {@code config/papon-fight.json}: written with these the first time, read again within a few seconds of being changed (tune it while it runs).
 * Everything his blows are worth is written against {@code health}: 40 of it, so a 10 is a quarter of anybody.
 */
public final class FightRules {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** What everybody in the fight has of each attribute, exactly. Anything not named here or in {@link #leave} is what a player with nothing on has. */
    public Map<ResourceLocation, Double> stats = new LinkedHashMap<>();
    /** Attributes the fight does not touch (they decide nothing in it). */
    public Set<ResourceLocation> leave = new LinkedHashSet<>();
    /** His health. */
    public double bossHealth = 8000;
    /** What anybody's weapon does to him in a second of full swings, whatever the weapon is: a fast one a little at a time, a slow one all at once. */
    public double damagePerSecond = 22;
    /** The slowest and the fastest a weapon can be here, swings a second. */
    public double slowest = 0.7, fastest = 2.4;
    /** A jumping crit, against a plain swing. Also how far over damagePerSecond anybody can get with all of it together. */
    public double crit = 1.25;
    /** A full shot, against a second of swings. */
    public double shot = 0.8;
    /** Everything that is neither a swing nor a shot (spells, auras, thorns), against a second of swings; nothing at all beside a sword that is being swung: it is in the swing already. */
    public double other = 0.6;
    /** Each player on their feet after the first makes him this much tougher. */
    public double extraPlayer = 0.5;
    /** All healing together (food, potions, regeneration): so much a second, and so much at once after a while without. No lifesteal at all. */
    public double healPerSecond = 0.75, healAtOnce = 8;
    /** Absorption hearts, at most. */
    public double absorption = 8;
    /** The most of anybody's health that can go in a second and a half, whatever lands together: no combo kills from full. */
    public double mostAtOnce = 0.7;
    /** The most of it that any one blow of his can take. */
    public double mostABlow = 0.45;
    /** Taken off every blow of his, out of everybody's 40 health (2026-12-28, the user: "tone down the damage on everything by 2"). */
    public double easedBy = 2;
    /** How fast his attacks run, against how they were first made. */
    public double attackSpeed = 1.1;
    /** Whether charms (Curios) work in it. */
    public boolean charms = false;
    /** Seconds in the air after dying, while somebody else is still up. */
    public int returnSeconds = 30;

    private static FightRules rules = new FightRules();
    private static long stamp = Long.MIN_VALUE, checked;

    public FightRules() {
        stat("minecraft:generic.max_health", 40);
        stat("minecraft:generic.armor", 20);
        stat("minecraft:generic.armor_toughness", 8);
        stat("minecraft:generic.knockback_resistance", 0);
        stat("minecraft:generic.movement_speed", 0.12);
        stat("forge:entity_reach", 3);
        stat("forge:entity_gravity", 0.08);
        stat("forge:swim_speed", 1);
        stat("forge:step_height_addition", 0);
        for (String s : new String[]{"forge:block_reach", "forge:nametag_distance", "minecraft:generic.luck", "minecraft:generic.flying_speed",
                "minecraft:generic.follow_range", "attributeslib:experience_gained", "attributeslib:mining_speed", "skilltree:exp_per_minute", "skilltree:stealth", "opposing_force:experience_gain",
                "opposing_force:stealth", "cataclysm:charge_time", "cataclysm:eat_speed"}) leave.add(new ResourceLocation(s));
    }

    private void stat(String id, double v) { stats.put(new ResourceLocation(id), v); }

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("papon-fight.json"); }

    /** The numbers as they stand (the file looked at every three seconds). */
    public static FightRules get() {
        long now = System.currentTimeMillis();
        if (stamp != Long.MIN_VALUE && Math.abs(now - checked) < 3000) return rules;
        checked = now;
        Path f = file();
        try {
            if (!Files.exists(f)) {
                rules = new FightRules();
                Files.writeString(f, GSON.toJson(rules.write()));
                stamp = Files.getLastModifiedTime(f).toMillis();
                return rules;
            }
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == stamp) return rules;
            stamp = m;
            rules = read(GSON.fromJson(Files.readString(f), JsonObject.class));
            PaponMod.LOG.info("[fight] papon-fight.json read: health {}, {} a second from each, he has {}", rules.health(), rules.damagePerSecond, rules.bossHealth);
        } catch (Exception e) {
            if (stamp == Long.MIN_VALUE) stamp = 0;
            PaponMod.LOG.warn("[fight] {} could not be read ({}): the numbers stay as they were", f.getFileName(), e.toString());
        }
        return rules;
    }

    /** Everybody's health in it. */
    public double health() { return stats.getOrDefault(new ResourceLocation("minecraft:generic.max_health"), 40.0); }

    static FightRules read(JsonObject o) {
        FightRules r = new FightRules();
        if (o.has("player_stats")) {
            r.stats.clear();
            for (var e : o.getAsJsonObject("player_stats").entrySet()) {
                ResourceLocation id = ResourceLocation.tryParse(e.getKey());
                if (id != null) r.stats.put(id, e.getValue().getAsDouble());
            }
        }
        if (o.has("leave_alone")) {
            r.leave.clear();
            for (var e : o.getAsJsonArray("leave_alone")) {
                ResourceLocation id = ResourceLocation.tryParse(e.getAsString());
                if (id != null) r.leave.add(id);
            }
        }
        r.bossHealth = num(o, "boss_health", r.bossHealth);
        r.damagePerSecond = num(o, "damage_per_second", r.damagePerSecond);
        r.slowest = num(o, "slowest_weapon", r.slowest);
        r.fastest = Math.max(r.slowest, num(o, "fastest_weapon", r.fastest));
        r.crit = num(o, "crit", r.crit);
        r.shot = num(o, "full_shot", r.shot);
        r.other = num(o, "other_damage", r.other);
        r.extraPlayer = num(o, "each_extra_player", r.extraPlayer);
        r.healPerSecond = num(o, "healing_per_second", r.healPerSecond);
        r.healAtOnce = num(o, "healing_at_once", r.healAtOnce);
        r.absorption = num(o, "absorption", r.absorption);
        r.mostAtOnce = num(o, "most_lost_at_once", r.mostAtOnce);
        r.mostABlow = num(o, "most_lost_to_one_blow", r.mostABlow);
        r.easedBy = num(o, "damage_taken_off_each_blow", r.easedBy);
        r.attackSpeed = num(o, "attack_speed", r.attackSpeed);
        if (o.has("charms_work")) r.charms = o.get("charms_work").getAsBoolean();
        r.returnSeconds = (int) num(o, "return_seconds", r.returnSeconds);
        return r;
    }

    private static double num(JsonObject o, String k, double d) { return o.has(k) ? Math.max(0, o.get(k).getAsDouble()) : d; }

    JsonObject write() {
        JsonObject o = new JsonObject();
        o.addProperty("_help", "Chef Papon's fight: everybody in it has the same stats, whatever they wear. Read again a few seconds after it is saved. player_stats: attribute -> exactly how much of it "
                + "everybody has; leave_alone: attributes the fight does not touch; every other attribute is what a player with nothing on has. damage_per_second: what anybody's weapon does to him in a "
                + "second of full swings. crit: a jumping crit against a plain swing. full_shot: a full bow shot against a second of swings. other_damage: spells, auras and thorns "
                + "together, against a second of swings (nothing while the same player is swinging). each_extra_player: how much tougher he gets with each player on their feet after the first. damage_taken_off_each_blow: so much less from every blow of his (a small one still does 1). attack_speed: how fast most of his attacks run (1 to 1.5). healing: food, potions and regeneration together, a second and at once (there is no lifesteal). most_lost_at_once: the most of anybody's health that can go in 1.5 s. most_lost_to_one_blow: and to any one of his blows. charms_work: whether anything worn as a charm does anything. return_seconds: "
                + "how long somebody who died watches from the air while the others fight on.");
        JsonObject s = new JsonObject();
        stats.forEach((k, v) -> s.addProperty(k.toString(), v));
        o.add("player_stats", s);
        JsonArray l = new JsonArray();
        leave.forEach(k -> l.add(k.toString()));
        o.add("leave_alone", l);
        o.addProperty("boss_health", bossHealth);
        o.addProperty("damage_per_second", damagePerSecond);
        o.addProperty("slowest_weapon", slowest);
        o.addProperty("fastest_weapon", fastest);
        o.addProperty("crit", crit);
        o.addProperty("full_shot", shot);
        o.addProperty("other_damage", other);
        o.addProperty("each_extra_player", extraPlayer);
        o.addProperty("healing_per_second", healPerSecond);
        o.addProperty("healing_at_once", healAtOnce);
        o.addProperty("absorption", absorption);
        o.addProperty("most_lost_at_once", mostAtOnce);
        o.addProperty("most_lost_to_one_blow", mostABlow);
        o.addProperty("damage_taken_off_each_blow", easedBy);
        o.addProperty("attack_speed", attackSpeed);
        o.addProperty("charms_work", charms);
        o.addProperty("return_seconds", returnSeconds);
        return o;
    }
}
