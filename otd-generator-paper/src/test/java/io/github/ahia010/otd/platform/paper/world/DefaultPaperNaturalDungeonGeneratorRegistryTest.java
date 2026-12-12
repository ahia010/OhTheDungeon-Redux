package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultPaperNaturalDungeonGeneratorRegistryTest {

    @Test
    void registersAndFindsHandlersByStableId() {
        PaperNaturalDungeonGeneratorRegistry registry = new DefaultPaperNaturalDungeonGeneratorRegistry();
        PaperNaturalDungeonGenerator battleTower = generator("otd:battle_tower");

        registry.register(battleTower);

        assertEquals(Optional.of(battleTower), registry.find("otd:battle_tower"));
        assertTrue(registry.contains("otd:battle_tower"));
        assertEquals(1, registry.size());
    }

    @Test
    void rejectsDuplicateAndBlankIds() {
        PaperNaturalDungeonGeneratorRegistry registry = new DefaultPaperNaturalDungeonGeneratorRegistry();
        registry.register(generator("otd:battle_tower"));

        assertThrows(IllegalStateException.class,
                () -> registry.register(generator("otd:battle_tower")));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(generator(" ")));
    }

    @Test
    void returnsSortedSnapshotAndClearsOnShutdown() {
        PaperNaturalDungeonGeneratorRegistry registry = new DefaultPaperNaturalDungeonGeneratorRegistry();
        registry.register(generator("otd:zeta"));
        registry.register(generator("otd:alpha"));

        assertEquals(List.of("otd:alpha", "otd:zeta"), registry.ids());
        registry.clear();
        assertTrue(registry.ids().isEmpty());
        assertFalse(registry.contains("otd:alpha"));
    }

    private static PaperNaturalDungeonGenerator generator(String id) {
        return new PaperNaturalDungeonGenerator() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public void generate(org.bukkit.World world, DungeonSpawnDecision decision, Random random) {
                throw new AssertionError("Registry test must not execute a world generator");
            }
        };
    }
}
