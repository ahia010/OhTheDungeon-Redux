/* 
 * Copyright (C) 2021 shadow
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package otd.lib.async;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Bukkit;

import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;
import forge_sandbox.greymerk.roguelike.dungeon.settings.DungeonSettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.ISettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.SettingsResolver;
import forge_sandbox.greymerk.roguelike.worldgen.Coord;
import otd.Main;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;

/**
 * Compatibility entry point for asynchronous Greymerk Roguelike generation.
 * Admission, preparation/execution, chunk dispatch and loot completion are
 * delegated to focused adapters while the public legacy API remains intact.
 */
public class AsyncRoguelikeDungeon {
    /**
     * Compatibility alias for integrations that previously read this field.
     * The actual resolver is owned by Greymerk's Dungeon class.
     *
     * @deprecated Use {@link Dungeon#settingsResolver} after init().
     */
    @Deprecated
    public static SettingsResolver settingsResolver;

    /**
     * Error-report path initialized during plugin enable, never during class loading.
     */
    public static String errfile;

    /**
     * Backwards-compatible explicit resolver initializer. The resolver is now
     * loaded once by the Greymerk Dungeon owner rather than duplicated here.
     */
    @Deprecated
    public static void initResolver() throws Exception {
        if (Main.instance == null) {
            throw new IllegalStateException("Plugin is not available; initialize from onEnable");
        }
        Dungeon.initResolver(Main.instance.getDataFolder().toPath());
        settingsResolver = Dungeon.settingsResolver;
    }

    public static boolean generateAsync(Random rand, AsyncWorldEditor editor, int x, int z) {
        int offset = 0;
        if (WorldConfig.wc.dict.containsKey(editor.getWorldName())) {
            SimpleWorldConfig swc = WorldConfig.wc.dict.get(editor.getWorldName());
            int sealevel = swc.worldParameter.sealevel;

            offset = sealevel - AsyncWorldEditor.DEFAULT_SEALEVEL;
        }

        if (offset != 0) {
            editor.setVirtualGroundHeight(editor.getVirtualGroundHeight() - offset);
        }

        return generateAsync(rand, editor, x, z, null, null, offset);
    }

    public static boolean generateAsync(Random rand, AsyncWorldEditor editor, int x, int z,
            Set<String> chunk_set, DungeonSettings theme, int sealevel_offset) {
        if (!RoguelikeGenerationAdmissionAdapter.isAvailable()) {
            return false;
        }

        UUID generationId = RoguelikeGenerationExecutionAdapter.createGenerationId();
        final int verticalOffset = sealevel_offset;

        Coord location = new Coord(x, 0, z);
        ISettings settings = RoguelikeGenerationAdmissionAdapter.resolveSettings(
                rand, editor, location, theme);
        if (settings == null) {
            return false;
        }

        Coord start = new Coord(location.getX(), Dungeon.TOPLEVEL, location.getZ());
        Dungeon dungeon = new Dungeon(editor);
        dungeon.origin = start;

        RoguelikeGenerationExecutionAdapter.execute(
                generationId, rand, editor, dungeon, settings, start, chunk_set, verticalOffset);
        return true;
    }

    /**
     * Initializes Roguelike settings after the plugin data directory is ready.
     */
    public static final boolean init() {
        try {
            if (Main.instance == null) {
                throw new IllegalStateException("Plugin instance is not available");
            }

            Path dataFolder = Main.instance.getDataFolder().toPath();
            Files.createDirectories(dataFolder);
            errfile = dataFolder.resolve("err_rpt.txt").toString();
            initResolver();
            Main.instance.getLogger().info("Roguelike settings loaded.");
            return true;
        } catch (Exception exception) {
            if (Main.instance != null) {
                Main.instance.getLogger().log(Level.SEVERE,
                        "Failed to initialize Roguelike settings", exception);
            } else {
                Bukkit.getLogger().log(Level.SEVERE,
                        "Failed to initialize Roguelike settings", exception);
            }
            return false;
        }
    }

    /**
     * Compatibility method retained for callers that previously invoked the
     * loot stage directly.
     */
    public static void addLoot(AsyncWorldEditor editor, Random rand,
            Dungeon dungeon, ISettings setting) {
        RoguelikeLootCompletionAdapter.complete(editor, rand, dungeon, setting);
    }
}
