package io.github.ahia010.otd.platform.paper.task;

import io.github.ahia010.otd.api.task.TaskDispatcher;
import io.github.ahia010.otd.api.task.TaskHandle;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Paper/Purpur scheduler adapter. World access must only happen in actions
 * submitted to the main-thread method.
 */
public final class PaperTaskDispatcher implements TaskDispatcher {

    private final Plugin plugin;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final Set<PaperTaskHandle> activeTasks = ConcurrentHashMap.newKeySet();

    public PaperTaskDispatcher(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @Override
    public TaskHandle executeOnMainThread(Runnable action) {
        return submit(action, false);
    }

    @Override
    public TaskHandle executeAsync(Runnable action) {
        return submit(action, true);
    }

    @Override
    public boolean isMainThread() {
        return Bukkit.isPrimaryThread();
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (PaperTaskHandle task : Set.copyOf(activeTasks)) {
            task.cancel();
        }
        activeTasks.clear();
    }

    private TaskHandle submit(Runnable action, boolean asynchronous) {
        Objects.requireNonNull(action, "action");
        if (closed.get()) {
            throw new IllegalStateException("Task dispatcher is closed");
        }

        PaperTaskHandle handle = new PaperTaskHandle();
        Runnable guardedAction = () -> {
            try {
                if (!closed.get()) {
                    action.run();
                }
            } finally {
                handle.finish();
            }
        };

        BukkitTask task = asynchronous
                ? Bukkit.getScheduler().runTaskAsynchronously(plugin, guardedAction)
                : Bukkit.getScheduler().runTask(plugin, guardedAction);

        handle.attach(task);
        activeTasks.add(handle);

        // Close may race with submission. Recheck after registration so a task
        // cannot escape lifecycle cleanup.
        if (closed.get()) {
            handle.cancel();
        } else if (handle.isDone()) {
            activeTasks.remove(handle);
        }
        return handle;
    }

    private final class PaperTaskHandle implements TaskHandle {

        private final AtomicBoolean done = new AtomicBoolean();
        private volatile BukkitTask task;

        private void attach(BukkitTask task) {
            this.task = task;
        }

        private void finish() {
            if (done.compareAndSet(false, true)) {
                activeTasks.remove(this);
            }
        }

        @Override
        public boolean cancel() {
            BukkitTask current = task;
            if (current == null || done.get()) {
                return false;
            }
            current.cancel();
            finish();
            return true;
        }

        @Override
        public boolean isDone() {
            return done.get();
        }
    }
}
