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

import java.util.Random;
import java.util.Set;

import org.bukkit.Chunk;
import org.bukkit.World;

import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.dungeon.maze.SmoofyDungeonPopulator;
import otd.lib.async.AsyncWorldEditor;
import otd.util.AsyncLog;

/**
 * Smoofy 迷宫副本生成器 —— 调用 SmoofyDungeonPopulator.halfAsyncGenerate() 异步生成迷宫。
 * 房间/装饰/生成器配置从 dungeons/maze.yml 读取（DungeonContentRegistry）。
 */
public class SmoofyPopulator extends IPopulator {
	@Override
	public Set<String> getBiomeExclusions(World world) {
		SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
		return swc.smoofydungeon.biomeExclusions;
	}

	@Override
	public boolean generateDungeon(World world, Random random, Chunk chunk) {
		// 水下建筑检查
		otd.config.content.DungeonContent content = otd.config.content.DungeonContentRegistry
				.getInstance(otd.Main.instance).get("maze");
		if (otd.util.UnderwaterPlacement.shouldApplyUnderwater(world, chunk, content)) {
			AsyncWorldEditor asyncWorld = new AsyncWorldEditor(world);
			otd.util.UnderwaterPlacement.applyUnderwater(world, chunk, content, asyncWorld);
		}
		halfAsyncGenerate(world, chunk, random);
		AsyncLog.logMessage(
				"[Smoofy Dungeon @ " + world.getName() + "] x=" + chunk.getX() * 16 + ", z=" + chunk.getZ() * 16);
		return true;
	}

	public static void halfAsyncGenerate(World w, Chunk c, Random rand) {
		SmoofyDungeonPopulator.SmoofyDungeonInstance instance = new SmoofyDungeonPopulator.SmoofyDungeonInstance();

		AsyncWorldEditor world = new AsyncWorldEditor(w);
		if (WorldConfig.wc.dict.containsKey(w.getName())) {
			SimpleWorldConfig swc = WorldConfig.wc.dict.get(w.getName());
			world.setSeaLevel(swc.worldParameter.sealevel);
			world.setBottom(swc.worldParameter.bottom);
		}
		instance.placeDungeon(world, rand, c.getX(), c.getZ(), 3, 3, 1, 1);
	}
}