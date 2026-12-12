package io.github.ahia010.otd.generator.roguelike;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Creates generation IDs that do not collide with currently tracked generations. */
public final class RoguelikeGenerationIdFactory {
    private RoguelikeGenerationIdFactory() {
    }

    public static UUID next(RoguelikeGenerationTracker tracker, Supplier<UUID> idSupplier) {
        Objects.requireNonNull(tracker, "tracker");
        Objects.requireNonNull(idSupplier, "idSupplier");
        UUID id;
        do {
            id = Objects.requireNonNull(idSupplier.get(), "generated id");
        } while (tracker.contains(id));
        return id;
    }
}
