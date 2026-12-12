package io.github.ahia010.otd.platform.paper.spawner;

import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.function.Consumer;

/**
 * BattleTower 刷怪笼的 Paper 持久化标记实现。
 *
 * <p>复用旧版识别所需的三个命名键：decry（SpawnerManager 识别）、ohthedungeon
 *（OTD 刷怪笼标识）和 BattleTower（地牢类型）。拒绝概率使用独立随机源，不消耗
 * 地牢生成 Random；可选光照更新通过注入回调执行，不直接依赖旧版 MultiVersion 单例。</p>
 */
public final class PaperBattleTowerSpawnerMarker implements BattleTowerSpawnerMarker {

    private final Plugin plugin;
    private final PaperBattleTowerWorldSettings settings;
    private final RandomGenerator rejectionRandom;
    private final NamespacedKey decryKey;
    private final NamespacedKey otdKey;
    private final NamespacedKey dungeonTypeKey;
    private final NamespacedKey lightRuleKey;
    private final boolean lightRuleRequired;
    private final Consumer<Block> lightRuleUpdater;

    /**
     * 创建与 OTD 插件命名空间兼容的刷怪笼标记器。
     *
     * @param plugin OTD 插件实例，用于生成命名空间与安排延迟任务
     * @param settings 世界级拒绝概率配置
     * @param rejectionRandom 独立随机源，不能与地牢生成随机流共用
     * @param lightRuleRequired 当前服务端是否需要旧版刷怪笼光照规则更新
     * @param lightRuleUpdater 可选的服务端光照更新实现；为空时仅写持久化标记
     */
    public PaperBattleTowerSpawnerMarker(Plugin plugin, PaperBattleTowerWorldSettings settings,
                                         RandomGenerator rejectionRandom, boolean lightRuleRequired,
                                         Consumer<Block> lightRuleUpdater) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.rejectionRandom = Objects.requireNonNull(rejectionRandom, "rejectionRandom");
        this.lightRuleRequired = lightRuleRequired;
        this.lightRuleUpdater = lightRuleUpdater;
        this.decryKey = new NamespacedKey(plugin, "decry");
        this.otdKey = new NamespacedKey(plugin, "ohthedungeon");
        this.dungeonTypeKey = new NamespacedKey(plugin, "BattleTower");
        this.lightRuleKey = new NamespacedKey(plugin, "lightrule");
    }

    @Override
    public void mark(Block block) {
        requireMainThread();
        Objects.requireNonNull(block, "block");

        if (rejectionRandom.nextDouble() < settings.spawnerRejectionRate(block.getWorld().getName())) {
            block.setType(Material.AIR);
            return;
        }
        if (!(block.getState() instanceof CreatureSpawner spawner)) {
            return;
        }

        var data = spawner.getPersistentDataContainer();
        data.set(decryKey, PersistentDataType.BYTE, (byte) 15);
        data.set(otdKey, PersistentDataType.BYTE, (byte) 15);
        data.set(dungeonTypeKey, PersistentDataType.BYTE, (byte) 15);
        if (lightRuleRequired) {
            data.set(lightRuleKey, PersistentDataType.BYTE, (byte) 15);
        }
        spawner.update(true, false);

        if (lightRuleRequired && lightRuleUpdater != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> lightRuleUpdater.accept(block), 1L);
        }
    }

    /** 持久化容器操作和拒绝刷怪笼时的方块修改均必须在服务器主线程执行。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower spawner tagging must run on the server main thread");
        }
    }
}
