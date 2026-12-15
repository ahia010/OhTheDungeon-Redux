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
package otd.lib.async.later.roguelike;

import forge_sandbox.greymerk.roguelike.worldgen.Coord;
import org.bukkit.Chunk;

/**
 *
 * @author
 */
public abstract class Later {

	public abstract Coord getPos();

	public abstract void doSomething();

	public abstract void doSomethingInChunk(Chunk c);

	protected int x, y, z;

	public void setOffset(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	/**
	 * 将全局坐标转换为区块内坐标（0-15）
	 * @param globalX 全局 X 坐标
	 * @param globalZ 全局 Z 坐标
	 * @return 区块内坐标数组 [x, z]
	 */
	protected static int[] toChunkCoords(int globalX, int globalZ) {
		int x = globalX % 16;
		int z = globalZ % 16;
		if (x < 0) x += 16;
		if (z < 0) z += 16;
		return new int[] { x, z };
	}

	public Coord getPosWithOffset() {
		Coord pos = new Coord(getPos());
		pos.add(new Coord(x, y, z));
		return pos;
	}
}