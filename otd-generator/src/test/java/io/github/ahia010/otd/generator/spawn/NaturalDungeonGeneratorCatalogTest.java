package io.github.ahia010.otd.generator.spawn;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NaturalDungeonGeneratorCatalogTest {

    @Test
    void preservesLegacyGeneratorOrderAndSpacingMultipliers() {
        List<NaturalDungeonSpawnPreference> preferences = List.of(
                preference(NaturalDungeonGeneratorCatalog.CASTLE, true, 9),
                preference(NaturalDungeonGeneratorCatalog.CUSTOM, true, 10),
                preference(NaturalDungeonGeneratorCatalog.AETHER, true, 7),
                preference(NaturalDungeonGeneratorCatalog.LICH_TOWER, true, 8),
                preference(NaturalDungeonGeneratorCatalog.ROGUELIKE, true, 1),
                preference(NaturalDungeonGeneratorCatalog.DOOMLIKE, true, 2),
                preference(NaturalDungeonGeneratorCatalog.BATTLE_TOWER, true, 3),
                preference(NaturalDungeonGeneratorCatalog.SMOOFY, true, 4),
                preference(NaturalDungeonGeneratorCatalog.DRAYLAR_BATTLE_TOWER, true, 5),
                preference(NaturalDungeonGeneratorCatalog.ANT_MAN, true, 6)
        );

        List<DungeonSpawnSetting> settings = NaturalDungeonGeneratorCatalog.createSettings(preferences);

        assertEquals(
                List.of(
                        NaturalDungeonGeneratorCatalog.ROGUELIKE,
                        NaturalDungeonGeneratorCatalog.DOOMLIKE,
                        NaturalDungeonGeneratorCatalog.BATTLE_TOWER,
                        NaturalDungeonGeneratorCatalog.SMOOFY,
                        NaturalDungeonGeneratorCatalog.DRAYLAR_BATTLE_TOWER,
                        NaturalDungeonGeneratorCatalog.ANT_MAN,
                        NaturalDungeonGeneratorCatalog.AETHER,
                        NaturalDungeonGeneratorCatalog.LICH_TOWER,
                        NaturalDungeonGeneratorCatalog.CASTLE,
                        NaturalDungeonGeneratorCatalog.CUSTOM
                ),
                settings.stream().map(DungeonSpawnSetting::generatorId).toList()
        );
        assertEquals(3, settings.get(0).distanceMultiplier());
        assertEquals(1, settings.subList(1, settings.size()).stream()
                .mapToInt(DungeonSpawnSetting::distanceMultiplier)
                .distinct()
                .findFirst()
                .orElseThrow());
    }

    @Test
    void optionalCustomGeneratorIsAbsentUntilThePlatformAdapterProvidesIt() {
        List<DungeonSpawnSetting> settings = NaturalDungeonGeneratorCatalog.createSettings(List.of(
                preference(NaturalDungeonGeneratorCatalog.ROGUELIKE, true, 3),
                preference(NaturalDungeonGeneratorCatalog.DOOMLIKE, false, 3)
        ));

        assertEquals(
                List.of(NaturalDungeonGeneratorCatalog.ROGUELIKE, NaturalDungeonGeneratorCatalog.DOOMLIKE),
                settings.stream().map(DungeonSpawnSetting::generatorId).toList()
        );
    }

    @Test
    void preservesDisabledAndZeroWeightPreferences() {
        List<DungeonSpawnSetting> settings = NaturalDungeonGeneratorCatalog.createSettings(List.of(
                preference(NaturalDungeonGeneratorCatalog.ROGUELIKE, false, 0),
                preference(NaturalDungeonGeneratorCatalog.CASTLE, true, -2)
        ));

        assertEquals(false, settings.get(0).enabled());
        assertEquals(0.0D, settings.get(0).weight());
        assertEquals(true, settings.get(1).enabled());
        assertEquals(-2.0D, settings.get(1).weight());
    }

    @Test
    void rejectsUnknownAndDuplicateGeneratorIds() {
        assertThrows(IllegalArgumentException.class,
                () -> NaturalDungeonGeneratorCatalog.createSettings(List.of(
                        preference("otd:unknown", true, 1)
                )));
        assertThrows(IllegalArgumentException.class,
                () -> NaturalDungeonGeneratorCatalog.createSettings(List.of(
                        preference(NaturalDungeonGeneratorCatalog.ROGUELIKE, true, 1),
                        preference(NaturalDungeonGeneratorCatalog.ROGUELIKE, false, 2)
                )));
    }

    private static NaturalDungeonSpawnPreference preference(String id, boolean enabled, double weight) {
        return new NaturalDungeonSpawnPreference(id, enabled, weight);
    }
}
