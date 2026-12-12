package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerMobSelectorTest {

    @Test
    void mapsEveryLegacyRollToTheSameMobCategory() {
        BattleTowerMob[] expected = {
                BattleTowerMob.SKELETON,
                BattleTowerMob.SKELETON,
                BattleTowerMob.SKELETON,
                BattleTowerMob.ZOMBIE,
                BattleTowerMob.ZOMBIE,
                BattleTowerMob.ZOMBIE,
                BattleTowerMob.ZOMBIE,
                BattleTowerMob.SPIDER,
                BattleTowerMob.SPIDER,
                BattleTowerMob.CAVE_SPIDER
        };

        for (int roll = 0; roll < expected.length; roll++) {
            assertEquals(expected[roll], BattleTowerMobSelector.select(new FixedRollRandom(roll)));
        }
    }

    @Test
    void preservesSeededRandomStreamAfterTheMobRoll() {
        for (long seed = 0; seed < 1_000; seed++) {
            Random expectedRandom = new Random(seed);
            Random actualRandom = new Random(seed);

            BattleTowerMob expected = legacyMobRoll(expectedRandom);
            BattleTowerMob actual = BattleTowerMobSelector.select(actualRandom);

            assertEquals(expected, actual, "Mob mismatch for seed " + seed);
            assertEquals(expectedRandom.nextInt(), actualRandom.nextInt(),
                    "Random stream mismatch for seed " + seed);
        }
    }

    @Test
    void rejectsNullRandomSource() {
        assertThrows(NullPointerException.class, () -> BattleTowerMobSelector.select(null));
    }

    private static BattleTowerMob legacyMobRoll(Random random) {
        return switch (random.nextInt(10)) {
            case 0, 1, 2 -> BattleTowerMob.SKELETON;
            case 3, 4, 5, 6 -> BattleTowerMob.ZOMBIE;
            case 7, 8 -> BattleTowerMob.SPIDER;
            case 9 -> BattleTowerMob.CAVE_SPIDER;
            default -> BattleTowerMob.ZOMBIE;
        };
    }

    private static final class FixedRollRandom extends Random {

        private static final long serialVersionUID = 1L;

        private final int roll;

        private FixedRollRandom(int roll) {
            this.roll = roll;
        }

        @Override
        public int nextInt(int bound) {
            if (bound != 10) {
                throw new AssertionError("Expected legacy roll bound 10, got " + bound);
            }
            return roll;
        }
    }
}
