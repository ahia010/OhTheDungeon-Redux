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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;

import otd.Main;
import otd.MultiVersion;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnOption;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnPlanner;
import otd.integration.WorldEdit;
import otd.lib.DungeonWorldManager;

/**
 * Natural dungeon selection and spawning entry point.
 *
 * <p>Weighted selection and deterministic chunk spacing are delegated to the
 * platform-neutral DungeonSpawnPlanner. Configuration lookup, biome checks and
 * actual Bukkit generation remain here until their separate migration.</p>
 */
public class DungeonPopulator extends BlockPopulator {

    private static final String ROGUELIKE = "otd:roguelike";
    private static final String DOOMLIKE = "otd:doomlike";
    private static final String BATTLE_TOWER = "otd:battle_tower";
    private static final String SMOOFY = "otd:smoofy";
    private static final String DRAYLAR_BATTLE_TOWER = "otd:draylar_battle_tower";
    private static final String ANT_MAN = "otd:ant_man";
    private static final String AETHER = "otd:aether";
    private static final String LICH_TOWER = "otd:lich_tower";
    private static final String CUSTOM = "otd:custom";
    private static final String CASTLE = "otd:castle";

    @Override
    public void populate(final World world, final Random random, final Chunk source) {
        if (!Main.instance.isEnabled()) {
            return;
        }

        String worldName = world.getName();
        if (worldName.equals(DungeonWorldManager.WORLD_NAME)) {
            return;
        }
        if (!WorldConfig.wc.dict.containsKey(worldName)) {
            return;
        }

        SimpleWorldConfig worldConfig = WorldConfig.wc.dict.get(worldName);
        if (!isDungeonEnabled(worldConfig)) {
            return;
        }

        List<DungeonSpawnOption> options = new ArrayList<>();
        Map<String, IPopulator> populators = new HashMap<>();

        addOption(options, populators, ROGUELIKE, worldConfig.roguelike_weight,
                worldConfig.roguelike.doNaturalSpawn, new RoguelikePopulator());
        addOption(options, populators, DOOMLIKE, worldConfig.doomlike_weight,
                worldConfig.doomlike.doNaturalSpawn, new DoomlikePopulator());
        addOption(options, populators, BATTLE_TOWER, worldConfig.battle_tower_weight,
                worldConfig.battletower.doNaturalSpawn, new BattleTowerPopulator());
        addOption(options, populators, SMOOFY, worldConfig.smoofy_weight,
                worldConfig.smoofydungeon.doNaturalSpawn, new SmoofyPopulator());
        addOption(options, populators, DRAYLAR_BATTLE_TOWER, worldConfig.draylar_weight,
                worldConfig.draylar_battletower.doNaturalSpawn, new DraylarBattleTowerPopulator());
        addOption(options, populators, ANT_MAN, worldConfig.antman_weight,
                worldConfig.ant_man_dungeon.doNaturalSpawn, new AntManPopulator());
        addOption(options, populators, AETHER, worldConfig.aether_weight,
                worldConfig.aether_dungeon.doNaturalSpawn, new AetherPopulator());
        addOption(options, populators, LICH_TOWER, worldConfig.lich_weight,
                worldConfig.lich_tower.doNaturalSpawn, new LichTowerPopulator());

        if (WorldEdit.isReady() && !worldConfig.custom_dungeons.isEmpty()) {
            addOption(options, populators, CUSTOM, worldConfig.custom_dungeon_weight,
                    true, new CustomDungeonPopulator());
        }

        addOption(options, populators, CASTLE, worldConfig.castle_weight,
                worldConfig.castle.doNaturalSpawn, new CastlePopulator());

        Optional<DungeonSpawnDecision> decision = DungeonSpawnPlanner.plan(
                random,
                world.getSeed(),
                worldName,
                source.getX(),
                source.getZ(),
                worldConfig.distance,
                options
        );
        if (decision.isEmpty()) {
            return;
        }

        IPopulator selected = populators.get(decision.get().generatorId());
        if (selected == null) {
            return;
        }

        Set<String> biomeExclusions = selected.getBiomeExclusions(world);
        int x = source.getX() * 16 + 7;
        int z = source.getZ() * 16 + 7;
        if (biomeExclusions.contains(MultiVersion.getBiome(world, x, z).toString())) {
            return;
        }

        selected.generateDungeon(world, random, source);
    }

    private static void addOption(
            List<DungeonSpawnOption> options,
            Map<String, IPopulator> populators,
            String id,
            double weight,
            boolean enabled,
            IPopulator populator
    ) {
        if (!enabled) {
            return;
        }
        options.add(new DungeonSpawnOption(id, weight, populator.getDungeonConstant()));
        populators.put(id, populator);
    }

    public static boolean isDungeonEnabled(SimpleWorldConfig swc) {
        return swc.roguelike.doNaturalSpawn || swc.doomlike.doNaturalSpawn || swc.battletower.doNaturalSpawn
                || swc.smoofydungeon.doNaturalSpawn || swc.draylar_battletower.doNaturalSpawn
                || swc.ant_man_dungeon.doNaturalSpawn || swc.aether_dungeon.doNaturalSpawn
                || swc.lich_tower.doNaturalSpawn || swc.castle.doNaturalSpawn
                || (WorldEdit.isReady() && !swc.custom_dungeons.isEmpty());
    }
}
