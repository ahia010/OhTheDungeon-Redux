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
package otd.dungeon.maze.util;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.World;

import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import otd.api.event.ChestEvent;
import otd.config.LootNode;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.world.DungeonType;

/**
 * 宝箱工具类 —— 填充/清空/查询 Chest。
 * addCustomLoots() 从 SimpleWorldConfig.smoofydungeon.loots 和 DungeonContentRegistry
 * 读取 dungeons/maze.yml 的 chests 配置填充自定义战利品。
 */
public class ChestUtils {

	/**
	 * Get the chest state instance from a block
	 *
	 * @param b Block to get the chest state instance from (Block must be a chest)
	 *
	 * @return Chest state instance, or null if failed
	 */
	public static Chest getChest(Block b) {
		// Make sure the block isn't null
		if (b == null)
			return null;

		// Cast the block to a chest state instance
		try {
			BlockState state = b.getState();
			if (state instanceof Chest)
				// Return the chest state instance
				return (Chest) state;

		} catch (Exception ignored) {
		}

		return null;
	}

	/**
	 * Check whether a block can be casted to a chest state instance or not
	 *
	 * @param b The block to check
	 *
	 * @return True if the block could be casted to a chest state instance
	 */
	public static boolean isChest(Block b) {
		return (getChest(b) != null);
	}

	/**
	 * Empty a chest
	 *
	 * @param b Chest to empty
	 *
	 * @return False if failed
	 */
	public static boolean emptyChest(Block b) {
		// Cast the block to a chest
		Chest c = getChest(b);

		// Make sure the chest isn't null
		if (c == null)
			return false;

		// Empty the chest and return the result
		return emptyChest(c);
	}

	/**
	 * Empty a chest
	 *
	 * @param c Chest to empty
	 *
	 * @return False if failed
	 */
	public static boolean emptyChest(Chest c) {
		// Make sure the chest state instance isn't null
		if (c == null)
			return false;

		try {
			// Clear the chest
			c.getInventory().clear();

			// Force update the chest contents
			c.update(true, false);

			return true;

		} catch (Exception ex) {
			return false;
		}
	}

	/**
	 * Add a list of items to a chest
	 *
	 * @param b           Chest to add the items in
	 * @param newContents List of item stacks to add to the chest
	 *
	 * @return False if failed
	 */
	public static boolean addItemsToChest(Block b, List<ItemStack> newContents) {
		// Cast the block to a chest
		Chest c = getChest(b);

		// Make sure the chest isn't null
		if (c == null)
			return false;

		// Add the items and return the result
		return addItemsToChest(c, newContents);
	}

	/**
	 * Add a list of items to a chest
	 *
	 * @param c           Chest to add the items in
	 * @param newContents List of item stacks to add to the chest
	 *
	 * @return False if failed
	 */
	public static boolean addItemsToChest(Chest c, List<ItemStack> newContents) {
		// Add the items and return the result
		return addItemsToChest(c, newContents, false, null);
	}

	/**
	 * Add a list of items to a chest
	 *
	 * @param b           Chest to add the items in
	 * @param newContents List of item stacks to add to the chest
	 * @param randOrder   True to add items in a random order
	 * @param rand        Random instance to use as seed
	 * @param world
	 *
	 * @return False if failed
	 */
	public static boolean addItemsToChest(Block b, List<ItemStack> newContents, boolean randOrder, Random rand,
			World world) {
		addCustomLoots(b, rand, world);
		if (!isBuiltInLootEnable(world))
			return false;
		// Cast the block to a chest
		Chest chest = getChest(b);

		// Make sure the chest isn't null
		if (chest == null)
			return false;

		// Add the items and return the result
		return addItemsToChest(chest, newContents, randOrder, rand);
	}

	public static boolean isBuiltInLootEnable(World world) {
		String world_name = world.getName();
		if (!WorldConfig.wc.dict.containsKey(world_name))
			return true;
		return WorldConfig.wc.dict.get(world_name).smoofydungeon.builtinLoot;
	}

	public static void addCustomLoots(Chest chest, Random rand, World world) {
		if (chest == null)
			return;
		Inventory inv = chest.getInventory();
		String world_name = world.getName();
		if (!WorldConfig.wc.dict.containsKey(world_name))
			return;
		SimpleWorldConfig swc = WorldConfig.wc.dict.get(world_name);
		List<LootNode> loots = swc.smoofydungeon.loots;
		for (LootNode ln : loots) {
			if (rand.nextDouble() < ln.chance) {
				int amount = ln.min + rand.nextInt(ln.max - ln.min + 1);
				ItemStack is = ln.getItem().clone();
				is.setAmount(amount);
				inv.addItem(is);
			}
		}

		// 从 DungeonContentRegistry 读取 maze 副本的 chests 配置（dungeons/maze.yml）
		otd.config.content.DungeonContent content = otd.config.content.DungeonContentRegistry
				.getInstance(otd.Main.instance).get("maze");
		if (content != null && content.chests != null) {
			for (otd.config.content.DungeonContent.ChestDef chestDef : content.chests) {
				if (rand.nextDouble() < chestDef.chance) {
					// 锁定箱子打 PDC 标记
					if (chestDef.keyRequired) {
						org.bukkit.NamespacedKey lockedKey = new org.bukkit.NamespacedKey(otd.Main.instance, "locked");
						chest.getPersistentDataContainer().set(lockedKey, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
						chest.update();
					}
				}
			}
		}

		ChestEvent event = new ChestEvent(DungeonType.DungeonMaze, "", chest.getBlock().getLocation());
		Bukkit.getServer().getPluginManager().callEvent(event);
	}

	public static void addCustomLoots(Block b, Random rand, World world) {
		// 委托给 Chest 变体，统一逻辑
		Chest chest = getChest(b);
		if (chest == null) return;
		addCustomLoots(chest, rand, world);
	}

	/**
	 * 溢出物品处理：尝试放到附近箱子，否则掉落到地面
	 */
	private static void dropOverflow(Chest chest, ItemStack leftover) {
		if (leftover == null || leftover.getType() == org.bukkit.Material.AIR) return;
		// 尝试放到附近箱子
		org.bukkit.Location loc = chest.getLocation();
		org.bukkit.World world = loc.getWorld();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				org.bukkit.block.Block b = world.getBlockAt(loc.getBlockX() + dx, loc.getBlockY(), loc.getBlockZ() + dz);
				if (b.getType() == org.bukkit.Material.CHEST) {
					org.bukkit.block.Chest nearby = (org.bukkit.block.Chest) b.getState();
					Map<Integer, ItemStack> overflow2 = nearby.getInventory().addItem(leftover);
					if (overflow2 == null || overflow2.isEmpty()) return;
				}
			}
		}
		// 掉落到地面
		world.dropItemNaturally(loc, leftover);
	}

	/**
	 * Add a list of items to a chest
	 *
	 * @param chest       Chest to add the items in
	 * @param newContents List of item stacks to add to the chest
	 * @param randOrder   True to add items in a random order
	 * @param rand        Random instance to use as seed
	 *
	 * @return False if failed
	 */
	public static boolean addItemsToChest(Chest chest, List<ItemStack> newContents, boolean randOrder, Random rand) {
		// Make sure the chest instance and the item stack list aren't null
		if (chest == null || newContents == null)
			return false;

		// Make sure the random object isn't null if the items should be added in random
		// order
		if (randOrder && rand == null)
			return false;

		// Get the chest inventory, and clear it
		final Inventory inv = chest.getInventory();
		inv.clear();

		// Add the contents randomly
		for (ItemStack stack : newContents) {
			// Make sure the current ItemStack isn't null
			if (stack == null)
				continue;

			// Add the item to the chest, or randomise it's place
			if (!randOrder) {
				// 处理溢出物品：addItem 返回放不下的物品，尝试放到附近箱子
				Map<Integer, ItemStack> overflow = inv.addItem(stack);
				if (overflow != null && !overflow.isEmpty()) {
					for (ItemStack leftover : overflow.values()) {
						dropOverflow(chest, leftover);
					}
				}
			} else {
				inv.setItem(rand.nextInt(inv.getSize()), stack);
			}
		}

		return true;
	}
}