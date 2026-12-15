package otd.config.content;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import otd.util.ConsoleManager;

/**
 * 副本内容注册表（单例）—— 启动时扫描 dungeons/*.yml 和 loots/*.yml，
 * 反序列化为强类型 DungeonContent 对象，供各副本 Populator 读取。
 * /otd_reload 时调用 reload() 热重载。
 */
public class DungeonContentRegistry {

    private static DungeonContentRegistry instance;

    private final JavaPlugin plugin;
    private final File dungeonsDir;
    private final File lootsDir;
    private final Map<String, DungeonContent> registry = new HashMap<>();

    private DungeonContentRegistry(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dungeonsDir = new File(plugin.getDataFolder(), "dungeons");
        this.lootsDir = new File(plugin.getDataFolder(), "loots");
    }

    /**
     * 获取单例实例
     */
    public static DungeonContentRegistry getInstance(JavaPlugin plugin) {
        if (instance == null) {
            instance = new DungeonContentRegistry(plugin);
        }
        return instance;
    }

    /**
     * 获取所有已注册的副本名称
     * @return 副本名称列表
     */
    public java.util.Set<String> getRegisteredDungeons() {
        return registry.keySet();
    }

    /**
     * 获取已注册的内容
     * @param dungeon 副本标识（如 "maze"）
     * @return 内容对象，未注册返回 null
     */
    public DungeonContent get(String dungeon) {
        return registry.get(dungeon);
    }

    /**
     * 加载所有 dungeons/*.yml 和 loots/*.yml
     */
    public void loadAll() {
        registry.clear();
        if (!dungeonsDir.exists()) dungeonsDir.mkdirs();
        if (!lootsDir.exists()) lootsDir.mkdirs();

        File[] files = dungeonsDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String dungeonName = file.getName().replace(".yml", "");
                try {
                    DungeonContent content = loadFromYaml(file);
                    content.dungeon = dungeonName;
                    registry.put(dungeonName, content);
                    ConsoleManager.logInfo("Loaded dungeon content: " + dungeonName);
                } catch (Exception e) {
                    ConsoleManager.logError("Failed to load dungeon content: " + dungeonName);
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * 热重载（/otd_reload 调用）
     */
    public void reload() {
        loadAll();
    }

    /**
     * 从 YAML 文件反序列化为 DungeonContent
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private DungeonContent loadFromYaml(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        DungeonContent content = new DungeonContent();
        content.version = yaml.getInt("version", 1);

        // 加载方块调色板
        if (yaml.isConfigurationSection("blocks")) {
            content.blocks = new BlockPalette();
            content.blocks.wall = parseMaterialList(yaml.getStringList("blocks.wall"));
            content.blocks.floor = parseMaterialList(yaml.getStringList("blocks.floor"));
            content.blocks.ceiling = parseMaterialList(yaml.getStringList("blocks.ceiling"));

            if (yaml.isConfigurationSection("blocks.decoration")) {
                for (String key : yaml.getConfigurationSection("blocks.decoration").getKeys(false)) {
                    BlockPalette.DecorationDef dec = new BlockPalette.DecorationDef();
                    dec.id = key;
                    dec.chance = yaml.getDouble("blocks.decoration." + key + ".chance", 0.1);
                    dec.materials = parseMaterialList(yaml.getStringList("blocks.decoration." + key + ".materials"));
                    content.blocks.decoration.add(dec);
                }
            }
        }

        // 加载宝箱定义
        if (yaml.isConfigurationSection("chests")) {
            content.chests = new ArrayList<>();
            for (String key : yaml.getConfigurationSection("chests").getKeys(false)) {
                DungeonContent.ChestDef chest = new DungeonContent.ChestDef();
                chest.id = key;
                chest.chance = yaml.getDouble("chests." + key + ".chance", 0.5);
                chest.lootTable = yaml.getString("chests." + key + ".lootTable", "");
                chest.locked = yaml.getBoolean("chests." + key + ".locked", false);
                chest.keyRequired = yaml.getBoolean("chests." + key + ".keyRequired", false);
                chest.breakableBeforeOpen = yaml.getBoolean("chests." + key + ".breakableBeforeOpen", true);
                content.chests.add(chest);
            }
        }

        // 加载生成器房间定义
        if (yaml.isConfigurationSection("spawnerRooms")) {
            content.spawnerRooms = new ArrayList<>();
            for (String key : yaml.getConfigurationSection("spawnerRooms").getKeys(false)) {
                DungeonContent.SpawnerRoomDef room = new DungeonContent.SpawnerRoomDef();
                room.id = key;
                room.enabled = yaml.getBoolean("spawnerRooms." + key + ".enabled", true);
                room.coreBlock = Material.matchMaterial(yaml.getString("spawnerRooms." + key + ".coreBlock", "NETHER_BRICK"));
                room.spawner = Material.matchMaterial(yaml.getString("spawnerRooms." + key + ".spawner", "CREEPER"));
                room.minDistanceFromSpawn = yaml.getInt("spawnerRooms." + key + ".minDistanceFromSpawn", 12);
                room.rewardChests = yaml.getInt("spawnerRooms." + key + ".rewardChests", 0);
                content.spawnerRooms.add(room);
            }
        }

        // 加载水下建筑配置
        if (yaml.isConfigurationSection("placement.underwater")) {
            content.placement = new DungeonContent.UnderwaterConfig();
            content.placement.enabled = yaml.getBoolean("placement.underwater.enabled", false);
            content.placement.biomes = yaml.getStringList("placement.underwater.biomes");
            content.placement.seaLevelOffset = yaml.getInt("placement.underwater.seaLevelOffset", 0);
            content.placement.wallMaterial = Material.matchMaterial(
                    yaml.getString("placement.underwater.wallMaterial", "GLASS"));
            content.placement.entranceType = yaml.getString("placement.underwater.entranceType", "SHAFT");
            content.placement.waterFlow = yaml.getBoolean("placement.underwater.waterFlow", true);
        }

        return content;
    }

    /**
     * 将字符串列表解析为 Material 列表
     */
    private List<Material> parseMaterialList(List<String> names) {
        List<Material> result = new ArrayList<>();
        if (names == null) return result;
        for (String name : names) {
            Material mat = Material.matchMaterial(name);
            if (mat != null) result.add(mat);
        }
        return result;
    }
}
