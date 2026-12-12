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

public class BattleTower {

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
