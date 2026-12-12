package io.github.ahia010.otd.generator.registry;

import io.github.ahia010.otd.api.generation.DungeonGenerator;
import io.github.ahia010.otd.api.generation.DungeonGenerationContext;
import io.github.ahia010.otd.api.generation.DungeonPlan;
import io.github.ahia010.otd.api.generation.DungeonGeneratorRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonGeneratorRegistryTest {

    @Test
    void registersAndFindsGeneratorByStableId() {
        DungeonGeneratorRegistry registry = new DefaultDungeonGeneratorRegistry();
        DungeonGenerator generator = generator("otd:test");

        registry.register(generator);

        assertTrue(registry.find("otd:test").isPresent());
        assertEquals(1, registry.size());
    }

    @Test
    void rejectsDuplicateIds() {
        DungeonGeneratorRegistry registry = new DefaultDungeonGeneratorRegistry();
        registry.register(generator("otd:test"));

        assertThrows(IllegalStateException.class, () -> registry.register(generator("otd:test")));
    }

    @Test
    void returnsSortedIds() {
        DungeonGeneratorRegistry registry = new DefaultDungeonGeneratorRegistry();
        registry.register(generator("otd:zeta"));
        registry.register(generator("otd:alpha"));

        assertEquals(java.util.List.of("otd:alpha", "otd:zeta"), registry.ids());
    }

    private static DungeonGenerator generator(String id) {
        return new DungeonGenerator() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public DungeonPlan generate(DungeonGenerationContext context) {
                return new DungeonPlan(id, context.seed(), java.util.List.of());
            }
        };
    }
}
