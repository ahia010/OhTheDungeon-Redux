package io.github.ahia010.otd.platform.paper.event;

import org.bukkit.World;

import java.util.Set;

/**
 * BattleTower 生成完成事件的注入式分发契约。
 *
 * <p>生成服务只报告完成时的世界、受影响区块和中心坐标，不绑定具体 Bukkit 事件或
 * 旧版插件 API。插件组合根可以在此边界同时接入新事件和迁移期兼容事件。</p>
 */
@FunctionalInterface
public interface BattleTowerGeneratedEventDispatcher {

    /**
     * 在生成执行完毕后的调度时点分发完成通知。
     *
     * @param world 生成所在世界
     * @param affectedChunks 本次结构影响的区块坐标集合
     * @param centerX 结构中心采样点 X
     * @param centerY 结构中心地表高度
     * @param centerZ 结构中心采样点 Z
     */
    void generated(World world, Set<BattleTowerGeneratedEvent.ChunkCoordinate> affectedChunks,
                   int centerX, int centerY, int centerZ);
}
