package otd.dungeon.battletower;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

import io.github.ahia010.otd.generator.battletower.BattleTowerBlockPlan;

/**
 * Executes the platform-neutral Battle Tower shell plan against a Bukkit world.
 */
final class BattleTowerShellAdapter {

    private BattleTowerShellAdapter() {
    }

    static void apply(World world, int originX, int originY, int originZ,
                      BattleTowerBlockPlan.Operation operation, Material wallMaterial,
                      BlockData floorData, Material stairMaterial, int floor) {
        int x = originX + operation.x();
        int y = originY + operation.y();
        int z = originZ + operation.z();
        switch (operation.action()) {
            case WALL -> buildWallPiece(world, x, y, z, wallMaterial, floor, operation.y());
            case WALL_AND_FILL_TO_GROUND -> buildWallPiece(world, x, y, z, wallMaterial, floor, 4);
            case FLOOR -> world.getBlockAt(x, y, z).setBlockData(floorData, false);
            case CLEAR -> world.getBlockAt(x, y, z).setType(Material.AIR, false);
            case CLEAR_IF_NOT_CHEST -> {
                if (world.getBlockAt(x, y, z).getType() != Material.CHEST) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
            }
            case STAIR -> {
                Directional direction = (Directional) Bukkit.createBlockData(stairMaterial);
                direction.setFacing(BlockFace.EAST);
                world.getBlockAt(x, y, z).setBlockData(direction, false);
            }
        }
    }

    private static void buildWallPiece(World world, int x, int y, int z,
                                       Material wallMaterial, int floor, int floorIterator) {
        world.getBlockAt(x, y, z).setType(wallMaterial, false);
        if (floor == 1 && floorIterator == 4) {
            fillTowerBaseToGround(world, x, y, z, wallMaterial);
        }
    }

    private static void fillTowerBaseToGround(World world, int x, int y, int z, Material material) {
        int currentY = y - 1;
        while (currentY > 0 && !world.getBlockAt(x, currentY, z).getType().isSolid()) {
            world.getBlockAt(x, currentY, z).setType(material, true);
            currentY--;
        }
    }
}
