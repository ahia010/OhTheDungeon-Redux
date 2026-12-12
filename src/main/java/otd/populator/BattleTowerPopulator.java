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

import io.github.ahia010.otd.generator.battletower.BattleTowerSpawnLocation;
import io.github.ahia010.otd.generator.battletower.BattleTowerTypeSelector;
import otd.Main;
import otd.api.event.DungeonGeneratedEvent;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.dungeon.battletower.BattleTower;
import otd.dungeon.battletower.BattleTowerBiomeAdapter;
import otd.dungeon.battletower.BattleTowerWorldConfigAdapter;
import otd.util.AsyncLog;
import otd.world.DungeonType;

/** Populates the legacy Battle Tower generator from sampled chunk terrain. */
public class BattleTowerPopulator extends IPopulator {
    @Override
    public Set<String> getBiomeExclusions(World world) {
        SimpleWorldConfig config = WorldConfig.wc.dict.get(world.getName());
        return config.battletower.biomeExclusions;
    }

    @Override
    public boolean generateDungeon(World world, Random random, Chunk chunk) {
        BattleTowerSpawnLocation sample = BattleTowerSpawnLocation.fromChunk(chunk.getX(), chunk.getZ());
        int rx = sample.x();
        int rz = sample.z();
        int ry = world.getHighestBlockYAt(rx, rz);

        int towerType = BattleTowerTypeSelector.selectLazy(random,
                () -> BattleTowerBiomeAdapter.tagsAt(world, rx, rz)).legacyOrdinal();
        int bottom = BattleTowerWorldConfigAdapter.bottom(world);
        boolean underground = BattleTowerTypeSelector.chooseUnderground(random, ry, bottom);

        BattleTower.generate(world, random, rx, ry, rz, towerType, underground);

        Set<int[]> affectedChunks = new HashSet<>();
        int chunkX = chunk.getX();
        int chunkZ = chunk.getZ();
        affectedChunks.add(new int[] { chunkX - 1, chunkZ - 1 });
        affectedChunks.add(new int[] { chunkX - 1, chunkZ });
        affectedChunks.add(new int[] { chunkX - 1, chunkZ + 1 });
        affectedChunks.add(new int[] { chunkX, chunkZ - 1 });
        affectedChunks.add(new int[] { chunkX, chunkZ });
        affectedChunks.add(new int[] { chunkX, chunkZ + 1 });
        affectedChunks.add(new int[] { chunkX + 1, chunkZ - 1 });
        affectedChunks.add(new int[] { chunkX + 1, chunkZ });
        affectedChunks.add(new int[] { chunkX + 1, chunkZ + 1 });

        Bukkit.getScheduler().runTaskLater(Main.instance, () -> {
            DungeonGeneratedEvent event = new DungeonGeneratedEvent(world, affectedChunks,
                    DungeonType.BattleTower, rx, ry, rz);
            Bukkit.getServer().getPluginManager().callEvent(event);
        }, 1L);

        AsyncLog.logMessage("[BattleTower Dungeon @ " + world.getName()
                + "] x=" + rx + ", z=" + rz);
        return true;
    }
}
