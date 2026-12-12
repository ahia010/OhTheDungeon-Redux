package io.github.ahia010.otd.generator.roguelike;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RoguelikeTaskPipelineTest {
    @Test void runsStagesInOrderAndResetsPassIndexForEveryStage() {
        List<String> calls = new ArrayList<>();
        RoguelikeTaskPipeline.runAll(3, stage -> {
            int completedAt = switch (stage) { case 0 -> 2; case 1 -> 0; default -> 1; };
            int successfulIndex = RoguelikeTaskPipeline.runUntilComplete(index -> {
                calls.add(stage + ":" + index);
                return index == completedAt;
            });
            assertEquals(completedAt, successfulIndex);
        });
        assertEquals(List.of("0:0", "0:1", "0:2", "1:0", "2:0", "2:1"), calls);
    }

    @Test void returnsZeroWhenFirstPassCompletes() {
        assertEquals(0, RoguelikeTaskPipeline.runUntilComplete(index -> index == 0));
    }

    @Test void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> RoguelikeTaskPipeline.runAll(-1, ignored -> { }));
        assertThrows(NullPointerException.class, () -> RoguelikeTaskPipeline.runAll(1, null));
        assertThrows(NullPointerException.class, () -> RoguelikeTaskPipeline.runUntilComplete(null));
    }
}
