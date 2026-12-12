package io.github.ahia010.otd.api.generation;

import java.util.List;
import java.util.Optional;

/**
 * Stable cross-module contract for registering and locating dungeon generators.
 *
 * <p>Registry implementations own concurrency and lifecycle details. Consumers
 * interact with generator providers through this API instead of depending on
 * the generator module's implementation classes.</p>
 */
public interface DungeonGeneratorRegistry {

    void register(DungeonGenerator generator);

    Optional<DungeonGenerator> find(String id);

    List<String> ids();

    int size();
}
