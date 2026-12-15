package otd.config.content;

import java.util.List;

import org.bukkit.Material;

/**
 * 副本内容定义 —— 从 dungeons/<dungeon>.yml 加载。
 * 包含方块调色板、宝箱定义、生成器房间定义、水下建筑配置。
 */
public class DungeonContent {

    /** 副本标识（如 "maze", "roguelike"） */
    public String dungeon;

    /** 版本号 */
    public int version = 1;

    /** 环境方块调色板 */
    public BlockPalette blocks;

    /** 宝箱定义列表 */
    public List<ChestDef> chests;

    /** 生成器房间定义 */
    public List<SpawnerRoomDef> spawnerRooms;

    /** 水下建筑配置 */
    public UnderwaterConfig placement;

    /**
     * 宝箱定义
     */
    public static class ChestDef {
        public String id;
        public double chance;
        public String lootTable;
        public boolean locked = false;
        public boolean keyRequired = false;
        public boolean breakableBeforeOpen = true;
    }

    /**
     * 生成器房间定义
     */
    public static class SpawnerRoomDef {
        public String id;
        public boolean enabled = true;
        public Material coreBlock;
        public Material spawner;
        public List<Material> coreSpawners;
        public int minDistanceFromSpawn = 12;
        public int rewardChests = 0;
    }

    /**
     * 水下建筑配置
     */
    public static class UnderwaterConfig {
        public boolean enabled = false;
        public List<String> biomes;
        public int seaLevelOffset = 0;
        public Material wallMaterial = Material.GLASS;
        public String entranceType = "SHAFT";
        public boolean waterFlow = true;
    }
}

