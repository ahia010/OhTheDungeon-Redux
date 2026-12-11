package io.github.ahia010.otd.generator.spawn;

import otd.util.RandomCollection;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonSpawnPlannerTest {

    @Test
    void preservesLegacySpawnDecisionForFixedSeeds() {
        List<DungeonSpawnOption> options = List.of(
                new DungeonSpawnOption("otd:roguelike", 1.0D, 3),
                new DungeonSpawnOption("otd:doomlike", 2.5D, 1),
                new DungeonSpawnOption("otd:battletower", 0.75D, 1),
                new DungeonSpawnOption("otd:castle", 0.0D, 1)
        );

        for (long selectionSeed = 0; selectionSeed < 500; selectionSeed++) {
            for (int chunkX = -64; chunkX <= 64; chunkX += 8) {
                int chunkZ = (int) (selectionSeed % 129) - 64;
                Optional<DungeonSpawnDecision> actual = DungeonSpawnPlanner.plan(
                        new Random(selectionSeed),
                        987654321L,
                        "world_fixture",
                        chunkX,
                        chunkZ,
                        12,
                        options
                );

                Optional<DungeonSpawnDecision> expected = legacyPlan(
                        new Random(selectionSeed),
                        987654321L,
                        "world_fixture",
                        chunkX,
                        chunkZ,
                        12,
                        options
                );

                assertEquals(expected, actual,
                        "Mismatch for seed=" + selectionSeed + ", chunk=" + chunkX + "," + chunkZ);
            }
        }
    }

    @Test
    void appliesLegacyMultiplierOnlyBelowTwentyFive() {
        assertEquals(36, DungeonSpawnPlanner.effectiveDistance(12, 3));
        assertEquals(25, DungeonSpawnPlanner.effectiveDistance(25, 3));
        assertEquals(40, DungeonSpawnPlanner.effectiveDistance(40, 3));
    }

    @Test
    void rejectsInvalidSpacingWithoutDividingByZero() {
        assertEquals(-1, DungeonSpawnPlanner.effectiveDistance(0, 1));
        assertEquals(-1, DungeonSpawnPlanner.effectiveDistance(-2, 3));
        assertEquals(-1, DungeonSpawnPlanner.effectiveDistance(5, 0));
        assertEquals(-1, DungeonSpawnPlanner.effectiveDistance(Integer.MAX_VALUE - 1, 3));
    }

    @Test
    void returnsEmptyWhenNoPositiveWeightIsConfigured() {
        Optional<DungeonSpawnDecision> decision = DungeonSpawnPlanner.plan(
                new Random(1L),
                1L,
                "world_fixture",
                0,
                0,
                16,
                List.of(
                        new DungeonSpawnOption("otd:zero", 0.0D, 1),
                        new DungeonSpawnOption("otd:negative", -2.0D, 1)
                )
        );

        assertTrue(decision.isEmpty());
    }

    @Test
    void validatesWorldNameAndOptions() {
        assertThrows(IllegalArgumentException.class, () -> DungeonSpawnPlanner.plan(
                new Random(1L), 1L, " ", 0, 0, 16, List.of()
        ));
        assertThrows(NullPointerException.class, () -> DungeonSpawnPlanner.plan(
                new Random(1L), 1L, "world", 0, 0, 16, null
        ));
    }

    private static Optional<DungeonSpawnDecision> legacyPlan(
            Random selectionRandom,
            long worldSeed,
            String worldName,
            int chunkX,
            int chunkZ,
            int configuredDistance,
            List<DungeonSpawnOption> options
    ) {
        RandomCollection<DungeonSpawnOption> selector = new RandomCollection<>(selectionRandom);
        for (DungeonSpawnOption option : options) {
            selector.add(option.weight(), option);
        }

        DungeonSpawnOption selected = selector.next();
        if (selected == null) {
            return Optional.empty();
        }

        int distance = configuredDistance;
        if (distance < 25) {
            distance *= selected.distanceMultiplier();
        }

        long spacingSeed = worldSeed + worldName.hashCode()
                + (2027L * (long) (chunkX / distance))
                + (1987L * (long) (chunkZ / distance));
        Random spacingRandom = new Random(spacingSeed);
        int xUse = (chunkX + spacingRandom.nextInt()) % distance;
        int zUse = (chunkZ + spacingRandom.nextInt()) % distance;

        if (xUse != 0 || zUse != 0) {
            return Optional.empty();
        }

        return Optional.of(new DungeonSpawnDecision(
                selected.generatorId(),
                chunkX,
                chunkZ,
                distance
        ));
    }
}
