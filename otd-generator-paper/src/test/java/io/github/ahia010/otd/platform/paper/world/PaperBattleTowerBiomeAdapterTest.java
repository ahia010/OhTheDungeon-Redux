package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import org.bukkit.block.Biome;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperBattleTowerBiomeAdapterTest {

    @Test
    void mapsDesertTagsLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.SANDY), PaperBattleTowerBiomeAdapter.tags(Biome.DESERT));
    }

    @Test
    void mapsFrozenRiverTagsLikeLegacyBiomeDictionary() {
        assertEquals(Set.of(BattleTowerBiomeTag.COLD, BattleTowerBiomeTag.SNOWY, BattleTowerBiomeTag.RIVER),
                PaperBattleTowerBiomeAdapter.tags(Biome.FROZEN_RIVER));
    }

    @Test
    void mapsMangroveSwampAndUnknownBiome() {
        assertEquals(Set.of(BattleTowerBiomeTag.WET), PaperBattleTowerBiomeAdapter.tags(Biome.MANGROVE_SWAMP));
        assertTrue(PaperBattleTowerBiomeAdapter.tags(null).isEmpty());
    }
}
