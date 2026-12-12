package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleTowerFloorPolicyTest {

    @Test
    void selectsRewardFloorForSurfaceTopAndUndergroundBase() {
        assertTrue(BattleTowerFloorPolicy.isRewardFloor(false, 1, true));
        assertTrue(BattleTowerFloorPolicy.isRewardFloor(true, 1, false));
        assertFalse(BattleTowerFloorPolicy.isRewardFloor(false, 1, false));
        assertFalse(BattleTowerFloorPolicy.isRewardFloor(true, 2, true));
        assertFalse(BattleTowerFloorPolicy.isRewardFloor(false, 2, false));
    }

    @Test
    void advancesToSecondFloorOnlyAtLegacyHeightThresholdOnFirstFloor() {
        assertFalse(BattleTowerFloorPolicy.shouldAdvanceToSecondFloor(63, 1));
        assertTrue(BattleTowerFloorPolicy.shouldAdvanceToSecondFloor(64, 1));
        assertFalse(BattleTowerFloorPolicy.shouldAdvanceToSecondFloor(120, 2));
    }

    @Test
    void preservesSecondFloorReinforcementCondition() {
        assertFalse(BattleTowerFloorPolicy.needsSecondFloorReinforcements(1));
        assertTrue(BattleTowerFloorPolicy.needsSecondFloorReinforcements(2));
        assertFalse(BattleTowerFloorPolicy.needsSecondFloorReinforcements(3));
    }

    @Test
    void calculatesLegacyHoleAttemptLimitWithoutClamping() {
        assertEquals(-1, BattleTowerFloorPolicy.holeAttemptLimit(1, 3));
        assertEquals(1, BattleTowerFloorPolicy.holeAttemptLimit(1, 5));
        assertEquals(9, BattleTowerFloorPolicy.holeAttemptLimit(2, 9));
    }

    @Test
    void preservesIntegerOverflowInHeightThreshold() {
        assertFalse(BattleTowerFloorPolicy.shouldAdvanceToSecondFloor(Integer.MAX_VALUE - 55, 1));
    }

    @Test
    void preservesInitialFloorLayerSkip() {
        for (int layer = 0; layer < 4; layer++) {
            assertTrue(BattleTowerFloorPolicy.shouldSkipInitialFloorLayer(1, layer));
            assertFalse(BattleTowerFloorPolicy.shouldSkipInitialFloorLayer(2, layer));
        }
        assertFalse(BattleTowerFloorPolicy.shouldSkipInitialFloorLayer(1, 4));
    }

    @Test
    void preservesUndergroundEntranceStaircaseRule() {
        assertFalse(BattleTowerFloorPolicy.shouldBuildStaircase(true, 1));
        assertTrue(BattleTowerFloorPolicy.shouldBuildStaircase(false, 1));
        assertTrue(BattleTowerFloorPolicy.shouldBuildStaircase(true, 2));
    }

    @Test
    void placesTopLedgeOnlyOnSixthLayerOfTopFloor() {
        assertTrue(BattleTowerFloorPolicy.shouldBuildTopLedge(6, true));
        assertFalse(BattleTowerFloorPolicy.shouldBuildTopLedge(5, true));
        assertFalse(BattleTowerFloorPolicy.shouldBuildTopLedge(6, false));
    }
}
