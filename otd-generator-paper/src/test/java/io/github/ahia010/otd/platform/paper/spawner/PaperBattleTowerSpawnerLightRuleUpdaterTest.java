package io.github.ahia010.otd.platform.paper.spawner;

import org.bukkit.block.spawner.SpawnRule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 验证旧版 SpawnerLightRule 的全光照范围被准确映射到 Paper SpawnRule。 */
class PaperBattleTowerSpawnerLightRuleUpdaterTest {

    @Test
    void allowsEverySkyAndBlockLightLevel() {
        SpawnRule rule = PaperBattleTowerSpawnerLightRuleUpdater.createAllLightSpawnRule();

        assertEquals(0, rule.getMinBlockLight());
        assertEquals(15, rule.getMaxBlockLight());
        assertEquals(0, rule.getMinSkyLight());
        assertEquals(15, rule.getMaxSkyLight());
    }
}
