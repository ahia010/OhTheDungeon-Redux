package otd.dungeon.battletower;

import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import io.github.ahia010.otd.generator.battletower.BattleTowerMob;
import io.github.ahia010.otd.generator.battletower.BattleTowerMobSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;
import otd.Main;
import otd.lib.spawner.SpawnerDecryAPI;
import otd.world.DungeonType;

/**
 * BattleTower 楼层刷怪笼的 Bukkit 执行适配器。
 * 根据主题和楼层类型决定是否生成刷怪笼，并使用共享随机数流选择怪物；
 * 刷怪笼解密标记延迟一个 tick 设置，保持旧版插件 API 的调用时序。
 */
final class BattleTowerSpawnerAdapter {
    private BattleTowerSpawnerAdapter() {}
    /**
     * 在当前楼层生成刷怪笼或清理非奖励主题对应的预留位置。
     * @param world 目标世界，必须在主线程调用
     * @param random 整座塔共享的随机数流
     * @param originX 塔中心 X 坐标
     * @param floorY 当前楼层基准高度
     * @param originZ 塔中心 Z 坐标
     * @param themeEnabled 当前主题是否启用刷怪笼机制
     * @param rewardFloor 当前楼层是否为奖励层；奖励层不放置刷怪笼
     */
    static void place(World world, Random random, int originX, int floorY, int originZ,
                      boolean themeEnabled, boolean rewardFloor) {
        if (rewardFloor) return;
        if (themeEnabled) {
            Offset first = BattleTowerLayout.spawnerPositions().get(0);
            Offset second = BattleTowerLayout.spawnerPositions().get(1);
            Block block1 = world.getBlockAt(originX + first.x(), floorY + first.y(), originZ + first.z());
            Block block2 = world.getBlockAt(originX + second.x(), floorY + second.y(), originZ + second.z());
            try {
                block1.setType(Material.SPAWNER, true);
                CreatureSpawner spawner = (CreatureSpawner) block1.getState();
                spawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
                spawner.update();
                Bukkit.getScheduler().runTaskLater(Main.instance,
                        () -> SpawnerDecryAPI.setSpawnerDecry(block1, Main.instance, DungeonType.BattleTower, true), 1L);
                block2.setType(Material.SPAWNER, true);
                spawner = (CreatureSpawner) block2.getState();
                spawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
                spawner.update();
                Bukkit.getScheduler().runTaskLater(Main.instance,
                        () -> SpawnerDecryAPI.setSpawnerDecry(block2, Main.instance, DungeonType.BattleTower, true), 1L);
            } catch (Exception ex) {
                block1.setType(Material.AIR, true);
                block2.setType(Material.AIR, true);
            }
        } else {
            world.getBlockAt(originX + 2, floorY + 6, originZ + 2).setType(Material.AIR, false);
            world.getBlockAt(originX - 3, floorY + 6, originZ + 2).setType(Material.AIR, false);
        }
    }
    /** 将平台无关的怪物类型映射为 Bukkit EntityType。 */
    private static EntityType toEntityType(BattleTowerMob mob) {
        return switch (mob) {
            case SKELETON -> EntityType.SKELETON;
            case ZOMBIE -> EntityType.ZOMBIE;
            case SPIDER -> EntityType.SPIDER;
            case CAVE_SPIDER -> EntityType.CAVE_SPIDER;
        };
    }
}
