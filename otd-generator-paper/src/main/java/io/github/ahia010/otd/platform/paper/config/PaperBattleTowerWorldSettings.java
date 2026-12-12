package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 从不可变 WorldConfig 快照中读取 BattleTower 所需的世界设置。
 *
 * <p>该类不访问 Bukkit 静态配置或旧版 WorldConfig 单例。它只投影已完成迁移的
 * ConfigSnapshot，并为缺失字段提供与 SimpleWorldConfig 一致的默认值。快照在创建时
 * 已深度不可变，因此本对象可安全地被规划和执行服务重复读取。</p>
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

    /** 返回世界生成下界；缺少世界或字段时使用旧版默认值 5。 */
    public int worldBottom(String worldName) {
        return integer(section(world(worldName), "worldParameter").get("bottom"), 5);
    }

    /**
     * 返回奖励层是否使用潜影盒。旧配置值 CHEST 表示普通箱子，BOX 或缺省值表示潜影盒。
     */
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
