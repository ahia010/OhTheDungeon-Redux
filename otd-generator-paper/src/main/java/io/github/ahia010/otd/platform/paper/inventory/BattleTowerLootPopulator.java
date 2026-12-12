package io.github.ahia010.otd.platform.paper.inventory;

import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Random;

/**
 * BattleTower 宝箱战利品填充契约。
 *
 * <p>实现由配置/战利品模块提供，负责把内置及世界自定义掉落规则写入已放置容器。
 * 执行器会在 Paper 主线程调用此接口，并传入整座塔共享的 Random。实现必须保持
 * 内置规则与自定义规则的历史消费顺序，不得将 Bukkit Inventory 操作转移到异步线程。</p>
 */
@FunctionalInterface
public interface BattleTowerLootPopulator {

    /**
     * 将当前世界适用的战利品写入目标箱子或潜影盒。
     *
     * @param world 容器所在世界
     * @param container 已放置且已加载状态的容器方块
     * @param random 本次地牢生成共享的随机数流
     */
    void populate(World world, Block container, Random random);
}
