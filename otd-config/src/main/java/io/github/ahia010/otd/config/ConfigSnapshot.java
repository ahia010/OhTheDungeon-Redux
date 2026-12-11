package io.github.ahia010.otd.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable top-level view of one versioned configuration document.
 *
 * <p>Nested values are treated as opaque configuration values. Migration
 * implementations must not mutate nested objects received from a snapshot.</p>
 */
public record ConfigSnapshot(String configId, int version, Map<String, Object> values) {

    public ConfigSnapshot {
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId must not be blank");
        }
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        values = Collections.unmodifiableMap(
                new LinkedHashMap<>(Objects.requireNonNull(values, "values"))
        );
    }
}
