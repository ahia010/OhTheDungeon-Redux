package io.github.ahia010.otd.generator.roguelike;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Coordinates delayed chunk acquisition and commit callbacks without depending
 * on Bukkit. Platform adapters provide scheduling, chunk loading and commits.
 *
 * <p>The callback order intentionally matches the legacy async generator:
 * check the generation at scheduled execution time, load the chunk, commit it,
 * decrement completion, then run the final action only for the last chunk.
 * A failed load or commit therefore does not decrement the completion count.</p>
 */
public final class RoguelikeChunkDispatchCoordinator {
    private RoguelikeChunkDispatchCoordinator() {
    }

    public static <D, C> void dispatch(
            List<D> dispatchItems,
            Function<D, RoguelikeChunkDispatchPlanner.ChunkDispatch> dispatchOf,
            TickScheduler scheduler,
            BooleanSupplier generationIsActive,
            AsyncChunkLoader<C> chunkLoader,
            ChunkCommitter<D, C> committer,
            BooleanSupplier completeChunk,
            Runnable onGenerationComplete) {
        Objects.requireNonNull(dispatchItems, "dispatchItems");
        Objects.requireNonNull(dispatchOf, "dispatchOf");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(generationIsActive, "generationIsActive");
        Objects.requireNonNull(chunkLoader, "chunkLoader");
        Objects.requireNonNull(committer, "committer");
        Objects.requireNonNull(completeChunk, "completeChunk");
        Objects.requireNonNull(onGenerationComplete, "onGenerationComplete");

        for (D item : dispatchItems) {
            RoguelikeChunkDispatchPlanner.ChunkDispatch dispatch = dispatchOf.apply(item);
            scheduler.schedule(dispatch.delayTicks(), () -> {
                if (!generationIsActive.getAsBoolean()) {
                    return;
                }

                chunkLoader.load(dispatch.chunkX(), dispatch.chunkZ()).thenAccept(chunk -> {
                    committer.commit(chunk, item);
                    if (completeChunk.getAsBoolean()) {
                        onGenerationComplete.run();
                    }
                });
            });
        }
    }

    @FunctionalInterface
    public interface TickScheduler {
        void schedule(int delayTicks, Runnable task);
    }

    @FunctionalInterface
    public interface AsyncChunkLoader<C> {
        CompletionStage<C> load(int chunkX, int chunkZ);
    }

    @FunctionalInterface
    public interface ChunkCommitter<D, C> {
        void commit(C loadedChunk, D dispatchItem);
    }
}
