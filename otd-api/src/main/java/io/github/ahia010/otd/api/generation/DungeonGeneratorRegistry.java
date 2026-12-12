package io.github.ahia010.otd.api.generation;

import java.util.List;
import java.util.Optional;

/**
 * 跨模块注册和查找地牢生成器的稳定公共契约。
 *
 * <p>注册表实现负责并发控制和生命周期管理。调用方只依赖此接口访问生成器，
 * 不应直接引用 generator 模块中的具体实现类，从而保持模块之间的依赖方向清晰。</p>
 */
public interface DungeonGeneratorRegistry {

    /** 注册生成器；相同 ID 的重复注册应由实现类明确拒绝。 */
    void register(DungeonGenerator generator);

    /** 按命名空间 ID 查找生成器，不存在时返回 Optional.empty()。 */
    Optional<DungeonGenerator> find(String id);

    /** 返回当前已注册生成器 ID 的快照，具体顺序由实现契约保证。 */
    List<String> ids();

    /** 返回当前注册表中的生成器数量。 */
    int size();
}
