package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BattleTowerLayoutTest {

    @Test
    void preservesStairwellOffsetForEveryFloorLayer() {
        assertEquals(List.of(-2, -1, 0, 1, 2, -3, -2),
                java.util.stream.IntStream.range(0, 7)
                        .map(BattleTowerLayout::stairwellXOffset)
                        .boxed()
                        .toList());
    }

    @Test
    void exposesLegacySpawnerAndChestPedestalPositions() {
        assertEquals(List.of(
                new BattleTowerLayout.Offset(2, 6, 2),
                new BattleTowerLayout.Offset(-3, 6, 2)),
                BattleTowerLayout.spawnerPositions());
        assertEquals(List.of(
                new BattleTowerLayout.Offset(0, 6, 3),
                new BattleTowerLayout.Offset(-1, 6, 3)),
                BattleTowerLayout.chestPedestalPositions());
    }

    @Test
    void exposesLegacyLightAndSecondFloorReinforcementPositions() {
        assertEquals(List.of(
                new BattleTowerLayout.Offset(3, 2, -6),
                new BattleTowerLayout.Offset(-4, 2, -6),
                new BattleTowerLayout.Offset(1, 2, -4),
                new BattleTowerLayout.Offset(-2, 2, -4)),
                BattleTowerLayout.lightPositions());
        assertEquals(List.of(
                new BattleTowerLayout.Offset(3, 0, -5),
                new BattleTowerLayout.Offset(3, -1, -5)),
                BattleTowerLayout.secondFloorReinforcements());
    }
}
