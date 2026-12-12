package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperWorldConfigRepositoryTest {

    @TempDir
    Path dataDirectory;

    @Test
    void loadsGlobalSchemaAndLegacyWorldFilesIntoOneSnapshot() throws Exception {
        Path worlds = Files.createDirectories(dataDirectory.resolve("worlds"));
        Files.writeString(
                dataDirectory.resolve("global.yml"),
                "version: 11\nfurniture: false\nmap_house: 17\n",
                StandardCharsets.UTF_8
        );
        Files.writeString(
                worlds.resolve("survival.yml"),
                "roguelike:\n  lowerLimit: 48\n  upperLimit: 92\nboss: Vanilla\n",
                StandardCharsets.UTF_8
        );

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot loaded = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();

        assertEquals(11, loaded.version());
        assertEquals(11, loaded.values().get("version"));
        assertEquals(false, loaded.values().get("furniture"));
        assertEquals(17, loaded.values().get("map_house"));
        Map<String, Object> worldsMap = object(loaded.values(), "dict");
        Map<String, Object> survival = object(worldsMap, "survival");
        assertEquals(48, object(survival, "roguelike").get("lowerLimit"));
        assertEquals("Vanilla", survival.get("boss"));
    }

    @Test
    void savesAndReloadsCompositeSnapshotWithLogicalWorldNameMetadata() throws Exception {
        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot source = snapshot(14, map(
                "世界-生存",
                map("roguelike", map("lowerLimit", 42), "boss", "MythicMobs"),
                "survival",
                map("distance", 80),
                "survival.v2",
                map("distance", 81)
        ));

        repository.save(source);

        YamlConfiguration global = YamlConfiguration.loadConfiguration(dataDirectory.resolve("global.yml").toFile());
        assertEquals(14, global.getInt("_otd_schema_version"));
        assertEquals(14, global.getInt("version"));

        Path worlds = dataDirectory.resolve("worlds");
        try (var files = Files.walk(worlds)) {
            assertEquals(3, files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".yml")).count());
        }

        boolean sawLogicalName = false;
        try (var files = Files.walk(worlds)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
                if ("世界-生存".equals(yaml.getString("_otd_world_name"))) {
                    sawLogicalName = true;
                }
            }
        }
        assertTrue(sawLogicalName);

        ConfigSnapshot loaded = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();
        assertEquals(14, loaded.version());
        assertEquals(81, object(loaded.values(), "dict", "survival.v2").get("distance"));
        assertEquals(source.values(), loaded.values());
    }

    @Test
    void metadataBearingWorldFileWinsButLegacySourceIsRetained() throws Exception {
        Path worlds = Files.createDirectories(dataDirectory.resolve("worlds"));
        Path global = dataDirectory.resolve("global.yml");
        Path legacyWorld = worlds.resolve("survival.yml");
        Files.writeString(global, "version: 10\n", StandardCharsets.UTF_8);
        String legacyContents = "distance: 62\n";
        Files.writeString(legacyWorld, legacyContents, StandardCharsets.UTF_8);

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot original = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();

        Map<String, Object> values = mutableMap(original.values());
        object(values, "dict", "survival").put("distance", 99);
        repository.save(new ConfigSnapshot(original.configId(), 14, values));

        ConfigSnapshot loaded = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();
        assertEquals(99, object(loaded.values(), "dict", "survival").get("distance"));
        assertEquals(legacyContents, Files.readString(legacyWorld, StandardCharsets.UTF_8));
        assertTrue(Files.isRegularFile(global));
        assertTrue(Files.isDirectory(dataDirectory.resolve("old")));
    }

    @Test
    void rejectsInvalidCompositeSnapshotBeforeReplacingExistingFiles() throws Exception {
        Path global = dataDirectory.resolve("global.yml");
        String original = "version: 9\nlanguage: en\n";
        Files.writeString(global, original, StandardCharsets.UTF_8);

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot invalid = new ConfigSnapshot(
                PaperWorldConfigRepository.CONFIG_ID,
                14,
                map("version", 14, "dict", "not-a-world-map")
        );

        assertThrows(IllegalArgumentException.class, () -> repository.save(invalid));
        assertEquals(original, Files.readString(global, StandardCharsets.UTF_8));
    }

    @Test
    void returnsEmptyWhenNoLegacyYamlFilesExist() {
        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);

        assertTrue(repository.load(PaperWorldConfigRepository.CONFIG_ID).isEmpty());
    }

    @Test
    void rejectsAnUnrelatedConfigId() {
        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);

        assertThrows(IllegalArgumentException.class, () -> repository.load("otd:global"));
    }

    private static ConfigSnapshot snapshot(int version, Map<String, Object> worlds) {
        return new ConfigSnapshot(
                PaperWorldConfigRepository.CONFIG_ID,
                version,
                map("version", version, "language", "en", "dict", worlds)
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Map<String, Object> source, String... path) {
        Object value = source;
        for (String part : path) {
            value = ((Map<String, Object>) value).get(part);
        }
        return (Map<String, Object>) value;
    }

    private static Map<String, Object> mutableMap(Map<String, Object> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            result.put(entry.getKey(), mutableValue(entry.getValue()));
        }
        return result;
    }

    private static Object mutableValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> nested = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                nested.put((String) entry.getKey(), mutableValue(entry.getValue()));
            }
            return nested;
        }
        if (value instanceof java.util.List<?> list) {
            return list.stream().map(PaperWorldConfigRepositoryTest::mutableValue).toList();
        }
        return value;
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            result.put((String) pairs[index], pairs[index + 1]);
        }
        return result;
    }

    @Test
    void defaultsToCurrentLegacySchemaWhenOnlyWorldFilesExist() throws Exception {
        Path worlds = Files.createDirectories(dataDirectory.resolve("worlds"));
        Files.writeString(worlds.resolve("survival.yml"), "distance: 62\n", StandardCharsets.UTF_8);

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot loaded = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();

        assertEquals(14, loaded.version());
        assertEquals(62, object(object(loaded.values(), "dict"), "survival").get("distance"));
    }

    @Test
    void removedWorldsStayAbsentEvenWhenLegacyFilesAreRetained() throws Exception {
        Path worlds = Files.createDirectories(dataDirectory.resolve("worlds"));
        Path legacyFile = worlds.resolve("abandoned.yml");
        Files.writeString(dataDirectory.resolve("global.yml"), "version: 14\n", StandardCharsets.UTF_8);
        Files.writeString(legacyFile, "distance: 62\n", StandardCharsets.UTF_8);

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);
        ConfigSnapshot original = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();
        Map<String, Object> values = mutableMap(original.values());
        object(values, "dict").clear();

        repository.save(new ConfigSnapshot(original.configId(), 14, values));

        ConfigSnapshot loaded = repository.load(PaperWorldConfigRepository.CONFIG_ID).orElseThrow();
        assertTrue(object(loaded.values(), "dict").isEmpty());
        assertTrue(Files.isRegularFile(legacyFile));
    }

    @Test
    void activeWorldManifestFailsClosedWhenAListedWorldIsMissing() throws Exception {
        Files.writeString(
                dataDirectory.resolve("global.yml"),
                "version: 14\n_otd_world_names:\n  - missing-world\n",
                StandardCharsets.UTF_8
        );

        PaperWorldConfigRepository repository = new PaperWorldConfigRepository(dataDirectory);

        assertThrows(
                PaperWorldConfigRepository.ConfigStorageException.class,
                () -> repository.load(PaperWorldConfigRepository.CONFIG_ID)
        );
    }
}
