package io.github.ahia010.otd.generator.battletower;

import java.util.Objects;

/** Immutable material identifiers for one Battle Tower theme; contains no Bukkit types. */
public record BattleTowerThemeDefinition(
        BattleTowerType type,
        String name,
        String wallMaterialId,
        String lightMaterialId,
        String floorBlockData,
        String stairMaterialId
) {
    public BattleTowerThemeDefinition {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(wallMaterialId, "wallMaterialId");
        Objects.requireNonNull(lightMaterialId, "lightMaterialId");
        Objects.requireNonNull(floorBlockData, "floorBlockData");
        Objects.requireNonNull(stairMaterialId, "stairMaterialId");
    }
}
