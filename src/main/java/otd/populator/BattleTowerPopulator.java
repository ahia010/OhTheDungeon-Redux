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
package otd.populator;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Biome;

import otd.Main;
import otd.MultiVersion;
import otd.api.event.DungeonGeneratedEvent;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import io.github.ahia010.otd.generator.battletower.BattleTowerTypeSelector;
import otd.dungeon.battletower.BattleTower;
import otd.lib.BiomeDictionary;
import otd.lib.BiomeDictionary.Type;
import otd.util.AsyncLog;
import otd.world.DungeonType;

/**
 *
 * @author
 */
public class BattleTowerPopulator extends IPopulator {
	@Override
	public Set<String> getBiomeExclusions(World world) {
		SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
		return swc.battletower.biomeExclusions;
	}

	@Override
	public boolean generateDungeon(World world, Random random, Chunk chunk) {

		int rx = chunk.getX() * 16 + 7;
		int rz = chunk.getZ() * 16 + 7;
		int ry = world.getHighestBlockYAt(rx, rz);

		int choose = BattleTowerTypeSelector.selectLazy(random, () -> {
			Biome biome = MultiVersion.getBiome(world, rx, rz);
			Set<Type> biomeTypes = BiomeDictionary.getTypes(biome);
			Set<BattleTowerBiomeTag> tags = new HashSet<>();
			if (biomeTypes.contains(Type.SANDY)) tags.add(BattleTowerBiomeTag.SANDY);
			if (biomeTypes.contains(Type.COLD)) tags.add(BattleTowerBiomeTag.COLD);
			if (biomeTypes.contains(Type.SNOWY)) tags.add(BattleTowerBiomeTag.SNOWY);
			if (biomeTypes.contains(Type.MOUNTAIN)) tags.add(BattleTowerBiomeTag.MOUNTAIN);
			if (biomeTypes.contains(Type.HILLS)) tags.add(BattleTowerBiomeTag.HILLS);
			if (biomeTypes.contains(Type.WET)) tags.add(BattleTowerBiomeTag.WET);
			if (biomeTypes.contains(Type.OCEAN)) tags.add(BattleTowerBiomeTag.OCEAN);
			if (biomeTypes.contains(Type.RIVER)) tags.add(BattleTowerBiomeTag.RIVER);
			if (biomeTypes.contains(Type.JUNGLE)) tags.add(BattleTowerBiomeTag.JUNGLE);
			if (biomeTypes.contains(Type.PLAINS)) tags.add(BattleTowerBiomeTag.PLAINS);
			return tags;
		}).legacyOrdinal();

		int bottom = 5;
		if (WorldConfig.wc.dict.containsKey(world.getName())) {
			bottom = WorldConfig.wc.dict.get(world.getName()).worldParameter.bottom;
		}
		boolean under = BattleTowerTypeSelector.chooseUnderground(random, ry, bottom);

		BattleTower.generate(world, random, rx, ry, rz, choose, under);

		Set<int[]> chunks0 = new HashSet<>();
		int cx = chunk.getX(), cz = chunk.getZ();
		chunks0.add(new int[] { cx - 1, cz - 1 });
		chunks0.add(new int[] { cx - 1, cz });
		chunks0.add(new int[] { cx - 1, cz + 1 });
		chunks0.add(new int[] { cx, cz - 1 });
		chunks0.add(new int[] { cx, cz });
		chunks0.add(new int[] { cx, cz + 1 });
		chunks0.add(new int[] { cx + 1, cz - 1 });
		chunks0.add(new int[] { cx + 1, cz });
		chunks0.add(new int[] { cx + 1, cz + 1 });

		Bukkit.getScheduler().runTaskLater(Main.instance, () -> {
			DungeonGeneratedEvent event = new DungeonGeneratedEvent(world, chunks0, DungeonType.BattleTower, rx, ry,
					rz);
			Bukkit.getServer().getPluginManager().callEvent(event);
		}, 1L);

		AsyncLog.logMessage("[BattleTower Dungeon @ " + world.getName() + "] x=" + rx + ", z=" + rz);
		return true;
	}
}
