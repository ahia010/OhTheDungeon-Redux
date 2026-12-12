package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerSpawnPlannerTest {
    @Test void resolvesBiomeThenBottomThenUndergroundRollInLegacyOrder() {
        List<String> calls = new ArrayList<>();
        BattleTowerSpawnDecision decision = BattleTowerSpawnPlanner.plan(new RecordingRandom(calls, 1), 80,
                () -> { calls.add("bottom"); return 5; },
                () -> { calls.add("biome"); return Set.of(BattleTowerBiomeTag.JUNGLE); });
        assertEquals(BattleTowerType.JUNGLE, decision.type());
        assertEquals(false, decision.underground());
        assertEquals(List.of("theme-roll", "biome", "candidate-roll", "bottom", "underground-roll"), calls);
    }

    @Test void rareNetherrackSkipsBiomeButReadsBottomBeforeUndergroundRoll() {
        List<String> calls = new ArrayList<>();
        BattleTowerSpawnDecision decision = BattleTowerSpawnPlanner.plan(new RecordingRandom(calls, 0), 80,
                () -> { calls.add("bottom"); return 5; },
                () -> { calls.add("biome"); return Set.of(BattleTowerBiomeTag.JUNGLE); });
        assertEquals(BattleTowerType.NETHERRACK, decision.type());
        assertEquals(false, decision.underground());
        assertEquals(List.of("theme-roll", "bottom", "underground-roll"), calls);
    }

    @Test void skipsUndergroundRandomWhenSurfaceIsNearBottom() {
        List<String> calls = new ArrayList<>();
        BattleTowerSpawnPlanner.plan(new RecordingRandom(calls, 0), 10,
                () -> { calls.add("bottom"); return 5; }, Set::of);
        assertEquals(false, calls.contains("underground-roll"));
    }

    @Test void matchesSeparateSelectorsAcrossEveryTagCombinationAnd256Seeds() {
        BattleTowerBiomeTag[] values = BattleTowerBiomeTag.values();
        for (int mask = 0; mask < (1 << values.length); mask++) {
            java.util.EnumSet<BattleTowerBiomeTag> tags = java.util.EnumSet.noneOf(BattleTowerBiomeTag.class);
            for (int bit = 0; bit < values.length; bit++) if ((mask & (1 << bit)) != 0) tags.add(values[bit]);
            for (long seed = 0; seed < 256; seed++) {
                Random expectedRandom = new Random(seed), actualRandom = new Random(seed);
                BattleTowerType expectedType = BattleTowerTypeSelector.select(expectedRandom, tags);
                boolean expectedUnderground = BattleTowerTypeSelector.chooseUnderground(expectedRandom, 78, 5);
                BattleTowerSpawnDecision actual = BattleTowerSpawnPlanner.plan(actualRandom, 78, () -> 5, () -> tags);
                assertEquals(expectedType, actual.type(), "type mismatch: mask=" + mask + ", seed=" + seed);
                assertEquals(expectedUnderground, actual.underground(), "underground mismatch: mask=" + mask + ", seed=" + seed);
                assertEquals(expectedRandom.nextInt(), actualRandom.nextInt(), "random stream mismatch: mask=" + mask + ", seed=" + seed);
            }
        }
    }

    @Test void rejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> BattleTowerSpawnPlanner.plan(null, 80, () -> 5, Set::of));
        assertThrows(NullPointerException.class, () -> BattleTowerSpawnPlanner.plan(new Random(1), 80, null, Set::of));
        assertThrows(NullPointerException.class, () -> BattleTowerSpawnPlanner.plan(new Random(1), 80, () -> 5, null));
    }

    private static final class RecordingRandom extends Random {
        private final List<String> calls;
        private final int themeRoll;
        private RecordingRandom(List<String> calls, int themeRoll) { this.calls = calls; this.themeRoll = themeRoll; }
        @Override public int nextInt(int bound) {
            if (bound == 100) { calls.add("theme-roll"); return themeRoll; }
            calls.add("candidate-roll"); return 0;
        }
        @Override public boolean nextBoolean() { calls.add("underground-roll"); return false; }
    }
}
