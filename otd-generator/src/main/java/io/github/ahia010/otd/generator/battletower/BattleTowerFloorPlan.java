package io.github.ahia010.otd.generator.battletower;

import java.util.List;

/**
 * Complete platform-independent layout bundle for one Battle Tower floor.
 * It groups the shell and fixed decoration coordinates without moving any
 * random decisions or world-dependent checks out of the Paper adapter.
 */
public record BattleTowerFloorPlan(
        BattleTowerGenerationPlan.Floor floor,
        List<BattleTowerBlockPlan.Operation> shellOperations,
        List<BattleTowerLayout.Offset> reinforcementPositions,
        List<BattleTowerLayout.Offset> spawnerPositions,
        List<BattleTowerLayout.Offset> chestPedestalPositions,
        List<BattleTowerLayout.Offset> lightPositions) {

    public BattleTowerFloorPlan {
        if (floor == null) {
            throw new IllegalArgumentException("floor must not be null");
        }
        shellOperations = List.copyOf(shellOperations);
        reinforcementPositions = List.copyOf(reinforcementPositions);
        spawnerPositions = List.copyOf(spawnerPositions);
        chestPedestalPositions = List.copyOf(chestPedestalPositions);
        lightPositions = List.copyOf(lightPositions);
    }

    public static BattleTowerFloorPlan create(
            BattleTowerGenerationPlan.Floor floor, boolean underground) {
        return new BattleTowerFloorPlan(
                floor,
                BattleTowerBlockPlan.create(floor, underground),
                floor.secondFloorReinforcements()
                        ? BattleTowerLayout.secondFloorReinforcements() : List.of(),
                BattleTowerLayout.spawnerPositions(),
                BattleTowerLayout.chestPedestalPositions(),
                BattleTowerLayout.lightPositions());
    }
}
