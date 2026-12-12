package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperYamlConfigRepositoryTest {

    @TempDir
    Path dataDirectory;

    @Test
    void legacyWorldFileInheritsSchemaVersionFromGlobalFile() throws Exception {
        Files.createDirectories(dataDirectory.resolve("worlds"));
        Files.writeString(dataDirectory.resolve("global.yml"), "version: 13\nlanguage: en\n");
        Files.writeString(dataDirectory.resolve("worlds/survival.yml"), "distance: 80\n");

        PaperYamlConfigRepository repository = new PaperYamlConfigRepository(dataDirectory);

        ConfigSnapshot snapshot = repository.load("otd:world:survival").orElseThrow();

        assertEquals(13, snapshot.version());
        assertEquals(80, snapshot.values().get("distance"));
    }

    @Test
    void legacyWorldFileUsesExplicitGlobalSchemaMarkerWhenPresent() throws Exception {
        Files.createDirectories(dataDirectory.resolve("worlds"));
        Files.writeString(dataDirectory.resolve("global.yml"), "version: 8\n_otd_schema_version: 14\n");
        Files.writeString(dataDirectory.resolve("worlds/survival.yml"), "distance: 62\n");

        PaperYamlConfigRepository repository = new PaperYamlConfigRepository(dataDirectory);

        ConfigSnapshot snapshot = repository.load("otd:world:survival").orElseThrow();

        assertEquals(14, snapshot.version());
    }

    @Test
    void explicitWorldSchemaMarkerTakesPrecedenceOverGlobalVersion() throws Exception {
        Files.createDirectories(dataDirectory.resolve("worlds"));
        Files.writeString(dataDirectory.resolve("global.yml"), "_otd_schema_version: 14\n");
        Files.writeString(dataDirectory.resolve("worlds/survival.yml"), "_otd_schema_version: 12\ndistance: 62\n");

        PaperYamlConfigRepository repository = new PaperYamlConfigRepository(dataDirectory);

        ConfigSnapshot snapshot = repository.load("otd:world:survival").orElseThrow();

        assertEquals(12, snapshot.version());
        assertEquals(62, snapshot.values().get("distance"));
    }

    @Test
    void savesAndReloadsSnapshotWithoutLosingItsSchemaVersion() {
        PaperYamlConfigRepository repository = new PaperYamlConfigRepository(dataDirectory);
        ConfigSnapshot expected = new ConfigSnapshot("otd:world:survival", 14, Map.of(
                "generator", Map.of("enabled", true, "weight", 3),
                "distance", 62
        ));

        repository.save(expected);

        assertTrue(Files.isDirectory(dataDirectory.resolve("worlds")));
        assertEquals(expected, repository.load("otd:world:survival").orElseThrow());
    }

    @Test
    void hashedWorldFileStoresAndValidatesItsLogicalName() throws Exception {
        PaperYamlConfigRepository repository = new PaperYamlConfigRepository(dataDirectory);
        ConfigSnapshot source = new ConfigSnapshot(
                "otd:world:海洋生存",
                14,
                Map.of("distance", 80, "enabled", true)
        );

        repository.save(source);

        Path worlds = dataDirectory.resolve("worlds");
        try (var files = Files.list(worlds)) {
            Path worldFile = files.filter(path -> path.getFileName().toString().endsWith(".yml"))
                    .findFirst()
                    .orElseThrow();
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(worldFile.toFile());
            assertEquals("海洋生存", yaml.getString("_otd_world_name"));
        }

        assertEquals(source, repository.load(source.configId()).orElseThrow());
    }
}
