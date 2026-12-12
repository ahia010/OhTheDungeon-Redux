package otd.lib.async;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;

import io.github.ahia010.otd.generator.roguelike.RoguelikeChunkDispatchCoordinator;
import io.github.ahia010.otd.generator.roguelike.RoguelikeGenerationTracker;
import io.papermc.lib.PaperLib;
import otd.Main;

/**
 * Paper boundary for delayed Roguelike chunk acquisition and commit callbacks.
 */
final class RoguelikeChunkDispatchAdapter {
    private RoguelikeChunkDispatchAdapter() {
    }

    static void dispatch(UUID generationId,
            RoguelikeGenerationPreparation.PreparedGeneration prepared,
            AsyncWorldEditor editor,
            int verticalOffset,
            RoguelikeGenerationTracker generations,
            Runnable onGenerationComplete) {
        RoguelikeChunkDispatchCoordinator.dispatch(
                prepared.chunks(),
                RoguelikeGenerationPreparation.PreparedChunk::dispatch,
                (delayTicks, task) -> Bukkit.getScheduler()
                        .runTaskLater(Main.instance, task, delayTicks),
                () -> generations.isActive(generationId),
                (chunkX, chunkZ) -> PaperLib.getChunkAtAsync(
                        editor.getWorld(), chunkX, chunkZ, true),
                (chunk, preparedChunk) -> commit(
                        chunk, preparedChunk, verticalOffset),
                () -> generations.completeChunk(generationId),
                onGenerationComplete);
    }

    private static void commit(Chunk chunk,
            RoguelikeGenerationPreparation.PreparedChunk preparedChunk,
            int verticalOffset) {
        RoguelikeChunkCommitAdapter.commit(
                chunk,
                preparedChunk.criticalNodes(),
                preparedChunk.laterTasks(),
                verticalOffset);
    }
}
