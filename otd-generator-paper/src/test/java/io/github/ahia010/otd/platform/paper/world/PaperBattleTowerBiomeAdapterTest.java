package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperBattleTowerBiomeAdapterTest {

    @Test
    void mapsDesertKeyLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.SANDY), PaperBattleTowerBiomeAdapter.tags("desert"));
    }

    @Test
    void mapsFrozenRiverKeyLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.COLD, BattleTowerBiomeTag.SNOWY, BattleTowerBiomeTag.RIVER),
                PaperBattleTowerBiomeAdapter.tags("frozen_river"));
    }

    @Test
    void mapsMangroveSwampAndUnknownBiomeKeys() {
        assertEquals(Set.of(BattleTowerBiomeTag.WET), PaperBattleTowerBiomeAdapter.tags("mangrove_swamp"));
        assertTrue(PaperBattleTowerBiomeAdapter.tags(null).isEmpty());
        assertTrue(PaperBattleTowerBiomeAdapter.tags("future_biome").isEmpty());
    }
}
