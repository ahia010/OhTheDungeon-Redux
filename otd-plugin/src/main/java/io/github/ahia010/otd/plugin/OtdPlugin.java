package io.github.ahia010.otd.plugin;

import io.github.ahia010.otd.api.integration.IntegrationContext;
import io.github.ahia010.otd.api.integration.IntegrationRegistrar;
import io.github.ahia010.otd.api.integration.IntegrationStatus;
import io.github.ahia010.otd.core.DungeonRuntime;
import io.github.ahia010.otd.core.integration.IntegrationManager;
import io.github.ahia010.otd.config.LegacyWorldConfigMigrations;
import io.github.ahia010.otd.config.module.ConfigModule;
import io.github.ahia010.otd.generator.module.GeneratorModule;
import io.github.ahia010.otd.platform.paper.config.PaperWorldConfigRepository;
import io.github.ahia010.otd.platform.paper.integration.PaperPluginLookup;
import io.github.ahia010.otd.platform.paper.task.PaperTaskDispatcher;
import io.github.ahia010.otd.platform.paper.task.PaperWorldTaskQueue;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * New plugin composition root. Feature parity is intentionally not claimed yet:
 * the legacy entry point and feature set remain available through the Maven build
 * until their staged migration is complete.
 */
public final class OtdPlugin extends JavaPlugin {

    private DungeonRuntime runtime;
    private PaperTaskDispatcher taskDispatcher;
    private PaperWorldTaskQueue worldTaskQueue;
    private IntegrationManager integrationManager;

    @Override
    public void onEnable() {
        runtime = new DungeonRuntime();
        taskDispatcher = new PaperTaskDispatcher(this);
        worldTaskQueue = new PaperWorldTaskQueue(this);

        runtime.modules().register(new ConfigModule(
                new PaperWorldConfigRepository(getDataFolder().toPath()),
                LegacyWorldConfigMigrations.registry()
        ));
        runtime.modules().register(new GeneratorModule());
        integrationManager = new IntegrationManager();
        runtime.modules().register(integrationManager);
        runtime.modules().initializeAll();

        // Expose the module-owned service to independent adapter plugins before
        // their onEnable methods run. Provider activation remains delayed one tick.
        IntegrationRegistrar registrar = runtime.modules()
                .service(IntegrationRegistrar.class)
                .orElseThrow(() -> new IllegalStateException("IntegrationRegistrar was not published"));

        IntegrationContext integrationContext = new IntegrationContext(
                getServer().getMinecraftVersion(),
                getDataFolder().toPath(),
                new PaperPluginLookup(getServer().getPluginManager()),
                getLogger()
        );

        getServer().getServicesManager().register(
                IntegrationRegistrar.class,
                registrar,
                this,
                ServicePriority.Normal
        );

        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onPluginEnable(PluginEnableEvent event) {
                for (IntegrationStatus status : integrationManager.refreshAvailable()) {
                    getLogger().info("Integration " + status.integrationId() + ": "
                            + status.state() + " (" + status.detail() + ")");
                }
            }
        }, this);
        getServer().getScheduler().runTask(this, () -> {
            try {
                for (IntegrationStatus status : integrationManager.enableAvailable(integrationContext)) {
                    getLogger().info("Integration " + status.integrationId() + ": "
                            + status.state() + " (" + status.detail() + ")");
                }
            } catch (Exception exception) {
                getLogger().log(Level.SEVERE, "Failed to start optional integrations", exception);
            }
        });

        getLogger().info("OTD architecture foundation enabled; legacy feature migration is in progress.");
    }

    @Override
    public void onDisable() {
        try {
            if (runtime != null) {
                runtime.close();
            }
        } catch (RuntimeException exception) {
            getLogger().log(Level.SEVERE, "Failed to close OTD runtime modules", exception);
        } finally {
            getServer().getServicesManager().unregisterAll(this);
        }

        if (worldTaskQueue != null) {
            worldTaskQueue.close();
        }
        if (taskDispatcher != null) {
            taskDispatcher.close();
        }
    }
}
