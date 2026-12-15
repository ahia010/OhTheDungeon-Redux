package otd.spawn;

import java.util.Random;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import otd.Main;

/**
 * 钥匙掉落服务 —— 在怪物生成时按概率掉落钥匙。
 * 由 SpawnerListener 在 spawnerNormalLogic() 中调用。
 */
public class KeyDropService {

    private static final Random rand = new Random();

    /**
     * 怪物生成时检查是否掉落钥匙
     * @param entity 生成的怪物
     * @param config 生成器配置
     * @param chestId 钥匙对应的箱子 ID
     */
    public static void onMobSpawn(Entity entity, SpawnerConfig config, String chestId) {
        if (config == null || config.keyDrop == null || !config.keyDrop.enabled) return;
        if (chestId == null || chestId.isEmpty()) return;

        if (rand.nextDouble() < config.keyDrop.chance) {
            int keys = config.keyDrop.minKeys + rand.nextInt(
                    Math.max(1, config.keyDrop.maxKeys - config.keyDrop.minKeys + 1));

            KeyItem keyItem = new KeyItem(
                    config.keyDrop.keyItem,
                    config.keyDrop.keyName,
                    config.keyDrop.keyLore);

            Location loc = entity.getLocation();
            for (int i = 0; i < keys; i++) {
                ItemStack key = keyItem.create(chestId);
                // 在怪物位置附近随机偏移掉落
                Location dropLoc = loc.clone().add(
                        rand.nextDouble() * 2 - 1,
                        0.5,
                        rand.nextDouble() * 2 - 1);
                entity.getWorld().dropItemNaturally(dropLoc, key);
            }
            Main.mainInstance.getLogger().info("[KeyDrop] Dropped " + keys + " key(s) for chest '" + chestId + "'");
        }
    }
}

