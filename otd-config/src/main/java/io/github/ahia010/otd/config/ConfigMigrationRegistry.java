package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Registry and executor for forward-only configuration migrations.
 */
public final class ConfigMigrationRegistry {

    private final Map<MigrationKey, ConfigMigration> migrations = new HashMap<>();

    public void register(ConfigMigration migration) {
        Objects.requireNonNull(migration, "migration");
        String configId = Objects.requireNonNull(migration.configId(), "migration.configId()");
        if (configId.isBlank()) {
            throw new IllegalArgumentException("migration configId must not be blank");
        }
        if (migration.fromVersion() < 0 || migration.toVersion() != migration.fromVersion() + 1) {
            throw new IllegalArgumentException("migrations must advance exactly one non-negative version");
        }

        MigrationKey key = new MigrationKey(configId, migration.fromVersion());
        ConfigMigration previous = migrations.putIfAbsent(key, migration);
        if (previous != null) {
            throw new IllegalStateException(
                    "Migration already registered for " + configId + " version " + migration.fromVersion()
            );
        }
    }

    public ConfigSnapshot migrate(ConfigSnapshot source, int targetVersion) {
        Objects.requireNonNull(source, "source");
        if (targetVersion < source.version()) {
            throw new IllegalArgumentException("configuration downgrade is not supported");
        }

        Map<String, Object> values = new LinkedHashMap<>(source.values());
        int currentVersion = source.version();

        while (currentVersion < targetVersion) {
            ConfigMigration migration = migrations.get(new MigrationKey(source.configId(), currentVersion));
            if (migration == null) {
                throw new IllegalStateException(
                        "Missing migration for " + source.configId() + " from version " + currentVersion
                );
            }

            Map<String, Object> migrated = Objects.requireNonNull(
                    migration.migrate(java.util.Collections.unmodifiableMap(values)),
                    "migration result"
            );
            values = new LinkedHashMap<>(migrated);
            currentVersion = migration.toVersion();
        }

        return new ConfigSnapshot(source.configId(), currentVersion, values);
    }

    private record MigrationKey(String configId, int fromVersion) {
    }
}
