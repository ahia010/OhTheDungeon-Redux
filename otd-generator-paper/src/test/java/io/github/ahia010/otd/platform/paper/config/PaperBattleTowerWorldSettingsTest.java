package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.generator.spawn.DungeonSpawnSetting;
import io.github.ahia010.otd.generator.spawn.NaturalDungeonGeneratorCatalog;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperBattleTowerWorldSettingsTest {

    @Test
    void usesLegacyDefaultsWhenWorldOrFieldsAreMissing() {
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of()))
        );

        assertFalse(settings.hasWorld("missing"));
        assertEquals(5, settings.worldBottom("missing"));
        assertEquals(62, settings.naturalSpawnDistance("missing"));
        assertTrue(settings.useShulkerBox("missing"));
        assertTrue(settings.builtinLoot("missing"));
        assertEquals(0.0, settings.spawnerRejectionRate("missing"));
        assertTrue(settings.customLoot("missing").isEmpty());
        assertTrue(settings.naturalSpawnOptions("missing", false).isEmpty());
    }

    @Test
    void readsWorldSpecificBattleTowerSettingsFromImmutableSnapshot() {
        Map<String, Object> world = Map.of(
                "worldParameter", Map.of("bottom", -32),
                "spawner_rejection_rate", 0.25,
                "battletower", Map.of(
                        "chest", "CHEST",
                        "builtinLoot", false,
                        "loots", List.of(Map.of(
                                "itemStackString", "item: STONE",
                                "chance", 0.5,
                                "min", 2,
                                "max", 4
                        ))
                )
        );
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of("world", world)))
        );

        assertTrue(settings.hasWorld("world"));
        assertEquals(-32, settings.worldBottom("world"));
        assertFalse(settings.useShulkerBox("world"));
        assertFalse(settings.builtinLoot("world"));
        assertEquals(0.25, settings.spawnerRejectionRate("world"));
        assertEquals(1, settings.customLoot("world").size());
        assertEquals(0.5, ((Number) settings.customLoot("world").getFirst().get("chance")).doubleValue());
    }

    @Test
    void projectsNaturalSpawnSettingsInHistoricalOrderAndUsesLegacyDefaults() {
        Map<String, Object> world = Map.of(
                "distance", 18,
                "battle_tower_weight", 7,
                "battletower", Map.of(
                        "doNaturalSpawn", true,
                        "biomeExclusions", Set.of("DESERT", "OCEAN")
                ),
                "roguelike", Map.of("doNaturalSpawn", true, "biomeExclusions", Set.of("THE_END")),
                "custom_dungeons", List.of("custom-id")
        );
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of("world", world)))
        );

        assertEquals(18, settings.naturalSpawnDistance("world"));
        List<DungeonSpawnSetting> withoutCustom = settings.naturalSpawnSettings("world", false);
        assertEquals(List.of(
                NaturalDungeonGeneratorCatalog.ROGUELIKE,
                NaturalDungeonGeneratorCatalog.BATTLE_TOWER
        ), withoutCustom.stream().filter(DungeonSpawnSetting::enabled)
                .map(DungeonSpawnSetting::generatorId).toList());
        assertEquals(3.0, withoutCustom.getFirst().weight());
        assertEquals(7.0, withoutCustom.get(2).weight());
        assertEquals(3, withoutCustom.getFirst().distanceMultiplier());
        assertEquals(Set.of("DESERT", "OCEAN"),
                settings.biomeExclusions("world", NaturalDungeonGeneratorCatalog.BATTLE_TOWER));
        assertEquals(Set.of(), settings.biomeExclusions("world", NaturalDungeonGeneratorCatalog.CUSTOM));

        List<DungeonSpawnSetting> withCustom = settings.naturalSpawnSettings("world", true);
        assertEquals(NaturalDungeonGeneratorCatalog.CUSTOM, withCustom.getLast().generatorId());
        assertTrue(withCustom.getLast().enabled());
    }

    @Test
    void ignoresGlobalCustomDefinitionsWhenWorldHasNoSelectedCustomDungeons() {
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of(
                        "dict", Map.of("world", Map.of()),
                        "custom_dungeon", Map.of("global-id", Map.of("file", "test.schem"))
                ))
        );

        assertFalse(settings.naturalSpawnSettings("world", true).stream()
                .anyMatch(setting -> setting.generatorId().equals(NaturalDungeonGeneratorCatalog.CUSTOM)));
    }

    @Test
    void customDungeonGeneratorRequiresBothHandlerAndConfiguredEntries() {
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of(
                        "world", Map.of("custom_dungeons", List.of("custom-id"))
                )))
        );

        assertFalse(settings.naturalSpawnSettings("world", false).stream()
                .anyMatch(setting -> setting.generatorId().equals(NaturalDungeonGeneratorCatalog.CUSTOM)));
        assertTrue(settings.naturalSpawnSettings("world", true).stream()
                .anyMatch(setting -> setting.generatorId().equals(NaturalDungeonGeneratorCatalog.CUSTOM)));
    }
}
