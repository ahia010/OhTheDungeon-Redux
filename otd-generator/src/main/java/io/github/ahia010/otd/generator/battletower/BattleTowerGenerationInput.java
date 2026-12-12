package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Set;

/**
 * Paper 采样层交给 BattleTower 规划器的不可变输入。
 *
 * <p>该对象只包含世界标识和已采样的基础地形信息，不持有 Bukkit 对象。
 * Paper 适配层必须在主线程读取地表高度、生物群系标签和世界下界后再创建输入；
 * 本对象创建后可安全交给纯 Java 规划逻辑。随机数流由调用方单独传入规划入口，
 * 以便规划完成后继续由执行层消费同一个随机数流，保持旧版生成顺序。</p>
 *
 * @param worldKey 世界稳定标识，通常使用世界名称或命名空间键
 * @param originX 区块中心采样点的 X 坐标
 * @param surfaceY 采样点地表最高方块的 Y 坐标
 * @param originZ 区块中心采样点的 Z 坐标
 * @param worldBottom 当前世界配置的生成下界
 * @param biomeTags 采样位置对应的平台无关生物群系标签
 */
public record BattleTowerGenerationInput(
        String worldKey,
        int originX,
        int surfaceY,
        int originZ,
        int worldBottom,
        Set<BattleTowerBiomeTag> biomeTags
) {
    public BattleTowerGenerationInput {
        if (worldKey == null || worldKey.isBlank()) {
            throw new IllegalArgumentException("worldKey must not be blank");
        }
        biomeTags = Set.copyOf(Objects.requireNonNull(biomeTags, "biomeTags"));
    }
}
