package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RoguelikeGenerationIdFactoryTest {
    @Test
    void retriesIdsAlreadyOwnedByActiveGenerations() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        UUID existing = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID available = UUID.fromString("00000000-0000-0000-0000-000000000002");
        tracker.register(existing, 1);
        AtomicInteger attempts = new AtomicInteger();

        UUID result = RoguelikeGenerationIdFactory.next(tracker, () ->
                attempts.getAndIncrement() == 0 ? existing : available);

        assertEquals(available, result);
        assertEquals(2, attempts.get());
    }

    @Test
    void rejectsNullDependenciesAndNullGeneratedIds() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        assertThrows(NullPointerException.class,
                () -> RoguelikeGenerationIdFactory.next(null, UUID::randomUUID));
        assertThrows(NullPointerException.class,
                () -> RoguelikeGenerationIdFactory.next(tracker, null));
        assertThrows(NullPointerException.class,
                () -> RoguelikeGenerationIdFactory.next(tracker, () -> null));
    }
}
