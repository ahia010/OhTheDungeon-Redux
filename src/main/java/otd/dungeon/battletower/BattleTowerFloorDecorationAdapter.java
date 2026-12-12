package otd.dungeon.battletower;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;

/**
 * 按旧版放置顺序执行 BattleTower 楼层固定装饰。
 */
final class BattleTowerFloorDecorationAdapter {

    private BattleTowerFloorDecorationAdapter() {
    }

    /** 按布局偏移列表放置墙体加固方块。 */
    static void placeReinforcements(World world, int x, int y, int z,
                                    List<Offset> positions, Material material) {
        for (Offset offset : positions) {
            world.getBlockAt(x + offset.x(), y + offset.y(), z + offset.z())
                    .setType(material, false);
        }
    }

    /** 按布局偏移列表放置宝箱基座地板。 */
    static void placeChestPedestals(World world, int x, int y, int z,
                                    List<Offset> positions, org.bukkit.block.data.BlockData floorData) {
        for (Offset offset : positions) {
            world.getBlockAt(x + offset.x(), y + offset.y(), z + offset.z())
                    .setBlockData(floorData, false);
        }
    }

    /** 放置楼层灯光；火把使用预定义 BlockData，其余灯光直接设置材质。 */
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
