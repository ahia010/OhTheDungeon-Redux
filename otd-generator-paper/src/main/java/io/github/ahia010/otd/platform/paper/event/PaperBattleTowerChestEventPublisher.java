package io.github.ahia010.otd.platform.paper.event;

import io.github.ahia010.otd.platform.paper.inventory.BattleTowerChestEventDispatcher;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.PluginManager;

import java.util.Objects;

/**
 * 将 BattleTower 容器完成回调派发为 Bukkit 事件。
 *
 * <p>由 Paper 执行层在库存填充完成后调用。发布器不负责放置方块或生成战利品，
 * 也不异步派发事件，保证监听器看到的是已经写入库存的容器。</p>
 */
public final class PaperBattleTowerChestEventPublisher implements BattleTowerChestEventDispatcher {

    private final PluginManager pluginManager;

    public PaperBattleTowerChestEventPublisher(PluginManager pluginManager) {
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    @Override
    public void chestPlaced(World world, Location location) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower chest events must be fired on the server main thread");
        }
        pluginManager.callEvent(new BattleTowerChestPlacedEvent(world, location));
    }
}
