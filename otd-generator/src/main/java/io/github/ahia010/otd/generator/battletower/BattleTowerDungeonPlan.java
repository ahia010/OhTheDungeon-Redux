package io.github.ahia010.otd.generator.battletower;

import java.util.List;
import java.util.Objects;

/**
 * 单座 BattleTower 的完整不可变几何计划，由高度、楼层和方块布局规则组合而成。
 *
 * <p>该对象仅描述几何规划，不直接访问 Bukkit 世界或修改方块。依赖运行时配置的
 * 怪物/宝箱随机决策、世界检查、事件派发和实际方块放置仍由 Paper 执行层负责。
 * 楼层列表保留生成顺序，执行器不得随意重排，以免改变旧版生成行为。</p>
 */
public record BattleTowerDungeonPlan(
        BattleTowerThemeDefinition theme,
        boolean underground,
        BattleTowerHeightPlan heightPlan,
        List<BattleTowerFloorPlan> floors
) {
    public BattleTowerDungeonPlan {
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(heightPlan, "heightPlan");
        floors = List.copyOf(Objects.requireNonNull(floors, "floors"));
    }

    /**
     * 根据中心高度、世界下界、地表/地下模式和塔类型构建完整几何计划。
     * @param centerY 塔中心的目标 Y 坐标
     * @param worldBottom 世界允许的最低 Y 坐标
     * @param underground 是否按地下塔规则生成
     * @param type 旧版塔类型对应的兼容枚举
     */
    public static BattleTowerDungeonPlan create(
            int centerY, int worldBottom, boolean underground, BattleTowerType type) {
        Objects.requireNonNull(type, "type");
        BattleTowerThemeDefinition theme = BattleTowerThemeCatalog.get(type);
        BattleTowerHeightPlan heightPlan =
                BattleTowerHeightPlan.create(centerY, worldBottom, underground);
        List<BattleTowerFloorPlan> floors = BattleTowerGenerationPlan.create(
                        heightPlan, underground, type.legacyOrdinal())
                .stream()
                .map(floor -> BattleTowerFloorPlan.create(floor, underground))
                .toList();
        return new BattleTowerDungeonPlan(theme, underground, heightPlan, floors);
    }
}
