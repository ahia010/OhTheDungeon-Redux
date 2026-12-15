package otd.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import otd.Main;
import otd.config.content.DungeonContent;
import otd.config.content.DungeonContentRegistry;
import otd.spawn.KeyItem;
import otd.util.ChatManager;
import otd.util.ChatManager.MessageType;

/**
 * 宝箱锁定监听器 —— 拦截右键开箱（需钥匙）和破坏箱子（锁定时不可破坏）。
 * 箱子锁定状态由 dungeons/<dungeon>.yml 的 chests 配置决定。
 */
public class ChestLockListener implements Listener {

    /**
     * 右键箱子：检查是否需要钥匙
     */
    @EventHandler
    public void onChestInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.CHEST) return;

        Block block = event.getClickedBlock();
        if (!(block.getState() instanceof Chest)) return;
        Chest chest = (Chest) block.getState();

        // 查找箱子所属副本的内容配置
        DungeonContent content = findDungeonContent(block);
        if (content == null || content.chests == null) return;

        // 检查箱子是否在锁定列表中
        for (DungeonContent.ChestDef chestDef : content.chests) {
            if (chestDef.keyRequired && isLockedChest(chest, chestDef.id)) {
                Player player = event.getPlayer();
                if (player == null) return;

                // 检查玩家是否有对应钥匙
                ItemStack key = findKeyInInventory(player, chestDef.id);
                if (key == null) {
                    event.setCancelled(true);
                    ChatManager.getInstance().sendWarning(player, "§e这个箱子被锁定了，需要钥匙才能开启！");
                    return;
                }

                // 消耗一把钥匙
                key.setAmount(key.getAmount() - 1);
                ChatManager.getInstance().sendSuccess(player, "§a你用钥匙打开了箱子！");
                // 解锁箱子（移除 PDC 锁定标记）
                unlockChest(chest);
                return;
            }
        }
    }

    /**
     * 破坏箱子：检查是否锁定且不可破坏
     */
    @EventHandler
    public void onChestBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.CHEST) return;
        if (!(block.getState() instanceof Chest)) return;

        DungeonContent content = findDungeonContent(block);
        if (content == null || content.chests == null) return;

        for (DungeonContent.ChestDef chestDef : content.chests) {
            if (chestDef.locked && !chestDef.breakableBeforeOpen && isLockedChest((Chest) block.getState(), chestDef.id)) {
                Player player = event.getPlayer();
                event.setCancelled(true);
                ChatManager.getInstance().sendWarning(player, "§e这个箱子已锁定，无法在打开前破坏！");
                return;
            }
        }
    }

    /**
     * 查找箱子所属副本的内容配置
     * TODO: 当前简化实现，后续通过 DungeonLog 精确定位
     */
    private DungeonContent findDungeonContent(Block block) {
        // 简化实现：遍历所有已注册副本，检查箱子是否在副本范围内
        // 后续集成 DungeonLog 精确定位
        DungeonContentRegistry registry = DungeonContentRegistry.getInstance(Main.instance);
        for (String dungeonName : registry.getRegisteredDungeons()) {
            DungeonContent content = registry.get(dungeonName);
            if (content != null && content.chests != null) {
                return content;
            }
        }
        return null;
    }

    /**
     * 检查箱子是否处于锁定状态（PDC 标记）
     */
    private boolean isLockedChest(Chest chest, String chestId) {
        // 检查箱子 PDC 是否有 otd:locked 标记
        org.bukkit.NamespacedKey lockedKey = new org.bukkit.NamespacedKey(Main.instance, "locked");
        return chest.getPersistentDataContainer().has(lockedKey, org.bukkit.persistence.PersistentDataType.BYTE);
    }

    /**
     * 解锁箱子（移除 PDC 锁定标记）
     */
    private void unlockChest(Chest chest) {
        org.bukkit.NamespacedKey lockedKey = new org.bukkit.NamespacedKey(Main.instance, "locked");
        chest.getPersistentDataContainer().remove(lockedKey);
        chest.update();
    }

    /**
     * 在玩家背包中查找对应 ID 的钥匙
     */
    private ItemStack findKeyInInventory(Player player, String chestId) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (KeyItem.isKey(item)) {
                String keyChestId = KeyItem.getChestId(item);
                if (chestId.equals(keyChestId)) {
                    return item;
                }
            }
        }
        return null;
    }
}