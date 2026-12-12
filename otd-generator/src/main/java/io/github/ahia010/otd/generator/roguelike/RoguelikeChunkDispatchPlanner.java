package io.github.ahia010.otd.generator.roguelike;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Creates the ordered delayed-dispatch list for buffered Roguelike chunks.
 *
 * <p>The input set's iteration order is deliberately retained. The legacy
 * Bukkit adapter assigned one additional tick to each accepted chunk and
 * registered completion against the size of the unfiltered critical set.</p>
 */
public final class RoguelikeChunkDispatchPlanner {
    private RoguelikeChunkDispatchPlanner() {
    }

    public static Plan plan(Set<int[]> criticalChunks, Set<String> chunkFilter) {
        Objects.requireNonNull(criticalChunks, "criticalChunks");

        List<ChunkDispatch> dispatches = new ArrayList<>();
        int delayTicks = 0;
        for (int[] chunk : criticalChunks) {
            int chunkX = chunk[0];
            int chunkZ = chunk[1];
            if (chunkFilter != null && !chunkFilter.contains(chunkX + "," + chunkZ)) {
                continue;
            }
            dispatches.add(new ChunkDispatch(chunkX, chunkZ, delayTicks++));
        }
        return new Plan(criticalChunks.size(), dispatches);
    }

    public record ChunkDispatch(int chunkX, int chunkZ, int delayTicks) {
        public ChunkDispatch {
            if (delayTicks < 0) {
                throw new IllegalArgumentException("delayTicks must not be negative");
            }
        }
    }

    public record Plan(int expectedCompletionCount, List<ChunkDispatch> dispatches) {
        public Plan {
            if (expectedCompletionCount < 0) {
                throw new IllegalArgumentException("expectedCompletionCount must not be negative");
            }
            dispatches = List.copyOf(Objects.requireNonNull(dispatches, "dispatches"));
        }
    }
}
