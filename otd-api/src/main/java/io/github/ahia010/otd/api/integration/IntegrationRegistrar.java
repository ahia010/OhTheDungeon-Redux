package io.github.ahia010.otd.api.integration;

/**
 * Registration service exposed by OTD through the Bukkit ServicesManager.
 * Independent integration plugins can register without becoming hard
 * dependencies of the OTD core.
 */
public interface IntegrationRegistrar {

    void register(IntegrationProvider provider);
}
