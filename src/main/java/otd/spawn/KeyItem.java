package otd.spawn;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import otd.Main;

/**
 * 钥匙物品定义 —— 封装材质、显示名、lore、PDC 标记。
 * 一把钥匙只能开对应 ID 的箱子（PDC key_id 标记）。
 */
public class KeyItem {

    private final Material material;
    private final String displayName;
    private final List<String> lore;
    private final NamespacedKey pdcKey;

    public KeyItem(Material material, String displayName, List<String> lore) {
        this.material = material;
        this.displayName = displayName;
        this.lore = lore;
        this.pdcKey = new NamespacedKey(Main.instance, "key_id");
    }

    /**
     * 创建钥匙物品
     * @param chestId 箱子 ID（PDC 标记值，一把钥匙只能开对应箱子）
     * @return 钥匙 ItemStack
     */
    public ItemStack create(String chestId) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(displayName);
        if (lore != null && !lore.isEmpty()) {
            meta.setLore(lore);
        }
        meta.getPersistentDataContainer().set(pdcKey, PersistentDataType.STRING, chestId);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * 检查物品是否是钥匙
     * @param item 待检查物品
     * @return 是否是钥匙
     */
    public static boolean isKey(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(
                new NamespacedKey(Main.instance, "key_id"), PersistentDataType.STRING);
    }

    /**
     * 获取钥匙对应的箱子 ID
     * @param item 钥匙物品
     * @return 箱子 ID，非钥匙返回 null
     */
    public static String getChestId(ItemStack item) {
        if (!isKey(item)) return null;
        return item.getItemMeta().getPersistentDataContainer().get(
                new NamespacedKey(Main.instance, "key_id"), PersistentDataType.STRING);
    }
}

