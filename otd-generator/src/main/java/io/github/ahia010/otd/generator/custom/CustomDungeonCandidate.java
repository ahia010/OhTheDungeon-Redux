package io.github.ahia010.otd.generator.custom;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable, platform-neutral view of one configured custom dungeon.
 * Non-positive weights are retained; the selector ignores them as the legacy
 * RandomCollection did.
 */
public record CustomDungeonCandidate(UUID id, int weight, Set<String> biomeExclusions) {

    public CustomDungeonCandidate {
        Objects.requireNonNull(id, "id");
        biomeExclusions = Set.copyOf(Objects.requireNonNull(biomeExclusions, "biomeExclusions"));
    }

    /**
     * A null biome means that the caller requested selection without biome
     * filtering, matching the legacy overload without a biome argument.
     */
    public boolean excludesBiome(String biome) {
        return biome != null && biomeExclusions.contains(biome);
    }
}
