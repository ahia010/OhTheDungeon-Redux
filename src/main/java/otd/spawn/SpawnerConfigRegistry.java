package otd.spawn;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;

import otd.util.ConsoleManager;

/**
 * 生成器配置注册表 —— 启动时扫描 spawners/*.yml，
 * 反序列化为强类型 SpawnerConfig 对象。
 * /otd_reload 时调用 reload() 热重载。
 */
public class SpawnerConfigRegistry {

    private static SpawnerConfigRegistry instance;

    private final JavaPlugin plugin;
    private final File spawnersDir;
    private final Map<String, Map<String, SpawnerConfig>> registry = new HashMap<>();

    private SpawnerConfigRegistry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.spawnersDir = new File(plugin.getDataFolder(), "spawners");
    }

    public static SpawnerConfigRegistry getInstance(JavaPlugin plugin) {
        if (instance == null) {
            instance = new SpawnerConfigRegistry(plugin);
        }
        return instance;
    }

    /**
     * 获取指定副本的所有生成器配置
     * @param dungeon 副本标识
     * @return 生成器 ID → 配置 的映射
     */
    public Map<String, SpawnerConfig> get(String dungeon) {
        return registry.get(dungeon);
    }

    /**
     * 获取指定副本指定生成器的配置
     */
    public SpawnerConfig get(String dungeon, String spawnerId) {
        Map<String, SpawnerConfig> map = registry.get(dungeon);
        return map != null ? map.get(spawnerId) : null;
    }

    public void loadAll() {
        registry.clear();
        if (!spawnersDir.exists()) spawnersDir.mkdirs();

        File[] files = spawnersDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String dungeonName = file.getName().replace(".yml", "");
                try {
                    Map<String, SpawnerConfig> configs = loadFromYaml(file);
                    registry.put(dungeonName, configs);
                    ConsoleManager.logInfo("Loaded spawner configs for: " + dungeonName);
                } catch (Exception e) {
                    ConsoleManager.logError("Failed to load spawner config: " + dungeonName);
                    e.printStackTrace();
                }
            }
        }
    }

    public void reload() {
        loadAll();
    }

    @SuppressWarnings("unchecked")
    private Map<String, SpawnerConfig> loadFromYaml(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        Map<String, SpawnerConfig> configs = new HashMap<>();

        if (yaml.isConfigurationSection("spawners")) {
            for (String key : yaml.getConfigurationSection("spawners").getKeys(false)) {
                SpawnerConfig config = new SpawnerConfig();
                config.id = key;

                String sourceStr = yaml.getString("spawners." + key + ".source", "VANILLA");
                config.source = MobSource.valueOf(sourceStr.toUpperCase());

                config.mythicId = yaml.getString("spawners." + key + ".mythicId", "");
                config.ecoId = yaml.getString("spawners." + key + ".ecoId", "");
                config.levelBase = yaml.getInt("spawners." + key + ".levelBase", 1);
                config.levelPerFloor = yaml.getInt("spawners." + key + ".levelPerFloor", 1);
                config.count = yaml.getInt("spawners." + key + ".count", 4);
                config.countPerFloor = yaml.getInt("spawners." + key + ".countPerFloor", 1);
                config.healthScale = yaml.getDouble("spawners." + key + ".healthScale", 1.0);
                config.healthPerLevel = yaml.getDouble("spawners." + key + ".healthPerLevel", 0.15);
                config.damageScale = yaml.getDouble("spawners." + key + ".damageScale", 1.0);
                config.damagePerLevel = yaml.getDouble("spawners." + key + ".damagePerLevel", 0.10);

                List<Integer> floorRange = yaml.getIntegerList("spawners." + key + ".floorRange");
                if (floorRange != null && floorRange.size() >= 2) {
                    config.floorMin = floorRange.get(0);
                    config.floorMax = floorRange.get(1);
                }

                // 钥匙掉落配置
                if (yaml.isConfigurationSection("spawners." + key + ".keyDrop")) {
                    SpawnerConfig.KeyDropConfig kd = new SpawnerConfig.KeyDropConfig();
                    kd.enabled = yaml.getBoolean("spawners." + key + ".keyDrop.enabled", false);
                    kd.chance = yaml.getDouble("spawners." + key + ".keyDrop.chance", 0.3);
                    kd.minKeys = yaml.getInt("spawners." + key + ".keyDrop.minKeys", 1);
                    kd.maxKeys = yaml.getInt("spawners." + key + ".keyDrop.maxKeys", 3);
                    String keyItemStr = yaml.getString("spawners." + key + ".keyDrop.keyItem", "PAPER");
                    kd.keyItem = Material.matchMaterial(keyItemStr);
                    kd.keyName = yaml.getString("spawners." + key + ".keyDrop.keyName", "试炼钥匙");
                    kd.keyLore = yaml.getStringList("spawners." + key + ".keyDrop.keyLore");
                    kd.spawnerMode = yaml.getString("spawners." + key + ".keyDrop.spawnerMode", "RANDOM");
                    String fixedTypeStr = yaml.getString("spawners." + key + ".keyDrop.fixedType", "CREEPER");
                    try {
                        kd.fixedType = EntityType.valueOf(fixedTypeStr.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        kd.fixedType = EntityType.CREEPER;
                    }
                    config.keyDrop = kd;
                }

                configs.put(key, config);
            }
        }

        return configs;
    }
}
