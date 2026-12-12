package io.github.ahia010.otd.platform.paper.inventory;

import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerTreasureCatalog;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerTheme;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * BattleTower 延迟宝箱收集与放置执行器。
 *
 * <p>每层执行时只收集容器位置和材质；所有楼层完成后再按收集顺序放置容器、
 * 填充战利品并派发回调。主题材质池来自 generator 模块，随机选择继续消费同一
 * Random。奖励层的潜影盒配置通过 BooleanSupplier 惰性读取，普通楼层不会触发
 * 该配置读取，保持旧版读取时点。</p>
 */
public final class PaperBattleTowerChestExecutor {

    private final BattleTowerLootPopulator lootPopulator;
    private final BattleTowerChestEventDispatcher eventDispatcher;

    /**
     * 创建由插件组合根提供战利品和事件桥接的执行器。
     *
     * @param lootPopulator 负责容器库存填充的服务
     * @param eventDispatcher 负责通知上层容器生成完成的服务
     */
    public PaperBattleTowerChestExecutor(BattleTowerLootPopulator lootPopulator,
                                         BattleTowerChestEventDispatcher eventDispatcher) {
        this.lootPopulator = Objects.requireNonNull(lootPopulator, "lootPopulator");
        this.eventDispatcher = Objects.requireNonNull(eventDispatcher, "eventDispatcher");
    }

    /**
     * 按旧版两格布局为当前楼层收集容器放置记录。
     *
     * @param floorPlan 当前楼层几何计划
     * @param theme 当前 Paper 主题
     * @param random 整座塔共享的随机数流
     * @param useShulkerBox 仅奖励层会调用的配置读取器
     * @param originX 塔中心 X
     * @param floorY 楼层基准 Y
     * @param originZ 塔中心 Z
     * @return 最多两个按历史顺序排列的待放置记录；禁用主题返回空列表
     */
    public List<Placement> collectFloor(BattleTowerFloorPlan floorPlan, PaperBattleTowerTheme theme,
                                        Random random, BooleanSupplier useShulkerBox,
                                        int originX, int floorY, int originZ) {
        Objects.requireNonNull(floorPlan, "floorPlan");
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(useShulkerBox, "useShulkerBox");
        if (!theme.enabled()) {
            return List.of();
        }

        boolean rewardFloor = floorPlan.floor().rewardChestFloor();
        boolean useShulker = rewardFloor ? useShulkerBox.getAsBoolean() : true;
        List<String> regularPool = BattleTowerTreasureCatalog.regularBlocks();
        List<String> rewardPool = BattleTowerTreasureCatalog.rewardBlocks();
        BattleTowerChestSelector.ChestPlan chestPlan = BattleTowerChestSelector.select(
                rewardFloor, useShulker, random, regularPool.size(), rewardPool.size());

        Material first = rewardFloor
                ? (chestPlan.useShulkerBox() ? Material.SHULKER_BOX : Material.CHEST)
                : Material.valueOf(regularPool.get(chestPlan.firstMaterialIndex()));
        Material second = Material.valueOf((rewardFloor ? rewardPool : regularPool)
                .get(chestPlan.secondMaterialIndex()));

        List<Placement> placements = new ArrayList<>(2);
        placements.add(new Placement(originX, floorY + 7, originZ + 3, first));
        placements.add(new Placement(originX - 1, floorY + 7, originZ + 3, second));
        return List.copyOf(placements);
    }

    /**
     * 在所有楼层执行完毕后依次放置容器。普通奖励方块只放置材质；
     * CHEST/SHULKER_BOX 则先填充库存，再同步通知上层事件桥接。
     */
    public void placeAll(World world, Random random, List<Placement> placements) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(placements, "placements");

        for (Placement placement : placements) {
            Block block = world.getBlockAt(placement.x(), placement.y(), placement.z());
            block.setType(placement.material(), true);
            if (placement.material() == Material.SHULKER_BOX || placement.material() == Material.CHEST) {
                lootPopulator.populate(world, block, random);
                eventDispatcher.chestPlaced(world,
                        new Location(world, placement.x(), placement.y(), placement.z()));
            }
        }
    }

    /** 表示一个待放置的 BattleTower 方块，不提前持有 Bukkit Location。 */
    public record Placement(int x, int y, int z, Material material) {
        public Placement {
            Objects.requireNonNull(material, "material");
        }
    }

    /** 容器放置、库存访问和事件回调均须在服务器主线程执行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower chest execution must run on the server main thread");
        }
    }
}
