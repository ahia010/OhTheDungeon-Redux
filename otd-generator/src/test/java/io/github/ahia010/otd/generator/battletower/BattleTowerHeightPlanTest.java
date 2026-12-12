package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleTowerHeightPlanTest {

    @Test
    void plansSurfaceTowerBounds() {
        BattleTowerHeightPlan plan = BattleTowerHeightPlan.create(80, -64, false);

        assertEquals(74, plan.startingHeight());
        assertEquals(150, plan.maximumHeight());
        assertEquals(7, plan.floorStep());
        assertTrue(plan.hasNextFloor(74));
        assertFalse(plan.isTopFloorAt(137));
        assertTrue(plan.isTopFloorAt(144));
        assertFalse(plan.hasNextFloor(150));
    }

    @Test
    void plansUndergroundTowerBoundsUsingWorldBottom() {
        BattleTowerHeightPlan plan = BattleTowerHeightPlan.create(20, -64, true);

        assertEquals(-50, plan.startingHeight());
        assertEquals(27, plan.maximumHeight());
        assertTrue(plan.isTopFloorAt(20));
        assertFalse(plan.hasNextFloor(27));
    }

    @Test
    void undergroundStartUsesTheHigherOfCenterOffsetAndWorldBottomOffset() {
        BattleTowerHeightPlan plan = BattleTowerHeightPlan.create(200, -64, true);

        assertEquals(130, plan.startingHeight());
        assertEquals(207, plan.maximumHeight());
    }

    @Test
    void preservesLegacyIntegerOverflowArithmetic() {
        BattleTowerHeightPlan plan = BattleTowerHeightPlan.create(Integer.MAX_VALUE, Integer.MAX_VALUE, false);

        assertEquals(Integer.MAX_VALUE - 6, plan.startingHeight());
        assertEquals(Integer.MAX_VALUE + 70, plan.maximumHeight());
    }

    @Test
    void rejectsNonPositiveFloorStep() {
        assertThrows(IllegalArgumentException.class,
                () -> new BattleTowerHeightPlan(0, 10, 0));
    }
}
