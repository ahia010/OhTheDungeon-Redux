package otd.spawn;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

/**
 * 生成器配置 —— 对应 spawners/<dungeon>.yml 中的每个 spawner 条目。
 * 包含来源、等级缩放、数量缩放、钥匙掉落等配置。
 */
public class SpawnerConfig {

    /** 生成器标识（如 "creeper"） */
    public String id;

    /** 怪物来源 */
    public MobSource source = MobSource.VANILLA;

    /** MythicMobs ID（source=MYTHIC 时使用） */
    public String mythicId = "";

    /** EcoMobs ID（source=ECO 时使用） */
    public String ecoId = "";

    /** 基础等级 */
    public int levelBase = 1;

    /** 每层 +N 级 */
    public int levelPerFloor = 1;

    /** 生成数量 */
    public int count = 4;

    /** 每层 +N 只 */
    public int countPerFloor = 1;

    /** 血量倍率基数 */
    public double healthScale = 1.0;

    /** 每级 +N% 血量 */
    public double healthPerLevel = 0.15;

    /** 伤害倍率基数 */
    public double damageScale = 1.0;

    /** 每级 +N% 伤害 */
    public double damagePerLevel = 0.10;

    /** 出现的楼层范围 [min, max] */
    public int floorMin = 1;
    public int floorMax = 7;

    /** 钥匙掉落配置 */
    public KeyDropConfig keyDrop = new KeyDropConfig();

    /**
     * 钥匙掉落配置
     */
    public static class KeyDropConfig {
        public boolean enabled = false;
        public double chance = 0.3;
        public int minKeys = 1;
        public int maxKeys = 3;
        public Material keyItem = Material.PAPER;
        public String keyName = "试炼钥匙";
        public List<String> keyLore;
        public String spawnerMode = "RANDOM"; // RANDOM / FIXED
        public EntityType fixedType = EntityType.CREEPER;
    }
}

