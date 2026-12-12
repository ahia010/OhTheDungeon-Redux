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
package otd.lib.async;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;

import otd.lib.ZoneWorld;
import otd.lib.async.later.roguelike.Later;
import otd.util.ProtectBlock;

/**
 * Applies one already-loaded Roguelike chunk's buffered blocks and deferred
 * per-chunk operations on the Bukkit thread.
 */
public final class RoguelikeChunkCommitAdapter {
    private RoguelikeChunkCommitAdapter() {
    }

    /**
     * Preserves the legacy commit order: ordinary blocks, physics-sensitive
     * blocks, then deferred Later operations.
     */
    public static void commit(Chunk chunk, List<ZoneWorld.CriticalNode> nodes,
            List<Later> later, int verticalOffset) {
        List<int[]> delayedPositions = new ArrayList<>();
        List<Material> delayedMaterials = new ArrayList<>();

        for (ZoneWorld.CriticalNode node : nodes) {
            int[] pos = node.pos;
            Material material = node.bd != null ? node.bd.getMaterial() : node.material;
            boolean patch = material == Material.IRON_BARS || material == Material.REDSTONE_WIRE
                    || material == Material.WATER || material == Material.LAVA
                    || material == Material.OAK_FENCE || material == Material.SPRUCE_FENCE
                    || material == Material.JUNGLE_FENCE || material == Material.BIRCH_FENCE
                    || material == Material.DARK_OAK_FENCE || material == Material.ACACIA_FENCE
                    || material == Material.NETHER_BRICK_FENCE;

            if (patch) {
                delayedMaterials.add(material);
                delayedPositions.add(pos);
            } else if (node.bd != null) {
                Block block = chunk.getBlock(pos[0], pos[1] + verticalOffset, pos[2]);
                if (!ProtectBlock.isProtectedType(block.getType())) {
                    block.setBlockData(node.bd, false);
                }
            } else {
                Block block = chunk.getBlock(pos[0], pos[1] + verticalOffset, pos[2]);
                if (!ProtectBlock.isProtectedType(block.getType())) {
                    block.setType(node.material, false);
                }
            }
        }

        for (int i = 0; i < delayedPositions.size(); i++) {
            int[] pos = delayedPositions.get(i);
            Block block = chunk.getBlock(pos[0], pos[1] + verticalOffset, pos[2]);
            if (!ProtectBlock.isProtectedType(block.getType())) {
                block.setType(delayedMaterials.get(i), true);
            }
        }

        if (later != null) {
            for (Later operation : later) {
                operation.setOffset(0, verticalOffset, 0);
                operation.doSomethingInChunk(chunk);
            }
        }
    }
}
