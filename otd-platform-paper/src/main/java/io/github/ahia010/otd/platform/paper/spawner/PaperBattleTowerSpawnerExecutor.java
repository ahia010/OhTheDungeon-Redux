package io.github.ahia010.otd.platform.paper.spawner;

import io.github.ahia010.otd.generator.battletower.BattleTowerLayout;
import io.github.ahia010.otd.generator.battletower.BattleTowerMob;
import io.github.ahia010.otd.generator.battletower.BattleTowerMobSelector;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.Random;

/**
 * BattleTower 楼层刷怪笼的 Paper 执行器。
 *
 * <p>本类只负责刷怪笼方块、刷怪类型和延迟标记调用；拒绝概率、持久化标签及服务端
 * 刷怪笼附加规则由注入的 {@link BattleTowerSpawnerMarker} 提供。怪物选择继续消费
 * 塔级共享 Random，每个刷怪笼各消费一次 nextInt(10)。所有世界操作和标记回调均在
 * Paper 主线程执行。</p>
 */
public final class PaperBattleTowerSpawnerExecutor {

    private final Plugin plugin;
    private final BattleTowerSpawnerMarker marker;

    /**
     * 创建绑定到插件生命周期的刷怪笼执行器。
     *
     * @param plugin 用于安排下一个 tick 标记任务的插件
     * @param marker 由组合根注入的刷怪笼标记服务
     */
    public PaperBattleTowerSpawnerExecutor(Plugin plugin, BattleTowerSpawnerMarker marker) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.marker = Objects.requireNonNull(marker, "marker");
    }

    /**
     * 在当前楼层放置刷怪笼，或清理未启用主题所保留的刷怪笼位置。
     *
     * @param world 目标世界
     * @param random 整座塔共享的随机数流
     * @param originX 塔中心 X
     * @param floorY 楼层基准 Y
     * @param originZ 塔中心 Z
     * @param themeEnabled 主题是否启用刷怪笼内容
     * @param rewardFloor 奖励层不放置刷怪笼
     */
    public void place(World world, Random random, int originX, int floorY, int originZ,
                      boolean themeEnabled, boolean rewardFloor) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");
        if (rewardFloor) {
            return;
        }

        var positions = BattleTowerLayout.spawnerPositions();
        Block first = world.getBlockAt(originX + positions.get(0).x(),
                floorY + positions.get(0).y(), originZ + positions.get(0).z());
        Block second = world.getBlockAt(originX + positions.get(1).x(),
                floorY + positions.get(1).y(), originZ + positions.get(1).z());

        if (!themeEnabled) {
            first.setType(Material.AIR, false);
            second.setType(Material.AIR, false);
            return;
        }

        try {
            configureSpawner(first, BattleTowerMobSelector.select(random));
            scheduleMarker(first);
            configureSpawner(second, BattleTowerMobSelector.select(random));
            scheduleMarker(second);
        } catch (Exception exception) {
            // 保留旧版兼容行为：任一刷怪笼初始化失败时，成对清理两个预留位置。
            first.setType(Material.AIR, true);
            second.setType(Material.AIR, true);
        }
    }

    /** 设置刷怪类型并立即保存方块状态；调用者已保证位于主线程。 */
    private static void configureSpawner(Block block, BattleTowerMob mob) {
        block.setType(Material.SPAWNER, true);
        CreatureSpawner spawner = (CreatureSpawner) block.getState();
        spawner.setSpawnedType(toEntityType(mob));
        spawner.update();
    }

    /** 标记必须推迟一个 tick，维持旧版 API 的可见方块状态时序。 */
    private void scheduleMarker(Block block) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> marker.mark(block), 1L);
    }

    /** 将领域怪物类型映射为 Paper 实体枚举。 */
    private static EntityType toEntityType(BattleTowerMob mob) {
        return switch (mob) {
            case SKELETON -> EntityType.SKELETON;
            case ZOMBIE -> EntityType.ZOMBIE;
            case SPIDER -> EntityType.SPIDER;
            case CAVE_SPIDER -> EntityType.CAVE_SPIDER;
        };
    }

    /** Bukkit 世界和刷怪笼 API 只能在服务器主线程调用。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower spawner execution must run on the server main thread");
        }
    }
}
