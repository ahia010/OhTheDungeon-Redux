package otd.util;

import java.util.List;
import java.util.Random;

import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.ChunkGenerator.ChunkData;

import otd.config.content.DungeonContent;
import otd.config.content.DungeonContentRegistry;
import otd.lib.ZoneWorld;
import otd.lib.async.AsyncWorldEditor;

/**
 * 水下建筑放置工具 —— 在海洋/河流等群系中将建筑沉入海平面以下。
 * 复用项目已有的 Later 机制触发水流动。
 */
public class UnderwaterPlacement {

    private static final Random rand = new Random();

    /**
     * 检查是否应启用水下建筑
     * @param world 世界
     * @param chunk 区块
     * @return 是否启用水下建筑
     */
    public static boolean shouldApplyUnderwater(World world, Chunk chunk, DungeonContent content) {
        if (content == null || content.placement == null || !content.placement.enabled) return false;

        // 群系检查：biomes 列表为空 = 所有群系都生效
        List<String> biomes = content.placement.biomes;
        if (biomes != null && !biomes.isEmpty()) {
            Biome biome = world.getBiome(chunk.getX() * 16 + 8, chunk.getZ() * 16 + 8);
            String biomeName = biome.name();
            boolean found = false;
            for (String b : biomes) {
                if (b.equalsIgnoreCase(biomeName)) {
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    /**
     * 应用水下建筑放置
     * @param world 世界
     * @param chunk 区块
     * @param content 副本内容配置
     * @param asyncWorld AsyncWorldEditor
     */
    public static void applyUnderwater(World world, Chunk chunk, DungeonContent content,
            AsyncWorldEditor asyncWorld) {
        if (!shouldApplyUnderwater(world, chunk, content)) return;

        int seaLevel = world.getSeaLevel();
        int offset = content.placement.seaLevelOffset;
        int targetY = seaLevel + offset - 10; // 建筑沉到海平面以下

        // 替换外壳材质为水下可见材质
        Material wallMat = content.placement.wallMaterial;
        if (wallMat != null) {
            // TODO: 在 AsyncWorldEditor 中替换建筑外壳方块
        }

        // 填充内部空间为水
        if (content.placement.waterFlow) {
            // 注册 Later 任务触发水流动
            // 复用 otd.lib.async.later 机制
        }
    }
}

