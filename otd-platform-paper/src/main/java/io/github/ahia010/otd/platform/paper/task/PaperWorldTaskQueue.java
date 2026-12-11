package io.github.ahia010.otd.platform.paper.task;

import io.github.ahia010.otd.api.task.TaskHandle;
import io.github.ahia010.otd.core.execution.BoundedTaskQueue;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;

/**
 * Tick-budgeted owner for Paper/Purpur world mutation actions.
 *
 * <p>Submit only work that is safe to run on the server thread, such as applying
 * a prepared structure piece. CPU-only planning should happen before submission.
 * The queue rejects excess work instead of allowing unbounded tick spikes.</p>
 */
public final class PaperWorldTaskQueue implements AutoCloseable {

    public static final int DEFAULT_CAPACITY = 8_192;
    public static final int DEFAULT_PER_TICK_BUDGET = 128;

    private final Plugin plugin;
    private final BoundedTaskQueue queue;
    private final BukkitTask ticker;

    public PaperWorldTaskQueue(Plugin plugin) {
        this(plugin, DEFAULT_CAPACITY, DEFAULT_PER_TICK_BUDGET);
    }

    public PaperWorldTaskQueue(Plugin plugin, int capacity, int perTickBudget) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.queue = new BoundedTaskQueue(capacity, perTickBudget, throwable ->
                this.plugin.getLogger().severe(
                        "A queued world task failed: " + throwable.getClass().getSimpleName()
                                + ": " + throwable.getMessage()
                )
        );
        this.ticker = plugin.getServer().getScheduler().runTaskTimer(
                plugin,
                queue::drain,
                1L,
                1L
        );
    }

    /**
     * Submits one main-thread world action.
     *
     * @throws RejectedExecutionException when the queue is full or closed
     */
    public TaskHandle submit(Runnable worldAction) {
        return queue.submit(worldAction);
    }

    public BoundedTaskQueue.QueueStats stats() {
        return queue.stats();
    }

    @Override
    public void close() {
        ticker.cancel();
        queue.close();
    }
}
