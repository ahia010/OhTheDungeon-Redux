package io.github.ahia010.otd.generator.custom;

import otd.util.RandomCollection;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomDungeonSelectorTest {

    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Test
    void matchesLegacyRandomCollectionSequenceForUnfilteredCandidates() {
        List<CustomDungeonCandidate> candidates = List.of(
                candidate(FIRST, 1, Set.of()),
                candidate(SECOND, 3, Set.of()),
                candidate(THIRD, 2, Set.of())
        );

        RandomCollection<UUID> legacy = new RandomCollection<>(new Random(20261213L));
        Random actualRandom = new Random(20261213L);
        for (CustomDungeonCandidate candidate : candidates) {
            legacy.add(candidate.weight(), candidate.id());
        }

        for (int index = 0; index < 10_000; index++) {
            assertEquals(
                    legacy.next(),
                    CustomDungeonSelector.select(candidates, null, actualRandom).orElseThrow(),
                    "Selection mismatch at draw " + index
            );
        }
    }

    @Test
    void filtersOnlyCandidatesThatExcludeTheExactBiomeIdentifier() {
        List<CustomDungeonCandidate> candidates = List.of(
                candidate(FIRST, 100, Set.of("minecraft:desert")),
                candidate(SECOND, 2, Set.of("minecraft:forest")),
                candidate(THIRD, 1, Set.of())
        );

        for (long seed = 0; seed < 1_024; seed++) {
            UUID selected = CustomDungeonSelector.select(
                    candidates,
                    "minecraft:desert",
                    new Random(seed)
            ).orElseThrow();
            assertTrue(
                    Set.of(SECOND, THIRD).contains(selected),
                    "An excluded desert candidate was selected for seed " + seed
            );
        }
    }

    @Test
    void nullBiomeKeepsTheLegacyNoFilteringOverloadBehavior() {
        List<CustomDungeonCandidate> candidates = List.of(
                candidate(FIRST, 1, Set.of("minecraft:desert"))
        );

        assertEquals(FIRST, CustomDungeonSelector.select(candidates, null, new Random(2L)).orElseThrow());
    }

    @Test
    void ignoresNonPositiveWeightsAndReturnsEmptyWhenNoCandidateCanBeSelected() {
        List<CustomDungeonCandidate> candidates = List.of(
                candidate(FIRST, 0, Set.of()),
                candidate(SECOND, -4, Set.of()),
                candidate(THIRD, 10, Set.of("minecraft:desert"))
        );

        Random expectedRandom = new Random(91L);
        Random actualRandom = new Random(91L);

        assertTrue(CustomDungeonSelector.select(candidates, "minecraft:desert", actualRandom).isEmpty());
        assertEquals(expectedRandom.nextDouble(), actualRandom.nextDouble());
    }

    @Test
    void returnsEmptyForAnEmptyCandidateListWithoutConsumingRandom() {
        Random expectedRandom = new Random(19L);
        Random actualRandom = new Random(19L);

        assertFalse(CustomDungeonSelector.select(List.of(), null, actualRandom).isPresent());
        assertEquals(expectedRandom.nextDouble(), actualRandom.nextDouble());
    }

    @Test
    void candidateTakesAnImmutableSnapshotOfBiomeExclusions() {
        Set<String> exclusions = new HashSet<>(Set.of("minecraft:desert"));
        CustomDungeonCandidate candidate = candidate(FIRST, 1, exclusions);
        exclusions.clear();

        assertTrue(candidate.excludesBiome("minecraft:desert"));
    }

    private static CustomDungeonCandidate candidate(UUID id, int weight, Set<String> exclusions) {
        return new CustomDungeonCandidate(id, weight, exclusions);
    }
}
