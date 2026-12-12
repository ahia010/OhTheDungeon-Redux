package otd.lib.async;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;
import forge_sandbox.greymerk.roguelike.dungeon.DungeonLevel;
import forge_sandbox.greymerk.roguelike.dungeon.IDungeonLevel;
import forge_sandbox.greymerk.roguelike.dungeon.settings.ISettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.LevelSettings;
import forge_sandbox.greymerk.roguelike.dungeon.tasks.IDungeonTask;
import io.github.ahia010.otd.generator.roguelike.RoguelikeChunkDispatchPlanner;
import io.github.ahia010.otd.generator.roguelike.RoguelikeTaskPipeline;
import otd.lib.ZoneWorld;
import otd.lib.async.later.roguelike.Later;

/**
 * Runs the Greymerk generation stages and snapshots the buffered chunk work
 * before the Bukkit scheduler begins dispatching loaded-chunk commits.
 */
final class RoguelikeGenerationPreparation {
    private static final IDungeonTask[] TASKS = {
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskLayout(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskEncase(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskTunnels(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskRooms(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskSegments(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskLinks(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskTower(),
            new forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskFilters()
    };

    private RoguelikeGenerationPreparation() {
    }

    static PreparedGeneration prepare(Random random, AsyncWorldEditor editor, Dungeon dungeon,
            ISettings settings, forge_sandbox.greymerk.roguelike.worldgen.Coord start,
            Set<String> chunkFilter) {
        List<IDungeonLevel> levels = dungeon.getLevels();
        int levelCount = settings.getNumLevels();
        for (int index = 0; index < levelCount; index++) {
            LevelSettings levelSettings = settings.getLevelSettings(index);
            levels.add(new DungeonLevel(editor, random, levelSettings,
                    new forge_sandbox.greymerk.roguelike.worldgen.Coord(start)));
        }

        RoguelikeTaskPipeline.runAll(TASKS.length, taskIndex -> {
            IDungeonTask task = TASKS[taskIndex];
            RoguelikeTaskPipeline.runUntilComplete(subIndex ->
                    task.execute(editor, random, dungeon, settings, subIndex));
        });

        Set<int[]> criticalChunks = editor.getAsyncWorld().getCriticalChunks(chunkFilter);
        RoguelikeChunkDispatchPlanner.Plan plan =
                RoguelikeChunkDispatchPlanner.plan(criticalChunks, chunkFilter);
        List<PreparedChunk> chunks = new ArrayList<>(plan.dispatches().size());
        for (RoguelikeChunkDispatchPlanner.ChunkDispatch dispatch : plan.dispatches()) {
            int chunkX = dispatch.chunkX();
            int chunkZ = dispatch.chunkZ();
            List<ZoneWorld.CriticalNode> nodes = editor.getAsyncWorld().getCriticalBlock(chunkX, chunkZ);
            List<Later> later = editor.getAsyncWorld().getCriticalLater(chunkX, chunkZ);
            chunks.add(new PreparedChunk(dispatch, nodes, later));
        }
        return new PreparedGeneration(plan.expectedCompletionCount(), chunks);
    }

    record PreparedChunk(RoguelikeChunkDispatchPlanner.ChunkDispatch dispatch,
            List<ZoneWorld.CriticalNode> criticalNodes, List<Later> laterTasks) {
    }

    record PreparedGeneration(int expectedCompletionCount, List<PreparedChunk> chunks) {
        PreparedGeneration {
            chunks = List.copyOf(chunks);
        }
    }
}
