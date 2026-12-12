package io.github.ahia010.otd.generator.spawn;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NaturalDungeonBiomePolicyTest {

    @Test
    void preservesExactIdentifierMatching() {
        Set<String> exclusions = Set.of("minecraft:deep_ocean", "minecraft:badlands");

        assertTrue(NaturalDungeonBiomePolicy.isExcluded(exclusions, "minecraft:deep_ocean"));
        assertFalse(NaturalDungeonBiomePolicy.isExcluded(exclusions, "minecraft:ocean"));
        assertFalse(NaturalDungeonBiomePolicy.isExcluded(exclusions, "DEEP_OCEAN"));
        assertFalse(NaturalDungeonBiomePolicy.isExcluded(exclusions, "minecraft:Deep_Ocean"));
    }

    @Test
    void allowsEveryBiomeWhenExclusionSetIsEmpty() {
        assertFalse(NaturalDungeonBiomePolicy.isExcluded(Set.of(), "minecraft:plains"));
    }
}
