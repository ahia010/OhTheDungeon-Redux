package io.github.ahia010.otd.generator.module;

import io.github.ahia010.otd.api.generation.DungeonGenerator;
import io.github.ahia010.otd.api.generation.DungeonGenerationContext;
import io.github.ahia010.otd.api.generation.DungeonPlan;
import io.github.ahia010.otd.generator.registry.DungeonGeneratorRegistry;
import io.github.ahia010.otd.core.module.ModuleManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorModuleTest {

    @Test
    void publishesAndClearsItsRegistryWithTheModuleLifecycle() {
        ModuleManager modules = new ModuleManager();
        GeneratorModule generatorModule = new GeneratorModule();

        modules.register(generatorModule);
        assertEquals(List.of("otd:generator"), modules.initializeAll());

        DungeonGeneratorRegistry registry = modules.service(DungeonGeneratorRegistry.class)
                .orElseThrow();
        registry.register(new DungeonGenerator() {
            @Override
            public String id() {
                return "otd:test";
            }

            @Override
            public DungeonPlan generate(DungeonGenerationContext context) {
                return new DungeonPlan(id(), context.seed(), List.of());
            }
        });

        assertEquals(1, registry.size());
        modules.close();

        assertTrue(modules.service(DungeonGeneratorRegistry.class).isEmpty());
        assertEquals(0, registry.size());
    }
}
