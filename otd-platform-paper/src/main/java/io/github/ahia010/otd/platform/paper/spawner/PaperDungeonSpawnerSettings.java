package io.github.ahia010.otd.platform.paper.spawner;

import io.github.ahia010.otd.api.config.ConfigSnapshot;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 从世界配置快照读取地牢刷怪笼生命周期设置。
 *
 * <p>字段名和默认值与旧版 SimpleWorldConfig 保持一致。不存在独立世界配置时，
 * 破坏保护和消失概率关闭，普通刷怪笼掉落开启，地牢刷怪笼掉落关闭；交互改蛋
 * 默认允许。该类只投影不可变配置，不访问 Bukkit 单例。</p>
 */
public final class PaperDungeonSpawnerSettings {

    private final Map<String, Map<String, Object>> worlds;

    /**
     * 构造只读世界设置视图。
     *
     * @param snapshot 含逐世界 dict 对象的配置快照
     */
    public PaperDungeonSpawnerSettings(ConfigSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Object rawWorlds = snapshot.values().get("dict");
        if (rawWorlds == null) {
            worlds = Map.of();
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
        worlds = Collections.unmodifiableMap(copy);
    }

    /** 判断世界是否配置过；旧版某些交互限制仅在存在世界配置时生效。 */
    public boolean hasWorld(String worldName) {
        return worlds.containsKey(Objects.requireNonNull(worldName, "worldName"));
    }

    /** 是否阻止带 OTD 标记的刷怪笼被玩家破坏或爆炸破坏。 */
    public boolean preventSpawnerBreaking(String worldName) {
        return bool(world(worldName).get("prevent_spawner_breaking"), false);
    }

    /** 是否在玩家破坏地牢刷怪笼时阻止掉落并直接移除方块。 */
    public boolean preventSpawnerDropping(String worldName) {
        return bool(world(worldName).get("prevent_spawner_dropping"), false);
    }

    /** 是否允许玩家使用刷怪蛋改变刷怪笼内容。 */
    public boolean eggChangeSpawner(String worldName) {
        return bool(world(worldName).get("egg_change_spawner"), true);
    }

    /** 地牢刷怪笼每次触发生成时消失的概率百分比，不额外裁剪旧配置数值。 */
    public float dungeonDisappearanceRate(String worldName) {
        return decimal(world(worldName).get("disappearance_rate_dungeon"), 0.0f);
    }

    /** 原版刷怪笼每次触发生成时消失的概率百分比，不额外裁剪旧配置数值。 */
    public float vanillaDisappearanceRate(String worldName) {
        return decimal(world(worldName).get("disappearance_rate_vanilla"), 0.0f);
    }

    /** 是否保留原版刷怪笼生成生物的物品和经验掉落。 */
    public boolean mobDropInVanillaSpawner(String worldName) {
        return bool(world(worldName).get("mob_drop_in_vanilla_spawner"), true);
    }

    /** 是否保留地牢刷怪笼生成普通地牢生物的物品和经验掉落。 */
    public boolean mobDropInDungeonSpawner(String worldName) {
        return bool(world(worldName).get("mob_drop_in_dungeon_spawner"), false);
    }

    private Map<String, Object> world(String worldName) {
        return worlds.getOrDefault(Objects.requireNonNull(worldName, "worldName"), Map.of());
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

    private static boolean bool(Object value, boolean fallback) {
        return value instanceof Boolean booleanValue ? booleanValue : fallback;
    }

    private static float decimal(Object value, float fallback) {
        return value instanceof Number number ? number.floatValue() : fallback;
    }
}
