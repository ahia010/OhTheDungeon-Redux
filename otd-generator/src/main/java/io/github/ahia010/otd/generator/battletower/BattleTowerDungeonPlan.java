package io.github.ahia010.otd.generator.battletower;

import java.util.List;
import java.util.Objects;

/**
 * Complete immutable geometry plan for one Battle Tower, assembled from the
 * previously independent height, floor and block-layout policies.
 *
 * <p>This is still a planning model: Bukkit world reads and mutations, random
 * mob/chest decisions that depend on runtime configuration, and event delivery
 * remain in the platform execution layer.</p>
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
