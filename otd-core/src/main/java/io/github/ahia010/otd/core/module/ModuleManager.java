package io.github.ahia010.otd.core.module;

import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.ModuleLifecycleException;
import io.github.ahia010.otd.api.module.OtdModule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates, initializes and shuts down platform-neutral OTD modules.
 *
 * <p>Modules are registered by the composition root before initialization.
 * Their declared dependency graph is validated and topologically sorted before
 * the first module is started. On failure, the partially initialized module
 * and all previously initialized modules are shut down in reverse order.</p>
 *
 * <p>This manager is intended for plugin lifecycle work. Module callbacks run
 * synchronously on the thread that calls {@link #initializeAll()} or
 * {@link #close()}.</p>
 */
public final class ModuleManager implements AutoCloseable {

    private static final Pattern MODULE_ID =
            Pattern.compile("[a-z0-9][a-z0-9._-]*:[a-z0-9][a-z0-9._/-]*");

    private final Map<String, RegisteredModule> modules = new LinkedHashMap<>();
    private final List<RegisteredModule> activeOrder = new ArrayList<>();
    private final Map<Class<?>, ServiceRegistration<?>> services = new HashMap<>();
    private final Map<String, Set<Class<?>>> ownedServices = new HashMap<>();

    private State state = State.CONFIGURING;
    private String initializingModuleId;

    /** Registers a module before initialization begins. */
    public synchronized void register(OtdModule module) {
        Objects.requireNonNull(module, "module");
        ensureConfiguring();

        String id = validateModuleId(module.id(), "module id");
        Set<String> dependencies = Set.copyOf(
                Objects.requireNonNull(module.dependencies(), "module dependencies")
        );
        for (String dependency : dependencies) {
            validateModuleId(dependency, "dependency id");
            if (id.equals(dependency)) {
                throw new IllegalArgumentException("Module " + id + " cannot depend on itself");
            }
        }

        RegisteredModule registration = new RegisteredModule(
                id,
                module,
                dependencies,
                new ModuleContextImpl(id)
        );
        if (modules.putIfAbsent(id, registration) != null) {
            throw new IllegalStateException("A module is already registered with id: " + id);
        }
    }

    /**
     * Initializes all registered modules in dependency order.
     *
     * @return immutable list of module ids in successful initialization order
     */
    public synchronized List<String> initializeAll() {
        ensureConfiguring();
        List<RegisteredModule> order = resolveOrder();
        state = State.INITIALIZING;

        for (RegisteredModule registration : order) {
            initializingModuleId = registration.id;
            try {
                registration.module.initialize(registration.context);
                activeOrder.add(registration);
            } catch (Exception | LinkageError cause) {
                initializingModuleId = null;
                ModuleLifecycleException failure = new ModuleLifecycleException(
                        registration.id,
                        "Failed to initialize OTD module " + registration.id,
                        cause
                );
                stopModule(registration, failure);
                rollbackActiveModules(failure);
                state = State.FAILED;
                throw failure;
            } finally {
                initializingModuleId = null;
            }
        }

        state = State.ACTIVE;
        return activeOrder.stream().map(module -> module.id).toList();
    }

    /** Returns module ids in their original registration order. */
    public synchronized List<String> registeredModuleIds() {
        return List.copyOf(modules.keySet());
    }

    /** Returns module ids in their current initialization order. */
    public synchronized List<String> activeModuleIds() {
        return activeOrder.stream().map(module -> module.id).toList();
    }

    /** Returns a published service to the plugin composition root. */
    public synchronized <T> Optional<T> service(Class<T> serviceType) {
        Objects.requireNonNull(serviceType, "serviceType");
        ServiceRegistration<?> registration = services.get(serviceType);
        if (registration == null) {
            return Optional.empty();
        }
        return Optional.of(serviceType.cast(registration.instance));
    }

    public synchronized boolean isActive() {
        return state == State.ACTIVE;
    }

    public synchronized boolean isClosed() {
        return state == State.CLOSED;
    }

    @Override
    public synchronized void close() {
        if (state == State.CLOSED) {
            return;
        }
        if (state == State.INITIALIZING) {
            throw new IllegalStateException("Cannot close the module manager during initialization");
        }

        state = State.CLOSING;
        ModuleLifecycleException failure = null;
        for (int index = activeOrder.size() - 1; index >= 0; index--) {
            RegisteredModule registration = activeOrder.get(index);
            ModuleLifecycleException moduleFailure = stopModule(registration);
            if (moduleFailure != null) {
                if (failure == null) {
                    failure = moduleFailure;
                } else {
                    failure.addSuppressed(moduleFailure);
                }
            }
        }
        activeOrder.clear();
        services.clear();
        ownedServices.clear();
        state = State.CLOSED;

        if (failure != null) {
            throw failure;
        }
    }

    private List<RegisteredModule> resolveOrder() {
        Map<String, VisitState> visits = new HashMap<>();
        List<String> path = new ArrayList<>();
        List<RegisteredModule> result = new ArrayList<>();

        for (String id : modules.keySet()) {
            visit(id, visits, path, result);
        }
        return List.copyOf(result);
    }

    private void visit(
            String moduleId,
            Map<String, VisitState> visits,
            List<String> path,
            List<RegisteredModule> result
    ) {
        VisitState visitState = visits.get(moduleId);
        if (visitState == VisitState.COMPLETE) {
            return;
        }
        if (visitState == VisitState.VISITING) {
            int cycleStart = path.indexOf(moduleId);
            List<String> cycle = new ArrayList<>(path.subList(cycleStart, path.size()));
            cycle.add(moduleId);
            throw new IllegalStateException("OTD module dependency cycle: " + String.join(" -> ", cycle));
        }

        RegisteredModule registration = modules.get(moduleId);
        if (registration == null) {
            throw new IllegalStateException("Missing OTD module registration: " + moduleId);
        }

        visits.put(moduleId, VisitState.VISITING);
        path.add(moduleId);
        for (String dependency : registration.dependencies.stream().sorted().toList()) {
            if (!modules.containsKey(dependency)) {
                throw new IllegalStateException(
                        "Module " + moduleId + " requires missing module " + dependency
                );
            }
            visit(dependency, visits, path, result);
        }
        path.remove(path.size() - 1);
        visits.put(moduleId, VisitState.COMPLETE);
        result.add(registration);
    }

    private void rollbackActiveModules(ModuleLifecycleException failure) {
        for (int index = activeOrder.size() - 1; index >= 0; index--) {
            stopModule(activeOrder.get(index), failure);
        }
        activeOrder.clear();
        services.clear();
        ownedServices.clear();
    }

    private void stopModule(RegisteredModule registration, ModuleLifecycleException failure) {
        try {
            registration.module.shutdown(registration.context);
        } catch (Exception | LinkageError shutdownFailure) {
            failure.addSuppressed(new ModuleLifecycleException(
                    registration.id,
                    "Failed to roll back OTD module " + registration.id,
                    shutdownFailure
            ));
        } finally {
            activeOrder.remove(registration);
            removeOwnedServices(registration.id);
        }
    }

    private ModuleLifecycleException stopModule(RegisteredModule registration) {
        try {
            registration.module.shutdown(registration.context);
            return null;
        } catch (Exception | LinkageError cause) {
            return new ModuleLifecycleException(
                    registration.id,
                    "Failed to shut down OTD module " + registration.id,
                    cause
            );
        } finally {
            activeOrder.remove(registration);
            removeOwnedServices(registration.id);
        }
    }

    private void removeOwnedServices(String moduleId) {
        Set<Class<?>> serviceTypes = ownedServices.remove(moduleId);
        if (serviceTypes == null) {
            return;
        }
        for (Class<?> serviceType : serviceTypes) {
            ServiceRegistration<?> registration = services.get(serviceType);
            if (registration != null && registration.moduleId.equals(moduleId)) {
                services.remove(serviceType);
            }
        }
    }

    private void ensureConfiguring() {
        if (state != State.CONFIGURING) {
            throw new IllegalStateException("Modules can only be registered before initialization");
        }
    }

    private static String validateModuleId(String id, String fieldName) {
        if (id == null || !MODULE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    fieldName + " must be a lowercase namespaced id, for example otd:configuration"
            );
        }
        return id;
    }

    private enum State {
        CONFIGURING,
        INITIALIZING,
        ACTIVE,
        CLOSING,
        FAILED,
        CLOSED
    }

    private enum VisitState {
        VISITING,
        COMPLETE
    }

    private record RegisteredModule(
            String id,
            OtdModule module,
            Set<String> dependencies,
            ModuleContextImpl context
    ) {
    }

    private record ServiceRegistration<T>(String moduleId, T instance) {
    }

    private final class ModuleContextImpl implements ModuleContext {

        private final String ownerModuleId;

        private ModuleContextImpl(String ownerModuleId) {
            this.ownerModuleId = ownerModuleId;
        }

        @Override
        public String moduleId() {
            return ownerModuleId;
        }

        @Override
        public <T> Optional<T> service(Class<T> serviceType) {
            Objects.requireNonNull(serviceType, "serviceType");
            synchronized (ModuleManager.this) {
                ServiceRegistration<?> registration = services.get(serviceType);
                if (registration == null) {
                    return Optional.empty();
                }
                return Optional.of(serviceType.cast(registration.instance));
            }
        }

        @Override
        public <T> void registerService(Class<T> serviceType, T service) {
            Objects.requireNonNull(serviceType, "serviceType");
            Objects.requireNonNull(service, "service");
            synchronized (ModuleManager.this) {
                if (!ownerModuleId.equals(initializingModuleId)) {
                    throw new IllegalStateException(
                            "Module services can only be published during initialization: " + ownerModuleId
                    );
                }
                if (!serviceType.isInstance(service)) {
                    throw new IllegalArgumentException(
                            "Service instance does not implement contract " + serviceType.getName()
                    );
                }
                ServiceRegistration<?> existing = services.get(serviceType);
                if (existing != null) {
                    throw new IllegalStateException(
                            "Service " + serviceType.getName() + " is already published by " + existing.moduleId
                    );
                }

                services.put(serviceType, new ServiceRegistration<>(ownerModuleId, service));
                ownedServices.computeIfAbsent(ownerModuleId, ignored -> new LinkedHashSet<>())
                        .add(serviceType);
            }
        }

        @Override
        public boolean isModuleActive(String moduleId) {
            if (moduleId == null || moduleId.isBlank()) {
                return false;
            }
            synchronized (ModuleManager.this) {
                return activeOrder.stream().anyMatch(module -> module.id.equals(moduleId));
            }
        }
    }
}
