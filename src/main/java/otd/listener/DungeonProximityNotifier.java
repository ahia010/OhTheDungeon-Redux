package otd.listener;

import java.util.Collection;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import otd.api.event.DungeonGeneratedEvent;
import otd.config.WorldConfig;
import otd.world.DungeonType;

/**
 * 地牢生成完成通知 —— 在 DungeonGeneratedEvent 触发时一次性通知附近玩家。
 * - OP/管理员（oh_the_dungeons.admin）：收到可点击传送的提示消息（/otd tpnear <x> <z>）
 * - 普通玩家：受 config.yml 的 proximity_notify 开关控制，开启后感应到附近地牢时提示
 * 使用 Paper 26.2 的 World#getNearbyPlayers() 一次性通知，保证只触发一次。
 */
public class DungeonProximityNotifier implements Listener {

	private static final double DEFAULT_RADIUS = 500; // 默认通知半径（方块），实际值从 config.yml 读取

	@EventHandler
	public void onDungeonGenerated(DungeonGeneratedEvent event) {
		World world = event.getWorld();
		if (world == null) return;

		// 普通玩家：受配置开关控制
		boolean notifyEnabled = WorldConfig.wc.proximity_notify;
		// 通知半径从配置读取
		double radius = WorldConfig.wc.proximity_notify_radius > 0 ? WorldConfig.wc.proximity_notify_radius : DEFAULT_RADIUS;

		Location center = new Location(world, event.getCenterX(), event.getCenterY(), event.getCenterZ());

		// Paper 26.2: World#getNearbyPlayers(Location, radius) 一次性获取附近玩家
		Collection<Player> nearby = world.getNearbyPlayers(center, radius);
		for (Player p : nearby) {
			if (!p.isOnline()) continue;

			// 管理员：始终通知
			boolean isAdmin = p.hasPermission("oh_the_dungeons.admin");
			// 普通玩家：受配置开关控制
			if (!isAdmin && !notifyEnabled) continue;

			String dungeonType = event.getType().toString();
			if (isAdmin) {
				// 管理员：可点击传送（通过命令）
				p.sendMessage(ChatColor.YELLOW + "感应到附近地牢: " + ChatColor.WHITE + dungeonType
						+ ChatColor.YELLOW + " (" + event.getCenterX() + ", " + event.getCenterZ() + ") "
						+ ChatColor.GRAY + "输入 /otd tpnear " + event.getCenterX() + " " + event.getCenterZ() + " 传送");
			} else {
				// 普通玩家：仅提示
				p.sendMessage(ChatColor.DARK_AQUA + "感应到附近有地牢: " + ChatColor.WHITE + dungeonType);
			}
		}
	}
}
