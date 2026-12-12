package io.github.ahia010.otd.plugin;

import io.github.ahia010.otd.api.config.ConfigSnapshot;
import io.github.ahia010.otd.api.config.ConfigurationService;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerBlockExecutor;
import io.github.ahia010.otd.platform.paper.block.PaperBattleTowerHoleExecutor;
import io.github.ahia010.otd.platform.paper.event.PaperBattleTowerChestEventPublisher;
import io.github.ahia010.otd.platform.paper.event.PaperBattleTowerGeneratedEventPublisher;
import io.github.ahia010.otd.plugin.compatibility.PaperBattleTowerGeneratedEventBridge;
import io.github.ahia010.otd.platform.paper.spawner.PaperBattleTowerSpawnerLightRuleUpdater;
import io.github.ahia010.otd.platform.paper.spawner.PaperDungeonSpawnerListener;
import io.github.ahia010.otd.platform.paper.spawner.PaperDungeonSpawnerSettings;
import io.github.ahia010.otd.plugin.compatibility.PaperBattleTowerChestEventBridge;
import io.github.ahia010.otd.platform.paper.world.PaperBattleTowerGenerationService;
import io.github.ahia010.otd.platform.paper.world.PaperNaturalDungeonSpawnService;
import io.github.ahia010.otd.platform.paper.world.DefaultPaperNaturalDungeonGeneratorRegistry;
import io.github.ahia010.otd.platform.paper.world.PaperNaturalDungeonGeneratorRegistry;
import io.github.ahia010.otd.platform.paper.world.PaperBattleTowerNaturalGenerator;
import io.github.ahia010.otd.platform.paper.world.PaperNaturalDungeonChunkListener;
import io.github.ahia010.otd.platform.paper.inventory.PaperBattleTowerChestExecutor;
import io.github.ahia010.otd.platform.paper.inventory.PaperBattleTowerLootPopulator;
import io.github.ahia010.otd.platform.paper.spawner.BattleTowerSpawnerMarker;
import io.github.ahia010.otd.platform.paper.spawner.PaperBattleTowerSpawnerExecutor;
import io.github.ahia010.otd.platform.paper.spawner.PaperBattleTowerSpawnerMarker;
import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import io.github.ahia010.otd.platform.paper.world.PaperBattleTowerExecutionService;
import io.github.ahia010.otd.platform.paper.world.PaperBattleTowerInputSampler;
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

import java.util.Map;
import java.util.SplittableRandom;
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
    private PaperBattleTowerWorldSettings battleTowerWorldSettings;
    private PaperBattleTowerInputSampler battleTowerInputSampler;
    private PaperBattleTowerExecutionService battleTowerExecutionService;
    private PaperBattleTowerGenerationService battleTowerGenerationService;
    private PaperNaturalDungeonSpawnService naturalDungeonSpawnService;
    private PaperNaturalDungeonGeneratorRegistry naturalDungeonGenerators;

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

        // 从新配置服务读取不可变世界配置快照；首次运行时使用与旧版相同的 BattleTower 默认值。
        ConfigurationService configurationService = runtime.modules()
                .service(ConfigurationService.class)
                .orElseThrow(() -> new IllegalStateException("ConfigurationService was not published"));
        ConfigSnapshot worldConfig = configurationService
                .load(PaperWorldConfigRepository.CONFIG_ID, LegacyWorldConfigMigrations.CURRENT_VERSION)
                .orElseGet(() -> new ConfigSnapshot(
                        PaperWorldConfigRepository.CONFIG_ID,
                        LegacyWorldConfigMigrations.CURRENT_VERSION,
                        Map.of("dict", Map.of())
                ));
        battleTowerWorldSettings = new PaperBattleTowerWorldSettings(worldConfig);
        PaperDungeonSpawnerSettings dungeonSpawnerSettings = new PaperDungeonSpawnerSettings(worldConfig);
        battleTowerInputSampler = new PaperBattleTowerInputSampler();

        // 组装 BattleTower Paper 执行链，并通过 Bukkit 服务注册表向自然生成调度器公开调用入口。
        BattleTowerSpawnerMarker spawnerMarker = new PaperBattleTowerSpawnerMarker(
                this, battleTowerWorldSettings, new SplittableRandom(), true,
                new PaperBattleTowerSpawnerLightRuleUpdater()
        );
        PaperBattleTowerChestExecutor chestExecutor = new PaperBattleTowerChestExecutor(
                new PaperBattleTowerLootPopulator(battleTowerWorldSettings),
                new PaperBattleTowerChestEventBridge(
                        new PaperBattleTowerChestEventPublisher(getServer().getPluginManager()),
                        getServer().getPluginManager()
                )
        );
        battleTowerExecutionService = new PaperBattleTowerExecutionService(
                new PaperBattleTowerBlockExecutor(),
                new PaperBattleTowerHoleExecutor(),
                new PaperBattleTowerSpawnerExecutor(this, spawnerMarker),
                chestExecutor
        );

        battleTowerGenerationService = new PaperBattleTowerGenerationService(
                this, battleTowerWorldSettings, battleTowerInputSampler, battleTowerExecutionService,
                new PaperBattleTowerGeneratedEventBridge(
                        new PaperBattleTowerGeneratedEventPublisher(getServer().getPluginManager()),
                        getServer().getPluginManager()
                )
        );
        getServer().getServicesManager().register(
                PaperBattleTowerGenerationService.class,
                battleTowerGenerationService,
                this,
                ServicePriority.Normal
        );

        // 注册已经完成垂直迁移的 BattleTower 执行器；未迁移生成器不会注册占位实现。
        naturalDungeonGenerators = new DefaultPaperNaturalDungeonGeneratorRegistry();
        naturalDungeonGenerators.register(new PaperBattleTowerNaturalGenerator(battleTowerGenerationService));
        getServer().getServicesManager().register(
                PaperNaturalDungeonGeneratorRegistry.class,
                naturalDungeonGenerators,
                this,
                ServicePriority.Normal
        );

        // 统一自然生成入口：未注册的候选返回 UNHANDLED，由调用方保留旧执行器兼容路径。
        naturalDungeonSpawnService = new PaperNaturalDungeonSpawnService(
                battleTowerWorldSettings, naturalDungeonGenerators
        );
        getServer().getServicesManager().register(
                PaperNaturalDungeonSpawnService.class,
                naturalDungeonSpawnService,
                this,
                ServicePriority.Normal
        );

        // 注册共享刷怪笼生命周期监听器，恢复旧版 SpawnerListener 的配置化行为。
        getServer().getPluginManager().registerEvents(
                new PaperDungeonSpawnerListener(this, dungeonSpawnerSettings,
                        new PaperBattleTowerSpawnerLightRuleUpdater()), this
        );

        // 与旧版 DLDWorldListener 一样，在 ChunkPopulateEvent LOW 阶段执行自然生成。
        getServer().getPluginManager().registerEvents(
                new PaperNaturalDungeonChunkListener(this, naturalDungeonSpawnService), this
        );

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
            if (naturalDungeonGenerators != null) {
                naturalDungeonGenerators.clear();
            }
        }

        if (worldTaskQueue != null) {
            worldTaskQueue.close();
        }
        if (taskDispatcher != null) {
            taskDispatcher.close();
        }
    }
}
