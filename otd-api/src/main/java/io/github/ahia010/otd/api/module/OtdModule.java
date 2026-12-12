package io.github.ahia010.otd.api.module;

import java.util.Set;

/**
 * A lifecycle-owned unit assembled by the plugin composition root.
 *
 * <p>Module identifiers must be stable namespaced keys such as
 * {@code otd:configuration}. Dependencies name other modules that must be
 * initialized before this module. Implementations should publish shared
 * services during {@link #initialize(ModuleContext)} and release their own
 * resources in {@link #shutdown(ModuleContext)}.</p>
 */
public interface OtdModule {

    /** Stable namespaced module identifier. */
    String id();

    /** Modules that must be initialized before this module. */
    default Set<String> dependencies() {
        return Set.of();
    }

    /** Initializes this module after all declared dependencies are active. */
    void initialize(ModuleContext context) throws Exception;

    /**
     * Releases module-owned resources. The context remains available while
     * this method runs, so services from dependencies are still accessible.
     * Implementations should tolerate cleanup after partial initialization.
     */
    default void shutdown(ModuleContext context) throws Exception {
    }
}
