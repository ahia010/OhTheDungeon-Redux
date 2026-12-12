package io.github.ahia010.otd.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Pure-data transcription of the legacy WorldConfig.update() version steps.
 *
 * <p>The snapshot represents one complete legacy WorldConfig document. Its
 * {@code dict} member contains all per-world SimpleWorldConfig values. This is
 * intentional: the old schema version is global, while world YAML files do
 * not carry independent versions.</p>
 *
 * <p>Call {@link #migrateAndNormalize(ConfigSnapshot, int)} rather than
 * registering these steps against individual world files. The method first
 * overlays the same Java field defaults used by the legacy YAML loader, runs
 * the one-version-at-a-time migrations, then applies the legacy post-update
 * plot-world and dungeon-count rules.</p>
 */
public final class LegacyWorldConfigMigrations {

    public static final String CONFIG_ID = "otd:world-config";
    public static final int CURRENT_VERSION = 14;
    public static final String PLOT_WORLD_NAME = "otd_dungeon_shadow_world";

    private static final String DICE_UUID = "afbe4c67-a6a5-4559-ad06-78a6ed2ab4e9";
    private static final String DICE_TEXTURE =
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTE1ZjdjMzEzYmNhOWMyZjk1OGU2OGFiMTRhYjM5Mzg2N2Q2NzUwM2FmZmZmOGYyMGNiMTNmYmU5MTdmZDMxIn19fQ==";

    private LegacyWorldConfigMigrations() {
    }

    /** Creates a fresh registry containing the exact legacy 0→14 sequence. */
    public static ConfigMigrationRegistry registry() {
        ConfigMigrationRegistry registry = new ConfigMigrationRegistry();

        registry.register(step(0, values -> forEachWorld(values, world ->
                objectMap(world, "battletower").put("chest", "BOX"))));

        registry.register(step(1, values -> forEachWorld(values, world -> {
            world.put("smoofy_weight", 3);
            world.put("smoofydungeon", smoofyDefaults());
        })));

        registry.register(step(2, values -> {
            forEachWorld(values, world -> world.put("egg_change_spawner", true));
            values.put("rollCoolDownInSecond", 10);
            values.put("rollRange", 15);
            values.put("diceUUID", DICE_UUID);
            values.put("diceTexture", DICE_TEXTURE);
        }));

        registry.register(step(3, values -> forEachWorld(values, world ->
                objectMap(world, "roguelike").put("builtinLoot", true))));

        registry.register(step(4, values -> forEachWorld(values, world -> {
            world.put("draylar_weight", 3);
            world.put("draylar_battletower", draylarDefaults());
        })));

        registry.register(step(5, values -> forEachWorld(values, world -> {
            world.put("silk_vanilla_spawner", false);
            world.put("silk_dungeon_spawner", false);
            world.put("mob_drop_in_vanilla_spawner", true);
            world.put("mob_drop_in_dungeon_spawner", false);
            world.put("disappearance_rate_vanilla", 0);
            world.put("disappearance_rate_dungeon", 0);
        })));

        registry.register(step(6, values -> forEachWorld(values, world -> {
            world.put("antman_weight", 3);
            world.put("ant_man_dungeon", basicDungeonDefaults());
        })));

        registry.register(step(7, values -> forEachWorld(values, world -> {
            world.put("aether_weight", 3);
            world.put("prevent_spawner_dropping", false);
            world.put("prevent_spawner_breaking", false);
            world.put("aether_dungeon", aetherDefaults());
        })));

        registry.register(step(8, values -> forEachWorld(values, world -> {
            world.put("lich_weight", 3);
            world.put("lich_tower", lichDefaults());
        })));

        registry.register(step(9, LegacyWorldConfigMigrations::ensurePlotWorld));

        registry.register(step(10, values -> {
            resetMapMarkers(values);
            forEachWorld(values, world -> {
                objectMap(world, "roguelike").put("themes", themeDefaults());
                world.put("spawner_rejection_rate", 0);
            });
        }));

        registry.register(step(11, values -> {
            values.put("custom_dungeon", new LinkedHashMap<String, Object>());
            forEachWorld(values, world -> {
                world.put("custom_dungeons", new ArrayList<>());
                world.put("custom_dungeon_weight", 3);
            });
        }));

        registry.register(step(12, values -> forEachWorld(values, world -> {
            world.put("castle_weight", 3);
            world.put("castle", basicDungeonDefaults());
            world.put("boss", "Vanilla");
            world.put("chance", 5);
            world.put("worldParameter", map("bottom", 5, "sealevel", 63));
        })));

        registry.register(step(13, values -> {
            // Version 14 is a persisted schema marker; it adds no field migration.
        }));

        return registry;
    }

    /**
     * Replays the legacy migration sequence and its post-update invariants.
     * This method accepts a complete WorldConfig snapshot, not an individual
     * world document. Future-version snapshots are never downgraded.
     */
    public static ConfigSnapshot migrateAndNormalize(ConfigSnapshot source, int targetVersion) {
        Objects.requireNonNull(source, "source");
        if (!CONFIG_ID.equals(source.configId())) {
            throw new IllegalArgumentException("Expected config ID " + CONFIG_ID + ", got " + source.configId());
        }
        if (targetVersion < 0) {
            throw new IllegalArgumentException("targetVersion must not be negative");
        }

        ConfigSnapshot withDefaults = new ConfigSnapshot(
                source.configId(),
                source.version(),
                overlayLegacyDefaults(source)
        );

        ConfigSnapshot migrated = source.version() > targetVersion
                ? withDefaults
                : registry().migrate(withDefaults, targetVersion);

        return normalizePostUpdate(migrated);
    }

    /**
     * Applies the non-versioned tail of WorldConfig.update(): ensure the plot
     * world exists and clamp dungeon_count to [1, 30].
     */
    public static ConfigSnapshot normalizePostUpdate(ConfigSnapshot source) {
        Objects.requireNonNull(source, "source");
        if (!CONFIG_ID.equals(source.configId())) {
            throw new IllegalArgumentException("Expected config ID " + CONFIG_ID + ", got " + source.configId());
        }

        Map<String, Object> values = mutableMap(source.values());
        ensurePlotWorld(values);

        Map<String, Object> dungeonWorld = objectMap(values, "dungeon_world");
        Object configuredCount = dungeonWorld.get("dungeon_count");
        int count = configuredCount instanceof Number number ? number.intValue() : 5;
        dungeonWorld.put("dungeon_count", Math.max(1, Math.min(30, count)));
        values.put("version", source.version());

        return new ConfigSnapshot(source.configId(), source.version(), values);
    }

    private static ConfigMigration step(int fromVersion, Consumer<Map<String, Object>> action) {
        return new ConfigMigration() {
            @Override
            public String configId() {
                return CONFIG_ID;
            }

            @Override
            public int fromVersion() {
                return fromVersion;
            }

            @Override
            public int toVersion() {
                return fromVersion + 1;
            }

            @Override
            public Map<String, Object> migrate(Map<String, Object> source) {
                Map<String, Object> values = mutableMap(source);
                action.accept(values);
                values.put("version", fromVersion + 1);
                return values;
            }
        };
    }

    private static Map<String, Object> overlayLegacyDefaults(ConfigSnapshot source) {
        Map<String, Object> values = globalDefaults();
        merge(values, source.values());
        values.put("version", source.version());

        Map<String, Object> worlds = objectMap(values, "dict");
        for (Map.Entry<String, Object> entry : new ArrayList<>(worlds.entrySet())) {
            if (!(entry.getValue() instanceof Map<?, ?> rawWorld)) {
                throw new IllegalArgumentException("World config must be an object: " + entry.getKey());
            }
            Map<String, Object> world = simpleWorldDefaults();
            merge(world, stringKeyMap(rawWorld));
            worlds.put(entry.getKey(), world);
        }
        return values;
    }

    private static Map<String, Object> globalDefaults() {
        Map<String, Object> values = map(
                "dict", map(),
                "furniture", true,
                "preciousBlocks", true,
                "rogueSpawners", true,
                "disableAPI", false,
                "noMobChanges", false,
                "enable_bluemap_markers", false,
                "enable_squaremap_markers", false,
                "version", CURRENT_VERSION,
                "language", "en",
                "chat_prefix", "&8[&2OTD-&eREDUX&8] &8| ",
                "map_house", -1,
                "map_desert", -1,
                "map_bunker", -1,
                "map_jungle", -1,
                "map_swamp", -1,
                "map_mountain", -1,
                "map_forest", -1,
                "map_mesa", -1,
                "map_ice", -1,
                "map_ruin", -1,
                "map_cactus", -1,
                "rollCoolDownInSecond", 11,
                "rollRange", 15,
                "diceUUID", DICE_UUID,
                "diceTexture", DICE_TEXTURE,
                "dungeon_world", map("dungeon_count", 5, "dungeon_count_finish", 0, "finished", false),
                "custom_dungeon", map()
        );
        return values;
    }

    private static Map<String, Object> simpleWorldDefaults() {
        return map(
                "roguelike", map(
                        "biomeExclusions", new ArrayList<>(),
                        "doNaturalSpawn", false,
                        "encase", true,
                        "generous", true,
                        "looting", 0.0,
                        "lowerLimit", 60,
                        "random", false,
                        "upperLimit", 100,
                        "builtinLoot", true,
                        "themes", themeDefaults(),
                        "loots", new ArrayList<>()
                ),
                "doomlike", map(
                        "biomeExclusions", new ArrayList<>(),
                        "builtinLoot", true,
                        "doNaturalSpawn", false,
                        "easyFind", true,
                        "singleEntrance", true,
                        "thinSpawners", true,
                        "difficulty", "NORM",
                        "loots", new ArrayList<>()
                ),
                "battletower", map(
                        "biomeExclusions", new ArrayList<>(),
                        "doNaturalSpawn", false,
                        "builtinLoot", true,
                        "loots", new ArrayList<>(),
                        "chest", "BOX"
                ),
                "smoofydungeon", smoofyDefaults(),
                "roguelike_weight", 3,
                "doomlike_weight", 3,
                "battle_tower_weight", 2,
                "smoofy_weight", 3,
                "draylar_weight", 3,
                "antman_weight", 3,
                "aether_weight", 3,
                "lich_weight", 3,
                "castle_weight", 3,
                "custom_dungeon_weight", 3,
                "distance", 62,
                "spawner_rejection_rate", 0,
                "egg_change_spawner", true,
                "silk_vanilla_spawner", false,
                "silk_dungeon_spawner", false,
                "mob_drop_in_vanilla_spawner", true,
                "mob_drop_in_dungeon_spawner", false,
                "prevent_spawner_dropping", false,
                "prevent_spawner_breaking", false,
                "disappearance_rate_vanilla", 0,
                "disappearance_rate_dungeon", 0,
                "draylar_battletower", draylarDefaults(),
                "ant_man_dungeon", basicDungeonDefaults(),
                "aether_dungeon", aetherDefaults(),
                "lich_tower", lichDefaults(),
                "custom_dungeons", new ArrayList<>(),
                "castle", basicDungeonDefaults(),
                "boss", "Vanilla",
                "chance", 5,
                "worldParameter", map("bottom", 5, "sealevel", 63)
        );
    }

    private static Map<String, Object> smoofyDefaults() {
        return map(
                "biomeExclusions", new ArrayList<>(),
                "doNaturalSpawn", false,
                "builtinLoot", true,
                "loots", new ArrayList<>(),
                "Skeleton", true,
                "Blaze", true,
                "Spider", true,
                "PigZombie", true,
                "Zombie", true,
                "Ghast", true,
                "Creeper", true
        );
    }

    private static Map<String, Object> draylarDefaults() {
        return basicDungeonDefaults();
    }

    private static Map<String, Object> basicDungeonDefaults() {
        return map(
                "biomeExclusions", new ArrayList<>(),
                "doNaturalSpawn", false,
                "builtinLoot", true,
                "loots", new ArrayList<>()
        );
    }

    private static Map<String, Object> aetherDefaults() {
        Map<String, Object> defaults = basicDungeonDefaults();
        defaults.put("height", 180);
        defaults.put("cloud", true);
        return defaults;
    }

    private static Map<String, Object> lichDefaults() {
        Map<String, Object> defaults = basicDungeonDefaults();
        defaults.put("doArt", true);
        return defaults;
    }

    private static Map<String, Object> themeDefaults() {
        return map(
                "forest", true,
                "house", true,
                "desert", true,
                "bunker", true,
                "jungle", true,
                "swamp", true,
                "mountain", true,
                "mesa", true,
                "ice", true,
                "ruin", true,
                "rare", true
        );
    }

    private static void ensurePlotWorld(Map<String, Object> values) {
        Map<String, Object> worlds = objectMap(values, "dict");
        if (!worlds.containsKey(PLOT_WORLD_NAME)) {
            Map<String, Object> plotWorld = simpleWorldDefaults();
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
                objectMap(plotWorld, generator).put("doNaturalSpawn", true);
            }
            worlds.put(PLOT_WORLD_NAME, plotWorld);
        }
    }

    private static void resetMapMarkers(Map<String, Object> values) {
        for (String key : List.of(
                "map_house", "map_desert", "map_bunker", "map_jungle", "map_swamp",
                "map_mountain", "map_forest", "map_mesa", "map_ice", "map_ruin", "map_cactus"
        )) {
            values.put(key, -1);
        }
    }

    private static void forEachWorld(Map<String, Object> values, Consumer<Map<String, Object>> action) {
        Map<String, Object> worlds = objectMap(values, "dict");
        for (Map.Entry<String, Object> entry : new ArrayList<>(worlds.entrySet())) {
            if (!(entry.getValue() instanceof Map<?, ?> worldMap)) {
                throw new IllegalArgumentException("Each world config must be an object");
            }
            Map<String, Object> world = stringKeyMap(worldMap);
            action.accept(world);
            worlds.put(entry.getKey(), world);
        }
    }

    private static Map<String, Object> objectMap(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        if (value instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = (Map<String, Object>) map;
            return typed;
        }
        if (value == null) {
            Map<String, Object> created = new LinkedHashMap<>();
            parent.put(key, created);
            return created;
        }
        throw new IllegalArgumentException("Expected object at configuration key: " + key);
    }

    private static Map<String, Object> stringKeyMap(Map<?, ?> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("Configuration map keys must be strings");
            }
            result.put(key, mutableValue(entry.getValue()));
        }
        return result;
    }

    private static Map<String, Object> mutableMap(Map<String, Object> source) {
        return stringKeyMap(source);
    }

    private static Object mutableValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return stringKeyMap(map);
        }
        if (value instanceof Iterable<?> iterable) {
            List<Object> copy = new ArrayList<>();
            for (Object item : iterable) {
                copy.add(mutableValue(item));
            }
            return copy;
        }
        return value;
    }

    private static void merge(Map<String, Object> target, Map<String, Object> source) {
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            Object existing = target.get(entry.getKey());
            Object incoming = mutableValue(entry.getValue());
            if (existing instanceof Map<?, ?> existingMap && incoming instanceof Map<?, ?> incomingMap) {
                Map<String, Object> nested = stringKeyMap(existingMap);
                merge(nested, stringKeyMap(incomingMap));
                target.put(entry.getKey(), nested);
            } else {
                target.put(entry.getKey(), incoming);
            }
        }
    }

    private static Map<String, Object> map(Object... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("map requires key/value pairs");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            result.put((String) pairs[i], pairs[i + 1]);
        }
        return result;
    }
}
