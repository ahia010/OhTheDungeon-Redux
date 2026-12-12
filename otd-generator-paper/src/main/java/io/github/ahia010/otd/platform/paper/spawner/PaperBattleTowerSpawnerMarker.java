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
 * <p>复用旧版 SpawnerDecryAPI 的 decry、ohthedungeon、BattleTower 和 lightrule
 * 命名键。拒绝概率使用独立随机源，不消耗地牢生成 Random。lightrule 标记与具体版本
 * 光照更新实现分开：标记始终按旧版版本能力写入，更新回调由可选适配器注入。</p>
 */
public final class PaperBattleTowerSpawnerMarker implements BattleTowerSpawnerMarker {

    private final Plugin plugin;
    private final PaperBattleTowerWorldSettings settings;
    private final RandomGenerator rejectionRandom;
    private final NamespacedKey decryKey;
    private final NamespacedKey otdKey;
    private final NamespacedKey dungeonTypeKey;
    private final NamespacedKey lightRuleKey;
    private final boolean writeLightRuleTag;
    private final Consumer<Block> lightRuleUpdater;

    /**
     * 创建与 OTD 插件命名空间兼容的刷怪笼标记器。
     *
     * @param plugin OTD 插件实例，用于生成命名空间与安排延迟任务
     * @param settings 世界级拒绝概率配置
     * @param rejectionRandom 独立随机源，不能与地牢生成随机流共用
     * @param writeLightRuleTag 是否写入旧版 lightrule 持久化键
     * @param lightRuleUpdater 可选的服务端光照更新实现；存在时在标记写入后的一个 tick 调用
     */
    public PaperBattleTowerSpawnerMarker(Plugin plugin, PaperBattleTowerWorldSettings settings,
                                         RandomGenerator rejectionRandom, boolean writeLightRuleTag,
                                         Consumer<Block> lightRuleUpdater) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.rejectionRandom = Objects.requireNonNull(rejectionRandom, "rejectionRandom");
        this.writeLightRuleTag = writeLightRuleTag;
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
        if (writeLightRuleTag) {
            data.set(lightRuleKey, PersistentDataType.BYTE, (byte) 15);
        }
        spawner.update(true, false);

        if (lightRuleUpdater != null) {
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
