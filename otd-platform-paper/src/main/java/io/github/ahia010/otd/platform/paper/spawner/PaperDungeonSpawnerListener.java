package io.github.ahia010.otd.platform.paper.spawner;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/**
 * OTD 刷怪笼的共享 Paper 生命周期监听器。
 *
 * <p>迁移旧版 SpawnerListener 中与世界配置和 OTD 持久化标记直接相关的行为：
 * 刷怪蛋交互限制、爆炸/玩家破坏保护、刷怪笼消失概率、普通怪物掉落控制，以及
 * 旧区块中缺少 lightrule 的 OTD 刷怪笼修复。Lich/CastleKing 特殊刷怪笼和可选
 * Boss 提供商由后续对应生成器/集成模块负责。</p>
 *
 * <p>所有监听器由插件主线程调用。消失判定使用本监听器生命周期内独立的 Random，
 * 不消耗地牢布局/生成的共享 Random；刷怪消失概率仍按旧版每次事件先抽一次实现。</p>
 */
public final class PaperDungeonSpawnerListener implements Listener {

    private static final String OLD_PLUGIN_NAMESPACE = "oh_the_dungeons_youll_go_redux";
    private static final String LEGACY_NAMESPACE = "oh_the_dungeons_youll_go";
    private static final String ADMIN_PERMISSION = "oh_the_dungeons.admin";

    private final Plugin plugin;
    private final PaperDungeonSpawnerSettings settings;
    private final Consumer<Block> lightRuleUpdater;
    private final Random random = new Random();
    private final Set<String> warnedSpecialSpawners = new HashSet<>();

    // 一个概念键同时读取当前命名空间、旧版主插件真实命名空间和更早期手动兼容命名空间。
    private final List<NamespacedKey> decryKeys;
    private final List<NamespacedKey> otdMobKeys;
    private final NamespacedKey otdMobKey;
    private final List<NamespacedKey> vanillaNoDropKeys;
    private final NamespacedKey vanillaNoDropKey;
    private final List<NamespacedKey> lightRuleKeys;
    private final List<NamespacedKey> chunkLightUpdateKeys;
    private final List<NamespacedKey> lichSpawnerKeys;
    private final List<NamespacedKey> castleKingSpawnerKeys;
    private final NamespacedKey lightRuleKey;
    private final NamespacedKey chunkLightUpdateKey;

    /**
     * 创建与旧版持久化键兼容的监听器。
     *
     * @param plugin OTD 插件实例，用于命名空间和生命周期归属
     * @param settings 逐世界刷怪笼规则快照
     * @param lightRuleUpdater 原生 Paper 光照规则更新器；区块扫描时同步调用
     */
    public PaperDungeonSpawnerListener(Plugin plugin, PaperDungeonSpawnerSettings settings,
                                       Consumer<Block> lightRuleUpdater) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.lightRuleUpdater = Objects.requireNonNull(lightRuleUpdater, "lightRuleUpdater");

        decryKeys = keys(plugin, "decry");
        otdMobKeys = keys(plugin, "otd_mob");
        otdMobKey = new NamespacedKey(plugin, "otd_mob");
        vanillaNoDropKeys = keys(plugin, "vanilla_no_drop");
        vanillaNoDropKey = new NamespacedKey(plugin, "vanilla_no_drop");
        lightRuleKeys = keys(plugin, "lightrule");
        chunkLightUpdateKeys = keys(plugin, "lightupdate_v118");
        lichSpawnerKeys = keys(plugin, "otd_boss_lich");
        castleKingSpawnerKeys = keys(plugin, "otd_boss_castle_king");
        lightRuleKey = new NamespacedKey(plugin, "lightrule");
        chunkLightUpdateKey = new NamespacedKey(plugin, "lightupdate_v118");
    }

    /**
     * 限制使用刷怪蛋修改刷怪笼。
     * 与旧版一致：仅存在世界配置且关闭 egg_change_spawner 时才限制；
     * 管理员拥有 oh_the_dungeons.admin 权限时可以绕过。
     */
    @EventHandler
    public void onSpawnerEggChange(PlayerInteractEvent event) {
        if (event.getItem() == null) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) {
            return;
        }

        Player player = event.getPlayer();
        Material mainHand = player.getInventory().getItemInMainHand().getType();
        Material offHand = player.getInventory().getItemInOffHand().getType();
        if (!isSpawnEgg(mainHand) && !isSpawnEgg(offHand)) {
            return;
        }

        String worldName = player.getWorld().getName();
        if (settings.hasWorld(worldName) && !settings.eggChangeSpawner(worldName)
                && !player.hasPermission(ADMIN_PERMISSION)) {
            event.setCancelled(true);
        }
    }

    /** 在世界开启防拆时，从爆炸破坏列表移除所有 OTD 标记刷怪笼。 */
    @EventHandler
    public void onBlockExplosion(BlockExplodeEvent event) {
        if (event.isCancelled() || !settings.preventSpawnerBreaking(event.getBlock().getWorld().getName())) {
            return;
        }
        removeProtectedSpawners(event.blockList());
    }

    /** 实体爆炸与方块爆炸共用相同的世界级防拆规则。 */
    @EventHandler
    public void onEntityExplosion(EntityExplodeEvent event) {
        if (event.isCancelled() || !settings.preventSpawnerBreaking(event.getEntity().getWorld().getName())) {
            return;
        }
        removeProtectedSpawners(event.blockList());
    }

    /**
     * 玩家破坏 OTD 刷怪笼时执行防拆/防掉落规则。
     * 防拆管理员绕过分支与旧版一致：直接返回，不再继续应用防掉落限制。
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawnerBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) {
            return;
        }
        if (isSpecialBossSpawner(block)) {
            event.setCancelled(true);
            warnSpecialSpawner(block, "破坏");
            return;
        }
        if (!isOtdSpawner(block)) {
            return;
        }

        String worldName = block.getWorld().getName();
        if (!settings.hasWorld(worldName)) {
            return;
        }

        if (settings.preventSpawnerBreaking(worldName)) {
            if (event.getPlayer().hasPermission(ADMIN_PERMISSION)) {
                return;
            }
            event.setCancelled(true);
            return;
        }

        if (settings.preventSpawnerDropping(worldName)) {
            event.setCancelled(true);
            block.setType(Material.AIR);
        }
    }

    /**
     * 处理普通刷怪笼的消失概率与怪物掉落标签。
     *
     * <p>地牢刷怪笼仍然会给生成实体写入 otd_mob，即使本次消失判定取消了生成事件；
     * 这与旧版 SpawnerListener 的执行先后顺序保持一致。</p>
     */
    @EventHandler
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        if (event.isCancelled() || event.getSpawner() == null) {
            return;
        }

        Block block = event.getSpawner().getBlock();
        String worldName = block.getWorld().getName();
        if (isSpecialBossSpawner(block)) {
            // 不得把 Lich/CastleKing 专用刷怪笼当作原版刷怪笼处理。
            // 新版 Boss 执行器尚未注册时先取消原版实体生成并保留标记，避免刷出错误的普通怪物。
            event.setCancelled(true);
            warnSpecialSpawner(block, "触发");
            return;
        }
        Entity entity = event.getEntity();

        if (isOtdSpawner(block)) {
            float disappearance = settings.dungeonDisappearanceRate(worldName) / 100.0f;
            if (random.nextFloat() < disappearance) {
                block.setType(Material.AIR, true);
                event.setCancelled(true);
            }
            entity.getPersistentDataContainer().set(otdMobKey, PersistentDataType.BYTE, (byte) 1);
            return;
        }

        float disappearance = settings.vanillaDisappearanceRate(worldName) / 100.0f;
        if (random.nextFloat() < disappearance) {
            block.setType(Material.AIR, true);
            event.setCancelled(true);
        }
        if (!settings.mobDropInVanillaSpawner(worldName)) {
            entity.getPersistentDataContainer().set(vanillaNoDropKey, PersistentDataType.BYTE, (byte) 1);
        }
    }

    /** 按刷怪来源标记清理普通怪物掉落和经验。 */
    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        PersistentDataContainer data = entity.getPersistentDataContainer();
        boolean dungeonMob = hasAny(data, otdMobKeys);

        if (!dungeonMob) {
            if (hasAny(data, vanillaNoDropKeys)) {
                clearDrops(event);
            }
            return;
        }

        if (!settings.mobDropInDungeonSpawner(entity.getWorld().getName())) {
            clearDrops(event);
        }
    }

    /**
     * 兼容升级前已存在的 OTD 刷怪笼。
     * 新区块由生成器在放置时立即更新，所以沿用旧版逻辑仅给新区块写扫描完成标记；
     * 老区块则逐个检查 OTD 刷怪笼的 lightrule，并使用注入的 Paper updater 修复。
     */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        PersistentDataContainer chunkData = event.getChunk().getPersistentDataContainer();
        if (event.isNewChunk()) {
            chunkData.set(chunkLightUpdateKey, PersistentDataType.BYTE, (byte) 15);
            return;
        }
        if (hasAny(chunkData, chunkLightUpdateKeys)) {
            return;
        }

        for (BlockState state : event.getChunk().getTileEntities()) {
            if (!(state instanceof CreatureSpawner spawner) || !isOtdSpawner(spawner)) {
                continue;
            }
            if (hasAny(spawner.getPersistentDataContainer(), lightRuleKeys)) {
                continue;
            }

            lightRuleUpdater.accept(state.getBlock());
            if (state.getBlock().getState() instanceof CreatureSpawner updated) {
                updated.getPersistentDataContainer().set(lightRuleKey, PersistentDataType.BYTE, (byte) 15);
                updated.update(true, false);
            }
        }
        chunkData.set(chunkLightUpdateKey, PersistentDataType.BYTE, (byte) 15);
    }

    /**
     * 为一个持久化键生成当前版、旧版主插件及更早期兼容命名空间的读取集合。
     * 旧版 plugin.yml 的正式名称为 Oh_the_dungeons_youll_go_Redux，Bukkit
     * 会将插件名转换为小写 NamespacedKey namespace。
     */
    private static List<NamespacedKey> keys(Plugin plugin, String key) {
        return List.of(
                new NamespacedKey(plugin, key),
                new NamespacedKey(OLD_PLUGIN_NAMESPACE, key),
                new NamespacedKey(LEGACY_NAMESPACE, key)
        );
    }

    /** 检查任意兼容命名空间中的 BYTE 标记。 */
    private static boolean hasAny(PersistentDataContainer data, List<NamespacedKey> keys) {
        for (NamespacedKey key : keys) {
            if (data.has(key, PersistentDataType.BYTE)) {
                return true;
            }
        }
        return false;
    }

    /** 返回刷怪笼上存在的特殊 Boss 类型；普通刷怪笼返回 null。 */
    private String specialBossSpawner(Block block) {
        if (!(block.getState() instanceof CreatureSpawner spawner)) {
            return null;
        }
        PersistentDataContainer data = spawner.getPersistentDataContainer();
        if (hasAny(data, lichSpawnerKeys)) {
            return "Lich";
        }
        if (hasAny(data, castleKingSpawnerKeys)) {
            return "CastleKing";
        }
        return null;
    }

    /** 特殊 Boss 标记暂未接入新执行器时，取消错误的普通实体生成并仅警告一次。 */
    private void warnSpecialSpawner(Block block, String action) {
        String type = specialBossSpawner(block);
        String key = block.getWorld().getName() + ":" + type;
        if (warnedSpecialSpawners.add(key)) {
            pluginLogger().warning("检测到尚未迁移的 " + type + " 特殊刷怪笼（" + action
                    + "），已阻止普通刷怪逻辑；请在 Boss 生成适配器迁移完成后启用该功能。世界="
                    + block.getWorld().getName() + "，坐标=" + block.getX() + "," + block.getY() + "," + block.getZ());
        }
    }

    /** 通过配置所属的事件/插件对象不持有 Plugin 引用，改用 Bukkit 服务器日志。 */
    private java.util.logging.Logger pluginLogger() {
        return plugin.getLogger();
    }

    /** 判断两种历史命名空间中的普通刷怪笼蛋物品。 */
    private static boolean isSpawnEgg(Material material) {
        return material.name().contains("SPAWN_EGG");
    }

    /** 检查当前方块是否具有本版或旧版 OTD 刷怪笼标记。 */
    private boolean isOtdSpawner(Block block) {
        return block.getState() instanceof CreatureSpawner spawner && isOtdSpawner(spawner);
    }

    /** 检查刷怪笼状态中的 decry 标记，不依赖旧版 SpawnerManager 单例。 */
    private boolean isOtdSpawner(CreatureSpawner spawner) {
        return hasAny(spawner.getPersistentDataContainer(), decryKeys);
    }

    /** 检查是否为 Lich 或 CastleKing 专用刷怪笼。 */
    private boolean isSpecialBossSpawner(Block block) {
        return specialBossSpawner(block) != null;
    }

    /** 从爆炸列表删除被 OTD 标记的刷怪笼。 */
    private void removeProtectedSpawners(java.util.List<Block> blocks) {
        Iterator<Block> iterator = blocks.iterator();
        while (iterator.hasNext()) {
            Block block = iterator.next();
            if (block.getType() == Material.SPAWNER && isOtdSpawner(block)) {
                iterator.remove();
            }
        }
    }

    /** 清除实体死亡时的掉落和经验。 */
    private static void clearDrops(EntityDeathEvent event) {
        event.getDrops().clear();
        event.setDroppedExp(0);
    }
}
