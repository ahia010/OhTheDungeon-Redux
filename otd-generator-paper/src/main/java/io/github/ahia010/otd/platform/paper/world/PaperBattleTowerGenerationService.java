package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerGenerationInput;
import io.github.ahia010.otd.generator.battletower.BattleTowerPlannedGeneration;
import io.github.ahia010.otd.generator.battletower.BattleTowerPlanner;
import io.github.ahia010.otd.generator.battletower.BattleTowerSpawnLocation;
import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import io.github.ahia010.otd.platform.paper.event.BattleTowerGeneratedEvent;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * BattleTower 单区块生成调用入口，连接 Paper 采样、纯规划和整塔执行。
 *
 * <p>调用方应先通过自然地牢权重/间距调度器选中当前区块，再调用本服务；本服务不
 * 自行决定是否应在该区块生成，也不注册 ChunkPopulateEvent，以免绕过现有生成权重。
 * 本方法在主线程先采样结构中心和世界下界，再把生物群系读取作为惰性供应器传给规划器，
 * 仅在非稀有主题路径读取。规划后将同一个 Random 实例交给整塔执行服务。结构完成后
 * 延迟一个 tick 派发生成事件。</p>
 */
public final class PaperBattleTowerGenerationService {

    private final Plugin plugin;
    private final PaperBattleTowerWorldSettings settings;
    private final PaperBattleTowerInputSampler inputSampler;
    private final PaperBattleTowerExecutionService executionService;

    public PaperBattleTowerGenerationService(
            Plugin plugin,
            PaperBattleTowerWorldSettings settings,
            PaperBattleTowerInputSampler inputSampler,
            PaperBattleTowerExecutionService executionService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.inputSampler = Objects.requireNonNull(inputSampler, "inputSampler");
        this.executionService = Objects.requireNonNull(executionService, "executionService");
    }

    /**
     * 在已由上层调度器选中的区块中心生成一座 BattleTower。
     *
     * @param world 目标 Bukkit 世界
     * @param chunkX 已选中区块 X 坐标
     * @param chunkZ 已选中区块 Z 坐标
     * @param random 上层区块生成器提供的随机数流，规划和执行全程共享
     * @return 规划结果及执行摘要
     * @throws IllegalStateException 非主线程调用时抛出
     */
    public GenerationResult generate(World world, int chunkX, int chunkZ, Random random) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");

        // 保留旧版 BattleTowerSpawnLocation 的偏移值（区块起点 + 7）。
        BattleTowerSpawnLocation location = BattleTowerSpawnLocation.fromChunk(chunkX, chunkZ);
        String worldName = world.getName();
        BattleTowerGenerationInput input = inputSampler.sample(
                world,
                location.x(),
                location.z(),
                settings.worldBottom(worldName),
                Set.of()
        );

        // 生物群系在主题选择器需要时才读取，保留稀有 Netherrack 路径的惰性采样。
        BattleTowerPlannedGeneration planned = BattleTowerPlanner.plan(
                input,
                random,
                () -> PaperBattleTowerBiomeAdapter.tagsAt(world, location.x(), location.z())
        );

        PaperBattleTowerExecutionService.Result execution = executionService.execute(
                world,
                planned,
                random,
                () -> settings.useShulkerBox(worldName)
        );

        Set<BattleTowerGeneratedEvent.ChunkCoordinate> affected = new LinkedHashSet<>();
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                affected.add(new BattleTowerGeneratedEvent.ChunkCoordinate(x, z));
            }
        }

        // 与旧版一致：生成事件在所有结构放置和同 tick 延迟标记任务提交后推迟一个 tick。
        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                plugin.getServer().getPluginManager().callEvent(new BattleTowerGeneratedEvent(
                        world, affected, location.x(), input.surfaceY(), location.z()
                )), 1L);

        plugin.getLogger().info("[BattleTower @ " + worldName + "] x="
                + location.x() + ", z=" + location.z());
        return new GenerationResult(planned, execution);
    }

    /** 单次生成的领域规划结果与 Paper 执行摘要。 */
    public record GenerationResult(
            BattleTowerPlannedGeneration planned,
            PaperBattleTowerExecutionService.Result execution
    ) {
        public GenerationResult {
            Objects.requireNonNull(planned, "planned");
            Objects.requireNonNull(execution, "execution");
        }
    }

    /** 所有 Bukkit 世界读取、修改和事件调度入口均要求服务器主线程。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower generation entry must run on the server main thread");
        }
    }
}
