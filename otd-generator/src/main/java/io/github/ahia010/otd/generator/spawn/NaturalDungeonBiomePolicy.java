package io.github.ahia010.otd.generator.spawn;

import java.util.Set;

/**
 * Pure biome-exclusion policy shared by natural dungeon spawn adapters.
 *
 * <p>Biome identifiers are compared exactly as the legacy
 * {@code Set.contains(biome.toString())} check did. No normalization or
 * namespace rewriting is performed here.</p>
 */
public final class NaturalDungeonBiomePolicy {

    private NaturalDungeonBiomePolicy() {
    }

    public static boolean isExcluded(Set<String> exclusions, String biomeIdentifier) {
        return exclusions.contains(biomeIdentifier);
    }
}
