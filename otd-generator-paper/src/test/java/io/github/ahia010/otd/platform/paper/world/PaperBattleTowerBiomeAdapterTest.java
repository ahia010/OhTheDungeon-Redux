package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperBattleTowerBiomeAdapterTest {

    @Test
    void mapsDesertKeyLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.SANDY), PaperBattleTowerBiomeAdapter.tagsByKey("desert"));
    }

    @Test
    void mapsFrozenRiverKeyLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.COLD, BattleTowerBiomeTag.SNOWY, BattleTowerBiomeTag.RIVER),
                PaperBattleTowerBiomeAdapter.tagsByKey("frozen_river"));
    }

    @Test
    void mapsMangroveSwampAndUnknownBiomeKeys() {
        assertEquals(Set.of(BattleTowerBiomeTag.WET), PaperBattleTowerBiomeAdapter.tagsByKey("mangrove_swamp"));
        assertTrue(PaperBattleTowerBiomeAdapter.tagsByKey(null).isEmpty());
        assertTrue(PaperBattleTowerBiomeAdapter.tagsByKey("future_biome").isEmpty());
    }
}
