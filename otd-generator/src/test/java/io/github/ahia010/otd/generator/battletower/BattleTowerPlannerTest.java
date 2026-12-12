package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerPlannerTest {

    @Test
    void combinesSpawnDecisionAndGeometryWithoutReplacingCallerRandom() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput(
                "world", 8, 100, -8, -64, Set.of(BattleTowerBiomeTag.PLAINS));
        Random random = new Random(42L);
        Random expected = new Random(42L);

        BattleTowerPlannedGeneration planned = BattleTowerPlanner.plan(input, random);

        BattleTowerSpawnDecision expectedDecision = BattleTowerSpawnPlanner.plan(
                expected, 100, () -> -64, () -> Set.of(BattleTowerBiomeTag.PLAINS));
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
    void doesNotReadBiomeTagsWhenRareThemeRollSucceeds() {
        BattleTowerGenerationInput input = new BattleTowerGenerationInput(
                "world", 0, 80, 0, 5, Set.of());
        AtomicBoolean biomeRead = new AtomicBoolean();
        Random rareRoll = new Random(1L) {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };

        BattleTowerPlannedGeneration planned = BattleTowerPlanner.plan(input, rareRoll, () -> {
            biomeRead.set(true);
            return Set.of(BattleTowerBiomeTag.PLAINS);
        });

        assertEquals(BattleTowerType.NETHERRACK, planned.spawnDecision().type());
        assertFalse(biomeRead.get());
    }

    @Test
    void inputDefensivelyCopiesBiomeTagsAndRejectsInvalidWorldKey() {
        var tags = new HashSet<>(Set.of(BattleTowerBiomeTag.PLAINS));
        BattleTowerGenerationInput input = new BattleTowerGenerationInput(
                "world", 0, 80, 0, -64, tags);
        tags.clear();

        assertEquals(Set.of(BattleTowerBiomeTag.PLAINS), input.biomeTags());
        assertThrows(UnsupportedOperationException.class, () -> input.biomeTags().clear());
        assertThrows(IllegalArgumentException.class, () -> new BattleTowerGenerationInput(
                " ", 0, 80, 0, -64, Set.of()));
    }

    @Test
    void rejectsMissingPlanningArguments() {
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(null, new Random()));
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(new BattleTowerGenerationInput(
                        "world", 0, 80, 0, -64, Set.of()), null));
        assertThrows(NullPointerException.class,
                () -> BattleTowerPlanner.plan(new BattleTowerGenerationInput(
                        "world", 0, 80, 0, -64, Set.of()), new Random(), null));
    }
}
