package io.github.ahia010.otd.api.integration;

import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Limited context supplied to optional integration providers.
 */
public record IntegrationContext(
        String serverVersion,
        Path dataDirectory,
        PluginLookup plugins,
        Logger logger
) {
    public IntegrationContext {
        if (serverVersion == null || serverVersion.isBlank()) {
            throw new IllegalArgumentException("serverVersion must not be blank");
        }
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        Objects.requireNonNull(plugins, "plugins");
        Objects.requireNonNull(logger, "logger");
    }
}
