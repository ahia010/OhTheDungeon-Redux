package io.github.ahia010.otd.platform.paper.spawner;

import org.bukkit.block.Block;

/**
 * BattleTower 刷怪笼标记服务的注入契约。
 *
 * <p>由插件组合根提供具体实现，以承接服务器现有的刷怪笼识别、拒绝概率、
 * 持久化标签和光照规则更新逻辑。调用发生在 Bukkit 主线程，且由执行器安排在
 * 刷怪笼放置后的下一个 tick；实现不得假定调用发生在放置当前 tick。</p>
 */
@FunctionalInterface
public interface BattleTowerSpawnerMarker {

    /**
     * 为已放置的刷怪笼写入 OTD 识别标记和相关持久化数据。
     *
     * @param spawner 已生成并保存的刷怪笼方块
     */
    void mark(Block spawner);
}
