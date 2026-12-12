package otd.dungeon.battletower;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

import io.github.ahia010.otd.generator.battletower.BattleTowerThemeCatalog;
import io.github.ahia010.otd.generator.battletower.BattleTowerThemeDefinition;
import io.github.ahia010.otd.generator.battletower.BattleTowerType;

/** Resolves pure Battle Tower theme data into Paper/Bukkit block types. */
final class BattleTowerThemeAdapter {
    private BattleTowerThemeAdapter() {
    }

    static ResolvedTheme resolve(int legacyOrdinal) {
        BattleTowerType type = BattleTowerType.fromLegacyOrdinal(legacyOrdinal);
        BattleTowerThemeDefinition definition = BattleTowerThemeCatalog.get(type);
        return new ResolvedTheme(type, definition.name(),
                Material.valueOf(definition.wallMaterialId()),
                Material.valueOf(definition.lightMaterialId()),
                Bukkit.createBlockData(definition.floorBlockData()),
                Material.valueOf(definition.stairMaterialId()));
    }

    record ResolvedTheme(BattleTowerType type, String name, Material wallMaterial,
                         Material lightMaterial, BlockData floorData, Material stairMaterial) {
        boolean enabled() {
            return type != BattleTowerType.NULL;
        }

        int legacyOrdinal() {
            return type.legacyOrdinal();
        }
    }
}
