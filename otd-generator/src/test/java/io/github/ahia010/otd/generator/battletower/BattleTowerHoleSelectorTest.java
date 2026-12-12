package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerHoleSelectorTest {

    @Test
    void preservesEveryLegacyOffsetAndFilterCombination() {
        for (int xRoll = 0; xRoll < 12; xRoll++) {
            for (int zRoll = 0; zRoll < 10; zRoll++) {
                int x = 5 - xRoll;
                int z = 5 - zRoll;
                boolean rejected = z < -2 && x < 4 && x > -5 && x != 1 && x != -2;
                BattleTowerHoleCandidate actual = BattleTowerHoleSelector.nextCandidate(
                        new FixedRollRandom(xRoll, zRoll));

                if (rejected) {
                    assertNull(actual, "Expected rejection for rolls " + xRoll + ", " + zRoll);
                } else {
                    assertEquals(new BattleTowerHoleCandidate(x, z), actual,
                            "Unexpected candidate for rolls " + xRoll + ", " + zRoll);
                }
            }
        }
    }

    @Test
    void preservesSeededRandomStreamIncludingRejectedCandidates() {
        for (long seed = 0; seed < 2_000; seed++) {
            Random expected = new Random(seed);
            Random actual = new Random(seed);

            BattleTowerHoleCandidate expectedCandidate = legacyCandidate(expected);
            BattleTowerHoleCandidate actualCandidate = BattleTowerHoleSelector.nextCandidate(actual);

            assertEquals(expectedCandidate, actualCandidate, "Candidate mismatch for seed " + seed);
            assertEquals(expected.nextInt(), actual.nextInt(),
                    "Random stream mismatch for seed " + seed);
        }
    }

    @Test
    void rejectsNullRandomSource() {
        assertThrows(NullPointerException.class,
                () -> BattleTowerHoleSelector.nextCandidate(null));
    }

    private static BattleTowerHoleCandidate legacyCandidate(Random random) {
        int x = 5 - random.nextInt(12);
        int z = 5 - random.nextInt(10);
        if (z < -2 && x < 4 && x > -5 && x != 1 && x != -2) {
            return null;
        }
        return new BattleTowerHoleCandidate(x, z);
    }

    private static final class FixedRollRandom extends Random {

        private static final long serialVersionUID = 1L;
        private final int[] rolls;
        private int index;

        private FixedRollRandom(int xRoll, int zRoll) {
            this.rolls = new int[]{xRoll, zRoll};
        }

        @Override
        public int nextInt(int bound) {
            int expectedBound = index == 0 ? 12 : 10;
            if (bound != expectedBound || index >= rolls.length) {
                throw new AssertionError("Unexpected random request: bound=" + bound + ", index=" + index);
            }
            return rolls[index++];
        }
    }
}
