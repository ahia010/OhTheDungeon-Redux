package io.github.ahia010.otd.platform.paper.event;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.PluginManager;

import java.util.Objects;
import java.util.Set;

/**
 * 将 BattleTower 生成完成通知发布为新平台 Paper 事件。
 *
 * <p>本类不负责区块生成或调度；调用方必须在生成完成后的主线程时点调用。</p>
 */
public final class PaperBattleTowerGeneratedEventPublisher implements BattleTowerGeneratedEventDispatcher {

    private final PluginManager pluginManager;

    /** 注入 Bukkit 事件管理器。 */
    public PaperBattleTowerGeneratedEventPublisher(PluginManager pluginManager) {
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    @Override
    public void generated(World world, Set<BattleTowerGeneratedEvent.ChunkCoordinate> affectedChunks,
                          int centerX, int centerY, int centerZ) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower generated events must be fired on the server main thread");
        }
        pluginManager.callEvent(new BattleTowerGeneratedEvent(
                world, affectedChunks, centerX, centerY, centerZ
        ));
    }
}
