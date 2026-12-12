package io.github.ahia010.otd.generator.spawn;

/**
 * A configured dungeon generator eligible for natural world generation.
 *
 * @param generatorId stable namespaced generator identifier
 * @param weight weighted-selection value; non-positive values are ignored
 * @param distanceMultiplier multiplier used when the configured spacing is below 25
 */
public record DungeonSpawnOption(String generatorId, double weight, int distanceMultiplier) {

    public DungeonSpawnOption {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        if (distanceMultiplier < 1) {
            throw new IllegalArgumentException("distanceMultiplier must be at least 1");
        }
        if (!Double.isFinite(weight)) {
            throw new IllegalArgumentException("weight must be finite");
        }
    }
}
