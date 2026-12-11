package io.github.ahia010.otd.core.integration;

import io.github.ahia010.otd.api.integration.IntegrationContext;
import io.github.ahia010.otd.api.integration.IntegrationProvider;
import io.github.ahia010.otd.api.integration.IntegrationRegistrar;
import io.github.ahia010.otd.api.integration.IntegrationStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;

/**
 * Owns optional integrations independently from the dungeon runtime.
 *
 * <p>Providers are registered during plugin startup, then enabled in stable
 * priority/id order. A provider failure is isolated; active providers are
 * disabled in reverse order on shutdown.</p>
 */
public final class IntegrationManager implements IntegrationRegistrar, AutoCloseable {

    private final Map<String, IntegrationProvider> providers = new LinkedHashMap<>();
    private final List<IntegrationProvider> activeProviders = new ArrayList<>();
    private final List<IntegrationStatus> statuses = new ArrayList<>();

    private boolean activationStarted;
    private boolean closed;
    private IntegrationContext context;

    @Override
    public synchronized void register(IntegrationProvider provider) {
        Objects.requireNonNull(provider, "provider");
        if (closed) {
            throw new IllegalStateException("Integration manager is closed");
        }
        if (activationStarted) {
            throw new IllegalStateException("Integrations have already started; late registration is not supported");
        }

        String id = Objects.requireNonNull(provider.id(), "provider.id()");
        if (id.isBlank()) {
            throw new IllegalArgumentException("integration id must not be blank");
        }

        IntegrationProvider previous = providers.putIfAbsent(id, provider);
        if (previous != null) {
            throw new IllegalStateException("An integration is already registered with id: " + id);
        }
    }

    /**
     * Enables every available provider. This method may only be called once,
     * after plugins have had an opportunity to register their integrations.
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
            String id = provider.id();
            try {
                if (!provider.isAvailable(context)) {
                    statuses.add(new IntegrationStatus(
                            id,
                            IntegrationStatus.State.NOT_AVAILABLE,
                            "Required plugin or capability is unavailable"
                    ));
                    continue;
                }

                provider.enable(context);
                activeProviders.add(provider);
                statuses.add(new IntegrationStatus(
                        id,
                        IntegrationStatus.State.ENABLED,
                        "Enabled"
                ));
            } catch (Exception | LinkageError exception) {
                rollbackFailedProvider(provider, context, exception);
                statuses.add(new IntegrationStatus(
                        id,
                        IntegrationStatus.State.FAILED,
                        exception.getClass().getSimpleName() + ": " + String.valueOf(exception.getMessage())
                ));
                context.logger().log(Level.WARNING, "Optional integration " + id + " failed to enable", exception);
            }
        }

        return List.copyOf(statuses);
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
                if (context != null) {
                    context.logger().log(
                            Level.WARNING,
                            "Optional integration " + provider.id() + " failed to disable",
                            exception
                    );
                }
                statuses.add(new IntegrationStatus(
                        provider.id(),
                        IntegrationStatus.State.FAILED,
                        "Disable failed: " + exception.getClass().getSimpleName()
                ));
            }
        }
        activeProviders.clear();
        providers.clear();
    }

    private void rollbackFailedProvider(
            IntegrationProvider provider,
            IntegrationContext context,
            Throwable originalFailure
    ) {
        try {
            provider.disable();
        } catch (Exception | LinkageError rollbackFailure) {
            originalFailure.addSuppressed(rollbackFailure);
            context.logger().log(
                    Level.WARNING,
                    "Rollback failed for optional integration " + provider.id(),
                    rollbackFailure
            );
        }
    }
}
