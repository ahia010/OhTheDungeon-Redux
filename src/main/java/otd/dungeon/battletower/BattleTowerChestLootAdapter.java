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

/** Paper/Bukkit adapter for populating generated Battle Tower containers. */
final class BattleTowerChestLootAdapter {
    private BattleTowerChestLootAdapter() {}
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
