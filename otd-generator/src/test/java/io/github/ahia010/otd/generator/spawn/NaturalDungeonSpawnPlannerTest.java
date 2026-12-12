package io.github.ahia010.otd.generator.spawn;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class NaturalDungeonSpawnPlannerTest {
    private static final List<DungeonSpawnOption> OPTIONS = List.of(
            new DungeonSpawnOption("roguelike", 1.0, 1));

    @Test void evaluatesPlatformGateOnlyAfterSelectionAndSpacingPass() {
        AtomicInteger calls = new AtomicInteger();
        var decision = NaturalDungeonSpawnPlanner.plan(
                new Random(42), 1234L, "world", 0, 0, 1, OPTIONS,
                selected -> { calls.incrementAndGet(); return true; });
        assertTrue(decision.isPresent());
        assertEquals("roguelike", decision.orElseThrow().generatorId());
        assertEquals(1, calls.get());
    }

    @Test void rejectedPlatformGateReturnsNoSpawnWithoutChangingSelectionStream() {
        Random expected = new Random(91);
        Random actual = new Random(91);
        var baseline = DungeonSpawnPlanner.plan(expected, 1234L, "world", 0, 0, 1, OPTIONS);
        var result = NaturalDungeonSpawnPlanner.plan(actual, 1234L, "world", 0, 0, 1, OPTIONS,
                ignored -> false);
        assertTrue(baseline.isPresent());
        assertTrue(result.isEmpty());
        assertEquals(expected.nextInt(), actual.nextInt());
    }

    @Test void doesNotEvaluatePlatformGateWhenSpacingRejectsChunk() {
        long rejectedSeed = -1;
        for (long seed = 0; seed < 10_000; seed++) {
            if (DungeonSpawnPlanner.plan(new Random(seed), 1234L, "world", 1, 0, 2, OPTIONS).isEmpty()) {
                rejectedSeed = seed;
                break;
            }
        }
        assertTrue(rejectedSeed >= 0, "expected to find a deterministic spacing rejection seed");
        AtomicInteger calls = new AtomicInteger();
        var result = NaturalDungeonSpawnPlanner.plan(
                new Random(rejectedSeed), 1234L, "world", 1, 0, 2, OPTIONS,
                ignored -> { calls.incrementAndGet(); return true; });
        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test void doesNotEvaluatePlatformGateWhenNoPositiveWeightExists() {
        AtomicInteger calls = new AtomicInteger();
        var result = NaturalDungeonSpawnPlanner.plan(
                new Random(42), 1234L, "world", 0, 0, 1,
                List.of(new DungeonSpawnOption("roguelike", 0.0, 1)),
                ignored -> { calls.incrementAndGet(); return true; });
        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
    }

    @Test void rejectsNullPlatformGate() {
        assertThrows(NullPointerException.class, () -> NaturalDungeonSpawnPlanner.plan(
                new Random(1), 1L, "world", 0, 0, 1, OPTIONS, null));
    }
}
