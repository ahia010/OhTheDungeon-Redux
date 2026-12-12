package io.github.ahia010.otd.api.generation;

/**
 * OTD 内置生成器和第三方地牢规划器的扩展接口。
 *
 * <p>实现类只负责计算生成计划，不得读取或修改 Bukkit/Paper 世界、区块、方块或实体。
 * 世界采样和实际放置必须由平台适配层完成，以保持规划逻辑可测试、可复用。</p>
 */
public interface DungeonGenerator {

    /** 返回稳定的命名空间标识，例如 {@code otd:classic}；注册表以此作为唯一键。 */
    String id();

    /** 根据请求上下文生成计划；相同输入应得到相同结果，不执行世界修改。 */
    DungeonPlan generate(DungeonGenerationContext context);
}
