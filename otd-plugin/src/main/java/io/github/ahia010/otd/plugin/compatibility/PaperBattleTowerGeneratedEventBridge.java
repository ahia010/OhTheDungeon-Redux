package io.github.ahia010.otd.plugin.compatibility;

import forge_sandbox.ChunkPos;
import io.github.ahia010.otd.platform.paper.event.BattleTowerGeneratedEvent;
import io.github.ahia010.otd.platform.paper.event.BattleTowerGeneratedEventDispatcher;
import otd.api.event.DungeonGeneratedEvent;
import otd.world.DungeonType;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.PluginManager;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 新旧 BattleTower 生成完成事件的同步兼容桥。
 *
 * <p>生成器模块只依赖分发契约；插件组合根在此将同一完成通知先发布为新平台事件，
 * 再转换为旧版 DungeonGeneratedEvent。事件在结构放置完成后的下一个 tick 同步派发，
 * 保留旧脚本 on_dungeon_placed 及外部监听器所依赖的时序和参数含义。</p>
 */
public final class PaperBattleTowerGeneratedEventBridge implements BattleTowerGeneratedEventDispatcher {

    private final BattleTowerGeneratedEventDispatcher paperEventDispatcher;
    private final PluginManager pluginManager;

    /** 注入新平台事件发布器与 Bukkit 事件管理器。 */
    public PaperBattleTowerGeneratedEventBridge(
            BattleTowerGeneratedEventDispatcher paperEventDispatcher,
            PluginManager pluginManager
    ) {
        this.paperEventDispatcher = Objects.requireNonNull(paperEventDispatcher, "paperEventDispatcher");
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    @Override
    public void generated(World world, Set<BattleTowerGeneratedEvent.ChunkCoordinate> affectedChunks,
                          int centerX, int centerY, int centerZ) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower generated events must be fired on the server main thread");
        }
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(affectedChunks, "affectedChunks");

        paperEventDispatcher.generated(world, affectedChunks, centerX, centerY, centerZ);

        Set<int[]> legacyChunks = new HashSet<>();
        for (BattleTowerGeneratedEvent.ChunkCoordinate chunk : affectedChunks) {
            legacyChunks.add(new int[] {chunk.x(), chunk.z()});
        }
        pluginManager.callEvent(new DungeonGeneratedEvent(
                world, legacyChunks, DungeonType.BattleTower, centerX, centerY, centerZ
        ));
    }
}
