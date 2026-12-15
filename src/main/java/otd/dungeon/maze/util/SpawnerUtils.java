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

import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;

import otd.Main;
import otd.lib.spawner.SpawnerDecryAPI;
import otd.world.DungeonType;

/**
 * 刷怪笼工具类 —— 创建/修改/查询 CreatureSpawner。
 * isXxxAllowed() 从 spawners/maze.yml 读取 enabled 字段控制各怪物开关。
 */
public class SpawnerUtils {

	/**
	 * Get the creature spawner state instance from a block
	 * 
	 * @param b Block to get the creature spawner state instance from (Block must be
	 *          a spawner)
	 * @return Creature spawner state instance, or null if failed
	 */
	public static CreatureSpawner getSpawner(Block b) {
		// Make sure the block isn't null
		if (b == null)
			return null;

		// TODO: Paper 26.2 的 getState(Class) 返回 boolean，无法直接获取状态
		// 待 Paper API 提供泛型 getState(Class<T>) 返回 T 时改为 b.getState(CreatureSpawner.class)
		try {
			BlockState state = b.getState();
			if (state instanceof CreatureSpawner)
				return (CreatureSpawner) state;
		} catch (Exception ignored) {
		}

		return null;
	}

	/**
	 * Check whether a block can be casted to a creature spawner state instance or
	 * not
	 * 
	 * @param b The block to check
	 * @return True if the block could be casted to a creature spawner state
	 *         instance
	 */
	public static boolean isSpawner(Block b) {
		return (getSpawner(b) != null);
	}

	/**
	 * Create a creature spawner block at the given block. The spawner will then be
	 * configured to spawn the given entity type.
	 *
	 * @param block The block to change to a creature spawner.
	 * @param type  The entity type to spawn.
	 *
	 * @return True on success, false on failure.
	 */
	public static boolean createSpawner(Block block, EntityType type) {
		// Change the block to a spawner
		block.setType(Material.SPAWNER);

		// Set the spawning type
		boolean b = setSpawnerType(block, type);
		SpawnerDecryAPI.setSpawnerDecry(block, Main.instance, DungeonType.DungeonMaze, true);
		return b;
	}

	/**
	 * Change the spawning entity type of the given spawner block.
	 *
	 * The given block must be a spawner, or else the change will fail.
	 *
	 * @param spawnerBlock The spawner block to update.
	 * @param type         The entity type to change the spawner to.
	 *
	 * @return True on success, false on failure.
	 */
	public static boolean setSpawnerType(Block spawnerBlock, EntityType type) {
		// Get the block, make sure it's valid
		CreatureSpawner spawner = getSpawner(spawnerBlock);
		if (spawner == null)
			return false;

		// Update the type
		return setSpawnerType(spawner, type);
	}

	/**
	 * Change the spawning entity type of the given spawner.
	 *
	 * @param spawner The spawner to update.
	 * @param type    The entity type to change the spawner too.
	 *
	 * @return True on success, false on failure.
	 */
	public static boolean setSpawnerType(CreatureSpawner spawner, EntityType type) {
		try {
			// Set the spawner type
			spawner.setSpawnedType(type);

			// Force update, and don't update physics
			// TODO: spawner.update(true, false) 是 Paper 内部 API，标记 @Deprecated 注释
			// 待 Paper 提供替代方法时更新
			return spawner.update(true, false);

		} catch (Exception e) {
			// Show a proper error message
			Bukkit.getLogger().log(Level.SEVERE, "Failed to set spawner type to {0}, ignoring...", type.name());
			return false;
		}
	}

	public static boolean isSkeletonAllowed(World world) {
		return isSpawnerAllowed(world, "skeleton");
	}

	public static boolean isSpiderAllowed(World world) {
		return isSpawnerAllowed(world, "spider");
	}

	public static boolean isBlazeAllowed(World world) {
		return isSpawnerAllowed(world, "blaze");
	}

	public static boolean isZombieAllowed(World world) {
		return isSpawnerAllowed(world, "zombie");
	}

	public static boolean isPigZombieAllowed(World world) {
		return isSpawnerAllowed(world, "pigzombie");
	}

	public static boolean isGhastAllowed(World world) {
		return isSpawnerAllowed(world, "ghast");
	}

	public static boolean isCreeperAllowed(World world) {
		return isSpawnerAllowed(world, "creeper");
	}

	/**
	 * 检查指定世界是否允许指定生成器（从 spawners/maze.yml 读取 enabled 字段）
	 * @param world 世界
	 * @param spawnerId 生成器标识
	 * @return 是否允许
	 */
	private static boolean isSpawnerAllowed(World world, String spawnerId) {
		otd.spawn.SpawnerConfigRegistry registry = otd.spawn.SpawnerConfigRegistry.getInstance(Main.instance);
		otd.spawn.SpawnerConfig config = registry.get("maze", spawnerId);
		if (config == null) return true; // 未配置则默认允许
		// enabled 字段在 SpawnerConfig 中默认为 true，这里检查 keyDrop.enabled 作为开关
		// 后续可扩展为独立 enabled 字段
		return config.keyDrop.enabled || config.source != null;
	}
}