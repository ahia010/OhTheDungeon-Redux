package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RoguelikeChunkDispatchCoordinatorTest {
    @Test
    void schedulesInPlanOrderAndUsesEachOriginalDelay() {
        List<Scheduled> scheduled = new ArrayList<>();
        var items = List.of(
                new Work(new RoguelikeChunkDispatchPlanner.ChunkDispatch(3, -1, 0), "first"),
                new Work(new RoguelikeChunkDispatchPlanner.ChunkDispatch(-2, 5, 1), "second"));

        dispatch(items, scheduled, new AtomicBoolean(true), (x, z) ->
                CompletableFuture.completedFuture(x + "," + z), (chunk, item) -> { },
                () -> false, () -> { });

        assertEquals(List.of(0, 1), scheduled.stream().map(Scheduled::delayTicks).toList());
        assertEquals(2, scheduled.size());
    }

    @Test
    void checksGenerationActivityWhenDelayedTaskActuallyRuns() {
        List<Scheduled> scheduled = new ArrayList<>();
        AtomicBoolean active = new AtomicBoolean(true);
        AtomicInteger loads = new AtomicInteger();
        var item = work(0, 0, 0);

        dispatch(List.of(item), scheduled, active, (x, z) -> {
            loads.incrementAndGet();
            return CompletableFuture.completedFuture("chunk");
        }, (chunk, work) -> { }, () -> false, () -> { });

        active.set(false);
        scheduled.get(0).task().run();

        assertEquals(0, loads.get());
    }

    @Test
    void commitsBeforeCompletionAndRunsFinalActionOnlyWhenLastChunkCompletes() {
        List<Scheduled> scheduled = new ArrayList<>();
        List<String> committed = new ArrayList<>();
        AtomicInteger remaining = new AtomicInteger(2);
        AtomicInteger completed = new AtomicInteger();
        List<Work> items = List.of(work(0, 0, 0), work(1, 0, 1));

        dispatch(items, scheduled, new AtomicBoolean(true),
                (x, z) -> CompletableFuture.completedFuture("chunk-" + x),
                (chunk, item) -> committed.add(item.name()),
                () -> remaining.decrementAndGet() == 0,
                completed::incrementAndGet);

        scheduled.get(0).task().run();
        assertEquals(List.of("first"), committed);
        assertEquals(0, completed.get());

        scheduled.get(1).task().run();
        assertEquals(List.of("first", "second"), committed);
        assertEquals(1, completed.get());
    }

    @Test
    void failedChunkLoadDoesNotCommitOrDecrementCompletion() {
        List<Scheduled> scheduled = new ArrayList<>();
        AtomicInteger commits = new AtomicInteger();
        AtomicInteger completionChecks = new AtomicInteger();
        var item = work(0, 0, 0);

        dispatch(List.of(item), scheduled, new AtomicBoolean(true),
                (x, z) -> CompletableFuture.failedFuture(new IllegalStateException("load failed")),
                (chunk, work) -> commits.incrementAndGet(),
                () -> {
                    completionChecks.incrementAndGet();
                    return true;
                }, () -> fail("failed load must not finish generation"));

        scheduled.get(0).task().run();

        assertEquals(0, commits.get());
        assertEquals(0, completionChecks.get());
    }

    @Test
    void failedCommitDoesNotDecrementCompletion() {
        List<Scheduled> scheduled = new ArrayList<>();
        AtomicInteger completionChecks = new AtomicInteger();
        var item = work(0, 0, 0);

        dispatch(List.of(item), scheduled, new AtomicBoolean(true),
                (x, z) -> CompletableFuture.completedFuture("chunk"),
                (chunk, work) -> {
                    throw new IllegalStateException("commit failed");
                },
                () -> {
                    completionChecks.incrementAndGet();
                    return true;
                }, () -> fail("failed commit must not finish generation"));

        scheduled.get(0).task().run();

        assertEquals(0, completionChecks.get());
    }

    @Test
    void waitsForAsynchronousChunkLoadBeforeCommitting() {
        List<Scheduled> scheduled = new ArrayList<>();
        CompletableFuture<String> pending = new CompletableFuture<>();
        List<String> committed = new ArrayList<>();
        var item = work(4, -3, 0);

        dispatch(List.of(item), scheduled, new AtomicBoolean(true),
                (x, z) -> {
                    assertEquals(4, x);
                    assertEquals(-3, z);
                    return pending;
                }, (chunk, work) -> committed.add(chunk),
                () -> false, () -> { });

        scheduled.get(0).task().run();
        assertTrue(committed.isEmpty());

        pending.complete("loaded");
        assertEquals(List.of("loaded"), committed);
    }

    private static void dispatch(
            List<Work> items,
            List<Scheduled> scheduled,
            AtomicBoolean active,
            RoguelikeChunkDispatchCoordinator.AsyncChunkLoader<String> loader,
            RoguelikeChunkDispatchCoordinator.ChunkCommitter<Work, String> committer,
            java.util.function.BooleanSupplier completeChunk,
            Runnable onComplete) {
        RoguelikeChunkDispatchCoordinator.dispatch(
                items, Work::dispatch,
                (delay, task) -> scheduled.add(new Scheduled(delay, task)),
                active::get, loader, committer, completeChunk, onComplete);
    }

    private static Work work(int x, int z, int delay) {
        return new Work(new RoguelikeChunkDispatchPlanner.ChunkDispatch(x, z, delay),
                delay == 0 ? "first" : "second");
    }

    private record Work(RoguelikeChunkDispatchPlanner.ChunkDispatch dispatch, String name) {
    }

    private record Scheduled(int delayTicks, Runnable task) {
    }
}
