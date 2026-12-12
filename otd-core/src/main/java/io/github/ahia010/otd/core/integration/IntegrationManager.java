package io.github.ahia010.otd.core.integration;

import io.github.ahia010.otd.api.integration.IntegrationContext;
import io.github.ahia010.otd.api.integration.IntegrationProvider;
import io.github.ahia010.otd.api.integration.IntegrationRegistrar;
import io.github.ahia010.otd.api.integration.IntegrationStatus;
import io.github.ahia010.otd.api.module.ModuleContext;
import io.github.ahia010.otd.api.module.OtdModule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;

/**
 * Owns optional integrations independently from the dungeon runtime.
 *
 * <p>Providers registered before activation are enabled in stable priority/id
 * order. Providers registered later are activated immediately, which supports
 * optional adapter plugins loaded after OTD. Unregistering a provider releases
 * its resources immediately. Shutdown disables remaining providers in reverse
 * activation order.</p>
 */
public final class IntegrationManager implements IntegrationRegistrar, AutoCloseable, OtdModule {

    private final Map<String, IntegrationProvider> providers = new LinkedHashMap<>();
    private final List<IntegrationProvider> activeProviders = new ArrayList<>();
    private final List<IntegrationStatus> statuses = new ArrayList<>();
    private final Set<String> unavailableProviderIds = new LinkedHashSet<>();

    private boolean activationStarted;
    private boolean closed;
    private IntegrationContext context;

    @Override
    public String id() {
        return "otd:integrations";
    }

    @Override
    public void initialize(ModuleContext context) {
        Objects.requireNonNull(context, "context")
                .registerService(IntegrationRegistrar.class, this);
    }

    @Override
    public void shutdown(ModuleContext context) {
        close();
    }

    @Override
    public synchronized void register(IntegrationProvider provider) {
        Objects.requireNonNull(provider, "provider");
        if (closed) {
            throw new IllegalStateException("Integration manager is closed");
        }

        String id = Objects.requireNonNull(provider.id(), "provider.id()");
        if (id.isBlank()) {
            throw new IllegalArgumentException("integration id must not be blank");
        }

        IntegrationProvider previous = providers.putIfAbsent(id, provider);
        if (previous != null) {
            throw new IllegalStateException("An integration is already registered with id: " + id);
        }

        if (activationStarted) {
            activateProvider(provider);
        }
    }

    @Override
    public synchronized void unregister(String integrationId) {
        if (integrationId == null || integrationId.isBlank()) {
            throw new IllegalArgumentException("integrationId must not be blank");
        }
        IntegrationProvider provider = providers.remove(integrationId);
        unavailableProviderIds.remove(integrationId);
        if (provider == null) {
            return;
        }

        if (activeProviders.remove(provider)) {
            try {
                provider.disable();
                statuses.add(new IntegrationStatus(
                        integrationId,
                        IntegrationStatus.State.DISABLED,
                        "Unregistered and disabled"
                ));
            } catch (Exception | LinkageError exception) {
                logFailure("Optional integration " + integrationId + " failed to disable during unregister",
                        exception);
                statuses.add(new IntegrationStatus(
                        integrationId,
                        IntegrationStatus.State.FAILED,
                        "Unregister disable failed: " + exception.getClass().getSimpleName()
                ));
            }
        } else {
            statuses.add(new IntegrationStatus(
                    integrationId,
                    IntegrationStatus.State.DISABLED,
                    "Unregistered before activation"
            ));
        }
    }

    /**
     * Enables providers that were registered before activation. This method
     * may only be called once.
     */
    public synchronized List<IntegrationStatus> enableAvailable(IntegrationContext context) {
        Objects.requireNonNull(context, "context");
        if (closed) {
            throw new IllegalStateException("Integration manager is closed");
        }
        if (activationStarted) {
            throw new IllegalStateException("Integration activation has already started");
        }

        activationStarted = true;
        this.context = context;

        List<IntegrationProvider> ordered = providers.values().stream()
                .sorted(
                        Comparator.comparingInt(IntegrationProvider::priority)
                                .reversed()
                                .thenComparing(IntegrationProvider::id)
                )
                .toList();

        for (IntegrationProvider provider : ordered) {
            activateProvider(provider);
        }
        return List.copyOf(statuses);
    }

    /**
     * Retries providers that previously reported NOT_AVAILABLE. The Paper
     * adapter calls this when another plugin becomes enabled.
     *
     * @return statuses created by this refresh attempt
     */
    public synchronized List<IntegrationStatus> refreshAvailable() {
        if (closed || !activationStarted || context == null || unavailableProviderIds.isEmpty()) {
            return List.of();
        }

        int initialStatusCount = statuses.size();
        List<IntegrationProvider> candidates = unavailableProviderIds.stream()
                .map(providers::get)
                .filter(Objects::nonNull)
                .toList();

        for (IntegrationProvider provider : candidates) {
            activateProvider(provider);
        }
        return List.copyOf(statuses.subList(initialStatusCount, statuses.size()));
    }

    public synchronized List<IntegrationStatus> statuses() {
        return List.copyOf(statuses);
    }

    public synchronized int registeredCount() {
        return providers.size();
    }

    public synchronized int activeCount() {
        return activeProviders.size();
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;

        for (int index = activeProviders.size() - 1; index >= 0; index--) {
            IntegrationProvider provider = activeProviders.get(index);
            try {
                provider.disable();
                statuses.add(new IntegrationStatus(
                        provider.id(),
                        IntegrationStatus.State.DISABLED,
                        "Disabled"
                ));
            } catch (Exception | LinkageError exception) {
                logFailure("Optional integration " + provider.id() + " failed to disable", exception);
                statuses.add(new IntegrationStatus(
                        provider.id(),
                        IntegrationStatus.State.FAILED,
                        "Disable failed: " + exception.getClass().getSimpleName()
                ));
            }
        }
        activeProviders.clear();
        unavailableProviderIds.clear();
        providers.clear();
    }

    private void activateProvider(IntegrationProvider provider) {
        String id = provider.id();
        try {
            if (!provider.isAvailable(context)) {
                unavailableProviderIds.add(id);
                statuses.add(new IntegrationStatus(
                        id,
                        IntegrationStatus.State.NOT_AVAILABLE,
                        "Required plugin or capability is unavailable"
                ));
                return;
            }

            unavailableProviderIds.remove(id);
            provider.enable(context);
            activeProviders.add(provider);
            statuses.add(new IntegrationStatus(
                    id,
                    IntegrationStatus.State.ENABLED,
                    "Enabled"
            ));
        } catch (Exception | LinkageError exception) {
            unavailableProviderIds.remove(id);
            rollbackFailedProvider(provider, exception);
            statuses.add(new IntegrationStatus(
                    id,
                    IntegrationStatus.State.FAILED,
                    exception.getClass().getSimpleName() + ": " + String.valueOf(exception.getMessage())
            ));
            logFailure("Optional integration " + id + " failed to enable", exception);
        }
    }

    private void rollbackFailedProvider(IntegrationProvider provider, Throwable originalFailure) {
        try {
            provider.disable();
        } catch (Exception | LinkageError rollbackFailure) {
            originalFailure.addSuppressed(rollbackFailure);
            logFailure("Rollback failed for optional integration " + provider.id(), rollbackFailure);
        }
    }

    private void logFailure(String message, Throwable throwable) {
        if (context != null) {
            context.logger().log(Level.WARNING, message, throwable);
        }
    }
}
