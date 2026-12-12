package io.github.ahia010.otd.api.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Deeply immutable snapshot of one versioned YAML/JSON configuration document.
 *
 * <p>Values are restricted to configuration-tree types: null, strings,
 * booleans, numbers, characters, enums, UUIDs, maps with string keys and
 * collections. Nested maps, lists and sets are copied recursively, preventing
 * an asynchronous persistence task from observing later mutations of the
 * caller's configuration object graph.</p>
 */
public record ConfigSnapshot(String configId, int version, Map<String, Object> values) {

    public ConfigSnapshot {
        if (configId == null || configId.isBlank()) {
            throw new IllegalArgumentException("configId must not be blank");
        }
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        values = freezeMap(Objects.requireNonNull(values, "values"));
    }

    private static Map<String, Object> freezeMap(Map<?, ?> source) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("configuration map keys must be strings");
            }
            copy.put(key, freezeValue(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static Object freezeValue(Object value) {
        if (value == null
                || value instanceof String
                || value instanceof Boolean
                || value instanceof Number
                || value instanceof Character
                || value instanceof Enum<?>
                || value instanceof UUID) {
            return value;
        }

        if (value instanceof Map<?, ?> map) {
            return freezeMap(map);
        }

        if (value instanceof Set<?> set) {
            Set<Object> copy = new LinkedHashSet<>();
            for (Object item : set) {
                copy.add(freezeValue(item));
            }
            return Collections.unmodifiableSet(copy);
        }

        if (value instanceof Collection<?> collection) {
            List<Object> copy = new ArrayList<>(collection.size());
            for (Object item : collection) {
                copy.add(freezeValue(item));
            }
            return Collections.unmodifiableList(copy);
        }

        throw new IllegalArgumentException(
                "Unsupported mutable configuration value type: " + value.getClass().getName()
        );
    }
}
