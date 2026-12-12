package io.github.ahia010.otd.api.generation;

import java.util.Map;
import java.util.Objects;

/**
 * 不可变的平台无关地牢生成请求参数。
 *
 * <p>该对象只携带世界标识、种子和字符串参数，不持有 Bukkit/Paper 对象，
 * 因此规划逻辑可以脱离服务器线程执行并进行单元测试。参数映射在构造时复制，
 * 调用方后续修改原始 Map 不会影响本次请求。</p>
 */
public record DungeonGenerationContext(
        String worldKey,
        long seed,
        Map<String, String> parameters
) {
    public DungeonGenerationContext {
        if (worldKey == null || worldKey.isBlank()) {
            // 世界标识必须非空，避免不同世界的请求被错误归并。
            throw new IllegalArgumentException("worldKey must not be blank");
        }
        // 防御性复制并拒绝 null，确保上下文创建后保持不可变。
        parameters = Map.copyOf(Objects.requireNonNull(parameters, "parameters"));
    }
}
