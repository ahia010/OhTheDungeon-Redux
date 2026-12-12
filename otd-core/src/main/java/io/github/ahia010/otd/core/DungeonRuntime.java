package io.github.ahia010.otd.core;

import io.github.ahia010.otd.core.module.ModuleManager;

import java.util.concurrent.atomic.AtomicBoolean;

/** Owns platform-neutral runtime lifecycle and module coordination for one plugin enable cycle. */
public final class DungeonRuntime implements AutoCloseable {

    private final AtomicBoolean closed = new AtomicBoolean();
    private final ModuleManager modules = new ModuleManager();

    /** Module lifecycle and module-scoped service registry owned by this runtime instance. */
    public ModuleManager modules() {
        ensureOpen();
        return modules;
    }

    public boolean isClosed() {
        return closed.get();
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            modules.close();
        }
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("Dungeon runtime is closed");
        }
    }
}
