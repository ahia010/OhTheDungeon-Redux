package io.github.ahia010.otd.generator.spawn;

/**
 * Platform-neutral block coordinates used to sample a natural dungeon's
 * candidate chunk. The legacy generator samples seven blocks from the
 * chunk's minimum X/Z corner (not the geometric center).
 */
public record NaturalDungeonSpawnLocation(int blockX, int blockZ) {

    public static NaturalDungeonSpawnLocation fromChunk(int chunkX, int chunkZ) {
        // Keep the legacy int arithmetic, including its overflow behavior.
        return new NaturalDungeonSpawnLocation(chunkX * 16 + 7, chunkZ * 16 + 7);
    }
}
