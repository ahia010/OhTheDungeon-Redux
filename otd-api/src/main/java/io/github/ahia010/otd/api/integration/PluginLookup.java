package io.github.ahia010.otd.api.integration;

import java.util.Optional;

/**
 * Platform-neutral access to installed server plugins.
 *
 * <p>The API exposes plugin instances as Object so the core does not link
 * against Bukkit or any third-party plugin API. An optional integration may
 * cast the instance only after confirming that its dependency is enabled.</p>
 */
public interface PluginLookup {

    boolean isEnabled(String pluginName);

    Optional<Object> findPlugin(String pluginName);

    default <T> Optional<T> findPlugin(String pluginName, Class<T> expectedType) {
        return findPlugin(pluginName)
                .filter(expectedType::isInstance)
                .map(expectedType::cast);
    }
}
