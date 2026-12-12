package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BattleTowerSpawnLocationTest {

    @Test
    void samplesTheLegacyOffsetWithinEachChunk() {
        assertEquals(new BattleTowerSpawnLocation(7, 7),
                BattleTowerSpawnLocation.fromChunk(0, 0));
        assertEquals(new BattleTowerSpawnLocation(23, 39),
                BattleTowerSpawnLocation.fromChunk(1, 2));
    }

    @Test
    void preservesNegativeChunkCoordinates() {
        assertEquals(new BattleTowerSpawnLocation(-9, -25),
                BattleTowerSpawnLocation.fromChunk(-1, -2));
    }

    @Test
    void preservesLegacyIntegerOverflow() {
        int chunkX = Integer.MAX_VALUE;
        int expectedX = chunkX * 16 + 7;
        assertEquals(expectedX,
                BattleTowerSpawnLocation.fromChunk(chunkX, Integer.MIN_VALUE).x());
    }
}
