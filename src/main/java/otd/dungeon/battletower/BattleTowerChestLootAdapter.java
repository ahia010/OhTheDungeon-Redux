package otd.dungeon.battletower;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import io.github.ahia010.otd.generator.battletower.BattleTowerLootSelector;
import otd.config.LootNode;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;
import otd.dungeon.battletower.TreasureList.ItemStackNode;

/**
 * BattleTower 宝箱战利品的 Bukkit 适配器。
 * <p>先按世界配置决定是否加入内置战利品，再追加该世界自定义掉落表。
 * 两组掉落分别按原有列表顺序消费随机数；不得合并或重排规则，否则会改变旧版掉落结果。</p>
 */
final class BattleTowerChestLootAdapter {
    private BattleTowerChestLootAdapter() {}
    /**
     * 根据容器类型获取库存，并按世界配置填充内置与自定义战利品。
     * @param world 容器所在世界
     * @param block 已放置的箱子或潜影盒方块
     * @param random 与地牢生成共享的随机数流
     */
    static void populate(World world, Block block, Random random) {
        Inventory inventory;
        if (block.getType() == Material.SHULKER_BOX) {
            inventory = ((ShulkerBox) block.getState()).getInventory();
        } else {
            inventory = ((Chest) block.getState()).getInventory();
        }
        String worldName = world.getName();
        SimpleWorldConfig worldConfig = WorldConfig.wc.dict.get(worldName);
        boolean builtin = worldConfig == null || worldConfig.battletower.builtinLoot;
        if (builtin) {
            List<BattleTowerLootSelector.LootRule> rules = new ArrayList<>();
            for (ItemStackNode node : TreasureList.TOP) {
                rules.add(new BattleTowerLootSelector.LootRule(node.chance, node.min, node.max));
            }
            for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(rules, random)) {
                ItemStack item = TreasureList.TOP[roll.ruleIndex()].is.clone();
                item.setAmount(roll.amount());
                inventory.addItem(item);
            }
        }
        if (worldConfig != null) {
            List<BattleTowerLootSelector.LootRule> rules = new ArrayList<>();
            for (LootNode node : worldConfig.battletower.loots) {
                rules.add(new BattleTowerLootSelector.LootRule(node.chance, node.min, node.max));
            }
            for (BattleTowerLootSelector.LootRoll roll : BattleTowerLootSelector.select(rules, random)) {
                ItemStack item = worldConfig.battletower.loots.get(roll.ruleIndex()).getItem();
                item.setAmount(roll.amount());
                inventory.addItem(item);
            }
        }
    }
}
