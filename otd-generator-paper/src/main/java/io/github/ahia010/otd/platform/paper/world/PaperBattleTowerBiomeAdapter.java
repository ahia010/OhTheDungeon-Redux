package io.github.ahia010.otd.platform.paper.world;

import io.github.ahia010.otd.generator.battletower.BattleTowerBiomeTag;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Biome;

import java.util.EnumSet;
import java.util.Set;

/**
 * 将 Paper 原版生物群系映射为 BattleTower 需要的领域标签。
 *
 * <p>映射逐项沿用旧版 BiomeDictionary.registerVanillaBiomes_v2 中与 BattleTower
 * 相关的十种标签，不依赖旧版 MultiVersion 或静态字典。未知或新增生物群系返回空集合，
 * 与旧字典没有注册类型时的行为一致。采样与 Bukkit 世界读取必须在服务器主线程进行。</p>
 */
public final class PaperBattleTowerBiomeAdapter {

    private static final Set<String> SANDY = Set.of(
            "BADLANDS", "BEACH", "DESERT", "WOODED_BADLANDS");
    private static final Set<String> COLD = Set.of(
            "COLD_OCEAN", "DEEP_COLD_OCEAN", "DEEP_FROZEN_OCEAN", "FROZEN_OCEAN",
            "FROZEN_PEAKS", "FROZEN_RIVER", "GROVE", "ICE_SPIKES", "JAGGED_PEAKS",
            "OLD_GROWTH_PINE_TAIGA", "SNOWY_BEACH", "SNOWY_PLAINS", "SNOWY_SLOPES",
            "SNOWY_TAIGA", "STONY_PEAKS", "TAIGA", "THE_END");
    private static final Set<String> SNOWY = Set.of(
            "FROZEN_OCEAN", "FROZEN_PEAKS", "FROZEN_RIVER", "GROVE", "ICE_SPIKES",
            "JAGGED_PEAKS", "SNOWY_BEACH", "SNOWY_PLAINS", "SNOWY_SLOPES",
            "SNOWY_TAIGA", "STONY_PEAKS");
    private static final Set<String> MOUNTAIN = Set.of(
            "ERODED_BADLANDS", "FROZEN_PEAKS", "GROVE", "JAGGED_PEAKS", "SNOWY_SLOPES",
            "STONY_PEAKS", "WINDSWEPT_FOREST", "WINDSWEPT_GRAVELLY_HILLS",
            "WINDSWEPT_HILLS", "WINDSWEPT_SAVANNA");
    private static final Set<String> HILLS = Set.of(
            "CHERRY_GROVE", "FLOWER_FOREST", "FROZEN_PEAKS", "GROVE", "ICE_SPIKES",
            "JAGGED_PEAKS", "OLD_GROWTH_BIRCH_FOREST", "SNOWY_SLOPES", "STONY_PEAKS",
            "WINDSWEPT_HILLS");
    private static final Set<String> WET = Set.of(
            "BAMBOO_JUNGLE", "BEACH", "JUNGLE", "MANGROVE_SWAMP", "SPARSE_JUNGLE",
            "STONY_SHORE", "SWAMP");
    private static final Set<String> OCEAN = Set.of(
            "COLD_OCEAN", "DEEP_COLD_OCEAN", "DEEP_FROZEN_OCEAN", "DEEP_LUKEWARM_OCEAN",
            "DEEP_OCEAN", "FROZEN_OCEAN", "LUKEWARM_OCEAN", "OCEAN", "WARM_OCEAN");
    private static final Set<String> RIVER = Set.of("FROZEN_RIVER", "RIVER");
    private static final Set<String> JUNGLE = Set.of("BAMBOO_JUNGLE", "JUNGLE", "SPARSE_JUNGLE");
    private static final Set<String> PLAINS = Set.of(
            "MEADOW", "PLAINS", "SAVANNA", "SAVANNA_PLATEAU");

    private PaperBattleTowerBiomeAdapter() {
    }

    /**
     * 读取指定位置的旧版等价生物群系标签。
     *
     * <p>与旧版 MultiVersion.Biome3D 一致：先读取地表高度，再向下一个方块取 Biome；
     * Y 小于等于 0 时固定使用 0。此方法会执行 Bukkit 世界读取，不得异步调用。</p>
     *
     * @param world 目标世界
     * @param x 方块 X 坐标
     * @param z 方块 Z 坐标
     * @return 不可变的 BattleTower 生物群系标签集合
     */
    public static Set<BattleTowerBiomeTag> tagsAt(World world, int x, int z) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower biome sampling must run on the server main thread");
        }
        int y = world.getHighestBlockYAt(x, z) - 1;
        y = y <= 0 ? 0 : y;
        return tags(world.getBiome(x, y, z));
    }

    /** 将一个已读取的 Bukkit Biome 映射为纯领域标签，供单元测试直接验证。 */
    public static Set<BattleTowerBiomeTag> tags(Biome biome) {
        if (biome == null) {
            return Set.of();
        }
        String name = biome.name();
        EnumSet<BattleTowerBiomeTag> tags = EnumSet.noneOf(BattleTowerBiomeTag.class);
        addIf(tags, SANDY.contains(name), BattleTowerBiomeTag.SANDY);
        addIf(tags, COLD.contains(name), BattleTowerBiomeTag.COLD);
        addIf(tags, SNOWY.contains(name), BattleTowerBiomeTag.SNOWY);
        addIf(tags, MOUNTAIN.contains(name), BattleTowerBiomeTag.MOUNTAIN);
        addIf(tags, HILLS.contains(name), BattleTowerBiomeTag.HILLS);
        addIf(tags, WET.contains(name), BattleTowerBiomeTag.WET);
        addIf(tags, OCEAN.contains(name), BattleTowerBiomeTag.OCEAN);
        addIf(tags, RIVER.contains(name), BattleTowerBiomeTag.RIVER);
        addIf(tags, JUNGLE.contains(name), BattleTowerBiomeTag.JUNGLE);
        addIf(tags, PLAINS.contains(name), BattleTowerBiomeTag.PLAINS);
        return Set.copyOf(tags);
    }

    private static void addIf(Set<BattleTowerBiomeTag> tags, boolean condition, BattleTowerBiomeTag tag) {
        if (condition) {
            tags.add(tag);
        }
    }
}
