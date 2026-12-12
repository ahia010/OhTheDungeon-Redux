package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerPlannerTest {

    @Test
    void combinesSpawnDecisionAndGeometryWithoutReplacingCallerRandom() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput(
                "world", 8, 100, -8, Set.of(BattleTowerBiomeTag.PLAINS));
        Random random = new Random(42L);
        Random expected = new Random(42L);

        BattleTowerPlannedGeneration planned = BattleTowerPlanner.plan(input, random);

        BattleTowerSpawnDecision expectedDecision = BattleTowerSpawnPlanner.plan(
                expected, 100, () -> 5, () -> Set.of(BattleTowerBiomeTag.PLAINS));
        assertEquals(expectedDecision, planned.spawnDecision());
        assertEquals(expected.nextInt(), random.nextInt());
        assertEquals(input.worldKey(), planned.worldKey());
        assertEquals(8, planned.originX());
        assertEquals(-8, planned.originZ());
        assertEquals(planned.spawnDecision().type(), planned.dungeonPlan().theme().type());
        assertEquals(planned.spawnDecision().underground(), planned.dungeonPlan().underground());
        assertNotNull(planned.dungeonPlan().floors());
    }

    @Test
    void rareThemeSkipsBiomeReadButStillReadsWorldBottomAfterThemeDecision() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput("world", 0, 80, 0, Set.of());
        List<String> calls = new ArrayList<>();
        Random rareRoll = new Random(1L) {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };

        BattleTowerPlannedGeneration planned = BattleTowerPlanner.plan(
                input,
                rareRoll,
                () -> {
                    calls.add("bottom");
                    return 5;
                },
                () -> {
                    calls.add("biome");
                    return Set.of(BattleTowerBiomeTag.PLAINS);
                }
        );

        assertEquals(BattleTowerType.NETHERRACK, planned.spawnDecision().type());
        assertEquals(List.of("bottom"), calls);
    }

    @Test
    void nonRareThemeReadsBiomeBeforeWorldBottom() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput("world", 0, 80, 0, Set.of());
        List<String> calls = new ArrayList<>();
        Random nonRareRoll = new Random(1L) {
            @Override
            public int nextInt(int bound) {
                return bound == 100 ? 1 : 0;
            }

            @Override
            public boolean nextBoolean() {
                return false;
            }
        };

        BattleTowerPlanner.plan(
                input,
                nonRareRoll,
                () -> {
                    calls.add("bottom");
                    return 5;
                },
                () -> {
                    calls.add("biome");
                    return Set.of(BattleTowerBiomeTag.PLAINS);
                }
        );

        assertEquals(List.of("biome", "bottom"), calls);
    }

    @Test
    void inputDefensivelyCopiesBiomeTagsAndRejectsInvalidWorldKey() {
        var tags = new HashSet<>(Set.of(BattleTowerBiomeTag.PLAINS));
        BattleTowerGenerationInput input = new BattleTowerGenerationInput(
                "world", 0, 80, 0, tags);
        tags.clear();

        assertEquals(Set.of(BattleTowerBiomeTag.PLAINS), input.biomeTags());
        assertThrows(UnsupportedOperationException.class, () -> input.biomeTags().clear());
        assertThrows(IllegalArgumentException.class, () -> new BattleTowerGenerationInput(
                " ", 0, 80, 0, Set.of()));
    }

    @Test
    void rejectsMissingPlanningArguments() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput("world", 0, 80, 0, Set.of());
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(null, new Random()));
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(input, null));
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(input, new Random(), (java.util.function.Supplier<Set<BattleTowerBiomeTag>>) null));
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(input, new Random(), null, Set::of));
    }
}
