package io.github.ahia010.otd.generator.battletower;

import java.util.ArrayList;
import java.util.List;

/** Immutable floor-by-floor state plan for the legacy Battle Tower generator. */
public final class BattleTowerGenerationPlan {

    private BattleTowerGenerationPlan() {
    }

    public static List<Floor> create(BattleTowerHeightPlan heightPlan, boolean underground,
                                     int towerTypeOrdinal) {
        List<Floor> floors = new ArrayList<>();
        int floor = 1;
        for (int builderHeight = heightPlan.startingHeight();
             heightPlan.hasNextFloor(builderHeight);
             builderHeight += heightPlan.floorStep()) {
            boolean topFloor = heightPlan.isTopFloorAt(builderHeight);
            int floorAtStart = floor;
            boolean advanceToSecondFloor = BattleTowerFloorPolicy
                    .shouldAdvanceToSecondFloor(builderHeight, floor);
            if (advanceToSecondFloor) {
                floor = 2;
            }
            floors.add(new Floor(builderHeight, floorAtStart, topFloor,
                    BattleTowerFloorPolicy.needsSecondFloorReinforcements(floorAtStart),
                    BattleTowerFloorPolicy.isRewardFloor(underground, floorAtStart, topFloor),
                    floor,
                    BattleTowerFloorPolicy.isRewardFloor(underground, floor, topFloor),
                    BattleTowerFloorPolicy.holeAttemptLimit(floor, towerTypeOrdinal)));
            floor++;
        }
        return List.copyOf(floors);
    }

    public record Floor(int builderHeight, int floorAtStart, boolean topFloor,
                        boolean secondFloorReinforcements, boolean rewardSpawnerFloor,
                        int floorForChest, boolean rewardChestFloor, int holeAttemptLimit) {
    }
}
