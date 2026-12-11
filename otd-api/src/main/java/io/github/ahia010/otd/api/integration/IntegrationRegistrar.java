package io.github.ahia010.otd.api.integration;

/**
 * Registration service exposed by OTD through the Bukkit ServicesManager.
 * Independent integration plugins can register without becoming hard
 * dependencies of the OTD core.
 */
public interface IntegrationRegistrar {

    /**
     * Registers a provider. Registrations before activation are enabled as part
     * of the startup batch; registrations after activation are enabled
     * immediately.
     */
    void register(IntegrationProvider provider);

    /**
     * Unregisters a provider and immediately releases it when active.
     * Safe to call from an integration plugin's onDisable method.
     */
    void unregister(String integrationId);
}
