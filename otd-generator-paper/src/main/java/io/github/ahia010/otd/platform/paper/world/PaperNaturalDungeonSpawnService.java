package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnOption;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonBiomePolicy;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnLocation;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnPlanner;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Paper 自然地牢权重、区块间距与生物群系排除决策服务。
 *
 * <p>纯权重选择和确定性间距由 otd-generator 完成；本服务仅在候选通过这两层后读取
 * Bukkit 生物群系，并按被选生成器的配置执行精确排除判断。配置项、生成器顺序、
 * 权重默认值和 Roguelike 的三倍间距沿用旧版 DungeonPopulator。服务不会注册
 * ChunkPopulateEvent，也不会在这里生成非 BattleTower 地牢。</p>
 *
 * <p>若返回的 ID 是 BattleTower，调用方必须把同一个 Random 实例传给
 * {@link #generateBattleTower(World, DungeonSpawnDecision, Random)}，以保持旧版
 * 从自然权重选择到塔内生成的随机数流连续性。其他生成器由各自垂直迁移后的执行服务处理。</p>
 */
public final class PaperNaturalDungeonSpawnService {

    private static final String RESERVED_DUNGEON_WORLD = "otd_dungeon";

    private final PaperBattleTowerWorldSettings settings;
    private final PaperBattleTowerGenerationService battleTowerGeneration;

    /**
     * 创建自然地牢决策服务。
     *
     * @param settings 从同一 WorldConfig 快照构建的只读世界设置
     * @param battleTowerGeneration 已完整组装的 BattleTower Paper 生成服务
     */
    public PaperNaturalDungeonSpawnService(
            PaperBattleTowerWorldSettings settings,
            PaperBattleTowerGenerationService battleTowerGeneration
    ) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.battleTowerGeneration = Objects.requireNonNull(battleTowerGeneration, "battleTowerGeneration");
    }

    /**
     * 计算当前区块是否应由哪一种自然地牢生成器处理。
     *
     * <p>保持旧版过滤顺序：先检查插件世界、保留世界和世界配置；然后执行启用项检查、
     * 加权选择及确定性间距；只有候选通过后才读取生物群系并检查被选生成器的排除表。
     * 此方法不修改世界，也不消费除权重选择以外的额外随机数；间距随机源由领域层派生。</p>
     *
     * @param world 当前世界
     * @param chunkX 当前区块 X
     * @param chunkZ 当前区块 Z
     * @param random 与原版 BlockPopulator 相同的区块随机数流
     * @param customHandlerAvailable 自定义结构执行器是否已装配；当前插件应传 false
     * @return 通过全部选择门槛的生成器决策；未命中时为空
     */
    public Optional<DungeonSpawnDecision> select(
            World world,
            int chunkX,
            int chunkZ,
            Random random,
            boolean customHandlerAvailable
    ) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");

        String worldName = world.getName();
        if (RESERVED_DUNGEON_WORLD.equals(worldName) || !settings.hasWorld(worldName)) {
            return Optional.empty();
        }

        List<DungeonSpawnOption> options = settings.naturalSpawnOptions(worldName, customHandlerAvailable);
        if (options.isEmpty()) {
            return Optional.empty();
        }

        return NaturalDungeonSpawnPlanner.plan(
                random,
                world.getSeed(),
                worldName,
                chunkX,
                chunkZ,
                settings.naturalSpawnDistance(worldName),
                options,
                decision -> {
                    NaturalDungeonSpawnLocation sample = NaturalDungeonSpawnLocation.fromChunk(chunkX, chunkZ);
                    String biomeIdentifier = PaperBattleTowerBiomeAdapter.identifierAt(
                            world, sample.blockX(), sample.blockZ());
                    return !NaturalDungeonBiomePolicy.isExcluded(
                            settings.biomeExclusions(worldName, decision.generatorId()),
                            biomeIdentifier
                    );
                }
        );
    }

    /**
     * 执行已选中的 BattleTower 决策。
     *
     * <p>只接受 otd:battle_tower；其他生成器 ID 返回空值，由相应迁移后的执行模块负责。
     * 调用方必须传入 select() 使用过的同一个 Random 实例。</p>
     *
     * @param world select() 使用的目标世界
     * @param decision 已通过权重、间距和生物群系过滤的决策
     * @param random 与 select() 共用的区块随机数流
     * @return BattleTower 执行结果；决策属于其他生成器时为空
     */
    public Optional<PaperBattleTowerGenerationService.GenerationResult> generateBattleTower(
            World world,
            DungeonSpawnDecision decision,
            Random random
    ) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(random, "random");
        if (!NaturalDungeonGeneratorCatalog.BATTLE_TOWER.equals(decision.generatorId())) {
            return Optional.empty();
        }
        return Optional.of(battleTowerGeneration.generate(
                world, decision.chunkX(), decision.chunkZ(), random));
    }

    /** Bukkit 世界与生物群系读取入口必须在服务器主线程运行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Natural dungeon selection must run on the server main thread");
        }
    }
}
