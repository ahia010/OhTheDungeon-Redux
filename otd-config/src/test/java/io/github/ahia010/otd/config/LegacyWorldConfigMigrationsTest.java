package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyWorldConfigMigrationsTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14})
    void upgradesEveryRecordedSchemaVersionWithLegacyFieldSemantics(int sourceVersion) {
        ConfigSnapshot source = fixture(sourceVersion, 50);

        ConfigSnapshot migrated = LegacyWorldConfigMigrations.migrateAndNormalize(
                source,
                LegacyWorldConfigMigrations.CURRENT_VERSION
        );

        assertEquals(14, migrated.version());
        assertEquals(14, number(migrated.values(), "version"));
        assertEquals(false, migrated.values().get("furniture"));
        assertEquals(30, number(migrated.values(), "dungeon_world", "dungeon_count"));

        Map<String, Object> world = object(migrated.values(), "dict", "legacy_world");

        assertEquals(sourceVersion <= 0 ? "BOX" : "CUSTOM",
                object(world, "battletower").get("chest"));
        assertEquals(sourceVersion <= 2 ? 10 : 99,
                number(migrated.values(), "rollCoolDownInSecond"));
        assertEquals(sourceVersion <= 2,
                world.get("egg_change_spawner"));

        assertEquals(sourceVersion <= 1 ? 3 : 99, number(world, "smoofy_weight"));
        assertEquals(sourceVersion <= 1,
                object(world, "smoofydungeon").get("Skeleton"));

        assertEquals(sourceVersion <= 4 ? 3 : 99, number(world, "draylar_weight"));
        assertEquals(sourceVersion > 4,
                object(world, "draylar_battletower").get("doNaturalSpawn"));

        assertEquals(sourceVersion <= 5 ? false : true, world.get("silk_vanilla_spawner"));
        assertEquals(sourceVersion <= 6 ? 3 : 99, number(world, "antman_weight"));
        assertEquals(sourceVersion > 6,
                object(world, "ant_man_dungeon").get("doNaturalSpawn"));

        assertEquals(sourceVersion <= 7 ? 3 : 99, number(world, "aether_weight"));
        assertEquals(sourceVersion <= 7 ? 180 : 77, number(world, "aether_dungeon", "height"));
        assertEquals(sourceVersion > 7,
                object(world, "aether_dungeon").get("doNaturalSpawn"));
        assertEquals(sourceVersion <= 7 ? false : true, world.get("prevent_spawner_dropping"));

        assertEquals(sourceVersion <= 8 ? 3 : 99, number(world, "lich_weight"));
        assertEquals(sourceVersion <= 8,
                object(world, "lich_tower").get("doArt"));

        assertEquals(sourceVersion <= 10 ? -1 : 43, number(migrated.values(), "map_house"));
        assertEquals(sourceVersion <= 10 ? true : false,
                object(world, "roguelike", "themes").get("forest"));
        assertEquals(sourceVersion <= 10 ? 0 : 99,
                number(world, "spawner_rejection_rate"));

        assertEquals(sourceVersion <= 11,
                object(migrated.values(), "custom_dungeon").isEmpty());
        assertEquals(sourceVersion <= 11 ? 3 : 99, number(world, "custom_dungeon_weight"));
        assertEquals(sourceVersion <= 11,
                list(world, "custom_dungeons").isEmpty());

        assertEquals(sourceVersion <= 12 ? 3 : 99, number(world, "castle_weight"));
        assertEquals(sourceVersion <= 12 ? "Vanilla" : "MythicMobs", world.get("boss"));
        assertEquals(sourceVersion <= 12 ? 5 : 99, number(world, "chance"));
        assertEquals(sourceVersion <= 12 ? 5 : 22, number(world, "worldParameter", "bottom"));

        Map<String, Object> plotWorld = object(migrated.values(), "dict",
                LegacyWorldConfigMigrations.PLOT_WORLD_NAME);
        for (String generator : List.of(
                "aether_dungeon",
                "ant_man_dungeon",
                "battletower",
                "doomlike",
                "draylar_battletower",
                "lich_tower",
                "roguelike",
                "smoofydungeon",
                "castle"
        )) {
            boolean expectedNaturalSpawn = !(generator.equals("castle") && sourceVersion <= 9);
            assertEquals(expectedNaturalSpawn,
                    object(plotWorld, generator).get("doNaturalSpawn"), generator);
        }
    }

    @Test
    void versionElevenWithNoWorldEntriesStillAdvancesAndGetsPostUpdateDefaults() {
        ConfigSnapshot source = new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                11,
                map(
                        "dict", map(),
                        "custom_dungeon", map("legacy-entry", "keep-until-v11-migration"),
                        "dungeon_world", map("dungeon_count", 0)
                )
        );

        ConfigSnapshot migrated = LegacyWorldConfigMigrations.migrateAndNormalize(source, 14);

        assertEquals(14, migrated.version());
        assertTrue(object(migrated.values(), "custom_dungeon").isEmpty());
        assertEquals(1, number(migrated.values(), "dungeon_world", "dungeon_count"));
        assertTrue(object(migrated.values(), "dict")
                .containsKey(LegacyWorldConfigMigrations.PLOT_WORLD_NAME));
    }

    @Test
    void currentSchemaDoesNotResetExistingValuesButStillAppliesLegacyTailRules() {
        Map<String, Object> existingPlot = map(
                "castle", map("doNaturalSpawn", false),
                "boss", "MythicMobs"
        );
        ConfigSnapshot source = new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                14,
                map(
                        "dict", map(LegacyWorldConfigMigrations.PLOT_WORLD_NAME, existingPlot),
                        "map_house", 123,
                        "dungeon_world", map("dungeon_count", 31)
                )
        );

        ConfigSnapshot migrated = LegacyWorldConfigMigrations.migrateAndNormalize(source, 14);

        assertEquals(14, migrated.version());
        assertEquals(123, number(migrated.values(), "map_house"));
        assertEquals(30, number(migrated.values(), "dungeon_world", "dungeon_count"));
        assertEquals(false, object(migrated.values(), "dict",
                LegacyWorldConfigMigrations.PLOT_WORLD_NAME, "castle").get("doNaturalSpawn"));
        assertEquals("MythicMobs", object(migrated.values(), "dict",
                LegacyWorldConfigMigrations.PLOT_WORLD_NAME).get("boss"));
    }

    @Test
    void futureVersionIsNeverDowngraded() {
        ConfigSnapshot source = new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                15,
                map("dict", map(), "map_house", 88, "dungeon_world", map("dungeon_count", 2))
        );

        ConfigSnapshot migrated = LegacyWorldConfigMigrations.migrateAndNormalize(source, 14);

        assertEquals(15, migrated.version());
        assertEquals(15, number(migrated.values(), "version"));
        assertEquals(88, number(migrated.values(), "map_house"));
        assertTrue(object(migrated.values(), "dict")
                .containsKey(LegacyWorldConfigMigrations.PLOT_WORLD_NAME));
    }

    @Test
    void rejectsSnapshotsForAnUnrelatedConfigId() {
        ConfigSnapshot unrelated = new ConfigSnapshot("otd:global", 1, Map.of());
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> LegacyWorldConfigMigrations.migrateAndNormalize(unrelated, 14)
        );
    }

    private static ConfigSnapshot fixture(int version, int dungeonCount) {
        Map<String, Object> world = map(
                "battletower", map("chest", "CUSTOM"),
                "smoofy_weight", 99,
                "smoofydungeon", map("Skeleton", false),
                "draylar_weight", 99,
                "draylar_battletower", map("doNaturalSpawn", true),
                "egg_change_spawner", false,
                "silk_vanilla_spawner", true,
                "antman_weight", 99,
                "ant_man_dungeon", map("doNaturalSpawn", true),
                "aether_weight", 99,
                "aether_dungeon", map("height", 77, "cloud", false, "doNaturalSpawn", true),
                "prevent_spawner_dropping", true,
                "lich_weight", 99,
                "lich_tower", map("doArt", false),
                "spawner_rejection_rate", 99,
                "roguelike", map("encase", false, "themes", map("forest", false)),
                "custom_dungeon_weight", 99,
                "custom_dungeons", new ArrayList<>(List.of("legacy-id")),
                "castle_weight", 99,
                "castle", map("doNaturalSpawn", true),
                "boss", "MythicMobs",
                "chance", 99,
                "worldParameter", map("bottom", 22, "sealevel", 70)
        );

        return new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                version,
                map(
                        "version", version,
                        "furniture", false,
                        "map_house", 43,
                        "dict", map("legacy_world", world),
                        "rollCoolDownInSecond", 99,
                        "custom_dungeon", map("legacy-entry", "preserve"),
                        "dungeon_world", map("dungeon_count", dungeonCount)
                )
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Map<String, Object> source, String... path) {
        Object value = source;
        for (String part : path) {
            assertNotNull(value, "Missing config path segment: " + part);
            value = ((Map<String, Object>) value).get(part);
        }
        assertTrue(value instanceof Map<?, ?>, "Expected object at " + String.join(".", path));
        return (Map<String, Object>) value;
    }

    private static List<?> list(Map<String, Object> source, String key) {
        Object value = source.get(key);
        assertTrue(value instanceof List<?>, "Expected list at " + key);
        return (List<?>) value;
    }

    private static int number(Map<String, Object> source, String... path) {
        Object value = source;
        for (String part : path) {
            value = ((Map<?, ?>) value).get(part);
        }
        return ((Number) value).intValue();
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            result.put((String) pairs[index], pairs[index + 1]);
        }
        return result;
    }
}
