package io.github.ahia010.otd.generator.spawn;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonSpawnOptionsFactoryTest {

    @Test
    void onlyEnabledGeneratorsBecomeSpawnOptions() {
        List<DungeonSpawnSetting> settings = List.of(
                new DungeonSpawnSetting("otd:roguelike", true, 2.0D, 3),
                new DungeonSpawnSetting("otd:doomlike", false, 10.0D, 1),
                new DungeonSpawnSetting("otd:castle", true, 0.0D, 1)
        );

        assertEquals(
                List.of(
                        new DungeonSpawnOption("otd:roguelike", 2.0D, 3),
                        new DungeonSpawnOption("otd:castle", 0.0D, 1)
                ),
                DungeonSpawnOptionsFactory.create(settings)
        );
    }

    @Test
    void enabledStateIsIndependentFromSelectionWeight() {
        List<DungeonSpawnSetting> settings = List.of(
                new DungeonSpawnSetting("otd:zero-weight", true, 0.0D, 1),
                new DungeonSpawnSetting("otd:disabled", false, 10.0D, 1)
        );

        assertTrue(DungeonSpawnOptionsFactory.hasEnabledGenerator(settings));
        assertEquals(1, DungeonSpawnOptionsFactory.create(settings).size());
    }

    @Test
    void reportsNoEnabledGeneratorsForEmptyOrDisabledSettings() {
        assertFalse(DungeonSpawnOptionsFactory.hasEnabledGenerator(List.of()));
        assertFalse(DungeonSpawnOptionsFactory.hasEnabledGenerator(List.of(
                new DungeonSpawnSetting("otd:disabled", false, 10.0D, 1)
        )));
    }
}
