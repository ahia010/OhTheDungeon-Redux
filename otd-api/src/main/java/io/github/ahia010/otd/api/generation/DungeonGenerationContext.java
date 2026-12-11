package io.github.ahia010.otd.api.generation;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable, platform-neutral input for a dungeon generation request.
 *
 * <p>This type deliberately contains no Bukkit or Paper objects so generation
 * planning can be tested and computed away from the server thread.</p>
 */
public record DungeonGenerationContext(
        String worldKey,
        long seed,
        Map<String, String> parameters
) {
    public DungeonGenerationContext {
        if (worldKey == null || worldKey.isBlank()) {
            throw new IllegalArgumentException("worldKey must not be blank");
        }
        parameters = Map.copyOf(Objects.requireNonNull(parameters, "parameters"));
    }
}
