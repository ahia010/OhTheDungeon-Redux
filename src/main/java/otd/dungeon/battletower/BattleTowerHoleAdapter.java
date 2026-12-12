package otd.dungeon.battletower;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.World;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleCandidate;
import io.github.ahia010.otd.generator.battletower.BattleTowerHoleSelector;

/** Paper/Bukkit adapter for world-dependent Battle Tower floor-hole checks. */
final class BattleTowerHoleAdapter {
    private BattleTowerHoleAdapter() {}
    static void createHoles(World world, Random random, int originX, int floorY, int originZ,
                            Material floorMaterial, int attemptLimit, boolean topFloor, boolean enabled) {
        if (!enabled) return;
        for (int attempt = 0; attempt < attemptLimit && !topFloor; attempt++) {
            BattleTowerHoleCandidate candidate = BattleTowerHoleSelector.nextCandidate(random);
            if (candidate == null) continue;
            int x = originX + candidate.offsetX();
            int y = floorY + 5;
            int z = originZ + candidate.offsetZ();
            if (world.getBlockAt(x, y, z).getType() == floorMaterial
                    && world.getBlockAt(x, y + 1, z).getType() != Material.SPAWNER) {
                world.getBlockAt(x, y, z).setType(Material.AIR, false);
            }
        }
    }
}
