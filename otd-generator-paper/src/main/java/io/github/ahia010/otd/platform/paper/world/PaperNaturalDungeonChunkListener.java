package io.github.ahia010.otd.platform.paper.world;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkPopulateEvent;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 将 Paper 自然地牢分发服务接入 Bukkit 区块填充生命周期。
 *
 * <p>事件优先级和共享 Random 生命周期沿用旧版 Main.DLDWorldListener：监听
 * ChunkPopulateEvent 的 LOW 优先级，并在 Listener 实例生命周期内复用一个 Random。
 * 只有当前世界全部启用的自然生成器都已注册 Paper 执行器时才运行分发；否则跳过该世界，
 * 并且每个世界只警告一次，防止尚未迁移的地牢被加权选中后静默丢失。</p>
 *
 * <p>区块坐标来自事件本身。选择、地形/生物群系读取、方块执行和事件派发都在服务器
 * 主线程完成；不得把此监听器改为异步事件或在异步任务中访问 World。</p>
 */
public final class PaperNaturalDungeonChunkListener implements Listener {

    private final Plugin plugin;
    private final PaperNaturalDungeonSpawnService spawnService;
    private final Random random = new Random();
    private final Set<String> warnedWorlds = ConcurrentHashMap.newKeySet();

    /**
     * 创建插件生命周期内唯一的自然区块监听器。
     *
     * @param plugin OTD 插件实例，用于输出一次性配置警告
     * @param spawnService 自然生成权重选择与 Paper 执行分发服务
     */
    public PaperNaturalDungeonChunkListener(
            Plugin plugin,
            PaperNaturalDungeonSpawnService spawnService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService");
    }

    /**
     * 在区块填充阶段分发自然地牢生成。
     *
     * @param event Bukkit 当前正在填充的区块事件
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onChunkPopulate(ChunkPopulateEvent event) {
        World world = event.getWorld();
        String worldName = world.getName();

        var unsupported = spawnService.unsupportedGenerators(worldName);
        if (!unsupported.isEmpty()) {
            if (warnedWorlds.add(worldName)) {
                plugin.getLogger().warning("世界 " + worldName
                        + " 启用了尚未迁移的自然地牢生成器 " + unsupported
                        + "；为避免吞掉生成机会，该世界的新自然生成流程暂时跳过。请先关闭这些生成器，或等待对应迁移完成。");
            }
            return;
        }

        Chunk chunk = event.getChunk();
        PaperNaturalDungeonSpawnService.DispatchResult result = spawnService.dispatch(
                world, chunk.getX(), chunk.getZ(), random);

        // 安全门禁通过后仍可能因运行时注册表变化变成 UNHANDLED；此时保留原始决策并明确告警。
        if (result.status() == PaperNaturalDungeonSpawnService.DispatchStatus.UNHANDLED
                && result.decision() != null) {
            String warningKey = worldName + ":" + result.decision().generatorId();
            if (warnedWorlds.add(warningKey)) {
                plugin.getLogger().severe("自然地牢 " + result.decision().generatorId()
                        + " 在分发期间失去执行器注册；本次区块生成已跳过，决策坐标为 "
                        + result.decision().chunkX() + "," + result.decision().chunkZ());
            }
        }
    }
}
