package otd.dungeon.battletower;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;

/**
 * Executes fixed Battle Tower floor decorations in their legacy placement order.
 */
final class BattleTowerFloorDecorationAdapter {

    private BattleTowerFloorDecorationAdapter() {
    }

    static void placeReinforcements(World world, int x, int y, int z,
                                    List<Offset> positions, Material material) {
        for (Offset offset : positions) {
            world.getBlockAt(x + offset.x(), y + offset.y(), z + offset.z())
                    .setType(material, false);
        }
    }

    static void placeChestPedestals(World world, int x, int y, int z,
                                    List<Offset> positions, org.bukkit.block.data.BlockData floorData) {
        for (Offset offset : positions) {
            world.getBlockAt(x + offset.x(), y + offset.y(), z + offset.z())
                    .setBlockData(floorData, false);
        }
    }

    static void placeLights(World world, int x, int y, int z,
                            List<Offset> positions, Material lightMaterial) {
        for (Offset offset : positions) {
            Block block = world.getBlockAt(x + offset.x(), y + offset.y(), z + offset.z());
            if (lightMaterial == Material.TORCH) {
                block.setBlockData(BlockConst.TORCH, false);
            } else {
                block.setType(lightMaterial, false);
            }
        }
    }
}
