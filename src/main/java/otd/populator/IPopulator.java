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
package otd.populator;

import java.util.Random;
import java.util.Set;

import org.bukkit.Chunk;
import org.bukkit.World;

/**
 * 副本生成器接口 —— 各副本 Populator 的抽象基类。
 * generateDungeon() 生成地牢，getBiomeExclusions() 返回排除群系，
 * getDungeonConstant() 返回距离常数（用于 distance < 25 时的缩放）。
 *
 * @author
 */
public abstract class IPopulator {
	public abstract boolean generateDungeon(World world, Random random, Chunk chunk);

	public abstract Set<String> getBiomeExclusions(World world);

	public int getDungeonConstant() {
		return 1;
	}
}
