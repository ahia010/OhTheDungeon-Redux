package io.github.ahia010.otd.generator.roguelike;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Thread-safe completion counter for asynchronous Roguelike chunk commits. */
public final class RoguelikeGenerationTracker {
    private final Map<UUID, Integer> active = new HashMap<>();

    public synchronized boolean contains(UUID generationId) {
        return active.containsKey(Objects.requireNonNull(generationId, "generationId"));
    }

    public synchronized void register(UUID generationId, int expectedChunks) {
        Objects.requireNonNull(generationId, "generationId");
        if (expectedChunks < 0) throw new IllegalArgumentException("expectedChunks must not be negative");
        active.put(generationId, expectedChunks);
    }

    public synchronized boolean isActive(UUID generationId) {
        return active.containsKey(Objects.requireNonNull(generationId, "generationId"));
    }

    /** Returns true exactly once when the registered count transitions from one to zero. */
    public synchronized boolean completeChunk(UUID generationId) {
        Objects.requireNonNull(generationId, "generationId");
        Integer count = active.get(generationId);
        if (count == null) return false;
        count--;
        active.put(generationId, count);
        if (count == 0) {
            active.remove(generationId);
            return true;
        }
        return false;
    }

    public synchronized int activeCount() { return active.size(); }
}
