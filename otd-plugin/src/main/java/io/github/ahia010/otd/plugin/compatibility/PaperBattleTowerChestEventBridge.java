package io.github.ahia010.otd.plugin.compatibility;

import io.github.ahia010.otd.platform.paper.event.BattleTowerChestPlacedEvent;
import io.github.ahia010.otd.platform.paper.inventory.BattleTowerChestEventDispatcher;
import otd.api.event.ChestEvent;
import otd.world.DungeonType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;

import java.util.Objects;

/**
 * 新旧 BattleTower 宝箱事件的同步兼容桥。
 *
 * <p>Paper 生成器只依赖事件分发接口，不依赖旧 API 包。插件组合根注入本桥后，
 * 每个容器在战利品填充完成时先发布新事件，再发布旧版 ChestEvent；两者均在
 * 主线程同步触发，不改变宝箱放置、库存填充与延迟任务的执行顺序。</p>
 */
public final class PaperBattleTowerChestEventBridge implements BattleTowerChestEventDispatcher {

    private final BattleTowerChestEventDispatcher paperEventDispatcher;
    private final PluginManager pluginManager;

    /**
     * 创建兼容桥。
     *
     * @param paperEventDispatcher 新平台 Paper 事件发布器
     * @param pluginManager Bukkit 插件事件管理器
     */
    public PaperBattleTowerChestEventBridge(
            BattleTowerChestEventDispatcher paperEventDispatcher,
            PluginManager pluginManager
    ) {
        this.paperEventDispatcher = Objects.requireNonNull(paperEventDispatcher, "paperEventDispatcher");
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    /**
     * 同步发布新旧事件，调用时容器已放置且战利品已填充。
     *
     * @param world 容器所在世界
     * @param location 容器方块坐标
     */
    @Override
    public void chestPlaced(World world, Location location) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower chest events must be fired on the server main thread");
        }
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(location, "location");

        paperEventDispatcher.chestPlaced(world, location);
        pluginManager.callEvent(new ChestEvent(DungeonType.BattleTower, "", location));
    }
}
