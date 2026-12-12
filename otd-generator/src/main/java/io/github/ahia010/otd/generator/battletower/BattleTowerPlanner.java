package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Random;

/**
 * 组合 BattleTower 的生成判定与几何规划，是平台无关的单次规划入口。
 *
 * <p>调用方应先在 Paper 主线程完成地形采样并构造 {@link BattleTowerGenerationInput}，
 * 再将原始随机数流传入本类。方法先执行主题判定，再读取世界下界对应的地下模式判定，
 * 最后组装楼层计划；传入的 Random 会被消费且不会复制，返回后必须将同一实例交给
 * Paper 执行层，以延续刷怪笼、宝箱和洞口的随机序列。本类不读取或修改世界。</p>
 */
public final class BattleTowerPlanner {

    private BattleTowerPlanner() {
    }

    /**
     * 根据已采样输入生成一次完整 BattleTower 计划。
     *
     * @param input Paper 层采样得到的不可变世界输入
     * @param random 本次生成唯一共享的随机数流；方法会消费该实例
     * @return 包含主题判定和楼层几何计划的不可变结果
     * @throws NullPointerException 输入或随机数流为空时抛出
     */
    public static BattleTowerPlannedGeneration plan(
            BattleTowerGenerationInput input,
            Random random
    ) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(random, "random");

        // 先判定主题，再判定地下模式；顺序与旧版 Populator 保持一致。
        BattleTowerSpawnDecision decision = BattleTowerSpawnPlanner.plan(
                random,
                input.surfaceY(),
                input::worldBottom,
                input::biomeTags
        );

        // 几何规划只消费已确定的主题和高度，不额外消耗随机数。
        BattleTowerDungeonPlan dungeonPlan = BattleTowerDungeonPlan.create(
                input.surfaceY(),
                input.worldBottom(),
                decision.underground(),
                decision.type()
        );

        return new BattleTowerPlannedGeneration(input, decision, dungeonPlan);
    }
}
