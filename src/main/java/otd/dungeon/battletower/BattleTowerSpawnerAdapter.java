package otd.dungeon.battletower;

import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import io.github.ahia010.otd.generator.battletower.BattleTowerMob;
import io.github.ahia010.otd.generator.battletower.BattleTowerMobSelector;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout;
import io.github.ahia010.otd.generator.battletower.BattleTowerLayout.Offset;
import otd.Main;
import otd.lib.spawner.SpawnerDecryAPI;
import otd.world.DungeonType;

/** Paper/Bukkit execution adapter for Battle Tower floor spawners. */
final class BattleTowerSpawnerAdapter {
    private BattleTowerSpawnerAdapter() {}
    static void place(World world, Random random, int originX, int floorY, int originZ,
                      TowerTypes towerType, boolean rewardFloor) {
        if (rewardFloor) return;
        if (towerType != TowerTypes.Null) {
            Offset first = BattleTowerLayout.spawnerPositions().get(0);
            Offset second = BattleTowerLayout.spawnerPositions().get(1);
            Block block1 = world.getBlockAt(originX + first.x(), floorY + first.y(), originZ + first.z());
            Block block2 = world.getBlockAt(originX + second.x(), floorY + second.y(), originZ + second.z());
            try {
                block1.setType(Material.SPAWNER, true);
                CreatureSpawner spawner = (CreatureSpawner) block1.getState();
                spawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
                spawner.update();
                Bukkit.getScheduler().runTaskLater(Main.instance,
                        () -> SpawnerDecryAPI.setSpawnerDecry(block1, Main.instance, DungeonType.BattleTower, true), 1L);
                block2.setType(Material.SPAWNER, true);
                spawner = (CreatureSpawner) block2.getState();
                spawner.setSpawnedType(toEntityType(BattleTowerMobSelector.select(random)));
                spawner.update();
                Bukkit.getScheduler().runTaskLater(Main.instance,
                        () -> SpawnerDecryAPI.setSpawnerDecry(block2, Main.instance, DungeonType.BattleTower, true), 1L);
            } catch (Exception ex) {
                block1.setType(Material.AIR, true);
                block2.setType(Material.AIR, true);
            }
        } else {
            world.getBlockAt(originX + 2, floorY + 6, originZ + 2).setType(Material.AIR, false);
            world.getBlockAt(originX - 3, floorY + 6, originZ + 2).setType(Material.AIR, false);
        }
    }
    private static EntityType toEntityType(BattleTowerMob mob) {
        return switch (mob) {
            case SKELETON -> EntityType.SKELETON;
            case ZOMBIE -> EntityType.ZOMBIE;
            case SPIDER -> EntityType.SPIDER;
            case CAVE_SPIDER -> EntityType.CAVE_SPIDER;
        };
    }
}
