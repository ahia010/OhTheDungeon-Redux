package io.github.ahia010.otd.generator.module;

import io.github.ahia010.otd.api.generation.DungeonGenerator;
import io.github.ahia010.otd.api.generation.DungeonGenerationContext;
import io.github.ahia010.otd.api.generation.DungeonPlan;
import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.generator.registry.DungeonGeneratorRegistry;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorModuleTest {

    @Test
    void publishesAndClearsItsRegistryWithTheModuleLifecycle() {
        GeneratorModule generatorModule = new GeneratorModule();
        TestModuleContext context = new TestModuleContext();

        generatorModule.initialize(context);

        DungeonGeneratorRegistry registry = context.service(DungeonGeneratorRegistry.class)
                .orElseThrow();
        registry.register(new DungeonGenerator() {
            @Override
            public String id() {
                return "otd:test";
            }

            @Override
            public DungeonPlan generate(DungeonGenerationContext generationContext) {
                return new DungeonPlan(id(), generationContext.seed(), List.of());
            }
        });

        assertEquals(1, registry.size());
        generatorModule.shutdown(context);

        assertEquals(0, registry.size());
        assertTrue(context.service(DungeonGeneratorRegistry.class).isPresent());
    }

    private static final class TestModuleContext implements ModuleContext {

        private final Map<Class<?>, Object> services = new HashMap<>();

        @Override
        public String moduleId() {
            return "otd:generator";
        }

        @Override
        public <T> Optional<T> service(Class<T> serviceType) {
            Object service = services.get(serviceType);
            return service == null ? Optional.empty() : Optional.of(serviceType.cast(service));
        }

        @Override
        public <T> void registerService(Class<T> serviceType, T service) {
            if (!serviceType.isInstance(service)) {
                throw new IllegalArgumentException("Service does not match its contract type");
            }
            if (services.putIfAbsent(serviceType, service) != null) {
                throw new IllegalStateException("Service is already registered");
            }
        }

        @Override
        public boolean isModuleActive(String moduleId) {
            return false;
        }
    }
}
