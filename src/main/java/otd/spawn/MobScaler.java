package otd.spawn;

/**
 * 怪物等级/楼层参数缩放器。
 * 根据生成器配置和当前楼层计算怪物的等级、数量、血量、伤害。
 */
public class MobScaler {

    /**
     * 计算指定楼层的怪物等级
     * @param config 生成器配置
     * @param floor 当前楼层
     * @return 怪物等级
     */
    public static int calculateLevel(SpawnerConfig config, int floor) {
        return config.levelBase + floor * config.levelPerFloor;
    }

    /**
     * 计算指定楼层的生成数量
     * @param config 生成器配置
     * @param floor 当前楼层
     * @return 生成数量
     */
    public static int calculateCount(SpawnerConfig config, int floor) {
        return config.count + floor * config.countPerFloor;
    }

    /**
     * 计算指定等级的怪物血量倍率
     * @param config 生成器配置
     * @param level 怪物等级
     * @return 血量倍率（1.0 = 原版）
     */
    public static double calculateHealthScale(SpawnerConfig config, int level) {
        return config.healthScale * (1.0 + (level - 1) * config.healthPerLevel);
    }

    /**
     * 计算指定等级的怪物伤害倍率
     * @param config 生成器配置
     * @param level 怪物等级
     * @return 伤害倍率（1.0 = 原版）
     */
    public static double calculateDamageScale(SpawnerConfig config, int level) {
        return config.damageScale * (1.0 + (level - 1) * config.damagePerLevel);
    }

    /**
     * 检查指定楼层是否在生成器配置的楼层范围内
     * @param config 生成器配置
     * @param floor 当前楼层
     * @return 是否在范围内
     */
    public static boolean isInFloorRange(SpawnerConfig config, int floor) {
        return floor >= config.floorMin && floor <= config.floorMax;
    }
}

