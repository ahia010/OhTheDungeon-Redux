package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 组合 BattleTower 的生成判定与几何规划，是平台无关的单次规划入口。
 *
 * <p>方法先执行主题判定，再读取世界下界对应的地下模式判定，最后组装楼层计划。
 * 传入的 Random 会被消费且不会复制，返回后必须将同一实例交给 Paper 执行层，
 * 以延续刷怪笼、宝箱和洞口的随机序列。本类不读取或修改世界。</p>
 */
public final class BattleTowerPlanner {

    private BattleTowerPlanner() {
    }

    /**
     * 根据已采样输入和输入中携带的生物群系标签生成计划。
     * 适用于调用方已提前完成生物群系采样的情况。
     */
    public static BattleTowerPlannedGeneration plan(
            BattleTowerGenerationInput input,
            Random random
    ) {
        Objects.requireNonNull(input, "input");
        return plan(input, random, input::biomeTags);
    }

    /**
     * 使用惰性生物群系供应器生成一次完整计划。
     *
     * <p>旧版生成器只有在稀有主题随机判定未命中时才读取生物群系。
     * 此重载保留该时点：若稀有主题命中，供应器不会被调用，避免额外世界读取；
     * 非稀有路径则只调用一次供应器。供应器中的平台读取必须由调用方保证线程安全。</p>
     *
     * @param input Paper 层采样得到的不可变世界输入
     * @param random 本次生成唯一共享的随机数流；方法会消费该实例
     * @param biomeTagsSupplier 生物群系标签供应器，按旧版决策路径惰性调用
     * @return 包含主题判定和楼层几何计划的不可变结果
     */
    public static BattleTowerPlannedGeneration plan(
            BattleTowerGenerationInput input,
            Random random,
            Supplier<Set<BattleTowerBiomeTag>> biomeTagsSupplier
    ) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(biomeTagsSupplier, "biomeTagsSupplier");

        // 先判定主题，再判定地下模式；生物群系供应器只在需要时读取。
        BattleTowerSpawnDecision decision = BattleTowerSpawnPlanner.plan(
                random,
                input.surfaceY(),
                input::worldBottom,
                biomeTagsSupplier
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
