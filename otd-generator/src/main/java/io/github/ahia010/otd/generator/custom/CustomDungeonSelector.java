package io.github.ahia010.otd.generator.custom;

import io.github.ahia010.otd.generator.random.WeightedSelector;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * Pure biome eligibility and weighted selection for custom dungeon candidates.
 *
 * <p>Candidate order is significant: the legacy configuration iterates its
 * UUID set and feeds candidates to a cumulative TreeMap selector in that
 * iteration order. Callers must therefore not sort the supplied candidates.</p>
 */
public final class CustomDungeonSelector {

    private CustomDungeonSelector() {
    }

    /**
     * Selects one candidate after applying its exact biome exclusion set.
     *
     * @param candidates candidates in their source iteration order
     * @param biome exact biome identifier, or null to disable biome filtering
     * @param random random generator used for the weighted draw
     * @return selected candidate ID, or empty when no positive-weight candidate remains
     */
    public static Optional<UUID> select(
            List<CustomDungeonCandidate> candidates,
            String biome,
            RandomGenerator random
    ) {
        Objects.requireNonNull(candidates, "candidates");
        WeightedSelector<UUID> selector = new WeightedSelector<>(random);

        for (CustomDungeonCandidate candidate : candidates) {
            Objects.requireNonNull(candidate, "candidate");
            if (!candidate.excludesBiome(biome)) {
                selector.add(candidate.weight(), candidate.id());
            }
        }

        return selector.choose();
    }
}
