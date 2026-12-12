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
 * Paper/Purpur 调度器适配器，将公共任务接口映射到 BukkitScheduler。
 *
 * <p>世界、区块、方块和实体访问必须通过主线程入口提交；异步入口只用于不依赖
 * Bukkit 世界状态的计算或 I/O。调度器关闭后拒绝新任务并取消仍由其管理的任务，
 * 防止插件卸载后回调继续执行。</p>
 */
public final class PaperTaskDispatcher implements TaskDispatcher {

    private final Plugin plugin;
    private final AtomicBoolean closed = new AtomicBoolean();
    private final Set<PaperTaskHandle> activeTasks = ConcurrentHashMap.newKeySet();

    /** 创建绑定到指定插件生命周期的调度器。 */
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

    /**
     * 统一提交逻辑：包装任务以跟踪完成状态，并处理提交与 close 并发竞争。
     *
     * @param action 要执行的业务任务
     * @param asynchronous true 表示异步执行，false 表示服务器主线程执行
     */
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

        // 提交与关闭可能并发发生；注册后再次检查，确保任务不会逃过生命周期清理。
        if (closed.get()) {
            handle.cancel();
        } else if (handle.isDone()) {
            activeTasks.remove(handle);
        }
        return handle;
    }

    /** 将 BukkitTask 状态封装为平台无关的 TaskHandle。 */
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
