package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import io.github.ahia010.otd.generator.battletower.BattleTowerGenerationInput;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.Objects;
import java.util.Set;

/**
 * 在 Paper 主线程采样 BattleTower 规划所需的最小世界输入。
 *
 * <p>本类只负责读取世界名称和采样坐标的地表高度，并接收由上层生物群系适配器
 * 与世界配置服务提供的标签、世界下界。它不做主题判定、不消费随机数，也不修改世界。
 * 返回值不包含 Bukkit 对象，可安全传入纯 Java BattleTowerPlanner。</p>
 */
public final class PaperBattleTowerInputSampler {

    /**
     * 采样单次 BattleTower 生成输入。
     *
     * @param world 目标 Bukkit 世界
     * @param originX 区块中心采样点 X 坐标
     * @param originZ 区块中心采样点 Z 坐标
     * @param worldBottom 已从配置服务读取的世界生成下界
     * @param biomeTags 已由平台生物群系适配器转换的标签
     * @return 不含 Bukkit 类型的不可变规划输入
     */
    public BattleTowerGenerationInput sample(World world, int originX, int originZ,
                                             int worldBottom, Set<BattleTowerBiomeTag> biomeTags) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower terrain sampling must run on the server main thread");
        }
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(biomeTags, "biomeTags");
        int surfaceY = world.getHighestBlockYAt(originX, originZ);
        return new BattleTowerGenerationInput(
                world.getName(),
                originX,
                surfaceY,
                originZ,
                worldBottom,
                biomeTags
        );
    }
}
