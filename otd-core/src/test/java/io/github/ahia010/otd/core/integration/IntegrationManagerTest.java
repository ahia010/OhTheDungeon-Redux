package io.github.ahia010.otd.core.integration;

import io.github.ahia010.otd.api.integration.IntegrationContext;
import io.github.ahia010.otd.api.integration.IntegrationProvider;
import io.github.ahia010.otd.api.integration.IntegrationRegistrar;
import io.github.ahia010.otd.api.integration.IntegrationStatus;
import io.github.ahia010.otd.api.integration.PluginLookup;
import io.github.ahia010.otd.core.module.ModuleManager;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntegrationManagerTest {

    private final Logger logger = Logger.getLogger("otd-test");

    @Test
    void publishesRegistrarAsAModuleOwnedServiceAndClosesWithRuntime() {
        ModuleManager modules = new ModuleManager();
        IntegrationManager integrations = new IntegrationManager();

        modules.register(integrations);
        assertEquals(List.of("otd:integrations"), modules.initializeAll());
        assertSame(integrations, modules.service(IntegrationRegistrar.class).orElseThrow());

        modules.close();

        assertTrue(modules.service(IntegrationRegistrar.class).isEmpty());
        assertThrows(
                IllegalStateException.class,
                () -> integrations.register(provider("otd:after-close", 0, true, new ArrayList<>()))
        );
    }

    @Test
    void unavailableOptionalProviderIsSkippedWithoutFailingCore() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(provider("otd:mythicmobs", 10, false, calls));

        List<IntegrationStatus> results = manager.enableAvailable(context());

        assertEquals(1, results.size());
        assertEquals(IntegrationStatus.State.NOT_AVAILABLE, results.getFirst().state());
        assertTrue(calls.isEmpty());
        assertEquals(0, manager.activeCount());
    }

    @Test
    void providersEnableByPriorityAndDisableInReverseOrder() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(provider("otd:late", 1, true, calls));
        manager.register(provider("otd:early", 20, true, calls));
        manager.register(provider("otd:middle", 10, true, calls));

        manager.enableAvailable(context());
        manager.close();

        assertEquals(
                List.of("enable:otd:early", "enable:otd:middle", "enable:otd:late",
                        "disable:otd:late", "disable:otd:middle", "disable:otd:early"),
                calls
        );
        assertEquals(0, manager.activeCount());
    }

    @Test
    void providerFailureIsIsolatedAndOtherProvidersStillEnable() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(new IntegrationProvider() {
            @Override
            public String id() {
                return "otd:broken";
            }

            @Override
            public void enable(IntegrationContext context) {
                calls.add("enable:otd:broken");
                throw new IllegalStateException("broken test provider");
            }

            @Override
            public void disable() {
                calls.add("rollback:otd:broken");
            }
        });
        manager.register(provider("otd:healthy", 0, true, calls));

        List<IntegrationStatus> results = manager.enableAvailable(context());

        assertEquals(2, results.size());
        assertEquals(IntegrationStatus.State.FAILED, results.getFirst().state());
        assertEquals(IntegrationStatus.State.ENABLED, results.getLast().state());
        assertEquals(1, manager.activeCount());
        assertTrue(calls.contains("enable:otd:healthy"));
        manager.close();
    }

    @Test
    void providerRegisteredAfterStartupIsEnabledImmediately() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();
        manager.enableAvailable(context());

        manager.register(provider("otd:late", 0, true, calls));

        assertEquals(List.of("enable:otd:late"), calls);
        assertEquals(1, manager.activeCount());
    }

    @Test
    void retriesProviderWhenOptionalDependencyBecomesAvailable() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();
        boolean[] available = {false};

        IntegrationProvider provider = new IntegrationProvider() {
            @Override
            public String id() {
                return "otd:late-dependency";
            }

            @Override
            public boolean isAvailable(IntegrationContext context) {
                return available[0];
            }

            @Override
            public void enable(IntegrationContext context) {
                calls.add("enable:otd:late-dependency");
            }

            @Override
            public void disable() {
                calls.add("disable:otd:late-dependency");
            }
        };

        manager.register(provider);
        List<IntegrationStatus> startup = manager.enableAvailable(context());
        assertEquals(IntegrationStatus.State.NOT_AVAILABLE, startup.getFirst().state());
        assertTrue(calls.isEmpty());

        available[0] = true;
        List<IntegrationStatus> refreshed = manager.refreshAvailable();

        assertEquals(1, refreshed.size());
        assertEquals(IntegrationStatus.State.ENABLED, refreshed.getFirst().state());
        assertEquals(List.of("enable:otd:late-dependency"), calls);
        assertEquals(1, manager.activeCount());
        manager.close();
    }

    @Test
    void unregisterDisablesActiveProviderImmediately() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(provider("otd:test", 0, true, calls));
        manager.enableAvailable(context());
        manager.unregister("otd:test");

        assertEquals(List.of("enable:otd:test", "disable:otd:test"), calls);
        assertEquals(0, manager.activeCount());
        assertEquals(0, manager.registeredCount());
        assertEquals(IntegrationStatus.State.DISABLED, manager.statuses().getLast().state());
    }

    @Test
    void canRegisterSameIdAgainAfterPreviousProviderIsUnregistered() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(provider("otd:reloadable", 0, true, calls));
        manager.enableAvailable(context());
        manager.unregister("otd:reloadable");
        manager.register(provider("otd:reloadable", 0, true, calls));

        assertEquals(
                List.of("enable:otd:reloadable", "disable:otd:reloadable", "enable:otd:reloadable"),
                calls
        );
        assertEquals(1, manager.activeCount());
        manager.close();
    }

    @Test
    void unregisterBeforeActivationPreventsProviderFromStarting() {
        IntegrationManager manager = new IntegrationManager();
        List<String> calls = new ArrayList<>();

        manager.register(provider("otd:test", 0, true, calls));
        manager.unregister("otd:test");
        manager.enableAvailable(context());

        assertTrue(calls.isEmpty());
        assertEquals(0, manager.activeCount());
        assertEquals(0, manager.registeredCount());
    }

    @Test
    void rejectsDuplicateRegistrations() {
        IntegrationManager manager = new IntegrationManager();
        manager.register(provider("otd:test", 0, true, new ArrayList<>()));

        assertThrows(
                IllegalStateException.class,
                () -> manager.register(provider("otd:test", 0, true, new ArrayList<>()))
        );
    }

    @Test
    void closeIsIdempotent() {
        IntegrationManager manager = new IntegrationManager();

        manager.close();
        manager.close();

        assertEquals(0, manager.activeCount());
        assertThrows(
                IllegalStateException.class,
                () -> manager.register(provider("otd:after-close", 0, true, new ArrayList<>()))
        );
    }

    private IntegrationContext context() {
        PluginLookup plugins = new PluginLookup() {
            @Override
            public boolean isEnabled(String pluginName) {
                return false;
            }

            @Override
            public Optional<Object> findPlugin(String pluginName) {
                return Optional.empty();
            }
        };
        return new IntegrationContext("26.3", Path.of("."), plugins, logger);
    }

    private static IntegrationProvider provider(
            String id,
            int priority,
            boolean available,
            List<String> calls
    ) {
        return new IntegrationProvider() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public int priority() {
                return priority;
            }

            @Override
            public boolean isAvailable(IntegrationContext context) {
                return available;
            }

            @Override
            public void enable(IntegrationContext context) {
                calls.add("enable:" + id);
            }

            @Override
            public void disable() {
                calls.add("disable:" + id);
            }
        };
    }
}
