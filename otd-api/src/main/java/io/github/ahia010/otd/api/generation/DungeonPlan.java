package io.github.ahia010.otd.api.generation;

import java.util.List;
import java.util.Objects;

/**
 * 规划阶段输出的不可变地牢计划，不会直接修改 Minecraft 世界。
 */
public record DungeonPlan(
        String generatorId,
        long seed,
        List<DungeonPiece> pieces
) {
    /** 校验生成器标识并复制结构片段列表，确保计划创建后不可变。 */
    public DungeonPlan {
        if (generatorId == null || generatorId.isBlank()) {
            throw new IllegalArgumentException("generatorId must not be blank");
        }
        pieces = List.copyOf(Objects.requireNonNull(pieces, "pieces"));
    }
}
