package otd.config;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.config.LegacyWorldConfigMigrations;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs the real legacy Bukkit-model updater and the pure-data migrator against
 * the same serialized WorldConfig input. WorldConfig.actualSave() is a no-op
 * while no YAML storage adapter is installed, so this test needs no live server.
 */
class WorldConfigMigrationDifferentialTest {

    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() { }.getType();

    @AfterEach
    void resetLegacyStatics() {
        WorldConfig.yamlStorage = null;
        WorldConfig.db = null;
        WorldConfig.wc = new WorldConfig();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14})
    void pureDataMigrationMatchesTheActualLegacyUpdater(int sourceVersion) {
        WorldConfig legacyInput = createLegacyFixture(sourceVersion);
        Map<String, Object> sourceValues = toMap(legacyInput);
        ConfigSnapshot source = new ConfigSnapshot(
                LegacyWorldConfigMigrations.CONFIG_ID,
                sourceVersion,
                sourceValues
        );

        ConfigSnapshot migrated = LegacyWorldConfigMigrations.migrateAndNormalize(source, 14);

        WorldConfig.yamlStorage = null;
        WorldConfig.db = null;
        WorldConfig.wc = legacyInput;
        WorldConfig.updateLegacyBaselineForTest();

        Map<String, Object> legacyResult = toMap(WorldConfig.wc);
        assertEquals(
                canonicalize(legacyResult),
                canonicalize(migrated.values()),
                "New migration differs from WorldConfig.update() for source schema " + sourceVersion
        );
    }


    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14})
    void productionUpdaterMatchesTheLegacyBaseline(int sourceVersion) {
        WorldConfig legacyBaseline = createLegacyFixture(sourceVersion);
        WorldConfig productionInput = createLegacyFixture(sourceVersion);

        WorldConfig.yamlStorage = null;
        WorldConfig.db = null;
        WorldConfig.wc = legacyBaseline;
        WorldConfig.updateLegacyBaselineForTest();
        Map<String, Object> expected = toMap(WorldConfig.wc);

        WorldConfig.wc = productionInput;
        WorldConfig.update();
        Map<String, Object> actual = toMap(WorldConfig.wc);

        assertEquals(
                canonicalize(expected),
                canonicalize(actual),
                "Production WorldConfig.update() differs from the legacy baseline for schema " + sourceVersion
        );
    }

    private static WorldConfig createLegacyFixture(int version) {
        WorldConfig config = new WorldConfig();
        config.dict.clear();
        config.version = version;
        config.furniture = false;
        config.rollCoolDownInSecond = 99;
        config.rollRange = 99;
        config.map_house = 43;
        config.dungeon_world.dungeon_count = 50;
        WorldConfig.CustomDungeon customDungeon = new WorldConfig.CustomDungeon();
        customDungeon.id = UUID.fromString("9b916b66-2ac5-4e20-8e55-07f2d0cb8f45");
        config.custom_dungeon.put(customDungeon.id, customDungeon);

        SimpleWorldConfig world = new SimpleWorldConfig();
        world.battletower.chest = EnumType.ChestType.CHEST;
        world.smoofy_weight = 99;
        world.smoofydungeon.Skeleton = false;
        world.roguelike.builtinLoot = false;
        world.roguelike.themes.forest = false;
        world.draylar_weight = 99;
        world.draylar_battletower.doNaturalSpawn = true;
        world.silk_vanilla_spawner = true;
        world.antman_weight = 99;
        world.ant_man_dungeon.doNaturalSpawn = true;
        world.aether_weight = 99;
        world.aether_dungeon.height = 77;
        world.aether_dungeon.cloud = false;
        world.aether_dungeon.doNaturalSpawn = true;
        world.prevent_spawner_dropping = true;
        world.lich_weight = 99;
        world.lich_tower.doArt = false;
        world.spawner_rejection_rate = 99;
        world.egg_change_spawner = false;
        world.custom_dungeon_weight = 99;
        world.custom_dungeons.add(UUID.fromString("8b916b66-2ac5-4e20-8e55-07f2d0cb8f45"));
        world.castle_weight = 99;
        world.castle.doNaturalSpawn = true;
        world.boss = SimpleWorldConfig.BossType.MythicMobs;
        world.chance = 99;
        world.worldParameter.bottom = 22;
        world.worldParameter.sealevel = 70;

        config.dict.put("legacy_world", world);
        return config;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> toMap(WorldConfig config) {
        return GSON.fromJson(GSON.toJson(config), MAP_TYPE);
    }

    private static Object canonicalize(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new LinkedHashMap<>();
            map.entrySet().stream()
                    .sorted((left, right) -> String.valueOf(left.getKey()).compareTo(String.valueOf(right.getKey())))
                    .forEach(entry -> sorted.put(
                            String.valueOf(entry.getKey()),
                            canonicalize(entry.getValue())
                    ));
            return sorted;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(WorldConfigMigrationDifferentialTest::canonicalize).toList();
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString()).stripTrailingZeros();
        }
        return value;
    }
}
