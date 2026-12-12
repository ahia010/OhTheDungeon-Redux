package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigServiceTest {

    @Test
    void upgradesAndPersistsOnlyAfterEveryMigrationSucceeds() {
        InMemoryConfigRepository repository = new InMemoryConfigRepository();
        ConfigSnapshot original = new ConfigSnapshot("otd:world", 1, Map.of("enabled", true));
        repository.save(original);

        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();
        registry.register(migration(1, source -> Map.of(
                "enabled", source.get("enabled"),
                "schema", 2
        )));
        registry.register(migration(2, source -> Map.of(
                "enabled", source.get("enabled"),
                "schema", source.get("schema"),
                "migrated", true
        )));

        ConfigService service = new ConfigService(repository, registry);
        ConfigSnapshot loaded = service.load("otd:world", 3).orElseThrow();

        assertEquals(3, loaded.version());
        assertEquals(true, loaded.values().get("migrated"));
        assertEquals(loaded, repository.load("otd:world").orElseThrow());
    }

    @Test
    void keepsOriginalSnapshotWhenMigrationIsMissing() {
        InMemoryConfigRepository repository = new InMemoryConfigRepository();
        ConfigSnapshot original = new ConfigSnapshot("otd:world", 1, Map.of("enabled", true));
        repository.save(original);

        ConfigService service = new ConfigService(repository, new ConfigMigrationRegistry());

        assertThrows(IllegalStateException.class, () -> service.load("otd:world", 2));
        assertEquals(original, repository.load("otd:world").orElseThrow());
    }

    @Test
    void returnsEmptyWhenConfigurationDoesNotExist() {
        ConfigService service = new ConfigService(
                new InMemoryConfigRepository(),
                new ConfigMigrationRegistry()
        );

        assertFalse(service.load("otd:world", 1).isPresent());
    }

    @Test
    void doesNotRewriteAlreadyCurrentSnapshot() {
        InMemoryConfigRepository repository = new InMemoryConfigRepository();
        ConfigSnapshot current = new ConfigSnapshot("otd:world", 14, Map.of("schema", 14));
        repository.save(current);

        ConfigService service = new ConfigService(repository, new ConfigMigrationRegistry());

        assertTrue(service.load("otd:world", 14).isPresent());
        assertEquals(current, repository.load("otd:world").orElseThrow());
    }

    private static ConfigMigration migration(
            int from,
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
                return from + 1;
            }

            @Override
            public Map<String, Object> migrate(Map<String, Object> source) {
                return action.apply(source);
            }
        };
    }
}
