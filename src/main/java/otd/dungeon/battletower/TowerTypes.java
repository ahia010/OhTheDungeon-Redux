package otd.dungeon.battletower;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

import io.github.ahia010.otd.generator.battletower.BattleTowerType;

/**
 * Legacy enum-name compatibility bridge. Theme material definitions now live
 * in the platform-neutral generator catalog.
 */
public enum TowerTypes {
    Null(BattleTowerType.NULL),
    CobbleStone(BattleTowerType.COBBLESTONE),
    CobbleStoneMossy(BattleTowerType.MOSSY_COBBLESTONE),
    SandStone(BattleTowerType.SANDSTONE),
    Ice(BattleTowerType.ICE),
    SmoothStone(BattleTowerType.SMOOTH_STONE),
    Netherrack(BattleTowerType.NETHERRACK),
    Jungle(BattleTowerType.JUNGLE);

    private final BattleTowerType type;

    TowerTypes(BattleTowerType type) {
        this.type = type;
    }

    BattleTowerType type() {
        return type;
    }

    Material getWallBlockMaterial() {
        return BattleTowerThemeAdapter.resolve(type.legacyOrdinal()).wallMaterial();
    }

    Material getLightBlockMaterial() {
        return BattleTowerThemeAdapter.resolve(type.legacyOrdinal()).lightMaterial();
    }

    BlockData getFloorBlockData() {
        return BattleTowerThemeAdapter.resolve(type.legacyOrdinal()).floorData();
    }

    Material getStairBlockMaterial() {
        return BattleTowerThemeAdapter.resolve(type.legacyOrdinal()).stairMaterial();
    }

    public String getName() {
        return io.github.ahia010.otd.generator.battletower.BattleTowerThemeCatalog
                .get(type).name();
    }
}
