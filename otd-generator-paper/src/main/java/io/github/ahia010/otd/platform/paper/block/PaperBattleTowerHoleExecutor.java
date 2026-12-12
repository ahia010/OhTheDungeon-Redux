package io.github.ahia010.otd.platform.paper.block;

import io.github.ahia010.otd.generator.battletower.BattleTowerHoleCandidate;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleSelector;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.Objects;
import java.util.Random;

/**
 * BattleTower 楼层洞口的 Paper 执行器。
 *
 * <p>候选坐标和随机抽取规则由纯 Java 选择器提供；候选是否能挖空取决于实时世界
 * 方块状态，因此检查和修改均在服务器主线程完成。随机数流必须与整座塔的其他
 * 随机决策共用，候选被几何规则拒绝时也不能跳过已发生的随机抽取。</p>
 */
public final class PaperBattleTowerHoleExecutor {

    /**
     * 按楼层策略尝试挖掘洞口。
     *
     * @param world 目标世界
     * @param random 整座塔共享的随机数流
     * @param originX 塔中心 X
     * @param floorY 楼层基准 Y
     * @param originZ 塔中心 Z
     * @param floorMaterial 当前主题地板材质
     * @param attemptLimit 最大候选抽取次数
     * @param topFloor 顶层不尝试开洞
     * @param enabled 主题是否启用洞口
     */
    public void createHoles(World world, Random random, int originX, int floorY, int originZ,
                            Material floorMaterial, int attemptLimit, boolean topFloor, boolean enabled) {
        if (!enabled) {
            return;
        }
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(floorMaterial, "floorMaterial");

        for (int attempt = 0; attempt < attemptLimit && !topFloor; attempt++) {
            BattleTowerHoleCandidate candidate = BattleTowerHoleSelector.nextCandidate(random);
            if (candidate == null) {
                continue;
            }
            int x = originX + candidate.offsetX();
            int y = floorY + 5;
            int z = originZ + candidate.offsetZ();
            if (world.getBlockAt(x, y, z).getType() == floorMaterial
                    && world.getBlockAt(x, y + 1, z).getType() != Material.SPAWNER) {
                world.getBlockAt(x, y, z).setType(Material.AIR, false);
            }
        }
    }

    /** Bukkit 世界读取和方块修改必须在服务器主线程执行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower hole execution must run on the server main thread");
        }
    }
}
