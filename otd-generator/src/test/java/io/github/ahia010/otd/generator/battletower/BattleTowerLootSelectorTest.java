package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BattleTowerLootSelectorTest {

    @Test
    void preservesChanceAndAmountDrawOrderForSuccessfulEntries() {
        Random actual = new Random(8128);
        Random expected = new Random(8128);
        double firstChance = expected.nextDouble();
        int firstAmount = firstChance < 0.5 ? 2 + expected.nextInt(4) : -1;
        double secondChance = expected.nextDouble();
        int secondAmount = secondChance < 0.75 ? 1 + expected.nextInt(1) : -1;
        List<BattleTowerLootSelector.LootRoll> expectedRolls = new java.util.ArrayList<>();
        if (firstAmount >= 0) expectedRolls.add(new BattleTowerLootSelector.LootRoll(0, firstAmount));
        if (secondAmount >= 0) expectedRolls.add(new BattleTowerLootSelector.LootRoll(1, secondAmount));

        List<BattleTowerLootSelector.LootRoll> actualRolls = BattleTowerLootSelector.select(
                List.of(new BattleTowerLootSelector.LootRule(0.5, 2, 5),
                        new BattleTowerLootSelector.LootRule(0.75, 1, 1)), actual);

        assertEquals(expectedRolls, actualRolls);
        assertEquals(expected.nextLong(), actual.nextLong());
    }

    @Test
    void failedChanceConsumesNoAmountDrawAndEmptyRulesConsumeNoRandomValues() {
        Random actual = new Random(77);
        Random expected = new Random(77);

        assertEquals(List.of(), BattleTowerLootSelector.select(List.of(), actual));
        assertEquals(expected.nextLong(), actual.nextLong());
    }
}
