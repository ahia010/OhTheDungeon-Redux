package io.github.ahia010.otd.generator.battletower;

/**
 * Legacy Battle Tower terrain sample position derived from a chunk coordinate.
 * Arithmetic intentionally retains Java int overflow behavior.
 */
public record BattleTowerSpawnLocation(int x, int z) {
    public static BattleTowerSpawnLocation fromChunk(int chunkX, int chunkZ) {
        return new BattleTowerSpawnLocation(chunkX * 16 + 7, chunkZ * 16 + 7);
    }
}
