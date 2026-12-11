package io.github.ahia010.otd.generator.spawn;

import io.github.ahia010.otd.generator.random.WeightedSelector;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Pure planner for the natural dungeon spawn selection used by the legacy
 * {@code DungeonPopulator}.
 *
 * <p>The weighted choice uses the caller-provided random stream. Spacing uses
 * a separate random stream derived from world seed, world name and chunk
 * coordinates, matching the original algorithm. This class never accesses
 * Bukkit, Paper, chunks, biomes or world state.</p>
 */
public final class DungeonSpawnPlanner {

    private DungeonSpawnPlanner() {
    }

    /**
     * Chooses one configured generator and checks whether the supplied chunk
     * is an eligible spacing candidate.
     *
     * @param selectionRandom random stream supplied by the generation caller
     * @param worldSeed world seed
     * @param worldName world name used by the legacy seed formula
     * @param chunkX chunk X coordinate
     * @param chunkZ chunk Z coordinate
     * @param configuredDistance configured spacing
     * @param options configured eligible generators
     * @return a decision only when a weighted generator is selected and spacing matches
     */
    public static Optional<DungeonSpawnDecision> plan(
            RandomGenerator selectionRandom,
            long worldSeed,
            String worldName,
            int chunkX,
            int chunkZ,
            int configuredDistance,
            List<DungeonSpawnOption> options
    ) {
        Objects.requireNonNull(selectionRandom, "selectionRandom");
        if (worldName == null || worldName.isBlank()) {
            throw new IllegalArgumentException("worldName must not be blank");
        }
        Objects.requireNonNull(options, "options");

        WeightedSelector<DungeonSpawnOption> selector = new WeightedSelector<>(selectionRandom);
        for (DungeonSpawnOption option : options) {
            selector.add(option.weight(), option);
        }

        Optional<DungeonSpawnOption> selected = selector.choose();
        if (selected.isEmpty()) {
            return Optional.empty();
        }

        int distance = effectiveDistance(configuredDistance, selected.get().distanceMultiplier());
        if (distance < 1) {
            return Optional.empty();
        }

        long spacingSeed = worldSeed
                + worldName.hashCode()
                + (2027L * (long) (chunkX / distance))
                + (1987L * (long) (chunkZ / distance));

        Random spacingRandom = new Random(spacingSeed);
        int xUse = (chunkX + spacingRandom.nextInt()) % distance;
        int zUse = (chunkZ + spacingRandom.nextInt()) % distance;

        if (xUse != 0 || zUse != 0) {
            return Optional.empty();
        }

        return Optional.of(new DungeonSpawnDecision(
                selected.get().generatorId(),
                chunkX,
                chunkZ,
                distance
        ));
    }

    /**
     * Preserves the legacy rule: only configured distances below 25 are
     * multiplied by the selected generator's spacing constant.
     *
     * @return positive spacing, or -1 when the configuration is invalid/overflows
     */
    public static int effectiveDistance(int configuredDistance, int multiplier) {
        if (configuredDistance < 1 || multiplier < 1) {
            return -1;
        }
        if (configuredDistance >= 25) {
            return configuredDistance;
        }
        try {
            return Math.multiplyExact(configuredDistance, multiplier);
        } catch (ArithmeticException ignored) {
            return -1;
        }
    }
}
