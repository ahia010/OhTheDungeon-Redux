package io.github.ahia010.otd.api.generation;

import java.util.Map;
import java.util.Objects;

/**
 * A platform-neutral piece in a generated plan.
 *
 * <p>Coordinates are relative to the plan origin. The platform adapter is
 * responsible for turning the template identifier into actual world changes.</p>
 */
public record DungeonPiece(
        String templateId,
        int x,
        int y,
        int z,
        Map<String, String> properties
) {
    public DungeonPiece {
        if (templateId == null || templateId.isBlank()) {
            throw new IllegalArgumentException("templateId must not be blank");
        }
        properties = Map.copyOf(Objects.requireNonNull(properties, "properties"));
    }
}
