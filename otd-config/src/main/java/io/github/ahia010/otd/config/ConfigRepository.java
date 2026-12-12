package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import java.util.Optional;

/**
 * Persistence boundary for versioned configuration snapshots.
 * Implementations must persist the complete immutable snapshot or leave the
 * previous value intact. Platform APIs must not leak into this contract.
 */
public interface ConfigRepository {
    Optional<ConfigSnapshot> load(String configId);
    void save(ConfigSnapshot snapshot);
}
