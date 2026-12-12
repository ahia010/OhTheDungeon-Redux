package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RoguelikeChunkDispatchPlannerTest {
    @Test
    void preservesSetIterationOrderAndSequentialDelayTicks() {
        Set<int[]> chunks = new LinkedHashSet<>();
        chunks.add(new int[] { 4, -2 });
        chunks.add(new int[] { -1, 7 });
        chunks.add(new int[] { 0, 0 });

        var plan = RoguelikeChunkDispatchPlanner.plan(chunks, null);

        assertEquals(3, plan.expectedCompletionCount());
        assertEquals(List.of(
                new RoguelikeChunkDispatchPlanner.ChunkDispatch(4, -2, 0),
                new RoguelikeChunkDispatchPlanner.ChunkDispatch(-1, 7, 1),
                new RoguelikeChunkDispatchPlanner.ChunkDispatch(0, 0, 2)),
                plan.dispatches());
    }

    @Test
    void appliesLegacyStringFilterWithoutConsumingDelayForRejectedChunks() {
        Set<int[]> chunks = new LinkedHashSet<>();
        chunks.add(new int[] { 1, 2 });
        chunks.add(new int[] { 8, 9 });
        chunks.add(new int[] { -3, 5 });

        var plan = RoguelikeChunkDispatchPlanner.plan(chunks, Set.of("1,2", "-3,5"));

        assertEquals(3, plan.expectedCompletionCount());
        assertEquals(List.of(
                new RoguelikeChunkDispatchPlanner.ChunkDispatch(1, 2, 0),
                new RoguelikeChunkDispatchPlanner.ChunkDispatch(-3, 5, 1)),
                plan.dispatches());
    }

    @Test
    void returnsImmutableDispatches() {
        Set<int[]> chunks = new LinkedHashSet<>();
        chunks.add(new int[] { 0, 0 });

        var plan = RoguelikeChunkDispatchPlanner.plan(chunks, null);

        assertThrows(UnsupportedOperationException.class,
                () -> plan.dispatches().add(new RoguelikeChunkDispatchPlanner.ChunkDispatch(1, 1, 1)));
    }

    @Test
    void rejectsNullChunkSet() {
        assertThrows(NullPointerException.class,
                () -> RoguelikeChunkDispatchPlanner.plan(null, null));
    }
}
