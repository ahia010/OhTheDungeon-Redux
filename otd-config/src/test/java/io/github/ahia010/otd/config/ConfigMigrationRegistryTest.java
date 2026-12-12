package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigMigrationRegistryTest {

    @Test
    void appliesSequentialMigrations() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();
        registry.register(migration(1, 2, source -> Map.of(
                "world", source.get("world"),
                "generation-enabled", true
        )));
        registry.register(migration(2, 3, source -> Map.of(
                "world", source.get("world"),
                "generation-enabled", source.get("generation-enabled"),
                "schema", "v3"
        )));

        ConfigSnapshot result = registry.migrate(
                new ConfigSnapshot("otd:world", 1, Map.of("world", "survival")),
                3
        );

        assertEquals(3, result.version());
        assertEquals("survival", result.values().get("world"));
        assertEquals(true, result.values().get("generation-enabled"));
        assertEquals("v3", result.values().get("schema"));
    }

    @Test
    void failsWithActionableMessageWhenMigrationIsMissing() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> registry.migrate(new ConfigSnapshot("otd:world", 1, Map.of()), 2)
        );

        assertTrue(error.getMessage().contains("otd:world"));
        assertTrue(error.getMessage().contains("version 1"));
    }

    @Test
    void rejectsDuplicateMigrationSteps() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();
        registry.register(migration(1, 2, source -> source));

        assertThrows(IllegalStateException.class, () -> registry.register(migration(1, 2, source -> source)));
    }

    @Test
    void rejectsVersionSkipsAndDowngrades() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();

        assertThrows(IllegalArgumentException.class, () -> registry.register(migration(1, 3, source -> source)));
        assertThrows(
                IllegalArgumentException.class,
                () -> registry.migrate(new ConfigSnapshot("otd:world", 2, Map.of()), 1)
        );
    }

    @Test
    void doesNotAllowMigrationToMutateTheInputMap() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();
        registry.register(migration(1, 2, source -> {
            source.put("illegal", true);
            return source;
        }));

        assertThrows(
                UnsupportedOperationException.class,
                () -> registry.migrate(new ConfigSnapshot("otd:world", 1, Map.of()), 2)
        );
    }

    private static ConfigMigration migration(
            int from,
            int to,
            java.util.function.Function<Map<String, Object>, Map<String, Object>> action
    ) {
        return new ConfigMigration() {
            @Override
            public String configId() {
                return "otd:world";
            }

            @Override
            public int fromVersion() {
                return from;
            }

            @Override
            public int toVersion() {
                return to;
            }

            @Override
            public Map<String, Object> migrate(Map<String, Object> source) {
                return action.apply(source);
            }
        };
    }
}
