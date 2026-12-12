package otd.dungeon.battletower;

import org.bukkit.World;

import otd.config.EnumType.ChestType;
import otd.config.SimpleWorldConfig;
import otd.config.WorldConfig;

/**
 * 在旧版决策发生的原始时点读取各世界的 BattleTower 配置。
 */
public final class BattleTowerWorldConfigAdapter {

    private static final int DEFAULT_BOTTOM = 5;

    private BattleTowerWorldConfigAdapter() {
    }

    /** 读取世界生成下界；未配置该世界时使用默认值 5。 */
    public static int bottom(World world) {
        int bottom = DEFAULT_BOTTOM;
        if (WorldConfig.wc.dict.containsKey(world.getName())) {
            SimpleWorldConfig config = WorldConfig.wc.dict.get(world.getName());
            bottom = config.worldParameter.bottom;
        }
        return bottom;
    }

    /**
     * 仅在奖励层调用，保留旧版延迟读取世界配置的行为，避免提前触发配置访问。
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
