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
import io.github.ahia010.otd.generator.spawn.DungeonSpawnOptionsFactory;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnPlanner;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnSetting;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonBiomePolicy;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnLocation;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonSpawnPreference;

import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.AETHER;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.ANT_MAN;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.BATTLE_TOWER;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.CASTLE;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.CUSTOM;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.DOOMLIKE;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.DRAYLAR_BATTLE_TOWER;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.LICH_TOWER;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.ROGUELIKE;
import static io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog.SMOOFY;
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
        Map<String, IPopulator> populators = new HashMap<>();
        List<DungeonSpawnSetting> settings = createSettings(worldConfig, populators);
        if (!DungeonSpawnOptionsFactory.hasEnabledGenerator(settings)) {
            return;
        }
        List<DungeonSpawnOption> options = DungeonSpawnOptionsFactory.create(settings);

        Optional<DungeonSpawnDecision> decision = NaturalDungeonSpawnPlanner.plan(
                random,
                world.getSeed(),
                worldName,
                source.getX(),
                source.getZ(),
                worldConfig.distance,
                options,
                candidate -> {
                    IPopulator candidatePopulator = populators.get(candidate.generatorId());
                    if (candidatePopulator == null) {
                        return false;
                    }

                    Set<String> biomeExclusions = candidatePopulator.getBiomeExclusions(world);
                    NaturalDungeonSpawnLocation sample = NaturalDungeonSpawnLocation.fromChunk(
                            candidate.chunkX(),
                            candidate.chunkZ()
                    );
                    String biomeIdentifier = MultiVersion.getBiome(
                            world, sample.blockX(), sample.blockZ()).toString();
                    return !NaturalDungeonBiomePolicy.isExcluded(biomeExclusions, biomeIdentifier);
                }
        );
        if (decision.isEmpty()) {
            return;
        }

        IPopulator selected = populators.get(decision.get().generatorId());
        if (selected != null) {
            selected.generateDungeon(world, random, source);
        }
    }

    private static void addSetting(
            List<NaturalDungeonSpawnPreference> settings,
            Map<String, IPopulator> populators,
            String id,
            double weight,
            boolean enabled,
            IPopulator populator
    ) {
        settings.add(new NaturalDungeonSpawnPreference(id, enabled, weight));
        if (enabled && populators != null) {
            populators.put(id, populator);
        }
    }

    private static List<DungeonSpawnSetting> createSettings(
            SimpleWorldConfig swc,
            Map<String, IPopulator> populators
    ) {
        List<NaturalDungeonSpawnPreference> preferences = new ArrayList<>();

        addSetting(preferences, populators, ROGUELIKE, swc.roguelike_weight,
                swc.roguelike.doNaturalSpawn, new RoguelikePopulator());
        addSetting(preferences, populators, DOOMLIKE, swc.doomlike_weight,
                swc.doomlike.doNaturalSpawn, new DoomlikePopulator());
        addSetting(preferences, populators, BATTLE_TOWER, swc.battle_tower_weight,
                swc.battletower.doNaturalSpawn, new BattleTowerPopulator());
        addSetting(preferences, populators, SMOOFY, swc.smoofy_weight,
                swc.smoofydungeon.doNaturalSpawn, new SmoofyPopulator());
        addSetting(preferences, populators, DRAYLAR_BATTLE_TOWER, swc.draylar_weight,
                swc.draylar_battletower.doNaturalSpawn, new DraylarBattleTowerPopulator());
        addSetting(preferences, populators, ANT_MAN, swc.antman_weight,
                swc.ant_man_dungeon.doNaturalSpawn, new AntManPopulator());
        addSetting(preferences, populators, AETHER, swc.aether_weight,
                swc.aether_dungeon.doNaturalSpawn, new AetherPopulator());
        addSetting(preferences, populators, LICH_TOWER, swc.lich_weight,
                swc.lich_tower.doNaturalSpawn, new LichTowerPopulator());
        addSetting(preferences, populators, CASTLE, swc.castle_weight,
                swc.castle.doNaturalSpawn, new CastlePopulator());

        if (WorldEdit.isReady() && !swc.custom_dungeons.isEmpty()) {
            addSetting(preferences, populators, CUSTOM, swc.custom_dungeon_weight,
                    true, new CustomDungeonPopulator());
        }
        return NaturalDungeonGeneratorCatalog.createSettings(preferences);
    }

    public static boolean isDungeonEnabled(SimpleWorldConfig swc) {
        return DungeonSpawnOptionsFactory.hasEnabledGenerator(createSettings(swc, null));
    }
}
