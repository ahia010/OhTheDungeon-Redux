package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * 组合 BattleTower 的生成判定与几何规划，是平台无关的单次规划入口。
 *
 * <p>主题判定先于世界配置读取；非稀有主题路径先惰性读取生物群系，再读取世界下界，
 * 随后才判定地下模式。该顺序复刻旧版调用时点。传入的 Random 会被消费且不会复制，
 * 返回后必须将同一实例交给 Paper 执行层，以延续刷怪笼、宝箱和洞口的随机序列。</p>
 */
public final class BattleTowerPlanner {

    private BattleTowerPlanner() {
    }

    /**
     * 使用输入中已采样的标签和旧版默认世界下界 5 生成计划。
     */
    public static BattleTowerPlannedGeneration plan(BattleTowerGenerationInput input, Random random) {
        Objects.requireNonNull(input, "input");
        return plan(input, random, () -> 5, input::biomeTags);
    }

    /**
     * 使用惰性生物群系供应器和旧版默认世界下界生成计划。
     * 稀有 Netherrack 命中时不会调用生物群系供应器。
     */
    public static BattleTowerPlannedGeneration plan(
            BattleTowerGenerationInput input,
            Random random,
            Supplier<Set<BattleTowerBiomeTag>> biomeTagsSupplier
    ) {
        return plan(input, random, () -> 5, biomeTagsSupplier);
    }

    /**
     * 使用惰性配置与生物群系供应器生成完整计划。
     *
     * <p>调用顺序严格为：抽取稀有主题；若未命中则读取生物群系标签并完成主题选择；
     * 然后读取世界下界；只有采样高度高于下界五格时才消费地下模式的随机布尔值。
     * 配置供应器在主题选择之后调用，确保没有提前读取 WorldConfig。每个供应器最多调用一次。</p>
     *
     * @param input Paper 层采样得到的不可变世界输入
     * @param random 本次生成唯一共享的随机数流；方法会消费该实例
     * @param configuredBottom 世界下界读取器，主题选择结束后调用一次
     * @param biomeTagsSupplier 生物群系标签读取器，稀有主题命中时不调用
     * @return 包含主题判定和楼层几何计划的不可变结果
     */
    public static BattleTowerPlannedGeneration plan(
            BattleTowerGenerationInput input,
            Random random,
            IntSupplier configuredBottom,
            Supplier<Set<BattleTowerBiomeTag>> biomeTagsSupplier
    ) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(configuredBottom, "configuredBottom");
        Objects.requireNonNull(biomeTagsSupplier, "biomeTagsSupplier");

        int[] resolvedBottom = new int[1];

        // BattleTowerSpawnPlanner 内部先完成主题/生物群系判定，再执行此配置读取器。
        BattleTowerSpawnDecision decision = BattleTowerSpawnPlanner.plan(
                random,
                input.surfaceY(),
                () -> {
                    int bottom = configuredBottom.getAsInt();
                    resolvedBottom[0] = bottom;
                    return bottom;
                },
                biomeTagsSupplier
        );

        // 几何规划使用刚才同一次读取的下界，不能再次访问配置服务。
        BattleTowerDungeonPlan dungeonPlan = BattleTowerDungeonPlan.create(
                input.surfaceY(),
                resolvedBottom[0],
                decision.underground(),
                decision.type()
        );

        return new BattleTowerPlannedGeneration(input, decision, dungeonPlan);
    }
}
