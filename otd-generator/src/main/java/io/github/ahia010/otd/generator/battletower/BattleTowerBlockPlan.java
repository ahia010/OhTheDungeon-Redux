package io.github.ahia010.otd.generator.battletower;

import java.util.ArrayList;
import java.util.List;

/** Platform-independent ordered operations for the legacy Battle Tower floor shell. */
public final class BattleTowerBlockPlan {
    private BattleTowerBlockPlan() {}

    public static List<Operation> create(BattleTowerGenerationPlan.Floor floor, boolean underground) {
        List<Operation> operations = new ArrayList<>();
        int floorNumber = floor.floorAtStart();
        for (int floorIterator = 0; floorIterator < 7; floorIterator++) {
            if (BattleTowerFloorPolicy.shouldSkipInitialFloorLayer(floorNumber, floorIterator)) {
                floorIterator = 4;
            }
            for (int x = -7; x < 7; x++) {
                for (int z = -7; z < 7; z++) {
                    int y = floorIterator;
                    if (z == -7) {
                        if (x > -5 && x < 4) wall(operations, x, y, z, floorNumber, floorIterator);
                        continue;
                    }
                    if (z == -6 || z == -5) {
                        if (x == -5 || x == 4) {
                            wall(operations, x, y, z, floorNumber, floorIterator);
                            continue;
                        }
                        if (z == -6) {
                            if (x == BattleTowerLayout.stairwellXOffset(floorIterator)) {
                                if (BattleTowerFloorPolicy.shouldBuildStaircase(underground, floorNumber))
                                    add(operations, Action.STAIR, x, y, z);
                                if (floorIterator == 5) add(operations, Action.FLOOR, x - 7, y, z);
                                if (BattleTowerFloorPolicy.shouldBuildTopLedge(floorIterator, floor.topFloor()))
                                    wall(operations, x, y, z, floorNumber, floorIterator);
                                continue;
                            }
                            if (x < 4 && x > -5) add(operations, Action.CLEAR, x, y, z);
                            continue;
                        }
                        if (x <= -5 || x >= 5) continue;
                        if ((floorIterator != 0 && floorIterator != 6) || (x != -4 && x != 3)) {
                            if (floorIterator == 5 && (x == 3 || x == -4))
                                add(operations, Action.FLOOR, x, y, z);
                            else wall(operations, x, y, z, floorNumber, floorIterator);
                        } else add(operations, Action.CLEAR, x, y, z);
                        continue;
                    }
                    if (z == -4 || z == -3 || z == 2 || z == 3) {
                        if (x == -6 || x == 5) {
                            wall(operations, x, y, z, floorNumber, floorIterator);
                            continue;
                        }
                        if (x <= -6 || x >= 5) continue;
                        if (floorIterator == 5) add(operations, Action.FLOOR, x, y, z);
                        else add(operations, Action.CLEAR_IF_NOT_CHEST, x, y, z);
                        continue;
                    }
                    if (z > -3 && z < 2) {
                        if (x == -7 || x == 6) {
                            if (floorIterator < 0 || floorIterator > 3 || underground || (z != -1 && z != 0))
                                wall(operations, x, y, z, floorNumber, floorIterator);
                            else add(operations, Action.CLEAR, x, y, z);
                            continue;
                        }
                        if (x <= -7 || x >= 6) continue;
                        if (floorIterator == 5) add(operations, Action.FLOOR, x, y, z);
                        else add(operations, Action.CLEAR, x, y, z);
                        continue;
                    }
                    if (z == 4) {
                        if (x == -5 || x == 4) {
                            wall(operations, x, y, z, floorNumber, floorIterator);
                            continue;
                        }
                        if (x <= -5 || x >= 4) continue;
                        if (floorIterator == 5) add(operations, Action.FLOOR, x, y, z);
                        else add(operations, Action.CLEAR, x, y, z);
                        continue;
                    }
                    if (z == 5) {
                        if (x == -4 || x == -3 || x == 2 || x == 3) {
                            wall(operations, x, y, z, floorNumber, floorIterator);
                            continue;
                        }
                        if (x <= -3 || x >= 2) continue;
                        if (floorIterator == 5) add(operations, Action.FLOOR, x, y, z);
                        else wall(operations, x, y, z, floorNumber, floorIterator);
                        continue;
                    }
                    if (z == 6 && x > -3 && x < 2) wall(operations, x, y, z, floorNumber, floorIterator);
                }
            }
        }
        return List.copyOf(operations);
    }

    private static void wall(List<Operation> operations, int x, int y, int z, int floor, int layer) {
        add(operations, floor == 1 && layer == 4 ? Action.WALL_AND_FILL_TO_GROUND : Action.WALL, x, y, z);
    }

    private static void add(List<Operation> operations, Action action, int x, int y, int z) {
        operations.add(new Operation(action, x, y, z));
    }

    public enum Action { WALL, WALL_AND_FILL_TO_GROUND, FLOOR, CLEAR, CLEAR_IF_NOT_CHEST, STAIR }
    public record Operation(Action action, int x, int y, int z) {}
}
