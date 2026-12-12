package io.github.ahia010.otd.platform.paper.block;

import io.github.ahia010.otd.generator.battletower.BattleTowerBlockPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

import java.util.List;
import java.util.Objects;

/**
 * BattleTower 外壳与固定装饰的 Paper 世界执行器。
 *
 * <p>本类只负责把纯 Java 计划转换为 Bukkit 方块操作，不负责主题选择、随机决策、
 * 刷怪笼、战利品、事件或配置读取。所有公开方法都会校验主线程；调用方必须先完成
 * 规划，再按旧版楼层顺序依次调用外壳、加固、宝箱基座和灯光方法。不得重排操作列表，
 * 也不得把这些方法放入异步任务。</p>
 */
public final class PaperBattleTowerBlockExecutor {

    /**
     * 按纯 Java 操作列表逐项修改楼层外壳。
     *
     * @param world 目标世界，必须在服务器主线程访问
     * @param originX 塔中心 X 坐标
     * @param originY 当前楼层基准 Y 坐标
     * @param originZ 塔中心 Z 坐标
     * @param operations 规划阶段生成的有序方块操作列表
     * @param wallMaterial 当前主题墙体材质
     * @param floorData 当前主题地板方块数据
     * @param stairMaterial 当前主题楼梯材质，必须支持 Directional
     * @param floor 当前楼层编号；仅用于保留首层向地面填充规则
     */
    public void applyShell(World world, int originX, int originY, int originZ,
                           List<BattleTowerBlockPlan.Operation> operations,
                           Material wallMaterial, BlockData floorData,
                           Material stairMaterial, int floor) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(operations, "operations");
        Objects.requireNonNull(wallMaterial, "wallMaterial");
        Objects.requireNonNull(floorData, "floorData");
        Objects.requireNonNull(stairMaterial, "stairMaterial");

        for (BattleTowerBlockPlan.Operation operation : operations) {
            int x = originX + operation.x();
            int y = originY + operation.y();
            int z = originZ + operation.z();
            switch (operation.action()) {
                case WALL -> buildWallPiece(world, x, y, z, wallMaterial, floor, operation.y());
                case WALL_AND_FILL_TO_GROUND -> buildWallPiece(world, x, y, z, wallMaterial, floor, 4);
                case FLOOR -> world.getBlockAt(x, y, z).setBlockData(floorData, false);
                case CLEAR -> world.getBlockAt(x, y, z).setType(Material.AIR, false);
                case CLEAR_IF_NOT_CHEST -> {
                    // 兼容旧实现：这里只保护普通 CHEST，不额外改变对其他容器材质的处理。
                    if (world.getBlockAt(x, y, z).getType() != Material.CHEST) {
                        world.getBlockAt(x, y, z).setType(Material.AIR, false);
                    }
                }
                case STAIR -> {
                    BlockData data = Bukkit.createBlockData(stairMaterial);
                    if (!(data instanceof Directional directional)) {
                        throw new IllegalArgumentException("BattleTower stair material must be directional");
                    }
                    directional.setFacing(BlockFace.EAST);
                    world.getBlockAt(x, y, z).setBlockData(directional, false);
                }
            }
        }
    }

    /** 按计划坐标顺序放置楼层加固方块；每次修改均在主线程同步完成。 */
    public void placeReinforcements(World world, int originX, int floorY, int originZ,
                                    List<Offset> positions, Material material) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(material, "material");
        for (Offset offset : positions) {
            world.getBlockAt(originX + offset.x(), floorY + offset.y(), originZ + offset.z())
                    .setType(material, false);
        }
    }

    /** 按计划坐标顺序放置宝箱基座地板，不在此方法中创建或填充容器。 */
    public void placeChestPedestals(World world, int originX, int floorY, int originZ,
                                    List<Offset> positions, BlockData floorData) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(floorData, "floorData");
        for (Offset offset : positions) {
            world.getBlockAt(originX + offset.x(), floorY + offset.y(), originZ + offset.z())
                    .setBlockData(floorData, false);
        }
    }

    /**
     * 按计划坐标顺序放置灯光。火把使用 Bukkit 创建的默认朝向方块数据；
     * 其他灯光直接设置材质，与旧版分支行为一致。
     */
    public void placeLights(World world, int originX, int floorY, int originZ,
                            List<Offset> positions, Material lightMaterial) {
        requireMainThread();
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(lightMaterial, "lightMaterial");
        BlockData torchData = lightMaterial == Material.TORCH
                ? Bukkit.createBlockData(Material.TORCH) : null;
        for (Offset offset : positions) {
            Block block = world.getBlockAt(originX + offset.x(), floorY + offset.y(), originZ + offset.z());
            if (torchData != null) {
                block.setBlockData(torchData, false);
            } else {
                block.setType(lightMaterial, false);
            }
        }
    }

    /**
     * 放置墙体，并在首层指定墙面位置向下填充至旧版边界。
     * 填充过程遇到实心方块或 Y=0 即停止；不改为世界 minHeight，
     * 因为这会改变历史生成结果。
     */
    private static void buildWallPiece(World world, int x, int y, int z,
                                       Material material, int floor, int floorIterator) {
        world.getBlockAt(x, y, z).setType(material, false);
        if (floor == 1 && floorIterator == 4) {
            int currentY = y - 1;
            while (currentY > 0 && !world.getBlockAt(x, currentY, z).getType().isSolid()) {
                world.getBlockAt(x, currentY, z).setType(material, true);
                currentY--;
            }
        }
    }

    /** Bukkit 世界与方块 API 只能在服务器主线程调用。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower world execution must run on the server main thread");
        }
    }
}
