package io.github.ahia010.otd.generator.spawn;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.function.Predicate;

/**
 * Full natural-spawn gate: weighted selection, deterministic spacing, then
 * lazily evaluated platform eligibility such as biome exclusions.
 */
public final class NaturalDungeonSpawnPlanner {
    private NaturalDungeonSpawnPlanner() { }

    /**
     * Runs the pure weighted/spacing decision first and evaluates platform
     * eligibility only for a chunk that passed both stages.
     */
    public static Optional<DungeonSpawnDecision> plan(
            RandomGenerator selectionRandom,
            long worldSeed,
            String worldName,
            int chunkX,
            int chunkZ,
            int configuredDistance,
            List<DungeonSpawnOption> options,
            Predicate<DungeonSpawnDecision> platformEligibility
    ) {
        Objects.requireNonNull(platformEligibility, "platformEligibility");
        Optional<DungeonSpawnDecision> decision = DungeonSpawnPlanner.plan(
                selectionRandom, worldSeed, worldName, chunkX, chunkZ, configuredDistance, options);
        if (decision.isEmpty() || !platformEligibility.test(decision.get())) {
            return Optional.empty();
        }
        return decision;
    }
}
