package io.github.ahia010.otd.core.execution;

import io.github.ahia010.otd.api.task.TaskHandle;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundedTaskQueueTest {

    @Test
    void drainRespectsPerCallBudget() {
        BoundedTaskQueue queue = new BoundedTaskQueue(10, 2, ignored -> {
        });
        AtomicInteger counter = new AtomicInteger();

        queue.submit(counter::incrementAndGet);
        queue.submit(counter::incrementAndGet);
        queue.submit(counter::incrementAndGet);

        assertEquals(2, queue.drain());
        assertEquals(2, counter.get());
        assertEquals(1, queue.stats().queued());

        assertEquals(1, queue.drain());
        assertEquals(3, counter.get());
    }

    @Test
    void rejectsWorkWhenCapacityIsReached() {
        BoundedTaskQueue queue = new BoundedTaskQueue(1, 1, ignored -> {
        });

        queue.submit(() -> {
        });
        assertThrows(RejectedExecutionException.class, () -> queue.submit(() -> {
        }));
        assertEquals(1, queue.stats().rejected());
    }

    @Test
    void cancelledTaskIsNotExecuted() {
        BoundedTaskQueue queue = new BoundedTaskQueue(4, 4, ignored -> {
        });
        AtomicInteger counter = new AtomicInteger();

        TaskHandle handle = queue.submit(counter::incrementAndGet);

        assertTrue(handle.cancel());
        assertTrue(handle.isDone());
        assertEquals(0, queue.drain());
        assertEquals(0, counter.get());
    }

    @Test
    void cancelledEntriesStillConsumeThePerDrainBudget() {
        BoundedTaskQueue queue = new BoundedTaskQueue(5, 2, ignored -> {
        });
        TaskHandle cancelledOne = queue.submit(() -> {
        });
        TaskHandle cancelledTwo = queue.submit(() -> {
        });
        AtomicInteger counter = new AtomicInteger();
        queue.submit(counter::incrementAndGet);

        assertTrue(cancelledOne.cancel());
        assertTrue(cancelledTwo.cancel());

        // The first drain processes only the two cancelled queue entries.
        assertEquals(0, queue.drain());
        assertEquals(1, queue.stats().queued());
        assertEquals(0, counter.get());

        assertEquals(1, queue.drain());
        assertEquals(1, counter.get());
    }

    @Test
    void closingCancelsQueuedActionsAndRejectsNewWork() {
        BoundedTaskQueue queue = new BoundedTaskQueue(4, 4, ignored -> {
        });
        AtomicInteger counter = new AtomicInteger();
        TaskHandle first = queue.submit(counter::incrementAndGet);

        queue.close();

        assertTrue(first.isDone());
        assertEquals(0, queue.drain());
        assertEquals(0, counter.get());
        assertTrue(queue.stats().closed());
        assertThrows(RejectedExecutionException.class, () -> queue.submit(() -> {
        }));
    }

    @Test
    void actionFailureDoesNotStopLaterActions() {
        List<Throwable> errors = new ArrayList<>();
        BoundedTaskQueue queue = new BoundedTaskQueue(4, 4, errors::add);
        AtomicInteger counter = new AtomicInteger();

        queue.submit(() -> {
            throw new IllegalStateException("expected test failure");
        });
        queue.submit(counter::incrementAndGet);

        assertEquals(2, queue.drain());
        assertEquals(1, counter.get());
        assertEquals(1, errors.size());
        assertEquals(1, queue.stats().failed());
        assertEquals(1, queue.stats().executed());
    }

    @Test
    void cannotCancelTaskAfterItHasStarted() {
        BoundedTaskQueue queue = new BoundedTaskQueue(2, 1, ignored -> {
        });
        TaskHandle[] handle = new TaskHandle[1];
        handle[0] = queue.submit(() -> assertFalse(handle[0].cancel()));

        assertEquals(1, queue.drain());
        assertTrue(handle[0].isDone());
    }
}
