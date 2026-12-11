package io.github.ahia010.otd.core;

import io.github.ahia010.otd.core.generation.DungeonGeneratorRegistry;

import java.util.concurrent.atomic.AtomicBoolean;

/** Owns platform-neutral runtime services for one plugin enable cycle. */
public final class DungeonRuntime implements AutoCloseable {

    private final AtomicBoolean closed = new AtomicBoolean();
    private final DungeonGeneratorRegistry generators = new DungeonGeneratorRegistry();

    public DungeonGeneratorRegistry generators() {
        ensureOpen();
        return generators;
    }

    public boolean isClosed() {
        return closed.get();
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            generators.clear();
        }
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("Dungeon runtime is closed");
        }
    }
}
