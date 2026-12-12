package io.github.ahia010.otd.generator.battletower;

/**
 * Pure floor-state decisions extracted from the legacy Battle Tower builder.
 * Arithmetic intentionally retains Java int overflow semantics.
 */
public final class BattleTowerFloorPolicy {

    private BattleTowerFloorPolicy() {
    }

    public static boolean needsSecondFloorReinforcements(int floor) {
        return floor == 2;
    }

    public static boolean isRewardFloor(boolean underground, int floor, boolean topFloor) {
        return !underground && topFloor || underground && floor == 1;
    }

    public static boolean shouldAdvanceToSecondFloor(int builderHeight, int floor) {
        return builderHeight + 56 >= 120 && floor == 1;
    }

    public static int holeAttemptLimit(int floor, int towerTypeOrdinal) {
        return floor * 4 + towerTypeOrdinal - 8;
    }
}
