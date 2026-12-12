package io.github.ahia010.otd.platform.paper.spawner;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.spawner.SpawnRule;
import org.bukkit.block.spawner.SpawnerEntry;
import org.bukkit.entity.EntitySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * BattleTower 刷怪笼的 Paper 原生光照规则更新器。
 *
 * <p>复刻旧版 SpawnerLightRule 对 SpawnData 与 SpawnPotentials.data 写入
 * custom_spawn_rules 的行为：天空光照和方块光照均允许 0–15。使用 Paper
 * SpawnRule API，不直接读写 NBT，也不依赖服务端内部类。</p>
 *
 * <p>调用必须在服务器主线程进行。更新主生成实体和候选实体时保留实体快照、
 * 候选权重及装备数据；若区块中的方块已不再是刷怪笼，则安全退出。</p>
 */
public final class PaperBattleTowerSpawnerLightRuleUpdater implements java.util.function.Consumer<Block> {

    /**
     * 为刷怪笼生成一份全光照范围规则。
     * 每个 SpawnerEntry 使用独立对象，避免可变 API 对象被多个条目共享。
     */
    static SpawnRule createAllLightSpawnRule() {
        return new SpawnRule(0, 15, 0, 15);
    }

    /**
     * 更新刷怪笼的 SpawnData 与现有候选生成条目的光照规则。
     *
     * @param block 延迟任务执行时重新读取状态的刷怪笼方块
     */
    @Override
    public void accept(Block block) {
        requireMainThread();
        Objects.requireNonNull(block, "block");

        if (!(block.getState() instanceof CreatureSpawner spawner)) {
            return;
        }

        // 先快照候选列表，再写入主生成实体，防止 Paper 的主实体 setter 覆盖候选项。
        EntitySnapshot primaryEntity = spawner.getSpawnedEntity();
        List<SpawnerEntry> existingPotentials = spawner.getPotentialSpawns();

        if (primaryEntity != null) {
            // SpawnData 不含候选权重语义，兼容 API 参数使用 1。
            spawner.setSpawnedEntity(new SpawnerEntry(primaryEntity, 1, createAllLightSpawnRule()));
        }

        if (!existingPotentials.isEmpty()) {
            List<SpawnerEntry> updatedPotentials = new ArrayList<>(existingPotentials.size());
            for (SpawnerEntry entry : existingPotentials) {
                SpawnerEntry updated = new SpawnerEntry(
                        entry.getSnapshot(),
                        entry.getSpawnWeight(),
                        createAllLightSpawnRule()
                );
                updated.setEquipment(entry.getEquipment());
                updatedPotentials.add(updated);
            }
            spawner.setPotentialSpawns(updatedPotentials);
        }

        spawner.update(true, false);
    }

    /** Paper 方块状态与刷怪笼数据只能由服务器主线程访问。 */
    private static void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("BattleTower spawner light rules must be updated on the server main thread");
        }
    }
}
