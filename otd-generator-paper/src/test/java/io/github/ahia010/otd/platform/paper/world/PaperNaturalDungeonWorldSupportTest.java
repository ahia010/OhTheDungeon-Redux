package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperNaturalDungeonWorldSupportTest {

    @Test
    void worldIsSupportedWhenBattleTowerIsTheOnlyEnabledGenerator() {
        PaperBattleTowerWorldSettings settings = settings(Map.of(
                "battletower", Map.of("doNaturalSpawn", true)
        ));
        var generators = new DefaultPaperNaturalDungeonGeneratorRegistry();
        generators.register(new PaperNaturalDungeonGenerator() {
            @Override
            public String id() {
                return NaturalDungeonGeneratorCatalog.BATTLE_TOWER;
            }

            @Override
            public void generate(org.bukkit.World world,
                                 io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision decision,
                                 java.util.Random random) {
                throw new AssertionError("Support check must not execute a generator");
            }
        });
        PaperNaturalDungeonSpawnService service = new PaperNaturalDungeonSpawnService(settings, generators);

        assertTrue(service.unsupportedGenerators("world").isEmpty());
    }

    @Test
    void pausesWorldWhenAnotherEnabledGeneratorHasNotBeenMigrated() {
        PaperBattleTowerWorldSettings settings = settings(Map.of(
                "battletower", Map.of("doNaturalSpawn", true),
                "roguelike", Map.of("doNaturalSpawn", true),
                "aether_dungeon", Map.of("doNaturalSpawn", true)
        ));
        var generators = new DefaultPaperNaturalDungeonGeneratorRegistry();
        generators.register(generator(NaturalDungeonGeneratorCatalog.BATTLE_TOWER));
        PaperNaturalDungeonSpawnService service = new PaperNaturalDungeonSpawnService(settings, generators);

        assertEquals(List.of(
                NaturalDungeonGeneratorCatalog.ROGUELIKE,
                NaturalDungeonGeneratorCatalog.AETHER
        ), service.unsupportedGenerators("world"));
    }

    @Test
    void pausesWorldWhenCustomStructuresAreSelectedButNoCustomHandlerExists() {
        PaperBattleTowerWorldSettings settings = settings(Map.of(
                "battletower", Map.of("doNaturalSpawn", true),
                "custom_dungeons", List.of("selected-custom-id")
        ));
        var generators = new DefaultPaperNaturalDungeonGeneratorRegistry();
        generators.register(generator(NaturalDungeonGeneratorCatalog.BATTLE_TOWER));
        PaperNaturalDungeonSpawnService service = new PaperNaturalDungeonSpawnService(settings, generators);

        assertEquals(List.of(NaturalDungeonGeneratorCatalog.CUSTOM), service.unsupportedGenerators("world"));
    }

    @Test
    void worldWithoutConfigurationHasNoUnsupportedGenerators() {
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of()))
        );
        PaperNaturalDungeonSpawnService service = new PaperNaturalDungeonSpawnService(
                settings, new DefaultPaperNaturalDungeonGeneratorRegistry());

        assertTrue(service.unsupportedGenerators("missing").isEmpty());
    }

    private static PaperBattleTowerWorldSettings settings(Map<String, Object> perWorld) {
        return new PaperBattleTowerWorldSettings(new ConfigSnapshot(
                "otd:world-config", 14, Map.of("dict", Map.of("world", perWorld))));
    }

    private static PaperNaturalDungeonGenerator generator(String id) {
        return new PaperNaturalDungeonGenerator() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public void generate(org.bukkit.World world,
                                 io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision decision,
                                 java.util.Random random) {
                throw new AssertionError("Support check must not execute a generator");
            }
        };
    }
}
