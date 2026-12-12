package io.github.ahia010.otd.generator.spawn;

/**
 * Platform-neutral configuration for one natural dungeon generator.
 *
 * @param generatorId stable namespaced generator identifier
 * @param enabled whether the generator is enabled in the world configuration
 * @param weight configured selection weight
 * @param distanceMultiplier legacy chunk-spacing multiplier
 */
public record DungeonSpawnSetting(
        String generatorId,
        boolean enabled,
        double weight,
        int distanceMultiplier
) {
    public DungeonSpawnSetting {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        if (!Double.isFinite(weight)) {
            throw new IllegalArgumentException("weight must be finite");
        }
        if (distanceMultiplier < 1) {
            throw new IllegalArgumentException("distanceMultiplier must be at least 1");
        }
    }
}
