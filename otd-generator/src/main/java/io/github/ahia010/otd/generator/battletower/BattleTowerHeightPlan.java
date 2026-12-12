package io.github.ahia010.otd.generator.battletower;

/**
 * Immutable vertical bounds for the legacy Battle Tower floor loop.
 *
 * <p>This class deliberately performs the same {@code int} arithmetic as the
 * original Bukkit generator, including Java overflow behavior.</p>
 */
public record BattleTowerHeightPlan(int startingHeight, int maximumHeight, int floorStep) {

    public static final int FLOOR_STEP = 7;

    public BattleTowerHeightPlan {
        if (floorStep <= 0) {
            throw new IllegalArgumentException("floorStep must be positive");
        }
    }

    public static BattleTowerHeightPlan create(int centerY, int worldBottom, boolean underground) {
        int startingHeight = underground
                ? Math.max(centerY - 70, worldBottom + 10)
                : centerY - 6;
        int maximumHeight = underground ? centerY + 7 : centerY + 70;
        return new BattleTowerHeightPlan(startingHeight, maximumHeight, FLOOR_STEP);
    }

    public boolean hasNextFloor(int builderHeight) {
        return builderHeight < maximumHeight;
    }

    public boolean isTopFloorAt(int builderHeight) {
        return builderHeight + floorStep >= maximumHeight;
    }
}
