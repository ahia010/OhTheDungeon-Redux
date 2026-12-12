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

import java.util.List;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import io.github.ahia010.otd.generator.battletower.BattleTowerTreasureCatalog;

/** Compatibility adapter resolving platform-neutral treasure definitions to Bukkit items. */
public class TreasureList {
    public static class ItemStackNode {
        ItemStack is;
        double chance;
        int min;
        int max;

        public ItemStackNode(ItemStack is, double chance, int min, int max) {
            this.is = is;
            this.chance = chance;
            this.min = min;
            this.max = max;
        }
    }

    public static final ItemStackNode[] TOP = BattleTowerTreasureCatalog.rewardLoot().stream()
            .map(entry -> new ItemStackNode(new ItemStack(Material.valueOf(entry.itemId())),
                    entry.chance(), entry.min(), entry.max()))
            .toArray(ItemStackNode[]::new);

    public static final Material[] treasure_block = resolveMaterials(BattleTowerTreasureCatalog.regularBlocks());
    public static final Material[] top_treasure_block = resolveMaterials(BattleTowerTreasureCatalog.rewardBlocks());

    private static Material[] resolveMaterials(List<String> ids) {
        return ids.stream().map(Material::valueOf).toArray(Material[]::new);
    }
}
