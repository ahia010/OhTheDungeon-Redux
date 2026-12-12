package otd.dungeon.battletower;

import java.util.List;
import java.util.Random;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import otd.api.event.ChestEvent;
import otd.world.DungeonType;

/**
 * 执行延迟宝箱放置、库存填充以及宝箱事件派发。
 */
final class BattleTowerChestPlacementAdapter {

    private BattleTowerChestPlacementAdapter() {
    }

    /**
     * 按收集顺序放置宝箱；容器放置后立即填充战利品并同步派发 ChestEvent。
     * @param world 目标世界，必须在主线程调用
     * @param random 与楼层生成共享的随机数流
     * @param placements 各楼层按原顺序收集的宝箱位置
     */
    static void placeAll(World world, Random random, List<Placement> placements) {
        for (Placement placement : placements) {
            Location location = placement.location();
            Material material = placement.material();
            world.getBlockAt(location).setType(material, true);
            if (material == Material.SHULKER_BOX || material == Material.CHEST) {
                BattleTowerChestLootAdapter.populate(world, world.getBlockAt(location), random);
                ChestEvent event = new ChestEvent(DungeonType.BattleTower, "", location);
                Bukkit.getServer().getPluginManager().callEvent(event);
            }
        }
    }

    /** 表示一个待延迟放置的容器方块及其世界坐标。 */
    record Placement(Location location, Material material) {
        Placement {
            if (location == null || material == null) {
                throw new IllegalArgumentException("Chest placement location and material are required");
            }
        }
    }
}
