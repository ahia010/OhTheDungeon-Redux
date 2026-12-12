package io.github.ahia010.otd.platform.paper.world;

import java.util.List;
import java.util.Optional;

/**
 * Paper 自然地牢执行适配器注册表契约。
 *
 * <p>注册表只管理 Paper 执行实现，不承担自然生成权重或区块间距判断。
 * 未注册的生成器决策必须由分发层明确返回给调用方，以便兼容旧执行器接手，
 * 不允许静默丢弃候选。</p>
 */
public interface PaperNaturalDungeonGeneratorRegistry {

    /** 注册一个 Paper 地牢执行器；重复 ID 必须明确拒绝。 */
    void register(PaperNaturalDungeonGenerator generator);

    /** 按稳定 ID 查找执行器。 */
    Optional<PaperNaturalDungeonGenerator> find(String id);

    /** 返回已注册执行器 ID 的字典序快照。 */
    List<String> ids();

    /** 判断指定生成器 ID 是否已有新平台执行器。 */
    boolean contains(String id);

    /** 返回当前注册的执行器数量。 */
    int size();

    /** 清空注册表，供插件生命周期结束时释放实现引用。 */
    void clear();
}
