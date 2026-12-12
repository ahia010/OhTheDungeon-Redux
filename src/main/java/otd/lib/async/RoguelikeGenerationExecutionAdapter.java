package otd.lib.async;

import java.util.Random;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;

import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;
import forge_sandbox.greymerk.roguelike.dungeon.settings.ISettings;
import forge_sandbox.greymerk.roguelike.worldgen.Coord;
import io.github.ahia010.otd.generator.roguelike.RoguelikeGenerationIdFactory;
import io.github.ahia010.otd.generator.roguelike.RoguelikeGenerationTracker;
import otd.Main;

/**
 * Owns the runtime generation tracker and the async preparation-to-dispatch
 * transition at the Paper boundary.
 */
final class RoguelikeGenerationExecutionAdapter {
    private static final RoguelikeGenerationTracker GENERATIONS =
            new RoguelikeGenerationTracker();

    private RoguelikeGenerationExecutionAdapter() {
    }

    static UUID createGenerationId() {
        return RoguelikeGenerationIdFactory.next(GENERATIONS, UUID::randomUUID);
    }

    static void execute(UUID generationId, Random random, AsyncWorldEditor editor,
            Dungeon dungeon, ISettings settings, Coord start, Set<String> chunkFilter,
            int verticalOffset) {
        Bukkit.getScheduler().runTaskAsynchronously(Main.instance, () -> {
            RoguelikeGenerationPreparation.PreparedGeneration prepared =
                    RoguelikeGenerationPreparation.prepare(
                            random, editor, dungeon, settings, start, chunkFilter);
            GENERATIONS.register(generationId, prepared.expectedCompletionCount());

            RoguelikeChunkDispatchAdapter.dispatch(
                    generationId, prepared, editor, verticalOffset, GENERATIONS,
                    () -> RoguelikeLootCompletionAdapter.complete(
                            editor, random, dungeon, settings));
        });
    }
}
