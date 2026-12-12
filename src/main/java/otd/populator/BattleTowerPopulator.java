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
import io.github.ahia010.otd.generator.battletower.BattleTowerSpawnPlanner;
import otd.Main;
import otd.api.event.DungeonGeneratedEvent;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.dungeon.battletower.BattleTower;
import otd.dungeon.battletower.BattleTowerBiomeAdapter;
import otd.dungeon.battletower.BattleTowerWorldConfigAdapter;
import otd.util.AsyncLog;
import otd.world.DungeonType;

/**
 * 旧版 BattleTower 区块生成入口，负责从已生成地形采样并触发地牢构建。
 * <p>执行顺序为：计算区块中心采样点、读取最高地表高度、执行主题/生物群系/地下高度判定，
 * 然后调用旧版世界构建器。构建完成后延迟一个 tick 派发生成事件并记录坐标。
 * 此入口仍依赖旧版 WorldConfig 和事件系统，是迁移期间的兼容执行路径。</p>
 */
public class BattleTowerPopulator extends IPopulator {
    @Override
    public Set<String> getBiomeExclusions(World world) {
        SimpleWorldConfig config = WorldConfig.wc.dict.get(world.getName());
        return config.battletower.biomeExclusions;
    }

    /**
     * 尝试在目标区块生成 BattleTower。
     * @param world 当前世界
     * @param random 旧版 Populator 提供的随机数流；调用顺序影响生成结果
     * @param chunk 当前触发生成的区块
     * @return 完成生成流程后返回 true
     */
    @Override
    public boolean generateDungeon(World world, Random random, Chunk chunk) {
        BattleTowerSpawnLocation sample = BattleTowerSpawnLocation.fromChunk(chunk.getX(), chunk.getZ());
        int rx = sample.x();
        int rz = sample.z();
        int ry = world.getHighestBlockYAt(rx, rz);

        var decision = BattleTowerSpawnPlanner.plan(
                random,
                ry,
                () -> BattleTowerWorldConfigAdapter.bottom(world),
                () -> BattleTowerBiomeAdapter.tagsAt(world, rx, rz));

        BattleTower.generate(world, random, rx, ry, rz,
                decision.legacyOrdinal(), decision.underground());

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
