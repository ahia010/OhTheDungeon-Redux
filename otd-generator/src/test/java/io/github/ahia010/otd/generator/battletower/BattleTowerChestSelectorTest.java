package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BattleTowerChestSelectorTest {

    @Test
    void regularFloorDrawsTwoIndexesFromRegularPoolInOrder() {
        Random actual = new Random(173);
        Random expected = new Random(173);
        int first = expected.nextInt(6);
        int second = expected.nextInt(6);

        BattleTowerChestSelector.ChestPlan plan =
                BattleTowerChestSelector.select(false, false, actual, 6, 1);

        assertEquals(new BattleTowerChestSelector.ChestPlan(false, false, first, second), plan);
        assertEquals(expected.nextInt(), actual.nextInt());
    }

    @Test
    void rewardFloorDrawsOnlyTopPoolIndexAndKeepsContainerChoice() {
        Random actual = new Random(991);
        Random expected = new Random(991);
        int topIndex = expected.nextInt(1);

        BattleTowerChestSelector.ChestPlan shulker =
                BattleTowerChestSelector.select(true, true, actual, 6, 1);

        assertEquals(new BattleTowerChestSelector.ChestPlan(true, true, -1, topIndex), shulker);
        assertEquals(expected.nextInt(), actual.nextInt());

        Random chestRandom = new Random(991);
        assertEquals(new BattleTowerChestSelector.ChestPlan(true, false, -1, topIndex),
                BattleTowerChestSelector.select(true, false, chestRandom, 6, 1));
    }

    @Test
    void rejectsEmptyTreasurePoolsBeforeConsumingRandomValues() {
        Random actual = new Random(42);
        Random expected = new Random(42);

        assertThrows(IllegalArgumentException.class,
                () -> BattleTowerChestSelector.select(false, false, actual, 0, 1));
        assertEquals(expected.nextInt(), actual.nextInt());
    }
}
