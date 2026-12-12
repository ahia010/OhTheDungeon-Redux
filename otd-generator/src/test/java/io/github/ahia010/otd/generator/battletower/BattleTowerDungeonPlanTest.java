package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleTowerDungeonPlanTest {

    @Test
    void assemblesThemeHeightAndOrderedFloorPlansForSurfaceTower() {
        BattleTowerDungeonPlan plan = BattleTowerDungeonPlan.create(
                100, -64, false, BattleTowerType.SANDSTONE);

        assertEquals(BattleTowerThemeCatalog.get(BattleTowerType.SANDSTONE), plan.theme());
        assertEquals(BattleTowerHeightPlan.create(100, -64, false), plan.heightPlan());
        assertEquals(11, plan.floors().size());
        assertEquals(94, plan.floors().get(0).floor().builderHeight());
        assertEquals(164, plan.floors().get(10).floor().builderHeight());
        assertTrue(plan.floors().get(10).floor().topFloor());
        assertEquals(
                BattleTowerBlockPlan.create(plan.floors().get(0).floor(), false),
                plan.floors().get(0).shellOperations());
    }

    @Test
    void assemblesUndergroundFloorPlansWithoutChangingLegacyFloorPolicy() {
        BattleTowerDungeonPlan plan = BattleTowerDungeonPlan.create(
                100, -64, true, BattleTowerType.MOSSY_COBBLESTONE);

        assertTrue(plan.underground());
        assertEquals(11, plan.floors().size());
        assertTrue(plan.floors().get(0).floor().rewardChestFloor());
        assertTrue(plan.floors().get(0).floor().rewardSpawnerFloor());
        assertEquals(2, plan.floors().get(1).floor().floorAtStart());
        assertEquals(
                BattleTowerBlockPlan.create(plan.floors().get(0).floor(), true),
                plan.floors().get(0).shellOperations());
    }

    @Test
    void returnsImmutableFloorSequence() {
        BattleTowerDungeonPlan plan = BattleTowerDungeonPlan.create(
                80, -64, false, BattleTowerType.ICE);

        assertThrows(UnsupportedOperationException.class, () -> plan.floors().clear());
        assertNotSame(List.of(), plan.floors());
    }

    @Test
    void rejectsMissingThemeOrHeightPlan() {
        assertThrows(NullPointerException.class,
                () -> new BattleTowerDungeonPlan(null, false,
                        BattleTowerHeightPlan.create(80, -64, false), List.of()));
        assertThrows(NullPointerException.class,
                () -> new BattleTowerDungeonPlan(
                        BattleTowerThemeCatalog.get(BattleTowerType.ICE), false, null, List.of()));
    }
}
