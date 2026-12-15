package otd.nms;

import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.plugin.java.JavaPlugin;

import otd.lib.spawner.SpawnerDecryAPI;

public class SpawnerLightRule {

	private static final String spawnerNBT =
			"{custom_spawn_rules:{sky_light_limit:{min_inclusive:0,max_inclusive:15},block_light_limit:{min_inclusive:0,max_inclusive:15}}}";

	public void update(Block tileentity, JavaPlugin plugin) {
		if (!(tileentity.getState() instanceof CreatureSpawner)) {
			return;
		}

		// Paper 26.2: 使用 SpawnerDecryAPI 写入 NBT，无需 item-nbt-api
		SpawnerDecryAPI.setSpawnerDecry(tileentity, plugin, null, false);
	}
}