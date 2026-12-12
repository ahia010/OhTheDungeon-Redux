package io.github.ahia010.otd.platform.paper.block;

import io.github.ahia010.otd.generator.battletower.BattleTowerThemeDefinition;
import io.github.ahia010.otd.generator.battletower.BattleTowerType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

import java.util.Objects;

/**
 * 已解析为 Paper 类型的 BattleTower 主题材质。
 *
 * <p>生成器模块只保存材质 ID 字符串；本记录在 Paper 边界将其解析为 Bukkit
 * Material/BlockData，供方块执行器使用。创建过程不读取世界，但 BlockData 的创建
 * 仍应在服务器主线程完成，以避免平台对象跨线程使用。</p>
 */
public record PaperBattleTowerTheme(
        BattleTowerType type,
        String name,
        Material wallMaterial,
        Material lightMaterial,
        BlockData floorData,
        Material stairMaterial
) {
    public PaperBattleTowerTheme {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(wallMaterial, "wallMaterial");
        Objects.requireNonNull(lightMaterial, "lightMaterial");
        Objects.requireNonNull(floorData, "floorData");
        Objects.requireNonNull(stairMaterial, "stairMaterial");
    }

    /**
     * 将纯 Java 主题定义解析为 Bukkit 材质与方块数据。
     *
     * @param definition 生成器模块提供的主题定义
     * @return 可直接交给 Paper 方块执行器使用的主题对象
     * @throws IllegalArgumentException 材质 ID 无法映射到当前服务端 Material 时抛出
     */
    public static PaperBattleTowerTheme resolve(BattleTowerThemeDefinition definition) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower theme resolution must run on the server main thread");
        }
        Objects.requireNonNull(definition, "definition");
        return new PaperBattleTowerTheme(
                definition.type(),
                definition.name(),
                Material.valueOf(definition.wallMaterialId()),
                Material.valueOf(definition.lightMaterialId()),
                Bukkit.createBlockData(definition.floorBlockData()),
                Material.valueOf(definition.stairMaterialId())
        );
    }

    /** NULL 主题不启用刷怪笼、宝箱和洞口等主题专属内容。 */
    public boolean enabled() {
        return type != BattleTowerType.NULL;
    }
}
