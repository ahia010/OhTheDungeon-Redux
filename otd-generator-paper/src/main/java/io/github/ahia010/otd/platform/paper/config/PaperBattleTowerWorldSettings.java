package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnOptionsFactory;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnOption;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnSetting;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnPreference;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 从不可变 WorldConfig 快照读取 BattleTower 与自然地牢生成所需的世界设置。
 *
 * <p>本类不访问 Bukkit 静态配置或旧版 WorldConfig 单例。字段名与 SimpleWorldConfig
 * 保持一致，缺失字段使用旧版构造默认值。ConfigSnapshot 已进行递归防御性复制，
 * 因此本对象可在模块生命周期内安全复用。</p>
 */
public final class PaperBattleTowerWorldSettings {

    private final Map<String, Map<String, Object>> worlds;

    /**
     * 从完整 WorldConfig 快照构造只读世界设置视图。
     *
     * @param snapshot 当前版本的完整世界配置快照，必须包含 dict 对象或省略该字段
     */
    public PaperBattleTowerWorldSettings(ConfigSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Object rawWorlds = snapshot.values().get("dict");
        if (rawWorlds == null) {
            this.worlds = Map.of();
            return;
        }
        if (!(rawWorlds instanceof Map<?, ?> worldMap)) {
            throw new IllegalArgumentException("WorldConfig snapshot dict must be an object");
        }

        Map<String, Map<String, Object>> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : worldMap.entrySet()) {
            if (!(entry.getKey() instanceof String worldName) || worldName.isBlank()) {
                throw new IllegalArgumentException("WorldConfig contains an invalid world name");
            }
            copy.put(worldName, stringMap(entry.getValue(), "dict." + worldName));
        }
        this.worlds = Collections.unmodifiableMap(copy);
    }

    /** 判断指定世界是否存在独立配置；自然地牢入口沿用旧版“无世界配置则不生成”规则。 */
    public boolean hasWorld(String worldName) {
        return worlds.containsKey(Objects.requireNonNull(worldName, "worldName"));
    }

    /** 返回世界生成下界；缺少世界或字段时使用旧版默认值 5。 */
    public int worldBottom(String worldName) {
        return integer(section(world(worldName), "worldParameter").get("bottom"), 5);
    }

    /** 返回自然地牢区块间距；缺少世界配置或字段时使用 SimpleWorldConfig 默认值 62。 */
    public int naturalSpawnDistance(String worldName) {
        return integer(world(worldName).get("distance"), 62);
    }

    /**
     * 按旧版 DungeonPopulator.createSettings 的顺序投影自然生成设置。
     *
     * <p>权重默认值与 SimpleWorldConfig 相同。普通生成器只在对应 doNaturalSpawn 为 true
     * 时启用。自定义结构还要求调用方确认自定义结构执行器可用，且该世界的
     * custom_dungeons 列表非空；此时无需额外 doNaturalSpawn 字段。</p>
     *
     * @param worldName 世界名称
     * @param customHandlerAvailable 调用方是否已准备好自定义结构执行器
     * @return 按旧版权重选择顺序排列的不可变生成设置
     */
    public List<DungeonSpawnSetting> naturalSpawnSettings(
            String worldName,
            boolean customHandlerAvailable
    ) {
        Map<String, Object> config = world(worldName);
        List<NaturalDungeonSpawnPreference> preferences = new ArrayList<>();

        addPreference(preferences, NaturalDungeonGeneratorCatalog.ROGUELIKE,
                "roguelike_weight", 3, "roguelike", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.DOOMLIKE,
                "doomlike_weight", 3, "doomlike", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.BATTLE_TOWER,
                "battle_tower_weight", 2, "battletower", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.SMOOFY,
                "smoofy_weight", 3, "smoofydungeon", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.DRAYLAR_BATTLE_TOWER,
                "draylar_weight", 3, "draylar_battletower", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.ANT_MAN,
                "antman_weight", 3, "ant_man_dungeon", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.AETHER,
                "aether_weight", 3, "aether_dungeon", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.LICH_TOWER,
                "lich_weight", 3, "lich_tower", config);
        addPreference(preferences, NaturalDungeonGeneratorCatalog.CASTLE,
                "castle_weight", 3, "castle", config);

        if (customHandlerAvailable && hasCustomDungeons(config)) {
            preferences.add(new NaturalDungeonSpawnPreference(
                    NaturalDungeonGeneratorCatalog.CUSTOM,
                    true,
                    decimal(config.get("custom_dungeon_weight"), 3.0)
            ));
        }

        return NaturalDungeonGeneratorCatalog.createSettings(preferences);
    }

    /** 从启用设置生成供纯权重选择器使用的选项，顺序与历史配置一致。 */
    public List<DungeonSpawnOption> naturalSpawnOptions(
            String worldName,
            boolean customHandlerAvailable
    ) {
        return DungeonSpawnOptionsFactory.create(naturalSpawnSettings(worldName, customHandlerAvailable));
    }

    /** 独立判断是否至少有一个自然生成器启用，不受权重是否为正数影响。 */
    public boolean hasEnabledNaturalGenerator(String worldName, boolean customHandlerAvailable) {
        return DungeonSpawnOptionsFactory.hasEnabledGenerator(
                naturalSpawnSettings(worldName, customHandlerAvailable));
    }

    /**
     * 返回指定生成器的世界生物群系排除列表。
     *
     * <p>保留旧版 Set.contains(biome.toString()) 的精确字符串比较，不做命名空间补全、
     * 大小写转换或标签映射。自定义结构旧版不设置排除项，因此返回空集合。</p>
     */
    public Set<String> biomeExclusions(String worldName, String generatorId) {
        String sectionName = switch (generatorId) {
            case NaturalDungeonGeneratorCatalog.ROGUELIKE -> "roguelike";
            case NaturalDungeonGeneratorCatalog.DOOMLIKE -> "doomlike";
            case NaturalDungeonGeneratorCatalog.BATTLE_TOWER -> "battletower";
            case NaturalDungeonGeneratorCatalog.SMOOFY -> "smoofydungeon";
            case NaturalDungeonGeneratorCatalog.DRAYLAR_BATTLE_TOWER -> "draylar_battletower";
            case NaturalDungeonGeneratorCatalog.ANT_MAN -> "ant_man_dungeon";
            case NaturalDungeonGeneratorCatalog.AETHER -> "aether_dungeon";
            case NaturalDungeonGeneratorCatalog.LICH_TOWER -> "lich_tower";
            case NaturalDungeonGeneratorCatalog.CASTLE -> "castle";
            case NaturalDungeonGeneratorCatalog.CUSTOM -> null;
            default -> throw new IllegalArgumentException("Unknown natural dungeon generator: " + generatorId);
        };
        if (sectionName == null) {
            return Set.of();
        }
        Object raw = section(world(worldName), sectionName).get("biomeExclusions");
        if (raw == null) {
            return Set.of();
        }
        if (!(raw instanceof Collection<?> values)) {
            throw new IllegalArgumentException("Biome exclusions must be a collection: " + sectionName);
        }
        Set<String> result = new LinkedHashSet<>();
        for (Object value : values) {
            if (value instanceof String identifier) {
                result.add(identifier);
            } else {
                throw new IllegalArgumentException("Biome exclusion identifiers must be strings: " + sectionName);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    /** 返回奖励层是否使用潜影盒。旧配置值 CHEST 表示普通箱子，BOX 或缺省值表示潜影盒。 */
    public boolean useShulkerBox(String worldName) {
        String type = string(section(world(worldName), "battletower").get("chest"), "BOX");
        return !"CHEST".equalsIgnoreCase(type);
    }

    /** 返回是否加入内置奖励列表；缺少世界配置或字段时默认为 true。 */
    public boolean builtinLoot(String worldName) {
        return bool(section(world(worldName), "battletower").get("builtinLoot"), true);
    }

    /** 返回刷怪笼拒绝概率；缺少配置时为 0，不对旧配置数值做额外裁剪。 */
    public double spawnerRejectionRate(String worldName) {
        return decimal(world(worldName).get("spawner_rejection_rate"), 0.0);
    }

    /** 返回世界配置中按原始顺序保存的自定义 BattleTower 掉落规则。 */
    public List<Map<String, Object>> customLoot(String worldName) {
        Object rawLoot = section(world(worldName), "battletower").get("loots");
        if (rawLoot == null) {
            return List.of();
        }
        if (!(rawLoot instanceof List<?> values)) {
            throw new IllegalArgumentException("BattleTower loots for " + worldName + " must be a list");
        }
        List<Map<String, Object>> result = new ArrayList<>(values.size());
        for (int index = 0; index < values.size(); index++) {
            result.add(stringMap(values.get(index), "dict." + worldName + ".battletower.loots[" + index + "]"));
        }
        return List.copyOf(result);
    }

    private static void addPreference(List<NaturalDungeonSpawnPreference> preferences,
                                      String id, String weightKey, double defaultWeight,
                                      String sectionName, Map<String, Object> config) {
        Map<String, Object> generatorConfig = section(config, sectionName);
        preferences.add(new NaturalDungeonSpawnPreference(
                id,
                bool(generatorConfig.get("doNaturalSpawn"), false),
                decimal(config.get(weightKey), defaultWeight)
        ));
    }

    private static boolean hasCustomDungeons(Map<String, Object> config) {
        // 自然生成开关读取的是每个世界 SimpleWorldConfig.custom_dungeons（UUID 集合）。
        Object perWorldEntries = config.get("custom_dungeons");
        if (perWorldEntries instanceof Collection<?> collection && !collection.isEmpty()) {
            return true;
        }
        // custom_dungeon 是 WorldConfig 根对象中的 UUID -> 结构定义映射，不代替世界级启用集合。
        Object globalDefinitions = config.get("custom_dungeon");
        return globalDefinitions instanceof Map<?, ?> definitions && !definitions.isEmpty();
    }

    private Map<String, Object> world(String worldName) {
        return worlds.getOrDefault(Objects.requireNonNull(worldName, "worldName"), Map.of());
    }

    private static Map<String, Object> section(Map<String, Object> source, String key) {
        Object raw = source.get(key);
        return raw == null ? Map.of() : stringMap(raw, key);
    }

    private static Map<String, Object> stringMap(Object raw, String path) {
        if (!(raw instanceof Map<?, ?> source)) {
            throw new IllegalArgumentException("Expected configuration object at " + path);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("Configuration keys must be strings at " + path);
            }
            result.put(key, entry.getValue());
        }
        return Collections.unmodifiableMap(result);
    }

    private static int integer(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private static double decimal(Object value, double fallback) {
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private static boolean bool(Object value, boolean fallback) {
        return value instanceof Boolean bool ? bool : fallback;
    }

    private static String string(Object value, String fallback) {
        return value == null ? fallback : value.toString();
    }
}
