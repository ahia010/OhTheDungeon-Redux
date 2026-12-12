package io.github.ahia010.otd.platform.paper.inventory;

import io.github.ahia010.otd.generator.battletower.BattleTowerLootSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerTreasureCatalog;
import io.github.ahia010.otd.platform.paper.config.PaperBattleTowerWorldSettings;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * 基于新版配置快照执行 BattleTower 内置及自定义战利品。
 *
 * <p>先按旧版顺序处理内置奖励，再处理世界自定义掉落。每一组规则都保持配置列表
 * 顺序，并使用调用方传入的整塔共享 Random；只有实际命中的自定义规则才反序列化
 * ItemStack。容器状态、库存写入和 YAML ItemStack 还原均在服务器主线程完成。</p>
 */
public final class PaperBattleTowerLootPopulator implements BattleTowerLootPopulator {

    private final PaperBattleTowerWorldSettings settings;

    /** 使用插件启动时加载的不可变世界配置快照创建战利品填充器。 */
    public PaperBattleTowerLootPopulator(PaperBattleTowerWorldSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public void populate(World world, Block container, Random random) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(random, "random");

        Inventory inventory = inventory(container);
        String worldName = world.getName();

        // 先消费内置奖励规则的随机数，再消费该世界自定义规则的随机数。
        if (settings.builtinLoot(worldName)) {
            List<BattleTowerTreasureCatalog.LootEntry> entries =
                    BattleTowerTreasureCatalog.rewardLoot();
            List<BattleTowerLootSelector.LootRule> rules = entries.stream()
                    .map(entry -> new BattleTowerLootSelector.LootRule(
                            entry.chance(), entry.min(), entry.max()))
                    .toList();
            for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(rules, random)) {
                BattleTowerTreasureCatalog.LootEntry entry = entries.get(roll.ruleIndex());
                ItemStack item = new ItemStack(Material.valueOf(entry.itemId()));
                item.setAmount(roll.amount());
                inventory.addItem(item);
            }
        }

        List<Map<String, Object>> customEntries = settings.customLoot(worldName);
        List<BattleTowerLootSelector.LootRule> customRules = new ArrayList<>(customEntries.size());
        for (Map<String, Object> entry : customEntries) {
            int minimum = integer(entry.get("min"), 1);
            int maximum = integer(entry.get("max"), 1);
            customRules.add(new BattleTowerLootSelector.LootRule(
                    decimal(entry.get("chance"), 0.0),
                    Math.min(minimum, maximum),
                    Math.max(minimum, maximum)
            ));
        }

        for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(customRules, random)) {
            ItemStack item = deserializeItem(customEntries.get(roll.ruleIndex()));
            item.setAmount(roll.amount());
            inventory.addItem(item);
        }
    }

    /** 只接受 BattleTower 使用的箱子和潜影盒容器，避免静默写入错误方块。 */
    private static Inventory inventory(Block block) {
        if (block.getType() == Material.CHEST && block.getState() instanceof Chest chest) {
            return chest.getInventory();
        }
        if (block.getType() == Material.SHULKER_BOX && block.getState() instanceof ShulkerBox shulker) {
            return shulker.getInventory();
        }
        throw new IllegalArgumentException("BattleTower loot target is not a chest or shulker box");
    }

    /**
     * 还原旧配置序列化的 ItemStack YAML。损坏或缺失的序列化内容按旧版规则退回 AIR。
     */
    private static ItemStack deserializeItem(Map<String, Object> entry) {
        Object raw = entry.get("itemStackString");
        if (!(raw instanceof String serialized) || serialized.isBlank()) {
            return new ItemStack(Material.AIR);
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(serialized);
        } catch (InvalidConfigurationException exception) {
            return new ItemStack(Material.AIR);
        }
        ItemStack item = yaml.getItemStack("item");
        return item == null ? new ItemStack(Material.AIR) : item.clone();
    }

    private static int integer(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private static double decimal(Object value, double fallback) {
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    /** Bukkit 容器和配置序列化对象必须在服务器主线程访问。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower loot population must run on the server main thread");
        }
    }
}
