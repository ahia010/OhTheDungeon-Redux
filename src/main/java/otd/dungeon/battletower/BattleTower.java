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
import org.bukkit.block.Chest;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.ShulkerBox;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import otd.Main;
import otd.api.event.ChestEvent;
import otd.config.EnumType.ChestType;
import otd.config.LootNode;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.dungeon.battletower.TreasureList.ItemStackNode;
import otd.lib.spawner.SpawnerDecryAPI;
import otd.world.DungeonType;
import io.github.ahia010.otd.generator.battletower.BattleTowerMob;
import io.github.ahia010.otd.generator.battletower.BattleTowerMobSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleCandidate;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerHeightPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout;
import io.github.ahia010.otd.generator.battletower.BattleTowerFloorPolicy;
import io.github.ahia010.otd.generator.battletower.BattleTowerChestSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerLootSelector;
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

		int floor = 1;
		boolean topFloor = false;
		int builderHeight = heightPlan.startingHeight();

		List<Location> loc = new ArrayList<>();
		List<Material> mat = new ArrayList<>();

		for (; heightPlan.hasNextFloor(builderHeight); builderHeight += heightPlan.floorStep()) // builderHeight jumps floors
		{
			if (heightPlan.isTopFloorAt(builderHeight)) {
				topFloor = true;
			}

			for (int floorIterator = 0; floorIterator < 7; floorIterator++) // build each floor height block till next
																			// floor
			{
				if (BattleTowerFloorPolicy.shouldSkipInitialFloorLayer(floor, floorIterator)) // initial floor
				{
					floorIterator = 4;
				}
				for (int xIterator = -7; xIterator < 7; xIterator++) // do each X
				{
					for (int zIterator = -7; zIterator < 7; zIterator++) // do each Z
					{
						int iCurrent = xIterator + ix;
						int jCurrent = floorIterator + builderHeight;
						int zCurrent = zIterator + kz;

						if (zIterator == -7) // last row, 14
						{
							if (xIterator > -5 && xIterator < 4) // rear outer wall
							{
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
							}
							continue;
						}
						if (zIterator == -6 || zIterator == -5) // rows 12 and 13
						{
							if (xIterator == -5 || xIterator == 4) // outer wall parts
							{
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
								continue;
							}
							if (zIterator == -6) // row 13 extra
							{
								if (xIterator == BattleTowerLayout.stairwellXOffset(floorIterator)) // stairwell!!
								{
									if (BattleTowerFloorPolicy.shouldBuildStaircase(underground, floor)) {
										Directional dir = (Directional) Bukkit
												.createBlockData(towerChosen.getStairBlockMaterial());
										dir.setFacing(BlockFace.EAST);
										world.getBlockAt(iCurrent, jCurrent, zCurrent).setBlockData(dir, false);
									}
									if (floorIterator == 5) {
										world.getBlockAt(iCurrent - 7, jCurrent, zCurrent)
												.setBlockData(towerFloorBlockData, false);
									}
									if (BattleTowerFloorPolicy.shouldBuildTopLedge(floorIterator, topFloor)) // top ledge part
									{
										buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial,
												floor, floorIterator);
									}
									continue;
								}
								if (xIterator < 4 && xIterator > -5) // tower insides
								{
									world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
								}
								continue;
							}
							if (zIterator != -5 || xIterator <= -5 || xIterator >= 5) // outside tower
							{
								continue;
							}
							if (floorIterator != 0 && floorIterator != 6 || xIterator != -4 && xIterator != 3) {
								if (floorIterator == 5 && (xIterator == 3 || xIterator == -4)) {
									buildFloorPiece(world, iCurrent, jCurrent, zCurrent, towerFloorBlockData);
								} else {
									buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
											floorIterator); // under stairwell
								}
							} else {
								world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
							}
							continue;
						}
						if (zIterator == -4 || zIterator == -3 || zIterator == 2 || zIterator == 3) // rows 11, 10, 5, 4
						{
							if (xIterator == -6 || xIterator == 5) // outer wall parts
							{
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
								continue;
							}
							if (xIterator <= -6 || xIterator >= 5) // outside tower
							{
								continue;
							}
							if (floorIterator == 5) {
								buildFloorPiece(world, iCurrent, jCurrent, zCurrent, towerFloorBlockData);
								continue;
							}
							if (world.getBlockAt(iCurrent, jCurrent, zCurrent).getType() != Material.CHEST) // tower
																											// inside
																											// space
							{
								world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
							}
							continue;
						}
						if (zIterator > -3 && zIterator < 2) // rows 10 to 5
						{
							if (xIterator == -7 || xIterator == 6) {
								if (floorIterator < 0 || floorIterator > 3
										|| ((xIterator != -7 && xIterator != 6) || underground)
										|| zIterator != -1 && zIterator != 0) // wall, short of window
								{
									buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
											floorIterator);
								} else {
									world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
								}
								continue;
							}
							if (xIterator <= -7 || xIterator >= 6) {
								continue;
							}
							if (floorIterator == 5) {
								buildFloorPiece(world, iCurrent, jCurrent, zCurrent, towerFloorBlockData);
							} else {
								world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
							}
							continue;
						}
						if (zIterator == 4) // row 3
						{
							if (xIterator == -5 || xIterator == 4) {
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
								continue;
							}
							if (xIterator <= -5 || xIterator >= 4) {
								continue;
							}
							if (floorIterator == 5) {
								buildFloorPiece(world, iCurrent, jCurrent, zCurrent, towerFloorBlockData);
							} else {
								world.getBlockAt(iCurrent, jCurrent, zCurrent).setType(Material.AIR, false);
							}
							continue;
						}
						if (zIterator == 5) // row 2
						{
							if (xIterator == -4 || xIterator == -3 || xIterator == 2 || xIterator == 3) {
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
								continue;
							}
							if (xIterator <= -3 || xIterator >= 2) {
								continue;
							}
							if (floorIterator == 5) {
								buildFloorPiece(world, iCurrent, jCurrent, zCurrent, towerFloorBlockData);
							} else {
								buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
										floorIterator);
							}
							continue;
						}
						if (zIterator != 6 || xIterator <= -3 || xIterator >= 2) {
							continue;
						}
						if (floorIterator < 0 || floorIterator > 3 || xIterator != -1 && xIterator != 0) {
							buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
									floorIterator);
						} else {
							buildWallPiece(world, iCurrent, jCurrent, zCurrent, towerWallBlockMaterial, floor,
									floorIterator);
						}
					}

				}
			}

			if (BattleTowerFloorPolicy.needsSecondFloorReinforcements(floor)) {
				for (Offset offset : BattleTowerLayout.secondFloorReinforcements()) {
					world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z())
							.setType(towerWallBlockMaterial, false);
				}
			}
			if (BattleTowerFloorPolicy.isRewardFloor(underground, floor, topFloor)) {
//				if (towerChosen != TowerTypes.Null) {
//					world.spawnEntity(new Location(world, ix + 0.5D, builderHeight + 6, kz + 0.5D),
//							EntityType.WITHER_SKELETON);
//					world.spawnEntity(new Location(world, ix + 0.5D, builderHeight + 6, kz + 0.5D),
//							EntityType.WITHER_SKELETON);
//					world.spawnEntity(new Location(world, ix + 0.5D, builderHeight + 6, kz + 0.5D),
//							EntityType.WITHER_SKELETON);
//				}
			} else {
				if (towerChosen != TowerTypes.Null) {
					Offset spawnerOne = BattleTowerLayout.spawnerPositions().get(0);
					Offset spawnerTwo = BattleTowerLayout.spawnerPositions().get(1);
					Block block1 = world.getBlockAt(ix + spawnerOne.x(), builderHeight + spawnerOne.y(), kz + spawnerOne.z());
					Block block2 = world.getBlockAt(ix + spawnerTwo.x(), builderHeight + spawnerTwo.y(), kz + spawnerTwo.z());
try {
						block1.setType(Material.SPAWNER, true);
						CreatureSpawner tileentitymobspawner = (CreatureSpawner) block1.getState();
						tileentitymobspawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
						tileentitymobspawner.update();
						Bukkit.getScheduler().runTaskLater(Main.instance, () -> SpawnerDecryAPI.setSpawnerDecry(block1, Main.instance, DungeonType.BattleTower, true), 1L);

						block2.setType(Material.SPAWNER, true);
						tileentitymobspawner = (CreatureSpawner) block2.getState();
						tileentitymobspawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
						tileentitymobspawner.update();
						Bukkit.getScheduler().runTaskLater(Main.instance, () -> SpawnerDecryAPI.setSpawnerDecry(block2, Main.instance, DungeonType.BattleTower, true), 1L);
					} catch (Exception ex) {
						block1.setType(Material.AIR, true);
						block2.setType(Material.AIR, true);
					}
				} else {
					world.getBlockAt(ix + 2, builderHeight + 6, kz + 2).setType(Material.AIR, false);
					world.getBlockAt(ix - 3, builderHeight + 6, kz + 2).setType(Material.AIR, false);
				}
			}
			// chest pedestal
			for (Offset offset : BattleTowerLayout.chestPedestalPositions()) {
				world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z())
						.setBlockData(towerFloorBlockData, false);
			}

			if (BattleTowerFloorPolicy.shouldAdvanceToSecondFloor(builderHeight, floor)) {
				floor = 2;
			}
			if (towerChosen != TowerTypes.Null) {
				boolean best_chest = BattleTowerFloorPolicy.isRewardFloor(underground, floor, topFloor);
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
			for (Offset offset : BattleTowerLayout.lightPositions()) {
				Block lightBlock = world.getBlockAt(ix + offset.x(), builderHeight + offset.y(), kz + offset.z());
				if (towerLightBlockMaterial == Material.TORCH) {
					lightBlock.setBlockData(BlockConst.TORCH, false);
				} else {
					lightBlock.setType(towerLightBlockMaterial, false);
				}
			}

			if (towerChosen != TowerTypes.Null) {
				int limit = BattleTowerFloorPolicy.holeAttemptLimit(floor, towerChosen.ordinal());
				for (int l3 = 0; l3 < limit && !topFloor; l3++) {
					BattleTowerHoleCandidate candidate = BattleTowerHoleSelector.nextCandidate(random);
					if (candidate == null) {
						continue;
					}
					int holeX = ix + candidate.offsetX();
					int holeY = builderHeight + 5;
					int holeZ = kz + candidate.offsetZ();
					if (world.getBlockAt(holeX, holeY, holeZ).getType() == towerFloorBlockData.getMaterial()
							&& world.getBlockAt(holeX, holeY + 1, holeZ).getType() != Material.SPAWNER) {
						world.getBlockAt(holeX, holeY, holeZ).setType(Material.AIR, false);
					}
				}
			}

			floor++;
		}

		int len = loc.size();
		for (int i = 0; i < len; i++) {
			Location l = loc.get(i);
			Material m = mat.get(i);
			world.getBlockAt(l).setType(m, true);

			if (m == Material.SHULKER_BOX || m == Material.CHEST) {
				Block block = world.getBlockAt(l);
				Inventory inv;
				if (m == Material.SHULKER_BOX) {
					ShulkerBox sb = (ShulkerBox) block.getState();
					inv = sb.getInventory();
				} else {
					Chest ch = (Chest) block.getState();
					inv = ch.getInventory();
				}
				String world_name = world.getName();
				boolean builtin = true;
				if (WorldConfig.wc.dict.containsKey(world_name)) {
					SimpleWorldConfig swc = WorldConfig.wc.dict.get(world_name);
					if (!swc.battletower.builtinLoot)
						builtin = false;
				}
				if (builtin) {
					List<BattleTowerLootSelector.LootRule> rules = new ArrayList<>();
					for (ItemStackNode node : TreasureList.TOP) {
						rules.add(new BattleTowerLootSelector.LootRule(node.chance, node.min, node.max));
					}
					for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(rules, random)) {
						ItemStack item = TreasureList.TOP[roll.ruleIndex()].is.clone();
						item.setAmount(roll.amount());
						inv.addItem(item);
					}
				}
				if (WorldConfig.wc.dict.containsKey(world_name)) {
					SimpleWorldConfig swc = WorldConfig.wc.dict.get(world_name);
					List<BattleTowerLootSelector.LootRule> rules = new ArrayList<>();
					for (LootNode node : swc.battletower.loots) {
						rules.add(new BattleTowerLootSelector.LootRule(node.chance, node.min, node.max));
					}
					for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(rules, random)) {
						ItemStack item = swc.battletower.loots.get(roll.ruleIndex()).getItem();
						item.setAmount(roll.amount());
						inv.addItem(item);
					}
				}

				ChestEvent event = new ChestEvent(DungeonType.BattleTower, "", l);
				Bukkit.getServer().getPluginManager().callEvent(event);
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

	private static EntityType toEntityType(BattleTowerMob mob) {
		return switch (mob) {
			case SKELETON -> EntityType.SKELETON;
			case ZOMBIE -> EntityType.ZOMBIE;
			case SPIDER -> EntityType.SPIDER;
			case CAVE_SPIDER -> EntityType.CAVE_SPIDER;
		};
	}
}
