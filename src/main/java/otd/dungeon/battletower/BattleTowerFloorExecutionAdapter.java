package otd.dungeon.battletower;

import java.util.List;
import java.util.Random;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;

/**
 * 将单层纯几何计划应用到旧版 Bukkit 世界，保留历史世界操作顺序。
 * <p>依次执行外壳、加固结构、刷怪笼、宝箱基座、灯光和洞口操作。宝箱实际放置统一推迟到
 * 所有楼层执行完毕后，避免改变原生成顺序和事件时机。</p>
 */
final class BattleTowerFloorExecutionAdapter {

    private BattleTowerFloorExecutionAdapter() {
    }

    /**
     * 执行一个楼层的全部世界操作；调用方须在服务器主线程调用。
     * @param world 目标世界
     * @param random 整座塔共享的随机数流
     * @param originX 塔中心 X 坐标
     * @param originZ 塔中心 Z 坐标
     * @param theme 已解析的主题材质和开关配置
     * @param floorPlan 当前楼层的不可变几何计划
     * @param chestPlacements 跨楼层累积、最后统一放置的宝箱列表
     */
    static void execute(World world, Random random, int originX, int originZ,
                        BattleTowerThemeAdapter.ResolvedTheme theme, BattleTowerFloorPlan floorPlan,
                        List<BattleTowerChestPlacementAdapter.Placement> chestPlacements) {
        Material wallMaterial = theme.wallMaterial();
        Material lightMaterial = theme.lightMaterial();
        int floorY = floorPlan.floor().builderHeight();
        boolean topFloor = floorPlan.floor().topFloor();

        for (var operation : floorPlan.shellOperations()) {
            BattleTowerShellAdapter.apply(world, originX, floorY, originZ, operation,
                    wallMaterial, theme.floorData(), theme.stairMaterial(),
                    floorPlan.floor().floorAtStart());
        }

        BattleTowerFloorDecorationAdapter.placeReinforcements(world, originX, floorY, originZ,
                floorPlan.reinforcementPositions(), wallMaterial);
        BattleTowerSpawnerAdapter.place(world, random, originX, floorY, originZ, theme.enabled(),
                floorPlan.floor().rewardSpawnerFloor());

        BattleTowerFloorDecorationAdapter.placeChestPedestals(world, originX, floorY, originZ,
                floorPlan.chestPedestalPositions(), theme.floorData());

        if (theme.enabled()) {
            boolean rewardChestFloor = floorPlan.floor().rewardChestFloor();
            boolean useShulkerBox = rewardChestFloor
                    ? BattleTowerWorldConfigAdapter.useShulkerBox(world)
                    : true;
            BattleTowerChestSelector.ChestPlan chestPlan = BattleTowerChestSelector.select(
                    rewardChestFloor, useShulkerBox, random, TreasureList.treasure_block.length,
                    TreasureList.top_treasure_block.length);
            Material firstMaterial = rewardChestFloor
                    ? (chestPlan.useShulkerBox() ? Material.SHULKER_BOX : Material.CHEST)
                    : TreasureList.treasure_block[chestPlan.firstMaterialIndex()];
            Material secondMaterial = rewardChestFloor
                    ? TreasureList.top_treasure_block[chestPlan.secondMaterialIndex()]
                    : TreasureList.treasure_block[chestPlan.secondMaterialIndex()];

            chestPlacements.add(new BattleTowerChestPlacementAdapter.Placement(
                    new Location(world, originX, floorY + 7, originZ + 3), firstMaterial));
            chestPlacements.add(new BattleTowerChestPlacementAdapter.Placement(
                    new Location(world, originX - 1, floorY + 7, originZ + 3), secondMaterial));
        }

        BattleTowerFloorDecorationAdapter.placeLights(world, originX, floorY, originZ,
                floorPlan.lightPositions(), lightMaterial);
        BattleTowerHoleAdapter.createHoles(world, random, originX, floorY, originZ,
                theme.floorData().getMaterial(), floorPlan.floor().holeAttemptLimit(), topFloor,
                theme.enabled());
    }
}
