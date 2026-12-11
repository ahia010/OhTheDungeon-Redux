package io.github.ahia010.otd.plugin;

import io.github.ahia010.otd.core.DungeonRuntime;
import io.github.ahia010.otd.platform.paper.task.PaperTaskDispatcher;
import io.github.ahia010.otd.platform.paper.task.PaperWorldTaskQueue;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * New plugin composition root. Feature parity is intentionally not claimed yet:
 * the legacy entry point and feature set remain available through the Maven build
 * until their staged migration is complete.
 */
public final class OtdPlugin extends JavaPlugin {

    private DungeonRuntime runtime;
    private PaperTaskDispatcher taskDispatcher;
    private PaperWorldTaskQueue worldTaskQueue;

    @Override
    public void onEnable() {
        runtime = new DungeonRuntime();
        taskDispatcher = new PaperTaskDispatcher(this);
        worldTaskQueue = new PaperWorldTaskQueue(this);
        getLogger().info("OTD architecture foundation enabled; legacy feature migration is in progress.");
    }

    @Override
    public void onDisable() {
        if (worldTaskQueue != null) {
            worldTaskQueue.close();
        }
        if (taskDispatcher != null) {
            taskDispatcher.close();
        }
        if (runtime != null) {
            runtime.close();
        }
    }
}
