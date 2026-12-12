package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleTowerGenerationPlanTest {

    @Test
    void preservesSurfaceFloorTransitionAndTopFloor() {
        List<BattleTowerGenerationPlan.Floor> floors = BattleTowerGenerationPlan.create(
                BattleTowerHeightPlan.create(100, 5, false), false, 1);

        assertEquals(11, floors.size());
        assertEquals(94, floors.get(0).builderHeight());
        assertEquals(1, floors.get(0).floorAtStart());
        assertEquals(2, floors.get(0).floorForChest());
        assertFalse(floors.get(0).rewardChestFloor());
        assertEquals(3, floors.get(1).floorAtStart());
        assertTrue(floors.get(floors.size() - 1).topFloor());
        assertEquals(164, floors.get(floors.size() - 1).builderHeight());
    }

    @Test
    void preservesUndergroundRewardAndReinforcementState() {
        List<BattleTowerGenerationPlan.Floor> floors = BattleTowerGenerationPlan.create(
                BattleTowerHeightPlan.create(100, 5, true), true, 2);

        assertEquals(11, floors.size());
        assertTrue(floors.get(0).rewardSpawnerFloor());
        assertTrue(floors.get(0).rewardChestFloor());
        assertTrue(floors.get(1).secondFloorReinforcements());
        assertFalse(floors.get(1).rewardSpawnerFloor());
        assertFalse(floors.get(1).rewardChestFloor());
        assertEquals(2, floors.get(5).floorForChest());
    }
}
