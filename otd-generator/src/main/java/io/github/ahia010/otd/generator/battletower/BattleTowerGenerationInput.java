package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;
import java.util.Set;

/**
 * Paper 采样层交给 BattleTower 规划器的不可变输入。
 *
 * <p>该对象只携带世界标识、采样坐标和地表高度，不持有 Bukkit 对象，也不提前读取
 * 世界级配置。生物群系标签在已采样时可放入本对象；若调用方需要保留旧版惰性世界读取，
 * 可传入空集合并通过规划器的供应器重载延迟获取标签。</p>
 *
 * @param worldKey 世界稳定标识，通常使用世界名称或命名空间键
 * @param originX 区块中心采样点的 X 坐标
 * @param surfaceY 采样点地表最高方块的 Y 坐标
 * @param originZ 区块中心采样点的 Z 坐标
 * @param biomeTags 已提前采样的平台无关生物群系标签；惰性采样路径可传空集合
 */
public record BattleTowerGenerationInput(
        String worldKey,
        int originX,
        int surfaceY,
        int originZ,
        Set<BattleTowerBiomeTag> biomeTags
) {
    public BattleTowerGenerationInput {
        if (worldKey == null || worldKey.isBlank()) {
            throw new IllegalArgumentException("worldKey must not be blank");
        }
        biomeTags = Set.copyOf(Objects.requireNonNull(biomeTags, "biomeTags"));
    }
}
