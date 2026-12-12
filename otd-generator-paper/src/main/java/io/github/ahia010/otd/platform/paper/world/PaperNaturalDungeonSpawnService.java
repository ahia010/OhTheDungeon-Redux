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
 * Paper 自然地牢选择与执行分发服务。
 *
 * <p>纯权重选择和确定性区块间距由 otd-generator 完成；本类只在候选通过这两层后读取
 * Bukkit 生物群系，并按被选生成器配置执行精确排除判断。已迁移的执行器通过注册表分发；
 * 尚未迁移的生成器会返回 UNHANDLED 和原始决策，交由调用方转发给兼容执行器，绝不静默丢弃。</p>
 *
 * <p>配置顺序、默认权重、Roguelike 三倍间距和生物群系读取时点沿用旧版 DungeonPopulator。
 * 选择与执行必须使用同一个 Random 实例，保持旧版从权重抽取到地牢内部生成的随机序列连续。</p>
 */
public final class PaperNaturalDungeonSpawnService {

    private static final String RESERVED_DUNGEON_WORLD = "otd_dungeon";

    private final PaperBattleTowerWorldSettings settings;
    private final PaperNaturalDungeonGeneratorRegistry generators;

    /**
     * 创建自然地牢选择与分发服务。
     *
     * @param settings 从同一 WorldConfig 快照构建的只读世界设置
     * @param generators 当前已迁移的 Paper 地牢执行器注册表
     */
    public PaperNaturalDungeonSpawnService(
            PaperBattleTowerWorldSettings settings,
            PaperNaturalDungeonGeneratorRegistry generators
    ) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.generators = Objects.requireNonNull(generators, "generators");
    }

    /**
     * 计算当前区块应由哪一种自然地牢生成器处理。
     *
     * <p>保持旧版过滤顺序：先检查保留世界与世界配置；然后执行启用项检查、加权选择及
     * 确定性间距；只有候选通过后才读取生物群系并检查被选生成器的排除表。自定义结构
     * 只有在注册表已存在自定义执行器时才进入候选列表。</p>
     *
     * @param world 当前世界
     * @param chunkX 当前区块 X
     * @param chunkZ 当前区块 Z
     * @param random 与原版 BlockPopulator 相同的区块随机数流
     * @return 通过全部选择门槛的生成器决策；未命中时为空
     */
    public Optional<DungeonSpawnDecision> select(
            World world,
            int chunkX,
            int chunkZ,
            Random random
    ) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");

        String worldName = world.getName();
        if (RESERVED_DUNGEON_WORLD.equals(worldName) || !settings.hasWorld(worldName)) {
            return Optional.empty();
        }

        boolean customHandlerAvailable = generators.contains(NaturalDungeonGeneratorCatalog.CUSTOM);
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
     * 返回当前世界无法由已注册 Paper 执行器处理的已启用生成器 ID。
     *
     * <p>自然区块入口使用该列表作安全门禁：只要世界配置启用了尚未迁移的地牢，
     * 就暂缓整个世界的新自然生成流程，避免加权选择落到未实现执行器后丢失生成机会。
     * 自定义地牢还需逐世界 custom_dungeons 列表非空才会进入旧版候选，因此单独检查。</p>
     *
     * @param worldName 当前世界名称
     * @return 按旧版权重顺序排列的未迁移生成器 ID；保留世界或无世界配置返回空列表
     */
    public List<String> unsupportedGenerators(String worldName) {
        if (RESERVED_DUNGEON_WORLD.equals(worldName) || !settings.hasWorld(worldName)) {
            return List.of();
        }
        List<String> unsupported = settings.naturalSpawnSettings(worldName, false).stream()
                .filter(setting -> setting.enabled())
                .map(setting -> setting.generatorId())
                .filter(id -> !generators.contains(id))
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));

        if (settings.hasCustomDungeonEntries(worldName)
                && !generators.contains(NaturalDungeonGeneratorCatalog.CUSTOM)) {
            unsupported.add(NaturalDungeonGeneratorCatalog.CUSTOM);
        }
        return List.copyOf(unsupported);
    }

    /**
     * 在一个入口内完成选择和执行分发。
     *
     * <p>未命中的区块返回 NO_CANDIDATE；已选生成器未注册执行器时返回 UNHANDLED，
     * 并携带完整决策供旧版兼容路径接手；成功调用已注册执行器后返回 EXECUTED。
     * 执行器异常会原样向上传播，不伪装成成功或自动重试，以免重复修改世界。</p>
     *
     * @param world 当前世界
     * @param chunkX 当前区块 X
     * @param chunkZ 当前区块 Z
     * @param random 选择与实际生成全程共享的随机数流
     * @return 明确的分发状态；UNHANDLED 必须交给兼容执行器处理
     */
    public DispatchResult dispatch(World world, int chunkX, int chunkZ, Random random) {
        requireMainThread();
        Optional<DungeonSpawnDecision> planned = select(world, chunkX, chunkZ, random);
        if (planned.isEmpty()) {
            return new DispatchResult(DispatchStatus.NO_CANDIDATE, null);
        }

        DungeonSpawnDecision decision = planned.get();
        Optional<PaperNaturalDungeonGenerator> generator = generators.find(decision.generatorId());
        if (generator.isEmpty()) {
            return new DispatchResult(DispatchStatus.UNHANDLED, decision);
        }

        generator.get().generate(world, decision, random);
        return new DispatchResult(DispatchStatus.EXECUTED, decision);
    }

    /** 自然生成分发结果；只有 NO_CANDIDATE 可以不携带决策。 */
    public record DispatchResult(DispatchStatus status, DungeonSpawnDecision decision) {
        public DispatchResult {
            Objects.requireNonNull(status, "status");
            if ((status == DispatchStatus.NO_CANDIDATE) != (decision == null)) {
                throw new IllegalArgumentException("Dispatch decision does not match status");
            }
        }
    }

    /** 表示区块无候选、需要兼容执行器接手，或已由新平台执行器完成。 */
    public enum DispatchStatus {
        NO_CANDIDATE,
        UNHANDLED,
        EXECUTED
    }

    /** Bukkit 世界与生物群系读取入口必须在服务器主线程运行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Natural dungeon selection must run on the server main thread");
        }
    }
}
