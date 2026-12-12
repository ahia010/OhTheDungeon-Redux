package io.github.ahia010.otd.config;

import java.util.Map;

/**
 * One explicit, forward-only configuration schema migration.
 *
 * <p>Migrations are deliberately one version at a time. This makes upgrades
 * composable and allows the registry to report exactly which step is missing.</p>
 */
public interface ConfigMigration {

    String configId();

    int fromVersion();

    int toVersion();

    /**
     * Produces the next configuration values. The input map is unmodifiable.
     */
    Map<String, Object> migrate(Map<String, Object> source);
}
