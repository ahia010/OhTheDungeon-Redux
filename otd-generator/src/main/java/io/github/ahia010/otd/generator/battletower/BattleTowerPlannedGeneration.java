package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;

/**
 * BattleTower 单次生成的完整纯 Java 规划结果。
 *
 * <p>结果包含主题/地下模式决策和楼层几何计划，不包含 Bukkit 世界对象、方块状态、
 * 容器库存或事件。Paper 执行层按计划楼层顺序落地；执行时仍须使用规划入口传入的
 * 同一随机数流，不能重新创建 Random，否则刷怪笼、宝箱和洞口的历史随机序列会改变。</p>
 */
public record BattleTowerPlannedGeneration(
        BattleTowerGenerationInput input,
        BattleTowerSpawnDecision spawnDecision,
        BattleTowerDungeonPlan dungeonPlan
) {
    public BattleTowerPlannedGeneration {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(spawnDecision, "spawnDecision");
        Objects.requireNonNull(dungeonPlan, "dungeonPlan");
        if (spawnDecision.type() != dungeonPlan.theme().type()) {
            throw new IllegalArgumentException("Spawn decision and dungeon plan themes must match");
        }
        if (spawnDecision.underground() != dungeonPlan.underground()) {
            throw new IllegalArgumentException("Spawn decision and dungeon plan modes must match");
        }
    }

    /** 返回生成计划对应的世界标识，供 Paper 执行层定位目标世界。 */
    public String worldKey() {
        return input.worldKey();
    }

    /** 返回区块中心采样点坐标；不在规划结果中缓存 Bukkit Location。 */
    public int originX() {
        return input.originX();
    }

    /** 返回区块中心采样点坐标；不在规划结果中缓存 Bukkit Location。 */
    public int originZ() {
        return input.originZ();
    }
}
