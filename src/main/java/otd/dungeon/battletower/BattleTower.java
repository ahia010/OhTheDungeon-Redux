/* 
 * Copyright (C) 2021 shadow
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package otd.dungeon.battletower;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.bukkit.World;

import io.github.ahia010.otd.generator.battletower.BattleTowerDungeonPlan;
import io.github.ahia010.otd.generator.battletower.BattleTowerType;

/**
 * BattleTower 旧版 Bukkit 世界构建入口。
 * <p>先解析旧版主题编号并读取世界下界，再构建纯 Java 几何计划；随后严格按楼层顺序执行
 * 方块、装饰、刷怪笼和洞口操作，最后统一放置延迟宝箱。此类仍调用旧配置和 Bukkit 适配器，
 * 尚不是新 Paper 平台运行时入口。</p>
 */
public class BattleTower {

    /**
     * 按指定中心坐标和主题生成整座塔。
     * @param world 目标 Bukkit 世界；所有世界读取和修改均须在服务器主线程进行
     * @param random 共享随机数流；不得在执行适配器之间重新创建或重排随机调用
     * @param ix 塔中心 X 坐标
     * @param jy 采样得到的中心 Y 坐标
     * @param kz 塔中心 Z 坐标
     * @param towerchoice 旧版主题枚举序号
     * @param underground 是否按地下塔布局生成
     */
    public static void generate(World world, Random random, int ix, int jy, int kz, int towerchoice,
                                boolean underground) {
        BattleTowerThemeAdapter.ResolvedTheme theme = BattleTowerThemeAdapter.resolve(towerchoice);
        int bottom = BattleTowerWorldConfigAdapter.bottom(world);
        BattleTowerDungeonPlan plan = BattleTowerDungeonPlan.create(
                jy, bottom, underground, BattleTowerType.fromLegacyOrdinal(theme.legacyOrdinal()));

        List<BattleTowerChestPlacementAdapter.Placement> chestPlacements = new ArrayList<>();
        for (var floorPlan : plan.floors()) {
            BattleTowerFloorExecutionAdapter.execute(world, random, ix, kz, theme, floorPlan,
                    chestPlacements);
        }

        BattleTowerChestPlacementAdapter.placeAll(world, random, chestPlacements);
    }
}
