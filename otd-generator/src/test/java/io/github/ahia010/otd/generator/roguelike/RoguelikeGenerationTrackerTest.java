package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class RoguelikeGenerationTrackerTest {
    @Test void completesOnlyWhenLastRegisteredChunkFinishes() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        UUID id = UUID.randomUUID();
        tracker.register(id, 3);
        assertTrue(tracker.isActive(id));
        assertFalse(tracker.completeChunk(id));
        assertFalse(tracker.completeChunk(id));
        assertTrue(tracker.isActive(id));
        assertTrue(tracker.completeChunk(id));
        assertFalse(tracker.isActive(id));
        assertFalse(tracker.completeChunk(id));
    }

    @Test void preservesLegacyZeroChunkRegistrationBehavior() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        UUID id = UUID.randomUUID();
        tracker.register(id, 0);
        assertTrue(tracker.contains(id));
        assertFalse(tracker.completeChunk(id));
        assertTrue(tracker.contains(id));
    }

    @Test void validatesRegistrationAndIdentifiers() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        assertThrows(NullPointerException.class, () -> tracker.register(null, 1));
        assertThrows(IllegalArgumentException.class, () -> tracker.register(UUID.randomUUID(), -1));
        assertThrows(NullPointerException.class, () -> tracker.isActive(null));
    }

    @Test void tracksIndependentGenerations() {
        RoguelikeGenerationTracker tracker = new RoguelikeGenerationTracker();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        tracker.register(first, 1);
        tracker.register(second, 2);
        assertEquals(2, tracker.activeCount());
        assertTrue(tracker.completeChunk(first));
        assertTrue(tracker.isActive(second));
        assertEquals(1, tracker.activeCount());
    }
}
