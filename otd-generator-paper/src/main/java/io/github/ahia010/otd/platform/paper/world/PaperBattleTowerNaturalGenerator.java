package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import org.bukkit.World;

import java.util.Objects;
import java.util.Random;

/**
 * 将自然地牢分发契约适配到 BattleTower 完整生成服务。
 *
 * <p>只接受 otd:battle_tower 决策，并把自然生成选择阶段的 Random 原样传递给
 * BattleTower 规划与执行链；不创建新随机源、不重新抽取权重，也不重复检查区块间距。</p>
 */
public final class PaperBattleTowerNaturalGenerator implements PaperNaturalDungeonGenerator {

    private final PaperBattleTowerGenerationService generationService;

    /**
     * 绑定已经完成依赖注入的 BattleTower 生成服务。
     *
     * @param generationService BattleTower 采样、规划及执行入口
     */
    public PaperBattleTowerNaturalGenerator(PaperBattleTowerGenerationService generationService) {
        this.generationService = Objects.requireNonNull(generationService, "generationService");
    }

    @Override
    public String id() {
        return NaturalDungeonGeneratorCatalog.BATTLE_TOWER;
    }

    @Override
    public void generate(World world, DungeonSpawnDecision decision, Random random) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(random, "random");
        if (!id().equals(decision.generatorId())) {
            throw new IllegalArgumentException("BattleTower adapter cannot execute generator: "
                    + decision.generatorId());
        }
        generationService.generate(world, decision.chunkX(), decision.chunkZ(), random);
    }
}
