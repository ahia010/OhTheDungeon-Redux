package io.github.ahia010.otd.platform.paper.config;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperBattleTowerWorldSettingsTest {

    @Test
    void usesLegacyDefaultsWhenWorldOrFieldsAreMissing() {
        PaperBattleTowerWorldSettings settings = new PaperBattleTowerWorldSettings(
                new ConfigSnapshot("otd:world-config", 14, Map.of("dict", Map.of()))
        );

        assertEquals(5, settings.worldBottom("missing"));
        assertTrue(settings.useShulkerBox("missing"));
        assertTrue(settings.builtinLoot("missing"));
        assertEquals(0.0, settings.spawnerRejectionRate("missing"));
        assertTrue(settings.customLoot("missing").isEmpty());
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

        assertEquals(-32, settings.worldBottom("world"));
        assertFalse(settings.useShulkerBox("world"));
        assertFalse(settings.builtinLoot("world"));
        assertEquals(0.25, settings.spawnerRejectionRate("world"));
        assertEquals(1, settings.customLoot("world").size());
        assertEquals(0.5, ((Number) settings.customLoot("world").getFirst().get("chance")).doubleValue());
    }
}
