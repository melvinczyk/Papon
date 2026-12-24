package com.groid.papon.credits;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The credits' numbers out of the game's counters and the boss ledger; a player with no file; pictures that fill the song. */
class PlayerStatsTest {
    @Test
    void readsCountersAndLedger(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("u1.json"), "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":72000,\"minecraft:deaths\":9,\"minecraft:mob_kills\":40,"
                + "\"minecraft:damage_dealt\":2000,\"minecraft:walk_one_cm\":150000,\"minecraft:horse_one_cm\":50000},\"minecraft:killed_by\":{\"minecraft:zombie\":2,\"cataclysm:ignis\":6}}}");
        Path ledger = Files.writeString(dir.resolve("stats.json"), "{\"players\":{\"u1\":{\"name\":\"A\",\"kills\":7}}}");
        assertEquals(new PlayerStats("A", 72000, 9, "cataclysm:ignis", 40, 7, 2000, 200000), PlayerStats.load("A", "u1", dir, ledger));
        assertEquals(new PlayerStats("B", -1, 0, "", 0, -1, 0, 0), PlayerStats.load("B", "u2", dir, dir.resolve("none.json")));
    }

    @Test
    void theLastPictureHasTheEnd() {
        assertEquals(2185, Credits.from(19));
        assertEquals(true, Credits.from(19) + 100 < Credits.LAST_OUT && Credits.BLACK < Credits.END);
    }
}
