package otd.listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import otd.config.WorldConfig;
import otd.locate.DungeonLog;
import otd.locate.DungeonRecord;

/**
 * 地牢 proximity 通知系统 —— 玩家靠近地牢时发送聊天消息提示。
 * - OP/管理员（oh_the_dungeons.admin）：收到可点击传送的提示消息（/otd tpnear <x> <z>）
 * - 普通玩家：受 config.yml 的 proximity_notify 开关控制，开启后感应到附近地牢时提示
 */
public class DungeonProximityNotifier implements Listener {

	private static final int PROXIMITY_RADIUS = 200; // 检测半径（方块）
	private static final long COOLDOWN_MS = 30000; // 同一地牢 30 秒冷却

	private final Map<String, Long> lastNotify = new HashMap<>();

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onPlayerMove(PlayerMoveEvent event) {
		Player p = event.getPlayer();
		if (!p.isOnline()) return;

		// 管理员：始终检测
		boolean isAdmin = p.hasPermission("oh_the_dungeons.admin");
		// 普通玩家：受配置开关控制
		boolean notifyEnabled = WorldConfig.wc.proximity_notify;

		if (!isAdmin && !notifyEnabled) return;

		// 只在跨方块移动时检测（避免每 tick 触发）
		if (event.getFrom().getBlockX() == event.getTo().getBlockX()
				&& event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;

		Location loc = p.getLocation();
		String worldName = loc.getWorld().getName();

		// 查找最近的地牢
		DungeonRecord nearest = DungeonLog.nearest(worldName, loc.getBlockX(), loc.getBlockZ(), null);
		if (nearest == null) return;

		// 距离检查（半径内）
		long dx = (long) nearest.x - loc.getBlockX();
		long dz = (long) nearest.z - loc.getBlockZ();
		if (dx * dx + dz * dz > (long) PROXIMITY_RADIUS * PROXIMITY_RADIUS) return;

		// 冷却检查
		String key = p.getUniqueId() + ":" + nearest.world + ":" + nearest.x + ":" + nearest.z;
		long now = System.currentTimeMillis();
		Long last = lastNotify.get(key);
		if (last != null && now - last < COOLDOWN_MS) return;
		lastNotify.put(key, now);

		// 发送消息
		String dungeonType = nearest.type.split(" ")[0];
		if (isAdmin) {
			// 管理员：可点击传送（通过命令）
			p.sendMessage(ChatColor.YELLOW + "感应到附近地牢: " + ChatColor.WHITE + dungeonType
					+ ChatColor.YELLOW + " (" + nearest.x + ", " + nearest.z + ") "
					+ ChatColor.GRAY + "输入 /otd tpnear " + nearest.x + " " + nearest.z + " 传送");
		} else {
			// 普通玩家：仅提示
			p.sendMessage(ChatColor.DARK_AQUA + "感应到附近有地牢: " + ChatColor.WHITE + dungeonType);
		}
	}

	/** 管理员点击传送命令处理 */
	public static void teleportToDungeon(Player p, String worldName, int x, int z) {
		World world = Bukkit.getWorld(worldName);
		if (world == null) return;
		Location loc = new Location(world, x + 0.5, world.getHighestBlockYAt(x, z), z + 0.5);
		p.teleport(loc);
		p.sendMessage(ChatColor.GREEN + "已传送到地牢附近");
	}
}
