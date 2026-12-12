package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.api.config.ConfigurationService;
import java.util.Objects;
import java.util.Optional;

/**
 * Loads and upgrades immutable configuration snapshots.
 * A failed migration never replaces the stored snapshot.
 */
public final class ConfigService implements ConfigurationService {

    private final ConfigRepository repository;
    private final ConfigMigrationRegistry migrations;

    public ConfigService(ConfigRepository repository, ConfigMigrationRegistry migrations) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.migrations = Objects.requireNonNull(migrations, "migrations");
    }

    public Optional<ConfigSnapshot> load(String configId, int targetVersion) {
        Optional<ConfigSnapshot> stored = repository.load(configId);
        if (stored.isEmpty()) {
            return Optional.empty();
        }

        ConfigSnapshot current = stored.get();
        if (current.version() == targetVersion) {
            return stored;
        }

        ConfigSnapshot upgraded = migrations.migrate(current, targetVersion);
        repository.save(upgraded);
        return Optional.of(upgraded);
    }

    public void save(ConfigSnapshot snapshot) {
        repository.save(Objects.requireNonNull(snapshot, "snapshot"));
    }
}
