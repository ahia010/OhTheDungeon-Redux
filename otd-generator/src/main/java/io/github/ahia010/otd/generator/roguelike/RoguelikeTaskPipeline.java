package io.github.ahia010.otd.generator.roguelike;

import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** Sequential Greymerk task-stage execution with indexed retry semantics. */
public final class RoguelikeTaskPipeline {
    private RoguelikeTaskPipeline() { }

    /** Runs stages in order; each stage owns its own retry-index sequence. */
    public static void runAll(int stageCount, IntConsumer stageExecutor) {
        if (stageCount < 0) throw new IllegalArgumentException("stageCount must not be negative");
        Objects.requireNonNull(stageExecutor, "stageExecutor");
        for (int stage = 0; stage < stageCount; stage++) stageExecutor.accept(stage);
    }

    /** Repeats indexed passes until complete and returns the successful pass index. */
    public static int runUntilComplete(IntPredicate passExecutor) {
        Objects.requireNonNull(passExecutor, "passExecutor");
        int index = 0;
        while (!passExecutor.test(index)) index++;
        return index;
    }
}
