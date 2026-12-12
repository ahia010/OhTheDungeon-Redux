package io.github.ahia010.otd.generator.battletower;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class BattleTowerBlockPlanTest {
    @Test
    void emitsStableOrderedImmutableOperations() {
        var floor = new BattleTowerGenerationPlan.Floor(40, 1, false, false, false, 1, false, 12);
        List<BattleTowerBlockPlan.Operation> ops = BattleTowerBlockPlan.create(floor, false);
        Map<BattleTowerBlockPlan.Action, Long> counts = ops.stream().collect(
                Collectors.groupingBy(BattleTowerBlockPlan.Operation::action, Collectors.counting()));
        assertEquals(6, counts.size());
        assertEquals(0L, counts.getOrDefault(BattleTowerBlockPlan.Action.STAIR, 0L));
        assertTrue(counts.get(BattleTowerBlockPlan.Action.WALL_AND_FILL_TO_GROUND) > 0);
        assertTrue(counts.get(BattleTowerBlockPlan.Action.CLEAR_IF_NOT_CHEST) > 0);
        assertEquals(new BattleTowerBlockPlan.Operation(
                BattleTowerBlockPlan.Action.WALL_AND_FILL_TO_GROUND, -4, 4, -7), ops.get(0));
        assertThrows(UnsupportedOperationException.class, () -> ops.add(
                new BattleTowerBlockPlan.Operation(BattleTowerBlockPlan.Action.CLEAR, 0, 0, 0)));
    }

    @Test
    void preservesSurfaceWindowAndUndergroundWallDifference() {
        var floor = new BattleTowerGenerationPlan.Floor(40, 1, false, false, false, 1, false, 12);
        var surface = BattleTowerBlockPlan.create(floor, false);
        var underground = BattleTowerBlockPlan.create(floor, true);
        assertTrue(surface.stream().anyMatch(op -> op.action() == BattleTowerBlockPlan.Action.CLEAR
                && op.x() == -7 && op.z() == -1 && op.y() == 4));
        assertFalse(underground.stream().anyMatch(op -> op.action() == BattleTowerBlockPlan.Action.CLEAR
                && op.x() == -7 && op.z() == -1 && op.y() == 4));
    }

    @Test
    void preservesInitialLayerSkipAndTopLedgeStairPlacement() {
        var first = new BattleTowerGenerationPlan.Floor(40, 1, false, false, false, 1, false, 12);
        var top = new BattleTowerGenerationPlan.Floor(40, 2, true, false, false, 2, false, 12);
        var firstOps = BattleTowerBlockPlan.create(first, false);
        var topOps = BattleTowerBlockPlan.create(top, false);
        assertFalse(firstOps.stream().anyMatch(op -> op.y() < 4));
        assertTrue(topOps.stream().anyMatch(op -> op.action() == BattleTowerBlockPlan.Action.STAIR));
        assertTrue(topOps.stream().anyMatch(op -> op.action() == BattleTowerBlockPlan.Action.WALL
                && op.x() == BattleTowerLayout.stairwellXOffset(6) && op.y() == 6 && op.z() == -6));
    }
}
