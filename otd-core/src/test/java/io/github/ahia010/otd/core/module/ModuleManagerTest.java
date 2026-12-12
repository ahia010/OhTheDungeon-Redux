package io.github.ahia010.otd.core.module;

import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.ModuleLifecycleException;
import io.github.ahia010.otd.api.module.OtdModule;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleManagerTest {

    @Test
    void initializesModulesInDependencyOrder() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();

        manager.register(module("otd:ui", Set.of("otd:dungeon"), events));
        manager.register(module("otd:dungeon", Set.of("otd:api"), events));
        manager.register(module("otd:api", Set.of(), events));

        assertEquals(
                List.of("otd:api", "otd:dungeon", "otd:ui"),
                manager.initializeAll()
        );
        assertEquals(events, manager.activeModuleIds());
        assertTrue(manager.isActive());
        manager.close();
    }

    @Test
    void missingDependencyIsDetectedBeforeAnyModuleStarts() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        manager.register(module("otd:ui", Set.of("otd:missing"), events));

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                manager::initializeAll
        );

        assertTrue(failure.getMessage().contains("otd:missing"));
        assertTrue(events.isEmpty());
        assertTrue(manager.activeModuleIds().isEmpty());
    }

    @Test
    void dependencyCycleIsDetectedBeforeAnyModuleStarts() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        manager.register(module("otd:alpha", Set.of("otd:beta"), events));
        manager.register(module("otd:beta", Set.of("otd:alpha"), events));

        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                manager::initializeAll
        );

        assertTrue(failure.getMessage().contains("otd:alpha"));
        assertTrue(failure.getMessage().contains("otd:beta"));
        assertTrue(events.isEmpty());
    }

    @Test
    void initializationFailureDisablesPartialModuleAndRollsBackDependencies() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        AtomicReference<ModuleContext> foundationContext = new AtomicReference<>();
        TimeService timeService = () -> "ready";

        manager.register(new TestModule(
                "otd:foundation",
                Set.of(),
                context -> {
                    foundationContext.set(context);
                    context.registerService(TimeService.class, timeService);
                    events.add("start:foundation");
                },
                context -> events.add("stop:foundation")
        ));
        manager.register(new TestModule(
                "otd:consumer",
                Set.of("otd:foundation"),
                context -> {
                    assertTrue(context.isModuleActive("otd:foundation"));
                    assertEquals(Optional.of(timeService), context.service(TimeService.class));
                    events.add("start:consumer");
                    throw new IllegalStateException("simulated startup failure");
                },
                context -> events.add("stop:consumer")
        ));

        ModuleLifecycleException failure = assertThrows(
                ModuleLifecycleException.class,
                manager::initializeAll
        );

        assertEquals("otd:consumer", failure.moduleId());
        assertEquals(
                List.of(
                        "start:foundation",
                        "start:consumer",
                        "stop:consumer",
                        "stop:foundation"
                ),
                events
        );
        assertTrue(foundationContext.get().service(TimeService.class).isEmpty());
        assertFalse(foundationContext.get().isModuleActive("otd:foundation"));
        assertTrue(manager.activeModuleIds().isEmpty());
        assertFalse(manager.isActive());
    }

    @Test
    void shutdownRunsInReverseOrderAndServicesRemainVisibleToDependants() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        AtomicReference<ModuleContext> foundationContext = new AtomicReference<>();
        TimeService timeService = () -> "ready";

        manager.register(new TestModule(
                "otd:consumer",
                Set.of("otd:foundation"),
                context -> {
                    assertEquals(Optional.of(timeService), context.service(TimeService.class));
                    events.add("start:consumer");
                },
                context -> {
                    assertEquals(Optional.of(timeService), context.service(TimeService.class));
                    events.add("stop:consumer");
                }
        ));
        manager.register(new TestModule(
                "otd:foundation",
                Set.of(),
                context -> {
                    foundationContext.set(context);
                    context.registerService(TimeService.class, timeService);
                    events.add("start:foundation");
                },
                context -> events.add("stop:foundation")
        ));

        manager.initializeAll();
        manager.close();
        manager.close();

        assertEquals(
                List.of(
                        "start:foundation",
                        "start:consumer",
                        "stop:consumer",
                        "stop:foundation"
                ),
                events
        );
        assertTrue(manager.isClosed());
        assertTrue(foundationContext.get().service(TimeService.class).isEmpty());
    }

    @Test
    void duplicateServiceContractFailsAndRollsBackEarlierModules() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        manager.register(new TestModule(
                "otd:first",
                Set.of(),
                context -> context.registerService(TimeService.class, () -> "first"),
                context -> events.add("stop:first")
        ));
        manager.register(new TestModule(
                "otd:second",
                Set.of("otd:first"),
                context -> context.registerService(TimeService.class, () -> "second"),
                context -> events.add("stop:second")
        ));

        assertThrows(ModuleLifecycleException.class, manager::initializeAll);
        assertEquals(List.of("stop:second", "stop:first"), events);
        assertTrue(manager.activeModuleIds().isEmpty());
    }

    @Test
    void shutdownFailureDoesNotPreventOtherModulesFromClosing() {
        ModuleManager manager = new ModuleManager();
        List<String> events = new ArrayList<>();
        AtomicReference<ModuleContext> foundationContext = new AtomicReference<>();
        TimeService timeService = () -> "ready";

        manager.register(new TestModule(
                "otd:consumer",
                Set.of("otd:foundation"),
                context -> {
                    assertTrue(context.service(TimeService.class).isPresent());
                },
                context -> {
                    events.add("stop:consumer");
                }
        ));
        manager.register(new TestModule(
                "otd:foundation",
                Set.of(),
                context -> {
                    foundationContext.set(context);
                    context.registerService(TimeService.class, timeService);
                },
                context -> {
                    events.add("stop:foundation");
                    throw new IllegalStateException("simulated shutdown failure");
                }
        ));

        manager.initializeAll();
        ModuleLifecycleException failure = assertThrows(
                ModuleLifecycleException.class,
                manager::close
        );

        assertEquals("otd:foundation", failure.moduleId());
        assertEquals(List.of("stop:consumer", "stop:foundation"), events);
        assertTrue(manager.isClosed());
        assertTrue(foundationContext.get().service(TimeService.class).isEmpty());
    }

    private static TestModule module(
            String id,
            Set<String> dependencies,
            List<String> events
    ) {
        return new TestModule(
                id,
                dependencies,
                context -> events.add(id),
                context -> events.add("stop:" + id)
        );
    }

    private static final class TestModule implements OtdModule {

        private final String id;
        private final Set<String> dependencies;
        private final Consumer<ModuleContext> initializer;
        private final Consumer<ModuleContext> shutdown;

        private TestModule(
                String id,
                Set<String> dependencies,
                Consumer<ModuleContext> initializer,
                Consumer<ModuleContext> shutdown
        ) {
            this.id = id;
            this.dependencies = dependencies;
            this.initializer = initializer;
            this.shutdown = shutdown;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Set<String> dependencies() {
            return dependencies;
        }

        @Override
        public void initialize(ModuleContext context) {
            initializer.accept(context);
        }

        @Override
        public void shutdown(ModuleContext context) {
            shutdown.accept(context);
        }
    }

    @FunctionalInterface
    private interface TimeService {
        String status();
    }
}
