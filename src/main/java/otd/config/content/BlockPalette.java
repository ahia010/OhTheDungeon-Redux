package otd.config.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.bukkit.Material;

/**
 * 方块调色板 —— 从 YAML 加载方块列表，支持按权重随机选取。
 */
public class BlockPalette {

    /** 墙体方块列表 */
    public List<Material> wall = new ArrayList<>();

    /** 地面方块列表 */
    public List<Material> floor = new ArrayList<>();

    /** 天花板方块列表 */
    public List<Material> ceiling = new ArrayList<>();

    /** 装饰方块定义 */
    public List<DecorationDef> decoration = new ArrayList<>();

    /**
     * 从列表中随机选取一个方块
     * @param list 方块列表
     * @param rand 随机数生成器
     * @return 随机方块，若列表为空返回 AIR
     */
    public static Material randomFrom(List<Material> list, Random rand) {
        if (list == null || list.isEmpty()) return Material.AIR;
        return list.get(rand.nextInt(list.size()));
    }

    /**
     * 装饰方块定义
     */
    public static class DecorationDef {
        public String id;
        public double chance;
        public List<Material> materials;
    }
}

