/* 
 * Copyright (C) 2021 shadow
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package otd.dungeon.battletower;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

import otd.config.EnumType.ChestType;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import io.github.ahia010.otd.generator.battletower.BattleTowerHeightPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerGenerationPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;

public class BattleTower {
	public static void generate(World world, Random random, int ix, int jy, int kz, int towerchoice,
			boolean underground) {
		TowerTypes towerChosen = TowerTypes.values()[towerchoice];

		Material towerWallBlockMaterial = towerChosen.getWallBlockMaterial();
		Material towerLightBlockMaterial = towerChosen.getLightBlockMaterial();
		BlockData towerFloorBlockData = towerChosen.getFloorBlockData();

		int bottom = 5;
		if (WorldConfig.wc.dict.containsKey(world.getName())) {
			SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
//			top = swc.worldParameter.sealevel;
			bottom = swc.worldParameter.bottom;
		}

		BattleTowerHeightPlan heightPlan = BattleTowerHeightPlan.create(jy, bottom, underground);

		List<BattleTowerChestPlacementAdapter.Placement> chestPlacements = new ArrayList<>();

		for (BattleTowerGenerationPlan.Floor floorState : BattleTowerGenerationPlan.create(
				heightPlan, underground, towerChosen.ordinal())) {
			BattleTowerFloorPlan floorPlan = BattleTowerFloorPlan.create(floorState, underground);
			int builderHeight = floorPlan.floor().builderHeight();
			boolean topFloor = floorPlan.floor().topFloor();

			for (var operation : floorPlan.shellOperations()) {
				BattleTowerShellAdapter.apply(world, ix, builderHeight, kz, operation,
						towerWallBlockMaterial, towerFloorBlockData, towerChosen.getStairBlockMaterial(),
						floorPlan.floor().floorAtStart());
			}

			BattleTowerFloorDecorationAdapter.placeReinforcements(world, ix, builderHeight, kz,
					floorPlan.reinforcementPositions(), towerWallBlockMaterial);
			BattleTowerSpawnerAdapter.place(world, random, ix, builderHeight, kz, towerChosen,
					floorPlan.floor().rewardSpawnerFloor());

			// Chest pedestals remain before chest selection and deferred placement.
			BattleTowerFloorDecorationAdapter.placeChestPedestals(world, ix, builderHeight, kz,
					floorPlan.chestPedestalPositions(), towerFloorBlockData);

			if (towerChosen != TowerTypes.Null) {
				boolean best_chest = floorPlan.floor().rewardChestFloor();
				boolean box = true;
				if (best_chest && WorldConfig.wc.dict.containsKey(world.getName())) {
					SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
					if (swc.battletower.chest == ChestType.CHEST) {
						box = false;
					}
				}
				var chestPlan = io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector.select(
						best_chest, box, random, TreasureList.treasure_block.length,
						TreasureList.top_treasure_block.length);
				Material material1 = best_chest
						? (chestPlan.useShulkerBox() ? Material.SHULKER_BOX : Material.CHEST)
						: TreasureList.treasure_block[chestPlan.firstMaterialIndex()];
				Material material2 = best_chest
						? TreasureList.top_treasure_block[chestPlan.secondMaterialIndex()]
						: TreasureList.treasure_block[chestPlan.secondMaterialIndex()];

				chestPlacements.add(new BattleTowerChestPlacementAdapter.Placement(
						new Location(world, ix, builderHeight + 7, kz + 3), material1));
				chestPlacements.add(new BattleTowerChestPlacementAdapter.Placement(
						new Location(world, ix - 1, builderHeight + 7, kz + 3), material2));
			}

			// Move lights after chest selection and before hole attempts, as in the legacy builder.
			BattleTowerFloorDecorationAdapter.placeLights(world, ix, builderHeight, kz,
					floorPlan.lightPositions(), towerLightBlockMaterial);

			BattleTowerHoleAdapter.createHoles(world, random, ix, builderHeight, kz,
					towerFloorBlockData.getMaterial(), floorPlan.floor().holeAttemptLimit(), topFloor,
					towerChosen != TowerTypes.Null);
		}

		BattleTowerChestPlacementAdapter.placeAll(world, random, chestPlacements);
	}

}
