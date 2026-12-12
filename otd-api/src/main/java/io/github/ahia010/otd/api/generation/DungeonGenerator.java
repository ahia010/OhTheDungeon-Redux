package io.github.ahia010.otd.api.generation;

/**
 * Extension point for OTD and third-party dungeon planners.
 *
 * <p>Implementations must only calculate a plan. They must not read or mutate
 * Bukkit/Paper worlds, chunks, blocks, or entities.</p>
 */
public interface DungeonGenerator {

    /** Stable namespaced identifier, for example {@code otd:classic}. */
    String id();

    /** Creates a deterministic plan from the supplied context. */
    DungeonPlan generate(DungeonGenerationContext context);
}
