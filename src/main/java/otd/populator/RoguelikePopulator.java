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
package otd.populator;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

import forge_sandbox.greymerk.roguelike.dungeon.settings.DungeonSettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.SettingsContainer;
import otd.config.SimpleWorldConfig;
import otd.config.SimpleWorldConfig.Roguelike.Themes;
import otd.config.WorldConfig;
import otd.lib.async.AsyncRoguelikeDungeon;
import otd.lib.async.AsyncWorldEditor;
import otd.util.ActualHeight;
import otd.util.AsyncLog;
import otd.world.ChunkList;
import io.github.ahia010.otd.generator.roguelike.RoguelikeTheme;
import io.github.ahia010.otd.generator.roguelike.RoguelikeThemeSelector;

/**
 *
 * @author
 */
public class RoguelikePopulator extends IPopulator {

//    public final static List<DungeonSettings> dungeons;
//    static {
//        dungeons = new ArrayList<>();
//        dungeons.add(SettingsContainer.house);
//        dungeons.add(SettingsContainer.desert);
//        dungeons.add(SettingsContainer.bunker);
//        dungeons.add(SettingsContainer.jungle);
//        dungeons.add(SettingsContainer.swamp);
//        dungeons.add(SettingsContainer.mountain);
//        dungeons.add(SettingsContainer.forest);
//        dungeons.add(SettingsContainer.mesa);
//        dungeons.add(SettingsContainer.ice);
//        dungeons.add(SettingsContainer.ruin);
//        dungeons.add(SettingsContainer.rare);
//    }

	@Override
	public Set<String> getBiomeExclusions(World world) {
		SimpleWorldConfig swc = WorldConfig.wc.dict.get(world.getName());
		return swc.roguelike.biomeExclusions;
	}

	@Override
	public int getDungeonConstant() {
		return 3;
	}

	@Override
	public boolean generateDungeon(World world, Random random, Chunk chunk) {
		AsyncWorldEditor editor = new AsyncWorldEditor(world);

		int x = chunk.getX() * 16 + 4;
		int z = chunk.getZ() * 16 + 4;
		int avg_y = 0;

		for (int i = -1; i <= 1; i++) {
			for (int j = -1; j <= 1; j++) {
				Location loc = world.getHighestBlockAt(x + i, z + j).getLocation();
				loc = ActualHeight.getHeight(loc);
				avg_y += loc.getBlockY();
			}
		}
		avg_y = avg_y / 9;

		editor.setVirtualGround(true);
		editor.setVirtualGroundHeight(avg_y);

		boolean res = AsyncRoguelikeDungeon.generateAsync(random, editor, x, z);
		if (res)
			AsyncLog.logMessage("[Roguelike Dungeon @ " + world.getName() + "] x=" + chunk.getX() * 16 + ", z="
					+ chunk.getZ() * 16);
		return res;
	}

	private static DungeonSettings settingsFor(RoguelikeTheme theme) {
		return switch (theme) {
			case HOUSE -> SettingsContainer.house;
			case DESERT -> SettingsContainer.desert;
			case BUNKER -> SettingsContainer.bunker;
			case JUNGLE -> SettingsContainer.jungle;
			case SWAMP -> SettingsContainer.swamp;
			case MOUNTAIN -> SettingsContainer.mountain;
			case FOREST -> SettingsContainer.forest;
			case MESA -> SettingsContainer.mesa;
			case ICE -> SettingsContainer.ice;
			case RUIN -> SettingsContainer.ruin;
			case RARE -> SettingsContainer.rare;
		};
	}

	public boolean generateDungeonWithRandomTheme(World world, Random random, Chunk chunk) {
		Set<RoguelikeTheme> enabledThemes;
		String worldName = world.getName();
		if (WorldConfig.wc.dict.containsKey(worldName)) {
			Themes themes = WorldConfig.wc.dict.get(worldName).roguelike.themes;
			enabledThemes = EnumSet.noneOf(RoguelikeTheme.class);
			if (themes.house) enabledThemes.add(RoguelikeTheme.HOUSE);
			if (themes.desert) enabledThemes.add(RoguelikeTheme.DESERT);
			if (themes.bunker) enabledThemes.add(RoguelikeTheme.BUNKER);
			if (themes.jungle) enabledThemes.add(RoguelikeTheme.JUNGLE);
			if (themes.swamp) enabledThemes.add(RoguelikeTheme.SWAMP);
			if (themes.mountain) enabledThemes.add(RoguelikeTheme.MOUNTAIN);
			if (themes.forest) enabledThemes.add(RoguelikeTheme.FOREST);
			if (themes.mesa) enabledThemes.add(RoguelikeTheme.MESA);
			if (themes.ice) enabledThemes.add(RoguelikeTheme.ICE);
			if (themes.ruin) enabledThemes.add(RoguelikeTheme.RUIN);
			if (themes.rare) enabledThemes.add(RoguelikeTheme.RARE);
		} else {
			enabledThemes = EnumSet.allOf(RoguelikeTheme.class);
		}

		RoguelikeTheme selectedTheme = RoguelikeThemeSelector.select(random, enabledThemes);
		DungeonSettings selectedSettings = settingsFor(selectedTheme);

		AsyncWorldEditor editor = new AsyncWorldEditor(world);
		boolean res = AsyncRoguelikeDungeon.generateAsync(random, editor, chunk.getX() * 16 + 4, chunk.getZ() * 16 + 4,
				ChunkList.chunk_set, selectedSettings, 0);
		if (res)
			AsyncLog.logMessage("[Roguelike Dungeon @ " + world.getName() + "] x=" + chunk.getX() * 16 + ", z="
					+ chunk.getZ() * 16);
		return res;
	}
}
