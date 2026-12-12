package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import io.github.ahia010.otd.generator.battletower.BattleTowerGenerationInput;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.Objects;
import java.util.Set;

/**
 * 在 Paper 主线程采样 BattleTower 的世界标识、结构坐标和地表高度。
 *
 * <p>此采样器不读取生物群系或世界配置。调用方可将生物群系标签传入，也可传空集合并
 * 通过规划器供应器按旧版决策时点惰性读取；世界下界同样由规划器的配置供应器延迟读取。
 * 返回对象不包含 Bukkit 类型，可安全交给纯 Java 规划层。</p>
 */
public final class PaperBattleTowerInputSampler {

    /**
     * 采样单次 BattleTower 生成输入。
     *
     * @param world 目标 Bukkit 世界
     * @param originX 区块中心采样点 X 坐标
     * @param originZ 区块中心采样点 Z 坐标
     * @param biomeTags 已提前采样的标签；需要惰性采样时传入空集合
     * @return 不含 Bukkit 类型的不可变规划输入
     */
    public BattleTowerGenerationInput sample(World world, int originX, int originZ,
                                             Set<BattleTowerBiomeTag> biomeTags) {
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
                biomeTags
        );
    }
}
