package io.github.ahia010.otd.api.integration;

import java.util.Objects;

/**
 * Immutable outcome of one optional integration activation attempt.
 */
public record IntegrationStatus(String integrationId, State state, String detail) {

    public IntegrationStatus {
        if (integrationId == null || integrationId.isBlank()) {
            throw new IllegalArgumentException("integrationId must not be blank");
        }
        Objects.requireNonNull(state, "state");
        detail = detail == null ? "" : detail;
    }

    public enum State {
        ENABLED,
        NOT_AVAILABLE,
        FAILED,
        DISABLED
    }
}
