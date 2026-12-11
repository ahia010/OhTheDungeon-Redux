package io.github.ahia010.otd.api.integration;

/**
 * Optional third-party integration loaded by OTD's integration manager.
 *
 * <p>Implementations must not link optional plugin API classes from static
 * initializers or constructors. Check dependencies in {@link #isAvailable}
 * and resolve optional API classes only after that check succeeds.</p>
 */
public interface IntegrationProvider {

    /**
     * Stable namespaced id, for example {@code otd:mythicmobs}.
     */
    String id();

    /**
     * Higher priority providers are enabled first and disabled last.
     */
    default int priority() {
        return 0;
    }

    /**
     * Called before enable. Return false when the optional dependency or
     * required capability is unavailable.
     */
    default boolean isAvailable(IntegrationContext context) {
        return true;
    }

    /**
     * Starts this integration. Failure is isolated and will not prevent other
     * integrations or the dungeon core from loading.
     */
    void enable(IntegrationContext context) throws Exception;

    /**
     * Releases resources created during enable. Must be safe after a partial
     * enable attempt.
     */
    default void disable() throws Exception {
    }
}
