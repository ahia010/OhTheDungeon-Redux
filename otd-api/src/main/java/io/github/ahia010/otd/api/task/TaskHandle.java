package io.github.ahia010.otd.api.task;

/** Handle for a task submitted through the platform task dispatcher. */
public interface TaskHandle {

    /** Attempts to cancel this task. Returns false if it has already completed. */
    boolean cancel();

    /** Returns whether this task has completed or been cancelled. */
    boolean isDone();
}
