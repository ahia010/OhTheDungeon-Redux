package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.spawn.DungeonSpawnDecision;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaperNaturalDungeonDispatchResultTest {

    @Test
    void noCandidateDoesNotCarryADecision() {
        var result = new PaperNaturalDungeonSpawnService.DispatchResult(
                PaperNaturalDungeonSpawnService.DispatchStatus.NO_CANDIDATE, null);

        assertEquals(PaperNaturalDungeonSpawnService.DispatchStatus.NO_CANDIDATE, result.status());
    }

    @Test
    void unhandledCandidateMustRetainOriginalDecisionForCompatibilityFallback() {
        DungeonSpawnDecision decision = new DungeonSpawnDecision("otd:roguelike", 12, -4, 62);
        var result = new PaperNaturalDungeonSpawnService.DispatchResult(
                PaperNaturalDungeonSpawnService.DispatchStatus.UNHANDLED, decision);

        assertEquals(decision, result.decision());
    }

    @Test
    void executedCandidateMustCarryItsDecision() {
        DungeonSpawnDecision decision = new DungeonSpawnDecision("otd:battle_tower", 2, 7, 62);
        var result = new PaperNaturalDungeonSpawnService.DispatchResult(
                PaperNaturalDungeonSpawnService.DispatchStatus.EXECUTED, decision);

        assertEquals(decision, result.decision());
    }

    @Test
    void rejectsInconsistentDispatchState() {
        DungeonSpawnDecision decision = new DungeonSpawnDecision("otd:battle_tower", 2, 7, 62);
        assertThrows(IllegalArgumentException.class, () ->
                new PaperNaturalDungeonSpawnService.DispatchResult(
                        PaperNaturalDungeonSpawnService.DispatchStatus.NO_CANDIDATE, decision));
        assertThrows(IllegalArgumentException.class, () ->
                new PaperNaturalDungeonSpawnService.DispatchResult(
                        PaperNaturalDungeonSpawnService.DispatchStatus.UNHANDLED, null));
    }
}
