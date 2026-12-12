package otd.lib.async;

import java.util.Random;

import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;
import forge_sandbox.greymerk.roguelike.dungeon.settings.ISettings;
import forge_sandbox.greymerk.roguelike.dungeon.tasks.DungeonTaskLoot;
import forge_sandbox.greymerk.roguelike.treasure.ITreasureChest;
import io.github.ahia010.otd.generator.roguelike.RoguelikeTaskPipeline;

/** Completes the legacy Roguelike loot stage and flushes buffered chest items. */
final class RoguelikeLootCompletionAdapter {
    private RoguelikeLootCompletionAdapter() {
    }

    static void complete(AsyncWorldEditor editor, Random random,
            Dungeon dungeon, ISettings settings) {
        DungeonTaskLoot lootTask = new DungeonTaskLoot();
        RoguelikeTaskPipeline.runUntilComplete(subIndex ->
                lootTask.execute(editor, random, dungeon, settings, subIndex));
        for (ITreasureChest chest : editor.getTreasure().chests) {
            chest.addBufferedItems(editor);
        }
    }
}
