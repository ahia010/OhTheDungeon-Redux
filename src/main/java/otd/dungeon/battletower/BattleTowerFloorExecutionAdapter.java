package otd.dungeon.battletower;

import java.util.List;
import java.util.Random;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;

/** Executes one planned Battle Tower floor in the legacy world-operation order. */
final class BattleTowerFloorExecutionAdapter {

    private BattleTowerFloorExecutionAdapter() {
    }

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
