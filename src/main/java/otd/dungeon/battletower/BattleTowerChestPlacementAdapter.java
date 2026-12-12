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
 * Executes deferred chest placement, inventory population and chest events.
 */
final class BattleTowerChestPlacementAdapter {

    private BattleTowerChestPlacementAdapter() {
    }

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

    record Placement(Location location, Material material) {
        Placement {
            if (location == null || material == null) {
                throw new IllegalArgumentException("Chest placement location and material are required");
            }
        }
    }
}
