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

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

import otd.api.event.ChestEvent;
import otd.config.EnumType.ChestType;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.world.DungeonType;
import io.github.ahia010.otd.generator.battletower.BattleTowerHeightPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout;
import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerGenerationPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerBlockPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector.ChestPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;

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

		List<Location> loc = new ArrayList<>();
		List<Material> mat = new ArrayList<>();

		for (BattleTowerGenerationPlan.Floor floorState : BattleTowerGenerationPlan.create(
				heightPlan, underground, towerChosen.ordinal())) {
			BattleTowerFloorPlan floorPlan = BattleTowerFloorPlan.create(floorState, underground);
			int builderHeight = floorPlan.floor().builderHeight();
			int floor = floorPlan.floor().floorAtStart();
			boolean topFloor = floorPlan.floor().topFloor();

			for (BattleTowerBlockPlan.Operation operation : floorPlan.shellOperations()) {
				applyBlockOperation(world, ix, builderHeight, kz, operation,
						towerWallBlockMaterial, towerFloorBlockData, towerChosen.getStairBlockMaterial(),
						floorPlan.floor().floorAtStart());
			}

			if (!floorPlan.reinforcementPositions().isEmpty()) {
				for (Offset offset : floorPlan.reinforcementPositions()) {
					world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z())
							.setType(towerWallBlockMaterial, false);
				}
			}
			BattleTowerSpawnerAdapter.place(world, random, ix, builderHeight, kz, towerChosen,
					floorPlan.floor().rewardSpawnerFloor());

			// chest pedestal
			for (Offset offset : floorPlan.chestPedestalPositions()) {
				world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z())
						.setBlockData(towerFloorBlockData, false);
			}

			if (towerChosen != TowerTypes.Null) {
				boolean best_chest = floorPlan.floor().rewardChestFloor();
				boolean box = true;
				if (best_chest && WorldConfig.wc.dict.containsKey(world.getName())) {
					SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
					if (swc.battletower.chest == ChestType.CHEST) {
						box = false;
					}
				}
				ChestPlan chestPlan = BattleTowerChestSelector.select(best_chest, box, random,
						TreasureList.treasure_block.length, TreasureList.top_treasure_block.length);
				Material material1 = best_chest
						? (chestPlan.useShulkerBox() ? Material.SHULKER_BOX : Material.CHEST)
						: TreasureList.treasure_block[chestPlan.firstMaterialIndex()];
				Material material2 = best_chest
						? TreasureList.top_treasure_block[chestPlan.secondMaterialIndex()]
						: TreasureList.treasure_block[chestPlan.secondMaterialIndex()];

				loc.add(new Location(world, ix, builderHeight + 7, kz + 3));
				loc.add(new Location(world, ix - 1, builderHeight + 7, kz + 3));
				mat.add(material1);
				mat.add(material2);
			}

			// move lights builder a bit higher, to support non-opaque lights such as lamps
			for (Offset offset : floorPlan.lightPositions()) {
				Block lightBlock = world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z());
				if (towerLightBlockMaterial == Material.TORCH) {
					lightBlock.setBlockData(BlockConst.TORCH, false);
				} else {
					lightBlock.setType(towerLightBlockMaterial, false);
				}
			}

			BattleTowerHoleAdapter.createHoles(world, random, ix, builderHeight, kz,
					towerFloorBlockData.getMaterial(), floorPlan.floor().holeAttemptLimit(), topFloor,
					towerChosen != TowerTypes.Null);
		}

		int len = loc.size();
		for (int i = 0; i < len; i++) {
			Location l = loc.get(i);
			Material m = mat.get(i);
			world.getBlockAt(l).setType(m, true);

			if (m == Material.SHULKER_BOX || m == Material.CHEST) {
				BattleTowerChestLootAdapter.populate(world, world.getBlockAt(l), random);
				ChestEvent event = new ChestEvent(DungeonType.BattleTower, "", l);
				Bukkit.getServer().getPluginManager().callEvent(event);
			}
		}
	}

	private static void applyBlockOperation(World world, int originX, int originY, int originZ,
			BattleTowerBlockPlan.Operation operation, Material wallMaterial, BlockData floorData,
			Material stairMaterial, int floor) {
		int x = originX + operation.x();
		int y = originY + operation.y();
		int z = originZ + operation.z();
		switch (operation.action()) {
			case WALL -> buildWallPiece(world, x, y, z, wallMaterial, floor, operation.y());
			case WALL_AND_FILL_TO_GROUND -> buildWallPiece(world, x, y, z, wallMaterial, floor, 4);
			case FLOOR -> buildFloorPiece(world, x, y, z, floorData);
			case CLEAR -> world.getBlockAt(x, y, z).setType(Material.AIR, false);
			case CLEAR_IF_NOT_CHEST -> {
				if (world.getBlockAt(x, y, z).getType() != Material.CHEST)
					world.getBlockAt(x, y, z).setType(Material.AIR, false);
			}
			case STAIR -> {
				Directional direction = (Directional) Bukkit.createBlockData(stairMaterial);
				direction.setFacing(BlockFace.EAST);
				world.getBlockAt(x, y, z).setBlockData(direction, false);
			}
		}
	}

	private static void buildFloorPiece(World world, int i, int j, int k, BlockData towerFloorBlockID) {
		world.getBlockAt(i, j, k).setBlockData(towerFloorBlockID, false);
	}

	private static void buildWallPiece(World world, int i, int j, int k, Material towerWallBlockID, int floor,
			int floorIterator) {
		world.getBlockAt(i, j, k).setType(towerWallBlockID, false);
		if (floor == 1 && floorIterator == 4) {
			fillTowerBaseToGround(world, i, j, k, towerWallBlockID);
		}
	}

	private static void fillTowerBaseToGround(World world, int i, int j, int k, Material blocktype) {
		int y = j - 1;
		while (y > 0 && !world.getBlockAt(i, y, k).getType().isSolid()) {
			world.getBlockAt(i, y, k).setType(blocktype, true);
			y--;
		}
	}
}
