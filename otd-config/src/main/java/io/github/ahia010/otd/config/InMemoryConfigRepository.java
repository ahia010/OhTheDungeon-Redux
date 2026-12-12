package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe repository implementation for tests and non-persistent tools. */
public final class InMemoryConfigRepository implements ConfigRepository {

    private final Map<String, ConfigSnapshot> snapshots = new ConcurrentHashMap<>();

    @Override
    public Optional<ConfigSnapshot> load(String configId) {
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId must not be blank");
        }
        return Optional.ofNullable(snapshots.get(configId));
    }

    @Override
    public void save(ConfigSnapshot snapshot) {
        if (snapshot == null) {
            throw new NullPointerException("snapshot");
        }
        snapshots.put(snapshot.configId(), snapshot);
    }
}
