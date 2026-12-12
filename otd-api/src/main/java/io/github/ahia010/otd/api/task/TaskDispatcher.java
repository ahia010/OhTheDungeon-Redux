package io.github.ahia010.otd.api.task;

/** Explicit boundary between platform scheduling and platform-neutral logic. */
public interface TaskDispatcher extends AutoCloseable {

    TaskHandle executeOnMainThread(Runnable action);

    TaskHandle executeAsync(Runnable action);

    boolean isMainThread();

    /** Cancels outstanding tasks owned by this dispatcher. */
    @Override
    void close();
}
