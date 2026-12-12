package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BattleTowerFloorPlanTest {

    @Test
    void assemblesAllFloorGeometryIntoImmutableOrderedPlan() {
        var floor = new BattleTowerGenerationPlan.Floor(94, 2, false,
                true, false, 2, false, 16);

        BattleTowerFloorPlan plan = BattleTowerFloorPlan.create(floor, false);

        assertSame(floor, plan.floor());
        assertEquals(BattleTowerBlockPlan.create(floor, false), plan.shellOperations());
        assertEquals(List.of(new BattleTowerLayout.Offset(3, 0, -5),
                new BattleTowerLayout.Offset(3, -1, -5)), plan.reinforcementPositions());
        assertEquals(BattleTowerLayout.spawnerPositions(), plan.spawnerPositions());
        assertEquals(BattleTowerLayout.chestPedestalPositions(), plan.chestPedestalPositions());
        assertEquals(BattleTowerLayout.lightPositions(), plan.lightPositions());

        assertThrows(UnsupportedOperationException.class, () -> plan.shellOperations().clear());
        assertThrows(UnsupportedOperationException.class, () -> plan.reinforcementPositions().clear());
        assertThrows(UnsupportedOperationException.class, () -> plan.spawnerPositions().clear());
        assertThrows(UnsupportedOperationException.class, () -> plan.chestPedestalPositions().clear());
        assertThrows(UnsupportedOperationException.class, () -> plan.lightPositions().clear());
    }

    @Test
    void omitsReinforcementCoordinatesOnOtherFloors() {
        var ordinaryFloor = new BattleTowerGenerationPlan.Floor(40, 1, false,
                false, false, 1, false, 12);
        var plan = BattleTowerFloorPlan.create(ordinaryFloor, true);

        assertTrue(plan.reinforcementPositions().isEmpty());
        assertEquals(BattleTowerBlockPlan.create(ordinaryFloor, true), plan.shellOperations());
        assertFalse(plan.shellOperations().isEmpty());
    }

    @Test
    void preservesSurfaceAndUndergroundShellVariants() {
        var floor = new BattleTowerGenerationPlan.Floor(40, 2, false,
                false, false, 2, false, 12);

        var surface = BattleTowerFloorPlan.create(floor, false);
        var underground = BattleTowerFloorPlan.create(floor, true);

        assertNotEquals(surface.shellOperations(), underground.shellOperations());
        assertEquals(BattleTowerLayout.lightPositions(), surface.lightPositions());
        assertEquals(BattleTowerLayout.lightPositions(), underground.lightPositions());
    }

    @Test
    void rejectsMissingFloorState() {
        assertThrows(IllegalArgumentException.class,
                () -> new BattleTowerFloorPlan(null, List.of(), List.of(),
                        List.of(), List.of(), List.of()));
    }
}
