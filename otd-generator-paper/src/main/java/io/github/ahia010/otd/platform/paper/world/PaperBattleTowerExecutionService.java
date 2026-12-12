package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerPlannedGeneration;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerBlockExecutor;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerHoleExecutor;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerTheme;
import io.github.ahia010.otd.platform.paper.inventory.PaperBattleTowerChestExecutor;
import io.github.ahia010.otd.platform.paper.spawner.PaperBattleTowerSpawnerExecutor;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * BattleTower 整塔 Paper 执行服务。
 *
 * <p>该服务把纯 Java 规划结果完整应用到目标世界，并严格保留旧版楼层操作顺序：
 * 外壳、加固、刷怪笼、宝箱基座、延迟宝箱收集、灯光、洞口；所有楼层结束后再统一
 * 放置宝箱、填充库存并派发容器回调。规划阶段与执行阶段必须使用同一个 Random 实例，
 * 以保证主题/地下判定之后的怪物、宝箱和洞口随机序列连续。</p>
 *
 * <p>世界操作仅允许在 Paper 主线程调用。本类不负责地形采样、生成事件、世界级配置
 * 加载或服务端专属刷怪笼标签实现；这些能力由调用方和构造参数注入。</p>
 */
public final class PaperBattleTowerExecutionService {

    private final PaperBattleTowerBlockExecutor blockExecutor;
    private final PaperBattleTowerHoleExecutor holeExecutor;
    private final PaperBattleTowerSpawnerExecutor spawnerExecutor;
    private final PaperBattleTowerChestExecutor chestExecutor;

    /**
     * 创建整塔执行服务。注入的各执行器必须与本服务共享插件生命周期。
     *
     * @param blockExecutor 外壳、固定装饰与灯光执行器
     * @param holeExecutor 洞口检查与挖掘执行器
     * @param spawnerExecutor 刷怪笼放置与延迟标记执行器
     * @param chestExecutor 延迟宝箱收集、放置、库存和事件执行器
     */
    public PaperBattleTowerExecutionService(
            PaperBattleTowerBlockExecutor blockExecutor,
            PaperBattleTowerHoleExecutor holeExecutor,
            PaperBattleTowerSpawnerExecutor spawnerExecutor,
            PaperBattleTowerChestExecutor chestExecutor
    ) {
        this.blockExecutor = Objects.requireNonNull(blockExecutor, "blockExecutor");
        this.holeExecutor = Objects.requireNonNull(holeExecutor, "holeExecutor");
        this.spawnerExecutor = Objects.requireNonNull(spawnerExecutor, "spawnerExecutor");
        this.chestExecutor = Objects.requireNonNull(chestExecutor, "chestExecutor");
    }

    /**
     * 将单次 BattleTower 规划结果完整应用到指定世界。
     *
     * @param world 规划输入对应的 Bukkit 世界
     * @param planned 由 generator 模块创建的不可变整塔规划结果
     * @param random 规划阶段使用过的同一个随机数流实例
     * @param useShulkerBox 奖励层潜影盒配置读取器，仅奖励层执行时才会调用
     * @return 本次执行的主题、模式、楼层数和延迟宝箱数
     * @throws IllegalStateException 非主线程执行，或规划世界与目标世界不一致时抛出
     */
    public Result execute(World world, BattleTowerPlannedGeneration planned,
                          Random random, BooleanSupplier useShulkerBox) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(planned, "planned");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(useShulkerBox, "useShulkerBox");

        if (!world.getName().equals(planned.worldKey())) {
            throw new IllegalStateException("BattleTower plan belongs to world "
                    + planned.worldKey() + " but target world is " + world.getName());
        }

        PaperBattleTowerTheme theme = PaperBattleTowerTheme.resolve(planned.dungeonPlan().theme());
        List<PaperBattleTowerChestExecutor.Placement> chestPlacements = new ArrayList<>();
        int originX = planned.originX();
        int originZ = planned.originZ();

        for (BattleTowerFloorPlan floorPlan : planned.dungeonPlan().floors()) {
            var floor = floorPlan.floor();
            int floorY = floor.builderHeight();

            // 每层操作顺序与旧版 BattleTowerFloorExecutionAdapter 一致，不可重排。
            blockExecutor.applyShell(world, originX, floorY, originZ,
                    floorPlan.shellOperations(), theme.wallMaterial(), theme.floorData(),
                    theme.stairMaterial(), floor.floorAtStart());

            blockExecutor.placeReinforcements(world, originX, floorY, originZ,
                    floorPlan.reinforcementPositions(), theme.wallMaterial());

            spawnerExecutor.place(world, random, originX, floorY, originZ,
                    theme.enabled(), floor.rewardSpawnerFloor());

            blockExecutor.placeChestPedestals(world, originX, floorY, originZ,
                    floorPlan.chestPedestalPositions(), theme.floorData());

            chestPlacements.addAll(chestExecutor.collectFloor(
                    floorPlan, theme, random, useShulkerBox, originX, floorY, originZ));

            blockExecutor.placeLights(world, originX, floorY, originZ,
                    floorPlan.lightPositions(), theme.lightMaterial());

            holeExecutor.createHoles(world, random, originX, floorY, originZ,
                    theme.floorData().getMaterial(), floor.holeAttemptLimit(),
                    floor.topFloor(), theme.enabled());
        }

        // 宝箱放置刻意延迟到所有楼层完成后，保留旧版方块覆盖与事件时点。
        chestExecutor.placeAll(world, random, chestPlacements);
        return new Result(theme.type(), planned.dungeonPlan().underground(),
                planned.dungeonPlan().floors().size(), chestPlacements.size());
    }

    /** 当前整塔执行摘要；宝箱数量是待放置记录数，包含普通奖励方块。 */
    public record Result(
            io.github.ahia010.otd.generator.battletower.BattleTowerType theme,
            boolean underground,
            int floorCount,
            int chestPlacementCount
    ) {
    }

    /** 所有 Bukkit 世界访问、方块修改和容器操作必须在服务器主线程进行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower generation must run on the server main thread");
        }
    }
}
