package io.github.ahia010.otd.generator.battletower;

import java.util.List;

/** Canonical, ordered Battle Tower theme definitions matching the legacy enum. */
public final class BattleTowerThemeCatalog {
    private static final List<BattleTowerThemeDefinition> THEMES = List.of(
            new BattleTowerThemeDefinition(BattleTowerType.NULL, "null", "AIR", "AIR",
                    "minecraft:air", "AIR"),
            new BattleTowerThemeDefinition(BattleTowerType.COBBLESTONE, "cobblestone", "COBBLESTONE", "TORCH",
                    "minecraft:stone_slab[type=double]", "STONE_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.MOSSY_COBBLESTONE, "cobblestonemossy",
                    "MOSSY_COBBLESTONE", "TORCH", "minecraft:stone_slab[type=double]", "STONE_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.SANDSTONE, "sandstone", "SANDSTONE", "TORCH",
                    "minecraft:sandstone_slab[type=double]", "SANDSTONE_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.ICE, "ice", "ICE", "AIR",
                    "minecraft:clay", "OAK_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.SMOOTH_STONE, "smoothstone", "STONE", "TORCH",
                    "minecraft:petrified_oak_slab[type=double]", "STONE_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.NETHERRACK, "netherrack", "NETHERRACK", "GLOWSTONE",
                    "minecraft:soul_sand", "NETHER_BRICK_STAIRS"),
            new BattleTowerThemeDefinition(BattleTowerType.JUNGLE, "jungle", "MOSSY_COBBLESTONE", "COBWEB",
                    "minecraft:dirt", "JUNGLE_STAIRS")
    );

    private BattleTowerThemeCatalog() {
    }

    public static List<BattleTowerThemeDefinition> themes() {
        return THEMES;
    }

    public static BattleTowerThemeDefinition get(BattleTowerType type) {
        return THEMES.get(type.legacyOrdinal());
    }
}
