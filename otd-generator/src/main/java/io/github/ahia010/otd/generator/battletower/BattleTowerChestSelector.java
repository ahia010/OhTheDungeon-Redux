package io.github.ahia010.otd.generator.battletower;

import java.util.random.RandomGenerator;

/**
 * Plans the two material choices used by a Battle Tower floor's chest pair.
 * Pool indexes are resolved to platform materials by the legacy adapter.
 */
public final class BattleTowerChestSelector {

    private BattleTowerChestSelector() {
    }

    public static ChestPlan select(boolean rewardFloor, boolean useShulkerBox,
                                   RandomGenerator random, int regularPoolSize, int topPoolSize) {
        if (regularPoolSize <= 0 || topPoolSize <= 0) {
            throw new IllegalArgumentException("Treasure pools must not be empty");
        }
        if (rewardFloor) {
            return new ChestPlan(true, useShulkerBox, -1, random.nextInt(topPoolSize));
        }
        int first = random.nextInt(regularPoolSize);
        int second = random.nextInt(regularPoolSize);
        return new ChestPlan(false, false, first, second);
    }

    public record ChestPlan(boolean rewardFloor, boolean useShulkerBox,
                            int firstMaterialIndex, int secondMaterialIndex) {
    }
}
