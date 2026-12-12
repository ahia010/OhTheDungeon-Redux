package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import org.bukkit.World;

import java.util.Random;

/**
 * 自然地牢的 Paper 执行适配器契约。
 *
 * <p>该接口只接收已经通过权重、区块间距和生物群系排除检查的决策。实现负责执行
 * 对应地牢的世界修改；调用方必须将选择阶段使用的同一个 Random 实例传入，以延续
 * 旧版从权重抽取到具体地牢内部生成的随机数流。所有 Bukkit 世界操作必须在主线程。</p>
 */
public interface PaperNaturalDungeonGenerator {

    /** 返回与自然生成配置对应的稳定命名空间 ID。 */
    String id();

    /**
     * 执行已经选中的区块生成决策。
     *
     * @param world 目标世界
     * @param decision 已通过自然生成选择门槛的决策，ID 必须与本实现一致
     * @param random 选择阶段使用过的同一随机数实例
     */
    void generate(World world, DungeonSpawnDecision decision, Random random);
}
