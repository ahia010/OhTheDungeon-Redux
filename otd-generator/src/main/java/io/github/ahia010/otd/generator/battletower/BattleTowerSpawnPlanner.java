package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Coordinates ordered, platform-neutral Battle Tower spawn decisions. */
public final class BattleTowerSpawnPlanner {
    private BattleTowerSpawnPlanner() { }

    public static BattleTowerSpawnDecision plan(Random random, int surfaceY,
            IntSupplier configuredBottom, Supplier<Set<BattleTowerBiomeTag>> biomeTags) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(configuredBottom, "configuredBottom");
        Objects.requireNonNull(biomeTags, "biomeTags");

        BattleTowerType type = BattleTowerTypeSelector.selectLazy(random, biomeTags);
        int bottom = configuredBottom.getAsInt();
        boolean underground = BattleTowerTypeSelector.chooseUnderground(random, surfaceY, bottom);
        return new BattleTowerSpawnDecision(type, underground);
    }
}
