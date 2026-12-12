package otd.dungeon.battletower;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.World;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleCandidate;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleSelector;

/**
 * BattleTower 楼层洞口的 Bukkit 适配器。
 * 候选位置由纯 Java 选择器产生，但是否挖空必须读取当前世界方块状态，
 * 因此该检查和方块修改只能在服务器主线程执行。
 */
final class BattleTowerHoleAdapter {
    private BattleTowerHoleAdapter() {}
    /**
     * 按尝试上限抽取洞口候选；仅当地板材质匹配且上方不是刷怪笼时挖空。
     * @param world 目标世界，必须在主线程调用
     * @param random 整座塔共享的随机数流
     * @param originX 塔中心 X 坐标
     * @param floorY 当前楼层基准高度
     * @param originZ 塔中心 Z 坐标
     * @param floorMaterial 当前主题的地板材质
     * @param attemptLimit 最大候选抽取次数
     * @param topFloor 是否为顶层；顶层不尝试开洞
     * @param enabled 当前主题是否启用洞口机制
     */
    static void createHoles(World world, Random random, int originX, int floorY, int originZ,
                            Material floorMaterial, int attemptLimit, boolean topFloor, boolean enabled) {
        if (!enabled) return;
        for (int attempt = 0; attempt < attemptLimit && !topFloor; attempt++) {
            BattleTowerHoleCandidate candidate = BattleTowerHoleSelector.nextCandidate(random);
            if (candidate == null) continue;
            int x = originX + candidate.offsetX();
            int y = floorY + 5;
            int z = originZ + candidate.offsetZ();
            if (world.getBlockAt(x, y, z).getType() == floorMaterial
                    && world.getBlockAt(x, y + 1, z).getType() != Material.SPAWNER) {
                world.getBlockAt(x, y, z).setType(Material.AIR, false);
            }
        }
    }
}
