package otd.dungeon.battletower;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

import io.github.ahia010.otd.generator.battletower.BattleTowerBlockPlan;

/**
 * 将平台无关的 BattleTower 外壳方块操作计划应用到 Bukkit 世界。
 */
final class BattleTowerShellAdapter {

    private BattleTowerShellAdapter() {
    }

    /** 按计划中的操作类型设置墙体、地板、空气或楼梯；操作列表顺序不得改变。 */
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

    /** 从塔底指定位置向下填充，遇到实心方块或 Y=0 边界即停止。 */
    private static void fillTowerBaseToGround(World world, int x, int y, int z, Material material) {
        int currentY = y - 1;
        while (currentY > 0 && !world.getBlockAt(x, currentY, z).getType().isSolid()) {
            world.getBlockAt(x, currentY, z).setType(material, true);
            currentY--;
        }
    }
}
