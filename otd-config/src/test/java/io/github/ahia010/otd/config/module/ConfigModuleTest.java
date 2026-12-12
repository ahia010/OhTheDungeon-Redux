package io.github.ahia010.otd.config.module;

import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.api.config.ConfigurationService;
import io.github.ahia010.otd.config.ConfigMigrationRegistry;
import io.github.ahia010.otd.config.InMemoryConfigRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigModuleTest {

    @Test
    void publishesConfiguredConfigServiceThroughModuleContext() {
        InMemoryConfigRepository repository = new InMemoryConfigRepository();
        ConfigModule module = new ConfigModule(repository, new ConfigMigrationRegistry());
        TestModuleContext context = new TestModuleContext();

        module.initialize(context);

        ConfigurationService service = context.service(ConfigurationService.class).orElseThrow();
        ConfigSnapshot snapshot = new ConfigSnapshot(
                "otd:test",
                1,
                Map.of("enabled", true, "limit", 12)
        );
        service.save(snapshot);

        assertEquals(Optional.of(snapshot), service.load("otd:test", 1));
        assertTrue(repository.load("otd:test").isPresent());
    }

    private static final class TestModuleContext implements ModuleContext {

        private final Map<Class<?>, Object> services = new HashMap<>();

        @Override
        public String moduleId() {
            return "otd:config";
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
