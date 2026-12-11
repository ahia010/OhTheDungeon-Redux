package io.github.ahia010.otd.platform.paper.integration;

import io.github.ahia010.otd.api.integration.PluginLookup;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.Objects;
import java.util.Optional;

/**
 * Bukkit/Paper implementation of the platform-neutral plugin lookup API.
 */
public final class PaperPluginLookup implements PluginLookup {

    private final PluginManager pluginManager;

    public PaperPluginLookup(PluginManager pluginManager) {
        this.pluginManager = Objects.requireNonNull(pluginManager, "pluginManager");
    }

    @Override
    public boolean isEnabled(String pluginName) {
        Plugin plugin = pluginManager.getPlugin(pluginName);
        return plugin != null && plugin.isEnabled();
    }

    @Override
    public Optional<Object> findPlugin(String pluginName) {
        return Optional.ofNullable(pluginManager.getPlugin(pluginName));
    }
}
