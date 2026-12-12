package io.github.ahia010.otd.generator.battletower;

import java.util.List;

/**
 * Platform-neutral coordinate layout for the legacy Battle Tower.
 * All offsets are relative to the tower center (x, z) and floor base (y).
 */
public final class BattleTowerLayout {

    private static final List<Offset> SPAWNER_POSITIONS = List.of(
            new Offset(2, 6, 2),
            new Offset(-3, 6, 2));

    private static final List<Offset> CHEST_PEDESTAL_POSITIONS = List.of(
            new Offset(0, 6, 3),
            new Offset(-1, 6, 3));

    private static final List<Offset> LIGHT_POSITIONS = List.of(
            new Offset(3, 2, -6),
            new Offset(-4, 2, -6),
            new Offset(1, 2, -4),
            new Offset(-2, 2, -4));

    private static final List<Offset> SECOND_FLOOR_REINFORCEMENTS = List.of(
            new Offset(3, 0, -5),
            new Offset(3, -1, -5));

    private BattleTowerLayout() {
    }

    public static int stairwellXOffset(int floorIterator) {
        return (floorIterator + 1) % 7 - 3;
    }

    public static List<Offset> spawnerPositions() {
        return SPAWNER_POSITIONS;
    }

    public static List<Offset> chestPedestalPositions() {
        return CHEST_PEDESTAL_POSITIONS;
    }

    public static List<Offset> lightPositions() {
        return LIGHT_POSITIONS;
    }

    public static List<Offset> secondFloorReinforcements() {
        return SECOND_FLOOR_REINFORCEMENTS;
    }

    public record Offset(int x, int y, int z) {
    }
}
