package otd.nms;

import java.util.Random;

import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;

import forge_sandbox.greymerk.roguelike.worldgen.Coord;
import forge_sandbox.greymerk.roguelike.worldgen.IWorldEditor;
import forge_sandbox.greymerk.roguelike.worldgen.spawners.Spawnable;
import otd.Main;
import otd.lib.spawner.SpawnerDecryAPI;
import otd.world.DungeonType;

public class GenerateLaterOrigin {
	public void generate_chunk(Chunk chunk, Coord pos, IWorldEditor editor, Random rand, Coord cursor, int level,
			Spawnable s) {
		int x = pos.getX() % 16;
		int y = pos.getY();
		int z = pos.getZ() % 16;
		if (x < 0)
			x = x + 16;
		if (z < 0)
			z = z + 16;

		Block tileentity = chunk.getBlock(x, y, z);
		BlockState blockState = tileentity.getState();
		if (!(blockState instanceof CreatureSpawner))
			return;

		NBTWrapper base = (NBTWrapper) s.getSpawnPotentials(rand, level);

		if (base != null) {
			// 从 NBT 数据中提取怪物类型并写入刷怪笼
			CreatureSpawner spawner = (CreatureSpawner) blockState;
			EntityType entityType = extractEntityType(base);
			if (entityType != null) {
				spawner.setSpawnedType(entityType);
				spawner.update(true, false);
			}
			SpawnerDecryAPI.setSpawnerDecry(tileentity, Main.instance, DungeonType.Roguelike, false);
		}
	}

	public void generate(Coord pos, IWorldEditor editor, Random rand, Coord cursor, int level, Spawnable s) {
		Block tileentity = editor.getBlock(pos);
		BlockState blockState = tileentity.getState();
		if (!(blockState instanceof CreatureSpawner))
			return;

		NBTWrapper base = (NBTWrapper) s.getSpawnPotentials(rand, level);

		if (base != null) {
			// 从 NBT 数据中提取怪物类型并写入刷怪笼
			CreatureSpawner spawner = (CreatureSpawner) blockState;
			EntityType entityType = extractEntityType(base);
			if (entityType != null) {
				spawner.setSpawnedType(entityType);
				spawner.update(true, false);
			}
			SpawnerDecryAPI.setSpawnerDecry(tileentity, Main.instance, DungeonType.Roguelike, false);
		}
	}

	/** 从 NBTWrapper 中提取 EntityType。
	 * NBT 结构：root -> SpawnPotentials (列表) -> [i] -> data -> entity -> id
	 * 或 root -> entity -> id（单个怪物） */
	private EntityType extractEntityType(NBTWrapper nbt) {
		// 尝试从根级别 "id" 读取（单个怪物格式）
		Object id = nbt.getData().get("id");
		if (id instanceof String) {
			EntityType type = parseEntityType((String) id);
			if (type != null) return type;
		}
		// 尝试从 "entity" 子复合对象读取
		Object entity = nbt.getData().get("entity");
		if (entity instanceof NBTWrapper) {
			Object entityId = ((NBTWrapper) entity).getData().get("id");
			if (entityId instanceof String) {
				EntityType type = parseEntityType((String) entityId);
				if (type != null) return type;
			}
		}
		// 尝试从 SpawnPotentials 列表读取（多个怪物，取第一个）
		Object potentials = nbt.getData().get("SpawnPotentials");
		if (potentials instanceof NBTCompoundList) {
			NBTCompoundList list = (NBTCompoundList) potentials;
			if (list.size() > 0) {
				NBTWrapper entry = list.get(0);
				Object data = entry.getData().get("data");
				if (data instanceof NBTWrapper) {
					Object entityObj = ((NBTWrapper) data).getData().get("entity");
					if (entityObj instanceof NBTWrapper) {
						Object entityId = ((NBTWrapper) entityObj).getData().get("id");
						if (entityId instanceof String) {
							return parseEntityType((String) entityId);
						}
					}
				}
			}
		}
		return null;
	}

	/** 解析 EntityType 字符串 */
	private EntityType parseEntityType(String str) {
		if (str == null) return null;
		String name = str.startsWith("minecraft:") ? str.substring("minecraft:".length()) : str;
		try {
			return EntityType.valueOf(name.toUpperCase());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}