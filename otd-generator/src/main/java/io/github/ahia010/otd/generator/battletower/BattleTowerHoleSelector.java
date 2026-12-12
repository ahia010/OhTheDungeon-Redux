package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Reproduces the legacy Battle Tower random floor-hole candidate roll.
 *
 * <p>A {@code null} result means the legacy geometry filter rejected this
 * candidate. Both random draws are still consumed in their original order.</p>
 */
public final class BattleTowerHoleSelector {

    private BattleTowerHoleSelector() {
    }

    public static BattleTowerHoleCandidate nextCandidate(RandomGenerator random) {
        Objects.requireNonNull(random, "random");

        int offsetX = 5 - random.nextInt(12);
        int offsetZ = 5 - random.nextInt(10);

        if (offsetZ < -2 && offsetX < 4 && offsetX > -5
                && offsetX != 1 && offsetX != -2) {
            return null;
        }

        return new BattleTowerHoleCandidate(offsetX, offsetZ);
    }
}
