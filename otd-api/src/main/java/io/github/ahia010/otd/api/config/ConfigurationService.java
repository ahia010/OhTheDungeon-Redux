package io.github.ahia010.otd.api.config;

import java.util.Optional;

/**
 * Stable module-facing contract for loading, migrating and saving configuration.
 *
 * <p>Implementations and storage details belong to their owning modules. Consumers
 * depend on this interface and the immutable {@link ConfigSnapshot} value type.</p>
 */
public interface ConfigurationService {

    Optional<ConfigSnapshot> load(String configId, int targetVersion);

    void save(ConfigSnapshot snapshot);
}
