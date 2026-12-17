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
package otd.command;

import static forge_sandbox.jaredbgreat.dldungeons.builder.Builder.commandPlaceDungeon;
import static otd.Main.instance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;

import javax.script.Invocable;
import javax.script.ScriptEngine;
import javax.script.ScriptException;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import forge_sandbox.ChunkPos;
import forge_sandbox.com.someguyssoftware.dungeons2.BukkitDungeonGenerator;
import forge_sandbox.team.cqr.cqrepoured.BukkitCastleGenerator;
import forge_sandbox.twilightforest.TFBukkitGenerator;
import otd.addon.com.ohthedungeon.storydungeon.themes.SettingsBirthdayTheme;
import otd.dungeon.aether.AetherBukkitGenerator;
import otd.dungeon.battletower.BattleTower;
import otd.dungeon.draylar.BattleTowerSchematics;
import otd.gui.customstruct.CustomDungeonPlaceSelect;
import otd.lib.async.AsyncRoguelikeDungeon;
import otd.lib.async.AsyncWorldEditor;
import otd.populator.BattleTowerPopulator;
import otd.populator.SmoofyPopulator;
import otd.script.JSLoader;
import otd.script.JSLoader.Script;
import otd.util.ActualHeight;
import otd.util.ExceptionReporter;
import otd.util.I18n;
import otd.world.DungeonType;
import otd.util.ChatManager;
import otd.util.ChatManager.MessageType;
import forge_sandbox.greymerk.roguelike.theme.Theme;
import forge_sandbox.greymerk.roguelike.theme.ITheme;
import forge_sandbox.greymerk.roguelike.dungeon.settings.TowerSettings;
import forge_sandbox.greymerk.roguelike.dungeon.towers.Tower;
import forge_sandbox.greymerk.roguelike.dungeon.settings.DungeonSettings;
import forge_sandbox.greymerk.roguelike.dungeon.settings.base.SettingsBase;
import forge_sandbox.greymerk.roguelike.dungeon.settings.builtin.*;
import forge_sandbox.greymerk.roguelike.dungeon.Dungeon;

/**
 * 地牢放置命令 —— 支持两种模式：
 * 玩家位置模式：/otd_place <type> [theme]（需两步确认）
 * 精确模式：/otd_place <type> [theme] <world> <x> <z>（绕过确认/冷却/距离规则）
 * TabComplete 支持类型、主题、世界名补全
 */
public class Otd_Place implements TabExecutor {

	private final Set<Player> players = new HashSet<>();

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		List<String> res = new ArrayList<>();
		if (sender instanceof Player) {
			Player p = (Player) sender;
			if (!p.hasPermission("oh_the_dungeons.admin"))
				return res;
			if (args.length == 1) {
				res.add("roguelike");
				res.add("doomlike");
				res.add("battletower");
				res.add("smoofy");
				res.add("draylar");
				res.add("antman");
				res.add("aether");
				res.add("lich");
				res.add("castle");
				res.add("custom");
			}
			if (args.length == 2 && args[0].equalsIgnoreCase("roguelike")) {
				for (Theme t : Theme.values()) {
					if (Theme.isCompatible(t)) {
						res.add(t.name().toLowerCase());
					}
				}
			}
			// battletower 参数补全
			if (args.length == 2 && args[0].equalsIgnoreCase("battletower")) {
				res.add("up");
				res.add("down");
			}
			if (args.length == 3 && args[0].equalsIgnoreCase("battletower")) {
				res.add("water");
				res.add("nowater");
			}
			if (args.length == 4 && args[0].equalsIgnoreCase("battletower")) {
				res.add("cobble");
				res.add("mossy");
				res.add("sandstone");
				res.add("ice");
				res.add("smooth");
				res.add("netherrack");
				res.add("jungle");
			}
			// roguelike 塔楼类型补全（args[2] 位置，args[1] 是主题时）
			if (args.length == 3 && args[0].equalsIgnoreCase("roguelike")) {
				for (Tower t : Tower.values()) {
					res.add(t.name().toLowerCase());
				}
			}
			// 补全世界名（args[2] 位置）
//			if (args.length == 3) {
//				for (World w : Bukkit.getWorlds()) {
//					if (w.getName().toLowerCase().startsWith(args[2].toLowerCase())) {
//						res.add(w.getName());
//					}
//				}
//			}
		}
		return res;
	}

	@Override
	public boolean onCommand(final CommandSender sender, final Command command, final String label,
			final String[] args) {
		if (sender == null)
			return false;
		if (!(sender instanceof Player)) {
			sender.sendMessage(ChatManager.getInstance().formatMessage("This is a player only command", MessageType.ERROR));
			return true;
		}
		Player p = (Player) sender;
		if (!p.hasPermission("oh_the_dungeons.admin")) {
			sender.sendMessage(ChatManager.getInstance().formatMessage("You do not have permission to use this command", MessageType.ERROR));
			return true;
		}
		String type;
		if (args.length == 0) {
			sender.sendMessage(ChatManager.getInstance().formatMessage("Dungeon type is needed here", MessageType.ERROR));
			return true;
		}

		// 解析坐标参数：/otd_place <type> [theme] [tower]
		// 只在玩家当前位置生成，不支持指定世界/坐标
		String worldName = null;
		int coordX = Integer.MIN_VALUE;
		int coordZ = Integer.MIN_VALUE;
		boolean preciseMode = false;

		if (args.length >= 4) {
			// 尝试解析 world x z
			// roguelike 有塔楼类型参数：如果 args[2] 是塔楼类型，world 在 args[3]
			int worldArgIndex = 2;
			if (args[0].equalsIgnoreCase("roguelike") && args.length >= 5) {
				try {
					Tower.get(args[2]);
					worldArgIndex = 3;
				} catch (Exception ignored) {}
			}
			try {
				World w = Bukkit.getWorld(args[worldArgIndex]);
				if (w != null) {
					worldName = args[worldArgIndex];
					coordX = Integer.parseInt(args[worldArgIndex + 1]);
					coordZ = Integer.parseInt(args[worldArgIndex + 2]);
					preciseMode = true;
				}
			} catch (NumberFormatException ignored) {}
		}

		if (!preciseMode) {
			// 玩家位置模式：需要两步确认
			if (!players.contains(p)) {
				sender.sendMessage(ChatManager.getInstance().formatMessage("Retype that command in the next 20 seconds to confirm", MessageType.WARNING));
				players.add(p);
				Bukkit.getScheduler().runTaskLater(instance, () -> {
					players.remove(p);
				}, 20 * 20);
				return true;
			}
		}

		type = args[0];
		Location loc;
		Chunk chunk;
		World world;
		if (preciseMode) {
			world = Bukkit.getWorld(worldName);
			loc = new Location(world, coordX, world.getHighestBlockYAt(coordX, coordZ), coordZ);
			chunk = loc.getChunk();
		} else {
			loc = p.getLocation();
			chunk = loc.getChunk();
			world = loc.getWorld();
		}
		if (type.equals("doomlike")) {
			try {
				boolean res = commandPlaceDungeon(new Random(), chunk.getX(), chunk.getZ(), world);
				if (!res) {
					sender.sendMessage(ChatManager.getInstance().formatMessage("Fail: No theme available for this chunk", MessageType.ERROR));
				} else {
					otd.util.AsyncLog.logMessage("[Doomlike Dungeon @ " + world.getName() + "] x=" + (chunk.getX() * 16) + ", z=" + (chunk.getZ() * 16));
					sender.sendMessage(ChatManager.getInstance().formatMessage("Done, Dungeon should be placed in this chunk", MessageType.SUCCESS));
				}
			} catch (Throwable ex) {
				sender.sendMessage(ChatManager.getInstance().formatMessage("Internal Error occured when trying to place a dungeon in this chunk", MessageType.ERROR));
				sender.sendMessage(ExceptionReporter.exceptionToString(ex));
			}
			players.remove(p);
		} else if (type.equals("roguelike")) {
			Random rand = new Random();
			// IWorldEditor editor = new
			// forge_sandbox.greymerk.roguelike.worldgen.WorldEditor(world);
			AsyncWorldEditor editor = new AsyncWorldEditor(world);
			editor.setVirtualGround(true);
			int avg_y = 0;
			int x = loc.getBlockX();
			int z = loc.getBlockZ();
			for (int i = -1; i <= 1; i++) {
				for (int j = -1; j <= 1; j++) {
					Location aloc = world.getHighestBlockAt(x + i, z + j).getLocation();
					aloc = ActualHeight.getHeight(aloc);
					avg_y += aloc.getBlockY();
				}
			}
			avg_y /= 9;
			editor.setVirtualGroundHeight(avg_y);
			boolean flag;
			// 解析塔楼类型参数（args[2] 位置，args[1] 是主题时）
			Tower towerType = Tower.ROGUE;
			if (args.length >= 3) {
				try {
					towerType = Tower.get(args[2]);
				} catch (Exception ignored) {}
			}
			if (args.length >= 2) {
				String tName = args[1].toUpperCase();
				if (!Theme.contains(tName)) {
					sender.sendMessage(ChatManager.getInstance().formatMessage("Unknown theme: " + args[1], MessageType.ERROR));
					players.remove(p);
					return true;
				}
				Theme tEnum = Theme.valueOf(tName);
				ITheme theme = Theme.getTheme(tEnum);
				DungeonSettings override = getBuiltinForTheme(tEnum);
				if (override == null) {
					override = new DungeonSettings();
					override.inherit.add(SettingsBase.ID);
				}
				// 覆盖塔楼类型
				override.towerSettings = new TowerSettings(towerType, theme);
				flag = AsyncRoguelikeDungeon.generateAsync(rand, editor, x, z, null, override, 0);
			} else {
				flag = AsyncRoguelikeDungeon.generateAsync(rand, editor, x, z);
			}

			if (!flag) {
				sender.sendMessage(ChatManager.getInstance().formatMessage("Fail: No theme available for this chunk...", MessageType.ERROR));
			} else {
			otd.util.AsyncLog.logMessage("[Roguelike Dungeon @ " + world.getName() + "] x=" + x + ", z=" + z);
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done, Dungeon should be placed in this chunk", MessageType.SUCCESS));
			players.remove(p);
			}
		} else if (type.equals("battletower")) {
			// 参数解析：/otd_place battletower [up|down] [water] [塔类型]
			// 塔类型：cobble(默认), mossy, sandstone, ice, smooth, netherrack, jungle
			boolean underground = false;
			boolean fillWater = false;
			int towerchoice = 1; // 默认石塔 CobbleStone
			if (args.length >= 2) {
				String dir = args[1].toLowerCase();
				if (dir.equals("down") || dir.equals("underground")) {
					underground = true;
				}
			}
			if (args.length >= 3) {
				String opt = args[2].toLowerCase();
				if (opt.equals("water") || opt.equals("fillwater")) {
					fillWater = true;
				}
			}
			if (args.length >= 4) {
				String towerType = args[3].toLowerCase();
				switch (towerType) {
					case "cobble": case "cobblestone": towerchoice = 1; break;
					case "mossy": towerchoice = 2; break;
					case "sandstone": towerchoice = 3; break;
					case "ice": towerchoice = 4; break;
					case "smooth": case "smoothstone": towerchoice = 5; break;
					case "netherrack": towerchoice = 6; break;
					case "jungle": towerchoice = 7; break;
					default: towerchoice = 1; break;
				}
			}
			int rx = chunk.getX() * 16 + 7;
			int rz = chunk.getZ() * 16 + 7;
			int ry = world.getHighestBlockYAt(rx, rz);
			BattleTower.generate(world, new Random(), rx, ry, rz, towerchoice, underground, fillWater);
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
		} else if (type.equals("smoofy")) {
			SmoofyPopulator.halfAsyncGenerate(world, chunk, new Random());
				otd.util.AsyncLog.logMessage("[Smoofy Dungeon @ " + world.getName() + "] x=" + (chunk.getX() * 16) + ", z=" + (chunk.getZ() * 16));
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
		} else if (type.equals("draylar")) {
			Location location = p.getLocation();
			BattleTowerSchematics.place(world, new Random(), location.getBlockX(), location.getBlockZ());
				otd.util.AsyncLog.logMessage("[DraylarBattleTower Dungeon @ " + world.getName() + "] x=" + location.getBlockX() + ", z=" + location.getBlockZ());
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
		} else if (type.equals("antman")) {
			Location location = p.getLocation();
			location = location.getWorld().getHighestBlockAt(location).getLocation();
			location = ActualHeight.getHeight(location);

			try {
				BukkitDungeonGenerator.generate(world, location, new Random());
					otd.util.AsyncLog.logMessage("[Ant Man Dungeon @ " + world.getName() + "] x=" + location.getBlockX() + ", z=" + location.getBlockZ());
				sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
			} catch (Exception ex) {
				Bukkit.getLogger().log(Level.SEVERE, ExceptionReporter.exceptionToString(ex));
			}
			players.remove(p);
		} else if (type.equals("aether")) {
			Location location = p.getLocation();
			AetherBukkitGenerator.generate(world, new Random(), location.getBlockX(), location.getBlockZ());
				otd.util.AsyncLog.logMessage("[Aether Dungeon @ " + world.getName() + "] x=" + location.getBlockX() + ", z=" + location.getBlockZ());
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
			players.remove(p);
		} else if (type.equals("lich")) {
			Location location = p.getLocation();
			location = location.getWorld().getHighestBlockAt(location).getLocation();
			location = ActualHeight.getHeight(location);
			TFBukkitGenerator.generateLichTower(world, location, new Random());
				otd.util.AsyncLog.logMessage("[Lich Tower @ " + world.getName() + "] x=" + location.getBlockX() + ", z=" + location.getBlockZ());
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
			players.remove(p);
		} else if (type.equals("custom")) {
			CustomDungeonPlaceSelect gui = new CustomDungeonPlaceSelect();
			gui.openInventory(p);
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
			players.remove(p);
		} else if (type.equals("castle")) {
			Location location = p.getLocation();
			location = location.getWorld().getHighestBlockAt(location).getLocation();
			location = ActualHeight.getHeight(location);
			BukkitCastleGenerator.generate(world, location, new Random());
				otd.util.AsyncLog.logMessage("[Castle Dungeon @ " + world.getName() + "] x=" + location.getBlockX() + ", z=" + location.getBlockZ());
			sender.sendMessage(ChatManager.getInstance().formatMessage("Done", MessageType.SUCCESS));
			players.remove(p);
		} else if (type.equals("text")) {
			Map<String, Script> scripts = JSLoader.getScripts("on_dungeon_placed");
			if (scripts == null)
				return true;
			for (Map.Entry<String, Script> entry : scripts.entrySet()) {
				try {
					ScriptEngine engine = JSLoader.engine;
					Invocable invocable = (Invocable) engine;
					engine.setContext(entry.getValue().context);

					Set<ChunkPos> tmp = new HashSet<>();
					tmp.add(new ChunkPos(-1, -2));
					invocable.invokeFunction("on_dungeon_placed", p.getWorld(), 0, p.getLocation().getBlockY(), 0, tmp, DungeonType.CustomDungeon, "ac");
				} catch (NoSuchMethodException | ScriptException ex) {
					Bukkit.getLogger().log(Level.SEVERE, "Found errors while executing js script : " + entry.getKey());
					Bukkit.getLogger().log(Level.SEVERE, ExceptionReporter.exceptionToString(ex));
				}
			}
			return true;
		} else
			return false;
		return true;
	}

	private static DungeonSettings getBuiltinForTheme(Theme theme) {
		return switch (theme) {
			case OAK, SPRUCE -> new SettingsForestTheme();
			case POPLAR -> new SettingsDappledForestTheme();
			case JUNGLE -> new SettingsJungleTheme();
			case DARKOAK -> new SettingsSwampTheme();
			case MUDDY -> new SettingsSwampTheme();
			case PYRAMID, SANDSTONE, SANDSTONERED -> new SettingsDesertTheme();
			case ENIKO, ENIKO2 -> new SettingsMountainTheme();
			case ETHOTOWER -> new SettingsMesaTheme();
			case ICE -> new SettingsIceTheme();
			case HOUSE -> new SettingsHouseTheme();
			case BUMBO -> new SettingsRareTheme();
			case GREY -> new SettingsRuinTheme();
			case STONE -> new SettingsBunkerTheme();
			case BIRTHDAY -> new SettingsBirthdayTheme();
			default -> null;
		};
	}
}
