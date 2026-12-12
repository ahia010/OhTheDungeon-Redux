package io.github.ahia010.otd.generator.spawn;

/**
 * A deterministic, platform-neutral decision to attempt a dungeon in a chunk.
 *
 * <p>This does not mean the dungeon was generated. Biome exclusions, terrain
 * suitability, duplicate-generation checks and all world mutations belong to
 * the platform/application stage.</p>
 */
public record DungeonSpawnDecision(
        String generatorId,
        int chunkX,
        int chunkZ,
        int effectiveDistance
) {
    public DungeonSpawnDecision {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        if (effectiveDistance < 1) {
            throw new IllegalArgumentException("effectiveDistance must be positive");
        }
    }
}
