package io.github.ahia010.otd.api.generation;

import java.util.List;
import java.util.Objects;

/**
 * Immutable output of the planning stage. It does not mutate a Minecraft world.
 */
public record DungeonPlan(
        String generatorId,
        long seed,
        List<DungeonPiece> pieces
) {
    public DungeonPlan {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        pieces = List.copyOf(Objects.requireNonNull(pieces, "pieces"));
    }
}
