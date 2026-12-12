package otd.lib.async;

import java.util.Random;

import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;
import forge_sandbox.greymerk.roguelike.dungeon.settings.DungeonSettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.ISettings;
import forge_sandbox.greymerk.roguelike.worldgen.Coord;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;

/**
 * Resolves legacy Greymerk settings and applies per-world built-in-loot
 * configuration before a generation enters the async execution path.
 */
final class RoguelikeGenerationAdmissionAdapter {
    private RoguelikeGenerationAdmissionAdapter() {
    }

    static boolean isAvailable() {
        return Dungeon.settingsResolver != null;
    }

    /**
     * Returns null when the legacy resolver yields no settings or throws,
     * matching the original generateAsync admission result.
     */
    static ISettings resolveSettings(Random random, AsyncWorldEditor editor,
            Coord location, DungeonSettings theme) {
        try {
            ISettings settings;
            if (theme == null) {
                settings = Dungeon.settingsResolver.getSettings(editor, random, location);
            } else {
                settings = Dungeon.settingsResolver.generateSettings(theme, editor, random, location);
            }

            if (settings == null) {
                return null;
            }
            if (WorldConfig.wc.dict.containsKey(editor.getWorldName())) {
                SimpleWorldConfig worldConfig = WorldConfig.wc.dict.get(editor.getWorldName());
                if (!worldConfig.roguelike.builtinLoot) {
                    ((DungeonSettings) settings).clearLootRule();
                }
            }
            return settings;
        } catch (Exception exception) {
            return null;
        }
    }
}
