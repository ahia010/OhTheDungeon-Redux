package io.github.ahia010.otd.generator.spawn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NaturalDungeonSpawnLocationTest {

    @Test
    void samplesSevenBlocksInsideChunkForPositiveAndNegativeCoordinates() {
        assertEquals(new NaturalDungeonSpawnLocation(7, 7),
                NaturalDungeonSpawnLocation.fromChunk(0, 0));
        assertEquals(new NaturalDungeonSpawnLocation(167, -249),
                NaturalDungeonSpawnLocation.fromChunk(10, -16));
        assertEquals(new NaturalDungeonSpawnLocation(-9, -25),
                NaturalDungeonSpawnLocation.fromChunk(-1, -2));
    }

    @Test
    void preservesLegacyIntegerOverflow() {
        assertEquals(new NaturalDungeonSpawnLocation(Integer.MIN_VALUE + 7, 7),
                NaturalDungeonSpawnLocation.fromChunk(Integer.MIN_VALUE / 16, 0));
    }
}
