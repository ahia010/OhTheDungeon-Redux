package otd.dungeon.battletower;

import org.bukkit.World;

import otd.config.EnumType.ChestType;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;

/**
 * Reads the legacy per-world Battle Tower settings at their original decision points.
 */
public final class BattleTowerWorldConfigAdapter {

    private static final int DEFAULT_BOTTOM = 5;

    private BattleTowerWorldConfigAdapter() {
    }

    public static int bottom(World world) {
        int bottom = DEFAULT_BOTTOM;
        if (WorldConfig.wc.dict.containsKey(world.getName())) {
            SimpleWorldConfig config = WorldConfig.wc.dict.get(world.getName());
            bottom = config.worldParameter.bottom;
        }
        return bottom;
    }

    /**
     * Called only for reward floors, preserving the old lazy world-config lookup.
     */
    static boolean useShulkerBox(World world) {
        boolean useShulkerBox = true;
        if (WorldConfig.wc.dict.containsKey(world.getName())) {
            SimpleWorldConfig config = WorldConfig.wc.dict.get(world.getName());
            if (config.battletower.chest == ChestType.CHEST) {
                useShulkerBox = false;
            }
        }
        return useShulkerBox;
    }
}
