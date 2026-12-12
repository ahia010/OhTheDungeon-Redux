package io.github.ahia010.otd.core.execution;

import io.github.ahia010.otd.api.task.TaskHandle;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Thread-safe bounded queue whose actions are drained by an owning thread.
 *
 * <p>The caller controls the drain cadence. For Paper world mutations, the
 * platform adapter drains this queue once per server tick. No Bukkit types are
 * referenced here, so the queue can be tested without starting a server.</p>
 */
public final class BoundedTaskQueue implements AutoCloseable {

    private final Object lock = new Object();
    private final ArrayDeque<QueuedTask> tasks = new ArrayDeque<>();
    private final int capacity;
    private final int drainBudget;
    private final Consumer<Throwable> errorHandler;
    private final AtomicLong accepted = new AtomicLong();
    private final AtomicLong executed = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private final AtomicLong rejected = new AtomicLong();
    private boolean closed;

    public BoundedTaskQueue(int capacity, int drainBudget, Consumer<Throwable> errorHandler) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        if (drainBudget < 1) {
            throw new IllegalArgumentException("drainBudget must be at least 1");
        }
        this.capacity = capacity;
        this.drainBudget = drainBudget;
        this.errorHandler = Objects.requireNonNull(errorHandler, "errorHandler");
    }

    /**
     * Enqueues an action. Throws when the queue is closed or at capacity,
     * providing explicit backpressure to the caller.
     */
    public TaskHandle submit(Runnable action) {
        Objects.requireNonNull(action, "action");
        synchronized (lock) {
            if (closed) {
                rejected.incrementAndGet();
                throw new RejectedExecutionException("Task queue is closed");
            }
            if (tasks.size() >= capacity) {
                rejected.incrementAndGet();
                throw new RejectedExecutionException(
                        "Task queue is full (capacity=" + capacity + ")"
                );
            }

            QueuedTask task = new QueuedTask(action);
            tasks.addLast(task);
            accepted.incrementAndGet();
            return task;
        }
    }

    /**
     * Executes at most the configured number of pending actions in the
     * calling thread. Invoke this from the owning server thread.
     *
     * @return number of actions that began execution
     */
    public int drain() {
        int processed = 0;
        int started = 0;
        while (processed < drainBudget) {
            QueuedTask task;
            synchronized (lock) {
                if (closed) {
                    break;
                }
                task = tasks.pollFirst();
                if (task == null) {
                    break;
                }

                processed++;
                // Polling and transitioning to RUNNING are atomic with close().
                // Once this lock is released, close() treats the task as already started.
                if (!task.begin()) {
                    continue;
                }
            }

            started++;
            try {
                task.action.run();
                executed.incrementAndGet();
            } catch (Throwable throwable) {
                failed.incrementAndGet();
                try {
                    errorHandler.accept(throwable);
                } catch (Throwable ignored) {
                    // Do not let a faulty error handler stop the drain loop or
                    // count the same failed action twice.
                }
            } finally {
                task.finish();
            }
        }
        return started;
    }

    public QueueStats stats() {
        synchronized (lock) {
            return new QueueStats(
                    tasks.size(),
                    capacity,
                    drainBudget,
                    accepted.get(),
                    executed.get(),
                    failed.get(),
                    rejected.get(),
                    closed
            );
        }
    }

    @Override
    public void close() {
        synchronized (lock) {
            if (closed) {
                return;
            }
            closed = true;
            QueuedTask task;
            while ((task = tasks.pollFirst()) != null) {
                task.cancelPending();
            }
        }
    }

    public record QueueStats(
            int queued,
            int capacity,
            int drainBudget,
            long accepted,
            long executed,
            long failed,
            long rejected,
            boolean closed
    ) {
    }

    private static final class QueuedTask implements TaskHandle {

        private enum State {
            PENDING,
            RUNNING,
            DONE,
            CANCELLED
        }

        private final Runnable action;
        private final AtomicReference<State> state = new AtomicReference<>(State.PENDING);

        private QueuedTask(Runnable action) {
            this.action = action;
        }

        private boolean begin() {
            return state.compareAndSet(State.PENDING, State.RUNNING);
        }

        private void finish() {
            state.compareAndSet(State.RUNNING, State.DONE);
        }

        private void cancelPending() {
            state.compareAndSet(State.PENDING, State.CANCELLED);
        }

        @Override
        public boolean cancel() {
            return state.compareAndSet(State.PENDING, State.CANCELLED);
        }

        @Override
        public boolean isDone() {
            State current = state.get();
            return current == State.DONE || current == State.CANCELLED;
        }
    }
}
