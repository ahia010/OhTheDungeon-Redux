package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Pure weighted mob roll used by Battle Tower spawners.
 *
 * <p>The ten equally likely outcomes preserve the historical distribution:
 * 3/10 skeleton, 4/10 zombie, 2/10 spider and 1/10 cave spider. The selector
 * consumes exactly one {@code nextInt(10)} draw from the supplied random stream.</p>
 */
public final class BattleTowerMobSelector {

    private BattleTowerMobSelector() {
    }

    public static BattleTowerMob select(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        return switch (random.nextInt(10)) {
            case 0, 1, 2 -> BattleTowerMob.SKELETON;
            case 3, 4, 5, 6 -> BattleTowerMob.ZOMBIE;
            case 7, 8 -> BattleTowerMob.SPIDER;
            case 9 -> BattleTowerMob.CAVE_SPIDER;
            default -> throw new IllegalStateException("RandomGenerator returned a value outside [0, 9]");
        };
    }
}
