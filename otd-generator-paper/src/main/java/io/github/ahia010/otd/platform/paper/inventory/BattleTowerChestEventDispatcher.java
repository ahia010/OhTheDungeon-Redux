package io.github.ahia010.otd.platform.paper.inventory;

import org.bukkit.Location;
import org.bukkit.World;

/**
 * BattleTower 宝箱放置事件的注入契约。
 *
 * <p>Paper 执行器在容器放置并完成战利品填充后立即调用此接口。由插件组合根负责
 * 将回调桥接到现有公开事件或新事件总线，避免平台模块反向依赖旧版事件包。</p>
 */
@FunctionalInterface
public interface BattleTowerChestEventDispatcher {

    /**
     * 通知上层某个 BattleTower 容器已完成战利品填充。
     *
     * @param world 容器所在世界
     * @param location 容器方块坐标
     */
    void chestPlaced(World world, Location location);
}
